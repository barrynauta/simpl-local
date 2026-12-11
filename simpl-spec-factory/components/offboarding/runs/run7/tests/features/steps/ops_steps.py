"""Health, metrics, correlation and trace (NFR-07, NFR-08, D127, D139, D144)."""
import json
import re
import time
import uuid

import requests
from behave import step, then, use_step_matcher

from lib import config, helpers
from lib.helpers import participant

use_step_matcher("re")
P = r"(?P<name>[PQG])"


@then(r'the management endpoint "(?P<path>[^"]+)" answers 200')
def health(context, path):
    r = requests.get(config.MANAGEMENT_URL + path, timeout=10)
    assert r.status_code == 200, f"{r.status_code} {r.text[:200]}"


def metrics():
    r = requests.get(config.MANAGEMENT_URL + "/metrics", timeout=10)
    assert r.status_code == 200, f"/metrics: {r.status_code}"
    return r.text


def total(name, labels):
    value = 0.0
    for line in metrics().splitlines():
        m = re.match(r"^" + re.escape(name) + r"(?:\{(.*)\})?\s+([0-9.eE+-]+)", line)
        if m and all(f'{k}="{v}"' in (m.group(1) or "") for k, v in labels.items()):
            value += float(m.group(2))
    return value


@step(r'I note the refused-call counter for operation "(?P<op>\w+)", status "(?P<status>\d+)" and reason "(?P<reason>\w+)"')
def note_counter(context, op, status, reason):
    context.counter = (op, status, reason,
                       total("offboarding_refused_requests_total",
                             {"operation": op, "status": status, "reason": reason}))


@then(r"that counter has gone up by 1")
def counter_up(context):
    op, status, reason, before = context.counter

    def check():
        now = total("offboarding_refused_requests_total", {"operation": op, "status": status, "reason": reason})
        return now - before >= 1
    helpers.wait_until(check, 5, f"offboarding_refused_requests_total for {op} {status} {reason} to rise")


@then(r'the metrics hold "(?P<name>\w+)" with the label "(?P<label>\w+)" set to "(?P<value>\w+)"')
def metric_there(context, name, label, value):
    def check():
        return any(line.startswith(name) and f'{label}="{value}"' in line for line in metrics().splitlines())
    helpers.wait_until(check, 10, f'{name}{{{label}="{value}"}} on /metrics')


@then(r'the answer carries the header X-Correlation-Id "(?P<value>[^"]+)"')
def corr_echo(context, value):
    expected = helpers.resolve(context, value)
    assert context.resp.headers.get("X-Correlation-Id") == expected, context.resp.headers.get("X-Correlation-Id")


@then(r"the answer carries a new UUID in the header X-Correlation-Id")
def corr_new(context):
    value = context.resp.headers.get("X-Correlation-Id", "")
    assert re.fullmatch(helpers.UUID_RE, value), f"X-Correlation-Id: {value!r}"


@step(r"I off-board " + P + r' with the trace context of a new trace and the correlation id "(?P<corr>[^"]+)"')
def traced(context, name, corr):
    context.trace_id = uuid.uuid4().hex
    context.correlation = helpers.resolve(context, corr)
    helpers.offboard(context, name, headers={"traceparent": f"00-{context.trace_id}-00f067aa0ba902b7-01",
                                             "X-Correlation-Id": context.correlation})


@then(r"every call to a neighbour and an agent for " + P + r" carries that correlation id and trace id")
def propagated(context, name):
    time.sleep(2)
    calls = helpers.stub_calls(context, name) + helpers.agent_calls(context, name)
    assert calls, "no calls"
    assert helpers.agent_calls(context, name), "no agent call"
    # D127 and D139 say every neighbour and agent call; they win over the older note in AD-18
    for e in calls:
        assert e["headers"].get("x-correlation-id") == context.correlation, \
            f"{e['method']} {e['path']}: X-Correlation-Id {e['headers'].get('x-correlation-id')}"
        assert context.trace_id in e["headers"].get("traceparent", ""), \
            f"{e['method']} {e['path']}: traceparent {e['headers'].get('traceparent')}"


@then(r"the attempt record log line of " + P + r" holds correlationId, traceId and spanId")
def log_fields(context, name):
    def check():
        found = helpers.attempt_log_records(context, name)
        assert found, "no attempt record logged"
        _, value, line = found[-1]
        assert context.correlation in list(helpers.find_key(value, "correlationId")), line[:500]
        assert context.trace_id in list(helpers.find_key(value, "traceId")), line[:500]
        assert list(helpers.find_key(value, "spanId")), line[:500]
    end = time.time() + 10
    while True:
        try:
            return check()
        except AssertionError:
            if time.time() > end:
                raise
            time.sleep(0.5)


use_step_matcher("parse")
