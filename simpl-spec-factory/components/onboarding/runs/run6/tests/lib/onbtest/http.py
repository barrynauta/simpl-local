"""HTTP access to the component: tokens per user and realm, the right gateway prefix per user, and the
direct backends of the build profile (store-down, eIDAS-off). Paths in scenarios start at the API
version (/v1/... or /tier1/v2/...); the base address is added here, once."""
import base64
import json
import os
import time

import requests

from . import config

_TOKENS = {}
_SESSION = requests.Session()
TEMP_USERS_FILE = os.path.join(config.STATE_DIR, "temp-users.json")


def temp_users():
    try:
        with open(TEMP_USERS_FILE) as f:
            return json.load(f)
    except (OSError, ValueError):
        return {}


def remember_temp_user(name, password):
    users = temp_users()
    users[name] = password
    os.makedirs(config.STATE_DIR, exist_ok=True)
    with open(TEMP_USERS_FILE, "w") as f:
        json.dump(users, f)


def forget_temp_user(name):
    users = temp_users()
    users.pop(name, None)
    os.makedirs(config.STATE_DIR, exist_ok=True)
    with open(TEMP_USERS_FILE, "w") as f:
        json.dump(users, f)


def is_applicant_realm(user):
    return user in config.APPLICANT_USERS or user in temp_users()


def password_of(user):
    return temp_users().get(user) or user + config.PASSWORD_SUFFIX


def token_url(user):
    return config.APPLICANT_TOKEN_URL if is_applicant_realm(user) else config.TOKEN_URL


def fetch_token(user, password=None):
    """Password grant; returns the raw response (so a scenario can check a refused login)."""
    return _SESSION.post(token_url(user), data={
        "grant_type": "password", "client_id": config.TOKEN_CLIENT, "username": user,
        "password": password or password_of(user), "scope": "openid"}, timeout=config.HTTP_TIMEOUT)


def token(user):
    cached = _TOKENS.get(user)
    if cached and cached[1] > time.time() + 20:
        return cached[0]
    r = fetch_token(user)
    if r.status_code != 200:
        raise AssertionError(f"no token for {user}: {r.status_code} {r.text[:200]}")
    body = r.json()
    _TOKENS[user] = (body["access_token"], time.time() + int(body.get("expires_in", 60)))
    return body["access_token"]


def drop_token(user):
    _TOKENS.pop(user, None)


def claims(jwt):
    part = jwt.split(".")[1]
    return json.loads(base64.urlsafe_b64decode(part + "=" * (-len(part) % 4)))


def base_for(user, backend=None):
    if backend == "store-down":
        return config.STORE_DOWN_API_URL
    if backend == "eidas-off":
        return config.EIDAS_OFF_API_URL
    if backend == "main":
        return config.MANAGEMENT_URL
    if user and is_applicant_realm(user):
        return config.APPLICANT_API_URL
    return config.MANAGEMENT_API_URL


def url_for(user, path, backend=None):
    if path.startswith("http://") or path.startswith("https://"):
        return path
    if not path.startswith("/"):
        path = "/" + path
    return base_for(user, backend) + path


def call(user, method, path, json_body=None, raw=None, content_type=None, headers=None, backend=None,
         bearer=None, params=None):
    """One call to the component. user None means no token. json_body may be the literal None only
    through raw='null'. Returns the requests.Response."""
    h = {"Accept": "application/json, application/problem+json"}
    if headers:
        h.update(headers)
    if bearer is not None:
        h["Authorization"] = "Bearer " + bearer
    elif user:
        h["Authorization"] = "Bearer " + token(user)
    data = None
    if raw is not None:
        data = raw.encode("utf-8") if isinstance(raw, str) else raw
        if content_type is not None:
            h["Content-Type"] = content_type
        elif "Content-Type" not in h:
            h["Content-Type"] = "application/json"
    elif json_body is not None:
        data = json.dumps(json_body).encode("utf-8")
        h.setdefault("Content-Type", content_type or "application/json")
    return _SESSION.request(method.upper(), url_for(user, path, backend), data=data, headers=h,
                            params=params, timeout=config.HTTP_TIMEOUT, allow_redirects=False)


def ok(resp, *codes):
    if resp.status_code not in codes:
        raise AssertionError(f"{resp.request.method} {resp.request.url}: expected {codes}, got "
                             f"{resp.status_code} {resp.text[:500]}")
    return resp
