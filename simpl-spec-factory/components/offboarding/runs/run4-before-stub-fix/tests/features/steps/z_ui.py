"""Browser steps of the @ui scenarios (feature 13) and the @a11y scenarios (feature 14).

Every step line starts with [UI]. One dispatcher finds the function of a step by its exact text, so a scenario line
without a function is reported by name. The functions use harness/ui.py; everything on screen is found by the texts of
specs/ux/texts.json.
"""
import json
import re
import time

from behave import step, use_step_matcher

from harness import config, tokens
from harness.ui import (UI, T, REASON, LIST_PATH, UI_URL, status_name, attempt_body, check, problem_body)
from harness.world import stubs

use_step_matcher("re")
R = {}


def ui_step(*texts):
    def deco(fn):
        for t in texts:
            assert t not in R, "step text defined twice: %s" % t
            R[t] = fn
        return fn
    return deco


@step(r"\[UI\] (.*)")
def dispatch(ctx, text):
    fn = R.get(text)
    if fn is None:
        raise NotImplementedError("no browser step for: [UI] %s" % text)
    return fn(ctx)


use_step_matcher("parse")

AC, RD = "ACTIVE_CONTRACTS", "ACTIVE_RESOURCE_DESCRIPTIONS"
PASSED_CHECKS = [check(AC, "PASSED"), check(RD, "NOT_APPLICABLE")]


# ----------------------------------------------------------------------------------------------- helpers
def login_as(ctx, user):
    if ctx.ui.user != user:
        ctx.ui.fresh(user)


def complete_with_mock(u, p=None, checks=None, notification="SENT"):
    p = p or u.P
    u.set_status(p, "OFFBOARDED")
    u.answer(201, attempt_body(p, "COMPLETED", PASSED_CHECKS if checks is None else checks, "OFFBOARDED", revoked=1, notification=notification))


def stopped_with_mock(u, checks, p=None, status="ACTIVE"):
    p = p or u.P
    u.answer(201, attempt_body(p, "STOPPED", checks, status))


def interrupted_with_mock(u, p=None):
    p = p or u.P
    u.set_status(p, "OFFBOARDING")
    u.answer(201, attempt_body(p, "INTERRUPTED", PASSED_CHECKS, "OFFBOARDING", revoked=1, failed_rev=1))


def dlg_see(u, text, timeout=15000, what=None):
    u.must_see(text, u.dlg.first, timeout, what)


def dlg_not_see(u, text, wait=1000):
    u.must_not_see(text, u.dlg.first, wait)


def in_dialog_state(u, heading_text):
    dlg_see(u, heading_text)


def attempt_for(ctx, **kw):
    """Shared set-up: a participant P, the confirmation sent, the call held."""
    u = ctx.ui
    p = u.new_p(**kw)
    u.start_attempt(p)
    return p


def position_row(loc):
    box = loc.bounding_box()
    assert box, "an action is not laid out"
    return box["y"] + box["height"] / 2


def check_row_has(u, check_key, outcome_text):
    """The check name and its outcome text are in the dialog."""
    dlg_see(u, T("offb.result.check." + check_key), what="name of the check")
    dlg_see(u, outcome_text, what="outcome of the check")


def pending_count(u, what="offboardings"):
    return len(u.posts(what))


def fail_if(problems):
    assert not problems, "; ".join(problems)


# ----------------------------------------------------------------------------------------------- login steps
@ui_step("I am logged in as a Governance Authority Representative with role IATTR_M",
         "I am logged in with role IATTR_M")
def s_login_operator(ctx):
    login_as(ctx, "operator1")


@ui_step("I am logged in with a role that may read the participant list")
def s_login_reader(ctx):
    login_as(ctx, "notary1")


@ui_step("I am logged in with role IATTR_M and view an ACTIVE participant P")
def s_login_view_active(ctx):
    login_as(ctx, "operator1")
    u = ctx.ui
    u.new_p()
    u.show_list()


@ui_step("I view the participant list")
def s_view_list(ctx):
    ctx.ui.want = "list"


@ui_step("I view the participant list or a participant's detail page")
def s_view_either(ctx):
    ctx.ui.want = "both"


# ----------------------------------------------------------------------------------------------- OFFB-18
@ui_step("a participant in the list has status ACTIVE and isAuthority false")
def s_active_in_list(ctx):
    u = ctx.ui
    u.new_p()
    u.show_list()


@ui_step("I see the Off-board action for that participant next to the revoke and suspend actions")
def s_offboard_next_to_list(ctx):
    u = ctx.ui
    p = u.P
    row = u.row(p)
    assert row.count() == 1, "the list shows no row for P (%s). Screen: %s" % (p.org, u.screen_text()[:400])
    off = u.action(p, "offboard")
    rev = row.get_by_role("button", name=re.compile(r"^Revoke"))
    sus = row.get_by_role("button", name=re.compile(r"^Suspend"))
    for name, loc in (("Off-board", off), ("Revoke", rev), ("Suspend", sus)):
        assert loc.count() >= 1 and loc.first.is_visible(), "the row of P shows no %s action. Row: %s" % (name, row.inner_text())
    assert off.first.inner_text().strip() == T("participants.action.offboard"), "the visible label of the action is %r" % off.first.inner_text()


@ui_step("I open the detail page of an ACTIVE participant")
def s_open_detail_active(ctx):
    u = ctx.ui
    u.new_p()
    u.want = "detail"
    u.show_detail(u.P)


@ui_step("I see the Off-board action next to the revoke and suspend actions")
def s_offboard_next_to_detail(ctx):
    u = ctx.ui
    p = u.P
    off = u.action(p, "offboard")
    rev = u.page.get_by_role("button", name=re.compile(r"^Revoke")).first
    sus = u.page.get_by_role("button", name=re.compile(r"^Suspend")).first
    for name, loc in (("Off-board", off), ("Revoke", rev), ("Suspend", sus)):
        assert loc.count() >= 1 and loc.first.is_visible(), "the detail page shows no %s action. Screen: %s" % (name, u.screen_text()[:500])
    ys = [position_row(x.first) for x in (off, rev, sus)]
    assert max(ys) - min(ys) < 40, "the three actions are not on one line (heights %s)" % ys


@ui_step("I choose the Off-board action")
def s_choose_offboard(ctx):
    u = ctx.ui
    u.calls = []
    u.open_action(u.P, "offboard")


@ui_step("I see the confirmation dialog for the off-boarding of P")
def s_see_confirm(ctx):
    u = ctx.ui
    dlg_see(u, T("offb.confirm.title", organization=u.P.org))
    dlg_see(u, T("offb.confirm.participantId", participantId=u.P.pid))


@ui_step("no call to the Offboarding service has been made yet")
def s_no_call_yet(ctx):
    u = ctx.ui
    u.page.wait_for_timeout(800)
    assert not u.service_writes(), "calls with a body were sent before the confirmation: %s" % u.service_writes()


@ui_step("the confirmation dialog for participant P is shown")
def s_given_confirm_shown(ctx):
    u = ctx.ui
    u.new_p()
    u.show_list()
    u.calls = []
    u.open_action(u.P, "offboard")


@ui_step('I give the reason "Participant asked to leave the data space, case GA-2026-114." and confirm')
def s_give_reason_confirm(ctx):
    u = ctx.ui
    u.submit_confirmation(False, REASON)


@ui_step("the UI sends one POST /v1/participants/{participantId}/offboardings for P with that reason")
def s_one_post(ctx):
    u = ctx.ui
    pend = u.wait_pending()
    u.page.wait_for_timeout(1500)
    posts = u.posts("offboardings")
    assert len(posts) == 1, "the UI sent %d POST calls to the offboardings of P, not one: %s" % (len(posts), [c["url"] for c in posts])
    path = re.sub(r"^https?://[^/]+", "", posts[0]["url"]).split("?")[0]
    assert path.endswith("/v1/participants/%s/offboardings" % u.P.pid), "the POST went to %s" % path
    body = json.loads(posts[0]["post"] or "null")
    assert body == {"reason": REASON}, "the POST body is %r, not the reason typed" % (body,)


@ui_step("when the answer arrives I see the result as described in OFFB-19")
def s_answer_arrives(ctx):
    """The held call goes on to the real service: its answer must be a 201 and the UI must show that result."""
    u = ctx.ui
    u.send_real()
    assert u.last_status == 201, "the real service answered %s to the call of the UI (token and body of the UI): %s" % (u.last_status, json.dumps(u.last_answer)[:300])
    result = u.last_answer["result"]
    heading = {"COMPLETED": T("offb.result.completed.heading", organization=u.P.org), "STOPPED": T("offb.result.stopped.heading"),
               "INTERRUPTED": T("offb.result.interrupted.heading"), "FORCED": T("offb.result.forced.heading", organization=u.P.org)}[result]
    dlg_see(u, heading, 80000, "result %s of the real service" % result)


@ui_step("I cancel it")
def s_cancel(ctx):
    u = ctx.ui
    u.calls = []
    u.dlg.get_by_role("button", name=T("offb.confirm.cancel"), exact=True).click()
    u.dlg.first.wait_for(state="hidden")


@ui_step("no call to the Offboarding service is made")
def s_no_call(ctx):
    u = ctx.ui
    u.page.wait_for_timeout(800)
    assert not u.service_writes(), "calls with a body were sent: %s" % u.service_writes()
    assert u.pending is None, "a call to the Offboarding service is waiting"


@ui_step("P is shown with its unchanged status")
def s_unchanged_status(ctx):
    u = ctx.ui
    row = u.row(u.P)
    assert status_name("ACTIVE") in row.inner_text(), "P is not shown as Active: %s" % row.inner_text()


@ui_step("the participant is OFFBOARDED, has isAuthority true or no isAuthority in the answer, or I am logged in without role IATTR_M")
def s_not_offered_when(ctx):
    u = ctx.ui
    problems = []
    variants = [
        ("OFFBOARDED", dict(status="OFFBOARDED"), "operator1"),
        ("isAuthority true", dict(authority=True), "operator1"),
        ("no isAuthority", dict(no_authority_field=True), "operator1"),
        ("no role IATTR_M", dict(), "notary1"),
    ]
    for label, kw, user in variants:
        if u.user != user:
            u.fresh(user)
        p = u.new_p(name="V", **kw)
        for where in ("list", "detail"):
            if where == "list":
                u.show_list()
                scope = u.row(p)
                assert scope.count() == 1, "(%s) the list shows no row for the participant" % label
            else:
                u.show_detail(p)
                scope = u.page
            n = scope.get_by_role("button", name=re.compile(r"^Off-board")).count()
            if n:
                problems.append("Off-board is offered on the %s for a participant: %s" % (where, label))
    ctx.ui.obs["notoffered"] = problems


@ui_step("the Off-board action is not offered for it")
def s_not_offered(ctx):
    fail_if(ctx.ui.obs["notoffered"])


@ui_step("I view a participant with status OFFBOARDING in the list or on its detail page")
def s_view_offboarding(ctx):
    u = ctx.ui
    u.new_p("OFFBOARDING")
    u.show_list()


@ui_step("the repeat off-boarding action is offered for it instead of the Off-board action")
def s_repeat_offered(ctx):
    u = ctx.ui
    p = u.P
    for where in ("list", "detail"):
        if where == "list":
            u.show_list()
            scope = u.row(p)
        else:
            u.show_detail(p)
            scope = u.page
        assert u.action(p, "repeatOffboard").count() == 1, "no repeat action on the %s. Screen: %s" % (where, u.screen_text()[:400])
        assert scope.get_by_role("button", name=re.compile(r"^Off-board")).count() == 0, "Off-board is offered next to the repeat action on the %s" % where
        assert u.action(p, "repeatOffboard").first.inner_text().strip() == T("participants.action.repeatOffboard")


@ui_step("I have confirmed the off-boarding of participant P")
def s_confirmed(ctx):
    attempt_for(ctx)


@ui_step("the answer has not yet arrived")
def s_not_arrived(ctx):
    ctx.ui.page.wait_for_timeout(500)


@ui_step("I see that the off-boarding of P is running, until the answer arrives or the 75 seconds have passed")
def s_running(ctx):
    u = ctx.ui
    dlg_see(u, T("offb.running.title", organization=u.P.org))
    dlg_see(u, T("offb.running.body"))
    u.page.wait_for_timeout(4000)
    dlg_see(u, T("offb.running.title", organization=u.P.org), 1000, "still running after 4 seconds")
    complete_with_mock(u)
    dlg_see(u, T("offb.result.completed.heading", organization=u.P.org))
    dlg_not_see(u, T("offb.running.body"), 300)


@ui_step("the confirmation dialog or the repeat confirmation dialog for participant P is shown")
def s_reason_dialogs(ctx):
    u = ctx.ui
    u.new_p(name="P")
    u.new_p("OFFBOARDING", name="Q")
    u.obs["conf_p"], u.obs["rep_p"] = u.parts[u.order[0]], u.parts[u.order[1]]
    u.show_list()
    u.calls = []
    u.open_action(u.obs["conf_p"], "offboard")


def reason_variants(u, repeat):
    out = []
    label = T("offb.confirm.reason.label")
    submit = T("offb.confirmRepeat.submit" if repeat else "offb.confirm.submit")
    for name, text in (("empty", ""), ("short", "too short"), ("spaces", " " * 30)):
        box = u.dlg.get_by_label(label)
        box.fill(text)
        box.blur()
        u.page.wait_for_timeout(400)
        btn = u.dlg.get_by_role("button", name=submit, exact=True)
        rec = {"variant": name, "disabled": btn.is_disabled()}
        err = u.dlg.get_by_text(T("offb.confirm.reason.error"), exact=False).first
        rec["error_visible"] = err.is_visible()
        ids = (box.get_attribute("aria-describedby") or "").split()
        linked = False
        for i in ids:
            el = u.page.locator("[id='%s']" % i)
            if el.count() and T("offb.confirm.reason.error") in (el.first.inner_text() or ""):
                linked = True
        rec["linked"] = linked
        out.append(rec)
    return out


@ui_step("the reason field is empty, holds fewer than 20 characters or only spaces")
def s_reason_invalid(ctx):
    u = ctx.ui
    u.calls = []
    u.obs["variants"] = reason_variants(u, False)
    u.dlg.get_by_role("button", name=T("offb.confirm.cancel"), exact=True).click()
    u.dlg.first.wait_for(state="hidden")
    u.open_action(u.obs["rep_p"], "repeatOffboard")
    u.obs["variants_repeat"] = reason_variants(u, True)
    # the repeat confirmation is empty, also after a reason was typed earlier
    u.dlg.get_by_label(T("offb.confirm.reason.label")).fill(REASON)
    u.dlg.get_by_role("button", name=T("offb.confirm.cancel"), exact=True).click()
    u.dlg.first.wait_for(state="hidden")
    u.open_action(u.obs["rep_p"], "repeatOffboard")
    u.obs["repeat_value"] = u.dlg.get_by_label(T("offb.confirm.reason.label")).input_value()


@ui_step("the confirm button is disabled and no call is made")
def s_confirm_disabled(ctx):
    u = ctx.ui
    bad = [("confirmation " if i == 0 else "repeat ") + r["variant"] for i, grp in enumerate((u.obs["variants"], u.obs["variants_repeat"])) for r in grp if not r["disabled"]]
    assert not bad, "the confirm button is enabled for an invalid reason: %s" % bad
    assert not u.service_writes(), "a call was made with an invalid reason: %s" % u.service_writes()


@ui_step("when I leave the field, I see the error text for the reason next to it, linked to the field for screen readers")
def s_reason_error(ctx):
    u = ctx.ui
    problems = []
    for i, grp in enumerate((u.obs["variants"], u.obs["variants_repeat"])):
        for r in grp:
            tag = ("confirmation " if i == 0 else "repeat ") + r["variant"]
            if not r["error_visible"]:
                problems.append("no error text after leaving the field (%s)" % tag)
            elif not r["linked"]:
                problems.append("the error text is not linked to the field by aria-describedby (%s)" % tag)
    fail_if(problems)


@ui_step("the repeat confirmation shows the field empty, not filled with an earlier reason")
def s_repeat_empty(ctx):
    v = ctx.ui.obs["repeat_value"]
    assert v == "", "the repeat confirmation holds the earlier reason %r" % v


@ui_step("the off-boarding of participant P is running")
def s_given_running(ctx):
    u = ctx.ui
    p = u.new_p()
    u.show_list()
    u.page.locator("a", has_text=p.org).first.click()          # in-application navigation: the Back button has a page of the application to go to
    u.wait_loaded("%s/%s" % (LIST_PATH, p.pid))
    u.pending = None
    u.open_action(p, "offboard")
    u.submit_confirmation(False, REASON)
    u.wait_pending()
    dlg_see(u, T("offb.running.title", organization=p.org))


@ui_step("I press Escape, click outside the dialog, follow a link inside the application or use the browser's Back button")
def s_leave_attempts(ctx):
    u = ctx.ui
    pg = u.page
    o = u.obs
    n0 = len(u.native)
    pg.keyboard.press("Escape")
    pg.wait_for_timeout(500)
    o["escape"] = u.dlg.first.is_visible()
    pg.mouse.click(4, 4)
    pg.wait_for_timeout(500)
    o["outside"] = u.dlg.first.is_visible()
    n1 = len(u.native)
    link = pg.get_by_text(T("participants.detail.back")).first
    o["link_found"] = link.count() > 0
    if link.count():
        link.evaluate("e => e.click()")
        pg.wait_for_timeout(800)
    o["link_open"] = u.dlg.first.is_visible()
    o["link_prompt"] = [d["message"] for d in u.native[n1:]] + ([T("offb.running.leaveWarning")] if u.text_visible(T("offb.running.leaveWarning"), None, 500) else [])
    n2 = len(u.native)
    pg.keyboard.press("Escape")
    pg.evaluate("() => history.back()")
    pg.wait_for_timeout(1000)
    o["back_open"] = u.dlg.first.is_visible()
    o["back_prompt"] = [d["message"] for d in u.native[n2:]] + ([T("offb.running.leaveWarning")] if u.text_visible(T("offb.running.leaveWarning"), None, 500) else [])
    n3 = len(u.native)
    try:
        pg.evaluate("() => { location.reload(); }")
    except Exception:
        pass
    pg.wait_for_timeout(1200)
    o["unload_prompts"] = [d for d in u.native[n3:] if d["type"] == "beforeunload"]
    o["still_pending"] = u.pending is not None


@ui_step("the dialog stays open and nothing is cancelled")
def s_stays_open(ctx):
    o = ctx.ui.obs
    problems = []
    for k, label in (("escape", "Escape"), ("outside", "a click outside the dialog"), ("link_open", "following a link"), ("back_open", "the Back button")):
        if not o[k]:
            problems.append("the dialog closed after %s" % label)
    if not o["still_pending"]:
        problems.append("the running call was cancelled")
    fail_if(problems)


@ui_step("for the link and the Back button I am first asked whether to leave, with the text that I will not see the result")
def s_asked_leave(ctx):
    o = ctx.ui.obs
    problems = []
    if not o["link_found"]:
        problems.append("the page behind the dialog has no link back to the list")
    for k, label in (("link_prompt", "following a link"), ("back_prompt", "the Back button")):
        msgs = o[k]
        if not any(("not see its result" in m or "not see the result" in m or T("offb.running.leaveWarning") in m) for m in msgs):
            problems.append("no question with the leave warning after %s (got %s)" % (label, msgs))
    fail_if(problems)


@ui_step("when I reload or close the page, the browser asks first")
def s_browser_asks(ctx):
    assert ctx.ui.obs["unload_prompts"], "reloading the page raised no browser leave confirmation (beforeunload)"


@ui_step("I use only the keyboard and confirm the off-boarding of participant P from the participant list")
def s_keyboard_confirm(ctx):
    u = ctx.ui
    pg = u.page
    p = u.new_p()
    u.show_list()
    u.obs["focus"] = {}
    u.action(p, "offboard").focus()
    pg.keyboard.press("Enter")
    u.dlg.first.wait_for(state="visible")
    pg.wait_for_timeout(400)
    u.obs["focus"]["confirmation"] = u.focus_info()
    box = u.dlg.get_by_label(T("offb.confirm.reason.label"))
    box.focus()
    pg.keyboard.type(REASON)
    btn = u.dlg.get_by_role("button", name=T("offb.confirm.submit"), exact=True)
    btn.focus()
    pg.keyboard.press("Enter")
    u.wait_pending()
    dlg_see(u, T("offb.running.title", organization=p.org))
    pg.wait_for_timeout(500)


@ui_step("the dialog moves to running, then to the result, and I close it")
def s_keyboard_states(ctx):
    u = ctx.ui
    pg = u.page
    p = u.P
    f = u.obs["focus"]
    f["running"] = u.focus_info()
    complete_with_mock(u)
    dlg_see(u, T("offb.result.completed.heading", organization=p.org))
    pg.wait_for_timeout(600)
    f["result"] = u.focus_info()
    btn = u.dlg.get_by_role("button", name=T("offb.result.close"), exact=True)
    btn.focus()
    pg.keyboard.press("Enter")
    u.dlg.first.wait_for(state="hidden")
    u.settle()
    pg.wait_for_timeout(800)
    f["closed"] = u.focus_info()


@ui_step("while running, focus is on the dialog itself; when the result is shown, focus is on its heading")
def s_focus_states(ctx):
    u = ctx.ui
    f = u.obs["focus"]
    problems = []
    r = f["running"]
    if not (r.get("isDialog") or (r.get("inDialog") and r.get("tag") not in ("BUTTON", "INPUT", "TEXTAREA", "A") and r.get("tabindex") == "-1")):
        problems.append("while running, focus is not on the dialog itself: %s" % r)
    h = f["result"]
    if not (h.get("inDialog") and T("offb.result.completed.heading", organization=u.P.org) in h.get("text", "")):
        problems.append("when the result is shown, focus is not on its heading: %s" % h)
    fail_if(problems)


@ui_step("after Close, focus is on P's organisation link in the list read again, or on the list heading when P is no longer listed")
def s_focus_closed(ctx):
    u = ctx.ui
    c = u.obs["focus"]["closed"]
    ok = (c.get("tag") == "A" and u.P.org in c.get("text", "")) or (c.get("text", "").startswith(T("participants.list.title")) and u.row(u.P).count() == 0)
    assert ok, "after Close, focus is not on the organisation link of P: %s" % c


@ui_step("at no point does focus leave the dialog while it is open")
def s_focus_inside(ctx):
    f = ctx.ui.obs["focus"]
    bad = [k for k in ("confirmation", "running", "result") if not f[k].get("inDialog")]
    assert not bad, "focus is outside the dialog in the state(s) %s: %s" % (bad, {k: f[k] for k in bad})


# ----------------------------------------------------------------------------------------------- OFFB-19
@ui_step("the answer is 201 with result COMPLETED")
def s_ans_completed(ctx):
    complete_with_mock(ctx.ui)


@ui_step("I see the completed text")
def s_see_completed(ctx):
    u = ctx.ui
    dlg_see(u, T("offb.result.completed.heading", organization=u.P.org))
    dlg_see(u, T("offb.result.completed.body", organization=u.P.org))


@ui_step("P is shown with status Offboarded")
def s_p_offboarded(ctx):
    u = ctx.ui
    dlg_see(u, u.status_line("OFFBOARDED"))
    if u.dlg.first.is_visible():
        u.close_result()
    u.page.wait_for_timeout(500)
    if u.in_detail():
        u.must_see(status_name("OFFBOARDED"), None, 5000, "status of P on the detail page")
        return
    row = u.row(u.P)
    assert row.count() == 1 and status_name("OFFBOARDED") in row.inner_text(), "P is not shown as Offboarded: %s" % (row.inner_text() if row.count() else u.screen_text()[:300])


@ui_step("the answer is 201 with result STOPPED and the check ACTIVE_CONTRACTS has outcome FAILED with activeCount 2")
def s_ans_stopped_failed2(ctx):
    stopped_with_mock(ctx.ui, [check(AC, "FAILED", 2), check(RD, "NOT_APPLICABLE")])


@ui_step("I see the stopped text")
def s_see_stopped(ctx):
    u = ctx.ui
    dlg_see(u, T("offb.result.stopped.heading"))
    dlg_see(u, T("offb.result.stopped.body", organization=u.P.org))


@ui_step("I see that the contract check failed with 2 active items")
def s_see_failed2(ctx):
    u = ctx.ui
    check_row_has(u, AC, T("offb.result.outcome.FAILED", activeCount=2))


@ui_step("P is shown with status Active")
def s_p_active(ctx):
    u = ctx.ui
    dlg_see(u, u.status_line("ACTIVE"))
    u.close_result()
    row = u.row(u.P)
    assert row.count() == 1 and status_name("ACTIVE") in row.inner_text(), "P is not shown as Active after the stop: %s" % (row.inner_text() if row.count() else "no row. Screen: " + u.screen_text()[:300])


@ui_step("the answer is 201 with result STOPPED and a check has outcome NOT_POSSIBLE")
def s_ans_not_possible(ctx):
    stopped_with_mock(ctx.ui, [check(AC, "NOT_POSSIBLE"), check(RD, "NOT_APPLICABLE")])


@ui_step("I see that this check could not be performed, distinct from a check that failed with active items")
def s_see_not_possible(ctx):
    u = ctx.ui
    check_row_has(u, AC, T("offb.result.outcome.NOT_POSSIBLE"))
    dlg_see(u, T("offb.result.outcome.NOT_POSSIBLE.help.ACTIVE_CONTRACTS"))
    dlg_not_see(u, "Failed:", 300)


@ui_step("the answer is 201 with result STOPPED and both checks have outcome FAILED")
def s_ans_both_failed(ctx):
    stopped_with_mock(ctx.ui, [check(AC, "FAILED", 2), check(RD, "FAILED", 3)])


@ui_step("I see both failed checks with their activeCount at the same time")
def s_see_both_failed(ctx):
    u = ctx.ui
    check_row_has(u, AC, T("offb.result.outcome.FAILED", activeCount=2))
    check_row_has(u, RD, T("offb.result.outcome.FAILED", activeCount=3))


@ui_step("the answer is 201 with result INTERRUPTED")
def s_ans_interrupted(ctx):
    interrupted_with_mock(ctx.ui)


@ui_step("I see the interrupted text")
def s_see_interrupted(ctx):
    u = ctx.ui
    dlg_see(u, T("offb.result.interrupted.heading"))
    dlg_see(u, T("offb.result.interrupted.body", organization=u.P.org))


@ui_step("P is shown with status Offboarding and the repeat off-boarding action")
def s_p_offboarding_repeat(ctx):
    u = ctx.ui
    if u.dlg.count() and u.dlg.first.is_visible():
        dlg_see(u, u.status_line("OFFBOARDING"))
        assert u.dlg.get_by_role("button", name=T("offb.result.repeat"), exact=True).count() == 1, "the interrupted result offers no repeat action"
        u.close_result()
    row = u.row(u.P)
    assert status_name("OFFBOARDING") in row.inner_text(), "P is not shown as Offboarding: %s" % row.inner_text()
    assert u.action(u.P, "repeatOffboard").count() == 1, "the list offers no repeat off-boarding for P"


@ui_step("participant P is shown with status Offboarding and the repeat off-boarding action")
def s_given_repeat_shown(ctx):
    u = ctx.ui
    u.new_p("OFFBOARDING")
    u.show_list()
    assert u.action(u.P, "repeatOffboard").count() == 1, "no repeat action for an Offboarding participant. Screen: %s" % u.screen_text()[:400]


@ui_step("I choose repeat off-boarding")
def s_choose_repeat(ctx):
    u = ctx.ui
    u.calls = []
    u.open_action(u.P, "repeatOffboard")


@ui_step("I see the confirmation dialog first, and no call is made before I confirm")
def s_repeat_dialog_first(ctx):
    u = ctx.ui
    dlg_see(u, T("offb.confirmRepeat.title", organization=u.P.org))
    u.page.wait_for_timeout(600)
    assert not u.service_writes(), "a call was made before the confirmation: %s" % u.service_writes()


@ui_step("once I confirm, the UI sends POST /v1/participants/{participantId}/offboardings for P")
def s_repeat_post(ctx):
    u = ctx.ui
    u.submit_confirmation(True, REASON)
    u.wait_pending()
    u.page.wait_for_timeout(800)
    posts = u.posts("offboardings")
    assert len(posts) == 1 and ("/v1/participants/%s/offboardings" % u.P.pid) in posts[0]["url"], "the repeat sent %s" % [c["url"] for c in posts]


@ui_step("I see the result of the new attempt")
def s_repeat_result(ctx):
    u = ctx.ui
    u.set_status(u.P, "OFFBOARDED")
    u.answer(201, attempt_body(u.P, "COMPLETED", [], "OFFBOARDED", revoked=1, notification="SENT"))
    dlg_see(u, T("offb.result.completed.heading", organization=u.P.org))
    dlg_see(u, T("offb.result.checks.notRun"))


@ui_step("the answer is 201 with a check of outcome NOT_APPLICABLE")
def s_given_not_applicable(ctx):
    u = ctx.ui
    attempt_for(ctx)
    complete_with_mock(u, checks=[check(AC, "NOT_APPLICABLE"), check(RD, "NOT_APPLICABLE")])


@ui_step("I see the result")
def s_see_result(ctx):
    u = ctx.ui
    dlg_see(u, T("offb.result.completed.heading", organization=u.P.org))


@ui_step("that check is not shown as failed or as not possible")
def s_not_applicable_shown(ctx):
    u = ctx.ui
    check_row_has(u, AC, T("offb.result.outcome.NOT_APPLICABLE"))
    dlg_not_see(u, "Failed:", 300)
    dlg_not_see(u, T("offb.result.outcome.NOT_POSSIBLE"), 300)


def read_status_line(u, status):
    dlg_see(u, u.status_line(status), what="status read again from the Identity Provider")


@ui_step("the answer is 409 with problem type urn:problem-type:simpl:offboarding:invalidState")
def s_ans_409_state(ctx):
    ctx.ui.answer_error(409, "invalidState", "DETAIL-OF-THE-PROBLEM-NOT-TO-SHOW")


@ui_step("I see an error text that the off-boarding is not allowed for P")
def s_see_not_allowed(ctx):
    u = ctx.ui
    dlg_see(u, T("offb.error.heading"))
    dlg_see(u, T("offb.error.invalidState", organization=u.P.org))


@ui_step("P is shown with its status as read from the Identity Provider")
def s_status_read(ctx):
    read_status_line(ctx.ui, "ACTIVE")


@ui_step("the answer is 409 with problem type urn:problem-type:simpl:offboarding:resourceInUse")
def s_ans_409_use(ctx):
    ctx.ui.answer_error(409, "resourceInUse")


@ui_step("I see an error text that another off-boarding of P is running")
def s_see_in_use(ctx):
    u = ctx.ui
    dlg_see(u, T("offb.error.resourceInUse", organization=u.P.org))


@ui_step("the UI does not send the call again by itself")
def s_no_retry(ctx):
    u = ctx.ui
    u.page.wait_for_timeout(2500)
    bad = []
    if "unknown" in u.obs:
        bad += ["%s sent %d calls" % (r["label"], r["posts"]) for r in u.obs["unknown"] if r["posts"] != 1]
    elif "noanswer" in u.obs:
        bad += ["%s sent %d calls" % (k, r["posts"]) for k, r in u.obs["noanswer"].items() if r["posts"] != 1]
    else:
        n = len(u.posts("offboardings"))
        if n != 1:
            bad.append("the call was sent %d times" % n)
    assert not bad, "the UI sent the call again: %s" % bad
    if "noanswer" not in u.obs:
        assert u.pending is None, "the UI sent the call again and it is waiting"


@ui_step("the answer is 403 accessDenied, 404 resourceNotFound, 500 internalError or 503 dependencyUnavailable")
def s_ans_errors(ctx):
    u = ctx.ui
    obs = u.obs["errors"] = {}
    variants = [(403, "accessDenied"), (404, "resourceNotFound"), (500, "internalError"), (503, "dependencyUnavailable"), ("404d", "resourceNotFound")]
    first = True
    for code, ptype in variants:
        detail = code == "404d"
        status = 404 if detail else code
        if first:
            p = u.P
            first = False
        else:
            p = u.new_p(name="E%s" % code)
            u.start_attempt(p, from_detail=detail)
        if status == 404:
            u.fixed[p.pid] = None
        u.answer_error(status, ptype)
        rec = {"p": p}
        key = "offb.error." + ptype
        rec["text"] = u.text_visible(T(key), u.dlg.first, 15000)
        rec["status_line"] = u.text_visible(u.status_line("ACTIVE"), u.dlg.first, 3000)
        rec["screen"] = u.dialog_text()[:400]
        u.dlg.get_by_role("button", name=T("offb.result.close"), exact=True).click()
        u.dlg.first.wait_for(state="hidden")
        u.settle()
        u.page.wait_for_timeout(500)
        if status == 404:
            rec["row_gone"] = u.row(p).count() == 0 if not u.in_detail() else None
            rec["to_list"] = not u.in_detail()
        else:
            rec["row_gone"] = False
        obs[code] = rec


@ui_step("I see an error text matching the answer")
def s_see_error_match(ctx):
    bad = [str(c) for c, r in ctx.ui.obs["errors"].items() if not r["text"]]
    assert not bad, "no matching error text for the answer(s) %s. Dialog held: %s" % (bad, [ctx.ui.obs["errors"][c]["screen"] for c in ctx.ui.obs["errors"] if str(c) in bad][:1])


@ui_step("for 403, 500 and 503, P is shown with its status as read again from the Identity Provider")
def s_error_status(ctx):
    obs = ctx.ui.obs["errors"]
    bad = [c for c in (403, 500, 503) if not obs[c]["status_line"]]
    assert not bad, "no status line (Status now: Active) for %s" % bad


@ui_step("for 404, P is no longer shown in the participant list, and when I started from P's detail page, closing the error takes me to the participant list")
def s_error_404(ctx):
    obs = ctx.ui.obs["errors"]
    problems = []
    if not obs[404]["row_gone"]:
        problems.append("P is still listed after a 404")
    if not obs["404d"]["to_list"]:
        problems.append("closing the 404 error on the detail page did not lead to the list")
    fail_if(problems)


@ui_step("an off-boarding attempt for participant P has ended with any result")
def s_given_attempt_ended(ctx):
    u = ctx.ui
    p = attempt_for(ctx)
    complete_with_mock(u)
    dlg_see(u, T("offb.result.completed.heading", organization=p.org))
    u.close_result()


@ui_step("I return to the participant list")
def s_return_list(ctx):
    ctx.ui.show_list()


@ui_step("P is shown with its current status as read from the Identity Provider, not with the status from before the attempt")
def s_current_status(ctx):
    u = ctx.ui
    row = u.row(u.P)
    assert row.count() == 1 and status_name("OFFBOARDED") in row.inner_text() and status_name("ACTIVE") not in row.inner_text(), "the list does not show the current status: %s" % (row.inner_text() if row.count() else "no row")


@ui_step("the answer is 201 with result COMPLETED and notification NO_ADDRESS")
def s_ans_no_address(ctx):
    u = ctx.ui
    u.set_status(u.P, "OFFBOARDED")
    u.answer(201, attempt_body(u.P, "COMPLETED", PASSED_CHECKS, "OFFBOARDED", revoked=2, disabled=1, notification="NO_ADDRESS"))


@ui_step("I see that no e-mail was sent to P and that I must inform P another way")
def s_see_no_address(ctx):
    u = ctx.ui
    dlg_see(u, T("offb.result.completed.heading", organization=u.P.org))
    dlg_see(u, T("offb.result.notification.label"))
    dlg_see(u, T("offb.result.notification.NO_ADDRESS"))


@ui_step("I see how many credentials were revoked and how many accounts were disabled in this attempt")
def s_see_counts(ctx):
    u = ctx.ui
    a = u.last_answer
    dlg_see(u, T("offb.result.revokedCredentials", revokedCredentials=a["revokedCredentials"]))
    dlg_see(u, T("offb.result.disabledAccounts", disabledAccounts=a["disabledAccounts"]))


@ui_step("the answer is 401 authenticationRequired")
def s_ans_401(ctx):
    u = ctx.ui
    u.obs["calls_before_close"] = len(u.calls)
    u.answer_error(401, "authenticationRequired")


@ui_step("I see the text that my session has ended, without a status line for P")
def s_see_session_ended(ctx):
    u = ctx.ui
    dlg_see(u, T("offb.error.authenticationRequired"))
    dlg_not_see(u, "Status now", 500)


@ui_step("closing it leads to the existing login of the frontend")
def s_close_to_login(ctx):
    u = ctx.ui
    n = len(u.calls)
    u.dlg.get_by_role("button", name=T("offb.result.close"), exact=True).click()
    end = time.time() + 15
    went = False
    while time.time() < end and not went:
        went = any("/openid-connect/auth" in c["url"] for c in u.calls[n:]) or "/realms/" in u.page.url
        u.page.wait_for_timeout(200)
    assert went, "closing the 401 error did not lead to the login (no call to the login of the identity provider; page %s)" % u.page.url


@ui_step("the answer is 400, 406, or an answer the UI does not know")
def s_ans_unknown(ctx):
    u = ctx.ui
    obs = u.obs["unknown"] = []
    variants = [
        (400, "invalidInput", "offb.error.invalidInput", True),
        (406, "notAcceptable", "offb.error.notAcceptable", True),
        (400, "accessDenied", "offb.error.unknown", False),
        (406, "internalError", "offb.error.unknown", False),
        (418, "teapot", "offb.error.unknown", False),
        (502, "badGateway", "offb.error.unknown", False),
    ]
    first = True
    for status, ptype, key, own in variants:
        if first:
            p = u.P
            first = False
        else:
            p = u.new_p(name="U%d" % status)
            u.start_attempt(p)
        u.answer_error(status, ptype)
        rec = {"label": "%s %s" % (status, ptype), "key": key, "p": p}
        if key == "offb.error.invalidInput":
            rec["text"] = u.text_visible(T(key), u.dlg.first, 15000) or u.text_visible(T("offb.confirm.reason.error"), u.dlg.first, 1000)
        else:
            rec["text"] = u.text_visible(T(key), u.dlg.first, 15000)
        rec["other_text"] = [k for k in ("offb.error.invalidInput", "offb.error.notAcceptable", "offb.error.unknown") if k != key and u.text_visible(T(k), u.dlg.first, 200)]
        rec["status_line"] = u.text_visible(u.status_line("ACTIVE"), u.dlg.first, 2000)
        u.page.wait_for_timeout(1500)
        rec["posts"] = len(u.posts("offboardings"))
        rec["screen"] = u.dialog_text()[:300]
        obs.append(rec)
        # next variant starts with a clean call count
        if u.dlg.count() and u.dlg.first.is_visible():
            btn = u.dlg.get_by_role("button", name=T("offb.result.close"), exact=True)
            if btn.count():
                btn.click()
                u.dlg.first.wait_for(state="hidden")
            else:
                u.page.keyboard.press("Escape")
        u.calls = []


@ui_step("I see the error text for invalid input only for a 400 with problem type invalidInput, and the text for a format that cannot be answered only for a 406 with problem type notAcceptable")
def s_see_own_texts(ctx):
    problems = []
    for r in ctx.ui.obs["unknown"][:2]:
        if not r["text"]:
            problems.append("no text for %s (dialog: %s)" % (r["label"], r["screen"]))
    for r in ctx.ui.obs["unknown"][2:]:
        if r["other_text"]:
            problems.append("%s shows the text of another answer: %s" % (r["label"], r["other_text"]))
    fail_if(problems)


@ui_step("for a 400 or 406 with another problem type, and for every other answer the UI does not know, I see the text for an unexpected answer")
def s_see_unexpected(ctx):
    bad = [r["label"] for r in ctx.ui.obs["unknown"][2:] if not r["text"]]
    assert not bad, "no unexpected-answer text for %s" % bad


@ui_step("P is shown with its status as read again from the Identity Provider")
def s_status_read_again(ctx):
    bad = []
    if "unknown" in ctx.ui.obs:
        bad = [r["label"] for r in ctx.ui.obs["unknown"] if not r["status_line"]]
    elif "noanswer" in ctx.ui.obs:
        bad = [k for k, r in ctx.ui.obs["noanswer"].items() if not r["status_line"]]
    assert not bad, "no status line (Status now: Active) for %s" % bad


@ui_step("no answer arrives within 75 seconds, or the connection fails")
def s_ans_none(ctx):
    u = ctx.ui
    obs = u.obs["noanswer"] = {}
    # variant 1: the connection fails
    u.abort()
    rec = {"text": u.text_visible(T("offb.error.noAnswer"), u.dlg.first, 15000)}
    rec["status_line"] = u.text_visible(u.status_line("ACTIVE"), u.dlg.first, 2000)
    rec["screen"] = u.dialog_text()[:300]
    u.page.wait_for_timeout(2000)
    rec["posts"] = len(u.posts("offboardings"))
    obs["connection"] = rec
    u.dlg.get_by_role("button", name=T("offb.result.close"), exact=True).click()
    u.dlg.first.wait_for(state="hidden")
    # variant 2: no answer at all
    u.calls = []
    p = u.new_p(name="N")
    u.start_attempt(p)
    t0 = time.time()
    shown = u.text_visible(T("offb.error.noAnswer"), u.dlg.first, 90000)
    rec = {"text": shown, "after": time.time() - t0}
    rec["status_line"] = u.text_visible(u.status_line("ACTIVE"), u.dlg.first, 2000)
    rec["screen"] = u.dialog_text()[:300]
    rec["posts"] = len(u.posts("offboardings"))
    obs["silence"] = rec


@ui_step("I see the text that no answer was received, that the off-boarding may still be running or may have run, and that I should wait a minute before checking the status")
def s_see_no_answer(ctx):
    obs = ctx.ui.obs["noanswer"]
    problems = []
    for k, r in obs.items():
        if not r["text"]:
            problems.append("no no-answer text after %s (dialog: %s)" % (k, r["screen"]))
    s = obs["silence"]
    if s["text"] and not (60 <= s["after"] <= 85):
        problems.append("the no-answer text came after %.0f seconds, not at 75" % s["after"])
    fail_if(problems)


@ui_step("the answer is 409 invalidState and reading P again gives status OFFBOARDED, or isAuthority true, or neither")
def s_ans_409_variants(ctx):
    u = ctx.ui
    obs = u.obs["invalid"] = {}
    for label in ("offboarded", "authority", "neither"):
        if label == "offboarded":
            p = u.P
            u.set_status(p, "OFFBOARDED")
        else:
            p = u.new_p(name="V" + label)
            u.start_attempt(p)
            if label == "authority":
                p.is_authority = True
        u.answer_error(409, "invalidState", "DETAIL-OF-THE-PROBLEM-NOT-TO-SHOW")
        key = {"offboarded": "offb.error.invalidState.offboarded", "authority": "offb.error.invalidState.authority", "neither": "offb.error.invalidState"}[label]
        rec = {"text": u.text_visible(T(key, organization=p.org), u.dlg.first, 15000), "screen": u.dialog_text()[:300]}
        rec["detail_shown"] = u.dlg.get_by_text("DETAIL-OF-THE-PROBLEM-NOT-TO-SHOW").count() > 0
        obs[label] = rec
        u.dlg.get_by_role("button", name=T("offb.result.close"), exact=True).click()
        u.dlg.first.wait_for(state="hidden")


@ui_step("I see the text that P is already offboarded, the text that P is the governance authority, or the general text that the off-boarding is not allowed in its current status, as matches what was read")
def s_see_invalid_texts(ctx):
    bad = [k for k, r in ctx.ui.obs["invalid"].items() if not r["text"]]
    assert not bad, "wrong or missing text for %s. Dialog: %s" % (bad, [ctx.ui.obs["invalid"][k]["screen"] for k in bad])


@ui_step("the text is never taken from the detail of the problem answer")
def s_no_detail(ctx):
    bad = [k for k, r in ctx.ui.obs["invalid"].items() if r["detail_shown"]]
    assert not bad, "the detail of the problem answer is on screen for %s" % bad


@ui_step("the answer is an error and reading P again gives status OFFBOARDING")
def s_ans_err_offboarding(ctx):
    u = ctx.ui
    u.set_status(u.P, "OFFBOARDING")
    u.answer_error(503, "dependencyUnavailable")


@ui_step("the error state shows P with status Offboarding and offers repeat off-boarding")
def s_err_repeat_offered(ctx):
    u = ctx.ui
    dlg_see(u, T("offb.error.heading"))
    dlg_see(u, u.status_line("OFFBOARDING"))
    assert u.dlg.get_by_role("button", name=T("offb.result.repeat"), exact=True).count() == 1, "the error state offers no repeat off-boarding. Dialog: %s" % u.dialog_text()[:300]


@ui_step("choosing it opens the repeat confirmation; no call is made before I confirm")
def s_err_repeat_open(ctx):
    u = ctx.ui
    n = len(u.posts("offboardings"))
    u.dlg.get_by_role("button", name=T("offb.result.repeat"), exact=True).click()
    dlg_see(u, T("offb.confirmRepeat.title", organization=u.P.org))
    u.page.wait_for_timeout(800)
    assert len(u.posts("offboardings")) == n and u.pending is None, "a call was made before the repeat was confirmed"


@ui_step("the answer is 201 STOPPED with only FAILED checks, with only NOT_POSSIBLE and NOT_APPLICABLE checks, or with one FAILED and one NOT_POSSIBLE check")
def s_ans_followups(ctx):
    u = ctx.ui
    obs = u.obs["follow"] = {}
    variants = [
        ("failed", [check(AC, "FAILED", 1), check(RD, "FAILED", 2)]),
        ("notpossible", [check(AC, "NOT_POSSIBLE"), check(RD, "NOT_APPLICABLE")]),
        ("both", [check(AC, "FAILED", 1), check(RD, "NOT_POSSIBLE")]),
    ]
    first = True
    for label, checks in variants:
        if first:
            p = u.P
            first = False
        else:
            p = u.new_p(name="F" + label)
            u.start_attempt(p)
        stopped_with_mock(u, checks, p)
        dlg_see(u, T("offb.result.stopped.heading"))
        u.page.wait_for_timeout(500)
        obs[label] = {"failed": u.text_visible(T("offb.result.stopped.next.failed"), u.dlg.first, 300),
                      "notpossible": u.text_visible(T("offb.result.stopped.next.notPossible"), u.dlg.first, 300)}
        u.close_result()


@ui_step("I see only the text that tells me to inform the participant of what was found, only the text that tells me to wait and try again, or both texts, as matches the outcomes")
def s_see_followups(ctx):
    obs = ctx.ui.obs["follow"]
    expect = {"failed": (True, False), "notpossible": (False, True), "both": (True, True)}
    bad = ["%s: shows failed-text %s, notPossible-text %s" % (k, obs[k]["failed"], obs[k]["notpossible"]) for k, e in expect.items() if (obs[k]["failed"], obs[k]["notpossible"]) != e]
    assert not bad, "; ".join(bad)


# ----------------------------------------------------------------------------------------------- OFFB-20
def three_statuses(u):
    a = u.new_p("ACTIVE", name="A")
    b = u.new_p("OFFBOARDING", name="B")
    c = u.new_p("OFFBOARDED", name="C")
    u.obs["abc"] = (a, b, c)
    return a, b, c


@ui_step("I see a status column with Active, Offboarding or Offboarded for every participant")
def s_status_column(ctx):
    u = ctx.ui
    a, b, c = three_statuses(u)
    u.show_list()
    assert u.page.get_by_role("columnheader", name=T("participants.list.column.status")).count() == 1, "the list has no status column"
    for p, st in ((a, "ACTIVE"), (b, "OFFBOARDING"), (c, "OFFBOARDED")):
        row = u.row(p)
        assert row.count() == 1, "no row for %s" % st
        assert status_name(st) in row.inner_text(), "the row of a %s participant shows %r" % (st, row.inner_text())


@ui_step("I open the detail page of a participant")
def s_open_detail_any(ctx):
    u = ctx.ui
    u.new_p("OFFBOARDING")
    u.show_detail(u.P)


@ui_step("I see its status")
def s_see_detail_status(ctx):
    u = ctx.ui
    u.must_see(T("participants.detail.field.status"), None, 5000)
    u.must_see(status_name("OFFBOARDING"))
    u.must_see(T("participants.detail.field.statusSince"))


@ui_step("participant P has status OFFBOARDED")
def s_given_p_offboarded(ctx):
    u = ctx.ui
    u.new_p("OFFBOARDED")
    u.new_p("ACTIVE", name="O")


@ui_step("I view the participant list without a filter")
def s_view_unfiltered(ctx):
    u = ctx.ui
    u.show_list()


@ui_step("P is listed with status Offboarded")
def s_p_listed_offboarded(ctx):
    u = ctx.ui
    p = u.parts[u.order[0]]
    row = u.row(p)
    assert row.count() == 1 and status_name("OFFBOARDED") in row.inner_text(), "an Offboarded participant is not listed with its status: %s" % (row.inner_text() if row.count() else u.screen_text()[:300])


@ui_step("the list holds participants with status Active, Offboarding and Offboarded")
def s_given_three(ctx):
    u = ctx.ui
    three_statuses(u)
    u.show_list()


@ui_step("I filter the list on status Offboarded")
def s_filter_offboarded(ctx):
    ctx.ui.choose_statuses(["OFFBOARDED"])


def shown_orgs(u, *ps):
    return [p.org for p in ps if u.row(p).count() == 1]


@ui_step("only the Offboarded participants are shown")
def s_only_offboarded(ctx):
    u = ctx.ui
    a, b, c = u.obs["abc"]
    assert shown_orgs(u, a, b, c) == [c.org], "after the filter on Offboarded the list shows %s" % shown_orgs(u, a, b, c)


@ui_step("I am logged in with role IATTR_M and participant P has status OFFBOARDING")
def s_given_op_offboarding(ctx):
    login_as(ctx, "operator1")
    ctx.ui.new_p("OFFBOARDING")


@ui_step("P is shown with status Offboarding, which the list does not present as a final state, together with the repeat off-boarding action")
def s_offboarding_not_final(ctx):
    u = ctx.ui
    u.show_list()
    row = u.row(u.P)
    txt = row.inner_text()
    assert status_name("OFFBOARDING") in txt, "row shows %r" % txt
    assert T("participants.status.OFFBOARDING.note") in txt, "the row does not say that Offboarding is not finished (%r)" % T("participants.status.OFFBOARDING.note")
    assert u.action(u.P, "repeatOffboard").count() == 1, "no repeat off-boarding action for the operator"


@ui_step("a user with a read-only role such as NOTARY sees the same status without the repeat off-boarding action")
def s_notary_same(ctx):
    u = ctx.ui
    p = u.P
    u.fresh("notary1")
    u.show_list()
    row = u.row(p)
    assert row.count() == 1 and status_name("OFFBOARDING") in row.inner_text(), "a read-only user does not see the status Offboarding"
    assert u.action(p, "repeatOffboard").count() == 0 and row.get_by_role("button", name=re.compile(r"Repeat off-boarding")).count() == 0, "a read-only user is offered the repeat off-boarding"


@ui_step("the list is filtered on status Offboarded")
def s_given_filtered(ctx):
    u = ctx.ui
    three_statuses(u)
    u.show_list()
    u.choose_statuses(["OFFBOARDED"])


@ui_step("I clear the filter")
def s_clear_filter(ctx):
    u = ctx.ui
    u.page.get_by_role("button", name=T("participants.filter.clear")).click()
    u.settle()
    u.page.wait_for_timeout(500)


@ui_step("participants of every status are shown again")
def s_every_status(ctx):
    u = ctx.ui
    a, b, c = u.obs["abc"]
    assert shown_orgs(u, a, b, c) == [a.org, b.org, c.org], "after clearing the filter the list shows %s" % shown_orgs(u, a, b, c)


@ui_step("I filter on Active and Offboarding together")
def s_filter_two(ctx):
    ctx.ui.choose_statuses(["ACTIVE", "OFFBOARDING"])


@ui_step("the participants of both statuses are shown and no Offboarded one")
def s_both_no_offboarded(ctx):
    u = ctx.ui
    a, b, c = u.obs["abc"]
    assert shown_orgs(u, a, b, c) == [a.org, b.org], "the filter on Active and Offboarding shows %s" % shown_orgs(u, a, b, c)


def reason_visible(page, reason):
    """The reason is on screen (the page may hold the same text hidden for the other buttons)."""
    loc = page.get_by_text(reason, exact=False)
    return any(loc.nth(i).is_visible() for i in range(loc.count()))


def check_disabled_with_reason(u, p, labels, reason, where, problems, must_exist=()):
    page = u.page
    for label in labels:
        loc = u.plain_button(p, label)
        if loc.count() == 0:
            if label in must_exist:
                problems.append("%s: no %s action" % (where, label))
            continue
        if not loc.is_disabled():
            problems.append("%s: %s is not disabled" % (where, label))
            continue
        try:
            loc.hover(timeout=4000)
        except Exception:
            problems.append("%s: %s cannot be hovered" % (where, label))
            continue
        page.wait_for_timeout(500)
        if not reason_visible(page, reason):
            problems.append("%s: the reason is not visible on hover of %s" % (where, label))
        page.mouse.move(0, 0)
        page.wait_for_timeout(300)
        try:
            loc.focus()
        except Exception:
            problems.append("%s: %s cannot take keyboard focus" % (where, label))
            continue
        page.wait_for_timeout(500)
        if not reason_visible(page, reason):
            problems.append("%s: the reason is not visible on keyboard focus of %s" % (where, label))
        page.evaluate("() => document.activeElement && document.activeElement.blur()")


@ui_step("I view participant P with status OFFBOARDING in the list or on its detail page")
def s_view_offboarding_both(ctx):
    u = ctx.ui
    u.new_p("OFFBOARDING")
    u.obs["problems"] = problems = []
    reason = T("participants.action.disabled.offboarding")
    u.show_list()
    check_disabled_with_reason(u, u.P, ["Suspend", "Re-activate"], reason, "list", problems)
    u.obs["list_pair"] = [x for x in ("Suspend", "Re-activate") if u.plain_button(u.P, x).count()]
    u.obs["list_revoke"] = (u.plain_button(u.P, "Revoke").count() == 1 and not u.plain_button(u.P, "Revoke").is_disabled())
    u.show_detail(u.P)
    check_disabled_with_reason(u, u.P, ["Suspend", "Re-activate", "Renew"], reason, "detail", problems, must_exist=("Renew",))
    u.obs["detail_revoke"] = (u.plain_button(u.P, "Revoke").count() == 1 and not u.plain_button(u.P, "Revoke").is_disabled())


@ui_step("Revoke is available for P")
def s_revoke_available(ctx):
    o = ctx.ui.obs
    assert o["list_revoke"] and o["detail_revoke"], "Revoke is not available for the Offboarding participant (list %s, detail %s)" % (o["list_revoke"], o["detail_revoke"])


@ui_step("Suspend and Re-activate, and on the detail page Renew, are shown disabled, with the reason that they are not available while the off-boarding is not finished, readable on hover and on keyboard focus")
def s_disabled_offboarding(ctx):
    o = ctx.ui.obs
    problems = list(o["problems"])
    if not o["list_pair"]:
        problems.append("the list row shows neither Suspend nor Re-activate")
    fail_if(problems)


@ui_step("I view participant P with status OFFBOARDED in the list or on its detail page")
def s_view_offboarded_both(ctx):
    u = ctx.ui
    u.new_p("OFFBOARDED")
    u.obs["problems"] = problems = []
    reason = T("participants.action.disabled.offboarded")
    u.show_list()
    check_disabled_with_reason(u, u.P, ["Revoke", "Suspend", "Re-activate"], reason, "list", problems, must_exist=("Revoke",))
    u.obs["list_pair"] = [x for x in ("Suspend", "Re-activate") if u.plain_button(u.P, x).count()]
    u.show_detail(u.P)
    check_disabled_with_reason(u, u.P, ["Revoke", "Suspend", "Re-activate", "Renew"], reason, "detail", problems, must_exist=("Revoke", "Renew"))


@ui_step("Revoke, Suspend and Re-activate, and on the detail page Renew, are shown disabled, with the reason that the participant is offboarded, readable on hover and on keyboard focus")
def s_disabled_offboarded(ctx):
    o = ctx.ui.obs
    problems = list(o["problems"])
    if not o["list_pair"]:
        problems.append("the list row shows neither Suspend nor Re-activate")
    fail_if(problems)


def setup_paged(u):
    u.obs["offd"] = u.filler("OFFBOARDED", 9)
    u.obs["off"] = u.filler("OFFBOARDING", 8)
    u.filler("ACTIVE", 4)


def read_last_list_call(u):
    calls = u.list_calls()
    assert calls, "no list call was made"
    q = __import__("urllib.parse", fromlist=["parse_qs"]).parse_qs(re.sub(r"^[^?]*\?", "", calls[-1]["url"]))
    st = set()
    for v in q.get("statuses", []):
        st.update(x for x in v.split(",") if x)
    return st, int((q.get("page") or ["0"])[0])


@ui_step("the participant list is filtered on Offboarding and Offboarded and shows its second page")
def s_given_paged(ctx):
    u = ctx.ui
    setup_paged(u)
    u.show_list()
    u.choose_statuses(["OFFBOARDING", "OFFBOARDED"])
    u.page.get_by_role("button", name=T("participants.pager.next")).click()
    u.settle()
    u.page.wait_for_timeout(500)
    u.obs["url"] = u.page.url


def paged_view_ok(u, problems, tag):
    pg = u.page
    u.settle()
    pg.wait_for_timeout(600)
    if u.obs["url"].split("?", 1)[-1] != pg.url.split("?", 1)[-1]:
        problems.append("%s: the page address changed from %s to %s" % (tag, u.obs["url"], pg.url))
    if not u.text_visible(T("participants.pager.status", page=2, pageCount=2), None, 3000):
        problems.append("%s: the pager does not say Page 2 of 2" % tag)
    st, page = read_last_list_call(u)
    if st != {"OFFBOARDING", "OFFBOARDED"} or page != 1:
        problems.append("%s: the list was read with statuses %s and page %s, not OFFBOARDING, OFFBOARDED and page 1" % (tag, sorted(st), page))
    for b in ("previous", "next"):
        if pg.get_by_role("button", name=T("participants.pager." + b)).count() != 1:
            problems.append("%s: no %s button under the table" % (tag, b))


@ui_step("I open a participant's detail page and go back, or close the off-boarding dialog, or reload the page")
def s_paged_actions(ctx):
    u = ctx.ui
    pg = u.page
    problems = u.obs["paged_problems"] = []
    first = [p for p in (u.parts[i] for i in u.order) if u.row(p).count() == 1]
    # detail and back
    link = pg.get_by_role("link", name=first[0].org)
    link.first.click()
    u.wait_loaded("%s/%s" % (LIST_PATH, first[0].pid))
    u.calls = []
    pg.get_by_text(T("participants.detail.back")).first.click()
    u.wait_loaded()
    paged_view_ok(u, problems, "after the detail page")
    # close the off-boarding dialog after an attempt (a repeat on an Offboarding row of the page): the list is read again
    rep = [p for p in u.obs["off"] if u.row(p).count() == 1]
    if rep:
        u.pending = None
        u.open_action(rep[0], "repeatOffboard")
        u.submit_confirmation(True, REASON)
        u.answer(201, attempt_body(rep[0], "INTERRUPTED", [], "OFFBOARDING", failed_rev=1))
        dlg_see(u, T("offb.result.interrupted.heading"))
        u.calls = []
        u.close_result()
        paged_view_ok(u, problems, "after closing the dialog")
    else:
        problems.append("the second page holds no Offboarding row to open the repeat dialog on")
    # reload
    u.calls = []
    pg.reload()
    u.wait_loaded()
    paged_view_ok(u, problems, "after the reload")


@ui_step("the list is shown with the same filter on its second page, read again with statuses OFFBOARDING and OFFBOARDED and that page, as kept in the page address")
def s_paged_same(ctx):
    fail_if(ctx.ui.obs["paged_problems"])


@ui_step('the pager under the table shows "Page 2 of" the number of pages, with Previous and Next')
def s_pager_text(ctx):
    u = ctx.ui
    assert u.text_visible("Page 2 of", None, 2000), "the pager does not show 'Page 2 of'"


@ui_step("when I then change the filter, the list shows its first page")
def s_filter_change_first(ctx):
    u = ctx.ui
    u.calls = []
    u.choose_statuses(["ACTIVE"])
    u.settle()
    u.page.wait_for_timeout(500)
    st, page = read_last_list_call(u)
    assert page == 0, "after the filter changed the list was read with page %s, not the first" % page
    assert u.text_visible("Page 1 of", None, 3000), "the pager does not show Page 1 after the filter changed. Screen: %s" % u.screen_text()[-300:]


@ui_step("I open the participant list from a link whose page address holds a status that is not known")
def s_given_unknown_link(ctx):
    u = ctx.ui
    three_statuses(u)
    u.show_list()
    u.choose_statuses(["ACTIVE", "OFFBOARDED"])
    addr = u.page.url
    assert "OFFBOARDED" in addr, "the page address does not hold the chosen status: %s" % addr
    u.obs["link"] = addr.replace("OFFBOARDED", "NOSUCHSTATUS")


@ui_step("the list is loaded")
def s_load_link(ctx):
    u = ctx.ui
    u.fresh(u.user)
    u.calls = []
    path = re.sub(r"^https?://[^/]+", "", u.obs["link"])
    u.visit(path)
    u.settle()
    u.page.wait_for_timeout(500)


@ui_step("the unknown status is dropped before the list is read, so the list loads with the known statuses only")
def s_dropped(ctx):
    u = ctx.ui
    calls = u.list_calls()
    assert calls, "the list was not read"
    bad = [c["url"] for c in calls if "NOSUCHSTATUS" in c["url"]]
    assert not bad, "the unknown status was sent to the Identity Provider: %s" % bad
    st, _ = read_last_list_call(u)
    assert st <= {"ACTIVE", "OFFBOARDING", "OFFBOARDED"}, "the list was read with unknown statuses %s" % st


@ui_step("I see a note that a status in the page address was not known and has been ignored")
def s_note_dropped(ctx):
    ctx.ui.must_see(T("participants.filter.invalidDropped"))


# ----------------------------------------------------------------------------------------------- OFFB-27
def stopped_not_possible_attempt(u, p):
    return attempt_body(p, "STOPPED", [check(AC, "NOT_POSSIBLE"), check(RD, "NOT_APPLICABLE")], "ACTIVE")


@ui_step("the answer is 201 with result STOPPED, at least one check NOT_POSSIBLE and no check FAILED")
def s_ans_forceable(ctx):
    u = ctx.ui
    stopped_with_mock(u, [check(AC, "NOT_POSSIBLE"), check(RD, "NOT_APPLICABLE")])
    dlg_see(u, T("offb.result.stopped.heading"))


@ui_step("the stopped result offers the action Request forced off-boarding next to Close")
def s_offers_forced(ctx):
    u = ctx.ui
    dlg_see(u, T("offb.result.stopped.forcedHint"))
    req = u.dlg.get_by_role("button", name=T("offb.result.requestForced"), exact=True)
    close = u.dlg.get_by_role("button", name=T("offb.result.close"), exact=True)
    assert req.count() == 1 and close.count() == 1, "the stopped result does not offer both Request forced off-boarding and Close. Dialog: %s" % u.dialog_text()[:400]
    assert abs(position_row(req.first) - position_row(close.first)) < 40, "the two actions are not next to each other"


@ui_step("when any check is FAILED, the action is not shown")
def s_no_forced_when_failed(ctx):
    u = ctx.ui
    u.close_result()
    p = u.new_p(name="X")
    u.start_attempt(p)
    stopped_with_mock(u, [check(AC, "FAILED", 1), check(RD, "NOT_POSSIBLE")], p)
    dlg_see(u, T("offb.result.stopped.heading"))
    u.page.wait_for_timeout(500)
    assert u.dlg.get_by_role("button", name=T("offb.result.requestForced"), exact=True).count() == 0, "Request forced off-boarding is offered although a check FAILED"
    dlg_not_see(u, T("offb.result.stopped.forcedHint"), 200)


@ui_step("I chose Request forced off-boarding for participant P")
def s_given_chose_forced(ctx):
    u = ctx.ui
    p = attempt_for(ctx)
    u.obs["based"] = attempt_body(p, "STOPPED", [check(AC, "NOT_POSSIBLE"), check(RD, "NOT_APPLICABLE")], "ACTIVE")
    u.answer(201, u.obs["based"])
    dlg_see(u, T("offb.result.stopped.heading"))
    u.dlg.get_by_role("button", name=T("offb.result.requestForced"), exact=True).click()
    dlg_see(u, T("offb.forced.request.title", organization=p.org))


@ui_step("the request dialog opens")
def s_request_dialog_opens(ctx):
    dlg_see(ctx.ui, T("offb.forced.request.title", organization=ctx.ui.P.org))


def forced_body(u, p, requested_by, state="PENDING", reason=REASON, **extra):
    now = time.time()
    body = {"id": __import__("uuid").uuid4().__str__(), "participantId": p.pid, "state": state, "reason": reason,
            "basedOnOffboardingId": (u.obs.get("based") or {}).get("id") or __import__("uuid").uuid4().__str__(),
            "requestedBy": requested_by, "requestedAt": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime(now - 300)),
            "expiresAt": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime(now + 3 * 86400))}
    body.update(extra)
    from harness import contracts
    contracts.validate("offboarding", "ForcedOffboardingRequest", body)
    return body


@ui_step("it shows which checks could not be performed, that a second operator must confirm, and a mandatory reason field with its rule (20 to 2000 characters)")
def s_request_shows(ctx):
    u = ctx.ui
    check_row_has(u, AC, T("offb.result.outcome.NOT_POSSIBLE"))
    dlg_see(u, T("offb.forced.request.fourEyes"))
    dlg_see(u, T("offb.forced.request.reason.label"))
    dlg_see(u, T("offb.forced.request.reason.help"))


@ui_step("Send request stays disabled until the reason is valid, Cancel closes the dialog without a call, and Send request sends createForcedOffboardingRequest once")
def s_request_actions(ctx):
    u = ctx.ui
    problems = []
    send = u.dlg.get_by_role("button", name=T("offb.forced.request.submit"), exact=True)
    box = u.dlg.get_by_label(T("offb.forced.request.reason.label"))
    for text in ("", "too short", " " * 30):
        box.fill(text)
        if not send.is_disabled():
            problems.append("Send request is enabled for the reason %r" % text)
    u.calls = []
    u.dlg.get_by_role("button", name=T("offb.confirm.cancel"), exact=True).click()
    u.page.wait_for_timeout(500)
    if u.dlg.count() and u.dlg.get_by_text(T("offb.forced.request.title", organization=u.P.org)).count():
        problems.append("Cancel did not close the request dialog")
    if u.service_writes():
        problems.append("Cancel made a call")
    # open again: through the stopped result if it is shown again, else start a new attempt
    if not (u.dlg.count() and u.dlg.get_by_role("button", name=T("offb.result.requestForced"), exact=True).count()):
        p = u.new_p(name="R2")
        u.start_attempt(p)
        u.obs["based"] = attempt_body(p, "STOPPED", [check(AC, "NOT_POSSIBLE"), check(RD, "NOT_APPLICABLE")], "ACTIVE")
        u.answer(201, u.obs["based"])
    u.dlg.get_by_role("button", name=T("offb.result.requestForced"), exact=True).click()
    dlg_see(u, T("offb.forced.request.title", organization=u.P.org))
    u.calls = []
    send = u.dlg.get_by_role("button", name=T("offb.forced.request.submit"), exact=True)
    u.dlg.get_by_label(T("offb.forced.request.reason.label")).fill(REASON)
    if send.is_disabled():
        problems.append("Send request stays disabled for a valid reason")
    else:
        send.click()
        u.wait_pending()
        u.page.wait_for_timeout(1000)
        n = len(u.posts("forcedOffboardingRequests"))
        if n != 1:
            problems.append("Send request sent %d calls, not one" % n)
        sub = u.user_sub(u.user)
        req = forced_body(u, u.P, sub)
        u.forced.setdefault(u.P.pid, []).append(req)
        u.answer(201, req)
    u.obs["req"] = problems


@ui_step("after a 201 answer I see that the request waits for a second operator, until when")
def s_request_sent(ctx):
    u = ctx.ui
    fail_if(u.obs["req"])
    dlg_see(u, T("offb.forced.pending.heading"))
    txt = u.dialog_text()
    m = re.search(r"waits for a second operator until (.+?)\. Ask another", txt)
    assert m and re.search(r"\d", m.group(1)), "the request-sent text does not say until when: %s" % txt[:400]


def forced_pending_for(u, requested_by_user, p=None, name="P"):
    p = p or u.new_p(name=name)
    u.obs["based"] = attempt_body(p, "STOPPED", [check(AC, "NOT_POSSIBLE"), check(RD, "NOT_APPLICABLE")], "ACTIVE")
    u.forced_attempt[p.pid] = u.obs["based"]
    req = forced_body(u, p, u.user_sub(requested_by_user))
    u.forced[p.pid] = [req]
    u.obs["req_body"] = req
    return p


@ui_step("a forced request for participant P is PENDING")
def s_given_pending(ctx):
    u = ctx.ui
    forced_pending_for(u, "operator2")


@ui_step("a user with role IATTR_M opens the detail page of P")
def s_open_detail_pending(ctx):
    u = ctx.ui
    login_as(ctx, "operator1")
    u.show_detail(u.P)


@ui_step("the status field shows that a forced off-boarding waits for confirmation")
def s_see_pending_status(ctx):
    ctx.ui.must_see(T("participants.status.forcedPending"))


@ui_step("the action Review forced off-boarding replaces Off-board and the participant list shows no marker")
def s_review_replaces(ctx):
    u = ctx.ui
    p = u.P
    assert u.action(p, "reviewForced").count() == 1, "no Review forced off-boarding action on the detail page"
    assert u.page.get_by_role("button", name=re.compile(r"^Off-board")).count() == 0, "Off-board is still offered next to Review forced off-boarding"
    u.show_list()
    u.must_not_see(T("participants.status.forcedPending"), None, 800)


def open_review(u, user):
    p = u.P
    login_as_user(u, user)
    u.show_detail(p)
    u.calls = []
    u.action(p, "reviewForced").click()
    u.dlg.first.wait_for(state="visible")


def login_as_user(u, user):
    if u.user != user:
        u.fresh(user)


@ui_step("I am operator O2, not the requester, and I chose Review forced off-boarding for participant P")
def s_given_o2_review(ctx):
    u = ctx.ui
    u.user = "operator2"
    u.fresh("operator2")
    p = forced_pending_for(u, "operator1")
    open_review(u, "operator2")


@ui_step("the review dialog opens")
def s_review_opens(ctx):
    u = ctx.ui
    dlg_see(u, T("offb.forced.review.title", organization=u.P.org))


@ui_step("it shows the requester, when it was asked, the reason, the expiry and the checks that could not be performed")
def s_review_shows(ctx):
    u = ctx.ui
    u.text_visible(T("offb.result.outcome.NOT_POSSIBLE"), u.dlg.first, 8000)
    txt = u.dialog_text()
    req = u.obs["req_body"]
    problems = []
    who = u.user_sub("operator1")
    if who not in txt and "operator1" not in txt:
        problems.append("the requester is not named")
    if "asked for a forced off-boarding on" not in txt:
        problems.append("the time of the request is not shown")
    if REASON not in txt:
        problems.append("the reason is not shown as typed")
    if "The request expires on" not in txt:
        problems.append("the expiry is not shown")
    if T("offb.result.outcome.NOT_POSSIBLE") not in txt or T("offb.result.check.ACTIVE_CONTRACTS") not in txt:
        problems.append("the checks that could not be performed are not listed")
    fail_if(problems)


@ui_step("Confirm forced off-boarding sends confirmForcedOffboardingRequest once and moves to the running state; Cancel request sends cancelForcedOffboardingRequest; Close sends nothing")
def s_review_actions(ctx):
    u = ctx.ui
    p = u.P
    problems = []
    req = u.obs["req_body"]
    # Close sends nothing
    u.calls = []
    u.dlg.get_by_role("button", name=T("offb.result.close"), exact=True).click()
    u.dlg.first.wait_for(state="hidden")
    u.page.wait_for_timeout(500)
    if u.service_writes():
        problems.append("Close sent a call")
    # Cancel request
    u.show_detail(p)
    u.action(p, "reviewForced").click()
    u.dlg.first.wait_for(state="visible")
    u.calls = []
    u.dlg.get_by_role("button", name=T("offb.forced.review.cancelRequest"), exact=True).click()
    u.wait_pending()
    u.page.wait_for_timeout(800)
    cancels = [c for c in u.calls if c["method"] == "POST" and c["url"].endswith("/cancellation")]
    if len(cancels) != 1:
        problems.append("Cancel request sent %d cancellation calls" % len(cancels))
    u.answer(200, dict(req, state="CANCELLED", cancelledBy=u.user_sub("operator2")))
    if not u.text_visible(T("offb.forced.cancelled"), u.dlg.first, 10000):
        problems.append("after Cancel request the text 'forced off-boarding request is cancelled' is not shown")
    u.dlg.get_by_role("button", name=T("offb.result.close"), exact=True).click()
    u.dlg.first.wait_for(state="hidden")
    # Confirm
    u.show_detail(p)
    u.action(p, "reviewForced").click()
    u.dlg.first.wait_for(state="visible")
    u.calls = []
    u.dlg.get_by_role("button", name=T("offb.forced.review.confirm"), exact=True).click()
    u.wait_pending()
    u.page.wait_for_timeout(800)
    confirms = [c for c in u.calls if c["method"] == "POST" and c["url"].endswith("/confirmation")]
    if len(confirms) != 1:
        problems.append("Confirm sent %d confirmation calls" % len(confirms))
    if not u.text_visible(T("offb.running.title", organization=p.org), u.dlg.first, 5000):
        problems.append("after Confirm the dialog does not move to the running state")
    forced = {"id": req["id"], "requestedBy": u.user_sub("operator1"), "confirmedBy": u.user_sub("operator2"), "reason": REASON}
    u.set_status(p, "OFFBOARDED")
    u.answer(201, attempt_body(p, "FORCED", [check(AC, "NOT_POSSIBLE"), check(RD, "NOT_APPLICABLE")], "OFFBOARDED",
                               requested_by=u.user_sub("operator1"), revoked=1, forced=forced, notification="QUEUED"))
    fail_if(problems)


@ui_step("I am operator O1, the requester, and I chose Review forced off-boarding for participant P")
def s_given_o1_review(ctx):
    u = ctx.ui
    login_as(ctx, "operator1")
    p = forced_pending_for(u, "operator1")
    open_review(u, "operator1")


@ui_step("it says that another operator must confirm the request, and it has no confirm button")
def s_own_review(ctx):
    u = ctx.ui
    dlg_see(u, T("offb.forced.review.title", organization=u.P.org))
    dlg_see(u, T("offb.forced.review.ownRequest"))
    assert u.dlg.get_by_role("button", name=T("offb.forced.review.confirm"), exact=True).count() == 0, "the requester is offered Confirm forced off-boarding"


@ui_step("I can cancel my request or close the dialog")
def s_own_actions(ctx):
    u = ctx.ui
    assert u.dlg.get_by_role("button", name=T("offb.forced.review.cancelRequest"), exact=True).count() == 1, "no Cancel request for the requester"
    assert u.dlg.get_by_role("button", name=T("offb.result.close"), exact=True).count() == 1, "no Close for the requester"


@ui_step("operator O2 confirmed a forced request for participant P")
def s_given_o2_confirmed(ctx):
    u = ctx.ui
    u.fresh("operator2")
    p = forced_pending_for(u, "operator1")
    open_review(u, "operator2")
    u.dlg.get_by_role("button", name=T("offb.forced.review.confirm"), exact=True).click()
    u.wait_pending()


@ui_step("the answer is 201 with result FORCED")
def s_ans_forced(ctx):
    u = ctx.ui
    p = u.P
    req = u.obs["req_body"]
    forced = {"id": req["id"], "requestedBy": u.user_sub("operator1"), "confirmedBy": u.user_sub("operator2"), "reason": REASON}
    u.set_status(p, "OFFBOARDED")
    body = attempt_body(p, "FORCED", [check(AC, "NOT_POSSIBLE"), check(RD, "NOT_APPLICABLE")], "OFFBOARDED",
                        requested_by=u.user_sub("operator1"), revoked=2, disabled=1, forced=forced, notification="QUEUED")
    u.obs["forced_attempt"] = body
    u.answer(201, body)


@ui_step("I see the forced text, the reason, who asked and who confirmed, the checks with their outcome, the counts of revoked credentials and disabled accounts, and the e-mail state")
def s_see_forced(ctx):
    u = ctx.ui
    p = u.P
    a = u.obs["forced_attempt"]
    dlg_see(u, T("offb.result.forced.heading", organization=p.org))
    dlg_see(u, T("offb.result.forced.body"))
    txt = u.dialog_text()
    problems = []
    if "Reason: " + REASON not in txt:
        problems.append("the reason is not shown")
    for lab, user in (("Requested by: ", "operator1"), ("Confirmed by: ", "operator2")):
        if lab + u.user_sub(user) not in txt and lab + user not in txt:
            problems.append("%s is not shown with the operator" % lab.strip(": "))
    if T("offb.result.outcome.NOT_POSSIBLE") not in txt:
        problems.append("the check outcome is not shown")
    for k, key in (("revokedCredentials", "offb.result.revokedCredentials"), ("disabledAccounts", "offb.result.disabledAccounts")):
        if T(key, **{k: a[k]}) not in txt:
            problems.append("count %s is not shown" % k)
    if T("offb.result.notification.label") not in txt or T("offb.result.notification.QUEUED") not in txt:
        problems.append("the e-mail state is not shown")
    fail_if(problems)


@ui_step("I confirm or cancel a forced request for participant P")
def s_given_confirm_or_cancel(ctx):
    u = ctx.ui
    u.fresh("operator2")
    forced_pending_for(u, "operator1")


@ui_step("the answer is 409 sameOperator, 409 invalidState or 409 resourceInUse")
def s_ans_409_forced(ctx):
    u = ctx.ui
    obs = u.obs["f409"] = []
    variants = [("confirmation", "sameOperator", "offb.error.sameOperator"),
                ("confirmation", "invalidState", "offb.error.invalidState.forcedNotPending"),
                ("confirmation", "resourceInUse", "offb.error.resourceInUse.forced"),
                ("cancellation", "invalidState", "offb.error.invalidState.forcedNotPending")]
    p = u.P
    for action, ptype, key in variants:
        u.show_detail(p)
        u.action(p, "reviewForced").click()
        u.dlg.first.wait_for(state="visible")
        u.calls = []
        btn = T("offb.forced.review.confirm") if action == "confirmation" else T("offb.forced.review.cancelRequest")
        u.dlg.get_by_role("button", name=btn, exact=True).click()
        u.wait_pending()
        u.answer_error(409, ptype)
        rec = {"label": "%s %s" % (action, ptype), "text": u.text_visible(T(key, organization=p.org), u.dlg.first, 15000)}
        rec["status_line"] = u.text_visible(u.status_line("ACTIVE"), u.dlg.first, 2000)
        u.page.wait_for_timeout(2500)
        rec["calls"] = len([c for c in u.calls if c["method"] == "POST" and c["url"].endswith("/" + action)])
        rec["screen"] = u.dialog_text()[:300]
        obs.append(rec)
        u.dlg.get_by_role("button", name=T("offb.result.close"), exact=True).click()
        u.dlg.first.wait_for(state="hidden")


@ui_step("I see the error text for that answer, the status of P read again, and the UI does not send the call again by itself")
def s_see_409_forced(ctx):
    problems = []
    for r in ctx.ui.obs["f409"]:
        if not r["text"]:
            problems.append("%s: no matching error text (dialog: %s)" % (r["label"], r["screen"]))
        if not r["status_line"]:
            problems.append("%s: no status line for P read again" % r["label"])
        if r["calls"] != 1:
            problems.append("%s: the call was sent %d times" % (r["label"], r["calls"]))
    fail_if(problems)


# ----------------------------------------------------------------------------------------------- accessibility
def run_axe(u, label):
    from axe_playwright_python.sync_playwright import Axe
    u.settle()
    u.page.wait_for_timeout(500)
    res = Axe().run(u.page, options={"runOnly": {"type": "tag", "values": ["wcag2a", "wcag2aa", "wcag21a", "wcag21aa"]}})
    viol = res.response.get("violations", [])
    os_makedirs = __import__("os").makedirs
    os_makedirs("reports/a11y", exist_ok=True)
    with open("reports/a11y/%s.json" % re.sub(r"\W+", "_", label), "w") as fh:
        json.dump(viol, fh, indent=1)
    u.obs["axe"] = viol


@ui_step("I open the participant list")
def s_a11y_open_list(ctx):
    u = ctx.ui
    login_as(ctx, "operator1")
    u.new_p("ACTIVE", name="A")
    u.new_p("OFFBOARDING", name="B")
    u.new_p("OFFBOARDED", name="C")
    u.show_list()


@ui_step("I open the detail page of a participant in status Offboarding")
def s_a11y_open_detail(ctx):
    u = ctx.ui
    login_as(ctx, "operator1")
    u.new_p("OFFBOARDING")
    u.show_detail(u.P)


@ui_step("I open the Off-board confirmation dialog on the list")
def s_a11y_open_dialog(ctx):
    u = ctx.ui
    login_as(ctx, "operator1")
    u.new_p("ACTIVE")
    u.show_list()
    u.open_action(u.P, "offboard")
    dlg_see(u, T("offb.confirm.title", organization=u.P.org))


@ui_step("I open the result of a stopped off-boarding on the list")
def s_a11y_open_result(ctx):
    u = ctx.ui
    login_as(ctx, "operator1")
    attempt_for(ctx)
    stopped_with_mock(u, [check(AC, "FAILED", 2), check(RD, "NOT_POSSIBLE")])
    dlg_see(u, T("offb.result.stopped.heading"))


@ui_step("I run an accessibility check for WCAG 2.1 level AA")
def s_a11y_run(ctx):
    u = ctx.ui
    run_axe(u, ctx.scenario.name)


@ui_step("the check reports no violations")
def s_a11y_none(ctx):
    viol = ctx.ui.obs["axe"]
    lines = []
    for v in viol:
        nodes = "; ".join(" ".join((n.get("html") or "").split())[:100] for n in v.get("nodes", [])[:3])
        lines.append("%s (%s, %d element(s)): %s | e.g. %s" % (v["id"], v.get("impact"), len(v.get("nodes", [])), v.get("help"), nodes))
    assert not viol, "%d accessibility violation(s): %s" % (len(viol), " || ".join(lines))
