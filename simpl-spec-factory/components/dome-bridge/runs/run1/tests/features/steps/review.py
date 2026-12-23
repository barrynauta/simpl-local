"""Steps of the own scenarios added after the suite review."""
import json
import time

from behave import given, when, then, step, use_step_matcher

import config
import api
import flows
from api import call
from common import assert_problem, dome_calls, start_deactivating
from then import end_entry

use_step_matcher("re")


def begin(context):
    s = context.s
    s.data["snapshot"] = flows.onboarding().json
    s.mark = context.world.dome.journal.mark()
    s.data["sent"] = time.time()


# -- Accept header (D42) -------------------------------------------------------
@when(r'the GA AI services publish "([\w-]+)" with Accept image/png')
def publish_png(context, name):
    sid = context.s.data["sid"] = context.s.sid(name)
    api.token(config.USERS["publisher"])
    begin(context)
    context.s.r = call("POST", "/offerings", user="publisher", headers={"Accept": "image/png"},
                       body={"aiServiceId": sid, "aiServiceVersion": "1.0", "description": flows.description(sid)})


@when(r"fm deactivates with Accept image/png")
def deactivate_png(context):
    tag = flows.onb_etag()
    begin(context)
    context.s.r = call("POST", "/onboarding/deactivation", if_match=tag, headers={"Accept": "image/png"})


@when(r"fm (lists the environments|creates the discovery configuration) with (no Accept header|Accept \*/\*)")
def any_accept(context, what, accept):
    headers = {"Accept": None if accept.startswith("no") else "*/*"}  # None removes the header
    if what.startswith("lists"):
        context.s.r = call("GET", "/domeEnvironments", headers=headers)
    else:
        context.s.r = call("PUT", "/discoveryConfiguration", body={"environment": "sandbox"}, headers=headers)


# -- orders while DEACTIVATING (D21, D23) --------------------------------------
@step(r"a slow withdrawal keeps the onboarding DEACTIVATING")
def keep_deactivating(context):
    start_deactivating(context)


@when(r'the GA AI services repeat the publication of "(svc-\d+)" while deactivating')
def repeat_publish(context, name):
    begin(context)
    context.s.r = flows.publish(context.s.sid(name))


@then(r'the answer is 200 with the record of "(svc-\d+)" and DOME got no write for it')
def the_record(context, name):
    r, sid = context.s.r, context.s.sid(name)
    assert r.status == 200 and r.json["aiServiceId"] == sid and r.json["aiServiceVersion"] == "1.0", repr(r)
    assert not dome_calls(context, ("create", "change"), sid, wait=1)


@when(r'the GA AI services withdraw "(svc-\d+)" while deactivating')
def withdraw_deactivating(context, name):
    context.s.data["sid"] = context.s.sid(name)
    begin(context)
    context.s.r = flows.withdraw(context.s.data["sid"])


@then(r"the withdrawal is taken, or the record is already WITHDRAWING")
def withdrawal_taken(context):
    r, sid = context.s.r, context.s.data["sid"]
    if r.status == 202:
        assert r.json["state"] == "WITHDRAWING", repr(r)
    else:
        assert_problem(r, 409, "invalidState")
        now = flows.offering_state(sid)
        assert now == "WITHDRAWING", f"409 invalidState while the record reads {now}"


# -- secrets -------------------------------------------------------------------
@when(r"fm connects with a secret name of 63 characters")
def long_secret(context):
    name = ("s" + flows.RUN + "x" * 63)[:63]
    flows.give_secret(context.world, name)
    context.world.tainted = True
    context.s.r = call("PUT", "/onboarding/publicationConnection", body={"credentialsSecretRef": name},
                       if_match=flows.onb_etag())


@given(r"OpenBao does not answer")
def bao_paused(context):
    cid = api.sh(f"docker compose -p {config.COMPOSE_PROJECT} ps -q openbao").split()[0]
    api.bao_token()

    def restore():
        api.sh(f"docker unpause {cid}", check=False)
        flows.wait_until(lambda: api.bao("GET", "data", "dome-credentials").status_code in (200, 404), 30,
                         "OpenBao to answer again")
    context.s.cleanups.append(restore)  # pause, not stop: dev mode loses its data on a restart
    api.sh(f"docker pause {cid}")


@when(r"fm connects with the secret dome-credentials")
def connect_now(context):
    begin(context)
    context.s.r = call("PUT", "/onboarding/publicationConnection",
                       body={"credentialsSecretRef": "dome-credentials"}, if_match=flows.onb_etag())


# -- ids, mapping, DOME content ------------------------------------------------
@when(r'the GA AI services publish the id with the characters "\. _ ~"')
def publish_odd(context):
    sid = context.s.data["sid"] = context.s.sid("svc.a_b~c")
    context.s.r = flows.publish(sid)


@then(r'the record with the characters "\. _ ~" reaches PUBLISHED and names its id')
def odd_published(context):
    sid = context.s.data["sid"]
    r = flows.wait_offering(sid, "PUBLISHED")
    assert r.json["aiServiceId"] == sid, repr(r)


@then(r'the DOME offering of "([\w-]+)" has provider "(.+)"')
def has_provider(context, name, value):
    items = context.world.dome.live(context.s.sid(name))
    assert len(items) == 1 and items[0].get("provider") == value, items


@then(r'the DOME offering of "(svc-\d+)" has name "(.+)" and description "(.+)"')
def changed(context, name, title, text):
    items = context.world.dome.live(context.s.sid(name))
    assert len(items) == 1 and (items[0]["name"], items[0]["description"]) == (title, text), items


@then(r'every change of "(svc-\d+)" kept the external reference')
def kept_reference(context, name):
    sid = context.s.sid(name)
    want = f"{config.DATA_SPACE_ID}:{sid}"
    patches = context.world.dome.journal.since(0, "change", sid)
    assert patches, "no patch"
    assert all(c["body"].get(config.EXT_REF, want) == want for c in patches), [c["body"] for c in patches]
    assert [o.get(config.EXT_REF) for o in context.world.dome.live(sid)] == [want]


@when(r'DOME holds two offerings for "(svc-\d+)" when the first create fails')
def two_found(context, name):
    w, s = context.world, context.s
    sid = s.data["sid"] = s.sid(name)
    s.mark = w.dome.journal.mark()
    w.dome.add("create", status=503, delay=2, times=1, sid=sid)
    flows.expect(flows.publish(sid), 202, "publish")
    flows.await_call(w, s.mark, "create", sid)
    s.data["newest"] = f"po-new-{sid}"
    with w.dome.lock:
        for oid, stamp in ((s.data["newest"], "2026-12-02T00:00:00Z"), (f"po-old-{sid}", "2026-12-01T00:00:00Z")):
            w.dome.offerings[oid] = {"id": oid, "name": "found", "lifecycleStatus": "Active", "lastUpdate": stamp,
                                     config.EXT_REF: f"{config.DATA_SPACE_ID}:{sid}"}

    def remove():
        for oid in (s.data["newest"], f"po-old-{sid}"):
            w.dome.offerings.pop(oid, None)
    s.cleanups.append(remove)


@then(r'the record of "(svc-\d+)" is PUBLISHED with the offering updated last')
def newest(context, name):
    r = flows.wait_offering(context.s.sid(name), "PUBLISHED", config.LOOKUP_BOUND)
    assert r.json["domeOfferingId"] == context.s.data["newest"], repr(r)


@given(r'DOME rejects the create for "([\w-]+)" with a reason that holds control characters')
def control_reason(context, name):
    context.world.dome.add("create", status=400, sid=context.s.sid(name),
                           reason="price\x01\x07model\x1b\r\nmissing")


@then(r"the failureReason has no control character")
def no_control(context):
    reason = context.s.r.json["failureReason"]
    assert "price" in reason and "missing" in reason, repr(reason)
    assert not [c for c in reason if ord(c) < 32 or ord(c) == 127], repr(reason)


@then(r'DOME got one change and no create for "(svc-\d+)", and attempts is 1')
def one_patch(context, name):
    sid = context.s.sid(name)
    time.sleep(config.RETRY_DELAYS[0] + 1)
    assert len(dome_calls(context, "change", sid)) == 1 and not dome_calls(context, "create", sid)
    r = flows.offering(sid)
    assert r.json.get("attempts") == 1, repr(r)


@then(r'the withdrawal of "(svc-\d+)" ends with a success audit entry')
def withdraw_audit(context, name):
    end_entry(context, context.s.data["sent"], "withdrawOffering", context.s.sid(name), "success")


@then(r"the first result has exactly the properties (.+)")
def properties(context, value):
    got = context.s.r.json["offerings"][0].get("properties")
    assert got == json.loads(value), repr(context.s.r)


@when(r"qma searches (\d+) times and every search answers 502")
def many_searches(context, n):
    for _ in range(int(n)):
        assert_problem(call("POST", "/searches", user="qma", body={"text": "x"}), 502, "domeError")


# -- limits --------------------------------------------------------------------
@when(r'the at-limit request "(.+)" is sent')
def at_limit(context, case):
    sid = context.s.sid("lim")
    offer = lambda **kw: dict({"aiServiceId": sid, "aiServiceVersion": "1.0",
                               "description": {"name": "n", "description": "d"}}, **kw)
    search = lambda body: ("POST", "/searches", "qma", body, 200)
    onboard = lambda **kw: ("POST", "/onboarding", "fm", dict(flows.PROFILE, environment="sandbox") | kw, 201)
    pub = lambda body: ("POST", "/offerings", "publisher", body, 202)
    corr = lambda **kw: ("POST", "/onboarding/correction", "fm", dict({"message": "m"}, **kw), 200)
    decision = lambda **kw: ("POST", "/onboarding/decision", "fm", dict({"decision": "APPROVED"}, **kw), 200)
    from own import email
    cases = {
        "20 filters": search({"filters": {f"f{i}": "v" for i in range(20)}}),
        "filter value of 500": search({"filters": {"category": "v" * 500}}),
        "text of 500": search({"text": "t" * 500}),
        "100 description properties": pub(offer(description=dict({f"p{i}": "v" for i in range(98)}, name="n",
                                                                 description="d"))),
        "description of 60 KB": pub(offer(description={"name": "n", "description": "d" * 60_000})),
        "aiServiceVersion of 50": pub(offer(aiServiceVersion="1" * 50)),
        "aiServiceId of 200": pub(offer(aiServiceId=(sid + "a" * 200)[:200])),
        "20 documentRefs": corr(documentRefs=["d"] * 20),
        "documentRef of 2000": corr(documentRefs=["d" * 2000]),
        "message of 4000": corr(message="m" * 4000),
        "displayName of 200": onboard(displayName="n" * 200),
        "contactEmail of 254": onboard(contactEmail=email(254)),
        "website of 2000": onboard(website="https://example.org/" + "w" * 1980),
        "description of 4000": onboard(description="d" * 4000),
        "domeReference of 200": decision(domeReference="r" * 200),
        "note of 2000": decision(note="n" * 2000),
    }
    method, path, user, body, expected = cases[case]
    if path == "/offerings":
        context.s.names["lim-sent"] = body["aiServiceId"]
    context.s.data["expected"] = expected
    context.s.r = call(method, path, user=user, body=body,
                       if_match=flows.onb_etag() if path.startswith("/onboarding/") else None)


@then(r"the request is accepted")
def accepted(context):
    assert context.s.r.status == context.s.data["expected"], repr(context.s.r)
