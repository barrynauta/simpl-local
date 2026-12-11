import json
import time

import requests

from . import config


class Answer:
    def __init__(self, r, started, finished):
        self.r = r
        self.status = r.status_code
        self.headers = r.headers
        self.text = r.text
        self.started = started
        self.finished = finished
        try:
            self.json = r.json()
        except Exception:
            self.json = None

    @property
    def ctype(self):
        return (self.headers.get("Content-Type") or "").split(";")[0].strip().lower()

    @property
    def elapsed(self):
        return self.finished - self.started


def send(method, url, token=None, json_body=None, raw=None, headers=None, content_type=None, timeout=100,
         no_body_header=False):
    h = {}
    if token:
        h["Authorization"] = "Bearer " + token
    if headers:
        h.update(headers)
    data = None
    if json_body is not None:
        data = json.dumps(json_body).encode()
        h.setdefault("Content-Type", "application/json")
    elif raw is not None:
        data = raw if isinstance(raw, bytes) else raw.encode()
    if content_type is not None:
        h["Content-Type"] = content_type
    started = time.time()
    r = requests.request(method, url, data=data, headers=h, timeout=timeout, allow_redirects=False)
    return Answer(r, started, time.time())
