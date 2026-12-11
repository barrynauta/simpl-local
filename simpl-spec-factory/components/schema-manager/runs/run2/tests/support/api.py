"""HTTP helpers for the Schema Manager API. Paths are relative to API_URL, which already
holds the base path /v1."""
import os
import time
import uuid

import requests

from . import config, tokens

FILE_FOR_RESOURCE_TYPE = {"data": "data.ttl", "application": "application.ttl", "infrastructure": "infrastructure.ttl"}


def unique_name(alias="S"):
    """PascalCase, alphanumeric, 3 to 64 characters; unique per call (never a shared counter)."""
    clean = "".join(ch for ch in alias if ch.isalnum())[:20]
    return ("Sm" + uuid.uuid4().hex[:16] + clean)[:64]


def render_fixture(file_name, marker=None):
    path = os.path.join(config.SCHEMA_FIXTURES_DIR, file_name)
    with open(path, encoding="utf-8") as fh:
        text = fh.read()
    return (text.replace("{{MARKER}}", marker or uuid.uuid4().hex)
                .replace("{{INTERNAL_BASE}}", config.INTERNAL_VOCABULARY_BASE)
                .replace("{{UNIQUE}}", uuid.uuid4().hex[:12]))


def fixture_for(schema_type, resource_type):
    if schema_type == "SEARCH":
        return "search.ttl"
    return FILE_FOR_RESOURCE_TYPE[(resource_type or "data").lower()]


def auth_headers(auth):
    """auth: None (no token), a D39 user name, or a dict {"raw": "<Authorization value>"}."""
    if auth is None:
        return {}
    if isinstance(auth, dict):
        return {"Authorization": auth["raw"]} if auth.get("raw") is not None else {}
    return {"Authorization": "Bearer " + tokens.token_for(auth)}


def call(method, path, auth="ga-admin", base=None, params=None, json_body=None, data=None,
         files=None, headers=None, raw_body=None):
    url = (base or config.API_URL) + path
    hdrs = dict(auth_headers(auth))
    if headers:
        hdrs.update(headers)
    kwargs = {"params": params, "headers": hdrs, "timeout": config.HTTP_TIMEOUT, "allow_redirects": False}
    if json_body is not None:
        kwargs["json"] = json_body
    if data is not None:
        kwargs["data"] = data
    if files is not None:
        kwargs["files"] = files
    if raw_body is not None:
        kwargs["data"] = raw_body
    if method.upper() == "GET":
        return requests.request(method, url, **kwargs)
    start = time.time()
    try:
        return requests.request(method, url, **kwargs)
    finally:
        WRITE_INTERVALS.append((start, time.time()))


# (sent, answered) times of every non-GET call. D24 delivery is synchronous, so every webhook
# call must arrive at the receiver while one of these calls is still open.
WRITE_INTERVALS = []


def during_a_write(t):
    return any(start <= t <= end for start, end in WRITE_INTERVALS)


def multipart(fields, file_name=None, file_text=None, upload_name=None, file_type="text/turtle"):
    """fields: dict of form fields (strings). Sends every field as a multipart part."""
    files = [(k, (None, v)) for k, v in fields.items()]
    if file_text is not None:
        files.append(("schemaFile", (upload_name or file_name or "schema.ttl", file_text.encode("utf-8"), file_type)))
    return files


def list_all(params, auth="ga-admin", base=None):
    """Pages through GET /schemas with these filters and returns every item."""
    items, page = [], 1
    while page < 500:
        q = dict(params)
        q.update({"page": page, "pageSize": config.PAGE_SIZE_FOR_SCANS})
        resp = call("GET", "/schemas", auth=auth, base=base, params=q)
        assert resp.status_code == 200, f"GET /schemas {q} answered {resp.status_code}: {resp.text[:300]}"
        body = resp.json()
        batch = body.get("metadata") or []
        items.extend(batch)
        if not batch or body.get("next") in (None, "") or page >= (body.get("totalPages") or page):
            break
        page += 1
    return items


def find_schema(name, schema_type, resource_type=None, status=None):
    params = {"schemaType": schema_type}
    if status:
        params["status"] = status
    for item in list_all(params):
        if item.get("name") == name:
            return item
    return None


def revoke(name, schema_type, auth="ga-admin"):
    return call("PATCH", f"/schemas/{name}", auth=auth, params={"schemaType": schema_type},
                json_body={"status": "REVOKED"})


def published_in_scope(schema_type, resource_type=None):
    items = list_all({"schemaType": schema_type, "status": "PUBLISHED"})
    if schema_type == "SEARCH":
        return items
    return [i for i in items if (i.get("resourceType") or "").lower() == (resource_type or "").lower()]


def clear_scope(schema_type, resource_type=None):
    """Revokes every PUBLISHED schema of the scope (RESOURCE plus one resource type, or SEARCH)."""
    for _ in range(3):
        current = published_in_scope(schema_type, resource_type)
        if not current:
            return
        for item in current:
            resp = revoke(item["name"], schema_type)
            assert resp.status_code in (200, 409), \
                f"could not revoke {item['name']} to clear the scope: {resp.status_code} {resp.text[:300]}"
    assert not published_in_scope(schema_type, resource_type), "scope still has a PUBLISHED schema"


def wait_until(predicate, timeout, interval=0.25):
    deadline = time.time() + timeout
    while True:
        value = predicate()
        if value or time.time() >= deadline:
            return value
        time.sleep(interval)
