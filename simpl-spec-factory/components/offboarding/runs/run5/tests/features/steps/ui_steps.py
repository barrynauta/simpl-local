"""Browser steps of step 60 for the @ui scenarios (OFFB-18, OFFB-19, OFFB-20, OFFB-27) and the @a11y checks.

Every UI step starts with "in the UI" so it never collides with an API step. Elements are found by the
texts of texts.json (fixtures/ux-texts.json) and by the routes and paths the decisions name (E109, D129, U9);
see lib/offb/ui.py for what the suite takes from where.

A scenario's participants are built with the same stub model as the API scenarios. Where a criterion is
about how the UI shows an answer, the answer of the Offboarding service is held in the browser and released
by the step that names it (a canned answer validated against offboarding-v1.yaml, or the real service).
Where a criterion is about the whole flow (OFFB-18/AC4, OFFB-19/AC1, AC11, OFFB-27), the real service answers.
"""
import os
import re
import time

from behave import step, use_step_matcher

from offb import auth, config as C, model as M
from offb import support as U
from offb import ui as UI
from offb.model import POOL
from offb.ui import Answer, T, status_text

use_step_matcher("re")

REASON_OK = "Participant asked to leave the data space, case GA-2026-114."
CHECK_NAMES = ("ACTIVE_CONTRACTS", "ACTIVE_RESOURCE_DESCRIPTIONS")


# =========================================================================================== helpers
def browser(ctx):
    if ctx.ui_browser.get("b") is None:
        ctx.ui_browser["b"] = UI.Browser()
    return ctx.ui_browser["b"]


def ui(ctx, user=None):
    """The scenario's browser page; logs in on first use."""
    if getattr(ctx, "ui", None) is None:
        ctx.ui = UI.UI(browser(ctx), ctx)
        ctx.ui_extra = []
        ctx.ui_sent = {}
        ctx.ui_obs = []
        for p in ctx.participants.values():
            if p not in ctx.ui.listed:
                ctx.ui.listed.append(p)
    if user is not None and ctx.ui.user is None:
        ctx.ui.login(user)
    return ctx.ui


def second_ui(ctx, user):
    """Another browser context (another user) in the same scenario, with the same participants listed."""
    other = UI.UI(browser(ctx), ctx)
    other.listed = list(ui(ctx).listed)
    other.no_authority = set(ui(ctx).no_authority)
    other.synthetic = list(ui(ctx).synthetic)
    other.login(user)
    ctx.ui_extra.append(other)
    return other


def ensure_login(ctx, user="operator1"):
    u = ui(ctx)
    if u.user is None:
        u.login(user)
    return u


def add_agent(part, alias="a", status="VALID", behaviour=None):
    host = POOL.take(exclude=[a.host for a in part.agents])
    a = M.Agent(alias, host, status)
    a.behaviour = behaviour or {"kind": "summary", "agreements": 0, "negotiations": 0}
    part.agents.append(a)
    c = M.Cred(alias, status, cid="pending", agent=a)
    c.link = a
    part.creds.append(c)
    return a


def make_p(ctx, name="P", status="ACTIVE", is_authority=False, cred_status=None, agent=True, behaviour=None):
    """A participant of this scenario, published to the stubs and shown in the list."""
    part = U.participant(ctx, name, create=True)
    part.status = status
    part.is_authority = is_authority
    part.organization = f"Org {name} {ctx.rid}"
    part.roles = ["CONSUMER"]
    if agent and not part.agents:
        add_agent(part, "a", cred_status or ("VALID" if status == "ACTIVE" else
                                             "SUSPENDED" if status == "OFFBOARDING" else "REVOKED"),
                  behaviour)
    U.publish_p(ctx, part)
    u = ui(ctx)
    if part not in u.listed:
        u.listed.append(part)
    for other in getattr(ctx, "ui_extra", []):
        if part not in other.listed:
            other.listed.append(part)
    return part


def P(ctx, name="P"):
    return U.participant(ctx, name)


def sent(ctx, kind, n=1):
    ctx.ui_sent[kind] = ctx.ui_sent.get(kind, 0) + n


def override_status(ctx, part, status, authority=None):
    """The Identity Provider stub now answers part with status (and isAuthority) on every read."""
    drop_overrides(ctx, part)
    keep = part.is_authority
    if authority is not None:
        part.is_authority = authority
    mp = M.Mappings()
    M.status_override(part, mp, status)
    part.is_authority = keep
    U.push_for(ctx, part, mp)


def drop_overrides(ctx, part):
    for label in ("status-override", "gone"):
        key = f"{part.pid}:{label}"
        if ctx.labels.get(key):
            U.remove_label(ctx, part, label)


def make_gone(ctx, part):
    drop_overrides(ctx, part)
    mp = M.Mappings()
    for path in (f"{C.IDP_BASE}/participants/{part.pid}", f"{C.IDP_BASE}/participants/{part.pid}/status"):
        mp.add("stubs", M._m("GET", {"urlPath": path},
                             M._json_resp(404, M.idp_problem("resourceNotFound", 404), "application/problem+json"),
                             priority=M.P_OVERRIDE), label="gone")
    U.push_for(ctx, part, mp)


def stub_status(part):
    rec = ui_any_stub(part)
    return rec["status"] if rec else None


def ui_any_stub(part):
    import requests
    resp = requests.get(f"{C.STUBS_URL}{C.IDP_BASE}/participants/{part.pid}", timeout=10)
    return resp.json() if resp.status_code == 200 else None


# ------------------------------------------------------------------------------------------ dialog
def open_offboard(ctx, part, repeat=False, scope_detail=None):
    """Choose Off-board (or Repeat off-boarding) for part on the current page (list or detail)."""
    u = ui(ctx)
    key = "participants.action.repeatOffboard.aria" if repeat else "participants.action.offboard.aria"
    name = T(key, organization=part.organization)
    scope = u.page if u.on_detail(part) else u.row(part)
    act = u.action(scope, name, exact=True)
    act.first.click()
    title = T("offb.confirmRepeat.title" if repeat else "offb.confirm.title", organization=part.organization)
    u.dialog().get_by_role("heading", name=title).wait_for()


def confirm_dialog(ctx, part, reason=REASON_OK, repeat=False, hold=True):
    """Fill the reason and confirm; the call is held when hold is set."""
    u = ui(ctx)
    u.reason_field().fill(reason)
    u.reason_field().blur()
    if hold:
        u.hold.add("offboard")
    else:
        u.hold.discard("offboard")
    before = len(u.calls_of("offboard"))
    submit = T("offb.confirmRepeat.submit" if repeat else "offb.confirm.submit")
    u.dialog().get_by_role("button", name=submit, exact=True).click()
    sent(ctx, "offboard")
    if hold:
        u.wait_held()
    else:
        deadline = time.time() + 10
        while len(u.calls_of("offboard")) == before and time.time() < deadline:
            u.page.wait_for_timeout(100)
    ctx.ui_answer_at = None


def start_confirmed(ctx, part, hold=True, from_detail=False, repeat=False):
    u = ensure_login(ctx)
    if from_detail:
        if not u.on_detail(part):
            u.open_detail(part)
    elif not u.on_list():
        u.open_list()
    else:
        u.open_list()
    open_offboard(ctx, part, repeat=repeat)
    confirm_dialog(ctx, part, repeat=repeat, hold=hold)


def result_headings(part):
    org = part.organization
    return [T("offb.result.completed.heading", organization=org), T("offb.result.stopped.heading"),
            T("offb.result.interrupted.heading"), T("offb.result.forced.heading", organization=org),
            T("offb.error.heading"), T("offb.forced.pending.heading")]


def wait_result(ctx, part, timeout=90000):
    """Wait until the dialog shows a result or error heading; returns its text."""
    u = ui(ctx)
    names = result_headings(part)
    pattern = re.compile("^(" + "|".join(re.escape(n) for n in names) + ")")
    h = u.dialog().get_by_role("heading", name=pattern)
    h.first.wait_for(timeout=timeout)
    u.page.wait_for_timeout(400)
    return h.first.inner_text().strip()


def answer(ctx, part, ans, status=None, authority=None, gone=False):
    """Set what the Identity Provider answers on a re-read, then release the held call with ans."""
    if gone:
        make_gone(ctx, part)
    elif status is not None:
        override_status(ctx, part, status, authority)
    u = ui(ctx)
    ctx.ui_answer_at = time.time()
    u.release(ans)
    return wait_result(ctx, part)


def canned(part, result, status, checks, **kw):
    return Answer(201, UI.offboarding_body(part.pid, result, status, checks, **kw))


def problem(ptype, code):
    return Answer(code, UI.problem_body(ptype, code), "application/problem+json")


def chk(check, outcome, count=None):
    c = {"check": check, "outcome": outcome}
    if count is not None:
        c["activeCount"] = count
    return c


def close_dialog(ctx):
    u = ui(ctx)
    u.dialog().get_by_role("button", name=T("offb.result.close"), exact=True).click()
    u.dialog().wait_for(state="hidden")
    u.settle()


def dialog_text(ctx):
    return ui(ctx).dialog().first.inner_text()


def status_line(ctx):
    """The 'Status now: X' line of the dialog, or None."""
    prefix = T("offb.result.statusNow", status="")
    for line in dialog_text(ctx).splitlines():
        if line.strip().startswith(prefix.strip()):
            return line.strip()
    return None


def reread_after_answer(ctx, part):
    """True when the UI read the participant again after the answer was released."""
    u = ui(ctx)
    t0 = getattr(ctx, "ui_answer_at", None) or 0
    return any(r["at"] >= t0 for r in u.detail_reads(part))


def observe(ctx, part, label):
    """Record what the dialog shows now."""
    u = ui(ctx)
    obs = {"label": label, "text": dialog_text(ctx), "status_line": status_line(ctx),
           "reread": reread_after_answer(ctx, part)}
    ctx.ui_obs.append(obs)
    return obs


def expect(cond, msg):
    if not cond:
        raise AssertionError(msg)


# ===================================================================================== Given / setup
@step(r"in the UI I am logged in with role IATTR_M")
def logged_in_iattr(ctx):
    ensure_login(ctx, "operator1")


@step(r"in the UI participant (?P<n>\w+) is ACTIVE with isAuthority false")
def p_active_not_auth(ctx, n):
    make_p(ctx, n, "ACTIVE", is_authority=False)


@step(r"in the UI participant (?P<n>\w+) is ACTIVE")
def p_active(ctx, n):
    make_p(ctx, n, "ACTIVE")


@step(r"in the UI participant (?P<n>\w+) has status (?P<status>ACTIVE|OFFBOARDING|OFFBOARDED)")
def p_has_status(ctx, n, status):
    make_p(ctx, n, status)


@step(r"in the UI I view the participant list")
def view_list(ctx):
    if getattr(ctx, "ui_readers", None):
        view_as_readers(ctx, "list")
        return
    ensure_login(ctx).open_list()


@step(r"in the UI I view the participant list without a filter")
def view_list_no_filter(ctx):
    u = ensure_login(ctx)
    u.open_list()
    last = u.list_calls[-1]
    expect(not last.get("statuses"), f"the list was read with a filter: {last}")


@step(r"in the UI I open the detail page of (?P<n>\w+)")
def open_detail_of(ctx, n):
    ensure_login(ctx).open_detail(P(ctx, n))


@step(r"in the UI I am logged in with role IATTR_M and view the ACTIVE participant (?P<n>\w+)")
def logged_in_and_view(ctx, n):
    part = make_p(ctx, n, "ACTIVE")
    u = ensure_login(ctx)
    u.open_list()
    u.row(part).wait_for()


@step(r"in the UI the confirmation dialog for (?P<n>\w+) is shown")
def confirmation_shown(ctx, n):
    part = make_p(ctx, n, "ACTIVE")
    u = ensure_login(ctx)
    u.open_list()
    open_offboard(ctx, part)
    ctx.ui_calls_before = len(u.writes())


@step(r"in the UI I have confirmed the off-boarding of (?P<n>\w+)")
def have_confirmed(ctx, n):
    part = make_p(ctx, n, "ACTIVE")
    start_confirmed(ctx, part, hold=True)


# ============================================================================================ OFFB-18
@step(r"in the UI I see the Off-board action for (?P<n>\w+) next to the revoke and suspend actions")
def see_offboard_in_row(ctx, n):
    u = ui(ctx)
    part = P(ctx, n)
    row = u.row(part)
    row.wait_for()
    off = u.action(row, T("participants.action.offboard.aria", organization=part.organization), exact=True)
    expect(off.count() == 1, f"the row of {part.organization} has {off.count()} Off-board actions")
    expect(off.first.inner_text().strip() == T("participants.action.offboard"),
           f"the Off-board action reads {off.first.inner_text()!r}")
    for label in (T("participants.action.revoke"), T("participants.action.suspend")):
        expect(u.action(row, label, exact=True).count() >= 1, f"the row of {part.organization} has no {label}")


@step(r"in the UI I see the Off-board action next to the revoke and suspend actions")
def see_offboard_on_detail(ctx):
    u = ui(ctx)
    part = P(ctx, "P")
    off = u.action(u.page, T("participants.action.offboard.aria", organization=part.organization), exact=True)
    off.first.wait_for()
    expect(off.count() == 1, f"the detail page has {off.count()} Off-board actions")
    for label in (T("participants.action.revoke"), T("participants.action.suspend")):
        expect(u.action(u.page, label, exact=True).count() >= 1, f"the detail page has no {label} action")


@step(r"in the UI I choose the Off-board action")
def choose_offboard(ctx):
    ctx.ui_calls_before = len(ui(ctx).writes())
    open_offboard(ctx, P(ctx))


@step(r"in the UI I see the confirmation dialog for the off-boarding of (?P<n>\w+)")
def see_confirmation(ctx, n):
    u = ui(ctx)
    part = P(ctx, n)
    d = u.dialog()
    d.get_by_role("heading", name=T("offb.confirm.title", organization=part.organization)).wait_for()
    for key in ("offb.confirm.intro", "offb.confirm.final"):
        u.text_visible(T(key, organization=part.organization), d)
    u.text_visible(T("offb.confirm.participantId", participantId=part.pid), d)
    expect(u.reason_field().count() == 1, "the confirmation has no reason field")


@step(r"in the UI no call to the Offboarding service (?:has been|is) made")
def no_call(ctx):
    u = ui(ctx)
    u.page.wait_for_timeout(1000)
    expect(not u.writes(), f"calls were made: {[(c['method'], c['path']) for c in u.writes()]}")


@step(r'in the UI I give the reason "(?P<reason>[^"]+)" and confirm')
def give_reason_confirm(ctx, reason):
    ctx.ui_reason = reason
    u = ui(ctx)
    u.reason_field().fill(reason)
    u.hold.discard("offboard")
    with u.page.expect_response(lambda r: "/v1/participants/" in r.url and r.request.method == "POST",
                                timeout=90000) as info:
        u.dialog().get_by_role("button", name=T("offb.confirm.submit"), exact=True).click()
        sent(ctx, "offboard")
    ctx.ui_response = info.value


@step(r"in the UI one POST /v1/participants/\{participantId\}/offboardings is sent for (?P<n>\w+) with that reason")
def one_post(ctx, n):
    u = ui(ctx)
    part = P(ctx, n)
    u.page.wait_for_timeout(1500)
    calls = u.calls_of("offboard")
    expect(len(calls) == 1, f"{len(calls)} off-boarding calls were sent")
    expect(calls[0]["path"].endswith(f"/v1/participants/{part.pid}/offboardings"),
           f"the call went to {calls[0]['path']}")
    expect(isinstance(calls[0]["body"], dict) and calls[0]["body"].get("reason") == ctx.ui_reason,
           f"the call carried {calls[0]['body']!r}")


@step(r"in the UI I see the result as described in OFFB-19")
def see_result_offb19(ctx):
    part = P(ctx)
    resp = ctx.ui_response
    heading = wait_result(ctx, part)
    body = None
    try:
        body = resp.json()
    except Exception:  # noqa: BLE001
        pass
    if resp.status == 201 and isinstance(body, dict):
        want = {"COMPLETED": T("offb.result.completed.heading", organization=part.organization),
                "STOPPED": T("offb.result.stopped.heading"),
                "INTERRUPTED": T("offb.result.interrupted.heading"),
                "FORCED": T("offb.result.forced.heading", organization=part.organization)}[body["result"]]
        expect(heading == want, f"answer {body['result']}: the dialog shows {heading!r}, expected {want!r}")
        line = status_line(ctx)
        want_line = T("offb.result.statusNow", status=status_text(body["participant"]["status"]))
        expect(line == want_line, f"status line {line!r}, expected {want_line!r}")
    else:
        expect(heading == T("offb.error.heading"), f"answer {resp.status}: the dialog shows {heading!r}")


@step(r"in the UI I cancel it")
def cancel_it(ctx):
    u = ui(ctx)
    u.dialog().get_by_role("button", name=T("offb.confirm.cancel"), exact=True).click()
    u.dialog().wait_for(state="hidden")


@step(r"in the UI (?P<n>\w+) is shown with its unchanged status")
def unchanged_status(ctx, n):
    u = ui(ctx)
    part = P(ctx, n)
    expect(u.dialog().count() == 0 or not u.dialog().first.is_visible(), "the dialog is still open")
    shown = u.row_status(part).splitlines()[0].strip()
    expect(shown == status_text("ACTIVE"), f"{part.organization} is shown as {shown!r}")


@step(r"in the UI I view the participant list or a participant's detail page")
def view_list_or_detail(ctx):
    make_p(ctx, "Pok", "ACTIVE")
    make_p(ctx, "Poff", "OFFBOARDED")
    make_p(ctx, "Pauth", "ACTIVE", is_authority=True)
    pn = make_p(ctx, "Pnone", "ACTIVE")
    ui(ctx).no_authority.add(pn.pid)
    ensure_login(ctx, "operator1")


@step(r"in the UI the participant is OFFBOARDED, is the authority, has no isAuthority, or I lack IATTR_M")
def look_at_not_allowed(ctx):
    u = ui(ctx)
    found = {}

    def count_off(view, part, where):
        name = T("participants.action.offboard.aria", organization=part.organization)
        if where == "list":
            view.open_list()
            view.row(part).wait_for()
            scope = view.row(part)
        else:
            view.open_detail(part)
            scope = view.page
        n = view.action(scope, name, exact=True).count()
        n += scope.get_by_role("button", name=T("participants.action.offboard"), exact=True).count()
        return n

    for name in ("Pok", "Poff", "Pauth", "Pnone"):
        for where in ("list", "detail"):
            found[(name, "operator1", where)] = count_off(u, P(ctx, name), where)
    notary = second_ui(ctx, "notary1")
    for where in ("list", "detail"):
        found[("Pok", "notary1", where)] = count_off(notary, P(ctx, "Pok"), where)
    ctx.ui_found = found


@step(r"in the UI the Off-board action is not offered for it")
def offboard_not_offered(ctx):
    f = ctx.ui_found
    expect(f[("Pok", "operator1", "list")] >= 1 and f[("Pok", "operator1", "detail")] >= 1,
           f"control: an ACTIVE participant shows no Off-board for operator1: {f}")
    bad = {k: v for k, v in f.items() if not (k[0] == "Pok" and k[1] == "operator1") and v}
    expect(not bad, f"Off-board is offered where it must not be: {bad}")


@step(r"in the UI I view a participant with status OFFBOARDING")
def view_offboarding(ctx):
    part = make_p(ctx, "P", "OFFBOARDING")
    u = ensure_login(ctx)
    u.open_list()
    u.row(part).wait_for()


@step(r"in the UI the repeat off-boarding action is offered instead of Off-board")
def repeat_instead(ctx):
    u = ui(ctx)
    part = P(ctx)
    rep = T("participants.action.repeatOffboard.aria", organization=part.organization)
    off = T("participants.action.offboard.aria", organization=part.organization)
    for where in ("list", "detail"):
        if where == "detail":
            u.open_detail(part)
            scope = u.page
        else:
            scope = u.row(part)
        r = u.action(scope, rep, exact=True)
        expect(r.count() == 1, f"{where}: {r.count()} Repeat off-boarding actions")
        expect(r.first.inner_text().strip() == T("participants.action.repeatOffboard"),
               f"{where}: the repeat action reads {r.first.inner_text()!r}")
        expect(u.action(scope, off, exact=True).count() == 0, f"{where}: Off-board is shown as well")


@step(r"in the UI the off-boarding of (?P<n>\w+) is running")
def is_running(ctx, n):
    part = make_p(ctx, n, "ACTIVE")
    u = ensure_login(ctx)
    u.open_list()
    u.row(part).get_by_role("link", name=part.organization, exact=True).click()
    u.page.wait_for_url(re.compile(re.escape(f"{UI.LIST_PATH}/{part.pid}") + r"(\?.*)?$"))
    u.settle()
    open_offboard(ctx, part)
    confirm_dialog(ctx, part, hold=True)
    running_title = T("offb.running.title", organization=part.organization)
    u.dialog().get_by_text(running_title).first.wait_for()
    ctx.ui_detail_url = u.page.url


@step(r"in the UI I press Escape, click outside, follow a link or use Back")
def try_to_leave(ctx):
    u = ui(ctx)
    part = P(ctx)
    running_title = T("offb.running.title", organization=part.organization)
    warn = T("offb.running.leaveWarning")
    obs = {}

    def still_running():
        return u.dialog().get_by_text(running_title).count() > 0 and \
            u.dialog().get_by_text(running_title).first.is_visible()

    def asked(n_before):
        native = [m for (t, m) in u.dialogs[n_before:]]
        inapp = u.page.get_by_text(warn).count() > 0 and u.page.get_by_text(warn).first.is_visible()
        return bool(native) or inapp, native, inapp

    def dismiss_inapp():
        # an in-app leave confirmation is dismissed with Escape (its button texts are not decided)
        if u.page.get_by_text(warn).count() and u.page.get_by_text(warn).first.is_visible():
            u.page.keyboard.press("Escape")
            u.page.wait_for_timeout(300)

    u.dialog_action = "dismiss"
    u.page.keyboard.press("Escape")
    u.page.wait_for_timeout(500)
    obs["escape"] = still_running()
    u.page.mouse.click(5, 5)
    u.page.wait_for_timeout(500)
    obs["outside"] = still_running()
    # a link: the back link of the detail page (participants.detail.back)
    n0 = len(u.dialogs)
    link = u.page.get_by_role("link", name=T("participants.detail.back"))
    try:
        link.first.click(force=True, timeout=3000)
    except Exception:  # noqa: BLE001
        pass
    u.page.wait_for_timeout(800)
    obs["link_asked"] = asked(n0)
    dismiss_inapp()
    obs["link_url_kept"] = u.page.url == ctx.ui_detail_url
    obs["link"] = still_running()
    # Back
    n0 = len(u.dialogs)
    u.page.evaluate("() => { history.back(); }")
    u.page.wait_for_timeout(1200)
    obs["back_asked"] = asked(n0)
    dismiss_inapp()
    obs["back"] = still_running()
    obs["back_url_kept"] = u.page.url == ctx.ui_detail_url
    obs["held"] = len(u.held)
    obs["native_dialogs"] = list(u.dialogs)
    ctx.ui_leave = obs
    if os.environ.get("UI_DEBUG"):
        print("UI_DEBUG leave", obs)


@step(r"in the UI the dialog stays open and nothing is cancelled")
def stays_open(ctx):
    o = ctx.ui_leave
    for k in ("escape", "outside", "link", "back"):
        expect(o[k], f"the running dialog closed after {k}: {o}")
    expect(o["held"] == 1 and len(ui(ctx).calls_of("offboard")) == 1,
           f"the running call was dropped or repeated: {o}, calls {ui(ctx).calls_of('offboard')}")


@step(r"in the UI for a link or Back I am first asked whether to leave")
def asked_first(ctx):
    o = ctx.ui_leave
    expect(o["back_asked"][0], f"Back left or stayed without asking: {o}")
    expect(o["back_url_kept"], f"Back changed the page address although the leave was refused: {o}")
    expect(o["link_asked"][0] or o["link_url_kept"], f"the link was followed without asking: {o}")


@step(r"in the UI reloading or closing the page asks first")
def reload_asks(ctx):
    u = ui(ctx)
    u.dialog_action = "dismiss"
    n0 = len(u.dialogs)
    try:
        u.page.evaluate("() => { setTimeout(() => location.reload(), 0); }")
    except Exception:  # noqa: BLE001
        pass
    u.page.wait_for_timeout(1500)
    reload_dialogs = [t for (t, m) in u.dialogs[n0:]]
    n1 = len(u.dialogs)
    try:
        u.page.close(run_before_unload=True)
    except Exception:  # noqa: BLE001
        pass
    deadline = time.time() + 5
    while len(u.dialogs) == n1 and time.time() < deadline:
        time.sleep(0.1)
        try:
            u.page.wait_for_timeout(100)
        except Exception:  # noqa: BLE001
            break
    close_dialogs = [t for (t, m) in u.dialogs[n1:]]
    expect("beforeunload" in reload_dialogs, f"a reload did not ask first (dialogs seen: {reload_dialogs})")
    expect("beforeunload" in close_dialogs, f"closing the page did not ask first (dialogs seen: {close_dialogs})")


@step(r"in the UI I use only the keyboard and confirm the off-boarding of (?P<n>\w+) from the list")
def keyboard_confirm(ctx, n):
    part = make_p(ctx, n, "ACTIVE")
    u = ensure_login(ctx)
    u.open_list()
    off = u.action(u.row(part), T("participants.action.offboard.aria", organization=part.organization), exact=True)
    off.first.wait_for()
    u.page.evaluate("() => { document.activeElement && document.activeElement.blur(); window.scrollTo(0, 0); }")
    target = off.first.element_handle()

    def tab_to(handle, limit=80):
        for _ in range(limit):
            u.page.keyboard.press("Tab")
            if u.page.evaluate("h => document.activeElement === h", handle):
                return True
        return False

    expect(tab_to(target), "the Off-board action cannot be reached with Tab")
    u.page.keyboard.press("Enter")
    d = u.dialog()
    d.get_by_role("heading", name=T("offb.confirm.title", organization=part.organization)).wait_for()
    info = u.active_info()
    ctx.ui_focus = {"confirm": info}
    field = u.reason_field().element_handle()
    for key in ("Tab", "Shift+Tab"):
        if u.page.evaluate("h => document.activeElement === h", field):
            break
        for _ in range(12):
            u.page.keyboard.press(key)
            if u.page.evaluate("h => document.activeElement === h", field):
                break
    expect(u.page.evaluate("h => document.activeElement === h", field), "the reason field cannot be reached with Tab")
    u.page.keyboard.type(REASON_OK)
    submit = d.get_by_role("button", name=T("offb.confirm.submit"), exact=True).element_handle()
    reached = False
    for _ in range(12):
        u.page.keyboard.press("Tab")
        if u.page.evaluate("h => document.activeElement === h", submit):
            reached = True
            break
    expect(reached, "the Off-board button of the dialog cannot be reached with Tab")
    u.hold.add("offboard")
    u.page.keyboard.press("Enter")
    sent(ctx, "offboard")
    u.wait_held()


@step(r"in the UI the dialog moves to running, then to the result, and I close it")
def keyboard_running_result_close(ctx):
    u = ui(ctx)
    part = P(ctx)
    running_title = T("offb.running.title", organization=part.organization)
    u.dialog().get_by_text(running_title).first.wait_for()
    u.page.wait_for_timeout(500)
    ctx.ui_focus["running"] = u.active_info()
    ctx.ui_focus["running_in_dialog"] = u.focus_in_dialog()
    ans = canned(part, "COMPLETED", "OFFBOARDED", [chk("ACTIVE_CONTRACTS", "PASSED"),
                                                     chk("ACTIVE_RESOURCE_DESCRIPTIONS", "NOT_APPLICABLE")],
                 revoked=1, disabled=0, notification="QUEUED")
    answer(ctx, part, ans, status="OFFBOARDED")
    u.page.wait_for_timeout(500)
    ctx.ui_focus["result"] = u.active_info()
    trail = []
    for _ in range(12):
        u.page.keyboard.press("Tab")
        trail.append(u.focus_in_dialog())
    ctx.ui_focus["tab_trail"] = trail
    close = u.dialog().get_by_role("button", name=T("offb.result.close"), exact=True).element_handle()
    for _ in range(12):
        if u.page.evaluate("h => document.activeElement === h", close):
            break
        u.page.keyboard.press("Tab")
    expect(u.page.evaluate("h => document.activeElement === h", close), "Close cannot be reached with Tab")
    u.page.keyboard.press("Enter")
    u.dialog().wait_for(state="hidden")
    u.settle(800)
    ctx.ui_focus["after"] = u.active_info()


@step(r"in the UI focus is on the dialog while running and on the result heading after")
def focus_running_result(ctx):
    f = ctx.ui_focus
    part = P(ctx)
    expect(f["confirm"] and f["confirm"]["text"] == T("offb.confirm.cancel"),
           f"focus when the confirmation opened: {f['confirm']}")
    running_title = T("offb.running.title", organization=part.organization)
    r = f["running"] or {}
    expect(f["running_in_dialog"] and running_title in (r.get("text") or "") + (r.get("label") or ""),
           f"focus while running is not on the dialog container: {r}")
    want = T("offb.result.completed.heading", organization=part.organization)
    expect(f["result"] and f["result"]["text"] == want, f"focus after the answer: {f['result']}, expected the heading {want!r}")


@step(r"in the UI after Close focus is on (?P<n>\w+)'s organisation link or on the list heading")
def focus_after_close(ctx, n):
    a = ctx.ui_focus["after"] or {}
    part = P(ctx, n)
    ok = (a.get("tag") == "A" and a.get("text") == part.organization) or a.get("text") == T("participants.list.title")
    expect(ok, f"focus after Close: {a}")


@step(r"in the UI focus never leaves the open dialog")
def focus_trapped(ctx):
    trail = ctx.ui_focus["tab_trail"]
    expect(all(trail), f"Tab moved focus out of the dialog: {trail}")


@step(r"in the UI the answer has not arrived yet")
def answer_not_arrived(ctx):
    ui(ctx).wait_held()


@step(r"in the UI I see that the off-boarding of (?P<n>\w+) is running until the answer arrives or 75 seconds have passed")
def running_until(ctx, n):
    u = ui(ctx)
    part = P(ctx, n)
    d = u.dialog()
    title = T("offb.running.title", organization=part.organization)
    d.get_by_text(title).first.wait_for()
    u.text_visible(T("offb.running.body"), d)
    expect(d.get_by_role("button", name=T("offb.result.close"), exact=True).count() == 0, "running state has Close")
    sent_at = u.calls_of("offboard")[-1]["at"]
    # still running just before the UI's 75-second limit
    wait = 70 - (time.time() - sent_at)
    if wait > 0:
        u.page.wait_for_timeout(int(wait * 1000))
    expect(d.get_by_text(title).first.is_visible(), "the running state ended before 70 seconds without an answer")
    ans = canned(part, "COMPLETED", "OFFBOARDED", [chk("ACTIVE_CONTRACTS", "PASSED"),
                                                     chk("ACTIVE_RESOURCE_DESCRIPTIONS", "NOT_APPLICABLE")],
                 revoked=1, notification="QUEUED")
    heading = answer(ctx, part, ans, status="OFFBOARDED")
    expect(heading == T("offb.result.completed.heading", organization=part.organization),
           f"after the answer the dialog shows {heading!r}")


@step(r"in the UI the confirmation dialog or the repeat confirmation dialog for (?P<n>\w+) is shown")
def confirm_or_repeat_shown(ctx, n):
    make_p(ctx, n, "ACTIVE")
    make_p(ctx, "Q", "OFFBOARDING")
    u = ensure_login(ctx)
    u.open_list()


@step(r"in the UI the reason field is empty, shorter than 20 characters or only spaces")
def invalid_reasons(ctx):
    u = ui(ctx)
    res = []
    error = T("offb.confirm.reason.error")
    for name, repeat in (("P", False), ("Q", True)):
        part = P(ctx, name)
        open_offboard(ctx, part, repeat=repeat)
        field = u.reason_field()
        submit = u.dialog().get_by_role(
            "button", name=T("offb.confirmRepeat.submit" if repeat else "offb.confirm.submit"), exact=True)
        if repeat:
            ctx.ui_repeat_value = field.input_value()
        for value in ("", "only nineteen chars", " " * 25):
            field.fill(value)
            field.press("Tab")
            u.page.wait_for_timeout(300)
            err = u.dialog().get_by_text(error)
            linked = field.evaluate(
                """(f, txt) => { const ids = (f.getAttribute('aria-describedby') || '').split(/\\s+/).filter(Boolean);
                     return ids.some(id => { const e = document.getElementById(id);
                                              return e && e.innerText.includes(txt); }); }""", error)
            res.append({"dialog": "repeat" if repeat else "confirm", "value": repr(value),
                        "disabled": u.is_disabled(submit), "error_shown": err.count() > 0 and err.first.is_visible(),
                        "linked": linked})
            try:
                submit.click(timeout=1000)
            except Exception:  # noqa: BLE001
                pass
        field.fill("A valid reason of more than twenty characters.")
        res.append({"dialog": "repeat" if repeat else "confirm", "value": "valid",
                    "disabled": u.is_disabled(submit), "error_shown": None, "linked": None})
        u.dialog().get_by_role("button", name=T("offb.confirm.cancel"), exact=True).click()
        u.dialog().wait_for(state="hidden")
    ctx.ui_reasons = res


@step(r"in the UI the confirm button is disabled and no call is made")
def confirm_disabled(ctx):
    bad = [r for r in ctx.ui_reasons if r["value"] != "valid" and not r["disabled"]]
    expect(not bad, f"the confirm button is enabled for: {bad}")
    ctrl = [r for r in ctx.ui_reasons if r["value"] == "valid" and r["disabled"]]
    expect(not ctrl, f"control: a valid reason leaves the button disabled: {ctrl}")
    expect(not ui(ctx).writes(), f"calls were made: {ui(ctx).writes()}")


@step(r"in the UI leaving the field shows the reason error linked to the field")
def error_linked(ctx):
    bad = [r for r in ctx.ui_reasons if r["value"] != "valid" and not (r["error_shown"] and r["linked"])]
    expect(not bad, f"no linked reason error after leaving the field: {bad}")


@step(r"in the UI the repeat confirmation shows the field empty")
def repeat_empty(ctx):
    expect(ctx.ui_repeat_value == "", f"the repeat confirmation's reason holds {ctx.ui_repeat_value!r}")


# ============================================================================================ OFFB-19
@step(r"in the UI the answer is 201 with result COMPLETED")
def answer_completed(ctx):
    part = P(ctx)
    heading = answer(ctx, part, Answer(passthrough=True))
    ctx.ui_heading = heading


@step(r"in the UI I see the completed text")
def see_completed(ctx):
    u = ui(ctx)
    part = P(ctx)
    d = u.dialog()
    d.get_by_role("heading", name=T("offb.result.completed.heading", organization=part.organization)).wait_for()
    u.text_visible(T("offb.result.completed.body", organization=part.organization), d)


def shown_with_status(ctx, part, status, repeat=False):
    """In the dialog (status line), and after Close on the page it returns to (P6)."""
    u = ui(ctx)
    want = T("offb.result.statusNow", status=status_text(status))
    line = status_line(ctx)
    expect(line == want, f"the dialog's status line is {line!r}, expected {want!r}")
    if repeat:
        expect(u.dialog().get_by_role("button", name=T("offb.result.repeat"), exact=True).count() == 1,
               "the dialog offers no Repeat off-boarding")
        return
    close_dialog(ctx)
    if u.on_detail(part):
        shown = u.detail_status().splitlines()[0].strip()
    else:
        shown = u.row_status(part).splitlines()[0].strip()
    expect(shown == status_text(status), f"after Close {part.organization} is shown as {shown!r}")


@step(r"in the UI (?P<n>\w+) is shown with status (?P<s>Offboarded|Active)")
def shown_status(ctx, n, s):
    shown_with_status(ctx, P(ctx, n), {"Offboarded": "OFFBOARDED", "Active": "ACTIVE"}[s])


@step(r"in the UI the answer is 201 STOPPED with ACTIVE_CONTRACTS FAILED and activeCount 2")
def answer_stopped_failed2(ctx):
    part = P(ctx)
    answer(ctx, part, canned(part, "STOPPED", "ACTIVE", [chk("ACTIVE_CONTRACTS", "FAILED", 2),
                                                         chk("ACTIVE_RESOURCE_DESCRIPTIONS", "NOT_APPLICABLE")]))


@step(r"in the UI I see the stopped text and that the contract check failed with 2 active items")
def see_stopped_failed2(ctx):
    u = ui(ctx)
    part = P(ctx)
    d = u.dialog()
    d.get_by_role("heading", name=T("offb.result.stopped.heading")).wait_for()
    u.text_visible(T("offb.result.stopped.body", organization=part.organization), d)
    u.text_visible(T("offb.result.check.ACTIVE_CONTRACTS"), d)
    u.text_visible(T("offb.result.outcome.FAILED", activeCount=2), d)


@step(r"in the UI the answer is 201 STOPPED with a NOT_POSSIBLE check")
def answer_stopped_np(ctx):
    part = P(ctx)
    answer(ctx, part, canned(part, "STOPPED", "ACTIVE", [chk("ACTIVE_CONTRACTS", "NOT_POSSIBLE"),
                                                         chk("ACTIVE_RESOURCE_DESCRIPTIONS", "NOT_APPLICABLE")]))


@step(r"in the UI I see that this check could not be performed, distinct from a failed check")
def see_np(ctx):
    u = ui(ctx)
    d = u.dialog()
    u.text_visible(T("offb.result.outcome.NOT_POSSIBLE"), d)
    u.text_visible(T("offb.result.outcome.NOT_POSSIBLE.help.ACTIVE_CONTRACTS"), d)
    failed_prefix = T("offb.result.outcome.FAILED", activeCount="").split(" ")[0]   # "Failed:"
    expect(failed_prefix not in dialog_text(ctx), f"the dialog shows {failed_prefix!r} for a NOT_POSSIBLE check")


@step(r"in the UI the answer is 201 STOPPED with both checks FAILED")
def answer_both_failed(ctx):
    part = P(ctx)
    answer(ctx, part, canned(part, "STOPPED", "ACTIVE", [chk("ACTIVE_CONTRACTS", "FAILED", 2),
                                                         chk("ACTIVE_RESOURCE_DESCRIPTIONS", "FAILED", 3)]))


@step(r"in the UI I see both failed checks with their activeCount")
def see_both_failed(ctx):
    u = ui(ctx)
    d = u.dialog()
    for key in ("offb.result.check.ACTIVE_CONTRACTS", "offb.result.check.ACTIVE_RESOURCE_DESCRIPTIONS"):
        u.text_visible(T(key), d)
    u.text_visible(T("offb.result.outcome.FAILED", activeCount=2), d)
    u.text_visible(T("offb.result.outcome.FAILED", activeCount=3), d)


@step(r"in the UI the answer is 201 with result INTERRUPTED")
def answer_interrupted(ctx):
    part = P(ctx)
    answer(ctx, part, canned(part, "INTERRUPTED", "OFFBOARDING", [chk("ACTIVE_CONTRACTS", "PASSED"),
                                                                  chk("ACTIVE_RESOURCE_DESCRIPTIONS", "NOT_APPLICABLE")],
                             revoked=1, failed_revocations=1), status="OFFBOARDING")


@step(r"in the UI I see the interrupted text")
def see_interrupted(ctx):
    u = ui(ctx)
    part = P(ctx)
    d = u.dialog()
    d.get_by_role("heading", name=T("offb.result.interrupted.heading")).wait_for()
    u.text_visible(T("offb.result.interrupted.body", organization=part.organization), d)


@step(r"in the UI (?P<n>\w+) is shown with status Offboarding and the repeat action")
def shown_offboarding_repeat(ctx, n):
    u = getattr(ctx, "ui", None)
    if u is not None and u.dialog().count() and u.dialog().first.is_visible():
        shown_with_status(ctx, P(ctx, n), "OFFBOARDING", repeat=True)
        return
    # as a setup (OFFB-19/AC6): P in Offboarding, shown in the list with the repeat action
    part = make_p(ctx, n, "OFFBOARDING")
    u = ensure_login(ctx)
    u.open_list()
    expect(u.row_status(part).splitlines()[0].strip() == status_text("OFFBOARDING"),
           f"{part.organization} is shown as {u.row_status(part)!r}")
    rep = u.action(u.row(part), T("participants.action.repeatOffboard.aria", organization=part.organization),
                   exact=True)
    expect(rep.count() == 1, "the row offers no Repeat off-boarding")


@step(r"in the UI I choose repeat off-boarding")
def choose_repeat(ctx):
    u = ui(ctx)
    part = P(ctx)
    ctx.ui_offboard_before = len(u.calls_of("offboard"))
    u.hold.add("offboard")
    if u.dialog().count() and u.dialog().first.is_visible():
        u.dialog().get_by_role("button", name=T("offb.result.repeat"), exact=True).click()
        u.dialog().get_by_role("heading", name=T("offb.confirmRepeat.title", organization=part.organization)).wait_for()
    else:
        open_offboard(ctx, part, repeat=True)


@step(r"in the UI I see the confirmation dialog and no call is made before I confirm")
def see_repeat_confirm(ctx):
    u = ui(ctx)
    part = P(ctx)
    u.dialog().get_by_role("heading", name=T("offb.confirmRepeat.title", organization=part.organization)).wait_for()
    u.text_visible(T("offb.confirmRepeat.intro", organization=part.organization), u.dialog())
    u.page.wait_for_timeout(1000)
    expect(len(u.calls_of("offboard")) == ctx.ui_offboard_before, "a call was sent before confirming")


@step(r"in the UI after confirming one POST is sent and I see the new result")
def confirm_repeat_and_result(ctx):
    u = ui(ctx)
    part = P(ctx)
    confirm_dialog(ctx, part, repeat=True, hold=True)
    expect(len(u.calls_of("offboard")) == ctx.ui_offboard_before + 1,
           f"{len(u.calls_of('offboard')) - ctx.ui_offboard_before} calls after confirming")
    heading = answer(ctx, part, canned(part, "COMPLETED", "OFFBOARDED", [], revoked=1, notification="QUEUED"),
                     status="OFFBOARDED")
    expect(heading == T("offb.result.completed.heading", organization=part.organization),
           f"the new result shows {heading!r}")
    u.text_visible(T("offb.result.checks.notRun"), u.dialog())


@step(r"in the UI the answer is 201 with a NOT_APPLICABLE check")
def given_not_applicable(ctx):
    part = make_p(ctx, "P", "ACTIVE")
    start_confirmed(ctx, part, hold=True)
    answer(ctx, part, canned(part, "COMPLETED", "OFFBOARDED", [chk("ACTIVE_CONTRACTS", "PASSED"),
                                                               chk("ACTIVE_RESOURCE_DESCRIPTIONS", "NOT_APPLICABLE")],
                             revoked=1, notification="QUEUED"), status="OFFBOARDED")


@step(r"in the UI I see the result")
def see_the_result(ctx):
    wait_result(ctx, P(ctx))


@step(r"in the UI that check is not shown as failed or not possible")
def na_not_failed(ctx):
    u = ui(ctx)
    d = u.dialog()
    u.text_visible(T("offb.result.check.ACTIVE_RESOURCE_DESCRIPTIONS"), d)
    u.text_visible(T("offb.result.outcome.NOT_APPLICABLE"), d)
    u.text_visible(T("offb.result.outcome.NOT_APPLICABLE.help.ACTIVE_RESOURCE_DESCRIPTIONS"), d)
    text = dialog_text(ctx)
    expect("Failed:" not in text and T("offb.result.outcome.NOT_POSSIBLE") not in text,
           "the NOT_APPLICABLE check is shown as failed or not possible")


@step(r"in the UI the answer is 409 invalidState")
def answer_409_invalid(ctx):
    part = P(ctx)
    answer(ctx, part, problem("invalidState", 409), status="OFFBOARDED")


@step(r"in the UI I see that the off-boarding is not allowed for (?P<n>\w+)")
def see_not_allowed(ctx, n):
    u = ui(ctx)
    part = P(ctx, n)
    u.dialog().get_by_role("heading", name=T("offb.error.heading")).wait_for()
    u.text_visible(T("offb.error.invalidState.offboarded", organization=part.organization), u.dialog())


@step(r"in the UI (?P<n>\w+) is shown with its status as read from the Identity Provider")
def status_as_read(ctx, n):
    part = P(ctx, n)
    want = T("offb.result.statusNow", status=status_text(stub_status(part)))
    expect(status_line(ctx) == want, f"status line {status_line(ctx)!r}, expected {want!r}")
    expect(reread_after_answer(ctx, part), "the participant was not read again after the answer")


@step(r"in the UI the answer is 409 resourceInUse")
def answer_409_in_use(ctx):
    answer(ctx, P(ctx), problem("resourceInUse", 409))


@step(r"in the UI I see that another off-boarding of (?P<n>\w+) is running")
def see_in_use(ctx, n):
    u = ui(ctx)
    u.text_visible(T("offb.error.resourceInUse", organization=P(ctx, n).organization), u.dialog())


@step(r"in the UI the call is not sent again by itself")
def not_sent_again(ctx):
    u = ui(ctx)
    try:
        u.page.wait_for_timeout(4000)
    except Exception:  # noqa: BLE001
        time.sleep(4)
    for kind, n in ctx.ui_sent.items():
        got = len(u.calls_of(kind))
        expect(got == n, f"{got} {kind} calls for {n} activations")


def round_trip(ctx, part, ans, label, status=None, gone=False, authority=None, from_detail=False):
    """One more attempt in the same scenario: open the dialog, confirm, answer, observe."""
    u = ui(ctx)
    if not (u.dialog().count() and u.dialog().first.is_visible()):
        if from_detail and not u.on_detail(part):
            u.open_detail(part)
        open_offboard(ctx, part)
        confirm_dialog(ctx, part, hold=True)
    heading = answer(ctx, part, ans, status=status, gone=gone, authority=authority)
    obs = observe(ctx, part, label)
    obs["heading"] = heading
    return obs


@step(r"in the UI the answer is 403, 404, 500 or 503")
def answers_403_404_500_503(ctx):
    part = P(ctx)
    for code, ptype in ((403, "accessDenied"), (500, "internalError"), (503, "dependencyUnavailable")):
        round_trip(ctx, part, problem(ptype, code), str(code), status="ACTIVE")
        close_dialog(ctx)
    obs = round_trip(ctx, part, problem("resourceNotFound", 404), "404", gone=True, from_detail=True)
    close_dialog(ctx)
    obs["after_close_list"] = u_on_list = ui(ctx).on_list()
    obs["listed_after"] = ui(ctx).page.get_by_role("link", name=part.organization, exact=True).count() if u_on_list else None


@step(r"in the UI I see the matching error text")
def see_matching_error(ctx):
    part = P(ctx)
    keys = {"403": "offb.error.accessDenied", "404": "offb.error.resourceNotFound",
            "500": "offb.error.internalError", "503": "offb.error.dependencyUnavailable",
            "sameOperator": "offb.error.sameOperator", "invalidState": "offb.error.invalidState.forcedNotPending",
            "resourceInUse": "offb.error.resourceInUse.forced"}
    bad = []
    for o in ctx.ui_obs:
        want = T(keys[o["label"]], organization=part.organization)
        if want not in o["text"] or o["heading"] != T("offb.error.heading"):
            bad.append((o["label"], o["heading"], o["text"][:300]))
    expect(not bad, f"wrong or missing error texts: {bad}")


@step(r"in the UI for 403, 500 and 503 (?P<n>\w+) is shown with its status read again")
def status_read_again_codes(ctx, n):
    want = T("offb.result.statusNow", status=status_text("ACTIVE"))
    bad = [(o["label"], o["status_line"], o["reread"]) for o in ctx.ui_obs
           if o["label"] in ("403", "500", "503") and not (o["status_line"] == want and o["reread"])]
    expect(not bad, f"status not read again: {bad}")


@step(r"in the UI for 404 (?P<n>\w+) is no longer listed and closing from the detail page leads to the list")
def after_404(ctx, n):
    o = [x for x in ctx.ui_obs if x["label"] == "404"][0]
    expect(o["status_line"] is None, f"a status line is shown after 404: {o['status_line']}")
    expect(o.get("after_close_list"), f"closing after 404 from the detail page did not lead to the list: {ui(ctx).page.url}")
    expect(o.get("listed_after") == 0, f"{P(ctx, n).organization} is still listed after 404")


@step(r"in the UI an off-boarding attempt for (?P<n>\w+) has ended")
def attempt_ended(ctx, n):
    part = make_p(ctx, n, "ACTIVE")
    start_confirmed(ctx, part, hold=True)
    answer(ctx, part, Answer(passthrough=True))


@step(r"in the UI I return to the participant list")
def return_to_list(ctx):
    ctx.ui_close_at = time.time()
    close_dialog(ctx)


@step(r"in the UI (?P<n>\w+) is shown with its current status as read from the Identity Provider")
def current_status(ctx, n):
    u = ui(ctx)
    part = P(ctx, n)
    expect(u.on_list(), f"not on the list: {u.page.url}")
    reads = [q for q, at in zip(u.list_calls, u.list_call_times) if at >= ctx.ui_close_at]
    expect(reads, "the list was not read again after the dialog closed")
    want = status_text(stub_status(part))
    shown = u.row_status(part).splitlines()[0].strip()
    expect(shown == want, f"{part.organization} is shown as {shown!r}, the Identity Provider says {want!r}")


@step(r"in the UI the answer is 201 COMPLETED with notification NO_ADDRESS")
def answer_no_address(ctx):
    part = P(ctx)
    answer(ctx, part, canned(part, "COMPLETED", "OFFBOARDED", [chk("ACTIVE_CONTRACTS", "PASSED"),
                                                               chk("ACTIVE_RESOURCE_DESCRIPTIONS", "NOT_APPLICABLE")],
                             revoked=2, disabled=1, notification="NO_ADDRESS"), status="OFFBOARDED")


@step(r"in the UI I see that no e-mail was sent and I must inform (?P<n>\w+) another way")
def see_no_address(ctx, n):
    u = ui(ctx)
    u.text_visible(T("offb.result.notification.label"), u.dialog())
    u.text_visible(T("offb.result.notification.NO_ADDRESS"), u.dialog())


@step(r"in the UI I see the counts of revoked credentials and disabled accounts")
def see_counts(ctx):
    u = ui(ctx)
    u.text_visible(T("offb.result.revokedCredentials", revokedCredentials=2), u.dialog())
    u.text_visible(T("offb.result.disabledAccounts", disabledAccounts=1), u.dialog())


@step(r"in the UI the answer is 401")
def answer_401(ctx):
    answer(ctx, P(ctx), problem("authenticationRequired", 401))


@step(r"in the UI I see that my session has ended, without a status line for (?P<n>\w+)")
def see_401(ctx, n):
    u = ui(ctx)
    u.text_visible(T("offb.error.authenticationRequired"), u.dialog())
    expect(status_line(ctx) is None, f"a status line is shown after 401: {status_line(ctx)}")


@step(r"in the UI closing it leads to the login")
def close_to_login(ctx):
    u = ui(ctx)
    t0 = time.time()
    u.dialog().get_by_role("button", name=T("offb.result.close"), exact=True).click()
    realm = UI.keycloak_realm_url()
    deadline = time.time() + 20
    while time.time() < deadline:
        if any(at >= t0 and url.startswith(realm) for at, url in u.navigations):
            break
        u.page.wait_for_timeout(200)
    went = [url for at, url in u.navigations if at >= t0]
    expect(any(url.startswith(realm) for url in went),
           f"Close after 401 did not lead to the Keycloak login; navigations after Close: {went}, now at {u.page.url}")


@step(r"in the UI the answer is 400, 406 or an answer the UI does not know")
def answers_400_406_unknown(ctx):
    part = P(ctx)
    rounds = [
        ("400", problem("invalidInput", 400), "offb.error.invalidInput"),
        ("406", problem("notAcceptable", 406), "offb.error.notAcceptable"),
        ("400-other-type", Answer(400, UI.problem_body("resourceInUse", 400) | {"status": 400},
                                  "application/problem+json"), "offb.error.unknown"),
        ("405", problem("methodNotAllowed", 405), "offb.error.unknown"),
        ("502-no-problem", Answer(502, "<html><body>Bad gateway</body></html>", "text/html"), "offb.error.unknown"),
    ]
    for label, ans, key in rounds:
        obs = round_trip(ctx, part, ans, label, status="ACTIVE")
        obs["want"] = T(key, organization=part.organization)
        close_dialog(ctx)


@step(r"in the UI I see the matching text, or the text for an unexpected answer")
def see_matching_or_unknown(ctx):
    bad = [(o["label"], o["text"][:300]) for o in ctx.ui_obs if o.get("want") and o["want"] not in o["text"]]
    expect(not bad, f"wrong texts: {bad}")


@step(r"in the UI (?P<n>\w+) is shown with its status read again")
def status_read_again(ctx, n):
    want = T("offb.result.statusNow", status=status_text("ACTIVE"))
    bad = [(o["label"], o["status_line"], o["reread"]) for o in ctx.ui_obs
           if not (o["status_line"] == want and o["reread"])]
    expect(not bad, f"status not read again: {bad}")


@step(r"in the UI no answer arrives within 75 seconds or the connection fails")
def no_answer(ctx):
    part = P(ctx)
    ctx.ui_answer_at = time.time()
    ui(ctx).release(Answer(abort=True))
    h = wait_result(ctx, part, timeout=20000)
    o = observe(ctx, part, "connection")
    o["heading"] = h
    close_dialog(ctx)
    # the 75-second limit: the call is held and never answered
    open_offboard(ctx, part)
    confirm_dialog(ctx, part, hold=True)
    t0 = time.time()
    ctx.ui_answer_at = t0
    h = wait_result(ctx, part, timeout=95000)
    o = observe(ctx, part, "timeout")
    o["heading"] = h
    o["after_s"] = time.time() - ui(ctx).calls_of("offboard")[-1]["at"]


@step(r"in the UI I see that no answer was received and I should wait a minute")
def see_no_answer(ctx):
    want = T("offb.error.noAnswer")
    bad = [(o["label"], o["text"][:300]) for o in ctx.ui_obs if want not in o["text"]]
    expect(not bad, f"no-answer text missing: {bad}")
    t = [o for o in ctx.ui_obs if o["label"] == "timeout"][0]
    expect(70 <= t["after_s"] <= 85, f"the no-answer state came {t['after_s']:.0f} s after the call, expected about 75 s")


@step(r"in the UI the answer is 409 invalidState and (?P<n>\w+) read again is OFFBOARDED, the authority or neither")
def invalid_state_three(ctx, n):
    part = P(ctx, n)
    rounds = [("neither", "ACTIVE", False, "offb.error.invalidState"),
              ("authority", "ACTIVE", True, "offb.error.invalidState.authority"),
              ("offboarded", "OFFBOARDED", False, "offb.error.invalidState.offboarded")]
    for label, status, auth_flag, key in rounds:
        obs = round_trip(ctx, part, problem("invalidState", 409), label, status=status, authority=auth_flag)
        obs["want"] = T(key, organization=part.organization)
        drop_overrides(ctx, part)
        close_dialog(ctx)


@step(r"in the UI I see the matching text, never taken from the problem detail")
def see_matching_not_detail(ctx):
    bad = [(o["label"], o["text"][:400]) for o in ctx.ui_obs if o["want"] not in o["text"]]
    leaked = [o["label"] for o in ctx.ui_obs if "detail text the UI must not show" in o["text"]]
    expect(not bad, f"wrong texts: {bad}")
    expect(not leaked, f"the problem detail is shown for: {leaked}")


@step(r"in the UI the answer is an error and (?P<n>\w+) read again is OFFBOARDING")
def error_reread_offboarding(ctx, n):
    answer(ctx, P(ctx, n), problem("dependencyUnavailable", 503), status="OFFBOARDING")


@step(r"in the UI choosing it opens the repeat confirmation without a call")
def choosing_repeat_no_call(ctx):
    choose_repeat(ctx)
    see_repeat_confirm(ctx)


@step(r"in the UI the answer is 201 STOPPED with FAILED, NOT_POSSIBLE or both")
def stopped_advice(ctx):
    part = P(ctx)
    rounds = [("failed", [chk("ACTIVE_CONTRACTS", "FAILED", 2), chk("ACTIVE_RESOURCE_DESCRIPTIONS", "NOT_APPLICABLE")]),
              ("notPossible", [chk("ACTIVE_CONTRACTS", "NOT_POSSIBLE"), chk("ACTIVE_RESOURCE_DESCRIPTIONS", "NOT_APPLICABLE")]),
              ("both", [chk("ACTIVE_CONTRACTS", "FAILED", 1), chk("ACTIVE_RESOURCE_DESCRIPTIONS", "NOT_POSSIBLE")])]
    for label, checks in rounds:
        round_trip(ctx, part, canned(part, "STOPPED", "ACTIVE", checks), label)
        close_dialog(ctx)


@step(r"in the UI I see the inform text, the wait text, or both, as matches the outcomes")
def see_advice(ctx):
    inform, wait = T("offb.result.stopped.next.failed"), T("offb.result.stopped.next.notPossible")
    want = {"failed": (True, False), "notPossible": (False, True), "both": (True, True)}
    bad = []
    for o in ctx.ui_obs:
        got = (inform in o["text"], wait in o["text"])
        if got != want[o["label"]]:
            bad.append((o["label"], {"inform": got[0], "wait": got[1]}))
    expect(not bad, f"advice does not match the outcomes: {bad}")


# ============================================================================================ OFFB-20
def three_statuses(ctx):
    for name, status in (("A", "ACTIVE"), ("B", "OFFBOARDING"), ("D", "OFFBOARDED")):
        if name not in ctx.participants:
            make_p(ctx, name, status)


@step(r"in the UI I am logged in with a role that may read the participant list")
def logged_in_reader(ctx):
    three_statuses(ctx)
    ui(ctx)
    ctx.ui_readers = ["operator1", "notary1"]


@step(r"in the UI I see a status column with Active, Offboarding or Offboarded")
def see_status_column(ctx):
    bad = []
    for user, seen in ctx.ui_seen.items():
        for name, status in (("A", "ACTIVE"), ("B", "OFFBOARDING"), ("D", "OFFBOARDED")):
            if seen.get(name) != status_text(status):
                bad.append((user, name, seen.get(name)))
    expect(not bad, f"wrong status column values: {bad}")


def view_as_readers(ctx, what):
    ctx.ui_seen = {}
    for user in ctx.ui_readers:
        view = ensure_login(ctx, user) if user == "operator1" else second_ui(ctx, user)
        seen = {}
        if what == "list":
            view.open_list()
            view.column_index(T("participants.list.column.status"))
            for name in ("A", "B", "D"):
                seen[name] = view.row_status(P(ctx, name)).splitlines()[0].strip()
        else:
            for name in ("A", "B", "D"):
                view.open_detail(P(ctx, name))
                seen[name] = view.detail_status().splitlines()[0].strip()
        ctx.ui_seen[user] = seen


@step(r"in the UI I open the detail page of a participant")
def open_detail_any(ctx):
    view_as_readers(ctx, "detail")


@step(r"in the UI I see its status")
def see_its_status(ctx):
    see_status_column(ctx)


@step(r"in the UI (?P<n>\w+) is listed with status Offboarded")
def listed_offboarded(ctx, n):
    u = ui(ctx)
    part = P(ctx, n)
    shown = u.row_status(part).splitlines()[0].strip()
    expect(shown == status_text("OFFBOARDED"), f"{part.organization} is shown as {shown!r}")


@step(r"in the UI the list holds Active, Offboarding and Offboarded participants")
def list_holds_three(ctx):
    three_statuses(ctx)
    u = ensure_login(ctx)
    u.open_list()


def choose_statuses(ctx, statuses, u=None):
    """Choose statuses in the status filter (multi-select of participants.filter.status.aria)."""
    u = u or ui(ctx)
    ctrl = u.page.get_by_label(T("participants.filter.status.aria")).or_(
        u.page.get_by_role("button", name=T("participants.filter.status.aria")))
    ctrl.first.click()
    for s in statuses:
        label = status_text(s)
        opt = u.page.get_by_role("option", name=label, exact=True).or_(
            u.page.get_by_role("checkbox", name=label, exact=True))
        opt.first.click()
        u.settle(300)
    u.page.keyboard.press("Escape")
    u.settle(500)


@step(r"in the UI I filter the list on status Offboarded")
def filter_offboarded(ctx):
    choose_statuses(ctx, ["OFFBOARDED"])


@step(r"in the UI only Offboarded participants are shown")
def only_offboarded(ctx):
    u = ui(ctx)
    shown = u.statuses_shown()
    expect(shown and all(s == status_text("OFFBOARDED") for s in shown), f"the list shows {shown}")
    expect(u.list_calls[-1].get("statuses") == ["OFFBOARDED"], f"the list was read with {u.list_calls[-1]}")


@step(r"in the UI a user with IATTR_M views the participant list")
def iattr_views_list(ctx):
    ensure_login(ctx, "operator1").open_list()


@step(r"in the UI (?P<n>\w+) is shown with status Offboarding, not as final, with the repeat action")
def offboarding_not_final(ctx, n):
    u = ui(ctx)
    part = P(ctx, n)
    cell = u.row_status(part)
    expect(cell.splitlines()[0].strip() == status_text("OFFBOARDING"), f"status cell {cell!r}")
    expect(T("participants.status.OFFBOARDING.note") in cell, f"status cell {cell!r} lacks the not-final note")
    rep = u.action(u.row(part), T("participants.action.repeatOffboard.aria", organization=part.organization), exact=True)
    expect(rep.count() == 1, "no Repeat off-boarding in the row")


@step(r"in the UI a NOTARY user sees the same status without the repeat action")
def notary_same(ctx):
    part = P(ctx)
    v = second_ui(ctx, "notary1")
    v.open_list()
    cell = v.row_status(part)
    expect(cell.splitlines()[0].strip() == status_text("OFFBOARDING") and
           T("participants.status.OFFBOARDING.note") in cell, f"NOTARY sees {cell!r}")
    for key in ("participants.action.repeatOffboard", "participants.action.offboard"):
        n = v.row(part).get_by_role("button", name=T(key)).count() + v.row(part).get_by_role("link", name=T(key)).count()
        expect(n == 0, f"NOTARY sees {T(key)}")


@step(r"in the UI the list is filtered on Offboarded")
def list_filtered_offboarded(ctx):
    list_holds_three(ctx)
    choose_statuses(ctx, ["OFFBOARDED"])
    only_offboarded(ctx)


@step(r"in the UI I clear the filter")
def clear_filter(ctx):
    u = ui(ctx)
    u.action(u.page, T("participants.filter.clear"), exact=True).first.click()
    u.settle(500)


@step(r"in the UI participants of every status are shown again")
def every_status(ctx):
    u = ui(ctx)
    shown = set(u.statuses_shown())
    want = {status_text(s) for s in ("ACTIVE", "OFFBOARDING", "OFFBOARDED")}
    expect(want <= shown, f"the list shows {shown}")
    expect(not u.list_calls[-1].get("statuses"), f"the list was read with {u.list_calls[-1]}")


@step(r"in the UI I filter on Active and Offboarding")
def filter_two(ctx):
    choose_statuses(ctx, ["ACTIVE", "OFFBOARDING"])


@step(r"in the UI both statuses are shown and no Offboarded one")
def both_shown(ctx):
    u = ui(ctx)
    shown = set(u.statuses_shown())
    expect(shown == {status_text("ACTIVE"), status_text("OFFBOARDING")}, f"the list shows {shown}")
    expect(sorted(u.list_calls[-1].get("statuses") or []) == ["ACTIVE", "OFFBOARDING"],
           f"the list was read with {u.list_calls[-1]}")


@step(r"in the UI I view participant (?P<n>\w+) with status (?P<status>OFFBOARDING|OFFBOARDED)")
def view_p_status(ctx, n, status):
    make_p(ctx, n, status)
    u = ensure_login(ctx)
    u.open_list()
    u.row(P(ctx, n)).wait_for()


def action_occurrences(ctx, part, label):
    """Every occurrence of an action with this visible label, in P's row and on P's detail page."""
    u = ui(ctx)
    out = []
    u.open_list()
    for i in range(u.action(u.row(part), label, exact=True).count()):
        out.append(("list", i))
    u.open_detail(part)
    for i in range(u.action(u.page, label, exact=True).count()):
        out.append(("detail", i))
    return out


def check_disabled_with_reason(ctx, part, labels, reason):
    u = ui(ctx)
    found, bad = {}, []
    for where in ("list", "detail"):
        if where == "list":
            u.open_list()
            scope = u.row(part)
        else:
            u.open_detail(part)
            scope = u.page
        for label in labels:
            locs = u.action(scope, label, exact=True)
            for i in range(locs.count()):
                loc = locs.nth(i)
                found[label] = found.get(label, 0) + 1
                state = {"where": where, "label": label, "disabled": u.is_disabled(loc)}
                u.page.mouse.move(0, 0)
                u.page.evaluate("() => document.activeElement && document.activeElement.blur()")
                u.page.wait_for_timeout(200)
                loc.hover()
                u.page.wait_for_timeout(500)
                state["hover"] = u.page.get_by_text(reason, exact=True).filter(visible=True).count() > 0
                u.page.mouse.move(0, 0)
                u.page.keyboard.press("Escape")
                u.page.wait_for_timeout(200)
                loc.focus()
                u.page.wait_for_timeout(500)
                state["focus"] = u.page.get_by_text(reason, exact=True).filter(visible=True).count() > 0
                state["focusable"] = loc.evaluate("el => document.activeElement === el")
                u.page.evaluate("() => document.activeElement && document.activeElement.blur()")
                if not (state["disabled"] and state["hover"] and state["focus"] and state["focusable"]):
                    bad.append(state)
    missing = [l for l in labels if not found.get(l)]
    return missing, bad


@step(r"in the UI Revoke is available")
def revoke_available(ctx):
    u = ui(ctx)
    part = P(ctx)
    label = T("participants.action.revoke")
    for where in ("list", "detail"):
        if where == "list":
            u.open_list()
            scope = u.row(part)
        else:
            u.open_detail(part)
            scope = u.page
        loc = u.action(scope, label, exact=True)
        expect(loc.count() >= 1, f"{where}: no Revoke")
        expect(not u.is_disabled(loc.first), f"{where}: Revoke is disabled")


@step(r"in the UI Suspend, Re-activate and Renew are disabled with their reason readable on hover and on focus")
def disabled_offboarding(ctx):
    labels = [T("participants.action.suspend"), T("participants.action.reactivate"), "Renew"]
    missing, bad = check_disabled_with_reason(ctx, P(ctx), labels, T("participants.action.disabled.offboarding"))
    expect(not missing, f"actions not shown at all: {missing}")
    expect(not bad, f"not disabled with a readable reason: {bad}")


@step(r"in the UI Revoke, Suspend, Re-activate and Renew are disabled with the reason readable on hover and on focus")
def disabled_offboarded(ctx):
    labels = [T("participants.action.revoke"), T("participants.action.suspend"),
              T("participants.action.reactivate"), "Renew"]
    missing, bad = check_disabled_with_reason(ctx, P(ctx), labels, T("participants.action.disabled.offboarded"))
    expect(not missing, f"actions not shown at all: {missing}")
    expect(not bad, f"not disabled with a readable reason: {bad}")


@step(r"in the UI the list is filtered on Offboarding and Offboarded and shows its second page")
def filtered_second_page(ctx):
    u = ui(ctx)
    # 12 more participants in the two statuses ahead of P, so P is on page 2 of 2 (page size 10, U22)
    for i in range(12):
        s = "OFFBOARDED" if i % 2 else "OFFBOARDING"
        rec = {"id": f"00000000-0000-4000-8000-{i:012d}", "organization": f"Filler {i:02d} {ctx.rid}",
               "tierOnePublicKey": M.PUBKEY, "isAuthority": False, "creationTimestamp": M.CREATED,
               "updateTimestamp": M.CREATED, "status": s, "statusChangeTimestamp": M.CREATED,
               "participantRoles": ["CONSUMER"], "agents": []}
        u.synthetic.append(rec)
    u.synthetic.append({**u.synthetic[0], "id": "00000000-0000-4000-8000-0000000000aa",
                        "organization": f"Filler active {ctx.rid}", "status": "ACTIVE"})
    make_p(ctx, "P", "OFFBOARDING")
    ensure_login(ctx)
    u.open_list()
    choose_statuses(ctx, ["OFFBOARDING", "OFFBOARDED"])
    u.action(u.page, T("participants.pager.next"), exact=True).first.click()
    u.settle(500)
    u.text_visible(T("participants.pager.status", page=2, pageCount=2))
    u.row(P(ctx)).wait_for()


def list_state(ctx, label):
    u = ui(ctx)
    u.settle(500)
    part = P(ctx)
    last = u.list_calls[-1] if u.list_calls else {}
    chips = [s for s in ("OFFBOARDING", "OFFBOARDED", "ACTIVE")
             if u.page.get_by_role("button", name=T("participants.filter.chip.remove.aria",
                                                    status=status_text(s))).count()]
    return {"label": label, "on_list": u.on_list(), "statuses": sorted(last.get("statuses") or []),
            "page": (last.get("page") or ["0"])[0], "chips": chips,
            "pager": u.has_text(T("participants.pager.status", page=2, pageCount=2)),
            "p_listed": u.row(part).count() == 1}


@step(r"in the UI I open a detail page and go back, close the dialog or reload")
def detail_back_dialog_reload(ctx):
    u = ui(ctx)
    part = P(ctx)
    states = []
    u.row(part).get_by_role("link", name=part.organization, exact=True).click()
    u.page.wait_for_url(re.compile(re.escape(f"{UI.LIST_PATH}/{part.pid}")))
    u.settle()
    u.page.go_back()
    states.append(list_state(ctx, "back"))
    open_offboard(ctx, part, repeat=True)
    u.dialog().get_by_role("button", name=T("offb.confirm.cancel"), exact=True).click()
    u.dialog().wait_for(state="hidden")
    states.append(list_state(ctx, "dialog closed"))
    u.page.reload()
    u.list_heading().wait_for()
    states.append(list_state(ctx, "reload"))
    ctx.ui_states = states


@step(r"in the UI the list shows the same filter on its second page")
def same_filter_page(ctx):
    bad = [s for s in ctx.ui_states if not (s["on_list"] and s["statuses"] == ["OFFBOARDED", "OFFBOARDING"]
                                             and s["page"] == "1" and s["p_listed"]
                                             and sorted(s["chips"]) == ["OFFBOARDED", "OFFBOARDING"])]
    expect(not bad, f"filter or page lost: {bad}")


@step(r"in the UI the pager shows Page 2 of the number of pages")
def pager_page2(ctx):
    bad = [s for s in ctx.ui_states if not s["pager"]]
    expect(not bad, f"the pager does not show {T('participants.pager.status', page=2, pageCount=2)!r}: {bad}")


@step(r"in the UI changing the filter shows the first page")
def change_filter_first_page(ctx):
    u = ui(ctx)
    choose_statuses(ctx, ["ACTIVE"])
    last = u.list_calls[-1]
    expect((last.get("page") or ["0"])[0] == "0", f"after changing the filter the list was read with {last}")
    u.text_visible(T("participants.pager.status", page=1, pageCount=2))


@step(r"in the UI I open the list from a page address with statuses=SUSPENDED")
def open_with_suspended(ctx):
    make_p(ctx, "P", "ACTIVE")
    u = ensure_login(ctx)
    ctx.ui_list_mark = len(u.list_calls)
    u.page.goto(C.UI_URL + UI.LIST_PATH + "?statuses=SUSPENDED")


@step(r"in the UI the list is loaded")
def list_loaded(ctx):
    u = ui(ctx)
    u.list_heading().wait_for()
    u.settle(800)


@step(r"in the UI the unknown status is dropped before the list is read")
def unknown_dropped(ctx):
    u = ui(ctx)
    calls = u.list_calls[ctx.ui_list_mark:]
    expect(calls, "the list was not read")
    bad = [c for c in calls if "SUSPENDED" in (c.get("statuses") or [])]
    expect(not bad, f"the list was read with the unknown status: {bad}")
    u.row(P(ctx)).wait_for()


@step(r"in the UI I see a note that the status was ignored")
def note_ignored(ctx):
    ui(ctx).text_visible(T("participants.filter.invalidDropped"))


# ============================================================================================ OFFB-27
@step(r"in the UI the answer is 201 STOPPED with a NOT_POSSIBLE check and no FAILED check")
def stopped_np_only(ctx):
    answer_stopped_np(ctx)


@step(r"in the UI the result offers Request forced off-boarding next to Close")
def offers_request_forced(ctx):
    u = ui(ctx)
    d = u.dialog()
    expect(d.get_by_role("button", name=T("offb.result.requestForced"), exact=True).count() == 1,
           "no Request forced off-boarding in the stopped result")
    expect(d.get_by_role("button", name=T("offb.result.close"), exact=True).count() == 1, "no Close")
    u.text_visible(T("offb.result.stopped.forcedHint"), d)


@step(r"in the UI the action is not shown when a check is FAILED")
def no_forced_when_failed(ctx):
    u = ui(ctx)
    part = P(ctx)
    close_dialog(ctx)
    bad = []
    for label, checks in (("failed+notPossible", [chk("ACTIVE_CONTRACTS", "FAILED", 2),
                                                  chk("ACTIVE_RESOURCE_DESCRIPTIONS", "NOT_POSSIBLE")]),
                          ("failed", [chk("ACTIVE_CONTRACTS", "FAILED", 1),
                                      chk("ACTIVE_RESOURCE_DESCRIPTIONS", "NOT_APPLICABLE")])):
        round_trip(ctx, part, canned(part, "STOPPED", "ACTIVE", checks), label)
        d = u.dialog()
        if d.get_by_role("button", name=T("offb.result.requestForced")).count() or \
                T("offb.result.stopped.forcedHint") in dialog_text(ctx):
            bad.append(label)
        close_dialog(ctx)
    expect(not bad, f"Request forced off-boarding is offered with a FAILED check: {bad}")


def forceable_p(ctx, name="P"):
    """P whose only agent does not answer, so an attempt stops with ACTIVE_CONTRACTS NOT_POSSIBLE (D108)."""
    part = make_p(ctx, name, "ACTIVE", behaviour={"kind": "none"})
    return part


@step(r"in the UI I chose Request forced off-boarding for (?P<n>\w+)")
def chose_request_forced(ctx, n):
    part = forceable_p(ctx, n)
    u = ensure_login(ctx)
    u.open_list()
    open_offboard(ctx, part)
    confirm_dialog(ctx, part, hold=True)
    heading = answer(ctx, part, Answer(passthrough=True))
    expect(heading == T("offb.result.stopped.heading"), f"setup: the attempt shows {heading!r}, not stopped")
    u.dialog().get_by_role("button", name=T("offb.result.requestForced"), exact=True).click()


@step(r"in the UI the request dialog opens")
def request_dialog_opens(ctx):
    part = P(ctx)
    ui(ctx).dialog().get_by_role("heading", name=T("offb.forced.request.title", organization=part.organization)).wait_for()


@step(r"in the UI it shows the checks not performed, the second-operator rule and the reason field")
def request_dialog_content(ctx):
    u = ui(ctx)
    d = u.dialog()
    u.text_visible(T("offb.result.check.ACTIVE_CONTRACTS"), d)
    u.text_visible(T("offb.result.outcome.NOT_POSSIBLE"), d)
    u.text_visible(T("offb.forced.request.fourEyes"), d)
    expect(u.reason_field(forced=True).count() == 1, "the request dialog has no reason field")


@step(r"in the UI Send request stays disabled until the reason is valid and sends one request")
def send_request(ctx):
    u = ui(ctx)
    d = u.dialog()
    field = u.reason_field(forced=True)
    submit = d.get_by_role("button", name=T("offb.forced.request.submit"), exact=True)
    states = {}
    for value in ("", "too short a reason", " " * 30):
        field.fill(value)
        states[repr(value)] = u.is_disabled(submit)
    expect(all(states.values()), f"Send request is enabled for an invalid reason: {states}")
    field.fill(U.FORCED_REASON)
    expect(not u.is_disabled(submit), "Send request stays disabled with a valid reason")
    with u.page.expect_response(lambda r: r.url.endswith("/forcedOffboardingRequests") and r.request.method == "POST",
                                timeout=60000) as info:
        submit.click()
        sent(ctx, "create")
    ctx.ui_response = info.value
    u.page.wait_for_timeout(1500)
    calls = u.calls_of("create")
    expect(len(calls) == 1, f"{len(calls)} requests were sent")
    expect((calls[0]["body"] or {}).get("reason") == U.FORCED_REASON, f"the request carried {calls[0]['body']!r}")


@step(r"in the UI after 201 I see that the request waits for a second operator, until when")
def request_pending_shown(ctx):
    u = ui(ctx)
    resp = ctx.ui_response
    expect(resp.status == 201, f"the request was answered {resp.status}")
    d = u.dialog()
    d.get_by_role("heading", name=T("offb.forced.pending.heading")).wait_for()
    before, after = T("offb.forced.pending.body").split("{expiresAt}")
    text = dialog_text(ctx)
    m = re.search(re.escape(before) + r"(.+?)" + re.escape(after[:25]), text)
    expect(m and m.group(1).strip() and "{" not in m.group(1), f"no expiry shown in {text[:400]!r}")


def pending_request(ctx, name="P", requester="operator1"):
    """API setup: P stopped with ACTIVE_CONTRACTS NOT_POSSIBLE and a PENDING forced request of requester."""
    ctx.execute_steps(f"Given {name} is an ACTIVE consumer whose checks pass")
    part = P(ctx, name)
    part.organization = f"Org {name} {ctx.rid}"
    ctx.execute_steps(f'''
        Given {name} can be forced
        And "{requester}" has requested a forced off-boarding of {name}
    ''')
    u = ui(ctx)
    if part not in u.listed:
        u.listed.append(part)
    return part


@step(r"in the UI a forced request for (?P<n>\w+) is PENDING")
def forced_pending(ctx, n):
    pending_request(ctx, n)


@step(r"in the UI a user with IATTR_M opens the detail page of (?P<n>\w+)")
def iattr_opens_detail(ctx, n):
    u = ensure_login(ctx, "operator2")
    u.open_detail(P(ctx, n))


@step(r"in the UI the status field shows that a forced off-boarding waits for confirmation")
def status_forced_pending(ctx):
    ui(ctx).text_visible(T("participants.status.forcedPending"))


@step(r"in the UI Review forced off-boarding replaces Off-board")
def review_replaces(ctx):
    u = ui(ctx)
    part = P(ctx)
    rev = u.action(u.page, T("participants.action.reviewForced.aria", organization=part.organization), exact=True)
    expect(rev.count() == 1, "no Review forced off-boarding")
    expect(rev.first.inner_text().strip() == T("participants.action.reviewForced"), f"it reads {rev.first.inner_text()!r}")
    off = u.action(u.page, T("participants.action.offboard.aria", organization=part.organization), exact=True)
    expect(off.count() == 0, "Off-board is shown as well")


def open_review(ctx, part):
    u = ui(ctx)
    if not u.on_detail(part):
        u.open_detail(part)
    u.action(u.page, T("participants.action.reviewForced.aria", organization=part.organization), exact=True).first.click()
    u.dialog().get_by_role("heading", name=T("offb.forced.review.title", organization=part.organization)).wait_for()


@step(r"in the UI I am operator O2 and chose Review forced off-boarding for (?P<n>\w+)")
def o2_review(ctx, n):
    part = pending_request(ctx, n, "operator1")
    ensure_login(ctx, "operator2")
    open_review(ctx, part)


@step(r"in the UI I am operator O1, the requester, and chose Review forced off-boarding for (?P<n>\w+)")
def o1_review(ctx, n):
    part = pending_request(ctx, n, "operator1")
    ensure_login(ctx, "operator1")
    open_review(ctx, part)


@step(r"in the UI the review dialog opens")
def review_opens(ctx):
    part = P(ctx)
    ui(ctx).dialog().get_by_role("heading", name=T("offb.forced.review.title", organization=part.organization)).wait_for()


@step(r"in the UI it shows the requester, the time, the reason, the expiry and the checks not performed")
def review_content(ctx):
    u = ui(ctx)
    d = u.dialog()
    text = dialog_text(ctx)
    intro = re.escape(T("offb.forced.review.intro")).replace(re.escape("{requestedBy}"), r"(.+?)").replace(
        re.escape("{requestedAt}"), r"(.+?)")
    m = re.search(intro, text)
    expect(m, f"the requester line is missing: {text[:500]!r}")
    who = ("operator1", auth.subject("operator1"))
    expect(any(w in m.group(1) for w in who), f"the requester is not named: {m.group(1)!r}")
    expect(re.search(r"\d", m.group(2)), f"the request time is not shown: {m.group(2)!r}")
    u.text_visible(T("offb.forced.reason", reason=U.FORCED_REASON), d)
    exp = re.escape(T("offb.forced.review.expires")).replace(re.escape("{expiresAt}"), r"(.+?)")
    m = re.search(exp, text)
    expect(m and re.search(r"\d", m.group(1)), f"no expiry in {text[:500]!r}")
    u.text_visible(T("offb.result.check.ACTIVE_CONTRACTS"), d)
    u.text_visible(T("offb.result.outcome.NOT_POSSIBLE"), d)


@step(r"in the UI Confirm sends one confirmation, Cancel request sends a cancellation and Close sends nothing")
def review_buttons(ctx):
    u = ui(ctx)
    part = P(ctx)
    d = u.dialog()
    before = len(u.writes())
    d.get_by_role("button", name=T("offb.result.close"), exact=True).click()
    d.wait_for(state="hidden")
    u.page.wait_for_timeout(800)
    expect(len(u.writes()) == before, f"Close sent {u.writes()[before:]}")
    # Cancel request: the cancellation is sent; the suite answers it so the request stays pending for Confirm
    open_review(ctx, part)
    u.queued["cancel"] = [problem("invalidState", 409)]
    u.dialog().get_by_role("button", name=T("offb.forced.review.cancelRequest"), exact=True).click()
    sent(ctx, "cancel")
    u.page.wait_for_timeout(1500)
    expect(len(u.calls_of("cancel")) == 1, f"{len(u.calls_of('cancel'))} cancellations sent")
    expect(u.calls_of("cancel")[0]["path"].endswith("/cancellation"), "the cancellation went elsewhere")
    if u.dialog().count() and u.dialog().first.is_visible():
        close_dialog(ctx)
    open_review(ctx, part)
    confirm_btn = u.dialog().get_by_role("button", name=T("offb.forced.review.confirm"), exact=True)
    confirm_btn.click()
    sent(ctx, "confirm")
    wait_result(ctx, part)
    u.page.wait_for_timeout(1000)
    expect(len(u.calls_of("confirm")) == 1, f"{len(u.calls_of('confirm'))} confirmations sent")


@step(r"in the UI it says another operator must confirm and has no confirm button")
def own_request(ctx):
    u = ui(ctx)
    u.text_visible(T("offb.forced.review.ownRequest"), u.dialog())
    expect(u.dialog().get_by_role("button", name=T("offb.forced.review.confirm")).count() == 0,
           "the requester gets a confirm button")


@step(r"in the UI I can cancel my request or close the dialog")
def own_cancel_close(ctx):
    u = ui(ctx)
    part = P(ctx)
    d = u.dialog()
    d.get_by_role("button", name=T("offb.result.close"), exact=True).click()
    d.wait_for(state="hidden")
    u.page.wait_for_timeout(800)
    expect(not u.writes(), f"Close sent {u.writes()}")
    open_review(ctx, part)
    u.dialog().get_by_role("button", name=T("offb.forced.review.cancelRequest"), exact=True).click()
    sent(ctx, "cancel")
    u.text_visible(T("offb.forced.cancelled"), u.dialog())
    expect(len(u.calls_of("cancel")) == 1, f"{len(u.calls_of('cancel'))} cancellations sent")


@step(r"in the UI operator O2 confirmed a forced request for (?P<n>\w+)")
def o2_confirmed(ctx, n):
    part = pending_request(ctx, n, "operator1")
    u = ensure_login(ctx, "operator2")
    open_review(ctx, part)
    u.hold.add("confirm")
    u.dialog().get_by_role("button", name=T("offb.forced.review.confirm"), exact=True).click()
    sent(ctx, "confirm")
    u.wait_held()


@step(r"in the UI the answer is 201 with result FORCED")
def answer_forced(ctx):
    answer(ctx, P(ctx), Answer(passthrough=True))


@step(r"in the UI I see the forced text, the reason, who asked and confirmed, the checks, the counts and the e-mail state")
def see_forced(ctx):
    u = ui(ctx)
    part = P(ctx)
    d = u.dialog()
    d.get_by_role("heading", name=T("offb.result.forced.heading", organization=part.organization)).wait_for()
    u.text_visible(T("offb.result.forced.body"), d)
    text = dialog_text(ctx)
    for key, user in (("offb.forced.requestedBy", "operator1"), ("offb.forced.confirmedBy", "operator2")):
        prefix = T(key, requestedBy="", confirmedBy="").strip()
        lines = [l for l in text.splitlines() if l.strip().startswith(prefix)]
        expect(lines and (user in lines[0] or auth.subject(user) in lines[0]),
               f"{prefix!r} does not name {user}: {lines}")
    u.text_visible(T("offb.forced.reason", reason=U.FORCED_REASON), d)
    u.text_visible(T("offb.result.check.ACTIVE_CONTRACTS"), d)
    u.text_visible(T("offb.result.outcome.NOT_POSSIBLE"), d)
    for key in ("offb.result.revokedCredentials", "offb.result.disabledAccounts"):
        prefix = T(key, revokedCredentials="", disabledAccounts="").strip()
        expect(prefix in text, f"{prefix!r} missing")
    u.text_visible(T("offb.result.notification.label"), d)


@step(r"in the UI I confirm or cancel a forced request for (?P<n>\w+)")
def confirm_or_cancel(ctx, n):
    part = pending_request(ctx, n, "operator1")
    ensure_login(ctx, "operator2")
    open_review(ctx, part)


@step(r"in the UI the answer is 409 sameOperator, invalidState or resourceInUse")
def forced_409s(ctx):
    u = ui(ctx)
    part = P(ctx)
    rounds = [("sameOperator", "confirm", "offb.forced.review.confirm"),
              ("invalidState", "confirm", "offb.forced.review.confirm"),
              ("resourceInUse", "cancel", "offb.forced.review.cancelRequest")]
    for ptype, kind, button in rounds:
        if not (u.dialog().count() and u.dialog().first.is_visible()):
            open_review(ctx, part)
        u.hold.add(kind)
        u.dialog().get_by_role("button", name=T(button), exact=True).click()
        sent(ctx, kind)
        u.wait_held()
        heading = answer(ctx, part, problem(ptype, 409))
        obs = observe(ctx, part, ptype)
        obs["heading"] = heading
        close_dialog(ctx)


@step(r"in the UI I see the matching error text and the status of (?P<n>\w+) read again")
def forced_errors_seen(ctx, n):
    see_matching_error(ctx)
    want = T("offb.result.statusNow", status=status_text("ACTIVE"))
    bad = [(o["label"], o["status_line"], o["reread"]) for o in ctx.ui_obs
           if not (o["status_line"] == want and o["reread"])]
    expect(not bad, f"status not read again: {bad}")


use_step_matcher("parse")


# ============================================================================================ @a11y
use_step_matcher("re")

AXE_TAGS = ["wcag2a", "wcag2aa", "wcag21a", "wcag21aa"]


@step(r"in the UI the axe check of the page reports no WCAG 2\.1 AA violation")
def axe_check(ctx):
    import json
    import os
    from axe_playwright_python.sync_playwright import Axe
    u = ui(ctx)
    u.settle(500)
    scope = None
    if u.dialog().count() and u.dialog().first.is_visible():
        scope = {"include": [["[role=dialog]"]]}   # a dialog scenario checks the dialog (P8 names role=dialog)
    res = Axe().run(u.page, context=scope, options={"runOnly": {"type": "tag", "values": AXE_TAGS},
                                     "resultTypes": ["violations"]})
    violations = res.response.get("violations", [])
    out_dir = os.path.join(C.WORK, "reports", "a11y")
    os.makedirs(out_dir, exist_ok=True)
    name = re.sub(r"[^A-Za-z0-9_-]+", "_", ctx.scenario.name)[:80]
    with open(os.path.join(out_dir, f"{name}.json"), "w", encoding="utf-8") as fh:
        json.dump({"url": u.page.url, "tags": AXE_TAGS, "violations": violations}, fh, indent=1)
    summary = [f"{v['id']} ({v.get('impact')}, {len(v.get('nodes', []))} nodes): {v.get('help')}; e.g. "
               f"{(v.get('nodes') or [{}])[0].get('target')}" for v in violations]
    expect(not violations, "axe found WCAG 2.1 AA violations:\n  " + "\n  ".join(summary))


use_step_matcher("parse")
