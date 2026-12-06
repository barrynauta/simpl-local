"""WireMock admin client (stubs and agents)."""
import requests

from . import config


class WM:
    def __init__(self, admin_base):
        self.base = admin_base.rstrip("/") + "/__admin"
        self.s = requests.Session()

    def import_mappings(self, mappings):
        for i in range(0, len(mappings), 400):
            chunk = mappings[i:i + 400]
            r = self.s.post(self.base + "/mappings/import", json={"mappings": chunk,
                            "importOptions": {"duplicatePolicy": "OVERWRITE", "deleteAllNotInImport": False}}, timeout=60)
            if r.status_code not in (200, 201):
                raise AssertionError("WireMock import failed: %s %s" % (r.status_code, r.text[:300]))

    def remove_by_metadata(self, rid):
        self.s.post(self.base + "/mappings/remove-by-metadata",
                    json={"matchesJsonPath": {"expression": "$.rid", "equalTo": rid}}, timeout=60)

    def find(self, criteria):
        r = self.s.post(self.base + "/requests/find", json=criteria, timeout=60)
        if r.status_code != 200:
            raise AssertionError("WireMock find failed: %s %s" % (r.status_code, r.text[:200]))
        # newest first in WireMock: return oldest first
        return list(reversed(r.json().get("requests", [])))

    def count(self, criteria):
        r = self.s.post(self.base + "/requests/count", json=criteria, timeout=60)
        return r.json().get("count", 0)

    def scenarios(self):
        r = self.s.get(self.base + "/scenarios", timeout=60)
        return {s["name"]: s.get("state") for s in r.json().get("scenarios", [])}


_stubs = None
_agents = None


def stubs():
    global _stubs
    if _stubs is None:
        _stubs = WM(config.STUBS_URL)
    return _stubs


def agents():
    global _agents
    if _agents is None:
        _agents = WM(config.AGENTS_ADMIN_URL)
    return _agents


def header(req, name):
    for k, v in (req.get("headers") or {}).items():
        if k.lower() == name.lower():
            return v[0] if isinstance(v, list) else v
    return None
