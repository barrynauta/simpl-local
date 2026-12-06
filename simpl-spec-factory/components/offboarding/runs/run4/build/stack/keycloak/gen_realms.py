"""Writes the realm files simpl and other (E101, E111, E114). Run by hand; the output is committed in work/stack/keycloak."""
import json

def mapper(name, kind, cfg):
    return {"name": name, "protocol": "openid-connect", "protocolMapper": kind, "consentRequired": False, "config": cfg}

def scope(name, mappers=(), in_scope=True):
    return {"name": name, "protocol": "openid-connect",
            "attributes": {"include.in.token.scope": str(in_scope).lower(), "display.on.consent.screen": "false"},
            "protocolMappers": list(mappers)}

def audience(target):
    return mapper("aud-" + target, "oidc-audience-mapper",
                  {"included.client.audience": target, "access.token.claim": "true", "id.token.claim": "false", "introspection.token.claim": "true"})

BASE = ["basic", "roles", "profile"]
OFFB_SCOPES = ["participant:read", "participant:offboard", "resourceDescription:read", "user:disable", "tier1Users:read", "participantStatus:read"]

def public_test(client_id, aud, lifespan=None):
    c = {"clientId": client_id, "enabled": True, "publicClient": True, "directAccessGrantsEnabled": True,
         "standardFlowEnabled": False, "fullScopeAllowed": True, "protocol": "openid-connect",
         "defaultClientScopes": BASE, "optionalClientScopes": [], "protocolMappers": [audience(aud)], "attributes": {}}
    if lifespan:
        c["attributes"]["access.token.lifespan"] = str(lifespan)
    return c

def realm(name, full):
    users = [("operator1", ["IATTR_M"]), ("operator2", ["IATTR_M"]), ("operator3", ["IATTR_M"]), ("notary1", ["NOTARY"]),
             ("usermgr1", ["T1UAR_M"]), ("other1", ["SD_PUBLISHER"]), ("noroles1", []), ("operator-clientrole", [])]
    r = {
        "realm": name, "enabled": True, "sslRequired": "none", "accessTokenLifespan": 300,
        "roles": {"realm": [{"name": n} for n in ["IATTR_M", "NOTARY", "T1UAR_M", "SD_PUBLISHER"]],
                  "client": {"offboarding-be": [{"name": "IATTR_M", "clientRole": True}]}},
        "clientScopes": [
            scope("basic", [mapper("sub", "oidc-sub-mapper", {"access.token.claim": "true", "introspection.token.claim": "true"}),
                            mapper("auth_time", "oidc-usersessionmodel-note-mapper", {"user.session.note": "AUTH_TIME", "claim.name": "auth_time", "jsonType.label": "long", "access.token.claim": "true", "id.token.claim": "true"})], False),
            scope("roles", [mapper("realm roles", "oidc-usermodel-realm-role-mapper", {"claim.name": "realm_access.roles", "multivalued": "true", "jsonType.label": "String", "access.token.claim": "true", "introspection.token.claim": "true"}),
                            mapper("client roles", "oidc-usermodel-client-role-mapper", {"claim.name": "resource_access.${client_id}.roles", "multivalued": "true", "jsonType.label": "String", "access.token.claim": "true", "introspection.token.claim": "true"}),
                            mapper("audience resolve", "oidc-audience-resolve-mapper", {"access.token.claim": "true", "introspection.token.claim": "true"})], False),
            scope("profile", [mapper("username", "oidc-usermodel-attribute-mapper", {"user.attribute": "username", "claim.name": "preferred_username", "jsonType.label": "String", "access.token.claim": "true", "id.token.claim": "true", "userinfo.token.claim": "true"})], True),
        ] + [scope(s) for s in OFFB_SCOPES],
        "defaultDefaultClientScopes": BASE,
        "clients": [public_test("offboarding-tests", "offboarding-be")],
        "users": [],
    }
    if full:
        r["clients"] += [
            {"clientId": "offboarding-be", "enabled": True, "publicClient": False, "secret": "offboarding-be-secret",
             "serviceAccountsEnabled": True, "standardFlowEnabled": False, "directAccessGrantsEnabled": False,
             "fullScopeAllowed": True, "protocol": "openid-connect",
             "attributes": {"standard.token.exchange.enabled": "true"},
             "defaultClientScopes": BASE, "optionalClientScopes": OFFB_SCOPES, "protocolMappers": [audience("identity-provider")]},
            {"clientId": "identity-provider", "enabled": True, "bearerOnly": True, "publicClient": False, "protocol": "openid-connect"},
            {"clientId": "offboarding-ui", "enabled": True, "publicClient": True, "standardFlowEnabled": True,
             "directAccessGrantsEnabled": False, "redirectUris": ["http://localhost:4733/*"], "webOrigins": ["http://localhost:4733"],
             "attributes": {"pkce.code.challenge.method": "S256", "post.logout.redirect.uris": "http://localhost:4733/*"},
             "fullScopeAllowed": True, "protocol": "openid-connect", "defaultClientScopes": BASE,
             "protocolMappers": [audience("offboarding-be")]},
            public_test("offboarding-tests-short", "offboarding-be", 5),
            public_test("offboarding-tests-other-aud", "another-service"),
        ]
    for user, roles in users:
        u = {"username": user, "enabled": True, "emailVerified": True, "email": user + "@ga.example", "firstName": user, "lastName": "Test",
             "credentials": [{"type": "password", "value": user + "-pw", "temporary": False}], "realmRoles": roles}
        if user == "operator-clientrole":
            u["clientRoles"] = {"offboarding-be": ["IATTR_M"]} if full else {}
        r["users"].append(u)
    if full:
        r["users"].append({"username": "service-account-offboarding-be", "enabled": True, "serviceAccountClientId": "offboarding-be", "realmRoles": []})
    else:
        r["roles"]["client"] = {}
    return r

json.dump(realm("simpl", True), open("simpl-realm.json", "w"), indent=1)
json.dump(realm("other", False), open("other-realm.json", "w"), indent=1)
