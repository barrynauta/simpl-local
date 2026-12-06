"""WireMock admin client and journal reading. Journals are read by filter, never by position."""
import json, re, time, uuid
import requests
from . import config

class Wire:
    def __init__(self, base):
        self.base = base

    def add(self, mapping):
        r = requests.post(self.base + "/__admin/mappings", json=mapping, timeout=20)
        if r.status_code not in (200, 201):
            raise RuntimeError(f"WireMock {self.base} refused a mapping ({r.status_code}): {r.text[:300]}\n{json.dumps(mapping)[:400]}")
        return r.json().get("id")

    def add_many(self, mappings):
        for i in range(0, len(mappings), 400):
            r = requests.post(self.base + "/__admin/mappings/import",
                              json={"mappings": mappings[i:i + 400], "importOptions": {"duplicatePolicy": "OVERWRITE", "deleteAllNotInImport": False}},
                              timeout=60)
            if r.status_code not in (200, 201):
                raise RuntimeError(f"WireMock {self.base} refused an import ({r.status_code}): {r.text[:300]}")

    def remove_owner(self, owner):
        requests.post(self.base + "/__admin/mappings/remove-by-metadata",
                      json={"matchesJsonPath": {"expression": "$.owner", "equalTo": owner}}, timeout=20)

    def find(self, pattern):
        """pattern: a WireMock request pattern. Returns normalised entries, oldest first."""
        r = requests.post(self.base + "/__admin/requests/find", json=pattern, timeout=30)
        r.raise_for_status()
        out = []
        for e in r.json().get("requests", []):
            out.append(normalise(e))
        out.reverse()
        out.sort(key=lambda x: x["ts"])
        return out

    def count(self, pattern):
        r = requests.post(self.base + "/__admin/requests/count", json=pattern, timeout=30)
        r.raise_for_status()
        return r.json().get("count", 0)

def normalise(e):
    hdr = {}
    for k, v in (e.get("headers") or {}).items():
        hdr[k.lower()] = v if not isinstance(v, list) else (v[0] if len(v) == 1 else v)
    body = e.get("body")
    parsed = body
    if isinstance(body, str):
        try:
            parsed = json.loads(body)
        except Exception:
            parsed = body
    url = e.get("url", "")
    path, _, query = url.partition("?")
    q = {}
    for part in query.split("&") if query else []:
        k, _, v = part.partition("=")
        q[k] = v
    return {"ts": e.get("loggedDate", 0), "method": e.get("method"), "url": url, "path": path, "query": q,
            "headers": hdr, "body": parsed}

stubs = Wire(config.STUBS_URL)
agents = Wire(config.AGENTS_ADMIN_URL)

def agent_credential_id(host, _cache={}):
    if host not in _cache:
        r = requests.get(f"{config.AGENTS_ADMIN_URL}/test-fixtures/agent-credential-id/{host}", timeout=20)
        r.raise_for_status()
        _cache[host] = r.text.strip()
    return _cache[host]
