"""UI steps: sessions, Keycloak login and registration, start page, landing pages, role access, generic checks."""
import re
import uuid

import requests
from behave import step

from ui_common import (R, body, click_button, click_create, create_button, button, button_or_link, config, expect, goto, keycloak_login, login, main, pg,
                       text_in, ui, visible, wait_in_app, wait_keycloak, wait_text)
from onb import domain, keycloak

PAGES = {
    "the public start page": "start",
    "the applicant request list": "applicant_list",
    "the administration request list": "admin_list",
    "the administration template list": "templates",
}

# ---------------------------------------------------------------- sessions and UI instances


@step('the UI runs with the eIDAS feature enabled')
def eidas_on(context):
    context.ui_base = ui.UI_URL


@step('the UI runs with the eIDAS feature disabled')
def eidas_off(context):
    context.ui_base = ui.EIDAS_OFF_UI_URL


@step('a visitor without a session')
def no_session(context):
    ui.new_session(context)


@step('{user:U} is logged in to the onboarding UI')
@step('{user:U} is signed in to the UI')
@step('{user:U} is logged in to the dashboard')
def logged_in(context, user):
    ui.new_session(context)
    login(context, user)


@step('{user:U} is logged in to the onboarding UI through eIDAS')
def logged_in_eidas(context, user):
    # The eIDAS login of the build profile is the account eidas1 whose token carries idp=eidas (E7, D69
    # dropped); the Keycloak page is the same, so the session is opened with that account.
    ui.new_session(context)
    login(context, user)


def open_named_page(context, page_name):
    goto(context, ui.url(context, PAGES[page_name]))


def _page_step(page_name):
    def run(context, user=None):
        open_named_page(context, page_name)
    step(f'the visitor opens {page_name}')(run)
    step(f'{{user:U}} opens {page_name}')(run)


for _name in PAGES:
    _page_step(_name)


@step('the visitor opens the legacy page "{path:Q}"')
@step('{user:U} opens the legacy page "{path:Q}"')
@step('{user:U} opens the page "{path:Q}"')
def open_path(context, path, user=None):
    goto(context, ui.base(context) + R(context, path))


@step('the visitor clicks the button "{name:Q}"')
def visitor_clicks(context, name):
    b = button(pg(context), R(context, name))
    expect(b.first).to_be_visible()
    b.first.click()
    ui.settle(pg(context))


@step('{user:U} refreshes the page')
def refresh(context, user):
    page = pg(context)
    page.reload()
    ui.settle(page)


# ---------------------------------------------------------------- start page (D66)


@step('the page shows the title of the onboarding site')
def start_title(context):
    h1 = visible(pg(context).get_by_role("heading", level=1))
    expect(h1.first).to_be_visible()
    assert h1.first.inner_text().strip(), "the start page has an empty title"


@step('the page shows a short text about the onboarding procedure')
def start_text(context):
    paras = visible(main(context).get_by_role("paragraph").filter(has_text=re.compile(r"onboard", re.I)))
    expect(paras.first).to_be_visible()
    assert len(paras.first.inner_text().strip()) >= 30, "the text on onboarding is too short to explain it"


@step('the page shows the button "{name:Q}"')
@step('the button "{name:Q}" is shown')
def shows_button(context, name):
    expect(button(pg(context), R(context, name)).first).to_be_visible()


@step('the page does not show the button "{name:Q}"')
def no_button(context, name):
    page = pg(context)
    ui.settle(page, 500)
    expect(button(page, R(context, name))).to_have_count(0)


# ---------------------------------------------------------------- Keycloak pages


@step('the Keycloak login page is shown')
def kc_shown(context):
    wait_keycloak(context)


@step('the Keycloak login page offers a link to register a new account')
def kc_register_link(context):
    wait_keycloak(context)
    expect(visible(pg(context).get_by_role("link", name=re.compile(r"register", re.I))).first).to_be_visible()


@step('the Keycloak login page offers a link to log in with eIDAS')
def kc_eidas_link(context):
    wait_keycloak(context)
    expect(visible(pg(context).get_by_role("link", name=re.compile(r"eidas", re.I))).first).to_be_visible()


@step('the visitor clicks the link "{name:Q}" on the Keycloak login page')
def kc_click_link(context, name):
    wait_keycloak(context)
    link = visible(pg(context).get_by_role("link", name=ui.rx(R(context, name))))
    link.first.click()
    ui.settle(pg(context))


REG_FIELDS = {
    "username": re.compile(r"^\s*username", re.I),
    "first name": re.compile(r"first\s*name", re.I),
    "last name": re.compile(r"last\s*name", re.I),
    "email": re.compile(r"^\s*e-?mail", re.I),
    "password": re.compile(r"^\s*password\s*\*?\s*$", re.I),
    "password confirmation": re.compile(r"confirm", re.I),
}


@step('the Keycloak registration form has the fields "{names:Q}"')
def kc_reg_fields(context, names):
    page = pg(context)
    for n in [x.strip() for x in names.split(",")]:
        expect(visible(page.get_by_role("textbox", name=REG_FIELDS[n])).first, f"registration field {n}").to_be_visible()


def _fill_registration(context, username):
    page = pg(context)
    username = R(context, username)
    pw = username + config.PASSWORD_SUFFIX
    values = {"username": username, "first name": "Reg", "last name": "Test",
              "email": f"{username}@{config.EMAIL_DOMAIN}", "password": pw, "password confirmation": pw}
    for key, value in values.items():
        loc = visible(page.get_by_role("textbox", name=REG_FIELDS[key]))
        if loc.count():
            loc.first.fill(value)
    return username


def _submit_registration(context):
    page = pg(context)
    page.get_by_role("button", name=re.compile(r"register|sign up", re.I)).first.click()
    ui.settle(page)


@step('the visitor opens the registration form from the public start page')
def open_registration(context):
    goto(context, ui.url(context, "start"))
    visitor_clicks(context, "Access the onboarding portal")
    kc_click_link(context, "Register")


@step('the visitor registers in Keycloak from the public start page as a new user "{username:Q}"')
def register(context, username):
    open_registration(context)
    name = _fill_registration(context, username)
    terms = visible(pg(context).get_by_role("checkbox", name=re.compile(r"terms", re.I)))
    if terms.count():  # the realm may ask to accept terms (SIMPL-22684/AC4); a registering visitor accepts them
        terms.first.check()
    _schedule_user_removal(context, name)
    _submit_registration(context)
    wait_in_app(context)
    context.ui_user = name


@step('the visitor fills the registration form for a new user "{username:Q}" without accepting the terms')
def register_no_terms(context, username):
    name = _fill_registration(context, username)
    _schedule_user_removal(context, name)
    _submit_registration(context)


@step('the Keycloak registration form shows the terms and conditions')
def kc_terms(context):
    page = pg(context)
    expect(page.locator("body")).to_contain_text(re.compile(r"terms", re.I))
    expect(page.locator("body")).to_contain_text(context.terms_text)


@step('the registration is refused by Keycloak')
def kc_refused(context):
    page = pg(context)
    ui.settle(page, 500)
    assert on_registration_or_login(page), f"registration went through, url {page.url}"
    expect(page.locator("body")).to_contain_text(re.compile(r"terms|accept", re.I))
    assert not _kc_user_exists(context.registered_user), "Keycloak created the account without accepted terms"


def on_registration_or_login(page):
    return "/realms/" in page.url


# ---------------------------------------------------------------- Keycloak admin (realm settings, accounts)

def _kc(method, path, **kw):
    h = keycloak._admin_headers()
    return requests.request(method, f"{config.KEYCLOAK_ADMIN_URL}/admin/realms/onboarding{path}", headers=h,
                            timeout=config.HTTP_TIMEOUT, **kw)


def _kc_user_exists(username):
    resp = _kc("GET", "/users", params={"username": username, "exact": "true"})
    return bool(resp.status_code == 200 and resp.json())


def _schedule_user_removal(context, username):
    context.registered_user = username

    def remove():
        resp = _kc("GET", "/users", params={"username": username, "exact": "true"})
        for u in resp.json() if resp.status_code == 200 else []:
            _kc("DELETE", f"/users/{u['id']}")
    if not getattr(context, "_removal_scheduled", None):
        context._removal_scheduled = set()
    if username not in context._removal_scheduled:
        context._removal_scheduled.add(username)
        context.add_cleanup(remove)


@step('the account "{username:Q}" is removed after the scenario')
def account_removed(context, username):
    _schedule_user_removal(context, R(context, username))


@step('the onboarding realm requires terms and conditions with custom labels')
def realm_terms(context):
    action = _kc("GET", "/authentication/required-actions/TERMS_AND_CONDITIONS")
    assert action.status_code == 200, f"no TERMS_AND_CONDITIONS required action: {action.status_code}"
    original = action.json()
    context.terms_text = f"Terms of the onboarding portal {context.rid}"
    realm = _kc("GET", "").json()
    old_loc = _kc("GET", "/localization/en").json() if realm.get("internationalizationEnabled") else {}
    new = dict(original, enabled=True, defaultAction=True)
    assert _kc("PUT", "/authentication/required-actions/TERMS_AND_CONDITIONS", json=new).status_code == 204
    for key, value in {"termsTitle": f"Onboarding terms {context.rid}", "termsText": context.terms_text}.items():
        requests.put(f"{config.KEYCLOAK_ADMIN_URL}/admin/realms/onboarding/localization/en/{key}", data=value,
                     headers={**keycloak._admin_headers(), "Content-Type": "text/plain"},
                     timeout=config.HTTP_TIMEOUT)

    def restore():
        _kc("PUT", "/authentication/required-actions/TERMS_AND_CONDITIONS", json=original)
        for key in ("termsTitle", "termsText"):
            if key in old_loc:
                requests.put(f"{config.KEYCLOAK_ADMIN_URL}/admin/realms/onboarding/localization/en/{key}",
                             data=old_loc[key], headers={**keycloak._admin_headers(), "Content-Type": "text/plain"},
                             timeout=config.HTTP_TIMEOUT)
            else:
                _kc("DELETE", f"/localization/en/{key}")
    context.add_cleanup(restore)


@step('the realm setting for terms and conditions is restored after the scenario')
def realm_terms_restored(context):
    # The restore is registered by the set-up step as a clean-up; this step only states it.
    assert getattr(context, "terms_text", None), "the terms set-up step did not run"


# ---------------------------------------------------------------- login steps


@step('the visitor logs in on the Keycloak login page as "{user:Q}"')
def visitor_login(context, user):
    user = R(context, user)
    keycloak_login(context, user)
    wait_in_app(context)
    context.ui_user = user


@step('the visitor logs in on the Keycloak login page as "{user:Q}" with the password "{password:Q}"')
def visitor_login_pw(context, user, password):
    keycloak_login(context, R(context, user), R(context, password))


@step('the Keycloak login page shows an error about invalid credentials')
def kc_invalid(context):
    page = pg(context)
    assert ui.wait_until(lambda: on_registration_or_login(page), message="left Keycloak")
    expect(page.locator("body")).to_contain_text(re.compile(r"invalid", re.I))


@step('the visitor is not logged in to the onboarding UI')
def not_logged_in(context):
    page = pg(context)
    ui.settle(page, 500)
    assert "/realms/" in page.url and not page.url.startswith(ui.base(context)), f"in the UI at {page.url}"


@step('the visitor logs in from the public start page as "{user:Q}"')
@step('the visitor logs in from the public start page as "{user:Q}" through eIDAS')
def login_from_start(context, user):
    ui.new_session(context)
    goto(context, ui.url(context, "start"))
    visitor_clicks(context, "Access the onboarding portal")
    visitor_login(context, user)


# ---------------------------------------------------------------- landing pages


def _wait_path(context, route, **kw):
    page = pg(context)
    want = ui.path_of(ui.url(context, route, **{k: R(context, v) for k, v in kw.items()}))
    ui.wait_until(lambda: ui.path_of(page.url) == want, message=f"browser at {page.url}, expected {want}")
    ui.settle(page, 300)


@step('the browser shows the applicant request list')
def shows_applicant_list(context):
    _wait_path(context, "applicant_list")
    expect(visible(pg(context).get_by_role("heading", level=1)).first).to_be_visible()


@step('the browser shows the administration request list')
def shows_admin_list(context):
    _wait_path(context, "admin_list")
    expect(visible(pg(context).get_by_role("table")).first).to_be_visible()


@step('the browser shows the administration template list')
def shows_template_list(context):
    _wait_path(context, "templates")
    expect(visible(pg(context).get_by_role("tab", name=re.compile(r"^\s*consumer\s*$", re.I))).first).to_be_visible()


@step('the browser shows the page "{path:Q}"')
def shows_page(context, path):
    page = pg(context)
    want = R(context, path).rstrip("/")
    ui.wait_until(lambda: ui.path_of(page.url) == want, message=f"browser at {page.url}, expected {want}")


@step('the page shows the text "{text:Q}"')
def shows_text(context, text):
    wait_text(body(context), R(context, text))


@step('the page does not show the template list')
def no_template_list(context):
    expect(visible(pg(context).get_by_role("tab", name=re.compile(r"^\s*consumer\s*$", re.I)))).to_have_count(0)
    expect(visible(pg(context).get_by_role("button", name=re.compile(r"define onboarding procedure", re.I)))
           ).to_have_count(0)


@step('the page does not show the request table')
def no_request_table(context):
    expect(visible(pg(context).get_by_role("table"))).to_have_count(0)


@step('the page shows the button to create an onboarding request')
def shows_create_button(context):
    expect(create_button(context).first).to_be_visible()


@step('{user:U} clicks the button to create an onboarding request')
def click_create_step(context, user):
    click_create(context)


@step('the page states that the user does not have the permissions to see the page')
def no_permission(context):
    wait_text(body(context), re.compile(r"permission|not allowed|not authori[sz]ed|access denied|forbidden", re.I))


@step('the page does not show the organisation "{org:Q}"')
def no_org(context, org):
    ui.settle(pg(context), 500)
    expect(text_in(pg(context), R(context, org))).to_have_count(0)


@step('the page shows an error message')
def error_message(context):
    page = pg(context)
    pattern = re.compile(r"\berror\b|\bfailed\b|failure|could not|couldn't|went wrong|try again", re.I)

    def found():
        alerts = visible(page.get_by_role("alert").filter(has_text=re.compile(r"\S")))
        if alerts.count():
            return True
        return bool(visible(page.get_by_text(pattern)).count())
    ui.wait_until(found, message="no error message on the page")


@step('a confirmation dialog is shown')
def confirm_dialog_shown(context):
    from ui_common import wait_dialog
    wait_dialog(context)


@step('a confirmation dialog shows "{text:Q}"')
def confirm_dialog_text(context, text):
    from ui_common import wait_dialog
    d = wait_dialog(context)
    want = R(context, text).rstrip("?. ")
    expect(d).to_contain_text(ui.rx(want))


@step('{user:U} confirms the dialog')
def confirm(context, user):
    from ui_common import dialog_confirm_button, wait_dialog
    d = wait_dialog(context)
    b = dialog_confirm_button(d)
    expect(b).to_be_enabled()
    b.click()
    ui.settle(pg(context))


@step('{user:U} cancels the dialog')
def cancel(context, user):
    from ui_common import dialog_cancel_button, wait_dialog
    d = wait_dialog(context)
    dialog_cancel_button(d).click()
    ui.settle(pg(context))


@step('{user:U} clicks the button "{name:Q}"')
def click_button_step(context, user, name):
    click_button(context, name)


@step('the button "{name:Q}" is enabled')
def button_enabled(context, name):
    from ui_common import find_button
    b = find_button(context, R(context, name))
    expect(b.first, f"button {name}").to_be_visible()
    expect(b.first, f"button {name}").to_be_enabled()


@step('the button "{name:Q}" is disabled')
@step('the button "{name:Q}" is visible and disabled')
def button_disabled(context, name):
    from ui_common import find_button
    b = find_button(context, R(context, name))
    expect(b.first, f"button {name}").to_be_visible()
    expect(b.first, f"button {name}").to_be_disabled()


@step('the requests of {user:U} are removed after the scenario')
def requests_removed(context, user):
    context.add_cleanup(domain.remove_requests_of, context, R(context, user))


def new_uuid():
    return str(uuid.uuid4())
