"""Browser support for the @ui scenarios (Playwright for Python).

Elements are found by the visible texts of specs/ux/texts.json (fixtures/texts.json), never by ids or
classes of the build. The browser starts without any stored session in every scenario.

The Identity Provider stub answers the participant list from mappings the scenario registers (the stack has
none for the list). The Offboarding API can be answered by the real backend or, for answers the real service
cannot be made to give on demand, by a canned answer given at the network level of the browser.
"""
import itertools
import json
import os
import re
import time
import uuid
from datetime import datetime, timedelta, timezone

import requests

from . import config, contracts, sim, wm

HERE = os.path.dirname(__file__)
TEXTS = json.load(open(os.path.join(HERE, "..", "..", "fixtures", "texts.json"), encoding="utf-8"))
LIST_PATH = "/identity-provider/participants"
PSTATUS = sim.PSTATUS
NAV_TIMEOUT = 20000


def T(key, **kw):
    s = TEXTS[key]
    for k, v in kw.items():
        s = s.replace("{%s}" % k, str(v))
    return s


STATUS_LABEL = {s: TEXTS["participants.status." + s] for s in PSTATUS}


def reason_text(rid):
    return "Participant asked to leave the data space, case GA-2026-114 run %s." % rid


# ---------------------------------------------------------------- browser

_pw = None
_browser = None


def browser():
    global _pw, _browser
    if _browser is None:
        from playwright.sync_api import sync_playwright
        _pw = sync_playwright().start()
        _browser = _pw.chromium.launch(headless=os.environ.get("UI_HEADED", "0") != "1")
    return _browser


def shutdown():
    global _pw, _browser
    try:
        if _browser:
            _browser.close()
        if _pw:
            _pw.stop()
    except Exception:
        pass
    _browser = None
    _pw = None


class UIState:
    """Everything one scenario knows about the browser side."""

    def __init__(self, rid):
        self.rid = rid
        self.user = "operator1"
        self.context = None
        self.page = None
        self.calls = []                # browser requests to the Offboarding API: (method, path+query, body)
        self.answers = {}              # key -> canned answer, see Fake
        self.forced = []               # forced requests the fake API lists
        self.entries = []              # list entries: participants (published or static)
        self.dynamic = None            # the participant whose status changes during the scenario
        self.dialogs = []              # browser dialogs seen: (type, message)
        self.dialog_action = "accept"  # what to do with a browser dialog
        self.logged_in = False
        self.pending = None            # a flow set up by a Given and run by the When that gives the answer
        self.obs = {}                  # observations per case
        self.fake_listed = False
        self.page_size = 10
        self.kc_visits = []            # visits of the login page of Keycloak
        self.routes = []               # (due time, route, answer): answers that wait for their delay


def new_state(rid):
    return UIState(rid)


def open_context(u, user=None):
    """A fresh browser context: no cookies, no storage, no earlier session."""
    u.user = user or u.user
    close_context(u)
    u.context = browser().new_context(viewport={"width": 1280, "height": 900}, storage_state=None, locale="en-GB",
                                      timezone_id="Europe/Brussels")
    u.context.set_default_timeout(NAV_TIMEOUT)
    u.page = u.context.new_page()
    u.calls = []
    u.dialogs = []
    u.logged_in = False

    def on_request(req):
        if "/protocol/openid-connect/auth" in req.url and req.resource_type == "document":
            u.kc_visits.append(req.url)
        m = re.search(r"/v1/(.*)$", req.url)
        if m and "/realms/" not in req.url:
            u.calls.append((req.method, "/" + m.group(1), req.post_data))
    u.page.on("request", on_request)

    def on_dialog(d):
        u.dialogs.append((d.type, d.message))
        try:
            if u.dialog_action == "accept":
                d.accept()
            else:
                d.dismiss()
        except Exception:
            pass
    u.page.on("dialog", on_dialog)
    u.context.route(re.compile(r".*/v1/participants/.*"), lambda route: _route(u, route))
    return u.page


def close_context(u):
    try:
        if u.context:
            u.context.close()
    except Exception:
        pass
    u.context = None
    u.page = None


# ---------------------------------------------------------------- login

def login(u, path=LIST_PATH):
    page = u.page
    page.goto(config.UI_URL + path)
    kc = page.get_by_label("Username or email")
    kc.wait_for(state="visible")
    kc.fill(u.user)
    page.get_by_label("Password", exact=True).fill(u.user + config.PASSWORD_SUFFIX)
    page.get_by_role("button", name="Sign In").click()
    page.wait_for_url(re.compile(r".*localhost:%s.*" % re.escape(config.UI_URL.rsplit(":", 1)[-1])), timeout=30000)
    u.logged_in = True
    wait_settled(page)


def wait_settled(page, ms=300):
    try:
        page.wait_for_load_state("networkidle", timeout=10000)
    except Exception:
        pass
    page.wait_for_timeout(ms)


def goto(u, path):
    """Open a page of the UI; log in first when the browser holds no session."""
    if not u.logged_in:
        login(u, path)
        # the identity provider may land on the start page: go to the wanted page
        if not page_path(u.page).startswith(path.split("?")[0]):
            u.page.goto(config.UI_URL + path)
    else:
        u.page.goto(config.UI_URL + path)
    wait_settled(u.page)


def page_path(page):
    m = re.match(r"https?://[^/]+(.*)$", page.url)
    return m.group(1) if m else page.url


# ---------------------------------------------------------------- list stub

SUBSETS = [None] + [list(c) for n in (1, 2, 3) for c in itertools.combinations(PSTATUS, n)]


def entry_status(e, state):
    if e["dyn"]:
        return state
    return e["status"]


_orig_participant_json = sim.participant_json


def _patched_participant_json(p, status):
    if getattr(p, "no_authority_flag", False):
        p.exempt.add("participant")
        body = _orig_participant_json(p, status)
        body.pop("isAuthority", None)
        return body
    return _orig_participant_json(p, status)


sim.participant_json = _patched_participant_json


def _detail(p, status):
    body = sim.participant_json(p, status)
    body["credential"] = {"credentialId": "zT" + p.id.replace("-", "")[:30], "status": "VALID" if status == "ACTIVE" else "SUSPENDED",
                          "issuanceDate": "2025-01-21T14:00:00Z", "expiryDate": "2070-01-23T14:00:00Z",
                          "lastStatusChangeDate": "2025-01-21T14:00:00Z"}
    return body


def publish_list(u):
    """Register the answers of listParticipants (all filter sets, pages 0 to 4)."""
    owner = u.rid + ":ui-list"
    wm.stubs().s.post(wm.stubs().base + "/mappings/remove-by-metadata",
                      json={"matchesJsonPath": {"expression": "$.owner", "equalTo": owner}}, timeout=60)
    dyn = u.dynamic
    if dyn is not None:
        reach = PSTATUS[PSTATUS.index(dyn.status):]
        sn = "p-%s-%d" % (dyn.id, dyn.gen)
    else:
        reach = [None]
        sn = None
    maps = []
    for state in reach:
        for subset in SUBSETS:
            sel = [e for e in u.entries if subset is None or entry_status(e, state) in subset]
            pages = max(1, (len(sel) + u.page_size - 1) // u.page_size)
            for pg in range(min(pages, 5)):
                chunk = sel[pg * u.page_size:(pg + 1) * u.page_size]
                items = [_detail(e["p"], entry_status(e, state)) for e in chunk]
                body = {"self": "/participants?page=%d&pageSize=%d" % (pg, u.page_size), "page": pg,
                        "pageSize": u.page_size, "total": len(sel), "items": items}
                if state is None or True:
                    contracts.check("idp", "ParticipantPagedResponse", body, "stub answer list")
                orders = [[]] if subset is None else [list(x) for x in itertools.permutations(subset)]
                for order in orders:
                    q = {}
                    if subset is None:
                        q["statuses"] = {"absent": True}
                    else:
                        q["statuses"] = {"hasExactly": [{"equalTo": s} for s in order]}
                    variants = [dict(q, page={"equalTo": str(pg)})]
                    if pg == 0:
                        variants.append(dict(q, page={"absent": True}))
                    for qq in variants:
                        m = sim._m(u.rid, {"method": "GET", "urlPath": config.IDP + "/participants", "queryParameters": qq},
                                   sim._resp(200, body), priority=2, scenario=sn if state is not None else None,
                                   req_state=("Started" if state == dyn.status else state) if state is not None else None)
                        m["metadata"] = {"rid": u.rid, "owner": owner}
                        maps.append(m)
    wm.stubs().import_mappings(maps)


def list_requests(since_ms=0):
    """Calls the UI made to listParticipants (journal of the stubs), oldest first."""
    reqs = wm.stubs().find({"method": "GET", "urlPath": config.IDP + "/participants"})
    return [r for r in reqs if r.get("loggedDate", 0) > since_ms and not wm.header(r, "X-Test-Probe")]


def now_ms():
    return int(time.time() * 1000)


# ---------------------------------------------------------------- canned answers for the Offboarding API

def iso(dt=None):
    return sim.iso(dt)


def attempt_body(p, result, checks=None, status=None, notification=None, revoked=2, disabled=1, failed_rev=0,
                 failed_acc=0, forced=None, reason=None, rid=None):
    status = status or {"COMPLETED": "OFFBOARDED", "FORCED": "OFFBOARDED", "STOPPED": "ACTIVE", "INTERRUPTED": "OFFBOARDING"}[result]
    if notification is None:
        notification = "QUEUED" if result in ("COMPLETED", "FORCED") else "NOT_APPLICABLE"
    uid = [str(uuid.uuid4()) for _ in range(disabled)]
    body = {"id": str(uuid.uuid4()), "participant": {"id": p.id, "status": status},
            "requestedBy": str(uuid.uuid4()), "requestedAt": iso(), "finishedAt": iso(),
            "result": result, "reason": reason or reason_text(rid or "x"),
            "checks": checks if checks is not None else [{"check": "ACTIVE_CONTRACTS", "outcome": "PASSED"},
                                                         {"check": "ACTIVE_RESOURCE_DESCRIPTIONS", "outcome": "PASSED"}],
            "revokedCredentials": revoked, "failedRevocations": failed_rev, "disabledAccounts": disabled,
            "disabledUserIds": uid, "failedAccounts": failed_acc, "notification": notification}
    if forced:
        body["forcedRequest"] = forced
    contracts.check("offb", "Offboarding", body, "canned attempt")
    return body


def problem_body(typ, status, rid=None):
    titles = {"invalidInput": "Invalid input", "authenticationRequired": "Authentication required", "accessDenied": "Access denied",
              "resourceNotFound": "Resource not found", "notAcceptable": "Not acceptable", "invalidState": "Invalid state",
              "resourceInUse": "Resource in use", "sameOperator": "Same operator", "internalError": "Internal error",
              "dependencyUnavailable": "Dependency unavailable", "unsupportedMediaType": "Unsupported media type",
              "payloadTooLarge": "Payload too large", "methodNotAllowed": "Method not allowed"}
    body = {"type": "urn:problem-type:simpl:offboarding:" + typ, "title": titles.get(typ, typ), "status": status,
            "detail": "A detail text that the UI must not show: %s" % uuid.uuid4().hex[:6], "instance": sim.instance()}
    contracts.check("offb", "Problem", body, "canned problem")
    return body


def forced_body(p, state="PENDING", requested_by=None, confirmed_by=None, expires=None, reason=None, rid=None):
    now = datetime.now(timezone.utc)
    body = {"id": str(uuid.uuid4()), "participantId": p.id, "state": state,
            "reason": reason or ("Agent gone for good, forced request of run %s." % (rid or "x")),
            "basedOnOffboardingId": str(uuid.uuid4()), "requestedBy": requested_by or str(uuid.uuid4()),
            "requestedAt": iso(now - timedelta(hours=1)), "expiresAt": iso(expires or now + timedelta(days=3))}
    if confirmed_by:
        body["confirmedBy"] = confirmed_by
    contracts.check("offb", "ForcedOffboardingRequest", body, "canned forced request")
    return body


def put_status(p, status):
    """What the real service does to the Identity Provider: move the participant in the stub."""
    order = PSTATUS
    cur = sim_status(p)
    for nxt in order[order.index(cur) + 1: order.index(status) + 1]:
        r = requests.put("%s%s/participants/%s/status" % (config.STUBS_URL, config.IDP, p.id), json={"status": nxt}, timeout=30)
        if r.status_code != 200:
            raise AssertionError("moving %s to %s in the stub answered %s %s" % (p.id, nxt, r.status_code, r.text[:200]))
    p.status = status


def sim_status(p):
    r = requests.get("%s%s/participants/%s/status" % (config.STUBS_URL, config.IDP, p.id), headers={"X-Test-Probe": "1"}, timeout=30)
    if r.status_code != 200:
        raise AssertionError("reading the status of %s in the stub answered %s" % (p.id, r.status_code))
    return r.json()["status"]


class Answer:
    """A canned answer to one Offboarding API call. effect runs when the call arrives (what the service would have done)."""

    def __init__(self, status=200, body=None, delay=0.0, abort=False, effect=None, ctype=None):
        self.status = status
        self.body = body
        self.delay = delay
        self.abort = abort
        self.effect = effect
        self.ctype = ctype


def _route(u, route):
    req = route.request
    m = re.search(r"/v1(/participants/[^?]*)(\?.*)?$", req.url)
    if not m:
        return route.continue_()
    path = m.group(1)
    key = None
    if req.method == "POST" and re.fullmatch(r"/participants/[^/]+/offboardings", path):
        key = "offboard"
    elif req.method == "POST" and re.fullmatch(r"/participants/[^/]+/forcedOffboardingRequests", path):
        key = "forced-create"
    elif req.method == "POST" and path.endswith("/confirmation"):
        key = "forced-confirm"
    elif req.method == "POST" and path.endswith("/cancellation"):
        key = "forced-cancel"
    elif req.method == "GET" and re.fullmatch(r"/participants/[^/]+/forcedOffboardingRequests", path):
        key = "forced-list"
    elif req.method == "GET" and re.fullmatch(r"/participants/[^/]+/offboardings/[^/]+", path):
        key = "get-attempt"
    if key == "forced-list" and key not in u.answers:
        items = [f for f in u.forced]
        qs = req.url.split("?", 1)[1] if "?" in req.url else ""
        states = [x.split("=", 1)[1] for x in qs.split("&") if x.startswith("states=")]
        states = [s for v in states for s in v.split(",")]
        pid = path.split("/")[2]
        items = [f for f in items if f["participantId"] == pid and (not states or f["state"] in states)]
        return route.fulfill(status=200, content_type="application/json", body=json.dumps({"items": items}))
    ans = u.answers.get(key)
    if ans is None:
        return route.continue_()
    if ans.effect:
        ans.effect()
    if ans.delay:
        u.routes.append((time.time() + ans.delay, route, ans))   # answered later by pump(), never by blocking the browser
        return
    _answer(route, ans)


def _answer(route, ans):
    try:
        if ans.abort:
            return route.abort("connectionreset")
        ctype = ans.ctype or ("application/problem+json" if ans.status >= 400 else "application/json")
        route.fulfill(status=ans.status, content_type=ctype, body=json.dumps(ans.body) if ans.body is not None else "")
    except Exception:
        pass     # the page gave up on the call before the answer was sent (the 75 seconds, a reload)


def pump(u):
    """Send the canned answers whose delay is over."""
    now = time.time()
    due = [r for r in u.routes if r[0] <= now]
    u.routes = [r for r in u.routes if r[0] > now]
    for _, route, ans in due:
        _answer(route, ans)


def pause(u, ms):
    end = time.time() + ms / 1000.0
    while time.time() < end:
        u.page.wait_for_timeout(100)
        pump(u)


# ---------------------------------------------------------------- finding things by visible text

def org_row(page, org):
    return page.get_by_role("row").filter(has_text=org)


def row_action(page, org, key):
    """An action of a participant row, by its visible text (and the accessible name of the texts catalogue)."""
    aria_key = {"participants.action.offboard": "participants.action.offboard.aria",
                "participants.action.repeatOffboard": "participants.action.repeatOffboard.aria"}.get(key)
    row = org_row(page, org)
    cands = []
    if aria_key:
        cands.append(page.get_by_label(T(aria_key, organization=org), exact=True))
    cands.append(row.get_by_text(T(key), exact=True))
    loc = cands[0]
    for c in cands[1:]:
        loc = loc.or_(c)
    return loc


def detail_action(page, org, key):
    aria_key = {"participants.action.offboard": "participants.action.offboard.aria",
                "participants.action.repeatOffboard": "participants.action.repeatOffboard.aria",
                "participants.action.reviewForced": "participants.action.reviewForced.aria"}.get(key)
    loc = page.get_by_text(T(key), exact=True)
    if aria_key:
        loc = page.get_by_label(T(aria_key, organization=org), exact=True).or_(loc)
    return loc


def action(u, org, key, where):
    return row_action(u.page, org, key) if where == "list" else detail_action(u.page, org, key)


def dialog(page):
    """The open dialog (the dialog role of a modal; every dialog of the stories is a modal)."""
    return page.get_by_role("dialog")


def dialog_text(page):
    d = dialog(page)
    try:
        if d.count():
            return d.first.inner_text()
    except Exception:
        pass
    return ""


def body_text(page):
    return page.inner_text("body")


def visible(loc, timeout=8000):
    try:
        loc.first.wait_for(state="visible", timeout=timeout)
        return True
    except Exception:
        return False


def button(page, text, scope=None):
    root = scope if scope is not None else page
    return root.get_by_role("button", name=text, exact=True).or_(root.get_by_text(text, exact=True))


def wait_result(u, timeout=15000):
    """Wait until the dialog shows an end state: its Close action, or a repeat or review action."""
    page = u.page
    end = time.time() + timeout / 1000.0
    d = dialog(page)
    while time.time() < end:
        try:
            if d.count():
                t = d.first.inner_text()
                if T("offb.result.close") in t.split("\n") or T("offb.result.close") in [x.strip() for x in t.split("\n")]:
                    return True
        except Exception:
            pass
        pause(u, 200)
    return False


def start_offboard(u, p, where="list", forced_answer=None):
    """Open the confirmation dialog of P (from the list or the detail page)."""
    a = action(u, p.org, "participants.action.offboard", where)
    a.first.click()
    title = T("offb.confirm.title", organization=p.org)
    if not visible(u.page.get_by_text(title, exact=True)):
        raise AssertionError("the confirmation dialog '%s' did not open; page text: %s" % (title, body_text(u.page)[:300]))


def reason_field(u):
    page = u.page
    lab = T("offb.confirm.reason.label")
    return page.get_by_label(lab, exact=True).or_(page.get_by_label(lab.replace(" (required)", ""))).first


def fill_reason(u, text):
    f = reason_field(u)
    f.click()
    f.fill(text)


def confirm_button(u, key="offb.confirm.submit"):
    d = dialog(u.page)
    scope = d.first if d.count() else u.page
    return button(u.page, T(key), scope).first


def observe(u, p=None):
    """A snapshot of what the operator sees."""
    page = u.page
    o = {"body": body_text(page), "dialog": dialog_text(page), "url": page_path(page),
         "posts": [c for c in u.calls if c[0] == "POST" and c[1].endswith("/offboardings")],
         "calls": list(u.calls), "dialogs": list(u.dialogs)}
    return o


def has_text(o, s):
    return s in o["body"] or s in o["dialog"]


def row_text(page, org):
    r = org_row(page, org)
    return r.first.inner_text() if r.count() else None
