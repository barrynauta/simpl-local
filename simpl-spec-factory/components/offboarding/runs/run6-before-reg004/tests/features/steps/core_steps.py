import json
import re
import time

from behave import step

from support import api, auth, config, contracts, ops
from support.util import resolve, jwt_claims
from support.helpers import (DEFAULT_REASON, PROBLEM_PREFIX, token_of, op_of, sync_all, do, pid, offboard, member,
                             body_or_fail)

INSTANCE_RE = re.compile(r"^urn:uuid:[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")


# ------------------------------------------------------------------ identity
@step('I am "{user:Q}"')
def _(ctx, user):
    ctx.auth = ("user", user)


@step("I am not authenticated")
def _(ctx):
    ctx.auth = ("none",)


@step('I use a token of "{user:Q}" from the client "{client:Q}"')
def _(ctx, user, client):
    ctx.auth = ("raw", lambda: auth.token(user, client=client))


@step('I use a token of "{user:Q}" from the other issuer')
def _(ctx, user):
    ctx.auth = ("raw", lambda: auth.token(user, url=config.OTHER_ISSUER_TOKEN_URL))


@step('I use a token of "{user:Q}" with a changed signature')
def _(ctx, user):
    ctx.auth = ("raw", lambda: auth.tamper(auth.token(user)))


@step('I use a token of "{user:Q}" that expired 2 seconds ago')
def _(ctx, user):
    tok = auth.token(user, client=config.SHORT_TOKEN_CLIENT, cache=False)
    exp = jwt_claims(tok)["exp"]
    time.sleep(max(0, exp + 2.5 - time.time()))
    ctx.auth = ("raw", lambda: tok)


@step("the calls go to the lock-test backend")
def _(ctx):
    ctx.base = config.LOCK_TTL_API_URL + "/v1"
    ctx.log_container = ops.locktest_container()


@step("the calls go to the short-expiry backend")
def _(ctx):
    ctx.base = config.SHORT_EXPIRY_API_URL + "/v1"
    ctx.log_container = ops.locktest_container()


@step("the calls go to the backend whose store is down")
def _(ctx):
    ctx.base = config.STORE_DOWN_API_URL + "/v1"


# ------------------------------------------------------------------ raw requests
@step('I send "{method:Q}" to "{path:Q}"')
def _(ctx, method, path):
    do(ctx, method, path)


@step('I send "{method:Q}" to "{path:Q}" with JSON \'{body}\'')
def _(ctx, method, path, body):
    do(ctx, method, path, json_body=json.loads(resolve(ctx, body)))


@step('I send "{method:Q}" to "{path:Q}" with content type "{ct:Q}" and body \'{body}\'')
def _(ctx, method, path, ct, body):
    do(ctx, method, path, raw=resolve(ctx, body), content_type=ct)


@step('I send "{method:Q}" to "{path:Q}" with a body of {n:d} bytes of JSON')
def _(ctx, method, path, n):
    pad = "x" * max(0, n - len('{"reason": ""}'))  # exactly n bytes; n - 40 left the body under the limit (run 6 fix)
    do(ctx, method, path, raw='{"reason": "%s"}' % pad, content_type="application/json")


@step('I send "{method:Q}" to "{path:Q}" with the header "{h:Q}" set to "{v:Q}"')
def _(ctx, method, path, h, v):
    do(ctx, method, path, headers={h: v})


@step('I send "{method:Q}" to "{path:Q}" with the header "{h:Q}" set to "{v:Q}" and JSON \'{body}\'')
def _(ctx, method, path, h, v, body):
    do(ctx, method, path, headers={h: v}, json_body=json.loads(resolve(ctx, body)))


@step('I send "{method:Q}" to "{path:Q}" with an empty body and content type "{ct:Q}"')
def _(ctx, method, path, ct):
    do(ctx, method, path, raw="", content_type=ct)


# ------------------------------------------------------------------ off-boarding calls
@step("I off-board {pn:Pn}")
def _(ctx, pn):
    offboard(ctx, pn)


@step("I off-board {pn:Pn} again")
def _(ctx, pn):
    offboard(ctx, pn)


@step('"{user:Q}" off-boards {pn:Pn}')
def _(ctx, user, pn):
    offboard(ctx, pn, user=user)


@step('I off-board {pn:Pn} with the reason "{reason:Q}"')
def _(ctx, pn, reason):
    offboard(ctx, pn, reason=resolve(ctx, reason))


@step("I off-board {pn:Pn} with a reason of {n:d} characters")
def _(ctx, pn, n):
    offboard(ctx, pn, reason=("Reason " + "x" * n)[:n])


@step("I off-board {pn:Pn} with a reason of {n:d} spaces")
def _(ctx, pn, n):
    offboard(ctx, pn, reason=" " * n)


@step('I off-board {pn:Pn} with the Accept header "{accept:Q}"')
def _(ctx, pn, accept):
    do(ctx, "POST", "/participants/%s/offboardings" % pid(ctx, pn), json_body={"reason": DEFAULT_REASON},
       headers={"Accept": accept})


@step('I read the attempt "{name:Q}" of {pn:Pn}')
def _(ctx, name, pn):
    do(ctx, "GET", "/participants/%s/offboardings/%s" % (pid(ctx, pn), ctx.vars.get(name, name)))  # a literal id is used as is (run 6 fix)


@step("I read the attempt of the last answer")
def _(ctx):
    do(ctx, "GET", "/participants/{P}/offboardings/{A}")


@step("I read the Location of the last answer")
def _(ctx):
    loc = ctx.answer.headers.get("Location")
    assert loc, "the answer has no Location header"
    ctx.location = loc
    do(ctx, "GET", loc[len("/v1"):] if loc.startswith("/v1/") else loc)


@step('I read the attempt "{aid:Q}" of {pn:Pn} with the Accept header "{accept:Q}"')
def _(ctx, aid, pn, accept):
    do(ctx, "GET", "/participants/%s/offboardings/%s" % (pid(ctx, pn), resolve(ctx, aid)), headers={"Accept": accept})


@step("I wait {n:d} seconds")
def _(ctx, n):
    time.sleep(n)


@step('I note the answer as "{name:Q}"')
def _(ctx, name):
    b = body_or_fail(ctx)
    ctx.notes[name] = json.loads(json.dumps(b))
    ctx.vars[name] = b.get("id")


# ------------------------------------------------------------------ the answer
def _check_success_schema(ctx):
    a = ctx.answer
    if ctx.last_op and a.status == ctx.last_op[1] and isinstance(a.json, (dict, list)):
        contracts.validate("offb", ctx.last_op[0], a.json, "answer of the component")


@step("the answer is {code:d}")
def _(ctx, code):
    a = ctx.answer
    assert a.status == code, "expected %s, got %s: %s" % (code, a.status, a.text[:400])
    _check_success_schema(ctx)


def check_problem(ctx, code, ptype):
    a = ctx.answer
    assert a.status == code, "expected %s, got %s: %s" % (code, a.status, a.text[:400])
    assert a.ctype == "application/problem+json", "content type is %r, not application/problem+json" % a.ctype
    b = a.json
    assert isinstance(b, dict), "no problem body: " + a.text[:200]
    assert set(b.keys()) == {"type", "title", "status", "detail", "instance"}, "problem members: %s" % sorted(b.keys())
    assert b["status"] == code, "problem status %s differs from the HTTP status %s" % (b["status"], code)
    assert INSTANCE_RE.match(b["instance"]), "instance is %r" % b["instance"]
    assert b["type"].startswith(PROBLEM_PREFIX), "type is %r" % b["type"]
    if ptype:
        assert b["type"] == PROBLEM_PREFIX + ptype, "problem type is %s, expected %s" % (b["type"], PROBLEM_PREFIX + ptype)
    text = json.dumps(b)
    assert not re.search(r"\.java:\d+|Exception in|Caused by|\bat [a-z]+\.[a-z0-9_.$]+\(", text), "stack trace in the problem"
    assert len(b["detail"]) <= 1000 and len(b["title"]) <= 100


@step('the answer is {code:d} with problem type "{ptype:Q}"')
def _(ctx, code, ptype):
    check_problem(ctx, code, ptype)


@step("the answer is {code:d} in the problem form")
def _(ctx, code):
    check_problem(ctx, code, None)


@step('the answer is not refused with "{ptype:Q}"')
def _(ctx, ptype):
    a = ctx.answer
    refused = a.status == 409 and isinstance(a.json, dict) and a.json.get("type") == PROBLEM_PREFIX + ptype
    assert not refused, "the call was refused with %s: %s" % (ptype, a.text[:300])


@step('the Allow header lists "{methods:Q}"')
def _(ctx, methods):
    allow = [x.strip().upper() for x in (ctx.answer.headers.get("Allow") or "").split(",") if x.strip()]
    assert allow, "no Allow header"
    for m in methods.split(","):
        assert m.strip().upper() in allow, "Allow is %s" % allow


@step("the answer holds no internal host name")
def _(ctx):
    t = ctx.answer.text
    assert not re.search(r"\.java:\d+|at org\.|at com\.|localhost|postgres|kafka|jdbc", t), "internal detail in: " + t[:300]


@step("the answer was given within {n:d} seconds")
def _(ctx, n):
    assert ctx.answer.elapsed <= n, "the answer took %.1f seconds" % ctx.answer.elapsed


@step("the Location header is a path to the attempt in the body")
def _(ctx):
    loc = ctx.answer.headers.get("Location")
    exp = "/v1/participants/%s/offboardings/%s" % (ctx.pcs["P"].id, ctx.answer.json["id"])
    assert loc == exp, "Location is %r, expected %r (D137)" % (loc, exp)


@step("the Location header is a path to the forced request in the body")
def _(ctx):
    loc = ctx.answer.headers.get("Location")
    exp = "/v1/participants/%s/forcedOffboardingRequests/%s" % (ctx.pcs["P"].id, ctx.answer.json["id"])
    assert loc == exp, "Location is %r, expected %r (D137)" % (loc, exp)


@step("the answer carries the correlation id I sent")
def _(ctx):
    assert ctx.answer.headers.get("X-Correlation-Id") == ctx.vars["CORR"], \
        "X-Correlation-Id is %r" % ctx.answer.headers.get("X-Correlation-Id")


# ------------------------------------------------------------------ body members
def _p(ctx, pn="P"):
    return ctx.pcs[pn]


@step('result is "{v:Q}"')
def _(ctx, v):
    b = body_or_fail(ctx)
    assert b.get("result") == v, "result is %r, expected %r; body: %s" % (b.get("result"), v, json.dumps(b)[:600])


@step('participant.status is "{v:Q}"')
def _(ctx, v):
    got = member(body_or_fail(ctx), "participant.status")
    assert got == v, "participant.status is %r, expected %r" % (got, v)


@step("participant.id is {pn:Pn}")
def _(ctx, pn):
    assert member(body_or_fail(ctx), "participant.id") == _p(ctx, pn).id


def _counter(name):
    @step(name + " is {n:d}")
    def _(ctx, n):
        v = body_or_fail(ctx).get(name)
        assert v == n, "%s is %r, expected %s; body: %s" % (name, v, n, json.dumps(ctx.answer.json)[:500])
    return _


for _name in ("revokedCredentials", "failedRevocations", "disabledAccounts", "failedAccounts"):
    _counter(_name)


@step("checks is empty")
def _(ctx):
    assert body_or_fail(ctx).get("checks") == [], "checks is %r" % ctx.answer.json.get("checks")


@step("disabledUserIds is empty")
def _(ctx):
    assert body_or_fail(ctx).get("disabledUserIds") == [], "disabledUserIds is %r" % ctx.answer.json.get("disabledUserIds")


@step('disabledUserIds are "{names:Q}"')
def _(ctx, names):
    p = _p(ctx)
    exp = [p.user(n.strip()).id for n in names.split(",")]
    got = body_or_fail(ctx).get("disabledUserIds")
    assert sorted(got) == sorted(exp), "disabledUserIds is %s, expected %s" % (got, exp)


@step('notification is "{v:Q}"')
def _(ctx, v):
    assert body_or_fail(ctx).get("notification") == v, "notification is %r" % ctx.answer.json.get("notification")


@step('notification is "{a:Q}" or "{b:Q}"')
def _(ctx, a, b):
    assert body_or_fail(ctx).get("notification") in (a, b), "notification is %r" % ctx.answer.json.get("notification")


@step('reason is "{v:Q}"')
def _(ctx, v):
    assert body_or_fail(ctx).get("reason") == resolve(ctx, v), "reason is %r" % ctx.answer.json.get("reason")


@step('requestedBy is the subject of "{user:Q}"')
def _(ctx, user):
    assert body_or_fail(ctx).get("requestedBy") == auth.subject(user), "requestedBy is %r" % ctx.answer.json.get("requestedBy")


@step('the attempt has no member "{m:Q}"')
def _(ctx, m):
    assert m not in body_or_fail(ctx), "the attempt holds %s" % m


@step('the attempt has the member "{m:Q}" with value "{v:Q}"')
def _(ctx, m, v):
    assert str(body_or_fail(ctx).get(m)) == v or body_or_fail(ctx).get(m) is True and v == "true", \
        "%s is %r" % (m, ctx.answer.json.get(m))


@step('the attempt has a new id other than "{name:Q}"')
def _(ctx, name):
    assert body_or_fail(ctx)["id"] != ctx.vars[name]


@step('the attempt read equals "{name:Q}" in every member except notification')
def _(ctx, name):
    a = {k: v for k, v in body_or_fail(ctx).items() if k != "notification"}
    b = {k: v for k, v in ctx.notes[name].items() if k != "notification"}
    assert a == b, "attempt differs from the noted answer %s:\nread:  %s\nnoted: %s" % (
        name, json.dumps(a, sort_keys=True), json.dumps(b, sort_keys=True))


@step("requestedAt is not later than finishedAt")
def _(ctx):
    b = body_or_fail(ctx)
    assert b["requestedAt"] <= b["finishedAt"], "%s > %s" % (b["requestedAt"], b["finishedAt"])


@step("every instant of the attempt has at most 6 fractional digits")
def _(ctx):
    b = body_or_fail(ctx)
    for k in ("requestedAt", "finishedAt"):
        m = re.search(r"\.(\d+)", b[k])
        assert not m or len(m.group(1)) <= 6, "%s is %s (D159: microseconds)" % (k, b[k])


def _check(ctx, name):
    for c in body_or_fail(ctx).get("checks", []):
        if c["check"] == name:
            return c
    raise AssertionError("no check %s in %s" % (name, json.dumps(ctx.answer.json.get("checks"))))


@step('check "{name:Q}" is "{outcome:Q}"')
def _(ctx, name, outcome):
    c = _check(ctx, name)
    assert c["outcome"] == outcome, "%s is %s, expected %s" % (name, c["outcome"], outcome)
    if outcome != "FAILED":
        assert "activeCount" not in c, "%s has an activeCount with outcome %s" % (name, outcome)


@step('check "{name:Q}" is "FAILED" with activeCount {n:d}')
def _(ctx, name, n):
    c = _check(ctx, name)
    assert c["outcome"] == "FAILED" and c.get("activeCount") == n, "check is %s" % c


@step("checks hold one entry for each of ACTIVE_CONTRACTS and ACTIVE_RESOURCE_DESCRIPTIONS")
def _(ctx):
    names = sorted(c["check"] for c in body_or_fail(ctx)["checks"])
    assert names == ["ACTIVE_CONTRACTS", "ACTIVE_RESOURCE_DESCRIPTIONS"], names


@step("activeCount is present and at least 1 exactly when the outcome is FAILED")
def _(ctx):
    for c in body_or_fail(ctx)["checks"]:
        if c["outcome"] == "FAILED":
            assert isinstance(c.get("activeCount"), int) and c["activeCount"] >= 1, c
        else:
            assert "activeCount" not in c, c


@step("the attempt holds only the outcome and the count of ACTIVE_CONTRACTS")
def _(ctx):
    c = _check(ctx, "ACTIVE_CONTRACTS")
    assert set(c.keys()) <= {"check", "outcome", "activeCount"}, c


@step('the answer body holds none of "{words:Q}"')
def _(ctx, words):
    t = ctx.answer.text.lower()
    for w in words.split(","):
        assert resolve(ctx, w.strip()).lower() not in t, "the answer holds %r" % w.strip()
