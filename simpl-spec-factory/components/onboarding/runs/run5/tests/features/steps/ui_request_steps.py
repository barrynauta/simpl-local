"""UI steps: creation page, request lists, request detail pages, comments, documents, review actions,
identity attributes on a request, eIDAS data, CSR upload and credential download."""
import datetime as dt
import json
import re

from behave import step

from ui_common import (R, click_button, click_create, as_json, body, button, button_or_link, comment_box, comment_submit, config, dialog,
                       dialog_confirm_button, doc_block, domain, expect, field, goto, has_enabled_upload, main,
                       norm, open_request, open_tab_if_any, pg, read_req, request_id, section, shows_date,
                       text_in, ui, ui_calls, upload_controls, visible, wait_dialog, wait_doc_block, wait_text,
                       DATE_RX, TIME_RX, parse_shown_date)
from onb import stubs

# ---------------------------------------------------------------- creation page

CREATE_FIELDS = {
    "organisation name": re.compile(r"organi[sz]ation\s+name", re.I),
    "organisation contact email": re.compile(r"contact\s+e-?mail", re.I),
    "participant type": re.compile(r"participant\s+type", re.I),
}


def _create_field(context, name):
    return field(pg(context), CREATE_FIELDS[name])


@step('{user:U} opens the onboarding request creation page')
@step('the user opens the request creation page')
def open_create(context, user=None):
    goto(context, ui.url(context, "applicant_list"))
    click_create(context)


@step('the creation form has the fields "{names:Q}"')
def create_fields(context, names):
    for n in [x.strip() for x in names.split(",")]:
        expect(_create_field(context, n).first, f"field {n}").to_be_visible()


@step('the browser shows the onboarding request creation page')
def shows_create(context):
    create_fields(context, "organisation name, organisation contact email, participant type")


@step('every field of the creation form has a visible label')
def every_label(context):
    form = _create_field(context, "organisation name").first.locator("xpath=ancestor::form[1]")
    problems = form.evaluate("""f => {
        const out = [];
        for (const el of f.querySelectorAll('input:not([type=hidden]), select, textarea')) {
            if (el.offsetParent === null) continue;
            let texts = [];
            for (const l of (el.labels || [])) if (l.offsetParent !== null) texts.push(l.innerText.trim());
            const ids = (el.getAttribute('aria-labelledby') || '').split(/\\s+/).filter(Boolean);
            for (const id of ids) { const n = document.getElementById(id); if (n && n.offsetParent !== null) texts.push(n.innerText.trim()); }
            if (!texts.some(t => t.length)) out.push(el.name || el.id || el.type);
        }
        return out; }""")
    assert not problems, f"fields without a visible label: {problems}"


@step('the creation form does not ask for first name, last name or e-mail')
def no_personal_fields(context):
    page = pg(context)
    expect(_create_field(context, "organisation name").first).to_be_visible()
    for rx in (re.compile(r"first\s*name", re.I), re.compile(r"last\s*name|surname", re.I),
               re.compile(r"^\s*(your\s+)?e-?mail(\s+address)?\s*\*?\s*$", re.I)):
        expect(visible(page.get_by_label(rx))).to_have_count(0)


@step('the label "{label:Q}" has the tooltip "{text:Q}"')
def tooltip(context, label, text):
    page = pg(context)
    want = ui.rx(R(context, text))
    lab = visible(page.get_by_text(ui.rx(R(context, label)))).first
    expect(lab).to_be_visible()
    candidates = [lab]
    container = lab.locator("xpath=..")
    btns = visible(container.get_by_role("button"))
    candidates += [btns.nth(i) for i in range(btns.count())]
    near = visible(page.get_by_role("button", name=re.compile(re.escape(R(context, label).split()[-1]), re.I)))
    candidates += [near.nth(i) for i in range(near.count())]
    for c in candidates:
        title = c.get_attribute("title") or ""
        if want.search(title):
            return
        c.hover()
        page.wait_for_timeout(400)
        if visible(page.get_by_text(want)).count():
            return
        c.focus()
        page.wait_for_timeout(300)
        if visible(page.get_by_text(want)).count():
            return
    raise AssertionError(f"no tooltip {text!r} on the label {label!r}")


@step('the UI made no call to "{call_text:Q}"')
def no_ui_call(context, call_text):
    method, path = R(context, call_text).split(" ", 1)
    ui.settle(pg(context), 800)
    found = ui_calls(context, method, path)
    assert not found, f"the UI called {call_text}: {[c['url'] for c in found]}"


@step('the field "{name:Q}" of the creation form is empty and editable')
def field_empty(context, name):
    f = _create_field(context, name).first
    expect(f).to_be_visible()
    ui.settle(pg(context), 800)
    expect(f).to_have_value("")
    expect(f).to_be_editable()


def _select(loc, option_text):
    """Choose an option of a native select or of a combobox that opens a list."""
    tag = loc.evaluate("e => e.tagName.toLowerCase()")
    if tag == "select":
        labels = loc.evaluate("e => Array.from(e.options).map(o => o.label || o.text)")
        match = [lbl for lbl in labels if norm(lbl).lower() == option_text.lower()] or \
                [lbl for lbl in labels if option_text.lower() in norm(lbl).lower()]
        assert match, f"no option {option_text!r} in {labels}"
        loc.select_option(label=match[0])
        return
    loc.click()
    opt = visible(loc.page.get_by_role("option", name=ui.rx(option_text)))
    opt.first.click()


def _options(loc):
    tag = loc.evaluate("e => e.tagName.toLowerCase()")
    if tag == "select":
        return [norm(x) for x in loc.evaluate("e => Array.from(e.options).filter(o => !o.disabled).map(o => o.label || o.text)")]
    loc.click()
    opts = visible(loc.page.get_by_role("option"))
    out = [norm(t) for t in opts.all_inner_texts()]
    loc.page.keyboard.press("Escape")
    return out


@step('{user:U} fills the creation form with the organisation "{org:Q}", the contact email "{email:Q}" and the participant type "{ptype:Q}"')
def fill_create(context, user, org, email, ptype):
    _create_field(context, "organisation name").first.fill(R(context, org))
    _create_field(context, "organisation contact email").first.fill(R(context, email))
    _select(_create_field(context, "participant type").first, R(context, ptype))
    pg(context).wait_for_timeout(300)


@step('{user:U} fills the field "{name:Q}" with "{value:Q}"')
def fill_field(context, user, name, value):
    f = _create_field(context, name).first
    f.fill(R(context, value))
    f.blur()
    pg(context).wait_for_timeout(300)


@step('the page does not show the creation form')
def no_create_form(context):
    expect(_create_field(context, "organisation name")).to_have_count(0)
    expect(_create_field(context, "participant type")).to_have_count(0)


@step('the participant type choice offers "{label:Q}"')
def type_offers(context, label):
    f = _create_field(context, "participant type").first
    expect(f).to_be_visible()
    ui.wait_until(lambda: any(o.lower() == R(context, label).lower() for o in _options(f)),
                  message=f"participant type {label} not offered")


@step('the participant type choice does not offer "{label:Q}"')
def type_not_offered(context, label):
    f = _create_field(context, "participant type").first
    expect(f).to_be_visible()
    ui.settle(pg(context), 500)
    opts = _options(f)
    assert not any(o.lower() == R(context, label).lower() for o in opts), f"{label} offered: {opts}"


@step('the UI called "{call_text:Q}" with the template id of "{ptype:Q}" and no participant type id')
def called_with_template(context, call_text, ptype):
    method, path = R(context, call_text).split(" ", 1)
    found = ui.wait_until(lambda: ui_calls(context, method, path), message=f"the UI did not call {call_text}")
    payload = as_json(found[-1]["body"]) or {}
    tpl_id = domain.template_id(context, R(context, ptype))
    got = (payload.get("onboardingProcedureTemplate") or payload.get("onboardingTemplate") or {}).get("id") \
        or payload.get("onboardingProcedureTemplateId") or payload.get("templateId")
    assert got == tpl_id, f"template id sent {got}, expected {tpl_id}; body {payload}"
    pt = payload.get("participantType")
    assert not (isinstance(pt, dict) and pt.get("id")) and not payload.get("participantTypeId"), \
        f"a participant type id was sent: {payload}"


@step('the UI called "{call_text:Q}"')
def ui_called(context, call_text):
    method, path = R(context, call_text).split(" ", 1)
    ui.wait_until(lambda: ui_calls(context, method, path), message=f"the UI did not call {call_text}")


@step('the page shows a confirmation that the onboarding request was created')
def created_confirmation(context):
    wait_text(body(context), re.compile(r"(request|application).{0,40}(created|submitted|saved)|created successfully|success", re.I))


@step('the browser shows the detail page of the new request')
def shows_new_detail(context):
    page = pg(context)
    prefix = ui.ROUTES["applicant_detail"].split("{id}")[0]
    rx = re.compile(re.escape(prefix) + r"([0-9a-f-]{36})$")
    m = ui.wait_until(lambda: rx.search(ui.path_of(page.url)), message=f"not on a request detail page: {page.url}")
    from onb.http import call
    req = call("notary1", "GET", f"/v1/onboardingRequests/{m.group(1)}").json
    domain.remember_request(context, "NEW", req, context.ui_user)
    ui.settle(page)


@step('the browser shows the detail page of "{name:Q}"')
def shows_detail(context, name):
    page = pg(context)
    route = "applicant_detail" if config.is_applicant(context.ui_user or "applicant1") else "admin_detail"
    want = ui.path_of(ui.url(context, route, id=request_id(context, name)))
    ui.wait_until(lambda: ui.path_of(page.url) == want, message=f"browser at {page.url}, expected {want}")


@step('the browser shows the NOTARY detail page of "{name:Q}"')
def shows_admin_detail(context, name):
    page = pg(context)
    want = ui.path_of(ui.url(context, "admin_detail", id=request_id(context, name)))
    ui.wait_until(lambda: ui.path_of(page.url) == want, message=f"browser at {page.url}, expected {want}")
    ui.settle(page)


# ---------------------------------------------------------------- detail page fields

def _field_value(context, label_rx):
    """The value shown next to a label: a term and its definition, a labelled control, or a row 'label: value'."""
    page = pg(context)
    m = main(context)
    terms = visible(m.get_by_role("term").filter(has_text=label_rx))
    for i in range(terms.count()):
        t = terms.nth(i)
        if label_rx.fullmatch(norm(t.inner_text())) or label_rx.search(norm(t.inner_text())):
            dd = t.locator("xpath=following-sibling::*[1]")
            if dd.count():
                return norm(dd.inner_text())
    ctl = visible(page.get_by_label(label_rx))
    if ctl.count():
        try:
            return norm(ctl.first.input_value())
        except Exception:
            return norm(ctl.first.inner_text())
    return None


def _wait_field(context, label_rx, check, message):
    def ok():
        v = _field_value(context, label_rx)
        return v is not None and check(v)
    ui.wait_until(ok, message=f"{message}; shown: {_field_value(context, label_rx)!r}")


STATUS_RX = re.compile(r"^\s*(request\s+)?status\s*$", re.I)


def _label_rx(label):
    return re.compile(r"^\s*" + r"\s+".join(re.escape(p) for p in label.split()) + r"\s*:?\s*$", re.I)


@step('the detail page shows the status label "{label:Q}"')
def detail_status(context, label):
    want = norm(R(context, label)).lower()
    _wait_field(context, STATUS_RX, lambda v: want in v.lower(), f"status label {label} not shown")


@step('the page shows the status label "{label:Q}" for the request "{name:Q}"')
def status_for_request(context, label, name):
    detail_status(context, label)


@step('the detail page shows the organisation "{org:Q}" and the status label "{label:Q}"')
def detail_org_status(context, org, label):
    detail_org(context, org)
    detail_status(context, label)


@step('the detail page shows the organisation "{org:Q}"')
def detail_org(context, org):
    wait_text(main(context), R(context, org))


@step('the detail page shows the participant type "{label:Q}"')
def detail_ptype(context, label):
    want = R(context, label).lower()
    _wait_field(context, _label_rx("Participant type"), lambda v: want == v.lower(), f"participant type {label}")


@step('the detail page shows the requester e-mail "{email:Q}"')
def detail_requester(context, email):
    want = R(context, email).lower()
    _wait_field(context, re.compile(r"(requester|applicant)\s+e-?mail", re.I), lambda v: want == v.lower(),
                f"requester e-mail {email}")


@step('the detail page shows the contact e-mail "{email:Q}"')
def detail_contact(context, email):
    want = R(context, email).lower()
    _wait_field(context, re.compile(r"contact\s+e-?mail", re.I), lambda v: want == v.lower(), f"contact e-mail {email}")


@step('the detail page shows "{value:Q}" under the label "{label:Q}"')
def detail_under_label(context, value, label):
    want = R(context, value).lower()
    lab = R(context, label)
    words = [w for w in re.split(r"\W+", lab) if w]
    rx = re.compile(r"\s+".join(re.escape(w).replace("organisation", "organi[sz]ation").replace("email", "e-?mail")
                                for w in (x.lower() for x in words)), re.I)
    _wait_field(context, rx, lambda v: want == v.lower(), f"{value} under {label}")


def _iso(req, *keys):
    for k in keys:
        if req.get(k):
            return req[k]
    raise AssertionError(f"the request has none of {keys}")


@step('the detail page shows the request date of "{name:Q}"')
def detail_request_date(context, name):
    req = read_req(context, name)
    iso = _iso(req, "creationTimestamp", "submissionTimestamp")
    _wait_field(context, re.compile(r"request\s+date|created|creation\s+date|submitted", re.I),
                lambda v: shows_date(v, iso), f"request date of {name} ({iso})")


@step('the detail page shows the last update date of "{name:Q}"')
def detail_update_date(context, name):
    req = read_req(context, name)
    iso = _iso(req, "updateTimestamp", "lastStatusUpdateTimestamp")
    _wait_field(context, re.compile(r"last\s+(update|change|modification)|updated", re.I),
                lambda v: shows_date(v, iso), f"last update date of {name} ({iso})")


@step('the detail page shows the decision time of "{name:Q}"')
def detail_decision_time(context, name):
    req = read_req(context, name)
    iso = _iso(req, "lastStatusUpdateTimestamp", "updateTimestamp")
    text = norm(main(context).inner_text())
    ui.wait_until(lambda: shows_date(norm(main(context).inner_text()), iso),
                  message=f"decision time of {name} ({iso}) not shown: {text[:400]}")


@step('the detail page shows the expiration date of "{name:Q}"')
def detail_expiry(context, name):
    req = read_req(context, name)
    unit = {"HOUR": "hours", "DAY": "days", "YEAR": "days"}[req.get("expirationTimeframeTimeUnit") or "DAY"]
    n = req.get("expirationTimeframe") or 0
    if req.get("expirationTimeframeTimeUnit") == "YEAR":
        n *= 365
    base = dt.datetime.fromisoformat(_iso(req, "lastStatusUpdateTimestamp", "creationTimestamp").replace("Z", "+00:00"))
    exp = (base + dt.timedelta(**{unit: n})).isoformat()
    _wait_field(context, re.compile(r"expir", re.I), lambda v: shows_date(v, exp, slack_days=1),
                f"expiration date of {name} (about {exp})")


@step('the detail page lists the documents "{names:Q}"')
@step('the document section lists "{names:Q}"')
def lists_documents(context, names):
    for n in [x.strip() for x in R(context, names).split(",")]:
        wait_doc_block(context, n)


@step('the detail page does not show a CSR link or a credential download')
def no_csr(context):
    page = pg(context)
    ui.settle(page, 500)
    rx = re.compile(r"\bcsr\b|certificate signing|credential", re.I)
    expect(visible(page.get_by_role("button", name=rx).or_(page.get_by_role("link", name=rx)))).to_have_count(0)


@step('the detail page does not show the name of a Governance Authority user')
def no_ga_name(context):
    ui.settle(pg(context), 500)
    text = main(context).inner_text()
    for u in config.MANAGEMENT_USERS:
        assert not re.search(rf"\b{u}\b", text, re.I), f"the page shows the management user {u}"


@step('the detail page shows the rejection cause "{cause:Q}"')
def rejection_cause(context, cause):
    wait_text(main(context), R(context, cause))


@step('the detail page shows the rejection cause "{cause:Q}" with the decision time')
def rejection_cause_time(context, cause):
    rejection_cause(context, cause)
    name = context.last_request_name or "R1"
    detail_decision_time(context, name)


@step('the detail page shows the text "{text:Q}"')
def detail_text(context, text):
    wait_text(main(context), R(context, text))


@step('the detail page shows the literal text "{text:Q}"')
def literal_text(context, text):
    t = R(context, text)
    wait_text(main(context), t)
    inner = re.sub(r"<[^>]+>", "", t)
    if inner != t:
        tags = main(context).locator("b, strong, i, em, script").filter(has_text=re.compile(re.escape(inner)))
        assert tags.count() == 0, f"the text {t!r} is rendered as markup"


# ---------------------------------------------------------------- opening pages


@step('{user:U} opens the detail page of "{name:Q}"')
@step('the user opens the onboarding request "{name:Q}"')
@step('the user opens the detail page of the request "{name:Q}"')
def open_detail(context, name, user=None):
    open_request(context, name)


@step('{user:U} opens the NOTARY detail page of "{name:Q}"')
@step('{user:U} opens the notary detail page of "{name:Q}"')
def open_admin_detail(context, user, name):
    open_request(context, name, admin=True)


@step('{user:U} opens the documents tab of the NOTARY detail page of "{name:Q}"')
def open_admin_docs(context, user, name):
    open_request(context, name, admin=True)
    open_tab_if_any(context, "Documents")


@step('{user:U} opens the Recap tab of the NOTARY detail page of "{name:Q}"')
def open_admin_recap(context, user, name):
    open_request(context, name, admin=True)
    open_tab_if_any(context, "Recap")


@step('{user:U} opens the Identity Attributes tab of the NOTARY detail page of "{name:Q}"')
def open_admin_ia(context, user, name):
    open_request(context, name, admin=True)
    open_tab_if_any(context, "Identity Attributes")


@step('on the dashboard the user opens the tab "{name:Q}"')
def dashboard_tab(context, name):
    open_tab_if_any(context, R(context, name))


# ---------------------------------------------------------------- request lists

def _table(context):
    t = visible(pg(context).get_by_role("table")).first
    expect(t).to_be_visible()
    return t


def _headers(context):
    t = _table(context)
    return [norm(h) for h in visible(t.get_by_role("columnheader")).all_inner_texts()]


def _rows(context):
    t = _table(context)
    rows = t.get_by_role("row")
    out = []
    for i in range(rows.count()):
        r = rows.nth(i)
        if r.get_by_role("cell").count():
            out.append(r)
    return out


def _row_cells(row):
    return [norm(c) for c in row.get_by_role("cell").all_inner_texts()]


# D34 (settled): the column SIMPL-275 calls "last update date" is "Last change date" (updateTimestamp).
COLUMN_NAMES = {"last update date": ["last update date", "last change date"]}


def _names(name):
    """The accepted texts of a column or sort option: the spec's name plus the decided one (D34)."""
    return COLUMN_NAMES.get(norm(name).lower(), [norm(name).lower()])


def _col(context, name):
    hs = [h.lower() for h in _headers(context)]
    for alias in _names(name):
        rxs = re.compile(r"^\s*" + re.escape(alias).replace(r"\ ", r"\s+") + r"\s*$", re.I)
        for i, h in enumerate(hs):
            if rxs.match(h):
                return i
    raise AssertionError(f"no column {name} in {hs}")


def _row_of_org(context, org):
    rows = visible(_table(context).get_by_role("row").filter(has_text=ui.rx(org)))
    return rows


@step('the request table has the columns "{names:Q}"')
def table_columns(context, names):
    def ok():
        hs = [h.lower() for h in _headers(context)]
        return all(n.strip().lower() in hs for n in names.split(","))
    ui.wait_until(ok, message=f"columns {names} not all shown; headers {_headers(context)}")


@step('the request table has a row with the organisation "{org:Q}" and the status label "{label:Q}"')
def row_org_status(context, org, label):
    org = R(context, org)
    want = R(context, label).lower()
    expect(_row_of_org(context, org).first).to_be_visible()
    i = _col(context, "Request Status") if any(h.lower() == "request status" for h in _headers(context)) \
        else _col(context, "Status")
    ui.wait_until(lambda: _row_cells(_row_of_org(context, org).first)[i].lower() == want,
                  message=f"row {org} has not the status {label}")


@step('the request table has a row with the organisation "{org:Q}"')
@step('the table shows a row with "{org:Q}"')
def row_org(context, org):
    expect(_row_of_org(context, R(context, org)).first).to_be_visible()


@step('the request table has no row with the organisation "{org:Q}"')
def no_row_org(context, org):
    ui.settle(pg(context), 500)
    if not visible(pg(context).get_by_role("table")).count():
        return  # an empty list may show a message instead of a table
    expect(_row_of_org(context, R(context, org))).to_have_count(0)


@step('that row shows the requester e-mail "{email:Q}", the participant type "{ptype:Q}" and the request date of "{name:Q}"')
def that_row(context, email, ptype, name):
    req = read_req(context, name)
    row = _row_of_org(context, req["organization"]).first
    cells = _row_cells(row)
    text = " | ".join(cells)
    assert R(context, email).lower() in text.lower(), f"no e-mail {email} in {text}"
    assert any(c.lower() == R(context, ptype).lower() for c in cells), f"no participant type {ptype} in {text}"
    assert shows_date(text, req["creationTimestamp"]), f"no request date of {name} in {text}"


@step('the request list can be filtered by "{a:Q}" and "{b:Q}"')
def can_filter(context, a, b):
    for name in (a, b):
        expect(field(pg(context), ui.rx(name, whole=True)).first, f"filter {name}").to_be_visible()


def _sort_choice(context):
    loc = field(pg(context), re.compile(r"^\s*sort(\s+by)?\s*$", re.I))
    return loc.first if loc.count() else None


@step('the request list can be sorted by "{names:Q}"')
def can_sort(context, names):
    for n in [x.strip() for x in names.split(",")]:
        _assert_sortable(context, n)


@step('the request list offers sorting by "{a:Q}" and "{b:Q}"')
def offers_sort(context, a, b):
    for n in (a, b):
        _assert_sortable(context, n)


def _assert_sortable(context, name):
    for alias in _names(name):
        hdr = visible(_table(context).get_by_role("columnheader").get_by_role("button", name=ui.rx(alias, whole=True)))
        if hdr.count():
            return
    sel = _sort_choice(context)
    assert sel is not None, f"no sort control for {name}"
    opts = [o.lower() for o in _sort_options(sel)]
    assert any(a in opts for a in _names(name)), f"sorting by {name} not offered: {opts}"


def _sort_options(sel):
    return [norm(x) for x in sel.evaluate("e => Array.from(e.options || []).map(o => o.label || o.text)")]


def _apply_filters(context):
    page = pg(context)
    b = visible(main(context).get_by_role("button", name=re.compile(r"^\s*(search|apply|filter)", re.I)))
    if b.count():
        b.first.click()
    else:
        page.keyboard.press("Enter")
    ui.settle(page, 600)


@step('{user:U} filters the request list by the organisation "{org:Q}"')
def filter_org(context, user, org):
    field(pg(context), re.compile(r"organi[sz]ation", re.I)).first.fill(R(context, org))
    _apply_filters(context)


@step('{user:U} filters the request list by the requester e-mail "{email:Q}"')
def filter_email(context, user, email):
    field(pg(context), re.compile(r"e-?mail", re.I)).first.fill(R(context, email))
    _apply_filters(context)


def _set_status_filter(context, label):
    sel = field(pg(context), re.compile(r"^\s*(request\s+)?status\s*$", re.I)).first
    _select(sel, R(context, label))


@step('{user:U} filters the request list by the status "{label:Q}"')
def filter_status(context, user, label):
    _set_status_filter(context, label)
    _apply_filters(context)


@step('{user:U} filters the request list by the status "{label:Q}" and the requester e-mail "{email:Q}"')
def filter_status_email(context, user, label, email):
    _set_status_filter(context, label)
    field(pg(context), re.compile(r"e-?mail", re.I)).first.fill(R(context, email))
    _apply_filters(context)


@step('the request table shows a message that no requests are available')
def no_requests_msg(context):
    wait_text(main(context), re.compile(r"no (onboarding )?requests|no results|no data|nothing found|no records", re.I))


@step('the request list has a filter section')
def filter_section(context):
    page = pg(context)
    loc = visible(page.get_by_role("form").or_(page.get_by_role("search")).or_(page.get_by_role("region", name=re.compile("filter", re.I))))
    expect(loc.first).to_be_visible()
    expect(field(page, re.compile(r"status", re.I)).first).to_be_visible()


@step('every row of the request table has the status label "{label:Q}"')
def every_row_status(context, label):
    want = R(context, label).lower()
    i = _col(context, "Status")

    def ok():
        rows = _rows(context)
        return rows and all(_row_cells(r)[i].lower() == want for r in rows)
    ui.wait_until(ok, message=f"not every row has the status {label}")


@step('every row of the request table has the requester e-mail "{email:Q}"')
def every_row_email(context, email):
    want = R(context, email).lower()
    i = _col(context, "Requester email")

    def ok():
        rows = _rows(context)
        return rows and all(_row_cells(r)[i].lower() == want for r in rows)
    ui.wait_until(ok, message=f"not every row has the e-mail {email}")


@step('{user:U} sets the page size of the request list to its smallest value')
def smallest_page(context, user):
    sel = field(pg(context), re.compile(r"per page|page size|rows|items", re.I)).first
    opts = _sort_options(sel)
    nums = sorted(int(o) for o in opts if o.strip().isdigit())
    sel.select_option(label=str(nums[0]))
    ui.settle(pg(context), 600)
    context.page_size = nums[0]


@step('{user:U} sorts the request list by "{col:Q}" {direction}')
def sort_by(context, user, col, direction):
    page = pg(context)
    col = R(context, col)
    sel = _sort_choice(context)
    opts = [o.lower() for o in _sort_options(sel)] if sel is not None else []
    hit = next((a for a in _names(col) if a in opts), None)
    if hit:
        _select(sel, next(o for o in _sort_options(sel) if o.lower() == hit))
        d = field(page, re.compile(r"direction|order", re.I))
        if d.count():
            _select(d.first, "Ascending" if direction == "ascending" else "Descending")
        _apply_filters(context)
        return
    hdr = visible(_table(context).get_by_role("columnheader").filter(
        has=page.get_by_role("button", name=re.compile("|".join(ui.rx(a, whole=True).pattern for a in _names(col)), re.I)))).first
    want = "ascending" if direction == "ascending" else "descending"
    for _ in range(3):
        if (hdr.get_attribute("aria-sort") or "") == want:
            return
        hdr.get_by_role("button").first.click()
        ui.settle(page, 500)
    assert hdr.get_attribute("aria-sort") == want, f"could not sort {col} {direction}"


def _column_dates(context, col):
    i = _col(context, col)
    return [parse_shown_date(_row_cells(r)[i]) for r in _rows(context)]


def _sorted(vals, direction):
    return vals == sorted(vals, reverse=(direction == "descending"))


@step('the rows are sorted by "{col:Q}" {direction}')
def rows_sorted(context, col, direction):
    ui.wait_until(lambda: _sorted(_column_dates(context, col), direction),
                  message=f"rows not sorted by {col} {direction}")


@step('the rows over all pages are sorted by "{col:Q}" {direction}')
def rows_sorted_all_pages(context, col, direction):
    page = pg(context)
    dates, orgs = [], []
    org_i = _col(context, "Organisation name")
    for _ in range(20):
        rows = _rows(context)
        dates += _column_dates(context, col)
        orgs += [_row_cells(r)[org_i] for r in rows]
        nxt = visible(page.get_by_role("button", name=re.compile(r"next", re.I)))
        if not nxt.count() or not nxt.first.is_enabled():
            break
        nxt.first.click()
        ui.settle(page, 500)
    context.all_page_orgs = orgs
    assert _sorted(dates, direction), f"rows over all pages not sorted by {col} {direction}: {dates}"


@step('every request "{names:Q}" appears on exactly one page')
def each_once(context, names):
    orgs = context.all_page_orgs
    for n in [x.strip() for x in names.split(",")]:
        org = context.saved[n]["organization"]
        assert orgs.count(org) == 1, f"{org} appears {orgs.count(org)} times over the pages"


@step('{user:U} clicks the row with the organisation "{org:Q}"')
def click_row(context, user, org):
    row = _row_of_org(context, R(context, org)).first
    expect(row).to_be_visible()
    target = visible(row.get_by_role("link").or_(row.get_by_role("button")))
    (target.first if target.count() else row).click()
    ui.settle(pg(context))


@step('{user:U} clicks the eye icon of "{name:Q}"')
def click_eye(context, user, name):
    org = context.saved[R(context, name)]["organization"]
    row = _row_of_org(context, org).first
    expect(row).to_be_visible()
    cells = row.get_by_role("cell")
    last = cells.nth(cells.count() - 1)
    target = visible(last.get_by_role("link").or_(last.get_by_role("button")))
    expect(target.first).to_be_visible()
    target.first.click()
    ui.settle(pg(context))


@step('the row of "{name:Q}" shows the badge "{badge:Q}"')
def row_badge(context, name, badge):
    org = context.saved[R(context, name)]["organization"]
    expect(_row_of_org(context, org).first).to_contain_text(ui.rx(R(context, badge)))


@step('the row of "{name:Q}" does not show the badge "{badge:Q}"')
def row_no_badge(context, name, badge):
    org = context.saved[R(context, name)]["organization"]
    row = _row_of_org(context, org).first
    expect(row).to_be_visible()
    expect(row).not_to_contain_text(ui.rx(R(context, badge)))


# ---------------------------------------------------------------- comments


@step('the detail page shows a comment text area and a submit button')
def comment_area(context):
    expect(comment_box(context).first).to_be_visible()
    expect(comment_box(context).first).to_be_editable()
    expect(comment_submit(context)).to_be_visible()


@step('{user:U} types the comment "{text:Q}" and submits it')
def type_comment(context, user, text):
    write_comment(context, text)
    send_comment(context)


@step('the user writes the comment "{text:Q}"')
def write_comment(context, text):
    box = comment_box(context).first
    expect(box).to_be_editable()
    box.fill(R(context, text))


@step('the user sends the comment')
def send_comment(context):
    b = comment_submit(context)
    expect(b).to_be_enabled()
    b.click()
    ui.settle(pg(context))


def _comment_entry(context, text):
    """The element of one comment: the list item / article / row that holds the text."""
    sec = section(context, re.compile(r"comment", re.I))
    rx = ui.rx(text)
    for role in ("listitem", "article", "row", "group"):
        loc = visible(sec.get_by_role(role).filter(has_text=rx))
        if loc.count():
            return loc.last
    loc = visible(sec.get_by_text(rx))
    if loc.count():
        return loc.last.locator("xpath=..")
    return None


@step('the comment "{text:Q}" is shown below the comment area with a timestamp and the author "{user:Q}"')
@step('the comment "{text:Q}" is shown with a timestamp and the username "{user:Q}"')
def comment_shown(context, text, user):
    text, user = R(context, text), R(context, user)

    def ok():
        e = _comment_entry(context, text)
        if not e:
            return False
        t = norm(e.inner_text())
        return _by(user, t) and (DATE_RX.search(t) or TIME_RX.search(t))
    ui.wait_until(ok, message=f"comment {text!r} by {user} with a timestamp not shown")
    box = comment_box(context)
    if box.count():
        e = _comment_entry(context, text)
        bb, eb = box.first.bounding_box(), e.bounding_box()
        assert eb["y"] >= bb["y"], "the comment is not below the comment area"


@step('the comment "{text:Q}" is still shown')
def comment_still(context, text):
    ui.wait_until(lambda: _comment_entry(context, R(context, text)), message=f"comment {text} not shown")


@step('the comment history shows "{a:Q}" by "{ua:Q}" before "{b:Q}" by "{ub:Q}"')
def comment_order(context, a, ua, b, ub):
    a, ua, b, ub = (R(context, x) for x in (a, ua, b, ub))
    ea = ui.wait_until(lambda: _comment_entry(context, a), message=f"comment {a} not shown")
    eb = ui.wait_until(lambda: _comment_entry(context, b), message=f"comment {b} not shown")
    assert _by(ua, ea.inner_text()), f"comment {a} not by {ua}"
    assert _by(ub, eb.inner_text()), f"comment {b} not by {ub}"
    # 'before' = earlier in the history. The criteria (SIMPL-4690/AC5, SIMPL-4655/AC5) fix no display order,
    # so the shown times are compared (equal times, same minute, are accepted), not the place on the page.
    ta, tb = _entry_time(ea), _entry_time(eb)
    assert ta and tb, f"the comments show no time: {ea.inner_text()!r} / {eb.inner_text()!r}"
    assert ta <= tb, f"{a} ({ta}) is not before {b} ({tb})"


def _by(user, text):
    return re.search(rf"(?<![A-Za-z0-9_]){re.escape(user)}(?![A-Za-z_])", text)


def _entry_time(entry):
    t = norm(entry.inner_text())
    m = re.search(r"(\d{4}-\d{2}-\d{2}[ T]?\d{1,2}:\d{2}(:\d{2})?)", t)
    if m:
        try:
            return parse_shown_date(re.sub(r"(\d{2})T?(\d{1,2}:)", r"\1 \2", m.group(1), count=1))
        except AssertionError:
            return None
    return None


@step('the comment area is disabled or absent')
def comment_disabled(context):
    ui.settle(pg(context), 500)
    box = comment_box(context)
    if box.count():
        if box.first.is_editable():
            expect(comment_submit(context)).to_be_disabled()
            raise AssertionError("the comment text area is enabled")


@step('the comment area is enabled')
def comment_enabled(context):
    expect(comment_box(context).first).to_be_editable()


# ---------------------------------------------------------------- documents


@step('the document list shows the document "{name:Q}" as mandatory with the MIME type "{mime:Q}"')
def doc_mandatory(context, name, mime):
    blk = wait_doc_block(context, R(context, name))
    t = norm(blk.inner_text())
    assert re.search(r"mandatory\s*:?\s*(yes|true)|\brequired\b|\bmandatory\b(?!\s*:?\s*no)", t, re.I), \
        f"{name} not shown as mandatory: {t}"
    assert R(context, mime).lower() in t.lower(), f"{name} does not show the MIME type {mime}: {t}"


@step('the document list shows the document "{name:Q}" as optional')
def doc_optional(context, name):
    blk = wait_doc_block(context, R(context, name))
    t = norm(blk.inner_text())
    assert re.search(r"optional|mandatory\s*:?\s*(no|false)|not mandatory", t, re.I), f"{name} not optional: {t}"


@step('the document list shows the document "{name:Q}"')
@step('the page shows the document "{name:Q}" in the document list')
def doc_shown(context, name):
    wait_doc_block(context, R(context, name))


@step('the document section lists "{name:Q}" with its file name')
def doc_with_filename(context, name):
    blk = wait_doc_block(context, R(context, name))
    req = read_req(context, context.last_request_name)
    doc = domain.find_document(req, R(context, name))
    expect(blk).to_contain_text(doc["filename"])


def _expect_download(context, click):
    page = pg(context)
    with page.expect_download(timeout=ui.WAIT_MS) as info:
        click()
    context.last_download = info.value
    return info.value


@step('{user:U} clicks the download link of the document "{name:Q}"')
def click_download(context, user, name):
    blk = wait_doc_block(context, R(context, name))
    rx = re.compile(r"download|\.\w{2,4}\b", re.I)
    target = visible(blk.get_by_role("link", name=rx).or_(blk.get_by_role("button", name=rx)))
    expect(target.first).to_be_visible()
    _expect_download(context, target.first.click)


@step('the browser downloads a file equal to the fixture "{name:Q}"')
def download_equals(context, name):
    d = context.last_download
    with open(d.path(), "rb") as fh:
        got = fh.read()
    assert got == domain.fixture_bytes(R(context, name)), f"downloaded {len(got)} bytes, not the fixture {name}"


@step('the document section shows the requested document "{name:Q}" with its MIME type')
def requested_doc_mime(context, name):
    blk = wait_doc_block(context, R(context, name))
    expect(blk).to_contain_text(re.compile(r"\b[a-z]+/[a-z0-9.+-]+\b", re.I))


@step('the document "{name:Q}" has an enabled upload control')
def doc_upload_enabled(context, name):
    blk = wait_doc_block(context, R(context, name))
    ui.wait_until(lambda: has_enabled_upload(blk), message=f"no enabled upload control for {name}")


@step('the document "{name:Q}" has no enabled upload control')
@step('the upload controls of the document "{name:Q}" are disabled')
def doc_upload_disabled(context, name):
    blk = wait_doc_block(context, R(context, name))
    ui.settle(pg(context), 500)
    assert not has_enabled_upload(blk), f"{name} has an enabled upload control"


@step('no document has an enabled upload control')
def no_upload(context):
    ui.settle(pg(context), 800)
    assert not has_enabled_upload(main(context)), "a document has an enabled upload control"


@step('the page shows no message about waiting for the review')
def no_wait_msg(context):
    ui.settle(pg(context), 500)
    expect(main(context)).not_to_contain_text(re.compile(r"after the review|review has (been )?completed", re.I))


@step('the page shows the badge "{badge:Q}" next to the status label "{label:Q}"')
def badge_next_to_status(context, badge, label):
    detail_status(context, label)
    wait_text(main(context), R(context, badge))


@step('the document "{name:Q}" shows a message that it can be uploaded only after the review has completed')
def doc_after_review(context, name):
    blk = wait_doc_block(context, R(context, name))
    expect(blk).to_contain_text(re.compile(r"after the review", re.I))


@step('the document "{name:Q}" shows the note "{note:Q}"')
def doc_note(context, name, note):
    blk = wait_doc_block(context, R(context, name))
    expect(blk).to_contain_text(ui.rx(R(context, note)))


@step('the upload control of "{name:Q}" accepts only "{mime:Q}"')
def accepts_only(context, name, mime):
    blk = wait_doc_block(context, R(context, name))
    files, _ = upload_controls(blk)
    expect(files.first).to_be_attached()
    accept = (files.first.get_attribute("accept") or "").lower()
    parts = [p.strip() for p in accept.split(",") if p.strip()]
    ok_values = {R(context, mime).lower(), ".pdf"} if R(context, mime).lower() == "application/pdf" else {R(context, mime).lower()}
    assert parts and set(parts) <= ok_values, f"the file chooser accepts {accept!r}"


def _pick(context, name, data, filename, mime):
    blk = wait_doc_block(context, R(context, name))
    files, buttons = upload_controls(blk)
    payload = {"name": filename, "mimeType": mime, "buffer": data}
    if files.count():
        files.first.set_input_files(payload)
    else:
        with pg(context).expect_file_chooser() as fc:
            buttons.first.click()
        fc.value.set_files(payload)
    ui.settle(pg(context), 800)


MIMES = {"pdf": "application/pdf", "png": "image/png", "jpeg": "image/jpeg", "json": "application/json",
         "text": "text/plain"}


@step('{user:U} picks the fixture "{fx:Q}" for the document "{name:Q}"')
def pick_fixture(context, user, fx, name):
    fx = R(context, fx)
    _pick(context, name, domain.fixture_bytes(fx), domain.MIME_FIXTURE.get(MIMES.get(fx, ""), f"sample.{fx}"),
          MIMES.get(fx, "application/octet-stream"))


@step('{user:U} picks the fixture "{fx:Q}" with the file name "{filename:Q}" for the document "{name:Q}"')
def pick_fixture_named(context, user, fx, filename, name):
    fx = R(context, fx)
    _pick(context, name, domain.fixture_bytes(fx), R(context, filename), MIMES.get(fx, "application/octet-stream"))


@step('the document "{name:Q}" shows the file name "{filename:Q}" and an upload date')
def doc_filename_date(context, name, filename):
    blk = wait_doc_block(context, R(context, name))
    expect(blk).to_contain_text(R(context, filename))
    expect(blk).to_contain_text(DATE_RX)


def _fail_route(context, method, path_rx, status=500):
    page = pg(context)

    def handler(route):
        if route.request.method == method and re.search(path_rx, route.request.url.split("?")[0]):
            route.fulfill(status=status, content_type="application/problem+json",
                          body=json.dumps({"title": "Injected failure", "status": status}))
        else:
            route.fallback()
    page.route("**/*", handler)


@step('the upload call of the UI will fail')
def upload_fails(context):
    pg(context)
    for m in ("PATCH", "PUT", "POST"):
        _fail_route(context, m, r"/onboardingRequests/[^/]+/documents(/[^/]+)?$")


@step('the UI call "{call_text:Q}" will fail')
def ui_call_fails(context, call_text):
    pg(context)
    method, path = R(context, call_text).split(" ", 1)
    path = path.replace("/v1/", "/").split("/", 1)[1] if path.startswith("/v1/") else path
    _fail_route(context, method, re.escape("/" + path.lstrip("/")) + "$")


@step("the UI's call to \"{op:Q}\" fails")
def ui_op_fails(context, op):
    paths = {"getOnboardingTemplates": ("GET", r"/onboardingProcedureTemplates$"),
             "getParticipantTypes": ("GET", r"/participantTypes$")}
    method, rx = paths[R(context, op)]
    pg(context)
    _fail_route(context, method, rx)


# ---------------------------------------------------------------- submit, approve, reject, revision


@step('the page confirms that the request was submitted')
def confirms_submitted(context):
    wait_text(body(context), re.compile(r"submitted", re.I))


@step('the page confirms that the request was approved')
def confirms_approved(context):
    wait_text(body(context), re.compile(r"(was|has been|successfully|request)\s+approved|approved successfully", re.I))


@step('the page confirms that the request was rejected')
def confirms_rejected(context):
    wait_text(body(context), re.compile(r"(was|has been|successfully|request)\s+rejected|rejected successfully", re.I))


@step('the page confirms that a revision was requested')
def confirms_revision(context):
    wait_text(body(context), re.compile(r"revision.{0,60}requested|requested.{0,60}revision|sent back", re.I))


@step('a dialog with a text area for the rejection cause is shown')
def reject_dialog(context):
    d = wait_dialog(context)
    expect(visible(d.get_by_role("textbox", name=re.compile(r"cause|reason", re.I))).first).to_be_visible()


@step('{user:U} types the rejection cause "{cause:Q}" and confirms the dialog')
def type_cause(context, user, cause):
    d = wait_dialog(context)
    visible(d.get_by_role("textbox", name=re.compile(r"cause|reason", re.I))).first.fill(R(context, cause))
    b = dialog_confirm_button(d)
    expect(b).to_be_enabled()
    b.click()
    ui.settle(pg(context))
    context.last_request_name = context.last_request_name or "R1"


@step('the confirm button of the dialog is disabled while the rejection cause is empty')
def reject_confirm_disabled(context):
    d = wait_dialog(context)
    box = visible(d.get_by_role("textbox", name=re.compile(r"cause|reason", re.I))).first
    expect(box).to_have_value("")
    expect(dialog_confirm_button(d)).to_be_disabled()
    box.fill("   ")
    expect(dialog_confirm_button(d)).to_be_disabled()
    box.fill("")


@step('the confirm button of the dialog is disabled')
def confirm_disabled(context):
    d = wait_dialog(context)
    expect(dialog_confirm_button(d)).to_be_disabled()


@step('a pop-up warns that the participant will be onboarded without identity attributes')
def warn_no_attributes(context):
    d = wait_dialog(context)
    expect(d).to_contain_text(re.compile(r"without (any )?(identity )?attributes|no identity attributes", re.I))


@step('a pop-up shows "{text:Q}"')
def popup_text(context, text):
    d = wait_dialog(context)
    expect(d).to_contain_text(ui.rx(R(context, text).rstrip("?. ")))


@step('the Security Attributes Provider no longer lists the identity attribute "{code:Q}"')
def sap_drops(context, code):
    code = R(context, code)
    page = json.loads(json.dumps(stubs.IDENTITY_ATTRIBUTE_PAGE))
    page["items"] = [i for i in page["items"] if i["code"] != code]
    page["total"] = page["pageSize"] = len(page["items"])
    stubs._scenario_mapping(context, {"priority": 1, "request": {"method": "GET", "urlPathPattern": "(.*)/identityAttributes"},
                                      "response": stubs._json_response(200, page)})


def _additional_doc_action(context):
    return button_or_link(main(context), re.compile(r"(request|add|ask).{0,20}(additional|more|new)?\s*document", re.I))


@step('the action to request an additional document is disabled or absent')
def addl_doc_disabled(context):
    ui.settle(pg(context), 500)
    b = _additional_doc_action(context)
    if b.count():
        expect(b.first).to_be_disabled()


@step('the action to request an additional document is enabled')
def addl_doc_enabled(context):
    expect(_additional_doc_action(context).first).to_be_enabled()


@step('{user:U} opens the dialog to request an additional document')
def open_addl_doc(context, user):
    b = _additional_doc_action(context)
    expect(b.first).to_be_enabled()
    b.first.click()
    wait_dialog(context)


# SIMPL-13256/AC2 and AC3 give the message as an example: 'Make sure to click the "Request review" button to
# allow the applicant to upload this document.' Either the word revision or that example text satisfies them.
REVISION_RX = re.compile(r"revision|click\s+the\s+.{0,3}Request\s+review.{0,3}\s+button\s+to\s+allow\s+the\s+applicant\s+to\s+upload", re.I)


@step('the dialog shows a message that a revision must be requested so the applicant can upload the document')
def dialog_revision_msg(context):
    d = wait_dialog(context)
    expect(d).to_contain_text(REVISION_RX)


@step('{user:U} requests the additional document "{desc:Q}" with the MIME type "{mime:Q}" in the dialog')
def request_addl_doc(context, user, desc, mime):
    if not dialog(context).count() or not dialog(context).is_visible():
        open_addl_doc(context, user)
    d = wait_dialog(context)
    field(d, re.compile(r"description|name", re.I)).first.fill(R(context, desc))
    _select(field(d, re.compile(r"mime", re.I)).first, R(context, mime))
    b = dialog_confirm_button(d)
    expect(b).to_be_enabled()
    b.click()
    ui.settle(pg(context))


@step('the document "{name:Q}" in the list shows a message that a revision must be requested so the applicant can upload it')
def doc_revision_msg(context, name):
    blk = wait_doc_block(context, R(context, name))
    expect(blk).to_contain_text(REVISION_RX)


@step('the document "{name:Q}" in the list shows a message that the applicant has not uploaded it')
def doc_not_uploaded(context, name):
    blk = wait_doc_block(context, R(context, name))
    expect(blk).to_contain_text(re.compile(r"not (yet )?(been )?uploaded|has not uploaded|no file", re.I))


@step('the dialog has the fields "{names:Q}"')
def dialog_fields(context, names):
    d = wait_dialog(context)
    for n in [x.strip() for x in names.split(",")]:
        rx = re.compile(r"mime", re.I) if "mime" in n.lower() else ui.rx(n)
        expect(field(d, rx).first, f"dialog field {n}").to_be_visible()


@step('{user:U} fills only the description "{desc:Q}" in the dialog')
def fill_desc_only(context, user, desc):
    d = wait_dialog(context)
    field(d, re.compile(r"description", re.I)).first.fill(R(context, desc))


@step('the document list shows the document "{name:Q}" as requested and without content')
def doc_requested_empty(context, name):
    blk = wait_doc_block(context, R(context, name))
    expect(blk).to_contain_text(re.compile(r"no file|not (yet )?uploaded|without content|requested", re.I))


# ---------------------------------------------------------------- rules on a request


@step('the rule "{name:Q}" is shown as "{state:Q}"')
@step('the dashboard shows the rule "{name:Q}" as running')
def rule_state(context, name, state="IN PROGRESS"):
    name = R(context, name)
    want = re.compile(r"in[\s_]progress|running|evaluating|pending", re.I) if state.upper() in ("IN PROGRESS", "RUNNING") \
        else ui.rx(state)

    def ok():
        for role in ("row", "listitem", "article", "group"):
            loc = visible(main(context).get_by_role(role).filter(has_text=ui.rx(name)))
            for i in range(loc.count()):
                if want.search(loc.nth(i).inner_text()):
                    return True
        return False
    ui.wait_until(ok, message=f"rule {name} not shown as {state}")


@step('the dashboard shows the field "{label:Q}" with value "{value:Q}"')
def dashboard_field(context, label, value):
    if R(context, label).lower() == "status":
        return detail_status(context, value)
    want = R(context, value).lower()
    _wait_field(context, _label_rx(R(context, label)), lambda v: want in v.lower(), f"{label} = {value}")


@step('on the dashboard the user clicks "{name:Q}"')
def dashboard_click(context, name):
    click_button(context, name)


# ---------------------------------------------------------------- identity attributes on a request


def _ia_section(context):
    return section(context, re.compile(r"identity\s+attributes", re.I))


@step('the Recap tab lists the identity attribute "{code:Q}"')
def recap_lists(context, code):
    wait_text(main(context), R(context, code))


@step('the pop-up lists "{codes:Q}" and not "{other:Q}"')
def popup_lists_not(context, codes, other):
    popup_lists(context, codes)
    d = wait_dialog(context)
    expect(d).not_to_contain_text(R(context, other))


@step('the pop-up lists "{codes:Q}"')
def popup_lists(context, codes):
    d = wait_dialog(context)
    for c in [x.strip() for x in R(context, codes).split(",")]:
        expect(d).to_contain_text(c)


@step('{user:U} selects "{codes:Q}" in the pop-up and adds it')
@step('{user:U} selects "{codes:Q}" in the pop-up and adds them')
@step('on the template page the user selects "{codes:Q}" in the pop-up and adds it')
def select_in_popup(context, codes, user=None):
    d = wait_dialog(context)
    for c in [x.strip() for x in R(context, codes).split(",")]:
        rx = re.compile(re.escape(c))
        box = visible(d.get_by_role("checkbox", name=rx))
        if box.count():
            box.first.check()
            continue
        opt = visible(d.get_by_role("option", name=rx).or_(d.get_by_role("row").filter(has_text=rx)))
        expect(opt.first).to_be_visible()
        opt.first.click()
    b = dialog_confirm_button(d)
    expect(b).to_be_enabled()
    b.click()
    ui.settle(pg(context), 500)


@step('the pop-up is closed')
def popup_closed(context):
    page = pg(context)
    expect(visible(page.get_by_role("dialog").or_(page.get_by_role("alertdialog")))).to_have_count(0)


@step('the Identity Attributes tab lists "{codes:Q}"')
def ia_lists(context, codes):
    sec = _ia_section(context)
    for c in [x.strip() for x in R(context, codes).split(",")]:
        expect(sec).to_contain_text(c)


@step('{user:U} clicks the trash icon of the identity attribute "{code:Q}"')
def trash_attribute(context, user, code):
    code = R(context, code)
    sec = _ia_section(context)
    rx = re.compile(re.escape(code))
    b = visible(sec.get_by_role("button", name=rx))
    if not b.count():
        item = visible(sec.get_by_role("listitem").or_(sec.get_by_role("row")).filter(has_text=rx)).first
        b = visible(item.get_by_role("button"))
    expect(b.first).to_be_visible()
    b.first.click()
    ui.settle(pg(context), 400)
    d = dialog(context)
    if d.count() and d.is_visible():
        dialog_confirm_button(d).click()
        ui.settle(pg(context), 400)


@step('the identity attributes of "{name:Q}" are "{codes:Q}"')
def request_attributes(context, name, codes):
    want = sorted(c.strip() for c in R(context, codes).split(",") if c.strip())

    def ok():
        req = read_req(context, name)
        return sorted(i.get("code") for i in req.get("identityAttributes") or []) == want
    ui.wait_until(ok, message=f"identity attributes of {name} are not {want}: "
                              f"{[i.get('code') for i in read_req(context, name).get('identityAttributes') or []]}")


# ---------------------------------------------------------------- eIDAS data


@step('the eIDAS data of "{name:Q}" has not been retrieved yet')
def eidas_not_retrieved(context, name):
    req = read_req(context, name)
    doc = next((d for d in req.get("documents") or [] if d.get("type") == "EIDAS"), None)
    assert doc is not None and not doc.get("hasContent"), f"the eIDAS document of {name} already has data"


@step('a pop-up shows the eIDAS attribute "{attr:Q}" with the value "{value:Q}"')
def eidas_popup(context, attr, value):
    d = wait_dialog(context)
    name = R(context, attr)
    words = re.sub(r"(?<=[a-z])(?=[A-Z])", " ", name)  # an attribute name may be shown as words: PersonIdentifier
    expect(d).to_contain_text(re.compile("|".join(re.escape(x) for x in {name, words}), re.I))
    expect(d).to_contain_text(R(context, value))


# ---------------------------------------------------------------- CSR and credentials (D78)

CSR_RX = re.compile(r"\bcsr\b|certificate signing request", re.I)


def _csr_controls(context):
    page = pg(context)
    area = visible(page.get_by_role("textbox", name=CSR_RX))
    files = page.locator("input[type=file]").filter(has=page.locator("xpath=self::*"))
    upload = visible(page.get_by_role("button", name=re.compile(r"(upload|send|submit).{0,20}csr|csr.{0,20}(upload|send|submit)", re.I)))
    return area, files, upload


@step('the page shows a field to upload or paste a CSR')
def csr_field(context):
    area, _, upload = _csr_controls(context)
    ui.wait_until(lambda: area.count() or upload.count() or visible(pg(context).get_by_label(CSR_RX)).count(),
                  message="no field to upload or paste a CSR")


@step('the page does not show a field to upload a CSR')
def no_csr_field(context):
    page = pg(context)
    ui.settle(page, 800)
    expect(visible(page.get_by_label(CSR_RX))).to_have_count(0)
    expect(visible(page.get_by_role("button", name=CSR_RX))).to_have_count(0)


@step('the CSR input and its upload button are enabled')
def csr_enabled(context):
    area, _, upload = _csr_controls(context)
    inp = visible(pg(context).get_by_label(CSR_RX)).first
    expect(inp).to_be_enabled()
    expect(upload.first).to_be_visible()
    if area.count():
        area.first.fill(open(ui.fixture_path("csr-valid.pem")).read())
    expect(upload.first).to_be_enabled()
    if area.count():
        area.first.fill("")


@step('the CSR input and its upload button are disabled')
def csr_disabled(context):
    _, _, upload = _csr_controls(context)
    inp = visible(pg(context).get_by_label(CSR_RX))
    ui.wait_until(lambda: inp.count() or upload.count(), message="no CSR controls shown")
    for i in range(inp.count()):
        expect(inp.nth(i)).to_be_disabled()
    for i in range(upload.count()):
        expect(upload.nth(i)).to_be_disabled()


@step('{user:U} uploads the fixture CSR "{fx:Q}" and submits it')
def upload_csr(context, user, fx):
    page = pg(context)
    pem = open(ui.fixture_path(f"csr-{R(context, fx)}.pem")).read()
    area, _, upload = _csr_controls(context)
    expect(upload.first).to_be_visible()
    if area.count():
        area.first.fill(pem)
    else:
        inp = page.locator("input[type=file]")
        inp.first.set_input_files({"name": "request.csr", "mimeType": "application/pkcs10", "buffer": pem.encode()})
    expect(upload.first).to_be_enabled()
    upload.first.click()
    ui.settle(page)


@step('the page shows a message that the CSR was processed successfully')
def csr_ok(context):
    wait_text(body(context), re.compile(r"csr.{0,60}(success|uploaded|processed|accepted)|(success|uploaded|processed).{0,60}csr", re.I))


@step('the page shows a message that the CSR is invalid')
def csr_invalid(context):
    wait_text(body(context), re.compile(r"invalid|not valid|error|failed|could not", re.I))


@step('the page shows a message that the credential is already installed')
def credential_installed(context):
    wait_text(body(context), re.compile(r"already|installed|credential.{0,40}(issued|exists|linked)", re.I))


@step('the page shows a message that the credential was downloaded')
def credential_downloaded(context):
    wait_text(body(context), re.compile(r"download", re.I))


@step('the Identity Provider answers the CSR upload with status {code:d}')
def idp_csr_fails(context, code):
    stubs._scenario_mapping(context, {"priority": 1, "request": {"method": "PUT", "urlPathPattern": "(.*)/participants/[^/]+/csr"},
                                      "response": {"status": code, "headers": {"Content-Type": "application/problem+json"},
                                                   "jsonBody": {**stubs.PROBLEM_ERROR, "status": code, "title": "Bad Request"}}})


@step('the Identity Provider answers the credential creation with status {code:d}')
def idp_create_fails(context, code):
    stubs._scenario_mapping(context, {"priority": 1, "request": {"method": "POST", "urlPathPattern": "(.*)/participants/[^/]+/credentials"},
                                      "response": {"status": code, "headers": {"Content-Type": "application/problem+json"},
                                                   "jsonBody": {**stubs.PROBLEM_ERROR, "status": code}}})


@step('the Identity Provider answers the credential read with status {code:d}')
def idp_read_fails(context, code):
    stubs._scenario_mapping(context, {"priority": 1, "request": {"method": "GET", "urlPathPattern": "(.*)/credentials/[^/]+"},
                                      "response": {"status": code, "headers": {"Content-Type": "application/problem+json"},
                                                   "jsonBody": {**stubs.PROBLEM_ERROR, "status": code}}})


@step('the Identity Provider reports an installed CSR for the participant')
def idp_installed(context):
    stubs._scenario_mapping(context, {"priority": 1, "request": {"method": "GET", "urlPathPattern": "(.*)/participants/[^/]+/credentials"},
                                      "response": stubs._json_response(200, stubs.CREDENTIALS_PAGE_WITH_CSR)})


@step('the Identity Provider reports no installed CSR for the participant')
def idp_not_installed(context):
    stubs._scenario_mapping(context, {"priority": 1, "request": {"method": "GET", "urlPathPattern": "(.*)/participants/[^/]+/credentials"},
                                      "response": stubs._json_response(200, stubs.CREDENTIALS_PAGE_NO_CSR)})


@step('the browser downloads a file named "{filename:Q}"')
def downloaded_named(context, filename):
    d = ui.wait_until(lambda: context.ui_downloads[-1] if context.ui_downloads else None,
                      message="the browser downloaded no file")
    assert d.suggested_filename == R(context, filename), f"downloaded {d.suggested_filename}"


@step('the browser downloads no file')
def no_download(context):
    pg(context).wait_for_timeout(2000)
    assert not context.ui_downloads, f"the browser downloaded {[d.suggested_filename for d in context.ui_downloads]}"
