"""Domain helpers: participant types, MIME types, onboarding procedure templates,
validation rules and onboarding requests, built only on the public API.

Only four participant types exist (D33) and each has at most one template (D21),
so the suite shares one template per type and reconfigures it at the start of a
scenario. Rules are snapshotted into a request when it is created (D8), so a
scenario configures the template first and creates its requests right after."""
import base64
import datetime
import os
import time

from . import config
from .client import call, TOKENS

MANAGER = "manager1"
NOTARY = "notary1"

FIXTURES = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "fixtures")

# Fixed document template names per template, so document templates never pile up
# across runs (a document template that a rule uses cannot be removed, D21).
FIXED_DOCS = {
    "Document A": ("application/pdf", "UPLOAD"),
    "Document B": ("image/png", "UPLOAD"),
    "Document C": ("application/pdf", "UPLOAD"),
    "eIDAS Document": ("application/json", "EIDAS"),
}

_cache = {}


def fixture_bytes(name):
    with open(os.path.join(FIXTURES, name), "rb") as fh:
        return fh.read()


def sample_for_mime(mime):
    if mime == "image/png":
        return fixture_bytes("sample.png"), "sample.png"
    if mime == "image/jpeg":
        return fixture_bytes("sample.jpg"), "sample.jpg"
    return fixture_bytes("sample.pdf"), "sample.pdf"


def b64(data):
    return base64.b64encode(data).decode("ascii")


def iso(dt):
    return dt.astimezone(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")


def now_utc():
    return datetime.datetime.now(datetime.timezone.utc)


def parse_ts(value):
    return datetime.datetime.fromisoformat(value.replace("Z", "+00:00"))


B58 = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"


def base58btc(data):
    n = int.from_bytes(data, "big")
    out = ""
    while n > 0:
        n, r = divmod(n, 58)
        out = B58[r] + out
    pad = len(data) - len(data.lstrip(b"\0"))
    return "1" * pad + out


def credential_id(length=48):
    """A base58btc string that decodes to `length` bytes (D18: 48 = SHA-384)."""
    data = os.urandom(length)
    while data[0] == 0:
        data = os.urandom(length)
    return base58btc(data)


def expect(resp, *codes):
    if resp.status not in codes:
        raise AssertionError("expected %s, got %r" % (codes, resp))
    return resp


# ---------------------------------------------------------------- reference data

def participant_type(value):
    if "ptypes" not in _cache:
        resp = expect(call("GET", "/v1/participantTypes", user=MANAGER), 200)
        _cache["ptypes"] = {p["value"]: p for p in resp.json}
    return _cache["ptypes"][value]


def ensure_mime(value, user=MANAGER):
    """Id of the managed MIME type `value`; created when missing (D11, D63)."""
    key = "mime:" + value.lower()
    if key in _cache:
        return _cache[key]
    page = 0
    while True:
        resp = expect(call("GET", "/v1/mimeTypes", user=user, params={"page": page, "size": 100}), 200)
        for item in resp.json.get("content", []):
            if str(item.get("value", "")).lower() == value.lower():
                _cache[key] = item["id"]
                return item["id"]
        meta = resp.json.get("page") or {}
        if page + 1 >= int(meta.get("totalPages") or 0):
            break
        page += 1
    resp = expect(call("POST", "/v1/mimeTypes", user=MANAGER,
                       body={"value": value, "description": "Test MIME type " + value}), 201)
    _cache[key] = resp.json["id"]
    return resp.json["id"]


def sap_code(index=0):
    from .stubs import sap_codes
    if "sap" not in _cache:
        _cache["sap"] = sap_codes()
    codes = _cache["sap"]
    # E6: scenarios that replace one code by another need at least two distinct codes.
    if index >= len(codes):
        raise AssertionError("the Security Attributes Provider stub catalogue holds %d codes; the scenario needs "
                             "code number %d (E6)" % (len(codes), index + 1))
    return codes[index]


# ---------------------------------------------------------------- templates

def find_template(ptype, base=None):
    resp = expect(call("GET", "/v1/onboardingProcedureTemplates", user=MANAGER, base=base), 200)
    for tpl in resp.json or []:
        if (tpl.get("participantType") or {}).get("value") == ptype:
            return tpl
    return None


def get_template(template_id):
    return expect(call("GET", "/v1/onboardingProcedureTemplates/" + template_id, user=MANAGER), 200).json


def doc_template_body(name, mandatory, mime=None, dtype=None, existing=None, description=None):
    if existing:
        body = {
            "id": existing["id"],
            "name": existing["name"],
            "description": existing.get("description") or "Description of " + existing["name"],
            "mandatory": mandatory,
            "mimeType": {"id": (existing.get("mimeType") or {}).get("id")},
            "type": existing.get("type") or "UPLOAD",
        }
        return body
    mime, dtype2 = (mime, dtype) if mime else FIXED_DOCS.get(name, ("application/pdf", "UPLOAD"))
    return {
        "name": name,
        "description": description or "Description of " + name,
        "mandatory": mandatory,
        "mimeType": {"id": ensure_mime(mime)},
        "type": dtype or dtype2,
    }


def template_body(ptype, doc_bodies, codes, timeframe=1000, unit="DAY", instructions=""):
    body = {
        "participantType": {"id": participant_type(ptype)["id"]},
        "documentTemplates": doc_bodies,
        "identityAttributes": [{"code": c} for c in codes],
        "expirationTimeframe": timeframe,
        "expirationTimeframeTimeUnit": unit,
    }
    if instructions is not None:
        body["applicationInstructions"] = instructions
    return body


def configure_template(ptype, docs, codes=None, timeframe=1000, unit="DAY", instructions=""):
    """Make the template of `ptype` ask for `docs` ({name: mandatory}); every other
    document template it already has stays, with mandatory false. Returns the template."""
    if codes is None:
        codes = [sap_code(0)]
    existing = find_template(ptype)
    doc_bodies = []
    seen = set()
    if existing:
        full = get_template(existing["id"])
        for doc in full.get("documentTemplates") or []:
            seen.add(doc["name"])
            doc_bodies.append(doc_template_body(doc["name"], bool(docs.get(doc["name"], False)), existing=doc))
    for name, mandatory in docs.items():
        if name not in seen:
            doc_bodies.append(doc_template_body(name, mandatory))
    body = template_body(ptype, doc_bodies, codes, timeframe, unit, instructions)
    if existing:
        resp = call("PUT", "/v1/onboardingProcedureTemplates/" + existing["id"], user=MANAGER, body=body)
        expect(resp, 200)
        return get_template(existing["id"])
    resp = expect(call("POST", "/v1/onboardingProcedureTemplates", user=MANAGER, body=body), 201)
    return get_template(resp.json["id"])


def template_doc_id(template, name):
    for doc in template.get("documentTemplates") or []:
        if doc.get("name") == name:
            return doc["id"]
    raise AssertionError("the template has no document template %r" % name)


def delete_template_if_present(ptype):
    tpl = find_template(ptype)
    if tpl:
        call("DELETE", "/v1/onboardingProcedureTemplates/" + tpl["id"], user=MANAGER)
    return tpl


# ---------------------------------------------------------------- rules

READ_ONLY = ("used", "creationTimestamp", "updateTimestamp")


def clean_rule(rule):
    out = {k: v for k, v in rule.items() if k not in READ_ONLY and v is not None}
    if isinstance(out.get("documentTemplate"), dict):
        out["documentTemplate"] = {"id": out["documentTemplate"].get("id")}
    if isinstance(out.get("eidasAttribute"), dict):
        out["eidasAttribute"] = {"id": out["eidasAttribute"].get("id")}
    if isinstance(out.get("rules"), list):
        out["rules"] = [clean_rule(r) for r in out["rules"]]
    return out


def list_rules(template_id):
    resp = expect(call("GET", "/v1/onboardingProcedureTemplates/%s/validationRules" % template_id, user=MANAGER), 200)
    return (resp.json or {}).get("content") or []


def deactivate_rules(template_id):
    """No rule of the template is snapshotted into new requests after this.
    Unused rules are deleted; used ones (D52, D5: 409) are set inactive."""
    for rule in list_rules(template_id):
        if not rule.get("active"):
            continue
        path = "/v1/onboardingProcedureTemplates/%s/validationRules/%s" % (template_id, rule["id"])
        resp = call("DELETE", path, user=MANAGER)
        if resp.status == 204:
            continue
        body = clean_rule(rule)
        body["active"] = False
        expect(call("PUT", path, user=MANAGER, body=body), 200)


def rule_body(kind, name, doc_id=None, required=True, for_approval=False, active=True,
              uri=None, children=None, strategy="ALL", eidas=None, valid_since=None, valid_to=None):
    body = {
        "ruleType": kind,
        "name": name,
        "description": "Rule " + name,
        "validSince": valid_since or iso(now_utc() - datetime.timedelta(days=1)),
        "active": active,
        "required": required,
        "forApproval": for_approval,
    }
    if valid_to:
        body["validTo"] = valid_to
    if doc_id:
        body["documentTemplate"] = {"id": doc_id}
    if kind == "DOCUMENT_CONTENT_CHECK":
        body["validationUri"] = uri
    if kind == "COMPOSITE":
        body["strategy"] = strategy
        body["rules"] = children or []
    if kind == "EIDAS":
        body.update(eidas or {})
    return body


def child_body(kind, name, doc_id=None, uri=None, children=None, strategy="ALL"):
    body = {"ruleType": kind, "name": name, "description": "Child " + name,
            "validSince": iso(now_utc() - datetime.timedelta(days=1))}
    if doc_id:
        body["documentTemplate"] = {"id": doc_id}
    if kind == "DOCUMENT_CONTENT_CHECK":
        body["validationUri"] = uri
    if kind == "COMPOSITE":
        body["strategy"] = strategy
        body["rules"] = children or []
    return body


def create_rule(template_id, body, expected=201, user=MANAGER, base=None):
    resp = call("POST", "/v1/onboardingProcedureTemplates/%s/validationRules" % template_id,
                user=user, body=body, base=base)
    if expected:
        expect(resp, expected)
    return resp


# ---------------------------------------------------------------- requests

def create_request(user, ptype, org, contact=None, expected=201):
    body = {"organization": org, "contactEmail": contact or "contact@example.org",
            "participantType": {"value": ptype}}
    resp = call("POST", "/tier1/v2/onboardingRequests", user=user, body=body)
    if expected:
        expect(resp, expected)
    if resp.status == 201:
        # D14: a caller without APPLICANT gets the role; take a new token next time.
        TOKENS.forget(user)
    return resp


def get_request(request_id, user=NOTARY):
    return call("GET", "/v1/onboardingRequests/" + request_id, user=user)


def request_json(request_id):
    return expect(get_request(request_id), 200).json


def find_doc(req, name):
    for doc in req.get("documents") or []:
        tpl = doc.get("documentTemplate") or {}
        if name in (tpl.get("name"), tpl.get("description"), doc.get("description"), doc.get("filename")):
            return doc
    raise AssertionError("the request has no document %r: %s" % (
        name, [((d.get("documentTemplate") or {}).get("name"), (d.get("documentTemplate") or {}).get("description"))
               for d in req.get("documents") or []]))


def upload(user, request_id, doc_id, data, filename):
    return call("PATCH", "/v1/onboardingRequests/%s/documents" % request_id, user=user,
                body={"id": doc_id, "filename": filename, "content": b64(data)})


def fill_mandatory(user, request_id):
    req = request_json(request_id)
    for doc in req.get("documents") or []:
        if doc.get("mandatory") and not doc.get("hasContent") and doc.get("type") != "EIDAS":
            mime = (doc.get("mimeType") or (doc.get("documentTemplate") or {}).get("mimeType") or {}).get("value")
            data, fname = sample_for_mime(mime)
            expect(upload(user, request_id, doc["id"], data, fname), 200)


def submit(user, request_id):
    return call("POST", "/v1/onboardingRequests/%s/submit" % request_id, user=user)


def status_of(request_id):
    resp = get_request(request_id)
    if resp.status != 200:
        return None
    return (resp.json.get("status") or {}).get("value")


def wait_status(request_id, wanted, timeout=None):
    wanted = set([wanted] if isinstance(wanted, str) else wanted)
    deadline = time.time() + (timeout or config.ASYNC_TIMEOUT)
    last = None
    while time.time() < deadline:
        last = status_of(request_id)
        if last in wanted:
            return last
        time.sleep(1)
    raise AssertionError("request %s did not reach %s in time; last status %s" % (request_id, wanted, last))


def wait_not_status(request_id, status, timeout=None):
    deadline = time.time() + (timeout or config.ASYNC_TIMEOUT)
    last = status
    while time.time() < deadline:
        last = status_of(request_id)
        if last != status:
            return last
        time.sleep(1)
    raise AssertionError("request %s stayed %s" % (request_id, status))


def approve(request_id, user=NOTARY):
    return call("POST", "/v1/onboardingRequests/%s/approve" % request_id, user=user)


def reject(request_id, cause, user=NOTARY):
    return call("POST", "/v1/onboardingRequests/%s/reject" % request_id, user=user,
                body={"rejectionCause": cause})


def request_revision(request_id, user=NOTARY):
    return call("POST", "/v1/onboardingRequests/%s/requestRevision" % request_id, user=user)


def delete_request_any(request_id, owner):
    """Cleanup: the owner deletes an open request, the NOTARY a final one (D13)."""
    resp = get_request(request_id)
    if resp.status != 200:
        return
    status = (resp.json.get("status") or {}).get("value")
    if status in ("APPROVED", "REJECTED"):
        call("DELETE", "/v1/onboardingRequests/" + request_id, user=NOTARY)
    else:
        try:
            call("DELETE", "/v1/onboardingRequests/" + request_id, user=owner)
        except AssertionError:
            pass


def own_requests(user):
    out = []
    page = 0
    while True:
        resp = call("GET", "/v1/onboardingRequests", user=user, params={"page": page, "size": 100})
        if resp.status != 200:
            return out
        out.extend(resp.json.get("content") or [])
        meta = resp.json.get("page") or {}
        if page + 1 >= int(meta.get("totalPages") or 0):
            return out
        page += 1
