"""HTTP access to the component: tokens per user and realm, the right prefix per user, placeholder resolution."""
import base64
import json
import re
import time
import uuid

import requests

from . import config as C

NO_BODY = object()
_tokens = {}


class Failure(AssertionError):
    pass


# ---------------------------------------------------------------- users, tokens, prefixes

def is_applicant(user):
    return user in C.APPLICANT_USERS


def token(user):
    """Password-grant token of the test client for the user's realm (cached until shortly before expiry)."""
    if user in (None, "", "anonymous", "nobody"):
        return None
    cached = _tokens.get(user)
    if cached and cached[1] > time.time() + 20:
        return cached[0]
    url = C.APPLICANT_TOKEN_URL if is_applicant(user) else C.TOKEN_URL
    r = requests.post(url, data={"grant_type": "password", "client_id": C.TOKEN_CLIENT, "username": user,
                                 "password": user + C.PASSWORD_SUFFIX, "scope": "openid"},
                      timeout=C.HTTP_TIMEOUT)
    if r.status_code != 200:
        raise Failure(f"no token for {user} at {url}: {r.status_code} {r.text[:300]}")
    body = r.json()
    _tokens[user] = (body["access_token"], time.time() + float(body.get("expires_in", 60)))
    return body["access_token"]


def claims(jwt):
    part = jwt.split(".")[1]
    return json.loads(base64.urlsafe_b64decode(part + "=" * (-len(part) % 4)))


def base_url(user, target="gateway"):
    """Applicants call the applicant prefix, everyone else (and calls without a token) the management prefix."""
    if target == "store-down":
        return C.STORE_DOWN_API_URL
    if target == "eidas-off":
        return C.EIDAS_OFF_API_URL
    if target == "management-port":
        return C.MANAGEMENT_URL
    return C.APPLICANT_API_URL if is_applicant(user) else C.MANAGEMENT_API_URL


def call(user, method, path, body=NO_BODY, raw=None, content_type=None, headers=None, params=None,
         target="gateway", accept="application/json, application/problem+json"):
    h = {}
    if accept is not None:
        h["Accept"] = accept
    tok = token(user)
    if tok:
        h["Authorization"] = "Bearer " + tok
    data = None
    if raw is not None:
        data = raw.encode("utf-8") if isinstance(raw, str) else raw
        if content_type:
            h["Content-Type"] = content_type
    elif body is not NO_BODY:
        # JSON null is sent as the literal null (run 1 lesson)
        data = json.dumps(body).encode("utf-8")
        h["Content-Type"] = content_type or "application/json"
    if headers:
        h.update(headers)
    url = base_url(user, target) + path
    return requests.request(method, url, data=data, headers=h, params=params, timeout=C.HTTP_TIMEOUT,
                            allow_redirects=False)


def ok(r, *codes):
    codes = codes or (200,)
    if r.status_code not in codes:
        raise Failure(f"{r.request.method} {r.request.url}: expected {codes}, got {r.status_code}: {r.text[:500]}")
    return r


def jbody(r):
    try:
        return r.json()
    except ValueError:
        raise Failure(f"response of {r.request.method} {r.request.url} is not JSON: {r.text[:300]}")


# ---------------------------------------------------------------- placeholders

_PH = re.compile(r"\{([A-Za-z0-9_.:/\-]+)\}")


def resolve(context, text):
    """Every step parameter passes through here (run 1 lesson). {RID} is the scenario's run id,
    {UNKNOWN} a fresh UUID, {X} any value stored in context.vars."""
    if text is None:
        return None

    def rep(m):
        key = m.group(1)
        if key == "RID":
            return context.rid
        if key == "UNKNOWN":
            return str(uuid.uuid4())
        if key == "NOW":
            return time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime())
        if key in context.vars:
            return str(context.vars[key])
        raise Failure(f"unknown placeholder {{{key}}}; known: {sorted(context.vars)}")
    return _PH.sub(rep, text)


def resolve_json(context, text):
    text = resolve(context, text)
    try:
        return json.loads(text)
    except ValueError as e:
        raise Failure(f"step body is not JSON ({e}): {text[:300]}")


# ---------------------------------------------------------------- JSON paths like documents[0].ruleExecutions

_MISSING = object()


def get_path(obj, path):
    cur = obj
    for part in re.findall(r"[^.\[\]]+|\[\d+\]", path):
        if part.startswith("["):
            idx = int(part[1:-1])
            if not isinstance(cur, list) or idx >= len(cur):
                return _MISSING
            cur = cur[idx]
        else:
            if not isinstance(cur, dict) or part not in cur:
                return _MISSING
            cur = cur[part]
    return cur


def missing(value):
    return value is _MISSING
