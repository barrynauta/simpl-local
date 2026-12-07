import base64, json, time
import requests
from . import config

_cache = {}

def _post(url, client, user):
    r = requests.post(url, data={"grant_type": "password", "client_id": client, "username": user,
                                 "password": user + "-pw"}, timeout=20)
    if r.status_code != 200:
        raise RuntimeError(f"token request for {user} at {url} answered {r.status_code}: {r.text[:200]}")
    return r.json()["access_token"]

def token(user, client=None, url=None, fresh=False):
    """Access token of a test user. Cached for the default client only, for 100 seconds."""
    client = client or config.TOKEN_CLIENT
    url = url or config.TOKEN_URL
    key = (user, client, url)
    now = time.time()
    if not fresh and key in _cache and now - _cache[key][1] < 100 and client == config.TOKEN_CLIENT:
        return _cache[key][0]
    t = _post(url, client, user)
    _cache[key] = (t, now)
    return t

def claims(tok):
    part = tok.split(".")[1]
    part += "=" * (-len(part) % 4)
    return json.loads(base64.urlsafe_b64decode(part))

def tamper(tok):
    """Same token with a broken signature."""
    h, p, s = tok.split(".")
    s2 = ("A" if s[0] != "A" else "B") + s[1:]
    return ".".join([h, p, s2])

def bearer_of(header_value):
    if not header_value:
        return None
    v = header_value[0] if isinstance(header_value, list) else header_value
    return v.split(" ", 1)[1] if v.lower().startswith("bearer ") else None
