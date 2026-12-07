"""Browser steps of the @ui scenarios (step 60). Playwright for Python; see lib/ui.py for what the suite relies on.

Elements are found by the texts of texts.json (accessible names included, as SCREENS.md names them), by the column
names of decision D111 and by the routes of decision E109. Nothing is taken from the build's markup: no test id,
no CSS class, no element id.
"""
import json
import os
import re
import time

import parse
from behave import given, register_type, step, then, when

from lib import harness as h
from lib import stubs, tokens
from lib import ui as U
from lib.ui import t

register_type(q=parse.with_pattern(r'[^"]*')(lambda s: s))

VALID_REASON = "Participant asked to leave the data space, case GA-2026-115."
CHECK_NAMES = {"ACTIVE_CONTRACTS": "offb.result.check.ACTIVE_CONTRACTS",
               "ACTIVE_RESOURCE_DESCRIPTIONS": "offb.result.check.ACTIVE_RESOURCE_DESCRIPTIONS"}


# ---- helpers ---------------------------------------------------------------------------------------------------
def S(context):
    return context.ui


def page(context):
    return context.ui.page


def fake(context):
    return context.ui.fake


def pid_of(context, alias="P"):
    return fake(context).alias[alias]


def org_of(context, alias="P"):
    return fake(context).org[alias]


def on_list(context):
    return page(context).url.split("?")[0].rstrip("/").endswith(U.LIST_ROUTE)


def dialog(context):
    return page(context).get_by_role("dialog")


def dialog_open(context):
    try:
        return dialog(context).count() > 0 and dialog(context).first.is_visible()
    except Exception:  # noqa: BLE001
        return False


def dialog_text(context):
    return dialog(context).first.inner_text()


def main_text(context):
    return page(context).get_by_role("main").inner_text()


def column_index(context, name):
    headers = page(context).get_by_role("columnheader").all_inner_texts()
    for i, hdr in enumerate(headers):
        if hdr.strip() == name:
            return i
    raise AssertionError(f"no column {name!r} in {headers}")


def row(context, alias="P"):
    pg = page(context)
    return pg.get_by_role("row").filter(has=pg.get_by_role("link", name=org_of(context, alias), exact=True))


def cell(context, alias, column):
    idx = column_index(context, t(column))
    return row(context, alias).first.get_by_role("cell").nth(idx)


def is_disabled(loc):
    return loc.is_disabled() or (loc.get_attribute("aria-disabled") or "").lower() == "true"


def description(loc):
    return loc.evaluate("""el => {
        const ids = (el.getAttribute('aria-describedby') || '').split(/\\s+/).filter(Boolean);
        return ids.map(id => (document.getElementById(id) || {}).textContent || '').join(' ') + ' ' + (el.title || '');
    }""")


def wait_list_loaded(context, since):
    ui = S(context)
    pg = page(context)

    def loaded():
        assert fake(context).list_reads(since), "the list was not read"
        assert pg.get_by_role("heading", name=t("participants.list.title")).is_visible(), "no list heading"
        assert pg.get_by_role("table").count() > 0 or pg.get_by_text(t("participants.list.emptyFiltered")).count() \
            or pg.get_by_text(t("participants.list.empty")).count(), "list not shown"
        return True
    ui.eventually(loaded, what="participant list loaded")
    ui.wait(300)


def open_list(context, query=""):
    since = S(context).goto(U.LIST_ROUTE + query)
    wait_list_loaded(context, since)


def open_detail(context, alias="P"):
    ui = S(context)
    ui.goto(U.DETAIL_ROUTE.format(id=pid_of(context, alias)))
    ui.eventually(lambda: page(context).get_by_role("heading", name=org_of(context, alias), exact=True).is_visible(),
                  what="detail page of " + alias)
    ui.wait(500)


def scope(context, alias="P"):
    """The row of P on the list, or the main region on the detail page."""
    if on_list(context):
        r = row(context, alias)
        S(context).eventually(lambda: r.count() == 1, what="row of " + alias)
        return r.first
    return page(context).get_by_role("main")


def offboard_button(context, where, alias="P"):
    return where.get_by_role("button", name=t("participants.action.offboard.aria", organization=org_of(context, alias)),
                             exact=True)


def repeat_button(context, where, alias="P"):
    return where.get_by_role("button", name=t("participants.action.repeatOffboard.aria",
                                              organization=org_of(context, alias)), exact=True)


def review_button(context, where, alias="P"):
    return where.get_by_role("button", name=t("participants.action.reviewForced.aria",
                                              organization=org_of(context, alias)), exact=True)


def btn(where, name):
    return where.get_by_role("button", name=name, exact=True)


def confirm_titles(context, alias="P"):
    org = org_of(context, alias)
    return {t("offb.confirm.title", organization=org), t("offb.confirmRepeat.title", organization=org)}


def dialog_name_in(context, names):
    def chk():
        d = dialog(context)
        assert d.count() > 0, "no dialog"
        title = d.first.get_attribute("aria-label") or ""
        if not title:
            # the accessible name comes from aria-labelledby
            title = d.first.evaluate("""el => (el.getAttribute('aria-labelledby')||'').split(/\\s+/)
                .map(id => (document.getElementById(id)||{}).textContent||'').join(' ').trim()""")
        assert title.strip() in names, f"dialog is {title!r}, expected one of {sorted(names)}"
        return True
    return chk


def open_confirmation(context, alias="P", where="participant list"):
    ui = S(context)
    if where == "detail page":
        open_detail(context, alias)
    else:
        open_list(context)
    sc = scope(context, alias)
    status = fake(context).p(alias)["status"]
    b = repeat_button(context, sc, alias) if status == "OFFBOARDING" else offboard_button(context, sc, alias)
    b.click()
    ui.eventually(dialog_name_in(context, confirm_titles(context, alias)), what="confirmation dialog")
    field = dialog(context).get_by_label(t("offb.confirm.reason.label"), exact=True)
    context.ui_reason_at_open = field.input_value()


def submit_confirmation(context, reason, alias="P"):
    pid = pid_of(context, alias)
    if ("offboard", pid) not in fake(context).answers:
        setup_real_backend(context, alias)
    d = dialog(context)
    d.get_by_label(t("offb.confirm.reason.label"), exact=True).fill(reason)
    for name in (t("offb.confirm.submit"), t("offb.confirmRepeat.submit")):
        b = btn(d, name)
        if b.count():
            S(context).eventually(lambda: not is_disabled(b), what="confirm button enabled")
            context.ui_sent_at = time.time()
            b.click()
            return
    raise AssertionError("no confirm button in the dialog")


def setup_real_backend(context, alias="P"):
    """No answer set: the off-boarding goes to the running backend. Its neighbours are set in WireMock for this
    participant (a consumer without credentials or accounts, whose checks do not apply), so the attempt can end."""
    body = fake(context).p(alias)
    spec = h.participant(context, alias)
    spec.id = body["id"]
    spec.organization = body["organization"]
    spec.status = body["status"]
    spec.is_authority = body.get("isAuthority")
    spec.roles = ["CONSUMER"]
    spec.agents = []
    spec.credentials = {s: [] for s in h.STATUSES}
    spec.catalogue = 0
    spec.tier1 = []
    h.sync(context)
    fake(context).real.add(body["id"])


def result_shown(context, alias="P"):
    return dialog_name_in(context, {t("offb.result.title", organization=org_of(context, alias))})


def wait_result(context, alias="P", timeout=90.0):
    S(context).eventually(result_shown(context, alias), timeout=timeout, what="result of the attempt")
    S(context).wait(300)


def set_answer(context, op, answer, alias="P", status_after=None):
    pid = pid_of(context, alias)
    f = fake(context)
    answer.after = lambda: f.after_answer(pid, status_after)
    f.answers[(op, pid)] = answer


def answer_201(context, result, status, checks, alias="P", **kw):
    pid = pid_of(context, alias)
    body = U.attempt_body(pid, result, status, checks, **kw)
    context.ui_attempt = body
    set_answer(context, "offboard", U.Answer(201, body), alias, status_after=status)


def problem(context, op, code, ptype, alias="P"):
    p = U.problem_answer(code, ptype)
    context.ui_problem = p["body"]
    context.ui_error_op = op
    if code == 404 and op == "offboard":
        fake(context).reread[pid_of(context, alias)] = "gone"
    set_answer(context, op, U.Answer(p["status"], p["body"], p["content_type"]), alias)


def assert_text(context, text, where=None):
    def chk():
        body = where() if where else (dialog_text(context) if dialog_open(context) else main_text(context))
        assert text in body, f"{text!r} not shown; shown: {body[:1500]!r}"
        return True
    S(context).eventually(chk, what="text " + text[:40])


def assert_no_text(context, text):
    body = dialog_text(context) if dialog_open(context) else main_text(context)
    assert text not in body, f"{text!r} is shown but must not be"


def check_item(context, check_key):
    """The text of the line of one check in the result."""
    d = dialog(context).first
    name = t(CHECK_NAMES[check_key])
    items = d.get_by_role("listitem").filter(has_text=name)
    if items.count():
        return items.first.inner_text()
    rows = d.get_by_role("row").filter(has_text=name)
    if rows.count():
        return rows.first.inner_text()
    raise AssertionError(f"no line for the check {name!r} in the result: {d.inner_text()[:1200]!r}")


def wait_calls_settle(context, seconds=2.0):
    S(context).wait(int(seconds * 1000))


# ---- login and data --------------------------------------------------------------------------------------------
@given('in the UI I am logged in as "{user:q}"')
def ui_login(context, user):
    S(context).login(h.user_name(h.resolve(context, user)))


@given("the Identity Provider lists participant {alias:w} with status {status:w} and isAuthority {authority:w}")
def idp_lists(context, alias, status, authority):
    fake(context).add(alias, status, authority)


@given("the Identity Provider lists participants with status ACTIVE, OFFBOARDING and OFFBOARDED")
def idp_lists_many(context):
    f = fake(context)
    for i in range(64):
        status = ("ACTIVE", "OFFBOARDING", "OFFBOARDED")[i % 3]
        if status == "ACTIVE" and i > 9:
            status = ("OFFBOARDING", "OFFBOARDED")[i % 2]
        f.add(None, status, "false", org="Org %s L%02d" % (f.rid, i))


@given("a forced request for {alias:w} is PENDING")
def forced_pending(context, alias):
    pid = pid_of(context, alias)
    reason = "The agent of the participant is gone for good, case GA-%s." % context.rid
    req = U.forced_request(pid, reason, tokens.subject("operator1"))
    fake(context).forced[pid] = req
    context.ui_forced = req


@given("the Offboarding service answers the off-boarding of {alias:w} after {secs:d} seconds")
def answers_after(context, alias, secs):
    pid = pid_of(context, alias)
    body = U.attempt_body(pid, "COMPLETED", "OFFBOARDED", [U.check("ACTIVE_CONTRACTS", "PASSED"),
                                                          U.check("ACTIVE_RESOURCE_DESCRIPTIONS", "PASSED")])
    set_answer(context, "offboard", U.Answer(201, body, delay=secs), alias, status_after="OFFBOARDED")


@given('the off-boarding of {alias:w} answers 201 with result "{result:q}"')
def answers_201(context, alias, result):
    passed = [U.check("ACTIVE_CONTRACTS", "PASSED"), U.check("ACTIVE_RESOURCE_DESCRIPTIONS", "PASSED")]
    if result == "COMPLETED":
        answer_201(context, "COMPLETED", "OFFBOARDED", passed, alias)
    elif result == "INTERRUPTED":
        answer_201(context, "INTERRUPTED", "OFFBOARDING", passed, alias, revoked=1, failed_rev=1, disabled=0,
                   notification="NOT_APPLICABLE")
    elif result == "STOPPED":
        answer_201(context, "STOPPED", "ACTIVE", [U.check("ACTIVE_CONTRACTS", "FAILED", 1), passed[1]], alias,
                   revoked=0, disabled=0, notification="NOT_APPLICABLE")
    else:
        raise AssertionError("unknown result " + result)


@given('the off-boarding of {alias:w} answers 201 with result "{result:q}" and ACTIVE_CONTRACTS "{outcome:q}" '
       'with activeCount {n:d}')
def answers_201_contracts_count(context, alias, result, outcome, n):
    answer_201(context, result, "ACTIVE", [U.check("ACTIVE_CONTRACTS", outcome, n),
                                           U.check("ACTIVE_RESOURCE_DESCRIPTIONS", "PASSED")], alias,
               revoked=0, disabled=0, notification="NOT_APPLICABLE")


@given('the off-boarding of {alias:w} answers 201 with result "{result:q}" and ACTIVE_CONTRACTS "{outcome:q}"')
def answers_201_contracts(context, alias, result, outcome):
    answer_201(context, result, "ACTIVE", [U.check("ACTIVE_CONTRACTS", outcome),
                                           U.check("ACTIVE_RESOURCE_DESCRIPTIONS", "PASSED")], alias,
               revoked=0, disabled=0, notification="NOT_APPLICABLE")


@given('the off-boarding of {alias:w} answers 201 with result "{result:q}" and both checks "{outcome:q}"')
def answers_201_both(context, alias, result, outcome):
    answer_201(context, result, "ACTIVE", [U.check("ACTIVE_CONTRACTS", outcome, 2),
                                           U.check("ACTIVE_RESOURCE_DESCRIPTIONS", outcome, 3)], alias,
               revoked=0, disabled=0, notification="NOT_APPLICABLE")


@given('the off-boarding of {alias:w} answers 201 with result "{result:q}" and ACTIVE_RESOURCE_DESCRIPTIONS '
       '"{outcome:q}"')
def answers_201_rd(context, alias, result, outcome):
    status = "OFFBOARDED" if result == "COMPLETED" else "ACTIVE"
    answer_201(context, result, status, [U.check("ACTIVE_CONTRACTS", "PASSED"),
                                         U.check("ACTIVE_RESOURCE_DESCRIPTIONS", outcome)], alias)


@given('the off-boarding of {alias:w} answers 201 with result "{result:q}" and notification "{notification:q}"')
def answers_201_notification(context, alias, result, notification):
    answer_201(context, result, "OFFBOARDED", [U.check("ACTIVE_CONTRACTS", "PASSED"),
                                               U.check("ACTIVE_RESOURCE_DESCRIPTIONS", "PASSED")], alias,
               notification=notification, revoked=3, disabled=2)


@given('the off-boarding of {alias:w} answers 201 with result "{result:q}" and outcomes "{outcomes:q}"')
def answers_201_outcomes(context, alias, result, outcomes):
    o = [x.strip() for x in outcomes.split(",")]
    answer_201(context, result, "ACTIVE", [U.check("ACTIVE_CONTRACTS", o[0], 2),
                                           U.check("ACTIVE_RESOURCE_DESCRIPTIONS", o[1], 1)], alias,
               revoked=0, disabled=0, notification="NOT_APPLICABLE")


@given('the off-boarding of {alias:w} answers problem {code:d} "{ptype:q}"')
def answers_problem(context, alias, code, ptype):
    problem(context, "offboard", code, ptype, alias)


@given('the off-boarding of {alias:w} answers "{answer:q}"')
def answers_other(context, alias, answer):
    context.ui_error_op = "offboard"
    if answer == "no answer":
        set_answer(context, "offboard", U.Answer(kind="hold"), alias)
        return
    if answer == "connection failed":
        set_answer(context, "offboard", U.Answer(kind="abort"), alias)
        return
    m = re.fullmatch(r"(\d{3}) (\S+)(?: .*)?", answer)
    if not m:
        raise AssertionError("unknown answer " + answer)
    code, ptype = int(m.group(1)), m.group(2)
    if ptype == "no":   # '418 no problem': not a problem document
        set_answer(context, "offboard", U.Answer(code, "I'm a teapot", "text/plain"), alias)
        return
    problem(context, "offboard", code, ptype, alias)


@given('reading {alias:w} again gives "{read:q}"')
def reading_again(context, alias, read):
    pid = pid_of(context, alias)
    if read == "isAuthority true":
        fake(context).reread[pid] = {"isAuthority": True}
    else:
        fake(context).reread[pid] = {"status": read}


@given('the confirmation for {alias:w} answers 201 with result "{result:q}"')
def confirmation_201(context, alias, result):
    pid = pid_of(context, alias)
    forced = {"id": context.ui_forced["id"], "requestedBy": context.ui_forced["requestedBy"],
              "confirmedBy": tokens.subject("operator2"), "reason": context.ui_forced["reason"]}
    body = U.attempt_body(pid, result, "OFFBOARDED", [U.check("ACTIVE_CONTRACTS", "NOT_POSSIBLE"),
                                                     U.check("ACTIVE_RESOURCE_DESCRIPTIONS", "PASSED")],
                          notification="QUEUED", revoked=2, disabled=1, reason=context.ui_forced["reason"],
                          forced=forced)
    context.ui_attempt = body
    set_answer(context, "confirm", U.Answer(201, body, delay=2), alias, status_after="OFFBOARDED")


@given('the confirmation for {alias:w} answers problem {code:d} "{ptype:q}"')
def confirmation_problem(context, alias, code, ptype):
    problem(context, "confirm", code, ptype, alias)


@given('the cancellation for {alias:w} answers problem {code:d} "{ptype:q}"')
def cancellation_problem(context, alias, code, ptype):
    problem(context, "cancel", code, ptype, alias)


# ---- navigation and actions ------------------------------------------------------------------------------------
@step("in the UI I open the participant list")
def ui_open_list(context):
    open_list(context)


@step("in the UI I open the detail page of {alias:w}")
def ui_open_detail(context, alias):
    open_detail(context, alias)


@step("in the UI I choose the Off-board action for {alias:w}")
def ui_choose_offboard(context, alias):
    offboard_button(context, scope(context, alias), alias).click()


@step("in the UI the confirmation dialog for {alias:w} is shown")
def ui_confirmation_shown(context, alias):
    open_confirmation(context, alias)


@step("in the UI the confirmation dialog for {alias:w} is shown from the {where}")
def ui_confirmation_shown_from(context, alias, where):
    open_confirmation(context, alias, where)


@step('in the UI I give the reason "{reason:q}" and confirm')
def ui_give_reason(context, reason):
    context.ui_reason = h.resolve(context, reason)
    submit_confirmation(context, context.ui_reason)


@step("in the UI I give a valid reason and confirm")
def ui_valid_reason(context):
    context.ui_reason = VALID_REASON
    submit_confirmation(context, VALID_REASON)


@step("in the UI I cancel the dialog")
def ui_cancel(context):
    d = dialog(context)
    btn(d, t("offb.confirm.cancel")).click()
    S(context).eventually(lambda: not dialog_open(context), what="dialog closed")


@step('in the UI I enter the reason "{reason:q}" and leave the field')
def ui_enter_reason(context, reason):
    value = {"(empty)": "", "(spaces only)": " " * 25}.get(reason, reason)
    field = dialog(context).get_by_label(t("offb.confirm.reason.label"), exact=True)
    field.click()
    field.fill(value)
    page(context).keyboard.press("Tab")
    S(context).wait(300)


@step("in the UI I choose repeat off-boarding for {alias:w}")
def ui_choose_repeat(context, alias):
    ui = S(context)
    if dialog_open(context):
        btn(dialog(context), t("offb.result.repeat")).click()
    else:
        open_list(context)
        repeat_button(context, scope(context, alias), alias).click()
    ui.eventually(dialog_name_in(context, confirm_titles(context, alias)), what="repeat confirmation")


@step("in the UI I close the dialog")
def ui_close_dialog(context):
    btn(dialog(context), t("offb.result.close")).click()
    S(context).eventually(lambda: not dialog_open(context), what="dialog closed")
    S(context).wait(500)


@step("in the UI I close the dialog and return to the participant list")
def ui_close_and_return(context):
    ui_close_dialog(context)
    if not on_list(context):
        page(context).get_by_role("link", name=t("participants.detail.back")).click()
    S(context).eventually(lambda: on_list(context), what="back on the list")
    S(context).wait(800)


@step("in the UI the off-boarding of {alias:w} is running")
def ui_is_running(context, alias):
    open_confirmation(context, alias)
    submit_confirmation(context, VALID_REASON, alias)
    S(context).eventually(running_shown(context, alias), what="running state")


def running_shown(context, alias="P"):
    def chk():
        dialog_name_in(context, {t("offb.running.title", organization=org_of(context, alias))})()
        text = dialog_text(context)
        assert t("offb.running.body") in text or t("offb.running.bodyRepeat") in text, "no running text"
        return True
    return chk


# ---- list and detail checks ------------------------------------------------------------------------------------
@then("in the UI the row of {alias:w} offers the Off-board action next to Revoke and Suspend")
def row_offers_offboard(context, alias):
    def chk():
        actions = cell(context, alias, "participants.list.column.actions")
        for b in (offboard_button(context, actions, alias), btn(actions, t("participants.action.revoke")),
                  btn(actions, t("participants.action.suspend"))):
            assert b.count() == 1, "missing action in the Actions column: " + actions.inner_text()
            assert not is_disabled(b), "action disabled"
        return True
    S(context).eventually(chk, what="Off-board next to Revoke and Suspend")


@then("in the UI the detail page offers the Off-board action next to Revoke and Suspend")
def detail_offers_offboard(context):
    def chk():
        m = page(context).get_by_role("main")
        for b in (offboard_button(context, m), btn(m, t("participants.action.revoke")),
                  btn(m, t("participants.action.suspend"))):
            assert b.count() >= 1, "missing action on the detail page: " + m.inner_text()[:800]
            assert not is_disabled(b.first), "action disabled"
        return True
    S(context).eventually(chk, what="Off-board next to Revoke and Suspend on the detail page")


@then("in the UI the row of {alias:w} does not offer the Off-board action")
def row_no_offboard(context, alias):
    r = scope(context, alias)
    S(context).wait(300)
    assert offboard_button(context, r, alias).count() == 0, "Off-board is offered: " + r.inner_text()
    assert btn(r, t("participants.action.offboard")).count() == 0, "Off-board is offered"


@then("in the UI the detail page does not offer the Off-board action")
def detail_no_offboard(context):
    m = page(context).get_by_role("main")
    assert offboard_button(context, m).count() == 0, "Off-board is offered on the detail page"
    assert btn(m, t("participants.action.offboard")).count() == 0, "Off-board is offered on the detail page"


@then("in the UI the row of {alias:w} offers the repeat off-boarding action and not the Off-board action")
def row_offers_repeat(context, alias):
    r = scope(context, alias)
    S(context).eventually(lambda: repeat_button(context, r, alias).count() == 1, what="repeat action in the row")
    assert offboard_button(context, r, alias).count() == 0, "Off-board is offered too"


@then("in the UI the detail page offers the repeat off-boarding action and not the Off-board action")
def detail_offers_repeat(context):
    m = page(context).get_by_role("main")
    S(context).eventually(lambda: repeat_button(context, m).count() == 1, what="repeat action on the detail page")
    assert offboard_button(context, m).count() == 0, "Off-board is offered too"


@then("in the UI the row of {alias:w} offers neither the repeat off-boarding action nor the Off-board action")
def row_offers_neither(context, alias):
    r = scope(context, alias)
    assert repeat_button(context, r, alias).count() == 0, "repeat is offered"
    assert offboard_button(context, r, alias).count() == 0, "Off-board is offered"


@then('in the UI {alias:w} is shown with status "{label:q}" and the repeat off-boarding action')
def shown_with_status_and_repeat(context, alias, label):
    shown_with_status(context, alias, label)
    if dialog_open(context):
        S(context).eventually(lambda: btn(dialog(context), t("offb.result.repeat")).count() == 1,
                              what="repeat action in the dialog")
    else:
        assert repeat_button(context, scope(context, alias), alias).count() == 1, "no repeat action"


@then('in the UI {alias:w} is shown with status "{label:q}"')
def shown_with_status(context, alias, label):
    def chk():
        if dialog_open(context):
            text = dialog_text(context)
            assert t("offb.result.statusNow", status=label) in text, f"no 'Status now: {label}' in {text[:800]!r}"
        elif on_list(context):
            txt = cell(context, alias, "participants.list.column.status").inner_text()
            assert txt.split("\n")[0].strip() == label, f"status cell is {txt!r}"
        else:
            text = main_text(context)
            assert label in text, f"status {label} not on the detail page"
            if label in ("Offboarded", "Offboarding"):
                key = "participants.status.%s.detail" % U.LABEL_STATUS[label]
                assert t(key) in text, "status explanation missing on the detail page"
        return True
    S(context).eventually(chk, what="status " + label)


@then("in the UI {alias:w} is shown with its status as read again from the Identity Provider")
def shown_status_reread(context, alias):
    ui, f = S(context), fake(context)
    pid = pid_of(context, alias)
    # the answer, or for 'no answer' the moment the call was sent (the UI gives up on its own)
    ref = f.answered_at or getattr(context, "ui_sent_at", None)
    assert ref is not None, "no call was sent"
    ui.eventually(lambda: bool(f.reads_of(pid, ref)), what="P read again after the answer")
    body = f.participants.get(pid)
    assert body is not None, "P no longer exists"
    shown_with_status(context, alias, U.STATUS_LABEL[body["status"]])


@then("in the UI the status of {alias:w} is shown as the error answer requires")
def status_as_error_requires(context, alias):
    shown_status_reread(context, alias)


@then("in the UI the status of {alias:w} is not shown as final")
def status_not_final(context, alias):
    if on_list(context):
        txt = cell(context, alias, "participants.list.column.status").inner_text()
        assert t("participants.status.OFFBOARDING.note") in txt, f"no 'Not finished' in {txt!r}"
    else:
        text = main_text(context)
        assert t("participants.status.OFFBOARDING.detail") in text
        assert t("participants.status.OFFBOARDED.detail") not in text


@then("in the UI every row shows its status as Active, Offboarding or Offboarded")
def every_row_status(context):
    labels = statuses_shown(context)
    assert labels, "no rows"
    assert set(labels) <= {"Active", "Offboarding", "Offboarded"}, labels
    assert set(labels) == {"Active", "Offboarding", "Offboarded"}, f"not every status is shown: {set(labels)}"


def statuses_shown(context):
    idx = column_index(context, t("participants.list.column.status"))
    rows = page(context).get_by_role("row").filter(has=page(context).get_by_role("cell"))
    out = []
    for i in range(rows.count()):
        cells = rows.nth(i).get_by_role("cell")
        if cells.count() > idx:
            out.append(cells.nth(idx).inner_text().split("\n")[0].strip())
    return out


def organisations_shown(context):
    rows = page(context).get_by_role("row").filter(has=page(context).get_by_role("cell"))
    out = []
    for i in range(rows.count()):
        links = rows.nth(i).get_by_role("link")
        if links.count():
            out.append(links.first.inner_text().strip())
    return out


@then("in the UI {alias:w} is not in the list")
def not_in_list(context, alias):
    S(context).eventually(lambda: row(context, alias).count() == 0, what=alias + " gone from the list")


@then("in the UI I am on the participant list")
def on_participant_list(context):
    S(context).eventually(lambda: on_list(context) and page(context).get_by_role(
        "heading", name=t("participants.list.title")).is_visible(), what="on the participant list")


# ---- disabled credential actions -------------------------------------------------------------------------------
REASONS = {"not finished": "participants.action.disabled.offboarding",
           "offboarded": "participants.action.disabled.offboarded"}


def padlock(where):
    out = []
    for key in ("participants.action.suspend", "participants.action.reactivate"):
        b = btn(where, t(key))
        for i in range(b.count()):
            out.append(b.nth(i))
    return out


def assert_disabled_with(loc, reason_text, what):
    assert is_disabled(loc), what + " is not disabled"
    desc = description(loc)
    assert reason_text in desc, f"{what}: reason {reason_text!r} not given (description {desc!r})"


@then('in the UI the row of {alias:w} offers Revoke and shows the Suspend and Re-activate control disabled with '
      'the reason "{reason:q}"')
def row_revoke_padlock(context, alias, reason):
    actions = cell(context, alias, "participants.list.column.actions")
    rv = btn(actions, t("participants.action.revoke"))
    assert rv.count() == 1 and not is_disabled(rv), "Revoke is not available"
    locks = padlock(actions)
    assert locks, "no Suspend or Re-activate control in the row"
    for b in locks:
        assert_disabled_with(b, t(REASONS[reason]), "Suspend/Re-activate")
    context.ui_reason_target = locks[0]


@then('in the UI the row of {alias:w} shows Revoke and the Suspend and Re-activate control disabled with the '
      'reason "{reason:q}"')
def row_all_disabled(context, alias, reason):
    actions = cell(context, alias, "participants.list.column.actions")
    rv = btn(actions, t("participants.action.revoke"))
    assert rv.count() == 1, "Revoke is not shown"
    assert_disabled_with(rv, t(REASONS[reason]), "Revoke")
    locks = padlock(actions)
    assert locks, "no Suspend or Re-activate control in the row"
    for b in locks:
        assert_disabled_with(b, t(REASONS[reason]), "Suspend/Re-activate")
    context.ui_reason_target = locks[0]


@then('in the UI the reason "{reason:q}" can be read on hover and on keyboard focus')
def reason_on_hover_focus(context, reason):
    pg = page(context)
    target = context.ui_reason_target
    text = t(REASONS[reason])
    tip = pg.get_by_role("tooltip").filter(has_text=text)
    target.hover()
    S(context).eventually(lambda: tip.count() > 0 and tip.first.is_visible(), what="reason on hover")
    pg.mouse.move(1, 1)
    pg.get_by_role("heading", name=t("participants.list.title")).click()
    S(context).wait(400)
    target.focus()
    S(context).eventually(lambda: tip.count() > 0 and tip.first.is_visible(), what="reason on keyboard focus")
    assert pg.evaluate("document.activeElement !== document.body"), "the disabled action cannot take focus"


@then('in the UI the detail page offers Revoke and shows Suspend, Re-activate and Renew disabled with the reason '
      '"{reason:q}"')
def detail_revoke_rest_disabled(context, reason):
    m = page(context).get_by_role("main")
    rv = btn(m, t("participants.action.revoke"))
    assert rv.count() >= 1 and not is_disabled(rv.first), "Revoke is not available on the detail page"
    detail_disabled(context, reason, m)


@then('in the UI the detail page shows Revoke, Suspend, Re-activate and Renew disabled with the reason '
      '"{reason:q}"')
def detail_all_disabled(context, reason):
    m = page(context).get_by_role("main")
    rv = btn(m, t("participants.action.revoke"))
    assert rv.count() >= 1, "Revoke is not shown on the detail page"
    for i in range(rv.count()):
        assert_disabled_with(rv.nth(i), t(REASONS[reason]), "Revoke")
    detail_disabled(context, reason, m)


def detail_disabled(context, reason, m):
    text = t(REASONS[reason])
    locks = padlock(m)
    assert locks, "no Suspend or Re-activate on the detail page"
    for b in locks:
        assert_disabled_with(b, text, "Suspend/Re-activate")
    renew = btn(m, "Renew")
    assert renew.count() >= 1, "no Renew on the detail page"
    for i in range(renew.count()):
        assert_disabled_with(renew.nth(i), text, "Renew")


# ---- filter ----------------------------------------------------------------------------------------------------
def listbox(context):
    return page(context).get_by_role("listbox", name=t("participants.filter.status.aria"))


def selected_labels(context):
    opts = listbox(context).get_by_role("option")
    return {opts.nth(i).inner_text().strip() for i in range(opts.count())
            if opts.nth(i).get_attribute("aria-selected") == "true"}


def filter_on(context, labels):
    ui = S(context)
    want = [x.strip() for x in labels.split(",") if x.strip()]
    if selected_labels(context) == set(want):
        return
    if selected_labels(context):
        since = time.time()
        btn(page(context), t("participants.filter.clear")).click()
        ui.eventually(lambda: fake(context).list_reads(since), what="list read after clearing")
        ui.wait(400)
    for i, label in enumerate(want):
        since = time.time()
        opt = listbox(context).get_by_role("option", name=label, exact=True)
        opt.click(modifiers=None if i == 0 else ["ControlOrMeta"])
        ui.eventually(lambda: fake(context).list_reads(since), what="list read after choosing " + label)
        ui.wait(400)
    context.ui_filter = {U.LABEL_STATUS[x] for x in want}


@step('in the UI I filter the list on "{labels:q}"')
def ui_filter(context, labels):
    filter_on(context, labels)


@step("in the UI I clear the filter")
def ui_clear_filter(context):
    since = time.time()
    btn(page(context), t("participants.filter.clear")).click()
    S(context).eventually(lambda: fake(context).list_reads(since), what="list read after clearing")
    S(context).wait(500)


def last_list_statuses(context):
    reads = fake(context).list_reads()
    return set(reads[-1]["query"].get("statuses", [])) if reads else None


@then('in the UI only participants with status "{labels:q}" are shown')
def only_status_shown(context, labels):
    want = {x.strip() for x in labels.split(",")}

    def chk():
        got = last_list_statuses(context)
        assert got == {U.LABEL_STATUS[x] for x in want}, f"the list was read with statuses {got}, not {want}"
        shown = set(statuses_shown(context))
        assert shown and shown <= want, f"rows show {shown}, expected only {want}"
        assert shown == want, f"rows show {shown}, expected every one of {want}"
        return True
    S(context).eventually(chk, what="only " + labels)


@then("in the UI participants of every status are shown")
def every_status_shown(context):
    def chk():
        assert not last_list_statuses(context), "the list is still read with a status filter"
        assert set(statuses_shown(context)) == {"Active", "Offboarding", "Offboarded"}, statuses_shown(context)
        return True
    S(context).eventually(chk, what="every status")


def page_control(context, number):
    pg = page(context)
    for role in ("button", "link"):
        loc = pg.get_by_role(role, name=re.compile(r"^(page\s*)?%d$" % number, re.I))
        if loc.count():
            return loc.first
    if number == 2:
        for role in ("button", "link"):
            loc = pg.get_by_role(role, name=re.compile(r"^next( page)?$", re.I))
            if loc.count():
                return loc.first
    raise AssertionError(f"no control to go to page {number} of the list")


def page_size(context):
    reads = fake(context).list_reads()
    q = reads[-1]["query"] if reads else {}
    return int((q.get("pageSize") or ["10"])[0])


def expected_slice(context, page_index, statuses):
    f = fake(context)
    size = page_size(context)
    items = [f.participants[i]["organization"] for i in f.order
             if i in f.participants and (not statuses or f.participants[i]["status"] in statuses)]
    return items[page_index * size:(page_index + 1) * size]


def shows_page(context, page_index, statuses):
    reads = fake(context).list_reads()
    q = reads[-1]["query"] if reads else {}
    if "page" in q:
        assert q["page"] == [str(page_index)], f"the list was read at page {q['page']}, not {page_index}"
    want = expected_slice(context, page_index, statuses)
    assert organisations_shown(context) == want, f"rows {organisations_shown(context)} are not page {page_index + 1}"
    return True


@step('in the UI I open the participant list filtered on "{labels:q}" at page {n:d}')
def ui_open_filtered_page(context, labels, n):
    open_list(context)
    filter_on(context, labels)
    since = time.time()
    page_control(context, n).click()
    S(context).eventually(lambda: fake(context).list_reads(since) or True)
    S(context).eventually(lambda: shows_page(context, n - 1, context.ui_filter), what="page %d" % n)


@step("in the UI I open a detail page and go back")
def ui_detail_and_back(context):
    context.ui_action_at = time.time()
    rows = page(context).get_by_role("row").filter(has=page(context).get_by_role("cell"))
    first = rows.first.get_by_role("link").first
    name = first.inner_text().strip()
    first.click()
    S(context).eventually(lambda: page(context).get_by_role("heading", name=name, exact=True).is_visible(),
                          what="detail page")
    page(context).get_by_role("link", name=t("participants.detail.back")).click()
    S(context).eventually(lambda: on_list(context), what="back on the list")
    S(context).wait(800)


@step("in the UI I open a dialog from the list and close it")
def ui_dialog_and_close(context):
    context.ui_action_at = time.time()
    pg = page(context)
    b = pg.get_by_role("button", name=re.compile(r"^(Off-board|Repeat the off-boarding of) "))
    b.first.click()
    S(context).eventually(lambda: dialog_open(context), what="dialog open")
    btn(dialog(context), t("offb.confirm.cancel")).click()
    S(context).eventually(lambda: not dialog_open(context), what="dialog closed")
    S(context).wait(800)


@step("in the UI I reload the page")
def ui_reload(context):
    context.ui_action_at = time.time()
    page(context).reload()
    wait_list_loaded(context, context.ui_action_at)


@then('in the UI the list is read again with the statuses "{statuses:q}" on page {n:d}')
def list_read_again(context, statuses, n):
    want = {x.strip() for x in statuses.split(",")}

    def chk():
        reads = fake(context).list_reads(context.ui_action_at)
        assert reads, "the list was not read again"
        got = set(reads[-1]["query"].get("statuses", []))
        assert got == want, f"read again with statuses {got}, not {want}"
        return shows_page(context, n - 1, want)
    S(context).eventually(chk, what="list read again")


@then("in the UI the list shows its first page")
def list_first_page(context):
    S(context).eventually(lambda: shows_page(context, 0, context.ui_filter), what="first page")


@step('in the UI I open the participant list from the address with "{param:q}"')
def ui_open_from_address(context, param):
    """The name of the address parameter is not decided; the step takes it from the address the UI writes after
    filtering (as a user who edits a saved link would) and puts the unknown status in its place."""
    _key, value = param.split("=", 1)
    open_list(context)
    filter_on(context, "Offboarded")
    url = page(context).url
    q = {k: v for k, v in [kv.split("=", 1) for kv in url.split("?", 1)[1].split("&")]} if "?" in url else {}
    keys = [k for k, v in q.items() if "OFFBOARDED" in v.upper()]
    assert keys, f"the filter is not kept in the page address (U9): {url}"
    context.ui_action_at = time.time()
    since = S(context).goto(U.LIST_ROUTE + "?" + keys[0] + "=" + value)
    wait_list_loaded(context, since)
    context.ui_bad_status = value


@then("in the UI the list is read with the known statuses only")
def read_known_only(context):
    reads = fake(context).list_reads(context.ui_action_at)
    assert reads, "the list was not read"
    for r in reads:
        bad = [s for s in r["query"].get("statuses", []) if s not in U.STATUS_LABEL]
        assert not bad, f"the list was read with the unknown status {bad}"


@then("in the UI I see a note that a status in the page address was not known")
def note_unknown_status(context):
    assert_text(context, t("participants.filter.invalidDropped"), where=lambda: main_text(context))


# ---- D1 checks -------------------------------------------------------------------------------------------------
@then("in the UI I see the confirmation dialog for {alias:w}")
def see_confirmation(context, alias):
    S(context).eventually(dialog_name_in(context, confirm_titles(context, alias)), what="confirmation dialog")
    assert_text(context, t("offb.confirm.participantId", participantId=pid_of(context, alias)))
    context.ui_dialog_at = time.time()


@then("in the UI no call to the Offboarding service has been made")
def no_call(context):
    wait_calls_settle(context, 1.0)
    posts = fake(context).posts(since=S(context).mark)
    assert not posts, f"calls were made: {[p['path'] for p in posts]}"


@then("in the UI no second call to the Offboarding service has been made before I confirm")
def no_second_call(context):
    wait_calls_settle(context, 1.0)
    posts = fake(context).posts(kind="offboard")
    assert len(posts) == 1, f"{len(posts)} off-boarding calls, expected only the first one"


@then("in the UI one POST /v1/participants/{{participantId}}/offboardings for {alias:w} was sent with that reason")
def one_post_with_reason(context, alias):
    S(context).eventually(lambda: fake(context).posts(pid=pid_of(context, alias), kind="offboard"), what="POST sent")
    wait_calls_settle(context, 1.5)
    posts = fake(context).posts(pid=pid_of(context, alias), kind="offboard")
    assert len(posts) == 1, f"{len(posts)} POSTs sent"
    assert (posts[0]["body"] or {}).get("reason") == context.ui_reason, f"reason sent: {posts[0]['body']}"


@then("in the UI one POST /v1/participants/{{participantId}}/offboardings for {alias:w} was sent")
def one_post(context, alias):
    S(context).eventually(lambda: fake(context).posts(pid=pid_of(context, alias), kind="offboard"), what="POST sent")
    wait_calls_settle(context, 1.5)
    posts = fake(context).posts(pid=pid_of(context, alias), kind="offboard")
    assert len(posts) == 1, f"{len(posts)} POSTs sent"


@then("in the UI I see the result of the attempt")
def see_result(context):
    wait_result(context)


@then("in the UI I see that the off-boarding of {alias:w} is running until the answer arrives")
def running_until_answer(context, alias):
    ui, f = S(context), fake(context)
    ui.eventually(running_shown(context, alias), what="running state")
    # while the answer is held the dialog keeps showing the running state
    while f.pending:
        due = min(p[1] for p in f.pending)
        assert due - time.time() < 80, "the answer is held longer than the 75 seconds the UI waits"
        running_shown(context, alias)()
        if time.time() >= due:
            f.release_due()
            break
        ui.page.wait_for_timeout(min(1000, max(50, int((due - time.time()) * 1000))))
    answered = f.answered_at or time.time()
    wait_result(context, alias, timeout=30)
    assert time.time() >= answered, "the result came before the answer"


@then("in the UI the confirm button is disabled and no call is made")
def confirm_disabled(context):
    d = dialog(context)
    b = None
    for name in (t("offb.confirm.submit"), t("offb.confirmRepeat.submit")):
        if btn(d, name).count():
            b = btn(d, name)
    assert b is not None, "no confirm button"
    assert is_disabled(b), "the confirm button is enabled"
    try:
        b.click(timeout=1500, force=True)
    except Exception:  # noqa: BLE001
        pass
    wait_calls_settle(context, 1.0)
    assert not fake(context).posts(kind="offboard"), "a call was made"


@then("in the UI I see the error text for the reason, linked to the field")
def reason_error_linked(context):
    d = dialog(context)
    err = t("offb.confirm.reason.error")
    S(context).eventually(lambda: err in d.inner_text(), what="reason error text")
    field = d.get_by_label(t("offb.confirm.reason.label"), exact=True)
    assert err in description(field), "the error text is not linked to the field (aria-describedby)"


@then("in the UI the reason field was empty when the dialog opened")
def reason_empty_at_open(context):
    assert context.ui_reason_at_open == "", f"the reason field held {context.ui_reason_at_open!r}"


@step("in the UI I press Escape, click outside the dialog, follow a link and use Back")
def escape_outside_link_back(context):
    ui, pg = S(context), page(context)
    context.ui_url_before = pg.url
    n_before = len(ui.dialogs)
    pg.keyboard.press("Escape")
    ui.wait(300)
    pg.mouse.click(3, 3)
    ui.wait(300)
    context.ui_open_after_escape_click = dialog_open(context)
    link = pg.locator('a[href*="%s"]' % pid_of(context)).first
    link.dispatch_event("click")
    ui.wait(700)
    context.ui_after_link = (pg.url, dialog_open(context), len(ui.dialogs) - n_before, inapp_warning(context))
    pg.evaluate("history.back()")
    ui.wait(700)
    context.ui_after_back = (pg.url, dialog_open(context), len(ui.dialogs) - n_before, inapp_warning(context))


def inapp_warning(context):
    try:
        return t("offb.running.leaveWarning") in page(context).locator("body").inner_text()
    except Exception:  # noqa: BLE001
        return False


@then("in the UI the dialog stays open and nothing is cancelled")
def stays_open(context):
    assert context.ui_open_after_escape_click, "Escape or a click outside closed the dialog"
    assert context.ui_after_link[1], "following a link closed the dialog"
    assert context.ui_after_back[1], "Back closed the dialog"
    S(context).eventually(running_shown(context), what="still running")
    assert page(context).url == context.ui_url_before, f"the page moved to {page(context).url}"
    assert fake(context).pending, "the call is no longer outstanding"
    assert len(fake(context).posts(kind="offboard")) == 1, "the call was sent again"


@then('in the UI I am asked whether to leave before the link and Back are followed, with the text "{key:q}"')
def asked_to_leave(context, key):
    text = t(key)
    msgs = [m for typ, m in S(context).dialogs if typ == "confirm"]
    asked_link = context.ui_after_link[2] >= 1 or context.ui_after_link[3]
    asked_back = context.ui_after_back[2] >= 2 or context.ui_after_back[3]
    assert asked_link, "no question before the link was followed"
    assert asked_back, "no question before Back was followed"
    if msgs:
        assert all(m == text for m in msgs), f"the question was {msgs}"


@then("in the UI the browser asks before a reload")
def asks_before_reload(context):
    ui, pg = S(context), page(context)
    try:
        pg.reload(timeout=3000)
    except Exception:  # noqa: BLE001  a dismissed beforeunload cancels the reload
        pass
    ui.wait(500)
    assert any(typ == "beforeunload" for typ, _m in ui.dialogs), "the browser did not ask before the reload"


# ---- keyboard and focus (P8) -----------------------------------------------------------------------------------
FOCUS_JS = """() => {
  window.__focusLog = [];
  document.addEventListener('focusin', e => {
    const d = document.querySelector('[role=dialog]');
    window.__focusLog.push({open: !!d, inDialog: !!(d && d.contains(e.target))});
  }, true);
}"""


def active(context):
    return page(context).evaluate("""() => { const el = document.activeElement; if (!el) return {};
        const d = document.querySelector('[role=dialog]');
        return {tag: el.tagName, role: el.getAttribute('role') || '', label: el.getAttribute('aria-label') || '',
                text: (el.textContent || '').trim().slice(0, 200), inDialog: !!(d && d.contains(el)),
                isDialog: !!(d && (el === d || (el.getAttribute('tabindex') === '-1' && !['BUTTON','A','TEXTAREA','INPUT','H1','H2','H3','H4','H5','H6'].includes(el.tagName))))}; }""")


def tab_to(context, pred, limit=150, what="element"):
    seen = []
    for _ in range(limit):
        page(context).keyboard.press("Tab")
        a = active(context)
        if pred(a):
            return a
        seen.append(a.get("tag", "") + ":" + (a.get("label") or a.get("text", ""))[:30] +
                    ("" if a.get("inDialog") else " (outside the dialog)"))
    raise AssertionError(f"could not reach the {what} with the keyboard; focus went over {seen[:12]}")


@step("in the UI I confirm the off-boarding of {alias:w} from the list with the keyboard only")
def keyboard_flow(context, alias):
    ui = S(context)
    pid = pid_of(context, alias)
    org = org_of(context, alias)
    body = U.attempt_body(pid, "COMPLETED", "OFFBOARDED", [U.check("ACTIVE_CONTRACTS", "PASSED"),
                                                          U.check("ACTIVE_RESOURCE_DESCRIPTIONS", "PASSED")])
    set_answer(context, "offboard", U.Answer(201, body, kind="hold"), alias, status_after="OFFBOARDED")
    open_list(context)
    page(context).evaluate(FOCUS_JS)
    name = t("participants.action.offboard.aria", organization=org)
    tab_to(context, lambda a: a.get("label") == name or a.get("text") == name, what="Off-board action")
    page(context).keyboard.press("Enter")
    ui.eventually(dialog_name_in(context, confirm_titles(context, alias)), what="confirmation dialog")
    tab_to(context, lambda a: a.get("inDialog") and (a.get("tag") == "TEXTAREA" or a.get("role") == "textbox"), limit=8, what="reason field")
    page(context).keyboard.type(VALID_REASON)
    tab_to(context, lambda a: a.get("inDialog") and a.get("tag") == "BUTTON" and a.get("text") == t("offb.confirm.submit"), limit=8, what="Off-board button")
    page(context).keyboard.press("Enter")
    ui.eventually(running_shown(context, alias), what="running state")
    ui.wait(300)
    context.ui_focus_running = active(context)
    fake(context).release_due(force=True)
    wait_result(context, alias)
    ui.eventually(lambda: active(context).get("text") == t("offb.result.completed.heading", organization=org),
                  timeout=5, what="focus on the result heading")
    context.ui_focus_result = active(context)
    tab_to(context, lambda a: a.get("tag") == "BUTTON" and a.get("text") == t("offb.result.close"), limit=40, what="Close button")
    page(context).keyboard.press("Enter")
    ui.eventually(lambda: not dialog_open(context), what="dialog closed")
    ui.wait(800)
    context.ui_focus_after = active(context)
    context.ui_focus_log = page(context).evaluate("window.__focusLog || []")


@then("in the UI focus is on the dialog while running and on the result heading when the result is shown")
def focus_running_result(context):
    a = context.ui_focus_running
    assert a.get("inDialog") and a.get("isDialog"), f"focus while running was on {a}"
    r = context.ui_focus_result
    assert r.get("tag", "").startswith("H") or r.get("role") == "heading", f"focus on the result was on {r}"


@then("in the UI after Close focus is on the organisation link of {alias:w} or on the list heading")
def focus_after_close(context, alias):
    a = context.ui_focus_after
    org = org_of(context, alias)
    ok = (a.get("tag") == "A" and a.get("text") == org) or \
         (a.get("tag", "").startswith("H") and a.get("text") == t("participants.list.title"))
    assert ok, f"focus after Close was on {a}"


@then("in the UI focus never left the dialog while it was open")
def focus_stayed(context):
    left = [e for e in context.ui_focus_log if e.get("open") and not e.get("inDialog")]
    assert not left, f"focus left the open dialog {len(left)} times"


# ---- D1 result and error texts ---------------------------------------------------------------------------------
@then('in the UI I see the text "{key:q}"')
def see_text_key(context, key):
    wait_result(context)
    assert_text(context, t(key, organization=org_of(context)))


@then("in the UI I see the stopped text")
def see_stopped(context):
    wait_result(context)
    assert_text(context, t("offb.result.stopped.heading"))
    assert_text(context, t("offb.result.stopped.body", organization=org_of(context)))


@then("in the UI I see that the contract check failed with {n:d} active items")
def contract_failed(context, n):
    txt = check_item(context, "ACTIVE_CONTRACTS")
    assert t("offb.result.outcome.FAILED", activeCount=n) in txt, txt


@then("in the UI I see that the contract check could not be performed")
def contract_not_possible(context):
    wait_result(context)
    txt = check_item(context, "ACTIVE_CONTRACTS")
    assert t("offb.result.outcome.NOT_POSSIBLE") in txt, txt
    assert t_failed_prefix() not in txt, "shown as failed"
    assert_text(context, t("offb.result.outcome.NOT_POSSIBLE.help.ACTIVE_CONTRACTS"))


def t_failed_prefix():
    return U.t_prefix("offb.result.outcome.FAILED")


@then("in the UI I see both failed checks with their activeCount")
def both_failed(context):
    wait_result(context)
    assert t("offb.result.outcome.FAILED", activeCount=2) in check_item(context, "ACTIVE_CONTRACTS")
    assert t("offb.result.outcome.FAILED", activeCount=3) in check_item(context, "ACTIVE_RESOURCE_DESCRIPTIONS")


@then("in the UI I see the interrupted text")
def see_interrupted(context):
    wait_result(context)
    assert_text(context, t("offb.result.interrupted.heading"))
    assert_text(context, t("offb.result.interrupted.body", organization=org_of(context)))


@then("in the UI the resource description check is not shown as failed or as not possible")
def rd_not_applicable(context):
    wait_result(context)
    txt = check_item(context, "ACTIVE_RESOURCE_DESCRIPTIONS")
    assert t("offb.result.outcome.NOT_APPLICABLE") in txt, txt
    assert t_failed_prefix() not in txt and t("offb.result.outcome.NOT_POSSIBLE") not in txt, txt


@then("in the UI I see that no e-mail was sent and that I must inform P another way")
def no_address(context):
    wait_result(context)
    assert_text(context, t("offb.result.notification.NO_ADDRESS"))


@then("in the UI I see how many credentials were revoked and how many accounts were disabled")
def counts(context):
    a = context.ui_attempt
    assert_text(context, t("offb.result.revokedCredentials", revokedCredentials=a["revokedCredentials"]))
    assert_text(context, t("offb.result.disabledAccounts", disabledAccounts=a["disabledAccounts"]))


ADVICE = {"inform": ["offb.result.stopped.next.failed"], "wait and retry": ["offb.result.stopped.next.notPossible"],
          "both": ["offb.result.stopped.next.failed", "offb.result.stopped.next.notPossible"]}


@then('in the UI I see the advice "{advice:q}"')
def see_advice(context, advice):
    wait_result(context)
    for key in ADVICE[advice]:
        assert_text(context, t(key))


@then('in the UI no other advice text than "{advice:q}" is shown')
def no_other_advice(context, advice):
    for key in {"offb.result.stopped.next.failed", "offb.result.stopped.next.notPossible"} - set(ADVICE[advice]):
        assert_no_text(context, t(key))


def error_shown(context, key, **kw):
    if getattr(context, "ui_error_op", "offboard") in ("confirm", "cancel"):
        # D2 errors (P5): shown in the D2 dialog or in D1; SCREENS.md does not fix the title
        org = org_of(context)
        S(context).eventually(dialog_name_in(context, {t("offb.result.title", organization=org),
                                                       t("offb.forced.review.title", organization=org)}),
                              what="error state")
    else:
        wait_result(context)
    assert_text(context, t("offb.error.heading"))
    assert_text(context, t(key, organization=org_of(context), **kw))


@then("in the UI I see an error text that the off-boarding is not allowed for {alias:w}")
def err_not_allowed(context, alias):
    error_shown(context, "offb.error.invalidState")


@then("in the UI I see an error text that another off-boarding of {alias:w} is running")
def err_in_use(context, alias):
    error_shown(context, "offb.error.resourceInUse")


@then("in the UI the call was not sent again")
def not_sent_again(context):
    wait_calls_settle(context, 3.0)
    op = getattr(context, "ui_error_op", "offboard")
    posts = fake(context).posts(kind=op)
    assert len(posts) == 1, f"{len(posts)} calls of {op}, expected exactly one"


ERROR_BY_CODE = {403: "offb.error.accessDenied", 404: "offb.error.resourceNotFound",
                 500: "offb.error.internalError", 503: "offb.error.dependencyUnavailable"}


@then("in the UI I see the error text for {code:d}")
def err_for_code(context, code):
    error_shown(context, ERROR_BY_CODE[code])


@then('in the UI I see the error text for "{answer:q}"')
def err_for_answer(context, answer):
    op = getattr(context, "ui_error_op", "offboard")
    if op in ("confirm", "cancel"):
        key = {"sameOperator": "offb.error.sameOperator", "invalidState": "offb.error.invalidState.forcedNotPending",
               "resourceInUse": "offb.error.resourceInUse.forced"}[answer]
    else:
        key = {"400 invalidInput": "offb.error.invalidInput", "406 notAcceptable": "offb.error.notAcceptable",
               "418 no problem": "offb.error.unknown", "400 unknownType": "offb.error.unknown"}[answer]
    error_shown(context, key)


@then("in the UI I see the text that my session has ended, without a status line for {alias:w}")
def err_session(context, alias):
    error_shown(context, "offb.error.authenticationRequired")
    assert U.t_prefix("offb.result.statusNow") not in dialog_text(context), "a status line is shown"


@then("in the UI closing it leads to the login")
def close_to_login(context):
    pg = page(context)
    navigations = []
    # the login of the identity provider (E101): a navigation request to its authorization endpoint. With the
    # Keycloak session cookie still set, Keycloak may answer at once, so the form itself need not be shown.
    pg.on("request", lambda r: navigations.append(r.url) if r.is_navigation_request() else None)
    btn(dialog(context), t("offb.result.close")).click()
    auth = U.issuer() + "/protocol/openid-connect/auth"
    S(context).eventually(lambda: any(u.startswith(auth) for u in navigations + [pg.url]),
                          what="the login of the identity provider")


@then("in the UI I see the text that no answer was received")
def err_no_answer(context):
    wait_result(context, timeout=100)
    error_shown(context, "offb.error.noAnswer")


@then('in the UI I see the invalid-state text for "{read:q}", not the problem detail')
def err_invalid_state_for(context, read):
    key = {"OFFBOARDED": "offb.error.invalidState.offboarded", "isAuthority true": "offb.error.invalidState.authority",
           "ACTIVE": "offb.error.invalidState"}[read]
    error_shown(context, key)
    assert context.ui_problem["detail"] not in dialog_text(context), "the problem detail is shown"


# ---- forced off-boarding ---------------------------------------------------------------------------------------
@then('in the UI the action Request forced off-boarding is {offered} next to Close')
def request_forced_offered(context, offered):
    wait_result(context)
    d = dialog(context)
    assert btn(d, t("offb.result.close")).count() == 1, "no Close"
    n = btn(d, t("offb.result.requestForced")).count()
    if offered == "offered":
        assert n == 1, "Request forced off-boarding is not offered"
        assert_text(context, t("offb.result.stopped.forcedHint"))
    else:
        assert n == 0, "Request forced off-boarding is offered"
        assert_no_text(context, t("offb.result.stopped.forcedHint"))


@step("in the UI I choose Request forced off-boarding for {alias:w}")
def choose_request_forced(context, alias):
    pid = pid_of(context, alias)
    if not dialog_open(context):
        if ("offboard", pid) not in fake(context).answers:
            answer_201(context, "STOPPED", "ACTIVE", [U.check("ACTIVE_CONTRACTS", "NOT_POSSIBLE"),
                                                      U.check("ACTIVE_RESOURCE_DESCRIPTIONS", "NOT_APPLICABLE")],
                       alias, revoked=0, disabled=0, notification="NOT_APPLICABLE")
        open_confirmation(context, alias)
        submit_confirmation(context, VALID_REASON, alias)
        wait_result(context, alias)
    S(context).mark = time.time()
    btn(dialog(context), t("offb.result.requestForced")).click()
    S(context).eventually(dialog_name_in(context, {t("offb.forced.request.title", organization=org_of(context, alias))}),
                          what="request dialog")


@then("in the UI the request dialog shows the checks that could not be performed and the reason rule")
def request_dialog_content(context):
    text = dialog_text(context)
    for s in (t("offb.result.check.ACTIVE_CONTRACTS"), t("offb.result.outcome.NOT_POSSIBLE"),
              t("offb.forced.request.fourEyes"), t("offb.forced.request.reason.label"),
              t("offb.forced.request.reason.help")):
        assert s in text, f"{s!r} not in the request dialog"


def send_request_button(context):
    return btn(dialog(context), t("offb.forced.request.submit"))


@then("in the UI Send request stays disabled until the reason is valid")
def send_disabled_until_valid(context):
    field = dialog(context).get_by_label(t("offb.forced.request.reason.label"), exact=True)
    assert is_disabled(send_request_button(context)), "Send request is enabled with an empty reason"
    field.fill("too short")
    S(context).wait(300)
    assert is_disabled(send_request_button(context)), "Send request is enabled with a short reason"
    field.fill(" " * 30)
    S(context).wait(300)
    assert is_disabled(send_request_button(context)), "Send request is enabled with spaces only"
    field.fill(VALID_REASON)
    S(context).eventually(lambda: not is_disabled(send_request_button(context)), what="Send request enabled")
    assert not fake(context).posts(since=S(context).mark), "a call was made before Send request"


@step("in the UI I give a valid reason and send the request")
def send_request(context):
    dialog(context).get_by_label(t("offb.forced.request.reason.label"), exact=True).fill(VALID_REASON)
    S(context).eventually(lambda: not is_disabled(send_request_button(context)), what="Send request enabled")
    send_request_button(context).click()


@then("in the UI one createForcedOffboardingRequest for {alias:w} was sent")
def one_create(context, alias):
    S(context).eventually(lambda: fake(context).posts(kind="create"), what="request sent")
    wait_calls_settle(context, 1.5)
    posts = fake(context).posts(pid=pid_of(context, alias), kind="create")
    assert len(posts) == 1, f"{len(posts)} requests sent"
    assert (posts[0]["body"] or {}).get("reason") == VALID_REASON, posts[0]["body"]


@then("in the UI I see that the request waits for a second operator, until its expiry")
def request_waits(context):
    assert_text(context, t("offb.forced.pending.heading"))
    before, after = t("offb.forced.pending.body").split("{expiresAt}")
    assert_text(context, before.strip())
    assert_text(context, after.strip(". ").strip())


@then("in the UI the status field shows that a forced off-boarding waits for confirmation")
def forced_pending_shown(context):
    assert_text(context, t("participants.status.forcedPending"), where=lambda: main_text(context))


@then("in the UI the detail page offers Review forced off-boarding and not the Off-board action")
def detail_review(context):
    m = page(context).get_by_role("main")
    S(context).eventually(lambda: review_button(context, m).count() == 1, what="Review forced off-boarding")
    assert offboard_button(context, m).count() == 0, "Off-board is offered"


@then("in the UI the row of {alias:w} shows no marker for the pending forced request")
def row_no_marker(context, alias):
    r = scope(context, alias)
    txt = r.inner_text()
    assert t("participants.status.forcedPending") not in txt, "the row shows the pending request"
    assert review_button(context, r, alias).count() == 0, "the row offers Review forced off-boarding"


@step("in the UI I choose Review forced off-boarding for {alias:w}")
def choose_review(context, alias):
    open_detail(context, alias)
    m = page(context).get_by_role("main")
    S(context).eventually(lambda: review_button(context, m, alias).count() == 1, what="Review forced off-boarding")
    S(context).mark = time.time()
    review_button(context, m, alias).click()
    S(context).eventually(dialog_name_in(context, {t("offb.forced.review.title", organization=org_of(context, alias))}),
                          what="review dialog")


def requester_shown(text, forced):
    return "operator1" in text or forced["requestedBy"] in text


@then("in the UI the review dialog shows the requester, the time, the reason, the expiry and the checks")
def review_content(context):
    text = dialog_text(context)
    f = context.ui_forced
    assert requester_shown(text, f), "the requester is not shown"
    mid = t("offb.forced.review.intro").split("{requestedBy}")[1].split("{requestedAt}")[0]
    assert mid.strip() in text, "the time of the request is not shown"
    assert t("offb.forced.reason", reason=f["reason"]) in text, "the reason is not shown"
    assert U.t_prefix("offb.forced.review.expires").strip() in text, "the expiry is not shown"
    assert t("offb.result.check.ACTIVE_CONTRACTS") in text and t("offb.result.outcome.NOT_POSSIBLE") in text, \
        "the checks that could not be performed are not shown"


@step("in the UI I confirm the forced off-boarding")
def confirm_forced(context):
    pid = pid_of(context)
    if ("confirm", pid) not in fake(context).answers:
        body = U.attempt_body(pid, "FORCED", "OFFBOARDED", [U.check("ACTIVE_CONTRACTS", "NOT_POSSIBLE"),
                                                           U.check("ACTIVE_RESOURCE_DESCRIPTIONS", "PASSED")])
        set_answer(context, "confirm", U.Answer(201, body, delay=3), "P", status_after="OFFBOARDED")
    b = btn(dialog(context), t("offb.forced.review.confirm"))
    S(context).eventually(lambda: b.count() == 1, what="Confirm forced off-boarding")
    b.click()


@then("in the UI one confirmForcedOffboardingRequest for {alias:w} was sent")
def one_confirm(context, alias):
    S(context).eventually(lambda: fake(context).posts(kind="confirm"), what="confirmation sent")
    posts = fake(context).posts(pid=pid_of(context, alias), kind="confirm")
    assert len(posts) == 1, f"{len(posts)} confirmations sent"
    assert context.ui_forced["id"] in posts[0]["path"], "the confirmation is not for the pending request"


@step('in the UI I choose "{button:q}" in the review dialog')
def choose_in_review(context, button):
    btn(dialog(context), button).click()
    S(context).wait(1500)


@then('in the UI the calls sent are "{calls:q}"')
def calls_sent(context, calls):
    wait_calls_settle(context, 1.0)
    posts = fake(context).posts(since=S(context).mark)
    if calls == "none":
        assert not posts, f"calls were sent: {[p['path'] for p in posts]}"
    else:
        assert len(posts) == 1 and posts[0]["path"].endswith("/cancellation"), \
            f"calls sent: {[p['path'] for p in posts]}"
        assert context.ui_forced["id"] in posts[0]["path"]


@then("in the UI the review dialog says that another operator must confirm and has no confirm button")
def own_review(context):
    assert_text(context, t("offb.forced.review.ownRequest"))
    assert btn(dialog(context), t("offb.forced.review.confirm")).count() == 0, "a confirm button is shown"


@then("in the UI I can cancel my request or close the dialog")
def can_cancel_or_close(context):
    d = dialog(context)
    for name in (t("offb.forced.review.cancelRequest"), t("offb.result.close")):
        b = btn(d, name)
        assert b.count() == 1 and not is_disabled(b), f"{name} is not offered"


@then("in the UI I see the forced result with reason, requester, confirmer, checks, counts and e-mail state")
def forced_result(context):
    wait_result(context)
    a = context.ui_attempt
    text = dialog_text(context)
    org = org_of(context)
    for s in (t("offb.result.forced.heading", organization=org), t("offb.result.forced.body"),
              t("offb.forced.reason", reason=a["forcedRequest"]["reason"]), U.t_prefix("offb.forced.requestedBy"),
              U.t_prefix("offb.forced.confirmedBy"), t("offb.result.checks.heading"),
              t("offb.result.check.ACTIVE_CONTRACTS"), t("offb.result.outcome.NOT_POSSIBLE"),
              t("offb.result.revokedCredentials", revokedCredentials=a["revokedCredentials"]),
              t("offb.result.disabledAccounts", disabledAccounts=a["disabledAccounts"]),
              t("offb.result.notification.label"), t("offb.result.notification.QUEUED")):
        assert s in text, f"{s!r} not in the forced result"
    assert "operator1" in text or a["forcedRequest"]["requestedBy"] in text, "the requester is not named"
    assert "operator2" in text or a["forcedRequest"]["confirmedBy"] in text, "the confirmer is not named"


# ---- accessibility (WCAG 2.1 AA, NFR-10) -----------------------------------------------------------------------
@step("in the UI the confirmation dialog for {alias:w} is open")
def a11y_dialog_open(context, alias):
    open_confirmation(context, alias)


@step("in the UI the result of a stopped off-boarding of {alias:w} is shown")
def a11y_result_open(context, alias):
    answer_201(context, "STOPPED", "ACTIVE", [U.check("ACTIVE_CONTRACTS", "NOT_POSSIBLE"),
                                              U.check("ACTIVE_RESOURCE_DESCRIPTIONS", "FAILED", 2)], alias,
               revoked=0, disabled=0, notification="NOT_APPLICABLE")
    open_confirmation(context, alias)
    submit_confirmation(context, VALID_REASON, alias)
    wait_result(context, alias)


@then('in the UI axe finds no WCAG 2.1 AA violation on the "{name:q}" page')
def axe_check(context, name):
    from axe_playwright_python.sync_playwright import Axe
    S(context).wait(500)
    results = Axe().run(page(context), options={"runOnly": {"type": "tag",
                                                            "values": ["wcag2a", "wcag2aa", "wcag21a", "wcag21aa"]}})
    data = results.response
    violations = data.get("violations", [])
    out_dir = os.path.join(os.path.dirname(__file__), "..", "..", "reports", "a11y")
    os.makedirs(out_dir, exist_ok=True)
    slug = re.sub(r"[^a-z0-9]+", "-", name.lower()).strip("-")
    with open(os.path.join(out_dir, slug + ".json"), "w", encoding="utf-8") as fh:
        json.dump({"page": name, "url": page(context).url, "violations": violations,
                   "passes": len(data.get("passes", []))}, fh, indent=1)
    summary = [f"{v['id']} ({v.get('impact')}, {len(v.get('nodes', []))} nodes): {v.get('help')}" for v in violations]
    for line in summary:
        print("axe:", name, line)
    assert not violations, f"{len(violations)} WCAG 2.1 AA violations on {name}: " + "; ".join(summary)
