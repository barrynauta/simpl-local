"""Browser session for the UI scenarios (step 60), Playwright for Python.

Rules this module keeps (factory step 60):
- Elements are found by the visible texts, labels and column names that the criteria
  and decisions give, never by routes, roles, test ids or CSS of the running build.
  The only fixed address is UI_URL from the build profile, plus the paths that a
  criterion itself names (for example /onboarding/application/onboarding-requests).
- Every scenario gets a new browser context: no stored session, no cookies, no storage.
- Login goes through the Keycloak page (E1, D3). Its fields are found by the words the
  criteria use: 'username' and 'password' (SIMPL-246/AC2, SIMPL-255/AC2).
"""
import os
import re
import time

from playwright.sync_api import TimeoutError as PwTimeout
from playwright.sync_api import expect, sync_playwright

from . import config

T = float(os.environ.get("UI_TIMEOUT_MS", "10000"))
HEADLESS = os.environ.get("UI_HEADED") != "1"

# D28: fixed status labels.
LABELS = {"IN_PROGRESS": "In progress", "EVALUATING": "Evaluating", "IN_REVIEW": "In review",
          "APPROVED": "Approved", "REJECTED": "Rejected"}


def rx(*words, exact=False):
    """Case-insensitive regex that matches any of the words. Each word is a regex; a space
    matches any white space."""
    body = "|".join(w.replace(" ", r"\s+") for w in words)
    return re.compile(rf"^\s*(?:{body})\s*$" if exact else rf"(?:{body})", re.I)


class Browser:
    """One Chromium for the whole run; one fresh context per scenario."""
    _pw = None
    _browser = None

    @classmethod
    def get(cls):
        if cls._browser is None:
            cls._pw = sync_playwright().start()
            cls._browser = cls._pw.chromium.launch(headless=HEADLESS)
        return cls._browser

    @classmethod
    def stop(cls):
        if cls._browser is not None:
            cls._browser.close()
            cls._pw.stop()
            cls._browser = cls._pw = None


class Ui:
    def __init__(self, user=None):
        self.user = user          # None = visitor
        self.password = None
        self.signed_in = False
        self.ctx = Browser.get().new_context(storage_state=None, accept_downloads=True,
                                             viewport={"width": 1400, "height": 1000}, locale="en-GB")
        self.ctx.set_default_timeout(T)
        self.page = self.ctx.new_page()
        self.dialogs = []         # native dialogs seen: (type, message)
        self._dialog_action = "dismiss"
        self.page.on("dialog", self._on_dialog)

    def close(self):
        try:
            self.ctx.close()
        except Exception:
            pass

    # ------------------------------------------------------------------ native dialogs
    def _on_dialog(self, dialog):
        self.dialogs.append((dialog.type, dialog.message))
        try:
            if self._dialog_action == "accept":
                dialog.accept()
            else:
                dialog.dismiss()
        except Exception:
            pass

    # ------------------------------------------------------------------ navigation and login
    def url(self, path=""):
        return config.UI_URL + path

    def open(self, path=""):
        self.page.goto(self.url(path))
        self.settle()

    def settle(self, ms=600):
        try:
            self.page.wait_for_load_state("networkidle", timeout=T)
        except PwTimeout:
            pass
        self.page.wait_for_timeout(ms)

    def on_keycloak(self):
        return "/protocol/openid-connect/" in self.page.url or "/login-actions/" in self.page.url

    def keycloak_form_visible(self):
        try:
            self.page.get_by_label(rx("username", "user name")).first.wait_for(state="visible", timeout=T)
            return True
        except PwTimeout:
            return False

    def password_field(self):
        """The field named exactly 'password' (not 'Confirm password'), by label or by its
        accessible name."""
        return self.page.get_by_label(rx("password", exact=True)).or_(
            self.page.get_by_role("textbox", name=rx("password", exact=True))).first

    def fill_keycloak_login(self, user, password):
        self.page.get_by_label(rx("username", "user name")).first.fill(user)
        self.password_field().fill(password)
        self.page.get_by_role("button", name=rx("sign in", "log in", "login")).first.click()
        self.settle()

    def sign_in(self, user=None, password=None):
        """Open the UI as a visitor, follow the Keycloak login and come back to the UI."""
        user = user or self.user
        assert user, "no user to sign in"
        self.page.goto(self.url("/"))
        self.settle()
        if not self.on_keycloak():
            # A start page with a login button (SIMPL-246/AC1, SIMPL-22684/AC2) leads to Keycloak.
            btn = self.page.get_by_role("button", name=rx("access the onboarding portal", "access onboarding portal",
                                                          "log in", "login", "sign in"))
            lnk = self.page.get_by_role("link", name=rx("access the onboarding portal", "access onboarding portal",
                                                        "log in", "login", "sign in"))
            target = btn.or_(lnk)
            if target.count():
                target.first.click()
                self.settle()
        assert self.keycloak_form_visible(), f"no Keycloak login form after opening the UI (at {self.page.url})"
        self.fill_keycloak_login(user, password or self.password or config.password_for(user))
        assert not self.on_keycloak(), f"login of {user} did not leave the Keycloak page ({self.page.url})"
        self.signed_in = True
        self.user = user

    def ensure(self):
        if self.user and not self.signed_in:
            self.sign_in()
        return self.page

    def home(self):
        self.ensure()
        self.open("/")

    # ------------------------------------------------------------------ finders
    def text(self, pattern):
        """A plain string is literal text (case-insensitive); a compiled regex is used as is."""
        if not isinstance(pattern, re.Pattern):
            pattern = re.compile(r"\s+".join(re.escape(part) for part in pattern.split()), re.I)
        return self.page.get_by_text(pattern)

    def visible(self, locator, timeout=None):
        try:
            locator.first.wait_for(state="visible", timeout=timeout or T)
            return True
        except PwTimeout:
            return False

    def see(self, pattern, why=None, timeout=None):
        loc = self.text(pattern)
        assert self.visible(loc, timeout), why or f"the page does not show {pattern!r} (at {self.page.url})"
        return loc.first

    def not_see(self, pattern, why=None):
        loc = self.text(pattern)
        self.page.wait_for_timeout(300)
        shown = [i for i in range(loc.count()) if loc.nth(i).is_visible()]
        assert not shown, why or f"the page shows {pattern!r} but should not"

    def button(self, *names, exact=False):
        return self.page.get_by_role("button", name=rx(*names, exact=exact))

    def link(self, *names, exact=False):
        return self.page.get_by_role("link", name=rx(*names, exact=exact))

    def control(self, *names, exact=False):
        """A button or a link: the criteria say 'button' for both."""
        return self.button(*names, exact=exact).or_(self.link(*names, exact=exact))

    def need(self, locator, what):
        assert self.visible(locator), f"{what} is not on the page (at {self.page.url})"
        return locator.first

    def field(self, *labels):
        return self.page.get_by_label(rx(*labels))

    def tab(self, *names):
        """A tab of a page; D27 calls the template sections 'pages', so a link or button with
        the same name is accepted too."""
        return (self.page.get_by_role("tab", name=rx(*names))
                .or_(self.page.get_by_role("link", name=rx(*names)))
                .or_(self.page.get_by_role("button", name=rx(*names))))

    def open_tab(self, *names):
        self.need(self.tab(*names), f"the tab {names[0]!r}").click()
        self.settle()

    def column_headers(self):
        heads = self.page.get_by_role("columnheader")
        self.visible(heads)
        return [re.sub(r"\s+", " ", heads.nth(i).inner_text()).strip() for i in range(heads.count())]

    def has_column(self, name):
        return any(re.fullmatch(rx(name, exact=True), h or "") or rx(name).search(h or "") for h in self.column_headers())

    def rows(self, text=None):
        rows = self.page.get_by_role("row")
        return rows.filter(has_text=text) if text else rows

    def body_rows(self):
        """Table rows that are not the header row."""
        rows = self.page.get_by_role("row")
        out = []
        for i in range(rows.count()):
            row = rows.nth(i)
            if row.get_by_role("columnheader").count() == 0 and row.get_by_role("cell").count() > 0:
                out.append(row)
        return out

    def column_values(self, name):
        heads = self.column_headers()
        idx = [i for i, h in enumerate(heads) if rx(name).search(h)]
        assert idx, f"no column {name!r} among {heads}"
        vals = []
        for row in self.body_rows():
            cells = row.get_by_role("cell")
            if cells.count() > idx[0]:
                vals.append(re.sub(r"\s+", " ", cells.nth(idx[0]).inner_text()).strip())
        return vals

    def main_text(self):
        main = self.page.get_by_role("main")
        return (main.first if main.count() else self.page.locator("body")).inner_text()

    def status_shown(self, status):
        return self.see(rx(LABELS[status], exact=True), f"the status label {LABELS[status]!r} (D28) is not shown")

    # ------------------------------------------------------------------ confirmations
    def click_expect_prompt(self, locator, accept, what):
        """Click, then expect a confirmation: a native dialog or a modal dialog. Accept or
        cancel it. Returns the prompt text."""
        before = len(self.dialogs)
        self._dialog_action = "accept" if accept else "dismiss"
        locator.click()
        self.page.wait_for_timeout(700)
        if len(self.dialogs) > before:
            self._dialog_action = "dismiss"
            self.settle()
            return self.dialogs[-1][1]
        modal = self.page.get_by_role("dialog").or_(self.page.get_by_role("alertdialog"))
        assert self.visible(modal, 4000), f"{what}: no confirmation prompt appeared"
        modal = modal.first
        text = modal.inner_text()
        if accept:
            choice = modal.get_by_role("button", name=rx("confirm", "yes", "ok", "proceed", "continue", "delete",
                                                         "approve", "reject", "submit", "request revision",
                                                         "request review"))
        else:
            choice = modal.get_by_role("button", name=rx("cancel", "no", "close", "dismiss"))
        if choice.count():
            choice.last.click()
        elif not accept:
            self.page.keyboard.press("Escape")
        else:
            raise AssertionError(f"{what}: the confirmation has no button to confirm")
        self.settle()
        return text

    def modal_or_dialog_text(self):
        if self.dialogs:
            return self.dialogs[-1][1]
        modal = self.page.get_by_role("dialog").or_(self.page.get_by_role("alertdialog"))
        return modal.first.inner_text() if modal.count() else ""

    # ------------------------------------------------------------------ role entry points
    def to_request_list(self):
        """The list of onboarding requests of the signed-in user (criteria: 'list of onboarding
        requests', 'my onboarding requests', 'onboarding administration dashboard')."""
        self.home()
        if not self.visible(self.page.get_by_role("table"), 3000) or not self.has_column("Organisation name"):
            nav = self.link("my onboarding requests", "onboarding requests")
            if self.visible(nav, 3000):
                nav.first.click()
                self.settle()

    def filter_organisation(self, org):
        box = self.field("organisation name", "organization name")
        if not self.visible(box, 3000):
            return False
        box.first.fill(org)
        apply = self.button("search", "filter", "apply")
        if apply.count():
            apply.first.click()
        else:
            box.first.press("Enter")
        self.settle()
        return True

    def open_request(self, org):
        """From the list, open the request of an organisation by clicking its row (SIMPL-277/AC1)."""
        self.to_request_list()
        self.filter_organisation(org)
        row = self.rows(org)
        for _ in range(20):
            if self.visible(row, 1500):
                break
            nxt = self.button("next")
            if not nxt.count() or not nxt.first.is_enabled():
                break
            nxt.first.click()
            self.settle()
        assert self.visible(row, 2000), f"the request of {org!r} is not in the list"
        target = row.first.get_by_role("link")
        (target.first if target.count() else row.first.get_by_text(org).first).click()
        self.settle()
        self.see(org, f"the detail page of {org!r} does not show the organisation name")

    def to_templates(self):
        """Start page of the T2IAA_M: the onboarding procedure templates (D27)."""
        self.home()
        if not self.visible(self.text(rx("onboarding procedure template")), 3000):
            nav = self.link("onboarding procedure templates", "templates")
            if self.visible(nav, 3000):
                nav.first.click()
                self.settle()

    def template_row(self, ptype_label):
        self.to_templates()
        row = self.rows(ptype_label)
        assert self.visible(row), f"no onboarding procedure template row for {ptype_label!r}"
        return row.first

    def open_template(self, ptype_label):
        """Open the detail or edit page of a template (SIMPL-4746/AC3: editing interface)."""
        row = self.template_row(ptype_label)
        target = row.get_by_role("link", name=rx("edit", "view", "details", "open")).or_(
            row.get_by_role("button", name=rx("edit", "view", "details", "open")))
        if target.count():
            target.first.click()
        else:
            row.get_by_text(ptype_label).first.click()
        self.settle()

    def open_rules(self, ptype_label):
        """Open the rules of a template: a 'Rules' tab of the template page or, as D27 calls
        them, the rules page reached from the template."""
        self.to_templates()
        row = self.rows(ptype_label).first
        own = row.get_by_role("link", name=rx("rules")).or_(row.get_by_role("button", name=rx("rules")))
        if self.visible(own, 2000):
            own.first.click()
            self.settle()
            return
        self.open_template(ptype_label)
        self.open_tab("rules")

    # ------------------------------------------------------------------ network
    def fail_api(self, method, path_regex, status=500):
        """Make one kind of API call fail in this browser only (criteria: 'an unexpected
        error occurs when invoking the API'). Paths are those of the OpenAPI."""
        pattern = re.compile(path_regex)

        def handler(route):
            if route.request.method == method and pattern.search(route.request.url):
                route.fulfill(status=status, content_type="application/problem+json",
                              body='{"type":"about:blank","title":"Injected by the test","status":%d}' % status)
            else:
                route.continue_()
        self.page.route("**/*", handler)

    def wait(self, fn, timeout=15, interval=0.5):
        end = time.time() + timeout
        value = fn()
        while not value and time.time() < end:
            time.sleep(interval)
            value = fn()
        return value


__all__ = ["Ui", "Browser", "LABELS", "rx", "expect"]


def select_label(select, pattern):
    """Choose the option whose text matches a regex (Playwright takes only exact labels)."""
    texts = [t.strip() for t in select.locator("option").all_inner_texts()]
    hit = [t for t in texts if re.search(pattern, t, re.I)]
    assert hit, f"no option matching {pattern!r} among {texts}"
    select.select_option(label=hit[0])
