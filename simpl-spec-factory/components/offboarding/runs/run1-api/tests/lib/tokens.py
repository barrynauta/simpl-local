"""Tokens for the test users (password grant on the public test client, decision E101)."""
import base64
import json
import time

import requests

from . import config

_cache = {}


def get_token(user, fresh=False):
    user = config.USER_ALIASES.get(user, user)
    cached = _cache.get(user)
    if not fresh and cached and cached[1] > time.time() + 30:
        return cached[0]
    name, password = config.user_credentials(user)
    resp = requests.post(
        config.TOKEN_URL,
        data={"grant_type": "password", "client_id": config.TOKEN_CLIENT, "username": name,
              "password": password, "scope": "openid"},
        timeout=30,
    )
    if resp.status_code != 200:
        raise AssertionError(f"token for {name} failed: {resp.status_code} {resp.text[:300]}")
    body = resp.json()
    token = body["access_token"]
    if not fresh:
        _cache[user] = (token, time.time() + int(body.get("expires_in", 60)))
    return token


def expired_realm_token(user="operator1", max_wait_s=900):
    """A real token signed by the realm key, used after its own lifespan (OFFB-2/AC4, SR-04). Waits until exp has
    passed by 5 seconds; fails when the realm's token lifespan is longer than max_wait_s."""
    token = get_token(user, fresh=True)
    exp = int(claims(token).get("exp", 0))
    wait = exp - time.time() + 5
    if wait > max_wait_s:
        raise AssertionError(f"token lifespan too long for this test: {wait:.0f}s to wait")
    if wait > 0:
        time.sleep(wait)
    return token


def claims(token):
    """Decodes the payload of a JWT without checking it (only to read sub, aud, scope)."""
    try:
        payload = token.split(".")[1]
        payload += "=" * (-len(payload) % 4)
        return json.loads(base64.urlsafe_b64decode(payload))
    except Exception:  # noqa: BLE001 - not a JWT
        return {}


def subject(user):
    return claims(get_token(user)).get("sub")


def _b64(data):
    return base64.urlsafe_b64encode(data).rstrip(b"=").decode()


def forged_token(kind, user="operator1"):
    """Tokens the service must refuse with 401 (OFFB-2/AC4).

    tampered: a real token with a changed signature; none: alg none; foreign: signed with a key the realm does
    not know, with a wrong issuer; expired: like foreign with exp in the past; audience: like foreign with a wrong
    audience. A token that only differs in issuer, expiry or audience but is signed by the realm key cannot be made
    from outside; see COVERAGE.md.
    """
    real = get_token(user)
    head, payload, sig = real.split(".")
    if kind == "tampered":
        flipped = ("A" if sig[0] != "A" else "B") + sig[1:]
        return ".".join([head, payload, flipped])
    body = claims(real)
    now = int(time.time())
    if kind == "none":
        h = _b64(json.dumps({"alg": "none", "typ": "JWT"}).encode())
        return h + "." + _b64(json.dumps(body).encode()) + "."
    body = dict(body)
    if kind == "foreign":
        body["iss"] = "http://evil.example/realms/simpl"
    elif kind == "expired":
        body["exp"] = now - 3600
        body["iat"] = now - 7200
    elif kind == "audience":
        body["aud"] = "some-other-service"
    from cryptography.hazmat.primitives import hashes
    from cryptography.hazmat.primitives.asymmetric import padding, rsa
    key = rsa.generate_private_key(public_exponent=65537, key_size=2048)
    hdr = json.loads(base64.urlsafe_b64decode(head + "=" * (-len(head) % 4)))
    h = _b64(json.dumps({"alg": "RS256", "typ": "JWT", "kid": hdr.get("kid", "x")}).encode())
    p = _b64(json.dumps(body).encode())
    signature = key.sign((h + "." + p).encode(), padding.PKCS1v15(), hashes.SHA256())
    return h + "." + p + "." + _b64(signature)
