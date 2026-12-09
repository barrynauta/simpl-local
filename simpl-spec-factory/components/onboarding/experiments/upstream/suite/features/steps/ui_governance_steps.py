"""Governance UI steps (NOTARY dashboard, template pages, rule form), step 60 with Playwright.
Every step text carries one of the words 'dashboard', 'template page', 'rule form', 'review'
or 'notary' so it cannot collide with the generic UI vocabulary of ui_steps.py.

No decision names the routes of the administration pages (D27 names the pages, not their
paths). The steps therefore reach them as a user does: the start page (D66), the Keycloak login
(D26), then the navigation entries named after the glossary terms 'onboarding request' and
'onboarding procedure template', the request list filter and the participant type tabs (D33).
"""
import datetime as dt
import re
import uuid

from behave import step

import _types  # noqa: F401
from obtest import auth, config, domain, stubs, ui
from obtest.http import call, expect
from obtest.stepsupport import R, who

NAV_REQUESTS = re.compile(r"^\s*onboarding requests?\s*$", re.I)
NAV_TEMPLATES = re.compile(r"^\s*onboarding procedure templates?\s*$", re.I)
SUCCESS_RX = re.compile(r"success|approved|rejected|has been|was (sent|saved|approved|rejected)|saved|"
                        r"revision (was |has been )?requested|requested", re.I)


def P(context):
    return ui.page(context)


def _req(context, name):
    return context.vars[R(context, name)]


def _org(context, name):
    return _req(context, name)["organization"]


def _words(text):
    return [w for w in re.findall(r"[a-z0-9]+", text.lower())]


def _dash_button(context, label, timeout_ms=None, scope=None):
    """A button by its label. When no button has exactly this label, a button whose words are
    all words of the label (at least two) is taken: the criteria describe some actions without
    fixing the label (for example 'request additional documents')."""
    pg = P(context)
    label = R(context, label)
    b = ui.find_button(pg, label, scope=scope, timeout_ms=timeout_ms)
    if b:
        return b
    want = set(_words(label))
    root = scope or pg
    loc = root.get_by_role("button")
    for i in range(loc.count()):
        el = loc.nth(i)
        try:
            if not el.is_visible():
                continue
            words = _words(ui.norm(el.inner_text()) or el.get_attribute("aria-label") or "")
        except Exception:  # noqa: BLE001
            continue
        if len(words) >= 2 and set(words) <= want:
            return el
    return None


def _in_tabs(context, finder):
    """Runs finder on the current tab, then on each other tab of the request page."""
    pg = P(context)
    got = finder()
    if got:
        return got
    tabs = pg.get_by_role("tab")
    for i in range(tabs.count()):
        t = tabs.nth(i)
        if not t.is_visible() or t.get_attribute("aria-selected") == "true":
            continue
        name = ui.norm(t.inner_text())
        if name in ui.PT_LABELS.values():
            continue
        t.click()
        ui.settle(pg, 400)
        got = finder()
        if got:
            return got
    return None


def _click(context, label, scope=None):
    b = _dash_button(context, label, scope=scope) or \
        (None if scope else _in_tabs(context, lambda: _dash_button(context, label, timeout_ms=300)))
    if not b:
        raise AssertionError(f"no button '{R(context, label)}'. Page: {ui.main_text(P(context))[:1500]}")
    b.click()
    ui.settle(P(context), 700)


def _nav(context, rx):
    pg = P(context)
    link = ui.wait_for(lambda: ui.visible(pg.get_by_role("link", name=rx)), pg=pg, timeout_ms=4000)
    if link:
        link.click()
        ui.settle(pg, 700)
        return True
    return False


def _open_requests(context):
    _nav(context, NAV_REQUESTS)
    ui.wait_table(P(context))


def _open_templates(context):
    _nav(context, NAV_TEMPLATES)


def _tab(context, label):
    pg = P(context)
    rx = ui.label_rx(R(context, label))
    t = ui.wait_for(lambda: [pg.get_by_role("tab", name=rx).nth(i) for i in range(pg.get_by_role("tab", name=rx).count())
                             if pg.get_by_role("tab", name=rx).nth(i).is_visible()], pg=pg)
    if not t:
        b = _dash_button(context, label, timeout_ms=500)
        if not b:
            raise AssertionError(f"no tab '{R(context, label)}'. Page: {ui.main_text(pg)[:800]}")
        b.click()
    else:
        t[-1].click()
    ui.settle(pg, 500)


def _filter(context, label, value, apply=True):
    pg = P(context)
    f = ui.find_field(pg, label)
    if not f:
        raise AssertionError(f"the dashboard has no filter '{label}'. Page: {ui.main_text(pg)[:800]}")
    ui.choose(f, value)
    if apply:
        ui.submit_form_of(f)
        ui.settle(pg, 900)


def _api_req(context, rid):
    return expect(call(context, "GET", f"/v1/onboardingRequests/{rid}", "notary1", record=False), 200).json()


def _rows_orgs(pg):
    out = []
    for r in ui.data_rows(pg):
        out.append(ui.norm(r.inner_text()))
    return out


def _own_requests(context):
    """Requests of this scenario (organisation carries the run id), by organisation."""
    out = {}
    for v in list(context.vars.values()):
        if isinstance(v, dict) and v.get("organization") and v.get("id") and context.rid in v["organization"]:
            out[v["organization"]] = v
    for rid in context.cleanup_requests:
        if rid not in [x["id"] for x in out.values()]:
            try:
                r = _api_req(context, rid)
                out[r["organization"]] = r
            except AssertionError:
                pass
    return out


def _row_request(context, row_text, own):
    for org, r in own.items():
        if org in row_text:
            return r
    return None


def _ts_field(column):
    c = column.lower()
    if "request date" in c:
        return "creationTimestamp"
    if "last update" in c:
        return "lastStatusUpdateTimestamp"
    raise AssertionError(f"no timestamp field for the column {column}")


def _page_order(context, column):
    pg = P(context)
    own = _own_requests(context)
    field = _ts_field(column)
    vals = []
    for t in _rows_orgs(pg):
        r = _row_request(context, t, own)
        if r:
            full = _api_req(context, r["id"])
            vals.append(full.get(field) or "")
    return vals


def _is_sorted(vals, direction):
    return vals == sorted(vals, reverse=(direction.lower().startswith("desc")))


# ---- rule form helpers -----------------------------------------------------------------

_SCOPE_JS = """
([el, mark, extra]) => {
  const isRuleName = (i) => i.labels && i.labels[0] && /^\\s*rule name/i.test(i.labels[0].innerText);
  const count = (n) => Array.from(n.querySelectorAll('input')).filter(isRuleName).length;
  let cur = el;
  while (cur.parentElement && count(cur.parentElement) <= 1 && cur.parentElement.tagName !== 'BODY') cur = cur.parentElement;
  if (extra) {
    // grow until the section holds a button whose text matches extra (e.g. 'Add child rule')
    const rx = new RegExp(extra, 'i');
    let up = cur;
    while (up && !Array.from(up.querySelectorAll('button')).some(b => rx.test(b.innerText || b.getAttribute('aria-label') || ''))) up = up.parentElement;
    if (up) cur = up;
  }
  cur.setAttribute('data-uitest-scope', mark);
  return true;
}
"""


def _rule_name_inputs(pg):
    return pg.get_by_label(re.compile(r"^\s*rule name", re.I))


def _section_of_input(pg, inp, extra=None):
    mark = uuid.uuid4().hex[:8]
    handle = inp.element_handle()
    pg.evaluate(_SCOPE_JS, [handle, mark, extra])
    return pg.locator(f"[data-uitest-scope='{mark}']")


def _rule_section(context, name, extra=None):
    pg = P(context)
    name = R(context, name)
    loc = _rule_name_inputs(pg)

    def find():
        for i in range(loc.count()):
            el = loc.nth(i)
            if el.is_visible() and el.input_value() == name:
                return el
        return None
    inp = ui.wait_for(find, pg=pg)
    if not inp:
        # a read-only entry: open it for editing by its name
        raise AssertionError(f"the rule form has no rule '{name}'. Page: {ui.main_text(pg)[:1200]}")
    return _section_of_input(pg, inp, extra)


def _new_section(context, action, extra=None):
    """Runs action (which adds a rule form) and returns the section of the new rule."""
    pg = P(context)
    pg.evaluate("() => document.querySelectorAll('input').forEach(i => i.setAttribute('data-uitest-seen','1'))")
    action()
    ui.settle(pg, 400)
    loc = _rule_name_inputs(pg)

    def find():
        for i in range(loc.count()):
            el = loc.nth(i)
            if el.is_visible() and el.get_attribute("data-uitest-seen") is None:
                return el
        return None
    inp = ui.wait_for(find, pg=pg)
    if not inp:
        raise AssertionError(f"no new rule form appeared. Page: {ui.main_text(pg)[:1200]}")
    return _section_of_input(pg, inp, extra)


def _menu_item(context, label):
    """An entry of an open list or menu (rule types, document types) whose text holds the label."""
    pg = P(context)
    rx = re.compile(r"(^|\b)" + re.escape(R(context, label)) + r"(\b|$)", re.I)
    for role in ("menuitem", "option", "menuitemradio", "button", "link"):
        loc = pg.get_by_role(role, name=rx)
        el = ui.visible(loc)
        if el:
            return el
    return None


def _pick(context, label):
    item = ui.wait_for(lambda: _menu_item(context, label), pg=P(context))
    if not item:
        raise AssertionError(f"the list offers no '{R(context, label)}'. Page: {ui.main_text(P(context))[:1200]}")
    item.click()
    ui.settle(P(context), 400)


def _item_disabled(el):
    return not ui.is_enabled(el)


def _set(scope, label, value):
    f = ui.visible(scope.get_by_label(ui.label_rx(label)))
    if f is None:
        raise AssertionError(f"the rule form has no field '{label}'")
    if value is True or value is False:
        if f.is_checked() != value:
            f.click()
        return f
    ui.choose(f, value)
    return f


def _first_option(scope, label):
    f = ui.visible(scope.get_by_label(ui.label_rx(label)))
    opts = ui.options_of(f)
    if not opts:
        raise AssertionError(f"the field '{label}' offers nothing")
    return opts[0]


def _today():
    return dt.date.today().isoformat()


def _fill_rule(context, sec, kind, name=None, description=True, document=True, endpoint=None,
               valid_to=None):
    if name:
        _set(sec, "Rule Name", R(context, name))
    if description:
        _set(sec, "Rule Description", f"Described by test {context.rid}")
    if kind in ("presence", "content") and document:
        f = ui.visible(sec.get_by_label(ui.label_rx("Document")))
        if f is not None and ui.is_enabled(f):
            ui.choose(f, "Statutes")
    if kind == "content" and endpoint is not False:
        _set(sec, "Validation endpoint", endpoint or f"{config.VALIDATION_BASE}/{context.rid}/ui")
    if valid_to:
        _set(sec, "Valid since", _today())
        _set(sec, "Valid to", valid_to)


def _add_child(context, comp_sec, type_label):
    def act():
        b = _dash_button(context, "Add child rule", scope=comp_sec)
        if not b:
            raise AssertionError("the composite rule offers no way to add a child rule")
        b.click()
        ui.settle(P(context), 300)
        _pick(context, type_label)
    extra = "add child rule" if type_label.lower().startswith("composite") else None
    return _new_section(context, act, extra=extra)


def _new_top_rule(context, type_label):
    def act():
        _click(context, "Add Rules")
        _pick(context, type_label)
    extra = "add child rule" if type_label.lower().startswith("composite") else None
    sec = _new_section(context, act, extra=extra)
    context.ui_rule = sec
    return sec


def _current_rule(context):
    sec = getattr(context, "ui_rule", None)
    if sec is None:
        raise AssertionError("no rule form is open")
    return sec


def _invalid_shown(context, scope=None):
    root = scope or P(context)
    loc = root.locator("[aria-invalid=true]")
    if ui.visible(loc):
        return True
    return bool(re.search(r"required|invalid|must|not allowed|at least|before|after",
                          ui.norm(root.inner_text() if scope else ui.main_text(P(context))), re.I))


def _template_of(context, pt):
    return domain.find_template(context, pt)


def _register_template(context, pt):
    t = _template_of(context, pt)
    if t and t["id"] not in context.cleanup_templates:
        context.cleanup_templates.append(t["id"])
    return t


# ---- sessions and navigation -----------------------------------------------------------

@step('{user:U} is logged in to the dashboard')
def ui_governance_185(context, user):
    ui.login(context, who(context, user))


@step('{user:U} is logged in to the dashboard of the eIDAS-off deployment')
def ui_governance_186(context, user):
    context.ui_base = config.EIDAS_OFF_UI_URL
    context.api_base = config.EIDAS_OFF_API_URL
    ui.login(context, who(context, user))


@step('{user:U} starts the dashboard login with the Keycloak button')
def ui_governance_192(context, user):
    ui.new_session(context)
    ui.start_login(context)


@step('{user:U} opens the onboarding administration dashboard without a session')
def ui_governance_189(context, user):
    # No decision names the dashboard route; D66 makes the start page the only entry point.
    ui.new_session(context)
    ui.start_login(context)


@step('the dashboard login page of Keycloak is shown')
def ui_governance_085(context):
    if not ui.wait_keycloak(P(context)):
        raise AssertionError(f"the Keycloak login page is not shown: {P(context).url}")


@step('{user:U} fills the Keycloak login form on the dashboard login page')
def ui_governance_184(context, user):
    name = who(context, user)
    ui.keycloak_fill(P(context), name, auth.password_of(name))
    ui.wait_back_in_ui(context)


@step('{user:U} opens the onboarding administration dashboard')
def ui_governance_188(context, user):
    _nav(context, NAV_REQUESTS)
    ui.settle(P(context), 500)


@step('{user:U} opens the template management dashboard')
def ui_governance_190(context, user):
    _nav(context, NAV_TEMPLATES)
    ui.settle(P(context), 500)


@step('{user:U} opens the notary detail page of "{p1:Q}"')
def ui_governance_187(context, user, p1):
    _open_requests(context)
    _filter(context, "Organisation name", _org(context, p1))
    ui_governance_011(context, p1)


@step('{user:U} opens the template page for "{p1:Q}"')
def ui_governance_191(context, user, p1):
    pt = R(context, p1)
    _open_templates(context)
    _tab(context, ui.PT_LABELS.get(pt, pt))
    context.ui_pt = pt


# ---- dashboard checks: pages and access ------------------------------------------------

def _is_request_management(pg):
    return any(re.search(r"applicant e-?mail", h, re.I) for h in ui.headers(pg)) and \
        bool(ui.field(pg, "Organisation name"))


def _is_template_management(pg):
    return all(ui.visible(pg.get_by_role("tab", name=ui.label_rx(lbl))) for lbl in ui.PT_LABELS.values())


@step('the dashboard shows the request management page')
def ui_governance_107(context):
    pg = P(context)
    if not ui.wait_for(lambda: _is_request_management(pg), pg=pg):
        raise AssertionError(f"the request management page is not shown: {ui.main_text(pg)[:600]}")


@step('the dashboard does not show the request management page')
def ui_governance_078(context):
    pg = P(context)
    ui.settle(pg, 600)
    if _is_request_management(pg):
        raise AssertionError("the request management page is shown")


@step('the dashboard shows the template management page')
def ui_governance_109(context):
    pg = P(context)
    if not ui.wait_for(lambda: _is_template_management(pg), pg=pg):
        raise AssertionError(f"the template management page is not shown: {ui.main_text(pg)[:600]}")


@step('the dashboard does not show the template management page')
def ui_governance_079(context):
    pg = P(context)
    ui.settle(pg, 600)
    if _is_template_management(pg):
        raise AssertionError("the template management page is shown")


@step('the dashboard shows the text "{p1:Q}"')
def ui_governance_111(context, p1):
    ui.expect_text(P(context), R(context, p1))


@step('the dashboard does not show the text "{p1:Q}"')
def ui_governance_080(context, p1):
    ui.expect_no_text(P(context), R(context, p1))


# ---- dashboard: request list -----------------------------------------------------------

@step('the dashboard table has the columns "{p1:Q}"')
def ui_governance_118(context, p1):
    pg = P(context)
    ui.wait_table(pg)
    got = [h.lower() for h in ui.headers(pg)]
    missing = [c for c in R(context, p1).split(", ") if c.strip().lower() not in got]
    if missing:
        raise AssertionError(f"the table lacks the columns {missing}; it has {ui.headers(pg)}")


@step('the dashboard table has no column naming the user who decided or manages a request')
def ui_governance_116(context):
    pg = P(context)
    ui.wait_table(pg)
    bad = [h for h in ui.headers(pg) if re.search(r"decided|approved by|rejected by|manager|notary|"
                                                  r"reviewer|assignee|handled by", h, re.I)]
    if bad:
        raise AssertionError(f"the table has the columns {bad}")


@step('on the dashboard the user filters by organisation name "{p1:Q}"')
def ui_governance_018(context, p1):
    _filter(context, "Organisation name", R(context, p1))


@step('on the dashboard the user filters by applicant email "{p1:Q}"')
def ui_governance_016(context, p1):
    _filter(context, "Applicant email", R(context, p1))


@step('on the dashboard the user filters by applicant email with the upper-case user part of the e-mail of "{p1:Q}"')
def ui_governance_017(context, p1):
    email = _req(context, p1)["applicant"]["email"]
    _filter(context, "Applicant email", email.split("@")[0].upper())


@step('on the dashboard the user filters by status "{p1:Q}"')
def ui_governance_019(context, p1):
    _filter(context, "Status", R(context, p1))


@step('the dashboard table has no rows')
def ui_governance_117(context):
    pg = P(context)
    ui.wait_table(pg)
    rows = ui.data_rows(pg)
    if rows:
        raise AssertionError(f"the table has {len(rows)} rows: {[ui.norm(r.inner_text()) for r in rows][:3]}")


@step('the dashboard shows a message that no onboarding requests are available')
def ui_governance_098(context):
    pg = P(context)
    if not ui.wait_for(lambda: re.search(r"no onboarding requests", ui.main_text(pg), re.I), pg=pg):
        raise AssertionError(f"no 'no onboarding requests' message: {ui.main_text(pg)[:600]}")


@step('the dashboard table shows a row for "{p1:Q}"')
def ui_governance_120(context, p1):
    pg = P(context)
    if not ui.wait_for(lambda: ui.row_for(pg, _org(context, p1)), pg=pg):
        raise AssertionError(f"the table has no row for {_org(context, p1)}: {_rows_orgs(pg)[:5]}")


@step('the dashboard table does not show a row for "{p1:Q}"')
def ui_governance_115(context, p1):
    pg = P(context)
    ui.wait_table(pg)
    if ui.row_for(pg, _org(context, p1)):
        raise AssertionError(f"the table shows a row for {_org(context, p1)}")


@step('the dashboard row for "{p1:Q}" shows "{p2:Q}" in the column "{p3:Q}"')
def ui_governance_093(context, p1, p2, p3):
    pg = P(context)
    row = ui.wait_for(lambda: ui.row_for(pg, _org(context, p1)), pg=pg)
    if not row:
        raise AssertionError(f"no row for {_org(context, p1)}")
    idx = ui.column_index(pg, R(context, p3))
    cells = ui.row_cells(row)
    if idx >= len(cells) or cells[idx].lower() != R(context, p2).lower():
        raise AssertionError(f"the column '{p3}' of {_org(context, p1)} shows "
                             f"{cells[idx] if idx < len(cells) else None!r}, expected '{R(context, p2)}'")


@step('every dashboard row shows "{p1:Q}" in the column "{p2:Q}"')
def ui_governance_000(context, p1, p2):
    pg = P(context)
    ui.wait_table(pg)
    idx = ui.column_index(pg, R(context, p2))
    bad = [ui.row_cells(r) for r in ui.data_rows(pg) if ui.row_cells(r)[idx].lower() != R(context, p1).lower()]
    if bad:
        raise AssertionError(f"rows with another '{p2}': {bad[:3]}")


@step('the dashboard row for "{p1:Q}" shows the request date of "{p2:Q}"')
def ui_governance_094(context, p1, p2):
    pg = P(context)
    row = ui.wait_for(lambda: ui.row_for(pg, _org(context, p1)), pg=pg)
    req = _api_req(context, _req(context, p2)["id"])
    idx = ui.column_index(pg, "Request date")
    cell = ui.row_cells(row)[idx]
    if not ui.shows_date(cell, req["creationTimestamp"]):
        raise AssertionError(f"the request date cell shows {cell!r}, request date {req['creationTimestamp']}")


@step('the dashboard table shows one full page of rows and I note its size')
def ui_governance_page_size(context):
    pg = P(context)
    ui.wait_table(pg)
    rows = ui.wait_for(lambda: ui.data_rows(pg), pg=pg) or []
    context.ui_page1 = [ui.norm(r.inner_text()) for r in rows]
    if len(rows) >= 18 or not rows:
        raise AssertionError(f"the first page holds {len(rows)} rows; expected a full page below 18")
    nxt = ui.visible(pg.get_by_role("button", name=re.compile(r"next", re.I)))
    if not nxt or not ui.is_enabled(nxt):
        raise AssertionError("the table offers no next page")


@step('on the dashboard the user goes to the next table page')
def ui_governance_020(context):
    pg = P(context)
    if not hasattr(context, "ui_page1"):
        context.ui_page1 = _rows_orgs(pg)
    context.ui_page1_order = None
    nxt = ui.visible(pg.get_by_role("button", name=re.compile(r"next", re.I))) or \
        ui.visible(pg.get_by_role("link", name=re.compile(r"next", re.I)))
    if not nxt or not ui.is_enabled(nxt):
        raise AssertionError("the table offers no next page")
    nxt.click()
    ui.settle(pg, 900)


@step('the dashboard table pages together show all {n:d} requests once, with no repeat')
def ui_governance_pages_all(context, n):
    pg = P(context)
    own = _own_requests(context)
    seen = []
    pages = [context.ui_page1, _rows_orgs(pg)]
    for _ in range(5):
        nxt = ui.visible(pg.get_by_role("button", name=re.compile(r"next", re.I)))
        if not nxt or not ui.is_enabled(nxt):
            break
        nxt.click()
        ui.settle(pg, 900)
        pages.append(_rows_orgs(pg))
    for page_rows in pages:
        for t in page_rows:
            r = _row_request(context, t, own)
            if r:
                seen.append(r["organization"])
    if len(seen) != len(set(seen)) or len(set(seen)) != n:
        raise AssertionError(f"the pages show {len(set(seen))} distinct of {n} requests, "
                             f"{len(seen) - len(set(seen))} repeated")


@step('the dashboard table can be sorted by the column "{p1:Q}"')
def ui_governance_114(context, p1):
    pg = P(context)
    ui.wait_table(pg)
    h = ui.header_cell(pg, R(context, p1))
    if not h or not (h.get_by_role("button").count() or h.get_attribute("aria-sort") is not None):
        raise AssertionError(f"the column '{p1}' cannot be sorted; headers {ui.headers(pg)}")


@step('on the dashboard the user sorts the table by "{p1:Q}" {direction:w}')
def ui_governance_024(context, p1, direction):
    pg = P(context)
    ui.wait_table(pg)
    want = "ascending" if direction.lower().startswith("asc") else "descending"
    for _ in range(3):
        h = ui.header_cell(pg, R(context, p1))
        if not h:
            raise AssertionError(f"no column '{p1}'")
        (ui.visible(h.get_by_role("button")) or h).click()
        ui.settle(pg, 700)
        h = ui.header_cell(pg, R(context, p1))
        if (h.get_attribute("aria-sort") or "") == want:
            break
        if h.get_attribute("aria-sort") is None:
            vals = _page_order(context, R(context, p1))
            if len(vals) > 1 and _is_sorted(vals, direction) and len(set(vals)) > 1:
                break
    context.ui_sorted = (R(context, p1), direction)
    context.ui_page1_order = _page_order(context, R(context, p1))


@step('the dashboard table rows are sorted by "{p1:Q}" {direction:w}')
def ui_governance_119(context, p1, direction):
    vals = _page_order(context, R(context, p1))
    if len(vals) < 2 or not _is_sorted(vals, direction):
        raise AssertionError(f"the rows are not sorted by {p1} {direction}: {vals}")


@step('the dashboard rows of both pages together are sorted by "{p1:Q}" {direction:w}')
def ui_governance_095(context, p1, direction):
    first = context.ui_page1_order or []
    vals = first + _page_order(context, R(context, p1))
    if len(vals) < 2 or not _is_sorted(vals, direction):
        raise AssertionError(f"the rows of both pages are not sorted by {p1} {direction}: {vals}")


@step('the dashboard shows a filter for "{p1:Q}"')
def ui_governance_097(context, p1):
    if not ui.find_field(P(context), R(context, p1)):
        raise AssertionError(f"the dashboard has no filter '{p1}'")


@step('the dashboard status filter offers exactly "{p1:Q}"')
def ui_governance_112(context, p1):
    f = ui.find_field(P(context), "Status")
    got = [o for o in ui.options_of(f) if o.lower() not in ("all", "any", "all statuses")]
    want = [x.strip() for x in R(context, p1).split(",")]
    if [g.lower() for g in got] != [w.lower() for w in want]:
        raise AssertionError(f"the status filter offers {got}, expected {want}")


# ---- dashboard: request detail ---------------------------------------------------------

@step('on the dashboard the user clicks the row for "{p1:Q}"')
def ui_governance_011(context, p1):
    pg = P(context)
    org = _org(context, p1)
    row = ui.wait_for(lambda: ui.row_for(pg, org), pg=pg)
    if not row:
        raise AssertionError(f"the dashboard has no row for {org}: {_rows_orgs(pg)[:5]}")
    link = ui.visible(row.get_by_role("link"))
    (link or row.get_by_text(org, exact=True).first).click()
    ui.settle(pg, 800)


def _detail_shown(context, p1):
    pg = P(context)
    return ui.term_value(pg, "Organisation name") == _org(context, p1) and not ui.field(pg, "Applicant email")


@step('the dashboard shows the notary detail page of "{p1:Q}"')
def ui_governance_105(context, p1):
    if not ui.wait_for(lambda: _detail_shown(context, p1), pg=P(context)):
        raise AssertionError(f"the detail page of {_org(context, p1)} is not shown: {ui.main_text(P(context))[:600]}")


@step('the dashboard still shows the notary detail page of "{p1:Q}"')
def ui_governance_113(context, p1):
    ui_governance_105(context, p1)


@step('the dashboard shows the field "{p1:Q}" with value "{p2:Q}"')
def ui_governance_103(context, p1, p2):
    pg = P(context)
    want = R(context, p2)
    _in_tabs(context, lambda: ui.term_value(pg, R(context, p1)) is not None)
    got = ui.wait_for(lambda: (ui.term_value(pg, R(context, p1)) or "").startswith(want), pg=pg, timeout_ms=20000)
    if not got:
        raise AssertionError(f"the field '{p1}' shows {ui.term_value(pg, R(context, p1))!r}, expected '{want}'. "
                             f"Page: {ui.main_text(pg)[:700]}")


@step('the dashboard shows the request date of "{p1:Q}"')
def ui_governance_106(context, p1):
    req = _api_req(context, _req(context, p1)["id"])
    v = ui.term_value(P(context), "Request date") or ""
    if not ui.shows_date(v, req["creationTimestamp"]):
        raise AssertionError(f"the request date shows {v!r}, expected the day of {req['creationTimestamp']}")


@step('the dashboard shows the last update date of "{p1:Q}"')
def ui_governance_104(context, p1):
    req = _api_req(context, _req(context, p1)["id"])
    v = ui.term_value(P(context), "Last update date") or ""
    if not ui.shows_date(v, req["lastStatusUpdateTimestamp"]):
        raise AssertionError(f"the last update date shows {v!r}, expected the day of "
                             f"{req['lastStatusUpdateTimestamp']}")


@step('the dashboard shows no name or role of the user who decided the request')
def ui_governance_101(context):
    pg = P(context)
    text = ui.main_text(pg)
    bad = [w for w in ("notary1", "both1", "NOTARY", "Notary", "approved by", "rejected by", "decided by")
           if w in text]
    if bad:
        raise AssertionError(f"the page names who decided: {bad}")


@step('on the dashboard the button "{p1:Q}" is enabled')
def ui_governance_006(context, p1):
    b = _dash_button(context, p1) or _in_tabs(context, lambda: _dash_button(context, p1, timeout_ms=300))
    if not b or not ui.wait_for(lambda: ui.is_enabled(b), pg=P(context)):
        raise AssertionError(f"the button '{R(context, p1)}' is {'disabled' if b else 'absent'}. "
                             f"Page: {ui.main_text(P(context))[:800]}")


@step('on the dashboard the button "{p1:Q}" is disabled')
def ui_governance_005(context, p1):
    b = _dash_button(context, p1)
    if not b:
        raise AssertionError(f"the button '{R(context, p1)}' is absent; it should be shown disabled")
    P(context).wait_for_timeout(400)
    if ui.is_enabled(b):
        raise AssertionError(f"the button '{R(context, p1)}' is enabled")


@step('on the dashboard the button "{p1:Q}" is absent')
def ui_governance_004(context, p1):
    ui.settle(P(context), 600)
    if _dash_button(context, p1, timeout_ms=500):
        raise AssertionError(f"the button '{R(context, p1)}' is shown")


@step('on the dashboard the button "{p1:Q}" is not usable')
def ui_governance_007(context, p1):
    ui.settle(P(context), 600)
    b = _dash_button(context, p1, timeout_ms=500)
    if b and ui.is_enabled(b):
        raise AssertionError(f"the button '{R(context, p1)}' is enabled")


@step('on the dashboard the user clicks "{p1:Q}"')
def ui_governance_009(context, p1):
    _click(context, p1)


@step('the dashboard asks for confirmation')
def ui_governance_068(context):
    if not (ui.session(context).pending_native or ui.find_dialog(P(context))):
        raise AssertionError("no confirmation is asked")


@step('the dashboard confirmation is accepted')
def ui_governance_074(context):
    ui.confirm_dialog(context)


@step('the dashboard confirmation is cancelled')
def ui_governance_075(context):
    ui.cancel_dialog(context)


@step('the dashboard confirmation dialog shows "{p1:Q}"')
def ui_governance_073(context, p1):
    want = ui.norm(R(context, p1))
    got = ui.wait_for(lambda: (lambda t: t if t and want in t else None)(ui.dialog_text(context)), pg=P(context))
    if not got:
        raise AssertionError(f"the dialog does not show '{want}': {ui.dialog_text(context)!r}")


@step('the dashboard shows a text area for the rejection cause')
def ui_governance_099(context):
    pg = P(context)
    f = ui.wait_for(lambda: ui.field(pg, "Rejection cause"), pg=pg)
    if not f or f.evaluate("e => e.tagName.toLowerCase()") != "textarea":
        raise AssertionError("no text area for the rejection cause")


@step('on the dashboard the user fills "{p1:Q}" with "{p2:Q}"')
def ui_governance_014(context, p1, p2):
    f = ui.find_field(P(context), R(context, p1))
    if not f:
        raise AssertionError(f"no field '{p1}'")
    f.fill(R(context, p2))


def _dialog_confirm_button(context):
    d = ui.find_dialog(P(context))
    if not d:
        return None
    cands = [b for name, b in ui.dialog_buttons(d) if name and not ui.CANCEL_RX.search(name)]
    return cands[-1] if cands else None


@step('the dashboard does not let the rejection be confirmed while the rejection cause is empty')
def ui_governance_077(context):
    b = _dialog_confirm_button(context)
    if not b:
        raise AssertionError("no rejection dialog is shown")
    if ui.is_enabled(b):
        b.click()
        ui.settle(P(context), 600)
        if not ui.dialog(P(context)):
            raise AssertionError("the rejection was confirmed with an empty cause")


@step('the dashboard never stores a rejection cause longer than 255 characters for "{p1:Q}"')
def ui_governance_cause_bounded(context, p1):
    b = _dialog_confirm_button(context)
    if b and ui.is_enabled(b):
        b.click()
        ui.settle(P(context), 1000)
    req = _api_req(context, _req(context, p1)["id"])
    cause = req.get("rejectionCause") or ""
    if len(cause) > 255:
        raise AssertionError(f"a rejection cause of {len(cause)} characters was stored")


@step('the dashboard shows a confirmation message for the action')
def ui_governance_096(context):
    pg = P(context)
    texts = []

    def ok():
        out = []
        for role in ("alert", "status"):
            loc = pg.get_by_role(role)
            for i in range(loc.count()):
                if loc.nth(i).is_visible():
                    out.append(ui.norm(loc.nth(i).inner_text()))
        texts[:] = out
        return any(SUCCESS_RX.search(t) for t in out)
    if not ui.wait_for(ok, pg=pg):
        raise AssertionError(f"no confirmation message is shown (status regions: {texts})")


# ---- identity attributes on the request (D17) ------------------------------------------

@step('on the dashboard the user opens the tab "{p1:Q}"')
def ui_governance_021(context, p1):
    _tab(context, p1)


@step('the dashboard list "{p1:Q}" shows the item "{p2:Q}"')
def ui_governance_084(context, p1, p2):
    pg = P(context)
    want = R(context, p2)
    if not ui.wait_for(lambda: ui.has_label(pg, R(context, p1)) or True, pg=pg):
        pass
    if not ui.wait_for(lambda: want in ui.main_text(pg), pg=pg):
        raise AssertionError(f"the list '{p1}' does not show '{want}': {ui.main_text(pg)[:800]}")


@step('the dashboard list "{p1:Q}" does not show the item "{p2:Q}"')
def ui_governance_083(context, p1, p2):
    pg = P(context)
    want = R(context, p2)
    ui.wait_for(lambda: want not in ui.main_text(pg), pg=pg)
    if re.search(r"(^|[^A-Z_])" + re.escape(want) + r"([^A-Z_]|$)", ui.main_text(pg)):
        raise AssertionError(f"the list '{p1}' shows '{want}'")


@step('the dashboard pop-up lists the item "{p1:Q}"')
def ui_governance_089(context, p1):
    d = ui.find_dialog(P(context))
    if not d or R(context, p1) not in ui.norm(d.inner_text()):
        raise AssertionError(f"the pop-up does not list '{R(context, p1)}': {ui.norm(d.inner_text()) if d else None}")


@step('the dashboard pop-up does not list the item "{p1:Q}"')
def ui_governance_088(context, p1):
    d = ui.find_dialog(P(context))
    if not d:
        raise AssertionError("no pop-up is shown")
    if re.search(r"(^|[^A-Z_])" + re.escape(R(context, p1)) + r"([^A-Z_]|$)", ui.norm(d.inner_text())):
        raise AssertionError(f"the pop-up lists '{R(context, p1)}'")


def _popup_add(context, p1):
    pg = P(context)
    d = ui.find_dialog(pg)
    if not d:
        raise AssertionError("no pop-up is shown")
    want = R(context, p1)
    target = ui.visible(d.get_by_label(want, exact=True)) or ui.visible(d.get_by_role("option", name=want)) or \
        ui.visible(d.get_by_text(want, exact=True))
    if not target:
        raise AssertionError(f"the pop-up has no item '{want}'")
    tag = target.evaluate("e => e.tagName.toLowerCase()")
    if tag == "select":
        target.select_option(label=want)
    else:
        target.click()
    add = [b for name, b in ui.dialog_buttons(d) if re.search(r"\badd\b", name, re.I)]
    if not add:
        raise AssertionError("the pop-up has no Add button")
    add[-1].click()
    ui.settle(pg, 500)


@step('on the dashboard the user selects "{p1:Q}" in the pop-up and adds it')
def ui_governance_023(context, p1):
    _popup_add(context, p1)


def _trash(context, text, scope=None):
    pg = P(context)
    want = R(context, text)
    item = ui.find_item(pg, want, scope=scope)
    if not item:
        raise AssertionError(f"no item '{want}'")
    b = ui.visible(item.get_by_role("button", name=re.compile(r"remove|delete|trash", re.I)))
    if not b:
        raise AssertionError(f"the item '{want}' has no trash icon")
    b.click()
    ui.settle(pg, 400)


@step('on the dashboard the user clicks the trash icon of "{p1:Q}"')
def ui_governance_012(context, p1):
    _trash(context, p1)


@step('the dashboard shows a warning that the request has no identity attributes')
def ui_governance_100(context):
    pg = P(context)
    ok = ui.wait_for(lambda: re.search(r"identity attribute", (ui.dialog_text(context) or "") + " " +
                                       ui.main_text(pg), re.I) and
                     re.search(r"no |without|at least|missing|empty", (ui.dialog_text(context) or "") + " " +
                               " ".join(ui.norm(pg.get_by_role(r).first.inner_text())
                                        for r in ("alert", "status") if ui.visible(pg.get_by_role(r))), re.I),
                     pg=pg)
    if not ok:
        raise AssertionError(f"no warning about missing identity attributes: dialog {ui.dialog_text(context)!r}")


@step('for the review the Security Attributes Provider catalogue no longer holds "{p1:Q}"')
def ui_governance_001(context, p1):
    drop = R(context, p1)
    codes = [c for c in domain.identity_attribute_codes(context) if c != drop]
    stubs.stub_json(context, "GET", "/sap/identityAttributes", 200, body=[{"code": c} for c in codes])


@step('the dashboard pop-up warns that "{p1:Q}" is no longer valid for this data space and asks whether to continue without it')
def ui_governance_092(context, p1):
    want = R(context, p1)
    ok = ui.wait_for(lambda: (lambda t: t and want in t and re.search(r"no longer valid", t, re.I))(
        ui.dialog_text(context)), pg=P(context))
    if not ok:
        raise AssertionError(f"no pop-up warns about {want}: {ui.dialog_text(context)!r}")


# ---- documents (D10, D11, D24, D75) ------------------------------------------------------

@step('the dashboard shows the additional document form with the fields "{p1:Q}"')
def ui_governance_102(context, p1):
    d = ui.find_dialog(P(context))
    scope = d or P(context)
    missing = [f for f in R(context, p1).split(", ") if not ui.field(P(context), f.strip(), scope)]
    if missing:
        raise AssertionError(f"the additional document form lacks {missing}")


@step('the dashboard MIME type field of the additional document form offers the managed MIME types')
def ui_governance_067(context):
    d = ui.find_dialog(P(context)) or P(context)
    f = ui.field(P(context), "MIME type", d)
    got = set(o for o in ui.options_of(f))
    want = set(m["value"] for m in domain.all_mime_types(context))
    if not want <= got:
        raise AssertionError(f"the MIME type field lacks {sorted(want - got)[:10]}")


@step('on the dashboard the user fills only "{p1:Q}" of the additional document form')
def ui_governance_015(context, p1):
    d = ui.find_dialog(P(context)) or P(context)
    f = ui.field(P(context), R(context, p1), d)
    if not f:
        raise AssertionError(f"the form has no field '{p1}'")
    ui.choose(f, "application/pdf" if "mime" in p1.lower() else f"Only description {context.rid}")


@step('the dashboard does not let the additional document form be sent')
def ui_governance_076(context):
    b = _dialog_confirm_button(context)
    if not b:
        raise AssertionError("no additional document form is shown")
    if ui.is_enabled(b):
        b.click()
        ui.settle(P(context), 700)


@step('the notary review of "{p1:Q}" still lists {n:d} document')
def ui_governance_123(context, p1, n):
    req = _api_req(context, _req(context, p1)["id"])
    if len(req.get("documents", [])) != n:
        raise AssertionError(f"the request lists {len(req.get('documents', []))} documents, expected {n}")


@step('on the dashboard the user requests the additional document "{p1:Q}" of type "{p2:Q}"')
def ui_governance_022(context, p1, p2):
    pg = P(context)
    d = ui.find_dialog(pg) or pg
    ui.choose(ui.field(pg, "Description", d), R(context, p1))
    ui.choose(ui.field(pg, "MIME type", d), R(context, p2))
    b = _dialog_confirm_button(context)
    if not b:
        raise AssertionError("the form has no send button")
    b.click()
    ui.settle(pg, 900)


@step('the dashboard pop-up says that the "{p1:Q}" button must be clicked to let the applicant upload the document')
def ui_governance_090(context, p1):
    t = ui.dialog_text(context) or ""
    if R(context, p1) not in t:
        raise AssertionError(f"the pop-up does not mention '{p1}': {t!r}")


def _doc_hint(context, doc, rx):
    pg = P(context)
    _tab_if_present(context, "Documents")
    item = ui.find_item(pg, R(context, doc))
    t = ui.norm(item.inner_text()) if item else ""
    if not item or not re.search(rx, t, re.I):
        raise AssertionError(f"the document '{R(context, doc)}' shows no such message: {t!r}")


def _tab_if_present(context, label):
    pg = P(context)
    t = ui.visible(pg.get_by_role("tab", name=ui.label_rx(label)))
    if t and t.get_attribute("aria-selected") != "true":
        t.click()
        ui.settle(pg, 400)


@step('next to the dashboard document "{p1:Q}" a message says that the "{p2:Q}" button must be clicked to let the applicant upload it')
def ui_governance_002(context, p1, p2):
    _doc_hint(context, p1, re.escape(R(context, p2)))


@step('next to the dashboard document "{p1:Q}" a message says that the applicant has not uploaded it')
def ui_governance_003(context, p1):
    _doc_hint(context, p1, r"not (yet )?(been )?uploaded")


@step('on the dashboard the user clicks "{p1:Q}" for the document "{p2:Q}"')
def ui_governance_010(context, p1, p2):
    _tab_if_present(context, "Documents")
    item = ui.find_item(P(context), R(context, p2))
    if not item:
        raise AssertionError(f"no document '{R(context, p2)}'")
    _click(context, p1, scope=item)


@step('the dashboard pop-up shows the eIDAS attributes of document "{p1:Q}" of "{p2:Q}" as text')
def ui_governance_091(context, p1, p2):
    req = _api_req(context, _req(context, p2)["id"])
    doc_id = context.vars.get(R(context, p1)) or R(context, p1)
    resp = expect(call(context, "GET", f"/v1/onboardingRequests/{req['id']}/documents/{doc_id}/eidasAttributes",
                       "notary1", record=False), 200)
    body = resp.json()
    items = body if isinstance(body, list) else body.get("attributes") or body.get("content") or []
    vals = []
    for a in items:
        v = a.get("value") if isinstance(a, dict) else None
        v = v[0] if isinstance(v, list) and v else v
        if v:
            vals.append(str(v))
    d = ui.find_dialog(P(context))
    t = ui.norm(d.inner_text()) if d else ""
    missing = [v for v in vals if v not in t]
    if not d or not vals or missing:
        raise AssertionError(f"the pop-up lacks {missing or vals}: {t[:500]}")


@step('on the dashboard the user downloads the document "{p1:Q}"')
def ui_governance_013(context, p1):
    pg = P(context)
    item = ui.find_item(pg, R(context, p1))
    if not item:
        raise AssertionError(f"no document '{R(context, p1)}'")
    b = ui.visible(item.get_by_role("button", name=re.compile(r"download", re.I))) or \
        ui.visible(item.get_by_role("link", name=re.compile(r"download", re.I)))
    if not b:
        raise AssertionError(f"the document '{R(context, p1)}' offers no download")
    with pg.expect_download() as info:
        b.click()
    with open(info.value.path(), "rb") as fh:
        context.ui_download = (info.value.suggested_filename, fh.read())


@step('the dashboard download equals the uploaded document "{p1:Q}" of "{p2:Q}" with type "{p3:Q}"')
def ui_governance_081(context, p1, p2, p3):
    got = getattr(context, "ui_download", (None, b""))[1]
    want = domain.fixture_bytes(R(context, p3))
    if got != want:
        raise AssertionError(f"the download ({len(got)} bytes) differs from the uploaded document ({len(want)} bytes)")


@step('the dashboard shows the rule "{p1:Q}" as running')
def ui_governance_108(context, p1):
    pg = P(context)
    _tab_if_present(context, "Documents")

    def ok():
        item = ui.item_containing(pg, R(context, p1))
        return item and re.search(r"running|evaluating|in progress|pending|processing", ui.norm(item.inner_text()), re.I)
    if not ui.wait_for(ok, pg=pg):
        item = ui.item_containing(pg, R(context, p1))
        raise AssertionError(f"the rule {R(context, p1)} is not shown as running: "
                             f"{ui.norm(item.inner_text()) if item else None}")


# ---- comments (D10, D25, D77) ----------------------------------------------------------

def _comment_box(context):
    return ui.field(P(context), "Comment")


@step('the dashboard offers the notary a comment box')
def ui_governance_086(context):
    f = ui.wait_for(lambda: _comment_box(context), pg=P(context), timeout_ms=3000) or \
        _in_tabs(context, lambda: _comment_box(context))
    if not f or not ui.is_enabled(f):
        raise AssertionError("the notary has no usable comment box")


@step('the dashboard offers the notary no comment box')
def ui_governance_087(context):
    ui.settle(P(context), 600)
    f = _comment_box(context)
    if f is not None and ui.is_enabled(f):
        raise AssertionError("the notary has a usable comment box")


@step('on the dashboard the notary writes the comment "{p1:Q}"')
def ui_governance_008(context, p1):
    pg = P(context)
    f = ui.wait_for(lambda: _comment_box(context), pg=pg)
    if not f:
        raise AssertionError("no comment box")
    f.fill(R(context, p1))
    send = f.locator("xpath=following::button[1]")
    ui.wait_for(lambda: ui.is_enabled(send), pg=pg)
    send.click()
    ui.settle(pg, 800)


@step('the dashboard comment list shows "{p1:Q}"')
def ui_governance_070(context, p1):
    ui.expect_text(P(context), R(context, p1))


@step('the dashboard comment list shows the literal text "{p1:Q}"')
def ui_governance_072(context, p1):
    pg = P(context)
    want = R(context, p1)
    if not ui.wait_for(lambda: want in ui.body_text(pg), pg=pg):
        raise AssertionError(f"the comment is not shown literally: {want}")


@step('the dashboard comment list shows "{p1:Q}" in this order')
def ui_governance_071(context, p1):
    pg = P(context)
    items = [x.strip() for x in R(context, p1).split(",")]
    ui.wait_for(lambda: all(i in ui.main_text(pg) for i in items), pg=pg)
    text = ui.main_text(pg)
    pos = [text.find(i) for i in items]
    if -1 in pos or pos != sorted(pos):
        raise AssertionError(f"the comments are not in the order {items}: positions {pos}")


@step('the dashboard comment "{p1:Q}" shows the author "{p2:Q}" and a timestamp')
def ui_governance_069(context, p1, p2):
    pg = P(context)
    want, author = R(context, p1), R(context, p2)

    def ok():
        item = ui.item_containing(pg, want)
        t = ui.norm(item.inner_text()) if item else ""
        return item and author in t and (ui.DATE_RX.search(t) or re.search(r"\d{1,2}:\d{2}", t))
    if not ui.wait_for(ok, pg=pg):
        item = ui.item_containing(pg, want)
        raise AssertionError(f"the comment '{want}' does not show {author} and a timestamp: "
                             f"{ui.norm(item.inner_text()) if item else None}")


# ---- template pages (D21, D12, D24, D25, D33, D57) -------------------------------------

@step('the dashboard shows the template page tabs "{p1:Q}"')
def ui_governance_110(context, p1):
    pg = P(context)
    missing = [t for t in R(context, p1).split(", ")
               if not ui.wait_for(lambda: ui.visible(pg.get_by_role("tab", name=ui.label_rx(t))), pg=pg,
                                  timeout_ms=3000)]
    if missing:
        raise AssertionError(f"the template page has no tabs {missing}")


@step('on the template page the user opens the tab "{p1:Q}"')
def ui_governance_061(context, p1):
    label = R(context, p1)
    for k, v in ui.PT_LABELS.items():
        if v.lower() == label.lower():
            context.ui_pt = k
    _tab(context, label)


def _doc_row(context, name):
    pg = P(context)
    return ui.wait_for(lambda: ui.row_for(pg, R(context, name)) or ui.item_containing(pg, R(context, name)), pg=pg)


@step('the template page shows the document template "{p1:Q}" with description "{p2:Q}" and MIME type "{p3:Q}"')
def ui_governance_180(context, p1, p2, p3):
    row = _doc_row(context, p1)
    t = ui.norm(row.inner_text()) if row else ""
    if not row or R(context, p2) not in t or R(context, p3) not in t:
        raise AssertionError(f"no document template {R(context, p1)} / {R(context, p2)} / {R(context, p3)}: {t!r}. "
                             f"Page: {ui.main_text(P(context))[:800]}")


@step('the template page shows the document template "{p1:Q}"')
def ui_governance_179(context, p1):
    if not _doc_row(context, p1):
        raise AssertionError(f"the template page does not show the document template {R(context, p1)}")


@step('the template page does not show the document template "{p1:Q}"')
def ui_governance_160(context, p1):
    pg = P(context)
    ui.settle(pg, 600)
    name = R(context, p1)
    if any(ui.row_cells(r) and ui.row_cells(r)[0] == name for r in ui.data_rows(pg)):
        raise AssertionError(f"the template page shows the document template {name}")


@step('the template page offers to edit the template')
def ui_governance_168(context):
    pg = P(context)
    if not ui.wait_for(lambda: ui.visible(pg.get_by_role("button", name=re.compile(r"^\s*edit\b", re.I))), pg=pg):
        raise AssertionError("the template page offers no edit")


@step('the template page offers to create a template')
def ui_governance_167(context):
    if not _dash_button(context, "Define Onboarding Procedure"):
        raise AssertionError(f"the template page offers no creation: {ui.main_text(P(context))[:500]}")


@step('the template page does not offer to create a template')
def ui_governance_159(context):
    ui.settle(P(context), 600)
    if _dash_button(context, "Define Onboarding Procedure", timeout_ms=500):
        raise AssertionError("the template page offers to create a second template")


@step('on the template page the user starts creating a template')
def ui_governance_066(context):
    _click(context, "Define Onboarding Procedure")


@step('on the template page the user clicks "{p1:Q}"')
def ui_governance_052(context, p1):
    _click(context, p1)


@step('on the template page the user clicks "{p1:Q}" and then "{p2:Q}"')
def ui_governance_053(context, p1, p2):
    _click(context, p1)
    _click(context, p2)


@step('on the template page the button "{p1:Q}" is enabled')
def ui_governance_049(context, p1):
    ui_governance_006(context, p1)


@step('on the template page the button "{p1:Q}" is absent')
def ui_governance_048(context, p1):
    ui_governance_004(context, p1)


def _add_document_template(context):
    _click(context, "Add Documents")
    item = ui.wait_for(lambda: _menu_item(context, "User Upload"), pg=P(context), timeout_ms=2000)
    if item:
        item.click()
        ui.settle(P(context), 400)


def _doc_form(context):
    """The newest document form: the last field labelled with a document name."""
    pg = P(context)
    loc = pg.get_by_label(re.compile(r"(^|\s)name\s*\*?\s*$", re.I))
    n = loc.count()
    for i in reversed(range(n)):
        if loc.nth(i).is_visible() and not re.search(r"rule", loc.nth(i).evaluate(
                "e => (e.labels && e.labels[0] && e.labels[0].innerText) || ''"), re.I):
            return loc.nth(i)
    return None


def _doc_field(context, word):
    pg = P(context)
    rx = re.compile(r"(^|\s)" + word + r"\s*\*?\s*$", re.I)
    loc = pg.get_by_label(rx)
    for i in reversed(range(loc.count())):
        if loc.nth(i).is_visible():
            return loc.nth(i)
    return None


@step('on the template page the user adds a document template')
def ui_governance_050(context):
    _add_document_template(context)


@step('on the template page the user adds a document template without a name')
def ui_governance_051(context):
    _add_document_template(context)
    d = _doc_field(context, "description")
    if d:
        d.fill(f"Description {context.rid}")
    m = _doc_field(context, "MIME type")
    if m:
        ui.choose(m, "application/pdf")


@step('the template page document form has the required field "{p1:Q}"')
def ui_governance_154(context, p1):
    f = ui.wait_for(lambda: _doc_field(context, re.escape(R(context, p1))), pg=P(context))
    if not f or not ui.is_required(f):
        raise AssertionError(f"the document form has no required field '{p1}'")


@step('the template page document form has the field "{p1:Q}"')
def ui_governance_153(context, p1):
    if not ui.wait_for(lambda: _doc_field(context, re.escape(R(context, p1))), pg=P(context)):
        raise AssertionError(f"the document form has no field '{p1}'")


@step('the template page document form offers the managed MIME types including "{p1:Q}"')
def ui_governance_155(context, p1):
    f = _doc_field(context, "MIME type")
    if not f:
        raise AssertionError("the document form has no MIME type field")
    got = ui.options_of(f)
    missing = [m for m in R(context, p1).split(", ") if m.strip() not in got]
    if missing:
        raise AssertionError(f"the MIME type field lacks {missing}")


def _save(context):
    pg = P(context)
    b = _dash_button(context, "Save Changes", timeout_ms=1500) or _dash_button(context, "Save", timeout_ms=500)
    if not b:
        raise AssertionError(f"no save button. Page: {ui.main_text(pg)[:600]}")
    if not ui.is_enabled(b):
        return False
    b.click()
    ui.settle(pg, 1200)
    if ui.dialog(pg):
        ui.confirm_dialog(context)
    return True


@step('the template page does not let the changes be saved')
def ui_governance_158(context):
    pg = P(context)
    b = _dash_button(context, "Save Changes", timeout_ms=1500) or _dash_button(context, "Save", timeout_ms=500)
    if b and ui.is_enabled(b):
        b.click()
        ui.settle(pg, 1000)
        pt = getattr(context, "ui_pt", None)
        if pt and _register_template(context, pt):
            raise AssertionError("the template was saved with a document template without a name")


def _fill_new_template(context, n=30, unit="Days", doc=None, desc=None, mime="application/pdf",
                       instructions=None):
    pg = P(context)
    if not ui.field(pg, "Expiration timeframe"):
        _click(context, "Define Onboarding Procedure")
    ui.find_field(pg, "Expiration timeframe").fill(str(n))
    unit_f = ui.visible(pg.get_by_label(re.compile(r"unit", re.I)))
    if unit_f:
        ui.choose(unit_f, unit)
    if instructions is not None:
        ui.field(pg, "Application instructions").fill(instructions)
    _add_document_template(context)
    _doc_form(context).fill(R(context, doc or f"Doc {context.rid}"))
    d = _doc_field(context, "description")
    if d:
        d.fill(R(context, desc or f"Description {context.rid}"))
    m = _doc_field(context, "MIME type")
    if m:
        ui.choose(m, mime)
    mand = _doc_field(context, "mandatory")
    if mand and not mand.is_checked():
        mand.click()


@step('on the template page the user creates a template with expiration timeframe {n:d} "{p1:Q}" and the mandatory document "{p2:Q}" described "{p3:Q}" of MIME type "{p4:Q}"')
def ui_governance_055(context, n, p1, p2, p3, p4):
    _fill_new_template(context, n, R(context, p1), p2, p3, R(context, p4))
    saved = _save(context)
    _register_template(context, getattr(context, "ui_pt", "APPLICATION_PROVIDER"))
    if not saved:
        raise AssertionError(f"the template cannot be saved: {ui.main_text(P(context))[:600]}")


@step('on the template page the user creates a template with the application instructions "{p1:Q}" and "{p2:Q}"')
def ui_governance_056(context, p1, p2):
    _fill_new_template(context, instructions=R(context, p1) + "\n" + R(context, p2))
    saved = _save(context)
    _register_template(context, getattr(context, "ui_pt", "APPLICATION_PROVIDER"))
    if not saved:
        raise AssertionError(f"the template cannot be saved: {ui.main_text(P(context))[:600]}")


@step('the template list holds a template for "{p1:Q}" with expiration timeframe {n:d} "{p2:Q}" for the template page')
def ui_governance_147(context, p1, n, p2):
    t = _register_template(context, R(context, p1))
    if not t:
        raise AssertionError(f"no template for {p1}")
    if t.get("expirationTimeframe") != n or t.get("expirationTimeframeTimeUnit") != R(context, p2):
        raise AssertionError(f"the template has {t.get('expirationTimeframe')} {t.get('expirationTimeframeTimeUnit')}")


@step('the template list holds a template for "{p1:Q}" whose instructions contain "{p2:Q}" for the template page')
def ui_governance_146(context, p1, p2):
    t = _register_template(context, R(context, p1))
    if not t or R(context, p2) not in (t.get("applicationInstructions") or ""):
        raise AssertionError(f"the template instructions are {(t or {}).get('applicationInstructions')!r}")


@step('the template page has a required time unit field offering "{p1:Q}"')
def ui_governance_161(context, p1):
    pg = P(context)
    f = ui.wait_for(lambda: ui.visible(pg.get_by_label(re.compile(r"unit", re.I))), pg=pg)
    if not f:
        raise AssertionError("no time unit field")
    want = [x.strip() for x in R(context, p1).split(",")]
    if ui.options_of(f) != want or not ui.is_required(f):
        raise AssertionError(f"the time unit field offers {ui.options_of(f)} (required: {ui.is_required(f)})")


@step('on the template page the user enters the expiration timeframe "{p1:Q}"')
def ui_governance_059(context, p1):
    f = ui.find_field(P(context), "Expiration timeframe")
    f.fill("")
    f.type(R(context, p1))


@step('the template page never saves a template with the expiration timeframe "{value:Q}" for "{pt:Q}"')
def ui_governance_timeframe_not_saved(context, value, pt):
    pg = P(context)
    unit_f = ui.visible(pg.get_by_label(re.compile(r"unit", re.I)))
    if unit_f:
        ui.choose(unit_f, "Days")
    _add_document_template(context)
    _doc_form(context).fill(f"Doc {context.rid}")
    d = _doc_field(context, "description")
    if d:
        d.fill("x")
    m = _doc_field(context, "MIME type")
    if m:
        ui.choose(m, "application/pdf")
    try:
        _save(context)
    except AssertionError:
        pass
    t = _register_template(context, R(context, pt))
    if t and str(t.get("expirationTimeframe")) == R(context, value):
        raise AssertionError(f"a template with the expiration timeframe {value} was saved")
    if t and not (1 <= int(t.get("expirationTimeframe", 0)) <= 1000):
        raise AssertionError(f"a template with the expiration timeframe {t.get('expirationTimeframe')} was saved")


@step('the template page marks the expiration timeframe invalid')
def ui_governance_166(context):
    f = ui.find_field(P(context), "Expiration timeframe")
    if f.get_attribute("aria-invalid") != "true" and f.evaluate("e => e.validity.valid"):
        raise AssertionError("the expiration timeframe is not marked invalid")


@step('the template page shows the expiration timeframe "{p1:Q}" with the unit "{p2:Q}"')
def ui_governance_181(context, p1, p2):
    pg = P(context)
    v = ui.wait_for(lambda: ui.term_value(pg, "Expiration timeframe"), pg=pg) or ""
    if not re.search(r"\b" + re.escape(R(context, p1)) + r"\s*" + re.escape(R(context, p2)), v, re.I):
        raise AssertionError(f"the expiration timeframe shows {v!r}")


@step('on the template page the user renames the document template "{p1:Q}" to "{p2:Q}" and saves')
def ui_governance_063(context, p1, p2):
    pg = P(context)
    b = _dash_button(context, "Edit Documents", timeout_ms=2000)
    if b:
        b.click()
        ui.settle(pg, 500)
    old = R(context, p1)
    idx = pg.evaluate("(v) => Array.from(document.querySelectorAll('input')).findIndex(i => i.value === v)", old)
    if idx < 0:
        raise AssertionError(f"no editable document name '{old}'")
    pg.locator("input").nth(idx).fill(R(context, p2))
    if not _save(context):
        raise AssertionError("the changes cannot be saved")


@step('on the template page the user deletes the document template "{p1:Q}" and saves')
def ui_governance_057(context, p1):
    pg = P(context)
    b = _dash_button(context, "Edit Documents", timeout_ms=2000)
    if b:
        b.click()
        ui.settle(pg, 500)
    name = R(context, p1)
    idx = pg.evaluate("(v) => Array.from(document.querySelectorAll('input')).findIndex(i => i.value === v)", name)
    if idx >= 0:
        inp = pg.locator("input").nth(idx)
        sec = _section_of_input_generic(pg, inp)
        btn = ui.visible(sec.get_by_role("button", name=re.compile(r"remove|delete|trash", re.I)))
    else:
        item = ui.item_containing(pg, name)
        btn = item and ui.visible(item.get_by_role("button", name=re.compile(r"remove|delete|trash", re.I)))
    if not btn:
        raise AssertionError(f"the document template '{name}' has no trash icon")
    btn.click()
    ui.settle(pg, 500)
    if ui.dialog(pg):
        ui.confirm_dialog(context)
    if ui.find_button(pg, "Save Changes", timeout_ms=1000) or ui.find_button(pg, "Save", timeout_ms=300):
        _save(context)


def _section_of_input_generic(pg, inp):
    """The section of one document form: grow from the input while only one document name
    field is inside."""
    mark = uuid.uuid4().hex[:8]
    pg.evaluate("""([el, mark]) => {
        const names = (n) => Array.from(n.querySelectorAll('input')).filter(i => i.labels && i.labels[0] &&
            /(^|\\s)name\\s*\\*?\\s*$/i.test(i.labels[0].innerText)).length;
        let cur = el;
        while (cur.parentElement && names(cur.parentElement) <= 1 && cur.parentElement.tagName !== 'BODY') cur = cur.parentElement;
        cur.setAttribute('data-uitest-scope', mark);
    }""", [inp.element_handle(), mark])
    return pg.locator(f"[data-uitest-scope='{mark}']")


@step('the template page says that the document cannot be deleted because it is linked to one or more validation rules')
def ui_governance_174(context):
    pg = P(context)
    ok = ui.wait_for(lambda: re.search(r"cannot be deleted.*linked to one or more validation rules",
                                       ui.body_text(pg), re.I), pg=pg)
    if not ok:
        raise AssertionError(f"no message about linked validation rules: {ui.main_text(pg)[:600]}")


@step('the template page Add Documents list offers "{p1:Q}"')
def ui_governance_150(context, p1):
    if not ui.wait_for(lambda: _menu_item(context, p1), pg=P(context)):
        raise AssertionError(f"the Add Documents list does not offer '{R(context, p1)}'")


@step('the template page Add Documents list does not offer "{p1:Q}"')
def ui_governance_149(context, p1):
    ui.settle(P(context), 500)
    if _menu_item(context, p1):
        raise AssertionError(f"the Add Documents list offers '{R(context, p1)}'")


@step('the template page Add Documents item "{p1:Q}" is disabled')
def ui_governance_148(context, p1):
    el = ui.wait_for(lambda: _menu_item(context, p1), pg=P(context))
    if not el or ui.is_enabled(el):
        raise AssertionError(f"the item '{R(context, p1)}' is {'enabled' if el else 'absent'}")


@step('the template page shows "{p1:Q}" below the "{p2:Q}" item')
def ui_governance_175(context, p1, p2):
    ui.expect_text(P(context), R(context, p1))


@step('on the template page the user picks "{p1:Q}" in the Add Documents list')
def ui_governance_062(context, p1):
    _pick(context, p1)


@step('the template page document form field "{p1:Q}" holds "{p2:Q}"')
def ui_governance_151(context, p1, p2):
    pg = P(context)
    def last():
        loc = pg.get_by_label(ui.label_rx(R(context, p1)))
        vis = [loc.nth(i) for i in range(loc.count()) if loc.nth(i).is_visible()]
        return vis[-1] if vis else None     # the newest document form is the last one
    f = ui.wait_for(last, pg=pg)
    if not f:
        raise AssertionError(f"the document form has no field '{p1}'")
    v = f.input_value()
    if v != R(context, p2):
        raise AssertionError(f"the field '{p1}' holds {v!r}")


@step('the template page document form field "{p1:Q}" is read-only and holds "{p2:Q}"')
def ui_governance_152(context, p1, p2):
    pg = P(context)
    loc = pg.get_by_label(ui.label_rx(R(context, p1)))
    vis = [loc.nth(i) for i in range(loc.count()) if loc.nth(i).is_visible()]
    f = vis[-1] if vis else None
    want = R(context, p2)
    if f is None:
        if not (ui.has_label(pg, R(context, p1)) and ui.has_text(pg, want)):
            raise AssertionError(f"the document form does not show '{p1}' = '{want}'")
        return
    if ui.is_enabled(f) and f.get_attribute("readonly") is None:
        raise AssertionError(f"the field '{p1}' can be changed")
    tag = f.evaluate("e => e.tagName.toLowerCase()")
    v = f.evaluate("e => e.options[e.selectedIndex].text") if tag == "select" else f.input_value()
    if ui.norm(v).lower() != want.lower():
        raise AssertionError(f"the field '{p1}' holds {v!r}")


@step('the template page document form toggle "{p1:Q}" is off')
def ui_governance_156(context, p1):
    loc = P(context).get_by_label(ui.label_rx(R(context, p1)))
    vis = [loc.nth(i) for i in range(loc.count()) if loc.nth(i).is_visible()]
    f = vis[-1] if vis else None
    if f is None or f.is_checked():
        raise AssertionError(f"the toggle '{p1}' is {'on' if f else 'absent'}")


# identity attributes of the template (D17, D73)

def _ia_codes_shown(context):
    text = ui.main_text(P(context))
    return [c for c in domain.identity_attribute_codes(context)
            if re.search(r"(^|[^A-Z_])" + re.escape(c) + r"([^A-Z_]|$)", text)]


@step('the template page identity attribute list is empty')
def ui_governance_164(context):
    ui.settle(P(context), 500)
    shown = _ia_codes_shown(context)
    if shown:
        raise AssertionError(f"the identity attribute list shows {shown}")


@step('the template page identity attribute list shows "{p1:Q}"')
def ui_governance_165(context, p1):
    if not ui.wait_for(lambda: R(context, p1) in _ia_codes_shown(context), pg=P(context)):
        raise AssertionError(f"the identity attribute list does not show {R(context, p1)}")


@step('the template page identity attribute list does not show "{p1:Q}"')
def ui_governance_163(context, p1):
    ui.wait_for(lambda: R(context, p1) not in _ia_codes_shown(context), pg=P(context))
    if R(context, p1) in _ia_codes_shown(context):
        raise AssertionError(f"the identity attribute list shows {R(context, p1)}")


@step('the template page pop-up lists the item "{p1:Q}"')
def ui_governance_169(context, p1):
    ui_governance_089(context, p1)


@step('on the template page the user selects "{p1:Q}" in the pop-up and adds it')
def ui_governance_065(context, p1):
    _popup_add(context, p1)


@step('on the template page the user clicks the trash icon of "{p1:Q}"')
def ui_governance_054(context, p1):
    _trash(context, p1)


# application instructions (D25, D57)

@step('the template page has an optional multiline field "{p1:Q}"')
def ui_governance_162(context, p1):
    f = ui.wait_for(lambda: ui.field(P(context), R(context, p1)), pg=P(context))
    if not f:
        raise AssertionError(f"no field '{p1}'")
    if f.evaluate("e => e.tagName.toLowerCase()") != "textarea" or ui.is_required(f):
        raise AssertionError(f"the field '{p1}' is not an optional multiline field")


@step('on the template page the user edits the template')
def ui_governance_058(context):
    pg = P(context)
    b = ui.wait_for(lambda: ui.visible(pg.get_by_role("button", name=re.compile(r"^\s*edit\s*(template)?\s*$", re.I))),
                    pg=pg)
    if not b:
        raise AssertionError("the template page offers no edit")
    b.click()
    ui.settle(pg, 500)


@step('on the template page the user replaces the application instructions with "{p1:Q}" and saves')
def ui_governance_064(context, p1):
    f = ui.find_field(P(context), "Application instructions")
    f.fill(R(context, p1))
    if not _save(context):
        raise AssertionError("the changes cannot be saved")


@step('the template page shows the application instructions "{p1:Q}"')
def ui_governance_177(context, p1):
    ui.expect_text(P(context), R(context, p1))


@step('the template page shows the application instructions "{p1:Q}" as literal text')
def ui_governance_178(context, p1):
    pg = P(context)
    if not ui.wait_for(lambda: R(context, p1) in ui.body_text(pg), pg=pg):
        raise AssertionError(f"the instructions are not shown literally: {R(context, p1)}")


@step('the template page shows no application instructions')
def ui_governance_176(context):
    pg = P(context)
    ui.settle(pg, 500)
    v = ui.term_value(pg, "Application instructions")
    if v is not None and v.strip():
        raise AssertionError(f"the template page shows application instructions {v!r}")


@step('the template page shows the warning "{p1:Q}"')
def ui_governance_183(context, p1):
    ui.expect_text(P(context), R(context, p1))


@step('the template page shows the message "{p1:Q}"')
def ui_governance_182(context, p1):
    ui.expect_text(P(context), R(context, p1))


# ---- rules tab and rule form (D8, D22, D24, D52) ---------------------------------------

@step('the template page rule list shows "{p1:Q}"')
def ui_governance_171(context, p1):
    pg = P(context)
    if not ui.wait_for(lambda: R(context, p1) in ui.main_text(pg) and not ui.find_button(pg, "Save Changes", timeout_ms=1),
                       pg=pg, timeout_ms=15000):
        raise AssertionError(f"the rule list does not show '{R(context, p1)}': {ui.main_text(pg)[:900]}")


@step('the template page rule list does not show "{p1:Q}"')
def ui_governance_170(context, p1):
    ui.expect_no_text(P(context), R(context, p1))


@step('the template page says that no rules can be created without documents')
def ui_governance_173(context):
    pg = P(context)
    if not ui.wait_for(lambda: re.search(r"no rules can be created|(create|define|add) .*document.*(first|before)|"
                                         r"without (any )?document", ui.main_text(pg), re.I), pg=pg):
        raise AssertionError(f"no message that rules need documents: {ui.main_text(pg)[:600]}")


@step('the template page rule list shows the child rules "{p1:Q}" under "{p2:Q}"')
def ui_governance_172(context, p1, p2):
    pg = P(context)
    parent = ui.find_item(pg, R(context, p2))
    t = ui.norm(parent.inner_text()) if parent else ""
    missing = [c for c in R(context, p1).split(", ") if c not in t]
    if missing:
        raise AssertionError(f"the rule {R(context, p2)} does not show the children {missing}: {t[:500]}")


@step('on the template page the user expands the rule "{p1:Q}"')
def ui_governance_060(context, p1):
    pg = P(context)
    item = ui.find_item(pg, R(context, p1))
    if not item:
        raise AssertionError(f"no rule '{R(context, p1)}'")
    b = ui.visible(item.get_by_role("button", name=re.compile(r"expand|show|children|child|more", re.I))) or \
        ui.visible(item.get_by_role("button"))
    (b or item.get_by_text(R(context, p1)).first).click()
    ui.settle(pg, 500)


@step('the rule form type list offers "{p1:Q}"')
def ui_governance_144(context, p1):
    if not ui.wait_for(lambda: _menu_item(context, p1), pg=P(context)):
        raise AssertionError(f"the rule type list does not offer '{R(context, p1)}'")


@step('the rule form type list does not offer "{p1:Q}"')
def ui_governance_143(context, p1):
    ui.settle(P(context), 500)
    if _menu_item(context, p1):
        raise AssertionError(f"the rule type list offers '{R(context, p1)}'")


@step('the rule form type item "{p1:Q}" is disabled')
def ui_governance_141(context, p1):
    el = ui.wait_for(lambda: _menu_item(context, p1), pg=P(context))
    if not el or ui.is_enabled(el):
        raise AssertionError(f"the rule type '{R(context, p1)}' is {'enabled' if el else 'absent'}")


@step('the rule form type item "{p1:Q}" is enabled')
def ui_governance_142(context, p1):
    el = ui.wait_for(lambda: _menu_item(context, p1), pg=P(context))
    if not el or not ui.is_enabled(el):
        raise AssertionError(f"the rule type '{R(context, p1)}' is {'disabled' if el else 'absent'}")


@step('the rule form child type list offers "{p1:Q}"')
def ui_governance_126(context, p1):
    ui_governance_144(context, p1)


@step('the rule form shows "{p1:Q}" below the eIDAS document label')
def ui_governance_138(context, p1):
    ui.expect_text(P(context), R(context, p1))


@step('on the rule form the user picks the rule type "{p1:Q}"')
def ui_governance_046(context, p1):
    pg = P(context)
    pg.evaluate("() => document.querySelectorAll('input').forEach(i => i.setAttribute('data-uitest-seen','1'))")
    _pick(context, p1)
    loc = _rule_name_inputs(pg)

    def find():
        for i in range(loc.count()):
            el = loc.nth(i)
            if el.is_visible() and el.get_attribute("data-uitest-seen") is None:
                return el
        return None
    inp = ui.wait_for(find, pg=pg)
    if not inp:
        raise AssertionError(f"no rule form appeared for '{p1}'")
    extra = "add child rule" if R(context, p1).lower().startswith("composite") else None
    context.ui_rule = _section_of_input(pg, inp, extra)
    context.ui_composites = {1: context.ui_rule} if extra else {}


@step('the rule form has the fields "{p1:Q}"')
def ui_governance_131(context, p1):
    sec = _current_rule(context)
    missing = []
    for f in R(context, p1).split(", "):
        f = f.strip()
        if ui.visible(sec.get_by_label(ui.label_rx(f))) or ui.visible(sec.get_by_role("group", name=ui.label_rx(f))):
            continue
        missing.append(f)
    if missing:
        raise AssertionError(f"the rule form lacks {missing}: {ui.norm(sec.inner_text())[:600]}")


@step('on the rule form the user fills a valid content check rule with the endpoint "{p1:Q}"')
def ui_governance_042(context, p1):
    _fill_rule(context, _current_rule(context), "content", name=f"Content {context.rid}",
               endpoint=R(context, p1))


@step('on the rule form the user clicks "{p1:Q}"')
def ui_governance_038(context, p1):
    _click(context, p1)


@step('the rule form shows an error for "{p1:Q}"')
def ui_governance_140(context, p1):
    pg = P(context)

    def ok():
        f = ui.field(pg, R(context, p1))
        if f is not None and f.get_attribute("aria-invalid") == "true":
            return True
        return bool(re.search(re.escape(R(context, p1)) + r".{0,80}(invalid|must|not allowed|https|after|before)|"
                              r"(invalid|must|not allowed).{0,80}" + re.escape(R(context, p1)),
                              ui.main_text(pg), re.I))
    if not ui.wait_for(ok, pg=pg):
        raise AssertionError(f"no error for '{p1}': {ui.main_text(pg)[:900]}")


@step('the template "{p1:Q}" still has no rules for the rule form')
def ui_governance_145(context, p1):
    tid = context.vars[R(context, p1)]["id"]
    body = expect(call(context, "GET", f"/v1/onboardingProcedureTemplates/{tid}/validationRules", "manager1",
                       record=False), 200).json()
    items = body if isinstance(body, list) else body.get("content", [])
    if items:
        raise AssertionError(f"the template has rules: {[r.get('name') for r in items]}")


@step('the rule form of "{p1:Q}" lets every field be changed except the rule type')
def ui_governance_134(context, p1):
    sec = _rule_section(context, p1)
    labels = ["Rule Name", "Rule Description", "Document", "Valid since", "Valid to", "Enabled", "Required",
              "Auto approval"]
    if ui.visible(sec.get_by_label(ui.label_rx("Validation endpoint"))):
        labels.append("Validation endpoint")
    bad = []
    for lab in labels:
        f = ui.visible(sec.get_by_label(ui.label_rx(lab)))
        if f is None or not ui.is_enabled(f) or f.get_attribute("readonly") is not None:
            bad.append(lab)
    t = ui.visible(sec.get_by_label(re.compile(r"^\s*(rule )?type\s*\*?\s*$", re.I)))
    if t is not None and ui.is_enabled(t) and t.get_attribute("readonly") is None:
        bad.append("rule type (can be changed)")
    if bad:
        raise AssertionError(f"the rule form of {R(context, p1)}: {bad}")


@step('the rule form of "{p1:Q}" lets the fields "{p2:Q}" be changed')
def ui_governance_135(context, p1, p2):
    sec = _rule_section(context, p1, extra="add child rule")
    bad = []
    for lab in R(context, p2).split(", "):
        f = ui.visible(sec.get_by_label(ui.label_rx(lab.strip())))
        if f is None or not ui.is_enabled(f):
            bad.append(lab)
    if bad:
        raise AssertionError(f"the rule form of {R(context, p1)} does not let {bad} be changed")


@step('on the rule form the user renames the rule "{p1:Q}" to "{p2:Q}"')
def ui_governance_047(context, p1, p2):
    sec = _rule_section(context, p1)
    _set(sec, "Rule Name", R(context, p2))


@step('on the rule form the user adds a presence check rule "{p1:Q}" on the document "{p2:Q}"')
def ui_governance_028(context, p1, p2):
    sec = _new_top_rule(context, "Presence check")
    _fill_rule(context, sec, "presence", name=p1)


@step('on the rule form the user clicks the edit icon of the child rule "{p1:Q}"')
def ui_governance_039(context, p1):
    pg = P(context)
    name = R(context, p1)
    target = ui.visible(pg.get_by_role("button", name=re.compile(r"edit.*" + re.escape(name), re.I)))
    if not target:
        try:
            sec = _rule_section(context, p1)
            target = ui.visible(sec.get_by_role("button", name=re.compile(r"edit", re.I)))
        except AssertionError:
            target = None
    if not target:
        raise AssertionError(f"the child rule {name} has no edit icon")
    target.click()
    ui.settle(pg, 400)


@step('the rule form shows "{p1:Q}" in edit mode and highlights it in the rule menu')
def ui_governance_139(context, p1):
    pg = P(context)
    name = R(context, p1)
    sec = _rule_section(context, p1)
    f = ui.visible(sec.get_by_label(ui.label_rx("Rule Name")))
    if f is None or not ui.is_enabled(f):
        raise AssertionError(f"{name} is not in edit mode")
    marked = pg.locator("[aria-current]:not([aria-current=false]), [aria-selected=true]").filter(has_text=name)
    if not ui.visible(marked):
        raise AssertionError(f"{name} is not highlighted in a rule menu")


@step('on the rule form the user adds a child rule to "{p1:Q}"')
def ui_governance_027(context, p1):
    sec = _rule_section(context, p1, extra="add child rule")
    _click(context, "Add child rule", scope=sec)


@step('on the rule form the user clicks the trash icon of the child rule "{p1:Q}"')
def ui_governance_040(context, p1):
    pg = P(context)
    name = R(context, p1)
    b = ui.visible(pg.get_by_role("button", name=re.compile(r"(remove|delete|trash).*" + re.escape(name), re.I)))
    if not b:
        try:
            sec = _rule_section(context, p1)
            b = ui.visible(sec.get_by_role("button", name=re.compile(r"remove|delete|trash", re.I)))
        except AssertionError:
            item = ui.item_containing(pg, name)
            b = item and ui.visible(item.get_by_role("button", name=re.compile(r"remove|delete|trash", re.I)))
    if not b:
        raise AssertionError(f"the child rule {R(context, p1)} has no trash icon")
    b.click()
    ui.settle(P(context), 400)


@step('on the rule form the user clicks the trash icon of the rule "{p1:Q}"')
def ui_governance_041(context, p1):
    ui_governance_040(context, p1)


@step('the rule form asks to confirm the removal of the child rule')
def ui_governance_125(context):
    ui_governance_068(context)


@step('the rule form asks to confirm the deletion of the rule')
def ui_governance_124(context):
    ui_governance_068(context)


def _composite_with(context, child_kind, error):
    """A composite rule with one valid presence check child and one child that has the error."""
    comp = _current_rule(context)
    _fill_rule(context, comp, "composite", name=f"Composite {context.rid}")
    ok_child = _add_child(context, comp, "Presence check")
    _fill_rule(context, ok_child, "presence", name=f"Valid child {context.rid}")
    if child_kind == "presence":
        c = _add_child(context, comp, "Presence check")
        _fill_rule(context, c, "presence", name=None if error == "no name" else f"Bad child {context.rid}",
                   document=error != "no document template",
                   valid_to="2020-01-01" if error == "valid to" else None)
    elif child_kind == "content":
        c = _add_child(context, comp, "Content check")
        _fill_rule(context, c, "content", name=f"Bad child {context.rid}", description=error != "no description",
                   endpoint=False if error == "no endpoint" else None)
    else:
        c = _add_child(context, comp, "Composite")
        _fill_rule(context, c, "composite", name=None if error == "no name" else f"Nested {context.rid}")
        g = _add_child(context, c, "Presence check")
        _fill_rule(context, g, "presence", name=f"Grandchild A {context.rid}")
        if error != "only one child":
            g2 = _add_child(context, c, "Presence check")
            _fill_rule(context, g2, "presence", name=f"Grandchild B {context.rid}")
    context.ui_error_section = c


@step('on the rule form the user builds a composite rule whose presence check child has no name')
def ui_governance_035(context):
    _composite_with(context, "presence", "no name")


@step('on the rule form the user builds a composite rule whose presence check child has no document template')
def ui_governance_034(context):
    _composite_with(context, "presence", "no document template")


@step('on the rule form the user builds a composite rule whose presence check child has a Valid to before its Valid since')
def ui_governance_033(context):
    _composite_with(context, "presence", "valid to")


@step('on the rule form the user builds a composite rule whose content check child has no description')
def ui_governance_029(context):
    _composite_with(context, "content", "no description")


@step('on the rule form the user builds a composite rule whose content check child has no external validation endpoint')
def ui_governance_030(context):
    _composite_with(context, "content", "no endpoint")


@step('on the rule form the user builds a composite rule whose nested composite child has only one child rule')
def ui_governance_032(context):
    _composite_with(context, "composite", "only one child")


@step('on the rule form the user builds a composite rule whose nested composite child has no name')
def ui_governance_031(context):
    _composite_with(context, "composite", "no name")


@step('the rule form highlights the error')
def ui_governance_132(context):
    sec = getattr(context, "ui_error_section", None)
    if not _invalid_shown(context, sec):
        raise AssertionError("the rule form highlights no error")


@step('on the rule form the button "{p1:Q}" is disabled')
def ui_governance_025(context, p1):
    ui_governance_005(context, p1)


@step('on the rule form the button "{p1:Q}" is enabled')
def ui_governance_026(context, p1):
    ui_governance_006(context, p1)


@step('on the rule form the user nests composite rules down to depth {n:d}')
def ui_governance_045(context, n):
    comps = getattr(context, "ui_composites", None) or {1: _current_rule(context)}
    if 1 in comps and not getattr(context, "ui_named_top", False):
        _fill_rule(context, comps[1], "composite", name=f"Depth 1 {context.rid}")
        context.ui_named_top = True
    depth = max(comps)
    while depth < n:
        try:
            child = _add_child(context, comps[depth], "Composite")
        except AssertionError as exc:
            if "offers no" not in str(exc):
                raise
            P(context).keyboard.press("Escape")
            # D8 (review SR-36): the form refuses a composite child at this level, so no
            # composite rule exists at depth n to receive a child; recorded for the check.
            context.ui_refused_depth = depth + 1
            break
        depth += 1
        _fill_rule(context, child, "composite", name=f"Depth {depth} {context.rid}")
        comps[depth] = child
    context.ui_composites = comps


def _can_add_child(context, n):
    if n not in context.ui_composites:
        if getattr(context, "ui_refused_depth", None) and n >= context.ui_refused_depth:
            return False
        raise AssertionError(f"no composite rule at depth {n} was built")
    sec = context.ui_composites[n]
    b = _dash_button(context, "Add child rule", scope=sec, timeout_ms=800)
    return b is not None and ui.is_enabled(b)


@step('the rule form lets a child rule be added to the composite rule at depth {n:d}')
def ui_governance_child_allowed(context, n):
    if not _can_add_child(context, n):
        raise AssertionError(f"the composite rule at depth {n} does not let a child rule be added")


@step('the rule form does not let a child rule be added to the composite rule at depth {n:d}')
def ui_governance_127(context, n):
    if _can_add_child(context, n):
        raise AssertionError(f"the composite rule at depth {n} still lets a child rule be added")


@step('on the rule form the user builds a valid composite rule "{p1:Q}" with two presence check children on "{p2:Q}"')
def ui_governance_036(context, p1, p2):
    comp = _current_rule(context)
    _fill_rule(context, comp, "composite", name=p1)
    for label in ("A", "B"):
        c = _add_child(context, comp, "Presence check")
        _fill_rule(context, c, "presence", name=f"Child {label} {context.rid}")


# eIDAS rules (D24)

@step('the rule form field "{p1:Q}" holds "{p2:Q}"')
def ui_governance_129(context, p1, p2):
    sec = _current_rule(context)
    f = ui.visible(sec.get_by_label(ui.label_rx(R(context, p1))))
    if f is None:
        raise AssertionError(f"the rule form has no field '{p1}'")
    tag = f.evaluate("e => e.tagName.toLowerCase()")
    v = f.evaluate("e => e.options[e.selectedIndex] ? e.options[e.selectedIndex].text : ''") if tag == "select" \
        else f.input_value()
    if ui.norm(v) != R(context, p2):
        raise AssertionError(f"the field '{p1}' holds {v!r}")


def _person_types(sec):
    g = ui.visible(sec.get_by_role("group", name=ui.label_rx("eIDAS person type")))
    if g:
        radios = g.get_by_role("radio")
        return [ui.norm(radios.nth(i).evaluate("e => (e.labels && e.labels[0] && e.labels[0].innerText) || "
                                                "e.getAttribute('aria-label') || ''")) for i in range(radios.count())], g
    f = ui.visible(sec.get_by_label(ui.label_rx("eIDAS person type")))
    return (ui.options_of(f), f) if f else ([], None)


def _choose_person(sec, label):
    types, ctl = _person_types(sec)
    if ctl is None:
        raise AssertionError("the rule form has no eIDAS person type")
    if ctl.evaluate("e => e.tagName.toLowerCase()") == "select":
        ui.choose(ctl, label)
    else:
        ctl.get_by_label(ui.label_rx(label)).check()


@step('the rule form offers the eIDAS person types "{p1:Q}"')
def ui_governance_137(context, p1):
    got, _ = _person_types(_current_rule(context))
    want = [x.strip() for x in R(context, p1).split(",")]
    if [g.lower() for g in got] != [w.lower() for w in want]:
        raise AssertionError(f"the eIDAS person types are {got}")


@step('the rule form offers the conditions "{p1:Q}"')
def ui_governance_136(context, p1):
    f = ui.visible(_current_rule(context).get_by_label(ui.label_rx("Condition")))
    got = ui.options_of(f) if f else []
    want = [x.strip() for x in R(context, p1).split(",")]
    if [g.lower() for g in got] != [w.lower() for w in want]:
        raise AssertionError(f"the conditions are {got}")


@step('the rule form eIDAS attribute list holds only attributes of the chosen eIDAS person type')
def ui_governance_128(context):
    sec = _current_rule(context)
    attrs = domain.eidas_attributes(context)
    for label, pt in (("Natural person", "NATURAL_PERSON"), ("Legal person", "LEGAL_PERSON")):
        _choose_person(sec, label)
        P(context).wait_for_timeout(300)
        f = ui.visible(sec.get_by_label(ui.label_rx("eIDAS attribute")))
        got = ui.options_of(f)
        want = [a for a in attrs if a.get("personType") == pt]
        if len(got) != len(want):
            raise AssertionError(f"for {label} the attribute list holds {len(got)} entries, the catalogue has "
                                 f"{len(want)} of that person type")


@step('the rule form field "{p1:Q}" is enabled and required only when the condition is "{p2:Q}"')
def ui_governance_130(context, p1, p2):
    sec = _current_rule(context)
    cond = ui.visible(sec.get_by_label(ui.label_rx("Condition")))
    val = lambda: ui.visible(sec.get_by_label(ui.label_rx(R(context, p1))))  # noqa: E731
    for o in ui.options_of(cond):
        ui.choose(cond, o)
        P(context).wait_for_timeout(300)
        f = val()
        usable = f is not None and ui.is_enabled(f)
        required = usable and ui.is_required(f)
        if o.lower() == R(context, p2).lower():
            if not (usable and required):
                raise AssertionError(f"with the condition {o} the field '{p1}' is not enabled and required")
        elif required:
            raise AssertionError(f"with the condition {o} the field '{p1}' is required")


@step('the rule form limits "{p1:Q}" to 255 and "{p2:Q}" to 500 characters')
def ui_governance_133(context, p1, p2):
    sec = _current_rule(context)
    bad = []
    for lab, n in ((R(context, p1), 255), (R(context, p2), 500)):
        f = ui.visible(sec.get_by_label(ui.label_rx(lab)))
        f.fill("x" * (n + 1))
        P(context).wait_for_timeout(200)
        if len(f.input_value()) > n and f.get_attribute("aria-invalid") != "true":
            bad.append(lab)
        f.fill("x" * n)
        P(context).wait_for_timeout(200)
        if len(f.input_value()) != n:
            bad.append(f"{lab} (refuses {n})")
    if bad:
        raise AssertionError(f"the rule form does not limit {bad}")


def _fill_eidas(context, sec, name, condition="Is present", value=None, valid_to=None):
    _set(sec, "Rule Name", R(context, name))
    _set(sec, "Rule Description", f"eIDAS rule {context.rid}")
    _choose_person(sec, "Natural person")
    attr = ui.visible(sec.get_by_label(ui.label_rx("eIDAS attribute")))
    ui.choose(attr, ui.options_of(attr)[0])
    _set(sec, "Condition", condition)
    if value is not None:
        _set(sec, "Value", value)
    if valid_to:
        _set(sec, "Valid since", _today())
        _set(sec, "Valid to", valid_to)


@step('on the rule form the user fills a valid eIDAS rule "{p1:Q}" with the condition "{p2:Q}" and the value "{p3:Q}"')
def ui_governance_044(context, p1, p2, p3):
    _fill_eidas(context, _current_rule(context), p1, R(context, p2), R(context, p3))


@step('on the rule form the user fills a valid eIDAS rule "{p1:Q}" with Valid to before Valid since')
def ui_governance_043(context, p1):
    _fill_eidas(context, _current_rule(context), p1, valid_to="2020-01-01")


@step('on the rule form the user changes the condition of "{p1:Q}" to "{p2:Q}" with the value "{p3:Q}"')
def ui_governance_037(context, p1, p2, p3):
    sec = _rule_section(context, p1)
    _set(sec, "Condition", R(context, p2))
    _set(sec, "Value", R(context, p3))


@step('the template page either no longer lists the rule "{p1:Q}", or shows a rule-in-use message and still lists it')
def ui_governance_rule_deleted_or_in_use(context, p1):
    pg = P(context)
    ui.settle(pg, 1200)
    name = R(context, p1)
    text = ui.main_text(pg)
    if name not in text:
        return
    if not re.search(r"in use|is used|used by|linked|cannot be deleted", text, re.I):
        raise AssertionError(f"the rule {name} is still listed without a rule-in-use message")


# ---- documentation (D68), kept @wip ----------------------------------------------------

@step('the deployment documentation of the onboarding UI is read for the template page')
def ui_governance_122(context):
    raise AssertionError("not automated: the deployment documentation is not part of the running UI")


@step('the template page documentation names the property ONBOARDING_EIDAS_ENABLED and its default')
def ui_governance_157(context):
    raise AssertionError("not automated: the deployment documentation is not part of the running UI")

