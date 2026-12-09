"""HTTP calls to the component. Every call records the response on the scenario context."""
import json

import requests

from . import auth, config, upstream

ANONYMOUS = {"anonymous", "an anonymous caller", "nobody", "no one"}

_MISSING = object()


def call(ctx, method, path, user=None, body=_MISSING, raw=None, headers=None, base=None,
         content_type="application/json", null_body=False, params=None, record=True):
    """method and path are already resolved. path starts with /v1, /tier1/v2 or is absolute.
    user None or anonymous = no token. body is a Python object sent as JSON; raw is bytes or
    text sent as is; null_body sends the literal null with Content-Type application/json."""
    chosen = base or getattr(ctx, "api_base", None) or config.API_URL
    if upstream.GATEWAY and not base and chosen == config.API_URL:   # experiments/upstream: route per user
        chosen = upstream.base_for(user, not user or user in ANONYMOUS)
    url = path if path.startswith("http") else chosen + path
    h = {"Accept": "application/json, application/problem+json"}
    if user and user not in ANONYMOUS:
        h["Authorization"] = "Bearer " + auth.token(user)
    data = None
    if null_body:
        data = b"null"
        h["Content-Type"] = "application/json"
    elif raw is not None:
        data = raw.encode() if isinstance(raw, str) else raw
        if content_type:
            h["Content-Type"] = content_type
    elif body is not _MISSING:
        data = json.dumps(body).encode()
        if content_type:
            h["Content-Type"] = content_type
    if headers:
        for k, v in headers.items():
            if v is None:
                h.pop(k, None)
            else:
                h[k] = v
    resp = requests.request(method.upper(), url, data=data, headers=h, params=params,
                            timeout=config.HTTP_TIMEOUT, allow_redirects=False)
    # a create gives a caller without APPLICANT the role server-side (D14): later calls need a
    # fresh token that carries it (review SR-03)
    if (method.upper() == "POST" and url.rstrip("/").endswith("/tier1/v2/onboardingRequests")
            and resp.status_code == 201 and user and user not in ANONYMOUS):
        auth.forget(user)
    if record:
        ctx.response = resp
        try:
            ctx.json = resp.json() if resp.content else None
        except ValueError:
            ctx.json = None
    return resp


def expect(resp, *codes):
    if resp.status_code not in codes:
        raise AssertionError(
            f"{resp.request.method} {resp.request.url} answered {resp.status_code}, "
            f"expected {codes}: {resp.text[:600]}")
    return resp
