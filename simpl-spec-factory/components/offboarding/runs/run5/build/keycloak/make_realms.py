"""Writes the Keycloak realms of E101, E111, E114 (run once; the JSON files are checked in)."""
import json

ROLES = ["IATTR_M", "NOTARY", "T1UAR_M", "SD_PUBLISHER"]
USERS = [("operator1", ["IATTR_M"]), ("operator2", ["IATTR_M"]), ("operator3", ["IATTR_M"]), ("notary1", ["NOTARY"]),
         ("usermgr1", ["T1UAR_M"]), ("other1", ["SD_PUBLISHER"]), ("noroles1", []), ("operator-clientrole", [])]
SCOPES = ["participant:read", "participant:offboard", "resourceDescription:read", "user:disable", "tier1Users:read"]


def aud_scope(name, client=None, custom=None):
    cfg = {"access.token.claim": "true", "id.token.claim": "false", "introspection.token.claim": "true"}
    if client:
        cfg["included.client.audience"] = client
    else:
        cfg["included.custom.audience"] = custom
    return {"name": name, "protocol": "openid-connect", "attributes": {"include.in.token.scope": "false"},
            "protocolMappers": [{"name": name, "protocol": "openid-connect", "protocolMapper": "oidc-audience-mapper",
                                 "config": cfg}]}


def base_scopes():
    return [
        {"name": "basic", "protocol": "openid-connect", "attributes": {"include.in.token.scope": "false"},
         "protocolMappers": [{"name": "sub", "protocol": "openid-connect", "protocolMapper": "oidc-sub-mapper",
                              "config": {"access.token.claim": "true", "introspection.token.claim": "true"}}]},
        {"name": "profile", "protocol": "openid-connect", "attributes": {"include.in.token.scope": "true"},
         "protocolMappers": [{"name": "username", "protocol": "openid-connect",
                              "protocolMapper": "oidc-usermodel-attribute-mapper",
                              "config": {"user.attribute": "username", "claim.name": "preferred_username",
                                         "jsonType.label": "String", "access.token.claim": "true",
                                         "id.token.claim": "true", "userinfo.token.claim": "true"}}]},
        {"name": "roles", "protocol": "openid-connect", "attributes": {"include.in.token.scope": "false"},
         "protocolMappers": [
             {"name": "realm roles", "protocol": "openid-connect", "protocolMapper": "oidc-usermodel-realm-role-mapper",
              "config": {"claim.name": "realm_access.roles", "multivalued": "true", "jsonType.label": "String",
                         "access.token.claim": "true", "id.token.claim": "false", "userinfo.token.claim": "true"}},
             {"name": "client roles", "protocol": "openid-connect", "protocolMapper": "oidc-usermodel-client-role-mapper",
              "config": {"claim.name": "resource_access.${client_id}.roles", "multivalued": "true",
                         "jsonType.label": "String", "access.token.claim": "true", "id.token.claim": "false",
                         "userinfo.token.claim": "true"}}]},
        aud_scope("aud-offboarding-be", client="offboarding-be"),
        aud_scope("aud-identity-provider", client="identity-provider"),
        aud_scope("aud-other", custom="other-service"),
    ] + [{"name": s, "protocol": "openid-connect", "attributes": {"include.in.token.scope": "true"}} for s in SCOPES]


def public_client(cid, scopes, lifespan=None, ui=False):
    c = {"clientId": cid, "enabled": True, "publicClient": True, "protocol": "openid-connect",
         "standardFlowEnabled": ui, "directAccessGrantsEnabled": not ui, "fullScopeAllowed": True,
         "defaultClientScopes": scopes, "optionalClientScopes": [], "attributes": {}}
    if lifespan:
        c["attributes"]["access.token.lifespan"] = str(lifespan)
    if ui:
        c["redirectUris"] = ["http://localhost:4733/*"]
        c["webOrigins"] = ["http://localhost:4733"]
        c["attributes"]["pkce.code.challenge.method"] = "S256"
        c["attributes"]["post.logout.redirect.uris"] = "http://localhost:4733/*"
    return c


def realm(name, full):
    users = []
    for u, roles in USERS:
        user = {"username": u, "enabled": True, "email": f"{u}@ga.example", "emailVerified": True, "firstName": u,
                "lastName": "Test", "credentials": [{"type": "password", "value": f"{u}-pw", "temporary": False}],
                "realmRoles": roles}
        if u == "operator-clientrole":
            user["clientRoles"] = {"offboarding-be": ["IATTR_M"]}
        users.append(user)
    std = ["basic", "profile", "roles", "aud-offboarding-be"]
    clients = [public_client("offboarding-tests", std),
               {"clientId": "offboarding-be", "enabled": True, "publicClient": False, "bearerOnly": not full,
                "protocol": "openid-connect", "secret": "offboarding-be-secret", "serviceAccountsEnabled": full,
                "standardFlowEnabled": False, "directAccessGrantsEnabled": False, "fullScopeAllowed": True,
                "defaultClientScopes": ["basic", "roles", "aud-identity-provider"], "optionalClientScopes": SCOPES,
                "attributes": {"standard.token.exchange.enabled": "true"}}]
    if full:
        clients += [public_client("offboarding-tests-short", std, lifespan=5),
                    public_client("offboarding-tests-other-aud", ["basic", "profile", "roles", "aud-other"]),
                    public_client("offboarding-ui", std, ui=True),
                    {"clientId": "identity-provider", "enabled": True, "bearerOnly": True, "publicClient": False,
                     "protocol": "openid-connect", "defaultClientScopes": [], "optionalClientScopes": []}]
    return {"realm": name, "enabled": True, "accessTokenLifespan": 300, "sslRequired": "none",
            "roles": {"realm": [{"name": r} for r in ROLES], "client": {"offboarding-be": [{"name": "IATTR_M"}]}},
            "clientScopes": base_scopes(), "defaultDefaultClientScopes": ["basic", "roles"],
            "clients": clients, "users": users}


for name, full in [("simpl", True), ("other", False)]:
    with open(f"realm-{name}.json", "w") as f:
        json.dump(realm(name, full), f, indent=1)
