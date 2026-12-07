"""Browser harness for the @ui scenarios (step 60): Playwright for Python.

What the suite relies on, and where it comes from:
- Routes /identity-provider/participants and /identity-provider/participants/{participantId}: decision E109.
- The UI reads the Identity Provider under /tier1/v2/ and the Offboarding service under /v1/ through its own origin:
  decision E109 (nginx proxies both); paths and bodies follow the published Identity Provider API and the decided
  offboarding-v1.yaml (D101).
- Login through Keycloak (decision E101): the Keycloak login form with its labels "Username or email" and
  "Password" and the button "Sign In".
- Every visible text and accessible name comes from texts.json (specs/ux, the same file as fixtures/texts.json); column names
  from decision D111.

Each scenario gets a new browser context without stored state (no session survives between scenarios or runs). The
Identity Provider reads and, unless a scenario leaves an answer to the real backend, the Offboarding service answers
are served by a fake inside the browser context (page routes), so a scenario sees only its own participants and the
answer its Given step sets (the feature header allows a stubbed answer). Held answers are released by the step code
(pump), so 'after 20 seconds' and 'no answer' do not block the browser.
"""
import json
import os
import re
import time
import uuid
from urllib.parse import parse_qs, urlsplit

from . import config

_TEXTS = json.load(open(os.path.join(os.path.dirname(__file__), "..", "fixtures", "texts.json"), encoding="utf-8"))
LIST_ROUTE = "/identity-provider/participants"           # E109
DETAIL_ROUTE = "/identity-provider/participants/{id}"   # E109
PROBLEM_PREFIX = "urn:problem-type:simpl:offboarding:"
STATUS_LABEL = {"ACTIVE": "Active", "OFFBOARDING": "Offboarding", "OFFBOARDED": "Offboarded"}
LABEL_STATUS = {v: k for k, v in STATUS_LABEL.items()}
CERT = "-----BEGIN CERTIFICATE-----\nMIIBszCCAVmgAwIBAgIUQ\n-----END CERTIFICATE-----"
NOW = "2026-12-01T10:00:00Z"


def t(key, **kw):
    """The text of a key of texts.json with its placeholders filled."""
    text = _TEXTS[key]
    for k, v in kw.items():
        text = text.replace("{" + k + "}", str(v))
    return text


def t_prefix(key):
    """The part of a text before its first placeholder (for texts whose placeholder is formatted by the UI)."""
    return _TEXTS[key].split("{", 1)[0]


def issuer():
    return config.TOKEN_URL.split("/protocol/")[0]


# ---- answers of the Offboarding service ------------------------------------------------------------------------
def attempt_body(pid, result, status, checks, notification="QUEUED", revoked=1, disabled=1, failed_rev=0,
                 failed_acc=0, reason="Participant asked to leave the data space, test.", forced=None):
    body = {"id": str(uuid.uuid4()), "participant": {"id": pid, "status": status},
            "requestedBy": "operator", "requestedAt": "2026-12-05T10:00:00Z", "reason": reason,
            "finishedAt": "2026-12-05T10:00:05Z", "result": result, "checks": checks,
            "revokedCredentials": revoked, "failedRevocations": failed_rev, "disabledAccounts": disabled,
            "disabledUserIds": [str(uuid.uuid4()) for _ in range(disabled)], "failedAccounts": failed_acc,
            "notification": notification}
    if forced:
        body["forcedRequest"] = forced
    return body


def check(name, outcome, count=None):
    c = {"check": name, "outcome": outcome}
    if outcome == "FAILED":
        c["activeCount"] = count or 1
    return c


def problem_answer(status, ptype, detail=None):
    return {"status": status, "content_type": "application/problem+json",
            "body": {"type": PROBLEM_PREFIX + ptype, "title": ptype, "status": status,
                     "detail": detail or ("Problem detail " + uuid.uuid4().hex[:8]),
                     "instance": "urn:uuid:" + str(uuid.uuid4())}}


class Answer:
    """One answer of the fake: status and body, or 'hold' (no answer), 'abort' (connection fails), 'real'
    (passed on to the running backend). delay: seconds before the answer is given."""

    def __init__(self, status=None, body=None, content_type="application/json", kind="fulfill", delay=0.0,
                 after=None):
        self.status, self.body, self.content_type, self.kind, self.delay = status, body, content_type, kind, delay
        self.after = after  # callable run when the answer is given (the re-read of the participant changes)


# ---- fake neighbours inside the browser context ----------------------------------------------------------------
class Fake:
    def __init__(self, rid):
        self.rid = rid
        self.participants = {}       # id -> body
        self.order = []
        self.alias = {}              # alias -> id
        self.org = {}                # alias -> organisation (kept when the participant is gone)
        self.forced = {}             # id -> pending request body
        self.answers = {}            # (op, id) -> Answer   op: offboard, confirm, cancel, create
        self.calls = []              # dicts: method, path, query, body, at
        self.pending = []            # [route, due, answer]
        self.real = set()            # ids whose off-boarding goes to the real backend
        self.reread = {}             # id -> what a read after the answer gives: 'gone' or a dict of changes
        self.answered_at = None      # when the last answer of the Offboarding service was given

    def after_answer(self, pid, status=None):
        """What the Identity Provider gives when the participant is read again after an answer."""
        self.answered_at = time.time()
        change = self.reread.get(pid)
        if change == "gone":
            self.participants.pop(pid, None)
        elif change:
            self.participants[pid].update(change)
        elif status and pid in self.participants:
            self.participants[pid]["status"] = status

    # data
    def add(self, alias, status, authority="false", org=None, index=None):
        pid = str(uuid.uuid4())
        org = org or ("Org %s %s" % (self.rid, alias))
        cred_status = {"ACTIVE": "VALID", "OFFBOARDING": "SUSPENDED", "OFFBOARDED": "REVOKED"}[status]
        body = {"id": pid, "organization": org, "tierOnePublicKey": "-----BEGIN PUBLIC KEY-----\nMFkw\n-----END PUBLIC KEY-----",
                "status": status, "statusChangeTimestamp": NOW, "participantRoles": ["PROVIDER", "CONSUMER"],
                "agents": [{"credentialId": "z" + pid.replace("-", "") + "Ab", "credentialStatus": cred_status,
                            "tier2Fqdn": "agent-a.example", "registrationTimestamp": "2025-01-21T14:00:00Z"}],
                "creationTimestamp": "2025-01-20T17:32:28Z", "updateTimestamp": NOW,
                "applicantEmail": "legal-%s@acme.example" % pid[:8]}
        if authority != "absent":
            body["isAuthority"] = authority == "true"
        self.participants[pid] = body
        self.order.append(pid)
        if alias:
            self.alias[alias] = pid
            self.org[alias] = org
        return body

    def p(self, alias):
        return self.participants[self.alias[alias]]

    def credentials(self, body):
        a = body["agents"][0]
        return {"self": "/participants/%s/credentials?page=0&pageSize=10" % body["id"], "renew": {"requested": False},
                "page": 0, "pageSize": 10, "total": 1,
                "items": [{"expiryDate": "2070-01-23T14:00:00Z", "issuanceDate": "2025-01-21T14:00:00Z",
                           "lastStatusChangeDate": "2025-01-24T14:00:00Z", "credentialId": a["credentialId"],
                           "content": CERT, "status": a["credentialStatus"],
                           "participant": {"id": body["id"], "organization": body["organization"],
                                           "tierOnePublicKey": "x", "creationTimestamp": "2025-01-20T17:32:28Z",
                                           "updateTimestamp": NOW}}]}

    # routing
    def install(self, browser_context):
        browser_context.route(re.compile(r"^[^?]*/tier1/v2/participants.*"), self._idp)
        browser_context.route(re.compile(r"^[^?]*/v1/participants/.*"), self._offb)

    def _log(self, route):
        req = route.request
        parts = urlsplit(req.url)
        body = None
        if req.post_data:
            try:
                body = json.loads(req.post_data)
            except ValueError:
                body = req.post_data
        call = {"method": req.method, "path": parts.path, "query": parse_qs(parts.query), "body": body,
                "at": time.time()}
        self.calls.append(call)
        return call

    def _idp(self, route):
        call = self._log(route)
        path = call["path"]
        m = re.search(r"/tier1/v2/participants/([0-9a-fA-F-]{36})(/credentials)?$", path)
        if m:
            body = self.participants.get(m.group(1))
            if body is None:
                return self._fulfill(route, Answer(**_ans(problem_answer(404, "resourceNotFound"))))
            if m.group(2):
                return route.fulfill(status=200, json=self.credentials(body))
            return route.fulfill(status=200, json=body)
        if re.search(r"/tier1/v2/participants/?$", path):
            if route.request.method != "GET":
                return route.fulfill(status=405, json={})
            q = call["query"]
            statuses = q.get("statuses", [])
            items = [self.participants[i] for i in self.order if i in self.participants
                     and (not statuses or self.participants[i]["status"] in statuses)]
            page = int((q.get("page") or ["0"])[0])
            size = int((q.get("pageSize") or ["10"])[0])
            return route.fulfill(status=200, json={"page": page, "pageSize": size, "total": len(items),
                                                   "items": items[page * size:(page + 1) * size]})
        # existing credential actions and anything else of the Identity Provider: accepted, nothing changes
        return route.fulfill(status=200, json={})

    def _offb(self, route):
        call = self._log(route)
        path, method = call["path"], route.request.method
        m = re.search(r"/v1/participants/([0-9a-fA-F-]{36})/(offboardings|forcedOffboardingRequests)"
                      r"(?:/([0-9a-fA-F-]{36})/(confirmation|cancellation))?$", path)
        if not m:
            return self._fulfill(route, Answer(**_ans(problem_answer(404, "resourceNotFound"))))
        pid, coll, _rid, sub = m.groups()
        if coll == "offboardings" and method == "POST":
            if pid in self.real and ("offboard", pid) not in self.answers:
                return route.continue_()
            ans = self.answers.pop(("offboard", pid), None) or Answer(
                201, attempt_body(pid, "COMPLETED", "OFFBOARDED", [check("ACTIVE_CONTRACTS", "PASSED"),
                                                                  check("ACTIVE_RESOURCE_DESCRIPTIONS", "PASSED")]))
            return self._answer(route, ans)
        if coll == "forcedOffboardingRequests" and method == "GET" and not sub:
            req = self.forced.get(pid)
            return route.fulfill(status=200, json={"items": [req] if req else []})
        if coll == "forcedOffboardingRequests" and method == "POST" and not sub:
            ans = self.answers.pop(("create", pid), None)
            if ans is None:
                req = forced_request(pid, (call["body"] or {}).get("reason", ""), "requester")
                ans = Answer(201, req)
            return self._answer(route, ans)
        if sub == "confirmation":
            ans = self.answers.pop(("confirm", pid), None) or Answer(
                201, attempt_body(pid, "FORCED", "OFFBOARDED", [check("ACTIVE_CONTRACTS", "NOT_POSSIBLE"),
                                                               check("ACTIVE_RESOURCE_DESCRIPTIONS", "PASSED")]))
            return self._answer(route, ans)
        if sub == "cancellation":
            ans = self.answers.pop(("cancel", pid), None)
            if ans is None:
                req = dict(self.forced.get(pid) or forced_request(pid, "x", "requester"))
                req["state"] = "CANCELLED"
                req["cancelledBy"] = "operator"
                ans = Answer(200, req)
            return self._answer(route, ans)
        return route.fulfill(status=200, json={"items": []})

    def _answer(self, route, ans):
        if ans.kind == "hold" or ans.delay:
            self.pending.append([route, time.time() + (ans.delay or 10 ** 6), ans])
            return None
        return self._fulfill(route, ans)

    def _fulfill(self, route, ans):
        if ans.after:
            ans.after()
        if ans.kind == "abort":
            return route.abort("connectionfailed")
        if ans.kind == "real":
            return route.continue_()
        if isinstance(ans.body, (dict, list)):
            return route.fulfill(status=ans.status, body=json.dumps(ans.body),
                                 headers={"Content-Type": ans.content_type})
        return route.fulfill(status=ans.status, body=ans.body or "", headers={"Content-Type": ans.content_type})

    def release_due(self, force=False):
        now = time.time()
        for item in list(self.pending):
            route, due, ans = item
            if force or due <= now:
                self.pending.remove(item)
                try:
                    self._fulfill(route, ans)
                except Exception:  # noqa: BLE001  the page may have gone
                    pass

    def abort_pending(self):
        for route, _due, _ans in self.pending:
            try:
                route.abort("connectionfailed")
            except Exception:  # noqa: BLE001
                pass
        self.pending = []

    # call journal
    def posts(self, since=0.0, pid=None, kind=None):
        out = []
        for c in self.calls:
            if c["method"] != "POST" or c["at"] < since or "/v1/participants/" not in c["path"]:
                continue
            if pid and pid not in c["path"]:
                continue
            if kind == "offboard" and not c["path"].endswith("/offboardings"):
                continue
            if kind == "create" and not c["path"].endswith("/forcedOffboardingRequests"):
                continue
            if kind in ("confirm", "cancel") and not c["path"].endswith(
                    {"confirm": "/confirmation", "cancel": "/cancellation"}[kind]):
                continue
            out.append(c)
        return out

    def reads_of(self, pid, since):
        return [c for c in self.calls if c["method"] == "GET" and c["at"] >= since and "/tier1/v2/participants" in
                c["path"] and (pid in c["path"] or re.search(r"/participants/?$", c["path"]))]

    def list_reads(self, since=0.0):
        return [c for c in self.calls if c["method"] == "GET" and c["at"] >= since
                and re.search(r"/tier1/v2/participants/?$", c["path"])]


def _ans(d):
    return {"status": d["status"], "body": d["body"], "content_type": d["content_type"]}


def forced_request(pid, reason, requested_by, state="PENDING"):
    return {"id": str(uuid.uuid4()), "participantId": pid, "state": state, "reason": reason,
            "basedOnOffboardingId": str(uuid.uuid4()), "requestedBy": requested_by,
            "requestedAt": "2026-12-04T09:30:00Z", "expiresAt": "2026-12-09T09:30:00Z"}


# ---- browser ---------------------------------------------------------------------------------------------------
class Browser:
    """One Playwright instance for the run; one fresh context per scenario (and per login)."""

    def __init__(self):
        from playwright.sync_api import sync_playwright
        self._pw = sync_playwright().start()
        headless = os.environ.get("UI_HEADED", "0") != "1"
        self.browser = self._pw.chromium.launch(headless=headless)

    def new_context(self):
        # No storage_state: every context starts without cookies, local storage or a session.
        return self.browser.new_context(viewport={"width": 1400, "height": 1000}, locale="en-GB",
                                        timezone_id="Europe/Brussels")

    def close(self):
        try:
            self.browser.close()
        finally:
            self._pw.stop()


class Session:
    """The state of one scenario in the browser."""

    def __init__(self, browser, rid):
        self.browser = browser
        self.fake = Fake(rid)
        self.ctx = None
        self.page = None
        self.user = None
        self.dialogs = []          # browser dialogs seen: (type, message)
        self.mark = 0.0            # start of the window for 'no call has been made'
        self.answer_at = None

    def open_context(self):
        self.close_context()
        self.ctx = self.browser.new_context()
        self.fake.install(self.ctx)
        self.page = self.ctx.new_page()
        self.page.set_default_timeout(15000)
        self.page.on("dialog", self._on_dialog)

    def _on_dialog(self, dialog):
        self.dialogs.append((dialog.type, dialog.message))
        try:
            dialog.dismiss()
        except Exception:  # noqa: BLE001
            pass

    def close_context(self):
        if self.ctx is not None:
            self.fake.abort_pending()
            try:
                self.ctx.close()
            except Exception:  # noqa: BLE001
                pass
        self.ctx = None
        self.page = None

    # waiting with the fake pumped
    def wait(self, ms):
        end = time.time() + ms / 1000.0
        while True:
            self.fake.release_due()
            left = end - time.time()
            if left <= 0:
                return
            self.page.wait_for_timeout(min(200, int(left * 1000) + 1))

    def eventually(self, fn, timeout=15.0, what="condition"):
        """Calls fn until it returns a true value or raises no AssertionError; pumps held answers meanwhile."""
        end = time.time() + timeout
        last = None
        while True:
            self.fake.release_due()
            try:
                value = fn()
                if value or value is None:
                    return value
                last = AssertionError(what + " not met")
            except AssertionError as exc:
                last = exc
            except Exception as exc:  # noqa: BLE001  playwright errors while the page changes
                last = AssertionError(f"{what}: {exc}")
            if time.time() > end:
                raise last
            self.page.wait_for_timeout(200)

    # login
    def login(self, user):
        name, password = config.user_credentials(user)
        self.open_context()
        pg = self.page
        pg.goto(config.UI_URL + LIST_ROUTE)
        pg.get_by_label("Username or email").fill(name)
        pg.get_by_label("Password", exact=True).fill(password)
        pg.get_by_role("button", name="Sign In").click()
        pg.wait_for_url(re.compile("^" + re.escape(config.UI_URL) + ".*"), timeout=20000)
        self.eventually(lambda: pg.get_by_role("heading", name=t("participants.list.title")).is_visible(),
                        what="participant list after login")
        self.user = user

    def goto(self, path):
        since = time.time()
        self.page.goto(config.UI_URL + path)
        return since
