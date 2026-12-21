"""Shared step library: requests, problems, the operation catalogue and cross-cutting checks."""
import re
import time
import uuid

import requests
from behave import given, then, use_step_matcher, when

import sf
from ops import assert_problem, contract_of, credentials_for, operation, perform

use_step_matcher("re")

@when(r"(?P<caller>[a-z-]+) calls the operation (?P<name>[a-z-]+)")
def step_call(context, caller, name):
    perform(context, caller, name)


@when(r"the allowed caller calls the operation (?P<name>[a-z-]+) with (?P<variant>.+)")
def step_call_variant(context, name, variant):
    perform(context, operation(context, name)[4], name, variant)


@when(r"(?P<caller>[a-z-]+) calls (?P<name>[a-z-]+) using (?P<variant>.+)")
def step_call_caller_variant(context, caller, name, variant):
    perform(context, caller, name, variant)


@when(r"(?P<caller>[a-z-]+) sends (?P<method>GET|PUT|POST|DELETE|PATCH) to the path of (?P<name>[a-z-]+)")
def step_wrong_method(context, caller, method, name):
    base, _, path, _, _ = operation(context, name)
    context.r = sf.call(method, base + path, **credentials_for(caller))


@when(r"(?P<caller>[a-z-]+) sends PUT to the retired update path")
def step_retired(context, caller):
    k = contract_of(context)
    context.r = sf.cm("PUT", f"/contractOffers/{k.cnid}/update", json={"status": "APPROVED"},
                      **credentials_for(caller))


@when(r"the operation (?P<name>[a-z-]+) is called with a lower case API key header")
def step_lower_header(context, name):
    base, method, path, kwargs, allowed = operation(context, name)
    context.r = sf.call(method, base + path, headers={"x-api-key": sf.KEYS[allowed[:-4]]}, **kwargs)


# ---------------------------------------------------------------- generic outcomes

@then(r"the response status is (?P<status>\d{3})")
def step_status(context, status):
    sf.expect(context.r, int(status))


@then(r"the answer is a (?P<status>\d{3}) problem")
def step_problem(context, status):
    assert_problem(context.r, int(status))


@then(r"the answer is not an authentication or authorisation refusal")
def step_not_refused(context):
    assert context.r.status_code not in (401, 403), f"refused: {context.r.status_code} {context.r.text[:300]}"


@then(r"the problem names the field (?P<field>\S+)")
def step_field(context, field):
    errors = context.r.json().get("errors")
    assert errors, f"a 400 problem has no errors list: {context.r.text[:400]}"
    assert all(e.get("message") for e in errors), f"errors without message: {errors}"
    assert any(field in str(e.get("field", "")) for e in errors), f"field {field} not named: {errors}"


@then(r"the response has the Allow header")
def step_allow(context):
    assert context.r.headers.get("Allow"), f"no Allow header: {dict(context.r.headers)}"


# ---------------------------------------------------------------- correlation, tracing, CORS, health, metrics

@when(r"the connector runs the existence check with correlation id and trace context")
def step_correlated(context):
    k = context.k
    context.memo["cid"] = "test-" + uuid.uuid4().hex
    context.memo["trace"] = uuid.uuid4().hex
    headers = {"X-Correlation-Id": context.memo["cid"],
               "traceparent": f"00-{context.memo['trace']}-{uuid.uuid4().hex[:16]}-01"}
    context.r = sf.cm("POST", f"/agreements/{k.cnid}/search", key="connector", headers=headers,
                      json=k.search_body())


@then(r"the response echoes the correlation id")
def step_echo(context):
    assert context.r.headers.get("X-Correlation-Id") == context.memo["cid"], dict(context.r.headers)


@then(r"the connector notification carries the same correlation id and trace")
def step_outgoing_trace(context):
    found = sf.wait_calls("connector", method="POST", path=rf"/notifications/{context.k.cnid}$")
    assert found, "the connector received no notification"
    headers = found[0]["headers"]
    assert headers.get("x-correlation-id") == context.memo["cid"], headers
    assert context.memo["trace"] in headers.get("traceparent", ""), headers


@then(r"the response has a generated correlation id which the problem repeats")
def step_generated_cid(context):
    header = context.r.headers.get("X-Correlation-Id")
    assert header and re.fullmatch(r"[A-Za-z0-9-]{1,64}", header), dict(context.r.headers)
    assert context.r.json().get("correlationId") == header, context.r.text


@when(r"the (?P<service>Contract Manager|Contract UI backend) health is read")
def step_health(context, service):
    context.r = requests.get(sf.HEALTH if service == "Contract Manager" else sf.UI_HEALTH, timeout=20)


@then(r"health is UP with the liveness and readiness groups and no component details")
def step_health_up(context):
    sf.expect(context.r, 200)
    body = context.r.json()
    assert body.get("status") == "UP", body
    assert {"liveness", "readiness"} <= set(body.get("groups", [])), body
    assert not body.get("components") and not body.get("details"), f"health shows details: {body}"


@when(r"a browser origin calls (?P<name>[a-z-]+) of another site")
def step_cors(context, name):
    base, method, path, kwargs, allowed = operation(context, name)
    context.memo["cors"] = [
        sf.call("OPTIONS", base + path, headers={"Origin": "http://evil.example",
                                                 "Access-Control-Request-Method": method}),
        sf.call(method, base + path, headers={"Origin": "http://evil.example"}, **credentials_for(allowed), **kwargs),
    ]


@then(r"no CORS header is sent")
def step_no_cors(context):
    for r in context.memo["cors"]:
        cors = [h for h in r.headers if h.lower().startswith("access-control-")]
        assert not cors, f"CORS headers {cors} on {r.request.method}"


@then(r"the Prometheus metrics of the (?P<service>Contract Manager|Contract UI backend) show request figures")
def step_metrics(context, service):
    health, key = (sf.HEALTH, "monitoring") if service == "Contract Manager" else (sf.UI_HEALTH, "contract-manager")
    root = health.rsplit("/health", 1)[0]
    requests.get(health, timeout=20)  # at least one request has been served
    r = requests.get(root + "/actuator/prometheus", timeout=20)
    if r.status_code in (401, 403):
        r = sf.call("GET", root + "/actuator/prometheus", key=key)
    sf.expect(r, 200, "metrics")
    # any HTTP server request metric with a label for the operation and one for the status
    lines = [line for line in r.text.splitlines() if not line.startswith("#") and "server" in line.split("{")[0]
             and re.search(r'[{,](uri|route|http_route|path|operation)="', line)
             and re.search(r'[{,](status|status_code|code|http_status_code|http_response_status_code)="', line)]
    assert lines, r.text[:800]


# ---------------------------------------------------------------- stubs

@given(r"the (?P<stub>[a-z-]+) stub is in mode (?P<mode>[A-Z_0-9]+)")
@when(r"the (?P<stub>[a-z-]+) stub is put in mode (?P<mode>[A-Z_0-9]+)")
def step_mode(context, stub, mode):
    context.broken.add(stub)
    sf.set_mode(stub, mode)


@when(r"the (?P<stub>[a-z-]+) stub recovers")
def step_recover(context, stub):
    sf.set_mode(stub, "OK")
    time.sleep(sf.BREAKER_OPEN + 1)


@given(r"no other connector notification is still being retried")
def step_connector_quiet(context):
    # D64: one background breaker per neighbour is shared by every negotiation. A failing notification left by an
    # earlier scenario keeps it open and takes the half-open probes, so this scenario's 4 tries would not fit in
    # ESTABLISHMENT_TIMEOUT (CM run 8 rerun, 20 Dec 2026). Let the connector answer, wait until its journal is
    # quiet for longer than the breaker stays open, then wait out the breaker.
    sf.set_mode("connector", "OK")
    quiet = sf.BREAKER_OPEN + 2
    count, since, start = -1, time.time(), time.time()
    while time.time() - start < 60:
        n = len(sf.calls("connector", "POST", r"/notifications/"))
        if n != count:
            count, since = n, time.time()
        elif time.time() - since >= quiet:
            break
        time.sleep(1)
    assert time.time() - since >= quiet, "setup: connector notifications kept arriving for 60 s"
    time.sleep(sf.BREAKER_OPEN + 1)


@when(r"(?P<seconds>\d+) seconds pass")
def step_wait(context, seconds):
    time.sleep(int(seconds))


# ---------------------------------------------------------------- tokens

@given(r"an access token of cm-writer that has expired")
def step_expired(context):
    jwt = sf.fetch_token("cm-writer")
    wait = sf.claims(jwt)["exp"] + 62 - time.time()
    assert wait < 180, f"the access token lifespan is not the 60 s of decision E2 (would wait {wait:.0f} s)"
    time.sleep(max(wait, 0))
    context.memo["expired"] = jwt


@when(r"the expired token calls the operation (?P<name>[a-z-]+)")
def step_use_expired(context, name):
    base, method, path, kwargs, _ = operation(context, name)
    context.r = sf.call(method, base + path, bearer=context.memo["expired"], **kwargs)
