import time

import requests

from . import config
from .util import jwt_claims

_cache = {}


def token(user, client=None, url=None, password=None, cache=True):
    client = client or config.TOKEN_CLIENT
    url = url or config.TOKEN_URL
    key = (url, client, user)
    hit = _cache.get(key)
    if cache and hit and hit[1] > time.time() + 20:
        return hit[0]
    r = requests.post(url, data={"grant_type": "password", "client_id": client, "username": user,
                                 "password": password or (user + "-pw")}, timeout=30)
    if r.status_code != 200:
        raise AssertionError("cannot get a token for %s at %s: %s %s" % (user, url, r.status_code, r.text[:200]))
    j = r.json()
    tok = j["access_token"]
    if cache:
        _cache[key] = (tok, time.time() + int(j.get("expires_in", 60)))
    return tok


def subject(user, **kw):
    return jwt_claims(token(user, **kw)).get("sub")


def tamper(tok):
    head, body, sig = tok.split(".")
    flipped = ("A" if sig[0] != "A" else "B") + sig[1:]
    return ".".join([head, body, flipped])
