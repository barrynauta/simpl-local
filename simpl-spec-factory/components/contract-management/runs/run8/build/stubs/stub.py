"""Stateful stubs of the neighbours of decision E6, one path prefix per neighbour.

Every neighbour answers only its own operations; anything else is 404, so a wrong call is never hidden.
Control endpoints per neighbour: GET and DELETE /<prefix>/__calls, POST /<prefix>/__control {mode}.
Modes: OK, FAIL_500, UNAVAILABLE (503), FULL (507), CORRUPTED (500 with body), TIMEOUT (sleep, then answer).
"""
import json
import os
import re
import threading
import time
import uuid
from datetime import datetime, timedelta, timezone
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import parse_qs, urlsplit

ISSUER_DID = os.environ.get("ISSUER_DID", "did:web:issuer.provider.test")
TIMEOUT_SECONDS = float(os.environ.get("STUB_TIMEOUT_SECONDS", "10"))
MODES = {"OK", "FAIL_500", "UNAVAILABLE", "FULL", "CORRUPTED", "TIMEOUT"}
PREFIXES = ["connector", "vc-issuer", "signer", "wallet", "counterparty", "consent", "consent-ui", "participants", "contract-ui"]

LOCK = threading.Lock()
STATE = {p: {"mode": "OK", "calls": []} for p in PREFIXES}
CREDENTIAL_STATUS = {}
VALIDATION_RESULT = {}
WALLET = []
CONSENT = {}
PARTICIPANTS = {}


def now():
    return datetime.now(timezone.utc)


def iso(moment):
    return moment.isoformat(timespec="seconds").replace("+00:00", "Z")


def credential_id(body):
    if isinstance(body, dict):
        return body.get("id")
    return None


def connector(method, path, query, body):
    if method == "POST" and re.fullmatch(r"/signed/[^/]+/(true|false)", path):
        return 200, {"received": True}
    if method == "POST" and re.fullmatch(r"/notifications/[^/]+", path):
        return 200, {"received": True}
    return None


def vc_issuer(method, path, query, body):
    if method == "POST" and path == "/credentials":
        if not isinstance(body, dict):
            return 400, {"error": "a JSON object is required"}
        issued = now()
        return 201, {
            "@context": ["https://www.w3.org/ns/credentials/v2"],
            "id": "urn:uuid:" + str(uuid.uuid4()),
            "type": body.get("type", ["VerifiableCredential", "UsageContractCredential"]),
            "issuer": ISSUER_DID,
            "validFrom": iso(issued),
            "validUntil": iso(issued + timedelta(days=365)),
            "credentialSubject": body.get("credentialSubject", {}),
        }
    if method == "GET" and path == "/credentials/status":
        cid = (query.get("id") or [None])[0]
        if not cid:
            return 400, {"error": "id is required"}
        with LOCK:
            return 200, {"id": cid, "status": CREDENTIAL_STATUS.get(cid, "ACTIVE")}
    if method == "POST" and path == "/__credentialStatus":
        with LOCK:
            CREDENTIAL_STATUS[body["id"]] = body["status"]
        return 200, {"id": body["id"], "status": body["status"]}
    return None


def signer(method, path, query, body):
    if method == "POST" and path == "/signatures":
        if not isinstance(body, dict):
            return 400, {"error": "a JSON object is required"}
        signed = dict(body)
        issuer = body.get("issuer") if isinstance(body.get("issuer"), str) else ISSUER_DID
        signed["proof"] = {
            "type": "DataIntegrityProof",
            "cryptosuite": "eddsa-rdfc-2022",
            "created": iso(now()),
            "verificationMethod": issuer + "#key-1",
            "proofPurpose": "assertionMethod",
            "proofValue": "z" + uuid.uuid4().hex + uuid.uuid4().hex,
        }
        return 200, signed
    if method == "POST" and path == "/signatures/validation":
        cid = credential_id(body)
        with LOCK:
            result = VALIDATION_RESULT.get(cid) or VALIDATION_RESULT.get("*") or "VALID"
        return 200, {"result": result}
    if method == "POST" and path == "/__validationResult":
        key = body.get("credentialId") or "*"
        with LOCK:
            VALIDATION_RESULT[key] = body["result"]
        return 200, {"credentialId": key, "result": body["result"]}
    return None


def wallet(method, path, query, body):
    if method == "POST" and path == "/credentials":
        with LOCK:
            WALLET.append(body)
        return 201, {"id": credential_id(body) or str(uuid.uuid4()), "stored": True}
    if method == "GET" and path == "/credentials":
        with LOCK:
            return 200, {"items": list(WALLET)}
    return None


def counterparty(method, path, query, body):
    if method == "POST" and re.fullmatch(r"/usageContracts/[^/]+/lifecycleMessages", path):
        message_id = body.get("messageId") if isinstance(body, dict) else None
        return 200, {"messageId": message_id, "status": "APPLIED"}
    return None


def consent(method, path, query, body):
    if method == "GET" and path == "/consentAssertions":
        negotiation = (query.get("contractNegotiationId") or [None])[0]
        with LOCK:
            found = CONSENT.get(negotiation)
        return 200, {"items": [found] if found else []}
    if method == "POST" and path == "/__consentAssertions":
        record = {
            "consentAssertionId": body["consentAssertionId"],
            "contractNegotiationId": body["contractNegotiationId"],
            "type": "CONTRACT",
            "status": body.get("status", "ACTIVE"),
        }
        with LOCK:
            CONSENT[body["contractNegotiationId"]] = record
        return 200, record
    return None


def consent_ui(method, path, query, body):
    match = re.fullmatch(r"/consentAssertions/([^/]+)", path)
    if method == "GET" and match:
        return 200, {"consentAssertionId": match.group(1)}
    return None


def participants(method, path, query, body):
    match = re.fullmatch(r"/participants/([^/]+)", path)
    if method == "GET" and match:
        from urllib.parse import unquote
        pid = unquote(match.group(1))
        with LOCK:
            email = PARTICIPANTS.get(pid)
        return (200, {"id": pid, "email": email}) if email else (404, {"error": "unknown participant"})
    if method == "POST" and path == "/__participants":
        with LOCK:
            PARTICIPANTS[body["id"]] = body["email"]
        return 200, {"id": body["id"], "email": body["email"]}
    return None


def contract_ui(method, path, query, body):
    match = re.fullmatch(r"/contractOffers/([^/]+)", path)
    if method == "POST" and match:
        return 201, {"offerUrl": "http://localhost/contractOffers/" + match.group(1)}
    return None


HANDLERS = {
    "contract-ui": contract_ui,
    "connector": connector,
    "vc-issuer": vc_issuer,
    "signer": signer,
    "wallet": wallet,
    "counterparty": counterparty,
    "consent": consent,
    "consent-ui": consent_ui,
    "participants": participants,
}
FAILURES = {"FAIL_500": (500, None), "UNAVAILABLE": (503, None), "FULL": (507, None),
            "CORRUPTED": (500, {"error": "corrupted", "detail": "storage checksum mismatch"})}


class Handler(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def log_message(self, fmt, *args):
        pass

    def answer(self, status, body):
        data = b"" if body is None else json.dumps(body).encode()
        self.send_response(status)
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

    def handle_any(self):
        url = urlsplit(self.path)
        body = self.read_body()
        if url.path == "/health":
            return self.answer(200, {"status": "UP"})
        parts = url.path.split("/", 2)
        prefix = parts[1] if len(parts) > 1 else ""
        sub = "/" + parts[2] if len(parts) > 2 else "/"
        if prefix not in STATE:
            return self.answer(404, {"error": "unknown neighbour"})
        state = STATE[prefix]
        if sub == "/__calls" and self.command == "GET":
            with LOCK:
                return self.answer(200, {"calls": list(state["calls"])})
        if sub == "/__calls" and self.command == "DELETE":
            with LOCK:
                state["calls"].clear()
            return self.answer(200, {"calls": []})
        if sub == "/__control" and self.command == "POST":
            mode = (body or {}).get("mode") if isinstance(body, dict) else None
            if mode not in MODES:
                return self.answer(400, {"error": "mode must be one of " + ", ".join(sorted(MODES))})
            with LOCK:
                state["mode"] = mode
            return self.answer(200, {"mode": mode})
        if not sub.startswith("/__"):
            with LOCK:
                state["calls"].append({
                    "method": self.command,
                    "path": url.path,
                    "query": url.query,
                    "headers": {k: v for k, v in self.headers.items()},
                    "body": body,
                    "receivedAt": iso(now()),
                })
            mode = state["mode"]
            if mode == "TIMEOUT":
                time.sleep(TIMEOUT_SECONDS)
            elif mode in FAILURES:
                return self.answer(*FAILURES[mode])
        try:
            result = HANDLERS[prefix](self.command, sub, parse_qs(url.query), body)
        except (KeyError, TypeError, AttributeError):
            return self.answer(400, {"error": "invalid control body"})
        if result is None:
            return self.answer(404, {"error": "unknown operation"})
        return self.answer(*result)

    do_GET = do_POST = do_PUT = do_PATCH = do_DELETE = handle_any


if __name__ == "__main__":
    server = ThreadingHTTPServer(("0.0.0.0", int(os.environ.get("PORT", "8080"))), Handler)
    server.daemon_threads = True
    server.serve_forever()
