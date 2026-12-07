"""HTTP client for the component under test."""
import json
import uuid

import requests

from . import auth, config

NO_TOKEN = object()


class Resp:
    def __init__(self, r, sent):
        self.r = r
        self.status = r.status_code
        self.headers = r.headers
        self.text = r.text
        self.sent = sent
        try:
            self.json = r.json()
        except Exception:
            self.json = None

    @property
    def ctype(self):
        return (self.headers.get("Content-Type") or "").split(";")[0].strip().lower()


def call(method, path, user=None, token=None, base=None, json_body=None, raw_body=None,
         content_type="application/json", accept="application/json", headers=None,
         client=None, correlation_id=None, no_body=False):
    """user: name of a test user (token fetched), None for no token.  token: ready token string."""
    base = (base or config.API_URL) + "/v1"
    url = base + path
    h = {}
    if accept is not None:
        h["Accept"] = accept
    if token is None and user:
        token = auth.fetch(user, client=client)
    if token:
        h["Authorization"] = "Bearer " + token
    if correlation_id:
        h["X-Correlation-Id"] = correlation_id
    data = None
    if raw_body is not None:
        data = raw_body if isinstance(raw_body, (bytes, str)) else json.dumps(raw_body)
        if isinstance(data, str):
            data = data.encode()
        if content_type:
            h["Content-Type"] = content_type
    elif json_body is not None:
        data = json.dumps(json_body).encode()
        h["Content-Type"] = content_type or "application/json"
    elif no_body:
        data = None
    if headers:
        h.update(headers)
    r = requests.request(method, url, data=data, headers=h, timeout=config.HTTP_TIMEOUT, allow_redirects=False)
    return Resp(r, {"url": url, "headers": h, "body": data})


def new_correlation_id():
    return "t-" + uuid.uuid4().hex[:12]
