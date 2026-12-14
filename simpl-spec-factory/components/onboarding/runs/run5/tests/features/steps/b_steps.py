"""Steps of area B: onboarding procedure templates, document templates, MIME types, validation rules and the
eIDAS attribute catalogue (SIMPL-5114, 5115, 6364, 7928, 8410, 8499, 9745, 10510, 18235, 20251, 20519, 20532,
20637, 24176, 24263; D5, D12, D17, D21, D24, D52, D57, D63, D68, CORRECTIONS)."""
import copy

from behave import step

from _shared import R, backend_base, body_from, field, as_text
from onb import domain
from onb.http import call


# ---------------------------------------------------------------- helpers

def _rule_name(context, alias):
    """The stored name of a rule the scenario made under an alias; the alias itself as fallback."""
    alias = R(context, alias)
    saved = context.saved.get("rule:" + alias)
    if saved and saved.get("name"):
        return saved["name"]
    return f"{alias} {context.rid}"


def _template_by_name(context, name):
    tpl = context.saved[R(context, name)]
    return domain.ok(call("manager1", "GET", f"/v1/onboardingProcedureTemplates/{tpl['id']}"), 200).json


def _update_body(tpl):
    """A full PUT body built from a stored template as the API returns it (CORRECTIONS: PUT replaces)."""
    body = {
        "participantType": {"id": (tpl.get("participantType") or {}).get("id")},
        "description": tpl.get("description"),
        "documentTemplates": [],
        "identityAttributes": [{"code": a.get("code")} for a in tpl.get("identityAttributes") or []],
        "expirationTimeframe": tpl.get("expirationTimeframe"),
        "expirationTimeframeTimeUnit": tpl.get("expirationTimeframeTimeUnit"),
    }
    if tpl.get("applicationInstructions") is not None:
        body["applicationInstructions"] = tpl["applicationInstructions"]
    for d in tpl.get("documentTemplates") or []:
        body["documentTemplates"].append({
            "id": d.get("id"), "name": d.get("name"), "description": d.get("description"),
            "mandatory": d.get("mandatory"), "mimeType": {"id": (d.get("mimeType") or {}).get("id")},
            "type": d.get("type")})
    return body


def _apply_overrides(context, body, overrides):
    """Overrides: addDocumentTemplates (append), removeDocumentTemplates (names), changeDocumentTemplates
    ({name: {field: value}}), drop (top-level keys to leave out); any other key replaces the top-level value."""
    overrides = copy.deepcopy(overrides or {})
    add = overrides.pop("addDocumentTemplates", None)
    remove = overrides.pop("removeDocumentTemplates", None) or []
    change = overrides.pop("changeDocumentTemplates", None) or {}
    drop = overrides.pop("drop", None) or []
    for key, value in overrides.items():
        body[key] = value
    docs = [d for d in body.get("documentTemplates") or [] if d.get("name") not in remove]
    for d in docs:
        for k, v in (change.get(d.get("name")) or {}).items():
            d[k] = v
    if add:
        docs = docs + add
    body["documentTemplates"] = domain._expand_doc_templates(context, docs)
    for key in drop:
        body.pop(key, None)
    return body


def _remember_created(context, ptype, resp, name="T"):
    if resp.status == 201 and isinstance(resp.json, dict) and resp.json.get("id"):
        tpl = domain.ok(call("manager1", "GET", f"/v1/onboardingProcedureTemplates/{resp.json['id']}"), 200).json
        domain.remember_template(context, ptype, tpl, name)


def _post_template(context, user, ptype, overrides, base=None):
    ptype = R(context, ptype)
    body = domain.template_body(context, ptype, overrides)
    if overrides and "drop" in overrides:
        for key in overrides["drop"]:
            body.pop(key, None)
        body.pop("drop", None)
    context.response = call(user, "POST", "/v1/onboardingProcedureTemplates", body=body, base=base)
    _remember_created(context, ptype, context.response)


def _put_template(context, user, name, overrides, base=None):
    tpl = _template_by_name(context, name)
    body = _apply_overrides(context, _update_body(tpl), overrides)
    context.response = call(user, "PUT", f"/v1/onboardingProcedureTemplates/{tpl['id']}", body=body, base=base)


def _resolve_eidas(context, spec):
    attr = spec.get("eidasAttribute")
    if isinstance(attr, str) and attr in context.saved:
        spec["eidasAttribute"] = context.saved[attr]
    for child in spec.get("children") or []:
        _resolve_eidas(context, child)
    return spec


def _post_rule(context, user, alias, base=None):
    alias = R(context, alias)
    spec = _resolve_eidas(context, body_from(context, context.text) or {})
    body = domain.rule_body(context, spec, alias)
    tid = context.current_template["id"]
    context.response = call(user, "POST", f"/v1/onboardingProcedureTemplates/{tid}/validationRules",
                            body=body, base=base)
    if context.response.status == 201:
        context.saved["rule:" + alias] = context.response.json
        context.saved[alias] = context.response.json


def _put_rule(context, user, alias, base=None):
    alias = R(context, alias)
    rule = context.saved["rule:" + alias]
    spec = _resolve_eidas(context, body_from(context, context.text) or {})
    spec.setdefault("name", rule.get("name"))
    body = domain.rule_body(context, spec, alias)
    body["id"] = rule["id"]
    tid = context.current_template["id"]
    context.response = call(user, "PUT", f"/v1/onboardingProcedureTemplates/{tid}/validationRules/{rule['id']}",
                            body=body, base=base)
    if context.response.status == 200:
        context.saved["rule:" + alias] = context.response.json
        context.saved[alias] = context.response.json


def _rules_of_template(context):
    tid = context.current_template["id"]
    resp = domain.ok(call("manager1", "GET", f"/v1/onboardingProcedureTemplates/{tid}/validationRules"), 200)
    return (resp.json or {}).get("content") or []


def _templates_of_type(ptype):
    return [t for t in domain.list_templates() if (t.get("participantType") or {}).get("value") == ptype]


def _mimes_with_value(value):
    return [m for m in domain.all_mimes() if m.get("value") == value]


# ---------------------------------------------------------------- templates: sending

@step('{user:U} posts a template for "{ptype:Q}"')
def post_template(context, user, ptype):
    _post_template(context, user, ptype, None)


@step('{user:U} posts a template for "{ptype:Q}" with')
def post_template_with(context, user, ptype):
    _post_template(context, user, ptype, body_from(context, context.text))


@step('{user:U} posts a template for "{ptype:Q}" to the eidas-off backend with')
def post_template_eidas_off(context, user, ptype):
    _post_template(context, user, ptype, body_from(context, context.text), base=backend_base("eidas-off"))


@step('{user:U} puts the template "{name:Q}" unchanged')
def put_template_same(context, user, name):
    _put_template(context, user, name, None)


@step('{user:U} puts the template "{name:Q}" with')
def put_template_with(context, user, name):
    _put_template(context, user, name, body_from(context, context.text))


@step('{user:U} puts the template "{name:Q}" to the eidas-off backend with')
def put_template_eidas_off(context, user, name):
    _put_template(context, user, name, body_from(context, context.text), base=backend_base("eidas-off"))


# ---------------------------------------------------------------- templates: checks

@step('the template list has no template for "{ptype:Q}"')
def no_template_listed(context, ptype):
    found = _templates_of_type(R(context, ptype))
    assert not found, f"a template for {ptype} is stored: {str(found)[:400]}"


@step('the template list has {n:d} template for "{ptype:Q}"')
@step('the template list has {n:d} templates for "{ptype:Q}"')
def n_templates_listed(context, n, ptype):
    found = _templates_of_type(R(context, ptype))
    assert len(found) == n, f"{len(found)} templates for {ptype}, expected {n}"


@step('the template "{name:Q}" field "{path:Q}" is "{value:Q}"')
def template_field_is(context, name, path, value):
    tpl = _template_by_name(context, name)
    try:
        actual = as_text(field(tpl, R(context, path)))
    except KeyError:
        actual = "<absent>"
    assert actual == R(context, value), f"template {path} is {actual!r}, expected {R(context, value)!r}"


@step('the template "{name:Q}" field "{path:Q}" is absent or null')
def template_field_absent(context, name, path):
    tpl = _template_by_name(context, name)
    try:
        actual = field(tpl, R(context, path))
    except KeyError:
        return
    assert actual is None, f"template {path} is {actual!r}, expected absent or null"


@step('the template "{name:Q}" has a document template "{doc:Q}" with "{fld:Q}" "{value:Q}"')
def template_doc_field(context, name, doc, fld, value):
    tpl = _template_by_name(context, name)
    docs = [d for d in tpl.get("documentTemplates") or [] if d.get("name") == R(context, doc)]
    assert docs, f"no document template {doc} in {[d.get('name') for d in tpl.get('documentTemplates') or []]}"
    actual = as_text(field(docs[0], R(context, fld)))
    assert actual == R(context, value), f"document template {doc} {fld} is {actual!r}, expected {value!r}"


@step('the template "{name:Q}" has no document template "{doc:Q}"')
def template_no_doc(context, name, doc):
    tpl = _template_by_name(context, name)
    names = [d.get("name") for d in tpl.get("documentTemplates") or []]
    assert R(context, doc) not in names, f"document template {doc} is stored: {names}"


@step('the template "{name:Q}" has {n:d} document templates of type "{dtype:Q}"')
@step('the template "{name:Q}" has {n:d} document template of type "{dtype:Q}"')
def template_docs_of_type(context, name, n, dtype):
    tpl = _template_by_name(context, name)
    got = [d for d in tpl.get("documentTemplates") or [] if d.get("type") == R(context, dtype)]
    assert len(got) == n, f"{len(got)} document templates of type {dtype}, expected {n}"


@step('the template "{name:Q}" has {n:d} document templates')
def template_doc_count(context, name, n):
    tpl = _template_by_name(context, name)
    got = len(tpl.get("documentTemplates") or [])
    assert got == n, f"{got} document templates, expected {n}"


# ---------------------------------------------------------------- rules

@step('{user:U} posts a rule "{alias:Q}" with')
def post_rule(context, user, alias):
    _post_rule(context, user, alias)


@step('{user:U} posts a rule "{alias:Q}" to the eidas-off backend with')
def post_rule_eidas_off(context, user, alias):
    _post_rule(context, user, alias, base=backend_base("eidas-off"))


@step('the template has the rule "{alias:Q}" made of')
def template_has_rule_made_of(context, alias):
    _post_rule(context, "manager1", alias)
    domain.ok(context.response, 201)


@step('{user:U} puts the rule "{alias:Q}" with')
def put_rule(context, user, alias):
    _put_rule(context, user, alias)


@step('{user:U} puts the rule "{alias:Q}" to the eidas-off backend with')
def put_rule_eidas_off(context, user, alias):
    _put_rule(context, user, alias, base=backend_base("eidas-off"))


@step('{user:U} deletes the rule "{alias:Q}"')
def delete_rule(context, user, alias):
    rule = context.saved["rule:" + R(context, alias)]
    tid = context.current_template["id"]
    context.response = call(user, "DELETE", f"/v1/onboardingProcedureTemplates/{tid}/validationRules/{rule['id']}")


@step('{user:U} replaces the rule list with the rules "{keep:Q}"')
@step('{user:U} replaces the rule list with the rules "{keep:Q}" and the new rules')
def replace_rules(context, user, keep):
    """D52: PUT .../validationRules. Kept rules are sent as stored; new rules come from the docstring as a JSON
    list of rule specs, each with an 'alias'."""
    aliases = [a.strip() for a in R(context, keep).split(",") if a.strip()]
    stored = {r.get("id"): r for r in _rules_of_template(context)}
    content = []
    for alias in aliases:
        rid = context.saved["rule:" + alias]["id"]
        rule = copy.deepcopy(stored[rid])
        rule.pop("used", None)
        content.append(rule)
    new_aliases = []
    for spec in body_from(context, context.text) or []:
        spec = _resolve_eidas(context, spec)
        alias = spec.pop("alias")
        new_aliases.append(alias)
        content.append(domain.rule_body(context, spec, alias))
    tid = context.current_template["id"]
    context.response = call(user, "PUT", f"/v1/onboardingProcedureTemplates/{tid}/validationRules",
                            body={"content": content})
    if context.response.status == 200:
        for item in (context.response.json or {}).get("content") or []:
            for alias in new_aliases:
                if item.get("name") == f"{alias} {context.rid}":
                    context.saved["rule:" + alias] = item
                    context.saved[alias] = item


@step('the rule list of the template has the rule "{alias:Q}"')
def rule_listed(context, alias):
    names = [r.get("name") for r in _rules_of_template(context)]
    assert _rule_name(context, alias) in names, f"rule {alias} not in {names}"


@step('the rule list of the template has the rule "{alias:Q}" with "{fld:Q}" "{value:Q}"')
def rule_listed_with(context, alias, fld, value):
    want = _rule_name(context, alias)
    rules = [r for r in _rules_of_template(context) if r.get("name") == want]
    assert rules, f"rule {alias} not listed"
    actual = as_text(field(rules[0], R(context, fld)))
    assert actual == R(context, value), f"rule {alias} {fld} is {actual!r}, expected {R(context, value)!r}"


@step('the rule list of the template has no rule "{alias:Q}"')
def rule_not_listed(context, alias):
    names = [r.get("name") for r in _rules_of_template(context)]
    assert _rule_name(context, alias) not in names, f"rule {alias} still listed: {names}"


@step('the rule list of the template has {n:d} rules')
@step('the rule list of the template has {n:d} rule')
def rule_count(context, n):
    got = len(_rules_of_template(context))
    assert got == n, f"{got} rules, expected {n}"


@step('the "{ptype:Q}" template is reset to the standard content after the scenario')
def reset_template_later(context, ptype):
    """Registered after a MIME clean-up, so it runs first (LIFO) and frees the MIME type for deletion."""
    ptype = R(context, ptype)
    context.add_cleanup(lambda: domain.fresh_template(context, ptype, name="T-reset"))


# ---------------------------------------------------------------- MIME types

@step('an unsupported MIME value is saved as "{name:Q}"')
def unsupported_mime(context, name):
    value = f"application/x-onb-{context.rid}"
    context.saved[R(context, name)] = {"value": value}

    def _cleanup():
        for m in _mimes_with_value(value):
            call("manager1", "DELETE", f"/v1/mimeTypes/{m['id']}")
    context.add_cleanup(_cleanup)


@step('the MIME list has no type with the value "{value:Q}"')
def mime_absent(context, value):
    found = _mimes_with_value(R(context, value))
    assert not found, f"a MIME type with value {value} is stored: {found}"


@step('the MIME list has {n:d} type with the value "{value:Q}"')
@step('the MIME list has {n:d} types with the value "{value:Q}"')
def mime_count(context, n, value):
    found = _mimes_with_value(R(context, value))
    assert len(found) == n, f"{len(found)} MIME types with value {value}, expected {n}"


# ---------------------------------------------------------------- eIDAS catalogue

@step('an eIDAS attribute for a natural person is saved as "{name:Q}"')
def eidas_natural(context, name):
    cat = domain.eidas_catalogue(context)
    assert cat, "the eIDAS attribute catalogue is empty"
    pick = next((a for a in cat if a.get("personType") == "NATURAL_PERSON"), cat[0])
    context.saved[R(context, name)] = pick


@step('every item of the response list "{path:Q}" has "{fld:Q}" one of "{values:Q}"')
def every_item_one_of(context, path, fld, values):
    body = context.response.json
    items = body if R(context, path) == "" else field(body, R(context, path))
    assert isinstance(items, list) and items, f"{path or 'body'} is not a non-empty list"
    allowed = {v.strip() for v in R(context, values).split(",")}
    bad = [as_text(field(i, fld)) for i in items if as_text(field(i, fld)) not in allowed]
    assert not bad, f"{fld} values outside {sorted(allowed)}: {bad[:10]}"
