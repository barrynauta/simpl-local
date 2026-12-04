"""HTTP access: tokens from Keycloak (password grant of the test client), calls to
the component, and optional throwaway users through the Keycloak admin API."""
import base64
import json
import time
import uuid

import requests

from . import config


class SkipScenario(Exception):
    """Raised when a scenario needs an optional facility that is not configured."""


def decode_jwt(token):
    try:
        payload = token.split(".")[1]
        payload += "=" * (-len(payload) % 4)
        return json.loads(base64.urlsafe_b64decode(payload.encode()))
    except Exception:  # noqa: BLE001
        return {}


class Tokens:
    def __init__(self):
        self._cache = {}
        self.passwords = {}

    def password_for(self, user):
        return self.passwords.get(user, user + config.PASSWORD_SUFFIX)

    def fetch(self, user, password=None):
        data = {
            "grant_type": "password",
            "client_id": config.TOKEN_CLIENT,
            "username": user,
            "password": password or self.password_for(user),
            "scope": "openid",
        }
        if config.TOKEN_CLIENT_SECRET:
            data["client_secret"] = config.TOKEN_CLIENT_SECRET
        return requests.post(config.TOKEN_URL, data=data, timeout=config.HTTP_TIMEOUT)

    def get(self, user, fresh=False):
        cached = self._cache.get(user)
        if cached and not fresh and cached[1] > time.time() + 20:
            return cached[0]
        resp = self.fetch(user)
        if resp.status_code != 200:
            raise AssertionError("cannot get a token for %s: %s %s" % (user, resp.status_code, resp.text[:300]))
        body = resp.json()
        token = body["access_token"]
        self._cache[user] = (token, time.time() + int(body.get("expires_in", 60)))
        return token

    def claims(self, user, fresh=False):
        return decode_jwt(self.get(user, fresh=fresh))

    def forget(self, user):
        self._cache.pop(user, None)


TOKENS = Tokens()


class Response:
    """A small wrapper that keeps the parsed body and the raw response."""

    def __init__(self, raw, method, url):
        self.raw = raw
        self.method = method
        self.url = url
        self.status = raw.status_code
        self.headers = raw.headers
        try:
            self.json = raw.json() if raw.content else None
        except ValueError:
            self.json = None

    @property
    def content_type(self):
        return (self.headers.get("Content-Type") or "").split(";")[0].strip().lower()

    def __repr__(self):
        return "%s %s -> %s %s" % (self.method, self.url, self.status, self.raw.text[:500])


def call(method, path, user=None, token=None, body=None, raw=None, content_type=None,
         headers=None, base=None, params=None, no_token=False):
    """Send one request. path starts with /v1 or /tier1/v2 (decision E5)."""
    url = (base or config.API_URL) + path
    hdrs = {"Accept": "application/json, application/problem+json"}
    if headers:
        hdrs.update(headers)
    if not no_token:
        if token is None and user is not None:
            token = TOKENS.get(user)
        if token is not None:
            hdrs["Authorization"] = "Bearer " + token
    data = None
    if raw is not None:
        data = raw if isinstance(raw, (bytes, bytearray)) else raw.encode("utf-8")
        if content_type:
            hdrs["Content-Type"] = content_type
    elif body is not None or content_type == "application/json-null":
        data = json.dumps(body).encode("utf-8")
        hdrs["Content-Type"] = "application/json"
    if content_type and content_type != "application/json-null" and raw is None and data is not None:
        hdrs["Content-Type"] = content_type
    resp = requests.request(method, url, data=data, headers=hdrs, params=params,
                            timeout=config.HTTP_TIMEOUT, allow_redirects=False)
    return Response(resp, method, url)


# ---------------------------------------------------------------- throwaway users

def _admin_token():
    if not (config.KEYCLOAK_ADMIN_USER and config.KEYCLOAK_ADMIN_PASSWORD):
        raise SkipScenario("KEYCLOAK_ADMIN_USER and KEYCLOAK_ADMIN_PASSWORD are not set")
    resp = requests.post(
        config.KEYCLOAK_URL + "/realms/master/protocol/openid-connect/token",
        data={"grant_type": "password", "client_id": "admin-cli",
              "username": config.KEYCLOAK_ADMIN_USER, "password": config.KEYCLOAK_ADMIN_PASSWORD},
        timeout=config.HTTP_TIMEOUT)
    if resp.status_code != 200:
        raise SkipScenario("Keycloak admin login failed: %s" % resp.status_code)
    return resp.json()["access_token"]


def delete_throwaway_user(name):
    """Cleanup: remove a throwaway user from Keycloak (it may already be gone)."""
    admin = _admin_token()
    base = "%s/admin/realms/%s/users" % (config.KEYCLOAK_URL, config.KEYCLOAK_REALM)
    resp = requests.get(base, params={"username": name, "exact": "true"},
                        headers={"Authorization": "Bearer " + admin}, timeout=config.HTTP_TIMEOUT)
    for user in (resp.json() if resp.status_code == 200 else []):
        requests.delete("%s/%s" % (base, user["id"]), headers={"Authorization": "Bearer " + admin},
                        timeout=config.HTTP_TIMEOUT)


def create_throwaway_user(prefix):
    """Create a Keycloak user without any role in the test realm; returns its name."""
    admin = _admin_token()
    name = ("%s-%s" % (prefix, uuid.uuid4().hex[:10])).lower()
    password = name + config.PASSWORD_SUFFIX
    body = {
        "username": name, "enabled": True, "emailVerified": True,
        "firstName": "First" + name[-4:], "lastName": "Last" + name[-4:],
        "email": name + "@example.org", "requiredActions": [],
        "credentials": [{"type": "password", "value": password, "temporary": False}],
    }
    url = "%s/admin/realms/%s/users" % (config.KEYCLOAK_URL, config.KEYCLOAK_REALM)
    resp = requests.post(url, json=body, headers={"Authorization": "Bearer " + admin},
                         timeout=config.HTTP_TIMEOUT)
    if resp.status_code not in (201, 204):
        raise SkipScenario("cannot create a throwaway user: %s %s" % (resp.status_code, resp.text[:200]))
    TOKENS.passwords[name] = password
    return name
