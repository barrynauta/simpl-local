"""Tokens for the test users: password grant on the realm of each user, cached until shortly before expiry."""
import base64
import json
import time

import requests

from . import config

_cache = {}


def _decode_part(part):
    return json.loads(base64.urlsafe_b64decode(part + "=" * (-len(part) % 4)))


def claims(token):
    return _decode_part(token.split(".")[1])


def fetch_token(user, fresh=False):
    """A valid access token for a test user. A fresh token is fetched when the cached one is close to expiry."""
    now = time.time()
    hit = _cache.get(user)
    if hit and not fresh and hit[1] - 30 > now:
        return hit[0]
    resp = requests.post(
        config.token_url_for(user),
        data={"grant_type": "password", "client_id": config.TOKEN_CLIENT, "username": user,
              "password": user + config.PASSWORD_SUFFIX, "scope": "openid"},
        timeout=config.HTTP_TIMEOUT)
    if resp.status_code != 200:
        raise AssertionError(f"token for {user} failed: {resp.status_code} {resp.text[:300]}")
    token = resp.json()["access_token"]
    exp = claims(token).get("exp", now + 60)
    _cache[user] = (token, exp)
    return token


def try_token(user):
    """Token request without raising: returns the HTTP status of the token endpoint."""
    resp = requests.post(
        config.token_url_for(user),
        data={"grant_type": "password", "client_id": config.TOKEN_CLIENT, "username": user,
              "password": user + config.PASSWORD_SUFFIX, "scope": "openid"},
        timeout=config.HTTP_TIMEOUT)
    return resp.status_code


def forget(user):
    _cache.pop(user, None)


def forged_token(user):
    """The user's real claims with a signature that no realm key made (OWASP-08: tokens are validated)."""
    real = fetch_token(user)
    header, payload, _sig = real.split(".")
    junk = base64.urlsafe_b64encode(b"\x00" * 256).decode().rstrip("=")
    return f"{header}.{payload}.{junk}"


def unsigned_token(user):
    """The user's real claims, alg none, no signature."""
    real = fetch_token(user)
    payload = real.split(".")[1]
    header = base64.urlsafe_b64encode(json.dumps({"alg": "none", "typ": "JWT"}).encode()).decode().rstrip("=")
    return f"{header}.{payload}."
