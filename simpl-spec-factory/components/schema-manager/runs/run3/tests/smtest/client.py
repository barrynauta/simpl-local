"""HTTP client: tokens, requests and the reads the scenarios share.

Every path is relative to the base URL (API_URL, which already ends in /v1): the
client never adds /v1 itself.
"""
import base64
import json
import threading
import time
import uuid

import requests

from . import config

_token_cache = {}
_token_lock = threading.Lock()


def token_for(user):
    """Fresh-enough access token for a test user (password grant, D39)."""
    with _token_lock:
        cached = _token_cache.get(user)
        if cached and cached[1] > time.time() + 20:
            return cached[0]
        data = {
            "grant_type": "password",
            "client_id": config.TOKEN_CLIENT,
            "username": config.USERS.get(user, user),
            "password": config.USER_PASSWORD,
        }
        if config.TOKEN_CLIENT_SECRET:
            data["client_secret"] = config.TOKEN_CLIENT_SECRET
        r = requests.post(config.TOKEN_URL, data=data, timeout=30)
        if r.status_code != 200:
            raise AssertionError(f"token for {user}: {r.status_code} {r.text[:300]}")
        body = r.json()
        tok = body["access_token"]
        _token_cache[user] = (tok, time.time() + int(body.get("expires_in", 60)))
        return tok


def tampered_token():
    """A token of ga-admin whose payload was changed: the signature no longer matches."""
    tok = token_for("ga-admin")
    head, payload, sig = tok.split(".")
    pad = "=" * (-len(payload) % 4)
    claims = json.loads(base64.urlsafe_b64decode(payload + pad))
    claims["preferred_username"] = "intruder"
    claims["exp"] = int(time.time()) + 3600
    new_payload = base64.urlsafe_b64encode(json.dumps(claims).encode()).decode().rstrip("=")
    return f"{head}.{new_payload}.{sig}"


class Api:
    def __init__(self, base_url):
        self.base = base_url.rstrip("/")

    def url(self, path):
        if path.startswith("http://") or path.startswith("https://"):
            return path
        if not path.startswith("/"):
            path = "/" + path
        return self.base + path

    def call(self, method, path, auth="ga-admin", headers=None, timeout=None, **kw):
        """auth: a user name, None (no Authorization header), or ('raw', 'Bearer ...')."""
        h = dict(headers or {})
        if isinstance(auth, tuple) and auth[0] == "raw":
            h["Authorization"] = auth[1]
        elif auth:
            h["Authorization"] = "Bearer " + token_for(auth)
        return requests.request(method, self.url(path), headers=h,
                                timeout=timeout or config.HTTP_TIMEOUT, allow_redirects=False, **kw)

    # ---- schema reads -------------------------------------------------
    def list_all(self, params, auth="ga-admin"):
        """Every item of GET /schemas for the given filters, all pages."""
        items = []
        page = 1
        while page <= config.LIST_MAX_PAGES:
            p = dict(params)
            p.update({"page": page, "pageSize": config.LIST_PAGE_SIZE})
            r = self.call("GET", "/schemas", auth=auth, params=p)
            if r.status_code != 200:
                raise AssertionError(f"GET /schemas {p}: {r.status_code} {r.text[:300]}")
            body = r.json()
            batch = body.get("metadata") or []
            items.extend(batch)
            total_pages = body.get("totalPages") or 0
            if not batch or page >= total_pages:
                break
            page += 1
        return items

    def find(self, name, schema_type="RESOURCE", resource_type=None, status=None):
        params = {"schemaType": schema_type}
        if resource_type and schema_type == "RESOURCE":
            params["resourceType"] = resource_type
        if status:
            params["status"] = status
        return [i for i in self.list_all(params) if i.get("name") == name]

    def published_in_scope(self, schema_type, resource_type=None):
        params = {"schemaType": schema_type, "status": "PUBLISHED"}
        if schema_type == "RESOURCE":
            params["resourceType"] = resource_type
        return self.list_all(params)

    def revoke(self, name, schema_type="RESOURCE", auth="ga-admin"):
        return self.call("PATCH", f"/schemas/{name}", auth=auth, params={"schemaType": schema_type},
                         json={"status": "REVOKED"}, headers={"Accept": "application/json"},
                         timeout=config.SLOW_HTTP_TIMEOUT)

    def clear_scope(self, schema_type, resource_type=None):
        """Revoke every PUBLISHED schema of the scope (allowed by D53).

        D6 matches resource types case-insensitively, so the upper-case spelling of the
        type (used by one scenario) is cleared too.
        """
        variants = [resource_type]
        if schema_type == "RESOURCE" and resource_type and resource_type.upper() != resource_type:
            variants.append(resource_type.upper())
        for variant in variants:
            for item in self.published_in_scope(schema_type, variant):
                r = self.revoke(item["name"], schema_type)
                if r.status_code not in (200, 409):
                    raise AssertionError(f"could not clear scope: PATCH {item['name']}: {r.status_code} {r.text[:300]}")
        left = self.published_in_scope(schema_type, resource_type)
        if left:
            raise AssertionError(f"scope {schema_type}/{resource_type} still has PUBLISHED schemas: {[i['name'] for i in left]}")

    def versions_all(self, name, schema_type="RESOURCE", auth="ga-admin"):
        items, page = [], 1
        while True:
            r = self.call("GET", f"/schemas/{name}/versions", auth=auth,
                          params={"schemaType": schema_type, "page": page, "pageSize": config.LIST_PAGE_SIZE})
            if r.status_code != 200:
                raise AssertionError(f"GET versions of {name}: {r.status_code} {r.text[:300]}")
            body = r.json()
            items.extend(body.get("metadata") or [])
            if page >= (body.get("totalPages") or 0) or not body.get("metadata"):
                return items
            page += 1


def unique_suffix():
    return uuid.uuid4().hex[:10].upper()
