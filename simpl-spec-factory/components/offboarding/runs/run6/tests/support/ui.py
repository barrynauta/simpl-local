"""Browser support for the @ui and @a11y scenarios (Playwright for Python).

Rules kept here:
- Every scenario starts with a fresh browser context: no stored browser session, no storage state on disk.
- Elements are found by the visible texts of fixtures/texts.json (the UX texts of the specs), by labels and by standard
  HTML roles (heading, button, row, dialog). No class names, test ids or framework internals.
- The list of the Identity Provider is a stub that this module installs per scenario (the stack stub has no list answer).
  The status of the participant "P" in that list follows the WireMock scenario of P (as the status reads do), so a list
  that is read again after an off-boarding shows the status the service has set.
"""
import itertools
import json
import math
import os
import re
import time

from . import config
from .model import STUBS, mapping, resp
from .util import new_uuid

HERE = os.path.dirname(os.path.abspath(__file__))
TEXTS = json.load(open(os.path.join(HERE, "..", "fixtures", "texts.json"), encoding="utf-8"))
LIST_PATH = "/identity-provider/participants"
PAGE_SIZE = 10
STATUSES = ("ACTIVE", "OFFBOARDING", "OFFBOARDED")
PW_TIMEOUT = 15000

_pw = {}


def T(key, **kw):
    s = TEXTS[key]
    return re.sub(r"\{(\w+)\}", lambda m: str(kw.get(m.group(1), m.group(0))), s)


def Tre(key, **kw):
    """Regex of a text: placeholders not given become a wildcard."""
    parts = re.split(r"(\{\w+\})", TEXTS[key])
    out = ""
    for part in parts:
        m = re.fullmatch(r"\{(\w+)\}", part)
        if m:
            out += re.escape(str(kw[m.group(1)])) if m.group(1) in kw else r".+?"
        else:
            out += re.escape(part)
    return re.compile(out)


def _browser():
    if "b" not in _pw:
        from playwright.sync_api import sync_playwright
        _pw["p"] = sync_playwright().start()
        _pw["b"] = _pw["p"].chromium.launch(headless=os.environ.get("UI_HEADED", "0") != "1")
    return _pw["b"]


def shutdown():
    try:
        if "b" in _pw:
            _pw["b"].close()
        if "p" in _pw:
            _pw["p"].stop()
    except Exception:
        pass
    _pw.clear()


USERS = {"IATTR_M": "operator1", "NOTARY": "notary1"}


class UI:
    def __init__(self, ctx):
        self.ctx = ctx
        self.context = None
        self.page = None
        self.user = None
        self.requests = []
        self.dialogs = []          # native browser dialogs seen (beforeunload, confirm)
        self.list_ids = []
        self.hidden = set()
        self.extra_static = []     # (Participant, shown status) not tracked by a scenario state
        self.pending = None        # a confirmation dialog that is filled and waits for the answer to be set
        self.held = []             # held routes
        self.answer = None
        self.hold_mode = False
        self._routes = set()
        self.notes = {}

    # ------------------------------------------------------------ session
    def new_session(self, user):
        self.close_context()
        self.context = _browser().new_context(viewport={"width": 1400, "height": 1000}, locale="en-GB")
        self.context.set_default_timeout(PW_TIMEOUT)
        self.page = self.context.new_page()
        self.requests = []
        self.navs = []
        self.responses = []
        self._routes = set()
        self.held = []
        self.hold_mode = False
        self.answer = None
        self.page.on("request", self._on_request)
        self.page.on("dialog", self._on_dialog)
        self.page.on("response", self._on_response)
        self.user = user
        return self.page

    def _on_request(self, r):
        path = re.sub(r"^https?://[^/]+", "", r.url)
        if r.is_navigation_request():
            self.navs.append(r.url)
        self.requests.append((r.method, path, r.post_data))

    def _on_response(self, r):
        path = re.sub(r"^https?://[^/]+", "", r.url)
        if path.startswith("/v1/") and r.request.method == "POST":
            try:
                body = r.text()[:300]
            except Exception:
                body = ""
            self.responses.append((path, r.status, body))

    def _on_dialog(self, d):
        self.dialogs.append((d.type, d.message))
        d.dismiss()

    def close_context(self):
        if self.context:
            try:
                self.context.close()
            except Exception:
                pass
        self.context = self.page = None

    def close(self):
        self.close_context()
        if self.list_ids:
            STUBS.remove(self.list_ids)
            self.list_ids = []

    def login(self, user, path=LIST_PATH + ""):
        """Fresh session, open `path`, sign in on the identity provider page."""
        pg = self.new_session(user)
        pg.goto(config.UI_URL + path)
        pg.get_by_label("Username or email").fill(user)
        pg.get_by_label("Password", exact=True).fill(user + "-pw")
        pg.get_by_role("button", name=re.compile("^Sign In$", re.I)).click()
        self.wait_page()
        return pg

    def wait_page(self):
        pg = self.page
        pg.wait_for_url(re.compile(re.escape(config.UI_URL) + ".*identity-provider.*"))
        pg.wait_for_load_state("networkidle")
        loading = pg.get_by_text(T("participants.list.loading"))
        try:
            loading.wait_for(state="hidden", timeout=PW_TIMEOUT)
        except Exception:
            pass

    # ------------------------------------------------------------ the list stub
    def install_list(self):
        """List answers for every combination of statuses filter (none, 1 to 3 values), page and state of P."""
        ctx = self.ctx
        if self.list_ids:
            STUBS.remove(self.list_ids)
        members = [p for p in ctx.pcs.values() if p.idp_known and p.alias not in self.hidden]
        members += [p for p, _ in self.extra_static if p not in members]
        dyn = ctx.pcs.get("P") if ("P" in ctx.pcs and ctx.pcs["P"] in members) else None
        order = ([dyn] if dyn else []) + [p for p in members if p is not dyn]
        order = getattr(self, "order", None) and [p for p in self.order if p in order] or order
        ms = []
        combos = [()]
        for n in (1, 2, 3):
            combos += list(itertools.combinations(STATUSES, n))
        states = ("Started", "OFFBOARDING", "OFFBOARDED") if dyn else ("Started",)
        for combo in combos:
            for state in states:
                shown = []
                for p in order:
                    st = p.status
                    if p is dyn and state != "Started":
                        st = state
                    shown.append((p, st))
                match = [(p, st) for p, st in shown if not combo or st in combo]
                pages = max(1, int(math.ceil(len(match) / float(PAGE_SIZE))))
                for pg in range(pages):
                    chunk = match[pg * PAGE_SIZE:(pg + 1) * PAGE_SIZE]
                    items = [self._item(p, st) for p, st in chunk]
                    body = {"self": "/participants", "page": pg, "pageSize": PAGE_SIZE, "total": len(match), "items": items}
                    q = {"page": {"equalTo": str(pg)}}
                    q["statuses"] = {"hasExactly": [{"equalTo": s} for s in combo]} if combo else {"absent": True}
                    m = mapping("GET", re.escape(config.IDP_BASE) + "/participants", resp(200, body), query=q, priority=1,
                                scenario=("st-" + dyn.id) if dyn else None, state=state)
                    m["metadata"] = {"owner": "ui-list-" + ctx.vars["RID"]}
                    ms.append(m)
        from .model import STUBS as S
        S.add(ms)
        self.list_ids = [m["id"] for m in ms]

    def _item(self, p, st):
        b = p.participant_body(st)
        if getattr(p, "no_authority_field", False):
            b.pop("isAuthority", None)
        return b

    # ------------------------------------------------------------ page helpers
    def open_list(self, user, query=""):
        self.ctx_sync()
        self.install_list()
        self.login(user, LIST_PATH + query)
        return self.page

    def goto_list(self, query=""):
        self.page.goto(config.UI_URL + LIST_PATH + query)
        self.wait_page()

    def ctx_sync(self):
        for p in self.ctx.pcs.values():
            p.sync()

    def heading(self):
        return self.page.get_by_role("heading", name=T("participants.list.title"), exact=True)

    def row(self, p):
        return self.page.get_by_role("row").filter(has_text=p.org)

    def btn(self, scope, key, **kw):
        txt = T(key, **kw) if kw else TEXTS[key]
        return scope.get_by_role("button", name=re.compile(r"^" + re.escape(txt) + r"(\s|$)"))

    def has_btn(self, scope, key):
        return self.btn(scope, key).count() > 0

    def dialog(self):
        return self.page.locator("[role=dialog], [role=alertdialog], dialog[open]").first

    def open_detail(self, p):
        self.row(p).get_by_role("link", name=p.org).click()
        self.page.wait_for_url(re.compile(".*" + re.escape(p.id) + ".*"))
        self.page.wait_for_load_state("networkidle")
        self.page.get_by_text(T("participants.detail.field.organisation")).first.wait_for()

    def scope_for(self, p, where):
        return self.row(p) if where == "list" else self.page.get_by_role("main")

    def posts(self, pid=None):
        out = []
        for m, path, body in self.requests:
            if m in ("POST", "PUT", "DELETE", "PATCH") and path.startswith("/v1/") and (pid is None or pid in path):
                out.append((m, path, body))
        return out

    def offboard_posts(self, pid):
        return [r for r in self.posts(pid) if r[1].split("?")[0].endswith("/offboardings")]

    # ------------------------------------------------------------ answers set by interception
    def _ensure_route(self, suffix):
        key = suffix.strip("/")
        if key in self._routes:
            return
        self._routes.add(key)
        holder = self

        def handler(route):
            if route.request.method != "POST":
                return route.continue_()
            if holder.hold_mode:
                holder.held.append(route)
                return None
            holder._respond(route)
            return None

        self.page.route(re.compile(r".*/v1/participants/.+/" + re.escape(key) + r"(\?.*)?$"), handler)

    def _respond(self, route):
        a = self.answer
        if not a:
            return route.continue_()
        if a.get("abort"):
            return route.abort("connectionreset")
        payload = {"type": "urn:problem-type:simpl:offboarding:" + (a.get("problem") or "internalError"),
                   "title": a.get("problem") or "error", "status": a["status"], "detail": "SENTINEL-DETAIL-NOT-FOR-DISPLAY",
                   "instance": "urn:uuid:" + new_uuid()}
        return route.fulfill(status=a["status"], content_type="application/problem+json", body=json.dumps(payload))

    def route_post(self, status=None, problem=None, abort=False, hold=False, suffix="/offboardings"):
        """Answer the POST of the browser by itself (an answer the real service cannot be made to give), or abort it,
        or hold it until release_all()."""
        self.answer = {"status": status, "problem": problem, "abort": abort} if (status or abort) else None
        self.hold_mode = hold
        self._ensure_route(suffix)

    def route_hold_all(self, suffix="/offboardings"):
        self.hold_mode = True
        self._ensure_route(suffix)

    def release_all(self):
        self.hold_mode = False
        held, self.held = self.held, []
        for r in held:
            try:
                self._respond(r)
            except Exception:
                pass

    def wait_held(self, seconds=15):
        end = time.time() + seconds
        while time.time() < end:
            if self.held:
                return True
            self.page.wait_for_timeout(100)
        return False
