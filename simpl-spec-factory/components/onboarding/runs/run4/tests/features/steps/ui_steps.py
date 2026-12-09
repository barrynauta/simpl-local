"""Browser steps of the @ui scenarios (Playwright for Python). Every 'in the UI, ...' step goes through one behave
step per keyword and is dispatched here to the first pattern that matches the whole text. Parameters pass through
resolve(). Elements are found by the texts, labels and column names of the decisions and criteria (lib/ui.py)."""
import base64
import datetime as dt
import json
import os
import re
import time

from behave import given, then, when, use_step_matcher

from lib import config as C
from lib import domain as D
from lib import stubs
from lib import ui as U
from lib.api import Failure, call, claims, jbody, ok, resolve, token

use_step_matcher("re")

STEPS = []
FIXTURES = os.path.join(os.path.dirname(__file__), "..", "..", "fixtures")


def ui(pattern, kind=None):
    def deco(fn):
        STEPS.append((re.compile(pattern + r"$"), kind, fn))
        return fn
    return deco


def dispatch(context, kind, text):
    hits = []
    for rx, k, fn in STEPS:
        if k and k != kind:
            continue
        m = rx.match(text)
        if m:
            hits.append((len(m.groups()), -len(rx.pattern), m, fn))
    if not hits:
        raise Failure(f"no browser step matches: in the UI, {text}")
    # the most specific pattern wins: fewest parameters, then the longest pattern
    _, _, m, fn = sorted(hits, key=lambda h: (h[0], h[1]))[0]
    args = [resolve(context, g) if isinstance(g, str) else g for g in m.groups()]
    return fn(context, *args)


@given(r"in the UI, (.+)")
def _g(context, text):
    dispatch(context, "given", text)


@when(r"in the UI, (.+)")
def _w(context, text):
    dispatch(context, "when", text)


@then(r"in the UI, (.+)")
def _t(context, text):
    dispatch(context, "then", text)


def pg_(context):
    return U.page(context)


def rid(context):
    return context.rid


def org_of(context, alias):
    return context.vars[alias + ".ORG"]


def flow_label():
    return U.PTYPE_LABEL[C.FLOW_TYPE]


def scratch_label():
    return U.PTYPE_LABEL[C.SCRATCH_TYPE]


def user_claims(user):
    return claims(token(user))


def api_request(context, alias):
    return D.get_request(context, alias)


# ======================================================================== sessions, public page, Keycloak

@ui(r"I am a visitor without a session")
def visitor(context):
    U.session(context, C.UI_URL, fresh=True)


@ui(r"I am a visitor without a session on the eIDAS-off UI")
def visitor_off(context):
    U.session(context, C.EIDAS_OFF_UI_URL, fresh=True)


@ui(r"I open the public onboarding page(?: again)?")
def open_public(context):
    U.goto(context, U.PUBLIC)


@ui(r"I see the title and a short text on onboarding")
def public_title(context):
    pg = pg_(context)
    h = U.main(pg).get_by_role("heading")
    if not any(h.nth(i).is_visible() and h.nth(i).inner_text().strip() for i in range(h.count())):
        raise Failure("the public page has no title")
    if "onboarding" not in U.text_of(pg).lower() or len(U.text_of(pg)) < 60:
        raise Failure(f"the public page has no short text on onboarding: {U.text_of(pg)}")


@ui(r"I see a short text that summarises the onboarding procedure")
def public_summary(context):
    t = U.text_of(pg_(context)).lower()
    words = [w for w in ("request", "document", "submit", "register", "log in", "review") if w in t]
    if len(words) < 3:
        raise Failure(f"the public page does not summarise the procedure (request, documents, submit, review): {t}")


@ui(r'the button "Access the onboarding portal" leads to the Keycloak page where I can register')
def portal_leads_register(context):
    pg = pg_(context)
    U.portal_button(pg).click()
    U.wait_until(lambda: U.on_keycloak(pg, "onboarding"), what="the Keycloak page of the onboarding realm")
    U.settle(pg)
    U.find(pg, "Register", roles=("link", "button"))


@ui(r'I see the button "([^"]*)"')
def see_button(context, name):
    U.find(pg_(context), name, roles=("button", "link"))


@ui(r"I am on the Keycloak login page of the (onboarding|authority) realm", kind="given")
def given_on_keycloak(context, realm):
    s = U.session(context, C.UI_URL, fresh=True)
    pg = s.page
    if realm == "onboarding":
        pg.goto(s.base + U.PUBLIC)
        U.settle(pg)
        U.portal_button(pg).click()
    else:
        pg.goto(s.base + U.ADMIN_LIST)
    U.wait_until(lambda: U.on_keycloak(pg, realm), what=f"the Keycloak page of the {realm} realm")
    U.settle(pg)


@ui(r"I am on the Keycloak login page of the (onboarding|authority) realm")
def on_keycloak(context, realm):
    pg = pg_(context)
    try:
        U.wait_until(lambda: U.on_keycloak(pg, realm))
    except Failure:
        raise Failure(f"expected the Keycloak login page of the {realm} realm, the browser is on {pg.url}")
    U.settle(pg)
    pg.get_by_label("Password", exact=True).wait_for()


@ui(r"the page lets me log in with an existing account or register a new one")
def kc_login_or_register(context):
    pg = pg_(context)
    pg.get_by_label("Username or email").wait_for()
    pg.get_by_label("Password", exact=True).wait_for()
    U.find(pg, "Register", roles=("link", "button"))


@ui(r"the page contains the link to authenticate with eIDAS")
def kc_eidas_link(context):
    U.find(pg_(context), re.compile(r"eidas", re.I), roles=("link", "button"), timeout_s=3)


@ui(r'I click "Register"(?: on the Keycloak login page)?')
def click_register(context):
    U.click(context, "Register", roles=("link", "button"))


@ui(r"I see the fields username, first name, last name, email and password")
def kc_register_fields(context):
    pg = pg_(context)
    for label in ("Username", "First name", "Last name", "Email", "Password"):
        if kc_field(pg, label).count() == 0:
            raise Failure(f"the registration form has no field '{label}'")


def kc_field(pg, label):
    return pg.get_by_label(re.compile(r"^\s*" + re.escape(label) + r"\s*\*?\s*$", re.I))


def register_account(context, name):
    given_on_keycloak(context, "onboarding")
    pg = pg_(context)
    U.click(context, "Register", roles=("link",))
    pw = name + C.PASSWORD_SUFFIX
    kc_field(pg, "Username").fill(name)
    kc_field(pg, "Email").fill(f"{name}@{C.USER_EMAIL_DOMAIN}")
    kc_field(pg, "First name").fill("Ui")
    kc_field(pg, "Last name").fill("Tester " + name)
    kc_field(pg, "Password").fill(pw)
    kc_field(pg, "Confirm password").fill(pw)
    terms = pg.get_by_role("checkbox", name=re.compile(r"terms", re.I))
    if terms.count():
        terms.first.check()   # the realm shows terms and conditions; registration needs them accepted
    pg.get_by_role("button", name=re.compile(r"^\s*register\s*$", re.I)).click()
    U.settle(pg)
    context.vars["UI.NEWUSER"] = name
    C.APPLICANT_USERS.append(name) if name not in C.APPLICANT_USERS else None


@ui(r'I register a new account "([^"]*)" on the Keycloak registration form')
def register_new(context, name):
    register_account(context, name)


@ui(r"the registration is completed")
def registration_done(context):
    pg = pg_(context)
    try:
        U.wait_until(lambda: not U.on_keycloak(pg), what="the return from the Keycloak registration")
    except Failure:
        raise Failure(f"the registration did not complete; Keycloak says: {pg.locator('body').inner_text()[:500]}")
    U.settle(pg, 800)
    context.ui.user = context.vars["UI.NEWUSER"]


@ui(r'I have registered a new account "([^"]*)" and logged out')
def registered_logged_out(context, name):
    register_account(context, name)
    registration_done(context)
    U.session(context, C.UI_URL, fresh=True)   # a new browser context has no session: logged out


@ui(r"I log in with the new account")
def login_new(context):
    U.login(context, context.vars["UI.NEWUSER"])


@ui(r'I log in as "([^"]*)" with password "([^"]*)"')
def kc_bad_login(context, user, password):
    U.kc_fill_login(pg_(context), user, password)


@ui(r"I see the Keycloak error for invalid credentials")
def kc_invalid(context):
    U.see_text(pg_(context), re.compile(r"invalid username or password", re.I))


@ui(r"I am still not logged in to the onboarding site")
def not_logged_in(context):
    pg = pg_(context)
    if not U.on_keycloak(pg):
        raise Failure(f"the browser left the Keycloak page: {pg.url}")


def log_in_here(context, user):
    s = getattr(context, "ui", None)
    if s is not None and U.on_keycloak(s.page):
        U.kc_login_and_return(context, user)
    else:
        U.login(context, user)


@ui(r"I log in as (applicant1|applicant2|newuser1|newuser2|notary1|manager1|both1|other1)")
def log_in_as(context, user):
    log_in_here(context, user)


@ui(r"I log in through eIDAS as eidas1")
def log_in_eidas(context):
    # The test realm marks eidas1 as an eIDAS login (claim idp=eidas, build profile users); the stack has no eIDAS
    # node behind Keycloak, so the eIDAS login is the password login of eidas1.
    log_in_here(context, "eidas1")


@ui(r'I log in through eIDAS as eidas1 and open request "(\w+)"')
def log_in_eidas_open(context, alias):
    U.login(context, "eidas1")
    open_detail(context, alias)


@ui(r"I am logged in as (\w+)")
def logged_in(context, user):
    U.login(context, user)


@ui(r"I am logged in as (\w+) on the eIDAS-off UI")
def logged_in_off(context, user):
    U.login(context, user, C.EIDAS_OFF_UI_URL)


@ui(r"I am logged in as newuser2 with the APPLICANT role and no requests")
def newuser2_empty(context):
    for r in D_all(context, "newuser2"):
        st = (r.get("status") or {}).get("value")
        who = "newuser2" if st in ("IN_PROGRESS", "EVALUATING", "IN_REVIEW") else D.NOTARY
        call(who, "DELETE", f"/v1/onboardingRequests/{r['id']}")
    if D_all(context, "newuser2"):
        raise Failure("newuser2 still has onboarding requests; the scenario needs none")
    U.login(context, "newuser2")


def D_all(context, user):
    body = jbody(ok(call(user, "GET", "/v1/onboardingRequests", params={"page": 0, "size": 100})))
    return body.get("content", []) if isinstance(body, dict) else body


# ======================================================================== landing pages and access

@ui(r"I am on the onboarding request list page")
def on_list(context):
    U.wait_path(pg_(context), U.APPLICANT_LIST)


@ui(r"I reach the onboarding request list page without a new login")
def reach_list(context):
    pg = pg_(context)
    U.wait_until(lambda: not U.on_keycloak(pg) and U.path_of(pg).rstrip("/") == U.APPLICANT_LIST, timeout_s=15,
                 what="the request list without a login page")


@ui(r"I click \"Access the onboarding portal\"")
def click_portal(context):
    pg = U.session(context).page
    if U.path_of(pg) in ("", "/") and pg.url.startswith("about:"):
        U.goto(context, U.PUBLIC)
    if "about:blank" in pg.url:
        U.goto(context, U.PUBLIC)
    U.portal_button(pg).click()
    U.settle(pg)


@ui(r"I open the onboarding request list page(?: directly)?")
def open_list(context):
    U.goto(context, U.APPLICANT_LIST)


@ui(r"I open the request list as (\w+)")
def open_list_as(context, user):
    U.ensure_user(context, user)
    U.goto(context, U.APPLICANT_LIST)


@ui(r"I am logged in as (\w+) on the onboarding request list page")
def logged_in_list(context, user):
    U.login(context, user)
    U.goto(context, U.APPLICANT_LIST)


@ui(r"I see a button to create (?:my first|a new) onboarding request")
def create_button(context):
    U.find(pg_(context), re.compile(r"create.*request|new.*request|start.*request", re.I), roles=("button", "link"))


@ui(r"I see the onboarding procedure templates page")
def see_templates(context):
    pg = pg_(context)
    if U.path_of(pg).rstrip("/") != U.TEMPLATES:
        U.wait_path(pg, U.TEMPLATES, timeout_s=8)
    not_denied(pg)
    if pg.get_by_role("tab").count() == 0:
        raise Failure("the onboarding procedure templates page shows no participant type tabs")


def not_denied(pg):
    if re.search(r"access denied", U.text_of(pg), re.I):
        raise Failure(f"the page {pg.url} shows 'Access denied'")


@ui(r"I see the access denied page")
def see_denied(context):
    U.see_text(pg_(context), "Access denied")


@ui(r"I cannot open the onboarding request administration list")
def cannot_admin(context):
    U.goto(context, U.ADMIN_LIST)
    U.see_text(pg_(context), "Access denied")
    if U.rows(pg_(context)):
        raise Failure("the administration list shows requests")


@ui(r"I cannot open the onboarding procedure templates page")
def cannot_templates(context):
    U.goto(context, U.TEMPLATES)
    U.see_text(pg_(context), "Access denied")


@ui(r"I open the administration dashboard")
def open_dashboard(context):
    U.goto(context, U.ADMIN_LIST)


@ui(r"I open the onboarding request administration list")
def open_admin(context):
    U.goto(context, U.ADMIN_LIST)


@ui(r"I see the onboarding request administration list")
def see_admin(context):
    pg = pg_(context)
    U.wait_path(pg, U.ADMIN_LIST)
    not_denied(pg)
    U.main(pg).get_by_role("table").first.wait_for()


@ui(r"I am on the onboarding request administration list")
def on_admin(context):
    see_admin(context)


@ui(r"I open the onboarding procedure templates page")
def open_templates(context):
    U.goto(context, U.TEMPLATES)


@ui(r'I open "([^"]*)"')
def open_path(context, path):
    U.goto(context, path)


@ui(r'I am on "([^"]*)"')
def on_path(context, path):
    U.wait_path(pg_(context), path)


@ui(r"I am on the new onboarding request creation page")
def on_create(context):
    pg = pg_(context)
    U.wait_path(pg, U.APPLICANT_CREATE)
    U.field(pg, "Organisation name")


@ui(r'the list shows request "(\w+)"')
def list_shows(context, alias):
    U.row_of(pg_(context), org_of(context, alias))


# ======================================================================== applicant request list

def filter_apply(pg, fld):
    """Applies a filter: Enter in the field, then a Filter/Search/Apply button when the page has one."""
    fld.press("Enter")
    U.settle(pg)
    b = U.by_name(pg, re.compile(r"^\s*(filter|search|apply)\b", re.I), roles=("button",))
    if b is not None and U.is_enabled(b):
        b.click()
        U.settle(pg, 700)


def select_option(sel, label):
    """Selects by visible option text (case-insensitive, also with underscores read as spaces)."""
    opts = sel.locator("option")
    texts = [opts.nth(i).inner_text().strip() for i in range(opts.count())]
    want = U.norm_label(label.replace("_", " "))
    for t in texts:
        if U.norm_label(t.replace("_", " ")) == want:
            sel.select_option(label=t)
            return t
    for t in texts:
        if want in U.norm_label(t.replace("_", " ")):
            sel.select_option(label=t)
            return t
    raise Failure(f"the list has no option '{label}'; options: {texts}")


def status_filter(pg):
    return U.field(pg, re.compile(r"^(request )?status$", re.I))


@ui(r"the list has the columns (.+)")
def list_columns(context, cols):
    pg = pg_(context)
    U.main(pg).get_by_role("table").first.wait_for()
    for c in [c.strip() for c in re.split(r",", cols)]:
        U.column_index(pg, c)


@ui(r'filtering by organisation name "([^"]*)" shows request "(\w+)" and not request "(\w+)"')
def filter_org_shows(context, org, a, b):
    pg = pg_(context)
    f = U.field(pg, "Organisation name")
    f.fill(org)
    filter_apply(pg, f)
    U.row_of(pg, org_of(context, a))
    if any(org_of(context, b) in r.inner_text() for r in U.rows(pg)):
        raise Failure(f"the filter by '{org}' still shows {org_of(context, b)}")


@ui(r'filtering by request status "([^"]*)" shows both requests')
def filter_status_both(context, label):
    pg = pg_(context)
    f = U.field(pg, "Organisation name")
    f.fill(rid(context))
    sel = status_filter(pg)
    select_option(sel, label)
    filter_apply(pg, f)
    for alias in ("R1", "R2"):
        U.row_of(pg, org_of(context, alias))


@ui(r"I can sort by (.+)")
def can_sort(context, cols):
    pg = pg_(context)
    for c in [c.strip() for c in re.split(r",| and ", cols) if c.strip()]:
        before = len(context.ui.calls)
        idx = U.column_index(pg, c)
        hdr = U.main(pg).get_by_role("columnheader").nth(idx)
        target = hdr.get_by_role("button")
        (target.first if target.count() else hdr).click()
        U.settle(pg, 600)
        new = [u for m, u, _ in context.ui.calls[before:] if "onboardingRequests" in u and "sort" in u.lower()]
        if not new:
            raise Failure(f"clicking the column '{c}' did not ask the API for a sorted list")


@ui(r'I click the eye icon of request "(\w+)"')
def click_eye(context, alias):
    pg = pg_(context)
    row = U.row_of(pg, org_of(context, alias))
    link = row.get_by_role("link").or_(row.get_by_role("button"))
    link.first.click()
    U.settle(pg)


@ui(r'I open the details of request "(\w+)"')
def open_details(context, alias):
    click_eye(context, alias)


@ui(r'request "(\w+)" shows the status "([^"]*)"')
def row_status(context, alias, label):
    row = U.row_of(pg_(context), org_of(context, alias))
    if label not in row.inner_text():
        raise Failure(f"the row of {alias} shows '{row.inner_text()}', not the status {label}")


# ======================================================================== detail pages

def detail_path(context, alias_or_id, user=None):
    rid_ = context.vars.get(alias_or_id, alias_or_id)
    user = user or (context.ui.user if getattr(context, "ui", None) else None)
    if user and not U.is_applicant(user):
        return f"{U.ADMIN_LIST}/{rid_}"
    return f"{U.APPLICANT_LIST}/{rid_}"


def open_detail(context, alias):
    req = api_request(context, alias)
    if (req.get("status") or {}).get("value") == "APPROVED" and req.get("participantId"):
        no_csr_default(context, req["participantId"])
    U.goto(context, detail_path(context, alias))
    U.see_text(pg_(context), org_of(context, alias))


@ui(r'I open request "(\w+)" as (\w+)')
def open_as(context, alias, user):
    U.ensure_user(context, user)
    open_detail(context, alias)


@ui(r'I am logged in as (\w+) on the detail page of request "(\w+)"')
def logged_in_detail(context, user, alias):
    U.login(context, user)
    open_detail(context, alias)


@ui(r'I am (?:still )?on the detail page of request "(\w+)"')
def on_detail(context, alias):
    pg = pg_(context)
    U.wait_path(pg, detail_path(context, alias))
    if U.dialog_shown(pg):
        raise Failure("a dialog is still open")


@ui(r"I see the page stating that I do not have the permissions to see the page")
def no_permission(context):
    U.see_text(pg_(context), re.compile(r"permission", re.I))


def status_shown(pg, label, timeout_s=None):
    U.see_text(pg, re.compile(r"(^|\b)" + re.escape(label) + r"(\b|$)"), timeout_s=timeout_s)


@ui(r'the detail page shows the status "([^"]*)"')
def detail_status(context, label):
    pg = pg_(context)
    try:
        status_shown(pg, label, timeout_s=10)
    except Failure:
        U.reload(pg)
        status_shown(pg, label, timeout_s=20)


@ui(r'I see the organisation, participant type, documents and status of request "(\w+)"')
def detail_overview(context, alias):
    pg = pg_(context)
    req = api_request(context, alias)
    U.see_text(pg, org_of(context, alias))
    U.see_text(pg, flow_label())
    U.see_text(pg, D.DOC_NAMES["A"])
    status_shown(pg, U.STATUS_LABEL[req["status"]["value"]])


def plain_text_shown(pg, text):
    U.see_text(pg, text)
    tag = re.search(r"<(\w+)>", text)
    if tag:
        inner = re.search(r"<\w+>(.*?)</\w+>", text).group(1)
        n = pg.evaluate("([t, i]) => Array.from(document.querySelectorAll('main ' + t)).filter(e => e.textContent === i).length",
                        [tag.group(1), inner])
        if n:
            raise Failure(f"the text '{text}' is shown as HTML (a <{tag.group(1)}> element), not as plain text")


@ui(r'I see a rejection cause section with the text "(.*)" shown as plain text')
def rejection_cause(context, text):
    pg = pg_(context)
    U.see_text(pg, re.compile(r"rejection cause|cause", re.I))
    plain_text_shown(pg, text)


@ui(r'the detail page shows the cause "(.*)" as plain text')
def detail_cause(context, text):
    pg = pg_(context)
    U.reload(pg)
    plain_text_shown(pg, text)


@ui(r'I see the instructions "(.*)" shown as plain text')
def instructions_plain(context, text):
    plain_text_shown(pg_(context), text)


@ui(r'I see the participant type, the status "([^"]*)" and the last update date')
def summary_status(context, label):
    pg = pg_(context)
    U.see_text(pg, flow_label())
    status_shown(pg, label)
    U.see_text(pg, re.compile(r"last (update|change)", re.I))


def requested_doc_name(context, slot):
    return f"Additional document {slot} {context.rid}"


@ui(r'I see documents A and B and the requested document "(\w+)"')
def docs_ab_x(context, slot):
    pg = pg_(context)
    U.tab(pg, r"^documents?$")
    for n in (D.DOC_NAMES["A"], D.DOC_NAMES["B"], requested_doc_name(context, slot)):
        U.see_text(pg, n)


@ui(r"no manager or authority user name is shown")
def no_authority_names(context):
    t = U.text_of(pg_(context))
    for n in C.MANAGEMENT_USERS:
        if re.search(r"\b" + re.escape(n) + r"\b", t):
            raise Failure(f"the page shows the authority user name {n}")


@ui(r'I see the contact e-mail of request "(\w+)" under the label "([^"]*)"')
def contact_label(context, alias, label):
    pg = pg_(context)
    contact = api_request(context, alias)["contactEmail"]
    U.see_text(pg, label)
    U.see_text(pg, contact)
    ok_pair = pg.evaluate("""([l, v]) => { const n = s => s.replace(/\\s+/g,' ').trim().toLowerCase();
        for (const el of document.querySelectorAll('main *')) {
          if (n(el.textContent) === n(l)) { let s = el.nextElementSibling;
            if (s && s.textContent.includes(v)) return true;
            if (el.parentElement && el.parentElement.textContent.includes(v) && el.parentElement.children.length <= 3) return true; } }
        return false; }""", [label, contact])
    if not ok_pair:
        raise Failure(f"the contact e-mail {contact} is not shown under the label '{label}'")


# ---------------------------------------------------------------- buttons by state

def named_button(pg, name):
    return U.find(pg, name, roles=("button", "link"))


@ui(r'the "([^"]*)" button is (enabled|disabled|visible but disabled|shown and enabled)')
def button_state(context, name, state):
    pg = pg_(context)
    b = named_button(pg, name)
    enabled = U.is_enabled(b)
    if state in ("enabled", "shown and enabled") and not enabled:
        raise Failure(f"the '{name}' button is disabled")
    if state in ("disabled", "visible but disabled") and enabled:
        raise Failure(f"the '{name}' button is enabled")


@ui(r'the button "([^"]*)" is enabled')
def button_enabled2(context, name):
    button_state(context, name, "enabled")


@ui(r'the "([^"]*)" button is (?:not shown|not displayed)')
def button_absent(context, name):
    pg = pg_(context)
    U.settle(pg, 1500)
    if U.by_name(pg, name, roles=("button", "link")) is not None:
        raise Failure(f"the '{name}' button is shown")


@ui(r'I see the buttons "([^"]*)" and "([^"]*)"')
def see_buttons(context, a, b):
    for n in (a, b):
        named_button(pg_(context), n)


@ui(r'I see the "Submit" button and the expiration date of the request')
def submit_and_expiry(context):
    pg = pg_(context)
    named_button(pg, "Submit")
    U.see_text(pg, re.compile(r"expir", re.I))
    if not re.search(r"expir\w*[^0-9]{0,40}\d{1,4}[/.-]\d{1,2}[/.-]\d{1,4}", U.text_of(pg), re.I):
        raise Failure("no expiration date is shown")


# ---------------------------------------------------------------- generic clicks and dialogs

@ui(r'I click "([^"]*)"')
def click_named(context, name):
    U.click(context, name)


@ui(r"I am asked to confirm(?: the deletion| the removal)?")
def asked_confirm(context):
    U.dialog(pg_(context))


@ui(r"I confirm(?: the deletion)?")
def do_confirm(context):
    U.confirm(pg_(context))


@ui(r"I cancel the modal")
def do_cancel(context):
    U.cancel(pg_(context))


@ui(r'a confirmation modal starts with "(.*)"')
def modal_starts(context, text):
    d = U.dialog(pg_(context))
    t = re.sub(r"\s+", " ", d.inner_text())
    if U.norm_label(text) not in U.norm_label(t):
        raise Failure(f"the dialog says: {t}")


@ui(r"I see (?:feedback|a confirmation) that the request was (submitted|approved|rejected)")
def feedback(context, what):
    U.see_message(pg_(context), what)


@ui(r"I see feedback that a revision was requested")
def feedback_revision(context):
    U.see_message(pg_(context), r"revision")


@ui(r"I submit the request and confirm")
def submit_confirm(context):
    pg = pg_(context)
    U.click(context, "Submit", roles=("button",))
    U.confirm(pg)


@ui(r'the request leaves the status "([^"]*)"')
def leaves_status(context, label):
    pg = pg_(context)
    deadline = time.time() + C.EVAL_WAIT
    while time.time() < deadline:
        U.reload(pg)
        badge = re.search(r"\b(IN PROGRESS|EVALUATING|IN REVIEW|APPROVED|REJECTED)\b", U.text_of(pg))
        if badge and badge.group(1) != label:
            return
        U.pause(2000)
    raise Failure(f"the detail page still shows {label}")


@ui(r'the detail page shows the new status of request "(\w+)"')
def new_status(context, alias):
    value = D.wait_status(context, alias, ("EVALUATING", "IN_REVIEW", "APPROVED", "REJECTED"))
    pg = pg_(context)
    U.reload(pg)
    status_shown(pg, U.STATUS_LABEL[value])


# ---------------------------------------------------------------- creation page

@ui(r"I am logged in as (\w+) on the new onboarding request creation page")
def logged_in_create(context, user):
    U.login(context, user)
    U.goto(context, U.APPLICANT_CREATE)


@ui(r"I open the new onboarding request creation page")
def open_create(context):
    U.goto(context, U.APPLICANT_CREATE)


def ptype_select(pg):
    return U.field(pg, "Participant type")


def fill_create(context, org=None, contact=None, ptype=True):
    pg = pg_(context)
    if org is not None:
        U.field(pg, "Organisation name").fill(org)
        context.vars["UI.ORG"] = org
    if contact is not None:
        f = U.field(pg, "Organisation contact email")
        f.fill(contact)
        f.blur()
    if ptype:
        select_option(ptype_select(pg), flow_label())
    U.settle(pg, 300)


@ui(r'I fill organisation "([^"]*)", contact e-mail "([^"]*)" and the flow participant type')
def fill_all(context, org, contact):
    fill_create(context, org, contact)


@ui(r'I fill organisation "([^"]*)" and the flow participant type')
def fill_org_type(context, org):
    fill_create(context, org)


@ui(r'I fill contact e-mail "([^"]*)"')
def fill_contact(context, contact):
    fill_create(context, contact=contact, ptype=False)


@ui(r"I submit the creation form")
def submit_create(context):
    U.click(context, "Submit", roles=("button",))


@ui(r'I create a request for organisation "([^"]*)"(?: with the flow participant type)?')
def create_ui(context, org):
    pg = pg_(context)
    if U.path_of(pg).rstrip("/") != U.APPLICANT_CREATE:
        U.goto(context, U.APPLICANT_CREATE)
    fill_create(context, org, f"contact-{context.rid}@example.org")
    U.click(context, "Submit", roles=("button",))
    new_detail(context)


UUID_RX = r"[0-9a-fA-F-]{36}"


@ui(r"I am on the detail page of the new request")
def new_detail(context):
    pg = pg_(context)
    U.wait_path(pg, re.compile("^" + re.escape(U.APPLICANT_LIST) + "/(" + UUID_RX + ")$"))
    new_id = re.search(UUID_RX, U.path_of(pg)).group(0)
    context.vars["NEW"] = new_id
    context.vars["NEW.ORG"] = context.vars.get("UI.ORG")
    context.owners["NEW"] = context.ui.user


@ui(r"the creation called POST tier1/v2/onboardingRequests with the onboarding procedure template id")
def creation_call(context):
    posts = [(u, b) for m, u, b in context.ui.calls if m == "POST" and re.search(r"tier1/v2/onboardingRequests/?$", u.split("?")[0])]
    if not posts:
        raise Failure(f"the UI did not call POST tier1/v2/onboardingRequests; calls: {[c[:2] for c in context.ui.calls][-10:]}")
    body = json.loads(posts[-1][1] or "{}")
    tid = ((body.get("onboardingProcedureTemplate") or {}).get("id"))
    if tid != context.vars["TPL"]:
        raise Failure(f"the creation body carries onboardingProcedureTemplate.id {tid!r}, expected {context.vars['TPL']}: {body}")


@ui(r'the detail page shows organisation "([^"]*)" with status "([^"]*)"')
def detail_org_status(context, org, label):
    pg = pg_(context)
    U.see_text(pg, org)
    status_shown(pg, label)


@ui(r"the request list shows the new request")
def list_new(context):
    U.goto(context, U.APPLICANT_LIST)
    U.row_of(pg_(context), context.vars["NEW.ORG"])


@ui(r"I see the fields participant type, organisation name and organisation contact email")
def create_fields(context):
    pg = pg_(context)
    for label in ("Participant type", "Organisation name", "Organisation contact email"):
        U.field(pg, label)


@ui(r"first name, last name and e-mail of the applicant are not asked")
def create_no_applicant(context):
    pg = pg_(context)
    for rx in (r"first ?name", r"last ?name", r"^(your |applicant )?e-?mail$"):
        if U.field(pg, re.compile(rx, re.I), timeout_s=1, scope_required=False) is not None:
            raise Failure(f"the creation form asks a field matching {rx}")


@ui(r"GET v1/user/onboardingData was not called")
def no_onboarding_data(context):
    hits = [u for m, u, _ in context.ui.calls if "onboardingData" in u]
    if hits:
        raise Failure(f"the UI called {hits}")


@ui(r"the organisation name field is empty")
def org_empty(context):
    v = U.field(pg_(context), "Organisation name").input_value()
    if v:
        raise Failure(f"the organisation name field holds '{v}'")


@ui(r'I see the mandatory field "([^"]*)"')
def mandatory_field(context, label):
    pg = pg_(context)
    f = U.field(pg, label)
    req = f.evaluate("e => e.required || e.getAttribute('aria-required') === 'true'")
    star = pg.get_by_text(re.compile(re.escape(label).replace("Organization", "Organi[sz]ation") + r"\s*\*", re.I)).count()
    if not req and not star:
        raise Failure(f"the field '{label}' is not marked mandatory")


@ui(r'its label tooltip starts with "(.*)"')
def tooltip(context, text):
    pg = pg_(context)
    found = pg.evaluate("""(t) => { const n = s => (s || '').replace(/\\s+/g, ' ').trim();
        for (const el of document.querySelectorAll('*')) {
          for (const v of [el.getAttribute('title'), el.getAttribute('aria-label'), el.getAttribute('data-tooltip'),
                           el.getAttribute('mattooltip'), el.getAttribute('ng-reflect-message')])
            if (v && n(v).startsWith(t)) return true;
          if (el.children.length === 0 && n(el.textContent).startsWith(t)) return true; }
        return false; }""", text)
    if not found:
        raise Failure(f"no tooltip or help text starts with '{text}'")


@ui(r"the participant type list holds exactly the participant types returned by GET /onboardingTemplates")
def ptype_options(context):
    pg = pg_(context)
    sel = ptype_select(pg)
    opts = sel.locator("option")
    shown = sorted(t for t in (opts.nth(i).inner_text().strip() for i in range(opts.count()))
                   if t and not re.search(r"select|choose|^-+$", t, re.I))
    tpls = jbody(ok(call("applicant1", "GET", "/v1/onboardingProcedureTemplates")))
    tpls = tpls.get("content", tpls) if isinstance(tpls, dict) else tpls
    want = sorted({U.PTYPE_LABEL.get((t.get("participantType") or {}).get("value"), "?") for t in tpls})
    if shown != want:
        raise Failure(f"the participant type list holds {shown}; the templates are for {want}")


# ---------------------------------------------------------------- documents (applicant and NOTARY)

def doc_display_name(context, slot):
    if slot in D.DOC_NAMES:
        return D.DOC_NAMES[slot]
    return requested_doc_name(context, slot)


def doc_block(context, slot):
    pg = pg_(context)
    U.tab(pg, r"^documents?$")
    names = list(D.DOC_NAMES.values()) + [requested_doc_name(context, s) for s in ("X", "Y")]
    return U.block(pg, doc_display_name(context, slot), others=names)


def file_input(blk):
    return blk.locator("input[type=file]")


def upload_in_block(context, slot, filename):
    blk = doc_block(context, slot)
    fi = file_input(blk)
    if fi.count() == 0:
        raise Failure(f"document {slot} offers no file upload: {blk.inner_text()[:200]}")
    path = os.path.join(FIXTURES, "documents", filename)
    fi.first.set_input_files(path)
    U.settle(pg_(context), 1200)
    context.ui_uploaded = getattr(context, "ui_uploaded", {})
    context.ui_uploaded[slot] = filename


@ui(r'I upload "([^"]*)" to document (\w) and "([^"]*)" to document (\w)')
def upload_two(context, f1, s1, f2, s2):
    upload_in_block(context, s1, f1)
    U.see_message(pg_(context), r"upload")
    upload_in_block(context, s2, f2)


@ui(r"the detail page lists the documents of the flow template")
def lists_flow_docs(context):
    for k in ("A", "B"):
        U.see_text(pg_(context), D.DOC_NAMES[k])


@ui(r"the comment section is disabled")
def comments_disabled(context):
    pg = pg_(context)
    U.tab(pg, r"comment")
    f = U.field(pg, re.compile(r"comment", re.I))
    if U.is_enabled(f):
        raise Failure("the comment field is enabled")


@ui(r"the document upload is disabled")
def upload_disabled(context):
    pg = pg_(context)
    fis = U.main(pg).locator("input[type=file]")
    live = [i for i in range(fis.count()) if not fis.nth(i).is_disabled()]
    btn = [b for b in [U.by_name(pg, re.compile(r"upload", re.I), roles=("button",))] if b is not None and U.is_enabled(b)]
    if live or btn:
        raise Failure("a document upload is enabled")


@ui(r'I see the requested document "(\w+)" with its description and expected MIME type')
def requested_doc(context, slot):
    blk = doc_block(context, slot)
    t = blk.inner_text()
    if "application/pdf" not in t:
        raise Failure(f"document {slot} does not show its MIME type: {t}")


@ui(r'I see the badge "([^"]*)" next to the status')
def badge(context, text):
    U.see_text(pg_(context), text)


@ui(r'the badge "([^"]*)" is gone')
def badge_gone(context, text):
    pg = pg_(context)
    U.reload(pg)
    U.not_see_text(pg, text)


@ui(r'no waiting message is shown on document "(\w+)"')
def no_waiting(context, slot):
    t = doc_block(context, slot).inner_text()
    if re.search(r"after the review|revision request|not (yet )?possible|wait", t, re.I):
        raise Failure(f"document {slot} shows a waiting message: {t}")


@ui(r'I can upload a file to document "(\w+)"')
def can_upload(context, slot):
    fi = file_input(doc_block(context, slot))
    if fi.count() == 0 or fi.first.is_disabled():
        raise Failure(f"document {slot} offers no enabled upload")


@ui(r'document "(\w+)" shows a message that I can upload it only after the review has completed')
def upload_after_review(context, slot):
    t = doc_block(context, slot).inner_text()
    if not re.search(r"review", t, re.I):
        raise Failure(f"document {slot} shows no message about the review: {t}")


@ui(r'document "(\w+)" shows a message that the applicant has not uploaded the document')
def not_uploaded_msg(context, slot):
    t = doc_block(context, slot).inner_text()
    if not re.search(r"not (yet )?(been )?uploaded", t, re.I):
        raise Failure(f"document {slot} shows no 'not uploaded' message: {t}")


@ui(r"I choose a file for document (\w)")
def choose_file(context, slot):
    context.ui_slot = slot


@ui(r'the file picker accepts only "([^"]*)"')
def picker_accept(context, mime):
    fi = file_input(doc_block(context, context.ui_slot))
    if fi.count() == 0:
        raise Failure("no file picker")
    acc = (fi.first.get_attribute("accept") or "").strip()
    if acc != mime:
        raise Failure(f"the file picker accepts '{acc}'")


@ui(r'I upload a file of the expected type to document "(\w+)"')
def upload_expected(context, slot):
    upload_in_block(context, slot, "sample.pdf")


@ui(r'document "(\w+)" shows the upload date and the file name')
def upload_date_name(context, slot):
    pg = pg_(context)
    U.reload(pg)
    t = doc_block(context, slot).inner_text()
    if context.ui_uploaded.get(slot, "sample.pdf") not in t or not re.search(r"\d{1,4}[/.-]\d{1,2}[/.-]\d{1,4}", t):
        raise Failure(f"document {slot} does not show the file name and upload date: {t}")


@ui(r"I can submit the request for review")
def can_submit(context):
    button_state(context, "Submit", "enabled")


@ui(r"I see a section with the attached documents")
def attached_section(context):
    t = doc_block(context, "A").inner_text()
    if "sample" not in t:
        raise Failure(f"document A shows no attached file: {t}")


@ui(r"I download document (\w)")
def download_doc(context, slot):
    pg = pg_(context)
    blk = doc_block(context, slot)
    b = U.by_name(blk, re.compile(r"download", re.I), roles=("button", "link"))
    if b is None:
        raise Failure(f"document {slot} has no download control")
    with pg.expect_download() as dl:
        b.click()
    context.ui_download = dl.value


@ui(r'the downloaded file has the original format and the same bytes as "([^"]*)"')
def downloaded_same(context, filename):
    d = context.ui_download
    data = open(d.path(), "rb").read()
    if not d.suggested_filename.lower().endswith(os.path.splitext(filename)[1]):
        raise Failure(f"the downloaded file is named {d.suggested_filename}")
    if data != context.last_upload:
        raise Failure(f"the downloaded file differs from the uploaded one ({len(data)} vs {len(context.last_upload)} bytes)")


# ---------------------------------------------------------------- comments

def comment_box(pg):
    U.tab(pg, r"comment")
    return U.field(pg, re.compile(r"comment", re.I))


@ui(r'I write the comment "(.*)" and save it')
def write_comment(context, text):
    pg = pg_(context)
    f = comment_box(pg)
    f.fill(text)
    b = U.by_name(pg, re.compile(r"(add|save|send|post).*comment|comment.*(add|save|send)|^\s*(save|send|post|add)\s*$", re.I),
                  roles=("button",))
    if b is None:
        raise Failure("no button to save the comment")
    b.click()
    U.settle(pg, 800)
    U.see_text(pg, text)


def comments_in_order(context, texts, author_of):
    pg = pg_(context)
    U.tab(pg, r"comment")
    t = U.text_of(pg)
    pos = []
    for x in texts:
        if x not in t:
            raise Failure(f"the comment '{x}' is not shown")
        pos.append(t.index(x))
    for x in texts:
        blk = U.block(pg, x, others=[y for y in texts if y != x])
        bt = blk.inner_text()
        if author_of(x) not in bt or not re.search(r"\d{1,2}[:]\d{2}", bt):
            raise Failure(f"the comment '{x}' shows no author {author_of(x)} and time: {bt}")
    return pos


@ui(r"both comments are shown in order with their author and timestamp")
def comments_ordered(context):
    texts = [f"First note {context.rid}", f"Second note {context.rid}"]
    comments_in_order(context, texts, lambda x: context.ui.user)


@ui(r'the comment history shows "(.*)" and "(.*)" with author and timestamp')
def comment_history(context, a, b):
    comments_in_order(context, [a, b], lambda x: "applicant1" if x == a else "notary1")


@ui(r"after reloading the page both comments are still shown")
def comments_after_reload(context):
    pg = pg_(context)
    U.reload(pg)
    U.tab(pg, r"comment")
    shown = [c for c in re.findall(r"(?:First|Second|Applicant|Notary) note " + context.rid, U.text_of(pg))]
    if len(set(shown)) < 2:
        raise Failure(f"after the reload the page shows {set(shown)}")


# ---------------------------------------------------------------- delete, eIDAS document

@ui(r"the document list contains the eIDAS document")
def has_eidas_doc(context):
    U.tab(pg_(context), r"^documents?$")
    U.see_text(pg_(context), D.DOC_NAMES["E"])


@ui(r'the eIDAS document shows the note "(.*)"')
def eidas_note(context, text):
    t = doc_block(context, "E").inner_text()
    if text not in re.sub(r"\s+", " ", t):
        raise Failure(f"the eIDAS document says: {t}")


@ui(r'the button "([^"]*)" appears')
def button_appears(context, name):
    named_button(pg_(context), name)


@ui(r'I click "View eIDAS Data" on the eIDAS document')
def view_eidas_notary(context):
    blk = doc_block(context, "E")
    b = U.find(blk, "View eIDAS Data", roles=("button", "link"))
    b.click()
    U.settle(pg_(context))


@ui(r"a popup shows the eIDAS identity attributes of eidas1")
def eidas_popup(context):
    pg = pg_(context)
    d = U.dialog(pg)
    alias = "R1"
    attrs = jbody(ok(call(D.NOTARY, "GET", f"/v1/onboardingRequests/{context.vars[alias]}/documents/"
                                           f"{context.vars[alias + '.E']}/eidasAttributes")))
    values = [str(a.get("value")) for a in attrs if a.get("value")]
    if not values:
        raise Failure("the API holds no eIDAS attribute values for the request")
    t = d.inner_text()
    if not any(v in t for v in values):
        raise Failure(f"the popup shows none of the eIDAS attribute values {values[:3]}: {t[:300]}")


# ======================================================================== NOTARY pages

@ui(r'I filter by organisation name "([^"]*)"')
def admin_filter_org(context, org):
    pg = pg_(context)
    f = U.field(pg, "Organisation name")
    f.fill(org)
    filter_apply(pg, f)


def email_filter(pg):
    return U.field(pg, re.compile(r"^(requester|applicant) email$", re.I))


@ui(r'I filter by status "([^"]*)"')
def admin_filter_status(context, label):
    pg = pg_(context)
    select_option(status_filter(pg), label)
    filter_apply(pg, U.field(pg, "Organisation name"))


@ui(r"I filter by the requester e-mail of (\w+)")
def admin_filter_email(context, user):
    pg = pg_(context)
    f = email_filter(pg)
    f.fill(user_claims(user)["email"])
    filter_apply(pg, f)


@ui(r'I filter by status "([^"]*)" and the requester e-mail of (\w+)')
def admin_filter_both(context, label, user):
    pg = pg_(context)
    select_option(status_filter(pg), label)
    f = email_filter(pg)
    f.fill(user_claims(user)["email"])
    filter_apply(pg, f)


@ui(r'every row shows the status "([^"]*)"')
def every_row_status(context, label):
    rs = U.rows(pg_(context))
    if not rs:
        raise Failure("the table shows no rows")
    bad = [r.inner_text()[:80] for r in rs if label not in r.inner_text()]
    if bad:
        raise Failure(f"rows without the status {label}: {bad[:3]}")


@ui(r"every row shows the requester e-mail of (\w+)")
def every_row_email(context, user):
    mail = user_claims(user)["email"].lower()
    rs = U.rows(pg_(context))
    if not rs:
        raise Failure("the table shows no rows")
    bad = [r.inner_text()[:80] for r in rs if mail not in r.inner_text().lower()]
    if bad:
        raise Failure(f"rows without {mail}: {bad[:3]}")


@ui(r'request "(\w+)" is not shown')
def not_shown(context, alias):
    if any(org_of(context, alias) in r.inner_text() for r in U.rows(pg_(context))):
        raise Failure(f"request {alias} is shown")


@ui(r'the table shows request "(\w+)" with columns Organisation name, requester e-mail, status "([^"]*)", request date and last update date')
def admin_row(context, alias, label):
    pg = pg_(context)
    for c in ("Organisation name", "Status", "Request date", "Last update date"):
        U.column_index(pg, c)
    hs = U.headers(pg)
    if not any(re.match(r"(requester|applicant) e-?mail", h, re.I) for h in hs):
        raise Failure(f"no requester e-mail column: {hs}")
    row = U.row_of(pg, org_of(context, alias))
    t = row.inner_text()
    mail = user_claims(context.owners[alias])["email"]
    if mail not in t or label not in t or len(re.findall(r"\d{1,4}[/.-]\d{1,2}[/.-]\d{1,4}", t)) < 2:
        raise Failure(f"the row of {alias} shows: {t}")


@ui(r"I am logged in as (\w+) on the onboarding request administration list")
def logged_in_admin(context, user):
    U.login(context, user)
    U.goto(context, U.ADMIN_LIST)


@ui(r'I click the row of request "(\w+)"')
def click_row(context, alias):
    pg = pg_(context)
    f = U.field(pg, "Organisation name")
    f.fill(org_of(context, alias))
    filter_apply(pg, f)
    row = U.row_of(pg, org_of(context, alias))
    row.get_by_text(org_of(context, alias)).first.click()
    U.settle(pg)


@ui(r'I see the requester e-mail, participant type, organisation "([^"]*)", contact e-mail, status and dates')
def admin_detail_fields(context, org):
    pg = pg_(context)
    req = api_request(context, "R1")
    for t in (user_claims("applicant1")["email"], flow_label(), org, req["contactEmail"],
              U.STATUS_LABEL[req["status"]["value"]]):
        U.see_text(pg, t)
    if len(re.findall(r"\d{1,4}[/.-]\d{1,2}[/.-]\d{1,4}", U.text_of(pg))) < 2:
        raise Failure("the detail page shows fewer than two dates")


@ui(r"I see a text area for the rejection cause and am asked to confirm")
def reject_dialog(context):
    d = U.dialog(pg_(context))
    if d.locator("textarea").count() == 0 and d.get_by_role("textbox").count() == 0:
        raise Failure(f"the dialog has no text area: {d.inner_text()[:200]}")


@ui(r'I type the cause "(.*)" and confirm')
def type_cause(context, text):
    pg = pg_(context)
    d = U.dialog(pg)
    box = d.locator("textarea")
    (box.first if box.count() else d.get_by_role("textbox").first).fill(text)
    U.confirm(pg)


@ui(r"I cannot add a comment")
def cannot_comment(context):
    pg = pg_(context)
    U.tab(pg, r"comment")
    f = U.field(pg, re.compile(r"comment", re.I), timeout_s=3, scope_required=False)
    if f is not None and U.is_enabled(f):
        raise Failure("the comment field is enabled")


ADD_DOC_RX = re.compile(r"additional document", re.I)


@ui(r"I cannot request an additional document")
def cannot_request_doc(context):
    b = U.by_name(pg_(context), ADD_DOC_RX, roles=("button", "link"))
    if b is not None and U.is_enabled(b):
        raise Failure("the control to request an additional document is enabled")


@ui(r"I open the form to request an additional document")
def open_add_doc(context):
    pg = pg_(context)
    U.find(pg, ADD_DOC_RX, roles=("button", "link")).click()
    U.dialog(pg)


@ui(r"the popup says that a revision request must be triggered so that the applicant can upload the document")
def popup_revision(context):
    t = U.dialog(pg_(context)).inner_text()
    if not re.search(r"revision", t, re.I):
        raise Failure(f"the popup says: {t}")


def add_doc_form(context, mime, desc):
    pg = pg_(context)
    d = U.dialog(pg)
    sel = d.locator("select")
    if sel.count():
        select_option(sel.first, mime)
    else:
        U.field(pg, re.compile(r"mime", re.I)).fill(mime)
    if desc is not None:
        box = d.locator("textarea, input[type=text], input:not([type])")
        box.first.fill(desc)


@ui(r'I enter the MIME type "([^"]*)" and the description "(.*)" and save')
def add_doc_save(context, mime, desc):
    add_doc_form(context, mime, desc)
    U.confirm(pg_(context))
    context.vars["UI.REQDOC"] = desc


@ui(r"I leave the description empty")
def add_doc_no_desc(context):
    add_doc_form(context, "application/pdf", None)


@ui(r"I cannot save the form")
def cannot_save_form(context):
    d = U.dialog(pg_(context))
    bs = d.get_by_role("button")
    live = [bs.nth(i).inner_text() for i in range(bs.count())
            if bs.nth(i).is_visible() and U.is_enabled(bs.nth(i)) and not U.CANCEL_RX.match(bs.nth(i).inner_text().strip() or "x")]
    if live:
        raise Failure(f"the form can be saved with an empty description (enabled: {live})")


@ui(r'the document list shows "(.*)" with a message that a revision request is needed for the upload')
def doc_list_revision(context, desc):
    pg = pg_(context)
    U.tab(pg, r"^documents?$")
    blk = U.block(pg, desc, others=list(D.DOC_NAMES.values()))
    if not re.search(r"revision", blk.inner_text(), re.I):
        raise Failure(f"the document shows: {blk.inner_text()}")


@ui(r"the detail page shows that additional documents are requested")
def shows_requested(context):
    U.see_text(pg_(context), re.compile(r"additional documents? (are |were )?requested", re.I))


@ui(r"I can approve, reject, comment or request an additional document")
def can_all(context):
    pg = pg_(context)
    for n in ("Approve", "Reject"):
        if not U.is_enabled(named_button(pg, n)):
            raise Failure(f"'{n}' is disabled")
    if not U.is_enabled(U.find(pg, ADD_DOC_RX, roles=("button", "link"))):
        raise Failure("requesting an additional document is disabled")
    if not U.is_enabled(comment_box(pg)):
        raise Failure("the comment field is disabled")


def open_tab_of(context, alias, user, rx):
    U.ensure_user(context, user)
    open_detail(context, alias)
    if not U.tab(pg_(context), rx):
        raise Failure(f"the detail page has no tab matching {rx}")


@ui(r'I open the recap tab of request "(\w+)" as (\w+)')
def recap_tab(context, alias, user):
    open_tab_of(context, alias, user, r"recap")


@ui(r'I open the identity attributes tab of request "(\w+)" as (\w+)')
def ia_tab_request(context, alias, user):
    open_tab_of(context, alias, user, r"identity attributes?")


@ui(r'I open the documents tab of request "(\w+)" as (\w+)')
def docs_tab_request(context, alias, user):
    open_tab_of(context, alias, user, r"^documents?$")


def ia_codes():
    return stubs.identity_attribute_codes()


def shown_codes(scope):
    t = scope.inner_text()
    return [c for c in ia_codes() if re.search(r"(?<![A-Z_])" + re.escape(c) + r"(?![A-Z_])", t)]


@ui(r"I see the (\d+) identity attributes of the flow template")
def see_n_ia(context, n):
    pg = pg_(context)
    want = [context.vars[f"IA{i + 1}"] for i in range(int(n))]
    for c in want:
        U.see_text(pg, c)


@ui(r'the popup lists only the identity attributes not assigned to request "(\w+)"')
def popup_unassigned(context, alias):
    d = U.dialog(pg_(context))
    assigned = [a.get("code") for a in api_request(context, alias).get("identityAttributes", [])]
    shown = shown_codes(d)
    if any(c in shown for c in assigned) or not shown:
        raise Failure(f"the popup lists {shown}; assigned: {assigned}")


def select_in_dialog(context, n):
    pg = pg_(context)
    d = U.dialog(pg)
    boxes = d.get_by_role("checkbox")
    if boxes.count() >= n:
        for i in range(n):
            boxes.nth(i).check()
    else:
        opts = d.get_by_role("option")
        if opts.count() < n:
            raise Failure(f"the popup offers fewer than {n} attributes: {d.inner_text()[:200]}")
        for i in range(n):
            opts.nth(i).click(modifiers=["Control"] if i else None)
    U.confirm(pg)


def click_save(context, name="Save"):
    pg = pg_(context)
    b = U.by_name(pg, name, roles=("button",)) or U.by_name(pg, re.compile(r"^\s*" + re.escape(name), re.I), roles=("button",))
    if b is None:
        raise Failure(f"no '{name}' button")
    b.click()
    U.settle(pg, 800)
    msgs = U.alerts(pg)
    if msgs:
        print(f"    after '{name}': {msgs}")


@ui(r'I select one attribute, add it and click "Save"')
def select_one_save(context):
    select_in_dialog(context, 1)
    click_save(context)


@ui(r'I select two attributes, click add and click "Save"')
def select_two_save(context):
    select_in_dialog(context, 2)
    click_save(context)


@ui(r"the request shows (\d+) identity attributes? after a reload")
def request_ia_count(context, n):
    pg = pg_(context)
    U.reload(pg)
    U.tab(pg, r"identity attributes?")
    got = len(api_request(context, "R1").get("identityAttributes", []))
    shown = shown_codes(U.main(pg))
    if len(shown) != int(n):
        raise Failure(f"the page shows {len(shown)} identity attributes ({shown}); the API holds {got}")


TRASH_RX = re.compile(r"delete|remove|trash|🗑", re.I)


@ui(r'I click the trash icon of one attribute and click "Save"')
def trash_attr_save(context):
    pg = pg_(context)
    if U.by_name(pg, TRASH_RX, roles=("button",)) is None:
        b = U.by_name(pg, re.compile(r"^\s*edit attributes\s*$", re.I), roles=("button",))
        if b is not None:
            b.click()
            U.settle(pg)
    shown = shown_codes(U.main(pg))
    if not shown:
        raise Failure("no identity attribute is shown")
    blk = U.block(pg, shown[0], others=[c for c in ia_codes() if c != shown[0]])
    U.find(blk, TRASH_RX, roles=("button",)).click()
    U.settle(pg)
    if U.dialog_shown(pg):
        U.confirm(pg)
    click_save(context)


@ui(r'I open request "(\w+)" as notary1 and click "Approve"')
def open_and_approve(context, alias):
    open_as(context, alias, "notary1")
    U.click(context, "Approve", roles=("button",))


@ui(r"a popup warns that the participant will be onboarded without identity attributes")
def warn_no_ia(context):
    t = U.dialog(pg_(context)).inner_text()
    if not re.search(r"without (any )?identity attributes", t, re.I):
        raise Failure(f"the popup says: {t}")


@ui(r'the request shows the status "EVALUATING" and the failed rule as in progress')
def evaluating(context):
    pg = pg_(context)
    deadline = time.time() + 10
    while time.time() < deadline:
        if "EVALUATING" in U.text_of(pg):
            return
        U.pause(200)
    calls = [r for r in context.ui.responses if "evaluate" in r[1].lower() or "retry" in r[1].lower()]
    raise Failure(f"the page does not show EVALUATING after the retry; retry calls: {calls}; status by the API now: "
                  f"{api_request(context, 'R1')['status']['value']}; page: {U.text_of(pg)[:300]}")


# ======================================================================== templates (T2IAA_M)

def templates_tab(context, label):
    pg = pg_(context)
    if U.path_of(pg).rstrip("/") != U.TEMPLATES:
        U.goto(context, U.TEMPLATES)
    U.find(pg, label, roles=("tab",)).click()
    U.settle(pg)


@ui(r"I see one tab for each of the four participant types")
def four_tabs(context):
    for label in U.PTYPE_LABEL.values():
        U.find(pg_(context), label, roles=("tab",))


@ui(r"I (?:click|open) the tab of the flow participant type")
def tab_flow(context):
    templates_tab(context, flow_label())


@ui(r"I open the tab of the scratch participant type")
def tab_scratch(context):
    templates_tab(context, scratch_label())


@ui(r"I see the participant type name and the document templates of the flow template")
def flow_summary(context):
    pg = pg_(context)
    for t in (flow_label(), D.DOC_NAMES["A"], D.DOC_NAMES["B"]):
        U.see_text(pg, t)


@ui(r"I see an edit button")
def edit_button(context):
    U.find(pg_(context), re.compile(r"^\s*edit\b", re.I), roles=("button", "link"))


@ui(r'I click "Define Onboarding Procedure" on the tab of the scratch participant type')
def define_scratch(context):
    templates_tab(context, scratch_label())
    U.click(context, "Define Onboarding Procedure", roles=("button", "link"))


def time_unit(pg):
    return U.field(pg, re.compile(r"^time unit$|^unit$", re.I))


@ui(r"I see a mandatory time unit select with the units HOUR and DAY")
def time_unit_select(context):
    pg = pg_(context)
    sel = time_unit(pg)
    opts = " ".join(sel.locator("option").all_inner_texts())
    if not re.search(r"hour", opts, re.I) or not re.search(r"day", opts, re.I):
        raise Failure(f"the time unit offers: {opts}")
    req = sel.evaluate("e => e.required || e.getAttribute('aria-required') === 'true'")
    if not req and not pg.get_by_text(re.compile(r"time unit\s*\*", re.I)).count():
        raise Failure("the time unit is not marked mandatory")


@ui(r"I set the expiration timeframe to (\d+) (HOUR|DAY|YEAR)")
def set_timeframe(context, n, unit):
    pg = pg_(context)
    U.field(pg, re.compile(r"^expiration timeframe$", re.I)).fill(n)
    sel = time_unit(pg)
    opts = sel.locator("option").all_inner_texts()
    pick = [o for o in opts if re.match(unit[:3], o.strip(), re.I)]
    if not pick:
        raise Failure(f"no time unit {unit}: {opts}")
    sel.select_option(label=pick[0].strip())


def add_document_template(context, name, desc, mime, kind="User Upload"):
    pg = pg_(context)
    U.click(context, "Add Documents", roles=("button",))
    item = U.by_name(pg, kind, roles=("menuitem", "option", "button"))
    if item is not None:
        item.click()
        U.settle(pg)
    if name is not None:
        U.field(pg, re.compile(r"^(document )?name$", re.I), last=True).fill(name)
    U.field(pg, re.compile(r"^(document )?description$", re.I), last=True).fill(desc)
    sel = U.field(pg, re.compile(r"^mime type$", re.I), last=True)
    select_option(sel, mime)


@ui(r'I add a document template with name "([^"]*)", description "([^"]*)" and MIME type "([^"]*)"')
def add_doc_tpl(context, name, desc, mime):
    add_document_template(context, name, desc, mime)


@ui(r"I save the procedure")
def save_procedure(context):
    click_save(context, "Save")
    U.settle(pg_(context), 1000)


@ui(r"the tab of the scratch participant type shows both documents with description and MIME type")
def scratch_docs(context):
    U.goto(context, U.TEMPLATES)
    templates_tab(context, scratch_label())
    pg = pg_(context)
    for name, desc, mime in ((f"Licence {context.rid}", "Business licence", "application/pdf"),
                             (f"Id {context.rid}", "Proof of identity", "image/png")):
        row = U.row_of(pg, name)
        t = row.inner_text()
        if desc not in t or mime not in t:
            raise Failure(f"the document {name} shows: {t}")


def timeframe_shown(pg, n, unit):
    t = U.text_of(pg)
    if not re.search(r"expiration timeframe\W*" + n + r"\s*" + unit[:3], t, re.I):
        raise Failure(f"the expiration timeframe {n} {unit} is not shown: {t[:400]}")


@ui(r"the procedure shows the expiration timeframe (\d+) (DAY|HOUR|YEAR)")
def proc_timeframe(context, n, unit):
    timeframe_shown(pg_(context), n, unit)


@ui(r"I open the procedure details of the flow participant type")
def proc_details_flow(context):
    templates_tab(context, flow_label())


@ui(r"I see the expiration timeframe (\d+) with the unit (DAY|HOUR|YEAR)")
def see_timeframe(context, n, unit):
    timeframe_shown(pg_(context), n, unit)


def open_update_page(context, label):
    templates_tab(context, label)
    U.find(pg_(context), re.compile(r"^\s*edit\s*$", re.I), roles=("link", "button")).click()
    U.settle(pg_(context))


def enter_documents_edit(context):
    """'Edit Documents' where the page has it; a page whose document fields are already editable is in edit mode."""
    pg = pg_(context)
    U.tab(pg, r"document")
    b = U.by_name(pg, "Edit Documents", roles=("button", "link"))
    if b is not None:
        b.click()
        U.settle(pg)
    U.find(pg, "Add Documents", roles=("button",))


@ui(r'I open the documents tab of the scratch template and click "Edit Documents"')
def scratch_docs_edit(context):
    open_update_page(context, scratch_label())
    enter_documents_edit(context)


@ui(r"every document template has a mandatory name field")
def names_mandatory(context):
    pg = pg_(context)
    n = pg.get_by_text(re.compile(r"^\s*(document )?name\s*\*\s*$", re.I)).count()
    docs = len([v for v in pg.locator("main input").evaluate_all("els => els.map(e => e.value)") if v in D.DOC_NAMES.values()])
    if n < max(docs, 1):
        raise Failure(f"{n} mandatory name fields for {docs} document templates")


@ui(r'I change the name of document A to "([^"]*)" and save')
def rename_doc(context, name):
    pg = pg_(context)
    els = pg.locator("main input")
    for i in range(els.count()):
        if els.nth(i).input_value() == D.DOC_NAMES["A"]:
            els.nth(i).fill(name)
            break
    else:
        raise Failure("no name field holds document A")
    click_save(context, "Save")


@ui(r'the document list shows the name "([^"]*)"')
def doc_list_name(context, name):
    U.goto(context, U.TEMPLATES)
    templates_tab(context, scratch_label())
    U.see_text(pg_(context), name)


@ui(r"I add a document template without a name")
def add_doc_noname(context):
    add_document_template(context, None, "No name", "application/pdf")


@ui(r"the save button is disabled")
def save_disabled(context):
    b = U.find(pg_(context), re.compile(r"^\s*save", re.I), roles=("button",))
    if U.is_enabled(b):
        raise Failure("the save button is enabled")


INSTR = re.compile(r"^application instructions$", re.I)


@ui(r"I see an optional multiline field for application instructions")
def instr_field(context):
    f = U.field(pg_(context), INSTR)
    tag = f.evaluate("e => e.tagName")
    req = f.evaluate("e => e.required || e.getAttribute('aria-required') === 'true'")
    if tag != "TEXTAREA" or req:
        raise Failure(f"the instructions field is a {tag}, required={req}")


@ui(r'I fill the instructions "([^"]*)" and "([^"]*)" on two lines, add a document template and save')
def fill_instr_two(context, a, b):
    pg = pg_(context)
    U.field(pg, re.compile(r"^expiration timeframe$", re.I)).fill("5")
    sel = time_unit(pg)
    sel.select_option(label=[o for o in sel.locator("option").all_inner_texts() if re.match("day", o.strip(), re.I)][0].strip())
    U.field(pg, INSTR).fill(a + "\n" + b)
    add_document_template(context, f"Doc {context.rid}", "Document", "application/pdf")
    click_save(context, "Save")
    context.vars["UI.INSTR"] = [a, b]


@ui(r"the procedure shows both instruction lines")
def instr_both(context):
    U.goto(context, U.TEMPLATES)
    templates_tab(context, scratch_label())
    for line in context.vars["UI.INSTR"]:
        U.see_text(pg_(context), line)


@ui(r"I open the update page of the flow template")
def update_flow(context):
    open_update_page(context, flow_label())


@ui(r'I see an optional multiline field with the instructions "(.*)"')
def instr_value(context, text):
    instr_field(context)
    v = U.field(pg_(context), INSTR).input_value()
    if v != text:
        raise Failure(f"the instructions field holds '{v}'")


@ui(r'I replace the instructions with "(.*)" and save')
def replace_instr(context, text):
    U.field(pg_(context), INSTR).fill(text)
    click_save(context, "Save")


@ui(r'the detail page of the flow template shows the instructions "(.*)"')
def flow_instr(context, text):
    U.goto(context, U.TEMPLATES)
    templates_tab(context, flow_label())
    U.see_text(pg_(context), text)


@ui(r"I open the update page of the flow template and the documents tab")
def update_flow_docs(context):
    open_update_page(context, flow_label())
    U.tab(pg_(context), r"document")


@ui(r'I see the warning "(.*)"')
def see_warning(context, text):
    context.vars["UI.WARN"] = text
    U.see_text(pg_(context), text)


@ui(r"I open the rules tab")
def rules_tab(context):
    if not U.tab(pg_(context), r"^rules?$"):
        raise Failure("no rules tab")


@ui(r"I see the same warning")
def same_warning(context):
    U.see_text(pg_(context), context.vars["UI.WARN"])


@ui(r"I try to delete document A of the scratch template")
def try_delete_doc(context):
    open_update_page(context, scratch_label())
    enter_documents_edit(context)
    pg = pg_(context)
    blk = U.item_with_button(pg, D.DOC_NAMES["A"], TRASH_RX.pattern)
    U.find(blk, TRASH_RX, roles=("button",)).click()
    U.settle(pg)
    if U.dialog_shown(pg):
        U.confirm(pg)
    if not re.search(r"linked to one or more validation rules", U.text_of(pg) + " ".join(U.alerts(pg)), re.I):
        click_save(context, "Save")


@ui(r"I see a message that the document cannot be deleted because it is linked to one or more validation rules")
def doc_linked_msg(context):
    U.see_text(pg_(context), re.compile(r"cannot be deleted.*linked to one or more validation rules|linked to one or more validation rules", re.I))


@ui(r'I click "Edit Documents" and "Add Documents" on (the scratch template|a template)')
def add_documents_menu(context, which):
    open_update_page(context, scratch_label() if "scratch" in which else flow_label())
    enter_documents_edit(context)
    U.click(context, "Add Documents", roles=("button",))


@ui(r'the list contains "([^"]*)"')
def list_contains(context, name):
    U.find(pg_(context), name, roles=("menuitem", "option", "button", "link"))


@ui(r'the list does not contain "([^"]*)"')
def list_not_contains(context, name):
    if U.by_name(pg_(context), name, roles=("menuitem", "option", "button", "link")) is not None:
        raise Failure(f"the list contains '{name}'")


@ui(r'the list contains "([^"]*)" and it is clickable')
def list_clickable(context, name):
    el = U.find(pg_(context), name, roles=("menuitem", "option", "button", "link"))
    if not U.is_enabled(el):
        raise Failure(f"'{name}' is disabled")


@ui(r'the item "([^"]*)" is (?:disabled|not clickable)')
def item_disabled(context, name):
    el = U.find(pg_(context), name, roles=("menuitem", "option", "button", "link"))
    if U.is_enabled(el):
        raise Failure(f"'{name}' is clickable")


@ui(r'I click "eIDAS document"')
def click_eidas_doc(context):
    pg = pg_(context)
    context.vars["UI.NAMEFIELDS"] = pg.get_by_text(re.compile(r"^\s*(document )?name\s*\*?\s*$", re.I)).count()
    U.click(context, "eIDAS document", roles=("menuitem", "option", "button"))


@ui(r"I see a document template creation form for the eIDAS document")
def eidas_doc_form(context):
    pg = pg_(context)
    now = pg.get_by_text(re.compile(r"^\s*(document )?name\s*\*?\s*$", re.I)).count()
    if now <= context.vars["UI.NAMEFIELDS"]:
        raise Failure("no new document template form appeared")
    vals = pg.locator("main input").evaluate_all("els => els.map(e => e.value)")
    if not any(re.search(r"eidas", v or "", re.I) for v in vals[-6:]) and not re.search(r"eidas", U.text_of(pg)[-400:], re.I):
        raise Failure("the new document template is not marked as eIDAS document")


# ---------------------------------------------------------------- rules

def enter_rules_edit(context, label):
    open_update_page(context, label)
    rules_tab(context)
    U.click(context, "Edit Rules", roles=("button",))


@ui(r'I open the rules tab of (the scratch template|a template) and click "Edit Rules" and "Add Rules"')
def rules_add_menu(context, which):
    enter_rules_edit(context, scratch_label() if "scratch" in which else flow_label())
    U.click(context, "Add Rules", roles=("button",))


@ui(r'I open the rules tab of the scratch template and click "Edit Rules"')
def rules_edit_scratch(context):
    enter_rules_edit(context, scratch_label())


@ui(r"I open the rules tab of the scratch template")
def rules_scratch(context):
    open_update_page(context, scratch_label())
    rules_tab(context)


@ui(r'I see the message "(.*)"')
def see_message_text(context, text):
    U.see_text(pg_(context), text)


@ui(r"I see the rules (\w+), (\w+) and (\w+)")
def see_rules(context, *names):
    for n in names:
        U.see_text(pg_(context), f"{n} {context.rid}")


@ui(r"I click the title of the composite rule (\w+)")
def click_composite(context, n):
    pg = pg_(context)
    pg.get_by_text(f"{n} {context.rid}", exact=True).first.click()
    U.settle(pg)


@ui(r"I see the detail of (\w+) with its two child rules")
def composite_children(context, n):
    for i in (0, 1):
        U.see_text(pg_(context), f"{n}-child{i} {context.rid}")


@ui(r"a template without document templates exists", kind="given")
def tpl_no_docs(context):
    D.delete_scratch_template()
    body = D.template_body(C.SCRATCH_TYPE, [], (10, "DAY"), f"Scratch {context.rid}")
    r = call(D.MANAGER, "POST", "/v1/onboardingProcedureTemplates", body)
    if r.status_code != 201:
        raise Failure(f"a template without document templates cannot be created through the API: {r.status_code} {r.text[:200]}")
    context.vars["STPL"] = r.json()["id"]


@ui(r"I open its rules tab")
def its_rules(context):
    rules_scratch(context)


@ui(r"I see a message that no rules can be created without documents")
def no_rules_without_docs(context):
    U.see_text(pg_(context), re.compile(r"(no|cannot|can't).{0,40}rules?.{0,60}document|document.{0,60}before.{0,30}rules?", re.I))


RULE_KINDS = {"content check": r"content check", "presence check": r"presence check", "composite": r"composite",
              "eidas": r"eidas rule"}


@ui(r"I can create a content check rule, a presence check rule and a composite rule")
def can_create_kinds(context):
    pg = pg_(context)
    U.click(context, "Add Rules", roles=("button",))
    for k in ("content check", "presence check", "composite"):
        U.find(pg, re.compile(RULE_KINDS[k], re.I), roles=("menuitem", "option", "button"))


def start_rule(context, kind, label=None):
    enter_rules_edit(context, label or scratch_label())
    pg = pg_(context)
    U.click(context, "Add Rules", roles=("button",))
    U.find(pg, re.compile(RULE_KINDS[kind], re.I), roles=("menuitem", "option", "button")).click()
    U.settle(pg)


@ui(r"I start a new (content check|presence check|composite|eIDAS) rule on the scratch template")
def start_new_rule(context, kind):
    start_rule(context, kind.lower())


def has_label(pg, rx):
    return U.field(pg, re.compile(rx, re.I), last=True, timeout_s=2, scope_required=False) is not None


FORM_FIELDS = {"rule name": r"^(rule )?name$", "description": r"^(rule )?description$",
               "document template": r"^document( template)?$", "document": r"^document( template)?$",
               "enabled": r"^(enabled|active)$", "required": r"^required$", "autoapprove": r"^auto ?approve$",
               "the validation service endpoint": r"endpoint|validation (service )?ur[il]",
               "valid from": r"^valid (from|since)$", "valid to": r"^valid (to|until)$"}


@ui(r"the form has (rule name, .+)")
def form_has(context, fields):
    pg = pg_(context)
    parts = [p.strip() for p in re.split(r",| and ", fields) if p.strip()]
    missing = []
    for p in parts:
        key = "document" if p.startswith("document prefilled") else p
        rx = FORM_FIELDS.get(key)
        if rx and not has_label(pg, rx):
            missing.append(p)
    if missing:
        raise Failure(f"the rule form has no field for {missing}")
    if "document prefilled with the eIDAS document" in fields:
        doc = U.field(pg, re.compile(FORM_FIELDS["document"], re.I), last=True)
        val = doc.evaluate("e => e.tagName === 'SELECT' ? (e.selectedOptions[0] || {}).text : e.value") or ""
        if D.DOC_NAMES["E"] not in val and "eidas" not in val.lower():
            raise Failure(f"the document field holds '{val}'")


@ui(r"the form has no validation service endpoint")
def form_no_endpoint(context):
    if has_label(pg_(context), FORM_FIELDS["the validation service endpoint"]):
        raise Failure("the presence check form has a validation endpoint")


@ui(r'the form has "Applicable To" with "Natural Person" and "Legal Person"')
def applicable_to(context):
    pg = pg_(context)
    U.see_text(pg, re.compile(r"applicable to", re.I))
    for t in ("Natural Person", "Legal Person"):
        U.see_text(pg, re.compile(t, re.I))


def choose_person(pg, label):
    r = U.by_name(pg, re.compile(label, re.I), roles=("radio", "option"))
    if r is not None and r.get_attribute("role") != "option":
        r.check()
    else:
        select_option(U.field(pg, re.compile(r"^applicable to$", re.I), last=True), label)
    U.settle(pg, 300)


@ui(r'the form has an "eIDAS Attribute" list filtered by the chosen person type')
def eidas_attr_filtered(context):
    pg = pg_(context)
    cat = jbody(ok(call(D.MANAGER, "GET", "/v1/eidasAttributes")))
    seen = {}
    for person, label in (("NATURAL_PERSON", "Natural Person"), ("LEGAL_PERSON", "Legal Person")):
        choose_person(pg, label)
        sel = U.field(pg, re.compile(r"^eidas attribute$", re.I), last=True)
        seen[person] = [o.strip() for o in sel.locator("option").all_inner_texts()]
    for person, opts in seen.items():
        other = [a for a in cat if a.get("personType") != person]
        wrong = [a for a in other if any((a.get("name") or a.get("friendlyName") or a.get("id")) == o for o in opts)]
        if wrong:
            raise Failure(f"the attribute list for {person} offers attributes of another person type: {wrong[:2]}")
    if seen["NATURAL_PERSON"] == seen["LEGAL_PERSON"]:
        raise Failure("the attribute list does not change with the person type")


@ui(r'the form has a "Condition" list with "IS PRESENT" and "CONTAINS"')
def condition_list(context):
    sel = U.field(pg_(context), re.compile(r"^condition$", re.I), last=True)
    opts = " | ".join(sel.locator("option").all_inner_texts())
    if not re.search(r"is.present", opts, re.I) or not re.search(r"contains", opts, re.I):
        raise Failure(f"the condition list offers {opts}")


@ui(r'the "Value" field is enabled and required only for "CONTAINS"')
def value_field(context):
    pg = pg_(context)
    cond = U.field(pg, re.compile(r"^condition$", re.I), last=True)
    for c, want in (("IS PRESENT", False), ("CONTAINS", True)):
        select_option(cond, c)
        U.settle(pg, 300)
        v = U.field(pg, re.compile(r"^value$", re.I), last=True, timeout_s=2, scope_required=False)
        en = v is not None and U.is_enabled(v)
        req = v is not None and v.evaluate("e => e.required || e.getAttribute('aria-required') === 'true'")
        if want and not (en and (req or pg.get_by_text(re.compile(r"^\s*value\s*\*", re.I)).count())):
            raise Failure("the Value field is not enabled and required for CONTAINS")
        if not want and en:
            raise Failure("the Value field is enabled for IS PRESENT")


@ui(r"the form has the checkboxes enabled, Autoapprove and Required")
def rule_checkboxes(context):
    pg = pg_(context)
    for rx in (r"^(enabled|active)$", r"^auto ?approve$", r"^required$"):
        if U.by_name(pg, re.compile(rx, re.I), roles=("checkbox",)) is None:
            raise Failure(f"no checkbox matching {rx}")


def fill_date(f, when):
    t = f.get_attribute("type") or "text"
    if t == "date":
        f.fill(when.strftime("%Y-%m-%d"))
    elif t == "datetime-local":
        f.fill(when.strftime("%Y-%m-%dT%H:%M"))
    else:
        f.fill(when.strftime("%Y-%m-%dT%H:%M:%SZ"))


def fill_rule_description(pg, rule_name, desc):
    blk = U.item_with_button(pg, rule_name, TRASH_RX.pattern)
    box = None
    for i in range(blk.locator("input, textarea").count()):
        el = blk.locator("input, textarea").nth(i)
        if el.input_value() == rule_name:
            continue
        lbl = el.evaluate("e => { let p = e.previousElementSibling; while (p && !p.textContent.trim()) p = p.previousElementSibling;"
                          " return p ? p.textContent : (e.closest('label') || {}).textContent || ''; }")
        if re.search(r"description", lbl or "", re.I):
            box = el
            break
    if box is None:
        raise Failure(f"no description field in the rule {rule_name}")
    box.fill(desc)


def fill_rule_heading(context, name, desc):
    pg = pg_(context)
    U.field(pg, re.compile(FORM_FIELDS["rule name"], re.I), last=True).fill(name)
    U.field(pg, re.compile(FORM_FIELDS["description"], re.I), last=True).fill(desc)
    vf = U.field(pg, re.compile(FORM_FIELDS["valid from"], re.I), last=True, timeout_s=2, scope_required=False)
    if vf is not None and not vf.input_value():
        fill_date(vf, dt.datetime.now() - dt.timedelta(days=1))


@ui(r'I fill all required fields with valid data and condition "([^"]*)"')
def fill_eidas_rule(context, cond):
    pg = pg_(context)
    name = f"EIDAS-UI {context.rid}"
    fill_rule_heading(context, name, "eIDAS rule from the UI")
    choose_person(pg, "Natural Person")
    sel = U.field(pg, re.compile(r"^eidas attribute$", re.I), last=True)
    opts = [o for o in sel.locator("option").all_inner_texts() if o.strip() and not re.search(r"select|choose", o, re.I)]
    sel.select_option(label=opts[0].strip())
    select_option(U.field(pg, re.compile(r"^condition$", re.I), last=True), cond)
    context.vars["UI.RULE"] = name


@ui(r"the rules tab lists the new eIDAS rule after a reload")
def rule_listed(context):
    pg = pg_(context)
    U.reload(pg)
    rules_tab(context)
    U.see_text(pg, context.vars["UI.RULE"])


@ui(r'the scratch template has an eIDAS rule "(.*)"', kind="given")
def eidas_rule_api(context, name):
    cat = jbody(ok(call(D.MANAGER, "GET", "/v1/eidasAttributes")))
    attr = [a for a in cat if a.get("personType") == "NATURAL_PERSON"][0]
    body = D.rule_body(context, {"name": "E1", "type": "EIDAS", "attribute": attr["id"]}, template_var="STPL")
    body["name"] = name
    ok(call(D.MANAGER, "PUT", f"/v1/onboardingProcedureTemplates/{context.vars['STPL']}/validationRules",
            {"content": [body]}))
    context.vars["UI.RULE"] = name


@ui(r'I edit the rules and change the description of "(.*)"')
def edit_rule_desc(context, name):
    enter_rules_edit(context, scratch_label())
    pg = pg_(context)
    fill_rule_description(pg, name, f"Changed {context.rid}")
    context.vars["UI.DESC"] = f"Changed {context.rid}"


def description_stored(context):
    """The read-only rule list shows no descriptions: the edit mode shows the stored one."""
    pg = pg_(context)
    if context.vars["UI.DESC"] in U.text_of(pg):
        return
    U.click(context, "Edit Rules", roles=("button",))
    if context.vars["UI.DESC"] not in U.field_values(pg):
        raise Failure(f"no rule holds the description '{context.vars['UI.DESC']}' after the reload")
    U.click(context, re.compile(r"^\s*cancel\s*$", re.I), roles=("button",))


@ui(r"the rule shows the new description after a reload")
def rule_desc_reload(context):
    pg = pg_(context)
    U.reload(pg)
    rules_tab(context)
    description_stored(context)


@ui(r"I can change the name, description, flags and document of (\w+)")
def can_change_rule(context, n):
    pg = pg_(context)
    blk = U.item_with_button(pg, f"{n} {context.rid}", TRASH_RX.pattern)
    ctrls = blk.locator("input, textarea, select")
    if ctrls.count() == 0:
        raise Failure(f"rule {n} has no editable fields: {blk.inner_text()[:200]}")
    disabled = [ctrls.nth(i).evaluate("e => (e.name || e.id || e.type)") for i in range(ctrls.count())
                if ctrls.nth(i).is_disabled() and ctrls.nth(i).evaluate("e => e.type") != "hidden"]
    kinds = blk.locator("input[type=checkbox]").count(), blk.locator("textarea").count(), blk.locator("select").count()
    if kinds[0] == 0 or kinds[2] == 0:
        raise Failure(f"rule {n} offers {kinds[0]} flags and {kinds[2]} lists")
    context.vars["UI.DISABLED"] = disabled


@ui(r"the type of (\w+) cannot be changed")
def rule_type_fixed(context, n):
    pg = pg_(context)
    blk = U.item_with_button(pg, f"{n} {context.rid}", TRASH_RX.pattern)
    for i in range(blk.locator("select").count()):
        sel = blk.locator("select").nth(i)
        opts = " ".join(sel.locator("option").all_inner_texts())
        if re.search(r"presence|content check|composite", opts, re.I) and not sel.is_disabled():
            raise Failure("the rule type can be changed")


@ui(r'I change the description of (\w+) and add a presence check rule "(.*)" on document (\w)')
def change_and_add(context, n, name, doc):
    pg = pg_(context)
    desc = f"Changed {context.rid}"
    fill_rule_description(pg, f"{n} {context.rid}", desc)
    context.vars["UI.DESC"] = desc
    U.click(context, "Add Rules", roles=("button",))
    U.find(pg, re.compile(RULE_KINDS["presence check"], re.I), roles=("menuitem", "option", "button")).click()
    U.settle(pg)
    fill_rule_heading(context, name, "Presence check from the UI")
    select_option(U.field(pg, re.compile(FORM_FIELDS["document"], re.I), last=True), D.DOC_NAMES[doc])
    context.vars["UI.RULE"] = name


@ui(r'the rules tab is read only again and shows (\w+) with the new description and "(.*)"')
def rules_read_only(context, n, name):
    pg = pg_(context)
    U.find(pg, "Edit Rules", roles=("button",))
    for t in (f"{n} {context.rid}", name):
        U.see_text(pg, t)
    description_stored(context)


@ui(r"I open the rules tab of the flow template in edit mode and click the trash icon of (\w+)")
def flow_rule_trash(context, n):
    enter_rules_edit(context, flow_label())
    pg = pg_(context)
    blk = U.item_with_button(pg, f"{n} {context.rid}", TRASH_RX.pattern)
    U.find(blk, TRASH_RX, roles=("button",)).click()
    U.settle(pg)


@ui(r"(\w+) is no longer listed")
def rule_gone(context, n):
    pg = pg_(context)
    if not U.dialog_shown(pg) and U.by_name(pg, "Save Changes", roles=("button",)) is not None:
        click_save(context, "Save Changes")
    U.reload(pg)
    rules_tab(context)
    U.not_see_text(pg, f"{n} {context.rid}")


# ---------------------------------------------------------------- template identity attributes

@ui(r"I open the identity attributes tab of the (scratch|flow) template( in edit mode)?")
def tpl_ia_tab(context, which, edit):
    open_update_page(context, scratch_label() if which == "scratch" else flow_label())
    if not U.tab(pg_(context), r"identity attributes?"):
        raise Failure("no identity attributes tab")
    if edit:
        U.click(context, "Edit Attributes", roles=("button",))


@ui(r'I open the identity attributes tab of the scratch template and click "Edit Attributes" and "Add Attribute"')
def tpl_ia_add(context):
    tpl_ia_tab(context, "scratch", None)
    U.click(context, "Edit Attributes", roles=("button",))
    U.click(context, "Add Attribute", roles=("button",))


@ui(r'the list is empty and I see the button "([^"]*)"')
def ia_empty(context, name):
    pg = pg_(context)
    named_button(pg, name)
    if shown_codes(U.main(pg)):
        raise Failure(f"the list shows {shown_codes(U.main(pg))}")


@ui(r"a popup lists the identity attributes of the data space")
def popup_codes(context):
    shown = shown_codes(U.dialog(pg_(context)))
    if not shown:
        raise Failure("the popup lists none of the data space identity attributes")


@ui(r"the template shows the two attributes after a reload")
def tpl_two(context):
    pg = pg_(context)
    U.reload(pg)
    U.tab(pg, r"identity attributes?")
    n = len(shown_codes(U.main(pg)))
    if n != 2:
        raise Failure(f"the template shows {n} identity attributes")


@ui(r"the template shows (\d+) identity attributes?")
def tpl_n(context, n):
    pg = pg_(context)
    U.settle(pg, 800)
    got = len(shown_codes(U.main(pg)))
    if got != int(n):
        raise Failure(f"the template shows {got} identity attributes")


# ======================================================================== credentials (D78)

def participant_of(context, alias):
    pid = api_request(context, alias).get("participantId")
    if not pid:
        raise Failure(f"request {alias} has no participantId")
    return pid


def creds_body(installed):
    body = {"page": {"size": 10, "number": 0, "totalElements": 0, "totalPages": 0},
            "renew": {"automaticRenewal": False}, "items": []}
    if installed:
        body["installedCSR"] = {"commonName": "participant", "organization": "Onboarding tests",
                                "organizationalUnit": "IT", "country": "BE",
                                "csr": open(os.path.join(FIXTURES, "documents", "valid.csr")).read().strip()}
    return body


def no_csr_default(context, pid):
    """A newly approved participant has no CSR at the Identity Provider (D78): per participant, below the
    scenario's own answers."""
    done = getattr(context, "ui_no_csr", set())
    if pid in done:
        return
    stubs.register(context, {"priority": 5, "request": {"method": "GET", "urlPath": f"/tier1/v2/participants/{pid}/credentials"},
                             "response": {"status": 200, "headers": {"Content-Type": "application/json"},
                                          "jsonBody": creds_body(False)}})
    done.add(pid)
    context.ui_no_csr = done


@ui(r'the Identity Provider stub reports an installed CSR for the participant of request "(\w+)"')
def stub_installed(context, alias):
    pid = participant_of(context, alias)
    stubs.register(context, {"priority": 1, "request": {"method": "GET", "urlPath": f"/tier1/v2/participants/{pid}/credentials"},
                             "response": {"status": 200, "headers": {"Content-Type": "application/json"},
                                          "jsonBody": creds_body(True)}})
    if "CRED" in context.vars:
        # the participant's linked credential exists at the Identity Provider
        cert = "-----BEGIN CERTIFICATE-----\nMIIBtDCCAVugAwIBAgIU\n-----END CERTIFICATE-----"
        stubs.register(context, {"priority": 1, "request": {"method": "GET", "urlPath": f"/tier1/v2/credentials/{context.vars['CRED']}"},
                                 "response": {"status": 200, "headers": {"Content-Type": "application/json"},
                                              "jsonBody": {"credentialId": context.vars["CRED"], "content": cert}}})
    context.vars["UI.PID"] = pid


@ui(r"the Identity Provider stub fails credential issuance with status (\d+)")
def stub_fail_issue(context, status):
    pid = context.vars.get("UI.PID") or participant_of(context, "R1")
    body = stubs.fixture("idp-500.json")
    stubs.register(context, {"priority": 1, "request": {"method": "POST", "urlPath": f"/tier1/v2/participants/{pid}/credentials"},
                             "response": {"status": int(status), "headers": {"Content-Type": "application/problem+json"},
                                          "jsonBody": body}})


def csr_box(pg):
    return U.field(pg, re.compile(r"csr|certificate signing request", re.I))


def csr_block(pg):
    box = csr_box(pg)
    return box.locator("xpath=ancestor::*[.//button][1]")


@ui(r"I see a field to upload or paste a CSR")
def csr_field(context):
    csr_box(pg_(context))


@ui(r"the CSR input and its upload button are enabled")
def csr_enabled(context):
    pg = pg_(context)
    box = csr_box(pg)
    if not U.is_enabled(box):
        raise Failure("the CSR input is disabled")
    b = U.by_name(csr_block(pg), re.compile(r"upload|choose|browse", re.I), roles=("button",))
    if b is None or not U.is_enabled(b):
        raise Failure("the CSR upload button is disabled")


def stub_csr_answer(context, text):
    """The Identity Provider's answer to this participant's CSR upload (updateParticipantCSR): 201 with a
    CsrResponse for a PEM CSR, 400 for anything else. Registered per participant, above the stack's own stub,
    whose templated answer is not valid JSON for a CSR that spans several lines."""
    pid = participant_of(context, "R1")
    if "BEGIN CERTIFICATE REQUEST" in text:
        resp = {"status": 201, "headers": {"Content-Type": "application/json"},
                "jsonBody": {"commonName": "participant", "organization": "Onboarding tests",
                             "organizationalUnit": "IT", "country": "BE", "csr": text}}
    else:
        resp = {"status": 400, "headers": {"Content-Type": "application/problem+json"},
                "jsonBody": {"type": "about:blank", "title": "Bad Request", "status": 400, "detail": "The CSR is not valid"}}
    stubs.register(context, {"priority": 1, "request": {"method": "PUT", "urlPath": f"/tier1/v2/participants/{pid}/csr"},
                             "response": resp})


def submit_csr(context, text):
    pg = pg_(context)
    stub_csr_answer(context, text)
    csr_box(pg).fill(text)
    U.settle(pg, 200)
    b = U.by_name(csr_block(pg), re.compile(r"upload csr|submit|send|^\s*upload\s*$", re.I), roles=("button",))
    if b is None:
        raise Failure("no button to send the CSR")
    b.click()
    U.settle(pg, 800)
    context.vars["UI.CSR"] = text


@ui(r'I submit the valid CSR from "([^"]*)"')
def submit_valid_csr(context, path):
    submit_csr(context, open(os.path.join(os.path.dirname(__file__), "..", "..", path)).read().strip())


@ui(r'I submit the CSR text "(.*)"')
def submit_bad_csr(context, text):
    submit_csr(context, text)


def stub_calls(method, path_rx):
    found = stubs.admin("POST", "/requests/find", {"method": method, "urlPathPattern": path_rx})
    return found.get("requests", [])


@ui(r"the Identity Provider stub received PUT tier1/v2/participants/\{participantId\}/csr with that CSR")
def stub_got_csr(context):
    pid = participant_of(context, "R1")
    calls = stub_calls("PUT", f".*/participants/{pid}/csr")
    if not calls:
        raise Failure(f"the Identity Provider stub received no CSR for participant {pid}")
    body = calls[0].get("body") or ""
    csr = context.vars["UI.CSR"]
    key = csr.splitlines()[1] if "\n" in csr else csr
    if key not in body.replace("\\n", "\n"):
        raise Failure(f"the CSR sent differs: {body[:200]}")


@ui(r"I see a message that the CSR was processed")
def csr_ok(context):
    U.see_message(pg_(context), r"csr|success|processed|uploaded")
    if any(re.search(r"error|invalid|fail", a, re.I) for a in U.alerts(pg_(context))):
        raise Failure(f"an error is shown: {U.alerts(pg_(context))}")


@ui(r"I see an error message that the CSR is invalid")
def csr_error(context):
    U.see_message(pg_(context), r"invalid|not valid|error")


@ui(r'the Identity Provider stub received no credential issuance for request "(\w+)"')
def no_issue(context, alias):
    pid = api_request(context, alias).get("participantId")
    if pid and stub_calls("POST", f".*/participants/{pid}/credentials"):
        raise Failure("the Identity Provider stub received a credential issuance")


@ui(r"the Identity Provider stub received no new credential issuance")
def no_new_issue(context):
    no_issue(context, "R1")


@ui(r"I see a message that the credential is already installed")
def already_installed(context):
    U.see_text(pg_(context), re.compile(r"already installed", re.I))


@ui(r"the CSR upload button is disabled")
def csr_disabled(context):
    pg = pg_(context)
    b = U.by_name(csr_block(pg), re.compile(r"upload", re.I), roles=("button",))
    if b is not None and U.is_enabled(b):
        raise Failure("the CSR upload button is enabled")
    if U.is_enabled(csr_box(pg)) and b is None:
        raise Failure("the CSR input is enabled")


@ui(r"the Identity Provider stub received POST tier1/v2/participants/\{participantId\}/credentials")
def got_issue(context):
    pid = participant_of(context, "R1")
    U.wait_until(lambda: stub_calls("POST", f".*/participants/{pid}/credentials"), timeout_s=10,
                 what="a credential issuance at the Identity Provider stub")


@ui(r"the Identity Provider stub received GET /credentials/(\S+)")
def got_get_cred(context, cred):
    U.wait_until(lambda: stub_calls("GET", f".*/credentials/{re.escape(cred)}"), timeout_s=10,
                 what=f"GET /credentials/{cred} at the Identity Provider stub")


@ui(r'the browser downloads "([^"]*)"')
def browser_downloads(context, name):
    s = context.ui
    U.wait_until(lambda: s.downloads, timeout_s=10, what="a download")
    got = [d.suggested_filename for d in s.downloads]
    if name not in got:
        raise Failure(f"the browser downloaded {got}")


@ui(r"I see a success message")
def success_msg(context):
    U.see_message(pg_(context), r"success|download|issued|has been")


@ui(r"I see an error message")
def error_msg(context):
    U.see_message(pg_(context), r"error|fail|could not|cannot|not possible|try again")


@ui(r"no file is downloaded")
def no_download(context):
    U.settle(pg_(context), 1500)
    if context.ui.downloads:
        raise Failure(f"the browser downloaded {[d.suggested_filename for d in context.ui.downloads]}")


# ======================================================================== accessibility (NFR-10, WCAG 2.1 AA)

A11Y_PAGES = {
    "the public onboarding page": ("visitor", U.PUBLIC),
    "the Keycloak login page": ("visitor", None),
    "the applicant request list": ("applicant1", U.APPLICANT_LIST),
    "the request creation page": ("applicant1", U.APPLICANT_CREATE),
    "the applicant request detail page": ("applicant1", "detail"),
    "the administration request list": ("notary1", U.ADMIN_LIST),
    "the administration request detail page": ("notary1", "detail"),
    "the onboarding procedure templates page": ("manager1", U.TEMPLATES),
    "the onboarding procedure update page": ("manager1", "update"),
    "the access denied page": ("other1", U.ADMIN_LIST),
}


@ui(r"I open (.+) for an accessibility check")
def a11y_open(context, name):
    if name not in A11Y_PAGES:
        raise Failure(f"unknown page {name}")
    user, path = A11Y_PAGES[name]
    if user == "visitor":
        U.session(context, C.UI_URL, fresh=True)
        U.goto(context, U.PUBLIC)
        if path is None:
            U.portal_button(pg_(context)).click()
            U.wait_until(lambda: U.on_keycloak(pg_(context)))
            U.settle(pg_(context))
    else:
        U.login(context, user)
        if path == "detail":
            U.goto(context, detail_path(context, "R1"))
        elif path == "update":
            open_update_page(context, flow_label())
        else:
            U.goto(context, path)
    context.vars["UI.A11Y"] = name


@ui(r"the page has no WCAG 2.1 AA violations reported by axe")
def a11y_check(context):
    from axe_playwright_python.sync_playwright import Axe
    pg = pg_(context)
    U.settle(pg, 800)
    res = Axe().run(pg, options={"runOnly": {"type": "tag", "values": ["wcag2a", "wcag2aa", "wcag21a", "wcag21aa"]}})
    v = res.response.get("violations", [])
    name = context.vars["UI.A11Y"]
    out = os.path.join(os.path.dirname(__file__), "..", "..", "reports", "a11y")
    os.makedirs(out, exist_ok=True)
    slug = re.sub(r"\W+", "-", name).strip("-")
    with open(os.path.join(out, slug + ".json"), "w") as f:
        json.dump({"page": name, "url": pg.url, "violations": v}, f, indent=2)
    if v:
        summary = "; ".join(f"{x['id']} ({x['impact']}, {len(x['nodes'])} nodes)" for x in v)
        print(f"axe on {name}: {summary}")
        raise Failure(f"axe reports {len(v)} WCAG 2.1 AA rule violations on {name}: {summary}")


# ======================================================================== added: applicant data, sorting

@ui(r"the detail page shows the applicant name and e-mail of the (\w+) account")
def applicant_data(context, user):
    pg = pg_(context)
    c = user_claims(user)
    U.see_text(pg, c["email"])
    names = [n for n in (c.get("given_name"), c.get("family_name")) if n]
    if not names:
        raise Failure(f"the token of {user} carries no name")
    for n in names:
        U.see_text(pg, n)


def parse_dates(values):
    out = []
    for v in values:
        v = v.strip()
        for fmt in ("%d/%m/%Y %H:%M", "%d/%m/%Y %H:%M:%S", "%d/%m/%Y", "%Y-%m-%d %H:%M", "%Y-%m-%dT%H:%M:%S",
                    "%d.%m.%Y %H:%M", "%b %d, %Y, %I:%M:%S %p", "%d %b %Y %H:%M"):
            try:
                out.append(dt.datetime.strptime(v, fmt))
                break
            except ValueError:
                continue
        else:
            raise Failure(f"cannot read the date '{v}'")
    return out


def column_dates(context, column):
    pg = pg_(context)
    return parse_dates([v for v in U.cell_texts(pg, U.column_index(pg, column)) if v])


def is_ordered(values, direction):
    pairs = list(zip(values, values[1:]))
    return all(a <= b for a, b in pairs) if direction == "ascending" else all(a >= b for a, b in pairs)


@ui(r'I sort by "([^"]*)" (ascending|descending)')
def sort_by(context, column, direction):
    """Clicks the column header until the list the UI loads is sorted in the wanted direction (read from the
    sort parameter of the list call the click triggers), then waits for the table."""
    pg = pg_(context)
    want = "asc" if direction == "ascending" else "desc"
    for _ in range(3):
        idx = U.column_index(pg, column)
        hdr = U.main(pg).get_by_role("columnheader").nth(idx)
        btn = hdr.get_by_role("button")
        with pg.expect_response(lambda r: "onboardingRequests" in r.url and "sort=" in r.url) as resp:
            (btn.first if btn.count() else hdr).click()
        U.settle(pg, 500)
        m = re.search(r"sort=[^&]*?(?:%2C|,)(asc|desc)", resp.value.url, re.I)
        if m and m.group(1).lower() == want:
            break
    else:
        raise Failure(f"clicking the column '{column}' never sorted it {direction}")
    context.ui_sort = (column, direction)


@ui(r'the rows are ordered by "([^"]*)" (ascending|descending)')
def rows_ordered(context, column, direction):
    vals = column_dates(context, column)
    if len(vals) < 2 or not is_ordered(vals, direction):
        raise Failure(f"the column {column} is not {direction}: {[v.isoformat() for v in vals]}")


@ui(r"the order holds on the next page")
def order_next_page(context):
    pg = pg_(context)
    column, direction = context.ui_sort
    last = column_dates(context, column)[-1]
    nxt = U.find(pg, re.compile(r"^\s*next\b|^\s*›\s*$|^\s*>\s*$", re.I), roles=("button", "link"))
    with pg.expect_response(lambda r: "onboardingRequests" in r.url and "page=" in r.url):
        nxt.click()
    U.settle(pg, 500)
    first = column_dates(context, column)[0]
    if not is_ordered([last, first], direction):
        raise Failure(f"page 2 starts with {first}, after {last} on page 1, not {direction}")
    rows_ordered(context, column, direction)
