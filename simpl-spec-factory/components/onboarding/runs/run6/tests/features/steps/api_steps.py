"""Generic HTTP steps and response checks. Every parameter goes through resolve() (placeholders such as
{RID}, {R1.id}, {TEMPLATE}); paths start at the API version and the base address is added once."""
import json
import os
import re
import sys

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "lib"))

from behave import step, use_step_matcher  # noqa: E402

from onbtest import matcher  # noqa: E402,F401

use_step_matcher("quoted")

from onbtest import http  # noqa: E402
from onbtest.domain import as_text, get_path, resolve  # noqa: E402


def R(context, text):
    return resolve(context.w, text)


def _send(context, user, method, path, body_text=None, raw=None, content_type=None, headers=None,
          backend=None, bearer=None):
    user = R(context, user) if user else None
    path = R(context, path)
    body = None
    if body_text is not None:
        resolved = R(context, body_text)
        if resolved.strip() == "null":
            raw, content_type = "null", "application/json"  # a JSON null body, not an absent one
        else:
            try:
                body = json.loads(resolved)
            except ValueError:
                raw = resolved  # deliberately malformed JSON
                content_type = content_type or "application/json"
    if raw is not None:
        raw = R(context, raw)
    context.w.resp = http.call(user, method, path, json_body=body, raw=raw, content_type=content_type,
                               headers=headers, backend=backend, bearer=bearer)
    try:
        context.w.json = context.w.resp.json()
    except ValueError:
        context.w.json = None
    return context.w.resp


# ---------------------------------------------------------------- sending (quoted user names first)

@step('"{user}" sends {method:w} "{path}" with the traceparent "{tp}" and the body')
def send_traceparent(context, user, method, path, tp):
    _send(context, user, method, path, context.text, headers={"traceparent": R(context, tp)})


@step('"{user}" sends {method:w} "{path}" with the header "{name}" set to "{value}" and the body')
def send_header_body(context, user, method, path, name, value):
    _send(context, user, method, path, context.text, headers={name: R(context, value)})


@step('"{user}" sends {method:w} "{path}" with the header "{name}" set to "{value}"')
def send_header(context, user, method, path, name, value):
    _send(context, user, method, path, headers={name: R(context, value)})


@step('"{user}" sends {method:w} "{path}" with the raw body "{raw}" and the content type "{ct}"')
def send_raw_ct(context, user, method, path, raw, ct):
    _send(context, user, method, path, raw=raw, content_type=ct)


@step('"{user}" sends {method:w} "{path}" with the raw body')
def send_raw(context, user, method, path):
    _send(context, user, method, path, raw=context.text, content_type="application/json")


@step('"{user}" sends {method:w} "{path}" to the {backend} backend with the saved body "{name}"')
def send_backend_saved(context, user, method, path, backend, name):
    _send(context, user, method, path, context.w.vars[name], backend=backend)


@step('"{user}" sends {method:w} "{path}" to the {backend} backend with the body')
def send_backend_body(context, user, method, path, backend):
    _send(context, user, method, path, context.text, backend=backend)


@step('"{user}" sends {method:w} "{path}" to the {backend} backend')
def send_backend(context, user, method, path, backend):
    _send(context, user, method, path, backend=backend)


@step('"{user}" sends {method:w} "{path}" with the saved body "{name}"')
def send_saved(context, user, method, path, name):
    _send(context, user, method, path, body_text=context.w.vars[name])


@step('"{user}" sends {method:w} "{path}" with the optional body')
def send_optional(context, user, method, path):
    """Outline helper: a body of 'null' means no body at all."""
    text = context.text or ""
    if text.strip() == "null":
        _send(context, user, method, path)
    else:
        _send(context, user, method, path, body_text=text)


@step('"{user}" sends {method:w} "{path}" with the body')
@step('"{user}" sends {method:w} "{path}" with body:')
@step('"{user}" sends {method:w} "{path}" with body')
def send_body(context, user, method, path):
    _send(context, user, method, path, context.text)


@step('"{user}" sends {method:w} "{path}" with an empty body')
def send_empty_body(context, user, method, path):
    _send(context, user, method, path, raw="", content_type="application/json")


@step('"{user}" sends {method:w} "{path}"')
def send_plain(context, user, method, path):
    _send(context, user, method, path)


@step('{user:w} sends {method:w} "{path}" with body')
@step('{user:w} sends {method:w} "{path}" with the body')
def send_body_unquoted(context, user, method, path):
    _send(context, user, method, path, context.text)


@step('{user:w} sends {method:w} "{path}"')
def send_plain_unquoted(context, user, method, path):
    _send(context, user, method, path)


@step('a caller without a token sends {method:w} "{path}" with the body')
def send_anonymous_body(context, method, path):
    _send(context, None, method, path, context.text)


@step('a caller without a token sends {method:w} "{path}" to the applicant API')
def send_anonymous_applicant(context, method, path):
    from onbtest import config
    _send(context, None, method, config.APPLICANT_API_URL + R(context, path))


@step('a caller without a token sends {method:w} "{path}"')
def send_anonymous(context, method, path):
    _send(context, None, method, path)


FORGED = ("eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJmb3JnZWQiLCJwcmVmZXJyZWRfdXNlcm5hbWUiOiJub3Rhcnkx"
          "IiwiY2xpZW50LXJvbGVzIjpbIk5PVEFSWSIsIlQySUFBX00iXSwiZXhwIjo0MTAyNDQ0ODAwfQ.c2lnbmF0dXJl")


@step('a caller with a forged token sends {method:w} "{path}"')
def send_forged(context, method, path):
    _send(context, None, method, path, bearer=FORGED)


# ---------------------------------------------------------------- status and problem checks

LEAK = re.compile(r"(\n\s*at [a-z]+\.|\w+Exception\b|org\.hibernate|org\.springframework|SQLState|"
                  r"PSQLException|java\.lang\.)")


def _resp(context):
    if context.w.resp is None:
        raise AssertionError("no response yet")
    return context.w.resp


def _describe(resp):
    return f"{resp.request.method} {resp.request.url} -> {resp.status_code} {resp.text[:400]}"


@step('the response status is {code:d}')
def status_is(context, code):
    resp = _resp(context)
    assert resp.status_code == code, f"expected {code}: {_describe(resp)}"


@step('the response status is one of "{codes}"')
def status_one_of(context, codes):
    resp = _resp(context)
    wanted = [int(c) for c in codes.split(",")]
    assert resp.status_code in wanted, f"expected one of {wanted}: {_describe(resp)}"


@step('the response status is a server error')
def status_server_error(context):
    resp = _resp(context)
    assert 500 <= resp.status_code < 600, f"expected 5xx: {_describe(resp)}"


def check_problem(resp, code, kind=None):
    assert resp.status_code == code, f"expected {code}: {_describe(resp)}"
    ctype = resp.headers.get("Content-Type", "")
    assert "application/problem+json" in ctype, f"expected application/problem+json, got '{ctype}': {_describe(resp)}"
    body = resp.json()
    assert isinstance(body, dict), f"problem body is not an object: {resp.text[:200]}"
    if "status" in body:
        assert int(body["status"]) == code, f"problem status {body['status']} differs from {code}"
    ptype = str(body.get("type", ""))
    assert ptype.startswith("urn:problem-type:simpl:"), f"problem type '{ptype}' is not a simpl URN (D4)"
    # D4 'as upstream': the name after the prefix is not fixed by any decision, so only the prefix is checked.
    # The kind named in the step is documentation for the reader (SR-08).
    assert not LEAK.search(resp.text), f"problem leaks implementation detail: {resp.text[:300]}"
    return body


@step('the response is a problem "{kind}" with status {code:d}')
def is_problem(context, kind, code):
    check_problem(_resp(context), code, kind)


@step('the response is a problem with status {code:d}')
def is_problem_any(context, code):
    check_problem(_resp(context), code)


@step('the response is an error with status {code:d}')
def is_error(context, code):
    """Errors that the Tier 1 gateway or the framework answer (401, 403 from the route table, 405, 406,
    415): only the status is fixed (D62, CORRECTIONS.md: the gateway's own body)."""
    resp = _resp(context)
    assert resp.status_code == code, f"expected {code}: {_describe(resp)}"
    assert not LEAK.search(resp.text), f"error leaks implementation detail: {resp.text[:300]}"


def _problem_text(context, *fields):
    body = _resp(context).json()
    return " ".join(str(body.get(f, "")) for f in fields).lower()


@step('the problem detail contains "{text}"')
def problem_detail(context, text):
    t = R(context, text).lower()
    assert t in _problem_text(context, "detail"), f"detail lacks '{t}': {_resp(context).text[:300]}"


@step('the problem title or detail contains "{text}"')
def problem_title_or_detail(context, text):
    t = R(context, text).lower()
    assert t in _problem_text(context, "title", "detail"), f"title/detail lack '{t}': {_resp(context).text[:300]}"


@step('the problem title contains "{text}"')
def problem_title(context, text):
    t = R(context, text).lower()
    assert t in _problem_text(context, "title"), f"title lacks '{t}': {_resp(context).text[:300]}"


@step('the response body mentions "{text}"')
def body_mentions(context, text):
    t = R(context, text).lower()
    assert t in _resp(context).text.lower(), f"body lacks '{t}': {_resp(context).text[:300]}"


@step('the response has no stack trace or internal detail')
def no_leak(context):
    assert not LEAK.search(_resp(context).text), f"leak: {_resp(context).text[:300]}"


# ---------------------------------------------------------------- fields and lists

def _json(context):
    resp = _resp(context)
    try:
        return resp.json()
    except ValueError:
        raise AssertionError(f"response is not JSON: {_describe(resp)}") from None


def _field(context, path):
    try:
        return get_path(_json(context), R(context, path))
    except (KeyError, IndexError, TypeError):
        raise AssertionError(f"field '{path}' absent: {_resp(context).text[:400]}") from None


@step('the response field "{path}" is "{value}"')
def field_is(context, path, value):
    got = as_text(_field(context, path))
    want = R(context, value)
    assert got == want, f"field {path}: expected '{want}', got '{got}'"


@step('the response field "{path}" is "{value}" ignoring case')
def field_is_ci(context, path, value):
    got = as_text(_field(context, path)).lower()
    want = R(context, value).lower()
    assert got == want, f"field {path}: expected '{want}', got '{got}'"


@step('the response field "{path}" contains "{value}"')
def field_contains(context, path, value):
    got = as_text(_field(context, path))
    want = R(context, value)
    assert want in got, f"field {path}: '{got}' lacks '{want}'"


@step('the response field "{path}" is present')
def field_present(context, path):
    _field(context, path)


@step('the response field "{path}" is not empty')
def field_not_empty(context, path):
    v = _field(context, path)
    assert v not in (None, "", [], {}), f"field {path} is empty"


@step('the response field "{path}" is absent')
def field_absent(context, path):
    try:
        v = get_path(_json(context), R(context, path))
    except (KeyError, IndexError, TypeError):
        return
    assert v is None, f"field {path} is present: {v}"


@step('the response field "{path}" is empty or absent')
def field_empty_or_absent(context, path):
    try:
        v = get_path(_json(context), R(context, path))
    except (KeyError, IndexError, TypeError):
        return
    assert v in (None, "") or (isinstance(v, str) and not v.strip()), f"field {path} is not empty: {v!r}"


def _list(context, path):
    v = _field(context, path) if path else _json(context)
    assert isinstance(v, list), f"'{path}' is not a list: {str(v)[:200]}"
    return v


def _match(item, field, value):
    try:
        return as_text(get_path(item, field)) == value
    except (KeyError, IndexError, TypeError):
        return False


@step('the response list "{path}" has an item with "{field}" "{value}" and "{field2}" "{value2}"')
def list_has_item2(context, path, field, value, field2, value2):
    items = _list(context, R(context, path))
    v1, v2 = R(context, value), R(context, value2)
    assert any(_match(i, field, v1) and _match(i, field2, v2) for i in items), \
        f"no item with {field}={v1} and {field2}={v2} in {json.dumps(items)[:600]}"


@step('the response list "{path}" has an item with "{field}" equal to "{value}"')
@step('the response list "{path}" has an item with "{field}" "{value}"')
def list_has_item(context, path, field, value):
    items = _list(context, R(context, path))
    v = R(context, value)
    assert any(_match(i, field, v) for i in items), f"no item with {field}={v} in {json.dumps(items)[:600]}"


@step('the response list "{path}" has no item with "{field}" "{value}"')
def list_has_no_item(context, path, field, value):
    items = _list(context, R(context, path))
    v = R(context, value)
    assert not any(_match(i, field, v) for i in items), f"an item with {field}={v} is in the list"


@step('the response list "{path}" has {n:d} items')
def list_size(context, path, n):
    items = _list(context, R(context, path))
    assert len(items) == n, f"expected {n} items, got {len(items)}"


@step('the response list "{path}" has at least {n:d} items')
def list_min_size(context, path, n):
    items = _list(context, R(context, path))
    assert len(items) >= n, f"expected at least {n} items, got {len(items)}"


@step('the response list "{path}" is empty')
def list_empty(context, path):
    items = _list(context, R(context, path))
    assert items == [], f"list not empty: {json.dumps(items)[:300]}"


@step('the response list "{path}" is sorted by "{field}" descending')
def list_sorted_desc(context, path, field):
    values = [as_text(get_path(i, field)) for i in _list(context, R(context, path))]
    assert values == sorted(values, reverse=True), f"not newest first: {values}"


@step('every item of the response list "{path}" has "{field}" "{value}"')
def every_item(context, path, field, value):
    v = R(context, value)
    items = _list(context, R(context, path))
    bad = [i for i in items if not _match(i, field, v)]
    assert not bad, f"{len(bad)} items without {field}={v}: {json.dumps(bad)[:400]}"


@step('every item of the response list "{path}" has "{field}" containing "{value}" ignoring case')
def every_item_contains(context, path, field, value):
    v = R(context, value).lower()
    items = _list(context, R(context, path))
    bad = [i for i in items if v not in as_text(get_path(i, field)).lower()]
    assert not bad, f"{len(bad)} items whose {field} lacks {v}"


@step('every item of the response list "{path}" has the field "{field}"')
def every_item_field(context, path, field):
    for i in _list(context, R(context, path)):
        try:
            get_path(i, field)
        except (KeyError, IndexError, TypeError):
            raise AssertionError(f"item without {field}: {json.dumps(i)[:300]}") from None


@step('the values of "{field}" in the response list "{path}" are exactly "{csv}"')
def list_values_exactly(context, field, path, csv):
    got = sorted(as_text(get_path(i, field)) for i in _list(context, R(context, path)))
    want = sorted(x.strip() for x in R(context, csv).split(","))
    assert got == want, f"expected {want}, got {got}"


@step('the item with "{field}" "{value}" of the response list "{path}" has "{field2}" "{value2}" ignoring case')
def item_field_ci(context, field, value, path, field2, value2):
    v = R(context, value)
    items = [i for i in _list(context, R(context, path)) if _match(i, field, v)]
    assert items, f"no item with {field}={v}"
    got = as_text(get_path(items[0], field2)).lower()
    assert got == R(context, value2).lower(), f"{field2} is '{got}', expected '{value2}' ignoring case"


@step('I save the response field "{path}" as "{name}"')
def save_field(context, path, name):
    context.w.vars[name] = as_text(_field(context, path))


@step('the response header "{name}" contains "{value}"')
def header_contains(context, name, value):
    got = _resp(context).headers.get(name, "")
    assert R(context, value).lower() in got.lower(), f"header {name}='{got}' lacks '{value}'"


@step('the response header "{name}" is present')
def header_present(context, name):
    assert name in _resp(context).headers, f"no header {name}: {dict(_resp(context).headers)}"


@step('the response body is empty')
def body_empty(context):
    assert not _resp(context).content.strip(), f"body not empty: {_resp(context).text[:200]}"


def _without_ids(text):
    return re.sub(r"[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}", "<id>", text or "")


@step('I save the response field "{path}" without ids as "{name}"')
def save_field_without_ids(context, path, name):
    context.w.vars[name] = _without_ids(as_text(get_path(_resp(context).json(), path)))


@step('the response field "{path}" without ids is the saved "{name}"')
def field_without_ids(context, path, name):
    got = _without_ids(as_text(get_path(_resp(context).json(), path)))
    assert got == context.w.vars[name], f"'{got}' differs from '{context.w.vars[name]}' (D6)"


@step('the response field "{path}" is the field "{field}" of the saved body "{name}"')
def field_equals_saved_body(context, path, field, name):
    want = as_text(get_path(json.loads(context.w.vars[name]), field))
    got = as_text(get_path(_resp(context).json(), path))
    assert got == want, f"{path} is '{got}', the body sent '{want}'"


@step('the body saved as "{name}" is')
def save_body_text(context, name):
    context.w.vars[name] = R(context, context.text)
