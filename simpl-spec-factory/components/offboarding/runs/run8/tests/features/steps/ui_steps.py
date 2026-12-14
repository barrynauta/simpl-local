"""Browser steps of the @ui scenarios (step 60). Texts come from specs/ux/texts.json, routes from E109.

Real service and stubs for results; the answers a black box cannot provoke are given at the browser, on the
published operation paths (page.route).
"""
import json
import re
import uuid

from behave import step, use_step_matcher

from lib import api, ui, world
from lib.ui import STATUS_TEXT, action, button, has_text, label, norm, t, text_of, wait
from support import PROBLEM, change, ensure, new_participant, part
from given_steps import can_be_forced, create_forced

use_step_matcher("re")

REASON = "Participant asked to leave the data space, case GA-2026-114."
CHECKS = {"contracts": t("offb.result.check.ACTIVE_CONTRACTS"),
          "descriptions": t("offb.result.check.ACTIVE_RESOURCE_DESCRIPTIONS")}
NOT_POSSIBLE = t("offb.result.outcome.NOT_POSSIBLE")
FORCED_REASON = "Agent is gone and its contracts have ended."


def ui_step(pattern):
    return step("in the UI " + pattern)


def pause(context, seconds):
    """Wait while Playwright handles events (requests, dialogs, routes); time.sleep would not."""
    context.browser.page.wait_for_timeout(seconds * 1000)


def pumped(context, value):
    """For wait(): let pending events arrive, then read."""
    def check():
        pause(context, 0.1)
        return value()
    return check


# ---- set-up ----

def participant(context, name="P", status="ACTIVE", **kw):
    # an agent (and its credential id fixture) only where the real service runs the contract check
    if not kw.setdefault("agent", False):
        kw.setdefault("credential", "VALID")
    p = new_participant(context, name, **kw)
    if status != "ACTIVE":
        p.status = status
        for c in p.credentials.values():
            c.status = "SUSPENDED" if status == "OFFBOARDING" else "REVOKED"
        for a in p.agents.values():
            a.status = "SUSPENDED" if status == "OFFBOARDING" else "REVOKED"
    return p


def publish(context, *extra):
    """Install the stubs of every participant and the list that holds them."""
    ensure(context)
    stub = context.ui_stub
    for p in list(context.parts.values()) + list(extra):
        if p not in stub.entries:
            stub.entries.append(p)
    stub.dynamic = context.parts.get("P")
    stub.install()


def update(context, p, **values):
    """Change what the Identity Provider holds."""
    change(context, p)
    for key, value in values.items():
        setattr(p, key, value)
    publish(context)


def holds_three(context, name="P"):
    participant(context, name, "ACTIVE")
    participant(context, "OG", "OFFBOARDING")
    participant(context, "OD", "OFFBOARDED")
    publish(context)


# ---- navigation ----

def page(context):
    return context.browser.page


def login(context, user="operator1"):
    context.me = user
    context.browser.login(user, ui.LIST)
    on_list(context)


def on_list(context):
    pg = page(context)
    pg.get_by_role("heading", name=t("participants.list.title")).wait_for()
    pg.get_by_role("columnheader").first.wait_for()


def row(context, p):
    return page(context).get_by_role("row").filter(has_text=p.organization)


def headers(context):
    return [norm(h) for h in page(context).get_by_role("columnheader").all_inner_texts()]


def column(context, key):
    found = [i for i, h in enumerate(headers(context)) if h.startswith(t(key))]
    assert found, "no column %r in %s" % (t(key), headers(context))
    return found[0]


def cell_status(context, line):
    cell = line.locator("td, th").nth(column(context, "participants.list.column.status"))
    value = text_of(cell)
    found = [s for s in STATUS_TEXT.values() if value.startswith(s)]
    return found[0] if found else value


def row_status(context, p, status):
    seen = [None]

    def check():
        seen[0] = cell_status(context, row(context, p))
        return seen[0] == STATUS_TEXT[status]

    wait(check, lambda: "row of %s shows %r, expected %s" % (p.name, seen[0], STATUS_TEXT[status]))


def open_detail(context, p):
    row(context, p).get_by_role("link", name=p.organization).first.click()
    on_detail(context, p)


def on_detail(context, p):
    pg = page(context)
    pg.wait_for_url("**/identity-provider/participants/%s*" % p.id)
    has_text(pg.locator("body"), t("participants.detail.back"), p.id, p.organization)
    wait(lambda: detail_status_value(context), "no status field on the detail page")


def detail_status_value(context):
    found = re.search(r"\bStatus\b(?! since| now)[\s:]*(Active|Offboarding|Offboarded)\b",
                      text_of(page(context).locator("body")))
    return found.group(1) if found else None


def detail_status(context, status):
    wait(lambda: detail_status_value(context) == STATUS_TEXT[status],
         lambda: "detail shows status %r, expected %s" % (detail_status_value(context), STATUS_TEXT[status]))


def back_to_list(context):
    page(context).get_by_role("link", name=t("participants.detail.back")).click()
    on_list(context)


# ---- dialogs and calls ----

def dialog(context):
    return page(context).get_by_role("dialog").last


def reason_field(context, key="offb.confirm.reason.label"):
    return dialog(context).get_by_label(t(key))


def calls(context, suffix="/offboardings"):
    """Changing calls the browser sent to the Offboarding service."""
    return [r for r in context.browser.requests
            if "/v1/participants/" in r.url and "/tier1/" not in r.url and r.method != "GET"
            and r.url.split("?")[0].endswith(suffix)]


def all_calls(context):
    return calls(context, "")


def choose_offboard(context, p, key="participants.action.offboard"):
    scope = row(context, p) if row(context, p).count() else page(context)
    action(scope, key).first.click()
    dialog(context).wait_for()


def confirm(context, submit="offb.confirm.submit", reason=REASON):
    reason_field(context).fill(reason)
    button(dialog(context), submit).click()


def start(context, p, reason=REASON):
    choose_offboard(context, p)
    confirm(context, reason=reason)


def closed(context):
    button(dialog(context), "offb.result.close").click()
    wait(lambda: page(context).get_by_role("dialog").count() == 0, "the dialog stays open after Close")


def log_in_and_start(context, p=None):
    publish(context)
    login(context)
    start(context, p or part(context, "P"))


def result(context, heading, p, timeout=90):
    has_text(dialog(context), t(heading, organization=p.organization), timeout=timeout)


def no_repeat(context, count=1, suffix="/offboardings"):
    pause(context, 3)
    sent = calls(context, suffix)
    assert len(sent) == count, "%d calls to %s, expected %d" % (len(sent), suffix, count)


def check_outcomes(context, outcomes):
    """Every check named with its own outcome after its name."""
    body = text_of(dialog(context))
    assert t("offb.result.checks.heading") in body, body
    body = body[body.index(t("offb.result.checks.heading")):]
    places = {}
    for key, name in CHECKS.items():
        assert name in body, "check %r is not shown: %r" % (name, body)
        places[key] = body.index(name)
    for key, outcome in outcomes.items():
        later = [i for i in places.values() if i > places[key]]
        segment = body[places[key]:min(later) if later else len(body)]
        assert norm(outcome) in segment, "check %s: expected %r in %r" % (key, outcome, segment)


def status_line(context, status):
    has_text(dialog(context), t("offb.result.statusNow", status=STATUS_TEXT[status]))


def focused(context, script):
    return page(context).evaluate("() => { const e = document.activeElement; return %s; }" % script)


# ---- OFFB-18 ----

@ui_step(r'I am logged in as "(?P<user>[\w-]+)" and an ACTIVE participant P with isAuthority false exists')
def logged_in_active(context, user):
    participant(context)
    publish(context)
    login(context, user)


@ui_step(r"I view the participant list")
def view_list(context):
    on_list(context)
    row(context, part(context, "P")).wait_for()


@ui_step(r"the row of P shows the Off-board action next to Revoke and Suspend")
def row_actions(context):
    p = part(context, "P")
    for key in ("participants.action.offboard", "participants.action.revoke", "participants.action.suspend"):
        action(row(context, p), key).first.wait_for()
    name = t("participants.action.offboard.aria", organization=p.organization)
    assert row(context, p).get_by_role("button", name=name).count() == 1, "no action named %r" % name


@ui_step(r"the list has the columns Organisation, Participant id, Created on, Status and Actions")
def columns(context):
    for name in ("organisation", "id", "created", "status", "actions"):
        column(context, "participants.list.column." + name)


@ui_step(r"I open the detail page of P")
def detail_of_p(context):
    open_detail(context, part(context, "P"))


@ui_step(r"the page shows the Off-board action next to Revoke and Suspend")
def page_actions(context):
    for key in ("participants.action.offboard", "participants.action.revoke", "participants.action.suspend"):
        action(page(context), key).first.wait_for()


@ui_step(r'I am logged in as "(?P<user>[\w-]+)" and view an ACTIVE participant P whose checks pass')
def view_passing(context, user):
    participant(context, agent=True)
    publish(context)
    login(context, user)
    row(context, part(context, "P")).wait_for()


@ui_step(r"I choose Off-board for P")
def choose(context):
    choose_offboard(context, part(context, "P"))


@ui_step(r"the confirmation dialog for P is shown and the Offboarding service got no call")
def confirmation_shown(context):
    p = part(context, "P")
    has_text(dialog(context), t("offb.confirm.title", organization=p.organization),
             t("offb.confirm.final"), t("offb.confirm.participantId", participantId=p.id))
    assert not all_calls(context), [r.url for r in all_calls(context)]


@ui_step(r"I cancel the dialog")
def cancel(context):
    button(dialog(context), "offb.confirm.cancel").click()
    wait(lambda: page(context).get_by_role("dialog").count() == 0, "Cancel leaves the dialog open")


@ui_step(r'the Offboarding service got no call and P is shown with status "(?P<status>Active)"')
def no_call_active(context, status):
    pause(context, 1)
    assert not all_calls(context), [r.url for r in all_calls(context)]
    row_status(context, part(context, "P"), "ACTIVE")


@ui_step(r'I choose Off-board for P and confirm with reason "(?P<reason>[^"]+)"')
def choose_confirm(context, reason):
    context.reason = reason
    start(context, part(context, "P"), reason)


@ui_step(r"one off-boarding call for P with that reason is sent and the result is shown")
def one_call(context):
    p = part(context, "P")
    result(context, "offb.result.completed.heading", p)
    sent = calls(context)
    assert len(sent) == 1, "%d calls sent" % len(sent)
    assert sent[0].method == "POST" and sent[0].url.endswith("/v1/participants/%s/offboardings" % p.id), sent[0].url
    assert json.loads(sent[0].post_data) == {"reason": context.reason}, sent[0].post_data


@ui_step(r'I am logged in as "(?P<user>[\w-]+)" and participant P is '
         r"(?P<kind>OFFBOARDED|OFFBOARDING|the governance authority|without a member isAuthority|ACTIVE)")
def logged_in_kind(context, user, kind):
    status = kind if kind in ui.STATUSES else "ACTIVE"
    p = participant(context, status=status)
    if kind == "the governance authority":
        p.authority = True
    elif kind == "without a member isAuthority":
        context.ui_stub.no_authority.add(p.id)
        body = p.body()
        del body["isAuthority"]
        p.participant_read = world.response(200, body)
    publish(context)
    login(context, user)


def list_and_detail(context, check):
    p = part(context, "P")
    row_status(context, p, p.status)
    page(context).wait_for_load_state("networkidle")
    check(row(context, p), "list")
    open_detail(context, p)
    page(context).wait_for_load_state("networkidle")
    check(page(context), "detail page")


@ui_step(r"I view the list and the detail page of P")
def view_both(context):
    context.seen = []
    keys = ("offboard", "revoke", "suspend", "reactivate", "repeatOffboard")

    def record(scope, where):
        found = {k: action(scope, "participants.action." + k).count() for k in keys}
        found["renew"] = action(scope, "Renew").count()
        context.seen.append((where, found))

    list_and_detail(context, record)


@ui_step(r"no Off-board action is offered for P")
def no_offboard(context):
    assert len(context.seen) == 2
    for where, found in context.seen:
        assert found["offboard"] == 0, "Off-board is offered on the %s" % where


@ui_step(r"no Revoke, Suspend, Re-activate or Renew action is offered for P")
def no_credential_actions(context):
    for where, found in context.seen:
        offered = [k for k in ("revoke", "suspend", "reactivate", "renew") if found[k]]
        assert not offered, "offered on the %s: %s" % (where, offered)


@ui_step(r'the row of P shows status "Offboarding" with "Repeat off-boarding" and no Off-board action')
def row_repeat(context):
    p = part(context, "P")
    row_status(context, p, "OFFBOARDING")
    action(row(context, p), "participants.action.repeatOffboard").first.wait_for()
    assert action(row(context, p), "participants.action.offboard").count() == 0


@ui_step(r'"(?P<user>[\w-]+)" views the participant list')
def other_views(context, user):
    login(context, user)
    row(context, part(context, "P")).wait_for()


@ui_step(r'the row of P shows status "Offboarding" without the repeat action')
def row_no_repeat(context):
    p = part(context, "P")
    row_status(context, p, "OFFBOARDING")
    page(context).wait_for_load_state("networkidle")
    assert action(row(context, p), "participants.action.repeatOffboard").count() == 0


@ui_step(r'I am logged in as "operator1" and confirm the off-boarding of a P whose answer takes some seconds')
def slow_answer(context):
    participant(context, agent=True)
    publish(context)
    login(context)
    context.held = []
    page(context).route("**/v1/participants/*/offboardings", lambda route: context.held.append(route))
    # an in-app history entry, so that Back stays inside the application
    open_detail(context, part(context, "P"))
    back_to_list(context)
    start(context, part(context, "P"))
    wait(pumped(context, lambda: context.held), "no off-boarding call was sent")


def inside_dialog(context):
    return focused(context, "!!e.closest('[role=dialog], dialog')")


@ui_step(r"the running state is shown with focus on the dialog")
def running(context):
    p = part(context, "P")
    title = t("offb.running.title", organization=p.organization)
    has_text(dialog(context), title, t("offb.running.body"), t("offb.running.keepOpen"))
    # the dialog itself: the element with role dialog, or a focus container (tabindex -1) with the running title
    script = ("e.matches('[role=dialog], dialog') || (e.getAttribute('tabindex') === '-1' && "
              "!!e.closest('[role=dialog], dialog') && e.innerText.includes(%s)) || "
              "(e.getAttribute('tabindex') === '-1' && !!e.querySelector('[role=dialog], dialog'))"
              % json.dumps(title))
    wait(lambda: focused(context, script),
         lambda: "focus while running is on %s" % focused(context, "e.outerHTML.slice(0, 200)"), 5)


@ui_step(r"Tab and Shift\+Tab keep the focus inside the open dialog")
def focus_kept(context):
    for key in ["Tab"] * 4 + ["Shift+Tab"] * 4:
        page(context).keyboard.press(key)
        assert inside_dialog(context), "%s moved the focus to %s" % (
            key, focused(context, "e.outerHTML.slice(0, 200)"))


def still_running(context, what):
    p = part(context, "P")
    pause(context, 0.7)
    assert page(context).get_by_role("dialog").count() >= 1, "%s closed the dialog" % what
    assert t("offb.running.title", organization=p.organization) in norm(
        page(context).locator("body").inner_text()), "%s ended the running state" % what


def asked(context, before, what):
    """The leave question: the browser's confirm, or a dialog of the application."""
    warning = t("offb.running.leaveWarning")

    def check():
        if any(warning in m for _, m in context.browser.dialogs[before:]):
            return "native"
        if page(context).get_by_text(warning).filter(visible=True).count():
            return "app"

    kind = wait(check, "%s: no question with %r" % (what, warning), 8)
    if kind == "app":
        page(context).keyboard.press("Escape")
        wait(lambda: page(context).get_by_text(warning).filter(visible=True).count() == 0,
             "the leave question stays after Escape")


@ui_step(r"Escape, a click outside, an in-app link and Back leave the dialog open, the link and Back asking first")
def cannot_leave(context):
    pg = page(context)
    p = part(context, "P")
    pg.keyboard.press("Escape")
    still_running(context, "Escape")
    pg.mouse.click(5, 500)
    still_running(context, "a click outside")
    assert dialog(context).get_by_role("button", name=t("offb.result.close")).count() == 0, "Close while running"
    # the backdrop covers the link, so the click is given to the link itself
    before = len(context.browser.dialogs)
    pg.locator("a", has_text=p.organization).first.dispatch_event("click", {"button": 0})
    asked(context, before, "in-app link")
    still_running(context, "the in-app link")
    before = len(context.browser.dialogs)
    pg.evaluate("() => setTimeout(() => history.back(), 0)")
    asked(context, before, "Back")
    still_running(context, "Back")


@ui_step(r"a reload asks the browser to confirm")
def reload_asks(context):
    before = len(context.browser.dialogs)
    page(context).evaluate("() => setTimeout(() => location.reload(), 0)")
    wait(pumped(context, lambda: any(kind == "beforeunload" for kind, _ in context.browser.dialogs[before:])),
         "no browser confirmation on reload", 8)
    still_running(context, "a dismissed reload")


@ui_step(r"after the result the focus is on its heading, and after Close on P's organisation link or the list heading")
def focus_after(context):
    p = part(context, "P")
    heading = t("offb.result.completed.heading", organization=p.organization)
    context.held[0].continue_()
    result(context, "offb.result.completed.heading", p)
    script = ("(/^H[1-6]$/.test(e.tagName) || e.getAttribute('role') === 'heading') && "
              "e.innerText.replace(/\\s+/g, ' ').trim() === %s" % json.dumps(norm(heading)))
    wait(lambda: focused(context, script),
         lambda: "focus with the result is on %s" % focused(context, "e.outerHTML.slice(0, 200)"), 5)
    closed(context)
    script = ("(e.tagName === 'A' && e.innerText.trim() === %s) || "
              "(e.tagName !== 'BODY' && e.innerText.trim() === %s)"
              % (json.dumps(p.organization), json.dumps(t("participants.list.title"))))
    wait(lambda: focused(context, script),
         lambda: "focus after Close is on %s" % focused(context, "e.outerHTML.slice(0, 200)"), 8)


@ui_step(r'I am logged in as "operator1" with the confirmation dialog of P open')
def dialog_open(context):
    participant(context)
    participant(context, "R", "OFFBOARDING")
    publish(context)
    login(context)
    choose_offboard(context, part(context, "P"))
    has_text(dialog(context), t("offb.confirm.title", organization=part(context, "P").organization))


@ui_step(r"the reason is empty, shorter than 20 characters or only spaces")
def bad_reasons(context):
    context.bad = ["", "Too short, 19 chars", " " * 30]


@ui_step(r"the confirm button is disabled, no call is made and leaving the field shows the linked error text")
def disabled_with_error(context):
    error = t("offb.confirm.reason.error")
    for value in context.bad:
        closed_dialog = page(context).get_by_role("dialog").count()
        if closed_dialog:
            button(dialog(context), "offb.confirm.cancel").click()
        choose_offboard(context, part(context, "P"))
        field = reason_field(context)
        field.focus()
        field.fill(value)
        assert button(dialog(context), "offb.confirm.submit").is_disabled(), "enabled for %r" % value
        field.press("Tab")
        has_text(dialog(context), error, timeout=5)
        ids = (field.get_attribute("aria-describedby") or "").split()
        described = " ".join(page(context).locator('[id="%s"]' % i).inner_text() for i in ids)
        assert error in norm(described), "error not linked for %r: describedby reads %r" % (value, described)
    assert not all_calls(context)


@ui_step(r"the repeat confirmation shows an empty reason field")
def repeat_empty(context):
    reason_field(context).fill(REASON)
    cancel(context)
    choose_offboard(context, part(context, "R"), "participants.action.repeatOffboard")
    has_text(dialog(context), t("offb.confirmRepeat.title", organization=part(context, "R").organization))
    assert reason_field(context).input_value() == ""
    assert button(dialog(context), "offb.confirmRepeat.submit").is_disabled()
    assert not all_calls(context)


# ---- OFFB-19 results (real service) ----

@ui_step(r"I confirm the off-boarding of P and the answer is COMPLETED with notification NO_ADDRESS")
def completed(context):
    p = participant(context, agent=True)
    p.email = None
    log_in_and_start(context)


@ui_step(r"the completed text, the revoked and disabled counts and the inform-another-way text are shown")
def completed_shown(context):
    p = part(context, "P")
    result(context, "offb.result.completed.heading", p)
    has_text(dialog(context), t("offb.result.completed.body", organization=p.organization),
             t("offb.result.revokedCredentials", revokedCredentials=1),
             t("offb.result.disabledAccounts", disabledAccounts=1),
             t("offb.result.notification.label"), t("offb.result.notification.NO_ADDRESS"))


@ui_step(r'P is shown with status "(?P<status>Offboarded|Active)"')
def p_shown(context, status):
    code = status.upper()
    status_line(context, code)
    closed(context)
    p = part(context, "P")
    if p.id in page(context).url:
        detail_status(context, code)
    else:
        row_status(context, p, code)


STOPPED = {
    "contracts FAILED 2": {"contracts": ("FAILED", 2)},
    "contracts FAILED 2 and descriptions FAILED 1": {"contracts": ("FAILED", 2), "descriptions": ("FAILED", 1)},
    "contracts NOT_POSSIBLE, not applicable rest": {"contracts": ("NOT_POSSIBLE", None)},
    "contracts FAILED 2 and descriptions NOT_POSSIBLE": {"contracts": ("FAILED", 2),
                                                         "descriptions": ("NOT_POSSIBLE", None)},
}


def outcome(kind, count=None):
    return t("offb.result.outcome." + kind, activeCount=count)


@ui_step(r"I confirm the off-boarding of P and the answer is STOPPED with (?P<checks>(?!contracts NOT_POSSIBLE and no).+)")
def stopped(context, checks):
    wanted = STOPPED[checks]
    p = participant(context, agent=True, provider="descriptions" in wanted)
    kind, count = wanted["contracts"]
    p.agents["a"].answer = ({"kind": "silent"} if kind == "NOT_POSSIBLE"
                            else {"kind": "counts", "agreements": count, "negotiations": 0})
    if "descriptions" in wanted:
        kind, count = wanted["descriptions"]
        p.catalogue = count if count else world.response(503, world.problem(503, "catalogue"))
    context.wanted = wanted
    log_in_and_start(context)


@ui_step(r"the stopped text and each check with its outcome are shown")
def stopped_shown(context):
    p = part(context, "P")
    result(context, "offb.result.stopped.heading", p)
    has_text(dialog(context), t("offb.result.stopped.body", organization=p.organization))
    expected = {k: outcome(*v) for k, v in context.wanted.items()}
    if "descriptions" not in expected:
        expected["descriptions"] = outcome("NOT_APPLICABLE")
    check_outcomes(context, expected)


@ui_step(r"the what-next text is (?P<which>inform the participant|wait and try again|both texts)")
def what_next(context, which):
    failed, later = t("offb.result.stopped.next.failed"), t("offb.result.stopped.next.notPossible")
    body = text_of(dialog(context))
    assert (failed in body) == (which != "wait and try again"), "inform text: %r" % body
    assert (later in body) == (which != "inform the participant"), "wait text: %r" % body


def interrupted_setup(context):
    p = participant(context, agent=True)
    p.credentials["a"].fail["REVOKED"] = world.response(503, world.problem(503))
    log_in_and_start(context)


@ui_step(r"I confirm the off-boarding of P and the answer is INTERRUPTED")
def interrupted(context):
    interrupted_setup(context)


@ui_step(r'the interrupted text, status "Offboarding" and the repeat action are shown')
def interrupted_shown(context):
    p = part(context, "P")
    result(context, "offb.result.interrupted.heading", p)
    has_text(dialog(context), t("offb.result.interrupted.body", organization=p.organization))
    status_line(context, "OFFBOARDING")
    button(dialog(context), "offb.result.repeat").wait_for()


@ui_step(r"I choose Repeat off-boarding")
def choose_repeat(context):
    context.sent = len(calls(context))
    button(dialog(context), "offb.result.repeat").click()


@ui_step(r"the repeat confirmation is shown and no call is made before I confirm")
def repeat_shown(context):
    p = part(context, "P")
    has_text(dialog(context), t("offb.confirmRepeat.title", organization=p.organization),
             t("offb.confirmRepeat.intro", organization=p.organization))
    pause(context, 1)
    assert len(calls(context)) == context.sent, "a call was made before the confirm"


@ui_step(r"I confirm the repeat")
def confirm_repeat(context):
    p = part(context, "P")
    change(context, p).credentials["a"].fail.clear()
    publish(context)
    confirm(context, "offb.confirmRepeat.submit")


@ui_step(r"the result of the new attempt is shown")
def new_result(context):
    p = part(context, "P")
    result(context, "offb.result.completed.heading", p)
    assert len(calls(context)) == context.sent + 1
    has_text(dialog(context), t("offb.result.checks.notRun"))
    status_line(context, "OFFBOARDED")


# ---- OFFB-19 errors (answers given at the browser) ----

def fulfill(route, status, kind):
    if kind is None:
        route.fulfill(status=status, content_type="text/plain", body="")
        return
    body = {"type": PROBLEM + kind, "title": kind, "status": status, "detail": "STUB-DETAIL never shown",
            "instance": "urn:uuid:" + str(uuid.uuid4())}
    route.fulfill(status=status, content_type="application/problem+json", body=json.dumps(body))


def answer_with(context, status, kind, before=None, pattern="**/v1/participants/*/offboardings"):
    def handler(route):
        if route.request.method != "POST":
            route.continue_()
            return
        if before:
            before()
        fulfill(route, status, kind)

    page(context).route(pattern, handler)


def error_start(context, status, kind, before=None, detail=False):
    p = participant(context)
    publish(context)
    login(context)
    if detail:
        open_detail(context, p)
    answer_with(context, status, kind, before)
    choose_offboard(context, p)
    confirm(context)


def gone(context):
    """The Identity Provider no longer knows P."""
    p = part(context, "P")
    change(context, p).participant_read = world.response(404, world.problem(404))
    ensure(context)
    context.ui_stub.entries.remove(p)
    context.ui_stub.install()


def reads(context, **values):
    return lambda: update(context, part(context, "P"), **values)


@ui_step(r"I confirm the off-boarding of P and the answer is (?P<status>\d{3}) (?P<kind>(?!authenticationRequired)\w+)"
         r"(?:, P then reads (?P<then>OFFBOARDED|isAuthority|ACTIVE))?")
def error_answer(context, status, kind, then):
    values = {"OFFBOARDED": {"status": "OFFBOARDED"}, "isAuthority": {"authority": True}}.get(then)
    context.read_status = "OFFBOARDED" if then == "OFFBOARDED" else "ACTIVE"
    error_start(context, int(status), kind, reads(context, **values) if values else None)


@ui_step(r"I confirm the off-boarding of P and the answer is 503 dependencyUnavailable, P reads OFFBOARDING")
def error_offboarding(context):
    error_start(context, 503, "dependencyUnavailable", reads(context, status="OFFBOARDING"))


def error_text(context, key):
    p = part(context, "P")
    has_text(dialog(context), t("offb.error.heading"), t(key, organization=p.organization), timeout=100)
    assert "STUB-DETAIL" not in text_of(dialog(context)), "the problem detail is shown"


@ui_step(r'the error text "(?P<key>[\w.]+)" is shown')
def error_shown(context, key):
    error_text(context, key)


@ui_step(r"P is shown with its status as read again and no call is repeated by itself")
def read_again(context):
    command = calls(context) or calls(context, "/confirmation") or calls(context, "/cancellation")
    status = getattr(context, "read_status", "ACTIVE")
    status_line(context, status)
    pause(context, 3)
    total = sum(len(calls(context, s)) for s in ("/offboardings", "/confirmation", "/cancellation"))
    assert command and total == 1, "%d calls sent" % total
    posted = context.browser.requests.index(command[0])
    assert any("/tier1/v2/participants/%s" % part(context, "P").id in r.url
               for r in context.browser.requests[posted:]), "P was not read again after the answer"


@ui_step(r'I started the off-boarding of P from the (?P<origin>participant list|detail page of P) '
         r"and the answer is 404 resourceNotFound")
def not_found(context, origin):
    participant(context, "Q")  # the list keeps a row (and its columns) when P is gone
    error_start(context, 404, "resourceNotFound", lambda: gone(context), origin != "participant list")


@ui_step(r'the error text "(?P<key>[\w.]+)" is shown without a status line and no call is repeated by itself')
def error_no_status(context, key):
    error_text(context, key)
    pause(context, 3)
    assert t("offb.result.statusNow", status="").strip() not in text_of(dialog(context)), text_of(dialog(context))
    assert len(calls(context)) == 1, "%d calls sent" % len(calls(context))


@ui_step(r"I close the dialog")
def close_dialog(context):
    button(dialog(context), "offb.result.close").click()


@ui_step(r"the participant list is shown, P is not in it and the focus is on the list heading")
def gone_from_list(context):
    on_list(context)
    wait(lambda: row(context, part(context, "P")).count() == 0, "P is still listed")
    assert page(context).url.split("?")[0] == ui.LIST, page(context).url
    script = "e.tagName !== 'BODY' && e.innerText.trim() === %s" % json.dumps(t("participants.list.title"))
    wait(lambda: focused(context, script),
         lambda: "focus is on %s" % focused(context, "e.outerHTML.slice(0, 200)"), 8)


@ui_step(r'P is shown with status "Offboarding" and "Repeat off-boarding" is offered')
def offboarding_repeat(context):
    status_line(context, "OFFBOARDING")
    button(dialog(context), "offb.result.repeat").wait_for()


@ui_step(r"an off-boarding of P has ended")
def has_ended(context):
    p = participant(context, agent=True)
    p.agents["a"].answer = {"kind": "counts", "agreements": 1, "negotiations": 0}
    log_in_and_start(context)
    result(context, "offb.result.stopped.heading", p)


@ui_step(r"I return to the participant list")
def return_to_list(context):
    # meanwhile the Identity Provider holds another status than the attempt answered
    update(context, part(context, "P"), status="OFFBOARDED")
    closed(context)


@ui_step(r"P is shown with the status read from the Identity Provider")
def idp_status(context):
    row_status(context, part(context, "P"), "OFFBOARDED")


@ui_step(r"I confirm the off-boarding of P and (?P<what>the answer is \d{3} with(?:out a problem body| another type)"
         r"|the answer is (?:400 invalidInput|406 notAcceptable)|no answer arrives within 75 seconds)")
def unknown_answer(context, what):
    context.read_status = "ACTIVE"
    if what.startswith("no answer"):
        p = participant(context)
        publish(context)
        login(context)
        context.held = []
        page(context).route("**/v1/participants/*/offboardings", lambda route: context.held.append(route))
        start(context, p)
        return
    words = what.split()
    status = int(words[3])
    kind = None if "without" in what else "somethingElse" if "another type" in what else words[4]
    error_start(context, status, kind)


@ui_step(r'the error text "(?P<key>[\w.]+)" is shown and no call is repeated by itself')
def error_once(context, key):
    error_text(context, key)
    no_repeat(context)


@ui_step(r"P is shown with its status as read again from the Identity Provider")
def read_from_idp(context):
    status_line(context, "ACTIVE")


@ui_step(r"I confirm the off-boarding of P and the answer is 401 authenticationRequired")
def session_ended(context):
    # the session is over at Keycloak too: its cookies go with the answer
    error_start(context, 401, "authenticationRequired", lambda: page(context).context.clear_cookies())


@ui_step(r"the Keycloak login page is shown")
def keycloak_page(context):
    page(context).wait_for_url("**/realms/simpl/**")
    page(context).locator("input[name=password]").wait_for()


# ---- OFFB-20 ----

@ui_step(r"the list holds Active, Offboarding and Offboarded participants")
def three_statuses(context):
    holds_three(context)
    if "regression" in context.scenario.effective_tags:
        login(context)
        for name in ("P", "OG", "OD"):
            row(context, part(context, name)).wait_for()


@ui_step(r'"(?P<user>[\w-]+)" views the list and a detail page')
def views_list_detail(context, user):
    login(context, user)
    context.listed = {}
    for name in ("P", "OG", "OD"):
        row_status(context, part(context, name), part(context, name).status)
        context.listed[name] = True
    open_detail(context, part(context, "OD"))


@ui_step(r"every participant shows its status, the Offboarded ones included")
def all_statuses(context):
    assert len(context.listed) == 3
    detail_status(context, "OFFBOARDED")
    back_to_list(context)
    for name in ("OG", "P"):
        open_detail(context, part(context, name))
        detail_status(context, part(context, name).status)
        back_to_list(context)


def filter_box(context):
    pg = page(context)
    name = t("participants.filter.status.aria")
    return pg.get_by_role("button", name=name).or_(pg.get_by_role("combobox", name=name)).or_(
        pg.get_by_role("listbox", name=name)).or_(pg.get_by_label(name)).first


def pick(context, status):
    """Add one status to the filter."""
    pg = page(context)
    value = STATUS_TEXT[status]
    box = filter_box(context)
    box.wait_for()
    if box.evaluate("e => e.tagName") == "SELECT":
        chosen = box.evaluate("e => [...e.selectedOptions].map(o => o.label.trim())")
        box.select_option(label=chosen + [value] if box.get_attribute("multiple") is not None else value)
    else:
        option = (pg.get_by_role("option", name=value, exact=True)
                  .or_(pg.get_by_role("checkbox", name=value, exact=True))
                  .or_(pg.get_by_role("menuitemcheckbox", name=value, exact=True))).filter(visible=True)
        if option.count() == 0:
            box.click()
        option.first.click()
        pg.keyboard.press("Escape")
    remove = t("participants.filter.chip.remove.aria", status=value)
    pg.get_by_role("button", name=remove).wait_for()
    pg.wait_for_load_state("networkidle")


def shows(context, expected):
    """Exactly these participants of the scenario are listed."""
    everyone = context.ui_stub.entries

    def check():
        return all((row(context, p).count() == 1) == (p.name in expected) for p in everyone)

    wait(check, lambda: "listed: %s, expected %s" % (
        [p.name for p in everyone if row(context, p).count()], sorted(expected)))


@ui_step(r'I filter on status "Offboarded"')
def filter_offboarded(context):
    login(context)
    shows(context, {"P", "OG", "OD"})
    pick(context, "OFFBOARDED")


@ui_step(r"only Offboarded participants are shown")
def only_offboarded(context):
    shows(context, {"OD"})


@ui_step(r'I filter on "Active" and "Offboarding" together')
def filter_two(context):
    button(page(context), "participants.filter.clear").click()
    shows(context, {"P", "OG", "OD"})
    pick(context, "ACTIVE")
    pick(context, "OFFBOARDING")


@ui_step(r"no Offboarded participant is shown")
def none_offboarded(context):
    wait(lambda: row(context, part(context, "OD")).count() == 0, "OD is listed")


@ui_step(r'participants with status "Active" and with status "Offboarding" are shown')
def both_shown(context):
    shows(context, {"P", "OG"})


@ui_step(r"I clear the filter")
def clear(context):
    button(page(context), "participants.filter.clear").click()


@ui_step(r"participants of every status are shown again")
def every_status(context):
    shows(context, {"P", "OG", "OD"})


@ui_step(r"(?P<actions>Revoke is enabled and Suspend, Re-activate and Renew are disabled|"
         r"Revoke, Suspend, Re-activate and Renew are disabled)")
def actions_follow(context, actions):
    p = part(context, "P")
    revoke_enabled = actions.startswith("Revoke is enabled")
    reason = t("participants.action.disabled.offboarding" if p.status == "OFFBOARDING"
               else "participants.action.disabled.offboarded")
    context.disabled_reason = reason

    def verify(scope, where):
        names = ["participants.action.revoke", "participants.action.suspend", "participants.action.reactivate",
                 "Renew"]
        found = {n: action(scope, n) for n in names}
        if where == "list":
            # the padlock shows Suspend or Re-activate; Renew is on the detail page only
            toggles = found["participants.action.suspend"].count() + found["participants.action.reactivate"].count()
            assert toggles >= 1, "no Suspend or Re-activate in the row"
            required = ["participants.action.revoke"]
        else:
            found[names[1]].or_(found[names[2]]).first.wait_for()
            required = names
        missing = [n for n in required if found[n].count() == 0]
        assert not missing, "%s: not shown: %s" % (where, missing)
        for n, locator in found.items():
            for i in range(locator.count()):
                b = locator.nth(i)
                if n == "participants.action.revoke" and revoke_enabled:
                    assert b.is_enabled() and b.get_attribute("aria-disabled") != "true", "%s: Revoke" % where
                else:
                    assert b.is_disabled() or b.get_attribute("aria-disabled") == "true", \
                        "%s: %s is enabled" % (where, n)
                    context.disabled_checks.append(where)
                    shows_reason(context, b, reason, "%s: %s" % (where, n))

    context.disabled_checks = []
    context.hover_problems = []
    list_and_detail(context, verify)


def reason_visible(context, reason):
    found = page(context).get_by_text(reason).filter(visible=True)
    for i in range(found.count()):
        box = found.nth(i).bounding_box()
        if box and box["width"] > 5 and box["height"] > 5:
            return True
    return False


def shows_reason(context, b, reason, what):
    pg = page(context)

    def away():
        pg.mouse.move(1, 999)
        pg.evaluate("() => document.activeElement && document.activeElement.blur()")
        pg.keyboard.press("Escape")

    try:
        away()
        wait(lambda: not reason_visible(context, reason), "the reason is visible without hover or focus", 4)
        b.hover()
        wait(lambda: reason_visible(context, reason), "no reason on hover", 4)
        away()
        wait(lambda: not reason_visible(context, reason), "the reason stays after hover and focus left", 4)
        b.focus()
        pg.keyboard.press("Shift+Tab")
        pg.keyboard.press("Tab")
        assert b.evaluate("e => e === document.activeElement"), "not reachable with the keyboard"
        wait(lambda: reason_visible(context, reason), "no reason on keyboard focus", 4)
        away()
    except AssertionError as e:
        context.hover_problems.append("%s: %s" % (what, e))


@ui_step(r"each disabled action shows its reason on hover and on keyboard focus")
def reasons(context):
    assert context.disabled_checks and {"list", "detail page"} <= set(context.disabled_checks), context.disabled_checks
    assert not context.hover_problems, "\n".join(context.hover_problems)


@ui_step(r"I view P in the list and on the detail page")
def view_p(context):
    on_list(context)
    row(context, part(context, "P")).wait_for()


def pager(context, number, of):
    has_text(page(context).locator("body"), t("participants.pager.status", page=number, pageCount=of))


def list_reads(context, since, statuses, number):
    from urllib.parse import parse_qs, urlsplit

    def check():
        for r in context.browser.requests[since:]:
            url = urlsplit(r.url)
            query = parse_qs(url.query)
            if (url.path.endswith("/tier1/v2/participants") and sorted(query.get("statuses", [])) == sorted(statuses)
                    and query.get("page", ["0"]) == [str(number)]):
                return True

    wait(pumped(context, check), "the list was not read again with statuses %s and page %d" % (statuses, number))


@ui_step(r"the list filtered on Offboarding and Offboarded shows its second page")
def second_page(context):
    for i in range(8):
        participant(context, "OD%d" % i, "OFFBOARDED", user=False)
    for i in range(4):
        participant(context, "OG%d" % i, "OFFBOARDING")
    participant(context, "P")
    publish(context)
    login(context)
    pick(context, "OFFBOARDING")
    pick(context, "OFFBOARDED")
    button(page(context), "participants.pager.next").click()
    pager(context, 2, 2)
    shows(context, {"OG2", "OG3"})


@ui_step(r"I open a detail page and go back, or close the dialog, or reload")
def leave_and_return(context):
    context.problems = []
    both = ["OFFBOARDING", "OFFBOARDED"]

    def back_link():
        open_detail(context, part(context, "OG2"))
        back_to_list(context)

    def browser_back():
        open_detail(context, part(context, "OG2"))
        page(context).go_back()
        on_list(context)

    def close():
        choose_offboard(context, part(context, "OG3"), "participants.action.repeatOffboard")
        cancel(context)

    def reload():
        page(context).reload()
        on_list(context)

    for name, move in (("Back to participants", back_link), ("browser Back", browser_back),
                       ("close the dialog", close), ("reload", reload)):
        since = len(context.browser.requests)
        move()
        try:
            list_reads(context, since, both, 1)
            pager(context, 2, 2)
            shows(context, {"OG2", "OG3"})
        except AssertionError as e:
            context.problems.append("%s: %s" % (name, e))


@ui_step(r'the same filter and page are read again and the pager shows "Page 2 of" the number of pages')
def same_page(context):
    assert not context.problems, "\n".join(context.problems)
    button(page(context), "participants.pager.previous").wait_for()
    button(page(context), "participants.pager.next").wait_for()


@ui_step(r"I change the filter")
def change_filter(context):
    pick(context, "ACTIVE")


@ui_step(r"the first page is shown")
def first_page(context):
    pager(context, 1, 2)


@ui_step(r"I open the list with statuses=SUSPENDED in the address")
def unknown_status(context):
    context.since = len(context.browser.requests)
    page(context).goto(ui.LIST + "?statuses=SUSPENDED")
    on_list(context)


@ui_step(r"the unknown status is dropped and a note says so")
def dropped(context):
    has_text(page(context).locator("body"), t("participants.filter.invalidDropped"))
    row(context, part(context, "OD0")).wait_for()
    sent = [r.url for r in context.browser.requests[context.since:] if "/tier1/v2/participants" in r.url]
    assert sent and not any("SUSPENDED" in u for u in sent), sent


# ---- OFFB-27 ----

@ui_step(r"I confirm the off-boarding of P and the answer is STOPPED with contracts NOT_POSSIBLE and no check FAILED")
def stopped_forceable(context):
    p = participant(context, agent=True)
    p.agents["a"].answer = {"kind": "silent"}
    log_in_and_start(context)
    result(context, "offb.result.stopped.heading", p)


@ui_step(r'"Request forced off-boarding" is offered, and not when a check FAILED')
def offered_only(context):
    p = part(context, "P")
    button(dialog(context), "offb.result.requestForced").wait_for()
    has_text(dialog(context), t("offb.result.stopped.forcedHint"))
    closed(context)
    q = participant(context, "Q", agent=True, provider=True)
    q.agents["a"].answer = {"kind": "silent"}
    q.catalogue = 1
    publish(context)
    page(context).reload()
    on_list(context)
    start(context, q)
    result(context, "offb.result.stopped.heading", q)
    check_outcomes(context, {"contracts": NOT_POSSIBLE, "descriptions": outcome("FAILED", 1)})
    assert button(dialog(context), "offb.result.requestForced").count() == 0, "offered with a FAILED check"
    closed(context)
    start(context, p)
    result(context, "offb.result.stopped.heading", p)


@ui_step(r"I open the request dialog")
def open_request(context):
    button(dialog(context), "offb.result.requestForced").click()
    has_text(dialog(context), t("offb.forced.request.title", organization=part(context, "P").organization))


@ui_step(r"the dialog names the checks, the second operator rule and the reason rule, "
         r"and Send stays disabled until the reason is valid")
def request_dialog(context):
    has_text(dialog(context), CHECKS["contracts"], NOT_POSSIBLE, t("offb.forced.request.intro"),
             t("offb.forced.request.fourEyes"), t("offb.forced.request.notFailed"),
             t("offb.forced.request.reason.help"))
    send = button(dialog(context), "offb.forced.request.submit")
    field = reason_field(context, "offb.forced.request.reason.label")
    for value in ("", "Too short, 19 chars", " " * 30):
        field.fill(value)
        assert send.is_disabled(), "Send enabled for %r" % value
    field.press("Tab")
    has_text(dialog(context), t("offb.forced.request.reason.error"))
    field.fill(FORCED_REASON)
    wait(send.is_enabled, "Send stays disabled with a valid reason")


@ui_step(r"I send the request")
def send_request(context):
    button(dialog(context), "offb.forced.request.submit").click()


@ui_step(r"one createForcedOffboardingRequest call is sent and the waiting-until text is shown")
def request_sent(context):
    start_text, end_text = t("offb.forced.pending.body").split("{expiresAt}")
    has_text(dialog(context), t("offb.forced.pending.heading"), start_text, end_text)
    sent = calls(context, "/forcedOffboardingRequests")
    assert len(sent) == 1, "%d requests sent" % len(sent)
    assert json.loads(sent[0].post_data) == {"reason": FORCED_REASON}, sent[0].post_data


def pending(context):
    participant(context, agent=True)
    publish(context)
    can_be_forced(context, "P")
    r = create_forced(context, part(context, "P"), "operator1", reason=FORCED_REASON)
    assert r.status_code == 201, "setup needs a pending request: %s %s" % (r.status_code, r.text[:300])
    publish(context)


def operator_login(context, user):
    login(context, user)
    row(context, part(context, "P")).wait_for()


@ui_step(r'a forced request of P asked by "operator1" is pending and I am "(?P<user>operator\d)"')
def pending_and_me(context, user):
    pending(context)
    operator_login(context, user)


@ui_step(r"the status field says a forced off-boarding waits and Review replaces Off-board")
def waits(context):
    pg = page(context)
    has_text(pg.locator("body"), t("participants.status.forcedPending"))
    action(pg, "participants.action.reviewForced").first.wait_for()
    assert action(pg, "participants.action.offboard").count() == 0, "Off-board is still offered"


@ui_step(r"I open the review dialog")
def open_review(context):
    p = part(context, "P")
    if "/participants/%s" % p.id not in page(context).url:
        open_detail(context, p)
    action(page(context), "participants.action.reviewForced").first.click()
    has_text(dialog(context), t("offb.forced.review.title", organization=p.organization))


def who(context, user):
    """User name as shown, else the user id (SCREENS D1.8)."""
    return (user, api.subject(user))


@ui_step(r"it shows requester, time, reason, expiry and the checks that could not be performed")
def review_content(context):
    intro = t("offb.forced.review.intro")
    between = intro[len("{requestedBy}"):intro.index("{requestedAt}")]
    rest = intro[intro.index("{requestedAt}") + len("{requestedAt}"):]
    has_text(dialog(context), between, rest, t("offb.forced.reason", reason=FORCED_REASON),
             t("offb.forced.review.expires").split("{expiresAt}")[0], CHECKS["contracts"], NOT_POSSIBLE)
    body = text_of(dialog(context))
    assert any(name + " " + between.strip() in body for name in who(context, "operator1")), body
    assert re.search(re.escape(between.strip()) + r" .*\d{4}.*" + re.escape(rest.split(".")[0] or "."), body), body


@ui_step(r"I confirm the forced off-boarding")
def confirm_forced(context):
    button(dialog(context), "offb.forced.review.confirm").click()


@ui_step(r"one confirmation call is sent and the forced result with both operators is shown")
def forced_result(context):
    p = part(context, "P")
    result(context, "offb.result.forced.heading", p)
    body = text_of(dialog(context))
    for key, field, user in (("offb.forced.requestedBy", "requestedBy", "operator1"),
                             ("offb.forced.confirmedBy", "confirmedBy", "operator2")):
        assert any(t(key, **{field: n}) in body for n in who(context, user)), "%s: %s in %r" % (key, user, body)
    assert len(calls(context, "/confirmation")) == 1, "confirmations: %d" % len(calls(context, "/confirmation"))


@ui_step(r"the forced result shows the reason, each check with its outcome, the revoked credential and "
         r"disabled account counts and the e-mail state")
def forced_details(context):
    has_text(dialog(context), t("offb.forced.reason", reason=FORCED_REASON),
             t("offb.result.revokedCredentials", revokedCredentials=1),
             t("offb.result.disabledAccounts", disabledAccounts=1), t("offb.result.notification.label"))
    check_outcomes(context, {"contracts": NOT_POSSIBLE, "descriptions": outcome("NOT_APPLICABLE")})
    body = text_of(dialog(context))
    assert any(t("offb.result.notification." + k) in body for k in ("QUEUED", "SENT")), body


@ui_step(r'I choose "(?P<name>Cancel request|Close)"')
def choose_review(context, name):
    key = "offb.forced.review.cancelRequest" if name == "Cancel request" else "offb.result.close"
    context.chosen = name
    button(dialog(context), key).click()


@ui_step(r"exactly one cancellation call is sent")
def one_cancel(context):
    has_text(dialog(context), t("offb.forced.cancelled"))
    pause(context, 2)
    assert len(calls(context, "/cancellation")) == 1 and not calls(context, "/confirmation")


@ui_step(r"no confirmation and no cancellation call is sent")
def nothing_sent(context):
    wait(lambda: page(context).get_by_role("dialog").count() == 0, "Close leaves the dialog open")
    pause(context, 2)
    assert not all_calls(context), [r.url for r in all_calls(context)]


@ui_step(r"it says another operator must confirm, has no confirm button, and allows cancel and close")
def own_request(context):
    has_text(dialog(context), t("offb.forced.review.ownRequest"))
    assert button(dialog(context), "offb.forced.review.confirm").count() == 0, "a confirm button is shown"
    assert button(dialog(context), "offb.forced.review.cancelRequest").is_enabled()
    assert button(dialog(context), "offb.result.close").is_enabled()


@ui_step(r"I (?P<what>confirm|cancel) a forced request of P and the answer is 409 (?P<kind>\w+)")
def conflict(context, what, kind):
    pending(context)
    operator_login(context, "operator2")
    open_detail(context, part(context, "P"))
    suffix = "confirmation" if what == "confirm" else "cancellation"
    answer_with(context, 409, kind, pattern="**/v1/participants/*/forcedOffboardingRequests/*/" + suffix)
    open_review(context)
    button(dialog(context), "offb.forced.review.confirm" if what == "confirm"
           else "offb.forced.review.cancelRequest").click()


# ---- accessibility ----

@ui_step(r"the axe check of the page reports no WCAG 2\.1 AA violation")
def axe(context):
    pg = page(context)
    pg.wait_for_load_state("networkidle")
    pause(context, 0.5)  # opening animations end
    violations = ui.axe_violations(pg)
    assert not violations, "\n".join(violations)
