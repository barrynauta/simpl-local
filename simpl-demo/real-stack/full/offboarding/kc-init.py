#!/usr/bin/env python3
"""Phase 5: Keycloak objects of the Off-boarding service in the REAL authority realm (plan 5.3 "Tokens", deviation D15). Idempotent, Keycloak admin API.
The shape follows the test realm of run 5 (spec-factory-runs/simpl-open-offboarding-run5/build/work/keycloak/realm-simpl.json): the same client names, the same client scopes,
standard token exchange on offboarding-be. Done through the admin API instead of editing keycloak/authority-realm.json (a byte copy of the chart file, D18).
  client scopes   aud-offboarding-be, aud-identity-provider (audience mappers), participant:read, participant:offboard, resourceDescription:read, user:disable, tier1Users:read
  identity-provider   bearer only client, the audience of the exchanged operator token (ServiceTokens.exchangeAudience)
  offboarding-be      confidential, secret from OFFB_CLIENT_SECRET, service account with the realm role IATTR_M (the operator role of the stories), standard token exchange,
                      default scopes basic roles aud-identity-provider, the five service scopes optional
  offboarding-cli     public, password grant, for the smoke scripts only (like offboarding-tests of run 5), default scope aud-offboarding-be
  offboarding-ui      public, authorization code with PKCE S256, redirect URIs of https://offboarding-ui.simpl.test:8443, default scope aud-offboarding-be (audience of the token)
The Off-boarding service takes IATTR_M from realm_access.roles (TokenValidator.holdsRole), which is where the real realm puts it (realm role IATTR_M of authority.json).
"""
import json, os, sys, time, urllib.parse, urllib.request, urllib.error

KC = os.environ.get("KC", "http://keycloak:8080")
REALM = os.environ.get("REALM", "authority")
SECRET = os.environ.get("OFFB_CLIENT_SECRET", "offboarding-be-secret")
UI_HOST = os.environ.get("UI_ORIGIN", "https://offboarding-ui.simpl.test:8443")
SCOPES = ["participant:read", "participant:offboard", "resourceDescription:read", "user:disable", "tier1Users:read"]

def call(method, path, body=None, token=None, form=None):
    h = {}
    data = None
    if token: h["Authorization"] = "Bearer " + token
    if form is not None:
        data = urllib.parse.urlencode(form).encode(); h["Content-Type"] = "application/x-www-form-urlencoded"
    elif body is not None:
        data = json.dumps(body).encode(); h["Content-Type"] = "application/json"
    req = urllib.request.Request(KC + path, data=data, headers=h, method=method)
    try:
        with urllib.request.urlopen(req, timeout=30) as r:
            raw = r.read(); return r.status, (json.loads(raw) if raw and r.headers.get("Content-Type", "").startswith("application/json") else raw.decode()), r.headers
    except urllib.error.HTTPError as e:
        raw = e.read().decode(); return e.code, raw, e.headers

for _ in range(60):
    try:
        s, t, _h = call("POST", "/realms/master/protocol/openid-connect/token", form={"client_id": "admin-cli", "username": "admin", "password": "admin", "grant_type": "password"})
        if s == 200: tok = t["access_token"]; break
    except Exception: pass
    time.sleep(5)
else: sys.exit("keycloak admin not reachable")
A = "/admin/realms/" + REALM

def find(coll, key, val):
    s, items, _ = call("GET", f"{A}/{coll}?{key}={urllib.parse.quote(val)}" + ("&first=0&max=200" if coll == "clients" else ""), token=tok)
    for i in items:
        if i.get(key if coll != "client-scopes" else "name") == val: return i
    return None

def ensure_scope(name, mapper=None):
    sc = find("client-scopes", "name", name)
    if not sc:
        body = {"name": name, "protocol": "openid-connect", "attributes": {"include.in.token.scope": "false" if mapper else "true", "display.on.consent.screen": "false"}}
        if mapper: body["protocolMappers"] = [{"name": name, "protocol": "openid-connect", "protocolMapper": "oidc-audience-mapper",
            "config": {"access.token.claim": "true", "id.token.claim": "false", "introspection.token.claim": "true", "included.client.audience": mapper}}]
        s, t, _ = call("POST", f"{A}/client-scopes", body, tok); assert s == 201, (name, s, t)
        sc = find("client-scopes", "name", name); print("created client scope", name)
    return sc["id"]

def ensure_client(client_id, body):
    c = find("clients", "clientId", client_id)
    if c:
        body["id"] = c["id"]; s, t, _ = call("PUT", f"{A}/clients/{c['id']}", {**c, **body}, tok); assert s == 204, (client_id, s, t); print("updated client", client_id); return c["id"]
    s, t, h = call("POST", f"{A}/clients", body, tok); assert s == 201, (client_id, s, t); print("created client", client_id)
    return find("clients", "clientId", client_id)["id"]

def set_scopes(cid, kind, names):
    s, cur, _ = call("GET", f"{A}/clients/{cid}/{kind}-client-scopes", token=tok)
    have = {c["name"] for c in cur}
    for n in names:
        if n in have: continue
        sid = find("client-scopes", "name", n)["id"]
        s, t, _ = call("PUT", f"{A}/clients/{cid}/{kind}-client-scopes/{sid}", token=tok); assert s == 204, (n, s, t)

ids = {n: ensure_scope(n) for n in SCOPES}
ensure_scope("aud-offboarding-be", "offboarding-be"); ensure_scope("aud-identity-provider", "identity-provider")
ensure_client("identity-provider", {"clientId": "identity-provider", "enabled": True, "bearerOnly": True, "publicClient": False, "protocol": "openid-connect"})
be = ensure_client("offboarding-be", {"clientId": "offboarding-be", "enabled": True, "publicClient": False, "secret": SECRET, "serviceAccountsEnabled": True,
    "standardFlowEnabled": False, "directAccessGrantsEnabled": False, "fullScopeAllowed": True, "protocol": "openid-connect",
    "attributes": {"standard.token.exchange.enabled": "true"}})
# The real Identity Provider needs the claims of the Simpl plugin on every call that changes something (participant_id, credential_id, client-roles come from the realm's ds* client scopes, the same
# ones as client frontend-cli). Without them PATCH /credentials answered 401 (PHASE-5-LOG.md, finding 2). The exchanged operator token is issued to offboarding-be, so it gets them here.
PLUGIN_SCOPES = ["dsCredentialId", "dsRoles", "dsParticipantId", "dsAttributes", "dsPublicKey"]
set_scopes(be, "default", ["basic", "roles", "aud-identity-provider"] + PLUGIN_SCOPES); set_scopes(be, "optional", SCOPES)
ui = ensure_client("offboarding-ui", {"clientId": "offboarding-ui", "enabled": True, "publicClient": True, "standardFlowEnabled": True, "directAccessGrantsEnabled": False,
    "fullScopeAllowed": True, "protocol": "openid-connect", "redirectUris": [UI_HOST + "/*"], "webOrigins": [UI_HOST],
    "attributes": {"pkce.code.challenge.method": "S256", "post.logout.redirect.uris": UI_HOST + "/*"}})
set_scopes(ui, "default", ["basic", "profile", "roles", "aud-offboarding-be"])
# test client for scripts (run 5 has offboarding-tests the same way): password grant, token with the audience of the Off-boarding service. Not used by the UI.
cli = ensure_client("offboarding-cli", {"clientId": "offboarding-cli", "enabled": True, "publicClient": True, "standardFlowEnabled": False, "directAccessGrantsEnabled": True,
    "fullScopeAllowed": True, "protocol": "openid-connect"})
set_scopes(cli, "default", ["basic", "profile", "roles", "aud-offboarding-be"])
# the service account of offboarding-be holds the operator role
s, sa, _ = call("GET", f"{A}/clients/{be}/service-account-user", token=tok)
s, role, _ = call("GET", f"{A}/roles/IATTR_M", token=tok); assert s == 200, role
s, cur, _ = call("GET", f"{A}/users/{sa['id']}/role-mappings/realm", token=tok)
if "IATTR_M" not in [r["name"] for r in cur]:
    s, t, _ = call("POST", f"{A}/users/{sa['id']}/role-mappings/realm", [role], tok); assert s == 204, (s, t); print("service account has IATTR_M")
# second operator for the four eyes rule of the forced off-boarding (ARCHITECTURE.md section 4.5): the real realm has one IATTR_M user (m.m), so e.j gets the realm role as well
OP2 = os.environ.get("OP2_USER", "e.j")
s, us, _ = call("GET", f"{A}/users?username={OP2}&exact=true", token=tok)
if us:
    s, cur, _ = call("GET", f"{A}/users/{us[0]['id']}/role-mappings/realm", token=tok)
    if "IATTR_M" not in [r["name"] for r in cur]:
        s, t, _ = call("POST", f"{A}/users/{us[0]['id']}/role-mappings/realm", [role], tok); assert s == 204, (s, t); print(OP2, "has IATTR_M (second operator)")
print("offboarding keycloak objects ready")
