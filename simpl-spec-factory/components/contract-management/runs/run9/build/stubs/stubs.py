"""Stateful stubs for the neighbours of decision E6, one path prefix per neighbour.

Every neighbour has GET and DELETE /__calls and POST /__control {mode}. Modes: OK, FAIL_500,
UNAVAILABLE (503), FULL (507), CORRUPTED (500 with a body), TIMEOUT (sleeps 10 s, then answers as OK).
Only the paths of decision E6 answer; anything else gives 404, so a wrong call is visible.
"""

import json
import os
import re
import threading
import time
import uuid
from datetime import datetime, timedelta, timezone
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import parse_qs, unquote, urlsplit

NEIGHBOURS = ["connector", "vc-issuer", "signer", "wallet", "counterparty", "consent", "consent-ui", "participants"]
MODES = {"OK", "FAIL_500", "UNAVAILABLE", "FULL", "CORRUPTED", "TIMEOUT"}
ISSUER_DID = os.environ.get("VC_ISSUER_DID", "did:web:issuer.provider.test")
TIMEOUT_SECONDS = float(os.environ.get("STUB_TIMEOUT_SECONDS", "10"))
MAX_CALLS = 5000

LOCK = threading.Lock()
STATE = {
    "calls": {n: [] for n in NEIGHBOURS},
    "modes": {n: "OK" for n in NEIGHBOURS},
    "credential_status": {},
    "validation_results": {},
    "wallet": [],
    "consent": {},
    "participants": {},
}


def now_iso(delta_days=0):
    return (datetime.now(timezone.utc) + timedelta(days=delta_days)).strftime("%Y-%m-%dT%H:%M:%SZ")


class Handler(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"
    server_version = "stubs"

    def log_message(self, fmt, *args):
        pass

    def do_GET(self):
        self.dispatch("GET")

    def do_POST(self):
        self.dispatch("POST")

    def do_PUT(self):
        self.dispatch("PUT")

    def do_PATCH(self):
        self.dispatch("PATCH")

    def do_DELETE(self):
        self.dispatch("DELETE")

    # helpers -----------------------------------------------------------------------------
    def reply(self, status, body=None):
        data = b"" if body is None else json.dumps(body).encode()
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def read_body(self):
        length = int(self.headers.get("Content-Length") or 0)
        raw = self.rfile.read(length) if length > 0 else b""
        text = raw.decode("utf-8", errors="replace")
        try:
            return text, (json.loads(text) if text else None)
        except ValueError:
            return text, None

    def dispatch(self, method):
        parts = urlsplit(self.path)
        segments = parts.path.split("/", 2)
        if parts.path == "/health":
            return self.reply(200, {"status": "UP"})
        if len(segments) < 2 or segments[1] not in NEIGHBOURS:
            return self.reply(404, {"error": "unknown neighbour"})
        neighbour = segments[1]
        path = "/" + (segments[2] if len(segments) > 2 else "")
        query = {k: v[0] for k, v in parse_qs(parts.query).items()}
        text, body = self.read_body()
        if path == "/__calls":
            return self.calls(method, neighbour)
        if path == "/__control" and method == "POST":
            return self.control(neighbour, body)
        if path.startswith("/__"):
            return self.backdoor(neighbour, path, method, body)
        record = {
            "method": method,
            "path": path,
            "fullPath": parts.path,
            "query": query,
            "headers": {k: v for k, v in self.headers.items()},
            "body": body if body is not None else (text or None),
            "timestamp": now_iso(),
        }
        with LOCK:
            calls = STATE["calls"][neighbour]
            calls.append(record)
            del calls[:-MAX_CALLS]
            mode = STATE["modes"][neighbour]
        if mode == "TIMEOUT":
            time.sleep(TIMEOUT_SECONDS)
        elif mode == "FAIL_500":
            return self.reply(500, {"error": "stub failure"})
        elif mode == "UNAVAILABLE":
            return self.reply(503, {"error": "unavailable"})
        elif mode == "FULL":
            return self.reply(507, {"error": "insufficient storage"})
        elif mode == "CORRUPTED":
            return self.reply(500, {"error": "corrupted", "detail": "storage checksum mismatch"})
        handler = ROUTES.get(neighbour)
        result = handler(method, path, query, body) if handler else None
        if result is None:
            return self.reply(404, {"error": "no such operation on " + neighbour})
        return self.reply(*result)

    def calls(self, method, neighbour):
        with LOCK:
            if method == "DELETE":
                STATE["calls"][neighbour] = []
                return self.reply(204)
            if method == "GET":
                return self.reply(200, list(STATE["calls"][neighbour]))
        return self.reply(405, {"error": "method"})

    def control(self, neighbour, body):
        mode = (body or {}).get("mode") if isinstance(body, dict) else None
        if mode not in MODES:
            return self.reply(400, {"error": "mode must be one of " + ", ".join(sorted(MODES))})
        with LOCK:
            STATE["modes"][neighbour] = mode
        return self.reply(200, {"mode": mode})

    def backdoor(self, neighbour, path, method, body):
        if method != "POST" or not isinstance(body, dict):
            return self.reply(400, {"error": "POST a JSON object"})
        with LOCK:
            if neighbour == "vc-issuer" and path == "/__credentialStatus":
                STATE["credential_status"][body.get("id")] = body.get("status", "ACTIVE")
                return self.reply(200, body)
            if neighbour == "signer" and path == "/__validationResult":
                key = body.get("credentialId") or "*"
                STATE["validation_results"][key] = body.get("result", "VALID")
                return self.reply(200, body)
            if neighbour == "consent" and path == "/__consentAssertions":
                STATE["consent"][body.get("contractNegotiationId")] = {
                    "consentAssertionId": body.get("consentAssertionId"),
                    "status": body.get("status", "ACTIVE"),
                    "contractNegotiationId": body.get("contractNegotiationId"),
                    "type": "CONTRACT",
                }
                return self.reply(200, body)
            if neighbour == "participants" and path == "/__participants":
                STATE["participants"][body.get("id")] = body.get("email")
                return self.reply(200, body)
        return self.reply(404, {"error": "unknown control path"})


# neighbour operations ---------------------------------------------------------------------
def connector(method, path, query, body):
    if method == "POST" and re.fullmatch(r"/signed/[^/]+/(true|false)", path):
        return 200, {"status": "RECEIVED"}
    if method == "POST" and re.fullmatch(r"/notifications/[^/]+", path):
        return 200, {"status": "RECEIVED"}
    return None


def vc_issuer(method, path, query, body):
    if method == "POST" and path == "/credentials":
        subject = (body or {}).get("credentialSubject", {}) if isinstance(body, dict) else {}
        return 201, {
            "@context": ["https://www.w3.org/ns/credentials/v2"],
            "id": "urn:uuid:" + str(uuid.uuid4()),
            "type": ["VerifiableCredential", "UsageContractCredential"],
            "issuer": ISSUER_DID,
            "validFrom": now_iso(),
            "validUntil": now_iso(365),
            "credentialSubject": subject,
        }
    if method == "GET" and path == "/credentials/status":
        cid = query.get("id")
        with LOCK:
            status = STATE["credential_status"].get(cid, "ACTIVE")
        return 200, {"id": cid, "status": status}
    return None


def signer(method, path, query, body):
    if method == "POST" and path == "/signatures":
        if not isinstance(body, dict):
            return 400, {"error": "credential expected"}
        signed = dict(body)
        signed["proof"] = {
            "type": "DataIntegrityProof",
            "cryptosuite": "eddsa-rdfc-2022",
            "created": now_iso(),
            "verificationMethod": str(body.get("issuer")) + "#key-1",
            "proofPurpose": "assertionMethod",
            "proofValue": "z" + uuid.uuid4().hex + uuid.uuid4().hex,
        }
        return 200, signed
    if method == "POST" and path == "/signatures/validation":
        cid = body.get("id") if isinstance(body, dict) else None
        with LOCK:
            results = STATE["validation_results"]
            result = results.get(cid) or results.get("*") or "VALID"
        return 200, {"result": result}
    return None


def wallet(method, path, query, body):
    if path == "/credentials" and method == "POST":
        with LOCK:
            STATE["wallet"].append(body)
        return 201, {"stored": True, "id": (body or {}).get("id") if isinstance(body, dict) else None}
    if path == "/credentials" and method == "GET":
        with LOCK:
            return 200, list(STATE["wallet"])
    return None


def counterparty(method, path, query, body):
    if method == "POST" and re.fullmatch(r"/usageContracts/[^/]+/lifecycleMessages", path):
        return 200, {"status": "APPLIED"}
    return None


def consent(method, path, query, body):
    if method == "GET" and path == "/consentAssertions":
        with LOCK:
            found = STATE["consent"].get(query.get("contractNegotiationId"))
        if found and query.get("type", "CONTRACT") == "CONTRACT":
            return 200, [found]
        return 200, []
    return None


def consent_ui(method, path, query, body):
    if method == "GET" and re.fullmatch(r"/consentAssertions/[^/]+", path):
        return 200, {"page": "consent assertion"}
    return None


def participants(method, path, query, body):
    match = re.fullmatch(r"/participants/([^/]+)", path)
    if method == "GET" and match:
        with LOCK:
            email = STATE["participants"].get(unquote(match.group(1)))
        if email:
            return 200, {"id": unquote(match.group(1)), "email": email}
        return 404, {"error": "participant has no contact email"}
    return None


ROUTES = {
    "connector": connector,
    "vc-issuer": vc_issuer,
    "signer": signer,
    "wallet": wallet,
    "counterparty": counterparty,
    "consent": consent,
    "consent-ui": consent_ui,
    "participants": participants,
}

if __name__ == "__main__":
    server = ThreadingHTTPServer(("0.0.0.0", int(os.environ.get("PORT", "8080"))), Handler)
    server.daemon_threads = True
    server.serve_forever()
