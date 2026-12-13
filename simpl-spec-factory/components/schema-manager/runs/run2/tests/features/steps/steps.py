"""Shared step library of the Schema Manager API suite (behave + requests).

Conventions
- Every scenario creates its own schemas with unique names (support.api.unique_name).
- Aliases ("A", "Old", ...) stand for the generated names; "[A]" in a string expands to the name.
- Set-up steps (Given) always act as ga-admin; actions (When) act as the current caller.
"""
import json
import re
import threading
import time
import uuid
from urllib.parse import parse_qsl

import parse
import rdflib
from rdflib.compare import isomorphic
from behave import given, register_type, step, then, when

from support import api, config, mail, receiver, tokens


@parse.with_pattern(r'[^"]*')
def _quoted(text):
    return text


register_type(Q=_quoted)

UUID_RE = re.compile(r"^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
ISO_UTC_RE = re.compile(r"^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(\.\d+)?(Z|\+00:00|\+0000)$")
PREFIX_RE = re.compile(r"(?im)^\s*(?:@prefix|PREFIX)\s+([A-Za-z][\w.-]*)?\s*:\s*<([^>]*)>")


# --------------------------------------------------------------------------- helpers

def _expand(context, text):
    if text is None:
        return text

    def repl(match):
        key = match.group(1)
        if key in context.schemas:
            return context.schemas[key]["name"]
        if key in context.subs:
            return context.subs[key]["webhookId"]
        return match.group(0)
    return re.sub(r"\[([A-Za-z0-9_]+)\]", repl, text)


def _query(context, q):
    return dict(parse_qsl(_expand(context, q), keep_blank_values=True)) if q else {}


def _register(context, alias, name, schema_type, resource_type, title=None, description=None):
    context.schemas[alias] = {
        "name": name, "schemaType": schema_type, "resourceType": resource_type,
        "title": title, "description": description, "versions": {}, "changelogs": {},
    }
    return context.schemas[alias]


def _schema(context, alias):
    assert alias in context.schemas, f"unknown schema alias {alias}"
    return context.schemas[alias]


def _json(resp):
    try:
        return resp.json()
    except ValueError:
        raise AssertionError(f"response is not JSON: {resp.status_code} {resp.headers.get('Content-Type')} {resp.text[:300]}")


def _field(body, path):
    cur = body
    for part in path.split("."):
        if isinstance(cur, list):
            cur = cur[int(part)]
        else:
            assert isinstance(cur, dict) and part in cur, f"field {path} missing in {json.dumps(body)[:500]}"
            cur = cur[part]
    return cur


def _create(context, alias, schema_type, resource_type, file_name=None, auth=None, extra=None,
            name=None, upload_name=None, send_schema_type=None, file_type="text/turtle"):
    """POST /schemas with valid metadata. Registers the alias whatever the answer."""
    name = name or api.unique_name(alias)
    title = f"Title of {name}"
    description = f"Description of {name} for run {uuid.uuid4().hex[:6]}"
    fields = {"name": name, "title": title, "description": description}
    if resource_type:
        fields["resourceType"] = resource_type
    if send_schema_type or schema_type == "SEARCH":
        fields["schemaType"] = send_schema_type or schema_type
    if extra:
        fields.update(extra)
    file_name = file_name or api.fixture_for(schema_type, resource_type)
    ttl = api.render_fixture(file_name)
    entry = _register(context, alias, name, schema_type, None if schema_type == "SEARCH" else resource_type,
                      title, description)
    resp = api.call("POST", "/schemas", auth=context.auth if auth is None else auth, base=context.base,
                    files=api.multipart(fields, file_name, ttl, upload_name=upload_name, file_type=file_type))
    if resp.status_code == 201:
        entry["versions"]["1"] = ttl
    return resp


def _new_version(context, alias, file_name=None, auth=None, fields=None, send_schema_type=True):
    s = _schema(context, alias)
    changelog = f"Changelog {uuid.uuid4().hex[:10]}"
    form = {"changelog": changelog}
    if send_schema_type and s["schemaType"] == "SEARCH":
        form["schemaType"] = "SEARCH"
    if fields:
        form.update(fields)
    file_name = file_name or api.fixture_for(s["schemaType"], s["resourceType"])
    ttl = api.render_fixture(file_name)
    resp = api.call("POST", f"/schemas/{s['name']}/versions", auth=context.auth if auth is None else auth,
                    base=context.base, files=api.multipart(form, file_name, ttl))
    if resp.status_code == 201:
        body = resp.json()
        version = str(body.get("version"))
        s["versions"][version] = ttl
        s["changelogs"][version] = form.get("changelog")
    return resp


def _setup_ok(resp, what):
    assert resp.status_code in (200, 201), f"set-up step '{what}' failed: {resp.status_code} {resp.text[:500]}"


def _parse_ttl(text):
    g = rdflib.Graph()
    g.parse(data=text, format="turtle")
    return g


def _versions_list(alias_entry, params=None):
    q = {"schemaType": alias_entry["schemaType"], "pageSize": 100}
    if params:
        q.update(params)
    return api.call("GET", f"/schemas/{alias_entry['name']}/versions", auth="ga-admin", params=q)


def _table_fields(context, table):
    """Rows: field | value. 'file:<fixture>' or 'file:<fixture> as <upload name>' gives the upload."""
    form, file_name, upload_name = {}, None, None
    for row in table:
        field, value = row["field"].strip(), _expand(context, row["value"])
        if field == "-":
            continue
        if field == "schemaFile":
            spec = value[len("file:"):] if value.startswith("file:") else value
            if " as " in spec:
                file_name, upload_name = [p.strip() for p in spec.split(" as ", 1)]
            else:
                file_name = spec.strip()
        else:
            form[field] = value
    return form, file_name, upload_name


# --------------------------------------------------------------------------- callers

@given('I am "{user:Q}"')
def step_i_am(context, user):
    context.auth = user


@given("I send no token")
def step_no_token(context):
    context.auth = None


@given("I send a token with a broken signature")
def step_tampered(context):
    context.auth = {"raw": "Bearer " + tokens.tampered(tokens.token_for("ga-admin"))}


@given("I send a malformed token")
def step_malformed(context):
    context.auth = {"raw": "Bearer not-a-jwt"}


@given("I send an unsigned token that claims the schema admin role")
def step_forged(context):
    context.auth = {"raw": "Bearer " + tokens.forged_admin_token()}


@given('I send an expired token of "{user:Q}"')
def step_expired(context, user):
    token = tokens.short_lived_token_for(user)
    time.sleep(config.SHORT_TOKEN_LIFESPAN_SECONDS + 3)
    context.auth = {"raw": "Bearer " + token}


@given("I use the backend whose store is unreachable")
def step_store_down(context):
    context.base = config.STORE_DOWN_API_URL


# --------------------------------------------------------------------------- set-up of schemas

@given('no resource description schema of resource type "{rt:Q}" is PUBLISHED')
def step_clear_resource_scope(context, rt):
    api.clear_scope("RESOURCE", rt)


@given("no federated search schema is PUBLISHED")
def step_clear_search_scope(context):
    api.clear_scope("SEARCH")


@given('a resource description schema "{alias:Q}" of resource type "{rt:Q}"')
def step_resource_any(context, alias, rt):
    _setup_ok(_create(context, alias, "RESOURCE", rt, auth="ga-admin"), f"create {alias}")


@given('a resource description schema "{alias:Q}" of resource type "{rt:Q}" that is PUBLISHED')
def step_resource_published(context, alias, rt):
    api.clear_scope("RESOURCE", rt)
    _setup_ok(_create(context, alias, "RESOURCE", rt, auth="ga-admin"), f"create {alias}")
    item = api.find_schema(context.schemas[alias]["name"], "RESOURCE")
    assert item and item.get("status") == "PUBLISHED", f"{alias} is not PUBLISHED after set-up: {item}"


@given('a resource description schema "{alias:Q}" of resource type "{rt:Q}" that is REVOKED')
def step_resource_revoked(context, alias, rt):
    step_resource_published(context, alias, rt)
    _setup_ok(api.revoke(context.schemas[alias]["name"], "RESOURCE"), f"revoke {alias}")


@given('a federated search schema "{alias:Q}" that is PUBLISHED')
def step_search_published(context, alias):
    api.clear_scope("SEARCH")
    _setup_ok(_create(context, alias, "SEARCH", None, auth="ga-admin"), f"create {alias}")


@given('a federated search schema "{alias:Q}" that is REVOKED')
def step_search_revoked(context, alias):
    step_search_published(context, alias)
    _setup_ok(api.revoke(context.schemas[alias]["name"], "SEARCH"), f"revoke {alias}")


@given('a fresh name "{alias:Q}" for a resource description schema of resource type "{rt:Q}"')
def step_fresh_resource(context, alias, rt):
    _register(context, alias, api.unique_name(alias), "RESOURCE", rt)


@given('a fresh name "{alias:Q}" for a federated search schema')
def step_fresh_search(context, alias):
    _register(context, alias, api.unique_name(alias), "SEARCH", None)


@given('"{alias:Q}" has a new version')
def step_has_new_version(context, alias):
    _setup_ok(_new_version(context, alias, auth="ga-admin"), f"new version of {alias}")


@given('"{alias:Q}" has {n:d} new versions')
def step_has_n_new_versions(context, alias, n):
    for _ in range(n):
        _setup_ok(_new_version(context, alias, auth="ga-admin"), f"new version of {alias}")


@given('"{alias:Q}" has been revoked')
def step_has_been_revoked(context, alias):
    s = _schema(context, alias)
    _setup_ok(api.revoke(s["name"], s["schemaType"]), f"revoke {alias}")


# --------------------------------------------------------------------------- actions on schemas

@when('I create the resource description schema "{alias:Q}" of resource type "{rt:Q}"')
def step_create_resource(context, alias, rt):
    context.resp = _create(context, alias, "RESOURCE", rt)


@when('I create the resource description schema "{alias:Q}" of resource type "{rt:Q}" with schemaType "RESOURCE"')
def step_create_resource_explicit(context, alias, rt):
    context.resp = _create(context, alias, "RESOURCE", rt, send_schema_type="RESOURCE")


@when('I create the resource description schema "{alias:Q}" of resource type "{rt:Q}" from the file "{f:Q}"')
def step_create_resource_file(context, alias, rt, f):
    context.resp = _create(context, alias, "RESOURCE", rt, file_name=f)


@when('I create the federated search schema "{alias:Q}"')
def step_create_search(context, alias):
    context.resp = _create(context, alias, "SEARCH", None)


@when('I create the federated search schema "{alias:Q}" from the file "{f:Q}"')
def step_create_search_file(context, alias, f):
    context.resp = _create(context, alias, "SEARCH", None, file_name=f)


@when('I create the federated search schema "{alias:Q}" with the resource type "{rt:Q}"')
def step_create_search_with_rt(context, alias, rt):
    context.resp = _create(context, alias, "SEARCH", None, extra={"resourceType": rt})


@when('I create the schema "{alias:Q}" again')
def step_create_again(context, alias):
    s = _schema(context, alias)
    context.resp = _create(context, alias + "Again", s["schemaType"], s["resourceType"], name=s["name"])


@when('I create the schema "{alias:Q}" again from the file "{f:Q}"')
def step_create_again_file(context, alias, f):
    s = _schema(context, alias)
    context.resp = _create(context, alias + "Again", s["schemaType"], s["resourceType"], name=s["name"], file_name=f)


@when('I create the resource description schema "{alias:Q}" again with the resource type "{rt:Q}"')
def step_create_again_other_rt(context, alias, rt):
    s = _schema(context, alias)
    context.resp = _create(context, alias + "Again", "RESOURCE", rt, name=s["name"])


@when('I create the resource description schema "{new:Q}" of resource type "{rt:Q}" with the name of "{alias:Q}"')
def step_create_resource_same_name(context, new, rt, alias):
    context.resp = _create(context, new, "RESOURCE", rt, name=_schema(context, alias)["name"])


@when('I create the federated search schema "{new:Q}" with the name of "{alias:Q}"')
def step_create_search_same_name(context, new, alias):
    context.resp = _create(context, new, "SEARCH", None, name=_schema(context, alias)["name"])


@when("I create a schema with these fields")
def step_create_table(context):
    form, file_name, upload_name = _table_fields(context, context.table)
    ttl = api.render_fixture(file_name) if file_name else None
    context.resp = api.call("POST", "/schemas", auth=context.auth, base=context.base,
                            files=api.multipart(form, file_name, ttl, upload_name=upload_name))


@when('I create the resource description schema "{alias:Q}" of resource type "{rt:Q}" with the file part sent as media type "{mt:Q}"')
def step_create_media_type(context, alias, rt, mt):
    context.resp = _create(context, alias, "RESOURCE", rt, file_type=mt)


@when('I create a new version of "{alias:Q}"')
def step_new_version(context, alias):
    context.resp = _new_version(context, alias)


@when('I create a new version of "{alias:Q}" with schemaType "{t:Q}"')
def step_new_version_type(context, alias, t):
    context.resp = _new_version(context, alias, fields={"schemaType": t}, send_schema_type=False)


@when('I create a new version of "{alias:Q}" without a schemaType')
def step_new_version_no_type(context, alias):
    context.resp = _new_version(context, alias, send_schema_type=False)


@when('I create a new version of "{alias:Q}" from the file "{f:Q}"')
def step_new_version_file(context, alias, f):
    context.resp = _new_version(context, alias, file_name=f)


@when('I create a new version of "{alias:Q}" with these fields')
def step_new_version_table(context, alias):
    s = _schema(context, alias)
    form, file_name, upload_name = _table_fields(context, context.table)
    ttl = api.render_fixture(file_name) if file_name else None
    context.resp = api.call("POST", f"/schemas/{s['name']}/versions", auth=context.auth, base=context.base,
                            files=api.multipart(form, file_name, ttl, upload_name=upload_name))
    if context.resp.status_code == 201 and ttl:
        s["versions"][str(context.resp.json().get("version"))] = ttl


@when('I create a new version of the schema named "{name:Q}" with these fields')
def step_new_version_named_table(context, name):
    form, file_name, upload_name = _table_fields(context, context.table)
    ttl = api.render_fixture(file_name) if file_name else None
    context.resp = api.call("POST", f"/schemas/{_expand(context, name)}/versions", auth=context.auth,
                            base=context.base, files=api.multipart(form, file_name, ttl, upload_name=upload_name))


@when('I revoke "{alias:Q}"')
def step_revoke(context, alias):
    s = _schema(context, alias)
    context.resp = api.call("PATCH", f"/schemas/{s['name']}", auth=context.auth, base=context.base,
                            params={"schemaType": s["schemaType"]}, json_body={"status": "REVOKED"})


@when('I revoke "{alias:Q}" with the query "{q:Q}"')
def step_revoke_query(context, alias, q):
    s = _schema(context, alias)
    context.resp = api.call("PATCH", f"/schemas/{s['name']}", auth=context.auth, base=context.base,
                            params=_query(context, q), json_body={"status": "REVOKED"})


@when('I send a PATCH for "{alias:Q}" with this body')
def step_patch_body(context, alias):
    s = _schema(context, alias)
    context.resp = api.call("PATCH", f"/schemas/{s['name']}", auth=context.auth, base=context.base,
                            params={"schemaType": s["schemaType"]},
                            raw_body=context.text.encode("utf-8"), headers={"Content-Type": "application/json"})


@when('I request the list of schemas')
def step_list(context):
    context.resp = api.call("GET", "/schemas", auth=context.auth, base=context.base)


@when('I request the list of schemas with the query "{q:Q}"')
def step_list_query(context, q):
    context.resp = api.call("GET", "/schemas", auth=context.auth, base=context.base, params=_query(context, q))


@when('I request the versions of "{alias:Q}"')
def step_versions(context, alias):
    s = _schema(context, alias)
    params = {"schemaType": "SEARCH"} if s["schemaType"] == "SEARCH" else None
    context.resp = api.call("GET", f"/schemas/{s['name']}/versions", auth=context.auth, base=context.base,
                            params=params)


@when('I request the versions of "{alias:Q}" with the query "{q:Q}"')
def step_versions_query(context, alias, q):
    s = _schema(context, alias)
    context.resp = api.call("GET", f"/schemas/{s['name']}/versions", auth=context.auth, base=context.base,
                            params=_query(context, q))


@when('I request the latest content of "{alias:Q}"')
def step_latest(context, alias):
    s = _schema(context, alias)
    params = {"schemaType": "SEARCH"} if s["schemaType"] == "SEARCH" else None
    context.resp = api.call("GET", f"/schemas/{s['name']}", auth=context.auth, base=context.base, params=params)


@when('I request the latest content of "{alias:Q}" with the query "{q:Q}"')
def step_latest_query(context, alias, q):
    s = _schema(context, alias)
    context.resp = api.call("GET", f"/schemas/{s['name']}", auth=context.auth, base=context.base,
                            params=_query(context, q))


@when('I request version "{v:Q}" of "{alias:Q}"')
def step_version(context, v, alias):
    s = _schema(context, alias)
    params = {"schemaType": "SEARCH"} if s["schemaType"] == "SEARCH" else None
    context.resp = api.call("GET", f"/schemas/{s['name']}/{v}", auth=context.auth, base=context.base, params=params)


@when('I request version "{v:Q}" of "{alias:Q}" with the query "{q:Q}"')
def step_version_query(context, v, alias, q):
    s = _schema(context, alias)
    context.resp = api.call("GET", f"/schemas/{s['name']}/{v}", auth=context.auth, base=context.base,
                            params=_query(context, q))


@when('I send "{method:Q}" to "{path:Q}"')
def step_send(context, method, path):
    p, _, q = _expand(context, path).partition("?")
    context.resp = api.call(method, p, auth=context.auth, base=context.base,
                            params=dict(parse_qsl(q, keep_blank_values=True)) if q else None)


@when('I send "{method:Q}" to "{path:Q}" with the header "{h:Q}" set to "{v:Q}"')
def step_send_header(context, method, path, h, v):
    p, _, q = _expand(context, path).partition("?")
    context.resp = api.call(method, p, auth=context.auth, base=context.base, headers={h: v},
                            params=dict(parse_qsl(q, keep_blank_values=True)) if q else None)


@when('I send "{method:Q}" to "{path:Q}" with the content type "{ct:Q}" and this body')
def step_send_body(context, method, path, ct):
    p, _, q = _expand(context, path).partition("?")
    context.resp = api.call(method, p, auth=context.auth, base=context.base, headers={"Content-Type": ct},
                            raw_body=_expand(context, context.text).encode("utf-8"),
                            params=dict(parse_qsl(q, keep_blank_values=True)) if q else None)


@when('I send "{method:Q}" to "{path:Q}" with the header "{h:Q}" set to "{v:Q}" and this body')
def step_send_header_body(context, method, path, h, v):
    p, _, q = _expand(context, path).partition("?")
    context.resp = api.call(method, p, auth=context.auth, base=context.base,
                            headers={h: v, "Content-Type": "application/json"},
                            raw_body=_expand(context, context.text).encode("utf-8"),
                            params=dict(parse_qsl(q, keep_blank_values=True)) if q else None)


@when('I create a valid resource description schema "{alias:Q}" of resource type "{rt:Q}" with the header "{h:Q}" set to "{v:Q}"')
def step_create_with_header(context, alias, rt, h, v):
    name = api.unique_name(alias)
    _register(context, alias, name, "RESOURCE", rt)
    fields = {"name": name, "title": "T", "description": "D", "resourceType": rt}
    context.resp = api.call("POST", "/schemas", auth=context.auth, base=context.base, headers={h: v},
                            files=api.multipart(fields, "x.ttl", api.render_fixture(api.fixture_for("RESOURCE", rt))))


# --------------------------------------------------------------------------- generic response checks

@then("the response status is {code:d}")
def step_status(context, code):
    assert context.resp is not None, "no request was sent"
    assert context.resp.status_code == code, \
        f"expected {code}, got {context.resp.status_code}: {context.resp.text[:600]}"


@then('the response status is {a:d} or {b:d}')
def step_status_either(context, a, b):
    assert context.resp.status_code in (a, b), \
        f"expected {a} or {b}, got {context.resp.status_code}: {context.resp.text[:600]}"


@then('the response is a problem with status {a:d} and type "{ta:Q}", or status {b:d} and type "{tb:Q}"')
def step_problem_either(context, a, ta, b, tb):
    assert context.resp.status_code in (a, b), \
        f"expected {a} or {b}, got {context.resp.status_code}: {context.resp.text[:600]}"
    code = context.resp.status_code
    step_problem(context, code, ta if code == a else tb)


@then('the response is a problem with status {code:d} and type "{ptype:Q}"')
def step_problem(context, code, ptype):
    step_status(context, code)
    ct = context.resp.headers.get("Content-Type", "")
    assert ct.startswith("application/problem+json"), f"Content-Type is {ct!r}, expected application/problem+json"
    body = _json(context.resp)
    assert body.get("type") == ptype, f"problem type {body.get('type')!r}, expected {ptype!r}: {body}"
    assert body.get("status") in (None, code), f"problem status {body.get('status')} differs from {code}"
    context.problem = body


@then('the response is a problem with status {code:d}')
def step_problem_any_type(context, code):
    step_status(context, code)
    ct = context.resp.headers.get("Content-Type", "")
    assert ct.startswith("application/problem+json"), f"Content-Type is {ct!r}, expected application/problem+json"
    context.problem = _json(context.resp)


@then('the problem title is "{title:Q}"')
def step_problem_title(context, title):
    assert context.problem.get("title") == title, f"title {context.problem.get('title')!r}, expected {title!r}"


@then('the problem detail is "{detail:Q}"')
def step_problem_detail(context, detail):
    expected = _expand(context, detail)
    assert context.problem.get("detail") == expected, f"detail {context.problem.get('detail')!r}, expected {expected!r}"


@then("the problem detail is")
def step_problem_detail_text(context):
    expected = _expand(context, context.text.strip())
    assert context.problem.get("detail") == expected, f"detail {context.problem.get('detail')!r}, expected {expected!r}"


@then('the problem detail starts with "{prefix:Q}"')
def step_problem_prefix(context, prefix):
    detail = context.problem.get("detail") or ""
    assert detail.startswith(prefix), f"detail {detail!r} does not start with {prefix!r}"


@then('the problem detail starts with "{a:Q}" or "{b:Q}"')
def step_problem_prefix_either(context, a, b):
    detail = context.problem.get("detail") or ""
    assert detail.startswith(a) or detail.startswith(b), f"detail {detail!r} starts with neither {a!r} nor {b!r}"


@then('the problem detail does not start with "{prefix:Q}"')
def step_problem_not_prefix(context, prefix):
    detail = context.problem.get("detail") or ""
    assert not detail.startswith(prefix), f"detail {detail!r} starts with {prefix!r}"


@then('the problem has an issue with the code "{code:Q}"')
def step_issue_code(context, code):
    issues = context.problem.get("issues") or []
    assert any(i.get("code") == code for i in issues), f"no issue with code {code}: {issues}"


@then('the problem has at least {n:d} issues with the code "{code:Q}"')
def step_issue_code_n(context, n, code):
    issues = [i for i in (context.problem.get("issues") or []) if i.get("code") == code]
    assert len(issues) >= n, f"{len(issues)} issues with code {code}, expected at least {n}: {context.problem}"


@then("every issue of the problem has a code, a description and a location")
def step_issue_shape(context):
    issues = context.problem.get("issues") or []
    assert issues, "the problem has no issues"
    for i in issues:
        for key in ("code", "description", "location"):
            assert isinstance(i.get(key), str) and i.get(key), f"issue without {key}: {i}"


@then("the problem has no issues")
def step_no_issues(context):
    assert not context.problem.get("issues"), f"unexpected issues: {context.problem.get('issues')}"


@then('the response header "{h:Q}" contains "{v:Q}"')
def step_header_contains(context, h, v):
    value = context.resp.headers.get(h)
    assert value is not None and v.lower() in value.lower(), f"header {h} is {value!r}, expected to contain {v!r}"


@then("the response has a Content-Type header")
def step_has_content_type(context):
    assert context.resp.content, "the response has no body"
    assert context.resp.headers.get("Content-Type"), "the response has a body but no Content-Type"


@then('the response Content-Type is "{ct:Q}"')
def step_content_type(context, ct):
    value = context.resp.headers.get("Content-Type", "")
    assert value.split(";")[0].strip() == ct, f"Content-Type {value!r}, expected {ct!r}"


@then('the Location header is the URI of version "{v:Q}" of "{alias:Q}"')
def step_location(context, v, alias):
    s = _schema(context, alias)
    expected = f"{context.base or config.API_URL}/schemas/{s['name']}/{v}"
    loc = context.resp.headers.get("Location")
    assert loc == expected, f"Location {loc!r}, expected {expected!r}"


@then('the response field "{f:Q}" is "{v:Q}"')
def step_field_is(context, f, v):
    value = _field(_json(context.resp), f)
    expected = _expand(context, v)
    assert value == expected, f"{f} is {value!r} ({type(value).__name__}), expected the string {expected!r}"


@then('the response field "{f:Q}" is the title of "{alias:Q}"')
def step_field_title(context, f, alias):
    assert _field(_json(context.resp), f) == _schema(context, alias)["title"]


@then('the response field "{f:Q}" is the description of "{alias:Q}"')
def step_field_description(context, f, alias):
    assert _field(_json(context.resp), f) == _schema(context, alias)["description"]


@then('the response field "{f:Q}" is the changelog sent for version "{v:Q}" of "{alias:Q}"')
def step_field_changelog(context, f, v, alias):
    assert _field(_json(context.resp), f) == _schema(context, alias)["changelogs"].get(v)


@then('the response field "{f:Q}" is a list')
def step_field_list(context, f):
    assert isinstance(_field(_json(context.resp), f), list)


@then('the response field "{f:Q}" is a UUID')
def step_field_uuid(context, f):
    value = _field(_json(context.resp), f)
    assert isinstance(value, str) and UUID_RE.match(value), f"{f} is {value!r}, not a UUID"


@then('the response list "{f:Q}" holds an item with "{k:Q}" equal to "{v:Q}"')
def step_list_holds(context, f, k, v):
    items = _field(_json(context.resp), f)
    assert any(isinstance(i, dict) and i.get(k) == v for i in items), f"no item with {k}={v} in {items}"


@then('the response has the fields "{csv:Q}"')
def step_has_fields(context, csv):
    body = _json(context.resp)
    missing = [k.strip() for k in csv.split(",") if k.strip() not in body]
    assert not missing, f"missing fields {missing} in {body}"


@then('the response does not have the field "{f:Q}"')
def step_has_not_field(context, f):
    body = _json(context.resp)
    assert f not in body or body[f] is None, f"field {f} is present: {body.get(f)!r}"


# --------------------------------------------------------------------------- lists

def _metadata(context):
    body = _json(context.resp)
    assert isinstance(body.get("metadata"), list), f"no metadata list in {body}"
    return body["metadata"]


@then("the response has the paging fields")
def step_paging_fields(context):
    body = _json(context.resp)
    for k in ("page", "totalPages", "total", "pageSize", "next", "metadata"):
        assert k in body, f"paging field {k} missing in {json.dumps(body)[:400]}"


@then("the paging fields are page {p:d} and page size {s:d}")
def step_paging_values(context, p, s):
    body = _json(context.resp)
    assert body.get("page") == p and body.get("pageSize") == s, \
        f"page {body.get('page')} pageSize {body.get('pageSize')}, expected {p} and {s}"
    assert len(body["metadata"]) <= s, f"{len(body['metadata'])} items on a page of {s}"


@then("the next link is null")
def step_next_null(context):
    body = _json(context.resp)
    assert body.get("next") is None, f"next is {body.get('next')!r}, expected null"


@then("the next link is not null")
def step_next_not_null(context):
    body = _json(context.resp)
    assert body.get("next"), f"next is {body.get('next')!r}, expected a link"


@then("the list is empty")
def step_list_empty(context):
    assert _metadata(context) == [], f"list not empty: {_metadata(context)[:3]}"


@then('every listed schema has the schema type "{t:Q}"')
def step_every_type(context, t):
    bad = [i for i in _metadata(context) if i.get("schemaType") != t]
    assert not bad, f"items with another schemaType: {bad[:3]}"


@then('every listed schema has the status "{s:Q}"')
def step_every_status(context, s):
    bad = [i for i in _metadata(context) if i.get("status") != s]
    assert not bad, f"items with another status: {bad[:3]}"


@then('every listed schema has the resource type "{rt:Q}"')
def step_every_rt(context, rt):
    bad = [i for i in _metadata(context) if i.get("resourceType") != rt]
    assert not bad, f"items with another resourceType: {bad[:3]}"


@then("no listed schema has a resource type")
def step_no_rt(context):
    bad = [i for i in _metadata(context) if i.get("resourceType") not in (None, "")]
    assert not bad, f"SEARCH items with a resourceType: {bad[:3]}"


@then('every listed schema has the fields "{csv:Q}"')
def step_every_fields(context, csv):
    keys = [k.strip() for k in csv.split(",")]
    for i in _metadata(context):
        missing = [k for k in keys if k not in i]
        assert not missing, f"item {i.get('name')} misses {missing}: {i}"


@then("the listed schemas are ordered by name")
def step_ordered(context):
    names = [i.get("name") for i in _metadata(context)]
    assert names == sorted(names) or names == sorted(names, key=str.lower), f"not ordered by name: {names}"


@then('the list of schemas with the query "{q:Q}" contains "{alias:Q}"')
def step_list_contains(context, q, alias):
    name = _schema(context, alias)["name"]
    items = api.list_all(_query(context, q))
    assert any(i.get("name") == name for i in items), f"{name} not in GET /schemas?{q}"


@then('the list of schemas with the query "{q:Q}" does not contain "{alias:Q}"')
def step_list_not_contains(context, q, alias):
    name = _schema(context, alias)["name"]
    items = api.list_all(_query(context, q))
    assert not any(i.get("name") == name for i in items), f"{name} is in GET /schemas?{q}"


@then('"{alias:Q}" has the status "{status:Q}"')
def step_alias_status(context, alias, status):
    s = _schema(context, alias)
    item = api.find_schema(s["name"], s["schemaType"])
    assert item is not None, f"{s['name']} is not in the list of {s['schemaType']} schemas"
    assert item.get("status") == status, f"{alias} has status {item.get('status')}, expected {status}"


@then('"{alias:Q}" is listed with the latest version "{v:Q}"')
def step_alias_latest(context, alias, v):
    s = _schema(context, alias)
    item = api.find_schema(s["name"], s["schemaType"])
    assert item is not None, f"{s['name']} not listed"
    assert item.get("version") == v, f"listed version {item.get('version')!r}, expected {v!r}"
    if v in s["changelogs"]:
        assert item.get("changelog") == s["changelogs"][v], f"listed changelog {item.get('changelog')!r}"


@then('"{alias:Q}" is listed with its title, description, resource type and schema type')
def step_alias_listed_fields(context, alias):
    s = _schema(context, alias)
    item = api.find_schema(s["name"], s["schemaType"])
    assert item is not None, f"{s['name']} not listed"
    assert item.get("title") == s["title"], f"title {item.get('title')!r}"
    assert item.get("description") == s["description"], f"description {item.get('description')!r}"
    assert item.get("schemaType") == s["schemaType"], f"schemaType {item.get('schemaType')!r}"
    if s["schemaType"] == "RESOURCE":
        assert item.get("resourceType") == s["resourceType"], f"resourceType {item.get('resourceType')!r}"
    else:
        assert item.get("resourceType") in (None, ""), f"SEARCH item with resourceType {item.get('resourceType')!r}"


@then('the listed item of "{alias:Q}" has the fields "{csv:Q}"')
def step_listed_item_fields(context, alias, csv):
    s = _schema(context, alias)
    item = api.find_schema(s["name"], s["schemaType"])
    assert item is not None, f"{s['name']} not listed"
    missing = [k.strip() for k in csv.split(",") if k.strip() not in item]
    assert not missing, f"listed item misses {missing}: {item}"


# --------------------------------------------------------------------------- versions and content

@then('"{alias:Q}" has {n:d} versions')
def step_alias_n_versions(context, alias, n):
    resp = _versions_list(_schema(context, alias))
    assert resp.status_code == 200, f"GET versions answered {resp.status_code}: {resp.text[:300]}"
    total = resp.json().get("total")
    assert total == n, f"{alias} has {total} versions, expected {n}"


@then('no schema "{alias:Q}" was stored')
def step_not_stored(context, alias):
    """Read by a name known to be valid: the versions read answers 404 when nothing exists."""
    resp = _versions_list(_schema(context, alias))
    assert resp.status_code == 404, f"expected 404 for the never-created {alias}, got {resp.status_code}: {resp.text[:300]}"


@then('the listed versions are "{csv:Q}"')
def step_listed_versions(context, csv):
    got = sorted(str(i.get("version")) for i in _metadata(context))
    expected = sorted(v.strip() for v in csv.split(","))
    assert got == expected, f"versions {got}, expected {expected}"


@then('every listed version has the fields "{csv:Q}"')
def step_version_fields(context, csv):
    keys = [k.strip() for k in csv.split(",")]
    for i in _metadata(context):
        missing = [k for k in keys if k not in i]
        assert not missing, f"version item misses {missing}: {i}"


@then('every listed version has the name of "{alias:Q}" and the schema type "{t:Q}"')
def step_version_name_type(context, alias, t):
    name = _schema(context, alias)["name"]
    for i in _metadata(context):
        assert i.get("name") == name and i.get("schemaType") == t, f"version item {i}"


@then('no listed version has the field "{f:Q}"')
def step_version_no_field(context, f):
    bad = [i for i in _metadata(context) if f in i]
    assert not bad, f"version items with {f}: {bad[:3]}"


@then('version "{a:Q}" is listed before version "{b:Q}"')
def step_version_before(context, a, b):
    versions = [str(i.get("version")) for i in _metadata(context)]
    assert a in versions and b in versions, f"versions {versions}"
    assert versions.index(a) < versions.index(b), f"{a} is not before {b}: {versions}"


@then('the response body is the schema definition of version "{v:Q}" of "{alias:Q}"')
def step_body_is_version(context, v, alias):
    sent = _schema(context, alias)["versions"].get(v)
    assert sent is not None, f"the suite did not upload version {v} of {alias}"
    got = _parse_ttl(context.resp.text)
    assert isomorphic(got, _parse_ttl(sent)), "the returned Turtle is not isomorphic to the uploaded schema definition"
    # D21: "prefixes kept". Every prefix the upload declares is declared again with the same namespace.
    sent_prefixes = set(PREFIX_RE.findall(sent))
    got_prefixes = set(PREFIX_RE.findall(context.resp.text))
    lost = sorted(f"{p}: <{ns}>" for p, ns in sent_prefixes - got_prefixes)
    assert not lost, f"the returned Turtle does not declare the uploaded prefixes {lost}"


# --------------------------------------------------------------------------- concurrency (D54)

def _parallel(fns):
    results = [None] * len(fns)
    barrier = threading.Barrier(len(fns))

    def run(i, fn):
        barrier.wait()
        try:
            results[i] = fn()
        except Exception as exc:  # recorded, judged by the Then step
            results[i] = exc
    threads = [threading.Thread(target=run, args=(i, fn)) for i, fn in enumerate(fns)]
    for t in threads:
        t.start()
    for t in threads:
        t.join()
    return results


@when('I create {n:d} resource description schemas of resource type "{rt:Q}" at the same time')
def step_parallel_resource(context, n, rt):
    tokens.token_for("ga-admin")
    aliases = [f"P{i}" for i in range(n)]
    for a in aliases:
        _register(context, a, api.unique_name(a), "RESOURCE", rt)
    fns = []
    for a in aliases:
        s = context.schemas[a]
        fields = {"name": s["name"], "title": "T", "description": "D", "resourceType": rt}
        ttl = api.render_fixture(api.fixture_for("RESOURCE", rt))
        fns.append(lambda f=fields, t=ttl: api.call("POST", "/schemas", auth="ga-admin",
                                                     files=api.multipart(f, "x.ttl", t)))
    context.parallel = list(zip(aliases, _parallel(fns)))


@when('I create the schema "{alias:Q}" {n:d} times at the same time')
def step_parallel_same_key(context, alias, n):
    tokens.token_for("ga-admin")
    s = _schema(context, alias)
    fns = []
    for _ in range(n):
        fields = {"name": s["name"], "title": "T", "description": "D"}
        if s["schemaType"] == "SEARCH":
            fields["schemaType"] = "SEARCH"
        else:
            fields["resourceType"] = s["resourceType"]
        ttl = api.render_fixture(api.fixture_for(s["schemaType"], s["resourceType"]))
        fns.append(lambda f=fields, t=ttl: api.call("POST", "/schemas", auth="ga-admin",
                                                     files=api.multipart(f, "x.ttl", t)))
    context.parallel = [(alias, r) for r in _parallel(fns)]


@when("I create {n:d} federated search schemas at the same time")
def step_parallel_search(context, n):
    tokens.token_for("ga-admin")
    aliases = [f"P{i}" for i in range(n)]
    fns = []
    for a in aliases:
        _register(context, a, api.unique_name(a), "SEARCH", None)
        fields = {"name": context.schemas[a]["name"], "title": "T", "description": "D", "schemaType": "SEARCH"}
        ttl = api.render_fixture("search.ttl")
        fns.append(lambda f=fields, t=ttl: api.call("POST", "/schemas", auth="ga-admin",
                                                     files=api.multipart(f, "x.ttl", t)))
    context.parallel = list(zip(aliases, _parallel(fns)))


@when('I create {n:d} new versions of "{alias:Q}" at the same time')
def step_parallel_versions(context, n, alias):
    tokens.token_for("ga-admin")
    s = _schema(context, alias)
    fns = []
    for i in range(n):
        form = {"changelog": f"parallel {i}"}
        if s["schemaType"] == "SEARCH":
            form["schemaType"] = "SEARCH"
        ttl = api.render_fixture(api.fixture_for(s["schemaType"], s["resourceType"]))
        fns.append(lambda f=form, t=ttl: api.call("POST", f"/schemas/{s['name']}/versions", auth="ga-admin",
                                                   files=api.multipart(f, "x.ttl", t)))
    context.parallel = [(alias, r) for r in _parallel(fns)]


def _codes(context):
    codes = []
    for _, r in context.parallel:
        assert not isinstance(r, Exception), f"a parallel request failed: {r}"
        codes.append(r.status_code)
    return codes


@then("every answer is {code:d}")
def step_every_answer(context, code):
    codes = _codes(context)
    assert all(c == code for c in codes), f"answers {codes}"


@then("every answer is {a:d} or {b:d}")
def step_every_answer_either(context, a, b):
    codes = _codes(context)
    assert all(c in (a, b) for c in codes), f"answers {codes}"


@then("exactly one answer is {a:d} and the other answers are {b:d}")
def step_one_and_rest(context, a, b):
    codes = _codes(context)
    assert codes.count(a) == 1 and codes.count(b) == len(codes) - 1, f"answers {codes}"


@then("exactly one of the new schemas is PUBLISHED and the others are REVOKED")
def step_one_published(context):
    statuses = []
    items = {i["name"]: i for i in api.list_all({"schemaType": "RESOURCE"})}
    for alias, _ in context.parallel:
        statuses.append(items.get(context.schemas[alias]["name"], {}).get("status"))
    assert statuses.count("PUBLISHED") == 1 and statuses.count("REVOKED") == len(statuses) - 1, \
        f"statuses {statuses}"


@then('the versions of "{alias:Q}" are numbered from 1 without gaps, one more for each 201')
def step_versions_no_gaps(context, alias):
    created = _codes(context).count(201)
    resp = _versions_list(_schema(context, alias))
    assert resp.status_code == 200
    versions = sorted(int(i["version"]) for i in resp.json()["metadata"])
    assert versions == list(range(1, 2 + created)), f"versions {versions}, {created} created in parallel"


# --------------------------------------------------------------------------- webhooks

def _events(ev):
    return [e.strip() for e in ev.split(",") if e.strip()]


def _subscribe(context, body, alias=None, auth=None):
    resp = api.call("POST", "/webhooks", auth=context.auth if auth is None else auth, base=context.base,
                    json_body=body)
    if resp.status_code == 201:
        sub = resp.json()
        if alias:
            context.subs[alias] = sub
        wid = sub.get("webhookId")
        context.cleanups.append(lambda w=wid: api.call("DELETE", f"/webhooks/{w}", auth="ga-admin"))
    return resp


def _receiver_path(context, name):
    if name not in context.receivers:
        context.receivers[name] = f"/hook/{uuid.uuid4().hex}"
        receiver.configure(context.receivers[name], 200, 0)
    return context.receivers[name]


@step('a webhook receiver "{r:Q}" that answers {code:d}')
def step_receiver_answers(context, r, code):
    receiver.configure(_receiver_path(context, r), code, 0)


@given('a webhook receiver "{r:Q}" that waits {s:d} seconds before it answers')
def step_receiver_delays(context, r, s):
    receiver.configure(_receiver_path(context, r), 200, float(s))


@given('a webhook subscription "{sub:Q}" of the receiver "{r:Q}" to the events "{ev:Q}"')
def step_subscription(context, sub, r, ev):
    assert receiver.is_running(), "the webhook receiver is not running (port taken?)"
    resp = _subscribe(context, {"targetUrl": receiver.url_from_stack(_receiver_path(context, r)),
                                "events": _events(ev)}, alias=sub, auth="participant")
    _setup_ok(resp, f"subscribe {sub}")


@given('the subscription "{sub:Q}" has been deleted')
def step_subscription_deleted(context, sub):
    resp = api.call("DELETE", f"/webhooks/{context.subs[sub]['webhookId']}", auth="ga-admin")
    assert resp.status_code == 204, f"delete answered {resp.status_code}"


@when('I subscribe the receiver "{r:Q}" to the events "{ev:Q}" as "{sub:Q}"')
def step_subscribe_receiver(context, r, ev, sub):
    context.resp = _subscribe(context, {"targetUrl": receiver.url_from_stack(_receiver_path(context, r)),
                                        "events": _events(ev)}, alias=sub)


@when('I subscribe the target URL "{url:Q}" to the events "{ev:Q}"')
def step_subscribe_url(context, url, ev):
    context.resp = _subscribe(context, {"targetUrl": url, "events": _events(ev)})


@when("I subscribe with this body")
def step_subscribe_body(context):
    body = context.text.replace("{receiver}", receiver.url_from_stack(_receiver_path(context, "default")))
    resp = api.call("POST", "/webhooks", auth=context.auth, base=context.base, raw_body=body.encode("utf-8"),
                    headers={"Content-Type": "application/json"})
    if resp.status_code == 201:
        wid = resp.json().get("webhookId")
        context.cleanups.append(lambda w=wid: api.call("DELETE", f"/webhooks/{w}", auth="ga-admin"))
    context.resp = resp


@when("I list the webhook subscriptions")
def step_list_webhooks(context):
    context.resp = api.call("GET", "/webhooks", auth=context.auth, base=context.base)


@when('I delete the webhook subscription "{sub:Q}"')
def step_delete_webhook(context, sub):
    context.resp = api.call("DELETE", f"/webhooks/{context.subs[sub]['webhookId']}", auth=context.auth,
                            base=context.base)


@when("I delete a webhook subscription that does not exist")
def step_delete_unknown_webhook(context):
    context.unknown_webhook = str(uuid.uuid4())
    context.resp = api.call("DELETE", f"/webhooks/{context.unknown_webhook}", auth=context.auth, base=context.base)


@then('the response is the subscription of the receiver "{r:Q}" to the events "{ev:Q}"')
def step_is_subscription(context, r, ev):
    body = _json(context.resp)
    assert UUID_RE.match(str(body.get("webhookId"))), f"webhookId {body.get('webhookId')!r} is not a UUID"
    assert body.get("targetUrl") == receiver.url_from_stack(context.receivers[r]), f"targetUrl {body.get('targetUrl')!r}"
    assert sorted(body.get("events") or []) == sorted(_events(ev)), f"events {body.get('events')}"


def _all_webhooks():
    resp = api.call("GET", "/webhooks", auth="ga-admin")
    assert resp.status_code == 200, f"GET /webhooks answered {resp.status_code}"
    return resp.json()


@then('the webhook subscriptions contain "{sub:Q}"')
def step_webhooks_contain(context, sub):
    wid = context.subs[sub]["webhookId"]
    listing = _json(context.resp) if context.resp is not None and context.resp.request.method == "GET" \
        and context.resp.request.path_url.endswith("/webhooks") else _all_webhooks()
    assert any(w.get("webhookId") == wid for w in listing), f"{wid} not listed"


@then('the webhook subscriptions do not contain "{sub:Q}"')
def step_webhooks_not_contain(context, sub):
    wid = context.subs[sub]["webhookId"]
    assert not any(w.get("webhookId") == wid for w in _all_webhooks()), f"{wid} is still listed"


@then('no webhook subscription has the target URL "{url:Q}"')
def step_no_webhook_url(context, url):
    assert not any(w.get("targetUrl") == url for w in _all_webhooks()), f"a subscription for {url} exists"


@then('the webhook subscriptions hold exactly one subscription of the receiver "{r:Q}"')
def step_one_webhook_for_receiver(context, r):
    url = receiver.url_from_stack(context.receivers[r])
    n = sum(1 for w in _all_webhooks() if w.get("targetUrl") == url)
    assert n == 1, f"{n} subscriptions for {url}"


@then('the response has the same webhookId as "{sub:Q}"')
def step_same_webhook_id(context, sub):
    assert _json(context.resp).get("webhookId") == context.subs[sub]["webhookId"]


@then('the subscription "{sub:Q}" is gone within {s:d} seconds')
def step_subscription_gone(context, sub, s):
    wid = context.subs[sub]["webhookId"]
    gone = api.wait_until(lambda: not any(w.get("webhookId") == wid for w in _all_webhooks()), s, 1)
    assert gone, f"subscription {wid} still exists"


# --------------------------------------------------------------------------- delivered events (D24)

def _events_for(context, r, alias, etype=None):
    name = _schema(context, alias)["name"]
    out = []
    for c in receiver.calls(context.receivers[r]):
        body = c.get("body") or {}
        sname = (((body.get("data") or {}).get("schema") or {}).get("name"))
        if sname == name and (etype is None or body.get("eventType") == etype):
            out.append(c)
    return out


@then('the receiver "{r:Q}" gets the event "{etype:Q}" for "{alias:Q}"')
def step_gets_event(context, r, etype, alias):
    found = api.wait_until(lambda: _events_for(context, r, alias, etype), config.RECEIVER_WAIT_SECONDS)
    assert found, f"no {etype} event for {alias} at receiver {r}; got {[c.get('body') for c in receiver.calls(context.receivers[r])][:5]}"
    late = [c for c in found if not api.during_a_write(c["time"])]
    assert not late, (f"{len(late)} {etype} deliveries for {alias} arrived after the API had answered; "
                      "D24 delivery is synchronous, before the answer")
    context.event_call = found[-1]
    context.event = found[-1]["body"]


@then('the receiver "{r:Q}" gets no event for "{alias:Q}"')
def step_no_event(context, r, alias):
    time.sleep(config.RECEIVER_QUIET_SECONDS)
    found = _events_for(context, r, alias)
    assert not found, f"unexpected events: {[c['body'] for c in found]}"


@then('the receiver "{r:Q}" gets no event "{etype:Q}" for "{alias:Q}"')
def step_no_event_type(context, r, etype, alias):
    time.sleep(config.RECEIVER_QUIET_SECONDS)
    found = _events_for(context, r, alias, etype)
    assert not found, f"unexpected events: {[c['body'] for c in found]}"


@then('the receiver "{r:Q}" got {n:d} events "{etype:Q}" for "{alias:Q}"')
def step_n_events(context, r, n, etype, alias):
    api.wait_until(lambda: len(_events_for(context, r, alias, etype)) >= n, config.RECEIVER_WAIT_SECONDS)
    time.sleep(config.RECEIVER_QUIET_SECONDS)
    got = len(_events_for(context, r, alias, etype))
    assert got == n, f"{got} deliveries of {etype} for {alias}, expected {n}"


@then('the event is a schema event of "{alias:Q}" with the status "{status:Q}" and the version "{v:Q}"')
def step_event_payload(context, alias, status, v):
    s = _schema(context, alias)
    ev = context.event
    ct = context.event_call["headers"].get("content-type", "")
    assert ct.startswith("application/json"), f"event Content-Type {ct!r}"
    assert UUID_RE.match(str(ev.get("eventId"))), f"eventId {ev.get('eventId')!r}"
    assert ev.get("eventType") in ("SchemaPublished", "SchemaRevoked")
    assert ISO_UTC_RE.match(str(ev.get("timestamp"))), f"timestamp {ev.get('timestamp')!r} is not ISO 8601 UTC"
    data = ev.get("data") or {}
    sch, ver = data.get("schema") or {}, data.get("version") or {}
    for k in ("name", "uri", "title", "description", "schemaType", "status"):
        assert k in sch, f"data.schema.{k} missing: {sch}"
    for k in ("uri", "version", "changelog", "created"):
        assert k in ver, f"data.version.{k} missing: {ver}"
    assert sch["name"] == s["name"] and sch["title"] == s["title"] and sch["description"] == s["description"]
    assert sch["schemaType"] == s["schemaType"], f"schemaType {sch['schemaType']}"
    if s["schemaType"] == "RESOURCE":
        assert sch.get("resourceType") == s["resourceType"], f"resourceType {sch.get('resourceType')}"
    else:
        assert sch.get("resourceType") in (None, ""), f"SEARCH event with resourceType {sch.get('resourceType')}"
    assert sch["status"] == status, f"data.schema.status {sch['status']}, expected {status}"
    assert str(ver["version"]) == v, f"data.version.version {ver['version']}, expected {v}"
    # D15 builds a version URI as {scheme and host}{context path}/schemas/{name}/{version}; the event
    # is not tied to the request base, so only the absolute form and the path end are fixed.
    vuri = str(ver["uri"])
    assert re.match(r"^https?://", vuri) and vuri.endswith(f"/schemas/{s['name']}/{v}"), \
        f"data.version.uri {vuri!r} is not the D15 URI of version {v}"
    if v in s.get("changelogs", {}):
        assert ver["changelog"] == s["changelogs"][v], \
            f"data.version.changelog {ver['changelog']!r}, sent {s['changelogs'][v]!r}"
    assert ISO_UTC_RE.match(str(ver["created"])), f"data.version.created {ver['created']!r} is not ISO 8601 UTC"


@then('the receiver "{r:Q}" got {n:d} delivery attempts for "{alias:Q}"')
def step_attempts(context, r, n, alias):
    api.wait_until(lambda: len(_events_for(context, r, alias)) >= n, config.RECEIVER_WAIT_SECONDS)
    time.sleep(config.RECEIVER_QUIET_SECONDS)
    got = _events_for(context, r, alias)
    assert len(got) == n, f"{len(got)} delivery attempts, expected {n}"
    # D24 does not say whether retries reuse the eventId (that rule was in the dropped D50).
    types = {(c.get("body") or {}).get("eventType") for c in got}
    assert len(types) == 1, f"the attempts carry different event types: {types}"


# --------------------------------------------------------------------------- Provider e-mails (D25)

@step('a Provider e-mail "{subject:Q}" is sent for "{alias:Q}"')
def step_mail_sent(context, subject, alias):
    name = _schema(context, alias)["name"]
    msgs = mail.wait_for(name, subject)
    assert msgs, f"no e-mail '{subject}' for {alias}"
    time.sleep(2)  # let the e-mails to the other Providers arrive too
    msgs = mail.messages_for(name, subject)
    context.mail = msgs[0]
    context.mails = msgs
    if not hasattr(context, "mail_counts"):
        context.mail_counts = {}
    context.mail_counts[(alias, subject)] = len(msgs)


@then('the e-mail holds the lines "{csv:Q}" with the values of "{alias:Q}"')
def step_mail_lines(context, csv, alias):
    s = _schema(context, alias)
    text = context.mail["text"]
    values = {"Name": s["name"], "Title": s["title"], "Description": s["description"],
              "Resource Type": s["resourceType"]}
    if s["versions"]:
        latest = max(s["versions"], key=int)
        values["Version"] = latest
        if latest in s["changelogs"]:
            values["Changelog"] = s["changelogs"][latest]
    for label in [c.strip() for c in csv.split(",")]:
        assert label in text, f"e-mail has no line {label!r}:\n{text}"
        if label == "Version" and values.get("Version"):
            line_re = rf"(?mi)^\W*Version\W*\s*[:=]?\s*{re.escape(values['Version'])}\s*$"
            assert re.search(line_re, text), f"e-mail has no line 'Version: {values['Version']}':\n{text}"
        elif label in values and values[label]:
            assert values[label] in text, f"e-mail does not show {label} {values[label]!r}:\n{text}"


@then("the e-mails go to every Provider and to no other participant")
def step_mail_recipients(context):
    recipients = set()
    for m in context.mails:
        recipients.update(m["recipients"])
    assert recipients, "the e-mail has no recipient"
    assert config.PROVIDER_EMAILS and config.NON_PROVIDER_EMAILS, \
        "PROVIDER_EMAILS and NON_PROVIDER_EMAILS must be set (D41 stub data) for this check"
    missing = [a for a in config.PROVIDER_EMAILS if a not in recipients]
    assert not missing, f"no e-mail to the Providers {missing}"
    wrong = [a for a in config.NON_PROVIDER_EMAILS if a in recipients]
    assert not wrong, f"e-mail sent to non-Providers {wrong}"
    extra = [a for a in recipients if a not in config.PROVIDER_EMAILS]
    assert not extra, f"e-mail sent to addresses that are not Providers: {extra}"


@then('no Provider e-mail is sent for "{alias:Q}"')
def step_no_mail(context, alias):
    msgs = mail.quiet(_schema(context, alias)["name"])
    assert not msgs, f"unexpected e-mails: {[m['subject'] for m in msgs]}"


@then('no Provider e-mail "{subject:Q}" is sent for "{alias:Q}"')
def step_no_mail_subject(context, subject, alias):
    msgs = mail.quiet(_schema(context, alias)["name"], subject)
    assert not msgs, f"unexpected e-mails '{subject}': {len(msgs)}"


@then('the e-mail "{first:Q}" for "{alias:Q}" is sent before the e-mail "{second:Q}"')
def step_mail_order(context, first, alias, second):
    name = _schema(context, alias)["name"]
    a = mail.wait_for(name, first)
    b = mail.wait_for(name, second)
    assert a and b, f"missing e-mails: {first}={len(a)} {second}={len(b)}"
    # Compared per recipient: each Provider gets the first e-mail no later than the second.
    checked = 0
    for r in {x for m in a for x in m["recipients"]}:
        ta = [m["created"] for m in a if r in m["recipients"]]
        tb = [m["created"] for m in b if r in m["recipients"]]
        if ta and tb:
            checked += 1
            assert min(ta) <= min(tb), f"{r} got '{second}' before '{first}'"
    assert checked, "no recipient got both e-mails"


@when('I request the last page of the list of schemas with the query "{q:Q}"')
def step_list_last_page(context, q):
    params = _query(context, q)
    first = api.call("GET", "/schemas", auth=context.auth, base=context.base, params=params)
    assert first.status_code == 200, f"GET /schemas answered {first.status_code}"
    params["page"] = max(1, int(first.json().get("totalPages") or 1))
    context.resp = api.call("GET", "/schemas", auth=context.auth, base=context.base, params=params)


@then('no listed schema of resource type "{rt:Q}" is PUBLISHED')
def step_scope_empty(context, rt):
    left = api.published_in_scope("RESOURCE", rt)
    assert not left, f"PUBLISHED schemas of {rt}: {[i.get('name') for i in left]}"


@then("no federated search schema is listed as PUBLISHED")
def step_search_scope_empty(context):
    left = api.published_in_scope("SEARCH")
    assert not left, f"PUBLISHED federated search schemas: {[i.get('name') for i in left]}"


@when('I create a schema with the header "{h:Q}" set to "{v:Q}" and these fields')
def step_create_table_header(context, h, v):
    form, file_name, upload_name = _table_fields(context, context.table)
    ttl = api.render_fixture(file_name) if file_name else None
    context.resp = api.call("POST", "/schemas", auth=context.auth, base=context.base, headers={h: v},
                            files=api.multipart(form, file_name, ttl, upload_name=upload_name))


@then('the receiver "{r:Q}" got no call at all')
def step_receiver_no_call(context, r):
    time.sleep(config.RECEIVER_QUIET_SECONDS)
    got = receiver.calls(_receiver_path(context, r))
    assert not got, f"the receiver was called {len(got)} times"


@then('no webhook subscription has the target URL of the receiver "{r:Q}"')
def step_no_webhook_for_receiver(context, r):
    url = receiver.url_from_stack(_receiver_path(context, r))
    assert not any(w.get("targetUrl") == url for w in _all_webhooks()), f"a subscription for {url} exists"


@then('there is still only the e-mail "{subject:Q}" of the first {what} for "{alias:Q}"')
def step_mail_still_only(context, subject, what, alias):
    before = context.mail_counts[(alias, subject)]
    after = len(mail.quiet(_schema(context, alias)["name"], subject))
    assert after == before, f"{after} e-mails '{subject}' for {alias}, {before} before the failed request"


@then("the problem type is a simpl problem type URN in lowerCamelCase")
def step_problem_type_form(context):
    ptype = context.problem.get("type") or ""
    assert re.match(r"^urn:problem-type:simpl:[a-z][a-zA-Z0-9]*$", ptype), f"problem type {ptype!r}"


@then("no federated search schema is listed as PUBLISHED except one")
def step_one_search_published(context):
    published = api.published_in_scope("SEARCH")
    assert len(published) == 1, f"{len(published)} PUBLISHED federated search schemas: {[p.get('name') for p in published]}"


@given('the vocabulary registry stub holds the {kind} vocabulary "{vocab:Q}" with the term "{term:Q}"')
def step_vocab_stub(context, kind, vocab, term):
    """D42: the stub interface is written down by the code writer in INTERFACES.md and is not
    known to the suite. Set VOCAB_STUB_REGISTER_URL to a POST endpoint taking
    {"namespace", "term", "deprecated"} to run these @wip scenarios."""
    import os
    url = os.environ.get("VOCAB_STUB_REGISTER_URL", "")
    assert url, "no way to register a term in the vocabulary registry stub (D42); see COVERAGE.md"
    import requests
    resp = requests.post(url, json={"namespace": f"{config.INTERNAL_VOCABULARY_BASE}{vocab}/", "term": term,
                                    "deprecated": kind.startswith("deprecated")}, timeout=30)
    assert resp.status_code < 300, f"stub registration answered {resp.status_code}"
