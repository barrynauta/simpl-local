"""HTTP calls to the component. Paths are written once, relative to the base of the user's prefix
(for example '/v1/onboardingRequests'); the base never repeats '/v1'."""
import json as _json

import requests

from . import auth, config

_NO_BODY = object()


class Response:
    """A small wrapper that keeps what the checks need and survives a body that is not JSON."""

    def __init__(self, resp, method, url):
        self.raw = resp
        self.status = resp.status_code
        self.headers = resp.headers
        self.text = resp.text
        self.method = method
        self.url = url
        try:
            self.json = resp.json() if resp.content else None
        except ValueError:
            self.json = None

    @property
    def content_type(self):
        return (self.headers.get("Content-Type") or "").split(";")[0].strip().lower()

    def __repr__(self):
        return f"{self.method} {self.url} -> {self.status} {self.text[:500]}"


def join(base, path):
    if path.startswith("http://") or path.startswith("https://"):
        return path
    if not path.startswith("/"):
        path = "/" + path
    return base.rstrip("/") + path


def call(user, method, path, body=_NO_BODY, raw=None, content_type=None, headers=None, base=None,
         token=None, params=None):
    """Send one call. user 'anonymous' sends no token. body is JSON (None sends the literal null);
    raw is sent as is with content_type."""
    url = join(base or config.base_for(user), path)
    hdrs = {"Accept": "application/json, application/problem+json"}
    if token is None and user not in config.ANONYMOUS:
        token = auth.fetch_token(user)
    if token:
        hdrs["Authorization"] = "Bearer " + token
    data = None
    if raw is not None:
        data = raw if isinstance(raw, (bytes, bytearray)) else raw.encode("utf-8")
        if content_type:
            hdrs["Content-Type"] = content_type
    elif body is not _NO_BODY:
        data = _json.dumps(body).encode("utf-8")
        hdrs["Content-Type"] = content_type or "application/json"
    if headers:
        hdrs.update(headers)
    resp = requests.request(method.upper(), url, data=data, headers=hdrs, params=params,
                            timeout=config.HTTP_TIMEOUT, allow_redirects=False)
    return Response(resp, method.upper(), url)


NO_BODY = _NO_BODY
