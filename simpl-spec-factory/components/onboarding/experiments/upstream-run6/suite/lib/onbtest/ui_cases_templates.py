"""UI cases of the template manager (T2IAA_M) pages: onboarding procedure templates, documents, rules and
identity attributes (D21, D24, D27). Each case drives the browser the way its criterion says."""
import re

from . import config, domain, ui
from .http import call, ok
from .ui_kit import DP, EIDAS_DOC, LABELS
from .ui_cases import case

MANAGER = "manager1"
NO_RULES = re.compile(r"no rules have been created", re.I)
NO_DOCS_FOR_RULES = re.compile(r"no rules can be created|(rules?.*(cannot|can not|can't).*(created|defined|added).*document)"
                               r"|(document.*(first|before).*rules?)|no document", re.I)
INSTRUCTIONS_NOTE = ("Make sure the application instructions info accurately explains the required documents "
                     "and rules defined in this section.")


def rules_of(tid):
    """The template's validation rules (the list operation answers a page: content)."""
    body = ok(call(MANAGER, "GET", f"/v1/onboardingProcedureTemplates/{tid}/validationRules"), 200).json()
    return body.get("content", []) if isinstance(body, dict) else body


def _tpl_page(k, ptype=DP, overrides=None, documents=None, user=MANAGER, base=None):
    tid = k.template(ptype, overrides, documents)
    s = k.session(user, ui.PROCEDURES if base is None else ui.PROCEDURES, base=base)
    k.open_template(s, ptype)
    return s, tid


def _edit_rules(k, s):
    k.open_tab(s, "Rules")
    s.click("Edit Rules")
    return s.page.get_by_role("tabpanel").first


def _add_rule_menu(k, s):
    s.click("Add Rules")
    return s


def _rule_groups(s):
    return s.page.get_by_role("group").filter(has=s.page.get_by_label(ui.ci("Rule Name")))


def _new_rule(k, s, kind):
    """In edit mode: Add Rules, then the button of the rule type; returns the new rule's section."""
    before = s.page.get_by_label(ui.ci("Rule Name")).count()
    _add_rule_menu(k, s)
    s.click(re.compile(r"^\s*" + kind, re.I))
    domain.poll(lambda: s.page.get_by_label(ui.ci("Rule Name")).count() > before, 5,
                message=f"a new {kind} rule section")
    return _rule_groups(s).last


def _rule_fields(k, sec, fields, flags):
    for f in fields:
        k.require(sec.get_by_label(f if isinstance(f, re.Pattern) else ui.ci(f)).count() > 0,
                  f"the rule section has no field '{f}'")
    for fl in flags:
        k.flag(sec, fl)


# ---------------------------------------------------------------- read-only Rules tab (SIMPL-10511, 7923)

for _story in ("10511", "7923"):
    @case(f"SIMPL-{_story}/AC1")
    def rules_none(k):
        s, _ = _tpl_page(k)
        k.open_tab(s, "Rules")
        s.text(NO_RULES)

    @case(f"SIMPL-{_story}/AC2")
    def rules_listed(k):
        k.template(DP)
        r1 = k.rule("P1", {"type": "presence", "document": "Statutes"})
        r2 = k.rule("P2", {"type": "presence", "document": "Main document"})
        s = k.session(MANAGER, ui.PROCEDURES)
        k.open_template(s, DP)
        k.open_tab(s, "Rules")
        s.text(r1["name"])
        s.text(r2["name"])

    @case(f"SIMPL-{_story}/AC3")
    def rules_no_documents(k):
        s, _ = _tpl_page(k, documents=[])
        k.open_tab(s, "Rules")
        s.text(NO_DOCS_FOR_RULES)

    @case(f"SIMPL-{_story}/AC4")
    def rules_edit_button(k):
        s, _ = _tpl_page(k)
        k.open_tab(s, "Rules")
        k.enabled(s.button("Edit Rules"), "the Edit Rules button")


@case("SIMPL-10511/AC5")
def presence_button(k):
    s, _ = _tpl_page(k)
    _edit_rules(k, s)
    if not s.has_text(re.compile(r"^\s*presence check", re.I), timeout=1000):
        _add_rule_menu(k, s)
    k.enabled(s.button(re.compile(r"^\s*presence check", re.I)), "a button to create a Presence Check rule")


@case("SIMPL-7923/AC5")
def content_button(k):
    s, _ = _tpl_page(k)
    _edit_rules(k, s)
    if not s.has_text(re.compile(r"^\s*content check", re.I), timeout=1000):
        _add_rule_menu(k, s)
    k.enabled(s.button(re.compile(r"^\s*content check", re.I)), "a button to create a Content Check rule")


@case("SIMPL-10511/AC6")
def presence_form(k):
    s, _ = _tpl_page(k)
    _edit_rules(k, s)
    sec = _new_rule(k, s, "presence check")
    _rule_fields(k, sec, ["Rule Name", "Rule Description", re.compile(r"^document", re.I)],
                 ["Enabled", "Required", "Autoapprove"])


@case("SIMPL-7923/AC6")
def content_form(k):
    s, _ = _tpl_page(k)
    _edit_rules(k, s)
    sec = _new_rule(k, s, "content check")
    _rule_fields(k, sec, ["Rule Name", "Rule Description", re.compile(r"^document", re.I),
                          re.compile(r"endpoint|validation (uri|url|service)|http", re.I)],
                 ["Enabled", "Required", "Autoapprove"])


@case("SIMPL-8500/AC12")
def composite_form(k):
    s, _ = _tpl_page(k)
    _edit_rules(k, s)
    sec = _new_rule(k, s, "composite")
    _rule_fields(k, sec, ["Rule Name", "Rule Description"], ["Enabled", "Required", "Autoapprove"])


def _type_fixed(k, kind):
    k.template(DP)
    spec = {"type": kind, "document": "Statutes"}
    r = k.rule("X", spec)
    s = k.session(MANAGER, ui.PROCEDURES)
    k.open_template(s, DP)
    _edit_rules(k, s)
    sec = _rule_groups(s).filter(has=s.page.get_by_role("textbox", name=ui.ci("Rule Name"))).first
    name = s.page.get_by_label(ui.ci("Rule Name")).first
    k.require(name.input_value() == r["name"], f"the rule form shows '{name.input_value()}', not '{r['name']}'")
    k.require(name.is_editable(), "the rule name cannot be modified")
    k.require(s.page.get_by_label(ui.ci("Rule Description")).first.is_editable(), "the description cannot be modified")
    rtype = s.page.get_by_label(re.compile(r"rule type", re.I))
    if rtype.count():
        k.require(not rtype.first.is_editable(), "the rule type can be modified")
    del sec


@case("SIMPL-10511/AC7")
def presence_update_form(k):
    _type_fixed(k, "presence")


@case("SIMPL-7923/AC7")
def content_update_form(k):
    _type_fixed(k, "content")


def _save_existing_and_new(k, kind):
    tid = k.template(DP)
    r = k.rule("X", {"type": "presence", "document": "Statutes"})
    s = k.session(MANAGER, ui.PROCEDURES)
    k.open_template(s, DP)
    _edit_rules(k, s)
    changed = f"Changed {k.w.rid}"
    s.page.get_by_label(ui.ci("Rule Name")).first.fill(changed)
    sec = _new_rule(k, s, kind)
    new_name = f"New rule {k.w.rid}"
    sec.get_by_label(ui.ci("Rule Name")).first.fill(new_name)
    sec.get_by_label(ui.ci("Rule Description")).first.fill("Created through the UI")
    doc = sec.get_by_label(re.compile(r"^document", re.I))
    if doc.count():
        doc.first.select_option(label="Main document")   # one presence rule per document template (upstream)
    vf = sec.get_by_label(re.compile(r"valid from", re.I))
    if vf.count() and not vf.first.input_value():
        vf.first.fill(k.today())
    uri = sec.get_by_label(re.compile(r"endpoint|validation (uri|url)", re.I))
    if uri.count():
        uri.first.fill(config.STUBS_INTERNAL_URL + f"/validator/{k.w.rid}-ok")
    s.click("Save Changes")
    k.enabled(s.button("Edit Rules"), "the read-only Rules tab after saving")
    s.text(changed)
    s.text(new_name)
    names = [x.get("name") for x in rules_of(tid)]
    k.require(changed in names and new_name in names and r["name"] not in names,
              f"stored rules after saving: {names}")


@case("SIMPL-10511/AC8")
def presence_save(k):
    _save_existing_and_new(k, "presence check")


@case("SIMPL-7923/AC8")
def content_save(k):
    _save_existing_and_new(k, "content check")


@case("SIMPL-24262/AC1")
def rule_delete_confirm(k):
    tid = k.template(DP)
    r = k.rule("X", {"type": "presence", "document": "Statutes"})
    k.request("IN_PROGRESS")            # the request snapshots the rule (D8)
    s = k.session(MANAGER, ui.PROCEDURES)
    k.open_template(s, DP)
    sec = _edit_rules(k, s)
    group = _rule_groups(s).first
    group.get_by_role("button", name=re.compile(r"remove|delete|trash", re.I)).first.click()
    dlg = s.dialog()
    dlg.get_by_role("button", name=re.compile(r"confirm|delete|remove|yes|ok", re.I)).first.click()
    s.dialog_gone()
    if s.button("Save Changes").count() and s.button("Save Changes").is_visible():
        s.click("Save Changes")
    k.enabled(s.button("Edit Rules"), "the read-only Rules tab")

    def gone():
        names = [x.get("name") for x in rules_of(tid)]
        return r["name"] not in names
    domain.poll(gone, 10, message="the deleted rule gone from the template")
    del sec


# ---------------------------------------------------------------- composite rules (SIMPL-8500)

def _composite(k):
    k.template(DP)
    return k.rule("C", {"type": "composite", "children": [{"type": "presence", "document": "Statutes"},
                                                          {"type": "presence", "document": "Main document"}]})


def _child_names(k):
    return [f"Rule C-1 {k.w.rid}", f"Rule C-2 {k.w.rid}"]


@case("SIMPL-8500/AC1")
def composite_list(k):
    c = _composite(k)
    s = k.session(MANAGER, ui.PROCEDURES)
    k.open_template(s, DP)
    k.open_tab(s, "Rules")
    s.text(c["name"])
    if not s.has_text(_child_names(k)[0], timeout=1000):
        s.clickable(c["name"]).click()
    for n in _child_names(k):
        s.text(n)


@case("SIMPL-8500/AC2")
def composite_preview(k):
    c = _composite(k)
    s = k.session(MANAGER, ui.PROCEDURES)
    k.open_template(s, DP)
    k.open_tab(s, "Rules")
    s.clickable(c["name"]).click()
    s.text(c["description"])
    for n in _child_names(k):
        s.text(n)


def _edit_composite(k):
    c = _composite(k)
    s = k.session(MANAGER, ui.PROCEDURES)
    k.open_template(s, DP)
    _edit_rules(k, s)
    group = s.page.get_by_role("group").filter(has=s.page.get_by_role("group")).filter(
        has_text=c["name"]).first
    group.wait_for()
    return s, c, group


@case("SIMPL-8500/AC3")
def composite_heading_editable(k):
    s, c, group = _edit_composite(k)
    for f in ("Rule Name", "Rule Description"):
        k.require(group.get_by_label(ui.ci(f)).first.is_editable(), f"the composite {f} cannot be modified")
    for fl in ("Enabled", "Required", "Autoapprove"):
        k.require(k.flag(group, fl).is_enabled(), f"the composite flag {fl} cannot be modified")


@case("SIMPL-8500/AC4")
def composite_child_edit_icon(k):
    s, c, group = _edit_composite(k)
    child = group.get_by_role("group").filter(has_text=_child_names(k)[0]).filter(
        has_not=s.page.get_by_role("group")).first
    child.wait_for()
    icon = child.get_by_role("button", name=re.compile(r"edit", re.I))
    k.require(icon.count() > 0, "the child rule has no edit icon (it is shown as an open form)")
    icon.first.click()
    s.page.get_by_role("navigation").or_(s.page.get_by_role("tree")).get_by_text(
        ui.ci(_child_names(k)[0])).first.wait_for()


@case("SIMPL-8500/AC5")
def composite_add_child(k):
    s, c, group = _edit_composite(k)
    found = set()
    sel = group.get_by_label(re.compile(r"child rule type|rule type", re.I)).filter(
        has=s.page.locator("option"))
    if sel.count():
        found = {o.lower() for o in sel.first.locator("option").all_inner_texts()}
    else:
        group.get_by_role("button", name=re.compile(r"add child", re.I)).first.click()
        found = {t.lower() for t in s.page.get_by_role("button").all_inner_texts()}
    for kind in ("presence", "content", "composite"):
        k.require(any(kind in f for f in found), f"no child rule of type {kind} offered: {sorted(found)}")
    before = group.get_by_label(ui.ci("Rule Name")).count()
    group.get_by_role("button", name=re.compile(r"add child", re.I)).first.click()
    domain.poll(lambda: group.get_by_label(ui.ci("Rule Name")).count() > before, 5, message="a new child rule")


@case("SIMPL-8500/AC6")
def composite_child_trash(k):
    s, c, group = _edit_composite(k)
    child = group.get_by_role("group").filter(has_text=_child_names(k)[0]).first
    child.get_by_role("button", name=re.compile(r"remove|delete|trash", re.I)).first.click()
    s.dialog()


def _invalid_child(k, kind):
    k.template(DP)
    children = [{"type": "presence", "document": "Statutes"}, {"type": kind, "document": "Main document"}]
    c = k.rule("C", {"type": "composite", "children": children})
    s = k.session(MANAGER, ui.PROCEDURES)
    k.open_template(s, DP)
    _edit_rules(k, s)
    child = s.page.get_by_role("group", name=re.compile(re.escape(f"Rule C-2 {k.w.rid}") + r"\s*$")).first
    child.wait_for(timeout=ui.UI_WAIT * 2)
    if kind == "content":
        target = child.get_by_label(re.compile(r"endpoint|validation (uri|url)", re.I)).first
    else:
        target = child.get_by_label(ui.ci("Rule Name")).first
    target.fill("")
    target.blur()
    _error_and_save_disabled(k, s, target)
    del c


def _error_and_save_disabled(k, s, target):
    invalid = target.get_attribute("aria-invalid") == "true"
    if not invalid:
        s.text(re.compile(r"required|invalid|error|must", re.I))
    k.disabled(s.button("Save Changes"), "the Save Changes button with a validation error")


@case("SIMPL-8500/AC7")
def composite_presence_error(k):
    _invalid_child(k, "presence")


@case("SIMPL-8500/AC8")
def composite_content_error(k):
    _invalid_child(k, "content")


@case("SIMPL-8500/AC9")
def composite_own_error(k):
    s, c, group = _edit_composite(k)
    name = group.get_by_label(ui.ci("Rule Name")).first
    name.fill("")
    name.blur()
    _error_and_save_disabled(k, s, name)


@case("SIMPL-8500/AC11")
def composite_save(k):
    s, c, group = _edit_composite(k)
    changed = f"Composite changed {k.w.rid}"
    group.get_by_label(ui.ci("Rule Name")).first.fill(changed)
    s.click("Save Changes")
    k.enabled(s.button("Edit Rules"), "the read-only Rules tab after saving")
    s.text(changed)
    rules = rules_of(c["templateId"])
    k.require(any(r.get("name") == changed for r in rules), "the composite rule change was not stored")


# ---------------------------------------------------------------- eIDAS rules and documents (SIMPL-20250, 20516, 20517)

@case("SIMPL-20250/AC1")
def eidas_rule_in_menu(k):
    s, _ = _tpl_page(k, overrides={"addDocumentTemplates": [EIDAS_DOC]})
    _edit_rules(k, s)
    _add_rule_menu(k, s)
    s.button(re.compile(r"^\s*eidas rule", re.I)).wait_for()


@case("SIMPL-20250/AC2")
def eidas_rule_needs_document(k):
    s, _ = _tpl_page(k)
    _edit_rules(k, s)
    _add_rule_menu(k, s)
    k.disabled(s.button(re.compile(r"^\s*eidas rule", re.I)), "the eIDAS rule item")
    s.text("Please create an eIDAS document template to enable eIDAS rules")


@case("SIMPL-20250/AC3")
def eidas_rule_clickable(k):
    s, _ = _tpl_page(k, overrides={"addDocumentTemplates": [EIDAS_DOC]})
    _edit_rules(k, s)
    _add_rule_menu(k, s)
    k.enabled(s.button(re.compile(r"^\s*eidas rule", re.I)), "the eIDAS rule item")


def _eidas_form(k):
    s, _ = _tpl_page(k, overrides={"addDocumentTemplates": [EIDAS_DOC]})
    _edit_rules(k, s)
    sec = _new_rule(k, s, "eidas rule")
    return s, sec


@case("SIMPL-20250/AC4")
def eidas_rule_form(k):
    s, sec = _eidas_form(k)
    _rule_fields(k, sec, ["Rule Name", "Rule Description", re.compile(r"valid from", re.I),
                          re.compile(r"valid to", re.I), re.compile(r"eidas attribute", re.I),
                          re.compile(r"^condition", re.I)], ["Enabled", "Autoapprove", "Required"])
    doc = sec.get_by_label(re.compile(r"^document", re.I)).first
    shown = doc.input_value() if doc.evaluate("e => e.tagName") != "SELECT" else doc.evaluate(
        "e => e.options[e.selectedIndex] ? e.options[e.selectedIndex].text : ''")
    k.require("eidas" in shown.lower(), f"the Document field is '{shown}', not the eIDAS document template")
    for opt in ("Natural Person", "Legal Person"):
        sec.get_by_label(ui.ci(opt)).first.wait_for()
    cond = sec.get_by_label(re.compile(r"^condition", re.I)).first
    options = " ".join(cond.locator("option").all_inner_texts()).lower().replace("_", " ")
    k.require("is present" in options and "contains" in options, f"Condition options: {options}")
    value = sec.get_by_label(re.compile(r"^value", re.I)).first
    cond.select_option(label=next(o for o in cond.locator("option").all_inner_texts()
                                  if "present" in o.lower()))
    k.disabled(value, "the Value field with condition IS PRESENT")
    cond.select_option(label=next(o for o in cond.locator("option").all_inner_texts() if "contain" in o.lower()))
    k.enabled(value, "the Value field with condition CONTAINS")


def _fill_eidas_rule(k, sec, name):
    sec.get_by_label(ui.ci("Rule Name")).first.fill(name)
    sec.get_by_label(ui.ci("Rule Description")).first.fill("eIDAS rule of the UI suite")
    vf = sec.get_by_label(re.compile(r"valid from", re.I)).first
    if not vf.input_value():
        vf.fill(k.today())
    sec.get_by_label(ui.ci("Natural Person")).first.check()
    attr = sec.get_by_label(re.compile(r"eidas attribute", re.I)).first
    values = [v for v in attr.locator("option").evaluate_all("os => os.filter(o => !o.disabled && o.value).map(o => o.value)")]
    k.require(values, "the eIDAS Attribute list is empty")
    attr.select_option(value=values[0])
    cond = sec.get_by_label(re.compile(r"^condition", re.I)).first
    cond.select_option(label=next(o for o in cond.locator("option").all_inner_texts() if "present" in o.lower()))


@case("SIMPL-20250/AC5")
def eidas_rule_save_active(k):
    s, sec = _eidas_form(k)
    _fill_eidas_rule(k, sec, f"eIDAS rule {k.w.rid}")
    k.enabled(s.button("Save Changes"), "the Save Changes button")


def _existing_eidas_rule(k):
    tid = k.template(DP, overrides={"addDocumentTemplates": [EIDAS_DOC]})
    attrs = ok(call(MANAGER, "GET", "/v1/eidasAttributes"), 200).json()
    attrs = attrs if isinstance(attrs, list) else attrs.get("content", [])
    r = k.rule("E", {"type": "eidas", "document": "eIDAS Document", "attribute": attrs[0]["id"]})
    s = k.session(MANAGER, ui.PROCEDURES)
    k.open_template(s, DP)
    _edit_rules(k, s)
    sec = _rule_groups(s).filter(has_text=re.compile("eidas", re.I)).first
    return s, sec, r, tid


@case("SIMPL-20250/AC6")
def eidas_rule_update(k):
    s, sec, r, _ = _existing_eidas_rule(k)
    sec.get_by_label(ui.ci("Rule Name")).first.fill(f"eIDAS rule changed {k.w.rid}")
    sec.get_by_label(ui.ci("Rule Description")).first.fill("Changed through the UI")
    k.enabled(s.button("Save Changes"), "the Save Changes button for the update")


@case("SIMPL-20250/AC7")
def eidas_rule_saved(k):
    s, sec, r, tid = _existing_eidas_rule(k)
    changed = f"eIDAS rule changed {k.w.rid}"
    sec.get_by_label(ui.ci("Rule Name")).first.fill(changed)
    k.enabled(s.button("Save Changes"), "the Save Changes button")
    s.click("Save Changes")
    s.text(changed)
    domain.poll(lambda: any(x.get("name") == changed for x in rules_of(tid)), 10,
                message="the eIDAS rule change stored")


@case("SIMPL-20250/AC8")
def eidas_rule_off(k):
    k.template(DP)
    s = k.session(MANAGER, ui.PROCEDURES, base=ui.EIDAS_OFF_UI_URL)
    k.open_template(s, DP)
    _edit_rules(k, s)
    _add_rule_menu(k, s)
    s.button(re.compile(r"^\s*presence check", re.I)).wait_for()
    k.absent(s.page.get_by_role("button", name=re.compile(r"^\s*eidas rule", re.I)), "the eIDAS rule item is offered")


def _docs_menu(k, s):
    k.open_tab(s, "Documents")
    s.click("Edit Documents")
    s.click("Add Documents")


@case("SIMPL-20516/AC1")
def eidas_doc_in_menu(k):
    s, _ = _tpl_page(k)
    _docs_menu(k, s)
    s.button(re.compile(r"^\s*eidas document", re.I)).wait_for()


def _eidas_doc_form(k, s):
    _docs_menu(k, s)
    before = s.page.get_by_label(ui.ci("Document Name")).count()
    s.click(re.compile(r"^\s*eidas document", re.I))
    domain.poll(lambda: s.page.get_by_label(ui.ci("Document Name")).count() > before, 5,
                message="a new document template form")
    return s.page.get_by_role("group").filter(has=s.page.get_by_label(ui.ci("Document Name"))).last


@case("SIMPL-20516/AC2")
def eidas_doc_prefilled(k):
    s, _ = _tpl_page(k)
    sec = _eidas_doc_form(k, s)
    name = sec.get_by_label(ui.ci("Document Name")).first
    k.require(name.input_value() == "eIDAS Document", f"Document Name holds '{name.input_value()}'")
    desc = sec.get_by_label(ui.ci("Document Description")).first
    k.require(desc.input_value() == "eIDAS Document. Upload your eID identity",
              f"Document Description holds '{desc.input_value()}'")
    k.require(not k.flag(sec, "Mandatory").is_checked(), "the Mandatory toggle is on")
    dtype = sec.get_by_label(ui.ci("Document Type")).first
    k.require("eidas" in dtype.input_value().lower(), f"Document Type holds '{dtype.input_value()}'")
    k.require(not dtype.is_editable(), "the Document Type field is not read-only")


@case("SIMPL-20516/AC3")
def eidas_doc_only_one(k):
    s, _ = _tpl_page(k, overrides={"addDocumentTemplates": [EIDAS_DOC]})
    _docs_menu(k, s)
    k.disabled(s.button(re.compile(r"^\s*eidas document", re.I)), "the eIDAS Document item")
    s.text("Only one eIDAS document is allowed for each onboarding procedure template")


@case("SIMPL-20516/AC4")
def eidas_doc_off(k):
    k.template(DP)
    s = k.session(MANAGER, ui.PROCEDURES, base=ui.EIDAS_OFF_UI_URL)
    k.open_template(s, DP)
    _docs_menu(k, s)
    s.button(re.compile(r"^\s*user upload", re.I)).wait_for()
    k.absent(s.page.get_by_role("button", name=re.compile(r"^\s*eidas document", re.I)),
             "the eIDAS document item is offered with eIDAS off")


@case("SIMPL-20517/AC1")
def user_upload_in_menu(k):
    s, _ = _tpl_page(k)
    _docs_menu(k, s)
    s.button(re.compile(r"^\s*user upload", re.I)).wait_for()


@case("SIMPL-18911/AC1")
def doc_linked_to_rule(k):
    tid = k.template(DP)
    k.rule("P", {"type": "presence", "document": "Statutes"})
    s = k.session(MANAGER, ui.PROCEDURES)
    k.open_template(s, DP)
    delete_document_and_save(k, s, "Statutes")
    s.text(re.compile(r"cannot be deleted.*linked to one or more validation rules|linked to one or more validation rules", re.I))
    names = [d["name"] for d in domain.read_template(tid)["documentTemplates"]]
    k.require("Statutes" in names, "the document template was deleted")


def document_group(k, s, name):
    """The edit form section of a document template, found by its Document Name value."""
    s.page.get_by_label(ui.ci("Document Name")).first.wait_for()
    groups = s.page.get_by_role("group").filter(has=s.page.get_by_label(ui.ci("Document Name")))
    for i in range(groups.count()):
        g = groups.nth(i)
        if g.get_by_label(ui.ci("Document Name")).first.input_value() == name:
            return g
    raise AssertionError(f"no document template form for {name}")


def delete_document_and_save(k, s, name):
    k.open_tab(s, "Documents")
    s.click("Edit Documents")
    grp = document_group(k, s, name)
    grp.get_by_role("button", name=re.compile(r"remove|delete|trash", re.I)).first.click()
    dlg = s.page.get_by_role("dialog").or_(s.page.get_by_role("alertdialog"))
    s.page.wait_for_timeout(300)
    if dlg.count() and dlg.first.is_visible():
        dlg.first.get_by_role("button", name=re.compile(r"confirm|delete|remove|yes|ok", re.I)).first.click()
    s.click("Save Changes")


# ---------------------------------------------------------------- documents (SIMPL-8887)

@case("SIMPL-8887/AC1")
def doc_name_required(k):
    s, _ = _tpl_page(k)
    _docs_menu(k, s)
    s.click(re.compile(r"^\s*user upload", re.I))
    check_last_required(k, s, "Document Name")


def check_last_required(k, s, label):
    field = s.page.get_by_label(ui.ci(label)).last
    field.wait_for()
    required = field.evaluate("e => e.required || e.getAttribute('aria-required') === 'true'")
    k.require(required, f"the last '{label}' field is not marked as required")


@case("SIMPL-8887/AC2")
def doc_name_update(k):
    tid = k.template(DP)
    s = k.session(MANAGER, ui.PROCEDURES)
    k.open_template(s, DP)
    k.open_tab(s, "Documents")
    s.click("Edit Documents")
    new = f"Main document {k.w.rid}"
    s.page.get_by_label(ui.ci("Document Name")).nth(1).fill(new)
    s.click("Save Changes")
    s.row_with(new)
    names = [d["name"] for d in domain.read_template(tid)["documentTemplates"]]
    k.require(new in names, f"stored document templates: {names}")


@case("SIMPL-8887/AC3")
def doc_names_listed(k):
    s, _ = _tpl_page(k)
    k.open_tab(s, "Documents")
    headers = s.table_headers()
    k.require(any(h.lower() == "name" for h in headers), f"no Name column: {headers}")
    for n in ("Statutes", "Main document", "Extra document"):
        s.row_with(n)


# ---------------------------------------------------------------- template details (SIMPL-18234, 9746, 4746, 4747)

NEW_TYPE = "APPLICATION_PROVIDER"


def _define_page(k, ptype=NEW_TYPE):
    k.no_template(ptype)
    s = k.session(MANAGER, ui.PROCEDURES)
    k.open_procedures(s)
    k.open_tab(s, LABELS[ptype])
    s.click("Define Onboarding Procedure")
    return s


def _add_upload_document(k, s, name, description, mime="application/pdf", mandatory=True):
    before = s.page.get_by_label(ui.ci("Document Name")).count()
    s.click("Add Documents")
    s.click(re.compile(r"^\s*user upload", re.I))
    domain.poll(lambda: s.page.get_by_label(ui.ci("Document Name")).count() > before, 5, message="a new document form")
    grp = s.page.get_by_role("group").filter(has=s.page.get_by_label(ui.ci("Document Name"))).last
    grp.get_by_label(ui.ci("Document Name")).first.fill(name)
    grp.get_by_label(ui.ci("Document Description")).first.fill(description)
    domain.ensure_mime(mime)
    grp.get_by_label(re.compile(r"mime", re.I)).first.select_option(label=mime)
    if mandatory:
        k.flag(grp, "Mandatory").check()
    return grp


@case("SIMPL-18234/AC1")
def instructions_on_create(k):
    s = _define_page(k)
    f = s.field("Application instructions")
    k.require(f.evaluate("e => e.tagName") == "TEXTAREA", "Application instructions is not a multiline field")
    k.require(not f.evaluate("e => e.required || e.getAttribute('aria-required') === 'true'"),
              "Application instructions is mandatory")


@case("SIMPL-18234/AC2")
def instructions_saved_on_create(k):
    s = _define_page(k)
    text = f"Line one {k.w.rid}\nLine two"
    s.field("Application instructions").fill(text)
    _add_upload_document(k, s, "Statutes", "Company statutes")
    s.click(re.compile(r"^save", re.I))
    t = domain.poll(lambda: domain.template_of(NEW_TYPE), 10, message="the created template")
    stored = domain.read_template(domain.template_of(NEW_TYPE)["id"]).get("applicationInstructions")
    k.require(stored == text, f"stored application instructions: {stored!r}")
    del t


def _edit_details(k, s):
    s.page.get_by_role("button", name=re.compile(r"^edit( details)?$", re.I)).first.click()
    s.settle()


@case("SIMPL-18234/AC3")
def instructions_on_update(k):
    s, _ = _tpl_page(k)
    _edit_details(k, s)
    f = s.field("Application instructions")
    k.require(f.evaluate("e => e.tagName") == "TEXTAREA", "Application instructions is not a multiline field")
    k.require(f.is_editable(), "Application instructions cannot be updated")
    k.require(not f.evaluate("e => e.required || e.getAttribute('aria-required') === 'true'"),
              "Application instructions is mandatory")


@case("SIMPL-18234/AC4")
def instructions_saved_on_update(k):
    s, tid = _tpl_page(k)
    _edit_details(k, s)
    text = f"Updated line {k.w.rid}\nSecond line"
    s.field("Application instructions").fill(text)
    s.click(re.compile(r"^save", re.I))
    domain.poll(lambda: domain.read_template(tid).get("applicationInstructions") == text, 10,
                message="the updated application instructions stored")


@case("SIMPL-18234/AC5")
def instructions_warning(k):
    s, _ = _tpl_page(k)
    for tab in ("Documents", "Rules"):
        k.open_tab(s, tab)
        s.text(INSTRUCTIONS_NOTE)


@case("SIMPL-18234/AC6")
def instructions_shown(k):
    text = f"Read this first {k.w.rid}"
    s, _ = _tpl_page(k, overrides={"applicationInstructions": text})
    s.text(text)


@case("SIMPL-9746/AC1")
def time_unit_select(k):
    s = _define_page(k)
    unit = s.field(re.compile(r"time unit", re.I))
    unit.locator("option").first.wait_for(state="attached")
    options = " ".join(unit.locator("option").all_text_contents()).lower()
    k.require("hour" in options and "day" in options, f"time unit options: {options}")
    k.require(unit.evaluate("e => e.required || e.getAttribute('aria-required') === 'true' || !!e.value"),
              "the time unit has no value and is not required")


@case("SIMPL-9746/AC2")
def timeframe_saved(k):
    s = _define_page(k)
    s.field(re.compile(r"expiration timeframe", re.I)).fill("5")
    unit = s.field(re.compile(r"time unit", re.I))
    unit.select_option(label=next(o for o in unit.locator("option").all_inner_texts() if "hour" in o.lower()))
    _add_upload_document(k, s, "Statutes", "Company statutes")
    s.click(re.compile(r"^save", re.I))
    domain.poll(lambda: domain.template_of(NEW_TYPE), 10, message="the created template")
    t = domain.read_template(domain.template_of(NEW_TYPE)["id"])
    k.require((t.get("expirationTimeframe"), t.get("expirationTimeframeTimeUnit")) == (5, "HOUR"),
              f"stored timeframe: {t.get('expirationTimeframe')} {t.get('expirationTimeframeTimeUnit')}")


@case("SIMPL-9746/AC3")
def timeframe_shown(k):
    s, _ = _tpl_page(k, overrides={"expirationTimeframe": 5, "expirationTimeframeTimeUnit": "HOUR"})
    s.text(re.compile(r"\b5\s*hours?\b", re.I))


@case("SIMPL-4746/AC1")
def procedure_tabs(k):
    s = k.session(MANAGER, ui.PROCEDURES)
    k.open_procedures(s)
    tabs = [t.strip() for t in s.page.get_by_role("tab").all_inner_texts()]
    for label in LABELS.values():
        k.require(any(t.lower() == label.lower() for t in tabs), f"no tab '{label}': {tabs}")


@case("SIMPL-4746/AC2")
def procedure_tab_shows(k):
    k.template(DP)
    s = k.session(MANAGER, ui.PROCEDURES)
    k.open_procedures(s)
    panel = k.open_tab(s, LABELS[DP])
    panel.get_by_text(ui.ci(LABELS[DP])).first.wait_for()
    panel.get_by_text(re.compile(r"\b10\s*days?\b", re.I)).first.wait_for()


@case("SIMPL-4746/AC3")
def procedure_edit_interface(k):
    s, _ = _tpl_page(k)
    k.enabled(s.page.get_by_role("button", name=re.compile(r"\bedit\b", re.I)).first, "an editing control")


@case("SIMPL-4746/AC4")
def procedure_create_interface(k):
    s = _define_page(k)
    s.page.get_by_role("button", name=re.compile(r"^save", re.I)).first.wait_for()


@case("SIMPL-4746/AC5")
def procedure_tab_documents(k):
    k.template(DP)
    s = k.session(MANAGER, ui.PROCEDURES)
    k.open_procedures(s)
    panel = k.open_tab(s, LABELS[DP])
    panel.get_by_text(ui.ci(LABELS[DP])).first.wait_for()
    for n in ("Statutes", "Main document"):
        panel.get_by_text(ui.ci(n)).first.wait_for(timeout=5000)


@case("SIMPL-4747/AC1")
def define_for_type(k):
    s = _define_page(k)
    s.page.get_by_role("heading", name=ui.ci(LABELS[NEW_TYPE])).first.wait_for()


@case("SIMPL-4747/AC2")
def define_documents(k):
    s = _define_page(k)
    _add_upload_document(k, s, "Statutes", "Company statutes")
    _add_upload_document(k, s, "Proof of identity", "Proof of Identity")
    k.require(s.page.get_by_label(ui.ci("Document Name")).count() >= 2, "only one document form")


@case("SIMPL-4747/AC3")
def define_description(k):
    s = _define_page(k)
    grp = _add_upload_document(k, s, "Business License", "Business License")
    k.require(grp.get_by_label(ui.ci("Document Description")).first.input_value() == "Business License",
              "the description was not taken")


@case("SIMPL-4747/AC4")
def define_mime(k):
    s = _define_page(k)
    domain.ensure_mime("image/jpeg")
    grp = _add_upload_document(k, s, "Photo", "A photo", mime="image/jpeg")
    sel = grp.get_by_label(re.compile(r"mime", re.I)).first
    options = sel.locator("option").all_inner_texts()
    k.require("application/pdf" in options and "image/jpeg" in options, f"MIME options: {options}")


def _define_and_save(k):
    s = _define_page(k)
    _add_upload_document(k, s, "Statutes", f"Statutes {k.w.rid}", mime="application/pdf")
    s.click(re.compile(r"^save", re.I))
    domain.poll(lambda: domain.template_of(NEW_TYPE), 10, message="the created template")
    return s


@case("SIMPL-4747/AC5")
def define_saved(k):
    _define_and_save(k)
    t = domain.read_template(domain.template_of(NEW_TYPE)["id"])
    docs = [(d["name"], d.get("mandatory")) for d in t["documentTemplates"]]
    k.require(("Statutes", True) in docs, f"stored documents: {docs}")


@case("SIMPL-4747/AC6")
def define_shown_in_tab(k):
    s = _define_and_save(k)
    k.open_procedures(s)
    panel = k.open_tab(s, LABELS[NEW_TYPE])
    k.absent(panel.get_by_role("link", name=re.compile(r"define", re.I)), "the tab still offers to define a procedure")
    panel.get_by_role("link").first.wait_for()


@case("SIMPL-4747/AC7")
def define_summary_docs(k):
    s = _define_and_save(k)
    k.open_procedures(s)
    panel = k.open_tab(s, LABELS[NEW_TYPE])
    panel.get_by_text(ui.ci(f"Statutes {k.w.rid}")).first.wait_for(timeout=5000)
    panel.get_by_text(ui.ci("application/pdf")).first.wait_for(timeout=5000)


# ---------------------------------------------------------------- template identity attributes (SIMPL-8227)

def _attr_page(k, attrs):
    s, tid = _tpl_page(k, overrides={"identityAttributes": [{"code": c} for c in attrs]})
    k.open_tab(s, "Identity Attributes")
    return s, tid


@case("SIMPL-8227/AC1")
def tpl_attrs_empty(k):
    s, _ = _attr_page(k, [])
    k.enabled(s.button("Edit Attributes"), "the Edit Attributes button")
    for c in config.IDENTITY_ATTRIBUTE_CODES:
        k.absent(s.page.get_by_role("tabpanel").get_by_text(ui.ci(c)), f"attribute {c} is listed", 300)


@case("SIMPL-8227/AC2")
def tpl_attrs_edit(k):
    s, _ = _attr_page(k, [])
    s.click("Edit Attributes")
    k.enabled(s.button("Add Attribute"), "the Add Attribute button")
    for c in config.IDENTITY_ATTRIBUTE_CODES:
        k.absent(s.page.get_by_role("tabpanel").get_by_text(ui.ci(c)), f"attribute {c} is listed", 300)


@case("SIMPL-8227/AC3")
def tpl_attrs_popup(k):
    s, _ = _attr_page(k, [])
    s.click("Edit Attributes")
    s.click("Add Attribute")
    dlg = s.dialog()
    dlg.get_by_text(ui.ci(config.IDENTITY_ATTRIBUTE_CODES[0])).first.wait_for()


def select_attribute_in_popup(k, s, code):
    dlg = s.dialog()
    box = dlg.get_by_label(ui.ci(code))
    if box.count():
        box.first.check()
    else:
        item = dlg.get_by_text(ui.ci(code)).first
        item.wait_for()
        cb = dlg.locator("label, li, div").filter(has_text=code).filter(
            has=s.page.get_by_role("checkbox")).last.get_by_role("checkbox").first
        cb.check()
    dlg.get_by_role("button", name=re.compile(r"^add", re.I)).first.click()
    s.dialog_gone()


@case("SIMPL-8227/AC4")
def tpl_attrs_add(k):
    code = config.IDENTITY_ATTRIBUTE_CODES[1]
    s, tid = _attr_page(k, [])
    s.click("Edit Attributes")
    s.click("Add Attribute")
    select_attribute_in_popup(k, s, code)
    s.page.get_by_role("tabpanel").get_by_text(ui.ci(code)).first.wait_for()
    s.click(re.compile(r"^save$", re.I))
    k.enabled(s.button("Edit Attributes"), "the read-only state after saving")
    s.page.get_by_role("tabpanel").get_by_text(ui.ci(code)).first.wait_for()
    stored = [a.get("code") for a in ok(call(MANAGER, "GET",
                                             f"/v1/onboardingProcedureTemplates/{tid}/identityAttributes"), 200).json()]
    k.require(code in stored, f"stored attributes: {stored}")


@case("SIMPL-8227/AC5")
def tpl_attrs_remove(k):
    code = config.IDENTITY_ATTRIBUTE_CODES[0]
    s, tid = _attr_page(k, [code])
    s.click("Edit Attributes")
    panel = s.page.get_by_role("tabpanel").first
    panel.get_by_role("button", name=re.compile(r"(remove|delete|trash).*" + re.escape(code), re.I)).or_(
        panel.locator("li").filter(has_text=code).get_by_role("button")).first.click()
    s.click(re.compile(r"^save$", re.I))
    k.enabled(s.button("Edit Attributes"), "the read-only state after saving")
    stored = [a.get("code") for a in ok(call(MANAGER, "GET",
                                             f"/v1/onboardingProcedureTemplates/{tid}/identityAttributes"), 200).json()]
    k.require(code not in stored, f"stored attributes: {stored}")


# ---------------------------------------------------------------- access (SIMPL-246/AC3, 255/AC3)

@case("SIMPL-246/AC3")
def manager_enters(k):
    s = k.session(MANAGER, ui.PROCEDURES)
    k.open_procedures(s)
    s.page.get_by_role("tab", name=ui.ci("Consumer")).first.wait_for()


@case("SIMPL-255/AC3")
def no_manager_role(k):
    s = k.session("other1", ui.PROCEDURES)
    s.text(re.compile(r"access denied", re.I))
    k.absent(s.page.get_by_role("tab", name=ui.ci("Consumer")), "the template tabs are shown to other1")
