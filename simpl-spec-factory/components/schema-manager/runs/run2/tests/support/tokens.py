"""Access tokens from the identity provider (password grant, D39). A token is reused only
while it has more than 30 seconds left; otherwise a fresh one is fetched."""
import base64
import json
import threading
import time

import requests

from . import config

_cache = {}
_lock = threading.Lock()


def _fetch(username, client_id):
    data = {
        "grant_type": "password",
        "client_id": client_id,
        "username": username,
        "password": config.USER_PASSWORD,
    }
    if config.TOKEN_CLIENT_SECRET and client_id == config.TOKEN_CLIENT:
        data["client_secret"] = config.TOKEN_CLIENT_SECRET
    resp = requests.post(config.TOKEN_URL, data=data, timeout=30)
    if resp.status_code != 200:
        raise AssertionError(
            f"token request for {username} at {config.TOKEN_URL} failed: {resp.status_code} {resp.text[:300]}")
    body = resp.json()
    return body["access_token"], time.time() + float(body.get("expires_in", 60))


def token_for(user):
    """user is one of the D39 test users: ga-admin, ga-viewer, ga-norole, participant."""
    username = config.USERS.get(user, user)
    with _lock:
        cached = _cache.get(username)
        if cached and cached[1] - time.time() > 30:
            return cached[0]
        token, expires = _fetch(username, config.TOKEN_CLIENT)
        _cache[username] = (token, expires)
        return token


def short_lived_token_for(user):
    if not config.SHORT_TOKEN_CLIENT or config.SHORT_TOKEN_LIFESPAN_SECONDS <= 0:
        raise AssertionError(
            "no short-lived token client configured (SHORT_TOKEN_CLIENT, SHORT_TOKEN_LIFESPAN_SECONDS); "
            "the build profile gives none, see COVERAGE.md")
    username = config.USERS.get(user, user)
    token, _ = _fetch(username, config.SHORT_TOKEN_CLIENT)
    return token


def tampered(token):
    """Same header and claims, broken signature."""
    head, payload, sig = token.split(".")
    flipped = ("A" if sig[0] != "A" else "B") + sig[1:]
    return ".".join([head, payload, flipped])


def forged_admin_token():
    """An unsigned token that claims GA_SCHEMA_ADMIN; must never be accepted."""
    def b64(obj):
        return base64.urlsafe_b64encode(json.dumps(obj).encode()).decode().rstrip("=")
    now = int(time.time())
    claims = {"sub": "forged", "preferred_username": "forged", "iat": now, "exp": now + 600,
              "realm_access": {"roles": ["GA_SCHEMA_ADMIN", "GA_SCHEMA_VIEWER"]}}
    return b64({"alg": "none", "typ": "JWT"}) + "." + b64(claims) + "."
