"""The one shared step library of the API scenarios.

Conventions
- A schema is named by an alias in the scenario ("A", "Old"); the library gives it a unique
  real name ({A} in a path or text is replaced by that name). An alias that was never
  created is a well-formed name that does not exist.
- Setup steps ("Given ...") always run as ga-admin; "When" steps run as the current user
  ('Given I am "ga-viewer"').
- Specific steps are registered before generic ones (behave matches in order).
"""
import concurrent.futures as cf
import json
import re
import time
import uuid
from datetime import datetime
from urllib.parse import urlparse

import rdflib
from behave import given, step, then, use_step_matcher, when

from smtest import config, mail
from smtest.client import tampered_token
from smtest.world import render_fixture

use_step_matcher("re")

PROBLEM_CT = "application/problem+json"
VALID_RESOURCE = "resource-valid.ttl"
VALID_SEARCH = "search-valid.ttl"


# ---------------------------------------------------------------- helpers
def W(context):
    return context.world


def kind_of(rt):
    """Fixture kind for a resource type value (case-insensitive, D6)."""
    for k in ("Data", "Application", "Infrastructure"):
        if rt and rt.lower() == k.lower():
            return k
    return "Data"


def fail(msg, r=None):
    if r is not None:
        msg += f"\n  -> {r.request.method} {r.request.url}\n  <- {r.status_code} {r.headers.get('Content-Type')} {r.text[:800]}"
    raise AssertionError(msg)


def json_of(r):
    try:
        return r.json()
    except ValueError:
        fail("response body is not JSON", r)


def multipart(fields, files):
    """requests multipart: fields dict + files dict name -> (filename, text, content type).
    Without files, requests would send a form-encoded body (415 by D15); a scenario that leaves
    the file out still means a multipart request without the file part (operator fix, 13 Dec 2026)."""
    if not files:
        return {"files": {k: (None, v) for k, v in fields.items()}}
    return {"data": fields, "files": {k: (fn, txt.encode("utf-8"), ct) for k, (fn, txt, ct) in files.items()}}


def post_schema(context, ref, filename, kind, schema_type, resource_type, auth, title=None, description=None,
                extra=None, upload_name=None, content_type="text/turtle", accept="application/json"):
    text = render_fixture(filename, kind)
    fields = {"name": ref.name, "title": title or f"Title of {ref.name}",
              "description": description or f"Description of {ref.name}"}
    if schema_type is not None:
        fields["schemaType"] = schema_type
    if resource_type is not None:
        fields["resourceType"] = resource_type
    fields.update(extra or {})
    r = context.api.call("POST", "/schemas", auth=auth, timeout=config.SLOW_HTTP_TIMEOUT,
                         headers={"Accept": accept},
                         **multipart(fields, {"schemaFile": (upload_name or f"{ref.name}.ttl", text, content_type)}))
    if r.status_code == 201:
        ref.schema_type = schema_type or "RESOURCE"
        ref.resource_type = resource_type
        ref.versions["1"] = text
        ref.title, ref.description = fields["title"], fields["description"]
    return r


def post_version(context, ref, filename, kind, auth, changelog=None, schema_type="default", extra=None):
    text = render_fixture(filename, kind)
    fields = {"changelog": changelog if changelog is not None else f"Changelog {uuid.uuid4().hex[:8]}"}
    st = ref.schema_type if schema_type == "default" else schema_type
    if st is not None:
        fields["schemaType"] = st
    fields.update(extra or {})
    r = context.api.call("POST", f"/schemas/{ref.name}/versions", auth=auth, timeout=config.SLOW_HTTP_TIMEOUT,
                         headers={"Accept": "application/json"},
                         **multipart(fields, {"schemaFile": (f"{ref.name}.ttl", text, "text/turtle")}))
    if r.status_code == 201:
        v = str(json_of(r).get("version"))
        ref.versions[v] = text
        ref.last_changelog = fields["changelog"]
    return r


def admin_create(context, alias, schema_type, rt=None):
    ref = W(context).ref(alias)
    if schema_type == "SEARCH":
        r = post_schema(context, ref, VALID_SEARCH, None, "SEARCH", None, "ga-admin")
    else:
        r = post_schema(context, ref, VALID_RESOURCE, kind_of(rt), "RESOURCE", rt, "ga-admin")
    if r.status_code != 201:
        fail(f"setup: could not create {alias}", r)
    return ref


def status_of(context, ref):
    """Status of a schema as GET /schemas shows it (D7: tests read the status there)."""
    items = context.admin_api.find(ref.name, ref.schema_type, ref.resource_type if ref.schema_type == "RESOURCE" else None)
    if len(items) != 1:
        fail(f"expected one list item for {ref.name} ({ref.schema_type}), found {len(items)}: {items}")
    return items[0].get("status"), items[0]


def poll(fn, seconds):
    deadline = time.time() + seconds
    value = fn()
    while not value and time.time() < deadline:
        time.sleep(0.2)
        value = fn()
    return value


def events_for(context, ep, alias, event_type=None):
    w = W(context)
    path = w.endpoint_path(ep)
    if not context.receiver:
        fail("the webhook receiver is not running")
    endpoint = context.receiver.endpoint(path)
    name = w.ref(alias).name
    out = []
    for c in endpoint.calls[w.marks.get(ep, 0):]:
        b = c.get("body") or {}
        s = ((b.get("data") or {}).get("schema") or {})
        if s.get("name") == name and (event_type is None or b.get("eventType") == event_type):
            out.append(c)
    return out


def dig(body, path):
    cur = body
    for part in path.split("."):
        if isinstance(cur, list):
            cur = cur[int(part)]
        elif isinstance(cur, dict) and part in cur:
            cur = cur[part]
        else:
            return KeyError
    return cur


def graph(text):
    return rdflib.Graph().parse(data=text, format="turtle")


def isomorphic(a, b):
    from rdflib.compare import to_isomorphic
    return to_isomorphic(graph(a)) == to_isomorphic(graph(b))


# ---------------------------------------------------------------- who calls
@given(r'I am "(?P<user>[^"]+)"')
def step_i_am(context, user):
    context.auth = user


@given(r'I send no token')
def step_no_token(context):
    context.auth = None


@given(r'I send a tampered token')
def step_tampered(context):
    context.auth = ("raw", "Bearer " + tampered_token())


@given(r'I send a malformed token')
def step_malformed(context):
    context.auth = ("raw", "Bearer not-a-jwt")


@given(r'I send an expired token')
def step_expired(context):
    if not config.SHORT_TOKEN_CLIENT:
        fail("SHORT_TOKEN_CLIENT is not set (question Q-ENV-2 in COVERAGE.md)")
    import requests
    r = requests.post(config.TOKEN_URL, data={"grant_type": "password", "client_id": config.SHORT_TOKEN_CLIENT,
                                              "username": config.USERS["ga-admin"], "password": config.USER_PASSWORD},
                      timeout=30)
    if r.status_code != 200:
        fail("could not get a short-lived token", r)
    time.sleep(config.SHORT_TOKEN_LIFESPAN_SECONDS + 2)
    context.auth = ("raw", "Bearer " + r.json()["access_token"])


# ---------------------------------------------------------------- setup (as ga-admin)
@given(r'no resource description schema of resource type "(?P<rt>\w+)" is published')
def step_clear_resource_scope(context, rt):
    context.admin_api.clear_scope("RESOURCE", rt)


@given(r'no federated search schema is published')
def step_clear_search_scope(context):
    context.admin_api.clear_scope("SEARCH")


@given(r'a published resource description schema "(?P<alias>\w+)" of resource type "(?P<rt>\w+)"')
def step_published_resource(context, alias, rt):
    context.admin_api.clear_scope("RESOURCE", rt)
    ref = admin_create(context, alias, "RESOURCE", rt)
    st, _ = status_of(context, ref)
    if st != "PUBLISHED":
        fail(f"setup: {alias} should be PUBLISHED in an empty scope (D7), list shows {st}")


@given(r'a revoked resource description schema "(?P<alias>\w+)" of resource type "(?P<rt>\w+)"')
def step_revoked_resource(context, alias, rt):
    step_published_resource(context, alias, rt)
    ref = W(context).ref(alias)
    r = context.admin_api.revoke(ref.name, "RESOURCE")
    if r.status_code != 200:
        fail(f"setup: could not revoke {alias}", r)


@given(r'a resource description schema "(?P<alias>\w+)" of resource type "(?P<rt>\w+)" stored as revoked')
def step_stored_revoked(context, alias, rt):
    """Created while another schema of the scope is PUBLISHED (D7)."""
    if not context.admin_api.published_in_scope("RESOURCE", rt):
        admin_create(context, alias + "Holder", "RESOURCE", rt)
    ref = admin_create(context, alias, "RESOURCE", rt)
    st, _ = status_of(context, ref)
    if st != "REVOKED":
        fail(f"setup: {alias} should be stored as REVOKED (D7), list shows {st}")


@given(r'a published federated search schema "(?P<alias>\w+)"')
def step_published_search(context, alias):
    context.admin_api.clear_scope("SEARCH")
    ref = admin_create(context, alias, "SEARCH")
    st, _ = status_of(context, ref)
    if st != "PUBLISHED":
        fail(f"setup: {alias} should be PUBLISHED (D8), list shows {st}")


@given(r'a revoked federated search schema "(?P<alias>\w+)"')
def step_revoked_search(context, alias):
    step_published_search(context, alias)
    ref = W(context).ref(alias)
    r = context.admin_api.revoke(ref.name, "SEARCH")
    if r.status_code != 200:
        fail(f"setup: could not revoke {alias}", r)


@given(r'"(?P<alias>\w+)" has (?P<n>\d+) versions')
def step_has_versions(context, alias, n):
    ref = W(context).ref(alias)
    while len(ref.versions) < int(n):
        fname = VALID_SEARCH if ref.schema_type == "SEARCH" else VALID_RESOURCE
        r = post_version(context, ref, fname, kind_of(ref.resource_type), "ga-admin")
        if r.status_code != 201:
            fail(f"setup: could not add a version to {alias}", r)


@step(r'"(?P<alias>\w+)" is revoked again after the scenario')
def step_cleanup_revoke(context, alias):
    ref = W(context).ref(alias)
    W(context).cleanup_revoke.append((ref.name, ref.schema_type))


# ---------------------------------------------------------------- webhook setup
@given(r'endpoint "(?P<ep>\w+)" answers (?P<code>\d+)')
def step_ep_answers(context, ep, code):
    context.receiver.endpoint(W(context).endpoint_path(ep)).status = int(code)


@given(r'endpoint "(?P<ep>\w+)" answers (?P<code>\d+) to the first (?P<n>\d+) calls')
def step_ep_fails_first(context, ep, code, n):
    e = context.receiver.endpoint(W(context).endpoint_path(ep))
    e.fail_status, e.fail_first = int(code), int(n)


@given(r'endpoint "(?P<ep>\w+)" waits (?P<s>\d+) seconds before it answers')
def step_ep_delay(context, ep, s):
    context.receiver.endpoint(W(context).endpoint_path(ep)).delay = float(s)


@given(r'endpoint "(?P<ep>\w+)" is subscribed to "(?P<events>[^"]*)"')
def step_ep_subscribed(context, ep, events):
    w = W(context)
    body = {"targetUrl": w.endpoint_url(ep), "events": [e.strip() for e in events.split(",") if e.strip()]}
    r = context.admin_api.call("POST", "/webhooks", auth="participant", json=body,
                               headers={"Accept": "application/json"})
    if r.status_code != 201:
        fail(f"setup: subscription of {ep} failed", r)
    wid = json_of(r)["webhookId"]
    w.webhook_ids[ep] = wid
    w.cleanup_webhooks.add(wid)
    w.marks[ep] = len(context.receiver.endpoint(w.endpoint_path(ep)).calls) if context.receiver else 0


@given(r'I mark the calls endpoint "(?P<ep>\w+)" has received so far')
def step_mark(context, ep):
    w = W(context)
    w.marks[ep] = len(context.receiver.endpoint(w.endpoint_path(ep)).calls)


# ---------------------------------------------------------------- schema writes
@when(r'I create the resource description schema "(?P<alias>\w+)" of resource type "(?P<rt>\w+)" from file "(?P<fx>[^"]+)"')
def step_create_resource_file(context, alias, rt, fx):
    W(context).last = post_schema(context, W(context).ref(alias), fx, kind_of(rt), "RESOURCE", rt, context.auth)


@when(r'I create the resource description schema "(?P<alias>\w+)" of resource type "(?P<rt>\w+)" with a "(?P<kind>\w+)" offering shape')
def step_create_resource_mismatch(context, alias, rt, kind):
    W(context).last = post_schema(context, W(context).ref(alias), VALID_RESOURCE, kind, "RESOURCE", rt, context.auth)


@when(r'I create the resource description schema "(?P<alias>\w+)" of resource type "(?P<rt>\w+)" accepting "(?P<accept>[^"]+)"')
def step_create_resource_accept(context, alias, rt, accept):
    W(context).last = post_schema(context, W(context).ref(alias), VALID_RESOURCE, kind_of(rt), "RESOURCE", rt,
                                  context.auth, accept=accept)


@when(r'I create the resource description schema "(?P<alias>\w+)" of resource type "(?P<rt>\w+)" without a schema type')
def step_create_resource_default(context, alias, rt):
    W(context).last = post_schema(context, W(context).ref(alias), VALID_RESOURCE, kind_of(rt), None, rt, context.auth)


@when(r'I create the resource description schema "(?P<alias>\w+)" of resource type "(?P<rt>\w+)"')
def step_create_resource(context, alias, rt):
    W(context).last = post_schema(context, W(context).ref(alias), VALID_RESOURCE, kind_of(rt), "RESOURCE", rt, context.auth)


@when(r'I create the federated search schema "(?P<alias>\w+)" from file "(?P<fx>[^"]+)"')
def step_create_search_file(context, alias, fx):
    W(context).last = post_schema(context, W(context).ref(alias), fx, None, "SEARCH", None, context.auth)


@when(r'I create the federated search schema "(?P<alias>\w+)" with resource type "(?P<rt>\w+)"')
def step_create_search_rt(context, alias, rt):
    W(context).last = post_schema(context, W(context).ref(alias), VALID_SEARCH, None, "SEARCH", rt, context.auth)


@when(r'I create the federated search schema "(?P<alias>\w+)"')
def step_create_search(context, alias):
    W(context).last = post_schema(context, W(context).ref(alias), VALID_SEARCH, None, "SEARCH", None, context.auth)


@given(r'"(?P<a>\w+)" and "(?P<b>\w+)" get names that differ only in the alias')
def step_shared_prefix(context, a, b):
    """One counter value for both names, so only the alias decides their order (D31)."""
    from smtest import world as wm
    n = next(wm._counter)
    for alias in (a, b):
        W(context).schemas[alias] = wm.SchemaRef(alias, f"Sm{wm.RUN_ID}{n:04d}{alias}")


@when(r'I send POST /schemas with the fields')
def step_post_schemas_fields(context):
    """Table | field | value |. schemaFile value: '<fixture> [<Kind>] [as <upload file name>]'."""
    w = W(context)
    fields, files = {}, {}
    alias_for_name = None
    for row in context.table:
        field, value = row["field"], row["value"]
        if field == "schemaFile":
            m = re.match(r"^(\S+)(?:\s+(Data|Application|Infrastructure))?(?:\s+as\s+(\S+))?(?:\s+type\s+(\S+))?$", value)
            fx, kind, upload, ctype = m.group(1), m.group(2) or "Data", m.group(3), m.group(4) or "text/turtle"
            files["schemaFile"] = (upload or "schema.ttl", render_fixture(fx, kind), ctype)
        else:
            mm = re.fullmatch(r"\{(\w+)\}", value)
            if field == "name" and mm:
                alias_for_name = mm.group(1)
            fields[field] = w.subst(value)
    r = context.api.call("POST", "/schemas", auth=context.auth, timeout=config.SLOW_HTTP_TIMEOUT,
                         headers={"Accept": "application/json"}, **multipart(fields, files))
    if r.status_code == 201 and alias_for_name:
        ref = w.ref(alias_for_name)
        ref.schema_type = fields.get("schemaType", "RESOURCE")
        ref.resource_type = fields.get("resourceType")
        ref.versions["1"] = files.get("schemaFile", ("", "", ""))[1]
    w.last = r


@when(r'I send POST /schemas as JSON instead of multipart')
def step_post_schemas_json(context):
    w = W(context)
    body = {"name": w.ref("Json").name, "title": "T", "description": "D", "resourceType": "Data",
            "schemaType": "RESOURCE", "schemaFile": render_fixture(VALID_RESOURCE, "Data")}
    w.last = context.api.call("POST", "/schemas", auth=context.auth, json=body, headers={"Accept": "application/json"})


@when(r'I add a version to "(?P<alias>\w+)" with changelog "(?P<cl>[^"]*)"')
def step_add_version_cl(context, alias, cl):
    ref = W(context).ref(alias)
    fname = VALID_SEARCH if ref.schema_type == "SEARCH" else VALID_RESOURCE
    W(context).last = post_version(context, ref, fname, kind_of(ref.resource_type), context.auth, changelog=cl)


@when(r'I add a version to "(?P<alias>\w+)" from file "(?P<fx>[^"]+)"')
def step_add_version_file(context, alias, fx):
    ref = W(context).ref(alias)
    W(context).last = post_version(context, ref, fx, kind_of(ref.resource_type), context.auth)


@when(r'I add a version to "(?P<alias>\w+)" with a "(?P<kind>\w+)" offering shape')
def step_add_version_kind(context, alias, kind):
    ref = W(context).ref(alias)
    W(context).last = post_version(context, ref, VALID_RESOURCE, kind, context.auth)


@when(r'I add a version to "(?P<alias>\w+)" without a schema type')
def step_add_version_default(context, alias):
    ref = W(context).ref(alias)
    W(context).last = post_version(context, ref, VALID_RESOURCE, kind_of(ref.resource_type), context.auth, schema_type=None)


@when(r'I add a version to "(?P<alias>\w+)"')
def step_add_version(context, alias):
    ref = W(context).ref(alias)
    fname = VALID_SEARCH if ref.schema_type == "SEARCH" else VALID_RESOURCE
    W(context).last = post_version(context, ref, fname, kind_of(ref.resource_type), context.auth)


@when(r'I send POST /schemas/(?P<name>\S+)/versions with the fields')
def step_post_versions_fields(context, name):
    """Table | field | value |; the path name may be {Alias} or a literal (also an invalid one)."""
    w = W(context)
    fields, files = {}, {}
    for row in context.table:
        field, value = row["field"], row["value"]
        if field == "schemaFile":
            m = re.match(r"^(\S+)(?:\s+(Data|Application|Infrastructure))?(?:\s+as\s+(\S+))?$", value)
            files["schemaFile"] = (m.group(3) or "schema.ttl", render_fixture(m.group(1), m.group(2) or "Data"), "text/turtle")
        else:
            fields[field] = w.subst(value)
    r = context.api.call("POST", f"/schemas/{w.subst(name)}/versions", auth=context.auth,
                         timeout=config.SLOW_HTTP_TIMEOUT, headers={"Accept": "application/json"},
                         **multipart(fields, files))
    mm = re.fullmatch(r"\{(\w+)\}", name)
    if r.status_code == 201 and mm and "schemaFile" in files:
        w.ref(mm.group(1)).versions[str(json_of(r).get("version"))] = files["schemaFile"][1]
    w.last = r


@when(r'I revoke "(?P<alias>\w+)"')
def step_revoke(context, alias):
    ref = W(context).ref(alias)
    W(context).last = context.api.revoke(ref.name, ref.schema_type, auth=context.auth)


@when(r"I send PATCH \"(?P<path>[^\"]+)\" with body '(?P<body>.*)' and header \"(?P<h>[^\"]+)\" set to \"(?P<v>[^\"]*)\"")
def step_patch_header(context, path, body, h, v):
    headers = {"Content-Type": "application/json", h: v}
    W(context).last = context.api.call("PATCH", W(context).subst(path), auth=context.auth, data=body.encode(),
                                       headers=headers, timeout=config.SLOW_HTTP_TIMEOUT)


@when(r"I send PATCH \"(?P<path>[^\"]+)\" with body '(?P<body>.*)'")
def step_patch(context, path, body):
    W(context).last = context.api.call("PATCH", W(context).subst(path), auth=context.auth, data=body.encode(),
                                       headers={"Content-Type": "application/json", "Accept": "application/json"},
                                       timeout=config.SLOW_HTTP_TIMEOUT)


@when(r'I send (?P<method>POST|PATCH) "(?P<path>[^"]+)" with content type "(?P<ct>[^"]+)" and body "(?P<body>[^"]*)"')
def step_raw_body(context, method, path, ct, body):
    W(context).last = context.api.call(method, W(context).subst(path), auth=context.auth,
                                       data=W(context).subst(body).encode(), headers={"Content-Type": ct})


@when(r'I GET "(?P<path>[^"]+)" with header "(?P<h>[^"]+)" set to "(?P<v>[^"]*)"')
def step_get_header(context, path, h, v):
    W(context).last = context.api.call("GET", W(context).subst(path), auth=context.auth, headers={h: v})


@when(r'I GET "(?P<path>[^"]+)"')
def step_get(context, path):
    W(context).last = context.api.call("GET", W(context).subst(path), auth=context.auth)


# ---------------------------------------------------------------- concurrency (D54)
@when(r'I create (?P<n>\d+) resource description schemas of resource type "(?P<rt>\w+)" in parallel')
def step_parallel_resource(context, n, rt):
    w = W(context)
    refs = [w.ref(f"Par{i}") for i in range(int(n))]
    with cf.ThreadPoolExecutor(max_workers=int(n)) as ex:
        w.parallel = list(ex.map(lambda ref: post_schema(context, ref, VALID_RESOURCE, kind_of(rt), "RESOURCE", rt, "ga-admin"), refs))
    w.parallel_refs = refs


@when(r'I create (?P<n>\d+) federated search schemas in parallel')
def step_parallel_search(context, n):
    w = W(context)
    refs = [w.ref(f"ParS{i}") for i in range(int(n))]
    with cf.ThreadPoolExecutor(max_workers=int(n)) as ex:
        w.parallel = list(ex.map(lambda ref: post_schema(context, ref, VALID_SEARCH, None, "SEARCH", None, "ga-admin"), refs))
    w.parallel_refs = refs


@when(r'I create the resource description schema "(?P<alias>\w+)" of resource type "(?P<rt>\w+)" (?P<n>\d+) times in parallel')
def step_parallel_same_key(context, alias, rt, n):
    w = W(context)
    ref = w.ref(alias)
    with cf.ThreadPoolExecutor(max_workers=int(n)) as ex:
        w.parallel = list(ex.map(lambda _: post_schema(context, ref, VALID_RESOURCE, kind_of(rt), "RESOURCE", rt, "ga-admin"), range(int(n))))


@when(r'I add (?P<n>\d+) versions to "(?P<alias>\w+)" in parallel')
def step_parallel_versions(context, n, alias):
    w = W(context)
    ref = w.ref(alias)
    with cf.ThreadPoolExecutor(max_workers=int(n)) as ex:
        w.parallel = list(ex.map(lambda _: post_version(context, ref, VALID_RESOURCE, kind_of(ref.resource_type), "ga-admin"), range(int(n))))


@then(r'exactly one answer is (?P<a>\d+) and the others are (?P<b>\d+)')
def step_one_and_rest(context, a, b):
    codes = [r.status_code for r in W(context).parallel]
    if codes.count(int(a)) != 1 or codes.count(int(b)) != len(codes) - 1:
        fail(f"expected one {a} and {len(codes) - 1} x {b}, got {sorted(codes)}")


@then(r'every answer is (?P<code>\d+)')
def step_all_answers(context, code):
    codes = [r.status_code for r in W(context).parallel]
    if any(c != int(code) for c in codes):
        bad = next(r for r in W(context).parallel if r.status_code != int(code))
        fail(f"expected all {code}, got {sorted(codes)}", bad)


@then(r'every answer is (?P<a>\d+) or (?P<b>\d+)')
def step_all_answers_two(context, a, b):
    codes = [r.status_code for r in W(context).parallel]
    if any(c not in (int(a), int(b)) for c in codes):
        fail(f"expected only {a} or {b}, got {sorted(codes)}")


@then(r'exactly one of the parallel schemas is published and the others are revoked')
def step_one_published(context):
    w = W(context)
    statuses = [status_of(context, ref)[0] for ref in w.parallel_refs]
    if statuses.count("PUBLISHED") != 1 or statuses.count("REVOKED") != len(statuses) - 1:
        fail(f"expected one PUBLISHED and the rest REVOKED, got {statuses}")


@then(r'the federated search schema that got 201 is the only published one')
def step_search_winner_published(context):
    w = W(context)
    winners = [ref for ref, r in zip(w.parallel_refs, w.parallel) if r.status_code == 201]
    if len(winners) != 1:
        fail(f"expected one 201 answer, got {[r.status_code for r in w.parallel]}")
    published = context.admin_api.published_in_scope("SEARCH")
    names = [i.get("name") for i in published]
    if names != [winners[0].name]:
        fail(f"published SEARCH schemas are {names}, expected only {winners[0].name} (D8, D54)")


@then(r'the versions answered for "(?P<alias>\w+)" are distinct and the versions list is 1 to the last of them')
def step_parallel_versions_consistent(context, alias):
    w = W(context)
    ref = w.ref(alias)
    created = [str(json_of(r).get("version")) for r in w.parallel if r.status_code == 201]
    if len(set(created)) != len(created):
        fail(f"two answers got the same version: {created}")
    listed = sorted(int(v["version"]) for v in context.admin_api.versions_all(ref.name, ref.schema_type))
    expected = list(range(1, 2 + len(created)))
    if listed != expected:
        fail(f"versions list {listed}, expected {expected} after {len(created)} successful new versions")


# ---------------------------------------------------------------- webhook actions
@when(r'I subscribe endpoint "(?P<ep>\w+)" to "(?P<events>[^"]*)"')
def step_subscribe(context, ep, events):
    w = W(context)
    body = {"targetUrl": w.endpoint_url(ep), "events": [e.strip() for e in events.split(",") if e.strip()]}
    if context.receiver:
        w.marks.setdefault(ep, len(context.receiver.endpoint(w.endpoint_path(ep)).calls))
    r = context.api.call("POST", "/webhooks", auth=context.auth, json=body, headers={"Accept": "application/json"})
    if r.status_code == 201:
        wid = json_of(r).get("webhookId")
        w.webhook_ids[ep] = wid
        w.cleanup_webhooks.add(wid)
    w.last = r


@when(r'I subscribe the target URL "(?P<url>[^"]*)" to (?P<events>\[.*\])')
def step_subscribe_raw(context, url, events):
    w = W(context)
    body = {"targetUrl": w.subst(url), "events": json.loads(events)}
    r = context.api.call("POST", "/webhooks", auth=context.auth, json=body, headers={"Accept": "application/json"})
    if r.status_code == 201:
        w.cleanup_webhooks.add(json_of(r).get("webhookId"))
    w.last = r


@when(r'I subscribe the target URL "(?P<url>[^"]*)" without events')
def step_subscribe_no_events(context, url):
    w = W(context)
    r = context.api.call("POST", "/webhooks", auth=context.auth, json={"targetUrl": w.subst(url)},
                         headers={"Accept": "application/json"})
    if r.status_code == 201:
        w.cleanup_webhooks.add(json_of(r).get("webhookId"))
    w.last = r


@when(r'I list the webhook subscriptions')
def step_list_webhooks(context):
    W(context).last = context.api.call("GET", "/webhooks", auth=context.auth, headers={"Accept": "application/json"})


@when(r'I delete the subscription of endpoint "(?P<ep>\w+)"')
def step_delete_sub(context, ep):
    wid = W(context).webhook_ids[ep]
    W(context).last = context.api.call("DELETE", f"/webhooks/{wid}", auth=context.auth)


@when(r'I delete the subscription with a random id')
def step_delete_random(context):
    W(context).last = context.api.call("DELETE", f"/webhooks/{uuid.uuid4()}", auth=context.auth)


# ---------------------------------------------------------------- generic response checks
@then(r'the response status is (?P<code>\d+)')
def step_status(context, code):
    r = W(context).last
    if r.status_code != int(code):
        fail(f"expected status {code}", r)


@then(r'the response status is (?P<a>\d+) or (?P<b>\d+)')
def step_status_either(context, a, b):
    r = W(context).last
    if r.status_code not in (int(a), int(b)):
        fail(f"expected status {a} or {b}", r)


@then(r'the response is a problem with status (?P<code>\d+)')
def step_problem(context, code):
    r = W(context).last
    if r.status_code != int(code):
        fail(f"expected status {code}", r)
    ct = r.headers.get("Content-Type", "")
    if not ct.startswith(PROBLEM_CT):
        fail(f"expected Content-Type {PROBLEM_CT}", r)
    body = json_of(r)
    if body.get("status") not in (None, int(code)):
        fail(f"problem status field {body.get('status')} differs from {code}", r)


@then(r'the response is a server error problem')
def step_server_error_problem(context):
    """D37 keeps the exact 500 answer to component tests; end to end any 5xx problem is accepted."""
    r = W(context).last
    if not 500 <= r.status_code <= 599:
        fail("expected a 5xx answer", r)
    if not r.headers.get("Content-Type", "").startswith(PROBLEM_CT):
        fail(f"expected Content-Type {PROBLEM_CT} (D44, API-44)", r)
    json_of(r)


@then(r'the problem type is "(?P<t>[^"]+)"')
def step_problem_type(context, t):
    r = W(context).last
    if json_of(r).get("type") != t:
        fail(f"expected problem type {t}", r)


@then(r'the problem title is "(?P<t>[^"]+)"')
def step_problem_title(context, t):
    r = W(context).last
    if json_of(r).get("title") != t:
        fail(f"expected problem title {t}", r)


@then(r'the problem detail is "(?P<d>.*)"')
def step_problem_detail(context, d):
    r = W(context).last
    want = W(context).subst(d)
    if json_of(r).get("detail") != want:
        fail(f"expected problem detail {want!r}", r)


@then(r'the problem detail starts with "(?P<a>[^"]*)" or "(?P<b>[^"]*)"')
def step_problem_detail_prefix2(context, a, b):
    r = W(context).last
    detail = str(json_of(r).get("detail") or "")
    if not (detail.startswith(a) or detail.startswith(b)):
        fail(f"expected detail to start with {a!r} or {b!r}", r)


@then(r'the problem detail starts with "(?P<p>[^"]*)"')
def step_problem_detail_prefix(context, p):
    r = W(context).last
    if not str(json_of(r).get("detail") or "").startswith(p):
        fail(f"expected detail to start with {p!r}", r)


@then(r'the problem has an issue with code "(?P<c>\w+)"')
def step_problem_issue(context, c):
    r = W(context).last
    issues = json_of(r).get("issues") or []
    if not any(i.get("code") == c for i in issues):
        fail(f"expected an issue with code {c}", r)


@then(r'every problem issue has a code, a description and a location')
def step_problem_issue_fields(context):
    r = W(context).last
    issues = json_of(r).get("issues") or []
    if not issues:
        fail("expected at least one issue", r)
    for i in issues:
        if not all(isinstance(i.get(k), str) and i.get(k) for k in ("code", "description", "location")):
            fail(f"issue without code, description or location: {i}", r)


@then(r'the problem reveals no internals')
def step_no_internals(context):
    r = W(context).last
    text = r.text
    leaks = [m for m in ("Exception", "\tat ", "java.", "org.apache", "springframework", "Traceback", "fuseki", "Fuseki")
             if m in text]
    if leaks:
        fail(f"the error answer reveals internals ({leaks}) (OWT-A02)", r)


@then(r'the problem has no validation issues')
def step_problem_no_issues(context):
    r = W(context).last
    if json_of(r).get("issues"):
        fail("expected no validation issues", r)


@then(r'the response content type is "(?P<ct>[^"]+)"')
def step_content_type(context, ct):
    r = W(context).last
    if not r.headers.get("Content-Type", "").startswith(ct):
        fail(f"expected Content-Type {ct}", r)


@then(r'the response has the header "(?P<h>[^"]+)" containing "(?P<v>[^"]+)"')
def step_header_contains(context, h, v):
    r = W(context).last
    if v.lower() not in r.headers.get(h, "").lower():
        fail(f"expected header {h} to contain {v}; headers {dict(r.headers)}", r)


@then(r'the Location header is the URI of version "(?P<v>\d+)" of "(?P<alias>\w+)"')
def step_location(context, v, alias):
    r = W(context).last
    # D15: absolute URI built from the request, no query string. A gateway stand-in (D26)
    # may change scheme and host, so the path is compared and the URI must be absolute.
    want_path = urlparse(f"{config.API_URL}/schemas/{W(context).ref(alias).name}/{v}").path
    got = r.headers.get("Location") or ""
    u = urlparse(got)
    if u.scheme not in ("http", "https") or not u.netloc or u.query or u.path != want_path:
        fail(f"expected an absolute Location with path {want_path} and no query, got {got!r}", r)


@then(r'the response field "(?P<f>[\w.]+)" is the string "(?P<v>[^"]*)"')
def step_field_string(context, f, v):
    r = W(context).last
    got = dig(json_of(r), f)
    want = W(context).subst(v)
    if not isinstance(got, str) or got != want:
        fail(f"expected field {f} to be the string {want!r}, got {got!r}", r)


@then(r'the response field "(?P<f>[\w.]+)" is "(?P<v>[^"]*)"')
def step_field_is(context, f, v):
    r = W(context).last
    got = dig(json_of(r), f)
    want = W(context).subst(v)
    if got is KeyError or str(got) != want:
        fail(f"expected field {f} = {want!r}, got {got!r}", r)


@then(r'the response field "(?P<f>[\w.]+)" is absent or null')
def step_field_absent(context, f):
    r = W(context).last
    got = dig(json_of(r), f)
    if got is not KeyError and got is not None:
        fail(f"expected field {f} to be absent or null, got {got!r}", r)


@then(r'the response field "(?P<f>[\w.]+)" is null')
def step_field_null(context, f):
    r = W(context).last
    got = dig(json_of(r), f)
    if got is not None:
        fail(f"expected field {f} to be null, got {got!r}", r)


@then(r'the response field "(?P<f>[\w.]+)" is a UUID')
def step_field_uuid(context, f):
    r = W(context).last
    try:
        uuid.UUID(str(dig(json_of(r), f)))
    except ValueError:
        fail(f"expected field {f} to be a UUID", r)


@then(r'if the external namespace is configured, the response warnings contain the code "(?P<c>\w+)"')
def step_warnings_if_configured(context, c):
    """Which namespaces the SDK skips is not specified (D23). Assert the code only when the
    build declares EXTERNAL_VOCABULARY_BASE as external."""
    if not config.EXTERNAL_VOCABULARY_BASE_SET:
        print("  note: EXTERNAL_VOCABULARY_BASE not set; warning code not asserted (D23)")
        return
    step_warnings(context, c)


@then(r'the response warnings contain the code "(?P<c>\w+)"')
def step_warnings(context, c):
    r = W(context).last
    warnings = json_of(r).get("validationWarnings") or []
    if not any(x.get("code") == c for x in warnings):
        fail(f"expected a validation warning with code {c}", r)


@then(r'the response body is Turtle isomorphic to version "(?P<v>\d+)" of "(?P<alias>\w+)"')
def step_turtle_iso(context, v, alias):
    r = W(context).last
    if r.status_code != 200:
        fail("expected 200 with Turtle content", r)
    if not r.headers.get("Content-Type", "").startswith("text/turtle"):
        fail("expected Content-Type text/turtle", r)
    ref = W(context).ref(alias)
    if v not in ref.versions:
        fail(f"the test did not upload version {v} of {alias}")
    try:
        same = isomorphic(r.text, ref.versions[v])
    except Exception as exc:
        fail(f"response is not parseable Turtle: {exc}", r)
    if not same:
        fail(f"content is not isomorphic to the upload of version {v} (D21)", r)


# ---------------------------------------------------------------- list and paging checks
@then(r'the response is a page with page (?P<p>\d+) and page size (?P<s>\d+)')
def step_page(context, p, s):
    r = W(context).last
    body = json_of(r)
    for k in ("page", "totalPages", "total", "pageSize", "metadata"):
        if k not in body:
            fail(f"paging wrapper misses {k} (D30)", r)
    if "next" not in body:
        fail("paging wrapper misses next (D30)", r)
    if body["page"] != int(p) or body["pageSize"] != int(s):
        fail(f"expected page {p} and pageSize {s}", r)
    if len(body["metadata"]) > int(s):
        fail(f"page holds more than {s} items", r)


@then(r'the response lists no schemas')
def step_lists_none(context):
    r = W(context).last
    if json_of(r).get("metadata"):
        fail("expected an empty list", r)


@then(r'every listed schema has (?P<f>schemaType|status|resourceType) "(?P<v>\w+)"')
def step_every_listed(context, f, v):
    r = W(context).last
    for item in json_of(r).get("metadata") or []:
        if item.get(f) != v:
            fail(f"item {item.get('name')} has {f}={item.get(f)!r}, expected {v}", r)


@then(r'no listed schema has a resourceType')
def step_no_rt(context):
    r = W(context).last
    for item in json_of(r).get("metadata") or []:
        if item.get("resourceType") not in (None, ""):
            fail(f"SEARCH item {item.get('name')} has a resourceType (D30)", r)


@then(r'"(?P<a>\w+)" is listed before "(?P<b>\w+)"')
def step_listed_before(context, a, b):
    """Only the scenario's own names are compared: other runs leave names in the store and
    D31 does not fix the collation. Both names differ only after the shared prefix (see the
    step that gives them one prefix). The store is never reset (D40), so the two names can be
    on any page: every page is read (operator fix, 13 Dec 2026)."""
    r = W(context).last
    names = [i.get("name") for i in context.api.list_all({}, auth=context.auth)]
    na, nb = W(context).ref(a).name, W(context).ref(b).name
    if na not in names or nb not in names:
        fail(f"expected both {na} and {nb} in the list", r)
    if names.index(na) > names.index(nb):
        fail(f"{na} is listed after {nb}; D31 orders by name ascending", r)


@then(r'every listed version has the fields "(?P<fields>[^"]+)"')
def step_version_fields(context, fields):
    r = W(context).last
    items = json_of(r).get("metadata") or []
    if not items:
        fail("expected at least one version", r)
    for it in items:
        for f in [x.strip() for x in fields.split(",")]:
            if f not in it:
                fail(f"version item misses {f}: {it}", r)


@then(r'no listed version has a status')
def step_versions_no_status(context):
    r = W(context).last
    for it in json_of(r).get("metadata") or []:
        if "status" in it:
            fail(f"version item has a status (D11 says the versions list shows none): {it}", r)


@then(r'the listed versions are 1 to (?P<n>\d+) with schema type "(?P<st>\w+)"')
def step_listed_versions_set(context, n, st):
    r = W(context).last
    items = json_of(r).get("metadata") or []
    got = sorted(int(i.get("version")) for i in items)
    if got != list(range(1, int(n) + 1)):
        fail(f"expected versions 1 to {n}, got {got}", r)
    if any(i.get("schemaType") != st for i in items):
        fail(f"expected schemaType {st} on every version", r)


@then(r'versions "(?P<first>[^"]+)" are listed before versions "(?P<later>[^"]+)"')
def step_versions_before(context, first, later):
    """D31 fixes text order of the version URI ('10 sorts before 2'), not where 1 sits."""
    r = W(context).last
    order = [str(i.get("version")) for i in json_of(r).get("metadata") or []]
    a = [order.index(v.strip()) for v in first.split(",")]
    b = [order.index(v.strip()) for v in later.split(",")]
    if max(a) > min(b):
        fail(f"versions {first} should all come before {later}; order is {order} (D31)", r)


@then(r'the listed versions are "(?P<vs>[^"]*)" with schema type "(?P<st>\w+)"')
def step_listed_versions(context, vs, st):
    r = W(context).last
    items = json_of(r).get("metadata") or []
    got = [str(i.get("version")) for i in items]
    if got != [v.strip() for v in vs.split(",")]:
        fail(f"expected versions {vs}, got {got}", r)
    if any(i.get("schemaType") != st for i in items):
        fail(f"expected schemaType {st} on every version", r)


# ---------------------------------------------------------------- state reads
@then(r'"(?P<alias>\w+)" has status "(?P<s>\w+)"')
def step_alias_status(context, alias, s):
    st, item = status_of(context, W(context).ref(alias))
    if st != s:
        fail(f"{alias} has status {st} in GET /schemas, expected {s}: {item}")


@then(r'the list item of "(?P<alias>\w+)" has (?P<f>\w+) "(?P<v>[^"]*)"')
def step_item_field(context, alias, f, v):
    _, item = status_of(context, W(context).ref(alias))
    want = W(context).subst(v)
    if str(item.get(f)) != want:
        fail(f"list item of {alias}: {f}={item.get(f)!r}, expected {want!r}: {item}")


@then(r'the list item of "(?P<alias>\w+)" has the title and description it was created with')
def step_item_title(context, alias):
    ref = W(context).ref(alias)
    _, item = status_of(context, ref)
    if item.get("title") != ref.title or item.get("description") != ref.description:
        fail(f"title or description changed (D14, D30): {item}")


@then(r'the list item of "(?P<alias>\w+)" has no resourceType')
def step_item_no_rt(context, alias):
    _, item = status_of(context, W(context).ref(alias))
    if item.get("resourceType") not in (None, ""):
        fail(f"SEARCH schema has a resourceType (D30): {item}")


@then(r'the list item of "(?P<alias>\w+)" has the fields "(?P<fields>[^"]+)"')
def step_item_fields(context, alias, fields):
    _, item = status_of(context, W(context).ref(alias))
    for f in [x.strip() for x in fields.split(",")]:
        if f not in item:
            fail(f"list item misses {f} (D30): {item}")


@then(r'the list item of "(?P<alias>\w+)" has a version that is a string')
def step_item_version_string(context, alias):
    _, item = status_of(context, W(context).ref(alias))
    if not isinstance(item.get("version"), str):
        fail(f"version should be a whole number written as a string (D3): {item}")


@then(r'"(?P<alias>\w+)" was not created')
def step_not_created(context, alias):
    """Read by a name known to be valid: the versions list answers 404 (D4, D47)."""
    ref = W(context).ref(alias)
    st = ref.schema_type or "RESOURCE"
    r = context.admin_api.call("GET", f"/schemas/{ref.name}/versions", auth="ga-admin", params={"schemaType": st})
    if r.status_code != 404:
        fail(f"{alias} should not exist", r)


@then(r'"(?P<alias>\w+)" was not created as a federated search schema')
def step_not_created_search(context, alias):
    ref = W(context).ref(alias)
    r = context.admin_api.call("GET", f"/schemas/{ref.name}/versions", auth="ga-admin", params={"schemaType": "SEARCH"})
    if r.status_code != 404:
        fail(f"{alias} should not exist as SEARCH", r)


@then(r'no listed schema has the title "(?P<t>[^"]+)"')
def step_no_title(context, t):
    want = W(context).subst(t)
    for params in ({"schemaType": "RESOURCE"}, {"schemaType": "SEARCH"}):
        hits = [i for i in context.admin_api.list_all(params) if i.get("title") == want]
        if hits:
            fail(f"a schema with title {want!r} was stored: {hits}")


@then(r'no schema named "(?P<raw>[^"]+)" is listed')
def step_not_listed(context, raw):
    name = W(context).subst(raw)
    for st in ("RESOURCE", "SEARCH"):
        if any(i.get("name") == name for i in context.admin_api.list_all({"schemaType": st})):
            fail(f"a {st} schema named {name!r} was stored")


@then(r'"(?P<alias>\w+)" still has (?P<n>\d+) versions?')
def step_still_versions(context, alias, n):
    ref = W(context).ref(alias)
    items = context.admin_api.versions_all(ref.name, ref.schema_type)
    if len(items) != int(n):
        fail(f"{alias} has {len(items)} versions, expected {n}: {[i.get('version') for i in items]}")


@then(r'the latest content of "(?P<alias>\w+)" is version "(?P<v>\d+)"')
def step_latest_is(context, alias, v):
    ref = W(context).ref(alias)
    r = context.admin_api.call("GET", f"/schemas/{ref.name}", auth="ga-admin", params={"schemaType": ref.schema_type})
    W(context).last = r
    step_turtle_iso(context, v, alias)


@then(r'"(?P<alias>\w+)" is in the schema list for "(?P<q>[^"]*)"')
def step_in_list(context, alias, q):
    params = {k: v for k, _, v in (p.partition("=") for p in q.split("&") if p)}
    name = W(context).ref(alias).name
    if not any(i.get("name") == name for i in context.admin_api.list_all(params)):
        fail(f"{alias} is not listed for {q}")


@then(r'"(?P<alias>\w+)" is not in the schema list for "(?P<q>[^"]*)"')
def step_not_in_list(context, alias, q):
    params = {k: v for k, _, v in (p.partition("=") for p in q.split("&") if p)}
    name = W(context).ref(alias).name
    if any(i.get("name") == name for i in context.admin_api.list_all(params)):
        fail(f"{alias} is listed for {q}")


@then(r'the resource type "(?P<rt>\w+)" has no published resource description schema')
def step_scope_empty(context, rt):
    left = context.admin_api.published_in_scope("RESOURCE", rt)
    if left:
        fail(f"scope {rt} has PUBLISHED schemas: {[i['name'] for i in left]}")


@then(r'exactly one federated search schema is published and it is "(?P<alias>\w+)"')
def step_one_search(context, alias):
    pub = context.admin_api.published_in_scope("SEARCH")
    names = [i["name"] for i in pub]
    if names != [W(context).ref(alias).name]:
        fail(f"PUBLISHED SEARCH schemas: {names}, expected only {alias}")


@then(r'exactly one resource description schema of resource type "(?P<rt>\w+)" is published and it is "(?P<alias>\w+)"')
def step_one_resource(context, rt, alias):
    names = [i["name"] for i in context.admin_api.published_in_scope("RESOURCE", rt)]
    if names != [W(context).ref(alias).name]:
        fail(f"PUBLISHED {rt} schemas: {names}, expected only {alias}")


# ---------------------------------------------------------------- webhook checks
@then(r'the response lists the subscription of endpoint "(?P<ep>\w+)"')
def step_lists_sub(context, ep):
    r = W(context).last
    wid = W(context).webhook_ids[ep]
    items = json_of(r)
    match = [w for w in items if w.get("webhookId") == wid]
    if not match:
        fail(f"subscription {wid} is not listed", r)
    if match[0].get("targetUrl") != W(context).endpoint_url(ep):
        fail(f"listed targetUrl differs: {match[0]}", r)


@then(r'the subscription of endpoint "(?P<ep>\w+)" is (?P<neg>not )?listed')
def step_sub_listed(context, ep, neg):
    wid = W(context).webhook_ids.get(ep)
    url = W(context).endpoint_url(ep)
    r = context.admin_api.call("GET", "/webhooks", auth="ga-admin", headers={"Accept": "application/json"})
    if r.status_code != 200:
        fail("GET /webhooks failed", r)
    if wid:
        listed = any(w.get("webhookId") == wid for w in json_of(r))
    else:
        listed = any(w.get("targetUrl") == url for w in json_of(r))
    if bool(neg) == listed:
        fail(f"subscription {wid} listed={listed}, expected {'not ' if neg else ''}listed", r)


@then(r'the webhook id is the same as the first subscription of endpoint "(?P<ep>\w+)"')
def step_same_id(context, ep):
    r = W(context).last
    if json_of(r).get("webhookId") != W(context).first_ids[ep]:
        fail(f"webhookId differs from the first subscription {W(context).first_ids[ep]} (D29: derived from URL and events)", r)


@given(r'I remember the subscription id of endpoint "(?P<ep>\w+)"')
def step_remember_id(context, ep):
    w = W(context)
    if not hasattr(w, "first_ids"):
        w.first_ids = {}
    w.first_ids[ep] = w.webhook_ids[ep]


@then(r'endpoint "(?P<ep>\w+)" received (?P<n>\d+) "(?P<et>\w+)" events? for "(?P<alias>\w+)"')
def step_received(context, ep, n, et, alias):
    n = int(n)
    # Delivery is synchronous (D24), but a call can reach the journal a moment after the
    # answer: poll, then wait a little more so a surplus event is seen too.
    poll(lambda: len(events_for(context, ep, alias, et)) >= n, config.EVENT_WAIT_SECONDS)
    time.sleep(0.5)
    got = events_for(context, ep, alias, et)
    if len(got) != n:
        all_calls = [(c["body"] or {}).get("eventType") for c in events_for(context, ep, alias)]
        fail(f"endpoint {ep}: {len(got)} {et} events for {alias}, expected {n}; all events for it: {all_calls}")


@then(r'endpoint "(?P<ep>\w+)" received at least one "(?P<a>\w+)" or "(?P<b>\w+)" event for "(?P<alias>\w+)"')
def step_received_either(context, ep, a, b, alias):
    ok = poll(lambda: [c for c in events_for(context, ep, alias) if (c["body"] or {}).get("eventType") in (a, b)],
              config.EVENT_WAIT_SECONDS)
    if not ok:
        fail(f"endpoint {ep} received no {a} or {b} event for {alias} (D24)")


@then(r'endpoint "(?P<ep>\w+)" received no event for "(?P<alias>\w+)"')
def step_received_none(context, ep, alias):
    time.sleep(config.EVENT_WAIT_SECONDS)
    got = events_for(context, ep, alias)
    if got:
        fail(f"endpoint {ep} received {[(c['body'] or {}).get('eventType') for c in got]} for {alias}, expected none")


@then(r'endpoint "(?P<ep>\w+)" received no call')
def step_received_no_call(context, ep):
    time.sleep(config.EVENT_WAIT_SECONDS)
    w = W(context)
    calls = context.receiver.endpoint(w.endpoint_path(ep)).calls[w.marks.get(ep, 0):]
    if calls:
        fail(f"endpoint {ep} was called {len(calls)} times, expected none")


@then(r'the "(?P<et>\w+)" event for "(?P<alias>\w+)" at endpoint "(?P<ep>\w+)" has the schema event payload with status "(?P<s>\w+)" and version "(?P<v>\d+)"')
def step_payload(context, et, alias, ep, s, v):
    calls = events_for(context, ep, alias, et)
    if not calls:
        fail(f"no {et} event for {alias}")
    c = calls[-1]
    b = c["body"]
    if not c["headers"].get("content-type", "").startswith("application/json"):
        fail(f"event Content-Type is {c['headers'].get('content-type')}, expected application/json (D24)")
    try:
        uuid.UUID(str(b.get("eventId")))
    except ValueError:
        fail(f"eventId is not a UUID: {b}")
    if b.get("eventType") != et:
        fail(f"eventType {b.get('eventType')}, expected {et}")
    ts = str(b.get("timestamp") or "")
    try:
        parsed = datetime.fromisoformat(ts.replace("Z", "+00:00"))
    except ValueError:
        fail(f"timestamp is not ISO 8601: {ts!r}")
    if parsed.utcoffset() is None or parsed.utcoffset().total_seconds() != 0:
        fail(f"timestamp is not UTC: {ts!r}")
    ref = W(context).ref(alias)
    schema = (b.get("data") or {}).get("schema") or {}
    version = (b.get("data") or {}).get("version") or {}
    for k in ("name", "uri", "title", "description", "schemaType", "status"):
        if k not in schema:
            fail(f"data.schema misses {k} (D24): {b}")
    for k in ("uri", "version", "changelog", "created"):
        if k not in version:
            fail(f"data.version misses {k} (D24): {b}")
    if ref.schema_type == "RESOURCE" and "resourceType" not in schema:
        fail(f"data.schema misses resourceType (D24): {b}")
    if schema.get("status") != s or str(version.get("version")) != v or schema.get("schemaType") != ref.schema_type:
        fail(f"expected status {s}, version {v}, schemaType {ref.schema_type}: {b}")
    if schema.get("name") != ref.name:
        fail(f"data.schema.name {schema.get('name')!r}, expected {ref.name!r}: {b}")
    for k in ("title", "description"):
        want = getattr(ref, k, None)
        if want is not None and schema.get(k) != want:
            fail(f"data.schema.{k} {schema.get(k)!r}, expected {want!r}: {b}")
    if ref.schema_type == "RESOURCE" and ref.resource_type and \
            str(schema.get("resourceType") or "").lower() != ref.resource_type.lower():
        fail(f"data.schema.resourceType {schema.get('resourceType')!r}, expected {ref.resource_type!r} (D6: case-insensitive): {b}")
    if v != "1" and getattr(ref, "last_changelog", None) is not None and version.get("changelog") != ref.last_changelog:
        fail(f"data.version.changelog {version.get('changelog')!r}, expected {ref.last_changelog!r}: {b}")
    want_path = f"/schemas/{ref.name}/{v}"
    if not urlparse(str(version.get("uri") or "")).path.endswith(want_path):
        fail(f"data.version.uri {version.get('uri')!r} is not the URI of version {v} (path ending {want_path}): {b}")
    if not schema.get("uri") or ref.name not in str(schema.get("uri")):
        fail(f"data.schema.uri {schema.get('uri')!r} does not name the schema: {b}")


@then(r'endpoint "(?P<ep>\w+)" received (?P<n>\d+) delivery attempts for "(?P<alias>\w+)"')
def step_attempts(context, ep, n, alias):
    time.sleep(config.EVENT_WAIT_SECONDS)
    got = events_for(context, ep, alias)
    if len(got) != int(n):
        fail(f"endpoint {ep}: {len(got)} attempts for {alias}, expected {n} (D24: up to 3 attempts)")


@when(r'I add (?P<n>\d+) versions to "(?P<alias>\w+)" one after another')
def step_sequential_versions(context, n, alias):
    ref = W(context).ref(alias)
    for _ in range(int(n)):
        r = post_version(context, ref, VALID_RESOURCE, kind_of(ref.resource_type), "ga-admin")
        if r.status_code != 201:
            fail("a new version failed while the subscriber was failing (D24: failures never change the API response)", r)
        W(context).last = r


# ---------------------------------------------------------------- provider e-mails (D25)
@step(r'a provider e-mail "(?P<subj>[^"]+)" names "(?P<alias>\w+)"')
def step_mail_sent(context, subj, alias):
    name = W(context).ref(alias).name
    if not mail.wait_for(name, subj):
        fail(f"no provider e-mail {subj!r} naming {name} within {config.MAIL_WAIT_SECONDS} s")


@then(r'each recipient still has exactly one e-mail "(?P<subj>[^"]+)" naming "(?P<alias>\w+)"')
def step_mail_once_settled(context, subj, alias):
    mail.settle_and_read(W(context).ref(alias).name)
    step_mail_once(context, subj, alias)


@then(r'each recipient got exactly one e-mail "(?P<subj>[^"]+)" naming "(?P<alias>\w+)"')
def step_mail_once(context, subj, alias):
    name = W(context).ref(alias).name
    msgs = mail.wait_for(name, subj)
    if not msgs:
        fail(f"no provider e-mail {subj!r} naming {name}")
    seen = {}
    for m in msgs:
        for rcpt in m["recipients"] or ["?"]:
            seen[rcpt] = seen.get(rcpt, 0) + 1
    dup = {k: v for k, v in seen.items() if v != 1}
    if dup:
        fail(f"recipients with more than one {subj!r} e-mail for {name}: {dup} (D25: one e-mail per event to every Provider)")


def _address(rcpt):
    m = re.search(r"[\w.+-]+@[\w-]+(?:\.[\w-]+)+", str(rcpt or ""))
    return m.group(0).lower() if m else str(rcpt or "").lower()


@then(r'the provider e-mail "(?P<subj>[^"]+)" naming "(?P<alias>\w+)" went to exactly the Providers')
def step_mail_recipients(context, subj, alias):
    """D25: every participant with a usable e-mail and an enabled provider attribute, nobody else.
    Expected sets come from the canned stubs (PROVIDER_EMAILS, NON_PROVIDER_EMAILS)."""
    name = W(context).ref(alias).name
    msgs = mail.wait_for(name, subj)
    got = {_address(r) for m in msgs for r in (m["recipients"] or [])}
    want = set(config.PROVIDER_EMAILS)
    wrong = got & set(config.NON_PROVIDER_EMAILS)
    if wrong:
        fail(f"{subj!r} for {name} went to non-Providers {sorted(wrong)} (D25)")
    if got != want:
        fail(f"{subj!r} for {name} went to {sorted(got)}, expected exactly {sorted(want)} (D25)")


@then(r'the provider e-mail "(?P<s1>[^"]+)" naming "(?P<alias>\w+)" came before the provider e-mail "(?P<s2>[^"]+)"')
def step_mail_order(context, s1, alias, s2):
    """D25: a schema stored as REVOKED gets the published e-mail followed by the revoked one."""
    name = W(context).ref(alias).name
    first, later = mail.wait_for(name, s1), mail.wait_for(name, s2)
    if not first or not later:
        fail(f"expected both {s1!r} and {s2!r} for {name}")
    if min(m["created"] for m in later) < min(m["created"] for m in first):
        fail(f"{s2!r} arrived before {s1!r} for {name} (D25: followed by)")


@then(r'the provider e-mail "(?P<subj>[^"]+)" naming "(?P<alias>\w+)" has the lines "(?P<lines>[^"]+)"')
def step_mail_lines(context, subj, alias, lines):
    name = W(context).ref(alias).name
    msgs = mail.wait_for(name, subj)
    if not msgs:
        fail(f"no provider e-mail {subj!r} naming {name}")
    body = msgs[0]["body"]
    # A label counts only at the start of a line, as a whole word ("Name" matches
    # "Name: X" but not "Schema Name: X"). D25 does not fix the separator.
    starts = [ln.strip().lower() for ln in body.splitlines()]
    missing = [lb for lb in (x.strip() for x in lines.split(","))
               if not any(re.match(re.escape(lb.lower()) + r"(?![a-z])", ln) for ln in starts)]
    if missing:
        fail(f"e-mail body misses the lines {missing} (D25):\n{body}")


@then(r'the provider e-mail "(?P<subj>[^"]+)" naming "(?P<alias>\w+)" contains the (?P<what>title|description|resource type|changelog|version "\d+")')
def step_mail_value(context, subj, alias, what):
    ref = W(context).ref(alias)
    msgs = mail.wait_for(ref.name, subj)
    if not msgs:
        fail(f"no provider e-mail {subj!r} naming {ref.name}")
    value = {"title": getattr(ref, "title", None), "description": getattr(ref, "description", None),
             "resource type": ref.resource_type, "changelog": getattr(ref, "last_changelog", None)}.get(what)
    if what.startswith("version"):
        value = what.split('"')[1]
    if value is None or value not in msgs[0]["body"]:
        fail(f"e-mail body does not contain the {what} {value!r}:\n{msgs[0]['body']}")


@then(r'no provider e-mail names "(?P<alias>\w+)"')
def step_mail_none(context, alias):
    name = W(context).ref(alias).name
    msgs = mail.settle_and_read(name)
    if msgs:
        fail(f"unexpected provider e-mails naming {name}: {[m['subject'] for m in msgs]}")


@then(r'no provider e-mail "(?P<subj>[^"]+)" names "(?P<alias>\w+)"')
def step_mail_none_subject(context, subj, alias):
    name = W(context).ref(alias).name
    msgs = [m for m in mail.settle_and_read(name) if m["subject"].strip() == subj]
    if msgs:
        fail(f"unexpected provider e-mail {subj!r} naming {name}")


@then(r'the provider e-mails naming "(?P<alias>\w+)" have only the subjects "(?P<subjects>[^"]+)"')
def step_mail_only(context, alias, subjects):
    name = W(context).ref(alias).name
    allowed = {s.strip() for s in subjects.split(",")}
    msgs = mail.settle_and_read(name)
    other = sorted({m["subject"] for m in msgs} - allowed)
    if other:
        fail(f"unexpected e-mail subjects for {name}: {other}")
