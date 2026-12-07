"""HTTP client for the Offboarding API (raw enough to send odd requests)."""
import json
import re
import time

import requests

from . import config

PROBLEM_KEYS = {"type", "title", "status", "detail", "instance"}
INSTANCE_RE = re.compile(r"^urn:uuid:[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
UUID_RE = re.compile(r"^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")

BASES = {"main": config.API_URL, "short": config.SHORT_EXPIRY_API_URL, "storedown": config.STORE_DOWN_API_URL}


def send(method, path, token=None, headers=None, body=None, content_type=None, base="main", timeout=None, raw_url=None, json_body=None):
    """Send one request. path starts with /v1/... ; body is bytes or str; json_body is serialised as JSON."""
    h = {}
    if token:
        h["Authorization"] = "Bearer " + token
    if headers:
        h.update(headers)
    data = None
    if json_body is not None or (body is None and content_type == "json-null"):
        data = json.dumps(json_body).encode()
        h.setdefault("Content-Type", "application/json")
    elif body is not None:
        data = body.encode() if isinstance(body, str) else body
        if content_type:
            h["Content-Type"] = content_type
    elif content_type and content_type != "json-null":
        h["Content-Type"] = content_type
    url = raw_url or (BASES[base] + path)
    req = requests.Request(method, url, headers=h, data=data)
    s = requests.Session()
    prep = s.prepare_request(req)
    prep.url = url                      # keep the exact query string, also when it is malformed
    started = time.time()
    resp = s.send(prep, timeout=timeout or config.CLIENT_TIMEOUT, allow_redirects=False)
    resp.sent_at = started
    resp.elapsed_s = time.time() - started
    return resp


def body_json(resp):
    try:
        return resp.json()
    except ValueError:
        raise AssertionError("body is not JSON (status %s, content type %s): %r" % (resp.status_code, resp.headers.get("Content-Type"), resp.text[:200]))


def check_problem(resp, status, ptype=None):
    """The D4 problem form: content type, exactly five members, status equals HTTP status, instance, type prefix."""
    assert resp.status_code == status, "expected status %s, got %s: %s" % (status, resp.status_code, resp.text[:300])
    ct = resp.headers.get("Content-Type", "")
    assert ct.split(";")[0].strip().lower() == "application/problem+json", "content type is %r, not application/problem+json" % ct
    b = body_json(resp)
    assert set(b.keys()) == PROBLEM_KEYS, "problem members are %s, expected exactly %s" % (sorted(b.keys()), sorted(PROBLEM_KEYS))
    assert b["status"] == status, "problem status member %r differs from HTTP status %s" % (b["status"], status)
    assert INSTANCE_RE.match(str(b["instance"])), "instance %r is not urn:uuid:<uuid>" % b["instance"]
    assert str(b["type"]).startswith(config.PROBLEM_PREFIX), "type %r does not start with %s" % (b["type"], config.PROBLEM_PREFIX)
    low = resp.text.lower()
    for bad in ("at java.", "at org.springframework", "stacktrace", "exception in thread", "caused by:", "postgres", "jdbc:"):
        assert bad not in low, "problem body leaks implementation detail (%r)" % bad
    if ptype:
        assert b["type"] == config.PROBLEM_PREFIX + ptype, "problem type is %r, expected %s" % (b["type"], ptype)
    return b
