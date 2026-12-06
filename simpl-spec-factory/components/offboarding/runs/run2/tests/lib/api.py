import json, uuid
import requests
from . import config, auth

RID_HEADERS = {}

def url(path, base=None):
    return (base or config.API_URL) + "/v1" + path

def call(method, path, user="operator1", token=None, body=None, raw=None, content_type="application/json",
         accept=None, headers=None, base=None, timeout=90, anonymous=False, null_body=False):
    h = {}
    if not anonymous:
        tok = token if token is not None else auth.token(user)
        if tok:
            h["Authorization"] = "Bearer " + tok
    if accept is not None:
        h["Accept"] = accept
    else:
        h["Accept"] = "application/json, application/problem+json"
    data = None
    if null_body:
        data = b"null"; h["Content-Type"] = "application/json"
    elif raw is not None:
        data = raw if isinstance(raw, bytes) else raw.encode()
        if content_type:
            h["Content-Type"] = content_type
    elif body is not None:
        data = json.dumps(body).encode()
        h["Content-Type"] = content_type or "application/json"
    if headers:
        h.update(headers)
    return requests.request(method, url(path, base), data=data, headers=h, timeout=timeout)

def new_id():
    return str(uuid.uuid4())

def is_problem(resp, status, type_suffix=None):
    """Checks the D4 form; returns a list of problems found (empty when fine)."""
    errs = []
    if resp.status_code != status:
        errs.append(f"status {resp.status_code}, expected {status}: {resp.text[:300]}")
        return errs
    ct = resp.headers.get("Content-Type", "")
    if not ct.lower().startswith("application/problem+json"):
        errs.append(f"content type {ct!r}")
    try:
        b = resp.json()
    except Exception:
        return errs + ["body is not JSON"]
    if set(b) != {"type", "title", "status", "detail", "instance"}:
        errs.append(f"members {sorted(b)}")
    if b.get("status") != status:
        errs.append("status member differs")
    if type_suffix and b.get("type") != "urn:problem-type:simpl:offboarding:" + type_suffix:
        errs.append(f"type {b.get('type')}")
    return errs
