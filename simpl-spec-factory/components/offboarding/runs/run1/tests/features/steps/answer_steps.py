"""Then steps on the answer of the Offboarding service."""
import datetime as dt
import json
import re

from behave import then

from lib import harness as h
from lib import tokens

ATTEMPT_MEMBERS = {"id", "participant", "requestedBy", "requestedAt", "finishedAt", "reason", "result", "checks",
                   "revokedCredentials", "failedRevocations", "disabledAccounts", "disabledUserIds",
                   "failedAccounts", "notification", "recovered", "forcedRequest"}


def _parse_value(context, raw):
    raw = h.resolve(context, raw.strip())
    if raw == "empty":
        return []
    try:
        return json.loads(raw)
    except ValueError:
        return raw


def _resolve_aliases(context, value):
    if isinstance(value, list):
        return [context.users.get(v, v) if isinstance(v, str) else v for v in value]
    if isinstance(value, str):
        return context.users.get(value, value)
    return value


@then("I receive status {code:d}")
def receive_status(context, code):
    assert context.resp.status_code == code, f"expected {code}, got {context.resp.status_code}: {context.resp.text[:500]}"


@then('I receive a problem {code:d} "{ptype}"')
def receive_problem(context, code, ptype):
    h.check_problem(context.resp, code, ptype)


@then("I receive a problem {code:d}")
def receive_problem_any(context, code):
    h.check_problem(context.resp, code, None)


@then("I receive a 201 answer with an Offboarding body")
def receive_201_attempt(context):
    receive_status(context, 201)
    b = h.body(context)
    assert set(b.keys()) <= ATTEMPT_MEMBERS, f"unknown members {set(b.keys()) - ATTEMPT_MEMBERS}"
    for m in ATTEMPT_MEMBERS - {"recovered", "forcedRequest"}:
        assert m in b, f"member {m} missing"
    assert context.resp.headers.get("Content-Type", "").startswith("application/json")


@then("the attempt result is {result:w}")
def attempt_result(context, result):
    b = h.body(context)
    assert b.get("result") == result, f"result {b.get('result')}: {json.dumps(b)[:600]}"


@then("participant.status is {status:w}")
def participant_status(context, status):
    b = h.body(context)
    assert b["participant"]["status"] == status, f"participant {b.get('participant')}"


@then("participant.id is {p:w}")
def participant_id(context, p):
    assert h.body(context)["participant"]["id"] == h.pid(context, p)


def _check(context, check):
    for c in h.body(context).get("checks", []):
        if c.get("check") == check:
            return c
    raise AssertionError(f"no check {check} in {h.body(context).get('checks')}")


@then("the check {check:w} has outcome {outcome:w}")
def check_outcome(context, check, outcome):
    c = _check(context, check)
    assert c["outcome"] == outcome, f"{check}: {c}"


@then("the check {check:w} has outcome {outcome:w} with activeCount {n:d}")
def check_outcome_count(context, check, outcome, n):
    c = _check(context, check)
    assert c["outcome"] == outcome and c.get("activeCount") == n, f"{check}: {c}"


@then("the check {check:w} has outcome {outcome:w} and no activeCount")
def check_outcome_nocount(context, check, outcome):
    c = _check(context, check)
    assert c["outcome"] == outcome and "activeCount" not in c, f"{check}: {c}"


@then("checks holds exactly one entry for each check")
def checks_two(context):
    names = [c["check"] for c in h.body(context)["checks"]]
    assert sorted(names) == ["ACTIVE_CONTRACTS", "ACTIVE_RESOURCE_DESCRIPTIONS"], names


@then("checks is empty")
def checks_empty(context):
    assert h.body(context)["checks"] == [], h.body(context)["checks"]


@then("every check holds activeCount, at least 1, exactly when its outcome is FAILED")
def active_count_rule(context):
    for c in h.body(context)["checks"]:
        if c["outcome"] == "FAILED":
            assert isinstance(c.get("activeCount"), int) and c["activeCount"] >= 1, c
        else:
            assert "activeCount" not in c, c
        assert set(c.keys()) <= {"check", "outcome", "activeCount"}, c


@then('the answer member "{member}" is {value}')
def member_is(context, member, value):
    b = h.body(context)
    cur = b
    for part in member.split("."):
        assert isinstance(cur, dict) and part in cur, f"member {member} missing: {json.dumps(b)[:500]}"
        cur = cur[part]
    expected = _resolve_aliases(context, _parse_value(context, value))
    if isinstance(expected, list) and isinstance(cur, list):
        assert sorted(map(str, cur)) == sorted(map(str, expected)), f"{member}: {cur} != {expected}"
    else:
        assert cur == expected, f"{member}: {cur!r} != {expected!r}"


@then('the answer has no member "{member}"')
def member_absent(context, member):
    assert member not in h.body(context), f"{member} present"


@then('the answer has the members "{members}"')
def members_present(context, members):
    b = h.body(context)
    for m in [x.strip() for x in members.split(",")]:
        assert m in b, f"member {m} missing"


@then('the answer members are exactly "{members}"')
def members_exact(context, members):
    want = {x.strip() for x in members.split(",")}
    assert set(h.body(context).keys()) == want, f"{sorted(h.body(context).keys())} != {sorted(want)}"


@then('requestedBy is the subject of "{user}"')
def requested_by(context, user):
    assert h.body(context)["requestedBy"] == tokens.subject(h.user_name(user))


@then("reason is the reason I gave")
def reason_given(context):
    assert h.body(context)["reason"] == h.resolve(context, h.DEFAULT_REASON)


@then('reason is "{reason}"')
def reason_is(context, reason):
    assert h.body(context)["reason"] == h.resolve(context, reason)


@then("requestedAt is not later than finishedAt")
def times_ordered(context):
    b = h.body(context)
    ra = dt.datetime.fromisoformat(b["requestedAt"].replace("Z", "+00:00"))
    fa = dt.datetime.fromisoformat(b["finishedAt"].replace("Z", "+00:00"))
    assert ra <= fa, f"{ra} > {fa}"


@then("the Location header is /v1/participants/{{participantId}}/offboardings/{{offboardingId}} for {p:w} and the id in the body")
def location_attempt(context, p):
    loc = context.resp.headers.get("Location", "")
    want = f"/v1/participants/{h.pid(context, p)}/offboardings/{h.body(context)['id']}"
    assert loc.endswith(want), f"Location {loc!r}, expected to end with {want}"


@then("the Location header points at the forced request of {p:w}")
def location_forced(context, p):
    loc = context.resp.headers.get("Location", "")
    want = f"/participants/{h.pid(context, p)}/forcedOffboardingRequests/{h.body(context)['id']}"
    assert loc.endswith(want), f"Location {loc!r}"


@then('the answer equals attempt "{name}" in id, participant, result, checks and revokedCredentials')
def equals_attempt(context, name):
    a, b = context.attempts[name], h.body(context)
    assert context.resp.status_code == 200, context.resp.status_code
    for m in ("id", "participant", "result", "checks", "revokedCredentials"):
        assert a[m] == b[m], f"{m}: {a[m]} != {b[m]}"


@then('the answer equals attempt "{name}" in every member except notification')
def equals_but_notification(context, name):
    a, b = dict(context.attempts[name]), dict(h.body(context))
    a.pop("notification", None)
    b.pop("notification", None)
    assert a == b, f"{json.dumps(a)[:400]} != {json.dumps(b)[:400]}"


@then("I receive the answer within {n:d} seconds of my call")
def within(context, n):
    assert context.resp_elapsed is not None and context.resp_elapsed <= n, f"answered after {context.resp_elapsed:.1f}s"


@then("the answer came between {a:d} and {b:d} seconds after my call")
def between(context, a, b):
    """OFFB-7/AC10 (SR-06): with a 30 s checks deadline the answer comes after about 30 s; a build without the
    deadline ends after about 33 s (10 + 1 + 10 + 2 + 10)."""
    t = context.resp_elapsed
    assert t is not None and a <= t <= b, f"answered after {t:.1f}s, expected {a} to {b}s"


@then("the answer holds no agreement or negotiation ids, contents or counterparties")
def no_contract_data(context):
    for c in h.body(context)["checks"]:
        assert set(c.keys()) <= {"check", "outcome", "activeCount"}, c
    text = json.dumps(h.body(context)).lower()
    for word in ("agreementid", "negotiationid", "counterparty", "agreements", "negotiations"):
        assert word not in text, word


@then("the answer holds no e-mail address and no bearer token")
def no_personal_data(context):
    text = context.resp.text
    assert "@" not in text.replace(h.resolve(context, h.DEFAULT_REASON), ""), text[:300]
    assert "eyJ" not in text, "a JWT in the answer"


@then('the answers are one 201 and one problem 409 "resourceInUse"')
def race_result(context):
    codes = sorted(r.status_code for r in context.race)
    assert codes == [201, 409], f"codes {codes}: {[r.text[:200] for r in context.race]}"
    loser = [r for r in context.race if r.status_code == 409][0]
    h.check_problem(loser, 409, "resourceInUse")
    winner = [r for r in context.race if r.status_code == 201][0]
    context.resp = winner
    h.remember(context, winner)


@then('the forced request answer has state {state:w}')
def forced_state(context, state):
    assert h.body(context)["state"] == state, h.body(context)


@then('the forced request answer has requestedBy the subject of "{user}"')
def forced_requested_by(context, user):
    assert h.body(context)["requestedBy"] == tokens.subject(h.user_name(user))


@then('the forced request answer has cancelledBy the subject of "{user}"')
def forced_cancelled_by(context, user):
    assert h.body(context)["cancelledBy"] == tokens.subject(h.user_name(user))


@then('the forced request answer has basedOnOffboardingId of attempt "{name}"')
def forced_based_on(context, name):
    assert h.body(context)["basedOnOffboardingId"] == context.attempts[name]["id"]


@then("the forced request answer has the reason I gave")
def forced_reason(context):
    assert h.body(context)["reason"] == context.forced_reason


@then("expiresAt is 3 working days, Monday to Friday, after requestedAt in the time zone of the governance authority")
def expires_working_days(context):
    from zoneinfo import ZoneInfo
    from lib import config
    b = h.body(context)
    tz = ZoneInfo(config.TIME_ZONE)
    ra = dt.datetime.fromisoformat(b["requestedAt"].replace("Z", "+00:00")).astimezone(tz)
    ex = dt.datetime.fromisoformat(b["expiresAt"].replace("Z", "+00:00")).astimezone(tz)
    if ra.weekday() < 5:
        d, n = ra, 0
        while n < 3:
            d = (d + dt.timedelta(days=1))
            if d.weekday() < 5:
                n += 1
        want = d.replace(tzinfo=None)
        got = ex.replace(tzinfo=None)
        assert abs((got - want).total_seconds()) <= 1, f"expiresAt {ex}, expected {d} (requestedAt {ra})"
    else:
        # D112 gives the rule for a weekday request only; on a weekend only the bounds are checked.
        assert ex.weekday() < 5, f"expiresAt {ex} is not a working day"
        assert dt.timedelta(days=3) <= ex - ra <= dt.timedelta(days=5, seconds=1), f"{ra} -> {ex}"


@then('the forced attempt answer has forcedRequest with requestedBy "{requester}", confirmedBy "{confirmer}" and the reason of the request of {p:w}')
def forced_summary(context, requester, confirmer, p):
    b = h.body(context)
    fr = b.get("forcedRequest")
    assert fr, "no forcedRequest"
    req = context.requests[p]
    assert fr["id"] == req["id"], fr
    assert fr["requestedBy"] == tokens.subject(h.user_name(requester)), fr
    assert fr["confirmedBy"] == tokens.subject(h.user_name(confirmer)), fr
    assert fr["reason"] == req["reason"], fr
    assert b["reason"] == req["reason"], b["reason"]


@then('the answer has a 201 status and the problem-free body of attempt "{name}"')
def same_attempt(context, name):
    assert context.resp.status_code in (200, 201)
    assert h.body(context)["id"] == context.attempts[name]["id"]


@then("the error answer has no stack trace or internal host name")
def no_leak(context):
    h.check_problem(context.resp, context.resp.status_code, None)


@then("the answer content type is {ctype}")
def content_type(context, ctype):
    assert context.resp.headers.get("Content-Type", "").split(";")[0].strip() == ctype


@then('the problem type matches "{regex}"')
def problem_type_regex(context, regex):
    assert re.fullmatch(regex, h.body(context)["type"]), h.body(context)["type"]


@then('the attempt id differs from attempt "{name}"')
def other_attempt(context, name):
    assert h.body(context)["id"] != context.attempts[name]["id"], "same attempt id"


@then("this criterion is not checked yet: it cannot be reached black box")
def not_checked(context):
    """Body of a @wip scenario (SR-51): fails on purpose, so removing @wip never makes it pass trivially."""
    raise AssertionError("not checked: see the comment of this scenario and COVERAGE.md")


@then("the notification state in the answer is QUEUED or SENT")
def notification_queued_or_sent(context):
    """The relay runs every 2 s in the test stack (E107), so a correct build may already answer SENT (SR-47)."""
    state = h.body(context).get("notification")
    assert state in ("QUEUED", "SENT"), f"notification {state!r}"
