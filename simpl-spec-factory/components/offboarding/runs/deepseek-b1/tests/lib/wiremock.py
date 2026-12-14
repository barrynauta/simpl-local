"""Thin client for the WireMock admin API of the 'stubs' and 'agents' servers."""
import datetime
import json
import time
import uuid
from urllib.parse import parse_qs, urlsplit

import requests


class WireMock:
    def __init__(self, base):
        self.base = base
        self.http = requests.Session()
        self.delay_ms = 0  # added to every mapping without a delay of its own (load test, Q101)

    def add(self, request, response, owner, priority=3, scenario=None, state=None, new_state=None):
        if self.delay_ms and "fixedDelayMilliseconds" not in response:
            response = {**response, "fixedDelayMilliseconds": self.delay_ms}
        mapping = {"request": request, "response": response, "priority": priority,
                   "metadata": {"owner": owner}}
        if scenario:
            mapping["scenarioName"] = scenario
            if state:
                mapping["requiredScenarioState"] = state
            if new_state:
                mapping["newScenarioState"] = new_state
        r = self.http.post(self.base + "/__admin/mappings", json=mapping, timeout=20)
        assert r.status_code in (200, 201), f"stub mapping refused by {self.base}: {r.status_code} {r.text[:500]}"

    def remove_owner(self, owner):
        r = self.http.post(self.base + "/__admin/mappings/remove-by-metadata",
                           json={"matchesJsonPath": {"expression": "$.owner", "equalTo": owner}}, timeout=20)
        assert r.status_code == 200, f"remove stub mappings at {self.base}: {r.status_code} {r.text[:300]}"

    def mark(self):
        """A point in this server's journal, taken from its own clock through a probe request."""
        probe = "/__suite-mark/" + str(uuid.uuid4())
        self.http.get(self.base + probe, timeout=20)
        for _ in range(20):
            r = self.http.post(self.base + "/__admin/requests/find",
                               json={"method": "ANY", "urlPath": probe}, timeout=20)
            found = r.json().get("requests", []) if r.status_code == 200 else []
            if found:
                item = found[0].get("request", found[0])
                time.sleep(0.01)
                return int(item["loggedDate"])
            time.sleep(0.05)
        raise AssertionError(f"mark probe not found in the journal of {self.base}")

    def events(self, since_ms):
        """Journal entries logged after the mark, oldest first."""
        stamp = datetime.datetime.fromtimestamp(since_ms / 1000, datetime.timezone.utc)
        iso = stamp.strftime("%Y-%m-%dT%H:%M:%S.") + f"{stamp.microsecond // 1000:03d}Z"
        r = self.http.get(self.base + "/__admin/requests", params={"since": iso}, timeout=60)
        assert r.status_code == 200, f"journal of {self.base}: {r.status_code}"
        out = []
        for entry in r.json().get("requests", []):
            req = entry.get("request", entry)
            ts = int(req.get("loggedDate", 0))
            if ts <= since_ms or req.get("url", "").startswith("/__suite-mark/"):
                continue
            parts = urlsplit(req.get("url", ""))
            body = req.get("body") or ""
            try:
                parsed = json.loads(body) if body else None
            except ValueError:
                parsed = None
            out.append({
                "method": req.get("method"), "path": parts.path, "query": parse_qs(parts.query),
                "headers": {k.lower(): v for k, v in (req.get("headers") or {}).items()},
                "body": body, "json": parsed, "ts": ts,
                "status": (entry.get("responseDefinition") or entry.get("response") or {}).get("status"),
            })
        return sorted(out, key=lambda e: e["ts"])


def json_response(body, status=200, delay_ms=0, problem=False):
    res = {"status": status,
           "headers": {"Content-Type": "application/problem+json" if problem else "application/json"},
           "body": json.dumps(body)}
    if delay_ms:
        res["fixedDelayMilliseconds"] = delay_ms
    return res
