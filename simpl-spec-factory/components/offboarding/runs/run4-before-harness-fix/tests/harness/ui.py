"""Browser side of the suite (Playwright for Python).

Everything the UI scenarios see on screen is named by the texts of specs/ux/texts.json (copied to fixtures/ui_texts.json).
No route, accessible name, role or test id is taken from the running build, except the ones the specs and decisions name:
the two routes of decision E109, the dialog role and the accessible names of the row actions (PATTERNS.md P2 and P8, U21),
and the login form of Keycloak (decision E101).

Every scenario starts a new browser context, so no browser session is stored between scenarios or runs.

The reads of the Identity Provider (participant list and detail) are answered inside the browser from the stub state of the
scenario, so a scenario controls what a status read gives. The calls to the Offboarding service are held by the browser
and then either sent on to the real service (a few scenarios) or answered with a canned answer that is validated against
the decided contract.
"""
import json
import os
import re
import time
import uuid
from urllib.parse import urlparse, parse_qs

from . import config, contracts, tokens
from .world import World, stubs, iso

HERE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
with open(os.path.join(HERE, "fixtures", "ui_texts.json")) as _fh:
    TEXTS = json.load(_fh)

UI_URL = config.env("UI_URL", "http://localhost:4733").rstrip("/")
LIST_PATH = "/identity-provider/participants"
REASON = "Participant asked to leave the data space, case GA-2026-114."
STATUS_NAMES = {"ACTIVE": "Active", "OFFBOARDING": "Offboarding", "OFFBOARDED": "Offboarded"}

_pw = {}


def T(key, **kw):
    """The text of a key with its placeholders filled."""
    text = TEXTS[key]
    for k, v in kw.items():
        text = text.replace("{%s}" % k, str(v))
    return text


def status_name(status):
    return STATUS_NAMES[status]


def browser():
    if "browser" not in _pw:
        from playwright.sync_api import sync_playwright
        _pw["pw"] = sync_playwright().start()
        _pw["browser"] = _pw["pw"].chromium.launch(headless=config.env("UI_HEADED", "0") != "1")
    return _pw["browser"]


def stop_browser():
    if "browser" in _pw:
        try:
            _pw["browser"].close()
            _pw["pw"].stop()
        finally:
            _pw.clear()


def problem_body(ptype, status, detail="canned answer of the test"):
    body = {"type": config.PROBLEM_PREFIX + ptype, "title": ptype, "status": status, "detail": detail,
            "instance": "urn:uuid:%s" % uuid.uuid4()}
    return body


def attempt_body(p, result, checks, status, requested_by="operator1-sub", revoked=0, disabled=0, failed_rev=0, failed_acc=0,
                 notification=None, reason=REASON, forced=None):
    if notification is None:
        notification = "QUEUED" if result in ("COMPLETED", "FORCED") else "NOT_APPLICABLE"
    body = {"id": str(uuid.uuid4()), "participant": {"id": p.pid, "status": status}, "requestedBy": requested_by,
            "requestedAt": iso(time.time() - 60), "finishedAt": iso(), "result": result, "reason": reason,
            "checks": checks, "revokedCredentials": revoked, "failedRevocations": failed_rev,
            "disabledAccounts": disabled, "disabledUserIds": [str(uuid.uuid4()) for _ in range(disabled)],
            "failedAccounts": failed_acc, "notification": notification}
    if forced:
        body["forcedRequest"] = forced
    contracts.validate("offboarding", "Offboarding", body)
    return body


def check(name, outcome, count=None):
    c = {"check": name, "outcome": outcome}
    if outcome == "FAILED":
        c["activeCount"] = count
    return c


class UI:
    def __init__(self, world, ctx_tags=()):
        self.w = world
        self.user = "operator1"
        self.ctx = None
        self.page = None
        self.calls = []              # every request of the page: dict(method, url, post)
        self.native = []             # native dialogs: dict(type, message)
        self.pending = None          # a held call to the Offboarding service: (route, kind, pid)
        self.parts = {}              # pid -> Part
        self.order = []              # pids in list order
        self.fixed = {}              # pid -> fixed status (fillers); a pid mapped to None is gone (404)
        self.forced = {}             # pid -> list of forced request bodies
        self.forced_attempt = {}     # pid -> body of the stopped attempt the request is based on
        self.last_answer = None      # body of the last answer to an off-boarding call
        self.last_status = None
        self.obs = {}                # observations a step keeps for a later Then step
        self.P = None
        self.want = "list"
        self.last_dialog_msgs = []
        self.hold = True
        self.sub = {}

    # ------------------------------------------------------------------ browser
    def start(self):
        self.stop()
        self.ctx = browser().new_context(viewport={"width": 1280, "height": 900}, accept_downloads=False)
        self.ctx.set_default_timeout(15000)
        self.page = self.ctx.new_page()
        self.calls = []
        self.native = []
        self.page.on("request", self._on_request)
        self.page.on("dialog", self._on_dialog)
        self.ctx.route(re.compile(r".*/tier1/v2/participants(\?.*)?$"), self._route_list)
        self.ctx.route(re.compile(r".*/tier1/v2/participants/[0-9a-fA-F-]{36}(\?.*)?$"), self._route_detail)
        self.ctx.route(re.compile(r".*/v1/participants/.*"), self._route_service)

    def stop(self):
        if self.ctx is not None:
            try:
                self.ctx.close()
            except Exception:
                pass
        self.ctx = None
        self.page = None
        self.pending = None

    def fresh(self, user):
        """A new browser context for another user: no session of the earlier user is kept."""
        self.user = user
        self.start()

    def _on_request(self, req):
        if UI_URL in req.url or "/realms/" in req.url:
            self.calls.append({"method": req.method, "url": req.url, "post": req.post_data})

    def _on_dialog(self, dlg):
        self.native.append({"type": dlg.type, "message": dlg.message})
        try:
            dlg.dismiss()
        except Exception:
            pass

    # ------------------------------------------------------------------ participants
    def new_p(self, status="ACTIVE", authority=False, email=True, roles=("CONSUMER",), cm=("counts", 0, 0), name="P",
              creds=None, no_authority_field=False, listed=True):
        p = self.w.part(name, roles)
        p.org = "Org%s-%02d" % (self.w.rid[:6], len(self.parts))
        if not email:
            p.email = None
        p.is_authority = authority
        p.no_authority_field = no_authority_field
        self.w.agent(p, "a", "VALID", cm)
        if creds is None and status != "ACTIVE":
            creds = {"OFFBOARDING": ["SUSPENDED"], "OFFBOARDED": ["REVOKED"]}[status]
        if creds is not None:
            p.explicit_creds = creds
        self.w.publish(p)
        if status != "ACTIVE":
            stubs.set_state("pst-" + p.pid, status)
        self.parts[p.pid] = p
        if listed:
            self.order.append(p.pid)
        self.P = p
        return p

    def filler(self, status, n=1, authority=False):
        out = []
        for i in range(n):
            p = self.w.part("F%d" % len(self.parts), ("CONSUMER",))
            p.org = "Fil%s-%02d" % (self.w.rid[:6], len(self.parts))
            p.is_authority = authority
            self.parts[p.pid] = p
            self.fixed[p.pid] = status
            self.order.append(p.pid)
            out.append(p)
        return out

    def set_status(self, p, status):
        stubs.set_state("pst-" + p.pid, status)

    def status_of(self, pid):
        if pid in self.fixed:
            return self.fixed[pid]
        return self.w.participant_status(self.parts[pid])

    def body_of(self, pid):
        p = self.parts[pid]
        st = self.status_of(pid)
        if st is None:
            return None
        body = self.w._participant_body(p, st)
        if getattr(p, "no_authority_field", False):
            body.pop("isAuthority", None)
        return body

    # ------------------------------------------------------------------ routes
    def _route_list(self, route, request):
        if request.method != "GET":
            return route.continue_()
        q = parse_qs(urlparse(request.url).query)
        wanted = set()
        for v in q.get("statuses", []):
            wanted.update(x for x in v.split(",") if x)
        page = int((q.get("page") or ["0"])[0])
        size = int((q.get("pageSize") or ["10"])[0])
        items = []
        for pid in self.order:
            st = self.status_of(pid)
            if st is None:
                continue
            if wanted and st not in wanted:
                continue
            items.append(self.body_of(pid))
        total = len(items)
        chunk = items[page * size:(page + 1) * size]
        body = {"self": "/participants?page=%d&pageSize=%d" % (page, size), "page": page, "pageSize": size, "total": total, "items": chunk}
        route.fulfill(status=200, content_type="application/json", body=json.dumps(body))

    def _route_detail(self, route, request):
        if request.method != "GET":
            return route.continue_()
        pid = request.url.split("?")[0].rsplit("/", 1)[1]
        if pid not in self.parts:
            return route.continue_()
        body = self.body_of(pid)
        if body is None:
            return route.fulfill(status=404, content_type="application/problem+json", body=json.dumps(problem_body("resourceNotFound", 404)))
        route.fulfill(status=200, content_type="application/json", body=json.dumps(body))

    def _route_service(self, route, request):
        path = urlparse(request.url).path
        m = re.search(r"/v1/participants/([^/]+)/(offboardings|forcedOffboardingRequests)(?:/([^/]+))?(?:/(confirmation|cancellation))?$", path)
        if not m:
            return route.continue_()
        pid, coll, rid, action = m.groups()
        if request.method == "GET" and coll == "forcedOffboardingRequests" and rid is None:
            items = [x for x in self.forced.get(pid, []) if x["state"] == "PENDING"]
            return route.fulfill(status=200, content_type="application/json", body=json.dumps({"items": items}))
        if request.method == "GET" and coll == "offboardings" and rid:
            body = self.forced_attempt.get(pid)
            if body:
                return route.fulfill(status=200, content_type="application/json", body=json.dumps(body))
            return route.continue_()
        if request.method == "POST" and self.hold:
            kind = {("offboardings", None): "offboard", ("forcedOffboardingRequests", None): "forced-create",
                    ("forcedOffboardingRequests", "confirmation"): "forced-confirm",
                    ("forcedOffboardingRequests", "cancellation"): "forced-cancel"}.get((coll, action))
            if kind:
                self.pending = {"route": route, "kind": kind, "pid": pid, "rid": rid, "t": time.time()}
                return
        route.continue_()

    # ------------------------------------------------------------------ held calls
    def wait_pending(self, timeout=15.0):
        end = time.time() + timeout
        while self.pending is None and time.time() < end:
            self.page.wait_for_timeout(100)
        assert self.pending is not None, "the UI sent no call to the Offboarding service within %d seconds" % timeout
        return self.pending

    def answer(self, status, body, ctype=None):
        pend = self.wait_pending()
        self.pending = None
        ctype = ctype or ("application/json" if status < 300 else "application/problem+json")
        self.last_answer = body
        self.last_status = status
        pend["route"].fulfill(status=status, content_type=ctype, body=json.dumps(body) if body is not None else "")

    def answer_error(self, status, ptype, detail="canned answer of the test"):
        self.answer(status, problem_body(ptype, status, detail))

    def send_real(self):
        pend = self.wait_pending()
        self.pending = None
        resp = pend["route"].fetch(timeout=100000)
        self.last_status = resp.status
        try:
            self.last_answer = resp.json()
        except Exception:
            self.last_answer = None
        pend["route"].fulfill(response=resp)

    def abort(self):
        pend = self.wait_pending()
        self.pending = None
        pend["route"].abort("connectionfailed")

    def posts(self, what="offboardings"):
        return [c for c in self.calls if c["method"] == "POST" and ("/%s" % what) in c["url"] and "/v1/" in c["url"]]

    def service_writes(self):
        return [c for c in self.calls if c["method"] in ("POST", "PUT", "PATCH", "DELETE") and "/v1/" in c["url"]]

    def list_calls(self):
        return [c for c in self.calls if c["method"] == "GET" and re.search(r"/tier1/v2/participants(\?|$)", c["url"])]

    # ------------------------------------------------------------------ navigation
    def visit(self, path):
        pg = self.page
        pg.goto(UI_URL + path)
        self._maybe_login()
        self.wait_loaded(path)

    def _maybe_login(self):
        pg = self.page
        pg.wait_for_load_state("domcontentloaded")
        end = time.time() + 20
        while time.time() < end and "/realms/" not in pg.url:
            if pg.get_by_role("heading", name=T("participants.list.title")).count() or pg.get_by_text(T("participants.detail.back")).count():
                break
            pg.wait_for_timeout(150)
        if "/realms/" in pg.url:
            pg.get_by_label("Username or email").fill(self.user)
            pg.get_by_label("Password", exact=True).fill(self.user + "-pw")
            pg.get_by_role("button", name="Sign In").click()
            pg.wait_for_url(re.compile(re.escape(UI_URL) + ".*"))

    def wait_loaded(self, path=None):
        pg = self.page
        if path and path.rstrip("/") != LIST_PATH and "/participants/" in path:
            pg.get_by_text(T("participants.detail.back")).first.wait_for(state="visible")
        else:
            pg.get_by_role("heading", name=T("participants.list.title")).first.wait_for(state="visible")
        self.settle()

    def settle(self):
        try:
            self.page.wait_for_load_state("networkidle", timeout=5000)
        except Exception:
            pass

    def show_list(self, query=""):
        self.visit(LIST_PATH + query)

    def show_detail(self, p):
        self.visit("%s/%s" % (LIST_PATH, p.pid))

    def show(self):
        if self.want == "detail" and self.P is not None:
            self.show_detail(self.P)
        else:
            self.show_list()

    def in_detail(self):
        return bool(re.search(r"/participants/[0-9a-fA-F-]{36}", self.page.url))

    # ------------------------------------------------------------------ elements
    @property
    def dlg(self):
        return self.page.get_by_role("dialog")

    def row(self, p):
        return self.page.get_by_role("row").filter(has_text=p.org)

    def action(self, p, key):
        """Off-board, repeat or review action of p, by the accessible name of the specs (U21)."""
        name = T("participants.action.%s.aria" % key, organization=p.org)
        return self.page.get_by_role("button", name=name, exact=True)

    def plain_button(self, p, label):
        """Revoke, Suspend, Re-activate, Renew: in the row of the list, anywhere on the detail page."""
        scope = self.page if self.in_detail() else self.row(p)
        return scope.get_by_role("button", name=re.compile(r"^" + re.escape(label) + r"(\b|$)")).first

    def text_visible(self, text, scope=None, timeout=15000):
        loc = (scope or self.page).get_by_text(text, exact=False).first
        try:
            loc.wait_for(state="visible", timeout=timeout)
            return True
        except Exception:
            return False

    def must_see(self, text, scope=None, timeout=15000, what=None):
        ok = self.text_visible(text, scope, timeout)
        assert ok, "text not on screen: %r%s. Screen held: %s" % (text, " (%s)" % what if what else "", self.screen_text()[:700])

    def must_not_see(self, text, scope=None, wait=1500):
        loc = (scope or self.page).get_by_text(text, exact=False).first
        self.page.wait_for_timeout(wait)
        assert not loc.is_visible(), "text is on screen but should not be: %r" % text

    def screen_text(self):
        try:
            return " ".join(self.page.inner_text("body").split())
        except Exception:
            return "(screen unreadable)"

    def dialog_text(self):
        try:
            return " ".join(self.dlg.first.inner_text().split())
        except Exception:
            return "(no dialog)"

    # ------------------------------------------------------------------ filters (by what the user sees)
    def open_filter(self):
        self.page.get_by_role("button", name=T("participants.filter.status.aria")).click()

    def choose_status(self, status):
        self.open_filter()
        label = T("participants.status." + status)
        opt = self.page.get_by_role("option", name=label, exact=True)
        if opt.count() == 0:
            opt = self.page.get_by_text(label, exact=True)
        opt.first.click()
        self.page.keyboard.press("Escape")
        self.settle()

    def choose_statuses(self, statuses):
        for s in statuses:
            self.open_filter()
            label = T("participants.status." + s)
            opt = self.page.get_by_role("option", name=label, exact=True)
            if opt.count() == 0:
                opt = self.page.get_by_text(label, exact=True)
            opt.first.click()
            self.page.keyboard.press("Escape")
            self.page.wait_for_timeout(300)
        self.settle()

    # ------------------------------------------------------------------ the dialog of an off-boarding
    def open_action(self, p, key):
        self.action(p, key).click()
        self.dlg.first.wait_for(state="visible")

    def fill_reason(self, text, label_key="offb.confirm.reason.label"):
        box = self.dlg.get_by_label(T(label_key))
        box.fill(text)
        return box

    def submit_confirmation(self, repeat=False, reason=REASON):
        self.fill_reason(reason)
        key = "offb.confirmRepeat.submit" if repeat else "offb.confirm.submit"
        self.dlg.get_by_role("button", name=T(key), exact=True).click()

    def start_attempt(self, p, repeat=False, reason=REASON, from_detail=False):
        """Open the list or the detail page, choose the action, confirm: the call is held."""
        if from_detail:
            self.show_detail(p)
        else:
            self.show_list()
        self.pending = None
        self.open_action(p, "repeatOffboard" if repeat else "offboard")
        self.submit_confirmation(repeat, reason)
        self.wait_pending()

    def close_result(self):
        self.dlg.get_by_role("button", name=T("offb.result.close"), exact=True).click()
        self.dlg.first.wait_for(state="hidden")
        self.after_read()

    def after_read(self):
        """Wait until the screen behind a closed dialog has been read again."""
        self.page.wait_for_timeout(200)
        try:
            self.page.get_by_text(T("participants.list.loading")).first.wait_for(state="hidden", timeout=10000)
        except Exception:
            pass
        self.settle()

    def status_line(self, status):
        return T("offb.result.statusNow", status=status_name(status))

    def focus_info(self):
        return self.page.evaluate("""() => {
            const a = document.activeElement;
            if (!a) return {tag: null};
            const d = a.closest('[role=dialog]');
            return {tag: a.tagName, role: a.getAttribute('role'), inDialog: !!d, isDialog: a.getAttribute('role') === 'dialog',
                    text: (a.textContent || '').trim().slice(0, 120), tabindex: a.getAttribute('tabindex')};
        }""")

    def user_sub(self, user):
        if user not in self.sub:
            self.sub[user] = tokens.subject(user)
        return self.sub[user]
