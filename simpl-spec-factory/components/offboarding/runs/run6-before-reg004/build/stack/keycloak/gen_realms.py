#!/usr/bin/env python3
"""Generates realm-simpl.json and realm-other.json (decisions E101, E111, E114, D154). Run: python3 gen_realms.py"""
import json
import uuid

SCOPES = ["participant:read", "participant:offboard", "resourceDescription:read", "user:disable", "tier1Users:read"]
ROLES = ["IATTR_M", "NOTARY", "T1UAR_M", "SD_PUBLISHER"]
USERS = [  # name, realm roles, (client, client role)
    ("operator1", ["IATTR_M"], None), ("operator2", ["IATTR_M"], None), ("operator3", ["IATTR_M"], None),
    ("notary1", ["NOTARY"], None), ("usermgr1", ["T1UAR_M"], None), ("other1", ["SD_PUBLISHER"], None),
    ("noroles1", [], None),
    ("operator-clientrole", [], ("offboarding-be", "IATTR_M")),
    ("otherclientrole1", [], ("other-client", "IATTR_M")),
]


def attr_mapper(name, attr, claim, jt="String"):
    return {"name": name, "protocol": "openid-connect", "protocolMapper": "oidc-usermodel-attribute-mapper",
            "consentRequired": False,
            "config": {"user.attribute": attr, "claim.name": claim, "jsonType.label": jt, "id.token.claim": "true",
                       "access.token.claim": "true", "userinfo.token.claim": "true"}}


def std_scopes():
    """The standard scopes a realm import with its own clientScopes list does not create by itself."""
    def sc(name, mappers, in_scope=False):
        return {"name": name, "protocol": "openid-connect", "protocolMappers": mappers,
                "attributes": {"include.in.token.scope": str(in_scope).lower(), "display.on.consent.screen": "false"}}
    return [
        sc("basic", [{"name": "sub", "protocol": "openid-connect", "protocolMapper": "oidc-sub-mapper",
                      "consentRequired": False, "config": {"access.token.claim": "true", "introspection.token.claim": "true"}}]),
        sc("acr", []), sc("web-origins", []),
        sc("profile", [attr_mapper("username", "username", "preferred_username"),
                       attr_mapper("given name", "firstName", "given_name"),
                       attr_mapper("family name", "lastName", "family_name")]),
        sc("email", [attr_mapper("email", "email", "email"),
                     attr_mapper("email verified", "emailVerified", "email_verified", "boolean")]),
        sc("roles", [
            {"name": "realm roles", "protocol": "openid-connect", "protocolMapper": "oidc-usermodel-realm-role-mapper",
             "consentRequired": False, "config": {"multivalued": "true", "user.attribute": "foo", "claim.name": "realm_access.roles",
                                                   "jsonType.label": "String", "access.token.claim": "true", "id.token.claim": "false"}},
            {"name": "client roles", "protocol": "openid-connect", "protocolMapper": "oidc-usermodel-client-role-mapper",
             "consentRequired": False, "config": {"multivalued": "true", "user.attribute": "foo", "claim.name": "resource_access.${client_id}.roles",
                                                   "jsonType.label": "String", "access.token.claim": "true", "id.token.claim": "false"}},
            {"name": "audience resolve", "protocol": "openid-connect", "protocolMapper": "oidc-audience-resolve-mapper",
             "consentRequired": False, "config": {"access.token.claim": "true"}}]),
    ]


def aud_mapper(aud, name=None):
    return {"name": name or f"aud-{aud}", "protocol": "openid-connect", "protocolMapper": "oidc-audience-mapper",
            "consentRequired": False,
            "config": {"included.custom.audience": aud, "id.token.claim": "false", "access.token.claim": "true",
                       "introspection.token.claim": "true", "lightweight.claim": "false"}}


def pub_client(cid, aud, lifespan=None, ui=False):
    c = {"clientId": cid, "enabled": True, "publicClient": True, "protocol": "openid-connect",
         "directAccessGrantsEnabled": not ui, "standardFlowEnabled": ui, "serviceAccountsEnabled": False,
         "fullScopeAllowed": True, "attributes": {},
         "protocolMappers": [aud_mapper(aud)] if aud else [],
         "defaultClientScopes": ["basic", "web-origins", "acr", "roles", "profile", "email"], "optionalClientScopes": []}
    if lifespan:
        c["attributes"]["access.token.lifespan"] = str(lifespan)
    if ui:
        c.update({"redirectUris": ["http://localhost:4733/*"], "webOrigins": ["http://localhost:4733"]})
        c["attributes"].update({"pkce.code.challenge.method": "S256", "post.logout.redirect.uris": "http://localhost:4733/*"})
    return c


def realm(name, full):
    clients = [pub_client("offboarding-tests", "offboarding-be")]
    if full:
        clients += [
            {"clientId": "offboarding-be", "enabled": True, "publicClient": False, "secret": "offboarding-be-secret",
             "protocol": "openid-connect", "serviceAccountsEnabled": True, "directAccessGrantsEnabled": False,
             "standardFlowEnabled": False, "fullScopeAllowed": True,
             "attributes": {"standard.token.exchange.enabled": "true"},
             "protocolMappers": [aud_mapper("identity-provider"), aud_mapper("offboarding-be")],
             "defaultClientScopes": ["basic", "web-origins", "acr", "roles", "profile", "email"] + SCOPES, "optionalClientScopes": []},
            {"clientId": "identity-provider", "enabled": True, "bearerOnly": True, "publicClient": False,
             "protocol": "openid-connect"},
            {"clientId": "other-client", "enabled": True, "bearerOnly": True, "publicClient": False,
             "protocol": "openid-connect"},
            pub_client("offboarding-tests-short", "offboarding-be", lifespan=5),
            pub_client("offboarding-tests-other-aud", "some-other-service"),
            pub_client("offboarding-ui", "offboarding-be", ui=True),
        ]
    r = {"realm": name, "enabled": True, "sslRequired": "none", "registrationAllowed": False,
         "accessTokenLifespan": 300,
         "roles": {"realm": [{"name": n} for n in ROLES],
                   "client": {"offboarding-be": [{"name": "IATTR_M"}], "other-client": [{"name": "IATTR_M"}]}},
         "clients": clients, "users": []}
    if not full:
        r["clients"] += [{"clientId": "offboarding-be", "enabled": True, "bearerOnly": True, "publicClient": False},
                         {"clientId": "other-client", "enabled": True, "bearerOnly": True, "publicClient": False}]
    r["clientScopes"] = std_scopes()
    if full:
        r["clientScopes"] += [{"name": s, "protocol": "openid-connect", "attributes": {
            "include.in.token.scope": "true", "display.on.consent.screen": "false"}} for s in SCOPES]
    for n, roles, cr in USERS:
        u = {"id": str(uuid.uuid5(uuid.NAMESPACE_DNS, f"{n}.{name}.offboarding.example")), "username": n, "enabled": True,
             "emailVerified": True, "firstName": n.capitalize(), "lastName": "Tester", "email": f"{n}@ga.example",
             "requiredActions": [], "credentials": [{"type": "password", "value": f"{n}-pw", "temporary": False}],
             "realmRoles": roles}
        if cr:
            u["clientRoles"] = {cr[0]: [cr[1]]}
        r["users"].append(u)
    return r


if __name__ == "__main__":
    json.dump(realm("simpl", True), open("realm-simpl.json", "w"), indent=1)
    json.dump(realm("other", False), open("realm-other.json", "w"), indent=1)
