"""Browser driver for the UI scenarios of step 60 (Playwright for Python, decisions E109 and D129).

What the suite takes from the decisions, and nothing else:
- the routes /identity-provider/participants and /identity-provider/participants/{participantId} (E109);
- the API paths /v1/... of offboarding-v1.yaml, and /tier1/v2/participants of the Identity Provider, which
  the UI's nginx proxies to the stub (E109);
- login through Keycloak with the test users of E101 (the login form is Keycloak's own, not the build's);
- every visible text and accessible name from texts.json (fixtures/ux-texts.json, a copy of specs/ux);
- the roles that PATTERNS.md P8 names: dialog, heading, the table with its columns, status and tooltip texts.
Elements are found by their visible texts and labels. An action is a button or a link with that name.

Isolation: every scenario gets a fresh browser context (no stored session, no storage state). The participant
list is answered by the suite in the browser from the stub's own participant records (each scenario lists only
its own participants); the detail page reads the stub through the UI's proxy. Answers of the Offboarding
service can be held and released by a step, so a scenario controls the moment and the content of an answer.
"""
import json
import os
import re
import time
import uuid
from urllib.parse import parse_qs, urlsplit

import requests

from . import config as C
from . import schemas as S

LIST_PATH = "/identity-provider/participants"
TEXTS_FILE = os.path.join(C.FIXTURES, "ux-texts.json")
_texts = None

DEFAULT_TIMEOUT_MS = 15000


def T(key, **kw):
    """A text of texts.json with its placeholders filled."""
    global _texts
    if _texts is None:
        with open(TEXTS_FILE, encoding="utf-8") as fh:
            _texts = json.load(fh)
    text = _texts[key]
    for k, v in kw.items():
        text = text.replace("{" + k + "}", str(v))
    return text


def status_text(status):
    return T(f"participants.status.{status}")


def keycloak_realm_url():
    """http://host/realms/<realm>/ from TOKEN_URL: the login page of D129 lives under it."""
    m = re.match(r"(.*/realms/[^/]+/)", C.TOKEN_URL)
    return m.group(1) if m else C.TOKEN_URL


# ---------------------------------------------------------------------------------------------- answers
def offboarding_body(pid, result, status, checks, revoked=0, disabled=0, notification="NOT_APPLICABLE",
                     failed_revocations=0, failed_accounts=0, reason="Participant asked to leave the data space."):
    body = {
        "id": str(uuid.uuid4()), "participant": {"id": pid, "status": status},
        "requestedBy": str(uuid.uuid4()), "requestedAt": "2026-12-04T10:15:30Z",
        "finishedAt": "2026-12-04T10:15:34Z", "reason": reason, "result": result, "checks": checks,
        "revokedCredentials": revoked, "failedRevocations": failed_revocations,
        "disabledAccounts": disabled, "disabledUserIds": [str(uuid.uuid4()) for _ in range(disabled)],
        "failedAccounts": failed_accounts, "notification": notification,
    }
    S.check("offboarding", "#/components/schemas/Offboarding", body, "canned offboardParticipant answer")
    return body


def problem_body(ptype, status):
    body = {"type": f"urn:problem-type:simpl:offboarding:{ptype}", "title": ptype, "status": status,
            "detail": f"detail text the UI must not show ({ptype})", "instance": f"urn:uuid:{uuid.uuid4()}"}
    S.check("offboarding", "#/components/schemas/Problem", body, "canned problem answer")
    return body


class Answer:
    """One answer the browser gets for a held call: fulfil, pass to the real service, or fail the connection."""

    def __init__(self, status=None, body=None, ctype="application/json", passthrough=False, abort=False):
        self.status = status
        self.body = body
        self.ctype = ctype
        self.passthrough = passthrough
        self.abort = abort

    def apply(self, route):
        if self.passthrough:
            route.continue_()
        elif self.abort:
            route.abort("connectionfailed")
        else:
            route.fulfill(status=self.status, content_type=self.ctype,
                          body=json.dumps(self.body) if not isinstance(self.body, str) else self.body)


# ---------------------------------------------------------------------------------------------- browser
class Browser:
    """One Chromium for the run; a new context (no stored session) per scenario."""

    def __init__(self):
        from playwright.sync_api import sync_playwright
        self._pw = sync_playwright().start()
        headless = os.environ.get("UI_HEADED", "") == ""
        self.browser = self._pw.chromium.launch(headless=headless)

    def close(self):
        try:
            self.browser.close()
        finally:
            self._pw.stop()


class UI:
    def __init__(self, browser, ctx):
        self.ctx = ctx
        self.context = browser.browser.new_context(storage_state=None, locale="en-GB",
                                                   viewport={"width": 1280, "height": 900})
        self.context.set_default_timeout(DEFAULT_TIMEOUT_MS)
        self.page = self.context.new_page()
        self.user = None
        self.listed = []          # M.Participant objects in the list, in order
        self.synthetic = []       # extra list items (dicts) that only the list shows
        self.no_authority = set()  # pids whose answers carry no isAuthority
        self.list_calls = []      # query dicts of every list read
        self.list_call_times = []
        self.detail_calls = []    # {"pid", "at"} of every participant read
        self.calls = []           # (method, path, body) of every call to /v1/
        self.held = []            # routes of held calls, oldest first
        self.hold = set()         # kinds of call to hold: offboard, confirm, cancel, create
        self.queued = {}          # kind -> list of Answer, used in order instead of holding
        self.dialogs = []         # native dialogs (confirm, beforeunload) seen
        self.dialog_action = "dismiss"
        self.page.on("dialog", self._on_dialog)
        self.navigations = []     # (time, url) of every main-frame navigation
        self.page.on("framenavigated", lambda fr: self.navigations.append((time.time(), fr.url))
                     if fr == self.page.main_frame else None)
        self.page.on("request", lambda r: self.navigations.append((time.time(), r.url))
                     if r.is_navigation_request() and r.frame == self.page.main_frame else None)
        self.page.route(re.compile(r"^[^?]*/tier1/v2/participants(\?.*)?$"), self._on_list)
        self.page.route(re.compile(r"^[^?]*/tier1/v2/participants/[^/?]+(\?.*)?$"), self._on_detail)
        self.page.route(re.compile(r"^[^?]*/v1/.*"), self._on_api)

    def close(self):
        for r in self.held:
            try:
                r.abort()
            except Exception:  # noqa: BLE001
                pass
        try:
            self.context.close()
        except Exception:  # noqa: BLE001
            pass

    # ------------------------------------------------------------------------------------------ routes
    def _on_dialog(self, dialog):
        self.dialogs.append((dialog.type, dialog.message))
        try:
            if self.dialog_action == "accept":
                dialog.accept()
            else:
                dialog.dismiss()
        except Exception:  # noqa: BLE001
            pass

    def stub_participant(self, p):
        """The stub's current record of p, as the Identity Provider answers it."""
        resp = requests.get(f"{C.STUBS_URL}{C.IDP_BASE}/participants/{p.pid}", timeout=10)
        if resp.status_code != 200:
            return None
        body = resp.json()
        if p.pid in self.no_authority:
            body.pop("isAuthority", None)
        return body

    def _on_list(self, route, request):
        q = parse_qs(urlsplit(request.url).query)
        self.list_calls.append(q)
        self.list_call_times.append(time.time())
        wanted = q.get("statuses") or []
        bad = [s for s in wanted if s not in ("ACTIVE", "OFFBOARDING", "OFFBOARDED")]
        if bad:
            body = {"type": "urn:problem-type:simpl:identityProvider:invalidInput", "title": "invalidInput",
                    "status": 400, "detail": f"unknown status {bad}", "instance": f"urn:uuid:{uuid.uuid4()}"}
            route.fulfill(status=400, content_type="application/problem+json", body=json.dumps(body))
            return
        items = [dict(s) for s in self.synthetic]
        for p in self.listed:
            rec = self.stub_participant(p)
            if rec is not None:
                items.append(rec)
        if wanted:
            items = [i for i in items if i.get("status") in wanted]
        page = int((q.get("page") or ["0"])[0])
        size = int((q.get("pageSize") or ["10"])[0])
        body = {"page": page, "pageSize": size, "total": len(items),
                "items": items[page * size:(page + 1) * size]}
        route.fulfill(status=200, content_type="application/json", body=json.dumps(body))

    def _on_detail(self, route, request):
        pid = urlsplit(request.url).path.rstrip("/").split("/")[-1]
        self.detail_calls.append({"pid": pid, "at": time.time()})
        if pid in self.no_authority:
            resp = route.fetch()
            body = resp.json()
            body.pop("isAuthority", None)
            route.fulfill(response=resp, body=json.dumps(body))
            return
        route.continue_()

    @staticmethod
    def kind_of(method, path):
        if method == "POST" and path.endswith("/offboardings"):
            return "offboard"
        if method == "POST" and path.endswith("/confirmation"):
            return "confirm"
        if method == "POST" and path.endswith("/cancellation"):
            return "cancel"
        if method == "POST" and path.endswith("/forcedOffboardingRequests"):
            return "create"
        if method == "GET" and "/forcedOffboardingRequests" in path:
            return "listForced"
        return f"{method} {path}"

    def _on_api(self, route, request):
        path = urlsplit(request.url).path
        body = None
        try:
            body = request.post_data_json if request.post_data else None
        except Exception:  # noqa: BLE001
            body = request.post_data
        kind = self.kind_of(request.method, path)
        self.calls.append({"method": request.method, "path": path, "body": body, "kind": kind,
                           "at": time.time()})
        if self.queued.get(kind):
            self.queued[kind].pop(0).apply(route)
            return
        if kind in self.hold:
            self.held.append(route)
            return
        route.continue_()

    # ------------------------------------------------------------------------------------------- calls
    def calls_of(self, kind):
        return [c for c in self.calls if c["kind"] == kind]

    def detail_reads(self, part):
        return [r for r in self.detail_calls if r["pid"] == part.pid]

    def writes(self):
        return [c for c in self.calls if c["method"] != "GET"]

    def release(self, answer):
        """Answer the oldest held call."""
        deadline = time.time() + 10
        while not self.held and time.time() < deadline:
            self.page.wait_for_timeout(100)
        assert self.held, f"no held call to answer; calls seen: {[(c['method'], c['path']) for c in self.calls]}"
        answer.apply(self.held.pop(0))

    def wait_held(self, timeout=10):
        deadline = time.time() + timeout
        while not self.held and time.time() < deadline:
            self.page.wait_for_timeout(100)
        assert self.held, f"the call was not sent; calls seen: {[(c['method'], c['path']) for c in self.calls]}"

    # ------------------------------------------------------------------------------------------ pages
    def login(self, user, target=LIST_PATH):
        self.user = user
        self.page.goto(C.UI_URL + target)
        realm = keycloak_realm_url()
        # the app redirects to Keycloak from script, after its own page has loaded
        self.page.wait_for_url(lambda u: u.startswith(realm), timeout=30000)
        self.page.locator("#username").or_(self.page.get_by_label("Username or email")).first.fill(user)
        self.page.locator("#password").or_(self.page.get_by_label("Password", exact=True)).first.fill(f"{user}-pw")
        self.page.get_by_role("button", name=re.compile(r"^Sign in$", re.I)).click()
        self.page.wait_for_url(lambda u: u.startswith(C.UI_URL + "/identity-provider"), timeout=30000)
        self.settle()

    def settle(self, ms=300):
        try:
            self.page.wait_for_load_state("networkidle", timeout=10000)
        except Exception:  # noqa: BLE001
            pass
        self.page.wait_for_timeout(ms)

    def open_list(self, query=""):
        self.page.goto(C.UI_URL + LIST_PATH + query)
        self.settle()
        self.list_heading().wait_for()

    def open_detail(self, p):
        self.page.goto(f"{C.UI_URL}{LIST_PATH}/{p.pid}")
        self.settle()
        self.page.get_by_role("heading", name=p.organization, exact=True).first.wait_for()

    def list_heading(self):
        return self.page.get_by_role("heading", name=T("participants.list.title"), exact=True)

    def on_list(self):
        return urlsplit(self.page.url).path.rstrip("/") == LIST_PATH

    def on_detail(self, p):
        return urlsplit(self.page.url).path.rstrip("/") == f"{LIST_PATH}/{p.pid}"

    # ------------------------------------------------------------------------------------- locators
    @staticmethod
    def action(scope, name, exact=False):
        """An action (button or link) whose accessible name is or contains name."""
        return scope.get_by_role("button", name=name, exact=exact).or_(
            scope.get_by_role("link", name=name, exact=exact))

    def row(self, p):
        """The list row of participant p, found by its organisation link."""
        return self.page.get_by_role("row").filter(
            has=self.page.get_by_role("link", name=p.organization, exact=True))

    def column_index(self, name):
        headers = self.page.get_by_role("columnheader")
        texts = [t.strip() for t in headers.all_inner_texts()]
        assert name in texts, f"the list has no column {name!r}; columns: {texts}"
        return texts.index(name)

    def cell(self, p, column):
        idx = self.column_index(column)
        return self.row(p).get_by_role("cell").nth(idx)

    def row_status(self, p):
        return self.cell(p, T("participants.list.column.status")).inner_text().strip()

    def rows(self):
        """Data rows (rows that hold an organisation link)."""
        return self.page.get_by_role("row").filter(has=self.page.get_by_role("link"))

    def statuses_shown(self):
        idx = self.column_index(T("participants.list.column.status"))
        out = []
        for r in self.rows().all():
            out.append(r.get_by_role("cell").nth(idx).inner_text().strip().split("\n")[0].strip())
        return out

    def detail_status(self):
        """The value of the Status field on SC2 (first line)."""
        label = T("participants.detail.field.status")
        term = self.page.get_by_text(label, exact=True).first
        value = term.evaluate(
            """el => {
                 let n = el.nextElementSibling;
                 if (n) return n.innerText;
                 let p = el.parentElement; let s = p && p.nextElementSibling;
                 return s ? s.innerText : (p ? p.innerText : '');
               }""")
        return value.strip()

    def dialog(self):
        return self.page.get_by_role("dialog")

    def reason_field(self, forced=False):
        key = "offb.forced.request.reason.label" if forced else "offb.confirm.reason.label"
        return self.dialog().get_by_label(T(key))

    # ------------------------------------------------------------------------------------- checks
    def text_visible(self, text, scope=None, timeout=DEFAULT_TIMEOUT_MS):
        scope = scope or self.page
        loc = scope.get_by_text(text, exact=False).first
        loc.wait_for(state="visible", timeout=timeout)
        return True

    def has_text(self, text, scope=None):
        scope = scope or self.page
        return scope.get_by_text(text, exact=False).count() > 0 and \
            scope.get_by_text(text, exact=False).first.is_visible()

    def active_info(self):
        return self.page.evaluate(
            """() => { const a = document.activeElement; if (!a) return null;
                 return {tag: a.tagName, text: (a.innerText || '').trim().slice(0, 400),
                         label: a.getAttribute('aria-label'), role: a.getAttribute('role'),
                         href: a.getAttribute('href'), tabindex: a.getAttribute('tabindex')}; }""")

    def focus_in_dialog(self):
        return self.dialog().first.evaluate(
            "el => el === document.activeElement || el.contains(document.activeElement)")

    def is_disabled(self, loc):
        return loc.evaluate(
            "el => el.disabled === true || el.getAttribute('aria-disabled') === 'true'")
