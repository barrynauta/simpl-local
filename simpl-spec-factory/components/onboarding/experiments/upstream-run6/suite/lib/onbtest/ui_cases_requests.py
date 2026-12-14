"""UI cases of the applicant pages, the NOTARY pages, login and access (D10, D13, D14, D27, D28, D34, D35,
D66, D67, D75, D78). Each case drives the browser the way its criterion says.

Persona: the case follows the actor the criterion names. Applicant criteria run as a throw-away applicant of
the onboarding realm (ui_kit.Kit.applicant); eIDAS criteria as eidas1; NOTARY criteria as notary1."""
import json
import os
import re
import time
import uuid

from . import config, domain, observe, stubs, ui
from .http import call, ok
from .ui_kit import EIDAS_DOC, LABELS, status_rx
from .ui_cases import case

# The request pages use the Consumer template; the template manager cases use Data Provider, so the two case
# sets never delete each other's requests (a fresh template clears the requests of its type).
DEFAULT_PTYPE = "CONSUMER"
DP = DEFAULT_PTYPE
NOTARY = "notary1"
EIDAS_USER = "eidas1"
UPLOAD = re.compile(r"upload", re.I)
CONFIRM = re.compile(r"^(confirm|yes|ok|proceed|continue|approve|reject|delete|submit|request revision)\b", re.I)
CANCEL = re.compile(r"^(cancel|no|close|back)\b", re.I)
COMMENT_SEND = re.compile(r"^(send|submit|save|add|post)\b.*comment", re.I)
DATE = re.compile(r"\d{1,4}[/.-]\d{1,2}[/.-]\d{1,4}")
DOWNLOAD_CRED = re.compile(r"download credential", re.I)
RETRY = re.compile(r"retry failed rules", re.I)


# ================================================================== helpers

def app_page(k, status="IN_PROGRESS", alias="R"):
    """A request of the scenario's applicant in a status, and the applicant on its detail page."""
    k.request(status, alias=alias)
    s = k.session(k.applicant())
    k.open_applicant_request(s, alias)
    return s


def notary_page(k, status="IN_REVIEW", alias="R"):
    k.request(status, alias=alias)
    s = k.session(NOTARY, ui.ADMIN)
    k.open_admin_request(s, alias)
    return s


def wait_status_text(k, s, status):
    """The status label (D28) on the page; waits, the page may read again after an action."""
    s.page.get_by_role("status").filter(has_text=status_rx(status)).or_(
        s.page.get_by_text(status_rx(status))).first.wait_for(state="visible")


def dialog_text(s, pattern):
    """Waits until the open dialog shows a text (never a single read at the moment it opens)."""
    dlg = s.dialog()
    domain.poll(lambda: pattern.search(re.sub(r"\s+", " ", dlg.inner_text())), ui.UI_WAIT / 1000,
                message=f"the dialog text {pattern.pattern}")
    return dlg


def confirm_dialog(s, name=CONFIRM):
    dlg = s.dialog()
    dlg.get_by_role("button", name=name).last.click()
    s.settle()


def cancel_dialog(s):
    dlg = s.dialog()
    btn = dlg.get_by_role("button", name=CANCEL)
    if btn.count():
        btn.first.click()
    else:
        s.page.keyboard.press("Escape")
    s.dialog_gone()


def tab(k, s, name):
    t = s.page.get_by_role("tab", name=ui.ci(name))
    if t.count():
        return k.open_tab(s, name)
    return s.page.locator("main")


def upload_file(k, s, doc_name, fixture):
    """Upload a fixture into the slot of a document through its upload control."""
    path = os.path.join(config.FIXTURES, "documents", fixture)
    by_label = s.page.get_by_label(re.compile(r"upload.*" + re.escape(doc_name), re.I))
    for i in range(by_label.count()):
        el = by_label.nth(i)
        if el.evaluate("e => e.tagName === 'INPUT' && e.type === 'file'"):
            el.set_input_files(path)
            s.settle()
            return
    btn = s.page.get_by_role("button", name=re.compile(r"upload.*" + re.escape(doc_name), re.I)).first
    with s.page.expect_file_chooser() as fc:
        btn.click()
    fc.value.set_files(path)
    s.settle()


def download(s, control):
    with s.page.expect_download(timeout=ui.UI_WAIT) as d:
        control.click()
    dl = d.value
    with open(dl.path(), "rb") as f:
        return dl.suggested_filename, f.read()


def no_download(k, s, control, wait_ms=3000):
    seen = []
    s.page.on("download", lambda d: seen.append(d))
    control.click()
    s.page.wait_for_timeout(wait_ms)
    k.require(not seen, "a file was downloaded")


def table_orgs(s):
    """Organisation names of the visible rows of the first table (column named by the criteria)."""
    headers = [h.lower() for h in s.table_headers()]
    idx = next(i for i, h in enumerate(headers) if h.startswith("organisation name"))
    out = []
    for r in s.rows():
        cells = r.get_by_role("cell").all_inner_texts()
        if len(cells) > idx:
            out.append(cells[idx].strip())
    return out


def column_values(s, title_prefix):
    headers = [h.lower() for h in s.table_headers()]
    idx = next(i for i, h in enumerate(headers) if h.startswith(title_prefix.lower()))
    return [r.get_by_role("cell").all_inner_texts()[idx].strip() for r in s.rows()]


def wait_rows(k, s, predicate, message):
    domain.poll(lambda: predicate(s.rows()), ui.UI_WAIT / 1000, message=message)


def select_by_text(select, pattern):
    options = select.locator("option").all_inner_texts()
    label = next((o for o in options if pattern.search(o)), None)
    if label is None:
        raise AssertionError(f"no option {pattern.pattern} in {options}")
    select.select_option(label=label)


def search(s):
    s.button(re.compile(r"^(search|filter|apply)", re.I)).click()
    s.settle()


def admin_filter(k, s, organisation=None, email=None, status=None):
    s.goto(ui.ADMIN)
    if organisation is not None:
        s.field(re.compile(r"organi[sz]ation name", re.I)).fill(organisation)
    if email is not None:
        s.field(re.compile(r"requester email", re.I)).fill(email)
    if status is not None:
        select_by_text(s.field(re.compile(r"^status", re.I)), status_rx(status))
    search(s)


def next_page(s):
    btn = s.page.get_by_role("button", name=re.compile(r"next", re.I)).or_(
        s.page.get_by_role("link", name=re.compile(r"next", re.I))).first
    if not btn.count() or not btn.is_visible() or not btn.is_enabled():
        return False
    before = table_orgs(s)
    btn.click()
    s.settle()
    domain.poll(lambda: table_orgs(s) != before, ui.UI_WAIT / 1000, message="the next page")
    return True


def all_pages(s):
    seen = list(table_orgs(s))
    for _ in range(20):
        if not next_page(s):
            break
        seen += table_orgs(s)
    return seen


def valid_csr(k):
    return k._idp_example("/participants/{participantId}/csr", "get", "200")["csr"]


def csr_box(s):
    return s.page.get_by_role("textbox", name=re.compile(r"csr|certificate signing request", re.I)).first


def csr_upload_button(s):
    return s.page.get_by_role("button", name=re.compile(r"(upload|submit|send).*csr|csr.*(upload|submit)", re.I)).first


def approved_page(k, csr=True, credential=False, **stub):
    """An APPROVED request of the scenario's applicant with the Identity Provider answers of D78."""
    k.request("APPROVED")
    pid = k.participant_id()
    cid = k.link_credential() if credential else None
    cred = k.credential_stubs(pid, csr=csr, **stub)
    if cid:
        k.credential_get_stub(cid)
    s = k.session(k.applicant())
    k.open_applicant_request(s, "R")
    return s, pid, cid, cred


def comments_list_has(k, s, text, user=None):
    item = s.page.get_by_role("listitem").filter(has_text=text).first
    item.wait_for(state="visible")

    def good():
        t = item.inner_text()
        return DATE.search(t) and (user is None or user in t)
    domain.poll(good, ui.UI_WAIT / 1000, message=f"the comment '{text}' with a timestamp"
                + (f" and the username {user}" if user else ""))


def write_and_send_comment(k, s, text):
    s.page.get_by_role("textbox", name=re.compile(r"comment", re.I)).first.fill(text)
    s.page.get_by_role("button", name=COMMENT_SEND).first.click()
    s.settle()


def eidas_request(k, status="IN_PROGRESS"):
    """eidas1 (the only account with idp=eidas) with one request on a template that has an eIDAS document."""
    k.clear_requests_of(EIDAS_USER)
    k.w.cleanups.insert(0, lambda: k.clear_requests_of(EIDAS_USER))
    k.template(DP, overrides={"addDocumentTemplates": [EIDAS_DOC]})
    k.request(status, user=EIDAS_USER)
    return k.read()


def eidas_doc_id(k):
    return domain.find_document(k.read(), EIDAS_DOC["name"])["id"]


def fetch_eidas_api(k):
    ok(call(EIDAS_USER, "POST", f"/v1/onboardingRequests/{k.rid_of()}/documents/{eidas_doc_id(k)}/eidasAttributes"),
       200, 204)


def eidas_values(k):
    body = ok(call(NOTARY, "GET", f"/v1/onboardingRequests/{k.rid_of()}/documents/{eidas_doc_id(k)}/eidasAttributes"),
              200).json()
    items = body if isinstance(body, list) else body.get("content", [])
    return [str(i.get("value")) for i in items if i.get("value") not in (None, "")]


def keycloak_login_page(k, s):
    k.require(s.on_login_page(), f"no Keycloak login page: {s.page.url}")
    s.page.get_by_label("Password", exact=True).first.wait_for()


def open_public(k, base=None):
    s = k.session(base=base)
    s.goto(ui.PUBLIC)
    return s


def access_portal(s):
    s.page.get_by_role("button", name=ui.ci("Access the onboarding portal")).or_(
        s.page.get_by_role("link", name=ui.ci("Access the onboarding portal"))).first.click()
    s.settle()


def landed_on_list(k, s):
    s.wait_url(re.escape(ui.APPLICANT_LIST) + r"/?$")


def create_button(s):
    return s.page.get_by_role("button", name=re.compile(r"(create|new).*onboarding request", re.I)).or_(
        s.page.get_by_role("link", name=re.compile(r"(create|new).*onboarding request", re.I))).first


def fill_creation(k, s, org, ptype=DP, contact=None):
    s.field(re.compile(r"organi[sz]ation name", re.I)).fill(org)
    contact_field = s.page.get_by_role("textbox", name=re.compile(r"contact e-?mail", re.I))
    if contact_field.count():
        contact_field.first.fill(contact or f"contact-{k.w.rid}@example.org")
    select_by_text(s.field(re.compile(r"participant type", re.I)), re.compile("^" + LABELS[ptype] + "$", re.I))


def submit_creation(k, s):
    with s.page.expect_request(lambda r: r.method == "POST" and re.search(r"/onboardingRequests(\?|$)", r.url)) as rq:
        s.button(re.compile(r"^(submit|create)", re.I)).click()
    s.settle()
    return rq.value


def created_id(k, s):
    rx = re.escape(ui.APPLICANT_LIST) + r"/([0-9a-fA-F-]{36})"
    s.wait_url(rx)
    return re.search(rx, s.page.url).group(1)


def reg_field(s, label):
    """A field of the Keycloak registration form, by its visible label."""
    return s.page.get_by_role("textbox", name=re.compile(r"^\s*" + label + r"\s*\*?\s*$", re.I)).first


def fill_registration(s, name, password):
    reg_field(s, "username").fill(name)
    reg_field(s, "e-?mail").fill(f"{name}@example.org")
    reg_field(s, "first name").fill("Reg")
    reg_field(s, "last name").fill(name[-10:])
    reg_field(s, "password").fill(password)
    reg_field(s, "confirm password").fill(password)


def terms_box(s):
    return s.page.get_by_role("checkbox", name=re.compile(r"terms and conditions", re.I))


def register_account(k, s):
    """Keycloak registration (D3) of a new account; the account is removed when the scenario ends."""
    name = f"reg-{k.w.rid}"
    password = "Reg-" + uuid.uuid4().hex[:10] + "-Pass1!"

    def drop():
        for req in domain.all_requests():
            if (req.get("applicant") or {}).get("username") == name:
                domain.delete_request_any(req)
        observe.remove_temp_applicant(name)
    k.w.cleanups.insert(0, drop)
    from .http import remember_temp_user
    remember_temp_user(name, password)
    s.click(re.compile(r"^register$", re.I))
    fill_registration(s, name, password)
    agree = terms_box(s)
    if agree.count():
        agree.check()
    s.page.get_by_role("button", name=re.compile(r"^register$", re.I)).click()
    s.wait_url_not(r"/realms/", timeout=ui.UI_WAIT * 2)
    return name, password


def logout(k, s):
    s.click(re.compile(r"log ?out|sign ?out", re.I))
    s.settle()


# ================================================================== login and access

@case("SIMPL-246/AC1")
@case("SIMPL-255/AC1")
@case("SIMPL-272/AC1")
def admin_login_page(k):
    s = k.session()
    s.goto(ui.ADMIN)
    keycloak_login_page(k, s)
    k.require("/realms/authority/" in s.page.url, f"not the governance authority login page: {s.page.url}")


@case("SIMPL-246/AC2")
@case("SIMPL-255/AC2")
@case("SIMPL-272/AC2")
def admin_login(k):
    s = k.session()
    s.goto(ui.ADMIN)
    keycloak_login_page(k, s)
    s.fill_login(NOTARY)
    s.wait_url_not(r"/realms/")
    s.text(NOTARY)


@case("SIMPL-272/AC3")
def admin_granted(k):
    s = k.session(NOTARY, ui.ADMIN)
    s.goto(ui.ADMIN)
    k.require(not s.on_login_page() or "/realms/" not in s.page.url, "asked to log in again")
    s.page.get_by_role("columnheader", name=ui.ci("Requester Email")).first.wait_for()


@case("SIMPL-271/AC1")
def other_login_page(k):
    s = k.session()
    s.goto(ui.ADMIN)
    keycloak_login_page(k, s)


@case("SIMPL-271/AC2")
def other_login(k):
    s = k.session()
    s.goto(ui.ADMIN)
    keycloak_login_page(k, s)
    s.fill_login("other1")
    s.wait_url_not(r"/realms/")
    s.text("other1")


@case("SIMPL-271/AC3")
def other_denied(k):
    s = k.session("other1", ui.ADMIN)
    s.goto(ui.ADMIN)
    s.text(re.compile(r"access denied", re.I))
    k.absent(s.page.get_by_role("columnheader", name=ui.ci("Requester Email")), "the request table is shown")


@case("SIMPL-259/AC1")
def visitor_to_login(k):
    s = open_public(k)
    access_portal(s)
    keycloak_login_page(k, s)


@case("SIMPL-259/AC2")
def invalid_credentials(k):
    s = open_public(k)
    access_portal(s)
    keycloak_login_page(k, s)
    s.fill_login(f"nobody-{k.w.rid}", "wrong-Pass1!")
    s.text(re.compile(r"invalid (username|user name)|invalid.*password", re.I))
    k.require("/realms/" in s.page.url, "the visitor left the login page")


@case("SIMPL-260/AC1")
def account_to_login(k):
    k.applicant()
    s = open_public(k)
    access_portal(s)
    keycloak_login_page(k, s)


@case("SIMPL-260/AC2")
def account_login(k):
    user = k.applicant()
    s = open_public(k)
    access_portal(s)
    keycloak_login_page(k, s)
    s.fill_login(user)
    s.wait_url_not(r"/realms/")
    s.text(user)


@case("SIMPL-260/AC3")
def account_again(k):
    user = k.applicant()
    s = k.session(user)
    s.goto(ui.PUBLIC)
    access_portal(s)
    s.wait_url_not(r"^https?://[^/]+/?$")
    k.require("/realms/" not in s.page.url, "asked to log in again")
    s.text(user)
    create_button(s).wait_for()


@case("SIMPL-22684/AC1")
def public_button(k):
    s = open_public(k)
    s.page.get_by_role("button", name=ui.ci("Access the onboarding portal")).or_(
        s.page.get_by_role("link", name=ui.ci("Access the onboarding portal"))).first.wait_for()


@case("SIMPL-23304/AC1")
def public_button_both(k):
    for base in (ui.UI_URL, ui.EIDAS_OFF_UI_URL):
        s = open_public(k, base)
        s.page.get_by_role("button", name=ui.ci("Access the onboarding portal")).or_(
            s.page.get_by_role("link", name=ui.ci("Access the onboarding portal"))).first.wait_for()


@case("SIMPL-22684/AC2")
def portal_to_keycloak(k):
    s = open_public(k)
    access_portal(s)
    keycloak_login_page(k, s)
    s.page.get_by_role("link", name=re.compile(r"^register$", re.I)).or_(
        s.page.get_by_role("button", name=re.compile(r"^register$", re.I))).first.wait_for()


@case("SIMPL-22684/AC3")
def registration_form(k):
    s = open_public(k)
    access_portal(s)
    s.click(re.compile(r"^register$", re.I))
    for label in ("username", "first name", "last name", "e-?mail", "password", "confirm password"):
        reg_field(s, label).wait_for()


@case("SIMPL-22684/AC4")
def registration_terms(k):
    s = open_public(k)
    access_portal(s)
    s.click(re.compile(r"^register$", re.I))
    s.text(re.compile(r"terms and conditions", re.I))
    box = terms_box(s)
    box.wait_for()
    name = f"reg-{k.w.rid}"
    k.w.cleanups.insert(0, lambda: observe.remove_temp_applicant(name))
    fill_registration(s, name, "Reg-" + uuid.uuid4().hex[:10] + "-Pass1!")
    box.uncheck()
    s.page.get_by_role("button", name=re.compile(r"^register$", re.I)).click()
    s.page.wait_for_load_state()
    s.text(re.compile(r"terms|accept|agree", re.I))
    k.require("/realms/" in s.page.url, "the registration went through without accepting the terms")
    reg_field(s, "username").wait_for()


@case("SIMPL-22684/AC5")
def after_registration(k):
    s = open_public(k)
    access_portal(s)
    register_account(k, s)
    landed_on_list(k, s)        # D67 build: after login the applicant lands on the request list


@case("SIMPL-22684/AC6")
def login_after_registration(k):
    s = open_public(k)
    access_portal(s)
    name, password = register_account(k, s)
    landed_on_list(k, s)
    logout(k, s)
    s.goto(ui.PUBLIC)
    access_portal(s)
    keycloak_login_page(k, s)
    s.fill_login(name, password)
    s.wait_url_not(r"/realms/")
    landed_on_list(k, s)        # D67 build


@case("SIMPL-23302/AC1")
def registration_then_form(k):
    k.template(DP)
    s = open_public(k)
    access_portal(s)
    register_account(k, s)
    landed_on_list(k, s)        # D67 build
    create_button(s).click()
    s.settle()
    s.field(re.compile(r"organi[sz]ation name", re.I)).wait_for()
    s.field(re.compile(r"participant type", re.I)).wait_for()
    for label in (r"^first name", r"^last name", r"^e-?mail$", r"^your e-?mail"):
        k.absent(s.page.get_by_label(re.compile(label, re.I)), f"the form asks for {label}", 300)


@case("SIMPL-22676/AC1")
def first_login_empty_list(k):
    user = k.applicant()
    s = open_public(k)
    access_portal(s)
    s.fill_login(user)
    s.wait_url_not(r"/realms/")
    landed_on_list(k, s)
    s.text("There are no onboarding requests currently available for this profile. To start a request click "
           "the button below and fill in the required info.")
    create_button(s).wait_for()


@case("SIMPL-22676/AC2")
def login_list(k):
    k.request("IN_PROGRESS", alias="R1")
    k.request("IN_PROGRESS", alias="R2")
    user = k.applicant()
    s = open_public(k)
    access_portal(s)
    s.fill_login(user)
    s.wait_url_not(r"/realms/")
    landed_on_list(k, s)
    create_button(s).wait_for()
    s.row_with(k.org("R1"))
    s.row_with(k.org("R2"))
    headers = [h.lower() for h in s.table_headers()]
    for h in ("request status", "organisation name", "participant type", "request date", "last change date", "actions"):
        k.require(any(x.startswith(h) for x in headers), f"no column '{h}': {headers}")
    s.field(re.compile(r"request status", re.I)).wait_for()
    s.field(re.compile(r"organi[sz]ation name", re.I)).wait_for()
    for h in ("Organisation Name", "Request Date", "Last change date"):
        col = s.page.get_by_role("columnheader", name=re.compile("^" + re.escape(h), re.I)).first
        k.require(col.get_by_role("button").count() > 0 or col.get_attribute("aria-sort") is not None,
                  f"the column {h} cannot be sorted")
    s.field(re.compile(r"organi[sz]ation name", re.I)).fill(k.org("R1"))
    search(s)
    wait_rows(k, s, lambda rows: len(rows) == 1, "one row after filtering by organisation name")
    s.row_with(k.org("R1"))


@case("SIMPL-22676/AC3")
def eye_icon(k):
    k.request("IN_PROGRESS")
    s = k.session(k.applicant(), ui.APPLICANT_LIST)
    s.goto(ui.APPLICANT_LIST)
    row = s.row_with(k.org())
    row.get_by_role("cell").last.get_by_role("link").or_(
        row.get_by_role("cell").last.get_by_role("button")).first.click()
    s.wait_url(re.escape(ui.APPLICANT_DETAIL.format(id=k.rid_of())) + r"/?$")


@case("SIMPL-22676/AC4")
def legacy_additional(k):
    s = k.session(k.applicant())
    s.goto(ui.APPLICANT_LEGACY_ADDITIONAL)
    landed_on_list(k, s)


@case("SIMPL-22676/AC5")
def foreign_request(k):
    k.request("IN_PROGRESS", alias="MINE")
    other = observe.create_temp_applicant(k.w.rid + "o")
    k.w.cleanups.insert(0, lambda: observe.remove_temp_applicant(other))
    s = k.session(other)
    for rid in (k.rid_of("MINE"), str(uuid.uuid4())):
        s.goto(ui.APPLICANT_DETAIL.format(id=rid))
        s.text(re.compile(r"permission|not (allowed|authori[sz]ed)|access denied|forbidden", re.I))
        k.absent(s.page.get_by_text(ui.ci(k.org("MINE"))), "the other applicant's request is shown", 300)


def create_through_ui(k, s, org=None, ptype=DP):
    s.goto(ui.APPLICANT_CREATE)
    org = org or f"UI org {k.w.rid}"
    fill_creation(k, s, org, ptype)
    req = submit_creation(k, s)
    return org, req


@case("SIMPL-22676/AC6")
@case("SIMPL-22684/AC8")
@case("SIMPL-261/AC3")
def create_redirects(k):
    k.template(DP)
    s = k.session(k.applicant())
    org, req = create_through_ui(k, s)
    k.require(re.search(r"/tier1/v2/onboardingRequests", req.url), f"the UI called {req.url}")
    new_id = created_id(k, s)
    stored = ok(call(NOTARY, "GET", f"/v1/onboardingRequests/{new_id}"), 200).json()
    k.require(stored["organization"] == org, f"the new request page shows {stored['organization']}")
    s.text(org)


@case("SIMPL-21608/AC7")
def eidas_create(k):
    k.clear_requests_of(EIDAS_USER)
    k.w.cleanups.insert(0, lambda: k.clear_requests_of(EIDAS_USER))
    k.template(DP)
    s = k.session(EIDAS_USER)
    org, req = create_through_ui(k, s)
    k.require(re.search(r"/tier1/v2/onboardingRequests", req.url), f"the UI called {req.url}")
    new_id = created_id(k, s)
    k.require(ok(call(NOTARY, "GET", f"/v1/onboardingRequests/{new_id}"), 200).json()["organization"] == org,
              "the new request is not the one created")


def expect_path(k, s, pattern, what):
    try:
        s.wait_url(pattern)
    except Exception:
        k.require(False, f"expected {what}; the UI shows {s.path()}")


@case("SIMPL-21608/AC3")
def eidas_first_login(k):
    k.clear_requests_of(EIDAS_USER)
    k.template(DP)
    s = open_public(k)
    access_portal(s)
    s.fill_login(EIDAS_USER)
    s.wait_url_not(r"/realms/")
    expect_path(k, s, re.escape(ui.APPLICANT_CREATE), "the creation form after the first login")
    s.field(re.compile(r"organi[sz]ation name", re.I)).wait_for()
    s.field(re.compile(r"participant type", re.I)).wait_for()
    s.field(re.compile(r"contact e-?mail", re.I)).wait_for()


@case("SIMPL-21608/AC4")
def eidas_resume(k):
    eidas_request(k)
    s = open_public(k)
    access_portal(s)
    s.fill_login(EIDAS_USER)
    s.wait_url_not(r"/realms/")
    expect_path(k, s, re.escape(ui.APPLICANT_DETAIL.format(id=k.rid_of())), "the request's page after login")


@case("SIMPL-23304/AC2")
def legacy_without_session(k):
    s = k.session()
    s.goto(ui.APPLICANT_LEGACY)
    keycloak_login_page(k, s)


@case("SIMPL-23304/AC3")
def legacy_with_request(k):
    k.request("IN_PROGRESS")
    s = k.session(k.applicant())
    s.goto(ui.APPLICANT_LEGACY)
    expect_path(k, s, re.escape(ui.APPLICANT_DETAIL.format(id=k.rid_of())), "the request's page")


@case("SIMPL-23304/AC4")
def legacy_without_request(k):
    k.template(DP)
    s = k.session(k.applicant())
    s.goto(ui.APPLICANT_LEGACY)
    s.wait_url(re.escape(ui.APPLICANT_CREATE))


# ================================================================== creation form

@case("SIMPL-22684/AC7")
@case("SIMPL-261/AC1")
def creation_form(k):
    k.template(DP)
    s = k.session(k.applicant(), ui.APPLICANT_CREATE)
    s.goto(ui.APPLICANT_CREATE)
    for label in (r"organi[sz]ation name", r"participant type", r"contact e-?mail"):
        f = s.page.get_by_role("textbox", name=re.compile(label, re.I)).or_(
            s.page.get_by_role("combobox", name=re.compile(label, re.I))).first
        f.wait_for()
        k.require(f.evaluate("e => e.required || e.getAttribute('aria-required') === 'true'"),
                  f"the field {label} is not marked as required")


@case("SIMPL-22684/AC9")
def submit_disabled_empty(k):
    k.template(DP)
    s = k.session(k.applicant())
    s.goto(ui.APPLICANT_CREATE)
    s.field(re.compile(r"organi[sz]ation name", re.I)).wait_for()
    k.disabled(s.button(re.compile(r"^submit", re.I)), "the Submit button of the empty form")


@case("SIMPL-31308/AC1")
def contact_email_field(k):
    k.template(DP)
    s = k.session(k.applicant())
    s.goto(ui.APPLICANT_CREATE)
    f = s.page.get_by_role("textbox", name=re.compile(r"organi[sz]ation contact email", re.I)).first
    f.wait_for()
    k.require(f.evaluate("e => e.required || e.getAttribute('aria-required') === 'true'"),
              "the contact email is not mandatory")
    tip = "This email will be used to contact your organisation once onboarded, and can differ from your own account email."
    if not s.has_text(tip, timeout=300):
        trigger = s.page.get_by_role("button", name=re.compile(r"contact e-?mail", re.I)).first
        trigger.hover()
        if not s.has_text(tip, timeout=2000):
            trigger.focus()
            if not s.has_text(tip, timeout=2000):
                trigger.click()
    titled = s.page.locator(f"[title={json.dumps(tip)}]").count() > 0
    k.require(titled or s.has_text(tip, timeout=ui.UI_WAIT), "the contact email tooltip is not shown")


@case("SIMPL-31308/AC2")
def submit_enabled_full(k):
    k.template(DP)
    s = k.session(k.applicant())
    s.goto(ui.APPLICANT_CREATE)
    fill_creation(k, s, f"Org {k.w.rid}", DP, f"valid-{k.w.rid}@example.org")
    k.enabled(s.button(re.compile(r"^submit", re.I)), "the Submit button of the filled form")


@case("SIMPL-24271/AC1")
def no_user_data_call(k):
    k.template(DP)
    s = k.session(k.applicant())
    s.mark()
    s.goto(ui.APPLICANT_CREATE)
    f = s.field(re.compile(r"organi[sz]ation name", re.I))
    f.wait_for()
    s.page.wait_for_timeout(1000)
    k.require(not s.calls("GET", r"/user/onboardingData"), "the UI called GET /v1/user/onboardingData")
    k.require(f.input_value() == "", f"the organisation name is prefilled with '{f.input_value()}'")


@case("SIMPL-24286/AC1")
def not_configured(k):
    s = k.session(k.applicant())

    def empty(route):
        req = route.request
        if req.method == "GET" and re.search(r"/onboarding(Procedure)?Templates(\?|$)", req.url):
            route.fulfill(status=200, content_type="application/json", body="[]")
        else:
            route.fallback()
    s.page.route("**/*", empty)
    s.goto(ui.APPLICANT_CREATE)
    s.text("The onboarding application has not been configured yet. Please try again later")
    k.absent(s.page.get_by_label(re.compile(r"participant type", re.I)), "the creation form is shown")


@case("SIMPL-24286/AC2")
def types_from_templates(k):
    k.template(DP)
    expected = sorted(LABELS[t["participantType"]["value"]].lower() for t in domain.list_templates())
    s = k.session(k.applicant())
    s.goto(ui.APPLICANT_CREATE)
    sel = s.field(re.compile(r"participant type", re.I))
    sel.wait_for()
    shown = sorted(o.strip().lower() for o in sel.locator("option").evaluate_all(
        "os => os.filter(o => !o.disabled && o.value !== '').map(o => o.textContent)"))
    k.require(shown == expected, f"participant types offered {shown}, with a template {expected}")


@case("SIMPL-24286/AC3")
def creation_by_template(k):
    tid = k.template(DP)
    s = k.session(k.applicant())
    org, req = create_through_ui(k, s)
    body = req.post_data_json or {}
    k.require((body.get("onboardingProcedureTemplate") or {}).get("id") == tid,
              f"the creation body has no template id {tid}: {body}")
    k.require(not (body.get("participantType") or {}).get("id"), f"the creation body sends a participant type: {body}")


@case("SIMPL-23302/AC2")
def applicant_linked(k):
    k.template(DP)
    user = k.applicant()
    s = k.session(user)
    create_through_ui(k, s)
    new_id = created_id(k, s)
    stored = ok(call(NOTARY, "GET", f"/v1/onboardingRequests/{new_id}"), 200).json()
    k.require((stored.get("applicant") or {}).get("username") == user,
              f"the request's applicant is {stored.get('applicant')}")


@case("SIMPL-261/AC2")
def creation_stored(k):
    k.template(DP)
    user = k.applicant()
    s = k.session(user)
    org, _ = create_through_ui(k, s)
    domain.poll(lambda: any(r["organization"] == org for r in domain.all_requests()), 10,
                message="the request in the store")


@case("SIMPL-261/AC4")
def created_on_summary(k):
    k.template(DP)
    s = k.session(k.applicant())
    org, _ = create_through_ui(k, s)
    created_id(k, s)
    s.text(org)
    wait_status_text(k, s, "IN_PROGRESS")
    s.text(ui.ci(LABELS[DP]))


@case("SIMPL-5698/AC1")
def type_fills_form(k):
    k.template(DP)
    s = k.session(k.applicant())
    s.goto(ui.APPLICANT_CREATE)
    select_by_text(s.field(re.compile(r"participant type", re.I)), re.compile("^" + LABELS[DP] + "$", re.I))
    if not s.has_text("Statutes", timeout=1500):
        fill_creation(k, s, f"Org {k.w.rid}", DP)
        submit_creation(k, s)
        created_id(k, s)
    for name in ("Statutes", "Main document", "Extra document"):
        s.text(name)


def create_and_open(k):
    k.template(DP)
    s = k.session(k.applicant())
    create_through_ui(k, s)
    new_id = created_id(k, s)
    return s, new_id


def submit_request_ui(k, s):
    k.enabled(s.button(re.compile(r"^submit$", re.I)), "the Submit button")
    s.button(re.compile(r"^submit$", re.I)).click()
    try:        # a confirmation dialog is optional; give it time to open before deciding there is none
        s.page.get_by_role("dialog").or_(s.page.get_by_role("alertdialog")).first.wait_for(timeout=3000)
    except Exception:
        return
    confirm_dialog(s)


@case("SIMPL-5698/AC2")
def create_and_submit(k):
    s, new_id = create_and_open(k)
    upload_file(k, s, "Statutes", "statutes.pdf")
    s.text("statutes.pdf")
    submit_request_ui(k, s)
    domain.poll(lambda: ok(call(NOTARY, "GET", f"/v1/onboardingRequests/{new_id}"), 200).json()["status"]["value"]
                != "IN_PROGRESS", config.EVALUATION_WAIT, message="the submitted request in the store")


@case("SIMPL-5698/AC3")
def missing_documents(k):
    s, _ = create_and_open(k)
    k.disabled(s.button(re.compile(r"^submit$", re.I)), "the Submit button without the mandatory document")


@case("SIMPL-5698/AC4")
def submitted_message(k):
    s, _ = create_and_open(k)
    upload_file(k, s, "Statutes", "statutes.pdf")
    s.text("statutes.pdf")
    submit_request_ui(k, s)
    s.text(re.compile(r"submitted|success", re.I))


@case("SIMPL-5698/AC5")
def no_template_halts(k):
    k.template(DP)
    s = k.session(k.applicant())
    k.fail_operation(s, "getOnboardingTemplates")
    s.goto(ui.APPLICANT_CREATE)
    s.page.get_by_role("alert").or_(s.page.get_by_text(re.compile(
        r"no onboarding procedure is defined|error|could not|failed|try again", re.I))).first.wait_for()
    sub = s.page.get_by_role("button", name=re.compile(r"^submit", re.I))
    k.require(not sub.count() or not sub.first.is_enabled(), "the request can still be submitted")


# ================================================================== applicant request page

@case("SIMPL-263/AC1")
@case("SIMPL-264/AC1")
@case("SIMPL-266/AC1")
def summary_page(k):
    s = app_page(k)
    s.page.get_by_role("heading", name=ui.ci(k.org())).first.wait_for()


@case("SIMPL-263/AC2")
def summary_in_progress(k):
    s = app_page(k)
    wait_status_text(k, s, "IN_PROGRESS")


@case("SIMPL-263/AC3")
def summary_details(k):
    s = app_page(k)
    s.wait_body(lambda t: re.search(r"request date\s*\n?\s*" + DATE.pattern, t, re.I), message="the request date")


@case("SIMPL-264/AC2")
def summary_approved(k):
    k.request("IN_REVIEW")
    s = k.session(k.applicant())
    k.open_applicant_request(s)
    ok(call(NOTARY, "POST", f"/v1/onboardingRequests/{k.rid_of()}/approve"), 200)
    k.wait_status("R", "APPROVED")
    s.page.reload()
    s.settle()
    wait_status_text(k, s, "APPROVED")


@case("SIMPL-264/AC3")
def approved_details(k):
    s = app_page(k, "APPROVED")
    wait_status_text(k, s, "APPROVED")
    # D35: no approver name or role exists; the decision time is shown.
    s.wait_body(lambda t: len(DATE.findall(t)) >= 2, message="the timestamps of the approval")


@case("SIMPL-266/AC2")
def summary_rejected(k):
    k.request("IN_REVIEW")
    s = k.session(k.applicant())
    k.open_applicant_request(s)
    ok(call(NOTARY, "POST", f"/v1/onboardingRequests/{k.rid_of()}/reject",
            {"rejectionCause": f"Rejected by the suite {k.w.rid}"}), 200)
    k.wait_status("R", "REJECTED")
    s.page.reload()
    s.settle()
    wait_status_text(k, s, "REJECTED")


@case("SIMPL-266/AC3")
@case("SIMPL-4637/AC3")
@case("SIMPL-4699/AC2")
def rejection_reason(k):
    s = app_page(k, "REJECTED")
    s.text(f"Rejected by the suite {k.w.rid}")
    s.wait_body(lambda t: DATE.search(t), message="a timestamp")


@case("SIMPL-4699/AC1")
def applicant_rejected_label(k):
    s = app_page(k, "REJECTED")
    wait_status_text(k, s, "REJECTED")


@case("SIMPL-4699/AC3")
def rejection_timestamp(k):
    s = app_page(k, "REJECTED")
    cause = f"Rejected by the suite {k.w.rid}"
    s.text(cause)
    # D35: the username of the governance authority user is not shown; the decision time is.
    block = s.page.get_by_text(cause).first.locator("xpath=ancestor::*[self::section or self::div][1]")
    domain.poll(lambda: DATE.search(block.inner_text()) or DATE.search(s.body()), ui.UI_WAIT / 1000,
                message="the timestamp of the rejection")


@case("SIMPL-31476/AC1")
def applicant_contact_email(k):
    s = app_page(k)
    contact = k.read()["contactEmail"]
    s.wait_body(lambda t: re.search(r"organisation contact email\s*\n?\s*" + re.escape(contact), t, re.I),
                message=f"'Organisation contact email' {contact}")


@case("SIMPL-18329/AC1")
def instructions_for_applicant(k):
    text = f"Bring your statutes {k.w.rid}"
    k.template(DP, overrides={"applicationInstructions": text})
    s = app_page(k)
    s.text(text)


@case("SIMPL-4637/AC1")
def summary_complete(k):
    k.request("IN_REVIEW")
    extra = k.request_document()
    ok(call(NOTARY, "POST", f"/v1/onboardingRequests/{k.rid_of()}/approve"), 200)
    k.wait_status("R", "APPROVED")
    cred = k.credential_stubs(k.participant_id(), csr=True)
    del cred
    subject = k._idp_example("/participants/{participantId}/credentials", "get", "200")["installedCSR"]
    s = k.session(k.applicant())
    k.open_applicant_request(s)
    s.text(ui.ci(LABELS[DP]))
    wait_status_text(k, s, "APPROVED")
    s.text(subject["commonName"])
    s.wait_body(lambda t: re.search(r"last (update|change) date\s*\n?\s*" + DATE.pattern, t, re.I),
                message="the last update date")
    for name in ("Statutes", "Main document", "Extra document", extra):
        s.text(name)


@case("SIMPL-4637/AC4")
@case("SIMPL-4690/AC1")
@case("SIMPL-4690/AC2")
def applicant_comment_box(k):
    s = app_page(k)
    box = s.page.get_by_role("textbox", name=re.compile(r"comment", re.I)).first
    k.require(box.is_editable(), "the comment box cannot be written")
    box.fill(f"Typed {k.w.rid}\nsecond line")
    k.require(box.input_value().startswith(f"Typed {k.w.rid}"), "the comment was not typed")
    k.enabled(s.page.get_by_role("button", name=COMMENT_SEND).first, "the comment submit button")


@case("SIMPL-4637/AC5")
@case("SIMPL-4690/AC3")
def applicant_comment_saved(k):
    s = app_page(k)
    text = f"Applicant comment {k.w.rid}"
    write_and_send_comment(k, s, text)
    comments_list_has(k, s, text)
    s.page.reload()
    s.settle()
    comments_list_has(k, s, text)


@case("SIMPL-4690/AC4")
def applicant_comment_user(k):
    s = app_page(k)
    text = f"Applicant comment {k.w.rid}"
    write_and_send_comment(k, s, text)
    comments_list_has(k, s, text, k.applicant())


@case("SIMPL-4690/AC5")
def applicant_comment_history(k):
    k.request("IN_PROGRESS")
    user = k.applicant()
    k.comment(user, f"Applicant first {k.w.rid}")
    domain.upload_mandatory(k.w, user, "R")
    ok(domain.submit(k.w, user, "R"), 200)
    k.wait_status("R", "IN_REVIEW")
    k.comment(NOTARY, f"Notary answer {k.w.rid}")
    k.request_revision()
    s = k.session(user)
    k.open_applicant_request(s)
    comments_list_has(k, s, f"Applicant first {k.w.rid}", user)
    comments_list_has(k, s, f"Notary answer {k.w.rid}", NOTARY)


@case("SIMPL-6284/AC1")
def submit_button(k):
    s = app_page(k)
    wait_status_text(k, s, "IN_PROGRESS")
    s.button(re.compile(r"^submit$", re.I)).wait_for()


@case("SIMPL-6284/AC2")
def submit_confirm(k):
    k.request("IN_PROGRESS")
    domain.upload_mandatory(k.w, k.applicant(), "R")
    s = k.session(k.applicant())
    k.open_applicant_request(s)
    k.enabled(s.button(re.compile(r"^submit$", re.I)), "the Submit button")
    s.button(re.compile(r"^submit$", re.I)).click()
    s.dialog()
    k.require(k.read()["status"]["value"] == "IN_PROGRESS", "the request was submitted without confirmation")


# ---------------------------------------------------------------- applicant delete (SIMPL-31018, D13)

@case("SIMPL-31018/AC1")
def applicant_delete_enabled(k):
    for status, alias in (("IN_PROGRESS", "R"), ("IN_REVIEW", "R2")):
        k.request(status, alias=alias)
    s = k.session(k.applicant())
    for alias in ("R", "R2"):
        k.open_applicant_request(s, alias)
        k.enabled(s.button(re.compile(r"^delete$", re.I)), f"the Delete button ({alias})")


@case("SIMPL-31018/AC2")
def applicant_delete_disabled(k):
    for status, alias in (("APPROVED", "R"), ("REJECTED", "R2")):
        k.request(status, alias=alias)
    s = k.session(k.applicant())
    for alias in ("R", "R2"):
        k.open_applicant_request(s, alias)
        k.disabled(s.button(re.compile(r"^delete$", re.I)), f"the Delete button ({alias})")


def applicant_delete_dialog(k):
    s = app_page(k)
    s.button(re.compile(r"^delete$", re.I)).click()
    msg = (f"You are about to delete this onboarding request for the organisation {k.org()}. The onboarding request "
           f"and all the linked documents will be deleted. Do you wish to proceed?")
    dialog_text(s, re.compile(re.escape(msg), re.I))
    return s


@case("SIMPL-31018/AC3")
def applicant_delete_modal(k):
    applicant_delete_dialog(k)


@case("SIMPL-31018/AC4")
def applicant_delete_confirm(k):
    s = applicant_delete_dialog(k)
    s.mark()
    confirm_dialog(s, re.compile(r"^(confirm|yes|delete|ok|proceed)", re.I))
    landed_on_list(k, s)
    k.require(s.calls("DELETE", r"/v1/onboardingRequests/" + k.rid_of()), "no DELETE call from the UI")
    domain.poll(lambda: call(NOTARY, "GET", f"/v1/onboardingRequests/{k.rid_of()}").status_code == 404, 10,
                message="the request deleted")


@case("SIMPL-31018/AC5")
def applicant_delete_cancel(k):
    s = applicant_delete_dialog(k)
    cancel_dialog(s)
    k.require(ui.APPLICANT_DETAIL.format(id=k.rid_of()) in s.page.url, f"left the detail page: {s.page.url}")
    ok(call(NOTARY, "GET", f"/v1/onboardingRequests/{k.rid_of()}"), 200)


# ---------------------------------------------------------------- applicant documents

@case("SIMPL-4653/AC1")
def applicant_documents(k):
    s = app_page(k)
    for name in ("Statutes", "Main document", "Extra document"):
        s.text(name)


def applicant_with_upload(k):
    k.request("IN_PROGRESS")
    domain.upload_mandatory(k.w, k.applicant(), "R")
    s = k.session(k.applicant())
    k.open_applicant_request(s)
    s.text("statutes.pdf")
    return s


@case("SIMPL-4653/AC2")
@case("SIMPL-4653/AC3")
def applicant_download(k):
    s = applicant_with_upload(k)
    name, data = download(s, s.page.get_by_role("button", name=re.compile(r"download.*statutes", re.I)).or_(
        s.page.get_by_role("link", name=re.compile(r"download.*statutes", re.I))).first)
    k.require(data == domain.fixture_bytes("statutes.pdf"), "the downloaded content differs from the upload")
    k.require(name.lower().endswith(".pdf"), f"the downloaded file is {name}")


def requested_in_progress(k):
    """A document the NOTARY requested, after a revision request: the applicant may upload it (D10)."""
    k.request("IN_REVIEW")
    description = k.request_document()
    k.request_revision()
    return description


@case("SIMPL-4650/AC1")
@case("SIMPL-4650/AC2")
def requested_section(k):
    description = requested_in_progress(k)
    s = k.session(k.applicant())
    k.open_applicant_request(s)
    s.text(description)
    item = s.page.get_by_role("listitem").filter(has_text=description).first
    item.get_by_text(re.compile(r"application/pdf", re.I)).first.wait_for()
    k.enabled(item.get_by_role("button", name=UPLOAD).first, "the upload control of the requested document")


@case("SIMPL-4650/AC3")
def wrong_mime(k):
    description = requested_in_progress(k)
    s = k.session(k.applicant())
    k.open_applicant_request(s)
    item = s.page.get_by_role("listitem").filter(has_text=description).first
    file_input = item.locator("input[type=file]")
    accept = file_input.first.get_attribute("accept") if file_input.count() else None
    if accept and ("pdf" in accept.lower()):
        return
    upload_file(k, s, description, "notes.txt")
    s.text(re.compile(r"not (an? )?(allowed|supported|accepted)|expected|invalid|error|mime", re.I))
    doc = domain.find_document(k.read(), description)
    k.require(not doc.get("hasContent"), "the unsupported document was stored")


@case("SIMPL-4650/AC4")
def upload_shown(k):
    description = requested_in_progress(k)
    s = k.session(k.applicant())
    k.open_applicant_request(s)
    upload_file(k, s, description, "statutes.pdf")
    item = s.page.get_by_role("listitem").filter(has_text=description).first
    domain.poll(lambda: "statutes.pdf" in item.inner_text() and DATE.search(item.inner_text()), ui.UI_WAIT / 1000,
                message="the upload date and file name")


@case("SIMPL-4650/AC5")
def submit_after_uploads(k):
    description = requested_in_progress(k)
    s = k.session(k.applicant())
    k.open_applicant_request(s)
    upload_file(k, s, description, "statutes.pdf")
    s.page.locator("section, article, li, fieldset, div").filter(has_text=description).filter(
        has_text="statutes.pdf").last.wait_for()
    submit_request_ui(k, s)
    k.wait_status("R", ["EVALUATING", "IN_REVIEW"])


@case("SIMPL-4650/AC6")
def upload_error(k):
    description = requested_in_progress(k)
    s = k.session(k.applicant())
    k.open_applicant_request(s)
    k.fail_operation(s, "uploadDocument")
    upload_file(k, s, description, "statutes.pdf")
    s.text("Error uploading file, try again")


@case("SIMPL-13257/AC1")
def upload_after_review(k):
    k.request("IN_REVIEW")
    description = k.request_document()
    s = k.session(k.applicant())
    k.open_applicant_request(s)
    s.text(description)
    s.text(re.compile(r"only after the review has completed", re.I))


@case("SIMPL-13257/AC2")
def upload_now(k):
    description = requested_in_progress(k)
    s = k.session(k.applicant())
    k.open_applicant_request(s)
    s.text(description)
    k.absent(s.page.get_by_text(re.compile(r"only after the review has completed", re.I)), "the review message is shown")
    item = s.page.get_by_role("listitem").filter(has_text=description).first
    k.enabled(item.get_by_role("button", name=UPLOAD).first, "the upload control")


# ---------------------------------------------------------------- CSR and credentials (D78)

@case("SIMPL-15726/AC1")
def csr_enabled(k):
    s, *_ = approved_page(k, csr=False)
    box = csr_box(s)
    box.wait_for()
    k.require(box.is_editable(), "the CSR input area is disabled")
    box.fill(valid_csr(k))
    k.enabled(csr_upload_button(s), "the CSR upload button")


@case("SIMPL-15726/AC2")
def csr_installed(k):
    s, *_ = approved_page(k, csr=True, credential=True)
    k.disabled(csr_upload_button(s), "the CSR upload button with an installed credential")
    s.text(re.compile(r"already installed", re.I))


@case("SIMPL-17944/AC1")
@case("SIMPL-4636/AC1")
def csr_field(k):
    s, *_ = approved_page(k, csr=False)
    csr_box(s).wait_for()


def send_csr(k, s, text):
    s.mark()
    csr_box(s).fill(text)
    btn = csr_upload_button(s)
    if btn.is_enabled():
        btn.click()
        s.settle()
    return btn


@case("SIMPL-17944/AC2")
@case("SIMPL-4636/AC3")
def csr_put(k):
    s, pid, _, _ = approved_page(k, csr=False)
    send_csr(k, s, valid_csr(k))
    domain.poll(lambda: s.calls("PUT", r"/participants/" + re.escape(pid) + r"/csr"), ui.UI_WAIT / 1000,
                message="PUT tier1/v2/participants/{participantId}/csr")
    s.text(re.compile(r"success|processed|uploaded|validated", re.I))


@case("SIMPL-17944/AC3")
@case("SIMPL-4636/AC2")
@case("SIMPL-4636/AC4")
def csr_invalid(k):
    s, pid, _, _ = approved_page(k, csr=False, csr_put=400)
    btn = send_csr(k, s, "-----BEGIN CERTIFICATE REQUEST-----\nnot a csr\n-----END CERTIFICATE REQUEST-----")
    if not btn.is_enabled():
        return          # the UI refuses the malformed CSR before sending it
    s.text(re.compile(r"invalid|error|not valid", re.I))
    k.require(not s.calls("POST", r"/participants/" + re.escape(pid) + r"/credentials"), "credentials were requested")


@case("SIMPL-17944/AC4")
@case("SIMPL-4636/AC5")
def csr_success(k):
    s, *_ = approved_page(k, csr=False)
    send_csr(k, s, valid_csr(k))
    s.text(re.compile(r"success|processed|validated", re.I))


@case("SIMPL-17945/AC1")
@case("SIMPL-22408/AC1")
@case("SIMPL-5594/AC1")
def download_shown(k):
    s, *_ = approved_page(k, csr=True)
    s.page.get_by_role("button", name=DOWNLOAD_CRED).or_(s.page.get_by_role("link", name=DOWNLOAD_CRED)).first.wait_for()


@case("SIMPL-17750/AC1")
def download_enabled(k):
    s, *_ = approved_page(k, csr=True)
    k.enabled(s.page.get_by_role("button", name=DOWNLOAD_CRED).first, "the Download credential button")


@case("SIMPL-17750/AC2")
def download_disabled_installed(k):
    s, *_ = approved_page(k, csr=True, credential=True)
    btn = s.page.get_by_role("button", name=DOWNLOAD_CRED).first
    k.disabled(btn, "the Download credential button with an installed credential")
    btn.hover(force=True)
    s.text(re.compile(r"cannot be downloaded once installed|governance authority", re.I))


def download_hidden_or_disabled(k, s, allow_disabled):
    btn = s.page.get_by_role("button", name=DOWNLOAD_CRED)
    s.page.wait_for_timeout(1500)
    if btn.count() and btn.first.is_visible():
        k.require(allow_disabled and not btn.first.is_enabled(), "the Download Credentials button is offered")


@case("SIMPL-17945/AC3")
def download_disabled(k):
    for status in ("IN_REVIEW", "REJECTED"):
        s = app_page(k, status, alias=status)
        download_hidden_or_disabled(k, s, True)
    s, *_ = approved_page(k, csr=False)
    download_hidden_or_disabled(k, s, True)


@case("SIMPL-22408/AC5")
@case("SIMPL-5594/AC3")
def download_hidden(k):
    for status in ("IN_REVIEW", "REJECTED"):
        s = app_page(k, status, alias=status)
        download_hidden_or_disabled(k, s, False)
    s, *_ = approved_page(k, csr=False)
    download_hidden_or_disabled(k, s, False)


@case("SIMPL-17945/AC2")
@case("SIMPL-22408/AC2")
def first_download(k):
    s, pid, _, cred = approved_page(k, csr=True)
    s.mark()
    download(s, s.page.get_by_role("button", name=DOWNLOAD_CRED).first)
    k.require(s.calls("POST", r"/participants/" + re.escape(pid) + r"/credentials"),
              "no POST tier1/v2/participants/{participantId}/credentials")
    k.require(s.calls("PATCH", r"/v1/onboardingRequests/" + k.rid_of()), "no PATCH /v1/onboardingRequests/{id}")
    domain.poll(lambda: k.read().get("credentialId") == cred["credentialId"], 10,
                message="the credentialId stored on the request")


@case("SIMPL-22408/AC3")
def second_download(k):
    s, pid, cid, _ = approved_page(k, csr=True, credential=True)
    s.mark()
    download(s, s.page.get_by_role("button", name=DOWNLOAD_CRED).first)
    k.require(s.calls("GET", r"/credentials/" + re.escape(cid)), "no GET /credentials/{credentialId}")
    k.require(not s.calls("POST", r"/participants/" + re.escape(pid) + r"/credentials"), "a new credential was issued")


@case("SIMPL-22408/AC4")
@case("SIMPL-17945/AC4")
@case("SIMPL-5594/AC4")
def download_file(k):
    s, *_ = approved_page(k, csr=True)
    name, data = download(s, s.page.get_by_role("button", name=DOWNLOAD_CRED).first)
    k.require(name == "certificate.pem", f"the downloaded file is {name}")
    k.require(len(data) > 0, "the downloaded file is empty")
    s.text(re.compile(r"success|downloaded", re.I))


@case("SIMPL-22408/AC6")
def download_failure(k):
    s, *_ = approved_page(k, csr=True, create=500)
    no_download(k, s, s.page.get_by_role("button", name=DOWNLOAD_CRED).first)
    s.page.get_by_role("alert").or_(s.page.get_by_text(re.compile(r"error|failed|could not|try again", re.I))).first.wait_for()


# ---------------------------------------------------------------- eIDAS (SIMPL-20243, 21599)

def eidas_page(k, status="IN_PROGRESS", user=EIDAS_USER):
    eidas_request(k, status)
    s = k.session(user)
    k.open_applicant_request(s)
    return s


@case("SIMPL-20243/AC1")
def eidas_doc_listed(k):
    s = eidas_page(k)
    s.text(EIDAS_DOC["name"])


@case("SIMPL-20243/AC2")
def eidas_retrieve_enabled(k):
    s = eidas_page(k)
    s.text(EIDAS_DOC["name"])
    k.enabled(s.button("Retrieve My eIDAS Data"), "the Retrieve My eIDAS Data button")


@case("SIMPL-20243/AC3")
def eidas_retrieve(k):
    s = eidas_page(k)
    s.click("Retrieve My eIDAS Data")
    s.button("View My eIDAS Data").wait_for()


@case("SIMPL-20243/AC4")
def eidas_view(k):
    eidas_request(k)
    fetch_eidas_api(k)
    values = eidas_values(k)
    s = k.session(EIDAS_USER)
    k.open_applicant_request(s)
    s.click("View My eIDAS Data")
    dlg = s.dialog()
    k.require(values, "the eIDAS stub returned no attribute values")
    domain.poll(lambda: any(v in dlg.inner_text() for v in values), ui.UI_WAIT / 1000,
                message="the eIDAS attributes in the pop-up")


@case("SIMPL-20243/AC5")
def eidas_not_eidas_user(k):
    k.template(DP, overrides={"addDocumentTemplates": [EIDAS_DOC]})
    s = app_page(k)
    s.text(EIDAS_DOC["name"])
    s.text("Only users authenticated via eIDAS can upload this document.")


@case("SIMPL-20243/AC6")
def eidas_retrieve_error(k):
    s = eidas_page(k)
    k.fail_operation(s, "fetchEidasAttributes")
    s.click("Retrieve My eIDAS Data")
    s.page.get_by_role("alert").or_(s.page.get_by_text(re.compile(r"error|failed|could not|try again", re.I))).first.wait_for()


@case("SIMPL-20243/AC7")
def eidas_view_error(k):
    eidas_request(k)
    fetch_eidas_api(k)
    s = k.session(EIDAS_USER)
    k.open_applicant_request(s)
    k.fail_operation(s, "getEidasDocumentAttributes")
    s.click("View My eIDAS Data")
    s.page.get_by_role("alert").or_(s.page.get_by_text(re.compile(r"error|failed|could not|try again", re.I))).first.wait_for()


@case("SIMPL-21599/AC1")
def notary_eidas_view(k):
    eidas_request(k)
    fetch_eidas_api(k)
    values = eidas_values(k)
    domain.upload_mandatory(k.w, EIDAS_USER, "R")
    ok(domain.submit(k.w, EIDAS_USER, "R"), 200)
    k.wait_status("R", "IN_REVIEW")
    s = k.session(NOTARY, ui.ADMIN)
    k.open_admin_request(s)
    tab(k, s, "Documents")
    s.text(EIDAS_DOC["name"])
    s.click("View eIDAS Data")
    dlg = s.dialog()
    domain.poll(lambda: any(v in dlg.inner_text() for v in values), ui.UI_WAIT / 1000,
                message="the eIDAS attributes in the pop-up")


# ================================================================== NOTARY pages

@case("SIMPL-273/AC1")
@case("SIMPL-274/AC1")
def admin_headers(k):
    s = k.session(NOTARY, ui.ADMIN)
    s.goto(ui.ADMIN)
    headers = [h.lower() for h in s.table_headers()]
    for h in ("status", "requester email", "participant type", "request date"):
        k.require(any(x.startswith(h) for x in headers), f"no column '{h}': {headers}")


@case("SIMPL-273/AC2")
def admin_empty(k):
    # The store is shared (tests may not reset it): 'no requests' is the list filtered to none.
    s = k.session(NOTARY, ui.ADMIN)
    admin_filter(k, s, organisation=f"no such organisation {k.w.rid}")
    s.text(re.compile(r"no (onboarding )?requests|no (data|results|items)|nothing", re.I))


@case("SIMPL-274/AC2")
def admin_rows(k):
    k.request("IN_PROGRESS")
    req = k.read()
    s = k.session(NOTARY, ui.ADMIN)
    admin_filter(k, s, organisation=k.org())
    row = s.row_with(k.org())
    t = row.inner_text()
    k.require(status_rx("IN_PROGRESS").search(t), f"no status label in the row: {t}")
    k.require(req["applicant"]["email"] in t, f"no requester email in the row: {t}")
    k.require(LABELS[DP].lower() in t.lower(), f"no participant type in the row: {t}")
    k.require(DATE.search(t), f"no request date in the row: {t}")


def many_requests(k, n=11):
    aliases = [f"P{i:02d}" for i in range(1, n + 1)]
    for a in aliases:
        k.request("IN_PROGRESS", alias=a)
        time.sleep(0.05)
    return [k.org(a) for a in aliases]


@case("SIMPL-274/AC3")
def admin_pages(k):
    orgs = many_requests(k)
    s = k.session(NOTARY, ui.ADMIN)
    admin_filter(k, s, organisation=k.w.rid)
    first = table_orgs(s)
    k.require(len(first) < len(orgs), f"all {len(orgs)} requests on one page: no pagination to check")
    seen = all_pages(s)
    k.require(sorted(seen) == sorted(orgs), f"requests over the pages: {seen}")


@case("SIMPL-275/AC1")
def admin_sort_options(k):
    s = k.session(NOTARY, ui.ADMIN)
    s.goto(ui.ADMIN)
    for h in ("Request Date", "Last update date"):
        col = s.page.get_by_role("columnheader", name=re.compile("^" + re.escape(h), re.I)).first
        col.wait_for()
        k.require(col.get_by_role("button").count() > 0 or col.get_attribute("aria-sort") is not None,
                  f"the column {h} cannot be sorted")


def sort_by(k, s, header, ascending, expected_order):
    """Click the column's sort control until the rows follow the wanted direction (at most 3 clicks)."""
    want = list(expected_order) if ascending else list(reversed(expected_order))
    for _ in range(3):
        s.page.get_by_role("columnheader", name=re.compile("^" + re.escape(header), re.I)).first.get_by_role(
            "button").first.click()
        s.settle()
        try:
            domain.poll(lambda: table_orgs(s) == want[:len(table_orgs(s))] and table_orgs(s), 4,
                        message="sorted rows")
            return
        except AssertionError:
            continue
    raise AssertionError(f"sorting by {header} {'ascending' if ascending else 'descending'} gives {table_orgs(s)}, "
                         f"want {want}")


def sort_case(k, ascending):
    orgs = many_requests(k, 3)
    s = k.session(NOTARY, ui.ADMIN)
    for header in ("Request Date", "Last update date"):
        admin_filter(k, s, organisation=k.w.rid)
        sort_by(k, s, header, ascending, orgs)


@case("SIMPL-275/AC2")
def admin_sort_asc(k):
    sort_case(k, True)


@case("SIMPL-275/AC3")
def admin_sort_desc(k):
    sort_case(k, False)


@case("SIMPL-275/AC4")
def admin_sort_pages(k):
    orgs = many_requests(k)
    s = k.session(NOTARY, ui.ADMIN)
    admin_filter(k, s, organisation=k.w.rid)
    sort_by(k, s, "Request Date", True, orgs)
    seen = all_pages(s)
    k.require(seen == orgs, f"ascending order over the pages: {seen}")


@case("SIMPL-276/AC1")
def admin_filter_section(k):
    s = k.session(NOTARY, ui.ADMIN)
    s.goto(ui.ADMIN)
    s.field(re.compile(r"^status", re.I)).wait_for()
    s.field(re.compile(r"requester email", re.I)).wait_for()
    s.button(re.compile(r"^(search|filter|apply)", re.I)).wait_for()


@case("SIMPL-276/AC2")
def admin_filter_status(k):
    k.request("IN_REVIEW")
    s = k.session(NOTARY, ui.ADMIN)
    admin_filter(k, s, status="IN_REVIEW")
    statuses = column_values(s, "status")
    k.require(statuses and all(status_rx("IN_REVIEW").search(x) for x in statuses), f"statuses shown: {statuses}")


@case("SIMPL-276/AC3")
def admin_filter_email(k):
    k.request("IN_PROGRESS")
    email = k.read()["applicant"]["email"]
    s = k.session(NOTARY, ui.ADMIN)
    admin_filter(k, s, email=email)
    s.row_with(k.org())
    emails = column_values(s, "requester email")
    k.require(emails and all(e.lower() == email.lower() for e in emails), f"emails shown: {emails}")


@case("SIMPL-276/AC4")
def admin_filter_both(k):
    k.request("IN_PROGRESS", alias="R")
    k.request("IN_REVIEW", alias="R2")
    email = k.read()["applicant"]["email"]
    s = k.session(NOTARY, ui.ADMIN)
    admin_filter(k, s, email=email, status="IN_REVIEW")
    wait_rows(k, s, lambda rows: len(rows) == 1, "exactly one row for the e-mail and the status")
    s.row_with(k.org("R2"))


@case("SIMPL-24268/AC1")
def admin_org_column(k):
    k.request("IN_PROGRESS")
    s = k.session(NOTARY, ui.ADMIN)
    s.goto(ui.ADMIN)
    headers = [h.lower() for h in s.table_headers()]
    k.require(any(h.startswith("organisation name") for h in headers), f"no column Organisation name: {headers}")
    admin_filter(k, s, organisation=k.org())
    wait_rows(k, s, lambda rows: len(rows) == 1, "one row for the organisation")
    k.require(table_orgs(s) == [k.org()], f"organisations shown: {table_orgs(s)}")


@case("SIMPL-277/AC1")
@case("SIMPL-277/AC2")
def admin_row_click(k):
    k.request("IN_REVIEW")
    s = k.session(NOTARY, ui.ADMIN)
    admin_filter(k, s, organisation=k.org())
    row = s.row_with(k.org())
    target = row.get_by_role("link").or_(row.get_by_role("button")).first
    if target.count():
        target.click()
    else:
        row.click()
    s.wait_url(re.escape(ui.ADMIN_DETAIL.format(id=k.rid_of())))
    s.page.get_by_role("heading", name=ui.ci(k.org())).first.wait_for()


@case("SIMPL-277/AC3")
@case("SIMPL-24268/AC2")
def admin_detail_fields(k):
    s = notary_page(k)
    req = k.read()
    for text in (k.org(), req["applicant"]["email"], LABELS[DP]):
        s.text(text)
    wait_status_text(k, s, "IN_REVIEW")
    s.wait_body(lambda t: re.search(r"request date\s*\n?\s*" + DATE.pattern, t, re.I), message="the request date")


@case("SIMPL-31016/AC1")
def admin_contact_email(k):
    s = notary_page(k)
    s.text(k.read()["contactEmail"])


@case("SIMPL-278/AC1")
@case("SIMPL-4697/AC1")
def approve_reject_buttons(k):
    s = notary_page(k)
    for b in ("Approve", "Reject"):
        k.enabled(s.button(re.compile("^" + b + "$", re.I)), f"the {b} button")


@case("SIMPL-278/AC2")
def approve_prompt(k):
    s = notary_page(k)
    s.button(re.compile(r"^approve$", re.I)).click()
    s.dialog()
    k.require(k.read()["status"]["value"] == "IN_REVIEW", "approved without confirmation")


@case("SIMPL-278/AC3")
def approve_confirm(k):
    s = notary_page(k)
    s.button(re.compile(r"^approve$", re.I)).click()
    confirm_dialog(s, re.compile(r"^(approve|confirm|yes|ok|continue|proceed)", re.I))
    k.wait_status("R", "APPROVED")
    wait_status_text(k, s, "APPROVED")


@case("SIMPL-278/AC4")
@case("SIMPL-4697/AC2")
def reject_prompt(k):
    s = notary_page(k)
    s.button(re.compile(r"^reject$", re.I)).click()
    dlg = s.dialog()
    dlg.get_by_role("textbox").first.wait_for()
    k.require(k.read()["status"]["value"] == "IN_REVIEW", "rejected without confirmation")


def reject_with(k, s, cause):
    s.button(re.compile(r"^reject$", re.I)).click()
    dlg = s.dialog()
    box = dlg.get_by_role("textbox").first
    box.fill(cause)
    return dlg, box


@case("SIMPL-4697/AC3")
def reject_type(k):
    s = notary_page(k)
    cause = f"Missing statutes {k.w.rid}"
    _, box = reject_with(k, s, cause)
    k.require(box.input_value() == cause, "the rejection cause was not typed")


@case("SIMPL-4697/AC4")
def reject_done(k):
    s = notary_page(k)
    reject_with(k, s, f"Missing statutes {k.w.rid}")
    confirm_dialog(s, re.compile(r"^(reject|confirm|submit|yes|ok)", re.I))
    k.wait_status("R", "REJECTED")
    wait_status_text(k, s, "REJECTED")


@case("SIMPL-4697/AC5")
def reject_cause_shown(k):
    s = notary_page(k)
    cause = f"Missing statutes {k.w.rid}"
    reject_with(k, s, cause)
    confirm_dialog(s, re.compile(r"^(reject|confirm|submit|yes|ok)", re.I))
    k.wait_status("R", "REJECTED")
    s.page.reload()
    s.settle()
    s.text(cause)
    # D35: no username of the deciding user exists; the decision time is shown.
    s.wait_body(lambda t: DATE.search(t), message="the rejection timestamp")


@case("SIMPL-6283/AC1")
def revision_button(k):
    s = notary_page(k)
    k.enabled(s.button(re.compile(r"^request revision$", re.I)), "the Request Revision button")


@case("SIMPL-6283/AC2")
def revision_prompt(k):
    s = notary_page(k)
    s.button(re.compile(r"^request revision$", re.I)).click()
    s.dialog()
    k.require(k.read()["status"]["value"] == "IN_REVIEW", "revision requested without confirmation")


def revision_confirmed(k):
    s = notary_page(k)
    s.button(re.compile(r"^request revision$", re.I)).click()
    confirm_dialog(s, re.compile(r"^(request revision|confirm|yes|ok|continue|proceed)", re.I))
    k.wait_status("R", "IN_PROGRESS")
    return s


@case("SIMPL-6283/AC3")
def revision_done(k):
    s = revision_confirmed(k)
    wait_status_text(k, s, "IN_PROGRESS")


@case("SIMPL-6283/AC4")
def revision_feedback(k):
    s = revision_confirmed(k)
    s.page.get_by_role("alert").or_(s.page.get_by_role("status").filter(has_text=re.compile(r"revision", re.I))).or_(
        s.page.get_by_text(re.compile(r"revision (was |has been )?requested|requested a revision|success", re.I))
    ).first.wait_for()
    wait_status_text(k, s, "IN_PROGRESS")


@case("SIMPL-6283/AC5")
def revision_disabled(k):
    s = notary_page(k, "IN_PROGRESS")
    k.disabled(s.button(re.compile(r"^request revision$", re.I)), "the Request Revision button")


@case("SIMPL-6283/AC6")
def not_in_review_no_writes(k):
    s = notary_page(k, "IN_PROGRESS")
    box = s.page.get_by_role("textbox", name=re.compile(r"comment", re.I)).first
    box.wait_for()
    k.require(not box.is_editable() or not s.page.get_by_role("button", name=COMMENT_SEND).first.is_enabled(),
              "the NOTARY can comment outside IN REVIEW")
    k.disabled(s.button(re.compile(r"request (an )?additional document", re.I)), "the request document button")


# ---------------------------------------------------------------- NOTARY comments (SIMPL-4655)

@case("SIMPL-4655/AC1")
@case("SIMPL-4655/AC2")
def notary_comment_box(k):
    s = notary_page(k)
    box = s.page.get_by_role("textbox", name=re.compile(r"comment", re.I)).first
    k.require(box.is_editable(), "the comment box cannot be written")
    box.fill(f"Notary typed {k.w.rid}")
    k.require(box.input_value() == f"Notary typed {k.w.rid}", "the comment was not typed")


@case("SIMPL-4655/AC3")
def notary_comment_saved(k):
    s = notary_page(k)
    text = f"Notary comment {k.w.rid}"
    write_and_send_comment(k, s, text)
    comments_list_has(k, s, text)


@case("SIMPL-4655/AC4")
def notary_comment_user(k):
    s = notary_page(k)
    text = f"Notary comment {k.w.rid}"
    write_and_send_comment(k, s, text)
    comments_list_has(k, s, text, NOTARY)


@case("SIMPL-4655/AC5")
def notary_comment_history(k):
    k.request("IN_PROGRESS")
    user = k.applicant()
    k.comment(user, f"Applicant note {k.w.rid}")
    domain.upload_mandatory(k.w, user, "R")
    ok(domain.submit(k.w, user, "R"), 200)
    k.wait_status("R", "IN_REVIEW")
    k.comment("both1", f"Other notary note {k.w.rid}")
    k.comment(NOTARY, f"My note {k.w.rid}")
    s = k.session(NOTARY, ui.ADMIN)
    k.open_admin_request(s)
    comments_list_has(k, s, f"Applicant note {k.w.rid}", user)
    comments_list_has(k, s, f"Other notary note {k.w.rid}", "both1")
    comments_list_has(k, s, f"My note {k.w.rid}", NOTARY)


# ---------------------------------------------------------------- NOTARY documents (SIMPL-4652, 4649, 13256)

def notary_with_upload(k):
    s = notary_page(k)
    tab(k, s, "Documents")
    return s


@case("SIMPL-4652/AC1")
def notary_documents(k):
    s = notary_with_upload(k)
    for name in ("Statutes", "Main document", "Extra document"):
        s.text(name)


@case("SIMPL-4652/AC2")
@case("SIMPL-4652/AC3")
def notary_download(k):
    s = notary_with_upload(k)
    name, data = download(s, s.page.get_by_role("button", name=re.compile(r"download.*statutes", re.I)).or_(
        s.page.get_by_role("link", name=re.compile(r"download.*statutes", re.I))).first)
    k.require(data == domain.fixture_bytes("statutes.pdf"), "the downloaded content differs from the upload")
    k.require(name.lower().endswith(".pdf"), f"the downloaded file is {name}")


@case("SIMPL-4652/AC4")
def notary_after_review(k):
    s = notary_with_upload(k)
    for b in (r"^approve$", r"^reject$", r"^request revision$", r"request (an )?additional document"):
        k.enabled(s.button(re.compile(b, re.I)), f"the button {b}")
    k.require(s.page.get_by_role("textbox", name=re.compile(r"comment", re.I)).first.is_editable(),
              "the NOTARY cannot write a comment")


def open_request_document(k, s):
    s.button(re.compile(r"request (an )?additional document", re.I)).click()
    return s.dialog()


@case("SIMPL-4649/AC1")
def request_document_form(k):
    s = notary_page(k)
    dlg = open_request_document(k, s)
    dlg.get_by_role("textbox").first.wait_for()


@case("SIMPL-4649/AC2")
def request_document_fields(k):
    s = notary_page(k)
    dlg = open_request_document(k, s)
    dlg.get_by_label(re.compile(r"mime", re.I)).first.wait_for()
    dlg.get_by_label(re.compile(r"description", re.I)).first.wait_for()


@case("SIMPL-4649/AC3")
def request_document_incomplete(k):
    s = notary_page(k)
    dlg = open_request_document(k, s)
    before = len(k.read()["documents"])
    btn = dlg.get_by_role("button", name=re.compile(r"^(request|add|submit|save|confirm)", re.I)).last
    if btn.is_enabled():
        btn.click()
        s.page.wait_for_timeout(1000)
        k.require(dlg.is_visible(), "the form closed with empty fields")
    k.require(len(k.read()["documents"]) == before, "a document was requested with empty fields")


def request_document_ui(k, s, description):
    dlg = open_request_document(k, s)
    dlg.get_by_label(re.compile(r"description", re.I)).first.fill(description)
    domain.ensure_mime("application/pdf")
    mime = dlg.get_by_label(re.compile(r"mime", re.I)).first
    if mime.evaluate("e => e.tagName") == "SELECT":
        select_by_text(mime, re.compile(r"^application/pdf$", re.I))
    else:
        mime.fill("application/pdf")
    dlg.get_by_role("button", name=re.compile(r"^(request|add|submit|save|confirm)", re.I)).last.click()
    s.dialog_gone()


@case("SIMPL-4649/AC4")
def request_document_indicator(k):
    s = notary_page(k)
    request_document_ui(k, s, f"Bank statement {k.w.rid}")
    s.text("Additional documents requested")      # D75


@case("SIMPL-13256/AC1")
def request_document_hint(k):
    s = notary_page(k)
    open_request_document(k, s)
    dialog_text(s, re.compile(r"request (review|revision).{0,80}(allow|so that).{0,40}applicant.{0,40}upload", re.I))


@case("SIMPL-13256/AC2")
def requested_document_hint(k):
    k.request("IN_REVIEW")
    description = k.request_document()
    s = k.session(NOTARY, ui.ADMIN)
    k.open_admin_request(s)
    tab(k, s, "Documents")
    item = s.page.get_by_role("listitem").or_(s.page.get_by_role("row")).filter(has_text=description).first
    item.wait_for()
    domain.poll(lambda: re.search(r"request (review|revision).{0,80}applicant.{0,40}upload", item.inner_text(),
                                  re.I | re.S), ui.UI_WAIT / 1000, message="the revision hint next to the document")


@case("SIMPL-13256/AC3")
def requested_document_not_uploaded(k):
    k.request("IN_REVIEW")
    description = k.request_document()
    k.request_revision()
    s = k.session(NOTARY, ui.ADMIN)
    k.open_admin_request(s)
    tab(k, s, "Documents")
    item = s.page.get_by_role("listitem").or_(s.page.get_by_role("row")).filter(has_text=description).first
    item.wait_for()
    domain.poll(lambda: re.search(r"(has not|hasn't|not yet|not) (been )?uploaded", item.inner_text(), re.I),
                ui.UI_WAIT / 1000, message="the not uploaded message next to the document")


# ---------------------------------------------------------------- NOTARY delete (SIMPL-31019, D13)

@case("SIMPL-31019/AC1")
def notary_delete_enabled(k):
    for status, alias in (("APPROVED", "R"), ("REJECTED", "R2")):
        k.request(status, alias=alias)
    s = k.session(NOTARY, ui.ADMIN)
    for alias in ("R", "R2"):
        k.open_admin_request(s, alias)
        k.enabled(s.button(re.compile(r"^delete$", re.I)), f"the Delete button ({alias})")


@case("SIMPL-31019/AC2")
def notary_delete_disabled(k):
    for status, alias in (("IN_PROGRESS", "R"), ("IN_REVIEW", "R2")):
        k.request(status, alias=alias)
    s = k.session(NOTARY, ui.ADMIN)
    for alias in ("R", "R2"):
        k.open_admin_request(s, alias)
        k.disabled(s.button(re.compile(r"^delete$", re.I)), f"the Delete button ({alias})")


def notary_delete_dialog(k, status):
    s = notary_page(k, status)
    s.button(re.compile(r"^delete$", re.I)).click()
    if status == "REJECTED":
        msg = f"You are about to delete a rejected onboarding request for the organisation {k.org()}. Do you wish to proceed?"
    else:
        msg = ("You are about to delete an onboarding request for an onboarded participant. The onboarding request and "
               f"all the linked documents will be deleted, but the participant for the organisation {k.org()} will "
               "keep operating in the data space. Do you wish to proceed?")
    dialog_text(s, re.compile(re.escape(msg), re.I))
    return s


@case("SIMPL-31019/AC3")
def notary_delete_rejected(k):
    s = notary_delete_dialog(k, "REJECTED")
    confirm_dialog(s, re.compile(r"^(confirm|yes|delete|ok|proceed)", re.I))
    s.wait_url_not(re.escape(ui.ADMIN_DETAIL.format(id=k.rid_of())))


@case("SIMPL-31019/AC4")
def notary_delete_approved(k):
    notary_delete_dialog(k, "APPROVED")


@case("SIMPL-31019/AC5")
def notary_delete_confirm(k):
    s = notary_delete_dialog(k, "REJECTED")
    s.mark()
    confirm_dialog(s, re.compile(r"^(confirm|yes|delete|ok|proceed)", re.I))
    s.wait_url(re.escape(ui.ADMIN) + r"/?(\?.*)?$")
    k.require(s.calls("DELETE", r"/v1/onboardingRequests/" + k.rid_of()), "no DELETE call from the UI")
    domain.poll(lambda: call(NOTARY, "GET", f"/v1/onboardingRequests/{k.rid_of()}").status_code == 404, 10,
                message="the request deleted")


@case("SIMPL-31019/AC6")
def notary_delete_cancel(k):
    s = notary_delete_dialog(k, "APPROVED")
    cancel_dialog(s)
    k.require(ui.ADMIN_DETAIL.format(id=k.rid_of()) in s.page.url, f"left the detail page: {s.page.url}")
    ok(call(NOTARY, "GET", f"/v1/onboardingRequests/{k.rid_of()}"), 200)


# ---------------------------------------------------------------- retry failed rules (SIMPL-8226, D7, D8)

def rule_request(k, outcomes):
    """A request in IN_REVIEW whose content rules ended with the given outcomes (validator answers)."""
    k.template(DP)
    ids = {}
    for i, outcome in enumerate(outcomes):
        key = f"r{i}"
        ids[key] = stubs.install_validator(k.w.rid, key, outcome, k.w.mappings)
        domain.create_rule(k.w, f"C{i}", {"type": "content", "document": "Statutes", "uri": key,
                                          "required": outcome != "REJECTED"})
    k.request("IN_REVIEW")
    return ids


@case("SIMPL-8226/AC1")
def retry_failed(k):
    ids = rule_request(k, ["500"])
    stubs.install_validator(k.w.rid, "r0", "SUCCESS", k.w.mappings, delay_ms=8000, previous=ids["r0"])
    s = k.session(NOTARY, ui.ADMIN)
    k.open_admin_request(s)
    tab(k, s, "Documents")
    s.click(RETRY)
    wait_status_text(k, s, "EVALUATING")
    name = k.w.rules["C0"]["name"]
    pat = re.compile(re.escape(name) + r".{0,300}?in[ _]progress", re.I | re.S)
    s.wait_body(lambda t: pat.search(t), message=f"the rule {name} IN PROGRESS")


def no_retry(k):
    s = k.session(NOTARY, ui.ADMIN)
    k.open_admin_request(s)
    tab(k, s, "Documents")
    s.text("Statutes")
    k.absent(s.page.get_by_role("button", name=RETRY), "the Retry Failed Rules button is shown")


@case("SIMPL-8226/AC2")
def retry_absent_done(k):
    rule_request(k, ["SUCCESS", "REJECTED"])
    no_retry(k)


@case("SIMPL-8226/AC3")
def retry_absent_none(k):
    k.template(DP)
    k.request("IN_REVIEW")
    no_retry(k)


# ---------------------------------------------------------------- request identity attributes (SIMPL-8228)

def request_attrs(k):
    r = call(NOTARY, "GET", f"/v1/onboardingRequests/{k.rid_of()}/identityAttributes")
    body = r.json() if r.status_code == 200 else k.read().get("identityAttributes", [])
    body = body if isinstance(body, list) else body.get("content", [])
    return [a.get("code") for a in body]


def attrs_page(k, codes, status="IN_REVIEW"):
    k.template(DP, overrides={"identityAttributes": [{"code": c} for c in codes]})
    k.request(status)
    s = k.session(NOTARY, ui.ADMIN)
    k.open_admin_request(s)
    return s


CODES = config.IDENTITY_ATTRIBUTE_CODES


@case("SIMPL-8228/AC1")
def recap_attrs(k):
    s = attrs_page(k, CODES[:2], "IN_PROGRESS")
    panel = tab(k, s, "Recap")
    for c in CODES[:2]:
        panel.get_by_text(ui.ci(c)).first.wait_for()


def edit_attrs(k, s):
    panel = tab(k, s, "Identity Attributes")
    edit = s.page.get_by_role("button", name=re.compile(r"^edit( attributes)?$", re.I))
    if edit.count() and edit.first.is_visible():
        edit.first.click()
        s.settle()
    return panel


@case("SIMPL-8228/AC2")
def attrs_popup(k):
    s = attrs_page(k, CODES[:1])
    edit_attrs(k, s)
    s.click("Add Attribute")
    dlg = s.dialog()
    dlg.get_by_text(ui.ci(CODES[1])).first.wait_for()
    k.absent(dlg.get_by_text(re.compile(r"^\s*" + re.escape(CODES[0]) + r"\s*$")), f"{CODES[0]} is offered again", 300)


def add_attr_ui(k, s, code):
    from .ui_cases_templates import select_attribute_in_popup
    edit_attrs(k, s)
    s.click("Add Attribute")
    select_attribute_in_popup(k, s, code)


@case("SIMPL-8228/AC3")
def attrs_add(k):
    s = attrs_page(k, CODES[:1])
    add_attr_ui(k, s, CODES[1])
    s.page.get_by_role("tabpanel").get_by_text(ui.ci(CODES[1])).first.wait_for()


@case("SIMPL-8228/AC4")
def attrs_saved(k):
    s = attrs_page(k, CODES[:1])
    add_attr_ui(k, s, CODES[1])
    tab(k, s, "Identity Attributes").get_by_role("button", name=re.compile(r"^\s*save\s*$", re.I)).first.click()
    domain.poll(lambda: CODES[1] in request_attrs(k), 10, message="the added attribute stored")


@case("SIMPL-8228/AC5")
def attrs_removed(k):
    s = attrs_page(k, CODES[:2])
    panel = edit_attrs(k, s)
    panel.get_by_role("button", name=re.compile(r"(remove|delete|trash).*" + re.escape(CODES[0]), re.I)).or_(
        panel.locator("li, tr").filter(has_text=CODES[0]).get_by_role("button")).first.click()
    panel.get_by_role("button", name=re.compile(r"^\s*save\s*$", re.I)).first.click()
    domain.poll(lambda: CODES[0] not in request_attrs(k), 10, message="the attribute removed")


@case("SIMPL-8228/AC6")
def approve_without_attrs(k):
    s = attrs_page(k, [])
    s.button(re.compile(r"^approve$", re.I)).click()
    dialog_text(s, re.compile(r"without (any )?identity attributes", re.I))


@case("SIMPL-8228/AC7")
def approve_disabled_attrs(k):
    catalogue = stubs.identity_attribute_catalogue()
    for item in catalogue["items"]:
        if item["code"] == CODES[1]:
            item["enabled"] = False
    stubs.add_mapping({"priority": 1, "request": {"method": "GET", "urlPathPattern": stubs.SAP_CATALOGUE},
                       "response": stubs.json_response(200, catalogue)}, k.w.mappings)
    s = attrs_page(k, CODES[:2])
    s.button(re.compile(r"^approve$", re.I)).click()
    dlg = dialog_text(s, re.compile(r"no longer valid for this data space", re.I))
    k.require(CODES[1] in dlg.inner_text() or "attribute 2" in dlg.inner_text().lower(),
              f"the warning does not name the disabled attribute: {dlg.inner_text()}")


# ================================================================== public page (SIMPL-256)

@case("SIMPL-256/AC1")
def onboarding_summary(k):
    s = open_public(k)
    s.page.get_by_role("heading").first.wait_for()
    s.text(re.compile(r"onboarding", re.I))
