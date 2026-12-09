"""Checks: answers, the calls the service sent (journal, D103), stub state, Kafka notices, logs and metrics."""
import datetime
import json
import os
import re
import time
from zoneinfo import ZoneInfo

import requests
from behave import then, step, use_step_matcher

from offb import auth, config as C, infra, schemas as S
from offb import journal as J
from offb import support as U
from offb.model import POOL
from offb.wiremock import PROBE_HEADER, header

use_step_matcher("parse")

UUID_RE = r"[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"


def _p(ctx, name):
    return U.participant(ctx, name)


def _evs(ctx, p, kind=None, since=None):
    evs = U.events(ctx, _p(ctx, p), since)
    return [e for e in evs if kind is None or e.kind == kind]


def _show(ctx, p):
    return J.describe(U.events(ctx, _p(ctx, p)))


def _parse_ts(s):
    return datetime.datetime.fromisoformat(s.replace("Z", "+00:00"))


# --------------------------------------------------------------------------------------------- status
@then("the answer is {code:d}")
def answer_is(ctx, code):
    assert ctx.resp is not None, "no call was made"
    assert ctx.resp.status_code == code, f"expected {code}, got {ctx.resp.status_code}: {ctx.resp.text[:500]}"
    if code < 300 and ctx.resp.content:
        ct = ctx.resp.headers.get("Content-Type", "")
        assert ct.startswith("application/json"), f"Content-Type {ct!r} is not application/json (API-36)"


@then('the answer is {code:d} with problem type "{ptype}"')
def answer_problem(ctx, code, ptype):
    U.problem_check(ctx.resp, code, ptype)


@then("the answer is {code:d} in the D4 problem form")
def answer_problem_any(ctx, code):
    U.problem_check(ctx.resp, code)


@then('the problem detail mentions "{word}"')
def detail_mentions(ctx, word):
    assert word in (ctx.body or {}).get("detail", ""), f"detail is {(ctx.body or {}).get('detail')!r}"


@then("the answer is not {code:d}")
def answer_not(ctx, code):
    assert ctx.resp.status_code != code, f"answered {code}: {ctx.resp.text[:300]}"


@then('the answer is not refused with "{ptype}"')
def not_refused(ctx, ptype):
    if ctx.resp.status_code == 409:
        body = ctx.resp.json()
        assert body.get("type") != U.PROBLEM_PREFIX + ptype, f"refused with {ptype}"


@then("the answer arrives within {s:d} seconds of the call")
def within(ctx, s):
    assert ctx.resp.elapsed_s <= s, f"the answer took {ctx.resp.elapsed_s:.1f} s"


@then("the answer takes at least {s:d} seconds")
def at_least(ctx, s):
    assert ctx.resp.elapsed_s >= s, f"the answer took only {ctx.resp.elapsed_s:.1f} s"


@then('the Allow header lists "{methods}"')
def allow_header(ctx, methods):
    allow = ctx.resp.headers.get("Allow", "")
    got = {m.strip().upper() for m in allow.split(",") if m.strip()}
    want = {m.strip().upper() for m in methods.split(",")}
    assert want <= got, f"Allow is {allow!r}, expected it to list {sorted(want)}"
    assert not ({"PUT", "DELETE", "PATCH", "TRACE"} & (got - want)), f"Allow {allow!r} lists undeclared methods"


@then('the response header "{name}" is "{value}"')
def resp_header(ctx, name, value):
    got = ctx.resp.headers.get(name)
    assert got == U.resolve(ctx, value), f"{name} is {got!r}, expected {U.resolve(ctx, value)!r}"


@then('the response header "{name}" is a UUID')
def resp_header_uuid(ctx, name):
    got = ctx.resp.headers.get(name) or ""
    assert re.fullmatch(UUID_RE, got), f"{name} is {got!r}, not a UUID"


# -------------------------------------------------------------------------------------- body members
def _body(ctx):
    assert isinstance(ctx.body, dict), f"the answer has no JSON object body: {ctx.resp.text[:300]}"
    return ctx.body


@then('result is "{result}"')
def result_is(ctx, result):
    assert _body(ctx)["result"] == result, f"result is {ctx.body.get('result')}, expected {result}: {json.dumps(ctx.body)[:600]}"


@then('participant.status is "{status}"')
def pstatus(ctx, status):
    got = _body(ctx)["participant"]["status"]
    assert got == status, f"participant.status is {got}, expected {status}"


@then("participant.id is the id of {p:w}")
def pid_is(ctx, p):
    assert _body(ctx)["participant"]["id"] == _p(ctx, p).pid


@then('the member "{name}" is absent')
def member_absent(ctx, name):
    assert name not in _body(ctx), f"{name} is present: {ctx.body.get(name)!r}"


@then('the member "{name}" is {value}')
def member_is(ctx, name, value):
    want = json.loads(U.resolve(ctx, value))
    got = _body(ctx).get(name, "<absent>")
    assert got == want, f"{name} is {got!r}, expected {want!r}"


@then('reason is "{reason}"')
def reason_is(ctx, reason):
    assert _body(ctx)["reason"] == U.resolve(ctx, reason), f"reason is {ctx.body.get('reason')!r}"


@then("reason is the default reason")
def reason_default(ctx):
    assert _body(ctx)["reason"] == U.DEFAULT_REASON


@then('notification is one of "{values}"')
def notification_in(ctx, values):
    allowed = [v.strip() for v in values.split(",")]
    assert _body(ctx)["notification"] in allowed, f"notification is {ctx.body.get('notification')}"


@then('notification is "{value}"')
def notification_is(ctx, value):
    assert _body(ctx)["notification"] == value, f"notification is {ctx.body.get('notification')}"


@then('disabledUserIds holds the Tier 1 users "{names}" of {p:w}')
def disabled_ids(ctx, names, p):
    part = _p(ctx, p)
    want = sorted(part.user(n.strip()).uid for n in names.split(",") if n.strip())
    got = sorted(_body(ctx)["disabledUserIds"])
    assert got == want, f"disabledUserIds is {got}, expected {want} ({names})"
    assert _body(ctx)["disabledAccounts"] == len(want), "disabledAccounts is not the number of disabledUserIds"


@then("disabledUserIds is empty")
def disabled_empty(ctx):
    assert _body(ctx)["disabledUserIds"] == [], f"disabledUserIds is {ctx.body['disabledUserIds']}"


@then('the counts are revokedCredentials {r:d}, failedRevocations {f:d}, disabledAccounts {d:d} and failedAccounts {fa:d}')
def counts(ctx, r, f, d, fa):
    b = _body(ctx)
    got = (b["revokedCredentials"], b["failedRevocations"], b["disabledAccounts"], b["failedAccounts"])
    assert got == (r, f, d, fa), f"counts are {got}, expected {(r, f, d, fa)}"


@then("revokedCredentials is {n:d}")
def revoked_is(ctx, n):
    assert _body(ctx)["revokedCredentials"] == n, f"revokedCredentials is {ctx.body['revokedCredentials']}"


@then("failedRevocations is {n:d}")
def failed_is(ctx, n):
    assert _body(ctx)["failedRevocations"] == n, f"failedRevocations is {ctx.body['failedRevocations']}"


@then('the check "{check}" has outcome "{outcome}" without activeCount')
def check_no_count(ctx, check, outcome):
    c = _check(ctx, check)
    assert c["outcome"] == outcome, f"{check} is {c['outcome']}, expected {outcome}: {ctx.body['checks']}"
    assert "activeCount" not in c, f"{check} carries activeCount {c.get('activeCount')}"


@then('the check "{check}" has outcome "FAILED" with activeCount {n:d}')
def check_failed(ctx, check, n):
    c = _check(ctx, check)
    assert c["outcome"] == "FAILED", f"{check} is {c['outcome']}, expected FAILED: {ctx.body['checks']}"
    assert c.get("activeCount") == n, f"{check} activeCount is {c.get('activeCount')}, expected {n}"


@then('the check "{check}" has outcome "{outcome}"')
def check_outcome(ctx, check, outcome):
    c = _check(ctx, check)
    assert c["outcome"] == outcome, f"{check} is {c['outcome']}, expected {outcome}: {ctx.body['checks']}"


def _check(ctx, check):
    checks = [c for c in _body(ctx)["checks"] if c["check"] == check]
    assert len(checks) == 1, f"checks hold {len(checks)} entries for {check}: {ctx.body['checks']}"
    return checks[0]


@then("checks is empty")
def checks_empty(ctx):
    assert _body(ctx)["checks"] == [], f"checks is {ctx.body['checks']}"


@then("checks holds one entry for each check")
def checks_both(ctx):
    names = sorted(c["check"] for c in _body(ctx)["checks"])
    assert names == ["ACTIVE_CONTRACTS", "ACTIVE_RESOURCE_DESCRIPTIONS"], f"checks are {names}"


@then("every check has activeCount exactly when its outcome is FAILED")
def active_count_rule(ctx):
    for c in _body(ctx)["checks"]:
        if c["outcome"] == "FAILED":
            assert isinstance(c.get("activeCount"), int) and c["activeCount"] >= 1, f"FAILED check without activeCount: {c}"
        else:
            assert "activeCount" not in c, f"{c['outcome']} check with activeCount: {c}"


@then("every check holds only check, outcome and activeCount")
def check_members(ctx):
    for c in _body(ctx)["checks"]:
        assert set(c) <= {"check", "outcome", "activeCount"}, f"check holds more members: {c}"
    assert not re.search(r"agreementId|negotiationId|counterpart", json.dumps(ctx.body), re.I)


@then("the answer matches the Offboarding schema")
def matches_offboarding(ctx):
    S.check("offboarding", "#/components/schemas/Offboarding", _body(ctx), "attempt answer")


@then("the answer matches the ForcedOffboardingRequest schema")
def matches_request(ctx):
    S.check("offboarding", "#/components/schemas/ForcedOffboardingRequest", _body(ctx), "forced request answer")


@then('requestedBy is the subject of "{user}"')
def requested_by(ctx, user):
    assert _body(ctx)["requestedBy"] == auth.subject(user), f"requestedBy is {ctx.body.get('requestedBy')}"


@then("requestedAt is not later than finishedAt")
def times_ordered(ctx):
    b = _body(ctx)
    assert _parse_ts(b["requestedAt"]) <= _parse_ts(b["finishedAt"]), f"{b['requestedAt']} > {b['finishedAt']}"


@then("the body has the members of a recorded attempt and no forcedRequest and no recovered")
def attempt_members(ctx):
    b = _body(ctx)
    need = {"id", "participant", "requestedBy", "requestedAt", "finishedAt", "reason", "result", "checks",
            "revokedCredentials", "failedRevocations", "disabledAccounts", "disabledUserIds", "failedAccounts",
            "notification"}
    assert need <= set(b), f"missing members {sorted(need - set(b))}"
    assert "forcedRequest" not in b and "recovered" not in b, f"unexpected members: {sorted(set(b) - need)}"


@then("the Location header is the path of the attempt")
def location_attempt(ctx):
    loc = ctx.resp.headers.get("Location")
    b = _body(ctx)
    want = f"/v1/participants/{b['participant']['id']}/offboardings/{b['id']}"
    assert loc == want, f"Location is {loc!r}, expected {want!r} (D137)"


@then("the Location header is the path of the forced request")
def location_request(ctx):
    loc = ctx.resp.headers.get("Location")
    b = _body(ctx)
    want = f"/v1/participants/{b['participantId']}/forcedOffboardingRequests/{b['id']}"
    assert loc == want, f"Location is {loc!r}, expected {want!r} (D137)"


@then("the attempt read has the same id, participant, result, checks and revokedCredentials")
def same_as_read(ctx):
    a, b = ctx.notes["read-of"], _body(ctx)
    for k in ("id", "participant", "result", "checks", "revokedCredentials"):
        assert a[k] == b[k], f"{k} differs: {a[k]!r} vs {b[k]!r}"


@then("the attempt read equals the answer in every member except notification")
def same_except_notification(ctx):
    a, b = ctx.notes["read-of"], _body(ctx)
    keys = (set(a) | set(b)) - {"notification", "_location"}
    for k in keys:
        assert a.get(k) == b.get(k), f"{k} differs: {a.get(k)!r} vs {b.get(k)!r}"


@then('I note the answer as "{label}"')
def note_answer(ctx, label):
    ctx.notes[label] = _body(ctx)


@then('the attempt read equals "{label}" in every member except notification')
def same_as_label(ctx, label):
    ctx.notes["read-of"] = ctx.notes[label]
    same_except_notification(ctx)


@then('the attempt has a new id other than "{label}"')
def new_id(ctx, label):
    assert _body(ctx)["id"] != ctx.notes[label]["id"]


@then('interruptionReason is "{value}"')
def interruption(ctx, value):
    assert _body(ctx).get("interruptionReason") == value, f"interruptionReason is {ctx.body.get('interruptionReason')!r}"


@then("the attempt has no interruptionReason")
def no_interruption(ctx):
    assert "interruptionReason" not in _body(ctx)


# ------------------------------------------------------------------------------------- forced requests
@then('the forced request has state "{state}"')
def req_state(ctx, state):
    assert _body(ctx)["state"] == state, f"state is {ctx.body.get('state')}"


@then('the forced request was requested by "{user}" with the forced reason, based on the stopped attempt of {p:w}')
def req_fields(ctx, user, p):
    b = _body(ctx)
    assert b["requestedBy"] == auth.subject(user), f"requestedBy {b['requestedBy']}"
    assert b["reason"] == U.FORCED_REASON
    assert b["participantId"] == _p(ctx, p).pid
    assert b["basedOnOffboardingId"] == ctx.notes[f"stopped:{p}"]["id"], "basedOnOffboardingId is not the stopped attempt"


def working_days_expiry(requested_at, tz=C.TIME_ZONE, days=3):
    """D112 and A36: 3 working days, Monday to Friday, local time of day kept; weekend counts from Monday 00:00."""
    z = ZoneInfo(tz)
    local = requested_at.astimezone(z)
    if local.weekday() >= 5:
        start = (local + datetime.timedelta(days=7 - local.weekday())).replace(hour=0, minute=0, second=0,
                                                                               microsecond=0)
    else:
        start = local
    d, added = start, 0
    while added < days:
        d = d + datetime.timedelta(days=1)
        if d.weekday() < 5:
            added += 1
    naive = datetime.datetime(d.year, d.month, d.day, start.hour, start.minute, start.second, start.microsecond)
    return naive.replace(tzinfo=z).astimezone(datetime.timezone.utc)


@then("expiresAt is 3 working days after requestedAt")
def expires_rule(ctx):
    b = _body(ctx)
    want = working_days_expiry(_parse_ts(b["requestedAt"]))
    got = _parse_ts(b["expiresAt"])
    assert abs((got - want).total_seconds()) < 1.0, f"expiresAt {b['expiresAt']}, expected {want.isoformat()}"


@then('expiresAt is "{instant}"')
def expires_is(ctx, instant):
    got = _parse_ts(_body(ctx)["expiresAt"])
    want = _parse_ts(instant)
    assert abs((got - want).total_seconds()) < 1.0, f"expiresAt is {ctx.body['expiresAt']}, expected {instant}"


@then('the list holds the forced request of {p:w} with state "{state}"')
def list_has(ctx, p, state):
    items = _body(ctx)["items"]
    rid = ctx.notes[f"request:{p}"]["id"]
    mine = [i for i in items if i["id"] == rid]
    assert mine and mine[0]["state"] == state, f"request {rid} not listed with {state}: {items}"
    S.check("offboarding", "#/components/schemas/ForcedOffboardingRequestList", ctx.body, "request list")


@then("the list holds no forced request")
def list_empty(ctx):
    assert _body(ctx)["items"] == [], f"items: {ctx.body['items']}"


@then('the list holds no forced request with state "{state}"')
def list_none_state(ctx, state):
    assert not [i for i in _body(ctx)["items"] if i["state"] == state], f"items: {ctx.body['items']}"


@then("the list holds exactly {n:d} forced request")
@then("the list holds exactly {n:d} forced requests")
def list_count(ctx, n):
    assert len(_body(ctx)["items"]) == n, f"items: {ctx.body['items']}"


@then('cancelledBy is the subject of "{user}"')
def cancelled_by(ctx, user):
    assert _body(ctx).get("cancelledBy") == auth.subject(user)


@then('forcedRequest names the request of {p:w}, requestedBy "{u1}" and confirmedBy "{u2}" with the reason of the request')
def forced_summary(ctx, p, u1, u2):
    fr = _body(ctx).get("forcedRequest")
    req = ctx.notes[f"request:{p}"]
    assert fr, "forcedRequest is absent"
    assert fr["id"] == req["id"] and fr["requestedBy"] == auth.subject(u1) and fr["confirmedBy"] == auth.subject(u2), fr
    assert fr["reason"] == req["reason"] and ctx.body["reason"] == req["reason"]


@then("the forced request of {p:w} is listed as CONFIRMED by \"{user}\" with the id of this attempt")
def req_confirmed(ctx, p, user):
    attempt = _body(ctx)
    r = U.call(ctx, "GET", f"/v1/participants/{_p(ctx, p).pid}/forcedOffboardingRequests", store=False,
               user="operator3")
    items = [i for i in r.json()["items"] if i["id"] == ctx.notes[f"request:{p}"]["id"]]
    assert items, f"request not listed: {r.text[:300]}"
    i = items[0]
    assert i["state"] == "CONFIRMED" and i.get("confirmedBy") == auth.subject(user), i
    assert i.get("offboardingId") == attempt["id"], f"offboardingId {i.get('offboardingId')} vs {attempt['id']}"


@then('the forced request of {p:w} has state "{state}"')
def req_listed_state(ctx, p, state):
    r = U.call(ctx, "GET", f"/v1/participants/{_p(ctx, p).pid}/forcedOffboardingRequests", store=False,
               user="operator3")
    assert r.status_code == 200, f"list answered {r.status_code}: {r.text[:200]}"
    items = [i for i in r.json()["items"] if i["id"] == ctx.notes[f"request:{p}"]["id"]]
    assert items and items[0]["state"] == state, f"request state: {items}"


@then("no forced request of {p:w} is recorded")
def no_request(ctx, p):
    r = U.call(ctx, "GET", f"/v1/participants/{_p(ctx, p).pid}/forcedOffboardingRequests", store=False,
               user="operator3")
    assert r.status_code == 200, f"list answered {r.status_code}: {r.text[:200]}"
    assert r.json()["items"] == [], f"requests recorded: {r.json()['items']}"


@then("exactly one forced request of {p:w} is recorded")
def one_request(ctx, p):
    r = U.call(ctx, "GET", f"/v1/participants/{_p(ctx, p).pid}/forcedOffboardingRequests", store=False,
               user="operator3")
    assert len(r.json()["items"]) == 1, f"requests: {r.json()['items']}"


# --------------------------------------------------------------------------------------------- journal
@then("the Offboarding service made no call for {p:w}")
def no_call(ctx, p):
    time.sleep(1)
    evs = U.events(ctx, _p(ctx, p))
    assert not evs, f"calls for {p}: {J.describe(evs)}"


@then("the Offboarding service made no call for {p:w} other than reading {p2:w}")
def only_read(ctx, p, p2):
    evs = [e for e in U.events(ctx, _p(ctx, p)) if e.kind not in ("READ_P", "READ_STATUS")]
    assert not evs, f"calls for {p} besides the read: {J.describe(evs)}"


@then("no state-changing call was made for {p:w}")
def no_write(ctx, p):
    time.sleep(1)
    evs = [e for e in U.events(ctx, _p(ctx, p)) if e.method in ("PUT", "PATCH", "POST", "DELETE")]
    assert not evs, f"writes for {p}: {J.describe(evs)}"


@then("the Identity Provider was not called with the id \"{text}\"")
def idp_not_called_with(ctx, text):
    reqs = [r for r in ctx.stubs.find({"method": "ANY", "urlPathPattern": ".*" + re.escape(text) + ".*"})
            if int(r.get("loggedDate") or 0) > ctx.marks["stubs"]]
    assert not reqs, f"the stubs received {len(reqs)} calls with {text}"


@then("no credential of {p:w} was touched")
def no_patch(ctx, p):
    evs = _evs(ctx, p, "PATCH")
    assert not evs, f"credential changes for {p}: {J.describe(evs)}"


@then("no Contract Manager was called for {p:w}")
def no_cm(ctx, p):
    evs = _evs(ctx, p, "AGENT")
    assert not evs, f"agent calls: {J.describe(evs)}"


@then('the Contract Manager of agent "{alias}" of {p:w} was called')
def cm_called(ctx, alias, p):
    evs = [e for e in _evs(ctx, p, "AGENT") if e.detail["agent"] == alias]
    assert evs, f"agent {alias} was not called; calls: {_show(ctx, p)}"


@then('the Contract Manager of agent "{alias}" of {p:w} was not called')
def cm_not_called(ctx, alias, p):
    evs = [e for e in _evs(ctx, p, "AGENT") if e.detail["agent"] == alias]
    assert not evs, f"agent {alias} was called {len(evs)} times"


@then('the Contract Manager of agent "{alias}" of {p:w} was called {n:d} times')
@then('the Contract Manager of agent "{alias}" of {p:w} was called {n:d} time')
def cm_called_n(ctx, alias, p, n):
    evs = [e for e in _evs(ctx, p, "AGENT") if e.detail["agent"] == alias]
    assert len(evs) == n, f"agent {alias} was called {len(evs)} times, expected {n}: {J.describe(evs)}"


@then('the retries of agent "{alias}" of {p:w} came after waits of at least 1 and then 2 seconds')
def retry_waits(ctx, alias, p):
    evs = [e for e in _evs(ctx, p, "AGENT") if e.detail["agent"] == alias]
    assert len(evs) == 3, f"agent {alias} was called {len(evs)} times"
    gaps = [evs[1].t - evs[0].t, evs[2].t - evs[1].t]
    # the gap holds the wait plus the time of the failed call; the waits are 1 and 2 seconds (A22)
    assert gaps[0] >= 1000 and gaps[1] >= 2000, f"gaps between the calls are {gaps} ms"


@then("the Contract Managers of agents a1 to a20 of {p:w} were called and agent a21 was not")
def first_twenty(ctx, p):
    called = {e.detail["agent"] for e in _evs(ctx, p, "AGENT")}
    want = {f"a{i}" for i in range(1, 21)}
    assert want <= called, f"not called: {sorted(want - called)}"
    assert "a21" not in called, "agent a21 was called"


@then("the Catalogue was called for {p:w}")
def cat_called(ctx, p):
    assert _evs(ctx, p, "CATALOGUE"), f"the Catalogue was not called; calls: {_show(ctx, p)}"


@then("the Catalogue was not called for {p:w}")
def cat_not_called(ctx, p):
    evs = _evs(ctx, p, "CATALOGUE")
    assert not evs, f"the Catalogue was called {len(evs)} times"


@then("the Catalogue call for {p:w} carries the Identity Provider id of {p2:w} in its path")
def cat_path(ctx, p, p2):
    e = _evs(ctx, p, "CATALOGUE")[0]
    assert f"/participants/{_p(ctx, p2).pid}/activeResourceDescriptionSummary" in e.req["url"]


@then("each of the two agents and the Catalogue received its first call within 2 seconds of my call")
def parallel_start(ctx):
    box = ctx.notes["timed"]
    p = box["p"]
    evs = U.events(ctx, _p(ctx, p))
    reads = [e for e in evs if e.kind in ("READ_P", "READ_STATUS")]
    assert reads, "the participant was not read"
    started_ms = reads[0].t   # WireMock clock, not the test machine's clock (SR-10)
    firsts = {}
    for e in evs:
        key = e.detail.get("agent") if e.kind == "AGENT" else ("cat" if e.kind == "CATALOGUE" else None)
        if key and key not in firsts:
            firsts[key] = e.t
    assert set(firsts) == {"a", "b", "cat"}, f"first calls: {firsts}"
    late = {k: (v - started_ms) / 1000 for k, v in firsts.items() if v - started_ms > 2000}
    assert not late, f"first calls later than 2 s after the request: {late}"


@then('PUT status "{status}" was sent for {p:w}')
def put_sent(ctx, status, p):
    evs = [e for e in _evs(ctx, p, "PUT_STATUS") if e.detail["status"] == status]
    assert evs, f"no PUT status {status}; calls: {_show(ctx, p)}"


@then('PUT status "{status}" was not sent for {p:w}')
def put_not_sent(ctx, status, p):
    evs = [e for e in _evs(ctx, p, "PUT_STATUS") if e.detail["status"] == status]
    assert not evs, f"PUT status {status} was sent"


@then("no status change was sent for {p:w}")
def no_put(ctx, p):
    evs = _evs(ctx, p, "PUT_STATUS")
    assert not evs, f"status changes: {J.describe(evs)}"


@then('a PATCH "{status}" was sent for the credentials "{names}" of {p:w}')
def patch_sent(ctx, status, names, p):
    evs = [e for e in _evs(ctx, p, "PATCH") if e.detail["status"] == status]
    got = {e.detail["cred"] for e in evs}
    want = {n.strip() for n in names.split(",")}
    assert want <= got, f"PATCH {status} sent for {sorted(got)}, expected {sorted(want)}"


@then('PATCH "{status}" was sent only for the credentials "{names}" of {p:w}')
def patch_only(ctx, status, names, p):
    evs = [e for e in _evs(ctx, p, "PATCH") if e.detail["status"] == status]
    got = sorted({e.detail["cred"] for e in evs})
    want = sorted({n.strip() for n in names.split(",")})
    assert got == want, f"PATCH {status} sent for {got}, expected {want}"


@then('no PATCH "{status}" was sent for {p:w}')
def no_patch_status(ctx, status, p):
    evs = [e for e in _evs(ctx, p, "PATCH") if e.detail["status"] == status]
    assert not evs, f"PATCH {status} sent: {J.describe(evs)}"


@then('no PATCH was sent for the credential "{name}" of {p:w}')
def no_patch_for(ctx, name, p):
    evs = [e for e in _evs(ctx, p, "PATCH") if e.detail["cred"] == name]
    assert not evs, f"PATCH for {name}: {J.describe(evs)}"


@then('no PATCH "{status}" was sent for the credential "{name}" of {p:w}')
def no_patch_status_for(ctx, status, name, p):
    evs = [e for e in _evs(ctx, p, "PATCH") if e.detail["cred"] == name and e.detail["status"] == status]
    assert not evs, f"PATCH {status} for {name}: {J.describe(evs)}"


@then("{n:d} PATCH {status:w} calls were sent for {p:w}")
def patch_count(ctx, n, status, p):
    evs = [e for e in _evs(ctx, p, "PATCH") if e.detail["status"] == status]
    distinct = {e.detail["cred"] for e in evs}
    assert len(distinct) == n, f"PATCH {status} for {len(distinct)} credentials, expected {n}"


def _first(evs, pred):
    xs = [e for e in evs if pred(e)]
    return xs[0] if xs else None


@then("PUT status OFFBOARDING for {p:w} came before any credential change")
def mark_first(ctx, p):
    evs = U.events(ctx, _p(ctx, p))
    mark = _first(evs, lambda e: e.kind == "PUT_STATUS" and e.detail["status"] == "OFFBOARDING")
    assert mark, f"no PUT status OFFBOARDING: {J.describe(evs)}"
    first_patch = _first(evs, lambda e: e.kind == "PATCH")
    assert first_patch is None or first_patch.t >= mark.t, f"a PATCH came before the mark: {J.describe(evs)}"


@then("every PATCH SUSPENDED for {p:w} came before the first PATCH REVOKED")
def suspend_before_revoke(ctx, p):
    evs = U.events(ctx, _p(ctx, p))
    susp = [e for e in evs if e.kind == "PATCH" and e.detail["status"] == "SUSPENDED"]
    rev = [e for e in evs if e.kind == "PATCH" and e.detail["status"] == "REVOKED"]
    assert susp, "no PATCH SUSPENDED was sent"
    if rev:
        assert max(e.t for e in susp) <= min(e.t for e in rev), f"suspension after a revocation: {J.describe(evs)}"


@then("PUT status OFFBOARDED for {p:w} came after every revocation and every account update")
def offboarded_last(ctx, p):
    evs = U.events(ctx, _p(ctx, p))
    off = _first(evs, lambda e: e.kind == "PUT_STATUS" and e.detail["status"] == "OFFBOARDED")
    assert off, f"no PUT status OFFBOARDED: {J.describe(evs)}"
    for e in evs:
        if (e.kind == "PATCH" and e.detail["status"] == "REVOKED") or e.kind == "UR_PUT":
            assert e.t <= off.t, f"{e} came after PUT OFFBOARDED"


@then('the Contract Manager of agent "{alias}" of {p:w} was called before any PATCH SUSPENDED')
def cm_before_suspend(ctx, alias, p):
    evs = U.events(ctx, _p(ctx, p))
    cm = _first(evs, lambda e: e.kind == "AGENT" and e.detail["agent"] == alias)
    assert cm, "agent not called"
    s = _first(evs, lambda e: e.kind == "PATCH" and e.detail["status"] == "SUSPENDED")
    assert s is None or cm.t <= s.t, f"suspension before the contract check: {J.describe(evs)}"


@then('credential "{c}" of {p:w} was suspended, read and then revoked, in that order')
def suspend_read_revoke(ctx, c, p):
    evs = [e for e in U.events(ctx, _p(ctx, p)) if e.detail.get("cred") == c]
    kinds = [(e.kind, e.detail.get("status")) for e in evs]
    s = next(i for i, k in enumerate(kinds) if k == ("PATCH", "SUSPENDED"))
    r = next(i for i, k in enumerate(kinds) if k == ("PATCH", "REVOKED"))
    g = [i for i, k in enumerate(kinds) if k[0] == "GET_CRED" and s < i < r]
    assert g, f"no read of {c} between its suspension and its revocation: {kinds}"


@then('the status of each credential of {p:w} was read just before its revocation')
def read_before_revoke(ctx, p):
    evs = U.events(ctx, _p(ctx, p))
    for i, e in enumerate(evs):
        if e.kind == "PATCH" and e.detail["status"] == "REVOKED":
            before = [x for x in evs[:i] if x.kind == "GET_CRED" and x.detail["cred"] == e.detail["cred"]]
            assert before, f"no read of {e.detail['cred']} before its revocation"


@then('the credential list of {p:w} was read with status "{status}" {n:d} times')
@then('the credential list of {p:w} was read with status "{status}" {n:d} time')
def list_reads(ctx, p, status, n):
    evs = [e for e in _evs(ctx, p, "LIST") if e.detail["status"] == status]
    assert len(evs) == n, f"{len(evs)} reads of the {status} list, expected {n}: {J.describe(evs)}"


@then("every credential list of {p:w} was read with pageSize 100")
def list_pagesize(ctx, p):
    evs = _evs(ctx, p, "LIST")
    assert evs, "no credential list read"
    bad = [e for e in evs if e.detail["pageSize"] != "100"]
    assert not bad, f"list reads without pageSize 100: {J.describe(bad)}"


@then("the VALID list of {p:w} was read before the SUSPENDED list")
def valid_before_suspended(ctx, p):
    evs = _evs(ctx, p, "LIST")
    v = _first(evs, lambda e: e.detail["status"] == "VALID")
    s = _first(evs, lambda e: e.detail["status"] == "SUSPENDED")
    assert v and s and v.t <= s.t, f"list reads: {J.describe(evs)}"


@then("the credential list of {p:w} was read for each status VALID, SUSPENDED, REVOKED and EXPIRED with the same exchanged token")
def lists_same_token(ctx, p):
    evs = _evs(ctx, p, "LIST")
    by = {}
    for e in evs:
        by.setdefault(e.detail["status"], e)
    assert set(by) >= set(("VALID", "SUSPENDED", "REVOKED", "EXPIRED")), f"lists read: {sorted(by)}"
    toks = {auth.bearer_of(by[s].req.get("headers")) for s in ("VALID", "SUSPENDED", "REVOKED", "EXPIRED")}
    assert len(toks) == 1 and None not in toks, "the four list reads do not carry the same token (A40, D150)"
    _assert_exchanged(ctx, toks.pop())


def _assert_exchanged(ctx, tok, user=None):
    user = user or ctx.user
    assert tok, "no bearer token"
    mine = auth.token(user)
    assert tok != mine, "the operator's own token was forwarded"
    cl = auth.claims(tok)
    assert cl.get("sub") == auth.subject(user), f"subject {cl.get('sub')} is not the operator {auth.subject(user)}"
    assert "identity-provider" in auth.audiences(cl), f"audience {cl.get('aud')} lacks identity-provider"


@then("each PATCH for {p:w} carries the reason of its attempt")
def patch_reasons(ctx, p):
    ids = {a["id"] for a in ctx.attempts.get(f"{p}#all", {"list": []})["list"]}
    for e in _evs(ctx, p, "PATCH"):
        st, reason = e.detail["status"], e.detail["reason"] or ""
        m = re.fullmatch(r"Off-boarding attempt (" + UUID_RE + r"): (suspended after the Offboarding mark|revoked)", reason)
        assert m, f"PATCH {st} reason {reason!r}"
        assert (st == "SUSPENDED") == (m.group(2) != "revoked"), f"reason {reason!r} for {st}"
        if ids:
            assert m.group(1) in ids, f"reason names attempt {m.group(1)}, not one of {ids}"


@then("the credential calls for {p:w} carry a token exchanged from mine")
def cred_tokens(ctx, p):
    evs = [e for e in U.events(ctx, _p(ctx, p)) if e.kind in ("LIST", "PATCH")]
    assert evs, "no credential calls"
    for e in evs:
        _assert_exchanged(ctx, auth.bearer_of(e.req.get("headers")))


@then('the credential calls for {p:w} carry a token exchanged from the token of "{user}"')
def cred_tokens_user(ctx, p, user):
    evs = [e for e in U.events(ctx, _p(ctx, p)) if e.kind in ("LIST", "PATCH")]
    assert evs, "no credential calls"
    for e in evs:
        _assert_exchanged(ctx, auth.bearer_of(e.req.get("headers")), user)


def _service_token(e, scope, user):
    tok = auth.bearer_of(e.req.get("headers"))
    assert tok, f"{e} carries no bearer token"
    cl = auth.claims(tok)
    assert scope in auth.scopes(cl), f"{e} token scopes {auth.scopes(cl)} lack {scope}"
    assert cl.get("sub") != auth.subject(user), f"{e} carries a token of the operator"
    assert tok != auth.token(user), f"{e} forwards the operator's token"


@then('the status changes for {p:w} carry a service token with scope "{scope}"')
def status_token(ctx, p, scope):
    evs = _evs(ctx, p, "PUT_STATUS")
    assert evs, "no status change"
    for e in evs:
        _service_token(e, scope, ctx.user)


@then('the participant reads for {p:w} carry a service token with scope "{scope}"')
def read_token(ctx, p, scope):
    evs = _evs(ctx, p, "READ_P") + _evs(ctx, p, "READ_STATUS")
    assert evs, "no participant read"
    for e in evs:
        _service_token(e, scope, ctx.user)


@then('the Onboarding read for {p:w} carries a service token with scope "{scope}"')
def onb_token(ctx, p, scope):
    evs = _evs(ctx, p, "ONBOARDING")
    assert evs, "Onboarding was not called"
    for e in evs:
        _service_token(e, scope, ctx.user)


@then('the Catalogue call for {p:w} carries a service token with scope "{scope}"')
def cat_token(ctx, p, scope):
    evs = _evs(ctx, p, "CATALOGUE")
    assert evs, "the Catalogue was not called"
    for e in evs:
        _service_token(e, scope, ctx.user)


@then('the Users and Roles calls for {p:w} carry the service token with scope "{scope}" and my user id in X-Simpl-Operator-Id')
def ur_token(ctx, p, scope):
    evs = _evs(ctx, p, "UR_GET") + _evs(ctx, p, "UR_PUT")
    assert evs, "Users and Roles was not called"
    for e in evs:
        _service_token(e, scope, ctx.user)
        assert e.header("X-Simpl-Operator-Id") == auth.subject(ctx.user), \
            f"{e} X-Simpl-Operator-Id is {e.header('X-Simpl-Operator-Id')!r}"


@then("the calls to the Contract Managers of {p:w} carry no Authorization header")
def cm_no_auth(ctx, p):
    evs = _evs(ctx, p, "AGENT")
    assert evs, "no agent call"
    for e in evs:
        assert e.header("Authorization") is None, f"{e} carries an Authorization header"


@then('updateUserById was called for the Tier 1 users "{names}" of {p:w}')
def ur_put_for(ctx, names, p):
    got = {e.detail["user"] for e in _evs(ctx, p, "UR_PUT")}
    want = {n.strip() for n in names.split(",")}
    assert want <= got, f"updateUserById for {sorted(got)}, expected {sorted(want)}"


@then('updateUserById was not called for the Tier 1 user "{name}" of {p:w}')
def ur_put_not_for(ctx, name, p):
    assert name not in {e.detail["user"] for e in _evs(ctx, p, "UR_PUT")}


@then('getUserById was called for the Tier 1 user "{name}" of {p:w}')
def ur_get_for(ctx, name, p):
    assert name in {e.detail["user"] for e in _evs(ctx, p, "UR_GET")}, f"calls: {_show(ctx, p)}"


@then("no updateUserById call was made for {p:w}")
def no_ur_put(ctx, p):
    evs = _evs(ctx, p, "UR_PUT")
    assert not evs, f"updateUserById calls: {J.describe(evs)}"


@then("no Users and Roles call was made for {p:w}")
def no_ur(ctx, p):
    evs = [e for e in U.events(ctx, _p(ctx, p)) if e.kind.startswith("UR_")]
    assert not evs, f"Users and Roles calls: {J.describe(evs)}"


@then("Onboarding was not called for {p:w}")
def no_onb(ctx, p):
    assert not _evs(ctx, p, "ONBOARDING")


@then("Onboarding was called for {p:w}")
def onb_called(ctx, p):
    assert _evs(ctx, p, "ONBOARDING"), f"calls: {_show(ctx, p)}"


@then("no searchUsers call was made")
def no_search(ctx):
    reqs = [r for r in ctx.stubs.find({"method": "GET", "urlPathPattern": re.escape(C.USERSROLES_BASE) + "(/tier1/v2|/v1)?/users"})
            if int(r.get("loggedDate") or 0) > ctx.marks["stubs"]]
    assert not reqs, f"searchUsers called {len(reqs)} times"


@then("no DELETE was sent to Users and Roles for {p:w}")
def no_delete(ctx, p):
    assert not _evs(ctx, p, "UR_DELETE")


@then('the update of the Tier 1 user "{name}" of {p:w} is the user as read with enabled false')
def ur_body(ctx, name, p):
    puts = [e for e in _evs(ctx, p, "UR_PUT") if e.detail["user"] == name]
    gets = [e for e in _evs(ctx, p, "UR_GET") if e.detail["user"] == name]
    assert puts and gets, f"calls: {_show(ctx, p)}"
    body = puts[-1].detail["body"] or {}
    from offb.model import user_json
    u = _p(ctx, p).user(name)
    want = dict(user_json(u, True), enabled=False)
    for k in ("username", "firstName", "lastName", "email", "roles"):
        assert body.get(k) == want[k], f"{k} is {body.get(k)!r}, expected {want[k]!r}"
    assert body.get("enabled") is False, f"enabled is {body.get('enabled')!r}"
    assert "password" not in body, "the update sends a password"


@then("every account update for {p:w} came before PUT status OFFBOARDED")
def accounts_before(ctx, p):
    offboarded_last(ctx, p)


@then("the status of {p:w} was set again by PUT OFFBOARDING within {s:d} seconds after a failed try")
def put_retry(ctx, p, s):
    evs = [e for e in _evs(ctx, p, "PUT_STATUS") if e.detail["status"] == "OFFBOARDING"]
    assert len(evs) >= 2, f"PUT OFFBOARDING sent {len(evs)} times"
    gap = evs[1].t - evs[0].t
    assert 1000 <= gap <= s * 1000, f"retry gap {gap} ms"


# ------------------------------------------------------------------------------------- stub state reads
def _stub_get(path):
    return requests.get(f"{C.STUBS_URL}{path}", headers={PROBE_HEADER: "read"}, timeout=10)


@then('the Identity Provider shows {p:w} with status "{status}"')
def idp_shows(ctx, p, status):
    r = _stub_get(f"{C.IDP_BASE}/participants/{_p(ctx, p).pid}")
    assert r.status_code == 200, f"stub read answered {r.status_code}"
    assert r.json()["status"] == status, f"the Identity Provider shows {r.json()['status']}, expected {status}"


@then('the read answers 200 with status "{status}"')
def idp_read_answer(ctx, status):
    r = ctx.notes["idp-read"]
    assert r.status_code == 200 and r.json()["status"] == status, f"{r.status_code} {r.text[:200]}"


@then('the Identity Provider shows the credential "{c}" of {p:w} with status "{status}"')
def cred_shows(ctx, c, p, status):
    part = _p(ctx, p)
    r = _stub_get(f"{C.IDP_BASE}/credentials/{part.cred(c).cid}")
    # an override (found REVOKED) does not apply to this check: read the list instead
    lst = _stub_get(f"{C.IDP_BASE}/participants/{part.pid}/credentials?status={status}&pageSize=100")
    ids = [i["credentialId"] for i in lst.json()["items"]]
    assert part.cred(c).cid in ids, f"credential {c} is not listed {status} ({r.json().get('status')})"


@then("every credential of {p:w} that was VALID or SUSPENDED shows REVOKED at the Identity Provider")
def all_revoked(ctx, p):
    part = _p(ctx, p)
    lst = _stub_get(f"{C.IDP_BASE}/participants/{part.pid}/credentials?status=REVOKED&pageSize=100")
    ids = {i["credentialId"] for i in lst.json()["items"]}
    for c in part.creds:
        if c.status in ("VALID", "SUSPENDED"):
            assert c.cid in ids, f"credential {c.name} is not REVOKED"


@then('the credentials "{names}" of {p:w} keep their status')
def keep_status(ctx, names, p):
    part = _p(ctx, p)
    for n in names.split(","):
        c = part.cred(n.strip())
        cred_shows(ctx, c.name, p, c.status)
        no_patch_for(ctx, c.name, p)


@then('the Tier 1 user "{name}" of {p:w} is {state:w} at Users and Roles')
def user_state(ctx, name, p, state):
    part = _p(ctx, p)
    users = list(part.users) + list(getattr(part, "other_users", []))
    u = next(x for x in users if x.name == name)
    r = _stub_get(f"{C.USERSROLES_BASE}/users/{u.uid}")
    assert r.status_code == 200, f"user read answered {r.status_code}"
    assert r.json()["enabled"] is (state == "enabled"), f"{name} enabled={r.json()['enabled']}, expected {state}"


@then('the Tier 1 user "{name}" of {p:w} still has the roles R1 and R2 and the same names and e-mail')
def user_unchanged(ctx, name, p):
    ur_body(ctx, name, p)


# ------------------------------------------------------------------------------------------ notices
def _kmark(ctx):
    if ctx.kafka_mark is None:
        ctx.kafka_mark = ctx.notices.mark()
    return ctx.kafka_mark


@then("exactly one EmailNotification for {p:w} is published within {s:d} seconds")
def one_notice(ctx, p, s):
    msgs = ctx.notices.for_participant(_kmark(ctx), _p(ctx, p).pid, timeout=s, expect=1)
    assert msgs, f"no EmailNotification for {p} within {s} s"
    more = ctx.notices.for_participant(_kmark(ctx), _p(ctx, p).pid, timeout=4)
    ids = {_ref_id(m) for m in more}
    assert len(ids) == 1, f"notices for {p} carry attempt ids {ids}"
    assert len(more) == 1, f"{len(more)} EmailNotifications for {p}"
    ctx.notes[f"notice:{p}"] = more[0]


@then("at least one EmailNotification for {p:w} is published within {s:d} seconds, every copy with the same attempt id")
def notices_same_id(ctx, p, s):
    msgs = ctx.notices.for_participant(_kmark(ctx), _p(ctx, p).pid, timeout=s, expect=1)
    assert msgs, f"no EmailNotification for {p} within {s} s"
    more = ctx.notices.for_participant(_kmark(ctx), _p(ctx, p).pid, timeout=4)
    ids = {_ref_id(m) for m in more}
    assert len(ids) == 1, f"copies carry attempt ids {ids}"
    ctx.notes[f"notice:{p}"] = more[0]


@then("no EmailNotification for {p:w} is published within {s:d} seconds")
def no_notice(ctx, p, s):
    msgs = ctx.notices.for_participant(_kmark(ctx), _p(ctx, p).pid, timeout=s)
    assert not msgs, f"{len(msgs)} EmailNotifications for {p}: {[m['value'] for m in msgs][:2]}"


def _ref_id(m):
    mm = re.search(r"Reference: (" + UUID_RE + r")", (m["value"] or {}).get("message", ""))
    return mm.group(1) if mm else None


@then("the EmailNotification for {p:w} carries the id of the attempt")
def notice_id(ctx, p):
    m = ctx.notes[f"notice:{p}"]
    assert _ref_id(m) == U.last_attempt(ctx, p)["id"], f"reference {_ref_id(m)} vs {U.last_attempt(ctx, p)['id']}"


@then('the EmailNotification for {p:w} carries the id of the attempt "{label}"')
def notice_id_label(ctx, p, label):
    assert _ref_id(ctx.notes[f"notice:{p}"]) == ctx.notes[label]["id"]


@then("the EmailNotification for {p:w} is addressed to its applicantEmail without cc")
def notice_to(ctx, p):
    v = ctx.notes[f"notice:{p}"]["value"]
    assert v["to"] == _p(ctx, p).email and v["channel"] == "email", v
    assert "cc" not in v or not v["cc"], f"cc is {v.get('cc')}"


@then("the EmailNotification for {p:w} is the plain published message without a CloudEvents envelope")
def notice_plain(ctx, p):
    m = ctx.notes[f"notice:{p}"]
    v = m["value"]
    assert set(v) <= {"channel", "message", "to", "cc", "subject"}, f"members {sorted(v)}"
    assert {"channel", "message", "to", "subject"} <= set(v)
    assert "specversion" not in v and "data" not in v
    assert not [h for h in m["headers"] if h.startswith("ce_")], f"CloudEvents headers {list(m['headers'])}"


def _expected_paragraphs(p, attempt):
    with open(os.path.join(C.FIXTURES, "email-texts.json"), encoding="utf-8") as fh:
        t = json.load(fh)
    finished = _parse_ts(attempt["finishedAt"]).astimezone(ZoneInfo(C.TIME_ZONE))
    values = {"organization": p.organization, "dataSpaceName": C.DATA_SPACE_NAME,
              "governanceAuthorityName": C.AUTHORITY_NAME, "governanceAuthorityContact": C.AUTHORITY_CONTACT,
              "participantId": p.pid, "offboardingId": attempt["id"],
              "offboardedAt": f"{finished.day} {finished.strftime('%B %Y')}"}

    def fill(s):
        return re.sub(r"\{(\w+)\}", lambda mm: values[mm.group(1)], s)
    subject = fill(t["offb.email.subject"])
    paras = [fill(t[f"offb.email.body.{k}"]) for k in ("greeting", "what", "effects", "final", "contact", "reference")]
    return subject, paras


@then("the EmailNotification for {p:w} has the rendered offb.email subject and body with the reference line last")
def notice_text(ctx, p):
    part = _p(ctx, p)
    v = ctx.notes[f"notice:{p}"]["value"]
    subject, paras = _expected_paragraphs(part, U.last_attempt(ctx, p))
    assert v["subject"] == subject, f"subject {v['subject']!r}, expected {subject!r}"
    assert v["message"].split() == " ".join(paras).split(), \
        f"message words differ:\n{v['message']}\n---expected---\n" + "\n\n".join(paras)
    blocks = [b for b in re.split(r"\n\s*\n", v["message"].strip()) if b.strip()]
    assert blocks[-1].split() == paras[-1].split(), f"last paragraph is {blocks[-1]!r}"
    assert "{" not in v["message"] and "{" not in v["subject"], "a placeholder is left unfilled"


@then('the EmailNotification for {p:w} names the date "{date}" and not "{other}"')
def notice_date(ctx, p, date, other):
    msg = ctx.notes[f"notice:{p}"]["value"]["message"]
    assert date in msg, f"{date!r} not in the message"
    assert other not in msg, f"{other!r} in the message"


@then("the subject and message of the EmailNotification for {p:w} hold no carriage return or line feed from the organization")
def notice_no_crlf(ctx, p):
    m = ctx.notes[f"notice:{p}"]
    v = m["value"]
    assert "\r" not in v["subject"] and "\n" not in v["subject"], f"subject {v['subject']!r}"
    for text in (v["subject"], v["message"]):
        for m in re.finditer(r"ACME Corp([\s\S]{0,4})Bcc:", text):
            assert "\r" not in m.group(1) and "\n" not in m.group(1), f"line break kept inside the organization: {m.group(0)!r}"
    for line in re.split(r"\r\n|\r|\n", v["message"]):
        assert not line.lstrip().lower().startswith("bcc:"), f"a line starts with Bcc: {line!r}"
    assert set(v) <= {"channel", "message", "to", "cc", "subject"} and not v.get("cc"), f"extra members {v}"
    assert not [h for h in m["headers"] if h.lower() in ("bcc", "cc", "to")], f"headers {m['headers']}"


@then('the EmailNotification for {p:w} carries the Kafka header "{name}" as a UUID')
def notice_header_uuid(ctx, p, name):
    h = ctx.notes[f"notice:{p}"]["headers"]
    assert re.fullmatch(UUID_RE, h.get(name, "")), f"header {name} is {h.get(name)!r}; headers {list(h)}"


@then('the EmailNotification for {p:w} carries the Kafka header "{name}" with the value "{value}"')
def notice_header_value(ctx, p, name, value):
    h = ctx.notes[f"notice:{p}"]["headers"]
    assert h.get(name) == U.resolve(ctx, value), f"header {name} is {h.get(name)!r}"


@then('the EmailNotification for {p:w} carries the Kafka header "{name}" as a valid correlation id')
def notice_header_corr(ctx, p, name):
    h = ctx.notes[f"notice:{p}"]["headers"]
    v = h.get(name, "")
    assert re.fullmatch(r"[A-Za-z0-9-]{1,64}", v), f"header {name} is {v!r}; headers {list(h)}"


@then('the EmailNotification for {p:w} carries a valid traceparent header')
def notice_traceparent(ctx, p):
    h = ctx.notes[f"notice:{p}"]["headers"]
    tp = h.get("traceparent", "")
    assert re.fullmatch(r"[0-9a-f]{2}-[0-9a-f]{32}-[0-9a-f]{16}-[0-9a-f]{2}", tp), f"traceparent {tp!r}"


# ------------------------------------------------------------------------------- correlation, tracing
@then('every call of the Offboarding service to the Identity Provider for {p:w} carries the header "{name}" with the value "{value}"')
def idp_header(ctx, p, name, value):
    evs = [e for e in U.events(ctx, _p(ctx, p)) if e.kind in ("READ_P", "READ_STATUS", "PUT_STATUS", "LIST", "PATCH", "GET_CRED")]
    assert evs, "no Identity Provider call"
    want = U.resolve(ctx, value)
    for e in evs:
        assert e.header(name) == want, f"{e} carries {name}={e.header(name)!r}"


@then('every call of the Offboarding service to the Identity Provider for {p:w} carries a traceparent with the trace id "{trace}"')
def idp_traceparent(ctx, p, trace):
    evs = [e for e in U.events(ctx, _p(ctx, p)) if e.kind in ("READ_P", "PUT_STATUS", "LIST", "PATCH")]
    assert evs, "no Identity Provider call"
    for e in evs:
        tp = e.header("traceparent") or ""
        assert tp.split("-")[1:2] == [trace], f"{e} traceparent {tp!r}"


# ----------------------------------------------------------------------------------------------- logs
def _container(ctx):
    if ctx.backend == C.API_URL:
        return C.BACKEND_CONTAINER
    port = ctx.backend.rsplit(":", 1)[-1].split("/")[0]
    return infra.container_for_port(port)


def _logs(ctx, container=None):
    time.sleep(1.5)
    return infra.logs_since(container or _container(ctx), ctx.started - 60)   # clock skew margin; lines are filtered by id


@then("a structured log line carries my correlation id, the participant id of {p:w} and the status {code:d}")
def log_refusal(ctx, p, code):
    corr = ctx.extra_headers.get("X-Correlation-Id") or ctx.resp.headers.get("X-Correlation-Id")
    assert corr, "no correlation id sent or returned"
    lines = [l for l in _logs(ctx) if corr in list(map(str, infra.find_key(l, "correlationId")))]
    assert lines, f"no structured log line with correlationId {corr}"
    pid = _p(ctx, p).pid
    hit = [l for l in lines if pid in json.dumps(l) and (code in list(infra.values(l)) or str(code) in map(str, infra.values(l)))]
    assert hit, f"no log line with correlationId {corr} names {pid} and {code}: {json.dumps(lines)[:600]}"
    ctx.notes["logline"] = hit[0]


@then('the log line carries the user id of "{user}"')
def log_user(ctx, user):
    assert auth.subject(user) in json.dumps(ctx.notes["logline"]), "the log line lacks the caller's user id"


@then("a structured log line with a correlation id is written for the call")
def log_any_corr(ctx):
    corr = ctx.resp.headers.get("X-Correlation-Id") or ctx.extra_headers.get("X-Correlation-Id")
    assert corr, "the answer carries no X-Correlation-Id"
    lines = [l for l in _logs(ctx) if corr in list(map(str, infra.find_key(l, "correlationId")))]
    assert lines, f"no structured log line with correlationId {corr}"


def _all_backend_logs(ctx):
    """Jobs (recovery, relay) may run on any instance that shares the store, so read both backends."""
    time.sleep(1.5)
    lines = []
    names = [C.BACKEND_CONTAINER]
    try:
        names.append(infra.lock_ttl_container())
    except Exception:  # noqa: BLE001  the second backend is optional for this check
        pass
    for name in dict.fromkeys(names):
        lines += infra.logs_since(name, ctx.started - 60)
    return lines


def _attempt_records(ctx, pid, container=None):
    out = []
    for l in (_logs(ctx, container) if container else _all_backend_logs(ctx)):
        for rec in infra.find_key(l, "offboarding"):
            if isinstance(rec, dict) and pid in json.dumps(rec):
                out.append((l, rec))
    return out


@then("no attempt record of {p:w} is logged")
def no_record(ctx, p):
    recs = _attempt_records(ctx, _p(ctx, p).pid)
    assert not recs, f"attempt records of {p} logged: {json.dumps(recs[0][1])[:400]}"


@then("the attempt record of the last attempt of {p:w} is logged as a nested object under \"offboarding\"")
def nested_record(ctx, p):
    a = U.last_attempt(ctx, p)
    recs = [r for _l, r in _attempt_records(ctx, _p(ctx, p).pid) if r.get("id") == a["id"]]
    assert recs, f"no log line with an object 'offboarding' whose id is {a['id']}"
    rec = recs[-1]
    for k in ("requestedBy", "requestedAt", "finishedAt", "reason", "result", "checks", "revokedCredentials",
              "failedRevocations", "disabledAccounts", "failedAccounts"):
        assert k in rec, f"the logged record lacks {k}: {sorted(rec)}"
        assert not isinstance(rec[k], str) or k in ("requestedBy", "requestedAt", "finishedAt", "reason", "result"), k
    assert isinstance(rec["checks"], list), "checks is not a JSON array in the log line"
    assert rec["result"] == a["result"] and rec["reason"] == a["reason"]


@then("neither the log lines nor the record of {p:w} hold its e-mail address or a bearer token")
def no_pii(ctx, p):
    part = _p(ctx, p)
    text = json.dumps(_logs(ctx))
    assert part.email not in text, "the applicantEmail is in the logs"
    assert auth.token(ctx.user)[:40] not in text, "a bearer token is in the logs"
    assert not re.search(r"eyJ[A-Za-z0-9_-]{10,}\.eyJ", text), "a JWT is in the logs"
    body = json.dumps(_body(ctx))
    assert part.email not in body, "the applicantEmail is in the record"


# -------------------------------------------------------------------------------------------- metrics
@then("the refused-call counter for {op:w} and status {status:d} has grown by at least 1")
def counter_grew(ctx, op, status):
    time.sleep(1)
    now = infra.metric_sum(infra.metrics(), "offboarding_refused_requests_total", operation=op, status=status)
    assert now >= ctx.notes["counter"] + 1, f"counter {ctx.notes['counter']} -> {now}"


@then('the management port exposes the metric "{name}" with the label "{label}"')
def metric_present(ctx, name, label):
    samples = infra.metrics()
    hits = [s for s in samples if (s[0] == name or s[0].startswith(name + "_")) and label in s[1]]
    assert hits, f"no metric {name} with label {label}; names: {sorted({s[0] for s in samples})[:40]}"


@then('the management path "{path}" answers 200')
def mgmt_ok(ctx, path):
    r = requests.get(f"{C.MANAGEMENT_URL}{path}", timeout=10)
    assert r.status_code == 200, f"{path} answered {r.status_code}"


# ----------------------------------------------------------------------------------------- background
@then("the background off-boarding of {p:w} answers {code:d} with result \"{result}\"")
def bg_result(ctx, p, code, result):
    box = ctx.notes[f"bg:{p}"]
    box["thread"].join(150)
    assert "error" not in box, f"background call failed: {box.get('error')}"
    r = box["resp"]
    assert r.status_code == code, f"background answered {r.status_code}: {r.text[:300]}"
    assert r.json()["result"] == result, f"background result {r.json()['result']}"
    U.record_attempt(ctx, _p(ctx, p), r)


@then("the background off-boarding of {p:w} answers {code:d}")
def bg_code(ctx, p, code):
    box = ctx.notes[f"bg:{p}"]
    box["thread"].join(150)
    assert "error" not in box, f"background call failed: {box.get('error')}"
    assert box["resp"].status_code == code, f"background answered {box['resp'].status_code}: {box['resp'].text[:300]}"
    U.record_attempt(ctx, _p(ctx, p), box["resp"])


@then("the background off-boarding of {p:w} ends without an answer or with an answer")
def bg_any(ctx, p):
    ctx.notes[f"bg:{p}"]["thread"].join(150)


@then("exactly one of the two answers is 201 and the other is 409 with problem type \"resourceInUse\"")
def pair(ctx):
    res = ctx.notes["pair"]
    codes = sorted(r.status_code for r in res.values())
    assert codes == [201, 409], f"answers {codes}: {[r.text[:200] for r in res.values()]}"
    loser = next(r for r in res.values() if r.status_code == 409)
    U.problem_check(loser, 409, "resourceInUse")
    winner = next(r for r in res.values() if r.status_code == 201)
    ctx.resp, ctx.body = winner, winner.json()


# ------------------------------------------------------------------------------------------ database
@then("the database role of the service may not update or delete the entries that hold the last attempt of {p:w}")
def db_grants_by_content(ctx, p):
    """The table names belong to the code writer (E104, D114): find the tables whose rows hold the unique reason
    of this attempt (the start entry) or its id together with its result (the end entry). The outbox holds the id
    but neither the reason nor the result, and may be updated (build profile)."""
    a = U.last_attempt(ctx, p)
    tables = infra.psql("SELECT quote_ident(table_schema)||'.'||quote_ident(table_name) FROM information_schema.tables "
                        "WHERE table_type='BASE TABLE' AND table_schema NOT IN ('pg_catalog','information_schema')"
                        ).stdout.split()
    hits = []
    for t in tables:
        reason = a["reason"].replace("'", "''")
        sql = (f"SELECT count(*) FROM {t} x WHERE x::text LIKE '%{reason}%' "
               f"OR (x::text LIKE '%{a['id']}%' AND x::text LIKE '%{a['result']}%')")
        r = infra.psql(sql, check=False)
        if r.returncode == 0 and r.stdout.strip() not in ("", "0"):
            hits.append(t)
    assert hits, f"no table holds the attempt {a['id']}"
    for t in hits:
        for priv, fn in (("UPDATE", "has_any_column_privilege"), ("DELETE", "has_table_privilege")):
            r = infra.psql(f"SELECT {fn}('{C.POSTGRES_APP_ROLE}', '{t}', '{priv}')").stdout.strip()
            assert r == "f", f"role {C.POSTGRES_APP_ROLE} has {priv} on {t}, which holds attempt entries"


def _db_grants_by_name(ctx):  # replaced by db_grants_by_content (SR-02)
    sql = ("SELECT table_name, privilege_type FROM information_schema.role_table_grants "
           f"WHERE grantee = '{C.POSTGRES_APP_ROLE}' AND table_name LIKE '%attempt%'")
    out = infra.psql(sql).stdout.strip().splitlines()
    tables = infra.psql("SELECT table_name FROM information_schema.tables WHERE table_schema NOT IN "
                        "('pg_catalog','information_schema') AND table_name LIKE '%attempt%'").stdout.split()
    assert tables, "no table with 'attempt' in its name"
    for t in tables:
        for priv in ("UPDATE", "DELETE"):
            r = infra.psql(f"SELECT has_table_privilege('{C.POSTGRES_APP_ROLE}', '{t}', '{priv}')").stdout.strip()
            assert r == "f", f"role {C.POSTGRES_APP_ROLE} has {priv} on {t} ({out})"


# ------------------------------------------------------------------------------------------- timing
@then("the call ended within {s:d} seconds")
def call_within(ctx, s):
    assert ctx.resp.elapsed_s <= s, f"took {ctx.resp.elapsed_s:.1f} s"


@then("the backend container exits within {s:d} seconds")
def exits_within(ctx, s):
    t0 = ctx.notes["term-at"]
    while time.time() - t0 <= s + 1:
        if not infra.container_running(C.BACKEND_CONTAINER):
            return
        time.sleep(0.5)
    raise AssertionError(f"the backend still runs {s} s after SIGTERM")


@then("the agent host of agent \"{alias}\" of {p:w} is not used again in this run")
def burn(ctx, alias, p):
    POOL.burn(_p(ctx, p).agent(alias).host)


# ------------------------------------------------------------------------------------------ added steps
@then('an attempt record of {p:w} with result "{result}" and recovered true is logged')
def recovered_record(ctx, p, result):
    deadline = time.time() + 30
    recs = []
    while time.time() < deadline:
        recs = [r for _l, r in _attempt_records(ctx, _p(ctx, p).pid)
                if r.get("result") == result and r.get("recovered") is True]
        if recs:
            return
        time.sleep(2)
    raise AssertionError(f"no logged attempt record of {p} with result {result} and recovered true")


@then("the attempt of {p:w} has an end entry within {s:d} seconds")
def end_entry(ctx, p, s):
    box = ctx.notes[f"bg:{p}"]
    r = box.get("resp")
    if r is not None and r.status_code == 201:
        U.record_attempt(ctx, _p(ctx, p), r)
        got = U.call(ctx, "GET", f"/v1/participants/{_p(ctx, p).pid}/offboardings/{r.json()['id']}", store=False)
        assert got.status_code == 200, f"the attempt answered 201 but reads {got.status_code}"
        return
    deadline = time.time() + s
    while time.time() < deadline:
        if _attempt_records(ctx, _p(ctx, p).pid):
            return
        time.sleep(3)
    raise AssertionError(f"the cut-off attempt of {p} got no end entry within {s} s")


@then("exactly one attempt record of {p:w} is logged")
def one_record(ctx, p):
    ids = {r.get("id") for _l, r in _attempt_records(ctx, _p(ctx, p).pid)}
    assert len(ids) == 1, f"attempt records of {p} logged for ids {ids}"


@then('the last attempt of {p:w} reads notification "{value}" within {s:d} seconds')
def poll_notification(ctx, p, value, s):
    a = U.last_attempt(ctx, p)
    deadline = time.time() + s
    got = None
    while time.time() < deadline:
        r = U.call(ctx, "GET", f"/v1/participants/{_p(ctx, p).pid}/offboardings/{a['id']}", store=False)
        if r.status_code == 200:
            got = r.json().get("notification")
            if got == value:
                return
        time.sleep(1)
    raise AssertionError(f"notification is {got!r} after {s} s, expected {value}")
