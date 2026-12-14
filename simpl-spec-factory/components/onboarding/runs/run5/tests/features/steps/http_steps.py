"""Calls and response checks (generic). Paths are relative to the user's prefix: '/v1/...', '/tier1/v2/...'."""
import json
import re
import time

import requests
from behave import step

from _shared import R, as_text, backend_base, body_from, config, field, last
from onb import auth, http, stubs

# D4 as settled: type urn:problem-type:simpl:<upstream name>. Step texts may use the glossary's older
# names; they map to the upstream type of the same status.
PROBLEM_TYPES = {
    "badRequest": "badRequest", "invalidInput": "badRequest", "preconditionNotMet": "badRequest",
    "operationNotPermitted": "badRequest",
    "notFound": "notFound", "resourceNotFound": "notFound",
    "conflict": "conflict", "duplicateResource": "conflict", "resourceInUse": "conflict",
    "invalidState": "conflict", "authenticationMethodNotAllowed": "conflict",
    "unprocessableEntity": "unprocessableEntity",
}
TYPE_PREFIX = "urn:problem-type:simpl:"
TYPED_CODES = (400, 404, 409, 422)
INTERNALS = re.compile(r"(\bat [a-z]+\.[a-z0-9_.]+\(|Exception\b|org\.springframework|java\.lang|"
                       r"org\.hibernate|SQLState|PSQLException|\bselect \w+ from\b)", re.I)


def _send(context, user, method, path, body=http.NO_BODY, raw=None, content_type=None, headers=None,
          base=None, token=None):
    path = R(context, path)
    context.response = http.call(user, method, path, body=body, raw=raw, content_type=content_type,
                                 headers=headers, base=base, token=token)
    return context.response


# ---------------------------------------------------------------- sending

@step('{user:U} sends {method:M} "{path:Q}"')
def send_plain(context, user, method, path):
    _send(context, user, method, path)


@step('{user:U} sends {method:M} "{path:Q}" with the body')
@step('{user:U} sends {method:M} "{path:Q}" with body')
@step('{user:U} sends {method:M} "{path:Q}" with body:')
def send_body(context, user, method, path):
    _send(context, user, method, path, body=body_from(context, context.text))


@step('{user:U} sends {method:M} "{path:Q}" with the JSON null body')
def send_null(context, user, method, path):
    _send(context, user, method, path, body=None)


@step('{user:U} sends {method:M} "{path:Q}" with the raw body "{raw:Q}" and the content type "{ctype:Q}"')
def send_raw(context, user, method, path, raw, ctype):
    _send(context, user, method, path, raw=R(context, raw), content_type=ctype)


@step('{user:U} sends {method:M} "{path:Q}" with the body and the content type "{ctype:Q}"')
def send_raw_doc(context, user, method, path, ctype):
    _send(context, user, method, path, raw=R(context, context.text), content_type=ctype)


@step('{user:U} sends {method:M} "{path:Q}" with the body and no content type')
def send_no_ctype(context, user, method, path):
    _send(context, user, method, path, raw=R(context, context.text), content_type=None)


@step('{user:U} sends {method:M} "{path:Q}" with the header "{name:Q}" set to "{value:Q}"')
def send_header(context, user, method, path, name, value):
    _send(context, user, method, path, headers={name: R(context, value)})


@step('{user:U} sends {method:M} "{path:Q}" with the header "{name:Q}" set to "{value:Q}" and the body')
def send_header_body(context, user, method, path, name, value):
    _send(context, user, method, path, body=body_from(context, context.text), headers={name: R(context, value)})


@step('{user:U} sends {method:M} "{path:Q}" with the traceparent "{tp:Q}" and the body')
def send_traceparent(context, user, method, path, tp):
    _send(context, user, method, path, body=body_from(context, context.text), headers={"traceparent": R(context, tp)})


@step('a caller without a token sends {method:M} "{path:Q}"')
def send_anonymous(context, method, path):
    _send(context, "anonymous", method, path, base=config.MANAGEMENT_API_URL)


@step('a caller without a token sends {method:M} "{path:Q}" with the body')
def send_anonymous_body(context, method, path):
    _send(context, "anonymous", method, path, body=body_from(context, context.text), base=config.MANAGEMENT_API_URL)


@step('a caller without a token sends {method:M} "{path:Q}" on the applicant prefix')
def send_anonymous_applicant(context, method, path):
    _send(context, "anonymous", method, path, base=config.APPLICANT_API_URL)


@step('{user:U} sends {method:M} "{path:Q}" with a forged token')
def send_forged(context, user, method, path):
    _send(context, user, method, path, token=auth.forged_token(user))


@step('{user:U} sends {method:M} "{path:Q}" with an unsigned token')
def send_unsigned(context, user, method, path):
    _send(context, user, method, path, token=auth.unsigned_token(user))


@step('{user:U} sends {method:M} "{path:Q}" on the {prefix} prefix')
def send_on_prefix(context, user, method, path, prefix):
    base = config.APPLICANT_API_URL if prefix.lower() == "applicant" else config.MANAGEMENT_API_URL
    _send(context, user, method, path, base=base)


@step('{user:U} sends {method:M} "{path:Q}" to the {backend} backend')
def send_backend(context, user, method, path, backend):
    _send(context, user, method, path, base=backend_base(backend))


@step('{user:U} sends {method:M} "{path:Q}" to the {backend} backend with the body')
def send_backend_body(context, user, method, path, backend):
    _send(context, user, method, path, body=body_from(context, context.text), base=backend_base(backend))


# ---------------------------------------------------------------- status and problem

@step('the response status is {code:d}')
def status_is(context, code):
    resp = last(context)
    assert resp.status == code, f"expected {code}, got {resp!r}"


@step('the response status is not {code:d}')
def status_is_not(context, code):
    resp = last(context)
    assert resp.status != code, f"did not expect {code}: {resp!r}"


@step('the response status is a server error')
def status_server_error(context):
    resp = last(context)
    assert 500 <= resp.status <= 599, f"expected a 5xx, got {resp!r}"


@step('the response status is a client error')
def status_client_error(context):
    resp = last(context)
    assert 400 <= resp.status <= 499, f"expected a 4xx, got {resp!r}"


def _check_problem(context, code, kind=None):
    resp = last(context)
    assert resp.status == code, f"expected {code}, got {resp!r}"
    assert resp.content_type == "application/problem+json", f"expected application/problem+json, got {resp!r}"
    body = resp.json
    assert isinstance(body, dict), f"problem body is not a JSON object: {resp!r}"
    if "status" in body:
        assert body["status"] == code, f"problem status {body.get('status')} differs from {code}"
    ptype = body.get("type")
    if kind:
        want = PROBLEM_TYPES.get(kind)
        assert want, f"step uses an unknown problem kind {kind}"
        assert ptype == TYPE_PREFIX + want, f"expected type {TYPE_PREFIX + want}, got {ptype}: {resp!r}"
    elif code in TYPED_CODES:
        # D4 settled: upstream types for these codes; other codes (403, 405, 406, 413, 415, 5xx) only
        # need the problem media type, their type is not fixed by a decision (D62 for 405 and 406)
        assert isinstance(ptype, str) and ptype.startswith(TYPE_PREFIX), f"type is not a simpl URN: {resp!r}"


@step('the response is a problem with status {code:d}')
def problem_status(context, code):
    _check_problem(context, code)


@step('the response is a problem "{kind:Q}" with status {code:d}')
def problem_kind(context, kind, code):
    _check_problem(context, code, kind)


@step('the gateway refuses the call with status {code:d}')
def gateway_refuses(context, code):
    """401 and 403 that the Tier 1 gateway answers itself (E2): only the status is fixed (CORRECTIONS)."""
    resp = last(context)
    assert resp.status == code, f"expected {code}, got {resp!r}"


@step('the problem detail contains "{text:Q}"')
def problem_detail(context, text):
    body = last(context).json or {}
    detail = str(body.get("detail") or "")
    assert R(context, text).lower() in detail.lower(), f"detail '{detail}' lacks '{text}'"


@step('the problem title is "{text:Q}"')
def problem_title(context, text):
    body = last(context).json or {}
    assert str(body.get("title") or "") == R(context, text), f"title is '{body.get('title')}'"


@step('the problem title or detail contains "{text:Q}"')
def problem_mentions(context, text):
    body = last(context).json or {}
    blob = (str(body.get("title") or "") + " " + str(body.get("detail") or "")).lower()
    assert R(context, text).lower() in blob, f"neither title nor detail contains '{text}': {body}"


@step('the response reveals no internals')
def no_internals(context):
    resp = last(context)
    m = INTERNALS.search(resp.text or "")
    assert not m, f"the body reveals internals ({m.group(0)}): {resp.text[:400]}"


@step('the response content type is "{ctype:Q}"')
def content_type_is(context, ctype):
    assert last(context).content_type == ctype, f"content type {last(context).content_type}"


@step('the response header "{name:Q}" is present')
def header_present(context, name):
    assert name in last(context).headers, f"no header {name}: {dict(last(context).headers)}"


@step('the response header "{name:Q}" contains "{text:Q}"')
def header_contains(context, name, text):
    value = last(context).headers.get(name) or ""
    assert R(context, text).lower() in value.lower(), f"{name}: '{value}'"


@step('the response body is empty')
def body_empty(context):
    assert not (last(context).text or "").strip(), f"body: {last(context).text[:300]}"


# ---------------------------------------------------------------- fields

def _resp_field(context, path):
    return field(last(context).json, R(context, path))


@step('the response field "{path:Q}" is "{value:Q}"')
def field_is(context, path, value):
    actual = _resp_field(context, path)
    assert as_text(actual) == R(context, value), f"{path} is {as_text(actual)!r}, expected {R(context, value)!r}"


@step('the response field "{path:Q}" is "{value:Q}" ignoring case')
def field_is_ci(context, path, value):
    actual = as_text(_resp_field(context, path))
    assert actual.lower() == R(context, value).lower(), f"{path} is {actual!r}"


@step('the response field "{path:Q}" is one of "{values:Q}"')
def field_one_of(context, path, values):
    actual = as_text(_resp_field(context, path))
    allowed = [v.strip() for v in R(context, values).split(",")]
    assert actual in allowed, f"{path} is {actual!r}, not one of {allowed}"


@step('the response field "{path:Q}" differs from "{value:Q}"')
def field_differs(context, path, value):
    actual = as_text(_resp_field(context, path))
    assert actual != R(context, value), f"{path} is still {actual!r}"


@step('the response field "{path:Q}" contains "{text:Q}"')
def field_contains(context, path, text):
    actual = as_text(_resp_field(context, path))
    assert R(context, text) in actual, f"{path} = {actual!r} lacks {R(context, text)!r}"


@step('the response field "{path:Q}" matches "{regex:Q}"')
def field_matches(context, path, regex):
    actual = as_text(_resp_field(context, path))
    assert re.fullmatch(regex, actual), f"{path} = {actual!r} does not match {regex}"


@step('the response field "{path:Q}" is present')
def field_present(context, path):
    try:
        _resp_field(context, path)
    except KeyError:
        raise AssertionError(f"{path} is absent: {last(context).text[:500]}")


@step('the response field "{path:Q}" is absent')
def field_absent(context, path):
    try:
        value = _resp_field(context, path)
    except KeyError:
        return
    raise AssertionError(f"{path} is present: {value!r}")


@step('the response field "{path:Q}" is absent or null')
def field_absent_or_null(context, path):
    try:
        value = _resp_field(context, path)
    except KeyError:
        return
    assert value is None, f"{path} is {value!r}"


@step('the response field "{path:Q}" is not empty')
def field_not_empty(context, path):
    value = _resp_field(context, path)
    assert value not in (None, "", [], {}), f"{path} is empty: {value!r}"


def _list(context, path):
    value = last(context).json if path == "" else _resp_field(context, path)
    assert isinstance(value, list), f"{path or 'body'} is not a list: {str(value)[:300]}"
    return value


def _item_matches(item, fld, value):
    try:
        return as_text(field(item, fld)) == value
    except KeyError:
        return False


@step('the response list "{path:Q}" has an item with "{fld:Q}" "{value:Q}"')
@step('the response list "{path:Q}" has an item with "{fld:Q}" equal to "{value:Q}"')
def list_has(context, path, fld, value):
    items = _list(context, R(context, path))
    want = R(context, value)
    assert any(_item_matches(i, fld, want) for i in items), f"no item with {fld}={want} in {str(items)[:600]}"


@step('the response list "{path:Q}" has no item with "{fld:Q}" "{value:Q}"')
def list_has_not(context, path, fld, value):
    items = _list(context, R(context, path))
    want = R(context, value)
    assert not any(_item_matches(i, fld, want) for i in items), f"an item has {fld}={want}"


@step('the response list "{path:Q}" has {n:d} items')
@step('the response list "{path:Q}" has {n:d} item')
def list_count(context, path, n):
    items = _list(context, R(context, path))
    assert len(items) == n, f"{len(items)} items: {str(items)[:400]}"


@step('the response list "{path:Q}" is empty')
def list_empty(context, path):
    items = _list(context, R(context, path))
    assert items == [], f"not empty: {str(items)[:400]}"


@step('the response list "{path:Q}" is not empty')
def list_not_empty(context, path):
    assert _list(context, R(context, path)), "the list is empty"


@step('every item of the response list "{path:Q}" has "{fld:Q}" "{value:Q}"')
def list_all(context, path, fld, value):
    items = _list(context, R(context, path))
    want = R(context, value)
    bad = [i for i in items if not _item_matches(i, fld, want)]
    assert not bad, f"{len(bad)} items differ, first: {str(bad[0])[:300]}"


@step('every item of the response list "{path:Q}" has the field "{fld:Q}"')
def list_all_field(context, path, fld):
    items = _list(context, R(context, path))
    for i in items:
        try:
            field(i, fld)
        except KeyError:
            raise AssertionError(f"item without {fld}: {str(i)[:300]}")


@step('the response list "{path:Q}" holds exactly the values "{values:Q}" in the field "{fld:Q}"')
def list_exact_values(context, path, values, fld):
    items = _list(context, R(context, path))
    got = sorted(as_text(field(i, fld)) for i in items)
    want = sorted(v.strip() for v in R(context, values).split(","))
    assert got == want, f"{fld} values {got}, expected {want}"


@step('the response list "{path:Q}" is sorted by "{fld:Q}" {order}')
def list_sorted(context, path, fld, order):
    items = _list(context, R(context, path))
    values = [as_text(field(i, fld)) for i in items]
    want = sorted(values, reverse=(order == "descending"))
    assert values == want, f"not {order}: {values}"


@step('I save the response field "{path:Q}" as "{name:Q}"')
def save_field(context, path, name):
    context.saved[name] = _resp_field(context, path)


@step('I save the response as "{name:Q}"')
def save_response(context, name):
    context.saved[name] = last(context).json


@step('{n:d} seconds have passed')
@step('{n:d} second has passed')
def wait_seconds(context, n):
    time.sleep(n)


# ---------------------------------------------------------------- health (NFR-07, MACH-08, D30)

def _health(base):
    """Actuator health of a backend (D30: the actuator path of the replicated image; /health as fallback)."""
    for path in ("/actuator/health", "/health"):
        try:
            resp = requests.get(base + path, timeout=config.HTTP_TIMEOUT)
        except requests.RequestException as exc:
            raise AssertionError(f"health of {base} not reachable: {exc}")
        if resp.status_code != 404:
            return resp
    return resp


@step('I read the health of the {backend} backend')
def read_health(context, backend):
    base = config.MANAGEMENT_URL if backend.lower() == "main" else backend_base(backend)
    resp = _health(base)
    context.health = resp
    try:
        context.health_json = resp.json()
    except ValueError:
        context.health_json = {}


@step('the health status is "{status:Q}"')
def health_status(context, status):
    got = (context.health_json or {}).get("status")
    assert got == status, f"health {context.health.status_code} {context.health.text[:300]}"
    if status == "UP":
        assert context.health.status_code == 200, f"health answered {context.health.status_code}"
    if status == "DOWN":
        assert context.health.status_code == 503, f"health DOWN answered {context.health.status_code}"


# ---------------------------------------------------------------- accounts

@step('the token of {user:U} can no longer be fetched within {n:d} seconds')
def token_gone(context, user, n):
    deadline = time.time() + n
    while time.time() < deadline:
        auth.forget(user)
        if auth.try_token(user) != 200:
            return
        time.sleep(3)
    raise AssertionError(f"{user} can still log in after {n} s")


@step('the token of {user:U} can still be fetched')
def token_still(context, user):
    auth.forget(user)
    assert auth.try_token(user) == 200, f"{user} can no longer log in"


@step('the account of {user:U} is restored after the scenario')
def restore_account_later(context, user):
    from onb import keycloak
    context.add_cleanup(keycloak.restore_user, user)


@step('the stubs answer as their contracts say')
def stubs_valid(context):
    problems = stubs.validate_canned()
    assert not problems, "\n".join(problems)
