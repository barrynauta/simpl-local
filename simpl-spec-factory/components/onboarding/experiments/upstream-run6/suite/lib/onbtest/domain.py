"""Domain helpers: placeholders, onboarding procedure templates, requests, documents, rules, mime types,
polling. Every scenario creates its own data with its run id (ctx.rid).

Templates are global (at most one per participant type, D21). A scenario that needs a template makes a
fresh one: it deletes the requests of that participant type through the API (owner or NOTARY, D13),
deletes the template, and creates it again with the content the scenario names."""
import base64
import datetime
import json
import os
import re
import time
import uuid

from . import config, stubs, upstream
from .http import call, ok, temp_users

MANAGER = "manager1"
NOTARY = "notary1"
FINAL = ("APPROVED", "REJECTED")

_MIME_CACHE = {}
_PTYPE_CACHE = {}


# ---------------------------------------------------------------- run ids and placeholders

def new_rid():
    return uuid.uuid4().hex[:10]


def now_iso(delta=None):
    t = datetime.datetime.now(datetime.timezone.utc).replace(microsecond=0)
    if delta:
        t = t + delta
    return t.strftime("%Y-%m-%dT%H:%M:%SZ")


def _delta(spec):
    m = re.fullmatch(r"([+-]?\d+)([smhd])", spec)
    if not m:
        raise AssertionError(f"bad time offset {spec}")
    n, unit = int(m.group(1)), m.group(2)
    return datetime.timedelta(**{{"s": "seconds", "m": "minutes", "h": "hours", "d": "days"}[unit]: n})


PLACEHOLDER = re.compile(r"\{([A-Za-z][A-Za-z0-9_]*(?:[.:][^{}\"]*)?)\}")


def resolve(ctx, text):
    """The one resolver for every step parameter and body (lesson of run 1)."""
    if text is None:
        return None

    def rep(m):
        return str(_value(ctx, m.group(1)))
    previous = None
    while previous != text:
        previous = text
        text = PLACEHOLDER.sub(rep, text)
    return text


def _value(ctx, key):
    if key == "RID":
        return ctx.rid
    if key == "NOW":
        return now_iso()
    if key.startswith("NOW:"):
        return now_iso(_delta(key[4:]))
    if key == "UUID":
        return str(uuid.uuid4())
    if key.startswith("UUID:"):
        return ctx.vars.setdefault("UUID:" + key[5:], str(uuid.uuid4()))
    if key.startswith("STR:"):
        parts = key[4:].split(":")
        return (parts[1] if len(parts) > 1 else "a") * int(parts[0])
    if key == "TEMPLATE":
        return ctx.current_template_id()
    if key.startswith("TPL:"):
        return ctx.templates[key[4:]]
    if key.startswith("PTID:"):
        return participant_type_id(key[5:])
    if key.startswith("MIME:"):
        return ensure_mime(key[5:])
    if key == "PDF.id":
        return ensure_mime("application/pdf")
    if key.startswith("DOC:"):
        alias, name = key[4:].split("|", 1)
        return find_document(read_request(ctx, alias), name)["id"]
    if key.startswith("TPLDOC:"):
        ptype, name = key[7:].split("|", 1)
        return template_document_id(ctx.templates[ptype], name)
    if key.startswith("DOCTPL:"):
        return template_document_id(ctx.current_template_id(), key[7:])
    if key.startswith("RULE:"):
        return ctx.rules[key[5:]]["id"]
    if key.startswith("USERNAME:"):
        return key[9:]
    if key.startswith("ORG:"):
        return ctx.objs[key[4:]]["organization"]
    if re.fullmatch(r"IA\d+", key) and key not in ctx.vars:
        return config.IDENTITY_ATTRIBUTE_CODES[int(key[2:]) - 1]
    if key == "SHORTCRED":
        return ctx.vars.setdefault("SHORTCRED", credential_id(32))
    if key == "CRED":
        return ctx.vars.setdefault("CRED", credential_id(48))
    if key == "REQ":
        return ctx.objs[ctx.last_request]["id"]
    if key in ctx.vars:
        return ctx.vars[key]
    if "." in key:
        alias, field = key.split(".", 1)
        if alias in ctx.rules:
            return get_path(ctx.rules[alias], field)
        if alias in ctx.objs:
            return get_path(ctx.objs[alias], field)
    raise AssertionError(f"unknown placeholder {{{key}}}")


def resolve_json(ctx, text):
    return json.loads(resolve(ctx, text))


def get_path(obj, path):
    """'a.b[0].c' into a JSON value; '' is the root. Raises KeyError when absent."""
    if path in ("", None):
        return obj
    cur = obj
    for part in re.findall(r"[^.\[\]]+|\[\d+\]", path):
        if part.startswith("["):
            cur = cur[int(part[1:-1])]
        else:
            if not isinstance(cur, dict) or part not in cur:
                raise KeyError(path)
            cur = cur[part]
    return cur


def as_text(value):
    if isinstance(value, bool):
        return "true" if value else "false"
    if value is None:
        return "null"
    if isinstance(value, (dict, list)):
        return json.dumps(value)
    return str(value)


def poll(fn, wait, interval=0.5, message="condition"):
    deadline = time.time() + wait
    last = None
    while True:
        last = fn()
        if last:
            return last
        if time.time() > deadline:
            raise AssertionError(f"{message} not reached within {wait} s")
        time.sleep(interval)


# ---------------------------------------------------------------- reference data

def participant_type_id(ptype):
    if ptype not in _PTYPE_CACHE:
        r = ok(call(MANAGER, "GET", "/v1/participantTypes"), 200)
        for item in r.json():
            _PTYPE_CACHE[item["value"]] = item["id"]
    if ptype not in _PTYPE_CACHE:
        raise AssertionError(f"participant type {ptype} not served by GET /participantTypes")
    return _PTYPE_CACHE[ptype]


def list_mime_types():
    items, page = [], 0
    while True:
        r = ok(call(MANAGER, "GET", "/v1/mimeTypes", params={"page": page, "size": 100}), 200)
        body = r.json()
        items += body.get("content", [])
        total_pages = (body.get("page") or {}).get("totalPages", 1)
        page += 1
        if page >= total_pages or not body.get("content"):
            return items


def ensure_mime(value):
    """The id of a managed MIME type with this value; created by the T2IAA_M when missing."""
    if value in _MIME_CACHE:
        return _MIME_CACHE[value]
    for item in list_mime_types():
        if item.get("value") == value:
            _MIME_CACHE[value] = item["id"]
            return item["id"]
    r = call(MANAGER, "POST", "/v1/mimeTypes", {"value": value, "description": f"{value} (test suite)"})
    if r.status_code == 409:
        return ensure_mime_uncached(value)
    ok(r, 201)
    _MIME_CACHE[value] = r.json()["id"]
    return _MIME_CACHE[value]


def ensure_mime_uncached(value):
    _MIME_CACHE.pop(value, None)
    for item in list_mime_types():
        if item.get("value") == value:
            _MIME_CACHE[value] = item["id"]
            return item["id"]
    raise AssertionError(f"MIME type {value} neither found nor created")


def forget_mime(value):
    _MIME_CACHE.pop(value, None)


# ---------------------------------------------------------------- templates

STANDARD_DOCUMENTS = [
    {"name": "Statutes", "description": "Company statutes", "mandatory": True, "mime": "application/pdf"},
    {"name": "Main document", "description": "Main supporting document", "mandatory": False, "mime": "application/pdf"},
    {"name": "Extra document", "description": "Extra supporting document", "mandatory": False, "mime": "application/pdf"},
]
MINIMAL_DOCUMENTS = [
    {"name": "Document A", "description": "Document A of the template", "mandatory": True, "mime": "application/json"},
]


def document_template_body(spec):
    body = {"name": spec["name"], "description": spec.get("description", spec["name"]),
            "mandatory": bool(spec.get("mandatory", False))}
    mime = spec.get("mimeType", spec.get("mime", "application/pdf"))
    if isinstance(mime, dict):
        body["mimeType"] = mime
    else:
        body["mimeType"] = {"id": ensure_mime(mime)}
    if "type" in spec:
        body["type"] = spec["type"]
    else:
        body["type"] = "UPLOAD"
    if spec.get("id"):
        body["id"] = spec["id"]
    return body


def template_body(ctx, ptype, overrides=None, documents=None):
    o = dict(overrides or {})
    docs = list(documents if documents is not None else STANDARD_DOCUMENTS)
    if "documentTemplates" in o:
        docs = o.pop("documentTemplates")
    docs = docs + o.pop("addDocumentTemplates", [])
    body = {
        "participantType": {"id": participant_type_id(ptype), "value": ptype},
        "description": f"Template {ptype} {ctx.rid}",
        "documentTemplates": [document_template_body(d) for d in docs],
        "identityAttributes": [{"code": config.IDENTITY_ATTRIBUTE_CODES[0]}],
        "expirationTimeframe": 10,
        "expirationTimeframeTimeUnit": "DAY",
    }
    body.update(o)
    return body


def list_templates():
    return ok(call(MANAGER, "GET", "/v1/onboardingProcedureTemplates"), 200).json()


def template_of(ptype):
    for t in list_templates():
        if (t.get("participantType") or {}).get("value") == ptype:
            return t
    return None


def read_template(template_id):
    return ok(call(MANAGER, "GET", f"/v1/onboardingProcedureTemplates/{template_id}"), 200).json()


def template_document_id(template_id, name):
    for d in read_template(template_id).get("documentTemplates", []):
        if d.get("name") == name:
            return d["id"]
    raise AssertionError(f"template {template_id} has no document template {name}")


def all_requests(user=NOTARY, params=None):
    items, page = [], 0
    while True:
        q = {"page": page, "size": 100}
        q.update(params or {})
        body = ok(call(user, "GET", "/v1/onboardingRequests", params=q), 200).json()
        items += body.get("content", [])
        total_pages = (body.get("page") or {}).get("totalPages", 1)
        page += 1
        if page >= total_pages or not body.get("content"):
            return items


def delete_request_any(req):
    """Delete one request through the API: the NOTARY for final ones, the owner otherwise (D13)."""
    if upstream.active:   # experiments/upstream-run6: set-up only, 3.0.4 has no DELETE of a request (405)
        upstream.delete_request(req["id"])
        return
    for _ in range(3):
        status = req["status"]["value"]
        if status in FINAL:
            r = call(NOTARY, "DELETE", f"/v1/onboardingRequests/{req['id']}")
        else:
            owner = (req.get("applicant") or {}).get("username")
            if not owner or not (owner in config.APPLICANT_USERS or owner in temp_users()):
                # Step 60: a request left by a removed throw-away account cannot be deleted by its owner.
                # The NOTARY lets it expire (timeframe 0, D12) and deletes it once it is REJECTED.
                if status != "IN_PROGRESS":
                    raise AssertionError(f"cannot clear request {req['id']} of unknown owner {owner}")
                call(NOTARY, "PATCH", f"/v1/onboardingRequests/{req['id']}", {"expirationTimeframe": 0})
                poll(lambda: call(NOTARY, "GET", f"/v1/onboardingRequests/{req['id']}").json()["status"]["value"]
                     in FINAL, config.EXPIRY_WAIT, message=f"expiry of the orphan request {req['id']}")
                r = call(NOTARY, "DELETE", f"/v1/onboardingRequests/{req['id']}")
                if r.status_code in (204, 404):
                    return
                continue
            r = call(owner, "DELETE", f"/v1/onboardingRequests/{req['id']}")
        if r.status_code in (204, 404):
            return
        time.sleep(1)
        fresh = call(NOTARY, "GET", f"/v1/onboardingRequests/{req['id']}")
        if fresh.status_code == 404:
            return
        req = fresh.json()
    raise AssertionError(f"could not delete request {req['id']}: {r.status_code} {r.text[:200]}")


def clear_participant_type(ptype):
    for req in all_requests():
        if (req.get("participantType") or {}).get("value") == ptype:
            delete_request_any(req)


def delete_template_of(ptype):
    existing = template_of(ptype)
    if existing:
        r = call(MANAGER, "DELETE", f"/v1/onboardingProcedureTemplates/{existing['id']}")
        if r.status_code == 409:
            clear_participant_type(ptype)
            r = call(MANAGER, "DELETE", f"/v1/onboardingProcedureTemplates/{existing['id']}")
        if r.status_code == 409 and upstream.active:   # set-up only: rules still reference it upstream
            upstream.delete_template(existing["id"])
            return
        ok(r, 204, 404)


def fresh_template(ctx, ptype, overrides=None, documents=None, alias=None):
    clear_participant_type(ptype)
    delete_template_of(ptype)
    r = call(MANAGER, "POST", "/v1/onboardingProcedureTemplates", template_body(ctx, ptype, overrides, documents))
    ok(r, 201)
    tid = r.json()["id"]
    ctx.templates[ptype] = tid
    ctx.current_ptype = ptype
    if alias:
        ctx.objs[alias] = read_template(tid)
    return tid


def ensure_template(ctx, ptype="CONSUMER"):
    """A standard template for a type this scenario has not prepared yet."""
    if ptype not in ctx.templates:
        fresh_template(ctx, ptype)
    ctx.current_ptype = ptype
    return ctx.templates[ptype]


# ---------------------------------------------------------------- rules

RULE_TYPES = {"content": "DOCUMENT_CONTENT_CHECK", "presence": "DOCUMENT_PRESENCE_CHECK",
              "composite": "COMPOSITE", "eidas": "EIDAS"}


def rule_body(ctx, alias, spec, template_id):
    rtype = RULE_TYPES.get(str(spec.get("type", "presence")).lower(), spec.get("type"))
    body = {"ruleType": rtype, "name": spec.get("name", f"Rule {alias} {ctx.rid}"),
            "description": spec.get("description", f"Rule {alias} of the test suite"),
            "validSince": spec.get("validSince", now_iso(datetime.timedelta(days=-1))),
            "active": spec.get("active", True), "required": spec.get("required", False),
            "forApproval": spec.get("forApproval", False)}
    if spec.get("validTo"):
        body["validTo"] = spec["validTo"]
    if rtype in ("DOCUMENT_CONTENT_CHECK", "DOCUMENT_PRESENCE_CHECK", "EIDAS"):
        body["documentTemplate"] = {"id": template_document_id(template_id, spec["document"])}
    if rtype == "DOCUMENT_CONTENT_CHECK":
        uri = spec.get("uri", "ok")
        body["validationUri"] = uri if "://" in uri else stubs.validator_uri(ctx.rid, uri)
    if rtype == "COMPOSITE":
        body["strategy"] = spec.get("strategy", "ALL")
        body["rules"] = [rule_body(ctx, f"{alias}-{i + 1}", child, template_id)
                         for i, child in enumerate(spec.get("children", []))]
    if rtype == "EIDAS":
        body["eidasPersonType"] = spec.get("personType", "NATURAL_PERSON")
        body["eidasAttribute"] = {"id": spec["attribute"]}
        body["eidasAttributeCondition"] = spec.get("condition", "IS_PRESENT")
        if spec.get("value") is not None:
            body["eidasAttributeValue"] = spec["value"]
    for k in ("rules", "strategy", "validationUri"):
        if k in spec and k not in body:
            body[k] = spec[k]
    return body


def create_rule(ctx, alias, spec, template_id=None, backend=None):
    tid = template_id or ctx.current_template_id()
    body = rule_body(ctx, alias, spec, tid)
    r = call(MANAGER, "POST", f"/v1/onboardingProcedureTemplates/{tid}/validationRules", body, backend=backend)
    ok(r, 201)
    rule = r.json()
    rule.setdefault("name", body["name"])
    rule["templateId"] = tid
    ctx.rules[alias] = rule
    return rule


# ---------------------------------------------------------------- requests

def create_request_body(ctx, alias, ptype, organization=None, contact=None):
    return {"organization": organization or f"Org {alias} {ctx.rid}",
            "contactEmail": contact or f"contact-{ctx.rid}-{alias.lower()}@example.org",
            "participantType": {"id": participant_type_id(ptype), "value": ptype}}


def create_request(ctx, user, alias, ptype=None, organization=None, contact=None):
    ptype = ptype or ctx.current_ptype or "CONSUMER"
    ensure_template(ctx, ptype)
    body = create_request_body(ctx, alias, ptype, organization, contact)
    pid = stubs.install_participant_for(body["organization"], body["contactEmail"], ctx.mappings)
    r = call(user, "POST", "/tier1/v2/onboardingRequests", body)
    ok(r, 201)
    req = r.json()
    req["owner"] = user
    req["expectedParticipantId"] = pid
    ctx.objs[alias] = req
    ctx.last_request = alias
    return req


def remember_request(ctx, alias, body, user):
    body = dict(body)
    body["owner"] = user
    ctx.objs[alias] = body
    ctx.last_request = alias


def read_request(ctx, alias, user=NOTARY):
    rid = ctx.objs[alias]["id"]
    r = ok(call(user, "GET", f"/v1/onboardingRequests/{rid}"), 200)
    body = r.json()
    body["owner"] = ctx.objs[alias].get("owner")
    body["expectedParticipantId"] = ctx.objs[alias].get("expectedParticipantId")
    ctx.objs[alias] = body
    return body


def request_status(ctx, alias):
    return read_request(ctx, alias)["status"]["value"]


def wait_status(ctx, alias, statuses, wait=None):
    statuses = [statuses] if isinstance(statuses, str) else statuses
    return poll(lambda: request_status(ctx, alias) in statuses, wait or config.EVALUATION_WAIT,
                message=f"status {statuses} of {alias} (now {ctx.objs[alias]['status']['value']})")


def document_label(doc):
    tpl = doc.get("documentTemplate") or {}
    return tpl.get("name") or doc.get("description") or ""


def find_document(req, name):
    for doc in req.get("documents", []):
        tpl = doc.get("documentTemplate") or {}
        if name in (tpl.get("name"), doc.get("description")):
            return doc
    raise AssertionError(f"request {req['id']} has no document {name}: "
                         f"{[document_label(d) for d in req.get('documents', [])]}")


FIXTURE_BY_MIME = {"application/pdf": "statutes.pdf", "image/png": "pixel.png", "image/jpeg": "pixel.jpg",
                   "application/json": "data.json"}


def fixture_bytes(name):
    with open(os.path.join(config.FIXTURES, "documents", name), "rb") as f:
        return f.read()


def fixture_for(doc):
    mime = (doc.get("mimeType") or (doc.get("documentTemplate") or {}).get("mimeType") or {}).get("value")
    return FIXTURE_BY_MIME.get(mime, "notes.txt")


def upload(ctx, user, alias, name, fixture=None, content=None, filename=None):
    req = read_request(ctx, alias)
    doc = find_document(req, name)
    fixture = fixture or fixture_for(doc)
    data = content if content is not None else fixture_bytes(fixture)
    body = {"id": doc["id"], "filename": filename or fixture, "content": base64.b64encode(data).decode()}
    return call(user, "PATCH", f"/v1/onboardingRequests/{req['id']}/documents", body)


def upload_mandatory(ctx, user, alias):
    req = read_request(ctx, alias)
    for doc in req.get("documents", []):
        if doc.get("mandatory") and not doc.get("hasContent"):
            ok(upload(ctx, user, alias, document_label(doc)), 200)


def submit(ctx, user, alias):
    return call(user, "POST", f"/v1/onboardingRequests/{ctx.objs[alias]['id']}/submit")


def drive_to(ctx, user, alias, status):
    """Create a request and bring it to a status through the API, the way the criteria name it."""
    if status == "EVALUATING":
        ensure_template(ctx, ctx.current_ptype or "CONSUMER")
        stubs.install_validator(ctx.rid, "slow-evaluation", "SUCCESS", ctx.mappings, delay_ms=15000)
        create_rule(ctx, f"slow-{alias}", {"type": "content", "document": "Statutes", "uri": "slow-evaluation"})
    create_request(ctx, user, alias)
    if status == "IN_PROGRESS":
        return
    upload_mandatory(ctx, user, alias)
    ok(submit(ctx, user, alias), 200)
    if status == "EVALUATING":
        if request_status(ctx, alias) != "EVALUATING":
            raise AssertionError("the request did not stay in EVALUATING after submit")
        return
    wait_status(ctx, alias, "IN_REVIEW")
    if status == "IN_REVIEW":
        return
    if status == "APPROVED":
        ok(call(NOTARY, "POST", f"/v1/onboardingRequests/{ctx.objs[alias]['id']}/approve"), 200)
    elif status == "REJECTED":
        ok(call(NOTARY, "POST", f"/v1/onboardingRequests/{ctx.objs[alias]['id']}/reject",
                {"rejectionCause": f"Rejected by the suite {ctx.rid}"}), 200)
    wait_status(ctx, alias, status)


def executions(req):
    for doc in req.get("documents", []):
        for ex in doc.get("ruleExecutions") or []:
            yield doc, ex


def execution_of(ctx, alias, rule_alias):
    req = read_request(ctx, alias)
    name = ctx.rules[rule_alias]["name"]
    for _doc, ex in executions(req):
        if ex.get("name") == name:
            return ex
    return None


def base58_encode(data):
    alphabet = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"
    n = int.from_bytes(data, "big")
    out = ""
    while n:
        n, rem = divmod(n, 58)
        out = alphabet[rem] + out
    pad = len(data) - len(data.lstrip(b"\0"))
    return "1" * pad + out


def credential_id(length=48):
    return base58_encode(b"\x01" + os.urandom(length - 1))
