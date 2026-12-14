"""What the specs and decisions fix about answers, neighbour calls, logs, messages and metrics."""
import datetime
import json
import re
import time
from zoneinfo import ZoneInfo

import requests
from behave import then, step, use_step_matcher

from lib import api, config, contracts, infra, world
from support import (UUID_RE, keyed, log_lines_with, neighbour_call, agent_calls, answer, bearer, body_of, call, calls_of, check_problem,
                     credential_names, forced_path, log_line_with, messages, names, off_path, part, patches,
                     path_of, poll, record_ids, records, status_puts, token_claims, user_calls, writes)

use_step_matcher("re")

P = r"(?P<p>[PQ])"
TZ = ZoneInfo(config.TIME_ZONE)


def instant(text):
    text = re.sub(r"(\.\d{6})\d+", r"\1", text).replace("Z", "+00:00")
    return datetime.datetime.fromisoformat(text)


# ---- status and problem ----

@then(r"the answer is (?P<status>\d{3})")
def status_is(context, status):
    assert context.resp.status_code == int(status), "expected %s, got %s: %s" % (
        status, context.resp.status_code, context.resp.text[:600])


@then(r'the answer is (?P<status>\d{3}) with problem type "(?P<kind>\w+)"')
def problem_is(context, status, kind):
    check_problem(context, context.resp, int(status), kind)


@then(r"the answer is (?P<status>\d{3}) in the problem form")
def problem_form(context, status):
    check_problem(context, context.resp, int(status))


@then(r'the answer is not refused with "resourceInUse"')
def not_in_use(context):
    r = context.resp
    assert not (r.status_code == 409 and "resourceInUse" in r.text), r.text
    assert r.status_code < 500, "%s %s" % (r.status_code, r.text[:400])


@then(r'one answer is 201 and the other is 409 with problem type "resourceInUse"')
def one_of_two(context):
    codes = sorted(r.status_code for r in context.both)
    assert codes == [201, 409], "answers were %s: %s" % (codes, [r.text[:200] for r in context.both])
    check_problem(context, next(r for r in context.both if r.status_code == 409), 409, "resourceInUse")


@then(r'the Allow header lists "(?P<methods>[^"]+)"')
def allow(context, methods):
    got = {m.strip().upper() for m in context.resp.headers.get("Allow", "").split(",") if m.strip()}
    want = set(names(methods))
    assert want <= got and not (got - want - {"HEAD", "OPTIONS"}), "Allow is %s, expected %s" % (got, want)


@then(r"the answer came (?:within (?P<most>\d+)|between (?P<low>\d+) and (?P<high>\d+)) seconds")
def timing(context, most, low, high):
    took = context.resp.seconds
    if most:
        assert took <= float(most), "took %.1f s" % took
    else:
        assert float(low) <= took <= float(high), "took %.1f s" % took


# ---- attempt members ----

@then(r'result is "(?P<value>\w+)"')
def result(context, value):
    body = answer(context)
    assert body.get("result") == value, "result %s: %s" % (body.get("result"), json.dumps(body)[:600])


@then(r'participant\.status is "(?P<value>\w+)"')
def participant_status(context, value):
    assert answer(context)["participant"]["status"] == value, answer(context)["participant"]


@then(r"participant\.id is the id of " + P)
def participant_id(context, p):
    assert answer(context)["participant"]["id"] == part(context, p).id


@then(r'check "(?P<check>\w+)" is "(?P<outcome>\w+)" (?:without activeCount|with activeCount (?P<count>\d+))')
def check_outcome(context, check, outcome, count):
    checks = [c for c in answer(context).get("checks", []) if c["check"] == check]
    assert len(checks) == 1, "checks: %s" % answer(context).get("checks")
    assert checks[0]["outcome"] == outcome, checks[0]
    if count is None:
        assert checks[0].get("activeCount") is None, checks[0]
    else:
        assert checks[0].get("activeCount") == int(count), checks[0]


@then(r'the checks are exactly "(?P<wanted>[^"]+)"')
def checks_exactly(context, wanted):
    assert sorted(c["check"] for c in answer(context)["checks"]) == sorted(names(wanted)), answer(context)["checks"]


@then(r"the checks hold only the members check, outcome and activeCount")
def check_members(context):
    for c in answer(context)["checks"]:
        assert set(c) <= {"check", "outcome", "activeCount"}, c


@then(r"checks is empty")
def checks_empty(context):
    assert not answer(context).get("checks"), answer(context).get("checks")


@then(r"(?P<member>revokedCredentials|failedRevocations|disabledAccounts|failedAccounts) is (?P<n>\d+)")
def count(context, member, n):
    assert answer(context).get(member) == int(n), "%s is %s" % (member, answer(context).get(member))


@then(r"disabledUserIds is empty")
def no_users(context):
    assert not answer(context).get("disabledUserIds"), answer(context).get("disabledUserIds")


@then(r'disabledUserIds is the users "(?P<users>[^"]+)" of ' + P)
def disabled_users(context, users, p):
    x = part(context, p)
    want = sorted(x.users[u].id for u in names(users))
    assert sorted(answer(context).get("disabledUserIds", [])) == want, answer(context).get("disabledUserIds")


@then(r"notification is QUEUED or SENT")
def queued_or_sent(context):
    assert answer(context).get("notification") in ("QUEUED", "SENT"), answer(context).get("notification")


@then(r'notification is "(?P<value>\w+)"')
def notification(context, value):
    assert answer(context).get("notification") == value, answer(context).get("notification")


@then(r'the reason is "(?P<reason>[^"]+)"')
def reason(context, reason):
    assert answer(context).get("reason") == reason, answer(context).get("reason")


@then(r'requestedBy is the subject of "(?P<user>[\w-]+)"')
def requested_by(context, user):
    assert answer(context)["requestedBy"] == api.subject(user), answer(context)["requestedBy"]


@then(r"requestedAt is not after finishedAt")
def ordered(context):
    body = answer(context)
    assert instant(body["requestedAt"]) <= instant(body["finishedAt"]), body


@then(r"the timestamps have at most microsecond precision")
def precision(context):
    for key in ("requestedAt", "finishedAt"):
        assert not re.search(r"\.\d{7}", answer(context)[key]), answer(context)[key]


@then(r"the body holds every member of a completed attempt and no forcedRequest or recovered")
def members(context):
    body = answer(context)
    wanted = {"id", "participant", "requestedBy", "requestedAt", "finishedAt", "reason", "result", "checks",
              "revokedCredentials", "failedRevocations", "disabledAccounts", "disabledUserIds",
              "failedAccounts", "notification"}
    assert wanted <= set(body), "missing %s" % (wanted - set(body))
    assert not body.get("forcedRequest") and not body.get("recovered"), body


@then(r"the attempt has a new id other than \"(?P<name>\w+)\"")
def new_id(context, name):
    assert answer(context)["id"] != context.notes[name][1]["id"]


@then(r'the attempt read equals "(?P<name>\w+)" in every member except notification')
def equals(context, name):
    strip = lambda b: {k: v for k, v in b.items() if k != "notification" and v not in (None, [])}
    got, want = strip(answer(context)), strip(context.notes[name][1])
    assert got == want, "differs: %s" % {k: (got.get(k), want.get(k))
                                         for k in set(got) | set(want) if got.get(k) != want.get(k)}


@then(r"forcedRequest holds the request of " + P
      + r' asked by "(?P<asked>[\w-]+)" and confirmed by "(?P<confirmed>[\w-]+)"')
def forced_member(context, p, asked, confirmed):
    f = answer(context).get("forcedRequest") or {}
    assert f.get("id") == context.forced[p], f
    assert f.get("requestedBy") == api.subject(asked) and f.get("confirmedBy") == api.subject(confirmed), f
    sent = context.forced_reason[p]
    assert f.get("reason") == sent, f
    assert answer(context).get("reason") == sent, "reason of the attempt: %s" % answer(context).get("reason")


@then(r"the Location header is the path of the attempt of " + P)
def location(context, p):
    want = "/v1/participants/%s/offboardings/%s" % (part(context, p).id, answer(context)["id"])
    assert context.resp.headers.get("Location") == want, context.resp.headers.get("Location")


@then(r"a GET on the Location answers 200 with the same id, participant, result, checks and revokedCredentials")
def get_location(context):
    created = answer(context)
    path = context.resp.headers["Location"]
    assert path.startswith("/v1/"), path
    r = call(context, "GET", path[3:])
    assert r.status_code == 200, r.text
    body = contracts.check_attempt(r.json())
    for key in ("id", "participant", "result", "checks", "revokedCredentials"):
        assert body.get(key) == created.get(key), "%s: %s != %s" % (key, body.get(key), created.get(key))


# ---- neighbour calls ----

@then(r"no call at all was made for " + P)
def no_call(context, p):
    time.sleep(1)
    x = part(context, p)
    got = calls_of(context, x) + agent_calls(context, x)
    assert not got, "calls: %s" % [(e["method"], e["url"]) for e in got]


@then(r"no write call was made for " + P)
def no_write(context, p):
    time.sleep(0.5)
    got = writes(context, part(context, p))
    assert not got, "writes: %s" % [(e["method"], e["url"]) for e in got]


@then(r'the Identity Provider was not called for (?P<p>[PQ]|"[^"]+")')
def idp_not_called(context, p):
    from lib import wire
    time.sleep(0.5)
    key = p.strip('"') if p.startswith('"') else part(context, p).id
    got = [e for e in wire.stubs.events(context.mark_stubs) if e["url"].startswith(world.IDP) and key in e["url"]]
    assert not got, [(e["method"], e["url"]) for e in got]


@then(r"no PATCH was sent for " + P)
def no_patch(context, p):
    assert not patches(context, part(context, p))


@then(r'PATCH "(?P<status>\w+)" was sent only for the credentials "(?P<creds>[^"]+)" of ' + P)
def patched(context, status, creds, p):
    x = part(context, p)
    want = sorted(names(creds))
    got = poll(lambda: credential_names(x, patches(context, x, status)) == want)
    assert got, "PATCH %s went to %s" % (status, credential_names(x, patches(context, x, status)))


@then(r"the status of " + P + r" was never set to \"(?P<target>\w+)\"")
def never_set(context, p, target):
    assert not status_puts(context, part(context, p), target)


@then(r"the status of " + P + r" is set OFFBOARDING before any credential change, every suspension before the "
      r"first revocation, and OFFBOARDED after every revocation and account update")
def call_order(context, p):
    events = calls_of(context, part(context, p))
    at = lambda test: [i for i, e in enumerate(events) if test(e)]
    put = lambda s: at(lambda e: e["method"] == "PUT" and path_of(e).endswith("/status")
                       and body_of(e).get("status") == s)
    patch = lambda s: at(lambda e: e["method"] == "PATCH" and body_of(e).get("status") == s)
    updates = at(lambda e: e["method"] == "PUT" and path_of(e).startswith("/usersroles/"))
    first, last, suspended, revoked = put("OFFBOARDING"), put("OFFBOARDED"), patch("SUSPENDED"), patch("REVOKED")
    log = [(e["method"], e["url"], body_of(e).get("status")) for e in events]
    assert first and last and revoked, log
    assert max(first[:1]) < min(suspended + revoked), log
    assert not suspended or max(suspended) < min(revoked), log
    assert min(last) > max(revoked + updates), log


@then(r"the credential lists of " + P + r" with status VALID and then SUSPENDED were read with pageSize 100")
def lists_read(context, p):
    x = part(context, p)
    lists = [e for e in calls_of(context, x)
             if e["method"] == "GET" and path_of(e).endswith("/participants/%s/credentials" % x.id)]
    seen = lambda s: [e for e in lists if "status=%s" % s in e["url"]]
    assert seen("VALID") and seen("SUSPENDED"), [e["url"] for e in lists]
    assert seen("VALID")[0]["time"] <= seen("SUSPENDED")[-1]["time"]
    for e in seen("VALID") + seen("SUSPENDED"):
        assert "pageSize=100" in e["url"], e["url"]


@then(r"every PATCH for " + P + r" carries the reason of the attempt for its status")
def patch_reasons(context, p):
    attempt = answer(context)["id"]
    text = {"SUSPENDED": "Off-boarding attempt %s: suspended after the Offboarding mark" % attempt,
            "REVOKED": "Off-boarding attempt %s: revoked" % attempt}
    found = patches(context, part(context, p))
    assert found, "no PATCH seen"
    for e in found:
        body = body_of(e)
        assert body.get("reason") == text.get(body.get("status")), body


@then(r'every PATCH "SUSPENDED" for ' + P + r' came before every PATCH "REVOKED"')
def suspended_first(context, p):
    x = part(context, p)
    s, r = patches(context, x, "SUSPENDED"), patches(context, x, "REVOKED")
    assert s and r and max(e["time"] for e in s) <= min(e["time"] for e in r)


@then(r"(?P<n>\d+) credentials of " + P + r' got PATCH "SUSPENDED" and PATCH "REVOKED"')
def many_patched(context, n, p):
    x = part(context, p)
    for status in ("SUSPENDED", "REVOKED"):
        got = {path_of(e) for e in patches(context, x, status)}
        assert len(got) == int(n), "%s: %d" % (status, len(got))


@then(r"the VALID and the SUSPENDED list of " + P + r" were each read in 2 pages of 100")
def two_pages(context, p):
    x = part(context, p)
    urls = [e["url"] for e in calls_of(context, x)
            if path_of(e).endswith("/participants/%s/credentials" % x.id)]
    for status in ("VALID", "SUSPENDED"):
        mine = [u for u in urls if "status=%s" % status in u]
        assert any(re.search(r"[?&]page=1\b", u) for u in mine), "%s: %s" % (status, mine)
        assert len(mine) == 2 and all("pageSize=100" in u for u in mine), mine


@then(r'the credential lists of ' + P + r' were read for "(?P<statuses>[^"]+)" with the same exchanged token')
def all_statuses(context, p, statuses):
    x = part(context, p)
    lists = [e for e in calls_of(context, x) if path_of(e).endswith("/participants/%s/credentials" % x.id)]
    for status in names(statuses):
        assert any("status=%s" % status in e["url"] for e in lists), "no list for %s" % status
    assert len({bearer(e) for e in lists}) == 1, "more than one token was used"


@then(r"the credential calls for " + P + r" carry an exchanged token with my subject and the Identity Provider "
      r"as audience, never my own token")
def exchanged(context, p):
    x = part(context, p)
    mine = context.calls[0].sent["Authorization"][7:]
    found = [e for e in calls_of(context, x) if "/credentials" in path_of(e)]
    assert found, "no credential call seen"
    for e in found:
        c = token_claims(e)
        aud = c.get("aud") if isinstance(c.get("aud"), list) else [c.get("aud")]
        assert bearer(e) != mine, "the operator token was passed on"
        assert c.get("sub") == api.claims(mine)["sub"], c.get("sub")
        assert "identity-provider" in aud, aud


@then(r"the calls to the agents of " + P + r" carry no Authorization header")
def agents_no_token(context, p):
    found = agent_calls(context, part(context, p))
    assert found, "no agent call seen"
    assert not [e for e in found if "authorization" in e["headers"]]


def scoped(events, scope):
    assert events, "no such call seen"
    for e in events:
        c = token_claims(e)
        assert scope in (c.get("scope") or "").split(), "%s %s has scope %r" % (e["method"], e["url"], c.get("scope"))


@then(r'the account updates of ' + P + r' carry a service token with scope "(?P<scope>[\w:]+)" and my id in '
      r"X-Simpl-Operator-Id")
def account_token(context, p, scope):
    found = user_calls(context, part(context, p))
    scoped(found, scope)
    mine = api.claims(context.calls[0].sent["Authorization"][7:])["sub"]
    for e in found:
        assert e["headers"].get("x-simpl-operator-id") == mine, e["headers"].get("x-simpl-operator-id")


@then(r'the read of the recorded users of ' + P + r' carries a service token with scope "(?P<scope>[\w:]+)"')
def onboarding_token(context, p, scope):
    scoped([e for e in calls_of(context, part(context, p)) if path_of(e).startswith("/onboarding/")], scope)


@then(r'the status changes of ' + P + r' carry a service token with scope "(?P<scope>[\w:]+)"')
def status_token(context, p, scope):
    scoped(status_puts(context, part(context, p)), scope)


@then(r'the Catalogue call for ' + P + r' carries a service token with scope "(?P<scope>[\w:]+)"')
def catalogue_token(context, p, scope):
    scoped([e for e in calls_of(context, part(context, p)) if path_of(e).startswith("/catalogue/")], scope)


@then(r'the participant reads of ' + P + r' carry a service token with scope "(?P<scope>[\w:]+)"')
def read_token(context, p, scope):
    x = part(context, p)
    url = "%s/participants/%s" % (world.IDP, x.id)
    scoped([e for e in calls_of(context, x) if e["method"] == "GET" and path_of(e) in (url, url + "/status")], scope)


def catalogue_calls(context, p):
    return [e for e in calls_of(context, part(context, p)) if path_of(e).startswith("/catalogue/")]


@then(r"the Catalogue was asked for " + P + r" by its participant id")
def catalogue_asked(context, p):
    x = part(context, p)
    assert poll(lambda: [e for e in catalogue_calls(context, p)
                         if path_of(e) == "/catalogue/v1/participants/%s/activeResourceDescriptionSummary" % x.id])


@then(r"the Catalogue was not called for " + P)
def catalogue_not(context, p):
    time.sleep(0.5)
    assert not catalogue_calls(context, p)


@then(r"the Catalogue was called (?P<n>\d+) times for " + P)
def catalogue_times(context, n, p):
    assert poll(lambda: len(catalogue_calls(context, p)) == int(n)), len(catalogue_calls(context, p))


@then(r'the Contract Manager of agent "(?P<a>\w+)" of ' + P + r" was called (?P<n>\d+) times")
def agent_times(context, a, p, n):
    x = part(context, p)
    assert poll(lambda: len(agent_calls(context, x, a)) == int(n)), "%d calls" % len(agent_calls(context, x, a))


@then(r'the Contract Manager of agent "(?P<a>\w+)" of ' + P + r" was not called")
def agent_not(context, a, p):
    time.sleep(0.5)
    assert not agent_calls(context, part(context, p), a)


@then(r"no Contract Manager was called for " + P)
def agents_not(context, p):
    time.sleep(0.5)
    assert not agent_calls(context, part(context, p))


@then(r"every agent call for " + P + r" came before the first PATCH for " + P.replace("<p>", "<q>"))
def agents_first(context, p, q):
    x = part(context, p)
    a, b = agent_calls(context, x), patches(context, x)
    assert a and b and max(e["time"] for e in a) <= min(e["time"] for e in b)


@then(r"the first 20 agents of " + P + r" were called and the last agent was not")
def first_twenty(context, p):
    x = part(context, p)
    order = list(x.agents)
    called = [n for n in order if agent_calls(context, x, n)]
    assert called == order[:20], "called %s" % called


@then(r'the retries to agent "(?P<a>\w+)" of ' + P + r" waited about 1 and 2 seconds")
def retry_gaps(context, a, p):
    times = [e["time"] / 1000.0 for e in agent_calls(context, part(context, p), a)]
    gaps = [times[i + 1] - times[i] for i in range(len(times) - 1)]
    assert len(gaps) == 2 and 0.8 <= gaps[0] <= 2.5 and 1.8 <= gaps[1] <= 4.0, gaps


@then(r'the host of agent "(?P<a>\w+)" of ' + P + r" is not used again")
def retire(context, a, p):
    world.Hosts.retired.add(part(context, p).agents[a].host)


@then(r'the agents "(?P<agents>[^"]+)" and the Catalogue of ' + P
      + r" got their first call within 2 seconds of my call")
def parallel(context, agents, p):
    x = part(context, p)
    started = context.resp.started
    firsts = [agent_calls(context, x, a) for a in names(agents)] + [catalogue_calls(context, p)]
    assert all(firsts), "not every check was called"
    late = [f[0]["time"] / 1000.0 - started for f in firsts]
    assert max(late) <= 2.0 and max(f[0]["time"] for f in firsts) - min(f[0]["time"] for f in firsts) <= 2000, late


@then(r'the users "(?P<users>[^"]+)" of ' + P + r" were each read and then written back unchanged except enabled false")
def written_back(context, users, p):
    x = part(context, p)
    for name in names(users):
        user = x.users[name]
        mine = [e for e in user_calls(context, x) if path_of(e).endswith(user.id)]
        methods = [e["method"] for e in mine]
        assert "GET" in methods and "PUT" in methods and methods.index("GET") < methods.index("PUT"), methods
        sent = body_of(mine[methods.index("PUT")])
        assert sent.get("enabled") is False, sent
        for key, value in user.body(True).items():
            if key != "enabled":
                assert sent.get(key) == value or (key == "roles" and sorted(sent.get(key, [])) == sorted(value)), \
                    "%s changed: %s" % (key, sent.get(key))


@then(r"every account update of " + P + r" came before the status OFFBOARDED")
def updates_first(context, p):
    x = part(context, p)
    updates, done = user_calls(context, x, "PUT"), status_puts(context, x, "OFFBOARDED")
    assert updates and done and max(e["time"] for e in updates) <= min(e["time"] for e in done)


@then(r"no DELETE was sent for " + P)
def no_delete(context, p):
    assert not [e for e in calls_of(context, part(context, p)) if e["method"] == "DELETE"]


@then(r"Onboarding was not asked for " + P)
def onboarding_not(context, p):
    assert not [e for e in calls_of(context, part(context, p)) if path_of(e).startswith("/onboarding/")]


@then(r"no Users and Roles call was made for " + P)
def users_not(context, p):
    time.sleep(0.5)
    assert not user_calls(context, part(context, p))


@then(r'user "(?P<u>\w+)" of ' + P + r" got (?P<which>an|no) update")
def user_update(context, u, p, which):
    x = part(context, p)
    found = [e for e in user_calls(context, x, "PUT") if path_of(e).endswith(x.users[u].id)]
    assert bool(found) == (which == "an"), found


@then(r"no searchUsers call was made in this scenario")
def no_search(context):
    from lib import wire
    found = [e for e in wire.stubs.events(context.mark_stubs)
             if path_of(e).startswith("/usersroles/users")
             and (path_of(e).rstrip("/") == "/usersroles/users" or path_of(e).endswith("search"))]
    assert not found, [e["url"] for e in found]


@then(r"every neighbour and agent call for " + P + r" carries the correlation id of my call and a traceparent")
def tracing(context, p):
    x = part(context, p)
    cid = context.resp.sent["X-Correlation-Id"]
    found = calls_of(context, x) + agent_calls(context, x)
    assert found, "no calls seen"
    for e in found:
        assert e["headers"].get("x-correlation-id") == cid, "%s %s: %s" % (
            e["method"], e["url"], e["headers"].get("x-correlation-id"))
        assert re.match(r"^00-[0-9a-f]{32}-[0-9a-f]{16}-[0-9a-f]{2}$", e["headers"].get("traceparent", "")), e["url"]


@then(r'the X-Correlation-Id of the answer (?:equals "(?P<value>[^"]+)"|is a new UUID)')
def correlation(context, value):
    got = context.resp.headers.get("X-Correlation-Id", "")
    if value:
        assert got == value, got
    else:
        assert UUID_RE.match(got), got


# ---- logs ----

@then(r"no attempt record of " + P + r" is logged")
def no_record(context, p):
    time.sleep(1.5)
    found = records(context, part(context, p))
    assert not found, found


@then(r"exactly (?P<n>\d+) attempt record of " + P + r" is logged")
def n_records(context, n, p):
    x = part(context, p)
    poll(lambda: len(record_ids(context, x)) >= int(n), 5, 1)
    time.sleep(1)
    assert len(record_ids(context, x)) == int(n), records(context, x)


@then(r"an attempt record of " + P + r' with (?:result "(?P<value>\w+)" and recovered true|any result)'
      r"(?: is logged)?(?: within (?P<seconds>\d+) seconds)?")
def recovered_record(context, p, value, seconds):
    x = part(context, p)

    def match():
        return [r for r in records(context, x)
                if value is None or (r.get("result") == value and r.get("recovered") is True)]

    assert poll(match, int(seconds or 10), 2), "records: %s" % records(context, x)


@then(r"the attempt of " + P + r" has an end entry within (?P<seconds>\d+) seconds")
def end_entry(context, p, seconds):
    x = part(context, p)
    assert poll(lambda: records(context, x), int(seconds), 2), "no record logged"


@then(r"a log line holds the correlation id, the participant id of " + P
      + r"(?:, status (?P<status>\d+))? and my user id")
def log_line(context, p, status):
    cid = context.resp.sent["X-Correlation-Id"]
    user = context.resp.user or context.me
    needles = [cid, part(context, p).id, api.subject(user)]
    assert poll(lambda: log_line_with(context, needles, status), 10, 1), "no log line with %s and %s" % (needles, status)


@then(r"exactly one log line holds the correlation id, the participant id of " + P
      + r"(?:,| and) status (?P<status>\d+)(?P<user> and my user id)?")
def one_log_line(context, p, status, user):
    needles = [context.resp.sent["X-Correlation-Id"], part(context, p).id]
    assert poll(lambda: log_lines_with(context, needles, status), 10, 1), "no log line with %s" % needles
    time.sleep(1)
    found = log_lines_with(context, needles, status)
    assert len(found) == 1, "%d log lines: %s" % (len(found), found)
    if user:
        assert api.subject(context.resp.user) in found[0], found[0]


@then(r"the answer and the log lines of " + P + r" hold no e-mail address of " + P.replace("<p>", "<q>")
      + r" and no bearer token")
def no_secrets(context, p, q):
    x = part(context, p)
    time.sleep(1)
    token = context.resp.sent["Authorization"][7:]
    assert x.email not in context.resp.text and token not in context.resp.text
    mine = [line for _, line in infra.json_logs(context.log_since) if x.id in line]
    assert mine, "no log line names the participant"
    for line in mine:
        assert x.email not in line, "e-mail address in log: %s" % line[:300]
        assert token not in line and not re.search(r"eyJ[\w-]{20,}\.[\w-]{20,}\.", line), line[:300]


@then(r'the log holds the record of the answer as a nested object under "offboarding"')
def nested(context):
    body = answer(context)
    x = next(v for v in context.parts.values() if v.id == body["participant"]["id"])
    found = poll(lambda: [r for r in records(context, x) if r.get("id") == body["id"]], 10, 1)
    assert found, "no nested record: %s" % records(context, x)
    record = found[0]
    for key, value in body.items():
        assert key in record, "the record has no field %s: %s" % (key, sorted(record))
        if key in ("requestedAt", "finishedAt"):
            assert instant(record[key]) == instant(value), "%s: %s != %s" % (key, record[key], value)
        elif key != "notification":  # may change from QUEUED to SENT after the line was written
            assert record[key] == value, "%s: %s != %s" % (key, record[key], value)


@then(r"the application database role cannot update or delete attempt entries")
def grants(context):
    name = infra.container("postgres")
    sql = ("SELECT table_name, has_table_privilege('offboarding', quote_ident(table_schema)||'.'||"
           "quote_ident(table_name), 'UPDATE'), has_table_privilege('offboarding', quote_ident(table_schema)||'.'||"
           "quote_ident(table_name), 'DELETE') FROM information_schema.tables "
           "WHERE table_name IN ('attempt_start','attempt_end') ORDER BY 1")
    out = infra.docker("exec", name, "psql", "-U", "postgres", "-d", "offboarding", "-tAc", sql).stdout.split()
    assert out == ["attempt_end|f|f", "attempt_start|f|f"], out


# ---- messages ----

@then(r"exactly one EmailNotification for " + P + r" is published")
def one_message(context, p):
    x = part(context, p)
    messages(context, x, 1, 60)
    time.sleep(3)
    found = context.kafka.notices(x)
    assert len(found) == 1, "%d messages" % len(found)


@then(r"at least one EmailNotification for " + P + r" is published within (?P<seconds>\d+) seconds")
def some_message(context, p, seconds):
    assert messages(context, part(context, p), 1, int(seconds)), "no message"


@then(r"no EmailNotification for " + P + r" is published within (?P<seconds>\d+) seconds")
def no_message(context, p, seconds):
    time.sleep(int(seconds))
    found = context.kafka.notices(part(context, p))
    assert not found, found


@then(r"still exactly one EmailNotification for " + P + r" exists after (?P<seconds>\d+) seconds")
def still_one(context, p, seconds):
    time.sleep(int(seconds))
    assert len(context.kafka.notices(part(context, p))) == 1


@then(r"every message of " + P + r" names the id of the last attempt")
def names_attempt(context, p):
    last = context.attempts[p][-1]["id"]
    found = context.kafka.notices(part(context, p))
    assert found and all(last in m["value"]["message"] for m in found), [m["value"]["message"] for m in found]


@then(r"the message is the plain EmailNotification to the address of " + P
      + r" with no cc and no CloudEvents envelope")
def plain(context, p):
    x = part(context, p)
    m = context.kafka.notices(x)[0]
    value = m["value"]
    assert value.get("channel") == "email" and value.get("to") == x.email and not value.get("cc"), value
    assert not ({"specversion", "data", "source", "type"} & set(value)), value
    contracts.validate(value, "offboarding-asyncapi-v1.yaml", "EmailNotification")


@then(r"the subject and message are the e-mail texts rendered for " + P + r" and the attempt")
def rendered(context, p):
    x = part(context, p)
    body = context.attempts[p][-1]
    with open("fixtures/texts.json") as f:
        texts = json.load(f)
    when = instant(body["finishedAt"]).astimezone(TZ)
    values = {"organization": x.organization, "participantId": x.id, "dataSpaceName": config.DATA_SPACE,
              "governanceAuthorityName": config.AUTHORITY, "governanceAuthorityContact": config.CONTACT,
              "offboardingId": body["id"], "offboardedAt": "%d %s %d" % (when.day, when.strftime("%B"), when.year)}
    render = lambda key: re.sub(r"\{(\w+)\}", lambda m: values[m.group(1)], texts[key])
    squash = lambda t: " ".join(t.split())
    value = context.kafka.notices(x)[0]["value"]
    assert value["subject"] == render("offb.email.subject"), value["subject"]
    want = " ".join(render("offb.email.body." + k)
                    for k in ("greeting", "what", "effects", "final", "contact", "reference"))
    assert squash(value["message"]) == squash(want), value["message"]


@then(r"the message headers carry an eventId, a correlationId and a traceparent")
def headers(context):
    # D127 also gives each job run its own id, so the value of correlationId is not checked
    h = context.kafka.notices(context.parts["P"])[0]["headers"]
    assert h.get("eventId") and h.get("correlationId"), h
    assert h.get("traceparent", "").startswith("00-"), h


@then(r"every copy of the message of P has the same eventId and names the id of the last attempt")
def copies(context):
    time.sleep(3)
    found = context.kafka.notices(context.parts["P"])
    ids = {m["headers"].get("eventId") for m in found}
    assert found and len(ids) == 1 and None not in ids, ids
    last = context.attempts["P"][-1]["id"]
    assert all(last in m["value"]["message"] for m in found)


@then(r"within (?P<seconds>\d+) seconds the attempt reads with notification \"(?P<value>\w+)\"")
def reads_notification(context, seconds, value):
    body = context.attempts["P"][-1]
    path = "%s/%s" % (off_path(context.parts["P"]), body["id"])

    def read():
        r = call(context, "GET", path)
        return r.status_code == 200 and r.json().get("notification") == value

    assert poll(read, int(seconds), 1), context.resp.text


@then(r'the message of ' + P + r' (?P<neg>says|does not say) "(?P<text>[^"]+)"')
def says(context, p, neg, text):
    message = context.kafka.notices(part(context, p))[0]["value"]["message"]
    assert (text in message) == (neg == "says"), message


@then(r"no line break of the organisation reaches the subject or the message and there is no extra header")
def no_injection(context):
    x = context.parts["P"]
    found = context.kafka.read()
    mine = [m for m in found if m["value"].get("to") == x.email]
    assert mine, "no message"
    value = mine[0]["value"]
    assert "\r" not in value["subject"] and "\n" not in value["subject"], value["subject"]
    # the template may use CRLF between paragraphs; only the text of the name must stay on one line
    message = value["message"]
    named = message.count("ACME Corp")
    assert named and len(re.findall(r"ACME Corp[^\r\n]*Bcc: x@evil\.example", message)) == named, message
    assert not ({"cc", "bcc", "Bcc"} & {k for k, v in value.items() if v}), value
    assert not [k for k in mine[0]["headers"] if k.lower() in ("bcc", "cc")], mine[0]["headers"]


# ---- forced requests ----

@then(r'the forced request is PENDING, asked by "(?P<user>[\w-]+)", based on the last attempt, '
      r'with reason "(?P<reason>[^"]+)"')
def pending(context, user, reason):
    body = contracts.check_forced(context.resp.json())
    assert body["state"] == "PENDING" and body["requestedBy"] == api.subject(user), body
    assert body["basedOnOffboardingId"] == context.stopped["P"]["id"] and body["reason"] == reason, body
    assert body["participantId"] == context.parts["P"].id, body


def working_days_later(start, days=3):
    local = start.astimezone(TZ)
    if local.weekday() >= 5:
        local = (local + datetime.timedelta(days=7 - local.weekday())).replace(
            hour=0, minute=0, second=0, microsecond=0)
    while days:
        local += datetime.timedelta(days=1)
        if local.weekday() < 5:
            days -= 1
    return local


@then(r"expiresAt is 3 working days after requestedAt in Europe/Brussels")
def expiry(context):
    body = context.resp.json()
    want = working_days_later(instant(body["requestedAt"]))
    assert abs((instant(body["expiresAt"]) - want).total_seconds()) < 2, (body["expiresAt"], want.isoformat())


@then(r'expiresAt is "(?P<value>[^"]+)" within (?P<seconds>\d+) seconds')
def expiry_exact(context, value, seconds):
    got = context.resp.json()["expiresAt"]
    assert abs((instant(got) - instant(value)).total_seconds()) <= int(seconds), got


@then(r"the Location header is the path of the forced request of " + P)
def forced_location(context, p):
    want = "/v1/participants/%s/forcedOffboardingRequests/%s" % (part(context, p).id, context.resp.json()["id"])
    assert context.resp.headers.get("Location") == want, context.resp.headers.get("Location")


@then(r'the forced request is "(?P<state>\w+)", cancelled by "(?P<user>[\w-]+)"')
def cancelled(context, state, user):
    body = contracts.check_forced(context.resp.json())
    assert body["state"] == state and body["cancelledBy"] == api.subject(user), body


def all_requests(context, p):
    r = call(context, "GET", forced_path(part(context, p)), user="operator1")
    assert r.status_code == 200, r.text
    return contracts.check_forced_list(r.json())["items"]


@then(P + r" has no forced request")
def none_pending(context, p):
    last = context.resp
    assert all_requests(context, p) == []
    context.resp = last


@then(P + r" has exactly (?P<n>\d+) forced requests")
def n_requests(context, p, n):
    assert len(all_requests(context, p)) == int(n)


@then(P + r" still has one PENDING forced request")
def still_pending(context, p):
    items = all_requests(context, p)
    assert [(i["id"], i["state"]) for i in items] == [(context.forced[p], "PENDING")], items


@then(r'the list holds the request with state "(?P<state>\w+)"'
      r'(?: confirmed by "(?P<user>[\w-]+)")?(?P<attempt> with the id of the attempt)?')
def listed(context, state, user, attempt):
    body = context.resp.json()
    mine = [i for i in body["items"] if i["id"] == context.forced["P"]]
    assert mine and mine[0]["state"] == state, body
    if user:
        assert mine[0]["confirmedBy"] == api.subject(user), mine[0]
    if attempt:
        assert mine[0]["offboardingId"] == context.attempts["P"][-1]["id"], mine[0]


@then(r"the list does not hold the request")
def not_listed(context):
    assert context.resp.status_code == 200, context.resp.text
    assert context.forced["P"] not in [i["id"] for i in context.resp.json()["items"]]


# ---- management ----

def metrics():
    r = requests.get(config.MGMT + "/metrics", timeout=15)
    assert r.status_code == 200, r.status_code
    return r.text


def refused_count(operation, status, reason):
    total = 0.0
    for line in metrics().splitlines():
        if line.startswith("offboarding_refused_requests_total{") and all(
                '%s="%s"' % pair in line
                for pair in (("operation", operation), ("status", status), ("reason", reason))):
            total += float(line.rsplit("}", 1)[1].split()[0])
    return total


@step(r'I note the refused-call counter for operation "(?P<op>\w+)" status (?P<status>\d+) reason "(?P<reason>\w+)"')
def note_counter(context, op, status, reason):
    context.counter = ((op, status, reason), refused_count(op, status, reason))


@then(r"the noted refused-call counter has risen")
def counter_up(context):
    key, before = context.counter
    assert poll(lambda: refused_count(*key) > before, 10, 1), "counter %s still %s" % (key, before)


@then(r'the management endpoint "(?P<path>[^"]+)" answers 200')
def management(context, path):
    r = requests.get(config.MGMT + path, timeout=15)
    assert r.status_code == 200, "%s %s" % (r.status_code, r.text[:200])


@then(r'the metrics hold "(?P<wanted>[^"]+)"')
def metric_names(context, wanted):
    text = metrics()
    missing = [n for n in names(wanted) if n not in text]
    assert not missing, "missing metrics %s" % missing


@then(r"the main backend stops within 20 seconds of SIGTERM")
def stops(context):
    name = infra.container("backend")
    started = time.time()
    context.cleanups.append(lambda: infra.docker("start", name, check=False))
    infra.docker("stop", "--time", "40", name)
    took = time.time() - started
    assert took <= 21, "stop took %.1f s" % took


@then(r"no new attempt record of " + P + r" is logged")
def no_new_record(context, p):
    time.sleep(1.5)
    x = part(context, p)
    new = [r for r in records(context, x) if r.get("id") != context.stopped[p]["id"]]
    assert not new, new


@then(r"the recovered record of " + P + r" has the counts 0")
def recovered_counts(context, p):
    found = [r for r in records(context, part(context, p)) if r.get("recovered") is True]
    assert found, "no recovered record"
    for key in ("revokedCredentials", "failedRevocations", "disabledAccounts", "failedAccounts"):
        assert found[0].get(key) == 0, "%s is %s" % (key, found[0].get(key))


@then(r"(?P<what>the [\w ]+?) of " + P + r" was sent at least twice")
def sent_twice(context, what, p):
    x = part(context, p)
    method, path, target = neighbour_call(x, what)

    def found():
        return [e for e in calls_of(context, x) if e["method"] == method and path_of(e) == path
                and (target is None or body_of(e).get("status") == target)]

    assert poll(lambda: len(found()) >= 2), "%s was sent %d times" % (what, len(found()))


@then(r"the timestamps of the forced request have at most microsecond precision")
def forced_precision(context):
    for key in ("requestedAt", "expiresAt"):
        assert not re.search(r"\.\d{7}", context.resp.json()[key]), context.resp.json()[key]


def metric_lines(name):
    return [line for line in metrics().splitlines()
            if re.match(re.escape(name) + r"(_count|_total|_sum)?\{", line)]


@then(r'a metric "(?P<name>\w+)" has the tags operation "(?P<op>\w+)" and status "(?P<status>\d+)"')
def metric_operation(context, name, op, status):
    assert poll(lambda: [m for m in metric_lines(name)
                         if 'operation="%s"' % op in m and 'status="%s"' % status in m], 5, 1), metric_lines(name)[:5]


@then(r'a metric "(?P<name>\w+)" has the tag result "(?P<result>\w+)"')
def metric_result(context, name, result):
    assert poll(lambda: [m for m in metric_lines(name)
                         if 'result="%s"' % result.lower() in m.lower()], 5, 1), metric_lines(name)[:5]


@then(r'a metric "(?P<name>\w+)" has the tag job with a job name')
def metric_job(context, name):
    assert poll(lambda: [m for m in metric_lines(name)
                         if re.search(r'job="(expiry|recovery|relay|retention)"', m, re.I)], 10, 1), \
        metric_lines(name)[:5]


@then(r'every neighbour and agent call for ' + P + r' carries the trace id "(?P<trace>[0-9a-f]{32})"')
def trace_on_calls(context, p, trace):
    x = part(context, p)
    found = calls_of(context, x) + agent_calls(context, x)
    assert found, "no calls seen"
    for e in found:
        assert e["headers"].get("traceparent", "").split("-")[1:2] == [trace], "%s %s: %s" % (
            e["method"], e["url"], e["headers"].get("traceparent"))


@then(r'the attempt record log line of ' + P + r' has the fields traceId, spanId and correlationId, with trace id '
      r'"(?P<trace>[0-9a-f]{32})"')
def trace_in_log(context, p, trace):
    x = part(context, p)

    def lines():
        return [obj for obj, line in infra.json_logs(context.log_since)
                if isinstance(obj.get("offboarding"), dict) and x.id in line]

    assert poll(lines, 10, 1), "no attempt record line"
    line = lines()[0]
    assert trace in list(keyed(line, "traceId")), line
    assert any(keyed(line, "spanId")), line
    assert context.resp.sent["X-Correlation-Id"] in list(keyed(line, "correlationId")), line
