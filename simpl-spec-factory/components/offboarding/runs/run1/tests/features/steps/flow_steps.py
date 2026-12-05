"""Composite steps: earlier attempts, forced requests, e-mail (Kafka), logs, metrics, health and container faults."""
import datetime as dt
import json
import re
import time
from zoneinfo import ZoneInfo

import requests
from behave import given, then, when

from lib import config, infra, tokens
from lib import harness as h

STATUSES = h.STATUSES
_add_agent = h.add_agent


# ---- earlier attempts --------------------------------------------------------------------------------------------------
@given('an attempt for {p:w} has ended with result {result:w} as "{name}"')
def earlier_attempt(context, p, result, name):
    resp = h.offboard(context, p)
    assert resp.status_code == 201, f"setup attempt: {resp.status_code} {resp.text[:300]}"
    assert resp.json()["result"] == result, f"setup attempt ended {resp.json()['result']}"
    context.attempts[name] = resp.json()


@given("participant {p:w} was stopped only by a check that could not be performed")
def stopped_not_possible(context, p):
    """Consumer whose only agent's latest credential is SUSPENDED: not asked, so ACTIVE_CONTRACTS is NOT_POSSIBLE and
    ACTIVE_RESOURCE_DESCRIPTIONS NOT_APPLICABLE (OFFB-5/AC10); P also holds one VALID credential."""
    spec = h.participant(context, p)
    spec.status = "ACTIVE"
    spec.roles = ["CONSUMER"]
    spec.agents = []
    spec.credentials = {s: [] for s in STATUSES}
    _add_agent(context, spec, "agent-c.example", "SUSPENDED")
    from lib import stubs
    spec.credentials["VALID"].append(stubs.random_credential_id())
    spec.tier1 = []
    resp = h.offboard(context, p)
    assert resp.status_code == 201, f"setup attempt: {resp.status_code} {resp.text[:300]}"
    b = resp.json()
    outcomes = {c["check"]: c["outcome"] for c in b["checks"]}
    assert b["result"] == "STOPPED" and outcomes.get("ACTIVE_CONTRACTS") == "NOT_POSSIBLE", f"setup: {b}"
    context.attempts["A"] = b
    context.started = time.time()


@given('"{user}" has requested a forced off-boarding of {p:w}')
def requested_forced(context, user, p):
    reason = h.resolve(context, "The agent of the participant is gone; contracts ended, case GA-{RID}.")
    context.forced_reason = reason
    resp = h.call(context, "POST", f"/participants/{h.pid(context, p)}/forcedOffboardingRequests",
                  body={"reason": reason}, user=h.user_name(user))
    assert resp.status_code == 201, f"setup forced request: {resp.status_code} {resp.text[:300]}"
    context.requests[p] = resp.json()
    context.started = time.time()


@given('"{user}" has requested a forced off-boarding of {p:w} on the second instance')
def requested_forced_second(context, user, p):
    reason = h.resolve(context, "The agent of the participant is gone; contracts ended, case GA-{RID}.")
    resp = h.call(context, "POST", f"/participants/{h.pid(context, p)}/forcedOffboardingRequests",
                  body={"reason": reason}, user=h.user_name(user), base=config.SHORT_EXPIRY_API_URL)
    assert resp.status_code == 201, f"setup forced request: {resp.status_code} {resp.text[:300]}"
    context.requests[p] = resp.json()


@given('the forced request of {p:w} has been cancelled by "{user}"')
def cancelled_forced(context, p, user):
    rid = context.requests[p]["id"]
    resp = h.call(context, "POST", f"/participants/{h.pid(context, p)}/forcedOffboardingRequests/{rid}/cancellation",
                  content_type=None, user=h.user_name(user))
    assert resp.status_code == 200, f"setup cancel: {resp.status_code}"


@given('the forced request of {p:w} has been confirmed by "{user}"')
def confirmed_forced(context, p, user):
    rid = context.requests[p]["id"]
    resp = h.call(context, "POST", f"/participants/{h.pid(context, p)}/forcedOffboardingRequests/{rid}/confirmation",
                  content_type=None, user=h.user_name(user))
    assert resp.status_code == 201, f"setup confirm: {resp.status_code} {resp.text[:300]}"
    context.attempts["forced"] = resp.json()


@given("the agent of {p:w} is now VALID and its Contract Manager reports {a:d} agreements and {n:d} negotiations")
def agent_now_valid(context, p, a, n):
    spec = h.participant(context, p)
    agent = spec.agents[0]
    for s in STATUSES:
        if agent.credential_id in spec.credentials[s]:
            spec.credentials[s].remove(agent.credential_id)
    agent.credential_status = "VALID"
    agent.credential_id = h.agent_cred(context)
    if agent.credential_id not in spec.credentials["VALID"]:
        spec.credentials["VALID"].insert(0, agent.credential_id)
    h.set_agent(context, agent.host, (a, n))


def _list_requests(context, p, states=None, base=None):
    q = ("?" + "&".join("states=" + s for s in states)) if states else ""
    resp = requests.get(h.url(context, f"/participants/{h.pid(context, p)}/forcedOffboardingRequests{q}", base),
                        headers=h.headers_for(context, user="operator1", content_type=None), timeout=30)
    assert resp.status_code == 200, f"list: {resp.status_code} {resp.text[:300]}"
    return resp.json()["items"]


@then("the list of forced requests of {p:w} holds {n:d} requests")
def list_count(context, p, n):
    items = _list_requests(context, p)
    assert len(items) == n, f"{len(items)} requests: {items}"


@then("the list of forced requests of {p:w} holds no request")
def list_none(context, p):
    list_count(context, p, 0)


@then("the forced request of {p:w} has state {state:w}")
def request_state(context, p, state):
    rid = context.requests[p]["id"]
    items = [r for r in _list_requests(context, p) if r["id"] == rid]
    assert items and items[0]["state"] == state, f"request {items}"
    context.listed_request = items[0]


@then('the forced request of {p:w} has confirmedBy the subject of "{user}" and offboardingId the id of the answer')
def request_confirmed_by(context, p, user):
    request_state(context, p, "CONFIRMED")
    r = context.listed_request
    assert r.get("confirmedBy") == tokens.subject(h.user_name(user)), r
    assert r.get("offboardingId") == h.body(context)["id"], r


@then("the answer items hold the forced request of {p:w} with state {state:w}")
def items_hold(context, p, state):
    items = h.body(context)["items"]
    rid = context.requests[p]["id"]
    match = [r for r in items if r["id"] == rid]
    assert match and match[0]["state"] == state, items


@then("the answer items do not hold the forced request of {p:w}")
def items_not_hold(context, p):
    rid = context.requests[p]["id"]
    assert not [r for r in h.body(context)["items"] if r["id"] == rid]


@when("the forced request of {p:w} has passed its expiry")
def wait_expiry(context, p):
    exp = dt.datetime.fromisoformat(context.requests[p]["expiresAt"].replace("Z", "+00:00")).timestamp()
    wait = exp - time.time() + 5
    assert wait < 120, f"expiry {wait:.0f}s away; the short-expiry backend should give 20 s"
    if wait > 0:
        time.sleep(wait)


@then("the expired request of {p:w} is listed as EXPIRED and not for states PENDING")
def listed_expired(context, p):
    rid = context.requests[p]["id"]
    for base in (config.SHORT_EXPIRY_API_URL, config.API_URL):
        all_items = [r for r in _list_requests(context, p, base=base) if r["id"] == rid]
        assert all_items and all_items[0]["state"] == "EXPIRED", f"{base}: {all_items}"
        pending = [r for r in _list_requests(context, p, ["PENDING"], base=base) if r["id"] == rid]
        assert not pending, f"{base}: still PENDING"


# ---- e-mail on Kafka ---------------------------------------------------------------------------------------------------
@then("exactly {n:d} EmailNotification for {p:w} is published within {s:d} seconds")
@then("exactly {n:d} EmailNotifications for {p:w} are published within {s:d} seconds")
def emails_published(context, n, p, s):
    pid = h.pid(context, p)
    msgs = h.wait_for(lambda: len(infra.notifications_for(pid)) >= n and infra.notifications_for(pid), s, 2) or []
    time.sleep(3)
    msgs = infra.notifications_for(pid)
    assert len(msgs) == n, f"{len(msgs)} messages for {p}"
    context.emails = msgs


@then("at least one EmailNotification for {p:w} is published within {s:d} seconds")
def emails_at_least(context, p, s):
    pid = h.pid(context, p)
    msgs = h.wait_for(lambda: infra.notifications_for(pid), s, 2) or []
    assert msgs, f"no message for {p}"
    context.emails = msgs


@then("no EmailNotification for {p:w} is published")
def no_email(context, p):
    time.sleep(8)  # four outbox relay intervals of the test stack (E107)
    msgs = infra.notifications_for(h.pid(context, p))
    assert not msgs, f"{len(msgs)} messages for {p}"


@then('every EmailNotification for {p:w} carries the id of attempt "{name}"')
def emails_carry(context, p, name):
    oid = context.attempts[name]["id"]
    for m in context.emails:
        assert oid in m["raw"], f"attempt id {oid} missing"


@then("every EmailNotification for {p:w} carries the id of the attempt in the answer")
def emails_carry_answer(context, p):
    oid = h.body(context)["id"] if context.resp is not None and context.resp.status_code in (200, 201) \
        else context.attempts["last"]["id"]
    for m in context.emails:
        assert oid in m["raw"], f"attempt id {oid} missing"


def _fmt_date(iso):
    d = dt.datetime.fromisoformat(iso.replace("Z", "+00:00")).astimezone(ZoneInfo(config.TIME_ZONE))
    return f"{d.day} {d.strftime('%B')} {d.year}"


def _clean(value):
    return re.sub(r"[\x00-\x1f\x7f]", "", value)[:255]


@then('the EmailNotification for {p:w} is the plain published message for attempt "{name}"')
def email_rendered(context, p, name):
    spec = context.participants[p]
    attempt = context.attempts[name]
    assert len(context.emails) >= 1
    m = context.emails[0]
    v = m["value"]
    assert isinstance(v, dict), f"not JSON: {m['raw'][:200]}"
    assert set(v.keys()) <= {"channel", "message", "to", "cc", "subject"}, f"members {sorted(v.keys())}"
    assert "specversion" not in v and "data" not in v, "CloudEvents envelope"
    assert v["channel"] == "email", v
    assert v["to"] == spec.applicant_email, v["to"]
    assert not v.get("cc"), v.get("cc")
    org = _clean(spec.organization)
    values = {"organization": org, "dataSpaceName": config.DATA_SPACE_NAME,
              "governanceAuthorityName": config.AUTHORITY_NAME, "governanceAuthorityContact": config.AUTHORITY_CONTACT,
              "participantId": spec.id, "offboardingId": attempt["id"], "offboardedAt": _fmt_date(attempt["finishedAt"])}
    all_texts = json.load(open(_texts_path()))
    texts = {"subject": all_texts["offb.email.subject"],
             "body": {k: all_texts["offb.email.body." + k]
                      for k in ("greeting", "what", "effects", "final", "contact", "reference")}}
    assert v["subject"] == texts["subject"].format(**values), f"subject {v['subject']!r}"
    body = v["message"]
    assert "{" not in body and "}" not in body, "placeholder left"
    norm = " ".join(body.split())
    for key in ("greeting", "what", "effects", "final", "contact", "reference"):
        want = " ".join(texts["body"][key].format(**values).split())
        assert want in norm, f"paragraph {key} missing: {want!r}"
    context.email_texts = texts
    # No decision fixes line wrapping (SR-15): split on blank lines, normalise whitespace, compare the last paragraph.
    paragraphs = [" ".join(par.split()) for par in re.split(r"\r?\n\s*\r?\n", body.strip()) if par.strip()]
    want_last = " ".join(texts["body"]["reference"].format(**values).split())
    assert paragraphs and paragraphs[-1] == want_last, f"last paragraph {paragraphs[-1] if paragraphs else ''!r}"


def _texts_path():
    import os
    here = os.path.dirname(__file__)
    for cand in (os.path.join(here, "..", "..", "fixtures", "texts.json"),):
        if os.path.exists(cand):
            return cand
    raise AssertionError("fixtures/texts.json missing")


@then("the EmailNotification for {p:w} holds no line break from the organization and the organization cut to 255 characters")
def email_sanitised(context, p):
    spec = context.participants[p]
    v = context.emails[0]["value"]
    assert "\r" not in v["subject"] and "\n" not in v["subject"], repr(v["subject"])
    body = v["message"]
    assert "\r" not in body, "the body holds a carriage return"
    for ln in body.split("\n"):
        assert not ln.lstrip().lower().startswith("bcc:"), f"a body line starts with Bcc: {ln!r}"
    cleaned = _clean(spec.organization)
    assert cleaned in v["subject"], "organization not cut to 255 characters"
    assert " ".join(cleaned.split()) in " ".join(body.split()), "the cleaned organization is not in the body"
    raw = re.sub(r"[\x00-\x1f\x7f]", "", spec.organization)
    if len(raw) > 255:
        assert raw[:256] not in v["subject"] and raw[:256] not in v["message"], "organization longer than 255"
    assert "Bcc:" not in v["subject"].split(cleaned)[0], v["subject"]


@then("reading the last attempt of {p:w} within {s:d} seconds shows notification {state:w}")
def poll_notification(context, p, s, state):
    oid = context.attempts["last"]["id"]

    def read():
        r = requests.get(h.url(context, f"/participants/{h.pid(context, p)}/offboardings/{oid}"),
                         headers=h.headers_for(context, content_type=None), timeout=30)
        return r.json().get("notification") == state and r

    r = h.wait_for(read, s, 1)
    assert r, f"notification did not become {state} within {s}s"
    context.resp = r


# ---- logs and metrics ----------------------------------------------------------------------------------------------------
def _lines_for(context, needle):
    return [ln for ln in infra.backend_logs(context.started) if needle in json.dumps(ln)]


def _has_correlation(line):
    return any(re.search(r"trace|correl|request.?id|span", k, re.I) and line[k] for k in line)


def _has_status_member(line, code):
    """The status as a JSON member value (SR-30), not "403" anywhere in the text."""
    def walk(o):
        if isinstance(o, dict):
            for k, v in o.items():
                if re.search(r"status", k, re.I) and str(v) == str(code):
                    return True
                if walk(v):
                    return True
        elif isinstance(o, list):
            return any(walk(x) for x in o)
        return False
    return walk(line)


@then("one structured log line for the call holds a correlation id, the participantId of {p:w} and the status {code:d} as a member")
def log_line(context, p, code):
    pid = h.pid(context, p)
    lines = h.wait_for(lambda: [ln for ln in _lines_for(context, pid) if _has_status_member(ln, code)], 10, 1)
    assert lines, f"no JSON log line with {pid} and a status member {code}"
    assert any(_has_correlation(ln) for ln in lines), f"no correlation id in {lines[:2]}"


@then("a structured log line written during the call holds a correlation id")
def log_line_any(context):
    """No decision fixes the fields of a refusal log line (SR-20): any JSON line in the window of the call that
    carries a correlation field."""
    lines = h.wait_for(lambda: [ln for ln in infra.backend_logs(context.started) if _has_correlation(ln)], 10, 1)
    assert lines, "no structured log line with a correlation id during the call"


@then('the log line for the call holds the user id of "{user}"')
def log_user(context, user):
    sub = tokens.subject(h.user_name(user))
    lines = _lines_for(context, sub)
    assert lines, f"no log line with the user id {sub}"


@then("the log line of the attempt holds every member of the record")
def log_record(context):
    b = h.body(context)
    lines = h.wait_for(lambda: _lines_for(context, b["id"]), 10, 1)
    assert lines, "no log line for the attempt"
    text = " ".join(json.dumps(ln) for ln in lines)
    for m in ("requestedBy", "requestedAt", "finishedAt", "reason", "result"):
        assert json.dumps(b[m])[1:-1] in text or str(b[m]) in text, f"{m} not in the log line"
    for c in b["checks"]:
        assert c["check"] in text and c["outcome"] in text, c
    # values, not only names (SR-31): find each member with its value in one of the log lines
    flat = {}

    def walk(o, prefix=""):
        if isinstance(o, dict):
            for k, v in o.items():
                walk(v, k)
        elif isinstance(o, list) and prefix:
            flat.setdefault(prefix, []).append(o)
            for x in o:
                walk(x, prefix)
        elif prefix:
            flat.setdefault(prefix, []).append(o)
    for ln in lines:
        walk(ln)
    for m in ("revokedCredentials", "failedRevocations", "disabledAccounts", "failedAccounts", "disabledUserIds"):
        assert m in flat, f"{m} not in the log line"
        assert any(v == b[m] or str(v) == str(b[m]) for v in flat[m]), f"{m}: log {flat[m]}, record {b[m]!r}"
    part = b["participant"]
    assert part["id"] in text, "participant id not in the log line"
    assert part["status"] in text, "participant status not in the log line"


@then("no log line holds the e-mail address of {p:w} or a bearer token")
def log_no_pii(context, p):
    email = context.participants[p].applicant_email
    for ln in infra.backend_logs(context.started):
        t = json.dumps(ln)
        assert not email or email not in t, "e-mail address in the log"
        assert not re.search(r"eyJ[A-Za-z0-9_-]{10,}\.[A-Za-z0-9_-]{10,}\.", t), "bearer token in the log"


def _metric(op, status):
    text = requests.get(config.MANAGEMENT_URL + "/metrics", timeout=15).text
    total = 0.0
    for line in text.splitlines():
        if line.startswith("offboarding_refused_requests_total") and f'operation="{op}"' in line \
                and f'status="{status}"' in line:
            total += float(line.rsplit(" ", 1)[-1])
    return total


@given('I read the refused-call counter for operation "{op}" and status "{status}"')
def read_counter(context, op, status):
    context.marks[(op, status)] = _metric(op, status)


@then('the refused-call counter for operation "{op}" and status "{status}" has grown')
def counter_grown(context, op, status):
    now = _metric(op, status)
    assert now >= context.marks[(op, status)] + 1, f"counter {context.marks[(op, status)]} -> {now}"


@then("the management port answers 200 on /health/liveness and /health/readiness")
def health(context):
    for p in ("/health/liveness", "/health/readiness"):
        r = requests.get(config.MANAGEMENT_URL + p, timeout=10)
        assert r.status_code == 200, f"{p}: {r.status_code}"


@then("the management port serves Prometheus metrics")
def metrics(context):
    r = requests.get(config.MANAGEMENT_URL + "/metrics", timeout=10)
    assert r.status_code == 200 and "# TYPE" in r.text, r.status_code


# ---- container faults (E108) ---------------------------------------------------------------------------------------------
@when("the backend container is killed")
def kill_backend(context):
    infra.docker("kill", config.BACKEND_CONTAINER)
    context.marks["killed"] = time.time()


@when("the backend container is started again and ready")
def start_backend(context):
    infra.docker("start", config.BACKEND_CONTAINER)
    infra.wait_ready()


@when("the backend container is stopped gracefully")
def stop_backend(context):
    t0 = time.time()
    infra.docker("stop", "-t", "30", config.BACKEND_CONTAINER, timeout=60)
    context.marks["stop_took"] = time.time() - t0


@then("the backend stopped within {n:d} seconds")
def stopped_within(context, n):
    assert context.marks["stop_took"] <= n, f"stop took {context.marks['stop_took']:.1f}s"


@given("Kafka is stopped")
def kafka_stopped(context):
    infra.docker("stop", config.KAFKA_CONTAINER, timeout=90)


@when("Kafka is started again")
def kafka_started(context):
    infra.docker("start", config.KAFKA_CONTAINER)
    infra.wait_kafka()
    context.marks["kafka_back"] = time.time()


@when("less than {n:d} seconds have passed since the backend was killed")
def under_since_kill(context, n):
    """Setup guard for OFFB-4/AC6 (SR-44): the lock of the crashed instance must still be within its 120 s."""
    took = time.time() - context.marks["killed"]
    assert took < n, f"setup: the restart took {took:.0f}s, too slow to test the 120 s lock; not a verdict on the build"


@when("{n:d} seconds have passed since the backend was killed")
def since_kill(context, n):
    wait = context.marks["killed"] + n - time.time()
    if wait > 0:
        time.sleep(wait)


@when('the Identity Provider has received the status change {status:w} for {p:w}')
def wait_status_put(context, status, p):
    ok = h.wait_for(lambda: [c for c in h.status_puts(context, p) if (c.json() or {}).get("status") == status], 60, 0.5)
    assert ok, f"no PUT {status} for {p}"


@when('the Contract Manager on "{host}" has received a call')
def wait_agent_call(context, host):
    ok = h.wait_for(lambda: h.agent_calls(context, host), 30, 0.3)
    assert ok, f"no call to {host}"


@when("I find the attempt of {p:w} from the reason of its credential changes")
def attempt_from_journal(context, p):
    """Polls the journal for up to 20 seconds: a slower build may send its first credential change later (SR-45)."""
    end = time.time() + 20
    while True:
        for c in h.credential_patches(context, p):
            m = re.search(r"Off-boarding attempt ([0-9a-f-]{36})", (c.json() or {}).get("reason", ""))
            if m:
                context.attempts["last"] = {"id": m.group(1)}
                return
        if time.time() > end:
            raise AssertionError("no credential change with an attempt id within 20 seconds")
        time.sleep(1)


@then("reading the last attempt of {p:w} within {s:d} seconds gives result {result:w} with recovered true and counts 0")
def recovered_attempt(context, p, s, result):
    oid = context.attempts["last"]["id"]

    def read():
        r = requests.get(h.url(context, f"/participants/{h.pid(context, p)}/offboardings/{oid}"),
                         headers=h.headers_for(context, content_type=None), timeout=30)
        return r.status_code == 200 and r

    r = h.wait_for(read, s, 2)
    assert r, f"attempt {oid} not readable within {s}s"
    b = r.json()
    context.resp = r
    assert b["result"] == result and b.get("recovered") is True, b
    for m in ("revokedCredentials", "failedRevocations", "disabledAccounts", "failedAccounts"):
        assert b[m] == 0, f"{m} = {b[m]}"


@then("the background call {name} got a defined answer")
def defined_answer(context, name):
    t = context.background[name]
    t.join(timeout=config.HTTP_TIMEOUT)
    assert "resp" in t.box, f"no answer: {t.box.get('error')}"
    r = t.box["resp"]
    if r.status_code == 201:
        assert r.json()["result"] in ("COMPLETED", "STOPPED", "INTERRUPTED"), r.text[:200]
    else:
        h.check_problem(r, r.status_code, None)
