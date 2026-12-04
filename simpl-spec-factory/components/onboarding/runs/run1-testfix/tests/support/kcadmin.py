"""Keycloak admin REST calls, used only to create a throwaway user for the
DELETE /user scenarios (D13 deletes the caller's account, so no E1 user can be used)."""
import uuid

import requests

from . import config


class AdminUnavailable(Exception):
    pass


def _admin_token():
    base, _ = config.keycloak_base_and_realm()
    resp = requests.post(f"{base}/realms/master/protocol/openid-connect/token", data={
        "grant_type": "password", "client_id": "admin-cli",
        "username": config.KEYCLOAK_ADMIN_USER, "password": config.KEYCLOAK_ADMIN_PASSWORD,
    }, timeout=15)
    if resp.status_code != 200:
        raise AdminUnavailable(f"Keycloak admin login failed: {resp.status_code}")
    return resp.json()["access_token"]


def create_user(prefix="bt-tmp"):
    """Creates an enabled user without realm roles; returns (username, password)."""
    base, realm = config.keycloak_base_and_realm()
    tok = _admin_token()
    username = f"{prefix}-{uuid.uuid4().hex[:10]}"
    password = "Tmp-" + uuid.uuid4().hex + "-Aa1!"
    resp = requests.post(f"{base}/admin/realms/{realm}/users", headers={"Authorization": f"Bearer {tok}"}, json={
        "username": username, "email": f"{username}@example.org", "firstName": "Temp", "lastName": "User",
        "enabled": True, "emailVerified": True,
        "credentials": [{"type": "password", "value": password, "temporary": False}],
    }, timeout=15)
    if resp.status_code not in (201, 204):
        raise AdminUnavailable(f"Keycloak user creation failed: {resp.status_code} {resp.text[:200]}")
    return username, password


def delete_user_if_exists(username):
    try:
        base, realm = config.keycloak_base_and_realm()
        tok = _admin_token()
        hdr = {"Authorization": f"Bearer {tok}"}
        found = requests.get(f"{base}/admin/realms/{realm}/users", params={"username": username, "exact": "true"},
                             headers=hdr, timeout=15).json()
        for user in found or []:
            requests.delete(f"{base}/admin/realms/{realm}/users/{user['id']}", headers=hdr, timeout=15)
    except Exception:  # cleanup only
        pass
