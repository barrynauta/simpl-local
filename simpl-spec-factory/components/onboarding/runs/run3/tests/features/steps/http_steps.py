"""Generic HTTP steps: send a call as a user, check status, problem body, fields, headers.
Every parameter passes through resolve() (build profile lesson of run 1)."""
import json
import re

from behave import step

import _types  # noqa: F401  (registers the Q and U parse types)

from obtest import config
from obtest.http import ANONYMOUS, call
from obtest.resolve import get_path
from obtest.stepsupport import R, who

UUID_RE = re.compile(r"^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
LEAK_MARKERS = ["Exception", "at java.", "at org.", "org.springframework", "SQLState", "SELECT ",
                "INSERT INTO", "stackTrace", "trace\":", "hibernate", "jakarta."]


def body_of(context):
    if context.text is None:
        return None
    return json.loads(R(context, context.text))


# ---- sending ---------------------------------------------------------------------------

@step('{user:U} sends {method:w} "{path:Q}"')
def send_plain(context, user, method, path):
    call(context, method, R(context, path), who(context, user))


@step('{user:U} sends {method:w} "{path:Q}" with body')
def send_body(context, user, method, path):
    call(context, method, R(context, path), who(context, user), body=body_of(context))


@step('{user:U} sends {method:w} "{path:Q}" with a JSON null body')
def send_null(context, user, method, path):
    call(context, method, R(context, path), who(context, user), null_body=True)


@step('{user:U} sends {method:w} "{path:Q}" with raw body "{raw:Q}" and content type "{ctype:Q}"')
def send_raw(context, user, method, path, raw, ctype):
    call(context, method, R(context, path), who(context, user), raw=R(context, raw),
         content_type=None if ctype == "none" else R(context, ctype))


@step('{user:U} sends {method:w} "{path:Q}" with header "{name:Q}" set to "{value:Q}"')
def send_header(context, user, method, path, name, value):
    call(context, method, R(context, path), who(context, user), headers={name: R(context, value)})


@step('{user:U} sends {method:w} "{path:Q}" with header "{name:Q}" set to "{value:Q}" and body')
def send_header_body(context, user, method, path, name, value):
    call(context, method, R(context, path), who(context, user), body=body_of(context),
         headers={name: R(context, value)})


@step('{user:U} sends {method:w} "{path:Q}" with body and content type "{ctype:Q}"')
def send_body_ctype(context, user, method, path, ctype):
    raw = R(context, context.text)
    call(context, method, R(context, path), who(context, user), raw=raw,
         content_type=None if ctype == "none" else ctype)


@step('{user:U} sends {method:w} "{path:Q}" with a body of {size:d} bytes')
def send_big(context, user, method, path, size):
    # a syntactically valid JSON string of the given size
    raw = '{"content":"' + "A" * max(0, size - 14) + '"}'
    call(context, method, R(context, path), who(context, user), raw=raw)


@step('{user:U} sends {method:w} "{path:Q}" with a token that is {kind}')
def send_bad_token(context, user, method, path, kind):
    from obtest import auth
    tok = auth.token(who(context, user))
    head, payload, sig = tok.split(".")
    if kind == "unsigned":
        bad = head + "." + payload + "."
    elif kind == "tampered":
        import base64
        claims = auth.claims(tok)
        claims["realm_access"] = {"roles": ["NOTARY", "T2IAA_M", "APPLICANT"]}
        p = base64.urlsafe_b64encode(json.dumps(claims).encode()).decode().rstrip("=")
        bad = head + "." + p + "." + sig
    elif kind == "malformed":
        bad = "not-a-jwt"
    else:
        raise AssertionError(f"unknown token kind {kind}")
    call(context, method, R(context, path), None, headers={"Authorization": "Bearer " + bad})


# ---- status and problem ----------------------------------------------------------------

@step('the response status is {code:d}')
def status_is(context, code):
    r = context.response
    assert r is not None, "no call was made"
    assert r.status_code == code, (f"{r.request.method} {r.request.url} answered {r.status_code}, "
                                   f"expected {code}: {r.text[:800]}")


@step('the response status is one of {codes}')
def status_one_of(context, codes):
    allowed = [int(c) for c in re.findall(r"\d+", codes)]
    r = context.response
    assert r.status_code in allowed, f"answered {r.status_code}, expected one of {allowed}: {r.text[:500]}"


@step('the response is a problem "{ptype:Q}" with status {code:d}')
def problem(context, ptype, code):
    status_is(context, code)
    check_problem_shape(context)
    body = context.json
    assert body["type"] == config.PROBLEM_PREFIX + ptype, f"type {body['type']}, expected {ptype}"
    assert body["status"] == code, f"problem status {body['status']} != {code}"


@step('the response is a problem')
def check_problem_shape(context):
    r = context.response
    ctype = r.headers.get("Content-Type", "")
    assert ctype.startswith("application/problem+json"), f"Content-Type {ctype!r}: {r.text[:300]}"
    body = context.json
    assert isinstance(body, dict), f"problem body is not an object: {r.text[:300]}"
    assert set(body) == {"type", "title", "status", "detail", "instance"}, f"members {sorted(body)}"
    assert body["type"].startswith(config.PROBLEM_PREFIX), body["type"]
    assert isinstance(body["title"], str) and body["title"], "empty title"
    assert body["status"] == r.status_code, f"status member {body['status']} != {r.status_code}"
    assert re.fullmatch(r"urn:uuid:[0-9a-fA-F-]{36}", body["instance"] or ""), body["instance"]
    text = r.text
    for marker in LEAK_MARKERS:
        assert marker not in text, f"problem leaks '{marker}': {text[:300]}"


@step('the problem detail contains "{text:Q}"')
def detail_contains(context, text):
    detail = (context.json or {}).get("detail") or ""
    assert R(context, text).lower() in detail.lower(), f"detail {detail!r} lacks {text!r}"


@step('the problem detail names "{field:Q}"')
def detail_names(context, field):
    detail_contains(context, field)


# ---- fields ----------------------------------------------------------------------------

def field(context, path):
    return get_path(context.json, R(context, path))


@step('the response field "{path:Q}" is "{value:Q}"')
def field_is(context, path, value):
    actual = field(context, path)
    expected = R(context, value)
    if isinstance(actual, bool):
        actual = "true" if actual else "false"
    assert str(actual) == expected, f"{path} = {actual!r}, expected {expected!r}"


@step('the response field "{path:Q}" equals JSON {value}')
def field_json(context, path, value):
    actual = field(context, path)
    expected = json.loads(R(context, value))
    assert actual == expected, f"{path} = {actual!r}, expected {expected!r}"


@step('the response field "{path:Q}" is absent')
def field_absent(context, path):
    try:
        val = field(context, path)
    except (KeyError, IndexError):
        return
    raise AssertionError(f"{path} is present: {val!r}")


@step('the response field "{path:Q}" is absent or null')
def field_absent_or_null(context, path):
    try:
        val = field(context, path)
    except (KeyError, IndexError):
        return
    assert val is None, f"{path} = {val!r}"


@step('the response field "{path:Q}" is present')
def field_present(context, path):
    val = field(context, path)
    assert val is not None, f"{path} is null"


@step('the response field "{path:Q}" is a UUID')
def field_uuid(context, path):
    assert UUID_RE.match(str(field(context, path))), field(context, path)


@step('the response field "{path:Q}" has {n:d} items')
def field_count(context, path, n):
    val = field(context, path) if path not in ("", ".") else context.json
    assert len(val) == n, f"{path} has {len(val)} items, expected {n}"


@step('the response field "{path:Q}" has at least {n:d} items')
def field_count_min(context, path, n):
    val = field(context, path) if path not in ("", ".") else context.json
    assert len(val) >= n, f"{path} has {len(val)} items, expected at least {n}"


@step('the response field "{path:Q}" has at most {n:d} items')
def field_count_max(context, path, n):
    val = field(context, path) if path not in ("", ".") else context.json
    assert len(val) <= n, f"{path} has {len(val)} items, expected at most {n}"


@step('the response field "{path:Q}" contains "{text:Q}"')
def field_contains(context, path, text):
    val = field(context, path)
    assert R(context, text) in (val if isinstance(val, str) else json.dumps(val)), f"{path} = {val!r}"


@step('the response field "{path:Q}" is not "{value:Q}"')
def field_is_not(context, path, value):
    assert str(field(context, path)) != R(context, value)


def _items(context, path):
    val = context.json if path in ("", ".") else field(context, path)
    assert isinstance(val, list), f"{path} is not a list: {val!r}"
    return val


@step('the response list "{path:Q}" has an item with "{key:Q}" equal to "{value:Q}"')
def list_has(context, path, key, value):
    expected = R(context, value)
    items = _items(context, path)
    assert any(str(get_path(i, key)) == expected for i in items if _has(i, key)), \
        f"no item with {key} = {expected!r} in {json.dumps(items)[:600]}"


@step('the response list "{path:Q}" has no item with "{key:Q}" equal to "{value:Q}"')
def list_has_not(context, path, key, value):
    expected = R(context, value)
    items = _items(context, path)
    assert not any(str(get_path(i, key)) == expected for i in items if _has(i, key)), \
        f"an item has {key} = {expected!r}"


@step('every item of the response list "{path:Q}" has "{key:Q}" equal to "{value:Q}"')
def list_all(context, path, key, value):
    expected = R(context, value)
    for i in _items(context, path):
        assert str(get_path(i, key)) == expected, f"item {key} = {get_path(i, key)!r}"


@step('every item of the response list "{path:Q}" has the field "{key:Q}"')
def list_all_have(context, path, key):
    for i in _items(context, path):
        assert _has(i, key), f"item lacks {key}: {json.dumps(i)[:300]}"


@step('the response list "{path:Q}" is sorted by "{key:Q}" {direction:w}')
def list_sorted(context, path, key, direction):
    vals = [get_path(i, key) for i in _items(context, path)]
    expected = sorted(vals, reverse=direction.lower() in ("descending", "desc"))
    assert vals == expected, f"not sorted {direction}: {vals}"


def _has(obj, key):
    try:
        get_path(obj, key)
        return True
    except (KeyError, IndexError, ValueError, TypeError):
        return False


@step('the response body is a list of {n:d} items')
def body_list(context, n):
    assert isinstance(context.json, list) and len(context.json) == n, f"body: {str(context.json)[:300]}"


@step('the response body does not contain "{text:Q}"')
def body_lacks(context, text):
    assert R(context, text) not in context.response.text, f"body contains {text!r}"


@step('the response body is empty')
def body_empty(context):
    assert not context.response.content, f"body: {context.response.text[:200]}"


# ---- headers ---------------------------------------------------------------------------

@step('the response header "{name:Q}" is "{value:Q}"')
def header_is(context, name, value):
    actual = context.response.headers.get(name)
    assert actual is not None and actual.strip().lower() == R(context, value).lower(), \
        f"header {name} = {actual!r}"


@step('the response header "{name:Q}" contains "{value:Q}"')
def header_contains(context, name, value):
    actual = context.response.headers.get(name) or ""
    assert R(context, value).lower() in actual.lower(), f"header {name} = {actual!r}"


@step('the response has no header "{name:Q}"')
def header_absent(context, name):
    assert name not in context.response.headers, f"header {name} = {context.response.headers.get(name)!r}"


@step('the response content type is "{ctype:Q}"')
def ctype_is(context, ctype):
    actual = context.response.headers.get("Content-Type", "")
    assert actual.split(";")[0].strip().lower() == ctype.lower(), f"Content-Type {actual!r}"


@step('the response header "{name:Q}" lists the methods "{methods:Q}"')
def header_methods(context, name, methods):
    actual = {m.strip().upper() for m in (context.response.headers.get(name) or "").split(",") if m.strip()}
    expected = {m.strip().upper() for m in methods.split(",")}
    assert expected <= actual, f"{name} = {actual}, expected at least {expected}"


# ---- saving ----------------------------------------------------------------------------

@step('I save the response as "{name:Q}"')
def save_response(context, name):
    context.vars[name] = context.json


@step('I save the response field "{path:Q}" as "{name:Q}"')
def save_field(context, path, name):
    context.vars[name] = field(context, path)


@step('the value "{name:Q}" is "{value:Q}"')
def set_value(context, name, value):
    context.vars[name] = R(context, value)


@step('the value "{name:Q}" is a random UUID')
def set_uuid(context, name):
    import uuid
    context.vars[name] = str(uuid.uuid4())
