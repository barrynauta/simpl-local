"""WireMock admin helpers: mappings by id, request journal read by filter, never by position."""
import re
import time

import requests

from .util import new_uuid


class WM:
    def __init__(self, base):
        self.base = base.rstrip("/")

    def _u(self, p):
        return self.base + "/__admin" + p

    def add(self, mappings):
        if not mappings:
            return
        for m in mappings:
            m.setdefault("id", new_uuid())
        r = requests.post(self._u("/mappings/import"), json={"mappings": mappings,
                          "importOptions": {"duplicatePolicy": "OVERWRITE", "deleteAllNotInImport": False}},
                          timeout=60)
        if r.status_code >= 300:
            for m in mappings:
                rr = requests.post(self._u("/mappings"), json=m, timeout=30)
                if rr.status_code >= 300:
                    raise AssertionError("cannot add a stub mapping at %s: %s %s" % (self.base, rr.status_code, rr.text[:200]))

    def remove(self, ids):
        for i in ids:
            try:
                requests.delete(self._u("/mappings/" + i), timeout=20)
            except Exception:
                pass

    def remove_by_owner(self, owner):
        try:
            r = requests.post(self._u("/mappings/remove-by-metadata"),
                              json={"matchesJsonPath": {"expression": "$.owner", "equalTo": owner}}, timeout=60)
            return r.status_code < 300
        except Exception:
            return False

    def find(self, url_pattern=None, method=None, headers=None):
        body = {}
        if url_pattern:
            body["urlPattern"] = url_pattern
        if method:
            body["method"] = method
        if headers:
            body["headers"] = headers
        r = requests.post(self._u("/requests/find"), json=body, timeout=60)
        r.raise_for_status()
        out = []
        for it in r.json().get("requests", []):
            e = dict(it.get("request") or it)
            e.setdefault("id", it.get("id"))
            e["loggedDate"] = e.get("loggedDate") or it.get("loggedDate") or 0
            h = {}
            for k, v in (e.get("headers") or {}).items():
                h[k.lower()] = ", ".join(v) if isinstance(v, list) else v
            e["h"] = h
            out.append(e)
        # /requests/find answers oldest first (checked in run 6: the reverse put calls of the same millisecond in the
        # wrong order); keep that order and sort stably by logged date
        out.sort(key=lambda e: e["loggedDate"])
        return out

    def server_now(self):
        """Server-side time in ms, taken from a probe request, to mark the journal."""
        probe = "/__probe/" + new_uuid()
        try:
            requests.get(self.base + probe, timeout=10)
        except Exception:
            pass
        time.sleep(0.01)
        hits = self.find(re.escape(probe))
        if hits:
            return hits[-1]["loggedDate"]
        return int(time.time() * 1000)


def delay_for(ms):
    return {"fixedDelayMilliseconds": ms}
