"""Browser steps for the @ui scenarios (step 60), Playwright for Python.

Rules of this module (they keep the suite independent of one build):
- Elements are found by the visible texts, labels and column names that the
  criteria and decisions give, matched case-insensitively. No CSS class, test id,
  element id or build-specific route is used. The only routes used are '/' (D66)
  and the legacy or detail routes a criterion names itself.
- Every scenario runs in a new browser context: no stored cookies, storage or
  sessions. Login always goes through '/' and the 'Access the onboarding portal'
  button (D66) and then the Keycloak login form (D3, E1).
- Test data is made through the public API with the suite's domain steps; every
  organisation name holds the scenario's run id.
"""
import json
import os
import re
import sys
import time

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))

from behave import given, step, then, when  # noqa: E402,F401

from lib import config, domain  # noqa: E402
from lib.browser import REPORTS, TIMEOUT_MS, close_page, new_page, page_of  # noqa: E402,F401
from lib.client import call  # noqa: E402
from lib.stepsupport import resolve  # noqa: E402

KEYCLOAK_BASE = config.KEYCLOAK_URL.rstrip("/")

# ---------------------------------------------------------------- matching helpers

def _rx(text, whole=True):
    text = re.escape(text.strip())
    text = text.replace(r"\ ", r"\s+")
    return re.compile((r"^\s*%s\s*$" if whole else r"%s") % text, re.I)


def _wait(fn, what, timeout=None):
    deadline = time.time() + (timeout if timeout is not None else TIMEOUT_MS / 1000.0)
    last = None
    while True:
        try:
            result = fn()
            if result:
                return result
        except Exception as exc:  # noqa: BLE001
            last = exc
        if time.time() > deadline:
            raise AssertionError("%s%s" % (what, (" (%s)" % last) if last else ""))
        time.sleep(0.25)


def _visible(locator):
    out = []
    for i in range(locator.count()):
        item = locator.nth(i)
        try:
            if item.is_visible():
                out.append(item)
        except Exception:  # noqa: BLE001
            pass
    return out


CLICK_ROLES = ("button", "tab", "link", "menuitem", "option", "menuitemradio", "radio")


def find_clickable(scope, text, roles=CLICK_ROLES):
    """Visible control whose accessible name is the text (then: contains it)."""
    for whole in (True, False):
        for role in roles:
            found = _visible(scope.get_by_role(role, name=_rx(text, whole)))
            if found:
                return found[0]
    found = _visible(scope.get_by_text(_rx(text, True)))
    if found:
        return found[0]
    return None


def find_control(scope, text, roles=CLICK_ROLES, timeout=None):
    return _wait(lambda: find_clickable(scope, text, roles), "no visible control named %r" % text, timeout)


def find_field(scope, label, timeout=None):
    def look():
        for whole in (True, False):
            found = _visible(scope.get_by_label(_rx(label, whole)))
            if found:
                return found[0]
        for role in ("textbox", "combobox", "checkbox", "switch", "spinbutton", "listbox"):
            found = _visible(scope.get_by_role(role, name=_rx(label, False)))
            if found:
                return found[0]
        found = _visible(scope.get_by_placeholder(_rx(label, False)))
        return found[0] if found else None
    return _wait(look, "no visible field labelled %r" % label, timeout)


def body_text(page):
    return re.sub(r"\s+", " ", page.locator("body").inner_text())


def settle(page):
    page.wait_for_timeout(400)   # let a click's fetch start; networkidle returns at once when already idle
    try:
        page.wait_for_load_state("networkidle", timeout=TIMEOUT_MS)
    except Exception:  # noqa: BLE001
        pass


def dialog_scope(page, timeout=None):
    def look():
        for role in ("dialog", "alertdialog"):
            found = _visible(page.get_by_role(role))
            if found:
                return found[-1]
        return None
    return _wait(look, "no dialog is shown", timeout)


# ---------------------------------------------------------------- login and navigation

def keycloak_form_shown(page):
    return page.url.startswith(KEYCLOAK_BASE) and bool(_visible(page.get_by_label(_rx("Password", True))))


def start_login(context, base=None):
    page = new_page(context, base)
    page.goto(context.ui["base"] + "/")
    find_control(page, "Access the onboarding portal").click()
    _wait(lambda: keycloak_form_shown(page), "the Keycloak login page did not open")
    return page


def keycloak_submit(page, user, password):
    page.get_by_label(_rx("Username or email", True)).fill(user)
    page.get_by_label(_rx("Password", True)).fill(password)
    find_control(page, "Sign In", roles=("button",)).click()


def login(context, user, base=None):
    user = resolve(context, user)
    page = start_login(context, base)
    keycloak_submit(page, user, user + config.PASSWORD_SUFFIX)
    _wait(lambda: page.url.startswith(context.ui["base"]), "%s did not come back to the UI after login" % user)
    settle(page)
    context.ui["user"] = user
    return page


def req_org(context, alias):
    alias = resolve(context, alias)
    if alias not in context.reqs:
        raise AssertionError("unknown onboarding request alias %r" % alias)
    return context.reqs[alias]["org"]


def row_of(page, text):
    rows = _visible(page.get_by_role("row").filter(has_text=text))
    return rows[0] if rows else None


def detail_shown(page, org):
    return bool(_visible(page.get_by_role("heading", name=_rx(org, False)))) and row_of(page, org) is None


def open_list(context):
    """The request list through the navigation, by its name (criteria: 'list of
    onboarding requests', 'my onboarding requests')."""
    page = page_of(context)
    link = find_clickable(page, "onboarding requests", roles=("link", "button", "tab"))
    if link is None:
        raise AssertionError("no navigation entry to the list of onboarding requests")
    link.click()
    settle(page)
    _wait(lambda: page.get_by_role("table").count() > 0 or "onboarding request" in body_text(page).lower(),
          "the list of onboarding requests did not open")


def click_row(page, org):
    row = _wait(lambda: row_of(page, org), "no row of the list shows %r" % org)
    row.click()
    try:
        _wait(lambda: detail_shown(page, org), "", timeout=3)
        return
    except AssertionError:
        pass
    row = row_of(page, org)
    if row is not None:
        controls = _visible(row.get_by_role("link")) + _visible(row.get_by_role("button"))
        if controls:
            controls[-1].click()
    _wait(lambda: detail_shown(page, org), "the detail page of %r did not open from its row" % org)


def open_request(context, alias):
    page = page_of(context)
    org = req_org(context, alias)
    settle(page)
    if detail_shown(page, org):
        return
    if row_of(page, org) is None:
        open_list(context)
        filt = None
        try:
            filt = find_field(page, "Organisation name", timeout=2)
        except AssertionError:
            pass
        if filt is not None and filt.evaluate("e => e.tagName") in ("INPUT",):
            filt.fill(org)
            settle(page)
    click_row(page, org)
    settle(page)


def section_of(page, text):
    """Smallest visible block that contains the text and at least one control."""
    handle = page.evaluate_handle(
        """(text) => {
            const want = text.toLowerCase();
            let best = null, bestLen = 1e12;
            for (const el of document.querySelectorAll('body *')) {
                const t = (el.innerText || '').toLowerCase();
                if (!t.includes(want)) continue;
                if (!el.querySelector('button, a, input, select, textarea')) continue;
                if (el.offsetParent === null && el.tagName !== 'BODY') continue;
                if (t.length < bestLen) { best = el; bestLen = t.length; }
            }
            return best;
        }""", text)
    el = handle.as_element()
    if el is None:
        raise AssertionError("no section of the page shows %r" % text)
    return el


def doc_block(page, doc):
    """Block of one document: smallest element holding the document name and a
    file input or a download control."""
    handle = page.evaluate_handle(
        """(text) => {
            const want = text.toLowerCase();
            let best = null, bestLen = 1e12;
            for (const el of document.querySelectorAll('body *')) {
                const t = (el.innerText || '').toLowerCase();
                if (!t.includes(want)) continue;
                if (!el.querySelector('input[type=file], button, a')) continue;
                if (t.length < bestLen) { best = el; bestLen = t.length; }
            }
            return best;
        }""", doc)
    el = handle.as_element()
    if el is None:
        raise AssertionError("no document block shows %r" % doc)
    return el


# ---------------------------------------------------------------- Given: browser state

@given('a visitor without a session opens the start page')
def step_visitor(context):
    page = new_page(context)
    page.goto(context.ui["base"] + "/")
    settle(page)


@given('a visitor without a session opens the start page of the eIDAS-off UI')
def step_visitor_off(context):
    page = new_page(context, config.EIDAS_OFF_UI_URL)
    page.goto(context.ui["base"] + "/")
    settle(page)


@given('"{user:Q}" is logged in to the onboarding UI')
def step_logged_in(context, user):
    login(context, user)


@given('"{user:Q}" is logged in to the eIDAS-off onboarding UI')
def step_logged_in_off(context, user):
    login(context, user, config.EIDAS_OFF_UI_URL)


@step('the user logs in on the Keycloak page as "{user:Q}"')
def step_kc_login(context, user):
    user = resolve(context, user)
    page = page_of(context)
    _wait(lambda: keycloak_form_shown(page), "the Keycloak login page is not shown")
    keycloak_submit(page, user, user + config.PASSWORD_SUFFIX)
    context.ui["user"] = user


@step('the user logs in on the Keycloak page as "{user:Q}" with a wrong password')
def step_kc_login_wrong(context, user):
    page = page_of(context)
    _wait(lambda: keycloak_form_shown(page), "the Keycloak login page is not shown")
    keycloak_submit(page, resolve(context, user), "wrong-" + context.rid)


@step('the user logs out')
def step_logout(context):
    page = page_of(context)
    find_control(page, "Log out").click()
    settle(page)


# ---------------------------------------------------------------- When: navigation and actions

@step('the user opens the path "{path:Q}"')
def step_open_path(context, path):
    page = page_of(context)
    page.goto(context.ui["base"] + resolve(context, path))
    settle(page)


@step('the user opens the list of onboarding requests')
def step_open_list(context):
    open_list(context)


@step('the user opens the onboarding request "{alias:Q}"')
def step_open_request(context, alias):
    open_request(context, alias)


@step('the user opens the onboarding request "{alias:Q}" from the Actions column')
def step_open_by_action(context, alias):
    page = page_of(context)
    org = req_org(context, alias)
    if row_of(page, org) is None:
        open_list(context)
    row = _wait(lambda: row_of(page, org), "no row shows %r" % org)
    headers = [h.inner_text().strip().lower() for h in page.get_by_role("columnheader").all()]
    assert "actions" in headers, "the list has no 'Actions' column: %s" % headers
    cell = row.get_by_role("cell").nth(headers.index("actions"))
    controls = _visible(cell.get_by_role("link")) + _visible(cell.get_by_role("button"))
    assert controls, "the Actions cell of %r holds no control" % org
    controls[0].click()
    _wait(lambda: detail_shown(page, org), "the Actions control did not open the detail page of %r" % org)


@step('the user clicks the row of the onboarding request "{alias:Q}"')
def step_click_row(context, alias):
    click_row(page_of(context), req_org(context, alias))


@step('the user opens the onboarding procedure of "{label:Q}"')
def step_open_procedure(context, label):
    page = page_of(context)
    find_control(page, resolve(context, label), roles=("tab", "button", "link")).click()
    settle(page)


@step('the user clicks "{text:Q}"')
def step_click(context, text):
    page = page_of(context)
    find_control(page, resolve(context, text)).click()
    settle(page)


@step('the user clicks "{text:Q}" in the dialog')
def step_click_dialog(context, text):
    page = page_of(context)
    find_control(dialog_scope(page), resolve(context, text)).click()
    settle(page)


@step('the user clicks "{text:Q}" in the section of "{section:Q}"')
def step_click_in_section(context, text, section):
    page = page_of(context)
    scope = section_of(page, resolve(context, section))
    find_control(scope, resolve(context, text)).click()
    settle(page)


CONFIRM = re.compile(r"confirm|yes|ok|proceed|continue|delete|approve|reject|submit|request|save|send|add|retry", re.I)
CANCEL = re.compile(r"cancel|^no$|close|back|dismiss", re.I)


@step('the user confirms the dialog')
def step_confirm(context):
    page = page_of(context)
    native = len(context.ui["dialogs"])
    try:
        scope = dialog_scope(page, timeout=3)
    except AssertionError:
        assert native, "no confirmation dialog is shown"
        return
    buttons = [b for b in _visible(scope.get_by_role("button"))
               if CONFIRM.search(b.inner_text() or "") and not CANCEL.search(b.inner_text() or "")]
    assert buttons, "the dialog has no confirming button"
    buttons[-1].click()
    settle(page)


@step('the user cancels the dialog')
def step_cancel(context):
    page = page_of(context)
    try:
        scope = dialog_scope(page, timeout=3)
    except AssertionError:
        raise AssertionError("no confirmation dialog is shown")
    buttons = [b for b in _visible(scope.get_by_role("button")) if CANCEL.search(b.inner_text() or "")
               or CANCEL.search(b.get_attribute("aria-label") or "")]
    if buttons:
        buttons[0].click()
    else:
        page.keyboard.press("Escape")
    settle(page)


@step('native confirmation dialogs are dismissed')
def step_native_dismiss(context):
    context.ui["native_dialog"] = "dismiss"


@step('the user fills "{label:Q}" with "{value:QE}"')
def step_fill(context, label, value):
    page = page_of(context)
    field = find_field(page, resolve(context, label))
    field.fill(resolve(context, value).replace("\\n", "\n"))
    # Leave the field as a user does (Tab): commits the value ('change' event).
    field.press("Tab")
    settle(page)


@step('the user fills "{label:Q}" in the dialog with "{value:QE}"')
def step_fill_dialog(context, label, value):
    field = find_field(dialog_scope(page_of(context)), resolve(context, label))
    field.fill(resolve(context, value).replace("\\n", "\n"))


@step('the user fills the first "{label:Q}" field with "{value:QE}"')
def step_fill_first(context, label, value):
    page = page_of(context)
    _wait(lambda: _visible(page.get_by_label(_rx(label, False))), "no field %r" % label)
    _visible(page.get_by_label(_rx(label, False)))[0].fill(resolve(context, value))


@step('the user fills the last "{label:Q}" field with "{value:QE}"')
def step_fill_last(context, label, value):
    page = page_of(context)
    _wait(lambda: _visible(page.get_by_label(_rx(label, False))), "no field %r" % label)
    _visible(page.get_by_label(_rx(label, False)))[-1].fill(resolve(context, value))


def _select(field, option, page):
    tag = field.evaluate("e => e.tagName")
    if tag == "SELECT":
        labels = field.evaluate("e => Array.from(e.options).map(o => o.label || o.text)")
        for lab in labels:
            if _rx(option, True).match(lab or ""):
                field.select_option(label=lab)
                return
        for lab in labels:
            if _rx(option, False).search(lab or ""):
                field.select_option(label=lab)
                return
        raise AssertionError("the select offers no %r: %s" % (option, labels))
    field.click()
    find_control(page, option, roles=("option", "menuitem", "listitem")).click()


@step('the user selects "{option:Q}" in "{label:Q}"')
def step_select(context, option, label):
    page = page_of(context)
    _select(find_field(page, resolve(context, label)), resolve(context, option), page)
    settle(page)


@step('the user selects "{option:Q}" in the last "{label:Q}" field')
def step_select_last(context, option, label):
    page = page_of(context)
    _wait(lambda: _visible(page.get_by_label(_rx(label, False))), "no field %r" % label)
    _select(_visible(page.get_by_label(_rx(label, False)))[-1], resolve(context, option), page)


@step('the user sets "{label:Q}" to {value:B}')
def step_check(context, label, value):
    field = find_field(page_of(context), resolve(context, label))
    field.set_checked(value) if value is not None else None


@step('the user sets the last "{label:Q}" to {value:B}')
def step_check_last(context, label, value):
    page = page_of(context)
    _visible(page.get_by_label(_rx(label, False)))[-1].set_checked(value)


@step('the user uploads the fixture "{fixture:Q}" to the document "{doc:Q}"')
def step_ui_upload(context, fixture, doc):
    page = page_of(context)
    block = doc_block(page, resolve(context, doc))
    inputs = block.query_selector_all("input[type=file]")
    assert inputs, "the document %r has no file input" % doc
    inputs[0].set_input_files(os.path.join(domain.FIXTURES, resolve(context, fixture)))
    settle(page)


@step('the user writes the comment "{text:Q}"')
def step_write_comment(context, text):
    page = page_of(context)
    box = find_field(page, "comment")
    box.click()
    box.fill(resolve(context, text))


@step('the user sends the comment')
def step_send_comment(context):
    page = page_of(context)
    buttons = _visible(page.get_by_role("button", name=re.compile(r"comment", re.I)))
    if not buttons:
        buttons = _visible(page.get_by_role("button", name=re.compile(r"^\s*(submit|send|save|post)\s*$", re.I)))
    assert buttons, "no button to send the comment"
    before = body_text(page)
    buttons[-1].click()
    settle(page)
    _wait(lambda: body_text(page) != before, "nothing changed after sending the comment")


@step('the API call "{method:M} {pattern:Q}" fails with status {code:d}')
def step_route_fail(context, method, pattern, code):
    """Fault injection on a path of the decided contract (D65), '*' = one segment."""
    page = page_of(context)
    rx = re.compile(re.escape(resolve(context, pattern)).replace(r"\*", r"[^/?]+") + r"(\?.*)?$")

    def handler(route, request):
        if request.method == method and rx.search(request.url):
            route.fulfill(status=code, content_type="application/problem+json",
                          body=json.dumps({"type": "about:blank", "title": "Injected error", "status": code}))
        else:
            route.continue_()
    page.route("**/*", handler)


@step('the user waits {seconds:d} seconds')
def step_wait(context, seconds):
    time.sleep(seconds)


@step('the user reloads the page')
def step_reload(context):
    page = page_of(context)
    page.reload()
    settle(page)


# ---------------------------------------------------------------- Then: page content

@then('the page shows "{text:Q}"')
def step_shows(context, text):
    page = page_of(context)
    want = re.sub(r"\s+", " ", resolve(context, text)).strip()
    _wait(lambda: want in body_text(page), "the page does not show %r" % want)


@then('the page shows text matching "{pattern:Q}"')
def step_shows_rx(context, pattern):
    page = page_of(context)
    rx = re.compile(resolve(context, pattern), re.I)
    _wait(lambda: rx.search(body_text(page)), "no text on the page matches %r" % pattern)


@then('the dialog shows "{text:Q}"')
def step_dialog_shows(context, text):
    page = page_of(context)
    want = re.sub(r"\s+", " ", resolve(context, text)).strip()

    def look():
        if any(want in re.sub(r"\s+", " ", m) for m in context.ui["dialogs"]):
            return True
        scope = dialog_scope(page, timeout=0.5)
        return want in re.sub(r"\s+", " ", scope.inner_text())
    _wait(look, "no dialog shows %r" % want)


@then('a confirmation dialog is shown')
def step_dialog_shown(context):
    page = page_of(context)
    _wait(lambda: context.ui["dialogs"] or dialog_scope(page, timeout=0.5), "no confirmation dialog is shown")


@then('the page does not show "{text:Q}"')
def step_not_shows(context, text):
    page = page_of(context)
    settle(page)
    want = re.sub(r"\s+", " ", resolve(context, text)).strip()
    _wait(lambda: want not in body_text(page), "the page shows %r" % want, timeout=4)


@then('the page does not show text matching "{pattern:Q}"')
def step_not_shows_rx(context, pattern):
    page = page_of(context)
    settle(page)
    time.sleep(0.5)
    m = re.search(resolve(context, pattern), body_text(page), re.I)
    assert not m, "the page shows %r" % (m.group(0) if m else "")


@then('the page shows a heading "{text:Q}"')
def step_heading(context, text):
    page = page_of(context)
    _wait(lambda: _visible(page.get_by_role("heading", name=_rx(resolve(context, text), False))),
          "no heading %r" % text)


def _control_state(context, text, scope=None):
    page = page_of(context)
    return find_control(scope or page, resolve(context, text))


@then('the page shows the control "{text:Q}"')
def step_control(context, text):
    _control_state(context, text)


@then('the page shows the control "{text:Q}" enabled')
def step_control_enabled(context, text):
    ctl = _control_state(context, text)
    _wait(lambda: ctl.is_enabled() and ctl.get_attribute("aria-disabled") != "true", "%r is disabled" % text)


@then('the page shows the control "{text:Q}" disabled')
def step_control_disabled(context, text):
    ctl = _control_state(context, text)
    _wait(lambda: (not ctl.is_enabled()) or ctl.get_attribute("aria-disabled") == "true", "%r is enabled" % text)


@then('the page does not show the control "{text:Q}"')
def step_no_control(context, text):
    page = page_of(context)
    settle(page)
    time.sleep(0.5)
    ctl = find_clickable(page, resolve(context, text), roles=("button", "link", "menuitem", "tab"))
    assert ctl is None, "the page shows the control %r" % text


@then('the menu item "{text:Q}" is disabled')
def step_menu_disabled(context, text):
    ctl = find_control(page_of(context), resolve(context, text), roles=("menuitem", "option", "button", "listitem"))
    assert (not ctl.is_enabled()) or ctl.get_attribute("aria-disabled") == "true", "%r is clickable" % text


@then('the menu item "{text:Q}" is enabled')
def step_menu_enabled(context, text):
    ctl = find_control(page_of(context), resolve(context, text), roles=("menuitem", "option", "button", "listitem"))
    assert ctl.is_enabled() and ctl.get_attribute("aria-disabled") != "true", "%r is not clickable" % text


@then('the page shows the field "{label:Q}"')
def step_field(context, label):
    find_field(page_of(context), resolve(context, label))


@then('the page shows the fields "{labels:Q}"')
def step_fields(context, labels):
    for label in [x.strip() for x in resolve(context, labels).split(",") if x.strip()]:
        find_field(page_of(context), label)


@then('the page does not show the field "{label:Q}"')
def step_no_field(context, label):
    page = page_of(context)
    settle(page)
    found = _visible(page.get_by_label(_rx(resolve(context, label), True)))
    assert not found, "the page shows a field %r" % label


@then('the field "{label:Q}" is a multi-line text field')
def step_textarea(context, label):
    field = find_field(page_of(context), resolve(context, label))
    tag = field.evaluate("e => e.tagName")
    assert tag == "TEXTAREA" or field.get_attribute("aria-multiline") == "true", "%r is a %s" % (label, tag)


@then('the field "{label:Q}" is optional')
def step_optional(context, label):
    field = find_field(page_of(context), resolve(context, label))
    assert not field.evaluate("e => e.required") and field.get_attribute("aria-required") != "true", \
        "%r is required" % label


def _marked_required(page, field, label):
    """Required when the field says so (required, aria-required), or when the empty
    field makes the form show a 'required' message naming it."""
    if field.evaluate("e => !!e.required") or field.get_attribute("aria-required") == "true":
        return True
    tag = field.evaluate("e => e.tagName")
    if tag in ("INPUT", "TEXTAREA") and field.get_attribute("type") not in ("checkbox", "radio"):
        if field.input_value():
            field.fill("")
        field.blur()
    words = re.escape(label.strip().lower()).replace(r"\ ", r"\s+")
    rx = re.compile(r"%s.{0,60}\brequired\b|\brequired\b.{0,30}%s" % (words, words), re.I)
    try:
        _wait(lambda: rx.search(body_text(page)) or field.get_attribute("aria-invalid") == "true", "", timeout=3)
        return True
    except AssertionError:
        return False


@then('the field "{label:Q}" is required')
def step_required(context, label):
    page = page_of(context)
    field = find_field(page, resolve(context, label))
    assert _marked_required(page, field, resolve(context, label)), "%r is not marked required" % label


@then('the field "{label:Q}" holds "{value:QE}"')
def step_field_value(context, label, value):
    field = find_field(page_of(context), resolve(context, label))
    want = resolve(context, value)
    _wait(lambda: field.input_value() == want, "%r holds %r, not %r" % (label, field.input_value(), want))


@then('the field "{label:Q}" is read-only')
def step_readonly(context, label):
    field = find_field(page_of(context), resolve(context, label))
    assert (not field.is_editable()) or field.get_attribute("aria-readonly") == "true", "%r is editable" % label


@then('the field "{label:Q}" is editable')
def step_editable(context, label):
    field = find_field(page_of(context), resolve(context, label))
    assert field.is_editable(), "%r is not editable" % label


@then('the select "{label:Q}" offers "{options:Q}"')
def step_offers(context, label, options):
    field = find_field(page_of(context), resolve(context, label))
    labels = field.evaluate("e => e.options ? Array.from(e.options).map(o => o.label || o.text) : []")
    for opt in [o.strip() for o in resolve(context, options).split(",") if o.strip()]:
        assert any(_rx(opt, True).match(x or "") for x in labels), "%r does not offer %r: %s" % (label, opt, labels)


@then('the select "{label:Q}" does not offer "{options:Q}"')
def step_not_offers(context, label, options):
    field = find_field(page_of(context), resolve(context, label))
    labels = field.evaluate("e => e.options ? Array.from(e.options).map(o => o.label || o.text) : []")
    for opt in [o.strip() for o in resolve(context, options).split(",") if o.strip()]:
        assert not any(_rx(opt, True).match(x or "") for x in labels), "%r offers %r" % (label, opt)


@then('the select "{label:Q}" offers exactly the participant types that have an onboarding procedure template')
def step_offers_types(context, label):
    field = find_field(page_of(context), resolve(context, label))
    labels = [x.strip() for x in field.evaluate("e => Array.from(e.options).filter(o => !o.disabled).map(o => o.label || o.text)")]
    tpls = domain.expect(call("GET", "/v1/onboardingProcedureTemplates", user=domain.MANAGER), 200).json or []
    want = sorted((t.get("participantType") or {}).get("label") for t in tpls)
    assert sorted(labels) == want, "the select offers %s; the types with a template are %s" % (sorted(labels), want)


@then('the table shows the columns "{columns:Q}"')
def step_columns(context, columns):
    page = page_of(context)
    want = [c.strip() for c in resolve(context, columns).split(",") if c.strip()]

    def look():
        heads = [re.sub(r"\s+", " ", h.inner_text()).strip() for h in page.get_by_role("columnheader").all()]
        missing = [c for c in want if not any(any(_rx(alt, False).search(h) for alt in c.split("|")) for h in heads)]
        return (not missing) or None
    _wait(look, "the table lacks columns of %s; it has %s" % (want, [h.inner_text() for h in page.get_by_role("columnheader").all()]))


def _data_rows(page):
    rows = []
    for row in page.get_by_role("row").all():
        if row.get_by_role("columnheader").count():
            continue
        if row.is_visible():
            rows.append(row)
    return rows


@then('the table shows a row with "{text:Q}"')
def step_row_with(context, text):
    page = page_of(context)
    want = resolve(context, text)
    _wait(lambda: row_of(page, want), "no row shows %r" % want)


@then('the table shows no row with "{text:Q}"')
def step_no_row(context, text):
    page = page_of(context)
    settle(page)
    want = resolve(context, text)
    _wait(lambda: row_of(page, want) is None, "a row shows %r" % want, timeout=4)


@then('the row of the onboarding request "{alias:Q}" shows "{text:Q}"')
def step_row_shows(context, alias, text):
    page = page_of(context)
    org = req_org(context, alias)
    want = resolve(context, text)
    _wait(lambda: (row_of(page, org) is not None) and want in row_of(page, org).inner_text(),
          "the row of %r does not show %r" % (org, want))


@then('the table shows {n:d} rows')
def step_n_rows(context, n):
    page = page_of(context)
    _wait(lambda: len(_data_rows(page)) == n, "the table does not show %d rows" % n)


@then('every row of the table shows "{text:Q}"')
def step_every_row(context, text):
    page = page_of(context)
    want = resolve(context, text)
    settle(page)

    def look():
        rows = _data_rows(page)
        return rows and all(want.lower() in r.inner_text().lower() for r in rows)
    _wait(look, "not every row shows %r: %s" % (want, [r.inner_text() for r in _data_rows(page)][:3]))


@then('the rows of the table are ordered by the column "{column:Q}" {direction}')
def step_rows_ordered(context, column, direction):
    page = page_of(context)
    settle(page)
    time.sleep(0.7)
    heads = [h.inner_text().strip().lower() for h in page.get_by_role("columnheader").all()]
    idx = next(i for i, h in enumerate(heads) if column.lower() in h)
    values = [r.get_by_role("cell").nth(idx).inner_text().strip() for r in _data_rows(page)]
    stamps = [_parse_shown_date(v) for v in values]
    want = sorted(stamps, reverse=direction.startswith("desc"))
    assert stamps == want, "column %r is not %s: %s" % (column, direction, values)
    context.vars.setdefault("ui_seen_orders", []).append(stamps)


def _parse_shown_date(text):
    nums = [int(x) for x in re.findall(r"\d+", text)]
    if len(nums) < 3:
        raise AssertionError("no date in %r" % text)
    if nums[0] > 31:            # year first
        y, mo, d = nums[0], nums[1], nums[2]
    else:                       # day first (D/M/Y) is the European reading
        d, mo, y = nums[0], nums[1], nums[2]
    rest = nums[3:6] + [0] * (3 - len(nums[3:6]))
    return (y, mo, d) + tuple(rest)


@then('the page shows the request status "{label:Q}"')
def step_status_label(context, label):
    page = page_of(context)
    want = resolve(context, label)
    _wait(lambda: re.search(r"(^|\W)%s(\W|$)" % re.escape(want), body_text(page)),
          "the page does not show the status %r" % want)


@then('the address is "{path:Q}"')
def step_address(context, path):
    page = page_of(context)
    want = context.ui["base"] + resolve(context, path)
    _wait(lambda: page.url.split("?")[0].split("#")[0].rstrip("/") == want.rstrip("/"),
          "the address is %s, not %s" % (page.url, want))


@then('the Keycloak login page is shown')
def step_kc_shown(context):
    page = page_of(context)
    _wait(lambda: keycloak_form_shown(page), "the Keycloak login page is not shown (address %s)" % page.url)


@then('the Keycloak login page is still shown with an error')
def step_kc_error(context):
    page = page_of(context)
    time.sleep(1)
    assert keycloak_form_shown(page), "the user left the Keycloak login page (address %s)" % page.url
    assert re.search(r"invalid", body_text(page), re.I), "the Keycloak page shows no error"


@then('the user is back in the onboarding UI')
def step_back_in_ui(context):
    page = page_of(context)
    _wait(lambda: page.url.startswith(context.ui["base"]), "the user is not back in the UI (%s)" % page.url)
    settle(page)


@then('the page shows the request creation form')
def step_creation_form(context):
    page = page_of(context)
    find_field(page, "Organisation name")
    find_field(page, "Participant type")


@then('the page shows the detail of the onboarding request "{alias:Q}"')
def step_detail(context, alias):
    page = page_of(context)
    org = req_org(context, alias)
    _wait(lambda: detail_shown(page, org), "the detail page of %r is not shown (%s)" % (org, page.url))


@then('the page shows the detail of the newest onboarding request of "{user:Q}"')
def step_detail_newest(context, user):
    user = resolve(context, user)
    page = page_of(context)
    reqs = _wait(lambda: domain.own_requests(user), "%s owns no onboarding request" % user)
    for r in reqs:
        if (r["id"], user) not in context.created:
            context.created.append((r["id"], user))
    newest = max(reqs, key=lambda r: r.get("creationTimestamp") or "")
    context.reqs["created-in-ui"] = {"id": newest["id"], "owner": user, "org": newest["organization"]}
    context.req_alias = "created-in-ui"
    _wait(lambda: detail_shown(page, newest["organization"]), "the new request's detail is not shown (%s)" % page.url)


@then('the page shows the list of onboarding requests with "{alias:Q}"')
def step_list_with(context, alias):
    page = page_of(context)
    org = req_org(context, alias)
    _wait(lambda: row_of(page, org), "the list with %r is not shown (%s)" % (org, page.url))


@then('the browser sent no request to a path ending in "{suffix:Q}"')
def step_no_call(context, suffix):
    settle(page_of(context))
    hits = [u for m, u in context.ui["requests"] if u.split("?")[0].endswith(resolve(context, suffix))]
    assert not hits, "the browser called %s" % hits


@then('the browser sent "{method:M}" to a path ending in "{suffix:Q}"')
def step_call(context, method, suffix):
    page = page_of(context)
    suffix = resolve(context, suffix)
    _wait(lambda: [u for m, u in context.ui["requests"] if m == method and u.split("?")[0].endswith(suffix)],
          "the browser did not send %s ...%s" % (method, suffix))


@then('the download of the document "{doc:Q}" gives the content of the fixture "{fixture:Q}"')
def step_download(context, doc, fixture):
    page = page_of(context)
    block = doc_block(page, resolve(context, doc))
    controls = [c for c in block.query_selector_all("button, a")
                if re.search(r"download", (c.inner_text() or "") + " " + (c.get_attribute("aria-label") or "")
                             + " " + (c.get_attribute("title") or ""), re.I)
                or (c.inner_text() or "").strip().lower().endswith(os.path.splitext(fixture)[1])]
    assert controls, "the document %r has no download control" % doc
    with page.expect_download() as info:
        controls[0].click()
    path = info.value.path()
    with open(path, "rb") as fh:
        got = fh.read()
    want = domain.fixture_bytes(resolve(context, fixture))
    assert got == want, "the download differs from the original (%d bytes, original %d)" % (len(got), len(want))
    context.vars["download_name"] = info.value.suggested_filename


@then('the downloaded file is named "{name:Q}"')
def step_download_name(context, name):
    assert context.vars.get("download_name") == resolve(context, name), \
        "the download is named %r" % context.vars.get("download_name")


@then('the section of "{section:Q}" shows "{text:Q}"')
def step_section_shows(context, section, text):
    page = page_of(context)
    want = resolve(context, text)
    _wait(lambda: want.lower() in section_of(page, resolve(context, section)).inner_text().lower(),
          "the section of %r does not show %r" % (section, want))


@then('the document "{doc:Q}" shows "{text:Q}"')
def step_doc_shows(context, doc, text):
    page = page_of(context)
    want = resolve(context, text)
    _wait(lambda: want.lower() in re.sub(r"\s+", " ", doc_block(page, resolve(context, doc)).inner_text()).lower(),
          "the document %r does not show %r" % (doc, want))


@then('the document "{doc:Q}" shows text matching "{pattern:Q}"')
def step_doc_shows_rx(context, doc, pattern):
    page = page_of(context)
    rx = re.compile(resolve(context, pattern), re.I)
    _wait(lambda: rx.search(re.sub(r"\s+", " ", doc_block(page, resolve(context, doc)).inner_text())),
          "the document %r shows no text matching %r" % (doc, pattern))


@then('the document "{doc:Q}" has an enabled file input')
def step_doc_upload_enabled(context, doc):
    block = doc_block(page_of(context), resolve(context, doc))
    inputs = block.query_selector_all("input[type=file]")
    assert inputs and all(i.is_enabled() for i in inputs), "the document %r cannot be uploaded" % doc


@then('the document "{doc:Q}" accepts only "{mime:Q}" files')
def step_doc_accept(context, doc, mime):
    block = doc_block(page_of(context), resolve(context, doc))
    inputs = block.query_selector_all("input[type=file]")
    assert inputs, "the document %r has no file input" % doc
    accept = (inputs[0].get_attribute("accept") or "").lower()
    assert resolve(context, mime).lower() in [a.strip() for a in accept.split(",")], \
        "the file input of %r accepts %r" % (doc, accept)


@then('the document "{doc:Q}" cannot be uploaded')
def step_doc_upload_disabled(context, doc):
    block = doc_block(page_of(context), resolve(context, doc))
    inputs = block.query_selector_all("input[type=file]")
    assert (not inputs) or all(not i.is_enabled() for i in inputs), "the document %r can still be uploaded" % doc


@then('the comment box cannot be used')
def step_comment_disabled(context):
    page = page_of(context)
    settle(page)
    boxes = _visible(page.get_by_label(_rx("comment", False))) + _visible(page.get_by_placeholder(_rx("comment", False)))
    assert all(not b.is_editable() for b in boxes), "the comment box can still be used"


def _comment_shown(context, text, user=None):
    """The comment text, a date and (when given) the username in the same comment block:
    the text element or one of its three nearest ancestors."""
    page = page_of(context)
    want = resolve(context, text)
    who = resolve(context, user) if user else None

    def look():
        for item in _visible(page.get_by_text(want, exact=False)):
            for depth in range(0, 4):
                block = item.locator("xpath=ancestor-or-self::*[%d]" % (depth + 1)) if depth else item
                t = block.inner_text()
                if re.search(r"\d{1,4}[/.-]\d{1,2}[/.-]\d{1,4}", t):
                    return who is None or who in t
        return False
    _wait(look, "the comment %r is not shown with a timestamp%s" % (want, " and %r" % who if who else ""))


@then('the comment "{text:Q}" is shown with a timestamp and the username "{user:Q}"')
def step_comment_shown(context, text, user):
    _comment_shown(context, text, user)


@then('the comment "{text:Q}" is shown with a timestamp')
def step_comment_shown_ts(context, text):
    _comment_shown(context, text)


# ---------------------------------------------------------------- Then: data through the API

def eventually(fn):
    """API checks after a UI action: the UI may still be sending the call."""
    import functools

    @functools.wraps(fn)
    def wrapper(*args, **kwargs):
        deadline = time.time() + 10
        while True:
            try:
                return fn(*args, **kwargs)
            except AssertionError:
                if time.time() > deadline:
                    raise
                time.sleep(0.5)
    return wrapper


@then('the onboarding request "{alias:Q}" has the status "{status:Q}"')
@eventually
def step_api_status(context, alias, status):
    rid = context.reqs[resolve(context, alias)]["id"]
    domain.wait_status(rid, status, timeout=15)


@then('"{user:Q}" owns an onboarding request with the organisation name "{org:Q}"')
@eventually
def step_owns(context, user, org):
    user, org = resolve(context, user), resolve(context, org)
    reqs = [r for r in domain.own_requests(user) if r.get("organization") == org]
    for r in reqs:
        if (r["id"], user) not in context.created:
            context.created.append((r["id"], user))
    assert reqs, "%s owns no request named %r" % (user, org)
    context.vars["ui_created"] = reqs[0]


@then('the template for "{ptype:Q}" has the application instructions "{text:QE}"')
@eventually
def step_tpl_instr(context, ptype, text):
    tpl = domain.find_template(ptype)
    full = domain.get_template(tpl["id"])
    want = resolve(context, text).replace("\\n", "\n")
    got = full.get("applicationInstructions")
    assert (got or "").replace("\r\n", "\n") == want, "the template holds %r" % got


@then('the template for "{ptype:Q}" exists with the document template "{name:Q}"')
@eventually
def step_tpl_doc(context, ptype, name):
    tpl = domain.find_template(ptype)
    assert tpl, "no template for %s" % ptype
    full = domain.get_template(tpl["id"])
    names = [d.get("name") for d in full.get("documentTemplates") or []]
    assert resolve(context, name) in names, "the template's documents are %s" % names


@then('the template for "{ptype:Q}" has the expiration timeframe {n:d} "{unit:Q}"')
@eventually
def step_tpl_timeframe(context, ptype, n, unit):
    full = domain.get_template(domain.find_template(ptype)["id"])
    got = (full.get("expirationTimeframe"), full.get("expirationTimeframeTimeUnit"))
    assert got == (n, unit), "the template holds %s" % (got,)


@then('the template for "{ptype:Q}" has no identity attribute')
@eventually
def step_tpl_no_attr(context, ptype):
    full = domain.get_template(domain.find_template(ptype)["id"])
    assert not full.get("identityAttributes"), "the template holds %s" % full.get("identityAttributes")


@then('the template for "{ptype:Q}" has the identity attribute "{code:Q}"')
@eventually
def step_tpl_attr(context, ptype, code):
    full = domain.get_template(domain.find_template(ptype)["id"])
    codes = [a.get("code") for a in full.get("identityAttributes") or []]
    assert resolve(context, code) in codes, "the template holds %s" % codes


@then('the onboarding request "{alias:Q}" has the identity attribute "{code:Q}"')
@eventually
def step_req_attr(context, alias, code):
    req = domain.request_json(context.reqs[resolve(context, alias)]["id"])
    codes = [a.get("code") for a in req.get("identityAttributes") or []]
    assert resolve(context, code) in codes, "the request holds %s" % codes


@then('the onboarding request "{alias:Q}" does not have the identity attribute "{code:Q}"')
@eventually
def step_req_no_attr(context, alias, code):
    req = domain.request_json(context.reqs[resolve(context, alias)]["id"])
    codes = [a.get("code") for a in req.get("identityAttributes") or []]
    assert resolve(context, code) not in codes, "the request still holds %s" % codes


@then('the onboarding request "{alias:Q}" has a document requested with the description "{desc:Q}"')
@eventually
def step_req_extra_doc(context, alias, desc):
    req = domain.request_json(context.reqs[resolve(context, alias)]["id"])
    want = resolve(context, desc)
    assert any(want in ((d.get("description") or "") + (d.get("documentTemplate") or {}).get("description", ""))
               for d in req.get("documents") or []), "no requested document %r" % want


@then('the template for "{ptype:Q}" has a rule whose name starts with "{name:Q}"')
@eventually
def step_tpl_rule(context, ptype, name):
    rules = domain.list_rules(domain.find_template(ptype)["id"])
    want = resolve(context, name)
    assert any((r.get("name") or "").startswith(want) for r in rules), "rules: %s" % [r.get("name") for r in rules]


# ---------------------------------------------------------------- accessibility

@then('the page has no WCAG 2.1 AA violations')
def step_axe(context):
    from axe_playwright_python.sync_playwright import Axe
    page = page_of(context)
    settle(page)
    time.sleep(0.5)
    results = Axe().run(page, options={"runOnly": {"type": "tag",
                                                   "values": ["wcag2a", "wcag2aa", "wcag21a", "wcag21aa"]}})
    violations = results.response.get("violations", [])
    os.makedirs(os.path.join(REPORTS, "a11y"), exist_ok=True)
    name = re.sub(r"[^A-Za-z0-9_-]+", "_", context.scenario.name)[:80]
    with open(os.path.join(REPORTS, "a11y", name + ".json"), "w") as fh:
        json.dump({"url": page.url, "violations": violations}, fh, indent=2)
    summary = ["%s (%s, %d nodes): %s" % (v["id"], v.get("impact"), len(v.get("nodes", [])), v.get("help"))
               for v in violations]
    print("axe on %s: %d violations" % (page.url, len(violations)))
    for line in summary:
        print("  " + line)
    assert not violations, "WCAG 2.1 AA violations on %s:\n  %s" % (page.url, "\n  ".join(summary))


# ---------------------------------------------------------------- more steps (setup, dialogs, lists)

@given('the criterion is checked by hand')
def step_manual(context):
    context.scenario.skip("@manual: see COVERAGE.md, section UI scenarios checked by hand")


@given('"{user:Q}" has no onboarding request')
def step_no_request(context, user):
    user = resolve(context, user)
    for req in domain.own_requests(user):
        domain.delete_request_any(req["id"], user)
    assert not domain.own_requests(user), "%s still owns onboarding requests" % user


@step('the user clicks "{text:Q}" when it is shown')
def step_click_optional(context, text):
    page = page_of(context)
    settle(page)
    ctl = find_clickable(page, resolve(context, text))
    if ctl is not None and ctl.is_enabled():
        ctl.click()
        settle(page)


TRASH = re.compile(r"delete|remove|trash|\U0001F5D1", re.I)


@step('the user clicks the trash icon of "{text:Q}"')
def step_trash(context, text):
    """The criteria name a 'trash icon'; an icon button is found by an accessible
    name, title or glyph that means delete, inside the smallest block that shows the text
    (or holds it as a field value)."""
    page = page_of(context)
    want = resolve(context, text)
    handle = page.evaluate_handle(
        """(want) => {
            const w = want.toLowerCase();
            const holds = el => (el.innerText || '').toLowerCase().includes(w) ||
                Array.from(el.querySelectorAll('input, textarea, select')).some(i =>
                    (i.value || '').toLowerCase().includes(w) ||
                    (i.selectedOptions && Array.from(i.selectedOptions).some(o => o.text.toLowerCase().includes(w))));
            const trash = el => Array.from(el.querySelectorAll('button, a, [role=button]')).filter(b => {
                const s = ((b.innerText || '') + ' ' + (b.getAttribute('aria-label') || '') + ' ' +
                           (b.getAttribute('title') || '')).toLowerCase();
                return /delete|remove|trash|\\u{1F5D1}/u.test(s) && b.offsetParent !== null;
            });
            let best = null, bestLen = 1e12;
            for (const el of document.querySelectorAll('body *')) {
                if (!holds(el)) continue;
                const t = trash(el);
                if (t.length !== 1) continue;
                const len = (el.innerText || '').length;
                if (len < bestLen) { best = t[0]; bestLen = len; }
            }
            return best;
        }""", want)
    el = handle.as_element()
    if el is None:
        raise AssertionError("no trash icon next to %r" % want)
    el.click()
    settle(page)


@then('the dialog shows text matching "{pattern:Q}"')
def step_dialog_rx(context, pattern):
    page = page_of(context)
    rx = re.compile(resolve(context, pattern), re.I)

    def look():
        if any(rx.search(re.sub(r"\s+", " ", m)) for m in context.ui["dialogs"]):
            return True
        return rx.search(re.sub(r"\s+", " ", dialog_scope(page, timeout=0.5).inner_text()))
    _wait(look, "no dialog shows text matching %r" % pattern)


@then('no dialog is shown')
def step_no_dialog(context):
    page = page_of(context)
    settle(page)
    time.sleep(0.5)
    for role in ("dialog", "alertdialog"):
        assert not _visible(page.get_by_role(role)), "a dialog is still shown"


@then('the dialog shows the eIDAS attribute values of the document "{doc:Q}"')
def step_dialog_eidas(context, doc):
    page = page_of(context)
    req = context.reqs[context.req_alias]
    full = domain.request_json(req["id"])
    d = domain.find_doc(full, resolve(context, doc))
    attrs = domain.expect(call("GET", "/v1/onboardingRequests/%s/documents/%s/eidasAttributes" % (req["id"], d["id"]),
                               user=domain.NOTARY), 200).json
    values = [str(a.get("value")) for a in attrs if a.get("value") not in (None, "", [])]
    assert values, "the eIDAS document holds no values"

    def look():
        text = re.sub(r"\s+", " ", dialog_scope(page, timeout=0.5).inner_text())
        return all(re.sub(r"\s+", " ", v) in text for v in values[:3])
    _wait(look, "the dialog does not show the eIDAS values %s" % values[:3])


def _selected_label(field):
    return field.evaluate("e => e.selectedOptions && e.selectedOptions.length ? e.selectedOptions[0].text : e.value")


@then('the select "{label:Q}" shows "{option:Q}" selected')
def step_selected(context, label, option):
    field = find_field(page_of(context), resolve(context, label))
    want = resolve(context, option)
    _wait(lambda: _rx(want, True).match(_selected_label(field) or ""), "%r shows %r" % (label, _selected_label(field)))


def _last(context, label):
    page = page_of(context)
    found = _wait(lambda: _visible(page.get_by_label(_rx(resolve(context, label), False))), "no field %r" % label)
    return found[-1]


@then('the last "{label:Q}" field holds "{value:QE}"')
def step_last_holds(context, label, value):
    field = _last(context, label)
    want = resolve(context, value)
    got = field.input_value() if field.evaluate("e => e.tagName") != "SELECT" else _selected_label(field)
    assert got == want, "the last %r holds %r, not %r" % (label, got, want)


@then('the last "{label:Q}" field is not checked')
def step_last_unchecked(context, label):
    field = _last(context, label)
    assert not field.is_checked(), "the last %r is checked" % label


@then('the last "{label:Q}" field shows "{value:Q}" and is read-only')
def step_last_readonly(context, label, value):
    page = page_of(context)
    want = resolve(context, value)
    if not _visible(page.get_by_label(_rx(resolve(context, label), False))):
        # Shown as text, not as a form field: read-only by nature (the label and its value).
        rx = re.compile(r"%s\s*:?\s*(\S+\s+){0,3}?%s" % (re.escape(label), re.escape(want)), re.I)
        _wait(lambda: rx.search(body_text(page)), "the page does not show %r with the value %r" % (label, want))
        return
    field = _last(context, label)
    tag = field.evaluate("e => e.tagName")
    got = field.input_value() if tag in ("INPUT", "TEXTAREA") else (
        _selected_label(field) if tag == "SELECT" else field.inner_text())
    assert want.lower() in (got or "").lower(), "the last %r shows %r" % (label, got)
    assert (not field.is_editable()) or field.get_attribute("aria-readonly") == "true", "the last %r is editable" % label


@then('the last "{label:Q}" field is required')
def step_last_required(context, label):
    field = _last(context, label)
    assert _marked_required(page_of(context), field, resolve(context, label)), "the last %r is not marked required" % label


@step('the user picks the first option in every empty select')
def step_pick_first(context):
    page = page_of(context)
    for sel in _visible(page.locator("select")):
        if not sel.input_value():
            opts = sel.evaluate("e => Array.from(e.options).filter(o => !o.disabled && o.value).map(o => o.value)")
            if opts:
                sel.select_option(value=opts[0])
    settle(page)


@then('a field of the page is marked invalid')
def step_invalid(context):
    """An error is highlighted: a field marked invalid (aria-invalid, :invalid) or an error
    text naming what is missing or wrong."""
    page = page_of(context)
    rx = re.compile(r"\b(is required|required|invalid|must (be|have|contain)|at least)\b", re.I)
    _wait(lambda: page.locator("[aria-invalid=true], :invalid:not(form):not(fieldset)").count() > 0
          or rx.search(body_text(page)), "no field is marked invalid and no error is shown")


@then('the page shows a control matching "{pattern:Q}"')
def step_control_rx(context, pattern):
    page = page_of(context)
    rx = re.compile(resolve(context, pattern), re.I)
    _wait(lambda: any(_visible(page.get_by_role(r, name=rx)) for r in ("button", "link", "menuitem")),
          "no control matches %r" % pattern)


NEXT = ("Next", "Next page", "›", "»", ">")


@step('the user goes to the next page')
def step_next_page(context):
    page = page_of(context)
    rows = [r.inner_text() for r in _data_rows(page)]
    context.vars["ui_prev_rows"] = rows
    for name in NEXT:
        ctl = find_clickable(page, name, roles=("button", "link"))
        if ctl is not None:
            ctl.click()
            settle(page)
            _wait(lambda: [r.inner_text() for r in _data_rows(page)] != rows, "the next page shows the same rows")
            return
    raise AssertionError("no control to go to the next page")


def _sort_select(page, column):
    for sel in _visible(page.locator("select")):
        labels = sel.evaluate("e => Array.from(e.options).map(o => o.text)")
        if any(column.lower() in (x or "").lower() for x in labels):
            return sel, labels
    return None, []


@then('the page offers sorting by "{column:Q}"')
def step_offers_sort(context, column):
    page = page_of(context)
    sel, _ = _sort_select(page, column)
    if sel is not None:
        return
    head = find_clickable(page, column, roles=("columnheader", "button"))
    assert head is not None and (head.get_attribute("aria-sort") is not None or head.get_by_role("button").count()
                                 or head.evaluate("e => e.tagName") == "BUTTON"), "no sorting by %r is offered" % column


ASC = re.compile(r"asc|oldest|earliest|a\s*-\s*z|↑", re.I)
DESC = re.compile(r"desc|newest|latest|z\s*-\s*a|↓", re.I)


@step('the user sorts by "{column:Q}" {direction}')
def step_sort(context, column, direction):
    page = page_of(context)
    want = ASC if direction.startswith("asc") else DESC
    sel, labels = _sort_select(page, column)
    if sel is not None:
        pick = [x for x in labels if column.lower() in x.lower() and want.search(x)]
        assert pick, "no %s sort option for %r in %s" % (direction, column, labels)
        sel.select_option(label=pick[0])
        settle(page)
        return
    for _ in range(3):
        head = find_control(page, column, roles=("columnheader", "button"))
        head.click()
        settle(page)
        sort = (find_control(page, column, roles=("columnheader",)).get_attribute("aria-sort") or "")
        if sort.startswith(direction[:3]):
            return
    raise AssertionError("the column %r could not be sorted %s" % (column, direction))


@then('the order by "{column:Q}" {direction} continues across the pages')
def step_order_continues(context, column, direction):
    seen = context.vars.get("ui_seen_orders") or []
    assert len(seen) >= 2, "two ordered pages are needed"
    a, b = seen[-2], seen[-1]
    ok = a[-1] <= b[0] if direction.startswith("asc") else a[-1] >= b[0]
    assert ok, "the last row of page 1 (%s) and the first row of page 2 (%s) break the order" % (a[-1], b[0])


@step('the user registers a new account on the Keycloak page')
def step_register(context):
    if not (config.KEYCLOAK_ADMIN_USER and config.KEYCLOAK_ADMIN_PASSWORD):
        context.scenario.skip("self-registration leaves a Keycloak user behind; it needs KEYCLOAK_ADMIN_USER "
                              "and KEYCLOAK_ADMIN_PASSWORD to remove it afterwards")
        return
    from lib.client import delete_throwaway_user
    page = page_of(context)
    name = "uireg" + context.rid
    find_control(page, "Register", roles=("link", "button")).click()
    page.get_by_label(_rx("Username", True)).fill(name)
    page.get_by_label(_rx("Email", True)).fill(name + "@example.org")
    page.get_by_label(_rx("First name", True)).fill("Ui")
    page.get_by_label(_rx("Last name", True)).fill("Registered")
    page.get_by_label(_rx("Password", True)).fill(name + config.PASSWORD_SUFFIX)
    page.get_by_label(_rx("Confirm password", True)).fill(name + config.PASSWORD_SUFFIX)
    context.cleanups.append(lambda: delete_throwaway_user(name))
    find_control(page, "Register", roles=("button",)).click()
    context.ui["user"] = name


@step('the user cannot submit the onboarding request')
def step_cannot_submit(context):
    page = page_of(context)
    ctl = find_control(page, "Submit", roles=("button",))
    if (not ctl.is_enabled()) or ctl.get_attribute("aria-disabled") == "true":
        return
    ctl.click()
    try:
        scope = dialog_scope(page, timeout=2)
        buttons = [b for b in _visible(scope.get_by_role("button")) if CONFIRM.search(b.inner_text() or "")
                   and not CANCEL.search(b.inner_text() or "")]
        if buttons:
            buttons[-1].click()
    except AssertionError:
        pass
    settle(page)
    assert "Missing mandatory documents" in body_text(page), "the submit was not refused with 'Missing mandatory documents'"
    status = domain.status_of(context.reqs[context.req_alias]["id"])
    assert status == "IN_PROGRESS", "the request moved to %s" % status


@then('the dialog does not let the user confirm')
def step_dialog_no_confirm(context):
    page = page_of(context)
    scope = dialog_scope(page)
    buttons = [b for b in _visible(scope.get_by_role("button")) if CONFIRM.search(b.inner_text() or "")
               and not CANCEL.search(b.inner_text() or "")]
    enabled = [b for b in buttons if b.is_enabled() and b.get_attribute("aria-disabled") != "true"]
    if enabled:
        enabled[-1].click()
        settle(page)
        time.sleep(0.5)
        assert _visible(page.get_by_role("dialog")) or _visible(page.get_by_role("alertdialog")), \
            "the dialog closed although fields were empty"


@step('the user fills the text field of the dialog with "{value:QE}"')
def step_fill_dialog_text(context, value):
    scope = dialog_scope(page_of(context))
    boxes = _visible(scope.get_by_role("textbox"))
    assert boxes, "the dialog has no text field"
    boxes[0].fill(resolve(context, value))


@then('the dialog shows a text field')
def step_dialog_textbox(context):
    scope = dialog_scope(page_of(context))
    assert _visible(scope.get_by_role("textbox")), "the dialog has no text field"


@step('the user picks "{text:Q}" in the dialog')
def step_pick_dialog(context, text):
    scope = dialog_scope(page_of(context))
    want = resolve(context, text)
    boxes = _visible(scope.get_by_role("checkbox", name=_rx(want, False)))
    if boxes:
        boxes[0].check()
        return
    find_control(scope, want, roles=("option", "row", "listitem", "button", "menuitem")).click()


@then('the label "{label:Q}" has the tooltip "{text:Q}"')
def step_tooltip(context, label, text):
    page = page_of(context)
    want = resolve(context, text)
    lab = _wait(lambda: _visible(page.locator("label").filter(has_text=_rx(resolve(context, label), False))),
                "no label %r" % label)[0]
    attrs = lab.evaluate("e => Array.from(e.querySelectorAll('*')).concat([e]).map(x => "
                         "(x.getAttribute('title') || '') + ' ' + (x.getAttribute('aria-label') || '') + ' ' + "
                         "(x.getAttribute('data-tooltip') || '')).join(' ')")
    if want in attrs:
        return
    for target in [lab] + _visible(lab.locator("*")):
        target.hover()
        time.sleep(0.4)
        if want in body_text(page):
            return
    raise AssertionError("the label %r has no tooltip %r" % (label, want))


@then('the select "{label:Q}" offers options matching "{patterns:Q}"')
def step_offers_rx(context, label, patterns):
    field = find_field(page_of(context), resolve(context, label))
    labels = field.evaluate("e => e.options ? Array.from(e.options).map(o => o.text) : []")
    for pat in [p.strip() for p in patterns.split(",") if p.strip()]:
        assert any(re.search(pat, x or "", re.I) for x in labels), "%r has no option matching %r: %s" % (label, pat, labels)


@then('the template for "{ptype:Q}" has a rule with the description "{desc:Q}"')
@eventually
def step_tpl_rule_desc(context, ptype, desc):
    rules = domain.list_rules(domain.find_template(ptype)["id"])
    want = resolve(context, desc)
    assert any(r.get("description") == want for r in rules), "rules: %s" % [r.get("description") for r in rules]


@given('the template for "{ptype:Q}" has a composite rule "{name:Q}" with a presence check child and a content check child on "{doc:Q}"')
def step_composite_mixed(context, ptype, name, doc):
    tpl = context.vars["tpl:" + ptype]
    doc_id = domain.template_doc_id(domain.get_template(tpl["id"]), resolve(context, doc))
    uri = "%s/%s-%s" % (config.VALIDATION_BASE, context.rid, name)
    kids = [domain.child_body("DOCUMENT_PRESENCE_CHECK", "%s-p-%s" % (name, context.rid), doc_id),
            domain.child_body("DOCUMENT_CONTENT_CHECK", "%s-c-%s" % (name, context.rid), doc_id, uri=uri)]
    body = domain.rule_body("COMPOSITE", "%s-%s" % (name, context.rid), None, children=kids)
    domain.create_rule(tpl["id"], body)


@given('the Security Attributes Provider no longer lists the identity attribute "{code:Q}"')
def step_sap_drop(context, code):
    from lib import stubs
    import requests
    code = resolve(context, code)
    body = requests.get(config.STUBS_URL + "/sap/identityAttributes", timeout=config.HTTP_TIMEOUT).json()
    if isinstance(body, list):
        body = [x for x in body if not (x == code or (isinstance(x, dict) and x.get("code") == code))]
    mid = stubs.add_mapping({"priority": 1, "request": {"method": "GET", "urlPathPattern": "/sap/identityAttributes.*"},
                             "response": {"status": 200, "headers": {"Content-Type": "application/json"},
                                          "jsonBody": body}})
    context.mappings.append(mid)
    domain._cache.pop("sap", None)


@then('the onboarding request "{alias:Q}" names "{user:Q}" as its applicant')
@eventually
def step_applicant_named(context, alias, user):
    req = domain.request_json(context.reqs[resolve(context, alias)]["id"])
    got = (req.get("applicant") or {}).get("username")
    assert got == resolve(context, user), "the request names %r as applicant" % got


@then('the page shows the list of onboarding requests')
def step_list_shown(context):
    page = page_of(context)
    _wait(lambda: page.get_by_role("table").count() > 0, "no list of onboarding requests is shown (%s)" % page.url)


@then('the control "{text:Q}" is missing or disabled')
def step_missing_or_disabled(context, text):
    page = page_of(context)
    settle(page)
    time.sleep(0.5)
    ctl = find_clickable(page, resolve(context, text), roles=("button", "link", "menuitem"))
    assert ctl is None or (not ctl.is_enabled()) or ctl.get_attribute("aria-disabled") == "true", \
        "the control %r can be used" % text


@step('the user confirms the dialog when one is shown')
def step_confirm_optional(context):
    page = page_of(context)
    try:
        dialog_scope(page, timeout=2)
    except AssertionError:
        return
    step_confirm(context)


@then('the dialog does not show "{text:Q}"')
def step_dialog_not(context, text):
    scope = dialog_scope(page_of(context))
    time.sleep(0.5)
    assert resolve(context, text) not in scope.inner_text(), "the dialog shows %r" % text


@step('the user tries to confirm the dialog')
def step_try_confirm(context):
    """Clicks the confirming button when it can be used; a dialog that does not let the
    user confirm is a refusal too."""
    page = page_of(context)
    scope = dialog_scope(page)
    buttons = [b for b in _visible(scope.get_by_role("button")) if CONFIRM.search(b.inner_text() or "")
               and not CANCEL.search(b.inner_text() or "")]
    enabled = [b for b in buttons if b.is_enabled() and b.get_attribute("aria-disabled") != "true"]
    if enabled:
        enabled[-1].click()
        settle(page)


@given('"{user:Q}" has {n:d} onboarding requests for "{ptype:Q}" named after the run')
def step_n_requests(context, user, n, ptype):
    """n requests of one user with unique organisation names 'Org <run id> <user> <i>'
    (D15 allows 10 per applicant); earlier requests of the user are deleted first."""
    user = resolve(context, user)
    for req in domain.own_requests(user):
        domain.delete_request_any(req["id"], user)
    for i in range(n):
        org = "Org %s %s %d" % (context.rid, user, i)
        resp = domain.expect(domain.create_request(user, ptype, org, contact="contact-%s@example.org" % context.rid), 201)
        alias = "%s-%d" % (user, i)
        context.reqs[alias] = {"id": resp.json["id"], "owner": user, "org": org}
        context.created.append((resp.json["id"], user))
