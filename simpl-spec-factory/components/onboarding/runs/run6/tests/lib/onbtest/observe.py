"""What the suite observes besides the API: e-mails in Mailpit (D20), the business log on the backend's
stdout through LOGS_CMD (D29, D30), health on the management port (D30), and throw-away Keycloak
accounts for the account deletion of D13."""
import json
import subprocess
import time
import uuid

import requests

from . import config
from .http import remember_temp_user, forget_temp_user

# ---------------------------------------------------------------- mail (Mailpit read API)


def _messages(query):
    r = requests.get(config.MAIL_API_URL + "/api/v1/search", params={"query": query, "limit": 200}, timeout=10)
    if r.status_code != 200:
        r = requests.get(config.MAIL_API_URL + "/api/v1/messages", params={"limit": 500}, timeout=10)
    r.raise_for_status()
    return r.json().get("messages", [])


def message_text(msg_id):
    r = requests.get(f"{config.MAIL_API_URL}/api/v1/message/{msg_id}", timeout=10)
    r.raise_for_status()
    body = r.json()
    return (body.get("Subject") or "") + "\n" + (body.get("Text") or "") + "\n" + (body.get("HTML") or "")


def recipients(msg):
    return [((x or {}).get("Address") or "").lower() for x in (msg.get("To") or [])]


def find_mails(token, to=None, subject_contains=None, body_contains=None):
    found = []
    for msg in _messages(token):
        if to and to.lower() not in recipients(msg):
            continue
        subject = msg.get("Subject") or ""
        if subject_contains and subject_contains.lower() not in subject.lower():
            continue
        text = message_text(msg["ID"])
        if token not in text:
            continue
        if body_contains and body_contains.lower() not in text.lower():
            continue
        msg["_text"] = text
        found.append(msg)
    return found


def wait_mails(token, wait=None, **kw):
    deadline = time.time() + (wait or config.MAIL_WAIT)
    while True:
        found = find_mails(token, **kw)
        if found or time.time() > deadline:
            return found
        time.sleep(1)


# ---------------------------------------------------------------- business log


def log_lines():
    out = subprocess.run(config.LOGS_CMD, shell=True, capture_output=True, text=True, timeout=60)
    lines = []
    for raw in (out.stdout + "\n" + out.stderr).splitlines():
        i = raw.find("{")
        if i < 0:
            continue
        try:
            obj = json.loads(raw[i:])
        except ValueError:
            continue
        if isinstance(obj, dict):
            lines.append(obj)
    return lines


def _values(obj):
    if isinstance(obj, dict):
        for v in obj.values():
            yield from _values(v)
    elif isinstance(obj, list):
        for v in obj:
            yield from _values(v)
    else:
        yield obj


def has_value(obj, text, exact=False):
    t = str(text).lower()
    for v in _values(obj):
        s = str(v).lower()
        if (s == t) if exact else (t in s):
            return True
    return False


def is_business(obj):
    for key in ("logger", "logger_name", "loggerName"):
        if str(obj.get(key, "")).lower() == "business" or str(obj.get(key, "")).lower().endswith(".business"):
            return True
    return False


def find_business(operation, must_contain=(), wait=None):
    """Business log lines (logger 'business') with the operation as a value (case is ignored, as
    the lower-case note of SIMPL-31516 allows) and every text of must_contain somewhere in a value."""
    deadline = time.time() + (wait or config.LOG_WAIT)
    while True:
        found = [o for o in log_lines() if is_business(o) and has_value(o, operation, exact=True)
                 and all(has_value(o, t) for t in must_contain)]
        if found or time.time() > deadline:
            return found
        time.sleep(1)


# ---------------------------------------------------------------- health


def health(base):
    """Overall health of a backend: the actuator path, or /health as upstream's HEAD source (D30)."""
    last = None
    for path in ("/actuator/health", "/health"):
        try:
            r = requests.get(base + path, timeout=10)
        except requests.RequestException as e:
            last = e
            continue
        if r.status_code != 404:
            return r
        last = r
    raise AssertionError(f"no health endpoint at {base}: {last}")


# ---------------------------------------------------------------- throw-away applicant accounts


def _admin_headers():
    r = requests.post(config.KEYCLOAK_ADMIN_URL + "/realms/master/protocol/openid-connect/token",
                      data={"client_id": "admin-cli", "username": config.KEYCLOAK_ADMIN_USER,
                            "password": config.KEYCLOAK_ADMIN_PASSWORD, "grant_type": "password"}, timeout=10)
    r.raise_for_status()
    return {"Authorization": "Bearer " + r.json()["access_token"]}


def create_temp_applicant(rid):
    """An applicant account of the onboarding realm (APPLICANT comes from the realm's default role)."""
    name = f"tmp-{rid}"
    password = "Tmp-" + uuid.uuid4().hex[:12] + "-Pass1!"
    base = f"{config.KEYCLOAK_ADMIN_URL}/admin/realms/{config.APPLICANT_REALM}"
    h = _admin_headers()
    user = {"username": name, "enabled": True, "emailVerified": True, "firstName": "Tmp", "lastName": rid,
            "email": f"{name}@example.org", "requiredActions": [],
            "attributes": {"authProvider": ["SIMPL_AUTH"], "idp": ["keycloak"]},
            "credentials": [{"type": "password", "value": password, "temporary": False}]}
    r = requests.post(base + "/users", json=user, headers=h, timeout=10)
    if r.status_code not in (201, 409):
        raise AssertionError(f"Keycloak refused the test account: {r.status_code} {r.text[:200]}")
    remember_temp_user(name, password)
    return name


def remove_temp_applicant(name):
    try:
        base = f"{config.KEYCLOAK_ADMIN_URL}/admin/realms/{config.APPLICANT_REALM}"
        h = _admin_headers()
        found = requests.get(base + "/users", params={"username": name, "exact": "true"}, headers=h, timeout=10)
        for u in found.json() if found.status_code == 200 else []:
            requests.delete(f"{base}/users/{u['id']}", headers=h, timeout=10)
    except requests.RequestException:
        pass
    forget_temp_user(name)
