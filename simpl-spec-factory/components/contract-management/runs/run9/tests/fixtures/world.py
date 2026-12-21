"""Shared helpers: configuration, HTTP, stubs, test data. Black box only."""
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
from urllib.parse import unquote

import requests


def env(name, default):
    return os.environ.get(name) or default


class Cfg:
    api = env("API_URL", "http://localhost:8590/contract/v1")
    ui = env("UI_BACKEND_URL", "http://localhost:8591/contract-ui/v1")
    health = env("HEALTH_URL", "http://localhost:8590/health")
    ui_health = env("UI_BACKEND_HEALTH_URL", "http://localhost:8591/health")
    token_url = env("TOKEN_URL", "http://localhost:8593/realms/simpl/protocol/openid-connect/token")
    token_client = env("TOKEN_CLIENT", "contract-manager-ui")
    password = env("USER_PASSWORD", "Password1!")
    kafka = env("KAFKA_BOOTSTRAP", "127.0.0.1:8595")
    topic = env("KAFKA_TOPIC", "notifications")
    stubs = env("STUBS_URL", "http://localhost:8596")
    store_down = env("STORE_DOWN_API_URL", "http://localhost:8599/contract/v1")
    keys = {
        "connector": env("CM_API_KEY_CONNECTOR", "test-key-connector"),
        "ui-backend": env("CM_API_KEY_UI_BACKEND", "test-key-ui-backend"),
        "monitoring": env("CM_API_KEY_MONITORING", "test-key-monitoring"),
        "plain": env("CM_API_KEY_PLAIN", "test-key-plain"),
        "contract-manager": env("UI_API_KEY", "test-key-contract-manager"),
    }
    counterparty_key = env("COUNTERPARTY_API_KEY", "test-key-counterparty-out")
    participant = env("PARTICIPANT_ID", "did:web:participant.self.test")
    counterparty = env("COUNTERPARTY_ID", "did:web:participant.counterparty.test")
    offer_timeout = int(env("OFFER_TIMEOUT_SECONDS", "20"))
    establishment_timeout = int(env("ESTABLISHMENT_TIMEOUT_SECONDS", "30"))
    breaker_open = int(env("CIRCUIT_BREAKER_OPEN_SECONDS", "5"))
    consent_ui = env("CONSENT_UI_URL", "http://stubs:8080/consent-ui")
    frontend = env("CONTRACT_UI_FRONTEND_URL", "http://frontend.test")


ISSUER_CONSUMER = "did:web:issuer.consumer.test"
ISSUER_PROVIDER = "did:web:issuer.provider.test"
ISSUER_FEDERATED = "did:web:issuer.federated.test"
NEIGHBOURS = ["connector", "vc-issuer", "signer", "wallet", "counterparty", "consent", "consent-ui", "participants"]
DATE_RE = re.compile(r"^\d{4}-\d\d-\d\dT\d\d:\d\d:\d\d(\.\d+)?Z$")


def uid():
    return uuid.uuid4().hex[:12]


def sha(data):
    if isinstance(data, str):
        data = data.encode("utf-8")
    return hashlib.sha256(data).hexdigest()


def iso(delta_seconds=0):
    t = datetime.now(timezone.utc) + timedelta(seconds=delta_seconds)
    return t.strftime("%Y-%m-%dT%H:%M:%SZ")


def parse_time(value):
    return datetime.fromisoformat(value.replace("Z", "+00:00"))


def poll(fn, timeout=10.0, interval=0.5):
    """Call fn until it returns a truthy value; return the last value."""
    end = time.time() + timeout
    while True:
        value = fn()
        if value or time.time() >= end:
            return value
        time.sleep(interval)


# ---------------------------------------------------------------- tokens
_tokens = {}


def token(user):
    name = {"writer": "cm-writer", "reader": "cm-reader", "norole": "cm-norole"}[user]
    cached = _tokens.get(name)
    if cached and time.time() - cached[1] < 25:
        return cached[0]
    value = fresh_token(name)
    _tokens[name] = (value, time.time())
    return value


def fresh_token(name):
    r = requests.post(Cfg.token_url, data={"grant_type": "password", "client_id": Cfg.token_client,
                                           "username": name, "password": Cfg.password}, timeout=20)
    r.raise_for_status()
    return r.json()["access_token"]


def tampered_token():
    head, payload, sig = token("writer").split(".")
    raw = base64.urlsafe_b64decode(sig + "=" * (-len(sig) % 4))
    bad = bytes([raw[0] ^ 0xFF]) + raw[1:]
    return ".".join([head, payload, base64.urlsafe_b64encode(bad).decode().rstrip("=")])


def auth_headers(caller):
    """caller: writer, reader, norole, no token, tampered token, a key name, no key, wrong key, anonymous."""
    if caller in ("writer", "reader", "norole"):
        return {"Authorization": "Bearer " + token(caller)}
    if caller == "tampered token":
        return {"Authorization": "Bearer " + tampered_token()}
    if caller in Cfg.keys:
        return {"X-Api-Key": Cfg.keys[caller]}
    if caller == "wrong key":
        return {"X-Api-Key": "wrong-" + uid()}
    if caller in ("no key", "no token", "anonymous"):
        return {}
    raise ValueError("unknown caller " + caller)


def http(method, url, caller=None, headers=None, **kw):
    h = dict(auth_headers(caller)) if caller else {}
    h.update(headers or {})
    h = {k: v for k, v in h.items() if v is not None}
    kw.setdefault("timeout", 30)
    kw.setdefault("allow_redirects", False)
    return requests.request(method, url, headers=h, **kw)


def body_of(response):
    try:
        return response.json()
    except ValueError:
        return None


# ---------------------------------------------------------------- stubs
class Stubs:
    @staticmethod
    def mode(neighbour, mode):
        r = requests.post(f"{Cfg.stubs}/{neighbour}/__control", json={"mode": mode}, timeout=20)
        assert r.status_code < 300, f"stub control {neighbour} {mode}: {r.status_code}"

    @staticmethod
    def calls(neighbour):
        r = requests.get(f"{Cfg.stubs}/{neighbour}/__calls", timeout=20)
        r.raise_for_status()
        data = r.json()
        if isinstance(data, dict):
            data = data.get("calls", data.get("items", []))
        out = []
        for c in data:
            body = c.get("body")
            if isinstance(body, str):
                try:
                    body = json.loads(body)
                except ValueError:
                    pass
            headers = {}
            for k, v in (c.get("headers") or {}).items():
                headers[k.lower()] = v[0] if isinstance(v, list) and v else v
            path = unquote(str(c.get("path") or c.get("url") or ""))
            out.append({"method": str(c.get("method", "")).upper(), "path": path,
                        "headers": headers, "body": body})
        return out

    @staticmethod
    def matching(neighbour, path_part=None, contains=None):
        found = []
        for c in Stubs.calls(neighbour):
            if path_part and path_part not in c["path"]:
                continue
            if contains and contains not in json.dumps(c["body"]) and contains not in c["path"]:
                continue
            found.append(c)
        return found

    @staticmethod
    def notifications(cn, kind=None):
        calls = Stubs.matching("connector", f"/notifications/{cn}")
        return [c for c in calls if kind is None or (isinstance(c["body"], dict) and c["body"].get("type") == kind)]

    @staticmethod
    def signed(cn, value):
        return [c for c in Stubs.matching("connector", f"/signed/{cn}/{value}")]

    @staticmethod
    def credential_status(cred_id, status):
        r = requests.post(f"{Cfg.stubs}/vc-issuer/__credentialStatus", json={"id": cred_id, "status": status}, timeout=20)
        assert r.status_code < 300

    @staticmethod
    def validation_result(cred_id, result):
        r = requests.post(f"{Cfg.stubs}/signer/__validationResult",
                          json={"credentialId": cred_id, "result": result}, timeout=20)
        assert r.status_code < 300

    @staticmethod
    def consent(cn, assertion_id, status):
        r = requests.post(f"{Cfg.stubs}/consent/__consentAssertions",
                          json={"contractNegotiationId": cn, "consentAssertionId": assertion_id,
                                "status": status}, timeout=20)
        assert r.status_code < 300

    @staticmethod
    def participant(pid, email):
        r = requests.post(f"{Cfg.stubs}/participants/__participants", json={"id": pid, "email": email}, timeout=20)
        assert r.status_code < 300


# ---------------------------------------------------------------- test data
class Contract:
    """One negotiation made by a scenario."""

    def __init__(self, side="PROVIDER", asset=None, consumer=None, provider=None):
        u = uid()
        self.side = side
        self.cn = f"cn-{u}"
        self.ca = str(uuid.uuid4())
        self.cd = f"def-{u}"
        self.offer_id = f"offer-{u}"
        self.asset = asset or f"asset-{u}"
        if side == "PROVIDER":
            self.provider = provider or Cfg.participant
            self.consumer = consumer or Cfg.counterparty
        else:
            self.provider = provider or Cfg.counterparty
            self.consumer = consumer or Cfg.participant
        self.resource_name = f"Resource {u}"
        self.provider_name = f"Provider {u}"
        self.consumer_name = f"Consumer {u}"
        self.html = (f"<table><caption>Terms {u}</caption><tbody><tr><th colspan=\"2\">Usage</th></tr>"
                     f"<tr><td>Resource</td><td>{self.resource_name}</td></tr></tbody></table>")
        self.hash = sha(self.html)
        self.vc_id = None
        self.vc_valid_until = None
        self.consent_id = None

    def create_body(self):
        return {"contractNegotiationId": self.cn, "assetId": self.asset, "providerId": self.provider,
                "consumerId": self.consumer, "contractOfferId": self.offer_id,
                "resourceName": self.resource_name, "providerName": self.provider_name,
                "consumerName": self.consumer_name, "humanReadable": self.html, "hash": self.hash}

    def offer_body(self):
        return {"humanReadable": self.html, "hash": self.hash, "assetId": self.asset,
                "providerId": self.provider, "consumerId": self.consumer, "contractAgreementId": self.ca,
                "resourceName": self.resource_name, "providerName": self.provider_name,
                "consumerName": self.consumer_name}

    def search_body(self):
        return {"consumerId": self.consumer, "assetId": self.asset}

    def credential(self, variant="valid"):
        """The credential the other party signed: Consumer's on the Provider side, Provider's on the Consumer side."""
        subject = {"contractNegotiationId": self.cn, "assetId": self.asset, "providerId": self.provider,
                   "consumerId": self.consumer, "offerHash": self.hash}
        issuer = ISSUER_CONSUMER
        if self.side == "CONSUMER":
            subject["contractAgreementId"] = self.ca
            issuer = ISSUER_PROVIDER
        vc_id = f"urn:uuid:{uuid.uuid4()}"
        start, end = -3600, 365 * 86400
        for name in ("assetId", "consumerId", "providerId", "contractNegotiationId", "offerHash"):
            if f"different {name}" in variant:
                subject[name] = sha("other") if name == "offerHash" else f"other-{uid()}"
            if f"missing {name}" in variant:
                del subject[name]
        if "wrong type assetId" in variant:
            subject["assetId"] = 12345
        if "extra claims" in variant:
            subject["secretNote"] = "copied-claim-" + uid()
        if "expired within skew" in variant:
            end = -30
        elif "expired" in variant:
            end = -600
        if "not yet valid within skew" in variant:
            start = 30
        elif "not yet valid" in variant:
            start = 600
        if "untrusted issuer" in variant:
            issuer = "did:web:issuer.unknown.test"
        if "federated issuer" in variant:
            issuer = ISSUER_FEDERATED
        vc = {"@context": ["https://www.w3.org/ns/credentials/v2"], "id": vc_id,
              "type": ["VerifiableCredential", "UsageContractCredential"], "issuer": issuer,
              "validFrom": iso(start), "credentialSubject": subject,
              "proof": {"type": "DataIntegrityProof", "proofPurpose": "assertionMethod",
                        "cryptosuite": "eddsa-rdfc-2022", "created": iso(),
                        "verificationMethod": issuer + "#key-1", "proofValue": "z4byXHNDtestproof"}}
        if "no validUntil" not in variant:
            vc["validUntil"] = iso(end)
        self.vc_id = vc_id
        self.vc_valid_until = vc.get("validUntil")
        if "invalid signature" in variant:
            Stubs.validation_result(vc_id, "INVALID")
        if "indeterminate signature" in variant:
            Stubs.validation_result(vc_id, "INDETERMINATE")
        if "revoked" in variant:
            Stubs.credential_status(vc_id, "REVOKED")
        if "suspended" in variant:
            Stubs.credential_status(vc_id, "SUSPENDED")
        return vc


def pdf_bytes(tag):
    return (f"%PDF-1.4\n% {tag}\n1 0 obj<</Type/Catalog/Pages 2 0 R>>endobj\n"
            "2 0 obj<</Type/Pages/Kids[]/Count 0>>endobj\ntrailer<</Root 1 0 R>>\n%%EOF\n").encode()


def docx_bytes(tag):
    buf = io.BytesIO()
    with zipfile.ZipFile(buf, "w", zipfile.ZIP_DEFLATED) as z:
        z.writestr("[Content_Types].xml",
                   '<?xml version="1.0"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">'
                   '<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>'
                   '<Default Extension="xml" ContentType="application/xml"/><Override PartName="/word/document.xml" '
                   'ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/></Types>')
        z.writestr("_rels/.rels",
                   '<?xml version="1.0"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">'
                   '<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" '
                   'Target="word/document.xml"/></Relationships>')
        z.writestr("word/document.xml",
                   '<?xml version="1.0"?><w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">'
                   f'<w:body><w:p><w:r><w:t>{tag}</w:t></w:r></w:p></w:body></w:document>')
    return buf.getvalue()


DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
