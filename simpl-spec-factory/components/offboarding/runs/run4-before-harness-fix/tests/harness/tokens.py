"""Test tokens from Keycloak by the password grant (users of decision E101, E111, E114)."""
import base64
import json
import time

import requests

from . import config

_cache = {}


def fetch(user, client=None, token_url=None, use_cache=True):
    client = client or config.TOKEN_CLIENT
    token_url = token_url or config.TOKEN_URL
    key = (user, client, token_url)
    now = time.time()
    if use_cache and key in _cache and _cache[key][1] > now + 30:
        return _cache[key][0]
    r = requests.post(
        token_url,
        data={"grant_type": "password", "client_id": client, "username": user, "password": user + "-pw"},
        timeout=20,
    )
    if r.status_code != 200:
        raise AssertionError("token request for %s (client %s) answered %s: %s" % (user, client, r.status_code, r.text[:300]))
    token = r.json()["access_token"]
    ttl = int(r.json().get("expires_in", 300))
    _cache[key] = (token, now + ttl)
    return token


def decode(token):
    """Payload of a JWT, without verification (tests read claims only)."""
    part = token.split(".")[1]
    part += "=" * (-len(part) % 4)
    return json.loads(base64.urlsafe_b64decode(part.encode()))


def subject(user):
    return decode(fetch(user))["sub"]


def tamper_signature(token):
    head, payload, sig = token.split(".")
    flipped = ("A" if sig[0] != "A" else "B") + sig[1:]
    return ".".join([head, payload, flipped])
