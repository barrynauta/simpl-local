"""Steps of the scenarios that only the decisions define (features/decisions_*.feature)."""
import base64
import json
import re
import time
import uuid

import requests
from behave import given, when, then, step, use_step_matcher

import config
import api
import flows
from api import call, etag
from common import assert_problem, assert_invalid

use_step_matcher("re")


def fill(context, text):
    """{sid:name} is the unique aiServiceId of name, {run} the run id, {x:N} N characters."""
    text = re.sub(r"\{sid:([\w-]+)\}", lambda m: context.s.sid(m.group(1)), text)
    text = text.replace("{run}", flows.RUN)
    return re.sub(r"\{x:(\d+)\}", lambda m: "x" * int(m.group(1)), text)


def who(name):
    return None if name == "anonymous" else name


@when(r'(fm|qma|publisher|norole|anonymous) sends (GET|POST|PUT|PATCH|DELETE) "([^"]+)"(?: with If-Match (current|stale|"\d+"))?')
def sends(context, user, method, path, match):
    s = context.s
    path = fill(context, path)
    body = json.loads(fill(context, context.text)) if context.text else None
    if match == "current":
        r = flows.discovery() if path.startswith("/discovery") else flows.onboarding()
        match = r.headers.get("ETag")
    elif match == "stale":
        match = etag(999999)
    s.data["snapshot"] = flows.onboarding().json
    s.mark = context.world.dome.journal.mark()
    s.data["sent"] = time.time()
    s.r = call(method, path, user=who(user), body=body, if_match=match)
    s.data["last"] = (method, path, body, "")


@then(r"the answer is (\d{3})(?: with problem (\w+))?")
def answer_is(context, status, name):
    r = context.s.r
    if int(status) >= 400:
        assert_problem(r, int(status), name)
    else:
        assert r.status == int(status), repr(r)


@then(r"invalidParams names (\w+)")
def names(context, field):
    assert_invalid(context.s.r, field)


@then(r'the answer field "([\w.]+)" is (.+)')
def field_is(context, path, value):
    got = context.s.r.json
    for key in path.split("."):
        got = got[key]
    assert got == json.loads(fill(context, value)), repr(context.s.r)


@then(r'the answer has no field "(\w+)"')
def no_field(context, name):
    assert not context.s.r.json.get(name), repr(context.s.r)


@then(r"no onboarding change happened")
def no_change(context):
    now = flows.onboarding()
    assert now.json == context.s.data["snapshot"], repr(now)


@then(r"DOME got no call")
def got_none(context):
    time.sleep(1)
    calls = context.world.dome.journal.since(context.s.mark)
    assert not calls, [(c["op"], c["path"]) for c in calls]


# -- authentication ----------------------------------------------------------
def with_token(context, bearer):
    context.s.r = call("GET", "/domeEnvironments", user=None, bearer=bearer)


@when(r"listDomeEnvironments is called with (a token that is no JWT|a token with a changed signature|an unsigned token|an expired token)")
def bad_token(context, kind):
    good = api.token(config.USERS["fm"])
    head, payload, sig = good.split(".")
    if kind == "a token that is no JWT":
        value = "not-a-token"
    elif kind == "a token with a changed signature":
        middle = len(sig) // 2
        value = f"{head}.{payload}.{sig[:middle]}{'A' if sig[middle] != 'A' else 'B'}{sig[middle + 1:]}"
    elif kind == "an unsigned token":
        none = base64.urlsafe_b64encode(b'{"alg":"none","typ":"JWT"}').decode().rstrip("=")
        value = f"{none}.{payload}."
    else:
        value = api.token(config.USERS["fm"], client=config.SHORT_TOKEN_CLIENT)
        time.sleep(5 + 30 + 4)  # lifetime, the 30 second clock skew of D3, margin
    with_token(context, value)


@when(r"every operation is called with no token")
def all_anonymous(context):
    from operations import ALL_OPS, BODY_OPS
    bodies = {o[0]: o[4] for o in BODY_OPS}
    context.s.data["all"] = {n: call(m, p, user=None, body=bodies.get(n), if_match=etag(1))
                             for n, m, p, _ in ALL_OPS}


@when(r"every operation of another role is called by (fm|qma|publisher|norole)")
def all_wrong_role(context, user):
    from operations import ALL_OPS, BODY_OPS
    bodies = {o[0]: o[4] for o in BODY_OPS}
    context.s.data["all"] = {n: call(m, p, user=user, body=bodies.get(n), if_match=etag(1))
                             for n, m, p, owner in ALL_OPS if owner != user}


@then(r"every call answers (401|403)")
def all_answer(context, status):
    wrong = []
    for name, r in context.s.data["all"].items():
        try:
            assert_problem(r, int(status))
        except AssertionError as exc:
            wrong.append(f"{name}: {exc}")
    assert not wrong, "\n".join(wrong)


# -- order of checks and request forms ----------------------------------------
@when(r'(\w+) sends a (\d+) byte (\S+) body to (POST|PUT|PATCH) "([^"]+)"')
def big_typed(context, user, size, ctype, method, path):
    context.s.r = call(method, path, user=who(user), data=b"{" * int(size), ctype=ctype, if_match=etag(1))


@when(r'(\w+) sends the text "(.*)" as (\S+) to (POST|PUT|PATCH) "([^"]+)"(?: with If-Match current)?')
def raw_body(context, user, data, ctype, method, path):
    match = flows.onb_etag() if "If-Match current" in context.step.name else None
    context.s.data["snapshot"] = flows.onboarding().json
    context.s.r = call(method, path, user=who(user), data=data.encode(), ctype=ctype, if_match=match)


@when(r'fm sends DELETE "/discoveryConfiguration" with Accept image/png')
def delete_png(context):
    r = flows.discovery()
    context.s.r = call("DELETE", "/discoveryConfiguration", if_match=r.headers["ETag"],
                       headers={"Accept": "image/png"})


@then(r"the discovery configuration has version (\d+)")
def has_version(context, n):
    r = flows.discovery()
    assert r.status == 200 and r.json["version"] == int(n), repr(r)


@then(r"there is no discovery configuration")
def none_config(context):
    assert flows.discovery().status == 404


# -- descriptions and offerings ----------------------------------------------
@when(r'the GA AI services publish "([\w-]+)" with the description')
def publish_desc(context, name):
    sid = context.s.sid(name)
    context.s.data["sid"] = sid
    context.s.mark = context.world.dome.journal.mark()
    context.s.r = flows.publish(sid, desc=json.loads(fill(context, context.text)))


@when(r'the GA AI services publish "([\w-]+)"')
def publish_plain(context, name):
    sid = context.s.sid(name)
    context.s.data["sid"] = sid
    context.s.mark = context.world.dome.journal.mark()
    context.s.data["sent"] = time.time()
    context.s.r = flows.publish(sid)


@then(r'no record exists for "([\w-]+)"')
def no_record(context, name):
    r = flows.offering(context.s.sid(name))
    assert r.status == 404, repr(r)


@then(r'the record of "([\w-]+)" reaches (PUBLISHED|FAILED|WITHDRAWN)')
def reaches(context, name, target):
    context.s.r = flows.wait_offering(context.s.sid(name), target, config.LOOKUP_BOUND)


@then(r'the DOME offering of "([\w-]+)" has the mapped properties of version ([\d.]+)')
def mapped(context, name, version):
    sid = context.s.sid(name)
    items = context.world.dome.live(sid)
    assert len(items) == 1, items
    item = items[0]
    want = flows.description(sid, version)
    assert item["name"] == want["name"] and item["description"] == want["description"], item
    assert item["version"] == version, item
    assert item[config.EXT_REF] == f"{config.DATA_SPACE_ID}:{sid}", item
    assert "provider" not in item and "secretNote" not in item, f"a field outside the schema was sent: {item}"
    for call_ in context.world.dome.journal.since(0, "change", sid):
        assert call_["body"].get(config.EXT_REF) in (None, item[config.EXT_REF]), call_["body"]


@step(r'the writes for "([\w-]+)" carried a bearer token of the (token endpoint|secret key accessToken)')
def bearer(context, name, kind):
    sid = context.s.sid(name)
    creates = context.world.dome.journal.since(0, "create", sid)
    assert creates, "no create"
    auth = creates[-1]["headers"].get("authorization", "")
    if kind == "token endpoint":
        assert auth.startswith("Bearer tok-"), auth
        assert context.world.dome.journal.since(context.s.mark, "token"), "no token request"
    else:
        assert auth == f"Bearer {flows.credential('dome-credentials')['accessToken']}", auth
        assert not context.world.dome.journal.since(context.s.mark, "token")


@given(r"the data space is connected to the environment without token endpoint(?: with a secret without accessToken)?")
def notoken(context):
    w, s = context.world, context.s
    declared = flows.environments()
    env = [n for n, e in declared.items() if not e.get("tokenUrl")][0]
    flows.ensure_state(w, "CONNECTED", env=env, fresh=True)
    s.cleanups.append(lambda: flows.to_startable(w))
    if "without accessToken" in context.step.name:
        data = flows.credential("dome-credentials")
        del data["accessToken"]
        # cleanups run in reverse: the full secret is back before the deactivation
        s.cleanups.append(lambda: flows.give_secret(w, "dome-credentials"))
        api.write_secret("dome-credentials", data)
        w.tainted = True


@given(r'DOME rejects the create for "([\w-]+)" with a reason of (\d+) characters')
def long_reason(context, name, n):
    context.world.dome.add("create", status=400, sid=context.s.sid(name), reason="r" * int(n))


@then(r"the failureReason is cut at (\d+) characters of DOME's reason")
def cut(context, n):
    reason = context.s.r.json["failureReason"]
    assert "400" in reason and "r" * int(n) in reason and "r" * (int(n) + 1) not in reason, f"{len(reason)}"


@given(r'DOME answers 404 to the (change|retire) of "([\w-]+)"')
def gone_404(context, op, name):
    context.world.dome.add(op, status=404, sid=context.s.sid(name))


@then(r'the failureReason is "(.+)"')
def reason_is(context, text):
    assert context.s.r.json["failureReason"] == text, repr(context.s.r)


@step(r"fm deactivates the onboarding and it ends (DEACTIVATED|CONNECTED)")
def deactivate_ends(context, target):
    r = flows.deactivate()
    assert r.json["state"] == target, repr(r)


# -- search ------------------------------------------------------------------
@given(r"DOME holds these offerings")
def holds(context):
    context.world.dome.only(json.loads(fill(context, context.text)))


@given(r"DOME answers every search with status (\d{3})")
def search_status(context, status):
    context.world.dome.add("search", status=int(status))


@given(r"DOME answers the first search attempt with status (\d{3})")
def search_first(context, status):
    context.world.dome.add("search", status=int(status), times=1)


@given(r"DOME answers a search with (a body that is not an array|a body larger than 5 MB|one item and no X-Total-Count header)")
def search_raw(context, kind):
    if kind == "a body that is not an array":
        raw = b'{"items": []}'
    elif kind == "a body larger than 5 MB":
        raw = json.dumps([{"id": "po-big", "name": "Big", "description": "d" * 5_300_000}]).encode()
    else:
        raw = b'[{"id": "po-one", "name": "One"}]'
    context.world.dome.add("search", raw=raw)


@given(r"every connection to DOME is reset")
def reset_connection(context):
    w, s = context.world, context.s
    w.wm_dome.reset_connections()
    s.data["count"] = w.wm_dome.count()


@then(r"DOME was tried (\d+) times?")
def tried(context, n):
    time.sleep(1)
    calls = context.world.dome.journal.since(context.s.mark, "search")
    assert len(calls) == int(n), f"{len(calls)} attempts"


@then(r"DOME's connection was tried 2 times")
def tried_reset(context):
    n = context.world.wm_dome.count() - context.s.data["count"]
    context.s.data["reset_calls"] = 2
    assert n == 2, f"{n} attempts"


@then(r"the DOME query has the parameters")
def query_has(context):
    calls = context.world.dome.journal.since(context.s.mark, "search")
    assert len(calls) == 1, calls
    query = calls[0]["query"]
    for row in context.table:
        assert query.get(row["name"]) == [row["value"]], f"{row['name']}: {query}"


@then(r"the result ids are (.*)")
def ids_are(context, ids):
    got = [o["id"] for o in context.s.r.json["offerings"]]
    assert got == [i.strip() for i in ids.split(",")], repr(context.s.r)


@then(r'the hrefs are built from the environment base URL, not copied from DOME')
def hrefs(context):
    base = flows.environments()["sandbox"]["baseUrl"].rstrip("/")
    for o in context.s.r.json["offerings"]:
        assert o["href"].startswith(base) and o["id"] in o["href"] and "evil.example" not in o["href"], o


@then(r"the correlationId of the problem is the trace id that was sent")
def correlation(context):
    assert context.s.r.json.get("correlationId") == context.s.r.trace, repr(context.s.r)


@then(r"DOME got the same trace id in traceparent")
def passed_on(context):
    calls = context.world.dome.journal.since(context.s.mark, "search")
    assert calls and context.s.r.trace in calls[0]["headers"].get("traceparent", ""), calls


@then(r"the Schema Manager got the same trace id in traceparent")
def passed_schema(context):
    calls = [e for e in context.world.schemas.journal if context.s.r.trace in e["headers"].get("traceparent", "")]
    assert calls, "no Schema Manager call with the trace id"


# -- limits ------------------------------------------------------------------
def email(length):
    """A valid address of this length: local part of 64, domain labels below 64."""
    return "a" * 64 + "@" + "b" * 62 + "." + "c" * 62 + "." + "d" * (length - 65 - 126 - 3) + ".ex"


BASE_OFFER = {"aiServiceId": "{sid:lim}", "aiServiceVersion": "1.0",
              "description": {"name": "n", "description": "d"}}


@when(r"the over-limit request \"(.+)\" is sent")
def over_limit(context, case):
    offer = lambda **kw: dict(BASE_OFFER, aiServiceId=context.s.sid("lim"), **kw)
    profile = dict(flows.PROFILE, environment="sandbox")
    search = lambda body: ("POST", "/searches", "qma", body)
    onboard = lambda **kw: ("POST", "/onboarding", "fm", dict(profile, **kw))
    pub = lambda body: ("POST", "/offerings", "publisher", body)
    corr = lambda **kw: ("POST", "/onboarding/correction", "fm", dict({"message": "m"}, **kw))
    cases = {
        "21 filters": search({"filters": {f"f{i}": "v" for i in range(21)}}),
        "filter value of 501": search({"filters": {"category": "v" * 501}}),
        "page times size over 10000": search({"page": 101, "size": 100}),
        "101 description properties": pub(offer(description=dict({f"p{i}": "v" for i in range(99)}, name="n",
                                                                 description="d"))),
        "description over 64 KB": pub(offer(description={"name": "n", "description": "d" * 66_000})),
        "empty aiServiceVersion": pub(offer(aiServiceVersion="")),
        "aiServiceVersion of 51": pub(offer(aiServiceVersion="1" * 51)),
        "21 documentRefs": corr(documentRefs=["d"] * 21),
        "documentRef of 2001": corr(documentRefs=["d" * 2001]),
        "contactEmail of 255": onboard(contactEmail=email(255)),
        "website of 2001": onboard(website="https://example.org/" + "w" * 1981),
        "description of 4001": onboard(description="d" * 4001),
        "domeReference of 201": ("POST", "/onboarding/decision", "fm",
                                 {"decision": "APPROVED", "domeReference": "r" * 201}),
        "note of 2001": ("POST", "/onboarding/decision", "fm", {"decision": "APPROVED", "note": "n" * 2001}),
    }
    method, path, user, body = cases[case]
    context.s.data["snapshot"] = flows.onboarding().json
    context.s.mark = context.world.dome.journal.mark()
    context.s.r = call(method, path, user=user, body=body, if_match=flows.onb_etag())


# -- health and audit ----------------------------------------------------------
@when(r'the management endpoint "(\S+)" is read without a token')
def management(context, path):
    context.s.data["health"] = requests.get(config.MANAGEMENT_URL + path, timeout=10)


@then(r"it answers 200(?: with status UP)?")
def health_up(context):
    r = context.s.data["health"]
    assert r.status_code == 200, f"{r.status_code} {r.text[:300]}"
    if "status UP" in context.step.name:
        assert r.json()["status"] == "UP", r.text


@then(r"there is one audit entry for the last request with user (\S+), action (\w+) and result (\w+)")
def audit_last(context, user, action, result):
    from then import one_entry
    one_entry(context, context.s.data["sent"], context.s.r, action, result, user)


@then(r"there is no audit entry for the last request")
def audit_none(context):
    time.sleep(2)
    found = [e for e in api.audit_entries(context.s.data["sent"]) if e.get("correlationId") == context.s.r.trace]
    assert not found, found


# -- store down --------------------------------------------------------------
@when(r'(fm|qma|publisher|anonymous) sends (GET|POST) "([^"]+)" to the backend without its store')
def store_down(context, user, method, path):
    body = json.loads(context.text) if context.text else None
    context.s.r = call(method, path, user=who(user), body=body, base=config.STORE_DOWN_API_URL, timeout=60)


# -- versions, collections and first results ----------------------------------
@then(r"the version went up")
def went_up(context):
    assert context.s.r.json["version"] > context.s.data["snapshot"]["version"], repr(context.s.r)


@step(r"fm keeps the current version")
def keep(context):
    context.s.data["kept"] = flows.onb_etag()


@when(r"fm decides APPROVED with the kept version")
def decide_kept(context):
    context.s.r = call("POST", "/onboarding/decision", body={"decision": "APPROVED"}, if_match=context.s.data["kept"])


@then(r"the answer is an object with items that name sandbox and notoken")
def items(context):
    body = context.s.r.json
    assert isinstance(body, dict) and {"sandbox", "notoken"} <= {i["name"] for i in body["items"]}, repr(context.s.r)


@then(r"no result has providerContacts")
def no_contacts(context):
    assert all(not o.get("providerContacts") for o in context.s.r.json["offerings"]), repr(context.s.r)


@then(r'the first result field "(\w+)" is (.+)')
def first_field(context, name, value):
    assert context.s.r.status == 200 and context.s.r.json["offerings"][0][name] == json.loads(value), repr(context.s.r)
