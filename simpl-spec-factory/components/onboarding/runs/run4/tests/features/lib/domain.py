"""Domain helpers: reference data, onboarding procedure templates, onboarding requests, waits, e-mails, logs.
Terms follow the glossary (onboarding procedure template, onboarding request, document, validation rule)."""
import base64
import datetime as dt
import json
import os
import re
import subprocess
import time

import requests

from . import config as C
from . import stubs
from .api import Failure, call, jbody, ok

DOCS = os.path.join(os.path.dirname(__file__), "..", "..", "fixtures", "documents")

# Stable document template names, reused by every run so the flow template never grows (names follow the
# DocumentTemplate.name pattern of the published OpenAPI).
DOC_NAMES = {"A": "OB-test-A", "B": "OB-test-B", "E": "OB-test-E"}
DOC_MIME = {"A": "application/pdf", "B": "image/png", "E": "application/json"}
FILE_MIME = {".pdf": "application/pdf", ".png": "image/png", ".txt": "text/plain"}

MANAGER = "manager1"
NOTARY = "notary1"


def document_bytes(name, rid=None):
    with open(os.path.join(DOCS, name), "rb") as f:
        data = f.read()
    if rid and name.endswith(".pdf"):
        # a PDF comment keeps the file valid and makes the content unique per run
        data = data.replace(b"%PDF-1.4\n", b"%PDF-1.4\n% " + rid.encode() + b"\n", 1)
    return data


def iso(delta_hours=0.0):
    t = dt.datetime.now(dt.timezone.utc) + dt.timedelta(hours=delta_hours)
    return t.strftime("%Y-%m-%dT%H:%M:%SZ")


# ---------------------------------------------------------------- reference data

def participant_types():
    return jbody(ok(call(MANAGER, "GET", "/v1/participantTypes")))


def participant_type_id(value):
    for pt in participant_types():
        if pt.get("value") == value:
            return pt["id"]
    raise Failure(f"participant type {value} not found in GET /participantTypes")


def all_mime_types():
    out, page = [], 0
    while True:
        body = jbody(ok(call(MANAGER, "GET", "/v1/mimeTypes", params={"page": page, "size": 100})))
        out += body.get("content", [])
        meta = body.get("page") or {}
        if page + 1 >= int(meta.get("totalPages", 1) or 1) or not body.get("content"):
            return out
        page += 1


def mime_id(value):
    """Id of a managed MIME type; created when missing (it must be a supported value)."""
    for m in all_mime_types():
        if m.get("value") == value:
            return m["id"]
    r = call(MANAGER, "POST", "/v1/mimeTypes", {"value": value, "description": "Onboarding tests " + value})
    if r.status_code == 409:
        return mime_id(value)
    return jbody(ok(r, 201))["id"]


# ---------------------------------------------------------------- onboarding procedure templates

def templates():
    return jbody(ok(call(MANAGER, "GET", "/v1/onboardingProcedureTemplates")))


def template_of(ptype):
    for t in templates():
        if (t.get("participantType") or {}).get("value") == ptype:
            return t
    return None


def doc_template_body(key, mandatory, existing=None, doc_type=None):
    body = {"name": DOC_NAMES.get(key, key), "description": "Onboarding test document " + key,
            "mandatory": mandatory, "mimeType": {"id": mime_id(DOC_MIME.get(key, "application/pdf"))},
            "type": doc_type or ("EIDAS" if key == "E" else "UPLOAD")}
    if existing:
        body["id"] = existing["id"]
        body["type"] = existing.get("type") or body["type"]
    return body


def template_body(ptype, docs, timeframe=(30, "DAY"), instructions=None, identity_codes=()):
    body = {"participantType": {"id": participant_type_id(ptype)}, "description": "Onboarding test template",
            "documentTemplates": docs, "identityAttributes": [{"code": c} for c in identity_codes],
            "expirationTimeframe": timeframe[0], "expirationTimeframeTimeUnit": timeframe[1]}
    if instructions is not None:
        body["applicationInstructions"] = instructions
    return body


def prepare_flow_template(context, ptype=None, rules=None, identity_codes=(), instructions="default",
                          timeframe=(30, "DAY"), mandatory=("A",)):
    """Configures the one template of the flow participant type for this scenario: document templates A (pdf),
    B (png) and E (EIDAS, optional), the given rules (bulk PUT replaces the list, D52) and identity attributes.
    Requests created afterwards take a snapshot of it (D8, D14)."""
    ptype = ptype or C.FLOW_TYPE
    if instructions == "default":
        instructions = f"Application instructions {context.rid}"
    tpl = template_of(ptype)
    wanted = ["A", "B", "E"]
    if tpl is None:
        docs = [doc_template_body(k, k in mandatory) for k in wanted]
        tpl = jbody(ok(call(MANAGER, "POST", "/v1/onboardingProcedureTemplates",
                            template_body(ptype, docs, timeframe, instructions)), 201))
    tid = tpl["id"]
    # clear the rules first so no document template is held by a rule (D21)
    ok(call(MANAGER, "PUT", f"/v1/onboardingProcedureTemplates/{tid}/validationRules", {"content": []}))
    tpl = jbody(ok(call(MANAGER, "GET", f"/v1/onboardingProcedureTemplates/{tid}")))
    by_name = {d.get("name"): d for d in tpl.get("documentTemplates", [])}
    docs = [doc_template_body(k, k in mandatory, by_name.get(DOC_NAMES[k])) for k in wanted]
    r = call(MANAGER, "PUT", f"/v1/onboardingProcedureTemplates/{tid}", template_body(ptype, docs, timeframe, instructions))
    if r.status_code >= 300:
        # keep document templates that older requests still use, as optional ones
        extra = [dict(d, mandatory=False) for n, d in by_name.items() if n not in DOC_NAMES.values()]
        for d in extra:
            for k in ("creationTimestamp", "updateTimestamp"):
                d.pop(k, None)
        ok(call(MANAGER, "PUT", f"/v1/onboardingProcedureTemplates/{tid}",
                template_body(ptype, docs + extra, timeframe, instructions)))
    ok(call(MANAGER, "PUT", f"/v1/onboardingProcedureTemplates/{tid}/identityAttributes",
            [{"code": c} for c in identity_codes]), 200, 204)
    tpl = jbody(ok(call(MANAGER, "GET", f"/v1/onboardingProcedureTemplates/{tid}")))
    context.vars["TPL"] = tid
    for k, n in DOC_NAMES.items():
        for d in tpl.get("documentTemplates", []):
            if d.get("name") == n:
                context.vars["TPL." + k] = d["id"]
    if rules:
        bodies = [rule_body(context, spec) for spec in rules]
        saved = jbody(ok(call(MANAGER, "PUT", f"/v1/onboardingProcedureTemplates/{tid}/validationRules",
                              {"content": bodies})))
        for rr in saved.get("content", []):
            context.vars["RULE." + rr.get("name", "").replace(f" {context.rid}", "")] = rr.get("id")
    context.flow_ready = True
    return tid


def delete_scratch_template(ptype=None):
    ptype = ptype or C.SCRATCH_TYPE
    tpl = template_of(ptype)
    if tpl is not None:
        ok(call(MANAGER, "DELETE", f"/v1/onboardingProcedureTemplates/{tpl['id']}"), 204)


def scratch_template(context, with_eidas=False, ptype=None):
    """A new template for the scratch participant type, with document templates A and B (and E)."""
    ptype = ptype or C.SCRATCH_TYPE
    delete_scratch_template(ptype)
    keys = ["A", "B"] + (["E"] if with_eidas else [])
    docs = [doc_template_body(k, k == "A") for k in keys]
    tpl = jbody(ok(call(MANAGER, "POST", "/v1/onboardingProcedureTemplates",
                        template_body(ptype, docs, (10, "DAY"), f"Scratch {context.rid}")), 201))
    context.vars["STPL"] = tpl["id"]
    tpl = jbody(ok(call(MANAGER, "GET", f"/v1/onboardingProcedureTemplates/{tpl['id']}")))
    for k in keys:
        for d in tpl.get("documentTemplates", []):
            if d.get("name") == DOC_NAMES[k]:
                context.vars["STPL." + k] = d["id"]
    return tpl


# ---------------------------------------------------------------- validation rules

def _bool(v, default):
    if v in (None, ""):
        return default
    return str(v).strip().lower() in ("true", "yes", "1")


def rule_body(context, spec, template_var="TPL"):
    """spec: dict with name, type, document, required, forApproval, active, validSince, validTo, validator,
    strategy, children, attribute, condition, value, personType."""
    name = spec["name"]
    kind = spec.get("type") or "DOCUMENT_PRESENCE_CHECK"
    since = {"past": iso(-24), "future": iso(24), "": iso(-24), None: iso(-24)}.get(spec.get("validSince"),
                                                                                    spec.get("validSince"))
    body = {"ruleType": kind, "name": f"{name} {context.rid}", "description": f"Rule {name} of run {context.rid}",
            "validSince": since, "active": _bool(spec.get("active"), True),
            "forApproval": _bool(spec.get("forApproval"), False), "required": _bool(spec.get("required"), True)}
    to = spec.get("validTo")
    if to:
        body["validTo"] = {"past": iso(-1), "future": iso(24 * 30)}.get(to, to)
    if kind in ("DOCUMENT_PRESENCE_CHECK", "DOCUMENT_CONTENT_CHECK", "EIDAS"):
        doc = spec.get("document") or ("E" if kind == "EIDAS" else "A")
        body["documentTemplate"] = {"id": context.vars[f"{template_var}.{doc}"]}
    if kind == "DOCUMENT_CONTENT_CHECK":
        stubs.set_validator(context, name, spec.get("validator") or "success")
        body["validationUri"] = stubs.validator_uri(context, name)
    if kind == "COMPOSITE":
        body["strategy"] = spec.get("strategy") or "ALL"
        body["rules"] = []
        for i, doc in enumerate([d for d in (spec.get("children") or "A,B").split(",") if d]):
            body["rules"].append({"ruleType": "DOCUMENT_PRESENCE_CHECK", "name": f"{name}-child{i} {context.rid}",
                                  "description": "child", "validSince": iso(-24), "active": True,
                                  "forApproval": False, "required": True,
                                  "documentTemplate": {"id": context.vars[f"{template_var}.{doc.strip()}"]}})
    if kind == "EIDAS":
        body["eidasPersonType"] = spec.get("personType") or "NATURAL_PERSON"
        body["eidasAttribute"] = {"id": spec["attribute"]}
        body["eidasAttributeCondition"] = spec.get("condition") or "IS_PRESENT"
        if spec.get("value") not in (None, ""):
            body["eidasAttributeValue"] = spec["value"]
    return body


# ---------------------------------------------------------------- onboarding requests

def create_request(context, user, alias, organization=None, contact=None):
    if not getattr(context, "flow_ready", False):
        prepare_flow_template(context)
    org = organization or f"Org {alias} {context.rid}"
    body = {"organization": org, "contactEmail": contact or f"contact-{alias.lower()}-{context.rid}@example.org",
            "onboardingProcedureTemplate": {"id": context.vars["TPL"]}}
    req = jbody(ok(call(user, "POST", "/tier1/v2/onboardingRequests", body), 201))
    remember_request(context, alias, req, user, org)
    return req


def remember_request(context, alias, req, owner, org):
    context.vars[alias] = req["id"]
    context.vars[alias + ".ORG"] = org
    context.owners[alias] = owner
    for d in req.get("documents", []) or []:
        name = (d.get("documentTemplate") or {}).get("name")
        for k, n in DOC_NAMES.items():
            if name == n:
                context.vars[f"{alias}.{k}"] = d["id"]


def get_request(context, alias, user=NOTARY):
    return jbody(ok(call(user, "GET", f"/v1/onboardingRequests/{context.vars[alias]}")))


def status_of(context, alias):
    return (get_request(context, alias).get("status") or {}).get("value")


def upload(context, user, alias, slot, filename, rid_variant=True):
    data = document_bytes(filename, context.rid if rid_variant else None)
    body = {"id": context.vars[f"{alias}.{slot}"], "filename": f"{os.path.splitext(filename)[0]}-{context.rid}"
            f"{os.path.splitext(filename)[1]}", "content": base64.b64encode(data).decode()}
    context.last_upload = data
    return call(user, "PATCH", f"/v1/onboardingRequests/{context.vars[alias]}/documents", body)


def mark_submitted(context, alias):
    if not hasattr(context, "submitted"):
        context.submitted = {}
    context.submitted[alias] = time.time()
    time.sleep(1)


def wait_status(context, alias, wanted, timeout=None, leave=None):
    """Polls until the request has one of the wanted statuses (or, with leave, any other status)."""
    deadline = time.time() + (timeout or C.EVAL_WAIT)
    seen = None
    while time.time() < deadline:
        req = get_request(context, alias)
        seen = (req.get("status") or {}).get("value")
        if (leave and seen != leave) or (not leave and seen in wanted):
            # IN_PROGRESS is also the status before evaluation: wait until no rule execution is still running
            # (submitted) so a request is not taken as 'returned for correction' before it was evaluated.
            execs = rule_executions(req)
            running = [e for e in execs if e.get("status") == "IN_PROGRESS"]
            untouched = execs and all(e.get("status") == "NOT_EXECUTED" for e in execs)
            if not running and not (seen == "IN_PROGRESS" and untouched and getattr(context, "submitted", {}).get(alias)):
                return seen
        time.sleep(1)
    raise Failure(f"request {alias} stayed in {seen}, expected {wanted or 'to leave ' + leave}")


def bring_to(context, user, alias, status):
    """Creates a request and moves it to IN_PROGRESS, IN_REVIEW, APPROVED or REJECTED by the API."""
    create_request(context, user, alias)
    if status == "IN_PROGRESS":
        return
    ok(upload(context, user, alias, "A", "sample.pdf"))
    ok(call(user, "POST", f"/v1/onboardingRequests/{context.vars[alias]}/submit"))
    mark_submitted(context, alias)
    wait_status(context, alias, ("IN_REVIEW",))
    if status == "IN_REVIEW":
        return
    if status == "APPROVED":
        ok(call(NOTARY, "POST", f"/v1/onboardingRequests/{context.vars[alias]}/approve"))
    elif status == "REJECTED":
        ok(call(NOTARY, "POST", f"/v1/onboardingRequests/{context.vars[alias]}/reject",
                {"rejectionCause": f"Rejected by test {context.rid}"}))
    else:
        raise Failure(f"cannot bring a request to {status} this way")
    wait_status(context, alias, (status,))


def rule_executions(req, rule_name=None):
    out = []
    for d in req.get("documents", []) or []:
        for e in d.get("ruleExecutions", []) or []:
            out.append(e)
    if rule_name:
        out = [e for e in out if (e.get("name") or "").split(" ")[0] == rule_name or e.get("name") == rule_name]
    return out


def find_document(req, doc_id):
    for d in req.get("documents", []) or []:
        if d.get("id") == doc_id:
            return d
    return None


def base58(data):
    alphabet = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"
    n = int.from_bytes(data, "big")
    out = ""
    while n:
        n, r = divmod(n, 58)
        out = alphabet[r] + out
    return "1" * (len(data) - len(data.lstrip(b"\0"))) + out


# ---------------------------------------------------------------- e-mails (Mailpit read API)

def mails(text):
    r = requests.get(C.MAIL_API_URL + "/api/v1/search", params={"query": text, "limit": 100},
                     timeout=C.HTTP_TIMEOUT)
    if r.status_code != 200:
        raise Failure(f"Mailpit search: {r.status_code} {r.text[:200]}")
    return r.json().get("messages", []) or []


def mail_body(msg_id):
    r = requests.get(C.MAIL_API_URL + "/api/v1/message/" + msg_id, timeout=C.HTTP_TIMEOUT)
    r.raise_for_status()
    return r.json()


def wait_mail(text, recipient, predicate, timeout=None):
    deadline = time.time() + (timeout or C.MAIL_WAIT)
    seen = []
    while time.time() < deadline:
        seen = []
        for m in mails(text):
            to = [a.get("Address", "").lower() for a in (m.get("To") or [])]
            if recipient and recipient.lower() not in to:
                continue
            full = mail_body(m["ID"])
            seen.append(full.get("Subject"))
            if predicate(full):
                return full
        time.sleep(2)
    raise Failure(f"no matching e-mail to {recipient} about {text}; seen subjects: {seen}")


# ---------------------------------------------------------------- business log (stdout of the main backend)

def log_lines(needle):
    try:
        out = subprocess.run(C.LOGS_CMD, shell=True, capture_output=True, text=True, timeout=60).stdout
    except subprocess.TimeoutExpired:
        raise Failure("LOGS_CMD timed out")
    return [ln for ln in out.splitlines() if needle in ln]


def wait_log(needle, predicate, timeout=None):
    deadline = time.time() + (timeout or C.LOG_WAIT)
    lines = []
    while time.time() < deadline:
        lines = log_lines(needle)
        for ln in lines:
            start = ln.find("{")
            if start < 0:
                continue
            try:
                obj = json.loads(ln[start:])
            except ValueError:
                continue
            if predicate(obj, ln):
                return obj, ln
        time.sleep(2)
    raise Failure(f"no matching business log line for {needle}; {len(lines)} lines mention it: {lines[:3]}")


def norm(s):
    return re.sub(r"\s+", " ", s or "").strip().lower()
