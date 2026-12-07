"""Writes the static default mappings of the 'stubs' WireMock (E102). The participant read for the smoke and load
prefixes needs the agent-default.example credentialId, so certgen writes that one at stack start."""
import json
import os

PREFIX = "(5a0e0000|10ad0000)-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"
ANY = "[^/]+"
USER = "5a0e0000-0000-4000-8000-0000000000a1"
J = {"Content-Type": "application/json"}


def m(name, method, pattern, status, body=None, priority=5, query=None, templated=True, headers=J):
    req = {"method": method, "urlPathPattern": pattern}
    if query:
        req["queryParameters"] = query
    resp = {"status": status, "headers": headers}
    if body is not None:
        resp["jsonBody" if not isinstance(body, str) else "body"] = body
    if templated:
        resp["transformers"] = ["response-template"]
    return name, {"name": name, "priority": priority, "request": req, "response": resp}


maps = [
    m("idp-list-default", "GET", "/idp/tier1/v2/participants", 200,
      {"page": 0, "pageSize": 10, "total": 0, "items": []}, priority=10, templated=False),
    m("idp-status-default", "GET", f"/idp/tier1/v2/participants/{PREFIX}/status", 200,
      {"id": "{{request.path.[4]}}", "status": "ACTIVE"}),
    m("idp-put-status", "PUT", f"/idp/tier1/v2/participants/{ANY}/status", 200,
      {"id": "{{request.path.[4]}}", "organization": "Stub participant", "tierOnePublicKey": "stub",
       "creationTimestamp": "2026-01-05T09:00:00Z", "updateTimestamp": "{{now}}",
       "status": "{{jsonPath request.body '$.status'}}", "statusChangeTimestamp": "{{now}}",
       "participantRoles": ["PROVIDER", "CONSUMER"], "agents": []}, priority=9),
    m("idp-credentials-other", "GET", f"/idp/tier1/v2/participants/{PREFIX}/credentials", 200,
      {"page": 0, "pageSize": 100, "total": 0, "items": []}, priority=6),
    m("idp-credential-read", "GET", f"/idp/tier1/v2/credentials/{ANY}", 200,
      {"credentialId": "{{request.path.[4]}}", "status": "VALID", "issuanceDate": "2026-01-05T09:00:00Z",
       "expiryDate": "2070-01-23T14:00:00Z"}, priority=9),
    m("idp-credential-patch", "PATCH", f"/idp/tier1/v2/credentials/{ANY}", 200,
      {"credentialId": "{{request.path.[4]}}", "status": "{{jsonPath request.body '$.status'}}",
       "issuanceDate": "2026-01-05T09:00:00Z", "expiryDate": "2070-01-23T14:00:00Z"}, priority=9),
    m("catalogue-summary-default", "GET", f"/catalogue/v1/participants/{PREFIX}/activeResourceDescriptionSummary",
      200, {"participantId": "{{request.path.[3]}}", "active": 0, "countedAt": "{{now}}"}),
    m("onboarding-tier1users-default", "GET", f"/onboarding/v1/participants/{PREFIX}/tier1Users", 200,
      {"participantId": "{{request.path.[3]}}", "userIds": [USER], "recordedBy": "ONBOARDING"}),
    m("usersroles-get-default", "GET", f"/usersroles/users/{USER}", 200,
      {"id": USER, "username": "smoke.user", "firstName": "Smoke", "lastName": "User",
       "email": "smoke.user@participant.example", "enabled": True, "roles": ["SD_PUBLISHER"]}, templated=False),
    m("usersroles-put-default", "PUT", f"/usersroles/users/{USER}", 200, None, templated=False, headers={}),
]
# certgen writes the participant read and the VALID credential list (they carry the agent's credentialId)
os.makedirs("mappings", exist_ok=True)
for name, body in maps:
    with open(f"mappings/{name}.json", "w") as f:
        json.dump(body, f, indent=1)
