"""UI steps of the template manager: onboarding procedure templates, document templates, identity
attributes of a template and validation rules."""
import datetime as dt
import re

from behave import step

from ui_common import (R, body, button, click_button, dialog, dialog_confirm_button, domain, expect, field, flat_rules,
                       goto, main, norm, open_tab, open_tab_if_any, pg, rules_of, section, template_of, ui,
                       visible, wait_dialog, wait_text)
from onb import stubs
from onb.http import call

PTYPE_LABEL = {"CONSUMER": "Consumer", "DATA_PROVIDER": "Data Provider",
               "INFRASTRUCTURE_PROVIDER": "Infrastructure Provider", "APPLICATION_PROVIDER": "Application Provider"}


def _ptype_label(context, ptype):
    ptype = R(context, ptype)
    return PTYPE_LABEL.get(ptype, ptype)


def _panel(context):
    """The innermost visible tab panel (section tab inside the participant type tab), else main."""
    panels = visible(pg(context).get_by_role("tabpanel"))
    return panels.last if panels.count() else main(context)


def _type_panel(context):
    panels = visible(pg(context).get_by_role("tabpanel"))
    return panels.first if panels.count() else main(context)


def open_template(context, ptype):
    goto(context, ui.url(context, "templates"))
    open_tab(context, _ptype_label(context, ptype))


# ---------------------------------------------------------------- summary and navigation


@step('{user:U} opens the tab "{name:Q}"')
@step('on the template page the user opens the tab "{name:Q}"')
def open_named_tab(context, name, user=None):
    name = R(context, name)
    open_tab(context, name)
    if getattr(context, "update_mode", False):
        # on the update page every section is in edit mode: open the section's editor when it has one
        b = button(pg(context), f"Edit {name}")
        if b.count():
            b.first.click()
            ui.settle(pg(context), 300)


@step('the page has the tabs "{names:Q}"')
def has_tabs(context, names):
    for n in [x.strip() for x in names.split(",")]:
        expect(visible(pg(context).get_by_role("tab", name=ui.rx(n, whole=True))).first, f"tab {n}").to_be_visible()


@step('the tab shows the participant type name "{label:Q}"')
def tab_ptype(context, label):
    expect(_type_panel(context)).to_contain_text(ui.rx(R(context, label)))


@step('the tab shows the documents "{names:Q}"')
def tab_docs(context, names):
    for n in [x.strip() for x in R(context, names).split(",")]:
        expect(_type_panel(context)).to_contain_text(n)


EDIT_PROC_RX = re.compile(r"^\s*edit(\s+(details|procedure|onboarding procedure))?\s*$", re.I)


@step('the page shows an enabled action to edit the procedure')
def edit_action(context):
    b = visible(_type_panel(context).get_by_role("button", name=EDIT_PROC_RX))
    expect(b.first).to_be_enabled()


@step('{user:U} opens the administration template list for "{ptype:Q}"')
def open_tpl_list_type(context, user, ptype):
    open_template(context, ptype)


@step('{user:U} opens the detail page of the template for "{ptype:Q}"')
@step('the user opens the onboarding procedure of "{label:Q}"')
@step('{user:U} opens the template page for "{ptype:Q}"')
def open_template_step(context, ptype=None, user=None, label=None):
    if label is not None:
        goto(context, ui.url(context, "templates"))
        open_tab(context, R(context, label))
    else:
        open_template(context, ptype)


@step('the dashboard shows the template management page')
def template_page_shown(context):
    expect(visible(pg(context).get_by_role("tab", name=re.compile(r"^\s*consumer\s*$", re.I))).first).to_be_visible()


@step('{user:U} opens the update page of the template for "{ptype:Q}"')
def open_update(context, user, ptype):
    open_template(context, ptype)
    b = visible(_type_panel(context).get_by_role("button", name=EDIT_PROC_RX)).first
    expect(b).to_be_enabled()
    b.click()
    ui.settle(pg(context), 300)
    context.update_mode = True


@step('{user:U} opens the documents tab of the template for "{ptype:Q}"')
def open_docs_tab(context, user, ptype):
    open_template(context, ptype)
    open_tab(context, "Documents")


@step('{user:U} opens the documents tab of the template for "{ptype:Q}" in edit mode')
def open_docs_edit(context, user, ptype):
    open_docs_tab(context, user, ptype)
    click_button(context, "Edit Documents")


@step('{user:U} opens the Rules tab of the template for "{ptype:Q}"')
def open_rules_tab(context, user, ptype):
    open_template(context, ptype)
    open_tab(context, "Rules")


@step('{user:U} opens the Identity Attributes tab of the template for "{ptype:Q}"')
def open_ia_tab(context, user, ptype):
    open_template(context, ptype)
    open_tab(context, "Identity Attributes")


@step('the user clicks "{name:Q}"')
@step('on the template page the user clicks "{name:Q}"')
def user_clicks(context, name):
    name = R(context, name)
    page = pg(context)
    rx = ui.rx(name, whole=True)
    for role in ("button", "tab", "menuitem", "option", "link"):
        loc = visible(page.get_by_role(role, name=rx))
        if loc.count():
            loc.first.click()
            ui.settle(page, 300)
            return
    raise AssertionError(f"nothing named {name!r} to click")


@step('on the template page the user clicks "{a:Q}" and then "{b:Q}"')
def user_clicks_two(context, a, b):
    user_clicks(context, a)
    user_clicks(context, b)


# ---------------------------------------------------------------- procedure form

def _is_required(loc):
    return bool(loc.evaluate("e => e.required || e.getAttribute('aria-required') === 'true'"))


def _options(loc):
    return [norm(x) for x in loc.evaluate(
        "e => Array.from(e.options || []).filter(o => !o.disabled).map(o => o.label || o.text)")]


@step('the form has a mandatory time unit choice with the options "{names:Q}"')
def time_unit_choice(context, names):
    f = field(pg(context), re.compile(r"time\s+unit|unit", re.I)).first
    expect(f).to_be_visible()
    opts = [o.lower() for o in _options(f)]
    for n in [x.strip() for x in names.split(",")]:
        assert n.lower() in opts, f"time unit {n} not offered: {opts}"
    assert _is_required(f), "the time unit choice is not mandatory"


@step('the form has an optional multiline field "{label:Q}"')
def multiline_field(context, label):
    f = field(pg(context), ui.rx(R(context, label))).first
    expect(f).to_be_visible()
    assert f.evaluate("e => e.tagName.toLowerCase()") == "textarea", f"{label} is not a multiline field"
    assert not _is_required(f), f"{label} is mandatory"


@step('{user:U} sets the expiration timeframe to "{n:Q}" "{unit:Q}"')
def set_timeframe(context, user, n, unit):
    page = pg(context)
    field(page, re.compile(r"expiration\s+timeframe|timeframe", re.I)).first.fill(R(context, n))
    f = field(page, re.compile(r"time\s+unit|unit", re.I)).first
    f.select_option(label=R(context, unit))


@step('{user:U} fills the application instructions with "{a:Q}" and "{b:Q}" on two lines')
def fill_instructions(context, user, a, b):
    f = field(pg(context), re.compile(r"application\s+instructions", re.I)).first
    f.fill(R(context, a) + "\n" + R(context, b))


def _last_field(context, label_rx, scope=None):
    loc = field(scope or _panel(context), label_rx)
    expect(loc.first).to_be_visible()
    return loc.last


def _select_label(loc, text):
    labels = _options(loc)
    match = [x for x in labels if x.lower() == text.lower()] or [x for x in labels if text.lower() in x.lower()]
    assert match, f"no option {text!r} in {labels}"
    loc.select_option(label=match[0])


def _choose_menu_item(context, name):
    page = pg(context)
    item = visible(page.get_by_role("menuitem", name=ui.rx(name, whole=True)).or_(
        page.get_by_role("option", name=ui.rx(name, whole=True))))
    expect(item.first).to_be_visible()
    item.first.click()
    ui.settle(page, 300)


@step('{user:U} adds a document with the name "{name:Q}", the description "{desc:Q}" and the MIME type "{mime:Q}"')
def add_document(context, user, name, desc, mime):
    page = pg(context)
    add = button(page, "Add Documents")
    if add.count():
        add.first.click()
        ui.settle(page, 300)
        menu = visible(page.get_by_role("menuitem", name=ui.rx("User Upload", whole=True)))
        if menu.count():
            menu.first.click()
            ui.settle(page, 300)
    _last_field(context, ui.rx("Document Name")).fill(R(context, name))
    _last_field(context, ui.rx("Document Description")).fill(R(context, desc))
    _select_label(_last_field(context, re.compile(r"mime", re.I)), R(context, mime))
    page.wait_for_timeout(300)


@step('every new document has a mandatory name field')
def doc_names_required(context):
    names = field(_panel(context), ui.rx("Document Name"))
    assert names.count(), "no document name field"
    for i in range(names.count()):
        assert _is_required(names.nth(i)) or names.nth(i).get_attribute("aria-invalid") is not None, \
            f"document name field {i + 1} is not mandatory"


@step('the last "{label:Q}" field is required')
def last_field_required(context, label):
    f = _last_field(context, ui.rx(R(context, label)))
    if _is_required(f):
        return
    f.fill("")
    f.blur()
    expect(f).to_have_attribute("aria-invalid", "true")


@step('the name field of the new document shows a required-field error')
def name_required_error(context):
    f = _last_field(context, ui.rx("Document Name"))
    f.blur()
    expect(f).to_have_attribute("aria-invalid", "true")
    grp = f.locator("xpath=ancestor::*[@role='group' or self::fieldset][1]")
    scope = grp if grp.count() else _panel(context)
    expect(scope).to_contain_text(re.compile(r"required", re.I))


@step('the page confirms that the procedure was saved')
def procedure_saved(context):
    wait_text(body(context), re.compile(r"saved|created|success", re.I))


@step('the tab "{tab:Q}" shows the document "{name:Q}" with the description "{desc:Q}" and the MIME type "{mime:Q}"')
def tab_doc_row(context, tab, name, desc, mime):
    open_tab(context, R(context, tab))
    open_tab_if_any(context, "Documents")
    row = visible(_panel(context).get_by_role("row").filter(has_text=ui.rx(R(context, name)))).first
    expect(row).to_be_visible()
    expect(row).to_contain_text(R(context, desc))
    expect(row).to_contain_text(R(context, mime))


@step('the template for "{ptype:Q}" has the expiration timeframe {n:d} "{unit:Q}"')
def tpl_timeframe(context, ptype, n, unit):
    t = template_of(context, ptype)
    assert (t.get("expirationTimeframe"), t.get("expirationTimeframeTimeUnit")) == (n, R(context, unit)), \
        f"timeframe {t.get('expirationTimeframe')} {t.get('expirationTimeframeTimeUnit')}"


@step('the template for "{ptype:Q}" has the application instructions "{text:Q}"')
def tpl_instructions(context, ptype, text):
    want = R(context, text).replace("\\n", "\n")
    got = (template_of(context, ptype).get("applicationInstructions") or "").replace("\r\n", "\n")
    assert got == want, f"instructions {got!r}, expected {want!r}"


@step('the template for "{ptype:Q}" has a document template named "{name:Q}"')
def tpl_has_doc(context, ptype, name):
    names = [d.get("name") for d in template_of(context, ptype).get("documentTemplates") or []]
    assert R(context, name) in names, f"document templates {names}"


@step('the standard "{ptype:Q}" template is restored after the scenario')
def restore_standard(context, ptype):
    ptype = R(context, ptype)

    def restore():
        domain.fresh_template(context, ptype)
    context.add_cleanup(restore)


@step('the page shows the expiration timeframe "{n:Q}" with the unit "{unit:Q}"')
def shows_timeframe(context, n, unit):
    expect(_type_panel(context)).to_contain_text(re.compile(rf"(?<!\d){re.escape(R(context, n))}\s*{re.escape(R(context, unit))}", re.I))


@step('{user:U} changes the name of the document "{old:Q}" to "{new:Q}"')
def rename_doc(context, user, old, new):
    old, new = R(context, old), R(context, new)
    names = field(_panel(context), ui.rx("Document Name"))
    for i in range(names.count()):
        if names.nth(i).input_value() == old:
            names.nth(i).fill(new)
            return
    raise AssertionError(f"no document name field holding {old}")


@step('the documents tab lists the names "{names:Q}"')
def docs_tab_lists(context, names):
    for n in [x.strip() for x in R(context, names).split(",")]:
        expect(visible(_panel(context).get_by_role("cell", name=ui.rx(n, whole=True))).first).to_be_visible()


@step('the page shows the application instructions "{a:Q}" and "{b:Q}"')
def shows_instructions(context, a, b):
    wait_text(main(context), R(context, a))
    wait_text(main(context), R(context, b))


def _delete_doc(context, name):
    page = pg(context)
    rx = re.compile(r"(remove|delete).*" + re.escape(name), re.I)
    b = visible(_panel(context).get_by_role("button", name=rx))
    expect(b.first).to_be_visible()
    b.first.click()
    ui.settle(page, 300)
    d = dialog(context)
    if d.count() and d.is_visible():
        dialog_confirm_button(d).click()
        ui.settle(page, 300)


@step('{user:U} tries to delete the document "{name:Q}"')
@step('on the template page the user deletes the document template "{name:Q}" and saves')
def try_delete_doc(context, name, user=None):
    page = pg(context)
    if not visible(_panel(context).get_by_role("button", name=re.compile(r"(remove|delete)", re.I))).count():
        b = button(page, "Edit Documents")
        if b.count():
            b.first.click()
            ui.settle(page, 300)
    _delete_doc(context, R(context, name))
    save = button(page, "Save Changes")
    if save.count() and save.first.is_enabled():
        save.first.click()
        ui.settle(page)


LINKED_RX = re.compile(r"linked to (one or more )?(validation )?rules?|used (by|in) .{0,30}rules?", re.I)


@step('the page shows a message that the document cannot be deleted because it is linked to one or more validation rules')
@step('the template page says that the document cannot be deleted because it is linked to one or more validation rules')
def linked_msg(context):
    wait_text(body(context), LINKED_RX)


@step('the template page shows the document template "{name:Q}"')
def tpl_page_doc(context, name):
    page = pg(context)
    ui.settle(page, 500)
    expect(main(context)).to_contain_text(R(context, name))


@step('the dropdown list contains the item "{name:Q}"')
def dropdown_contains(context, name):
    page = pg(context)
    item = visible(page.get_by_role("menuitem", name=ui.rx(R(context, name), whole=True)).or_(
        page.get_by_role("option", name=ui.rx(R(context, name), whole=True))))
    expect(item.first).to_be_visible()


@step('the dropdown list does not contain the item "{name:Q}"')
def dropdown_not(context, name):
    page = pg(context)
    expect(visible(page.get_by_role("menuitem").or_(page.get_by_role("option"))).first).to_be_visible()
    item = visible(page.get_by_role("menuitem", name=ui.rx(R(context, name), whole=True)).or_(
        page.get_by_role("option", name=ui.rx(R(context, name), whole=True))))
    expect(item).to_have_count(0)


@step('the item "{name:Q}" of the dropdown list is disabled')
def item_disabled(context, name):
    page = pg(context)
    item = visible(page.get_by_role("menuitem", name=ui.rx(R(context, name), whole=True)).or_(
        page.get_by_role("option", name=ui.rx(R(context, name), whole=True)))).first
    expect(item).to_be_visible()
    expect(item).to_be_disabled()


@step('the item "{name:Q}" of the dropdown list is enabled')
def item_enabled(context, name):
    page = pg(context)
    item = visible(page.get_by_role("menuitem", name=ui.rx(R(context, name), whole=True)).or_(
        page.get_by_role("option", name=ui.rx(R(context, name), whole=True)))).first
    expect(item).to_be_visible()
    expect(item).to_be_enabled()


@step('{user:U} chooses the item "{name:Q}"')
@step('on the template page the user picks "{name:Q}" in the Add Documents list')
def choose_item(context, name, user=None):
    _choose_menu_item(context, R(context, name))


@step('the new document form has "{label:Q}" set to "{value:Q}"')
@step('the template page document form field "{label:Q}" holds "{value:Q}"')
def new_doc_value(context, label, value):
    f = _last_field(context, ui.rx(R(context, label), whole=True))
    expect(f).to_have_value(R(context, value))


@step('the new document form has the toggle "{label:Q}" off')
@step('the template page document form toggle "{label:Q}" is off')
def new_doc_toggle(context, label):
    page = pg(context)
    loc = visible(_panel(context).get_by_role("switch", name=ui.rx(R(context, label), whole=True)).or_(
        _panel(context).get_by_role("checkbox", name=ui.rx(R(context, label), whole=True))))
    expect(loc.last).not_to_be_checked()
    del page


@step('the new document form shows the read-only "{label:Q}" "{value:Q}"')
@step('the template page document form field "{label:Q}" is read-only and holds "{value:Q}"')
def new_doc_readonly(context, label, value):
    f = _last_field(context, ui.rx(R(context, label), whole=True))
    expect(f).to_have_value(re.compile(re.escape(R(context, value)), re.I))
    expect(f).not_to_be_editable()


# ---------------------------------------------------------------- identity attributes of a template


@step('the identity attribute list is empty')
def ia_empty(context):
    ui.settle(pg(context), 500)
    expect(_panel(context)).not_to_contain_text(re.compile(r"ONB_TEST_"))


@step('the template page identity attribute list shows "{code:Q}"')
def tpl_ia_shows(context, code):
    expect(_panel(context)).to_contain_text(R(context, code))


@step('the identity attributes of the template for "{ptype:Q}" are "{codes:Q}"')
def tpl_attributes(context, ptype, codes):
    want = sorted(c.strip() for c in R(context, codes).split(",") if c.strip())

    def got():
        t = template_of(context, ptype)
        resp = call("manager1", "GET", f"/v1/onboardingProcedureTemplates/{t['id']}/identityAttributes")
        items = resp.json if isinstance(resp.json, list) else (resp.json or {}).get("content") or []
        return sorted(i.get("code") for i in items)
    ui.wait_until(lambda: got() == want, message=f"template attributes {got()}, expected {want}")


# ---------------------------------------------------------------- rules

RULE_FIELDS = {
    "rule name": re.compile(r"^\s*rule\s+name", re.I),
    "rule description": re.compile(r"^\s*rule\s+description", re.I),
    "document template": re.compile(r"^\s*document(\s+template)?\s*\*?\s*$", re.I),
    "enabled": re.compile(r"^\s*enabled\s*$", re.I),
    "required": re.compile(r"^\s*required\s*$", re.I),
    "autoapprove": re.compile(r"^\s*auto\s*-?approve\s*$", re.I),
    "validation service endpoint": re.compile(r"endpoint|validation\s+(uri|url)|\buri\b|\burl\b", re.I),
}


def _rules_panel(context):
    return _panel(context)


def _rule_group(context, name):
    """The form or entry of one rule: a group whose name or text holds the rule name."""
    name = R(context, name)
    p = _rules_panel(context)
    loc = visible(p.get_by_role("group", name=re.compile(re.escape(name))))
    if loc.count():
        return loc.first
    loc = visible(p.get_by_role("group").filter(has=p.get_by_role("textbox").filter(has_text=re.compile(""))))
    for i in range(loc.count()):
        names = field(loc.nth(i), RULE_FIELDS["rule name"])
        if names.count() and names.first.input_value().startswith(name):
            return loc.nth(i)
    raise AssertionError(f"no rule {name} on the page")


@step('the rule list shows "{names:Q}"')
def rule_list_shows(context, names):
    for n in [x.strip() for x in R(context, names).split(",")]:
        expect(_rules_panel(context)).to_contain_text(n)


@step('the page shows a message that no rules can be created without documents')
def no_rules_without_docs(context):
    wait_text(_rules_panel(context), re.compile(r"(no|cannot|can't|can not).{0,40}rules?.{0,60}document|document.{0,60}(before|first).{0,40}rules?", re.I))


@step('the page offers to create a rule of type "{rtype:Q}"')
def offers_rule_type(context, rtype):
    page = pg(context)
    if not visible(page.get_by_role("menuitem")).count():
        click_button(context, "Add Rules")
    item = visible(page.get_by_role("menuitem", name=ui.rx(R(context, rtype), whole=True))).first
    expect(item).to_be_visible()
    expect(item).to_be_enabled()
    page.keyboard.press("Escape")
    ui.settle(page, 200)


@step('{user:U} starts a new rule of type "{rtype:Q}"')
def start_rule(context, user, rtype):
    page = pg(context)
    if not visible(page.get_by_role("menuitem")).count():
        click_button(context, "Add Rules")
    _choose_menu_item(context, R(context, rtype))


@step('the rule form has the fields "{names:Q}"')
def rule_form_fields(context, names):
    p = _rules_panel(context)
    for n in [x.strip() for x in names.split(",")]:
        expect(field(p, RULE_FIELDS[n]).last, f"rule field {n}").to_be_visible()


def _fill_last(context, key, value):
    _last_field(context, RULE_FIELDS[key], _rules_panel(context)).fill(value)


def _select_doc(context, doc):
    f = _last_field(context, RULE_FIELDS["document template"], _rules_panel(context))
    _select_label(f, doc)


@step('{user:U} fills the rule form with the name "{name:Q}", the description "{desc:Q}" and the document "{doc:Q}"')
def fill_rule(context, user, name, desc, doc):
    _fill_last(context, "rule name", R(context, name))
    _fill_last(context, "rule description", R(context, desc))
    _select_doc(context, R(context, doc))


@step('{user:U} fills the rule form with the name "{name:Q}" and the description "{desc:Q}"')
def fill_rule_nodoc(context, user, name, desc):
    _fill_last(context, "rule name", R(context, name))
    _fill_last(context, "rule description", R(context, desc))


@step('{user:U} fills the validation service endpoint with "{uri:Q}"')
def fill_endpoint(context, user, uri):
    key = re.fullmatch(r"\{VALIDATION:(\w+)\}", uri)
    if key and key.group(1) not in context.validator_mappings:
        stubs.set_validator(context, key.group(1))
    _fill_last(context, "validation service endpoint", R(context, uri))


def _rule_matches(rule, name, context):
    n = rule.get("name") or ""
    return n == name or n == f"{name} {context.rid}"


def _find_rule(context, name):
    tpl = context.current_template or domain.get_template_by_type(context, "CONSUMER")
    for r in flat_rules(rules_of(tpl["id"])):
        if _rule_matches(r, R(context, name), context):
            return r
    return None


@step('the template has a rule named "{name:Q}" of type "{rtype:Q}"')
def has_rule_type(context, name, rtype):
    r = ui.wait_until(lambda: _find_rule(context, name), message=f"no rule {R(context, name)} in the template")
    assert r.get("ruleType") == R(context, rtype), f"rule {name} has the type {r.get('ruleType')}"


@step('the template has a rule named "{name:Q}" of type "{rtype:Q}" with {n:d} children')
def has_rule_children(context, name, rtype, n):
    has_rule_type(context, name, rtype)
    r = _find_rule(context, name)
    kids = r.get("rules") or r.get("children") or []
    assert len(kids) == n, f"rule {name} has {len(kids)} children"


@step('the template has a rule named "{name:Q}" with the description "{desc:Q}"')
def has_rule_desc(context, name, desc):
    want = R(context, desc)
    ui.wait_until(lambda: (_find_rule(context, name) or {}).get("description") == want,
                  message=f"rule {R(context, name)} has the description {(_find_rule(context, name) or {}).get('description')!r}")


@step('the form of the rule "{name:Q}" has every field editable except the rule type')
def rule_fields_editable(context, name):
    g = _rule_group(context, name)
    rt = field(g, re.compile(r"^\s*rule\s+type", re.I))
    if rt.count():
        expect(rt.first).not_to_be_editable()
    for key in ("rule name", "rule description"):
        expect(field(g, RULE_FIELDS[key]).first).to_be_editable()
    for key in ("enabled", "required", "autoapprove"):
        expect(field(g, RULE_FIELDS[key]).first).to_be_enabled()


@step('{user:U} changes the description of the rule "{name:Q}" to "{desc:Q}"')
def change_rule_desc(context, user, name, desc):
    g = _rule_group(context, name)
    field(g, RULE_FIELDS["rule description"]).first.fill(R(context, desc))


@step('{user:U} clicks the action to add a child rule')
def add_child_action(context, user):
    b = visible(_rules_panel(context).get_by_role("button", name=re.compile(r"add\s+child", re.I))).last
    expect(b).to_be_enabled()
    b.click()
    ui.settle(pg(context), 300)


@step('the child rule types offered are "{names:Q}"')
def child_types(context, names):
    page = pg(context)
    items = [norm(t) for t in visible(page.get_by_role("menuitem")).all_inner_texts()]
    for n in [x.strip() for x in names.split(",")]:
        assert any(i.lower() == n.lower() for i in items), f"child type {n} not offered: {items}"
    page.keyboard.press("Escape")


@step('{user:U} adds a child rule of type "{rtype:Q}" named "{name:Q}" on "{doc:Q}"')
def add_child(context, user, rtype, name, doc):
    page = pg(context)
    if not visible(page.get_by_role("menuitem")).count():
        add_child_action(context, user)
    _choose_menu_item(context, R(context, rtype))
    _fill_last(context, "rule name", R(context, name))
    _fill_last(context, "rule description", R(context, name))
    _select_doc(context, R(context, doc))


@step('the Rules tab is read-only again')
def rules_read_only(context):
    expect(button(pg(context), "Edit Rules").first).to_be_visible()
    expect(button(pg(context), "Save Changes")).to_have_count(0)


@step('the heading of "{name:Q}" has editable fields "{names:Q}"')
def heading_fields(context, name, names):
    g = _rule_group(context, name)
    for n in [x.strip() for x in names.split(",")]:
        f = field(g, RULE_FIELDS[n]).first
        expect(f).to_be_enabled()


def _child_button(context, child, verb_rx):
    p = _rules_panel(context)
    rx = re.compile(verb_rx + r".*" + re.escape(R(context, child)), re.I)
    b = visible(p.get_by_role("button", name=rx))
    if b.count():
        return b.first
    g = _rule_group(context, child)
    b = visible(g.get_by_role("button", name=re.compile(verb_rx, re.I)))
    expect(b.first).to_be_visible()
    return b.first


@step('{user:U} clicks the edit icon of the child rule "{child:Q}"')
def edit_child(context, user, child):
    _child_button(context, child, r"edit").click()
    ui.settle(pg(context), 300)


@step('the child rule "{child:Q}" is in edit mode')
def child_edit_mode(context, child):
    g = _rule_group(context, child)
    expect(field(g, RULE_FIELDS["rule name"]).first).to_be_editable()


@step('the rule menu highlights "{child:Q}"')
def menu_highlight(context, child):
    p = pg(context)
    rx = re.compile(re.escape(R(context, child)))
    loc = p.locator("[aria-current]:not([aria-current=false]), [aria-selected=true]").filter(has_text=rx)
    expect(visible(loc).first).to_be_visible()


@step('{user:U} clicks the trash icon of the child rule "{child:Q}"')
@step('{user:U} clicks the trash icon of the rule "{child:Q}"')
def trash_child(context, user, child):
    _child_button(context, child, r"(delete|remove|trash)").click()
    ui.settle(pg(context), 300)


@step('{user:U} clears the name of the child rule "{child:Q}"')
@step('{user:U} clears the name of the rule "{child:Q}"')
def clear_name(context, user, child):
    g = _rule_group(context, child)
    f = field(g, RULE_FIELDS["rule name"]).first
    f.fill("")
    f.blur()


@step('{user:U} clears the description of the child rule "{child:Q}"')
def clear_desc(context, user, child):
    g = _rule_group(context, child)
    f = field(g, RULE_FIELDS["rule description"]).first
    f.fill("")
    f.blur()


@step('{user:U} clears the validation service endpoint of "{child:Q}"')
def clear_endpoint(context, user, child):
    g = _rule_group(context, child)
    f = field(g, RULE_FIELDS["validation service endpoint"]).first
    f.fill("")
    f.blur()


@step('{user:U} sets a "{to_label:Q}" before "{from_label:Q}" on "{child:Q}"')
def valid_to_before(context, user, to_label, from_label, child):
    g = _rule_group(context, child)
    frm = field(g, ui.rx(from_label, whole=True)).first
    start = frm.input_value() or dt.date.today().isoformat()
    day = dt.date.fromisoformat(start[:10]) - dt.timedelta(days=1)
    to = field(g, ui.rx(to_label, whole=True)).first
    to.fill(day.isoformat())
    to.blur()


@step('{user:U} removes the child rule "{child:Q}" after confirming')
def remove_child(context, user, child):
    trash_child(context, user, child)
    d = dialog(context)
    if d.count() and d.is_visible():
        dialog_confirm_button(d).click()
        ui.settle(pg(context), 300)


@step('the invalid field is highlighted')
def invalid_highlighted(context):
    p = _rules_panel(context)

    def ok():
        if visible(p.locator("[aria-invalid=true]")).count():
            return True
        return visible(p.get_by_role("alert")).count() or visible(
            p.get_by_text(re.compile(r"at least two|required|invalid|must be|before", re.I))).count()
    ui.wait_until(ok, message="no field is marked as invalid")


@step('{user:U} expands the rule "{name:Q}"')
def expand_rule(context, user, name):
    p = _rules_panel(context)
    rx = re.compile(re.escape(R(context, name)))
    b = visible(p.locator("[aria-expanded]").filter(has_text=rx).or_(
        p.get_by_role("button", name=re.compile(r"expand.*" + re.escape(R(context, name)), re.I))))
    if b.count():
        if b.first.get_attribute("aria-expanded") != "true":
            b.first.click()
    else:
        # a disclosure of the child rules inside the rule's entry ('Child rules' in SIMPL-8500)
        entry = visible(p.get_by_role("article").or_(p.get_by_role("listitem")).filter(has_text=rx)).first
        expect(entry).to_be_visible()
        toggle = visible(entry.get_by_text(re.compile(r"child rules", re.I))).first
        expect(toggle).to_be_visible()
        toggle.click()
    ui.settle(pg(context), 300)


@step('the rule "{name:Q}" shows the children "{names:Q}"')
def rule_children_shown(context, name, names):
    for n in [x.strip() for x in R(context, names).split(",")]:
        expect(visible(_rules_panel(context).get_by_text(n)).first).to_be_visible()


@step('{user:U} clicks the preview title of the rule "{name:Q}"')
def preview_title(context, user, name):
    p = _rules_panel(context)
    rx = re.compile(re.escape(R(context, name)))
    t = visible(p.get_by_role("button", name=rx).or_(p.get_by_role("link", name=rx)).or_(p.get_by_role("heading", name=rx)))
    expect(t.first).to_be_visible()
    t.first.click()
    ui.settle(pg(context), 300)


@step('the preview of "{name:Q}" shows its details and the children "{names:Q}"')
def preview_shown(context, name, names):
    d = dialog(context)
    scope = d if d.count() and d.is_visible() else _rules_panel(context)
    expect(scope).to_contain_text(re.compile(r"composite", re.I))
    for n in [x.strip() for x in R(context, names).split(",")]:
        expect(scope).to_contain_text(n)


# ---------------------------------------------------------------- eIDAS rule form


def _eidas_form(context):
    return _rules_panel(context)


def _required_with_max(context, label, n):
    f = _last_field(context, ui.rx(label), _eidas_form(context))
    assert _is_required(f), f"{label} is not required"
    maxlen = f.get_attribute("maxlength")
    if maxlen:
        assert int(maxlen) <= n, f"{label} allows {maxlen} characters"
        return
    f.fill("x" * (n + 1))
    f.blur()
    ok = len(f.input_value()) <= n or f.get_attribute("aria-invalid") == "true"
    f.fill("")
    assert ok, f"{label} accepts more than {n} characters"


@step('the rule form has a required "{label:Q}" of at most 255 characters')
def req_255(context, label):
    _required_with_max(context, R(context, label), 255)


@step('the rule form has a required "{label:Q}" of at most 500 characters')
def req_500(context, label):
    _required_with_max(context, R(context, label), 500)


@step('the rule form has a required "{label:Q}" set to "{value:Q}"')
def req_set_to(context, label, value):
    f = _last_field(context, ui.rx(R(context, label), whole=True), _eidas_form(context))
    tag = f.evaluate("e => e.tagName.toLowerCase()")
    shown = f.evaluate("e => e.options ? e.options[e.selectedIndex].text : e.value") if tag == "select" else f.input_value()
    assert R(context, value).lower() in norm(shown).lower(), f"{label} shows {shown!r}"
    assert _is_required(f) or not f.is_editable(), f"{label} is not required"


@step('the rule form has a required "{a:Q}" and an optional "{b:Q}"')
def req_and_optional(context, a, b):
    fa = _last_field(context, ui.rx(R(context, a), whole=True), _eidas_form(context))
    fb = _last_field(context, ui.rx(R(context, b), whole=True), _eidas_form(context))
    assert _is_required(fa), f"{a} is not required"
    assert not _is_required(fb), f"{b} is required"


def _choice_options(context, label):
    p = _eidas_form(context)
    f = field(p, ui.rx(label, whole=True))
    if f.count() and f.last.evaluate("e => e.tagName.toLowerCase()") == "select":
        return f.last, _options(f.last)
    grp = visible(p.get_by_role("radiogroup", name=ui.rx(label)).or_(p.get_by_role("group", name=ui.rx(label, whole=True))))
    expect(grp.first).to_be_visible()
    radios = grp.first.get_by_role("radio")
    return grp.first, [norm(radios.nth(i).get_attribute("aria-label") or radios.nth(i).evaluate(
        "e => (e.labels && e.labels[0] && e.labels[0].innerText) || ''")) for i in range(radios.count())]


def _choose(context, label, option):
    f, opts = _choice_options(context, label)
    if f.evaluate("e => e.tagName.toLowerCase()") == "select":
        _select_label(f, option)
    else:
        f.get_by_role("radio", name=ui.rx(option)).first.check()
    pg(context).wait_for_timeout(300)


@step('the rule form has a required "{label:Q}" choice with "{a:Q}" and "{b:Q}"')
@step('the rule form has a required "{label:Q}" list with "{a:Q}" and "{b:Q}"')
def req_choice(context, label, a, b):
    f, opts = _choice_options(context, R(context, label))
    low = [o.lower() for o in opts]
    for x in (a, b):
        assert R(context, x).lower() in low, f"{label} does not offer {x}: {opts}"
    assert _is_required(f) or f.evaluate("e => !!e.querySelector('[required],[aria-required=true]')"), \
        f"{label} is not required"


@step('the rule form has a required "{label:Q}" list filtered by the chosen person type')
def attr_filtered(context, label):
    _choose(context, "Applicable To", "Natural Person")
    f, natural = _choice_options(context, R(context, label))
    assert _is_required(f), f"{label} is not required"
    _choose(context, "Applicable To", "Legal Person")
    _, legal = _choice_options(context, R(context, label))
    assert natural and legal and set(natural) != set(legal), f"the attribute list does not change: {natural} / {legal}"


@step('the "{label:Q}" field is enabled and required only when the condition is "{cond:Q}"')
def value_only_contains(context, label, cond):
    f_cond, opts = _choice_options(context, "Condition")
    for o in opts:
        if not o or o.lower().startswith("select"):
            continue
        _choose(context, "Condition", o)
        v = _last_field(context, ui.rx(R(context, label), whole=True), _eidas_form(context))
        if o.upper() == R(context, cond).upper():
            expect(v).to_be_enabled()
            assert _is_required(v), f"{label} not required for {o}"
        else:
            assert (not v.is_enabled()) or not _is_required(v), f"{label} enabled and required for {o}"


@step('the rule form has the checkboxes "{names:Q}"')
def rule_checkboxes(context, names):
    p = _eidas_form(context)
    for n in [x.strip() for x in names.split(",")]:
        loc = visible(p.get_by_role("checkbox", name=ui.rx(n, whole=True)).or_(p.get_by_role("switch", name=ui.rx(n, whole=True))))
        expect(loc.last, f"checkbox {n}").to_be_visible()


@step('{user:U} fills the eIDAS rule form with the name "{name:Q}", the person type "{ptype:Q}", the first offered attribute and the condition "{cond:Q}"')
def fill_eidas_rule(context, user, name, ptype, cond):
    _fill_last(context, "rule name", R(context, name))
    _fill_last(context, "rule description", R(context, name))
    _choose(context, "Applicable To", R(context, ptype))
    f, opts = _choice_options(context, "eIDAS Attribute")
    first = next(o for o in opts if o and not o.lower().startswith("select"))
    _choose(context, "eIDAS Attribute", first)
    _choose(context, "Condition", R(context, cond))
