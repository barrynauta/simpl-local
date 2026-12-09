"""Steps of the templates area: onboarding procedure templates, document templates, MIME
types, template identity attributes and validation rules. Every step text names a
template, a rule or a MIME type so it cannot collide with the steps of other areas."""
import json

from behave import step

import _types  # noqa: F401
from obtest import config, domain
from obtest.http import call, expect
from obtest.stepsupport import R


def _spec(context):
    return json.loads(R(context, context.text)) if context.text else None


class _EnabledBackend:
    """Runs setup calls against the eIDAS-enabled backend (decision D68: the eIDAS-off
    backend shares the store, but refuses EIDAS document templates and rules)."""

    def __init__(self, context):
        self.context = context

    def __enter__(self):
        self.saved = self.context.api_base
        self.context.api_base = config.API_URL

    def __exit__(self, *exc):
        self.context.api_base = self.saved


@step('a fresh onboarding procedure template "{name:Q}" for "{pt:Q}" with, set up through the eIDAS-enabled backend')
def template_enabled_backend(context, name, pt):
    with _EnabledBackend(context):
        domain.create_template(context, name, pt, _spec(context))


@step('the template "{tmpl:Q}" has a rule "{name:Q}" set up through the eIDAS-enabled backend')
def rule_enabled_backend(context, tmpl, name):
    with _EnabledBackend(context):
        domain.add_rule(context, tmpl, _spec(context), save_as=name)


@step('I save the rule body for template "{tmpl:Q}" with the id of rule "{rule:Q}" as "{name:Q}"')
def rule_body_with_id(context, tmpl, rule, name):
    with _EnabledBackend(context):
        body = domain.rule_body(context, tmpl, _spec(context))
    body["id"] = context.vars[rule]["id"]
    context.vars[name] = body


@step('I save a supported MIME value that is not managed yet as "{name:Q}"')
def supported_unmanaged_mime(context, name):
    resp = expect(call(context, "GET", "/v1/mimeTypes/supported", domain.MANAGER, record=False), 200)
    managed = {m["value"].lower() for m in domain.all_mime_types(context)}
    reserved = {"application/pdf", "image/png", "image/jpeg", "application/json"}
    for value in resp.json():
        if value.lower() not in managed and value.lower() not in reserved:
            context.vars[name] = value
            return
    context.scenario.skip("every supported MIME value is already managed")


def _rules(context, tmpl):
    tid = context.vars[tmpl]["id"]
    resp = expect(call(context, "GET", f"/v1/onboardingProcedureTemplates/{tid}/validationRules",
                       domain.MANAGER, record=False), 200)
    body = resp.json()
    return body.get("content", []) if isinstance(body, dict) else body


@step('the template "{tmpl:Q}" has {n:d} validation rules')
def template_rule_count(context, tmpl, n):
    rules = _rules(context, tmpl)
    assert len(rules) == n, f"{len(rules)} rules: {[r.get('name') for r in rules]}"


@step('the template "{tmpl:Q}" has a validation rule named "{rname:Q}"')
def template_has_rule(context, tmpl, rname):
    names = [r.get("name") for r in _rules(context, tmpl)]
    assert R(context, rname) in names, f"rules: {names}"


@step('the template "{tmpl:Q}" has no validation rule named "{rname:Q}"')
def template_lacks_rule(context, tmpl, rname):
    names = [r.get("name") for r in _rules(context, tmpl)]
    assert R(context, rname) not in names, f"rules: {names}"


def _exec_names(context, name):
    req = domain.get_request(context, name)
    return [e.get("name") for d in req.get("documents", []) for e in (d.get("ruleExecutions") or [])]


@step('the request "{name:Q}" has a snapshot of the rule "{rname:Q}"')
def request_has_rule(context, name, rname):
    names = _exec_names(context, name)
    assert R(context, rname) in names, f"rule executions of {name}: {names}"


@step('the request "{name:Q}" has no snapshot of the rule "{rname:Q}"')
def request_lacks_rule(context, name, rname):
    names = _exec_names(context, name)
    assert R(context, rname) not in names, f"rule executions of {name}: {names}"


@step('the template "{tmpl:Q}" document template "{doc:Q}" has the type "{dtype:Q}"')
def template_doc_type(context, tmpl, doc, dtype):
    tmpl_json = domain.refresh_template(context, tmpl)
    for d in tmpl_json.get("documentTemplates", []):
        if d.get("name") == R(context, doc):
            assert d.get("type") == dtype, f"type {d.get('type')}"
            return
    raise AssertionError(f"no document template {doc}")


@step('the template "{tmpl:Q}" is still listed')
def template_listed(context, tmpl):
    ids = [t["id"] for t in domain.list_templates(context)]
    assert context.vars[tmpl]["id"] in ids, "template no longer listed"


@step('the template with id "{tid:Q}" is not listed')
def template_not_listed(context, tid):
    ids = [t["id"] for t in domain.list_templates(context)]
    assert R(context, tid) not in ids, "template still listed"


@step('a MIME type with value "{value:Q}" is managed')
def mime_managed(context, value):
    value = R(context, value).lower()
    assert [m for m in domain.all_mime_types(context) if m["value"].lower() == value], f"{value} not managed"


@step('I save {n:d} copies of the template JSON entry as "{name:Q}"')
def template_entry_copies(context, n, name):
    entry = json.loads(R(context, context.text))
    context.vars[name] = [entry for _ in range(n)]


@step('I save the rule body for template "{tmpl:Q}" as "{name:Q}", set up through the eIDAS-enabled backend')
def rule_body_enabled_backend(context, tmpl, name):
    with _EnabledBackend(context):
        context.vars[name] = domain.rule_body(context, tmpl, _spec(context))


@step('the rule deletion either removed the rule "{rname:Q}" from template "{tmpl:Q}" while "{name:Q}" keeps its snapshot, or was refused as resourceInUse')
def rule_delete_consistent(context, rname, tmpl, name):
    """D5/D52 against SIMPL-24263 (review SR-01): whether a snapshotted, never-run rule is
    'used' is open, so both outcomes are accepted, but each must be consistent."""
    resp = context.response
    rname = R(context, rname)
    names = [r.get("name") for r in _rules(context, tmpl)]
    if resp.status_code in (200, 204):
        assert rname not in names, f"rule still listed after {resp.status_code}: {names}"
        assert rname in _exec_names(context, name), f"{name} lost its snapshot of {rname}"
    elif resp.status_code == 409:
        assert resp.headers.get("Content-Type", "").startswith("application/problem+json")
        assert resp.json()["type"] == config.PROBLEM_PREFIX + "resourceInUse", resp.json()
        assert rname in names, f"rule removed although the call answered 409: {names}"
    else:
        raise AssertionError(f"answered {resp.status_code}, expected 204 or 409: {resp.text[:300]}")


@step('no second MIME type with the value "{value:Q}" ignoring case exists')
def mime_single(context, value):
    value = R(context, value).lower()
    found = [m for m in domain.all_mime_types(context) if m["value"].lower() == value]
    assert len(found) <= 1, f"{len(found)} MIME types with value {value}: {found}"


@step('the validation service redirects "{suffix:Q}" to the rule target "{target:Q}"')
def validation_redirect(context, suffix, target):
    from obtest import stubs
    location = f"{config.VALIDATION_BASE}/{context.rid}/{target}"
    stubs.stub_json(context, "POST", f"/validation/{context.rid}/{suffix}", 302, body="",
                    headers={"Location": location})

# The UI steps of the rule form live in ui_governance_steps.py (step 60).
