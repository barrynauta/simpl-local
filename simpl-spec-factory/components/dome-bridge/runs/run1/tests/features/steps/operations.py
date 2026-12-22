"""DOME-2 AC9 to AC13: the same check over every operation."""
import json

from behave import step, then, when, use_step_matcher

import config
import api
import flows
from api import call, etag
from common import assert_problem
from then import one_entry, end_entry

use_step_matcher("re")

PROFILE = dict(flows.PROFILE, environment="sandbox")
BODY_OPS = [
    ("putDiscoveryConfiguration", "PUT", "/discoveryConfiguration", "fm", {"environment": "sandbox"}),
    ("searchDome", "POST", "/searches", "qma", {"text": "x"}),
    ("requestOnboarding", "POST", "/onboarding", "fm", PROFILE),
    ("prepareOnboardingCorrection", "POST", "/onboarding/correction", "fm", {"message": "m"}),
    ("recordOnboardingDecision", "POST", "/onboarding/decision", "fm", {"decision": "APPROVED"}),
    ("putPublicationConnection", "PUT", "/onboarding/publicationConnection", "fm",
     {"credentialsSecretRef": "dome-credentials"}),
    ("patchOnboardingProfile", "PATCH", "/onboarding/profile", "fm", {"displayName": "Other"}),
    ("recordProfileDecision", "POST", "/onboarding/profileDecision", "fm", {"decision": "CONFIRMED"}),
    ("publishOffering", "POST", "/offerings", "publisher",
     {"aiServiceId": "svc-x", "aiServiceVersion": "1.0", "description": {"name": "n", "description": "d"}}),
    ("alignOffering", "PUT", "/offerings/svc-x", "publisher",
     {"aiServiceVersion": "1.1", "description": {"name": "n", "description": "d"}}),
]
OTHER_OPS = [
    ("listDomeEnvironments", "GET", "/domeEnvironments", "fm"),
    ("getDiscoveryConfiguration", "GET", "/discoveryConfiguration", "fm"),
    ("deleteDiscoveryConfiguration", "DELETE", "/discoveryConfiguration", "fm"),
    ("getSearchScopeStatus", "GET", "/searchScope", "qma"),
    ("getOnboarding", "GET", "/onboarding", "fm"),
    ("withdrawOnboardingRequest", "POST", "/onboarding/withdrawal", "fm"),
    ("deactivateOnboarding", "POST", "/onboarding/deactivation", "fm"),
    ("getOffering", "GET", "/offerings/svc-x", "publisher"),
    ("withdrawOffering", "DELETE", "/offerings/svc-x", "publisher"),
]
ALL_OPS = [o[:4] for o in BODY_OPS] + OTHER_OPS


@when(r"each operation is called with a request body larger than 1 MB")
def big(context):
    out = {}
    for name, method, path, user, body in BODY_OPS:
        data = json.dumps(dict(body, padding="x" * 1_100_000)).encode()
        ctype = "application/merge-patch+json" if method == "PATCH" else "application/json"
        out[name] = call(method, path, user=user, data=data, ctype=ctype, if_match=etag(1))
    context.s.data["all"] = out


@when(r"each operation is called with a request body of media type text/plain")
def plain(context):
    context.s.data["all"] = {
        name: call(method, path, user=user, data=b"hello", ctype="text/plain", if_match=etag(1))
        for name, method, path, user, _ in BODY_OPS}


@when(r"each operation is called with an Accept header of image/png")
def png(context):
    bodies = {o[0]: o[4] for o in BODY_OPS}
    context.s.data["all"] = {
        name: call(method, path, user=user, body=bodies.get(name), headers={"Accept": "image/png"},
                   if_match=etag(1))
        for name, method, path, user in ALL_OPS}


@then(r"each answers (\d{3}) with problem type (\S+)")
def each(context, status, ptype):
    wrong = []
    for name, r in context.s.data["all"].items():
        try:
            assert_problem(r, int(status), ptype.split(":")[-1])
        except AssertionError as exc:
            wrong.append(f"{name}: {exc}")
    assert not wrong, "\n".join(wrong)


# -- audit of every changing operation ---------------------------------------
class Run:
    def __init__(self, context, success):
        self.context, self.success, self.done, self.wrong = context, success, set(), []

    def check(self, action, resp_status, resp, since, result, user="fm", target=None):
        assert resp.status == resp_status, f"{action}: expected {resp_status}, got {resp!r}"
        self.done.add(action)
        try:
            one_entry(self.context, since, resp, action, result, config.USERS[user], target=target)
        except AssertionError as exc:
            self.wrong.append(str(exc))

    def end(self, action, since, target, result):
        try:
            end_entry(self.context, since, action, target, result)
        except AssertionError as exc:
            self.wrong.append(str(exc))


@when(r"each operation is called with a request that succeeds")
def all_succeed(context):
    w, s = context.world, context.s
    run = Run(context, True)
    t = s.started
    flows.to_startable(w)
    flows.remove_discovery()
    t = __import__("time").time()

    r = call("PUT", "/discoveryConfiguration", body={"environment": "sandbox"})
    run.check("putDiscoveryConfiguration", 201, r, t, "success")
    r = call("DELETE", "/discoveryConfiguration", if_match=r.headers.get("ETag"))
    run.check("deleteDiscoveryConfiguration", 204, r, t, "success")

    r = call("POST", "/onboarding", body=PROFILE)
    run.check("requestOnboarding", 201, r, t, "success")
    flows.decide("CLARIFICATION_REQUESTED")
    r = call("POST", "/onboarding/correction", body={"message": "answer"})
    run.check("prepareOnboardingCorrection", 200, r, t, "success")
    r = call("POST", "/onboarding/withdrawal", if_match=flows.onb_etag())
    run.check("withdrawOnboardingRequest", 200, r, t, "success")
    flows.request_onboarding()
    r = call("POST", "/onboarding/decision", body={"decision": "APPROVED"}, if_match=flows.onb_etag())
    run.check("recordOnboardingDecision", 200, r, t, "success")
    flows.give_secret(w, "dome-credentials")
    r = call("PUT", "/onboarding/publicationConnection", body={"credentialsSecretRef": "dome-credentials"},
             if_match=flows.onb_etag())
    run.check("putPublicationConnection", 200, r, t, "success")
    r = call("PATCH", "/onboarding/profile", body={"displayName": "Energy Data Space EU"}, if_match=flows.onb_etag())
    run.check("patchOnboardingProfile", 200, r, t, "success")
    r = call("POST", "/onboarding/profileDecision", body={"decision": "REFUSED"}, if_match=flows.onb_etag())
    run.check("recordProfileDecision", 200, r, t, "success")

    sid = s.sid("svc-audit")
    r = flows.publish(sid)
    run.check("publishOffering", 202, r, t, "accepted", "publisher", sid)
    flows.wait_offering(sid, "PUBLISHED")
    run.end("publishOffering", t, sid, "success")
    r = flows.align(sid)
    run.check("alignOffering", 202, r, t, "accepted", "publisher", sid)
    flows.wait_offering(sid, "PUBLISHED")
    run.end("alignOffering", t, sid, "success")
    r = flows.withdraw(sid)
    run.check("withdrawOffering", 202, r, t, "accepted", "publisher", sid)
    flows.wait_offering(sid, "WITHDRAWN")
    run.end("withdrawOffering", t, sid, "success")

    mark = __import__("time").time()
    r = call("POST", "/onboarding/deactivation", if_match=flows.onb_etag())
    run.check("deactivateOnboarding", 202, r, mark, "accepted")
    flows.wait_onboarding(("DEACTIVATED",))
    __import__("time").sleep(1)
    entries = [e for e in api.audit_entries(mark + 4) if e.get("action") == "deactivateOnboarding"
               and e.get("result") in ("success", "failure")]
    if [e["result"] for e in entries][-1:] != ["success"]:
        run.wrong.append(f"deactivateOnboarding end entry: {entries}")
    s.data["run"] = run


@when(r"each operation is called with a request that fails")
def all_fail(context):
    w, s = context.world, context.s
    run = Run(context, False)
    time = __import__("time")
    flows.ensure_state(w, "CONNECTED", fresh=True)
    flows.enable_discovery()
    t = time.time()
    sid = s.sid("svc-audit")

    r = call("PUT", "/discoveryConfiguration", body={"environment": "sandbox"}, if_match='"999"')
    run.check("putDiscoveryConfiguration", 412, r, t, "failure")
    r = call("DELETE", "/discoveryConfiguration", if_match='"999"')
    run.check("deleteDiscoveryConfiguration", 412, r, t, "failure")
    r = call("POST", "/onboarding", body=PROFILE)
    run.check("requestOnboarding", 409, r, t, "failure")
    r = call("POST", "/onboarding/correction", body={"message": "answer"})
    run.check("prepareOnboardingCorrection", 409, r, t, "failure")
    r = call("POST", "/onboarding/withdrawal", if_match=flows.onb_etag())
    run.check("withdrawOnboardingRequest", 409, r, t, "failure")
    r = call("POST", "/onboarding/decision", body={"decision": "APPROVED"}, if_match=flows.onb_etag())
    run.check("recordOnboardingDecision", 409, r, t, "failure")
    api.delete_secret("missing-secret")
    r = call("PUT", "/onboarding/publicationConnection", body={"credentialsSecretRef": "missing-secret"},
             if_match=flows.onb_etag())
    run.check("putPublicationConnection", 422, r, t, "failure")
    r = call("PATCH", "/onboarding/profile", body={"displayName": "Other"}, if_match='"999"')
    run.check("patchOnboardingProfile", 412, r, t, "failure")
    r = call("POST", "/onboarding/profileDecision", body={"decision": "CONFIRMED"}, if_match=flows.onb_etag())
    run.check("recordProfileDecision", 409, r, t, "failure")

    # accepted requests whose work fails
    w.dome.add("create", status=400, times=1, sid=sid)
    r = flows.publish(sid)
    run.check("publishOffering", 202, r, t, "accepted", "publisher", sid)
    flows.wait_offering(sid, "FAILED")
    run.end("publishOffering", t, sid, "failure")
    sid2 = s.sid("svc-audit2")
    flows.published(w, sid2)
    t2 = time.time()
    time.sleep(6)
    w.dome.add("change", status=400, times=1, sid=sid2)
    r = flows.align(sid2)
    run.check("alignOffering", 202, r, t2, "accepted", "publisher", sid2)
    flows.wait_offering(sid2, "FAILED")
    run.end("alignOffering", t2, sid2, "failure")
    w.dome.add("retire", status=400, sid=sid2)
    t3 = time.time()
    r = flows.withdraw(sid2)
    run.check("withdrawOffering", 202, r, t3, "accepted", "publisher", sid2)
    flows.wait_offering(sid2, "FAILED")
    run.end("withdrawOffering", t3, sid2, "failure")
    time.sleep(6)
    t4 = time.time()
    r = call("POST", "/onboarding/deactivation", if_match=flows.onb_etag())
    run.check("deactivateOnboarding", 202, r, t4, "accepted")
    flows.wait_onboarding(("CONNECTED",))
    time.sleep(1)
    entries = [e for e in api.audit_entries(t4) if e.get("action") == "deactivateOnboarding"
               and e.get("result") in ("success", "failure")]
    if [e["result"] for e in entries][-1:] != ["failure"]:
        run.wrong.append(f"deactivateOnboarding end entry: {entries}")
    s.data["run"] = run


@then(r"the structured log holds for each synchronous call one audit entry with the user or service account, the time, the operation as action and the result (success|failure)")
def sync_entries(context, result):
    run = context.s.data["run"]
    assert len(run.done) == 13, f"operations called: {sorted(run.done)}"
    assert not run.wrong, "\n".join(run.wrong)


@step(r"for each asynchronous call(?: whose work fails)?(?: \(.*\))? one entry with the result accepted at the request and a second entry with the result (success|failure) when the work ends")
def async_entries(context, result):
    run = context.s.data["run"]
    assert not run.wrong, "\n".join(run.wrong)
