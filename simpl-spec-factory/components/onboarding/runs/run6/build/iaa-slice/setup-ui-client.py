#!/usr/bin/env python3
"""Build-side realm set-up for the UI client (REG-018, D68). Runs after setup-realm.py; idempotent.

For client 'frontend-cli' in both realms:
- a mapper from the user attribute 'idp' to the token claim 'idp', so a user who logged in with eIDAS is seen as
  one in the UI (the upstream realm maps only the attribute 'test_idp');
- the two UI origins of the build as web origins and redirect URIs (4633, and 4634 with the eIDAS switch off).
"""
import os
import sys

import requests

KC = os.environ.get("KEYCLOAK_ADMIN_URL", "http://localhost:8393")
ORIGINS = ["http://localhost:4633", "http://localhost:4634"]

token = requests.post(
    f"{KC}/realms/master/protocol/openid-connect/token",
    data={"client_id": "admin-cli", "username": "admin", "password": "admin", "grant_type": "password"},
    timeout=10).json()["access_token"]
H = {"Authorization": "Bearer " + token}


def ok(r):
    if r.status_code not in (200, 201, 204, 409):
        sys.exit(f"{r.request.method} {r.url}: {r.status_code} {r.text[:300]}")
    return r


for realm in ("onboarding", "authority"):
    base = f"{KC}/admin/realms/{realm}"
    clients = ok(requests.get(f"{base}/clients", params={"clientId": "frontend-cli"}, headers=H, timeout=10)).json()
    if not clients:
        sys.exit(f"{realm}: client frontend-cli not found")
    c = clients[0]
    mappers = c.get("protocolMappers") or []
    if not any(m.get("config", {}).get("user.attribute") == "idp" for m in mappers):
        ok(requests.post(f"{base}/clients/{c['id']}/protocol-mappers/models", headers=H, timeout=10, json={
            "name": "idp-attribute", "protocol": "openid-connect", "protocolMapper": "oidc-usermodel-attribute-mapper",
            "config": {"user.attribute": "idp", "claim.name": "idp", "jsonType.label": "String",
                       "access.token.claim": "true", "id.token.claim": "true", "userinfo.token.claim": "true"}}))
    c = ok(requests.get(f"{base}/clients/{c['id']}", headers=H, timeout=10)).json()
    web = set(c.get("webOrigins") or [])
    redirects = set(c.get("redirectUris") or [])
    changed = False
    for o in ORIGINS:
        if "*" not in web and "+" not in web and o not in web:
            web.add(o)
            changed = True
        if "*" not in redirects and o + "/*" not in redirects:
            redirects.add(o + "/*")
            changed = True
    if changed:
        c["webOrigins"] = sorted(web)
        c["redirectUris"] = sorted(redirects)
        ok(requests.put(f"{base}/clients/{c['id']}", json=c, headers=H, timeout=10))
    print(f"{realm}/frontend-cli: idp mapper present, web origins {sorted(web)}")
