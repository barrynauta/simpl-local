"""Generic HTTP steps: send a request as a test user or without a token, and check
status, problem bodies (D4), fields and headers."""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))

import requests  # noqa: E402
from behave import given, step, then, when  # noqa: E402,F401

from lib import config, domain  # noqa: E402
from lib.client import TOKENS, call  # noqa: E402
from lib.stepsupport import (ABSENT, check_problem, get_path, resolve, resolve_json,  # noqa: E402,F401
                             send, skippable)

_send = send


# ---------------------------------------------------------------- backends

@given("the calls go to the eIDAS-off backend")
def step_eidas_off(context):
    context.base = config.EIDAS_OFF_API_URL


@given("the calls go to the backend without its store")
def step_store_down(context):
    context.base = config.STORE_DOWN_API_URL


# ---------------------------------------------------------------- sending

@step('"{user:Q}" sends {method:M} "{path:Q}"')
@skippable
def step_send(context, user, method, path):
    _send(context, resolve(context, user), method, path)


@step('"{user:Q}" sends {method:M} "{path:Q}" with body')
@skippable
def step_send_body(context, user, method, path):
    _send(context, resolve(context, user), method, path, body=resolve_json(context, context.text))


@step('"{user:Q}" sends {method:M} "{path:Q}" with a JSON null body')
def step_send_null(context, user, method, path):
    _send(context, user, method, path, null_body=True)


@step('"{user:Q}" sends {method:M} "{path:Q}" with the raw body "{raw:QE}" as "{ctype:Q}"')
def step_send_raw(context, user, method, path, raw, ctype):
    _send(context, user, method, path, raw=resolve(context, raw), ctype=ctype)


@step('"{user:Q}" sends {method:M} "{path:Q}" with this raw body as "{ctype:Q}"')
def step_send_raw_text(context, user, method, path, ctype):
    _send(context, user, method, path, raw=resolve(context, context.text), ctype=ctype)


@step('"{user:Q}" sends {method:M} "{path:Q}" with a body of {size:d} bytes')
def step_send_big(context, user, method, path, size):
    # A JSON document of the given size: one long string member.
    filler = "x" * max(0, size - 20)
    raw = '{"content":"%s"}' % filler
    _send(context, user, method, path, raw=raw, ctype="application/json")


@step('"{user:Q}" sends {method:M} "{path:Q}" with the header "{name:Q}" set to "{value:QE}"')
def step_send_header(context, user, method, path, name, value):
    _send(context, user, method, path, headers={name: resolve(context, value)})


@step('"{user:Q}" sends {method:M} "{path:Q}" with the header "{name:Q}" set to "{value:QE}" and body')
def step_send_header_body(context, user, method, path, name, value):
    _send(context, user, method, path, headers={name: resolve(context, value)},
          body=resolve_json(context, context.text))


@step('an anonymous client sends {method:M} "{path:Q}"')
def step_anon(context, method, path):
    _send(context, None, method, path, no_token=True)


@step('an anonymous client sends {method:M} "{path:Q}" with the header "{name:Q}" set to "{value:QE}"')
def step_anon_header(context, method, path, name, value):
    _send(context, None, method, path, headers={name: resolve(context, value)}, no_token=True)


@step('an anonymous client sends {method:M} "{path:Q}" with body')
def step_anon_body(context, method, path):
    _send(context, None, method, path, body=resolve_json(context, context.text), no_token=True)


@step('a client sends {method:M} "{path:Q}" with a {kind:Q} token')
def step_bad_token(context, method, path, kind):
    good = TOKENS.get("applicant1")
    if kind == "tampered":
        head, payload, sig = good.split(".")
        sig = ("A" if sig[0] != "A" else "B") + sig[1:]
        token = ".".join([head, payload, sig])
    elif kind == "malformed":
        token = "not-a-jwt"
    elif kind == "unsigned":
        import base64
        import json
        header = base64.urlsafe_b64encode(json.dumps({"alg": "none", "typ": "JWT"}).encode()).decode().rstrip("=")
        token = header + "." + good.split(".")[1] + "."
    else:
        raise AssertionError("unknown token kind %s" % kind)
    _send(context, None, method, path, token=token)


# ---------------------------------------------------------------- status and problems

@then("the response status is {code:d}")
def step_status(context, code):
    assert context.resp.status == code, "expected %s, got %r" % (code, context.resp)


@then('the response is a problem "{ptype:Q}" with status {code:d}')
def step_problem(context, ptype, code):
    check_problem(context.resp, ptype, code)


@then('the problem detail contains "{text:Q}"')
def step_detail(context, text):
    detail = (context.resp.json or {}).get("detail") or ""
    text = resolve(context, text)
    assert text.lower() in detail.lower(), "detail %r does not contain %r" % (detail, text)


# ---------------------------------------------------------------- body fields

def _field(context, path):
    return get_path(context.resp.json, resolve(context, path), missing=ABSENT)


@then('the response field "{path:Q}" is "{value:QE}"')
def step_field_str(context, path, value):
    actual = _field(context, path)
    expected = resolve(context, value)
    assert actual is not ABSENT, "field %s is absent in %r" % (path, context.resp)
    assert str(actual) == expected, "field %s is %r, expected %r" % (path, actual, expected)


@then('the response field "{path:Q}" is "{value:QE}" ignoring case')
def step_field_str_ci(context, path, value):
    actual = _field(context, path)
    assert actual is not ABSENT, "field %s is absent" % path
    assert str(actual).lower() == resolve(context, value).lower(), "field %s is %r" % (path, actual)


@then('the response field "{path:Q}" is the number {n:d}')
def step_field_num(context, path, n):
    actual = _field(context, path)
    assert actual == n, "field %s is %r, expected %s" % (path, actual, n)


@then('the response field "{path:Q}" is {flag:B}')
def step_field_bool(context, path, flag):
    actual = _field(context, path)
    assert actual is flag, "field %s is %r, expected %s" % (path, actual, flag)


@then('the response field "{path:Q}" is absent')
def step_field_absent(context, path):
    actual = _field(context, path)
    assert actual is ABSENT or actual is None, "field %s should be absent, is %r" % (path, actual)


@then('the response field "{path:Q}" is not in the JSON object')
def step_field_missing_key(context, path):
    actual = _field(context, path)
    assert actual is ABSENT, "field %s should not be in the object, is %r" % (path, actual)


@then('the response field "{path:Q}" is present')
def step_field_present(context, path):
    actual = _field(context, path)
    assert actual is not ABSENT and actual not in (None, ""), "field %s should be present: %r" % (path, context.resp)


@then('the response field "{path:Q}" contains "{text:Q}"')
def step_field_contains(context, path, text):
    actual = _field(context, path)
    assert actual is not ABSENT and resolve(context, text) in str(actual), "field %s is %r" % (path, actual)


@then('the response field "{path:Q}" has {n:d} items')
def step_field_len(context, path, n):
    actual = _field(context, path)
    if n == 0 and (actual is ABSENT or actual is None):
        return  # an empty array may be omitted
    assert isinstance(actual, list), "field %s is not a list: %r" % (path, actual)
    assert len(actual) == n, "field %s has %s items, expected %s" % (path, len(actual), n)


@then('the response field "{path:Q}" has at most {n:d} items')
def step_field_maxlen(context, path, n):
    actual = _field(context, path)
    assert isinstance(actual, list) and len(actual) <= n, "field %s: %r" % (path, actual)


@then('the response field "{path:Q}" is a non-empty list')
def step_field_nonempty(context, path):
    actual = _field(context, path)
    assert isinstance(actual, list) and actual, "field %s is %r" % (path, actual)


@then('the response list "{path:Q}" contains an item with "{field:Q}" equal to "{value:QE}"')
def step_list_contains(context, path, field, value):
    items = _field(context, path)
    value = resolve(context, value)
    assert isinstance(items, list), "field %s is not a list" % path
    found = [i for i in items if str(get_path(i, field, missing=ABSENT)) == value]
    assert found, "no item of %s has %s = %r: %s" % (path, field, value, str(items)[:800])


@then('the response list "{path:Q}" contains no item with "{field:Q}" equal to "{value:QE}"')
def step_list_not_contains(context, path, field, value):
    items = _field(context, path)
    if items is ABSENT or items is None:
        items = []
    value = resolve(context, value)
    assert isinstance(items, list), "field %s is not a list" % path
    found = [i for i in items if str(get_path(i, field, missing=ABSENT)) == value]
    assert not found, "an item of %s has %s = %r" % (path, field, value)


@then('every item of the response list "{path:Q}" has "{field:Q}" equal to "{value:QE}"')
def step_list_all(context, path, field, value):
    items = _field(context, path)
    value = resolve(context, value)
    assert isinstance(items, list) and items, "field %s is not a non-empty list" % path
    for item in items:
        assert str(get_path(item, field, missing=ABSENT)) == value, "item %r" % item


@then('every item of the response list "{path:Q}" has the fields "{fields:Q}"')
def step_list_fields(context, path, fields):
    items = _field(context, path)
    assert isinstance(items, list) and items, "field %s is not a non-empty list" % path
    for item in items:
        for name in [f.strip() for f in fields.split(",")]:
            assert get_path(item, name, missing=ABSENT) not in (ABSENT, None, ""), "item lacks %s: %r" % (name, item)


@then('the response list "{path:Q}" holds exactly the values "{values:QE}" of "{field:Q}"')
def step_list_exact(context, path, values, field):
    items = _field(context, path)
    expected = sorted(v.strip() for v in resolve(context, values).split(",") if v.strip())
    actual = sorted(str(get_path(i, field, missing=ABSENT)) for i in items or [])
    assert actual == expected, "%s holds %s, expected %s" % (path, actual, expected)


@then('the response list "{path:Q}" is sorted by "{field:Q}" {direction:Q}')
def step_list_sorted(context, path, field, direction):
    items = _field(context, path)
    values = [get_path(i, field, missing=None) for i in items]
    expected = sorted(values, reverse=(direction == "descending"))
    assert values == expected, "%s not sorted %s by %s: %s" % (path, direction, field, values)


@then('the response body is a JSON object without the member "{name:Q}" at any level')
def step_no_member(context, name):
    def walk(obj):
        if isinstance(obj, dict):
            assert name not in obj, "member %s found: %r" % (name, obj)
            for v in obj.values():
                walk(v)
        elif isinstance(obj, list):
            for v in obj:
                walk(v)
    walk(context.resp.json)


@then('the response body is a list of {n:d} items')
def step_body_list(context, n):
    assert isinstance(context.resp.json, list) and len(context.resp.json) == n, "body %r" % context.resp


@then('the response body is a list')
def step_body_is_list(context):
    assert isinstance(context.resp.json, list), "body %r" % context.resp


# ---------------------------------------------------------------- headers

@then('the response header "{name:Q}" is "{value:QE}"')
def step_header(context, name, value):
    actual = context.resp.headers.get(name)
    assert actual is not None and actual.strip().lower() == value.lower(), "header %s is %r" % (name, actual)


@then('the response header "{name:Q}" is absent')
def step_header_absent(context, name):
    assert context.resp.headers.get(name) is None, "header %s is %r" % (name, context.resp.headers.get(name))


@then('the response header "{name:Q}" lists the methods "{methods:Q}"')
def step_header_methods(context, name, methods):
    actual = context.resp.headers.get(name) or ""
    got = sorted(m.strip().upper() for m in actual.split(",") if m.strip())
    want = sorted(m.strip().upper() for m in methods.split(","))
    # HEAD and OPTIONS may be added by the framework; the declared ones must be there.
    for m in want:
        assert m in got, "header %s is %r, expected it to list %s" % (name, actual, want)
    for m in got:
        assert m in want or m in ("HEAD", "OPTIONS"), "header %s lists undeclared method %s" % (name, m)


@then('the response media type is "{ctype:Q}"')
def step_ctype(context, ctype):
    assert context.resp.content_type == ctype, "media type %r" % context.resp.content_type


@then("the response carries the security headers")
def step_security_headers(context):
    h = context.resp.headers
    assert (h.get("X-Content-Type-Options") or "").lower() == "nosniff", "X-Content-Type-Options %r" % h.get(
        "X-Content-Type-Options")
    assert "no-store" in (h.get("Cache-Control") or "").lower(), "Cache-Control %r" % h.get("Cache-Control")


# ---------------------------------------------------------------- management port

@step('a client calls the management endpoint "{path:Q}"')
def step_mgmt(context, path):
    raw = requests.get(config.MANAGEMENT_URL + path, timeout=config.HTTP_TIMEOUT)

    class R:  # minimal stand-in for lib.client.Response
        pass
    r = R()
    r.raw, r.status, r.headers, r.method, r.url = raw, raw.status_code, raw.headers, "GET", path
    r.content_type = (raw.headers.get("Content-Type") or "").split(";")[0].strip().lower()
    try:
        r.json = raw.json()
    except ValueError:
        r.json = None
    r.text = raw.text
    context.resp = r


@then('the response body does not contain the text "{text:Q}"')
def step_body_lacks(context, text):
    text = resolve(context, text)
    assert text not in context.resp.raw.text, "the response body contains %r: %s" % (text, context.resp.raw.text[:500])


@then('the metrics hold a series labelled with the route "{route:Q}"')
def step_metric_route(context, route):
    """Q8: request metrics per operation. The metric name is not fixed by a decision;
    the series must carry the route (a uri or path label) of the operation."""
    route = resolve(context, route)
    series = [l for l in context.resp.raw.text.splitlines() if l and not l.startswith("#")]
    assert any(route in l for l in series), "no metric series labelled with %s" % route


@then("the metrics hold a job metric")
def step_metric_job(context):
    """Q8: job metrics for runs, items handled and failures; only 'job' in the name is assumed."""
    names = set(l.split("{")[0].split(" ")[0] for l in context.resp.raw.text.splitlines() if l and not l.startswith("#"))
    assert any("job" in n.lower() for n in names), "no job metric among %d series names" % len(names)


@then("the response body is in Prometheus text format")
def step_prometheus(context):
    text = context.resp.raw.text
    assert context.resp.content_type.startswith("text/plain") or "openmetrics" in context.resp.content_type, \
        "media type %r" % context.resp.content_type
    assert "# TYPE " in text and "# HELP " in text, "no Prometheus metadata lines in %r" % text[:300]


# ---------------------------------------------------------------- stored values

@given('the value of the response field "{path:Q}" is kept as "{name:Q}"')
@then('the value of the response field "{path:Q}" is kept as "{name:Q}"')
def step_keep(context, path, name):
    value = _field(context, path)
    assert value is not ABSENT, "field %s absent" % path
    context.vars[name] = value


@given('the value "{value:QE}" is kept as "{name:Q}"')
def step_keep_value(context, value, name):
    context.vars[name] = resolve(context, value)


@then('the response field "{path:Q}" equals the kept value "{name:Q}"')
def step_equals_kept(context, path, name):
    assert _field(context, path) == context.vars[name], "field %s is %r, kept %r" % (
        path, _field(context, path), context.vars[name])


@then('the response field "{path:Q}" differs from the kept value "{name:Q}"')
def step_differs_kept(context, path, name):
    assert _field(context, path) != context.vars[name], "field %s did not change" % path


_unused = domain


@then('the response list "{path:Q}" contains the value "{value:QE}"')
def step_list_has_value(context, path, value):
    items = _field(context, path)
    value = resolve(context, value)
    assert isinstance(items, list) and value in [str(i) for i in items], "%s is %r, lacks %r" % (path, items, value)
