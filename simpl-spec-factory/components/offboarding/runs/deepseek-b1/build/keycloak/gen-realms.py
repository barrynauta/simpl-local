#!/usr/bin/env python3
"""Generate the two Keycloak test realms (simpl and other) per decisions E101, E111, E114.

Passwords are not embedded here: the realm files hold the users and roles only, and
stack.sh sets the passwords through the admin REST API once Keycloak is healthy.
"""
import json
import os

OUT = os.path.dirname(os.path.abspath(__file__))

REALM_ROLES = ["IATTR_M", "NOTARY", "T1UAR_M", "SD_PUBLISHER"]

# The narrow scopes of the Offboarding service token (E101). Each is a scope value in the
# service token the offboarding-be service account obtains with the client credentials grant.
SERVICE_SCOPES = [
    "participant:read",
    "participant:offboard",
    "resourceDescription:read",
    "user:disable",
    "tier1Users:read",
]


def service_scope(name):
    return {
        "name": name,
        "protocol": "openid-connect",
        "attributes": {
            "include.in.token.scope": "true",
            "display.on.consent.screen": "false",
        },
    }


def audience_mapper(client_id):
    return {
        "name": f"aud-{client_id}",
        "protocol": "openid-connect",
        "protocolMapper": "oidc-audience-mapper",
        "consentRequired": False,
        "config": {
            "included.client.audience": client_id,
            "id.token.claim": "false",
            "access.token.claim": "true",
            "userinfo.token.claim": "false",
        },
    }


def public_client(client_id, direct_access=True, lifespan_seconds=None, aud=None):
    client = {
        "clientId": client_id,
        "enabled": True,
        "publicClient": True,
        "bearerOnly": False,
        "standardFlowEnabled": False,
        "implicitFlowEnabled": False,
        "directAccessGrantsEnabled": direct_access,
        "serviceAccountsEnabled": False,
        "redirectUris": [],
        "webOrigins": [],
    }
    if lifespan_seconds is not None:
        client["attributes"] = {"access.token.lifespan": str(lifespan_seconds)}
    if aud is not None:
        client["protocolMappers"] = [audience_mapper(aud)]
    return client


def build_realm(name, users):
    clients = []
    roles = {"realm": [{"name": r} for r in REALM_ROLES]}

    if name == "simpl":
        roles["client"] = {"offboarding-be": [{"name": "IATTR_M"}]}
        clients.append(
            {
                "clientId": "offboarding-be",
                "enabled": True,
                "publicClient": False,
                "bearerOnly": False,
                "standardFlowEnabled": False,
                "implicitFlowEnabled": False,
                "directAccessGrantsEnabled": False,
                "serviceAccountsEnabled": True,
                "secret": "offboarding-be-secret",
                "redirectUris": [],
                "webOrigins": [],
                "attributes": {"standard.token.exchange.enabled": "true"},
                "protocolMappers": [audience_mapper("identity-provider")],
            }
        )
        clients.append(
            {
                "clientId": "identity-provider",
                "enabled": True,
                "publicClient": False,
                "bearerOnly": True,
                "standardFlowEnabled": False,
                "implicitFlowEnabled": False,
                "directAccessGrantsEnabled": False,
                "serviceAccountsEnabled": False,
            }
        )
        clients.append(
            {
                "clientId": "offboarding-ui",
                "enabled": True,
                "publicClient": True,
                "bearerOnly": False,
                "standardFlowEnabled": True,
                "implicitFlowEnabled": False,
                "directAccessGrantsEnabled": False,
                "serviceAccountsEnabled": False,
                "redirectUris": ["http://localhost:4733/*"],
                "webOrigins": ["http://localhost:4733"],
            }
        )
        clients.append(public_client("offboarding-tests", aud="offboarding-be"))
        clients.append(public_client("offboarding-tests-short", lifespan_seconds=5, aud="offboarding-be"))
        clients.append(public_client("offboarding-tests-other-aud"))
    else:  # 'other'
        clients.append(public_client("offboarding-tests"))

    realm = {
        "realm": name,
        "enabled": True,
        "sslRequired": "none",
        "registrationAllowed": False,
        "resetPasswordAllowed": False,
        "loginWithEmailAllowed": False,
        "duplicateEmailsAllowed": False,
        "verifyEmail": False,
        "accessTokenLifespan": 300,
        "ssoSessionIdleTimeout": 1800,
        "defaultSignatureAlgorithm": "RS256",
        "roles": roles,
        "clients": clients,
        "users": users,
        "keycloakVersion": "26.2.0",
        "eventsEnabled": False,
    }
    return realm


def user(username, realm_roles=(), client_roles=None):
    # Keycloak 26's declarative user profile treats a user without an e-mail as "not fully
    # set up", which blocks the password grant. Give every test user a unique address.
    u = {
        "username": username,
        "enabled": True,
        "email": f"{username}@example.test",
        "emailVerified": True,
        "firstName": username,
        "lastName": "Test",
        "realmRoles": list(realm_roles),
    }
    if client_roles:
        u["clientRoles"] = client_roles
    return u


def main():
    simpl_users = [
        user("operator1", ["IATTR_M"]),
        user("operator2", ["IATTR_M"]),
        user("operator3", ["IATTR_M"]),
        user("notary1", ["NOTARY"]),
        user("usermgr1", ["T1UAR_M"]),
        user("other1", ["SD_PUBLISHER"]),
        user("noroles1"),
        user("operator-clientrole", client_roles={"offboarding-be": ["IATTR_M"]}),
    ]
    other_users = [
        user("operator1", ["IATTR_M"]),
        user("operator2", ["IATTR_M"]),
        user("operator3", ["IATTR_M"]),
        user("notary1", ["NOTARY"]),
        user("usermgr1", ["T1UAR_M"]),
        user("other1", ["SD_PUBLISHER"]),
        user("noroles1"),
        user("operator-clientrole"),
    ]

    with open(os.path.join(OUT, "realm-simpl.json"), "w") as f:
        json.dump(build_realm("simpl", simpl_users), f, indent=2)
    with open(os.path.join(OUT, "realm-other.json"), "w") as f:
        json.dump(build_realm("other", other_users), f, indent=2)
    print("wrote realm-simpl.json and realm-other.json")


if __name__ == "__main__":
    main()
