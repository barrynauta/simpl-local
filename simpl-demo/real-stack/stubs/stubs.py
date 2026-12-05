"""Demo stubs for services that are not part of the lightweight real stack.
- quality-scoring (called by the federated catalogue on every SD publish)
- authentication-provider tier1/v2 (called by SD tooling and schema-sync-adapter)
- vc-issuer (called by SD tooling finalize, signs the SD)
Plain stdlib, no dependencies."""
import json, os, sys, urllib.request
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

REPORT = {
    "@context": {"sh": "http://www.w3.org/ns/shacl#", "mqr": "http://example.org/mqr/report#"},
    "@id": "urn:demo:report:1",
    "@type": "sh:ValidationReport",
    "sh:conforms": True,
    "mqr:hasProfileScore": {
        "@id": "urn:demo:profilescore:1",
        "mqr:weightedScore": 1.0,
        "mqr:thresholdValue": 0.5,
        "mqr:classificationLabel": "Demo",
        "mqr:thresholdStatus": "PASSED",
        "mqr:reachedClassification": "Demo",
    },
}
KEY = open("/certs/demo-key.pem").read()
CERT = open("/certs/demo-cert.pem").read()
def participant():
    """The provider's id is asked from the participant registry (phase 3) on every call, so stubs never has to be recreated
    (a recreated stubs container gets a new IP and the catalogue keeps the old one in its DNS cache)."""
    pid = os.environ.get("PROVIDER_ID", "demo-provider")
    try:
        with urllib.request.urlopen("http://registry:8080/admin/stats", timeout=2) as r:
            pid = json.load(r)["ids"].get("provider") or pid
    except Exception:
        pass
    return {"id": pid, "organization": "Demo Provider"}
ATTRS = {"content": [{"code": "DATA_PROVIDER_PUBLISHER", "name": "Data provider publisher", "enabled": True,
                      "assignableToRoles": True}], "totalElements": 1}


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

    def do_GET(self):
        p = self.path.split("?")[0]
        if p == "/health":
            return self._send(200, {"status": "UP"})
        if p.endswith("/participant"):
            return self._send(200, participant())
        if p.endswith("/credentials/active"):
            return self._send(200, {"content": CERT})
        if p.endswith("/keypairs/active"):
            return self._send(200, {"privateKey": KEY})
        if p.endswith("/ephemeralProof"):
            return self._send(200, {"proof": "demo-ephemeral-proof"})
        if p.endswith("/trustorAuthorities"):
            return self._send(200, [])
        if p.endswith("/identityAttributes"):
            return self._send(200, ATTRS)
        self._send(404, {"error": "stub: unknown " + p})

    def do_POST(self):
        p = self.path.split("?")[0]
        body = self._body()
        sys.stderr.write("POST %s (%d bytes)\n" % (p, len(body)))
        if p == "/qualityscoring/validate":
            return self._send(200, REPORT)
        if p.endswith("/v1/workflowDefinitions"):
            return self._send(200, {"status": "registered (stub)"})
        if p.endswith("/v1/credentials/issue"):
            req = json.loads(body or "{}")
            vc = {"@context": ["https://www.w3.org/2018/credentials/v1", req.get("contextURI", "")],
                  "type": req.get("type", ["VerifiableCredential"]),
                  "issuer": "did:demo:stub-issuer",
                  "issuanceDate": "2026-12-05T00:00:00Z",
                  "expirationDate": req.get("expirationDate"),
                  "credentialSubject": req.get("credentialSubject"),
                  "proof": {"type": "DemoStubSignature", "note": "not a real signature"}}
            return self._send(200, vc)
        self._send(404, {"error": "stub: unknown " + p})

    def do_DELETE(self):
        self._send(200, {"status": "deleted (stub)"})

    def log_message(self, *a):
        pass


ThreadingHTTPServer(("0.0.0.0", 8080), H).serve_forever()
