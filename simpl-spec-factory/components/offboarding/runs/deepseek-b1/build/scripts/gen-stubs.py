#!/usr/bin/env python3
"""Generate the WireMock default mappings for the stubs and agents containers.

The stateful IdP operations (PUT status, PATCH credential and the stateful reads) get catch-all
mappings that the StatefulIdpTransformer overrides; the smoke (5a0e0000-) and load (10ad0000-)
participants get full "every check passes" mappings with the agent-default credentialId injected
from certs/credential-ids.json (E102, E112).
"""
import json
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
STUBS = os.path.join(ROOT, "stubs", "mappings")
AGENTS = os.path.join(ROOT, "agents", "mappings")

HOSTS = ["agent-%02d.example" % i for i in range(1, 61)] + ["agent-default.example"]

with open(os.path.join(ROOT, "certs", "credential-ids.json")) as f:
    CRED = json.load(f)

AGENT_DEFAULT_CRED = CRED["agent-default.example"]


def write_mappings(dirpath, mappings):
    os.makedirs(dirpath, exist_ok=True)
    for name, mapping in mappings:
        resp = mapping.get("response")
        # WireMock 3.13.2 does not set Content-Type for jsonBody; the backend's RestClient needs it.
        if isinstance(resp, dict) and "jsonBody" in resp:
            resp.setdefault("headers", {})["Content-Type"] = "application/json"
        with open(os.path.join(dirpath, name + ".json"), "w") as f:
            json.dump(mapping, f, indent=2)


def idp_catchalls():
    return [
        ("catchall-put-status", {
            "request": {"method": "PUT", "urlPathPattern": ".*/participants/[^/]+/status"},
            "response": {"status": 200, "jsonBody": {"id": "00000000-0000-0000-0000-000000000000", "status": "OFFBOARDING"}},
        }),
        ("catchall-patch-credential", {
            "request": {"method": "PATCH", "urlPathPattern": ".*/credentials/[^/]+"},
            "response": {"status": 200, "jsonBody": {"credentialId": "z", "status": "REVOKED"}},
        }),
        ("catchall-get-status", {
            "request": {"method": "GET", "urlPathPattern": ".*/participants/[^/]+/status"},
            "response": {"status": 200, "jsonBody": {"id": "00000000-0000-0000-0000-000000000000", "status": "ACTIVE"}},
        }),
        ("catchall-get-credentials", {
            "request": {"method": "GET", "urlPathPattern": ".*/participants/[^/]+/credentials"},
            "response": {"status": 200, "jsonBody": {"items": []}},
        }),
        ("catchall-get-credential", {
            "request": {"method": "GET", "urlPathPattern": ".*/credentials/[^/]+"},
            "response": {"status": 200, "jsonBody": {"credentialId": "z", "status": "VALID"}},
        }),
    ]


def smoke_mappings():
    prefix = "5a0e0000-"
    pid = "{{request.pathSegments.[4]}}"
    return [
        ("smoke-get-participant", {
            "request": {"method": "GET", "urlPathPattern": ".*/participants/" + prefix + "[^/]+$"},
            "response": {
                "status": 200,
                "transformers": ["response-template"],
                "jsonBody": {
                    "id": pid,
                    "organization": "Smoke Participant",
                    "tierOnePublicKey": "-----BEGIN PUBLIC KEY-----\\nMFUwEwYHKoZIzj0CAQYIKoZIzj0DAQQDPgAEb2Rysur9oTJVtptNNoGsHOMXW30h\\n-----END PUBLIC KEY-----",
                    "applicantEmail": "smoke@ga.example",
                    "isAuthority": False,
                    "creationTimestamp": "2026-01-01T00:00:00Z",
                    "updateTimestamp": "2026-01-01T00:00:00Z",
                    "status": "ACTIVE",
                    "statusChangeTimestamp": "2026-01-01T00:00:00Z",
                    "participantRoles": ["PROVIDER", "CONSUMER"],
                    "agents": [{
                        "credentialId": AGENT_DEFAULT_CRED,
                        "credentialStatus": "VALID",
                        "tier2Fqdn": "agent-default.example",
                        "registrationTimestamp": "2026-01-01T00:00:00Z",
                    }],
                },
            },
        }),
        ("smoke-get-credentials", {
            "request": {"method": "GET", "urlPathPattern": ".*/participants/" + prefix + "[^/]+/credentials"},
            "response": {
                "status": 200,
                "jsonBody": {
                    "items": [{
                        "credentialId": AGENT_DEFAULT_CRED,
                        "expiryDate": "2070-01-01T00:00:00Z",
                        "issuanceDate": "2026-01-01T00:00:00Z",
                        "lastStatusChangeDate": "2026-01-01T00:00:00Z",
                        "status": "VALID",
                    }],
                },
            },
        }),
    ]


def load_mappings():
    prefix = "10ad0000-"
    pid = "{{request.pathSegments.[4]}}"
    return [
        ("load-get-participant", {
            "request": {"method": "GET", "urlPathPattern": ".*/participants/" + prefix + "[^/]+$"},
            "response": {
                "status": 200,
                "transformers": ["response-template"],
                "jsonBody": {
                    "id": pid,
                    "organization": "Load Participant",
                    "tierOnePublicKey": "-----BEGIN PUBLIC KEY-----\\nMFUwEwYHKoZIzj0CAQYIKoZIzj0DAQQDPgAEb2Rysur9oTJVtptNNoGsHOMXW30h\\n-----END PUBLIC KEY-----",
                    "applicantEmail": "load@ga.example",
                    "isAuthority": False,
                    "creationTimestamp": "2026-01-01T00:00:00Z",
                    "updateTimestamp": "2026-01-01T00:00:00Z",
                    "status": "ACTIVE",
                    "statusChangeTimestamp": "2026-01-01T00:00:00Z",
                    "participantRoles": ["PROVIDER", "CONSUMER"],
                    "agents": [{
                        "credentialId": AGENT_DEFAULT_CRED,
                        "credentialStatus": "VALID",
                        "tier2Fqdn": "agent-default.example",
                        "registrationTimestamp": "2026-01-01T00:00:00Z",
                    }],
                },
            },
        }),
        ("load-get-credentials", {
            "request": {"method": "GET", "urlPathPattern": ".*/participants/" + prefix + "[^/]+/credentials"},
            "response": {
                "status": 200,
                "jsonBody": {
                    "items": [{
                        "credentialId": AGENT_DEFAULT_CRED,
                        "expiryDate": "2070-01-01T00:00:00Z",
                        "issuanceDate": "2026-01-01T00:00:00Z",
                        "lastStatusChangeDate": "2026-01-01T00:00:00Z",
                        "status": "VALID",
                    }],
                },
            },
        }),
    ]


def neighbour_mappings():
    """Catalogue, Onboarding and Users and Roles defaults for smoke/load participants."""
    return [
        ("catalogue-summary", {
            "request": {"method": "GET", "urlPathPattern": ".*/participants/(5a0e0000|10ad0000)-[^/]+/activeResourceDescriptionSummary"},
            "response": {"status": 200, "jsonBody": {"participantId": "00000000-0000-0000-0000-000000000000", "active": 0, "countedAt": "2026-01-01T00:00:00Z"}},
        }),
        ("onboarding-tier1users", {
            "request": {"method": "GET", "urlPathPattern": ".*/participants/(5a0e0000|10ad0000)-[^/]+/tier1Users"},
            "response": {"status": 200, "jsonBody": {"participantId": "00000000-0000-0000-0000-000000000000", "userIds": ["7a0e0000-0000-0000-0000-000000000001"], "recordedBy": "onboarding"}},
        }),
        ("usersroles-get-user", {
            "request": {"method": "GET", "urlPathPattern": ".*/users/7a0e0000-0000-0000-0000-000000000001$"},
            "response": {"status": 200, "jsonBody": {"id": "7a0e0000-0000-0000-0000-000000000001", "username": "smokeuser", "firstName": "Smoke", "lastName": "User", "email": "smoke@ga.example", "roles": [], "enabled": True, "federated": False}},
        }),
        ("usersroles-put-user", {
            "request": {"method": "PUT", "urlPathPattern": ".*/users/[^/]+$"},
            "response": {"status": 200, "jsonBody": {}},
        }),
    ]


def agent_mappings():
    mappings = []
    for host in HOSTS:
        mappings.append(("credential-id-" + host, {
            "request": {"method": "GET", "urlPath": "/test-fixtures/agent-credential-id/" + host},
            "response": {"status": 200, "body": CRED[host], "headers": {"Content-Type": "text/plain"}},
        }))
    # agent-default answers the contract check with nothing active; other hosts answer 404 (D108).
    mappings.append(("contract-agent-default", {
        "request": {"method": "GET", "urlPath": "/contract/v1/activeContractSummary", "headers": {"Host": {"equalTo": "agent-default.example"}}},
        "response": {"status": 200, "jsonBody": {"agreements": 0, "negotiations": 0, "countedAt": "2026-01-01T00:00:00Z"}},
    }))
    return mappings


def main():
    write_mappings(STUBS, idp_catchalls() + smoke_mappings() + load_mappings() + neighbour_mappings())
    write_mappings(AGENTS, agent_mappings())
    print("wrote stubs and agents mappings")


if __name__ == "__main__":
    main()
