"""Domain set-up and checks: templates, rules, requests, documents, the neighbours' stubs, mail and logs."""
import base64
import json
import time

from behave import step

from _shared import R, as_text, body_from, config, field
from onb import domain, logs, mail, stubs
from onb.http import call


def _ok(resp, *codes):
    return domain.ok(resp, *codes)


# ---------------------------------------------------------------- templates

@step('a fresh onboarding procedure template "{name:Q}" for "{ptype:Q}"')
def fresh_template(context, name, ptype):
    domain.fresh_template(context, R(context, ptype), name=R(context, name))


@step('a fresh onboarding procedure template "{name:Q}" for "{ptype:Q}" with')
def fresh_template_with(context, name, ptype):
    domain.fresh_template(context, R(context, ptype), overrides=body_from(context, context.text), name=R(context, name))


@step('the onboarding procedure template for "{ptype:Q}" has the standard configuration')
@step('the "{ptype:Q}" onboarding procedure template has the standard content')
@step('an onboarding procedure template exists for "{ptype:Q}"')
def standard_template(context, ptype):
    domain.fresh_template(context, R(context, ptype), name="T")


@step('no onboarding procedure template exists for "{ptype:Q}"')
def no_template(context, ptype):
    ptype = R(context, ptype)
    domain.purge_requests_of_type(ptype)
    old = domain.get_template_by_type(context, ptype)
    if old:
        _ok(call("manager1", "DELETE", f"/v1/onboardingProcedureTemplates/{old['id']}"), 204)
    context.current_ptype = ptype
    context.current_template = None
    context.templates.pop(ptype, None)


@step('the template "{tname:Q}" has a rule "{rname:Q}"')
def template_rule(context, tname, rname):
    tpl = context.saved[R(context, tname)]
    if context.current_template is None or context.current_template.get("id") != tpl.get("id"):
        context.current_template = tpl
    domain.create_rule(context, R(context, rname), body_from(context, context.text))


@step('the template has a rule "{rname:Q}"')
def current_template_rule(context, rname):
    domain.create_rule(context, R(context, rname), body_from(context, context.text))


@step('the template has a presence check rule "{rname:Q}" on "{doc:Q}" that is {req} and {appr}')
def presence_rule_short(context, rname, doc, req, appr):
    rname, doc = R(context, rname), R(context, doc)
    domain.create_rule(context, rname, {"type": "DOCUMENT_PRESENCE_CHECK", "document": doc,
                                        "required": req == "required", "forApproval": appr == "for approval"})


@step('the template has no rule named "{name:Q}"')
def template_has_no_rule(context, name):
    tid = context.current_template["id"]
    resp = _ok(call("manager1", "GET", f"/v1/onboardingProcedureTemplates/{tid}/validationRules"), 200)
    names = [r.get("name") for r in (resp.json or {}).get("content") or []]
    assert R(context, name) not in names, f"rule {name} still there: {names}"


@step('the template is read again')
def template_read_again(context):
    domain.reload_template(context)


# ---------------------------------------------------------------- MIME types

@step('the MIME type "{value:Q}" exists as "{name:Q}"')
def mime_exists(context, value, name):
    context.saved[R(context, name)] = domain.ensure_mime(context, R(context, value))


@step('a free supported MIME value is saved as "{name:Q}"')
def free_mime(context, name):
    value = domain.free_supported_mime()
    context.saved[R(context, name)] = {"value": value}

    def _cleanup():
        hit = domain.find_mime(value)
        if hit:
            call("manager1", "DELETE", f"/v1/mimeTypes/{hit['id']}")
    context.add_cleanup(_cleanup)


@step('a MIME type with a free supported value exists as "{name:Q}"')
def free_mime_created(context, name):
    free_mime(context, name)
    value = context.saved[R(context, name)]["value"]
    resp = _ok(call("manager1", "POST", "/v1/mimeTypes", body={"value": value, "description": f"test {context.rid}"}), 201)
    context.saved[R(context, name)] = resp.json


# ---------------------------------------------------------------- the validation stub (D22)

@step('the validation service answers status {code:d} for "{key:Q}"')
def validator_status(context, code, key):
    stubs.set_validator(context, R(context, key), status=code)


@step('the validation service answers status {code:d} without errors for "{key:Q}"')
def validator_status_plain(context, code, key):
    stubs.set_validator(context, R(context, key), status=code, body=stubs.VALIDATOR_BAD_REQUEST)


@step('the validation service answers "{outcome:Q}" for "{key:Q}"')
def validator_outcome(context, outcome, key):
    stubs.set_validator(context, R(context, key), outcome=outcome)


@step('the validation service answers "{outcome:Q}" for "{key:Q}" after {ms:d} ms')
def validator_outcome_delay(context, outcome, key, ms):
    stubs.set_validator(context, R(context, key), outcome=outcome, delay_ms=ms)


# ---------------------------------------------------------------- requests: set-up

@step('{user:U} has an onboarding request "{name:Q}"')
def has_request(context, user, name):
    domain.create_request(context, user, R(context, name))


@step('{user:U} has an onboarding request "{name:Q}" for "{ptype:Q}"')
def has_request_type(context, user, name, ptype):
    ptype = R(context, ptype)
    if ptype not in context.templates:
        domain.ensure_template(context, ptype)
    domain.create_request(context, user, R(context, name), ptype=ptype)


@step('{user:U} has an onboarding request "{name:Q}" for the organisation "{org:Q}"')
def has_request_org(context, user, name, org):
    domain.create_request(context, user, R(context, name), org=R(context, org))


@step('{user:U} has created an onboarding request for "{ptype:Q}"')
def has_created_request(context, user, ptype):
    ptype = R(context, ptype)
    if ptype not in context.templates:
        domain.ensure_template(context, ptype)
    domain.create_request(context, user, "R", ptype=ptype)


@step('{user:U} has created the onboarding request "{name:Q}"')
def has_created_named(context, user, name):
    domain.create_request(context, user, R(context, name))


@step('{user:U} has an onboarding request "{name:Q}" in status "{status:Q}"')
def has_request_status(context, user, name, status):
    domain.drive_to(context, user, R(context, name), R(context, status))


@step('{user:U} has uploaded all mandatory documents of "{name:Q}"')
def has_uploaded_all(context, user, name):
    domain.upload_all_mandatory(context, user, R(context, name))


@step('{user:U} has uploaded all mandatory documents')
def has_uploaded_all_last(context, user):
    domain.upload_all_mandatory(context, user, context.last_request_name)


@step('{user:U} has uploaded the document "{doc:Q}" of "{name:Q}"')
def has_uploaded_doc(context, user, doc, name):
    _ok(domain.upload(context, user, R(context, name), R(context, doc)), 200)


@step('{user:U} has submitted "{name:Q}"')
def has_submitted(context, user, name):
    _ok(domain.submit(context, user, R(context, name)), 200)


@step('{user:U} has added the comment "{text:Q}"')
def has_comment_last(context, user, text):
    rid = context.last_request_id
    _ok(call(user, "POST", f"/v1/onboardingRequests/{rid}/comments", body={"content": R(context, text)}), 200)


@step('{user:U} has added the comment "{text:Q}" to "{name:Q}"')
def has_comment(context, user, text, name):
    rid = context.saved[R(context, name)]["id"]
    _ok(call(user, "POST", f"/v1/onboardingRequests/{rid}/comments", body={"content": R(context, text)}), 200)


@step('{user:U} has requested a revision of "{name:Q}"')
def has_revision(context, user, name):
    rid = context.saved[R(context, name)]["id"]
    _ok(call(user, "POST", f"/v1/onboardingRequests/{rid}/requestRevision"), 200)


@step('{user:U} has approved "{name:Q}"')
def has_approved(context, user, name):
    rid = context.saved[R(context, name)]["id"]
    _ok(call(user, "POST", f"/v1/onboardingRequests/{rid}/approve"), 200)


@step('{user:U} has rejected "{name:Q}" with the cause "{cause:Q}"')
def has_rejected(context, user, name, cause):
    rid = context.saved[R(context, name)]["id"]
    _ok(call(user, "POST", f"/v1/onboardingRequests/{rid}/reject", body={"rejectionCause": R(context, cause)}), 200)


@step('{user:U} has requested an additional document "{desc:Q}" on "{name:Q}"')
def has_requested_doc(context, user, desc, name):
    rid = context.saved[R(context, name)]["id"]
    pdf = domain.ensure_mime(context, "application/pdf")
    _ok(call(user, "POST", f"/v1/onboardingRequests/{rid}/documents",
             body={"description": R(context, desc), "mimeType": {"id": pdf["id"]}}), 200)


@step('{user:U} has set the identity attributes of "{name:Q}" to "{codes:Q}"')
def has_set_attributes(context, user, name, codes):
    rid = context.saved[R(context, name)]["id"]
    body = [{"code": c.strip()} for c in R(context, codes).split(",") if c.strip()]
    _ok(call(user, "PUT", f"/v1/onboardingRequests/{rid}/identityAttributes", body=body), 204)


@step('{user:U} has no onboarding request')
def has_no_request(context, user):
    domain.remove_requests_of(context, user)


@step('{user:U} has fetched the eIDAS attributes into the document "{doc:Q}" of "{name:Q}"')
def has_fetched_eidas(context, user, doc, name):
    rid = context.saved[R(context, name)]["id"]
    did = domain.document_id(context, R(context, name), R(context, doc))
    _ok(call(user, "POST", f"/v1/onboardingRequests/{rid}/documents/{did}/eidasAttributes"), 204)


@step('the eIDAS attributes that the eIDAS stub gives {user:U} are saved as "{name:Q}"')
def eidas_probe(context, user, name):
    """Probe: a throw-away request of the user with the current template's EIDAS document, one fetch, one
    read, then the probe is deleted. Tells the scenario which attributes and values the build's eIDAS stub
    returns, so eIDAS rules can be written that pass or fail on purpose."""
    tpl = context.current_template
    eidas_doc = next((d for d in tpl.get("documentTemplates") or [] if d.get("type") == "EIDAS"), None)
    assert eidas_doc, "the current template has no EIDAS document template"
    probe = domain.create_request(context, user, "EIDAS-PROBE", org=f"Probe {context.rid}")
    did = domain.document_id(context, "EIDAS-PROBE", eidas_doc["name"])
    _ok(call(user, "POST", f"/v1/onboardingRequests/{probe['id']}/documents/{did}/eidasAttributes"), 204)
    attrs = _ok(call(user, "GET", f"/v1/onboardingRequests/{probe['id']}/documents/{did}/eidasAttributes"), 200).json
    _ok(call(user, "DELETE", f"/v1/onboardingRequests/{probe['id']}"), 204)
    assert attrs, "the eIDAS stub gave no attribute"
    with_value = [a for a in attrs if isinstance(a.get("value"), str) and len(a.get("value")) >= 2]
    assert with_value, f"no attribute with a text value: {attrs}"
    present_ids = {a.get("id") for a in attrs} | {a.get("uri") for a in attrs}
    absent = next((a for a in domain.eidas_catalogue(context)
                   if a.get("id") not in present_ids and a.get("uri") not in present_ids
                   and a.get("personType") == with_value[0].get("personType")), None)
    context.saved[R(context, name)] = {
        "all": attrs, "present": with_value[0], "presentName": with_value[0].get("friendlyName"),
        "presentValue": with_value[0]["value"], "presentPart": with_value[0]["value"][:2],
        "absent": absent, "absentName": (absent or {}).get("friendlyName"),
    }


# ---------------------------------------------------------------- requests: actions

def _rid(context, name):
    return context.saved[R(context, name)]["id"]


@step('{user:U} uploads "{fixture:Q}" as the document "{doc:Q}" of "{name:Q}"')
def upload_fixture(context, user, fixture, doc, name):
    context.response = domain.upload(context, user, R(context, name), R(context, doc),
                                     content=domain.fixture_bytes(R(context, fixture)))


@step('{user:U} uploads "{fixture:Q}" as the document "{doc:Q}" of "{name:Q}" with the file name "{fname:Q}"')
def upload_fixture_name(context, user, fixture, doc, name, fname):
    context.response = domain.upload(context, user, R(context, name), R(context, doc),
                                     content=domain.fixture_bytes(R(context, fixture)), filename=R(context, fname))


@step('{user:U} uploads the document "{doc:Q}" of "{name:Q}"')
def upload_default(context, user, doc, name):
    context.response = domain.upload(context, user, R(context, name), R(context, doc))


@step('{user:U} submits "{name:Q}"')
def submit(context, user, name):
    context.response = domain.submit(context, user, R(context, name))


@step('{user:U} approves "{name:Q}"')
def approve(context, user, name):
    context.response = call(user, "POST", f"/v1/onboardingRequests/{_rid(context, name)}/approve")


@step('{user:U} rejects "{name:Q}" with the cause "{cause:Q}"')
def reject(context, user, name, cause):
    context.response = call(user, "POST", f"/v1/onboardingRequests/{_rid(context, name)}/reject",
                            body={"rejectionCause": R(context, cause)})


@step('{user:U} requests a revision of "{name:Q}"')
def request_revision(context, user, name):
    context.response = call(user, "POST", f"/v1/onboardingRequests/{_rid(context, name)}/requestRevision")


@step('{user:U} retries the failed rules of "{name:Q}"')
def retry_failed(context, user, name):
    context.response = call(user, "POST", f"/v1/onboardingRequests/{_rid(context, name)}/evaluateFaultRules")


@step('{user:U} deletes "{name:Q}"')
def delete_request(context, user, name):
    context.response = call(user, "DELETE", f"/v1/onboardingRequests/{_rid(context, name)}")


@step('{user:U} reads "{name:Q}"')
def read_request(context, user, name):
    context.response = call(user, "GET", f"/v1/onboardingRequests/{_rid(context, name)}")


@step('{user:U} adds the comment "{text:Q}" to "{name:Q}"')
def add_comment(context, user, text, name):
    context.response = call(user, "POST", f"/v1/onboardingRequests/{_rid(context, name)}/comments",
                            body={"content": R(context, text)})


@step('{user:U} creates an onboarding request "{name:Q}" for the organisation "{org:Q}"')
def create_for_org(context, user, name, org):
    body = domain.create_body(context, R(context, name), org=R(context, org))
    context.response = call(user, "POST", "/tier1/v2/onboardingRequests", body=body)
    if context.response.status == 201:
        domain.remember_request(context, R(context, name), context.response.json, user)


@step('{user:U} creates an onboarding request "{name:Q}"')
def create_named(context, user, name):
    body = domain.create_body(context, R(context, name))
    context.response = call(user, "POST", "/tier1/v2/onboardingRequests", body=body)
    if context.response.status == 201:
        domain.remember_request(context, R(context, name), context.response.json, user)


# ---------------------------------------------------------------- requests: checks

@step('the request "{name:Q}" reaches status "{status:Q}"')
def reaches(context, name, status):
    got = domain.wait_status(context, R(context, name), R(context, status))
    assert got == R(context, status), f"request {name} is {got}: {domain.dump(context.saved[R(context, name)])}"


@step('the request "{name:Q}" reaches status "{status:Q}" within the job wait')
def reaches_job(context, name, status):
    got = domain.wait_status(context, R(context, name), R(context, status), timeout=config.JOB_WAIT)
    assert got == R(context, status), f"request {name} is {got} after {config.JOB_WAIT} s"


@step('the request "{name:Q}" leaves the status "{status:Q}"')
def leaves(context, name, status):
    got = domain.wait_status(context, R(context, name), None, leave=R(context, status))
    assert got != R(context, status), f"request {name} is still {got}"


@step('the request "{name:Q}" has the status "{status:Q}"')
def has_status(context, name, status):
    got = domain.status_of(context, R(context, name))
    assert got == R(context, status), f"request {name} is {got}"


@step('the request "{name:Q}" stays in status "{status:Q}" for {n:d} seconds')
def stays(context, name, status, n):
    deadline = time.time() + n
    while time.time() < deadline:
        got = domain.status_of(context, R(context, name))
        assert got == R(context, status), f"request {name} moved to {got}"
        time.sleep(1)


@step('the request "{name:Q}" field "{path:Q}" is "{value:Q}"')
def req_field(context, name, path, value):
    req = domain.read_request(context, R(context, name))
    got = as_text(field(req, R(context, path)))
    assert got == R(context, value), f"{path} is {got!r}, expected {R(context, value)!r}"


@step('the request "{name:Q}" field "{path:Q}" contains "{text:Q}" ignoring case')
def req_field_contains(context, name, path, text):
    req = domain.read_request(context, R(context, name))
    got = as_text(field(req, R(context, path)))
    assert R(context, text).lower() in got.lower(), f"{path} is {got!r}"


@step('the request "{name:Q}" field "{path:Q}" is present')
def req_field_present(context, name, path):
    # A UI action may store the field a moment after the page reacts: poll a short while, then fail as an
    # assertion (not an error) that names the field.
    deadline = time.time() + 10
    while True:
        req = domain.read_request(context, R(context, name))
        try:
            if field(req, R(context, path)) is not None:
                return
        except (KeyError, IndexError, TypeError):
            pass
        if time.time() >= deadline:
            raise AssertionError(f"{path} is absent or null in request {name}")
        time.sleep(1)


@step('the request "{name:Q}" field "{path:Q}" is absent')
def req_field_absent(context, name, path):
    req = domain.read_request(context, R(context, name))
    try:
        value = field(req, R(context, path))
    except KeyError:
        return
    raise AssertionError(f"{path} is present: {value!r}")


@step('the document "{doc:Q}" of "{name:Q}" has content')
def doc_has_content(context, doc, name):
    d = domain.find_document(domain.read_request(context, R(context, name)), R(context, doc))
    assert d and d.get("hasContent") is True, f"document {doc}: {d}"


@step('the document "{doc:Q}" of "{name:Q}" has no content')
def doc_no_content(context, doc, name):
    d = domain.find_document(domain.read_request(context, R(context, name)), R(context, doc))
    assert d and d.get("hasContent") is False, f"document {doc}: {d}"


@step('the request "{name:Q}" has a document "{doc:Q}"')
def has_doc(context, name, doc):
    d = domain.find_document(domain.read_request(context, R(context, name)), R(context, doc))
    assert d, f"no document {doc}"


@step('the request "{name:Q}" has {n:d} documents')
def doc_count(context, name, n):
    docs = domain.read_request(context, R(context, name)).get("documents") or []
    assert len(docs) == n, f"{len(docs)} documents"


@step('the rule "{rule:Q}" of "{name:Q}" has the execution status "{st:Q}"')
def rule_status(context, rule, name, st):
    rule_name = context.saved["rule:" + R(context, rule)]["name"] if ("rule:" + R(context, rule)) in context.saved \
        else R(context, rule)
    ex = domain.rule_execution(domain.read_request(context, R(context, name)), rule_name)
    assert ex and ex.get("status") == R(context, st), f"execution of {rule_name}: {ex}"


@step('the rule "{rule:Q}" of "{name:Q}" reaches the execution status "{st:Q}"')
def rule_reaches(context, rule, name, st):
    key = "rule:" + R(context, rule)
    rule_name = context.saved[key]["name"] if key in context.saved else R(context, rule)
    deadline = time.time() + config.EVAL_WAIT
    while True:
        ex = domain.rule_execution(domain.read_request(context, R(context, name)), rule_name)
        if (ex and ex.get("status") == R(context, st)) or time.time() >= deadline:
            break
        time.sleep(0.5)
    assert ex and ex.get("status") == R(context, st), f"execution of {rule_name}: {ex}"


@step('the request "{name:Q}" has no execution of the rule "{rule:Q}"')
def no_execution(context, name, rule):
    key = "rule:" + R(context, rule)
    rule_name = context.saved[key]["name"] if key in context.saved else R(context, rule)
    ex = domain.rule_execution(domain.read_request(context, R(context, name)), rule_name)
    assert ex is None, f"the request has an execution of {rule_name}: {ex}"


@step('the rule execution "{rule:Q}" of "{name:Q}" has a remark')
def rule_remark(context, rule, name):
    key = "rule:" + R(context, rule)
    rule_name = context.saved[key]["name"] if key in context.saved else R(context, rule)
    ex = domain.rule_execution(domain.read_request(context, R(context, name)), rule_name)
    assert ex and ex.get("remarks"), f"no remark on {rule_name}: {ex}"


@step('the request "{name:Q}" no longer exists')
def gone(context, name):
    resp = call("notary1", "GET", f"/v1/onboardingRequests/{_rid(context, name)}")
    assert resp.status == 404, f"request still readable: {resp!r}"


@step('the request "{name:Q}" still exists')
def still_there(context, name):
    resp = call("notary1", "GET", f"/v1/onboardingRequests/{_rid(context, name)}")
    assert resp.status == 200, f"request not readable: {resp!r}"


@step('the request "{name:Q}" no longer exists within the job wait')
def gone_later(context, name):
    deadline = time.time() + config.JOB_WAIT
    while True:
        resp = call("notary1", "GET", f"/v1/onboardingRequests/{_rid(context, name)}")
        if resp.status == 404 or time.time() >= deadline:
            break
        time.sleep(3)
    assert resp.status == 404, f"request still readable after {config.JOB_WAIT} s: {resp!r}"


@step('the request list of {user:U} has no request with the organisation "{org:Q}"')
def list_lacks_org(context, user, org):
    """'Nothing was stored': list without a filter and compare client-side (lessons_from_run1)."""
    org = R(context, org)
    orgs = [r.get("organization") for r in domain.list_requests(user)]
    assert org not in orgs, f"a request with organisation {org} exists"


@step('the request list of {user:U} has {n:d} requests with the organisation "{org:Q}"')
def list_count_org(context, user, n, org):
    org = R(context, org)
    got = sum(1 for r in domain.list_requests(user) if (r.get("organization") or "").lower() == org.lower())
    assert got == n, f"{got} requests with organisation {org}"


# ---------------------------------------------------------------- neighbours: failures and journal

@step('I mark the stub journal')
def mark(context):
    stubs.journal_mark(context)


@step('the Identity Provider answers participant creation with status {code:d}')
def idp_status(context, code):
    stubs.fail_participant_creation(context, status=code)


@step('the Identity Provider is unreachable for participant creation')
def idp_down(context):
    stubs.fail_participant_creation(context, fault="CONNECTION_RESET_BY_PEER")


@step('the Security Attributes Provider answers the attribute assignment with status {code:d}')
def sap_status(context, code):
    stubs.fail_attribute_assignment(context, status=code)


@step('the Security Attributes Provider is unreachable for the attribute assignment')
def sap_down(context):
    stubs.fail_attribute_assignment(context, fault="CONNECTION_RESET_BY_PEER")


PATTERNS = {
    "participant creation": ("POST", r".*/participants"),
    "participant deletion": ("DELETE", r".*/participants/[^/]+"),
    "attribute assignment": ("PUT", r".*/participants/[^/]+/identityAttributes"),
    # D78 credential feature (UI scenarios of ui_credentials.feature)
    "CSR upload": ("PUT", r".*/participants/[^/]+/csr"),
    "credential creation": ("POST", r".*/participants/[^/]+/credentials"),
    "credential read": ("GET", r".*/credentials/[^/]+"),
}


@step('the Identity Provider received {n:d} {what} calls since the mark')
@step('the Identity Provider received {n:d} {what} call since the mark')
@step('the Security Attributes Provider received {n:d} {what} calls since the mark')
@step('the Security Attributes Provider received {n:d} {what} call since the mark')
def neighbour_calls(context, n, what):
    method, pattern = PATTERNS[what]
    found = stubs.calls_since_mark(context, method, pattern, expect_some=n > 0)
    assert len(found) == n, f"{len(found)} {what} calls since the mark"


@step('the last attribute assignment since the mark carries the codes "{codes:Q}"')
def assignment_codes(context, codes):
    found = stubs.calls_since_mark(context, *PATTERNS["attribute assignment"])
    assert found, "no attribute assignment call"
    body = json.loads(found[0]["request"].get("body") or "[]")
    got = sorted(str(i.get("code") or i.get("id")) for i in body)
    want = sorted(c.strip() for c in R(context, codes).split(","))
    assert got == want, f"assigned {got}, expected {want}"


@step('the validation service received {n:d} calls for "{key:Q}" since the mark')
@step('the validation service received {n:d} call for "{key:Q}" since the mark')
def validator_calls(context, n, key):
    path = stubs.validation_path(context, R(context, key)) + "/v1/validate"
    found = stubs.calls_since_mark(context, "POST", path.replace(".", r"\."), expect_some=n > 0)
    assert len(found) == n, f"{len(found)} validation calls for {key}"


@step('the validation call for "{key:Q}" carries a client-credentials token of "{client:Q}"')
def validator_token(context, key, client):
    path = stubs.validation_path(context, R(context, key)) + "/v1/validate"
    found = stubs.find_requests("POST", path.replace(".", r"\."))
    assert found, f"no validation call for {key}"
    auth_header = (found[0]["request"].get("headers") or {}).get("Authorization") or ""
    assert auth_header.startswith("Bearer "), f"no bearer token: {auth_header!r}"
    payload = auth_header[7:].split(".")[1]
    claims = json.loads(base64.urlsafe_b64decode(payload + "=" * (-len(payload) % 4)))
    who = claims.get("azp") or claims.get("client_id") or claims.get("clientId")
    assert who == client, f"token of {who}, claims {claims}"


@step('the validation call for "{key:Q}" sends the document name and its content in base64')
def validator_payload(context, key):
    path = stubs.validation_path(context, R(context, key)) + "/v1/validate"
    found = stubs.find_requests("POST", path.replace(".", r"\."))
    assert found, f"no validation call for {key}"
    body = json.loads(found[0]["request"].get("body") or "{}")
    assert body.get("documentName"), f"no documentName: {body}"
    base64.b64decode(body.get("documentContent") or "", validate=True)
    assert body.get("documentContent"), f"no documentContent: {body}"


# ---------------------------------------------------------------- mail (D20)

@step('an e-mail to {user:U} about "{name:Q}" arrives that mentions "{text:Q}"')
def mail_mentions(context, user, name, text):
    org = context.saved[R(context, name)]["organization"]
    hits = mail.find(config.email_of(user), must_contain=(org, R(context, text)))
    assert hits, f"no e-mail to {user} about {org} mentioning {text}"


@step('an e-mail to {user:U} about "{name:Q}" arrives that mentions "{text1:Q}" and "{text2:Q}"')
def mail_mentions2(context, user, name, text1, text2):
    org = context.saved[R(context, name)]["organization"]
    hits = mail.find(config.email_of(user), must_contain=(org, R(context, text1), R(context, text2)))
    assert hits, f"no e-mail to {user} about {org} mentioning {text1} and {text2}"


@step('an e-mail to {user:U} with the subject "{subject:Q}" arrives')
def mail_subject(context, user, subject):
    hits = mail.find(config.email_of(user), subject=R(context, subject))
    assert hits, f"no e-mail to {user} with subject {R(context, subject)}"


@step('every NOTARY gets an e-mail with the subject "{subject:Q}"')
def mail_notaries(context, subject):
    for user in ("notary1", "both1"):
        hits = mail.find(config.email_of(user), subject=R(context, subject))
        assert hits, f"no e-mail to {user} with subject {R(context, subject)}"


@step('no e-mail to {user:U} about "{name:Q}" with the subject "{subject:Q}" arrives within {n:d} seconds')
def mail_none(context, user, name, subject, n):
    hits = mail.find(config.email_of(user), subject=R(context, subject), wait=n)
    assert not hits, f"unexpected e-mail to {user}: {hits[0].get('Subject')}"


# ---------------------------------------------------------------- business log (D29)

def _log_find(context, op, req_id, actor=None):
    hits = logs.find(R(context, op), contains=(req_id,))
    assert hits, f"no business log line {op} for {req_id}"
    if actor:
        with_actor = [h for h in hits if logs.actor_of(h[1]) == actor]
        assert with_actor, f"business log line {op} for {req_id} has no actor {actor}: {hits[0][0][:400]}"
        hits = with_actor
    context.log_line = hits[-1]
    return hits


@step('the business log has a line "{op:Q}" for the request "{name:Q}" with the actor type "{actor:Q}"')
def log_line(context, op, name, actor):
    _log_find(context, op, context.saved[R(context, name)]["id"], actor)


@step('the business log has a line "{op:Q}" for the request "{name:Q}"')
def log_line_any(context, op, name):
    _log_find(context, op, context.saved[R(context, name)]["id"])


@step('the business log has a line "{op:Q}" for the saved request "{name:Q}" with the actor type "{actor:Q}"')
def log_line_saved(context, op, name, actor):
    _log_find(context, op, str(context.saved[R(context, name)]), actor)


@step('the business log has a line "{op:Q}" that contains "{text:Q}"')
def log_line_text(context, op, text):
    hits = logs.find(R(context, op), contains=(R(context, text),))
    assert hits, f"no business log line {op} containing {text}"
    context.log_line = hits[-1]


@step('that business log line carries the trace id "{trace:Q}"')
def log_trace(context, trace):
    raw = context.log_line[0]
    assert R(context, trace) in raw, f"trace id missing: {raw[:500]}"


@step('that business log line contains "{text:Q}"')
def log_contains(context, text):
    raw = context.log_line[0]
    assert R(context, text) in raw, f"'{R(context, text)}' missing: {raw[:500]}"


@step('that business log line does not contain "{text:Q}"')
def log_not_contains(context, text):
    raw = context.log_line[0]
    assert R(context, text) not in raw, f"'{R(context, text)}' present: {raw[:500]}"


@step('that business log line shows the move from "{old:Q}" to "{new:Q}"')
def log_move(context, old, new):
    raw = context.log_line[0]
    assert R(context, old) in raw and R(context, new) in raw, f"move {old} -> {new} missing: {raw[:500]}"
