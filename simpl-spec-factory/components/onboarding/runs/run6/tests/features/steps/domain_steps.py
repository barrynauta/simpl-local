"""Set-up and domain steps: templates, rules, validator answers, requests, documents, comments, states."""
import base64
import json
import os
import sys
import time

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "lib"))

from behave import step, use_step_matcher  # noqa: E402

from onbtest import matcher  # noqa: E402,F401

use_step_matcher("quoted")

from onbtest import config, domain, http, stubs  # noqa: E402
from onbtest.domain import as_text, get_path, resolve  # noqa: E402


def R(context, text):
    return resolve(context.w, text)


def _keep(context, resp):
    context.w.resp = resp
    return resp


# ---------------------------------------------------------------- templates

@step('the "{ptype}" onboarding procedure template has the standard content')
@step('the onboarding procedure template for "{ptype}" has the standard configuration')
def standard_template(context, ptype):
    domain.fresh_template(context.w, ptype)


@step('an onboarding procedure template exists for "{ptype}"')
def minimal_template(context, ptype):
    domain.fresh_template(context.w, ptype, documents=domain.MINIMAL_DOCUMENTS)


@step('a fresh onboarding procedure template "{alias}" for "{ptype}" with')
def fresh_template_with(context, alias, ptype):
    domain.fresh_template(context.w, ptype, json.loads(R(context, context.text)), alias=alias)


@step('a fresh onboarding procedure template "{alias}" for "{ptype}"')
def fresh_template(context, alias, ptype):
    domain.fresh_template(context.w, ptype, alias=alias)


@step('no onboarding procedure template exists for "{ptype}"')
def no_template(context, ptype):
    domain.clear_participant_type(ptype)
    domain.delete_template_of(ptype)
    context.w.templates.pop(ptype, None)


@step('the template list has no template for "{ptype}"')
def template_list_lacks(context, ptype):
    assert domain.template_of(ptype) is None, f"a template for {ptype} exists"


@step('the template of "{ptype}" is read again')
def read_template_again(context, ptype):
    _keep(context, http.call(domain.MANAGER, "GET", f"/v1/onboardingProcedureTemplates/{context.w.templates[ptype]}"))


@step('the stored template of "{ptype}" has the document template "{name}" with "{field}" "{value}"')
def stored_template_doc(context, ptype, name, field, value):
    t = domain.read_template(context.w.templates[ptype])
    docs = [d for d in t.get("documentTemplates", []) if d.get("name") == R(context, name)]
    assert docs, f"no document template {name}"
    got = as_text(get_path(docs[0], field))
    assert got == R(context, value), f"{field} is {got}"


@step('the stored template of "{ptype}" has no document template "{name}"')
def stored_template_no_doc(context, ptype, name):
    t = domain.read_template(context.w.templates[ptype])
    assert not [d for d in t.get("documentTemplates", []) if d.get("name") == R(context, name)]


@step('the stored template of "{ptype}" has the field "{path}" "{value}"')
def stored_template_field(context, ptype, path, value):
    t = domain.read_template(context.w.templates[ptype])
    got = as_text(get_path(t, path))
    assert got == R(context, value), f"{path} is {got}"


@step('the stored template of "{ptype}" has {n:d} document templates')
def stored_template_doc_count(context, ptype, n):
    t = domain.read_template(context.w.templates[ptype])
    assert len(t.get("documentTemplates", [])) == n, f"{len(t.get('documentTemplates', []))} document templates"


@step('I save the template of "{ptype}" as "{alias}"')
def save_template(context, ptype, alias):
    context.w.objs[alias] = domain.read_template(context.w.templates[ptype])


@step('the body of the template of "{ptype}" is saved as "{name}" with')
def save_template_put_body(context, ptype, name):
    """A complete PUT body built from the stored template, with the changes of the doc string applied:
    keys replace top-level fields; 'documentChanges' maps a document name to fields to change;
    'addDocumentTemplates' appends new document templates; 'removeDocuments' drops names."""
    t = domain.read_template(context.w.templates[ptype])
    changes = json.loads(R(context, context.text)) if context.text else {}
    docs = []
    for d in t.get("documentTemplates", []):
        if d.get("name") in changes.get("removeDocuments", []):
            continue
        body = {k: d[k] for k in ("id", "name", "description", "mandatory", "type") if k in d}
        body["mimeType"] = {"id": d["mimeType"]["id"]}
        body.update(changes.get("documentChanges", {}).get(d.get("name"), {}))
        docs.append(body)
    for spec in changes.get("addDocumentTemplates", []):
        docs.append(domain.document_template_body(spec))
    put = {"participantType": {"id": t["participantType"]["id"]}, "description": t.get("description", "x"),
           "documentTemplates": docs, "identityAttributes": t.get("identityAttributes", []),
           "expirationTimeframe": t.get("expirationTimeframe"),
           "expirationTimeframeTimeUnit": t.get("expirationTimeframeTimeUnit")}
    if t.get("applicationInstructions") is not None:
        put["applicationInstructions"] = t["applicationInstructions"]
    for k, v in changes.items():
        if k not in ("documentChanges", "addDocumentTemplates", "removeDocuments"):
            if v is None:
                put.pop(k, None)
            else:
                put[k] = v
    context.w.vars[name] = json.dumps(put)


@step('"{user}" sends PUT for the template of "{ptype}" with the saved body "{name}"')
def put_template_saved(context, user, ptype, name):
    tid = context.w.templates[ptype]
    _keep(context, http.call(R(context, user), "PUT", f"/v1/onboardingProcedureTemplates/{tid}",
                             json.loads(context.w.vars[name])))


@step('"{user}" sends PUT for the template of "{ptype}" with the saved body "{name}" to the {backend} backend')
def put_template_saved_backend(context, user, ptype, name, backend):
    tid = context.w.templates[ptype]
    _keep(context, http.call(R(context, user), "PUT", f"/v1/onboardingProcedureTemplates/{tid}",
                             json.loads(context.w.vars[name]), backend=backend))


@step('the template body for "{ptype}" is saved as "{name}" with')
def save_template_post_body(context, ptype, name):
    """A complete POST body (standard content) with the doc string's top-level changes applied."""
    overrides = json.loads(R(context, context.text)) if context.text else {}
    removed = [k for k, v in overrides.items() if v is None]
    body = domain.template_body(context.w, ptype, {k: v for k, v in overrides.items() if v is not None})
    for k in removed:
        body.pop(k, None)
    context.w.vars[name] = json.dumps(body)


@step('the template body for "{ptype}" is saved as "{name}"')
def save_template_post_body_plain(context, ptype, name):
    context.w.vars[name] = json.dumps(domain.template_body(context.w, ptype))


@step('"{user}" sends POST of the saved template body "{name}"')
def post_template_saved(context, user, name):
    _keep(context, http.call(R(context, user), "POST", "/v1/onboardingProcedureTemplates",
                             json.loads(context.w.vars[name])))
    if context.w.resp.status_code == 201:
        body = context.w.resp.json()
        ptype = (body.get("participantType") or {}).get("value") or json.loads(context.w.vars[name])["participantType"].get("value")
        if ptype:
            context.w.templates[ptype] = body["id"]


@step('"{user}" sends POST of the saved template body "{name}" to the {backend} backend')
def post_template_saved_backend(context, user, name, backend):
    _keep(context, http.call(R(context, user), "POST", "/v1/onboardingProcedureTemplates",
                             json.loads(context.w.vars[name]), backend=backend))


# ---------------------------------------------------------------- MIME types and identity attributes

@step('a new MIME type "{alias}"')
def new_mime(context, alias):
    """A MIME type of its own: a supported value that is not managed yet; removed after the scenario."""
    managed = {m.get("value") for m in domain.list_mime_types()}
    r = http.ok(http.call(domain.MANAGER, "GET", "/v1/mimeTypes/supported"), 200)
    candidates = [v for v in r.json() if v not in managed and "/" in v]
    assert candidates, "no supported MIME value left that is not managed yet"
    value = candidates[len(context.w.rid) % len(candidates)] if len(candidates) < 50 else candidates[
        int(context.w.rid[:6], 16) % len(candidates)]
    created = http.ok(http.call(domain.MANAGER, "POST", "/v1/mimeTypes",
                                {"value": value, "description": f"Test MIME {context.w.rid}"}), 201).json()
    context.w.objs[alias] = created

    def remove():
        http.call(domain.MANAGER, "DELETE", f"/v1/mimeTypes/{created['id']}")
        domain.forget_mime(value)
    context.w.cleanups.append(remove)


@step('a supported MIME value that is not managed yet is saved as "{name}"')
def free_mime_value(context, name):
    managed = {m.get("value") for m in domain.list_mime_types()}
    r = http.ok(http.call(domain.MANAGER, "GET", "/v1/mimeTypes/supported"), 200)
    candidates = [v for v in r.json() if v not in managed and "/" in v]
    assert candidates, "no supported MIME value left"
    value = candidates[int(context.w.rid[:6], 16) % len(candidates)]
    context.w.vars[name] = value

    def remove():
        for m in domain.list_mime_types():
            if m.get("value") == value:
                http.call(domain.MANAGER, "DELETE", f"/v1/mimeTypes/{m['id']}")
        domain.forget_mime(value)
    context.w.cleanups.append(remove)


@step('the MIME type "{value}" is managed')
def mime_managed(context, value):
    context.w.vars["MIMEID"] = domain.ensure_mime(R(context, value))


@step('I save identity attribute code number {n:d} as "{name}"')
def save_ia(context, n, name):
    context.w.vars[name] = config.IDENTITY_ATTRIBUTE_CODES[n - 1]


# ---------------------------------------------------------------- validation rules and the validator

@step('the template has a presence check rule "{alias}" on "{doc}" that is required and not for approval')
def presence_required(context, alias, doc):
    domain.create_rule(context.w, alias, {"type": "presence", "document": R(context, doc), "required": True})


@step('the template has a presence check rule "{alias}" on "{doc}" that is not required and not for approval')
def presence_optional(context, alias, doc):
    domain.create_rule(context.w, alias, {"type": "presence", "document": R(context, doc), "required": False})


@step('the template has a presence check rule "{alias}" on "{doc}" that is required and for approval')
def presence_required_approval(context, alias, doc):
    domain.create_rule(context.w, alias, {"type": "presence", "document": R(context, doc), "required": True,
                                          "forApproval": True})


@step('the template has a presence check rule "{alias}" on "{doc}" that is not required and for approval')
def presence_optional_approval(context, alias, doc):
    domain.create_rule(context.w, alias, {"type": "presence", "document": R(context, doc), "required": False,
                                          "forApproval": True})


@step('the template "{talias}" has a rule "{alias}"')
@step('the template has the rule "{alias}" made of')
@step('the template has a rule "{alias}"')
def template_rule(context, alias, talias=None):
    domain.create_rule(context.w, alias, json.loads(R(context, context.text)))


@step('the template of "{ptype}" has a rule "{alias}"')
def template_rule_of(context, ptype, alias):
    domain.create_rule(context.w, alias, json.loads(R(context, context.text)), context.w.templates[ptype])


@step('the body of the rule "{alias}" is saved as "{name}" with')
def save_rule_body(context, alias, name):
    """The full PUT body of an existing rule, rebuilt from its spec, with the doc string's changes."""
    rule = context.w.rules[alias]
    tid = rule["templateId"]
    body = http.ok(http.call(domain.MANAGER, "GET",
                             f"/v1/onboardingProcedureTemplates/{tid}/validationRules/{rule['id']}"), 200).json()
    for k in ("creationTimestamp", "updateTimestamp", "used"):
        body.pop(k, None)
    for k, v in json.loads(R(context, context.text)).items():
        if v is None:
            body.pop(k, None)
        else:
            body[k] = v
    context.w.vars[name] = json.dumps(body)


@step('the rule body "{name}" for "{alias}" is saved with')
def save_new_rule_body(context, name, alias):
    """The POST body of a rule (not created), from a rule spec in the doc string."""
    spec = json.loads(R(context, context.text))
    raw_overrides = spec.pop("body", {})
    body = domain.rule_body(context.w, alias, spec, context.w.current_template_id())
    for k, v in raw_overrides.items():
        if v is None:
            body.pop(k, None)
        else:
            body[k] = v
    context.w.vars[name] = json.dumps(body)


@step('"{user}" puts the rule "{alias}" with')
def put_rule_spec(context, user, alias):
    rule = context.w.rules[alias]
    spec = json.loads(R(context, context.text))
    spec.setdefault("name", rule["name"])
    body = domain.rule_body(context.w, alias, spec, rule["templateId"])
    body["id"] = rule["id"]
    _keep(context, http.call(R(context, user), "PUT",
                             f"/v1/onboardingProcedureTemplates/{rule['templateId']}/validationRules/{rule['id']}", body))


@step('the rule list of the template has the rule "{alias}" with "{field}" "{value}"')
def rule_list_has(context, alias, field, value):
    rule = context.w.rules[alias]
    body = http.ok(http.call(domain.MANAGER, "GET",
                             f"/v1/onboardingProcedureTemplates/{rule['templateId']}/validationRules"), 200).json()
    items = [r for r in body.get("content", []) if r.get("id") == rule["id"]]
    assert items, f"rule {alias} not in the list"
    got = as_text(get_path(items[0], field))
    assert got == R(context, value), f"{field} is {got}"


@step('the template has no rule named "{name}"')
def no_rule_named(context, name):
    tid = context.w.current_template_id()
    body = http.ok(http.call(domain.MANAGER, "GET", f"/v1/onboardingProcedureTemplates/{tid}/validationRules"), 200).json()
    n = R(context, name)
    assert not [r for r in body.get("content", []) if r.get("name") == n], f"rule {n} still listed"


@step('the template has {n:d} rules')
def template_rule_count(context, n):
    tid = context.w.current_template_id()
    body = http.ok(http.call(domain.MANAGER, "GET", f"/v1/onboardingProcedureTemplates/{tid}/validationRules"), 200).json()
    assert len(body.get("content", [])) == n, f"{len(body.get('content', []))} rules"


def _validator(context, key, outcome, delay=None):
    key = R(context, key)
    ids = stubs.install_validator(context.w.rid, key, outcome, context.w.mappings, delay_ms=delay,
                                  previous=context.w.validators.get(key))
    context.w.validators[key] = ids


@step('the validation service answers status {code:d} for "{key}" after {ms:d} ms')
def validator_status_delay(context, code, key, ms):
    _validator(context, key, str(code), ms)


@step('the validation service answers status {code:d} for "{key}"')
def validator_status(context, code, key):
    _validator(context, key, str(code))


@step('the validation service answers "{outcome}" for "{key}" after {ms:d} ms')
def validator_outcome_delay(context, outcome, key, ms):
    _validator(context, key, outcome, ms)


@step('the validation service answers "{outcome}" for "{key}"')
def validator_outcome(context, outcome, key):
    _validator(context, key, outcome)


# ---------------------------------------------------------------- requests

@step('"{user}" has created the onboarding request "{alias}"')
@step('"{user}" has an onboarding request "{alias}"')
def has_request(context, user, alias):
    domain.create_request(context.w, R(context, user), alias)


@step('{user:w} has an onboarding request "{alias}"')
def has_request_unquoted(context, user, alias):
    domain.create_request(context.w, user, alias)


@step('"{user}" has an onboarding request "{alias}" for "{ptype}"')
def has_request_type(context, user, alias, ptype):
    domain.create_request(context.w, R(context, user), alias, ptype=ptype)


@step('"{user}" has created an onboarding request for "{ptype}"')
def has_request_for(context, user, ptype):
    domain.create_request(context.w, R(context, user), "REQ", ptype=ptype)


@step('"{user}" has an onboarding request "{alias}" with the organisation "{org}"')
def has_request_org(context, user, alias, org):
    domain.create_request(context.w, R(context, user), alias, organization=R(context, org))


@step('"{user}" has an onboarding request "{alias}" in status "{status}"')
def has_request_status(context, user, alias, status):
    domain.drive_to(context.w, R(context, user), alias, status)


@step('{user:w} has an onboarding request "{alias}" in status "{status}"')
def has_request_status_unquoted(context, user, alias, status):
    domain.drive_to(context.w, user, alias, status)


@step('"{user}" has no onboarding request')
def has_no_request(context, user):
    user = R(context, user)
    for req in domain.all_requests():
        if (req.get("applicant") or {}).get("username") == user:
            domain.delete_request_any(req)


@step('the request created by the last call is remembered as "{alias}" of "{user}"')
def remember_created(context, alias, user):
    http.ok(context.w.resp, 201)
    domain.remember_request(context.w, alias, context.w.resp.json(), R(context, user))


@step('"{user}" has uploaded all mandatory documents of "{alias}"')
def uploaded_mandatory(context, user, alias):
    domain.upload_mandatory(context.w, R(context, user), alias)


@step('{user:w} has uploaded all mandatory documents of "{alias}"')
def uploaded_mandatory_unquoted(context, user, alias):
    domain.upload_mandatory(context.w, user, alias)


@step('"{user}" has uploaded all mandatory documents')
def uploaded_mandatory_last(context, user):
    domain.upload_mandatory(context.w, R(context, user), context.w.last_request)


@step('"{user}" uploads the file "{fixture}" as the document "{doc}" of "{alias}"')
def upload_file(context, user, fixture, doc, alias):
    _keep(context, domain.upload(context.w, R(context, user), alias, R(context, doc), fixture=fixture))


@step('"{user}" uploads {n:d} bytes of "{fixture}" as the document "{doc}" of "{alias}"')
def upload_sized(context, user, n, fixture, doc, alias):
    head = domain.fixture_bytes(fixture)
    data = (head + b"\n%" + b"0" * n)[:n] if n >= len(head) else head[:n]
    _keep(context, domain.upload(context.w, R(context, user), alias, R(context, doc), fixture=fixture, content=data))


@step('"{user}" uploads the document "{doc}" of "{alias}" with the filename "{filename}"')
def upload_filename(context, user, doc, alias, filename):
    _keep(context, domain.upload(context.w, R(context, user), alias, R(context, doc), filename=R(context, filename)))


@step('"{user}" uploads the document "{doc}" of "{alias}"')
def upload_doc(context, user, doc, alias):
    _keep(context, domain.upload(context.w, R(context, user), alias, R(context, doc)))


@step('"{user}" has uploaded the document "{doc}" of "{alias}"')
def uploaded_doc(context, user, doc, alias):
    http.ok(domain.upload(context.w, R(context, user), alias, R(context, doc)), 200)


@step('"{user}" has uploaded the file "{fixture}" as the document "{doc}" of "{alias}"')
def uploaded_file(context, user, fixture, doc, alias):
    http.ok(domain.upload(context.w, R(context, user), alias, R(context, doc), fixture=fixture), 200)


@step('"{user}" submits "{alias}"')
def submits(context, user, alias):
    _keep(context, domain.submit(context.w, R(context, user), alias))


@step('"{user}" has submitted "{alias}"')
def has_submitted(context, user, alias):
    http.ok(domain.submit(context.w, R(context, user), alias), 200)


@step('{user:w} has submitted "{alias}"')
def has_submitted_unquoted(context, user, alias):
    http.ok(domain.submit(context.w, user, alias), 200)


@step('"{user}" has approved "{alias}"')
def has_approved(context, user, alias):
    http.ok(http.call(R(context, user), "POST", f"/v1/onboardingRequests/{context.w.objs[alias]['id']}/approve"), 200)


@step('"{user}" has rejected "{alias}"')
def has_rejected(context, user, alias):
    http.ok(http.call(R(context, user), "POST", f"/v1/onboardingRequests/{context.w.objs[alias]['id']}/reject",
                      {"rejectionCause": f"Rejected {context.w.rid}"}), 200)


@step('"{user}" has requested a revision of "{alias}"')
def has_revision(context, user, alias):
    http.ok(http.call(R(context, user), "POST",
                      f"/v1/onboardingRequests/{context.w.objs[alias]['id']}/requestRevision"), 200)


@step('"{user}" has requested the additional document "{desc}" on "{alias}"')
def has_requested_doc(context, user, desc, alias):
    http.ok(http.call(R(context, user), "POST", f"/v1/onboardingRequests/{context.w.objs[alias]['id']}/documents",
                      {"description": R(context, desc), "mimeType": {"id": domain.ensure_mime("application/pdf")}}), 200)


@step('"{user}" has deleted the content of the document "{doc}" of "{alias}"')
def has_deleted_doc(context, user, doc, alias):
    req = domain.read_request(context.w, alias)
    d = domain.find_document(req, R(context, doc))
    http.ok(http.call(R(context, user), "DELETE", f"/v1/onboardingRequests/{req['id']}/documents/{d['id']}"), 204)


@step('"{user}" has set the identity attributes of "{alias}" to "{codes}"')
def has_set_attrs(context, user, alias, codes):
    body = [{"code": c.strip()} for c in R(context, codes).split(",") if c.strip()]
    http.ok(http.call(R(context, user), "PUT",
                      f"/v1/onboardingRequests/{context.w.objs[alias]['id']}/identityAttributes", body), 204)


@step('the request "{alias}" reaches status "{status}"')
def reaches_status(context, alias, status):
    domain.wait_status(context.w, alias, status)


@step('the request "{alias}" reaches one of the statuses "{csv}"')
def reaches_one_of(context, alias, csv):
    domain.wait_status(context.w, alias, [s.strip() for s in csv.split(",")])


@step('the request "{alias}" reaches status "{status}" within the expiry wait')
def reaches_status_expiry(context, alias, status):
    domain.wait_status(context.w, alias, status, wait=config.EXPIRY_WAIT)


@step('the request "{alias}" has status "{status}"')
def has_status(context, alias, status):
    got = domain.request_status(context.w, alias)
    assert got == status, f"status of {alias} is {got}, expected {status}"


@step('the request "{alias}" stays in status "{status}" for {n:d} seconds')
def stays_status(context, alias, status, n):
    deadline = time.time() + n
    while time.time() < deadline:
        got = domain.request_status(context.w, alias)
        assert got == status, f"status of {alias} changed to {got}"
        time.sleep(1)


@step('the request "{alias}" field "{path}" is "{value}"')
def request_field(context, alias, path, value):
    req = domain.read_request(context.w, alias)
    got = as_text(get_path(req, R(context, path)))
    assert got == R(context, value), f"{alias}.{path} is '{got}', expected '{R(context, value)}'"


@step('the request "{alias}" field "{path}" is absent')
def request_field_absent(context, alias, path):
    req = domain.read_request(context.w, alias)
    try:
        v = get_path(req, R(context, path))
    except (KeyError, IndexError, TypeError):
        return
    assert v is None, f"{alias}.{path} is present: {v}"


@step('the request "{alias}" field "{path}" is present')
def request_field_present(context, alias, path):
    req = domain.read_request(context.w, alias)
    v = get_path(req, R(context, path))
    assert v is not None, f"{alias}.{path} is null"


@step('I save the request "{alias}" field "{path}" as "{name}"')
def save_request_field(context, alias, path, name):
    context.w.vars[name] = as_text(get_path(domain.read_request(context.w, alias), R(context, path)))


@step('the request "{alias}" field "{path}" is still the saved "{name}"')
def request_field_saved(context, alias, path, name):
    got = as_text(get_path(domain.read_request(context.w, alias), R(context, path)))
    assert got == context.w.vars[name], f"{path} changed from {context.w.vars[name]} to {got}"


@step('the request "{alias}" field "{path}" differs from the saved "{name}"')
def request_field_changed(context, alias, path, name):
    got = as_text(get_path(domain.read_request(context.w, alias), R(context, path)))
    assert got != context.w.vars[name], f"{path} did not change ({got})"


@step('the document "{doc}" of "{alias}" has "{field}" "{value}"')
def document_field(context, doc, alias, field, value):
    d = domain.find_document(domain.read_request(context.w, alias), R(context, doc))
    got = as_text(get_path(d, field))
    assert got == R(context, value), f"document {doc}.{field} is '{got}'"


@step('the request "{alias}" has the document "{doc}"')
def has_document(context, alias, doc):
    domain.find_document(domain.read_request(context.w, alias), R(context, doc))


@step('the request "{alias}" has {n:d} documents')
def document_count(context, alias, n):
    req = domain.read_request(context.w, alias)
    assert len(req.get("documents", [])) == n, f"{len(req.get('documents', []))} documents"


@step('the content of the document "{doc}" of "{alias}" read by "{user}" is the file "{fixture}"')
def document_content(context, doc, alias, user, fixture):
    req = domain.read_request(context.w, alias)
    d = domain.find_document(req, R(context, doc))
    r = http.ok(http.call(R(context, user), "GET", f"/v1/onboardingRequests/{req['id']}/documents/{d['id']}"), 200)
    got = base64.b64decode(r.json().get("content") or "")
    assert got == domain.fixture_bytes(fixture), "stored content differs from the upload"


@step('the rule "{rule}" of "{alias}" has the execution status "{status}"')
def rule_exec_status(context, rule, alias, status):
    ex = domain.execution_of(context.w, alias, rule)
    assert ex is not None, f"no execution of rule {rule} in {alias}"
    got = ex.get("status")
    got = got.get("value") if isinstance(got, dict) else got
    assert got == status, f"execution of {rule} is {got}, expected {status}"


@step('the rule "{rule}" of "{alias}" reaches the execution status "{status}"')
def rule_exec_reaches(context, rule, alias, status):
    def check():
        ex = domain.execution_of(context.w, alias, rule)
        got = (ex or {}).get("status")
        got = got.get("value") if isinstance(got, dict) else got
        return got == status
    domain.poll(check, config.EVALUATION_WAIT, message=f"execution {status} of {rule}")


@step('the execution of the rule "{rule}" of "{alias}" has a remark')
def rule_exec_remark(context, rule, alias):
    ex = domain.execution_of(context.w, alias, rule)
    assert ex and ex.get("remarks"), f"no remark on {rule}: {ex}"


@step('"{alias}" has no execution of the rule "{rule}"')
def no_execution(context, alias, rule):
    assert domain.execution_of(context.w, alias, rule) is None, f"{alias} has an execution of {rule}"


@step('I save the execution end of the rule "{rule}" of "{alias}" as "{name}"')
def save_exec_end(context, rule, alias, name):
    ex = domain.execution_of(context.w, alias, rule)
    assert ex is not None, f"no execution of {rule}"
    context.w.vars[name] = as_text(ex.get("executionEnd"))


@step('the execution end of the rule "{rule}" of "{alias}" is still the saved "{name}"')
def exec_end_same(context, rule, alias, name):
    ex = domain.execution_of(context.w, alias, rule)
    assert as_text(ex.get("executionEnd")) == context.w.vars[name], "the execution ran again"


@step('"{user}" has added the comment "{text}"')
def has_comment(context, user, text):
    alias = context.w.last_request
    http.ok(http.call(R(context, user), "POST", f"/v1/onboardingRequests/{context.w.objs[alias]['id']}/comments",
                      {"content": R(context, text)}), 200)


@step('"{user}" has added the comment "{text}" to "{alias}"')
def has_comment_on(context, user, text, alias):
    http.ok(http.call(R(context, user), "POST", f"/v1/onboardingRequests/{context.w.objs[alias]['id']}/comments",
                      {"content": R(context, text)}), 200)


@step('{n:d} seconds have passed')
def seconds_passed(context, n):
    time.sleep(n)


@step('the request "{alias}" no longer exists')
def request_gone(context, alias):
    r = http.call(domain.NOTARY, "GET", f"/v1/onboardingRequests/{context.w.objs[alias]['id']}")
    assert r.status_code == 404, f"request {alias} still readable: {r.status_code}"


@step('the request "{alias}" still exists')
def request_exists(context, alias):
    r = http.call(domain.NOTARY, "GET", f"/v1/onboardingRequests/{context.w.objs[alias]['id']}")
    assert r.status_code == 200, f"request {alias} not readable: {r.status_code}"


@step('the request list of "{user}" has no request with the organisation "{org}"')
def list_lacks_org(context, user, org):
    """Proof that nothing was stored: the full list, compared on the client side (lesson of run 1)."""
    o = R(context, org).strip().lower()
    items = domain.all_requests(R(context, user))
    assert not [i for i in items if str(i.get("organization", "")).strip().lower() == o], f"a request {o} exists"


@step('the request list of "{user}" has {n:d} requests with the organisation "{org}"')
def list_count_org(context, user, n, org):
    o = R(context, org).strip().lower()
    items = domain.all_requests(R(context, user))
    got = len([i for i in items if str(i.get("organization", "")).strip().lower() == o])
    assert got == n, f"{got} requests named {o}"


@step('a valid credential id is saved as "{name}"')
def valid_credential(context, name):
    context.w.vars[name] = domain.credential_id(48)


@step('a base58 credential id of {n:d} bytes is saved as "{name}"')
def sized_credential(context, n, name):
    context.w.vars[name] = domain.credential_id(n)


@step('the current label of the status "{value}" is restored after the scenario')
def keep_label(context, value):
    statuses = http.ok(http.call("applicant1", "GET", "/v1/onboardingStatus"), 200).json()
    item = [s for s in statuses if s.get("value") == value][0]
    context.w.vars["STATUS_ID"] = item["id"]
    label = item.get("label")

    def restore():
        r = http.call(domain.MANAGER, "PATCH", f"/v1/onboardingStatus/{item['id']}", params={"label": label})
        assert r.status_code in (200, 204), f"label of {value} not restored: {r.status_code}"
        now = http.ok(http.call("applicant1", "GET", "/v1/onboardingStatus"), 200).json()
        back = [x for x in now if x.get("value") == value][0].get("label")
        assert back == label, f"label of {value} is still '{back}' after the restore"
    context.w.cleanups.append(restore)


@step('"{user}" sets the label of the status "{value}" to "{label}"')
def set_label(context, user, value, label):
    statuses = http.ok(http.call("applicant1", "GET", "/v1/onboardingStatus"), 200).json()
    item = [s for s in statuses if s.get("value") == value][0]
    _keep(context, http.call(R(context, user), "PATCH", f"/v1/onboardingStatus/{item['id']}",
                             params={"label": R(context, label)}))


@step('the request "{alias}" field "{path}" is not "{value}"')
def request_field_not(context, alias, path, value):
    req = domain.read_request(context.w, alias)
    try:
        got = as_text(get_path(req, R(context, path)))
    except (KeyError, IndexError, TypeError):
        return
    assert got != R(context, value), f"{alias}.{path} is '{got}'"


# ---------------------------------------------------------------- eIDAS

def _eidas_doc(context, alias, doc):
    req = domain.read_request(context.w, alias)
    return req, domain.find_document(req, R(context, doc))


@step('"{user}" fetches the eIDAS data into the document "{doc}" of "{alias}"')
def fetch_eidas(context, user, doc, alias):
    req, d = _eidas_doc(context, alias, doc)
    _keep(context, http.call(R(context, user), "POST",
                             f"/v1/onboardingRequests/{req['id']}/documents/{d['id']}/eidasAttributes"))


@step('"{user}" has fetched the eIDAS data into the document "{doc}" of "{alias}"')
def has_fetched_eidas(context, user, doc, alias):
    fetch_eidas(context, user, doc, alias)
    http.ok(context.w.resp, 204)


def _fetched_attributes(context, alias, doc):
    req, d = _eidas_doc(context, alias, doc)
    r = http.ok(http.call(domain.NOTARY, "GET",
                          f"/v1/onboardingRequests/{req['id']}/documents/{d['id']}/eidasAttributes"), 200)
    body = r.json()
    return body if isinstance(body, list) else body.get("content", [])


@step('I save an eIDAS attribute present in the document "{doc}" of "{alias}" as "{name}"')
def save_present_attribute(context, doc, alias, name):
    """Learns from a probe request which attributes the eIDAS stub of the stack returns (COVERAGE.md)."""
    items = [i for i in _fetched_attributes(context, alias, doc) if i.get("id") and str(i.get("value") or "")]
    assert items, "the fetched eIDAS document has no attribute with a value"
    item = items[0]
    context.w.vars[name] = item["id"]
    context.w.vars[name + "_VALUE"] = str(item["value"])
    context.w.vars[name + "_PT"] = str(item.get("personType") or "NATURAL_PERSON")


@step('I save an eIDAS attribute absent from the document "{doc}" of "{alias}" as "{name}"')
def save_absent_attribute(context, doc, alias, name):
    present = {i.get("id") for i in _fetched_attributes(context, alias, doc)}
    catalogue = http.ok(http.call(domain.MANAGER, "GET", "/v1/eidasAttributes"), 200).json()
    catalogue = catalogue if isinstance(catalogue, list) else catalogue.get("content", [])
    absent = [a for a in catalogue if a.get("id") not in present]
    assert absent, "every catalogue attribute is in the eIDAS document"
    context.w.vars[name] = absent[0]["id"]
    context.w.vars[name + "_PT"] = str(absent[0].get("personType") or "NATURAL_PERSON")


@step('I save the id of the first eIDAS attribute of the catalogue as "{name}"')
def save_first_attribute(context, name):
    catalogue = http.ok(http.call(domain.MANAGER, "GET", "/v1/eidasAttributes"), 200).json()
    catalogue = catalogue if isinstance(catalogue, list) else catalogue.get("content", [])
    assert catalogue, "the eIDAS attribute catalogue is empty"
    context.w.vars[name] = catalogue[0]["id"]
    context.w.vars[name + "_PT"] = str(catalogue[0].get("personType") or "NATURAL_PERSON")


# ---------------------------------------------------------------- not runnable in this stack (@wip)

@step('the retention period has passed')
def retention_passed(context):
    raise AssertionError("needs a retention period of seconds in the test stack (COVERAGE.md, question Q-T2)")


@step('the evaluation timeout has passed')
def evaluation_timeout_passed(context):
    raise AssertionError("needs an evaluation timeout of seconds in the test stack (COVERAGE.md, question Q-T1)")


@step('an unexpected error is forced in the eIDAS evaluation of "{alias}"')
def force_eidas_error(context, alias):
    raise AssertionError("no way to force an internal error of the eIDAS evaluation through the API (COVERAGE.md)")


@step('the request "{alias}" field "{path}" contains "{value}"')
def request_field_contains(context, alias, path, value):
    req = domain.read_request(context.w, alias)
    got = as_text(get_path(req, R(context, path)))
    assert R(context, value) in got, f"{alias}.{path} is '{got}'"


@step('the rule "{rule}" of "{alias}" has an execution status other than "{status}"')
def rule_exec_status_not(context, rule, alias, status):
    ex = domain.execution_of(context.w, alias, rule)
    assert ex is not None, f"no execution of rule {rule} in {alias}"
    got = ex.get("status")
    got = got.get("value") if isinstance(got, dict) else got
    assert got != status, f"execution of {rule} is still {status}"


@step('"{user}" puts the rule "{alias}" on the {backend} backend with')
def put_rule_backend(context, user, alias, backend):
    rule = context.w.rules[alias]
    spec = json.loads(R(context, context.text))
    spec.setdefault("name", rule["name"])
    body = domain.rule_body(context.w, alias, spec, rule["templateId"])
    body["id"] = rule["id"]
    _keep(context, http.call(R(context, user), "PUT",
                             f"/v1/onboardingProcedureTemplates/{rule['templateId']}/validationRules/{rule['id']}",
                             body, backend=backend))


@step('the request "{alias}" field "{path}" is the field "{field}" of the saved body "{name}"')
def request_field_saved_body(context, alias, path, field, name):
    want = as_text(get_path(json.loads(context.w.vars[name]), field))
    got = as_text(get_path(domain.read_request(context.w, alias), R(context, path)))
    assert got == want, f"{alias}.{path} is '{got}', the body sent '{want}'"
