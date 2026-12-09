"""stubs-min (phase 4): the only two stand-ins left in simpl-full.
- VC issuer: POST /vcIssuerService/v1/credentials/issue (called by sd-tooling-be on finalize; no signer or VC issuer is deployed by any R4.1 agent chart, deviation D12)
- asset orchestrator: POST/DELETE /v1/workflowDefinitions (template 13 of the demo offering; the orchestration platform is out of scope, deviation D13)
Everything else answers 404. EVERY request is logged on stdout as "REQ <method> <path>", so the smoke test can prove that no call reaches this container
for the endpoints the real Authentication Provider and the real quality scoring service answer now (/tier1/v2/credentials/active, /keypairs/active,
/ephemeralProof, /trustorAuthorities, /participant, /qualityscoring/validate). Plain stdlib, no dependencies."""
import json, sys
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer


class H(BaseHTTPRequestHandler):
    def _send(self, code, obj):
        b = json.dumps(obj).encode()
        self.send_response(code)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(b)))
        self.end_headers()
        self.wfile.write(b)

    def _body(self):
        n = int(self.headers.get("Content-Length") or 0)
        return self.rfile.read(n).decode() if n else ""

    def _log(self):
        sys.stdout.write("REQ %s %s\n" % (self.command, self.path))
        sys.stdout.flush()

    def do_GET(self):
        p = self.path.split("?")[0]
        if p == "/health":
            return self._send(200, {"status": "UP"})
        self._log()
        self._send(404, {"error": "stubs-min: unknown " + p})

    def do_POST(self):
        p = self.path.split("?")[0]
        body = self._body()
        self._log()
        if p.endswith("/v1/workflowDefinitions"):
            return self._send(200, {"status": "registered (stub)"})
        if p.endswith("/v1/credentials/issue"):
            req = json.loads(body or "{}")
            vc = {"@context": ["https://www.w3.org/2018/credentials/v1", req.get("contextURI", "")],
                  "type": req.get("type", ["VerifiableCredential"]),
                  "issuer": "did:demo:stub-issuer",
                  "issuanceDate": "2026-12-08T00:00:00Z",
                  "expirationDate": req.get("expirationDate"),
                  "credentialSubject": req.get("credentialSubject"),
                  "proof": {"type": "DemoStubSignature", "note": "not a real signature"}}
            return self._send(200, vc)
        self._send(404, {"error": "stubs-min: unknown " + p})

    def do_DELETE(self):
        self._log()
        self._send(200, {"status": "deleted (stub)"})

    def log_message(self, *a):
        pass


ThreadingHTTPServer(("0.0.0.0", 8080), H).serve_forever()
