"""Stateful stubs for the neighbours of the Contract Manager (decision E6).

One service; each neighbour lives under its own path prefix and has its own GET and DELETE /__calls and
POST /__control {mode: OK, FAIL_500, UNAVAILABLE, FULL, CORRUPTED, TIMEOUT}. Only the paths of E6 answer;
any other path or method answers 404, so a wrong call is visible.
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

PREFIXES = ["connector", "vc-issuer", "signer", "wallet", "counterparty", "consent", "consent-ui", "participants"]
MODES = {"OK", "FAIL_500", "UNAVAILABLE", "FULL", "CORRUPTED", "TIMEOUT"}
TIMEOUT_SECONDS = float(os.environ.get("STUB_TIMEOUT_SECONDS", "10"))
ISSUER = os.environ.get("VC_ISSUER_DID", "did:web:issuer.provider.test")
MAX_CALLS = 5000

LOCK = threading.Lock()
STATE = {p: {"mode": "OK", "calls": []} for p in PREFIXES}
CREDENTIAL_STATUS = {}
VALIDATION_RESULT = {}
WALLET = []
CONSENT = {}
PARTICIPANTS = {}
ISSUER_DID = {"value": ISSUER}


def now():
    return datetime.now(timezone.utc)


def iso(moment):
    return moment.strftime("%Y-%m-%dT%H:%M:%SZ")


class Handler(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"
    server_version = "stubs"

    def log_message(self, fmt, *args):
        return

    def do_GET(self):
        self.route("GET")

    def do_POST(self):
        self.route("POST")

    def do_PUT(self):
        self.route("PUT")

    def do_PATCH(self):
        self.route("PATCH")

    def do_DELETE(self):
        self.route("DELETE")

    def send_json(self, status, body):
        data = json.dumps(body).encode() if body is not None else b""
        self.send_response(status)
        if body is not None:
            self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def read_body(self):
        length = int(self.headers.get("Content-Length") or 0)
        raw = self.rfile.read(length) if length else b""
        if not raw:
            return None
        try:
            return json.loads(raw)
        except ValueError:
            return raw.decode("utf-8", "replace")

    def route(self, method):
        parts = urlsplit(self.path)
        body = self.read_body()
        if parts.path == "/health":
            return self.send_json(200, {"status": "UP"})
        match = re.match(r"^/([a-z-]+)(/.*)?$", parts.path)
        if not match or match.group(1) not in STATE:
            return self.send_json(404, {"error": "unknown stub"})
        prefix, rest = match.group(1), unquote(match.group(2) or "/")
        query = {k: v[0] for k, v in parse_qs(parts.query).items()}
        if rest == "/__calls":
            return self.calls(prefix, method)
        if rest == "/__control" and method == "POST":
            return self.control(prefix, body)
        if rest.startswith("/__"):
            return self.send_json(*setup(prefix, rest, method, body))
        handler = ROUTES.get(prefix)
        found = handler(method, rest, query, body, dry_run=True) if handler else None
        if found is None:
            return self.send_json(404, {"error": "no such operation on this stub"})
        self.record(prefix, method, rest, parts, query, body)
        mode = STATE[prefix]["mode"]
        if mode == "TIMEOUT":
            time.sleep(TIMEOUT_SECONDS)
        elif mode != "OK":
            return self.failure(mode)
        status, answer = handler(method, rest, query, body, dry_run=False)
        return self.send_json(status, answer)

    def failure(self, mode):
        if mode == "FAIL_500":
            return self.send_json(500, {"error": "stub failure"})
        if mode == "UNAVAILABLE":
            return self.send_json(503, {"error": "unavailable"})
        if mode == "FULL":
            return self.send_json(507, {"error": "insufficient storage"})
        data = b"\x00\x13corrupted storage\xff"
        self.send_response(500)
        self.send_header("Content-Type", "application/octet-stream")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)
        return None

    def record(self, prefix, method, rest, parts, query, body):
        entry = {
            "method": method,
            "path": rest,
            "fullPath": parts.path,
            "query": query,
            "headers": {k: v for k, v in self.headers.items()},
            "body": body,
            "receivedAt": iso(now()),
        }
        with LOCK:
            calls = STATE[prefix]["calls"]
            calls.append(entry)
            del calls[:-MAX_CALLS]

    def calls(self, prefix, method):
        with LOCK:
            if method == "GET":
                return self.send_json(200, list(STATE[prefix]["calls"]))
            if method == "DELETE":
                STATE[prefix]["calls"].clear()
                return self.send_json(200, {"cleared": True})
        return self.send_json(405, {"error": "method not allowed"})

    def control(self, prefix, body):
        mode = body.get("mode") if isinstance(body, dict) else None
        if mode not in MODES:
            return self.send_json(400, {"error": "mode must be one of " + ", ".join(sorted(MODES))})
        with LOCK:
            STATE[prefix]["mode"] = mode
            if prefix == "vc-issuer" and isinstance(body.get("issuer"), str):
                ISSUER_DID["value"] = body["issuer"]
        return self.send_json(200, {"mode": mode})


def setup(prefix, rest, method, body):
    """Control operations that set the data a stub serves (E6)."""
    if method != "POST" or not isinstance(body, dict):
        return 400, {"error": "POST a JSON object"}
    with LOCK:
        if prefix == "vc-issuer" and rest == "/__credentialStatus":
            CREDENTIAL_STATUS[body.get("id")] = body.get("status", "ACTIVE")
            return 200, body
        if prefix == "signer" and rest == "/__validationResult":
            VALIDATION_RESULT[body.get("credentialId") or "*"] = body.get("result", "VALID")
            return 200, body
        if prefix == "consent" and rest == "/__consentAssertions":
            CONSENT[body.get("contractNegotiationId")] = {
                "consentAssertionId": body.get("consentAssertionId"),
                "contractNegotiationId": body.get("contractNegotiationId"),
                "type": "CONTRACT",
                "status": body.get("status", "ACTIVE"),
            }
            return 200, CONSENT[body.get("contractNegotiationId")]
        if prefix == "participants" and rest == "/__participants":
            if body.get("email") is None:
                PARTICIPANTS.pop(body.get("id"), None)
            else:
                PARTICIPANTS[body.get("id")] = body.get("email")
            return 200, body
    return 404, {"error": "no such control operation"}


def connector(method, rest, query, body, dry_run):
    if method == "POST" and re.fullmatch(r"/signed/[^/]+/(true|false)", rest):
        return 200, {}
    if method == "POST" and re.fullmatch(r"/notifications/[^/]+", rest):
        return 200, {}
    return None


def vc_issuer(method, rest, query, body, dry_run):
    if method == "POST" and rest == "/credentials":
        if dry_run:
            return 201, None
        subject = body.get("credentialSubject", {}) if isinstance(body, dict) else {}
        types = body.get("type") if isinstance(body, dict) and body.get("type") else ["VerifiableCredential"]
        issued = now()
        return 201, {
            "@context": ["https://www.w3.org/ns/credentials/v2"],
            "id": "urn:uuid:" + str(uuid.uuid4()),
            "type": types,
            "issuer": ISSUER_DID["value"],
            "validFrom": iso(issued),
            "validUntil": iso(issued + timedelta(days=365)),
            "credentialSubject": subject,
        }
    if method == "GET" and rest == "/credentials/status":
        credential_id = query.get("id")
        return 200, {"id": credential_id, "status": CREDENTIAL_STATUS.get(credential_id, "ACTIVE")}
    return None


def signer(method, rest, query, body, dry_run):
    if method == "POST" and rest == "/signatures":
        if dry_run:
            return 200, None
        signed = dict(body) if isinstance(body, dict) else {}
        issuer = signed.get("issuer", "did:web:unknown")
        signed["proof"] = {
            "type": "DataIntegrityProof",
            "cryptosuite": "eddsa-rdfc-2022",
            "created": iso(now()),
            "verificationMethod": str(issuer) + "#key-1",
            "proofPurpose": "assertionMethod",
            "proofValue": "z" + uuid.uuid4().hex + uuid.uuid4().hex,
        }
        return 200, signed
    if method == "POST" and rest == "/signatures/validation":
        credential = body.get("credential", body) if isinstance(body, dict) else {}
        credential_id = credential.get("id") if isinstance(credential, dict) else None
        result = VALIDATION_RESULT.get(credential_id) or VALIDATION_RESULT.get("*") or "VALID"
        return 200, {"result": result}
    return None


def wallet(method, rest, query, body, dry_run):
    if method == "POST" and rest == "/credentials":
        if not dry_run:
            with LOCK:
                WALLET.append(body)
        return 201, {"stored": True, "id": body.get("id") if isinstance(body, dict) else None}
    if method == "GET" and rest == "/credentials":
        with LOCK:
            return 200, list(WALLET)
    return None


def counterparty(method, rest, query, body, dry_run):
    if method == "POST" and re.fullmatch(r"/usageContracts/[^/]+/lifecycleMessages", rest):
        return 200, {}
    return None


def consent(method, rest, query, body, dry_run):
    if method == "GET" and rest == "/consentAssertions":
        found = CONSENT.get(query.get("contractNegotiationId"))
        if found and query.get("type", "CONTRACT") == "CONTRACT":
            return 200, [found]
        return 200, []
    return None


def consent_ui(method, rest, query, body, dry_run):
    if method == "GET" and re.fullmatch(r"/consentAssertions/[^/]+", rest):
        return 200, {}
    return None


def participants(method, rest, query, body, dry_run):
    match = re.fullmatch(r"/participants/([^/]+)", rest)
    if method == "GET" and match:
        email = PARTICIPANTS.get(match.group(1))
        return (200, {"id": match.group(1), "email": email}) if email else (404, {"error": "not found"})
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
