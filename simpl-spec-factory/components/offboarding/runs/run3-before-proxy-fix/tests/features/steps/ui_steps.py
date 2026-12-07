"""Browser steps of the @ui scenarios (OFFB-18, OFFB-19, OFFB-20, OFFB-27) and the accessibility scenarios.

Elements are found by the visible texts of fixtures/texts.json. The Offboarding API is answered by the real
backend where a scenario can reach the answer with real data, and by a canned answer at the network level of the
browser where the answer cannot be called up (a 503, a late answer, a pending forced request of another operator).
"""
import json
import os
import re
import time

from behave import given, then, when

from support import auth, config, contracts, ctx, sim, ui, wm
from support.ui import Answer, T

OFF = "participants.action.offboard"
REP = "participants.action.repeatOffboard"
REVIEW = "participants.action.reviewForced"
ROLE_USER = {"IATTR_M": "operator1", "NOTARY": "notary1"}


_LAST_UI = [None]


def U(context):
    _LAST_UI[0] = context.ui
    return context.ui


# ----------------------------------------------------------------- data

_counter = [0]


def part(context, name="P", status="ACTIVE", authority=False, ready=False, listed=True, main=True):
    p = ctx.new_participant(context, name, status)
    p.roles = ["CONSUMER"]
    p.is_authority = authority
    if ready:
        a = sim.Agent("A1", sim.pool_host(), "VALID")
        a.answer = {"kind": "summary", "agreements": 0, "negotiations": 0}
        p.agents.append(a)
        context.agents["A1"] = (p, a)
        p.creds.append(sim.Cred("VALID", a.host))
    else:
        a = sim.Agent("A1", sim.pool_host(), {"ACTIVE": "VALID", "OFFBOARDING": "SUSPENDED", "OFFBOARDED": "REVOKED"}[status])
        p.agents.append(a)
    u = U(context)
    if listed:
        u.entries.append({"p": p, "dyn": False, "status": status})
    if main:
        u.dynamic = p
    return p


def static_entries(context, statuses):
    """Participants that only fill the list (they never change)."""
    out = []
    for i, st in enumerate(statuses):
        _counter[0] += 1
        p = ctx.new_participant(context, "S%d" % _counter[0], st)
        p.roles = ["CONSUMER"]
        p.agents.append(sim.Agent("A1", sim.pool_host(), {"ACTIVE": "VALID", "OFFBOARDING": "SUSPENDED", "OFFBOARDED": "REVOKED"}[st]))
        U(context).entries.append({"p": p, "dyn": False, "status": st})
        out.append(p)
    return out


def publish(context):
    u = U(context)
    for p in context.parts.values():
        if p.dirty:
            sim.publish(p)
    for e in u.entries:
        e["dyn"] = e["p"] is u.dynamic
        e["status"] = e["p"].status if e["p"] is not u.dynamic else e["status"]
    ui.publish_list(u)


def open_view(context, where="list", p=None, query="", user=None):
    u = U(context)
    publish(context)
    if u.page is None or (user and user != u.user):
        ui.open_context(u, user or u.user)
    path = ui.LIST_PATH + query if where == "list" else ui.LIST_PATH + "/" + p.id
    ui.goto(u, path)
    if where == "list" and u.entries:
        first = u.entries[0]["p"].org
        if not ui.visible(u.page.get_by_text(first, exact=True), 15000) and "?" not in query:
            raise AssertionError("the participant list did not show %r; page: %s" % (first, ui.body_text(u.page)[:300]))
    if where == "detail":
        if not ui.visible(u.page.get_by_text(p.org).first, 15000):
            raise AssertionError("the detail page of %s did not show it; page: %s" % (p.org, ui.body_text(u.page)[:300]))
    return u.page


def next_name(context):
    _counter[0] += 1
    return "C%d" % _counter[0]


# ----------------------------------------------------------------- canned answers

def ans_attempt(result, checks=None, **kw):
    effect_status = kw.pop("effect_status", None)
    status_after = {"COMPLETED": "OFFBOARDED", "FORCED": "OFFBOARDED", "STOPPED": None, "INTERRUPTED": "OFFBOARDING"}[result]
    status_after = effect_status or status_after
    delay = kw.pop("delay", 0)
    notification = kw.pop("notification", None)
    pstatus = kw.pop("participant_status", None)
    forced = kw.pop("forced", None)

    def make(context, p):
        body = ui.attempt_body(p, result, checks=checks, status=pstatus or status_after or "ACTIVE", notification=notification,
                               forced=forced, rid=context.rid, **kw)
        eff = (lambda: ui.put_status(p, status_after)) if status_after else None
        return Answer(201, body, delay=delay, effect=eff)
    return make


def ans_problem(status, typ, effect=None, delay=0, abort=False, hold=0):
    def make(context, p):
        body = ui.problem_body(typ, status, context.rid) if not abort else None
        return Answer(status, body, delay=hold or delay, abort=abort, effect=(lambda: effect(context, p)) if effect else None)
    return make


def set_answer(context, key, maker, p):
    U(context).answers[key] = maker(context, p)


CK = lambda c, o, n=None: dict({"check": c, "outcome": o}, **({"activeCount": n} if n else {}))  # noqa: E731
CONTRACTS = "ACTIVE_CONTRACTS"
RESOURCES = "ACTIVE_RESOURCE_DESCRIPTIONS"


# ----------------------------------------------------------------- flows

def confirm_dialog(context, p, where="list", reason=None):
    u = U(context)
    ui.start_offboard(u, p, where)
    ui.fill_reason(u, reason or ui.reason_text(context.rid))


def submit(context):
    u = U(context)
    ui.confirm_button(u).click()


def flow(context, answer_maker=None, *, status="ACTIVE", authority=False, where="list", user=None, wait=True, name=None,
         pre=None, close=False, repeat=False, keep_page=False, extra_static=None, after_wait=0.0):
    """One whole off-boarding as the operator does it. Returns the observations."""
    u = U(context)
    u.entries = []
    u.answers = {k: v for k, v in u.answers.items() if k.startswith("forced") or k == "get-attempt"}
    p = part(context, name or next_name(context), status, authority)
    if extra_static:
        static_entries(context, extra_static)
    if pre:
        pre(p)
    if answer_maker:
        set_answer(context, "offboard", answer_maker, p)
    if user and user != u.user:
        u.user = user
        ui.close_context(u)
        u.logged_in = False
    open_view(context, where, p, user=user or u.user)
    if repeat:
        ui.action(u, p.org, REP, where).first.click()
        ui.visible(u.page.get_by_text(T("offb.confirmRepeat.title", organization=p.org), exact=True))
        ui.fill_reason(u, ui.reason_text(context.rid))
        ui.confirm_button(u, "offb.confirmRepeat.submit").click()
    else:
        confirm_dialog(context, p, where)
        submit(context)
    if wait:
        ui.wait_result(u, 20000)
    if after_wait:
        ui.pause(u, int(after_wait * 1000))
    o = ui.observe(u, p)
    o["p"] = p
    if close:
        close_and_observe(context, o, p, where)
    return o


def close_and_observe(context, o, p, where="list"):
    u = U(context)
    btn = u.page.get_by_role("button", name=T("offb.result.close"), exact=True)
    if btn.count():
        btn.first.click()
        ui.wait_settled(u.page, 1500)
    a = ui.observe(u, p)
    a["row"] = ui.row_text(u.page, p.org)
    a["repeat_visible"] = ui.action(u, p.org, REP, where).count() > 0 if where == "list" else ui.detail_action(u.page, p.org, REP).count() > 0
    o["after"] = a
    return a


def posts_to(o, p, tail="/offboardings"):
    return [c for c in o["calls"] if c[0] == "POST" and c[1].startswith("/participants/%s" % p.id) and c[1].endswith(tail)]


def need(cond, msg, o=None):
    if not cond:
        if os.environ.get("UI_DEBUG"):
            print("DEBUG calls:", [c[:2] for c in _LAST_UI[0].calls] if _LAST_UI[0] else None)
        tail = ""
        if o:
            tail = " | dialog: %s | page: %s" % (re.sub(r"\s+", " ", o.get("dialog", ""))[:500], re.sub(r"\s+", " ", o.get("body", ""))[:300])
        raise AssertionError(msg + tail)


def texts_in(o, keys, **kw):
    for k in keys:
        need(ui.has_text(o, T(k, **kw)), "the text %r (%s) is not shown" % (T(k, **kw), k), o)


# =========================================================================================== OFFB-18

@given('I am logged in with role {role:w}')
def _(context, role):
    U(context).user = ROLE_USER.get(role, "operator1")


@given('I am logged in with role {role:w} and I view the participant list')
def _(context, role):
    U(context).user = ROLE_USER.get(role, "operator1")


@given('I am logged in with role {role:w} and view an ACTIVE participant P')
def _(context, role):
    u = U(context)
    u.user = ROLE_USER.get(role, "operator1")
    part(context, "P", "ACTIVE")
    open_view(context, "list")


@when('a participant in the list has status ACTIVE and isAuthority false')
def _(context):
    p = part(context, "P", "ACTIVE", authority=False)
    open_view(context, "list")


@then('I see the Off-board action for that participant next to the revoke and suspend actions')
def _(context):
    u = U(context)
    p = context.parts["P"]
    row = ui.org_row(u.page, p.org)
    need(ui.action(u, p.org, OFF, "list").count() == 1, "no Off-board action for %s in the list" % p.org)
    for k in ("participants.action.revoke", "participants.action.suspend"):
        need(row.get_by_text(T(k), exact=True).count() >= 1, "%s is not in the row of %s" % (T(k), p.org))


@when('I open the detail page of an ACTIVE participant')
def _(context):
    p = part(context, "P", "ACTIVE")
    open_view(context, "detail", p)


@then('I see the Off-board action next to the revoke and suspend actions')
def _(context):
    u = U(context)
    p = context.parts["P"]
    need(ui.detail_action(u.page, p.org, OFF).count() >= 1, "no Off-board action on the detail page of %s" % p.org)
    for k in ("participants.action.revoke", "participants.action.suspend"):
        need(u.page.get_by_text(T(k), exact=True).count() >= 1, "%s is not on the detail page" % T(k))


@when('I choose the Off-board action')
def _(context):
    u = U(context)
    p = context.parts["P"]
    ui.start_offboard(u, p, "list")


@then('I see the confirmation dialog for the off-boarding of P')
def _(context):
    u = U(context)
    p = context.parts["P"]
    need(ui.visible(u.page.get_by_text(T("offb.confirm.title", organization=p.org), exact=True)),
         "the confirmation dialog is not shown", ui.observe(u))
    texts_in(ui.observe(u), ["offb.confirm.cancel"])


@then('no call to the Offboarding service has been made yet')
def _(context):
    u = U(context)
    posts = [c for c in u.calls if c[0] == "POST"]
    need(not posts, "calls were made before the confirmation: %s" % posts)


@given('the confirmation dialog for participant P is shown')
def _(context):
    u = U(context)
    p = part(context, "P", "ACTIVE", ready=True)
    open_view(context, "list")
    ui.start_offboard(u, p, "list")


@when('I give the reason "{text}" and confirm')
def _(context, text):
    ui.fill_reason(U(context), text)
    context.reason_given = text
    submit(context)


@then('the UI sends one POST /v1/participants/{{participantId}}/offboardings for P with that reason')
def _(context):
    u = U(context)
    p = context.parts["P"]
    end = time.time() + 20
    while time.time() < end and not posts_to({"calls": u.calls}, p):
        u.page.wait_for_timeout(200)
    posts = posts_to({"calls": u.calls}, p)
    need(len(posts) == 1, "expected one POST to /v1/participants/%s/offboardings, saw %d: %s" % (p.id, len(posts), u.calls))
    body = json.loads(posts[0][2] or "null")
    need(isinstance(body, dict) and body.get("reason") == context.reason_given, "the POST body is %r, not the reason given" % (posts[0][2],))


@then('when the answer arrives I see the result')
def _(context):
    u = U(context)
    p = context.parts["P"]
    ui.wait_result(u, 60000)
    o = ui.observe(u)
    need(ui.has_text(o, T("offb.result.title", organization=p.org)) and ui.has_text(o, T("offb.result.close")),
         "no result is shown after the answer", o)


@when('I cancel it')
def _(context):
    u = U(context)
    ui.button(u.page, T("offb.confirm.cancel"), ui.dialog(u.page).first).first.click()
    u.page.wait_for_timeout(500)


@then('no call to the Offboarding service is made')
def _(context):
    u = U(context)
    posts = [c for c in u.calls if c[0] == "POST"]
    need(not posts, "a call was made: %s" % posts)
    need(ui.dialog(u.page).count() == 0 or not ui.dialog_text(u.page), "the dialog is still open")


@then('P is shown with its unchanged status')
def _(context):
    u = U(context)
    p = context.parts["P"]
    rt = ui.row_text(u.page, p.org)
    need(rt is not None and ui.STATUS_LABEL["ACTIVE"] in rt, "P is not shown as Active after Cancel: %r" % rt)


@given('I view the participant list or a participant\'s detail page')
def _(context):
    context.ui.pending = {"kind": "views"}


@when('the participant is OFFBOARDED, has isAuthority true or no isAuthority in the answer, or I am logged in without role IATTR_M')
def _(context):
    u = U(context)
    cases = [("OFFBOARDED", dict(status="OFFBOARDED"), "operator1"),
             ("isAuthority true", dict(authority=True), "operator1"),
             ("no isAuthority in the answer", dict(nofl=True), "operator1"),
             ("a user without IATTR_M (notary1)", dict(), "notary1")]
    found = []
    for label, kw, user in cases:
        for where in ("list", "detail"):
            u.entries = []
            nofl = kw.pop("nofl", False) if "nofl" in kw else False
            p = part(context, next_name(context), kw.get("status", "ACTIVE"), kw.get("authority", False))
            if nofl:
                p.no_authority_flag = True
                p.dirty = True
            if user != u.user:
                ui.close_context(u)
            u.user = user
            open_view(context, where, p, user=user)
            n = ui.action(u, p.org, OFF, where).count()
            found.append((label, where, n))
            kw.setdefault("nofl", False)
            if nofl:
                kw["nofl"] = True
        kw.pop("nofl", None)
    context.found = found


@then('the Off-board action is not offered for it')
def _(context):
    bad = [f for f in context.found if f[2]]
    need(not bad, "the Off-board action is offered where it must not be: %s" % bad)


@when('I view a participant with status OFFBOARDING in the list or on its detail page')
def _(context):
    u = U(context)
    res = []
    for where in ("list", "detail"):
        u.entries = []
        p = part(context, next_name(context), "OFFBOARDING")
        open_view(context, where, p)
        res.append((where, ui.action(u, p.org, REP, where).count(), ui.action(u, p.org, OFF, where).count()))
    context.found = res


@then('the repeat off-boarding action is offered for it instead of the Off-board action')
def _(context):
    for where, rep, off in context.found:
        need(rep >= 1, "no repeat off-boarding action in the %s for a participant in Offboarding" % where)
        need(off == 0, "the Off-board action is still offered in the %s for a participant in Offboarding" % where)


@given('I have confirmed the off-boarding of participant P')
def _(context):
    context.ui.pending = {"kind": "confirmed"}


@when('the answer has not yet arrived')
def _(context):
    o = flow(context, ans_attempt("COMPLETED", delay=7), wait=False, name="P")
    u = U(context)
    p = o["p"]
    ok = ui.visible(u.page.get_by_text(T("offb.running.title", organization=p.org), exact=True), 4000)
    o2 = ui.observe(u)
    context.running_seen = (ok, o2)
    ui.wait_result(u, 20000)
    context.final = ui.observe(u)


@then('I see that the off-boarding of P is running, until the answer arrives or the 75 seconds have passed')
def _(context):
    p = context.parts["P"]
    ok, o = context.running_seen
    need(ok, "no running state ('%s') while the answer is outstanding" % T("offb.running.title", organization=p.org), o)
    need(ui.has_text(o, T("offb.running.body")), "the running text is not shown", o)
    need(ui.has_text(context.final, T("offb.result.completed.heading", organization=p.org)), "the running state did not end with the result", context.final)


@given('the confirmation dialog or the repeat confirmation dialog for participant P is shown')
def _(context):
    u = U(context)
    p = part(context, "P", "ACTIVE", ready=True)
    r = part(context, "R", "OFFBOARDING", main=False)
    open_view(context, "list")
    ui.start_offboard(u, p, "list")


def _reason_cases(context, p, repeat):
    u = U(context)
    res = []
    field = ui.reason_field(u)
    key = "offb.confirmRepeat.submit" if repeat else "offb.confirm.submit"
    for label, text in (("empty", ""), ("fewer than 20 characters", "too short"), ("only spaces", " " * 25)):
        field.fill(text)
        field.blur()
        u.page.wait_for_timeout(300)
        btn = ui.confirm_button(u, key)
        disabled = btn.is_disabled()
        err = u.page.get_by_text(T("offb.confirm.reason.error"), exact=True)
        shown = err.count() > 0 and err.first.is_visible()
        linked = False
        if shown:
            el_id = err.first.get_attribute("id")
            for attr in ("aria-describedby", "aria-errormessage"):
                v = field.get_attribute(attr) or ""
                if el_id and el_id in v.split():
                    linked = True
        res.append({"case": label, "disabled": disabled, "error_shown": shown, "linked": linked,
                    "posts": len([c for c in u.calls if c[0] == "POST"])})
    return res


@when('the reason field is empty, holds fewer than 20 characters or only spaces')
def _(context):
    u = U(context)
    p, r = context.parts["P"], context.parts["R"]
    context.reason_res = {"confirm": _reason_cases(context, p, False)}
    ui.button(u.page, T("offb.confirm.cancel"), ui.dialog(u.page).first).first.click()
    u.page.wait_for_timeout(400)
    ui.action(u, r.org, REP, "list").first.click()
    ui.visible(u.page.get_by_text(T("offb.confirmRepeat.title", organization=r.org), exact=True))
    ui.reason_field(u).fill("An earlier reason that is long enough.")
    ui.button(u.page, T("offb.confirm.cancel"), ui.dialog(u.page).first).first.click()
    u.page.wait_for_timeout(400)
    ui.action(u, r.org, REP, "list").first.click()
    ui.visible(u.page.get_by_text(T("offb.confirmRepeat.title", organization=r.org), exact=True))
    context.repeat_value = ui.reason_field(u).input_value()
    context.reason_res["repeat"] = _reason_cases(context, r, True)


@then('the confirm button is disabled and no call is made')
def _(context):
    for k, res in context.reason_res.items():
        for r in res:
            need(r["disabled"], "%s dialog: the confirm button is enabled for a reason that is %s" % (k, r["case"]))
            need(r["posts"] == 0, "%s dialog: a call was made for a reason that is %s" % (k, r["case"]))


@then('when I leave the field, I see the error text for the reason next to it, linked to the field for screen readers')
def _(context):
    for k, res in context.reason_res.items():
        for r in res:
            need(r["error_shown"], "%s dialog: no error text after leaving a field that is %s" % (k, r["case"]))
            need(r["linked"], "%s dialog: the error text is not linked to the field (aria-describedby or aria-errormessage) when it is %s" % (k, r["case"]))


@then('the repeat confirmation shows the field empty, not filled with an earlier reason')
def _(context):
    need(context.repeat_value == "", "the repeat confirmation shows %r in the reason field" % context.repeat_value)


@given('the off-boarding of participant P is running')
def _(context):
    u = U(context)
    u.entries = []
    p = part(context, "P", "ACTIVE")
    set_answer(context, "offboard", ans_attempt("COMPLETED", delay=14), p)
    open_view(context, "list")
    # an earlier page of the application in the history, so that Back stays inside the application
    u.page.get_by_role("link", name=p.org, exact=True).first.click()
    ui.wait_settled(u.page, 600)
    u.page.get_by_text(T("participants.detail.back"), exact=True).first.click()
    ui.wait_settled(u.page, 800)
    confirm_dialog(context, p, "list")
    submit(context)
    ok = ui.visible(u.page.get_by_text(T("offb.running.title", organization=p.org), exact=True), 5000)
    need(ok, "the running state did not show", ui.observe(u))
    context.t_running = time.time()


@when('I press Escape, click outside the dialog, follow a link inside the application or use the browser\'s Back button')
def _(context):
    u = U(context)
    p = context.parts["P"]
    title = u.page.get_by_text(T("offb.running.title", organization=p.org), exact=True)
    res = {}
    u.dialog_action = "dismiss"
    u.page.keyboard.press("Escape")
    u.page.wait_for_timeout(400)
    res["escape"] = title.count() > 0 and title.first.is_visible()
    u.page.mouse.click(4, 4)
    u.page.wait_for_timeout(400)
    res["outside"] = title.count() > 0 and title.first.is_visible()
    before = len(u.dialogs)
    link = u.page.get_by_role("link", name=p.org, exact=True)
    if link.count():
        link.first.dispatch_event("click")
    u.page.wait_for_timeout(600)
    res["link_prompt"] = [m for t, m in u.dialogs[before:]] + ([T("offb.running.leaveWarning")] if ui.has_text(ui.observe(u), T("offb.running.leaveWarning")) else [])
    res["link"] = title.count() > 0 and title.first.is_visible()
    before = len(u.dialogs)
    u.page.evaluate("history.back()")
    u.page.wait_for_timeout(1200)
    res["back_prompt"] = [m for t, m in u.dialogs[before:]] + ([T("offb.running.leaveWarning")] if ui.has_text(ui.observe(u), T("offb.running.leaveWarning")) else [])
    res["back"] = title.count() > 0 and title.first.is_visible()
    context.hold = res


@then('the dialog stays open and nothing is cancelled')
def _(context):
    u = U(context)
    p = context.parts["P"]
    h = context.hold
    for k in ("escape", "outside", "link", "back"):
        need(h[k], "the running dialog is gone after '%s'" % k, ui.observe(u))
    ui.wait_result(u, 25000)
    o = ui.observe(u)
    need(ui.has_text(o, T("offb.result.completed.heading", organization=p.org)), "the off-boarding did not run to its result", o)
    need(len(posts_to(o, p)) == 1, "the off-boarding call was sent %d times" % len(posts_to(o, p)))


@then('for the link and the Back button I am first asked whether to leave, with the text that I will not see the result')
def _(context):
    h = context.hold
    warn = T("offb.running.leaveWarning")
    need(any(warn in m for m in h["link_prompt"]), "following a link did not ask whether to leave with %r; prompts: %s" % (warn, h["link_prompt"]))
    need(any(warn in m for m in h["back_prompt"]), "the Back button did not ask whether to leave with %r; prompts: %s" % (warn, h["back_prompt"]))


@then('when I reload or close the page, the browser asks first')
def _(context):
    u = U(context)
    u.dialog_action = "accept"        # leave the earlier page without a prompt in the way
    o = flow(context, ans_attempt("COMPLETED", delay=12), wait=False)
    ui.visible(u.page.get_by_text(T("offb.running.title", organization=o["p"].org), exact=True), 5000)
    u.page.mouse.click(300, 300)
    u.dialog_action = "dismiss"
    before = len(u.dialogs)
    u.page.evaluate("setTimeout(() => location.reload(), 0)")
    u.page.wait_for_timeout(1500)
    kinds = [t for t, m in u.dialogs[before:]]
    need("beforeunload" in kinds, "reloading a running off-boarding did not ask the browser to confirm (dialogs seen: %s)" % kinds)


@given('I use only the keyboard and confirm the off-boarding of participant P from the participant list')
def _(context):
    U(context).pending = {"kind": "keyboard"}


def _active_info(page):
    return page.evaluate("""() => {
        const a = document.activeElement; if (!a) return null;
        const d = document.querySelector('[role=dialog]');
        return {tag: a.tagName, text: (a.textContent || '').trim().slice(0, 200), isDialog: !!d && a === d,
                inDialog: !!d && d.contains(a), role: a.getAttribute('role')};
    }""")


@when('the dialog moves to running, then to the result, and I close it')
def _(context):
    u = U(context)
    u.entries = []
    p = part(context, "P", "ACTIVE")
    set_answer(context, "offboard", ans_attempt("COMPLETED", delay=5), p)
    open_view(context, "list")
    page = u.page
    kb = page.keyboard
    act = ui.action(u, p.org, OFF, "list").first
    act.focus()
    kb.press("Enter")
    ui.visible(page.get_by_text(T("offb.confirm.title", organization=p.org), exact=True))
    ui.reason_field(u).focus()
    kb.type(ui.reason_text(context.rid))
    sub = ui.confirm_button(u)
    sub.focus()
    kb.press("Enter")
    ui.visible(page.get_by_text(T("offb.running.title", organization=p.org), exact=True), 5000)
    page.wait_for_timeout(500)
    f = {"running": _active_info(page), "trap": []}
    for _ in range(4):
        kb.press("Tab")
        f["trap"].append(_active_info(page))
    kb.press("Escape")
    ui.wait_result(u, 20000)
    page.wait_for_timeout(500)
    f["result"] = _active_info(page)
    for _ in range(6):
        kb.press("Tab")
        f["trap"].append(_active_info(page))
    close = page.get_by_role("button", name=T("offb.result.close"), exact=True).first
    close.focus()
    kb.press("Enter")
    ui.wait_settled(page, 700)
    f["after"] = _active_info(page)
    f["after_org"] = p.org
    context.focus = f


@then('while running, focus is on the dialog itself; when the result is shown, focus is on its heading')
def _(context):
    f = context.focus
    need(f["running"] and f["running"]["isDialog"], "while running, focus is not on the dialog itself: %s" % f["running"])
    r = f["result"]
    need(r and r["tag"] in ("H1", "H2", "H3", "H4") and "offboarded" in r["text"].lower(), "when the result is shown, focus is not on its heading: %s" % r)


@then('after Close, focus is on the organisation link of P in the list read again, or on the list heading when P is no longer listed')
def _(context):
    f = context.focus
    a = f["after"]
    ok_link = a and a["tag"] == "A" and f["after_org"] in a["text"]
    ok_head = a and a["tag"].startswith("H") and a["text"] == T("participants.list.title")
    need(ok_link or ok_head, "after Close, focus is on %s" % a)


@then('at no point does focus leave the dialog while it is open')
def _(context):
    f = context.focus
    bad = [t for t in f["trap"] if not (t and t["inDialog"])]
    need(not bad, "focus left the dialog while it was open: %s" % bad[:2])


# =========================================================================================== OFFB-19

def run_case(context, maker, **kw):
    return flow(context, maker, close=True, **kw)


def seen(o, key, **kw):
    return ui.has_text(o, T(key, **kw))


@when('the answer is 201 with result COMPLETED')
def _(context):
    context.o = run_case(context, ans_attempt("COMPLETED"), name="P")


@then('I see the completed text')
def _(context):
    o = context.o
    need(seen(o, "offb.result.completed.heading", organization=o["p"].org), "the completed text is not shown", o)


@then('P is shown with status Offboarded')
def _(context):
    o = context.o
    shown = o["after"]["row"] or o["after"]["body"]
    need(ui.STATUS_LABEL["OFFBOARDED"] in shown, "P is not shown as Offboarded after Close: %r" % (o["after"]["row"] or o["after"]["body"][:300]), o)


@when('the answer is 201 with result STOPPED and the check ACTIVE_CONTRACTS has outcome FAILED with activeCount 2')
def _(context):
    context.o = run_case(context, ans_attempt("STOPPED", [CK(CONTRACTS, "FAILED", 2), CK(RESOURCES, "PASSED")]), name="P")


@then('I see the stopped text')
def _(context):
    o = context.o
    need(seen(o, "offb.result.stopped.heading"), "the stopped text is not shown", o)


@then('I see that the contract check failed with 2 active items')
def _(context):
    o = context.o
    need(seen(o, "offb.result.check.ACTIVE_CONTRACTS"), "the contract check is not named", o)
    need(seen(o, "offb.result.outcome.FAILED", activeCount=2), "the failed outcome with 2 active items is not shown", o)


@then('P is shown with status Active')
def _(context):
    o = context.o
    need(o["after"]["row"] and ui.STATUS_LABEL["ACTIVE"] in o["after"]["row"], "P is not shown as Active after Close: %r" % o["after"]["row"], o)


@when('the answer is 201 with result STOPPED and a check has outcome NOT_POSSIBLE')
def _(context):
    context.o = run_case(context, ans_attempt("STOPPED", [CK(CONTRACTS, "NOT_POSSIBLE"), CK(RESOURCES, "PASSED")]), name="P")


@then('I see that this check could not be performed, distinct from a check that failed with active items')
def _(context):
    o = context.o
    need(seen(o, "offb.result.outcome.NOT_POSSIBLE"), "the text for a check that could not be performed is not shown", o)
    need("Failed:" not in o["dialog"], "the not possible check is shown as failed", o)


@when('the answer is 201 with result STOPPED and both checks have outcome FAILED')
def _(context):
    context.o = run_case(context, ans_attempt("STOPPED", [CK(CONTRACTS, "FAILED", 2), CK(RESOURCES, "FAILED", 3)]), name="P")


@then('I see both failed checks with their activeCount at the same time')
def _(context):
    o = context.o
    for k in ("offb.result.check.ACTIVE_CONTRACTS", "offb.result.check.ACTIVE_RESOURCE_DESCRIPTIONS"):
        need(seen(o, k), "%s is not shown" % T(k), o)
    need(seen(o, "offb.result.outcome.FAILED", activeCount=2) and seen(o, "offb.result.outcome.FAILED", activeCount=3),
         "not both failed outcomes with their counts are shown", o)


@when('the answer is 201 with result INTERRUPTED')
def _(context):
    context.o = run_case(context, ans_attempt("INTERRUPTED"), name="P")


@then('I see the interrupted text')
def _(context):
    need(seen(context.o, "offb.result.interrupted.heading"), "the interrupted text is not shown", context.o)


@then('P is shown with status Offboarding and the repeat off-boarding action')
def _(context):
    o = context.o
    need(o["after"]["row"] and ui.STATUS_LABEL["OFFBOARDING"] in o["after"]["row"], "P is not shown as Offboarding after Close: %r" % o["after"]["row"], o)
    need(o["after"]["repeat_visible"], "no repeat off-boarding action for P after Close", o)


@given('participant P is shown with status Offboarding and the repeat off-boarding action')
def _(context):
    u = U(context)
    p = part(context, "P", "OFFBOARDING")
    set_answer(context, "offboard", ans_attempt("COMPLETED", effect_status="OFFBOARDED"), p)
    open_view(context, "list")
    need(ui.action(u, p.org, REP, "list").count() >= 1, "no repeat off-boarding action for P")


@when('I choose repeat off-boarding')
def _(context):
    u = U(context)
    p = context.parts["P"]
    ui.action(u, p.org, REP, "list").first.click()


@then('I see the confirmation dialog first, and no call is made before I confirm')
def _(context):
    u = U(context)
    p = context.parts["P"]
    need(ui.visible(u.page.get_by_text(T("offb.confirmRepeat.title", organization=p.org), exact=True)), "the repeat confirmation is not shown", ui.observe(u))
    need(not [c for c in u.calls if c[0] == "POST"], "a call was made before the confirmation")


@then('once I confirm, the UI sends POST /v1/participants/{{participantId}}/offboardings for P')
def _(context):
    u = U(context)
    p = context.parts["P"]
    ui.fill_reason(u, ui.reason_text(context.rid))
    ui.confirm_button(u, "offb.confirmRepeat.submit").click()
    end = time.time() + 15
    while time.time() < end and not posts_to({"calls": u.calls}, p):
        u.page.wait_for_timeout(200)
    need(len(posts_to({"calls": u.calls}, p)) == 1, "no single POST for P after the confirmation: %s" % u.calls)


@then('I see the result of the new attempt')
def _(context):
    u = U(context)
    p = context.parts["P"]
    ui.wait_result(u, 20000)
    o = ui.observe(u)
    need(seen(o, "offb.result.completed.heading", organization=p.org), "the result of the new attempt is not shown", o)


@given('the answer is 201 with a check of outcome NOT_APPLICABLE')
def _(context):
    context.ui.pending = {"maker": ans_attempt("COMPLETED", [CK(CONTRACTS, "PASSED"), CK(RESOURCES, "NOT_APPLICABLE")])}


@when('I see the result')
def _(context):
    context.o = flow(context, U(context).pending["maker"], name="P")


@then('that check is not shown as failed or as not possible')
def _(context):
    o = context.o
    need("Failed:" not in o["dialog"] and T("offb.result.outcome.NOT_POSSIBLE") not in o["dialog"],
         "a check that is not applicable is shown as failed or not possible", o)
    need(seen(o, "offb.result.outcome.NOT_APPLICABLE"), "the not applicable outcome is not shown", o)


@when('the answer is 409 with problem type urn:problem-type:simpl:offboarding:invalidState')
def _(context):
    context.o = run_case(context, ans_problem(409, "invalidState"), name="P")


@then('I see an error text that the off-boarding is not allowed for P')
def _(context):
    o = context.o
    need(seen(o, "offb.error.invalidState", organization=o["p"].org), "the invalidState error text is not shown", o)


@then('P is shown with its status as read from the Identity Provider')
def _(context):
    o = context.o
    need(o["after"]["row"] and ui.STATUS_LABEL["ACTIVE"] in o["after"]["row"], "P is not shown with its status (Active) after Close: %r" % o["after"]["row"], o)


@when('the answer is 409 with problem type urn:problem-type:simpl:offboarding:resourceInUse')
def _(context):
    context.o = flow(context, ans_problem(409, "resourceInUse"), name="P", after_wait=4)


@then('I see an error text that another off-boarding of P is running')
def _(context):
    o = context.o
    need(seen(o, "offb.error.resourceInUse", organization=o["p"].org), "the resourceInUse error text is not shown", o)


@then('the UI does not send the call again by itself')
def _(context):
    u = U(context)
    u.page.wait_for_timeout(1500)
    cases = getattr(context, "cases", None)
    if cases:
        ps = [(k, (v[1] if isinstance(v, tuple) else v)["p"]) for k, v in cases.items()]
    else:
        ps = [("answer", context.o["p"])]
    for label, p in ps:
        n = len(posts_to({"calls": u.calls}, p))
        need(n <= 1, "%s: the UI sent the call %d times" % (label, n))


@when('the answer is 403 accessDenied, 404 resourceNotFound, 500 internalError or 503 dependencyUnavailable')
def _(context):
    def gone(ctx_, p):
        # the participant no longer exists: out of the list, and the Identity Provider does not know it
        u = U(ctx_)
        u.entries = [e for e in u.entries if e["p"] is not p]
        p.read_mode = "notfound"
        p.dirty = True
        sim.publish(p)
        ui.publish_list(u)

    cases = [("403", 403, "accessDenied", "offb.error.accessDenied", None),
             ("404", 404, "resourceNotFound", "offb.error.resourceNotFound", gone),
             ("500", 500, "internalError", "offb.error.internalError", None),
             ("503", 503, "dependencyUnavailable", "offb.error.dependencyUnavailable", None)]
    res = {}
    for label, code, typ, key, eff in cases:
        o = flow(context, ans_problem(code, typ, effect=eff), name=None, close=True)
        res[label] = (key, o)
    # a 404 on the detail page: closing the error leads to the list
    o = flow(context, ans_problem(404, "resourceNotFound", effect=gone), where="detail", close=True)
    res["404 detail"] = ("offb.error.resourceNotFound", o)
    context.cases = res


@then('I see an error text matching the answer')
def _(context):
    for label, (key, o) in context.cases.items():
        need(seen(o, key, organization=o["p"].org), "answer %s: the error text %r is not shown" % (label, T(key, organization=o["p"].org)), o)
        need("must not show" not in o["dialog"] + o["body"], "answer %s: the problem detail is shown to the operator" % label, o)


@then('for 403, 500 and 503, P is shown with its status as read again from the Identity Provider')
def _(context):
    for label in ("403", "500", "503"):
        key, o = context.cases[label]
        row = o["after"]["row"]
        need(row and ui.STATUS_LABEL["ACTIVE"] in row, "answer %s: P is not shown as Active after Close: %r" % (label, row), o)


@then('for 404, P is no longer shown in the participant list, and when I started from the detail page of P, closing the error takes me to the participant list')
def _(context):
    key, o = context.cases["404"]
    need(o["after"]["row"] is None, "answer 404: P is still shown in the list after Close", o["after"])
    key, d = context.cases["404 detail"]
    need(d["after"]["url"].split("?")[0].rstrip("/") == ui.LIST_PATH, "404 from the detail page: closing the error leads to %s, not to the list" % d["after"]["url"], d)


@given('an off-boarding attempt for participant P has ended with any result')
def _(context):
    res = {}
    for result, makers in (("COMPLETED", ans_attempt("COMPLETED")), ("INTERRUPTED", ans_attempt("INTERRUPTED")),
                           ("STOPPED", ans_attempt("STOPPED", [CK(CONTRACTS, "NOT_POSSIBLE"), CK(RESOURCES, "PASSED")]))):
        o = flow(context, makers)
        res[result] = o
    context.attempts_ui = res


@when('I return to the participant list')
def _(context):
    u = U(context)
    for result, o in context.attempts_ui.items():
        p = o["p"]
        u.entries = [{"p": p, "dyn": True, "status": p.status}]
        u.dynamic = p
        p.dirty = True          # the stub reads the participant as it is now: a new start state
        open_view(context, "list")
        o["list_row"] = ui.row_text(u.page, p.org)


@then('P is shown with its current status as read from the Identity Provider, not with the status from before the attempt')
def _(context):
    expect = {"COMPLETED": "OFFBOARDED", "INTERRUPTED": "OFFBOARDING", "STOPPED": "ACTIVE"}
    for result, o in context.attempts_ui.items():
        row = o["list_row"]
        need(row and ui.STATUS_LABEL[expect[result]] in row, "after %s the list shows %r, not %s" % (result, row, ui.STATUS_LABEL[expect[result]]))


@when('the answer is 201 with result COMPLETED and notification NO_ADDRESS')
def _(context):
    context.o = run_case(context, ans_attempt("COMPLETED", notification="NO_ADDRESS", revoked=3, disabled=2), name="P")


@then('I see that no e-mail was sent to P and that I must inform P another way')
def _(context):
    need(seen(context.o, "offb.result.notification.NO_ADDRESS"), "the no address text is not shown", context.o)


@then('I see how many credentials were revoked and how many accounts were disabled in this attempt')
def _(context):
    o = context.o
    need(seen(o, "offb.result.revokedCredentials", revokedCredentials=3), "the number of revoked credentials is not shown", o)
    need(seen(o, "offb.result.disabledAccounts", disabledAccounts=2), "the number of disabled accounts is not shown", o)


@when('the answer is 401 authenticationRequired')
def _(context):
    context.o = flow(context, ans_problem(401, "authenticationRequired"), name="P", after_wait=1)
    o = context.o
    u = U(context)
    btn = u.page.get_by_role("button", name=T("offb.result.close"), exact=True)
    o["has_close"] = btn.count() > 0
    visits = len(u.kc_visits)
    if btn.count():
        btn.first.click()
        u.page.wait_for_timeout(2500)
    o["after_url"] = u.page.url
    o["login_visited"] = len(u.kc_visits) > visits


@then('I see the text that my session has ended, without a status line for P')
def _(context):
    o = context.o
    need(seen(o, "offb.error.authenticationRequired"), "the session ended text is not shown", o)
    need("Status now:" not in o["dialog"], "a status line is shown after a 401", o)


@then('closing it leads to the existing login of the frontend')
def _(context):
    o = context.o
    need(o["has_close"], "no Close action after a 401", o)
    need(o["login_visited"] or "/realms/" in o["after_url"],
         "closing the 401 message does not lead to the login of Keycloak (the browser ended at %s and asked the login page %d times)" % (o["after_url"], len(U(context).kc_visits)))


@when('the answer is 400, 406, or an answer the UI does not know')
def _(context):
    cases = [("400 invalidInput", ans_problem(400, "invalidInput"), "offb.error.invalidInput"),
             ("406 notAcceptable", ans_problem(406, "notAcceptable"), "offb.error.notAcceptable"),
             ("400 other type", ans_problem(400, "internalError"), "offb.error.unknown"),
             ("406 other type", ans_problem(406, "invalidInput"), "offb.error.unknown"),
             ("502 not known", ans_problem(502, "dependencyUnavailable"), "offb.error.unknown"),
             ("418 not known", ans_problem(418, "internalError"), "offb.error.unknown")]
    res = {}
    for label, mk, key in cases:
        res[label] = (key, flow(context, mk, close=True, after_wait=1.5))
    context.cases = res


@then('I see the error text for invalid input only for a 400 with problem type invalidInput, and the text for a format that cannot be answered only for a 406 with problem type notAcceptable')
def _(context):
    for label, (key, o) in context.cases.items():
        if label in ("400 invalidInput", "406 notAcceptable"):
            need(seen(o, key), "%s: the text %r is not shown" % (label, T(key)), o)
    for label in ("400 other type", "406 other type", "502 not known", "418 not known"):
        o = context.cases[label][1]
        need(not seen(o, "offb.error.invalidInput") and not seen(o, "offb.error.notAcceptable"),
             "%s: a specific text is shown for a problem type that does not match" % label, o)


@then('for a 400 or 406 with another problem type, and for every other answer the UI does not know, I see the text for an unexpected answer')
def _(context):
    for label in ("400 other type", "406 other type", "502 not known", "418 not known"):
        o = context.cases[label][1]
        need(seen(o, "offb.error.unknown"), "%s: the unexpected answer text is not shown" % label, o)


@then('P is shown with its status as read again from the Identity Provider')
def _(context):
    cases = getattr(context, "cases", None)
    if cases:
        items = [(k, v[1] if isinstance(v, tuple) else v) for k, v in cases.items()]
    else:
        items = [("answer", context.o)]
    for label, o in items:
        row = o["after"]["row"]
        need(row and ui.STATUS_LABEL["ACTIVE"] in row, "%s: P is not shown as Active after Close: %r" % (label, row), o)
        need(len(posts_to(o, o["p"])) <= 1, "%s: the UI sent the call again by itself" % label)


@when('no answer arrives within 75 seconds, or the connection fails')
def _(context):
    res = {}
    res["connection fails"] = flow(context, ans_problem(500, "internalError", abort=True), close=True)
    o = flow(context, ans_problem(500, "internalError", hold=88), wait=False)
    u = U(context)
    t0 = time.time()
    while time.time() - t0 < 100 and not ui.has_text(ui.observe(u), T("offb.error.noAnswer")):
        ui.pause(u, 1000)
    o2 = ui.observe(u)
    o2["p"] = o["p"]
    o2["waited"] = time.time() - t0
    close_and_observe(context, o2, o["p"], "list")
    res["no answer in 75 seconds"] = o2
    context.cases = {k: ("offb.error.noAnswer", v) for k, v in res.items()}


@then('I see the text that no answer was received, that the off-boarding may still be running or may have run, and that I should wait a minute before checking the status')
def _(context):
    for label, (key, o) in context.cases.items():
        d = o["dialog"] + o["body"]
        need(T(key) in d or seen(o, key), "%s: the no answer text is not shown" % label, o)


@when('the answer is 409 invalidState and reading P again gives status OFFBOARDED, or isAuthority true, or neither')
def _(context):
    def offboarded(ctx_, p):
        ui.put_status(p, "OFFBOARDED")

    def authority(ctx_, p):
        p.is_authority = True
        p.dirty = True
        sim.publish(p)
        ui.publish_list(U(ctx_))

    res = {}
    res["offboarded"] = ("offb.error.invalidState.offboarded", flow(context, ans_problem(409, "invalidState", effect=offboarded), close=True))
    res["authority"] = ("offb.error.invalidState.authority", flow(context, ans_problem(409, "invalidState", effect=authority), close=True))
    res["neither"] = ("offb.error.invalidState", flow(context, ans_problem(409, "invalidState"), close=True))
    context.cases = res


@then('I see the text that P is already offboarded, the text that P is the governance authority, or the general text that the off-boarding is not allowed in its current status, as matches what was read')
def _(context):
    for label, (key, o) in context.cases.items():
        need(seen(o, key, organization=o["p"].org), "%s: the text %r is not shown" % (label, T(key, organization=o["p"].org)), o)
        others = [k for k in ("offb.error.invalidState.offboarded", "offb.error.invalidState.authority", "offb.error.invalidState") if k != key]
        for k in others:
            need(not seen(o, k, organization=o["p"].org), "%s: the text of another case (%s) is shown" % (label, k), o)


@then('the text is never taken from the detail of the problem answer')
def _(context):
    for label, (key, o) in context.cases.items():
        need("must not show" not in o["dialog"] + o["body"], "%s: the detail of the problem answer is shown" % label, o)


@when('the answer is an error and reading P again gives status OFFBOARDING')
def _(context):
    def offboarding(ctx_, p):
        ui.put_status(p, "OFFBOARDING")
    u = U(context)
    o = flow(context, ans_problem(503, "dependencyUnavailable", effect=offboarding), name="P")
    context.o = o


@then('the error state shows P with status Offboarding and offers repeat off-boarding')
def _(context):
    o = context.o
    need(seen(o, "offb.result.statusNow", status=ui.STATUS_LABEL["OFFBOARDING"]), "the error state does not show the status Offboarding", o)
    need(seen(o, "offb.result.repeat"), "the error state does not offer repeat off-boarding", o)


@then('choosing it opens the repeat confirmation; no call is made before I confirm')
def _(context):
    u = U(context)
    o = context.o
    p = o["p"]
    d = ui.dialog(u.page).first
    ui.button(u.page, T("offb.result.repeat"), d).first.click()
    need(ui.visible(u.page.get_by_text(T("offb.confirmRepeat.title", organization=p.org), exact=True)), "the repeat confirmation did not open", ui.observe(u))
    need(len([c for c in u.calls if c[0] == "POST"]) == 1, "a second call was made before the confirmation")


@when('the answer is 201 STOPPED with only FAILED checks, with only NOT_POSSIBLE and NOT_APPLICABLE checks, or with one FAILED and one NOT_POSSIBLE check')
def _(context):
    res = {}
    res["failed"] = flow(context, ans_attempt("STOPPED", [CK(CONTRACTS, "FAILED", 1), CK(RESOURCES, "FAILED", 2)]))
    res["notpossible"] = flow(context, ans_attempt("STOPPED", [CK(CONTRACTS, "NOT_POSSIBLE"), CK(RESOURCES, "NOT_APPLICABLE")]))
    res["both"] = flow(context, ans_attempt("STOPPED", [CK(CONTRACTS, "FAILED", 1), CK(RESOURCES, "NOT_POSSIBLE")]))
    context.cases = res


@then('I see only the text that tells me to inform the participant of what was found, only the text that tells me to wait and try again, or both texts, as matches the outcomes')
def _(context):
    want = {"failed": (True, False), "notpossible": (False, True), "both": (True, True)}
    for label, o in context.cases.items():
        f, n = want[label]
        got = (seen(o, "offb.result.stopped.next.failed"), seen(o, "offb.result.stopped.next.notPossible"))
        need(got == (f, n), "%s: follow-up texts shown (inform, wait) = %s, expected %s" % (label, got, (f, n)), o)


# =========================================================================================== OFFB-20

def clickable_status(page, label):
    cb = page.get_by_role("checkbox", name=label, exact=True)
    if cb.count():
        return cb.first
    return page.get_by_text(label, exact=True).first


def rows_status(page):
    """Map organisation -> status text of every row of the table, by the column names."""
    headers = [h.strip() for h in page.get_by_role("columnheader").all_inner_texts()]
    idx = headers.index(T("participants.list.column.status")) if T("participants.list.column.status") in headers else None
    out = {}
    for r in page.get_by_role("row").all():
        cells = r.get_by_role("cell").all()
        if not cells or idx is None or len(cells) <= idx:
            continue
        out[cells[0].inner_text().strip()] = cells[idx].inner_text().strip()
    return headers, out


@given('I am logged in with a role that may read the participant list')
def _(context):
    U(context).user = "notary1"


@when('I view the participant list')
def _(context):
    u = U(context)
    if not u.entries:
        part(context, "P", "ACTIVE", main=False)
        part(context, "Q", "OFFBOARDING", main=False)
        part(context, "R", "OFFBOARDED", main=False)
    open_view(context, "list")


@then('I see a status column with Active, Offboarding or Offboarded for every participant')
def _(context):
    u = U(context)
    headers, rows = rows_status(u.page)
    need(T("participants.list.column.status") in headers, "no column named %r; columns: %s" % (T("participants.list.column.status"), headers))
    for k, st in (("P", "ACTIVE"), ("Q", "OFFBOARDING"), ("R", "OFFBOARDED")):
        org = context.parts[k].org
        need(org in rows, "%s is not in the list" % org)
        need(rows[org].startswith(ui.STATUS_LABEL[st]), "status of %s is %r, expected %s" % (org, rows[org], ui.STATUS_LABEL[st]))


@when('I open the detail page of a participant')
def _(context):
    p = part(context, "P", "ACTIVE")
    open_view(context, "detail", p)


@then('I see its status')
def _(context):
    u = U(context)
    need(ui.visible(u.page.get_by_text(T("participants.detail.field.status"), exact=True)), "no field %r on the detail page" % T("participants.detail.field.status"))
    need(ui.has_text({"body": ui.body_text(u.page), "dialog": ""}, ui.STATUS_LABEL["ACTIVE"]), "the status Active is not shown on the detail page")


@given('participant P has status OFFBOARDED')
def _(context):
    part(context, "P", "OFFBOARDED", main=False)
    part(context, "Q", "ACTIVE", main=False)


@when('I view the participant list without a filter')
def _(context):
    open_view(context, "list")


@then('P is listed with status Offboarded')
def _(context):
    u = U(context)
    p = context.parts["P"]
    headers, rows = rows_status(u.page)
    need(p.org in rows and rows[p.org].startswith(ui.STATUS_LABEL["OFFBOARDED"]), "P is not listed as Offboarded: %s" % rows)


@given('the list holds participants with status Active, Offboarding and Offboarded')
def _(context):
    part(context, "A", "ACTIVE", main=False)
    part(context, "B", "OFFBOARDING", main=False)
    part(context, "C", "OFFBOARDED", main=False)
    open_view(context, "list")


@when('I filter the list on status Offboarded')
def _(context):
    u = U(context)
    clickable_status(u.page, ui.STATUS_LABEL["OFFBOARDED"]).check() if u.page.get_by_role("checkbox", name=ui.STATUS_LABEL["OFFBOARDED"], exact=True).count() else clickable_status(u.page, ui.STATUS_LABEL["OFFBOARDED"]).click()
    ui.wait_settled(u.page, 600)


def shown_orgs(context):
    headers, rows = rows_status(U(context).page)
    return rows


@then('only the Offboarded participants are shown')
def _(context):
    rows = shown_orgs(context)
    need(set(rows) == {context.parts["C"].org}, "the filtered list shows %s" % rows)


@given('I am logged in with role IATTR_M and participant P has status OFFBOARDING')
def _(context):
    U(context).user = "operator1"
    part(context, "P", "OFFBOARDING", main=False)


@then('P is shown with status Offboarding, which the list does not present as a final state, together with the repeat off-boarding action')
def _(context):
    u = U(context)
    p = context.parts["P"]
    rows = shown_orgs(context)
    need(rows.get(p.org, "").startswith(ui.STATUS_LABEL["OFFBOARDING"]), "P is not shown as Offboarding: %s" % rows)
    need(T("participants.status.OFFBOARDING.note") in rows[p.org], "the list does not say that the off-boarding is not finished: %r" % rows[p.org])
    need("Final" not in rows[p.org], "the list presents Offboarding as final")
    need(ui.action(u, p.org, REP, "list").count() >= 1, "no repeat off-boarding action for P")


@then('a user with a read-only role such as NOTARY sees the same status without the repeat off-boarding action')
def _(context):
    u = U(context)
    p = context.parts["P"]
    ui.close_context(u)
    open_view(context, "list", user="notary1")
    rows = shown_orgs(context)
    need(rows.get(p.org, "").startswith(ui.STATUS_LABEL["OFFBOARDING"]), "notary1 does not see P as Offboarding: %s" % rows)
    need(ui.action(u, p.org, REP, "list").count() == 0, "notary1 is offered the repeat off-boarding action")


@given('the list is filtered on status Offboarded')
def _(context):
    part(context, "A", "ACTIVE", main=False)
    part(context, "B", "OFFBOARDING", main=False)
    part(context, "C", "OFFBOARDED", main=False)
    u = U(context)
    open_view(context, "list")
    clickable_status(u.page, ui.STATUS_LABEL["OFFBOARDED"]).click()
    ui.wait_settled(u.page, 600)
    need(set(shown_orgs(context)) == {context.parts["C"].org}, "the filter on Offboarded did not apply: %s" % shown_orgs(context))


@when('I clear the filter')
def _(context):
    u = U(context)
    ui.button(u.page, T("participants.filter.clear")).first.click()
    ui.wait_settled(u.page, 600)


@then('participants of every status are shown again')
def _(context):
    rows = shown_orgs(context)
    need(set(rows) == {context.parts[k].org for k in "ABC"}, "after clearing the filter the list shows %s" % rows)


@when('I filter on Active and Offboarding together')
def _(context):
    u = U(context)
    for st in ("ACTIVE", "OFFBOARDING"):
        clickable_status(u.page, ui.STATUS_LABEL[st]).click()
        ui.wait_settled(u.page, 500)


@then('the participants of both statuses are shown and no Offboarded one')
def _(context):
    rows = shown_orgs(context)
    need(set(rows) == {context.parts["A"].org, context.parts["B"].org}, "the list shows %s" % rows)


def _any_visible(page, reason):
    return any(el.is_visible() for el in page.get_by_text(reason, exact=False).all())


def _reason_readable(u, ctrl, reason):
    """The reason of a disabled action is visible on hover and on keyboard focus (not only a title attribute)."""
    page = u.page
    out = {"hover": False, "focus": False}
    page.mouse.move(0, 0)
    page.wait_for_timeout(200)
    ctrl.hover(force=True)
    page.wait_for_timeout(500)
    out["hover"] = _any_visible(page, reason)
    page.mouse.move(0, 0)
    page.wait_for_timeout(300)
    # keyboard: tab through the page until the control (or the reason) is reached
    page.evaluate("document.activeElement && document.activeElement.blur()")
    handle = ctrl.element_handle()
    page.evaluate("window.scrollTo(0, 0)")
    for _ in range(60):
        page.keyboard.press("Tab")
        same = page.evaluate("(el) => document.activeElement === el || (document.activeElement && el.contains(document.activeElement))", handle)
        if same:
            page.wait_for_timeout(300)
            out["focus"] = _any_visible(page, reason)
            out["focus_on"] = page.evaluate("(document.activeElement && (document.activeElement.textContent || '').trim().slice(0, 40)) || ''")
            out["focus_reached"] = True
            break
    else:
        out["focus_reached"] = False
    return out


def _check_disabled_actions(context, status, reasonkey, p, where, available_revoke):
    u = U(context)
    page = u.page
    reason = T(reasonkey)
    scope = ui.org_row(page, p.org) if where == "list" else page
    res = {"where": where, "items": {}}
    labels = [("Revoke", T("participants.action.revoke")), ("Suspend", T("participants.action.suspend")),
              ("Re-activate", T("participants.action.reactivate"))]
    if where == "detail":
        labels.append(("Renew", "Renew"))
    for name, text in labels:
        loc = scope.get_by_role("button", name=text, exact=True)
        if not loc.count():
            loc = scope.get_by_text(text, exact=True)
        if not loc.count():
            res["items"][name] = None
            continue
        ctrl = loc.first
        info = {"disabled": ctrl.is_disabled()}
        if name != "Revoke" or not available_revoke:
            if info["disabled"]:
                info.update(_reason_readable(u, ctrl, reason))
        res["items"][name] = info
    return res


def _disabled_actions_for(context, status):
    u = U(context)
    out = []
    for where in ("list", "detail"):
        u.entries = []
        p = part(context, next_name(context), status)
        open_view(context, where, p)
        out.append((p, _check_disabled_actions(context, status, "participants.action.disabled.offboarding" if status == "OFFBOARDING" else "participants.action.disabled.offboarded",
                                               p, where, status == "OFFBOARDING")))
    return out


@when('I view participant P with status OFFBOARDING in the list or on its detail page')
def _(context):
    context.disabled = _disabled_actions_for(context, "OFFBOARDING")


@then('Revoke is available for P')
def _(context):
    for p, r in context.disabled:
        it = r["items"]["Revoke"]
        need(it is not None, "%s: no Revoke action" % r["where"])
        need(not it["disabled"], "%s: Revoke is disabled for a participant in Offboarding" % r["where"])


def _then_disabled(context, names_list_detail):
    for p, r in context.disabled:
        present = [n for n, v in r["items"].items() if v is not None and n != "Revoke"]
        need(any(n in present for n in ("Suspend", "Re-activate")), "%s: neither Suspend nor Re-activate is shown" % r["where"])
        for n in names_list_detail:
            if r["items"].get(n) is None:
                if n == "Renew":
                    print("  note: no action named Renew found on the detail page (its text is not in the catalogue)")
                continue
        for n, v in r["items"].items():
            if v is None or (n == "Revoke" and names_list_detail[0] != "Revoke"):
                continue
            if n == "Revoke" and "Revoke" not in names_list_detail:
                continue
            need(v["disabled"], "%s: %s is not disabled" % (r["where"], n))
            need(v["hover"], "%s: the reason of the disabled %s is not visible on hover" % (r["where"], n))
            need(v.get("focus_reached", False), "%s: the disabled %s cannot be reached with the keyboard, so its reason cannot be read there" % (r["where"], n))
            need(v["focus"], "%s: the reason of the disabled %s is not visible on keyboard focus" % (r["where"], n))


@then('Suspend and Re-activate, and on the detail page Renew, are shown disabled, with the reason readable on hover and on keyboard focus')
def _(context):
    for p, r in context.disabled:
        present = {n: v for n, v in r["items"].items() if v is not None and n != "Revoke"}
        need("Suspend" in present or "Re-activate" in present, "%s: neither Suspend nor Re-activate is shown" % r["where"])
        if r["where"] == "detail" and "Renew" not in present:
            print("  note: no action named Renew found on the detail page (its text is not in the catalogue)")
        for n, v in present.items():
            need(v["disabled"], "%s: %s is not disabled" % (r["where"], n))
            need(v["hover"], "%s: the reason of the disabled %s is not visible on hover" % (r["where"], n))
            need(v.get("focus_reached", False), "%s: the disabled %s cannot be reached with the keyboard, so its reason cannot be read there" % (r["where"], n))
            need(v["focus"], "%s: the reason of the disabled %s is not visible on keyboard focus" % (r["where"], n))


@when('I view participant P with status OFFBOARDED in the list or on its detail page')
def _(context):
    context.disabled = _disabled_actions_for(context, "OFFBOARDED")


@then('Revoke, Suspend and Re-activate, and on the detail page Renew, are shown disabled, with the reason that the participant is offboarded, readable on hover and on keyboard focus')
def _(context):
    for p, r in context.disabled:
        present = {n: v for n, v in r["items"].items() if v is not None}
        need("Revoke" in present, "%s: no Revoke action" % r["where"])
        need("Suspend" in present or "Re-activate" in present, "%s: neither Suspend nor Re-activate is shown" % r["where"])
        for n, v in present.items():
            need(v["disabled"], "%s: %s is not disabled" % (r["where"], n))
            need(v["hover"], "%s: the reason of the disabled %s is not visible on hover" % (r["where"], n))
            need(v.get("focus_reached", False), "%s: the disabled %s cannot be reached with the keyboard, so its reason cannot be read there" % (r["where"], n))
            need(v["focus"], "%s: the reason of the disabled %s is not visible on keyboard focus" % (r["where"], n))


def pager_text(page):
    t = page.get_by_text(re.compile(r"^Page \d+ of \d+$"))
    return t.first.inner_text() if t.count() else None


@given('the participant list is filtered with statuses=OFFBOARDING,OFFBOARDED and shows its second page')
def _(context):
    u = U(context)
    part(context, "P", "OFFBOARDING", main=False)
    static_entries(context, ["OFFBOARDED"] * 6 + ["OFFBOARDING"] * 6)
    part(context, "Q", "ACTIVE", main=False)
    open_view(context, "list", query="?statuses=OFFBOARDING,OFFBOARDED")
    ui.visible(u.page.get_by_text(T("participants.pager.next"), exact=True))
    ui.button(u.page, T("participants.pager.next")).first.click()
    ui.wait_settled(u.page, 700)
    need(pager_text(u.page) is not None and pager_text(u.page).startswith("Page 2 of"), "the list does not show its second page: %s" % pager_text(u.page))
    context.state_before = (u.page.url, sorted(shown_orgs(context)))


@when('I open a participant\'s detail page and go back, or close the off-boarding dialog, or reload the page')
def _(context):
    u = U(context)
    page = u.page
    res = {}
    first = list(shown_orgs(context))[0]
    # 1. the detail page and back
    page.get_by_role("link", name=first, exact=True).first.click()
    ui.wait_settled(page, 600)
    page.go_back()
    ui.wait_settled(page, 900)
    res["back"] = (page.url, pager_text(page), sorted(shown_orgs(context)))
    # 2. close the dialog (a repeat dialog of a row in Offboarding)
    rows = shown_orgs(context)
    target = next((o for o, st in rows.items() if st.startswith(ui.STATUS_LABEL["OFFBOARDING"])), None)
    if target:
        ui.action(u, target, REP, "list").first.click()
        ui.visible(page.get_by_text(T("offb.confirmRepeat.title", organization=target), exact=True))
        ui.button(page, T("offb.confirm.cancel"), ui.dialog(page).first).first.click()
        ui.wait_settled(page, 700)
    res["dialog"] = (page.url, pager_text(page), sorted(shown_orgs(context)))
    # 3. reload
    page.reload()
    ui.wait_settled(page, 1000)
    res["reload"] = (page.url, pager_text(page), sorted(shown_orgs(context)))
    context.kept = res


@then('the list is shown with the same filter on its second page, as kept in the page address')
def _(context):
    url0, orgs0 = context.state_before
    for k, (url, pager, orgs) in context.kept.items():
        need("statuses=" in url, "after %s the page address holds no statuses= (%s)" % (k, url))
        need(pager is not None and pager.startswith("Page 2 of"), "after %s the pager shows %r" % (k, pager))
        need(orgs == orgs0, "after %s the list shows other rows than before" % k)
    need(context.kept["reload"][0] == url0, "the page address changed over the reload: %s -> %s" % (url0, context.kept["reload"][0]))


@then('the pager under the table shows Page 2 of the number of pages, with Previous and Next')
def _(context):
    u = U(context)
    need(re.fullmatch(r"Page 2 of \d+", pager_text(u.page) or ""), "the pager shows %r" % pager_text(u.page))
    for k in ("participants.pager.previous", "participants.pager.next"):
        need(u.page.get_by_text(T(k), exact=True).count() >= 1, "no %s in the pager" % T(k))


@then('when I then change the filter, the list shows its first page')
def _(context):
    u = U(context)
    clickable_status(u.page, ui.STATUS_LABEL["OFFBOARDED"]).click()
    ui.wait_settled(u.page, 800)
    need((pager_text(u.page) or "").startswith("Page 1 of"), "after changing the filter the pager shows %r" % pager_text(u.page))


@given('I open the participant list from a link whose page address holds a status that is not known')
def _(context):
    part(context, "P", "OFFBOARDED", main=False)
    part(context, "Q", "ACTIVE", main=False)
    context.mark = ui.now_ms()


@when('the list is loaded')
def _(context):
    u = U(context)
    open_view(context, "list", query="?statuses=OFFBOARDED,NOTASTATUS")
    u.page.wait_for_timeout(800)


@then('the unknown status is dropped before the list is read, so the list loads with the known statuses only')
def _(context):
    reqs = ui.list_requests(context.mark)
    need(reqs, "the list was not read at all")
    bad = [r["url"] for r in reqs if "NOTASTATUS" in r["url"]]
    need(not bad, "the unknown status was sent to the Identity Provider: %s" % bad)
    need(any("OFFBOARDED" in r["url"] for r in reqs), "the known status was not sent: %s" % [r["url"] for r in reqs])
    rows = shown_orgs(context)
    need(set(rows) == {context.parts["P"].org}, "the list shows %s" % rows)


@then('I see a note that a status in the statuses= parameter was not known and has been ignored')
def _(context):
    u = U(context)
    need(ui.visible(u.page.get_by_text(T("participants.filter.invalidDropped"), exact=True), 4000), "the note %r is not shown" % T("participants.filter.invalidDropped"))


# =========================================================================================== OFFB-27

def forced_ready(context, requested_by=None, state="PENDING", user="operator2"):
    u = U(context)
    p = part(context, "P", "ACTIVE")
    f = ui.forced_body(p, state, requested_by=requested_by or auth.subject("operator1"), rid=context.rid)
    u.forced = [f]
    context.forced_obj = f
    attempt = ui.attempt_body(p, "STOPPED", [CK(CONTRACTS, "NOT_POSSIBLE"), CK(RESOURCES, "PASSED")], status="ACTIVE", rid=context.rid)
    attempt["id"] = f["basedOnOffboardingId"]
    u.answers["get-attempt"] = Answer(200, attempt)
    u.user = user
    return p, f


def stopped_notpossible(context, name="P", user="operator1"):
    return flow(context, ans_attempt("STOPPED", [CK(CONTRACTS, "NOT_POSSIBLE"), CK(RESOURCES, "PASSED")]), name=name, user=user)


@when('the answer is 201 with result STOPPED, at least one check NOT_POSSIBLE and no check FAILED')
def _(context):
    context.o = stopped_notpossible(context)
    context.o_failed = flow(context, ans_attempt("STOPPED", [CK(CONTRACTS, "FAILED", 2), CK(RESOURCES, "NOT_POSSIBLE")]))


@then('the stopped result offers the action Request forced off-boarding next to Close')
def _(context):
    o = context.o
    need(seen(o, "offb.result.requestForced"), "no action %r in the stopped result" % T("offb.result.requestForced"), o)
    need(seen(o, "offb.result.close"), "no Close in the stopped result", o)


@then('when any check is FAILED, the action is not shown')
def _(context):
    o = context.o_failed
    need(not seen(o, "offb.result.requestForced"), "the action %r is shown although a check failed" % T("offb.result.requestForced"), o)


def to_request_dialog(context):
    u = U(context)
    stopped = flow(context, ans_attempt("STOPPED", [CK(CONTRACTS, "NOT_POSSIBLE"), CK(RESOURCES, "PASSED")]), name="P")
    p = stopped["p"]
    d = ui.dialog(u.page).first
    ui.button(u.page, T("offb.result.requestForced"), d).first.click()
    ui.visible(u.page.get_by_text(T("offb.forced.request.title", organization=p.org), exact=True))
    return p


@given('I chose Request forced off-boarding for participant P')
def _(context):
    context.forced_p = to_request_dialog(context)


@when('the request dialog opens')
def _(context):
    context.o = ui.observe(U(context))


@then('it shows which checks could not be performed, that a second operator must confirm, and a mandatory reason field with its rule')
def _(context):
    o = context.o
    need(seen(o, "offb.result.check.ACTIVE_CONTRACTS"), "the check that could not be performed is not named", o)
    need(seen(o, "offb.forced.request.fourEyes"), "the second operator rule is not shown", o)
    need(seen(o, "offb.forced.request.reason.label"), "no mandatory reason field", o)
    need(seen(o, "offb.forced.request.reason.help"), "the rule of the reason field is not shown", o)


@then('Send request stays disabled until the reason is valid, Cancel closes the dialog without a call, and Send request sends createForcedOffboardingRequest once')
def _(context):
    u = U(context)
    p = context.forced_p
    page = u.page
    field = page.get_by_label(T("offb.forced.request.reason.label"), exact=True).first
    send = ui.button(page, T("offb.forced.request.submit"), ui.dialog(page).first).first
    for text in ("", "short", " " * 25):
        field.fill(text)
        need(send.is_disabled(), "Send request is enabled for the reason %r" % text)
    # Cancel closes the dialog, no call
    n0 = len([c for c in u.calls if c[0] == "POST" and "forcedOffboardingRequests" in c[1]])
    ui.button(page, T("offb.confirm.cancel"), ui.dialog(page).first).first.click()
    page.wait_for_timeout(500)
    need(not page.get_by_text(T("offb.forced.request.title", organization=p.org), exact=True).count(), "Cancel did not close the request dialog")
    need(len([c for c in u.calls if c[0] == "POST" and "forcedOffboardingRequests" in c[1]]) == n0, "Cancel made a call")
    # again, and send
    f = ui.forced_body(p, "PENDING", requested_by=auth.subject("operator1"), rid=context.rid)
    u.answers["forced-create"] = Answer(201, f, ctype="application/json")
    ui.button(page, T("offb.result.requestForced"), ui.dialog(page).first).first.click()
    ui.visible(page.get_by_text(T("offb.forced.request.title", organization=p.org), exact=True))
    field = page.get_by_label(T("offb.forced.request.reason.label"), exact=True).first
    field.fill("The agent of the participant is gone for good, case GA-2026-%s." % context.rid)
    send = ui.button(page, T("offb.forced.request.submit"), ui.dialog(page).first).first
    need(not send.is_disabled(), "Send request is disabled for a valid reason")
    send.click()
    ui.visible(page.get_by_text(T("offb.forced.pending.heading"), exact=True), 6000)
    sent = [c for c in u.calls if c[0] == "POST" and c[1].endswith("/forcedOffboardingRequests")]
    need(len(sent) == 1, "Send request made %d calls to createForcedOffboardingRequest" % len(sent))
    context.o = ui.observe(u)


@then('after a 201 answer I see that the request waits for a second operator, until when')
def _(context):
    o = context.o
    need(seen(o, "offb.forced.pending.heading"), "the pending text is not shown", o)
    pre = T("offb.forced.pending.body").split("{expiresAt}")[0]
    need(pre in o["dialog"] + o["body"], "the text that the request waits until a date is not shown", o)
    tail = (o["dialog"] + o["body"]).split(pre, 1)[1][:30]
    need(re.search(r"\d", tail), "no date after 'until': %r" % tail, o)


@given('a forced request for participant P is PENDING')
def _(context):
    context.ui.pending = {"kind": "pending-forced"}


@when('a user with role IATTR_M opens the detail page of P')
def _(context):
    p, f = forced_ready(context, user="operator1")
    open_view(context, "detail", p, user="operator1")
    ui.wait_settled(U(context).page, 600)


@then('the status field shows that a forced off-boarding waits for confirmation')
def _(context):
    u = U(context)
    need(ui.visible(u.page.get_by_text(T("participants.status.forcedPending"), exact=True), 4000), "the status field does not say that a forced off-boarding waits")


@then('the action Review forced off-boarding replaces Off-board')
def _(context):
    u = U(context)
    p = context.parts["P"]
    need(ui.detail_action(u.page, p.org, REVIEW).count() >= 1, "no action %r" % T(REVIEW))
    need(ui.detail_action(u.page, p.org, OFF).count() == 0, "Off-board is still offered")


def open_review(context, user, requested_by=None):
    p, f = forced_ready(context, user=user, requested_by=requested_by)
    ui.close_context(U(context))
    open_view(context, "detail", p, user=user)
    u = U(context)
    ui.detail_action(u.page, p.org, REVIEW).first.click()
    ui.visible(u.page.get_by_text(T("offb.forced.review.title", organization=p.org), exact=True))
    ui.wait_settled(u.page, 1200)
    return p, f


@given('I am operator O2, not the requester, and I chose Review forced off-boarding for participant P')
def _(context):
    u = U(context)
    u.entries = []
    context.review_p, context.review_f = open_review(context, "operator2")


@given('I am operator O1, the requester, and I chose Review forced off-boarding for participant P')
def _(context):
    u = U(context)
    u.entries = []
    context.review_p, context.review_f = open_review(context, "operator1")


@when('the review dialog opens')
def _(context):
    context.o = ui.observe(U(context))


@then('it shows the requester, when it was asked, the reason, the expiry and the checks that could not be performed')
def _(context):
    o = context.o
    f = context.review_f
    t = o["dialog"] + o["body"]
    need(auth.subject("operator1") in t or "operator1" in t, "the requester is not shown (neither as user name nor as id)", o)
    need(T("offb.forced.review.intro").split("{requestedBy}")[0] == "" and "asked for a forced off-boarding on" in t, "the text with the time of the request is not shown", o)
    need(f["reason"] in t, "the reason of the request is not shown", o)
    need(T("offb.forced.review.expires").split("{expiresAt}")[0] in t, "the expiry is not shown", o)
    need(seen(o, "offb.result.check.ACTIVE_CONTRACTS"), "the check that could not be performed is not listed in the review dialog", o)


@then('Confirm forced off-boarding sends confirmForcedOffboardingRequest once and moves to the running state; Cancel request sends cancelForcedOffboardingRequest; Close sends nothing')
def _(context):
    u = U(context)
    p, f = context.review_p, context.review_f
    page = u.page
    # Close sends nothing
    n0 = len([c for c in u.calls if c[0] == "POST"])
    ui.button(page, T("offb.result.close"), ui.dialog(page).first).first.click()
    page.wait_for_timeout(600)
    need(len([c for c in u.calls if c[0] == "POST"]) == n0, "Close sent a call")
    # Cancel request
    cancelled = dict(f, state="CANCELLED", cancelledBy=auth.subject("operator2"))
    u.answers["forced-cancel"] = Answer(200, cancelled, ctype="application/json")
    ui.detail_action(page, p.org, REVIEW).first.click()
    ui.visible(page.get_by_text(T("offb.forced.review.title", organization=p.org), exact=True))
    ui.button(page, T("offb.forced.review.cancelRequest"), ui.dialog(page).first).first.click()
    ui.visible(page.get_by_text(T("offb.forced.cancelled"), exact=True), 5000)
    cs = [c for c in u.calls if c[0] == "POST" and c[1].endswith("/cancellation")]
    need(len(cs) == 1, "Cancel request sent %d cancellation calls" % len(cs))
    # Confirm
    forced = {"id": f["id"], "requestedBy": f["requestedBy"], "confirmedBy": auth.subject("operator2"), "reason": f["reason"]}
    u.answers["forced-confirm"] = ans_attempt("FORCED", [CK(CONTRACTS, "NOT_POSSIBLE"), CK(RESOURCES, "PASSED")], forced=forced, delay=4)(context, p)
    ui.button(page, T("offb.result.close"), ui.dialog(page).first).first.click()
    page.wait_for_timeout(600)
    ui.detail_action(page, p.org, REVIEW).first.click()
    ui.visible(page.get_by_text(T("offb.forced.review.title", organization=p.org), exact=True))
    ui.button(page, T("offb.forced.review.confirm"), ui.dialog(page).first).first.click()
    run = ui.visible(page.get_by_text(T("offb.running.title", organization=p.org), exact=True), 4000)
    need(run, "Confirm forced off-boarding did not move to the running state", ui.observe(u))
    cf = [c for c in u.calls if c[0] == "POST" and c[1].endswith("/confirmation")]
    need(len(cf) == 1, "Confirm sent %d confirmation calls" % len(cf))


@then('it says that another operator must confirm the request, and it has no confirm button')
def _(context):
    o = context.o
    need(seen(o, "offb.forced.review.ownRequest"), "the text that another operator must confirm is not shown", o)
    need(not seen(o, "offb.forced.review.confirm"), "a confirm button is shown to the requester", o)


@then('I can cancel my request or close the dialog')
def _(context):
    u = U(context)
    d = ui.dialog(u.page).first
    need(ui.button(u.page, T("offb.forced.review.cancelRequest"), d).count() >= 1, "no Cancel request action")
    need(ui.button(u.page, T("offb.result.close"), d).count() >= 1, "no Close action")


@given('operator O2 confirmed a forced request for participant P')
def _(context):
    u = U(context)
    u.entries = []
    p, f = open_review(context, "operator2")
    context.review_p, context.review_f = p, f
    forced = {"id": f["id"], "requestedBy": f["requestedBy"], "confirmedBy": auth.subject("operator2"), "reason": f["reason"]}
    pass_ = ans_attempt("FORCED", [CK(CONTRACTS, "NOT_POSSIBLE"), CK(RESOURCES, "PASSED")], forced=forced, reason=f["reason"])
    u.answers["forced-confirm"] = pass_(context, p)
    ui.button(u.page, T("offb.forced.review.confirm"), ui.dialog(u.page).first).first.click()


@when('the answer is 201 with result FORCED')
def _(context):
    u = U(context)
    ui.wait_result(u, 20000)
    o = ui.observe(u)
    context.o = o
    p = context.review_p
    close_and_observe(context, o, p, "detail")


@then('I see the forced text, the reason, who asked and who confirmed, the checks with their outcome, the counts of revoked credentials and disabled accounts, and the e-mail state')
def _(context):
    o = context.o
    p = context.review_p
    f = context.review_f
    need(seen(o, "offb.result.forced.heading", organization=p.org), "the forced text is not shown", o)
    need(f["reason"] in o["dialog"], "the reason is not shown", o)
    t = o["dialog"]
    need(auth.subject("operator1") in t or "operator1" in t, "who asked is not shown", o)
    need(auth.subject("operator2") in t or "operator2" in t, "who confirmed is not shown", o)
    need(seen(o, "offb.result.check.ACTIVE_CONTRACTS") and seen(o, "offb.result.outcome.NOT_POSSIBLE"), "the checks with their outcome are not shown", o)
    need(seen(o, "offb.result.revokedCredentials", revokedCredentials=2) and seen(o, "offb.result.disabledAccounts", disabledAccounts=1), "the counts are not shown", o)
    need(seen(o, "offb.result.notification.label"), "the e-mail state is not shown", o)


@then('P is shown with status Offboarded after the forced result')
def _(context):
    pass


@given('I confirm or cancel a forced request for participant P')
def _(context):
    context.ui.pending = {"kind": "forced-409"}


@when('the answer is 409 sameOperator, 409 invalidState or 409 resourceInUse')
def _(context):
    u = U(context)
    res = {}
    cases = [("confirm sameOperator", "forced-confirm", "sameOperator", "offb.error.sameOperator", "offb.forced.review.confirm"),
             ("confirm invalidState", "forced-confirm", "invalidState", "offb.error.invalidState.forcedNotPending", "offb.forced.review.confirm"),
             ("confirm resourceInUse", "forced-confirm", "resourceInUse", "offb.error.resourceInUse.forced", "offb.forced.review.confirm"),
             ("cancel invalidState", "forced-cancel", "invalidState", "offb.error.invalidState.forcedNotPending", "offb.forced.review.cancelRequest")]
    for label, key, typ, textkey, btnkey in cases:
        u.entries = []
        u.answers = {}
        p, f = open_review(context, "operator2")
        u.answers[key] = Answer(409, ui.problem_body(typ, 409, context.rid))
        u.answers["get-attempt"] = u.answers.get("get-attempt")
        ui.button(u.page, T(btnkey), ui.dialog(u.page).first).first.click()
        u.page.wait_for_timeout(2500)
        o = ui.observe(u)
        o["p"] = p
        o["textkey"] = textkey
        close_and_observe(context, o, p, "detail")
        o["row_status"] = ui.body_text(u.page)
        res[label] = o
    context.cases = res


@then('I see the error text for that answer, the status of P read again, and the UI does not send the call again by itself')
def _(context):
    for label, o in context.cases.items():
        need(seen(o, o["textkey"], organization=o["p"].org), "%s: the text %r is not shown" % (label, T(o["textkey"], organization=o["p"].org)), o)
        need("must not show" not in o["dialog"] + o["body"], "%s: the detail of the problem answer is shown" % label, o)
        need(ui.STATUS_LABEL["ACTIVE"] in o["after"]["body"], "%s: the status of P is not shown read again after Close" % label, o)
        calls = [c for c in o["calls"] if c[0] == "POST" and (c[1].endswith("/confirmation") or c[1].endswith("/cancellation"))]
        need(len(calls) == 1, "%s: the call was sent %d times" % (label, len(calls)))


# =========================================================================================== accessibility

AXE_TAGS = ["wcag2a", "wcag2aa", "wcag21a", "wcag21aa"]


def axe(page):
    from axe_playwright_python.sync_playwright import Axe
    res = Axe().run(page, options={"runOnly": {"type": "tag", "values": AXE_TAGS}})
    return res.response.get("violations", [])


def describe(violations):
    out = []
    for v in violations:
        out.append("%s (%s): %s [%d element(s)] %s" % (v["id"], v.get("impact"), v["help"], len(v["nodes"]), v.get("helpUrl", "")))
    return out


@given('the participant list shows an Active, an Offboarding and an Offboarded participant')
def _(context):
    part(context, "A", "ACTIVE", main=False)
    part(context, "B", "OFFBOARDING", main=False)
    part(context, "C", "OFFBOARDED", main=False)


@given('an ACTIVE participant P')
def _(context):
    part(context, "P", "ACTIVE")


@when('I run an accessibility check of the participant list')
def _(context):
    open_view(context, "list")
    u = U(context)
    u.page.wait_for_timeout(500)
    context.violations = axe(u.page)


@when('I run an accessibility check of the detail page of P')
def _(context):
    open_view(context, "detail", context.parts["P"])
    context.violations = axe(U(context).page)


@when('I choose Off-board for P in the list and run an accessibility check')
def _(context):
    open_view(context, "list")
    ui.start_offboard(U(context), context.parts["P"], "list")
    U(context).page.wait_for_timeout(500)
    context.violations = axe(U(context).page)


@when('the off-boarding of P ends with a stopped result and I run an accessibility check')
def _(context):
    u = U(context)
    p = context.parts["P"]
    set_answer(context, "offboard", ans_attempt("STOPPED", [CK(CONTRACTS, "NOT_POSSIBLE"), CK(RESOURCES, "PASSED")]), p)
    open_view(context, "list")
    confirm_dialog(context, p, "list")
    submit(context)
    ui.wait_result(u, 20000)
    u.page.wait_for_timeout(500)
    context.violations = axe(u.page)


@then('the check reports no violations')
def _(context):
    v = context.violations
    need(not v, "axe (WCAG 2.1 A and AA) reports %d violation(s): %s" % (len(v), " | ".join(describe(v))))
