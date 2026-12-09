"""Domain helpers: reference data, onboarding procedure templates, onboarding requests and
their states. All through the public API (black box). Everything a scenario creates is
registered for clean-up (build profile: the suite cleans up after itself)."""
import base64
import copy
import json
import os
import time

import requests

from . import auth, config, stubs
from . import upstream
from .http import call, expect

MANAGER = "manager1"
NOTARY = "notary1"
FIXTURES = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "fixtures")
FINAL = ("APPROVED", "REJECTED")

_cache = {}


# ---- reference data --------------------------------------------------------------------

def participant_type(ctx, value):
    key = ("pt", value)
    if key not in _cache:
        resp = expect(call(ctx, "GET", "/v1/participantTypes", MANAGER, record=False), 200)
        for pt in resp.json():
            _cache[("pt", pt["value"])] = pt
    if key not in _cache:
        raise AssertionError(f"participant type {value} not served by GET /participantTypes")
    return _cache[key]


def all_mime_types(ctx):
    out, page = [], 0
    while True:
        resp = expect(call(ctx, "GET", "/v1/mimeTypes", MANAGER, params={"page": page, "size": 100},
                           record=False), 200)
        body = resp.json()
        out += body.get("content", [])
        if not body.get("content") or page + 1 >= int(body.get("page", {}).get("totalPages", 1)):
            return out
        page += 1


def mime(ctx, value):
    """Returns the managed MIME type with this value, creating it once if it is missing.
    Shared reference data: never deleted by the suite."""
    key = ("mime", value.lower())
    if key in _cache:
        return _cache[key]
    found = all_mime_types(ctx)
    # exact value first: upstream accepts case variants as separate types (D63 refuses them), and its
    # content check compares case-sensitively, so a variant must never become the suite's reference type
    for m in sorted(found, key=lambda m: m["value"] != value):
        if m["value"].lower() == value.lower():
            _cache[key] = m
            return m
    resp = call(ctx, "POST", "/v1/mimeTypes", MANAGER,
                body={"value": value, "description": f"{value} (test reference data)"}, record=False)
    if resp.status_code == 409:
        _cache.pop(key, None)
        for m in all_mime_types(ctx):
            if m["value"].lower() == value.lower():
                _cache[key] = m
                return m
    expect(resp, 201)
    _cache[key] = resp.json()
    return _cache[key]


def identity_attribute_codes(ctx):
    """Codes of the Security Attributes Provider catalogue, read from its stub (E6)."""
    if "ia" not in _cache and upstream.SAP_IA_URL:
        _cache["ia"] = upstream.identity_attribute_codes()
    if "ia" not in _cache:
        resp = stubs.get_stub("/sap/identityAttributes")
        resp.raise_for_status()
        body = resp.json()
        if isinstance(body, dict):
            body = body.get("content") or body.get("identityAttributes") or body.get("items") or []
        codes = []
        for item in body:
            codes.append(item if isinstance(item, str) else item.get("code"))
        codes = [c for c in codes if c]
        if not codes:
            raise AssertionError("the Security Attributes Provider stub serves no identity attribute codes")
        _cache["ia"] = codes
    return _cache["ia"]


def eidas_attributes(ctx):
    if "eidas" not in _cache:
        resp = expect(call(ctx, "GET", "/v1/eidasAttributes", MANAGER, record=False), 200)
        _cache["eidas"] = resp.json()
    return _cache["eidas"]


def eidas_attribute(ctx, friendly_name, person_type=None):
    for a in eidas_attributes(ctx):
        if a.get("friendlyName") == friendly_name and (person_type is None or a.get("personType") == person_type):
            return a
    # the catalogue may prefix eIDAS names (CurrentFamilyName for FamilyName)
    for a in eidas_attributes(ctx):
        fn = a.get("friendlyName") or ""
        if fn.endswith(friendly_name) and (person_type is None or a.get("personType") == person_type):
            return a
    raise AssertionError(f"no eIDAS attribute with friendlyName {friendly_name}")


def fixture_bytes(mime_value):
    name = {"application/pdf": "sample.pdf", "image/png": "sample.png", "image/jpeg": "sample.jpg",
            "application/json": "sample.json"}.get(mime_value, "sample.txt")
    with open(os.path.join(FIXTURES, name), "rb") as fh:
        return fh.read()


def b64(data):
    return base64.b64encode(data).decode()


# ---- templates -------------------------------------------------------------------------

DEFAULT_SPEC = {
    "documents": [{"name": "Statutes", "mandatory": True, "mime": "application/pdf", "type": "UPLOAD"}],
    "identityAttributes": 1,
    "timeframe": [10, "YEAR"],
}


def list_templates(ctx):
    resp = expect(call(ctx, "GET", "/v1/onboardingProcedureTemplates", MANAGER, record=False), 200)
    body = resp.json()
    return body if isinstance(body, list) else body.get("content", [])


def find_template(ctx, pt_value):
    for t in list_templates(ctx):
        if (t.get("participantType") or {}).get("value") == pt_value:
            return t
    return None


def all_requests(ctx):
    out, page = [], 0
    while True:
        resp = expect(call(ctx, "GET", "/v1/onboardingRequests", NOTARY,
                           params={"page": page, "size": 100}, record=False), 200)
        body = resp.json()
        out += body.get("content", [])
        total_pages = int((body.get("page") or {}).get("totalPages", 1))
        if not body.get("content") or page + 1 >= total_pages:
            return out
        page += 1


def wait_not_evaluating(ctx, req_id, timeout=None):
    deadline = time.time() + (timeout or config.EVALUATION_WAIT_SECONDS)
    while True:
        resp = call(ctx, "GET", f"/v1/onboardingRequests/{req_id}", NOTARY, record=False)
        if resp.status_code != 200:
            return None
        status = resp.json()["status"]["value"]
        if status != "EVALUATING" or time.time() > deadline:
            return resp.json()
        time.sleep(1)


def delete_request(ctx, req_id):
    """Deletes a request whatever its status: the NOTARY for final ones, the owner otherwise."""
    current = wait_not_evaluating(ctx, req_id)
    if current is None:
        return
    status = current["status"]["value"]
    if status in FINAL:
        call(ctx, "DELETE", f"/v1/onboardingRequests/{req_id}", NOTARY, record=False)
        return
    owner = (current.get("applicant") or {}).get("username")
    if owner:
        try:
            call(ctx, "DELETE", f"/v1/onboardingRequests/{req_id}", owner, record=False)
            return
        except AssertionError:
            pass
    # owner unknown or cannot log in: reject it as NOTARY, then delete
    if status == "IN_REVIEW":
        call(ctx, "POST", f"/v1/onboardingRequests/{req_id}/reject", NOTARY,
             body={"rejectionCause": "test clean-up"}, record=False)
        call(ctx, "DELETE", f"/v1/onboardingRequests/{req_id}", NOTARY, record=False)


def purge_participant_type(ctx, pt_value):
    """Removes the template of this participant type, with the requests that still reference
    it, so a scenario can set up its own template (at most one per type, D21)."""
    t = find_template(ctx, pt_value)
    if not t:
        return
    resp = call(ctx, "DELETE", f"/v1/onboardingProcedureTemplates/{t['id']}", MANAGER, record=False)
    if resp.status_code in (204, 404):
        return
    for r in all_requests(ctx):
        if (r.get("participantType") or {}).get("value") == pt_value:
            delete_request(ctx, r["id"])
    resp = call(ctx, "DELETE", f"/v1/onboardingProcedureTemplates/{t['id']}", MANAGER, record=False)
    if resp.status_code == 409 and upstream.active:
        upstream.delete_template(t["id"])
        return
    expect(resp, 204, 404)


def document_template_body(ctx, d):
    body = {
        "name": d["name"],
        "description": d.get("description", f"{d['name']} document"),
        "mandatory": d.get("mandatory", True),
        "mimeType": {"id": mime(ctx, d.get("mime", "application/pdf"))["id"]},
    }
    if d.get("type"):
        body["type"] = d["type"]
    if d.get("id"):
        body["id"] = d["id"]
    return body


def template_body(ctx, pt_value, spec):
    spec = {**DEFAULT_SPEC, **(spec or {})}
    ia = spec["identityAttributes"]
    if isinstance(ia, int):
        ia = identity_attribute_codes(ctx)[:ia]
    body = {
        "participantType": {"id": participant_type(ctx, pt_value)["id"]},
        "description": spec.get("description", f"Template for {pt_value}"),
        "documentTemplates": [document_template_body(ctx, d) for d in spec["documents"]],
        "identityAttributes": [{"code": c} for c in ia],
        "expirationTimeframe": spec["timeframe"][0],
        "expirationTimeframeTimeUnit": spec["timeframe"][1],
    }
    if spec.get("instructions") is not None:
        body["applicationInstructions"] = spec["instructions"]
    return body


def save_template(ctx, name, tmpl):
    ctx.vars[name] = tmpl
    ctx.vars[name + "_doc"] = {d["name"]: d for d in tmpl.get("documentTemplates", [])}
    ctx.current_template = name


def create_template(ctx, name, pt_value, spec=None, base=None):
    purge_participant_type(ctx, pt_value)
    body = template_body(ctx, pt_value, spec)
    resp = expect(call(ctx, "POST", "/v1/onboardingProcedureTemplates", MANAGER, body=body,
                       record=False, base=base), 201)
    tmpl = resp.json()
    ctx.cleanup_templates.append(tmpl["id"])
    save_template(ctx, name, tmpl)
    return tmpl


def refresh_template(ctx, name):
    tid = ctx.vars[name]["id"]
    resp = expect(call(ctx, "GET", f"/v1/onboardingProcedureTemplates/{tid}", MANAGER, record=False), 200)
    save_template(ctx, name, resp.json())
    return resp.json()


def iso(offset_seconds=0):
    return time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime(time.time() + offset_seconds))


def rule_body(ctx, tmpl_name, r):
    """Builds a rule body from a short spec:
    {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "required": true, "forApproval": false}
    content check: "uri": "<path under the validation stub>"; eIDAS: "attribute", "personType",
    "condition", "value"; composite: "strategy", "rules": [...]."""
    rtype = r["type"]
    body = {
        "ruleType": rtype,
        "name": r.get("name", f"{rtype.lower()} {ctx.rid} {len(ctx.vars)}"),
        "description": r.get("description", f"{rtype} rule"),
        "validSince": r.get("validSince", iso(-3600)),
        "active": r.get("active", True),
        "forApproval": r.get("forApproval", False),
        "required": r.get("required", True),
    }
    if r.get("validTo"):
        body["validTo"] = r["validTo"]
    if r.get("document"):
        body["documentTemplate"] = {"id": ctx.vars[tmpl_name + "_doc"][r["document"]]["id"]}
    if rtype == "DOCUMENT_CONTENT_CHECK":
        body["validationUri"] = r.get("validationUri") or f"{config.VALIDATION_BASE}/{ctx.rid}/{r.get('uri', 'check')}"
    if rtype == "EIDAS":
        attr = eidas_attribute(ctx, r.get("attribute", "FamilyName"), r.get("personType"))
        body["eidasAttribute"] = {"id": attr["id"]}
        body["eidasPersonType"] = r.get("personType", attr.get("personType", "NATURAL_PERSON"))
        body["eidasAttributeCondition"] = r.get("condition", "IS_PRESENT")
        if r.get("value") is not None:
            body["eidasAttributeValue"] = r["value"]
    if rtype == "COMPOSITE":
        body["strategy"] = r.get("strategy", "ALL")
        body["rules"] = [rule_body(ctx, tmpl_name, c) for c in r["rules"]]
    return body


def add_rule(ctx, tmpl_name, spec, save_as=None):
    tid = ctx.vars[tmpl_name]["id"]
    body = rule_body(ctx, tmpl_name, spec)
    resp = expect(call(ctx, "POST", f"/v1/onboardingProcedureTemplates/{tid}/validationRules", MANAGER,
                       body=body, record=False), 201)
    if save_as:
        ctx.vars[save_as] = resp.json()
    return resp.json()


def stub_validation(ctx, uri_suffix, outcome="SUCCESS", status=200, delay_ms=None, fault=None, body=None):
    path = f"/validation/{ctx.rid}/{uri_suffix}"
    if body is None:
        body = {"outcome": outcome, "remarks": [] if outcome == "SUCCESS" else
                [{"code": "TEST", "message": f"rule {outcome.lower()} by the test stub"}]}
    return stubs.stub_json(ctx, "POST", path, status, body=body, delay_ms=delay_ms, fault=fault)


# ---- requests --------------------------------------------------------------------------

def org_name(ctx, label):
    return f"Org {ctx.rid} {label}"


def create_request(ctx, user, name, pt_value=None, organization=None, contact=None, base=None):
    if pt_value is None:
        tmpl = ctx.vars.get(getattr(ctx, "current_template", None) or "", None)
        if not tmpl:
            tmpl = create_template(ctx, "T", "CONSUMER")
        pt_value = tmpl["participantType"]["value"]
    body = {"organization": organization or org_name(ctx, name),
            "contactEmail": contact or f"contact-{ctx.rid}@example.org",
            "participantType": {"value": pt_value}}
    if upstream.active:   # set-up only: upstream reads the participant type id, not the value (contract leaves the body open)
        body["participantType"]["id"] = participant_type(ctx, pt_value)["id"]
    resp = expect(call(ctx, "POST", "/tier1/v2/onboardingRequests", user, body=body, record=False,
                       base=base), 201)
    req = resp.json()
    ctx.cleanup_requests.append(req["id"])
    ctx.vars[name] = req
    ctx.owner[name] = user
    return req


def get_request(ctx, name, user=NOTARY):
    rid = ctx.vars[name]["id"]
    resp = expect(call(ctx, "GET", f"/v1/onboardingRequests/{rid}", user, record=False), 200)
    ctx.vars[name] = resp.json()
    return resp.json()


def find_document(req, doc_name):
    for d in req.get("documents", []):
        dt = d.get("documentTemplate") or {}
        if dt.get("name") == doc_name or d.get("description") == doc_name or d.get("id") == doc_name:
            return d
    raise AssertionError(f"request has no document '{doc_name}': "
                         f"{[(d.get('documentTemplate') or {}).get('name') or d.get('description') for d in req.get('documents', [])]}")


def upload(ctx, user, name, doc_name, data=None, filename=None, record=False):
    req = get_request(ctx, name)
    doc = find_document(req, doc_name)
    mime_value = ((doc.get("mimeType") or (doc.get("documentTemplate") or {}).get("mimeType") or {})
                  .get("value") or "application/pdf")
    data = data if data is not None else fixture_bytes(mime_value)
    body = {"id": doc["id"], "filename": filename or f"{doc_name}-{ctx.rid}.{mime_value.split('/')[-1]}",
            "content": b64(data)}
    return call(ctx, "PATCH", f"/v1/onboardingRequests/{req['id']}/documents", user, body=body, record=record)


def upload_all_mandatory(ctx, user, name):
    req = get_request(ctx, name)
    for d in req.get("documents", []):
        if d.get("mandatory") and not d.get("hasContent") and d.get("type", "UPLOAD") != "EIDAS":
            expect(upload(ctx, user, name, (d.get("documentTemplate") or {}).get("name") or d["id"]), 200)


def submit(ctx, user, name, record=False):
    return call(ctx, "POST", f"/v1/onboardingRequests/{ctx.vars[name]['id']}/submit", user, record=record)


def bring_to(ctx, user, name, status):
    """Creates (if needed) and moves the request to IN_PROGRESS, IN_REVIEW, APPROVED or REJECTED
    on a template without rules (submit goes straight to IN_REVIEW, D7)."""
    if name not in ctx.vars:
        create_request(ctx, user, name)
    if status == "IN_PROGRESS":
        return get_request(ctx, name)
    upload_all_mandatory(ctx, user, name)
    expect(submit(ctx, user, name), 200)
    req = wait_not_evaluating(ctx, ctx.vars[name]["id"])
    if status == "IN_REVIEW":
        assert req["status"]["value"] == "IN_REVIEW", f"expected IN_REVIEW after submit, got {req['status']}"
        return get_request(ctx, name)
    rid = ctx.vars[name]["id"]
    if status == "APPROVED":
        expect(call(ctx, "POST", f"/v1/onboardingRequests/{rid}/approve", NOTARY, record=False), 200)
    elif status == "REJECTED":
        expect(call(ctx, "POST", f"/v1/onboardingRequests/{rid}/reject", NOTARY,
                    body={"rejectionCause": f"Rejected by test {ctx.rid}"}, record=False), 200)
    else:
        raise AssertionError(f"cannot bring a request to {status} this way")
    return get_request(ctx, name)


def wait_status(ctx, name, status, timeout=None):
    deadline = time.time() + (timeout or config.EVALUATION_WAIT_SECONDS)
    last = None
    while time.time() < deadline:
        last = get_request(ctx, name)
        if last["status"]["value"] == status:
            return last
        time.sleep(1)
    raise AssertionError(f"request {name} did not reach {status}; last status "
                         f"{last and last['status']['value']}")


# ---- clean-up --------------------------------------------------------------------------

def cleanup(ctx):
    for rid in reversed(ctx.cleanup_requests):
        try:
            delete_request(ctx, rid)
        except Exception:  # noqa: BLE001 - clean-up never fails a scenario
            pass
    for rid in reversed(ctx.cleanup_requests):
        if upstream.active:
            try:
                upstream.delete_request(rid)
            except Exception:  # noqa: BLE001
                pass
    for tid in reversed(ctx.cleanup_templates):
        try:
            if upstream.active:
                upstream.delete_template(tid)
                continue
            call(ctx, "DELETE", f"/v1/onboardingProcedureTemplates/{tid}", MANAGER, record=False)
        except Exception:  # noqa: BLE001
            pass
    for mid in reversed(ctx.cleanup_mime_types):
        try:
            call(ctx, "DELETE", f"/v1/mimeTypes/{mid}", MANAGER, record=False)
        except Exception:  # noqa: BLE001
            pass
    for mid in ctx.cleanup_mappings:
        stubs.remove_mapping(mid)
    for user in ctx.cleanup_users:
        auth.delete_user(user)
        auth.forget(user)
