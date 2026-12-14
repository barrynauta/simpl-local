"""Shared browser helpers of the UI step modules (no steps here).

Elements are found by roles and accessible names, with the texts the criteria and decisions give
(case-insensitive, white space normalised). Where a criterion only describes a control ('a comment text
area and a submit button'), the helper looks for the role with a name that holds the criterion's key word.
"""
import datetime as dt
import json
import re

from _shared import R  # noqa: F401  (re-exported for the step modules)
from onb import config, domain, ui
from onb.http import call
from playwright.sync_api import expect

WAIT = ui.WAIT_MS
CONFIRM_RX = re.compile(r"^(?!.*\b(cancel|close|no|back|dismiss)\b).*$", re.I)
CANCEL_RX = re.compile(r"\b(cancel|close|no|back|dismiss)\b", re.I)


def pg(context):
    page = getattr(context, "page", None)
    if page is None:
        page = ui.new_session(context)
    return page


def body(context):
    return pg(context).locator("body")


def main(context):
    page = pg(context)
    m = page.get_by_role("main")
    return m.first if m.count() else page.locator("body")


def visible(loc):
    return loc.filter(visible=True)


def button(scope, name, exact=True):
    return visible(scope.get_by_role("button", name=ui.rx(name, whole=exact)))


def button_or_link(scope, name_rx):
    return visible(scope.get_by_role("button", name=name_rx).or_(scope.get_by_role("link", name=name_rx)))


def text_in(scope, text):
    return visible(scope.get_by_text(ui.rx(text)))


def dialog(context):
    page = pg(context)
    return visible(page.get_by_role("dialog").or_(page.get_by_role("alertdialog"))).last


def wait_dialog(context):
    d = dialog(context)
    expect(d).to_be_visible()
    return d


def dialog_confirm_button(d):
    buttons = visible(d.get_by_role("button"))
    names = [norm(b) for b in buttons.all_inner_texts()]
    idx = [i for i, n in enumerate(names) if n and not CANCEL_RX.search(n)]
    assert idx, f"the dialog has no confirm button, buttons: {names}"
    return buttons.nth(idx[-1])


def dialog_cancel_button(d):
    buttons = visible(d.get_by_role("button"))
    names = [norm(b) for b in buttons.all_inner_texts()]
    aria = [buttons.nth(i).get_attribute("aria-label") or "" for i in range(buttons.count())]
    idx = [i for i in range(len(names)) if CANCEL_RX.search(names[i] or aria[i])]
    assert idx, f"the dialog has no cancel button, buttons: {names}"
    return buttons.nth(idx[0])


def norm(text):
    return ui.norm(text)


def field(scope, label_rx):
    """A form control by its label (input, select, text area, combobox, spin button)."""
    loc = scope.get_by_label(label_rx).and_(scope.locator("input, select, textarea"))
    for role in ("textbox", "combobox", "spinbutton", "checkbox", "switch", "listbox"):
        loc = loc.or_(scope.get_by_role(role, name=label_rx))
    return visible(loc)


def wait_text(scope, pattern, message=None):
    """Wait until the scope's text matches the pattern (regex or plain text)."""
    if isinstance(pattern, str):
        pattern = ui.rx(pattern)
    expect(scope, message or f"text {pattern.pattern!r}").to_contain_text(pattern)


def wait_no_text(scope, pattern):
    if isinstance(pattern, str):
        pattern = ui.rx(pattern)
    expect(scope).not_to_contain_text(pattern)


def goto(context, full_url):
    page = pg(context)
    page.goto(full_url)
    ui.settle(page)
    return page


# ---------------------------------------------------------------- Keycloak login (upstream Keycloak texts)

def on_keycloak(page):
    return bool(re.search(r"/realms/[^/]+/(protocol/openid-connect/auth|login-actions)", page.url))


def wait_keycloak(context):
    page = pg(context)
    ui.wait_until(lambda: on_keycloak(page), message=f"the Keycloak login page is not shown, url {page.url}")
    expect(_kc_password(page)).to_be_visible()


def _kc_password(page):
    return page.get_by_role("textbox", name=re.compile(r"^\s*password\s*\*?\s*$", re.I)).first


def keycloak_login(context, user, password=None):
    page = pg(context)
    wait_keycloak(context)
    page.get_by_role("textbox", name=re.compile(r"username", re.I)).first.fill(user)
    _kc_password(page).fill(password or user + config.PASSWORD_SUFFIX)
    page.get_by_role("button", name=re.compile(r"sign in|log in", re.I)).first.click()
    ui.settle(page)


def wait_in_app(context):
    page = pg(context)
    b = ui.base(context)
    ui.wait_until(lambda: page.url.startswith(b) and not on_keycloak(page),
                  message=f"not back in the onboarding UI after login, url {page.url}")
    ui.settle(page)


def login(context, user, via="list"):
    """Log in a test user through the Keycloak page, from the user's area of the UI."""
    user = R(context, user)
    page = pg(context) if getattr(context, "page", None) else ui.new_session(context)
    route = "applicant_list" if config.is_applicant(user) else "admin_list"
    goto(context, ui.url(context, route))
    keycloak_login(context, user)
    wait_in_app(context)
    context.ui_user = user
    return page


def user_is_applicant(context):
    return config.is_applicant(context.ui_user or "applicant1")


# ---------------------------------------------------------------- pages of a request

def request_id(context, name):
    return context.saved[R(context, name)]["id"]


def open_request(context, name, admin=None):
    if admin is None:
        admin = not user_is_applicant(context)
    route = "admin_detail" if admin else "applicant_detail"
    goto(context, ui.url(context, route, id=request_id(context, name)))
    wait_text(main(context), ui.rx(context.saved[R(context, name)]["organization"]))


def open_tab_if_any(context, name):
    """Click a tab with this name when the page has one; the build may show the section without tabs."""
    page = pg(context)
    tab = visible(page.get_by_role("tab", name=ui.rx(name, whole=True)))
    if tab.count():
        tab.first.click()
        ui.settle(page, 300)
        return True
    return False


def open_tab(context, name):
    page = pg(context)
    tab = visible(page.get_by_role("tab", name=ui.rx(name, whole=True)))
    expect(tab.first, f"tab {name}").to_be_visible()
    tab.first.click()
    ui.settle(page, 300)


def section(context, title_rx):
    """A region, tab panel or group whose name holds the title; the main area when there is none."""
    page = pg(context)
    for role in ("region", "tabpanel", "group", "form"):
        loc = visible(page.get_by_role(role, name=title_rx))
        if loc.count():
            return loc.last
    return main(context)


def doc_block(context, name, scope=None):
    """The element of one document in a document list: an article, list item, row or group with that name."""
    scope = scope or pg(context)
    name_rx = ui.rx(name)
    for role in ("article", "listitem", "row", "group", "region"):
        loc = visible(scope.get_by_role(role, name=name_rx))
        if loc.count():
            return loc.first
    for role in ("article", "listitem", "row"):
        loc = visible(scope.get_by_role(role).filter(has_text=name_rx))
        if loc.count():
            return loc.first
    return None


def wait_doc_block(context, name, scope=None):
    return ui.wait_until(lambda: doc_block(context, name, scope), message=f"no document '{name}' on the page")


def upload_controls(scope):
    """File inputs and upload buttons of a scope."""
    files = scope.locator("input[type=file]")
    buttons = visible(scope.get_by_role("button", name=re.compile(r"upload|browse|choose file|select file", re.I)))
    return files, buttons


def has_enabled_upload(scope):
    files, buttons = upload_controls(scope)
    for i in range(buttons.count()):
        if buttons.nth(i).is_enabled():
            return True
    for i in range(files.count()):
        if files.nth(i).is_enabled() and buttons.count() == 0:
            return True
    return False


def comment_box(context):
    return visible(pg(context).get_by_role("textbox", name=re.compile(r"comment", re.I)))


def comment_submit(context):
    sec = section(context, re.compile(r"comment", re.I))
    return visible(sec.get_by_role("button", name=re.compile(r"comment|submit|send|post|add", re.I))).first


# ---------------------------------------------------------------- dates as the UI may show them

def local_dt(iso):
    t = dt.datetime.fromisoformat(iso.replace("Z", "+00:00"))
    return t.astimezone()


def date_forms(d):
    months = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"]
    long = ["January", "February", "March", "April", "May", "June", "July", "August", "September",
            "October", "November", "December"]
    m = d.month
    return [f"{d.year}-{m:02d}-{d.day:02d}", f"{d.day:02d}/{m:02d}/{d.year}", f"{d.day}/{m}/{d.year}",
            f"{m:02d}/{d.day:02d}/{d.year}", f"{d.day:02d}.{m:02d}.{d.year}", f"{d.day:02d}-{m:02d}-{d.year}",
            f"{d.day} {months[m-1]} {d.year}", f"{d.day:02d} {months[m-1]} {d.year}", f"{months[m-1]} {d.day}, {d.year}",
            f"{d.day} {long[m-1]} {d.year}", f"{long[m-1]} {d.day}, {d.year}"]


def shows_date(text, iso, slack_days=0):
    d = local_dt(iso)
    days = [d + dt.timedelta(days=k) for k in range(-slack_days, slack_days + 1)]
    return any(f in text for day in days for f in date_forms(day))


DATE_RX = re.compile(r"\d{4}-\d{2}-\d{2}|\d{1,2}[/.-]\d{1,2}[/.-]\d{2,4}|\d{1,2} [A-Z][a-z]{2,8} \d{4}|[A-Z][a-z]{2,8} \d{1,2}, \d{4}")
TIME_RX = re.compile(r"\d{1,2}:\d{2}")


def parse_shown_date(text):
    text = norm(text)
    for fmt in ("%Y-%m-%d %H:%M:%S", "%Y-%m-%d %H:%M", "%Y-%m-%d", "%d/%m/%Y %H:%M:%S", "%d/%m/%Y %H:%M",
                "%d/%m/%Y", "%d.%m.%Y %H:%M", "%d %b %Y %H:%M", "%d %b %Y", "%b %d, %Y, %I:%M %p", "%b %d, %Y"):
        try:
            return dt.datetime.strptime(text, fmt)
        except ValueError:
            continue
    m = DATE_RX.search(text)
    if m and m.group(0) != text:
        return parse_shown_date(m.group(0) + (" " + TIME_RX.search(text).group(0) if TIME_RX.search(text) else ""))
    raise AssertionError(f"not a date: {text!r}")


# ---------------------------------------------------------------- API reads for checks

def read_req(context, name, user="notary1"):
    return domain.read_request(context, R(context, name), user)


def template_of(context, ptype):
    tpl = domain.get_template_by_type(context, R(context, ptype))
    assert tpl, f"no template for {ptype}"
    return call("manager1", "GET", f"/v1/onboardingProcedureTemplates/{tpl['id']}").json


def rules_of(tpl_id):
    resp = call("manager1", "GET", f"/v1/onboardingProcedureTemplates/{tpl_id}/validationRules")
    data = resp.json
    if isinstance(data, dict):
        data = data.get("content") or data.get("items") or data.get("rules") or []
    return data or []


def flat_rules(rules):
    out = []
    for r in rules or []:
        out.append(r)
        out.extend(flat_rules(r.get("children") or r.get("rules") or []))
    return out


def ui_calls(context, method, path):
    path = R(context, path)
    out = []
    for c in context.ui_calls:
        u = c["url"].split("?")[0]
        if c["method"] == method and u.endswith(path):
            out.append(c)
    return out


def as_json(text):
    try:
        return json.loads(text or "null")
    except ValueError:
        return None


def create_button(context):
    return button_or_link(main(context), re.compile(r"(create|new).*request|request.*(create|new)", re.I))


def click_create(context):
    b = create_button(context)
    expect(b.first).to_be_visible()
    b.first.click()
    ui.settle(pg(context))


# A criterion that says only 'the button to save changes' (SIMPL-18234) is met by a button 'Save'.
BUTTON_ALIASES = {"save changes": re.compile(r"^\s*save(\s+changes)?\s*$", re.I)}


def find_button(context, name):
    page = pg(context)
    b = button(page, name)
    alias = BUTTON_ALIASES.get(name.lower())
    if alias is not None and not b.count():
        b = visible(page.get_by_role("button", name=alias))
    return b


def fill_unnamed_required(context):
    """Before saving a procedure: a required 'Description' that the scenario does not name gets a value
    (the build asks for it; the criteria do not mention it, see COVERAGE.md)."""
    page = pg(context)
    d = visible(page.get_by_role("textbox", name=re.compile(r"^\s*description\s*\*?\s*$", re.I)))
    for i in range(d.count()):
        if not d.nth(i).input_value():
            d.nth(i).fill(f"Procedure {context.rid}")


def click_button(context, name):
    page = pg(context)
    if name.lower().startswith("save"):
        fill_unnamed_required(context)
    b = find_button(context, R(context, name))
    expect(b.first, f"button {name}").to_be_visible()
    expect(b.first, f"button {name}").to_be_enabled()
    b.first.click()
    ui.settle(page)
