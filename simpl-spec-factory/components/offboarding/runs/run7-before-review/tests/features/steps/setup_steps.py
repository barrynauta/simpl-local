"""Given steps: what the neighbours answer."""
from behave import given, step, use_step_matcher

from lib import config, helpers, world
from lib.helpers import participant

use_step_matcher("re")
P = r"(?P<name>[PQG])"


def names(text):
    return [t.strip() for t in text.split(",") if t.strip()]


@given(r'I am "(?P<user>[\w-]+)"')
def i_am(context, user):
    context.user = user


@step(r"the calls go to the lock-test backend")
def to_locktest(context):
    context.api_url = config.LOCK_TTL_API_URL


@given(P + r" is an ACTIVE consumer whose checks pass")
def consumer(context, name):
    helpers.consumer_that_passes(context, name)


@given(r"participant " + P + r" is ACTIVE")
def active(context, name):
    helpers.consumer_that_passes(context, name)


@given(P + r" is an ACTIVE provider whose checks pass")
def provider(context, name):
    p = helpers.consumer_that_passes(context, name)
    p.roles = ["PROVIDER", "CONSUMER"]
    p.apply()


@given(P + r" is an ACTIVE participant without any agent or credential")
def bare(context, name):
    helpers.new_participant(context, name).apply()


@given(P + r" is an ACTIVE provider without any agent or credential")
def bare_provider(context, name):
    p = helpers.new_participant(context, name)
    p.roles = ["PROVIDER"]
    p.apply()


@given(P + r" is an ACTIVE consumer without any agent")
def no_agent(context, name):
    helpers.new_participant(context, name).apply()


@given(r"no participant " + P + r" exists")
def missing(context, name):
    p = helpers.new_participant(context, name)
    p.exists = False
    p.apply()


@given(r"participant " + P + r" has status (?P<status>OFFBOARDING|OFFBOARDED)")
def with_status(context, name, status):
    p = helpers.consumer_that_passes(context, name)
    p.status = status
    for c in p.credentials.values():
        c.status = "REVOKED" if status == "OFFBOARDED" else "SUSPENDED"
    p.apply()


@given(P + r" is in OFFBOARDING with the credentials already revoked or expired")
def offboarding_nothing_left(context, name):
    p = helpers.consumer_that_passes(context, name)
    p.status = "OFFBOARDING"
    p.cred("a").status = "REVOKED"
    p.add_credential("old", "EXPIRED")
    p.apply()


@given(r"participant " + P + r" is the governance authority")
def authority(context, name):
    p = helpers.consumer_that_passes(context, name)
    p.authority = True
    p.apply()


@given(P + r' has participantRoles "(?P<roles>[A-Z, ]+)"')
def roles(context, name, roles):
    p = participant(context, name)
    p.roles = names(roles)
    p.apply()


@given(P + r' has the applicantEmail "(?P<email>[^"]+)"')
def email(context, name, email):
    p = participant(context, name)
    p.email = email
    p.apply()


@given(P + r" has no applicantEmail")
def no_email(context, name):
    p = participant(context, name)
    p.email = None
    p.apply()


@given(P + r' has the organization "(?P<org>.+)"')
def organization(context, name, org):
    p = participant(context, name)
    p.organization = org.replace("\\r", "\r").replace("\\n", "\n")
    p.apply()


@given(P + r" holds the credentials")
def credentials(context, name):
    """Table credential | status | agent. A credential named like an agent is that agent's own."""
    p = participant(context, name)
    p.credentials.clear()
    for row in context.table:
        if row["agent"] not in p.agents:
            p.add_agent(row["agent"], credential=False)
        p.add_credential(row["credential"], row["status"], row["agent"])
    p.apply()


@given(P + r" holds (?P<count>\d+) VALID credentials")
def many_credentials(context, name, count):
    p = participant(context, name)
    for i in range(int(count) - len(p.credentials)):
        p.add_credential(f"m{i}", "VALID", "a")
    p.apply()


@given(r"the Identity Provider lists the agents of " + P + r"")
def agents(context, name):
    """Table agent | latest credential. Every agent gets its own host and certificate."""
    p = participant(context, name)
    p.agents.clear()
    p.credentials.clear()
    for row in context.table:
        p.add_agent(row["agent"], row["latest credential"])
    p.apply()


@given(P + r" has (?P<count>\d+) agents with a VALID credential that all report nothing")
def many_agents(context, name, count):
    p = participant(context, name)
    p.agents.clear()
    p.credentials.clear()
    for i in range(int(count)):
        p.add_agent(f"g{i:02d}")
    p.apply()


# ---- Contract Manager -------------------------------------------------------
AGENT = r'the Contract Manager of agent "(?P<alias>\w+)" of ' + P


@step(AGENT + r" (?:now )?reports (?P<a>\d+) agreements? and (?P<n>\d+) negotiations?")
def reports(context, alias, name, a, n):
    p = participant(context, name)
    p.agent(alias).answers = [("summary", int(a), int(n))]
    p.apply()


@step(AGENT + r" reports (?P<a>\d+) agreements? and (?P<n>\d+) negotiations? after (?P<s>\d+) seconds")
def reports_late(context, alias, name, a, n, s):
    p = participant(context, name)
    p.agent(alias).answers = [("summary", int(a), int(n), int(s) * 1000)]
    p.apply()


@given(AGENT + r" answers (?P<code>\d{3})")
def agent_status(context, alias, name, code):
    p = participant(context, name)
    p.agent(alias).answers = [("status", int(code))]
    p.apply()


@given(AGENT + r" does not answer")
def agent_silent(context, alias, name):
    p = participant(context, name)
    p.agent(alias).answers = [("silent", 120000)]
    p.apply()


@given(AGENT + r" answers 200 with the body '(?P<raw>.*)'")
def agent_raw(context, alias, name, raw):
    p = participant(context, name)
    p.agent(alias).answers = [("raw", raw)]
    p.apply()


@given(AGENT + r" times out once and then reports 0 agreements and 0 negotiations")
def agent_slow_once(context, alias, name):
    p = participant(context, name)
    p.agent(alias).answers = [("silent", 15000), ("summary", 0, 0)]
    p.apply()


@given(r'agent "(?P<alias>\w+)" of ' + P + r" has a host name that does not resolve")
def unresolvable(context, alias, name):
    p = participant(context, name)
    p.agent(alias).host = f"agent-nowhere-{context.rid}.example"
    p.apply()


@given(r'agent "(?P<alias>\w+)" of ' + P + r" presents a certificate that is not one of the credentials of (?:P|Q)")
def wrong_certificate(context, alias, name):
    p = participant(context, name)
    other = world.random_credential_id()
    p.agent(alias).cert_id = other
    if alias in p.credentials:
        p.credentials[alias].id = other
    p.apply()


@given(r'the circuit breaker of agent "(?P<alias>\w+)" of ' + P + r" is opened by 5 failed calls in a row")
def open_breaker(context, alias, name):
    p = participant(context, name)
    world.burn_host(p.agent(alias).host)
    p.agent(alias).answers = [("status", 500)]
    p.apply()
    for _ in range(5):
        r = helpers.offboard(context, name, keep=False)
        helpers.expect_status(r, 201)
    p.agent(alias).answers = [("summary", 0, 0)]
    p.apply()
    helpers.reset_marks(context)


# ---- Catalogue --------------------------------------------------------------
@step(r"the Catalogue (?:now )?reports (?P<n>\d+) active resource descriptions? for " + P + r"")
def catalogue(context, n, name):
    p = participant(context, name)
    p.catalogue = ("count", int(n))
    p.apply()


@given(r"the Catalogue answers (?P<code>\d{3}) for " + P + r"")
def catalogue_status(context, code, name):
    p = participant(context, name)
    p.catalogue = ("status", int(code))
    p.apply()


@given(r"the Catalogue does not answer for " + P + r"")
def catalogue_silent(context, name):
    p = participant(context, name)
    p.catalogue = ("silent",)
    p.apply()


# ---- Onboarding, Users and Roles --------------------------------------------
@given(r'Onboarding has recorded the Tier 1 users "(?P<users>[\w, ]+)" for ' + P + r"")
def recorded(context, users, name):
    p = participant(context, name)
    for alias in names(users):
        p.add_user(alias)
    p.apply()


@given(r'Users and Roles also holds the enabled account "(?P<alias>\w+)" with organisation "(?P<org>[^"]+)" '
       r"that Onboarding did not record for " + P + r"")
def unrecorded(context, alias, org, name):
    p = participant(context, name)
    p.add_user(alias, recorded=False).organization = org
    p.apply()


@given(r'the Tier 1 account "(?P<alias>\w+)" of ' + P + r" is already disabled")
def disabled(context, alias, name):
    p = participant(context, name)
    p.users[alias].enabled = False
    p.apply()


@given(r'Users and Roles no longer knows the Tier 1 account "(?P<alias>\w+)" of ' + P + r"")
def unknown_user(context, alias, name):
    p = participant(context, name)
    p.users[alias].unknown = True
    p.apply()


@step(r'Users and Roles answers (?P<code>\d{3}) to the update of the Tier 1 account "(?P<alias>\w+)" of ' + P + r"")
def user_put_fails(context, code, alias, name):
    p = participant(context, name)
    p.users[alias].put_fail = int(code)
    p.apply()


@step(r"Users and Roles now accepts every update for " + P + r"")
def user_put_ok(context, name):
    p = participant(context, name)
    for u in p.users.values():
        u.put_fail = None
    p.apply()


@given(r"Onboarding answers (?P<code>\d{3}) to the read of the Tier 1 users of " + P + r"")
def onboarding_fails(context, code, name):
    p = participant(context, name)
    p.onboarding = ("status", int(code))
    p.apply()


# ---- Identity Provider ------------------------------------------------------
@given(r'the Identity Provider answers (?P<code>\d{3}) to the revocation of credential "(?P<c>\w+)" of ' + P + r"")
def revoke_fails(context, code, c, name):
    p = participant(context, name)
    p.cred(c).revoke_fail = int(code)
    p.apply()


@given(r"the Identity Provider answers (?P<code>\d{3}) to every revocation of " + P + r"")
def revoke_all_fail(context, code, name):
    p = participant(context, name)
    for c in p.credentials.values():
        c.revoke_fail = int(code)
    p.apply()


@given(r'the Identity Provider answers (?P<code>\d{3}) to the suspension of credential "(?P<c>\w+)" of ' + P + r"")
def suspend_fails(context, code, c, name):
    p = participant(context, name)
    p.cred(c).suspend_fail = int(code)
    p.apply()


@step(r"the Identity Provider now accepts every revocation of " + P + r"")
def revoke_ok(context, name):
    p = participant(context, name)
    for c in p.credentials.values():
        c.revoke_fail = None
        c.suspend_fail = None
        c.revoke_hold = False
        c.read_fail = None
    p.apply()


@given(r'the Identity Provider holds the revocation of credential "(?P<c>\w+)" of ' + P + r" without answering")
def revoke_held(context, c, name):
    p = participant(context, name)
    p.cred(c).revoke_hold = True
    p.apply()


@given(r'credential "(?P<c>\w+)" of ' + P + r" is found REVOKED when it is read just before its revocation")
def revoked_by_other(context, c, name):
    p = participant(context, name)
    p.cred(c).read_status = "REVOKED"
    p.apply()


@given(r'reading credential "(?P<c>\w+)" of ' + P + r" before its revocation answers (?P<code>\d{3}) on every try")
def read_fails(context, c, name, code):
    p = participant(context, name)
    p.cred(c).read_fail = int(code)
    p.apply()


@given(r"the Identity Provider answers (?P<code>\d{3}) when " + P + r" is set to (?P<target>OFFBOARDING|OFFBOARDED)")
def put_fails(context, code, name, target):
    p = participant(context, name)
    p.put[target] = ("fail", int(code))
    p.apply()


@given(r"the Identity Provider answers 500 when " + P + r" is set to OFFBOARDING and reading (?:P|Q) back fails on every try")
def put_and_readback_fail(context, name):
    p = participant(context, name)
    p.put["OFFBOARDING"] = ("fail", 500)
    p.read_fail_after_mark = 503
    p.apply()


@step(r"reading " + P + r" back works again and shows ACTIVE")
def readback_works(context, name):
    p = participant(context, name)
    p.read_fail_after_mark = None
    p.put.pop("OFFBOARDING", None)
    p.status = "ACTIVE"
    p.apply()


@given(r"the call that sets " + P + r" to OFFBOARDING times out although the Identity Provider makes the change")
def put_timeout(context, name):
    p = participant(context, name)
    p.put["OFFBOARDING"] = ("delay", 15000)
    p.apply()


@given(r"the Identity Provider makes the change of " + P + r" to (?P<target>OFFBOARDING|OFFBOARDED) at once "
       r"and answers after (?P<s>\d+) seconds")
def put_slow(context, name, target, s):
    p = participant(context, name)
    p.put[target] = ("delay", int(s) * 1000)
    p.apply()


@step(r"the Identity Provider now accepts every status change of " + P + r"")
def put_ok(context, name):
    p = participant(context, name)
    p.put.clear()
    p.apply()


@step(r"the Identity Provider answers (?P<code>\d{3}) to every read of " + P + r"")
def read_p_fails(context, code, name):
    p = participant(context, name)
    p.read_fail = int(code)
    p.apply()


@step(r"the Identity Provider answers the reads of " + P + r" again")
def read_p_ok(context, name):
    p = participant(context, name)
    p.read_fail = None
    p.apply()


@step(r"the Identity Provider now shows " + P + r" with status (?P<status>ACTIVE|OFFBOARDING|OFFBOARDED)")
def set_status(context, name, status):
    """The status was changed another way (not by this scenario's calls)."""
    p = participant(context, name)
    p.status = status
    p.apply()


# ---- forced requests --------------------------------------------------------
@step(P + r" can be forced")
def can_force(context, name):
    helpers.make_forceable(context, name)


@step(r'"(?P<user>[\w-]+)" has requested a forced off-boarding of ' + P + r"")
def has_requested(context, user, name):
    r = helpers.create_request(context, name, user=user)
    helpers.expect_status(r, 201)
    helpers.reset_marks(context)


use_step_matcher("parse")

use_step_matcher("re")


@given(P + r" holds one (?P<status>VALID|SUSPENDED|REVOKED|EXPIRED) credential and no agent")
def orphan_credential(context, name, status):
    p = participant(context, name)
    p.add_credential("old", status, None)
    p.apply()


@given(r'the recorded credential ids of the agents "(?P<one>\w+)" and "(?P<two>\w+)" of ' + P + r" are swapped")
def swap(context, one, two, name):
    """The Identity Provider lists each host with the other host's certificate: both are credentials of P."""
    p = participant(context, name)
    a, b = p.agent(one), p.agent(two)
    a.cert_id, b.cert_id = b.cert_id, a.cert_id
    a.cred_alias, b.cred_alias = b.cred_alias, a.cred_alias
    p.apply()


@step(r"the calls go to the (?P<which>main|store-down) backend")
def which_backend(context, which):
    context.api_url = config.API_URL if which == "main" else config.STORE_DOWN_API_URL


use_step_matcher("parse")


use_step_matcher("re")


@given(r'the host of agent "(?P<alias>\w+)" of ' + P + r" is not used again in this run")
def burn(context, alias, name):
    from lib import world
    world.burn_host(participant(context, name).agent(alias).host)


use_step_matcher("parse")
