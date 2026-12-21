"""Black-box client helpers: configuration, HTTP, tokens, stubs, Kafka and data builders.

Configuration comes from environment variables only (see README.md).
"""
import base64
import hashlib
import io
import json
import os
import re
import time
import uuid
import zipfile
from datetime import datetime, timedelta, timezone

import requests


def env(name, default):
    return os.environ.get(name) or default


API = env("API_URL", "http://localhost:8590/contract/v1").rstrip("/")
UI = env("UI_BACKEND_URL", "http://localhost:8591/contract-ui/v1").rstrip("/")
HEALTH = env("HEALTH_URL", "http://localhost:8590/health")
UI_HEALTH = env("UI_BACKEND_HEALTH_URL", "http://localhost:8591/health")
TOKEN_URL = env("TOKEN_URL", "http://localhost:8593/realms/simpl/protocol/openid-connect/token")
TOKEN_CLIENT = env("TOKEN_CLIENT", "contract-manager-ui")
PASSWORD = env("USER_PASSWORD", "Password1!")
STUBS = env("STUBS_URL", "http://localhost:8596").rstrip("/")
STORE_DOWN_API = env("STORE_DOWN_API_URL", "http://localhost:8599/contract/v1").rstrip("/")
KAFKA_BOOTSTRAP = env("KAFKA_BOOTSTRAP", "127.0.0.1:8595")
KAFKA_TOPIC = env("KAFKA_TOPIC", "notifications")
KEYS = {
    "connector": env("CM_API_KEY_CONNECTOR", "test-key-connector"),
    "ui-backend": env("CM_API_KEY_UI_BACKEND", "test-key-ui-backend"),
    "monitoring": env("CM_API_KEY_MONITORING", "test-key-monitoring"),
    "plain": env("CM_API_KEY_PLAIN", "test-key-plain"),
    "contract-manager": env("UI_API_KEY", "test-key-contract-manager"),
    "wrong": "not-a-valid-key",
}
COUNTERPARTY_KEY = env("COUNTERPARTY_API_KEY", "test-key-counterparty-out")
SELF_ID = env("PARTICIPANT_ID", "did:web:participant.self.test")
OTHER_ID = env("COUNTERPARTY_ID", "did:web:participant.counterparty.test")
FRONTEND_URL = env("CONTRACT_UI_FRONTEND_URL", "http://frontend.test").rstrip("/")
CONSENT_UI_URL = env("CONSENT_UI_URL", "http://stubs:8080/consent-ui").rstrip("/")
OFFER_TIMEOUT = int(env("OFFER_TIMEOUT_SECONDS", "20"))
ESTABLISHMENT_TIMEOUT = int(env("ESTABLISHMENT_TIMEOUT_SECONDS", "30"))
BREAKER_OPEN = int(env("CIRCUIT_BREAKER_OPEN_SECONDS", "5"))

ISSUER_PROVIDER = "did:web:issuer.provider.test"
ISSUER_CONSUMER = "did:web:issuer.consumer.test"
ISSUER_FEDERATED = "did:web:issuer.federated.test"
ISSUER_UNTRUSTED = "did:web:issuer.unknown.test"

WALLET_MESSAGES = {
    "UNAVAILABLE": "Secure storage location unavailable",
    "TIMEOUT": "Secure storage location unavailable",
    "FULL": "Secure storage location is full",
    "CORRUPTED": "Secure storage location is corrupted",
}

HTTP_TIMEOUT = 40


def new_id(prefix):
    return f"{prefix}-{uuid.uuid4().hex[:16]}"


def iso(delta_seconds=0):
    t = datetime.now(timezone.utc) + timedelta(seconds=delta_seconds)
    return t.strftime("%Y-%m-%dT%H:%M:%SZ")


def iso_offset(delta_seconds=0):
    """The same instant as iso(), written with a +02:00 offset."""
    t = datetime.now(timezone(timedelta(hours=2))) + timedelta(seconds=delta_seconds)
    return t.strftime("%Y-%m-%dT%H:%M:%S+02:00")


def instant(value):
    return datetime.fromisoformat(str(value).replace("Z", "+00:00"))


def is_utc_datetime(value):
    return bool(re.fullmatch(r"\d{4}-\d\d-\d\dT\d\d:\d\d:\d\d(\.\d+)?Z", str(value)))


def sha256_hex(data):
    if isinstance(data, str):
        data = data.encode("utf-8")
    return hashlib.sha256(data).hexdigest()


def poll(check, timeout=10.0, interval=0.5):
    """Call check() until it returns a truthy value. Returns the last value."""
    end = time.time() + timeout
    while True:
        value = check()
        if value or time.time() >= end:
            return value
        time.sleep(interval)


# ---------------------------------------------------------------- tokens

_tokens = {}


def fetch_token(user):
    r = requests.post(TOKEN_URL, data={"grant_type": "password", "client_id": TOKEN_CLIENT,
                                        "username": user, "password": PASSWORD}, timeout=20)
    assert r.status_code == 200, f"no token for {user}: {r.status_code} {r.text[:300]}"
    return r.json()["access_token"]


def token(user):
    cached = _tokens.get(user)
    if not cached or time.time() - cached[1] > 30:
        cached = (fetch_token(user), time.time())
        _tokens[user] = cached
    return cached[0]


def claims(jwt):
    part = jwt.split(".")[1]
    return json.loads(base64.urlsafe_b64decode(part + "=" * (-len(part) % 4)))


# ---------------------------------------------------------------- HTTP

def call(method, url, key=None, user=None, bearer=None, headers=None, **kwargs):
    h = {}
    if key:
        h["X-Api-Key"] = KEYS.get(key, key)
    if user:
        h["Authorization"] = "Bearer " + token(user)
    if bearer:
        h["Authorization"] = "Bearer " + bearer
    h.update(headers or {})
    return requests.request(method, url, headers=h, timeout=HTTP_TIMEOUT, **kwargs)


def cm(method, path, **kwargs):
    return call(method, API + path, **kwargs)


def ui(method, path, **kwargs):
    return call(method, UI + path, **kwargs)


def expect(response, status, what=""):
    assert response.status_code == status, (
        f"{what} expected {status}, got {response.status_code}: "
        f"{response.request.method} {response.request.url} -> {response.text[:600]}")
    return response


# ---------------------------------------------------------------- stubs

STUB_NAMES = ["connector", "vc-issuer", "signer", "wallet", "counterparty", "consent", "consent-ui", "participants"]


def set_mode(stub, mode):
    r = requests.post(f"{STUBS}/{stub}/__control", json={"mode": mode}, timeout=20)
    assert r.status_code < 300, f"stub control {stub} {mode} failed: {r.status_code} {r.text[:200]}"


def stub_post(path, body):
    r = requests.post(STUBS + path, json=body, timeout=20)
    assert r.status_code < 300, f"stub call {path} failed: {r.status_code} {r.text[:200]}"
    return r


def _decode(value):
    if isinstance(value, str):
        try:
            return json.loads(value)
        except ValueError:
            return value
    return value


def journal(stub):
    """The stub's recorded calls, normalised to {method, path, headers, body}."""
    r = requests.get(f"{STUBS}/{stub}/__calls", timeout=20)
    assert r.status_code == 200, f"journal of {stub}: {r.status_code} {r.text[:200]}"
    data = r.json()
    if isinstance(data, dict):
        data = data.get("calls", data.get("requests", []))
    out = []
    for entry in data:
        headers = {}
        for k, v in (entry.get("headers") or {}).items():
            headers[k.lower()] = v[0] if isinstance(v, list) and v else v
        path = entry.get("path") or entry.get("url") or ""
        path = re.sub(r"^https?://[^/]+", "", path)
        if path.startswith(f"/{stub}/"):
            path = path[len(stub) + 1:]
        out.append({"method": (entry.get("method") or "").upper(), "path": path,
                    "headers": headers, "body": _decode(entry.get("body"))})
    return out


def calls(stub, method=None, path=None, containing=None):
    found = []
    for c in journal(stub):
        if method and c["method"] and c["method"] != method:
            continue
        if path and not re.search(path, c["path"]):
            continue
        if containing and containing not in (c["path"] + json.dumps(c["body"])):
            continue
        found.append(c)
    return found


def wait_calls(stub, at_least=1, timeout=10, **kw):
    poll(lambda: len(calls(stub, **kw)) >= at_least, timeout)
    return calls(stub, **kw)


def credentials_in(value):
    """Every dict with a credentialSubject inside a JSON value."""
    value = _decode(value)
    if isinstance(value, dict):
        if "credentialSubject" in value:
            return [value]
        return [c for v in value.values() for c in credentials_in(v)]
    if isinstance(value, list):
        return [c for v in value for c in credentials_in(v)]
    return []


def stored_in_wallet(negotiation_id):
    r = requests.get(f"{STUBS}/wallet/credentials", timeout=20)
    assert r.status_code == 200, f"wallet list: {r.status_code} {r.text[:200]}"
    return [c for c in credentials_in(r.json())
            if negotiation_id in json.dumps(c.get("credentialSubject"))]


def notifications(negotiation_id, kind=None):
    found = [c["body"] for c in calls("connector", "POST", rf"/notifications/{re.escape(negotiation_id)}$")]
    return [b for b in found if isinstance(b, dict) and (kind is None or b.get("type") == kind)]


def signed_calls(negotiation_id):
    """The 'true'/'false' values of the connector's /signed calls for one negotiation."""
    return [c["path"].rsplit("/", 1)[1]
            for c in calls("connector", "POST", rf"/signed/{re.escape(negotiation_id)}/(true|false)$")]


# ---------------------------------------------------------------- Kafka

def kafka_messages(containing, timeout=10, settle=0):
    """Messages of the notification topic whose value contains the text."""
    from kafka import KafkaConsumer
    consumer = KafkaConsumer(KAFKA_TOPIC, bootstrap_servers=KAFKA_BOOTSTRAP.split(","), group_id=None,
                             auto_offset_reset="earliest", enable_auto_commit=False)
    found = []
    try:
        end = time.time() + timeout
        hit_at = None
        while time.time() < end:
            for records in consumer.poll(timeout_ms=500).values():
                for rec in records:
                    text = (rec.value or b"").decode("utf-8", "replace")
                    if containing in text:
                        found.append({"value": json.loads(text),
                                      "headers": {k: v.decode() for k, v in (rec.headers or [])}})
                        hit_at = hit_at or time.time()
            if hit_at and time.time() - hit_at >= settle:
                break
    finally:
        consumer.close()
    return found


# ---------------------------------------------------------------- data builders

def html_for(asset):
    return f"<table><tr><th>Resource</th><td>{asset}</td></tr></table>"


def credential(subject, issuer, valid_from=-3600, valid_until=86400 * 365, vc_id=None):
    vc = {
        "@context": ["https://www.w3.org/ns/credentials/v2"],
        "id": vc_id or f"urn:uuid:{uuid.uuid4()}",
        "type": ["VerifiableCredential", "UsageContractCredential"],
        "issuer": issuer,
        "validFrom": iso(valid_from),
        "credentialSubject": subject,
        "proof": {"type": "DataIntegrityProof", "cryptosuite": "eddsa-rdfc-2022", "created": iso(-60),
                  "proofPurpose": "assertionMethod", "verificationMethod": issuer + "#key-1",
                  "proofValue": "z3FXQjecWufY46yg5abdVZsXqLhxhueuSoZgNSARiKBk9czhSePTFehP8c3PGfb6a22gkfUKKm"},
    }
    if valid_until is not None:
        vc["validUntil"] = iso(valid_until)
    return vc


def docx_bytes(marker):
    buf = io.BytesIO()
    with zipfile.ZipFile(buf, "w") as z:
        z.writestr("[Content_Types].xml",
                   '<?xml version="1.0" encoding="UTF-8"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">'
                   '<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>'
                   '<Default Extension="xml" ContentType="application/xml"/>'
                   '<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/></Types>')
        z.writestr("_rels/.rels",
                   '<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">'
                   '<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/></Relationships>')
        z.writestr("word/document.xml",
                   '<?xml version="1.0" encoding="UTF-8"?><w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">'
                   f"<w:body><w:p><w:r><w:t>{marker}</w:t></w:r></w:p></w:body></w:document>")
    return buf.getvalue()


MEDIA = {
    "pdf": "application/pdf",
    "txt": "text/plain",
    "docx": "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
}


def document(kind, marker):
    if kind == "pdf":
        return (b"%PDF-1.4\n1 0 obj<</Type/Catalog/Pages 2 0 R>>endobj\n2 0 obj<</Type/Pages/Kids[]/Count 0>>endobj\n"
                b"% " + marker.encode() + b"\ntrailer<</Root 1 0 R>>\n%%EOF\n")
    if kind == "docx":
        return docx_bytes(marker)
    return f"Contract clause {marker}\n".encode()
