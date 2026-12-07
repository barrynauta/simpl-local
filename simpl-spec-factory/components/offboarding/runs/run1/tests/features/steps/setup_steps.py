"""Given steps: who calls, and what the neighbours of the Offboarding service answer (stubs, D103)."""
import time

from behave import given, step

from lib import harness as h
from lib import stubs

STATUSES = h.STATUSES
_add_agent = h.add_agent


@given('I am "{user}"')
@given('I am an authenticated user "{user}"')
def i_am(context, user):
    context.user = h.user_name(h.resolve(context, user))


# ---- participant profiles -----------------------------------------------------------------------------------------
def _profile(context, alias, roles):
    spec = h.participant(context, alias)
    spec.status = "ACTIVE"
    spec.roles = roles
    spec.agents = []
    spec.credentials = {s: [] for s in STATUSES}
    _add_agent(context, spec, "agent-a.example", "VALID")
    h.set_agent(context, "agent-a.example", (0, 0))
    spec.catalogue = 0
    spec.tier1 = []
    return spec


@given("participant {p:w} is an ACTIVE consumer whose checks pass")
def consumer_passing(context, p):
    _profile(context, p, ["CONSUMER"])


@given("participant {p:w} is an ACTIVE provider whose checks pass")
def provider_passing(context, p):
    _profile(context, p, ["PROVIDER"])


@given("participant {p:w} is an ACTIVE provider and consumer whose checks pass")
def both_passing(context, p):
    _profile(context, p, ["PROVIDER", "CONSUMER"])


@given("participant {p:w} exists with status {status:w}")
def exists_with_status(context, p, status):
    spec = h.participant(context, p)
    spec.status = status
    spec.agents = []
    spec.credentials = {s: [] for s in STATUSES}


@given("participant {p:w} does not exist")
def does_not_exist(context, p):
    h.participant(context, p).exists = False


@given("participant {p:w} has status {status:w}")
def has_status(context, p, status):
    spec = h.participant(context, p)
    spec.status = status
    spec.status_pinned = True


@given("participant {p:w} has isAuthority {value:w}")
def has_is_authority(context, p, value):
    h.participant(context, p).is_authority = {"true": True, "false": False}.get(value)


@given('participant {p:w} has participantRoles "{roles}"')
def has_roles(context, p, roles):
    h.participant(context, p).roles = [r.strip() for r in roles.split(",") if r.strip()]


@given('participant {p:w} has applicantEmail "{email}"')
def has_email(context, p, email):
    h.participant(context, p).applicant_email = h.resolve(context, email)


@given("participant {p:w} has no applicantEmail")
def has_no_email(context, p):
    h.participant(context, p).applicant_email = None


@given('participant {p:w} has organization "{org}"')
def has_org(context, p, org):
    org = h.resolve(context, org).replace("\\r", "\r").replace("\\n", "\n")
    h.participant(context, p).organization = org


@given("participant {p:w} has an organization of {n:d} characters")
def has_long_org(context, p, n):
    base = "Org" + context.rid
    h.participant(context, p).organization = (base + "x" * n)[:n]


# ---- agents and credentials ------------------------------------------------------------------------------------
@given("participant {p:w} has no agent")
def no_agent(context, p):
    h.participant(context, p).agents = []


@given('participant {p:w} has agent "{host}" whose latest credential is {status:w}')
def has_agent(context, p, host, status):
    _add_agent(context, h.participant(context, p), h.resolve(context, host), status)


@given('participant {p:w} has agent "{host}" whose server certificate is not one of its credentials')
def has_agent_foreign_cert(context, p, host):
    _add_agent(context, h.participant(context, p), h.resolve(context, host), "VALID", own=False)


@given("participant {p:w} holds credentials")
def holds_credentials(context, p):
    """Table: status | count. Agent credentials of that status count towards the number."""
    spec = h.participant(context, p)
    for row in context.table:
        status, count = row["status"], int(row["count"])
        ids = spec.credentials[status]
        while len(ids) < count:
            ids.append(stubs.random_credential_id())
        del ids[count:]


@given("participant {p:w} holds {n:d} VALID credentials")
def holds_n_valid(context, p, n):
    spec = h.participant(context, p)
    ids = spec.credentials["VALID"]
    while len(ids) < n:
        ids.append(stubs.random_credential_id())
    del ids[n:]


@given("participant {p:w} holds no credential in any status")
def holds_none(context, p):
    spec = h.participant(context, p)
    spec.credentials = {s: [] for s in STATUSES}
    spec.agents = []


@given("every credential of {p:w} is REVOKED or EXPIRED")
def all_revoked(context, p):
    spec = h.participant(context, p)
    for s in ("VALID", "SUSPENDED"):
        for i, cid in enumerate(list(spec.credentials[s])):
            spec.credentials["REVOKED" if i % 2 == 0 else "EXPIRED"].append(cid)
        spec.credentials[s] = []
    if not spec.all_credential_ids():
        spec.credentials["REVOKED"].append(stubs.random_credential_id())
        spec.credentials["EXPIRED"].append(stubs.random_credential_id())
    for a in spec.agents:
        a.credential_status = h.participant(context, p)._status_of(a.credential_id)


@given("the credentials of {p:w} revoked by the last attempt are now REVOKED")
def revoked_now(context, p):
    """The test changes the stub's answer between the steps (D103)."""
    spec = h.participant(context, p)
    revoked = {c.path.rsplit("/", 1)[-1] for c in h.credential_patches(context, p, "REVOKED", since=context.scenario_started)
               if c.status == 200}
    for s in ("VALID", "SUSPENDED"):
        keep = []
        for cid in spec.credentials[s]:
            (spec.credentials["REVOKED"].append(cid) if cid in revoked else keep.append(cid))
        spec.credentials[s] = keep
    suspended = {c.path.rsplit("/", 1)[-1] for c in h.credential_patches(context, p, "SUSPENDED", since=context.scenario_started)
                 if c.status == 200}
    keep = []
    for cid in spec.credentials["VALID"]:
        (spec.credentials["SUSPENDED"].append(cid) if cid in suspended else keep.append(cid))
    spec.credentials["VALID"] = keep
    for a in spec.agents:
        a.credential_status = spec._status_of(a.credential_id)
    spec.credential_faults = {}
    context.dirty.add(p)   # reinstall the stub so the earlier fault answers (503) are gone before the repeat


@given("the Identity Provider now shows {p:w} with status {status:w}")
def now_status(context, p, status):
    spec = h.participant(context, p)
    spec.status = status
    spec.status_pinned = True


# ---- Identity Provider faults ------------------------------------------------------------------------------------
@given('the Identity Provider answers "{kind}" to the read of {p:w}')
def idp_read_fault(context, p, kind):
    h.participant(context, p).read_fault = kind


@given('the Identity Provider answers "{kind}" when {p:w} is set to {status:w}')
def idp_status_fault(context, p, kind, status):
    h.participant(context, p).status_put[status] = kind


@given('the Identity Provider answers "{kind}" when credential {n:d} of {p:w} is set to {target:w}')
def idp_credential_fault(context, kind, n, p, target):
    spec = h.participant(context, p)
    cid = spec.all_credential_ids()[n - 1]
    spec.credential_faults.setdefault(cid, {})[target] = kind


@given('the Identity Provider answers "{kind}" to every revocation of {p:w}')
def idp_every_revocation(context, kind, p):
    spec = h.participant(context, p)
    for cid in spec.all_credential_ids():
        spec.credential_faults.setdefault(cid, {})["REVOKED"] = kind


@given('the Identity Provider answers "{kind}" to every suspension of {p:w}')
def idp_every_suspension(context, kind, p):
    spec = h.participant(context, p)
    for cid in spec.all_credential_ids():
        spec.credential_faults.setdefault(cid, {})["SUSPENDED"] = kind


# ---- Contract Manager, Catalogue -----------------------------------------------------------------------------------
@given('the Contract Manager on "{host}" reports {a:d} agreements and {n:d} negotiations')
def contract_counts(context, host, a, n):
    h.set_agent(context, h.resolve(context, host), (a, n))


@given('the Contract Manager on "{host}" answers "{answers}"')
def contract_answers(context, host, answers):
    seq = []
    for word in answers.split(","):
        word = word.strip()
        if "/" in word:
            a, n = word.split("/")
            seq.append((int(a), int(n)))
        else:
            seq.append(word)
    h.set_agent(context, h.resolve(context, host), seq)


@given("the Catalogue reports {n:d} active resource descriptions for {p:w}")
def catalogue_count(context, n, p):
    h.participant(context, p).catalogue = n


@given('the Catalogue answers "{kind}" for {p:w}')
def catalogue_fault(context, kind, p):
    h.participant(context, p).catalogue = kind


# ---- Onboarding, Users and Roles -----------------------------------------------------------------------------------
@given('Onboarding has recorded the Tier 1 accounts "{aliases}" for {p:w}')
def tier1_recorded(context, aliases, p):
    spec = h.participant(context, p)
    spec.tier1 = []
    for alias in [a.strip() for a in aliases.split(",") if a.strip()]:
        uid = h.user_id(context, alias)
        spec.tier1.append(uid)
        spec.users.setdefault(uid, {"enabled": True})


@given("Onboarding has recorded no Tier 1 account for {p:w}")
def tier1_none(context, p):
    h.participant(context, p).tier1 = []


@given('Onboarding answers "{kind}" to the read of the Tier 1 accounts of {p:w}')
def tier1_fault(context, kind, p):
    h.participant(context, p).tier1 = kind


@given('Users and Roles holds account {u:w} with organisation "{org}" that Onboarding did not record for {p:w}')
def unrecorded_account(context, u, org, p):
    uid = h.user_id(context, u)
    h.participant(context, p).users[uid] = {"enabled": True, "organisation": org}


@given("in Users and Roles account {u:w} of {p:w} is already disabled")
def account_disabled(context, u, p):
    h.participant(context, p).users[h.user_id(context, u)]["enabled"] = False


@given("in Users and Roles account {u:w} of {p:w} is now disabled")
def account_now_disabled(context, u, p):
    account_disabled(context, u, p)


@given("Users and Roles no longer knows account {u:w} of {p:w}")
def account_unknown(context, u, p):
    h.participant(context, p).users[h.user_id(context, u)]["exists"] = False


@given('Users and Roles answers "{kind}" to the update of account {u:w} of {p:w}')
def account_put_fault(context, kind, u, p):
    h.participant(context, p).users[h.user_id(context, u)]["put_fault"] = kind


@given('Users and Roles accepts the update of account {u:w} of {p:w} again')
def account_put_ok(context, u, p):
    h.participant(context, p).users[h.user_id(context, u)].pop("put_fault", None)


@given('in Users and Roles account {u:w} of {p:w} has roles "{roles}", first name, last name, user name and e-mail set')
def account_full(context, u, p, roles):
    uid = h.user_id(context, u)
    h.participant(context, p).users[uid].update({
        "roles": [r.strip() for r in roles.split(",")], "firstName": "Ada", "lastName": "Lovelace",
        "username": "ada-" + context.rid, "email": "ada-%s@acme.example" % context.rid})


# ---- circuit breaker hygiene -----------------------------------------------------------------------------------------
@given('the circuit breaker for "{host}" is closed')
def breaker_closed(context, host):
    """Harness step, not a criterion: makes sure earlier scenarios did not leave the breaker of a shared agent host
    open (ARCH-34, C28). It probes first with a throwaway attempt whose agent answers 1 agreement (a successful
    call; the attempt stops on a FAILED contract check, nothing changes for it). Only when the probe does not reach
    the agent does it wait out the open breaker (61 s) and probe again. It fails when the breaker stays open
    (SR-42), so a later STOPPED result is never blamed on the build."""
    host = h.resolve(context, host)
    if "store-down" in context.scenario.effective_tags:
        return   # those scenarios call the backend without its store, which has breakers of its own
    previous = context.agent_answers.get(host)
    closed = False
    for attempt in range(3):
        alias = "_warm%d_%d" % (len(context.participants), attempt)
        spec = h.participant(context, alias)
        spec.roles = ["CONSUMER"]
        spec.agents = []
        spec.credentials = {s: [] for s in STATUSES}
        _add_agent(context, spec, host, "VALID")
        h.set_agent(context, host, (1, 0))
        resp = h.offboard(context, alias)
        checks = {c["check"]: c["outcome"] for c in resp.json().get("checks", [])} if resp.status_code == 201 else {}
        if checks.get("ACTIVE_CONTRACTS") == "FAILED":
            closed = True
            break
        time.sleep(61)
    if previous is not None:
        h.set_agent(context, host, previous)
        h.sync(context)
    else:   # leave the host as it was: no answer set (the scenario sets its own, or sync installs 404, D108)
        context.agent_answers.pop(host, None)
        context.dirty.discard("@agent:" + host)
        for mid in context.agent_mapping_ids.pop(host, []):
            context.agents_wm.remove(mid)
    assert closed, f"the circuit breaker for {host} did not close within three probes"
    h.mark(context)
    context.resp = None


@given('no answer is set for the Contract Manager on "{host}"')
def agent_no_answer(context, host):
    """D108: a host with no answer set answers 404, the WireMock default (sync installs it explicitly)."""
    h.set_agent(context, h.resolve(context, host), "none")


@step("I wait {n:d} seconds")
def wait_seconds(context, n):
    time.sleep(n)


@given('the circuit breaker for "{host}" has been opened by {n:d} failed calls')
def breaker_opened(context, host, n):
    """Five attempts of throwaway participants whose only agent answers 500 (not retried: one failure each)."""
    host = h.resolve(context, host)
    for i in range(n):
        alias = "_open%d" % i
        spec = h.participant(context, alias)
        spec.roles = ["CONSUMER"]
        spec.agents = []
        spec.credentials = {s: [] for s in STATUSES}
        _add_agent(context, spec, host, "VALID")
        h.set_agent(context, host, "500")
        resp = h.offboard(context, alias)
        assert resp.status_code == 201, f"setup attempt {i}: {resp.status_code}"
    h.mark(context)
    context.resp = None


def _only(context, p):
    spec = h.participant(context, p)
    spec.agents = []
    x = h.agent_cred(context)
    for s in STATUSES:
        if x in spec.credentials[s]:
            spec.credentials[s].remove(x)
    return spec


@given('participant {p:w} has only agent "{host}" whose latest credential is {status:w}')
def has_only_agent(context, p, host, status):
    _add_agent(context, _only(context, p), h.resolve(context, host), status)


@given('participant {p:w} has only agent "{host}" whose server certificate is not one of its credentials')
def has_only_agent_foreign(context, p, host):
    _add_agent(context, _only(context, p), h.resolve(context, host), "VALID", own=False)
