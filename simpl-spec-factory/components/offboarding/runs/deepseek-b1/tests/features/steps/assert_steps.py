"""Then steps: answers, states and the calls the service made (D103)."""
import json
import re
import time

from behave import step, then, use_step_matcher

from lib import config, helpers, tokens, world
from lib.helpers import (agent_calls, body, calls_to, catalogue_calls, participant, patches, status_puts,
                         stub_calls, user_calls, writes)

use_step_matcher("re")
P = r"(?P<name>[PQG])"


def names(text):
    return [t.strip() for t in text.split(",") if t.strip()]


def settle():
    """Calls made in parallel may reach the journal a moment after the answer."""
    time.sleep(2)


def eventually(check, seconds=2):
    end = time.time() + seconds
    while True:
        try:
            return check()
        except AssertionError:
            if time.time() > end:
                raise
            time.sleep(0.2)


# ---- answers ----------------------------------------------------------------
@then(r"the answer is (?P<code>\d{3})")
def answer(context, code):
    helpers.expect_status(context.resp, int(code))
    if code == "201" and context.resp.request.url.endswith(("/offboardings", "/confirmation")):
        helpers.expect_schema(body(context), "Offboarding")


@then(r'the answer is (?P<code>\d{3}) with problem type "(?P<kind>\w+)"')
def problem(context, code, kind):
    helpers.expect_problem_form(context.resp, int(code), kind)


@then(r"the answer is (?P<code>\d{3}) in the problem form")
def problem_form(context, code):
    helpers.expect_problem_form(context.resp, int(code))


@then(r'the answer is not refused with "(?P<kind>\w+)"')
def not_refused(context, kind):
    assert helpers.PROBLEM_PREFIX + kind not in context.resp.text, \
        f"refused with {kind}: {context.resp.status_code} {context.resp.text[:300]}"
    assert context.resp.status_code < 500, f"{context.resp.status_code} {context.resp.text[:300]}"


@then(r'the Allow header names "(?P<methods>[A-Z, ]+)"')
def allow(context, methods):
    allowed = {m.strip() for m in context.resp.headers.get("Allow", "").split(",")}
    for method in names(methods):
        assert method in allowed, f"Allow is {sorted(allowed)}"
    extra = allowed - set(names(methods)) - {"HEAD", "OPTIONS", ""}
    assert not extra, f"Allow lists undeclared methods {sorted(extra)}"


@then(r"the answer arrives within (?P<s>\d+) seconds")
def within(context, s):
    assert context.resp.elapsed_seconds <= float(s) + 1.5, f"took {context.resp.elapsed_seconds:.1f} s"


@then(r"the answer arrived after at least (?P<s>\d+) seconds")
def at_least(context, s):
    assert context.resp.elapsed_seconds >= float(s) - 0.5, f"took {context.resp.elapsed_seconds:.1f} s"


@then(r"one answer is 201 and the other is 409 with problem type \"resourceInUse\"")
def one_each(context):
    codes = sorted(r.status_code for r in context.parallel)
    assert codes == [201, 409], f"answers: {[(r.status_code, r.text[:200]) for r in context.parallel]}"
    refused = [r for r in context.parallel if r.status_code == 409][0]
    helpers.expect_problem_form(refused, 409, "resourceInUse")


@then(r"exactly one attempt record of " + P + r" is logged")
def one_record(context, name):
    settle()
    ids = {rec["id"] for rec, _, _ in helpers.attempt_log_records(context, name)}
    assert len(ids) == 1, f"attempt ids logged for {name}: {ids}"


# ---- the attempt ------------------------------------------------------------
@then(r'result is "(?P<result>[A-Z]+)"')
def result(context, result):
    assert body(context).get("result") == result, f"attempt: {context.resp.text[:800]}"


@then(r'participant\.status is "(?P<status>[A-Z]+)"')
def participant_status(context, status):
    assert body(context)["participant"]["status"] == status, f"attempt: {context.resp.text[:800]}"


@then(r"participant\.id is the id of " + P + r"")
def participant_id(context, name):
    assert body(context)["participant"]["id"] == participant(context, name).id


@then(r"(?P<field>revokedCredentials|failedRevocations|disabledAccounts|failedAccounts) is (?P<n>\d+)")
def number(context, field, n):
    assert body(context)[field] == int(n), f"{field} is {body(context)[field]}: {context.resp.text[:800]}"


@then(r"(?P<field>checks|disabledUserIds) is empty")
def empty(context, field):
    assert body(context)[field] == [], f"{field} is {body(context)[field]}"


@then(r'disabledUserIds is "(?P<users>[\w, ]+)" of ' + P + r"")
def disabled_ids(context, users, name):
    p = participant(context, name)
    expected = sorted(p.users[a].id for a in names(users))
    assert sorted(body(context)["disabledUserIds"]) == expected, f"disabledUserIds: {body(context)['disabledUserIds']}"


@then(r"the check (?P<check>ACTIVE_\w+) has outcome (?P<outcome>[A-Z_]+) with activeCount (?P<n>\d+)")
def outcome_count(context, check, outcome, n):
    entry = helpers.check_entry(body(context), check)
    assert entry.get("outcome") == outcome and entry.get("activeCount") == int(n), f"check: {entry}"


@then(r"the check (?P<check>ACTIVE_\w+) has outcome (?P<outcome>[A-Z_]+) and no activeCount")
def outcome_plain(context, check, outcome):
    entry = helpers.check_entry(body(context), check)
    assert entry.get("outcome") == outcome and "activeCount" not in entry, f"check: {entry}"


@then(r"activeCount is present exactly for the checks with outcome FAILED")
def count_rule(context):
    for entry in body(context)["checks"]:
        if entry["outcome"] == "FAILED":
            assert entry.get("activeCount", 0) >= 1, f"check: {entry}"
        else:
            assert "activeCount" not in entry, f"check: {entry}"


@then(r'reason is "(?P<reason>.*)"')
def reason_is(context, reason):
    assert body(context)["reason"] == helpers.resolve(context, reason)


@then(r"reason is the reason I sent")
def reason_sent(context):
    assert body(context)["reason"] == context.sent_reason


@then(r'requestedBy is the subject of "(?P<user>[\w-]+)"')
def requested_by(context, user):
    assert body(context)["requestedBy"] == tokens.subject(user), f"requestedBy {body(context)['requestedBy']}"


@then(r"notification is QUEUED or SENT")
def queued(context):
    assert body(context)["notification"] in ("QUEUED", "SENT"), body(context)["notification"]


@then(r'notification is "(?P<state>[A-Z_]+)"')
def notification(context, state):
    assert body(context)["notification"] == state, body(context)["notification"]


@then(r"the attempt has no (?P<member>forcedRequest|recovered|interruptionReason)")
def no_member(context, member):
    assert member not in body(context), f"attempt holds {member}: {body(context)[member]}"


@then(r"the attempt has exactly the members of a plain attempt")
def members(context):
    expected = {"id", "participant", "requestedBy", "requestedAt", "finishedAt", "reason", "result", "checks",
                "revokedCredentials", "failedRevocations", "disabledAccounts", "disabledUserIds",
                "failedAccounts", "notification"}
    assert set(body(context)) == expected, f"members: {sorted(body(context))}"
    helpers.expect_schema(body(context), "Offboarding")


@then(r"requestedAt is not later than finishedAt")
def times(context):
    b = body(context)
    assert helpers.parse_time(b["requestedAt"]) <= helpers.parse_time(b["finishedAt"]), b


@then(r"every timestamp of the answer has at most microsecond precision")
def micro(context):
    found = re.findall(r"\d{4}-\d\d-\d\dT\d\d:\d\d:\d\d\.(\d+)", context.resp.text)
    assert all(len(f) <= 6 for f in found), f"fractions: {found}"


@then(r'I note the answer as "(?P<note>\w+)"')
def note(context, note):
    context.noted[note] = body(context)


@then(r'the attempt has a new id other than "(?P<note>\w+)"')
def new_id(context, note):
    assert body(context)["id"] != context.noted[note]["id"]


@then(r'the attempt read equals "(?P<note>\w+)" in every member except notification')
def equals_noted(context, note):
    now, then_ = dict(body(context)), dict(context.noted[note])
    now.pop("notification", None)
    then_.pop("notification", None)
    assert now == then_, f"read: {json.dumps(now)}\nbefore: {json.dumps(then_)}"


@then(r"the Location header is the path of the attempt of " + P + r"")
def location(context, name):
    expected = f"/v1/participants/{participant(context, name).id}/offboardings/{body(context)['id']}"
    assert context.resp.headers.get("Location") == expected, f"Location: {context.resp.headers.get('Location')}"


@then(r"the attempt read holds the same id, participant, result, checks and revokedCredentials as \"(?P<note>\w+)\"")
def same_core(context, note):
    for key in ("id", "participant", "result", "checks", "revokedCredentials"):
        assert body(context)[key] == context.noted[note][key], f"{key} differs"


@then(r"the attempt of the background call is (?P<result>[A-Z]+)")
def background_result(context, result):
    r = context.background.result()
    helpers.expect_status(r, 201)
    assert r.json()["result"] == result, r.text[:600]
    helpers.sync(context)


@then(r"the Identity Provider shows " + P + r" with status (?P<status>[A-Z]+)")
def idp_status(context, name, status):
    import requests
    p = participant(context, name)
    r = requests.get(f"{config.STUBS_URL}{world.IDP}/participants/{p.id}", timeout=10)
    assert r.status_code == 200 and r.json()["status"] == status, f"stub answers {r.status_code} {r.text[:200]}"
    assert p.status == status, f"the calls of the service leave {name} at {p.status}"


@then(r'the credentials? "(?P<creds>[\w, ]+)" of ' + P + r" (?:is|are|stays?) (?P<status>VALID|SUSPENDED|REVOKED|EXPIRED)")
def cred_status(context, creds, name, status):
    p = participant(context, name)
    for alias in names(creds):
        assert p.cred(alias).status == status, f"credential {alias} is {p.cred(alias).status}"


# ---- calls to the Contract Manager and the Catalogue ------------------------
@then(r"no Contract Manager was called for " + P + r"")
def no_agent_call(context, name):
    settle()
    found = agent_calls(context, name)
    assert not found, f"calls to agents of {name}: {[e['headers'].get('host') for e in found]}"


@then(r'the Contract Manager of agent "(?P<alias>\w+)" of ' + P + r" was called")
def agent_called(context, alias, name):
    def check():
        assert agent_calls(context, name, alias), f"no call for host {participant(context, name).agent(alias).host}"
    eventually(check)


@then(r'the Contract Manager of agent "(?P<alias>\w+)" of ' + P + r" was not called")
def agent_not_called(context, alias, name):
    settle()
    assert not agent_calls(context, name, alias), f"agent {alias} was called"


@then(r'the Contract Manager of agent "(?P<alias>\w+)" of ' + P + r" was called (?P<n>\d+) times?")
def agent_called_n(context, alias, name, n):
    settle()
    found = agent_calls(context, name, alias)
    assert len(found) == int(n), f"agent {alias} was called {len(found)} times"


@then(r'the retries of agent "(?P<alias>\w+)" of ' + P + r" waited about 1 and 2 seconds")
def retry_gaps(context, alias, name):
    found = agent_calls(context, name, alias)
    assert len(found) == 3, f"{len(found)} calls"
    first, second = (found[1]["ts"] - found[0]["ts"]) / 1000, (found[2]["ts"] - found[1]["ts"]) / 1000
    assert 0.8 <= first <= 2.0 and 1.7 <= second <= 3.5, f"waits: {first:.2f} s and {second:.2f} s"


@then(r"the agents that were called are exactly the first (?P<n>\d+) of " + P + r"")
def first_agents(context, n, name):
    settle()
    p = participant(context, name)
    called = {e["headers"].get("host", "").split(":")[0] for e in agent_calls(context, name)}
    expected = {a.host for a in list(p.agents.values())[:int(n)]}
    assert called == expected, f"missing {expected - called}, extra {called - expected}"


@then(r"the call to the Contract Manager of " + P + r" carries no Authorization header and no participant id")
def agent_no_auth(context, name):
    found = eventually(lambda: _nonempty(agent_calls(context, name), "agent call"))
    for e in found:
        assert "authorization" not in e["headers"], "an Authorization header was sent to the agent"
        assert participant(context, name).id not in json.dumps(e["headers"]) + e["path"], "participant id sent (AD-18)"


def _nonempty(items, what):
    assert items, f"no {what} in the journal"
    return items


@then(r"the agents of " + P + r" and the Catalogue got their first call within 2 seconds of my request")
def parallel_calls(context, name):
    sent_ms = context.since[1]
    p = participant(context, name)
    firsts = {}
    for e in agent_calls(context, name):
        firsts.setdefault(e["headers"]["host"].split(":")[0], e["ts"])
    assert set(firsts) == {a.host for a in p.agents.values()}, f"agents called: {set(firsts)}"
    catalogue = catalogue_calls(context, name)
    assert catalogue, "the Catalogue was not called"
    every = list(firsts.values()) + [catalogue[0]["ts"]]
    # the marks were taken right before the request, from the stubs' own clock
    assert max(every) - sent_ms <= 3000, f"first calls {[(t - sent_ms) / 1000 for t in every]} s after the request"
    assert max(every) - min(every) <= 2000, "the first calls are more than 2 s apart: not in parallel"


@then(r"the Catalogue was called for " + P + r"")
def catalogue_called(context, name):
    def check():
        assert catalogue_calls(context, name), "no call to the Catalogue"
    eventually(check)


@then(r"the Catalogue was not called for " + P + r"")
def catalogue_not(context, name):
    settle()
    assert not catalogue_calls(context, name), "the Catalogue was called"


@then(r"the Catalogue call for " + P + r" carries a service token with scope \"(?P<scope>[\w:]+)\"")
def catalogue_token(context, name, scope):
    found = eventually(lambda: _nonempty(catalogue_calls(context, name), "Catalogue call"))
    for e in found:
        assert e["method"] == "GET" and participant(context, name).id in e["path"]
        claims = tokens.claims(helpers.bearer(e))
        assert scope in claims.get("scope", "").split(), f"scope: {claims.get('scope')}"
        assert claims.get("sub") != tokens.subject(context.user), "the operator's token was sent"


@then(r"the Catalogue was called (?P<n>\d+) times for " + P + r"")
def catalogue_n(context, n, name):
    settle()
    assert len(catalogue_calls(context, name)) == int(n), f"{len(catalogue_calls(context, name))} calls"


# ---- calls to the Identity Provider -----------------------------------------
@then(r"the Identity Provider was not called for " + P + r"")
def idp_not(context, name):
    settle()
    found = calls_to(context, name, "/idp/")
    assert not found, f"calls: {[(e['method'], e['path']) for e in found]}"


@then(r"no call that changes anything was sent for " + P + r"")
def no_writes(context, name):
    settle()
    found = writes(stub_calls(context, name)) + writes(agent_calls(context, name))
    assert not found, f"writes: {[(e['method'], e['path'], e['body'][:80]) for e in found]}"


@then(r"no neighbour was called for " + P + r"")
def nothing_called(context, name):
    settle()
    found = stub_calls(context, name) + agent_calls(context, name)
    assert not found, f"calls: {[(e['method'], e['path']) for e in found]}"


@then(r"no neighbour besides the participant read was called for " + P + r"")
def only_read(context, name):
    settle()
    p = participant(context, name)
    allowed = {f"{world.IDP}/participants/{p.id}", f"{world.IDP}/participants/{p.id}/status"}
    found = [e for e in stub_calls(context, name) if not (e["method"] == "GET" and e["path"] in allowed)]
    found += agent_calls(context, name)
    assert not found, f"calls: {[(e['method'], e['path']) for e in found]}"


@then(r"no status change was sent for " + P + r"")
def no_status(context, name):
    settle()
    assert not status_puts(context, name), "PUT status was sent"


@then(r"PUT status (?P<target>OFFBOARDING|OFFBOARDED) was (?P<neg>not )?sent for " + P + r"")
def status_sent(context, target, neg, name):
    if neg:
        settle()
        assert not status_puts(context, name, target), f"PUT {target} was sent"
    else:
        assert eventually(lambda: _nonempty(status_puts(context, name, target), f"PUT {target}"))


@then(r"no credential of " + P + r" was changed")
def no_patch(context, name):
    settle()
    found = patches(context, name)
    assert not found, f"PATCH calls: {[(a, e['json']) for a, e in found]}"


@then(r'PATCH "(?P<status>REVOKED|SUSPENDED)" was sent only for the credentials "(?P<creds>[\w, ]+)" of ' + P + r"")
def patched_only(context, status, creds, name):
    def check():
        sent = {alias for alias, _ in patches(context, name, status)}
        assert sent == set(names(creds)), f"PATCH {status} sent for {sorted(sent)}"
    eventually(check)
    settle()
    check()


@then(r'no PATCH "(?P<status>REVOKED|SUSPENDED)" was sent for " ?(?P<creds>[\w, ]+)" of ' + P + r"")
def not_patched(context, status, creds, name):
    settle()
    sent = {alias for alias, _ in patches(context, name, status)}
    assert not sent & set(names(creds)), f"PATCH {status} sent for {sorted(sent)}"


@then(r"the calls for " + P + r" came in the order mark, suspensions, revocations, accounts, offboarded")
def order(context, name):
    settle()
    p = participant(context, name)
    mark = status_puts(context, name, "OFFBOARDING")
    done = status_puts(context, name, "OFFBOARDED")
    assert mark and done, "both status changes must be sent"
    suspensions = [e for _, e in patches(context, name, "SUSPENDED")]
    revocations = [e for _, e in patches(context, name, "REVOKED")]
    assert revocations, "no revocation was sent"
    changes = suspensions + revocations
    assert mark[0]["ts"] <= min(e["ts"] for e in changes), "a credential changed before the Offboarding mark"
    if suspensions:
        assert max(e["ts"] for e in suspensions) <= min(e["ts"] for e in revocations), \
            "a revocation was sent before the last suspension (D130)"
    accounts = [e for u in p.users.values() for e in calls_to(context, name, f"/users/{u.id}", "PUT")]
    if accounts:
        assert max(e["ts"] for e in revocations) <= min(e["ts"] for e in accounts), "account disabled too early"
    last = max(e["ts"] for e in revocations + accounts)
    assert done[0]["ts"] >= last, "OFFBOARDED was set before the revocations and account step ended"


@then(r'every credential change of ' + P + r" carries the reason of the attempt")
def patch_reasons(context, name):
    attempt = body(context)["id"]
    found = patches(context, name)
    assert found, "no PATCH was sent"
    for alias, e in found:
        status = e["json"]["status"]
        expected = (f"Off-boarding attempt {attempt}: suspended after the Offboarding mark" if status == "SUSPENDED"
                    else f"Off-boarding attempt {attempt}: revoked")
        assert e["json"].get("reason") == expected, f"{alias}: reason {e['json'].get('reason')!r}"


@then(r"the credential lists of " + P + r" were read for VALID and SUSPENDED with pageSize 100 after the mark")
def list_reads(context, name):
    p = participant(context, name)
    mark = status_puts(context, name, "OFFBOARDING")[0]["ts"]
    reads = [e for e in stub_calls(context, name)
             if e["method"] == "GET" and e["path"].endswith(f"/participants/{p.id}/credentials") and e["ts"] >= mark]
    seen = [(e["query"].get("status", [""])[0], e["query"].get("pageSize", [""])[0]) for e in reads]
    assert ("VALID", "100") in seen and ("SUSPENDED", "100") in seen, f"list reads: {seen}"
    statuses = [s for s, _ in seen]
    assert statuses.index("VALID") < statuses.index("SUSPENDED"), f"order of list reads: {statuses}"


@then(r"after the mark the VALID list of " + P + r" was read (?P<v>\d+) times and the SUSPENDED list (?P<s>\d+) times")
def page_reads(context, name, v, s):
    settle()
    p = participant(context, name)
    mark = status_puts(context, name, "OFFBOARDING")[0]["ts"]
    reads = [e for e in stub_calls(context, name)
             if e["method"] == "GET" and e["path"].endswith(f"/participants/{p.id}/credentials") and e["ts"] >= mark]
    valid = [e for e in reads if e["query"].get("status") == ["VALID"]]
    suspended = [e for e in reads if e["query"].get("status") == ["SUSPENDED"]]
    assert (len(valid), len(suspended)) == (int(v), int(s)), f"VALID {len(valid)}, SUSPENDED {len(suspended)}"


@then(r"the credential list of " + P + r" was read for every status with one exchanged operator token")
def all_lists(context, name):
    settle()
    p = participant(context, name)
    reads = [e for e in stub_calls(context, name)
             if e["method"] == "GET" and e["path"].endswith(f"/participants/{p.id}/credentials")]
    # D150 fixes one token for the four reads of the checks (A40); they come before the mark.
    mark = [e for e in stub_calls(context, name) if e["method"] == "PUT"
            and e["path"].endswith(f"/participants/{p.id}/status") and (e["json"] or {}).get("status") == "OFFBOARDING"]
    checks = [e for e in reads if not mark or e["ts"] < mark[0]["ts"]]
    statuses = {e["query"].get("status", [""])[0] for e in checks}
    assert {"VALID", "SUSPENDED", "REVOKED", "EXPIRED"} <= statuses, f"statuses read before the mark: {statuses}"
    used = {helpers.bearer(e) for e in checks}
    assert len(used) == 1, f"{len(used)} different tokens were used for the reads of the checks (D150)"
    for e in reads:
        value = helpers.bearer(e)
        claims = tokens.claims(value)
        assert value != tokens.token(context.user), "the operator's own token was forwarded"
        assert claims["sub"] == tokens.subject(context.user), "the token's subject is not the operator"
        assert "identity-provider" in audience(claims), f"audience {audience(claims)}"


def audience(claims):
    aud = claims.get("aud", [])
    return [aud] if isinstance(aud, str) else aud


@then(r"the credential calls for " + P + r' carry a token exchanged from the one of "(?P<user>[\w-]+)"')
def exchanged(context, name, user):
    settle()
    p = participant(context, name)
    ids = {c.id for c in p.credentials.values()}
    found = [e for e in stub_calls(context, name)
             if e["path"].endswith("/credentials") or e["path"].rsplit("/", 1)[-1] in ids]
    assert found, "no credential call"
    for e in found:
        value = helpers.bearer(e)
        claims = tokens.claims(value)
        assert value != tokens.token(user), "the operator's own token was forwarded"
        assert claims["sub"] == tokens.subject(user), f"subject {claims['sub']}"
        assert "identity-provider" in audience(claims), f"audience {claims.get('aud')}"


def service_call(context, e, scope, user):
    value = helpers.bearer(e)
    claims = tokens.claims(value)
    assert scope in claims.get("scope", "").split(), f"{e['method']} {e['path']}: scope {claims.get('scope')}"
    assert claims.get("sub") != tokens.subject(user), f"{e['method']} {e['path']} carries the operator as subject"


@then(r'the status changes of ' + P + r' carry a service token with scope "(?P<scope>[\w:]+)", not the one of "(?P<user>[\w-]+)"')
def status_token(context, name, scope, user):
    found = status_puts(context, name)
    assert found, "no status change"
    for e in found:
        service_call(context, e, scope, user)


@then(r'the reads of participant ' + P + r' carry a service token with scope "(?P<scope>[\w:]+)"')
def read_token(context, name, scope):
    p = participant(context, name)
    found = [e for e in stub_calls(context, name)
             if e["method"] == "GET" and e["path"] in (f"{world.IDP}/participants/{p.id}",
                                                       f"{world.IDP}/participants/{p.id}/status")]
    assert found, "participant was not read"
    for e in found:
        service_call(context, e, scope, context.user)


@then(r'the read of the Tier 1 users of ' + P + r' carries a service token with scope "(?P<scope>[\w:]+)"')
def onboarding_token(context, name, scope):
    found = eventually(lambda: _nonempty(calls_to(context, name, "/tier1Users"), "read of the Tier 1 users"))
    for e in found:
        service_call(context, e, scope, context.user)


@then(r'the account calls of ' + P + r' carry a service token with scope "user:disable" and the operator id of "(?P<user>[\w-]+)"')
def account_token(context, name, user):
    p = participant(context, name)
    found = [e for u in p.users.values() for e in calls_to(context, name, f"/users/{u.id}")]
    assert found, "no call to Users and Roles"
    for e in found:
        service_call(context, e, "user:disable", user)
        assert e["headers"].get("x-simpl-operator-id") == tokens.subject(user), \
            f"X-Simpl-Operator-Id: {e['headers'].get('x-simpl-operator-id')}"


# ---- Tier 1 accounts --------------------------------------------------------
@then(r'the Tier 1 accounts? "(?P<users>[\w, ]+)" of ' + P + r" (?:was|were) read and written back with enabled false")
def written_back(context, users, name):
    p = participant(context, name)
    for alias in names(users):
        u = p.users[alias]
        gets = eventually(lambda: _nonempty(user_calls(context, name, alias, "GET"), f"GET of {alias}"))
        puts = eventually(lambda: _nonempty(user_calls(context, name, alias, "PUT"), f"PUT of {alias}"))
        assert gets[0]["ts"] <= puts[0]["ts"], "written before it was read"
        sent = puts[0]["json"]
        stored = world.stubdata.user(u.id, u.alias, True, u.roles)
        assert sent.get("enabled") is False, f"enabled is {sent.get('enabled')}"
        for key in ("username", "firstName", "lastName", "email"):
            assert sent.get(key) == stored[key], f"{key} changed: {sent.get(key)!r}"
        assert sorted(sent.get("roles", [])) == sorted(u.roles), f"roles changed: {sent.get('roles')}"


@then(r'no update was sent for the Tier 1 accounts? "(?P<users>[\w, ]+)" of ' + P + r"")
def not_written(context, users, name):
    settle()
    for alias in names(users):
        assert not user_calls(context, name, alias, "PUT"), f"{alias} was updated"


@then(r'an update was sent for the Tier 1 accounts? "(?P<users>[\w, ]+)" of ' + P + r"")
def was_written(context, users, name):
    for alias in names(users):
        eventually(lambda: _nonempty(user_calls(context, name, alias, "PUT"), f"PUT of {alias}"))


@then(r'the Tier 1 account "(?P<alias>\w+)" of ' + P + r" was read")
def was_read(context, alias, name):
    eventually(lambda: _nonempty(user_calls(context, name, alias, "GET"), f"GET of {alias}"))


@then(r"no user search and no delete was sent to Users and Roles")
def no_search(context):
    settle()
    found = [e for e in world.stubs.events(context.since[0]) if e["path"].startswith("/usersroles")
             and ("search" in e["path"] or e["path"].rstrip("/").endswith("/users") or e["method"] == "DELETE")]
    assert not found, f"calls: {[(e['method'], e['path']) for e in found]}"


@then(r"Users and Roles was not called for " + P + r"")
def no_users(context, name):
    settle()
    p = participant(context, name)
    found = [e for u in p.users.values() for e in calls_to(context, name, f"/users/{u.id}")]
    found += [e for e in world.stubs.events(context.since[0]) if e["path"].startswith("/usersroles")]
    assert not found, f"calls: {[(e['method'], e['path']) for e in found]}"


@then(r"Onboarding was not called for " + P + r"")
def no_onboarding(context, name):
    settle()
    assert not calls_to(context, name, "/tier1Users"), "Onboarding was called"


@then(r"no revocation was sent for " + P + r"")
def no_revocation(context, name):
    settle()
    assert not patches(context, name, "REVOKED"), "a revocation was sent"


@then(r'the Identity Provider got (?P<n>\d+) PATCH "(?P<status>REVOKED|SUSPENDED)" calls for different credentials of ' + P + r"")
def patch_count(context, n, status, name):
    settle()
    sent = {alias for alias, _ in patches(context, name, status)}
    assert len(sent) == int(n), f"{len(sent)} credentials"


@then(r"the Contract Manager of " + P + r" was called before the first suspension")
def check_before_suspend(context, name):
    settle()
    called = agent_calls(context, name)
    suspended = patches(context, name, "SUSPENDED")
    assert called and suspended, "both calls are needed"
    assert called[0]["ts"] <= suspended[0][1]["ts"], "suspended before the check"


# ---- records and logs -------------------------------------------------------
@then(r"no attempt record of " + P + r" is logged")
def no_record(context, name):
    time.sleep(3)
    found = helpers.attempt_log_records(context, name)
    assert not found, f"attempt records: {[r for r, _, _ in found]}"


@then(r"no attempt record of " + P + r" is logged besides the ones of the setup")
def no_new_record(context, name):
    time.sleep(3)
    known = {a["id"] for a in context.stopped_attempt.values()}
    found = [r for r, _, _ in helpers.attempt_log_records(context, name) if r.get("id") not in known]
    assert not found, f"attempt records: {found}"


@then(r'an attempt record of ' + P + r' with result "(?P<result>[A-Z]+)" and recovered true is logged')
def recovered_record(context, name, result):
    def check():
        found = [r for r, _, _ in helpers.attempt_log_records(context, name)]
        assert any(r.get("result") == result and r.get("recovered") is True for r in found), \
            f"attempt records logged for {name}: {found}"
    eventually(check, 20)


@then(r"the attempt of " + P + r" has an end entry within (?P<s>\d+) seconds")
def end_entry(context, name, s):
    helpers.wait_until(lambda: helpers.attempt_log_records(context, name), int(s),
                       f"an attempt record of {name} in the logs")


@then(r"the recovered attempt of " + P + r' reads back with result "(?P<result>[A-Z]+)", recovered true and counts 0')
def read_recovered(context, name, result):
    records = helpers.wait_until(
        lambda: [r for r, _, _ in helpers.attempt_log_records(context, name) if r.get("recovered") is True], 60,
        f"a recovered attempt record of {name}")
    p = participant(context, name)
    r = helpers.call(context, "GET", f"/participants/{p.id}/offboardings/{records[0]['id']}")
    helpers.expect_status(r, 200)
    b = r.json()
    assert b["result"] == result and b.get("recovered") is True, b
    assert (b["revokedCredentials"], b["failedRevocations"], b["disabledAccounts"], b["failedAccounts"]) == (0, 0, 0, 0), b


@then(r"the log holds the attempt of the answer as a nested object with every member")
def nested_record(context):
    attempt = body(context)
    name = context.subject_of_resp

    def check():
        found = [(r, v) for r, v, _ in helpers.attempt_log_records(context, name) if r.get("id") == attempt["id"]]
        assert found, "no log line with the member offboarding for this attempt"
        record = found[-1][0]
        digits = re.findall(r"\d{4}-\d\d-\d\dT\d\d:\d\d:\d\d\.(\d+)", json.dumps(record))
        assert all(len(d) <= 6 for d in digits), f"the logged record has finer than microsecond times: {digits} (D159)"
        for key, value in attempt.items():
            if key == "notification":
                continue
            assert key in record, f"the logged record lacks {key}"
            if key in ("requestedAt", "finishedAt"):
                assert helpers.parse_time(record[key]) == helpers.parse_time(value), f"{key}: {record[key]} {value}"
            else:
                assert record[key] == value, f"{key} logged as {record[key]!r}, answered {value!r}"
    eventually(check, 10)


@then(r"one log line holds the correlation id, the participant id of " + P + r", the status (?P<code>\d{3}) "
      r"and (?P<who>the caller's user id|no caller user id)")
def refusal_line(context, name, code, who):
    pid = participant(context, name).id
    corr = context.resp.correlation_id

    def check():
        lines = [(v, l) for v, l in helpers.log_lines_with(context, corr) if pid in l]
        assert lines, f"no JSON log line with correlation id {corr} and participant {pid}"
        good = [(v, l) for v, l in lines if re.search(r'[:" ]' + code + r'\b', l)]
        assert good, f"no such line names the status {code}: {lines[0][1][:400]}"
        if who == "the caller's user id":
            # the caller is whoever's token was sent: a call made with an explicit token ("the token of notary1")
            # leaves user_of_resp on the scenario's user (run 7: OFFB-11/AC4 wrong role)
            auth = context.resp.request.headers.get("Authorization", "")
            sub = (tokens.claims(auth.split(" ", 1)[1])["sub"] if auth.startswith("Bearer ")
                   else tokens.subject(context.user_of_resp))
            assert any(sub in l for _, l in good), f"the caller's id is not logged: {good[0][1][:400]}"
    eventually(check, 8)


@then(r"neither the log lines nor the answer hold the e-mail address of " + P + r" or a bearer token")
def no_pii(context, name):
    settle()
    p = participant(context, name)
    from lib import docker_ctl
    lines = [l for _, l in docker_ctl.log_records(context.started)]
    token = tokens.token("operator1")
    assert not any(p.email in l for l in lines), "the e-mail address is logged"
    assert not any(token in l or token.split(".")[2] in l for l in lines), "a bearer token is logged"
    assert p.email not in context.resp.text


# ---- forced requests --------------------------------------------------------
@then(r"the answer is a pending request of " + P + r' by "(?P<user>[\w-]+)" with a Location path')
def pending_request(context, name, user):
    helpers.expect_status(context.resp, 201)
    b = body(context)
    helpers.expect_schema(b, "ForcedOffboardingRequest")
    p = participant(context, name)
    assert b["state"] == "PENDING" and b["participantId"] == p.id, b
    assert b["requestedBy"] == tokens.subject(user) and b["reason"] == helpers.FORCE_REASON, b
    assert b["basedOnOffboardingId"] == context.stopped_attempt[name]["id"], b
    for member in ("confirmedBy", "cancelledBy", "offboardingId"):
        assert member not in b, f"a pending request holds {member}"
    expected = f"/v1/participants/{p.id}/forcedOffboardingRequests/{b['id']}"
    assert context.resp.headers.get("Location") == expected, f"Location: {context.resp.headers.get('Location')}"


def working_days_after(start):
    import datetime
    from zoneinfo import ZoneInfo
    zone = ZoneInfo(config.TIME_ZONE)
    local = start.astimezone(zone)
    day, clock = local.date(), local.timetz().replace(tzinfo=None)
    if day.weekday() >= 5:
        day += datetime.timedelta(days=7 - day.weekday())
        clock = datetime.time(0, 0)
        added = 0
    else:
        added = 0
    while added < 3:
        day += datetime.timedelta(days=1)
        if day.weekday() < 5:
            added += 1
    return datetime.datetime.combine(day, clock, tzinfo=zone)


@then(r"expiresAt is 3 working days after requestedAt")
def expiry_rule(context):
    b = body(context)
    expected = working_days_after(helpers.parse_time(b["requestedAt"]))
    actual = helpers.parse_time(b["expiresAt"])
    assert abs((actual - expected).total_seconds()) < 1, f"expiresAt {b['expiresAt']}, expected {expected.isoformat()}"


@then(r'expiresAt is the instant "(?P<instant>[^"]+)"')
def expiry_instant(context, instant):
    b = body(context)
    actual = helpers.parse_time(b["expiresAt"])
    expected = helpers.parse_time(instant)
    assert abs((actual - expected).total_seconds()) <= 5, f"expiresAt {b['expiresAt']}, expected {instant}"


@then(r"expiresAt is 20 seconds after requestedAt")
def short(context):
    b = body(context)
    delta = (helpers.parse_time(b["expiresAt"]) - helpers.parse_time(b["requestedAt"])).total_seconds()
    assert abs(delta - 20) < 1, f"{delta} s"


@then(r"the forced requests of " + P + r" are empty")
def no_requests(context, name):
    items = helpers.request_items(context, name)
    assert items == [], f"requests: {items}"


@then(r"the forced requests of " + P + r" hold (?P<n>\d+) requests?")
def n_requests(context, name, n):
    items = helpers.request_items(context, name)
    assert len(items) == int(n), f"requests: {items}"


@then(r"the forced request of " + P + r" is listed as (?P<state>PENDING|CONFIRMED|CANCELLED|EXPIRED)")
def listed_as(context, name, state):
    rid = context.requests_of[name]["id"]
    found = [i for i in helpers.request_items(context, name) if i["id"] == rid]
    assert found and found[0]["state"] == state, f"request: {found}"


@then(r"the list holds the request of " + P + r" with state (?P<state>[A-Z]+)")
def list_holds(context, name, state):
    helpers.expect_status(context.resp, 200)
    rid = context.requests_of[name]["id"]
    found = [i for i in body(context)["items"] if i["id"] == rid]
    assert found and found[0]["state"] == state, f"items: {body(context)['items']}"


@then(r"the list is empty")
def list_empty(context):
    helpers.expect_status(context.resp, 200)
    assert body(context)["items"] == [], body(context)


@then(r"the list holds the (?P<n>\d+) requests newest first")
def newest_first(context, n):
    helpers.expect_status(context.resp, 200)
    items = body(context)["items"]
    assert len(items) == int(n), items
    stamps = [helpers.parse_time(i["requestedAt"]) for i in items]
    assert stamps == sorted(stamps, reverse=True), [i["requestedAt"] for i in items]


@then(r'the answer is the request with state CANCELLED, cancelled by "(?P<user>[\w-]+)"')
def cancelled(context, user):
    helpers.expect_status(context.resp, 200)
    b = body(context)
    helpers.expect_schema(b, "ForcedOffboardingRequest")
    assert b["state"] == "CANCELLED" and b["cancelledBy"] == tokens.subject(user), b
    assert "confirmedBy" not in b and "offboardingId" not in b, b


@then(r'the forced request of ' + P + r' is CONFIRMED by "(?P<user>[\w-]+)" with the id of the attempt')
def confirmed(context, name, user):
    attempt = context.attempt
    rid = context.requests_of[name]["id"]
    found = [i for i in helpers.request_items(context, name) if i["id"] == rid]
    assert found, "request not listed"
    assert found[0]["state"] == "CONFIRMED" and found[0].get("confirmedBy") == tokens.subject(user), found[0]
    assert found[0].get("offboardingId") == attempt["id"], found[0]


@then(r'the attempt names the forced request of ' + P + r', requested by "(?P<a>[\w-]+)" and confirmed by "(?P<b>[\w-]+)"')
def forced_summary(context, name, a, b):
    summary = body(context).get("forcedRequest")
    assert summary, f"no forcedRequest: {context.resp.text[:600]}"
    assert summary == {"id": context.requests_of[name]["id"], "requestedBy": tokens.subject(a),
                       "confirmedBy": tokens.subject(b), "reason": helpers.FORCE_REASON}, summary
    assert body(context)["reason"] == helpers.FORCE_REASON


use_step_matcher("parse")

use_step_matcher("re")


@then(r'the revocation of credential "(?P<alias>\w+)" of ' + P + r" was sent (?P<n>\d+) times?")
def revocation_tries(context, alias, name, n):
    settle()
    sent = [a for a, _ in patches(context, name, "REVOKED") if a == alias]
    assert len(sent) == int(n), f"sent {len(sent)} times"


@then(r'credential "(?P<alias>\w+)" of ' + P + r" was suspended before it was revoked")
def suspended_first(context, alias, name):
    settle()
    suspensions = [e for a, e in patches(context, name, "SUSPENDED") if a == alias]
    revocations = [e for a, e in patches(context, name, "REVOKED") if a == alias]
    assert suspensions and revocations, "both calls are needed"
    assert suspensions[0]["ts"] <= revocations[0]["ts"], "revoked before it was suspended"


use_step_matcher("parse")

use_step_matcher("re")


@then(r'an attempt record of ' + P + r' with result "(?P<result>[A-Z]+)" and recovered true is logged within (?P<s>\d+) seconds')
def recovered_within(context, name, result, s):
    helpers.wait_until(
        lambda: [r for r, _, _ in helpers.attempt_log_records(context, name)
                 if r.get("result") == result and r.get("recovered") is True],
        int(s), f"a recovered attempt record of {name} with result {result}")


use_step_matcher("parse")


use_step_matcher("re")


def tried(found, n, what):
    assert len(found) == int(n), f"{what}: {len(found)} calls, expected {n} (D133)"


@then(r"the Identity Provider read of " + P + r" was tried (?P<n>\d+) times")
def read_tries(context, name, n):
    settle()
    base = f"/participants/{participant(context, name).id}"
    reads = [e["path"] for e in stub_calls(context, name)
             if e["method"] == "GET" and (e["path"].endswith(base) or e["path"].endswith(base + "/status"))]
    # the service may read the participant or only its status; the one it reads is tried n times
    most = max((reads.count(path) for path in set(reads)), default=0)
    assert most == int(n), f"reads: {reads}, expected {n} tries (D133)"


@then(r"PUT status (?P<target>OFFBOARDING|OFFBOARDED) was tried (?P<n>\d+) times for " + P)
def put_tries(context, target, n, name):
    settle()
    tried(helpers.status_puts(context, name, target), n, f"PUT status {target}")


@then(r'the update of the Tier 1 account "(?P<alias>\w+)" of ' + P + r" was tried (?P<n>\d+) times")
def update_tries(context, alias, name, n):
    settle()
    tried(helpers.user_calls(context, name, alias, "PUT"), n, f"update of {alias}")


@then(r"the Onboarding read of the Tier 1 users of " + P + r" was tried (?P<n>\d+) times")
def onboarding_tries(context, name, n):
    settle()
    tried(helpers.calls_to(context, name, "/tier1Users", "GET"), n, "read of tier1Users")


@then(r'the Identity Provider was not called with the participant id "(?P<pid>[^"]+)"')
def not_called_with(context, pid):
    settle()
    from lib import world
    found = [f"{e['method']} {e['path']}" for e in world.stubs.events(context.since[0]) if pid in e["path"]]
    assert not found, f"the stubs got: {found}"


@then(r"the refusal is logged with the correlation id, the participant id of " + P + r" and the status (?P<code>\d{3})")
def refusal_logged(context, name, code):
    pid = participant(context, name).id
    corr = context.resp.correlation_id

    def check():
        lines = [l for _, l in helpers.log_lines_with(context, corr) if pid in l]
        assert lines, f"no JSON log line with correlation id {corr} and participant {pid}"
        assert any(re.search(r'[:" ]' + code + r'\b', l) for l in lines), \
            f"no such line names the status {code}: {lines[0][:400]}"
    eventually(check, 8)


@then(r"the answer is an Offboarding of the decided schema, the same body getOffboarding returns for it")
def confirmation_body(context):
    answered = dict(body(context))
    helpers.expect_schema(answered, "Offboarding")
    p = participant(context, context.subject_of_resp)
    r = helpers.call(context, "GET", f"/participants/{p.id}/offboardings/{answered['id']}", user="operator1",
                     keep=False)
    helpers.expect_status(r, 200)
    read = r.json()
    answered.pop("notification", None)
    read.pop("notification", None)
    assert read == answered, f"confirmation answered {answered}, getOffboarding returns {read}"


@then(r"a dump of the database does not hold the e-mail address of " + P)
def dump_without_address(context, name):
    from lib import config, docker_ctl
    p = participant(context, name)
    dump = docker_ctl.run("exec", docker_ctl.name("postgres"), "pg_dump", "--data-only", "-U",
                          config.POSTGRES_OWNER_USER, "-d", config.POSTGRES_DB, timeout=180).stdout
    assert p.id in dump, "the dump does not hold the attempt of P, so it proves nothing"
    assert p.email not in dump, "the database still holds the e-mail address after SENT"


use_step_matcher("parse")
