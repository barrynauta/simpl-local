"""Browser steps of the @ui scenarios (step 60). All start with 'in the UI'."""
import json
import re
import time

from behave import step, use_step_matcher

from lib import helpers, tokens, ui as uilib
from lib.ui import UI_URL, LIST_PATH, norm, pattern, t

use_step_matcher("re")

REASON = helpers.DEFAULT_REASON
STATUS_LABELS = {"Active": "ACTIVE", "Offboarding": "OFFBOARDING", "Offboarded": "OFFBOARDED"}
OFFB_POST = r"/v1/participants/{}/offboardings$"
FORCED_CREATE = r"/v1/participants/[^/]+/forcedOffboardingRequests$"
CONFIRM = r"/forcedOffboardingRequests/[^/]+/confirmation$"
CANCEL = r"/forcedOffboardingRequests/[^/]+/cancellation$"


def UI_STEP(text):
    return step(r"in the UI " + text)


# ---- helpers -----------------------------------------------------------------
def P(context):
    return context.participants["P"]


def ensure_p(context, name="P"):
    """P, an ACTIVE consumer whose checks pass, with one account, unless the scenario made it already."""
    if name not in context.participants:
        p = helpers.new_participant(context, name)
        p.add_agent("a")
        p.add_user("U1")
        p.apply()
    return context.participants[name]


def with_status(context, name, status):
    p = ensure_p(context, name)
    p.status = status
    for c in p.credentials.values():
        c.status = "REVOKED" if status == "OFFBOARDED" else "SUSPENDED"
    p.apply()
    return p


def post_regex(p):
    return OFFB_POST.format(p.id)


def offboard_from_here(context, p, reason=REASON):
    """Start from the detail page if the scenario is on it, else from the list, and confirm."""
    ui = context.ui
    if not (ui.dialog_open() and ui.reason_field().count()):
        ui.choose_offboard(p, repeat=p.status == "OFFBOARDING")
    context.sent_ui_reason = reason
    ui.confirm_reason(reason)


def run_attempt(context, p, heading_key):
    offboard_from_here(context, p)
    context.ui.expect_dialog(t(heading_key, organization=p.organization), 75)


def stopped_with(context, checks):
    p = ensure_p(context)
    if checks == "only NOT_POSSIBLE checks":
        p.agent("a").answers = [("status", 404)]
    elif checks == "only FAILED checks":
        p.agent("a").answers = [("summary", 1, 0)]
    elif checks == "one FAILED, one NOT_POSSIBLE":
        p.roles = ["PROVIDER", "CONSUMER"]
        p.agent("a").answers = [("summary", 1, 0)]
        p.catalogue = ("status", 503)
    else:
        raise AssertionError(f"unknown case {checks}")
    p.apply()
    run_attempt(context, p, "offb.result.stopped.heading")


def check_row(context, check):
    """The smallest block of the dialog that holds the check's name and an outcome."""
    ui = context.ui
    name = t(f"offb.result.check.{check}")
    other = t("offb.result.check." + ("ACTIVE_CONTRACTS" if check != "ACTIVE_CONTRACTS"
                                      else "ACTIVE_RESOURCE_DESCRIPTIONS"))
    outcomes = ["Passed:", "Failed:", t("offb.result.outcome.NOT_POSSIBLE"), t("offb.result.outcome.NOT_APPLICABLE")]
    script = """(root, [name, other, outcomes]) => {
        const norm = s => (s || '').split(/\\s+/).join(' ');
        let best = null;
        for (const e of root.querySelectorAll('*')) {
            const text = norm(e.innerText);
            if (!text.includes(name) || text.includes(other) || !outcomes.some(o => text.includes(o))) continue;
            if (best === null || text.length < best.length) best = text;
        }
        return best;
    }"""
    return ui.wait(lambda: ui.dialog().evaluate(script, [name, other, outcomes]), f"a result row for {name!r}")


def expect_status_now(context, status, seconds=15):
    context.ui.expect_dialog(t("offb.result.statusNow", status=t(f"participants.status.{status}")), seconds)


def expect_shown_status(context, label):
    """The status of P wherever the user is: dialog status line, detail field or list row."""
    ui, p, status = context.ui, P(context), STATUS_LABELS[label]
    if ui.dialog_open():
        expect_status_now(context, status)
    elif ui.on_detail(p):
        ui.expect_detail_status(status)
    else:
        ui.expect_row_status(p, status)


def disabled_confirm(context, button):
    ui = context.ui
    ui.wait(lambda: ui.dialog_button(button).count() and ui.is_disabled(ui.dialog_button(button)),
            f"{button!r} disabled")


# ---- login and setup ---------------------------------------------------------
@UI_STEP(r'I am logged in as "(?P<user>[\w-]+)"')
def logged_in(context, user):
    context.ui.login(user)


@UI_STEP(r"the list holds the ACTIVE participant P (?:that is not the authority|whose checks pass)")
def holds_active(context):
    ensure_p(context)


@UI_STEP(r"the list holds the (?P<status>OFFBOARDING|OFFBOARDED) participant P")
def holds_status(context, status):
    with_status(context, "P", status)


@UI_STEP(r"the list holds the participant P that is (?P<case>OFFBOARDED|the governance authority|"
         r"without isAuthority|ACTIVE, seen by a NOTARY only)")
def holds_case(context, case):
    if case == "OFFBOARDED":
        with_status(context, "P", "OFFBOARDED")
        return
    p = ensure_p(context)
    if case == "the governance authority":
        p.authority = True
        p.apply()
    elif case == "without isAuthority":
        context.ui.no_authority_flag.add(p.id)


@UI_STEP(r"the list holds Active, Offboarding and Offboarded participants")
def holds_all(context):
    ensure_p(context, "P")
    with_status(context, "Q", "OFFBOARDING")
    with_status(context, "G", "OFFBOARDED")


@UI_STEP(r"the list holds 25 Offboarding and Offboarded participants")
def holds_25(context):
    for i in range(25):
        p = helpers.new_participant(context, f"L{i:02d}")
        p.status = "OFFBOARDING" if i % 2 == 0 else "OFFBOARDED"
        p.apply()


@UI_STEP(r"an off-boarding of P was interrupted")
def was_interrupted(context):
    p = ensure_p(context)
    p.cred("a").revoke_fail = 503
    p.apply()
    r = helpers.offboard(context, "P", user="operator1", keep=False)
    helpers.expect_status(r, 201)
    assert r.json()["result"] == "INTERRUPTED", f"setup: {r.json()}"
    p.cred("a").revoke_fail = None
    p.apply()
    assert p.status == "OFFBOARDING", f"setup: P is {p.status}"
    context.ui.mark = len(context.ui.requests)


@UI_STEP(r'"(?P<user>[\w-]+)" has requested a forced off-boarding of P')
def has_requested(context, user):
    p = ensure_p(context)
    helpers.make_forceable(context, "P")
    r = helpers.create_request(context, "P", user=user, keep=False)
    helpers.expect_status(r, 201)
    context.forced = r.json()
    context.forced_by = user
    assert p.status == "ACTIVE"


@UI_STEP(r"I reached the detail page of P from the participant list")
def reached_detail(context):
    p = ensure_p(context)
    context.ui.open_detail_from_list(p)


@UI_STEP(r"I started from the detail page of P")
def started_from_detail(context):
    context.ui.open_detail_from_list(P(context))


# ---- interceptions -----------------------------------------------------------
@UI_STEP(r"the off-boarding of P answers after (?P<seconds>\d+) seconds")
def answers_after(context, seconds):
    p = ensure_p(context)
    context.delay = int(seconds)
    context.ui.intercept("POST", post_regex(p), lambda route: context.ui.hold(route, int(seconds)))


def rule(context, method, regex, code, kind, before=None):
    def handler(route):
        if before:
            before()
        context.ui.fulfill_problem(route, code, kind)
    context.ui.intercept(method, regex, handler)


@UI_STEP(r'the off-boarding of P answers (?P<code>\d{3}) "(?P<kind>\w+)"')
def answers_problem(context, code, kind):
    ui, p = context.ui, ensure_p(context)

    def before():
        if kind == "resourceNotFound":
            p.exists = False
            p.apply()
        if kind == "authenticationRequired":
            ui.bctx.clear_cookies()  # the session has ended, at Keycloak too

    rule(context, "POST", post_regex(p), int(code), kind, before)


@UI_STEP(r'the off-boarding of P answers (?P<code>\d{3}) "(?P<kind>\w+)" and P is then read as '
         r"(?P<read>OFFBOARDED|OFFBOARDING|ACTIVE|the governance authority)")
def answers_then_read(context, code, kind, read):
    p = ensure_p(context)
    context.read_as = read

    def before():
        if read == "the governance authority":
            p.authority = True
        else:
            p.status = read
        p.apply()

    rule(context, "POST", post_regex(p), int(code), kind, before)


@UI_STEP(r"the off-boarding of P answers (?P<code>\d{3}) with (?P<what>problem type \w+|no problem body)")
def answers_with(context, code, what):
    p = ensure_p(context)
    if what == "no problem body":
        context.ui.intercept("POST", post_regex(p), lambda route: route.fulfill(
            status=int(code), content_type="text/plain", body="short and stout"))
    else:
        rule(context, "POST", post_regex(p), int(code), what.rsplit(" ", 1)[1])


@UI_STEP(r"the off-boarding of P (?P<case>gets no answer for 80 seconds|loses the connection)")
def no_answer(context, case):
    p = ensure_p(context)
    if case == "loses the connection":
        handler = lambda route: route.abort("connectionfailed")  # noqa: E731
    else:
        handler = lambda route: context.ui.hold(route, 3600)  # noqa: E731  never released
    context.ui.intercept("POST", post_regex(p), handler)


@UI_STEP(r'the (?P<action>confirm|cancel) of the request answers 409 "(?P<kind>\w+)"')
def decision_answers(context, action, kind):
    rule(context, "POST", CONFIRM if action == "confirm" else CANCEL, 409, kind)


# ---- list and detail actions ---------------------------------------------------
@UI_STEP(r"I open the participant list")
def open_list(context):
    context.ui.open_list()


@UI_STEP(r"I return to the participant list")
def return_to_list(context):
    ui = context.ui
    if ui.dialog_open():
        ui.click_dialog(t("offb.result.close"))
        ui.wait(lambda: not ui.dialog_open(), "the dialog closed")
    if not ui.on_list():
        ui.page.get_by_role("link", name=t("participants.detail.back")).click()
    ui.wait(ui.on_list, "the participant list")


@UI_STEP(r"I open the detail page of P from the list")
def open_detail(context):
    context.ui.open_detail_from_list(P(context))


@UI_STEP(r"I open the detail page of an Offboarding participant")
def open_detail_offboarding(context):
    context.ui.open_detail_from_list(context.participants["Q"])


@UI_STEP(r"I choose Off-board for P")
def choose_offboard(context):
    context.ui.choose_offboard(P(context))


@UI_STEP(r"I choose repeat off-boarding for P")
def choose_repeat(context):
    ui = context.ui
    if ui.dialog_open() and ui.dialog_button(t("offb.result.repeat")).count():
        ui.click_dialog(t("offb.result.repeat"))
    else:
        ui.choose_offboard(P(context), repeat=True)


@UI_STEP(r"I choose repeat off-boarding in the dialog")
def repeat_in_dialog(context):
    context.ui.mark = len(context.ui.requests)
    context.ui.click_dialog(t("offb.result.repeat"))


@UI_STEP(r'I off-board P with the reason "(?P<reason>[^"]+)"')
def offboard_with_reason(context, reason):
    offboard_from_here(context, P(context), reason)


@UI_STEP(r"I confirm the off-boarding of P with a valid reason")
def confirm_valid(context):
    context.confirmed_at = time.time()
    offboard_from_here(context, ensure_p(context))


@UI_STEP(r"I confirm with a valid reason")
def confirm_open(context):
    context.ui.confirm_reason(REASON + " Second try.")


@UI_STEP(r"I cancel the dialog")
def cancel_dialog(context):
    context.ui.click_dialog(t("offb.confirm.cancel"))


@UI_STEP(r'I type the reason "(?P<reason>.*)" and leave the field')
def type_reason(context, reason):
    value = {"(empty)": "", "(30 spaces)": " " * 30}.get(reason, reason)
    field = context.ui.reason_field()
    field.click()
    if value:
        field.press_sequentially(value)
    field.press("Tab")


# ---- outcomes of attempts ------------------------------------------------------
@UI_STEP(r"I off-board P and the attempt stops with (?P<checks>.+)")
def stops_with(context, checks):
    stopped_with(context, checks)


@UI_STEP(r"I off-board P and the result is COMPLETED")
def result_completed(context):
    run_attempt(context, ensure_p(context), "offb.result.completed.heading")


@UI_STEP(r"I off-board P whose contract check finds 2 active items")
def two_active(context):
    p = ensure_p(context)
    p.agent("a").answers = [("summary", 2, 0)]
    p.apply()
    run_attempt(context, p, "offb.result.stopped.heading")


@UI_STEP(r"I off-board P whose contract check is NOT_POSSIBLE")
def contract_not_possible(context):
    stopped_with(context, "only NOT_POSSIBLE checks")


@UI_STEP(r"I off-board P with 2 active agreements and 3 active resource descriptions")
def both_failed(context):
    p = ensure_p(context)
    p.roles = ["PROVIDER", "CONSUMER"]
    p.agent("a").answers = [("summary", 2, 0)]
    p.catalogue = ("count", 3)
    p.apply()
    run_attempt(context, p, "offb.result.stopped.heading")


@UI_STEP(r"I off-board P and a revocation fails")
def revocation_fails(context):
    p = ensure_p(context)
    p.cred("a").revoke_fail = 503
    p.apply()
    run_attempt(context, p, "offb.result.interrupted.heading")


@UI_STEP(r"I off-board the consumer P whose contract check finds 1 active item")
def consumer_one(context):
    p = ensure_p(context)
    p.agent("a").answers = [("summary", 1, 0)]
    p.apply()
    run_attempt(context, p, "offb.result.stopped.heading")


@UI_STEP(r"I off-board P, who has no e-mail address, 2 credentials and 1 account")
def no_email(context):
    p = ensure_p(context)
    p.email = None
    p.add_agent("b")
    p.apply()
    run_attempt(context, p, "offb.result.completed.heading")


@UI_STEP(r"the off-boarding of P stopped because the contract check was not possible")
def stopped_not_possible(context):
    stopped_with(context, "only NOT_POSSIBLE checks")


# ---- list and detail assertions --------------------------------------------------
def next_to_credential_actions(context, scope, p):
    ui = context.ui
    ui.wait(lambda: ui.offboard_control(scope, p).count(), "the Off-board action")
    for key in ("participants.action.revoke", "participants.action.suspend"):
        ui.wait(lambda: ui.controls(scope, re.compile("^" + re.escape(t(key)) + r"\b")).count(),
                f"the {t(key)} action next to Off-board")


@UI_STEP(r"the row of P offers Off-board next to Revoke and Suspend")
def row_offers(context):
    next_to_credential_actions(context, context.ui.wait_row(P(context)), P(context))


@UI_STEP(r"the page offers Off-board next to Revoke and Suspend")
def page_offers(context):
    next_to_credential_actions(context, context.ui.page, P(context))


@UI_STEP(r"the row of P offers no Off-board action")
def row_no_offboard(context):
    ui, p = context.ui, P(context)
    row = ui.wait_row(p)
    ui.pause(1)
    assert ui.offboard_control(row, p).count() == 0, f"Off-board is offered: {row.inner_text()!r}"


@UI_STEP(r"the page offers no Off-board action")
def page_no_offboard(context):
    ui, p = context.ui, P(context)
    ui.expect_detail(p)
    ui.pause(1.5)
    assert ui.offboard_control(ui.page, p).count() == 0, f"Off-board is offered: {ui.shown()!r}"


@UI_STEP(r"the (?P<where>row of P|page) offers repeat off-boarding and not Off-board")
def offers_repeat(context, where):
    ui, p = context.ui, P(context)
    scope = ui.wait_row(p) if where == "row of P" else ui.page
    ui.wait(lambda: ui.repeat_control(scope, p).count(), "the repeat off-boarding action")
    ui.pause(0.5)
    assert ui.offboard_control(scope, p).count() == 0, "Off-board is offered too"


@UI_STEP(r"the row of P shows status Offboarding without the repeat action")
def row_without_repeat(context):
    ui, p = context.ui, P(context)
    ui.expect_row_status(p, "OFFBOARDING")
    ui.pause(0.5)
    assert ui.repeat_control(ui.row(p), p).count() == 0, "the repeat action is offered to a read-only user"


@UI_STEP(r"the row of P shows status (?P<label>Active|Offboarding|Offboarded)")
def row_shows(context, label):
    context.ui.expect_row_status(P(context), STATUS_LABELS[label])


@UI_STEP(r"P is shown with status (?P<label>Active|Offboarding|Offboarded)")
def shown_status(context, label):
    expect_shown_status(context, label)


# ---- confirmation dialog -------------------------------------------------------
@UI_STEP(r"the confirmation dialog for P is shown")
def confirmation_shown(context):
    ui, p = context.ui, P(context)
    # after an interrupted attempt P is Offboarding, so the repeat confirmation is the right one
    repeat = p.status == "OFFBOARDING" or "AC_OFFB-19_AC6" in context.tags_now
    key = "offb.confirmRepeat.title" if repeat else "offb.confirm.title"
    ui.expect_dialog(t(key, organization=p.organization))
    ui.expect_dialog(t("offb.confirm.participantId", participantId=p.id))
    ui.expect_dialog(t("offb.confirm.final"))


@UI_STEP(r"no call to the Offboarding service has been made")
def no_call(context):
    context.ui.pause(1.5)
    assert not context.ui.writes(), f"calls were sent: {context.ui.writes()}"


@UI_STEP(r"no further call to the Offboarding service has been made")
def no_further_call(context):
    context.ui.pause(1.5)
    sent = context.ui.writes(context.ui.mark)
    assert not sent, f"calls were sent: {sent}"


@UI_STEP(r"the confirm button is disabled")
def confirm_disabled(context):
    disabled_confirm(context, t("offb.confirm.submit"))


@UI_STEP(r"the reason error is shown and linked to the field")
def reason_error(context):
    ui = context.ui
    error = t("offb.confirm.reason.error")
    ui.expect_dialog(error)
    script = """e => ((e.getAttribute('aria-describedby') || '') + ' ' + (e.getAttribute('aria-errormessage') || ''))
        .split(/\\s+/).filter(Boolean).map(id => (document.getElementById(id) || {}).textContent || '').join(' ')"""
    ui.wait(lambda: error in norm(ui.reason_field().evaluate(script)),
            "the error text in the field's aria-describedby or aria-errormessage")


@UI_STEP(r"the reason field is empty")
def reason_empty(context):
    ui = context.ui
    ui.expect_dialog(t("offb.confirmRepeat.title", organization=P(context).organization))
    value = ui.reason_field().input_value()
    assert value == "", f"the reason field holds {value!r}"


@UI_STEP(r"exactly one off-boarding POST for P was sent with that reason")
def one_post_with_reason(context):
    context.ui.expect_dialog(t("offb.result.completed.heading", organization=P(context).organization), 75)
    context.ui.pause(1)
    sent = context.ui.calls("POST", post_regex(P(context)))
    assert len(sent) == 1, f"{len(sent)} POSTs were sent"
    assert json.loads(sent[0]["body"]).get("reason") == context.sent_ui_reason, sent[0]["body"]


@UI_STEP(r"one more off-boarding POST for P was sent")
def one_more(context):
    ui = context.ui
    ui.wait(lambda: ui.calls("POST", post_regex(P(context)), ui.mark), "a new off-boarding POST")
    ui.pause(1)
    sent = ui.calls("POST", post_regex(P(context)), ui.mark)
    assert len(sent) == 1, f"{len(sent)} POSTs were sent"


@UI_STEP(r"the off-boarding POST for P was sent only once")
def only_once(context):
    context.ui.pause(3)
    sent = context.ui.calls("POST", post_regex(P(context)))
    assert len(sent) == 1, f"{len(sent)} POSTs were sent"


# ---- running state ---------------------------------------------------------------
def expect_running(context):
    ui = context.ui
    ui.expect_dialog(t("offb.running.title", organization=P(context).organization))
    ui.expect_dialog(t("offb.running.keepOpen"))


@UI_STEP(r"the dialog says that the off-boarding of P is running")
def says_running(context):
    expect_running(context)


@UI_STEP(r"after 60 seconds the dialog still says that the off-boarding of P is running")
def still_running(context):
    context.ui.pause(max(0, context.confirmed_at + 61 - time.time()))
    expect_running(context)


@UI_STEP(r"the result is shown once the answer arrived")
def result_arrives(context):
    context.ui.expect_dialog(t("offb.result.completed.heading", organization=P(context).organization),
                             context.delay + 30)


@UI_STEP(r"I press Escape and click outside the dialog")
def escape_and_outside(context):
    ui = context.ui
    expect_running(context)
    ui.page.keyboard.press("Escape")
    ui.pause(0.3)
    ui.page.mouse.click(5, 450)
    ui.pause(0.7)


@UI_STEP(r"the dialog is still open")
def still_open(context):
    expect_running(context)


def attempt_to_leave(context, act):
    ui = context.ui
    context.url_before = ui.page.url
    context.questions_before = len(ui.browser_dialogs)
    act()


@UI_STEP(r"I follow a link inside the application")
def follow_link(context):
    link = context.ui.page.locator("a", has_text=t("participants.detail.back")).first
    # the modal covers the link, so its click is dispatched to it
    attempt_to_leave(context, lambda: link.dispatch_event("click"))


@UI_STEP(r"I use the browser's Back button")
def browser_back(context):
    attempt_to_leave(context, lambda: context.ui.page.evaluate("setTimeout(() => history.back(), 0)"))


@UI_STEP(r"I am asked whether to leave and I stay")
def asked_and_stay(context):
    ui = context.ui
    warning = norm(t("offb.running.leaveWarning"))

    def asked():
        new = ui.browser_dialogs[context.questions_before:]
        if any(warning == norm(message) for _, message in new):
            return "native"
        return "page" if warning in ui.body_text() else None

    if ui.wait(asked, "the question with the leave warning text") == "page":
        ui.page.get_by_role("button", name=re.compile(r"stay|cancel|^no\b", re.I)).last.click()
    ui.pause(1)
    assert ui.page.url == context.url_before, f"left the page: {ui.page.url}"
    expect_running(context)


@UI_STEP(r"I reload the page and dismiss the browser's question")
def reload_dismiss(context):
    attempt_to_leave(context, lambda: context.ui.page.evaluate("setTimeout(() => location.reload(), 0)"))


@UI_STEP(r"the browser asked before leaving")
def browser_asked(context):
    ui = context.ui
    ui.wait(lambda: any(kind == "beforeunload" for kind, _ in ui.browser_dialogs[context.questions_before:]),
            "the browser's leave question")
    ui.pause(0.5)
    expect_running(context)


# ---- keyboard and focus ------------------------------------------------------------
FOCUS = """() => { const e = document.activeElement || document.body;
    const labelled = (e.getAttribute('aria-labelledby') || '').split(/\\s+/).filter(Boolean)
        .map(id => (document.getElementById(id) || {}).textContent || '').join(' ');
    const dialog = e.closest('[role=dialog],[role=alertdialog],dialog');
    return { tag: e.tagName, role: e.getAttribute('role'), tabindex: e.getAttribute('tabindex'),
        label: e.getAttribute('aria-label') || '', labelled, text: (e.innerText || '').slice(0, 600),
        inDialog: !!dialog,
        wrapsDialog: e !== document.body && !!e.querySelector('[role=dialog],[role=alertdialog],dialog') }; }"""

WATCH = """() => { window.__left = []; let outside = 0;
    setInterval(() => {
        const sel = '[role=dialog],[role=alertdialog],dialog[open]';
        const open = [...document.querySelectorAll(sel)].filter(d => d.getClientRects().length);
        const a = document.activeElement;
        const inside = !open.length || open.some(d => d.contains(a) || (a !== document.body && a.contains(d)));
        outside = inside ? 0 : outside + 1;
        if (outside === 3) window.__left.push(a.tagName + ' ' + (a.textContent || '').slice(0, 60));
    }, 50); }"""


def focus(context):
    return context.ui.page.evaluate(FOCUS)


def name_of(f):
    return norm(f["label"] or f["labelled"] or f["text"])


def tab_to(context, names, limit=80):
    seen = []
    for _ in range(limit):
        f = focus(context)
        if name_of(f) in names:
            return
        seen.append(name_of(f)[:40])
        context.ui.page.keyboard.press("Tab")
    raise AssertionError(f"Tab never reached {names}; passed {seen[-25:]}")


@UI_STEP(r"I off-board P from the list using only the keyboard")
def keyboard_offboard(context):
    ui, p = context.ui, P(context)
    ui.open_list()
    ui.wait_row(p)
    tab_to(context, [t("participants.action.offboard.aria", organization=p.organization)])
    ui.page.keyboard.press("Enter")
    ui.wait(ui.dialog_open, "the off-boarding dialog")
    ui.page.evaluate(WATCH)
    ui.wait(lambda: name_of(focus(context)) == t("offb.confirm.cancel"), "initial focus on Cancel", 5)
    for _ in range(10):
        if focus(context)["tag"] == "TEXTAREA":
            break
        ui.page.keyboard.press("Shift+Tab")
    assert focus(context)["tag"] in ("TEXTAREA", "INPUT"), f"the reason field is not reached: {focus(context)}"
    ui.page.keyboard.type(REASON)
    tab_to(context, [t("offb.confirm.submit")], 10)
    ui.page.keyboard.press("Enter")


@UI_STEP(r"while running the focus is on the dialog")
def focus_running(context):
    ui = context.ui
    expect_running(context)
    title = t("offb.running.title", organization=P(context).organization)

    def on_dialog():
        f = focus(context)
        container = f["role"] in ("dialog", "alertdialog") or f["tag"] == "DIALOG" or f["wrapsDialog"] \
            or (f["inDialog"] and f["tabindex"] == "-1" and title in norm(f["labelled"] or f["label"]))
        assert container, f"focus is on {f['tag']} role={f['role']} {name_of(f)[:80]!r}"
        return True

    ui.wait(on_dialog, "focus on the dialog itself", 4)


@UI_STEP(r"with the result shown the focus is on its heading")
def focus_result(context):
    ui = context.ui
    heading = t("offb.result.completed.heading", organization=P(context).organization)
    ui.expect_dialog(heading, 40)

    def on_heading():
        f = focus(context)
        assert (re.fullmatch(r"H[1-6]", f["tag"]) or f["role"] == "heading") and heading in norm(f["text"]), \
            f"focus is on {f['tag']} {name_of(f)[:80]!r}"
        return True

    ui.wait(on_heading, "focus on the result heading", 5)


@UI_STEP(r"the focus never left the open dialog")
def never_left(context):
    ui = context.ui
    for _ in range(6):
        ui.page.keyboard.press("Tab")
        ui.pause(0.2)
        assert focus(context)["inDialog"], f"Tab left the dialog: {focus(context)}"
    left = ui.page.evaluate("window.__left")
    assert not left, f"focus left the open dialog: {left}"


@UI_STEP(r"I close the result with the keyboard")
def close_keyboard(context):
    ui = context.ui
    tab_to(context, [t("offb.result.close")], 10)
    ui.page.keyboard.press("Enter")
    ui.wait(lambda: not ui.dialog_open(), "the dialog closed")


@UI_STEP(r"the focus is on the organisation link of P or on the list heading")
def focus_after(context):
    p = P(context)

    def right_place():
        f = focus(context)
        link = f["tag"] == "A" and p.organization in name_of(f)
        heading = (f["tag"].startswith("H") or f["role"] == "heading") \
            and name_of(f) == t("participants.list.title")
        assert link or heading, f"focus is on {f['tag']} {name_of(f)[:80]!r}"
        return True

    context.ui.wait(right_place, "focus on the organisation link or the list heading", 8)


# ---- results -------------------------------------------------------------------------
@UI_STEP(r"the completed (?:result|text) is shown")
def completed_shown(context):
    org = P(context).organization
    context.ui.expect_dialog(t("offb.result.completed.heading", organization=org), 75)
    context.ui.expect_dialog(t("offb.result.completed.body", organization=org))


@UI_STEP(r"the stopped text is shown")
def stopped_shown(context):
    context.ui.expect_dialog(t("offb.result.stopped.heading"))
    context.ui.expect_dialog(t("offb.result.stopped.body", organization=P(context).organization))


@UI_STEP(r"the interrupted text is shown")
def interrupted_shown(context):
    context.ui.expect_dialog(t("offb.result.interrupted.heading"))
    context.ui.expect_dialog(t("offb.result.interrupted.body", organization=P(context).organization))


@UI_STEP(r"the contract check is shown as failed with 2 active items")
def contract_failed(context):
    row = check_row(context, "ACTIVE_CONTRACTS")
    assert t("offb.result.outcome.FAILED", activeCount=2) in row, row


@UI_STEP(r"the contract check is shown as not possible, not as failed")
def contract_np(context):
    row = check_row(context, "ACTIVE_CONTRACTS")
    assert t("offb.result.outcome.NOT_POSSIBLE") in row, row
    assert "Failed:" not in row, row


@UI_STEP(r"both failed checks are shown with the counts 2 and 3")
def both_counts(context):
    for check, n in (("ACTIVE_CONTRACTS", 2), ("ACTIVE_RESOURCE_DESCRIPTIONS", 3)):
        row = check_row(context, check)
        assert t("offb.result.outcome.FAILED", activeCount=n) in row, row


@UI_STEP(r"the resource description check is shown neither as failed nor as not possible")
def not_applicable(context):
    row = check_row(context, "ACTIVE_RESOURCE_DESCRIPTIONS")
    assert t("offb.result.outcome.NOT_APPLICABLE") in row, row
    assert "Failed:" not in row and t("offb.result.outcome.NOT_POSSIBLE") not in row, row


@UI_STEP(r"P is shown with status Offboarding and the repeat off-boarding action")
def offboarding_with_repeat(context):
    ui = context.ui
    expect_status_now(context, "OFFBOARDING")
    ui.wait(lambda: ui.dialog_button(t("offb.result.repeat")).count(), "the repeat off-boarding button")
    ui.mark = len(ui.requests)
    P(context).status = "OFFBOARDING"


@UI_STEP(r"I am told that no e-mail was sent and that P must be informed another way")
def told_no_email(context):
    context.ui.expect_dialog(t("offb.result.notification.NO_ADDRESS"))


@UI_STEP(r"the counts 2 revoked credentials and 1 disabled account are shown")
def counts(context):
    context.ui.expect_dialog(t("offb.result.revokedCredentials", revokedCredentials=2))
    context.ui.expect_dialog(t("offb.result.disabledAccounts", disabledAccounts=1))


@UI_STEP(r"the what next text shown is (?P<which>inform the participant only|wait and try again only|both texts)")
def what_next(context, which):
    ui = context.ui
    inform = t("offb.result.stopped.next.failed")
    wait = t("offb.result.stopped.next.notPossible")
    want = {"inform the participant only": (True, False), "wait and try again only": (False, True),
            "both texts": (True, True)}[which]
    for text, wanted in zip((inform, wait), want):
        if wanted:
            ui.expect_dialog(text)
    text = ui.dialog_text()
    assert ((norm(inform) in text), (norm(wait) in text)) == want, text


# ---- errors ----------------------------------------------------------------------------
def error_key(context, kind):
    if "AC_OFFB-27_AC7" in context.tags_now:
        return {"sameOperator": "offb.error.sameOperator",
                "invalidState": "offb.error.invalidState.forcedNotPending",
                "resourceInUse": "offb.error.resourceInUse.forced"}[kind]
    return f"offb.error.{kind}"


@UI_STEP(r'the error text for "(?P<kind>\w+)" is shown')
def error_for(context, kind):
    context.ui.expect_dialog(t(error_key(context, kind), organization=P(context).organization))


@UI_STEP(r"the error text for (?P<read>OFFBOARDED|ACTIVE|the governance authority) is shown, "
         r"not the detail of the problem")
def error_for_read(context, read):
    key = {"OFFBOARDED": "offb.error.invalidState.offboarded",
           "the governance authority": "offb.error.invalidState.authority",
           "ACTIVE": "offb.error.invalidState"}[read]
    context.ui.expect_dialog(t(key, organization=P(context).organization))
    assert "4711" not in context.ui.body_text(), "the detail of the problem is shown"


@UI_STEP(r"P is shown with the status that was read")
def status_that_was_read(context):
    expect_status_now(context, "ACTIVE" if context.read_as == "the governance authority" else context.read_as)


@UI_STEP(r"P is shown with the status read again")
def status_read_again(context):
    ui, p = context.ui, P(context)
    expect_status_now(context, p.status, 20)
    posts = [i for i, r in enumerate(ui.requests) if r["method"] == "POST" and r["path"].startswith("/v1/")]
    assert posts, "no call to the Offboarding service was sent"
    reads = ui.calls("GET", rf"/tier1/v2/participants/{p.id}(/status)?$", posts[-1] + 1)
    assert reads, "P was not read again from the Identity Provider after the call"


@UI_STEP(r"the text that another off-boarding is running is shown")
def another_running(context):
    context.ui.expect_dialog(t("offb.error.resourceInUse", organization=P(context).organization))


@UI_STEP(r"I close the error")
def close_error(context):
    context.ui.click_dialog(t("offb.result.close"))


@UI_STEP(r"the participant list is shown without P")
def list_without_p(context):
    ui, p = context.ui, P(context)
    ui.wait(lambda: ui.on_list() and ui.has_heading(t("participants.list.title")), "the participant list")
    ui.pause(2)
    assert ui.row(p).count() == 0, "P is still listed"


@UI_STEP(r"the session ended text is shown without a status line for P")
def session_ended(context):
    ui = context.ui
    ui.expect_dialog(t("offb.error.authenticationRequired"))
    ui.pause(2)
    text = ui.dialog_text()
    assert "Status now:" not in text and "could not be read" not in text, text


@UI_STEP(r"the Keycloak login page is shown")
def keycloak_login(context):
    ui = context.ui
    ui.wait(lambda: ui.page.url.startswith(uilib.KEYCLOAK + "/realms/")
            and ui.page.locator("input[name=password]").is_visible(), "the Keycloak login page", 20)


@UI_STEP(r"the (?P<which>invalid input|format cannot be answered|unexpected answer) text is shown")
def text_shown(context, which):
    key = {"invalid input": "offb.error.invalidInput", "format cannot be answered": "offb.error.notAcceptable",
           "unexpected answer": "offb.error.unknown"}[which]
    context.ui.expect_dialog(t(key))


@UI_STEP(r"within 80 seconds the no answer text is shown")
def no_answer_shown(context):
    context.ui.expect_dialog(t("offb.error.noAnswer"), max(1, context.confirmed_at + 80 - time.time()))


@UI_STEP(r"the error state shows P as Offboarding and offers repeat off-boarding")
def error_offboarding(context):
    ui = context.ui
    ui.expect_dialog(t("offb.error.internalError"))
    expect_status_now(context, "OFFBOARDING")
    ui.wait(lambda: ui.dialog_button(t("offb.result.repeat")).count(), "the repeat off-boarding button")


@UI_STEP(r"the repeat confirmation is shown and no further call was made")
def repeat_confirmation(context):
    ui = context.ui
    ui.expect_dialog(t("offb.confirmRepeat.title", organization=P(context).organization))
    ui.pause(1.5)
    assert not ui.writes(ui.mark), ui.writes(ui.mark)


# ---- forced off-boarding ---------------------------------------------------------------
@UI_STEP(r"the action Request forced off-boarding is (?P<shown>shown|not shown)")
def request_action(context, shown):
    ui = context.ui
    button = t("offb.result.requestForced")
    ui.expect_dialog(t("offb.result.stopped.heading"))
    if shown == "shown":
        ui.wait(lambda: ui.dialog_button(button).count(), f"the button {button!r}")
    else:
        ui.pause(1)
        assert ui.dialog_button(button).count() == 0, "the forced request is offered"


@UI_STEP(r"I choose Request forced off-boarding")
def choose_forced(context):
    context.ui.click_dialog(t("offb.result.requestForced"))
    context.ui.expect_dialog(t("offb.forced.request.title", organization=P(context).organization))


@UI_STEP(r"the dialog shows the checks that could not be performed and that a second operator must confirm")
def forced_dialog(context):
    ui = context.ui
    ui.expect_dialog(t("offb.result.check.ACTIVE_CONTRACTS"))
    ui.expect_dialog(t("offb.result.outcome.NOT_POSSIBLE"))
    ui.expect_dialog(t("offb.forced.request.fourEyes"))
    ui.expect_dialog(t("offb.forced.request.reason.help"))


@UI_STEP(r"Send request is disabled until the reason has 20 to 2000 characters")
def send_disabled(context):
    ui = context.ui
    send = t("offb.forced.request.submit")
    disabled_confirm(context, send)
    for value in ("x" * 19, " " * 30, "x" * 2001):
        ui.reason_field().fill(value)
        ui.pause(0.3)
        if len(ui.reason_field().input_value()) == 2001 or len(value) < 2001:
            assert ui.is_disabled(ui.dialog_button(send)), f"Send request is enabled for {len(value)} characters"
    for value in ("x" * 20, "x" * 2000):
        ui.reason_field().fill(value)
        ui.wait(lambda: not ui.is_disabled(ui.dialog_button(send)), f"Send request enabled for {len(value)}", 5)


@UI_STEP(r"no forced request was sent")
def no_forced(context):
    context.ui.pause(1.5)
    assert not context.ui.calls("POST", FORCED_CREATE)


@UI_STEP(r"I send a forced request for P with a valid reason")
def send_forced(context):
    ui, p = context.ui, P(context)
    title = norm(t("offb.forced.request.title", organization=p.organization))
    ui.pause(0.5)
    if title not in ui.dialog_text():
        if not (ui.dialog_open() and ui.dialog_button(t("offb.result.requestForced")).count()):
            # Cancel closed everything: stop an attempt again to reach the action
            if ui.dialog_open():
                ui.click_dialog(t("offb.result.close"))
            run_attempt(context, p, "offb.result.stopped.heading")
        ui.click_dialog(t("offb.result.requestForced"))
    ui.confirm_reason(helpers.FORCE_REASON, t("offb.forced.request.submit"))


@UI_STEP(r"exactly one forced request was sent")
def one_forced(context):
    ui = context.ui
    ui.expect_dialog(t("offb.forced.pending.heading"), 30)
    ui.pause(1)
    sent = ui.calls("POST", FORCED_CREATE)
    assert len(sent) == 1, f"{len(sent)} requests were sent"
    assert json.loads(sent[0]["body"]).get("reason") == helpers.FORCE_REASON


@UI_STEP(r"I see that the request waits for a second operator and until when")
def waits_until(context):
    context.ui.expect_dialog(pattern("offb.forced.pending.body"))
    assert re.search(r"until .*(\d{4}|\d{1,2}[/.]\d{1,2}[/.]\d{2}).*\. Ask", context.ui.dialog_text()), \
        context.ui.dialog_text()


@UI_STEP(r"the status field says that a forced off-boarding waits for confirmation")
def status_pending(context):
    context.ui.expect_page(t("participants.status.forcedPending"))


@UI_STEP(r"the page offers Review forced off-boarding and not Off-board")
def offers_review(context):
    ui, p = context.ui, P(context)
    ui.wait(lambda: ui.review_control(ui.page, p).count(), "Review forced off-boarding")
    ui.pause(0.5)
    assert ui.offboard_control(ui.page, p).count() == 0, "Off-board is offered too"


def open_review(context):
    ui, p = context.ui, P(context)
    if not ui.on_detail(p):
        ui.open_detail_from_list(p)
    ui.wait(lambda: ui.review_control(ui.page, p).count(), "Review forced off-boarding")
    ui.review_control(ui.page, p).first.click()
    ui.expect_dialog(t("offb.forced.review.title", organization=p.organization))


@UI_STEP(r"I choose Review forced off-boarding for P")
def choose_review(context):
    open_review(context)


def operator_names(user):
    """The UI shows user names as the frontend does, else the user id."""
    return "(?:" + "|".join(re.escape(v) for v in (user, tokens.subject(user))) + ")"


@UI_STEP(r"the review shows requester, time, reason, expiry and the checks that could not be performed")
def review_shows(context):
    ui = context.ui
    ui.expect_dialog(pattern("offb.forced.review.intro"))
    text = ui.dialog_text()
    intro = re.search(r"(\S.*?) asked for a forced off-boarding on (.+?)\. Read the reason", text)
    assert intro and re.search(operator_names(context.forced_by), intro.group(1)), \
        f"the requester {context.forced_by} is not named: {text}"
    assert re.search(r"\d", intro.group(2)), f"no time of the request: {text}"
    ui.expect_dialog(t("offb.forced.reason", reason=context.forced["reason"]))
    ui.expect_dialog(pattern("offb.forced.review.expires"))
    ui.expect_dialog(t("offb.result.check.ACTIVE_CONTRACTS"))


@UI_STEP(r"I confirm the forced off-boarding")
def confirm_forced(context):
    context.ui.click_dialog(t("offb.forced.review.confirm"))


@UI_STEP(r"exactly one confirmation was sent")
def one_confirmation(context):
    ui = context.ui
    ui.expect_dialog(t("offb.result.forced.heading", organization=P(context).organization), 75)
    ui.pause(1)
    assert len(ui.calls("POST", CONFIRM)) == 1, ui.calls("POST", CONFIRM)


@UI_STEP(r"the forced result shows reason, both operators, checks, counts and the e-mail state")
def forced_result(context):
    ui = context.ui
    ui.expect_dialog(t("offb.forced.reason", reason=context.forced["reason"]))
    text = ui.dialog_text()
    for label, user in (("Requested by:", context.forced_by), ("Confirmed by:", ui.user)):
        assert re.search(re.escape(label) + r" .{0,60}?" + operator_names(user), text), \
            f"{label} {user} not shown: {text}"
    assert t("offb.result.outcome.NOT_POSSIBLE") in check_row(context, "ACTIVE_CONTRACTS")
    ui.expect_dialog(pattern("offb.result.revokedCredentials"))
    ui.expect_dialog(pattern("offb.result.disabledAccounts"))
    ui.expect_dialog(t("offb.result.notification.label"))
    states = [t(f"offb.result.notification.{s}") for s in ("QUEUED", "SENT")]
    assert any(s in ui.dialog_text() for s in states), ui.dialog_text()


@UI_STEP(r"I close the dialog")
def close_dialog(context):
    context.ui.click_dialog(t("offb.result.close"))
    context.ui.wait(lambda: not context.ui.dialog_open(), "the dialog closed")


@UI_STEP(r"no confirmation and no cancellation was sent")
def nothing_decided(context):
    context.ui.pause(1.5)
    assert not context.ui.calls("POST", CONFIRM) and not context.ui.calls("POST", CANCEL), context.ui.writes()


@UI_STEP(r"I choose Cancel request")
def cancel_request(context):
    context.ui.click_dialog(t("offb.forced.review.cancelRequest"))


@UI_STEP(r"exactly one cancellation was sent")
def one_cancellation(context):
    ui = context.ui
    ui.expect_dialog(t("offb.forced.cancelled"), 30)
    ui.pause(1)
    assert len(ui.calls("POST", CANCEL)) == 1 and not ui.calls("POST", CONFIRM), ui.writes()


@UI_STEP(r"the dialog says that another operator must confirm and has no confirm button")
def own_request(context):
    ui = context.ui
    ui.expect_dialog(t("offb.forced.review.ownRequest"))
    assert ui.dialog_button(t("offb.forced.review.confirm")).count() == 0, "there is a confirm button"


@UI_STEP(r"I can cancel my request or close the dialog")
def can_cancel_or_close(context):
    ui = context.ui
    for key in ("offb.forced.review.cancelRequest", "offb.result.close"):
        button = ui.dialog_button(t(key))
        assert button.count() == 1 and not ui.is_disabled(button), f"{t(key)!r} is not usable"


@UI_STEP(r"I choose to (?P<action>confirm|cancel) the forced request of P")
def decide_request(context, action):
    open_review(context)
    context.ui.click_dialog(t("offb.forced.review.confirm" if action == "confirm"
                              else "offb.forced.review.cancelRequest"))


@UI_STEP(r"the (?P<action>confirm|cancel) call was sent only once")
def decision_once(context, action):
    context.ui.pause(3)
    sent = context.ui.calls("POST", CONFIRM if action == "confirm" else CANCEL)
    assert len(sent) == 1, f"{len(sent)} calls were sent"


# ---- status column, filter and pager ------------------------------------------------------
@UI_STEP(r"every row shows its status Active, Offboarding or Offboarded")
def every_row(context):
    for p in context.participants.values():
        context.ui.expect_row_status(p, p.status)


@UI_STEP(r"the page shows the status Offboarding")
def page_status(context):
    context.ui.expect_detail_status("OFFBOARDING")


def filter_control(context):
    ui = context.ui
    names = re.compile("|".join(re.escape(t(k)) for k in
                                ("participants.filter.status.aria", "participants.filter.status.all")), re.I)

    def find():
        for locator in (ui.page.get_by_role("combobox", name=names), ui.page.get_by_role("listbox", name=names),
                        ui.page.get_by_role("button", name=names), ui.page.get_by_role("group", name=names),
                        ui.page.get_by_label(t("participants.filter.status.aria")),
                        ui.page.get_by_label(t("participants.filter.status.label"), exact=True)):
            if locator.count():
                return locator.first
        return None

    return ui.wait(find, "the status filter")


def option(context, label):
    page = context.ui.page
    found = page.get_by_role("option", name=label, exact=True)
    for role in ("checkbox", "menuitemcheckbox", "menuitem"):
        found = found.or_(page.get_by_role(role, name=label, exact=True))
    return found


def clear_filter(context):
    ui = context.ui
    clear = ui.page.get_by_role("button", name=t("participants.filter.clear"), exact=True)
    ui.wait(lambda: clear.count(), "the Clear filter button")
    clear.first.click()
    ui.pause(0.8)


def set_filter(context, labels):
    ui = context.ui
    if ui.page.get_by_role("button", name=t("participants.filter.clear"), exact=True).count():
        clear_filter(context)
    control = filter_control(context)
    if control.evaluate("e => e.tagName") == "SELECT":
        control.select_option(label=labels)
    else:
        for label in labels:
            if not option(context, label).filter(visible=True).count():
                filter_control(context).click()
            ui.wait(lambda: option(context, label).filter(visible=True).count(), f"the filter option {label}")
            option(context, label).filter(visible=True).first.click()
            ui.pause(0.8)
        ui.page.keyboard.press("Escape")
    ui.filter = [STATUS_LABELS[label] for label in labels]
    ui.wait(lambda: sorted(statuses_in_address(ui)) == sorted(ui.filter),
            f"statuses={ui.filter} in the page address (U9, D129)")
    ui.pause(0.8)


def statuses_in_address(ui):
    return re.findall(r"[?&]statuses=([A-Z]+)", ui.page.url.replace("%2C", "&statuses=").replace(",", "&statuses="))


def labels_of(text):
    return [s.strip() for s in text.split(",")]


@UI_STEP(r'I filter the list on "(?P<labels>[\w, ]+)"')
def filter_on(context, labels):
    if not context.ui.on_list():
        context.ui.open_list()
    elif len(context.participants) < 25:
        context.ui.pause(0.2)
    else:
        context.ui.open_list()
    set_filter(context, labels_of(labels))


@UI_STEP(r'I change the filter to "(?P<labels>[\w, ]+)"')
def change_filter(context, labels):
    set_filter(context, labels_of(labels))


@UI_STEP(r'only participants with status "(?P<labels>[\w, ]+)" are shown')
def only_status(context, labels):
    ui = context.ui
    wanted = [STATUS_LABELS[x] for x in labels_of(labels)]

    def right():
        for p in context.participants.values():
            assert ui.row(p).count() == (1 if p.status in wanted else 0), \
                f"{p.name} ({p.status}) shown {ui.row(p).count()} times"
        return True

    ui.wait(right, f"only the {labels} participants")


@UI_STEP(r"I clear the filter")
def clear(context):
    clear_filter(context)


@UI_STEP(r"participants of every status are shown")
def every_status(context):
    ui = context.ui
    ui.wait(lambda: all(ui.row(p).count() == 1 for p in context.participants.values()), "every participant")


def listed_ids(context):
    return sorted(p.id for p in context.participants.values() if context.ui.row(p).count())


def pager_text(context, page, count):
    return t("participants.pager.status", page=page, pageCount=count)


@UI_STEP(r"I go to the next page")
def next_page(context):
    ui = context.ui
    first = listed_ids(context)
    ui.page.get_by_role("button", name=t("participants.pager.next"), exact=True).click()
    ui.expect_page(pager_text(context, 2, 3))
    ui.wait(lambda: len(listed_ids(context)) == 10 and listed_ids(context) != first, "the 10 rows of page 2")
    ui.listed = listed_ids(context)
    ui.mark = len(ui.requests)


@UI_STEP(r'the pager shows "(?P<text>[^"]+)" with Previous and Next')
def pager_shows(context, text):
    ui = context.ui
    ui.expect_page(text)
    for key in ("participants.pager.previous", "participants.pager.next"):
        assert ui.page.get_by_role("button", name=t(key), exact=True).count() == 1, f"no {t(key)} button"


def expect_second_page(context, what):
    ui = context.ui

    def read_again():
        for r in ui.calls("GET", r"^/tier1/v2/participants$", ui.mark):
            statuses = sorted(s for v in r["query"].get("statuses", []) for s in v.split(","))
            if statuses == sorted(ui.filter) and r["query"].get("page") == ["1"]:
                return True
        return False

    ui.wait(read_again, f"after {what}: the list read again with statuses {ui.filter} and page=1")
    ui.expect_page(pager_text(context, 2, 3))
    ui.wait(lambda: listed_ids(context) == ui.listed, f"after {what}: the rows of page 2")
    assert sorted(statuses_in_address(ui)) == sorted(ui.filter), ui.page.url
    ui.mark = len(ui.requests)


@UI_STEP(r"I open a participant's detail page and go back")
def detail_and_back(context):
    ui = context.ui
    p = next(p for p in context.participants.values() if p.id == ui.listed[0])
    ui.click_organisation(p)
    ui.mark = len(ui.requests)
    ui.page.get_by_role("link", name=t("participants.detail.back")).click()
    context.last_action = "going back from the detail page"


@UI_STEP(r"I reload the page")
def reload(context):
    context.ui.mark = len(context.ui.requests)
    context.ui.page.reload()
    context.last_action = "the reload"


@UI_STEP(r"I open the off-boarding dialog of an Offboarding participant on this page and close it")
def dialog_and_close(context):
    ui = context.ui
    p = next(p for p in context.participants.values() if p.id in ui.listed and p.status == "OFFBOARDING")
    ui.repeat_control(ui.row(p), p).first.click()
    ui.wait(ui.dialog_open, "the off-boarding dialog")
    ui.mark = len(ui.requests)
    ui.click_dialog(t("offb.confirm.cancel"))
    context.last_action = "closing the off-boarding dialog"


@UI_STEP(r"the filtered second page is read again and shown")
def second_page(context):
    expect_second_page(context, context.last_action)


@UI_STEP(r"the list shows its first page")
def first_page(context):
    # 12 of the 25 are Offboarded: 2 pages
    context.ui.expect_page(pager_text(context, 1, 2))


@UI_STEP(r'I open the participant list with "(?P<query>[^"]+)" in the address')
def open_with_query(context, query):
    context.ui.mark = len(context.ui.requests)
    context.ui.open_list(query)


@UI_STEP(r"the list is read with the status OFFBOARDED only")
def read_offboarded(context):
    ui = context.ui
    ui.expect_row_status(context.participants["G"], "OFFBOARDED")
    ui.pause(1)
    reads = ui.calls("GET", r"^/tier1/v2/participants$", ui.mark)
    assert reads, "the list was not read"
    for r in reads:
        assert r["query"].get("statuses") == ["OFFBOARDED"], f"the list was read with {r['query']}"


@UI_STEP(r"a note says that an unknown status was ignored")
def note(context):
    context.ui.expect_page(t("participants.filter.invalidDropped"))


# ---- credential actions --------------------------------------------------------------------
def action_controls(context, scope, key_or_name):
    name = t(key_or_name) if key_or_name in uilib.TEXTS else key_or_name
    return context.ui.controls(scope, re.compile("^" + re.escape(name) + r"\b"))


def expect_actions(context, scope, enabled, disabled, optional=()):
    """Each action in 'enabled' / 'disabled' exists in that state. 'optional' ones (the padlock shows
    either Suspend or Re-activate) need one of them, and every one present must be disabled."""
    ui = context.ui
    context.disabled_controls = []
    for name in enabled:
        c = action_controls(context, scope, name)
        ui.wait(lambda: c.count(), f"the {name} action")
        assert not ui.is_disabled(c.first), f"{name} is disabled"
    for name in disabled:
        c = action_controls(context, scope, name)
        ui.wait(lambda: c.count(), f"the {name} action")
        for i in range(c.count()):
            assert ui.is_disabled(c.nth(i)), f"{name} is enabled"
            context.disabled_controls.append((name, c.nth(i)))
    if optional:
        found = [(n, action_controls(context, scope, n)) for n in optional]
        ui.wait(lambda: any(c.count() for _, c in found), f"one of {optional} (the padlock)")
        for name, c in found:
            for i in range(c.count()):
                assert ui.is_disabled(c.nth(i)), f"{name} is enabled"
                context.disabled_controls.append((name, c.nth(i)))


@UI_STEP(r"the row of P has Revoke enabled and Suspend and the padlock disabled")
def row_offboarding_actions(context):
    expect_actions(context, context.ui.wait_row(P(context)), ["participants.action.revoke"], [],
                   ("participants.action.suspend", "participants.action.reactivate"))


@UI_STEP(r"the row of P has Revoke, Suspend and the padlock disabled")
def row_offboarded_actions(context):
    expect_actions(context, context.ui.wait_row(P(context)), [], ["participants.action.revoke"],
                   ("participants.action.suspend", "participants.action.reactivate"))


@UI_STEP(r"the page has Revoke enabled and Suspend, Re-activate and Renew disabled")
def page_offboarding_actions(context):
    context.ui.expect_detail(P(context))
    expect_actions(context, context.ui.page, ["participants.action.revoke"],
                   ["participants.action.suspend", "participants.action.reactivate", "Renew"])


@UI_STEP(r"the page has Revoke, Suspend, Re-activate and Renew disabled")
def page_offboarded_actions(context):
    context.ui.expect_detail(P(context))
    expect_actions(context, context.ui.page, [],
                   ["participants.action.revoke", "participants.action.suspend",
                    "participants.action.reactivate", "Renew"])


@UI_STEP(r"the disabled actions show the (?P<which>unfinished off-boarding|offboarded) reason on hover "
         r"and on keyboard focus")
def reasons(context, which):
    ui = context.ui
    reason = t("participants.action.disabled." + ("offboarded" if which == "offboarded" else "offboarding"))
    found = ui.page.get_by_text(reason)

    def visible():
        for i in range(found.count()):
            e = found.nth(i)
            if e.is_visible():
                box = e.bounding_box()
                if box and box["width"] > 4 and box["height"] > 4 and e.evaluate(
                        "e => { for (let n = e; n; n = n.parentElement) "
                        "if (getComputedStyle(n).opacity === '0') return false; return true; }"):
                    return True
        return False

    def away():
        ui.page.mouse.move(0, 0)
        ui.page.evaluate("document.activeElement && document.activeElement.blur()")
        ui.page.keyboard.press("Escape")
        ui.pause(0.4)

    assert context.disabled_controls, "no disabled action to check"
    for name, control in context.disabled_controls:
        label = t(name) if name in uilib.TEXTS else name
        away()
        control.hover(force=True)
        ui.wait(visible, f"the reason on hover of {label}", 4)
        away()
        control.focus()
        ui.page.keyboard.press("Shift+Tab")
        ui.page.keyboard.press("Tab")
        assert control.evaluate("e => e === document.activeElement || e.contains(document.activeElement)"), \
            f"the disabled action {label} cannot take keyboard focus"
        ui.wait(visible, f"the reason on keyboard focus of {label}", 4)
    away()


# ---- accessibility ---------------------------------------------------------------------------
def run_axe(context, run_only):
    from pathlib import Path
    import axe_playwright_python
    ui = context.ui
    source = (Path(axe_playwright_python.__file__).parent / "axe.min.js").read_text()
    ui.page.evaluate(source)
    return ui.page.evaluate("opts => axe.run(document, {runOnly: opts}).then(r => r.violations.map(v => "
                            "({id: v.id, impact: v.impact, help: v.help, "
                            "nodes: v.nodes.slice(0, 5).map(n => n.target.join(' '))})))", run_only)


def settle(context):
    """The page to check: the open one, or the participant list when the scenario has not logged in."""
    ui = context.ui
    if ui.page is None:
        ui.login("operator1")
        for p in context.participants.values():
            ui.wait_row(p)
    ui.pause(1)


def report_violations(violations):
    assert not violations, "axe violations: " + "; ".join(
        f"{v['id']} ({v['impact']}): {v['help']} at {v['nodes']}" for v in violations)


@UI_STEP(r"the axe check of the page reports no WCAG 2.1 AA violation")
def axe_wcag(context):
    settle(context)
    report_violations(run_axe(context, {"type": "tag", "values": ["wcag2a", "wcag2aa", "wcag21a", "wcag21aa"]}))


@UI_STEP(r'the axe rule "(?P<rule_id>[\w-]+)", enabled by its id, reports no violation')
def axe_rule(context, rule_id):
    settle(context)
    report_violations(run_axe(context, {"type": "rule", "values": [rule_id]}))


@UI_STEP(r"the accessible name of the status filter button contains its visible text")
def filter_name(context):
    settle(context)
    control = filter_control(context)
    info = control.evaluate("""e => ({tag: e.tagName, role: e.getAttribute('role'),
        label: e.getAttribute('aria-label'),
        labelled: (e.getAttribute('aria-labelledby') || '').split(/\\s+/).filter(Boolean)
            .map(id => (document.getElementById(id) || {}).textContent || '').join(' '),
        text: e.innerText})""")
    visible = norm(info["text"]).lower()
    assert visible, f"the status filter control has no visible text: {info}"
    name = norm(info["labelled"] or info["label"] or info["text"]).lower()
    assert visible in name, f"accessible name {name!r} does not contain the visible text {visible!r}"


@UI_STEP(r"the off-boarding confirmation of P is open")
def confirmation_open(context):
    p = ensure_p(context)
    context.ui.choose_offboard(p)
    context.ui.expect_dialog(t("offb.confirm.title", organization=p.organization))


use_step_matcher("parse")
