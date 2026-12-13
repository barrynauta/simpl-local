"""Browser steps of the @ui scenarios (step 60).

Where the elements come from (no test ids, CSS classes or routes of the build):
- Page entry: UI_URL of input/build.yaml. The list page is the page the UI opens on.
- Login: the identity provider form (D39 users), found by its password field.
- Buttons and messages: the texts of the stories and of D26, D32, D33, D35 ("New schema",
  "Create New Schema", "New version", "Create New Version", "Revoke", "Download", "Cancel",
  "confirm", 'Do you want to revoke ...', 'Schema status changed', 'Download Error', ...).
- Form fields: the field names of the stories (Schema Name, Title, Description, schema type,
  resource type, changelog, file).
- Options: RESOURCE/SEARCH or the D36 terms 'resource description schema' / 'federated search
  schema'; Data, Application, Infrastructure (D6); PUBLISHED, REVOKED.
- Columns: the column names of SIMPL-15837, SIMPL-32790, SIMPL-13346 and SIMPL-32787, compared
  without case and spaces.
- API calls: the requests the browser sends to the paths of the OpenAPI (D38), read from the
  network log. Error answers are stubbed in the browser (page.route) per scenario.

Generic setup steps ("a published resource description schema ...") come from schema_steps.py;
UI scenarios name their schemas so that they sort first on the list (smtest.world.ui_name).
"""
import json
import re
import uuid
from urllib.parse import urlparse

import rdflib
from behave import given, then, use_step_matcher, when
try:  # Playwright is installed by ./run.sh ui only; the API modes load this file without it.
    from playwright.sync_api import expect
except ImportError:  # pragma: no cover
    def expect(*_a, **_k):
        raise AssertionError("Playwright is not installed: run ./run.sh ui")

from smtest import config
from smtest.ui import inline_message, norm, parse_multipart, response_json, rx
from smtest.world import render_fixture

use_step_matcher("re")

T = config.UI_TIMEOUT_MS
VALIDATION_PREFIXES = ("Syntax Error: ", "Semantic Validation Error: ", "Default Properties Error: ")
FILE_FIXTURE = {
    "a valid file": "resource-valid.ttl",
    "a file with a syntax error": "syntax-error.ttl",
    "a file without a default property": "resource-missing-link.ttl",
    "a file with an unknown internal term": "resource-semantic-error.ttl",
}
SCHEMA_TYPE_TEXT = {"RESOURCE": ("RESOURCE", "Resource description schema", "Resource"),
                    "SEARCH": ("SEARCH", "Federated search schema", "Search")}
A11Y_RESULTS = []


# ---------------------------------------------------------------- helpers
def U(context):
    if getattr(context, "ui", None) is None:
        raise AssertionError("no browser session: UI steps need the @ui tag")
    return context.ui


def P(context):
    return U(context).page


def fail(msg):
    raise AssertionError(msg)


def ref(context, alias):
    return context.world.ref(alias)


def subst(context, text):
    return re.sub(r"\{name of (\w+)\}", lambda m: ref(context, m.group(1)).name, text)


def kind(rt):
    for k in ("Data", "Application", "Infrastructure"):
        if rt and rt.lower() == k.lower():
            return k
    return "Data"


def is_disabled(loc):
    if loc.is_disabled():
        return True
    return (loc.get_attribute("aria-disabled") or "").lower() == "true"


def visible_text(page, text, timeout=None, exact=False):
    """Wait until the text is visible somewhere on the page; never read once (brief item 5)."""
    loc = page.get_by_text(text, exact=exact).filter(visible=True).first
    try:
        loc.wait_for(state="visible", timeout=timeout or T)
    except Exception:
        body = page.locator("body").inner_text()[:1500]
        fail(f"text {text!r} was not shown within {(timeout or T) / 1000:.0f} s. Page text:\n{body}")
    return loc


def combobox(scope, label_words):
    """A select control by its label (native select or an ARIA combobox)."""
    pat = re.compile(r"^\s*" + r"\s*".join(re.escape(w) for w in label_words.split()) + r"\b", re.I)
    loc = scope.get_by_role("combobox", name=pat)
    if loc.count() == 0:
        loc = scope.get_by_label(pat)
    return loc.first


def option_pattern(value):
    v = value.strip()
    if v.upper() in SCHEMA_TYPE_TEXT:
        return rx(*SCHEMA_TYPE_TEXT[v.upper()])
    return rx(v)


def choose(page, ctrl, value):
    ctrl.wait_for(state="visible")
    pat = option_pattern(value)
    tag = ctrl.evaluate("e => e.tagName.toLowerCase()")
    if tag == "select":
        labels = ctrl.locator("option").all_inner_texts()
        for lab in labels:
            if pat.search(lab):
                ctrl.select_option(label=lab)
                return
        fail(f"no option {value!r} in the select; options: {labels}")
    ctrl.click()
    page.get_by_role("option", name=pat).first.click()


def selected_text(ctrl):
    tag = ctrl.evaluate("e => e.tagName.toLowerCase()")
    if tag == "select":
        return ctrl.evaluate("e => e.selectedIndex >= 0 ? e.options[e.selectedIndex].text : ''"), \
            ctrl.evaluate("e => e.value")
    t = ctrl.inner_text().strip()
    return t, t


def form_scope(context, field_rx):
    page = P(context)
    forms = page.locator("form").filter(has=page.get_by_label(field_rx))
    if forms.count():
        return forms.first
    dialogs = page.get_by_role("dialog").filter(has=page.get_by_label(field_rx))
    if dialogs.count():
        return dialogs.first
    return page.locator("body")


SCHEMA_NAME_RX = re.compile(r"schema\s*name", re.I)
CHANGELOG_RX = re.compile(r"change\s*log|latest\s*change", re.I)


def create_form(context):
    return form_scope(context, SCHEMA_NAME_RX)


def version_form(context):
    return form_scope(context, CHANGELOG_RX)


def submit_button(form):
    b = form.locator("button[type=submit], input[type=submit]")
    if b.count():
        return b.first
    return form.get_by_role("button", name=re.compile(r"^\s*(create|submit|save|upload)\b", re.I)).first


def upload(context, form, alias, fixture, kind_value, schema_type="RESOURCE"):
    r = ref(context, alias)
    if schema_type == "SEARCH" and fixture == "resource-valid.ttl":
        fixture = "search-valid.ttl"
    text = render_fixture(fixture, kind_value)
    form.locator("input[type=file]").first.set_input_files(
        {"name": f"{r.name}.ttl", "mimeType": "text/turtle", "buffer": text.encode("utf-8")})
    context.ui_uploaded = text


# ---------------------------------------------------------------- list page
def header_cells(page, table=None):
    t = table or page.get_by_role("table").first
    return t.get_by_role("columnheader")


def header_names(page, table=None):
    return [h.strip() for h in header_cells(page, table).all_inner_texts()]


def column_index(page, name, table=None):
    names = [norm(h) for h in header_names(page, table)]
    want = norm(name)
    return names.index(want) if want in names else -1


def data_rows(page, table=None):
    """Rows with more than one cell: data rows (an empty-result row has one cell)."""
    t = table or page.get_by_role("table").first
    out = []
    for row in t.get_by_role("row").all():
        cells = row.get_by_role("cell")
        if cells.count() > 1:
            out.append([c.strip() for c in cells.all_inner_texts()])
    return out


def wait_list_loaded(context, since):
    u = U(context)
    r = u.wait_call("GET", "/schemas", since=since, need_response=True, timeout_ms=30000)
    if r is None and not u.on_login_page():
        fail("the UI did not call GET /schemas")
    u.settle(600)
    return r


def open_list(context):
    u = U(context)
    since = u.mark()
    u.page.goto(config.UI_URL + "/")
    if u.on_login_page():
        return None
    return wait_list_loaded(context, since)


def ensure_list(context):
    u = U(context)
    if not getattr(context, "ui_list_open", False):
        open_list(context)
        context.ui_list_open = True


def row_of(context, alias, timeout=None):
    page = P(context)
    name = ref(context, alias).name
    row = page.get_by_role("row").filter(has=page.get_by_role("cell", name=name, exact=True))
    try:
        row.first.wait_for(state="visible", timeout=timeout or T)
    except Exception:
        fail(f"no row of {alias} ({name}) on the page; rows: {[r[:1] for r in data_rows(page)][:25]}")
    return row.first


def row_action(context, row, label_rx):
    """A row action: a button or link in the row, or an item of a row actions menu (SIMPL-20067)."""
    page = P(context)
    for role in ("button", "link", "menuitem"):
        b = row.get_by_role(role, name=label_rx)
        if b.count():
            return b.first
    menu = row.get_by_role("button", name=re.compile(r"action|more|menu|options", re.I))
    if menu.count():
        menu.first.click()
        item = page.get_by_role("menuitem", name=label_rx)
        if item.count() == 0:
            item = page.get_by_role("button", name=label_rx)
        if item.count():
            return item.first
        page.keyboard.press("Escape")
    return None


def list_filter_select(context, label, value):
    u = U(context)
    since = u.mark()
    choose(u.page, combobox(u.page, label), value)
    u.wait_call("GET", "/schemas", since=since, need_response=True, timeout_ms=10000)
    u.settle(500)


def open_details(context, alias):
    """Details page of a schema: the name link of SIMPL-15837/AC3, or the row action that opens
    the versions page (SIMPL-13346) when the name is not a link (assumption A-UI-2)."""
    u = U(context)
    r = ref(context, alias)
    open_list(context)
    if r.schema_type == "SEARCH":
        list_filter_select(context, "Schema type", "SEARCH")
    row = row_of(context, alias)
    target = None
    for role in ("link", "button"):
        b = row.get_by_role(role, name=r.name, exact=True)
        if b.count():
            target = b.first
            break
    if target is None:
        target = row_action(context, row, re.compile(r"^\s*(versions?|details|view|open)\b", re.I))
    if target is None:
        fail(f"no way to open the details page of {alias} from its row")
    since = u.mark()
    target.click()
    wait_details(context, alias, since)


def wait_details(context, alias, since=0):
    u = U(context)
    name = ref(context, alias).name
    u.wait_call("GET", f"/schemas/{name}/versions", since=since, need_response=True, timeout_ms=30000)
    expect(u.page.get_by_role("heading", name=name).first).to_be_visible(timeout=T)
    u.settle(500)


# ---------------------------------------------------------------- stubs
PROBLEM_TITLES = {400: "Bad Request", 403: "Forbidden", 404: "Resource Not Found", 406: "Not Acceptable",
                  500: "Internal Server Error"}


def stub(context, method, path_test, status):
    detail = f"UI stub {status} {uuid.uuid4().hex[:8]}: the request could not be handled"
    body = json.dumps({"type": "about:blank" if status == 500 else "urn:problem-type:simpl:badRequest",
                       "title": PROBLEM_TITLES.get(status, "Error"), "status": status, "detail": detail})

    def handler(route, request):
        if request.method == method and path_test(urlparse(request.url).path.rstrip("/")):
            route.fulfill(status=status, headers={"Content-Type": "application/problem+json"}, body=body)
        else:
            route.fallback()

    P(context).route(lambda url: "/schemas" in url, handler)
    context.ui_stub_detail = detail


# ---------------------------------------------------------------- login and setup
@given(r'the user "(?P<user>[\w-]+)" is logged in to the schema management UI')
def step_ui_login(context, user):
    U(context).login(user)
    context.ui_list_open = False


@given(r'a published resource description schema "(?P<alias>\w+)" of resource type "(?P<rt>\w+)" exists for the UI')
def step_ui_published(context, alias, rt):
    context.execute_steps(f'Given a published resource description schema "{alias}" of resource type "{rt}"')


@given(r'no federated search schema is published for the UI')
def step_ui_no_search(context):
    context.execute_steps('Given no federated search schema is published')


@given(r'a published federated search schema "(?P<alias>\w+)" exists for the UI')
def step_ui_search(context, alias):
    context.execute_steps(f'Given a published federated search schema "{alias}"')


@given(r'a revoked federated search schema "(?P<alias>\w+)" exists for the UI')
def step_ui_revoked_search(context, alias):
    context.execute_steps(f'Given a revoked federated search schema "{alias}"')


@given(r'a resource description schema "(?P<alias>\w+)" of resource type "(?P<rt>\w+)" exists for the UI')
def step_ui_schema(context, alias, rt):
    context.execute_steps(f'Given a published resource description schema "{alias}" of resource type "{rt}"')


@given(r'a revoked resource description schema "(?P<alias>\w+)" exists for the UI')
def step_ui_revoked(context, alias):
    context.execute_steps(f'Given a revoked resource description schema "{alias}" of resource type "Data"')


@given(r'a resource description schema "(?P<alias>\w+)" with (?P<n>\d+) versions exists for the UI')
def step_ui_versions(context, alias, n):
    context.execute_steps(f'''
        Given a published resource description schema "{alias}" of resource type "Data"
        And "{alias}" has {n} versions''')


@given(r'a published federated search schema exists for the UI')
def step_ui_search_any(context):
    context.execute_steps('Given a published federated search schema "Existing"')


@given(r'PATCH /schemas/\{schemaName\} answers (?P<status>\d+) with a problem detail for the UI')
def step_stub_patch(context, status):
    stub(context, "PATCH", lambda p: re.search(r"/schemas/[^/]+$", p) is not None, int(status))


@given(r'GET /schemas/\{schemaName\} answers (?P<status>\d+) with a problem detail for the UI')
def step_stub_get_latest(context, status):
    stub(context, "GET", lambda p: re.search(r"/schemas/[^/]+$", p) is not None, int(status))


@given(r'GET /schemas answers (?P<status>\d+) for the UI')
def step_stub_list(context, status):
    stub(context, "GET", lambda p: p.endswith("/schemas"), int(status))


@given(r'the session of the user has expired')
def step_expired_session(context):
    """Simulated: the identity provider session is gone (its cookies are removed), a token
    refresh is refused and the API answers 401 for an expired token (D26, D32)."""
    page = P(context)
    idp = urlparse(config.TOKEN_URL)
    idp_origin = f"{idp.scheme}://{idp.netloc}"
    # The identity provider and the UI share the host; cookies are per host, so all go.
    U(context).bctx.clear_cookies()

    def api_401(route, request):
        route.fulfill(status=401, headers={"Content-Type": "application/problem+json",
                                           "WWW-Authenticate": 'Bearer error="invalid_token", error_description="Token expired"'},
                      body=json.dumps({"type": "about:blank", "title": "Unauthorized", "status": 401,
                                       "detail": "Token expired"}))

    def refresh_refused(route, request):
        if request.method == "POST" and "grant_type=refresh_token" in (request.post_data or ""):
            route.fulfill(status=400, headers={"Content-Type": "application/json"},
                          body=json.dumps({"error": "invalid_grant", "error_description": "Session not active"}))
        else:
            route.fallback()

    page.route(lambda url: "/schemas" in url and url.startswith(config.UI_URL) or url.startswith(config.API_URL), api_401)
    page.route(lambda url: url.startswith(idp_origin) and url.endswith("/token"), refresh_refused)


# ---------------------------------------------------------------- navigation
@given(r'the user is on the schema list page')
def step_on_list(context):
    open_list(context)
    context.ui_list_open = True
    expect(header_cells(P(context)).first).to_be_visible(timeout=T)


@when(r'the user opens the schema list page')
def step_open_list(context):
    open_list(context)
    context.ui_list_open = True


@given(r'the user is on the details page of "(?P<alias>\w+)"')
def step_on_details(context, alias):
    open_details(context, alias)


@when(r'the user opens the details page of "(?P<alias>\w+)"')
def step_open_details(context, alias):
    open_details(context, alias)


@when(r'the user clicks the name of "(?P<alias>\w+)"')
def step_click_name(context, alias):
    u = U(context)
    name = ref(context, alias).name
    row = row_of(context, alias)
    target = None
    for role in ("link", "button"):
        b = row.get_by_role(role, name=name, exact=True)
        if b.count():
            target = b.first
            break
    if target is None:
        fail(f"the schema name {name} in the list is not a link or button (SIMPL-15837/AC3: click on the name)")
    context.ui_since = u.mark()
    target.click()


@then(r'the details page of "(?P<alias>\w+)" is shown')
def step_details_shown(context, alias):
    wait_details(context, alias, getattr(context, "ui_since", 0))


@then(r'the details page lists versions "(?P<a>\w+)" and "(?P<b>\w+)"')
def step_details_versions(context, a, b):
    page = P(context)
    for v in (a, b):
        expect(page.get_by_role("row").filter(has=page.get_by_role("cell", name=v, exact=True)).first) \
            .to_be_visible(timeout=T)


# ---------------------------------------------------------------- list page checks
@then(r'the UI has called GET /schemas for the first page')
def step_called_first_page(context):
    u = U(context)
    r = u.wait_call("GET", "/schemas", pred=lambda r: r["query"].get("page", "1") == "1")
    if r is None:
        fail(f"no GET /schemas for page 1; calls: {[x['url'] for x in u.calls('GET', '/schemas')]}")


@then(r'the table shows the columns "(?P<cols>[^"]+)"')
def step_columns(context, cols):
    page = P(context)
    expect(header_cells(page).first).to_be_visible(timeout=T)
    have = header_names(page)
    missing = [c.strip() for c in cols.split(",") if norm(c) not in [norm(h) for h in have]]
    if missing:
        fail(f"columns missing: {missing}; the table shows {have}")


@then(r'the table shows a "(?P<col>[^"]+)" column only when GET /schemas returns "(?P<field>\w+)"')
def step_column_when(context, col, field):
    u = U(context)
    r = u.wait_call("GET", "/schemas", need_response=True, latest=True)
    body = response_json(r) if r else None
    if body is None:
        fail("could not read the answer of GET /schemas")
    items = body.get("metadata") or []
    returned = any(field in i for i in items)
    shown = norm(col) in [norm(h) for h in header_names(u.page)]
    if returned and not shown:
        fail(f'GET /schemas returns "{field}" but the table has no "{col}" column; columns: {header_names(u.page)}')
    if not returned and shown:
        fail(f'GET /schemas does not return "{field}" but the table shows a "{col}" column')


@then(r'the table shows no "(?P<col>[^"]+)" column')
@then(r'the versions table shows no "(?P<col>[^"]+)" column')
def step_no_column(context, col):
    have = header_names(P(context))
    if norm(col) in [norm(h) for h in have]:
        fail(f'the table shows a "{col}" column: {have}')


@then(r'the versions table shows the columns "(?P<cols>[^"]+)"')
def step_version_columns(context, cols):
    page = P(context)
    expect(header_cells(page).first).to_be_visible(timeout=T)
    have = [norm(h) for h in header_names(page)]
    missing = []
    for c in cols.split(","):
        # SIMPL-13346 names the changelog column "Latest Change (changelog)": either name counts.
        names = [c] + (["Changelog"] if norm(c) == "latestchange" else [])
        if not any(norm(n) in have for n in names):
            missing.append(c.strip())
    if missing:
        fail(f"columns missing: {missing}; the table shows {header_names(page)}")


@then(r'the row of "(?P<alias>\w+)" shows its name, title, description, schema type, resource type, latest version and status')
def step_row_fields(context, alias):
    r = ref(context, alias)
    row = row_of(context, alias)
    cells = [c.strip() for c in row.get_by_role("cell").all_inner_texts()]
    want = {
        "name": [r.name], "title": [f"Title of {r.name}"], "description": [f"Description of {r.name}"],
        "schema type": list(SCHEMA_TYPE_TEXT[r.schema_type]), "resource type": [r.resource_type or "Data"],
        "latest version": [str(max(int(v) for v in r.versions) if r.versions else 1)], "status": ["PUBLISHED"],
    }
    missing = [k for k, vals in want.items() if not any(c.casefold() == v.casefold() for c in cells for v in vals)]
    if missing:
        fail(f"the row of {alias} lacks {missing}; cells: {cells}")


def check_sortable(context, column, label):
    u = U(context)
    page = u.page
    idx = column_index(page, column)
    if idx < 0:
        fail(f'no "{column}" column to sort; columns: {header_names(page)}')
    header = header_cells(page).nth(idx)
    since = u.mark()
    states, aria = [], set()
    states.append([row[idx] for row in data_rows(page) if len(row) > idx])
    if len(states[0]) < 2:
        fail(f"fewer than two rows on the {label}; cannot check sorting")
    for _ in range(2):
        clickable = header.get_by_role("button")
        (clickable.first if clickable.count() else header).click()
        u.settle(500)
        states.append([row[idx] for row in data_rows(page) if len(row) > idx])
        a = (header.get_attribute("aria-sort") or "").lower()
        if a in ("ascending", "descending"):
            aria.add(a)
    reversed_seen = any(s1 == list(reversed(s2)) and s1 != s2 for s1 in states for s2 in states)
    if not reversed_seen and len(aria) < 2:
        fail(f'the {label} cannot be sorted by "{column}": the order did not change after two clicks '
             f'on the column header and no aria-sort was set. Orders seen: {[s[:4] for s in states]}')
    sorted_calls = [c["url"] for c in u.calls("GET", None, since) if "sort" in c["query"]]
    if sorted_calls:
        fail(f"sorting called the API with a sort parameter (D31): {sorted_calls}")


@then(r'the user can sort the current page by "(?P<a>[^"]+)" and by "(?P<b>[^"]+)"')
def step_sort_list(context, a, b):
    check_sortable(context, a, "current page")
    check_sortable(context, b, "current page")


@then(r'the user can sort the versions on the page by "(?P<a>[^"]+)" and by "(?P<b>[^"]+)"')
def step_sort_versions(context, a, b):
    check_sortable(context, a, "versions table")
    check_sortable(context, b, "versions table")


PAGINATION_TEXT = re.compile(r"\b\d+\s*[-\u2013]\s*\d+\s+of\s+\d+\b|\bpage\s+\d+\s+of\s+\d+\b|\bitems per page\b|\brows per page\b", re.I)
PAGINATION_BUTTON = re.compile(r"next|previous|prev|first|last|page", re.I)


def pagination_buttons(page):
    """Buttons that follow the table: named page controls or unnamed icon buttons."""
    t = page.get_by_role("table").first
    return t.locator("xpath=following::button")


def pagination_present(page):
    if page.get_by_role("navigation", name=re.compile(r"pag", re.I)).count():
        return True
    if page.get_by_text(PAGINATION_TEXT).filter(visible=True).count():
        return True
    return page.get_by_role("button", name=PAGINATION_BUTTON).filter(visible=True).count() > 0


@then(r'the list has pagination controls')
def step_pagination(context):
    page = P(context)
    if not pagination_present(page):
        fail("no pagination controls found (next or previous page, page numbers, or an 'x-y of n' text)")


# ---------------------------------------------------------------- filters
@when(r'the user filters on status "(?P<st>\w+)" and resource type "(?P<rt>\w+)"')
def step_filter(context, st, rt):
    ensure_list(context)
    list_filter_select(context, "Status", st)
    list_filter_select(context, "Resource type", kind(rt))


@then(r'the UI calls GET /schemas with status "(?P<st>\w+)" and resourceType "(?P<rt>\w+)"')
def step_called_filter(context, st, rt):
    u = U(context)
    r = u.wait_call("GET", "/schemas", pred=lambda r: r["query"].get("status") == st and r["query"].get("resourceType") == rt)
    if r is None:
        fail(f"no GET /schemas with status={st} and resourceType={rt}; calls: {[x['url'] for x in u.calls('GET', '/schemas')]}")


@then(r'the list shows only schemas with status "(?P<st>\w+)" and resource type "(?P<rt>\w+)"')
def step_list_only(context, st, rt):
    page = P(context)
    U(context).settle(800)
    i_st, i_rt = column_index(page, "Status"), column_index(page, "Resource Type")
    if i_st < 0 or i_rt < 0:
        fail(f"no Status or Resource Type column: {header_names(page)}")
    bad = [r for r in data_rows(page) if r[i_st].upper() != st.upper() or r[i_rt].casefold() != rt.casefold()]
    if bad:
        fail(f"rows that do not match the filter: {bad[:5]}")


@given(r'the user has chosen resource type "(?P<rt>\w+)" in the filters')
def step_has_chosen_rt(context, rt):
    ensure_list(context)
    list_filter_select(context, "Resource type", kind(rt))


@when(r'the user chooses schema type "(?P<st>\w+)" in the filters')
def step_choose_st_filter(context, st):
    ensure_list(context)
    context.ui_since = U(context).mark()
    list_filter_select(context, "Schema type", st)


def assert_cleared_disabled(ctrl, what):
    text, value = selected_text(ctrl)
    if not is_disabled(ctrl):
        fail(f"the {what} is not disabled")
    if value and any(value.casefold() == k.casefold() or text.casefold() == k.casefold()
                     for k in ("Data", "Application", "Infrastructure")):
        fail(f"the {what} is not cleared: it shows {text!r}")


@then(r'the resource type filter is cleared and disabled')
def step_rt_filter_cleared(context):
    assert_cleared_disabled(combobox(P(context), "Resource type"), "resource type filter")


@then(r'the UI calls GET /schemas with schemaType "(?P<st>\w+)" and without resourceType')
def step_called_search_list(context, st):
    u = U(context)
    since = getattr(context, "ui_since", 0)
    r = u.wait_call("GET", "/schemas", since=since, pred=lambda r: r["query"].get("schemaType") == st)
    if r is None:
        fail(f"no GET /schemas with schemaType={st}; calls: {[x['url'] for x in u.calls('GET', '/schemas', since)]}")
    bad = [x["url"] for x in u.calls("GET", "/schemas", since) if x["query"].get("schemaType") == st and "resourceType" in x["query"]]
    if bad:
        fail(f"GET /schemas with schemaType={st} sent resourceType: {bad}")


@when(r'the user filters on a combination that matches no schema')
def step_filter_nothing(context):
    """PUBLISHED + Infrastructure after the Infrastructure scope was cleared through the API
    (allowed by D53, as the API scenarios do)."""
    context.admin_api.clear_scope("RESOURCE", "Infrastructure")
    ensure_list(context)
    list_filter_select(context, "Status", "PUBLISHED")
    list_filter_select(context, "Resource type", "Infrastructure")


@then(r'the table headers are shown with an empty body')
def step_empty_body(context):
    page = P(context)
    expect(header_cells(page).first).to_be_visible(timeout=T)
    rows = data_rows(page)
    if rows:
        fail(f"the table body is not empty: {rows[:3]}")


@then(r'a message says that no schemas were found')
def step_no_results(context):
    visible_text(P(context), re.compile(r"no schemas? (were )?(found|match)|no results|nothing found", re.I))


@then(r'the pagination controls are disabled or hidden')
def step_pagination_disabled(context):
    page = P(context)
    enabled = [b for b in pagination_buttons(page).all() if b.is_visible() and not is_disabled(b)]
    if enabled:
        names = [(b.get_attribute("aria-label") or b.inner_text() or "(no name)").strip() for b in enabled]
        fail(f"{len(enabled)} pagination buttons are visible and enabled on an empty result: {names}")


# ---------------------------------------------------------------- errors on the list page
@then(r'the page shows "(?P<text>[^"]+)"')
def step_page_shows(context, text):
    visible_text(P(context), text)


@then(r'the table, its filters and its pagination are not shown')
def step_no_table(context):
    page = P(context)
    U(context).settle(800)
    shown = []
    if page.get_by_role("table").filter(visible=True).count():
        shown.append("table")
    for label in ("Status", "Resource type", "Schema type"):
        c = page.get_by_role("combobox", name=re.compile(r"^\s*" + label, re.I)).filter(visible=True)
        if c.count():
            shown.append(f"{label} filter")
    if page.get_by_text(PAGINATION_TEXT).filter(visible=True).count() or \
            page.get_by_role("button", name=PAGINATION_BUTTON).filter(visible=True).count():
        shown.append("pagination")
    if shown:
        fail(f"shown although the list could not be loaded: {shown}")


@then(r'the page shows an error message')
def step_error_message(context):
    page = P(context)
    pat = re.compile(r"permission|not authori[sz]ed|forbidden|access denied|not allowed|could not|error|failed", re.I)
    alert = page.get_by_role("alert").filter(has_text=pat)
    try:
        (alert.first if alert.count() else page.get_by_text(pat).filter(visible=True).first).wait_for(state="visible", timeout=T)
    except Exception:
        fail(f"no error message; page text: {page.locator('body').inner_text()[:800]}")


@then(r'the user is sent to the login page')
def step_sent_to_login(context):
    page = P(context)
    idp = urlparse(config.TOKEN_URL)
    try:
        page.wait_for_url(lambda u: urlparse(u).netloc == idp.netloc, timeout=T)
        page.locator("input[type=password]").wait_for(state="visible", timeout=T)
    except Exception:
        fail(f"not sent to the login page; URL is {page.url}; page text: {page.locator('body').inner_text()[:500]}")


# ---------------------------------------------------------------- revoke
REVOKE_RX = rx("Revoke")
PUBLISH_RX = rx("Publish")


@when(r'the user clicks "Revoke" on the row of "(?P<alias>\w+)"')
def step_click_revoke(context, alias):
    ensure_list(context)
    b = row_action(context, row_of(context, alias), REVOKE_RX)
    if b is None:
        fail(f"no Revoke action on the row of {alias}")
    context.ui_since = U(context).mark()
    b.click()


def dialog(page):
    return page.get_by_role("dialog").or_(page.get_by_role("alertdialog")).filter(visible=True).first


@then(r"a popup asks '(?P<text>.+)'")
def step_popup(context, text):
    d = dialog(P(context))
    expect(d).to_be_visible(timeout=T)
    expect(d).to_contain_text(subst(context, text), timeout=T)


@when(r'the user confirms')
def step_confirm(context):
    d = dialog(P(context))
    expect(d).to_be_visible(timeout=T)
    d.get_by_role("button", name=rx("Confirm", "Revoke", "Yes", "OK")).first.click()


@when(r'the user cancels the popup')
def step_cancel(context):
    d = dialog(P(context))
    expect(d).to_be_visible(timeout=T)
    d.get_by_role("button", name=rx("Cancel")).first.click()


@then(r'the popup is closed')
def step_popup_closed(context):
    page = P(context)
    expect(page.get_by_role("dialog").or_(page.get_by_role("alertdialog")).filter(visible=True)).to_have_count(0, timeout=T)


@when(r'the user revokes "(?P<alias>\w+)" and confirms')
def step_revoke_confirm(context, alias):
    step_click_revoke(context, alias)
    step_confirm(context)


@then(r'the UI calls PATCH /schemas/\{schemaName\} with body (?P<body>\{.*\})')
def step_called_patch(context, body):
    u = U(context)
    want = json.loads(body)
    names = [s.name for s in context.world.schemas.values()]
    r = u.wait_call("PATCH", None, since=getattr(context, "ui_since", 0),
                    pred=lambda r: r["path"].rstrip("/").rsplit("/", 1)[-1] in names)
    if r is None:
        fail(f"no PATCH /schemas/<name>; calls: {[(x['method'], x['url']) for x in u.requests]}")
    try:
        got = json.loads(r["body"] or b"{}")
    except ValueError:
        fail(f"the PATCH body is not JSON: {r['body']!r}")
    if got != want:
        fail(f"PATCH body {got}, expected {want}")
    context.ui_patch_mark = u.requests.index(r)


@then(r'the UI has not called PATCH /schemas/\{schemaName\}')
def step_no_patch(context):
    u = U(context)
    u.settle(1500)
    if u.calls("PATCH", None):
        fail(f"the UI called PATCH: {[x['url'] for x in u.calls('PATCH', None)]}")


@then(r'the list is refreshed and the row of "(?P<alias>\w+)" shows status "(?P<st>\w+)"')
def step_refreshed_status(context, alias, st):
    u = U(context)
    since = getattr(context, "ui_patch_mark", 0)
    if u.wait_call("GET", "/schemas", since=since) is None:
        fail("the list was not read again after the PATCH")
    step_row_status(context, alias, st)


@then(r'the row of "(?P<alias>\w+)" shows status "(?P<st>\w+)"')
def step_row_status(context, alias, st):
    page = P(context)
    name = ref(context, alias).name
    row = page.get_by_role("row").filter(has=page.get_by_role("cell", name=name, exact=True)) \
        .filter(has=page.get_by_role("cell", name=st, exact=True))
    try:
        row.first.wait_for(state="visible", timeout=T)
    except Exception:
        cells = row_of(context, alias, timeout=3000).get_by_role("cell").all_inner_texts()
        fail(f"the row of {alias} does not show {st}: {cells}")


@then(r'a success message "(?P<title>[^"]+)" with the text "(?P<text>[^"]+)" is shown')
def step_success_message(context, title, text):
    page = P(context)
    visible_text(page, text)
    visible_text(page, title, exact=True)


@then(r'an error notification shows the problem detail')
def step_error_notification(context):
    visible_text(P(context), context.ui_stub_detail)


@then(r'the row of "(?P<alias>\w+)" has no "Revoke" action')
def step_no_revoke(context, alias):
    ensure_list(context)
    row = row_of(context, alias)
    if row_action(context, row, REVOKE_RX) is not None:
        fail(f"the row of {alias} (REVOKED) has a Revoke action (D33)")


@then(r'no row has a "Publish" action')
def step_no_publish(context):
    page = P(context)
    t = page.get_by_role("table").first
    n = sum(t.get_by_role(role, name=PUBLISH_RX).count() for role in ("button", "link", "menuitem"))
    if n:
        fail(f"{n} Publish actions on the list (D9)")


# ---------------------------------------------------------------- downloads
@when(r'the user clicks "Download" in the actions of "(?P<alias>\w+)"')
def step_click_download(context, alias):
    ensure_list(context)
    b = row_action(context, row_of(context, alias), rx("Download"))
    if b is None:
        fail(f"no Download action for {alias}")
    context.ui_since = U(context).mark()
    context.ui_url_before = P(context).url
    b.click()


@when(r'the user downloads version "(?P<v>\w+)"')
def step_download_version(context, v):
    page = P(context)
    row = page.get_by_role("row").filter(has=page.get_by_role("cell", name=v, exact=True)).first
    row.wait_for(state="visible")
    b = row_action(context, row, rx("Download"))
    if b is None:
        fail(f"no Download action on the row of version {v}")
    context.ui_since = U(context).mark()
    b.click()


def assert_get_with_type(context, alias, suffix):
    u = U(context)
    r = ref(context, alias)
    path = f"/schemas/{r.name}{suffix}"
    call = u.wait_call("GET", path, since=getattr(context, "ui_since", 0))
    if call is None:
        fail(f"no GET {path}; calls: {[x['url'] for x in u.requests[getattr(context, 'ui_since', 0):]]}")
    st = call["query"].get("schemaType")
    if not (st == r.schema_type or (st is None and r.schema_type == "RESOURCE")):
        fail(f"GET {path} sent schemaType={st}, the schema is {r.schema_type}")


@then(r'the UI calls GET /schemas/\{schemaName\} with the schema type of "(?P<alias>\w+)"')
def step_called_latest(context, alias):
    assert_get_with_type(context, alias, "")


@then(r'the UI calls GET /schemas/\{schemaName\}/(?P<v>\d+) with the schema type of "(?P<alias>\w+)"')
def step_called_version(context, v, alias):
    assert_get_with_type(context, alias, f"/{v}")


@then(r'the UI has called GET /schemas/\{schemaName\}/versions with the schema type of "(?P<alias>\w+)"')
def step_called_versions(context, alias):
    context.ui_since = 0
    assert_get_with_type(context, alias, "/versions")


def wait_download(context):
    u = U(context)
    deadline_ms = T
    while not u.downloads and deadline_ms > 0:
        u.page.wait_for_timeout(100)
        deadline_ms -= 100
    if not u.downloads:
        fail("no file was downloaded")
    return u.downloads[-1]


@then(r'a file "(?P<fname>[^"]+)" with the Turtle content is downloaded')
def step_file_turtle(context, fname):
    d = wait_download(context)
    want = subst(context, fname)
    if d.suggested_filename != want:
        fail(f"downloaded file name {d.suggested_filename!r}, expected {want!r}")
    text = open(d.path(), encoding="utf-8").read()
    alias = re.search(r"\{name of (\w+)\}", fname).group(1)
    versions = ref(context, alias).versions
    latest = versions[max(versions, key=int)]
    from rdflib.compare import to_isomorphic
    try:
        same = to_isomorphic(rdflib.Graph().parse(data=text, format="turtle")) == \
            to_isomorphic(rdflib.Graph().parse(data=latest, format="turtle"))
    except Exception as exc:
        fail(f"the downloaded file is not Turtle: {exc}")
    if not same:
        fail("the downloaded Turtle is not the content of the latest version")


@then(r'a file "(?P<fname>[^"]+)" is downloaded')
def step_file(context, fname):
    d = wait_download(context)
    want = subst(context, fname)
    if d.suggested_filename != want:
        fail(f"downloaded file name {d.suggested_filename!r}, expected {want!r}")


@then(r"a message '(?P<text>.+)' is shown")
def step_message(context, text):
    visible_text(P(context), subst(context, text))


@then(r'a "Download Error" message with the problem detail is shown')
def step_download_error(context):
    page = P(context)
    visible_text(page, "Download Error")
    visible_text(page, context.ui_stub_detail)


@then(r'the user stays on the schema list page')
def step_stays_list(context):
    page = P(context)
    if page.url != context.ui_url_before:
        fail(f"the page changed from {context.ui_url_before} to {page.url}")
    expect(header_cells(page).first).to_be_visible(timeout=T)


# ---------------------------------------------------------------- create form
NEW_SCHEMA_RX = rx("Create New Schema", "New schema", "Create schema", "New Schema")
NEW_VERSION_RX = rx("Create New Version", "New version", "Create version")


@when(r'the user opens the "Create New Schema" form')
def step_open_create(context):
    ensure_list(context)
    page = P(context)
    b = page.get_by_role("button", name=NEW_SCHEMA_RX).or_(page.get_by_role("link", name=NEW_SCHEMA_RX)).first
    b.click()
    expect(page.get_by_label(SCHEMA_NAME_RX).first).to_be_visible(timeout=T)


@then(r'schema type "(?P<st>\w+)" is selected and the resource type control is enabled')
def step_default_type(context, st):
    form = create_form(context)
    text, value = selected_text(combobox(form, "Schema type"))
    if not (option_pattern(st).search(text) or value.upper() == st.upper()):
        fail(f"schema type shows {text!r} ({value!r}), expected {st}")
    if is_disabled(combobox(form, "Resource type")):
        fail("the resource type control is disabled")


@when(r'the user enters a new name, a title and a description')
def step_enter_fields(context):
    form = create_form(context)
    r = ref(context, "New")
    form.get_by_label(SCHEMA_NAME_RX).first.fill(r.name)
    form.get_by_label(re.compile(r"^\s*title", re.I)).first.fill(f"Title of {r.name}")
    form.get_by_label(re.compile(r"^\s*description", re.I)).first.fill(f"Description of {r.name}")
    context.ui_form_alias = "New"


@when(r'the user chooses resource type "(?P<rt>\w+)"')
def step_choose_rt(context, rt):
    form = create_form(context)
    choose(P(context), combobox(form, "Resource type"), kind(rt))
    context.ui_form_rt = kind(rt)


@when(r'the user chooses schema type "(?P<st>\w+)"')
def step_choose_st(context, st):
    form = create_form(context)
    choose(P(context), combobox(form, "Schema type"), st)
    context.ui_form_st = st.upper()


@then(r'the resource type control is cleared and disabled')
def step_rt_control_cleared(context):
    assert_cleared_disabled(combobox(create_form(context), "Resource type"), "resource type control")


@when(r'the user uploads a valid "\.ttl" file')
def step_upload_valid(context):
    alias = getattr(context, "ui_form_alias", "New")
    upload(context, create_form(context), alias, "resource-valid.ttl",
           getattr(context, "ui_form_rt", "Data"), getattr(context, "ui_form_st", "RESOURCE"))


@when(r'the user submits the form')
def step_submit(context):
    u = U(context)
    page = u.page
    form = version_form(context) if page.get_by_label(CHANGELOG_RX).count() and not page.get_by_label(SCHEMA_NAME_RX).count() \
        else create_form(context)
    b = submit_button(form)
    expect(b).to_be_enabled(timeout=T)
    context.ui_since = u.mark()
    context.ui_url_before = page.url
    b.click()


def wait_post(context, suffix):
    u = U(context)
    r = u.wait_call("POST", suffix, since=getattr(context, "ui_since", 0), need_response=True, timeout_ms=150000)
    if r is None:
        fail(f"the UI did not call POST {suffix}")
    return r


@when(r'the user submits the create form with (?:schema type "(?P<st>\w+)", )?(?P<who>a new name|the name of "(?P<alias>\w+)")'
      r'(?:, resource type "(?P<rt>\w+)")? and (?P<file>a valid file|a file with a syntax error|a file without a default property|a file with an unknown internal term)')
def step_submit_create(context, st, who, alias, rt, file):
    step_open_create(context)
    st = (st or "RESOURCE").upper()
    form = create_form(context)
    a = alias or "New"
    r = ref(context, a)
    form.get_by_label(SCHEMA_NAME_RX).first.fill(r.name)
    form.get_by_label(re.compile(r"^\s*title", re.I)).first.fill(f"Title of {r.name}")
    form.get_by_label(re.compile(r"^\s*description", re.I)).first.fill(f"Description of {r.name}")
    if st != "RESOURCE":
        choose(P(context), combobox(form, "Schema type"), st)
    if rt:
        choose(P(context), combobox(form, "Resource type"), kind(rt))
    upload(context, form, a, FILE_FIXTURE[file], kind(rt), st)
    context.ui_form_alias, context.ui_form_rt, context.ui_form_st = a, kind(rt), st
    step_submit(context)
    context.ui_post = wait_post(context, "/schemas")


def post_fields(r):
    return parse_multipart(r["headers"].get("content-type", ""), r["body"])


@then(r'the UI calls POST /schemas with the fields name, title, description, schemaType "(?P<st>\w+)", resourceType "(?P<rt>\w+)" and schemaFile')
def step_called_post(context, st, rt):
    r = wait_post(context, "/schemas")
    f = post_fields(r)
    name = ref(context, "New").name
    want = {"name": name, "title": f"Title of {name}", "description": f"Description of {name}", "schemaType": st, "resourceType": rt}
    wrong = {k: (f.get(k) or {}).get("value") for k, v in want.items() if (f.get(k) or {}).get("value") != v}
    if wrong:
        fail(f"POST /schemas fields differ: {wrong}; expected {want}")
    if "schemaFile" not in f or not f["schemaFile"]["filename"]:
        fail(f"POST /schemas has no schemaFile file part; parts: {list(f)}")
    if "schemaName" in f:
        fail("POST /schemas sent a field schemaName (D5)")


@then(r'the UI calls POST /schemas with schemaType "(?P<st>\w+)" and without resourceType')
def step_called_post_search(context, st):
    f = post_fields(wait_post(context, "/schemas"))
    if (f.get("schemaType") or {}).get("value") != st:
        fail(f"POST /schemas schemaType is {(f.get('schemaType') or {}).get('value')!r}, expected {st}")
    if "resourceType" in f:
        fail(f"POST /schemas sent resourceType={f['resourceType']['value']!r} with {st} (D34)")


def assert_list_page_with_success(context):
    page = P(context)
    expect(page.get_by_label(SCHEMA_NAME_RX)).to_have_count(0, timeout=T)
    visible_text(page, re.compile(r"success", re.I))
    expect(header_cells(page).first).to_be_visible(timeout=T)


@then(r'the form closes and the list page shows a success message')
def step_form_closes(context):
    r = wait_post(context, "/schemas")
    if r["response"].status != 201:
        fail(f"POST /schemas answered {r['response'].status}: {r['response'].text()[:500]}")
    assert_list_page_with_success(context)


@then(r'the list page shows a success message')
def step_list_success(context):
    assert_list_page_with_success(context)


@then(r'the user stays on the form')
def step_stays_form(context):
    u = U(context)
    r = getattr(context, "ui_post", None)
    if r is None or r["response"] is None:
        fail("no API answer to the form")
    u.settle(1000)
    field = u.page.get_by_label(SCHEMA_NAME_RX if "/versions" not in r["path"] else CHANGELOG_RX)
    expect(field.first).to_be_visible(timeout=T)


def message_at_top(context, text, form):
    page = P(context)
    loc = visible_text(page, text)
    box = loc.bounding_box()
    first = form.get_by_role("textbox").filter(visible=True).first
    fbox = first.bounding_box() if first.count() else None
    if box and fbox and box["y"] > fbox["y"]:
        fail(f"the message {text!r} is below the first form field (y {box['y']:.0f} > {fbox['y']:.0f}), not at the top")
    return loc


def current_form(context):
    r = getattr(context, "ui_post", None)
    return version_form(context) if r is not None and "/versions" in r["path"] else create_form(context)


@then(r'the form shows at the top "(?P<text>[^"]+)"')
def step_form_top_exact(context, text):
    message_at_top(context, text, current_form(context))


@then(r'the form shows at the top a message with "(?P<text>[^"]+)"')
def step_form_top_prefix(context, text):
    message_at_top(context, text, current_form(context))


@then(r'the form shows at the top the problem title and one line per description')
def step_form_problem(context):
    r = context.ui_post
    body = response_json(r) or {}
    if not body.get("title"):
        fail(f"the API answer has no problem title: {r['response'].status} {body}")
    form = current_form(context)
    message_at_top(context, body["title"], form)
    lines = [i.get("description") for i in body.get("issues") or [] if i.get("description")] or [body.get("detail")]
    for line in lines:
        if line:
            visible_text(P(context), line.strip().splitlines()[0][:200])


@then(r'the form shows one line per validation issue')
def step_form_issues(context):
    body = response_json(context.ui_post) or {}
    issues = [i.get("description") for i in body.get("issues") or [] if i.get("description")]
    if not issues:
        fail(f"the API answer has no validation issues: {body}")
    for d in issues:
        visible_text(P(context), d.strip().splitlines()[0][:200])


@then(r'no validation error is shown')
def step_no_validation_error(context):
    r = getattr(context, "ui_post", None)
    if r is None or r["response"] is None:
        fail("no API answer to the form")
    if r["response"].status != 201:
        fail(f"the API answered {r['response'].status}: {r['response'].text()[:500]}")
    page = P(context)
    U(context).settle(800)
    for p in VALIDATION_PREFIXES:
        if page.get_by_text(p).filter(visible=True).count():
            fail(f"a validation error {p!r} is shown")


@when(r'the user leaves the name empty and submits')
def step_leave_name_empty(context):
    u = U(context)
    form = create_form(context)
    r = ref(context, "New")
    form.get_by_label(re.compile(r"^\s*title", re.I)).first.fill(f"Title of {r.name}")
    form.get_by_label(re.compile(r"^\s*description", re.I)).first.fill(f"Description of {r.name}")
    choose(u.page, combobox(form, "Resource type"), "Data")
    upload(context, form, "New", "resource-valid.ttl", "Data")
    name = form.get_by_label(SCHEMA_NAME_RX).first
    name.fill("x")
    name.fill("")
    name.blur()
    context.ui_since = u.mark()
    b = submit_button(form)
    if b.count() and not is_disabled(b):
        b.click()
    else:
        form.get_by_label(re.compile(r"^\s*title", re.I)).first.press("Enter")
    u.settle(800)


@then(r'the form shows an inline message next to the (?P<field>\w+) field')
def step_inline(context, field):
    page = P(context)
    if field == "name":
        form = create_form(context)
        ctrl = form.get_by_label(SCHEMA_NAME_RX).first
    elif field == "changelog":
        form = version_form(context)
        ctrl = form.get_by_label(CHANGELOG_RX).first
    else:
        form = version_form(context)
        ctrl = form.locator("input[type=file]").first
    msg = None
    for _ in range(int(T / 250)):
        msg = inline_message(ctrl)
        if msg:
            break
        page.wait_for_timeout(250)
    if not msg:
        fail(f"no inline message next to the {field} field")


@then(r'the UI has not called POST /schemas')
def step_no_post(context):
    u = U(context)
    u.settle(1000)
    if u.calls("POST", "/schemas"):
        fail("the UI called POST /schemas")


# ---------------------------------------------------------------- new version form
@when(r'the user starts "Create New Version"')
def step_start_version(context):
    page = P(context)
    b = page.get_by_role("button", name=NEW_VERSION_RX).or_(page.get_by_role("link", name=NEW_VERSION_RX)).first
    b.click()
    expect(page.get_by_label(CHANGELOG_RX).first).to_be_visible(timeout=T)


def details_alias(context):
    """The schema whose details page is open: the last alias created in the scenario."""
    names = list(context.world.schemas)
    for a in ("A", "S"):
        if a in names:
            return a
    return names[-1]


@when(r'the user enters a changelog and uploads a valid "\.ttl" file')
def step_changelog_and_file(context):
    form = version_form(context)
    a = details_alias(context)
    r = ref(context, a)
    form.get_by_label(CHANGELOG_RX).first.fill(f"Changelog from the UI {uuid.uuid4().hex[:6]}")
    upload(context, form, a, "resource-valid.ttl", kind(r.resource_type), r.schema_type)


@when(r'the user leaves the changelog empty')
def step_changelog_empty(context):
    form = version_form(context)
    a = details_alias(context)
    r = ref(context, a)
    upload(context, form, a, "resource-valid.ttl", kind(r.resource_type), r.schema_type)
    cl = form.get_by_label(CHANGELOG_RX).first
    cl.fill("x")
    cl.fill("")
    cl.blur()
    U(context).settle(500)


@when(r'the user uploads no file')
def step_no_file(context):
    form = version_form(context)
    cl = form.get_by_label(CHANGELOG_RX).first
    cl.fill(f"Changelog from the UI {uuid.uuid4().hex[:6]}")
    cl.blur()
    U(context).settle(500)


@then(r'the submit button is disabled')
def step_submit_disabled(context):
    b = submit_button(version_form(context))
    if not is_disabled(b):
        fail("the submit button is enabled")


@when(r'the user submits a new version with (?P<file>a valid file|a file with a syntax error|a file with an unknown internal term)')
def step_submit_version(context, file):
    step_start_version(context)
    form = version_form(context)
    a = details_alias(context)
    r = ref(context, a)
    form.get_by_label(CHANGELOG_RX).first.fill(f"Changelog from the UI {uuid.uuid4().hex[:6]}")
    upload(context, form, a, FILE_FIXTURE[file], kind(r.resource_type), r.schema_type)
    u = U(context)
    b = submit_button(form)
    expect(b).to_be_enabled(timeout=T)
    context.ui_since = u.mark()
    b.click()
    context.ui_post = wait_post(context, f"/schemas/{r.name}/versions")


@then(r'the UI calls POST /schemas/\{schemaName\}/versions as multipart/form-data with schemaType "(?P<st>\w+)" and without a version')
def step_called_post_version(context, st):
    r = ref(context, details_alias(context))
    call = wait_post(context, f"/schemas/{r.name}/versions")
    context.ui_post = call
    ct = call["headers"].get("content-type", "")
    if not ct.startswith("multipart/form-data"):
        fail(f"POST versions content type is {ct!r}, expected multipart/form-data")
    f = post_fields(call)
    if (f.get("schemaType") or {}).get("value") != st:
        fail(f"POST versions schemaType is {(f.get('schemaType') or {}).get('value')!r}, expected {st}")
    if "version" in f:
        fail(f"POST versions sent a version field: {f['version']['value']!r} (D3)")
    for k in ("changelog", "schemaFile"):
        if k not in f:
            fail(f"POST versions has no {k} part; parts: {list(f)}")


@then(r'the UI calls POST /schemas/\{schemaName\}/versions with schemaType "(?P<st>\w+)"')
def step_called_post_version_type(context, st):
    r = ref(context, details_alias(context))
    call = wait_post(context, f"/schemas/{r.name}/versions")
    context.ui_post = call
    f = post_fields(call)
    if (f.get("schemaType") or {}).get("value") != st:
        fail(f"POST versions schemaType is {(f.get('schemaType') or {}).get('value')!r}, expected {st}")


@then(r'the user is back on the details page of "(?P<alias>\w+)"')
def step_back_on_details(context, alias):
    page = P(context)
    call = getattr(context, "ui_post", None)
    if call is not None and call["response"] is not None and call["response"].status != 201:
        fail(f"POST versions answered {call['response'].status}: {call['response'].text()[:400]}")
    expect(page.get_by_label(CHANGELOG_RX)).to_have_count(0, timeout=T)
    expect(page.get_by_role("heading", name=ref(context, alias).name).first).to_be_visible(timeout=T)
    expect(page.get_by_role("table").first).to_be_visible(timeout=T)


@then(r'the versions table shows version "(?P<v>\w+)"')
def step_versions_show(context, v):
    page = P(context)
    expect(page.get_by_role("row").filter(has=page.get_by_role("cell", name=v, exact=True)).first).to_be_visible(timeout=T)


@then(r'the form has no schema type selection box')
def step_no_type_box(context):
    form = version_form(context)
    n = form.get_by_role("combobox", name=re.compile(r"schema\s*type", re.I)).count() + \
        form.get_by_label(re.compile(r"schema\s*type", re.I)).count()
    if n:
        fail("the new version form has a schema type selection box (D14)")


@then(r'the form has no version field')
def step_no_version_field(context):
    form = version_form(context)
    n = form.get_by_label(re.compile(r"^\s*version\b", re.I)).count()
    if n:
        fail("the new version form has a version field (D3)")


# ---------------------------------------------------------------- write actions for a viewer
def assert_disabled_action(loc, what):
    if loc is None or loc.count() == 0:
        fail(f'the action "{what}" is not shown; D26 says write actions are disabled, not hidden')
    if not is_disabled(loc.first):
        fail(f'the action "{what}" is enabled for a user without GA_SCHEMA_ADMIN (D26)')


@then(r'the actions "New schema" and "Revoke" are disabled')
def step_viewer_list(context):
    page = P(context)
    assert_disabled_action(page.get_by_role("button", name=NEW_SCHEMA_RX), "New schema")
    row = row_of(context, "A")
    assert_disabled_action(row_action(context, row, REVOKE_RX), "Revoke")


@then(r'the action "Create New Version" is disabled')
def step_viewer_details(context):
    page = P(context)
    assert_disabled_action(page.get_by_role("button", name=NEW_VERSION_RX), "Create New Version")


# ---------------------------------------------------------------- accessibility
@when(r'the accessibility check runs on the page')
def step_axe(context):
    from axe_playwright_python.sync_playwright import Axe
    page = P(context)
    U(context).settle(800)
    res = Axe().run(page, options={"runOnly": {"type": "tag", "values": ["wcag2a", "wcag2aa", "wcag21a", "wcag21aa"]}})
    violations = res.response.get("violations", [])
    context.ui_axe = violations
    entry = {"scenario": context.scenario.name, "url": page.url,
             "violations": [{"id": v["id"], "impact": v.get("impact"), "help": v.get("help"),
                             "nodes": len(v.get("nodes", [])),
                             "targets": [n.get("target") for n in v.get("nodes", [])][:5]} for v in violations]}
    A11Y_RESULTS.append(entry)
    out = config.ROOT / "reports" / "a11y.json"
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps(A11Y_RESULTS, indent=2))


@then(r'it reports no WCAG 2\.1 AA violations')
def step_axe_none(context):
    v = context.ui_axe
    if v:
        lines = [f"{x['id']} ({x.get('impact')}, {len(x.get('nodes', []))} nodes): {x.get('help')}" for x in v]
        fail("WCAG 2.1 AA violations:\n  " + "\n  ".join(lines))
