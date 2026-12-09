"""WireMock admin API (decision E6): the suite adds mappings for one scenario and removes
them afterwards. Paths are those of E6: /idp, /sap, /usersroles, /t1auth, /validation."""
import json
import time

import requests

from . import config


def add_mapping(ctx, mapping):
    mapping.setdefault("priority", 1)
    resp = requests.post(f"{config.STUBS_URL}/__admin/mappings", json=mapping, timeout=10)
    if resp.status_code not in (200, 201):
        raise AssertionError(f"WireMock mapping refused: {resp.status_code} {resp.text[:300]}")
    mid = resp.json().get("id") or resp.json().get("uuid")
    ctx.cleanup_mappings.append(mid)
    return mid


def remove_mapping(mid):
    try:
        requests.delete(f"{config.STUBS_URL}/__admin/mappings/{mid}", timeout=10)
    except requests.RequestException:
        pass


def stub_json(ctx, method, url_path, status, body=None, delay_ms=None, url_is_prefix=False,
              query=None, fault=None, headers=None):
    req = {"method": method}
    if url_is_prefix:
        req["urlPathPattern"] = url_path + ".*"
    else:
        req["urlPath"] = url_path
    if query:
        req["queryParameters"] = {k: {"equalTo": v} for k, v in query.items()}
    resp = {"status": status}
    if fault:
        resp = {"fault": fault}
    else:
        resp["headers"] = {"Content-Type": "application/json", **(headers or {})}
        if body is not None:
            resp["body"] = body if isinstance(body, str) else json.dumps(body)
    if delay_ms:
        resp["fixedDelayMilliseconds"] = int(delay_ms)
    if (fault or status >= 500 or (delay_ms and delay_ms >= 2000)) and \
            url_path.startswith(("/idp", "/sap", "/usersroles", "/t1auth")):
        # D23: failing calls may open the dependency's circuit breaker (review SR-23)
        ctx.dependency_failed = True
    return add_mapping(ctx, {"request": req, "response": resp})


def requests_to(url_path_prefix, method=None, since=None):
    """Requests the stub received whose path starts with url_path_prefix."""
    resp = requests.get(f"{config.STUBS_URL}/__admin/requests", params={"limit": 1000}, timeout=10)
    resp.raise_for_status()
    out = []
    for item in resp.json().get("requests", []):
        r = item.get("request", {})
        if not r.get("url", "").startswith(url_path_prefix):
            continue
        if method and r.get("method") != method:
            continue
        if since and r.get("loggedDate", 0) < since * 1000:
            continue
        out.append(r)
    return out


def get_stub(path):
    """Reads a stub directly (for example the Security Attributes Provider catalogue)."""
    return requests.get(f"{config.STUBS_URL}{path}", timeout=10)


def now():
    return time.time()
