"""Thin client for the WireMock admin API (stubs on STUBS_URL, agents on AGENTS_ADMIN_URL)."""
import json
import re

import requests


class Req:
    """One request of the journal, normalised."""

    def __init__(self, raw):
        r = raw.get("request", raw)  # addendum run 4: /requests/find items have no wrapper
        self.raw = raw
        self.method = r["method"]
        url = r.get("url") or r.get("absoluteUrl", "")
        self.url = url
        self.path = url.split("?", 1)[0]
        self.query = url.split("?", 1)[1] if "?" in url else ""
        self.headers = {k.lower(): (v if isinstance(v, str) else (v[0] if v else "")) for k, v in (r.get("headers") or {}).items()}
        self.body = r.get("body") or ""
        self.ts = float(raw.get("request", {}).get("loggedDate", raw.get("loggedDate", 0))) / 1000.0
        if not self.ts:
            self.ts = float(raw.get("loggedDate", 0)) / 1000.0

    def json(self):
        try:
            return json.loads(self.body)
        except ValueError:
            return None

    def param(self, name):
        for part in self.query.split("&"):
            if part.startswith(name + "="):
                return part.split("=", 1)[1]
        return None

    def __repr__(self):
        return "%s %s" % (self.method, self.url)


def mapping(method, path, status=200, body=None, query=None, host=None, body_patterns=None, scenario=None,
            required=None, new_state=None, priority=1, delay=None, fault=None, content_type="application/json",
            path_regex=False, headers_in=None, meta=None, resp_headers=None):
    req = {"method": method}
    req["urlPathPattern" if path_regex else "urlPath"] = path
    if query:
        req["queryParameters"] = {k: (v if isinstance(v, dict) else {"equalTo": v}) for k, v in query.items()}
    hdrs = {}
    if host:
        hdrs["Host"] = {"matches": re.escape(host) + "(:[0-9]+)?"}
    if headers_in:
        hdrs.update(headers_in)
    if hdrs:
        req["headers"] = hdrs
    if body_patterns:
        req["bodyPatterns"] = body_patterns
    resp = {}
    if fault:
        resp["fault"] = fault
    else:
        resp["status"] = status
        h = {}
        if body is not None:
            h["Content-Type"] = content_type
        if resp_headers:
            h.update(resp_headers)
        if h:
            resp["headers"] = h
        if body is not None:
            resp["body"] = body if isinstance(body, str) else json.dumps(body)
        if delay:
            resp["fixedDelayMilliseconds"] = int(delay)
    m = {"request": req, "response": resp, "priority": priority}
    if scenario:
        m["scenarioName"] = scenario
        if required:
            m["requiredScenarioState"] = required
        if new_state:
            m["newScenarioState"] = new_state
    if meta:
        m["metadata"] = meta
    return m


def json_status(value):
    """Body pattern that matches a JSON body whose status member equals value."""
    return {"matchesJsonPath": {"expression": "$.status", "equalTo": value}}


class WireMock:
    def __init__(self, base):
        self.base = base.rstrip("/")
        self.s = requests.Session()

    def _a(self, path):
        return self.base + "/__admin" + path

    def add(self, mappings):
        if not mappings:
            return
        for start in range(0, len(mappings), 400):
            chunk = mappings[start:start + 400]
            r = self.s.post(self._a("/mappings/import"), json={"mappings": chunk, "importOptions": {"duplicatePolicy": "IGNORE", "deleteAllNotInImport": False}}, timeout=60)
            if r.status_code >= 300:
                raise AssertionError("WireMock %s refused %d mappings: %s %s" % (self.base, len(chunk), r.status_code, r.text[:300]))

    def remove_group(self, key, value):
        expr = {"matchesJsonPath": {"expression": "$.%s" % key, "equalTo": value}}
        r = self.s.post(self._a("/mappings/remove-by-metadata"), json=expr, timeout=60)
        if r.status_code in (404, 405, 501):
            f = self.s.post(self._a("/mappings/find-by-metadata"), json=expr, timeout=60)
            for m in f.json().get("mappings", []):
                self.s.delete(self._a("/mappings/%s" % m["id"]), timeout=20)

    def set_state(self, scenario, state):
        r = self.s.put(self._a("/scenarios/%s/state" % scenario), json={"state": state}, timeout=20)
        if r.status_code >= 300:
            raise AssertionError("cannot set scenario %s to %s: %s %s" % (scenario, state, r.status_code, r.text[:200]))

    def clear_journal(self):
        self.s.delete(self._a("/requests"), timeout=30)

    def find(self, method=None, path_pattern=None):
        crit = {}
        if method:
            crit["method"] = method
        if path_pattern:
            crit["urlPathPattern"] = path_pattern
        r = self.s.post(self._a("/requests/find"), json=crit, timeout=60)
        if r.status_code != 200:
            raise AssertionError("journal read failed on %s: %s %s" % (self.base, r.status_code, r.text[:200]))
        out = [Req(x) for x in r.json().get("requests", [])]
        out.sort(key=lambda q: q.ts)  # the journal lists the newest first (lesson of run 3)
        return out
