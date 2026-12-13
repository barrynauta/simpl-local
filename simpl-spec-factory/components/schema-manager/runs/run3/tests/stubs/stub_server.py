"""Stubs of the neighbours the Schema Manager calls for Provider e-mails (D25, D41).

- Identity Provider Tier 1   GET /participants?page=&pageSize=          (contracts/identityprovider-tier1-v2.yaml)
- Authentication Provider    GET /participants/{id}/identityAttributes  (contracts/authenticationprovider-tier1-v2.yaml)
- Apprise                    POST /notify, POST /notify/{key}           (records recipient, title, body)
- Journal for the tests      GET /__journal/apprise, DELETE /__journal/apprise

Every canned answer is checked against the published contract by validate_stubs.py.
The expected recipients are data.provider@example.org and app.provider@example.org: the
consumer has no Provider attribute, one Provider has no e-mail, one has its attribute disabled.

Run:  python3 stubs/stub_server.py --port 8297
Point the stack at it: IDENTITY_PROVIDER_BASE_URL and AUTHENTICATION_PROVIDER_BASE_URL =
http://host.docker.internal:8297 (plus the contract's base path if the client adds none),
APPRISE_BASE_URL = http://host.docker.internal:8297; tests: APPRISE_JOURNAL_URL =
http://127.0.0.1:8297/__journal/apprise.
"""
import argparse
import json
import pathlib
import threading
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import parse_qs, urlparse

HERE = pathlib.Path(__file__).resolve().parent
PARTICIPANTS = json.loads((HERE / "canned" / "participants.json").read_text())
ATTRIBUTES = json.loads((HERE / "canned" / "identity-attributes.json").read_text())
JOURNAL = []
LOCK = threading.Lock()


def participants_page(page, page_size):
    """Zero-based paging as the contract has it (page default 0, pageSize default 10, max 100)."""
    start = page * page_size
    items = PARTICIPANTS[start:start + page_size]
    last = max((len(PARTICIPANTS) - 1) // page_size, 0)
    body = {"page": page, "pageSize": page_size, "total": len(PARTICIPANTS), "items": items,
            "self": f"/participants?page={page}&pageSize={page_size}",
            "first": f"/participants?page=0&pageSize={page_size}",
            "last": f"/participants?page={last}&pageSize={page_size}"}
    if page > 0:
        body["prev"] = f"/participants?page={page - 1}&pageSize={page_size}"
    if page < last:
        body["next"] = f"/participants?page={page + 1}&pageSize={page_size}"
    return body


class Handler(BaseHTTPRequestHandler):
    def log_message(self, *args):
        pass

    def send_json(self, status, body):
        raw = json.dumps(body).encode()
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(raw)))
        self.end_headers()
        self.wfile.write(raw)

    def do_GET(self):
        url = urlparse(self.path)
        parts = [p for p in url.path.split("/") if p]
        q = parse_qs(url.query)
        if parts and parts[-1] == "participants":
            page = int(q.get("page", ["0"])[0])
            size = min(max(int(q.get("pageSize", ["10"])[0]), 1), 100)
            return self.send_json(200, participants_page(page, size))
        if len(parts) >= 3 and parts[-1] == "identityAttributes" and parts[-3] == "participants":
            pid = parts[-2]
            if pid not in ATTRIBUTES:
                return self.send_json(404, {"type": "about:blank", "title": "Not Found", "status": 404})
            return self.send_json(200, ATTRIBUTES[pid])
        if url.path == "/__journal/apprise":
            with LOCK:
                return self.send_json(200, list(JOURNAL))
        return self.send_json(404, {"type": "about:blank", "title": "Not Found", "status": 404})

    def do_POST(self):
        url = urlparse(self.path)
        length = int(self.headers.get("Content-Length") or 0)
        raw = self.rfile.read(length) if length else b""
        if url.path.startswith("/notify"):
            try:
                body = json.loads(raw.decode() or "{}")
            except ValueError:
                body = {k: v[0] for k, v in parse_qs(raw.decode()).items()}
            record = {"recipient": body.get("urls") or body.get("to") or body.get("recipient"),
                      "title": body.get("title"), "body": body.get("body"), "path": url.path}
            with LOCK:
                JOURNAL.append(record)
            return self.send_json(200, {"success": True})
        return self.send_json(404, {"type": "about:blank", "title": "Not Found", "status": 404})

    def do_DELETE(self):
        if urlparse(self.path).path == "/__journal/apprise":
            with LOCK:
                JOURNAL.clear()
            self.send_response(204)
            self.end_headers()
            return
        self.send_json(404, {"type": "about:blank", "title": "Not Found", "status": 404})


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--port", type=int, default=8297)
    args = ap.parse_args()
    server = ThreadingHTTPServer(("0.0.0.0", args.port), Handler)
    print(f"stubs listening on {args.port}")
    server.serve_forever()


if __name__ == "__main__":
    main()
