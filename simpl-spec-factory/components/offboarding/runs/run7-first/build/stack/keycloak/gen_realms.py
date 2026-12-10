#!/usr/bin/env python3
"""Generates realm-simpl.json and realm-other.json (E101, E111, E114, D122, D154). Run by hand; outputs are committed.
Placeholder ${OFFBOARDING_CLIENT_SECRET} is replaced by Keycloak from its environment at import."""
import json, os
HERE = os.path.dirname(os.path.abspath(__file__))
ROLES = ["IATTR_M", "NOTARY", "T1UAR_M", "SD_PUBLISHER"]
USERS = {"operator1": ["IATTR_M"], "operator2": ["IATTR_M"], "operator3": ["IATTR_M"], "notary1": ["NOTARY"],
         "usermgr1": ["T1UAR_M"], "other1": ["SD_PUBLISHER"], "noroles1": []}
SCOPES = ["participant:read", "participant:offboard", "resourceDescription:read", "user:disable", "tier1Users:read"]

def aud_mapper(name, client=None, custom=None):
    cfg = {"id.token.claim": "false", "access.token.claim": "true", "introspection.token.claim": "true"}
    if client: cfg["included.client.audience"] = client
    if custom: cfg["included.custom.audience"] = custom
    return {"name": name, "protocol": "openid-connect", "protocolMapper": "oidc-audience-mapper", "consentRequired": False, "config": cfg}

def pub_client(cid, attrs=None, mappers=None, flows=(False, True), redirect=None, origins=None):
    a = {"pkce.code.challenge.method": "S256"} if redirect else {}
    a.update(attrs or {})
    return {"clientId": cid, "enabled": True, "publicClient": True, "protocol": "openid-connect",
            "standardFlowEnabled": flows[0], "directAccessGrantsEnabled": flows[1], "serviceAccountsEnabled": False,
            "implicitFlowEnabled": False, "redirectUris": redirect or [], "webOrigins": origins or [],
            "attributes": a, "protocolMappers": mappers or [], "fullScopeAllowed": True,
            "defaultClientScopes": ["web-origins", "acr", "roles", "profile", "email", "basic"], "optionalClientScopes": []}

def users(extra_client_roles=True):
    out = []
    for name, roles in USERS.items():
        out.append({"username": name, "enabled": True, "emailVerified": True, "email": f"{name}@example.org",
                    "firstName": name.capitalize(), "lastName": "Tester", "requiredActions": [],
                    "credentials": [{"type": "password", "value": f"{name}-pw", "temporary": False}], "realmRoles": roles})
    if extra_client_roles:
        for name, client in (("operator-clientrole", "offboarding-be"), ("operator-otherclient", "other-client")):
            out.append({"username": name, "enabled": True, "emailVerified": True, "email": f"{name}@example.org",
                        "firstName": name.capitalize(), "lastName": "Tester", "requiredActions": [],
                        "credentials": [{"type": "password", "value": f"{name}-pw", "temporary": False}],
                        "realmRoles": [], "clientRoles": {client: ["IATTR_M"]}})
    return out

def base(name):
    return {"realm": name, "enabled": True, "sslRequired": "none", "registrationAllowed": False,
            "accessTokenLifespan": 300, "roles": {"realm": [{"name": r} for r in ROLES]}, "users": users(name == "simpl")}

def scope(s):
    return {"name": s, "protocol": "openid-connect", "attributes": {"include.in.token.scope": "true", "display.on.consent.screen": "false"}}

simpl = base("simpl")
simpl["clientScopes"] = None
del simpl["clientScopes"]
simpl["roles"]["client"] = {"offboarding-be": [{"name": "IATTR_M"}], "other-client": [{"name": "IATTR_M"}]}
tests_mappers = lambda: [aud_mapper("audience-offboarding-be", client="offboarding-be")]
simpl["clients"] = [
    {"clientId": "offboarding-be", "enabled": True, "publicClient": False, "protocol": "openid-connect",
     "secret": "${OFFBOARDING_CLIENT_SECRET}", "clientAuthenticatorType": "client-secret",
     "standardFlowEnabled": False, "directAccessGrantsEnabled": False, "serviceAccountsEnabled": True,
     "attributes": {"standard.token.exchange.enabled": "true"},
     # the exchanged token gets aud identity-provider through this mapper (tokens issued to this client)
     "protocolMappers": [aud_mapper("audience-identity-provider", client="identity-provider")],
     "defaultClientScopes": ["roles", "web-origins", "acr", "profile", "email", "basic"], "optionalClientScopes": SCOPES,
     "fullScopeAllowed": True},
    {"clientId": "identity-provider", "enabled": True, "publicClient": False, "protocol": "openid-connect",
     "secret": "test-only-identity-provider-unused", "standardFlowEnabled": False, "directAccessGrantsEnabled": False,
     "serviceAccountsEnabled": False, "implicitFlowEnabled": False, "attributes": {},
     "defaultClientScopes": [], "optionalClientScopes": []},
    {"clientId": "other-client", "enabled": True, "publicClient": False, "protocol": "openid-connect",
     "secret": "test-only-other-client-unused", "standardFlowEnabled": False, "directAccessGrantsEnabled": False,
     "serviceAccountsEnabled": False, "attributes": {}, "defaultClientScopes": [], "optionalClientScopes": []},
    pub_client("offboarding-ui", mappers=tests_mappers(), flows=(True, False),
               redirect=["http://localhost:4733/*"], origins=["http://localhost:4733"]),
    pub_client("offboarding-tests", mappers=tests_mappers()),
    pub_client("offboarding-tests-short", attrs={"access.token.lifespan": "5"}, mappers=tests_mappers()),
    pub_client("offboarding-tests-other-aud", mappers=[aud_mapper("audience-other", custom="some-other-service")]),
]
simpl["clientScopes"] = json.load(open(os.path.join(HERE, "standard-client-scopes.json"))) + [scope(s) for s in SCOPES]
# standard-client-scopes.json: the default scopes of a fresh realm (an explicit clientScopes list suppresses them), ids stripped
# NB: with an explicit clientScopes list the standard scopes (profile, email, roles, ...) must be listed too; see merge below
other = base("other")
other["clients"] = [pub_client("offboarding-tests", mappers=tests_mappers())]
# 'other' has no client offboarding-be: the audience mapper names a custom audience instead of a client
other["clients"][0]["protocolMappers"] = [aud_mapper("audience-offboarding-be", custom="offboarding-be")]
other["users"] = users(False)

if __name__ == "__main__":
    for n, r in (("simpl", simpl), ("other", other)):
        json.dump(r, open(os.path.join(HERE, f"realm-{n}.json"), "w"), indent=1)
