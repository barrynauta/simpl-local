"""WireMock admin client: mappings per scenario, journal read by filter, journal marks.

Lessons carried over (build.yaml): the journal lists the newest request first, so every read is sorted by
loggedDate; POST /__admin/requests/find returns request objects without a 'request' wrapper while
GET /__admin/requests wraps them, so both are accepted; a mark is the loggedDate of a probe request,
never a host clock with a slack window.
"""
import json
import time
import uuid

import requests

PROBE_HEADER = "X-Test-Probe"


class WireMock:
    def __init__(self, base, name):
        self.base = base.rstrip("/")
        self.name = name

    # mappings -----------------------------------------------------------------------------------------
    def add(self, mappings):
        """Import mappings (each gets an id when it has none); returns the ids."""
        if not mappings:
            return []
        for m in mappings:
            m.setdefault("id", str(uuid.uuid4()))
            m.setdefault("persistent", False)
        resp = requests.post(f"{self.base}/__admin/mappings/import",
                             json={"mappings": mappings,
                                   "importOptions": {"duplicatePolicy": "OVERWRITE",
                                                     "deleteAllNotInImport": False}},
                             timeout=60)
        if resp.status_code >= 300:
            raise AssertionError(f"{self.name}: mapping import answered {resp.status_code}: {resp.text[:500]}")
        return [m["id"] for m in mappings]

    def delete(self, ids):
        for mid in ids:
            try:
                requests.delete(f"{self.base}/__admin/mappings/{mid}", timeout=10)
            except requests.RequestException:
                pass

    def reachable(self):
        try:
            return requests.get(f"{self.base}/__admin/mappings?limit=1", timeout=5).status_code == 200
        except requests.RequestException:
            return False

    # journal ------------------------------------------------------------------------------------------
    @staticmethod
    def _norm(items):
        out = []
        for it in items:
            req = it.get("request", it) if isinstance(it, dict) else it
            if "loggedDate" not in req and isinstance(it, dict) and "loggedDate" in it:
                req = dict(req, loggedDate=it["loggedDate"])
            out.append(req)
        return out

    def find(self, pattern):
        resp = requests.post(f"{self.base}/__admin/requests/find", json=pattern, timeout=30)
        if resp.status_code != 200:
            raise AssertionError(f"{self.name}: journal find {json.dumps(pattern)} answered "
                                 f"{resp.status_code}: {resp.text[:300]}")
        reqs = self._norm(resp.json().get("requests", []))
        reqs = [r for r in reqs if not _is_probe(r)]
        reqs.sort(key=lambda r: (r.get("loggedDate") or 0))
        return reqs

    def mark(self):
        """loggedDate (ms) of a fresh probe request; requests after it have a larger loggedDate."""
        probe = f"/__journal-mark/{uuid.uuid4()}"
        try:
            requests.get(f"{self.base}{probe}", headers={PROBE_HEADER: "mark"}, timeout=10)
        except requests.RequestException as exc:
            raise AssertionError(f"{self.name}: cannot reach {self.base} to mark the journal: {exc}")
        for _ in range(20):
            resp = requests.post(f"{self.base}/__admin/requests/find",
                                 json={"method": "GET", "url": probe}, timeout=10)
            found = self._norm(resp.json().get("requests", [])) if resp.status_code == 200 else []
            if found:
                return int(found[0].get("loggedDate") or 0)
            time.sleep(0.1)
        raise AssertionError(f"{self.name}: probe {probe} not found in the journal")


def _is_probe(req):
    for k in (req.get("headers") or {}):
        if k.lower() == PROBE_HEADER.lower():
            return True
    return False


def header(req, name):
    for k, v in (req.get("headers") or {}).items():
        if k.lower() == name.lower():
            if isinstance(v, list):
                return v[0] if v else None
            if isinstance(v, dict) and "values" in v:
                return v["values"][0] if v["values"] else None
            return v
    return None


def body_json(req):
    raw = req.get("body")
    if raw is None and req.get("bodyAsBase64"):
        import base64
        raw = base64.b64decode(req["bodyAsBase64"]).decode("utf-8", "replace")
    if not raw:
        return None
    try:
        return json.loads(raw)
    except ValueError:
        return None


def path_of(req):
    url = req.get("url") or ""
    return url.split("?", 1)[0]


def query_of(req):
    from urllib.parse import parse_qs, urlsplit
    q = req.get("queryParams")
    if isinstance(q, dict) and q:
        return {k: (v.get("values") if isinstance(v, dict) else v) for k, v in q.items()}
    return {k: v for k, v in parse_qs(urlsplit(req.get("url") or "").query).items()}
