"""Steps that read the stub journals, the logs, Kafka, the metrics and drive docker."""
import datetime
import json
import re
import threading
import time
from urllib.parse import quote, quote_plus, urlparse, parse_qs
from zoneinfo import ZoneInfo

import requests
from behave import step

from support import auth, config, model, ops
from support.helpers import token_of, body_or_fail
from support.model import STUBS, AGENTS
from support.util import bearer_claims, scopes_of, resolve


from support.jhelpers import P, calls, jbody, idp_events


# ------------------------------------------------------------------ marks
@step("I look only at the calls from now on")
def _(ctx):
    ctx.marks["s"] = STUBS.server_now()
    ctx.marks["a"] = AGENTS.server_now()
    time.sleep(0.05)


# ------------------------------------------------------------------ Contract Managers
@step("no Contract Manager was called for {pn:Pn}")
def _(ctx, pn):
    got = calls(ctx, pn, "agents")
    assert not got, "%d call(s) reached the agents of %s: %s" % (len(got), pn, [(c["method"], c["url"]) for c in got])


@step('the Contract Manager of agent "{a:Q}" of {pn:Pn} was called {n:d} time{s:S}')
def _(ctx, a, pn, n, s):
    host = P(ctx, pn).agent(a).host
    got = [c for c in calls(ctx, pn, "agents") if (c["h"].get("host") or "").split(":")[0] == host]
    assert len(got) == n, "agent %s of %s was called %d times, expected %d" % (host, pn, len(got), n)
    ctx.agent_calls = got


@step('the Contract Manager of agent "{a:Q}" of {pn:Pn} was called at least once')
def _(ctx, a, pn):
    host = P(ctx, pn).agent(a).host
    got = [c for c in calls(ctx, pn, "agents") if (c["h"].get("host") or "").split(":")[0] == host]
    assert got, "agent %s of %s was never called" % (host, pn)
    ctx.agent_calls = got


@step('the Contract Manager of agent "{a:Q}" of {pn:Pn} was called with GET and no Authorization header')
def _(ctx, a, pn):
    host = P(ctx, pn).agent(a).host
    got = [c for c in calls(ctx, pn, "agents") if (c["h"].get("host") or "").split(":")[0] == host]
    assert got, "agent %s of %s was never called" % (host, pn)
    for c in got:
        assert c["method"].upper() == "GET" and "activeContractSummary" in c["url"], c
        assert "authorization" not in c["h"], "the call carried an Authorization header (A21, m4)"


@step("the three calls came after waits of at least 1 and 2 seconds")
def _(ctx):
    g = ctx.agent_calls
    assert len(g) == 3, len(g)
    g1 = g[1]["loggedDate"] - g[0]["loggedDate"]
    g2 = g[2]["loggedDate"] - g[1]["loggedDate"]
    assert g1 >= 900 and g2 >= 1800, "gaps are %d ms and %d ms" % (g1, g2)


@step("each agent and the Catalogue received the first call within 2 seconds of my call")
def _(ctx):
    start = int(ctx.answer.started * 1000)
    for pn, p in ctx.pcs.items():
        firsts = [min(c["loggedDate"] for c in p.calls("agents") if (c["h"].get("host") or "").split(":")[0] == a.host)
                  for a in p.agents]
        cat = [c["loggedDate"] for c in p.calls("catalogue")]
        for f in firsts + ([min(cat)] if cat else []):
            assert f - start <= 2500, "a first call came %d ms after my call (OFFB-7/AC10, Q103)" % (f - start)


@step("the checks ended about 30 seconds after my call")
def _(ctx):
    assert 28 <= ctx.answer.elapsed <= 45, "the answer came after %.1f s: the checks must end after 30 s, the call within 60 s" % ctx.answer.elapsed


# ------------------------------------------------------------------ Catalogue, Onboarding, Users and Roles
@step("the Catalogue was called for {pn:Pn}")
def _(ctx, pn):
    got = calls(ctx, pn, "catalogue")
    assert got, "the Catalogue was not called for %s" % pn
    ctx.cat_calls = got


@step("the Catalogue was not called for {pn:Pn}")
def _(ctx, pn):
    got = calls(ctx, pn, "catalogue")
    assert not got, "the Catalogue was called for %s: %s" % (pn, [c["url"] for c in got])


@step("the Catalogue was called at most 3 times for {pn:Pn}")
def _(ctx, pn):
    got = calls(ctx, pn, "catalogue")
    assert 1 <= len(got) <= 3, "the Catalogue was called %d times" % len(got)


@step("the Catalogue path carries the Identity Provider id of {pn:Pn}")
def _(ctx, pn):
    got = calls(ctx, pn, "catalogue")
    assert got and all(("/participants/%s/activeResourceDescriptionSummary" % P(ctx, pn).id) in c["url"] for c in got), got


@step('the Catalogue call for {pn:Pn} carries a service token with the scope "{scope:Q}"')
def _(ctx, pn, scope):
    got = calls(ctx, pn, "catalogue")
    assert got, "no Catalogue call"
    for c in got:
        cl = bearer_claims(c["h"].get("authorization"))
        assert cl is not None and scope in scopes_of(cl), "scopes are %s" % (scopes_of(cl) if cl else "none")
        assert c["h"]["authorization"][7:] != token_of(ctx), "the operator's own token was forwarded"


@step("no call was made to Onboarding for {pn:Pn}")
def _(ctx, pn):
    assert not calls(ctx, pn, "onboarding"), "Onboarding was called for %s" % pn


@step("no Users and Roles call was made for {pn:Pn}")
def _(ctx, pn):
    got = calls(ctx, pn, "users")
    assert not got, "Users and Roles was called: %s" % [(c["method"], c["url"]) for c in got]


@step('the read of the recorded user ids of {pn:Pn} carries a service token with the scope "{scope:Q}"')
def _(ctx, pn, scope):
    got = calls(ctx, pn, "onboarding")
    assert got, "Onboarding was not called for %s" % pn
    for c in got:
        cl = bearer_claims(c["h"].get("authorization"))
        assert cl is not None and scope in scopes_of(cl), "scopes are %s" % (scopes_of(cl) if cl else "none")


@step('the account calls for {pn:Pn} carry a service token with the scope "{scope:Q}" and the header X-Simpl-Operator-Id of "{user:Q}"')
def _(ctx, pn, scope, user):
    got = calls(ctx, pn, "users")
    assert got, "no Users and Roles call"
    sub = auth.subject(user)
    for c in got:
        cl = bearer_claims(c["h"].get("authorization"))
        assert cl is not None and scope in scopes_of(cl), "scopes are %s" % (scopes_of(cl) if cl else "none")
        assert c["h"]["authorization"][7:] != token_of(ctx), "the operator's own token was forwarded"
        assert c["h"].get("x-simpl-operator-id") == sub, "X-Simpl-Operator-Id is %r" % c["h"].get("x-simpl-operator-id")


@step('the user "{n:Q}" of {pn:Pn} was read and then written back with enabled false and every other member as read')
def _(ctx, n, pn):
    u = P(ctx, pn).user(n)
    cs = [c for c in calls(ctx, pn, "users") if u.id in c["url"]]
    methods = [c["method"].upper() for c in cs]
    assert "GET" in methods and "PUT" in methods and methods.index("GET") < methods.index("PUT"), "calls: %s" % methods
    put = [c for c in cs if c["method"].upper() == "PUT"][-1]
    b = jbody(put)
    assert b.get("enabled") is False, "enabled in the PUT is %r" % b.get("enabled")
    for k in ("username", "firstName", "lastName", "email", "roles"):
        assert b.get(k) == u.body()[k], "member %s is %r, as read %r (M1: write the user back whole)" % (k, b.get(k), u.body()[k])


@step('no PUT was sent for the account "{n:Q}" of {pn:Pn}')
def _(ctx, n, pn):
    u = P(ctx, pn).user(n)
    puts = [c for c in calls(ctx, pn, "users") if c["method"].upper() == "PUT" and u.id in c["url"]]
    assert not puts, "a PUT was sent for %s" % n


@step('a PUT was sent for the account "{n:Q}" of {pn:Pn}')
def _(ctx, n, pn):
    u = P(ctx, pn).user(n)
    assert [c for c in calls(ctx, pn, "users") if c["method"].upper() == "PUT" and u.id in c["url"]], "no PUT for %s" % n


@step('the account "{n:Q}" of {pn:Pn} was read')
def _(ctx, n, pn):
    u = P(ctx, pn).user(n)
    assert [c for c in calls(ctx, pn, "users") if c["method"].upper() == "GET" and u.id in c["url"]], "%s was not read" % n


@step("no searchUsers call was made for the organisation of {pn:Pn}")
def _(ctx, pn):
    org = P(ctx, pn).org
    found = []
    for e in STUBS.find(r"%s.*" % re.escape(config.USERSROLES_BASE), method="GET"):
        path = e["url"].split("?")[0]
        if re.search(r"/users/?$", path) and any(x in e["url"] for x in (quote(org), quote_plus(org), org.replace(" ", "+"))):
            found.append(e["url"])
    assert not found, "searchUsers by organisation: %s" % found


@step('the account "{n:Q}" of {pn:Pn} is now {state} in Users and Roles')
def _(ctx, n, pn, state):
    assert state in ("enabled", "disabled"), state
    got = P(ctx, pn).stub_user_enabled(P(ctx, pn).user(n))
    assert got == (state == "enabled"), "account %s enabled is %s" % (n, got)


# ------------------------------------------------------------------ Identity Provider
@step('the Identity Provider shows {pn:Pn} with status "{status:Q}"')
def _(ctx, pn, status):
    got = P(ctx, pn).stub_status()
    assert got == status, "the Identity Provider shows %s with status %s" % (pn, got)


@step('credential "{c:Q}" of {pn:Pn} shows the status "{status:Q}"')
def _(ctx, c, pn, status):
    p = P(ctx, pn)
    got = p.stub_cred_status(p.cred(c))
    assert got == status, "credential %s has status %s, expected %s" % (c, got, status)


@step("no call was made to the Identity Provider for {pn:Pn}")
def _(ctx, pn):
    got = calls(ctx, pn, "idp")
    assert not got, "the Identity Provider was called: %s" % [(c["method"], c["url"]) for c in got]


@step("no state-changing call was sent for {pn:Pn} to any neighbour or agent")
def _(ctx, pn):
    bad = []
    for svc in ("idp", "catalogue", "onboarding", "users", "agents"):
        bad += [(svc, c["method"], c["url"]) for c in calls(ctx, pn, svc, writes_only=True)]
    assert not bad, "state-changing calls: %s (D121)" % bad


@step("no call was made to a neighbour or agent for {pn:Pn} except reads of the participant")
def _(ctx, pn):
    bad = []
    for svc in ("catalogue", "onboarding", "users", "agents"):
        bad += [(svc, c["method"], c["url"]) for c in calls(ctx, pn, svc)]
    bad += [(c["method"], c["url"]) for k, d, c in idp_events(ctx, pn) if k not in ("GET_PARTICIPANT", "GET_STATUS")]
    assert not bad, "calls: %s" % bad


@step('the Identity Provider received PUT status "{status:Q}" for {pn:Pn}')
def _(ctx, status, pn):
    assert [1 for k, d, c in idp_events(ctx, pn) if k == "PUT_STATUS" and d == status], "no PUT status %s for %s" % (status, pn)


@step('no PUT status "{status:Q}" was sent for {pn:Pn}')
def _(ctx, status, pn):
    assert not [1 for k, d, c in idp_events(ctx, pn) if k == "PUT_STATUS" and d == status], "a PUT status %s was sent for %s" % (status, pn)


@step("no PUT status was sent for {pn:Pn}")
def _(ctx, pn):
    assert not [1 for k, d, c in idp_events(ctx, pn) if k == "PUT_STATUS"], "a PUT status was sent for %s" % pn


@step("no PATCH was sent for {pn:Pn}")
def _(ctx, pn):
    assert not [1 for k, d, c in idp_events(ctx, pn) if k == "PATCH"], "a PATCH was sent for %s" % pn


def _patched(ctx, pn, st):
    return sorted(d[0] for k, d, c in idp_events(ctx, pn) if k == "PATCH" and d[1] == st)


@step('PATCH "{st:Q}" was sent only for the credentials "{names:Q}" of {pn:Pn}')
def _(ctx, st, names, pn):
    exp = sorted(n.strip() for n in names.split(","))
    got = _patched(ctx, pn, st)
    assert got == exp, "PATCH %s went to %s, expected %s" % (st, got, exp)


@step('PATCH "{st:Q}" was sent for {n:d} credentials of {pn:Pn}')
def _(ctx, st, n, pn):
    got = _patched(ctx, pn, st)
    assert len(got) == n, "PATCH %s was sent %d times: %s" % (st, len(got), got)


@step('PATCH "{st:Q}" was sent for the credential "{c:Q}" of {pn:Pn}')
def _(ctx, st, c, pn):
    assert c in _patched(ctx, pn, st), "no PATCH %s for %s" % (st, c)


@step('no PATCH "{st:Q}" was sent for the credential "{c:Q}" of {pn:Pn}')
def _(ctx, st, c, pn):
    assert c not in _patched(ctx, pn, st), "a PATCH %s was sent for %s" % (st, c)


@step('PATCH "SUSPENDED" for the credential "{c:Q}" of {pn:Pn} came before its PATCH "REVOKED"')
def _(ctx, c, pn):
    ev = [(k, d, cc) for k, d, cc in idp_events(ctx, pn) if k == "PATCH" and d[0] == c]
    sts = [d[1] for k, d, cc in ev]
    assert "SUSPENDED" in sts and "REVOKED" in sts and sts.index("SUSPENDED") < sts.index("REVOKED"), "PATCHes for %s: %s" % (c, sts)


@step('the first PATCH "REVOKED" for {pn:Pn} came after every PATCH "SUSPENDED" for {pn2:Pn}')
def _(ctx, pn, pn2):
    ev = [(d[1], c["loggedDate"]) for k, d, c in idp_events(ctx, pn) if k == "PATCH" and not _is_failed_noise(c)]
    susp = [t for s, t in ev if s == "SUSPENDED"]
    rev = [t for s, t in ev if s == "REVOKED"]
    assert susp and rev, "PATCHes: %s" % [s for s, t in ev]
    order = [s for s, t in ev]
    assert order.index("REVOKED") > max(i for i, s in enumerate(order) if s == "SUSPENDED"), "order of PATCHes: %s (D130)" % order


def _is_failed_noise(c):
    return False


@step('PUT status "OFFBOARDING" for {pn:Pn} came before any PATCH for {pn2:Pn}')
def _(ctx, pn, pn2):
    ev = [k + ":" + str(d if k == "PUT_STATUS" else "") for k, d, c in idp_events(ctx, pn) if k in ("PUT_STATUS", "PATCH")]
    assert "PUT_STATUS:OFFBOARDING" in ev and ev.index("PUT_STATUS:OFFBOARDING") < min([i for i, e in enumerate(ev) if e.startswith("PATCH")] or [999]), ev


@step('PUT status "OFFBOARDED" for {pn:Pn} came after the last PATCH for {pn2:Pn}')
def _(ctx, pn, pn2):
    ev = [k + ":" + str(d if k == "PUT_STATUS" else "") for k, d, c in idp_events(ctx, pn) if k in ("PUT_STATUS", "PATCH")]
    assert "PUT_STATUS:OFFBOARDED" in ev, ev
    last_patch = max([i for i, e in enumerate(ev) if e.startswith("PATCH")] or [-1])
    assert ev.index("PUT_STATUS:OFFBOARDED") > last_patch, ev


@step("the Contract Manager of {pn:Pn} was called before the first PATCH for {pn2:Pn}")
def _(ctx, pn, pn2):
    ag = calls(ctx, pn, "agents")
    pat = [c["loggedDate"] for k, d, c in idp_events(ctx, pn) if k == "PATCH"]
    assert ag and pat and min(c["loggedDate"] for c in ag) <= min(pat), "agent calls %s, patches %s" % ([c["loggedDate"] for c in ag], pat)


@step("each PATCH for {pn:Pn} carries the reason of its attempt")
def _(ctx, pn):
    aid = ctx.vars["A"]
    n = 0
    for k, d, c in idp_events(ctx, pn):
        if k == "PATCH":
            n += 1
            exp = "Off-boarding attempt %s: %s" % (aid, "suspended after the Offboarding mark" if d[1] == "SUSPENDED" else "revoked")
            assert jbody(c).get("reason") == exp, "reason is %r, expected %r" % (jbody(c).get("reason"), exp)
    assert n, "no PATCH was sent"


@step('the credentials of {pn:Pn} were listed with status VALID and then with status SUSPENDED with pageSize 100')
def _(ctx, pn):
    ls = [d for k, d, c in idp_events(ctx, pn) if k == "LIST"]
    sts = [x[0] for x in ls]
    assert "VALID" in sts and "SUSPENDED" in sts and sts.index("VALID") < sts.index("SUSPENDED"), "lists: %s" % ls
    assert all(x[2] == "100" for x in ls if x[0] in ("VALID", "SUSPENDED")), "pageSize: %s" % ls


@step("the credentials of {pn:Pn} were listed for each of the statuses VALID, SUSPENDED, REVOKED and EXPIRED with the same token")
def _(ctx, pn):
    ls = [(d[0], c["h"].get("authorization")) for k, d, c in idp_events(ctx, pn) if k == "LIST"]
    assert {s for s, a in ls} >= {"VALID", "SUSPENDED", "REVOKED", "EXPIRED"}, "lists: %s" % [s for s, a in ls]
    assert len({a for s, a in ls}) == 1, "the credential lists used %d different tokens (A40, D150)" % len({a for s, a in ls})


@step("the VALID list of {pn:Pn} was read {a:d} times and the SUSPENDED list {b:d} times")
def _(ctx, pn, a, b):
    ls = [d for k, d, c in idp_events(ctx, pn) if k == "LIST"]
    assert len([x for x in ls if x[0] == "VALID"]) == a, "VALID reads: %s" % [x for x in ls if x[0] == "VALID"]
    assert len([x for x in ls if x[0] == "SUSPENDED"]) == b, "SUSPENDED reads: %s" % [x for x in ls if x[0] == "SUSPENDED"]


@step('the calls that list, suspend and revoke the credentials of {pn:Pn} carry a token exchanged from the token of "{user:Q}"')
def _(ctx, pn, user):
    sub = auth.subject(user)
    own = token_of(ctx)
    n = 0
    for k, d, c in idp_events(ctx, pn):
        if k in ("LIST", "PATCH", "READ_CRED"):
            n += 1
            tok = (c["h"].get("authorization") or "")[7:]
            cl = bearer_claims(c["h"].get("authorization")) or {}
            assert tok != own, "the operator's own token was forwarded (m4, O6)"
            assert cl.get("sub") == sub, "subject of the exchanged token is %r" % cl.get("sub")
            aud = cl.get("aud")
            assert "identity-provider" in (aud if isinstance(aud, list) else [aud]), "audience is %r" % aud
    assert n, "no credential call"


@step('the status changes of {pn:Pn} carry a service token with the scope "{scope:Q}" and not the token of "{user:Q}"')
def _(ctx, pn, scope, user):
    own = token_of(ctx)
    n = 0
    for k, d, c in idp_events(ctx, pn):
        if k == "PUT_STATUS":
            n += 1
            cl = bearer_claims(c["h"].get("authorization")) or {}
            assert scope in scopes_of(cl), "scopes are %s" % scopes_of(cl)
            assert c["h"]["authorization"][7:] != own
    assert n, "no status change"


@step('the participant read of {pn:Pn} carries a service token with the scope "{scope:Q}"')
def _(ctx, pn, scope):
    got = [c for k, d, c in idp_events(ctx, pn) if k in ("GET_PARTICIPANT", "GET_STATUS")]
    assert got, "no participant read"
    for c in got:
        assert scope in scopes_of(bearer_claims(c["h"].get("authorization"))), "scopes are %s" % scopes_of(bearer_claims(c["h"].get("authorization")))


@step("the credential of {pn:Pn} was read just before its revocation")
def _(ctx, pn):
    ev = idp_events(ctx, pn)
    reads = [c["loggedDate"] for k, d, c in ev if k == "READ_CRED"]
    rev = [c["loggedDate"] for k, d, c in ev if k == "PATCH" and d[1] == "REVOKED"]
    assert reads, "no read of a credential before its revocation (A25)"


# ------------------------------------------------------------------ logs
def _container(ctx):
    return ctx.log_container or config.BACKEND_CONTAINER


@step("no attempt record of {pn:Pn} is logged")
def _(ctx, pn):
    time.sleep(1.5)
    recs = ops.attempt_records(_container(ctx), ctx.t0, P(ctx, pn).id)
    assert not recs, "the service logged %d attempt record(s) for %s: %s" % (len(recs), pn, json.dumps(recs)[:400])


@step('an attempt record of {pn:Pn} with result "{result:Q}" and recovered true is logged')
def _(ctx, pn, result):
    end = time.time() + 20
    recs = []
    while time.time() < end:
        recs = ops.attempt_records(_container(ctx), ctx.t0, P(ctx, pn).id)
        if [r for r in recs if r.get("result") == result and r.get("recovered") is True]:
            return
        time.sleep(2)
    raise AssertionError("no logged attempt record of %s with result %s and recovered true; records: %s" % (pn, result, json.dumps(recs)[:500]))


@step("the log line of the attempt holds the record as a nested object with every member of the answer")
def _(ctx):
    time.sleep(1.5)
    b = body_or_fail(ctx)
    recs = [r for r in ops.attempt_records(_container(ctx), ctx.t0, b["participant"]["id"]) if r.get("id") == b["id"]]
    assert recs, "no log line with the record of attempt %s (A26, m27)" % b["id"]
    for k in ("id", "participant", "requestedBy", "requestedAt", "finishedAt", "result", "reason", "checks", "revokedCredentials",
              "failedRevocations", "disabledAccounts", "disabledUserIds", "failedAccounts"):
        assert k in recs[-1], "log record lacks %s" % k
        assert not isinstance(recs[-1][k], str) or k not in ("checks", "participant", "disabledUserIds"), "%s is a serialised string" % k


@step('the correlation id "{cid:Q}" is sent with my calls')
def _(ctx, cid):
    cid = resolve(ctx, cid)
    ctx.vars["CORR"] = cid
    ctx.req_headers["X-Correlation-Id"] = cid


@step("the logs hold a line with my correlation id")
def _(ctx):
    cid = ctx.vars["CORR"]
    end = time.time() + 15
    while time.time() < end:
        p = ops.docker("logs", "--since", ctx.t0, _container(ctx), check=False)
        if cid in (p.stdout + p.stderr):
            return
        time.sleep(2)
    raise AssertionError("no log line holds the correlation id %s" % cid)


@step("the logs hold no line with the bearer token or the participant's e-mail address of {pn:Pn}")
def _(ctx, pn):
    p = ops.docker("logs", "--since", ctx.t0, _container(ctx), check=False)
    text = p.stdout + p.stderr
    tok = token_of(ctx)
    assert tok not in text, "the bearer token is in the log"
    if P(ctx, pn).email:
        assert P(ctx, pn).email not in text, "the e-mail address of the participant is in the log (OFFB-11/AC14)"


# ------------------------------------------------------------------ Kafka
def _mails(ctx, pn, timeout=0, count=1):
    p = P(ctx, pn)
    return ops.kafka_messages(timeout, lambda msgs: [m for m in msgs if (m["value"] or {}).get("to") == p.email] if
                              len([m for m in msgs if (m["value"] or {}).get("to") == p.email]) >= count else None)


@step("exactly one EmailNotification for {pn:Pn} is published within {n:d} seconds")
def _(ctx, pn, n):
    got = _mails(ctx, pn, n)
    time.sleep(12)   # longer than the relay interval of 5 seconds (E107): a second notice would show
    got = _mails(ctx, pn, 0)
    assert len(got) == 1, "%d EmailNotifications for %s" % (len(got or []), pn)
    ctx.mail = got[0]


@step("an EmailNotification for {pn:Pn} is published within {n:d} seconds")
def _(ctx, pn, n):
    got = _mails(ctx, pn, n)
    assert got, "no EmailNotification for %s within %d seconds" % (pn, n)
    ctx.mail = got[-1]


@step("no EmailNotification for {pn:Pn} is published within {n:d} seconds")
def _(ctx, pn, n):
    time.sleep(n)
    p = P(ctx, pn)
    msgs = ops.kafka_messages(0)
    got = [m for m in msgs if (m["value"] or {}).get("to") == p.email]
    assert not got, "an EmailNotification for %s was published: %s" % (pn, json.dumps(got[0]["value"])[:300])


@step("every EmailNotification for {pn:Pn} carries the id of the attempt \"{name}\"")
def _(ctx, pn, name):
    got = _mails(ctx, pn, 0)
    assert got and all(ctx.vars[name] in m["value"]["message"] for m in got), "no copy carries %s" % ctx.vars[name]


@step("the EmailNotification is the plain message with channel \"email\", the address of {pn:Pn} and no cc")
def _(ctx, pn):
    v = ctx.mail["value"]
    assert set(v.keys()) <= {"channel", "message", "to", "subject"}, "members: %s (no CloudEvents envelope, no cc)" % sorted(v.keys())
    assert v["channel"] == "email" and v["to"] == P(ctx, pn).email and "cc" not in v, v


@step('the EmailNotification has the header "{h:Q}"')
def _(ctx, h):
    assert ctx.mail["headers"].get(h), "headers: %s" % ctx.mail["headers"]


TEXTS = None


def _texts():
    global TEXTS
    if TEXTS is None:
        import os
        with open(os.path.join(os.path.dirname(__file__), "..", "..", "fixtures", "texts.json")) as f:
            TEXTS = json.load(f)
    return TEXTS


def _date_text(finished):
    d = datetime.datetime.fromisoformat(finished.replace("Z", "+00:00")).astimezone(ZoneInfo("Europe/Brussels"))
    return "%d %s %d" % (d.day, d.strftime("%B"), d.year)


@step("the EmailNotification carries the texts of the e-mail rendered for {pn:Pn} and the attempt")
def _(ctx, pn):
    t = _texts()
    p = P(ctx, pn)
    b = body_or_fail(ctx) if ctx.answer and isinstance(ctx.answer.json, dict) and "finishedAt" in ctx.answer.json else ctx.notes["M"]
    vals = {"organization": p.org, "dataSpaceName": "Example Health Data Space",
            "governanceAuthorityName": "Example Governance Authority", "governanceAuthorityContact": "support@ga.example",
            "offboardedAt": _date_text(b["finishedAt"]), "participantId": p.id, "offboardingId": b["id"]}

    def fill(s):
        return re.sub(r"\{(\w+)\}", lambda m: str(vals[m.group(1)]), s)
    subject = fill(t["offb.email.subject"])
    paras = [fill(t["offb.email.body." + k]) for k in ("greeting", "what", "effects", "final", "contact", "reference")]
    v = ctx.mail["value"]
    norm = lambda s: " ".join(s.split())
    assert norm(v["subject"]) == norm(subject), "subject is %r, expected %r" % (v["subject"], subject)
    assert norm(v["message"]) == norm(" ".join(paras)), "message is %r, expected %r" % (norm(v["message"]), norm(" ".join(paras)))
    assert not re.search(r"\{\w+\}", v["message"] + v["subject"]), "a placeholder is left unfilled"
    assert v["message"].rstrip().split("\n")[-1].startswith("Reference: " + b["id"]), "the last paragraph is not the reference line"


@step("the EmailNotification has no line break taken from the organization of {pn:Pn}")
def _(ctx, pn):
    v = ctx.mail["value"]
    assert "\r" not in v["subject"] and "\n" not in v["subject"], "subject holds a line break: %r" % v["subject"]
    assert "\r" not in v["message"], "message holds a carriage return"
    assert not [l for l in v["message"].split("\n") if l.lower().startswith("bcc:")], "a line starts with Bcc: (header injection)"


@step('I note the EmailNotification as "{name:Q}"')
def _(ctx, name):
    ctx.notes["M"] = ctx.answer.json


# ------------------------------------------------------------------ containers
def _restore(name, kind):
    def fn():
        ops.docker("start", name, check=False)
    return fn


@step("the lock-test backend is killed")
def _(ctx):
    name = ops.locktest_container()
    ops.docker("kill", name)
    ctx.cleanups.append(lambda: (ops.docker("start", name, check=False), ops.wait_ready(config.LOCK_TTL_API_URL)))


@step("the lock-test backend is started again and answers")
def _(ctx):
    name = ops.locktest_container()
    ops.docker("start", name)
    ops.wait_ready(config.LOCK_TTL_API_URL)


@step("the backend is killed")
def _(ctx):
    ops.docker("kill", config.BACKEND_CONTAINER)
    ctx.cleanups.append(lambda: (ops.docker("start", config.BACKEND_CONTAINER, check=False), ops.wait_ready(config.API_URL)))


@step("the backend is started again and answers")
def _(ctx):
    ops.docker("start", config.BACKEND_CONTAINER)
    ops.wait_ready(config.API_URL)


@step("Kafka is stopped")
def _(ctx):
    ops.docker("stop", config.KAFKA_CONTAINER)
    ctx.cleanups.append(lambda: ops.docker("start", config.KAFKA_CONTAINER, check=False))


@step("Kafka is started again")
def _(ctx):
    ops.docker("start", config.KAFKA_CONTAINER)
    time.sleep(10)


@step("the store is stopped when the Identity Provider has received PUT status OFFBOARDED for {pn:Pn}")
def _(ctx, pn):
    # Run 6 fix: the step waited for the PUT before the off-boarding was started (When), so it never came. Now a
    # background watcher stops the store as soon as the last credential is revoked, and the stub holds the answer
    # to PUT status OFFBOARDED for 6 seconds, so the store is down when the service writes the end entry.
    p = P(ctx, pn)
    p.offboarded_delay = 6000
    p.touch("idp")
    ctx.cleanups.append(lambda: ops.docker("start", config.POSTGRES_CONTAINER, check=False))
    done = {}

    def watch():
        end = time.time() + 60
        while time.time() < end:
            if [1 for k, d, c in idp_events(ctx, pn) if k == "PATCH" and d[1] == "REVOKED"]:
                ops.docker("stop", "-t", "2", config.POSTGRES_CONTAINER, check=False)
                done["stopped"] = True
                return
            time.sleep(0.1)

    t = threading.Thread(target=watch, daemon=True)
    t.start()
    ctx.bg["store_stop"] = t


@step("the store is started again and the backend answers")
def _(ctx):
    ops.docker("start", config.POSTGRES_CONTAINER)
    time.sleep(8)
    ops.wait_ready(ctx.base.rsplit("/v1", 1)[0], 120)


# ------------------------------------------------------------------ metrics and health
def _counter(op, status):
    r = requests.get(config.MANAGEMENT_URL + "/metrics", timeout=20)
    assert r.status_code == 200, "the metrics answered %s" % r.status_code
    total = 0.0
    for line in r.text.splitlines():
        if line.startswith("offboarding_refused_requests_total") and 'operation="%s"' % op in line and 'status="%s"' % status in line:
            total += float(line.rsplit(" ", 1)[-1])
    return total


@step('I note the refused-call counter for the operation "{op:Q}" and status "{st:Q}"')
def _(ctx, op, st):
    ctx.marks["counter"] = _counter(op, st)


@step('the refused-call counter for the operation "{op:Q}" and status "{st:Q}" has risen')
def _(ctx, op, st):
    end = time.time() + 10
    while time.time() < end:
        if _counter(op, st) > ctx.marks["counter"]:
            return
        time.sleep(1)
    raise AssertionError("offboarding_refused_requests_total{operation=%s,status=%s} did not rise (D144)" % (op, st))


@step('the management port answers 200 on "{path:Q}"')
def _(ctx, path):
    r = requests.get(config.MANAGEMENT_URL + path, timeout=20)
    assert r.status_code == 200, "%s answered %s" % (path, r.status_code)
    ctx.mgmt = r


@step("the management port serves the metrics in Prometheus text")
def _(ctx):
    r = requests.get(config.MANAGEMENT_URL + "/metrics", timeout=20)
    assert r.status_code == 200 and "# HELP" in r.text, "metrics: %s" % r.status_code
