"""Test controls of decision E6: WireMock (stubs of the Identity Provider, the
Security Attributes Provider, Users and Roles, the Tier 1 authentication provider
and the external validation service) and Mailpit (the SMTP sink)."""
import json
import time

import requests

from . import config


# ---------------------------------------------------------------- WireMock

def add_mapping(mapping):
    """Add a WireMock stub mapping; returns its id so it can be removed again."""
    mapping.setdefault("priority", 1)
    resp = requests.post(config.STUBS_URL + "/__admin/mappings", json=mapping, timeout=config.HTTP_TIMEOUT)
    if resp.status_code not in (200, 201):
        raise AssertionError("cannot add a stub mapping: %s %s" % (resp.status_code, resp.text[:300]))
    return resp.json().get("id")


def remove_mapping(mapping_id):
    if mapping_id:
        requests.delete(config.STUBS_URL + "/__admin/mappings/" + mapping_id, timeout=config.HTTP_TIMEOUT)


def find_requests(method, url_path=None, url_path_pattern=None):
    crit = {"method": method}
    if url_path:
        crit["urlPath"] = url_path
    if url_path_pattern:
        crit["urlPathPattern"] = url_path_pattern
    resp = requests.post(config.STUBS_URL + "/__admin/requests/find", json=crit, timeout=config.HTTP_TIMEOUT)
    if resp.status_code != 200:
        raise AssertionError("cannot read the stub journal: %s" % resp.status_code)
    return resp.json().get("requests", [])


def json_response(status, body, delay_ms=None, fault=None):
    response = {"status": status, "headers": {"Content-Type": "application/json"}}
    if body is not None:
        response["jsonBody"] = body
    if delay_ms:
        response["fixedDelayMilliseconds"] = delay_ms
    if fault:
        response = {"fault": fault}
    return response


def validation_mapping(path_suffix, outcome=None, status=200, delay_ms=None, raw_body=None):
    """Stub of the external validation service (decision D22) under /validation/<suffix>."""
    response = {"status": status, "headers": {"Content-Type": "application/json"}}
    if raw_body is not None:
        response["body"] = raw_body
    elif outcome is not None:
        response["jsonBody"] = {"outcome": outcome, "remarks": [{"code": "T1", "message": "test remark"}]}
    if delay_ms:
        response["fixedDelayMilliseconds"] = delay_ms
    return add_mapping({"request": {"method": "POST", "urlPath": "/validation/" + path_suffix},
                        "response": response})


def sap_codes():
    """The identity attribute codes of the Security Attributes Provider stub (E6)."""
    resp = requests.get(config.STUBS_URL + "/sap/identityAttributes", timeout=config.HTTP_TIMEOUT)
    if resp.status_code != 200:
        raise AssertionError("the Security Attributes Provider stub does not answer: %s" % resp.status_code)
    body = resp.json()
    if isinstance(body, dict):
        for key in ("content", "items", "identityAttributes", "data"):
            if isinstance(body.get(key), list):
                body = body[key]
                break
    codes = []
    for item in body if isinstance(body, list) else []:
        if isinstance(item, str):
            codes.append(item)
        elif isinstance(item, dict) and item.get("code"):
            codes.append(item["code"])
    if not codes:
        raise AssertionError("no identity attribute code found in the stub catalogue: %s" % str(body)[:300])
    return codes


# ---------------------------------------------------------------- Mailpit

def mail_search(text, limit=200):
    resp = requests.get(config.MAIL_API_URL + "/api/v1/search",
                        params={"query": text, "limit": limit}, timeout=config.HTTP_TIMEOUT)
    if resp.status_code != 200:
        raise AssertionError("cannot search the mail sink: %s" % resp.status_code)
    return resp.json().get("messages", []) or []


def mail_message(message_id):
    resp = requests.get(config.MAIL_API_URL + "/api/v1/message/" + message_id, timeout=config.HTTP_TIMEOUT)
    resp.raise_for_status()
    return resp.json()


def _recipients(msg):
    return [str(r.get("Address", "")).lower() for r in (msg.get("To") or [])]


def wait_for_mails(text, recipient, predicate=None, timeout=None, minimum=1):
    """Wait until at least `minimum` messages that mention `text` reach `recipient`
    and satisfy `predicate(full_message)`. Returns the full messages."""
    deadline = time.time() + (timeout or config.ASYNC_TIMEOUT)
    found = []
    while time.time() < deadline:
        found = []
        for summary in mail_search('"%s"' % text):
            if recipient.lower() not in _recipients(summary):
                continue
            full = mail_message(summary["ID"])
            if predicate is None or predicate(full):
                found.append(full)
        if len(found) >= minimum:
            return found
        time.sleep(1.5)
    return found


def mail_text(full):
    return (full.get("Subject") or "") + "\n" + (full.get("Text") or "") + "\n" + (full.get("HTML") or "")


def dumps(obj):
    return json.dumps(obj, indent=1)[:1500]
