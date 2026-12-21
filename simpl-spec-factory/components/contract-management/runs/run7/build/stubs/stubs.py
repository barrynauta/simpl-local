"""Stateful stubs for the neighbours of decision E6, one path prefix per neighbour.

Each neighbour answers only its own decided paths (anything else: 404) and has
GET and DELETE /__calls and POST /__control {mode}. Modes: OK, FAIL_500,
UNAVAILABLE (503), FULL (507), CORRUPTED (500 with a body), TIMEOUT (sleeps,
then answers normally). Control paths are never affected by the mode.
Python standard library only.
"""
import json
import os
import re
import threading
import time
import uuid
from datetime import datetime, timedelta, timezone
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import urlsplit, parse_qs

PORT = int(os.environ.get("PORT", "8080"))
ISSUER_DID = os.environ.get("VC_ISSUER_DID", "did:web:issuer.provider.test")
TIMEOUT_SLEEP = float(os.environ.get("TIMEOUT_SLEEP_SECONDS", "10"))
MODES = {"OK", "FAIL_500", "UNAVAILABLE", "FULL", "CORRUPTED", "TIMEOUT"}
NEIGHBOURS = ["connector", "vc-issuer", "signer", "wallet", "counterparty", "consent", "consent-ui", "participants"]

LOCK = threading.Lock()
STATE = {n: {"mode": "OK", "calls": []} for n in NEIGHBOURS}
CREDENTIAL_STATUS = {}
VALIDATION_RESULT = {}
WALLET = []
CONSENT = {}
PARTICIPANTS = {}

ID = r"[^/]+"
ROUTES = {
    "connector": [("POST", rf"^/signed/({ID})/(true|false)$"), ("POST", rf"^/notifications/({ID})$")],
    "vc-issuer": [("POST", r"^/credentials$"), ("GET", r"^/credentials/status$"), ("POST", r"^/__credentialStatus$")],
    "signer": [("POST", r"^/signatures$"), ("POST", r"^/signatures/validation$"), ("POST", r"^/__validationResult$")],
    "wallet": [("POST", r"^/credentials$"), ("GET", r"^/credentials$")],
    "counterparty": [("POST", rf"^/usageContracts/({ID})/lifecycleMessages$")],
    "consent": [("GET", r"^/consentAssertions$"), ("POST", r"^/__consentAssertions$")],
    "consent-ui": [("GET", rf"^/consentAssertions/({ID})$")],
    "participants": [("GET", rf"^/participants/({ID})$"), ("POST", r"^/__participants$")],
}


def now():
    return datetime.now(timezone.utc)


def iso(t):
    return t.strftime("%Y-%m-%dT%H:%M:%SZ")


class Handler(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"
    server_version = "stubs"

    def log_message(self, fmt, *args):
        pass

    def do_GET(self):
        self.dispatch("GET")

    def do_POST(self):
        self.dispatch("POST")

    def do_DELETE(self):
        self.dispatch("DELETE")

    def do_PUT(self):
        self.dispatch("PUT")

    def do_PATCH(self):
        self.dispatch("PATCH")

    def send(self, status, body=None):
        data = b"" if body is None else json.dumps(body).encode()
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def dispatch(self, method):
        url = urlsplit(self.path)
        if url.path == "/health":
            return self.send(200, {"status": "UP"})
        parts = url.path.split("/", 2)
        neighbour = parts[1] if len(parts) > 1 else ""
        sub = "/" + parts[2] if len(parts) > 2 else "/"
        length = int(self.headers.get("Content-Length") or 0)
        raw = self.rfile.read(length) if length else b""
        if neighbour not in STATE:
            return self.send(404, {"error": "unknown neighbour"})
        st = STATE[neighbour]
        if sub == "/__calls":
            if method == "GET":
                with LOCK:
                    return self.send(200, list(st["calls"]))
            if method == "DELETE":
                with LOCK:
                    st["calls"].clear()
                return self.send(204)
            return self.send(405)
        if sub == "/__control" and method == "POST":
            body = parse(raw)
            mode = body.get("mode") if isinstance(body, dict) else None
            if mode not in MODES:
                return self.send(400, {"error": "mode must be one of " + ", ".join(sorted(MODES))})
            with LOCK:
                st["mode"] = mode
            return self.send(200, {"mode": mode})
        route = None
        for m, pattern in ROUTES[neighbour]:
            match = re.match(pattern, sub)
            if match:
                if m == method:
                    route = (pattern, match)
                    break
                route = route or "method"
        if route is None:
            return self.send(404, {"error": "no such path"})
        if route == "method":
            return self.send(405, {"error": "method not allowed"})
        body = parse(raw)
        control = sub.startswith("/__")
        if not control:
            with LOCK:
                st["calls"].append({
                    "method": method,
                    "path": sub,
                    "fullPath": url.path,
                    "query": {k: v[0] for k, v in parse_qs(url.query).items()},
                    "headers": {k: v for k, v in self.headers.items()},
                    "body": body if body is not None else (raw.decode("utf-8", "replace") or None),
                    "receivedAt": iso(now()),
                })
            mode = st["mode"]
            if mode == "TIMEOUT":
                time.sleep(TIMEOUT_SLEEP)
            elif mode == "FAIL_500":
                return self.send(500, {"error": "stub FAIL_500"})
            elif mode == "UNAVAILABLE":
                return self.send(503, {"error": "stub UNAVAILABLE"})
            elif mode == "FULL":
                return self.send(507, {"error": "stub FULL"})
            elif mode == "CORRUPTED":
                return self.send(500, {"error": "corrupted", "detail": "stub CORRUPTED"})
        handler = getattr(self, "h_" + neighbour.replace("-", "_"))
        return handler(method, sub, route[1], body, url)

    # Connector: POST /signed/{id}/{true|false}, POST /notifications/{id}
    def h_connector(self, method, sub, match, body, url):
        return self.send(200, {"received": True})

    # VC Issuer
    def h_vc_issuer(self, method, sub, match, body, url):
        if sub == "/credentials":
            subject = body.get("credentialSubject", {}) if isinstance(body, dict) else {}
            types = body.get("type") if isinstance(body, dict) and body.get("type") else ["VerifiableCredential"]
            t = now()
            vc = {
                "@context": ["https://www.w3.org/ns/credentials/v2"],
                "id": "urn:uuid:" + str(uuid.uuid4()),
                "type": types,
                "issuer": ISSUER_DID,
                "validFrom": iso(t),
                "validUntil": iso(t + timedelta(days=365)),
                "credentialSubject": subject,
            }
            return self.send(201, vc)
        if sub == "/credentials/status":
            cid = parse_qs(url.query).get("id", [None])[0]
            if not cid:
                return self.send(400, {"error": "id required"})
            with LOCK:
                status = CREDENTIAL_STATUS.get(cid, "ACTIVE")
            return self.send(200, {"id": cid, "status": status})
        if sub == "/__credentialStatus":
            if not isinstance(body, dict) or "id" not in body or body.get("status") not in ("ACTIVE", "REVOKED", "SUSPENDED"):
                return self.send(400, {"error": "id and status (ACTIVE, REVOKED, SUSPENDED) required"})
            with LOCK:
                CREDENTIAL_STATUS[body["id"]] = body["status"]
            return self.send(200, body)

    # Signer Service
    def h_signer(self, method, sub, match, body, url):
        if sub == "/signatures":
            if not isinstance(body, dict):
                return self.send(400, {"error": "credential required"})
            signed = dict(body)
            signed["proof"] = {
                "type": "DataIntegrityProof",
                "cryptosuite": "eddsa-rdfc-2022",
                "created": iso(now()),
                "proofPurpose": "assertionMethod",
                "verificationMethod": str(signed.get("issuer", "did:web:unknown")) + "#key-1",
                "proofValue": "z" + uuid.uuid4().hex + uuid.uuid4().hex,
            }
            return self.send(200, signed)
        if sub == "/signatures/validation":
            cid = body.get("id") if isinstance(body, dict) else None
            with LOCK:
                result = VALIDATION_RESULT.get(cid) or VALIDATION_RESULT.get("*") or "VALID"
            return self.send(200, {"result": result})
        if sub == "/__validationResult":
            if not isinstance(body, dict) or body.get("result") not in ("VALID", "INVALID", "INDETERMINATE"):
                return self.send(400, {"error": "credentialId and result (VALID, INVALID, INDETERMINATE) required"})
            key = body.get("credentialId") or "*"
            with LOCK:
                VALIDATION_RESULT[key] = body["result"]
            return self.send(200, body)

    # Wallet
    def h_wallet(self, method, sub, match, body, url):
        if method == "POST":
            with LOCK:
                WALLET.append(body)
            return self.send(201, {"stored": True})
        with LOCK:
            return self.send(200, list(WALLET))

    # Counter-party
    def h_counterparty(self, method, sub, match, body, url):
        return self.send(200, {"received": True})

    # Consent Management
    def h_consent(self, method, sub, match, body, url):
        if sub == "/consentAssertions":
            q = parse_qs(url.query)
            cn = q.get("contractNegotiationId", [None])[0]
            with LOCK:
                found = [a for a in CONSENT.values() if a["contractNegotiationId"] == cn]
            return self.send(200, found)
        if not isinstance(body, dict) or not body.get("contractNegotiationId") or not body.get("consentAssertionId"):
            return self.send(400, {"error": "contractNegotiationId and consentAssertionId required"})
        a = {
            "consentAssertionId": body["consentAssertionId"],
            "contractNegotiationId": body["contractNegotiationId"],
            "type": "CONTRACT",
            "status": body.get("status", "ACTIVE"),
        }
        with LOCK:
            CONSENT[a["consentAssertionId"]] = a
        return self.send(200, a)

    # Consent Management UI: the page manageUrl points to
    def h_consent_ui(self, method, sub, match, body, url):
        with LOCK:
            a = CONSENT.get(match.group(1))
        return self.send(200, a) if a else self.send(404, {"error": "unknown consent assertion"})

    # Participant directory
    def h_participants(self, method, sub, match, body, url):
        if sub == "/__participants":
            if not isinstance(body, dict) or not body.get("id"):
                return self.send(400, {"error": "id required"})
            with LOCK:
                if body.get("email"):
                    PARTICIPANTS[body["id"]] = body["email"]
                else:
                    PARTICIPANTS.pop(body["id"], None)
            return self.send(200, body)
        with LOCK:
            email = PARTICIPANTS.get(match.group(1))
        return self.send(200, {"id": match.group(1), "email": email}) if email else self.send(404, {"error": "unknown participant"})


def parse(raw):
    if not raw:
        return None
    try:
        return json.loads(raw)
    except ValueError:
        return None


if __name__ == "__main__":
    ThreadingHTTPServer.daemon_threads = True
    ThreadingHTTPServer(("0.0.0.0", PORT), Handler).serve_forever()
