"""Small client for the WireMock admin API (stubs and agents)."""
import datetime
import time
import requests
from lib import config


class Wire:
    def __init__(self, base):
        self.base = base

    def add(self, mapping, owner):
        mapping.setdefault("metadata", {})["owner"] = owner
        r = requests.post(self.base + "/__admin/mappings", json=mapping, timeout=15)
        assert r.status_code == 201, "stub mapping refused: %s %s" % (r.status_code, r.text[:400])

    def remove(self, owner):
        requests.post(self.base + "/__admin/mappings/remove-by-metadata", timeout=30,
                      json={"matchesJsonPath": {"expression": "$.owner", "equalTo": owner}})

    def events(self, since_ms=0):
        """Served requests logged after since_ms, oldest first, each with its response status."""
        params = {}
        if since_ms:
            params["since"] = datetime.datetime.fromtimestamp(
                (since_ms - 1) / 1000, datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%S.%fZ")
        r = requests.get(self.base + "/__admin/requests", params=params, timeout=60)
        r.raise_for_status()
        out = []
        for e in r.json().get("requests", []):
            req = e.get("request", e)
            if req.get("loggedDate", 0) > since_ms:
                res = e.get("response") or e.get("responseDefinition") or {}
                out.append({"method": req.get("method"), "url": req.get("url", ""),
                            "headers": {k.lower(): v for k, v in req.get("headers", {}).items()},
                            "body": req.get("body", ""), "time": req.get("loggedDate", 0),
                            "status": res.get("status", 0)})
        return sorted(out, key=lambda x: x["time"])

    def mark(self):
        r = requests.get(self.base + "/__admin/requests", params={"limit": 1}, timeout=15)
        r.raise_for_status()
        items = r.json().get("requests", [])
        newest = items[0].get("request", items[0]).get("loggedDate", 0) if items else 0
        # events of this very millisecond belong to the past
        return newest or int(time.time() * 1000) - 60000


stubs = Wire(config.STUBS)
agents = Wire(config.AGENTS)
