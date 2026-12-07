"""credentialId of the agents certificate (D104) and the default stub mappings (E102, E103)."""
import hashlib, json, os, sys

ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"

def base58(b: bytes) -> str:
    n = int.from_bytes(b, "big")
    out = ""
    while n > 0:
        n, r = divmod(n, 58)
        out = ALPHABET[r] + out
    pad = len(b) - len(b.lstrip(b"\0"))
    return "1" * pad + out

out = sys.argv[1]
spki = open(os.path.join(out, "agents-spki.der"), "rb").read()
cid = "z" + base58(hashlib.sha384(spki).digest())
open(os.path.join(out, "agent-credential-id.txt"), "w").write(cid)

def write(path, obj):
    with open(os.path.join(out, path), "w") as f:
        json.dump(obj, f, indent=1)

# agents: credential id fixture (D104) and the default answer of agent-r.example for smoke and load participants
write("agents/mappings/fixture.json", {"priority": 1, "request": {"method": "GET", "urlPath": "/test-fixtures/agent-credential-id"},
      "response": {"status": 200, "headers": {"Content-Type": "text/plain"}, "body": cid}})
write("agents/mappings/default-agent-r.json", {"priority": 10, "request": {"method": "GET", "urlPath": "/contract/v1/activeContractSummary",
      "headers": {"Host": {"matches": "agent-r\\.example(:443)?"}}},
      "response": {"status": 200, "headers": {"Content-Type": "application/json"},
                   "body": "{\"agreements\":0,\"negotiations\":0,\"countedAt\":\"{{now}}\"}", "transformers": ["response-template"]}})

ID = "(5a0e0000|10ad0000)-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"
participant = ("{\"id\":\"{{request.pathSegments.[4]}}\",\"organization\":\"Smoke Participant {{request.pathSegments.[4]}}\","
               "\"tierOnePublicKey\":\"test\",\"applicantEmail\":\"smoke@participant.example\",\"isAuthority\":false,"
               "\"creationTimestamp\":\"2026-01-01T00:00:00Z\",\"updateTimestamp\":\"2026-01-01T00:00:00Z\",\"status\":\"%s\","
               "\"statusChangeTimestamp\":\"2026-01-01T00:00:00Z\",\"participantRoles\":[\"PROVIDER\",\"CONSUMER\"],"
               "\"agents\":[{\"credentialId\":\"" + cid + "\",\"credentialStatus\":\"VALID\",\"tier2Fqdn\":\"agent-r.example\","
               "\"registrationTimestamp\":\"2026-01-01T00:00:00Z\"}]}")
def tmpl(body, status=200):
    return {"status": status, "headers": {"Content-Type": "application/json"}, "body": body, "transformers": ["response-template"]}

cred = ("{\"credentialId\":\"cred-{{request.pathSegments.[4]}}\",\"status\":\"VALID\",\"issuanceDate\":\"2026-01-01T00:00:00Z\","
        "\"expiryDate\":\"2027-01-01T00:00:00Z\",\"lastStatusChangeDate\":\"2026-01-01T00:00:00Z\",\"participant\":{}}")
stubs = [
    {"priority": 10, "request": {"method": "GET", "urlPathPattern": "/idp/tier1/v2/participants/" + ID}, "response": tmpl(participant % "ACTIVE")},
    {"priority": 10, "request": {"method": "PUT", "urlPathPattern": "/idp/tier1/v2/participants/" + ID + "/status"},
     "response": tmpl(participant % "{{jsonPath request.body '$.status'}}")},
    {"priority": 10, "request": {"method": "GET", "urlPathPattern": "/idp/tier1/v2/participants/" + ID + "/credentials",
                                  "queryParameters": {"status": {"equalTo": "SUSPENDED"}}},
     "response": tmpl("{\"items\":[],\"page\":0,\"pageSize\":100,\"total\":0,\"renew\":{}}")},
    {"priority": 11, "request": {"method": "GET", "urlPathPattern": "/idp/tier1/v2/participants/" + ID + "/credentials"},
     "response": tmpl("{\"items\":[" + cred + "],\"page\":0,\"pageSize\":100,\"total\":1,\"renew\":{}}")},
    {"priority": 10, "request": {"method": "PATCH", "urlPathPattern": "/idp/tier1/v2/credentials/cred-" + ID},
     "response": tmpl("{\"credentialId\":\"{{request.pathSegments.[4]}}\",\"status\":\"{{jsonPath request.body '$.status'}}\","
                      "\"issuanceDate\":\"2026-01-01T00:00:00Z\",\"expiryDate\":\"2027-01-01T00:00:00Z\","
                      "\"lastStatusChangeDate\":\"{{now}}\",\"participant\":{}}")},
    {"priority": 10, "request": {"method": "GET", "urlPathPattern": "/catalogue/v1/participants/" + ID + "/activeResourceDescriptionSummary"},
     "response": tmpl("{\"participantId\":\"{{request.pathSegments.[3]}}\",\"active\":0,\"countedAt\":\"{{now}}\"}")},
    {"priority": 10, "request": {"method": "GET", "urlPathPattern": "/onboarding/v1/participants/" + ID + "/tier1Users"},
     "response": tmpl("{\"participantId\":\"{{request.pathSegments.[3]}}\",\"userIds\":[\"{{request.pathSegments.[3]}}\"],\"recordedBy\":\"ONBOARDING\"}")},
    {"priority": 10, "request": {"method": "GET", "urlPathPattern": "/usersroles/users/" + ID},
     "response": tmpl("{\"id\":\"{{request.pathSegments.[2]}}\",\"username\":\"smoke-{{request.pathSegments.[2]}}\",\"firstName\":\"Smoke\","
                      "\"lastName\":\"User\",\"email\":\"smoke@participant.example\",\"roles\":[\"APPLICANT\"],\"enabled\":true}")},
    {"priority": 10, "request": {"method": "PUT", "urlPathPattern": "/usersroles/users/" + ID}, "response": {"status": 204}},
]
for i, m in enumerate(stubs):
    write("stubs/mappings/default-%02d.json" % i, m)
# Demo participants for the UI (E109, D111): the list operation listParticipants with its statuses filter (C15),
# and fixed detail answers, so SC1 and SC2 show every status. The stub keeps no state.
import itertools
DEMO = [("5a0e0000-0000-4000-8000-000000000001", "Demo Active Org", "ACTIVE", False),
        ("5a0e0000-0000-4000-8000-000000000002", "Demo Offboarding Org", "OFFBOARDING", False),
        ("5a0e0000-0000-4000-8000-000000000003", "Demo Offboarded Org", "OFFBOARDED", False),
        ("5a0e0000-0000-4000-8000-000000000004", "Demo Governance Authority", "ACTIVE", True)]
def demo(pid, org, status, auth):
    cs = {"ACTIVE": "VALID", "OFFBOARDING": "SUSPENDED", "OFFBOARDED": "REVOKED"}[status]
    return {"id": pid, "organization": org, "tierOnePublicKey": "test", "applicantEmail": "contact@demo.example",
            "isAuthority": auth, "status": status, "statusChangeTimestamp": "2026-11-02T09:00:00Z",
            "creationTimestamp": "2026-01-15T10:00:00Z", "updateTimestamp": "2026-11-02T09:00:00Z",
            "participantRoles": ["PROVIDER", "CONSUMER"], "credential": {"credentialId": "cred-" + pid, "status": cs},
            "agents": [{"credentialId": "cred-" + pid, "credentialStatus": cs, "tier2Fqdn": "agent-r.example",
                        "registrationTimestamp": "2026-01-15T10:00:00Z"}]}
def page(items):
    return {"status": 200, "headers": {"Content-Type": "application/json"},
            "jsonBody": {"page": 0, "pageSize": 100, "total": len(items), "items": items}}
ui = [{"priority": 9, "request": {"method": "GET", "urlPath": "/idp/tier1/v2/participants"}, "response": page([demo(*d) for d in DEMO])}]
for n in (1, 2, 3):
    for combo in itertools.combinations(["ACTIVE", "OFFBOARDING", "OFFBOARDED"], n):
        ui.append({"priority": 8, "request": {"method": "GET", "urlPath": "/idp/tier1/v2/participants",
                   "queryParameters": {"statuses": {"hasExactly": [{"equalTo": s} for s in combo]}}},
                   "response": page([demo(*d) for d in DEMO if d[2] in combo])})
for d in DEMO:
    ui.append({"priority": 5, "request": {"method": "GET", "urlPath": "/idp/tier1/v2/participants/" + d[0]},
               "response": {"status": 200, "headers": {"Content-Type": "application/json"}, "jsonBody": demo(*d)}})
for i, m in enumerate(ui):
    write("stubs/mappings/ui-%02d.json" % i, m)
print("credentialId", cid)
