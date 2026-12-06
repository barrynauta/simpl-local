"""Steps that describe participants, credentials, agents and the neighbours' answers (stub fixtures)."""
import json
import time

from behave import step, given

from harness import config, world as W
from harness.ctxlib import resolve, part


def new_part(ctx, name, roles):
    p = ctx.world.part(name, roles)
    ctx.parts[name] = p
    ctx.vars[name] = p.pid
    return p


def refresh_agents(ctx, p):
    if p.published:
        ctx.world.republish_agents(p)


def refresh_creds(ctx, p):
    if p.published:
        ctx.world.refresh_credentials(p)


# ------------------------------------------------------------------------------------------ participants
@step('a participant {name:w} with roles "{roles:q}"')
def step_part(ctx, name, roles):
    new_part(ctx, name, [r.strip() for r in roles.split(",")])


@step("a participant {name:w} that passes every check")
def step_part_pass(ctx, name):
    p = new_part(ctx, name, ["PROVIDER", "CONSUMER"])
    ctx.world.agent(p, "a", "VALID", ("counts", 0, 0))
    p.catalogue = ("active", 0)


@step("a consumer {name:w} that passes its check")
def step_consumer_pass(ctx, name):
    p = new_part(ctx, name, ["CONSUMER"])
    ctx.world.agent(p, "a", "VALID", ("counts", 0, 0))


@step("{name:w} has status {status:w}")
def step_status(ctx, name, status):
    part(ctx, name).status0 = status


@step("{name:w} is the governance authority")
def step_authority(ctx, name):
    part(ctx, name).is_authority = True


@step("{name:w} becomes the governance authority")
def step_becomes_authority(ctx, name):
    p = part(ctx, name)
    p.is_authority = True
    ctx.world.unpublish(p)
    ctx.world.publish(p)


@step("{name:w} has no applicant e-mail")
def step_no_email(ctx, name):
    part(ctx, name).email = None


@step('{name:w} has the organization "{org:q}"')
def step_org(ctx, name, org):
    part(ctx, name).org = org.replace("\\r", "\r").replace("\\n", "\n")
    part(ctx, name).lenient = True


@step("{name:w} has an organization of {n:d} characters")
def step_org_long(ctx, name, n):
    part(ctx, name).org = ("Org" + "x" * n)[:n]
    part(ctx, name).lenient = True


@step("{name:w} has never held a credential")
def step_never(ctx, name):
    p = part(ctx, name)
    p.agents = []
    p.explicit_creds = []


@step('{name:w} holds the credentials "{statuses:q}"')
def step_creds(ctx, name, statuses):
    part(ctx, name).explicit_creds = [s.strip() for s in statuses.split(",") if s.strip()]


@step("{name:w} holds {n:d} {status:w} credentials")
def step_creds_n(ctx, name, n, status):
    part(ctx, name).explicit_creds = [status] * n


@step("{name:w} has {n:d} agents that all report 0 agreements and 0 negotiations")
def step_n_agents(ctx, name, n):
    p = part(ctx, name)
    for i in range(n):
        ctx.world.agent(p, "n%02d" % (i + 1), "VALID", ("counts", 0, 0))


# ------------------------------------------------------------------------------------------ agents
@step('{name:w} has an agent "{alias:q}" reporting {a:d} agreements and {n:d} negotiations')
def step_agent_counts(ctx, name, alias, a, n):
    ctx.world.agent(part(ctx, name), alias, "VALID", ("counts", a, n))


@step('{name:w} has an agent "{alias:q}" whose latest credential is {status:w} and whose contract manager has no answer')
def step_agent_status(ctx, name, alias, status):
    ctx.world.agent(part(ctx, name), alias, status, ("none",))


@step('{name:w} has an agent "{alias:q}" with a valid credential and a contract manager with no answer')
def step_agent_none(ctx, name, alias):
    ctx.world.agent(part(ctx, name), alias, "VALID", ("none",))


@step('the contract manager of agent "{alias:q}" of {name:w} reports {a:d} agreements and {n:d} negotiations')
def step_cm_counts(ctx, alias, name, a, n):
    p = part(ctx, name)
    ctx.world.find_agent(p, alias).cm = ("counts", a, n)
    refresh_agents(ctx, p)


@step('the contract manager of agent "{alias:q}" of {name:w} does not answer within the time limit')
def step_cm_delay(ctx, alias, name):
    p = part(ctx, name)
    ctx.world.find_agent(p, alias).cm = ("delay", 12000)
    refresh_agents(ctx, p)


@step('the contract manager of agent "{alias:q}" of {name:w} answers after {ms:d} milliseconds with {a:d} agreements and {n:d} negotiations')
def step_cm_slow(ctx, alias, name, ms, a, n):
    p = part(ctx, name)
    ctx.world.find_agent(p, alias).cm = ("slow_ok", ms, a, n)
    refresh_agents(ctx, p)


@step('the contract manager of agent "{alias:q}" of {name:w} answers {code:d}')
def step_cm_status(ctx, alias, name, code):
    p = part(ctx, name)
    ctx.world.find_agent(p, alias).cm = ("status", code)
    refresh_agents(ctx, p)


@step('the contract manager of agent "{alias:q}" of {name:w} answers 200 with a body that has {variant:q}')
def step_cm_bad(ctx, alias, name, variant):
    p = part(ctx, name)
    ctx.world.find_agent(p, alias).cm = ("bad_body", "missing" if "missing" in variant else "negative")
    refresh_agents(ctx, p)


@step('the contract manager of agent "{alias:q}" of {name:w} resets the connection')
def step_cm_reset(ctx, alias, name):
    p = part(ctx, name)
    ctx.world.find_agent(p, alias).cm = ("reset",)
    refresh_agents(ctx, p)


@step('the contract manager of agent "{alias:q}" of {name:w} times out once and then reports {a:d} agreements and {n:d} negotiations')
def step_cm_retry(ctx, alias, name, a, n):
    p = part(ctx, name)
    ctx.world.find_agent(p, alias).cm = ("retry_ok", a, n)
    refresh_agents(ctx, p)


@step('agent "{alias:q}" of {name:w} has a host name that does not resolve')
def step_agent_unreachable(ctx, alias, name):
    ctx.world.find_agent(part(ctx, name), alias).cm = ("unreachable",)


@step('agent "{alias:q}" of {name:w} presents a certificate that the data space does not trust')
def step_agent_untrusted(ctx, alias, name):
    ctx.world.find_agent(part(ctx, name), alias).cm = ("untrusted",)


@step('agent "{alias:q}" of {name:w} answers with a certificate that is not a credential of {name2:w}')
def step_agent_wrong_cert(ctx, alias, name, name2):
    a = ctx.world.find_agent(part(ctx, name), alias)
    other = W.POOL.take()
    a.cred_id_override = W.POOL.credential_id(other)


@step('the agents of {name:w} are listed in the order "{aliases:q}"')
def step_agent_order(ctx, name, aliases):
    p = part(ctx, name)
    order = [a.strip() for a in aliases.split(",")]
    p.agents.sort(key=lambda a: order.index(a.alias))


# ------------------------------------------------------------------------------------------ identity provider faults
@step("the Identity Provider answers {code:d} when {name:w} is read")
def step_idp_get(ctx, code, name):
    part(ctx, name).faults["get_participant"] = code


@step("the Identity Provider answers {code:d} when {name:w} is set to OFFBOARDING")
def step_idp_put_off(ctx, code, name):
    part(ctx, name).faults["put_offboarding"] = ("code", code)


@step("the Identity Provider answers 500 when {name:w} is set to OFFBOARDING and 503 whenever its status is read back")
def step_idp_put_off_readback(ctx, name):
    p = part(ctx, name)
    p.faults["put_offboarding"] = ("code", 500)
    p.faults["status_get"] = 503


@step("setting {name:w} to OFFBOARDING times out although the Identity Provider applies it")
def step_idp_applied_slow(ctx, name):
    part(ctx, name).faults["put_offboarding"] = ("applied_but_slow", 12000)


@step("the Identity Provider answers {code:d} when {name:w} is set to OFFBOARDED")
def step_idp_put_offed(ctx, code, name):
    part(ctx, name).faults["put_offboarded"] = code


@step("the Identity Provider answers 200 to the status OFFBOARDED of {name:w} only after {ms:d} milliseconds")
def step_idp_offed_slow(ctx, name, ms):
    part(ctx, name).faults["put_offboarded_delay"] = ms


@step("the Identity Provider answers {code:d} to the revocation of credential {n:d} of {name:w}")
def step_idp_revoke_fail(ctx, code, n, name):
    part(ctx, name).faults.setdefault("revoke_fail", {})[n - 1] = code


@step("the Identity Provider answers {code:d} to every revocation of {name:w}")
def step_idp_revoke_all(ctx, code, name):
    part(ctx, name).faults.setdefault("revoke_fail", {})["all"] = code


@step("the Identity Provider answers {code:d} to the suspension of credential {n:d} of {name:w}")
def step_idp_suspend_fail(ctx, code, n, name):
    part(ctx, name).faults.setdefault("suspend_fail", {})[n - 1] = code


@step("credential {n:d} of {name:w} is revoked by someone else after the lists were read")
def step_external_revoke(ctx, n, name):
    part(ctx, name).faults["external_revoke"] = n - 1


@step("the Identity Provider answers 503 when credential {n:d} of {name:w} is read before its revocation")
def step_cred_read_fail(ctx, n, name):
    part(ctx, name).faults.setdefault("cred_read_fail", set()).add(n - 1)


@step("the Identity Provider has recovered for {name:w}")
def step_idp_recovered(ctx, name):
    """Remove every fault and keep the credential statuses the stub holds now (a later call sees them)."""
    p = part(ctx, name)
    ctx.world.adopt_current_credential_statuses(p)
    keep = {k: v for k, v in p.faults.items() if k in ("get_participant",) and False}
    p.faults = keep
    ctx.world.refresh_credentials(p)
    # participant mappings carry faults too: rewrite them, the participant scenario state is kept
    state = ctx.world.scenario_state("pst-" + p.pid)
    from harness.world import stubs
    stubs.remove_group("group", "idp:" + p.pid)
    ms = ctx.world._participant_mappings(p) + ctx.world._catalogue_mappings(p) + ctx.world._onboarding_mappings(p)
    ctx.world._tag(ms, "idp:" + p.pid)
    stubs.add(ms)
    if state:
        stubs.set_state("pst-" + p.pid, state)


@step("the revocation faults of the Identity Provider for {name:w} are removed")
def step_revoke_recovered(ctx, name):
    p = part(ctx, name)
    ctx.world.adopt_current_credential_statuses(p)
    for k in ("revoke_fail", "revoke_delay", "suspend_fail", "cred_read_fail", "external_revoke"):
        p.faults.pop(k, None)
    ctx.world.refresh_credentials(p)


@step("the participant status of {name:w} in the Identity Provider is set to {status:w}")
def step_set_status(ctx, name, status):
    ctx.world.set_participant_state(part(ctx, name), status)


# ------------------------------------------------------------------------------------------ catalogue, onboarding, users
@step("the Catalogue reports {n:d} active resource descriptions for {name:w}")
def step_cat_n(ctx, n, name):
    part(ctx, name).catalogue = ("active", n)


@step("the Catalogue answers {code:d} for {name:w}")
def step_cat_code(ctx, code, name):
    part(ctx, name).catalogue = ("status", code)


@step("the Catalogue answers 409 invalidState for {name:w}")
def step_cat_conflict(ctx, name):
    part(ctx, name).catalogue = ("conflict",)


@step("the Catalogue does not answer within the time limit for {name:w}")
def step_cat_silent(ctx, name):
    part(ctx, name).catalogue = ("silent", 12000)


@step("Onboarding has recorded {n:d} Tier 1 users for {name:w}, all enabled")
def step_tier1(ctx, n, name):
    p = part(ctx, name)
    for _ in range(n):
        p.tier1.append(W.new_tier1_user(ctx.world.rid))


@step("Tier 1 user {n:d} of {name:w} is already disabled")
def step_user_disabled(ctx, n, name):
    part(ctx, name).tier1[n - 1]["enabled"] = False


@step("Users and Roles answers {code:d} when Tier 1 user {n:d} of {name:w} is updated")
def step_user_put_fail(ctx, code, n, name):
    p = part(ctx, name)
    p.user_faults[p.tier1[n - 1]["id"]] = {"put": code}


@step("Users and Roles does not know Tier 1 user {n:d} of {name:w}")
def step_user_unknown(ctx, n, name):
    p = part(ctx, name)
    p.user_faults[p.tier1[n - 1]["id"]] = {"get": 404}


@step("Onboarding answers 503 when the Tier 1 users of {name:w} are read")
def step_onboarding_down(ctx, name):
    part(ctx, name).onboarding = "503"


@step("Users and Roles holds an enabled account {uname:w} of the same organization that Onboarding did not record for {name:w}")
def step_foreign_user(ctx, uname, name):
    p = part(ctx, name)
    u = W.new_tier1_user(ctx.world.rid)
    p.foreign = getattr(p, "foreign", {})
    p.foreign[uname] = u
    # published but not recorded: add the mappings by hand
    ms = ctx.world._user_mappings(type("X", (), {"tier1": [u], "user_faults": {}})())
    ctx.world._tag(ms, "idp:" + p.pid)
    from harness.world import stubs
    stubs.add(ms)


@step("I fail the same agent host for {n:d} more participants")
def step_fail_more(ctx, n):
    fail_more(ctx, n, 500, True)


@step("I fail the same agent host with status {code:d} for {n:d} more participants")
def step_fail_more_code(ctx, code, n):
    fail_more(ctx, n, code, False)


def fail_more(ctx, n, code, expect_not_possible):
    """Four more attempts whose agent answers 500 on the host of Q1 open the breaker of that host (5 failures)."""
    from harness.ctxlib import offboard
    q1 = ctx.parts["Q1"]
    host = ctx.world.find_agent(q1, "a").fqdn
    for i in range(n):
        name = "Q%d" % (i + 2)
        q = ctx.world.part(name, ["CONSUMER"])
        ctx.parts[name] = q
        a = ctx.world.agent(q, "a", "VALID", ("status", code))
        a.fqdn = host
        a.cred_id = W.POOL.credential_id(host)
        resp = offboard(ctx, name)
        assert resp.status_code == 201, "setup attempt %s answered %s" % (name, resp.status_code)
        if expect_not_possible:
            assert ctx.attempt["checks"][0]["outcome"] == "NOT_POSSIBLE"
    ctx.breaker_t5 = time.time()


@step("the circuit breaker of the host is still within its open period of 60 seconds")
def step_breaker_window(ctx):
    """Setup guard (SR-03): when the setup took too long the breaker has closed and the scenario says nothing about the product."""
    if time.time() - ctx.breaker_t5 > 50:
        ctx.scenario.skip("setup too slow: more than 50 seconds since the fifth failure, the open period of E107 may have ended")


@step("P uses the agent host of Q1 and Q1's host now answers {a:d} agreements and {n:d} negotiations")
def step_same_host(ctx, a, n):
    p = ctx.parts["P"]
    host = ctx.world.find_agent(ctx.parts["Q1"], "a").fqdn
    ag = ctx.world.find_agent(p, "a")
    ag.fqdn = host
    ag.cred_id = W.POOL.credential_id(host)
    ag.cm = ("counts", a, n)


@step("Users and Roles can update Tier 1 user {n:d} of {name:w} again")
def step_user_fixed(ctx, n, name):
    p = part(ctx, name)
    p.user_faults.pop(p.tier1[n - 1]["id"], None)
    ctx.world.refresh_users(p)


@step("Onboarding answers normally again for {name:w}")
def step_onboarding_fixed(ctx, name):
    p = part(ctx, name)
    p.onboarding = "ok"
    ctx.world.unpublish_group_onboarding = True
    from harness.world import stubs
    stubs.remove_group("group", "idp:" + p.pid)
    ctx.world.adopt_current_credential_statuses(p)
    state = ctx.world.scenario_state("pst-" + p.pid)
    ms = ctx.world._participant_mappings(p) + ctx.world._catalogue_mappings(p) + ctx.world._onboarding_mappings(p)
    ctx.world._tag(ms, "idp:" + p.pid)
    stubs.add(ms)
    if state:
        stubs.set_state("pst-" + p.pid, state)


@step("the Identity Provider holds the revocation of credential {n:d} of {name:w} without answering")
def step_revoke_hang(ctx, n, name):
    part(ctx, name).faults.setdefault("revoke_delay", {})[n - 1] = 70000
