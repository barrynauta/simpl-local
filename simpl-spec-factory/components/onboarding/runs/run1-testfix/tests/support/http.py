"""Thin HTTP client for the component API."""
import json as _json

import requests

from . import auth, config

ANONYMOUS = None


class Api:
    def __init__(self, base_url=None, on_response=None):
        self.base_url = (base_url or config.API_URL).rstrip("/")
        self.on_response = on_response
        self.session = requests.Session()

    def url(self, path):
        if path.startswith("http://") or path.startswith("https://"):
            return path
        return self.base_url + path

    def call(self, method, path, user=ANONYMOUS, json=None, data=None, headers=None,
             token=None, params=None, content_type="application/json"):
        hdrs = {"Accept": "application/json, application/problem+json"}
        if token is not None:
            hdrs["Authorization"] = f"Bearer {token}"
        elif user is not None:
            hdrs["Authorization"] = f"Bearer {auth.token(user)}"
        body = None
        if json is not None:
            body = _json.dumps(json).encode()
        elif data is not None:
            body = data if isinstance(data, (bytes, bytearray)) else str(data).encode()
        if body is not None and content_type:
            hdrs["Content-Type"] = content_type
        if headers:
            for key, value in headers.items():
                if value is None:
                    hdrs.pop(key, None)
                else:
                    hdrs[key] = value
        resp = self.session.request(method.upper(), self.url(path), data=body, headers=hdrs,
                                    params=params, timeout=config.HTTP_TIMEOUT_SECONDS,
                                    allow_redirects=False)
        if self.on_response:
            self.on_response(method.upper(), path, user, resp)
        return resp


def body_of(resp):
    try:
        return resp.json()
    except ValueError:
        return None
