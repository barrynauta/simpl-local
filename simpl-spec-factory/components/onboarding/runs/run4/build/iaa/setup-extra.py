#!/usr/bin/env python3
"""Build-specific Keycloak set-up, run by stack.sh after setup-realm.py. Idempotent.

Gives the authority realm's service account 'test-client' the realm-management roles view-users,
query-users and view-realm (needed to list the users of a role), so the backend can read the e-mail
addresses of NOTARY users (D20). Also turns on brute-force protection in both realms (threat model S2):
temporary lockout after 10 failed logins. The upstream realm files and the gateway are not changed; this only
changes the running Keycloak.
"""
import os
import sys

import requests

BASE = os.environ.get("KEYCLOAK_ADMIN_URL", "http://localhost:8393")


def admin_token():
    r = requests.post(f"{BASE}/realms/master/protocol/openid-connect/token",
                      data={"client_id": "admin-cli", "username": "admin", "password": "admin",
                            "grant_type": "password"}, timeout=20)
    r.raise_for_status()
    return r.json()["access_token"]


def main():
    h = {"Authorization": f"Bearer {admin_token()}"}
    realm = "authority"
    b = f"{BASE}/admin/realms/{realm}"
    clients = requests.get(f"{b}/clients", params={"clientId": "test-client"}, headers=h, timeout=20).json()
    if not clients:
        print("test-client not found in realm authority", file=sys.stderr)
        return 1
    sa = requests.get(f"{b}/clients/{clients[0]['id']}/service-account-user", headers=h, timeout=20).json()
    rm = requests.get(f"{b}/clients", params={"clientId": "realm-management"}, headers=h, timeout=20).json()[0]
    wanted = []
    for name in ("view-users", "query-users", "view-realm"):
        role = requests.get(f"{b}/clients/{rm['id']}/roles/{name}", headers=h, timeout=20)
        role.raise_for_status()
        wanted.append(role.json())
    r = requests.post(f"{b}/users/{sa['id']}/role-mappings/clients/{rm['id']}", json=wanted, headers=h, timeout=20)
    if r.status_code not in (200, 204):
        print(f"role mapping failed: {r.status_code} {r.text}", file=sys.stderr)
        return 1
    print("authority/test-client: view-users, query-users and view-realm granted")
    for name in ("onboarding", "authority"):
        rr = requests.put(f"{BASE}/admin/realms/{name}", headers=h, timeout=20,
                          json={"bruteForceProtected": True, "permanentLockout": False, "failureFactor": 10,
                                "waitIncrementSeconds": 60, "maxFailureWaitSeconds": 900,
                                "maxDeltaTimeSeconds": 43200, "quickLoginCheckMilliSeconds": 1000,
                                "minimumQuickLoginWaitSeconds": 60})
        if rr.status_code not in (200, 204):
            print(f"brute-force setting failed for {name}: {rr.status_code} {rr.text}", file=sys.stderr)
            return 1
    print("onboarding, authority: brute-force protection on (10 failures, temporary lockout)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
