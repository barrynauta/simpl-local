"""Stateful fakes of DOME (TMF620 stub contract) and of the Schema Manager (delta contract).

The stack's WireMock stubs are told (admin API, priority 1) to proxy every call to these
fakes. So the suite owns the neighbour state, the fault injection and the request journal
without depending on how the stack built its stubs. after_all removes the mappings.
"""
import base64
import copy
import itertools
import json
import socket
import threading
import time
import uuid
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import parse_qs, urlparse

import requests

import config

SEED = json.loads((Path(__file__).parent.parent / "fixtures" / "seed-offerings.json").read_text())
MAPPING_ID = "7d0f6a52-1111-4c4e-9f0a-5e5e5e5e0001"
FAULT_ID = "7d0f6a52-1111-4c4e-9f0a-5e5e5e5e0002"


class Fault:
    """One rule. op: search, lookup, create, change, retire, token, write (create, change, retire)."""

    def __init__(self, op, status=None, delay=0, times=None, sid=None, body=None,
                 hang_after_store=False, raw=None, when=None, reason="stub fault"):
        self.op, self.status, self.delay, self.times, self.sid = op, status, delay, times, sid
        self.body, self.hang_after_store, self.raw, self.when = body, hang_after_store, raw, when
        self.reason = reason
        self.used = 0

    def matches(self, op, sid):
        if self.times is not None and self.used >= self.times:
            return False
        ops = {"write": ("create", "change", "retire")}.get(self.op, (self.op,))
        if op not in ops:
            return False
        if self.sid is not None and sid != self.sid:
            return False
        return self.when is None or self.when()


class Journal(list):
    def __init__(self):
        super().__init__()
        self._seq = itertools.count(1)

    def mark(self):
        return self[-1]["seq"] if self else 0

    def since(self, mark, op=None, sid=None):
        ops = None if op is None else ((op,) if isinstance(op, str) else tuple(op))
        return [e for e in list(self) if e["seq"] > mark
                and (ops is None or e["op"] in ops) and (sid is None or e["sid"] == sid)]


class FakeDome:
    def __init__(self):
        self.lock = threading.RLock()
        self.offerings = {}
        self.seeded = set()
        self.stash = {}             # records the Bridge created, hidden by only()
        self.journal = Journal()
        self.faults = []
        self.tokens = {}            # bearer token -> clientId
        self.refused = set()        # clientIds the token endpoint refuses
        self.refuse_all = False
        self._ids = itertools.count(1)
        self.reset_catalogue()

    def reset_catalogue(self, items=None):
        """Removes seeded records and loads new ones. Records the Bridge created stay."""
        with self.lock:
            self.offerings.update(self.stash)
            self.stash = {}
            for i in list(self.seeded):
                self.offerings.pop(i, None)
            self.seeded = set()
            for n, item in enumerate(copy.deepcopy(SEED if items is None else items)):
                key = item.get("id") or f"no-id-{n}"
                self.offerings[key] = item
                self.seeded.add(key)

    def only(self, items):
        """DOME holds exactly these offerings (records the Bridge created go too)."""
        with self.lock:
            self.reset_catalogue(items)
            self.stash = {k: v for k, v in self.offerings.items() if k not in self.seeded}
            for k in self.stash:
                del self.offerings[k]

    def reset_scenario(self):
        with self.lock:
            self.faults = []
            self.refused = set()
            self.refuse_all = False
            self.reset_catalogue()

    def add(self, op, **kw):
        fault = Fault(op, **kw)
        with self.lock:
            self.faults.append(fault)
        return fault

    def take(self, op, sid):
        with self.lock:
            for f in self.faults:
                if f.matches(op, sid):
                    f.used += 1
                    return f
        return None

    def sid_of(self, record):
        ref = (record or {}).get(config.EXT_REF) or ""
        return ref.split(":", 1)[1] if ":" in ref else None

    def for_sid(self, sid):
        with self.lock:
            return [copy.deepcopy(o) for o in self.offerings.values() if self.sid_of(o) == sid]

    def live(self, sid):
        return [o for o in self.for_sid(sid) if (o.get("lifecycleStatus") or "").lower() != "retired"]

    # -- HTTP ----------------------------------------------------------------
    def handle(self, method, path, query, headers, raw):
        if path.rstrip("/").endswith("token") and method == "POST":
            return self.token(headers, raw, path, query)
        parts = [p for p in path.split("/") if p]
        if "productOffering" not in parts:
            return 404, {}, {"code": "404", "reason": "unknown path"}
        after = parts[parts.index("productOffering") + 1:]
        offering_id = after[0] if after else None
        body = json.loads(raw) if raw else None
        if method == "GET" and offering_id is None:
            op = "lookup" if config.EXT_REF in query else "search"
        elif method == "GET":
            op = "read"
        elif method == "POST":
            op = "create"
        elif method == "PATCH":
            op = "retire" if str((body or {}).get("lifecycleStatus", "")).lower() == "retired" else "change"
        else:
            op = method.lower()
        sid = None
        if op == "create":
            sid = self.sid_of(body)
        elif op == "lookup":
            sid = self.sid_of({config.EXT_REF: query[config.EXT_REF][0]})
        elif offering_id:
            sid = self.sid_of(self.offerings.get(offering_id))
        fault = self.take(op, sid)
        entry = self.record(op, method, path, query, headers, body, sid, offering_id)
        try:
            return self.answer(op, entry, fault, offering_id, query, headers, body)
        finally:
            entry["done"] = time.time()

    def record(self, op, method, path, query, headers, body, sid, offering_id):
        with self.lock:
            entry = {"seq": next(self.journal._seq), "time": time.time(), "done": None, "op": op,
                     "method": method, "path": path, "query": query, "headers": headers,
                     "body": body, "sid": sid, "id": offering_id, "client": self.client_of(headers)}
            self.journal.append(entry)
            return entry

    def client_of(self, headers):
        auth = headers.get("authorization", "")
        if auth.lower().startswith("bearer "):
            return self.tokens.get(auth[7:].strip())
        return None

    def answer(self, op, entry, fault, offering_id, query, headers, body):
        if fault:
            if fault.hang_after_store:
                if op == "create":
                    self.store(body)
                time.sleep(fault.delay or 8)
                return 504, {}, {"code": "504", "reason": "late answer"}
            if fault.delay:
                time.sleep(fault.delay)
            if fault.raw is not None:
                return fault.status or 200, {}, fault.raw
            if fault.status:
                return fault.status, {}, fault.body or {"code": str(fault.status), "reason": fault.reason}
        if op in ("create", "change", "retire"):
            auth = headers.get("authorization", "")
            if not auth.lower().startswith("bearer ") or self.client_of(headers) is None:
                return 401, {}, {"code": "401", "reason": "unknown bearer token"}
        with self.lock:
            if op in ("search", "lookup"):
                return self.listing(query)
            if op == "create":
                if not body or not body.get("name"):
                    return 400, {}, {"code": "400", "reason": "name is required"}
                stored = self.store(body)
                entry["id"] = stored["id"]
                return 201, {}, stored
            record = self.offerings.get(offering_id)
            if record is None:
                return 404, {}, {"code": "404", "reason": "unknown productOffering"}
            if op == "read":
                return 200, {}, record
            record.update(body or {})
            record["lastUpdate"] = now()
            return 200, {}, record

    def store(self, body):
        with self.lock:
            oid = f"po-t{next(self._ids)}-{uuid.uuid4().hex[:6]}"
            record = dict(body, id=oid, lastUpdate=now(),
                          href=f"https://dome.example/tmf-api/productCatalogManagement/v4/productOffering/{oid}")
            record.setdefault("lifecycleStatus", "Active")
            self.offerings[oid] = record
            return record

    def listing(self, query):
        items = list(self.offerings.values())
        one = lambda k: query.get(k, [None])[0]

        def values(item, attr):
            if attr == "category.name":
                return [c.get("name") for c in item.get("category") or []]
            if attr == "productSpecification.name":
                return [(item.get("productSpecification") or {}).get("name")]
            return [item.get(attr)]

        text = one("q")
        if text is not None:
            fields = [f for v in query.get("qFields", []) for f in v.split(",")] or config.QUICK_DEFAULT
            items = [i for i in items
                     if any(text.lower() in str(v).lower() for f in fields for v in values(i, f) if v)]
        for attr in ("name", "description", "category.name", "productSpecification.name", config.EXT_REF):
            if attr in query:
                items = [i for i in items if one(attr) in values(i, attr)]
        total = len(items)
        offset = int(one("offset") or 0)
        limit = int(one("limit") or 1000)
        page = items[offset:offset + limit]
        return 200, {"X-Total-Count": str(total), "X-Result-Count": str(len(page))}, page

    def token(self, headers, raw, path, query):
        client = secret = None
        auth = headers.get("authorization", "")
        if auth.lower().startswith("basic "):
            client, _, secret = base64.b64decode(auth[6:]).decode("utf-8", "replace").partition(":")
        form = parse_qs(raw.decode("utf-8", "replace")) if raw else {}
        fault = self.take("token", None)
        entry = self.record("token", "POST", path, query, headers, {k: v[0] for k, v in form.items()}, None, None)
        entry["client"] = client
        if fault:
            if fault.delay:
                time.sleep(fault.delay)
            if fault.status:
                return fault.status, {}, {"error": "stub fault"}
        if form.get("grant_type", [""])[0] != "client_credentials":
            return 400, {}, {"error": "unsupported_grant_type"}
        if not client or self.refuse_all or client in self.refused or (secret or "").startswith("wrong"):
            return 401, {}, {"error": "invalid_client"}
        token = f"tok-{uuid.uuid4().hex}"
        with self.lock:
            self.tokens[token] = client
        return 200, {}, {"access_token": token, "token_type": "Bearer", "expires_in": 300}


class FakeSchemaManager:
    def __init__(self):
        self.lock = threading.RLock()
        self.schemas = {}
        self.override = {}
        self.fail = False
        self.journal = Journal()

    def reset_scenario(self):
        with self.lock:
            self.fail = False
            self.override = {}

    def handle(self, method, path, query, headers, raw):
        body = json.loads(raw) if raw else None
        kind = query.get("type", [None])[0] or (body or {}).get("type")
        with self.lock:
            self.journal.append({"seq": next(self.journal._seq), "time": time.time(), "op": method,
                                 "sid": None, "type": kind, "headers": headers, "body": body,
                                 "path": path})
            if not headers.get("authorization"):
                return 401, {}, problem(401, "unauthorized")
            if not path.rstrip("/").endswith("/schemas"):
                return 404, {}, problem(404, "notFound")
            if self.fail:
                if method == "GET":
                    return 404, {}, problem(404, "notFound")
                return 500, {}, problem(500, "internalError")
            if method == "POST":
                self.schemas[kind] = body
                return 200, {}, self.override.get(kind, body)
            found = self.override.get(kind) or self.schemas.get(kind)
            if found is None:
                return 404, {}, problem(404, "notFound")
            return 200, {}, found


def problem(status, name):
    return {"type": f"urn:problem-type:simpl:schemaManager:{name}", "title": name, "status": status}


def now():
    return time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime())


def serve(fake, port):
    class Handler(BaseHTTPRequestHandler):
        protocol_version = "HTTP/1.1"

        def log_message(self, *args):
            pass

        def run(self):
            parsed = urlparse(self.path)
            length = int(self.headers.get("content-length") or 0)
            if length:
                raw = self.rfile.read(length)
            elif "chunked" in (self.headers.get("transfer-encoding") or "").lower():
                raw = b""
                while True:
                    size = int(self.rfile.readline().strip() or b"0", 16)
                    if size == 0:
                        self.rfile.readline()
                        break
                    raw += self.rfile.read(size)
                    self.rfile.readline()
            else:
                raw = b""
            headers = {k.lower(): v for k, v in self.headers.items()}
            try:
                status, extra, body = fake.handle(self.command, parsed.path,
                                                  parse_qs(parsed.query, keep_blank_values=True), headers, raw)
            except Exception as exc:  # a fault of the fake must be visible
                print(f"FAKE ERROR on port {port}: {exc!r}")
                status, extra, body = 599, {}, {"code": "599", "reason": "fake failed"}
            data = body if isinstance(body, bytes) else json.dumps(body).encode()
            try:
                self.send_response(status)
                for k, v in extra.items():
                    self.send_header(k, v)
                self.send_header("Content-Type", "application/json")
                self.send_header("Content-Length", str(len(data)))
                self.end_headers()
                self.wfile.write(data)
            except (BrokenPipeError, ConnectionResetError, socket.timeout):
                pass

        do_GET = do_POST = do_PATCH = do_PUT = do_DELETE = run

    server = ThreadingHTTPServer((config.FAKE_BIND, port), Handler)
    server.daemon_threads = True
    threading.Thread(target=server.serve_forever, daemon=True).start()
    return server


class WireMock:
    def __init__(self, url, port):
        self.url, self.port = url, port

    def install(self):
        mapping = {"id": MAPPING_ID, "priority": 1,
                   "request": {"method": "ANY", "urlPattern": ".*"},
                   "response": {"proxyBaseUrl": f"http://{config.FAKE_HOST}:{self.port}"}}
        if requests.get(f"{self.url}/__admin/mappings/{MAPPING_ID}", timeout=10).status_code == 200:
            return
        r = requests.post(f"{self.url}/__admin/mappings", json=mapping, timeout=10)
        assert r.status_code == 201, f"cannot install the proxy mapping on {self.url}: {r.status_code} {r.text}"

    def reset_connections(self, pattern=".*productOffering.*"):
        """Every matching call ends with a connection reset (a connection error for the Bridge)."""
        mapping = {"id": FAULT_ID, "priority": 1,
                   "request": {"method": "ANY", "urlPattern": pattern},
                   "response": {"fault": "CONNECTION_RESET_BY_PEER"}}
        r = requests.post(f"{self.url}/__admin/mappings", json=mapping, timeout=10)
        assert r.status_code == 201, r.text

    def count(self, pattern=".*productOffering.*"):
        r = requests.post(f"{self.url}/__admin/requests/count",
                          json={"method": "ANY", "urlPattern": pattern}, timeout=10)
        return r.json()["count"]

    def remove_fault(self):
        requests.delete(f"{self.url}/__admin/mappings/{FAULT_ID}", timeout=10)

    def remove(self):
        self.remove_fault()
        requests.delete(f"{self.url}/__admin/mappings/{MAPPING_ID}", timeout=10)
