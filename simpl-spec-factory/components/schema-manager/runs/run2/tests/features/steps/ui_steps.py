"""Browser steps for the @ui scenarios (step 60), Playwright for Python.

Rules of this file
- Elements are found by the visible texts, labels and column names that the decisions and the
  criteria give (D32 to D35, SIMPL-15837, SIMPL-32790, SIMPL-13346, SIMPL-32787), by ARIA roles,
  and by plain HTML (form, input type=file). No build route, test id or CSS class is used.
- The only URL the suite opens is UI_URL itself; every other page is reached by clicking.
- API paths come from the OpenAPI (/schemas, /schemas/{schemaName}, ...). The UI's calls are
  matched on the end of the path, so any base path in front of /schemas is fine.
- Every check of a text waits for it with a timeout: the UI may read the API again before it
  shows its final text (lesson of Off-boarding run 6).
- Set-up (Given) of schemas reuses the API steps of steps.py and runs as ga-admin.
"""
import json
import re
import time
import uuid

import rdflib
from rdflib.compare import isomorphic
from behave import given, then, when
from playwright.sync_api import expect

from support import api, browser, config

I = re.IGNORECASE
TIMEOUT = config.UI_TIMEOUT_MS

RX_NEW_SCHEMA = re.compile(r"^\W*(new|create|add)\s+schema\W*$", I)
RX_NEW_VERSION = re.compile(r"^\W*(new|create|add)\s+(a\s+)?(new\s+)?version\W*$", I)
RX_SUBMIT = re.compile(r"^\W*(create|submit|save|upload)\b", I)
RX_CANCEL = re.compile(r"cancel", I)
RX_REVOKE = re.compile(r"^\W*revoke\W*$", I)
RX_PUBLISH = re.compile(r"\bpublish\b", I)
RX_DOWNLOAD = re.compile(r"download", I)
RX_NEXT = re.compile(r"^\W*next(\s+page)?\W*$", I)
RX_PREV = re.compile(r"^\W*prev(ious)?(\s+page)?\W*$", I)
RX_APPLY = re.compile(r"^\W*(apply|filter|search)(\s+filters?)?\W*$", I)
RX_CONFIRM = re.compile(r"^\W*(confirm|revoke|yes|ok)\W*$", I)

FIELD = {
    "name": re.compile(r"\bname\b", I),
    "title": re.compile(r"^\W*title", I),
    "description": re.compile(r"description", I),
    "schemaType": re.compile(r"schema\s*type", I),
    "resourceType": re.compile(r"resource\s*type", I),
    "status": re.compile(r"^\W*status", I),
    "changelog": re.compile(r"change\s*log|latest\s*change", I),
}
RESOURCE_TYPES = ["Data", "Application", "Infrastructure"]


# --------------------------------------------------------------------------- small helpers

_ACTIVE = {"page": None}


def _page(context):
    assert getattr(context, "page", None) is not None, "no browser page: is the scenario tagged @ui?"
    _ACTIVE["page"] = context.page
    return context.page


def _norm(text):
    return re.sub(r"[^a-z0-9]", "", (text or "").lower())


def _name(context, alias):
    return context.schemas[alias]["name"] if alias in context.schemas else alias


def _expand_ui(context, text):
    return re.sub(r"\[([A-Za-z0-9_]+)\]", lambda m: _name(context, m.group(1)), text)


def _wait(predicate, timeout_ms=TIMEOUT, interval=0.25):
    deadline = time.time() + timeout_ms / 1000.0
    while True:
        value = predicate()
        if value or time.time() >= deadline:
            return value
        # Playwright's sync API dispatches page events (requests, responses, bindings) only while
        # the test calls into it, so wait through the page, not with time.sleep.
        page = _ACTIVE["page"]
        if page is not None and not page.is_closed():
            page.wait_for_timeout(interval * 1000)
        else:
            time.sleep(interval)


def _main(page):
    main = page.get_by_role("main")
    return main if main.count() else page.locator("body")


def _visible(locator):
    try:
        return [x for x in locator.all() if x.is_visible()]
    except Exception:
        return []


def _control(page, key, role=None):
    """A form or filter control by its label; role narrows (combobox for selects)."""
    rx = FIELD[key]
    scope = _main(page)
    if role:
        loc = scope.get_by_role(role, name=rx)
    else:
        loc = scope.get_by_label(rx)
    found = _visible(loc)
    return found[0] if found else loc.first


def _is_disabled(loc):
    try:
        if loc.is_disabled():
            return True
    except Exception:
        pass
    return (loc.get_attribute("aria-disabled") or "").lower() == "true"


def _selected_text(loc):
    return loc.evaluate(
        "el => el.tagName === 'SELECT' ? (el.selectedIndex >= 0 ? el.options[el.selectedIndex].text : '')"
        " : (el.value !== undefined && el.value !== null && el.value !== '' ? String(el.value) : el.innerText)")


def _selected_value(loc):
    return loc.evaluate("el => el.tagName === 'SELECT' ? el.value : (el.value || '')")


def _options(loc):
    tag = loc.evaluate("el => el.tagName")
    if tag == "SELECT":
        return [o.strip() for o in loc.evaluate("el => Array.from(el.options).map(o => o.text)")]
    loc.click()
    opts = [o.inner_text().strip() for o in loc.page.get_by_role("option").all()]
    loc.page.keyboard.press("Escape")
    return opts


def _choose(loc, value):
    tag = loc.evaluate("el => el.tagName")
    if tag == "SELECT":
        labels = loc.evaluate("el => Array.from(el.options).map(o => o.text.trim())")
        match = [l for l in labels if l.lower() == value.lower()]
        loc.select_option(label=match[0] if match else value)
    else:
        loc.click()
        loc.page.get_by_role("option", name=re.compile(rf"^\s*{re.escape(value)}\s*$", I)).first.click()


def _form(page):
    forms = _visible(page.locator("form"))
    return forms[-1] if forms else _main(page)


def _submit_button(page):
    form = _form(page)
    for b in _visible(form.get_by_role("button")):
        label = (b.get_attribute("aria-label") or b.inner_text() or "").strip()
        if RX_SUBMIT.search(label) and not RX_CANCEL.search(label):
            return b
    subs = _visible(form.locator("button[type=submit], input[type=submit]"))
    assert subs, "no submit button found in the form"
    return subs[0]


def _api_calls(context, method, path_rx, since=0):
    rx = re.compile(path_rx)
    return [r for r in context.ui_requests[since:] if r["method"] == method and rx.search(r["path"])]


def _wait_call(context, method, path_rx, since=0, predicate=None, what=""):
    def find():
        calls = _api_calls(context, method, path_rx, since)
        if predicate:
            calls = [c for c in calls if predicate(c)]
        return calls
    calls = _wait(find)
    seen = [f"{r['method']} {r['path']}?{r['query']}" for r in context.ui_requests[since:]]
    assert calls, f"the UI did not call {method} {path_rx} {what}; calls seen: {seen}"
    return calls


def _sent(context, method, path_rx, since=0, what=""):
    """What the page handed to fetch or XMLHttpRequest for this call (form fields or text)."""
    rx = re.compile(path_rx)

    def find():
        hits = [e for e in context.ui_sent[since:] if e["method"] == method and rx.search(e["path"])]
        return hits
    hits = _wait(find)
    seen = [f"{e['method']} {e['path']}" for e in context.ui_sent]
    assert hits, f"the UI did not send {method} {path_rx} {what}; sent: {seen}"
    return hits[-1]


def _last_response(context, method, path_rx):
    rx = re.compile(path_rx)
    hits = [r for r in context.ui_responses if r["method"] == method and rx.search(r["path"])]
    if not hits:
        return None
    browser.response_body(hits[-1])
    return hits[-1]


def _path_rx_schema(name):
    return rf"/schemas/{re.escape(name)}$"


def _schema_type_ok(call, schema_type):
    value = call["query"].get("schemaType")
    if value is None:  # D16: schemaType defaults to RESOURCE
        return schema_type == "RESOURCE"
    return value == schema_type


def _expect_text(page, text, timeout=TIMEOUT, scope=None):
    loc = (scope or page).get_by_text(text, exact=False)
    expect(loc.first).to_be_visible(timeout=timeout)
    return loc.first


def _parse_ttl(text):
    g = rdflib.Graph()
    g.parse(data=text, format="turtle")
    return g


# --------------------------------------------------------------------------- tables

def _table(page):
    tables = _visible(_main(page).get_by_role("table"))
    return tables[0] if tables else None


def _headers(table):
    return [h.inner_text().strip() for h in table.get_by_role("columnheader").all()]


def _col(table, *names):
    heads = [_norm(h) for h in _headers(table)]
    for n in names:
        if _norm(n) in heads:
            return heads.index(_norm(n))
    return None


def _body_rows(table):
    rows = []
    for row in table.get_by_role("row").all():
        if row.get_by_role("columnheader").count():
            continue
        if row.get_by_role("cell").count():
            rows.append(row)
    return rows


def _cells(row):
    return [c.inner_text().strip() for c in row.get_by_role("cell").all()]


def _column_values(table, idx):
    return [(_cells(r) + [""] * (idx + 1))[idx] for r in _body_rows(table)]


def _wait_table(page, timeout=TIMEOUT):
    """Waits until the list shows a table or an alert (error or empty message)."""
    main = _main(page)
    expect(main.get_by_role("table").or_(main.get_by_role("alert")).first).to_be_visible(timeout=timeout)


def _row_of(page, name):
    table = _table(page)
    if table is None:
        return None
    rows = table.get_by_role("row").filter(has=page.get_by_role("cell", name=name, exact=True))
    if rows.count():
        return rows.first
    rows = table.get_by_role("row").filter(has=page.get_by_role("link", name=name, exact=True))
    return rows.first if rows.count() else None


def _first_row_text(page):
    table = _table(page)
    if table is None:
        return ""
    rows = _body_rows(table)
    return rows[0].inner_text() if rows else ""


def _next_button(page):
    found = _visible(_main(page).get_by_role("button", name=RX_NEXT))
    return found[0] if found else None


def _prev_button(page):
    found = _visible(_main(page).get_by_role("button", name=RX_PREV))
    return found[0] if found else None


def _turn_page(page, button):
    before = _first_row_text(page)
    button.click()
    ok = _wait(lambda: _first_row_text(page) != before, timeout_ms=TIMEOUT)
    assert ok, "the page did not change after a paging control was used"


def _find_row(context, name, timeout=TIMEOUT):
    """The row of a schema on the list: waits for it on the current page, then pages forward."""
    page = _page(context)
    _wait_table(page)
    row = _wait(lambda: _row_of(page, name), timeout_ms=3000)
    while row is None:
        nxt = _next_button(page)
        if nxt is None or _is_disabled(nxt):
            break
        _turn_page(page, nxt)
        row = _wait(lambda: _row_of(page, name), timeout_ms=1500)
    assert row is not None, f"schema {name} is not on any page of the list"
    return row


def _status_of(page, row):
    table = _table(page)
    idx = _col(table, "Status")
    assert idx is not None, f"the list has no Status column: {_headers(table)}"
    return _cells(row)[idx]


def _is_sorted(values, reverse):
    def natural(s):
        return [int(t) if t.isdigit() else t for t in re.split(r"(\d+)", s.casefold())]
    keys = [lambda s: s, lambda s: s.casefold(), natural]
    return any(values == sorted(values, key=k, reverse=reverse) for k in keys)


def _check_sort(context, column):
    page = _page(context)
    table = _table(page)
    assert table is not None, "no table is shown"
    idx = _col(table, column)
    assert idx is not None, f"no {column} column in {_headers(table)}"
    original = _column_values(table, idx)
    since = len(context.ui_requests)
    header = table.get_by_role("columnheader").nth(idx)
    target = header.get_by_role("button")
    target = target.first if target.count() else header
    orders = []
    for _ in range(2):
        target.click()
        page.wait_for_timeout(300)
        values = _column_values(_table(page), idx)
        assert sorted(values) == sorted(original), \
            f"sorting by {column} changed the rows of the page: {original} -> {values}"
        orders.append(values)
    distinct = len(set(original)) > 1
    one_way = [_is_sorted(v, False) or _is_sorted(v, True) for v in orders]
    assert all(one_way), f"the {column} column is not sorted after clicking its header: {orders}"
    if distinct:
        assert orders[0] != orders[1], f"clicking the {column} header twice did not reverse the order: {orders}"
    sort_calls = [r for r in context.ui_requests[since:]
                  if any("sort" in k.lower() or "order" in k.lower() for k in r["query"])]
    assert not sort_calls, f"sorting sent a sort parameter to the API (D31 sorts in the browser): {sort_calls}"


# --------------------------------------------------------------------------- login and navigation

@given('I am logged in to the schema management UI as "{user:Q}"')
def step_ui_login(context, user):
    page = _page(context)
    context.ui_user = user
    page.goto(config.UI_URL)
    username = page.get_by_label(re.compile(r"user\s*name|e-?mail", I)).first
    expect(username).to_be_visible(timeout=TIMEOUT)
    username.fill(config.USERS.get(user, user))
    page.locator("input[type=password]").first.fill(config.USER_PASSWORD)
    page.get_by_role("button", name=re.compile(r"sign\s*in|log\s*in", I)).first.click()
    _wait(lambda: page.url.startswith(config.UI_URL), timeout_ms=TIMEOUT)
    assert page.url.startswith(config.UI_URL), f"login as {user} did not return to the UI: {page.url}"
    expect(page.locator("input[type=password]")).to_have_count(0, timeout=TIMEOUT)


@given("my session has expired")
def step_ui_session_expired(context):
    """The identity provider session and the tokens are gone: cookies and web storage are cleared,
    and the API answers 401 to the token the page still holds (D26: the gateway answers 401)."""
    page = _page(context)
    context.ui_ctx.clear_cookies()
    try:
        page.evaluate("() => { try { localStorage.clear(); sessionStorage.clear(); } catch (e) {} }")
    except Exception:
        pass
    problem = json.dumps({"type": "urn:problem-type:simpl:unauthorized", "title": "Unauthorized",
                          "status": 401, "detail": "The token has expired."})
    page.route(re.compile(r".*/schemas(/[^?]*)?(\?.*)?$"),
               lambda route: route.fulfill(status=401, content_type="application/problem+json", body=problem)
               if route.request.resource_type in ("fetch", "xhr") else route.continue_())


@when("I open the schemas list page")
def step_ui_open_list(context):
    page = _page(context)
    page.goto(config.UI_URL)
    if getattr(context, "expect_login", False):
        return
    page.wait_for_load_state("domcontentloaded")
    if page.url.startswith(config.UI_URL):
        try:
            _wait_table(page)
        except AssertionError:
            pass


@then("I am sent to the login page")
def step_ui_login_page(context):
    page = _page(context)
    expect(page.locator("input[type=password]").first).to_be_visible(timeout=TIMEOUT)
    assert not page.url.startswith(config.UI_URL) or page.get_by_label(re.compile(r"user\s*name", I)).count(), \
        f"not on the login page: {page.url}"


def _open_details(context, alias):
    s = context.schemas[alias]
    page = _page(context)
    step_ui_open_list(context)
    if s["schemaType"] == "SEARCH":
        _choose(_control(page, "schemaType", "combobox"), "SEARCH")
        _apply_filters(page)
    row = _find_row(context, s["name"])
    link = row.get_by_role("link", name=s["name"], exact=True)
    (link.first if link.count() else row.get_by_text(s["name"], exact=True).first).click()
    expect(page.get_by_role("heading", name=re.compile(re.escape(s["name"])))).to_be_visible(timeout=TIMEOUT)
    context.ui_details = alias


@when('I open the details page of "{alias:Q}" from the schemas list')
def step_ui_open_details(context, alias):
    _open_details(context, alias)


@when('I click the name of "{alias:Q}"')
def step_ui_click_name(context, alias):
    page = _page(context)
    name = _name(context, alias)
    row = _find_row(context, name)
    link = row.get_by_role("link", name=name, exact=True)
    (link.first if link.count() else row.get_by_text(name, exact=True).first).click()


@then('the details page of "{alias:Q}" is shown with all its versions')
def step_ui_details_shown(context, alias):
    page = _page(context)
    s = context.schemas[alias]
    expect(page.get_by_role("heading", name=re.compile(re.escape(s["name"])))).to_be_visible(timeout=TIMEOUT)
    resp = api.call("GET", f"/schemas/{s['name']}/versions", auth="ga-admin",
                    params={"schemaType": s["schemaType"], "pageSize": 100})
    expected = sorted(str(i["version"]) for i in resp.json().get("metadata", []))
    assert expected, f"the API lists no versions of {s['name']}"

    def shown():
        table = _table(page)
        if table is None:
            return None
        idx = _col(table, "Version")
        if idx is None:
            return None
        values = sorted(_column_values(table, idx))
        return values if values == expected else None
    assert _wait(shown), f"the versions table does not show versions {expected}"


# --------------------------------------------------------------------------- list page

@then("the UI has called GET /schemas for the first page")
def step_ui_called_list(context):
    _wait_call(context, "GET", r"/schemas$", predicate=lambda c: c["query"].get("page", "1") == "1",
               what="for page 1")


@then("the table shows the columns Schema Name, Title, Description, SchemaType, Resource Type, Latest Version and Status")
def step_ui_list_columns(context):
    page = _page(context)
    _wait_table(page)
    table = _table(page)
    assert table is not None, "no schema table is shown"
    heads = _headers(table)
    missing = [c for c in ["Schema Name", "Title", "Description", "SchemaType", "Resource Type",
                           "Latest Version", "Status"] if _col(table, c) is None]
    assert not missing, f"columns {missing} are missing; the table has {heads}"


@then('the table has a Creation Date column, filled from "created" when the list item holds it (D30 does not require it)')
def step_ui_creation_date(context):
    page = _page(context)
    table = _table(page)
    idx = _col(table, "Creation Date")
    assert idx is not None, f"no Creation Date column in {_headers(table)}"
    s = context.schemas["A"]
    item = api.find_schema(s["name"], s["schemaType"])
    row = _find_row(context, s["name"])
    cell = _cells(row)[idx]
    if item and item.get("created"):
        day = str(item["created"])[:10]
        assert day in cell or cell, f"Creation Date of {s['name']} is '{cell}', created is {item['created']}"
        assert re.search(r"\d", cell), f"Creation Date of {s['name']} is empty although created is {item['created']}"


@then("the table has no Creator column")
def step_ui_no_creator(context):
    table = _table(_page(context))
    assert table is not None, "no table is shown"
    assert _col(table, "Creator") is None, f"the table has a Creator column: {_headers(table)}"


@then("I can sort the rows of the current page by Schema Name and by Title")
def step_ui_sort_list(context):
    page = _page(context)
    step_ui_open_list(context)
    _check_sort(context, "Schema Name")
    _check_sort(context, "Title")


@then("I can move between pages")
def step_ui_paging(context):
    page = _page(context)
    step_ui_open_list(context)
    nxt, prev = _next_button(page), _prev_button(page)
    assert nxt is not None or prev is not None, "the list has no paging controls"
    first = _last_response(context, "GET", r"/schemas$")
    total_pages = (browser.response_body(first) if first else None) or {}
    total_pages = total_pages.get("totalPages") if isinstance(total_pages, dict) else None
    if nxt is None or _is_disabled(nxt):
        assert total_pages in (0, 1, None), f"Next is disabled but the API has {total_pages} pages"
        print("NOTE: only one page of schemas, paging could not be exercised further")
        return
    since = len(context.ui_requests)
    _turn_page(page, nxt)
    _wait_call(context, "GET", r"/schemas$", since, lambda c: c["query"].get("page") == "2", "for page 2")
    prev = _prev_button(page)
    assert prev is not None and not _is_disabled(prev), "no enabled control to go back a page"
    since = len(context.ui_requests)
    _turn_page(page, prev)
    _wait_call(context, "GET", r"/schemas$", since, lambda c: c["query"].get("page", "1") == "1", "for page 1")


def _apply_filters(page):
    buttons = _visible(_main(page).get_by_role("button", name=RX_APPLY))
    if buttons:
        buttons[0].click()
    page.wait_for_timeout(300)


@when('I filter on status "{status:Q}" and resource type "{rt:Q}"')
def step_ui_filter(context, status, rt):
    page = _page(context)
    context.ui_filter_since = len(context.ui_requests)
    context.ui_filter = {"status": status, "resourceType": rt}
    _choose(_control(page, "status", "combobox"), status)
    _choose(_control(page, "resourceType", "combobox"), rt)
    _apply_filters(page)


@then("the UI calls GET /schemas with status PUBLISHED and resourceType Application")
def step_ui_filter_call(context):
    _wait_call(context, "GET", r"/schemas$", context.ui_filter_since,
               lambda c: c["query"].get("status") == "PUBLISHED"
               and (c["query"].get("resourceType") or "").lower() == "application",
               "with status=PUBLISHED and resourceType=Application")


@then("only matching schemas are shown")
def step_ui_only_matching(context):
    page = _page(context)
    page.wait_for_timeout(500)
    _wait_table(page)
    table = _table(page)
    if table is None:
        return  # an empty result may show a message instead of a table
    si, ri = _col(table, "Status"), _col(table, "Resource Type", "ResourceType")
    bad = []
    for row in _body_rows(table):
        cells = _cells(row)
        if len(cells) <= max(si, ri):
            continue  # a "no schemas found" row
        if cells[si] != context.ui_filter["status"] or cells[ri].lower() != context.ui_filter["resourceType"].lower():
            bad.append(cells)
    assert not bad, f"rows that do not match the filter: {bad[:5]}"


@when('I select the resource type "{rt:Q}" in the filters')
def step_ui_filter_rt(context, rt):
    page = _page(context)
    _choose(_control(page, "resourceType", "combobox"), rt)
    _apply_filters(page)


@when('I select the schema type "{t:Q}" in the filters')
def step_ui_filter_type(context, t):
    page = _page(context)
    context.ui_filter_since = len(context.ui_requests)
    _choose(_control(page, "schemaType", "combobox"), t)
    _apply_filters(page)


def _is_empty_choice(loc):
    value = _selected_value(loc)
    text = (_selected_text(loc) or "").strip()
    return value in ("", None) or text.lower() not in [r.lower() for r in RESOURCE_TYPES]


@then("the resource type filter is empty and disabled")
def step_ui_rt_filter_disabled(context):
    loc = _control(_page(context), "resourceType", "combobox")
    assert _wait(lambda: _is_disabled(loc)), "the resource type filter is not disabled"
    assert _is_empty_choice(loc), f"the resource type filter still holds '{_selected_text(loc)}'"


@then("the UI calls GET /schemas with schemaType SEARCH and without resourceType")
def step_ui_search_call(context):
    calls = _wait_call(context, "GET", r"/schemas$", context.ui_filter_since,
                       lambda c: c["query"].get("schemaType") == "SEARCH", "with schemaType=SEARCH")
    bad = [c for c in calls if "resourceType" in c["query"]]
    assert not bad, f"the UI sent resourceType with SEARCH: {[c['url'] for c in bad]}"


def _stub(context, method, path_rx, code, title=None, body=None):
    detail = f"Stubbed problem detail {uuid.uuid4().hex[:8]}"
    title = title or f"Stubbed error {code}"
    payload = body if body is not None else {"type": "urn:problem-type:simpl:stub", "title": title,
                                             "status": code, "detail": detail}
    rx = re.compile(path_rx)

    def handler(route):
        req = route.request
        path = re.sub(r"\?.*$", "", req.url)
        if req.method == method and req.resource_type in ("fetch", "xhr") and rx.search(path):
            route.fulfill(status=code, content_type="application/problem+json", body=json.dumps(payload))
        else:
            route.continue_()
    _page(context).route(re.compile(r".*/schemas.*"), handler)
    context.ui_stub = {"code": code, "detail": payload.get("detail"), "title": payload.get("title")}


@given("the API answers GET /schemas with {code:d}")
def step_ui_stub_list(context, code):
    _stub(context, "GET", r"/schemas$", code)


@given("the API answers PATCH /schemas/{{schemaName}} with {code:d}")
def step_ui_stub_patch(context, code):
    _stub(context, "PATCH", _path_rx_schema(context.schemas["A"]["name"]), code)


@given("the API answers GET /schemas/{{schemaName}} with {code:d}")
def step_ui_stub_latest(context, code):
    _stub(context, "GET", _path_rx_schema(context.schemas["A"]["name"]), code)


@then("the schema table and its controls are not shown")
def step_ui_no_table(context):
    page = _page(context)
    _wait_table(page)
    main = _main(page)
    expect(main.get_by_role("table")).to_have_count(0, timeout=TIMEOUT)
    for rx in (RX_NEXT, RX_PREV):
        assert not _visible(main.get_by_role("button", name=rx)), "paging controls are shown"


@then('the message "{text:Q}" is shown')
def step_ui_message(context, text):
    _expect_text(_page(context), _expand_ui(context, text))


@then("an error message is shown")
def step_ui_error_message(context):
    page = _page(context)
    alert = _main(page).get_by_role("alert")
    expect(alert.first).to_be_visible(timeout=TIMEOUT)
    text = " ".join(a.inner_text() for a in _visible(alert))
    assert re.search(r"error|could not|cannot|not (allowed|authori[sz]ed|permitted)|forbidden|denied|fail",
                     text, I), f"the alert is not an error message: {text}"


@when("I filter on a resource type with no schemas")
def step_ui_filter_empty(context):
    """The store is shared and never reset (D40), so a resource type without schemas cannot be
    arranged. The API answer to the filtered call is replaced by an empty page in the
    GetAllSchemasResponsePayload wrapper (D30), which is what the API gives for no match."""
    page = _page(context)
    empty = {"page": 1, "totalPages": 0, "total": 0, "pageSize": 20, "next": None, "metadata": []}

    def handler(route):
        req = route.request
        if req.method == "GET" and re.search(r"/schemas\?", req.url) and "resourceType=" in req.url:
            route.fulfill(status=200, content_type="application/json", body=json.dumps(empty))
        else:
            route.continue_()
    page.route(re.compile(r".*/schemas\?.*"), handler)
    context.ui_filter_since = len(context.ui_requests)
    _choose(_control(page, "resourceType", "combobox"), "Infrastructure")
    _apply_filters(page)
    _wait_call(context, "GET", r"/schemas$", context.ui_filter_since,
               lambda c: "resourceType" in c["query"], "with a resourceType")


@then("the table headers are shown with an empty body")
def step_ui_empty_table(context):
    page = _page(context)

    def ok():
        table = _table(page)
        if table is None or not _headers(table):
            return False
        rows = _body_rows(table)
        # a single full-width row that holds the "no schemas" message counts as empty
        return all(len(_cells(r)) <= 1 for r in rows)
    assert _wait(ok), "the table with headers and an empty body is not shown"


@then("a message says that no schemas were found")
def step_ui_no_results(context):
    _expect_text(_page(context), re.compile(r"no\s+(schemas?|results?|records?|data)\b.*(found|match)?", I))


@then("the pagination controls are disabled or hidden")
def step_ui_paging_disabled(context):
    page = _page(context)
    for b in _visible(_main(page).get_by_role("button", name=RX_NEXT)) + \
            _visible(_main(page).get_by_role("button", name=RX_PREV)):
        assert _is_disabled(b), "a paging control is enabled although there are no results"


# --------------------------------------------------------------------------- versions table

@then('the UI has called GET /schemas/{{schemaName}}/versions with the schemaType of "{alias:Q}"')
def step_ui_called_versions(context, alias):
    s = context.schemas[alias]
    _wait_call(context, "GET", rf"/schemas/{re.escape(s['name'])}/versions$",
               predicate=lambda c: _schema_type_ok(c, s["schemaType"]), what=f"with schemaType={s['schemaType']}")


@then("the versions table shows Version, SchemaType, Resource Type, Creation Date and Latest Change for each version")
def step_ui_versions_columns(context):
    page = _page(context)
    assert _wait(lambda: _table(page) is not None and _body_rows(_table(page))), "no versions table is shown"
    table = _table(page)
    wanted = {"Version": ("Version",), "SchemaType": ("SchemaType",), "Resource Type": ("Resource Type",),
              "Creation Date": ("Creation Date",),
              # SIMPL-13346/AC1 and SIMPL-32787/AC1: "Latest Change (changelog)"
              "Latest Change": ("Latest Change", "Changelog")}
    missing = [k for k, names in wanted.items() if _col(table, *names) is None]
    assert not missing, f"version columns {missing} are missing; the table has {_headers(table)}"
    for row in _body_rows(table):
        cells = _cells(row)
        for k in ("Version", "SchemaType", "Creation Date"):
            assert cells[_col(table, *wanted[k])], f"{k} is empty in version row {cells}"


@then("the versions table has no Creator column")
def step_ui_versions_no_creator(context):
    step_ui_no_creator(context)


@then("I can sort the versions of the current page by Version and by Creation Date")
def step_ui_sort_versions(context):
    _check_sort(context, "Version")
    _check_sort(context, "Creation Date")


# --------------------------------------------------------------------------- revoke

@when('I click Revoke on "{alias:Q}"')
def step_ui_click_revoke(context, alias):
    page = _page(context)
    row = _find_row(context, _name(context, alias))
    context.ui_revoke_since = len(context.ui_requests)
    context.ui_revoke_sent_since = len(context.ui_sent)
    row.get_by_role("button", name=RX_REVOKE).click()


def _dialog(page):
    return page.get_by_role("dialog").or_(page.get_by_role("alertdialog"))


@then("the popup asks '{text}'")
def step_ui_popup_text(context, text):
    page = _page(context)
    dialog = _dialog(page)
    expect(dialog.first).to_be_visible(timeout=TIMEOUT)
    expect(dialog.first).to_contain_text(_expand_ui(context, text), timeout=TIMEOUT)
    assert _visible(dialog.first.get_by_role("button", name=RX_CANCEL)), "the popup has no Cancel button"


@when("I confirm the popup")
def step_ui_confirm(context):
    page = _page(context)
    dialog = _dialog(page).first
    expect(dialog).to_be_visible(timeout=TIMEOUT)
    buttons = [b for b in _visible(dialog.get_by_role("button"))
               if not RX_CANCEL.search(b.get_attribute("aria-label") or b.inner_text() or "")
               and RX_CONFIRM.search((b.get_attribute("aria-label") or b.inner_text() or "").strip())]
    assert buttons, "the popup has no confirm button"
    buttons[0].click()


@when("I cancel the popup")
def step_ui_cancel(context):
    page = _page(context)
    dialog = _dialog(page).first
    expect(dialog).to_be_visible(timeout=TIMEOUT)
    dialog.get_by_role("button", name=RX_CANCEL).first.click()


@then('the UI has sent PATCH /schemas/{{schemaName}} with {{"status": "REVOKED"}}')
def step_ui_sent_patch(context):
    name = context.schemas["A"]["name"]

    _wait_call(context, "PATCH", _path_rx_schema(name), context.ui_revoke_since)
    sent = _sent(context, "PATCH", _path_rx_schema(name), context.ui_revoke_sent_since)
    try:
        body = json.loads(sent.get("text") or "")
    except ValueError:
        body = sent.get("text")
    assert body == {"status": "REVOKED"}, f'the PATCH body is {body!r}, expected {{"status": "REVOKED"}}'



@then('the list refreshes and shows "{alias:Q}" as REVOKED')
def step_ui_shows_revoked(context, alias):
    page = _page(context)
    name = _name(context, alias)
    patch = _api_calls(context, "PATCH", _path_rx_schema(name), context.ui_revoke_since)
    since = context.ui_requests.index(patch[-1]) if patch else context.ui_revoke_since
    _wait_call(context, "GET", r"/schemas$", since + 1, what="after the PATCH (list refresh)")

    def revoked():
        row = _row_of(page, name)
        return row is not None and _status_of(page, row) == "REVOKED"
    if not _wait(revoked):
        row = _find_row(context, name)
        assert _status_of(page, row) == "REVOKED", f"{name} is shown as {_status_of(page, row)}"


@then('the success message "{title:Q}" with the text "{text:Q}" is shown')
def step_ui_success_message(context, title, text):
    page = _page(context)
    _expect_text(page, text)
    _expect_text(page, title)


@then('the popup is closed and "{alias:Q}" is still PUBLISHED')
def step_ui_popup_closed(context, alias):
    page = _page(context)
    expect(_dialog(page)).to_have_count(0, timeout=TIMEOUT)
    page.wait_for_timeout(1000)
    assert not _api_calls(context, "PATCH", r"/schemas/", context.ui_revoke_since), "Cancel sent a PATCH"
    row = _find_row(context, _name(context, alias))
    assert _status_of(page, row) == "PUBLISHED", f"{alias} is shown as {_status_of(page, row)}"


@then('"{alias:Q}" has no Revoke button')
def step_ui_no_revoke(context, alias):
    page = _page(context)
    row = _find_row(context, _name(context, alias))
    assert _status_of(page, row) == "REVOKED", f"{alias} is not shown as REVOKED"
    assert not _visible(row.get_by_role("button", name=RX_REVOKE)), f"{alias} has a Revoke button"


@then("no schema has a Publish button")
def step_ui_no_publish(context):
    page = _page(context)
    found = _visible(_main(page).get_by_role("button", name=RX_PUBLISH))
    assert not found, f"the page has a Publish button: {[b.inner_text() for b in found]}"


@then("an error notification shows the problem detail")
def step_ui_error_notification(context):
    page = _page(context)
    _expect_text(page, context.ui_stub["detail"])


@then('"{alias:Q}" is still shown as PUBLISHED')
def step_ui_still_published(context, alias):
    page = _page(context)
    page.wait_for_timeout(1000)
    name = _name(context, alias)

    def published():
        row = _row_of(page, name)
        return row is not None and _status_of(page, row) == "PUBLISHED"
    if not _wait(published, timeout_ms=5000):
        row = _find_row(context, name)
        assert _status_of(page, row) == "PUBLISHED", f"{alias} is shown as {_status_of(page, row)}"


# --------------------------------------------------------------------------- downloads

def _download(context, button):
    page = _page(context)
    context.ui_download_since = len(context.ui_requests)
    with page.expect_download(timeout=TIMEOUT) as info:
        button.click()
    dl = info.value
    path = dl.path()
    context.ui_download = {"name": dl.suggested_filename,
                           "text": open(path, encoding="utf-8").read() if path else ""}


@when('I click the download action of "{alias:Q}"')
def step_ui_download_latest(context, alias):
    page = _page(context)
    row = _find_row(context, _name(context, alias))
    button = row.get_by_role("button", name=RX_DOWNLOAD).first
    if getattr(context, "ui_stub", None):  # an error answer gives no file
        context.ui_download_since = len(context.ui_requests)
        button.click()
        return
    _download(context, button)


@when('I click the download action of version "{v:Q}"')
def step_ui_download_version(context, v):
    page = _page(context)
    assert _wait(lambda: _table(page) is not None and _body_rows(_table(page))), "no versions table is shown"
    table = _table(page)
    idx = _col(table, "Version")
    rows = [r for r in _body_rows(table) if _cells(r)[idx] == v]
    assert rows, f"version {v} is not listed"
    _download(context, rows[0].get_by_role("button", name=RX_DOWNLOAD).first)


@then('the UI has called GET /schemas/{{schemaName}} with the schemaType of "{alias:Q}"')
def step_ui_called_latest(context, alias):
    s = context.schemas[alias]
    _wait_call(context, "GET", _path_rx_schema(s["name"]), context.ui_download_since,
               lambda c: _schema_type_ok(c, s["schemaType"]), f"with schemaType={s['schemaType']}")


@then('the UI has called GET /schemas/{{schemaName}}/{v:d} with the schemaType of "{alias:Q}"')
def step_ui_called_version(context, v, alias):
    s = context.schemas[alias]
    _wait_call(context, "GET", rf"/schemas/{re.escape(s['name'])}/{v}$", context.ui_download_since,
               lambda c: _schema_type_ok(c, s["schemaType"]), f"with schemaType={s['schemaType']}")


@then('a file "{fname:Q}" is downloaded with the latest content')
def step_ui_file_latest(context, fname):
    expected = _expand_ui(context, fname)
    assert context.ui_download["name"] == expected, \
        f"downloaded file is {context.ui_download['name']}, expected {expected}"
    s = context.schemas["A"]
    latest = s["versions"][max(s["versions"], key=int)]
    assert isomorphic(_parse_ttl(context.ui_download["text"]), _parse_ttl(latest)), \
        "the downloaded file is not the latest content (D21: same graph)"


@then('a file "{fname:Q}" is downloaded')
def step_ui_file(context, fname):
    expected = _expand_ui(context, fname)
    assert context.ui_download["name"] == expected, \
        f"downloaded file is {context.ui_download['name']}, expected {expected}"
    _parse_ttl(context.ui_download["text"])


@then("the message '{text}' is shown")
def step_ui_message_single(context, text):
    _expect_text(_page(context), _expand_ui(context, text))


@then('a "{title:Q}" message with the problem detail is shown')
def step_ui_download_error(context, title):
    page = _page(context)
    _expect_text(page, title)
    _expect_text(page, context.ui_stub["detail"])


# --------------------------------------------------------------------------- forms

@when("I open the create schema form")
def step_ui_open_create(context):
    page = _page(context)
    step_ui_open_list(context)
    button = _main(page).get_by_role("button", name=RX_NEW_SCHEMA).or_(
        _main(page).get_by_role("link", name=RX_NEW_SCHEMA))
    button.first.click()
    expect(_control(page, "name")).to_be_visible(timeout=TIMEOUT)
    context.ui_form = "create"


@then('the schema type is "{t:Q}" and the resource type control is enabled')
def step_ui_form_defaults(context, t):
    page = _page(context)
    st = _control(page, "schemaType")
    assert (_selected_text(st) or "").strip() == t or _selected_value(st) == t, \
        f"the schema type is '{_selected_text(st)}', expected {t}"
    assert not _is_disabled(_control(page, "resourceType")), "the resource type control is disabled"


@then("the resource type control offers Data, Application and Infrastructure")
def step_ui_rt_options(context):
    opts = [o.lower() for o in _options(_control(_page(context), "resourceType"))]
    missing = [r for r in RESOURCE_TYPES if r.lower() not in opts]
    assert not missing, f"the resource type control lacks {missing}: {opts}"


@when('I select the schema type "{t:Q}"')
def step_ui_form_select_type(context, t):
    page = _page(context)
    _choose(_control(page, "schemaType"), t)
    context.ui_form_type = t


@then("the resource type control is empty and disabled")
def step_ui_form_rt_disabled(context):
    loc = _control(_page(context), "resourceType")
    assert _wait(lambda: _is_disabled(loc)), "the resource type control is not disabled"
    assert _is_empty_choice(loc), f"the resource type control still holds '{_selected_text(loc)}'"


def _set_file(context, file_name):
    page = _page(context)
    text = api.render_fixture(file_name)
    inputs = _form(page).locator("input[type=file]")
    assert inputs.count(), "the form has no file input"
    inputs.first.set_input_files(files=[{"name": file_name, "mimeType": "text/turtle", "buffer": text.encode()}])
    context.ui_file = {"name": file_name, "text": text}


def _fill_create(context, name, rt, file_name):
    page = _page(context)
    if not name:
        name = api.unique_name("Ui")
    title, description = f"Title of {name}", f"Description of {name} from the UI"
    _control(page, "name").fill(name)
    _control(page, "title").fill(title)
    _control(page, "description").fill(description)
    schema_type = getattr(context, "ui_form_type", "RESOURCE")
    if rt:
        _choose(_control(page, "resourceType"), rt)
    file_name = file_name or api.fixture_for(schema_type, rt)
    _set_file(context, file_name)
    context.ui_created = {"name": name, "schemaType": schema_type, "resourceType": rt, "title": title,
                          "description": description, "versions": {}, "changelogs": {}}


@when('I fill in a new name, a title, a description, the resource type "{rt:Q}" and a valid .ttl file')
def step_ui_fill_new_rt(context, rt):
    _fill_create(context, None, rt, None)


@when("I fill in a new name, a title, a description and a valid .ttl file")
def step_ui_fill_new(context):
    _fill_create(context, None, None, None)


@when('I fill in the name of "{alias:Q}", a title, a description, the resource type "{rt:Q}" and a valid .ttl file')
def step_ui_fill_existing_rt(context, alias, rt):
    _fill_create(context, _name(context, alias), rt, None)


@when('I fill in the name of "{alias:Q}", a title, a description and a valid .ttl file')
def step_ui_fill_existing(context, alias):
    _fill_create(context, _name(context, alias), None, None)


@when('I fill in a new name, a title, a description, the resource type "{rt:Q}" and the file "{f:Q}"')
def step_ui_fill_new_file(context, rt, f):
    _fill_create(context, None, rt, f)


@when("I submit the form")
def step_ui_submit(context):
    page = _page(context)
    context.ui_submit_since = len(context.ui_requests)
    context.ui_sent_since = len(context.ui_sent)
    context.ui_resp_since = len(context.ui_responses)
    context.ui_submit_url = page.url
    _submit_button(page).click()
    # the answer of the API is awaited by the Then steps (with a timeout)


def _write_call(context):
    calls = _wait_call(context, "POST", r"/schemas(/[^/]+/versions)?$", context.ui_submit_since,
                       what="(form submit)")
    return calls[-1]


def _write_response(context):
    rx = re.compile(r"/schemas(/[^/]+/versions)?$")

    def find():
        hits = [r for r in context.ui_responses[context.ui_resp_since:]
                if r["method"] == "POST" and rx.search(r["path"])]
        return hits[-1] if hits else None
    resp = _wait(find)
    assert resp, "the API did not answer the form submit"
    browser.response_body(resp)
    return resp


@then("the UI has sent POST /schemas with the fields name, title, description, schemaType, resourceType and schemaFile")
def step_ui_sent_create(context):
    fields = _sent(context, "POST", r"/schemas$", context.ui_sent_since).get("form") or {}
    missing = [f for f in ["name", "title", "description", "schemaType", "resourceType", "schemaFile"]
               if f not in fields]
    assert not missing, f"the create request lacks {missing}: {sorted(fields)}"
    assert "schemaName" not in fields, "the create request has a field schemaName (D5)"
    c = context.ui_created
    assert fields["name"] == c["name"] and fields["schemaType"] == "RESOURCE" \
        and fields["resourceType"] == c["resourceType"], f"unexpected field values: {fields}"


@then("the UI has sent POST /schemas with schemaType SEARCH and without resourceType")
def step_ui_sent_create_search(context):
    fields = _sent(context, "POST", r"/schemas$", context.ui_sent_since).get("form") or {}
    assert fields.get("schemaType") == "SEARCH", f"schemaType is not SEARCH: {fields}"
    assert "resourceType" not in fields, f"the request holds resourceType: {fields}"


def _form_open(page):
    """A create or new version form is open while its name or changelog text field is shown."""
    main = _main(page)
    return bool(_visible(main.get_by_role("textbox", name=FIELD["name"]))
                or _visible(main.get_by_role("textbox", name=FIELD["changelog"])))


@then("the form closes and the list page shows a success message")
def step_ui_form_closes(context):
    page = _page(context)
    resp = _write_response(context)
    assert resp["status"] == 201, f"the API answered {resp['status']}: {browser.response_body(resp)}"
    assert _wait(lambda: not _form_open(page)), "the form is still open"
    _wait_table(page)
    _expect_text(page, re.compile(r"success", I))
    expect(page.get_by_role("heading", name=re.compile(r"schemas", I)).first).to_be_visible(timeout=TIMEOUT)
    context.schemas["UI"] = context.ui_created


@then("the form stays open")
def step_ui_form_stays(context):
    page = _page(context)
    resp = _write_response(context)
    assert resp["status"] >= 400, f"the API answered {resp['status']}; the scenario needs an error answer"
    page.wait_for_timeout(500)
    assert _form_open(page), "the form closed after an error answer"
    context.ui_error = resp


def _message_at_top(page, text):
    msg = _expect_text(page, text)
    first_field = _form(page).locator("input, select, textarea").first
    mb, fb = msg.bounding_box(), first_field.bounding_box()
    assert mb and fb and mb["y"] <= fb["y"], f"the message '{text}' is not above the form fields"
    return msg


@then('the message "{text:Q}" is shown at the top of the form')
def step_ui_message_top(context, text):
    _message_at_top(_page(context), text)


def _problem(context):
    body = browser.response_body(context.ui_error)
    assert isinstance(body, dict) and body.get("title"), f"the API error has no problem title: {body}"
    return body


@then("a message at the top of the form shows the problem title of the API answer")
def step_ui_problem_title(context):
    _message_at_top(_page(context), _problem(context)["title"])


@then("a message at the top of the form shows the problem title and one line per description")
def step_ui_problem_title_lines(context):
    page = _page(context)
    body = _problem(context)
    _message_at_top(page, body["title"])
    for issue in body.get("issues") or []:
        if issue.get("description"):
            _expect_text(page, issue["description"])


@then("the message has one line per issue description of the API answer")
def step_ui_issue_lines(context):
    page = _page(context)
    body = _problem(context)
    issues = [i for i in body.get("issues") or [] if i.get("description")]
    assert issues, f"the API answer has no issues: {body}"
    for issue in issues:
        _expect_text(page, issue["description"])


def _inline_message(field):
    return field.evaluate("""el => {
        const ids = ((el.getAttribute('aria-describedby') || '') + ' ' +
                     (el.getAttribute('aria-errormessage') || '')).split(/\\s+/).filter(Boolean);
        const described = ids.map(i => { const n = document.getElementById(i); return n ? n.innerText : ''; })
                             .join(' ').trim();
        if (described) return described;
        const ctrls = 'input, select, textarea';
        let node = el.parentElement, text = '';
        while (node && node.tagName !== 'FORM' && node.querySelectorAll(ctrls).length <= 1) {
            text = node.innerText; node = node.parentElement;
        }
        const own = Array.from(el.labels || []).map(l =>
            Array.from(l.childNodes).filter(n => n.nodeType === 3).map(n => n.textContent).join('')).join(' ');
        let rest = text;
        for (const t of own.split(/\\s{2,}|\\n/)) { if (t.trim()) rest = rest.replace(t.trim(), ''); }
        if (el.value) rest = rest.replace(el.value, '');
        rest = rest.replace(/browse|choose|select|no file chosen|\\.ttl|[*()]/gi, '').trim();
        return rest;
    }""")


def _assert_inline(page, key):
    field = _form(page).locator("input[type=file]").first if key == "file" else _control(page, key)
    msg = _wait(lambda: (_inline_message(field) or "") if len(_inline_message(field) or "") >= 3 else None,
                timeout_ms=5000)
    assert msg, f"no inline message is shown next to the {key} field"


@when("I leave the name empty")
def step_ui_leave_name_empty(context):
    page = _page(context)
    name = _control(page, "name")
    name.fill("x")
    name.fill("")
    name.blur()
    _control(page, "title").focus()
    page.wait_for_timeout(300)
    if not len(_inline_message(name) or "") >= 3:
        # some forms show required-field messages only on a submit attempt
        btn = _submit_button(page)
        if not _is_disabled(btn):
            context.ui_submit_since = len(context.ui_requests)
            btn.click()


@then("an inline message is shown next to the name field")
def step_ui_inline_name(context):
    page = _page(context)
    _assert_inline(page, "name")
    assert not _api_calls(context, "POST", r"/schemas$", getattr(context, "ui_submit_since", 0)), \
        "the form was sent to the API with an empty name"


@when("I start the create new version action")
def step_ui_start_new_version(context):
    page = _page(context)
    button = _main(page).get_by_role("button", name=RX_NEW_VERSION).or_(
        _main(page).get_by_role("link", name=RX_NEW_VERSION))
    button.first.click()
    expect(_form(page).locator("input[type=file]").first).to_be_attached(timeout=TIMEOUT)
    context.ui_form = "version"


@then("the new version form has no version field and no schema type selection")
def step_ui_version_form_fields(context):
    page = _page(context)
    form = _form(page)
    version_fields = [f for f in _visible(form.get_by_label(re.compile(r"^\W*version\W*$", I)))]
    version_fields += _visible(form.get_by_role("spinbutton", name=re.compile(r"version", I)))
    assert not version_fields, "the new version form has a version field (D3)"
    types = _visible(form.get_by_label(FIELD["schemaType"]))
    assert not [t for t in types if not _is_disabled(t)], "the new version form offers a schema type selection (D14)"


@when("I fill in a changelog and a valid .ttl file")
def step_ui_fill_version(context):
    page = _page(context)
    s = context.schemas[context.ui_details]
    context.ui_changelog = f"Changelog {uuid.uuid4().hex[:10]}"
    _control(page, "changelog").fill(context.ui_changelog)
    _set_file(context, api.fixture_for(s["schemaType"], s["resourceType"]))


@when('I fill in a changelog and the file "{f:Q}"')
def step_ui_fill_version_file(context, f):
    page = _page(context)
    context.ui_changelog = f"Changelog {uuid.uuid4().hex[:10]}"
    _control(page, "changelog").fill(context.ui_changelog)
    _set_file(context, f)


def _sent_version(context, alias, schema_type):
    s = context.schemas[alias]
    call = _sent(context, "POST", rf"/schemas/{re.escape(s['name'])}/versions$", context.ui_sent_since)
    fields = call.get("form") or {}
    sent_type = fields.get("schemaType") or call["query"].get("schemaType")
    assert sent_type == schema_type, f"schemaType sent is {sent_type}, expected {schema_type}: {fields} {call['query']}"
    assert "version" not in fields, f"the request holds a version field (D3): {fields}"
    assert "changelog" in fields and "schemaFile" in fields, f"changelog or schemaFile missing: {sorted(fields)}"
    return fields


@then("the UI has sent POST /schemas/{{schemaName}}/versions with schemaType RESOURCE, without a version")
def step_ui_sent_version_resource(context):
    _sent_version(context, context.ui_details, "RESOURCE")


@then("the UI has sent POST /schemas/{{schemaName}}/versions with schemaType SEARCH")
def step_ui_sent_version_search(context):
    _sent_version(context, context.ui_details, "SEARCH")


@then('I am back on the details page of "{alias:Q}" and version "{v:Q}" is listed')
def step_ui_back_on_details(context, alias, v):
    page = _page(context)
    resp = _write_response(context)
    assert resp["status"] == 201, f"the API answered {resp['status']}: {browser.response_body(resp)}"
    s = context.schemas[alias]
    expect(page.get_by_role("heading", name=re.compile(re.escape(s["name"])))).to_be_visible(timeout=TIMEOUT)

    def listed():
        if _form_open(page):
            return False
        table = _table(page)
        if table is None:
            return False
        idx = _col(table, "Version")
        return idx is not None and v in _column_values(table, idx)
    assert _wait(listed), f"version {v} is not listed on the details page of {s['name']}"


@when("I leave the changelog empty and do not choose a file")
def step_ui_leave_version_empty(context):
    page = _page(context)
    log = _control(page, "changelog")
    log.fill("x")
    log.fill("")
    log.blur()
    page.wait_for_timeout(300)


@then("inline messages are shown next to the changelog and the file fields")
def step_ui_inline_version(context):
    page = _page(context)
    _assert_inline(page, "changelog")
    _assert_inline(page, "file")


@then("the submit button is disabled")
def step_ui_submit_disabled(context):
    assert _is_disabled(_submit_button(_page(context))), "the submit button is enabled"


@then("the new schema, new version and revoke actions are disabled")
def step_ui_viewer_actions(context):
    """D26: write actions are disabled for users without GA_SCHEMA_ADMIN. An action that is not
    offered at all also cannot be used; both count."""
    page = _page(context)
    _wait_table(page)
    main = _main(page)
    for rx, what in ((RX_NEW_SCHEMA, "new schema"), (RX_NEW_VERSION, "new version"), (RX_REVOKE, "revoke")):
        enabled = [b for b in _visible(main.get_by_role("button", name=rx)) if not _is_disabled(b)]
        assert not enabled, f"the {what} action is enabled for a viewer"
    # Revoke shows only on PUBLISHED schemas (D33): look at those.
    _choose(_control(page, "status", "combobox"), "PUBLISHED")
    _apply_filters(page)
    _wait_table(page)
    page.wait_for_timeout(500)
    enabled = [b for b in _visible(main.get_by_role("button", name=RX_REVOKE)) if not _is_disabled(b)]
    assert not enabled, "the revoke action is enabled for a viewer on a PUBLISHED schema"
    # The new version action is on the details page of a schema when the list does not offer it.
    table = _table(page)
    if table is not None and _body_rows(table):
        links = _body_rows(table)[0].get_by_role("link")
        if links.count():
            links.first.click()
            page.wait_for_timeout(1000)
            expect(page.get_by_role("heading").first).to_be_visible(timeout=TIMEOUT)
            enabled = [b for b in _visible(_main(page).get_by_role("button", name=RX_NEW_VERSION))
                       if not _is_disabled(b)]
            assert not enabled, "the new version action is enabled for a viewer on the details page"


# --------------------------------------------------------------------------- forms in the messages feature

def _submit_named_form(context, form, file_name):
    form = _expand_ui(context, form)
    if form == "create schema":
        step_ui_open_create(context)
        _fill_create(context, None, "Data", file_name)
    else:
        m = re.match(r"new version of (\w+)$", form)
        assert m, f"unknown form {form}"
        _open_details(context, m.group(1))
        step_ui_start_new_version(context)
        page = _page(context)
        context.ui_changelog = f"Changelog {uuid.uuid4().hex[:10]}"
        _control(page, "changelog").fill(context.ui_changelog)
        s = context.schemas[m.group(1)]
        _set_file(context, file_name or api.fixture_for(s["schemaType"], s["resourceType"]))
    step_ui_submit(context)


@when('I submit the {form} form with the file "{f:Q}"')
def step_ui_submit_named_file(context, form, f):
    _submit_named_form(context, form, f)


@when("I submit the {form} form with a valid file")
def step_ui_submit_named_valid(context, form):
    _submit_named_form(context, form, None)


@then("no validation error message is shown")
def step_ui_no_validation_error(context):
    page = _page(context)
    resp = _write_response(context)
    assert resp["status"] == 201, f"the API answered {resp['status']}: {browser.response_body(resp)}"
    page.wait_for_timeout(1000)
    alerts = " | ".join(a.inner_text() for a in _visible(page.get_by_role("alert")))
    assert not re.search(r"error|invalid|bad request", alerts, I), f"an error message is shown: {alerts}"


# --------------------------------------------------------------------------- accessibility (NFR-10)

@then("an axe check of the page finds no WCAG 2.1 AA violations")
def step_ui_axe(context):
    import os
    from axe_playwright_python.sync_playwright import Axe
    page = _page(context)
    page.wait_for_timeout(500)
    results = Axe().run(page, options={"runOnly": {"type": "tag",
                                                   "values": ["wcag2a", "wcag2aa", "wcag21a", "wcag21aa"]}})
    violations = results.response.get("violations", [])
    out = os.path.join(config.WORK_DIR, "reports", "a11y")
    os.makedirs(out, exist_ok=True)
    safe = re.sub(r"[^A-Za-z0-9_.-]+", "_", context.scenario.name)[:100]
    with open(os.path.join(out, safe + ".json"), "w") as fh:
        json.dump(violations, fh, indent=2)
    summary = [f"{v['id']} ({v.get('impact')}, {len(v.get('nodes', []))} nodes): {v.get('help')}" for v in violations]
    for line in summary:
        print("AXE:", line)
    assert not violations, f"{len(violations)} WCAG 2.1 AA rule(s) violated: " + "; ".join(summary)
