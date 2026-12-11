"""Steps that set up participants and neighbours (stubs), and the forced-request calls."""
import datetime
import json
import re
import threading
import time
from zoneinfo import ZoneInfo

import requests
from behave import step

from support import api, auth, config, model, ops
from support.model import Participant, User, Agent, Cred, AGENTS
from support.util import new_cred_id, resolve

from support.helpers import do, offboard, pid, body_or_fail, member, DEFAULT_REASON, sync_all, token_of

NOANSWER = 15000   # a stub answer later than the 10 second call timeout


def mk(ctx, pn, **kw):
    p = Participant(pn)
    ctx.pcs[pn] = p
    ctx.vars[pn] = p.id
    for k, v in kw.items():
        setattr(p, k, v)
    return p


def P(ctx, pn="P"):
    return ctx.pcs[pn]


def passing(ctx, pn, roles, catalogue):
    p = mk(ctx, pn, roles=roles, catalogue=catalogue)
    p.add_agent("a")
    p.default_creds()
    return p


# ------------------------------------------------------------------ participants
@step("{pn:Pn} is an ACTIVE consumer whose checks pass")
def _(ctx, pn):
    passing(ctx, pn, ["CONSUMER"], None)


@step("{pn:Pn} is an ACTIVE provider whose checks pass")
def _(ctx, pn):
    passing(ctx, pn, ["PROVIDER"], {"active": 0})


@step("{pn:Pn} is an ACTIVE provider and consumer whose checks pass")
def _(ctx, pn):
    passing(ctx, pn, ["PROVIDER", "CONSUMER"], {"active": 0})


@step("participant {pn:Pn} is ACTIVE")
def _(ctx, pn):
    mk(ctx, pn)


@step("participant {pn:Pn} is ACTIVE with participantRoles {roles}")
def _(ctx, pn, roles):
    rs = [r for r in ("PROVIDER", "CONSUMER") if r in roles]
    p = mk(ctx, pn, roles=rs)
    p.add_agent("a")
    p.default_creds()


@step('participant {pn:Pn} has the status "{status:Q}"')
def _(ctx, pn, status):
    p = mk(ctx, pn, status=status)
    if status != "OFFBOARDED":
        p.add_agent("a", cm={"agreements": 1, "negotiations": 0})
        p.default_creds()


@step("the store holds {n:d} older open attempts whose participant the Identity Provider does not know")
def _(ctx, n):
    # REG-005: attempts whose status read keeps failing (the stub answers 404 for these ids) must not hold back the
    # recovery of newer attempts. They get an end entry again when the scenario ends, so later scenarios start clean.
    ids = [model.new_uuid() for _ in range(n)]
    parts = ["dead0000-%s" % i[9:] for i in ids]
    rows = ", ".join(
        "('%s', '%s', 'earlier-operator', now() - interval '2 hours' + interval '%d seconds', "
        "'Open attempt of an unknown participant (test data, REG-005).', '[]'::jsonb, true, now() - interval '1 hour')"
        % (a, p, k) for k, (a, p) in enumerate(zip(ids, parts)))
    sql = ("INSERT INTO attempt_start (id, participant_id, requested_by, requested_at, reason, checks, checks_passed, "
           "lock_expires_at) VALUES " + rows + ";")
    psql = lambda q: ops.docker("exec", config.POSTGRES_CONTAINER, "psql", "-U", "postgres", "-d", "offboarding",
                                "-v", "ON_ERROR_STOP=1", "-c", q, timeout=60)
    psql(sql)

    def close():
        psql("INSERT INTO attempt_end (attempt_id, participant_id, result, participant_status, finished_at, "
             "interruption_reason) SELECT s.id, s.participant_id, 'INTERRUPTED', 'OFFBOARDING', now(), 'test data' "
             "FROM attempt_start s LEFT JOIN attempt_end e ON e.attempt_id = s.id "
             "WHERE e.attempt_id IS NULL AND s.id IN (%s);" % ", ".join("'%s'" % a for a in ids))
    ctx.add_cleanup(close)


@step('participant {pn:Pn} has the status "OFFBOARDING" after an interrupted attempt whose checks passed')
def _(ctx, pn):
    # OFFB-9/AC2, AC3, AC9 start "after an interrupted attempt": a repeat skips the checks only when the store holds
    # an attempt of P whose checks passed (OFFB-9 note m22, D148). The earlier attempt is written into the store as
    # test data (run 6 fix: the stub status alone made the service run the checks, as m22 says it must).
    p = mk(ctx, pn, status="OFFBOARDING")
    p.add_agent("a", cm={"agreements": 1, "negotiations": 0})
    p.default_creds()
    aid = model.new_uuid()
    sql = (
        "INSERT INTO attempt_start (id, participant_id, requested_by, requested_at, reason, checks, checks_passed, "
        "lock_expires_at) VALUES ('%(a)s', '%(p)s', 'earlier-operator', now() - interval '1 hour', "
        "'Earlier attempt, interrupted (test data).', '[]'::jsonb, true, now() - interval '59 minutes'); "
        "INSERT INTO attempt_end (attempt_id, participant_id, result, participant_status, finished_at, "
        "interruption_reason) VALUES ('%(a)s', '%(p)s', 'INTERRUPTED', 'OFFBOARDING', now() - interval '59 minutes', "
        "'test data');") % {"a": aid, "p": p.id}
    ops.docker("exec", config.POSTGRES_CONTAINER, "psql", "-U", "postgres", "-d", "offboarding", "-v", "ON_ERROR_STOP=1",
               "-c", sql, timeout=60)


@step("participant {pn:Pn} is the governance authority")
def _(ctx, pn):
    p = mk(ctx, pn, is_authority=True)
    p.add_agent("a")
    p.default_creds()


@step("no participant {pn:Pn} exists in the Identity Provider")
def _(ctx, pn):
    mk(ctx, pn, idp_known=False)


@step("{pn:Pn} has no applicantEmail")
def _(ctx, pn):
    P(ctx, pn).email = None


@step('{pn:Pn} has the organization "{org:Q}"')
def _(ctx, pn, org):
    P(ctx, pn).org = org.encode().decode("unicode_escape")


@step('{pn:Pn} has the applicantEmail "{mail:Q}"')
def _(ctx, pn, mail):
    # a unique address per participant, so that mails of earlier scenarios and runs on the topic are not counted
    p = P(ctx, pn)
    local, _, dom = mail.partition("@")
    p.email = "%s-%s@%s" % (local, p.id[:8], dom)


# ------------------------------------------------------------------ agents and Contract Managers
def _cm(ctx, pn, alias, cm, burn=False):
    p = P(ctx, pn)
    p.agent(alias).cm = cm
    p.touch("agents")
    if burn:
        p.burn_hosts = True


@step('the Contract Manager of agent "{a:Q}" of {pn:Pn} reports {n:d} agreement{s1:S} and {m:d} negotiation{s2:S}')
def _(ctx, a, pn, n, s1, m, s2):
    _cm(ctx, pn, a, {"agreements": n, "negotiations": m})


@step('the Contract Manager of agent "{a:Q}" of {pn:Pn} now reports {n:d} agreement{s1:S} and {m:d} negotiation{s2:S}')
def _(ctx, a, pn, n, s1, m, s2):
    _cm(ctx, pn, a, {"agreements": n, "negotiations": m})


@step('the Contract Manager of agent "{a:Q}" of {pn:Pn} does not answer')
def _(ctx, a, pn):
    _cm(ctx, pn, a, {"agreements": 0, "negotiations": 0, "delay": NOANSWER}, burn=True)


@step('the Contract Manager of agent "{a:Q}" of {pn:Pn} answers {code:d}')
def _(ctx, a, pn, code):
    _cm(ctx, pn, a, {"status": code}, burn=code >= 500)


@step('the Contract Manager of agent "{a:Q}" of {pn:Pn} answers 200 with a body without negotiations')
def _(ctx, a, pn):
    _cm(ctx, pn, a, {"bad": "missing_negotiations"})


@step('the Contract Manager of agent "{a:Q}" of {pn:Pn} answers 200 with a negative count')
def _(ctx, a, pn):
    _cm(ctx, pn, a, {"bad": "negative"})


@step('the Contract Manager of agent "{a:Q}" of {pn:Pn} times out on the first call and reports 0 agreements and 0 negotiations on the first retry')
def _(ctx, a, pn):
    _cm(ctx, pn, a, {"first_timeout": True, "agreements": 0, "negotiations": 0}, burn=True)


@step('the Contract Manager of agent "{a:Q}" of {pn:Pn} resets the connection')
def _(ctx, a, pn):
    _cm(ctx, pn, a, {"fault": "CONNECTION_RESET_BY_PEER"}, burn=True)


@step('{pn:Pn} has an agent "{a:Q}" whose Contract Manager reports {n:d} agreement{s1:S} and {m:d} negotiation{s2:S}')
def _(ctx, pn, a, n, s1, m, s2):
    p = P(ctx, pn)
    ag = p.add_agent(a, cm={"agreements": n, "negotiations": m})
    p.creds.append(Cred(a, "VALID", a, ag.cred_id))


@step('{pn:Pn} has an agent "{a:Q}" whose latest credential is {status}')
def _(ctx, pn, a, status):
    p = P(ctx, pn)
    ag = p.add_agent(a, cm={"agreements": 0, "negotiations": 0})
    p.creds.append(Cred(a, status, a, ag.cred_id))


@step('{pn:Pn} has an agent "{a:Q}" that cannot be reached')
def _(ctx, pn, a):
    p = P(ctx, pn)
    host = "agent-gone-%s.example" % p.id[:8]
    ag = p.add_agent(a, cm=None, host=host, cred_id=new_cred_id())
    p.creds.append(Cred(a, "VALID", a, ag.cred_id))
    p.burn_hosts = False


@step("{pn:Pn} has no agent and no credential")
def _(ctx, pn):
    p = P(ctx, pn)
    p.agents, p.creds = [], []
    p.touch("agents")


@step("{pn:Pn} has no agent but holds an EXPIRED credential")
def _(ctx, pn):
    p = P(ctx, pn)
    p.agents = []
    p.creds = [Cred("e1", "EXPIRED", None)]


@step("{pn:Pn} has {n:d} agents whose latest credential is VALID and whose Contract Managers report 0 agreements and 0 negotiations")
def _(ctx, pn, n):
    p = P(ctx, pn)
    p.agents, p.creds = [], []
    for i in range(n):
        ag = p.add_agent("a%02d" % (i + 1), host=model.alloc_host())
        p.creds.append(Cred(ag.alias, "VALID", ag.alias, ag.cred_id))


@step('the agent "{a:Q}" of {pn:Pn} presents a certificate that is not one of the credentials of {pn2:Pn}')
def _(ctx, a, pn, pn2):
    p = P(ctx, pn)
    ag = p.agent(a)
    old = ag.cred_id
    ag.cred_id = new_cred_id()
    for c in p.creds:
        if c.id == old:
            c.id = ag.cred_id


@step('the circuit breaker of the agent "{a:Q}" of {pn:Pn} is open')
def _(ctx, a, pn):
    p = P(ctx, pn)
    host = p.agent(a).host
    p.burn_hosts = True
    for i in range(5):
        q = Participant("B%d" % i)
        qa = q.add_agent("a", cm={"status": 500}, host=host)
        q.default_creds()
        q.sync()
        try:
            r = api.send("POST", ctx.base + "/participants/%s/offboardings" % q.id, token=auth.token("operator1"),
                         json_body={"reason": DEFAULT_REASON})
            assert r.status == 201 and r.json["result"] == "STOPPED", "setup of the breaker: %s %s" % (r.status, r.text[:200])
        finally:
            q.cleanup()
    p.touch("agents")
    ctx.marks["a"] = AGENTS.server_now()  # the setup calls above opened the breaker; they are not P's calls (run 6 fix)


# ------------------------------------------------------------------ credentials and the Identity Provider
@step("{pn:Pn} holds the credentials")
def _(ctx, pn):
    P(ctx, pn).set_creds([(r["credential"], r["status"], r["agent"] or None) for r in ctx.table])


@step("{pn:Pn} holds {n:d} VALID credentials")
def _(ctx, pn, n):
    p = P(ctx, pn)
    if not p.agents:  # "P has no agent and no credential" (OFFB-9/AC10): credentials without an agent (run 6 fix)
        rows = [("c%d" % i, "VALID", None) for i in range(1, n + 1)]
    else:
        rows = [("a", "VALID", "a")] + [("c%d" % i, "VALID", "a") for i in range(2, n + 1)]
    p.set_creds(rows)


@step('{pn:Pn} holds one older credential with status EXPIRED and one with status REVOKED for agent "a"')
def _(ctx, pn):
    P(ctx, pn).set_creds([("a", "VALID", "a"), ("old1", "EXPIRED", "a"), ("old2", "REVOKED", "a")])


def _fail(ctx, pn, cname, target, code):
    p = P(ctx, pn)
    c = p.cred(cname)
    if code is None:
        c.fail.pop(target, None)
    else:
        c.fail[target] = code
    p.touch("creds.fail")


@step('the Identity Provider answers {code:d} to the revocation of credential "{c:Q}" of {pn:Pn}')
def _(ctx, code, c, pn):
    _fail(ctx, pn, c, "REVOKED", code)


@step('the Identity Provider answers {code:d} to the suspension of credential "{c:Q}" of {pn:Pn}')
def _(ctx, code, c, pn):
    _fail(ctx, pn, c, "SUSPENDED", code)


@step('the Identity Provider answers {code:d} to every read of the credential "{c:Q}" of {pn:Pn}')
def _(ctx, code, c, pn):
    _fail(ctx, pn, c, "READ", code)


@step('the Identity Provider now answers the reads of the credential "{c:Q}" of {pn:Pn}')
def _(ctx, c, pn):
    _fail(ctx, pn, c, "READ", None)


@step("the Identity Provider answers {code:d} to every revocation of {pn:Pn}")
def _(ctx, code, pn):
    for c in P(ctx, pn).creds:
        _fail(ctx, pn, c.name, "REVOKED", code)


@step("the Identity Provider now accepts every revocation of {pn:Pn}")
def _(ctx, pn):
    for c in P(ctx, pn).creds:
        _fail(ctx, pn, c.name, "REVOKED", None)


@step("the Identity Provider now accepts every suspension and revocation of {pn:Pn}")
def _(ctx, pn):
    for c in P(ctx, pn).creds:
        _fail(ctx, pn, c.name, "REVOKED", None)
        _fail(ctx, pn, c.name, "SUSPENDED", None)


@step('the Identity Provider holds the revocation of credential "{c:Q}" of {pn:Pn} without answering')
def _(ctx, c, pn):
    _fail(ctx, pn, c, "REVOKED", "hold")


@step('credential "{c:Q}" of {pn:Pn} is revoked by someone else after it was listed')
def _(ctx, c, pn):
    p = P(ctx, pn)
    p.cred(c).read_revoked = True
    p.touch("creds.fail")


@step("the Identity Provider answers {code:d} to the status change of {pn:Pn} to {status}")
def _(ctx, code, pn, status):
    p = P(ctx, pn)
    p.put_fail[status] = code
    p.touch("idp.fail")


@step("the Identity Provider now accepts the status change of {pn:Pn} to {status}")
def _(ctx, pn, status):
    p = P(ctx, pn)
    p.put_fail.pop(status, None)
    p.touch("idp.fail")


@step("the Identity Provider holds the status change of {pn:Pn} to OFFBOARDED without answering")
def _(ctx, pn):
    p = P(ctx, pn)
    p.put_fail["OFFBOARDED"] = "hold"
    p.touch("idp.fail")


@step("the Identity Provider answers {code:d} to the read of {pn:Pn}")
def _(ctx, code, pn):
    p = P(ctx, pn)
    p.read_fail = code
    p.touch("idp.fail")


@step("the Identity Provider makes the change of {pn:Pn} to {status} at once and answers after {n:d} seconds")
def _(ctx, pn, status, n):
    p = P(ctx, pn)
    p.put_fail[status] = ("applied", n * 1000)
    p.touch("idp.fail")


@step('the Identity Provider answers the revocation of credential "{c:Q}" of {pn:Pn} after {n:d} seconds')
def _(ctx, c, pn, n):
    P(ctx, pn).cred(c).slow["REVOKED"] = n * 1000


@step('the Identity Provider answers the suspension of credential "{c:Q}" of {pn:Pn} after {n:d} seconds')
def _(ctx, c, pn, n):
    P(ctx, pn).cred(c).slow["SUSPENDED"] = n * 1000


@step('{pn:Pn} is set to {status} in the Identity Provider by someone else')
def _(ctx, pn, status):
    P(ctx, pn).force_status(status)


@step("the Identity Provider cannot be reached when the service reads {pn:Pn}")
def _(ctx, pn):
    p = P(ctx, pn)
    p.read_fail = 503
    p.touch("idp.fail")


@step("the Identity Provider can be reached again for {pn:Pn}")
def _(ctx, pn):
    p = P(ctx, pn)
    p.read_fail = None
    p.touch("idp.fail")


@step("the Identity Provider answers 503 when {pn:Pn} is set to OFFBOARDING and reading {pn2:Pn} back shows ACTIVE")
def _(ctx, pn, pn2):
    p = P(ctx, pn)
    p.put_fail["OFFBOARDING"] = 503
    p.touch("idp.fail")


@step("the Identity Provider answers 500 when {pn:Pn} is set to OFFBOARDING and reading {pn2:Pn} back fails on every try")
def _(ctx, pn, pn2):
    p = P(ctx, pn)
    p.readback_fails = True
    p.touch("idp.fail")


@step("the Identity Provider answers 503 when {pn:Pn} is set to OFFBOARDING and reading {pn2:Pn} back fails too")
def _(ctx, pn, pn2):
    p = P(ctx, pn)
    p.readback_fails = True
    p.touch("idp.fail")


@step("reading {pn:Pn} back works again and shows ACTIVE")
def _(ctx, pn):
    p = P(ctx, pn)
    p.readback_fails = False
    p.touch("idp.fail")
    p.sync()


@step("the call that sets {pn:Pn} to OFFBOARDING times out but the Identity Provider makes the change")
def _(ctx, pn):
    p = P(ctx, pn)
    p.put_fail["OFFBOARDING"] = ("applied", 12000)
    p.touch("idp.fail")


# ------------------------------------------------------------------ Catalogue, Onboarding, Users and Roles
@step("the Catalogue reports active {n:d} for {pn:Pn}")
def _(ctx, n, pn):
    p = P(ctx, pn)
    p.catalogue = {"active": n}
    p.touch("catalogue")


@step("the Catalogue answers {code:d} on every call for {pn:Pn}")
def _(ctx, code, pn):
    p = P(ctx, pn)
    p.catalogue = {"status": code}
    p.touch("catalogue")


@step("the Catalogue does not answer for {pn:Pn}")
def _(ctx, pn):
    p = P(ctx, pn)
    p.catalogue = {"delay": NOANSWER}
    p.touch("catalogue")


@step("the Catalogue answers 200 with a negative count for {pn:Pn}")
def _(ctx, pn):
    p = P(ctx, pn)
    p.catalogue = {"bad": True}
    p.touch("catalogue")


@step('Onboarding has recorded the Tier 1 user{s:S} "{names:Q}" for {pn:Pn}')
def _(ctx, s, names, pn):
    p = P(ctx, pn)
    for n in names.split(","):
        p.users.append(User(n.strip()))


@step("Onboarding has recorded no Tier 1 user id for {pn:Pn}")
def _(ctx, pn):
    P(ctx, pn).users = []


@step('Users and Roles also holds an enabled account "{n:Q}" with the organisation of {pn:Pn} that Onboarding did not record')
def _(ctx, n, pn):
    P(ctx, pn).users.append(User(n, recorded=False))


@step('Users and Roles also holds an enabled account "{n:Q}" with the organisation of {pn:Pn} in other letter case that Onboarding did not record')
def _(ctx, n, pn):
    P(ctx, pn).users.append(User(n, recorded=False))


@step('updateUserById fails with {code:d} for user "{n:Q}" of {pn:Pn}')
def _(ctx, code, n, pn):
    p = P(ctx, pn)
    p.user(n).fail_put = code
    p.touch("users.fail")


@step('updateUserById now works for user "{n:Q}" of {pn:Pn}')
def _(ctx, n, pn):
    p = P(ctx, pn)
    p.user(n).fail_put = None
    p.touch("users.fail")


@step("Onboarding answers {code:d} to the read of the recorded user ids of {pn:Pn}")
def _(ctx, code, pn):
    p = P(ctx, pn)
    p.onboarding = code
    p.touch("onb")


@step('the account "{n:Q}" of {pn:Pn} is already disabled')
def _(ctx, n, pn):
    P(ctx, pn).user(n).enabled = False


@step('Users and Roles does not know the recorded user "{n:Q}" of {pn:Pn}')
def _(ctx, n, pn):
    P(ctx, pn).user(n).missing = True


# ------------------------------------------------------------------ forced requests
def forced_path(ctx, pn="P", rid=None, tail=""):
    s = "/participants/%s/forcedOffboardingRequests" % pid(ctx, pn)
    if rid:
        s += "/" + rid
    return s + tail


FORCED_REASON = "The agent of the participant does not answer, case GA-2026-115."


@step("{pn:Pn} can be forced")
def _(ctx, pn):
    p = P(ctx, pn)
    if not p.agents:
        p.add_agent("a", cm=None)
        p.default_creds()
    else:
        p.agents[0].cm = None
        p.touch("agents")
    r = offboard(ctx, pn, user="operator1")
    assert r.status == 201 and r.json["result"] == "STOPPED", "setup of 'can be forced' did not stop: %s %s" % (r.status, r.text[:300])
    assert all(c["outcome"] in ("NOT_POSSIBLE", "NOT_APPLICABLE") for c in r.json["checks"]), r.json["checks"]
    ctx.vars["A0"] = r.json["id"]
    ctx.notes["A0"] = r.json


@step("{pn:Pn} has a stopped attempt with a FAILED contract check")
def _(ctx, pn):
    p = P(ctx, pn)
    if not p.agents:
        p.add_agent("a")
        p.default_creds()
    p.agents[0].cm = {"agreements": 1, "negotiations": 0}
    p.touch("agents")
    r = offboard(ctx, pn, user="operator1")
    assert r.status == 201 and r.json["result"] == "STOPPED", "setup: %s" % r.text[:300]


@step('"{user:Q}" has requested a forced off-boarding of {pn:Pn}')
def _(ctx, user, pn):
    r = do(ctx, "POST", forced_path(ctx, pn), json_body={"reason": FORCED_REASON}, user=user)
    assert r.status == 201, "setup of the forced request: %s %s" % (r.status, r.text[:300])
    ctx.vars["R"] = r.json["id"]
    ctx.notes["R0"] = r.json


@step('"{user:Q}" requests a forced off-boarding of {pn:Pn}')
def _(ctx, user, pn):
    do(ctx, "POST", forced_path(ctx, pn), json_body={"reason": FORCED_REASON}, user=user)


@step('"{user:Q}" requests a forced off-boarding of {pn:Pn} with the reason "{reason:Q}"')
def _(ctx, user, pn, reason):
    do(ctx, "POST", forced_path(ctx, pn), json_body={"reason": resolve(ctx, reason)}, user=user)


@step('"{user:Q}" requests a forced off-boarding of {pn:Pn} with a reason of {n:d} characters')
def _(ctx, user, pn, n):
    do(ctx, "POST", forced_path(ctx, pn), json_body={"reason": ("Reason " + "x" * n)[:n]}, user=user)


@step('"{user:Q}" requests a forced off-boarding of {pn:Pn} without a reason')
def _(ctx, user, pn):
    do(ctx, "POST", forced_path(ctx, pn), json_body={}, user=user)


@step('"{user:Q}" confirms the forced request of {pn:Pn}')
def _(ctx, user, pn):
    do(ctx, "POST", forced_path(ctx, pn, ctx.vars["R"], "/confirmation"), user=user)


@step('"{user:Q}" cancels the forced request of {pn:Pn}')
def _(ctx, user, pn):
    do(ctx, "POST", forced_path(ctx, pn, ctx.vars["R"], "/cancellation"), user=user)


@step("I list the forced requests of {pn:Pn}")
def _(ctx, pn):
    do(ctx, "GET", forced_path(ctx, pn))


@step('I list the forced requests of {pn:Pn} with states "{states:Q}"')
def _(ctx, pn, states):
    do(ctx, "GET", forced_path(ctx, pn) + "?states=" + states)


@step('the forced requests of {pn:Pn} are listed with states "{states:Q}" and I find {n:d} requests')
def _(ctx, pn, states, n):
    do(ctx, "GET", forced_path(ctx, pn) + ("?states=" + states if states else ""))
    assert ctx.answer.status == 200, ctx.answer.text[:200]
    assert len(ctx.answer.json["items"]) == n, "the list holds %d requests: %s" % (len(ctx.answer.json["items"]), ctx.answer.text[:300])


@step("no forced request is recorded for {pn:Pn}")
def _(ctx, pn):
    do(ctx, "GET", forced_path(ctx, pn))
    assert ctx.answer.status == 200, "the list answered %s" % ctx.answer.status
    assert ctx.answer.json["items"] == [], "the list holds %s" % ctx.answer.text[:300]


@step('the request "{name:Q}" of {pn:Pn} has the state "{state:Q}"')
def _(ctx, name, pn, state):
    keep = ctx.answer
    do(ctx, "GET", forced_path(ctx, pn), user="operator1")  # read as an operator: the scenario's user may lack the role (run 6 fix)
    assert ctx.answer.status == 200, "the list answered %s: %s" % (ctx.answer.status, ctx.answer.text[:200])
    items = {i["id"]: i for i in ctx.answer.json["items"]}
    ctx.answer = keep
    rid = ctx.vars["R"] if name == "R" else ctx.vars[name]
    assert rid in items, "request %s is not in the list %s" % (rid, list(items))
    assert items[rid]["state"] == state, "state is %s" % items[rid]["state"]


@step('state is "{v:Q}"')
def _(ctx, v):
    assert body_or_fail(ctx).get("state") == v, "state is %r" % ctx.answer.json.get("state")


@step('{field} is the subject of "{user:Q}"')
def _(ctx, field, user):
    assert field in ("requestedBy", "confirmedBy", "cancelledBy"), field
    assert body_or_fail(ctx).get(field) == auth.subject(user), "%s is %r" % (field, ctx.answer.json.get(field))


@step('basedOnOffboardingId is the id of "{name:Q}"')
def _(ctx, name):
    assert body_or_fail(ctx).get("basedOnOffboardingId") == ctx.vars[name]


@step("the request has the member \"{m}\" absent")
def _(ctx, m):
    assert m not in body_or_fail(ctx)


@step("forcedRequest holds the id of the request, requestedBy \"{u1}\", confirmedBy \"{u2}\" and the reason of the request")
def _(ctx, u1, u2):
    fr = body_or_fail(ctx).get("forcedRequest")
    assert fr, "no forcedRequest member"
    assert fr["id"] == ctx.vars["R"] and fr["requestedBy"] == auth.subject(u1) and fr["confirmedBy"] == auth.subject(u2), fr
    assert fr["reason"] == FORCED_REASON and ctx.answer.json["reason"] == FORCED_REASON, fr


def _parse(ts):
    return datetime.datetime.fromisoformat(ts.replace("Z", "+00:00"))


def expected_expiry(requested):
    tz = ZoneInfo("Europe/Brussels")
    loc = requested.astimezone(tz)
    if loc.weekday() >= 5:
        loc = (loc + datetime.timedelta(days=7 - loc.weekday())).replace(hour=0, minute=0, second=0, microsecond=0)
    naive = loc.replace(tzinfo=None)
    days = 0
    while days < 3:
        naive += datetime.timedelta(days=1)
        if naive.weekday() < 5:
            days += 1
    return naive.replace(tzinfo=tz).astimezone(datetime.timezone.utc)


@step("expiresAt is 3 working days after requestedAt")
def _(ctx):
    b = body_or_fail(ctx)
    exp = expected_expiry(_parse(b["requestedAt"]))
    got = _parse(b["expiresAt"])
    assert abs((got - exp).total_seconds()) <= 1, "expiresAt is %s, expected %s" % (b["expiresAt"], exp.isoformat())


@step('expiresAt is "{ts:Q}" within {n:d} seconds')
def _(ctx, ts, n):
    got = _parse(body_or_fail(ctx)["expiresAt"])
    assert abs((got - _parse(ts)).total_seconds()) <= n, "expiresAt is %s, expected %s" % (ctx.answer.json["expiresAt"], ts)


@step('the test clock is set to "{ts:Q}"')
def _(ctx, ts):
    r = requests.put(config.TEST_CLOCK_URL, json={"instant": ts}, timeout=20)
    assert r.status_code < 300, "the test clock at %s answered %s" % (config.TEST_CLOCK_URL, r.status_code)
    ctx.cleanups.append(lambda: requests.delete(config.TEST_CLOCK_URL, timeout=20))


# ------------------------------------------------------------------ background calls (for crash and hold scenarios)
@step("I start the off-boarding of {pn:Pn} in the background")
def _(ctx, pn):
    sync_all(ctx)
    url = ctx.base + "/participants/%s/offboardings" % pid(ctx, pn)
    tok = token_of(ctx)
    holder = {}

    def run():
        try:
            holder["a"] = api.send("POST", url, token=tok, json_body={"reason": DEFAULT_REASON}, timeout=150)
        except Exception as e:
            holder["e"] = e
    t = threading.Thread(target=run, daemon=True)
    t.start()
    ctx.bg["offboard"] = t
    ctx.bg["offboard_result"] = holder


@step('I wait until the Identity Provider has received PUT status {status} for {pn:Pn}')
def _(ctx, status, pn):
    p = P(ctx, pn)
    end = time.time() + 40
    while time.time() < end:
        for c in p.calls("idp"):
            if c["method"] == "PUT" and "/status" in c["url"] and json.loads(c.get("body") or "{}").get("status") == status:
                return
        time.sleep(0.5)
    raise AssertionError("the Identity Provider did not receive PUT status %s for %s within 40 seconds" % (status, pn))


@step("the background off-boarding has answered {code:d}")
def _(ctx, code):
    t = ctx.bg["offboard"]
    t.join(timeout=140)
    h = ctx.bg["offboard_result"]
    assert "a" in h, "the background call did not end: %s" % h.get("e")
    ctx.answer = h["a"]
    assert h["a"].status == code, "the background call answered %s: %s" % (h["a"].status, h["a"].text[:300])
