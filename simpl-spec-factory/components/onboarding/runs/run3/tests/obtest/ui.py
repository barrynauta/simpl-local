"""Browser layer of the UI steps (step 60): Playwright for Python, one browser per run, one
new browser context per scenario (no stored session, no storage state is ever loaded).

Elements are found by the visible texts, labels and column names that the decisions and the
acceptance criteria give, never by test ids or CSS classes of one build. Generic HTML and
WAI-ARIA semantics (a button, a label bound to a field, a table header, a dialog, a tab) are
used to read those texts. Routes are used only where a decision or a criterion names them
(the applicant pages of D2, D67 and SIMPL-22676/23304; the public start page of D66).
"""
import os
import re
import time

import yaml
from playwright.sync_api import sync_playwright, TimeoutError as PWTimeout

from . import auth, config

UI_TIMEOUT_MS = int(float(config.env("UI_TIMEOUT_SECONDS", "10")) * 1000)
HEADLESS = config.env("UI_HEADED") is None
KEYCLOAK_BASE = config.TOKEN_URL.split("/realms/")[0]

# Applicant routes named by the criteria and decisions (D2, D67, SIMPL-22676, SIMPL-23304).
ROUTE_LIST = "/onboarding/application/onboarding-requests"
ROUTE_CREATE = "/onboarding/application/create-onboarding-request"
ROUTE_DETAIL = "/onboarding/application/onboarding-requests/{id}"

PT_LABELS = {"CONSUMER": "Consumer", "DATA_PROVIDER": "Data Provider",
             "INFRASTRUCTURE_PROVIDER": "Infrastructure Provider",
             "APPLICATION_PROVIDER": "Application Provider"}           # D33
STATUS_LABELS = {"IN_PROGRESS": "In progress", "EVALUATING": "Evaluating", "IN_REVIEW": "In review",
                 "APPROVED": "Approved", "REJECTED": "Rejected"}       # D28

_pw = None
_browser = None


# ---- browser lifecycle -----------------------------------------------------------------

def browser():
    global _pw, _browser
    if _browser is None:
        _pw = sync_playwright().start()
        _browser = _pw.chromium.launch(headless=HEADLESS)
    return _browser


def shutdown():
    global _pw, _browser
    try:
        if _browser:
            _browser.close()
        if _pw:
            _pw.stop()
    finally:
        _pw = _browser = None


class Session:
    """One browser context and page, with the API calls the page made."""

    def __init__(self, ui_base):
        self.ui_base = ui_base.rstrip("/")
        self.ctx = browser().new_context(accept_downloads=True, timezone_id="UTC", locale="en-GB",
                                          viewport={"width": 1400, "height": 1000})
        self.ctx.set_default_timeout(UI_TIMEOUT_MS)
        self.page = self.ctx.new_page()
        self.calls = []          # (method, url, status)
        self.created_ids = []    # ids returned by createOnboardingRequest
        self.dialogs = []        # native dialogs seen (message, type)
        self.page.on("response", self._on_response)
        self.page.on("dialog", self._on_dialog)
        self.pending_native = None

    def _on_response(self, resp):
        try:
            req = resp.request
            self.calls.append((req.method, req.url, resp.status))
            if req.method == "POST" and re.search(r"/onboardingRequests/?$", req.url.split("?")[0]) \
                    and resp.status == 201:
                body = resp.json()
                if isinstance(body, dict) and body.get("id"):
                    self.created_ids.append(body["id"])
        except Exception:  # noqa: BLE001 - observation never breaks the page
            pass

    def _on_dialog(self, dialog):
        # Native confirm(): kept open so the scenario's next step can accept or cancel it.
        self.dialogs.append((dialog.message, dialog.type))
        self.pending_native = dialog

    def close(self):
        try:
            self.ctx.close()
        except Exception:  # noqa: BLE001
            pass


def new_session(context):
    old = getattr(context, "ui", None)
    if old:
        old.close()
    context.ui = Session(context.ui_base)
    return context.ui


def session(context):
    return getattr(context, "ui", None) or new_session(context)


def page(context):
    return session(context).page


def settle(pg, ms=300):
    try:
        pg.wait_for_load_state("networkidle", timeout=UI_TIMEOUT_MS)
    except PWTimeout:
        pass
    pg.wait_for_timeout(ms)


def goto(context, path):
    s = session(context)
    s.page.goto(s.ui_base + path)
    settle(s.page)


# ---- Keycloak (D3, D26) ------------------------------------------------------------------

def on_keycloak(pg):
    return pg.url.startswith(KEYCLOAK_BASE) and "/realms/" in pg.url


def wait_keycloak(pg):
    deadline = time.time() + UI_TIMEOUT_MS / 1000
    while time.time() < deadline:
        if on_keycloak(pg) and pg.locator("input[type=password]").count():
            return True
        pg.wait_for_timeout(200)
    return False


def keycloak_fill(pg, username, password):
    if not wait_keycloak(pg):
        raise AssertionError(f"the Keycloak login page is not shown (at {pg.url})")
    user_field = visible(pg.get_by_label(label_rx("Username or email"))) or \
        visible(pg.get_by_label(label_rx("Username")))
    user_field.fill(username)
    visible(pg.get_by_label(label_rx("Password"))).fill(password)
    pg.locator("input[type=password]").first.press("Enter")


def keycloak_register(pg, username, password):
    """Fills the Keycloak registration page (D3: username, first name, last name, e-mail,
    password) and sends it."""
    values = [("Username", username), ("Password", password), ("Confirm password", password),
              ("Email", f"{username}@example.org"), ("First name", "Reg"), ("Last name", "Test")]
    for label, val in values:
        f = visible(pg.get_by_label(label_rx(label)))
        if f is None:
            raise AssertionError(f"the Keycloak registration page has no field '{label}'")
        f.fill(val)
    visible(pg.get_by_label(label_rx("Confirm password"))).press("Enter")


def self_register(username, password):
    """A user without a Simpl role, made through the public registration of D3 (used when the
    Keycloak admin API is not available)."""
    ctx = browser().new_context()
    try:
        pg = ctx.new_page()
        pg.goto(config.UI_URL + "/")
        pg.get_by_role("button", name=label_rx("Access the onboarding portal")).click()
        wait_keycloak(pg)
        pg.get_by_role("link", name=re.compile(r"register", re.I)).click()
        pg.wait_for_load_state("networkidle")
        keycloak_register(pg, username, password)
        pg.wait_for_load_state("networkidle")
    finally:
        ctx.close()
    auth.register_password(username, password)
    return username


def start_login(context):
    """D66: the public start page is the only entry point; its button starts the login."""
    goto(context, "/")
    pg = page(context)
    button(pg, "Access the onboarding portal").click()
    wait_keycloak(pg)


def wait_back_in_ui(context):
    pg = page(context)
    base = session(context).ui_base
    deadline = time.time() + UI_TIMEOUT_MS / 1000 * 2
    while time.time() < deadline:
        if pg.url.startswith(base) and "state=" not in pg.url and "code=" not in pg.url:
            break
        pg.wait_for_timeout(200)
    settle(pg, 800)


def login(context, username):
    """A fresh session (no stored browser state) that logs in through the start page."""
    new_session(context)
    start_login(context)
    pg = page(context)
    keycloak_fill(pg, username, auth.password_of(username))
    wait_back_in_ui(context)
    if on_keycloak(pg):
        raise AssertionError(f"login of {username} did not return to the UI: {pg.url} "
                             f"{body_text(pg)[:300]}")


# ---- operations of the decided OpenAPI (D65) --------------------------------------------

_ops = None


def operations():
    global _ops
    if _ops is None:
        _ops = {}
        here = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
        base = os.path.join(here, "input", "specs", "api", "decided", "onboarding-be")
        for fname, prefix in (("onboarding-v1.yaml", "/v1"), ("onboarding-tier1-v2.yaml", "/tier1/v2"),
                              ("applicationinfo-v1.yaml", "/v1")):
            path = os.path.join(base, fname)
            if not os.path.exists(path):
                continue
            with open(path) as fh:
                spec = yaml.safe_load(fh)
            for p, item in (spec.get("paths") or {}).items():
                for method, op in item.items():
                    if not isinstance(op, dict) or "operationId" not in op:
                        continue
                    rx = re.sub(r"\\\{[^}]+\\\}", "[^/]+", re.escape(prefix + p))
                    _ops.setdefault(op["operationId"], []).append((method.upper(), re.compile(rx + "/?$")))
    return _ops


def matches(operation, method, url):
    path = url.split("?")[0].split("#")[0]
    for m, rx in operations().get(operation, []):
        if m == method and rx.search(path):
            return True
    return False


def called(context, operation):
    return [c for c in session(context).calls if matches(operation, c[0], c[1])]


def fail_operation(context, operation):
    """Routes the browser's calls of this operation to a 500 problem answer."""
    if operation not in operations():
        raise AssertionError(f"operation {operation} is not in the decided OpenAPI")
    pg = page(context)

    def handler(route):
        req = route.request
        if matches(operation, req.method, req.url):
            route.fulfill(status=500, content_type="application/problem+json",
                          body='{"type":"urn:problem-type:simpl:onboarding:internalError",'
                               '"title":"Internal error","status":500}')
        else:
            route.fallback()
    pg.route("**/*", handler)


# ---- reading the page --------------------------------------------------------------------

def norm(text):
    return re.sub(r"\s+", " ", text or "").strip()


def spelling(text):
    """Organisation and organization are the same word in the criteria and the build."""
    return re.sub(r"organi[sz]ation", "organi[sz]ation", text, flags=re.I)


def label_rx(label, prefix=False):
    core = spelling(re.escape(label).replace("\\ ", r"\s+"))
    tail = r"(\s*\*)?(\s*\(.*\))?\s*$" if not prefix else ""
    return re.compile(r"^\s*" + core + tail, re.I)


def body_text(pg, scope="body"):
    try:
        return norm(pg.locator(scope).first.inner_text(timeout=UI_TIMEOUT_MS))
    except PWTimeout:
        return ""


def main_text(pg):
    if pg.locator("main").count():
        return norm(pg.locator("main").first.inner_text())
    return body_text(pg)


def wait_for(predicate, timeout_ms=None, interval_ms=250, pg=None):
    deadline = time.time() + (timeout_ms or UI_TIMEOUT_MS) / 1000
    last = None
    while True:
        try:
            last = predicate()
            if last:
                return last
        except Exception:  # noqa: BLE001
            last = None
        if time.time() > deadline:
            return last
        if pg is not None:
            pg.wait_for_timeout(interval_ms)
        else:
            time.sleep(interval_ms / 1000)


def has_text(pg, text, scope="body", case=False):
    t = norm(text)
    body = body_text(pg, scope)
    return (t in body) if case else (t.lower() in body.lower())


def expect_text(pg, text, scope="body"):
    if not wait_for(lambda: has_text(pg, text, scope, case=True) or has_text(pg, text, scope), pg=pg):
        raise AssertionError(f"the page does not show the text '{text}'. Page: {body_text(pg)[:1200]}")


def expect_no_text(pg, text, scope="body", settle_ms=600):
    pg.wait_for_timeout(settle_ms)
    if has_text(pg, text, scope):
        raise AssertionError(f"the page shows the text '{text}', it should not")


def visible(loc):
    try:
        n = loc.count()
    except Exception:  # noqa: BLE001
        return None
    for i in range(n):
        el = loc.nth(i)
        try:
            if el.is_visible():
                return el
        except Exception:  # noqa: BLE001
            continue
    return None


def button(pg, label, scope=None):
    """A button or a link styled as one, by its visible text (case ignored)."""
    root = scope or pg
    rx = label_rx(label)
    loc = root.get_by_role("button", name=rx)
    if visible(loc):
        return visible(loc)
    loc2 = root.get_by_role("link", name=rx)
    if visible(loc2):
        return visible(loc2)
    return loc.first


def find_button(pg, label, scope=None, timeout_ms=None):
    root = scope or pg
    rx = label_rx(label)
    return wait_for(lambda: visible(root.get_by_role("button", name=rx)) or
                    visible(root.get_by_role("link", name=rx)), timeout_ms=timeout_ms, pg=pg)


def is_enabled(el):
    try:
        if el.is_disabled():
            return False
    except Exception:  # noqa: BLE001
        pass
    return (el.get_attribute("aria-disabled") or "false") != "true"


def field(pg, label, scope=None):
    """A form field by its label (an asterisk marking a required field is ignored)."""
    root = scope or pg
    return visible(root.get_by_label(label_rx(label)))


def find_field(pg, label, scope=None, timeout_ms=None):
    return wait_for(lambda: field(pg, label, scope), timeout_ms=timeout_ms, pg=pg)


def term_value(pg, label, scope=None):
    """Value of a 'label: value' pair shown as a description list, a labelled read-only field
    or a label element followed by its value."""
    root = scope or pg
    rx = label_rx(label)
    for loc in (root.locator("dt"), root.get_by_role("term")):
        n = loc.count()
        for i in range(n):
            el = loc.nth(i)
            if el.is_visible() and rx.search(norm(el.inner_text())):
                dd = el.locator("xpath=following-sibling::dd[1]")
                if dd.count():
                    return norm(dd.first.inner_text())
    f = field(pg, label, scope)
    if f is not None:
        try:
            return f.input_value()
        except Exception:  # noqa: BLE001
            return norm(f.inner_text())
    return None


def has_label(pg, label, scope=None):
    root = scope or pg
    rx = label_rx(label)
    if field(pg, label, scope) is not None:
        return True
    for loc in (root.locator("dt"), root.locator("label"), root.get_by_role("heading"),
                root.locator("th"), root.locator("legend")):
        n = loc.count()
        for i in range(n):
            el = loc.nth(i)
            try:
                if el.is_visible() and rx.search(norm(el.inner_text())):
                    return True
            except Exception:  # noqa: BLE001
                continue
    return False


def item_containing(pg, text, scope=None):
    """The innermost list item, table row or card that shows this text."""
    root = scope or pg
    loc = root.locator("li, tr, [role=listitem], [role=row], article, section").filter(has_text=text)
    best = None
    n = loc.count()
    for i in range(n):
        el = loc.nth(i)
        try:
            if not el.is_visible():
                continue
            size = len(el.inner_text())
        except Exception:  # noqa: BLE001
            continue
        if best is None or size < best[0]:
            best = (size, el)
    return best[1] if best else None


def find_item(pg, text, scope=None, timeout_ms=None):
    return wait_for(lambda: item_containing(pg, text, scope), timeout_ms=timeout_ms, pg=pg)


def dialog(pg):
    for role in ("dialog", "alertdialog"):
        d = visible(pg.get_by_role(role))
        if d:
            return d
    return None


def find_dialog(pg, timeout_ms=None):
    return wait_for(lambda: dialog(pg), timeout_ms=timeout_ms, pg=pg)


CANCEL_RX = re.compile(r"^\s*(cancel|no|close|back|dismiss|×|x)\b", re.I)


def dialog_buttons(d):
    out = []
    loc = d.get_by_role("button")
    for i in range(loc.count()):
        b = loc.nth(i)
        if b.is_visible():
            out.append((norm(b.inner_text()) or (b.get_attribute("aria-label") or ""), b))
    return out


def confirm_dialog(context):
    s = session(context)
    if s.pending_native:
        s.pending_native.accept()
        s.pending_native = None
        settle(s.page)
        return
    d = find_dialog(s.page)
    if not d:
        raise AssertionError("no confirmation dialog is shown")
    candidates = [b for name, b in dialog_buttons(d) if name and not CANCEL_RX.search(name)]
    if not candidates:
        raise AssertionError("the dialog has no confirm button")
    candidates[-1].click()
    settle(s.page, 600)


def cancel_dialog(context):
    s = session(context)
    if s.pending_native:
        s.pending_native.dismiss()
        s.pending_native = None
        settle(s.page)
        return
    d = find_dialog(s.page)
    if not d:
        raise AssertionError("no confirmation dialog is shown")
    for name, b in dialog_buttons(d):
        if re.search(r"^\s*(cancel|no)\b", name, re.I):
            b.click()
            settle(s.page)
            return
    s.page.keyboard.press("Escape")
    settle(s.page)


def dialog_text(context):
    s = session(context)
    if s.pending_native:
        return norm(s.pending_native.message)
    d = find_dialog(s.page)
    return norm(d.inner_text()) if d else None


def submit_form_of(el):
    """Submits the form a filter field belongs to (Enter in a search form)."""
    ok = el.evaluate("e => { const f = e.form || e.closest('form'); if (f) { f.requestSubmit(); return true } return false }")
    if not ok:
        el.press("Enter")


def choose(el, value):
    """Fills a text field or selects the option with this visible label in a select."""
    tag = el.evaluate("e => e.tagName.toLowerCase()")
    if tag == "select":
        opts = el.locator("option")
        for i in range(opts.count()):
            if label_rx(value).search(norm(opts.nth(i).inner_text())):
                el.select_option(index=i)
                return
        raise AssertionError(f"the field offers no option '{value}': {options_of(el)}")
    role = (el.get_attribute("role") or "").lower()
    if role in ("combobox", "listbox") and tag != "input":
        el.click()
        pg = el.page
        opt = visible(pg.get_by_role("option", name=label_rx(value)))
        if not opt:
            raise AssertionError(f"the field offers no option '{value}'")
        opt.click()
        return
    el.fill(value)


def reset_other_filters(el):
    """Puts the other fields of the same filter form back to their first option or empty."""
    el.evaluate("""e => { const f = e.form || e.closest('form'); if (!f) return;
        for (const x of f.elements) { if (x === e) continue;
          if (x.tagName === 'SELECT') { x.selectedIndex = 0; x.dispatchEvent(new Event('change', {bubbles: true})); }
          else if (x.tagName === 'INPUT' && (x.type === 'text' || x.type === 'search' || x.type === 'email') && x.value) {
            x.value = ''; x.dispatchEvent(new Event('input', {bubbles: true})); } } }""")


def options_of(el):
    tag = el.evaluate("e => e.tagName.toLowerCase()")
    if tag == "select":
        out = []
        opts = el.locator("option")
        for i in range(opts.count()):
            o = opts.nth(i)
            if o.get_attribute("disabled") is not None and not (o.get_attribute("value") or "").strip():
                continue          # a placeholder such as 'Select a participant type'
            if not (o.get_attribute("value") or "").strip() and o.get_attribute("value") is not None:
                continue
            out.append(norm(o.inner_text()))
        return out
    el.click()
    pg = el.page
    pg.wait_for_timeout(300)
    loc = pg.get_by_role("option")
    out = [norm(loc.nth(i).inner_text()) for i in range(loc.count()) if loc.nth(i).is_visible()]
    pg.keyboard.press("Escape")
    return out


def is_required(el):
    if el.get_attribute("required") is not None or el.get_attribute("aria-required") == "true":
        return True
    lab = el.evaluate("e => (e.labels && e.labels[0] && e.labels[0].innerText) || ''")
    return "*" in (lab or "")


# ---- tables ------------------------------------------------------------------------------

def table(pg):
    return visible(pg.locator("table")) or visible(pg.get_by_role("table")) or visible(pg.get_by_role("grid"))


def headers(pg):
    t = table(pg)
    if not t:
        return []
    loc = t.get_by_role("columnheader")
    return [norm(loc.nth(i).inner_text()) for i in range(loc.count())]


def header_cell(pg, column):
    t = table(pg)
    if not t:
        return None
    loc = t.get_by_role("columnheader")
    for i in range(loc.count()):
        if label_rx(column).search(norm(loc.nth(i).inner_text())):
            return loc.nth(i)
    return None


def column_index(pg, column):
    for i, h in enumerate(headers(pg)):
        if label_rx(column).search(h):
            return i
    raise AssertionError(f"the table has no column '{column}': {headers(pg)}")


def data_rows(pg):
    """Rows of the table body that hold data (not the header and not an empty-state row)."""
    t = table(pg)
    if not t:
        return []
    ncol = max(1, len(headers(pg)))
    out = []
    loc = t.get_by_role("row")
    for i in range(loc.count()):
        r = loc.nth(i)
        if r.get_by_role("columnheader").count():
            continue
        cells = r.get_by_role("cell")
        if cells.count() < min(ncol, 2):
            continue
        out.append(r)
    return out


def row_cells(row):
    cells = row.get_by_role("cell")
    return [norm(cells.nth(i).inner_text()) for i in range(cells.count())]


def row_for(pg, text):
    for r in data_rows(pg):
        if text.lower() in norm(r.inner_text()).lower():
            return r
    return None


def wait_table(pg):
    wait_for(lambda: table(pg), pg=pg)
    settle(pg, 300)


# ---- dates -------------------------------------------------------------------------------

MONTHS = ["January", "February", "March", "April", "May", "June", "July", "August",
          "September", "October", "November", "December"]


def date_forms(iso_text):
    """The ways one instant may be written on a page (the browser runs in UTC): no decision
    fixes the date format, so any common form of the same day counts."""
    import datetime as dt
    s = iso_text.replace("Z", "+00:00")
    try:
        d = dt.datetime.fromisoformat(s)
    except ValueError:
        d = dt.datetime.fromisoformat(s[:19])
    if d.tzinfo:
        d = d.astimezone(dt.timezone.utc)
    day, mon, year = d.day, d.month, d.year
    m3, mf = MONTHS[mon - 1][:3], MONTHS[mon - 1]
    return {f"{year}-{mon:02d}-{day:02d}", f"{day:02d}/{mon:02d}/{year}", f"{mon:02d}/{day:02d}/{year}",
            f"{day}/{mon}/{year}", f"{mon}/{day}/{year}", f"{day} {m3} {year}", f"{day} {mf} {year}",
            f"{m3} {day}, {year}", f"{mf} {day}, {year}", f"{day:02d}.{mon:02d}.{year}",
            f"{day:02d} {m3} {year}", f"{day:02d}-{mon:02d}-{year}"}


def shows_date(text, iso_text):
    return any(f in text for f in date_forms(iso_text))


DATE_RX = re.compile(r"\d{4}-\d{2}-\d{2}|\d{1,2}[/.\-]\d{1,2}[/.\-]\d{4}|\d{1,2} [A-Z][a-z]{2,8} \d{4}|"
                     r"[A-Z][a-z]{2,8} \d{1,2}, \d{4}")


# ---- accessibility -----------------------------------------------------------------------

def axe_check(pg):
    """WCAG 2.1 AA check with axe-core; returns the list of violations."""
    from axe_playwright_python.sync_playwright import Axe
    results = Axe().run(pg, options={"runOnly": {"type": "tag",
                                                 "values": ["wcag2a", "wcag2aa", "wcag21a", "wcag21aa"]}})
    return results.response.get("violations", [])
