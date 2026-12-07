"""Participant registry: stands in for the Tier 1 authentication provider of the two EDCs (demo glue, not Simpl-Open).

The EDC IamExtension (connector-be 1.1.3, SimplIdentityService) asks `<client.authenticationprovider.url>/participant/identityAttributes`
for every outgoing DSP message when mocked.agent.identity.attributes is empty. The answer is a JSON list of AgentIdentityAttribute.
Each EDC gets its own base url, so the path starts with the role: /provider/... and /consumer/...

Where the answer comes from, read live on every call (no cache of the result):
  1. Onboarding build (demo-onboarding): GET /v1/onboardingRequests/{participantId} as notary1. The request must be APPROVED. Its
     identityAttributes (set by the notary) are the attributes served.
  2. Off-boarding build (demo-offboarding): the Identity Provider stub's participant status, which the Off-boarding service itself
     moves with PUT .../participants/{id}/status. Only status ACTIVE gets attributes; OFFBOARDING or OFFBOARDED or unknown gets [].
  3. Switch REGISTRY_SOURCE=iaa (default: factory, which is source 1 above): the participant comes from the REAL Simpl-Open R4.1 Identity
     Provider (GET /tier1/v2/participants/{id}, must exist) and the attributes from the REAL Security Attributes Provider
     (GET /tier1/v2/participants/{id}/identityAttributes), both through the Tier 1 gateway of the simpl-iaa stack with a notary token.
     The real Identity Provider has no participant status (R4.1), so the status gate still comes from the Off-boarding build's stub (2).
Plain stdlib. Config by env: PROVIDER_ID, CONSUMER_ID, ONBOARDING_API, ONBOARDING_KEYCLOAK, OFFBOARDING_IDP,
REGISTRY_SOURCE (factory|iaa), IAA_GATEWAY, IAA_USER, IAA_PASSWORD."""
import json, os, sys, time, urllib.parse, urllib.request
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

ROLES = {"provider": os.environ.get("PROVIDER_ID", ""), "consumer": os.environ.get("CONSUMER_ID", "")}
OB_API = os.environ.get("ONBOARDING_API", "http://host.docker.internal:28396")
OB_KC = os.environ.get("ONBOARDING_KEYCLOAK", "http://host.docker.internal:28393")
IDP = os.environ.get("OFFBOARDING_IDP", "http://host.docker.internal:28480/idp/tier1/v2")
SOURCE = os.environ.get("REGISTRY_SOURCE", "factory")
IAA_GW = os.environ.get("IAA_GATEWAY", "http://host.docker.internal:51100")
IAA_USER = os.environ.get("IAA_USER", "m.t")
IAA_PASSWORD = os.environ.get("IAA_PASSWORD", "Simpl-demo-1")
STATS = {"provider": 0, "consumer": 0}
LAST = {}
_tok = {"v": None, "exp": 0}

CATALOGUE = {  # shape copied from the mocked attributes in connector-be local/provider-config.properties
    "CONSUMER": ("019c0e7a-2d91-7115-a21e-bda47145c134", "Consumer", False),
    "APPLICATION_PROVIDER": ("019c0e7a-2d92-7000-a000-000000000004", "Application provider", False),
    "DATA_PROVIDER": ("019c0e7a-2d92-7000-a000-000000000002", "Data provider", False),
    "INFRASTRUCTURE_PROVIDER": ("019c0e7a-2d92-7000-a000-000000000003", "Infrastructure provider", False),
    "IDENTITY_VERIFIED": ("019c0e7a-2d92-7000-a000-000000000005", "Identity verified", False),
    "LEGAL_ENTITY_VERIFIED": ("019c0e7a-2d92-7000-a000-000000000006", "Legal entity verified", False),
}


def http(method, url, data=None, headers=None):
    req = urllib.request.Request(url, data=data, method=method, headers=headers or {})
    with urllib.request.urlopen(req, timeout=8) as r:
        raw = r.read()
        return r.status, (json.loads(raw) if raw else None)


def notary_token():
    if _tok["v"] and time.time() < _tok["exp"]:
        return _tok["v"]
    body = urllib.parse.urlencode({"grant_type": "password", "client_id": "onboarding-tests",
                                   "username": "notary1", "password": "notary1-pw"}).encode()
    # The token issuer is taken from the Host header, the Onboarding API expects http://localhost:28393/realms/simpl.
    _, d = http("POST", OB_KC + "/realms/simpl/protocol/openid-connect/token", body, {"Host": "localhost:28393"})
    _tok.update(v=d["access_token"], exp=time.time() + 60)
    return _tok["v"]


_iaa = {"v": None, "exp": 0}


def iaa_token():
    if _iaa["v"] and time.time() < _iaa["exp"]:
        return _iaa["v"]
    body = urllib.parse.urlencode({"grant_type": "password", "client_id": "frontend-cli",
                                   "username": IAA_USER, "password": IAA_PASSWORD}).encode()
    _, d = http("POST", IAA_GW + "/auth/realms/authority/protocol/openid-connect/token", body)
    _iaa.update(v=d["access_token"], exp=time.time() + 60)
    return _iaa["v"]


def attributes_from_iaa(pid):
    """Real Identity Provider and Security Attributes Provider of the simpl-iaa stack, through its Tier 1 gateway."""
    try:
        h = {"Authorization": "Bearer " + iaa_token()}
        http("GET", "%s/identityManagementApi/tier1/v2/participants/%s" % (IAA_GW, pid), None, h)
        _, ia = http("GET", "%s/sapApi/tier1/v2/participants/%s/identityAttributes" % (IAA_GW, pid), None, h)
    except Exception as e:
        return [], "real IAA lookup failed: %s" % e
    try:
        _, p = http("GET", "%s/participants/%s" % (IDP, pid))
    except Exception as e:
        return [], "status stub has no participant %s (%s)" % (pid, e)
    if p.get("status") != "ACTIVE":
        return [], "participant status %s" % p.get("status")
    out = [{"id": a["id"], "code": a["code"], "name": a["name"], "description": a.get("description") or a["name"],
            "assignableToRoles": a.get("assignableToRoles", False), "enabled": a.get("enabled", True),
            "creationTimestamp": a.get("creationTimestamp"), "updateTimestamp": a.get("updateTimestamp")}
           for a in (ia or []) if a.get("enabled", True)]
    return out, "real IAA participant and attributes, status ACTIVE"


def attributes_for(pid):
    """Returns (list, reason)."""
    if not pid:
        return [], "no participant id configured"
    if SOURCE == "iaa":
        return attributes_from_iaa(pid)
    try:
        _, req = http("GET", "%s/v1/onboardingRequests/%s" % (OB_API, pid), None, {"Authorization": "Bearer " + notary_token()})
    except Exception as e:
        return [], "onboarding lookup failed: %s" % e
    if (req.get("status") or {}).get("value") != "APPROVED" or req.get("participantId") != pid:
        return [], "onboarding request not approved"
    try:
        _, p = http("GET", "%s/participants/%s" % (IDP, pid))
    except Exception as e:
        return [], "identity provider has no participant %s (%s)" % (pid, e)
    if p.get("status") != "ACTIVE":
        return [], "participant status %s" % p.get("status")
    out = []
    for a in req.get("identityAttributes") or []:
        code = a["code"]
        aid, name, assign = CATALOGUE.get(code, ("019c0e7a-2dff-7000-a000-000000000000", code.title(), False))
        out.append({"id": aid, "code": code, "name": name, "description": name + " (from the Onboarding approval)",
                    "assignableToRoles": assign, "enabled": True,
                    "creationTimestamp": req.get("creationTimestamp", "2026-01-01T00:00:00Z"),
                    "updateTimestamp": req.get("updateTimestamp", "2026-01-01T00:00:00Z")})
    return out, "approved in onboarding, status ACTIVE"


class H(BaseHTTPRequestHandler):
    def _send(self, code, obj):
        b = json.dumps(obj).encode()
        self.send_response(code)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(b)))
        self.end_headers()
        self.wfile.write(b)

    def log_message(self, *a):
        pass

    def do_GET(self):
        p = self.path.split("?")[0].strip("/").split("/")
        if p == ["health"]:
            return self._send(200, {"status": "UP"})
        if p == ["admin", "stats"]:
            return self._send(200, {"served": STATS, "last": LAST, "ids": ROLES, "source": SOURCE})
        if len(p) == 3 and p[0] in ROLES and p[1:] == ["participant", "identityAttributes"]:
            role = p[0]
            attrs, why = attributes_for(ROLES[role])
            STATS[role] += 1
            LAST[role] = {"at": time.strftime("%H:%M:%S"), "codes": [a["code"] for a in attrs], "why": why}
            sys.stderr.write("%s %s -> %s (%s)\n" % (time.strftime("%H:%M:%S"), role, LAST[role]["codes"], why))
            return self._send(200, attrs)
        self._send(404, {"error": "registry: unknown " + self.path})


if __name__ == "__main__":
    sys.stderr.write("registry ids %s source %s\n" % (ROLES, SOURCE))
    ThreadingHTTPServer(("0.0.0.0", 8080), H).serve_forever()
