"""Browser side of the suite (Playwright). Everything is found by the texts of specs/ux/texts.json.

What the suite relies on, and where it is decided:
  - routes /identity-provider/participants and /{participantId} (E109, build.yaml);
  - the browser calls /tier1/v2/... (Identity Provider) and /v1/... (Offboarding) on the UI origin (E109);
  - login through Keycloak (E109), with the standard Keycloak form fields 'username' and 'password';
  - role=dialog (PATTERNS P8), column names, button and field texts, accessible names (P8, texts.json).

The stack has no participant list stub, so the suite answers GET /tier1/v2/participants in the browser
from the scenario's own participants, reading each one from the stateful Identity Provider stub.
Every scenario gets a new browser context: no stored sessions.
"""
import json
import os
import re
import time
import uuid
from pathlib import Path
from urllib.parse import parse_qs, urlsplit

import requests

from lib import config

ROOT = Path(__file__).resolve().parent.parent
UI_URL = (os.environ.get("UI_URL") or "http://localhost:4733").rstrip("/")
LIST_PATH = "/identity-provider/participants"
KEYCLOAK = config.TOKEN_URL.split("/realms/")[0]
HEADLESS = os.environ.get("UI_HEADED") != "1"
WAIT = float(os.environ.get("UI_WAIT") or 15)
DIALOG = "[role=dialog]:visible, [role=alertdialog]:visible, dialog[open]:visible"
PROBLEM = "urn:problem-type:simpl:offboarding:"


def _load_texts():
    for path in (ROOT / "fixtures/ux-texts.json", ROOT.parent / "input/specs/ux/texts.json"):
        if path.exists():
            return json.loads(path.read_text())
    raise AssertionError("texts.json not found")


TEXTS = _load_texts()


def norm(text):
    return " ".join((text or "").split())


def t(key, **values):
    text = TEXTS[key]
    for k, v in values.items():
        text = text.replace("{" + k + "}", str(v))
    return text


def pattern(key, **values):
    """Regex for a text; placeholders without a value match anything."""
    parts = re.split(r"(\{\w+\})", norm(TEXTS[key]))
    out = []
    for part in parts:
        m = re.fullmatch(r"\{(\w+)\}", part)
        if not m:
            out.append(re.escape(part))
        elif m.group(1) in values:
            out.append(re.escape(norm(str(values[m.group(1)]))))
        else:
            out.append(r".+?")
    return re.compile("".join(out))


_playwright = None
_browser = None


def browser():
    global _playwright, _browser
    if _browser is None:
        from playwright.sync_api import sync_playwright
        _playwright = sync_playwright().start()
        _browser = _playwright.chromium.launch(headless=HEADLESS)
    return _browser


def shutdown():
    global _playwright, _browser
    if _browser is not None:
        _browser.close()
        _playwright.stop()
        _browser = _playwright = None


class UI:
    """The browser of one scenario."""

    def __init__(self, scenario_context):
        self.ctx = scenario_context
        self.bctx = None
        self.page = None
        self.user = None
        self.requests = []        # every request of the browser: method, path, query, body, time
        self.rules = []           # interceptions: (method, path regex, handler)
        self.held = []            # (due time, route)
        self.browser_dialogs = []  # native confirm / beforeunload questions
        self.no_authority_flag = set()  # participant ids shown without isAuthority
        self.mark = 0             # index into requests, for 'no further call'
        self.listed = []          # participant ids on the filtered page, for AC10
        self.filter = []

    # ---- session -------------------------------------------------------------
    def close(self):
        if self.bctx is not None:
            for _, route in self.held:
                try:
                    route.abort()
                except Exception:
                    pass
            self.held = []
            try:
                self.bctx.close()
            except Exception:
                pass
            self.bctx = self.page = None

    def login(self, user):
        self.close()
        self.bctx = browser().new_context(viewport={"width": 1280, "height": 900}, locale="en-GB")
        self.bctx.set_default_timeout(WAIT * 1000)
        self.bctx.on("request", self._record)
        self.bctx.route(re.compile(r".*/(tier1/v2|v1)/.*"), self._route)
        self.page = self.bctx.new_page()
        self.page.on("dialog", self._browser_dialog)
        self.user = user
        self.page.goto(UI_URL + LIST_PATH)
        answers = []
        self.page.on("response", lambda r: answers.append((r.status, r.url))
                     if r.request.is_navigation_request() and r.url.startswith(KEYCLOAK) else None)
        field = self.page.locator("input[name=username]")

        def login_form():
            return field.count() and field.is_visible()

        end = time.time() + 30
        while not login_form():
            refused = [(code, url.split("?")[0]) for code, url in answers if code >= 400]
            if refused:  # Keycloak refused the address the UI sent us to: waiting does not help
                raise AssertionError(f"no Keycloak login form: {refused[-1][0]} for {refused[-1][1]}")
            if time.time() > end:
                raise AssertionError(f"no Keycloak login form within 30 s; the browser is at {self.page.url}")
            self.page.wait_for_timeout(100)
        field.fill(user)
        self.page.locator("input[name=password]").fill(user + config.PASSWORD_SUFFIX)
        self.page.locator("input[name=password]").press("Enter")
        self.wait(lambda: self.page.url.startswith(UI_URL) and self.has_heading(t("participants.list.title")),
                  f"the participant list after the login of {user}", 30)

    def ensure_login(self, user="operator1"):
        if self.page is None:
            self.login(user)

    def _browser_dialog(self, dialog):
        self.browser_dialogs.append((dialog.type, dialog.message))
        dialog.dismiss()

    # ---- network -------------------------------------------------------------
    def _record(self, request):
        parts = urlsplit(request.url)
        if not request.url.startswith(UI_URL):
            return
        self.requests.append({"method": request.method, "path": parts.path, "query": parse_qs(parts.query),
                              "body": request.post_data, "time": time.time()})

    def _route(self, route):
        request = route.request
        parts = urlsplit(request.url)
        if not request.url.startswith(UI_URL):
            return route.continue_()
        for method, regex, handler in self.rules:
            if request.method == method and re.search(regex, parts.path):
                return handler(route)
        if request.method == "GET" and parts.path == "/tier1/v2/participants":
            return self._list(route, parse_qs(parts.query))
        m = re.fullmatch(r"/tier1/v2/participants/([0-9a-f-]{36})", parts.path)
        if request.method == "GET" and m and m.group(1) in self.no_authority_flag:
            response = route.fetch()
            body = response.json()
            body.pop("isAuthority", None)
            return route.fulfill(response=response, body=json.dumps(body))
        return route.continue_()

    def _list(self, route, query):
        items = []
        for p in self.ctx.participants.values():
            r = requests.get(f"{config.STUBS_URL}/idp/tier1/v2/participants/{p.id}", timeout=20)
            if r.status_code != 200:
                continue
            body = r.json()
            if p.id in self.no_authority_flag:
                body.pop("isAuthority", None)
            items.append(body)
        wanted = query.get("statuses")
        if wanted:
            wanted = [s for w in wanted for s in w.split(",")]
            if any(s not in ("ACTIVE", "OFFBOARDING", "OFFBOARDED") for s in wanted):
                return self.fulfill_problem(route, 400, "invalidInput")
            items = [i for i in items if i["status"] in wanted]
        page = int(query.get("page", ["0"])[0])
        size = int(query.get("pageSize", ["10"])[0])
        link = f"/participants?page={page}&pageSize={size}"
        body = {"self": link, "first": link, "last": link, "page": page, "pageSize": size,
                "total": len(items), "items": items[page * size:(page + 1) * size]}
        route.fulfill(status=200, content_type="application/json", body=json.dumps(body))

    @staticmethod
    def fulfill_problem(route, code, kind, detail="stubbed detail, never to be shown 4711"):
        body = {"type": PROBLEM + kind, "title": kind, "status": code, "detail": detail,
                "instance": "urn:uuid:" + str(uuid.uuid4())}
        route.fulfill(status=code, content_type="application/problem+json", body=json.dumps(body))

    def intercept(self, method, regex, handler):
        self.rules.insert(0, (method, regex, handler))

    def hold(self, route, seconds):
        self.held.append((time.time() + seconds, route))

    def _release_due(self):
        for item in list(self.held):
            if time.time() >= item[0]:
                self.held.remove(item)
                item[1].continue_()

    def calls(self, method, regex, since=0):
        return [r for r in self.requests[since:] if r["method"] == method and re.search(regex, r["path"])]

    def writes(self, since=0):
        return [r for r in self.requests[since:]
                if r["path"].startswith("/v1/") and r["method"] not in ("GET", "HEAD", "OPTIONS")]

    # ---- waiting -------------------------------------------------------------
    def pause(self, seconds):
        end = time.time() + seconds
        while time.time() < end:
            self._release_due()
            self.page.wait_for_timeout(100)

    def wait(self, condition, what, seconds=WAIT):
        """Poll until the condition holds; never judge the page once."""
        end = time.time() + seconds
        last = None
        while True:
            self._release_due()
            try:
                value = condition()
                if value:
                    return value
            except AssertionError as exc:
                last = str(exc)
            except Exception as exc:  # the page is navigating or re-rendering
                last = str(exc).split("\n")[0]
            if time.time() > end:
                raise AssertionError(f"not seen within {seconds:.0f} s: {what}. {last or ''} "
                                     f"Page shows: {self.shown()[:900]!r}")
            self.page.wait_for_timeout(100)

    def shown(self):
        try:
            d = self.page.locator(DIALOG)
            if d.count():
                return "[dialog] " + norm(d.last.inner_text(timeout=2000))
            return norm(self.page.locator("body").inner_text(timeout=2000))
        except Exception as exc:
            return f"(page not readable: {exc})"

    # ---- page and dialog -----------------------------------------------------
    def dialog(self):
        return self.page.locator(DIALOG).last

    def dialog_open(self):
        return self.page.locator(DIALOG).count() > 0

    def dialog_text(self):
        return norm(self.dialog().inner_text(timeout=1000)) if self.dialog_open() else ""

    def body_text(self):
        return norm(self.page.locator("body").inner_text(timeout=2000))

    def expect_dialog(self, expected, seconds=WAIT):
        if isinstance(expected, str):
            expected = re.compile(re.escape(norm(expected)))
        self.wait(lambda: expected.search(self.dialog_text()), f"in the dialog: {expected.pattern!r}", seconds)

    def expect_page(self, expected, seconds=WAIT):
        if isinstance(expected, str):
            expected = re.compile(re.escape(norm(expected)))
        self.wait(lambda: expected.search(self.body_text()), f"on the page: {expected.pattern!r}", seconds)

    def has_heading(self, name):
        return self.page.get_by_role("heading", name=name, exact=True).count() > 0

    def controls(self, scope, name):
        """Buttons, links or menu items with this accessible name (string = exact, or a regex)."""
        kw = {"name": name}
        if isinstance(name, str):
            kw["exact"] = True
        found = scope.get_by_role("button", **kw)
        for role in ("link", "menuitem"):
            found = found.or_(scope.get_by_role(role, **kw))
        return found

    def dialog_button(self, text):
        return self.dialog().get_by_role("button", name=text, exact=True)

    def click_dialog(self, text):
        self.wait(lambda: self.dialog_open() and self.dialog_button(text).count(), f"button {text!r} in the dialog")
        self.dialog_button(text).click()

    @staticmethod
    def is_disabled(locator):
        return locator.evaluate(
            "e => e.disabled === true || e.getAttribute('aria-disabled') === 'true' || e.hasAttribute('disabled')")

    def reason_field(self):
        return self.dialog().get_by_role("textbox").first

    # ---- list ----------------------------------------------------------------
    def open_list(self, query=""):
        self.page.goto(UI_URL + LIST_PATH + (("?" + query) if query else ""))
        self.wait(lambda: self.has_heading(t("participants.list.title")), "the participant list", 30)

    def on_list(self):
        return urlsplit(self.page.url).path.rstrip("/") == LIST_PATH

    def on_detail(self, p):
        return urlsplit(self.page.url).path.rstrip("/") == f"{LIST_PATH}/{p.id}"

    def row(self, p):
        return self.page.get_by_role("row").filter(has_text=p.organization)

    def wait_row(self, p):
        self.wait(lambda: self.row(p).count() == 1, f"one row for {p.organization}")
        return self.row(p)

    def column_index(self, key):
        headers = [norm(h) for h in self.page.get_by_role("columnheader").all_inner_texts()]
        name = t(key).lower()
        for i, h in enumerate(headers):
            if h.lower().startswith(name):
                return i
        raise AssertionError(f"no column {t(key)!r}; columns are {headers}")

    def row_status(self, p):
        cells = self.wait_row(p).locator("td, th, [role=cell], [role=gridcell], [role=rowheader]")
        return norm(cells.nth(self.column_index("participants.list.column.status")).inner_text())

    def expect_row_status(self, p, status):
        label = t(f"participants.status.{status}")
        self.wait(lambda: re.search(rf"\b{label}\b", self.row_status(p)),
                  f"row of {p.organization} with status {label}")

    def open_detail_from_list(self, p):
        self.open_list()
        self.click_organisation(p)

    def click_organisation(self, p):
        self.wait_row(p).get_by_role("link", name=p.organization).first.click()
        self.expect_detail(p)

    def expect_detail(self, p):
        self.wait(lambda: self.on_detail(p) and p.id in self.body_text()
                  and t("participants.detail.field.statusSince") in self.body_text(),
                  f"the detail page of {p.organization}")

    def expect_detail_status(self, status):
        label = t(f"participants.status.{status}")
        field = t("participants.detail.field.status")
        rx = re.compile(rf"(?:^|\n)\s*{field}\s*:?\s*{label}\b")
        self.wait(lambda: rx.search(self.page.locator("body").inner_text()),
                  f"the field {field} with the value {label}")

    # ---- off-boarding actions --------------------------------------------------
    def offboard_control(self, scope, p):
        return self.controls(scope, t("participants.action.offboard.aria", organization=p.organization)) \
            .or_(self.controls(scope, t("participants.action.offboard")))

    def repeat_control(self, scope, p):
        return self.controls(scope, t("participants.action.repeatOffboard.aria", organization=p.organization)) \
            .or_(self.controls(scope, t("participants.action.repeatOffboard")))

    def review_control(self, scope, p):
        return self.controls(scope, t("participants.action.reviewForced.aria", organization=p.organization)) \
            .or_(self.controls(scope, t("participants.action.reviewForced")))

    def scope_for(self, p):
        """The detail page of P when we are on it, else the row of P in a freshly read list."""
        if self.on_detail(p):
            return self.page
        self.open_list()
        return self.wait_row(p)

    def choose_offboard(self, p, repeat=False):
        scope = self.scope_for(p)
        control = (self.repeat_control if repeat else self.offboard_control)(scope, p)
        self.wait(lambda: control.count(), f"the {'repeat ' if repeat else ''}off-boarding action of P")
        control.first.click()
        self.wait(self.dialog_open, "the off-boarding dialog")

    def confirm_reason(self, reason, button=None):
        """Type the reason in the open confirmation and activate its confirm button."""
        self.wait(lambda: self.dialog_open() and self.reason_field().count(), "the reason field")
        if button is None:
            repeat = norm(t("offb.confirmRepeat.submit"))
            button = repeat if self.dialog_button(repeat).count() else t("offb.confirm.submit")
        self.reason_field().fill(reason)
        submit = self.dialog_button(button)
        self.wait(lambda: not self.is_disabled(submit), f"{button!r} enabled")
        submit.click()
