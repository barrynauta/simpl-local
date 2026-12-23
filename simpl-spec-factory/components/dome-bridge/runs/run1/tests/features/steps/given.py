"""GIVEN steps of the specified scenarios."""
import re
import time

from behave import given, step, use_step_matcher

import config
import api
import flows
from api import call
from common import dome_calls, start_deactivating

use_step_matcher("re")


# -- callers -----------------------------------------------------------------
@step(r"I am authenticated with the Federation Manager role(?: only)?")
def as_fm(context):
    context.s.actor = "fm"


@step(r"I am authenticated without the Federation Manager role")
def not_fm(context):
    context.s.actor = "norole"


@step(r"I send no bearer token")
def anonymous(context):
    context.s.actor = "anonymous"


@step(r"(?:I call with the Query Mapper Adapter service account|the Query Mapper Adapter calls with its service account)")
def as_qma(context):
    context.s.actor = "qma"


@step(r"I call with a user token of a Federation Manager")
def as_fm_token(context):
    context.s.actor = "fm"


@step(r"I call with the service account of the GA AI services")
def as_publisher(context):
    context.s.actor = "publisher"


@step(r"(?:each caller has the role the operation needs|the changing operations are.*|the operations with a request body are.*|the operations of the Bridge are.*)")
def nothing(context):
    pass


# -- deployment --------------------------------------------------------------
@step(r"the deployment declares the DOME environment (\S+)")
def declares(context, name):
    declared = flows.environments()
    if name == "production":
        assert len(declared) >= 2, f"no second environment declared: {declared}"
    else:
        assert name in declared, f"{name} not declared: {declared}"


@step(r"the deployment declares no DOME environment")
def declares_none(context):
    assert not flows.environments(), "the deployment of this stack declares environments"


@step(r"no DOME environment named (\S+) is declared")
def not_declared(context, name):
    assert name not in flows.environments()


@step(r"the deployment sets no quick-search attributes")
def default_quick(context):
    pass


def set_quick_search(context, values):
    if not config.QUICK_SEARCH_CMD:
        context.scenario.skip("no command to restart the Bridge with other quick-search attributes (STACK_SCRIPT)")
        return

    def run(v):
        api.sh(config.QUICK_SEARCH_CMD.format(values=",".join(v)))
        api.wait_ready()
    def started():
        return api.sh(f"docker inspect -f '{{{{.Id}}}} {{{{.State.StartedAt}}}}' {api.bridge_container()}")

    try:
        before = started()
        run(values)
        if started() == before:  # e.g. a script that exits 0 on a command it does not know
            context.scenario.skip("not verified: the quick-search command did not restart the Bridge (E8 names none)")
            return
    except RuntimeError as exc:
        context.scenario.skip(f"not verified: the stack has no quick-search command (E8 names none): {exc}")
        return
    context.s.cleanups.append(lambda: run(config.QUICK_DEFAULT))


@step(r"the deployment sets the quick-search attributes name and productSpecification.name")
def two_quick(context):
    set_quick_search(context, ["name", "productSpecification.name"])


# -- discovery ---------------------------------------------------------------
@given(r"no discovery configuration exists")
def no_discovery(context):
    flows.remove_discovery()


@step(r"the discovery configuration(?: for sandbox)? has version (\d+)")
def discovery_version(context, n):
    flows.discovery_with_version(int(n))
    context.s.data["discovery"] = flows.discovery().json


@step(r"a discovery configuration exists")
def discovery_exists(context):
    flows.enable_discovery()
    context.s.data["discovery"] = flows.discovery().json


@given(r"discovery is enabled(?: with environment sandbox| for sandbox)?")
def discovery_enabled(context):
    flows.enable_discovery()
    context.s.data["discovery"] = flows.discovery().json


@step(r"discovery is enabled with the default quick-search attributes")
def discovery_default(context):
    flows.enable_discovery()
    assert flows.discovery().json.get("quickSearchAttributes") == config.QUICK_DEFAULT


@step(r"the discovery configuration was removed")
def was_removed(context):
    flows.enable_discovery()
    flows.remove_discovery()


@step(r"two Federation Managers both read the configuration at version 2")
def two_readers(context):
    flows.discovery_with_version(2)
    a, b = flows.discovery(), flows.discovery()
    assert a.headers.get("ETag") == b.headers.get("ETag") == '"2"'


# -- Schema Manager ----------------------------------------------------------
@step(r"the Schema Manager cannot provide the DOME (search|publication) schema")
def schema_fails(context, kind):
    if kind == "search":
        flows.remove_discovery()
    context.world.schemas.fail = True


def forget_schemas(context):
    """E7: no schema in the Schema Manager, then only the Bridge restarts."""
    w, s = context.world, context.s
    stored = dict(w.schemas.schemas)
    w.schemas.schemas = {}
    w.schemas.fail = True

    def restore():
        w.schemas.fail = False
        w.schemas.schemas.update(stored)
    s.cleanups.append(restore)
    api.restart_bridge()
    s.data["forgot"] = True


@step(r"the Bridge holds no DOME search schema in memory")
def search_forget(context):
    pass  # reached by the next step: no schema in the Schema Manager, then a Bridge restart


@step(r"the Schema Manager cannot provide it")
def cannot_provide_it(context):
    if not context.s.data.get("forgot"):
        forget_schemas(context)


@step(r"the DOME publication schema is not in memory")
def publication_forget(context):
    flows.ensure_state(context.world, "CONNECTED")
    if "svc-1" in context.s.names:
        flows.published(context.world, context.s.sid("svc-1"))
    forget_schemas(context)


@step(r"the DOME search schema has the fields name, description and category")
def search_fields(context):
    loaded = context.world.schemas.schemas.get("DOME_SEARCH")
    if loaded:
        assert [f["name"] for f in loaded["fields"]] == ["name", "description", "category"], loaded


@step(r"the DOME publication schema requires the field provider")
def requires_provider(context):
    w, s = context.world, context.s
    flows.ensure_state(w, "CONNECTED")
    if "svc-1" in s.names:
        flows.published(w, s.sid("svc-1"))
    fields = [{"name": n, "type": "string"} for n in ("name", "description", "provider")]
    w.schemas.override["DOME_PUBLICATION"] = {"type": "DOME_PUBLICATION", "version": "1.1", "fields": fields}

    def restore():
        w.schemas.override = {}
        api.restart_bridge()
    s.cleanups.append(restore)
    api.restart_bridge()


# -- DOME behaviour and content ----------------------------------------------
@step(r"DOME holds the offering Translation AI(?: with the provider contact point support@translation-ai.example)?")
def holds_translation(context):
    context.world.dome.reset_catalogue()


@step(r"DOME holds the offering Translation AI in category AI and the offering Weather Feed in category Data")
def holds_two(context):
    context.world.dome.reset_catalogue()


@step(r"DOME holds 25 offerings that match translation")
def holds_25(context):
    context.world.dome.reset_catalogue([
        {"id": f"po-many-{i:02d}", "name": f"Translation item {i:02d}", "description": "Made-up service",
         "lifecycleStatus": "Active"} for i in range(25)])


@step(r"a search for translation returned the offering Translation AI")
def searched(context):
    flows.enable_discovery()
    r = call("POST", "/searches", user="qma", body={"text": "translation"})
    assert r.status == 200 and "Translation AI" in [o["name"] for o in r.json["offerings"]], repr(r)


@step(r"DOME has since removed Translation AI")
def removed(context):
    context.world.dome.reset_catalogue([])


@step(r"DOME does not answer within 5 seconds")
def slow(context):
    context.world.dome.add("search", delay=8)


@step(r"DOME answers 500 with a body that contains the text internal-detail")
def five_hundred(context):
    context.world.dome.add("search", status=500, body={"code": "500", "reason": "internal-detail"})


def failing_search(context):
    r = call("POST", "/searches", user="qma", body={"text": "translation"})
    assert r.status in (502, 503), f"setup: search should fail: {r!r}"


def open_attempts(context, attempts):
    """Searches until DOME got this many attempts, all answered 500."""
    w = context.world
    fault = w.dome.add("search", status=500, times=attempts)
    while fault.used < attempts:
        before = fault.used
        failing_search(context)
        assert fault.used > before, f"setup: no attempt reached DOME after {before} failures"
    return fault


def clean_circuit(context):
    flows.enable_discovery()
    for _ in range(10):
        r = call("POST", "/searches", user="qma", body={"text": "translation"})
        assert r.status == 200, f"setup: search should succeed: {r!r}"


@step(r"the last (\d) call attempts to DOME each answered 500")
def last_attempts(context, n):
    clean_circuit(context)
    open_attempts(context, int(n))
    context.world.dome.faults = []
    context.s.data["reset_calls"] = 0
    context.world.circuit_failures = 5


@step(r"4 call attempts to DOME answered 500, then 1 succeeded, then 4 more answered 500")
def four_one_four(context):
    clean_circuit(context)
    open_attempts(context, 4)
    r = call("POST", "/searches", user="qma", body={"text": "translation"})
    assert r.status == 200, f"setup: the fifth attempt should succeed: {r!r}"
    open_attempts(context, 4)
    context.world.dome.faults = []
    context.world.circuit_failures = 4


@step(r"the circuit opened after 5 failed call attempts")
def circuit_open(context):
    clean_circuit(context)
    open_attempts(context, 5)
    context.world.dome.faults = []
    r = call("POST", "/searches", user="qma", body={"text": "translation"})
    assert r.status == 503, f"setup: the circuit should be open: {r!r}"


@step(r"30 seconds have passed since it opened")
def wait_open(context):
    time.sleep(config.CIRCUIT_OPEN + 1)


@step(r"DOME answers again")
def answers_again(context):
    context.world.dome.faults = []


# -- onboarding --------------------------------------------------------------
@step(r"(?:the data space has no onboarding(?: into DOME and no DOME credentials)?)")
def no_onboarding(context):
    assert flows.onboarding().status == 404, \
        "precondition: this scenario needs a clean stack with no onboarding (E5)"


@step(r"the onboarding has state (REQUESTED|CLARIFICATION_REQUESTED|APPROVED|REJECTED|WITHDRAWN|CONNECTED|DEACTIVATED)")
def onboarding_state(context, target):
    context.s.data["touched_onboarding"] = True
    flows.ensure_state(context.world, target)


@step(r"the onboarding has state (REQUESTED|CLARIFICATION_REQUESTED|APPROVED|CONNECTED) and version (\d+)")
def onboarding_state_version(context, target, n):
    context.s.data["touched_onboarding"] = True
    flows.ensure_state(context.world, target, fresh=True)
    context.s.declared_version = int(n)


@step(r"the onboarding has state DEACTIVATING")
def onboarding_deactivating(context):
    flows.ensure_state(context.world, "CONNECTED")
    context.s.deactivating = True


@step(r"the onboarding has state CONNECTED with the secret dome-credentials")
def connected_with(context):
    flows.ensure_state(context.world, "CONNECTED", fresh=True)


@step(r"the onboarding has state CONNECTED with a deactivationFailure that names (svc-\d+)")
def connected_failed(context, name):
    w, s = context.world, context.s
    flows.ensure_state(w, "CONNECTED", fresh=True)
    sid = s.sid(name)
    flows.published(w, sid)
    w.dome.add("retire", status=400, sid=sid)
    r = flows.deactivate()
    assert r.json["state"] == "CONNECTED" and sid in r.json["deactivationFailure"]["remainingOfferings"], repr(r)
    w.dome.faults = []


@step(r"the environment of the onboarding declares a token endpoint")
def with_token_endpoint(context):
    env = flows.onboarding().json["environment"]
    assert flows.environments()[env].get("tokenUrl"), f"environment {env} has no token endpoint"


@step(r"the environment of the onboarding declares no token endpoint")
def without_token_endpoint(context):
    declared = flows.environments()
    none = [n for n, e in declared.items() if not e.get("tokenUrl")]
    assert none, f"no environment without token endpoint: {declared}"
    flows.ensure_state(context.world, "APPROVED", env=none[0])
    context.s.cleanups.append(lambda: flows.to_startable(context.world))


@step(r"the secret (\S+) holds a credential that DOME accepts")
def secret_ok(context, name):
    flows.give_secret(context.world, name)
    context.s.secrets.add(name)


@step(r"the secret (\S+) holds a credential that DOME refuses")
def secret_refused(context, name):
    data = flows.give_secret(context.world, name)
    context.world.dome.refused.add(data["clientId"])
    context.s.secrets.add(name)


@step(r"the secret dome-credentials holds the value s3cr3t-value")
def secret_value(context):
    flows.ensure_state(context.world, "APPROVED")
    flows.give_secret(context.world, "dome-credentials", clientSecret="s3cr3t-value")
    context.s.secrets.add("dome-credentials")


@step(r"the secret dome-credentials exists")
def secret_exists(context):
    flows.give_secret(context.world, "dome-credentials")
    context.s.secrets.add("dome-credentials")


@step(r"no secret named missing-secret exists")
def no_secret(context):
    api.delete_secret("missing-secret")


@step(r"the DOME token endpoint does not answer")
def token_slow(context):
    context.world.dome.add("token", delay=8, status=503)


@step(r"the DOME token endpoint answers 500")
def token_500(context):
    context.world.dome.add("token", status=500)


@step(r"a change of displayName to Energy Data Space EU is pending")
def change_pending(context):
    w = context.world
    if flows.state() == "DEACTIVATED":
        flows.ensure_state(w, "CONNECTED", fresh=True)
        flows.pend_profile_change()
        flows.deactivate()
        assert flows.state() == "DEACTIVATED"
    else:
        r = flows.onboarding()
        if (r.json.get("profileChange") or {}).get("state") != "PENDING":
            flows.pend_profile_change()


@step(r"no profile change is pending")
def none_pending(context):
    assert (flows.onboarding().json.get("profileChange") or {}).get("state") != "PENDING"


@step(r"I withdrew the request")
def withdrew(context):
    flows.expect(call("POST", "/onboarding/withdrawal", if_match=flows.onb_etag()), 200, "withdraw")


@step(r"no offering is live and none is in work")
def none_live(context):
    flows.ensure_state(context.world, "CONNECTED", fresh=True)


@step(r"the Bridge is not allowed to delete the secret")
def protected(context):
    w, s = context.world, context.s
    name = f"protected-{flows.RUN}-{s.number}"
    flows.ensure_state(w, "CONNECTED", fresh=True, secret=name)
    w.tainted = True
    s.data["secret"] = name
    s.cleanups.append(lambda: flows.to_startable(w))


@step(r"the data space was deactivated")
def was_deactivated(context):
    w, s = context.world, context.s
    flows.ensure_state(w, "CONNECTED")
    flows.published(w, s.sid("svc-1"))
    flows.deactivate()
    assert flows.state() == "DEACTIVATED"


# -- offering records --------------------------------------------------------
@step(r"the AI services (svc-\d+) and (svc-\d+) are published")
def two_published(context, a, b):
    flows.ensure_state(context.world, "CONNECTED")
    for name in (a, b):
        flows.published(context.world, context.s.sid(name))


@step(r"(svc-\d+)(?: version (\d+\.\d+))?( later)? has state (PUBLISHING|PUBLISHED|ALIGNING|WITHDRAWING|WITHDRAWN|FAILED)(?: with (.+))?")
def record_state(context, name, version, later, target, extra):
    sid = context.s.sid(name)
    context.s.data["sid"] = sid
    extra = extra or ""
    if context.step.step_type == "then" or later:
        r = flows.wait_offering(sid, target, flows.deactivation_bound())
        if "no domeOfferingId" in extra:
            assert not r.json.get("domeOfferingId"), repr(r)
        elif "domeOfferingId" in extra:
            assert r.json.get("domeOfferingId"), repr(r)
        if "failureReason" in extra:
            assert r.json.get("failureReason"), repr(r)
        return
    m = re.search(r"aiServiceVersion (\d+\.\d+)", extra)
    version = m.group(1) if m else (version or "1.0")
    with_id = "no domeOfferingId" not in extra if target == "FAILED" else None
    context.s.holds[name] = flows.make_record(context.world, sid, target, with_id=with_id, version=version)


@step(r"(svc-\d+) has a record with version (\d+\.\d+) in state PUBLISHED")
def record_in_state(context, name, version):
    flows.make_record(context.world, context.s.sid(name), "PUBLISHED", version=version)


@step(r"(svc-\d+)(?: version (\d+\.\d+))? has state FAILED with (a|no) domeOfferingId")
def record_failed(context, name, version, has):
    sid = context.s.sid(name)
    flows.make_record(context.world, sid, "FAILED", with_id=(has == "a"), version=version or "1.0")
    context.s.data["sid"] = sid


@step(r"(svc-\d+) version (\d+\.\d+) was already requested")
def already_requested(context, name, version):
    flows.make_record(context.world, context.s.sid(name), "PUBLISHED", version=version)


@step(r"its record has state PUBLISHED")
def record_is_published(context):
    sid = context.s.sid("svc-1")
    assert flows.offering_state(sid) == "PUBLISHED"


@step(r"no (?:record|offering) exists for (svc-\d+)")
def no_record(context, a):
    flows.ensure_state(context.world, "CONNECTED")
    r = flows.offering(context.s.sid(a))
    assert r.status == 404, repr(r)


@step(r"(svc-\d+) was published and then withdrawn")
def published_withdrawn(context, name):
    flows.make_record(context.world, context.s.sid(name), "WITHDRAWN")


@step(r"it is published again, DOME creates the new offering and the answer times out")
def publish_again_timeout(context):
    sid = context.s.sid("svc-1")
    context.world.dome.add("create", hang_after_store=True, times=1, sid=sid)


@step(r"DOME accepts (?:the offering|the change|every withdrawal|the withdrawal)(?: and later (?:its|the) withdrawal)?")
def accepts(context):
    pass


@step(r"DOME refuses the withdrawal of (svc-\d+)")
def refuse_withdrawal(context, name):
    context.world.dome.add("retire", status=400, sid=context.s.sid(name), reason="not allowed")


@step(r"DOME now accepts the withdrawal")
def now_accepts(context):
    context.world.dome.faults = []


@step(r"DOME rejects the offering")
def reject_held(context):
    hold = context.s.holds.get("svc-1")
    assert hold is not None, "no publication is held"
    hold.status = 400


@step(r"DOME rejects the withdrawal with the reason not allowed")
def reject_withdrawal(context):
    context.world.dome.add("retire", status=400, sid=context.s.sid("svc-1"), reason="not allowed")


@step(r"DOME answers 503 to every attempt to look the offering up")
def lookups_503(context):
    context.world.dome.add("lookup", status=503)


@step(r"DOME answers 503 to every attempt to create the offering for (svc-\d+)")
def creates_503(context, name):
    flows.ensure_state(context.world, "CONNECTED")
    context.world.dome.add("create", status=503, sid=context.s.sid(name))


@step(r"DOME answers 400 to the create for (svc-\d+) with the reason category missing")
def create_400(context, name):
    context.world.dome.add("create", status=400, sid=context.s.sid(name), reason="category missing")


@step(r"DOME created the offering for (svc-\d+) but the answer timed out")
def created_timeout(context, name):
    context.world.dome.add("create", hang_after_store=True, times=1, sid=context.s.sid(name))


@step(r"DOME answers 429 to the first attempt to create the offering for (svc-\d+) and accepts the first retry")
def first_429(context, name):
    context.world.dome.add("create", status=429, times=1, sid=context.s.sid(name))


@step(r"DOME answers 422 to the create for (svc-\d+) with a reason")
def create_422(context, name):
    context.world.dome.add("create", status=422, sid=context.s.sid(name), reason="price model missing")
    context.s.data["reason"] = "price model missing"


@step(r"DOME creates the offering for (svc-\d+) on the last attempt and the answer times out, after 3 failed attempts")
def last_attempt_hangs(context, name):
    sid = context.s.sid(name)
    context.world.dome.add("create", status=503, times=3, sid=sid)
    context.world.dome.add("create", hang_after_store=True, times=1, sid=sid)


@step(r"every attempt to create the offering for (svc-\d+) times out")
def all_time_out(context, name):
    context.world.dome.add("create", delay=8, status=504, sid=context.s.sid(name))


@step(r"the lookup before each retried create answers that DOME holds no offering")
def lookups_empty(context):
    pass  # the fake DOME stores nothing for these attempts


@step(r"DOME answers 503 to the lookup after the last create attempt and to every retry of that lookup")
def late_lookups_fail(context):
    w = context.world
    sid = context.s.sid("svc-1")
    w.dome.add("lookup", status=503, sid=sid,
               when=lambda: len(w.dome.journal.since(context.s.mark, "create", sid)) >= 4)


@step(r"DOME refuses the credentials of the data space")
def refuse_credentials(context):
    w = context.world
    w.dome.refuse_all = True
    w.dome.add("write", status=401, reason="bad credentials")


@step(r"the DOME credential secret is missing or cannot be read")
def secret_gone(context):
    w, s = context.world, context.s
    api.delete_secret("dome-credentials")
    w.tainted = True
    s.cleanups.append(lambda: api.write_secret("dome-credentials", flows.credential("dome-credentials")))


@step(r"the replica that worked on it stopped")
def replica_stopped(context):
    w, s = context.world, context.s
    cid = api.bridge_container()
    api.sh(f"docker kill {cid}")
    context.s.data["container"] = cid

    def restore():
        api.sh(f"docker start {cid}", check=False)
        api.wait_ready()
    s.cleanups.append(restore)


@step(r"DOME answers 503 to every attempt to (change|withdraw) the offering")
def all_503(context, what):
    context.world.dome.add("change" if what == "change" else "retire", status=503, sid=context.s.sid("svc-1"))


@step(r"DOME fails the first attempt and accepts the first retry")
def fail_once(context):
    context.world.dome.add("change", status=503, times=1, sid=context.s.sid("svc-1"))


@step(r"DOME answers 400 to the change with a reason")
def change_400(context):
    context.world.dome.add("change", status=400, sid=context.s.sid("svc-1"), reason="price model missing")
    context.s.data["reason"] = "price model missing"


@step(r"DOME holds no offering for (svc-\d+)")
def holds_none(context, name):
    assert not context.world.dome.for_sid(context.s.sid(name))


@step(r"DOME holds a live offering for (svc-\d+), created by an attempt whose answer timed out")
def holds_live(context, name):
    w, s = context.world, context.s
    sid = s.sid(name + "-held")
    s.names[name] = sid
    flows.ensure_state(w, "CONNECTED")
    w.dome.add("create", hang_after_store=True, times=1, sid=sid)
    w.dome.add("lookup", status=503, sid=sid)
    flows.expect(flows.publish(sid), 202, "publish")
    r = flows.wait_offering(sid, "FAILED", config.LOOKUP_BOUND)
    assert not r.json.get("domeOfferingId") and len(w.dome.live(sid)) == 1, repr(r)
    w.dome.faults = []
    s.data["sid"] = sid


@step(r"DOME answers 404 to the withdrawal")
def retire_404(context):
    context.world.dome.add("retire", status=404, sid=context.s.sid("svc-1"))
