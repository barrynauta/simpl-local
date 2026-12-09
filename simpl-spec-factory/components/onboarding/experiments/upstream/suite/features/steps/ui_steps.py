"""Shared UI step vocabulary (step 60, Playwright for Python).

- The UI base is UI_URL, or EIDAS_OFF_UI_URL for scenarios tagged @eidas-off (D68).
- "{name}" in a request step is a request saved by the API setup steps (context.vars[name]).
- Paths pass through resolve() (placeholders such as {R1.id}).
- 'the UI's call to "<operationId>" fails' routes that API call of the browser to a 500
  answer (Playwright route), so UI error handling can be observed.
- Every scenario starts a new browser context: no stored session is ever used.
- Elements are found by the visible texts and labels of the criteria and decisions
  (see obtest/ui.py); data setup and API checks reuse http_steps.py and domain_steps.py.
"""
import re

from behave import step

import _types  # noqa: F401
from obtest import auth, domain, ui
from obtest.http import call, expect
from obtest.stepsupport import R, who

ERROR_RX = re.compile(r"error|fail|could not|couldn't|unable|unavailable|try again|went wrong|not available", re.I)
SUCCESS_RX = re.compile(r"success|submitted|has been|was (sent|saved|submitted)|saved|thank", re.I)
FORBIDDEN_RX = re.compile(r"access denied|not allowed|permission|forbidden|not found|does not exist|"
                          r"may not|cannot be shown|no access|not authori[sz]ed", re.I)


def _req(context, name):
    return context.vars[R(context, name)]


def _refresh(context, name):
    return domain.get_request(context, R(context, name))


def _detail_path(context, name):
    return ui.ROUTE_DETAIL.format(id=_req(context, name)["id"])


def _status_region_text(pg):
    out = []
    for role in ("alert", "status"):
        loc = pg.get_by_role(role)
        for i in range(loc.count()):
            try:
                if loc.nth(i).is_visible():
                    out.append(ui.norm(loc.nth(i).inner_text()))
            except Exception:  # noqa: BLE001
                pass
    return " | ".join(t for t in out if t)


def _doc_item(context, doc):
    pg = ui.page(context)
    item = ui.find_item(pg, R(context, doc))
    if not item:
        raise AssertionError(f"the page does not show the document '{R(context, doc)}'. "
                             f"Page: {ui.body_text(pg)[:1500]}")
    return item


def _upload_controls(item):
    files = item.locator("input[type=file]")
    btns = item.get_by_role("button", name=re.compile(r"upload|choose|browse|select file|replace", re.I))
    return files, btns


# ---- sessions and navigation -----------------------------------------------------------

@step('{user:U} is logged in to the onboarding UI')
def ui_logged_in(context, user):
    ui.login(context, who(context, user))


@step('a visitor without a session opens the page "{path:Q}"')
def ui_visitor_opens(context, path):
    ui.new_session(context)
    ui.goto(context, R(context, path))


@step('the user opens the page "{path:Q}"')
def ui_open(context, path):
    ui.goto(context, R(context, path))


@step('the user opens the detail page of the request "{name:Q}"')
def ui_open_detail(context, name):
    ui.goto(context, _detail_path(context, name))


@step('the user opens the request list page')
def ui_open_list(context):
    ui.goto(context, ui.ROUTE_LIST)


@step('the user opens the request creation page')
def ui_open_create(context):
    ui.goto(context, ui.ROUTE_CREATE)


@step('the user logs in on the Keycloak page as {user:U}')
def ui_kc_login(context, user):
    pg = ui.page(context)
    if not ui.on_keycloak(pg):
        ui.start_login(context)
    name = who(context, user)
    ui.keycloak_fill(pg, name, auth.password_of(name))
    ui.wait_back_in_ui(context)


@step('the user logs in on the Keycloak page as {user:U} with a wrong password')
def ui_kc_login_wrong(context, user):
    pg = ui.page(context)
    ui.keycloak_fill(pg, who(context, user), "wrong-" + context.rid)
    ui.settle(pg)


@step('the user registers the new account "{alias:Q}" on the Keycloak registration page')
def ui_kc_register(context, alias):
    pg = ui.page(context)
    username = f"reg-{context.rid}"
    password = "Pw-" + context.rid + "-Aa1!"
    ui.keycloak_register(pg, username, password)
    auth.register_password(username, password)
    context.users[R(context, alias)] = username
    context.cleanup_users.append(username)
    ui.wait_back_in_ui(context)


@step('the user logs out of the onboarding UI')
def ui_logout(context):
    pg = ui.page(context)
    ui.button(pg, "Log out").click()
    ui.settle(pg, 800)
    # Keycloak may ask to confirm the logout
    if ui.on_keycloak(pg):
        b = ui.visible(pg.get_by_role("button", name=re.compile(r"log ?out|sign ?out|yes", re.I)))
        if b:
            b.click()
            ui.settle(pg)
    ui.new_session(context)


# ---- actions ---------------------------------------------------------------------------

@step('the user clicks the button "{label:Q}"')
def ui_click_button(context, label):
    pg = ui.page(context)
    b = ui.find_button(pg, R(context, label))
    if not b:
        raise AssertionError(f"no button '{label}'. Page: {ui.body_text(pg)[:1200]}")
    b.click()
    ui.settle(pg, 600)


@step('the user clicks the link "{label:Q}"')
def ui_click_link(context, label):
    pg = ui.page(context)
    loc = ui.visible(pg.get_by_role("link", name=ui.label_rx(R(context, label)))) or \
        ui.visible(pg.get_by_role("link", name=re.compile(re.escape(R(context, label)), re.I)))
    if not loc:
        raise AssertionError(f"no link '{label}'. Page: {ui.body_text(pg)[:800]}")
    loc.click()
    ui.settle(pg)


@step('the user clicks the view icon of the request "{name:Q}" in the list')
def ui_click_eye(context, name):
    pg = ui.page(context)
    ui.wait_table(pg)
    org = _req(context, name)["organization"]
    row = ui.wait_for(lambda: ui.row_for(pg, org), pg=pg)
    if not row:
        raise AssertionError(f"the list has no row for {org}")
    link = ui.visible(row.get_by_role("link", name=re.compile(r"view|open|detail|eye", re.I))) or \
        ui.visible(row.get_by_role("button", name=re.compile(r"view|open|detail|eye", re.I)))
    if not link:
        raise AssertionError(f"the row of {org} has no view icon: {ui.norm(row.inner_text())}")
    link.click()
    ui.settle(pg)


@step('the user fills the field "{label:Q}" with "{value:Q}"')
def ui_fill(context, label, value):
    pg = ui.page(context)
    f = ui.find_field(pg, R(context, label))
    if not f:
        raise AssertionError(f"no field '{label}'. Page: {ui.body_text(pg)[:800]}")
    f.fill(R(context, value))
    f.dispatch_event("input")
    f.blur()


@step('the user selects "{value:Q}" in the field "{label:Q}"')
def ui_select(context, value, label):
    pg = ui.page(context)
    f = ui.find_field(pg, R(context, label))
    if not f:
        raise AssertionError(f"no field '{label}'")
    ui.choose(f, R(context, value))


@step('the user chooses the file "{fixture:Q}" for the document "{doc:Q}"')
def ui_choose_file(context, fixture, doc):
    pg = ui.page(context)
    item = _doc_item(context, doc)
    files, _ = _upload_controls(item)
    if not files.count():
        raise AssertionError(f"the document '{R(context, doc)}' has no file chooser")
    files.first.set_input_files(f"{domain.FIXTURES}/{R(context, fixture)}")
    ui.settle(pg, 1200)
    # an upload that asks for a confirmation button after choosing the file
    confirm = ui.visible(item.get_by_role("button", name=re.compile(r"^\s*(upload|save|send)\b", re.I)))
    if confirm and ui.is_enabled(confirm) and not ui.called(context, "uploadDocument"):
        confirm.click()
        ui.settle(pg, 1200)


@step('the user confirms the dialog')
def ui_confirm(context):
    ui.confirm_dialog(context)


@step('the user cancels the dialog')
def ui_cancel(context):
    ui.cancel_dialog(context)


@step('the user downloads the document "{doc:Q}"')
def ui_download(context, doc):
    pg = ui.page(context)
    item = _doc_item(context, doc)
    target = ui.visible(item.get_by_role("button", name=re.compile(r"download", re.I))) or \
        ui.visible(item.get_by_role("link", name=re.compile(r"download", re.I))) or \
        ui.visible(item.get_by_role("link"))
    if not target:
        raise AssertionError(f"the document '{R(context, doc)}' offers no download")
    with pg.expect_download() as info:
        target.click()
    dl = info.value
    with open(dl.path(), "rb") as fh:
        context.ui_download = (dl.suggested_filename, fh.read())


@step('the UI\'s call to "{operation:Q}" fails')
def ui_call_fails(context, operation):
    ui.fail_operation(context, R(context, operation))


@step('the user filters the list by "{field:Q}" with "{value:Q}"')
def ui_filter(context, field, value):
    pg = ui.page(context)
    f = ui.find_field(pg, R(context, field))
    if not f:
        raise AssertionError(f"the list has no filter '{field}'")
    ui.reset_other_filters(f)     # each step filters by one field only
    ui.choose(f, R(context, value))
    ui.submit_form_of(f)
    ui.settle(pg, 800)


@step('the user sorts the list by "{column:Q}"')
def ui_sort(context, column):
    pg = ui.page(context)
    h = ui.header_cell(pg, R(context, column))
    if not h:
        raise AssertionError(f"no column '{column}'")
    (ui.visible(h.get_by_role("button")) or h).click()
    ui.settle(pg)


# ---- checks ----------------------------------------------------------------------------

def _path_now(context):
    url = ui.page(context).url
    base = ui.session(context).ui_base
    return url[len(base):].split("#")[0].split("?")[0] if url.startswith(base) else url


@step('the page "{path:Q}" is shown')
def ui_page_shown(context, path):
    want = R(context, path).rstrip("/")
    got = ui.wait_for(lambda: _path_now(context).rstrip("/") == want and want, pg=ui.page(context))
    if not got:
        raise AssertionError(f"expected the page {want}, the browser shows {ui.page(context).url}")


@step('the detail page of the request "{name:Q}" is shown')
def ui_detail_shown(context, name):
    ui_page_shown(context, _detail_path(context, name))
    ui.expect_text(ui.page(context), _req(context, name)["organization"])


@step('the detail page of the newly created request is shown')
def ui_new_detail_shown(context):
    pg = ui.page(context)
    rx = re.compile(re.escape(ui.ROUTE_LIST) + r"/([0-9a-f-]{36})$")
    m = ui.wait_for(lambda: rx.search(_path_now(context)), pg=pg)
    for rid in ui.session(context).created_ids:
        if rid not in context.cleanup_requests:
            context.cleanup_requests.append(rid)
    if not m:
        raise AssertionError(f"the detail page of a new request is not shown: {pg.url}")
    if m.group(1) not in context.cleanup_requests:
        context.cleanup_requests.append(m.group(1))
    resp = expect(call(context, "GET", f"/v1/onboardingRequests/{m.group(1)}", "notary1", record=False), 200)
    context.vars["NEW"] = resp.json()
    ui.settle(pg)


@step('the Keycloak login page is shown')
def ui_kc_page(context):
    if not ui.wait_keycloak(ui.page(context)):
        raise AssertionError(f"the Keycloak login page is not shown: {ui.page(context).url}")


@step('the Keycloak login page offers a link to register and a link to log in with an external identity provider when one is configured')
def ui_kc_links(context):
    pg = ui.page(context)
    ui_kc_page(context)
    if not ui.visible(pg.get_by_role("link", name=re.compile(r"register", re.I))):
        raise AssertionError("the Keycloak login page offers no link to register")
    # The test realm of E1 configures no external identity provider; when one is configured,
    # Keycloak lists it as a link next to the form, which is then also accepted here.


@step('the Keycloak registration page is shown with the fields "{fields:Q}"')
def ui_kc_register_fields(context, fields):
    pg = ui.page(context)
    ui.wait_for(lambda: ui.on_keycloak(pg) and pg.locator("input").count() > 3, pg=pg)
    missing = []
    for f in [x.strip() for x in fields.split(",")]:
        if not ui.visible(pg.get_by_label(ui.label_rx(f))):
            missing.append(f)
    if missing:
        raise AssertionError(f"the Keycloak registration page lacks {missing}")


@step('the Keycloak page shows a login error')
def ui_kc_error(context):
    pg = ui.page(context)
    ok = ui.wait_for(lambda: ui.on_keycloak(pg) and re.search(r"invalid|incorrect|wrong", ui.body_text(pg), re.I),
                     pg=pg)
    if not ok:
        raise AssertionError(f"no login error on the Keycloak page: {ui.body_text(pg)[:400]}")


@step('the page shows the text "{text:Q}"')
def ui_text(context, text):
    ui.expect_text(ui.page(context), R(context, text))


@step('the page does not show the text "{text:Q}"')
def ui_no_text(context, text):
    pg = ui.page(context)
    ui.settle(pg)
    ui.expect_no_text(pg, R(context, text), scope="main" if pg.locator("main").count() else "body")


@step('the page shows the text "{text:Q}" literally, without interpreting markup')
def ui_text_literal(context, text):
    pg = ui.page(context)
    want = R(context, text)
    ui.expect_text(pg, want)
    if not ui.wait_for(lambda: want in ui.body_text(pg), pg=pg):
        raise AssertionError(f"the markup of '{want}' is not shown literally")


@step('the page shows the button "{label:Q}" enabled')
def ui_button_enabled(context, label):
    pg = ui.page(context)
    b = ui.find_button(pg, R(context, label))
    if not b:
        raise AssertionError(f"no button '{label}'. Page: {ui.body_text(pg)[:1200]}")
    if not ui.wait_for(lambda: ui.is_enabled(b), pg=pg):
        raise AssertionError(f"the button '{label}' is disabled")


@step('the page shows the button "{label:Q}" disabled')
def ui_button_disabled(context, label):
    pg = ui.page(context)
    b = ui.find_button(pg, R(context, label))
    if not b:
        raise AssertionError(f"no button '{label}'. Page: {ui.body_text(pg)[:1200]}")
    pg.wait_for_timeout(500)
    if ui.is_enabled(b):
        raise AssertionError(f"the button '{label}' is enabled")


@step('the page does not show the button "{label:Q}"')
def ui_no_button(context, label):
    pg = ui.page(context)
    ui.settle(pg, 600)
    if ui.find_button(pg, R(context, label), timeout_ms=500):
        raise AssertionError(f"the page shows the button '{label}'")


@step('the page shows the field "{label:Q}"')
def ui_field(context, label):
    pg = ui.page(context)
    if not ui.wait_for(lambda: ui.has_label(pg, R(context, label)), pg=pg):
        raise AssertionError(f"the page does not show the field '{label}'. Page: {ui.body_text(pg)[:1200]}")


@step('the page does not show the field "{label:Q}"')
def ui_no_field(context, label):
    pg = ui.page(context)
    ui.settle(pg, 600)
    if ui.has_label(pg, R(context, label)):
        raise AssertionError(f"the page shows the field '{label}'")


@step('the page shows the field "{label:Q}" with the value "{value:Q}"')
def ui_field_value(context, label, value):
    pg = ui.page(context)
    want = R(context, value)
    got = ui.wait_for(lambda: (lambda v: v if v is not None and ui.norm(v) == want else None)(
        ui.term_value(pg, R(context, label))), pg=pg)
    if got is None:
        raise AssertionError(f"the field '{label}' does not hold '{want}': "
                             f"{ui.term_value(pg, R(context, label))!r}")


@step('the page shows the field "{label:Q}" as required')
def ui_field_required(context, label):
    pg = ui.page(context)
    f = ui.find_field(pg, R(context, label))
    if not f:
        raise AssertionError(f"no field '{label}'. Page: {ui.body_text(pg)[:800]}")
    if not ui.is_required(f):
        raise AssertionError(f"the field '{label}' is not marked as required")


@step('the label of the field "{label:Q}" has the tooltip "{text:Q}"')
def ui_tooltip(context, label, text):
    pg = ui.page(context)
    want = ui.norm(R(context, text))
    f = ui.find_field(pg, R(context, label))
    if not f:
        raise AssertionError(f"no field '{label}'")
    # the tooltip belongs to the label: a title, a description, or a help control next to it
    for attr in ("title", "aria-description"):
        if want in ui.norm(f.get_attribute(attr) or ""):
            return
    described = f.evaluate("e => (e.getAttribute('aria-describedby')||'').split(' ').map(i => "
                           "(document.getElementById(i)||{}).textContent||'').join(' ')")
    if want in ui.norm(described):
        return
    container = f.locator("xpath=..")
    for _ in range(3):
        for i in range(container.locator("[title]").count()):
            if want in ui.norm(container.locator("[title]").nth(i).get_attribute("title")):
                return
        helpers = container.locator("button, [tabindex], [aria-describedby]")
        for i in range(helpers.count()):
            h = helpers.nth(i)
            try:
                h.hover()
                pg.wait_for_timeout(300)
                if ui.has_text(pg, want):
                    return
                h.focus()
                pg.wait_for_timeout(300)
                if ui.has_text(pg, want):
                    return
            except Exception:  # noqa: BLE001
                continue
        container = container.locator("xpath=..")
    raise AssertionError(f"the label of '{label}' has no tooltip '{want}'")


@step('the field "{label:Q}" offers exactly the options "{options:Q}"')
def ui_options(context, label, options):
    pg = ui.page(context)
    f = ui.find_field(pg, R(context, label))
    if not f:
        raise AssertionError(f"no field '{label}'")
    want = [o.strip() for o in R(context, options).split(",")]
    ui.wait_for(lambda: len(ui.options_of(f)) >= len(want), pg=pg)
    got = ui.options_of(f)
    if [g.lower() for g in got] != [w.lower() for w in want]:
        raise AssertionError(f"the field '{label}' offers {got}, expected {want}")


@step('the page shows a table with the columns "{columns:Q}"')
def ui_columns(context, columns):
    pg = ui.page(context)
    ui.wait_table(pg)
    got = [h.lower() for h in ui.headers(pg)]
    missing = [c for c in R(context, columns).split(", ") if c.strip().lower() not in got]
    if missing:
        raise AssertionError(f"the table lacks the columns {missing}; it has {ui.headers(pg)}")


@step('the table lists the request "{name:Q}"')
def ui_table_lists(context, name):
    pg = ui.page(context)
    org = _req(context, name)["organization"]
    if not ui.wait_for(lambda: ui.row_for(pg, org), pg=pg):
        raise AssertionError(f"the table does not list {org}")


@step('the table does not list the request "{name:Q}"')
def ui_table_not_lists(context, name):
    pg = ui.page(context)
    ui.wait_table(pg)
    org = _req(context, name)["organization"]
    if ui.row_for(pg, org):
        raise AssertionError(f"the table lists {org}")


@step('the table can be filtered by "{fields:Q}"')
def ui_filterable(context, fields):
    pg = ui.page(context)
    missing = [f for f in R(context, fields).split(", ") if not ui.field(pg, f.strip())]
    if missing:
        raise AssertionError(f"the list has no filter for {missing}")


@step('the table can be sorted by "{columns:Q}"')
def ui_sortable(context, columns):
    pg = ui.page(context)
    bad = []
    for c in R(context, columns).split(", "):
        h = ui.header_cell(pg, c.strip())
        if not h or not (h.get_by_role("button").count() or h.get_attribute("aria-sort") is not None):
            bad.append(c)
    if bad:
        raise AssertionError(f"the columns {bad} cannot be sorted; headers {ui.headers(pg)}")


@step('the table is paginated')
def ui_paginated(context):
    pg = ui.page(context)
    if not ui.visible(pg.get_by_role("button", name=re.compile(r"next", re.I))) and \
            not ui.visible(pg.get_by_role("link", name=re.compile(r"next", re.I))):
        raise AssertionError("the table has no pagination control")


@step('the page shows the status label "{label:Q}" for the request "{name:Q}"')
def ui_status_label(context, label, name):
    pg = ui.page(context)
    want = R(context, label)
    starts = lambda v: v is not None and (v == want or v.startswith(want))  # noqa: E731  D75 badge may follow
    ok = ui.wait_for(lambda: starts(ui.term_value(pg, "Status")) or
                     starts(ui.term_value(pg, "Request Status")) or
                     (ui.row_for(pg, _req(context, name)["organization"]) and
                      want in ui.row_cells(ui.row_for(pg, _req(context, name)["organization"]))),
                     pg=pg, timeout_ms=20000)
    if not ok:
        raise AssertionError(f"the status label '{want}' is not shown; status shows "
                             f"{ui.term_value(pg, 'Status')!r}")


@step('the page shows the badge "{text:Q}" next to the status')
def ui_badge(context, text):
    ui.expect_text(ui.page(context), R(context, text))


@step('the page does not show the badge "{text:Q}"')
def ui_no_badge(context, text):
    pg = ui.page(context)
    ui.wait_for(lambda: not ui.has_text(pg, R(context, text)), pg=pg)
    ui.expect_no_text(pg, R(context, text))


@step('the page shows the document "{doc:Q}" in the document list')
def ui_doc_listed(context, doc):
    _doc_item(context, doc)


@step('the page shows the document "{doc:Q}" with its upload date and file name')
def ui_doc_uploaded(context, doc):
    pg = ui.page(context)
    req = None
    for name, v in context.vars.items():
        if isinstance(v, dict) and v.get("documents") is not None and v.get("organization"):
            req = name
    d = domain.find_document(_refresh(context, req), R(context, doc))
    filename = d.get("filename") or d.get("fileName") or ""

    def ok():
        item = ui.item_containing(pg, R(context, doc))
        t = ui.norm(item.inner_text()) if item else ""
        return item and (filename and filename in t) and ui.DATE_RX.search(t)
    if not ui.wait_for(ok, pg=pg, timeout_ms=15000):
        item = ui.item_containing(pg, R(context, doc))
        raise AssertionError(f"the document '{R(context, doc)}' does not show its file name '{filename}' "
                             f"and upload date: {ui.norm(item.inner_text()) if item else None}")


@step('the page shows the document "{doc:Q}" with its expected MIME type "{mime:Q}"')
def ui_doc_mime(context, doc, mime):
    item = _doc_item(context, doc)
    if R(context, mime).lower() not in ui.norm(item.inner_text()).lower():
        raise AssertionError(f"the document does not show the MIME type {mime}: {ui.norm(item.inner_text())}")


@step('the file chooser of the document "{doc:Q}" accepts only "{mime:Q}"')
def ui_file_accept(context, doc, mime):
    item = _doc_item(context, doc)
    files, _ = _upload_controls(item)
    if not files.count():
        raise AssertionError("the document has no file chooser")
    accept = [a.strip().lower() for a in (files.first.get_attribute("accept") or "").split(",") if a.strip()]
    if accept != [R(context, mime).lower()]:
        raise AssertionError(f"the file chooser accepts {accept or 'any file'}, expected only {mime}")


@step('the upload controls of the document "{doc:Q}" are disabled')
def ui_upload_disabled(context, doc):
    item = _doc_item(context, doc)
    files, btns = _upload_controls(item)
    for loc in (files, btns):
        for i in range(loc.count()):
            el = loc.nth(i)
            if ui.is_enabled(el) and (el.is_visible() or el.get_attribute("type") == "file"):
                raise AssertionError(f"the document '{R(context, doc)}' has an enabled upload control")


@step('the upload controls of the document "{doc:Q}" are enabled')
def ui_upload_enabled(context, doc):
    item = _doc_item(context, doc)
    files, btns = _upload_controls(item)
    if not any(ui.is_enabled(files.nth(i)) for i in range(files.count())):
        raise AssertionError(f"the document '{R(context, doc)}' has no enabled upload control")


def _comment_box(context):
    return ui.field(ui.page(context), "Comment")


@step('the comment input is enabled')
def ui_comment_enabled(context):
    pg = ui.page(context)
    f = ui.wait_for(lambda: _comment_box(context), pg=pg)
    if not f or not ui.is_enabled(f):
        raise AssertionError("the comment input is not enabled")


@step('the comment input is disabled')
def ui_comment_disabled(context):
    pg = ui.page(context)
    ui.settle(pg, 600)
    f = _comment_box(context)
    if f is not None and ui.is_enabled(f) and f.get_attribute("readonly") is None:
        raise AssertionError("the comment input is enabled")


@step('the page shows the comment "{text:Q}" with the author "{author:Q}" and a timestamp')
def ui_comment_shown(context, text, author):
    pg = ui.page(context)
    want, who_ = R(context, text), R(context, author)

    def ok():
        item = ui.item_containing(pg, want)
        t = ui.norm(item.inner_text()) if item else ""
        return item and who_ in t and (ui.DATE_RX.search(t) or re.search(r"\d{1,2}:\d{2}", t))
    if not ui.wait_for(ok, pg=pg):
        item = ui.item_containing(pg, want)
        raise AssertionError(f"the comment '{want}' with author {who_} and a timestamp is not shown: "
                             f"{ui.norm(item.inner_text()) if item else ui.body_text(pg)[:800]}")


@step('the downloaded file has the original content of the document "{doc:Q}" of "{name:Q}"')
def ui_download_equal(context, doc, name):
    d = domain.find_document(_refresh(context, name), R(context, doc))
    mime = ((d.get("mimeType") or (d.get("documentTemplate") or {}).get("mimeType") or {}).get("value")
            or "application/pdf")
    want = domain.fixture_bytes(mime)
    got = getattr(context, "ui_download", (None, b""))[1]
    if got != want:
        raise AssertionError(f"the downloaded file ({len(got)} bytes) differs from the uploaded content "
                             f"({len(want)} bytes)")


@step('a confirmation dialog shows the text "{text:Q}"')
def ui_dialog_text(context, text):
    want = ui.norm(R(context, text))
    got = ui.wait_for(lambda: (lambda t: t if t and want in t else None)(ui.dialog_text(context)),
                      pg=ui.page(context))
    if not got:
        raise AssertionError(f"the dialog does not show '{want}': {ui.dialog_text(context)!r}")


@step('a confirmation dialog is shown')
def ui_dialog(context):
    if not (ui.session(context).pending_native or ui.find_dialog(ui.page(context))):
        raise AssertionError("no confirmation dialog is shown")


def _eidas_values(context, doc, name):
    req = _refresh(context, name)
    d = domain.find_document(req, R(context, doc))
    resp = call(context, "GET", f"/v1/onboardingRequests/{req['id']}/documents/{d['id']}/eidasAttributes",
                "notary1", record=False)
    expect(resp, 200)
    body = resp.json()
    items = body if isinstance(body, list) else body.get("attributes") or body.get("content") or []
    vals = []
    for a in items:
        v = a.get("value") if isinstance(a, dict) else None
        if isinstance(v, list):
            v = v[0] if v else None
        if v:
            vals.append(str(v))
    return vals


@step('a pop-up shows the eIDAS attributes of the document "{doc:Q}" of "{name:Q}"')
def ui_eidas_popup(context, doc, name):
    pg = ui.page(context)
    d = ui.find_dialog(pg)
    if not d:
        raise AssertionError("no pop-up is shown")
    vals = _eidas_values(context, doc, name)
    text = ui.norm(d.inner_text())
    missing = [v for v in vals if v not in text]
    if not vals or missing:
        raise AssertionError(f"the pop-up lacks the eIDAS attribute values {missing or vals}: {text[:600]}")


@step('the page shows an error message')
def ui_error(context):
    pg = ui.page(context)
    ok = ui.wait_for(lambda: ERROR_RX.search(_status_region_text(pg)) or ERROR_RX.search(ui.main_text(pg)),
                     pg=pg)
    if not ok:
        raise AssertionError(f"no error message is shown: {ui.body_text(pg)[:800]}")


@step('the page shows a success message')
def ui_success(context):
    pg = ui.page(context)
    ok = ui.wait_for(lambda: SUCCESS_RX.search(_status_region_text(pg)) or SUCCESS_RX.search(ui.main_text(pg)),
                     pg=pg)
    if not ok:
        raise AssertionError(f"no success message is shown: {ui.body_text(pg)[:800]}")


@step('the page shows a message that the user may not see this page')
def ui_forbidden(context):
    pg = ui.page(context)
    if not ui.wait_for(lambda: FORBIDDEN_RX.search(ui.main_text(pg)), pg=pg):
        raise AssertionError(f"no message that the page may not be seen: {ui.body_text(pg)[:600]}")


@step('the UI called the operation "{operation:Q}"')
def ui_called(context, operation):
    op = R(context, operation)
    if not ui.wait_for(lambda: ui.called(context, op), pg=ui.page(context)):
        raise AssertionError(f"the UI did not call {op}; calls: "
                             f"{[(m, u.split('?')[0]) for m, u, _ in ui.session(context).calls if '/v1' in u or '/tier1' in u]}")


@step('the UI did not call the operation "{operation:Q}"')
def ui_not_called(context, operation):
    ui.settle(ui.page(context), 800)
    if ui.called(context, R(context, operation)):
        raise AssertionError(f"the UI called {operation}")


@step('the page shows the expiry instant of the request "{name:Q}", whatever its label')
def ui_expiry_instant(context, name):
    """The API carries no expiry instant: it is the last status change plus the expiration
    timeframe of the template (D12). The page must show that day, whatever the label."""
    import datetime as _dt
    pg = ui.page(context)
    req = _refresh(context, name)
    inst = req.get("expirationTimestamp") or req.get("expirationDate") or req.get("expiresAt")
    candidates = [inst] if inst else []
    if not inst:
        n, unit = req.get("expirationTimeframe"), req.get("expirationTimeframeTimeUnit")
        start = _dt.datetime.fromisoformat(req["lastStatusUpdateTimestamp"].replace("Z", "+00:00"))
        if n and unit:
            if unit == "YEAR":
                try:
                    candidates.append(start.replace(year=start.year + n).isoformat())
                except ValueError:
                    pass
                candidates.append((start + _dt.timedelta(days=365 * n)).isoformat())
            else:
                hours = {"HOUR": 1, "DAY": 24}[unit] * n
                candidates.append((start + _dt.timedelta(hours=hours)).isoformat())
    if not candidates:
        raise AssertionError(f"the request has no expiry instant or timeframe: {sorted(req)}")
    if not ui.wait_for(lambda: any(ui.shows_date(ui.body_text(pg), c) for c in candidates), pg=pg):
        raise AssertionError(f"the page does not show the expiry day {candidates}: {ui.body_text(pg)[:800]}")

# ---- accessibility (WCAG 2.1 AA) -------------------------------------------------------

@step('the page has no WCAG 2.1 AA violations')
def ui_axe(context):
    pg = ui.page(context)
    ui.settle(pg, 800)
    violations = ui.axe_check(pg)
    context.a11y = violations
    if violations:
        lines = [f"{v['id']} ({v.get('impact')}): {v.get('help')} [{len(v.get('nodes', []))} nodes] "
                 f"e.g. {v['nodes'][0].get('target') if v.get('nodes') else ''}" for v in violations]
        raise AssertionError("WCAG 2.1 AA violations on " + pg.url + ":\n  " + "\n  ".join(lines))

