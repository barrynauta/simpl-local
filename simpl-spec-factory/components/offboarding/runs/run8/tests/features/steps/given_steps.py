"""The state a scenario names: who the caller is, the participant and what its neighbours answer."""
import datetime

import requests
from behave import given, use_step_matcher

from lib import config, world
from support import (call, change, neighbour_call, ensure, forced_path, names, new_participant, off_board,
                     off_path, part, poll, REASON)

use_step_matcher("re")

P = r"(?P<p>[PQ])"


# ---- caller and target instance ----

@given(r'I am "(?P<user>[\w-]+)"')
def i_am(context, user):
    context.me = user


@given(r"the calls go to the (?P<which>lock-test|short-expiry|store-down|main) backend")
def backend(context, which):
    context.base = {"lock-test": config.LOCK, "short-expiry": config.SHORT,
                    "store-down": config.STORE_DOWN, "main": config.API}[which]


# ---- participants ----

@given(P + r" is an ACTIVE (?P<kind>consumer|provider) whose checks pass")
def checks_pass(context, p, kind):
    new_participant(context, p, provider=kind == "provider")


@given(r"participant " + P + r" is ACTIVE")
def participant_active(context, p):
    new_participant(context, p)


@given(P + r" is an ACTIVE (?P<kind>consumer|provider) with no agent and no credential")
def nothing(context, p, kind):
    new_participant(context, p, provider=kind == "provider", agent=False)


@given(P + r' is an ACTIVE consumer with no agent and one credential with status "(?P<status>\w+)"')
def one_credential(context, p, status):
    new_participant(context, p, agent=False, credential=status)


@given(P + r" is unknown to the Identity Provider")
def unknown(context, p):
    x = new_participant(context, p)
    x.participant_read = world.response(404, world.problem(404))


@given(P + r' has status "(?P<status>\w+)" at the Identity Provider')
def has_status(context, p, status):
    change(context, part(context, p)).status = status
    ensure(context)


@given(P + r" is the governance authority")
def is_authority(context, p):
    change(context, part(context, p)).authority = True


@given(P + r" has no applicantEmail")
def no_email(context, p):
    change(context, part(context, p)).email = None


@given(P + r' has the organisation "(?P<org>.*)"')
def organisation(context, p, org):
    change(context, part(context, p)).organization = org.replace("\\r", "\r").replace("\\n", "\n")


@given(P + r" holds the credentials")
def holds(context, p):
    x = change(context, part(context, p))
    x.credentials = {}
    for row in context.table:
        name, status = row["credential"], row["status"]
        if name in x.agents:
            x.credentials[name] = world.Credential(name, x.agents[name].credential_id, status)
        else:
            x.add_credential(name, status)


@given(P + r" holds (?P<n>\d+) more VALID credentials")
def bulk(context, p, n):
    x = change(context, part(context, p))
    x.bulk = [world.Credential("b%d" % i, world.new_credential_id()) for i in range(int(n))]


# ---- the Identity Provider ----

IDP_ = r"the Identity Provider "


@given(IDP_ + r"cannot be reached for " + P)
def idp_down(context, p):
    change(context, part(context, p)).participant_read = world.response(fault=world.FAULT)
    ensure(context)


@given(IDP_ + r"can be reached again for " + P)
def idp_up(context, p):
    change(context, part(context, p)).participant_read = None
    ensure(context)


@given(IDP_ + r"answers (?P<status>\d+) to the read of " + P)
def idp_read(context, status, p):
    change(context, part(context, p)).participant_read = world.response(int(status), world.problem(int(status)))


@given(IDP_ + r"answers (?P<status>\d+) to setting " + P + r" to (?P<target>OFFBOARDING|OFFBOARDED)")
def idp_put(context, status, p, target):
    x = change(context, part(context, p))
    x.put_status[target] = {"response": world.response(int(status), world.problem(int(status)))}


@given(IDP_ + r"answers (?P<status>\d+) once to setting " + P + r" to (?P<target>OFFBOARDING|OFFBOARDED)")
def idp_put_once(context, status, p, target):
    x = change(context, part(context, p))
    x.extras.append((world.wire.stubs, {
        "priority": 1, "scenarioName": "once-" + x.id, "requiredScenarioState": "Started",
        "newScenarioState": "DONE",
        "request": {"method": "PUT", "urlPath": "%s/participants/%s/status" % (world.IDP, x.id),
                    "bodyPatterns": [{"matchesJsonPath": {"expression": "$.status", "equalTo": target}}]},
        "response": world.response(int(status), world.problem(int(status)))}))


@given(IDP_ + r"accepts setting " + P + r" to (?P<target>OFFBOARDING|OFFBOARDED) again")
def idp_put_again(context, p, target):
    change(context, part(context, p)).put_status.pop(target, None)


@given(IDP_ + r"makes the change of " + P
       + r" to (?P<target>OFFBOARDING|OFFBOARDED) at once and answers after (?P<seconds>\d+) seconds")
def idp_put_slow(context, p, target, seconds):
    x = change(context, part(context, p))
    x.put_status[target] = {"response": world.response(200, x.body(target), delay=int(seconds)), "change": True}


@given(IDP_ + r"answers 500 when " + P + r" is set to OFFBOARDING and reading " + P.replace("<p>", "<q>")
       + r" back fails on every try")
def idp_readback(context, p, q):
    x = change(context, part(context, p))
    x.put_status["OFFBOARDING"] = {"response": world.response(500, world.problem(500)),
                                   "change": False, "state": "BROKEN"}


@given(r"reading " + P + r" back works again and shows ACTIVE")
def readback_again(context, p):
    x = change(context, part(context, p))
    x.put_status.pop("OFFBOARDING", None)
    x.status = "ACTIVE"
    ensure(context)


def _fail(context, p, name, target, response):
    change(context, part(context, p)).credentials[name].fail[target] = response


@given(IDP_ + r'answers (?P<status>\d+) to the (?P<what>revocation|suspension) of credential "(?P<c>\w+)" of ' + P)
def idp_patch(context, status, what, c, p):
    target = "REVOKED" if what == "revocation" else "SUSPENDED"
    _fail(context, p, c, target, world.response(int(status), world.problem(int(status))))


@given(IDP_ + r'holds the revocation of credential "(?P<c>\w+)" of ' + P + r" without answering")
def idp_hold(context, c, p):
    # longer than any timeout of the service; never a success, so the journal keeps no change
    _fail(context, p, c, "REVOKED", world.response(503, world.problem(503), delay=120))


@given(IDP_ + r'answers the revocation of credential "(?P<c>\w+)" of ' + P + r" after (?P<seconds>\d+) seconds")
def idp_patch_slow(context, c, p, seconds):
    x = part(context, p)
    _fail(context, p, c, "REVOKED", world.response(
        200, x.credential_body(x.credentials[c].id, "REVOKED"), delay=int(seconds)))


@given(IDP_ + r"now accepts every (?P<what>revocation|suspension) of " + P)
def idp_accepts(context, what, p):
    x = change(context, part(context, p))
    for c in x.credentials.values():
        c.fail.pop("REVOKED" if what == "revocation" else "SUSPENDED", None)


@given(IDP_ + r'reads credential "(?P<c>\w+)" of ' + P + r' as "(?P<status>\w+)" before its revocation')
def idp_read_as(context, c, p, status):
    change(context, part(context, p)).credentials[c].read_as = status


@given(IDP_ + r'answers (?P<status>\d+) to the read of credential "(?P<c>\w+)" of ' + P)
def idp_read_credential(context, status, c, p):
    change(context, part(context, p)).credentials[c].fail_read = world.response(
        int(status), world.problem(int(status)))


# ---- Contract Manager ----

CM = r'the Contract Manager of agent "(?P<a>\w+)" of ' + P
COUNTS = r"(?P<n>\d+) agreements? and (?P<m>\d+) negotiations?"


def _answer(context, p, a, **answer):
    change(context, part(context, p)).agents[a].answer = answer


@given(CM + r" (?:now )?reports " + COUNTS + r"(?: after (?P<delay>\d+) seconds)?")
def cm_reports(context, a, p, n, m, delay):
    _answer(context, p, a, kind="counts", agreements=int(n), negotiations=int(m),
            delay=int(delay) if delay else None)


@given(CM + r" does not answer in time")
def cm_timeout(context, a, p):
    _answer(context, p, a, kind="timeout")


@given(CM + r" answers (?P<status>\d{3})")
def cm_status(context, a, p, status):
    _answer(context, p, a, kind="status", status=int(status))


@given(CM + r" answers 200 with the body (?P<body>.+)")
def cm_body(context, a, p, body):
    _answer(context, p, a, kind="body", body=body)


@given(CM + r" times out once and then reports 0 agreements and 0 negotiations")
def cm_slow_then_ok(context, a, p):
    _answer(context, p, a, kind="slow_then_ok")


@given(P + r' has a second agent "(?P<a>\w+)" whose Contract Manager reports ' + COUNTS)
def second_agent(context, p, a, n, m):
    agent = change(context, part(context, p)).add_agent(a)
    agent.answer = {"kind": "counts", "agreements": int(n), "negotiations": int(m)}


@given(P + r' has a further agent "(?P<a>\w+)" whose latest credential is "(?P<status>\w+)"')
def further_agent(context, p, a, status):
    change(context, part(context, p)).add_agent(a, status=status)


@given(r'agent "(?P<a>\w+)" of ' + P + r' has latest credential "(?P<status>\w+)"')
def agent_status(context, a, p, status):
    x = change(context, part(context, p))
    x.agents[a].status = status
    x.credentials[a].status = status


@given(P + r' has an unreachable agent "(?P<a>\w+)"')
def unreachable(context, p, a):
    x = change(context, part(context, p))
    agent = x.add_agent(a, host="agent-gone-%s.example" % x.id[:8])
    agent.answer = {"kind": "silent"}


@given(P + r" has (?P<n>\d+) agents in all, each reporting 0 agreements and 0 negotiations")
def many_agents(context, p, n):
    x = change(context, part(context, p))
    for i in range(len(x.agents), int(n)):
        x.add_agent("x%02d" % i)


@given(r'the agent entries "(?P<a>\w+)" and "(?P<b>\w+)" of ' + P + r" carry each other's credentialId")
def swap_ids(context, a, b, p):
    x = change(context, part(context, p))
    one, two = x.agents[a], x.agents[b]
    one.credential_id, two.credential_id = two.credential_id, one.credential_id


@given(r'agent "(?P<a>\w+)" of ' + P + r" is recorded with the credentialId of another host")
def foreign_id(context, a, p):
    x = change(context, part(context, p))
    used = {g.host for g in x.agents.values()}
    other = world.Hosts.credential_id(world.Hosts.take(used))
    x.agents[a].credential_id = other
    x.credentials[a].id = other


# ---- Catalogue, Onboarding, Users and Roles ----

@given(r"the Catalogue reports (?P<n>\d+) active resource descriptions for " + P)
def catalogue_count(context, n, p):
    change(context, part(context, p)).catalogue = int(n)


@given(r"the Catalogue answers (?P<status>\d+) for " + P)
def catalogue_status(context, status, p):
    change(context, part(context, p)).catalogue = world.response(
        int(status), world.problem(int(status), "catalogue"))


@given(r"the Catalogue does not answer in time for " + P)
def catalogue_timeout(context, p):
    x = change(context, part(context, p))
    x.catalogue = world.response(200, {"participantId": x.id, "active": 0, "countedAt": world.NOW}, delay=40)


@given(r"Onboarding answers (?P<status>\d+) for " + P)
def onboarding_status(context, status, p):
    change(context, part(context, p)).onboarding = world.response(
        int(status), world.problem(int(status), "onboarding"))


@given(r"Onboarding answers 200 without userIds for " + P)
def onboarding_no_ids(context, p):
    x = change(context, part(context, p))
    x.onboarding = world.response(200, {"participantId": x.id, "recordedBy": "ONBOARDING"})


@given(r'agent "(?P<a>\w+)" of ' + P + r' serves the certificate of a "(?P<status>\w+)" credential and is '
       r"recorded with a newer VALID one")
def old_certificate(context, a, p, status):
    x = change(context, part(context, p))
    served, newer = x.agents[a].credential_id, world.new_credential_id()
    x.credentials["old"] = world.Credential("old", served, status)
    x.credentials[a] = world.Credential(a, newer, "VALID")
    x.agents[a].credential_id = newer


@given(r"the neighbour answers (?P<status>503) once to (?P<what>the [\w ]+?) of " + P)
def once(context, status, what, p):
    x = change(context, part(context, p))
    method, path, target = neighbour_call(x, what)
    request = {"method": method, "urlPath": path}
    if target:
        request["bodyPatterns"] = [{"matchesJsonPath": {"expression": "$.status", "equalTo": target}}]
    x.extras.append((world.wire.stubs, {
        "priority": 1, "scenarioName": "once-%s-%s" % (what.replace(" ", "-"), x.id),
        "requiredScenarioState": "Started", "newScenarioState": "DONE", "request": request,
        "response": world.response(int(status), world.problem(int(status)))}))


@given(r'Onboarding has recorded the Tier 1 users "(?P<users>[^"]+)" for ' + P)
def recorded(context, users, p):
    x = change(context, part(context, p))
    old = x.users
    x.users = {}
    for name in names(users):
        x.users[name] = old.get(name) or world.User(name)


@given(r"Onboarding has recorded no Tier 1 user for " + P)
def recorded_none(context, p):
    change(context, part(context, p)).users = {}


@given(r'user "(?P<u>\w+)" of ' + P + r' has the roles "(?P<roles>[^"]+)"')
def user_roles(context, u, p, roles):
    change(context, part(context, p)).users[u].roles = names(roles)


@given(r'the update of user "(?P<u>\w+)" of ' + P + r" fails with (?P<status>\d+)")
def user_update_fails(context, u, p, status):
    change(context, part(context, p)).users[u].put_response = world.response(
        int(status), world.problem(int(status), "usersRoles"))


@given(r'the update of user "(?P<u>\w+)" of ' + P + r" works again")
def user_update_works(context, u, p):
    change(context, part(context, p)).users[u].put_response = None


@given(r'user "(?P<u>\w+)" of ' + P + r" is already disabled")
def user_disabled(context, u, p):
    change(context, part(context, p)).users[u].enabled = False


@given(r'user "(?P<u>\w+)" of ' + P + r" is unknown to Users and Roles")
def user_unknown(context, u, p):
    change(context, part(context, p)).users[u].get_status = 404


# ---- state reached through the service ----

@given(P + r" can be forced")
def can_be_forced(context, p):
    """An ACTIVE participant whose only agent gives no answer, with one STOPPED attempt in the store."""
    if p not in context.parts:
        new_participant(context, p)
    x = change(context, part(context, p))
    x.agents["a"].answer = {"kind": "silent"}
    base = context.base
    r = off_board(context, x, user="operator1")
    assert r.status_code == 201 and r.json()["result"] == "STOPPED", \
        "setup needs a STOPPED attempt: %s %s" % (r.status_code, r.text[:400])
    context.base = base
    context.stopped[p] = r.json()


def create_forced(context, p, user, reason="Agent is gone and its contracts have ended.", **kw):
    if "raw" not in kw and "body" not in kw:
        kw["body"] = {"reason": reason}
    r = call(context, "POST", forced_path(p), user=user, **kw)
    if r.status_code == 201:
        context.forced[p.name] = r.json()["id"]
        context.forced_reason[p.name] = r.json()["reason"] if "body" not in kw else kw["body"]["reason"]
    return r


@given(r'"(?P<user>[\w-]+)" has requested a forced off-boarding of ' + P)
def has_requested(context, user, p):
    r = create_forced(context, part(context, p), user)
    assert r.status_code == 201, "setup needs a pending request: %s %s" % (r.status_code, r.text[:400])


def set_clock(context, instant):
    r = requests.put(config.TEST_CLOCK, json={"instant": instant}, timeout=10)
    assert r.status_code < 300, "test clock refused: %s %s" % (r.status_code, r.text[:200])
    context.cleanups.append(lambda: requests.delete(config.TEST_CLOCK, timeout=10))


@given(r'the test clock is set to "(?P<instant>[^"]+)"')
def clock_set(context, instant):
    set_clock(context, instant)


@given(r"the test clock is moved (?P<days>\d+) days ahead")
def clock_ahead(context, days):
    later = datetime.datetime.now(datetime.timezone.utc) + datetime.timedelta(days=int(days))
    set_clock(context, later.strftime("%Y-%m-%dT%H:%M:%SZ"))


@given(r"the forced request of " + P + r' is "(?P<state>\w+)"')
def request_state(context, p, state):
    x = part(context, p)
    rid = context.forced[p]
    if state == "CANCELLED":
        r = call(context, "POST", forced_path(x, rid, "cancellation"), user="operator1")
        assert r.status_code == 200, r.text
    elif state == "CONFIRMED":
        r = call(context, "POST", forced_path(x, rid, "confirmation"), user="operator2")
        assert r.status_code == 201, r.text
    else:
        clock_ahead(context, "10")


@given(r"the store holds 25 older open attempts whose participant the Identity Provider does not know")
def open_attempts(context):
    """25 attempts are held at the OFFBOARDED step, their instance is killed, then their stubs go away."""
    import threading
    from lib import api, infra
    old = []
    for i in range(25):
        x = new_participant(context, "old%02d" % i, agent=False, user=False)
        x.put_status["OFFBOARDED"] = {"response": world.response(200, x.body("OFFBOARDED"), delay=60),
                                      "change": False}
        old.append(x)
    ensure(context)
    token = api.token(context.me)

    def run(x):
        try:
            api.call("POST", off_path(x), bearer=token, body={"reason": REASON}, base=context.base)
        except Exception:
            pass

    for x in old:
        threading.Thread(target=run, args=(x,), daemon=True).start()

    def reached():
        sent = [e["url"] for e in world.wire.stubs.events(context.mark_stubs) if e["method"] == "PUT"]
        return all(any(x.id in url for url in sent) for x in old)

    assert poll(reached, 40, 1), "not every setup attempt reached the OFFBOARDED step"
    name = infra.container("locktest")
    infra.docker("kill", name)
    context.cleanups.append(lambda: infra.docker("start", name, check=False))
    for x in old:
        x.remove()
        del context.parts[x.name]
    infra.docker("start", name)
    infra.ready(context.base)
