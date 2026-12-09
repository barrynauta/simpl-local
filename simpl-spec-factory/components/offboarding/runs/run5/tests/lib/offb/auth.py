"""Test tokens from Keycloak (decisions E101, E111, E114) and JWT helpers."""
import base64
import json
import time

import requests

from . import config as C

_cache = {}


def token(user, client=None, token_url=None, fresh=False):
    """Password-grant access token for a test user (password = user name + '-pw')."""
    client = client or C.TOKEN_CLIENT
    url = token_url or C.TOKEN_URL
    key = (user, client, url)
    now = time.time()
    if not fresh and key in _cache and _cache[key][1] > now + 30:
        return _cache[key][0]
    resp = requests.post(url, data={
        "grant_type": "password", "client_id": client,
        "username": user, "password": f"{user}-pw"}, timeout=20)
    if resp.status_code != 200:
        raise AssertionError(
            f"token request for user {user!r} client {client!r} at {url} answered "
            f"{resp.status_code}: {resp.text[:300]}")
    body = resp.json()
    tok = body["access_token"]
    _cache[key] = (tok, now + int(body.get("expires_in", 60)))
    return tok


def claims(tok):
    """Payload of a JWT, without verification (the suite only reads it)."""
    try:
        payload = tok.split(".")[1]
        payload += "=" * (-len(payload) % 4)
        return json.loads(base64.urlsafe_b64decode(payload))
    except Exception as exc:  # noqa: BLE001
        raise AssertionError(f"not a JWT: {tok[:40]}... ({exc})")


def subject(user):
    return claims(token(user))["sub"]


def bearer_of(headers):
    """The bearer token of a WireMock-logged request, or None."""
    for k, v in (headers or {}).items():
        if k.lower() == "authorization":
            v = v if isinstance(v, str) else (v[0] if v else "")
            if v.lower().startswith("bearer "):
                return v[7:].strip()
            return v
    return None


def audiences(cl):
    aud = cl.get("aud")
    if aud is None:
        return []
    return [aud] if isinstance(aud, str) else list(aud)


def scopes(cl):
    return (cl.get("scope") or "").split()


def client_of(cl):
    return cl.get("azp") or cl.get("client_id")


def tamper_signature(tok):
    head, payload, sig = tok.split(".")
    sig = ("A" if sig[0] != "A" else "B") + sig[1:]
    return ".".join([head, payload, sig])
