"""UI steps (step 60): Playwright for Python, Chromium, one fresh browser context per session.

The generic scenarios of features/ui carry the criterion as data: 'the UI shows' runs the case registered for
the scenario's AC tag (lib/onbtest/ui_cases*.py). The other steps serve the regression scenarios, which name
their actions one by one. Elements are found by the texts, labels and column names of the criteria and
decisions; routes only where a criterion or decision names them (lib/onbtest/ui.py)."""
import os
import re
import sys

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "lib"))

from behave import step, use_step_matcher  # noqa: E402

from onbtest import matcher  # noqa: E402,F401
from onbtest import domain, ui, ui_cases  # noqa: E402
from onbtest.http import is_applicant_realm  # noqa: E402
from onbtest.ui_kit import Kit, LABELS, OPERATIONS  # noqa: E402

use_step_matcher("quoted")
CASES = ui_cases.load()
AC_TAG = re.compile(r"^AC_(SIMPL-\d+)_(AC\d+)$")


def R(context, text):
    return domain.resolve(context.w, text)


def kit(context):
    k = getattr(context, "kit", None)
    if k is None or k.w is not context.w:
        k = Kit(context)
        context.kit = k
    return k


def sess(context):
    s = kit(context).s
    if s is None:
        raise AssertionError("no browser session in this scenario")
    return s


def ptype_label(value):
    return LABELS.get(value, value)


# ------------------------------------------------------------------ generic criterion-as-data steps

@step('"{user}" is signed in to the UI')
def signed_in(context, user):
    kit(context).named_user = user


@step('the UI situation is')
def situation(context):
    kit(context).situation = context.text


@step('the UI user does')
def user_does(context):
    kit(context).action = context.text


@step('the UI shows')
def ui_shows(context):
    keys = []
    for t in context.scenario.effective_tags:
        m = AC_TAG.match(t)
        if m:
            keys.append(f"{m.group(1)}/{m.group(2)}")
    k = kit(context)
    k.expected = context.text
    for key in keys:
        if key in CASES:
            k.default_ptype = getattr(sys.modules[CASES[key].__module__], "DEFAULT_PTYPE", k.default_ptype)
            CASES[key](k)
            return
    raise AssertionError(f"no UI case for {keys}: tag the scenario @manual or write the case")


# ------------------------------------------------------------------ sessions

def _login(context, user, path=None, base=None):
    user = R(context, user)
    return kit(context).session(user, path, base=base)


@step('"{user}" is logged in to the onboarding UI')
def logged_in_q(context, user):
    _login(context, user)


@step('{user:w} is logged in to the onboarding UI')
def logged_in(context, user):
    _login(context, user)


@step('"{user}" is logged in to the onboarding UI through eIDAS')
def logged_in_eidas(context, user):
    # The realm marks eidas1's tokens with idp=eidas (build profile, users); the login page is the same.
    _login(context, user)


@step('{user:w} is logged in to the dashboard')
def dashboard(context, user):
    path = ui.PROCEDURES if user == "manager1" else ui.ADMIN
    _login(context, user, path)


@step('a visitor without a session')
def visitor(context):
    kit(context).session()


@step('the visitor opens the administration request list')
def visitor_admin(context):
    sess(context).goto(ui.ADMIN)


@step('the visitor logs in on the Keycloak login page as "{user}"')
def visitor_login(context, user):
    s = sess(context)
    if not s.on_login_page():
        raise AssertionError(f"no Keycloak login page: {s.page.url}")
    s.fill_login(R(context, user))
    s.wait_url_not(r"/realms/")


@step('the UI runs with the eIDAS feature enabled')
def eidas_enabled(context):
    # The main UI (UI_URL) runs with the eIDAS switch on (build profile: the second UI has it off, D68).
    kit(context).eidas_base = ui.UI_URL


@step('the UI\'s call to "{operation}" fails')
def call_fails(context, operation):
    if operation not in OPERATIONS:
        raise AssertionError(f"unknown operation {operation}")
    kit(context).fail_operation(sess(context), operation)


# ------------------------------------------------------------------ navigation

PAGES = {
    "NOTARY request detail": "admin_detail",
    "onboarding procedure template": "template",
    "validation rules": "rules",
    # Main pages of the accessibility check (features/ui/ui_accessibility.feature, NFR-10).
    "public start page": "public",
    "applicant request list": "applicant_list",
    "request creation": "create",
    "applicant request detail": "applicant_detail",
    "approved request with credentials": "approved_detail",
    "NOTARY request list": "admin_list",
    "access denied": "denied",
    "onboarding procedure templates": "procedures",
    "MIME types": "mime",
    "new onboarding procedure template": "define",
}


@step('"{user}" opens the page "{page}" of the UI')
def open_page(context, user, page):
    k = kit(context)
    what = PAGES.get(page)
    if what is None:
        raise AssertionError(f"unknown page {page}")
    if what == "public":
        s = k.session()
        s.goto(ui.PUBLIC)
        s.page.get_by_role("heading").first.wait_for()
    elif what == "admin_detail":
        k.request("IN_REVIEW", alias="A11Y")
        s = k.session(user, ui.ADMIN)
        k.open_admin_request(s, "A11Y")
    elif what in ("template", "rules"):
        k.template("DATA_PROVIDER")
        s = k.session(user, ui.PROCEDURES)
        k.open_template(s, "DATA_PROVIDER")
        if what == "rules":
            k.open_tab(s, "Rules")
    elif what == "applicant_list":
        k.request("IN_PROGRESS", alias="A11Y")
        s = k.session(k.applicant(), ui.APPLICANT_LIST)
        s.goto(ui.APPLICANT_LIST)
        s.row_with(k.org("A11Y"))
    elif what == "create":
        k.template("DATA_PROVIDER")
        s = k.session(k.applicant(), ui.APPLICANT_CREATE)
        s.goto(ui.APPLICANT_CREATE)
        s.field(re.compile(r"organi[sz]ation name", re.I)).wait_for()
    elif what == "applicant_detail":
        k.request("IN_PROGRESS", alias="A11Y")
        s = k.session(k.applicant())
        k.open_applicant_request(s, "A11Y")
    elif what == "approved_detail":
        k.request("APPROVED", alias="A11Y")
        k.credential_stubs(k.participant_id("A11Y"), csr=True)
        s = k.session(k.applicant())
        k.open_applicant_request(s, "A11Y")
        s.page.get_by_role("button", name=re.compile(r"download credential", re.I)).first.wait_for()
    elif what == "admin_list":
        k.request("IN_REVIEW", alias="A11Y")
        s = k.session(user, ui.ADMIN)
        k.admin_list_filtered(s, k.org("A11Y"))
        s.row_with(k.org("A11Y"))
    elif what == "denied":
        s = k.session(user, ui.ADMIN)
        s.goto(ui.ADMIN)
        s.text(re.compile(r"access denied", re.I))
    elif what == "procedures":
        s = k.session(user, ui.PROCEDURES)
        k.open_procedures(s)
    elif what == "mime":
        s = k.session(user, ui.PROCEDURES)
        s.click(re.compile(r"^mime types$", re.I))
        s.page.get_by_role("heading", name=re.compile(r"mime types", re.I)).first.wait_for()
    elif what == "define":
        k.no_template("APPLICATION_PROVIDER")
        s = k.session(user, ui.PROCEDURES)
        k.open_procedures(s)
        k.open_tab(s, "Application Provider")
        s.click("Define Onboarding Procedure")
        s.page.get_by_role("button", name=re.compile(r"^save", re.I)).first.wait_for()


@step('"{user}" opens the detail page of "{alias}"')
def open_detail_of(context, user, alias):
    _open_request(context, alias)


@step('{user:w} opens the template page for "{ptype}"')
def open_template_page(context, user, ptype):
    s = sess(context)
    kit(context).open_template(s, ptype)


@step('{user:w} opens the notary detail page of "{alias}"')
def open_notary_detail(context, user, alias):
    kit(context).open_admin_request(sess(context), alias)


def _open_request(context, alias):
    k = kit(context)
    s = sess(context)
    if is_applicant_realm(s.user):
        k.open_applicant_request(s, alias)
    else:
        k.open_admin_request(s, alias)


@step('the user opens the onboarding request "{alias}"')
def open_request(context, alias):
    _open_request(context, alias)


@step('the user opens the detail page of the request "{alias}"')
def open_request_detail(context, alias):
    _open_request(context, alias)


@step('the user opens the onboarding procedure of "{label}"')
def open_procedure(context, label):
    k = kit(context)
    s = sess(context)
    k.open_procedures(s)
    panel = k.open_tab(s, label)
    panel.get_by_role("link").filter(has_not_text=re.compile("define", re.I)).first.click()
    s.settle()
    s.page.get_by_role("heading", name=ui.ci(label)).first.wait_for()


@step('the user opens the request creation page')
def open_creation(context):
    sess(context).goto(ui.APPLICANT_CREATE)


def _click_label(context, label):
    s = sess(context)
    label = R(context, label)
    tab = s.page.get_by_role("tab", name=ui.ci(label))
    if tab.count() and tab.first.is_visible():
        kit(context).open_tab(s, label)
        return
    exact = re.compile(r"^\s*" + re.escape(label) + r"\s*$", re.I)
    target = exact if s.clickable(exact).count() else ui.ci(label)
    if re.match(r"\s*(save|submit|confirm|delete|send)", label, re.I):
        click_and_wait_for_write(s, target)
    else:
        s.click(target)


WRITES = ("POST", "PUT", "PATCH", "DELETE")


def click_and_wait_for_write(s, name):
    """Click a control that stores something and wait until the UI's write call has an answer, so a
    following API check does not read the store before the write landed. No write within the wait is
    not an error here; the scenario's own Then checks decide."""
    try:
        with s.page.expect_response(lambda r: r.request.method in WRITES and "/v" in r.url,
                                    timeout=ui.UI_WAIT) as resp:
            s.click(name)
        resp.value
    except Exception:
        pass
    s.settle()


@step('the user clicks "{label}"')
def user_clicks(context, label):
    _click_label(context, label)


@step('on the dashboard the user opens the tab "{tab}"')
def dashboard_tab(context, tab):
    kit(context).open_tab(sess(context), tab)


@step('on the dashboard the user clicks "{label}"')
def dashboard_click(context, label):
    _click_label(context, label)


@step('on the template page the user opens the tab "{tab}"')
def template_tab(context, tab):
    kit(context).open_tab(sess(context), tab)


@step('on the template page the user clicks "{label}"')
def template_click(context, label):
    label = R(context, label)
    s = sess(context)
    if label.lower() == "save":
        click_and_wait_for_write(s, re.compile(r"^\s*save( changes)?\s*$", re.I))
    else:
        _click_label(context, label)


@step('on the template page the user clicks "{first}" and then "{second}"')
def template_click_two(context, first, second):
    _click_label(context, first)
    _click_label(context, second)


@step('on the template page the user picks "{label}" in the Add Documents list')
def template_pick(context, label):
    _click_label(context, label)


@step('on the template page the user selects "{code}" in the pop-up and adds it')
def template_select_attr(context, code):
    from onbtest.ui_cases_templates import select_attribute_in_popup
    select_attribute_in_popup(kit(context), sess(context), R(context, code))


@step('on the template page the user deletes the document template "{name}" and saves')
def template_delete_doc(context, name):
    from onbtest.ui_cases_templates import delete_document_and_save
    delete_document_and_save(kit(context), sess(context), R(context, name))


# ------------------------------------------------------------------ comments

@step('the user writes the comment "{text}"')
def write_comment(context, text):
    s = sess(context)
    box = s.page.get_by_role("textbox", name=re.compile(r"comment", re.I)).first
    box.fill(R(context, text))


@step('the user sends the comment')
def send_comment(context):
    s = sess(context)
    s.page.get_by_role("button", name=re.compile(r"^(send|submit|save|add|post)\b.*comment", re.I)).first.click()
    s.settle()


@step('the comment "{text}" is shown with a timestamp and the username "{user}"')
def comment_shown(context, text, user):
    s = sess(context)
    text, user = R(context, text), R(context, user)
    item = s.page.get_by_role("listitem").filter(has_text=text).first
    item.wait_for(state="visible")
    domain.poll(lambda: user in item.inner_text() and re.search(r"\d{1,2}[:/.-]\d{2}", item.inner_text()),
                ui.UI_WAIT / 1000, message=f"the comment with the username {user} and a timestamp")


# ------------------------------------------------------------------ checks

def _axe(context):
    s = sess(context)
    s.settle()
    s.page.wait_for_timeout(500)
    violations = s.axe()
    context.axe_violations = violations
    if violations:
        lines = [f"{v['id']} ({v.get('impact')}): {v.get('help')} [{len(v.get('nodes', []))} nodes] "
                 + "; ".join(n.get("target", [""])[0] if isinstance(n.get("target", [""])[0], str)
                             else str(n.get("target")) for n in v.get("nodes", [])[:3])
                 for v in violations]
        raise AssertionError(f"WCAG 2.1 AA violations on {s.path()}:\n  " + "\n  ".join(lines))


@step('the page has no WCAG 2.1 AA violations')
def no_violations(context):
    _axe(context)


@step('an axe check for WCAG 2.1 AA reports no violations')
def axe_check(context):
    _axe(context)


@step('the table shows a row with "{text}"')
def table_row(context, text):
    s = sess(context)
    text = R(context, text)
    if s.path().rstrip("/") == ui.ADMIN:
        kit(context).admin_list_filtered(s, text)
    s.row_with(text)


@step('the last "{field}" field is required')
def last_required(context, field):
    from onbtest.ui_cases_templates import check_last_required
    check_last_required(kit(context), sess(context), field)


@step('the dashboard shows the template management page')
def template_management(context):
    s = sess(context)
    s.page.get_by_role("tab", name=ui.ci("Documents")).first.wait_for()


@step('the dashboard shows the field "{field}" with value "{value}"')
def dashboard_field(context, field, value):
    s = sess(context)
    pat = re.compile(re.escape(field) + r"\s*:?\s*" + re.escape(value).replace(r"\ ", r"[ _]"), re.I)
    s.wait_body(lambda t: pat.search(re.sub(r"\s+", " ", t)), message=f"{field} {value}")


@step('the dashboard shows the rule "{name}" as running')
def rule_running(context, name):
    s = sess(context)
    name = R(context, name)
    pat = re.compile(re.escape(name) + r".{0,200}?(in[ _]progress|running|evaluating)", re.I | re.S)
    s.wait_body(lambda t: pat.search(t), message=f"the rule {name} as running")


@step('the document list shows the document "{name}"')
def doc_listed(context, name):
    sess(context).text(R(context, name))


@step('the button "{label}" is enabled')
def button_enabled(context, label):
    kit(context).enabled(sess(context).button(R(context, label)), f"the button {label}")


@step('the page does not show the button "{label}"')
def no_button(context, label):
    s = sess(context)
    kit(context).absent(s.page.get_by_role("button", name=ui.ci(R(context, label))),
                        f"the button {label} is shown")


@step('the page does not show the request table')
def no_table(context):
    s = sess(context)
    kit(context).absent(s.page.get_by_role("columnheader", name=ui.ci("Requester Email")), "the request table is shown")


@step('the page shows an error message')
def error_message(context):
    s = sess(context)
    loc = s.page.get_by_role("alert").or_(s.page.get_by_text(re.compile(r"error|failed|could not|try again", re.I)))
    loc.first.wait_for(state="visible")


@step('the page shows the text "{text}"')
def shows_text(context, text):
    sess(context).text(R(context, text))


@step('the page shows the document "{name}" in the document list')
def shows_document(context, name):
    sess(context).text(R(context, name))


@step('the page shows the status label "{label}" for the request "{alias}"')
def status_label(context, label, alias):
    s = sess(context)
    pat = re.compile(r"^\s*" + re.escape(label).replace(r"\ ", r"[ _]") + r"\s*$", re.I)
    s.page.get_by_role("status").filter(has_text=pat).or_(s.page.get_by_text(pat)).first.wait_for(state="visible")


@step('the upload controls of the document "{name}" are disabled')
def upload_disabled(context, name):
    s = sess(context)
    name = R(context, name)
    kit(context).disabled(s.page.get_by_role("button", name=re.compile(r"upload.*" + re.escape(name), re.I)).first,
                          f"the upload control of {name}")


@step('the template page document form field "{field}" holds "{value}"')
def form_field_holds(context, field, value):
    s = sess(context)
    f = s.page.get_by_label(ui.ci(field)).last
    domain.poll(lambda: f.input_value() == value, ui.UI_WAIT / 1000, message=f"{field} = {value}")


@step('the template page document form field "{field}" is read-only and holds "{value}"')
def form_field_readonly(context, field, value):
    s = sess(context)
    f = s.page.get_by_label(ui.ci(field)).last
    shown = f.input_value() if f.evaluate("e => e.tagName") != "SELECT" else f.evaluate(
        "e => e.options[e.selectedIndex] ? e.options[e.selectedIndex].text : ''")
    kit(context).require(shown.lower().replace("_", " ") == value.lower(), f"{field} holds '{shown}'")
    kit(context).require(not f.is_editable(), f"{field} is editable")


@step('the template page document form toggle "{toggle}" is off')
def toggle_off(context, toggle):
    s = sess(context)
    grp = s.page.get_by_role("group").filter(has=s.page.get_by_label(ui.ci("Document Name"))).last
    kit(context).require(not kit(context).flag(grp, toggle).is_checked(), f"the toggle {toggle} is on")


@step('the template page identity attribute list shows "{code}"')
def attr_listed(context, code):
    s = sess(context)
    s.page.get_by_role("tabpanel").get_by_text(ui.ci(R(context, code))).first.wait_for()


@step('the template page says that the document cannot be deleted because it is linked to one or more validation rules')
def cannot_delete(context):
    sess(context).text(re.compile(r"linked to one or more validation rules", re.I))


@step('the template page shows the document template "{name}"')
def template_doc_shown(context, name):
    s = sess(context)
    name = R(context, name)
    domain.poll(lambda: s.page.get_by_text(ui.ci(name)).count() > 0
                or s.page.locator(f"input[value='{name}']").count() > 0,
                ui.UI_WAIT / 1000, message=f"the document template {name}")
