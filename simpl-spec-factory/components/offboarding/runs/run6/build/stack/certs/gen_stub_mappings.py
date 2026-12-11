#!/usr/bin/env python3
"""Writes the WireMock seed mappings: agents (fixture, agent-default answer) and stubs (smoke and load defaults).
Usage: gen_stub_mappings.py <credential-ids.tsv> <seed dir>"""
import json
import os
import sys

ids = dict(l.split("\t") for l in open(sys.argv[1]).read().split("\n") if l)
seed = sys.argv[2]
for sub in ("agents", "stubs"):
    os.makedirs(f"{seed}/{sub}/mappings", exist_ok=True)

# ---- agents ----
fixtures = [{
    "name": f"fixture credential id {h}",
    "priority": 9,
    "request": {"method": "GET", "url": f"/test-fixtures/agent-credential-id/{h}"},
    "response": {"status": 200, "headers": {"Content-Type": "text/plain"}, "body": cid},
} for h, cid in ids.items()]
fixtures.append({
    "name": "agent-default.example activeContractSummary, 0 agreements, 0 negotiations",
    "priority": 9,
    "request": {"method": "GET", "urlPath": "/contract/v1/activeContractSummary",
                "headers": {"Host": {"matches": "^agent-default\\.example(:443)?$"}}},
    "response": {"status": 200, "headers": {"Content-Type": "application/json"},
                 "body": '{"agreements":0,"negotiations":0,"countedAt":"{{now}}"}',
                 "transformers": ["response-template"]},
})
json.dump({"mappings": fixtures}, open(f"{seed}/agents/mappings/agents-defaults.json", "w"), indent=1)

# ---- stubs ----
PID = "(5a0e0000|10ad0000)-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"
CRED = ids["agent-default.example"]
USER = "5a0e0000-0000-4000-8000-0000000000a1"
PEM = "-----BEGIN PUBLIC KEY-----\\nMFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEb2Rysur9oTJVtptNNoGsHOMXW30h\\nGAm9FiybDpmsXsdrW1zsxSu+bBCBM8wUpemGx5H2Eb2p247dxam1AAAAAAAAAA==\\n-----END PUBLIC KEY-----"
IDX = "{{request.pathSegments.[4]}}"  # /idp/tier1/v2/participants/{id}
IDC = "{{request.pathSegments.[3]}}"  # /catalogue/v1/participants/{id}, /onboarding/v1/participants/{id}
NOW = "{{now}}"

participant_core = (
    f'"id":"{IDX}","organization":"Smoke Participant","tierOnePublicKey":"{PEM}",'
    f'"applicantEmail":"smoke@participant.example","isAuthority":false,'
    f'"creationTimestamp":"2026-01-01T00:00:00Z","updateTimestamp":"2026-01-01T00:00:00Z"'
)
agents = ('[{"credentialId":"%s","credentialStatus":"VALID","tier2Fqdn":"agent-default.example",'
          '"registrationTimestamp":"2026-01-01T00:00:00Z"}]' % CRED)
delta = '"participantRoles":["PROVIDER","CONSUMER"],"agents":' + agents


def m(name, method, path_pattern, body, status=200, priority=9, extra=None, ctype="application/json"):
    r = {"name": name, "priority": priority,
         "request": {"method": method, "urlPathPattern": path_pattern},
         "response": {"status": status, "transformers": ["response-template"]}}
    if body is not None:
        r["response"]["body"] = body
        r["response"]["headers"] = {"Content-Type": ctype}
    if extra:
        r["request"].update(extra)
    return r


cred_item = (
    '{"credentialId":"%s","expiryDate":"2070-01-23T14:00:00Z","issuanceDate":"2026-01-21T14:00:00Z",'
    '"lastStatusChangeDate":"2026-01-21T14:00:00Z","status":"VALID",'
    '"participant":{"id":"%s","organization":"Smoke Participant","creationTimestamp":"2026-01-01T00:00:00Z",'
    '"updateTimestamp":"2026-01-01T00:00:00Z"}}' % (CRED, IDX))

maps = [
    m("smoke/load getParticipant", "GET", f"/idp/tier1/v2/participants/{PID}",
      "{" + participant_core + f',"status":"ACTIVE","statusChangeTimestamp":"2026-01-01T00:00:00Z",{delta}' + "}"),
    m("smoke/load getParticipantStatus", "GET", f"/idp/tier1/v2/participants/{PID}/status",
      '{"id":"{{request.pathSegments.[4]}}","status":"ACTIVE"}'),
    m("smoke/load updateParticipantStatus", "PUT", f"/idp/tier1/v2/participants/{PID}/status",
      "{" + participant_core + f',"status":"{{{{jsonPath request.body \'$.status\'}}}}","statusChangeTimestamp":"{NOW}",{delta}' + "}"),
    m("smoke/load credentials list, VALID credential", "GET", f"/idp/tier1/v2/participants/{PID}/credentials",
      '{"self":"/participants/%s/credentials","page":0,"pageSize":100,"total":1,"renew":{"requested":false},"items":[%s]}' % (IDX, cred_item)),
    m("smoke/load credentials list, other statuses empty", "GET", f"/idp/tier1/v2/participants/{PID}/credentials",
      '{"self":"/participants/%s/credentials","page":0,"pageSize":100,"total":0,"renew":{"requested":false},"items":[]}' % IDX,
      priority=8, extra={"queryParameters": {"status": {"matches": "SUSPENDED|REVOKED|EXPIRED"}}}),
    {"name": "smoke/load updateCredential of the agent-default credential", "priority": 9,
     "request": {"method": "PATCH", "urlPath": f"/idp/tier1/v2/credentials/{CRED}"},
     "response": {"status": 200, "headers": {"Content-Type": "application/json"}, "transformers": ["response-template"],
                  "body": '{"credentialId":"%s","expiryDate":"2070-01-23T14:00:00Z","issuanceDate":"2026-01-21T14:00:00Z",'
                          '"lastStatusChangeDate":"%s","status":"{{jsonPath request.body \'$.status\'}}",'
                          '"participant":{"id":"5a0e0000-0000-0000-0000-000000000000","organization":"Smoke Participant",'
                          '"creationTimestamp":"2026-01-01T00:00:00Z","updateTimestamp":"2026-01-01T00:00:00Z"}}' % (CRED, NOW)}},
    {"name": "default getCredential (stateful extension adjusts status and participant)", "priority": 9,
     "request": {"method": "GET", "urlPathPattern": "/idp/tier1/v2/credentials/[^/]+"},
     "response": {"status": 200, "headers": {"Content-Type": "application/json", "X-Stub-Default": "true"},
                  "transformers": ["response-template"],
                  "body": '{"credentialId":"{{request.pathSegments.[4]}}","expiryDate":"2070-01-23T14:00:00Z",'
                          '"issuanceDate":"2026-01-21T14:00:00Z","lastStatusChangeDate":"2026-01-21T14:00:00Z","status":"VALID",'
                          '"participant":{"id":"00000000-0000-0000-0000-000000000000","organization":"Stub Participant",'
                          '"creationTimestamp":"2026-01-01T00:00:00Z","updateTimestamp":"2026-01-01T00:00:00Z"}}'}},
    m("smoke/load catalogue summary 0", "GET", f"/catalogue/v1/participants/{PID}/activeResourceDescriptionSummary",
      '{"participantId":"%s","active":0,"countedAt":"%s"}' % (IDC, NOW)),
    m("smoke/load onboarding tier1Users", "GET", f"/onboarding/v1/participants/{PID}/tier1Users",
      '{"participantId":"%s","userIds":["%s"],"recordedBy":"ONBOARDING"}' % (IDC, USER)),
    m("smoke/load usersroles GET user", "GET", "/usersroles/users/(5a0e0000|10ad0000)-[0-9a-f-]{27}",
      '{"id":"%s","firstName":"Smoke","lastName":"User","username":"smoke.user","email":"smoke.user@participant.example",'
      '"enabled":true,"federated":false,"roles":["T1UAR_M"]}' % "{{request.pathSegments.[2]}}"),
    m("smoke/load usersroles PUT user", "PUT", "/usersroles/users/(5a0e0000|10ad0000)-[0-9a-f-]{27}", None, status=204),
]
json.dump({"mappings": maps}, open(f"{seed}/stubs/mappings/stubs-defaults.json", "w"), indent=1)
