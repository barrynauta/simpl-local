"""Shared harness: configuration, HTTP, tokens, stubs, records and flows.

Configuration comes only from environment variables; the defaults are the
test values of the build profile.
"""
import base64
import copy
import datetime as dt
import hashlib
import json
import os
import re
import time
import uuid
from urllib.parse import unquote

import requests


def env(name, default):
    return os.environ.get(name) or default


API_URL = env("API_URL", "http://localhost:8590/contract/v1").rstrip("/")
UI_URL = env("UI_BACKEND_URL", "http://localhost:8591/contract-ui/v1").rstrip("/")
HEALTH_URL = env("HEALTH_URL", "http://localhost:8590/health")
UI_HEALTH_URL = env("UI_BACKEND_HEALTH_URL", "http://localhost:8591/health")
TOKEN_URL = env("TOKEN_URL", "http://localhost:8593/realms/simpl/protocol/openid-connect/token")
TOKEN_CLIENT = env("TOKEN_CLIENT", "contract-manager-ui")
USER_PASSWORD = env("USER_PASSWORD", "Password1!")
STUBS_URL = env("STUBS_URL", "http://localhost:8596").rstrip("/")
STORE_DOWN_API_URL = env("STORE_DOWN_API_URL", "http://localhost:8599/contract/v1").rstrip("/")
KAFKA_BOOTSTRAP = env("KAFKA_BOOTSTRAP", "127.0.0.1:8595")
KAFKA_TOPIC = env("KAFKA_TOPIC", "notifications")
PARTICIPANT_ID = env("PARTICIPANT_ID", "did:web:participant.self.test")
COUNTERPARTY_ID = env("COUNTERPARTY_ID", "did:web:participant.counterparty.test")
FRONTEND_URL = env("CONTRACT_UI_FRONTEND_URL", "http://frontend.test")
OFFER_TIMEOUT = int(env("OFFER_TIMEOUT_SECONDS", "20"))
ESTABLISHMENT_TIMEOUT = int(env("ESTABLISHMENT_TIMEOUT_SECONDS", "30"))
BREAKER_OPEN = int(env("CIRCUIT_BREAKER_OPEN_SECONDS", "5"))

KEYS = {
    "connector": env("CM_API_KEY_CONNECTOR", "test-key-connector"),
    "ui-backend": env("CM_API_KEY_UI_BACKEND", "test-key-ui-backend"),
    "monitoring": env("CM_API_KEY_MONITORING", "test-key-monitoring"),
    "plain": env("CM_API_KEY_PLAIN", "test-key-plain"),
    "contract-manager": env("UI_API_KEY", "test-key-contract-manager"),
    "wrong": "no-such-key-0000",
}
USERS = {"writer": "cm-writer", "reader": "cm-reader", "norole": "cm-norole"}

ISSUERS = {
    "consumer": "did:web:issuer.consumer.test",
    "provider": "did:web:issuer.provider.test",
    "federated": "did:web:issuer.federated.test",
    "untrusted": "did:web:issuer.stranger.test",
}

# ---------------------------------------------------------------- tokens
_tokens = {}
_expired = {}


def fetch_token(user):
    r = requests.post(TOKEN_URL, data={
        "grant_type": "password", "client_id": TOKEN_CLIENT,
        "username": USERS[user], "password": USER_PASSWORD}, timeout=10)
    assert r.status_code == 200, f"no token for {user}: {r.status_code} {r.text}"
    return r.json()["access_token"]


def token(user):
    value, at = _tokens.get(user, (None, 0))
    if not value or time.time() - at > 25:
        value = fetch_token(user)
        _tokens[user] = (value, time.time())
    return value


def tampered_token():
    head, body, sig = token("writer").split(".")
    middle = len(sig) // 2
    swapped = "A" if sig[middle] != "A" else "B"
    return ".".join([head, body, sig[:middle] + swapped + sig[middle + 1:]])


def expired_token():
    """A really expired token. Waits past exp plus the usual 60 s clock skew."""
    if "value" not in _expired:
        value = fetch_token("writer")
        part = value.split(".")[1]
        claims = json.loads(base64.urlsafe_b64decode(part + "=" * (-len(part) % 4)))
        wait = claims["exp"] + 65 - time.time()
        assert wait < 200, "token lifespan is not the short test value of decision E2"
        time.sleep(max(wait, 0))
        _expired["value"] = value
    return _expired["value"]


def auth_headers(actor):
    """actor: writer, reader, norole, expired, tampered, garbage, nobody or key:<name>."""
    if actor == "nobody":
        return {}
    if actor.startswith("key:"):
        return {"X-Api-Key": KEYS[actor[4:]]}
    if actor == "expired":
        value = expired_token()
    elif actor == "tampered":
        value = tampered_token()
    elif actor == "garbage":
        value = "not-a-token"
    else:
        value = token(actor)
    return {"Authorization": f"Bearer {value}"}


# ---------------------------------------------------------------- http
def request(method, url, actor=None, headers=None, **kw):
    h = {"Accept": "*/*"}
    if actor:
        h.update(auth_headers(actor))
    h.update(headers or {})
    h = {k: v for k, v in h.items() if v is not None}
    kw.setdefault("timeout", 40)
    return requests.request(method, url, headers=h, **kw)


def cm(method, path, actor="key:connector", **kw):
    return request(method, API_URL + path, actor, **kw)


def ui(method, path, actor="writer", **kw):
    return request(method, UI_URL + path, actor, **kw)


def expect(response, status, what=""):
    assert response.status_code == status, (
        f"{what} expected {status}, got {response.status_code}: "
        f"{response.request.method} {response.request.url} -> {response.text[:600]}")
    return response


def poll(fn, seconds=10, every=0.5):
    """Call fn until it returns a truthy value; return the last value."""
    end = time.time() + seconds
    while True:
        value = fn()
        if value or time.time() >= end:
            return value
        time.sleep(every)


# ---------------------------------------------------------------- stubs
STUBS = ["connector", "vc-issuer", "signer", "wallet", "counterparty", "consent",
         "consent-ui", "participants"]


def stub_url(name, path):
    return f"{STUBS_URL}/{name}{path}"


def set_mode(name, mode):
    r = requests.post(stub_url(name, "/__control"), json={"mode": mode}, timeout=10)
    assert r.status_code < 300, f"stub {name} refused mode {mode}: {r.status_code} {r.text}"


def calls(name):
    r = requests.get(stub_url(name, "/__calls"), timeout=10)
    assert r.status_code == 200, f"no journal for stub {name}: {r.status_code}"
    data = r.json()
    if isinstance(data, dict):
        data = data.get("calls", data.get("requests", []))
    result = []
    for entry in data:
        path = str(entry.get("path") or entry.get("url") or "")
        body = entry.get("body")
        if isinstance(body, str):
            try:
                body = json.loads(body)
            except ValueError:
                pass
        headers = {k.lower(): (v[0] if isinstance(v, list) and v else v)
                   for k, v in (entry.get("headers") or {}).items()}
        result.append({"path": unquote(path.split("?")[0]), "headers": headers, "body": body,
                       "raw": json.dumps(entry)})
    return result


def find_calls(name, path_regex, contains=None):
    return [c for c in calls(name)
            if re.search(path_regex, c["path"]) and (contains is None or contains in c["raw"])]


def credential_status(credential_id, status):
    r = requests.post(stub_url("vc-issuer", "/__credentialStatus"),
                      json={"id": credential_id, "status": status}, timeout=10)
    assert r.status_code < 300, f"credential status not set: {r.status_code} {r.text}"


def validation_result(credential_id, result):
    r = requests.post(stub_url("signer", "/__validationResult"),
                      json={"credentialId": credential_id, "result": result}, timeout=10)
    assert r.status_code < 300, f"validation result not set: {r.status_code} {r.text}"


def set_consent(cn, assertion_id, status):
    r = requests.post(stub_url("consent", "/__consentAssertions"), json={
        "contractNegotiationId": cn, "consentAssertionId": assertion_id, "status": status}, timeout=10)
    assert r.status_code < 300, f"consent not set: {r.status_code} {r.text}"


def set_participant(participant_id, email):
    r = requests.post(stub_url("participants", "/__participants"),
                      json={"id": participant_id, "email": email}, timeout=10)
    assert r.status_code < 300, f"participant not set: {r.status_code} {r.text}"


# ---------------------------------------------------------------- records
def sha(text):
    data = text.encode("utf-8") if isinstance(text, str) else text
    return hashlib.sha256(data).hexdigest()


def iso(offset_seconds=0):
    t = dt.datetime.now(dt.timezone.utc) + dt.timedelta(seconds=offset_seconds)
    return t.strftime("%Y-%m-%dT%H:%M:%SZ")


class Record:
    """The ids and data of one negotiation."""

    def __init__(self, side="PROVIDER", **same):
        u = uuid.uuid4().hex[:12]
        self.uid = u
        self.side = side
        self.cn = str(uuid.uuid4())
        self.agr = str(uuid.uuid4())
        self.definition = f"def-{u}"
        self.asset = same.get("asset") or f"asset-{u}"
        self.consumer = same.get("consumer") or f"did:web:consumer-{u}"
        self.provider = f"did:web:provider-{u}"
        self.offer = f"offer-{u}"
        self.resource_name = f"Weather Data {u}"
        self.provider_name = f"Provider Org {u}"
        self.consumer_name = f"Consumer Org {u}"
        self.email = f"consumer-{u}@example.test"
        self.html = f"<table><tr><td>Resource</td><td>{u}</td></tr></table>"
        self.extra = {}

    @property
    def counterparty(self):
        return self.consumer if self.side == "PROVIDER" else self.provider

    @property
    def hash(self):
        return sha(self.html)

    def values(self):
        return {"cn": self.cn, "agr": self.agr, "def": self.definition, "asset": self.asset,
                "consumer": self.consumer, "provider": self.provider, "offer": self.offer,
                "uid": self.uid, "resourceName": self.resource_name,
                "providerName": self.provider_name, "consumerName": self.consumer_name,
                "html": self.html, "hash": self.hash, "email": self.email,
                "frontendUrl": FRONTEND_URL, "monitoringKey": KEYS["monitoring"],
                "self": PARTICIPANT_ID, "counterparty": self.counterparty}


# ---------------------------------------------------------------- bodies
def search_body(r):
    return {"consumerId": r.consumer, "assetId": r.asset}


def create_body(r):
    return {"contractNegotiationId": r.cn, "assetId": r.asset, "providerId": r.provider,
            "consumerId": r.consumer, "contractOfferId": r.offer, "resourceName": r.resource_name,
            "providerName": r.provider_name, "consumerName": r.consumer_name,
            "humanReadable": r.html, "hash": r.hash}


def offer_body(r):
    return {"humanReadable": r.html, "hash": r.hash, "assetId": r.asset, "providerId": r.provider,
            "consumerId": r.consumer, "contractAgreementId": r.agr,
            "resourceName": r.resource_name, "providerName": r.provider_name,
            "consumerName": r.consumer_name}


def ui_offer_body(r):
    return {"humanReadable": r.html, "hash": r.hash}


def subject(r, by):
    s = {"contractNegotiationId": r.cn, "assetId": r.asset, "providerId": r.provider,
         "consumerId": r.consumer, "offerHash": r.hash}
    if by == "provider":
        s["contractAgreementId"] = r.agr
    return s


def credential(r, by, issuer=None):
    """A usage contract VC as the other party would send it."""
    issuer = issuer or ISSUERS[by]
    return {"@context": ["https://www.w3.org/ns/credentials/v2"],
            "id": f"urn:uuid:{uuid.uuid4()}",
            "type": ["VerifiableCredential"],
            "issuer": issuer,
            "validFrom": iso(-300),
            "validUntil": iso(365 * 86400),
            "credentialSubject": subject(r, by),
            "proof": {"type": "DataIntegrityProof", "cryptosuite": "eddsa-rdfc-2022",
                      "proofPurpose": "assertionMethod", "verificationMethod": issuer + "#key-1",
                      "created": iso(-300), "proofValue": "z3FactoryTestProof"}}


def defective_credential(r, by, defect, issuer=None):
    vc = credential(r, by, issuer)
    s = vc["credentialSubject"]
    mismatch = {"asset-mismatch": "assetId", "consumer-mismatch": "consumerId",
                "provider-mismatch": "providerId", "negotiation-mismatch": "contractNegotiationId"}
    if defect in mismatch:
        s[mismatch[defect]] = "other-" + r.uid
    elif defect == "offerhash-mismatch":
        s["offerHash"] = sha("other terms " + r.uid)
    elif defect == "missing-field":
        del s["assetId"]
    elif defect == "wrong-type":
        s["assetId"] = 42
    elif defect == "expired":
        vc["validFrom"], vc["validUntil"] = iso(-7200), iso(-3600)
    elif defect == "not-yet-valid":
        vc["validFrom"] = iso(3600)
    elif defect == "within-skew":
        vc["validFrom"] = iso(30)
    elif defect == "ended-within-skew":
        vc["validUntil"] = iso(-30)
    elif defect == "starts-after-skew":
        vc["validFrom"] = iso(120)
    elif defect == "no-end":
        del vc["validUntil"]
    elif defect == "untrusted-issuer":
        vc["issuer"] = ISSUERS["untrusted"]
    elif defect == "revoked":
        credential_status(vc["id"], "REVOKED")
    elif defect == "suspended":
        credential_status(vc["id"], "SUSPENDED")
    elif defect == "invalid-signature":
        validation_result(vc["id"], "INVALID")
    elif defect == "indeterminate":
        validation_result(vc["id"], "INDETERMINATE")
    elif defect == "expired-and-invalid-signature":
        vc["validFrom"], vc["validUntil"] = iso(-7200), iso(-3600)
        validation_result(vc["id"], "INVALID")
    elif defect == "mismatch-and-expired":
        s["assetId"] = "other-" + r.uid
        vc["validFrom"], vc["validUntil"] = iso(-7200), iso(-3600)
    else:
        assert defect == "none", f"unknown defect {defect}"
    return vc


# ---------------------------------------------------------------- flows
def details(r, actor="writer"):
    return cm("GET", f"/usageContracts/{r.cn}", actor)


def read(r, actor="writer"):
    return expect(details(r, actor), 200, "read usage contract").json()


def field(obj, dotted):
    for part in dotted.split("."):
        if isinstance(obj, list):
            obj = obj[int(part)] if int(part) < len(obj) else None
        elif isinstance(obj, dict):
            obj = obj.get(part)
        else:
            return None
    return obj


def wait_field(r, name, predicate, seconds=10):
    def check():
        body = read(r)
        return body if predicate(field(body, name)) else None
    body = poll(check, seconds)
    assert body, f"{name} did not reach the expected value in {seconds} s: {read(r)}"
    return body


def search(r):
    return cm("POST", f"/agreements/{r.cn}/search", json=search_body(r))


def create(r, body=None):
    return cm("POST", f"/credentials/agreements/{r.agr}/definitions/{r.definition}/create",
              json=body or create_body(r))


def receive_offer(r, body=None):
    return cm("POST", f"/contractOffers/{r.cn}", json=body or offer_body(r))


def decide(r, decision, actor="writer"):
    return ui("PATCH", f"/contractOffers/{r.cn}/{decision}", actor)


def verify(r, vc, headers=None):
    return cm("PUT", f"/verifications/{r.cn}", json=vc, headers=headers)


def patch_status(r, status):
    return cm("PATCH", f"/agreements/{r.agr}/definitions/{r.definition}/status",
              json={"status": status})


def issue(r, **kw):
    return cm("POST", f"/credentials/agreements/{r.agr}/definitions/{r.definition}/issue", **kw)


def action(r, name, reason="Reason given by the user", actor="writer"):
    body = {"action": name}
    if reason is not None:
        body["reason"] = reason
    return cm("POST", f"/usageContracts/{r.cn}/actions", actor, json=body)


def message_body(r, name, reason="Reason from the counter-party", sender=None, message_id=None):
    body = {"messageId": message_id or str(uuid.uuid4()), "action": name, "occurredAt": iso(),
            "senderId": sender or r.counterparty}
    if reason is not None:
        body["reason"] = reason
    return body


def inbound(r, name, **kw):
    return cm("POST", f"/usageContracts/{r.cn}/lifecycleMessages", json=message_body(r, name, **kw))


def validate(r, by, defect="none", issuer=None):
    vc = defective_credential(r, by, defect, issuer)
    r.extra["vc"] = vc
    return verify(r, vc)


def wait_validation(r, result, seconds=10):
    return wait_field(r, "validation.result", lambda v: v == result, seconds)


def provider_record(state, same=None):
    if state == "terminated-by-check":
        first = provider_record("active")
        r = Record("PROVIDER", consumer=first.consumer, asset=first.asset)
        expect(search(r), 200, "setup: existence check")
        wait_field(r, "establishmentStatus", lambda v: v == "TERMINATED", 5)
        return r
    r = Record("PROVIDER", **(same or {}))
    if state == "initiated":
        expect(search(r), 200, "setup: existence check")
        return r
    expect(create(r), 201, "setup: create offer")
    if state == "created":
        return r
    if state == "terminated-offer":
        expect(patch_status(r, "TERMINATED"), 200, "setup: terminate offer")
        return r
    if state == "validation-failed":
        expect(validate(r, "consumer", "indeterminate"), 200, "setup: submit offer")
        wait_validation(r, "FAILED", 12)
        return r
    expect(validate(r, "consumer"), 200, "setup: submit Consumer-signed offer")
    wait_field(r, "providerSignatureDate", bool, 15)
    if state == "signed":
        return r
    expect(patch_status(r, "FINALIZED"), 200, "setup: Consumer confirmation")
    return advance(r, state)


def consumer_record(state):
    r = Record("CONSUMER")
    expect(receive_offer(r), 200, "setup: receive offer")
    if state == "offered":
        return r
    if state == "rejected":
        expect(decide(r, "REJECTED"), 200, "setup: reject offer")
        return r
    expect(decide(r, "ACCEPTED"), 200, "setup: accept offer")
    if state == "finalizing":
        return r
    expect(validate(r, "provider"), 200, "setup: submit signed usage contract")
    wait_field(r, "establishmentStatus", lambda v: v == "FINALIZED", 15)
    return advance(r, state)


def advance(r, state):
    """From active to a later lifecycle state, on either side."""
    provider = r.side == "PROVIDER"

    def own(name, reason="Setup reason"):
        expect(action(r, name, reason), 200, f"setup: {name}")

    def other(name, reason="Setup reason"):
        expect(inbound(r, name, reason=reason), 200, f"setup: inbound {name}")

    if state == "active":
        return r
    if state == "suspended":
        own("SUSPEND") if provider else other("SUSPEND")
    elif state == "revocation-requested":
        own("REQUEST_REVOCATION")
    elif state == "revocation-pending":
        other("REQUEST_REVOCATION")
    elif state == "revoked":
        other("REQUEST_REVOCATION")
        own("ACCEPT_REVOCATION", None)
    elif state == "reactivation-pending":
        assert provider, "Provider side only"
        own("SUSPEND")
        other("REQUEST_REACTIVATION")
    elif state == "reactivation-requested":
        assert not provider, "Consumer side only"
        other("SUSPEND")
        own("REQUEST_REACTIVATION")
    elif state == "terminated":
        own("TERMINATE") if provider else other("TERMINATE")
    else:
        raise AssertionError(f"unknown state {state}")
    return r


# ---------------------------------------------------------------- operations
# name -> (method, service, path template, body builder, caller)
OPERATIONS = {
    "search": ("POST", "cm", "/agreements/{cn}/search", search_body, "key:connector"),
    "billing-search": ("POST", "cm", "/agreements/search", lambda r: {}, "key:connector"),
    "create": ("POST", "cm", "/credentials/agreements/{agr}/definitions/{def}/create", create_body, "key:connector"),
    "issue": ("POST", "cm", "/credentials/agreements/{agr}/definitions/{def}/issue", create_body, "key:connector"),
    "status": ("PATCH", "cm", "/agreements/{agr}/definitions/{def}/status", lambda r: {"status": "TERMINATED"}, "key:connector"),
    "agreement": ("GET", "cm", "/agreements/{agr}", None, "key:connector"),
    "file": ("GET", "cm", "/agreements/{agr}/file", None, "key:connector"),
    "verification": ("PUT", "cm", "/verifications/{cn}", lambda r: credential(r, "consumer"), "key:connector"),
    "offer-receipt": ("POST", "cm", "/contractOffers/{cn}", offer_body, "key:connector"),
    "cm-accept": ("PATCH", "cm", "/contractOffers/{cn}/accept", None, "key:ui-backend"),
    "cm-reject": ("PATCH", "cm", "/contractOffers/{cn}/reject", None, "key:ui-backend"),
    "message": ("POST", "cm", "/usageContracts/{cn}/lifecycleMessages",
                lambda r: message_body(r, "REQUEST_REVOCATION"), "key:connector"),
    "list": ("GET", "cm", "/usageContracts", None, "writer"),
    "details": ("GET", "cm", "/usageContracts/{cn}", None, "writer"),
    "action": ("POST", "cm", "/usageContracts/{cn}/actions",
               lambda r: {"action": "SUSPEND", "reason": "Because"}, "writer"),
    "statistics": ("GET", "cm", "/reporting/contractStatistics", None, "key:monitoring"),
    "upload": ("POST", "cm", "/contractClauseDocuments", None, "writer"),
    "ui-offer-create": ("POST", "ui", "/contractOffers/{cn}", ui_offer_body, "key:contract-manager"),
    "ui-list": ("GET", "ui", "/contractOffers", None, "writer"),
    "ui-get": ("GET", "ui", "/contractOffers/{cn}", None, "writer"),
    "ui-accept": ("PATCH", "ui", "/contractOffers/{cn}/ACCEPTED", None, "writer"),
    "ui-reject": ("PATCH", "ui", "/contractOffers/{cn}/REJECTED", None, "writer"),
}


def base(service):
    return {"cm": API_URL, "ui": UI_URL}[service]


def fill(text, r):
    if "first_agr" in r.extra:
        text = text.replace("{firstAgr}", r.extra["first_agr"])
        text = text.replace("{firstDef}", r.extra["first_def"])
    for key, value in r.values().items():
        text = text.replace("{" + key + "}", str(value))
    return text


def operation(name, r, actor=None, headers=None, body="default", **kw):
    method, service, path, builder, caller = OPERATIONS[name]
    url = base(service) + fill(path, r)
    actor = actor or caller
    if name == "upload" and body == "default":
        kw.setdefault("files", {"file": ("clause.txt", b"Contract clause text\n", "text/plain")})
    elif body == "default":
        if builder:
            kw["json"] = builder(r)
    elif body is not None:
        kw["data"] = body
    return request(method, url, actor, headers, **kw)


def clone(obj):
    return copy.deepcopy(obj)
