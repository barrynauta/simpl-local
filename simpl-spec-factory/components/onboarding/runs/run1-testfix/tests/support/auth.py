"""Tokens from the Keycloak realm (decision E1) through the password grant of the
public test client named in the build profile."""
import base64
import hashlib
import hmac
import json
import time

import requests

from . import config

_cache = {}
_passwords = {}


def register_password(user, password):
    """Password of a user created during the run (not an E1 user)."""
    _passwords[user] = password


class TokenError(Exception):
    pass


def fetch_token(user, password=None):
    if password is None:
        password = _passwords.get(user) or config.password_for(user)
    resp = requests.post(
        config.TOKEN_URL,
        data={
            "grant_type": "password",
            "client_id": config.TOKEN_CLIENT,
            "username": user,
            "password": password,
            "scope": "openid",
        },
        timeout=config.HTTP_TIMEOUT_SECONDS,
    )
    if resp.status_code != 200:
        raise TokenError(f"token request for {user!r} failed: {resp.status_code} {resp.text[:300]}")
    return resp.json()["access_token"]


def token(user, fresh=False):
    """A cached access token for a test user; renewed 20 s before expiry."""
    entry = _cache.get(user)
    if not fresh and entry and entry[1] - 20 > time.time():
        return entry[0]
    tok = fetch_token(user)
    exp = claims(tok).get("exp", time.time() + 60)
    _cache[user] = (tok, exp)
    return tok


def forget(user):
    _cache.pop(user, None)


def _b64url_decode(part):
    part += "=" * (-len(part) % 4)
    return base64.urlsafe_b64decode(part.encode())


def _b64url(data):
    return base64.urlsafe_b64encode(data).rstrip(b"=").decode()


def claims(tok):
    """Payload of a JWT without verification (tests only read it)."""
    return json.loads(_b64url_decode(tok.split(".")[1]))


def roles(tok):
    return claims(tok).get("realm_access", {}).get("roles", [])


def user_claims(user):
    return claims(token(user))


def forged_token(kind, base_user="notary1"):
    """Tokens that must fail validation (D5 step 1, D26, OWT-A07)."""
    real = token(base_user)
    header_b64, payload_b64, sig_b64 = real.split(".")
    payload = claims(real)
    if kind == "tampered":
        # Same signature, payload changed: adds the T2IAA_M role.
        payload.setdefault("realm_access", {}).setdefault("roles", []).append("T2IAA_M")
        return f"{header_b64}.{_b64url(json.dumps(payload).encode())}.{sig_b64}"
    if kind == "unsigned":
        header = {"alg": "none", "typ": "JWT"}
        return f"{_b64url(json.dumps(header).encode())}.{_b64url(json.dumps(payload).encode())}."
    if kind == "foreign-key":
        header = {"alg": "HS256", "typ": "JWT"}
        signing_input = f"{_b64url(json.dumps(header).encode())}.{_b64url(json.dumps(payload).encode())}"
        sig = hmac.new(b"not-the-realm-key", signing_input.encode(), hashlib.sha256).digest()
        return f"{signing_input}.{_b64url(sig)}"
    if kind == "expired":
        payload["exp"] = int(time.time()) - 3600
        payload["iat"] = int(time.time()) - 7200
        return f"{header_b64}.{_b64url(json.dumps(payload).encode())}.{sig_b64}"
    if kind == "garbage":
        return "not-a-jwt"
    raise ValueError(kind)
