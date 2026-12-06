"""Then steps: what the component answered and what the neighbours saw."""
import json
import re
import time
from datetime import timedelta
from zoneinfo import ZoneInfo

import requests
from behave import then, when

from support import api, auth, config, contracts, ctx, sim, wm
from support.ctx import P, resolve, do_call

URN = "urn:problem-type:simpl:offboarding:"
STACK = re.compile(r"(\bat [\w$.]+\([\w.]+:\d+\)|Traceback|Exception in|\bjava\.|\borg\.springframework|\bcom\.[a-z]+\.)")


def _flat(v):
    return v if isinstance(v, list) else [v]


# ----------------------------------------------------------------- generic answer checks
@then('the answer status is {code:d}')
def _(context, code):
    r = context.resp
    assert r is not None, "no answer: %s" % getattr(context, "bg", {}).get("error")
    assert r.status == code, "expected status %s, got %s: %s" % (code, r.status, r.text[:400])


@then('the answer status is one of {a:d} or {b:d}')
def _(context, a, b):
    assert context.resp.status in (a, b), "got %s: %s" % (context.resp.status, context.resp.text[:300])


def check_problem(r, status, typ=None):
    assert r.status == status, "expected status %s, got %s: %s" % (status, r.status, r.text[:400])
    assert r.ctype == "application/problem+json", "content type is %r" % r.headers.get("Content-Type")
    assert isinstance(r.json, dict), "problem body is not JSON: %s" % r.text[:200]
    assert set(r.json) == {"type", "title", "status", "detail", "instance"}, "problem members are %s" % sorted(r.json)
    contracts.check("offb", "Problem", r.json, "problem")
    assert r.json["status"] == status
    assert not STACK.search(r.text), "the problem leaks internals: %s" % r.text[:300]
    if typ:
        assert r.json["type"] == URN + typ, "problem type is %s, expected %s%s" % (r.json["type"], URN, typ)


@then('the answer is a problem {status:d} of type "{typ:W}"')
def _(context, status, typ):
    check_problem(context.resp, status, typ)


@then('the answer is a problem {status:d} with a type of the service')
def _(context, status):
    check_problem(context.resp, status)
    assert context.resp.json["type"].startswith(URN)


@then('the answer is a problem {status:d} of type "{typ:W}" or "{typ2:W}"')
def _(context, status, typ, typ2):
    r = context.resp
    check_problem(r, status)
    assert r.json["type"] in (URN + typ, URN + typ2), r.json["type"]


@then('the answer is an attempt')
def _(context):
    check_attempt(context.resp)


def check_attempt(r, status=201):
    assert r.status == status, "expected %s, got %s: %s" % (status, r.status, r.text[:500])
    assert r.ctype == "application/json", "content type is %r" % r.headers.get("Content-Type")
    j = r.json
    contracts.check("offb", "Offboarding", j, "attempt")
    assert contracts.UUID_RE.match(j["id"]), "id is not a UUID"
    assert parse(j["requestedAt"]) <= parse(j["finishedAt"]), "requestedAt is after finishedAt"
    assert j["disabledAccounts"] == len(j["disabledUserIds"]), "disabledAccounts differs from disabledUserIds"
    for c in j["checks"]:
        if c["outcome"] == "FAILED":
            assert c.get("activeCount", 0) >= 1, "FAILED check without activeCount: %s" % c
        else:
            assert "activeCount" not in c, "activeCount with outcome %s" % c["outcome"]
    return j


def parse(s):
    return ctx.parse_ts(s)


@then('the attempt has result "{res:W}"')
def _(context, res):
    j = check_attempt(context.resp)
    assert j["result"] == res, "result is %s, expected %s: %s" % (j["result"], res, json.dumps(j)[:500])


@then('the stored attempt has result "{res:W}"')
def _(context, res):
    j = check_attempt(context.resp, 200)
    assert j["result"] == res, "result is %s" % j["result"]


@then('the attempt has "{path}" = {value}')
def _(context, path, value):
    j = context.resp.json
    cur = j
    for part in path.split("."):
        assert isinstance(cur, dict) and part in cur, "attempt has no %s: %s" % (path, json.dumps(j)[:400])
        cur = cur[part]
    want = json.loads(resolve(context, value))
    assert cur == want, "%s is %r, expected %r" % (path, cur, want)


@then('the attempt has no member "{member:W}"')
def _(context, member):
    assert member not in context.resp.json, "the attempt has %s" % member


@then('the attempt has the member "{member:W}"')
def _(context, member):
    assert member in context.resp.json, "the attempt has no %s" % member


@then('the attempt notification is "{a:W}" or "{b:W}"')
def _(context, a, b):
    assert context.resp.json["notification"] in (a, b), context.resp.json["notification"]


@then('the attempt check "{check:W}" is "{outcome:W}"')
def _(context, check, outcome):
    cs = {c["check"]: c for c in context.resp.json["checks"]}
    assert check in cs, "no check %s in %s" % (check, context.resp.json["checks"])
    assert cs[check]["outcome"] == outcome, "check %s is %s, expected %s" % (check, cs[check]["outcome"], outcome)


@then('the attempt check "{check:W}" has activeCount {n:d}')
def _(context, check, n):
    cs = {c["check"]: c for c in context.resp.json["checks"]}
    assert cs[check].get("activeCount") == n, "activeCount of %s is %r" % (check, cs[check].get("activeCount"))


@then('the attempt check "{check:W}" has no activeCount')
def _(context, check):
    cs = {c["check"]: c for c in context.resp.json["checks"]}
    assert "activeCount" not in cs[check]


@then('the attempt has no checks')
def _(context):
    assert context.resp.json["checks"] == [], context.resp.json["checks"]


@then('the attempt lists the disabled accounts {idx} of "{n:W}"')
def _(context, idx, n):
    p = P(context, n)
    want = sorted(p.recorded[int(i) - 1].id for i in idx.split(",") if i.strip())
    assert sorted(context.resp.json["disabledUserIds"]) == want, "disabledUserIds %s, expected %s" % (context.resp.json["disabledUserIds"], want)


@then('the attempt lists no disabled account')
def _(context):
    assert context.resp.json["disabledUserIds"] == []


@then('the attempt was requested by "{user:W}"')
def _(context, user):
    assert context.resp.json["requestedBy"] == auth.subject(user), "requestedBy is %s" % context.resp.json["requestedBy"]


@then('the Location header points to the attempt')
def _(context):
    r = context.resp
    loc = r.headers.get("Location")
    assert loc, "no Location header"
    pid = r.json["participant"]["id"]
    assert loc.endswith("/v1/participants/%s/offboardings/%s" % (pid, r.json["id"])), "Location is %s" % loc


@then('the answer has the correlation id I sent')
def _(context):
    assert context.resp.headers.get("X-Correlation-Id") == context.resp.sent["headers"]["X-Correlation-Id"], context.resp.headers.get("X-Correlation-Id")


@then('the answer has a generated correlation id')
def _(context):
    v = context.resp.headers.get("X-Correlation-Id")
    assert v and re.match(r"^[0-9a-fA-F-]{36}$", v), "correlation id is %r" % v


@then('the forced request answer has state "{state:W}"')
def _(context, state):
    r = context.resp
    contracts.check("offb", "ForcedOffboardingRequest", r.json, "forced request")
    assert r.json["state"] == state, r.json["state"]


@then('the forced request has "{path}" = {value}')
def _(context, path, value):
    cur = context.resp.json
    for part in path.split("."):
        assert part in cur, "forced request has no %s: %s" % (path, cur)
        cur = cur[part]
    assert cur == json.loads(resolve(context, value)), "%s is %r" % (path, cur)


@then('the forced request list holds {n:d} items')
def _(context, n):
    r = context.resp
    assert r.status == 200, "%s %s" % (r.status, r.text[:300])
    contracts.check("offb", "ForcedOffboardingRequestList", r.json, "forced request list")
    assert len(r.json["items"]) == n, "list holds %d items: %s" % (len(r.json["items"]), r.json["items"])


@then('the forced request list holds the request in state "{state:W}"')
def _(context, state):
    r = context.resp
    assert r.status == 200, "%s %s" % (r.status, r.text[:300])
    contracts.check("offb", "ForcedOffboardingRequestList", r.json, "forced request list")
    got = [i for i in r.json["items"] if i["id"] == context.saved["REQUEST"]]
    assert got, "request %s is not listed: %s" % (context.saved["REQUEST"], r.json["items"])
    assert got[0]["state"] == state, "state is %s" % got[0]["state"]


@then('the forced request list is ordered newest first')
def _(context):
    ts = [parse(i["requestedAt"]) for i in context.resp.json["items"]]
    assert ts == sorted(ts, reverse=True), ts


@then('the forced request expires after 3 working days')
def _(context):
    j = context.resp.json
    tz = ZoneInfo(config.TIME_ZONE)
    req = parse(j["requestedAt"]).astimezone(tz)
    base = req
    if req.weekday() >= 5:      # Saturday or Sunday counts from Monday 00:00
        base = (req + timedelta(days=7 - req.weekday())).replace(hour=0, minute=0, second=0, microsecond=0)
    d = base.date()
    n = 0
    while n < 3:
        d = d + timedelta(days=1)
        if d.weekday() < 5:
            n += 1
    want = base.replace(year=d.year, month=d.month, day=d.day)
    got = parse(j["expiresAt"]).astimezone(tz)
    assert abs((got - want).total_seconds()) <= 2, "expiresAt is %s, expected %s" % (got, want)


@then('the forced request expires at "{iso}"')
def _(context, iso):
    got = parse(context.resp.json["expiresAt"])
    want = parse(iso)
    assert abs((got - want).total_seconds()) <= 2, "expiresAt is %s, expected %s" % (got, want)


# ----------------------------------------------------------------- nothing changed, nothing stored
def _writes(context, n):
    p = P(context, n)
    return [e for e in sim.idp_events(p) if e["kind"] in ("PUT_STATUS", "PATCH")] + \
           [e for e in sim.ur_events(p) if e["method"] in ("PUT", "POST", "DELETE")]


@then('no write call reached any neighbour for "{n:W}"')
def _(context, n):
    w = _writes(context, n)
    assert not w, "write calls reached the neighbours: %s" % [(e["method"], e["req"]["url"]) for e in w]


@then('the participant "{n:W}" was not read at the Identity Provider')
def _(context, n):
    ev = [e for e in sim.idp_events(P(context, n)) if e["kind"] == "GET_P"]
    assert not ev, "the participant was read %d times" % len(ev)


@then('the neighbours received no call at all')
def _(context):
    b, a = context.counts_before, context.counts_after
    diff = {k: a.get(k, 0) - b.get(k, 0) for k in set(a) | set(b) if a.get(k, 0) != b.get(k, 0)}
    assert not diff, "calls reached the neighbours: %s" % diff


@then('the neighbours received no write call at all')
def _(context):
    # writes only exist at the Identity Provider and Users and Roles; checked per participant by the other steps
    for p in context.parts.values():
        w = _writes(context, p.name)
        assert not w, "write calls for %s: %s" % (p.name, [(e["method"], e["req"]["url"]) for e in w])


@then('no attempt of "{n:W}" is recorded')
def _(context, n):
    """No list of attempts exists (S7). The latest attempt decides whether a forced request may be made:
    the participant is set up so that a recorded NOT_POSSIBLE stop would allow it (201); with no attempt it is 409."""
    p = P(context, n)
    ctx.ensure_published(context)
    saved_caller, saved_req = context.caller, context.req
    context.caller, context.req = {"user": "operator1"}, {}
    saved_resp = context.resp
    r = ctx.do_call(context, "POST", "/participants/%s/forcedOffboardingRequests" % p.id,
                    json_body={"reason": "Probe for a recorded attempt, test run %s." % context.rid})
    context.caller, context.req = saved_caller, saved_req
    context.resp = saved_resp
    assert r.status == 409 and r.json and r.json.get("type") == URN + "invalidState", \
        "an attempt seems to be recorded: the probe answered %s %s" % (r.status, r.text[:200])


@then('no forced request of "{n:W}" is recorded')
def _(context, n):
    p = P(context, n)
    saved = context.resp
    r = api.call("GET", "/participants/%s/forcedOffboardingRequests" % p.id, user="operator1", base=context.base)
    context.resp = saved
    assert r.status == 200 and r.json["items"] == [], "forced requests exist: %s %s" % (r.status, r.text[:300])


# ----------------------------------------------------------------- Identity Provider journal
def _tok(e):
    h = wm.header(e["req"], "Authorization") or ""
    return h[7:] if h.lower().startswith("bearer ") else None


def _scopes(tok):
    return set((auth.decode(tok).get("scope") or "").split())


def _aud(tok):
    a = auth.decode(tok).get("aud")
    return set(_flat(a)) if a else set()


@then('the status changes and credential changes of "{n:W}" are in order')
def _(context, n):
    rows = [r["step"] for r in context.table.rows] if context.table else []
    # headings: step
    p = P(context, n)
    ev = [e for e in sim.idp_events(p) if e["kind"] in ("PUT_STATUS", "PATCH")]
    toks = ["PUT %s" % e["status"] if e["kind"] == "PUT_STATUS" else "PATCH %s" % e["status"] for e in ev]
    pos = 0
    for row in rows:
        m = re.match(r"^(.*?)(?: x(\d+))?$", row.strip())
        tok, cnt = m.group(1), int(m.group(2) or 1)
        got = toks[pos:pos + cnt]
        assert got == [tok] * cnt, "expected %s x%d at position %d, journal holds %s (all: %s)" % (tok, cnt, pos, got, toks)
        if tok.startswith("PATCH"):
            cids = [e["cid"] for e in ev[pos:pos + cnt]]
            assert len(set(cids)) == cnt, "one credential was changed twice: %s" % cids
        pos += cnt
    assert pos == len(toks), "more write calls than expected: %s" % toks[pos:]


@then('the Identity Provider received the status "{st:W}" for "{n:W}" {k:d} times')
def _(context, st, n, k):
    got = [e for e in sim.idp_events(P(context, n)) if e["kind"] == "PUT_STATUS" and e["status"] == st]
    assert len(got) == k, "PUT status %s was sent %d times, expected %d" % (st, len(got), k)


@then('the Identity Provider received no status change for "{n:W}"')
def _(context, n):
    got = [e for e in sim.idp_events(P(context, n)) if e["kind"] == "PUT_STATUS"]
    assert not got, "status changes were sent: %s" % [e["status"] for e in got]


@then('credential {i:d} of "{n:W}" was revoked {k:d} times')
def _(context, i, n, k):
    p = P(context, n)
    cid = p.creds[i - 1].id
    got = [e for e in sim.idp_events(p) if e["kind"] == "PATCH" and e["cid"] == cid and e["status"] == "REVOKED"]
    assert len(got) == k, "credential %d was revoked %d times, expected %d" % (i, len(got), k)


@then('credential {i:d} of "{n:W}" was suspended {k:d} times')
def _(context, i, n, k):
    p = P(context, n)
    cid = p.creds[i - 1].id
    got = [e for e in sim.idp_events(p) if e["kind"] == "PATCH" and e["cid"] == cid and e["status"] == "SUSPENDED"]
    assert len(got) == k, "credential %d was suspended %d times, expected %d" % (i, len(got), k)


@then('credential {i:d} of "{n:W}" was not changed')
def _(context, i, n):
    p = P(context, n)
    cid = p.creds[i - 1].id
    got = [e for e in sim.idp_events(p) if e["kind"] == "PATCH" and e["cid"] == cid]
    assert not got, "credential %d was changed: %s" % (i, [e["status"] for e in got])


@then('the credential of "{n:W}" read just before each revocation')
def _(context, n):
    p = P(context, n)
    ev = sim.idp_events(p)
    for e in ev:
        if e["kind"] == "PATCH" and e["status"] == "REVOKED":
            before = [x for x in ev if x["kind"] == "GET_CRED" and x["cid"] == e["cid"] and x["t"] <= e["t"]]
            assert before, "credential %s was revoked without a read of its status" % e["cid"]


@then('the credential lists of "{n:W}" were read for the statuses "{statuses}" with pageSize 100')
def _(context, n, statuses):
    ev = [e for e in sim.idp_events(P(context, n)) if e["kind"] == "LIST"]
    got = {e["query"].get("status") for e in ev}
    for s in statuses.split(","):
        assert s in got, "no list for status %s; lists were read for %s" % (s, got)
    for e in ev:
        assert e["query"].get("pageSize") == "100", "list read with %s" % e["query"]


@then('the VALID list of "{n:W}" was read before the SUSPENDED list')
def _(context, n):
    ev = [e for e in sim.idp_events(P(context, n)) if e["kind"] == "LIST"]
    t = {}
    for e in ev:
        t.setdefault(e["query"].get("status"), e["t"])
    assert "VALID" in t and "SUSPENDED" in t and t["VALID"] <= t["SUSPENDED"], t


@then('the VALID list of "{n:W}" was read in {k:d} pages')
def _(context, n, k):
    ev = [e for e in sim.idp_events(P(context, n)) if e["kind"] == "LIST" and e["query"].get("status") == "VALID"]
    pages = sorted({e["query"].get("page", "0") for e in ev})
    assert len(pages) >= k and pages[:k] == [str(i) for i in range(k)], "pages read: %s" % pages


@then('the first suspension of "{n:W}" comes before the first revocation')
def _(context, n):
    ev = [e for e in sim.idp_events(P(context, n)) if e["kind"] == "PATCH"]
    s = [e["t"] for e in ev if e["status"] == "SUSPENDED"]
    r = [e["t"] for e in ev if e["status"] == "REVOKED"]
    assert s and r and max(s) <= min(r), "suspensions %s, revocations %s" % (s, r)


@then('every credential change of "{n:W}" carries the reason of the attempt')
def _(context, n):
    aid = context.saved["ATTEMPT"]
    for e in sim.idp_events(P(context, n)):
        if e["kind"] == "PATCH":
            want = "Off-boarding attempt %s: %s" % (aid, "suspended after the Offboarding mark" if e["status"] == "SUSPENDED" else "revoked")
            assert e["reason"] == want, "reason is %r, expected %r" % (e["reason"], want)


@then('the credential calls of "{n:W}" carry a token exchanged from "{user:W}"')
def _(context, n, user):
    op = auth.fetch(user)
    sub = auth.decode(op)["sub"]
    seen = 0
    for e in sim.idp_events(P(context, n)):
        if e["kind"] in ("LIST", "GET_CRED", "PATCH"):
            t = _tok(e)
            assert t, "credential call without a token: %s" % e["req"]["url"]
            assert t != op, "the operator's own token was forwarded"
            c = auth.decode(t)
            assert c["sub"] == sub, "subject of the exchanged token is %s, expected %s" % (c["sub"], sub)
            assert "identity-provider" in _aud(t), "audience is %s" % _aud(t)
            seen += 1
    assert seen, "no credential call was made"


@then('the status calls of "{n:W}" carry a service token with the scope "{scope}" and not the token of "{user:W}"')
def _(context, n, scope, user):
    op = auth.fetch(user)
    seen = 0
    for e in sim.idp_events(P(context, n)):
        if e["kind"] == "PUT_STATUS":
            t = _tok(e)
            assert t and t != op, "the status call carries the operator token or none"
            assert scope in _scopes(t), "scopes are %s" % _scopes(t)
            assert auth.decode(t)["sub"] != auth.decode(op)["sub"], "the status call carries a token of the operator"
            seen += 1
    assert seen, "no status call was made"


@then('the read of "{n:W}" carries a service token with the scope "{scope}"')
def _(context, n, scope):
    ev = [e for e in sim.idp_events(P(context, n)) if e["kind"] == "GET_P"]
    assert ev, "participant not read"
    for e in ev:
        t = _tok(e)
        assert t and scope in _scopes(t), "scopes: %s" % (_scopes(t) if t else None)


@then('the Catalogue was called {k:d} times for "{n:W}"')
def _(context, k, n):
    p = P(context, n)
    got = sim.simple_events("%s/participants/%s/activeResourceDescriptionSummary" % (config.CATALOGUE, p.id))
    assert len(got) == k, "the Catalogue was called %d times, expected %d" % (len(got), k)
    context.catalogue_calls = got


@then('the Catalogue was called with the participant id and a service token with the scope "{scope}" for "{n:W}"')
def _(context, scope, n):
    p = P(context, n)
    got = sim.simple_events("%s/participants/%s/activeResourceDescriptionSummary" % (config.CATALOGUE, p.id))
    assert got, "the Catalogue was not called"
    for r in got:
        h = wm.header(r, "Authorization") or ""
        assert h.lower().startswith("bearer ") and scope in _scopes(h[7:]), "token scopes: %s" % h[:30]


@then('Onboarding was asked for the accounts of "{n:W}" with a service token with the scope "{scope}"')
def _(context, n, scope):
    p = P(context, n)
    got = sim.simple_events("%s/participants/%s/tier1Users" % (config.ONBOARDING, p.id))
    assert got, "Onboarding was not called"
    for r in got:
        h = wm.header(r, "Authorization") or ""
        assert h.lower().startswith("bearer ") and scope in _scopes(h[7:]), "scopes: %s" % h[:30]


@then('Onboarding was called {k:d} times for "{n:W}"')
def _(context, k, n):
    got = sim.simple_events("%s/participants/%s/tier1Users" % (config.ONBOARDING, P(context, n).id))
    assert len(got) == k, "Onboarding was called %d times, expected %d" % (len(got), k)


@then('Users and Roles received no call for the accounts of "{n:W}"')
def _(context, n):
    ev = sim.ur_events(P(context, n))
    assert not ev, "Users and Roles was called: %s" % [(e["method"], e["uid"]) for e in ev]


@then('Users and Roles received no search by organization')
def _(context):
    got = wm.stubs().find({"urlPathPattern": config.USERSROLES + "/users", "queryParameters": {"organization": {"matches": ".*" + context.rid + ".*"}}})
    got += wm.stubs().find({"urlPathPattern": config.USERSROLES + "/users.*", "urlPattern": ".*" + context.rid + ".*"})
    assert not got, "a search by organization was made: %s" % [g["url"] for g in got]


def _put_for(context, n, i):
    p = P(context, n)
    u = p.recorded[i - 1]
    return u, [e for e in sim.ur_events(p) if e["uid"] == u.id]


@then('account {i:d} of "{n:W}" was read and updated once with enabled false by "{user:W}"')
def _(context, i, n, user):
    u, ev = _put_for(context, n, i)
    gets = [e for e in ev if e["method"] == "GET"]
    puts = [e for e in ev if e["method"] == "PUT"]
    assert gets, "account %d was not read" % i
    assert len(puts) == 1, "account %d was updated %d times" % (i, len(puts))
    assert gets[0]["t"] <= puts[0]["t"]
    body = puts[0]["body"]
    assert body["enabled"] is False
    for k in ("username", "firstName", "lastName", "email", "roles"):
        assert body.get(k) == getattr(u, {"firstName": "first", "lastName": "last"}.get(k, k)), "member %s changed: %r" % (k, body.get(k))
    t = _tok(puts[0])
    assert t and "user:disable" in _scopes(t), "the update carries no token with scope user:disable"
    assert t != auth.fetch(user)
    assert wm.header(puts[0]["req"], "X-Simpl-Operator-Id") == auth.subject(user), "X-Simpl-Operator-Id is %s" % wm.header(puts[0]["req"], "X-Simpl-Operator-Id")


@then('account {i:d} of "{n:W}" was updated {k:d} times')
def _(context, i, n, k):
    u, ev = _put_for(context, n, i)
    puts = [e for e in ev if e["method"] == "PUT"]
    assert len(puts) == k, "account %d was updated %d times, expected %d" % (i, len(puts), k)


@then('account {i:d} of "{n:W}" is {state} in Users and Roles')
def _(context, i, n, state):
    p = P(context, n)
    u = p.recorded[i - 1] if i <= len(p.recorded) else p.others[i - len(p.recorded) - 1]
    sim.sync(p)
    want = state == "enabled"
    assert u.enabled == want, "account %d enabled=%s, expected %s" % (i, u.enabled, want)


@then('other account {i:d} of "{n:W}" is still enabled in Users and Roles')
def _(context, i, n):
    p = P(context, n)
    sim.sync(p)
    assert p.others[i - 1].enabled, "an account Onboarding did not record was disabled"
    ev = [e for e in sim.ur_events(p) if e["uid"] == p.others[i - 1].id]
    assert not [e for e in ev if e["method"] != "GET"], "an account Onboarding did not record was written"


@then('the Identity Provider shows "{n:W}" with status "{st:W}"')
def _(context, n, st):
    p = P(context, n)
    sim.sync(p)
    assert p.status == st, "the stub holds status %s, expected %s" % (p.status, st)


@then('the Identity Provider shows credential {i:d} of "{n:W}" with status "{st:W}"')
def _(context, i, n, st):
    p = P(context, n)
    sim.sync(p)
    assert p.creds[i - 1].initial == st, "the stub holds %s, expected %s" % (p.creds[i - 1].initial, st)


# ----------------------------------------------------------------- agents
@then('agent "{alias:W}" was called {k:d} times')
def _(context, alias, k):
    a = context.agents[alias][1]
    got = sim.agent_calls(a.host)
    assert len(got) == k, "agent %s (%s) was called %d times, expected %d" % (alias, a.host, len(got), k)


@then('agent "{alias:W}" was called at most {k:d} times')
def _(context, alias, k):
    a = context.agents[alias][1]
    got = sim.agent_calls(a.host)
    assert len(got) <= k, "agent %s was called %d times" % (alias, len(got))


@then('agent "{alias:W}" was called without an Authorization header')
def _(context, alias):
    a = context.agents[alias][1]
    got = sim.agent_calls(a.host)
    assert got, "agent %s was not called" % alias
    for r in got:
        assert wm.header(r, "Authorization") is None, "an Authorization header was sent to the agent"


@then('the calls to agent "{alias:W}" were separated by at least {a:f} and {b:f} seconds')
def _(context, alias, a, b):
    got = sim.agent_calls(context.agents[alias][1].host)
    assert len(got) == 3, "agent was called %d times, expected 3" % len(got)
    t = [r["loggedDate"] / 1000.0 for r in got]
    assert t[1] - t[0] >= a and t[2] - t[1] >= b, "gaps are %.2f and %.2f" % (t[1] - t[0], t[2] - t[1])


@then('agent "{alias:W}" was called before the first suspension of "{n:W}"')
def _(context, alias, n):
    got = sim.agent_calls(context.agents[alias][1].host)
    ev = [e for e in sim.idp_events(P(context, n)) if e["kind"] == "PATCH" and e["status"] == "SUSPENDED"]
    assert got and ev and got[0]["loggedDate"] <= ev[0]["t"], "contract check did not come before the suspension"


@then('the first {k:d} agents "{prefix:W}" were called and the others were not')
def _(context, k, prefix):
    agents = sorted([v[1] for key, v in context.agents.items() if key.startswith(prefix)], key=lambda a: int(a.alias[len(prefix):]))
    for i, a in enumerate(agents):
        c = len(sim.agent_calls(a.host))
        if i < k:
            assert c >= 1, "agent %s was not called" % a.alias
        else:
            assert c == 0, "agent %s was called" % a.alias


@then('the first agent call came within {s:d} seconds of the call for every agent and the Catalogue of "{n:W}"')
def _(context, s, n):
    t0 = context.call_started * 1000
    for key, (p, a) in context.agents.items():
        c = sim.agent_calls(a.host)
        assert c, "agent %s was not called" % key
        assert c[0]["loggedDate"] - t0 <= s * 1000 + 1500, "agent %s first called %.1fs after the call" % (key, (c[0]["loggedDate"] - t0) / 1000)
    cat = sim.simple_events("%s/participants/%s/activeResourceDescriptionSummary" % (config.CATALOGUE, P(context, n).id))
    assert cat and cat[0]["loggedDate"] - t0 <= s * 1000 + 1500, "the Catalogue was called too late"


@then('the answer came within {s:d} seconds of the call')
def _(context, s):
    took = context.call_ended - context.call_started
    assert took <= s, "the answer took %.1f seconds" % took


@then('the answer took at least {s:d} seconds and at most {m:d} seconds')
def _(context, s, m):
    took = context.call_ended - context.call_started
    assert s <= took <= m, "the answer took %.1f seconds" % took


# ----------------------------------------------------------------- metrics, health, logs
def _metric(name, labels):
    r = requests.get(config.MANAGEMENT_URL + "/metrics", timeout=30)
    assert r.status_code == 200, "metrics answered %s" % r.status_code
    tot = 0.0
    for line in r.text.splitlines():
        if line.startswith(name) and all(('%s="%s"' % kv) in line for kv in labels.items()):
            tot += float(line.rsplit(" ", 1)[1])
    return tot


@then('the refused call counter for "{op}" and status {st:d} grew by {k:d}')
def _(context, op, st, k):
    after = _metric("offboarding_refused_requests_total", {"operation": op, "status": str(st)})
    assert after - context.metric_before == k, "counter grew by %s" % (after - context.metric_before)


@then('I note the refused call counter for "{op}" and status {st:d}')
def _(context, op, st):
    context.metric_before = _metric("offboarding_refused_requests_total", {"operation": op, "status": str(st)})


@then('the management port reports "{what:W}" as up')
def _(context, what):
    r = requests.get("%s/health/%s" % (config.MANAGEMENT_URL, what), timeout=30)
    assert r.status_code == 200, "%s answered %s" % (what, r.status_code)


@then('the management port serves metrics in text form')
def _(context):
    r = requests.get(config.MANAGEMENT_URL + "/metrics", timeout=30)
    assert r.status_code == 200, "metrics answered %s" % r.status_code
    assert "# HELP" in r.text and "# TYPE" in r.text, "metrics answer is not Prometheus text"


def log_lines(since_seconds=120):
    r = ctx.docker("logs", "--since", "%ds" % since_seconds, config.BACKEND_CONTAINER)
    out = []
    for line in (r.stdout + "\n" + r.stderr).splitlines():
        line = line.strip()
        if line.startswith("{"):
            try:
                out.append(json.loads(line))
            except Exception:
                pass
    return out


@then('a structured log line with the correlation id I sent mentions "{what}"')
def _(context, what):
    cid = context.resp.sent["headers"]["X-Correlation-Id"]
    what = resolve(context, what)
    time.sleep(1)
    lines = [l for l in log_lines() if l.get("correlationId") == cid]
    assert lines, "no JSON log line has correlationId %s" % cid
    assert any(what in json.dumps(l) for l in lines), "no log line with the correlation id mentions %s" % what


@then('the log lines of the call hold no e-mail address and no bearer token')
def _(context):
    cid = context.resp.sent["headers"]["X-Correlation-Id"]
    time.sleep(1)
    blob = json.dumps([l for l in log_lines() if l.get("correlationId") == cid])
    tok = context.resp.sent["headers"].get("Authorization", "")[7:]
    assert "@acme.example" not in blob, "an e-mail address is in the log"
    assert not tok or tok not in blob, "the bearer token is in the log"


@then('the log line of the attempt holds the record as a nested object under "offboarding"')
def _(context):
    aid = context.saved["ATTEMPT"]
    time.sleep(1)
    lines = [l for l in log_lines() if isinstance(l.get("offboarding"), dict) and l["offboarding"].get("id") == aid]
    assert lines, "no log line holds an object 'offboarding' with id %s" % aid
    rec = lines[0]["offboarding"]
    for k in ("requestedBy", "requestedAt", "reason", "result", "checks", "revokedCredentials"):
        assert k in rec, "the record in the log has no %s" % k
    assert isinstance(rec["checks"], list)


@then('the attempt shows result "{res:W}" and participant status "{st:W}"')
def _(context, res, st):
    j = check_attempt(context.resp)
    assert j["result"] == res, "result is %s, expected %s: %s" % (j["result"], res, json.dumps(j)[:500])
    assert j["participant"]["status"] == st, "participant.status is %s, expected %s" % (j["participant"]["status"], st)


@then('the attempt counts are {a:d} revoked, {b:d} failed revocations, {c:d} disabled accounts and {d:d} failed accounts')
def _(context, a, b, c, d):
    j = context.resp.json
    got = (j["revokedCredentials"], j["failedRevocations"], j["disabledAccounts"], j["failedAccounts"])
    assert got == (a, b, c, d), "counts are %s, expected %s" % (got, (a, b, c, d))


@then('the attempt notification is "{state:W}"')
def _(context, state):
    assert context.resp.json["notification"] == state, context.resp.json["notification"]


@then('the attempt reason is "{text}"')
def _(context, text):
    assert context.resp.json["reason"] == resolve(context, text), context.resp.json["reason"]


@then('the answer is the same attempt as the one answered before')
def _(context):
    before = context.attempts[-1]
    j = check_attempt(context.resp, 200)
    for k in ("id", "participant", "result", "checks", "revokedCredentials"):
        assert j[k] == before[k], "%s differs: %r vs %r" % (k, j[k], before[k])


@then('the background answer is an attempt with result "{res:W}"')
def _(context, res):
    r = context.bg.get("resp")
    assert r is not None, "the background call has no answer: %s" % context.bg.get("error")
    j = check_attempt(r)
    assert j["result"] == res, "result is %s" % j["result"]
    context.attempts.append(j)


@then('exactly one of the two answers is 201 and the other is a problem 409 of type "{typ:W}"')
def _(context, typ):
    st = sorted(o.status for o in context.pair)
    assert st == [201, 409], "answers were %s: %s" % (st, [o.text[:200] for o in context.pair])
    loser = [o for o in context.pair if o.status == 409][0]
    check_problem(loser, 409, typ)


@then('the background answer took at most {s:d} seconds')
def _(context, s):
    assert context.bg.get("resp") is not None, context.bg.get("error")
    took = time.time() - context.bg["started"]
    assert took <= s + 5, "the call took %.1f s" % took


@then('I note the first attempt')
def _(context):
    context.first_attempt = context.attempts[-1]


@then('the attempt is not the first attempt')
def _(context):
    assert context.resp.json["id"] != context.first_attempt["id"], "the repeat is not a new attempt"


@when('I read the first attempt of "{n:W}"')
def _(context, n):
    do_call(context, "GET", "/participants/%s/offboardings/%s" % (P(context, n).id, context.first_attempt["id"]))


@then('the stored attempt is as it was answered')
def _(context):
    j = check_attempt(context.resp, 200)
    first = context.first_attempt
    for k in first:
        if k == "notification":
            continue
        assert j[k] == first[k], "member %s changed: %r vs %r" % (k, first[k], j[k])


@then('no account of "{n:W}" was deleted')
def _(context, n):
    bad = [e for e in sim.ur_events(P(context, n)) if e["method"] not in ("GET", "PUT")]
    assert not bad, "calls other than read and update reached Users and Roles: %s" % [(e["method"], e["uid"]) for e in bad]


@then('the Location header points to the forced request')
def _(context):
    r = context.resp
    loc = r.headers.get("Location")
    assert loc, "no Location header"
    assert loc.endswith("/v1/participants/%s/forcedOffboardingRequests/%s" % (r.json["participant"]["id"], r.json["id"])), "Location is %s" % loc


@then('the forced request is based on the attempt of "{n:W}"')
def _(context, n):
    want = context.saved["ATTEMPT_" + n]
    assert context.resp.json["basedOnOffboardingId"] == want, "basedOnOffboardingId is %s, expected %s" % (context.resp.json["basedOnOffboardingId"], want)


@then('the forced request was cancelled by "{user:W}"')
def _(context, user):
    assert context.resp.json["cancelledBy"] == auth.subject(user), "cancelledBy is %s" % context.resp.json.get("cancelledBy")


@then('the participant "{n:W}" is still ACTIVE at the Identity Provider')
def _(context, n):
    p = P(context, n)
    sim.sync(p)
    assert p.status == "ACTIVE", "the status of %s is %s" % (n, p.status)
    assert not [e for e in sim.idp_events(p) if e["kind"] == "PUT_STATUS"], "a status change reached the Identity Provider"


@then('the attempt holds the forced request of "{n:W}" requested by "{req:W}" and confirmed by "{conf:W}"')
def _(context, n, req, conf):
    fr = context.resp.json.get("forcedRequest")
    assert fr, "the attempt has no forcedRequest: %s" % context.resp.json
    assert fr["id"] == context.saved["REQUEST"], "forcedRequest id is %s" % fr["id"]
    assert fr["requestedBy"] == auth.subject(req), "requestedBy is %s" % fr["requestedBy"]
    assert fr["confirmedBy"] == auth.subject(conf), "confirmedBy is %s" % fr["confirmedBy"]
    assert fr["reason"] == context.saved["REQUEST_OBJ_" + n]["reason"], "reason is %s" % fr["reason"]


@then('the attempt reason is the reason of the forced request')
def _(context):
    want = [v for k, v in context.saved.items() if k.startswith("REQUEST_OBJ_")][0]["reason"]
    assert context.resp.json["reason"] == want, context.resp.json["reason"]


@then('the listed forced request was confirmed by "{user:W}" in this attempt')
def _(context, user):
    got = [i for i in context.resp.json["items"] if i["id"] == context.saved["REQUEST"]][0]
    assert got["confirmedBy"] == auth.subject(user), "confirmedBy is %s" % got.get("confirmedBy")
    assert got["offboardingId"] == context.saved["ATTEMPT"], "offboardingId is %s, attempt is %s" % (got.get("offboardingId"), context.saved["ATTEMPT"])


@then('the metrics name the operation "{op}"')
def _(context, op):
    r = requests.get(config.MANAGEMENT_URL + "/metrics", timeout=30)
    assert r.status_code == 200 and op in r.text, "no metric line mentions %s" % op


@then('the background attempt of "{n:W}" is read again and has an end entry')
def _(context, n):
    r = context.bg.get("resp")
    assert r is not None and r.status == 201 and r.json, "the background call did not end with an attempt: %s" % context.bg.get("error")
    p = P(context, n)
    got = api.call("GET", "/participants/%s/offboardings/%s" % (p.id, r.json["id"]), user="operator1")
    assert got.status == 200, "reading the attempt after the restart answered %s" % got.status
    assert got.json.get("finishedAt"), "the attempt has no end entry: %s" % got.json


@then('agent "{alias:W}" received no call from the last request')
def _(context, alias):
    a = context.agents[alias][1]
    d = context.counts_after.get("agent:" + a.host, 0) - context.counts_before.get("agent:" + a.host, 0)
    assert d == 0, "agent %s (%s) was called %d times by the last request" % (alias, a.host, d)


@then('the Catalogue received no call from the last request for "{n:W}"')
def _(context, n):
    p = P(context, n)
    reqs = [r for r in wm.stubs().find({"urlPathPattern": "%s/participants/%s/.*" % (config.CATALOGUE, p.id)})
            if r.get("loggedDate", 0) >= int(context.call_started * 1000)]
    assert not reqs, "the Catalogue was called %d times by the last request" % len(reqs)


@then('credential {i:d} of "{n:W}" was tried for revocation at least {k:d} times')
def _(context, i, n, k):
    p = P(context, n)
    cid = p.creds[i - 1].id
    got = [e for e in sim.idp_events(p) if e["kind"] == "PATCH" and e["cid"] == cid and e["status"] == "REVOKED"]
    assert len(got) >= k, "credential %d was tried %d times, expected at least %d" % (i, len(got), k)


@then('account {i:d} of "{n:W}" was tried for update at least {k:d} times')
def _(context, i, n, k):
    u, ev = _put_for(context, n, i)
    puts = [e for e in ev if e["method"] == "PUT"]
    assert len(puts) >= k, "account %d was tried %d times, expected at least %d" % (i, len(puts), k)


@then('every check of the attempt holds only outcome and activeCount')
def _(context):
    for c in context.resp.json["checks"]:
        extra = set(c) - {"check", "outcome", "activeCount"}
        assert not extra, "a check holds more than outcome and activeCount: %s" % sorted(extra)


@then('the accounts of "{n:W}" were disabled before the status OFFBOARDED was set')
def _(context, n):
    p = P(context, n)
    off = [e["t"] for e in sim.idp_events(p) if e["kind"] == "PUT_STATUS" and e.get("status") == "OFFBOARDED"]
    assert off, "no OFFBOARDED status change was recorded"
    puts = []
    for u in p.recorded:
        puts += [e["t"] for e in sim.ur_events(p) if e["method"] == "PUT" and u.id in e["req"]["url"]]
    assert puts, "no account update was recorded"
    assert max(puts) <= min(off), "an account was updated after the status OFFBOARDED was set"


@then('the backend container has 1 CPU, 1 GiB of memory, restart policy "{pol}" and a stop grace period of {s:d} seconds')
def _(context, pol, s):
    r = ctx.docker("inspect", config.BACKEND_CONTAINER, "--format", "{{json .HostConfig}}\t{{json .Config.StopTimeout}}", check=True)
    hc, st = r.stdout.strip().split("\t")
    hc = json.loads(hc)
    assert hc["NanoCpus"] == 1000000000 or hc.get("CpuQuota") == hc.get("CpuPeriod"), "CPU limit is %s" % hc.get("NanoCpus")
    assert hc["Memory"] == 1024 ** 3, "memory limit is %s" % hc["Memory"]
    assert hc["RestartPolicy"]["Name"] == pol, "restart policy is %s" % hc["RestartPolicy"]
    assert st != "null" and int(st) == s, "stop timeout is %s" % st


def _psql(sql):
    r = ctx.docker("exec", config.POSTGRES_CONTAINER, "psql", "-U", config.POSTGRES_USER, "-d", config.POSTGRES_DB, "-At", "-c", sql, check=True)
    return [l for l in r.stdout.splitlines() if l.strip()]


@then('the database role "{role}" holds no UPDATE and no DELETE on any table')
def _(context, role):
    rows = _psql("select table_name, privilege_type from information_schema.role_table_grants "
                 "where grantee = '%s' and privilege_type in ('UPDATE','DELETE') and table_schema = 'public'" % role)
    assert not rows, "role %s holds %s" % (role, rows)


@then('the database role "{role}" holds no DELETE on any table and may execute "{fn}"')
def _(context, role, fn):
    rows = _psql("select table_name from information_schema.role_table_grants where grantee = '%s' and privilege_type = 'DELETE'" % role)
    assert not rows, "role %s may delete from %s" % (role, rows)
    ok = _psql("select has_function_privilege('%s', p.oid, 'EXECUTE') from pg_proc p where p.proname = '%s'" % (role, fn))
    assert ok and ok[0] == "t", "role %s may not execute %s: %s" % (role, fn, ok)


@then('the credential lists of "{n:W}" were read for the statuses "{statuses}"')
def _(context, n, statuses):
    ev = [e for e in sim.idp_events(P(context, n)) if e["kind"] == "LIST"]
    got = {e["query"].get("status") for e in ev}
    for s_ in statuses.split(","):
        assert s_ in got, "no list for status %s; lists were read for %s" % (s_, got)


@then('the killed call is younger than {n:d} seconds')
def _(context, n):
    age = time.time() - context.bg["started"]
    assert age < n, "the restart took %.0f seconds, so the lock may have lapsed; the next expectation is not valid" % age
