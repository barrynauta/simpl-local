"""Setup steps: onboarding procedure templates, validation rules, onboarding
requests in a given status, stub controls and throwaway users."""
import os
import sys
from urllib.parse import urlparse

from behave import step

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))

from support import auth, config, domain, kcadmin, stubs, steptypes  # noqa: E402,F401
from support.ctx import resolve  # noqa: E402
from support.ctx_users import user_name  # noqa: E402

V1, TIER1 = domain.V1, domain.TIER1
MANAGER, NOTARY = domain.MANAGER, domain.NOTARY


# --------------------------------------------------------------------------- templates

def _standard_spec(ptype, rid):
    return {
        "ptype": ptype,
        "docs": [
            {"name": "Main document", "mandatory": True, "mime": "application/pdf", "dtype": "UPLOAD"},
            {"name": "Extra document", "mandatory": False, "mime": "application/pdf", "dtype": "UPLOAD"},
        ],
        "codes": [domain.identity_codes()[0]],
        "timeframe": 1000,
        "unit": "YEAR",
        "instructions": f"Upload the main document ({rid}).",
    }


def apply_template(context):
    spec = context.tpl
    docs = [domain.doc_template(d["name"], d["mandatory"], d["mime"], d["dtype"]) for d in spec["docs"]]
    body = domain.template_body(spec["ptype"], docs, spec["codes"], spec["timeframe"], spec["unit"],
                                spec["instructions"])
    context.template = domain.ensure_template(spec["ptype"], body)
    context.vars.setdefault("templates", {})[spec["ptype"]] = context.template["id"]
    tid = context.template["id"]
    context.cleanup_last.append(lambda: domain.clear_rules(tid))


@step('the "{ptype:Q}" onboarding procedure template has the standard content')
def step_standard_template(context, ptype):
    assert ptype in config.MANAGED_TYPES, f"{ptype} is not a managed participant type"
    context.tpl = _standard_spec(ptype, context.rid)
    apply_template(context)


@step('the template has no identity attributes')
def step_tpl_no_codes(context):
    context.tpl["codes"] = []
    apply_template(context)


@step('the template has the identity attributes "{codes:Q}"')
def step_tpl_codes(context, codes):
    context.tpl["codes"] = [resolve(context, c.strip()) for c in codes.split(",")]
    apply_template(context)


@step('the template has no application instructions')
def step_tpl_no_instructions(context):
    context.tpl["instructions"] = ""
    apply_template(context)


@step('the template has the application instructions "{text:Q}"')
def step_tpl_instructions(context, text):
    context.tpl["instructions"] = resolve(context, text)
    apply_template(context)


@step('the template also has an optional eIDAS document "{name:Q}"')
def step_tpl_eidas_doc(context, name):
    context.tpl["docs"].append({"name": name, "mandatory": False, "mime": "application/json", "dtype": "EIDAS"})
    context.vars["eidas_doc_name"] = name
    apply_template(context)


@step('the template has the expiration timeframe {value:d} "{unit:Q}"')
def step_tpl_timeframe(context, value, unit):
    context.tpl["timeframe"], context.tpl["unit"] = value, unit
    apply_template(context)


@step('a free participant type without a template')
def step_free_type(context):
    context.free_ptype = domain.free_participant_type()
    context.vars["FREE_PTYPE"] = context.free_ptype
    context.vars["FREE_PTYPE_ID"] = domain.participant_type_id(context.free_ptype)
    ptype = context.free_ptype

    def drop():
        tpl = domain.template_for(ptype)
        if tpl:
            domain.clear_rules(tpl["id"])
            domain.api().call("DELETE", f"{V1}/onboardingProcedureTemplates/{tpl['id']}", user=MANAGER)
    context.cleanup_last.append(drop)


@step('the free participant type has a template with the document "{name:Q}"')
def step_free_template(context, name):
    body = domain.template_body(context.free_ptype, [domain.doc_template(resolve(context, name))], [domain.identity_codes()[0]])
    resp = domain.ok(domain.api().call("POST", f"{V1}/onboardingProcedureTemplates", user=MANAGER, json=body), 201)
    context.template = resp.json()
    context.vars.setdefault("templates", {})[context.free_ptype] = context.template["id"]
    context.vars["FREE_TEMPLATE"] = context.template["id"]


# --------------------------------------------------------------------------- validation rules

def rule_name(context, alias):
    return f"Rule {alias} {context.rid}"


def validation_path(context, alias):
    return f"{urlparse(config.VALIDATION_URI_BASE).path.rstrip('/')}/{context.rid}/{alias}"


def base_rule(context, alias, rtype, doc, required, for_approval, active=True, since="-1d", until=None):
    body = {
        "ruleType": rtype,
        "name": rule_name(context, alias),
        "description": f"Rule {alias} of the test suite",
        "validSince": resolve(context, "{NOW:%s}" % since),
        "active": active,
        "required": required,
        "forApproval": for_approval,
    }
    if until:
        body["validTo"] = resolve(context, "{NOW:%s}" % until)
    if doc:
        body["documentTemplate"] = {"id": domain.doc_template_ids(context.template)[doc]}
    if rtype == "DOCUMENT_CONTENT_CHECK":
        body["validationUri"] = config.VALIDATION_URI_BASE + "/" + context.rid + "/" + alias
    return body


def post_rule(context, alias, body):
    tid = context.template["id"]
    resp = domain.ok(domain.api().call("POST", f"{V1}/onboardingProcedureTemplates/{tid}/validationRules",
                                       user=MANAGER, json=body), 201)
    context.vars.setdefault("rules", {})[alias] = resp.json()["id"]
    context.vars.setdefault("rule_names", {})[alias] = body["name"]
    return resp.json()


KINDS = {
    "presence check": ("DOCUMENT_PRESENCE_CHECK", {}),
    "disabled presence check": ("DOCUMENT_PRESENCE_CHECK", {"active": False}),
    "expired presence check": ("DOCUMENT_PRESENCE_CHECK", {"since": "-3d", "until": "-1d"}),
    "not yet valid presence check": ("DOCUMENT_PRESENCE_CHECK", {"since": "+2d"}),
    "content check": ("DOCUMENT_CONTENT_CHECK", {}),
}


@step('the template has a {kind} rule "{alias:Q}" on "{doc:Q}" that is {required} and {approval}')
def step_rule(context, kind, alias, doc, required, approval):
    assert kind in KINDS, f"unknown rule kind {kind!r}"
    assert required in ("required", "not required") and approval in ("for approval", "not for approval")
    rtype, extra = KINDS[kind]
    body = base_rule(context, alias, rtype, doc, required == "required", approval == "for approval", **extra)
    post_rule(context, alias, body)


@step('the template has a composite rule "{alias:Q}" with the strategy "{strategy:Q}" over presence checks on "{doc1:Q}" and "{doc2:Q}" that is {required} and {approval}')
def step_composite(context, alias, strategy, doc1, doc2, required, approval):
    body = base_rule(context, alias, "COMPOSITE", None, required == "required", approval == "for approval")
    body["strategy"] = strategy
    body["rules"] = []
    for i, doc in enumerate((doc1, doc2), 1):
        child = base_rule(context, f"{alias}-child{i}", "DOCUMENT_PRESENCE_CHECK", doc, True, False)
        for key in ("active", "required", "forApproval"):
            child.pop(key)
        body["rules"].append(child)
    post_rule(context, alias, body)


def _fetched(context):
    attrs = [a for a in context.vars.get("fetched_attributes", []) if str(a.get("value") or "").strip()]
    assert attrs, "no eIDAS attribute with a value was fetched before this step"
    return attrs


def eidas_rule(context, alias, attribute, condition, value=None):
    body = base_rule(context, alias, "EIDAS", context.vars.get("eidas_doc_name", "eIDAS document"), True, False)
    body["eidasPersonType"] = attribute.get("personType") or "NATURAL_PERSON"
    body["eidasAttribute"] = {"id": attribute["id"]}
    body["eidasAttributeCondition"] = condition
    if value is not None:
        body["eidasAttributeValue"] = value
    post_rule(context, alias, body)


@step('the template has an eIDAS rule "{alias:Q}" checking that a fetched attribute is present')
def step_eidas_present(context, alias):
    eidas_rule(context, alias, _fetched(context)[0], "IS_PRESENT")


@step('the template has an eIDAS rule "{alias:Q}" checking that an attribute that was not fetched is present')
def step_eidas_absent(context, alias):
    fetched = _fetched(context)
    ids = {a["id"] for a in context.vars.get("fetched_attributes", [])}
    ptype = fetched[0].get("personType")
    candidates = [a for a in domain.eidas_catalogue() if a["id"] not in ids and a.get("personType") == ptype]
    assert candidates, "every catalogue attribute of this person type is in the fetched document"
    eidas_rule(context, alias, candidates[0], "IS_PRESENT")


@step('the template has an eIDAS rule "{alias:Q}" checking that a fetched attribute contains part of its value')
def step_eidas_contains(context, alias):
    attr = _fetched(context)[0]
    value = str(attr["value"])
    eidas_rule(context, alias, attr, "CONTAINS", value[1:] if len(value) > 1 else value)


@step('the template has an eIDAS rule "{alias:Q}" checking that a fetched attribute contains a value it does not have')
def step_eidas_contains_not(context, alias):
    eidas_rule(context, alias, _fetched(context)[0], "CONTAINS", f"zz-no-match-{context.rid}")


@step('the template has an eIDAS rule "{alias:Q}" checking that a fetched attribute contains its value in other letter case')
def step_eidas_contains_case(context, alias):
    attr = [a for a in _fetched(context) if str(a["value"]).swapcase() != str(a["value"])]
    assert attr, "no fetched attribute value has letters"
    eidas_rule(context, alias, attr[0], "CONTAINS", str(attr[0]["value"]).swapcase())


# --------------------------------------------------------------------------- stubs

def _mapping(context, mapping_id):
    context.cleanup_first.append(lambda: stubs.remove_mapping(mapping_id))


@step('the validation service answers "{outcome:Q}" for the rule "{alias:Q}"')
def step_validation_answers(context, outcome, alias):
    _mapping(context, stubs.respond("POST", validation_path(context, alias), 200,
                                    {"outcome": outcome, "remarks": [{"code": "TEST", "message": f"{outcome} by stub"}]}))


@step('the validation service answers HTTP {status:d} for the rule "{alias:Q}"')
def step_validation_http(context, status, alias):
    _mapping(context, stubs.respond("POST", validation_path(context, alias), status, {"error": "stub"}))


@step('the validation service answers "{outcome:Q}" for the rule "{alias:Q}" after {seconds:d} seconds')
def step_validation_slow(context, outcome, alias, seconds):
    _mapping(context, stubs.respond("POST", validation_path(context, alias), 200,
                                    {"outcome": outcome, "remarks": []}, delay_ms=seconds * 1000))


@step('the Identity Provider answers HTTP {status:d} to participant creation')
def step_idp_fails(context, status):
    _mapping(context, stubs.respond("POST", "/idp/participants", status, {"error": "stub"}))


@step('the Identity Provider answers participant creation after {seconds:d} seconds')
def step_idp_slow(context, seconds):
    _mapping(context, stubs.respond("POST", "/idp/participants", 201,
                                    {"participantId": "00000000-0000-4000-8000-000000000001"}, delay_ms=seconds * 1000))


@step('the Security Attributes Provider answers HTTP {status:d} to attribute assignment')
def step_sap_fails(context, status):
    _mapping(context, stubs.respond("PUT", None, status, {"error": "stub"},
                                    url_path_pattern="/sap/participants/.+/identityAttributes"))


@step('Users and Roles reports a pending role request for every user')
def step_pending_role(context):
    _mapping(context, stubs.respond("GET", "/usersroles/roleRequests", 200, [
        {"id": "11111111-1111-4111-8111-111111111111", "role": "APPLICANT", "status": "PENDING"}]))


@step('Users and Roles answers HTTP {status:d}')
def step_usersroles_down(context, status):
    _mapping(context, stubs.respond("GET", "/usersroles/roleRequests", status, {"error": "stub"}))


@step('the Tier 1 authentication provider answers HTTP {status:d} for eIDAS documents')
def step_t1auth_fails(context, status):
    _mapping(context, stubs.respond("GET", None, status, {"error": "stub"}, url_path_pattern="/t1auth/eidas/.+"))


@step('the Tier 1 authentication provider answers an eIDAS document that is not JSON')
def step_t1auth_invalid(context):
    _mapping(context, stubs.respond("GET", None, 200, "this is not a JSON document",
                                    url_path_pattern="/t1auth/eidas/.+", headers={"Content-Type": "text/plain"}))


@step('the Tier 1 authentication provider answers eIDAS documents after {seconds:d} seconds')
def step_t1auth_slow(context, seconds):
    # Proxy-free delay: answer an empty object late; the timeout fires first (D23 read timeout 5 s).
    _mapping(context, stubs.respond("GET", None, 200, {}, delay_ms=seconds * 1000, url_path_pattern="/t1auth/eidas/.+"))


# --------------------------------------------------------------------------- requests

def register(context, alias, request_id, user, org):
    context.aliases[alias] = request_id
    context.orgs[alias] = org
    context.owners[alias] = user


def _refresh_if_new_applicant(user):
    """Creating a request gives a user without roles the APPLICANT role (D14);
    a token issued before that does not carry it."""
    if "APPLICANT" not in auth.roles(auth.token(user)):
        auth.forget(user)


def create(context, user, alias, ptype=None, org=None):
    user = user_name(context, user)
    ptype = ptype or context.tpl["ptype"]
    org = org or domain.org_name(context.rid, alias)
    resp = domain.create_request(user, org, ptype)
    context.created_requests.append((resp.json()["id"], user)) if resp.status_code == 201 else None
    domain.ok(resp, 201)
    _refresh_if_new_applicant(user)
    register(context, alias, resp.json()["id"], user, org)
    context.response = resp
    return resp.json()


def bring_to(context, user, alias, status):
    user = user_name(context, user)
    rid = context.aliases[alias]
    if status == "IN_PROGRESS":
        return
    domain.upload_mandatory(user, rid)
    domain.ok(domain.submit(user, rid), 200)
    reached = domain.wait_not_evaluating(rid)
    assert reached == "IN_REVIEW", f"{alias} reached {reached} after submit, expected IN_REVIEW"
    if status == "IN_REVIEW":
        return
    client = domain.api()
    if status == "APPROVED":
        domain.ok(client.call("POST", f"{V1}/onboardingRequests/{rid}/approve", user=NOTARY), 200)
    elif status == "REJECTED":
        domain.ok(client.call("POST", f"{V1}/onboardingRequests/{rid}/reject", user=NOTARY,
                              json={"rejectionCause": f"Rejected by the test suite {context.rid}"}), 200)
    else:
        raise AssertionError(f"cannot bring a request to {status}")


@step('"{user:Q}" has created the onboarding request "{alias:Q}"')
def step_created(context, user, alias):
    create(context, user, alias)


@step('"{user:Q}" has created the onboarding request "{alias:Q}" for "{ptype:Q}"')
def step_created_for(context, user, alias, ptype):
    create(context, user, alias, resolve(context, ptype))


@step('"{user:Q}" has an onboarding request "{alias:Q}" in status "{status:Q}"')
def step_request_in(context, user, alias, status):
    create(context, user, alias)
    bring_to(context, user, alias, status)


@step('"{user:Q}" has an onboarding request "{alias:Q}" for "{ptype:Q}" in status "{status:Q}"')
def step_request_for_in(context, user, alias, ptype, status):
    create(context, user, alias, resolve(context, ptype))
    bring_to(context, user, alias, status)


@step('"{user:Q}" has uploaded "{fixture:Q}" to the document "{doc:Q}" of "{alias:Q}"')
def step_uploaded(context, user, fixture, doc, alias):
    rid = context.aliases[alias]
    did = domain.document_id(domain.request_body(rid), doc)
    domain.ok(domain.upload(user, rid, did, domain.fixture_bytes(fixture), fixture), 200)


@step('"{user:Q}" has uploaded the mandatory documents of "{alias:Q}"')
def step_uploaded_mandatory(context, user, alias):
    domain.upload_mandatory(user, context.aliases[alias])


@step('"{user:Q}" has fetched the eIDAS attributes into the document "{doc:Q}" of "{alias:Q}"')
def step_fetched(context, user, doc, alias):
    rid = context.aliases[alias]
    did = domain.document_id(domain.request_body(rid), doc)
    domain.ok(domain.api().call("POST", f"{V1}/onboardingRequests/{rid}/documents/{did}/eidasAttributes", user=user), 204)
    resp = domain.ok(domain.api().call("GET", f"{V1}/onboardingRequests/{rid}/documents/{did}/eidasAttributes",
                                       user=user), 200)
    context.vars["fetched_attributes"] = resp.json()
    context.vars["eidas_doc_name"] = doc


@step('"{user:Q}" has the onboarding request "{alias:Q}" that a required rule returned for correction')
def step_returned(context, user, alias):
    """Needs a required presence check rule on the optional 'Extra document'."""
    create(context, user, alias)
    rid = context.aliases[alias]
    domain.upload_mandatory(user, rid)
    domain.ok(domain.submit(user, rid), 200)
    reached = domain.wait_not_evaluating(rid)
    assert reached == "IN_PROGRESS", f"{alias} reached {reached}, expected IN_PROGRESS"


@step('a throwaway user "{alias:Q}" without roles')
def step_throwaway(context, alias):
    try:
        username, password = kcadmin.create_user()
    except kcadmin.AdminUnavailable as exc:
        context.scenario.skip(f"needs Keycloak admin access to create a throwaway user: {exc}")
        return
    auth.register_password(username, password)
    context.vars.setdefault("users", {})[alias] = username
    context.cleanup_last.append(lambda: kcadmin.delete_user_if_exists(username))



# --------------------------------------------------------------------------- mime types

@step('the T2IAA_M has created the MIME type "{value:Q}"')
def step_mime_created(context, value):
    value = resolve(context, value)
    resp = domain.ok(domain.api().call("POST", f"{V1}/mimeTypes", user=MANAGER,
                                       json={"value": value, "description": f"{value} (test suite)"}), 201)
    mime_id = resp.json()["id"]
    context.vars["mime_id"] = mime_id
    context.cleanup_last.append(lambda: domain.api().call("DELETE", f"{V1}/mimeTypes/{mime_id}", user=MANAGER))


@step('the T2IAA_M has an eIDAS rule "{alias:Q}" checking that the catalogue attribute is present')
def step_eidas_rule_catalogue(context, alias):
    body = base_rule(context, alias, "EIDAS", context.vars.get("eidas_doc_name", "eID document"), True, False)
    body["eidasPersonType"] = domain.eidas_catalogue()[0].get("personType") or "NATURAL_PERSON"
    body["eidasAttribute"] = {"id": domain.eidas_catalogue()[0]["id"]}
    body["eidasAttributeCondition"] = "IS_PRESENT"
    post_rule(context, alias, body)


@step('"{user:Q}" has created the onboarding request "{alias:Q}" with the organisation "{org:Q}"')
def step_created_org(context, user, alias, org):
    create(context, user, alias, org=resolve(context, org))
