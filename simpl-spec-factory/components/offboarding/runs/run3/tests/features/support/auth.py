"""Tokens through the password grant of Keycloak (build profile)."""
import base64
import json
import time

import requests

from . import config

_cache = {}


def decode(token):
    """Payload of a JWT, without verifying it."""
    part = token.split(".")[1]
    part += "=" * (-len(part) % 4)
    return json.loads(base64.urlsafe_b64decode(part.encode()))


def fetch(user, client=None, url=None, password=None, cache=True):
    client = client or config.TOKEN_CLIENT
    url = url or config.TOKEN_URL
    key = (user, client, url)
    now = time.time()
    if cache and key in _cache and _cache[key][1] - 20 > now:
        return _cache[key][0]
    pw = password if password is not None else user + config.PASSWORD_SUFFIX
    r = requests.post(url, data={"grant_type": "password", "client_id": client,
                                 "username": user, "password": pw}, timeout=30)
    if r.status_code != 200:
        raise AssertionError("token request for %s (client %s) failed: %s %s" % (user, client, r.status_code, r.text[:300]))
    tok = r.json()["access_token"]
    if cache:
        _cache[key] = (tok, decode(tok).get("exp", now + 60))
    return tok


def subject(user):
    return decode(fetch(user))["sub"]
