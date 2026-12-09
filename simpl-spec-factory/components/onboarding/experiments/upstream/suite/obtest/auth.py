"""Tokens for the test users (decision E1) through the password grant of the public test
client, and throw-away users through the Keycloak admin API when it is reachable."""
import base64
import json
import time
import uuid

import requests

from . import config, upstream

KNOWN_USERS = ["applicant1", "applicant2", "newuser1", "newuser2", "notary1", "manager1",
               "both1", "other1", "eidas1"]

_cache = {}        # username -> (token, expires_at)
_passwords = {}    # username -> password for throw-away users


class AuthUnavailable(Exception):
    pass


def password_of(username):
    return _passwords.get(username, username + config.USER_PASSWORD_SUFFIX)


def register_password(username, password):
    _passwords[username] = password


def token(username, fresh=False):
    now = time.time()
    if not fresh and username in _cache and _cache[username][1] > now + 20:
        return _cache[username][0]
    resp = requests.post(upstream.token_url_for(username) if upstream.GATEWAY else config.TOKEN_URL, data={
        "grant_type": "password",
        "client_id": config.TOKEN_CLIENT,
        "username": username,
        "password": password_of(username),
        "scope": "openid",
    }, timeout=config.HTTP_TIMEOUT)
    if resp.status_code != 200:
        raise AssertionError(f"token for {username} failed: {resp.status_code} {resp.text[:300]}")
    body = resp.json()
    _cache[username] = (body["access_token"], now + int(body.get("expires_in", 60)))
    return body["access_token"]


def forget(username):
    _cache.pop(username, None)


def claims(tok):
    part = tok.split(".")[1]
    part += "=" * (-len(part) % 4)
    return json.loads(base64.urlsafe_b64decode(part))


def user_claims(username):
    return claims(token(username))


def roles_of(username, fresh=True):
    return claims(token(username, fresh=fresh)).get("realm_access", {}).get("roles", [])


# ---- Keycloak admin (optional) ---------------------------------------------------------

def _kc_base():
    return config.TOKEN_URL.split("/realms/")[0]


def _realm():
    return config.TOKEN_URL.split("/realms/")[1].split("/")[0]


def admin_token():
    try:
        resp = requests.post(
            f"{_kc_base()}/realms/{config.KEYCLOAK_ADMIN_REALM}/protocol/openid-connect/token",
            data={"grant_type": "password", "client_id": "admin-cli",
                  "username": config.KEYCLOAK_ADMIN_USER,
                  "password": config.KEYCLOAK_ADMIN_PASSWORD}, timeout=10)
    except requests.RequestException as exc:
        raise AuthUnavailable(str(exc))
    if resp.status_code != 200:
        raise AuthUnavailable(f"Keycloak admin login failed: {resp.status_code}")
    return resp.json()["access_token"]


def create_user(prefix, rid, roles=(), attributes=None):
    """Creates a throw-away realm user and returns its user name. Raises AuthUnavailable
    when the admin API cannot be used."""
    adm = admin_token()
    h = {"Authorization": f"Bearer {adm}"}
    username = f"{prefix}-{rid}-{uuid.uuid4().hex[:4]}".lower()
    password = "Pw-" + uuid.uuid4().hex
    body = {"username": username, "enabled": True, "emailVerified": True,
            "firstName": "Test", "lastName": username.replace("-", ""),
            "email": f"{username}@example.org",
            "credentials": [{"type": "password", "value": password, "temporary": False}],
            "requiredActions": []}
    if attributes:
        body["attributes"] = attributes
    base = f"{_kc_base()}/admin/realms/{_realm()}"
    resp = requests.post(f"{base}/users", json=body, headers=h, timeout=10)
    if resp.status_code not in (201, 204):
        raise AuthUnavailable(f"user creation failed: {resp.status_code} {resp.text[:200]}")
    if roles:
        uid = requests.get(f"{base}/users", params={"username": username, "exact": "true"},
                           headers=h, timeout=10).json()[0]["id"]
        reps = [requests.get(f"{base}/roles/{r}", headers=h, timeout=10).json() for r in roles]
        requests.post(f"{base}/users/{uid}/role-mappings/realm", json=reps, headers=h, timeout=10)
    register_password(username, password)
    return username


def delete_user(username):
    try:
        adm = admin_token()
    except AuthUnavailable:
        return
    h = {"Authorization": f"Bearer {adm}"}
    base = f"{_kc_base()}/admin/realms/{_realm()}"
    found = requests.get(f"{base}/users", params={"username": username, "exact": "true"},
                         headers=h, timeout=10).json()
    for u in found:
        requests.delete(f"{base}/users/{u['id']}", headers=h, timeout=10)


def user_exists(username):
    """True when the user can still log in (used after DELETE /user)."""
    resp = requests.post(upstream.token_url_for(username) if upstream.GATEWAY else config.TOKEN_URL, data={
        "grant_type": "password", "client_id": config.TOKEN_CLIENT,
        "username": username, "password": password_of(username)}, timeout=config.HTTP_TIMEOUT)
    return resp.status_code == 200
