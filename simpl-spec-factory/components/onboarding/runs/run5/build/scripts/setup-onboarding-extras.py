#!/usr/bin/env python3
"""Keycloak additions the Onboarding backend needs on top of setup-realm.py (idempotent).

- Realm 'authority': confidential client 'onboarding-notifier' with a service account that may read users
  (realm-management view-users and query-users). The backend uses it to find the NOTARY users' e-mail addresses
  (D20: one e-mail to each Keycloak user with the NOTARY role). The authority realm has no onboarding-sa client.
- Realm 'onboarding': the client 'onboarding-sa' (imported with the realm) keeps its secret; checked here.

Admin API on KEYCLOAK_ADMIN_URL (default http://localhost:8393), master admin/admin as in setup-realm.py.
"""
import os
import sys

import requests

KC = os.environ.get("KEYCLOAK_ADMIN_URL", "http://localhost:8393")
NOTIFIER_SECRET = os.environ.get("KEYCLOAK_AUTHORITY_CLIENT_SECRET", "")
SA_SECRET = os.environ.get("KEYCLOAK_SERVICE_ACCOUNT_CLIENT_SECRET", "")


def admin_headers():
    r = requests.post(f"{KC}/realms/master/protocol/openid-connect/token",
                      data={"client_id": "admin-cli", "username": "admin", "password": "admin",
                            "grant_type": "password"}, timeout=10)
    r.raise_for_status()
    return {"Authorization": "Bearer " + r.json()["access_token"]}


def ok(r):
    if r.status_code not in (200, 201, 204, 409):
        sys.exit(f"{r.request.method} {r.url}: {r.status_code} {r.text[:300]}")
    return r


def ensure_client(h, realm, client_id, secret, user_roles):
    base = f"{KC}/admin/realms/{realm}"
    body = {"clientId": client_id, "enabled": True, "publicClient": False, "secret": secret,
            "serviceAccountsEnabled": True, "standardFlowEnabled": False, "directAccessGrantsEnabled": False,
            "clientAuthenticatorType": "client-secret", "protocol": "openid-connect"}
    found = ok(requests.get(f"{base}/clients", params={"clientId": client_id}, headers=h)).json()
    if found:
        cid = found[0]["id"]
        ok(requests.put(f"{base}/clients/{cid}", json={**found[0], **body}, headers=h))
    else:
        ok(requests.post(f"{base}/clients", json=body, headers=h))
        cid = ok(requests.get(f"{base}/clients", params={"clientId": client_id}, headers=h)).json()[0]["id"]
    sa = ok(requests.get(f"{base}/clients/{cid}/service-account-user", headers=h)).json()
    rm = ok(requests.get(f"{base}/clients", params={"clientId": "realm-management"}, headers=h)).json()[0]["id"]
    roles = [ok(requests.get(f"{base}/clients/{rm}/roles/{name}", headers=h)).json() for name in user_roles]
    ok(requests.post(f"{base}/users/{sa['id']}/role-mappings/clients/{rm}", json=roles, headers=h))
    print(f"{realm}/{client_id}: service account with {', '.join(user_roles)}")


def check_token(realm, client_id, secret):
    r = requests.post(f"{KC}/realms/{realm}/protocol/openid-connect/token",
                      data={"grant_type": "client_credentials", "client_id": client_id, "client_secret": secret},
                      timeout=10)
    if r.status_code != 200:
        sys.exit(f"client credentials for {realm}/{client_id} failed: {r.status_code} {r.text[:200]}")
    print(f"{realm}/{client_id}: client credentials token OK")


def brute_force_on(h, realm):
    """Threat model S2: temporary lockout after repeated failed logins (Keycloak defaults: 30 failures,
    growing wait up to 15 minutes, never permanent)."""
    base = f"{KC}/admin/realms/{realm}"
    current = requests.get(base, headers=h, timeout=15)
    ok(current)
    if not current.json().get("bruteForceProtected"):
        ok(requests.put(base, json={"bruteForceProtected": True, "permanentLockout": False}, headers=h, timeout=15))
    print(f"{realm}: brute-force protection on")


if __name__ == "__main__":
    if not NOTIFIER_SECRET or not SA_SECRET:
        sys.exit("KEYCLOAK_AUTHORITY_CLIENT_SECRET and KEYCLOAK_SERVICE_ACCOUNT_CLIENT_SECRET must be set")
    headers = admin_headers()
    ensure_client(headers, "authority", "onboarding-notifier", NOTIFIER_SECRET, ["view-users", "query-users", "view-realm"])
    check_token("authority", "onboarding-notifier", NOTIFIER_SECRET)
    check_token("onboarding", "onboarding-sa", SA_SECRET)
    brute_force_on(headers, "authority")
