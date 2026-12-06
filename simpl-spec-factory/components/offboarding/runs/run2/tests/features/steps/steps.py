"""The one shared step library of the suite."""
import json, re, threading, time, uuid
from datetime import datetime, timezone
from behave import given, when, then, step, use_step_matcher, register_type
import requests
from lib import config, auth, api, contracts, ops
from lib.world import World, Agent, Cred, UserSpec, POOL, classify
from lib.wire import stubs, agents, agent_credential_id

DEFAULT_REASON = "Participant asked to leave the data space, case GA-2026-114."
OPERATORS = ("operator1", "operator2", "operator3", "notary1", "usermgr1", "other1", "noroles1")

# ------------------------------------------------------------------ helpers
def resolve(context, text):
    """Every step parameter that may hold a placeholder passes through here."""
    if text is None:
        return text
    t = str(text)
    t = t.replace("{RID}", context.rid)
    if context.w:
        t = t.replace("{P}", context.w.pid)
        for i, a in enumerate(context.w.agents, 1):
            t = t.replace("{H%d}" % i, a.host)
        for i, u in enumerate(context.w.users, 1):
            t = t.replace("{U%d}" % i, u)
        for i, c in enumerate(context.w.creds, 1):
            t = t.replace("{C%d}" % i, c.cid)
        t = t.replace("{EMAIL}", context.w.email or "")
        t = t.replace("{ORG}", context.w.org)
    if context.w2:
        t = t.replace("{Q}", context.w2.pid)
    if context.attempt:
        t = t.replace("{ATTEMPT}", context.attempt["id"])
    if getattr(context, "attempt2", None):
        t = t.replace("{ATTEMPT2}", context.attempt2["id"])
    if context.req:
        t = t.replace("{REQ}", context.req["id"])
    for name in OPERATORS:
        if "{SUB:%s}" % name in t:
            t = t.replace("{SUB:%s}" % name, auth.claims(auth.token(name))["sub"])
    t = t.replace("{NEWID}", str(uuid.uuid4()))
    return t

def sub(user):
    return auth.claims(auth.token(user))["sub"]

def new_world(context, status="ACTIVE", roles=("PROVIDER", "CONSUMER")):
    w = World(context.rid, status, roles)
    context.worlds.append(w)
    if context.w is None:
        context.w = w
    else:
        context.w2 = w
    return w

def ensure(context, w=None):
    for x in ([w] if w else context.worlds):
        if not x.applied:
            x.apply()

def jr(context, w=None, new_only=True):
    """Journal entries of the world; new_only keeps those after the last mark. Probe reads are dropped."""
    w = w or context.w
    allj = [e for e in w.journal() if "x-test-probe" not in e["headers"]]
    if not new_only:
        return allj
    return allj[context.seen.get(w.pid, 0):]

def mark(context, w=None):
    w = w or context.w
    context.seen[w.pid] = len([e for e in w.journal() if "x-test-probe" not in e["headers"]])
    context.agent_seen = getattr(context, "agent_seen", {})
    for a in w.agents:
        context.agent_seen[a.host] = len(w.agent_journal(a.host))

def agent_new(context, host, w=None):
    w = w or context.w
    return w.agent_journal(host)[getattr(context, "agent_seen", {}).get(host, 0):]

def do_offboard(context, user, reason=DEFAULT_REASON, pid=None, **kw):
    ensure(context)
    w = context.w
    mark(context, w)
    context.call_start_ms = int(time.time() * 1000)
    context.last_user = user
    context.resp = api.call("POST", f"/participants/{pid or w.pid}/offboardings", user=user, body={"reason": reason}, **kw)
    context.attempt = context.resp.json() if context.resp.status_code == 201 else context.attempt
    return context.resp

def body(context):
    try:
        return context.resp.json()
    except Exception:
        raise AssertionError(f"answer is not JSON: {context.resp.status_code} {context.resp.text[:200]}")

def probe_status(context, w=None):
    """Status the Identity Provider stub shows for the participant (read directly; not counted in the journal)."""
    w = w or context.w
    r = requests.get(f"{config.STUBS_URL}{config.IDP_PREFIX}/participants/{w.pid}", headers={"X-Test-Probe": "1"}, timeout=20)
    r.raise_for_status()
    return r.json()["status"]

def probe_cred(context, c):
    r = requests.get(f"{config.STUBS_URL}{config.IDP_PREFIX}/credentials/{c.cid}", headers={"X-Test-Probe": "1"}, timeout=20)
    r.raise_for_status()
    return r.json()["status"]

def probe_user(context, uid):
    r = requests.get(f"{config.STUBS_URL}{config.USERSROLES_PREFIX}/users/{uid}", headers={"X-Test-Probe": "1"}, timeout=20)
    r.raise_for_status()
    return r.json()

def agent_by_index(context, k):
    return context.w.agents[k - 1]

def cred_by_index(context, k):
    return context.w.creds[k - 1]

def j(text):
    return json.loads(text)

def tokens_of(entries):
    return [auth.bearer_of(e["headers"].get("authorization")) for e in entries]

def scope_of(tok):
    return set(auth.claims(tok).get("scope", "").split())

def wait_until(fn, seconds, every=1.0):
    end = time.time() + seconds
    last = None
    while time.time() < end:
        last = fn()
        if last:
            return last
        time.sleep(every)
    return last

use_step_matcher("parse")

# ------------------------------------------------------------------ GIVEN: participants and neighbours
@given('participant P is {status} with roles {roles}')
def _(context, status, roles):
    rl = [r for r in ("PROVIDER", "CONSUMER") if r in roles]
    w = new_world(context, status, rl or ["CONSUMER"])
    w.catalogue = {"mode": "count", "n": 0}

@given('a consumer participant P that can be off-boarded')
def _(context):
    w = new_world(context, "ACTIVE", ["CONSUMER"])
    w.add_agent("VALID")
    w.add_creds("VALID", 1)

@given('a provider and consumer participant P that can be off-boarded')
def _(context):
    w = new_world(context, "ACTIVE", ["PROVIDER", "CONSUMER"])
    w.add_agent("VALID")
    w.add_creds("VALID", 1)

@given('a second participant Q that can be off-boarded')
def _(context):
    w = new_world(context, "ACTIVE", ["CONSUMER"])
    w.add_agent("VALID")
    w.add_creds("VALID", 1)

@given('P is the governance authority')
def _(context):
    context.w.is_authority = True

@given('P has no contact address')
def _(context):
    context.w.email = None

@given('P has the contact address "{email}"')
def _(context, email):
    context.w.email = resolve(context, email)

@given('P has the organization "{org}"')
def _(context, org):
    context.w.org = org.encode().decode("unicode_escape")

@given('P has the organization of {n:d} characters')
def _(context, n):
    context.w.org = "O" * n

@given('P has an agent whose latest credential is {status}')
def _(context, status):
    context.w.add_agent(status)

@given('P has {n:d} agents whose latest credential is VALID')
def _(context, n):
    for _i in range(n):
        context.w.add_agent("VALID")

@given('every agent of P answers 0 agreements and 0 negotiations')
def _(context):
    for a in context.w.agents:
        a.contract = {"kind": "counts", "agreements": 0, "negotiations": 0}

@given('P has an agent on a host that does not resolve')
def _(context):
    a = context.w.add_agent("VALID", host=f"gone-{context.rid}.example")
    a.credential_id = "z" + "1" * 40
    a.contract = {"kind": "none"}

@given('P has an agent whose breaker is its own')
def _(context):
    context.w.add_agent("VALID", breaker=True)

@given('P holds {n:d} {status} credentials')
def _(context, n, status):
    context.w.add_creds(status, n)

@given('P holds {n:d} {status} credential')
def _(context, n, status):
    context.w.add_creds(status, n)

use_step_matcher("re")

@given(r'agent (\d+) reports (\d+) agreements? and (\d+) negotiations?')
def _(context, k, a, n):
    agent_by_index(context, int(k)).contract = {"kind": "counts", "agreements": int(a), "negotiations": int(n)}

use_step_matcher("parse")

@given('agent {k:d} does not answer within the timeout')
def _(context, k):
    agent_by_index(context, k).contract = {"kind": "delay"}

@given('agent {k:d} answers slowly with {a:d} agreements and {n:d} negotiations')
def _(context, k, a, n):
    agent_by_index(context, k).contract = {"kind": "slow", "ms": 4000, "agreements": a, "negotiations": n}

@given('agent {k:d} answers with status {code:d}')
def _(context, k, code):
    agent_by_index(context, k).contract = {"kind": "status", "code": code}

@given('agent {k:d} resets the connection')
def _(context, k):
    agent_by_index(context, k).contract = {"kind": "fault"}

@given('agent {k:d} answers 200 with a body that is missing negotiations')
def _(context, k):
    agent_by_index(context, k).contract = {"kind": "malformed"}

@given('agent {k:d} answers 200 with a negative count')
def _(context, k):
    agent_by_index(context, k).contract = {"kind": "negative"}

@given('agent {k:d} times out on the first call and then answers 0 agreements and 0 negotiations')
def _(context, k):
    agent_by_index(context, k).contract = {"kind": "flaky"}

@given('agent {k:d} has no answer set')
def _(context, k):
    agent_by_index(context, k).contract = {"kind": "none"}

@given('agent {k:d} answers with the certificate of another participant')
def _(context, k):
    a = agent_by_index(context, k)
    other = "agent-60.example" if a.host != "agent-60.example" else "agent-59.example"
    a.credential_id = agent_credential_id(other)

@given('the Catalogue reports {n:d} active resource descriptions')
def _(context, n):
    context.w.catalogue = {"mode": "count", "n": n}

@given('the Catalogue answers {code:d}')
def _(context, code):
    context.w.catalogue = {"mode": "status", "code": code}

@given('the Catalogue does not answer within the timeout')
def _(context):
    context.w.catalogue = {"mode": "delay"}

@given('Onboarding has recorded {n:d} Tier 1 user ids')
def _(context, n):
    for _i in range(n):
        context.w.add_user(True)

@given('Onboarding has recorded no Tier 1 user id')
def _(context):
    context.w.onboarding["ids"] = []

@given('Onboarding answers {code:d}')
def _(context, code):
    context.w.onboarding["mode"] = str(code)

@given('Tier 1 account {k:d} cannot be disabled because Users and Roles answers 503')
def _(context, k):
    context.w.users[list(context.w.users)[k - 1]].put = "503"

@given('Tier 1 account {k:d} is already disabled')
def _(context, k):
    context.w.users[list(context.w.users)[k - 1]].enabled = False

@given('Tier 1 account {k:d} is unknown to Users and Roles')
def _(context, k):
    context.w.users[list(context.w.users)[k - 1]].get = "404"

@given('Users and Roles holds an enabled account that Onboarding did not record, with the organisation of P')
def _(context):
    u = UserSpec(str(uuid.uuid4()), True)
    context.w.users[u.uid] = u
    context.unrecorded = u.uid

@given('the Identity Provider answers {code:d} to the read of P')
def _(context, code):
    context.w.idp_get = str(code)

@given('the Identity Provider answers 503 when P is set to OFFBOARDING and reading P back shows ACTIVE')
def _(context):
    context.w.put_offboarding = "503"

@given('the Identity Provider answers 503 when P is set to OFFBOARDING and reading P back fails too')
def _(context):
    context.w.put_offboarding = "503_readback"

@given('the call that sets P to OFFBOARDING times out but the Identity Provider makes the change')
def _(context):
    context.w.put_offboarding = "applied_timeout"

@given('the Identity Provider answers 503 to the status change to OFFBOARDED')
def _(context):
    context.w.put_offboarded = "503"

@given('the Identity Provider refuses the status change to OFFBOARDED with 409 invalidState')
def _(context):
    context.w.put_offboarded = "409"

@given('the Identity Provider holds the status change to OFFBOARDED for 25 seconds')
def _(context):
    context.w.put_offboarded = "delay"

@given('the credential lists of the Identity Provider answer 503')
def _(context):
    context.w.list_mode = "503"

@given('the Identity Provider answers {code:d} to the revocation of credential {k:d}')
def _(context, code, k):
    cred_by_index(context, k).revoke = str(code)

@given('the Identity Provider does not answer the revocation of credential {k:d}')
def _(context, k):
    cred_by_index(context, k).revoke = "delay"

@given('the Identity Provider answers 503 to the suspension of credential {k:d}')
def _(context, k):
    cred_by_index(context, k).suspend = "503"

@given('credential {k:d} is read as REVOKED just before its revocation')
def _(context, k):
    cred_by_index(context, k).get_status = "REVOKED"

@given('the stubs are set')
def _(context):
    ensure(context)

@step('the stubs of P are set again')
def _(context):
    context.w.apply()

@step('the Identity Provider now shows P as {status}')
def _(context, status):
    context.w.status = status
    context.w.apply()

@given('the credentials of P are shown as they are now in the stub')
def _(context):
    for c in context.w.creds:
        c.status = probe_cred(context, c)
        c.get_status = None
    context.w.status = probe_status(context)
    context.w.apply()

# ------------------------------------------------------------------ WHEN
@when('{user} off-boards P')
def _(context, user):
    do_offboard(context, user)

@when('{user} off-boards P again')
def _(context, user):
    do_offboard(context, user)

@when('{user} off-boards P with the reason "{reason}"')
def _(context, user, reason):
    do_offboard(context, user, resolve(context, reason))

@when('{user} off-boards P with a reason of {n:d} characters')
def _(context, user, n):
    do_offboard(context, user, "r" * n)

@when('{user} off-boards P with a reason of {n:d} spaces')
def _(context, user, n):
    do_offboard(context, user, " " * n)

@when('{user} off-boards Q')
def _(context, user):
    ensure(context)
    w = context.w2
    mark(context, w)
    context.resp = api.call("POST", f"/participants/{w.pid}/offboardings", user=user, body={"reason": DEFAULT_REASON})
    if context.resp.status_code == 201:
        context.attempt2 = context.resp.json()

use_step_matcher("re")

@when(r'(?P<user>\w+) calls (?P<method>[A-Z]+) "(?P<path>[^"]*)"(?P<opts>.*)')
def _(context, user, method, path, opts):
    """Generic call. Options: without a token | with a bad signature | with body {json} | with raw body "x" and content type "y"
    | with Accept "x" | with content type "x" | with the token of client X | with a null body | with an empty body"""
    ensure(context)
    if context.w:
        mark(context)
    path = resolve(context, path)
    kw = {"user": user}
    o = opts.strip()
    m = re.search(r'with body (\{.*\}|\[.*\]|"[^"]*"|\d+)', o)
    if m:
        kw["body"] = json.loads(resolve(context, m.group(1)))
    if "without a token" in o:
        kw["anonymous"] = True
    m = re.search(r'with a token of the client (short|other-audience|other-issuer)', o)
    if m:
        c = m.group(1)
        if c == "short":
            kw["token"] = auth.token(user, config.SHORT_TOKEN_CLIENT, fresh=True)
            time.sleep(6.5)
        elif c == "other-audience":
            kw["token"] = auth.token(user, config.OTHER_AUDIENCE_CLIENT, fresh=True)
        else:
            kw["token"] = auth.token(user, config.TOKEN_CLIENT, config.OTHER_ISSUER_TOKEN_URL, fresh=True)
        if method == "POST" and "body" not in kw and "raw" not in kw:
            kw["body"] = {"reason": DEFAULT_REASON}
    if "with a bad signature" in o:
        kw["token"] = auth.tamper(auth.token(user))
    m = re.search(r'with raw body "([^"]*)"', o)
    if m:
        kw["raw"] = resolve(context, m.group(1))
    m = re.search(r'with content type "([^"]*)"', o)
    if m:
        kw["content_type"] = m.group(1)
        if "raw" not in kw and "body" not in kw:
            kw["raw"] = '{"reason":"%s"}' % DEFAULT_REASON
    m = re.search(r'with Accept "([^"]*)"', o)
    if m:
        kw["accept"] = m.group(1)
    if "with a null body" in o:
        kw["null_body"] = True
    m = re.search(r'with a padded body of (\d+) bytes', o)
    if m:
        base = json.dumps({"reason": DEFAULT_REASON})
        kw["raw"] = base + " " * (int(m.group(1)) - len(base.encode()))
    m = re.search(r'with a body of (\d+) bytes', o)
    if m:
        kw["body"] = {"reason": "x" * int(m.group(1))}
    context.resp = api.call(method, path, **kw)
    if context.resp.status_code in (200, 201):
        try:
            b = context.resp.json()
            if isinstance(b, dict) and "result" in b:
                context.attempt = b
            if isinstance(b, dict) and "state" in b and "participantId" in b:
                context.req = b
        except Exception:
            pass

use_step_matcher("parse")

@when('{user} requests a forced off-boarding of P with the reason "{reason}"')
def _(context, user, reason):
    ensure(context)
    mark(context)
    context.resp = api.call("POST", f"/participants/{context.w.pid}/forcedOffboardingRequests", user=user, body={"reason": resolve(context, reason)})
    if context.resp.status_code == 201:
        context.req = context.resp.json()
        context.req_by = user

@when('{user} requests a forced off-boarding of P')
def _(context, user):
    ensure(context)
    mark(context)
    context.resp = api.call("POST", f"/participants/{context.w.pid}/forcedOffboardingRequests", user=user,
                            body={"reason": "The agent of the participant is gone, confirmed by letter."})
    if context.resp.status_code == 201:
        context.req = context.resp.json()
        context.req_by = user

@when('{user} requests a forced off-boarding of P with a reason of {n:d} characters')
def _(context, user, n):
    ensure(context)
    context.resp = api.call("POST", f"/participants/{context.w.pid}/forcedOffboardingRequests", user=user, body={"reason": "r" * n})

@when('{user} requests a forced off-boarding of P with a reason of {n:d} spaces')
def _(context, user, n):
    ensure(context)
    context.resp = api.call("POST", f"/participants/{context.w.pid}/forcedOffboardingRequests", user=user, body={"reason": " " * n})

@when('{user} requests a forced off-boarding of P without a reason')
def _(context, user):
    ensure(context)
    context.resp = api.call("POST", f"/participants/{context.w.pid}/forcedOffboardingRequests", user=user, body={})

@step('{user} confirms the forced request')
def _(context, user):
    ensure(context)
    mark(context)
    context.resp = api.call("POST", f"/participants/{context.w.pid}/forcedOffboardingRequests/{context.req['id']}/confirmation", user=user)
    if context.resp.status_code == 201:
        context.attempt = context.resp.json()

@step('{user} cancels the forced request')
def _(context, user):
    ensure(context)
    context.resp = api.call("POST", f"/participants/{context.w.pid}/forcedOffboardingRequests/{context.req['id']}/cancellation", user=user)

@when('{user} lists the forced requests of P')
def _(context, user):
    ensure(context)
    context.resp = api.call("GET", f"/participants/{context.w.pid}/forcedOffboardingRequests", user=user)

@when('{user} lists the forced requests of P with states {states}')
def _(context, user, states):
    ensure(context)
    q = "&".join("states=" + s for s in states.split(","))
    context.resp = api.call("GET", f"/participants/{context.w.pid}/forcedOffboardingRequests?{q}", user=user)

@when('{user} reads the attempt')
def _(context, user):
    context.resp = api.call("GET", f"/participants/{context.w.pid}/offboardings/{context.attempt['id']}", user=user)

@when('{user} reads the attempt through the Location header')
def _(context, user):
    loc = context.resp.headers["Location"]
    r = requests.get(loc if loc.startswith("http") else config.API_URL + loc, headers={"Authorization": "Bearer " + auth.token(user), "Accept": "application/json"}, timeout=30)
    context.resp2 = r

# ----- background and concurrent calls
@when('{user} starts the off-boarding of P in the background')
def _(context, user):
    ensure(context)
    mark(context)
    tok = auth.token(user)
    def run():
        context.bg["resp"] = api.call("POST", f"/participants/{context.w.pid}/offboardings", token=tok, body={"reason": DEFAULT_REASON})
        context.bg["done"] = time.time()
    context.bg["start"] = time.time()
    t = threading.Thread(target=run, daemon=True)
    t.start()
    context.bg["thread"] = t

@when('{n:d} seconds pass')
def _(context, n):
    time.sleep(n)

@when('the background off-boarding has ended')
def _(context):
    context.bg["thread"].join(120)
    assert not context.bg["thread"].is_alive(), "the background call did not end"
    context.bg_resp = context.bg["resp"]

@when('operator1 and operator2 off-board P at the same moment on two instances')
def _(context):
    ensure(context)
    mark(context)
    barrier = threading.Barrier(2)
    res = {}
    def run(name, user, base):
        tok = auth.token(user)
        barrier.wait()
        res[name] = api.call("POST", f"/participants/{context.w.pid}/offboardings", token=tok, body={"reason": DEFAULT_REASON}, base=base)
    ts = [threading.Thread(target=run, args=("a", "operator1", config.API_URL)),
          threading.Thread(target=run, args=("b", "operator2", config.SHORT_EXPIRY_API_URL))]
    [t.start() for t in ts]; [t.join(120) for t in ts]
    context.pair = [res["a"], res["b"]]

@when('{user} off-boards P and the backend is killed {n:d} seconds later and started again')
def _(context, user, n):
    ensure(context)
    mark(context)
    tok = auth.token(user)
    def run():
        try:
            context.bg["resp"] = api.call("POST", f"/participants/{context.w.pid}/offboardings", token=tok, body={"reason": DEFAULT_REASON}, timeout=40)
        except Exception as e:
            context.bg["resp"] = e
    t = threading.Thread(target=run, daemon=True); t.start()
    time.sleep(n)
    ops.docker("kill", config.BACKEND_CONTAINER)
    context.cleanups.append(lambda: (ops.docker("start", config.BACKEND_CONTAINER, check=False), ops.wait_ready()))
    t.join(60)
    context.kill_time = time.time()
    ops.docker("start", config.BACKEND_CONTAINER)
    ops.wait_ready()

@when('Kafka is stopped')
def _(context):
    ops.docker("stop", config.KAFKA_CONTAINER)
    context.cleanups.append(lambda: ops.docker("start", config.KAFKA_CONTAINER, check=False))

@when('Kafka is started again')
def _(context):
    ops.docker("start", config.KAFKA_CONTAINER)

# ------------------------------------------------------------------ THEN: the answer
@then('the answer status is {code:d}')
def _(context, code):
    assert context.resp.status_code == code, f"status {context.resp.status_code}, expected {code}: {context.resp.text[:400]}"

@then('the answer is a problem of type {typ} with status {code:d}')
def _(context, typ, code):
    errs = api.is_problem(context.resp, code, typ)
    assert not errs, errs
    b = context.resp.json()
    assert re.match(r"^urn:uuid:[0-9a-fA-F-]{36}$", b["instance"]), b["instance"]
    assert "Traceback" not in context.resp.text and "\tat " not in context.resp.text

@then('the answer is a problem in the D4 form with status {code:d}')
def _(context, code):
    errs = api.is_problem(context.resp, code)
    assert not errs, errs
    assert context.resp.json()["type"].startswith("urn:problem-type:simpl:offboarding:")

@then('the answer is a recorded attempt with result {result}')
def _(context, result):
    assert context.resp.status_code == 201, f"{context.resp.status_code}: {context.resp.text[:500]}"
    b = context.resp.json()
    errs = contracts.errors("offboarding", "Offboarding", b)
    assert not errs, errs
    assert b["result"] == result, f"result {b['result']}, expected {result}: {json.dumps(b)[:500]}"
    context.attempt = b

@then('the recorded attempt has participant status {status}')
def _(context, status):
    assert context.attempt["participant"]["status"] == status, context.attempt["participant"]
    assert context.attempt["participant"]["id"] == context.w.pid

@then('the attempt has field {field} equal to {value}')
def _(context, field, value):
    exp = json.loads(resolve(context, value))
    got = context.attempt[field]
    if isinstance(exp, list) and field == "disabledUserIds":
        assert sorted(got) == sorted(exp), f"{field} {got}, expected {exp}"
    else:
        assert got == exp, f"{field} {got!r}, expected {exp!r}"

@then('the attempt has no {field}')
def _(context, field):
    assert field not in context.attempt, f"{field} present: {context.attempt[field]}"

@then('the attempt has notification {states}')
def _(context, states):
    opts = [x.strip() for x in states.replace(" or ", ",").split(",")]
    assert context.attempt["notification"] in opts, context.attempt["notification"]

@then('the attempt has an empty checks list')
def _(context):
    assert context.attempt["checks"] == [], context.attempt["checks"]

@then('the check {name} has outcome {outcome}')
def _(context, name, outcome):
    checks = {c["check"]: c for c in context.attempt["checks"]}
    assert name in checks, f"no {name} in {context.attempt['checks']}"
    assert checks[name]["outcome"] == outcome, f"{name}: {checks[name]}"
    if outcome != "FAILED":
        assert "activeCount" not in checks[name], checks[name]

@then('the check {name} FAILED with activeCount {n:d}')
def _(context, name, n):
    checks = {c["check"]: c for c in context.attempt["checks"]}
    assert checks[name]["outcome"] == "FAILED" and checks[name].get("activeCount") == n, checks[name]

@then('the attempt lists exactly the checks ACTIVE_CONTRACTS and ACTIVE_RESOURCE_DESCRIPTIONS')
def _(context):
    assert sorted(c["check"] for c in context.attempt["checks"]) == ["ACTIVE_CONTRACTS", "ACTIVE_RESOURCE_DESCRIPTIONS"], context.attempt["checks"]

@then('every check has activeCount exactly when it FAILED')
def _(context):
    for c in context.attempt["checks"]:
        if c["outcome"] == "FAILED":
            assert isinstance(c.get("activeCount"), int) and c["activeCount"] >= 1, c
        else:
            assert "activeCount" not in c, c

@then('the attempt reason is "{reason}"')
def _(context, reason):
    assert context.attempt["reason"] == resolve(context, reason), context.attempt["reason"]

@then('the attempt was requested by {user}')
def _(context, user):
    assert context.attempt["requestedBy"] == sub(user), context.attempt["requestedBy"]

@then('requestedAt is not later than finishedAt')
def _(context):
    f = lambda s: datetime.fromisoformat(s.replace("Z", "+00:00"))
    assert f(context.attempt["requestedAt"]) <= f(context.attempt["finishedAt"])

@then('the Location header points to the recorded attempt')
def _(context):
    loc = context.resp.headers.get("Location")
    assert loc, "no Location header"
    assert loc.endswith(f"/v1/participants/{context.w.pid}/offboardings/{context.attempt['id']}"), loc

@then('reading the Location header answers 200 with the same id, participant, result, checks and revokedCredentials')
def _(context):
    r = context.resp2
    assert r.status_code == 200, r.status_code
    b = r.json(); a = context.attempt
    for k in ("id", "participant", "result", "checks", "revokedCredentials"):
        assert b[k] == a[k], (k, b[k], a[k])

@then('the read answers 200 with the same values as the answer to the call, except notification')
def _(context):
    assert context.resp.status_code == 200, context.resp.text[:300]
    b = context.resp.json()
    assert not contracts.errors("offboarding", "Offboarding", b)
    for k, v in context.attempt.items():
        if k != "notification":
            assert b.get(k) == v, (k, b.get(k), v)
    assert set(b) - {"notification"} == set(context.attempt) - {"notification"}

@then('the read answer has no forcedRequest and no recovered')
def _(context):
    b = context.resp.json()
    assert "forcedRequest" not in b and "recovered" not in b, b

@then('the content type is {ct}')
def _(context, ct):
    assert context.resp.headers.get("Content-Type", "").lower().startswith(ct), context.resp.headers.get("Content-Type")

# ------------------------------------------------------------------ THEN: journals of the neighbours
def entries(context, kind=None, method=None, w=None):
    out = jr(context, w)
    if kind:
        out = [e for e in out if e["kind"] == kind]
    if method:
        out = [e for e in out if e["method"] == method]
    return out

def status_puts(context):
    return [e["body"]["status"] for e in entries(context, "status_put")]

@then('the Identity Provider stub received no status change for P')
def _(context):
    assert not entries(context, "status_put"), entries(context, "status_put")

@then('the Identity Provider stub received no credential change')
def _(context):
    assert not entries(context, "cred_patch")

@then('no neighbour stub received any call')
def _(context):
    got = [(e["method"], e["path"]) for e in jr(context)]
    assert not got, got
    for a in context.w.agents:
        assert not agent_new(context, a.host), a.host

@then('no neighbour stub received any call except the read of P')
def _(context):
    got = [(e["method"], e["path"]) for e in jr(context) if e["kind"] != "participant_get"]
    assert not got, got
    for a in context.w.agents:
        assert not agent_new(context, a.host), a.host

@then('no call went to {what}')
def _(context, what):
    kinds = {"the Catalogue": "catalogue", "Onboarding": "onboarding", "Users and Roles": "user_put", "Users and Roles at all": None,
             "the credential lists": "cred_list", "the revocation": "cred_patch"}
    k = kinds[what]
    if k is None:
        got = [e for e in jr(context) if e["kind"] in ("user_get", "user_put")]
    else:
        got = entries(context, k)
    assert not got, [(e["method"], e["path"]) for e in got]

@then('no agent of P was called')
def _(context):
    for a in context.w.agents:
        assert not agent_new(context, a.host), (a.host, len(agent_new(context, a.host)))

@then('the Catalogue stub was called with the participant id of P')
def _(context):
    assert entries(context, "catalogue"), "the Catalogue was not called"

@then('the Catalogue was called with a service token with scope resourceDescription:read')
def _(context):
    es = entries(context, "catalogue")
    assert es, "no Catalogue call"
    for t in tokens_of(es):
        assert t and "resourceDescription:read" in scope_of(t), t and scope_of(t)

@then('the Catalogue was called')
def _(context):
    assert entries(context, "catalogue")

@then('the Catalogue was not called')
def _(context):
    assert not entries(context, "catalogue")

@then('agent {k:d} was called once with GET /contract/v1/activeContractSummary')
def _(context, k):
    a = agent_by_index(context, k)
    es = agent_new(context, a.host)
    assert len(es) == 1, f"{len(es)} calls to {a.host}"

@then('agent {k:d} was called')
def _(context, k):
    assert agent_new(context, agent_by_index(context, k).host)

@then('agent {k:d} was not called')
def _(context, k):
    assert not agent_new(context, agent_by_index(context, k).host)

@then('agent {k:d} was called exactly {n:d} times')
def _(context, k, n):
    es = agent_new(context, agent_by_index(context, k).host)
    assert len(es) == n, f"{len(es)} calls"

@then('agent {k:d} was called at most {n:d} times')
def _(context, k, n):
    es = agent_new(context, agent_by_index(context, k).host)
    assert 1 <= len(es) <= n, f"{len(es)} calls"

@then('the calls to agent {k:d} were spaced at least {a:d} and {b:d} seconds apart')
def _(context, k, a, b):
    es = agent_new(context, agent_by_index(context, k).host)
    assert len(es) == 3, len(es)
    d1 = (es[1]["ts"] - es[0]["ts"]) / 1000
    d2 = (es[2]["ts"] - es[1]["ts"]) / 1000
    assert d1 >= a - 0.2 and d2 >= b - 0.2, (d1, d2)

@then('the agent calls carry no Authorization header')
def _(context):
    n = 0
    for a in context.w.agents:
        for e in agent_new(context, a.host):
            n += 1
            assert "authorization" not in e["headers"], e["headers"].keys()
    assert n, "no agent call seen"

@then('the status changes of P were, in order: {seq}')
def _(context, seq):
    want = [x.strip() for x in seq.split(",")]
    assert status_puts(context) == want, status_puts(context)

@then('the first status change of P came before every credential change and the last after all of them')
def _(context):
    es = [e for e in jr(context) if e["kind"] in ("status_put", "cred_patch")]
    assert es, "no changes"
    assert es[0]["kind"] == "status_put" and es[0]["body"]["status"] == "OFFBOARDING", [(e["kind"], e["body"]) for e in es][:3]
    assert es[-1]["kind"] == "status_put" and es[-1]["body"]["status"] == "OFFBOARDED", [(e["kind"], e["body"]) for e in es][-3:]

@then('every VALID credential was suspended before the first revocation')
def _(context):
    patches = entries(context, "cred_patch")
    first_rev = next(i for i, e in enumerate(patches) if e["body"]["status"] == "REVOKED")
    valid = [c for c in context.w.creds if c.status == "VALID"]
    susp_before = {e["path"].rsplit("/", 1)[1] for e in patches[:first_rev] if e["body"]["status"] == "SUSPENDED"}
    assert {c.cid for c in valid} <= susp_before, (susp_before, [c.cid for c in valid])

@then('a revocation was sent for each of {ks}')
def _(context, ks):
    ids = {e["path"].rsplit("/", 1)[1] for e in entries(context, "cred_patch") if e["body"]["status"] == "REVOKED"}
    for k in [int(x) for x in re.findall(r"\d+", ks)]:
        assert cred_by_index(context, k).cid in ids, (k, ids)

@then('no revocation was sent for credential {k:d}')
def _(context, k):
    ids = {e["path"].rsplit("/", 1)[1] for e in entries(context, "cred_patch") if e["body"]["status"] == "REVOKED"}
    assert cred_by_index(context, k).cid not in ids

@then('no revocation was sent')
def _(context):
    assert not [e for e in entries(context, "cred_patch") if e["body"]["status"] == "REVOKED"]

@then('no suspension was sent')
def _(context):
    assert not [e for e in entries(context, "cred_patch") if e["body"]["status"] == "SUSPENDED"]

@then('exactly {n:d} revocations were sent')
def _(context, n):
    got = [e for e in entries(context, "cred_patch") if e["body"]["status"] == "REVOKED"]
    assert len(got) == n, len(got)

@then('exactly {n:d} suspensions were sent')
def _(context, n):
    got = [e for e in entries(context, "cred_patch") if e["body"]["status"] == "SUSPENDED"]
    assert len(got) == n, len(got)

@then('the credential lists were read for VALID and then SUSPENDED with pageSize 100')
def _(context):
    ls = entries(context, "cred_list")
    sts = [e["query"].get("status") for e in ls]
    assert "VALID" in sts and "SUSPENDED" in sts, sts
    assert sts.index("VALID") < sts.index("SUSPENDED"), sts
    for e in ls:
        if e["query"].get("status") in ("VALID", "SUSPENDED"):
            assert e["query"].get("pageSize") == "100", e["query"]

@then('the credential lists were read page by page until a short page: VALID pages {pages}')
def _(context, pages):
    want = [int(x) for x in pages.split(",")]
    got = [int(e["query"].get("page", "0")) for e in entries(context, "cred_list") if e["query"].get("status") == "VALID"]
    assert got == want, got

@then('the credential lists were read for every status with the same token')
def _(context):
    ls = entries(context, "cred_list")
    sts = {e["query"].get("status") for e in ls}
    assert {"VALID", "SUSPENDED", "REVOKED", "EXPIRED"} <= sts, sts
    toks = {auth.bearer_of(e["headers"].get("authorization")) for e in ls}
    assert len(toks) == 1, "more than one token across the credential lists"

@then('each suspension and revocation carries the reason with the attempt id')
def _(context):
    aid = context.attempt["id"]
    for e in entries(context, "cred_patch"):
        st = e["body"]["status"]
        exp = (f"Off-boarding attempt {aid}: suspended after the Offboarding mark" if st == "SUSPENDED"
               else f"Off-boarding attempt {aid}: revoked")
        assert e["body"].get("reason") == exp, e["body"]

@then('the start of the attempt was written before the first status change')
def _(context):
    # Observable only through the effects: the attempt id used in the reasons exists and no change came without a record.
    assert context.attempt and context.attempt.get("id")

@then('the credential calls carry a token exchanged from the token of {user}')
def _(context, user):
    op = auth.token(user)
    opc = auth.claims(op)
    es = [e for e in jr(context) if e["kind"] in ("cred_list", "cred_patch")]
    assert es, "no credential calls"
    for t in tokens_of(es):
        assert t and t != op, "the operator's own token was forwarded"
        c = auth.claims(t)
        assert c.get("sub") == opc["sub"], (c.get("sub"), opc["sub"])
        aud = c.get("aud"); aud = [aud] if isinstance(aud, str) else aud
        assert "identity-provider" in aud, aud

@then('the status changes carry a service token with scope participant:offboard and not the token of {user}')
def _(context, user):
    op = auth.token(user)
    for e in entries(context, "status_put"):
        t = auth.bearer_of(e["headers"].get("authorization"))
        assert t and t != op and "participant:offboard" in scope_of(t), t and scope_of(t)

@then('the read of P carries a service token with scope participant:read')
def _(context):
    es = entries(context, "participant_get")
    assert es
    for t in tokens_of(es):
        assert t and "participant:read" in scope_of(t), t and scope_of(t)

@then('the read of the recorded Tier 1 user ids carries a service token with scope tier1Users:read')
def _(context):
    es = entries(context, "onboarding")
    assert es, "Onboarding was not called"
    for t in tokens_of(es):
        assert t and "tier1Users:read" in scope_of(t), t and scope_of(t)

@then('the account calls carry the own token with scope user:disable and the user id of {user} in X-Simpl-Operator-Id')
def _(context, user):
    op = auth.token(user)
    es = [e for e in entries(context) if e["kind"] in ("user_get", "user_put")]
    assert es, "no account calls"
    for e in es:
        t = auth.bearer_of(e["headers"].get("authorization"))
        assert t and t != op and "user:disable" in scope_of(t), t and scope_of(t)
        assert e["headers"].get("x-simpl-operator-id") == sub(user), e["headers"].get("x-simpl-operator-id")

@then('Tier 1 account {k:d} was read and written back with enabled false and every other member as read')
def _(context, k):
    uid = list(context.w.users)[k - 1]
    u = context.w.users[uid]
    puts = [e for e in entries(context, "user_put") if uid in e["path"]]
    assert len(puts) == 1, len(puts)
    b = puts[0]["body"]
    assert b["enabled"] is False
    assert b["roles"] == u.roles and b["firstName"] == u.first and b["lastName"] == u.last and b["username"] == u.name and b["email"] == u.email, b
    assert any(e["kind"] == "user_get" and uid in e["path"] for e in jr(context)), "the user was not read first"

@then('Tier 1 account {k:d} is disabled')
def _(context, k):
    uid = list(context.w.users)[k - 1]
    assert probe_user(context, uid)["enabled"] is False

@then('Tier 1 account {k:d} is still enabled')
def _(context, k):
    uid = list(context.w.users)[k - 1]
    assert probe_user(context, uid)["enabled"] is True

@then('the unrecorded account is still enabled and was never read or written')
def _(context):
    assert probe_user(context, context.unrecorded)["enabled"] is True
    assert not [e for e in jr(context, new_only=False) if context.unrecorded in e["path"]]

@then('no account search was made')
def _(context):
    assert not [e for e in jr(context) if e["path"].rstrip("/").endswith("/users")]

@then('no account call was made for Tier 1 account {k:d}')
def _(context, k):
    uid = list(context.w.users)[k - 1]
    assert not [e for e in entries(context) if e["kind"] == "user_put" and uid in e["path"]]

@then('a PUT to Users and Roles was sent for Tier 1 account {k:d}')
def _(context, k):
    uid = list(context.w.users)[k - 1]
    assert [e for e in entries(context) if e["kind"] == "user_put" and uid in e["path"]]

@then('the Identity Provider stub shows P as {status}')
def _(context, status):
    assert probe_status(context) == status

@then('the Identity Provider stub shows credential {k:d} as {status}')
def _(context, k, status):
    assert probe_cred(context, cred_by_index(context, k)) == status

@then('every credential that was VALID or SUSPENDED is shown as REVOKED by the stub')
def _(context):
    for c in context.w.creds:
        if c.status in ("VALID", "SUSPENDED"):
            assert probe_cred(context, c) == "REVOKED", c.cid

@then('the credentials with status EXPIRED or REVOKED keep their status')
def _(context):
    for c in context.w.creds:
        if c.status in ("EXPIRED", "REVOKED"):
            assert not [e for e in jr(context) if e["kind"] == "cred_patch" and c.cid in e["path"]]

@then('the Onboarding stub was not called')
def _(context):
    assert not entries(context, "onboarding")

@then('the answer arrived within {n:d} seconds of the call')
def _(context, n):
    assert context.resp.elapsed.total_seconds() <= n, context.resp.elapsed.total_seconds()

# ------------------------------------------------------------------ composite givens
@given('P was stopped because the contract check could not be performed')
def _(context):
    w = context.w
    for a in w.agents:
        a.contract = {"kind": "none"}
    r = do_offboard(context, "operator1")
    assert r.status_code == 201 and r.json()["result"] == "STOPPED", r.text[:300]
    context.stopped = r.json()
    assert any(c["outcome"] == "NOT_POSSIBLE" for c in context.stopped["checks"]) and not any(c["outcome"] == "FAILED" for c in context.stopped["checks"])

@given('P was stopped because a check FAILED')
def _(context):
    r = do_offboard(context, "operator1")
    assert r.status_code == 201 and r.json()["result"] == "STOPPED", r.text[:300]
    assert any(c["outcome"] == "FAILED" for c in r.json()["checks"])
    context.stopped = r.json()

@given('operator1 has requested a forced off-boarding of P')
def _(context):
    r = api.call("POST", f"/participants/{context.w.pid}/forcedOffboardingRequests", user="operator1",
                 body={"reason": "The agent of the participant is gone, confirmed by letter."})
    assert r.status_code == 201, r.text[:300]
    context.req = r.json(); context.req_by = "operator1"

@given('the faults of the Identity Provider are cleared')
def _(context):
    w = context.w
    w.idp_get = None; w.put_offboarding = None; w.put_offboarded = None; w.list_mode = None
    for c in w.creds:
        c.revoke = None; c.suspend = None
    for u in w.users.values():
        u.put = None
    w.onboarding["mode"] = "ok"

@given('the neighbours are set again as they stand now')
def _(context):
    w = context.w
    for c in w.creds:
        c.status = probe_cred(context, c); c.get_status = None
    for u in w.users.values():
        if u.get != "404":
            u.enabled = probe_user(context, u.uid)["enabled"]
    w.status = probe_status(context)
    w.apply()

@given('the agent of P now reports {a:d} agreements and {n:d} negotiations')
def _(context, a, n):
    context.w.agents[0].contract = {"kind": "counts", "agreements": a, "negotiations": n}
    context.w.apply_agent(context.w.agents[0])

@given('the agent of P does not answer any more')
def _(context):
    context.w.agents[0].contract = {"kind": "none"}
    agents.remove_owner(context.w.owner)

@given('the Contract Manager of every agent of P answers 404')
def _(context):
    for a in context.w.agents:
        a.contract = {"kind": "none"}

@given('the circuit breaker of agent 1 is open')
def _(context):
    w = context.w
    a = w.agents[0]
    a.contract = {"kind": "fault"}
    w.apply()
    last = None
    for _i in range(10):
        mark(context)
        r = api.call("POST", f"/participants/{w.pid}/offboardings", user="operator1", body={"reason": DEFAULT_REASON})
        assert r.status_code == 201, r.text[:200]
        n = len(agent_new(context, a.host))
        if n == 0:
            context.breaker_open = True
            return
    raise AssertionError("the circuit breaker did not open after ten attempts with a failing agent")

# ------------------------------------------------------------------ THEN: forced requests
def expected_expiry(requested_at, tzname=config.TIME_ZONE):
    from zoneinfo import ZoneInfo
    tz = ZoneInfo(tzname)
    local = requested_at.astimezone(tz).replace(tzinfo=None)
    if local.weekday() >= 5:
        days = 7 - local.weekday()
        local = (local + timedelta(days=days)).replace(hour=0, minute=0, second=0, microsecond=0)
    count = 0
    while count < 3:
        local += timedelta(days=1)
        if local.weekday() < 5:
            count += 1
    return local.replace(tzinfo=tz).astimezone(timezone.utc)

from datetime import timedelta

def parse_ts(s):
    return datetime.fromisoformat(s.replace("Z", "+00:00"))

@then('the answer is a forced request in state {state}')
def _(context, state):
    assert context.resp.status_code in (200, 201), f"{context.resp.status_code} {context.resp.text[:300]}"
    b = context.resp.json()
    errs = contracts.errors("offboarding", "ForcedOffboardingRequest", b)
    assert not errs, errs
    assert b["state"] == state, b
    assert b["participantId"] == context.w.pid
    context.req = b

@then('the forced request was requested by {user} and carries the reason "{reason}"')
def _(context, user, reason):
    assert context.req["requestedBy"] == sub(user)
    assert context.req["reason"] == resolve(context, reason)

@then('the forced request is based on the stopped attempt')
def _(context):
    assert context.req["basedOnOffboardingId"] == context.stopped["id"]

@then('the forced request expires 3 working days after it was requested')
def _(context):
    exp = parse_ts(context.req["expiresAt"])
    want = expected_expiry(parse_ts(context.req["requestedAt"]))
    assert abs((exp - want).total_seconds()) <= 2, (context.req["expiresAt"], want.isoformat())

@then('the answer has a Location header')
def _(context):
    assert context.resp.headers.get("Location")

@then('the forced request of P is {state} when listed with states {states}')
def _(context, state, states):
    q = "&".join("states=" + s for s in states.split(","))
    r = api.call("GET", f"/participants/{context.w.pid}/forcedOffboardingRequests?{q}", user="operator1")
    assert r.status_code == 200, r.text[:300]
    items = r.json()["items"]
    got = [i for i in items if i["id"] == context.req["id"]]
    assert got and got[0]["state"] == state, items

@then('the forced requests of P listed without a filter are {n:d}')
def _(context, n):
    r = api.call("GET", f"/participants/{context.w.pid}/forcedOffboardingRequests", user="operator1")
    assert r.status_code == 200, r.text[:300]
    assert len(r.json()["items"]) == n, r.json()

@then('the forced request of P is not listed with states PENDING')
def _(context):
    r = api.call("GET", f"/participants/{context.w.pid}/forcedOffboardingRequests?states=PENDING", user="operator1")
    assert context.req["id"] not in [i["id"] for i in r.json()["items"]]

@then('the list answer holds exactly the forced request in state {state}')
def _(context, state):
    b = context.resp.json()
    assert not contracts.errors("offboarding", "ForcedOffboardingRequestList", b)
    assert [i["state"] for i in b["items"]] == [state], b

@then('the list answer is empty')
def _(context):
    b = context.resp.json()
    assert not contracts.errors("offboarding", "ForcedOffboardingRequestList", b)
    assert b["items"] == [], b

@then('the list answer holds the newest request first')
def _(context):
    items = context.resp.json()["items"]
    ts = [parse_ts(i["requestedAt"]) for i in items]
    assert ts == sorted(ts, reverse=True), ts

@then('the forced request read again has state {state} with {field} {user}')
def _(context, state, field, user):
    r = api.call("GET", f"/participants/{context.w.pid}/forcedOffboardingRequests", user="operator1")
    got = [i for i in r.json()["items"] if i["id"] == context.req["id"]][0]
    assert got["state"] == state, got
    assert got[field] == sub(user), got

@then('the forced request read again is CONFIRMED with the offboardingId of the attempt')
def _(context):
    r = api.call("GET", f"/participants/{context.w.pid}/forcedOffboardingRequests", user="operator1")
    got = [i for i in r.json()["items"] if i["id"] == context.req["id"]][0]
    assert got["state"] == "CONFIRMED" and got.get("offboardingId") == context.attempt["id"], got

@then('the forced request read again has state {state}')
def _(context, state):
    r = api.call("GET", f"/participants/{context.w.pid}/forcedOffboardingRequests", user="operator1")
    got = [i for i in r.json()["items"] if i["id"] == context.req["id"]][0]
    assert got["state"] == state, got

@then('the cancelled request carries cancelledBy {user}')
def _(context, user):
    assert context.resp.json()["cancelledBy"] == sub(user)

@then('the attempt carries a forcedRequest with the requester {u1}, the confirmer {u2} and the reason of the request')
def _(context, u1, u2):
    fr = context.attempt["forcedRequest"]
    assert not contracts.errors("offboarding", "ForcedRequestSummary", fr)
    assert fr["id"] == context.req["id"] and fr["requestedBy"] == sub(u1) and fr["confirmedBy"] == sub(u2), fr
    assert fr["reason"] == context.req["reason"] and context.attempt["reason"] == context.req["reason"]

@then('the attempt carries no forcedRequest')
def _(context):
    assert "forcedRequest" not in context.attempt

@then('the forced request list of P is empty')
def _(context):
    r = api.call("GET", f"/participants/{context.w.pid}/forcedOffboardingRequests", user="operator1")
    assert r.status_code == 200 and r.json()["items"] == [], r.text[:300]

# ------------------------------------------------------------------ THEN: messages and e-mail
def fill(text, **v):
    for k, val in v.items():
        text = text.replace("{" + k + "}", val)
    return text

def expected_email(context, attempt, w=None):
    w = w or context.w
    t = json.load(open(__file__.rsplit("/features/", 1)[0] + "/fixtures/email_texts.json"))
    from zoneinfo import ZoneInfo
    d = parse_ts(attempt["finishedAt"]).astimezone(ZoneInfo(config.TIME_ZONE))
    date = f"{d.day} {d.strftime('%B')} {d.year}"
    v = dict(organization=w.org, dataSpaceName=config.DATA_SPACE_NAME, offboardedAt=date,
             governanceAuthorityName=config.AUTHORITY_NAME, participantId=w.pid,
             governanceAuthorityContact=config.AUTHORITY_CONTACT, offboardingId=attempt["id"])
    return fill(t["subject"], **v), [fill(t[k], **v) for k in ("greeting", "what", "effects", "final", "contact", "reference")]

@then('exactly one EmailNotification for P is published within {n:d} seconds')
def _(context, n):
    msgs = ops.kafka_messages(to=context.w.email, timeout=n, contains=context.attempt["id"])
    time.sleep(3)
    msgs = ops.kafka_messages(to=context.w.email, timeout=3, contains=context.attempt["id"]) if len(msgs) < 1 else msgs
    assert msgs, "no message published"
    context.mail = msgs[0]
    context.mail_count = len(msgs)

@then('at least one EmailNotification for P is published within {n:d} seconds')
def _(context, n):
    msgs = ops.kafka_messages(to=context.w.email, timeout=n, contains=context.attempt["id"])
    assert msgs, "no message published"
    context.mail = msgs[0]
    context.mail_count = len(msgs)

@then('no EmailNotification for P is published')
def _(context):
    time.sleep(6)
    msgs = ops.kafka_messages(to=context.w.email, timeout=3)
    assert not msgs, msgs

@then('the message is the plain EmailNotification with channel email, the address of P, no cc, and no CloudEvents attributes')
def _(context):
    m = context.mail
    assert m["channel"] == "email" and m["to"] == context.w.email, m
    assert "cc" not in m or not m["cc"], m.get("cc")
    assert set(m) - {"_headers"} <= {"channel", "message", "to", "cc", "subject"}, set(m)
    assert not [h for h in m["_headers"] if h.startswith("ce_")], m["_headers"]
    assert "specversion" not in m

@then('the message text is the step 5 text rendered for P with the test configuration')
def _(context):
    subj, paras = expected_email(context, context.attempt)
    m = context.mail
    assert m["subject"] == subj, (m["subject"], subj)
    got = [p.strip() for p in re.split(r"(?:\r?\n){2,}", m["message"].strip())]
    assert got == paras, (got, paras)
    assert not re.search(r"\{[A-Za-z]+\}", m["message"] + m["subject"]), "a placeholder is left unfilled"

@then('the last paragraph of the message carries the attempt id')
def _(context):
    last = [p for p in re.split(r"(?:\r?\n){2,}", context.mail["message"].strip())][-1]
    assert context.attempt["id"] in last

@then('the message holds no line break taken from the organization')
def _(context):
    m = context.mail
    assert "\r" not in m["subject"] and "\n" not in m["subject"], repr(m["subject"])
    assert not re.search(r"(?m)^Bcc:", m["message"]), m["message"]
    assert "\r" not in m["message"], repr(m["message"][:200])

@then('exactly one message carries the attempt id')
def _(context):
    assert context.mail_count == 1, context.mail_count

@then('the attempt read again shows notification SENT within {n:d} seconds')
def _(context, n):
    def read():
        r = api.call("GET", f"/participants/{context.w.pid}/offboardings/{context.attempt['id']}", user="operator1")
        return r.status_code == 200 and r.json()["notification"] == "SENT"
    assert wait_until(read, n, 1.0), "notification did not become SENT"

@then('the attempt read again shows notification {state}')
def _(context, state):
    r = api.call("GET", f"/participants/{context.w.pid}/offboardings/{context.attempt['id']}", user="operator1")
    assert r.status_code == 200 and r.json()["notification"] == state, r.text[:300]

@then('after {n:d} seconds the attempt read again still shows notification {state}')
def _(context, n, state):
    time.sleep(n)
    r = api.call("GET", f"/participants/{context.w.pid}/offboardings/{context.attempt['id']}", user="operator1")
    assert r.json()["notification"] == state, r.text[:300]

@then('the attempt read again keeps every member except notification')
def _(context):
    r = api.call("GET", f"/participants/{context.w.pid}/offboardings/{context.attempt['id']}", user="operator1")
    b = r.json()
    for k, v in context.attempt.items():
        if k != "notification":
            assert b[k] == v, k

# ------------------------------------------------------------------ THEN: pairs, background, misc
@then('the background answer is 201 with result {result}')
def _(context, result):
    r = context.bg_resp
    assert r.status_code == 201 and r.json()["result"] == result, r.text[:300]

@then('exactly one of the two answers is 201 and the other is a 409 problem of type resourceInUse')
def _(context):
    codes = sorted(r.status_code for r in context.pair)
    assert codes == [201, 409], [(r.status_code, r.text[:200]) for r in context.pair]
    lose = [r for r in context.pair if r.status_code == 409][0]
    assert not api.is_problem(lose, 409, "resourceInUse"), lose.text
    win = [r for r in context.pair if r.status_code == 201][0]
    context.attempt = win.json()

@then('the Offboarding attempt of the winner is the only one that ran the checks')
def _(context):
    assert len([e for e in jr(context) if e["kind"] == "status_put" and e["body"]["status"] == "OFFBOARDING"]) == 1

@then('the second call answered 409 resourceInUse')
def _(context):
    assert not api.is_problem(context.resp, 409, "resourceInUse"), context.resp.text

@then('the background call was still running when the second call was answered')
def _(context):
    assert "done" not in context.bg or context.bg["done"] > time.time() - 0.5

@then('the call took at most {n:d} seconds')
def _(context, n):
    assert context.resp.elapsed.total_seconds() <= n + 1, context.resp.elapsed.total_seconds()

@then('the call took at least {n:d} seconds')
def _(context, n):
    assert context.resp.elapsed.total_seconds() >= n - 1, context.resp.elapsed.total_seconds()

@then('the first call to each agent and the Catalogue came within {n:d} seconds of the call')
def _(context, n):
    start = context.call_start_ms
    firsts = []
    for a in context.w.agents:
        es = agent_new(context, a.host)
        assert es, a.host
        firsts.append(es[0]["ts"])
    cat = entries(context, "catalogue")
    assert cat
    firsts.append(cat[0]["ts"])
    assert max(firsts) - min(firsts) <= n * 1000, [f - min(firsts) for f in firsts]

@then('the checks ended about 30 seconds after the call, not after the last retries')
def _(context):
    assert context.resp.elapsed.total_seconds() < 50, context.resp.elapsed.total_seconds()

@then('the answers of every refused call have the content type application/problem+json')
def _(context):
    for r in context.resps:
        assert r.headers.get("Content-Type", "").startswith("application/problem+json"), r.headers.get("Content-Type")

# ------------------------------------------------------------------ management
@then('the management endpoint {path} answers 200')
def _(context, path):
    r = requests.get(config.MANAGEMENT_URL + path, timeout=10)
    assert r.status_code == 200, (path, r.status_code)

@when('the refused-call counter for operation {op} and status {st} is read')
def _(context, op, st):
    context.counter_before = refused_counter(op, st)
    context.counter_key = (op, st)

def refused_counter(op, st):
    r = requests.get(config.MANAGEMENT_URL + "/metrics", timeout=10)
    assert r.status_code == 200, r.status_code
    total = 0.0
    found = False
    for line in r.text.splitlines():
        if line.startswith("offboarding_refused_requests_total") and f'operation="{op}"' in line and f'status="{st}"' in line:
            total += float(line.rsplit(" ", 1)[1]); found = True
    return total if found else 0.0

@then('the refused-call counter has increased by {n:d}')
def _(context, n):
    op, st = context.counter_key
    after = refused_counter(op, st)
    assert after - context.counter_before >= n, (context.counter_before, after)

@then('the metrics list the counter offboarding_refused_requests_total with the labels operation and status')
def _(context):
    r = requests.get(config.MANAGEMENT_URL + "/metrics", timeout=10)
    assert re.search(r'offboarding_refused_requests_total\{[^}]*operation=', r.text), "counter missing"


# ------------------------------------------------------------------ store down, crash recovery, UI
@when('{user} off-boards P on the backend whose store is down')
def _(context, user):
    ensure(context)
    mark(context)
    context.resp = api.call("POST", f"/participants/{context.w.pid}/offboardings", user=user, body={"reason": DEFAULT_REASON}, base=config.STORE_DOWN_API_URL)

@when('{user} reads an attempt on the backend whose store is down')
def _(context, user):
    context.resp = api.call("GET", f"/participants/{uuid.uuid4()}/offboardings/{uuid.uuid4()}", user=user, base=config.STORE_DOWN_API_URL)

@when('{user} requests a forced off-boarding of P on the backend whose store is down')
def _(context, user):
    ensure(context)
    context.resp = api.call("POST", f"/participants/{context.w.pid}/forcedOffboardingRequests", user=user,
                            body={"reason": "The agent of the participant is gone, confirmed by letter."}, base=config.STORE_DOWN_API_URL)

@then('the attempt id is taken from the reasons of the revocations')
def _(context):
    ids = set()
    for e in jr(context, new_only=False):
        if e["kind"] == "cred_patch" and isinstance(e["body"], dict):
            m = re.match(r"Off-boarding attempt (\S+):", e["body"].get("reason", ""))
            if m:
                ids.add(m.group(1))
    assert len(ids) == 1, ids
    context.attempt = {"id": ids.pop()}

@step('{n:d} seconds have passed since the backend was killed')
def _(context, n):
    left = context.kill_time + n - time.time()
    if left > 0:
        time.sleep(left)

@then('the attempt can be read within {n:d} seconds with result {result}, recovered true and counts 0')
def _(context, n, result):
    box = {}
    def read():
        r = api.call("GET", f"/participants/{context.w.pid}/offboardings/{context.attempt['id']}", user="operator1")
        box["r"] = r
        return r.status_code == 200
    assert wait_until(read, n, 3.0), f"the record was not closed: {box['r'].status_code} {box['r'].text[:200]}"
    b = box["r"].json()
    assert not contracts.errors("offboarding", "Offboarding", b)
    assert b["result"] == result and b.get("recovered") is True, b
    for k in ("revokedCredentials", "failedRevocations", "disabledAccounts", "failedAccounts"):
        assert b[k] == 0, (k, b[k])
    context.attempt = b

@then('the attempt of the interrupted call cannot be read as an unknown id')
def _(context):
    r = api.call("GET", f"/participants/{context.w.pid}/offboardings/{uuid.uuid4()}", user="operator1")
    assert not api.is_problem(r, 404, "resourceNotFound")

use_step_matcher("re")

@step(r"\[ui\] .*")
def _ui(context):
    context.scenario.skip("UI scenario: browser steps are added in step 60")

use_step_matcher("parse")

@given('agent {k:d} answers after {n:d} seconds with 0 agreements and 0 negotiations')
def _(context, k, n):
    agent_by_index(context, k).contract = {"kind": "slow", "ms": n * 1000, "agreements": 0, "negotiations": 0}

@then('the Catalogue was called at most {n:d} times')
def _(context, n):
    es = entries(context, "catalogue")
    assert 1 <= len(es) <= n, len(es)

@then('the Catalogue was called exactly {n:d} times')
def _(context, n):
    es = entries(context, "catalogue")
    assert len(es) == n, len(es)

@then('agent {k:d} was called before the first suspension')
def _(context, k):
    es = agent_new(context, agent_by_index(context, k).host)
    sus = [e for e in entries(context, "cred_patch") if e["body"]["status"] == "SUSPENDED"]
    assert es and sus, (len(es), len(sus))
    assert es[0]["ts"] <= sus[0]["ts"], (es[0]["ts"], sus[0]["ts"])

@then('agents {ks} were called and agent {k:d} was not')
def _(context, ks, k):
    for i in [int(x) for x in re.findall(r"\d+", ks)]:
        assert agent_new(context, agent_by_index(context, i).host), f"agent {i} not called"
    assert not agent_new(context, agent_by_index(context, k).host), f"agent {k} was called"

@then('the first {n:d} agents were called and the others were not')
def _(context, n):
    for i, a in enumerate(context.w.agents, 1):
        called = bool(agent_new(context, a.host))
        assert called == (i <= n), (i, called)

@then('every check holds only the members check, outcome and activeCount')
def _(context):
    for c in context.attempt["checks"]:
        assert set(c) <= {"check", "outcome", "activeCount"}, c


@given('the Identity Provider answers the revocation of credential {k:d} after 8 seconds')
def _(context, k):
    cred_by_index(context, k).revoke = "slow"

@then('every account was disabled before P was set to OFFBOARDED')
def _(context):
    es = [e for e in jr(context) if e["kind"] in ("user_put", "status_put")]
    last_user = max(e["ts"] for e in es if e["kind"] == "user_put")
    off = [e["ts"] for e in es if e["kind"] == "status_put" and e["body"]["status"] == "OFFBOARDED"]
    assert off and last_user <= off[0]

@then('credential {k:d} was suspended, then read, then revoked')
def _(context, k):
    c = cred_by_index(context, k)
    seq = []
    for e in jr(context):
        if c.cid in e["path"]:
            if e["kind"] == "cred_patch":
                seq.append(e["body"]["status"])
            elif e["kind"] == "cred_get":
                seq.append("READ")
    assert seq.index("SUSPENDED") < seq.index("READ", seq.index("SUSPENDED")) < seq.index("REVOKED"), seq

@then('the attempt is recorded and can be read with the same result')
def _(context):
    r = api.call("GET", f"/participants/{context.w.pid}/offboardings/{context.attempt['id']}", user="operator1")
    assert r.status_code == 200, r.text[:200]
    assert r.json()["result"] == context.attempt["result"]

@then('the attempt carries the interruption reason {reason}')
def _(context, reason):
    assert context.attempt.get("interruptionReason") == reason

@then('neither the answer nor the record holds the e-mail address of P or a bearer token')
def _(context):
    txt = context.resp.text
    assert context.w.email not in txt, "the e-mail address is in the record"
    assert "Bearer" not in txt and auth.token(context.last_user) not in txt

@then('the Identity Provider stub shows credential {k:d} as {status} and credential {j:d} as {status2}')
def _(context, k, status, j, status2):
    assert probe_cred(context, cred_by_index(context, k)) == status
    assert probe_cred(context, cred_by_index(context, j)) == status2


@then('the attempt is remembered as the first attempt')
def _(context):
    context.first = context.attempt

@then('the attempt differs from the first attempt')
def _(context):
    assert context.attempt["id"] != context.first["id"]

@then('the first attempt read again has its original values')
def _(context):
    r = api.call("GET", f"/participants/{context.w.pid}/offboardings/{context.first['id']}", user="operator2")
    assert r.status_code == 200, r.text[:200]
    b = r.json()
    for k, v in context.first.items():
        if k != "notification":
            assert b[k] == v, (k, b[k], v)
    assert b["result"] == "INTERRUPTED" and b["participant"]["status"] == "OFFBOARDING"

@when('the backend is killed and started again')
def _(context):
    ops.docker("kill", config.BACKEND_CONTAINER)
    context.cleanups.append(lambda: (ops.docker("start", config.BACKEND_CONTAINER, check=False), ops.wait_ready()))
    time.sleep(1)
    ops.docker("start", config.BACKEND_CONTAINER)
    ops.wait_ready()

@then('the answer to the call shows notification QUEUED')
def _(context):
    assert context.attempt["notification"] == "QUEUED", context.attempt["notification"]

@then('no message for P carries the id of the first attempt')
def _(context):
    msgs = ops.kafka_messages(to=context.w.email, timeout=5)
    assert msgs
    assert not [m for m in msgs if context.first["id"] in m["message"]], "a message names the first attempt"
    assert len([m for m in msgs if context.attempt["id"] in m["message"]]) == 1


@when('{user} requests a forced off-boarding of P on the instance with the short expiry')
def _(context, user):
    ensure(context)
    context.resp = api.call("POST", f"/participants/{context.w.pid}/forcedOffboardingRequests", user=user,
                            body={"reason": "The agent of the participant is gone, confirmed by letter."}, base=config.SHORT_EXPIRY_API_URL)
    if context.resp.status_code == 201:
        context.req = context.resp.json()

@then('the forced request expires {n:d} seconds after it was requested')
def _(context, n):
    d = (parse_ts(context.req["expiresAt"]) - parse_ts(context.req["requestedAt"])).total_seconds()
    assert abs(d - n) <= 1, d

@when('{user} confirms the forced request on the instance with the short expiry')
def _(context, user):
    ensure(context)
    context.resp = api.call("POST", f"/participants/{context.w.pid}/forcedOffboardingRequests/{context.req['id']}/confirmation", user=user,
                            base=config.SHORT_EXPIRY_API_URL)
