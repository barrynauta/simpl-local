"""Generic steps: records, calls, responses, state and neighbours."""
import json
import re
import time
import uuid

from behave import given, when, then, use_step_matcher

import factory as f

use_step_matcher("re")

ACTORS = {
    "the connector": "key:connector", "the UI backend key": "key:ui-backend",
    "the monitoring key": "key:monitoring", "the plain key": "key:plain",
    "the Contract Manager key": "key:contract-manager", "a wrong key": "key:wrong",
    "a caller without credentials": "nobody", "the writer": "writer", "the reader": "reader",
    "the user without a role": "norole", "a caller with a tampered token": "tampered",
    "a caller with a garbage token": "garbage", "a caller with an expired token": "expired",
    "the usual caller": None,
}
ACTOR = "(" + "|".join(ACTORS) + ")"
RFC3339_Z = re.compile(r"^\d{4}-\d\d-\d\dT\d\d:\d\d:\d\d(\.\d+)?Z$")


def text_of(context, value):
    return f.fill(value, context.r)


def special(context, value):
    """<remove>, <repeat:n>, <json:...> or a text with placeholders."""
    m = re.match(r"^<repeat:(\d+)>$", value)
    if m:
        return "a" * int(m.group(1))
    m = re.match(r"^<json:(.*)>$", value)
    if m:
        return json.loads(text_of(context, m.group(1)))
    text = re.sub(r"\\u([0-9a-fA-F]{4})", lambda m: chr(int(m.group(1), 16)), value)
    return text_of(context, text).replace("\\n", "\n")


def table_rows(table):
    """A two column table; the header row is data too unless it reads field | value."""
    rows = [list(table.headings)] + [list(row.cells) for row in table]
    return rows[1:] if rows[0] == ["field", "value"] else rows


def changed_body(context, op):
    builder = f.OPERATIONS[op][3]
    body = builder(context.r)
    for name, value in table_rows(context.table):
        if value == "<remove>":
            body.pop(name, None)
        else:
            body[name] = special(context, value)
    return body


# ------------------------------------------------------------ records
@given('a new negotiation')
def new_negotiation(context):
    context.r = f.Record()


@given('a new negotiation on the Consumer side')
def new_consumer_negotiation(context):
    context.r = f.Record("CONSUMER")


@given('a Provider usage contract that is "([^"]+)"')
@when('a Provider usage contract that is "([^"]+)"')
def provider_contract(context, state):
    context.r = f.provider_record(state)


@given('a Consumer usage contract that is "([^"]+)"')
def consumer_contract(context, state):
    context.r = f.consumer_record(state)


@given('a second negotiation for the same Consumer and resource')
def second_negotiation(context):
    context.records["first"] = context.r
    context.r = f.Record("PROVIDER", consumer=context.r.consumer, asset=context.r.asset)
    context.r.extra["first_agr"] = context.records["first"].agr
    context.r.extra["first_def"] = context.records["first"].definition


@when('the first negotiation is looked at again')
def back_to_first(context):
    context.r = context.records["first"]


# ------------------------------------------------------------ calls
@when(ACTOR + ' calls operation "([^"]+)"')
def call_operation(context, actor, op):
    context.response = f.operation(op, context.r, ACTORS[actor])


@when(ACTOR + ' calls operation "([^"]+)" with changes')
def call_changed(context, actor, op):
    context.response = f.operation(op, context.r, ACTORS[actor], json=changed_body(context, op), body=None)


@when(ACTOR + ' calls operation "([^"]+)" with header "([^"]+)" set to "([^"]*)"')
def call_header(context, actor, op, name, value):
    value = special(context, value)
    context.memo["sent_header"] = value
    context.response = f.operation(op, context.r, ACTORS[actor], headers={name: value})


@when(ACTOR + ' calls operation "([^"]+)" with a "([^"]+)" body')
def call_bad_body(context, actor, op, kind):
    builder = f.OPERATIONS[op][3]
    good = json.dumps(builder(context.r) if builder else {"a": "b"})
    headers = {"Content-Type": "application/json"}
    if kind == "not-json":
        data = "{this is not json"
    elif kind == "array-root":
        data = "[1,2]"
    elif kind == "text-plain":
        headers, data = {"Content-Type": "text/plain"}, good
    elif kind == "no-content-type":
        headers, data = {}, good
    elif kind == "oversized":
        data = '{"humanReadable":"' + "a" * (2 * 1024 * 1024 + 1024) + '"}'
    elif kind == "oversized-text-plain":
        headers, data = {"Content-Type": "text/plain"}, "a" * (2 * 1024 * 1024 + 1024)
    elif kind == "unknown-field":
        data = json.dumps(dict(json.loads(good), surprise="x"))
    else:
        raise AssertionError(kind)
    context.response = f.operation(op, context.r, ACTORS[actor], headers=headers,
                                   body=data.encode())


@when(ACTOR + ' sends "([A-Z]+)" to "([^"]+)"')
def raw_call(context, actor, method, path):
    service = "cm"
    if path.startswith("ui:"):
        service, path = "ui", path[3:]
    context.response = f.request(method, f.base(service) + text_of(context, path),
                                 ACTORS[actor] or "key:connector")


@when('the connector repeats the last operation "([^"]+)"')
def repeat(context, op):
    context.response = f.operation(op, context.r)


# ------------------------------------------------------------ responses
def body_of(context):
    try:
        return context.response.json()
    except ValueError:
        raise AssertionError(f"not JSON: {context.response.status_code} {context.response.text[:300]}")


@then(r'the response status is (\d+)')
def status_is(context, status):
    f.expect(context.response, int(status))


@then(r'the response status is one of "([\d, ]+)"')
def status_one_of(context, statuses):
    wanted = [int(s) for s in statuses.split(",")]
    assert context.response.status_code in wanted, (context.response.status_code, context.response.text[:400])


LEAKS = [r"\bat [a-z]+\.[a-zA-Z0-9_.]+\(", r"Exception\b", r"org\.springframework", r"\bjava\.",
         r"(?i)\bselect .+ from\b", r"stubs:8080", r"(?i)jdbc:", r"(?i)postgres"]


@then(r'the response is a problem (\d+) "([A-Za-z]+)"')
def problem(context, status, kind):
    r = context.response
    f.expect(r, int(status))
    assert r.headers.get("Content-Type", "").startswith("application/problem+json"), r.headers
    body = body_of(context)
    assert body.get("type") == f"urn:problem-type:simpl:{kind}", body
    assert body.get("status") == int(status), body
    for name in ("title", "detail", "instance", "correlationId"):
        assert body.get(name), f"problem without {name}: {body}"
    assert body["correlationId"] == r.headers.get("X-Correlation-Id"), (body, dict(r.headers))
    assert not body["instance"].startswith("urn:problem"), body
    if int(status) == 401:
        assert body["detail"] == "Missing or invalid credentials", body
    for pattern in LEAKS:
        assert not re.search(pattern, r.text), f"problem leaks internals ({pattern}): {r.text}"


@then('the problem names the field "([^"]+)"')
def names_field(context, name):
    errors = body_of(context).get("errors")
    assert errors and all(e.get("field") is not None and e.get("message") for e in errors), errors
    assert any(name.lower() in e["field"].lower() for e in errors), f"{name} not named: {errors}"


@then('the problem detail is "([^"]+)"')
def detail_is(context, detail):
    assert body_of(context).get("detail") == detail, body_of(context)


@then('the Allow header contains "([^"]+)"')
def allow_has(context, method):
    allow = [m.strip() for m in context.response.headers.get("Allow", "").split(",")]
    assert method in allow, context.response.headers


@then('the response field "([^"]+)" is "([^"]*)"')
def response_field(context, name, value):
    actual = f.field(body_of(context), name)
    expected = text_of(context, value)
    if isinstance(actual, bool):
        actual = str(actual).lower()
    assert str(actual) == expected, f"{name}: expected {expected}, got {actual} in {body_of(context)}"


@then('the response field "([^"]+)" is absent')
def response_field_absent(context, name):
    assert f.field(body_of(context), name) is None, body_of(context)


@then('the response field "([^"]+)" is a UTC date-time')
def response_date(context, name):
    value = f.field(body_of(context), name)
    assert isinstance(value, str) and RFC3339_Z.match(value), f"{name}={value}"


@then('the response has exactly the fields "([^"]+)"')
def exact_fields(context, names):
    assert set(body_of(context)) == {n.strip() for n in names.split(",")}, body_of(context)


@then('the response header "([^"]+)" equals the sent value')
def header_echo(context, name):
    assert context.response.headers.get(name) == context.memo["sent_header"], dict(context.response.headers)


@then('the response carries a new correlation id')
def header_generated(context):
    value = context.response.headers.get("X-Correlation-Id", "")
    assert re.match(r"^[A-Za-z0-9-]{1,64}$", value), dict(context.response.headers)
    assert value != context.memo.get("sent_header"), value


@then('the response has no CORS headers')
def no_cors(context):
    cors = [h for h in context.response.headers if h.lower().startswith("access-control-")]
    assert not cors, cors


# ------------------------------------------------------------ state
def mismatches(context, body, rows):
    wrong = []
    for name, value in rows:
        actual = f.field(body, name)
        if value == "<absent>":
            ok = actual is None
        elif value == "<present>":
            ok = actual not in (None, "")
        elif value == "<date>":
            ok = isinstance(actual, str) and bool(RFC3339_Z.match(actual))
        else:
            ok = str(actual) == special(context, value)
        if not ok:
            wrong.append((name, value, actual))
    return wrong


@then('the usage contract shows')
def shows(context):
    body = f.read(context.r)
    wrong = mismatches(context, body, table_rows(context.table))
    assert not wrong, f"{wrong} in {body}"


@then(r'within (\d+) seconds the usage contract shows')
def shows_within(context, seconds):
    rows = table_rows(context.table)
    f.poll(lambda: not mismatches(context, f.read(context.r), rows), int(seconds))
    body = f.read(context.r)
    wrong = mismatches(context, body, rows)
    assert not wrong, f"{wrong} in {body}"


@then('the usage contract has no null values')
def no_nulls(context):
    def walk(value, path):
        assert value is not None, f"null at {path}"
        if isinstance(value, dict):
            for k, v in value.items():
                walk(v, f"{path}.{k}")
    walk(f.read(context.r), "$")


@then('no usage contract is stored for the negotiation')
def nothing_stored(context):
    r = f.expect(f.cm("GET", "/usageContracts", "writer",
                      params={"contractNegotiationId": context.r.cn}), 200)
    assert r.json()["totalItems"] == 0 and r.json()["items"] == [], r.json()


def actions_of(context, actor):
    return sorted(f.read(context.r, actor).get("availableActions") or [])


@then('the available actions for the (writer|reader) are "([^"]*)"')
def actions_are(context, actor, names):
    wanted = sorted(n.strip() for n in names.split(",") if n.strip() and n.strip() != "none")
    actual = actions_of(context, actor)
    assert actual == wanted, f"expected {wanted}, got {actual}"


@then('the writer is not offered "([^"]+)"')
def not_offered(context, names):
    actual = actions_of(context, "writer")
    assert not {n.strip() for n in names.split(",")} & set(actual), actual


@then('the writer is offered "([^"]+)"')
def offered(context, names):
    actual = actions_of(context, "writer")
    assert {n.strip() for n in names.split(",")} <= set(actual), actual


# ------------------------------------------------------------ neighbours
@given('the neighbour "([^"]+)" is in mode "([A-Z0-9_]+)"')
@when('the neighbour "([^"]+)" is in mode "([A-Z0-9_]+)"')
def stub_mode(context, name, mode):
    context.changed_modes.add(name)
    f.set_mode(name, mode)


@when('the neighbour "([^"]+)" works again')
def stub_ok(context, name):
    f.set_mode(name, "OK")
    time.sleep(f.BREAKER_OPEN + 1)


def notifications(context, kind):
    return [c for c in f.find_calls("connector", rf"/notifications/{re.escape(context.r.cn)}$")
            if isinstance(c["body"], dict) and c["body"].get("type") == kind]


@then('the connector receives a "([A-Z_]+)" notification')
def got_notification(context, kind):
    found = f.poll(lambda: notifications(context, kind), 10)
    assert found, f"no {kind} notification for {context.r.cn}"
    body = found[0]["body"]
    assert body.get("contractNegotiationId") == context.r.cn, body
    assert RFC3339_Z.match(str(body.get("occurredAt"))), body
    assert isinstance(body.get("payload"), dict), body
    context.memo["notification"] = found[0]


@then('the notification payload field "([^"]+)" is "([^"]*)"')
def payload_field(context, name, value):
    payload = context.memo["notification"]["body"]["payload"]
    actual = f.field(payload, name)
    if isinstance(actual, bool):
        actual = str(actual).lower()
    assert str(actual) == text_of(context, value), f"{name}={actual} in {payload}"


@then('the notification payload field "([^"]+)" is present')
def payload_present(context, name):
    payload = context.memo["notification"]["body"]["payload"]
    assert f.field(payload, name) not in (None, ""), payload


@then('the connector receives no "([A-Z_]+)" notification')
def no_notification(context, kind):
    time.sleep(2)
    assert not notifications(context, kind), notifications(context, kind)


def signed_calls(context, flag):
    return f.find_calls("connector", rf"/signed/{re.escape(context.r.cn)}/{flag}$")


@then('the connector is told the offer is signed "(true|false)"')
def signed_called(context, flag):
    assert f.poll(lambda: signed_calls(context, flag), 2), f"/signed/{context.r.cn}/{flag} not called"


@then('the connector gets no signed decision "(true|false)"')
def signed_not_called(context, flag):
    time.sleep(2)
    assert not signed_calls(context, flag), signed_calls(context, flag)


NEIGHBOUR_CALLS = {
    "VC Issuer issues": ("vc-issuer", r"/credentials$"),
    "Signer Service signs": ("signer", r"/signatures$"),
    "Signer Service checks the proof": ("signer", r"/signatures/validation$"),
    "wallet stores": ("wallet", r"/credentials$"),
    "counter-party receives": ("counterparty", r"/lifecycleMessages$"),
}
CALL = "(" + "|".join(NEIGHBOUR_CALLS) + ")"


def neighbour_calls(context, what):
    name, path = NEIGHBOUR_CALLS[what]
    return f.find_calls(name, path, context.r.cn)


@then('the ' + CALL + ' for this negotiation')
def neighbour_called(context, what):
    assert f.poll(lambda: neighbour_calls(context, what), 10), f"not seen: {what} {context.r.cn}"


@then('nothing shows that the ' + CALL + ' for this negotiation')
def neighbour_not_called(context, what):
    time.sleep(2)
    assert not neighbour_calls(context, what), neighbour_calls(context, what)


@given('the human-readable terms are "([^"]*)"')
def terms(context, html):
    context.r.html = special(context, html)


@given('another negotiation reuses the contract agreement id')
def reuse_agreement(context):
    agreement = context.r.agr
    context.r = f.Record("PROVIDER")
    context.r.agr = agreement


@given(r'the human-readable terms are (\d+) bytes long')
def long_terms(context, size):
    context.r.html = "<p>" + "a" * (int(size) - 7) + "</p>"


@when(ACTOR + ' posts the "([^"]+)" body to "([^"]+)"')
def post_to(context, actor, op, path):
    context.response = f.request("POST", f.API_URL + text_of(context, path), ACTORS[actor],
                                 json=f.OPERATIONS[op][3](context.r))


@when(ACTOR + ' sends "([A-Z]+)" to "([^"]+)" accepting "([^"]+)"')
def raw_call_accept(context, actor, method, path, accept):
    context.response = f.request(method, f.API_URL + text_of(context, path), ACTORS[actor],
                                 headers={"Accept": accept})


@given('the next create call uses a new contract agreement id')
def new_agreement(context):
    context.r.agr = str(uuid.uuid4())


@given('a second negotiation that shares only the (Consumer|resource) with the first')
def second_sharing_one(context, what):
    first = context.records["first"] = context.r
    same = {"consumer": first.consumer} if what == "Consumer" else {"asset": first.asset}
    context.r = f.Record("PROVIDER", **same)


@then('a 400 answer lists its errors')
def lists_errors(context):
    if context.response.status_code == 400:
        errors = body_of(context).get("errors")
        assert errors and all(e.get("message") for e in errors), body_of(context)


@then('no signed "true" was sent unless the failing neighbour "([^"]+)" is the connector')
def no_early_signed(context, neighbour):
    if neighbour != "connector":
        signed_not_called(context, "true")
