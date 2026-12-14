"""HTTP calls to the service and to Keycloak."""
import base64
import json
import time
import uuid
import requests
from lib import config


def fetch_token(user, client=None, url=None):
    r = requests.post(url or config.TOKEN_URL, timeout=30, data={
        "grant_type": "password", "client_id": client or config.TOKEN_CLIENT,
        "username": user, "password": user + "-pw", "scope": "openid"})
    assert r.status_code == 200, "no token for %s: %s %s" % (user, r.status_code, r.text[:200])
    return r.json()["access_token"]


_cache = {}


def token(user):
    value, at = _cache.get(user, (None, 0))
    if time.time() - at > 60:
        value = fetch_token(user)
        _cache[user] = (value, time.time())
    return value


def claims(jwt):
    part = jwt.split(".")[1]
    return json.loads(base64.urlsafe_b64decode(part + "=" * (-len(part) % 4)))


def subject(user):
    return claims(token(user))["sub"]


def call(method, path, user=None, bearer=None, body=None, raw=None, headers=None, base=None, timeout=100):
    h = {"X-Correlation-Id": "t-" + str(uuid.uuid4())}
    if user and not bearer:
        bearer = token(user)
    if bearer:
        h["Authorization"] = "Bearer " + bearer
    data = raw
    if body is not None:
        data = json.dumps(body)
        h["Content-Type"] = "application/json"
    h.update(headers or {})
    h = {k: v for k, v in h.items() if v is not None}
    started = time.time()
    r = requests.request(method, (base or config.API) + path, headers=h, data=data, timeout=timeout,
                         allow_redirects=False)
    r.sent = h
    r.started = started
    r.seconds = time.time() - started
    return r
