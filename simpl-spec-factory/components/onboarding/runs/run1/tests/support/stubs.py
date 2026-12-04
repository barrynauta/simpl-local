"""WireMock test controls (decision E6). Mappings added by a scenario get a high
priority and are removed when the scenario ends."""
import requests

from . import config


def _admin(path):
    return f"{config.STUBS_URL}/__admin{path}"


def add_mapping(mapping):
    mapping = dict(mapping)
    mapping.setdefault("priority", 1)
    resp = requests.post(_admin("/mappings"), json=mapping, timeout=10)
    assert resp.status_code in (200, 201), f"WireMock refused the mapping: {resp.status_code} {resp.text[:300]}"
    return resp.json()["id"]


def remove_mapping(mapping_id):
    requests.delete(_admin(f"/mappings/{mapping_id}"), timeout=10)


def find_requests(method, url_path=None, url_path_pattern=None, body_contains=None):
    criteria = {"method": method}
    if url_path:
        criteria["urlPath"] = url_path
    if url_path_pattern:
        criteria["urlPathPattern"] = url_path_pattern
    if body_contains:
        criteria["bodyPatterns"] = [{"contains": body_contains}]
    resp = requests.post(_admin("/requests/find"), json=criteria, timeout=10)
    assert resp.status_code == 200, f"WireMock request journal not readable: {resp.status_code}"
    return resp.json().get("requests", [])


def get_json(path):
    """Read a stub directly (for example the identity attribute catalogue)."""
    resp = requests.get(config.STUBS_URL + path, timeout=10)
    resp.raise_for_status()
    return resp.json()


def respond(method, url_path, status, body=None, delay_ms=None, url_path_pattern=None, headers=None):
    request = {"method": method}
    if url_path_pattern:
        request["urlPathPattern"] = url_path_pattern
    else:
        request["urlPath"] = url_path
    response = {"status": status}
    if body is not None:
        if isinstance(body, (dict, list)):
            response["jsonBody"] = body
            response["headers"] = {"Content-Type": "application/json"}
        else:
            response["body"] = body
    if headers:
        response.setdefault("headers", {}).update(headers)
    if delay_ms:
        response["fixedDelayMilliseconds"] = delay_ms
    return add_mapping({"request": request, "response": response})
