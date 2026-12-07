"""Generates the Keycloak realm files of E101 and E111 (run once by the developer; output is committed)."""
import json

ROLES = ["IATTR_M", "NOTARY", "T1UAR_M", "SD_PUBLISHER"]
USERS = [("operator1", ["IATTR_M"]), ("operator2", ["IATTR_M"]), ("operator3", ["IATTR_M"]),
         ("notary1", ["NOTARY"]), ("usermgr1", ["T1UAR_M"]), ("other1", ["SD_PUBLISHER"]), ("noroles1", [])]
SERVICE_SCOPES = ["participant:read", "participant:offboard", "resourceDescription:read", "user:disable",
                  "tier1Users:read"]


def aud(name, client=None, custom=None):
    cfg = {"access.token.claim": "true", "id.token.claim": "false", "introspection.token.claim": "true"}
    if client:
        cfg["included.client.audience"] = client
    if custom:
        cfg["included.custom.audience"] = custom
    return {"name": name, "protocol": "openid-connect", "protocolMapper": "oidc-audience-mapper", "config": cfg}


def scopes():
    base = [
        {"name": "basic", "protocol": "openid-connect", "attributes": {"include.in.token.scope": "false"},
         "protocolMappers": [{"name": "sub", "protocol": "openid-connect", "protocolMapper": "oidc-sub-mapper",
                              "config": {"access.token.claim": "true", "introspection.token.claim": "true"}}]},
        {"name": "roles", "protocol": "openid-connect", "attributes": {"include.in.token.scope": "false"},
         "protocolMappers": [{"name": "realm roles", "protocol": "openid-connect",
                              "protocolMapper": "oidc-usermodel-realm-role-mapper",
                              "config": {"claim.name": "realm_access.roles", "multivalued": "true",
                                         "jsonType.label": "String", "access.token.claim": "true",
                                         "id.token.claim": "false", "userinfo.token.claim": "true"}},
                             {"name": "client roles", "protocol": "openid-connect",
                              "protocolMapper": "oidc-usermodel-client-role-mapper",
                              "config": {"claim.name": "resource_access.${client_id}.roles", "multivalued": "true",
                                         "jsonType.label": "String", "access.token.claim": "true"}}]},
        {"name": "profile", "protocol": "openid-connect", "attributes": {"include.in.token.scope": "true"},
         "protocolMappers": [{"name": "username", "protocol": "openid-connect",
                              "protocolMapper": "oidc-usermodel-attribute-mapper",
                              "config": {"user.attribute": "username", "claim.name": "preferred_username",
                                         "jsonType.label": "String", "access.token.claim": "true",
                                         "id.token.claim": "true", "userinfo.token.claim": "true"}}]},
    ]
    for s in SERVICE_SCOPES:
        base.append({"name": s, "protocol": "openid-connect", "attributes": {"include.in.token.scope": "true"}})
    return base


def public_client(cid, extra_mappers, lifespan=None):
    c = {"clientId": cid, "enabled": True, "publicClient": True, "directAccessGrantsEnabled": True,
         "standardFlowEnabled": False, "fullScopeAllowed": True,
         "defaultClientScopes": ["basic", "roles", "profile"], "optionalClientScopes": [],
         "protocolMappers": extra_mappers, "attributes": {}}
    if lifespan:
        c["attributes"]["access.token.lifespan"] = str(lifespan)
    return c


def realm(name, full):
    users = []
    for u, roles in USERS:
        users.append({"username": u, "enabled": True, "emailVerified": True, "firstName": u.capitalize(),
                      "lastName": "Test", "email": f"{u}@ga.example",
                      "credentials": [{"type": "password", "value": f"{u}-pw", "temporary": False}],
                      "realmRoles": roles})
    clients = [public_client("offboarding-tests", [aud("aud offboarding-be", client="offboarding-be")])]
    if full:
        clients += [
            public_client("offboarding-tests-short", [aud("aud offboarding-be", client="offboarding-be")], 5),
            public_client("offboarding-tests-other-aud", [aud("aud other", custom="another-service")]),
            {"clientId": "offboarding-be", "enabled": True, "publicClient": False,
             "secret": "${OFFBOARDING_CLIENT_SECRET}", "serviceAccountsEnabled": True,
             "standardFlowEnabled": False, "directAccessGrantsEnabled": False, "fullScopeAllowed": True,
             "defaultClientScopes": ["basic", "roles"], "optionalClientScopes": SERVICE_SCOPES,
             "attributes": {"standard.token.exchange.enabled": "true"},
             "protocolMappers": [aud("aud identity-provider", client="identity-provider")]},
            {"clientId": "identity-provider", "enabled": True, "bearerOnly": True, "publicClient": False,
             "standardFlowEnabled": False, "defaultClientScopes": ["basic"], "optionalClientScopes": []},
            {"clientId": "offboarding-ui", "enabled": True, "publicClient": True, "standardFlowEnabled": True,
             "directAccessGrantsEnabled": False, "redirectUris": ["http://localhost:4733/*"],
             "webOrigins": ["http://localhost:4733"], "fullScopeAllowed": True,
             "defaultClientScopes": ["basic", "roles", "profile"], "optionalClientScopes": [],
             "attributes": {"pkce.code.challenge.method": "S256", "post.logout.redirect.uris": "http://localhost:4733/*"},
             "protocolMappers": [aud("aud offboarding-be", client="offboarding-be")]},
        ]
    return {"realm": name, "enabled": True, "accessTokenLifespan": 300, "sslRequired": "none",
            "roles": {"realm": [{"name": r} for r in ROLES]},
            "clientScopes": scopes(), "defaultDefaultClientScopes": ["basic", "roles", "profile"],
            "defaultOptionalClientScopes": [], "users": users, "clients": clients}


for name, full in (("simpl", True), ("other", False)):
    with open(f"realm-{name}.json", "w") as f:
        json.dump(realm(name, full), f, indent=1)
