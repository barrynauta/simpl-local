#!/usr/bin/env python3
"""Writes the default WireMock mappings of the 'stubs' service (smoke 5a0e0000- and load 10ad0000- participants).
Run once by hand after a change; the outputs are committed: stack/stubs/mappings/*.json and the two files
with the agent credential id placeholder in stack/certs/templates/ (filled by the certs service at stack start)."""
import json, os
HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "mappings")
TPL = os.path.join(HERE, "..", "certs", "templates")
os.makedirs(OUT, exist_ok=True)
os.makedirs(TPL, exist_ok=True)
IDP = "/idp/tier1/v2"
PID = "(5a0e0000|10ad0000)-[^/]+"
TS = "2026-01-01T00:00:00Z"
J = {"Content-Type": "application/json"}

def mapping(name, method, pattern, body, status=200, priority=5, query=None, headers=J, templated=True):
    req = {"method": method, "urlPathPattern": pattern}
    if query:
        req["queryParameters"] = query
    resp = {"status": status}
    if body is not None:
        resp["body"] = body if isinstance(body, str) else json.dumps(body, indent=1)
        resp["headers"] = headers
    if templated:
        resp["transformers"] = ["response-template"]
    return {"name": name, "priority": priority, "request": req, "response": resp,
            "metadata": {"owner": "default-stack"}}

pid4 = "{{request.path.[4]}}"
participant = {
    "id": pid4, "organization": "Default Test Organization", "tierOnePublicKey": "default-test-tier1-public-key",
    "applicantEmail": "participant@default.example", "isAuthority": False,
    "creationTimestamp": TS, "updateTimestamp": TS,
    "status": "ACTIVE", "statusChangeTimestamp": TS, "participantRoles": ["CONSUMER"],
    "agents": [{"credentialId": "@@AGENT_DEFAULT_CREDENTIAL_ID@@", "credentialStatus": "VALID",
                "tier2Fqdn": "agent-default.example", "registrationTimestamp": TS}],
}
put_status = dict(participant, status="{{jsonPath request.body '$.status'}}")
cred_pid = "{{regexExtract request.path.[4] '(5a0e0000|10ad0000)-.*'}}"

def credential(cid, status, pid):
    return {"credentialId": cid, "status": status, "issuanceDate": TS, "expiryDate": "2036-01-01T00:00:00Z",
            "lastStatusChangeDate": TS,
            "participant": {"id": pid, "organization": "Default Test Organization", "creationTimestamp": TS,
                            "updateTimestamp": TS}}

list_pid = "{{request.path.[4]}}"
valid_list = {"page": 0, "pageSize": 10, "total": 1, "renew": {"requested": False},
              "items": [credential("c-" + list_pid, "VALID", list_pid)]}
empty_list = {"page": 0, "pageSize": 10, "total": 0, "renew": {"requested": False}, "items": []}

files = {}
# getParticipant and PUT status contain the agent credential id: templates, finished by the certs service
files["idp-get-participant"] = mapping("default getParticipant", "GET", f"{IDP}/participants/{PID}", participant)
files["idp-put-status"] = mapping("default updateParticipantStatus", "PUT", f"{IDP}/participants/{PID}/status", put_status)
files["idp-get-status"] = mapping("default getParticipantStatus", "GET", f"{IDP}/participants/{PID}/status",
                                  {"id": pid4, "status": "ACTIVE"})
files["idp-credentials-other"] = mapping("default credential list, status other than VALID", "GET",
        f"{IDP}/participants/{PID}/credentials", empty_list, priority=1,
        query={"status": {"matches": "EXPIRED|REVOKED|SUSPENDED"}})
files["idp-credentials-valid"] = mapping("default credential list, one VALID", "GET",
        f"{IDP}/participants/{PID}/credentials", valid_list)
files["idp-get-credential"] = mapping("default getCredential", "GET", f"{IDP}/credentials/c-{PID}",
        credential("{{request.path.[4]}}", "VALID", cred_pid))
files["idp-patch-credential"] = mapping("default updateCredential", "PATCH", f"{IDP}/credentials/c-{PID}",
        credential("{{request.path.[4]}}", "{{jsonPath request.body '$.status'}}", cred_pid))
files["catalogue-summary"] = mapping("default Catalogue count 0", "GET",
        f"/catalogue/v1/participants/{PID}/activeResourceDescriptionSummary",
        {"participantId": "{{request.path.[3]}}", "active": 0, "countedAt": "{{now}}"})
t1 = {"participantId": "{{request.path.[3]}}", "userIds": ["{{request.path.[3]}}"], "recordedBy": "ONBOARDING"}
files["onboarding-tier1users"] = mapping("default Onboarding tier1Users", "GET",
        f"/onboarding/v1/participants/{PID}/tier1Users", t1)
t1b = {"participantId": "{{request.path.[4]}}", "userIds": ["{{request.path.[4]}}"], "recordedBy": "ONBOARDING"}
files["onboarding-tier1users-v1"] = mapping("default Onboarding tier1Users (base + /v1 path of D105)", "GET",
        f"/onboarding/v1/v1/participants/{PID}/tier1Users", t1b)
user = {"id": "{{request.path.[2]}}", "username": "user-{{request.path.[2]}}", "firstName": "Default",
        "lastName": "User", "email": "user@default.example", "roles": [], "enabled": True, "federated": False}
files["usersroles-get-user"] = mapping("default Users and Roles getUserById", "GET",
        "/usersroles/users/(5a0e0000|10ad0000)-[^/]+", user)
files["usersroles-put-user"] = mapping("default Users and Roles updateUserById (204 as published)", "PUT",
        "/usersroles/users/(5a0e0000|10ad0000)-[^/]+", None, status=204, templated=False)

# the three with the placeholder go to the certs templates, the rest straight into mappings/
for name, m in files.items():
    text = json.dumps(m, indent=1)
    target = TPL if "@@AGENT_DEFAULT_CREDENTIAL_ID@@" in text else OUT
    with open(os.path.join(target, name + ".json"), "w") as f:
        f.write(text + "\n")
