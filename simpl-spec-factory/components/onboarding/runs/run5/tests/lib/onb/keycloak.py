"""Restore a test user that a scenario let the component delete (DELETE /user, D13), with the same
settings as setup-realm.py, through the Keycloak admin API (KEYCLOAK_ADMIN_URL, master admin)."""
import requests

from . import auth, config

ROLES = {"applicant1": ["APPLICANT"], "applicant2": ["APPLICANT"], "newuser1": [], "newuser2": [],
         "notary1": ["NOTARY"], "manager1": ["T2IAA_M"], "both1": ["NOTARY", "T2IAA_M"],
         "other1": ["SD_PUBLISHER"], "eidas1": []}


def _admin_headers():
    resp = requests.post(f"{config.KEYCLOAK_ADMIN_URL}/realms/master/protocol/openid-connect/token",
                         data={"client_id": "admin-cli", "username": config.KEYCLOAK_ADMIN_USER,
                               "password": config.KEYCLOAK_ADMIN_PASSWORD, "grant_type": "password"},
                         timeout=config.HTTP_TIMEOUT)
    resp.raise_for_status()
    return {"Authorization": "Bearer " + resp.json()["access_token"]}


def restore_user(user):
    realm = "onboarding" if config.is_applicant(user) else "authority"
    base = f"{config.KEYCLOAK_ADMIN_URL}/admin/realms/{realm}"
    h = _admin_headers()
    rep = {"username": user, "enabled": True, "emailVerified": True, "firstName": user.capitalize(),
           "lastName": "Test", "email": config.email_of(user), "requiredActions": [],
           "attributes": {"authProvider": ["EIDAS" if user == "eidas1" else "SIMPL_AUTH"],
                          "idp": ["eidas" if user == "eidas1" else "keycloak"]}}
    requests.post(f"{base}/users", json=rep, headers=h, timeout=config.HTTP_TIMEOUT)
    found = requests.get(f"{base}/users", params={"username": user, "exact": "true"}, headers=h,
                         timeout=config.HTTP_TIMEOUT).json()
    if not found:
        raise AssertionError(f"could not restore {user} in realm {realm}")
    uid = found[0]["id"]
    requests.put(f"{base}/users/{uid}", json=rep, headers=h, timeout=config.HTTP_TIMEOUT)
    requests.put(f"{base}/users/{uid}/reset-password",
                 json={"type": "password", "value": user + config.PASSWORD_SUFFIX, "temporary": False},
                 headers=h, timeout=config.HTTP_TIMEOUT)
    roles = ROLES.get(user) or []
    if roles:
        reps = [requests.get(f"{base}/roles/{r}", headers=h, timeout=config.HTTP_TIMEOUT).json() for r in roles]
        requests.post(f"{base}/users/{uid}/role-mappings/realm", json=reps, headers=h, timeout=config.HTTP_TIMEOUT)
    auth.forget(user)
    if auth.try_token(user) != 200:
        raise AssertionError(f"{user} restored but cannot log in")
