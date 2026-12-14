"""Bodies the stubs answer with. fixtures/validate_stubs.py checks them against the neighbour contracts."""
import datetime
import uuid

PUBLIC_KEY = ("-----BEGIN PUBLIC KEY-----\nMFUwEwYHKoZIzj0CAQYIKoZIzj0DAQQDPgAEb2Rysur9oTJVtptNNoGsHOMXW30h"
              "GAm9FiybDpmsXsdrW1zsxSu+bBCBM8wUpemGx5H2Eb2p247dxam1\n-----END PUBLIC KEY-----")


def now():
    return datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")


def agent_entry(credential_id, status, fqdn):
    return {"credentialId": credential_id, "credentialStatus": status, "tier2Fqdn": fqdn,
            "registrationTimestamp": "2025-01-21T14:00:00Z"}


def participant(pid, organization, status, roles, agents, email=None, authority=False):
    body = {"id": pid, "organization": organization, "tierOnePublicKey": PUBLIC_KEY, "isAuthority": authority,
            "status": status, "statusChangeTimestamp": "2026-01-01T00:00:00Z", "participantRoles": roles,
            "agents": agents, "creationTimestamp": "2025-01-20T17:32:28Z",
            "updateTimestamp": "2026-01-01T00:00:00Z"}
    if email:
        body["applicantEmail"] = email
    return body


def participant_status(pid, status):
    return {"id": pid, "status": status}


def credential(credential_id, status, pid, organization):
    return {"credentialId": credential_id, "status": status,
            "issuanceDate": "2025-01-21T14:00:00Z",
            "expiryDate": "2025-06-01T00:00:00Z" if status == "EXPIRED" else "2070-01-23T14:00:00Z",
            "lastStatusChangeDate": "2025-01-21T14:00:00Z",
            "participant": {"id": pid, "organization": organization,
                            "creationTimestamp": "2025-01-20T17:32:28Z",
                            "updateTimestamp": "2026-01-01T00:00:00Z"}}


def credential_page(items, page, page_size, total):
    return {"renew": {"requested": False}, "items": items, "page": page, "pageSize": page_size, "total": total}


def contract_summary(agreements, negotiations):
    return {"agreements": agreements, "negotiations": negotiations, "countedAt": now()}


def catalogue_summary(pid, active):
    return {"participantId": pid, "active": active, "countedAt": now()}


def tier1_users(pid, ids):
    return {"participantId": pid, "userIds": ids, "recordedBy": "ONBOARDING"}


def user(uid, name, enabled, roles):
    return {"id": uid, "username": "user-" + name.lower() + "-" + uid[:8], "firstName": "First" + name,
            "lastName": "Last" + name, "email": f"{name.lower()}.{uid[:8]}@acme.example", "roles": roles,
            "enabled": enabled, "federated": False}


NEIGHBOUR_STATUS_TYPES = {400: "invalidInput", 401: "authenticationRequired", 403: "accessDenied",
                          404: "resourceNotFound", 409: "invalidState", 500: "internalError",
                          502: "dependencyUnavailable", 503: "dependencyUnavailable", 504: "dependencyTimeout"}


# types a contract does not list are answered as internalError (the status code stays as asked)
CONTRACT_TYPES = {
    "catalogue": {"invalidInput", "authenticationRequired", "accessDenied", "notAcceptable", "invalidState",
                  "internalError", "dependencyUnavailable"},
    "contractManager": {"authenticationRequired", "accessDenied", "notAcceptable", "internalError",
                        "dependencyUnavailable", "dependencyTimeout"},
}


def problem(api, status, kind=None):
    kind = kind or NEIGHBOUR_STATUS_TYPES.get(status, "internalError")
    if api in CONTRACT_TYPES and kind not in CONTRACT_TYPES[api]:
        kind = "dependencyUnavailable" if status == 504 else "internalError"
    return {"type": f"urn:problem-type:simpl:{api}:{kind}", "title": kind, "status": status,
            "detail": "stubbed answer", "instance": "urn:uuid:" + str(uuid.uuid4())}
