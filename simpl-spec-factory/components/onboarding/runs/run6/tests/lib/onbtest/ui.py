"""Browser helpers of the UI suite (step 60): Playwright for Python, Chromium.

Every scenario gets a new browser context: no stored sessions, cookies or storage are reused (run rule:
start every run without stored browser sessions). Elements are found by the visible texts, labels and
column names that the criteria and decisions give, never by build-specific test ids or classes.
Routes are used only where a criterion or decision names them (D66, D67 and the criteria of SIMPL-22676,
SIMPL-23304, SIMPL-24268, SIMPL-246, SIMPL-31308).

Waits: every check of a text waits for it with a timeout (UI_WAIT). A page may read again after an action
before it shows its final text, so a check never reads a dialog or a message once at the moment it appears.
"""
import os
import re

from . import config
from .http import password_of, is_applicant_realm

UI_URL = os.environ.get("UI_URL", "http://localhost:4633").rstrip("/")
EIDAS_OFF_UI_URL = os.environ.get("EIDAS_OFF_UI_URL", "http://localhost:4634").rstrip("/")
UI_WAIT = int(os.environ.get("UI_WAIT", "15")) * 1000          # ms, for texts and elements
UI_HEADLESS = os.environ.get("UI_HEADLESS", "1") != "0"

# Routes named by the criteria and decisions.
PUBLIC = "/"                                                       # D66
APPLICANT_LIST = "/onboarding/application/onboarding-requests"     # SIMPL-22676/AC1, AC2
APPLICANT_CREATE = "/onboarding/application/create-onboarding-request"  # SIMPL-31308/AC1
APPLICANT_LEGACY = "/onboarding/application/request"               # SIMPL-23304/AC2 to AC4
APPLICANT_LEGACY_ADDITIONAL = "/onboarding/application/additional-request"  # SIMPL-22676/AC4
APPLICANT_DETAIL = "/onboarding/application/onboarding-requests/{id}"  # SIMPL-22676/AC3, AC5
ADMIN = "/onboarding/administration"                               # SIMPL-24268/AC1
ADMIN_DETAIL = "/onboarding/administration/{id}"                   # SIMPL-24268/AC2
PROCEDURES = "/onboarding/administration/management/onboarding-procedures"  # SIMPL-246/AC3

_PW = {"pw": None, "browser": None}


def ci(text):
    """A case-insensitive pattern for a visible text taken from a criterion."""
    return re.compile(re.escape(text), re.I)


def words(*alternatives):
    """A case-insensitive pattern that matches any of the given texts."""
    return re.compile("|".join(re.escape(a) for a in alternatives), re.I)


def browser():
    if _PW["browser"] is None:
        from playwright.sync_api import sync_playwright
        _PW["pw"] = sync_playwright().start()
        _PW["browser"] = _PW["pw"].chromium.launch(headless=UI_HEADLESS)
    return _PW["browser"]


def shutdown():
    if _PW["browser"] is not None:
        _PW["browser"].close()
        _PW["pw"].stop()
        _PW["browser"] = None
        _PW["pw"] = None


class Session:
    """One browser context (fresh, no stored state) and its page."""

    def __init__(self, base=None):
        self.base = (base or UI_URL).rstrip("/")
        self.context = browser().new_context(accept_downloads=True, viewport={"width": 1400, "height": 1000})
        self.context.set_default_timeout(UI_WAIT)
        self.page = self.context.new_page()
        self.requests = []
        self.page.on("request", lambda r: self.requests.append((r.method, r.url)))
        self.user = None

    def close(self):
        try:
            self.context.close()
        except Exception:
            pass

    # ------------------------------------------------------------ navigation and login

    def goto(self, path):
        self.page.goto(self.base + path if path.startswith("/") else path)
        self.settle()

    def settle(self):
        try:
            self.page.wait_for_load_state("networkidle", timeout=UI_WAIT)
        except Exception:
            pass

    def on_login_page(self):
        try:
            self.page.get_by_label(ci("Username or email")).first.wait_for(timeout=UI_WAIT)
            return True
        except Exception:
            return False

    def fill_login(self, user, password=None):
        p = self.page
        p.get_by_label(ci("Username or email")).first.fill(user)
        p.get_by_label("Password", exact=True).first.fill(password or password_of(user))
        p.get_by_role("button", name=ci("Sign in")).first.click()
        self.settle()

    def login(self, user, path=None):
        """Log in as user and end on path (or wherever the UI lands). Applicants start at the public page
        and its 'Access the onboarding portal' button (D66); management users open the administration
        route a criterion names (SIMPL-246/AC3, SIMPL-24268/AC1), which starts the Keycloak login."""
        self.user = user
        if is_applicant_realm(user):
            self.goto(PUBLIC)
            self.page.get_by_text(ci("Access the onboarding portal")).first.click()
        else:
            self.goto(path or ADMIN)
        if not self.on_login_page():
            raise AssertionError(f"no Keycloak login page for {user}: {self.page.url}")
        self.fill_login(user)
        self.wait_url_not(r"/realms/")
        if path and is_applicant_realm(user):
            self.goto(path)
        return self

    def wait_url(self, pattern, timeout=None):
        self.page.wait_for_url(re.compile(pattern), timeout=timeout or UI_WAIT)

    def wait_url_not(self, pattern, timeout=None):
        rx = re.compile(pattern)
        self.page.wait_for_url(lambda u: not rx.search(u), timeout=timeout or UI_WAIT)
        self.settle()

    def path(self):
        url = self.page.url
        return re.sub(r"^https?://[^/]+", "", url).split("#")[0].split("?")[0]

    # ------------------------------------------------------------ finding things

    def text(self, text, timeout=None):
        """Wait until a visible text is on the page; returns the locator."""
        loc = self.page.get_by_text(text if isinstance(text, re.Pattern) else ci(text)).filter(visible=True).first
        loc.wait_for(state="visible", timeout=timeout or UI_WAIT)
        return loc

    def has_text(self, text, timeout=2000):
        try:
            self.text(text, timeout=timeout)
            return True
        except Exception:
            return False

    def no_text(self, text, timeout=None):
        """Wait until a text is not visible (any more)."""
        pat = text if isinstance(text, re.Pattern) else ci(text)
        self.page.get_by_text(pat).first.wait_for(state="hidden", timeout=timeout or UI_WAIT)

    def button(self, name, exact=False):
        pat = name if isinstance(name, re.Pattern) else (
            re.compile("^" + re.escape(name) + "$", re.I) if exact else ci(name))
        return self.page.get_by_role("button", name=pat).first

    def link(self, name):
        pat = name if isinstance(name, re.Pattern) else ci(name)
        return self.page.get_by_role("link", name=pat).first

    def clickable(self, name):
        """A button or a link with this visible name."""
        pat = name if isinstance(name, re.Pattern) else ci(name)
        return self.page.get_by_role("button", name=pat).or_(self.page.get_by_role("link", name=pat)).first

    def click(self, name):
        loc = self.clickable(name)
        loc.wait_for(state="visible")
        loc.click()
        self.settle()

    def field(self, label):
        pat = label if isinstance(label, re.Pattern) else ci(label)
        return self.page.get_by_label(pat).first

    def dialog(self):
        loc = self.page.get_by_role("dialog").or_(self.page.get_by_role("alertdialog")).first
        loc.wait_for(state="visible")
        return loc

    def dialog_gone(self):
        self.page.get_by_role("dialog").or_(self.page.get_by_role("alertdialog")).first.wait_for(
            state="hidden", timeout=UI_WAIT)

    def table_headers(self, table=None):
        t = table or self.page.get_by_role("table").first
        t.wait_for(state="visible")
        return [re.sub(r"[\s▲▼↑↓]+", " ", h).strip()
                for h in t.get_by_role("columnheader").all_inner_texts()]

    def rows(self, table=None):
        t = table or self.page.get_by_role("table").first
        t.wait_for(state="visible")
        body_rows = t.get_by_role("row").all()
        return [r for r in body_rows if r.get_by_role("cell").count() > 0]

    def row_with(self, text, table=None):
        t = table or self.page.get_by_role("table").first
        loc = t.get_by_role("row").filter(has_text=text if isinstance(text, re.Pattern) else ci(text)).first
        loc.wait_for(state="visible")
        return loc

    def body(self):
        return self.page.inner_text("body")

    def wait_body(self, predicate, timeout=None, message="page content"):
        """Poll the page text until predicate(text) holds."""
        import time
        end = time.time() + (timeout or UI_WAIT) / 1000
        last = ""
        while time.time() < end:
            try:
                last = self.body()
                if predicate(last):
                    return last
            except Exception:
                pass
            self.page.wait_for_timeout(300)
        raise AssertionError(f"{message} not shown; page text: {last[:600]}")

    def calls(self, method, pattern):
        rx = re.compile(pattern)
        return [u for m, u in self.requests if m == method and rx.search(u)]

    def mark(self):
        self.requests.clear()

    # ------------------------------------------------------------ accessibility

    def axe(self):
        """Runs axe-core for WCAG 2.0 and 2.1 A and AA; returns the violations."""
        from axe_playwright_python.sync_playwright import Axe
        result = Axe().run(self.page, options={"runOnly": {"type": "tag", "values":
                                                         ["wcag2a", "wcag2aa", "wcag21a", "wcag21aa"]}})
        return result.response.get("violations", [])


def new_session(base=None):
    return Session(base)
