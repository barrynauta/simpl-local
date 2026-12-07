"""Browser helpers for the @ui scenarios (Playwright for Python).

Elements are found by the visible texts of fixtures/ux_texts.json (copy of specs/ux/texts.json), by the labels
and column names of the criteria, and by standard roles (button, dialog, row, link, heading). No test ids,
no class names, no build-specific accessible names.

What the browser may be told instead of the real service (documented in README.md):
- the participant list read (GET /tier1/v2/participants): the Identity Provider stub answers one static list for
  all clients, so the browser read is answered here from the participants of the scenario, with the status the
  stub keeps for each of them now (decision E113), the statuses filter and the published paging (A32);
- an answer of the Offboarding service the real service cannot be made to give on demand (409, 401, 403, ...):
  the POST is answered in the browser, with the problem form of the contract;
- a call that is held until the scenario lets it go (running state).
"""
import json, os, re, time, uuid
from urllib.parse import urlparse, parse_qs
import requests
from . import config
from .world import World

HERE = os.path.dirname(os.path.abspath(__file__))
TEXTS = json.load(open(os.path.join(HERE, "..", "fixtures", "ux_texts.json"), encoding="utf-8"))
DEFAULT_REASON = "Participant asked to leave the data space, case GA-2026-114."
LIST_PATH = "/identity-provider/participants"          # decision E109
PROBLEM = "urn:problem-type:simpl:offboarding:"
HEADLESS = os.environ.get("HEADED", "0") != "1"


def T(key, **kw):
    s = TEXTS[key]
    for k, v in kw.items():
        s = s.replace("{" + k + "}", str(v))
    return s


def norm(s):
    return re.sub(r"\s+", " ", s or "").strip()


# ------------------------------------------------------------------ one browser for the run
_pw = None
_browser = None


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
        if _browser:
            _browser.close()
    finally:
        _browser = None
        if _pw:
            _pw.stop()
            _pw = None


def probe_status(w):
    """The status the Identity Provider stub keeps for the participant now (E113)."""
    try:
        r = requests.get(f"{config.STUBS_URL}{config.IDP_PREFIX}/participants/{w.pid}/status",
                         headers={"X-Test-Probe": "1"}, timeout=10)
        if r.status_code == 200:
            return r.json()["status"]
    except Exception:
        pass
    return w.status


def problem_body(kind, status, detail="stub answer"):
    return {"type": PROBLEM + kind, "title": kind, "status": status, "detail": detail,
            "instance": "urn:uuid:" + str(uuid.uuid4())}


class Session:
    """One logged-in browser context (no stored session: every scenario starts with a new context)."""

    def __init__(self, ui, user):
        self.ui = ui
        self.user = user
        self.ctx = browser().new_context(viewport={"width": 1280, "height": 900}, locale="en-GB")
        self.ctx.set_default_timeout(20000)
        self.page = self.ctx.new_page()
        self.requests = []          # (method, url, post_data)
        self.dialogs = []           # native dialogs seen: (type, message)
        self.auth_requests = []     # requests to the authorisation endpoint of the identity provider (login)
        self.rules = []             # answers for calls to /v1/
        self.held = []              # routes held back
        self.page.on("request", self._on_request)
        self.page.on("dialog", self._on_dialog)
        self.ctx.route(re.compile(r"/tier1/v2/participants(\?.*)?$"), self._list_route)
        self.ctx.route(re.compile(r"/tier1/v2/participants/[0-9a-f-]{36}$"), self._detail_route)
        self.ctx.route(re.compile(r"/v1/participants/"), self._v1_route)
        self.dismiss_dialogs = True

    # ---- recording
    def _on_request(self, r):
        if "/protocol/openid-connect/auth" in r.url:
            self.auth_requests.append(r.url)
        if urlparse(config.UI_URL).netloc in r.url and ("/v1/" in r.url or "/tier1/v2/" in r.url):
            self.requests.append((r.method, r.url, r.post_data))

    def _on_dialog(self, d):
        self.dialogs.append((d.type, d.message))
        d.dismiss()

    def calls(self, method, pattern):
        return [x for x in self.requests if x[0] == method and re.search(pattern, urlparse(x[1]).path)]

    def posts_to_offboardings(self, w):
        return self.calls("POST", rf"/v1/participants/{w.pid}/offboardings$")

    def mark(self):
        return len(self.requests)

    # ---- routes
    def _list_route(self, route):
        try:
            q = parse_qs(urlparse(route.request.url).query)
            statuses = set()
            for v in q.get("statuses", []):
                statuses |= {s for s in v.split(",") if s}
            page = int(q.get("page", ["0"])[0])
            size = int(q.get("pageSize", ["10"])[0])
            items = []
            for w, filler_status in self.ui.list_entries():
                st = filler_status or probe_status(w)
                if statuses and st not in statuses:
                    continue
                body = w.participant_body(st)
                if w.pid in self.ui.no_authority_flag:
                    body.pop("isAuthority", None)
                items.append(body)
            chunk = items[page * size:(page + 1) * size]
            route.fulfill(status=200, content_type="application/json",
                          body=json.dumps({"page": page, "pageSize": size, "total": len(items), "items": chunk}))
        except Exception as e:                       # never hide a harness fault as a UI fault
            route.fulfill(status=500, content_type="text/plain", body="harness list error: %r" % e)

    def _detail_route(self, route):
        pid = urlparse(route.request.url).path.rsplit("/", 1)[1]
        if pid in self.ui.no_authority_flag:
            resp = route.fetch()
            try:
                b = resp.json()
                b.pop("isAuthority", None)
                route.fulfill(response=resp, body=json.dumps(b))
                return
            except Exception:
                pass
        route.continue_()

    def _v1_route(self, route):
        req = route.request
        path = urlparse(req.url).path
        for rule in self.rules:
            if rule["method"] == req.method and re.search(rule["path"], path) and not rule.get("used"):
                if rule.get("once", True):
                    rule["used"] = True
                act = rule["action"]
                if act == "hold":
                    self.held.append((route, rule))
                    return
                if act == "never":
                    self.held.append((route, rule))
                    return
                if act == "abort":
                    route.abort("connectionreset")
                    return
                if act == "mock":
                    ctype = "application/problem+json" if rule.get("problem", True) else "application/json"
                    hdr = {}
                    route.fulfill(status=rule["status"], content_type=rule.get("content_type", ctype),
                                  body=rule.get("body", ""), headers=hdr)
                    return
        route.continue_()

    def add_rule(self, method, path, action, **kw):
        r = dict(method=method, path=path, action=action, **kw)
        self.rules.append(r)
        return r

    def mock_problem(self, method, path, status, kind=None, detail="stub answer", no_body=False, ptype=None):
        if no_body:
            return self.add_rule(method, path, "mock", status=status, body="", content_type="text/plain")
        b = problem_body(kind or "internalError", status, detail)
        if ptype:
            b["type"] = ptype
        return self.add_rule(method, path, "mock", status=status, body=json.dumps(b))

    def release(self):
        """Lets every held call go on to the real service."""
        held, self.held = self.held, []
        for route, rule in held:
            if rule["action"] == "hold":
                route.continue_()

    def wait_held(self, seconds=10):
        end = time.time() + seconds
        while time.time() < end:
            if self.held:
                return True
            self.page.wait_for_timeout(100)
        return False

    # ---- login and pages
    def login(self, path=LIST_PATH):
        p = self.page
        p.goto(config.UI_URL + path)
        p.get_by_label("Username or email").fill(self.user)
        p.get_by_label("Password", exact=True).fill(self.user + "-pw")
        p.get_by_role("button", name="Sign In").click()
        p.wait_for_url(re.compile(re.escape(config.UI_URL)))
        return self

    def goto(self, path):
        self.page.goto(config.UI_URL + path)

    def list_heading(self):
        return self.page.get_by_role("heading", name=T("participants.list.title"), level=1)

    def wait_list(self):
        self.list_heading().wait_for()
        self.page.get_by_text(T("participants.list.loading")).wait_for(state="detached")

    def open_list(self, query=""):
        self.goto(LIST_PATH + query)
        self.wait_list()

    def open_detail(self, w):
        self.goto(f"{LIST_PATH}/{w.pid}")
        self.page.get_by_role("heading", name=w.org, level=1).wait_for()

    # ---- list and detail reading
    def row(self, w):
        return self.page.get_by_role("row").filter(has=self.page.get_by_role("link", name=w.org, exact=True))

    def column_index(self, name):
        heads = [norm(t) for t in self.page.get_by_role("columnheader").all_inner_texts()]
        return heads.index(name)

    def row_status(self, w):
        r = self.row(w)
        r.wait_for()
        return norm(r.get_by_role("cell").nth(self.column_index(T("participants.list.column.status"))).inner_text())

    def list_statuses(self):
        """Status text of every row on the page."""
        idx = self.column_index(T("participants.list.column.status"))
        out = []
        for r in self.page.get_by_role("row").all():
            cells = r.get_by_role("cell").all()
            if len(cells) > idx:
                out.append(norm(cells[idx].inner_text()))
        return out

    def list_orgs(self):
        out = []
        for r in self.page.get_by_role("row").all():
            ln = r.get_by_role("link").first
            if r.get_by_role("cell").count() and ln.count():
                out.append(norm(ln.inner_text()))
        return out

    def button_texts(self, scope):
        return [norm(b.inner_text()) for b in scope.get_by_role("button").all()]

    def detail_status(self):
        term = self.page.get_by_role("term").filter(has=self.page.get_by_role("heading", name=T("participants.detail.field.status"), exact=True))
        return norm(term.locator("xpath=following-sibling::*[1]").inner_text())

    def detail_buttons(self):
        """Buttons of the participant's own action group: the ones before the Credentials heading."""
        return self.page.evaluate("""() => {
          const main = document.querySelector('main') || document.body;
          const h = [...main.querySelectorAll('h2')].find(e => e.textContent.trim() === %s);
          const out = [];
          for (const b of main.querySelectorAll('button')) {
            if (h && (h.compareDocumentPosition(b) & Node.DOCUMENT_POSITION_FOLLOWING)) break;
            if (b.closest('[role=dialog]')) continue;
            out.push(b.textContent.trim().replace(/\\s+/g,' '));
          }
          return out;
        }""" % json.dumps(T("participants.detail.credentials")))

    # ---- dialog
    def dialog(self):
        return self.page.get_by_role("dialog")

    def dialog_text(self):
        return norm(self.dialog().inner_text())

    def wait_dialog_done(self, timeout=95000):
        """Result or error state: the Close button is there."""
        self.dialog().get_by_role("button", name=T("offb.result.close"), exact=True).wait_for(timeout=timeout)

    def reason_field(self):
        return self.dialog().get_by_role("textbox")

    def fill_reason(self, text=DEFAULT_REASON):
        f = self.reason_field()
        f.fill(text)

    def confirm_button(self, repeat=False):
        name = T("offb.confirmRepeat.submit") if repeat else T("offb.confirm.submit")
        return self.dialog().get_by_role("button", name=name, exact=True)

    def close_dialog(self):
        self.dialog().get_by_role("button", name=T("offb.result.close"), exact=True).click()
        self.dialog().wait_for(state="detached")

    def action_button(self, scope, label):
        """A button whose visible text is exactly the label (accessible names add the organisation)."""
        return scope.get_by_role("button").filter(has_text=re.compile("^\\s*" + re.escape(label) + "\\s*$"))

    def check_texts(self):
        return norm(self.dialog().inner_text())

    def close(self):
        try:
            try:
                self.release()
                self.ctx.unroute_all(behavior="ignoreErrors")
            except Exception:
                pass
            self.ctx.close()
        except Exception:
            pass


class UI:
    """The browser side of one scenario."""

    def __init__(self, context):
        self.context = context
        self.sessions = {}
        self.cur = None
        self.fillers = []                 # (World, status) rows of the list that are not scenario participants
        self.listed = []                  # worlds of the scenario shown in the list
        self.no_authority_flag = set()
        self.gone = set()

    # worlds shown in the list
    def list_entries(self):
        out = list(self.fillers)
        out += [(w, None) for w in self.listed if w.pid not in self.gone]
        return out

    def add_filler(self, status, n=1):
        for i in range(n):
            f = World(f"f{uuid.uuid4().hex[:6]}", status)
            f.org = f"Filler {uuid.uuid4().hex[:5]} {len(self.fillers):02d}"
            self.fillers.append((f, status))

    def session(self, user):
        if user not in self.sessions:
            self.sessions[user] = Session(self, user)
        s = self.sessions[user]
        self.cur = s
        return s

    def logged_in(self, user, path=LIST_PATH):
        s = self.session(user)
        if not getattr(s, "_in", False):
            s.login(path)
            s._in = True
        return s

    def close(self):
        for s in self.sessions.values():
            s.close()
        self.sessions = {}
