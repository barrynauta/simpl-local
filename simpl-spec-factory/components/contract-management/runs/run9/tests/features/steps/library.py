"""The one step library of the suite."""
import json
import threading
import time
import uuid

from behave import given, register_type, then, when

import world
from world import Cfg, Contract, Stubs, body_of, http, poll, uid


def _text(value):
    return value


_text.pattern = r'[^"]*'
register_type(T=_text)

PROBLEM_TYPES = {400: "badRequest", 401: "unauthorized", 403: "forbidden", 404: "notFound",
                 405: "methodNotAllowed", 406: "notAcceptable", 409: "conflict", 413: "payloadTooLarge",
                 415: "unsupportedMediaType", 500: "internalServerError"}


# ====================================================================== helpers
def resolve(context, text):
    """Every step parameter that may hold a placeholder passes through here."""
    c = context.c
    values = {"participant": Cfg.participant, "counterparty": Cfg.counterparty, "uid": uid(),
              "random-uuid": str(uuid.uuid4()),
              "id129": "a" * 129, "name257": "n" * 257, "control": "bad\u0007name"}
    if c:
        values.update(html=c.html, cn=c.cn, ca=c.ca, cd=c.cd, asset=c.asset, consumer=c.consumer, provider=c.provider,
                      resource=c.resource_name, providername=c.provider_name, hash=c.hash)
    for key, value in values.items():
        text = text.replace("{" + key + "}", str(value))
    return text


def current(context):
    if context.c is None:
        context.c = Contract()
    return context.c


def remember(context, response):
    context.resp = response
    return response


def ok(response, *codes):
    assert response.status_code in codes, \
        f"setup/call {response.request.method} {response.url}: {response.status_code} {response.text[:600]}"
    return response


def details(context, c=None, user="writer"):
    c = c or context.c
    return http("GET", f"{context.cm}/usageContracts/{c.cn}", user)


def view(context, c=None, user="writer"):
    r = details(context, c, user)
    ok(r, 200)
    return r.json()


def wait_view(context, predicate, c=None, timeout=10):
    box = {}

    def probe():
        r = details(context, c)
        box["r"] = r
        return r.status_code == 200 and predicate(r.json())

    assert poll(probe, timeout), f"state not reached in {timeout}s: {box['r'].status_code} {box['r'].text[:900]}"
    return box["r"].json()


def agreement_path(c, suffix):
    return f"/credentials/agreements/{c.ca}/definitions/{c.cd}/{suffix}"


def do_search(context, c):
    return http("POST", f"{context.cm}/agreements/{c.cn}/search", "connector", json=c.search_body())


def do_create(context, c):
    return http("POST", context.cm + agreement_path(c, "create"), "connector", json=c.create_body())


def do_offer(context, c):
    return http("POST", f"{context.cm}/contractOffers/{c.cn}", "connector", json=c.offer_body())


def do_verify(context, c, variant="valid"):
    return http("PUT", f"{context.cm}/verifications/{c.cn}", "connector", json=c.credential(variant))


def do_decide(context, c, decision, user="writer"):
    return http("PATCH", f"{Cfg.ui}/contractOffers/{c.cn}/{decision}", user)


def do_status(context, c, status):
    return http("PATCH", f"{context.cm}/agreements/{c.ca}/definitions/{c.cd}/status", "connector",
                json={"status": status})


def do_action(context, c, action, reason="valid", user="writer"):
    body = {"action": action}
    reasons = {"valid": f"Reason {uid()}", "none": None, "blank": "   ", "1000 characters": "r" * 1000,
               "1001 characters": "r" * 1001, "a control character": "bad\u0007reason",
               "two lines": "first line\nsecond line", "markup": "<script>alert(1)</script>"}
    value = reasons[reason]
    if value is not None:
        body["reason"] = value
    context.memo["reason"] = value
    return http("POST", f"{context.cm}/usageContracts/{c.cn}/actions", user, json=body)


def message_body(c, action, sender=None, message_id=None):
    return {"messageId": message_id or str(uuid.uuid4()), "action": action, "reason": f"Counter reason {uid()}",
            "occurredAt": world.iso(),
            "senderId": sender or (c.consumer if c.side == "PROVIDER" else c.provider)}


def do_message(context, c, action, sender=None, message_id=None, caller="connector"):
    body = message_body(c, action, sender, message_id)
    context.memo["message"] = body
    return http("POST", f"{context.cm}/usageContracts/{c.cn}/lifecycleMessages", caller, json=body)


# ---------------------------------------------------------------- building a state
def provider_contract(context, state, c=None):
    c = c or Contract("PROVIDER")
    context.c = c
    if state == "initiated":
        ok(do_search(context, c), 200)
        return c
    ok(do_create(context, c), 201)
    if state == "created":
        return c
    if state == "terminated before agreement":
        ok(do_status(context, c, "TERMINATED"), 200)
        return c
    ok(do_verify(context, c), 200)
    wait_view(context, lambda v: v.get("providerSignatureDate"), c)
    if state == "awaiting confirmation":
        return c
    ok(do_status(context, c, "FINALIZED"), 200)
    return lifecycle_state(context, c, state)


def consumer_contract(context, state, c=None):
    c = c or Contract("CONSUMER")
    context.c = c
    ok(do_offer(context, c), 200)
    if state == "created":
        return c
    if state == "rejected":
        ok(do_decide(context, c, "REJECTED"), 200)
        return c
    ok(do_decide(context, c, "ACCEPTED"), 200)
    if state == "accepted":
        return c
    ok(do_verify(context, c), 200)
    wait_view(context, lambda v: v.get("establishmentStatus") == "FINALIZED", c)
    return lifecycle_state(context, c, state)


def lifecycle_state(context, c, state):
    provider = c.side == "PROVIDER"

    def own(action):
        ok(do_action(context, c, action), 200)

    def other(action):
        ok(do_message(context, c, action), 200)

    def suspend():
        own("SUSPEND") if provider else other("SUSPEND")

    if state == "active":
        pass
    elif state == "suspended":
        suspend()
    elif state == "revocation requested":
        own("REQUEST_REVOCATION")
    elif state == "pending revocation":
        other("REQUEST_REVOCATION")
    elif state == "revoked":
        other("REQUEST_REVOCATION")
        own("ACCEPT_REVOCATION")
    elif state == "terminated":
        own("TERMINATE") if provider else other("TERMINATE")
    elif state == "pending reactivation":
        assert provider
        suspend()
        other("REQUEST_REACTIVATION")
    elif state == "reactivation requested":
        assert not provider
        suspend()
        own("REQUEST_REACTIVATION")
    else:
        raise ValueError(state)
    return c


def build(context, side, state, c=None):
    return provider_contract(context, state, c) if side == "Provider" else consumer_contract(context, state, c)


# ---------------------------------------------------------------- the operations, as valid requests
def operation(context, name):
    """Return (method, base, path, kwargs) of a valid request for one operation."""
    c = current(context)
    cm, ui = context.cm, Cfg.ui
    ops = {
        "existence check": ("POST", cm, f"/agreements/{c.cn}/search", {"json": c.search_body()}),
        "create offer": ("POST", cm, agreement_path(c, "create"), {"json": c.create_body()}),
        "issue": ("POST", cm, agreement_path(c, "issue"), {"json": c.create_body()}),
        "status update": ("PATCH", cm, f"/agreements/{c.ca}/definitions/{c.cd}/status",
                          {"json": {"status": "TERMINATED"}}),
        "get agreement": ("GET", cm, f"/agreements/{c.ca}", {}),
        "get agreement file": ("GET", cm, f"/agreements/{c.ca}/file", {}),
        "agreements search": ("POST", cm, "/agreements/search", {"json": {"assetId": c.asset}}),
        "verification": ("PUT", cm, f"/verifications/{c.cn}", {"json": None}),
        "offer receipt": ("POST", cm, f"/contractOffers/{c.cn}", {"json": c.offer_body()}),
        "accept": ("PATCH", cm, f"/contractOffers/{c.cn}/accept", {}),
        "reject": ("PATCH", cm, f"/contractOffers/{c.cn}/reject", {}),
        "lifecycle message": ("POST", cm, f"/usageContracts/{c.cn}/lifecycleMessages",
                              {"json": message_body(c, "REQUEST_REVOCATION")}),
        "statistics": ("GET", cm, "/reporting/contractStatistics", {}),
        "list": ("GET", cm, "/usageContracts", {}),
        "details": ("GET", cm, f"/usageContracts/{c.cn}", {}),
        "lifecycle action": ("POST", cm, f"/usageContracts/{c.cn}/actions",
                             {"json": {"action": "REQUEST_REVOCATION", "reason": "because"}}),
        "upload": ("POST", cm, "/contractClauseDocuments",
                   {"files": {"file": ("clauses.txt", f"clauses {uid()}".encode(), "text/plain")}}),
        "ui offer create": ("POST", ui, f"/contractOffers/{c.cn}",
                            {"json": {"humanReadable": c.html, "hash": c.hash}}),
        "ui offer list": ("GET", ui, "/contractOffers", {}),
        "ui offer get": ("GET", ui, f"/contractOffers/{c.cn}", {}),
        "ui decision": ("PATCH", ui, f"/contractOffers/{c.cn}/ACCEPTED", {}),
    }
    method, base, path, kw = ops[name]
    if name == "verification":
        kw = {"json": c.credential()}
    return method, base, path, kw


def send(context, caller, name, method=None, headers=None, path_suffix="", body_edit=None, raw=None,
         params=None):
    m, base, path, kw = operation(context, name)
    method = method or m
    headers = dict(headers or {})
    if body_edit:
        body_edit(kw["json"])
    if raw is not None:
        kw.pop("json", None)
        kw["data"] = raw
        headers.setdefault("Content-Type", "application/json")
    if params:
        kw["params"] = params
    if method in ("GET", "DELETE") and method != m:
        kw = {}
    return remember(context, http(method, base + path + path_suffix, caller, headers=headers, **kw))


# ====================================================================== given
@given('a {side:w}-side usage contract "{state:T}"')
def step_contract(context, side, state):
    build(context, side, state)


@given('a new negotiation on the {side:w} side')
def step_new(context, side):
    context.c = Contract(side.upper())


@given('the Contract Manager without its store')
def step_store_down(context):
    context.cm = Cfg.store_down


@given('the {neighbour} stub answers in mode {mode:w}')
@when('the {neighbour} stub answers in mode {mode:w}')
def step_mode(context, neighbour, mode):
    context.faulted.add(neighbour)
    Stubs.mode(neighbour, mode)


@when('the {neighbour} stub works again')
def step_mode_ok(context, neighbour):
    Stubs.mode(neighbour, "OK")
    time.sleep(Cfg.breaker_open + 1)
    context.faulted.discard(neighbour)


@given('a connector notification has just gone through')
def step_clean_notification(context):
    other = Contract("PROVIDER")
    ok(do_search(context, other), 200)
    assert poll(lambda: Stubs.notifications(other.cn), 15, 0.5), "no notification reached the connector"


@when('connector notifications fail {count:d} times')
def step_fail_notifications(context, count):
    made = [Contract("PROVIDER") for _ in range(3)]
    for c in made:
        ok(do_search(context, c), 200)
    assert poll(lambda: sum(len(Stubs.notifications(c.cn)) for c in made) >= count, 25, 0.5), "too few attempts"


@when('the connector stub is back and the offer is accepted at once')
def step_accept_at_once(context):
    Stubs.mode("connector", "OK")
    remember(context, http("PATCH", f"{context.cm}/contractOffers/{context.c.cn}/accept", "ui-backend"))


@given('the participant directory knows the email of the Consumer')
def step_email(context):
    c = context.c
    context.memo["email"] = f"consumer-{uid()}@example.test"
    Stubs.participant(c.consumer, context.memo["email"])


@given('a Provider-side usage contract "{state:T}" with a Consumer of its own')
def step_own_consumer(context, state):
    provider_contract(context, state, Contract("PROVIDER", consumer=f"did:web:consumer-{uid()}.test"))


@given('a Consumer-side usage contract "{state:T}" with a Consumer of its own')
def step_own_consumer_side(context, state):
    consumer_contract(context, state, Contract("CONSUMER", consumer=f"did:web:consumer-{uid()}.test"))


@given('another Provider-side usage contract "{state:T}" for the same Consumer and resource')
def step_same_pair(context, state):
    first = context.c
    context.others["first"] = first
    provider_contract(context, state, Contract("PROVIDER", asset=first.asset, consumer=first.consumer))


@given('a new negotiation on the Provider side for the same Consumer and resource')
def step_new_same(context):
    first = context.c
    context.others["first"] = first
    context.c = Contract("PROVIDER", asset=first.asset, consumer=first.consumer)


@given('a contract consent assertion "{status:T}" is linked to the usage contract')
@when('the contract consent assertion changes to "{status:T}"')
def step_consent(context, status):
    c = context.c
    c.consent_id = c.consent_id or f"consent-{uid()}"
    Stubs.consent(c.cn, c.consent_id, status)


# ====================================================================== when
@when('{caller:T} calls "{name:T}"')
def step_call(context, caller, name):
    send(context, caller.strip(), name)


@when('{caller:T} calls "{name:T}" with method {method:w}')
def step_call_method(context, caller, name, method):
    send(context, caller, name, method=method)


@when('{caller:T} calls "{name:T}" with Content-Type "{value:T}"')
def step_call_ct(context, caller, name, value):
    m, base, path, kw = operation(context, name)
    data = json.dumps(kw.get("json"))
    headers = {"Content-Type": None if value == "none" else value}
    remember(context, http(m, base + path, caller, headers=headers, data=data))


@when('{caller:T} calls "{name:T}" with Accept "{value:T}"')
def step_call_accept(context, caller, name, value):
    send(context, caller, name, headers={"Accept": value})


@when('{caller:T} calls "{name:T}" with an invalid JSON body')
def step_call_badjson(context, caller, name):
    send(context, caller, name, raw='{"broken": ')


@when('{caller:T} calls "{name:T}" with a body over 2 MiB')
def step_call_big(context, caller, name):
    send(context, caller, name, raw=json.dumps({"pad": "x" * (2 * 1024 * 1024 + 1024)}))


@when('{caller:T} calls "{name:T}" with the body field "{field:T}" removed')
def step_call_removed(context, caller, name, field):
    send(context, caller, name, body_edit=lambda b: b.pop(field, None))


@when('{caller:T} calls "{name:T}" with the body field "{field:T}" set to "{value:T}"')
def step_call_set(context, caller, name, field, value):
    send(context, caller, name, body_edit=lambda b: b.__setitem__(field, resolve(context, value)))


@when('{caller:T} calls "{name:T}" with the query "{query:T}"')
def step_call_query(context, caller, name, query):
    send(context, caller, name, path_suffix="?" + resolve_query(context, query))


@when('{caller:T} calls "{name:T}" with the correlation id "{value:T}"')
def step_call_corr(context, caller, name, value):
    context.memo["correlation"] = value + "-" + uid()
    send(context, caller, name, headers={"X-Correlation-Id": context.memo["correlation"]})


@when('{caller:T} sends {method:w} to the Contract Manager path "{path:T}"')
def step_raw_path(context, caller, method, path):
    current(context)
    remember(context, http(method, context.cm + resolve(context, path), caller))


@when('the create call carries the terms "{html:T}"')
def step_create_html(context, html):
    c = context.c
    c.html = html.replace("'", '"')
    c.hash = world.sha(c.html)
    remember(context, do_create(context, c))


@when('the offer receipt carries the terms "{html:T}"')
def step_offer_html(context, html):
    c = context.c
    c.html = html.replace("'", '"')
    c.hash = world.sha(c.html)
    remember(context, do_offer(context, c))


@when('the create call carries terms of {size:d} bytes')
def step_create_size(context, size):
    c = context.c
    c.html = "<p>" + "a" * (size - 7) + "</p>"
    c.hash = world.sha(c.html)
    remember(context, do_create(context, c))


@when('the connector runs the existence check')
def step_search(context):
    remember(context, do_search(context, context.c))


@when('the connector creates the usage contract offer')
def step_create(context):
    remember(context, do_create(context, context.c))


@when('the connector delivers the usage contract offer to the Consumer side')
def step_offer(context):
    remember(context, do_offer(context, context.c))


@when('the connector delivers an offer to the UI backend')
def step_ui_offer(context):
    send(context, "contract-manager", "ui offer create")


@when('{user:w} decides {decision:w} on the offer in the UI backend')
def step_decide(context, user, decision):
    remember(context, do_decide(context, context.c, decision, user))


@when('the UI backend calls the Contract Manager to {decision:w} the offer')
def step_cm_decide(context, decision):
    send(context, "ui-backend", decision)


@when('a second {decision:w} arrives while the first accept is still signing')
def step_concurrent(context, decision):
    c = context.c
    context.faulted.add("signer")
    Stubs.mode("signer", "TIMEOUT")
    box = {}

    def first():
        box["first"] = http("PATCH", f"{context.cm}/contractOffers/{c.cn}/accept", "ui-backend")

    t = threading.Thread(target=first)
    t.start()
    # the marker of D42 is set before any neighbour call; the chain hangs for the 5 s read timeout
    time.sleep(1.5)
    remember(context, http("PATCH", f"{context.cm}/contractOffers/{c.cn}/{decision}", "ui-backend"))
    t.join(40)
    context.memo["first"] = box.get("first")


@then('the first accept answers {code:d}')
def step_first(context, code):
    r = context.memo["first"]
    assert r is not None and r.status_code == code, r and f"{r.status_code} {r.text}"


@when('the connector submits the {whose} credential "{variant:T}"')
def step_verify(context, whose, variant):
    remember(context, do_verify(context, context.c, variant))


@when('the connector submits the Consumer credential "{variant:T}" with a correlation id')
def step_verify_corr(context, variant):
    context.memo["correlation"] = "verify-" + uid()
    remember(context, http("PUT", f"{context.cm}/verifications/{context.c.cn}", "connector",
                           headers={"X-Correlation-Id": context.memo["correlation"]},
                           json=context.c.credential(variant)))


@when('the connector submits the same credential again')
def step_verify_again(context):
    remember(context, http("PUT", f"{context.cm}/verifications/{context.c.cn}", "connector",
                           json=context.memo["credential"]))


@when('the connector submits a valid credential and keeps it')
def step_verify_keep(context):
    context.memo["credential"] = context.c.credential()
    remember(context, http("PUT", f"{context.cm}/verifications/{context.c.cn}", "connector",
                           json=context.memo["credential"]))
    ok(context.resp, 200)


@when('the connector submits a credential without "{field:T}"')
def step_verify_without(context, field):
    vc = context.c.credential()
    vc.pop(field)
    remember(context, http("PUT", f"{context.cm}/verifications/{context.c.cn}", "connector", json=vc))


@when('the connector submits a JSON array as the credential')
def step_verify_array(context):
    remember(context, http("PUT", f"{context.cm}/verifications/{context.c.cn}", "connector",
                           json=[context.c.credential()]))


@when('the connector sets the agreement status to {status:w}')
def step_set_status(context, status):
    remember(context, do_status(context, context.c, status))


@when('the connector calls issue')
def step_issue(context):
    remember(context, http("POST", context.cm + agreement_path(context.c, "issue"), "connector"))


@given('automatic signing of the Provider fails because the wallet is in mode {mode:w}')
def step_signing_fails(context, mode):
    # one successful signing first, so that a half-open wallet breaker of an earlier scenario closes
    provider_contract(context, "awaiting confirmation")
    provider_contract(context, "created")
    context.faulted.add("wallet")
    Stubs.mode("wallet", mode)
    ok(do_verify(context, context.c), 200)
    wait_view(context, lambda v: (v.get("validation") or {}).get("result") == "SUCCESS")


@given('the automatic signing retries are used up')
def step_retries(context):
    cn = context.c.cn
    poll(lambda: len(Stubs.matching("wallet", "/credentials", cn)) >= 4, 22, 1)
    count = len(Stubs.matching("wallet", "/credentials", cn))
    assert count >= 4, f"expected the first try and 3 retries to the wallet, saw {count}"
    time.sleep(1)


@when('I wait out the circuit breaker')
def step_breaker_wait(context):
    time.sleep(Cfg.breaker_open + 1)


def issue_when_allowed(context, body=None):
    # no fixed sleep: the record ends after the establishment timeout (E9)
    Stubs.mode("wallet", "OK")
    context.faulted.discard("wallet")

    def attempt():
        r = remember(context, http("POST", context.cm + agreement_path(context.c, "issue"), "connector", json=body))
        return r.status_code != 500

    poll(attempt, Cfg.breaker_open + 2, 1)


@when('the wallet works again and the connector calls issue as soon as the breaker allows')
def step_issue_allowed(context):
    issue_when_allowed(context)


@when('the wallet works again and the connector calls issue with another consumerId as soon as the breaker allows')
def step_issue_other(context):
    body = context.c.create_body()
    body["consumerId"] = "did:web:someone-else.test"
    issue_when_allowed(context, body)


@when('{user:w} performs {action:w} with reason "{reason:T}"')
def step_action(context, user, action, reason):
    remember(context, do_action(context, context.c, action, reason, user))


@when('the counter-party sends {action:w}')
def step_message(context, action):
    remember(context, do_message(context, context.c, action))


@when('the counter-party sends {action:w} with senderId "{sender:T}"')
def step_message_sender(context, action, sender):
    remember(context, do_message(context, context.c, action, sender=resolve(context, sender)))


@when('the counter-party sends {action:w} dated with the offset "{offset:T}"')
def step_message_offset(context, action, offset):
    body = message_body(context.c, action)
    body["occurredAt"] = "2026-12-18T12:20:30" + offset
    remember(context, http("POST", f"{context.cm}/usageContracts/{context.c.cn}/lifecycleMessages",
                           "connector", json=body))


@then('the counter-party received two {action:w} messages with different messageIds')
def step_cp_differ(context, action):
    calls = Stubs.matching("counterparty", f"/usageContracts/{context.c.cn}/lifecycleMessages")
    ids = [c["body"]["messageId"] for c in calls if c["body"].get("action") == action]
    assert len(ids) == 2 and ids[0] != ids[1], ids


@when('the counter-party repeats the same lifecycle message')
def step_message_repeat(context):
    remember(context, http("POST", f"{context.cm}/usageContracts/{context.c.cn}/lifecycleMessages",
                           "connector", json=context.memo["message"]))


@when('the counter-party sends a lifecycle message without "{field:T}"')
def step_message_without(context, field):
    body = message_body(context.c, "REQUEST_REVOCATION")
    body.pop(field)
    remember(context, http("POST", f"{context.cm}/usageContracts/{context.c.cn}/lifecycleMessages",
                           "connector", json=body))


@when('I wait {seconds:d} seconds')
def step_wait(context, seconds):
    time.sleep(seconds)


@when('I keep the usage contract as it is now')
@given('I keep the usage contract as it is now')
def step_keep(context):
    context.memo["kept"] = view(context)


@when('the offer is accepted {times:d} times while the wallet is corrupted')
def step_breaker(context, times):
    # at the Contract Manager, so that the UI backend's own breaker on the Contract Manager plays no part
    context.faulted.add("wallet")
    Stubs.mode("wallet", "CORRUPTED")
    for _ in range(times):
        remember(context, http("PATCH", f"{context.cm}/contractOffers/{context.c.cn}/accept", "ui-backend"))


# ====================================================================== then: responses
@then('the response status is {code:d}')
def step_status(context, code):
    r = context.resp
    assert r.status_code == code, f"expected {code}, got {r.status_code}: {r.text[:900]}"


@then('the response status is not a server error')
def step_no_5xx(context):
    assert context.resp.status_code < 500, f"{context.resp.status_code}: {context.resp.text[:600]}"


@then('the response is the problem {code:d}')
def step_problem(context, code):
    r = context.resp
    assert r.status_code == code, f"expected {code}, got {r.status_code}: {r.text[:900]}"
    assert r.headers.get("Content-Type", "").startswith("application/problem+json"), r.headers.get("Content-Type")
    b = r.json()
    assert b.get("type") == "urn:problem-type:simpl:" + PROBLEM_TYPES[code], b
    assert b.get("status") == code, b
    for field in ("title", "detail", "instance", "correlationId"):
        assert b.get(field), f"problem without {field}: {b}"
    if code == 401:
        assert b["detail"] == "Missing or invalid credentials", b
    if code == 400 and "errors" in b:
        assert all("field" in e and "message" in e for e in b["errors"]), b
    lowered = r.text.lower()
    for leak in ("exception", "org.springframework", "java.", "jdbc", "select ", "stacktrace"):
        assert leak not in lowered, f"internal detail in problem: {r.text[:900]}"


@then('the problem names the field "{field:T}"')
def step_problem_field(context, field):
    errors = context.resp.json().get("errors") or []
    assert any(field.lower() in str(e.get("field", "")).lower() for e in errors), context.resp.text


@then('the problem mentions "{text:T}"')
def step_problem_mentions(context, text):
    assert text.lower() in context.resp.text.lower(), context.resp.text


@then('the problem detail is "{text:T}"')
def step_problem_detail(context, text):
    assert text in str(context.resp.json().get("detail")), context.resp.text


@then('the response has an Allow header')
def step_allow(context):
    assert context.resp.headers.get("Allow"), dict(context.resp.headers)


@then('the response field "{field:T}" is "{value:T}"')
def step_field(context, field, value):
    b = context.resp.json()
    actual = b.get(field)
    assert str(actual).lower() == resolve(context, value).lower(), b


@then('the response echoes the correlation id')
def step_corr(context):
    want = context.memo["correlation"]
    assert context.resp.headers.get("X-Correlation-Id") == want, dict(context.resp.headers)
    b = body_of(context.resp)
    if context.resp.status_code >= 400:
        assert b.get("correlationId") == want, b


@then('the response carries a generated correlation id')
def step_corr_gen(context):
    value = context.resp.headers.get("X-Correlation-Id")
    assert value, dict(context.resp.headers)
    uuid.UUID(value)  # E7: generated as a UUID


@then('the response carries no CORS headers')
def step_cors(context):
    assert not [h for h in context.resp.headers if h.lower().startswith("access-control-")], dict(context.resp.headers)


# ====================================================================== then: stored state
@then('no usage contract is stored for this negotiation')
def step_nothing(context):
    cm = Cfg.api
    r = http("GET", f"{cm}/usageContracts", "writer", params={"contractNegotiationId": context.c.cn})
    ok(r, 200)
    assert r.json()["items"] == [] and r.json()["totalItems"] == 0, r.text


@then('the usage contract has {field:w} "{value:T}"')
def step_has(context, field, value):
    want = resolve(context, value)
    wait_view(context, lambda v: str(v.get(field)) == want)


@then('the usage contract has no {field:w}')
def step_has_not(context, field):
    v = view(context)
    assert field not in v, v


@then('the usage contract has a UTC {field:w}')
def step_has_date(context, field):
    v = wait_view(context, lambda x: x.get(field))
    assert world.DATE_RE.match(v[field]), v[field]


@then('the usage contract shows lifecycle "{lifecycle:T}" and process "{process:T}"')
def step_shows(context, lifecycle, process):
    wait_view(context, lambda v: v.get("lifecycleStatus") == lifecycle and v.get("processStatus") == process)


@then('the overview shows the usage contract with lifecycle "{lifecycle:T}" and process "{process:T}"')
def step_overview(context, lifecycle, process):
    r = http("GET", f"{context.cm}/usageContracts", "reader", params={"contractNegotiationId": context.c.cn})
    ok(r, 200)
    items = r.json()["items"]
    assert len(items) == 1, r.text
    assert (items[0]["lifecycleStatus"], items[0]["processStatus"]) == (lifecycle, process), items[0]


@then('the usage contract is unchanged')
def step_unchanged(context):
    before = context.memo["kept"]
    after = view(context)
    for field in ("lifecycleStatus", "processStatus", "establishmentStatus", "offerStatus", "providerSignatureDate",
                  "consumerSignatureDate", "validation", "lastRequest"):
        assert before.get(field) == after.get(field), f"{field}: {before.get(field)} -> {after.get(field)}"


@then('the validation result becomes "{result:T}"')
def step_result(context, result):
    wait_view(context, lambda v: (v.get("validation") or {}).get("result") == result)


@then('the validation result becomes "{result:T}" with reason "{reason:T}"')
def step_result_reason(context, result, reason):
    v = wait_view(context, lambda v: (v.get("validation") or {}).get("result") == result)
    assert v["validation"].get("rejectionReason") == reason, v["validation"]
    assert world.DATE_RE.match(str(v["validation"].get("validatedAt"))), v["validation"]


@then('the validation detail is "{text:T}"')
def step_vdetail(context, text):
    v = view(context)
    assert text in str(v["validation"].get("detail")), v["validation"]


@then('the offer in the UI backend has status "{status:T}"')
def step_ui_status(context, status):
    r = http("GET", f"{Cfg.ui}/contractOffers/{context.c.cn}", "reader")
    ok(r, 200)
    assert r.json().get("status") == status, r.text


@then('the UI backend has no offer for this negotiation')
def step_ui_none(context):
    r = http("GET", f"{Cfg.ui}/contractOffers/{context.c.cn}", "reader")
    assert r.status_code == 404, f"{r.status_code} {r.text}"


@then('{user:w} sees the available actions include "{action:T}"')
def step_incl(context, user, action):
    v = view(context, user=user)
    assert action in v.get("availableActions", []), v


@then('{user:w} sees the available actions do not include "{action:T}"')
def step_excl(context, user, action):
    v = view(context, user=user)
    assert action not in v.get("availableActions", []), v


@then('{user:w} sees no available actions')
def step_noactions(context, user):
    v = view(context, user=user)
    assert not v.get("availableActions"), v


@then('{user:w} sees exactly the available actions "{actions:T}"')
def step_exact(context, user, actions):
    v = view(context, user=user)
    want = sorted(a.strip() for a in actions.split(",") if a.strip())
    assert sorted(v.get("availableActions", [])) == want, v.get("availableActions")


# ====================================================================== then: neighbour calls
def wait_calls(fn, what):
    found = poll(fn, 10, 0.25)
    assert found, what + " was not recorded by the stub"
    return found


@then('the connector received a "{kind:T}" notification')
def step_notified(context, kind):
    calls = wait_calls(lambda: Stubs.notifications(context.c.cn, kind), kind)
    body = calls[-1]["body"]
    assert body.get("contractNegotiationId") == context.c.cn and world.DATE_RE.match(str(body.get("occurredAt"))), body
    context.memo["notification"] = calls[-1]


@then('the connector received no "{kind:T}" notification')
def step_not_notified(context, kind):
    time.sleep(2)
    assert not Stubs.notifications(context.c.cn, kind), f"unexpected {kind}"


@then('the notification payload field "{field:T}" is "{value:T}"')
def step_payload(context, field, value):
    payload = context.memo["notification"]["body"]["payload"]
    assert str(payload.get(field)).lower() == resolve(context, value).lower(), payload


@then('the notification payload has the fields "{fields:T}"')
def step_payload_fields(context, fields):
    payload = context.memo["notification"]["body"]["payload"]
    missing = [f.strip() for f in fields.split(",") if f.strip() not in payload]
    assert not missing, f"missing {missing} in {payload}"


@then('the connector received the signed decision "{value:T}"')
def step_signed(context, value):
    wait_calls(lambda: Stubs.signed(context.c.cn, value), f"/signed/{value}")


@then('the connector received no signed decision')
def step_nosigned(context):
    time.sleep(2)
    assert not Stubs.signed(context.c.cn, "true") and not Stubs.signed(context.c.cn, "false")


@then('the {neighbour} was called for this negotiation')
def step_called(context, neighbour):
    key = {"VC Issuer": "vc-issuer", "Signer Service": "signer", "wallet": "wallet"}[neighbour]
    path = {"vc-issuer": "/credentials", "signer": "/signatures", "wallet": "/credentials"}[key]
    # the path must END with the operation: /signatures/validation is not a signing call
    wait_calls(lambda: [c for c in Stubs.matching(key, path, context.c.cn)
                        if c["method"] != "GET" and c["path"].split("?")[0].rstrip("/").endswith(path)], neighbour)


@then('the {neighbour} was not asked to sign or store for this negotiation')
def step_notcalled(context, neighbour):
    time.sleep(2)
    key = {"VC Issuer": "vc-issuer", "Signer Service": "signer", "wallet": "wallet"}[neighbour]
    calls = [c for c in Stubs.matching(key, None, context.c.cn) if c["method"] != "GET"
             and not c["path"].rstrip("/").endswith("validation")]
    assert not calls, calls


def vc_of(payload):
    return payload.get("credential", payload)


@then('the signed VC in the notification carries no claim of the other party beyond the contract fields')
def step_no_copy(context):
    vc = vc_of(context.memo["notification"]["body"]["payload"])
    subject = vc["credentialSubject"]
    allowed = {"contractNegotiationId", "assetId", "providerId", "consumerId", "offerHash", "contractAgreementId", "id"}
    assert set(subject) <= allowed, subject
    assert subject["contractNegotiationId"] == context.c.cn and subject["contractAgreementId"] == context.c.ca, subject
    assert "copied-claim-" not in json.dumps(vc), vc


@then('the VC in the notification carries the contract claims of the record')
def step_claims(context):
    c = context.c
    subject = vc_of(context.memo["notification"]["body"]["payload"])["credentialSubject"]
    want = {"contractNegotiationId": c.cn, "assetId": c.asset, "providerId": c.provider,
            "consumerId": c.consumer, "offerHash": c.hash}
    if context.memo["notification"]["body"].get("type") == "USAGE_CONTRACT_SIGNED":
        want["contractAgreementId"] = c.ca
    assert {k: subject.get(k) for k in want} == want, subject


@then('the file is the VC that the Provider signed')
def step_file_provider(context):
    vc = json.loads(context.resp.text)
    assert vc["credentialSubject"].get("contractAgreementId") == context.c.ca and vc.get("id") != context.c.vc_id, vc
    sent = wait_calls(lambda: Stubs.notifications(context.c.cn, "USAGE_CONTRACT_SIGNED"), "USAGE_CONTRACT_SIGNED")
    assert vc == vc_of(sent[-1]["body"]["payload"]), (vc, sent[-1]["body"])


@then('the file is the submitted Provider VC')
def step_file_consumer(context):
    vc = json.loads(context.resp.text)
    assert vc.get("id") == context.c.vc_id, (context.c.vc_id, vc)


@then('the validation refuses the claim mismatch')
def step_mismatch(context):
    v = wait_view(context, lambda x: (x.get("validation") or {}).get("result") in ("REJECTED", "FAILED"))
    result, reason = v["validation"]["result"], v["validation"].get("rejectionReason")
    if result == "REJECTED":  # D16, D17, D38
        assert reason == "PAYLOAD_INTEGRITY_MISMATCH", v["validation"]
        assert v.get("establishmentStatus") == "TERMINATED" and v.get("lifecycleStatus") == "TERMINATED", v
        kind = "NEGOTIATION_TERMINATED"
    else:  # D66
        assert reason == "TECHNICAL_VALIDATION_ERROR", v["validation"]
        kind = "VALIDATION_FAILED"
    sent = wait_calls(lambda: Stubs.notifications(context.c.cn, kind), kind)
    assert sent[-1]["body"]["payload"].get("rejectionReason") == reason, sent[-1]["body"]


@then('the outgoing calls to the connector carry the correlation id')
def step_corr_out(context):
    calls = wait_calls(lambda: Stubs.notifications(context.c.cn), "notification")
    assert calls[-1]["headers"].get("x-correlation-id") == context.memo["correlation"], calls[-1]["headers"]
    assert calls[-1]["headers"].get("traceparent"), calls[-1]["headers"]


@then('the connector was tried {count:d} times for the "{kind:T}" notification')
def step_tries(context, count, kind):
    poll(lambda: len(Stubs.notifications(context.c.cn, kind)) >= count, 25, 1)
    time.sleep(6)
    n = len(Stubs.notifications(context.c.cn, kind))
    assert n == count, f"{n} attempts"


@then('the counter-party received the action "{action:T}"')
def step_cp(context, action):
    def find():
        return [c for c in Stubs.matching("counterparty", f"/usageContracts/{context.c.cn}/lifecycleMessages")
                if isinstance(c["body"], dict) and c["body"].get("action") == action]

    call = wait_calls(find, "lifecycle message")[-1]
    body = call["body"]
    uuid.UUID(body["messageId"])
    assert body.get("senderId") == Cfg.participant and body.get("occurredAt"), body
    if context.memo.get("reason"):
        assert body.get("reason") == context.memo["reason"], body


@then('the counter-party received nothing for this negotiation')
def step_cp_none(context):
    time.sleep(1)
    assert not Stubs.matching("counterparty", f"/usageContracts/{context.c.cn}/")


@then('the counter-party call used its own API key and no inbound key')
def step_cp_key(context):
    calls = wait_calls(lambda: Stubs.matching("counterparty", f"/usageContracts/{context.c.cn}/"), "message")
    headers = calls[-1]["headers"]
    assert headers.get("x-api-key") == Cfg.counterparty_key, "wrong or missing outgoing key"
    for value in headers.values():
        assert str(value) not in Cfg.keys.values(), "an inbound key was sent"


@then('the counter-party received the same messageId twice with version 5')
def step_cp_same(context):
    calls = Stubs.matching("counterparty", f"/usageContracts/{context.c.cn}/lifecycleMessages")
    ids = [c["body"]["messageId"] for c in calls]
    assert len(ids) == 2 and ids[0] == ids[1], ids
    assert uuid.UUID(ids[0]).version == 5, ids


# ====================================================================== overview, offers, search
@given('three Consumer-side usage contracts from one Provider')
def step_three(context):
    tag = f"Paging {uid()}"
    made = []
    for _ in range(3):
        c = Contract("CONSUMER")
        c.provider_name = tag
        context.c = c
        ok(do_offer(context, c), 200)
        made.append(c)
        time.sleep(0.2)
    context.memo["paged"] = (tag, made)


@when('{user:w} lists them with page {page:d} and size {size:d}')
def step_page(context, user, page, size):
    tag, _ = context.memo["paged"]
    remember(context, http("GET", f"{context.cm}/usageContracts", user,
                           params={"providerName": tag, "page": page, "size": size}))
    context.memo["page"] = page, size


@then('the page has {count:d} items, {total:d} in total, newest change first')
def step_paged(context, count, total):
    ok(context.resp, 200)
    b = context.resp.json()
    page, size = context.memo["page"]
    assert (len(b["items"]), b["totalItems"], b["page"], b["size"]) == (count, total, page, size), b
    times = [world.parse_time(i["lastUpdatedDate"]) for i in b["items"]]
    assert times == sorted(times, reverse=True), times
    _, made = context.memo["paged"]
    expected = [c.cn for c in reversed(made)][page * size:page * size + size]
    assert [i["contractNegotiationId"] for i in b["items"]] == expected, b


def resolve_query(context, query):
    c = context.c
    if c:
        query = (query.replace("{resource-upper}", c.resource_name.upper())
                 .replace("{resource-part}", c.resource_name[-12:])
                 .replace("{providername-part}", c.provider_name[-12:].upper()))
    return resolve(context, query)


@then('the list holds exactly this usage contract')
def step_list_exact(context):
    ok(context.resp, 200)
    b = context.resp.json()
    assert [i["contractNegotiationId"] for i in b["items"]] == [context.c.cn] and b["totalItems"] == 1, b


@then('the list includes this usage contract')
def step_list_incl(context):
    b = context.resp.json()
    assert context.c.cn in [i["contractNegotiationId"] for i in b["items"]], b


@then('the list is empty')
def step_list_empty(context):
    ok(context.resp, 200)
    b = context.resp.json()
    assert b["items"] == [] and b["totalItems"] == 0, b


def listed(context):
    b = context.resp.json()
    return b["items"][0] if "items" in b else b


def check_columns(context):
    c, item = context.c, listed(context)
    for field, want in {"contractNegotiationId": c.cn, "resourceDescriptionId": c.asset,
                        "resourceName": c.resource_name, "consumerName": c.consumer_name,
                        "providerName": c.provider_name}.items():
        assert item.get(field) == want, (field, item)
    assert item.get("lifecycleStatus") and item.get("processStatus"), item
    assert None not in item.values(), "fields without a value must be left out: %s" % item
    return item


@then('the listed usage contract has its identity, names, statuses and expiration date')
def step_cols(context):
    item = check_columns(context)
    assert world.DATE_RE.match(str(item.get("expirationDate"))), item


@then('the listed usage contract has its identity, names, statuses and no expiration date')
def step_cols_no(context):
    item = check_columns(context)
    assert "expirationDate" not in item, item


@then('the listed usage contract has lifecycleStatus "{lifecycle:T}" and processStatus "{process:T}"')
def step_listed_state(context, lifecycle, process):
    item = listed(context)
    assert (item["lifecycleStatus"], item["processStatus"]) == (lifecycle, process), item


UI_FIELDS = {"humanReadable", "hash", "status", "contractNegotiationId", "createdDate", "lastUpdatedDate"}


def check_ui_offer(offer):
    assert UI_FIELDS <= set(offer), offer
    assert not ({"contractData", "humanReadableData", "hashData"} & set(offer)), offer
    assert world.DATE_RE.match(offer["createdDate"]) and world.DATE_RE.match(offer["lastUpdatedDate"]), offer


@then('the response is a UI offer with the decided fields')
def step_ui_offer_fields(context):
    offer = context.resp.json()
    check_ui_offer(offer)
    c = context.c
    assert (offer["humanReadable"], offer["hash"], offer["contractNegotiationId"]) == (c.html, c.hash, c.cn), offer


@then('the response is a page of UI offers')
def step_ui_page(context):
    b = context.resp.json()
    assert {"items", "page", "size", "totalItems"} <= set(b), b
    assert b["totalItems"] >= 1 and len(b["items"]) <= 100, b
    for offer in b["items"]:
        check_ui_offer(offer)


@then('the UI backend list shows this offer with status "{status:T}"')
def step_ui_list_status(context, status):
    page = 0
    while True:
        r = http("GET", f"{Cfg.ui}/contractOffers", "reader", params={"page": page, "size": 100})
        ok(r, 200)
        items = r.json()["items"]
        for offer in items:
            if offer["contractNegotiationId"] == context.c.cn:
                assert offer["status"] == status, offer
                return
        page += 1
        assert items and page < 200, "offer not listed"


@then('the offer URL points at the front end page of this negotiation')
def step_offer_url(context):
    assert context.resp.json() == {"offerUrl": f"{Cfg.frontend}/contractOffers/{context.c.cn}"}, context.resp.text


def search_items(context):
    ok(context.resp, 200)
    b = context.resp.json()
    assert {"items", "page", "size", "totalItems"} <= set(b), b
    return b


@then('the agreements search page holds exactly this usage contract')
def step_as_exact(context):
    b = search_items(context)
    assert b["totalItems"] == 1 and b["items"][0]["contractAgreementId"] == context.c.ca, b
    assert b["items"][0]["consumerId"] == context.c.consumer, b


@then('the agreements search page has {count:d} items')
def step_as_count(context, count):
    b = search_items(context)
    assert len(b["items"]) == count and b["totalItems"] == count, b


@given('three active Provider-side usage contracts for one Consumer')
def step_three_active(context):
    consumer = f"did:web:billing-{uid()}.test"
    ids = sorted((str(uuid.uuid4()) for _ in range(3)), reverse=True)  # created in descending order
    made = []
    for agreement in ids:
        c = Contract("PROVIDER", consumer=consumer)
        c.ca = agreement
        provider_contract(context, "active", c)
        made.append(c)
    context.memo["billing"] = made


def agreements_search(context, body, **params):
    remember(context, http("POST", f"{context.cm}/agreements/search", "connector", json=body, params=params))
    return search_items(context)


@then('the agreements search pages of size {size:d} hold them in ascending agreement id order')
def step_as_paged(context, size):
    made = context.memo["billing"]
    want = sorted(c.ca for c in made)
    got = []
    for page in (0, 1):
        b = agreements_search(context, {"consumerId": made[0].consumer}, page=page, size=size)
        assert (b["page"], b["size"], b["totalItems"]) == (page, size, 3), b
        got.append([i["contractAgreementId"] for i in b["items"]])
    assert got == [want[:size], want[size:]], (got, want)


@then('the agreements search filters are exact and combined with AND')
def step_as_filters(context):
    a, b = context.memo["billing"][:2]
    cases = [({"contractDefinitionId": a.cd}, [a]), ({"assetId": b.asset}, [b]),
             ({"providerId": a.provider}, context.memo["billing"]),
             ({"contractDefinitionId": a.cd, "assetId": b.asset}, []),
             ({"providerId": "did:web:nobody.test"}, [])]
    for extra, expected in cases:
        body = dict(extra, consumerId=a.consumer)
        page = agreements_search(context, body)
        assert sorted(i["contractAgreementId"] for i in page["items"]) == sorted(c.ca for c in expected), (body, page)
        assert page["totalItems"] == len(expected), (body, page)


# ====================================================================== waits and timeouts
@when('I wait until the offer timeout has passed')
def step_wait_offer(context):
    time.sleep(Cfg.offer_timeout + 8)


@when('I wait until the establishment timeout has passed')
def step_wait_establishment(context):
    time.sleep(Cfg.establishment_timeout + 8)


@then('the offer in the UI backend becomes "{status:T}"')
def step_ui_becomes(context, status):
    def probe():
        r = http("GET", f"{Cfg.ui}/contractOffers/{context.c.cn}", "reader")
        return r.status_code == 200 and r.json().get("status") == status

    assert poll(probe, 20), f"offer did not become {status}"


# ====================================================================== validation, files
@then('the response has no validation result')
def step_noresult(context):
    b = context.resp.json()
    assert "validation" not in b and "result" not in b, b


@then('the wallet holds the Provider-signed usage contract')
def step_wallet_holds(context):
    wait_calls(lambda: [c for c in Stubs.matching("wallet", "/credentials", context.c.vc_id) if c["method"] != "GET"],
               "storing the Provider VC")


@then('the usage contract expires when the Provider VC ends')
def step_expires(context):
    v = view(context)
    assert world.parse_time(v["expirationDate"]) == world.parse_time(context.c.vc_valid_until), v


@then('the response is the signed VC as "{media:T}"')
def step_file(context, media):
    r = context.resp
    assert r.headers.get("Content-Type", "").startswith(media), r.headers.get("Content-Type")
    vc = json.loads(r.text)
    assert vc["credentialSubject"]["contractNegotiationId"] == context.c.cn, vc
    assert "issuer" in vc and "proof" in vc, vc


@then('the response field "{field:T}" is a UTC time')
def step_utc(context, field):
    assert world.DATE_RE.match(str(context.resp.json().get(field))), context.resp.text


@then('the response field "{field:T}" is a UTC time when present')
def step_utc_opt(context, field):
    value = context.resp.json().get(field)
    assert value is None or world.DATE_RE.match(value), context.resp.text


# ====================================================================== lifecycle
@then('the usage contract keeps the last request "{action:T}" by "{by:T}"')
def step_last(context, action, by):
    last = view(context).get("lastRequest") or {}
    assert last.get("action") == action and last.get("requestedBy") == by, last
    assert world.DATE_RE.match(str(last.get("requestedDate"))), last


@then('the last request reason is returned as given')
def step_last_reason(context):
    assert view(context)["lastRequest"]["reason"] == context.memo["reason"]


@then('the counter-party received no new message')
def step_cp_no_new(context):
    before = context.memo.get("reason")
    time.sleep(1)
    calls = Stubs.matching("counterparty", f"/usageContracts/{context.c.cn}/")
    sent = [c for c in calls if before and isinstance(c["body"], dict) and c["body"].get("reason") == before]
    assert not sent, sent


# ====================================================================== consent
@then('the details show the consent assertion with status "{status:T}" and its manage URL')
def step_consent_view(context, status):
    v = view(context)
    c = context.c
    assert v.get("consentAssertion") == {"consentAssertionId": c.consent_id, "status": status,
                                         "manageUrl": f"{Cfg.consent_ui}/consentAssertions/{c.consent_id}"}, v


# ====================================================================== documents
def upload(context, name, content, media, user="writer"):
    context.memo.update(content=content, name=name, media=media)
    return remember(context, http("POST", f"{context.cm}/contractClauseDocuments", user,
                                  files={"file": (name, content, media)}, timeout=60))


def document(kind, tag):
    return {"pdf": (f"c-{tag}.pdf", world.pdf_bytes(tag), "application/pdf"),
            "txt": (f"c-{tag}.txt", f"clauses {tag}\n".encode(), "text/plain"),
            "docx": (f"c-{tag}.docx", world.docx_bytes(tag), world.DOCX)}[kind]


@when('{user:w} uploads a {kind:w} document')
def step_upload(context, user, kind):
    upload(context, *document(kind, uid()), user=user)


@when('{user:w} uploads the same {kind:w} document twice')
def step_upload_twice(context, user, kind):
    doc = document(kind, uid())
    first = ok(upload(context, *doc, user=user), 201).json()
    second = ok(upload(context, *doc, user=user), 201).json()
    context.memo["two"] = first, second


@then('the two uploads have different document ids and the same hash')
def step_two(context):
    a, b = context.memo["two"]
    assert a["documentId"] != b["documentId"] and a["hash"] == b["hash"], (a, b)
    assert a["documentReference"] != b["documentReference"], (a, b)


@then('the response is the metadata of the uploaded document')
def step_meta(context):
    b, m = context.resp.json(), context.memo
    uuid.UUID(b["documentId"])
    assert b["documentName"] == m["name"] and b["mediaType"] == m["media"], b
    assert b["hash"] == world.sha(m["content"]) and b["hashAlgorithm"] == "SHA-256", b
    assert b["documentReference"] == f"/contract/v1/contractClauseDocuments/{b['documentId']}", b


@then('the response does not contain the document content')
def step_nocontent(context):
    assert set(context.resp.json()) <= {"documentId", "documentName", "mediaType", "hash", "hashAlgorithm",
                                        "documentReference"}, context.resp.text


@when('{user:w} uploads a png image')
def step_png(context, user):
    upload(context, "x.png", b"\x89PNG\r\n\x1a\n" + b"\x00" * 64, "image/png", user)


@when('{user:w} uploads text declared as pdf')
def step_txtpdf(context, user):
    upload(context, "x.pdf", b"just plain text", "application/pdf", user)


@when('{user:w} uploads a pdf declared as text')
def step_pdftxt(context, user):
    upload(context, "x.txt", world.pdf_bytes("x"), "text/plain", user)


@when('{user:w} uploads an empty text file')
def step_empty(context, user):
    upload(context, "x.txt", b"", "text/plain", user)


@when('{user:w} uploads no file part')
def step_nopart(context, user):
    remember(context, http("POST", f"{context.cm}/contractClauseDocuments", user,
                           files={"other": ("x.txt", b"abc", "text/plain")}))


@when('{user:w} uploads a text document of {size:d} bytes')
def step_bigdoc(context, user, size):
    upload(context, "big.txt", b"a" * size, "text/plain", user)


@when('{user:w} sends a JSON body to the upload')
def step_jsonupload(context, user):
    remember(context, http("POST", f"{context.cm}/contractClauseDocuments", user, json={"file": "x"}))


# ====================================================================== statistics
def statistics(context):
    r = ok(http("GET", f"{context.cm}/reporting/contractStatistics", "monitoring"), 200)
    return {e["status"]: e["count"] for e in r.json()["usageContractsByStatus"]}


@given('I have the current usage contract statistics')
def step_stats_before(context):
    context.memo["stats"] = statistics(context)


@then('the statistics list the five statuses in order')
def step_stats_order(context):
    b = context.resp.json()
    entries = b["usageContractsByStatus"]
    assert [e["status"] for e in entries] == ["INITIATED", "CREATED", "FINALIZING", "FINALIZED", "TERMINATED"], b
    assert all(isinstance(e["count"], int) and e["count"] >= 0 for e in entries), b
    assert world.DATE_RE.match(str(b.get("generatedDate"))), b


@then('the statistics grew by at least "{spec:T}"')
def step_stats_grew(context, spec):
    # Older INITIATED or CREATED records may be timed out meanwhile (D41), so only those two may lag.
    now = {e["status"]: e["count"] for e in context.resp.json()["usageContractsByStatus"]}
    before = context.memo["stats"]
    for part in spec.split(","):
        status, n = part.split("=")
        if status in ("FINALIZED", "TERMINATED"):
            assert now[status] - before[status] >= int(n), (status, before, now)
        else:
            assert now[status] >= int(n), (status, before, now)


# ====================================================================== security, health
@when('an expired token calls the usage contract list')
def step_expired(context):
    value = world.fresh_token("cm-writer")
    time.sleep(125)  # 60 s lifespan (E2) plus a possible 60 s validator skew
    remember(context, http("GET", f"{context.cm}/usageContracts", headers={"Authorization": "Bearer " + value}))


@when('anyone asks the health of the {service:T}')
def step_health(context, service):
    urls = {"Contract Manager": Cfg.health, "UI backend": Cfg.ui_health,
            "Contract Manager without its store": Cfg.store_down.split("/contract/")[0] + "/health"}
    remember(context, http("GET", urls[service]))


@then('the health is UP with the liveness and readiness groups and no details')
def step_health_up(context):
    ok(context.resp, 200)
    b = context.resp.json()
    # D52 fixes the content (overall and group status), not the JSON shape of the groups
    named = set(b.get("groups", [])) | set(b.get("components", {})) | set(b)
    assert b["status"] == "UP" and {"liveness", "readiness"} <= named, b
    for group in ("liveness", "readiness"):  # check a group's status where the answer carries one
        entry = b.get("components", {}).get(group) or b.get(group)
        if isinstance(entry, dict):
            assert entry.get("status") == "UP", b
    text = json.dumps(b).lower()
    for hidden in ('"details"', '"db"', "database", "diskspace", '"ssl"'):
        assert hidden not in text, b


@then('the health is not UP')
def step_health_down(context):
    b = body_of(context.resp) or {}
    assert context.resp.status_code != 200 or b.get("status") != "UP", context.resp.text


@when('a browser from another origin asks for the usage contract list')
def step_origin(context):
    remember(context, http("GET", f"{context.cm}/usageContracts", "reader", headers={"Origin": "http://evil.test"}))


# ====================================================================== notifications topic (D20)
def read_topic(cn, timeout, stop_when_found=True):
    """Read the whole notifications topic and return the records that name this negotiation."""
    from kafka import KafkaConsumer, TopicPartition

    consumer = KafkaConsumer(bootstrap_servers=Cfg.kafka, enable_auto_commit=False, group_id=None)
    found, end = [], time.time() + timeout
    try:
        partitions = None
        while time.time() < end:
            if not partitions:
                ids = consumer.partitions_for_topic(Cfg.topic)
                if not ids:
                    time.sleep(0.5)
                    continue
                partitions = [TopicPartition(Cfg.topic, p) for p in ids]
                consumer.assign(partitions)
                consumer.seek_to_beginning(*partitions)
            for records in consumer.poll(timeout_ms=500).values():
                for rec in records:
                    if cn.encode() in (rec.value or b""):
                        found.append(rec)
            if found and stop_when_found:
                break
    finally:
        consumer.close()
    return found


@then('an email notification for this negotiation is published')
def step_email_pub(context):
    records = read_topic(context.c.cn, 12)
    assert records, "no notification on the topic"
    context.memo["record"] = records[0]


@then('the email notification carries the correlation id of the request')
def step_email_corr(context):
    headers = {k: (v or b"").decode() for k, v in context.memo["record"].headers}
    assert headers.get("ce_correlationid") == context.memo["correlation"], headers


@then('only one email notification for this negotiation is published')
def step_email_one(context):
    time.sleep(3)
    records = read_topic(context.c.cn, 5, stop_when_found=False)
    assert len(records) == 1, f"{len(records)} notifications"


@then('no email notification for this negotiation is published')
def step_email_none(context):
    time.sleep(3)
    assert not read_topic(context.c.cn, 5, stop_when_found=False)


@then('the email notification is addressed to the Consumer and names the reason "{reason:T}"')
def step_email_body(context, reason):
    data = json.loads(context.memo["record"].value)
    cn = context.c.cn
    assert set(data) <= {"channel", "to", "cc", "subject", "message"}, data
    assert data["channel"] == "EMAIL" and data["to"] == [context.memo["email"]] and data.get("cc") == [], data
    assert data["subject"] == "Usage contract offer could not be validated", data
    assert data["message"] == (
        f"The signed usage contract offer for contract negotiation {cn} could not be validated by the Provider. "
        f"Reason: {reason}. The contract establishment cannot continue with this signed offer."), data


@then('the email notification is a CloudEvent with the correlation id')
def step_cloudevent(context):
    headers = {k: (v or b"").decode() for k, v in context.memo["record"].headers}
    assert headers.get("ce_specversion") == "1.0", headers
    assert headers.get("ce_source") == "contract-manager", headers
    assert headers.get("ce_type") == "eu.simpl.contract.notification.email.v1", headers
    assert uuid.UUID(headers["ce_id"]).version == 7, headers
    assert headers.get("ce_time") and headers.get("ce_correlationid"), headers
    content_type = headers.get("content-type") or headers.get("ce_datacontenttype", "")
    assert "application/json" in content_type, headers


# ====================================================================== small additions
@then('the usage contract list has nothing with this resource name')
def step_nothing_name(context):
    r = ok(http("GET", f"{Cfg.api}/usageContracts", "writer",
                params={"resourceName": context.c.resource_name}), 200)
    assert r.json()["items"] == [] and r.json()["totalItems"] == 0, r.text


@given('the {what:w} id of the connector call is "{value:T}"')
def step_bad_id(context, what, value):
    setattr(context.c, {"agreement": "ca", "definition": "cd"}[what], value)


@when('the UI backend receives the terms "{html:T}"')
def step_ui_terms(context, html):
    html = html.replace("'", '"')
    remember(context, http("POST", f"{Cfg.ui}/contractOffers/{context.c.cn}", "contract-manager",
                           json={"humanReadable": html, "hash": world.sha(html)}))


@then('the response names the active usage contract')
def step_active_named(context):
    b, first = context.resp.json(), context.others["first"]
    assert b.get("contractAgreementId") == first.ca and b.get("contractDefinitionId") == first.cd, b
