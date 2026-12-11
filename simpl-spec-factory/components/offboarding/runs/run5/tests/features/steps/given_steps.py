"""Setup steps: test users, participants and the answers of the stubbed neighbours."""
import uuid

from behave import given, step, use_step_matcher

from offb import auth, config as C, model as M
from offb import support as U
from offb.model import POOL

use_step_matcher("parse")


# ---------------------------------------------------------------------------------------------- callers
@given('I am "{user}"')
def i_am(ctx, user):
    ctx.user = U.resolve(ctx, user)
    ctx.anonymous = False
    ctx.token_override = None


@given("I am not authenticated")
def not_authenticated(ctx):
    ctx.anonymous = True


@given('I present a token that is {kind}')
def special_token(ctx, kind):
    if kind == "expired":
        tok = auth.token("operator1", client=C.SHORT_TOKEN_CLIENT, fresh=True)
        exp = auth.claims(tok)["exp"]
        import time
        time.sleep(max(0.0, exp - time.time()) + 2.0)   # D122: 2 seconds past exp, no clock skew
    elif kind == "signed with an invalid signature":
        tok = auth.tamper_signature(auth.token("operator1"))
    elif kind == "issued by another issuer":
        tok = auth.token("operator1", token_url=C.OTHER_ISSUER_TOKEN_URL, fresh=True)
    elif kind == "issued for another audience":
        tok = auth.token("operator1", client=C.OTHER_AUDIENCE_CLIENT, fresh=True)
    elif kind == "not a JWT":
        tok = "not-a-jwt"
    else:
        raise AssertionError(f"unknown token kind {kind}")
    ctx.anonymous = False
    ctx.token_override = tok


@given('the calls go to the {backend} backend')
def calls_go_to(ctx, backend):
    ctx.backend = getattr(C, U.BACKENDS[backend])


@given('I send the header "{name}" with the value "{value}"')
def extra_header(ctx, name, value):
    ctx.extra_headers[name] = U.resolve(ctx, value)


# ------------------------------------------------------------------------------------------ participants
@given("participant {p:w} is {status:w}")
def participant_is(ctx, p, status):
    assert status in ("ACTIVE", "OFFBOARDING", "OFFBOARDED"), status
    part = U.participant(ctx, p, create=True)
    U.require_unpublished(ctx, part, "participant status")
    part.status = status


@given("participant {p:w} does not exist")
def participant_unknown(ctx, p):
    part = U.participant(ctx, p, create=True)
    part.exists = False


@given("{p:w} is the governance authority")
def is_authority(ctx, p):
    U.participant(ctx, p).is_authority = True


@given('{p:w} has participantRoles "{roles}"')
def roles(ctx, p, roles):
    U.participant(ctx, p).roles = [r.strip() for r in roles.split(",")]


@given("{p:w} has no applicantEmail")
def no_email(ctx, p):
    U.participant(ctx, p).email = None


@given('{p:w} has the applicantEmail "{email}"')
def email(ctx, p, email):
    U.participant(ctx, p).email = U.resolve(ctx, email)


@given('{p:w} has the organization "{org}"')
def organization(ctx, p, org):
    U.participant(ctx, p).organization = U.resolve(ctx, org)


def _add_agent(ctx, part, alias, status, with_cred=True):
    host = POOL.take(exclude=[a.host for a in part.agents])
    a = M.Agent(alias, host, status)
    part.agents.append(a)
    if with_cred:
        c = M.Cred(alias, status, cid="pending", agent=a)
        c.link = a
        part.creds.append(c)
    return a


@given('{p:w} has the agent "{alias}" whose latest credential is {status:w}')
def has_agent(ctx, p, alias, status):
    part = U.participant(ctx, p)
    U.require_unpublished(ctx, part, "agents")
    _add_agent(ctx, part, alias, status)


@given('{p:w} has the agent "{alias}" whose latest credential is {status:w} and whose Contract Manager reports 0 agreements and 0 negotiations')
def has_agent_clean(ctx, p, alias, status):
    has_agent(ctx, p, alias, status)
    a = U.participant(ctx, p).agent(alias)
    a.behaviour = {"kind": "summary", "agreements": 0, "negotiations": 0}


@given("{p:w} has {n:d} agents whose latest credential is VALID and whose Contract Managers report 0 agreements and 0 negotiations")
def many_agents(ctx, p, n):
    part = U.participant(ctx, p)
    U.require_unpublished(ctx, part, "agents")
    for i in range(1, n + 1):
        a = _add_agent(ctx, part, f"a{i}", "VALID", with_cred=(i == 1))
        a.behaviour = {"kind": "summary", "agreements": 0, "negotiations": 0}


@given("{p:w} has no agent and no credential")
def no_agent_no_cred(ctx, p):
    part = U.participant(ctx, p)
    part.agents = []
    part.creds = []


@given("{p:w} has no agent and holds one {status:w} credential")
def no_agent_one_cred(ctx, p, status):
    part = U.participant(ctx, p)
    part.agents = []
    part.creds = [M.Cred("c1", status)]


@given("{p:w} holds the credentials")
def holds_credentials(ctx, p):
    """Table: credential | status | agent (optional). Replaces the credentials added with the agents; the
    first row of an agent with the agent's latest status is that agent's credential (its certificate)."""
    part = U.participant(ctx, p)
    U.require_unpublished(ctx, part, "credentials")
    part.creds = []
    linked = set()
    for row in ctx.table:
        name = row["credential"]
        status = row["status"]
        alias = row["agent"] if "agent" in row.headings else ""
        c = M.Cred(name, status)
        if alias:
            a = part.agent(alias)
            if alias not in linked and status == a.cred_status:
                c.cid = "pending"
                c.link = a
                linked.add(alias)
        part.creds.append(c)


@given("{p:w} holds {n:d} VALID credentials")
def holds_many(ctx, p, n):
    part = U.participant(ctx, p)
    U.require_unpublished(ctx, part, "credentials")
    keep = [c for c in part.creds if getattr(c, "link", None) is not None][:1]
    part.creds = keep + [M.Cred(f"c{i}", "VALID") for i in range(len(keep) + 1, n + 1)]


# ------------------------------------------------------------------------------------- contract manager
use_step_matcher("re")


@given(r'the Contract Manager of agent "(?P<alias>[^"]+)" of (?P<p>\w+) (?P<now>now )?reports (?P<ag>\d+) agreements? and (?P<ng>\d+) negotiations?')
def cm_reports(ctx, alias, p, now, ag, ng):
    part = U.participant(ctx, p)
    a = part.agent(alias)
    a.behaviour = {"kind": "summary", "agreements": int(ag), "negotiations": int(ng)}
    U.apply_agent(ctx, part, a)


@given(r'every Contract Manager of (?P<p>\w+) reports 0 agreements and 0 negotiations')
def all_cm_clean(ctx, p):
    part = U.participant(ctx, p)
    for a in part.agents:
        a.behaviour = {"kind": "summary", "agreements": 0, "negotiations": 0}
        U.apply_agent(ctx, part, a)


use_step_matcher("parse")


@given('the Contract Manager of agent "{alias}" of {p:w} answers {code:d}')
def cm_answers(ctx, alias, p, code):
    part = U.participant(ctx, p)
    a = part.agent(alias)
    a.behaviour = {"kind": "status", "status": code}
    U.apply_agent(ctx, part, a)


@given('the Contract Manager of agent "{alias}" of {p:w} does not answer within 10 seconds')
def cm_hangs(ctx, alias, p):
    part = U.participant(ctx, p)
    a = part.agent(alias)
    a.behaviour = {"kind": "hang", "ms": 15000}
    U.apply_agent(ctx, part, a)


@given('the Contract Manager of agent "{alias}" of {p:w} answers after {s:d} seconds with 0 agreements and 0 negotiations')
def cm_slow(ctx, alias, p, s):
    part = U.participant(ctx, p)
    a = part.agent(alias)
    a.behaviour = {"kind": "summary", "agreements": 0, "negotiations": 0, "delay": s * 1000}
    U.apply_agent(ctx, part, a)


@given('the Contract Manager of agent "{alias}" of {p:w} times out on the first call and then reports 0 agreements and 0 negotiations')
def cm_timeout_then_ok(ctx, alias, p):
    part = U.participant(ctx, p)
    a = part.agent(alias)
    a.behaviour = {"kind": "timeout-then-ok", "ms": 12000}
    U.apply_agent(ctx, part, a)


@given('the Contract Manager of agent "{alias}" of {p:w} answers 200 with {what}')
def cm_bad_body(ctx, alias, p, what):
    part = U.participant(ctx, p)
    a = part.agent(alias)
    bodies = {
        "a body without the negotiations member": {"agreements": 0, "countedAt": M.now_iso()},
        "a negative count": {"agreements": -1, "negotiations": 0, "countedAt": M.now_iso()},
    }
    if what not in bodies:
        raise AssertionError(f"unknown body {what}")
    a.behaviour = {"kind": "body", "body": bodies[what]}
    U.apply_agent(ctx, part, a)


@given('the Contract Manager of agent "{alias}" of {p:w} has no active contract check')
def cm_none(ctx, alias, p):
    part = U.participant(ctx, p)
    a = part.agent(alias)
    a.behaviour = {"kind": "none"}
    U.apply_agent(ctx, part, a)


@given('agent "{alias}" of {p:w} cannot be reached')
def agent_unreachable(ctx, alias, p):
    part = U.participant(ctx, p)
    U.require_unpublished(ctx, part, "unreachable agent")
    a = part.agent(alias)
    a.host = f"agent-gone-{uuid.uuid4().hex[:8]}.example"
    a.cred_id = M.fake_credential_id()
    for c in part.creds:
        if getattr(c, "link", None) is a:
            c.cid = a.cred_id
            c.link = None


@given('agent "{alias}" of {p:w} presents the certificate of another participant')
def agent_wrong_cert(ctx, alias, p):
    part = U.participant(ctx, p)
    U.require_unpublished(ctx, part, "agent certificate")
    a = part.agent(alias)
    other = POOL.take(exclude=[x.host for x in part.agents])
    # P's record names the credential of another host (participant Q); the host at a's address presents its own
    a.cred_id = M.agent_credential_id(other)
    for c in part.creds:
        if getattr(c, "link", None) is a:
            c.cid = a.cred_id
            c.link = None


@given('the agents "{a1}" and "{a2}" of {p:w} are each recorded with the credential of the other')
def agents_swapped(ctx, a1, a2, p):
    part = U.participant(ctx, p)
    U.require_unpublished(ctx, part, "agent credentials")
    x, y = part.agent(a1), part.agent(a2)
    x.cred_id, y.cred_id = M.agent_credential_id(y.host), M.agent_credential_id(x.host)
    for c in part.creds:
        if getattr(c, "link", None) in (x, y):
            c.cid = c.link.cred_id
            c.link = None


# ---------------------------------------------------------------------------------------------- catalogue
@given("the Catalogue reports {n:d} active resource descriptions for {p:w}")
def catalogue_reports(ctx, n, p):
    part = U.participant(ctx, p)
    part.catalogue = {"kind": "count", "active": n}
    U.apply_catalogue(ctx, part)


@given("the Catalogue now reports {n:d} active resource descriptions for {p:w}")
def catalogue_now_reports(ctx, n, p):
    catalogue_reports(ctx, n, p)


@given("the Catalogue answers {code:d} for {p:w}")
def catalogue_answers(ctx, code, p):
    part = U.participant(ctx, p)
    part.catalogue = {"kind": "status", "status": code}
    U.apply_catalogue(ctx, part)


@given("the Catalogue does not answer for {p:w}")
def catalogue_hangs(ctx, p):
    part = U.participant(ctx, p)
    part.catalogue = {"kind": "hang", "ms": 15000}
    U.apply_catalogue(ctx, part)


# ------------------------------------------------------------------------------------ Tier 1 accounts
@given('Onboarding has recorded the Tier 1 users "{names}" for {p:w}')
def recorded_users(ctx, names, p):
    part = U.participant(ctx, p)
    U.require_unpublished(ctx, part, "Tier 1 users")
    part.users = [M.TUser(n.strip()) for n in names.split(",")]


@given("Onboarding has recorded no Tier 1 user for {p:w}")
def no_users(ctx, p):
    U.participant(ctx, p).users = []


@given("Onboarding answers 503 to the read of the recorded user ids of {p:w}")
def onboarding_fails(ctx, p):
    U.participant(ctx, p).onboarding = "503"


@given('updateUserById fails with 503 for the Tier 1 user "{u}" of {p:w}')
def user_update_fails(ctx, u, p):
    U.participant(ctx, p).user(u).update = "fail"


@given('the Tier 1 user "{u}" of {p:w} is already disabled')
def user_disabled(ctx, u, p):
    U.participant(ctx, p).user(u).enabled = False


@given('Users and Roles no longer knows the Tier 1 user "{u}" of {p:w}')
def user_unknown(ctx, u, p):
    U.participant(ctx, p).user(u).known = False


@given('Users and Roles also holds the enabled account "{u}" with organisation "{org}" that Onboarding did not record for {p:w}')
def other_user(ctx, u, org, p):
    part = U.participant(ctx, p)
    U.require_unpublished(ctx, part, "other accounts")
    if not hasattr(part, "other_users"):
        part.other_users = []
    tu = M.TUser(u)
    part.other_users.append(tu)
    mp = M.Mappings()
    M.users_mappings(M.Participant("x"), mp, extra_users=[tu])
    U.push_for(ctx, part, mp)


# ------------------------------------------------------------------------------------ Identity Provider
@given("the Identity Provider cannot be reached when {p:w} is read")
def idp_unreachable(ctx, p):
    part = U.participant(ctx, p)
    part.read = "unreachable"
    if part.name in ctx.published:
        mp = M.Mappings()
        ppath = f"{C.IDP_BASE}/participants/{part.pid}"
        for path in (ppath, f"{ppath}/status"):
            mp.add("stubs", M._m("GET", {"urlPath": path}, {"fault": "CONNECTION_RESET_BY_PEER"},
                                 priority=M.P_OVERRIDE), label="read-fail")
        U.push_for(ctx, part, mp)


@given("the Identity Provider answers {code:d} to the read of {p:w}")
def idp_read_answers(ctx, code, p):
    U.participant(ctx, p).read = str(code)


@given("the Identity Provider can be read again for {p:w}")
def idp_read_again(ctx, p):
    U.remove_label(ctx, U.participant(ctx, p), "read-fail")


@given("the Identity Provider answers 503 when {p:w} is set to OFFBOARDING and reading {p2:w} back shows ACTIVE")
def mark_503(ctx, p, p2):
    U.participant(ctx, p).mark = "503"


@given("the Identity Provider answers 500 when {p:w} is set to OFFBOARDING and reading {p2:w} back fails on every try")
def mark_500_readback(ctx, p, p2):
    U.participant(ctx, p).mark = "500-readback-fails"


@given("reading {p:w} back works again and shows ACTIVE")
def readback_again(ctx, p):
    U.remove_label(ctx, U.participant(ctx, p), "readback-fail")


@given("the call that sets {p:w} to OFFBOARDING times out but the Identity Provider makes the change")
def mark_timeout(ctx, p):
    U.participant(ctx, p).mark = "timeout-applies"


@given("the Identity Provider answers {code:d} to PUT status OFFBOARDED for {p:w}")
def offboarded_fails(ctx, code, p):
    U.participant(ctx, p).offboarded = str(code)


@given("the Identity Provider answers PUT status OFFBOARDED for {p:w} after {s:d} seconds")
def offboarded_delay(ctx, p, s):
    U.participant(ctx, p).offboarded = f"delay:{s * 1000}"


@given("the Identity Provider now accepts PUT status OFFBOARDED for {p:w}")
def offboarded_ok(ctx, p):
    U.remove_label(ctx, U.participant(ctx, p), "offboarded-fail")


@given('the Identity Provider answers 503 to the {action:w} of credential "{c}" of {p:w}')
def cred_action_fails(ctx, action, c, p):
    cred = U.participant(ctx, p).cred(c)
    if action == "suspension":
        cred.suspend = "fail"
    elif action == "revocation":
        cred.revoke = "fail"
    else:
        raise AssertionError(action)


@given("the Identity Provider answers {code:d} to every revocation of {p:w}")
def all_revocations_fail(ctx, code, p):
    for c in U.participant(ctx, p).creds:
        if c.status in ("VALID", "SUSPENDED"):
            c.revoke = "fail" if code == 503 else str(code)


@given('the Identity Provider holds the revocation of credential "{c}" of {p:w} without answering')
def revocation_hangs(ctx, c, p):
    U.participant(ctx, p).cred(c).revoke = "hang"


@given('credential "{c}" of {p:w} is found REVOKED just before its revocation')
def found_revoked(ctx, c, p):
    U.participant(ctx, p).cred(c).read = "revoked"


@given('the read of credential "{c}" of {p:w} before its revocation fails')
def cred_read_fails(ctx, c, p):
    U.participant(ctx, p).cred(c).read = "fail"


@given('the Identity Provider now handles credential "{c}" of {p:w} normally')
def cred_normal(ctx, c, p):
    part = U.participant(ctx, p)
    removed = False
    for label in (f"suspend-fail:{c}", f"revoke-fail:{c}", f"read-fail:{c}"):
        if f"{part.pid}:{label}" in ctx.labels:
            U.remove_label(ctx, part, label)
            removed = True
    assert removed, f"credential {c} of {p} had no failure set"


@given("the Identity Provider now accepts every revocation of {p:w}")
def all_revocations_ok(ctx, p):
    part = U.participant(ctx, p)
    for c in part.creds:
        if f"{part.pid}:revoke-fail:{c.name}" in ctx.labels:
            U.remove_label(ctx, part, f"revoke-fail:{c.name}")


@given('Users and Roles now accepts the update of "{u}" of {p:w}')
def user_ok(ctx, u, p):
    U.remove_label(ctx, U.participant(ctx, p), f"user-fail:{u}")


@given("Onboarding now answers the recorded user ids of {p:w}")
def onboarding_ok(ctx, p):
    U.remove_label(ctx, U.participant(ctx, p), "onboarding-fail")


@given("the Identity Provider now shows {p:w} with status {status:w}")
def now_shows(ctx, p, status):
    part = U.participant(ctx, p)
    U.ensure_published(ctx)
    mp = M.Mappings()
    M.status_override(part, mp, status)
    U.push_for(ctx, part, mp)


# --------------------------------------------------------------------------------- composite setups
@given("{p:w} is an ACTIVE consumer whose checks pass")
def consumer_passes(ctx, p):
    part = U.participant(ctx, p, create=True)
    part.status = "ACTIVE"
    part.roles = ["CONSUMER"]
    a = _add_agent(ctx, part, "a", "VALID")
    a.behaviour = {"kind": "summary", "agreements": 0, "negotiations": 0}


@given("{p:w} is an ACTIVE provider whose checks pass")
def provider_passes(ctx, p):
    consumer_passes(ctx, p)
    part = U.participant(ctx, p)
    part.roles = ["PROVIDER", "CONSUMER"]
    part.catalogue = {"kind": "count", "active": 0}


@given("{p:w} can be forced")
def can_be_forced(ctx, p):
    """P's latest attempt ended STOPPED with ACTIVE_CONTRACTS NOT_POSSIBLE (its only agent has no answer,
    D108) and ACTIVE_RESOURCE_DESCRIPTIONS NOT_APPLICABLE (a consumer)."""
    part = U.participant(ctx, p)
    if not part.agents:
        _add_agent(ctx, part, "a", "VALID")
    part.roles = ["CONSUMER"]
    for a in part.agents:
        a.behaviour = {"kind": "none"}
    resp = U.offboard(ctx, part, user="operator1")
    assert resp.status_code == 201, f"setup off-boarding of {p} answered {resp.status_code}: {resp.text[:300]}"
    body = resp.json()
    outcomes = {c["check"]: c["outcome"] for c in body["checks"]}
    assert body["result"] == "STOPPED" and outcomes.get("ACTIVE_CONTRACTS") == "NOT_POSSIBLE", \
        f"setup: {p} cannot be forced, attempt was {body['result']} {outcomes}"
    ctx.notes[f"stopped:{p}"] = body


@step('"{user}" has requested a forced off-boarding of {p:w}')
def has_requested(ctx, user, p):
    part = U.participant(ctx, p)
    resp = U.call(ctx, "POST", f"/v1/participants/{part.pid}/forcedOffboardingRequests",
                  body={"reason": U.FORCED_REASON}, user=user)
    assert resp.status_code == 201, f"setup request of {p} answered {resp.status_code}: {resp.text[:300]}"
    ctx.notes[f"request:{p}"] = resp.json()
    ctx.notes["R"] = resp.json()


@given("{p:w} has an earlier attempt that ended {result:w}")
def earlier_attempt(ctx, p, result):
    part = U.participant(ctx, p)
    resp = U.offboard(ctx, part, user="operator1")
    assert resp.status_code == 201 and resp.json()["result"] == result, \
        f"setup attempt of {p} answered {resp.status_code} {resp.text[:300]}, expected result {result}"
    ctx.notes[f"earlier:{p}"] = resp.json()
