"""Domain set-up through the public API only (black box): participant types, MIME types, onboarding
procedure templates, validation rules, onboarding requests and their documents.

Store isolation: there is at most one template per participant type (D21), so a scenario that needs a
template with a known content takes a *fresh* one: it deletes the requests of that participant type (as
their owner, or as the NOTARY when final), deletes the template and creates it again. Every name the
scenario creates carries its run id (context.rid).
"""
import base64
import copy
import json
import os
import time

from . import config, stubs
from .http import call
from .resolve import now_iso

HERE = os.path.dirname(os.path.abspath(__file__))
DOCS = os.path.join(HERE, "..", "..", "fixtures", "documents")
FINAL = ("APPROVED", "REJECTED")
PARTICIPANT_TYPES = ("CONSUMER", "DATA_PROVIDER", "INFRASTRUCTURE_PROVIDER", "APPLICATION_PROVIDER")

_cache = {"ptypes": None, "mimes": {}, "eidas": None}

MIME_FIXTURE = {"application/pdf": "sample.pdf", "image/png": "sample.png", "image/jpeg": "sample.jpg",
                "application/json": "sample.json", "text/plain": "sample.txt"}


def ok(resp, *codes):
    if resp.status not in codes:
        raise AssertionError(f"set-up call failed, expected {codes}: {resp!r}")
    return resp


# ---------------------------------------------------------------- documents (fixture content)

def fixture_bytes(name):
    """Content of a document fixture. Names: pdf, png, jpeg, json, text (files that match their type),
    'empty' (0 bytes), 'oversized' (10 MiB + 1 byte, a PDF header), 'png-as-pdf' etc. by file name."""
    aliases = {"pdf": "sample.pdf", "png": "sample.png", "jpeg": "sample.jpg", "jpg": "sample.jpg",
               "json": "sample.json", "text": "sample.txt", "txt": "sample.txt"}
    if name == "empty":
        return b""
    if name in ("oversized", "too large"):
        return b"%PDF-1.4\n" + b"0" * (10 * 1024 * 1024 + 1 - 9)
    if name in ("10 MiB", "max size"):
        return b"%PDF-1.4\n" + b"0" * (10 * 1024 * 1024 - 9)
    fname = aliases.get(name, name)
    with open(os.path.join(DOCS, fname), "rb") as fh:
        return fh.read()


def fixture_for_mime(mime_value):
    return fixture_bytes(MIME_FIXTURE.get((mime_value or "").lower(), "sample.pdf"))


def filename_for_mime(mime_value):
    return MIME_FIXTURE.get((mime_value or "").lower(), "sample.pdf")


def b64(data):
    return base64.b64encode(data).decode("ascii")


# ---------------------------------------------------------------- reference data

def participant_types(context):
    if not _cache["ptypes"]:
        resp = ok(call("manager1", "GET", "/v1/participantTypes"), 200)
        _cache["ptypes"] = {p["value"]: p for p in resp.json}
    return _cache["ptypes"]


def participant_type_id(context, value):
    return participant_types(context)[value]["id"]


def all_mimes():
    out, page = [], 0
    while True:
        resp = ok(call("manager1", "GET", "/v1/mimeTypes", params={"page": page, "size": 100}), 200)
        content = (resp.json or {}).get("content") or []
        out.extend(content)
        total_pages = ((resp.json or {}).get("page") or {}).get("totalPages")
        page += 1
        if not content or (total_pages is not None and page >= total_pages) or page > 50:
            return out


def find_mime(value):
    for m in all_mimes():
        if m.get("value") == value:
            return m
    return None


def ensure_mime(context, value):
    hit = _cache["mimes"].get(value)
    if hit:
        return hit
    found = find_mime(value)
    if not found:
        resp = ok(call("manager1", "POST", "/v1/mimeTypes",
                       body={"value": value, "description": f"{value} (onboarding tests)"}), 201, 409)
        found = resp.json if resp.status == 201 else find_mime(value)
    _cache["mimes"][value] = found
    return found


def supported_mimes(search=""):
    resp = ok(call("manager1", "GET", "/v1/mimeTypes/supported", params={"search": search} if search else None), 200)
    return resp.json or []


def free_supported_mime():
    """A supported MIME value that no stored MIME type uses yet (for create and delete scenarios)."""
    used = {m.get("value") for m in all_mimes()}
    for candidate in ("application/xml", "text/csv", "image/gif", "image/tiff", "application/zip",
                      "text/html", "image/bmp", "application/rtf", "audio/mpeg", "video/mp4"):
        if candidate not in used and candidate in supported_mimes(candidate.split("/")[1]):
            return candidate
    for candidate in supported_mimes(""):
        if candidate not in used:
            return candidate
    raise AssertionError("no supported MIME value is free")


def eidas_catalogue(context, user="manager1"):
    if not _cache["eidas"]:
        resp = ok(call(user, "GET", "/v1/eidasAttributes"), 200)
        _cache["eidas"] = resp.json
    return _cache["eidas"]


def eidas_attribute(context, key):
    for a in eidas_catalogue(context):
        if key in (a.get("friendlyName"), a.get("uri"), a.get("humanReadableName"), a.get("id")):
            return a
    raise AssertionError(f"eIDAS attribute {key} not in the catalogue")


# ---------------------------------------------------------------- templates

def list_templates():
    return ok(call("manager1", "GET", "/v1/onboardingProcedureTemplates"), 200).json or []


def get_template_by_type(context, ptype):
    for t in list_templates():
        if (t.get("participantType") or {}).get("value") == ptype:
            return t
    return None


def template_id(context, ptype):
    t = get_template_by_type(context, ptype)
    if not t:
        raise AssertionError(f"no template for {ptype}")
    return t["id"]


def doc_template_id(template, name):
    for d in (template or {}).get("documentTemplates") or []:
        if d.get("name") == name:
            return d["id"]
    raise AssertionError(f"document template {name} not in template {template and template.get('id')}")


def standard_template_body(context, ptype):
    pdf = ensure_mime(context, "application/pdf")
    return {
        "participantType": {"id": participant_type_id(context, ptype)},
        "description": f"Template {ptype} {context.rid}",
        "documentTemplates": [
            {"name": "Statutes", "description": "Company statutes", "mandatory": True,
             "mimeType": {"id": pdf["id"]}, "type": "UPLOAD"},
            {"name": "Annex", "description": "Optional annex", "mandatory": False,
             "mimeType": {"id": pdf["id"]}, "type": "UPLOAD"},
        ],
        "identityAttributes": [{"code": stubs.IDENTITY_ATTRIBUTE_CODES[0]}],
        "expirationTimeframe": 10,
        "expirationTimeframeTimeUnit": "DAY",
        "applicationInstructions": f"Upload the statutes of the organisation ({context.rid}).",
    }


def _expand_doc_templates(context, docs):
    out = []
    for d in docs:
        d = copy.deepcopy(d)
        mt = d.get("mimeType")
        if isinstance(mt, str):
            d["mimeType"] = {"id": ensure_mime(context, mt)["id"]}
        out.append(d)
    return out


def template_body(context, ptype, overrides=None):
    body = standard_template_body(context, ptype)
    overrides = copy.deepcopy(overrides or {})
    add = overrides.pop("addDocumentTemplates", None)
    for key, value in overrides.items():
        body[key] = value
    if add:
        body["documentTemplates"] = body["documentTemplates"] + add
    body["documentTemplates"] = _expand_doc_templates(context, body.get("documentTemplates") or [])
    return body


def list_requests(user, params=None):
    out, page = [], 0
    while True:
        p = {"page": page, "size": 100}
        p.update(params or {})
        resp = ok(call(user, "GET", "/v1/onboardingRequests", params=p), 200)
        content = (resp.json or {}).get("content") or []
        out.extend(content)
        total_pages = ((resp.json or {}).get("page") or {}).get("totalPages")
        page += 1
        if not content or (total_pages is not None and page >= total_pages) or page > 100:
            return out


def delete_request_anyhow(req):
    """Delete one request through the API: the NOTARY for a final one, the owner otherwise."""
    status = (req.get("status") or {}).get("value")
    rid = req["id"]
    if status in FINAL:
        return call("notary1", "DELETE", f"/v1/onboardingRequests/{rid}").status == 204
    owner = (req.get("applicant") or {}).get("username")
    if owner in config.APPLICANT_USERS:
        try:
            if call(owner, "DELETE", f"/v1/onboardingRequests/{rid}").status == 204:
                return True
        except AssertionError:
            pass  # the owner's account may be gone
    if status == "IN_REVIEW":
        call("notary1", "POST", f"/v1/onboardingRequests/{rid}/reject", body={"rejectionCause": "test clean-up"})
        return call("notary1", "DELETE", f"/v1/onboardingRequests/{rid}").status == 204
    return False


def purge_requests_of_type(ptype):
    left = 0
    for req in list_requests("notary1"):
        if (req.get("participantType") or {}).get("value") == ptype:
            if not delete_request_anyhow(req):
                left += 1
    return left


def fresh_template(context, ptype, overrides=None, name="T"):
    """Delete the requests of the type and the template, then create the template with the standard
    content plus the overrides. Saves it as `name` and makes it the scenario's current template."""
    purge_requests_of_type(ptype)
    old = get_template_by_type(context, ptype)
    body = template_body(context, ptype, overrides)
    if old:
        call("manager1", "PUT", f"/v1/onboardingProcedureTemplates/{old['id']}/validationRules", body={"content": []})
        resp = call("manager1", "DELETE", f"/v1/onboardingProcedureTemplates/{old['id']}")
        if resp.status != 204:
            raise AssertionError(f"could not delete the {ptype} template for a fresh start: {resp!r}")
    resp = ok(call("manager1", "POST", "/v1/onboardingProcedureTemplates", body=body), 201)
    tpl = ok(call("manager1", "GET", f"/v1/onboardingProcedureTemplates/{resp.json['id']}"), 200).json
    remember_template(context, ptype, tpl, name)
    return tpl


def ensure_template(context, ptype, name="T"):
    """A template for the type with at least the standard documents; created fresh when missing."""
    tpl = get_template_by_type(context, ptype)
    names = {d.get("name") for d in (tpl or {}).get("documentTemplates") or []}
    if not tpl or not {"Statutes", "Annex"} <= names:
        return fresh_template(context, ptype, name=name)
    remember_template(context, ptype, tpl, name)
    return tpl


def remember_template(context, ptype, tpl, name="T"):
    context.current_template = tpl
    context.current_ptype = ptype
    context.saved[name] = tpl
    context.templates[ptype] = tpl


def reload_template(context):
    tpl = ok(call("manager1", "GET", f"/v1/onboardingProcedureTemplates/{context.current_template['id']}"), 200).json
    remember_template(context, context.current_ptype, tpl, _name_of(context, context.current_template))
    return tpl


def _name_of(context, tpl):
    for k, v in context.saved.items():
        if isinstance(v, dict) and v.get("id") == tpl.get("id") and not k.startswith("rule:"):
            return k
    return "T"


# ---------------------------------------------------------------- rules

RULE_TYPES = {"presence": "DOCUMENT_PRESENCE_CHECK", "content": "DOCUMENT_CONTENT_CHECK",
              "composite": "COMPOSITE", "eidas": "EIDAS"}


def rule_body(context, spec, name, child=False):
    spec = copy.deepcopy(spec)
    rtype = spec.pop("type", spec.pop("ruleType", "DOCUMENT_PRESENCE_CHECK"))
    rtype = RULE_TYPES.get(rtype.lower(), rtype) if isinstance(rtype, str) else rtype
    body = {"ruleType": rtype,
            "name": spec.pop("name", f"{name} {context.rid}"),
            "description": spec.pop("description", f"Rule {name}"),
            "validSince": spec.pop("validSince", now_iso("-1d"))}
    if not child or any(k in spec for k in ("active", "required", "forApproval")):
        body["active"] = spec.pop("active", True)
        body["required"] = spec.pop("required", True)
        body["forApproval"] = spec.pop("forApproval", False)
    if "validTo" in spec:
        body["validTo"] = spec.pop("validTo")
    doc = spec.pop("document", None)
    if doc:
        body["documentTemplate"] = {"id": doc_template_id(context.current_template, doc)}
    uri = spec.pop("uri", None)
    prefix = stubs.validation_uri(context, "")
    if isinstance(uri, str) and uri.startswith(prefix):
        uri = uri[len(prefix):]  # a resolved {VALIDATION:key} placeholder: keep the key
    if uri is not None:
        body["validationUri"] = stubs.validation_uri(context, uri)
        if uri not in context.validator_mappings:
            stubs.set_validator(context, uri)
    children = spec.pop("children", None)
    if children is not None:
        body["rules"] = [rule_body(context, c, f"{name}.{i + 1}", child=True) for i, c in enumerate(children)]
    if "strategy" in spec:
        body["strategy"] = spec.pop("strategy")
    attr = spec.pop("eidasAttribute", None)
    if attr:
        a = attr if isinstance(attr, dict) else eidas_attribute(context, attr)
        body["eidasAttribute"] = a
        body["eidasPersonType"] = spec.pop("personType", a.get("personType", "NATURAL_PERSON"))
    if "condition" in spec:
        body["eidasAttributeCondition"] = spec.pop("condition")
    if "value" in spec:
        body["eidasAttributeValue"] = spec.pop("value")
    if "personType" in spec:
        body["eidasPersonType"] = spec.pop("personType")
    body.update(spec)  # any other field as given (raw API names)
    return body


def create_rule(context, name, spec):
    body = rule_body(context, spec, name)
    tid = context.current_template["id"]
    resp = ok(call("manager1", "POST", f"/v1/onboardingProcedureTemplates/{tid}/validationRules", body=body), 201)
    context.saved["rule:" + name] = resp.json
    context.saved[name] = resp.json
    return resp.json


# ---------------------------------------------------------------- requests

def create_body(context, name, ptype=None, org=None):
    ptype = ptype or getattr(context, "current_ptype", None) or "CONSUMER"
    tpl = context.templates.get(ptype) or ensure_template(context, ptype)
    return {"organization": org or f"Org {context.rid} {name}",
            "contactEmail": f"contact-{context.rid}-{name.lower()}@example.org",
            "onboardingProcedureTemplate": {"id": tpl["id"]},
            "participantType": {"id": participant_type_id(context, ptype)}}


def create_request(context, user, name, ptype=None, org=None):
    if ptype is None and getattr(context, "current_template", None) is None:
        ensure_template(context, "CONSUMER")
    body = create_body(context, name, ptype, org)
    resp = ok(call(user, "POST", "/tier1/v2/onboardingRequests", body=body), 201)
    remember_request(context, name, resp.json, user)
    return resp.json


def remember_request(context, name, req, owner=None):
    context.saved[name] = req
    context.last_request_id = req["id"]
    context.last_request_name = name
    if owner:
        context.owners[name] = owner


def owner_of(context, name):
    return context.owners.get(name, "applicant1")


def read_request(context, name, user="notary1"):
    req_id = context.saved[name]["id"]
    resp = ok(call(user, "GET", f"/v1/onboardingRequests/{req_id}"), 200)
    context.saved[name] = resp.json
    return resp.json


def status_of(context, name):
    return ((read_request(context, name).get("status")) or {}).get("value")


def wait_status(context, name, target, timeout=None, leave=None):
    """Poll until the request has the status (or, with leave, until it no longer has that status)."""
    timeout = config.EVAL_WAIT if timeout is None else timeout
    deadline = time.time() + timeout
    while True:
        st = status_of(context, name)
        if (leave and st != leave) or (not leave and st == target):
            return st
        if time.time() >= deadline:
            return st
        time.sleep(0.5)


def find_document(req, name):
    for d in req.get("documents") or []:
        dt = d.get("documentTemplate") or {}
        if name in (dt.get("name"), dt.get("description"), d.get("description"), d.get("filename"), d.get("id")):
            return d
    return None


def document_id(context, reqname, docname):
    req = read_request(context, reqname)
    doc = find_document(req, docname)
    if not doc:
        raise AssertionError(f"no document {docname} in request {reqname}: "
                             f"{[(d.get('documentTemplate') or {}).get('name') for d in req.get('documents') or []]}")
    return doc["id"]


def doc_mime(doc):
    return ((doc.get("mimeType") or {}).get("value")
            or ((doc.get("documentTemplate") or {}).get("mimeType") or {}).get("value"))


def upload(context, user, reqname, docname, content=None, filename=None):
    req = read_request(context, reqname)
    doc = find_document(req, docname)
    if not doc:
        raise AssertionError(f"no document {docname} in {reqname}")
    data = content if content is not None else fixture_for_mime(doc_mime(doc))
    body = {"id": doc["id"], "filename": filename or filename_for_mime(doc_mime(doc)), "content": b64(data)}
    return call(user, "PATCH", f"/v1/onboardingRequests/{req['id']}/documents", body=body)


def upload_all_mandatory(context, user, reqname):
    req = read_request(context, reqname)
    for doc in req.get("documents") or []:
        if doc.get("mandatory") and not doc.get("hasContent") and doc.get("type", "UPLOAD") != "EIDAS":
            name = (doc.get("documentTemplate") or {}).get("name") or doc["id"]
            ok(upload(context, user, reqname, name if find_document(req, name) else doc["id"]), 200)


def submit(context, user, reqname):
    return call(user, "POST", f"/v1/onboardingRequests/{context.saved[reqname]['id']}/submit")


def drive_to(context, user, name, status):
    """A request of `user` in the given status, reached through the API as a person would."""
    if status == "EVALUATING":
        stubs.set_validator(context, "slow", status=204, delay_ms=9000)
        create_rule(context, "SLOW", {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "slow",
                                      "required": False})
    create_request(context, user, name)
    if status == "IN_PROGRESS":
        return context.saved[name]
    upload_all_mandatory(context, user, name)
    resp = ok(submit(context, user, name), 200)
    if status == "EVALUATING":
        st = (resp.json.get("status") or {}).get("value")
        if st != "EVALUATING":
            raise AssertionError(f"submit with a slow rule did not give EVALUATING: {st}")
        return read_request(context, name)
    st = wait_status(context, name, None, leave="EVALUATING")
    if st != "IN_REVIEW":
        raise AssertionError(f"request {name} reached {st}, not IN_REVIEW")
    rid = context.saved[name]["id"]
    if status == "APPROVED":
        ok(call("notary1", "POST", f"/v1/onboardingRequests/{rid}/approve"), 200)
    elif status == "REJECTED":
        ok(call("notary1", "POST", f"/v1/onboardingRequests/{rid}/reject",
                body={"rejectionCause": f"Rejected in test {context.rid}"}), 200)
    elif status != "IN_REVIEW":
        raise AssertionError(f"unknown status {status}")
    return read_request(context, name)


def remove_requests_of(context, user):
    for req in list_requests(user):
        delete_request_anyhow(req)


def rule_execution(req, rule_name):
    for doc in req.get("documents") or []:
        for ex in doc.get("ruleExecutions") or []:
            if ex.get("name") == rule_name:
                return ex
    return None


def dump(obj):
    return json.dumps(obj, indent=1)[:1500]
