"""Browser helpers for the @ui scenarios (Playwright for Python, Chromium, headless).

Every scenario starts a new browser context: no stored cookies, no storage state, no Keycloak session. Elements are
found by the visible texts, labels and column names that the decisions and criteria give. The routes used are the
ones the specs name: '/' (D66), '/onboarding/application/...' (SIMPL-22676, SIMPL-23304, SIMPL-31308),
'/onboarding/administration' and '/onboarding/administration/{id}' (SIMPL-24268) and
'/onboarding/administration/management/onboarding-procedures' (SIMPL-246). Keycloak pages use Keycloak's own
standard labels (D3: registration and login are Keycloak pages)."""
import os
import re
import time

from . import config as C
from .api import Failure

PUBLIC = "/"
APPLICANT_LIST = "/onboarding/application/onboarding-requests"
APPLICANT_CREATE = "/onboarding/application/create-onboarding-request"
ADMIN_LIST = "/onboarding/administration"
TEMPLATES = "/onboarding/administration/management/onboarding-procedures"

# D33 labels and D28 labels (as settled: the upper case labels)
PTYPE_LABEL = {"CONSUMER": "Consumer", "DATA_PROVIDER": "Data Provider",
               "INFRASTRUCTURE_PROVIDER": "Infrastructure Provider", "APPLICATION_PROVIDER": "Application Provider"}
STATUS_LABEL = {"IN_PROGRESS": "IN PROGRESS", "EVALUATING": "EVALUATING", "IN_REVIEW": "IN REVIEW",
                "APPROVED": "APPROVED", "REJECTED": "REJECTED"}

TIMEOUT_MS = int(float(os.environ.get("UI_TIMEOUT_SECONDS", "15")) * 1000)
HEADLESS = os.environ.get("UI_HEADED", "") == ""

_pw = None
_browser = None
_last_page = None   # Playwright's sync API handles page events only inside its own calls: waits sleep through it


def browser():
    global _pw, _browser
    if _browser is None:
        from playwright.sync_api import sync_playwright
        _pw = sync_playwright().start()
        _browser = _pw.chromium.launch(headless=HEADLESS)
    return _browser


def shutdown():
    global _pw, _browser
    try:
        if _browser is not None:
            _browser.close()
        if _pw is not None:
            _pw.stop()
    finally:
        _browser, _pw = None, None


class Session:
    """One browser context (no stored session) with its page, the network calls it made and its downloads."""

    def __init__(self, base):
        self.base = base.rstrip("/")
        self.ctx = browser().new_context(accept_downloads=True, storage_state=None, locale="en-GB",
                                         viewport={"width": 1400, "height": 1000})
        self.ctx.set_default_timeout(TIMEOUT_MS)
        self.page = self.ctx.new_page()
        global _last_page
        _last_page = self.page
        self.calls = []
        self.downloads = []
        self.user = None
        self.responses = []
        self.page.on("request", self._on_request)
        self.page.on("response", self._on_response)
        self.page.on("download", lambda d: self.downloads.append(d))

    def _on_request(self, r):
        if r.resource_type in ("xhr", "fetch"):
            try:
                body = r.post_data
            except Exception:  # binary bodies
                body = None
            self.calls.append((r.method, r.url, body))

    def _on_response(self, r):
        if r.request.resource_type in ("xhr", "fetch") and r.request.method != "GET":
            try:
                body = r.text()[:400]
            except Exception:
                body = ""
            self.responses.append((r.request.method, r.url, r.status, body))

    def close(self):
        try:
            self.ctx.close()
        except Exception:
            pass


def session(context, base=None, fresh=False):
    s = getattr(context, "ui", None)
    if s is None or fresh or (base and s.base != base.rstrip("/")):
        if s is not None:
            s.close()
        s = Session(base or C.UI_URL)
        context.ui = s
    return s


def page(context):
    s = getattr(context, "ui", None)
    if s is None:
        raise Failure("no browser session in this scenario yet")
    return s.page


def settle(pg, ms=400):
    try:
        pg.wait_for_load_state("networkidle", timeout=TIMEOUT_MS)
    except Exception:
        pass
    pg.wait_for_timeout(ms)


def goto(context, path):
    s = session(context)
    s.page.goto(s.base + path)
    settle(s.page)
    return s.page


def path_of(pg):
    m = re.match(r"https?://[^/]+(/[^?#]*)?", pg.url)
    return (m.group(1) or "/") if m else pg.url


def on_keycloak(pg, realm=None):
    if "/auth/realms/" not in pg.url and "/realms/" not in pg.url:
        return False
    return realm is None or f"/realms/{realm}/" in pg.url


def pause(ms):
    if _last_page is not None and not _last_page.is_closed():
        _last_page.wait_for_timeout(ms)
    else:
        time.sleep(ms / 1000)


def wait_until(fn, timeout_s=None, every_ms=300, what="condition"):
    deadline = time.time() + (timeout_s if timeout_s is not None else TIMEOUT_MS / 1000)
    last = None
    while time.time() < deadline:
        try:
            last = fn()
            if last:
                return last
        except Exception as e:  # keep polling
            last = e
        pause(every_ms)
    raise Failure(f"timed out waiting for {what} (last: {last})")


def wait_path(pg, want, timeout_s=None):
    if isinstance(want, str):
        ok = lambda: path_of(pg).rstrip("/") == want.rstrip("/")
    else:
        ok = lambda: bool(want.search(path_of(pg)))
    try:
        wait_until(ok, timeout_s, what=f"path {want}")
    except Failure:
        raise Failure(f"expected to be on {want if isinstance(want, str) else want.pattern}, but the browser is on {pg.url}")
    settle(pg)


# ---------------------------------------------------------------- Keycloak

def kc_fill_login(pg, user, password):
    pg.get_by_label("Username or email").fill(user)
    pg.get_by_label("Password", exact=True).fill(password)
    pg.get_by_role("button", name=re.compile(r"^\s*sign in\s*$", re.I)).click()
    settle(pg)


def kc_login_and_return(context, user, password=None):
    s = session(context)
    pg = s.page
    if not on_keycloak(pg):
        raise Failure(f"expected the Keycloak login page, the browser is on {pg.url}")
    kc_fill_login(pg, user, password or user + C.PASSWORD_SUFFIX)
    wait_until(lambda: not on_keycloak(pg), what=f"the return from Keycloak after the login of {user}")
    settle(pg, 800)
    s.user = user


def is_applicant(user):
    return user in C.APPLICANT_USERS or user.startswith("ui")


def login(context, user, base=None):
    """New browser context, then the login the decisions give: applicants through the public page button
    'Access the onboarding portal' (D66), authority users by opening the administration dashboard (SIMPL-24268),
    which sends them to the Keycloak page of the authority realm."""
    s = session(context, base or C.UI_URL, fresh=True)
    pg = s.page
    if is_applicant(user):
        pg.goto(s.base + PUBLIC)
        settle(pg)
        portal_button(pg).click()
    else:
        pg.goto(s.base + ADMIN_LIST)
    wait_until(lambda: on_keycloak(pg), what="the Keycloak login page")
    settle(pg)
    kc_login_and_return(context, user)
    return pg


def ensure_user(context, user, base=None):
    s = getattr(context, "ui", None)
    if s is None or s.user != user or (base and s.base != base.rstrip("/")):
        login(context, user, base)
    return page(context)


def portal_button(pg):
    return pg.get_by_role("button", name="Access the onboarding portal").or_(
        pg.get_by_role("link", name="Access the onboarding portal")).first


# ---------------------------------------------------------------- finding things by visible text

CLICKABLE_ROLES = ("button", "link", "menuitem", "tab", "option", "radio", "checkbox")


def by_name(scope, name, roles=CLICKABLE_ROLES, exact=True):
    """The first visible element with one of the roles and this accessible name (exact, then case-insensitive)."""
    pattern = name if isinstance(name, re.Pattern) else None
    for attempt in (0, 1):
        for role in roles:
            if pattern is not None:
                loc = scope.get_by_role(role, name=pattern)
            elif attempt == 0:
                loc = scope.get_by_role(role, name=name, exact=exact)
            else:
                loc = scope.get_by_role(role, name=re.compile(r"^\s*" + re.escape(name) + r"\s*$", re.I))
            for i in range(loc.count()):
                el = loc.nth(i)
                try:
                    if el.is_visible():
                        return el
                except Exception:
                    continue
        if pattern is not None:
            break
    return None


def find(scope, name, roles=CLICKABLE_ROLES, timeout_s=None):
    found = None

    def look():
        nonlocal found
        found = by_name(scope, name, roles)
        return found is not None
    try:
        wait_until(look, timeout_s, what=f"'{name}'")
    except Failure:
        raise Failure(f"no visible {'/'.join(roles)} named '{getattr(name, 'pattern', name)}'")
    return found


def click(context_or_page, name, roles=CLICKABLE_ROLES, scope=None):
    pg = context_or_page if hasattr(context_or_page, "goto") else page(context_or_page)
    el = find(scope or pg, name, roles)
    el.click()
    settle(pg)
    return el


def is_enabled(el):
    if el.is_disabled():
        return False
    return (el.get_attribute("aria-disabled") or "").lower() != "true"


def main(pg):
    m = pg.locator("main")
    return m.first if m.count() else pg.locator("body")


def text_of(pg):
    return re.sub(r"\s+", " ", main(pg).inner_text())


def see_text(pg, text, timeout_s=None, scope=None):
    scope = scope or pg
    needle = text if isinstance(text, re.Pattern) else re.compile(re.escape(text), re.I)

    def look():
        loc = scope.get_by_text(needle)
        return any(loc.nth(i).is_visible() for i in range(min(loc.count(), 20)))
    try:
        wait_until(look, timeout_s, what=f"text {text}")
    except Failure:
        raise Failure(f"the text '{getattr(text, 'pattern', text)}' is not shown on {pg.url}; the page says: "
                      f"{text_of(pg)[:700]}")


def not_see_text(pg, text, scope=None):
    scope = scope or pg
    needle = text if isinstance(text, re.Pattern) else re.compile(re.escape(text), re.I)
    loc = scope.get_by_text(needle)
    shown = [loc.nth(i) for i in range(min(loc.count(), 20)) if loc.nth(i).is_visible()]
    if shown:
        raise Failure(f"the text '{getattr(text, 'pattern', text)}' is shown: {shown[0].inner_text()[:200]}")


_MARK = 0


def _mark(pg, js, arg):
    """Runs a finder in the page that returns an element; marks it with a data attribute and returns a locator."""
    global _MARK
    _MARK += 1
    key = f"m{_MARK}"
    found = pg.evaluate(f"""([arg, key]) => {{ const el = ({js})(arg); if (!el) return false;
        el.setAttribute('data-uitest-mark', key); return true; }}""", [arg, key])
    if not found:
        return None
    return pg.locator(f"[data-uitest-mark='{key}']")


LABEL_JS = r"""(a) => {
  const norm = s => (s || '').replace(/[\s*:]+/g, ' ').trim().toLowerCase().replace(/organization/g, 'organisation').replace(/e-mail/g, 'email');
  const want = new RegExp(a.re, 'i');
  const controls = 'input:not([type=hidden]):not([type=file]), select, textarea, [role=combobox], [role=textbox], [contenteditable=true]';
  const visible = el => !!(el.offsetWidth || el.offsetHeight || el.getClientRects().length);
  const cands = [];
  for (const el of document.querySelectorAll('label, legend, span, div, p, dt, th, strong, b, h2, h3, h4, mat-label')) {
    if (!visible(el)) continue;
    let own = '';
    for (const n of el.childNodes) if (n.nodeType === 3) own += n.textContent;
    if (el.tagName === 'LABEL' || el.tagName === 'MAT-LABEL') own = el.textContent;
    if (want.test(norm(own))) cands.push(el);
  }
  const pick = a.last ? cands.reverse() : cands;
  for (const el of pick) {
    if (el.tagName === 'LABEL' && el.control) return el.control;
    const inside = el.querySelector(controls);
    if (inside) return inside;
    // the next control in document order
    const all = Array.from(document.querySelectorAll(controls)).filter(visible);
    for (const c of all) {
      if (el.compareDocumentPosition(c) & Node.DOCUMENT_POSITION_FOLLOWING) return c;
    }
  }
  return null;
}"""


def norm_label(text):
    t = re.sub(r"[\s*:]+", " ", text).strip().lower().replace("organization", "organisation").replace("e-mail", "email")
    return t


def field(pg, label, last=False, timeout_s=None, scope_required=True):
    """The form control of a visible label text: the associated control (get_by_label) first, else the first control
    that follows the label text. Spelling variants organisation/organization and e-mail/email are the same label."""
    if isinstance(label, re.Pattern):
        rx = label.pattern
    else:
        rx = r"^" + re.escape(norm_label(label)) + r"(\s*\(i\)|\s*\?)?$"
    found = None

    def look():
        nonlocal found
        if not isinstance(label, re.Pattern):
            words = [w.replace("organisation", "organi[sz]ation") for w in norm_label(label).split(" ")]
            loc = pg.get_by_label(re.compile(r"^\s*" + r"\s+".join(words) + r"[\s*:]*(\(i\)|\?|ⓘ)?\s*$", re.I))
            vis = [loc.nth(i) for i in range(loc.count()) if loc.nth(i).is_visible()]
            if vis:
                found = vis[-1] if last else vis[0]
                return True
        found = _mark(pg, LABEL_JS, {"re": rx, "last": last})
        return found is not None
    try:
        wait_until(look, timeout_s, what=f"field {label}")
    except Failure:
        if scope_required:
            raise Failure(f"no form field with the label '{getattr(label, 'pattern', label)}' on {pg.url}")
        return None
    return found


def has_field(pg, label):
    return field(pg, label, timeout_s=2, scope_required=False) is not None


BLOCK_JS = r"""(a) => {
  const visible = el => !!(el.offsetWidth || el.offsetHeight || el.getClientRects().length);
  const root = document.querySelector('main') || document.body;
  let start = null;
  // an element whose own text contains the name, or an input whose value is the name
  const walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT);
  while (walker.nextNode()) {
    const n = walker.currentNode;
    if (n.textContent.includes(a.name) && visible(n.parentElement)) { start = n.parentElement; break; }
  }
  if (!start) {
    for (const i of root.querySelectorAll('input, textarea')) if (i.value === a.name && visible(i)) { start = i; break; }
  }
  if (!start) return null;
  const tag = start.tagName;
  let el = start;
  // climb while the parent holds only this one item of the same kind
  while (el.parentElement && el.parentElement !== root) {
    const p = el.parentElement;
    const same = Array.from(p.querySelectorAll(tag)).filter(x => x !== start && !start.contains(x) && !x.contains(start)
        && (tag === 'INPUT' || tag === 'TEXTAREA' ? x.value && x.value !== a.name && x.type === start.type : x.textContent.trim().length > 0));
    if (a.siblings && same.length > 0) break;
    if (!a.siblings) {
      const others = (a.others || []).some(o => o !== a.name && p.textContent.includes(o));
      if (others) break;
    }
    el = p;
  }
  return el;
}"""


def block(pg, name, others=None, timeout_s=None):
    """The item (card, row, list entry) of the page that shows this name: the largest element around the name that
    holds no other item of the same kind."""
    found = None

    def look():
        nonlocal found
        found = _mark(pg, BLOCK_JS, {"name": name, "siblings": others is None, "others": others or []})
        return found is not None
    try:
        wait_until(look, timeout_s, what=f"item {name}")
    except Failure:
        raise Failure(f"no item showing '{name}' on {pg.url}; the page says: {text_of(pg)[:600]}")
    return found


def dialog(pg, timeout_s=None):
    loc = pg.get_by_role("dialog").or_(pg.get_by_role("alertdialog"))

    def look():
        return any(loc.nth(i).is_visible() for i in range(loc.count()))
    try:
        wait_until(look, timeout_s, what="a dialog")
    except Failure:
        raise Failure(f"no dialog is shown on {pg.url}")
    for i in range(loc.count()):
        if loc.nth(i).is_visible():
            return loc.nth(i)


def dialog_shown(pg):
    loc = pg.get_by_role("dialog").or_(pg.get_by_role("alertdialog"))
    return any(loc.nth(i).is_visible() for i in range(loc.count()))


CANCEL_RX = re.compile(r"^\s*(cancel|no|close|×|x|back)\s*$", re.I)


def confirm(pg):
    d = dialog(pg)
    buttons = d.get_by_role("button")
    picks = []
    for i in range(buttons.count()):
        b = buttons.nth(i)
        name = (b.inner_text() or b.get_attribute("aria-label") or "").strip()
        if b.is_visible() and is_enabled(b) and not CANCEL_RX.match(name):
            picks.append((name, b))
    if not picks:
        raise Failure(f"the dialog has no enabled confirmation button: {d.inner_text()[:300]}")
    prefer = [b for n, b in picks if re.search(r"confirm|yes|ok|continue|proceed|delete|approve|reject|submit|request|save",
                                               n, re.I)]
    (prefer or [picks[-1][1]])[-1].click()
    settle(pg)


def cancel(pg):
    d = dialog(pg)
    b = by_name(d, re.compile(r"^\s*(cancel|no|close)\s*$", re.I), roles=("button",))
    if b is None:
        raise Failure("the dialog has no Cancel button")
    b.click()
    settle(pg)


def alerts(pg):
    loc = pg.get_by_role("alert").or_(pg.get_by_role("status")).or_(pg.locator("[aria-live]"))
    out = []
    for i in range(loc.count()):
        el = loc.nth(i)
        try:
            if el.is_visible():
                t = el.inner_text().strip()
                if t:
                    out.append(t)
        except Exception:
            pass
    return out


def see_message(pg, rx, timeout_s=None):
    """A feedback message (alert, status or live region) whose text matches."""
    found = []

    def look():
        nonlocal found
        found = alerts(pg)
        return any(re.search(rx, t, re.I) for t in found)
    try:
        wait_until(look, timeout_s, what=f"message {rx}")
    except Failure:
        raise Failure(f"no message matching '{rx}' is shown; messages: {found}; page: {text_of(pg)[:400]}")


def rows(pg, scope=None):
    """Body rows of the first visible table."""
    sc = scope or main(pg)
    r = sc.get_by_role("row")
    out = []
    for i in range(r.count()):
        row = r.nth(i)
        if row.is_visible() and row.get_by_role("columnheader").count() == 0:
            out.append(row)
    return out


def headers(pg):
    h = main(pg).get_by_role("columnheader")
    return [re.sub(r"[\s↑↓▲▼⇅]+", " ", h.nth(i).inner_text()).strip() for i in range(h.count()) if h.nth(i).is_visible()]


def column_index(pg, name):
    hs = headers(pg)
    for i, h in enumerate(hs):
        if norm_label(h).startswith(norm_label(name)):
            return i
    raise Failure(f"no column '{name}'; columns: {hs}")


def row_of(pg, text, timeout_s=None):
    found = None

    def look():
        nonlocal found
        for r in rows(pg):
            if text in r.inner_text():
                found = r
                return True
        return False
    try:
        wait_until(look, timeout_s, what=f"row {text}")
    except Failure:
        raise Failure(f"no table row shows '{text}'; rows: {[r.inner_text()[:80] for r in rows(pg)][:10]}")
    return found


def cell_texts(pg, idx):
    out = []
    for r in rows(pg):
        cells = r.get_by_role("cell")
        if cells.count() > idx:
            out.append(cells.nth(idx).inner_text().strip())
    return out


def tab(pg, rx):
    t = by_name(pg, re.compile(rx, re.I), roles=("tab",))
    if t is not None:
        t.click()
        settle(pg)
        return True
    return False


def reload(pg):
    pg.reload()
    settle(pg, 800)


ITEM_JS = r"""(a) => {
  const visible = el => !!(el.offsetWidth || el.offsetHeight || el.getClientRects().length);
  const root = document.querySelector('main') || document.body;
  const rx = new RegExp(a.rx, 'i');
  let start = null;
  for (const i of root.querySelectorAll('input, textarea')) if (i.value === a.name && visible(i)) { start = i; break; }
  if (!start) {
    const walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT);
    while (walker.nextNode()) {
      const n = walker.currentNode;
      if (n.textContent.includes(a.name) && visible(n.parentElement)) { start = n.parentElement; break; }
    }
  }
  if (!start) return null;
  const label = b => (b.textContent + ' ' + (b.getAttribute('aria-label') || '') + ' ' + (b.getAttribute('title') || ''));
  let el = start;
  while (el && el !== root) {
    const hit = Array.from(el.querySelectorAll('button')).some(b => visible(b) && rx.test(label(b)));
    if (hit) return el;
    el = el.parentElement;
  }
  return null;
}"""


def item_with_button(pg, name, rx, timeout_s=None):
    """The smallest element around the item named 'name' (shown as text or held in a field) that holds a button
    whose text or label matches rx: the item's own row or card in an edit form."""
    found = None

    def look():
        nonlocal found
        found = _mark(pg, ITEM_JS, {"name": name, "rx": rx})
        return found is not None
    try:
        wait_until(look, timeout_s, what=f"item {name}")
    except Failure:
        raise Failure(f"no item '{name}' with a button matching '{rx}' on {pg.url}")
    return found


def field_values(pg):
    return pg.locator("main input, main textarea").evaluate_all("els => els.map(e => e.value)")
