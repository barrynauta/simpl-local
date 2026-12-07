"""Browser steps of the @ui scenarios (features/15_ui.feature and 18_a11y.feature).

The Gherkin keeps its wording. Every "[ui] ..." step is dispatched by the criterion tag of the scenario (and the
phase: given, when, then) to the function registered below. Playwright finds elements by the visible texts of
fixtures/ux_texts.json (specs/ux/texts.json), the labels and column names of the criteria, and standard roles."""
import json, re, time, uuid
from behave import given, when, then
from lib import config, api, auth
from lib.world import World, classify
from lib import ui as U
from lib.ui import T, norm, DEFAULT_REASON, LIST_PATH

SC = {}


def scen(key, phase):
    def deco(fn):
        SC[(key, phase)] = fn
        return fn
    return deco


def key_of(context):
    tags = list(context.scenario.effective_tags)
    for t in tags:
        if t.startswith("AC_"):
            return t[3:]
    for t in tags:
        if t.startswith("a11y-"):
            return t
    raise AssertionError("scenario has no criterion tag")


def dispatch(context, phase):
    fn = SC.get((key_of(context), phase))
    assert fn is not None, f"no browser step for {key_of(context)} {phase}"
    fn(context, context.ui)


@given("[ui] {text}")
def _g(context, text):
    dispatch(context, "given")


@when("[ui] {text}")
def _w(context, text):
    dispatch(context, "when")


@then("[ui] {text}")
def _t(context, text):
    dispatch(context, "then")


# ------------------------------------------------------------------ helpers
def new_p(context, u, status="ACTIVE", roles=("PROVIDER", "CONSUMER"), agents=1, creds=1, users=0, email=True,
          authority=False, listed=True, counts=None, catalogue=None, agent_contract=None):
    w = World(uuid.uuid4().hex[:6], status, roles)
    w.is_authority = authority
    if not email:
        w.email = None
    for _ in range(agents):
        w.add_agent("VALID")
    if creds:
        w.add_creds("VALID", creds)
    for _ in range(users):
        w.add_user()
    if counts is not None:
        for a in w.agents:
            a.contract = {"kind": "counts", "agreements": counts[0], "negotiations": counts[1]}
    if agent_contract is not None:
        for a in w.agents:
            a.contract = agent_contract
    if catalogue is not None:
        w.catalogue = {"mode": "count", "n": catalogue}
    w.apply()
    context.worlds.append(w)
    if listed:
        u.listed.append(w)
    context.w = w
    u.w = w
    return w


def off_path(w):
    return rf"/v1/participants/{w.pid}/offboardings$"


def orgp(w):
    return {"organization": w.org}


def vis(loc):
    return loc.count() > 0 and loc.first.is_visible()


def open_confirm(u, s, w, where="detail", repeat=False):
    """Opens the confirmation dialog of P (the action is chosen, nothing sent)."""
    if where == "detail":
        s.open_detail(w)
        scope = s.page.get_by_role("main")
    else:
        s.open_list()
        scope = s.row(w)
    label = T("participants.action.repeatOffboard") if repeat else T("participants.action.offboard")
    s.action_button(scope, label).click()
    s.dialog().wait_for()


def prepare(context, u, user="operator1", where="detail", w=None, **kw):
    """Given 'I confirmed the off-boarding of P': the confirmation is open with the reason filled in; the
    confirming click comes in the step that says what the answer is."""
    w = w or new_p(context, u, **kw)
    s = u.logged_in(user)
    open_confirm(u, s, w, where)
    s.fill_reason()
    u.w = w
    return w, s


def press_confirm(s, w, hold=False, repeat=False):
    rule = None
    if hold:
        rule = s.add_rule("POST", off_path(w), "hold")
    s.confirm_button(repeat).click()
    if hold:
        assert s.wait_held(10), "the call of the UI was not sent"
    return rule


def finish(s, timeout=95000):
    s.wait_dialog_done(timeout)
    return s.dialog_text()


def run_attempt(u, s, w, where="detail"):
    open_confirm(u, s, w, where)
    s.fill_reason()
    s.confirm_button().click()
    return finish(s)


def has(text, *needles):
    t = norm(text)
    miss = [n for n in needles if norm(n) not in t]
    assert not miss, f"not shown: {miss}\nshown: {t}"


def hasnt(text, *needles):
    t = norm(text)
    found = [n for n in needles if norm(n) in t]
    assert not found, f"shown but should not be: {found}\nshown: {t}"


def check_line(check, outcome_text):
    return f"{T('offb.result.check.' + check)}: {outcome_text}"


def status_text(st):
    return T("participants.status." + st)


def status_read_again(s, w, expected_status):
    """P is shown with its status as read again: in the dialog line, or on the detail page, or in the row."""
    page = s.page
    txt = s.dialog_text() if s.dialog().count() else ""
    m = re.search(r"Status now: (\w+)", txt)
    shown = m.group(1) if m else None
    if shown is None:
        try:
            shown = s.detail_status()
        except Exception:
            shown = None
    assert shown is not None, f"no status of P is shown\n{txt}"
    assert expected_status in shown, f"status shown {shown!r}, expected {expected_status!r}"


def wait_status(s, expected, seconds=6):
    end = time.time() + seconds
    got = None
    while time.time() < end:
        got = s.detail_status()
        if got.startswith(expected):
            return expected
        s.page.wait_for_timeout(300)
    return got


def wait_no_new_posts(s, w, n=1, seconds=3):
    s.page.wait_for_timeout(seconds * 1000)
    got = len(s.posts_to_offboardings(w))
    assert got == n, f"the UI sent {got} calls to the offboardings of P, expected {n}"


def mock_offboard(s, w, status, kind=None, **kw):
    return s.mock_problem("POST", off_path(w), status, kind, **kw)


def real_stopped(context, u, s, w, where="detail"):
    return run_attempt(u, s, w, where)


# ====================================================================== OFFB-18
@scen("OFFB-18_AC1", "given")
def _(c, u):
    u.logged_in("operator1")


@scen("OFFB-18_AC1", "when")
def _(c, u):
    w = new_p(c, u)
    u.cur.open_list()


@scen("OFFB-18_AC1", "then")
def _(c, u):
    s = u.cur
    names = s.button_texts(s.row(u.w))
    i = names.index(T("participants.action.offboard"))
    assert names[i - 2:i] == [T("participants.action.revoke"), T("participants.action.suspend")], names


@scen("OFFB-18_AC2", "given")
def _(c, u):
    u.logged_in("operator1")


@scen("OFFB-18_AC2", "when")
def _(c, u):
    w = new_p(c, u)
    u.cur.open_detail(w)


@scen("OFFB-18_AC2", "then")
def _(c, u):
    names = u.cur.detail_buttons()
    i = names.index(T("participants.action.offboard"))
    assert names[i - 2:i] == [T("participants.action.revoke"), T("participants.action.suspend")], names


@scen("OFFB-18_AC3", "given")
def _(c, u):
    w = new_p(c, u)
    s = u.logged_in("operator1")
    s.open_detail(w)
    u.mark = s.mark()


@scen("OFFB-18_AC3", "when")
def _(c, u):
    s = u.cur
    s.action_button(s.page.get_by_role("main"), T("participants.action.offboard")).click()
    s.dialog().wait_for()


@scen("OFFB-18_AC3", "then")
def _(c, u):
    s, w = u.cur, u.w if hasattr(u, "w") else c.w
    w = c.w
    has(s.dialog_text(), T("offb.confirm.title", **orgp(w)))
    assert not s.calls("POST", r"/v1/"), s.requests
    kinds = [classify(e) for e in w.journal()]
    assert "status_put" not in kinds and "cred_patch" not in kinds, kinds


@scen("OFFB-18_AC4", "given")
def _(c, u):
    w = new_p(c, u)
    s = u.logged_in("operator1")
    open_confirm(u, s, w)


@scen("OFFB-18_AC4", "when")
def _(c, u):
    s = u.cur
    s.fill_reason(DEFAULT_REASON)
    s.confirm_button().click()
    s.wait_dialog_done()


@scen("OFFB-18_AC4", "then")
def _(c, u):
    s, w = u.cur, c.w
    posts = s.posts_to_offboardings(w)
    assert len(posts) == 1, posts
    assert json.loads(posts[0][2]) == {"reason": DEFAULT_REASON}, posts[0][2]
    has(s.dialog_text(), T("offb.result.completed.heading", **orgp(w)))


@scen("OFFB-18_AC5", "given")
def _(c, u):
    w = new_p(c, u)
    s = u.logged_in("operator1")
    open_confirm(u, s, w)
    s.fill_reason()


@scen("OFFB-18_AC5", "when")
def _(c, u):
    s = u.cur
    s.dialog().get_by_role("button", name=T("offb.confirm.cancel"), exact=True).click()
    s.dialog().wait_for(state="detached")


@scen("OFFB-18_AC5", "then")
def _(c, u):
    s, w = u.cur, c.w
    s.page.wait_for_timeout(1000)
    assert not s.calls("POST", r"/v1/"), s.requests
    assert s.detail_status() == status_text("ACTIVE"), s.detail_status()
    assert U.probe_status(w) == "ACTIVE"


@scen("OFFB-18_AC6", "given")
def _(c, u):
    u.logged_in("operator1")


@scen("OFFB-18_AC6", "when")
def _(c, u):
    u.p_off = new_p(c, u, status="OFFBOARDED", creds=0, agents=0)
    u.p_auth = new_p(c, u, authority=True, creds=0, agents=0)
    u.p_flag = new_p(c, u, creds=0, agents=0)
    u.no_authority_flag.add(u.p_flag.pid)
    u.p_ok = new_p(c, u)
    u.cur.open_list()


@scen("OFFB-18_AC6", "then")
def _(c, u):
    label = T("participants.action.offboard")
    def off_in_row(s, w):
        return label in s.button_texts(s.row(w))
    def off_in_detail(s, w):
        s.open_detail(w)
        return label in s.detail_buttons()
    for user in ("operator1", "notary1"):
        s = u.logged_in(user)
        s.open_list()
        for name in ("p_off", "p_auth", "p_flag"):
            assert not off_in_row(s, getattr(u, name)), f"{user}: Off-board offered in the list for {name}"
        assert off_in_row(s, u.p_ok) == (user == "operator1"), f"{user}: control row"
        for name in ("p_off", "p_auth", "p_flag"):
            assert not off_in_detail(s, getattr(u, name)), f"{user}: Off-board offered on the detail page for {name}"
        assert off_in_detail(s, u.p_ok) == (user == "operator1"), f"{user}: control detail"


@scen("OFFB-18_AC7", "given")
def _(c, u):
    u.logged_in("operator1")


@scen("OFFB-18_AC7", "when")
def _(c, u):
    new_p(c, u, status="OFFBOARDING")
    u.cur.open_list()


@scen("OFFB-18_AC7", "then")
def _(c, u):
    s, w = u.cur, c.w
    rep, off = T("participants.action.repeatOffboard"), T("participants.action.offboard")
    names = s.button_texts(s.row(w))
    assert rep in names and off not in names, names
    s.open_detail(w)
    names = s.detail_buttons()
    assert rep in names and off not in names, names


@scen("OFFB-18_AC8", "given")
def _(c, u):
    prepare(c, u)


@scen("OFFB-18_AC8", "when")
def _(c, u):
    press_confirm(u.cur, u.w, hold=True)


@scen("OFFB-18_AC8", "then")
def _(c, u):
    s, w = u.cur, u.w
    has(s.dialog_text(), T("offb.running.title", **orgp(w)), T("offb.running.body"), T("offb.running.keepOpen"))
    s.page.wait_for_timeout(4000)
    assert s.dialog().get_by_role("button", name=T("offb.result.close"), exact=True).count() == 0
    has(s.dialog_text(), T("offb.running.title", **orgp(w)))
    s.release()
    s.wait_dialog_done()
    has(s.dialog_text(), T("offb.result.completed.heading", **orgp(w)))


@scen("OFFB-18_AC9", "given")
def _(c, u):
    w = new_p(c, u)
    s = u.logged_in("operator1")
    u.p_rep = new_p(c, u, status="OFFBOARDING")
    open_confirm(u, s, w)
    u.w = w


def field_state(s, repeat=False):
    f = s.reason_field()
    f.focus()
    f.blur()
    s.page.wait_for_timeout(300)
    ids = s.page.evaluate("""() => { const f = document.querySelector('[role=dialog] textarea, [role=dialog] input[type=text], [role=dialog] [role=textbox]');
        if (!f) return null;
        const refs = ['aria-describedby','aria-errormessage'].map(a => (f.getAttribute(a)||'').split(/\\s+/).filter(Boolean)).flat();
        return {texts: refs.map(i => { const e = document.getElementById(i); return e ? e.textContent.trim() : '' }),
                invalid: f.getAttribute('aria-invalid')}; }""")
    return ids


@scen("OFFB-18_AC9", "when")
def _(c, u):
    s = u.cur
    mark = s.mark()
    u.cases = []
    for label, value in (("empty", ""), ("short", "too short"), ("spaces", " " * 25)):
        s.fill_reason(value)
        st = field_state(s)
        u.cases.append((label, s.confirm_button().is_disabled(), st))
    s.fill_reason("x" * 19)
    u.cases.append(("19 characters", s.confirm_button().is_disabled(), field_state(s)))
    s.fill_reason("x" * 20)
    u.ok20 = not s.confirm_button().is_disabled()
    u.calls_during = len(s.requests) - mark
    # repeat confirmation: empty, not filled with an earlier reason
    s.dialog().get_by_role("button", name=T("offb.confirm.cancel"), exact=True).click()
    s.dialog().wait_for(state="detached")
    s.open_detail(u.p_rep)
    s.action_button(s.page.get_by_role("main"), T("participants.action.repeatOffboard")).click()
    s.dialog().wait_for()
    u.rep_first = s.reason_field().input_value()
    u.rep_disabled = s.confirm_button(repeat=True).is_disabled()
    s.fill_reason("An earlier reason that must not come back.")
    s.dialog().get_by_role("button", name=T("offb.confirm.cancel"), exact=True).click()
    s.dialog().wait_for(state="detached")
    s.action_button(s.page.get_by_role("main"), T("participants.action.repeatOffboard")).click()
    s.dialog().wait_for()
    u.rep_second = s.reason_field().input_value()
    u.rep_state = field_state(s)


@scen("OFFB-18_AC9", "then")
def _(c, u):
    err = T("offb.confirm.reason.error")
    for label, disabled, st in u.cases:
        assert disabled, f"confirm enabled for the {label} reason"
        assert st and any(err in t for t in st["texts"]), f"{label}: the error text is not linked to the field: {st}"
    assert u.ok20, "confirm stays disabled for a valid reason of 20 characters"
    assert u.calls_during == 0, "a call was made while the reason was invalid"
    assert u.rep_first == "" and u.rep_second == "", (u.rep_first, u.rep_second)
    assert u.rep_disabled
    assert u.rep_state and any(err in t for t in u.rep_state["texts"]), u.rep_state


@scen("OFFB-18_AC10", "given")
def _(c, u):
    w = new_p(c, u)
    s = u.logged_in("operator1")
    s.open_list()
    s.page.get_by_role("link", name=w.org, exact=True).click()       # in-app navigation, so Back is the app's own
    s.page.get_by_role("heading", name=w.org, level=1).wait_for()
    s.action_button(s.page.get_by_role("main"), T("participants.action.offboard")).click()
    s.dialog().wait_for()
    s.fill_reason()
    press_confirm(s, w, hold=True)
    s.dialog().get_by_text(T("offb.running.title", **orgp(w))).first.wait_for()
    u.ev = {}


@scen("OFFB-18_AC10", "when")
def _(c, u):
    s, w = u.cur, u.w
    p = s.page
    ev = u.ev
    def still_open():
        return s.dialog().count() == 1 and T("offb.running.title", **orgp(w)) in norm(s.dialog().inner_text())
    url0 = p.url
    p.keyboard.press("Escape")
    p.wait_for_timeout(500)
    ev["escape"] = still_open()
    p.mouse.click(3, 3)
    p.wait_for_timeout(500)
    ev["outside"] = still_open()
    n = len(s.dialogs)
    p.get_by_role("link", name=T("participants.detail.back")).evaluate("e => e.click()")
    p.wait_for_timeout(800)
    ev["link_open"] = still_open()
    ev["link_ask"] = [d for d in s.dialogs[n:]] + ([("page", T("offb.running.leaveWarning"))] if T("offb.running.leaveWarning") in norm(p.locator("body").inner_text()) else [])
    ev["link_url"] = p.url == url0
    n = len(s.dialogs)
    try:
        p.go_back(timeout=4000)
    except Exception as e:
        ev["back_error"] = repr(e)
    p.wait_for_timeout(800)
    ev["back_open"] = still_open()
    ev["back_ask"] = [d for d in s.dialogs[n:]] + ([("page", T("offb.running.leaveWarning"))] if T("offb.running.leaveWarning") in norm(p.locator("body").inner_text()) else [])
    n = len(s.dialogs)
    try:
        p.reload(timeout=4000)
    except Exception as e:
        ev["reload_error"] = repr(e)
    p.wait_for_timeout(500)
    ev["reload_ask"] = [d for d in s.dialogs[n:]]
    ev["reload_open"] = still_open()
    ev["no_cancel_call"] = len(s.posts_to_offboardings(w)) == 1


@scen("OFFB-18_AC10", "then")
def _(c, u):
    ev = u.ev
    for k in ("escape", "outside", "link_open", "back_open"):
        assert ev[k], f"the dialog did not stay open ({k}): {ev}"
    assert ev["link_ask"], f"following a link did not ask first: {ev}"
    assert ev["back_ask"], f"Back did not ask first: {ev}"
    assert any(k == "beforeunload" for k, _m in ev["reload_ask"]), f"reload did not ask: {ev}"
    assert ev["no_cancel_call"]


@scen("OFFB-18_AC11", "given")
def _(c, u):
    w = new_p(c, u)
    s = u.logged_in("operator1")
    s.open_list()
    u.w = w
    u.ev = {}


def active_desc(s):
    return s.page.evaluate("""() => { const a = document.activeElement; if (!a) return null;
        const d = document.querySelector('[role=dialog]');
        return {tag: a.tagName, role: a.getAttribute('role'), text: (a.getAttribute('aria-label') || a.textContent || '').trim().replace(/\\s+/g,' ').slice(0,120),
                is_dialog: !!d && a === d, in_dialog: !!d && d.contains(a), heading: /^H[1-6]$/.test(a.tagName) || a.getAttribute('role') === 'heading',
                type: a.getAttribute('type'), value: a.value}; }""")


def tab_until(s, pred, limit=60, key="Tab"):
    for _ in range(limit):
        s.page.keyboard.press(key)
        d = active_desc(s)
        if d and pred(d):
            return d
    raise AssertionError("keyboard focus never reached the element; last focus: %s" % active_desc(s))


@scen("OFFB-18_AC11", "when")
def _(c, u):
    s, w, ev = u.cur, u.w, u.ev
    p = s.page
    s.page.evaluate("() => { document.activeElement && document.activeElement.blur(); window.scrollTo(0,0); }")
    tab_until(s, lambda d: d["tag"] == "BUTTON" and w.org in d["text"] and T("participants.action.offboard") in d["text"])
    p.keyboard.press("Enter")
    s.dialog().wait_for()
    ev["start"] = active_desc(s)
    tab_until(s, lambda d: d["tag"] in ("TEXTAREA", "INPUT") and d["in_dialog"])
    p.keyboard.type(DEFAULT_REASON)
    tab_until(s, lambda d: d["tag"] == "BUTTON" and d["text"] == T("offb.confirm.submit"))
    s.add_rule("POST", off_path(w), "hold")
    p.keyboard.press("Enter")
    assert s.wait_held(10)
    s.dialog().get_by_text(T("offb.running.title", **orgp(w))).first.wait_for()
    p.wait_for_timeout(300)
    ev["running"] = active_desc(s)
    s.release()
    s.wait_dialog_done()
    p.wait_for_timeout(300)
    ev["result"] = active_desc(s)
    ev["trail"] = []
    for _ in range(6):
        p.keyboard.press("Tab")
        ev["trail"].append(active_desc(s))
    tab_until(s, lambda d: d["tag"] == "BUTTON" and d["text"] == T("offb.result.close"), limit=10)
    p.keyboard.press("Enter")
    s.dialog().wait_for(state="detached")
    p.wait_for_timeout(500)
    ev["after"] = active_desc(s)


@scen("OFFB-18_AC11", "then")
def _(c, u):
    ev, w = u.ev, u.w
    assert ev["running"]["is_dialog"], f"while running, focus is not on the dialog: {ev['running']}"
    assert ev["result"]["heading"] and ev["result"]["in_dialog"], f"result: focus is not on its heading: {ev['result']}"
    assert all(d and d["in_dialog"] for d in ev["trail"]), f"focus left the dialog: {ev['trail']}"
    a = ev["after"]
    assert a["tag"] == "A" and a["text"] == w.org, f"after Close, focus is not on the organisation link of P: {a}"


# ====================================================================== OFFB-19
@scen("OFFB-19_AC1", "given")
def _(c, u):
    prepare(c, u)


@scen("OFFB-19_AC1", "when")
def _(c, u):
    press_confirm(u.cur, u.w)
    finish(u.cur)


@scen("OFFB-19_AC1", "then")
def _(c, u):
    s, w = u.cur, u.w
    has(s.dialog_text(), T("offb.result.completed.heading", **orgp(w)), T("offb.result.statusNow", status=status_text("OFFBOARDED")))
    s.close_dialog()
    assert wait_status(s, status_text("OFFBOARDED")) == status_text("OFFBOARDED"), s.detail_status()


@scen("OFFB-19_AC2", "given")
def _(c, u):
    prepare(c, u, counts=(1, 1))


@scen("OFFB-19_AC2", "when")
def _(c, u):
    press_confirm(u.cur, u.w)
    finish(u.cur)


@scen("OFFB-19_AC2", "then")
def _(c, u):
    s, w = u.cur, u.w
    has(s.dialog_text(), T("offb.result.stopped.heading"), T("offb.result.stopped.body", **orgp(w)),
        check_line("ACTIVE_CONTRACTS", T("offb.result.outcome.FAILED", activeCount=2)))
    s.close_dialog()
    assert s.detail_status() == status_text("ACTIVE"), s.detail_status()


@scen("OFFB-19_AC3", "given")
def _(c, u):
    prepare(c, u, agent_contract={"kind": "none"})


@scen("OFFB-19_AC3", "when")
def _(c, u):
    press_confirm(u.cur, u.w)
    finish(u.cur)


@scen("OFFB-19_AC3", "then")
def _(c, u):
    s = u.cur
    t = s.dialog_text()
    has(t, check_line("ACTIVE_CONTRACTS", T("offb.result.outcome.NOT_POSSIBLE")))
    hasnt(t, "Failed:")


@scen("OFFB-19_AC4", "given")
def _(c, u):
    prepare(c, u, counts=(2, 0), catalogue=3)


@scen("OFFB-19_AC4", "when")
def _(c, u):
    press_confirm(u.cur, u.w)
    finish(u.cur)


@scen("OFFB-19_AC4", "then")
def _(c, u):
    has(u.cur.dialog_text(),
        check_line("ACTIVE_CONTRACTS", T("offb.result.outcome.FAILED", activeCount=2)),
        check_line("ACTIVE_RESOURCE_DESCRIPTIONS", T("offb.result.outcome.FAILED", activeCount=3)))


@scen("OFFB-19_AC5", "given")
def _(c, u):
    w = new_p(c, u)
    w.creds[0].revoke = "delay"
    w.apply()
    s = u.logged_in("operator1")
    open_confirm(u, s, w)
    s.fill_reason()
    u.w = w


@scen("OFFB-19_AC5", "when")
def _(c, u):
    press_confirm(u.cur, u.w)
    finish(u.cur, timeout=100000)


@scen("OFFB-19_AC5", "then")
def _(c, u):
    s, w = u.cur, u.w
    has(s.dialog_text(), T("offb.result.interrupted.heading"), T("offb.result.interrupted.body", **orgp(w)),
        T("offb.result.statusNow", status=status_text("OFFBOARDING")))
    assert s.dialog().get_by_role("button", name=T("offb.result.repeat"), exact=True).count() == 1
    s.close_dialog()
    assert wait_status(s, status_text("OFFBOARDING")) == status_text("OFFBOARDING"), s.detail_status()
    assert T("participants.action.repeatOffboard") in s.detail_buttons(), s.detail_buttons()


@scen("OFFB-19_AC6", "given")
def _(c, u):
    w = new_p(c, u, status="OFFBOARDING")
    s = u.logged_in("operator1")
    s.open_detail(w)
    u.w = w
    assert T("participants.action.repeatOffboard") in s.detail_buttons()


@scen("OFFB-19_AC6", "when")
def _(c, u):
    s, w = u.cur, u.w
    s.action_button(s.page.get_by_role("main"), T("participants.action.repeatOffboard")).click()
    s.dialog().wait_for()
    u.first_title = s.dialog_text()
    u.calls_before = len(s.posts_to_offboardings(w))
    s.fill_reason()
    s.confirm_button(repeat=True).click()
    s.wait_dialog_done()


@scen("OFFB-19_AC6", "then")
def _(c, u):
    s, w = u.cur, u.w
    has(u.first_title, T("offb.confirmRepeat.title", **orgp(w)))
    assert u.calls_before == 0
    assert len(s.posts_to_offboardings(w)) == 1
    has(s.dialog_text(), T("offb.result.completed.heading", **orgp(w)))


@scen("OFFB-19_AC7", "given")
def _(c, u):
    prepare(c, u, agents=0, creds=0)


@scen("OFFB-19_AC7", "when")
def _(c, u):
    u.cur.dialog()
    press_confirm(u.cur, u.w)
    finish(u.cur)


@scen("OFFB-19_AC7", "then")
def _(c, u):
    t = u.cur.dialog_text()
    na = T("offb.result.outcome.NOT_APPLICABLE")
    has(t, check_line("ACTIVE_CONTRACTS", na), check_line("ACTIVE_RESOURCE_DESCRIPTIONS", na))
    hasnt(t, "Failed:", T("offb.result.outcome.NOT_POSSIBLE"))


def mock_case(c, u, status, kind=None, **kw):
    w, s = prepare(c, u)
    mock_offboard(s, w, status, kind, **kw)
    return w, s


@scen("OFFB-19_AC8", "given")
def _(c, u):
    prepare(c, u)


@scen("OFFB-19_AC8", "when")
def _(c, u):
    s, w = u.cur, u.w
    mock_offboard(s, w, 409, "invalidState")
    press_confirm(s, w)
    finish(s)


@scen("OFFB-19_AC8", "then")
def _(c, u):
    s, w = u.cur, u.w
    has(s.dialog_text(), T("offb.error.heading"), T("offb.error.invalidState", **orgp(w)))
    status_read_again(s, w, status_text("ACTIVE"))


@scen("OFFB-19_AC9", "given")
def _(c, u):
    prepare(c, u)


@scen("OFFB-19_AC9", "when")
def _(c, u):
    s, w = u.cur, u.w
    mock_offboard(s, w, 409, "resourceInUse")
    press_confirm(s, w)
    finish(s)


@scen("OFFB-19_AC9", "then")
def _(c, u):
    s, w = u.cur, u.w
    has(s.dialog_text(), T("offb.error.resourceInUse", **orgp(w)))
    wait_no_new_posts(s, w, 1, 4)


@scen("OFFB-19_AC10", "given")
def _(c, u):
    u.logged_in("operator1")
    u.results = {}


def error_case(c, u, status, kind, expect_key, **kw):
    w = new_p(c, u)
    s = u.cur
    open_confirm(u, s, w)
    s.fill_reason()
    mock_offboard(s, w, status, kind, **kw)
    return w, s


@scen("OFFB-19_AC10", "when")
def _(c, u):
    s = u.cur
    for code, kind in ((403, "accessDenied"), (404, "resourceNotFound"), (500, "internalError"), (503, "dependencyUnavailable")):
        w = new_p(c, u)
        open_confirm(u, s, w)
        s.fill_reason()
        mock_offboard(s, w, code, kind)
        if code == 404:
            u.gone.add(w.pid)
            w.idp_get = "404"
            w.apply()
        press_confirm(s, w)
        s.wait_dialog_done()
        rec = {"text": s.dialog_text(), "w": w}
        if code != 404:
            try:
                rec["status"] = re.search(r"Status now: (\w+)", rec["text"]).group(1)
            except Exception:
                rec["status"] = s.detail_status()
            s.close_dialog()
        else:
            s.close_dialog()
            s.page.wait_for_timeout(800)
            rec["url"] = s.page.url
            rec["listed"] = s.list_heading().count() and s.page.get_by_role("link", name=w.org, exact=True).count()
        u.results[code] = rec


@scen("OFFB-19_AC10", "then")
def _(c, u):
    r = u.results
    org = lambda code: orgp(r[code]["w"])
    has(r[403]["text"], T("offb.error.accessDenied"))
    has(r[404]["text"], T("offb.error.resourceNotFound"))
    has(r[500]["text"], T("offb.error.internalError"))
    has(r[503]["text"], T("offb.error.dependencyUnavailable"))
    for code in (403, 500, 503):
        assert status_text("ACTIVE") in r[code]["status"], (code, r[code]["status"])
    assert r[404]["url"].rstrip("/").endswith(LIST_PATH) or LIST_PATH + "?" in r[404]["url"], r[404]["url"]
    assert not r[404]["listed"], "P is still listed after a 404"


@scen("OFFB-19_AC11", "given")
def _(c, u):
    w, s = prepare(c, u)
    press_confirm(s, w)
    finish(s)


@scen("OFFB-19_AC11", "when")
def _(c, u):
    s = u.cur
    s.close_dialog()
    s.page.get_by_role("link", name=T("participants.detail.back")).click()
    s.wait_list()


@scen("OFFB-19_AC11", "then")
def _(c, u):
    assert u.cur.row_status(u.w) == status_text("OFFBOARDED")


@scen("OFFB-19_AC12", "given")
def _(c, u):
    prepare(c, u, email=False, users=2)


@scen("OFFB-19_AC12", "when")
def _(c, u):
    press_confirm(u.cur, u.w)
    finish(u.cur)


@scen("OFFB-19_AC12", "then")
def _(c, u):
    has(u.cur.dialog_text(), T("offb.result.completed.heading", **orgp(u.w)), T("offb.result.notification.NO_ADDRESS"),
        T("offb.result.revokedCredentials", revokedCredentials=1), T("offb.result.disabledAccounts", disabledAccounts=2))


@scen("OFFB-19_AC13", "given")
def _(c, u):
    prepare(c, u)


@scen("OFFB-19_AC13", "when")
def _(c, u):
    s, w = u.cur, u.w
    mock_offboard(s, w, 401, "authenticationRequired")
    press_confirm(s, w)
    finish(s)


@scen("OFFB-19_AC13", "then")
def _(c, u):
    s, w = u.cur, u.w
    t = s.dialog_text()
    has(t, T("offb.error.authenticationRequired"))
    hasnt(t, "Status now")
    n0 = len(s.auth_requests)
    s.close_dialog()
    end = time.time() + 20
    while time.time() < end and len(s.auth_requests) == n0:
        s.page.wait_for_timeout(300)
    assert len(s.auth_requests) > n0, "closing the message did not lead to the login of Keycloak"
    assert len(s.posts_to_offboardings(w)) == 1


@scen("OFFB-19_AC14", "given")
def _(c, u):
    prepare(c, u)


@scen("OFFB-19_AC14", "when")
def _(c, u):
    s, w = u.cur, u.w
    cases = [
        ("400 invalidInput", dict(status=400, kind="invalidInput"), "invalidInput"),
        ("406 notAcceptable", dict(status=406, kind="notAcceptable"), "notAcceptable"),
        ("400 other type", dict(status=400, kind="internalError"), "unknown"),
        ("406 other type", dict(status=406, kind="invalidInput"), "unknown"),
        ("400 without problem body", dict(status=400, no_body=True), "unknown"),
        ("418 with an invalidInput body", dict(status=418, kind="invalidInput"), "unknown"),
        ("502 without problem body", dict(status=502, no_body=True), "unknown"),
    ]
    u.cases = []
    for i, (label, kw, key) in enumerate(cases):
        if i:
            open_confirm(u, s, w)
            s.fill_reason()
        mock_offboard(s, w, kw.pop("status"), kw.pop("kind", None), **kw)
        before = len(s.posts_to_offboardings(w))
        press_confirm(s, w)
        s.wait_dialog_done()
        s.page.wait_for_timeout(500)
        u.cases.append((label, key, s.dialog_text(), len(s.posts_to_offboardings(w)) - before))
        status_read_again(s, w, status_text("ACTIVE"))
        s.close_dialog()


@scen("OFFB-19_AC14", "then")
def _(c, u):
    for label, key, text, posts in u.cases:
        has(text, T("offb.error." + key))
        others = [T("offb.error." + k) for k in ("invalidInput", "notAcceptable", "unknown") if k != key]
        hasnt(text, *others)
        assert posts == 1, (label, posts)


@scen("OFFB-19_AC15", "given")
def _(c, u):
    prepare(c, u)


@scen("OFFB-19_AC15", "when")
def _(c, u):
    s, w = u.cur, u.w
    u.cases = []
    s.add_rule("POST", off_path(w), "abort")
    press_confirm(s, w)
    s.wait_dialog_done(30000)
    u.cases.append(("connection fails", s.dialog_text(), len(s.posts_to_offboardings(w))))
    status_read_again(s, w, status_text("ACTIVE"))
    s.close_dialog()
    open_confirm(u, s, w)
    s.fill_reason()
    s.add_rule("POST", off_path(w), "never")
    press_confirm(s, w)
    t0 = time.time()
    s.wait_dialog_done(100000)
    u.waited = time.time() - t0
    u.cases.append(("no answer", s.dialog_text(), len(s.posts_to_offboardings(w))))
    status_read_again(s, w, status_text("ACTIVE"))


@scen("OFFB-19_AC15", "then")
def _(c, u):
    for label, text, posts in u.cases:
        has(text, T("offb.error.noAnswer"))
    assert u.cases[0][2] == 1 and u.cases[1][2] == 2, u.cases
    assert 60 <= u.waited <= 90, f"the UI gave up after {u.waited:.0f} seconds, not 75"


@scen("OFFB-19_AC16", "given")
def _(c, u):
    u.logged_in("operator1")


@scen("OFFB-19_AC16", "when")
def _(c, u):
    s = u.cur
    u.cases = []
    for label, change, key in (("offboarded", {"status": "OFFBOARDED"}, "offb.error.invalidState.offboarded"),
                               ("authority", {"is_authority": True}, "offb.error.invalidState.authority"),
                               ("neither", {}, "offb.error.invalidState")):
        w = new_p(c, u)
        open_confirm(u, s, w)
        s.fill_reason()
        for k, v in change.items():
            setattr(w, k, v)
        w.apply()
        mock_offboard(s, w, 409, "invalidState", detail="LEAK-SENTINEL-4711 not for operators")
        press_confirm(s, w)
        s.wait_dialog_done()
        u.cases.append((label, T(key, **orgp(w)), s.dialog_text()))
        s.close_dialog()


@scen("OFFB-19_AC16", "then")
def _(c, u):
    for label, expected, text in u.cases:
        has(text, expected)
        hasnt(text, "LEAK-SENTINEL-4711")
    others = {"offboarded": "offb.error.invalidState.authority", "authority": "offb.error.invalidState.offboarded"}


@scen("OFFB-19_AC17", "given")
def _(c, u):
    prepare(c, u)


@scen("OFFB-19_AC17", "when")
def _(c, u):
    s, w = u.cur, u.w
    w.status = "OFFBOARDING"
    w.apply()
    mock_offboard(s, w, 503, "dependencyUnavailable")
    press_confirm(s, w)
    s.wait_dialog_done()


@scen("OFFB-19_AC17", "then")
def _(c, u):
    s, w = u.cur, u.w
    status_read_again(s, w, status_text("OFFBOARDING"))
    rep = s.dialog().get_by_role("button", name=T("offb.result.repeat"), exact=True)
    assert rep.count() == 1, s.dialog_text()
    rep.click()
    s.page.wait_for_timeout(500)
    has(s.dialog_text(), T("offb.confirmRepeat.title", **orgp(w)))
    assert len(s.posts_to_offboardings(w)) == 1


@scen("OFFB-19_AC18", "given")
def _(c, u):
    u.logged_in("operator1")


@scen("OFFB-19_AC18", "when")
def _(c, u):
    s = u.cur
    u.cases = []
    for label, kw in (("only failed", dict(roles=("CONSUMER",), counts=(1, 0))),
                      ("only not possible", dict(roles=("CONSUMER",), agent_contract={"kind": "none"})),
                      ("one failed one not possible", dict(roles=("PROVIDER", "CONSUMER"), counts=(1, 0)))):
        w = new_p(c, u, **kw)
        if label == "one failed one not possible":
            w.catalogue = {"mode": "status", "code": 503}
            w.apply()
        text = run_attempt(u, s, w)
        u.cases.append((label, text))
        s.close_dialog()


@scen("OFFB-19_AC18", "then")
def _(c, u):
    failed, notp = T("offb.result.stopped.next.failed"), T("offb.result.stopped.next.notPossible")
    d = dict(u.cases)
    has(d["only failed"], failed); hasnt(d["only failed"], notp)
    has(d["only not possible"], notp); hasnt(d["only not possible"], failed)
    has(d["one failed one not possible"], failed, notp)


# ====================================================================== OFFB-20
def three_statuses(c, u, **kw):
    u.p_act = new_p(c, u, status="ACTIVE", **kw)
    u.p_ing = new_p(c, u, status="OFFBOARDING", **kw)
    u.p_ed = new_p(c, u, status="OFFBOARDED", **kw)


def three_visible(s, u):
    orgs = s.list_orgs()
    return {n: (getattr(u, n).org in orgs) for n in ("p_act", "p_ing", "p_ed")}


@scen("OFFB-20_AC1", "given")
def _(c, u):
    u.logged_in("operator1")


@scen("OFFB-20_AC1", "when")
def _(c, u):
    three_statuses(c, u)
    u.cur.open_list()
    u.reads = {}
    for user in ("operator1", "notary1"):
        s = u.logged_in(user)
        s.open_list()
        u.reads[user] = {n: s.row_status(getattr(u, n)) for n in ("p_act", "p_ing", "p_ed")}
        u.reads[user]["column"] = [norm(t) for t in s.page.get_by_role("columnheader").all_inner_texts()]


@scen("OFFB-20_AC1", "then")
def _(c, u):
    for user, r in u.reads.items():
        assert T("participants.list.column.status") in r["column"], r["column"]
        for n, st in (("p_act", "ACTIVE"), ("p_ing", "OFFBOARDING"), ("p_ed", "OFFBOARDED")):
            assert r[n].startswith(status_text(st)), (user, n, r[n])


@scen("OFFB-20_AC2", "given")
def _(c, u):
    u.logged_in("operator1")


@scen("OFFB-20_AC2", "when")
def _(c, u):
    three_statuses(c, u)
    u.reads = {}
    for user in ("operator1", "notary1"):
        s = u.logged_in(user)
        for n in ("p_act", "p_ing", "p_ed"):
            s.open_detail(getattr(u, n))
            u.reads[(user, n)] = s.detail_status()


@scen("OFFB-20_AC2", "then")
def _(c, u):
    exp = {"p_act": "ACTIVE", "p_ing": "OFFBOARDING", "p_ed": "OFFBOARDED"}
    for (user, n), got in u.reads.items():
        assert got.startswith(status_text(exp[n])), (user, n, got)


@scen("OFFB-20_AC3", "given")
def _(c, u):
    new_p(c, u, status="OFFBOARDED")
    u.logged_in("operator1")


@scen("OFFB-20_AC3", "when")
def _(c, u):
    u.cur.open_list()


@scen("OFFB-20_AC3", "then")
def _(c, u):
    assert u.cur.row_status(c.w) == status_text("OFFBOARDED")


def filter_box(s, status):
    return s.page.get_by_role("group", name=T("participants.filter.status.aria")).get_by_label(status_text(status), exact=True)


@scen("OFFB-20_AC4", "given")
def _(c, u):
    three_statuses(c, u)
    u.logged_in("operator1").open_list()


@scen("OFFB-20_AC4", "when")
def _(c, u):
    s = u.cur
    filter_box(s, "OFFBOARDED").check()
    s.page.wait_for_timeout(800)
    s.wait_list()


@scen("OFFB-20_AC4", "then")
def _(c, u):
    s = u.cur
    st = s.list_statuses()
    assert st and set(st) == {status_text("OFFBOARDED")}, st
    assert three_visible(s, u) == {"p_act": False, "p_ing": False, "p_ed": True}


@scen("OFFB-20_AC5", "given")
def _(c, u):
    new_p(c, u, status="OFFBOARDING")


@scen("OFFB-20_AC5", "when")
def _(c, u):
    u.reads = {}
    for user in ("operator1", "notary1"):
        s = u.logged_in(user)
        s.open_list()
        u.reads[user] = (s.row_status(c.w), s.button_texts(s.row(c.w)))


@scen("OFFB-20_AC5", "then")
def _(c, u):
    rep = T("participants.action.repeatOffboard")
    for user, (st, btns) in u.reads.items():
        assert status_text("OFFBOARDING") in st, (user, st)
        assert (rep in btns) == (user == "operator1"), (user, btns)


@scen("OFFB-20_AC6", "given")
def _(c, u):
    three_statuses(c, u)
    s = u.logged_in("operator1")
    s.open_list()
    filter_box(s, "OFFBOARDED").check()
    s.page.wait_for_timeout(800)


@scen("OFFB-20_AC6", "when")
def _(c, u):
    s = u.cur
    s.page.get_by_role("button", name=T("participants.filter.clear")).click()
    s.page.wait_for_timeout(800)
    s.wait_list()


@scen("OFFB-20_AC6", "then")
def _(c, u):
    assert three_visible(u.cur, u) == {"p_act": True, "p_ing": True, "p_ed": True}


@scen("OFFB-20_AC7", "given")
def _(c, u):
    three_statuses(c, u)
    u.logged_in("operator1").open_list()


@scen("OFFB-20_AC7", "when")
def _(c, u):
    s = u.cur
    filter_box(s, "ACTIVE").check()
    filter_box(s, "OFFBOARDING").check()
    s.page.wait_for_timeout(800)
    s.wait_list()


@scen("OFFB-20_AC7", "then")
def _(c, u):
    assert three_visible(u.cur, u) == {"p_act": True, "p_ing": True, "p_ed": False}


def reason_visible(s, reason):
    """True when a visible, readable element (not a screen-reader-only one) shows the reason."""
    return s.page.evaluate("""(reason) => [...document.querySelectorAll('body *')].some(e => {
        if (e.children.length || (e.textContent || '').trim() !== reason) return false;
        const r = e.getBoundingClientRect(), cs = getComputedStyle(e);
        return r.width >= 40 && r.height >= 10 && cs.visibility !== 'hidden' && cs.display !== 'none' && cs.opacity !== '0';
    })""", reason)


def disabled_with_reason(s, scope, label, reason):
    """The action is disabled and its reason is readable on hover and on keyboard focus."""
    b = s.action_button(scope, label).first
    assert b.is_disabled(), f"{label} is not disabled"
    out = {"label": label}
    s.page.mouse.move(0, 0)
    s.page.keyboard.press("Escape")
    out["visible_before"] = reason_visible(s, reason)
    b.hover()
    s.page.wait_for_timeout(500)
    out["hover_visible"] = reason_visible(s, reason)
    out["title"] = b.get_attribute("title")
    s.page.mouse.move(0, 0)
    s.page.keyboard.press("Escape")
    s.page.wait_for_timeout(300)
    b.focus()
    s.page.wait_for_timeout(500)
    out["focus_visible"] = reason_visible(s, reason)
    out["described"] = s.page.evaluate("""el => (el.getAttribute('aria-describedby')||'').split(/\\s+/).filter(Boolean).map(i=>{const e=document.getElementById(i);return e?e.textContent.trim():''}).join(' ')""", b.element_handle())
    out["on_hover"] = out["hover_visible"] or out["title"] == reason
    out["on_focus"] = out["focus_visible"]
    return out


def action_state(s, scope, any_of, reason, enabled=(), also=()):
    """any_of: lock actions of which at least one is shown (the list shows one padlock); also: all must be shown."""
    res = {"enabled": {}, "disabled": []}
    shown = [l for l in any_of if s.action_button(scope, l).count()]
    res["lock_shown"] = shown
    for lab in shown + list(also):
        if s.action_button(scope, lab).count() == 0:
            res["disabled"].append({"label": lab, "missing": True})
        else:
            res["disabled"].append(disabled_with_reason(s, scope, lab, reason))
    for lab in enabled:
        b = s.action_button(scope, lab)
        res["enabled"][lab] = bool(b.count() and not b.first.is_disabled())
    return res


def judge_state(state, where):
    bad = []
    if not state["lock_shown"]:
        bad.append(f"{where}: neither Suspend nor Re-activate is shown")
    for d in state["disabled"]:
        if d.get("missing"):
            bad.append(f"{where}: {d['label']} is not shown")
            continue
        if not d["on_hover"]:
            bad.append(f"{where}: the reason of {d['label']} is not readable on hover")
        if not d["on_focus"]:
            bad.append(f"{where}: the reason of {d['label']} is not readable as visible text on keyboard focus "
                       f"(title={d['title']!r}, aria-describedby text={d['described']!r})")
    return bad


@scen("OFFB-20_AC8", "given")
def _(c, u):
    new_p(c, u, status="OFFBOARDING")


@scen("OFFB-20_AC8", "when")
def _(c, u):
    s = u.logged_in("operator1")
    s.open_list()
    reason = T("participants.action.disabled.offboarding")
    lock = [T("participants.action.suspend"), T("participants.action.reactivate")]
    u.states = {"list": action_state(s, s.row(c.w), lock, reason, enabled=[T("participants.action.revoke")])}
    s.open_detail(c.w)
    u.states["detail"] = action_state(s, s.page.get_by_role("main"), lock, reason,
                                      enabled=[T("participants.action.revoke")], also=["Renew"])


@scen("OFFB-20_AC8", "then")
def _(c, u):
    for where, st in u.states.items():
        assert st["enabled"][T("participants.action.revoke")], (where, st)
    bad = []
    for where, st in u.states.items():
        bad += judge_state(st, where)
    assert not bad, "\n".join(bad)


@scen("OFFB-20_AC9", "given")
def _(c, u):
    new_p(c, u, status="OFFBOARDED")


@scen("OFFB-20_AC9", "when")
def _(c, u):
    s = u.logged_in("operator1")
    s.open_list()
    reason = T("participants.action.disabled.offboarded")
    lock = [T("participants.action.suspend"), T("participants.action.reactivate")]
    rv = T("participants.action.revoke")
    u.states = {"list": action_state(s, s.row(c.w), lock, reason, also=[rv])}
    s.open_detail(c.w)
    u.states["detail"] = action_state(s, s.page.get_by_role("main"), lock, reason, also=[rv, "Renew"])


@scen("OFFB-20_AC9", "then")
def _(c, u):
    bad = []
    for where, st in u.states.items():
        bad += judge_state(st, where)
    assert not bad, "\n".join(bad)


@scen("OFFB-20_AC10", "given")
def _(c, u):
    u.p1 = new_p(c, u, status="OFFBOARDING", creds=0, agents=0)
    u.add_filler("OFFBOARDED", 12)
    s = u.logged_in("operator1")
    s.open_list()
    filter_box(s, "OFFBOARDING").check()
    filter_box(s, "OFFBOARDED").check()
    s.page.wait_for_timeout(800)
    s.page.get_by_role("button", name=T("participants.pager.next")).click()
    s.page.wait_for_timeout(800)
    s.wait_list()


def pager_text(s):
    return norm(s.page.get_by_role("navigation").last.inner_text()) if s.page.get_by_role("navigation").count() else ""


def list_state(s):
    chips = sorted(x for x in ("OFFBOARDING", "OFFBOARDED", "ACTIVE") if filter_box(s, x).is_checked())
    pg = re.search(r"Page (\d+) of (\d+)", norm(s.page.locator("body").inner_text()))
    return chips, (int(pg.group(1)) if pg else None, int(pg.group(2)) if pg else None)


@scen("OFFB-20_AC10", "when")
def _(c, u):
    s = u.cur
    u.before = list_state(s)
    u.ev = {}
    s.page.get_by_role("link", name=u.p1.org, exact=True).click()
    s.page.get_by_role("link", name=T("participants.detail.back")).wait_for()
    s.page.get_by_role("link", name=T("participants.detail.back")).click()
    s.wait_list()
    u.ev["after_detail"] = list_state(s)
    u.ev["url"] = s.page.url
    n = s.mark()
    s.page.reload()
    s.wait_list()
    u.ev["after_reload"] = list_state(s)
    u.ev["reload_reads"] = [x[1] for x in s.requests[n:] if x[0] == "GET" and "/tier1/v2/participants?" in x[1]]
    filter_box(s, "ACTIVE").check()
    s.page.wait_for_timeout(800)
    s.wait_list()
    u.ev["after_change"] = list_state(s)


@scen("OFFB-20_AC10", "then")
def _(c, u):
    ev = u.ev
    assert u.before[1][0] == 2 and u.before[0] == ["OFFBOARDED", "OFFBOARDING"], u.before
    assert ev["after_detail"] == u.before, ev
    assert ev["after_reload"] == u.before, ev
    assert "OFFBOARDING" in ev["url"] and "OFFBOARDED" in ev["url"], f"the page address does not hold the filter: {ev['url']}"
    reads = ev["reload_reads"]
    assert reads and all("statuses=OFFBOARDED" in r and "statuses=OFFBOARDING" in r and "page=1" in r for r in reads), reads
    assert ev["after_change"][1][0] == 1, ev["after_change"]


@scen("OFFB-20_AC11", "given")
def _(c, u):
    new_p(c, u)
    u.logged_in("operator1")


@scen("OFFB-20_AC11", "when")
def _(c, u):
    s = u.cur
    s.page.goto(config.UI_URL + LIST_PATH + "?statuses=SUSPENDED&statuses=OFFBOARDING")
    s.wait_list()
    s.page.wait_for_timeout(500)


@scen("OFFB-20_AC11", "then")
def _(c, u):
    s = u.cur
    assert T("participants.filter.invalidDropped") in norm(s.page.locator("body").inner_text()), "no note about the unknown status"
    reads = [x[1] for x in s.requests if x[0] == "GET" and "/tier1/v2/participants?" in x[1]]
    assert reads and not any("SUSPENDED" in r for r in reads), reads
    assert "statuses=OFFBOARDING" in reads[-1], reads[-1]


# ====================================================================== OFFB-27
def forced_pending(c, u, w=None, who="operator1"):
    """A PENDING request for P through the API: a stopped attempt, then the request."""
    w = w or new_p(c, u, agent_contract={"kind": "none"})
    r = api.call("POST", f"/participants/{w.pid}/offboardings", user="operator1", body={"reason": DEFAULT_REASON})
    assert r.status_code == 201 and r.json()["result"] == "STOPPED", r.text[:300]
    r = api.call("POST", f"/participants/{w.pid}/forcedOffboardingRequests", user=who,
                 body={"reason": "The agent of the participant is gone, confirmed by letter."})
    assert r.status_code == 201, r.text[:300]
    w.req = r.json()
    return w


REQ_REASON = "The agent of the participant is gone, confirmed by letter."


@scen("OFFB-27_AC1", "given")
def _(c, u):
    u.logged_in("operator1")


@scen("OFFB-27_AC1", "when")
def _(c, u):
    s = u.cur
    wa = new_p(c, u, agent_contract={"kind": "none"})
    u.ta = run_attempt(u, s, wa)
    u.a_btn = s.dialog().get_by_role("button", name=T("offb.result.requestForced"), exact=True).count()
    u.a_close = s.dialog().get_by_role("button", name=T("offb.result.close"), exact=True).count()
    s.close_dialog()
    wb = new_p(c, u, counts=(1, 0))
    u.tb = run_attempt(u, s, wb)
    u.b_btn = s.dialog().get_by_role("button", name=T("offb.result.requestForced"), exact=True).count()


@scen("OFFB-27_AC1", "then")
def _(c, u):
    assert u.a_btn == 1 and u.a_close == 1, u.ta
    assert u.b_btn == 0, u.tb


def to_request_dialog(c, u, s, w):
    run_attempt(u, s, w)
    s.dialog().get_by_role("button", name=T("offb.result.requestForced"), exact=True).click()
    s.dialog().get_by_role("heading", name=T("offb.forced.request.title", **orgp(w))).wait_for()


@scen("OFFB-27_AC2", "given")
def _(c, u):
    w = new_p(c, u, agent_contract={"kind": "none"})
    s = u.logged_in("operator1")
    to_request_dialog(c, u, s, w)
    u.w = w


@scen("OFFB-27_AC2", "when")
def _(c, u):
    u.cur.dialog().wait_for()
    u.texts = u.cur.dialog_text()


FORCED_PATH = r"/forcedOffboardingRequests$"


@scen("OFFB-27_AC2", "then")
def _(c, u):
    s, w = u.cur, u.w
    has(u.texts, T("offb.forced.request.title", **orgp(w)), T("offb.forced.request.fourEyes"),
        T("offb.forced.request.reason.label"), T("offb.forced.request.reason.help"),
        check_line("ACTIVE_CONTRACTS", T("offb.result.outcome.NOT_POSSIBLE")))
    send = s.dialog().get_by_role("button", name=T("offb.forced.request.submit"), exact=True)
    assert send.is_disabled()
    s.fill_reason("too short")
    assert send.is_disabled()
    s.fill_reason(" " * 30)
    assert send.is_disabled()
    s.fill_reason("x" * 2001)
    assert send.is_disabled() or len(s.reason_field().input_value()) <= 2000, "Send request is enabled above 2000 characters"
    s.fill_reason(REQ_REASON)
    assert not send.is_disabled()
    m = s.mark()
    s.dialog().get_by_role("button", name=T("offb.confirm.cancel"), exact=True).click()
    s.dialog().wait_for(state="detached")
    s.page.wait_for_timeout(500)
    assert not s.calls("POST", FORCED_PATH), "Cancel sent a call"
    to_request_dialog(c, u, s, w)
    s.fill_reason(REQ_REASON)
    s.dialog().get_by_role("button", name=T("offb.forced.request.submit"), exact=True).click()
    s.dialog().get_by_role("heading", name=T("offb.forced.pending.heading")).wait_for()
    assert len(s.calls("POST", FORCED_PATH)) == 1
    t = s.dialog_text()
    assert re.search(r"waits for a second operator until \S+", t), t


@scen("OFFB-27_AC3", "given")
def _(c, u):
    u.w = forced_pending(c, u)


@scen("OFFB-27_AC3", "when")
def _(c, u):
    s = u.logged_in("operator1")
    s.open_detail(u.w)


@scen("OFFB-27_AC3", "then")
def _(c, u):
    s = u.cur
    assert T("participants.status.forcedPending") in norm(s.page.locator("body").inner_text())
    names = s.detail_buttons()
    assert T("participants.action.reviewForced") in names, names
    assert T("participants.action.offboard") not in names, names


def open_review(s, w):
    s.open_detail(w)
    s.action_button(s.page.get_by_role("main"), T("participants.action.reviewForced")).click()
    s.dialog().get_by_role("heading", name=T("offb.forced.review.title", **orgp(w))).wait_for()


@scen("OFFB-27_AC4", "given")
def _(c, u):
    first = forced_pending(c, u)
    u.w2 = forced_pending(c, u)
    u.w = first
    u.logged_in("operator2")
    open_review(u.cur, u.w)


@scen("OFFB-27_AC4", "when")
def _(c, u):
    u.cur.dialog().wait_for()
    u.texts = u.cur.dialog_text()


@scen("OFFB-27_AC4", "then")
def _(c, u):
    s, w = u.cur, u.w
    soft = []
    try:
        has(u.texts, "asked for a forced off-boarding on", REQ_REASON, "The request expires on")
        assert "{" not in u.texts, u.texts
    except AssertionError as e:
        soft.append(str(e))
    try:
        has(u.texts, check_line("ACTIVE_CONTRACTS", T("offb.result.outcome.NOT_POSSIBLE")))
    except AssertionError as e:
        soft.append("the review dialog does not show the checks that could not be performed: " + str(e)[:300])
    names = s.button_texts(s.dialog())
    for n in (T("offb.forced.review.confirm"), T("offb.forced.review.cancelRequest"), T("offb.result.close")):
        assert n in names, (n, names)
    m = s.mark()
    s.dialog().get_by_role("button", name=T("offb.result.close"), exact=True).click()
    s.dialog().wait_for(state="detached")
    s.page.wait_for_timeout(500)
    assert not [x for x in s.requests[m:] if x[0] == "POST"], "Close sent a call"
    open_review(s, w)
    rule = s.add_rule("POST", r"/forcedOffboardingRequests/[^/]+/confirmation$", "hold")
    s.dialog().get_by_role("button", name=T("offb.forced.review.confirm"), exact=True).click()
    assert s.wait_held(10)
    s.dialog().get_by_text(T("offb.running.title", **orgp(w))).first.wait_for()
    s.release()
    s.dialog().get_by_text(T("offb.result.forced.heading", **orgp(w))).wait_for(timeout=95000)
    assert len(s.calls("POST", r"/confirmation$")) == 1
    open_review(s, u.w2)
    s.dialog().get_by_role("button", name=T("offb.forced.review.cancelRequest"), exact=True).click()
    s.dialog().get_by_text(T("offb.forced.cancelled")).wait_for()
    assert len(s.calls("POST", r"/cancellation$")) == 1
    assert not soft, "\n".join(soft)


@scen("OFFB-27_AC5", "given")
def _(c, u):
    u.w = forced_pending(c, u)
    u.logged_in("operator1")
    open_review(u.cur, u.w)


@scen("OFFB-27_AC5", "when")
def _(c, u):
    u.cur.dialog().wait_for()


@scen("OFFB-27_AC5", "then")
def _(c, u):
    s = u.cur
    has(s.dialog_text(), T("offb.forced.review.ownRequest"))
    names = s.button_texts(s.dialog())
    assert T("offb.forced.review.confirm") not in names, names
    assert T("offb.forced.review.cancelRequest") in names and T("offb.result.close") in names, names


@scen("OFFB-27_AC6", "given")
def _(c, u):
    w = new_p(c, u, agent_contract={"kind": "none"}, users=1)
    u.w = forced_pending(c, u, w)
    u.logged_in("operator2")
    open_review(u.cur, u.w)


@scen("OFFB-27_AC6", "when")
def _(c, u):
    s = u.cur
    s.dialog().get_by_role("button", name=T("offb.forced.review.confirm"), exact=True).click()
    s.dialog().get_by_text(T("offb.result.forced.heading", **orgp(u.w))).wait_for(timeout=95000)


@scen("OFFB-27_AC6", "then")
def _(c, u):
    s, w = u.cur, u.w
    t = s.dialog_text()
    has(t, T("offb.result.forced.heading", **orgp(w)), T("offb.forced.reason", reason=REQ_REASON),
        "Requested by:", "Confirmed by:",
        check_line("ACTIVE_CONTRACTS", T("offb.result.outcome.NOT_POSSIBLE")),
        check_line("ACTIVE_RESOURCE_DESCRIPTIONS", T("offb.result.outcome.PASSED")),
        T("offb.result.revokedCredentials", revokedCredentials=1), T("offb.result.disabledAccounts", disabledAccounts=1),
        T("offb.result.notification.label"), T("offb.result.statusNow", status=status_text("OFFBOARDED")))
    assert "{" not in t, t
    s.close_dialog()
    got = wait_status(s, status_text("OFFBOARDED"))
    assert got == status_text("OFFBOARDED"), f"after Close the detail page shows {s.detail_status()!r}"


@scen("OFFB-27_AC7", "given")
def _(c, u):
    u.w = forced_pending(c, u)
    u.logged_in("operator2")
    open_review(u.cur, u.w)


@scen("OFFB-27_AC7", "when")
def _(c, u):
    s, w = u.cur, u.w
    u.cases = []
    conf = r"/forcedOffboardingRequests/[^/]+/confirmation$"
    canc = r"/forcedOffboardingRequests/[^/]+/cancellation$"
    for i, (label, path, btn, kind, key) in enumerate((
            ("confirm sameOperator", conf, "offb.forced.review.confirm", "sameOperator", "offb.error.sameOperator"),
            ("confirm invalidState", conf, "offb.forced.review.confirm", "invalidState", "offb.error.invalidState.forcedNotPending"),
            ("confirm resourceInUse", conf, "offb.forced.review.confirm", "resourceInUse", "offb.error.resourceInUse.forced"),
            ("cancel invalidState", canc, "offb.forced.review.cancelRequest", "invalidState", "offb.error.invalidState.forcedNotPending"))):
        if i:
            open_review(s, w)
        s.mock_problem("POST", path, 409, kind)
        before = len([x for x in s.requests if x[0] == "POST"])
        s.dialog().get_by_role("button", name=T(btn), exact=True).click()
        s.dialog().get_by_text(T("offb.error.heading")).wait_for()
        s.page.wait_for_timeout(2500)
        after = len([x for x in s.requests if x[0] == "POST"])
        u.cases.append((label, T(key, **orgp(w)), s.dialog_text(), after - before))
        s.close_dialog()


@scen("OFFB-27_AC7", "then")
def _(c, u):
    for label, expected, text, posts in u.cases:
        has(text, expected)
        assert posts == 1, (label, posts)
    # the status of P was read again (the detail page behind shows it)
    assert u.cur.detail_status()


# ====================================================================== accessibility (NFR-10)
def run_axe(s, name):
    from axe_playwright_python.sync_playwright import Axe
    opts = {"runOnly": {"type": "tag", "values": ["wcag2a", "wcag2aa", "wcag21a", "wcag21aa"]}, "resultTypes": ["violations"]}
    res = Axe().run(s.page, options=opts)
    import os
    os.makedirs("reports", exist_ok=True)
    json.dump(res.response, open(f"reports/a11y-{name}.json", "w"), indent=1)
    v = res.response.get("violations", [])
    summary = [f"{x['id']} ({x.get('impact')}): {x['help']} [{len(x['nodes'])} nodes] e.g. {x['nodes'][0]['html'][:120]!r}" for x in v]
    return summary


@scen("a11y-list", "given")
def _(c, u):
    three_statuses(c, u)
    u.logged_in("operator1").open_list()


@scen("a11y-list", "when")
def _(c, u):
    u.found = run_axe(u.cur, "list")


@scen("a11y-detail", "given")
def _(c, u):
    w = new_p(c, u)
    u.logged_in("operator1").open_detail(w)


@scen("a11y-detail", "when")
def _(c, u):
    u.found = run_axe(u.cur, "detail")


@scen("a11y-dialog", "given")
def _(c, u):
    w = new_p(c, u)
    s = u.logged_in("operator1")
    open_confirm(u, s, w)
    s.fill_reason()


@scen("a11y-dialog", "when")
def _(c, u):
    u.found = run_axe(u.cur, "dialog")


for k in ("a11y-list", "a11y-detail", "a11y-dialog"):
    @scen(k, "then")
    def _(c, u):
        assert not u.found, "WCAG 2.1 AA violations:\n" + "\n".join(u.found)
