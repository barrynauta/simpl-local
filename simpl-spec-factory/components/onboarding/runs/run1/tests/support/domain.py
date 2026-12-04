"""Domain helpers: reference data, onboarding procedure templates, onboarding
requests and cleanup. All through the published API (and the stubs)."""
import base64
import datetime as dt
import os
import time
import uuid

from . import auth, config, stubs
from .http import Api

FIXTURES = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "fixtures")

MANAGER = "manager1"
NOTARY = "notary1"

V1 = "/v1"
TIER1 = "/tier1/v2"

_reference = {}


def api():
    return Api()


def fixture_bytes(name):
    with open(os.path.join(FIXTURES, name), "rb") as handle:
        return handle.read()


def b64(data: bytes) -> str:
    return base64.b64encode(data).decode()


def iso(when):
    return when.astimezone(dt.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")


def now():
    return dt.datetime.now(dt.timezone.utc)


def wait_until(fn, timeout, interval=1.0):
    """Calls fn until it returns a truthy value; returns the last value."""
    deadline = time.time() + timeout
    value = fn()
    while not value and time.time() < deadline:
        time.sleep(interval)
        value = fn()
    return value


def ok(resp, *codes):
    assert resp.status_code in codes, (
        f"setup call {resp.request.method} {resp.request.url} answered {resp.status_code}: {resp.text[:500]}")
    return resp


# --------------------------------------------------------------------------- reference data

def participant_types():
    if "ptypes" not in _reference:
        resp = ok(api().call("GET", f"{V1}/participantTypes", user=NOTARY), 200)
        _reference["ptypes"] = {p["value"]: p for p in resp.json()}
    return _reference["ptypes"]


def participant_type_id(value):
    return participant_types()[value]["id"]


def mime_types(user=MANAGER):
    items, page = [], 0
    while True:
        resp = ok(api().call("GET", f"{V1}/mimeTypes", user=user, params={"page": page, "size": 100}), 200)
        body = resp.json()
        items.extend(body.get("content") or [])
        meta = body.get("page") or {}
        if page + 1 >= int(meta.get("totalPages") or 1):
            return items
        page += 1


def mime_type_id(value):
    key = "mime:" + value
    if key not in _reference:
        found = [m for m in mime_types() if m.get("value") == value]
        if found:
            _reference[key] = found[0]["id"]
        else:
            resp = ok(api().call("POST", f"{V1}/mimeTypes", user=MANAGER,
                                 json={"value": value, "description": f"{value} (test suite)"}), 201)
            _reference[key] = resp.json()["id"]
    return _reference[key]


def supported_mime_values():
    resp = ok(api().call("GET", f"{V1}/mimeTypes/supported", user=MANAGER), 200)
    return resp.json()


def identity_codes():
    """Codes of the Security Attributes Provider catalogue (E6 stub)."""
    if "codes" not in _reference:
        codes = list(config.IDENTITY_ATTRIBUTE_CODES)
        if not codes:
            data = stubs.get_json("/sap/identityAttributes")
            if isinstance(data, dict):
                data = data.get("content") or data.get("identityAttributes") or data.get("items") or []
            for item in data:
                code = item if isinstance(item, str) else (item.get("code") if isinstance(item, dict) else None)
                if code:
                    codes.append(code)
        assert len(codes) >= 2, ("need at least two identity attribute codes: set IDENTITY_ATTRIBUTE_CODES "
                                 "or let the stub GET /sap/identityAttributes answer them")
        _reference["codes"] = codes
    return _reference["codes"]


def eidas_catalogue():
    if "eidas" not in _reference:
        resp = ok(api().call("GET", f"{V1}/eidasAttributes", user=MANAGER), 200)
        _reference["eidas"] = resp.json()
    return _reference["eidas"]


# --------------------------------------------------------------------------- templates

def list_templates(user=MANAGER):
    return ok(api().call("GET", f"{V1}/onboardingProcedureTemplates", user=user), 200).json()


def template_for(ptype):
    for tpl in list_templates():
        if (tpl.get("participantType") or {}).get("value") == ptype:
            return tpl
    return None


def doc_template(name, mandatory=True, mime="application/pdf", dtype="UPLOAD", description=None, tid=None):
    item = {"name": name, "description": description or f"{name} for the test suite",
            "mandatory": mandatory, "mimeType": {"id": mime_type_id(mime)}, "type": dtype}
    if tid:
        item["id"] = tid
    return item


def template_body(ptype, docs, codes, timeframe=1000, unit="YEAR", instructions=None, description=None):
    body = {
        "participantType": {"id": participant_type_id(ptype)},
        "description": description or f"Template for {ptype} (test suite)",
        "documentTemplates": docs,
        "identityAttributes": [{"code": c} for c in codes],
        "expirationTimeframe": timeframe,
        "expirationTimeframeTimeUnit": unit,
    }
    if instructions is not None:
        body["applicationInstructions"] = instructions
    return body


def rules_of(template_id):
    resp = ok(api().call("GET", f"{V1}/onboardingProcedureTemplates/{template_id}/validationRules",
                         user=MANAGER), 200)
    return (resp.json() or {}).get("content") or []


def clear_rules(template_id):
    """Removes every rule of a template. A rule a leftover request still uses answers 409 on
    DELETE (D5); then the bulk PUT with an empty list removes it (SIMPL-24263/AC2), so one
    failed cleanup does not break every later Background."""
    for rule in rules_of(template_id):
        api().call("DELETE", f"{V1}/onboardingProcedureTemplates/{template_id}/validationRules/{rule['id']}",
                   user=MANAGER)
    leftover = rules_of(template_id)
    if leftover:
        print(f"note: {len(leftover)} rule(s) of template {template_id} still in use; removing them with a bulk PUT")
        api().call("PUT", f"{V1}/onboardingProcedureTemplates/{template_id}/validationRules", user=MANAGER,
                   json={"content": []})
        leftover = rules_of(template_id)
    assert not leftover, f"could not remove the rules of template {template_id}: {leftover}"


def put_template(template_id, body):
    return ok(api().call("PUT", f"{V1}/onboardingProcedureTemplates/{template_id}", user=MANAGER, json=body), 200).json()


def ensure_template(ptype, body):
    """Get-or-create the template of a managed participant type and give it `body`.
    Removes the template's rules first so that its document templates can change."""
    existing = template_for(ptype)
    if existing:
        clear_rules(existing["id"])
        return put_template(existing["id"], body)
    return ok(api().call("POST", f"{V1}/onboardingProcedureTemplates", user=MANAGER, json=body), 201).json()


def get_template(template_id):
    return ok(api().call("GET", f"{V1}/onboardingProcedureTemplates/{template_id}", user=MANAGER), 200).json()


def doc_template_ids(template):
    return {d["name"]: d["id"] for d in (template.get("documentTemplates") or [])}


def free_participant_type(preferred=None):
    """A participant type without a template. Deletes leftover templates of the free
    types (and the requests that block them, see D21)."""
    order = ([preferred] if preferred else []) + [t for t in config.FREE_TYPES if t != preferred]
    for ptype in order:
        tpl = template_for(ptype)
        if not tpl:
            return ptype
        resp = api().call("DELETE", f"{V1}/onboardingProcedureTemplates/{tpl['id']}", user=MANAGER)
        if resp.status_code == 204:
            return ptype
        for req in all_requests(organization=None):
            if (req.get("participantType") or {}).get("value") == ptype:
                remove_request(req["id"], owner=None)
        resp = api().call("DELETE", f"{V1}/onboardingProcedureTemplates/{tpl['id']}", user=MANAGER)
        if resp.status_code == 204:
            return ptype
    raise AssertionError(f"no free participant type among {order}: their templates are still in use")


# --------------------------------------------------------------------------- requests

def org_name(rid, alias):
    return f"{config.ORG_PREFIX}{rid}-{alias}"


def create_request(user, organization, ptype="CONSUMER", contact=None, extra=None, headers=None):
    body = {"organization": organization,
            "contactEmail": contact or f"contact-{uuid.uuid4().hex[:8]}@example.org",
            "participantType": {"value": ptype}}
    if extra:
        body.update(extra)
    return api().call("POST", f"{TIER1}/onboardingRequests", user=user, json=body, headers=headers)


def get_request(request_id, user=NOTARY):
    return api().call("GET", f"{V1}/onboardingRequests/{request_id}", user=user)


def request_body(request_id, user=NOTARY):
    return ok(get_request(request_id, user), 200).json()


def status_of(request_id, user=NOTARY):
    return request_body(request_id, user)["status"]["value"]


def document_id(request, name):
    for doc in request.get("documents") or []:
        tpl = doc.get("documentTemplate") or {}
        if name in (tpl.get("name"), doc.get("description"), tpl.get("description")):
            return doc["id"]
    raise AssertionError(f"request has no document {name!r}: "
                         f"{[(d.get('documentTemplate') or {}).get('name') or d.get('description') for d in request.get('documents') or []]}")


def document(request, name):
    did = document_id(request, name)
    return [d for d in request["documents"] if d["id"] == did][0]


def upload(user, request_id, doc_id, content=None, filename="document.pdf"):
    data = content if content is not None else fixture_bytes("minimal.pdf")
    return api().call("PATCH", f"{V1}/onboardingRequests/{request_id}/documents", user=user,
                      json={"id": doc_id, "filename": filename, "content": b64(data)})


def upload_mandatory(user, request_id):
    req = request_body(request_id, user)
    for doc in req.get("documents") or []:
        if doc.get("mandatory") and not doc.get("hasContent") and doc.get("type", "UPLOAD") != "EIDAS":
            ok(upload(user, request_id, doc["id"]), 200)


def submit(user, request_id):
    return api().call("POST", f"{V1}/onboardingRequests/{request_id}/submit", user=user)


def wait_not_evaluating(request_id, timeout=None):
    def check():
        value = status_of(request_id)
        return value if value != "EVALUATING" else None
    value = wait_until(check, timeout or config.EVALUATION_WAIT_SECONDS, 1.0)
    assert value, f"request {request_id} is still EVALUATING after {timeout or config.EVALUATION_WAIT_SECONDS} s"
    return value


def all_requests(organization=None, user=NOTARY):
    items, page = [], 0
    while True:
        params = {"page": page, "size": 100}
        if organization:
            params["organization"] = organization
        resp = ok(api().call("GET", f"{V1}/onboardingRequests", user=user, params=params), 200)
        body = resp.json()
        items.extend(body.get("content") or [])
        meta = body.get("page") or {}
        if page + 1 >= int(meta.get("totalPages") or 1) or page > 50:
            return items
        page += 1


def remove_request(request_id, owner):
    """Best-effort deletion in any status (D13): the owner deletes open requests,
    the NOTARY deletes decided ones; an open request of an unknown owner is first
    brought to a final status by the NOTARY where the state machine allows it."""
    client = api()
    resp = get_request(request_id)
    if resp.status_code == 404:
        return True
    if resp.status_code != 200:
        return False
    status = resp.json()["status"]["value"]
    if status in ("APPROVED", "REJECTED"):
        return client.call("DELETE", f"{V1}/onboardingRequests/{request_id}", user=NOTARY).status_code in (204, 404)
    if owner:
        try:
            if client.call("DELETE", f"{V1}/onboardingRequests/{request_id}", user=owner).status_code in (204, 404):
                return True
        except auth.TokenError:
            pass
    if status == "EVALUATING":
        wait_until(lambda: status_of(request_id) != "EVALUATING", config.EVALUATION_WAIT_SECONDS)
        status = status_of(request_id)
    if status == "IN_REVIEW":
        client.call("POST", f"{V1}/onboardingRequests/{request_id}/reject", user=NOTARY,
                    json={"rejectionCause": "test suite cleanup"})
        return client.call("DELETE", f"{V1}/onboardingRequests/{request_id}", user=NOTARY).status_code in (204, 404)
    if status == "IN_PROGRESS":
        # Let it expire (D12): the NOTARY may shorten the timeframe in IN_PROGRESS.
        client.call("PATCH", f"{V1}/onboardingRequests/{request_id}", user=NOTARY,
                    json={"expirationTimeframe": 1, "expirationTimeframeTimeUnit": "HOUR"})
    return False


def purge_leftovers():
    """Removes requests left by earlier runs of this suite (organisation prefix)."""
    try:
        for req in all_requests(organization=config.ORG_PREFIX):
            if str(req.get("organization", "")).startswith(config.ORG_PREFIX):
                owner = (req.get("applicant") or {}).get("username")
                remove_request(req["id"], owner)
    except Exception as exc:  # never block the run on housekeeping
        print(f"[purge] skipped: {exc}")
