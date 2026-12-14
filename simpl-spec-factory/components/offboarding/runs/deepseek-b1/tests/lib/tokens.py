import base64
import json
import time

import requests

from lib import config

_cache = {}


def fetch(user, client=None, url=None):
    client = client or config.TOKEN_CLIENT
    url = url or config.TOKEN_URL
    r = requests.post(url, data={"grant_type": "password", "client_id": client, "username": user,
                                 "password": user + config.PASSWORD_SUFFIX}, timeout=20)
    assert r.status_code == 200, f"token for {user} via {client} at {url}: {r.status_code} {r.text[:300]}"
    return r.json()["access_token"]


def token(user):
    """A cached token of the default test client, renewed well before it expires."""
    hit = _cache.get(user)
    if hit and hit[1] - time.time() > 90:
        return hit[0]
    value = fetch(user)
    _cache[user] = (value, claims(value).get("exp", 0))
    return value


def claims(value):
    payload = value.split(".")[1]
    payload += "=" * (-len(payload) % 4)
    return json.loads(base64.urlsafe_b64decode(payload))


def subject(user):
    return claims(token(user))["sub"]


def tampered(user):
    head, body, sig = token(user).split(".")
    middle = len(sig) // 2
    swapped = "A" if sig[middle] != "A" else "B"
    return ".".join([head, body, sig[:middle] + swapped + sig[middle + 1:]])
