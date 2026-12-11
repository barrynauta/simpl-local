#!/usr/bin/env python3
"""Prepares upstream's Keycloak (simpl-iaa stack) for the factory's test suite (decision E1 users).

Realm 'onboarding' gets all nine E1 test users, so the suite can also call the backend directly.
Realm 'authority' gets the management-side users (notary1, manager1, both1, other1): through the Tier 1
gateway, onboarding-realm tokens are accepted only on /onboardingApplicantApi, and notaries and template
managers are authority-realm users on /onboardingManagementApi, as upstream is deployed.

Per realm:
- roles NOTARY, T2IAA_M and SD_PUBLISHER added where missing (SD_PUBLISHER is an unrelated role for 403 tests);
- public test client 'onboarding-tests' (password grant). Tokens carry the realm roles in realm_access.roles
  (read by the suite) and in claim 'client-roles' (read by upstream, as client frontend-cli), claim
  authProvider (EIDAS for eidas1, SIMPL_AUTH for the others), idp ('eidas' for eidas1, as upstream
  TierOneAuthInfoJwtCodec reads it; 'keycloak' for the others) and audience onboarding-be;
- password policy without notContainsUsername and notEmail (those two make any E1-style password
  impossible); passwords are user name + SUFFIX, which meets upstream's other rules;
- 'e-mail as user name' off, so the suite logs in as applicant1 and so on;
- APPLICANT stays in upstream's default roles (every registered user is an applicant there). The build
  gives the role on the first request (D14); scenarios on users without a role show that difference.
  setup(..., drop_applicant_default=True) takes it out, to test E1 exactly.
Idempotent. Keycloak admin API straight on port 51180 (master admin/admin, as the stack's lib.sh).
Run again after every `docker compose -p simpl-iaa down -v`.
"""
import base64
import json

import requests

import os
KC = os.environ.get("KEYCLOAK_ADMIN_URL", "http://localhost:8393")
SUFFIX = "-Pass1!"
USERS = {
    "applicant1": ["APPLICANT"], "applicant2": ["APPLICANT"], "newuser1": [], "newuser2": [],
    "notary1": ["NOTARY"], "manager1": ["T2IAA_M"], "both1": ["NOTARY", "T2IAA_M"],
    "other1": ["SD_PUBLISHER"], "eidas1": [],
}
MANAGEMENT_USERS = ("notary1", "manager1", "both1", "other1")

H = {"Authorization": "Bearer " + requests.post(
    f"{KC}/realms/master/protocol/openid-connect/token",
    data={"client_id": "admin-cli", "username": "admin", "password": "admin", "grant_type": "password"},
    timeout=10).json()["access_token"]}


def ok(r):
    if r.status_code not in (200, 201, 204, 409):
        raise SystemExit(f"{r.request.method} {r.url}: {r.status_code} {r.text[:300]}")
    return r


def client_body():
    def mapper(name, kind, cfg):
        return {"name": name, "protocol": "openid-connect", "protocolMapper": kind, "config": cfg}
    claims = {"access.token.claim": "true", "id.token.claim": "true", "userinfo.token.claim": "true"}
    return {
        "clientId": "onboarding-tests", "publicClient": True, "directAccessGrantsEnabled": True,
        "standardFlowEnabled": False, "fullScopeAllowed": True,
        "protocolMappers": [
            mapper("client-roles", "oidc-usermodel-realm-role-mapper",
                   {"claim.name": "client-roles", "multivalued": "true", "jsonType.label": "String", **claims}),
            mapper("authProvider", "oidc-usermodel-attribute-mapper",
                   {"user.attribute": "authProvider", "claim.name": "authProvider", "jsonType.label": "String", **claims}),
            mapper("idp", "oidc-usermodel-attribute-mapper",
                   {"user.attribute": "idp", "claim.name": "idp", "jsonType.label": "String", **claims}),
            mapper("aud-onboarding-be", "oidc-audience-mapper",
                   {"included.custom.audience": "onboarding-be", "access.token.claim": "true"}),
        ],
    }


def setup(realm_name, users, drop_applicant_default):
    B = f"{KC}/admin/realms/{realm_name}"
    realm = ok(requests.get(B, headers=H)).json()
    policy = " and ".join(p for p in (realm.get("passwordPolicy") or "").split(" and ")
                          if p and not p.startswith(("notContainsUsername", "notEmail")))
    # S2 (threat model): brute-force protection on, temporary lockout only, so a test run cannot lock a user for good
    ok(requests.put(B, json={"passwordPolicy": policy, "registrationEmailAsUsername": False,
                             "bruteForceProtected": True, "permanentLockout": False, "failureFactor": 30,
                             "waitIncrementSeconds": 60, "maxFailureWaitSeconds": 900,
                             "maxDeltaTimeSeconds": 43200}, headers=H))

    # users left over from a run with e-mail as user name
    for u in requests.get(f"{B}/users", params={"max": 500}, headers=H).json():
        if u["username"].endswith("@example.org") and u["username"].split("@")[0] in users:
            ok(requests.delete(f"{B}/users/{u['id']}", headers=H))

    if drop_applicant_default:
        comp = f"{B}/roles/default-roles-{realm_name}/composites"
        app = [r for r in ok(requests.get(comp + "/realm", headers=H)).json() if r["name"] == "APPLICANT"]
        if app:
            ok(requests.delete(comp, json=app, headers=H))

    prof = ok(requests.get(f"{B}/users/profile", headers=H)).json()
    for attr in ("authProvider", "idp"):
        if not any(a["name"] == attr for a in prof["attributes"]):
            prof["attributes"].append({"name": attr, "displayName": attr,
                                       "permissions": {"view": ["admin"], "edit": ["admin"]}, "multivalued": False})
    ok(requests.put(f"{B}/users/profile", json=prof, headers=H))

    for role in ("NOTARY", "T2IAA_M", "SD_PUBLISHER", "APPLICANT"):
        ok(requests.post(f"{B}/roles", json={"name": role}, headers=H))

    body = client_body()
    existing = requests.get(f"{B}/clients", params={"clientId": "onboarding-tests"}, headers=H).json()
    if existing:
        ok(requests.put(f"{B}/clients/{existing[0]['id']}", json={**existing[0], **body}, headers=H))
    else:
        ok(requests.post(f"{B}/clients", json=body, headers=H))

    for name, roles in users.items():
        user = {"username": name, "enabled": True, "emailVerified": True, "firstName": name.capitalize(),
                "lastName": "Test", "email": f"{name}@example.org", "requiredActions": [],
                "attributes": {"authProvider": ["EIDAS" if name == "eidas1" else "SIMPL_AUTH"],
                               "idp": ["eidas" if name == "eidas1" else "keycloak"]}}
        ok(requests.post(f"{B}/users", json=user, headers=H))
        uid = requests.get(f"{B}/users", params={"username": name, "exact": "true"}, headers=H).json()[0]["id"]
        ok(requests.put(f"{B}/users/{uid}", json=user, headers=H))
        ok(requests.put(f"{B}/users/{uid}/reset-password",
                        json={"type": "password", "value": name + SUFFIX, "temporary": False}, headers=H))
        if roles:
            reps = [requests.get(f"{B}/roles/{r}", headers=H).json() for r in roles]
            ok(requests.post(f"{B}/users/{uid}/role-mappings/realm", json=reps, headers=H))

    probe = next(iter(users))
    t = requests.post(f"{KC}/realms/{realm_name}/protocol/openid-connect/token",
                      data={"grant_type": "password", "client_id": "onboarding-tests", "username": probe,
                            "password": probe + SUFFIX, "scope": "openid"}, timeout=10).json()["access_token"]
    p = t.split(".")[1]
    c = json.loads(base64.urlsafe_b64decode(p + "=" * (-len(p) % 4)))
    print(f"{realm_name}/{probe}: client-roles={c.get('client-roles')} authProvider={c.get('authProvider')} idp={c.get('idp')} aud={c.get('aud')}")


setup("onboarding", USERS, False)   # APPLICANT stays a default role, as upstream is deployed
setup("authority", {k: USERS[k] for k in MANAGEMENT_USERS}, False)
