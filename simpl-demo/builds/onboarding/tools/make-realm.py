"""Writes the Keycloak realm 'simpl' of decision E1 (test realm only: fixed test passwords)."""
import json, pathlib, uuid

def uid(name):
    return str(uuid.uuid5(uuid.NAMESPACE_URL, "simpl-onboarding-test-user/" + name))

def mappers():
    return [
        {"name": "audience onboarding-be", "protocol": "openid-connect", "protocolMapper": "oidc-audience-mapper",
         "config": {"included.client.audience": "onboarding-be", "access.token.claim": "true", "id.token.claim": "false",
                    "introspection.token.claim": "true"}},
        {"name": "authProvider", "protocol": "openid-connect", "protocolMapper": "oidc-usermodel-attribute-mapper",
         "config": {"user.attribute": "authProvider", "claim.name": "authProvider", "jsonType.label": "String",
                    "access.token.claim": "true", "id.token.claim": "true", "userinfo.token.claim": "true",
                    "introspection.token.claim": "true"}},
    ]

users = [
    ("applicant1", "Anna", "Applicant", ["APPLICANT"], None),
    ("applicant2", "Bram", "Applicant", ["APPLICANT"], None),
    ("newuser1", "Nina", "Newcomer", [], None),
    ("newuser2", "Noah", "Newcomer", [], None),
    ("notary1", "Nora", "Notary", ["NOTARY"], None),
    ("manager1", "Mila", "Manager", ["T2IAA_M"], None),
    ("both1", "Bo", "Both", ["NOTARY", "T2IAA_M"], None),
    ("other1", "Otto", "Other", ["SD_PUBLISHER"], None),
    ("eidas1", "Giulia", "Rossi", [], "EIDAS"),
]

def user(name, first, last, roles, provider):
    u = {"id": uid(name), "username": name, "enabled": True, "emailVerified": True,
         "email": f"{name}@example.org", "firstName": first, "lastName": last,
         "credentials": [{"type": "password", "value": name + "-pw", "temporary": False}],
         "realmRoles": [r for r in roles if r != "APPLICANT"],
         "groups": ["/applicants"] if "APPLICANT" in roles else []}
    if provider:
        u["attributes"] = {"authProvider": [provider]}
    return u

profile = {
    "attributes": [
        {"name": "username", "displayName": "${username}", "multivalued": False,
         "validations": {"length": {"min": 3, "max": 255}, "username-prohibited-characters": {},
                         "up-username-not-idn-homograph": {}},
         "permissions": {"view": ["admin", "user"], "edit": ["admin", "user"]}},
        {"name": "email", "displayName": "${email}", "multivalued": False,
         "validations": {"email": {}, "length": {"max": 255}}, "required": {"roles": ["user"]},
         "permissions": {"view": ["admin", "user"], "edit": ["admin", "user"]}},
        {"name": "firstName", "displayName": "${firstName}", "multivalued": False,
         "validations": {"length": {"max": 255}, "person-name-prohibited-characters": {}},
         "required": {"roles": ["user"]}, "permissions": {"view": ["admin", "user"], "edit": ["admin", "user"]}},
        {"name": "lastName", "displayName": "${lastName}", "multivalued": False,
         "validations": {"length": {"max": 255}, "person-name-prohibited-characters": {}},
         "required": {"roles": ["user"]}, "permissions": {"view": ["admin", "user"], "edit": ["admin", "user"]}},
    ],
    "groups": [{"name": "user-metadata", "displayHeader": "User metadata",
                "displayDescription": "Attributes, which refer to user metadata"}],
    "unmanagedAttributePolicy": "ADMIN_EDIT",
}

realm = {
    "realm": "simpl", "enabled": True, "sslRequired": "none", "registrationAllowed": True,
    "registrationEmailAsUsername": False, "loginWithEmailAllowed": True, "duplicateEmailsAllowed": False,
    "resetPasswordAllowed": False, "editUsernameAllowed": False, "bruteForceProtected": False,
    "accessTokenLifespan": 900, "ssoSessionIdleTimeout": 3600,
    "roles": {"realm": [{"name": r, "description": r + " role"} for r in ["APPLICANT", "NOTARY", "T2IAA_M", "SD_PUBLISHER"]]},
    "groups": [{"name": "applicants", "path": "/applicants", "realmRoles": ["APPLICANT"]}],
    "clients": [
        {"clientId": "onboarding-tests", "name": "Onboarding tests", "enabled": True, "publicClient": True,
         "directAccessGrantsEnabled": True, "standardFlowEnabled": False, "fullScopeAllowed": True,
         "protocolMappers": mappers()},
        {"clientId": "onboarding-fe", "name": "Onboarding UI", "enabled": True, "publicClient": True,
         "standardFlowEnabled": True, "directAccessGrantsEnabled": False, "fullScopeAllowed": True,
         "redirectUris": ["http://localhost:4633/*", "http://localhost:4634/*"],
         "webOrigins": ["http://localhost:4633", "http://localhost:4634"],
         "attributes": {"pkce.code.challenge.method": "S256", "post.logout.redirect.uris": "http://localhost:4633/*##http://localhost:4634/*"},
         "protocolMappers": mappers()},
        {"clientId": "onboarding-be", "name": "Onboarding backend", "enabled": True, "publicClient": False,
         "clientAuthenticatorType": "client-secret", "secret": "onboarding-be-test-secret",
         "serviceAccountsEnabled": True, "standardFlowEnabled": False, "directAccessGrantsEnabled": False,
         "bearerOnly": False,
         # Keycloak 26.8 only accepts admin API calls from tokens that carry the kc-admin-api scope.
         "defaultClientScopes": ["web-origins", "acr", "roles", "profile", "basic", "email", "kc-admin-api"]},
    ],
    "users": [user(*u) for u in users] + [
        {"username": "service-account-onboarding-be", "enabled": True, "serviceAccountClientId": "onboarding-be",
         "clientRoles": {"realm-management": ["view-users", "query-users", "query-groups", "manage-users", "view-realm"]}}],
    "components": {"org.keycloak.userprofile.UserProfileProvider": [
        {"providerId": "declarative-user-profile", "subComponents": {},
         "config": {"kc.user.profile.config": [json.dumps(profile)]}}]},
}
out = pathlib.Path(__file__).resolve().parent.parent / "stack" / "keycloak" / "realm-simpl.json"
out.write_text(json.dumps(realm, indent=2))
print("realm written", out)
