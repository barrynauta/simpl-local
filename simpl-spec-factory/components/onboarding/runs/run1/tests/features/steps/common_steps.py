"""Shared steps: placeholders, generic HTTP calls and response checks."""
import datetime as dt
import json
import os
import re
import sys
import uuid

from behave import step

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))

from support import auth, config, domain, problem, steptypes  # noqa: E402,F401
from support.ctx import (_ABSENT, _get_path, body_from, call, resolve,  # noqa: E402
                         response_json, user_arg)

V1, TIER1 = domain.V1, domain.TIER1

# --------------------------------------------------------------------------- generic calls

@step('"{user:Q}" sends {method:W} "{path:Q}"')
def step_send(context, user, method, path):
    call(context, user_arg(user), method, path)


@step('"{user:Q}" sends {method:W} "{path:Q}" with the body')
def step_send_body(context, user, method, path):
    if method.upper() in ("GET", "DELETE", "HEAD"):
        # No body on GET and DELETE: the outline rows share one body for every method.
        call(context, user_arg(user), method, path)
        return
    body, raw = body_from(context)
    call(context, user_arg(user), method, path, json_body=body, raw=raw)


@step('"{user:Q}" sends {method:W} "{path:Q}" with the content type "{ctype:Q}" and the body')
def step_send_ctype(context, user, method, path, ctype):
    call(context, user_arg(user), method, path, raw=resolve(context, context.text),
         content_type=None if ctype == "none" else ctype)


@step('"{user:Q}" sends {method:W} "{path:Q}" with the Accept header "{accept:Q}"')
def step_send_accept(context, user, method, path, accept):
    call(context, user_arg(user), method, path, headers={"Accept": accept})


@step('"{user:Q}" sends {method:W} "{path:Q}" with the Accept header "{accept:Q}" and the body')
def step_send_accept_body(context, user, method, path, accept):
    body, raw = body_from(context)
    call(context, user_arg(user), method, path, json_body=body, raw=raw, headers={"Accept": accept})


@step('an anonymous caller sends {method:W} "{path:Q}"')
def step_send_anon(context, method, path):
    call(context, None, method, path)


@step('a caller with a {kind} token sends {method:W} "{path:Q}"')
def step_send_forged(context, kind, method, path):
    call(context, None, method, path, token=auth.forged_token(kind.replace(" ", "-")))


@step('"{user:Q}" sends {method:W} "{path:Q}" with a body of {mib:d} MiB')
def step_send_big(context, user, method, path, mib):
    payload = {"content": "x" * (mib * 1024 * 1024)}
    call(context, user_arg(user), method, path, json_body=payload)


@step('"{user:Q}" sends {method:W} "{path:Q}" with the traceparent "{traceparent:Q}" and the body')
def step_send_trace(context, user, method, path, traceparent):
    body, raw = body_from(context)
    call(context, user_arg(user), method, path, json_body=body, raw=raw, headers={"traceparent": traceparent})


@step('"{user:Q}" sends {method:W} "{path:Q}" with the query "{query:Q}"')
def step_send_query(context, user, method, path, query):
    params = []
    for part in resolve(context, query).split("&"):
        key, _, value = part.partition("=")
        params.append((key, value))
    call(context, user_arg(user), method, path, params=params)


@step('a browser on "{origin:Q}" sends a CORS preflight for {method:W} "{path:Q}"')
def step_preflight(context, origin, method, path):
    context.response = context.api.session.request(
        "OPTIONS", context.api.url(resolve(context, path)),
        headers={"Origin": origin, "Access-Control-Request-Method": method,
                 "Access-Control-Request-Headers": "authorization,content-type"},
        timeout=config.HTTP_TIMEOUT_SECONDS)


# --------------------------------------------------------------------------- response checks

@step('the response status is {code:d}')
def step_status(context, code):
    assert context.response.status_code == code, (
        f"expected {code}, got {context.response.status_code}: {context.response.text[:600]}")


@step('the response is a problem "{ptype:Q}" with status {code:d}')
def step_problem(context, ptype, code):
    problem.assert_problem(context.response, code, ptype)


@step('the response is a problem with status {code:d} and one of the types "{types:Q}"')
def step_problem_any(context, code, types):
    problem.assert_problem(context.response, code, ptypes=[t.strip() for t in types.split(",")])


@step('the response is one of the problems "{choices:Q}"')
def step_problem_choice(context, choices):
    """choices: 'invalidInput 400, resourceNotFound 404'; for points the decisions leave open."""
    errors = []
    for choice in choices.split(","):
        ptype, code = choice.split()
        try:
            problem.assert_problem(context.response, int(code), ptype)
            return
        except AssertionError as exc:
            errors.append(str(exc))
    raise AssertionError("; ".join(errors))


@step('the problem detail contains "{text:Q}"')
def step_problem_detail(context, text):
    problem.assert_detail_contains(context.response, resolve(context, text))


@step('the response field "{path:Q}" is "{value:Q}"')
def step_field_is(context, path, value):
    actual = _get_path(response_json(context), path)
    expected = resolve(context, value)
    assert actual is not _ABSENT, f"field {path} is absent in {context.response.text[:400]}"
    assert str(actual).lower() == expected.lower() if isinstance(actual, bool) else str(actual) == expected, (
        f"field {path} is {actual!r}, expected {expected!r}")


@step('the response field "{path:Q}" is the number {value:d}')
def step_field_number(context, path, value):
    actual = _get_path(response_json(context), path)
    assert actual == value, f"field {path} is {actual!r}, expected {value}"


@step('the response field "{path:Q}" is absent')
def step_field_absent(context, path):
    actual = _get_path(response_json(context), path)
    assert actual is _ABSENT, f"field {path} should be absent, is {actual!r}"


@step('the response field "{path:Q}" is present')
def step_field_present(context, path):
    actual = _get_path(response_json(context), path)
    assert actual is not _ABSENT and actual is not None, f"field {path} is missing in {context.response.text[:400]}"


@step('the response field "{path:Q}" is an empty list')
def step_field_empty_list(context, path):
    actual = _get_path(response_json(context), path) if path != "." else response_json(context)
    assert actual == [], f"field {path} is {actual!r}, expected []"


@step('the response field "{path:Q}" has {count:d} items')
def step_field_count(context, path, count):
    actual = _get_path(response_json(context), path) if path != "." else response_json(context)
    assert isinstance(actual, list) and len(actual) == count, f"field {path} has {actual!r}"


@step('the response body is a list with {count:d} items')
def step_list_count(context, count):
    body = response_json(context)
    assert isinstance(body, list) and len(body) == count, f"expected {count} items, got {body!r}"


@step('the response body is a list where every item has the fields "{fields:Q}"')
def step_list_fields(context, fields):
    body = response_json(context)
    assert isinstance(body, list) and body, f"expected a non-empty list, got {context.response.text[:300]}"
    for item in body:
        for field in [f.strip() for f in fields.split(",")]:
            assert item.get(field) not in (None, ""), f"item {item} lacks {field}"


@step('the response field "{path:Q}" does not contain "{text:Q}"')
def step_field_not_contains(context, path, text):
    actual = _get_path(response_json(context), path)
    assert resolve(context, text) not in json.dumps(actual), f"field {path} contains {text!r}"


@step('the response body has no field "{name:Q}" anywhere')
def step_no_field_anywhere(context, name):
    def walk(node):
        if isinstance(node, dict):
            assert name not in node, f"field {name!r} found in {node}"
            for value in node.values():
                walk(value)
        elif isinstance(node, list):
            for value in node:
                walk(value)
    walk(response_json(context))


@step('the response header "{name:Q}" is "{value:Q}"')
def step_header_is(context, name, value):
    actual = context.response.headers.get(name)
    assert actual is not None and actual.lower() == value.lower(), f"header {name} is {actual!r}, expected {value!r}"


@step('the response header "{name:Q}" is absent')
def step_header_absent(context, name):
    assert name not in context.response.headers, f"header {name} is present: {context.response.headers.get(name)!r}"


@step('the response media type is "{mtype:Q}"')
def step_media_type(context, mtype):
    assert problem.media_type(context.response) == mtype, f"media type is {context.response.headers.get('Content-Type')!r}"


@step('the response carries the security headers')
def step_security_headers(context):
    step_header_is(context, "X-Content-Type-Options", "nosniff")
    actual = context.response.headers.get("Cache-Control", "")
    assert "no-store" in actual.lower(), f"Cache-Control is {actual!r}, expected no-store"


@step('the response arrives within {seconds:d} seconds')
def step_within(context, seconds):
    elapsed = context.response.elapsed.total_seconds()
    assert elapsed <= seconds, f"response took {elapsed:.1f} s"


@step('the response body is a page with the fields "content" and "page"')
def step_page_shape(context):
    body = response_json(context)
    assert isinstance(body.get("content"), list), f"no content list: {context.response.text[:300]}"
    meta = body.get("page") or {}
    for key in ("size", "number", "totalElements", "totalPages"):
        assert key in meta, f"page metadata lacks {key}: {meta}"


@step('I save the response field "{path:Q}" as "{name:Q}"')
def step_save_field(context, path, name):
    value = _get_path(response_json(context), path)
    assert value is not _ABSENT, f"field {path} is absent"
    context.vars[name] = value


@step('the response field "{path:Q}" equals the saved "{name:Q}"')
def step_field_equals_saved(context, path, name):
    actual = _get_path(response_json(context), path)
    assert actual == context.vars[name], f"field {path} is {actual!r}, saved {name} is {context.vars[name]!r}"


@step('the response field "{path:Q}" differs from the saved "{name:Q}"')
def step_field_differs_saved(context, path, name):
    actual = _get_path(response_json(context), path)
    assert actual != context.vars[name], f"field {path} still equals {actual!r}"


@step('the test environment is reachable')
def step_env(context):
    resp = context.api.call("GET", f"{V1}/participantTypes", user="notary1")
    assert resp.status_code == 200, f"the API is not reachable at {config.API_URL}: {resp.status_code}"


@step('the list item with "{key:Q}" "{value:Q}" has "{field:Q}" "{expected:Q}"')
def step_list_item_field(context, key, value, field, expected):
    body = response_json(context)
    items = body.get("content") if isinstance(body, dict) else body
    found = [i for i in items or [] if str(i.get(key)) == resolve(context, value)]
    assert found, f"no item with {key} = {value!r} in {context.response.text[:400]}"
    actual = found[0].get(field)
    assert str(actual) == resolve(context, expected), f"{field} of {value} is {actual!r}, expected {expected!r}"


@step('the list has an item with "{key:Q}" "{value:Q}"')
def step_list_has_item(context, key, value):
    body = response_json(context)
    items = body.get("content") if isinstance(body, dict) else body
    assert any(str(_get_path(i, key)) == resolve(context, value) for i in items or []), (
        f"no item with {key} = {value!r} in {context.response.text[:400]}")


@step('the list has no item with "{key:Q}" "{value:Q}"')
def step_list_no_item(context, key, value):
    body = response_json(context)
    items = body.get("content") if isinstance(body, dict) else body
    assert not any(str(_get_path(i, key)) == resolve(context, value) for i in items or []), (
        f"an item with {key} = {value!r} is listed")


def _list_at(context, path):
    body = response_json(context)
    items = body if path == "." else _get_path(body, path)
    assert isinstance(items, list), f"field {path} is not a list: {items!r}"
    return items


@step('the response list "{path:Q}" has an item with "{key:Q}" "{value:Q}" where "{field:Q}" is "{expected:Q}"')
def step_nested_item_field(context, path, key, value, field, expected):
    found = [i for i in _list_at(context, path) if str(_get_path(i, key)) == resolve(context, value)]
    assert found, f"{path} has no item with {key} = {value!r}: {context.response.text[:400]}"
    actual = _get_path(found[0], field)
    assert str(actual) == resolve(context, expected), f"{field} of {value} is {actual!r}, expected {expected!r}"


@step('the response list "{path:Q}" has an item with "{key:Q}" "{value:Q}"')
def step_nested_has_item(context, path, key, value):
    assert any(str(_get_path(i, key)) == resolve(context, value) for i in _list_at(context, path)), (
        f"{path} has no item with {key} = {value!r}: {context.response.text[:400]}")


@step('the response list "{path:Q}" has no item with "{key:Q}" "{value:Q}"')
def step_nested_no_item(context, path, key, value):
    assert not any(str(_get_path(i, key)) == resolve(context, value) for i in _list_at(context, path)), (
        f"{path} still has an item with {key} = {value!r}")


@step('the response field "{path:Q}" is absent or null')
def step_field_absent_or_null(context, path):
    actual = _get_path(response_json(context), path)
    assert actual is _ABSENT or actual is None, f"field {path} is {actual!r}"


@step('the response field "{path:Q}" is absent, null or empty')
def step_field_absent_null_or_empty(context, path):
    actual = _get_path(response_json(context), path)
    assert actual is _ABSENT or actual is None or actual == "", f"field {path} is {actual!r}"
