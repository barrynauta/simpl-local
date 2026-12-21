"""HTTP client: callers (API keys and users), tokens, one request function."""
import base64
import json
import time

import requests

from . import config as C

_session = requests.Session()
_tokens = {}  # user -> (token, fetched_at)

DEFAULT_TIMEOUT = 40


def fetch_token(user_key):
    username = C.USERS[user_key]
    r = requests.post(
        C.TOKEN_URL,
        data={
            "grant_type": "password",
            "client_id": C.TOKEN_CLIENT,
            "username": username,
            "password": C.USER_PASSWORD,
        },
        timeout=20,
    )
    r.raise_for_status()
    return r.json()["access_token"]


def token(user_key, fresh=False):
    """A token that still has most of its 60 s lifetime (decision E2)."""
    now = time.time()
    cached = _tokens.get(user_key)
    if fresh or not cached or now - cached[1] > 35:
        _tokens[user_key] = (fetch_token(user_key), now)
    return _tokens[user_key][0]


def tamper(tok):
    """Same header and payload, signature replaced: must be refused with 401."""
    head, payload, sig = tok.split(".")
    bad = base64.urlsafe_b64encode(b"x" * 64).decode().rstrip("=")
    return ".".join([head, payload, bad])


def unsigned(tok):
    head, payload, _ = tok.split(".")
    h = base64.urlsafe_b64encode(json.dumps({"alg": "none", "typ": "JWT"}).encode()).decode().rstrip("=")
    return ".".join([h, payload, ""])


def foreign_issuer(tok):
    """Payload with another issuer, signature not valid for it."""
    head, payload, sig = tok.split(".")
    pad = "=" * (-len(payload) % 4)
    data = json.loads(base64.urlsafe_b64decode(payload + pad))
    data["iss"] = "https://evil.example.test/realms/other"
    p = base64.urlsafe_b64encode(json.dumps(data).encode()).decode().rstrip("=")
    return ".".join([head, p, sig])


def auth_headers(caller):
    """Headers for a named caller."""
    if caller in ("connector", "counterparty"):
        return {"X-Api-Key": C.KEY_CONNECTOR}
    if caller == "uiBackend":
        return {"X-Api-Key": C.KEY_UI_BACKEND}
    if caller == "monitoring":
        return {"X-Api-Key": C.KEY_MONITORING}
    if caller == "plain":
        return {"X-Api-Key": C.KEY_PLAIN}
    if caller == "uiKey":
        return {"X-Api-Key": C.KEY_UI}
    if caller == "wrongKey":
        return {"X-Api-Key": "wrong-key-" + "z" * 8}
    if caller == "noAuth":
        return {}
    if caller in C.USERS:
        return {"Authorization": "Bearer " + token(caller)}
    if caller == "tamperedToken":
        return {"Authorization": "Bearer " + tamper(token("writer", fresh=True))}
    if caller == "unsignedToken":
        return {"Authorization": "Bearer " + unsigned(token("writer", fresh=True))}
    if caller == "foreignIssuerToken":
        return {"Authorization": "Bearer " + foreign_issuer(token("writer", fresh=True))}
    if caller == "garbageToken":
        return {"Authorization": "Bearer not-a-token"}
    raise ValueError("unknown caller " + caller)


def base_for(svc):
    return {"cm": C.API_URL, "ui": C.UI_BACKEND_URL, "down": C.STORE_DOWN_API_URL}[svc]


def request(svc, method, path, caller="noAuth", headers=None, json_body=None, data=None,
            files=None, params=None, timeout=DEFAULT_TIMEOUT, raw_url=None):
    """One request. `path` is relative to the service base address (it starts with a slash)."""
    url = raw_url or (base_for(svc) + path)
    h = dict(auth_headers(caller))
    if headers:
        h.update({k: v for k, v in headers.items() if v is not None})
        for k, v in headers.items():
            if v is None:
                h.pop(k, None)
    kwargs = {"headers": h, "timeout": timeout, "params": params, "allow_redirects": False}
    if json_body is not None:
        if "Content-Type" not in h and "content-type" not in h:
            h["Content-Type"] = "application/json"
        kwargs["data"] = json.dumps(json_body)
    elif data is not None:
        kwargs["data"] = data
    if files is not None:
        kwargs["files"] = files
    return _session.request(method, url, **kwargs)


def body_json(resp):
    try:
        return resp.json()
    except ValueError:
        return None
