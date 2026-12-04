"""Domain steps in the glossary's terms: onboarding procedure templates, validation
rules, onboarding requests and their states, documents, MIME types and stubs."""
import datetime
import os
import sys
import time

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))

from behave import given, step, then, when  # noqa: E402,F401

from lib import config, domain, stubs  # noqa: E402
from lib.client import TOKENS, SkipScenario, call, create_throwaway_user, delete_throwaway_user  # noqa: E402
from lib.stepsupport import resolve, send, skippable  # noqa: E402

STATUS_LABEL = {"IN_PROGRESS": "In progress", "EVALUATING": "Evaluating", "IN_REVIEW": "In review",
                "APPROVED": "Approved", "REJECTED": "Rejected"}


# ---------------------------------------------------------------- templates

def _tpl_state(context, ptype):
    if ptype not in context.templates:
        docs = {"Document A": True}
        if ptype == config.TYPE_EIDAS:
            docs["eIDAS Document"] = False
        context.templates[ptype] = {"docs": docs, "codes": None, "timeframe": 1000, "unit": "DAY",
                                    "instructions": ""}
    return context.templates[ptype]


def _apply(context, ptype):
    st = _tpl_state(context, ptype)
    codes = st["codes"] if st["codes"] is not None else [domain.sap_code(0)]
    tpl = domain.configure_template(ptype, st["docs"], codes, st["timeframe"], st["unit"], st["instructions"])
    context.vars["tpl:" + ptype] = tpl
    return tpl


def _template(context, ptype):
    return context.vars.get("tpl:" + ptype) or _apply(context, ptype)


@given('the onboarding procedure template for "{ptype:Q}" has the standard configuration')
def step_tpl_standard(context, ptype):
    _tpl_state(context, ptype)
    tpl = _apply(context, ptype)
    domain.deactivate_rules(tpl["id"])


@given('the onboarding procedure template for "{ptype:Q}" asks for the documents')
def step_tpl_docs(context, ptype):
    st = _tpl_state(context, ptype)
    st["docs"] = {resolve(context, row["name"]): row["mandatory"].strip() == "true" for row in context.table}
    tpl = _apply(context, ptype)
    domain.deactivate_rules(tpl["id"])


@given('the onboarding procedure template for "{ptype:Q}" has the application instructions "{text:QE}"')
def step_tpl_instructions(context, ptype, text):
    _tpl_state(context, ptype)["instructions"] = resolve(context, text).replace("\\n", "\n")
    _apply(context, ptype)


@given('the onboarding procedure template for "{ptype:Q}" has no application instructions')
def step_tpl_no_instructions(context, ptype):
    _tpl_state(context, ptype)["instructions"] = ""
    _apply(context, ptype)


@given('the onboarding procedure template for "{ptype:Q}" has the identity attributes "{codes:QE}"')
def step_tpl_codes(context, ptype, codes):
    _tpl_state(context, ptype)["codes"] = [c.strip() for c in resolve(context, codes).split(",") if c.strip()]
    _apply(context, ptype)


@given('the onboarding procedure template for "{ptype:Q}" has no identity attribute')
def step_tpl_no_codes(context, ptype):
    _tpl_state(context, ptype)["codes"] = []
    _apply(context, ptype)


@given('the onboarding procedure template for "{ptype:Q}" has the expiration timeframe {n:d} "{unit:Q}"')
def step_tpl_expiry(context, ptype, n, unit):
    st = _tpl_state(context, ptype)
    st["timeframe"], st["unit"] = n, unit
    _apply(context, ptype)


@given('no onboarding procedure template exists for "{ptype:Q}"')
def step_no_template(context, ptype):
    assert ptype == config.TYPE_LIFECYCLE, "only the lifecycle type %s may lose its template" % config.TYPE_LIFECYCLE
    domain.delete_template_if_present(ptype)
    assert domain.find_template(ptype) is None, "the template for %s could not be removed" % ptype
    context.cleanups.append(lambda: domain.delete_template_if_present(ptype))


@given('an onboarding procedure template exists for "{ptype:Q}" with the documents')
def step_lifecycle_template(context, ptype):
    """Create the lifecycle template from scratch (no request ever uses it)."""
    assert ptype == config.TYPE_LIFECYCLE
    domain.delete_template_if_present(ptype)
    docs = []
    for row in context.table:
        docs.append(domain.doc_template_body(resolve(context, row["name"]), row["mandatory"].strip() == "true",
                                             mime=row.get("mime") or "application/pdf",
                                             dtype=row.get("type") or "UPLOAD"))
    body = domain.template_body(ptype, docs, [], 10, "DAY", "")
    resp = domain.expect(call("POST", "/v1/onboardingProcedureTemplates", user=domain.MANAGER, body=body), 201)
    context.vars["tpl:" + ptype] = domain.get_template(resp.json["id"])
    context.cleanups.append(lambda: domain.delete_template_if_present(ptype))


@given('an onboarding procedure template exists for "{ptype:Q}"')
def step_template_exists(context, ptype):
    if ptype == config.TYPE_LIFECYCLE:
        domain.delete_template_if_present(ptype)
        body = domain.template_body(ptype, [domain.doc_template_body("Document A", True)], [], 10, "DAY", "")
        resp = domain.expect(call("POST", "/v1/onboardingProcedureTemplates", user=domain.MANAGER, body=body), 201)
        context.vars["tpl:" + ptype] = domain.get_template(resp.json["id"])
        context.cleanups.append(lambda: domain.delete_template_if_present(ptype))
    else:
        _template(context, ptype)


# ---------------------------------------------------------------- rules

def _doc_id(context, ptype, doc):
    tpl = _apply(context, ptype) if ptype != config.TYPE_LIFECYCLE else context.vars["tpl:" + ptype]
    return domain.template_doc_id(tpl, resolve(context, doc))


def _store_rule(context, name, resp):
    if not any(k.startswith("rule:") for k in context.vars):
        # Rules of this scenario must not be snapshotted into later scenarios' requests.
        def cleanup():
            for key, tpl in list(context.vars.items()):
                if key.startswith("tpl:") and isinstance(tpl, dict) and tpl.get("id"):
                    domain.deactivate_rules(tpl["id"])
        context.cleanups.insert(0, cleanup)
    context.vars["rule:" + name] = resp.json["id"]
    context.vars["rulebody:" + name] = resp.json


def _validation_stub(context, name, outcome):
    key = "%s-%s" % (context.rid, name)
    old = context.vars.pop("mapping:" + name, None)
    if old:
        stubs.remove_mapping(old)
    if outcome in ("SUCCESS", "REJECTED"):
        mid = stubs.validation_mapping(key, outcome=outcome)
    elif outcome == "an error":
        mid = stubs.validation_mapping(key, status=500, raw_body='{"error":"boom"}')
    elif outcome == "an invalid body":
        mid = stubs.validation_mapping(key, status=200, raw_body="not json")
    elif outcome == "slowly":
        mid = stubs.validation_mapping(key, outcome="SUCCESS", delay_ms=8000)
    elif outcome == "after the read timeout":
        mid = stubs.validation_mapping(key, outcome="SUCCESS", delay_ms=12000)
    elif outcome == "with a redirect":
        mid = stubs.add_mapping({"request": {"method": "POST", "urlPath": "/validation/" + key},
                                 "response": {"status": 302, "headers": {"Location": "https://localhost:8443/validation/elsewhere"}}})
    else:
        raise AssertionError("unknown validation outcome %r" % outcome)
    context.mappings.append(mid)
    context.vars["mapping:" + name] = mid
    return "%s/%s" % (config.VALIDATION_BASE, key)


@given('the template for "{ptype:Q}" has an active presence check rule "{name:Q}" on "{doc:Q}" with required {req:B} and auto approval {fa:B}')
def step_presence_rule(context, ptype, name, doc, req, fa):
    tpl = _template(context, ptype)
    body = domain.rule_body("DOCUMENT_PRESENCE_CHECK", name + "-" + context.rid, _doc_id(context, ptype, doc), req, fa)
    _store_rule(context, name, domain.create_rule(tpl["id"], body))


@given('the template for "{ptype:Q}" has an inactive presence check rule "{name:Q}" on "{doc:Q}"')
def step_inactive_rule(context, ptype, name, doc):
    tpl = _template(context, ptype)
    body = domain.rule_body("DOCUMENT_PRESENCE_CHECK", name + "-" + context.rid, _doc_id(context, ptype, doc),
                            True, False, active=False)
    _store_rule(context, name, domain.create_rule(tpl["id"], body))


@given('the template for "{ptype:Q}" has an active presence check rule "{name:Q}" on "{doc:Q}" that is valid only from tomorrow')
def step_future_rule(context, ptype, name, doc):
    tpl = _template(context, ptype)
    body = domain.rule_body("DOCUMENT_PRESENCE_CHECK", name + "-" + context.rid, _doc_id(context, ptype, doc),
                            True, False, valid_since=domain.iso(domain.now_utc() + datetime.timedelta(days=1)))
    _store_rule(context, name, domain.create_rule(tpl["id"], body))


@given('the template for "{ptype:Q}" has an active content check rule "{name:Q}" on "{doc:Q}" with required {req:B} and auto approval {fa:B}, and the validation service answers "{outcome:Q}"')
def step_content_rule(context, ptype, name, doc, req, fa, outcome):
    tpl = _template(context, ptype)
    uri = _validation_stub(context, name, outcome)
    body = domain.rule_body("DOCUMENT_CONTENT_CHECK", name + "-" + context.rid, _doc_id(context, ptype, doc), req, fa,
                            uri=uri)
    _store_rule(context, name, domain.create_rule(tpl["id"], body))


@given('the validation service now answers "{outcome:Q}" for the rule "{name:Q}"')
def step_validation_now(context, outcome, name):
    _validation_stub(context, name, outcome)


@given('the template for "{ptype:Q}" has an active composite rule "{name:Q}" with strategy "{strategy:Q}" over presence checks on "{docs:Q}"')
def step_composite_rule(context, ptype, name, strategy, docs):
    tpl = _template(context, ptype)
    children = [domain.child_body("DOCUMENT_PRESENCE_CHECK", "%s-c%d-%s" % (name, i, context.rid),
                                  _doc_id(context, ptype, d.strip()))
                for i, d in enumerate(docs.split(","))]
    body = domain.rule_body("COMPOSITE", name + "-" + context.rid, None, True, False, children=children,
                            strategy=strategy)
    _store_rule(context, name, domain.create_rule(tpl["id"], body))


# eIDAS rules depend on the attributes of the eIDAS test document the Tier 1 stub
# serves (D69); the suite reads them once through the API (fetch and read).

def _eidas_probe(context):
    cache = domain._cache
    if "eidas_probe" in cache:
        return cache["eidas_probe"]
    _tpl_state(context, config.TYPE_EIDAS)
    _apply(context, config.TYPE_EIDAS)
    domain.deactivate_rules(context.vars["tpl:" + config.TYPE_EIDAS]["id"])
    resp = domain.create_request("eidas1", config.TYPE_EIDAS, "Probe %s" % context.rid)
    rid = resp.json["id"]
    try:
        doc = domain.find_doc(resp.json, "eIDAS Document")
        domain.expect(call("POST", "/v1/onboardingRequests/%s/documents/%s/eidasAttributes" % (rid, doc["id"]),
                           user="eidas1"), 204)
        attrs = domain.expect(call("GET", "/v1/onboardingRequests/%s/documents/%s/eidasAttributes" % (rid, doc["id"]),
                                   user="eidas1"), 200).json
    finally:
        domain.delete_request_any(rid, "eidas1")
    catalogue = domain.expect(call("GET", "/v1/eidasAttributes", user=domain.MANAGER), 200).json
    present = [a for a in attrs if a.get("value")]
    present_ids = {a.get("id") for a in present}
    absent = [a for a in catalogue if a.get("id") not in present_ids]
    if not present or not absent:
        raise AssertionError("eIDAS test document gives no usable attributes: %s" % attrs)
    cache["eidas_probe"] = (present, absent)
    return cache["eidas_probe"]


def _eidas_rule(context, ptype, name, attr, condition, value=None, auto=False):
    tpl = _template(context, ptype)
    eidas = {"eidasPersonType": attr.get("personType") or "NATURAL_PERSON",
             "eidasAttribute": {"id": attr["id"]}, "eidasAttributeCondition": condition}
    if value is not None:
        eidas["eidasAttributeValue"] = value
    body = domain.rule_body("EIDAS", name + "-" + context.rid, _doc_id(context, ptype, "eIDAS Document"),
                            True, auto, eidas=eidas)
    _store_rule(context, name, domain.create_rule(tpl["id"], body))


@given('the template for "{ptype:Q}" has an active eIDAS rule "{name:Q}" requiring an attribute that the eIDAS document has')
def step_eidas_present(context, ptype, name):
    present, _ = _eidas_probe(context)
    _eidas_rule(context, ptype, name, present[0], "IS_PRESENT")


@given('the template for "{ptype:Q}" has an active eIDAS rule "{name:Q}" with auto approval requiring an attribute that the eIDAS document has')
def step_eidas_present_auto(context, ptype, name):
    present, _ = _eidas_probe(context)
    _eidas_rule(context, ptype, name, present[0], "IS_PRESENT", auto=True)


@given('the template for "{ptype:Q}" has an active eIDAS rule "{name:Q}" requiring an attribute that the eIDAS document lacks')
def step_eidas_absent(context, ptype, name):
    _, absent = _eidas_probe(context)
    _eidas_rule(context, ptype, name, absent[0], "IS_PRESENT")


@given('the template for "{ptype:Q}" has an active eIDAS rule "{name:Q}" requiring that an attribute contains a part of its value')
def step_eidas_contains(context, ptype, name):
    present, _ = _eidas_probe(context)
    attr = present[0]
    value = str(attr["value"])
    _eidas_rule(context, ptype, name, attr, "CONTAINS", value[1:-1] if len(value) > 2 else value)


@given('the template for "{ptype:Q}" has an active eIDAS rule "{name:Q}" requiring that an attribute contains a text it does not hold')
def step_eidas_not_contains(context, ptype, name):
    present, _ = _eidas_probe(context)
    _eidas_rule(context, ptype, name, present[0], "CONTAINS", "zz-not-there-" + context.rid)


@given('an eIDAS attribute id of the catalogue is kept as "{var:Q}"')
def step_eidas_attr_id(context, var):
    catalogue = domain.expect(call("GET", "/v1/eidasAttributes", user=domain.MANAGER), 200).json
    context.vars[var] = catalogue[0]["id"]
    context.vars[var + ":personType"] = catalogue[0].get("personType") or "NATURAL_PERSON"


@given('a valid rule of type "{kind:Q}" named "{name:Q}" on the document "{doc:Q}" of "{ptype:Q}" is kept as "{var:Q}"')
def step_rule_json(context, kind, name, doc, ptype, var):
    """A complete, valid rule body (not sent) for body-driven scenarios."""
    doc_id = _doc_id(context, ptype, doc)
    name = resolve(context, name)
    if kind == "DOCUMENT_CONTENT_CHECK":
        body = domain.rule_body(kind, name, doc_id, uri=resolve(context, "{VALIDATION:%s}" % name))
    elif kind == "COMPOSITE":
        kids = [domain.child_body("DOCUMENT_PRESENCE_CHECK", "%s-c%d" % (name, i), doc_id) for i in range(2)]
        body = domain.rule_body(kind, name, None, children=kids)
    elif kind == "EIDAS":
        catalogue = domain.expect(call("GET", "/v1/eidasAttributes", user=domain.MANAGER), 200).json
        body = domain.rule_body(kind, name, doc_id, eidas={
            "eidasPersonType": catalogue[0].get("personType") or "NATURAL_PERSON",
            "eidasAttribute": {"id": catalogue[0]["id"]}, "eidasAttributeCondition": "IS_PRESENT"})
    else:
        body = domain.rule_body(kind, name, doc_id)
    context.vars[var] = body


@step('"{user:Q}" sends {method:M} "{path:Q}" with the kept rule "{var:Q}" changed by')
def step_send_rule_changed(context, user, method, path, var):
    import copy
    import json
    body = copy.deepcopy(context.vars[var])
    for row in context.table:
        field, value = row["field"], resolve(context, row["value"])
        if value == "<absent>":
            body.pop(field, None)
        else:
            body[field] = json.loads(value)
    send(context, user, method, path, body=body)


@step('"{user:Q}" sends {method:M} "{path:Q}" with the kept rule "{var:Q}"')
def step_send_rule(context, user, method, path, var):
    send(context, user, method, path, body=context.vars[var])


# ---------------------------------------------------------------- requests

def _new_request(context, user, ptype, alias=None, org=None):
    user = resolve(context, user)
    n = len(context.reqs) + 1
    org = resolve(context, org) if org else "Org %s %d" % (context.rid, n)
    resp = domain.create_request(user, ptype, org, contact="contact-%s@example.org" % context.rid)
    alias = alias or ("main" if "main" not in context.reqs else "r%d" % n)
    context.reqs[alias] = {"id": resp.json["id"], "owner": user, "org": org}
    context.req_alias = alias
    context.created.append((resp.json["id"], user))
    return resp.json


@given('"{user:Q}" has created an onboarding request for "{ptype:Q}"')
@skippable
def step_created(context, user, ptype):
    _template(context, ptype)
    _new_request(context, user, ptype)


@given('"{user:Q}" has created an onboarding request "{alias:Q}" for "{ptype:Q}"')
@skippable
def step_created_alias(context, user, alias, ptype):
    _template(context, ptype)
    _new_request(context, user, ptype, alias=alias)


@given('"{user:Q}" has created an onboarding request "{alias:Q}" for "{ptype:Q}" with the organisation name "{org:Q}"')
@skippable
def step_created_org(context, user, alias, ptype, org):
    _template(context, ptype)
    _new_request(context, user, ptype, alias=alias, org=org)


@given('the onboarding request "{alias:Q}" is the current request')
def step_current(context, alias):
    assert alias in context.reqs, "unknown alias %s" % alias
    context.req_alias = alias


def _cur(context):
    return context.reqs[context.req_alias]


def _upload_valid(context, user, doc):
    req = domain.request_json(_cur(context)["id"])
    d = domain.find_doc(req, resolve(context, doc))
    mime = ((d.get("documentTemplate") or {}).get("mimeType") or d.get("mimeType") or {}).get("value")
    data, fname = domain.sample_for_mime(mime)
    context.resp = domain.upload(resolve(context, user), _cur(context)["id"], d["id"], data, fname)
    return context.resp


@given('"{user:Q}" has uploaded a valid file to the document "{doc:Q}"')
def step_uploaded_valid(context, user, doc):
    domain.expect(_upload_valid(context, user, doc), 200)


@step('"{user:Q}" uploads a valid file to the document "{doc:Q}"')
def step_upload_valid(context, user, doc):
    _upload_valid(context, user, doc)


@given('"{user:Q}" has uploaded all mandatory documents')
def step_upload_all(context, user):
    domain.fill_mandatory(resolve(context, user), _cur(context)["id"])


@step('"{user:Q}" uploads the fixture "{fixture:Q}" as "{filename:QE}" to the document "{doc:Q}"')
def step_upload_fixture(context, user, fixture, filename, doc):
    req = domain.request_json(_cur(context)["id"])
    d = domain.find_doc(req, resolve(context, doc))
    context.resp = domain.upload(resolve(context, user), _cur(context)["id"], d["id"],
                                 domain.fixture_bytes(fixture), resolve(context, filename))


@step('"{user:Q}" uploads a PDF of {size:d} bytes to the document "{doc:Q}"')
def step_upload_size(context, user, size, doc):
    req = domain.request_json(_cur(context)["id"])
    d = domain.find_doc(req, resolve(context, doc))
    head = domain.fixture_bytes("sample.pdf")
    data = head + b"\n%" + b"0" * max(0, size - len(head) - 2)
    context.resp = domain.upload(resolve(context, user), _cur(context)["id"], d["id"], data[:size], "big.pdf")


@given('"{user:Q}" has submitted the onboarding request')
def step_submitted(context, user):
    domain.expect(domain.submit(resolve(context, user), _cur(context)["id"]), 200)


@given('the NOTARY has requested a revision')
def step_revision(context):
    domain.expect(domain.request_revision(_cur(context)["id"]), 200)


@given('the NOTARY has approved the onboarding request')
def step_approved(context):
    domain.expect(domain.approve(_cur(context)["id"]), 200)


@given('the NOTARY has rejected the onboarding request with the cause "{cause:Q}"')
def step_rejected(context, cause):
    domain.expect(domain.reject(_cur(context)["id"], resolve(context, cause)), 200)


@given('"{user:Q}" has added the comment "{text:Q}"')
def step_commented(context, user, text):
    domain.expect(call("POST", "/v1/onboardingRequests/%s/comments" % _cur(context)["id"], user=resolve(context, user),
                       body={"content": resolve(context, text)}), 200)


@given('the NOTARY has requested an additional document "{desc:Q}" of MIME type "{mime:Q}"')
def step_additional(context, desc, mime):
    body = {"description": resolve(context, desc), "mimeType": {"id": domain.ensure_mime(mime)}}
    domain.expect(call("POST", "/v1/onboardingRequests/%s/documents" % _cur(context)["id"], user=domain.NOTARY,
                       body=body), 200)


@given('the NOTARY has set the identity attributes of the onboarding request to "{codes:QE}"')
def step_req_codes(context, codes):
    body = [{"code": c.strip()} for c in resolve(context, codes).split(",") if c.strip()]
    domain.expect(call("PUT", "/v1/onboardingRequests/%s/identityAttributes" % _cur(context)["id"],
                       user=domain.NOTARY, body=body), 204)


@given('"{user:Q}" has fetched the eIDAS attributes into the document "{doc:Q}"')
def step_fetched(context, user, doc):
    req = domain.request_json(_cur(context)["id"])
    d = domain.find_doc(req, resolve(context, doc))
    domain.expect(call("POST", "/v1/onboardingRequests/%s/documents/%s/eidasAttributes" % (_cur(context)["id"], d["id"]),
                       user=resolve(context, user)), 204)


def drive(context, user, status, ptype=None, alias=None):
    """Bring a fresh onboarding request of `user` into `status` through the API."""
    user = resolve(context, user)
    if status == "EVALUATING":
        ptype = config.TYPE_RULES
        _tpl_state(context, ptype)["docs"] = {"Document A": True}
        tpl = _apply(context, ptype)
        domain.deactivate_rules(tpl["id"])
        uri = _validation_stub(context, "slow", "slowly")
        domain.create_rule(tpl["id"], domain.rule_body("DOCUMENT_CONTENT_CHECK", "slow-" + context.rid,
                                                       domain.template_doc_id(tpl, "Document A"), False, False,
                                                       uri=uri))
    else:
        ptype = ptype or config.TYPE_PLAIN
        if ptype not in context.templates:
            step_tpl_standard(context, ptype)
    req = _new_request(context, user, ptype, alias=alias)
    rid = req["id"]
    if status == "IN_PROGRESS":
        return
    domain.fill_mandatory(user, rid)
    resp = domain.expect(domain.submit(user, rid), 200)
    if status == "EVALUATING":
        got = (resp.json.get("status") or {}).get("value")
        assert got == "EVALUATING", "submit answered status %s" % got
        return
    domain.wait_status(rid, "IN_REVIEW")
    if status == "IN_REVIEW":
        return
    if status == "APPROVED":
        domain.expect(domain.approve(rid), 200)
    elif status == "REJECTED":
        domain.expect(domain.reject(rid, "Rejected %s" % context.rid), 200)
    else:
        raise AssertionError("unknown status %s" % status)


@given('"{user:Q}" has an onboarding request in status "{status:Q}"')
@skippable
def step_in_status(context, user, status):
    drive(context, user, status)


@given('"{user:Q}" has an onboarding request "{alias:Q}" in status "{status:Q}"')
@skippable
def step_in_status_alias(context, user, alias, status):
    drive(context, user, status, alias=alias)


@given('"{user:Q}" has an onboarding request for "{ptype:Q}" in status "{status:Q}"')
@skippable
def step_in_status_type(context, user, ptype, status):
    drive(context, user, status, ptype=ptype)


@given('a fresh user without any role')
@skippable
def step_fresh_user(context):
    name = create_throwaway_user("fresh")
    context.cleanups.append(lambda: delete_throwaway_user(name))
    context.vars["fresh"] = name
    context.vars["fresh_password"] = TOKENS.password_for(name)
    context.vars["sub:" + name] = TOKENS.claims(name).get("sub")


@given('Users and Roles reports a pending role request for "{user:Q}"')
def step_pending(context, user):
    sub = TOKENS.claims(resolve(context, user)).get("sub")
    mid = stubs.add_mapping({
        "priority": 1,
        "request": {"method": "GET", "urlPath": "/usersroles/roleRequests",
                    "queryParameters": {"userId": {"equalTo": sub}}},
        "response": stubs.json_response(200, [{"id": "11111111-2222-3333-4444-555555555555", "userId": sub,
                                               "role": "NOTARY", "status": "PENDING"}])})
    context.mappings.append(mid)


@given('the {dependency:Q} stub answers "{method:M} {path:Q}" with status {code:d}')
def step_stub_status(context, dependency, method, path, code):
    mid = stubs.add_mapping({"priority": 1, "request": {"method": method, "urlPathPattern": resolve(context, path)},
                             "response": stubs.json_response(code, {"error": "test failure"})})
    context.mappings.append(mid)


@given('the stub journal of "{method:M} {path:Q}" is noted')
def step_note_calls(context, method, path):
    context.vars["calls:%s %s" % (method, path)] = len(stubs.find_requests(method, url_path_pattern=resolve(context, path)))


@then('the stub received {n:d} new calls of "{method:M} {path:Q}"')
def step_new_calls(context, n, method, path):
    now = len(stubs.find_requests(method, url_path_pattern=resolve(context, path)))
    got = now - context.vars["calls:%s %s" % (method, path)]
    assert got == n, "%d new calls of %s %s, expected %d (D23: one call and two retries)" % (got, method, path, n)


@then('the newest call of "{method:M} {path:Q}" carries the trace id')
def step_outgoing_trace(context, method, path):
    calls = stubs.find_requests(method, url_path_pattern=resolve(context, path))
    assert calls, "no call of %s %s" % (method, path)
    trace = context.vars["trace"]
    for c in calls[:5]:
        headers = {k.lower(): v for k, v in (c.get("headers") or {}).items()}
        value = headers.get("traceparent")
        if isinstance(value, list):
            value = value[0]
        if value and value.split("-")[1:2] == [trace]:
            return
    raise AssertionError("no recent %s %s carries traceparent with trace id %s" % (method, path, trace))


@given('the {dependency:Q} stub answers "{method:M} {path:Q}" after {seconds:d} seconds')
def step_stub_slow(context, dependency, method, path, seconds):
    mid = stubs.add_mapping({"priority": 1, "request": {"method": method, "urlPathPattern": resolve(context, path)},
                             "response": stubs.json_response(200, {}, delay_ms=seconds * 1000)})
    context.mappings.append(mid)


@given('the {dependency:Q} stub answers "{method:M} {path:Q}" with this body')
def step_stub_body(context, dependency, method, path):
    body = context.text
    mid = stubs.add_mapping({"priority": 1, "request": {"method": method, "urlPathPattern": resolve(context, path)},
                             "response": {"status": 200, "headers": {"Content-Type": "application/json"},
                                          "body": resolve(context, body)}})
    context.mappings.append(mid)


@given('the {dependency:Q} stub drops the connection on "{method:M} {path:Q}"')
def step_stub_fault(context, dependency, method, path):
    mid = stubs.add_mapping({"priority": 1, "request": {"method": method, "urlPathPattern": resolve(context, path)},
                             "response": {"fault": "CONNECTION_RESET_BY_PEER"}})
    context.mappings.append(mid)


# ---------------------------------------------------------------- checks on requests

@step('the onboarding request status is "{status:Q}"')
def step_status_is(context, status):
    got = domain.status_of(_cur(context)["id"])
    assert got == status, "status is %s, expected %s" % (got, status)


@step('the onboarding request status becomes "{status:Q}"')
def step_status_becomes(context, status):
    domain.wait_status(_cur(context)["id"], status)


@step('the onboarding request status becomes "{status:Q}" within {seconds:d} seconds')
def step_status_becomes_within(context, status, seconds):
    domain.wait_status(_cur(context)["id"], status, timeout=seconds)


@then('the onboarding request status stays "{status:Q}" for {seconds:d} seconds')
def step_status_stays(context, status, seconds):
    end = time.time() + seconds
    while time.time() < end:
        got = domain.status_of(_cur(context)["id"])
        assert got == status, "status changed to %s" % got
        time.sleep(1)


@then('the onboarding request "{alias:Q}" still exists')
@then('the onboarding request still exists')
def step_still_exists(context, alias=None):
    rid = context.reqs[alias]["id"] if alias else _cur(context)["id"]
    resp = domain.get_request(rid)
    assert resp.status == 200, "request %s is gone: %r" % (rid, resp)


@then('the onboarding request "{alias:Q}" no longer exists')
@then('the onboarding request no longer exists')
def step_gone(context, alias=None):
    rid = context.reqs[alias]["id"] if alias else _cur(context)["id"]
    resp = domain.get_request(rid)
    assert resp.status == 404, "request %s still answers %r" % (rid, resp)


@then('the onboarding request "{alias:Q}" no longer exists within {seconds:d} seconds')
def step_gone_within(context, alias, seconds):
    rid = context.reqs[alias]["id"]
    end = time.time() + seconds
    while time.time() < end:
        if domain.get_request(rid).status == 404:
            return
        time.sleep(2)
    raise AssertionError("request %s still exists" % rid)


def _execution(context, rule, doc):
    req = domain.request_json(_cur(context)["id"])
    d = domain.find_doc(req, resolve(context, doc))
    name = rule + "-" + context.rid
    for ex in d.get("ruleExecutions") or []:
        if ex.get("name") == name:
            return ex
    raise AssertionError("no rule execution %s on %s: %s" % (name, doc, d.get("ruleExecutions")))


@step('the rule execution of "{rule:Q}" on the document "{doc:Q}" is "{status:Q}"')
def step_execution(context, rule, doc, status):
    deadline = time.time() + config.ASYNC_TIMEOUT
    got = None
    while time.time() < deadline:
        got = _execution(context, rule, doc).get("status")
        if got == status or got not in ("IN_PROGRESS",):
            break
        time.sleep(1)
    assert got == status, "rule execution of %s is %s, expected %s" % (rule, got, status)


@then('the document "{doc:Q}" has no rule execution')
def step_no_execution(context, doc):
    req = domain.request_json(_cur(context)["id"])
    d = domain.find_doc(req, resolve(context, doc))
    assert not d.get("ruleExecutions"), "rule executions found: %s" % d.get("ruleExecutions")


@then('the document "{doc:Q}" has a rule execution of "{rule:Q}"')
def step_has_execution(context, doc, rule):
    _execution(context, rule, doc)


@then('the document "{doc:Q}" has content')
def step_doc_content(context, doc):
    d = domain.find_doc(domain.request_json(_cur(context)["id"]), resolve(context, doc))
    assert d.get("hasContent") is True, "document %s: %r" % (doc, d)


@then('the document "{doc:Q}" has no content')
def step_doc_no_content(context, doc):
    d = domain.find_doc(domain.request_json(_cur(context)["id"]), resolve(context, doc))
    assert d.get("hasContent") is False, "document %s: %r" % (doc, d)


@then('the document "{doc:Q}" has the MIME type "{mime:Q}"')
def step_doc_mime(context, doc, mime):
    d = domain.find_doc(domain.request_json(_cur(context)["id"]), resolve(context, doc))
    actual = (d.get("mimeType") or (d.get("documentTemplate") or {}).get("mimeType") or {}).get("value")
    assert actual == resolve(context, mime), "document %s has MIME type %r" % (doc, actual)


@then('"{user:Q}" finds {n:d} onboarding requests whose organisation name contains "{text:Q}"')
def step_find(context, user, n, text):
    text = resolve(context, text)
    resp = call("GET", "/v1/onboardingRequests", user=resolve(context, user),
                params={"organization": text, "size": 100}, base=context.base)
    domain.expect(resp, 200)
    items = resp.json.get("content") or []
    assert len(items) == n, "found %d requests for %r, expected %d" % (len(items), text, n)


@then('"{user:Q}" owns no onboarding request with the organisation name "{org:Q}"')
def step_none_stored(context, user, org):
    """Nothing stored: list the caller's own requests without a filter (the name may
    break a filter limit) and compare on the client (build lesson of run 1)."""
    org = resolve(context, org)
    items = domain.own_requests(resolve(context, user))
    assert not [i for i in items if (i.get("organization") or "").strip().lower() == org.strip().lower()], \
        "a request with organisation %r exists" % org


@given('the token of "{user:Q}" does not carry the role "{role:Q}"')
def step_token_lacks_role(context, user, role):
    """Precondition: a user that kept the role from an earlier run no longer tests the
    no-role path; the scenario is skipped then instead of passing for the wrong reason."""
    name = resolve(context, user)
    TOKENS.forget(name)
    roles = (TOKENS.claims(name, fresh=True).get("realm_access") or {}).get("roles") or []
    if role in roles:
        context.scenario.skip("%s already holds %s (left by an earlier run); remove the role to test this path" % (name, role))


@given('the number of onboarding requests of "{user:Q}" is noted')
def step_note_count(context, user):
    name = resolve(context, user)
    context.vars["count:" + name] = len(domain.own_requests(name))


@then('the number of onboarding requests of "{user:Q}" is unchanged')
def step_count_same(context, user):
    name = resolve(context, user)
    now = len(domain.own_requests(name))
    assert now == context.vars["count:" + name], "%s had %d requests, now %d" % (name, context.vars["count:" + name], now)


@then('the token of "{user:Q}" carries the role "{role:Q}"')
def step_token_role(context, user, role):
    TOKENS.forget(resolve(context, user))
    roles = (TOKENS.claims(resolve(context, user), fresh=True).get("realm_access") or {}).get("roles") or []
    assert role in roles, "roles of %s: %s" % (user, roles)


@then('"{user:Q}" can still log in')
def step_can_login(context, user):
    resp = TOKENS.fetch(resolve(context, user))
    assert resp.status_code == 200, "login of %s fails: %s" % (user, resp.status_code)


@then('"{user:Q}" can no longer log in within {seconds:d} seconds')
def step_cannot_login(context, user, seconds):
    end = time.time() + seconds
    while time.time() < end:
        if TOKENS.fetch(resolve(context, user)).status_code != 200:
            return
        time.sleep(3)
    raise AssertionError("%s can still log in" % user)


# ---------------------------------------------------------------- stub journal

def _idp_creations(context):
    rid = _cur(context)["id"]
    return [r for r in stubs.find_requests("POST", url_path="/idp/participants") if rid in (r.get("body") or "")]


@then('the Identity Provider received a participant creation for the onboarding request with the Idempotency-Key header')
def step_idp_created(context):
    calls = _idp_creations(context)
    assert calls, "no POST /idp/participants for the request"
    rid = _cur(context)["id"]
    for c in calls:
        headers = {k.lower(): v for k, v in (c.get("headers") or {}).items()}
        key = headers.get("idempotency-key")
        if isinstance(key, list):
            key = key[0]
        assert key == rid, "Idempotency-Key %r, expected %s" % (key, rid)
    import json
    body = json.loads(calls[-1]["body"])
    for field in ("onboardingRequestId", "organization", "contactEmail", "participantType"):
        assert field in body, "participant creation body lacks %s: %s" % (field, body)


@then('the Identity Provider received no participant creation for the onboarding request')
def step_idp_none(context):
    assert not _idp_creations(context), "unexpected POST /idp/participants"


@then('the Identity Provider received a participant deletion')
def step_idp_deleted(context):
    calls = stubs.find_requests("DELETE", url_path_pattern="/idp/participants/.*")
    pid = context.vars.get("participantId")
    if pid:
        calls = [c for c in calls if pid in c.get("url", "")]
    assert calls, "no DELETE /idp/participants/{id}"


@then('the Identity Provider received no participant deletion for the onboarding request')
def step_idp_not_deleted(context):
    pid = context.vars.get("participantId")
    assert pid, "no participant id kept"
    calls = [c for c in stubs.find_requests("DELETE", url_path_pattern="/idp/participants/.*") if pid in c.get("url", "")]
    assert not calls, "the participant was deleted in the Identity Provider"


@then('the Security Attributes Provider received the identity attributes for the participant')
def step_sap_called(context):
    pid = context.vars.get("participantId")
    calls = stubs.find_requests("PUT", url_path_pattern="/sap/participants/.*/identityAttributes")
    calls = [c for c in calls if pid and pid in c.get("url", "")]
    assert calls, "no PUT /sap/participants/%s/identityAttributes" % pid


@given('the stub journal of the Identity Provider is noted')
def step_note_journal(context):
    context.vars["idp_deletes_before"] = len(stubs.find_requests("DELETE", url_path_pattern="/idp/participants/.*"))
    context.vars["sap_puts_before"] = len(stubs.find_requests("PUT", url_path_pattern="/sap/participants/.*/identityAttributes"))


def _new_calls(method, pattern, before):
    # WireMock returns the journal newest first.
    calls = stubs.find_requests(method, url_path_pattern=pattern)
    return calls[:max(0, len(calls) - before)]


@then('the Identity Provider received a new deletion of the participant that was sent to the Security Attributes Provider')
def step_idp_compensated(context):
    import re as _re
    puts = _new_calls("PUT", "/sap/participants/.*/identityAttributes", context.vars["sap_puts_before"])
    assert puts, "no new PUT /sap/participants/{id}/identityAttributes since the journal was noted"
    pids = set(_re.search(r"/sap/participants/([^/]+)/", c.get("url", "")).group(1) for c in puts)
    deletes = _new_calls("DELETE", "/idp/participants/.*", context.vars["idp_deletes_before"])
    hit = [c for c in deletes if any(c.get("url", "").rstrip("/").endswith("/" + p) for p in pids)]
    assert hit, "no new DELETE /idp/participants/{id} for %s; new deletes: %s" % (
        sorted(pids), [c.get("url") for c in deletes])


@then('the participant id of the onboarding request is kept')
@given('the participant id of the onboarding request is kept')
def step_keep_pid(context):
    req = domain.request_json(_cur(context)["id"])
    assert req.get("participantId"), "the request has no participantId: %s" % req
    context.vars["participantId"] = req["participantId"]


# ---------------------------------------------------------------- e-mail (D20, D71)

def _org(context):
    return _cur(context)["org"]


@then('every NOTARY receives an e-mail with the subject "{subject:Q}"')
def step_notary_mail(context, subject):
    subject = resolve(context, subject)
    for user in ("notary1", "both1"):
        email = TOKENS.claims(user).get("email")
        assert email, "no e-mail address for %s" % user
        found = stubs.wait_for_mails(context.rid, email, lambda m: (m.get("Subject") or "").strip() == subject)
        assert found, "no e-mail %r to %s (%s)" % (subject, user, email)
        context.vars["mail"] = found[-1]


@then('every NOTARY receives an e-mail whose subject is "{subject:Q}" as given or HTML-escaped')
def step_notary_mail_either(context, subject):
    import html as _html
    subject = resolve(context, subject)
    forms = {subject, _html.escape(subject, quote=False), _html.escape(subject)}
    for user in ("notary1", "both1"):
        email = TOKENS.claims(user).get("email")
        assert email, "no e-mail address for %s" % user
        found = stubs.wait_for_mails(context.rid, email, lambda m: (m.get("Subject") or "").strip() in forms)
        assert found, "no e-mail with subject %r (or escaped) to %s" % (subject, user)
        context.vars["mail"] = found[-1]


@then('the applicant "{user:Q}" receives an e-mail about the onboarding request that contains "{text:Q}"')
def step_applicant_mail(context, user, text):
    email = TOKENS.claims(resolve(context, user)).get("email")
    text = resolve(context, text)
    org = _org(context)
    # D20: the organisation name and the label are in the body (text or HTML part), not only the subject.
    def body(m):
        return (m.get("Text") or "") + "\n" + (m.get("HTML") or "")
    found = stubs.wait_for_mails(context.rid, email, lambda m: org in body(m) and text in body(m))
    assert found, "no e-mail to %s whose body mentions %r and %r" % (email, org, text)
    context.vars["mail"] = found[-1]


@then('the e-mail body contains "{text:Q}"')
def step_mail_contains(context, text):
    mail = context.vars["mail"]
    body = (mail.get("Text") or "") + (mail.get("HTML") or "")
    assert resolve(context, text) in body, "e-mail body lacks %r" % text


@then('the e-mail does not contain the raw markup "{text:Q}"')
def step_mail_escaped(context, text):
    mail = context.vars["mail"]
    html = mail.get("HTML") or ""
    assert resolve(context, text) not in html, "the HTML body contains unescaped %r" % text


# ---------------------------------------------------------------- expiry

@given('the NOTARY sets the expiration timeframe of the onboarding request to {n:d} "{unit:Q}"')
def step_set_expiry(context, n, unit):
    domain.expect(call("PATCH", "/v1/onboardingRequests/" + _cur(context)["id"], user=domain.NOTARY,
                       body={"expirationTimeframe": n, "expirationTimeframeTimeUnit": unit}), 200)


@then("the status label matches the status value")
def step_label(context):
    st = context.resp.json["status"]
    assert STATUS_LABEL[st["value"]] == st["label"], "label %r for %s" % (st["label"], st["value"])


@given("{seconds:d} seconds have passed")
@step("{seconds:d} seconds have passed")
def step_sleep(context, seconds):
    time.sleep(seconds)


@given('"{user:Q}" holds {n:d} onboarding requests for "{ptype:Q}"')
def step_holds(context, user, n, ptype):
    """Brings the caller to exactly n existing requests (D15 limit scenarios)."""
    _template(context, ptype)
    user = resolve(context, user)
    for req in domain.own_requests(user):
        domain.delete_request_any(req["id"], user)
    for i in range(n):
        _new_request(context, user, ptype, alias="held%d" % i)


@given('the onboarding request has been submitted {n:d} times')
def step_submitted_n(context, n):
    """Each cycle: submit, wait for IN_REVIEW, NOTARY requests a revision (D15 loop limit)."""
    req = _cur(context)
    domain.fill_mandatory(req["owner"], req["id"])
    for i in range(n):
        domain.expect(domain.submit(req["owner"], req["id"]), 200)
        domain.wait_status(req["id"], "IN_REVIEW")
        domain.expect(domain.request_revision(req["id"]), 200)
        domain.wait_status(req["id"], "IN_PROGRESS")


_unused = (SkipScenario,)


@step('the stub mappings of this scenario are removed')
def step_remove_mappings(context):
    for mid in context.mappings:
        stubs.remove_mapping(mid)
    context.mappings = []


@step('the onboarding request status is "{status:Q}" now')
def step_status_now(context, status):
    step_status_is(context, status)


# ---------------------------------------------------------------- more rule steps

def _composite(context, name, doc_id, depth, width=2):
    kids = [domain.child_body("DOCUMENT_PRESENCE_CHECK", "%s-p%d" % (name, i), doc_id) for i in range(width)]
    if depth > 1:
        inner = _composite(context, name + "-n", doc_id, depth - 1)
        kids[0] = domain.child_body("COMPOSITE", inner["name"], None, children=inner["rules"])
    return domain.rule_body("COMPOSITE", name, None, children=kids)


@given('a valid composite rule named "{name:Q}" with {n:d} presence check children on "{doc:Q}" of "{ptype:Q}" is kept as "{var:Q}"')
def step_composite_width(context, name, n, doc, ptype, var):
    context.vars[var] = _composite(context, resolve(context, name), _doc_id(context, ptype, doc), 1, width=n)


@given('a valid composite rule named "{name:Q}" nested {depth:d} levels deep on "{doc:Q}" of "{ptype:Q}" is kept as "{var:Q}"')
def step_composite_depth(context, name, depth, doc, ptype, var):
    context.vars[var] = _composite(context, resolve(context, name), _doc_id(context, ptype, doc), depth)


@given('the rule "{name:Q}" has been run against an onboarding request of "{ptype:Q}"')
def step_rule_used(context, name, ptype):
    """A rule execution exists for the rule (D52 'used'): a request of applicant1 is
    created, filled and submitted, and its evaluation is awaited."""
    req = _new_request(context, "applicant1", ptype, alias="user-of-" + name)
    domain.fill_mandatory("applicant1", req["id"])
    domain.expect(domain.submit("applicant1", req["id"]), 200)
    domain.wait_not_status(req["id"], "EVALUATING")


@step('"{user:Q}" replaces the validation rules of "{ptype:Q}" leaving out the rule "{name:Q}"')
def step_bulk_without(context, user, ptype, name):
    tpl = _template(context, ptype)
    rule_id = context.vars["rule:" + name]
    rules = [domain.clean_rule(r) for r in domain.list_rules(tpl["id"]) if r["id"] != rule_id]
    send(context, user, "PUT", "/v1/onboardingProcedureTemplates/%s/validationRules" % tpl["id"],
         body={"content": rules})


@step('"{user:Q}" replaces the validation rules of "{ptype:Q}" with the current rules and a new presence check "{name:Q}" on "{doc:Q}"')
def step_bulk_add(context, user, ptype, name, doc):
    tpl = _template(context, ptype)
    rules = [domain.clean_rule(r) for r in domain.list_rules(tpl["id"])]
    rules.append(domain.rule_body("DOCUMENT_PRESENCE_CHECK", name + "-" + context.rid, _doc_id(context, ptype, doc)))
    send(context, user, "PUT", "/v1/onboardingProcedureTemplates/%s/validationRules" % tpl["id"],
         body={"content": rules})


@step('"{user:Q}" replaces the validation rules of "{ptype:Q}" leaving out the rule "{name:Q}", adding a presence check "{new:Q}" on "{doc:Q}" and changing every other description to "{desc:Q}"')
def step_bulk_mixed(context, user, ptype, name, new, doc, desc):
    tpl = _template(context, ptype)
    rule_id = context.vars["rule:" + name]
    rules = []
    for r in domain.list_rules(tpl["id"]):
        if r["id"] == rule_id:
            continue
        body = domain.clean_rule(r)
        body["description"] = resolve(context, desc)
        rules.append(body)
    assert rules, "the template needs another rule whose description can change"
    rules.append(domain.rule_body("DOCUMENT_PRESENCE_CHECK", new + "-" + context.rid, _doc_id(context, ptype, doc)))
    send(context, user, "PUT", "/v1/onboardingProcedureTemplates/%s/validationRules" % tpl["id"],
         body={"content": rules})


@then('no rule of the template of "{ptype:Q}" has the description "{desc:Q}"')
def step_no_rule_desc(context, ptype, desc):
    tpl = _template(context, ptype)
    descs = [r.get("description") for r in domain.list_rules(tpl["id"])]
    assert resolve(context, desc) not in descs, "descriptions: %s" % descs


@then('the template of "{ptype:Q}" has a rule named "{name:Q}"')
def step_has_rule(context, ptype, name):
    tpl = _template(context, ptype)
    names = [r.get("name") for r in domain.list_rules(tpl["id"])]
    assert resolve(context, name) in names, "rules: %s" % names


@then('the template of "{ptype:Q}" has no rule named "{name:Q}"')
def step_has_no_rule(context, ptype, name):
    tpl = _template(context, ptype)
    names = [r.get("name") for r in domain.list_rules(tpl["id"])]
    assert resolve(context, name) not in names, "rules: %s" % names


@then('the validation service received the content of the document "{doc:Q}" for the rule "{rule:Q}"')
def step_validation_called(context, doc, rule):
    import json
    calls = stubs.find_requests("POST", url_path="/validation/%s-%s" % (context.rid, rule))
    assert calls, "the validation service was not called for %s" % rule
    body = json.loads(calls[-1]["body"])
    d = domain.find_doc(domain.request_json(_cur(context)["id"]), resolve(context, doc))
    for field in ("documentId", "filename", "mimeType", "content"):
        assert field in body, "validation call lacks %s: %s" % (field, list(body))
    assert body["documentId"] == d["id"], "documentId %s, expected %s" % (body["documentId"], d["id"])


@then('the rule execution of "{rule:Q}" on the document "{doc:Q}" has a remark')
def step_execution_remark(context, rule, doc):
    ex = _execution(context, rule, doc)
    assert ex.get("remarks"), "no remark on %s: %s" % (rule, ex)


@then('the applicant "{user:Q}" receives no e-mail about the onboarding request')
def step_applicant_no_mail(context, user):
    """Waits for five mail job intervals (D71, PT2S in the test stack), then checks."""
    email = TOKENS.claims(resolve(context, user)).get("email")
    org = _org(context)
    found = stubs.wait_for_mails(context.rid, email, lambda m: org in stubs.mail_text(m), timeout=10)
    assert not found, "unexpected e-mail to %s: %s" % (email, [m.get("Subject") for m in found])


@step('"{user:Q}" adds {n:d} comments to the onboarding request at the same time')
def step_parallel_comments(context, user, n):
    """D61: additive writes never fail on a concurrent write to the same request."""
    from concurrent.futures import ThreadPoolExecutor
    user = resolve(context, user)
    rid = _cur(context)["id"]
    TOKENS.get(user)

    def one(i):
        return call("POST", "/v1/onboardingRequests/%s/comments" % rid, user=user,
                    body={"content": "Parallel %d %s" % (i, context.rid)}).status

    with ThreadPoolExecutor(max_workers=n) as pool:
        context.vars["parallel"] = list(pool.map(one, range(n)))


@step('"{user:Q}" uploads a valid file to each of the documents "{docs:Q}" at the same time')
def step_parallel_uploads(context, user, docs):
    """D61: parallel uploads to different slots of one request all succeed."""
    from concurrent.futures import ThreadPoolExecutor
    user = resolve(context, user)
    rid = _cur(context)["id"]
    req = domain.request_json(rid)
    jobs = []
    for name in [d.strip() for d in docs.split(",")]:
        d = domain.find_doc(req, resolve(context, name))
        mime = (d.get("mimeType") or (d.get("documentTemplate") or {}).get("mimeType") or {}).get("value")
        data, fname = domain.sample_for_mime(mime)
        jobs.append((d["id"], data, fname))
    TOKENS.get(user)

    def one(job):
        return domain.upload(user, rid, job[0], job[1], job[2]).status

    with ThreadPoolExecutor(max_workers=len(jobs)) as pool:
        context.vars["parallel"] = list(pool.map(one, jobs))


@step('the NOTARY requests {n:d} additional documents at the same time')
def step_parallel_additional(context, n):
    """D61: parallel requests for additional documents all add a slot."""
    from concurrent.futures import ThreadPoolExecutor
    rid = _cur(context)["id"]
    mime_id = domain.ensure_mime("application/pdf")
    TOKENS.get(domain.NOTARY)

    def one(i):
        return call("POST", "/v1/onboardingRequests/%s/documents" % rid, user=domain.NOTARY,
                    body={"description": "Parallel %d %s" % (i, context.rid), "mimeType": {"id": mime_id}}).status

    with ThreadPoolExecutor(max_workers=n) as pool:
        context.vars["parallel"] = list(pool.map(one, range(n)))


@then('the onboarding request has {n:d} documents whose description contains "{text:Q}"')
def step_count_docs_desc(context, n, text):
    text = resolve(context, text)
    docs = domain.request_json(_cur(context)["id"]).get("documents") or []
    hits = [d for d in docs if text in (d.get("description") or "")
            or text in ((d.get("documentTemplate") or {}).get("description") or "")]
    assert len(hits) == n, "%d documents match %r: %s" % (len(hits), text, docs)


@then('every one of the parallel calls answered {code:d}')
def step_parallel_ok(context, code):
    statuses = context.vars["parallel"]
    assert all(s == code for s in statuses), "statuses: %s" % statuses
