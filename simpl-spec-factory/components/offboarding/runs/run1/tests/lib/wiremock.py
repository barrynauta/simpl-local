"""WireMock admin client: per-scenario mappings and the request journal (decisions D103, E102, E103).

The journal is read by filter (path, host, time), never by position (lesson of Onboarding run 2).
"""
import datetime as dt
import time
import uuid

import requests


class WireMock:
    def __init__(self, base_url, name):
        self.base = base_url.rstrip("/")
        self.name = name
        self.created = []

    # ---- mappings -------------------------------------------------------------------------------------------
    def add(self, mapping):
        mapping = dict(mapping)
        mapping.setdefault("priority", 1)
        mapping.setdefault("persistent", False)
        resp = requests.post(self.base + "/__admin/mappings", json=mapping, timeout=15)
        if resp.status_code not in (200, 201):
            raise AssertionError(f"{self.name}: mapping refused {resp.status_code}: {resp.text[:400]}")
        mid = resp.json().get("id")
        self.created.append(mid)
        return mid

    def remove(self, mid):
        try:
            requests.delete(self.base + "/__admin/mappings/" + mid, timeout=15)
        except requests.RequestException:
            pass
        if mid in self.created:
            self.created.remove(mid)

    def remove_all_created(self):
        for mid in list(self.created):
            self.remove(mid)

    def mappings(self):
        resp = requests.get(self.base + "/__admin/mappings", params={"limit": 5000}, timeout=30)
        resp.raise_for_status()
        return resp.json().get("mappings", [])

    def get(self, path, **kw):
        return requests.get(self.base + path, timeout=15, **kw)

    # ---- journal --------------------------------------------------------------------------------------------
    def clock_offset(self):
        """Seconds the container clock runs ahead of this host (SR-41). Measured once with a probe request whose
        journal time is compared with the host time halfway through the call."""
        if getattr(self, "_offset", None) is None:
            self._offset = 0.0
            try:
                probe = "/__clock-probe-" + uuid.uuid4().hex
                t0 = time.time()
                requests.get(self.base + probe, timeout=10)
                t1 = time.time()
                resp = requests.get(self.base + "/__admin/requests", params={"limit": 50}, timeout=10)
                for ev in resp.json().get("requests", []):
                    req = ev.get("request", ev)
                    if req.get("url", "").startswith(probe) and req.get("loggedDate"):
                        self._offset = req["loggedDate"] / 1000.0 - (t0 + t1) / 2
                        break
            except Exception:  # noqa: BLE001
                self._offset = 0.0
        return self._offset

    def requests_since(self, since_epoch):
        """All requests logged since the given host time (seconds), oldest first. Journal times are moved to
        the host clock with clock_offset(), so they compare with time.time() on this host."""
        off = self.clock_offset()
        since = dt.datetime.fromtimestamp(since_epoch + off - 1, tz=dt.timezone.utc).strftime("%Y-%m-%dT%H:%M:%S.000Z")
        resp = requests.get(self.base + "/__admin/requests", params={"since": since, "limit": 10000}, timeout=30)
        resp.raise_for_status()
        events = resp.json().get("requests", [])
        out = []
        for ev in reversed(events):  # the journal lists the newest first
            req = ev.get("request", ev)
            logged = req.get("loggedDate")
            if logged is None:
                continue
            if logged / 1000.0 - off < since_epoch - 0.5:
                continue
            call = Call(req, ev.get("response") or ev.get("responseDefinition") or {})
            call.logged -= off
            out.append(call)
        out.sort(key=lambda c: c.logged)  # stable: keeps journal order for equal milliseconds
        return out


class Call:
    def __init__(self, req, resp):
        self.method = req.get("method")
        self.url = req.get("url", "")
        self.path = self.url.split("?", 1)[0]
        self.query = _query(self.url)
        self.logged = req.get("loggedDate", 0) / 1000.0
        self.body = req.get("body") or ""
        self.headers = {k.lower(): (v if isinstance(v, str) else ", ".join(v) if isinstance(v, list) else str(v))
                        for k, v in (req.get("headers") or {}).items()}
        self.status = (resp or {}).get("status")

    def header(self, name):
        return self.headers.get(name.lower())

    @property
    def host(self):
        return (self.header("host") or "").split(":")[0]

    def json(self):
        import json
        try:
            return json.loads(self.body)
        except ValueError:
            return None

    def bearer(self):
        auth = self.header("authorization") or ""
        return auth[7:].strip() if auth.lower().startswith("bearer ") else None

    def __repr__(self):
        return f"<{self.method} {self.url} @{self.logged:.3f}>"


def _query(url):
    from urllib.parse import parse_qs, urlsplit
    return {k: v for k, v in parse_qs(urlsplit(url).query).items()}


def wait_until(predicate, timeout, interval=0.5):
    end = time.time() + timeout
    while True:
        value = predicate()
        if value:
            return value
        if time.time() > end:
            return value
        time.sleep(interval)
