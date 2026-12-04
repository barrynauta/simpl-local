"""Browser checks for the @ui scenarios, one per criterion (tag @AC_<story>_<ACn>).

Each check is a generator. The code before the first `yield` runs in the step
"the UI situation is" (arrange), the code up to the second `yield` in "the UI user
does" (act), the rest in "the UI shows" (assert). A check with fewer yields does more
in an earlier step; that is only a matter of where a failure is reported.

Elements are found by the texts the criteria and decisions give (quoted labels, column
names, D28 status labels, D34 field names). Where a criterion only describes a thing
("a button to create"), the regex lists the words of the criterion. Setup data comes
from the existing Gherkin setup steps, run through context.execute_steps, so the UI
scenarios create and clean up their data like the API scenarios.
"""
import re
import time
import uuid

from . import auth, config, domain, kcadmin, stubs
from .ui import LABELS, rx, select_label

CHECKS = {}

PT = {"CONSUMER": "Consumer", "DATA_PROVIDER": "Data Provider",
      "INFRASTRUCTURE_PROVIDER": "Infrastructure Provider", "APPLICATION_PROVIDER": "Application Provider"}
TS = re.compile(r"\d{1,2}[/.\-]\d{1,2}[/.\-]\d{2,4}|\d{4}-\d{2}-\d{2}|\d{1,2}:\d{2}|"
                r"\d{1,2}\s+[A-Z][a-z]{2,8}\.?\s+\d{4}|[A-Z][a-z]{2,8}\.?\s+\d{1,2},\s+\d{4}")
V1 = domain.V1
APPLICANT_LIST = "/onboarding/application/onboarding-requests"      # SIMPL-22676/AC1, AC2, AC4
APPLICANT_INFO = "/onboarding/application/info"                       # SIMPL-22676/AC1
ADMIN = "/onboarding/administration"                                  # SIMPL-24268/AC1


def check(*acs):
    def deco(fn):
        for ac in acs:
            CHECKS[ac] = fn
        return fn
    return deco


# ---------------------------------------------------------------------------- setup helpers

def run(c, text):
    c.execute_steps(text)


def std(c, ptype="CONSUMER"):
    run(c, f'Given the "{ptype}" onboarding procedure template has the standard content')


def req(c, user="applicant1", alias="R1", status="IN_PROGRESS"):
    run(c, f'Given "{user}" has an onboarding request "{alias}" in status "{status}"')
    return c.orgs[alias]


def rid(c, alias="R1"):
    return c.aliases[alias]


def email_of(user):
    return auth.claims(auth.token(user)).get("email", "")


def body(c, alias="R1"):
    return domain.request_body(rid(c, alias))


def track(c, org, owner):
    """Requests created through the UI are not seen by the API tracker; register them."""
    for item in domain.all_requests(organization=org):
        if item.get("organization") == org and (item["id"], owner) not in c.created_requests:
            c.created_requests.append((item["id"], owner))


def find_org(org):
    return [r for r in domain.all_requests(organization=org) if r.get("organization") == org]


def new_org(c, tag="ui"):
    return domain.org_name(c.rid, f"{tag}-{uuid.uuid4().hex[:4]}")


def _ok(c, what):
    code = c.response.status_code if c.response is not None else None
    assert code is not None and code < 300, f"setup: {what} answered {code}: {c.response.text[:300] if c.response is not None else ''}"


def notary_adds_document(c, alias="R1", desc=None):
    desc = desc or f"Additional proof {c.rid}"
    run(c, f'Given "notary1" requests the additional document "{desc}" on "{alias}"')
    _ok(c, "request additional document")
    return desc


def revision(c, alias="R1"):
    run(c, f'Given "notary1" requests a revision of "{alias}"')
    _ok(c, "request revision")


def comment(c, user, text, alias="R1"):
    run(c, f'Given "{user}" adds the comment "{text}" to "{alias}"')
    _ok(c, "add comment")


def path_of(t):
    return re.sub(r"^https?://[^/]+", "", t.page.url).split("#")[0].split("?")[0].rstrip("/")


def near(text, needle, pattern, width=250):
    i = text.find(needle)
    assert i >= 0, f"{needle!r} is not on the page"
    return pattern.search(text[max(0, i - width): i + len(needle) + width])


def assert_enabled(loc, what, enabled=True):
    t0 = time.time()
    while time.time() - t0 < 3:
        if loc.is_enabled() == enabled:
            return
        time.sleep(0.2)
    assert loc.is_enabled() == enabled, f"{what} is {'disabled' if enabled else 'enabled'}"


def is_required(loc):
    return bool(loc.evaluate("e => e.required || e.getAttribute('aria-required') === 'true'"))


def is_multiline(loc):
    return bool(loc.evaluate("e => e.tagName === 'TEXTAREA' || e.getAttribute('aria-multiline') === 'true'"))


def doc_row(t, name):
    row = t.rows(name)
    assert t.visible(row), f"the document {name!r} is not in the list of documents"
    return row.first


def open_documents(t):
    """'Documents tab' (SIMPL-8226, SIMPL-8887): a tab, link or button; a section with that
    heading on the same page is accepted too, since the criterion is about its content."""
    tab = t.tab("documents", "document templates")
    if t.visible(tab, 1500):
        tab.first.click()
        t.settle()
        return
    head = t.page.get_by_role("heading", name=rx("documents", "document templates"))
    assert t.visible(head, 2000), "there is no Documents tab or Documents section"


def open_identity_attributes(t):
    tab = t.tab("identity attributes")
    if t.visible(tab, 1500):
        tab.first.click()
        t.settle()
        return
    head = t.page.get_by_role("heading", name=rx("identity attributes"))
    assert t.visible(head, 2000), "there is no Identity Attributes tab or section"


def upload_in_row(t, row, filename, data):
    """Upload through the row's upload control (a file chooser opened by the 'upload' button,
    or the row's file input)."""
    ctl = row.get_by_role("button", name=rx("upload")).or_(row.get_by_role("link", name=rx("upload")))
    payload = {"name": filename, "mimeType": "application/pdf", "buffer": data}
    if ctl.count():
        with t.page.expect_file_chooser(timeout=5000) as fc:
            ctl.first.click()
        fc.value.set_files(payload)
    else:
        files = row.locator("input[type=file]")
        assert files.count(), "the document row has no upload control"
        files.first.set_input_files(payload)
    t.settle(1000)
    confirm = t.button("upload", "save", "confirm")
    if t.visible(confirm, 800) and confirm.first.is_enabled() and not row.get_by_text(filename).count():
        confirm.first.click()
        t.settle(1000)


def comment_box(t):
    box = t.page.get_by_role("textbox", name=rx("comment"))
    return t.need(box, "a comment box (a text area for a comment)")


def comment_button(t):
    """The button that sends a comment: named for the comment, else the first button after
    the comment box (a bare 'Submit' elsewhere on the page submits the request)."""
    named = t.button("add comment", "(?:submit|save|send|post) comment")
    if t.visible(named, 1000):
        return named.first
    nxt = comment_box(t).locator("xpath=following::button[1]")
    return t.need(nxt, "a button to submit the comment")


def add_comment(t, text):
    comment_box(t).fill(text)
    comment_button(t).click()
    t.settle()


def create_via_form(t, org, ptype_label="Consumer", contact=None):
    """Fill the request creation form (SIMPL-22684/AC8, SIMPL-31308) and create the request."""
    t.need(t.field("organi[sz]ation name"), "the organisation name field").fill(org)
    mail = t.field("contact email", "contact e-mail")
    if mail.count():
        mail.first.fill(contact or f"contact-{uuid.uuid4().hex[:6]}@example.org")
    t.need(t.field("participant type"), "the participant type field").select_option(label=ptype_label)
    t.settle(300)
    t.need(t.button("submit", "create", "save", exact=True), "the button that creates the request").click()
    t.settle(1200)


def to_create_form(t):
    t.to_request_list()
    t.need(t.control("new onboarding request", "create (?:a |my first |a new )?onboarding request",
                     "(?:create|new) request"), "a button to create an onboarding request").click()
    t.settle()


# ============================================================================ login and access (D27, D3)

@check("SIMPL-246_AC1", "SIMPL-255_AC1")
def login_button(t, c):
    yield
    t.open("/")
    assert not t.on_keycloak(), ("the onboarding site shows no login button: the visitor is sent to Keycloak "
                                 "without clicking one")
    btn = t.control("log ?in", "sign ?in", "keycloak")
    assert t.visible(btn, 4000), "the onboarding site shows no login button"
    btn.first.click()
    t.settle()
    yield
    assert t.on_keycloak() and t.keycloak_form_visible(), "the Keycloak login page is not shown"


@check("SIMPL-246_AC2", "SIMPL-255_AC2")
def login_form(t, c):
    yield
    t.open("/")
    if not t.on_keycloak():
        t.control("log ?in", "sign ?in", "access the onboarding portal").first.click()
        t.settle()
    yield
    t.need(t.page.get_by_label(rx("username", "user name")), "a username field")
    t.need(t.password_field(), "a password field")
    t.fill_keycloak_login(t.user, config.password_for(t.user))
    assert not t.on_keycloak(), "the login form did not accept username and password"


@check("SIMPL-246_AC3")
def admin_panel_manager(t, c):
    yield
    t.home()
    yield
    t.see(rx("onboarding procedure templates?"), "the T2IAA_M does not reach the template pages (D27)")
    t.not_see(rx("access denied"))


@check("SIMPL-255_AC3")
def admin_panel_denied_notary(t, c):
    yield
    t.ensure()
    t.open(ADMIN)
    yield
    # D27: the NOTARY reaches its own pages only; 'Access denied' or its own pages are both a rejection.
    assert not t.visible(t.page.get_by_role("heading", name=rx("onboarding procedure templates?")), 1500), \
        "a user without T2IAA_M sees the template pages"
    assert not t.link("onboarding procedure templates?").count(), "a user without T2IAA_M is offered the template pages"


@check("SIMPL-259_AC1")
def visitor_redirect(t, c):
    yield
    t.open("/")
    if not t.on_keycloak():
        t.control("access the onboarding portal", "access onboarding portal", "log ?in").first.click()
        t.settle()
    yield
    assert t.on_keycloak() and t.keycloak_form_visible(), "the visitor is not sent to the Keycloak login page"


@check("SIMPL-259_AC2")
def invalid_login(t, c):
    t.open("/")
    if not t.on_keycloak():
        t.control("access the onboarding portal", "access onboarding portal", "log ?in").first.click()
        t.settle()
    yield
    t.fill_keycloak_login("applicant1", "wrong-" + uuid.uuid4().hex[:6])
    yield
    assert t.on_keycloak(), "invalid credentials left the Keycloak page"
    t.see(rx("invalid", "incorrect", "wrong"), "Keycloak shows no error for invalid credentials")


@check("SIMPL-260_AC1", "SIMPL-272_AC1")
def account_redirect(t, c):
    yield
    t.open("/")
    yield
    assert t.on_keycloak() and t.keycloak_form_visible(), "opening the site does not lead to the Keycloak login page"


@check("SIMPL-271_AC1")
def admin_redirect(t, c):
    yield
    t.open(ADMIN)
    yield
    assert t.on_keycloak() and t.keycloak_form_visible(), "the administration dashboard does not lead to Keycloak"


@check("SIMPL-260_AC2", "SIMPL-271_AC2", "SIMPL-272_AC2")
def valid_login(t, c):
    t.open("/")
    yield
    t.sign_in()
    yield
    assert config.UI_URL.split("//")[1] in t.page.url, "after login the user is not back on the onboarding site"
    t.see(t.user, "the signed-in user name is not shown")


@check("SIMPL-260_AC3")
def granted_form(t, c):
    t.ensure()
    yield
    t.open("/")
    yield
    # Read with SIMPL-22676/AC1-AC2 (newer, D1 rule 2): the request list with a button to the
    # creation form also counts as being directed to the onboarding form.
    form = t.field("organi[sz]ation name")
    create = t.control("new onboarding request", "create (?:a |my first |a new )?onboarding request")
    assert t.visible(form, 3000) or t.visible(create, 1000), "the applicant is not directed to the onboarding form"


@check("SIMPL-271_AC3")
def admin_denied_other(t, c):
    t.ensure()
    yield
    t.open(ADMIN)
    yield
    t.see(rx("access denied"), "a user without NOTARY and T2IAA_M is not shown 'access denied' (D27)")


@check("SIMPL-272_AC3")
def admin_granted_notary(t, c):
    t.ensure()
    yield
    t.open("/")
    yield
    t.not_see(rx("access denied"))
    assert t.visible(t.page.get_by_role("table"), 4000) and t.has_column("Status"), \
        "the NOTARY is not directed to the onboarding request list (dashboard)"


# ============================================================================ public page and registration (D3, D14)

def public_button(t):
    for path in ("/", APPLICANT_INFO):
        t.open(path)
        if t.on_keycloak():
            continue
        btn = t.control("access the onboarding portal", "access onboarding portal")
        if t.visible(btn, 2000):
            return btn.first
    return None


@check("SIMPL-22684_AC1")
def portal_replaces_eidas(t, c):
    yield
    btn = public_button(t)
    yield
    assert btn is not None, "no public page with an 'Access the onboarding portal' button"
    assert not t.control("login with eidas", "log in with eidas").count(), "a separate eIDAS login button is shown"


@check("SIMPL-22684_AC2", "SIMPL-23304_AC1")
def portal_button(t, c):
    yield
    btn = public_button(t)
    yield
    assert btn is not None, ("the public onboarding page (UI root or /onboarding/application/info) shows no "
                             "'Access the onboarding portal' button; a visitor goes straight to Keycloak")


@check("SIMPL-22684_AC3")
def portal_to_keycloak(t, c):
    btn = public_button(t)
    assert btn is not None, "no 'Access the onboarding portal' button to click"
    yield
    btn.click()
    t.settle()
    yield
    assert t.on_keycloak() and t.keycloak_form_visible(), "the button does not lead to the Keycloak login page"
    t.need(t.page.get_by_label(rx("password", exact=True)), "the login (password) field")
    t.need(t.control("register"), "the link to register a new account")


def to_registration(t):
    t.open("/")
    if not t.on_keycloak():
        btn = public_button(t)
        if btn is not None:
            btn.click()
            t.settle()
    assert t.keycloak_form_visible(), "no Keycloak login page"
    t.need(t.control("register"), "the 'Register' link").click()
    t.settle()


def register_user(t, c):
    name = f"bt-ui-{uuid.uuid4().hex[:8]}"
    password = "Ui-" + uuid.uuid4().hex[:12] + "-Aa1!"
    c.cleanup_last.append(lambda: kcadmin.delete_user_if_exists(name))
    to_registration(t)
    t.page.get_by_label(rx("username", "user name")).first.fill(name)
    t.page.get_by_label(rx("first name")).first.fill("Ui")
    t.page.get_by_label(rx("last name")).first.fill("Tester")
    t.page.get_by_label(rx("e-?mail")).first.fill(f"{name}@example.org")
    t.password_field().fill(password)
    t.page.get_by_label(rx("confirm password", "password confirmation")).first.fill(password)
    t.page.get_by_role("button", name=rx("register")).first.click()
    t.settle(1500)
    assert not t.on_keycloak(), "the registration did not return to the onboarding site"
    t.user, t.password, t.signed_in = name, password, True
    auth.register_password(name, password)
    return name, password


def assert_creation_form(t, only_two=False):
    t.need(t.field("organi[sz]ation name"), "the organisation name field of the creation form")
    t.need(t.field("participant type"), "the participant type field of the creation form")
    if only_two:
        for label in ("first name", "last name"):
            assert not t.field(label).count(), f"the creation form asks for the {label}"
        mails = t.page.get_by_label(rx("e-?mail"))
        own = [mails.nth(i) for i in range(mails.count())
               if not re.search(r"contact", mails.nth(i).evaluate(
                   "e => (e.labels && e.labels[0] ? e.labels[0].innerText : e.getAttribute('aria-label') || '')"), re.I)]
        assert not own, "the creation form asks for the applicant's e-mail"


@check("SIMPL-22684_AC4")
def registration_form(t, c):
    yield
    to_registration(t)
    yield
    for label in ("username", "first name", "last name", "e-?mail", "password"):
        t.need(t.page.get_by_label(rx(label)), f"the registration field {label!r} (D3)")


@check("SIMPL-22684_AC6")
def after_registration(t, c):
    std(c)
    yield
    register_user(t, c)
    yield
    assert_creation_form(t)


@check("SIMPL-22684_AC7")
def login_after_registration(t, c):
    std(c)
    name, password = register_user(t, c)
    t.need(t.control("log ?out", "sign ?out"), "a log out button").click()
    t.settle()
    yield
    t.signed_in = False
    t.sign_in(name, password)
    yield
    assert_creation_form(t)


@check("SIMPL-23302_AC1")
def registration_then_form(t, c):
    std(c)
    yield
    register_user(t, c)
    yield
    assert_creation_form(t, only_two=True)


@check("SIMPL-22684_AC8")
def creation_form(t, c):
    std(c)
    yield
    to_create_form(t)
    yield
    assert_creation_form(t)


@check("SIMPL-22684_AC9", "SIMPL-21608_AC7")
def creation_posts(t, c):
    std(c)
    to_create_form(t)
    org = new_org(c)
    yield
    with t.page.expect_request(lambda r: r.method == "POST" and re.search(r"/tier1/v2/onboardingRequests/?$", r.url),
                               timeout=10000) as posted:
        create_via_form(t, org)
    track(c, org, t.user)
    c.vars["ui_org"] = org
    yield
    assert posted.value is not None, "POST tier1/v2/onboardingRequests was not called"
    found = find_org(org)
    assert found, "no request was created"
    assert path_of(t).endswith(found[0]["id"]), f"the user is not on the new request's page ({t.page.url})"


@check("SIMPL-22676_AC6", "SIMPL-261_AC3")
def created_detail(t, c):
    std(c)
    to_create_form(t)
    org = new_org(c)
    yield
    create_via_form(t, org)
    track(c, org, t.user)
    yield
    found = find_org(org)
    assert found, "no request was created"
    assert path_of(t).endswith(found[0]["id"]), "the user is not redirected to the new request's detail page"
    t.status_shown("IN_PROGRESS")


@check("SIMPL-23302_AC2")
def applicant_linked(t, c):
    std(c)
    to_create_form(t)
    org = new_org(c)
    yield
    create_via_form(t, org)
    track(c, org, t.user)
    yield
    found = find_org(org)
    assert found, "no request was created"
    app = found[0].get("applicant") or domain.request_body(found[0]["id"]).get("applicant") or {}
    assert app.get("username") == t.user and app.get("email") == email_of(t.user), \
        f"the applicant of the request is {app}, not the signed-in user"


@check("SIMPL-261_AC1")
def form_labels(t, c):
    std(c)
    yield
    to_create_form(t)
    yield
    for label in ("organi[sz]ation name", "contact e-?mail", "participant type"):
        t.need(t.field(label), f"the labelled required field {label!r}")


@check("SIMPL-261_AC2", "SIMPL-261_AC4")
def form_submitted(t, c):
    std(c)
    to_create_form(t)
    org = new_org(c)
    yield
    create_via_form(t, org)
    track(c, org, t.user)
    yield
    assert find_org(org), "the request was not stored"
    t.to_request_list()
    row = t.rows(org)
    assert t.visible(row), "the new request is not listed"
    assert rx(LABELS["IN_PROGRESS"]).search(row.first.inner_text()), "the listed request shows no status"


# ============================================================================ applicant list and legacy pages (SIMPL-22676, 23304)

@check("SIMPL-22676_AC1")
def first_visit(t, c):
    yield
    t.open(APPLICANT_INFO)
    t.need(t.control("access (?:the )?onboarding portal"), "the 'Access Onboarding Portal' button").click()
    t.settle()
    t.fill_keycloak_login(t.user, config.password_for(t.user))
    t.signed_in = True
    yield
    assert path_of(t) == APPLICANT_LIST, f"not on the list page {APPLICANT_LIST} ({t.page.url})"
    t.see("There are no onboarding requests currently available for this profile. To start a request click "
          "the button below and fill in the required info.")
    t.need(t.control("create", "new onboarding request", "first onboarding request"), "a button to create the first request")


@check("SIMPL-22676_AC2")
def returning_visit(t, c):
    std(c)
    req(c)
    yield
    t.open(APPLICANT_INFO)
    t.need(t.control("access (?:the )?onboarding portal"), "the 'Access Onboarding Portal' button").click()
    t.settle()
    t.fill_keycloak_login(t.user, config.password_for(t.user))
    t.signed_in = True
    yield
    assert path_of(t) == APPLICANT_LIST, f"not on the list page {APPLICANT_LIST}"
    t.need(t.control("new onboarding request", "create"), "a button to create a new request")
    for col in ("(?:request )?status", "organi[sz]ation name", "participant type", "request date",
                "last (?:change|update) date", "actions"):
        assert t.has_column(col), f"no column {col!r} in {t.column_headers()}"
    for f in ("(?:request )?status", "organi[sz]ation name"):
        t.need(t.field(f), f"a filter on {f!r}")
    for col in ("organi[sz]ation name", "request date", "last (?:change|update) date"):
        head = t.page.get_by_role("columnheader", name=rx(col)).first
        sortable = head.get_attribute("aria-sort") is not None or head.get_by_role("button").count() > 0
        assert sortable, f"the column {col!r} cannot be sorted"


@check("SIMPL-22676_AC3")
def eye_icon(t, c):
    std(c)
    req(c)
    t.to_request_list()
    yield
    row = t.rows(c.orgs["R1"]).first
    heads = t.column_headers()
    idx = [i for i, h in enumerate(heads) if re.search("actions", h, re.I)]
    assert idx, f"no Actions column in {heads}"
    cell = row.get_by_role("cell").nth(idx[0])
    ctl = cell.get_by_role("link").or_(cell.get_by_role("button"))
    assert ctl.count(), "no icon in the Actions column"
    ctl.first.click()
    t.settle()
    yield
    assert path_of(t) == f"{APPLICANT_LIST}/{rid(c)}", f"not on the detail page ({t.page.url})"


@check("SIMPL-22676_AC4")
def legacy_additional(t, c):
    t.ensure()
    yield
    t.open("/onboarding/application/additional-request")
    yield
    assert path_of(t) == APPLICANT_LIST, f"the legacy page does not redirect to {APPLICANT_LIST} ({t.page.url})"


@check("SIMPL-22676_AC5")
def foreign_request(t, c):
    std(c)
    req(c, "applicant2", "R2")
    t.ensure()
    yield
    t.open(f"{APPLICANT_LIST}/{rid(c, 'R2')}")
    yield
    # D6: an applicant gets 404 for another applicant's request and for an unknown one, so a
    # 'does not exist' page is accepted next to the criterion's 'no permission' page.
    denied = rx("permission", "not allowed", "access denied", "not authori[sz]ed", "does not exist", "not found")
    t.see(denied, "no page stating that the user may not see another applicant's request")
    t.not_see(c.orgs["R2"])
    t.open(f"{APPLICANT_LIST}/{uuid.uuid4()}")
    t.see(denied,
          "no permission page for a request that does not exist")


@check("SIMPL-23304_AC2")
def legacy_request_visitor(t, c):
    yield
    t.open("/onboarding/application/request")
    yield
    assert t.on_keycloak() and t.keycloak_form_visible(), "the legacy page does not lead to the Keycloak login page"


@check("SIMPL-23304_AC3")
def legacy_request_existing(t, c):
    std(c)
    req(c)
    t.ensure()
    yield
    t.open("/onboarding/application/request")
    yield
    mine = {r["id"] for r in domain.all_requests(user=t.user)}
    tail = path_of(t).rsplit("/", 1)[-1]
    assert path_of(t).startswith(APPLICANT_LIST + "/") and tail in mine, \
        f"not redirected to the details of my request ({t.page.url})"


@check("SIMPL-23304_AC4")
def legacy_request_new(t, c):
    std(c)
    t.ensure()
    yield
    t.open("/onboarding/application/request")
    yield
    assert_creation_form(t)


@check("SIMPL-24286_AC2")
def ptypes_from_templates(t, c):
    std(c)
    yield
    to_create_form(t)
    yield
    sel = t.need(t.field("participant type"), "the participant type field")
    shown = {o.strip() for o in sel.locator("option").all_inner_texts()}
    with_tpl = {PT[(tpl.get("participantType") or {}).get("value")] for tpl in domain.list_templates()}
    listed = {s for s in shown if s in PT.values()}
    assert listed == with_tpl, f"participant types listed {sorted(listed)}, with a template {sorted(with_tpl)}"


@check("SIMPL-256_AC1", "SIMPL-5698_AC1")
def procedure_summary(t, c):
    std(c)
    to_create_form(t)
    yield
    t.field("participant type").first.select_option(label="Consumer")
    t.settle()
    yield
    tpl = domain.template_for("CONSUMER")
    text = t.main_text()
    shown = [d["name"] for d in tpl["documentTemplates"] if d["name"] in text]
    instr = tpl.get("applicationInstructions") or ""
    assert shown or (instr and instr in text), \
        "selecting the participant type shows nothing of its onboarding procedure template (documents, instructions)"


@check("SIMPL-5698_AC2")
def created_with_docs(t, c):
    std(c)
    to_create_form(t)
    org = new_org(c)
    yield
    create_via_form(t, org)
    track(c, org, t.user)
    upload_in_row(t, doc_row(t, "Main document"), "minimal.pdf", domain.fixture_bytes("minimal.pdf"))
    yield
    found = find_org(org)
    assert found, "the request was not created"
    doc = domain.document(domain.request_body(found[0]["id"]), "Main document")
    assert doc.get("hasContent"), "the document was not stored with the request"


@check("SIMPL-5698_AC3")
def submit_blocked(t, c):
    std(c)
    org = req(c)
    yield
    t.open_request(org)
    btn = t.button("submit", exact=True)
    if t.visible(btn, 2000) and btn.first.is_enabled():
        t._dialog_action = "accept"
        btn.first.click()
        t.settle()
        modal = t.page.get_by_role("dialog").or_(t.page.get_by_role("alertdialog"))
        if t.visible(modal, 1000):
            ok = modal.first.get_by_role("button", name=rx("confirm", "yes", "ok", "submit", "proceed"))
            if ok.count():
                ok.last.click()
                t.settle()
    yield
    assert domain.status_of(rid(c)) == "IN_PROGRESS", "the request was submitted without its required documents"


@check("SIMPL-5698_AC4")
def submit_confirmation(t, c):
    std(c)
    org = req(c)
    run(c, 'Given "applicant1" has uploaded the mandatory documents of "R1"')
    t.open_request(org)
    yield
    t.click_expect_prompt(t.need(t.button("submit", exact=True), "the 'Submit' button"), True, "submit")
    yield
    t.see(rx("success", "submitted"), "no confirmation that the request was created and submitted")
    assert domain.status_of(rid(c)) != "IN_PROGRESS", "the request was not submitted"


@check("SIMPL-5698_AC5")
def no_procedure(t, c):
    std(c)
    run(c, "Given a free participant type without a template")
    to_create_form(t)
    org = new_org(c)
    yield
    t.field("participant type").first.select_option(label=PT[c.free_ptype])
    t.field("organi[sz]ation name").first.fill(org)
    mail = t.field("contact e-?mail")
    if mail.count():
        mail.first.fill("contact@example.org")
    t.settle()
    yield
    t.see("No onboarding procedure is defined for the selected participant type at the moment")
    btn = t.button("submit", "create", exact=True)
    if btn.count() and btn.first.is_enabled():
        btn.first.click()
        t.settle()
    assert not find_org(org), "a request was created for a participant type without a procedure"


# ============================================================================ applicant summary pages (263, 264, 266, 4637, 4699)

@check("SIMPL-263_AC1", "SIMPL-264_AC1", "SIMPL-266_AC1")
def summary_page(t, c):
    std(c)
    org = req(c)
    yield
    t.to_request_list()
    yield
    assert t.visible(t.rows(org)), "the status summary page does not list the request"
    assert t.has_column("status"), "the summary page has no status"


def listed_status(t, c, status):
    t.to_request_list()
    row = t.rows(c.orgs["R1"])
    assert t.visible(row), "the request is not listed"
    assert rx(LABELS[status], exact=False).search(row.first.inner_text()), \
        f"the request is not shown as {LABELS[status]!r} (D28): {row.first.inner_text()!r}"


@check("SIMPL-263_AC2")
def status_in_progress(t, c):
    std(c)
    req(c)
    yield
    yield
    listed_status(t, c, "IN_PROGRESS")


@check("SIMPL-264_AC2")
def status_approved(t, c):
    std(c)
    req(c, status="APPROVED")
    yield
    yield
    listed_status(t, c, "APPROVED")


@check("SIMPL-266_AC2")
def status_rejected(t, c):
    std(c)
    req(c, status="REJECTED")
    yield
    t.to_request_list()
    t.page.reload()
    t.settle()
    yield
    listed_status(t, c, "REJECTED")


@check("SIMPL-263_AC3")
def details_in_progress(t, c):
    std(c)
    org = req(c)
    yield
    t.open_request(org)
    yield
    t.see(rx("request date", "submission date"), "no submission (request) date on the detail page (D34)")
    assert TS.search(t.main_text()), "no date is shown"


@check("SIMPL-264_AC3")
def details_approved(t, c):
    std(c)
    org = req(c, status="APPROVED")
    yield
    t.open_request(org)
    yield
    t.status_shown("APPROVED")
    t.see(rx("last update date", "last change date"), "no decision timestamp (D35: lastStatusUpdateTimestamp)")
    assert TS.search(t.main_text()), "no timestamp is shown"
    t.not_see(rx(r"\bnotary1\b"), "the name of the user who approved is shown (D35)")


@check("SIMPL-266_AC3", "SIMPL-4637_AC3", "SIMPL-4699_AC2")
def details_rejected(t, c):
    std(c)
    org = req(c, status="REJECTED")
    yield
    t.open_request(org)
    yield
    t.see(f"Rejected by the test suite {c.rid}", "the rejection cause is not shown")
    assert TS.search(t.main_text()), "no timestamp is shown"


@check("SIMPL-4699_AC1")
def rejected_label(t, c):
    std(c)
    org = req(c, status="REJECTED")
    yield
    t.open_request(org)
    yield
    t.status_shown("REJECTED")


@check("SIMPL-4699_AC3")
def rejection_timestamp(t, c):
    std(c)
    org = req(c, status="REJECTED")
    yield
    t.open_request(org)
    yield
    cause = f"Rejected by the test suite {c.rid}"
    t.see(cause)
    assert near(t.main_text(), cause, TS, 300), "the rejection cause has no timestamp next to it"
    t.not_see(rx(r"\bnotary1\b"), "the name of the user who rejected is shown (D35)")


@check("SIMPL-4637_AC1")
def summary_items(t, c):
    std(c)
    req(c, status="IN_REVIEW")
    desc = notary_adds_document(c)
    revision(c)
    yield
    t.open_request(c.orgs["R1"])
    yield
    t.see("Consumer", "the participant type is not shown")
    t.status_shown("IN_PROGRESS")
    t.see(rx("last update date"), "the last update date is not shown")
    for name in ("Main document", "Extra document", desc):
        t.see(name, f"the document {name!r} is not in the list")
    t.not_see(rx(r"\bCSR\b", "credential"), "a CSR or credential item is shown (D18)")
    t.not_see(rx(r"\bnotary1\b"), "the name of a governance authority user is shown (D35)")


# ============================================================================ comments (4637, 4655, 4690; D25)

@check("SIMPL-4637_AC4", "SIMPL-4690_AC1")
def applicant_comment_box(t, c):
    std(c)
    org = req(c)
    yield
    t.open_request(org)
    yield
    comment_box(t)
    comment_button(t)


@check("SIMPL-4690_AC2", "SIMPL-4655_AC2")
def type_comment(t, c):
    std(c)
    org = req(c, status="IN_REVIEW" if t.user == "notary1" else "IN_PROGRESS")
    t.open_request(org)
    yield
    text = f"Typed comment {c.rid}"
    comment_box(t).fill(text)
    yield
    assert comment_box(t).input_value() == text, "the comment box does not keep the typed text"


def saved_comment(t, c, status, user_shown):
    std(c)
    org = req(c, status=status)
    t.open_request(org)
    yield
    text = f"Comment <b>{c.rid}</b> line"
    add_comment(t, text)
    yield
    shown = t.see(text, "the comment is not shown as plain text (D25)")
    assert near(t.main_text(), text, TS, 300), "the comment has no timestamp"
    if user_shown:
        assert near(t.main_text(), text, rx(rf"\b{t.user}\b"), 300), "the comment does not show my username"
    else:
        box = comment_box(t).bounding_box()
        assert shown.bounding_box()["y"] > box["y"], "the comment is not displayed below the comment box"


@check("SIMPL-4637_AC5")
def comment_timestamp(t, c):
    yield from saved_comment(t, c, "IN_PROGRESS", user_shown=False)


@check("SIMPL-4690_AC3")
def applicant_comment_below(t, c):
    yield from saved_comment(t, c, "IN_PROGRESS", user_shown=False)


@check("SIMPL-4690_AC4")
def applicant_comment_user(t, c):
    yield from saved_comment(t, c, "IN_PROGRESS", user_shown=True)


@check("SIMPL-4655_AC3")
def notary_comment_below(t, c):
    yield from saved_comment(t, c, "IN_REVIEW", user_shown=False)


@check("SIMPL-4655_AC4")
def notary_comment_user(t, c):
    yield from saved_comment(t, c, "IN_REVIEW", user_shown=True)


@check("SIMPL-4655_AC1")
def notary_comment_box(t, c):
    std(c)
    org = req(c, status="IN_REVIEW")
    yield
    t.open_request(org)
    yield
    comment_box(t)


@check("SIMPL-4655_AC5")
def notary_history(t, c):
    std(c)
    req(c, status="IN_REVIEW")
    run(c, 'Given "both1" adds the comment "Other notary %s" to "R1"' % c.rid)
    revision(c)
    comment(c, "applicant1", f"Applicant says {c.rid}")
    run(c, 'Given "applicant1" submits "R1"')
    domain.wait_not_evaluating(rid(c))
    t.open_request(c.orgs["R1"])
    yield
    add_comment(t, f"Mine {c.rid}")
    yield
    for text in (f"Other notary {c.rid}", f"Applicant says {c.rid}", f"Mine {c.rid}"):
        t.see(text, f"the comment history lacks {text!r}")


@check("SIMPL-4690_AC5")
def applicant_history(t, c):
    std(c)
    req(c, status="IN_REVIEW")
    comment(c, "notary1", f"Notary says {c.rid}")
    revision(c)
    t.open_request(c.orgs["R1"])
    yield
    add_comment(t, f"Mine {c.rid}")
    yield
    for text in (f"Notary says {c.rid}", f"Mine {c.rid}"):
        t.see(text, f"the comment history lacks {text!r}")


# ============================================================================ documents (4649, 4650, 4652, 4653, 13256, 13257; D10, D11)

def open_request_document_form(t):
    """Open the form to request documents; a form already shown on the page (its fields
    visible) counts as open, so its own send button is not clicked."""
    if t.visible(t.field("description"), 1500) and t.visible(t.field("mime type"), 500):
        return
    ctl = t.control("request (?:an )?additional document", "add (?:a )?document", "request (?:more )?documents?")
    enabled = [ctl.nth(i) for i in range(ctl.count()) if ctl.nth(i).is_visible() and ctl.nth(i).is_enabled()]
    assert enabled, "no control to request additional documents"
    enabled[0].click()
    t.settle()


@check("SIMPL-4649_AC1", "SIMPL-4649_AC2")
def request_doc_form(t, c):
    std(c)
    org = req(c, status="IN_REVIEW")
    t.open_request(org)
    yield
    open_request_document_form(t)
    yield
    t.need(t.field("description"), "a description field for the requested document")
    t.need(t.field("mime type"), "a MIME type field for the requested document")


@check("SIMPL-4649_AC3")
def request_doc_incomplete(t, c):
    std(c)
    org = req(c, status="IN_REVIEW")
    t.open_request(org)
    open_request_document_form(t)
    before = len(body(c).get("documents") or [])
    yield
    t.field("description").first.fill(f"Only a description {c.rid}")
    send = t.button("request document", "request", "add", "submit", "save", exact=True)
    if send.count() and send.first.is_enabled():
        send.first.click()
        t.settle()
    yield
    assert len(body(c).get("documents") or []) == before, "a document was requested without a MIME type"


@check("SIMPL-13256_AC1")
def popup_hint(t, c):
    std(c)
    org = req(c, status="IN_REVIEW")
    t.open_request(org)
    yield
    open_request_document_form(t)
    yield
    t.see(re.compile(r"request (?:review|revision)\W*(?:button)?.{0,40}allow.{0,30}applicant.{0,30}upload", re.I | re.S),
          "no message that a revision request is needed before the applicant can upload")


@check("SIMPL-13256_AC2")
def row_hint_in_review(t, c):
    std(c)
    req(c, status="IN_REVIEW")
    desc = notary_adds_document(c)
    yield
    t.open_request(c.orgs["R1"])
    yield
    text = doc_row(t, desc).inner_text()
    assert re.search(r"request (?:review|revision)", text, re.I), \
        f"no message next to the document that a revision request is needed: {text!r}"


@check("SIMPL-13256_AC3")
def row_hint_not_uploaded(t, c):
    std(c)
    req(c, status="IN_REVIEW")
    desc = notary_adds_document(c)
    revision(c)
    yield
    t.open_request(c.orgs["R1"])
    yield
    text = doc_row(t, desc).inner_text()
    assert re.search(r"not (?:yet )?(?:been )?uploaded|has not uploaded|no content|awaiting|waiting", text, re.I), \
        f"no message next to the document that the applicant has not uploaded it: {text!r}"


@check("SIMPL-13257_AC1")
def applicant_wait_review(t, c):
    std(c)
    req(c, status="IN_REVIEW")
    desc = notary_adds_document(c)
    yield
    t.open_request(c.orgs["R1"])
    yield
    t.see(re.compile(r"upload.{0,80}(?:after|once|when).{0,40}review", re.I | re.S),
          "no message that the document can be uploaded only after the review")


@check("SIMPL-13257_AC2")
def applicant_can_upload(t, c):
    std(c)
    req(c, status="IN_REVIEW")
    desc = notary_adds_document(c)
    revision(c)
    yield
    t.open_request(c.orgs["R1"])
    yield
    row = doc_row(t, desc)
    assert row.get_by_role("button", name=rx("upload")).or_(row.get_by_role("link", name=rx("upload"))).count() \
        or row.locator("input[type=file]").count(), "the requested document cannot be uploaded"
    assert not re.search(r"after.{0,40}review", t.main_text(), re.I | re.S), "a waiting message is still shown"


@check("SIMPL-4650_AC1", "SIMPL-4650_AC2")
def requested_docs_section(t, c):
    std(c)
    req(c, status="IN_REVIEW")
    desc = notary_adds_document(c)
    revision(c)
    yield
    t.open_request(c.orgs["R1"])
    yield
    row = doc_row(t, desc)
    text = row.inner_text()
    assert "application/pdf" in text or re.search(r"\bpdf\b", text, re.I), f"no expected MIME type: {text!r}"
    assert row.get_by_role("button", name=rx("upload")).count() or row.locator("input[type=file]").count(), \
        "no submission form (upload) for the requested document"


@check("SIMPL-4650_AC3")
def accept_mime(t, c):
    std(c)
    org = req(c)
    t.open_request(org)
    yield
    row = doc_row(t, "Main document")
    ctl = row.get_by_role("button", name=rx("upload"))
    accept = None
    if ctl.count():
        with t.page.expect_file_chooser(timeout=5000) as fc:
            ctl.first.click()
        accept = fc.value.element.get_attribute("accept")
    elif row.locator("input[type=file]").count():
        accept = row.locator("input[type=file]").first.get_attribute("accept")
    yield
    assert accept and "application/pdf" in accept, f"the file picker does not limit files to application/pdf: {accept!r}"


@check("SIMPL-4650_AC4")
def uploaded_shown(t, c):
    std(c)
    org = req(c)
    t.open_request(org)
    yield
    upload_in_row(t, doc_row(t, "Main document"), "minimal.pdf", domain.fixture_bytes("minimal.pdf"))
    yield
    text = doc_row(t, "Main document").inner_text()
    assert "minimal.pdf" in text, f"the attachment name is not shown: {text!r}"
    assert TS.search(text), f"the upload date is not shown: {text!r}"


@check("SIMPL-4650_AC5")
def submit_for_review(t, c):
    std(c)
    org = req(c)
    run(c, 'Given "applicant1" has uploaded the mandatory documents of "R1"')
    t.open_request(org)
    yield
    t.click_expect_prompt(t.need(t.button("submit", exact=True), "the 'Submit' button"), True, "submit")
    yield
    assert domain.status_of(rid(c)) in ("EVALUATING", "IN_REVIEW"), "the documents were not submitted for review"


@check("SIMPL-4650_AC6")
def upload_error(t, c):
    std(c)
    org = req(c)
    t.open_request(org)
    t.fail_api("PATCH", r"/v1/onboardingRequests/[^/]+/documents/?$")
    yield
    upload_in_row(t, doc_row(t, "Main document"), "minimal.pdf", domain.fixture_bytes("minimal.pdf"))
    yield
    t.see("Error uploading file, try again")


@check("SIMPL-4652_AC1", "SIMPL-4653_AC1")
def docs_section(t, c):
    std(c)
    org = req(c, status="IN_REVIEW" if t.user == "notary1" else "IN_PROGRESS")
    yield
    t.open_request(org)
    yield
    t.need(t.page.get_by_role("heading", name=rx("documents")), "a documents section")
    for name in ("Main document", "Extra document"):
        doc_row(t, name)


def download(t, c, status):
    std(c)
    org = req(c, status=status)
    if status == "IN_PROGRESS":
        run(c, 'Given "applicant1" has uploaded the mandatory documents of "R1"')
    t.open_request(org)
    yield
    row = doc_row(t, "Main document")
    ctl = row.get_by_role("button", name=rx("download")).or_(row.get_by_role("link", name=rx("download")))
    assert ctl.count(), "no download link or button for the document"
    with t.page.expect_download(timeout=10000) as dl:
        ctl.first.click()
    c.vars["download"] = dl.value
    yield
    d = c.vars["download"]
    data = open(d.path(), "rb").read()
    assert data == domain.fixture_bytes("minimal.pdf"), "the downloaded file differs from the uploaded one"
    assert d.suggested_filename.lower().endswith(".pdf"), f"the file name {d.suggested_filename!r} is not a PDF"


@check("SIMPL-4652_AC2", "SIMPL-4652_AC3")
def notary_download(t, c):
    yield from download(t, c, "IN_REVIEW")


@check("SIMPL-4653_AC2", "SIMPL-4653_AC3")
def applicant_download(t, c):
    yield from download(t, c, "IN_PROGRESS")


@check("SIMPL-4652_AC4")
def notary_actions(t, c):
    std(c)
    org = req(c, status="IN_REVIEW")
    yield
    t.open_request(org)
    yield
    for name in ("approve", "reject", "request revision"):
        t.need(t.button(name), f"the {name!r} action")
    comment_box(t)
    t.need(t.control("request (?:an )?additional document", "request document", "add (?:a )?document"),
           "a way to ask for more documents")


# ============================================================================ NOTARY list (273-277, 24268; D16, D28, D34)

NOTARY_COLUMNS = ("status", "applicant email", "participant type", "request date")


@check("SIMPL-273_AC1", "SIMPL-274_AC1")
def notary_columns(t, c):
    yield
    t.to_request_list()
    yield
    for col in NOTARY_COLUMNS:
        assert t.has_column(col), f"no column {col!r} in {t.column_headers()}"


@check("SIMPL-273_AC2")
def notary_empty(t, c):
    yield
    t.to_request_list()
    assert t.filter_organisation(f"bt-none-{uuid.uuid4().hex}"), "no organisation filter to reach an empty list"
    yield
    t.see(rx("no (?:onboarding )?requests", "no results", "no data", "nothing found", "no records"),
          "the empty table shows no message")


@check("SIMPL-274_AC2")
def notary_row_data(t, c):
    std(c)
    org = req(c, status="IN_REVIEW")
    yield
    t.to_request_list()
    t.filter_organisation(org)
    yield
    text = t.rows(org).first.inner_text()
    for part in (LABELS["IN_REVIEW"], email_of("applicant1"), "Consumer"):
        assert part in text, f"the row lacks {part!r}: {text!r}"
    assert TS.search(text), f"the row has no request date: {text!r}"


def many(c, count, prefix):
    for i in range(count):
        user = "applicant1" if i % 2 == 0 else "applicant2"
        org = f"{prefix}-{i:02d}"
        resp = domain.create_request(user, org)
        domain.ok(resp, 201)
        c.created_requests.append((resp.json()["id"], user))
        time.sleep(1.1)


@check("SIMPL-274_AC3")
def notary_paging(t, c):
    std(c)
    prefix = domain.org_name(c.rid, "page")
    many(c, 11, prefix)
    t.to_request_list()
    t.filter_organisation(prefix)
    yield
    seen = set(re.findall(re.escape(prefix) + r"-\d\d", t.main_text()))
    c.vars["first_page"] = len(seen)
    nxt = t.need(t.button("next"), "a control to the next page")
    if nxt.is_enabled():
        nxt.click()
        t.settle()
    yield
    seen |= set(re.findall(re.escape(prefix) + r"-\d\d", t.main_text()))
    assert len(seen) == 11, (f"only {len(seen)} of 11 requests can be reached through the pages "
                             f"({c.vars['first_page']} on the first page)")


def sort_by(t, column, direction):
    head = t.page.get_by_role("columnheader", name=rx(column)).first
    for _ in range(3):
        if (head.get_attribute("aria-sort") or "") == direction:
            return
        ctl = head.get_by_role("button")
        (ctl.first if ctl.count() else head).click()
        t.settle()
    sel = t.field("sort")
    if sel.count():
        select_label(sel.first, column)
        return
    raise AssertionError(f"the list cannot be sorted by {column!r} {direction}")


def dated_orgs(t, prefix):
    return re.findall(re.escape(prefix) + r"-\d\d", t.main_text())


@check("SIMPL-275_AC1")
def sort_options(t, c):
    yield
    t.to_request_list()
    yield
    for col in ("request date", "last update date"):
        head = t.page.get_by_role("columnheader", name=rx(col))
        t.need(head, f"the column {col!r}")
        h = head.first
        assert h.get_attribute("aria-sort") is not None or h.get_by_role("button").count() or t.field("sort").count(), \
            f"there is no option to sort by {col!r}"


def sorted_check(t, c, direction, pages=False):
    std(c)
    prefix = domain.org_name(c.rid, "sort")
    many(c, 11 if pages else 3, prefix)
    t.to_request_list()
    t.filter_organisation(prefix)
    yield
    sort_by(t, "request date", direction)
    order = dated_orgs(t, prefix)
    if pages:
        t.need(t.button("next"), "a next page control").first.click()
        t.settle()
        order += dated_orgs(t, prefix)
    yield
    expected = sorted(order, reverse=(direction == "descending"))
    assert order == expected, f"the order {order} is not {direction} by request date"


@check("SIMPL-275_AC2")
def sort_asc(t, c):
    yield from sorted_check(t, c, "ascending")


@check("SIMPL-275_AC3")
def sort_desc(t, c):
    yield from sorted_check(t, c, "descending")


@check("SIMPL-275_AC4")
def sort_pages(t, c):
    yield from sorted_check(t, c, "ascending", pages=True)


@check("SIMPL-276_AC1")
def filter_section(t, c):
    yield
    t.to_request_list()
    yield
    for f in ("organi[sz]ation name", "applicant email", "status"):
        t.need(t.field(f), f"a filter field {f!r}")


def apply_filters(t, status=None, email=None):
    if status:
        t.need(t.field("status"), "the status filter").select_option(label=LABELS[status])
    if email:
        t.need(t.field("applicant email"), "the applicant email filter").fill(email)
    btn = t.button("search", "filter", "apply")
    if btn.count():
        btn.first.click()
    t.settle()


@check("SIMPL-276_AC2")
def filter_status(t, c):
    std(c)
    req(c, status="IN_REVIEW")
    req(c, alias="R2")
    t.to_request_list()
    yield
    apply_filters(t, status="IN_REVIEW")
    yield
    statuses = t.column_values("status")
    assert statuses and all(s == LABELS["IN_REVIEW"] for s in statuses), f"statuses shown: {set(statuses)}"


@check("SIMPL-276_AC3")
def filter_email(t, c):
    std(c)
    req(c, "applicant2", "R2")
    t.to_request_list()
    yield
    apply_filters(t, email=email_of("applicant2"))
    yield
    mails = t.column_values("applicant email")
    assert mails and all(m.lower() == email_of("applicant2").lower() for m in mails), f"e-mails shown: {set(mails)}"


@check("SIMPL-276_AC4")
def filter_both(t, c):
    std(c)
    req(c, "applicant2", "R2", status="IN_REVIEW")
    req(c, "applicant2", "R3")
    t.to_request_list()
    yield
    apply_filters(t, status="IN_REVIEW", email=email_of("applicant2"))
    yield
    text = t.main_text()
    assert c.orgs["R2"] in text and c.orgs["R3"] not in text, "the combined filter does not select exactly the matches"
    statuses, mails = t.column_values("status"), t.column_values("applicant email")
    assert all(s == LABELS["IN_REVIEW"] for s in statuses) and all(
        m.lower() == email_of("applicant2").lower() for m in mails), "a row does not match both filters"


@check("SIMPL-277_AC1", "SIMPL-277_AC2", "SIMPL-24268_AC2")
def notary_row_click(t, c):
    std(c)
    org = req(c)
    yield
    t.open_request(org)
    yield
    t.see(org)
    t.see(rx("request date"))
    t.see(rx("participant type"))


@check("SIMPL-277_AC3")
def notary_detail_fields(t, c):
    std(c)
    org = req(c, status="IN_REVIEW")
    yield
    t.open_request(org)
    yield
    for label in ("applicant email", "participant type", "request date"):
        t.see(rx(label), f"the detail page lacks {label!r}")
    t.see(email_of("applicant1"))
    t.status_shown("IN_REVIEW")


@check("SIMPL-24268_AC1")
def org_column(t, c):
    std(c)
    org = req(c)
    t.to_request_list()
    yield
    assert t.filter_organisation(org), "no organisation name filter"
    yield
    assert t.has_column("organisation name"), "no 'Organisation name' column"
    assert org in t.column_values("organisation name"), "the organisation name is not in the column"


@check("SIMPL-31016_AC1", "SIMPL-31476_AC1")
def contact_email(t, c):
    std(c)
    org = req(c)
    yield
    t.open_request(org)
    yield
    t.see(rx("organi[sz]ation contact e-?mail"), "no 'Organisation contact email' label (D34)")
    t.see(body(c)["contactEmail"], "the contact e-mail is not shown")


# ============================================================================ NOTARY decisions (278, 4697, 6283, 6284; D7, D9, D10)

@check("SIMPL-278_AC1", "SIMPL-4697_AC1")
def decision_buttons(t, c):
    std(c)
    org = req(c, status="IN_REVIEW")
    yield
    t.open_request(org)
    yield
    t.need(t.button("approve", exact=True), "an 'Approve' button")
    t.need(t.button("reject", exact=True), "a 'Reject' button")


@check("SIMPL-278_AC2")
def approve_prompt(t, c):
    std(c)
    org = req(c, status="IN_REVIEW")
    t.open_request(org)
    yield
    t.click_expect_prompt(t.need(t.button("approve", exact=True), "the 'Approve' button"), False, "approve")
    yield
    assert domain.status_of(rid(c)) == "IN_REVIEW", "the request changed without confirmation"


@check("SIMPL-278_AC3")
def approve_done(t, c):
    std(c)
    org = req(c, status="IN_REVIEW")
    t.open_request(org)
    yield
    t.click_expect_prompt(t.need(t.button("approve", exact=True), "the 'Approve' button"), True, "approve")
    yield
    assert domain.status_of(rid(c)) == "APPROVED", "the request was not approved"
    t.status_shown("APPROVED")


def fill_cause(t, cause):
    box = t.field("rejection cause", "reason", "cause")
    if t.visible(box, 1500):
        box.first.fill(cause)
        return True
    return False


@check("SIMPL-278_AC4")
def reject_prompt(t, c):
    std(c)
    org = req(c, status="IN_REVIEW")
    t.open_request(org)
    yield
    fill_cause(t, f"Cause {c.rid}")    # D7: a cause is required
    t.click_expect_prompt(t.need(t.button("reject", exact=True), "the 'Reject' button"), False, "reject")
    yield
    assert domain.status_of(rid(c)) == "IN_REVIEW", "the request changed without confirmation"


@check("SIMPL-4697_AC2", "SIMPL-4697_AC3")
def cause_box(t, c):
    std(c)
    org = req(c, status="IN_REVIEW")
    t.open_request(org)
    yield
    box = t.field("rejection cause", "reason", "cause")
    if not t.visible(box, 1500):
        t.need(t.button("reject", exact=True), "the 'Reject' button").click()
        t.settle()
    yield
    box = t.need(t.field("rejection cause", "reason", "cause"), "a text box for the rejection cause")
    box.fill(f"Cause {c.rid}")
    assert box.input_value() == f"Cause {c.rid}", "the rejection cause cannot be typed"


def reject_via_ui(t, c, cause):
    if not fill_cause(t, cause):
        t.need(t.button("reject", exact=True), "the 'Reject' button").click()
        t.settle()
        assert fill_cause(t, cause), "no text box for the rejection cause"
    t.click_expect_prompt(t.need(t.button("reject", exact=True), "the 'Reject' button"), True, "reject")


@check("SIMPL-4697_AC4")
def reject_done(t, c):
    std(c)
    org = req(c, status="IN_REVIEW")
    t.open_request(org)
    yield
    reject_via_ui(t, c, f"Cause {c.rid}")
    yield
    t.status_shown("REJECTED")
    assert domain.status_of(rid(c)) == "REJECTED", "the request was not rejected"


@check("SIMPL-4697_AC5")
def reject_cause_shown(t, c):
    std(c)
    org = req(c, status="IN_REVIEW")
    t.open_request(org)
    yield
    cause = f"Cause {c.rid}"
    reject_via_ui(t, c, cause)
    t.page.reload()
    t.settle()
    yield
    t.see(cause, "the rejection cause is not shown")
    assert near(t.main_text(), cause, TS, 300), "the rejection cause has no timestamp"


@check("SIMPL-6283_AC1")
def revision_button(t, c):
    std(c)
    org = req(c, status="IN_REVIEW")
    yield
    t.open_request(org)
    yield
    t.need(t.button("request revision"), "a 'Request Revision' button")


@check("SIMPL-6283_AC2")
def revision_prompt(t, c):
    std(c)
    org = req(c, status="IN_REVIEW")
    t.open_request(org)
    yield
    t.click_expect_prompt(t.need(t.button("request revision"), "the 'Request Revision' button"), False, "revision")
    yield
    assert domain.status_of(rid(c)) == "IN_REVIEW", "the request changed without confirmation"


@check("SIMPL-6283_AC3", "SIMPL-6283_AC4")
def revision_done(t, c):
    std(c)
    org = req(c, status="IN_REVIEW")
    t.open_request(org)
    yield
    t.click_expect_prompt(t.need(t.button("request revision"), "the 'Request Revision' button"), True, "revision")
    yield
    assert domain.status_of(rid(c)) == "IN_PROGRESS", "the revision was not requested (D7: IN_REVIEW -> IN_PROGRESS)"
    t.status_shown("IN_PROGRESS")
    feedback = t.page.get_by_role("status").or_(t.page.get_by_role("alert"))
    assert t.visible(feedback, 2000) or t.visible(t.text(rx("revision requested", "success")), 1000), \
        "no feedback confirming the action"


@check("SIMPL-6283_AC5")
def revision_disabled(t, c):
    std(c)
    org = req(c)
    yield
    t.open_request(org)
    yield
    btn = t.need(t.button("request revision"), "the 'Request Revision' button (visible but disabled)")
    assert_enabled(btn, "the 'Request Revision' button", enabled=False)


@check("SIMPL-6283_AC6")
def notary_locked(t, c):
    std(c)
    org = req(c)
    yield
    t.open_request(org)
    yield
    box = t.page.get_by_role("textbox", name=rx("comment"))
    if box.count() and box.first.is_visible():
        assert not box.first.is_enabled() or not t.button("add comment").first.is_enabled(), \
            "the NOTARY can add a comment outside IN_REVIEW"
    req_doc = t.control("request (?:an )?additional document", "request document")
    for i in range(req_doc.count()):
        assert not (req_doc.nth(i).is_visible() and req_doc.nth(i).is_enabled()), \
            "the NOTARY can request a document outside IN_REVIEW"


@check("SIMPL-6284_AC1")
def submit_button(t, c):
    std(c)
    org = req(c)
    yield
    t.open_request(org)
    yield
    t.need(t.button("submit", exact=True), "a 'Submit' button")


@check("SIMPL-6284_AC2")
def submit_prompt(t, c):
    std(c)
    org = req(c)
    run(c, 'Given "applicant1" has uploaded the mandatory documents of "R1"')
    t.open_request(org)
    yield
    t.click_expect_prompt(t.need(t.button("submit", exact=True), "the 'Submit' button"), False, "submit")
    yield
    assert domain.status_of(rid(c)) == "IN_PROGRESS", "the request was submitted without confirmation"


# ============================================================================ deletion (31018, 31019; D13)

def delete_button(t):
    return t.need(t.button("delete", exact=True), "a 'Delete' button")


@check("SIMPL-31018_AC1")
def applicant_delete_enabled(t, c):
    std(c)
    req(c)
    req(c, alias="R2", status="IN_REVIEW")
    yield
    yield
    for alias in ("R1", "R2"):
        t.open_request(c.orgs[alias])
        assert_enabled(delete_button(t), f"'Delete' for {domain.status_of(rid(c, alias))}")


@check("SIMPL-31018_AC2")
def applicant_delete_disabled(t, c):
    std(c)
    req(c, status="APPROVED")
    req(c, alias="R2", status="REJECTED")
    yield
    yield
    for alias in ("R1", "R2"):
        t.open_request(c.orgs[alias])
        assert_enabled(delete_button(t), f"'Delete' for {domain.status_of(rid(c, alias))}", enabled=False)


@check("SIMPL-31019_AC1")
def notary_delete_enabled(t, c):
    std(c)
    req(c, status="APPROVED")
    req(c, alias="R2", status="REJECTED")
    yield
    yield
    for alias in ("R1", "R2"):
        t.open_request(c.orgs[alias])
        assert_enabled(delete_button(t), f"'Delete' for {domain.status_of(rid(c, alias))}")


@check("SIMPL-31019_AC2")
def notary_delete_disabled(t, c):
    std(c)
    req(c)
    req(c, alias="R2", status="IN_REVIEW")
    yield
    yield
    for alias in ("R1", "R2"):
        t.open_request(c.orgs[alias])
        assert_enabled(delete_button(t), f"'Delete' for {domain.status_of(rid(c, alias))}", enabled=False)


def delete_message(t, c, status, message):
    std(c)
    org = req(c, status=status)
    t.open_request(org)
    yield
    text = t.click_expect_prompt(delete_button(t), False, "delete")
    yield
    expected = message.replace("organizationName", org)
    assert re.sub(r"\s+", " ", expected) in re.sub(r"\s+", " ", text), f"the prompt says {text!r}"
    assert domain.get_request(rid(c)).status_code == 200, "the request was deleted without confirmation"


@check("SIMPL-31018_AC3")
def applicant_delete_message(t, c):
    yield from delete_message(t, c, "IN_PROGRESS", "You are about to delete this onboarding request for the "
                              "organisation organizationName. The onboarding request and all the linked documents "
                              "will be deleted. Do you wish to proceed?")


@check("SIMPL-31019_AC4")
def notary_delete_message_approved(t, c):
    yield from delete_message(t, c, "APPROVED", "You are about to delete an onboarding request for an onboarded "
                              "participant. The onboarding request and all the linked documents will be deleted, but "
                              "the participant for the organisation organizationName will keep operating in the data "
                              "space. Do you wish to proceed?")


@check("SIMPL-31019_AC3")
def notary_delete_message_rejected(t, c):
    std(c)
    org = req(c, status="REJECTED")
    t.open_request(org)
    yield
    text = t.click_expect_prompt(delete_button(t), True, "delete")
    yield
    expected = f"You are about to delete a rejected onboarding request for the organisation {org}. Do you wish to proceed?"
    assert expected in re.sub(r"\s+", " ", text), f"the prompt says {text!r}"
    assert not path_of(t).endswith(rid(c)), "still on the details page after the deletion"


def delete_confirm(t, c, status):
    std(c)
    org = req(c, status=status)
    t.open_request(org)
    yield
    t.click_expect_prompt(delete_button(t), True, "delete")
    yield
    assert domain.get_request(rid(c)).status_code == 404, "the request still exists"
    assert t.visible(t.page.get_by_role("table"), 4000) and not path_of(t).endswith(rid(c)), \
        "not redirected to the onboarding request list"


def delete_cancel(t, c, status):
    std(c)
    org = req(c, status=status)
    t.open_request(org)
    yield
    t.click_expect_prompt(delete_button(t), False, "delete")
    yield
    assert domain.get_request(rid(c)).status_code == 200, "the request was deleted"
    assert path_of(t).endswith(rid(c)), "not on the details page any more"


@check("SIMPL-31018_AC4")
def applicant_delete_confirm(t, c):
    yield from delete_confirm(t, c, "IN_PROGRESS")


@check("SIMPL-31018_AC5")
def applicant_delete_cancel(t, c):
    yield from delete_cancel(t, c, "IN_PROGRESS")


@check("SIMPL-31019_AC5")
def notary_delete_confirm(t, c):
    yield from delete_confirm(t, c, "REJECTED")


@check("SIMPL-31019_AC6")
def notary_delete_cancel(t, c):
    yield from delete_cancel(t, c, "APPROVED")


# ============================================================================ creation form details (31308)

@check("SIMPL-31308_AC1")
def contact_field(t, c):
    std(c)
    yield
    to_create_form(t)
    yield
    f = t.need(t.field("organi[sz]ation contact e-?mail"), "an 'Organization contact email' field")
    assert is_required(f), "the contact e-mail field is not mandatory"
    tip = "This email will be used to contact your organisation once onboarded, and can differ from your own account email."
    label = t.text(rx("organi[sz]ation contact e-?mail")).first
    label.hover()
    t.page.wait_for_timeout(500)
    shown = t.visible(t.text(tip), 1500)
    titled = t.page.locator(f"[title*='{tip[:40]}']").count() > 0
    assert shown or titled, "the label has no tooltip with the required message"


@check("SIMPL-31308_AC2")
def submit_enabled(t, c):
    std(c)
    to_create_form(t)
    btn = t.need(t.button("submit", "create", exact=True), "the button that sends the form")
    assert_enabled(btn, "the button before the form is filled", enabled=False)
    yield
    t.field("organi[sz]ation name").first.fill(new_org(c))
    t.field("contact e-?mail").first.fill("contact@example.org")
    t.field("participant type").first.select_option(label="Consumer")
    yield
    assert_enabled(btn, "the button after all mandatory fields are filled")


# ============================================================================ eIDAS (20243, 21599, 21608; D10, D24)

def eidas_setup(c, user, fetched=False):
    std(c)
    run(c, 'Given the template also has an optional eIDAS document "eID document"')
    req(c, user)
    if fetched:
        run(c, f'Given "{user}" has fetched the eIDAS attributes into the document "eID document" of "R1"')


def eidas_values(c):
    vals = []
    for a in c.vars.get("fetched_attributes", []):
        v = a.get("value")
        if isinstance(v, list):
            vals.extend(str(x) for x in v)
        elif v not in (None, ""):
            vals.append(str(v))
    return vals


@check("SIMPL-20243_AC1")
def eidas_row(t, c):
    eidas_setup(c, "applicant1")
    yield
    t.open_request(c.orgs["R1"])
    yield
    doc_row(t, "eID document")


@check("SIMPL-20243_AC2")
def eidas_retrieve_button(t, c):
    eidas_setup(c, "eidas1")
    yield
    t.open_request(c.orgs["R1"])
    yield
    btn = t.need(doc_row(t, "eID document").get_by_role("button", name=rx("retrieve my eidas data")),
                 "the 'Retrieve My eIDAS Data' button")
    assert_enabled(btn, "'Retrieve My eIDAS Data'")


@check("SIMPL-20243_AC3")
def eidas_retrieve(t, c):
    eidas_setup(c, "eidas1")
    t.open_request(c.orgs["R1"])
    yield
    t.need(t.button("retrieve my eidas data"), "the 'Retrieve My eIDAS Data' button").click()
    t.settle(1500)
    yield
    t.need(t.button("view my eidas data"), "the 'View My eIDAS Data' button")
    assert domain.document(body(c), "eID document").get("hasContent"), "the eIDAS data was not fetched"


@check("SIMPL-20243_AC4")
def eidas_view(t, c):
    eidas_setup(c, "eidas1", fetched=True)
    t.open_request(c.orgs["R1"])
    yield
    t.need(t.button("view my eidas data"), "the 'View My eIDAS Data' button").click()
    t.settle()
    yield
    modal = t.need(t.page.get_by_role("dialog"), "a pop-up window")
    text = modal.inner_text()
    vals = eidas_values(c)
    assert vals and any(v in text for v in vals), "the pop-up does not show the eIDAS attributes"


@check("SIMPL-20243_AC5")
def eidas_note(t, c):
    eidas_setup(c, "applicant1")
    yield
    t.open_request(c.orgs["R1"])
    yield
    row = doc_row(t, "eID document")
    assert "Only users authenticated via eIDAS can upload this document." in row.inner_text(), \
        f"the note is missing next to the eIDAS document: {row.inner_text()!r}"


def error_shown(t):
    alert = t.page.get_by_role("alert")
    assert t.visible(alert, 3000) or t.visible(t.text(rx("error", "failed", "could not", "unable", "try again")), 1000), \
        "no error message is displayed"


@check("SIMPL-20243_AC6")
def eidas_retrieve_error(t, c):
    eidas_setup(c, "eidas1")
    run(c, "Given the Tier 1 authentication provider answers HTTP 500 for eIDAS documents")
    t.open_request(c.orgs["R1"])
    yield
    t.need(t.button("retrieve my eidas data"), "the 'Retrieve My eIDAS Data' button").click()
    t.settle(1500)
    yield
    error_shown(t)


@check("SIMPL-20243_AC7")
def eidas_view_error(t, c):
    eidas_setup(c, "eidas1", fetched=True)
    t.open_request(c.orgs["R1"])
    t.fail_api("GET", r"/v1/onboardingRequests/[^/]+/documents/[^/]+/eidasAttributes")
    yield
    t.need(t.button("view my eidas data"), "the 'View My eIDAS Data' button").click()
    t.settle()
    yield
    error_shown(t)


@check("SIMPL-21599_AC1")
def notary_eidas_view(t, c):
    eidas_setup(c, "eidas1", fetched=True)
    run(c, 'Given "eidas1" submits "R1"')
    domain.wait_not_evaluating(rid(c))
    yield
    t.open_request(c.orgs["R1"])
    t.need(t.button("view eidas data"), "a 'View eIDAS Data' button").click()
    t.settle()
    yield
    text = t.need(t.page.get_by_role("dialog"), "a pop-up window").inner_text()
    vals = eidas_values(c)
    assert vals and any(v in text for v in vals), "the pop-up does not show the applicant's eIDAS attributes"


@check("SIMPL-21608_AC4")
def eidas_resume(t, c):
    std(c)
    req(c, "eidas1")
    yield
    t.sign_in()
    yield
    mine = {r["id"] for r in domain.all_requests(user="eidas1")}
    assert path_of(t).rsplit("/", 1)[-1] in mine, f"not redirected to the request details page ({t.page.url})"


# ============================================================================ templates (4746, 4747, 18234, 18911, 8887, 9746; D12, D21)

def tpl_page_free(c, docs=None, codes=None):
    """A new template for a free participant type, through the API."""
    run(c, "Given a free participant type without a template")
    b = domain.template_body(c.free_ptype, docs if docs is not None else [domain.doc_template("Main document")],
                             codes if codes is not None else [])
    resp = domain.ok(domain.api().call("POST", f"{V1}/onboardingProcedureTemplates", user=domain.MANAGER, json=b), 201)
    c.template = resp.json()
    return PT[c.free_ptype]


def ptype_tab(t, label):
    tab = t.page.get_by_role("tab", name=rx(label, exact=True)).or_(
        t.page.get_by_role("link", name=rx(label, exact=True))).or_(t.page.get_by_role("button", name=rx(label, exact=True)))
    return t.need(tab, f"a tab for the participant type {label!r}")


@check("SIMPL-4746_AC1")
def tpl_tabs(t, c):
    std(c)
    yield
    t.to_templates()
    yield
    for label in PT.values():
        ptype_tab(t, label)


@check("SIMPL-4746_AC2", "SIMPL-4746_AC5")
def tpl_tab_content(t, c):
    std(c)
    t.to_templates()
    yield
    ptype_tab(t, "Consumer").click()
    t.settle()
    yield
    t.see("Consumer")
    for name in ("Main document", "Extra document"):
        t.see(name, f"the tab does not show the needed document {name!r}")


@check("SIMPL-4746_AC3")
def tpl_edit_interface(t, c):
    std(c)
    yield
    t.to_templates()
    yield
    t.need(t.template_row("Consumer").get_by_role("link", name=rx("edit")).or_(
        t.template_row("Consumer").get_by_role("button", name=rx("edit"))), "an editing interface for a procedure")


@check("SIMPL-4746_AC4")
def tpl_create_interface(t, c):
    yield
    t.to_templates()
    yield
    t.need(t.control("new template", "create", "define onboarding procedure", "new"), "a creation interface")


def free_tab(t, c):
    run(c, "Given a free participant type without a template")
    t.to_templates()
    ptype_tab(t, PT[c.free_ptype]).click()
    t.settle()


@check("SIMPL-4747_AC1")
def tpl_free_create(t, c):
    yield
    free_tab(t, c)
    yield
    t.need(t.control("define onboarding procedure", "create", "new"), "a creation interface for the participant type")


def start_free_procedure(t, c):
    free_tab(t, c)
    t.need(t.control("define onboarding procedure", "create", "new"), "a creation interface").click()
    t.settle()


@check("SIMPL-4747_AC2", "SIMPL-4747_AC3", "SIMPL-4747_AC4")
def tpl_free_documents(t, c):
    start_free_procedure(t, c)
    yield
    t.need(t.control("add document", "add documents"), "a control to define a document").click()
    t.settle()
    yield
    t.need(t.field("description"), "a description of what the document must contain")
    mime = t.need(t.field("mime type"), "a MIME type select")
    assert "application/pdf" in " ".join(mime.locator("option").all_inner_texts()), "application/pdf is not selectable"


def define_free_procedure(t, c, desc):
    start_free_procedure(t, c)
    t.need(t.control("add document", "add documents"), "a control to define a document").click()
    t.settle()
    t.field("document name", "name").last.fill("Business licence")
    t.field("description").last.fill(desc)
    t.field("mime type").last.select_option(label="application/pdf")
    t.need(t.button("save", "save changes"), "a save button").click()
    t.settle()


@check("SIMPL-4747_AC5")
def tpl_free_saved(t, c):
    yield
    define_free_procedure(t, c, f"Business licence {c.rid}")
    yield
    tpl = domain.template_for(c.free_ptype)
    assert tpl, "no procedure was saved for the participant type"


@check("SIMPL-4747_AC6", "SIMPL-4747_AC7")
def tpl_free_shown(t, c):
    desc = f"Business licence {c.rid}"
    yield
    define_free_procedure(t, c, desc)
    yield
    t.to_templates()
    ptype_tab(t, PT[c.free_ptype]).click()
    t.settle()
    t.see(desc, "the summary does not show the document description")
    t.see("application/pdf", "the summary does not show the MIME type")


@check("SIMPL-18234_AC1")
def instructions_new(t, c):
    yield
    t.to_templates()
    t.need(t.control("new template", "create", "define onboarding procedure"), "the template creation page").click()
    t.settle()
    yield
    f = t.need(t.field("application instructions"), "an application instructions field")
    assert is_multiline(f), "the application instructions field is not a multi-line text area"
    assert not is_required(f), "the application instructions field is mandatory"


@check("SIMPL-18234_AC3")
def instructions_edit(t, c):
    std(c)
    yield
    t.open_template("Consumer")
    yield
    f = t.need(t.field("application instructions"), "an application instructions field")
    assert is_multiline(f) and not is_required(f), "the field is not an optional multi-line text area"


@check("SIMPL-18234_AC2")
def instructions_saved_new(t, c):
    run(c, "Given a free participant type without a template")
    t.to_templates()
    t.need(t.control("new template", "create", "define onboarding procedure"), "the template creation page").click()
    t.settle()
    text = f"Line one {c.rid}\nLine two"
    yield
    t.field("participant type").first.select_option(label=PT[c.free_ptype])
    desc = t.field("description")
    if desc.count():
        desc.first.fill(f"Created through the UI {c.rid}")
    t.field("application instructions").first.fill(text)
    t.need(t.button("save", "save changes"), "the save button").click()
    t.settle()
    yield
    tpl = domain.template_for(c.free_ptype)
    assert tpl and tpl.get("applicationInstructions") == text, f"saved: {tpl and tpl.get('applicationInstructions')!r}"


@check("SIMPL-18234_AC4")
def instructions_saved_edit(t, c):
    std(c)
    t.open_template("Consumer")
    text = f"Updated line {c.rid}\nSecond line"
    yield
    t.field("application instructions").first.fill(text)
    t.need(t.button("save", "save changes"), "the save button").click()
    t.settle()
    yield
    assert domain.template_for("CONSUMER").get("applicationInstructions") == text, "the instructions were not saved"


@check("SIMPL-18234_AC5")
def instructions_warning(t, c):
    std(c)
    t.open_template("Consumer")
    yield
    open_documents(t)
    yield
    t.see("Make sure the application instructions info accurately explains the required documents and rules "
          "defined in this section.")


@check("SIMPL-18234_AC6")
def instructions_detail(t, c):
    std(c)
    yield
    t.open_template("Consumer")
    yield
    text = domain.template_for("CONSUMER")["applicationInstructions"]
    f = t.field("application instructions")
    assert (f.count() and f.first.input_value() == text) or t.visible(t.text(text), 1000), \
        "the application instructions are not shown"


@check("SIMPL-18329_AC1")
def instructions_applicant(t, c):
    std(c)
    org = req(c)
    yield
    t.open_request(org)
    yield
    t.see(f"Upload the main document ({c.rid}).", "the onboarding instructions are not displayed")


@check("SIMPL-18911_AC1")
def doc_linked_rule(t, c):
    std(c)
    run(c, 'Given the template has a presence check rule "P1" on "Main document" that is required and not for approval')
    t.open_template("Consumer")
    open_documents(t)
    yield
    edit = t.control("edit documents")
    if t.visible(edit, 1000):
        edit.first.click()
        t.settle()
    name_box = t.page.get_by_role("textbox").filter(has_text="")
    rm = t.button("delete", "remove", "trash")
    t.need(rm, "a control to delete a document template")
    # The first document template is 'Main document' (standard template order).
    rm.first.click()
    t.settle()
    save = t.button("save", "save changes")
    if save.count() and save.first.is_enabled():
        save.first.click()
        t.settle()
    yield
    t.see(re.compile(r"(?:cannot|can't|can not|not) be (?:deleted|removed).{0,80}rules?|linked to (?:one or more )?"
                     r"(?:validation )?rules?|rules? (?:still )?uses? the (?:removed )?document", re.I | re.S),
          "no message that the document is linked to validation rules")
    names = [d["name"] for d in domain.template_for("CONSUMER")["documentTemplates"]]
    assert "Main document" in names, "the linked document template was deleted"


@check("SIMPL-8887_AC1")
def doc_name_new(t, c):
    std(c)
    t.open_template("Consumer")
    open_documents(t)
    yield
    edit = t.control("edit documents")
    if t.visible(edit, 1000):
        edit.first.click()
    t.need(t.control("add documents?", "add document template"), "a control to add a document template").click()
    t.settle()
    user_upload = t.page.get_by_role("menuitem", name=rx("user upload")).or_(
        t.page.get_by_role("option", name=rx("user upload")))
    if t.visible(user_upload, 800):
        user_upload.first.click()
        t.settle()
    yield
    names = t.field("document name", "name")
    t.need(names, "a name field for the document template")
    assert is_required(names.last), "the name of a new document template is not mandatory"


@check("SIMPL-8887_AC2")
def doc_name_edit(t, c):
    std(c)
    t.open_template("Consumer")
    open_documents(t)
    yield
    edit = t.control("edit documents")
    if t.visible(edit, 1000):
        edit.first.click()
        t.settle()
    yield
    names = t.field("document name", "name")
    t.need(names, "a name field of an existing document template")
    first = names.first
    assert first.is_editable() and is_required(first), "the name of a document template is not editable and mandatory"


@check("SIMPL-8887_AC3")
def doc_names_listed(t, c):
    std(c)
    t.open_template("Consumer")
    yield
    open_documents(t)
    yield
    text = t.main_text()
    values = " ".join(t.page.get_by_role("textbox").evaluate_all("els => els.map(e => e.value)"))
    for name in ("Main document", "Extra document"):
        assert name in text or name in values, f"the document template {name!r} is not listed by name"


@check("SIMPL-9746_AC1")
def unit_select(t, c):
    run(c, "Given a free participant type without a template")
    t.to_templates()
    yield
    t.need(t.control("define onboarding procedure"), "the 'Define Onboarding Procedure' button").click()
    t.settle()
    yield
    unit = t.need(t.field("unit", "time unit"), "a time unit select")
    opts = " ".join(unit.locator("option").all_inner_texts()).lower()
    assert "hour" in opts and "day" in opts, f"the units offered are {opts!r}"
    assert is_required(unit), "the time unit is not mandatory"


@check("SIMPL-9746_AC2")
def timeframe_saved(t, c):
    std(c)
    t.open_template("Consumer")
    yield
    t.need(t.field("expiration timeframe"), "the expiration timeframe field").fill("5")
    unit = t.field("unit", "time unit")
    if not unit.count():
        unit = t.field("expiration timeframe").locator("xpath=following::select[1]")
    select_label(unit.first, "day")
    t.need(t.button("save", "save changes"), "the save button").click()
    t.settle()
    yield
    tpl = domain.template_for("CONSUMER")
    assert (tpl.get("expirationTimeframe"), tpl.get("expirationTimeframeTimeUnit")) == (5, "DAY"), \
        f"saved {tpl.get('expirationTimeframe')} {tpl.get('expirationTimeframeTimeUnit')}"


@check("SIMPL-9746_AC3")
def timeframe_shown(t, c):
    std(c)
    yield
    t.open_template("Consumer")
    yield
    text = t.main_text()
    f = t.field("expiration timeframe")
    val = f.first.input_value() if f.count() else ""
    assert re.search(r"1000\s*years?", text, re.I) or (val == "1000" and re.search(r"years?", text, re.I)), \
        "the timeframe with its unit is not shown"


# ============================================================================ identity attributes (8227, 8228; D17)

def attr_popup(t):
    t.need(t.button("add attribute"), "the 'Add Attribute' button").click()
    t.settle()
    return t.need(t.page.get_by_role("dialog"), "a pop-up window with identity attributes")


@check("SIMPL-8227_AC1")
def tpl_attrs_empty(t, c):
    label = tpl_page_free(c)
    t.open_template(label)
    yield
    open_identity_attributes(t)
    yield
    t.need(t.button("edit attributes"), "the 'Edit Attributes' button")
    for code in domain.identity_codes():
        t.not_see(rx(rf"\b{re.escape(code)}\b"))


@check("SIMPL-8227_AC2")
def tpl_attrs_edit(t, c):
    label = tpl_page_free(c)
    t.open_template(label)
    open_identity_attributes(t)
    yield
    t.need(t.button("edit attributes"), "the 'Edit Attributes' button").click()
    t.settle()
    yield
    t.need(t.button("add attribute"), "the 'Add Attribute' button")


@check("SIMPL-8227_AC3")
def tpl_attrs_popup(t, c):
    label = tpl_page_free(c)
    t.open_template(label)
    open_identity_attributes(t)
    t.need(t.button("edit attributes"), "the 'Edit Attributes' button").click()
    yield
    modal = attr_popup(t)
    yield
    assert any(code in modal.inner_text() for code in domain.identity_codes()), "the pop-up lists no identity attributes"


@check("SIMPL-8227_AC4")
def tpl_attrs_add(t, c):
    label = tpl_page_free(c)
    t.open_template(label)
    open_identity_attributes(t)
    t.need(t.button("edit attributes"), "the 'Edit Attributes' button").click()
    modal = attr_popup(t)
    code = domain.identity_codes()[0]
    yield
    modal.get_by_text(code, exact=True).first.click()
    modal.get_by_role("button", name=rx("add")).first.click()
    t.settle()
    assert not t.page.get_by_role("dialog").count(), "the pop-up did not close"
    t.see(code)
    t.need(t.button("save"), "the SAVE button").click()
    t.settle()
    yield
    codes = [a.get("code") for a in domain.get_template(c.template["id"]).get("identityAttributes") or []]
    assert code in codes, f"the template's identity attributes are {codes}"


@check("SIMPL-8227_AC5")
def tpl_attrs_remove(t, c):
    code = domain.identity_codes()[0]
    label = tpl_page_free(c, codes=[code])
    t.open_template(label)
    open_identity_attributes(t)
    yield
    t.need(t.button("edit attributes"), "the 'Edit Attributes' button").click()
    row = t.rows(code)
    trash = row.get_by_role("button", name=rx("delete", "remove", "trash"))
    t.need(trash, "a trash icon for the attribute").click()
    t.need(t.button("save"), "the SAVE button").click()
    t.settle()
    yield
    codes = [a.get("code") for a in domain.get_template(c.template["id"]).get("identityAttributes") or []]
    assert code not in codes, "the attribute is still linked"
    t.need(t.button("edit attributes"), "the read-only state with the 'Edit attributes' button")


def req_attrs(c, codes, status="IN_REVIEW"):
    std(c)
    run(c, 'Given the template has the identity attributes "%s"' % ",".join(codes))
    req(c, status=status)


@check("SIMPL-8228_AC1")
def req_recap(t, c):
    code = domain.identity_codes()[0]
    req_attrs(c, [code], status="IN_PROGRESS")
    t.open_request(c.orgs["R1"])
    yield
    tab = t.tab("recap")
    if t.visible(tab, 1500):
        tab.first.click()
        t.settle()
    yield
    t.see(rx(rf"\b{re.escape(code)}\b"), "the default identity attribute is not in the overview")


@check("SIMPL-8228_AC2")
def req_attr_popup(t, c):
    codes = domain.identity_codes()
    req_attrs(c, [codes[0]])
    t.open_request(c.orgs["R1"])
    open_identity_attributes(t)
    yield
    modal = attr_popup(t)
    yield
    text = modal.inner_text()
    assert codes[1] in text, "the pop-up does not list the unassigned attributes"
    assert not re.search(rf"\b{re.escape(codes[0])}\b", text), "the pop-up lists an attribute already assigned"


def add_attr_to_request(t, c, code):
    open_identity_attributes(t)
    modal = attr_popup(t)
    modal.get_by_text(code, exact=True).first.click()
    modal.get_by_role("button", name=rx("add")).first.click()
    t.settle()


@check("SIMPL-8228_AC3")
def req_attr_add(t, c):
    codes = domain.identity_codes()
    req_attrs(c, [codes[0]])
    t.open_request(c.orgs["R1"])
    yield
    add_attr_to_request(t, c, codes[1])
    yield
    t.see(rx(rf"\b{re.escape(codes[1])}\b"), "the new attribute is not in the list")


@check("SIMPL-8228_AC4")
def req_attr_save(t, c):
    codes = domain.identity_codes()
    req_attrs(c, [codes[0]])
    t.open_request(c.orgs["R1"])
    yield
    add_attr_to_request(t, c, codes[1])
    t.need(t.button("save"), "the SAVE button").click()
    t.settle()
    yield
    run(c, 'Then "R1" has the identity attributes "%s,%s"' % (codes[0], codes[1]))


@check("SIMPL-8228_AC5")
def req_attr_remove(t, c):
    codes = domain.identity_codes()
    req_attrs(c, codes[:2])
    t.open_request(c.orgs["R1"])
    open_identity_attributes(t)
    yield
    trash = t.rows(codes[1]).get_by_role("button", name=rx("delete", "remove", "trash"))
    t.need(trash, "a trash icon for the attribute").click()
    t.need(t.button("save"), "the SAVE button").click()
    t.settle()
    yield
    run(c, 'Then "R1" has the identity attributes "%s"' % codes[0])


@check("SIMPL-8228_AC6")
def approve_no_attrs(t, c):
    std(c)
    run(c, "Given the template has no identity attributes")
    req(c, status="IN_REVIEW")
    t.open_request(c.orgs["R1"])
    yield
    text = t.click_expect_prompt(t.need(t.button("approve", exact=True), "the 'Approve' button"), False, "approve")
    yield
    assert re.search(r"without (?:any )?identity attributes", text + " " + t.main_text(), re.I), \
        "no warning that the participant will be onboarded without identity attributes"


@check("SIMPL-8228_AC7")
def approve_invalid_attrs(t, c):
    codes = domain.identity_codes()
    req_attrs(c, codes[:2])
    catalogue = stubs.get_json("/sap/identityAttributes")
    if isinstance(catalogue, list):
        reduced = [a for a in catalogue if (a if isinstance(a, str) else a.get("code")) != codes[1]]
    else:
        key = next(k for k in ("content", "identityAttributes", "items") if k in catalogue)
        reduced = dict(catalogue)
        reduced[key] = [a for a in catalogue[key] if (a if isinstance(a, str) else a.get("code")) != codes[1]]
    mid = stubs.respond("GET", "/sap/identityAttributes", 200, reduced)
    c.cleanup_first.append(lambda: stubs.remove_mapping(mid))
    t.open_request(c.orgs["R1"])
    yield
    text = t.click_expect_prompt(t.need(t.button("approve", exact=True), "the 'Approve' button"), False, "approve")
    yield
    whole = text + " " + t.main_text()
    assert re.search(rf"Attributes?\s+{re.escape(codes[1])}.{{0,40}}no longer valid for this data space", whole, re.S), \
        "no warning that the disabled attribute is no longer valid"
    assert "Do you wish to continue without these attributes" in whole, "the warning does not ask to continue"


# ============================================================================ rules (7923, 10511, 8500, 20250, 20516, 20517, 8226; D8, D24)

def rules_page(t, c, rules=()):
    std(c)
    for alias in rules:
        run(c, f'Given the template has a presence check rule "{alias}" on "Main document" that is required and not for approval')
    t.open_rules("Consumer")


def edit_rules(t):
    t.need(t.control("edit rules"), "the 'Edit Rules' button").click()
    t.settle()


@check("SIMPL-10511_AC1", "SIMPL-7923_AC1")
def no_rules_msg(t, c):
    std(c)
    yield
    t.open_rules("Consumer")
    yield
    t.see("No rules have been created")


@check("SIMPL-10511_AC2", "SIMPL-7923_AC2")
def rules_listed(t, c):
    std(c)
    run(c, 'Given the template has a presence check rule "P1" on "Main document" that is required and not for approval')
    yield
    t.open_rules("Consumer")
    yield
    t.see(f"Rule P1 {c.rid}", "the created rule is not listed")


@check("SIMPL-10511_AC3", "SIMPL-7923_AC3")
def rules_need_docs(t, c):
    label = tpl_page_free(c, docs=[])
    yield
    t.open_rules(label)
    yield
    text = t.main_text()
    lines = [ln for ln in re.split(r"[\n.]", text) if re.search(r"rule", ln, re.I) and re.search(r"document", ln, re.I)
             and re.search(r"\b(no|cannot|can't|not|without|first)\b", ln, re.I)]
    assert lines, "no message that rules cannot be created without documents"


@check("SIMPL-10511_AC4", "SIMPL-7923_AC4")
def edit_rules_button(t, c):
    std(c)
    yield
    t.open_rules("Consumer")
    yield
    t.need(t.control("edit rules"), "an 'Edit Rules' button")


def new_rule_control(t, kind):
    return t.control(rf"(?:new |create |add )?{kind}(?: check)?(?: rule)?")


@check("SIMPL-10511_AC5")
def presence_create_button(t, c):
    rules_page(t, c)
    yield
    edit_rules(t)
    yield
    t.need(new_rule_control(t, "presence"), "a button to create a Presence Check Rule")


@check("SIMPL-7923_AC5")
def content_create_button(t, c):
    rules_page(t, c)
    yield
    edit_rules(t)
    yield
    t.need(new_rule_control(t, "content"), "a button to create a Content Check Rule")


RULE_FIELDS = ("rule name|name", "rule description|description", "document", "enabled", "required",
               "auto ?approv|for approval")


def assert_fields(t, fields):
    for f in fields:
        t.need(t.page.get_by_label(re.compile(f, re.I)), f"a field {f!r}")


@check("SIMPL-10511_AC6")
def presence_fields(t, c):
    rules_page(t, c)
    edit_rules(t)
    yield
    t.need(new_rule_control(t, "presence"), "a button to create a Presence Check Rule").click()
    t.settle()
    yield
    assert_fields(t, RULE_FIELDS)


@check("SIMPL-7923_AC6")
def content_fields(t, c):
    rules_page(t, c)
    edit_rules(t)
    yield
    t.need(new_rule_control(t, "content"), "a button to create a Content Check Rule").click()
    t.settle()
    yield
    assert_fields(t, RULE_FIELDS + ("endpoint|url|uri",))


@check("SIMPL-10511_AC7", "SIMPL-7923_AC7")
def rule_update_form(t, c):
    rules_page(t, c, rules=("P1",))
    yield
    edit_rules(t)
    yield
    name = t.need(t.page.get_by_label(re.compile("rule name|name", re.I)), "the rule name field")
    assert name.is_editable(), "the rule name cannot be modified"
    rtype = t.page.get_by_label(re.compile("rule type|type", re.I))
    for i in range(rtype.count()):
        assert not rtype.nth(i).is_editable() if rtype.nth(i).evaluate("e => 'readOnly' in e && e.tagName==='INPUT'") \
            else not rtype.nth(i).is_enabled(), "the rule type can be modified"


@check("SIMPL-10511_AC8", "SIMPL-7923_AC8")
def rule_save_changes(t, c):
    rules_page(t, c, rules=("P1",))
    edit_rules(t)
    yield
    new_name = f"Renamed {c.rid}"
    t.page.get_by_label(re.compile("rule name|name", re.I)).first.fill(new_name)
    kind = "content" if "7923" in c.scenario.name else "presence"
    t.need(new_rule_control(t, kind), f"a button to create a {kind} rule").click()
    t.settle()
    t.page.get_by_label(re.compile("rule name|name", re.I)).last.fill(f"Added {c.rid}")
    t.page.get_by_label(re.compile("rule description|description", re.I)).last.fill("Added through the UI")
    if kind == "content":
        t.page.get_by_label(re.compile("endpoint|url|uri", re.I)).last.fill(config.VALIDATION_URI_BASE + "/" + c.rid)
    t.need(t.button("save changes"), "the 'Save Changes' button").click()
    t.settle()
    yield
    names = {r["name"] for r in domain.rules_of(c.template["id"])}
    assert new_name in names and f"Added {c.rid}" in names, f"rules after saving: {sorted(names)}"


def composite_page(t, c, children=("Main document", "Extra document")):
    std(c)
    run(c, 'Given the template has a composite rule "C1" with the strategy "ALL" over presence checks on "%s" and "%s" '
           'that is required and not for approval' % children)
    t.open_rules("Consumer")


@check("SIMPL-8500_AC1", "SIMPL-8500_AC2")
def composite_expand(t, c):
    composite_page(t, c)
    yield
    t.need(t.control(f"Rule C1 {c.rid}"), "the composite rule preview title").click()
    t.settle()
    yield
    for i in (1, 2):
        t.see(f"Rule C1-child{i} {c.rid}", "the child rules are not shown")


@check("SIMPL-8500_AC3")
def composite_heading(t, c):
    composite_page(t, c)
    yield
    edit_rules(t)
    yield
    assert_fields(t, ("rule name|name", "rule description|description", "enabled", "required", "auto ?approv|for approval"))


def edit_composite(t, c):
    composite_page(t, c)
    edit_rules(t)
    t.need(t.control(f"Rule C1 {c.rid}"), "the composite rule").first.click()
    t.settle()


@check("SIMPL-8500_AC4")
def composite_child_edit(t, c):
    edit_composite(t, c)
    yield
    child = f"Rule C1-child1 {c.rid}"
    t.need(t.page.get_by_role("button", name=rx("edit")).or_(t.control(child)), "the edit icon of a child rule").first.click()
    t.settle()
    yield
    values = t.page.get_by_role("textbox").evaluate_all("els => els.map(e => e.value)")
    assert child in values, "the child rule is not in edit mode"
    sel = t.page.locator("[aria-current='true'], [aria-current='page'], [aria-selected='true']").filter(has_text=child)
    assert sel.count(), "the side menu does not highlight the selected child rule"


@check("SIMPL-8500_AC5")
def composite_add_child(t, c):
    edit_composite(t, c)
    yield
    t.need(t.control("add child"), "the 'add child rule' control").click()
    t.settle()
    yield
    for kind in ("presence", "content", "composite"):
        t.see(rx(kind), f"a child rule of type {kind.upper()} cannot be added")


@check("SIMPL-8500_AC6")
def composite_remove_child(t, c):
    edit_composite(t, c)
    yield
    trash = t.button("delete", "remove", "trash")
    t.need(trash, "a trash icon for a child rule")
    text = t.click_expect_prompt(trash.first, False, "remove child")
    yield
    assert text is not None, "no confirmation for the removal of the child rule"


def composite_error(t, c, field_pattern):
    edit_composite(t, c)
    yield
    f = t.need(t.page.get_by_label(re.compile(field_pattern, re.I)), f"the field {field_pattern!r}")
    f.fill("")
    f.blur()
    t.settle(300)
    yield
    invalid = t.page.locator("[aria-invalid='true']")
    assert invalid.count() or t.visible(t.text(rx("required", "invalid", "error")), 1000), "the error is not highlighted"
    assert_enabled(t.need(t.button("save changes", "save"), "the save button"), "the save button", enabled=False)


@check("SIMPL-8500_AC7")
def composite_presence_error(t, c):
    yield from composite_error(t, c, "rule name|name")


@check("SIMPL-8500_AC8")
def composite_content_error(t, c):
    yield from composite_error(t, c, "endpoint|url|uri")


@check("SIMPL-8500_AC9")
def composite_too_few(t, c):
    edit_composite(t, c)
    yield
    trash = t.need(t.button("delete", "remove", "trash"), "a trash icon for a child rule")
    t.click_expect_prompt(trash, True, "remove child")
    yield
    assert t.page.locator("[aria-invalid='true']").count() or t.visible(t.text(rx("at least two", "at least 2", "two child")), 1500), \
        "no error for a composite rule with fewer than two children"
    assert_enabled(t.need(t.button("save changes", "save"), "the save button"), "the save button", enabled=False)


@check("SIMPL-8500_AC10")
def composite_depth(t, c):
    std(c)
    run(c, 'When "manager1" creates a composite rule "Deep %s" nested 3 levels deep' % c.rid)
    t.open_rules("Consumer")
    edit_rules(t)
    yield
    deepest = t.control(f"Deep {c.rid}")
    t.need(deepest, "the nested composite rule").last.click()
    t.settle()
    yield
    adds = t.control("add child")
    enabled = [i for i in range(adds.count()) if adds.nth(i).is_visible() and adds.nth(i).is_enabled()]
    assert len(enabled) < adds.count() or not adds.count(), "a child rule can still be added at the maximum depth"


@check("SIMPL-8500_AC11")
def composite_save(t, c):
    edit_composite(t, c)
    yield
    t.page.get_by_label(re.compile("rule description|description", re.I)).first.fill(f"Changed {c.rid}")
    t.need(t.button("save changes"), "the 'Save Changes' button").click()
    t.settle()
    yield
    descs = {r.get("description") for r in domain.rules_of(c.template["id"])}
    assert f"Changed {c.rid}" in descs, "the composite rule was not saved"
    t.need(t.control("edit rules"), "the read-only state (with 'Edit Rules')")


@check("SIMPL-8500_AC12")
def composite_fields(t, c):
    rules_page(t, c)
    edit_rules(t)
    yield
    t.need(new_rule_control(t, "composite"), "a button to create a COMPOSITE rule").click()
    t.settle()
    yield
    assert_fields(t, ("rule name|name", "rule description|description", "enabled", "required", "auto ?approv|for approval"))


def add_rules_menu(t):
    edit_rules(t)
    t.need(t.control("add rules?"), "the 'Add Rules' button").click()
    t.settle()


def menu_item(t, name):
    return (t.page.get_by_role("menuitem", name=rx(name)).or_(t.page.get_by_role("option", name=rx(name)))
            .or_(t.page.get_by_role("button", name=rx(name))).or_(t.page.get_by_role("link", name=rx(name))))


def eidas_doc(c):
    run(c, 'Given the template also has an optional eIDAS document "eID document"')


@check("SIMPL-20250_AC1", "SIMPL-20250_AC3")
def eidas_rule_item(t, c):
    rules_page(t, c)
    eidas_doc(c)
    t.open_rules("Consumer")
    yield
    add_rules_menu(t)
    yield
    item = t.need(menu_item(t, "eidas rule"), "the item 'eIDAS rule'")
    assert item.is_enabled() and item.get_attribute("aria-disabled") != "true", "the item 'eIDAS rule' is not clickable"


@check("SIMPL-20250_AC2")
def eidas_rule_disabled(t, c):
    rules_page(t, c)
    yield
    add_rules_menu(t)
    yield
    item = t.need(menu_item(t, "eidas rule"), "the item 'eIDAS rule'")
    assert not item.is_enabled() or item.get_attribute("aria-disabled") == "true", "the item 'eIDAS rule' is clickable"
    t.see("Please create an eIDAS document template to enable eIDAS rules")


def eidas_rule_form(t, c):
    rules_page(t, c)
    eidas_doc(c)
    t.open_rules("Consumer")
    add_rules_menu(t)
    t.need(menu_item(t, "eidas rule"), "the item 'eIDAS rule'").click()
    t.settle()


@check("SIMPL-20250_AC4")
def eidas_rule_fields(t, c):
    rules_page(t, c)
    eidas_doc(c)
    t.open_rules("Consumer")
    add_rules_menu(t)
    yield
    t.need(menu_item(t, "eidas rule"), "the item 'eIDAS rule'").click()
    t.settle()
    yield
    for f in ("rule name", "rule description", "document", "valid from", "valid to", "eidas attribute", "condition",
              "value", "enabled", "autoapprove|auto approv", "required"):
        t.need(t.page.get_by_label(re.compile(f, re.I)), f"the field {f!r}")
    assert re.search("eID document", t.page.get_by_label(re.compile("document", re.I)).first.evaluate(
        "e => e.value || (e.selectedOptions && e.selectedOptions[0] && e.selectedOptions[0].text) || ''")), \
        "the Document field is not prefilled with the eIDAS document template"
    for opt in ("natural person", "legal person"):
        t.need(t.page.get_by_role("radio", name=rx(opt)), f"the 'Applicable To' option {opt!r}")
    cond = t.page.get_by_label(re.compile("condition", re.I)).first
    opts = " ".join(cond.locator("option").all_inner_texts()).upper()
    assert "IS PRESENT" in opts and "CONTAINS" in opts, f"condition options {opts!r}"
    value = t.page.get_by_label(re.compile("^value", re.I)).first
    select_label(cond, "is present")
    assert not value.is_enabled(), "the Value field is enabled for IS PRESENT"
    select_label(cond, "contains")
    assert value.is_enabled() and is_required(value), "the Value field is not enabled and required for CONTAINS"


def fill_eidas_rule(t, c):
    t.page.get_by_label(re.compile("rule name", re.I)).last.fill(f"eIDAS rule {c.rid}")
    t.page.get_by_label(re.compile("rule description", re.I)).last.fill("Through the UI")
    t.page.get_by_role("radio", name=rx("natural person")).first.check()
    attr = t.page.get_by_label(re.compile("eidas attribute", re.I)).last
    attr.select_option(index=1)
    select_label(t.page.get_by_label(re.compile("condition", re.I)).last, "is present")


@check("SIMPL-20250_AC5", "SIMPL-20250_AC7")
def eidas_rule_save(t, c):
    eidas_rule_form(t, c)
    yield
    fill_eidas_rule(t, c)
    save = t.need(t.button("save changes"), "the 'Save Changes' button")
    assert_enabled(save, "'Save Changes'")
    save.click()
    t.settle()
    yield
    assert any(r["name"] == f"eIDAS rule {c.rid}" for r in domain.rules_of(c.template["id"])), "the rule was not saved"


@check("SIMPL-20250_AC6")
def eidas_rule_update(t, c):
    std(c)
    eidas_doc(c)
    run(c, 'Given the T2IAA_M has an eIDAS rule "E1" checking that the catalogue attribute is present')
    t.open_rules("Consumer")
    edit_rules(t)
    yield
    t.page.get_by_label(re.compile("rule description", re.I)).first.fill(f"Updated {c.rid}")
    yield
    assert_enabled(t.need(t.button("save changes"), "the 'Save Changes' button"), "'Save Changes'")


def add_documents_menu(t):
    open_documents(t)
    t.need(t.control("edit documents"), "the 'Edit Documents' button").click()
    t.settle()
    t.need(t.control("add documents?"), "the 'Add Documents' button").click()
    t.settle()


@check("SIMPL-20516_AC1")
def eidas_doc_item(t, c):
    std(c)
    t.open_template("Consumer")
    yield
    add_documents_menu(t)
    yield
    t.need(menu_item(t, "eidas document"), "the item 'eIDAS document'")


@check("SIMPL-20517_AC1")
def user_upload_item(t, c):
    std(c)
    t.open_template("Consumer")
    yield
    add_documents_menu(t)
    yield
    t.need(menu_item(t, "user upload"), "the item 'User Upload'")


@check("SIMPL-20516_AC2")
def eidas_doc_form(t, c):
    std(c)
    t.open_template("Consumer")
    add_documents_menu(t)
    yield
    t.need(menu_item(t, "eidas document"), "the item 'eIDAS Document'").click()
    t.settle()
    yield
    assert t.page.get_by_label(re.compile("document name", re.I)).last.input_value() == "eIDAS Document"
    assert t.page.get_by_label(re.compile("document description", re.I)).last.input_value() == \
        "eIDAS Document. Upload your eID identity"
    mand = t.page.get_by_label(re.compile("mandatory", re.I)).last
    assert not mand.is_checked(), "'Mandatory' is not false by default"
    dtype = t.page.get_by_label(re.compile("document type", re.I)).last
    shown = dtype.evaluate("e => e.value || e.innerText || ''")
    assert re.search("eidas", shown, re.I) and not dtype.is_editable(), "'Document Type' is not a read-only 'eIDAS'"


@check("SIMPL-20516_AC3")
def eidas_doc_once(t, c):
    std(c)
    eidas_doc(c)
    t.open_template("Consumer")
    yield
    add_documents_menu(t)
    yield
    item = t.need(menu_item(t, "eidas document"), "the item 'eIDAS Document'")
    assert not item.is_enabled() or item.get_attribute("aria-disabled") == "true", "the item is not disabled"
    t.see("Only one eIDAS document is allowed for each onboarding procedure template")


@check("SIMPL-8226_AC1")
def retry_failed(t, c):
    std(c)
    run(c, 'Given the template has a content check rule "K1" on "Main document" that is not required and not for approval')
    run(c, 'Given the validation service answers HTTP 500 for the rule "K1"')
    req(c, status="IN_REVIEW")
    run(c, 'Then the rule "K1" of "R1" has the execution status "FAULT"')
    t.open_request(c.orgs["R1"])
    open_documents(t)
    yield
    btn = t.need(t.button("retry failed rules"), "the 'Retry Failed Rules' button")
    with t.page.expect_response(lambda r: "/evaluateFaultRules" in r.url and r.request.method == "POST",
                                timeout=10000) as resp:
        btn.click()
    yield
    r = resp.value
    assert r.ok, f"the retry answered {r.status}"
    # The retry answers 204 without a body (OpenAPI), and a FAULT rerun ends fast, so the move to
    # EVALUATING is proven through the status change business log (D7, D29).
    run(c, 'Then the business log has a status change of "R1" from "IN_REVIEW" to "EVALUATING" with the actor type "USER"')


@check("SIMPL-8226_AC2")
def no_retry_without_fault(t, c):
    # Read as 'SUCCESS or REJECTED': with FAULT the retry is offered (D8, AC1).
    std(c)
    run(c, 'Given the template has a presence check rule "P1" on "Main document" that is required and not for approval')
    run(c, 'Given the template has a presence check rule "P2" on "Extra document" that is not required and not for approval')
    req(c, status="IN_REVIEW")
    yield
    t.open_request(c.orgs["R1"])
    open_documents(t)
    yield
    assert not t.visible(t.button("retry failed rules"), 1500), "the 'Retry Failed Rules' button is shown"


@check("SIMPL-8226_AC3")
def no_retry_without_rules(t, c):
    std(c)
    req(c, status="IN_REVIEW")
    yield
    t.open_request(c.orgs["R1"])
    open_documents(t)
    yield
    assert not t.visible(t.button("retry failed rules"), 1500), "the 'Retry Failed Rules' button is shown"
