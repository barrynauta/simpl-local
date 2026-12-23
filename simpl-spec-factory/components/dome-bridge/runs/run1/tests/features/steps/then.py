"""THEN steps: answers, stored state, calls to DOME, logs."""
import re
import time
from urllib.parse import urlparse

from behave import then, step, use_step_matcher

import config
import api
import flows
from api import call
from common import assert_problem, assert_invalid, dome_calls, send

use_step_matcher("re")


@then(r"(?:I|it) receives? (\d{3}) [A-Z][A-Za-z ]+?( with (?!problem body$).*)?")
def receive_with(context, status, tail):
    check_response(context, int(status), (tail or "").strip())


@then(r"exactly one receives 200 OK and the other receives 412 Precondition Failed with problem type (\S+)")
def one_wins(context, ptype):
    pair = context.s.data["pair"]
    assert sorted(r.status for r in pair) == [200, 412], f"{pair}"
    assert_problem([r for r in pair if r.status == 412][0], 412, ptype.split(":")[-1])


def check_spacing(calls):
    """E4: retry delays 2, 4, 8 s. Start to start, so an attempt that timed out adds up to 5 s."""
    for i, delay in enumerate(config.RETRY_DELAYS[:len(calls) - 1]):
        gap = calls[i + 1]["time"] - calls[i]["time"]
        assert delay - 0.5 <= gap <= delay + 9, f"attempt {i + 2} came {gap:.1f} s after the one before, delay {delay}"


def check_response(context, status, tail):
    s, r = context.s, context.s.r
    assert r is not None, "no request was sent"
    assert r.status == status, f"expected {status}, got {r!r}"
    tail = re.sub(r"^with ", "", tail)
    if status >= 400:
        m = re.search(r"problem type (\S+)", tail)
        name = m.group(1).split(":")[-1] if m else None
        if "AC_DOME-16_AC7" in context.scenario.effective_tags and status == 409:
            # D21 (notOnboarded unless CONNECTED) and the criterion (invalidState) disagree: either is accepted
            name = (r.json or {}).get("type", "").split(":")[-1]
            assert name in ("invalidState", "notOnboarded"), repr(r)
        assert_problem(r, status, name)
        m = re.search(r"invalidParams names (\w+)", tail)
        if m:
            assert_invalid(r, m.group(1))
        m = re.search(r"within ([\d.]+) seconds", tail)
        if m:
            assert s.data["elapsed"] <= float(m.group(1)), f"answer took {s.data['elapsed']:.1f} s"
        return
    body = r.json
    if not tail:
        return
    base = s.base_version or 0
    if tail == "an empty items list":
        assert body == {"items": []}, repr(r)
        return
    if tail == "the existing record":
        assert body["aiServiceId"] == s.data["sid"] and body["state"], repr(r)
        return
    if tail == "Translation AI":
        assert "Translation AI" in [o["name"] for o in body["offerings"]], repr(r)
        return
    m = re.match(r"(\d+) offerings and total (\d+)", tail)
    if m:
        assert len(body["offerings"]) == int(m.group(1)) and body["total"] == int(m.group(2)), repr(r)
        return
    m = re.search(r"\bstate (?!REFUSED|CONFIRMED|PENDING)([A-Z_]+)", tail)
    if m and "profileChange in state" not in tail:
        assert body["state"] == m.group(1), repr(r)
    m = re.search(r"onboardingVersion (\d+)", tail)
    if m:
        assert body["onboardingVersion"] == base + int(m.group(1)), repr(r)
    m = re.search(r"(?<!aiService)(?<!onboarding)\bversion (\d+)(?!\.)", tail)
    if m:
        offset = base if s.data["last"][1].startswith("/onboarding") else 0
        assert body["version"] == offset + int(m.group(1)), repr(r)
    m = re.search(r"aiServiceVersion (\d+\.\d+)", tail)
    if m:
        assert body["aiServiceVersion"] == m.group(1), repr(r)
    m = re.match(r"environment (\S+)", tail)
    if m:
        from common import map_env
        assert body["environment"] == map_env(context, m.group(1)), repr(r)
    m = re.search(r"discoveryEnabled (true|false)", tail)
    if m:
        assert body["discoveryEnabled"] is (m.group(1) == "true"), repr(r)
    if tail.startswith("the message"):
        assert body["message"] == s.data["last"][2]["message"], repr(r)
    m = re.match(r"decisionNote (.+)", tail)
    if m:
        assert body["decisionNote"] == m.group(1), repr(r)
    if "no profileChange" in tail:
        assert not body.get("profileChange"), repr(r)
    m = re.search(r"profileChange in state (\w+)", tail)
    if m:
        assert body["profileChange"]["state"] == m.group(1), repr(r)
    if "the earlier displayName" in tail:
        assert body["profile"]["displayName"] == "Energy Data Space", repr(r)
    m = re.match(r"displayName (.+?), version", tail)
    if m:
        assert body["profile"]["displayName"] == m.group(1), repr(r)
    if "a publicationSchemaVersion" in tail:
        assert body.get("publicationSchemaVersion"), repr(r)


# -- headers and simple bodies -----------------------------------------------
@then(r'the ETag header is "(\d+)"')
def etag_is(context, n):
    assert context.s.r.headers.get("ETag") == f'"{n}"', f"ETag {context.s.r.headers.get('ETag')}"


@then(r"items contains sandbox with its base URL")
def items_sandbox(context):
    items = {i["name"]: i for i in context.s.r.json["items"]}
    assert items.get("sandbox", {}).get("baseUrl", "").startswith("http"), repr(context.s.r)


@then(r"quickSearchAttributes is (.+?)( and nothing else)?")
def quick_attrs(context, names, only):
    wanted = [n for n in re.split(r", | and ", names) if n]
    got = context.s.r.json["quickSearchAttributes"]
    assert sorted(got) == sorted(wanted), f"{got} != {wanted}"


@then(r"the Schema Manager holds a schema of type DOME_SEARCH whose version equals searchSchemaVersion")
def holds_search(context):
    stored = context.world.schemas.schemas.get("DOME_SEARCH")
    assert stored and stored["version"] == context.s.r.json["searchSchemaVersion"], f"{stored} / {context.s.r!r}"


@then(r"the Schema Manager holds a schema of type DOME_PUBLICATION of that version")
def holds_publication(context):
    stored = context.world.schemas.schemas.get("DOME_PUBLICATION")
    assert stored and stored["version"] == context.s.r.json["publicationSchemaVersion"], f"{stored} / {context.s.r!r}"


@then(r"no configuration is stored")
def nothing_stored(context):
    r = flows.discovery()
    assert r.status == 404, repr(r)


@then(r"the configuration still (?:exists|has version 2 and its former environment)")
def still_there(context):
    r = flows.discovery()
    assert r.status == 200, repr(r)
    before = context.s.data.get("discovery")
    if before:
        assert (r.json["version"], r.json["environment"]) == (before["version"], before["environment"]), repr(r)


@then(r"GET /domeBridge/v1/discoveryConfiguration answers 404 Not Found")
def get_404(context):
    assert_problem(flows.discovery(), 404)


# -- audit and logs ----------------------------------------------------------
def audit_for(context, since, trace=None, action=None, target=None):
    out = []
    for e in api.audit_entries(since):
        if trace and str(e.get("correlationId")) != trace:
            continue
        if action and e.get("action") != action:
            continue
        if target and target not in str(e.get("target")):
            continue
        out.append(e)
    return out


def assert_entry(entry, result, user):
    assert entry.get("result") == result, f"expected result {result}: {entry}"
    assert entry.get("user") == user, f"expected user {user}: {entry}"
    assert entry.get("time") and entry.get("correlationId") and entry.get("target"), f"field missing: {entry}"


def one_entry(context, since, resp, action, result, user, target=None):
    entries = flows.wait_until(lambda: audit_for(context, since, trace=resp.trace, action=action), 10,
                               f"an audit entry of {action}")
    first = [e for e in entries if e.get("result") in ("accepted", "success", "failure")]
    if result != "accepted":
        assert len(first) == 1, f"expected one audit entry for {action}: {entries}"
    else:
        first = [e for e in first if e["result"] == "accepted"]
        assert len(first) == 1, f"expected one accepted entry for {action}: {entries}"
    assert_entry(first[0], result, user)
    if target:  # D25: the aiServiceId
        assert target in str(first[0]["target"]), f"target should name {target}: {first[0]}"


def end_entry(context, since, action, target, result):
    def probe():
        return [e for e in audit_for(context, since, action=action, target=target)
                if e.get("result") in ("success", "failure")]
    entries = flows.wait_until(probe, 20, f"the end audit entry of {action}", 1)
    assert len(entries) == 1 and entries[0]["result"] == result, f"{action}: {entries}"


@then(r"the structured log holds one audit entry with my user, the time, the action (\w+) and the result success")
def audit_one(context, action):
    one_entry(context, context.s.data["sent"], context.s.r, action, "success", config.USERS["fm"])


@then(r"the structured log holds one audit entry for the request with the service account, the time, the action publishOffering and the result accepted")
def audit_accepted(context):
    one_entry(context, context.s.data["sent"], context.s.r, "publishOffering", "accepted", config.USERS["publisher"],
              target=context.s.data["sid"])


@step(r"after the publication ends a second entry with the result success")
def audit_second(context):
    sid = context.s.data["sid"]
    flows.wait_offering(sid, "PUBLISHED")
    end_entry(context, context.s.data["sent"], "publishOffering", sid, "success")


@then(r"the technical log holds the DOME status with the correlation id of the request")
def tech_log(context):
    trace = context.s.r.trace
    flows.wait_until(lambda: any(trace in line and "500" in line.replace(trace, "")
                                 for line in api.logs(context.s.data["sent"])),
                     10, "a log line with the correlation id and the DOME status", 1)


@then(r"neither the answer, nor GET /domeBridge/v1/onboarding, nor the technical log contains s3cr3t-value")
def no_secret_anywhere(context):
    assert "s3cr3t-value" not in context.s.r.text
    assert "s3cr3t-value" not in flows.onboarding().text
    time.sleep(1)
    assert not [1 for line in api.logs(context.s.started) if "s3cr3t-value" in line], "the secret is in the log"


@step(r"the technical log says that the secret must be removed by hand")
def by_hand(context):
    name = context.s.data["secret"]

    def probe():
        for line in api.logs(context.s.data["sent"]):
            low = line.lower()
            if (name in line or "secret" in low) and re.search(r"\bhand\b|\bmanual", low):
                return True
        return False
    flows.wait_until(probe, 10, "a log line about removing the secret by hand", 1)


# -- answers about DOME content ----------------------------------------------
def found(context, name):
    return [o for o in context.s.r.json["offerings"] if o["name"] == name]


@then(r"the offerings contain Translation AI with origin DOME, its description and an href to the offering in DOME")
def contains_translation(context):
    o = found(context, "Translation AI")
    assert o, repr(context.s.r)
    o = o[0]
    assert o["origin"] == "DOME" and o["description"] == "Made-up machine translation service for documents.", o
    assert o["href"].startswith("http") and o["id"] == "po-001" and "po-001" in o["href"], o


@then(r"that offering carries the provider contact point support@translation-ai.example")
def contact(context):
    contacts = found(context, "Translation AI")[0].get("providerContacts") or []
    assert any("support@translation-ai.example" in c.values() for c in contacts), contacts


@then(r"the offerings contain Translation AI")
def contains(context):
    assert found(context, "Translation AI"), repr(context.s.r)


@then(r"the offerings do not contain Weather Feed")
def not_contains(context):
    assert not found(context, "Weather Feed"), repr(context.s.r)


@then(r"the answer does not contain Translation AI")
def gone(context):
    assert context.s.r.status == 200 and not found(context, "Translation AI"), repr(context.s.r)


@then(r"the answer does not contain internal-detail")
def no_detail(context):
    assert "internal-detail" not in context.s.r.text


@then(r"unsupportedCriteria names colour")
def unsupported(context):
    assert "colour" in (context.s.r.json.get("unsupportedCriteria") or []), repr(context.s.r)


# -- calls to DOME -----------------------------------------------------------
def q_fields(entry):
    return sorted(f for v in entry["query"].get("qFields", []) for f in v.split(","))


def one_search(context):
    calls = dome_calls(context, "search")
    assert len(calls) == 1, f"expected one search GET: {[c['query'] for c in calls]}"
    return calls[0]


@then(r"the query the Bridge sends to DOME matches translation on name, description, category name and product specification name")
def q_all(context):
    c = one_search(context)
    assert c["query"].get("q") == ["translation"], c["query"]
    assert q_fields(c) == sorted(config.QUICK_DEFAULT), c["query"]
    assert not set(c["query"]) & set(config.QUICK_DEFAULT), f"the text is not a filter: {c['query']}"


@then(r"the query the Bridge sends to DOME matches translation on name and product specification name only")
def q_two(context):
    c = one_search(context)
    assert c["query"].get("q") == ["translation"], c["query"]
    assert q_fields(c) == ["name", "productSpecification.name"], c["query"]


@then(r"the query the Bridge sends to DOME has no filter on colour")
def no_colour(context):
    assert "colour" not in one_search(context)["query"]


@step(r"DOME receives 2 requests")
def two_requests(context):
    calls = dome_calls(context, "search", wait=1)
    assert len(calls) == 2, f"{len(calls)} search requests"


@step(r"no (?:call|request|token request) reaches DOME")
def no_call(context):
    s = context.s
    if context.step.name == "no token request reaches DOME":
        assert not dome_calls(context, "token", wait=2)
        return
    method, path = s.data.get("last", ("", "", None, ""))[:2]
    sid = s.data.get("sid")
    scenario_tags = context.scenario.effective_tags
    if "AC_DOME-14_AC8" in scenario_tags:
        calls = dome_calls(context, ("create", "lookup", "change"), sid=sid, wait=2)
    elif "AC_DOME-16_AC7" in scenario_tags:
        calls = dome_calls(context, ("create", "change"), sid=sid, wait=2)
    else:
        calls = dome_calls(context, wait=2)
    assert not calls, f"calls reached DOME: {[(c['op'], c['path']) for c in calls]}"


@step(r"a request reaches DOME")
def a_request(context):
    assert dome_calls(context, "search"), "no search request reached DOME"


@step(r"a later search goes to the base URL declared for production")
def later_search(context):
    env = context.s.r.json["environment"]
    declared = flows.environments()
    new, old = declared[env]["baseUrl"].rstrip("/"), declared["sandbox"]["baseUrl"].rstrip("/")
    if new == old:
        context.scenario.skip(f"not verified: {env} and sandbox declare the same base URL (E4 allows it)")
        return
    base = urlparse(new).path.rstrip("/")
    mark = context.world.dome.journal.mark()
    r = call("POST", "/searches", user="qma", body={"text": "translation"})
    calls = context.world.dome.journal.since(mark, "search")
    assert r.status == 200 and calls and calls[0]["path"].startswith(base), f"{r!r} {calls}"
    assert r.json["offerings"], repr(r)
    for o in r.json["offerings"]:  # D10: the href is built from the base URL of the environment
        href = o["href"]
        assert href.startswith(new) and (not href.startswith(old) or new.startswith(old)), f"{href} is not under {new}"


@step(r"a later publication request uses the credential of (\S+?)( and not the earlier one)?")
def later_uses(context, name, extra):
    w, s = context.world, context.s
    sid = s.sid("svc-later")
    mark = w.dome.journal.mark()
    flows.published(w, sid)
    wanted = flows.credential(name)["clientId"]
    creates = w.dome.journal.since(mark, "create", sid)
    assert creates and creates[-1]["client"] == wanted, f"expected {wanted}: {[c['client'] for c in creates]}"
    w.tainted = name != "dome-credentials"
    if extra:  # D5: the replaced secret is not deleted
        assert api.secret_exists("dome-credentials"), "the replaced secret was deleted"


# -- onboarding --------------------------------------------------------------
@step(r"GET /domeBridge/v1/onboarding answers 200 OK with state REQUESTED and displayName Energy Data Space")
def get_requested(context):
    r = flows.onboarding()
    assert r.status == 200 and r.json["state"] == "REQUESTED", repr(r)
    assert r.json["profile"]["displayName"] == "Energy Data Space", repr(r)


@step(r"the onboarding still has state ([A-Z_]+)")
def still_state(context, target):
    r = flows.onboarding()
    assert r.status == 200 and r.json["state"] == target, repr(r)


@step(r"no onboarding is stored")
def none_stored(context):
    r = flows.onboarding()
    before = context.s.data.get("snapshot")
    # A snapshot of "no onboarding" is a 404 problem with its own correlationId: compare the status, not the body.
    if before is None or (isinstance(before, dict) and before.get("status") == 404):
        assert r.status == 404, repr(r)
    else:
        assert r.json == before, f"onboarding changed: {r!r}"


@step(r"the displayName of the profile is still the earlier one")
def earlier_name(context):
    assert flows.onboarding().json["profile"]["displayName"] == "Energy Data Space"


@step(r"the pending change still holds displayName Energy Data Space EU")
def pending_holds(context):
    change = flows.onboarding().json["profileChange"]
    assert change["state"] == "PENDING" and change["profile"]["displayName"] == "Energy Data Space EU", change


@step(r"the profile is unchanged and no change is pending")
def unchanged_none(context):
    o = flows.onboarding().json
    assert o["profile"]["displayName"] == "Energy Data Space"
    assert (o.get("profileChange") or {}).get("state") != "PENDING", o


@step(r"the profile is unchanged and (?:the change is still pending)")
def unchanged_pending(context):
    o = flows.onboarding().json
    assert o["profile"]["displayName"] == "Energy Data Space", o
    assert o["profileChange"]["state"] == "PENDING", o


@step(r"the prepared withdrawal holds the profile of the request")
def withdrawal_profile(context):
    p = context.s.r.json["profile"]
    assert p["displayName"] == flows.PROFILE["displayName"], p
    assert p["contactEmail"] == flows.PROFILE["contactEmail"], p


@step(r"the prepared correction holds the document reference doc-1")
def correction_doc(context):
    assert context.s.r.json["documentRefs"] == ["doc-1"], repr(context.s.r)


@step(r"GET /domeBridge/v1/onboarding(?: later)? answers secretRemovalRequired true")
def removal_required(context):
    r = flows.onboarding()
    assert r.json.get("secretRemovalRequired") is True, repr(r)


@step(r"(?:GET /domeBridge/v1/onboarding|the onboarding) later(?:, within (\d+) seconds,)? (?:answers|has) state ([A-Z_]+)(.*)")
def later_onboarding(context, within, target, tail):
    bound = min(float(within), flows.deactivation_bound()) if within else flows.deactivation_bound()
    r = flows.wait_onboarding((target,) if target != "CONNECTED" else ("CONNECTED",), bound)
    if "deactivationFailure" in tail:
        failure = r.json.get("deactivationFailure")
        assert failure and failure["type"] == config.PROBLEM + "offeringsStillPublished", repr(r)
        name = re.search(r"holds (svc-\d+)", tail).group(1)
        assert context.s.sid(name) in failure["remainingOfferings"], repr(r)


@step(r"the DOME credential secret still exists in OpenBao")
def secret_still(context):
    assert api.secret_exists("dome-credentials"), "the credential secret is gone"


@step(r"the DOME credential secret no longer exists in OpenBao")
def secret_deleted(context):
    flows.wait_until(lambda: not api.secret_exists("dome-credentials"), 5, "the secret to be deleted")


@step(r"a publication request from the GA AI services answers 409 with problem type (\S+)")
def publish_refused(context, ptype):
    r = flows.publish(context.s.sid("svc-after"))
    assert_problem(r, 409, ptype.split(":")[-1])


# -- offering records --------------------------------------------------------
def record(context, name=None):
    sid = context.s.sid(name) if name else context.s.data["sid"]
    return flows.offering(sid)


@step(r"(svc-\d+) and (svc-\d+) have state WITHDRAWN")
def both_withdrawn(context, a, b):
    for name in (a, b):
        r = record(context, name)
        assert r.json["state"] == "WITHDRAWN", repr(r)


@step(r"(?:its|the) DOME offering has lifecycleStatus retired")
def retired(context):
    sid = context.s.names.get("svc-1") or context.s.data["sid"]
    flows.wait_until(lambda: context.world.dome.for_sid(sid) and not context.world.dome.live(sid),
                     config.LOOKUP_BOUND, f"the DOME offering of {sid} to be retired")


@step(r"the retired DOME offering stays retired")
def stays_retired(context):
    sid = context.s.sid("svc-1")
    flows.wait_offering(sid, "PUBLISHED")
    statuses = sorted(o["lifecycleStatus"].lower() == "retired" for o in context.world.dome.for_sid(sid))
    assert statuses == [False, True], f"expected one retired and one new offering: {context.world.dome.for_sid(sid)}"


@step(r"the Bridge creates a new DOME offering")
def creates_new(context):
    sid = context.s.sid("svc-1")
    r = flows.wait_offering(sid, "PUBLISHED")
    assert len(dome_calls(context, "create", sid)) == 1 and not dome_calls(context, "change", sid)
    assert r.json["domeOfferingId"] == context.world.dome.live(sid)[0]["id"], repr(r)


@step(r"the Bridge patches that DOME offering and creates no new one")
def patches(context):
    sid = context.s.sid("svc-1")
    flows.wait_offering(sid, "PUBLISHED")
    assert dome_calls(context, "change", sid), "no patch"
    assert not dome_calls(context, "create", sid), "a new offering was created"
    assert len(context.world.dome.for_sid(sid)) == 1


@step(r"the Bridge sends no withdrawal for (svc-\d+) before the (?:publication|alignment) has ended")
def not_before(context, name):
    sid = context.s.sid(name)
    hold = context.s.holds[name]
    assert hold.used == 1
    flows.wait_offering(sid, "WITHDRAWN", flows.deactivation_bound())
    journal = context.world.dome.journal
    work = [e for e in journal.since(0, ("create", "change"), sid)][-1]
    retire = journal.since(0, "retire", sid)
    assert retire and retire[0]["time"] >= work["done"] - 0.05, "withdrawal sent while the work was running"


@step(r"DOME receives one withdrawal for (svc-\d+)")
def one_withdrawal(context, name):
    sid = context.s.sid(name)
    flows.wait_offering(sid, "WITHDRAWN", flows.deactivation_bound())
    assert len(context.world.dome.journal.since(0, "retire", sid)) == 1


@step(r"no withdrawal for (svc-\d+) reaches DOME")
def no_withdrawal(context, name):
    time.sleep(1)
    assert not context.world.dome.journal.since(0, "retire", context.s.sid(name))


@step(r"DOME holds one offering for (svc-\d+)( that is not retired)?")
def holds_one(context, name, live):
    sid = context.s.sid(name)
    flows.settle(sid)
    items = context.world.dome.live(sid) if live else context.world.dome.for_sid(sid)
    assert len(items) == 1, f"{len(items)} offerings: {items}"


@step(r"there is one record and DOME holds one offering for (svc-\d+)")
def one_record(context, name):
    sid = context.s.sid(name)
    r = flows.wait_offering(sid, "PUBLISHED")
    items = context.world.dome.for_sid(sid)
    assert len(items) == 1 and r.json["domeOfferingId"] == items[0]["id"], f"{items} {r!r}"


@then(r"one answer is 202 Accepted and the other is 200 OK with the same record")
def pair_answers(context):
    pair = context.s.data["pair"]
    assert sorted(r.status for r in pair) == [200, 202], f"{pair}"
    keys = ("aiServiceId", "aiServiceVersion", "environment")
    assert [pair[0].json.get(k) for k in keys] == [pair[1].json.get(k) for k in keys]


@step(r"another replica finishes the (work|alignment|withdrawal)")
def finishes(context, what):
    target = "WITHDRAWN" if what == "withdrawal" else "PUBLISHED"
    flows.wait_offering(context.s.sid("svc-1"), target, config.LOOKUP_BOUND)


@then(r"it first looks the offering up in DOME by the data space and aiServiceId in the external reference attribute")
def looked_up(context):
    sid = context.s.data["sid"]
    calls = dome_calls(context, ("create", "lookup"), sid)
    ops = [c["op"] for c in calls]
    assert ops[:2] == ["create", "lookup"], ops
    assert calls[1]["query"][config.EXT_REF] == [f"{config.DATA_SPACE_ID}:{sid}"], calls[1]["query"]
    assert ops.count("create") == 1, ops
    r = flows.wait_offering(sid, ("PUBLISHED", "FAILED"), config.LOOKUP_BOUND)
    live = context.world.dome.live(sid)
    assert r.json["state"] == "PUBLISHED" and len(live) == 1, f"{r!r} {live}"
    assert r.json.get("domeOfferingId") == live[0]["id"] and str(r.json.get("href", "")).startswith("http"), repr(r)
    assert not dome_calls(context, "change", sid, wait=1), "D16: no further write after the look-up"


@then(r"the look up by the external reference takes the new offering, not the retired one")
def takes_new(context):
    sid = context.s.data["sid"]
    r = flows.offering(sid)
    live = context.world.dome.live(sid)
    assert dome_calls(context, "lookup", sid), "no lookup"
    assert r.json["state"] == "PUBLISHED" and len(live) == 1 and r.json["domeOfferingId"] == live[0]["id"], repr(r)


@then(r"the Bridge looks the offering up in DOME before it records the result")
def lookup_before(context):
    sid = context.s.data["sid"]
    flows.wait_offering(sid, ("FAILED", "PUBLISHED"), config.LOOKUP_BOUND)
    ops = [c["op"] for c in dome_calls(context, ("create", "lookup"), sid)]
    assert ops and ops[-1] == "lookup" and ops.count("create") == 4, ops
    check_spacing(dome_calls(context, "create", sid))


@step(r"the create is not retried")
def not_retried(context):
    time.sleep(config.RETRY_DELAYS[0] + 2)
    sid = context.s.data["sid"]
    n = len(dome_calls(context, "create", sid))
    tokens_only = not n
    assert n == 1 or (tokens_only and flows.offering(sid).json.get("attempts") == 1), f"{n} create calls"


@step(r"the DOME offering carries the description of version 1.1")
def carries(context):
    sid = context.s.data["sid"]
    item = context.world.dome.live(sid)[0]
    assert item["description"] == flows.description(sid, "1.1")["description"], item
    assert item["version"] == "1.1", item


@step(r"DOME held an offering for svc-1 at every moment of the change")
def always_held(context):
    assert not dome_calls(context, ("retire", "create", "delete"), context.s.data["sid"])


@step(r"DOME receives a patch on the same offering id and no create or retire")
def same_id(context):
    sid = context.s.data["sid"]
    patches_ = dome_calls(context, "change", sid)
    assert len(patches_) == 1 and patches_[0]["id"] == context.world.dome.live(sid)[0]["id"], patches_
    assert not dome_calls(context, ("create", "retire"), sid)


@step(r"(svc-\d+) still has state PUBLISHED(?: with aiServiceVersion (\d+\.\d+))?")
def still_published(context, name, version):
    r = record(context, name)
    assert r.json["state"] == "PUBLISHED", repr(r)
    if version:
        assert r.json["aiServiceVersion"] == version, repr(r)


@step(r"no record is stored")
def no_record_stored(context):
    r = record(context)
    assert r.status == 404, repr(r)


@step(r"the record keeps its domeOfferingId")
def keeps_id(context):
    r = record(context)
    live = context.world.dome.live(context.s.data["sid"])
    assert live and r.json.get("domeOfferingId") == live[0]["id"], f"{r!r} {live}"


@step(r"the Bridge looks svc-1 up once in DOME and sends no withdrawal")
def looked_once(context):
    sid = context.s.data["sid"]
    assert len(dome_calls(context, "lookup", sid)) == 1
    assert not dome_calls(context, "retire", sid)


@step(r"the record is never WITHDRAWN and no withdrawal reaches DOME")
def never_withdrawn(context):
    r = record(context)
    assert r.json["state"] == "FAILED", repr(r)
    assert not dome_calls(context, "retire", context.s.data["sid"])


@step(r"DOME received 1 withdrawal")
def one_retire(context):
    time.sleep(config.RETRY_DELAYS[0] + 1)
    assert len(dome_calls(context, "retire", context.s.data["sid"])) == 1


@step(r"GET /domeBridge/v1/offerings/(svc-\d+) later(?:, within (\d+) seconds,)? answers state ([A-Z]+)(.*)")
def later_offering(context, name, within, target, tail):
    sid = context.s.sid(name)
    computed = config.LOOKUP_BOUND
    r = flows.wait_offering(sid, target, min(float(within or computed), computed))
    body = r.json
    if "with a domeOfferingId and an href to DOME" in tail:
        items = context.world.dome.live(sid)
        assert body["domeOfferingId"] == items[0]["id"], repr(r)
        assert body["href"].startswith("http"), repr(r)
    elif "with a domeOfferingId" in tail:
        items = context.world.dome.for_sid(sid)
        assert body.get("domeOfferingId") == items[0]["id"], repr(r)
    if "no domeOfferingId" in tail:
        assert not body.get("domeOfferingId"), repr(r)
    if "failureReason" in tail:
        assert body.get("failureReason"), repr(r)
    if "that failureReason" in tail:
        assert context.s.data["reason"] in body["failureReason"], repr(r)
    if "names the credentials" in tail:
        assert re.search(r"credential|secret|token|client|401|unauthori|refused|denied",
                         body["failureReason"], re.I), repr(r)
    m = re.search(r"contains (category missing|not allowed)", tail)
    if m:
        assert m.group(1) in body["failureReason"], repr(r)
    m = re.search(r"attempts (\d+)", tail)
    if m:
        assert body.get("attempts") == int(m.group(1)), repr(r)
    m = re.search(r"aiServiceVersion (\d+\.\d+)", tail)
    if m:
        assert body["aiServiceVersion"] == m.group(1), repr(r)
    if "attempts 4" in tail:
        for op in ("create", "change", "retire"):
            calls = dome_calls(context, op, sid)
            if len(calls) == 4:
                check_spacing(calls)
