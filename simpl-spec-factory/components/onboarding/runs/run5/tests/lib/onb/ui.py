"""Browser helpers of the UI steps (Playwright for Python, build profile tests.harness).

Isolation rules:
- Every scenario gets a new browser context: no cookies, no storage, no stored session (no storage_state
  and no persistent profile). The browser process is shared by the run, the sessions are not.
- Pages are found by the visible texts, labels and column names the criteria and decisions give, through
  roles and accessible names. No CSS class, test id or element id of the build is used. The only routes
  used are the ones the specs name (see ROUTES); every other page is reached by clicking.
- Every check waits for its expected state with a timeout (UI_WAIT_SECONDS): a page may read its data
  again after an action before it shows the final text (lesson of Off-boarding run 6).
"""
import os
import re
import time

from . import config

UI_URL = config._env("UI_URL", "http://localhost:4633").rstrip("/")
EIDAS_OFF_UI_URL = config._env("EIDAS_OFF_UI_URL", "http://localhost:4634").rstrip("/")
WAIT_MS = int(float(config._env("UI_WAIT_SECONDS", "15")) * 1000)
HEADLESS = config._env("UI_HEADLESS", "1") != "0"
SLOW_MO = int(config._env("UI_SLOW_MO_MS", "0"))

# Routes named by the specs (no route is taken from the build):
#   /                                                D66 (public start page)
#   /onboarding/application/onboarding-requests      SIMPL-22676 (applicant request list)
#   /onboarding/application/onboarding-requests/{id} SIMPL-22676/AC3 (applicant request detail)
#   /onboarding/application/request                  SIMPL-23304, D67 (legacy creation route)
#   /onboarding/application/additional-request       SIMPL-22676/AC4 (legacy route)
#   /onboarding/administration                       SIMPL-24268 (NOTARY request list)
#   /onboarding/administration/{id}                  SIMPL-24268 (NOTARY request detail)
#   /onboarding/administration/management/onboarding-procedures   SIMPL-246 note (1) (template pages)
ROUTES = {
    "start": config._env("UI_ROUTE_START", "/"),
    "applicant_list": config._env("UI_ROUTE_APPLICANT_LIST", "/onboarding/application/onboarding-requests"),
    "applicant_detail": config._env("UI_ROUTE_APPLICANT_DETAIL", "/onboarding/application/onboarding-requests/{id}"),
    "admin_list": config._env("UI_ROUTE_ADMIN_LIST", "/onboarding/administration"),
    "admin_detail": config._env("UI_ROUTE_ADMIN_DETAIL", "/onboarding/administration/{id}"),
    "templates": config._env("UI_ROUTE_TEMPLATES", "/onboarding/administration/management/onboarding-procedures"),
}

_PW = None
_BROWSER = None


def browser():
    global _PW, _BROWSER
    if _BROWSER is None:
        from playwright.sync_api import sync_playwright
        _PW = sync_playwright().start()
        _BROWSER = _PW.chromium.launch(headless=HEADLESS, slow_mo=SLOW_MO)
    return _BROWSER


def shutdown():
    global _PW, _BROWSER
    if _BROWSER is not None:
        try:
            _BROWSER.close()
        finally:
            _PW.stop()
            _BROWSER = _PW = None


def new_session(context):
    """A fresh browser context and page: no cookies, no storage, nothing from earlier scenarios."""
    close_session(context)
    from playwright.sync_api import expect
    expect.set_options(timeout=WAIT_MS)
    bctx = browser().new_context(accept_downloads=True, storage_state=None, viewport={"width": 1400, "height": 1000})
    bctx.set_default_timeout(WAIT_MS)
    page = bctx.new_page()
    context.bctx = bctx
    context.page = page
    context.ui_calls = []
    context.ui_downloads = []
    context.ui_user = None
    page.on("request", lambda r: context.ui_calls.append(
        {"method": r.method, "url": r.url, "body": _safe_body(r)}))
    page.on("download", lambda d: context.ui_downloads.append(d))
    return page


def _safe_body(req):
    try:
        return req.post_data
    except Exception:  # binary bodies
        return None


def close_session(context):
    bctx = getattr(context, "bctx", None)
    if bctx is not None:
        try:
            bctx.close()
        except Exception:
            pass
    context.bctx = None
    context.page = None


def base(context):
    return getattr(context, "ui_base", None) or UI_URL


def url(context, route, **kw):
    path = ROUTES[route].format(**kw) if kw else ROUTES[route]
    return base(context) + path


def path_of(page_url):
    from urllib.parse import urlparse
    return urlparse(page_url).path.rstrip("/") or "/"


def settle(page, ms=400):
    """Let a navigation or a click end its network calls (best effort, never fails)."""
    try:
        page.wait_for_load_state("networkidle", timeout=WAIT_MS)
    except Exception:
        pass
    if ms:
        page.wait_for_timeout(ms)


def rx(text, whole=False):
    """Case-insensitive regex for a visible text, with flexible white space."""
    body = r"\s+".join(re.escape(p) for p in text.split())
    return re.compile(rf"^\s*{body}\s*$" if whole else body, re.I)


def norm(text):
    return re.sub(r"\s+", " ", text or "").strip()


def wait_until(fn, timeout_ms=None, interval=0.3, message="condition"):
    """Poll a Python check until it holds (returns truthy) or the time is up."""
    deadline = time.time() + (timeout_ms or WAIT_MS) / 1000.0
    last_exc = None
    while True:
        try:
            value = fn()
            if value:
                return value
        except Exception as exc:  # noqa: BLE001 - retried until the deadline
            last_exc = exc
        if time.time() >= deadline:
            if last_exc:
                raise AssertionError(f"{message} (last error: {last_exc})")
            raise AssertionError(message)
        time.sleep(interval)


def fixture_path(name):
    here = os.path.dirname(os.path.abspath(__file__))
    return os.path.join(here, "..", "..", "fixtures", "documents", name)
