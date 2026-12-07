"""Given steps: callers, requests and the simulated neighbours."""
import time

from behave import given, step

from support import api, auth, config, ctx, sim, wm
from support.ctx import resolve


def P(context, name):
    p = ctx.P(context, name)
    p.dirty = True       # a Given step may change what the neighbours answer
    return p


# ----------------------------------------------------------------- callers
@step('I am "{user:W}"')
def _(context, user):
    context.caller = {"user": user}


@step('I present no token')
def _(context):
    context.caller = {"no_token": True}


@given('I present a token that carries only a client role IATTR_M of the backend')
def _(context):
    context.caller = {"user": "operator-clientrole"}


@given('I present an expired token of "{user:W}"')
def _(context, user):
    tok = auth.fetch(user, client=config.SHORT_TOKEN_CLIENT, cache=False)
    exp = auth.decode(tok)["exp"]
    time.sleep(max(0, exp + 2 - time.time()))
    context.caller = {"token": tok}


@given('I present a token of "{user:W}" with an invalid signature')
def _(context, user):
    tok = auth.fetch(user, cache=False)
    head, body, sig = tok.split(".")
    flipped = ("A" if sig[0] != "A" else "B") + sig[1:]
    context.caller = {"token": ".".join([head, body, flipped])}


@given('I present a token of "{user:W}" from another issuer')
def _(context, user):
    context.caller = {"token": auth.fetch(user, url=config.OTHER_ISSUER_TOKEN_URL, cache=False)}


@given('I present a token of "{user:W}" with another audience')
def _(context, user):
    context.caller = {"token": auth.fetch(user, client=config.OTHER_AUDIENCE_CLIENT, cache=False)}


@given('I call the backend with the short forced request expiry')
def _(context):
    context.base = config.SHORT_EXPIRY_API_URL


@given('I call the main backend')
def _(context):
    context.base = config.API_URL


@given('I call the backend whose store is unreachable')
def _(context):
    context.base = config.STORE_DOWN_API_URL


# ----------------------------------------------------------------- the request
@given('the request JSON is {body}')
def _(context, body):
    import json
    context.req["json"] = json.loads(resolve(context, body))


@given('the request body is the text "{text}"')
def _(context, text):
    context.req["raw"] = resolve(context, text)


@given('the request body is {n:d} bytes of JSON')
def _(context, n):
    import json
    pad = "x" * max(0, n - 40)
    context.req["raw"] = json.dumps({"reason": "valid reason " + pad})


@given('the content type is "{ctype}"')
def _(context, ctype):
    context.req["ctype"] = ctype


@given('there is no content type')
def _(context):
    context.req["ctype"] = None


@given('the request has no body')
def _(context):
    context.req["no_body"] = True


@given('the Accept header is "{accept}"')
def _(context, accept):
    context.req["accept"] = accept


@given('the request has header "{name}" "{value}"')
def _(context, name, value):
    context.req.setdefault("headers", {})[name] = resolve(context, value)


@given('I send the correlation id "{cid}"')
def _(context, cid):
    context.req["correlation_id"] = resolve(context, cid)


# ----------------------------------------------------------------- participants
@given('participant "{n:W}" exists with status "{st:W}"')
def _(context, n, st):
    ctx.new_participant(context, n, st)


@given('participant "{n:W}" is ACTIVE')
def _(context, n):
    ctx.new_participant(context, n, "ACTIVE")


@given('participant "{n:W}" is ACTIVE and its contract check is not possible')
def _(context, n):
    p = ctx.new_participant(context, n, "ACTIVE")
    p.roles = ["CONSUMER"]
    a = sim.Agent("A1", sim.pool_host(), "VALID")
    p.agents.append(a)           # an agent without an answer: the stub answers 404, NOT_POSSIBLE (D108)
    context.agents["A1"] = (p, a)


@given('participant "{n:W}" is ACTIVE and ready to be off-boarded')
def _(context, n):
    p = ctx.new_participant(context, n, "ACTIVE")
    p.roles = ["CONSUMER"]
    a = sim.Agent("A1", sim.pool_host(), "VALID")
    a.answer = {"kind": "summary", "agreements": 0, "negotiations": 0}
    p.agents.append(a)
    context.agents["A1"] = (p, a)
    p.creds.append(sim.Cred("VALID", a.host))


@given('participant "{n:W}" has roles "{roles}"')
def _(context, n, roles):
    P(context, n).roles = roles.split(",")


@given('participant "{n:W}" is the governance authority')
def _(context, n):
    P(context, n).is_authority = True


@given('participant "{n:W}" has no contact address')
def _(context, n):
    P(context, n).email = None


@given('participant "{n:W}" has the organization "{org}"')
def _(context, n, org):
    P(context, n).org = resolve(context, org)


@given('participant "{n:W}" has an agent "{alias:W}" with latest credential "{st:W}"')
def _(context, n, alias, st):
    p = P(context, n)
    a = sim.Agent(alias, sim.pool_host(), st)
    p.agents.append(a)
    context.agents[alias] = (p, a)


@given('participant "{n:W}" has an agent "{alias:W}" with latest credential "{st:W}" and a host that only fails')
def _(context, n, alias, st):
    p = P(context, n)
    a = sim.Agent(alias, sim.pool_host(failure=True), st)
    p.agents.append(a)
    context.agents[alias] = (p, a)


@given('participant "{n:W}" has {k:d} agents "{prefix:W}" with latest credential "{st:W}"')
def _(context, n, k, prefix, st):
    p = P(context, n)
    for i in range(1, k + 1):
        a = sim.Agent("%s%d" % (prefix, i), sim.pool_host(), st)
        a.answer = {"kind": "summary", "agreements": 0, "negotiations": 0}
        p.agents.append(a)
        context.agents[a.alias] = (p, a)


def _agent(context, alias):
    return context.agents[alias][1]


@given('agent "{alias:W}" reports {a:d} agreements and {b:d} negotiations')
def _(context, alias, a, b):
    _agent(context, alias).answer = {"kind": "summary", "agreements": a, "negotiations": b}
    context.agents[alias][0].dirty = True


@given('agent "{alias:W}" answers with status {code:d}')
def _(context, alias, code):
    _agent(context, alias).answer = {"kind": "status", "code": code}
    context.agents[alias][0].dirty = True


@given('agent "{alias:W}" does not answer within the call time limit')
def _(context, alias):
    _agent(context, alias).answer = {"kind": "never"}
    context.agents[alias][0].dirty = True


@given('agent "{alias:W}" resets the connection')
def _(context, alias):
    _agent(context, alias).answer = {"kind": "reset"}
    context.agents[alias][0].dirty = True


@given('agent "{alias:W}" times out once and then reports {a:d} agreements and {b:d} negotiations')
def _(context, alias, a, b):
    _agent(context, alias).answer = {"kind": "timeout_then", "agreements": a, "negotiations": b}
    context.agents[alias][0].dirty = True


@given('agent "{alias:W}" answers {delay:d} milliseconds late with {a:d} agreements and {b:d} negotiations')
def _(context, alias, delay, a, b):
    _agent(context, alias).answer = {"kind": "slow", "delay": delay, "agreements": a, "negotiations": b}
    context.agents[alias][0].dirty = True


@given('agent "{alias:W}" answers 200 with the body {body}')
def _(context, alias, body):
    import json
    _agent(context, alias).answer = {"kind": "bad", "body": json.loads(body)}
    context.agents[alias][0].dirty = True


@given('agent "{alias:W}" presents the certificate of another host')
def _(context, alias):
    a = _agent(context, alias)
    other = sim.pool_host(failure=True)
    a.credential_id = sim.credential_id_of(other)     # the Identity Provider binds another certificate
    context.agents[alias][0].dirty = True


@given('agent "{alias:W}" has a host name that does not resolve')
def _(context, alias):
    a = _agent(context, alias)
    a.host = "agent-%s-none.example" % context.rid
    a.credential_id = "zNoSuchHost" + context.rid
    context.agents[alias][0].dirty = True


# ----------------------------------------------------------------- credentials
@given('participant "{n:W}" holds credentials "{statuses}"')
def _(context, n, statuses):
    p = P(context, n)
    host = p.first_host()
    for s in statuses.split(","):
        p.creds.append(sim.Cred(s.strip(), host))


@given('participant "{n:W}" holds {k:d} VALID credentials')
def _(context, n, k):
    p = P(context, n)
    host = p.first_host()
    for _ in range(k):
        p.creds.append(sim.Cred("VALID", host))


@given('the Identity Provider answers {code:d} to the revocation of credential {i:d} of "{n:W}"')
def _(context, code, i, n):
    P(context, n).creds[i - 1].fail_revoke = code


@given('the Identity Provider does not answer the revocation of credential {i:d} of "{n:W}" within the call time limit')
def _(context, i, n):
    P(context, n).creds[i - 1].fail_revoke = "hang"


@given('the Identity Provider answers every revocation of "{n:W}" after {ms:d} milliseconds')
def _(context, ms, n):
    for c in P(context, n).creds:
        c.delay_revoke = ms


@given('the Identity Provider answers {code:d} to every revocation of "{n:W}"')
def _(context, code, n):
    for c in P(context, n).creds:
        c.fail_revoke = code


@given('the Identity Provider answers {code:d} to the suspension of credential {i:d} of "{n:W}"')
def _(context, code, i, n):
    P(context, n).creds[i - 1].fail_suspend = code


@given('credential {i:d} of "{n:W}" was revoked by someone else after it was listed')
def _(context, i, n):
    P(context, n).creds[i - 1].external_revoked = True


@given('the Identity Provider no longer fails the credential calls of "{n:W}"')
def _(context, n):
    p = P(context, n)
    for c in p.creds:
        c.fail_suspend = None
        c.fail_revoke = None
        c.delay_revoke = None
    p.dirty = True


# ----------------------------------------------------------------- Identity Provider read and status
@given('the Identity Provider does not know participant "{n:W}"')
def _(context, n):
    p = ctx.new_participant(context, n)
    p.read_mode = "notfound"


@given('the Identity Provider cannot be reached when "{n:W}" is read')
def _(context, n):
    P(context, n).read_mode = "unreachable"


@given('the Identity Provider answers {code:d} to the read of "{n:W}"')
def _(context, code, n):
    P(context, n).read_mode = "status:%d" % code


@given('the Identity Provider answers {code:d} when "{n:W}" is set to OFFBOARDING')
def _(context, code, n):
    P(context, n).put_offboarding = ("status", code)


@given('the Identity Provider applies the change to OFFBOARDING of "{n:W}" but answers after the time limit')
def _(context, n):
    P(context, n).put_offboarding = ("delay_apply", 12000)


@given('reading "{n:W}" back fails too')
def _(context, n):
    P(context, n).readback_fails = True


@given('the Identity Provider answers {code:d} when "{n:W}" is set to OFFBOARDED')
def _(context, code, n):
    P(context, n).put_offboarded = ("status", code)


@given('the Identity Provider applies OFFBOARDED of "{n:W}" but answers only after {ms:d} milliseconds')
def _(context, n, ms):
    P(context, n).put_offboarded = ("delay_apply", ms)


@given('the Identity Provider answers the status calls of "{n:W}" normally again')
def _(context, n):
    p = P(context, n)
    p.put_offboarding = ("ok",)
    p.put_offboarded = ("ok",)
    p.read_mode = "ok"
    p.readback_fails = False
    p.dirty = True


# ----------------------------------------------------------------- Catalogue, Onboarding, Users and Roles
@given('the Catalogue reports {k:d} active resource descriptions for "{n:W}"')
def _(context, k, n):
    P(context, n).catalogue = ("count", k)


@given('the Catalogue answers {code:d} for "{n:W}"')
def _(context, code, n):
    P(context, n).catalogue = ("status", code)


@given('the Catalogue does not answer within the call time limit for "{n:W}"')
def _(context, n):
    P(context, n).catalogue = ("never",)


@given('Onboarding has recorded {k:d} Tier 1 accounts for "{n:W}"')
def _(context, k, n):
    p = P(context, n)
    p.recorded = [sim.User() for _ in range(k)]


@given('Onboarding has recorded no Tier 1 account for "{n:W}"')
def _(context, n):
    P(context, n).recorded = []


@given('Onboarding answers {code:d} to the read of the Tier 1 accounts of "{n:W}"')
def _(context, code, n):
    P(context, n).onboarding = ("status", code)


@given('Tier 1 account {i:d} of "{n:W}" is already disabled')
def _(context, i, n):
    P(context, n).recorded[i - 1].enabled = False


@given('Tier 1 account {i:d} of "{n:W}" is unknown to Users and Roles')
def _(context, i, n):
    P(context, n).recorded[i - 1].known = False


@given('Users and Roles answers {code:d} to the update of Tier 1 account {i:d} of "{n:W}"')
def _(context, code, i, n):
    P(context, n).recorded[i - 1].put_fail = code


@given('Users and Roles no longer fails the account updates of "{n:W}"')
def _(context, n):
    p = P(context, n)
    for u in p.recorded:
        u.put_fail = None
    p.dirty = True


@given('Users and Roles holds {k:d} enabled accounts of the organization of "{n:W}" that Onboarding did not record')
def _(context, k, n):
    p = P(context, n)
    p.others = [sim.User(org=p.org) for _ in range(k)]


# ----------------------------------------------------------------- history made through the API
@given('an off-boarding attempt of "{n:W}" by "{user:W}" has ended with result "{result}"')
def _(context, n, user, result):
    p = P(context, n)
    ctx.ensure_published(context)
    saved = context.caller
    context.caller = {"user": user}
    resp = ctx.do_call(context, "POST", "/participants/%s/offboardings" % p.id, json_body={"reason": ctx.reason(context)})
    context.caller = saved
    assert resp.status == 201, "setup attempt answered %s: %s" % (resp.status, resp.text[:300])
    assert resp.json["result"] == result, "setup attempt ended %s, expected %s" % (resp.json["result"], result)
    context.saved["ATTEMPT_" + n] = resp.json["id"]


@given('the forced off-boarding of "{n:W}" was requested by "{user:W}"')
def _(context, n, user):
    p = P(context, n)
    ctx.ensure_published(context)
    saved = context.caller
    context.caller = {"user": user}
    resp = ctx.do_call(context, "POST", "/participants/%s/forcedOffboardingRequests" % p.id,
                       json_body={"reason": "Forced off-boarding, agent gone, test run %s." % context.rid})
    context.caller = saved
    assert resp.status == 201, "setup request answered %s: %s" % (resp.status, resp.text[:300])
    context.saved["REQUEST"] = resp.json["id"]
    context.saved["REQUEST_OBJ_" + n] = resp.json


@step('the Identity Provider now shows "{n:W}" with status "{st:W}"')
def _(context, n, st):
    p = P(context, n)
    sim.sync(p)
    p.status = st


@given('the contract check of "{n:W}" can now be performed with {a:d} agreements and {b:d} negotiations')
def _(context, n, a, b):
    p = P(context, n)
    ag = p.agents[0]
    ag.answer = {"kind": "summary", "agreements": a, "negotiations": b}
    p.dirty = True


@given('a pending forced request of "{n:W}" by "{user:W}" exists')
def _(context, n, user):
    context.execute_steps(u'''
        Given an off-boarding attempt of "%s" by "%s" has ended with result "STOPPED"
        And the forced off-boarding of "%s" was requested by "%s"
    ''' % (n, user, n, user))


@given('the forced request of "{n:W}" is made {state:W}')
def _(context, n, state):
    saved = context.caller
    if state == "CANCELLED":
        context.caller = {"user": "operator1"}
        r = ctx.do_call(context, "POST", "/participants/%s/forcedOffboardingRequests/%s/cancellation" % (P(context, n).id, context.saved["REQUEST"]))
    elif state == "CONFIRMED":
        p = P(context, n)
        context.caller = {"user": "operator2"}
        for a in p.agents:
            a.answer = {"kind": "summary", "agreements": 0, "negotiations": 0}
        p.dirty = True
        r = ctx.do_call(context, "POST", "/participants/%s/forcedOffboardingRequests/%s/confirmation" % (p.id, context.saved["REQUEST"]))
        # the participant is OFFBOARDED now; the next confirmation must find a CONFIRMED request
    else:
        raise AssertionError("unknown state " + state)
    context.caller = saved
    assert r.status in (200, 201), "making the request %s answered %s: %s" % (state, r.status, r.text[:300])
