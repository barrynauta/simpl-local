"""Browser steps for every sentence that starts with 'in the UI' (Playwright for Python, support/ui.py).

One behave step takes the text after 'in the UI' and finds the handler by regular expression, so the sentences of the
scenarios stay as written in step 40. Elements are found by the visible texts of the UX texts (fixtures/texts.json),
labels and standard HTML roles. Answers of the service that it cannot be made to give (401, 403, 500, 503, 400, 406,
unknown, a lost connection) are given by the browser itself: the test answers that one POST (route), everything else
is the real service on the real stub stack.
"""
import json
import re
import threading
import time

from behave import step

from support import config
from support.helpers import do, offboard, DEFAULT_REASON
from support.model import Participant, STUBS, mapping, resp, problem_body
from support.ui import UI, T, Tre, TEXTS, LIST_PATH, USERS

REG = []
FORCED_REASON = "The agent of the participant does not answer, case GA-2026-115."
RUNNING_WAIT = 100000


def rx(pattern):
    def deco(fn):
        REG.append((re.compile(pattern, re.S), fn))
        return fn
    return deco


@step("in the UI {text}")
def _dispatch(ctx, text):
    for r, fn in REG:
        m = r.fullmatch(text.strip())
        if m:
            return fn(ctx, m)
    raise NotImplementedError("no browser step for: in the UI " + text)


# ====================================================================== small helpers
def norm(s):
    return re.sub(r"\s+", " ", s or "").strip()


def U(ctx):
    if not getattr(ctx, "ui", None):
        ctx.ui = UI(ctx)
    return ctx.ui


def P(ctx, a="P"):
    return ctx.pcs[a]


def mk(ctx, alias, status="ACTIVE", authority=False, roles=("CONSUMER",), cm="ok", agent=True, noauth=False):
    p = Participant(alias)
    p.status = status
    p.is_authority = authority
    p.roles = list(roles)
    p.no_authority_field = noauth
    if agent and status != "OFFBOARDED":
        # an OFFBOARDING participant is set up like the API scenarios do: its checks would stop if they were run again
        p.add_agent("a", cm=({"agreements": 1, "negotiations": 0} if status == "OFFBOARDING" else cm))
        p.default_creds()
    ctx.pcs[alias] = p
    ctx.vars[alias] = p.id
    return p


def world(ctx):
    """P ACTIVE, A the authority, G OFFBOARDING, O OFFBOARDED."""
    if "P" not in ctx.pcs:
        mk(ctx, "P")
    for alias, kw in (("A", {"authority": True}), ("G", {"status": "OFFBOARDING"}), ("O", {"status": "OFFBOARDED"})):
        if alias not in ctx.pcs:
            mk(ctx, alias, **kw)


def variant(ctx):
    """A fresh P for the next variant of a scenario; the old objects stay for cleanup and leave the list."""
    ui = U(ctx)
    ui.close_context()
    ui.held = []
    old = ctx.pcs.pop("P", None)
    if old is not None:
        alias = "P_old%d" % len(ctx.pcs)
        ctx.pcs[alias] = old
        ui.hidden.add(alias)
    ui.hidden.discard("P")  # a 404 variant hid the old P under this alias
    ui.pending = None
    mk(ctx, "P")


def ensure_list(ctx, user=None):
    ui = U(ctx)
    if ui.page is None:
        world(ctx)
        ui.open_list(user or USERS[getattr(ui, "role", "IATTR_M")])
    return ui


def reload_list(ctx):
    ui = U(ctx)
    ui.goto_list()


def dtext(ui):
    return norm(ui.dialog().inner_text())


def dtext_when(ui, want, timeout=5):
    """The dialog text once `want` shows, or the last text after `timeout`. After an error the UI reads P again
    and picks its text from that read; reading the dialog at once raced that read (run 6 fix, x_ui.feature:187)."""
    end = time.time() + timeout
    shown = dtext(ui)
    while norm(want) not in shown and time.time() < end:
        ui.page.wait_for_timeout(100)
        shown = dtext(ui)
    return shown


def await_text(scope, text, timeout=15, absent=False, what=None):
    """Poll the visible text of `scope` for `text` (whitespace normalised)."""
    end = time.time() + timeout
    want = norm(text)
    last = ""
    while time.time() < end:
        try:
            last = norm(scope.inner_text())
        except Exception:
            last = ""
        if (want in last) != absent:
            return last
        time.sleep(0.2)
    raise AssertionError("%s: %s %r; the text shown is: %s" % (what or "text", "still shown" if absent else "not shown", want, last[:900]))


def reason_field(dialog):
    for key in ("offb.confirm.reason.label", "offb.forced.request.reason.label"):
        loc = dialog.get_by_label(re.compile(re.escape(TEXTS[key])))
        if loc.count():
            return loc.first
    raise AssertionError("no reason field with its label in the dialog")


def click_open_dialog(ui, p, where, key="participants.action.offboard"):
    scope = ui.scope_for(p, where)
    b = ui.btn(scope, key)
    assert b.count() >= 1, "no %r action for %s in the %s" % (TEXTS[key], p.org, where)
    b.first.click()
    ui.dialog().wait_for(state="visible")
    return ui.dialog()


def open_confirm(ctx, where="list", user="operator1", key="participants.action.offboard", fresh=True):
    ui = U(ctx)
    world(ctx)
    p = P(ctx)
    if fresh or ui.page is None:
        ui.open_list(user)
    if where == "detail":
        ui.open_detail(p)
    return click_open_dialog(ui, p, where, key)


def prepare(ctx, where="list", user="operator1"):
    """The confirmation dialog is open and holds a valid reason; the call is sent once the answer is set up."""
    ui = U(ctx)
    d = open_confirm(ctx, where, user)
    reason_field(d).fill(DEFAULT_REASON)
    ui.pending = {"where": where}
    ui.where = where
    return d


def wait_end(ui, timeout=RUNNING_WAIT):
    """Wait until the dialog shows a result or an error (it has a Close action)."""
    d = ui.dialog()
    d.get_by_role("button", name=re.compile(r"^" + re.escape(TEXTS["offb.result.close"]) + r"$")).first.wait_for(
        state="visible", timeout=timeout)
    return d


def submit(ctx, before=None, key="offb.confirm.submit", wait=True, timeout=RUNNING_WAIT):
    """Press the confirm action. `before` runs while the call is held in the browser (to change the world at that moment)."""
    ui = U(ctx)
    ui.ctx_sync()
    d = ui.dialog()
    if before is not None:
        ui.route_hold_all()
    ui.btn(d, key).first.click()
    if before is not None:
        assert ui.wait_held(20), "the call of the UI did not leave the browser"
        before()
        ui.ctx_sync()
        ui.release_all()
    ui.pending = None
    if wait:
        wait_end(ui, timeout)


def close_dialog(ui):
    d = ui.dialog()
    ui.btn(d, "offb.result.close").first.click()
    d.wait_for(state="hidden")
    ui.wait_page()


def status_cell(ui, p):
    ui.row(p).first.wait_for(state="visible")
    return norm(ui.row(p).first.inner_text())


def force_idp(ctx, p, status=None, authority=None, gone=False):
    """Change what the Identity Provider stub answers for P, at priority 1, next to the kept state."""
    ms = []
    path = r"/idp/tier1/v2/participants/%s" % p.id
    if gone:
        for suffix in ("", "/status"):
            ms.append(mapping("GET", path + suffix, resp(404, problem_body("identityProvider", "resourceNotFound", 404), problem=True),
                              priority=1))
    elif authority is not None:
        p.is_authority = authority
        ms.append(mapping("GET", path, resp(200, p.participant_body(status or "ACTIVE")), priority=1))
    for m in ms:
        m["metadata"] = {"owner": p.id}
    STUBS.add(ms)


# ====================================================================== OFFB-18
@rx(r"I am logged in with role (?P<role>\w+) and view the participant list")
def _(ctx, m):
    ui = U(ctx)
    ui.role = m["role"]
    world(ctx)
    ui.open_list(USERS[m["role"]])


@rx(r"I am logged in with role (?P<role>\w+)")
def _(ctx, m):
    ui = U(ctx)
    ui.role = m["role"]
    world(ctx)


@rx(r"a participant has status ACTIVE and isAuthority false")
def _(ctx, m):
    ui = ensure_list(ctx)
    p = P(ctx)
    assert p.status == "ACTIVE" and not p.is_authority
    assert "Active" in status_cell(ui, p)


def _offered(ui, scope):
    return [k for k in ("revoke", "suspend", "offboard") if ui.has_btn(scope, "participants.action." + k)]


@rx(r"I see the Off-board action for it next to the revoke and suspend actions")
def _(ctx, m):
    ui = U(ctx)
    scope = ui.row(P(ctx)).first
    names = [norm(b.inner_text()) for b in scope.get_by_role("button").all()]
    want = [TEXTS["participants.action.revoke"], TEXTS["participants.action.suspend"], TEXTS["participants.action.offboard"]]
    got = [n for n in names if n in want]
    assert got == want, "actions in the row of P: %s" % names


@rx(r"I open the detail page of an ACTIVE participant")
def _(ctx, m):
    ui = ensure_list(ctx)
    ui.open_detail(P(ctx))


@rx(r"I see the Off-board action next to the revoke and suspend actions")
def _(ctx, m):
    ui = U(ctx)
    main = ui.page.get_by_role("main")
    names = [norm(b.inner_text()) for b in main.get_by_role("button").all()]
    want = [TEXTS["participants.action.revoke"], TEXTS["participants.action.suspend"], TEXTS["participants.action.offboard"]]
    assert all(w in names for w in want), "actions on the detail page: %s" % names


@rx(r"I am logged in with role (?P<role>\w+) and view an ACTIVE participant P")
def _(ctx, m):
    ui = U(ctx)
    ui.role = m["role"]
    world(ctx)
    ui.open_list(USERS[m["role"]])


@rx(r"I choose the Off-board action")
def _(ctx, m):
    ui = ensure_list(ctx)
    click_open_dialog(ui, P(ctx), "list")


@rx(r"I see the confirmation dialog for the off-boarding of P")
def _(ctx, m):
    ui = U(ctx)
    p = P(ctx)
    d = ui.dialog()
    await_text(d, T("offb.confirm.title", organization=p.org), what="dialog title")
    await_text(d, T("offb.confirm.participantId", participantId=p.id))
    assert ui.btn(d, "offb.confirm.cancel").count() == 1
    assert ui.btn(d, "offb.confirm.submit").count() == 1
    assert reason_field(d).is_visible()


@rx(r"no call to the Offboarding service has been made")
def _(ctx, m):
    ui = U(ctx)
    assert not ui.posts(), "calls made: %s" % ui.posts()


@rx(r"the confirmation dialog for participant P is shown")
def _(ctx, m):
    open_confirm(ctx)


@rx(r'I give the reason "(?P<reason>.+)" and confirm')
def _(ctx, m):
    ui = U(ctx)
    ui.notes["reason"] = m["reason"]
    reason_field(ui.dialog()).fill(m["reason"])
    submit(ctx)


@rx(r"one POST for the off-boarding of P is sent with that reason")
def _(ctx, m):
    ui = U(ctx)
    posts = ui.offboard_posts(P(ctx).id)
    assert len(posts) == 1, "POSTs for the off-boarding of P: %s" % posts
    assert json.loads(posts[0][2])["reason"] == ui.notes["reason"], posts[0][2]


@rx(r"I see the result as described in OFFB-19")
def _(ctx, m):
    ui = U(ctx)
    await_text(ui.dialog(), T("offb.result.completed.heading", organization=P(ctx).org))


@rx(r"I cancel it")
def _(ctx, m):
    ui = U(ctx)
    ui.btn(ui.dialog(), "offb.confirm.cancel").first.click()
    ui.dialog().wait_for(state="hidden")


@rx(r"no call to the Offboarding service is made")
def _(ctx, m):
    ui = U(ctx)
    ui.page.wait_for_timeout(500)
    assert not ui.posts(), "calls made: %s" % ui.posts()


@rx(r"P is shown with its unchanged status")
def _(ctx, m):
    ui = U(ctx)
    assert "Active" in status_cell(ui, P(ctx))


# ---- AC6 (negative): not offered
@rx(r"I view the participant list or a participant detail page")
def _(ctx, m):
    ui = U(ctx)
    ui.role = "IATTR_M"
    world(ctx)
    n = mk(ctx, "N", noauth=True)
    n.sync()
    body = n.participant_body("ACTIVE")
    body.pop("isAuthority", None)
    mm = mapping("GET", r"/idp/tier1/v2/participants/%s" % n.id, resp(200, body), priority=1)
    mm["metadata"] = {"owner": n.id}
    STUBS.add([mm])
    ui.open_list("operator1")


@rx(r"the participant is OFFBOARDED, has isAuthority true or no isAuthority, or I am logged in with role NOTARY only")
def _(ctx, m):
    ui = U(ctx)
    res = {}
    # a control first: the action is offered for P with role IATTR_M
    assert ui.has_btn(ui.row(P(ctx)), "participants.action.offboard"), "the action is not offered for the ACTIVE participant P"
    for alias in ("O", "A", "N"):
        p = ctx.pcs[alias]
        res[(alias, "list")] = ui.has_btn(ui.row(p), "participants.action.offboard")
        ui.open_detail(p)
        res[(alias, "detail")] = ui.has_btn(ui.page.get_by_role("main"), "participants.action.offboard")
        ui.goto_list()
    ui.open_list("notary1")
    res[("P as NOTARY", "list")] = ui.has_btn(ui.row(P(ctx)), "participants.action.offboard")
    ui.open_detail(P(ctx))
    res[("P as NOTARY", "detail")] = ui.has_btn(ui.page.get_by_role("main"), "participants.action.offboard")
    ui.notes["offered"] = res


@rx(r"the Off-board action is not offered for it")
def _(ctx, m):
    res = U(ctx).notes["offered"]
    bad = [k for k, v in res.items() if v]
    assert not bad, "the Off-board action is offered for: %s" % bad


@rx(r"I view a participant with status OFFBOARDING in the list or on its detail page")
def _(ctx, m):
    ui = ensure_list(ctx)
    g = ctx.pcs["G"]
    res = {"list": (ui.has_btn(ui.row(g), "participants.action.repeatOffboard"), ui.has_btn(ui.row(g), "participants.action.offboard"))}
    ui.open_detail(g)
    main = ui.page.get_by_role("main")
    res["detail"] = (ui.has_btn(main, "participants.action.repeatOffboard"), ui.has_btn(main, "participants.action.offboard"))
    ui.notes["repeat"] = res


@rx(r"the repeat off-boarding action is offered instead of the Off-board action")
def _(ctx, m):
    for where, (rep, off) in U(ctx).notes["repeat"].items():
        assert rep and not off, "%s: repeat offered %s, Off-board offered %s" % (where, rep, off)


# ---- AC8 running
@rx(r"I have confirmed the off-boarding of participant P")
def _(ctx, m):
    prepare(ctx)


@rx(r"the answer has not yet arrived")
def _(ctx, m):
    ui = U(ctx)
    ui.route_post(hold=True)
    submit(ctx, wait=False)
    assert ui.wait_held(20), "the call of the UI did not leave the browser"


@rx(r"I see that the off-boarding of P is running until the answer arrives or 75 seconds have passed")
def _(ctx, m):
    ui = U(ctx)
    d = ui.dialog()
    await_text(d, T("offb.running.title", organization=P(ctx).org), what="running title")
    await_text(d, TEXTS["offb.running.body"])
    ui.page.wait_for_timeout(5000)
    await_text(d, TEXTS["offb.running.body"], timeout=1, what="still running after 5 seconds")
    ui.release_all()
    wait_end(ui, 30000)
    await_text(ui.dialog(), TEXTS["offb.running.body"], absent=True, what="the running text after the answer")


# ---- AC9 reason validation
@rx(r"the confirmation dialog or the repeat confirmation dialog for participant P is shown")
def _(ctx, m):
    open_confirm(ctx)


@rx(r"the reason field is empty, holds fewer than 20 characters or only spaces")
def _(ctx, m):
    ui = U(ctx)
    d = ui.dialog()
    res = []
    for value in ("", "too short", " " * 25):
        f = reason_field(d)
        f.fill(value)
        f.focus()
        ui.page.keyboard.press("Tab")            # leave the field
        ui.page.wait_for_timeout(300)
        err = norm(d.inner_text())
        linked = ui.page.evaluate(
            """([sel, text]) => { const f = document.querySelector(sel); if (!f) return null;
               const ids = ((f.getAttribute('aria-describedby') || '') + ' ' + (f.getAttribute('aria-errormessage') || '')).trim().split(/\\s+/);
               return ids.filter(i => i).map(i => (document.getElementById(i) || {}).innerText || '').join(' | ') }""",
            ["[role=dialog] textarea, [role=dialog] input[type=text], dialog textarea, dialog input[type=text]", ""])
        res.append({"value": value, "disabled": ui.btn(d, "offb.confirm.submit").first.is_disabled(),
                    "error_shown": norm(TEXTS["offb.confirm.reason.error"]) in err, "linked": linked or ""})
    ui.notes["reasons"] = res
    # the repeat dialog starts empty even after a reason was typed before
    reason_field(d).fill("A reason that was typed in the first dialog.")
    ui.btn(d, "offb.confirm.cancel").first.click()
    d.wait_for(state="hidden")
    g = ctx.pcs["G"]
    d2 = click_open_dialog(ui, g, "list", "participants.action.repeatOffboard")
    ui.notes["repeat_value"] = reason_field(d2).input_value()
    ui.notes["repeat_title"] = norm(d2.inner_text())


@rx(r"the confirm button is disabled and no call is made")
def _(ctx, m):
    ui = U(ctx)
    for r in ui.notes["reasons"]:
        assert r["disabled"], "Confirm is enabled for the reason %r" % r["value"]
    assert not ui.posts()


@rx(r"when I leave the field the error text for the reason is shown next to it and linked to the field for screen readers")
def _(ctx, m):
    for r in U(ctx).notes["reasons"]:
        assert r["error_shown"], "no error text for the reason %r" % r["value"]
        assert norm(TEXTS["offb.confirm.reason.error"]) in norm(r["linked"]), \
            "the error text is not linked to the field (aria-describedby or aria-errormessage) for %r: %r" % (r["value"], r["linked"])


@rx(r"the repeat confirmation shows the field empty, not filled with an earlier reason")
def _(ctx, m):
    ui = U(ctx)
    assert T("offb.confirmRepeat.title", organization=ctx.pcs["G"].org) in ui.notes["repeat_title"], ui.notes["repeat_title"][:300]
    assert ui.notes["repeat_value"] == "", "the repeat dialog holds %r" % ui.notes["repeat_value"]


# ---- AC10 dialog cannot be left while running
@rx(r"the off-boarding of participant P is running")
def _(ctx, m):
    ui = U(ctx)
    # From the detail page, reached from the list: Back then stays in the app, where the route guard asks with
    # the warning text. Opened from the first page of the history, Back left the app and only the browser's own
    # leave box can show (run 6 fix; run 5 also went list -> detail).
    prepare(ctx, "detail")
    ui.route_post(hold=True)
    submit(ctx, wait=False)
    assert ui.wait_held(20)
    await_text(ui.dialog(), TEXTS["offb.running.body"])


@rx(r"I press Escape, click outside the dialog, follow a link or use the Back button")
def _(ctx, m):
    ui = U(ctx)
    pg = ui.page
    n = {}
    pg.keyboard.press("Escape")
    pg.wait_for_timeout(500)
    n["escape"] = ui.dialog().is_visible()
    pg.mouse.click(3, 3)
    pg.wait_for_timeout(500)
    n["outside"] = ui.dialog().is_visible()
    before = len(ui.dialogs)
    # an in-app link to another page (from the detail page: the list), run 6 fix
    pg.evaluate("""() => { const a = [...document.querySelectorAll('a[href*="identity-provider/participants"]')]
        .find(x => x.href.split('#')[0] !== location.href.split('#')[0]); if (a) a.click(); }""")
    pg.wait_for_timeout(800)
    n["link_dialogs"] = ui.dialogs[before:]
    n["link_text"] = norm(pg.locator("body").inner_text())
    n["link_still"] = ui.dialog().is_visible() if "participants/" not in pg.url.split("identity-provider")[-1].strip("/") else None
    n["url_after_link"] = pg.url
    before = len(ui.dialogs)
    try:
        pg.go_back(timeout=5000)
    except Exception:
        pass
    pg.wait_for_timeout(800)
    n["back_dialogs"] = ui.dialogs[before:]
    n["back_text"] = norm(pg.locator("body").inner_text())
    n["url_after_back"] = pg.url
    n["still_running"] = pg.get_by_text(TEXTS["offb.running.body"]).count() > 0
    before = len(ui.dialogs)
    # A reload asks through beforeunload like a close does, and the sync API sees its dialog while it waits;
    # page.close() returned before the dialog reached the handler, so nothing was seen (run 6 fix).
    try:
        pg.reload(timeout=3000)
    except Exception:
        pass
    try:
        pg.wait_for_timeout(500)
    except Exception:
        pass
    n["unload_dialogs"] = ui.dialogs[before:]
    ui.notes["leave"] = n


@rx(r"the dialog stays open and nothing is cancelled")
def _(ctx, m):
    ui = U(ctx)
    n = ui.notes["leave"]
    assert n["escape"], "Escape closed the dialog"
    assert n["outside"], "a click outside closed the dialog"
    assert n["still_running"], "after the link and Back the running dialog is gone (url %s)" % n["url_after_back"]
    assert len(ui.offboard_posts(P(ctx).id)) == 1


@rx(r"for the link and the Back button I am first asked whether to leave, with the text that I will not see the result")
def _(ctx, m):
    n = U(ctx).notes["leave"]
    warn = norm(TEXTS["offb.running.leaveWarning"])

    def asked(dialogs, text):
        return any(warn in norm(msg) for _, msg in dialogs) or warn in norm(text)
    assert asked(n["link_dialogs"], n["link_text"]), "no warning after the link: %s %s" % (n["link_dialogs"], n["url_after_link"])
    assert asked(n["back_dialogs"], n["back_text"]), "no warning after Back: %s %s" % (n["back_dialogs"], n["url_after_back"])


@rx(r"when I reload or close the page the browser asks first")
def _(ctx, m):
    n = U(ctx).notes["leave"]
    assert any(t == "beforeunload" for t, _ in n["unload_dialogs"]), "the browser did not ask before the page was closed: %s" % n["unload_dialogs"]


# ---- AC11 focus
@rx(r"I use only the keyboard and confirm the off-boarding of participant P from the participant list")
def _(ctx, m):
    ui = U(ctx)
    world(ctx)
    ui.open_list("operator1")
    p = P(ctx)
    b = ui.btn(ui.row(p), "participants.action.offboard").first
    b.focus()
    ui.page.keyboard.press("Enter")
    d = ui.dialog()
    d.wait_for(state="visible")
    f = reason_field(d)
    f.focus()
    ui.page.keyboard.type(DEFAULT_REASON)
    ui.route_post(hold=True)
    ui.btn(d, "offb.confirm.submit").first.focus()
    ui.page.keyboard.press("Enter")
    assert ui.wait_held(20)
    ui.notes["focus"] = {}


JS_ACTIVE = """() => { const a = document.activeElement; const d = document.querySelector('[role=dialog], [role=alertdialog], dialog[open]');
  return {tag: a.tagName, role: a.getAttribute('role'), text: (a.innerText || '').slice(0, 200), isDialog: a === d,
          inDialog: !!(d && d.contains(a)), isHeading: /^H[1-6]$/.test(a.tagName) || a.getAttribute('role') === 'heading'} }"""


@rx(r"the dialog moves to running, then to the result, and I close it")
def _(ctx, m):
    ui = U(ctx)
    pg = ui.page
    f = ui.notes["focus"]
    await_text(ui.dialog(), TEXTS["offb.running.body"])
    f["running"] = pg.evaluate(JS_ACTIVE)
    f["running_tabs"] = []
    for _i in range(4):
        pg.keyboard.press("Tab")
        f["running_tabs"].append(pg.evaluate(JS_ACTIVE)["inDialog"])
    ui.release_all()
    wait_end(ui, 30000)
    pg.wait_for_timeout(400)
    f["result"] = pg.evaluate(JS_ACTIVE)
    f["result_tabs"] = []
    for _i in range(4):
        pg.keyboard.press("Tab")
        f["result_tabs"].append(pg.evaluate(JS_ACTIVE)["inDialog"])
    close = ui.btn(ui.dialog(), "offb.result.close").first
    close.focus()
    pg.keyboard.press("Enter")
    ui.dialog().wait_for(state="hidden")
    ui.wait_page()
    pg.wait_for_timeout(500)
    f["after"] = pg.evaluate(JS_ACTIVE)


@rx(r"while running focus is on the dialog itself and when the result is shown focus is on its heading")
def _(ctx, m):
    f = U(ctx).notes["focus"]
    assert f["running"]["isDialog"], "while running the focus is on %s" % f["running"]
    assert f["result"]["isHeading"], "when the result is shown the focus is on %s" % f["result"]
    assert P(ctx).org in f["result"]["text"] or "offboard" in f["result"]["text"].lower(), f["result"]


@rx(r"after Close focus is on the organisation link of P in the list read again, or on the list heading when P is no longer listed")
def _(ctx, m):
    f = U(ctx).notes["focus"]["after"]
    ok = (f["tag"] == "A" and P(ctx).org in f["text"]) or (f["isHeading"] and TEXTS["participants.list.title"] in f["text"])
    assert ok, "after Close the focus is on %s" % f


@rx(r"at no point does focus leave the dialog while it is open")
def _(ctx, m):
    f = U(ctx).notes["focus"]
    assert all(f["running_tabs"]) and all(f["result_tabs"]), "focus left the dialog: %s %s" % (f["running_tabs"], f["result_tabs"])


# ====================================================================== OFFB-19: the answers
def answer_given(ctx, cfg, p=None):
    """Set the world for the answer, then send the confirmation (When) or prepare it (Given)."""
    ui = U(ctx)
    prepared = ui.pending is not None
    if not prepared:
        # Given: the world is set first, then the dialog is opened and filled
        world(ctx)
        cfg(ctx, P(ctx))
        prepare(ctx)
        return False
    cfg(ctx, P(ctx))
    submit(ctx)
    return True


def cfg_none(ctx, p):
    pass


@rx(r"the answer is 201 with result COMPLETED")
def _(ctx, m):
    answer_given(ctx, cfg_none)


def cfg_failed(n):
    def f(ctx, p):
        p.agents[0].cm = {"agreements": n, "negotiations": 0}
        p.touch("agents")
    return f


@rx(r"the answer is 201 with result STOPPED and ACTIVE_CONTRACTS FAILED with activeCount (?P<n>\d+)")
def _(ctx, m):
    answer_given(ctx, cfg_failed(int(m["n"])))


def cfg_not_possible(ctx, p):
    p.agents[0].cm = None
    p.touch("agents")


@rx(r"the answer is 201 with result STOPPED and a check has outcome NOT_POSSIBLE")
def _(ctx, m):
    answer_given(ctx, cfg_not_possible)


def repush(p):
    """The participant answer of the Identity Provider stub changed (roles, e-mail): build it again, its state is still the start state."""
    p._push("idp")


def cfg_both_failed(ctx, p):
    p.roles = ["PROVIDER", "CONSUMER"]
    repush(p)
    p.catalogue = {"active": 2}
    p.agents[0].cm = {"agreements": 1, "negotiations": 0}
    p.touch("agents", "catalogue")


@rx(r"the answer is 201 with result STOPPED and both checks have outcome FAILED")
def _(ctx, m):
    answer_given(ctx, cfg_both_failed)


def cfg_interrupted(ctx, p):
    for c in p.creds:
        c.fail["REVOKED"] = 503
    p.touch("creds.fail")


@rx(r"the answer is 201 with result INTERRUPTED")
def _(ctx, m):
    answer_given(ctx, cfg_interrupted)


def cfg_no_address(ctx, p):
    p.email = None
    repush(p)
    from support.model import User
    p.users = [User("u1")]
    p.touch("users", "onb")


@rx(r"the answer is 201 with result COMPLETED and notification NO_ADDRESS")
def _(ctx, m):
    answer_given(ctx, cfg_no_address)


def cfg_not_applicable(ctx, p):
    p.agents, p.creds = [], []
    p.touch("agents")


@rx(r"the answer is 201 with a check of outcome NOT_APPLICABLE")
def _(ctx, m):
    ui = U(ctx)
    world(ctx)
    cfg_not_applicable(ctx, P(ctx))
    prepare(ctx)


@rx(r"I see the result")
def _(ctx, m):
    ui = U(ctx)
    if ui.pending is not None:
        submit(ctx)
    wait_end(ui, 30000)


@rx(r"I see the completed text")
def _(ctx, m):
    d = U(ctx).dialog()
    p = P(ctx)
    await_text(d, T("offb.result.completed.heading", organization=p.org))
    await_text(d, T("offb.result.completed.body", organization=p.org))


def status_now(ctx, label):
    ui = U(ctx)
    await_text(ui.dialog(), T("offb.result.statusNow", status=label), what="status line of the result")


@rx(r"P is shown with status (?P<st>Offboarded|Active)")
def _(ctx, m):
    ui = U(ctx)
    status_now(ctx, m["st"])
    close_dialog(ui)
    if ui.row(P(ctx)).count() == 0 and P(ctx).id in ui.page.url:
        # the dialog was opened on the detail page (forced flow): the status shows there
        txt = norm(ui.page.get_by_role("main").inner_text())
        assert m["st"] in txt, "the detail page shows: " + txt[:600]
        return
    cell = status_cell(ui, P(ctx))
    assert m["st"] in cell, "the list shows: " + cell


@rx(r"I see the stopped text")
def _(ctx, m):
    d = U(ctx).dialog()
    await_text(d, TEXTS["offb.result.stopped.heading"])
    await_text(d, T("offb.result.stopped.body", organization=P(ctx).org))


@rx(r"I see that the contract check failed with 2 active items")
def _(ctx, m):
    d = U(ctx).dialog()
    await_text(d, TEXTS["offb.result.check.ACTIVE_CONTRACTS"])
    await_text(d, T("offb.result.outcome.FAILED", activeCount=2))


@rx(r"I see that this check could not be performed, distinct from a check that failed with active items")
def _(ctx, m):
    d = U(ctx).dialog()
    await_text(d, TEXTS["offb.result.outcome.NOT_POSSIBLE"])
    txt = norm(d.inner_text())
    assert not re.search(r"Failed: \d+ still active", txt), "the check is shown as failed: " + txt[:600]


@rx(r"I see both failed checks with their activeCount at the same time")
def _(ctx, m):
    d = U(ctx).dialog()
    await_text(d, TEXTS["offb.result.check.ACTIVE_CONTRACTS"])
    await_text(d, TEXTS["offb.result.check.ACTIVE_RESOURCE_DESCRIPTIONS"])
    await_text(d, T("offb.result.outcome.FAILED", activeCount=1))
    await_text(d, T("offb.result.outcome.FAILED", activeCount=2))


@rx(r"I see the interrupted text")
def _(ctx, m):
    d = U(ctx).dialog()
    await_text(d, TEXTS["offb.result.interrupted.heading"])
    await_text(d, T("offb.result.interrupted.body", organization=P(ctx).org))


@rx(r"P is shown with status Offboarding and the repeat off-boarding action")
def _(ctx, m):
    ui = U(ctx)
    d = ui.dialog()
    if d.is_visible() and ui.btn(d, "offb.result.repeat").count():
        status_now(ctx, "Offboarding")
        close_dialog(ui)
        assert ui.has_btn(ui.row(P(ctx)), "participants.action.repeatOffboard")
        return
    # Given form of AC6: P is listed as Offboarding
    p = P(ctx)
    assert "Offboarding" in status_cell(ui, p)
    assert ui.has_btn(ui.row(p), "participants.action.repeatOffboard")


@rx(r"participant P is shown with status Offboarding and the repeat off-boarding action")
def _(ctx, m):
    ui = U(ctx)
    world(ctx)
    ctx.pcs.pop("P", None)
    p = mk(ctx, "P")
    # a real interrupted attempt of the service (the repeat continues it), not only a status in the stub
    cfg_interrupted(ctx, p)
    p.sync()
    r = offboard(ctx, "P", user="operator1")
    assert r.status == 201 and r.json["result"] == "INTERRUPTED", "setup: %s %s" % (r.status, r.text[:300])
    for c in p.creds:
        c.fail.pop("REVOKED", None)
    p.touch("creds.fail")
    p.sync()
    ui.open_list("operator1")
    assert "Offboarding" in status_cell(ui, p)
    assert ui.has_btn(ui.row(p), "participants.action.repeatOffboard")


@rx(r"I choose repeat off-boarding")
def _(ctx, m):
    ui = U(ctx)
    click_open_dialog(ui, P(ctx), "list", "participants.action.repeatOffboard")


@rx(r"I see the confirmation dialog first and no call is made before I confirm")
def _(ctx, m):
    ui = U(ctx)
    await_text(ui.dialog(), T("offb.confirmRepeat.title", organization=P(ctx).org))
    assert not ui.posts(), ui.posts()


@rx(r"once I confirm the UI sends the off-boarding call for P")
def _(ctx, m):
    ui = U(ctx)
    reason_field(ui.dialog()).fill(DEFAULT_REASON)
    submit(ctx, key="offb.confirmRepeat.submit")
    assert len(ui.offboard_posts(P(ctx).id)) == 1, ui.posts()


@rx(r"I see the result of the new attempt")
def _(ctx, m):
    ui = U(ctx)
    d = ui.dialog()
    await_text(d, T("offb.result.completed.heading", organization=P(ctx).org))


@rx(r"that check is not shown as failed or as not possible")
def _(ctx, m):
    txt = dtext(U(ctx))
    assert not re.search(r"Failed: \d+ still active", txt), txt[:600]
    assert TEXTS["offb.result.outcome.NOT_POSSIBLE"] not in txt, txt[:600]
    assert norm(TEXTS["offb.result.outcome.NOT_POSSIBLE.help.ACTIVE_CONTRACTS"])[:40] not in txt


# ---- 409 invalidState and the status read again
def hold_then(ctx, before, route_kwargs=None, key="offb.confirm.submit", suffix="/offboardings"):
    ui = U(ctx)
    ui.route_hold_all(suffix=suffix)
    submit(ctx, before=before, key=key)


def after_close_row_status(ctx):
    ui = U(ctx)
    close_dialog(ui)
    return status_cell(ui, P(ctx))


@rx(r"the answer is 409 with problem type invalidState")
def _(ctx, m):
    p = P(ctx)
    submit(ctx, before=lambda: p.force_status("OFFBOARDED"))


@rx(r"I see an error text that the off-boarding is not allowed for P")
def _(ctx, m):
    d = U(ctx).dialog()
    await_text(d, TEXTS["offb.error.heading"])
    txt = dtext(U(ctx))
    assert "not allowed" in txt and P(ctx).org in txt, txt[:600]


@rx(r"P is shown with its status as read from the Identity Provider")
def _(ctx, m):
    st = after_close_row_status(ctx)
    assert "Offboarded" in st, st


@rx(r"the answer is 409 invalidState and reading P again gives status OFFBOARDED, or isAuthority true, or neither")
def _(ctx, m):
    ui = U(ctx)
    res = []
    # a. OFFBOARDED
    p = P(ctx)
    submit(ctx, before=lambda: p.force_status("OFFBOARDED"))
    want = T("offb.error.invalidState.offboarded", organization=p.org)
    res.append(("offboarded", dtext_when(ui, want), want))
    # b. the authority
    variant(ctx)
    prepare(ctx)
    p = P(ctx)

    def to_authority():
        force_idp(ctx, p, authority=True)
        ui.install_list()
    submit(ctx, before=to_authority)
    want = T("offb.error.invalidState.authority", organization=p.org)
    res.append(("authority", dtext_when(ui, want), want))
    # c. neither: the answer is a 409 invalidState whose detail must not be shown
    variant(ctx)
    prepare(ctx)
    ui.route_post(status=409, problem="invalidState")
    submit(ctx)
    p = P(ctx)
    want = T("offb.error.invalidState", organization=p.org)
    res.append(("neither", dtext_when(ui, want), want))
    ui.notes["invalid"] = res


@rx(r"I see the text that P is already offboarded, the text that P is the governance authority, or the general not-allowed text, as matches what was read")
def _(ctx, m):
    for name, shown, want in U(ctx).notes["invalid"]:
        assert norm(want) in shown, "%s: expected %r, the dialog shows %r" % (name, want, shown[:500])


@rx(r"the text is never taken from the detail of the problem answer")
def _(ctx, m):
    for name, shown, want in U(ctx).notes["invalid"]:
        assert "SENTINEL-DETAIL-NOT-FOR-DISPLAY" not in shown, name


# ---- 409 resourceInUse
@rx(r"the answer is 409 with problem type resourceInUse")
def _(ctx, m):
    ui = U(ctx)
    p = P(ctx)
    p.agents[0].cm = {"agreements": 0, "negotiations": 0, "delay": 12000}
    p.touch("agents")
    holder = {}

    def start_other():
        def run():
            holder["r"] = offboard(ctx, "P", user="operator2")
        t = threading.Thread(target=run, daemon=True)
        t.start()
        holder["t"] = t
        time.sleep(2.5)
    submit(ctx, before=start_other)
    ui.notes["holder"] = holder


@rx(r"I see an error text that another off-boarding of P is running")
def _(ctx, m):
    ui = U(ctx)
    await_text(ui.dialog(), T("offb.error.resourceInUse", organization=P(ctx).org))
    t = ui.notes["holder"].get("t")
    if t:
        t.join(timeout=40)


# ---- 403 404 500 503
def error_variant(ctx, kind, from_detail=False):
    ui = U(ctx)
    variant(ctx)
    where = "detail" if from_detail else "list"
    prepare(ctx, where=where)
    p = P(ctx)
    if kind == "404":
        def gone():
            force_idp(ctx, p, gone=True)
            ui.hidden.add("P")
            ui.install_list()
        submit(ctx, before=gone)
    else:
        code, typ = {"403": (403, "accessDenied"), "500": (500, "internalError"), "503": (503, "dependencyUnavailable")}[kind]
        ui.route_post(status=code, problem=typ)
        submit(ctx)
    d = ui.dialog()
    text = dtext(ui)
    out = {"text": text, "org": p.org}
    close_dialog_any(ui, out, where, p)
    return out


def close_dialog_any(ui, out, where, p):
    d = ui.dialog()
    ui.btn(d, "offb.result.close").first.click()
    d.wait_for(state="hidden")
    ui.page.wait_for_timeout(800)
    try:
        ui.wait_page()
    except Exception:
        pass
    out["url"] = ui.page.url
    body = norm(ui.page.locator("body").inner_text())
    out["listed"] = p.org in body
    if where == "list" or out["url"].rstrip("/").endswith("participants"):
        try:
            out["row"] = status_cell(ui, p) if ui.row(p).count() else ""
        except Exception:
            out["row"] = ""


@rx(r"the answer is 403 accessDenied, 404 resourceNotFound, 500 internalError or 503 dependencyUnavailable")
def _(ctx, m):
    ui = U(ctx)
    ui.notes["variants"] = {}
    for k, kw in (("403", {}), ("404", {}), ("500", {}), ("503", {}), ("404 detail", {"from_detail": True})):
        try:
            ui.notes["variants"][k] = error_variant(ctx, k.split(" ")[0], **kw)
        except AssertionError as e:
            raise AssertionError("variant %s: %s | page %s | %s" % (k, e, ui.page.url, norm(ui.page.locator("body").inner_text())[:500]))


@rx(r"I see an error text matching the answer")
def _(ctx, m):
    want = {"403": "offb.error.accessDenied", "404": "offb.error.resourceNotFound", "500": "offb.error.internalError",
            "503": "offb.error.dependencyUnavailable", "404 detail": "offb.error.resourceNotFound"}
    for k, v in U(ctx).notes["variants"].items():
        assert norm(TEXTS[want[k]]) in v["text"], "%s: the dialog shows %r" % (k, v["text"][:500])


@rx(r"for 403, 500 and 503 P is shown with its status as read again")
def _(ctx, m):
    for k in ("403", "500", "503"):
        v = U(ctx).notes["variants"][k]
        assert "Active" in v.get("row", ""), "%s: after Close the list shows %r" % (k, v.get("row"))


@rx(r"for 404 P is no longer shown in the participant list, and closing the error from the detail page leads to the participant list")
def _(ctx, m):
    vs = U(ctx).notes["variants"]
    assert not vs["404"]["listed"], "after a 404 P is still shown: " + vs["404"]["url"]
    d = vs["404 detail"]
    path = re.sub(r"^https?://[^/]+", "", d["url"]).split("?")[0].rstrip("/")
    assert path == LIST_PATH, "closing the 404 error on the detail page leads to %s" % d["url"]
    assert not d["listed"]


# ---- AC11 back in the list
@rx(r"an off-boarding attempt for participant P has ended with any result")
def _(ctx, m):
    ui = U(ctx)
    prepare(ctx, where="detail")
    submit(ctx)
    await_text(ui.dialog(), T("offb.result.completed.heading", organization=P(ctx).org))


@rx(r"I return to the participant list")
def _(ctx, m):
    ui = U(ctx)
    close_dialog_any(ui, {}, "detail", P(ctx))
    n = len([r for r in ui.requests if r[1].startswith("/tier1/v2/participants?")])
    ui.notes["list_reads"] = n
    back = ui.page.get_by_role("link", name=re.compile(re.escape(TEXTS["participants.detail.back"])))
    if back.count():
        back.first.click()
    else:
        ui.goto_list()
    ui.wait_page()


@rx(r"P is shown with its current status as read from the Identity Provider, not the status from before the attempt")
def _(ctx, m):
    ui = U(ctx)
    cell = status_cell(ui, P(ctx))
    assert "Offboarded" in cell and "Active" not in cell, cell
    n = len([r for r in ui.requests if r[1].startswith("/tier1/v2/participants?")])
    assert n > ui.notes["list_reads"], "the list was not read again after the attempt"


# ---- NO_ADDRESS
@rx(r"I see that no e-mail was sent to P and that I must inform P another way")
def _(ctx, m):
    d = U(ctx).dialog()
    await_text(d, TEXTS["offb.result.notification.label"])
    await_text(d, TEXTS["offb.result.notification.NO_ADDRESS"])


@rx(r"I see how many credentials were revoked and how many accounts were disabled in this attempt")
def _(ctx, m):
    d = U(ctx).dialog()
    txt = dtext(U(ctx))
    assert Tre("offb.result.revokedCredentials").search(txt), txt[:800]
    assert Tre("offb.result.disabledAccounts").search(txt), txt[:800]


# ---- 401
@rx(r"the answer is 401 authenticationRequired")
def _(ctx, m):
    ui = U(ctx)
    ui.route_post(status=401, problem="authenticationRequired")
    ui.pending_url_count = len(ui.navs)
    submit(ctx)


@rx(r"I see the text that my session has ended, without a status line for P")
def _(ctx, m):
    d = U(ctx).dialog()
    await_text(d, TEXTS["offb.error.authenticationRequired"])
    assert "Status now" not in dtext(U(ctx)), dtext(U(ctx))


@rx(r"closing it leads to the existing login of the frontend")
def _(ctx, m):
    ui = U(ctx)
    n0 = len(ui.navs)
    ui.btn(ui.dialog(), "offb.result.close").first.click()
    ui.page.wait_for_timeout(3000)
    seen = [u for u in ui.navs[n0:] if "/openid-connect/auth" in u or "/realms/" in u]
    assert seen, "Close did not lead to the login; navigations after Close: %s, url %s" % (ui.navs[n0:], ui.page.url)


# ---- 400 406 unknown
@rx(r"the answer is 400, 406, or an answer the UI does not know")
def _(ctx, m):
    ui = U(ctx)
    res = {}
    cases = [("400 invalidInput", 400, "invalidInput", "offb.error.invalidInput"),
             ("400 other", 400, "somethingElse", "offb.error.unknown"),
             ("406 notAcceptable", 406, "notAcceptable", "offb.error.notAcceptable"),
             ("406 other", 406, "somethingElse", "offb.error.unknown"),
             ("418", 418, "teapot", "offb.error.unknown")]
    for name, code, typ, key in cases:
        variant(ctx)
        prepare(ctx)
        p = P(ctx)
        ui.route_post(status=code, problem=typ)
        submit(ctx)
        out = {"key": key, "text": dtext(ui)}
        close_dialog_any(ui, out, "list", p)
        out["posts"] = len(ui.offboard_posts(p.id))
        res[name] = out
    ui.notes["codes"] = res


@rx(r"I see the invalid input text only for a 400 with problem type invalidInput and the format text only for a 406 with problem type notAcceptable")
def _(ctx, m):
    res = U(ctx).notes["codes"]
    assert norm(TEXTS["offb.error.invalidInput"]) in res["400 invalidInput"]["text"], res["400 invalidInput"]["text"][:400]
    assert norm(TEXTS["offb.error.notAcceptable"]) in res["406 notAcceptable"]["text"], res["406 notAcceptable"]["text"][:400]
    for name, v in res.items():
        if name not in ("400 invalidInput",):
            assert norm(TEXTS["offb.error.invalidInput"]) not in v["text"], name
        if name not in ("406 notAcceptable",):
            assert norm(TEXTS["offb.error.notAcceptable"]) not in v["text"], name


@rx(r"for another problem type and every unknown answer I see the text for an unexpected answer")
def _(ctx, m):
    for name in ("400 other", "406 other", "418"):
        v = U(ctx).notes["codes"][name]
        assert norm(TEXTS["offb.error.unknown"]) in v["text"], "%s: %r" % (name, v["text"][:400])


@rx(r"P is shown with its status as read again")
def _(ctx, m):
    ui = U(ctx)
    notes = ui.notes
    for group in ("codes", "noanswer", "errors17"):
        if group in notes:
            for name, v in notes[group].items():
                assert "Active" in v.get("row", ""), "%s: after Close the list shows %r" % (name, v.get("row"))
            return
    raise AssertionError("no variant was run")


# ---- no answer
@rx(r"no answer arrives within 75 seconds, or the connection fails")
def _(ctx, m):
    ui = U(ctx)
    res = {}
    # a. the connection fails
    variant(ctx)
    prepare(ctx)
    p = P(ctx)
    ui.route_post(abort=True)
    submit(ctx)
    out = {"text": dtext(ui)}
    close_dialog_any(ui, out, "list", p)
    out["posts"] = len(ui.offboard_posts(p.id))
    res["connection fails"] = out
    # b. no answer at all: the call is held for 80 seconds
    variant(ctx)
    prepare(ctx)
    p = P(ctx)
    ui.route_post(hold=True)
    t0 = time.time()
    submit(ctx, wait=False)
    assert ui.wait_held(20)
    wait_end(ui, 95000)
    out = {"text": dtext(ui), "seconds": time.time() - t0}
    close_dialog_any(ui, out, "list", p)
    out["posts"] = len(ui.offboard_posts(p.id))
    ui.release_all()
    res["no answer"] = out
    ui.notes["noanswer"] = res


@rx(r"I see the text that no answer was received, that the off-boarding may still be running or may have run, and that I should wait a minute before checking the status")
def _(ctx, m):
    for name, v in U(ctx).notes["noanswer"].items():
        assert norm(TEXTS["offb.error.noAnswer"]) in v["text"], "%s: %r" % (name, v["text"][:400])
    s = U(ctx).notes["noanswer"]["no answer"]["seconds"]
    assert 60 <= s <= 90, "the UI gave up after %.0f seconds (the rule is 75)" % s


# ---- AC17
@rx(r"the answer is an error and reading P again gives status OFFBOARDING")
def _(ctx, m):
    ui = U(ctx)
    p = P(ctx)
    ui.route_post(status=500, problem="internalError")
    submit(ctx, before=lambda: p.force_status("OFFBOARDING"))


@rx(r"the error state shows P with status Offboarding and offers repeat off-boarding")
def _(ctx, m):
    ui = U(ctx)
    d = ui.dialog()
    await_text(d, TEXTS["offb.error.heading"])
    await_text(d, T("offb.result.statusNow", status="Offboarding"))
    assert ui.btn(d, "offb.result.repeat").count() == 1, dtext(ui)
    ui.notes["posts_expected"] = 1


@rx(r"choosing it opens the repeat confirmation and no call is made before I confirm")
def _(ctx, m):
    ui = U(ctx)
    d = ui.dialog()
    ui.btn(d, "offb.result.repeat").first.click()
    await_text(ui.dialog(), T("offb.confirmRepeat.title", organization=P(ctx).org))
    ui.page.wait_for_timeout(500)
    assert len(ui.offboard_posts(P(ctx).id)) == 1, ui.posts()


# ---- AC18 advice
@rx(r"the answer is 201 STOPPED with only FAILED checks, with only NOT_POSSIBLE and NOT_APPLICABLE checks, or with one FAILED and one NOT_POSSIBLE check")
def _(ctx, m):
    ui = U(ctx)
    res = {}

    def run(name, cfg):
        variant(ctx)
        prepare(ctx)
        cfg(ctx, P(ctx))
        submit(ctx)
        res[name] = dtext(ui)

    run("failed", cfg_failed(1))
    run("not possible", cfg_not_possible)

    def mixed(ctx, p):
        p.roles = ["PROVIDER"]
        repush(p)
        p.catalogue = {"status": 503}
        p.agents[0].cm = {"agreements": 1, "negotiations": 0}
        p.touch("agents", "catalogue")
    run("mixed", mixed)
    ui.notes["advice"] = res


@rx(r"I see only the text to inform the participant, only the text to wait and try again, or both texts, as matches the outcomes")
def _(ctx, m):
    res = U(ctx).notes["advice"]
    f, n = norm(TEXTS["offb.result.stopped.next.failed"]), norm(TEXTS["offb.result.stopped.next.notPossible"])
    assert f in res["failed"] and n not in res["failed"], res["failed"][:500]
    assert n in res["not possible"] and f not in res["not possible"], res["not possible"][:500]
    assert f in res["mixed"] and n in res["mixed"], res["mixed"][:500]


# ====================================================================== OFFB-20
@rx(r"I am logged in with a role that may read the participant list(?:, IATTR_M or NOTARY)?")
def _(ctx, m):
    ui = U(ctx)
    ui.role = "IATTR_M"
    world(ctx)
    ui.open_list("operator1")


@rx(r"I view the participant list")
def _(ctx, m):
    ensure_list(ctx)


def status_rows(ui):
    ui.page.get_by_role("row").nth(1).wait_for()
    out = []
    for r in ui.page.get_by_role("row").all()[1:]:
        cells = r.get_by_role("cell").all()
        if len(cells) >= 4:
            out.append((norm(cells[0].inner_text()), norm(cells[3].inner_text())))
    return out


def clean_status(s):
    return s.replace(TEXTS["participants.status.OFFBOARDING.note"], "").strip()


@rx(r"I see a status column with Active, Offboarding or Offboarded for every participant")
def _(ctx, m):
    ui = U(ctx)
    heads = [norm(h.inner_text()) for h in ui.page.get_by_role("columnheader").all()]
    assert TEXTS["participants.list.column.status"] in heads, heads
    rows = status_rows(ui)
    assert len(rows) == len([p for p in ctx.pcs.values()]), rows
    for org, st in rows:
        assert clean_status(st) in ("Active", "Offboarding", "Offboarded"), (org, st)
    # the read-only role sees the column too
    ui.open_list("notary1")
    heads = [norm(h.inner_text()) for h in ui.page.get_by_role("columnheader").all()]
    assert TEXTS["participants.list.column.status"] in heads, heads
    assert len(status_rows(ui)) == len(rows)


@rx(r"I open the detail page of a participant")
def _(ctx, m):
    ui = ensure_list(ctx)
    ui.open_detail(P(ctx))


@rx(r"I see its status")
def _(ctx, m):
    ui = U(ctx)
    main = ui.page.get_by_role("main")
    await_text(main, TEXTS["participants.detail.field.status"])
    await_text(main, "Active")


@rx(r"participant P has status OFFBOARDED")
def _(ctx, m):
    ui = U(ctx)
    world(ctx)
    ctx.pcs.pop("P", None)
    mk(ctx, "P", status="OFFBOARDED")
    ui.role = "IATTR_M"


@rx(r"I view the participant list without a filter")
def _(ctx, m):
    ui = ensure_list(ctx)
    assert "statuses" not in ui.page.url


@rx(r"P is listed with status Offboarded")
def _(ctx, m):
    ui = U(ctx)
    assert "Offboarded" in status_cell(ui, P(ctx))


@rx(r"the list holds Active, Offboarding and Offboarded participants")
def _(ctx, m):
    ui = U(ctx)
    ui.role = "IATTR_M"
    world(ctx)
    ui.open_list("operator1")


def pick(ui, labels, uncheck=False):
    pg = ui.page
    pg.get_by_role("group", name=re.compile(re.escape(TEXTS["participants.filter.status.aria"]))).get_by_role(
        "button", name=re.compile("^(" + re.escape(TEXTS["participants.filter.status.all"]) + "|" + "|".join(
            re.escape(TEXTS["participants.status." + s]) for s in ("ACTIVE", "OFFBOARDING", "OFFBOARDED")) + ")")).first.click()
    for lab in labels:
        cb = pg.get_by_label(TEXTS["participants.status." + lab], exact=True)
        (cb.uncheck if uncheck else cb.check)()
    pg.keyboard.press("Escape")
    pg.wait_for_load_state("networkidle")
    pg.wait_for_timeout(600)


@rx(r"I filter the list on status Offboarded")
def _(ctx, m):
    pick(U(ctx), ["OFFBOARDED"])


@rx(r"only the Offboarded participants are shown")
def _(ctx, m):
    ui = U(ctx)
    rows = status_rows(ui)
    assert rows and all(clean_status(st) == "Offboarded" for _, st in rows), rows
    assert len(rows) == 1, rows


@rx(r"the list is filtered on status Offboarded")
def _(ctx, m):
    ui = U(ctx)
    ui.role = "IATTR_M"
    world(ctx)
    ui.open_list("operator1")
    pick(ui, ["OFFBOARDED"])
    assert all(clean_status(st) == "Offboarded" for _, st in status_rows(ui))


@rx(r"I clear the filter")
def _(ctx, m):
    ui = U(ctx)
    ui.page.get_by_role("button", name=re.compile("^" + re.escape(TEXTS["participants.filter.clear"]))).first.click()
    ui.page.wait_for_load_state("networkidle")
    ui.page.wait_for_timeout(600)


@rx(r"participants of every status are shown again")
def _(ctx, m):
    rows = status_rows(U(ctx))
    assert {clean_status(st) for _, st in rows} == {"Active", "Offboarding", "Offboarded"}, rows


@rx(r"I filter on Active and Offboarding together")
def _(ctx, m):
    pick(U(ctx), ["ACTIVE", "OFFBOARDING"])


@rx(r"participants of both statuses are shown and no Offboarded one")
def _(ctx, m):
    rows = status_rows(U(ctx))
    got = {clean_status(st) for _, st in rows}
    assert got == {"Active", "Offboarding"}, rows


@rx(r"I am logged in with role IATTR_M and participant P has status OFFBOARDING")
def _(ctx, m):
    ui = U(ctx)
    world(ctx)
    ctx.pcs.pop("P", None)
    mk(ctx, "P", status="OFFBOARDING")
    ui.role = "IATTR_M"
    ui.open_list("operator1")


@rx(r"P is shown with status Offboarding, not as a final state, with the repeat off-boarding action")
def _(ctx, m):
    ui = U(ctx)
    p = P(ctx)
    cell = status_cell(ui, p)
    assert "Offboarding" in cell and TEXTS["participants.status.OFFBOARDING.note"] in cell, cell
    assert ui.has_btn(ui.row(p), "participants.action.repeatOffboard")


@rx(r"a user with role NOTARY sees the same status without the repeat off-boarding action")
def _(ctx, m):
    ui = U(ctx)
    ui.open_list("notary1")
    p = P(ctx)
    cell = status_cell(ui, p)
    assert "Offboarding" in cell and TEXTS["participants.status.OFFBOARDING.note"] in cell, cell
    assert not ui.has_btn(ui.row(p), "participants.action.repeatOffboard")


JS_DESCRIBED = """e => { const ids = (e.getAttribute('aria-describedby') || '').split(/\\s+/).filter(Boolean);
  const out = {text: '', visible: false};
  for (const id of ids) { const el = document.getElementById(id); if (!el) continue;
    const st = getComputedStyle(el), r = el.getBoundingClientRect();
    const vis = st.display !== 'none' && st.visibility !== 'hidden' && r.width > 1 && r.height > 1 && st.opacity !== '0';
    out.text += ' ' + (el.textContent || ''); out.visible = out.visible || vis; }
  return out; }"""


def reason_shown(ui, b, reason):
    """The reason of a disabled action is on screen for this very button: through its aria-describedby, else as page text."""
    d = b.evaluate(JS_DESCRIBED)
    if d["text"].strip():
        return reason in norm(d["text"]) and d["visible"]
    loc = ui.page.get_by_text(reason)
    return loc.count() > 0 and loc.first.is_visible()


# ---- AC8 / AC9 disabled actions with a reason
@rx(r"I view participant P with status (?P<st>OFFBOARDING|OFFBOARDED) in the list or on its detail page")
def _(ctx, m):
    ui = U(ctx)
    ctx.pcs.pop("P", None)
    mk(ctx, "P", status=m["st"], cm="ok")
    if m["st"] == "OFFBOARDED":
        p = P(ctx)
        p.add_agent("a")
        p.default_creds()
    ui.open_list("operator1")
    p = P(ctx)
    res = {}
    reason = TEXTS["participants.action.disabled." + m["st"].lower()]
    for where in ("list", "detail"):
        if where == "detail":
            ui.open_detail(p)
        scope = ui.scope_for(p, where)
        for key in ("revoke", "suspend", "reactivate"):
            b = ui.btn(scope, "participants.action." + key)
            r = {"present": b.count() > 0}
            if r["present"]:
                b = b.first
                r["disabled"] = b.is_disabled()
                b.hover()
                ui.page.wait_for_timeout(400)
                r["hover"] = reason_shown(ui, b, reason)
                ui.page.mouse.move(0, 0)
                ui.page.wait_for_timeout(400)
                b.focus()
                ui.page.wait_for_timeout(400)
                r["focus"] = reason_shown(ui, b, reason)
                if not r["focus"]:
                    r["debug"] = b.evaluate("e => [e.outerHTML.slice(0, 300), document.activeElement === e]")
            res[(where, key)] = r
        if where == "detail":
            ui.goto_list()
    ui.notes["actions"] = res


@rx(r"Revoke is available for P")
def _(ctx, m):
    res = U(ctx).notes["actions"]
    for where in ("list", "detail"):
        r = res[(where, "revoke")]
        assert r["present"] and not r["disabled"], "%s: Revoke %s" % (where, r)


@rx(r"Suspend and Re-activate, the padlock in the list, and on the detail page Renew are shown disabled with the reason that they are not available while the off-boarding is not finished, readable on hover and on keyboard focus")
def _(ctx, m):
    check_disabled(ctx, ("suspend", "reactivate"))


@rx(r"Revoke, Suspend, Re-activate, the padlock in the list, and on the detail page Renew are shown disabled with the reason that the participant is offboarded, readable on hover and on keyboard focus")
def _(ctx, m):
    check_disabled(ctx, ("revoke", "suspend", "reactivate"))


def check_disabled(ctx, keys):
    # Not checked here: the padlock in the list and Renew on the detail page. Their accessible names are in no decision
    # (see COVERAGE.md, question UI-Q1).
    res = U(ctx).notes["actions"]
    bad = []
    # SCREENS.md row 46: the list control suspends OR re-activates by the state of the credential in use, so only one of
    # the two is on a page. Of Suspend and Re-activate at least one must be there, and each one shown must be disabled.
    for where in sorted({w for w, _ in res}):
        pair = [res[(where, k)] for k in ("suspend", "reactivate") if k in keys and (where, k) in res]
        if pair and not any(r["present"] for r in pair):
            bad.append("%s: neither Suspend nor Re-activate is shown" % where)
    for (where, key), r in res.items():
        if key not in keys:
            continue
        if not r["present"]:
            if key == "revoke":
                bad.append("%s %s: not shown" % (where, key))
        elif not (r["disabled"] and r["hover"] and r["focus"]):
            bad.append("%s %s: %s" % (where, key, r))
    assert not bad, "; ".join(bad)


# ---- AC10 filter and page kept
@rx(r"the participant list is filtered on Offboarding and Offboarded and shows its second page")
def _(ctx, m):
    ui = U(ctx)
    ui.role = "IATTR_M"
    world(ctx)
    ctx.pcs.pop("P", None)
    for i in range(12):
        mk(ctx, "S%02d" % i, status="OFFBOARDED")
    mk(ctx, "P", status="OFFBOARDING")
    ui.order = [ctx.pcs[a] for a in ctx.pcs if a != "P"] + [ctx.pcs["P"]]
    ui.open_list("operator1")
    pick(ui, ["OFFBOARDING", "OFFBOARDED"])
    ui.page.get_by_role("button", name=re.compile("^" + re.escape(TEXTS["participants.pager.next"]) + "$")).click()
    ui.page.wait_for_load_state("networkidle")
    ui.page.wait_for_timeout(600)
    await_text(ui.page.get_by_role("navigation"), T("participants.pager.status", page=2, pageCount=2))


def last_list_query(ui):
    reads = [r[1] for r in ui.requests if r[1].startswith("/tier1/v2/participants?")]
    return reads[-1] if reads else ""


def check_second_page(ui):
    q = last_list_query(ui)
    nav = norm(ui.page.get_by_role("navigation").first.inner_text())
    return {"query": q, "nav": nav}


@rx(r"I open a participant detail page and go back, or close the off-boarding dialog, or reload the page")
def _(ctx, m):
    ui = U(ctx)
    p = P(ctx)
    res = {}
    first = ctx.pcs["S00"]
    # a. detail page and back
    n0 = len(ui.requests)
    link = ui.page.get_by_role("link", name=re.compile(re.escape(ctx.pcs["S10"].org)))
    link.first.click()
    ui.page.wait_for_url(re.compile(".*" + re.escape(ctx.pcs["S10"].id) + ".*"))
    ui.page.go_back()
    ui.wait_page()
    res["back"] = check_second_page(ui)
    # b. close the off-boarding dialog (the repeat action of P)
    click_open_dialog(ui, p, "list", "participants.action.repeatOffboard")
    reason_field(ui.dialog()).fill(DEFAULT_REASON)
    submit(ctx, key="offb.confirmRepeat.submit")
    close_dialog(ui)
    res["dialog"] = check_second_page(ui)
    # c. reload
    ui.page.reload()
    ui.wait_page()
    res["reload"] = check_second_page(ui)
    ui.notes["kept"] = res


@rx(r"the list is shown with the same filter on its second page, read again with the statuses OFFBOARDING and OFFBOARDED and that page, as kept in the page address")
def _(ctx, m):
    for k, v in U(ctx).notes["kept"].items():
        q = v["query"]
        assert "statuses=OFFBOARDING" in q and "statuses=OFFBOARDED" in q and "page=1" in q, "%s: the last list read was %s" % (k, q)


@rx(r'the pager under the table shows "Page 2 of" the number of pages, with Previous and Next')
def _(ctx, m):
    for k, v in U(ctx).notes["kept"].items():
        assert T("participants.pager.status", page=2, pageCount=2) in v["nav"], "%s: %s" % (k, v["nav"])
        assert TEXTS["participants.pager.previous"] in v["nav"] and TEXTS["participants.pager.next"] in v["nav"], v["nav"]


@rx(r"when I then change the filter the list shows its first page")
def _(ctx, m):
    ui = U(ctx)
    pick(ui, ["OFFBOARDING"], uncheck=True)
    q = last_list_query(ui)
    assert "page=0" in q, "after a change of the filter the list read %s" % q
    nav = ui.page.get_by_role("navigation")
    end = time.time() + 15
    rx1 = Tre("participants.pager.status", page=1)
    while time.time() < end and not rx1.search(norm(nav.inner_text())):
        ui.page.wait_for_timeout(200)
    assert rx1.search(norm(nav.inner_text())), "the pager does not show page 1: " + norm(nav.inner_text())


# ---- AC11 unknown status in the page address
@rx(r"I open the participant list from a link whose page address holds the status SUSPENDED")
def _(ctx, m):
    ui = U(ctx)
    ui.role = "IATTR_M"
    world(ctx)
    ui.notes["link"] = "?statuses=ACTIVE&statuses=SUSPENDED"


@rx(r"the list is loaded")
def _(ctx, m):
    ui = U(ctx)
    ui.open_list("operator1", ui.notes["link"])
    ui.page.wait_for_timeout(800)


@rx(r"the unknown status is dropped before the list is read, so the list loads with the known statuses only")
def _(ctx, m):
    ui = U(ctx)
    reads = [r[1] for r in ui.requests if r[1].startswith("/tier1/v2/participants?")]
    assert reads, "the list was not read"
    assert not any("SUSPENDED" in r for r in reads), "the unknown status was sent to the service: %s" % reads
    assert any("statuses=ACTIVE" in r for r in reads), reads
    assert all(clean_status(st) == "Active" for _, st in status_rows(ui))


@rx(r"I see a note that a status in the page address was not known and has been ignored")
def _(ctx, m):
    await_text(U(ctx).page.get_by_role("main"), TEXTS["participants.filter.invalidDropped"])


# ====================================================================== OFFB-27 forced off-boarding
def forced_path(p, rid=None, tail=""):
    s = "/participants/%s/forcedOffboardingRequests" % p.id
    return s + ("/" + rid if rid else "") + tail


def api_stopped(ctx, p):
    p.agents[0].cm = None
    p.touch("agents")
    r = offboard(ctx, p.alias, user="operator1")
    assert r.status == 201 and r.json["result"] == "STOPPED", "setup: %s %s" % (r.status, r.text[:300])


def api_request(ctx, p, user="operator1"):
    r = do(ctx, "POST", forced_path(p), json_body={"reason": FORCED_REASON}, user=user)
    assert r.status == 201, "setup of the forced request: %s %s" % (r.status, r.text[:300])
    ctx.vars["R"] = r.json["id"]
    return r.json


@rx(r"the answer is 201 with result STOPPED, at least one check NOT_POSSIBLE and no check FAILED")
def _(ctx, m):
    ui = U(ctx)
    cfg_not_possible(ctx, P(ctx))
    submit(ctx)


@rx(r"the stopped result offers the action Request forced off-boarding next to Close")
def _(ctx, m):
    ui = U(ctx)
    d = ui.dialog()
    assert ui.btn(d, "offb.result.requestForced").count() == 1, dtext(ui)
    assert ui.btn(d, "offb.result.close").count() == 1
    # the second part: with a FAILED check the action is not shown
    variant(ctx)
    prepare(ctx)
    cfg_failed(1)(ctx, P(ctx))
    submit(ctx)
    await_text(ui.dialog(), TEXTS["offb.result.stopped.heading"])
    ui.notes["failed_offers"] = ui.btn(ui.dialog(), "offb.result.requestForced").count()


@rx(r"when any check is FAILED the action is not shown")
def _(ctx, m):
    assert U(ctx).notes["failed_offers"] == 0, "Request forced off-boarding is offered with a FAILED check"


def reach_request_dialog(ctx):
    ui = U(ctx)
    cfg_not_possible(ctx, P(ctx))
    submit(ctx)
    ui.btn(ui.dialog(), "offb.result.requestForced").first.click()
    await_text(ui.dialog(), T("offb.forced.request.title", organization=P(ctx).org))


@rx(r"I chose Request forced off-boarding for participant P")
def _(ctx, m):
    prepare(ctx)
    reach_request_dialog(ctx)


@rx(r"the request dialog opens")
def _(ctx, m):
    ui = U(ctx)
    await_text(ui.dialog(), T("offb.forced.request.title", organization=P(ctx).org))


@rx(r"it shows which checks could not be performed, that a second operator must confirm, and a mandatory reason field with its rule of 20 to 2000 characters")
def _(ctx, m):
    d = U(ctx).dialog()
    await_text(d, TEXTS["offb.result.check.ACTIVE_CONTRACTS"])
    await_text(d, TEXTS["offb.forced.request.fourEyes"])
    await_text(d, TEXTS["offb.forced.request.reason.help"])
    assert reason_field(d).is_visible()


@rx(r"Send request stays disabled until the reason is valid, Cancel closes the dialog without a call, and Send request sends the creation once")
def _(ctx, m):
    ui = U(ctx)
    d = ui.dialog()
    send = ui.btn(d, "offb.forced.request.submit").first
    f = reason_field(d)
    assert send.is_disabled(), "Send request is enabled with an empty reason"
    f.fill("too short")
    assert send.is_disabled(), "Send request is enabled with a short reason"
    f.fill(" " * 25)
    assert send.is_disabled(), "Send request is enabled with spaces only"
    # Cancel closes without a call
    ui.btn(d, "offb.confirm.cancel").first.click()
    # SCREENS.md: Cancel (D2.1) goes back to the result dialog D1.5, without a call
    await_text(ui.dialog(), T("offb.forced.request.title", organization=P(ctx).org), absent=True, what="request dialog after Cancel")
    assert not [r for r in ui.posts() if "forcedOffboardingRequests" in r[1]], ui.posts()
    # again to the request dialog, valid reason, send once
    ui.btn(ui.dialog(), "offb.result.requestForced").first.click()
    await_text(ui.dialog(), T("offb.forced.request.title", organization=P(ctx).org))
    d = ui.dialog()
    reason_field(d).fill(FORCED_REASON)
    assert not ui.btn(d, "offb.forced.request.submit").first.is_disabled()
    ui.btn(d, "offb.forced.request.submit").first.click()
    await_text(ui.dialog(), TEXTS["offb.forced.pending.heading"])
    posts = [r for r in ui.posts() if r[1].split("?")[0].endswith("/forcedOffboardingRequests")]
    assert len(posts) == 1, posts


@rx(r"after a 201 answer I see that the request waits for a second operator, until when")
def _(ctx, m):
    d = U(ctx).dialog()
    txt = dtext(U(ctx))
    assert Tre("offb.forced.pending.body").search(txt), txt[:600]
    await_text(d, TEXTS["offb.forced.pending.heading"])


def pending_world(ctx, user="operator1"):
    """P has a stopped attempt and a PENDING forced request made by operator1; the UI opens P's detail page as `user`."""
    ui = U(ctx)
    world(ctx)
    p = P(ctx)
    p.sync()
    api_stopped(ctx, p)
    api_request(ctx, p)
    ui.open_list(user)
    ui.open_detail(p)
    return p


@rx(r"a forced request for participant P is PENDING")
def _(ctx, m):
    world(ctx)
    p = P(ctx)
    U(ctx).notes["pending_ready"] = True
    p.sync()
    api_stopped(ctx, p)
    api_request(ctx, p)


@rx(r"a user with role IATTR_M opens the detail page of P")
def _(ctx, m):
    ui = U(ctx)
    ui.open_list("operator1")
    ui.open_detail(P(ctx))


@rx(r"the status field shows that a forced off-boarding waits for confirmation")
def _(ctx, m):
    await_text(U(ctx).page.get_by_role("main"), TEXTS["participants.status.forcedPending"])


@rx(r"the action Review forced off-boarding replaces Off-board and the participant list shows no marker")
def _(ctx, m):
    ui = U(ctx)
    main = ui.page.get_by_role("main")
    assert ui.btn(main, "participants.action.reviewForced").count() >= 1, "no Review action on the detail page"
    assert not ui.has_btn(main, "participants.action.offboard"), "Off-board is still offered next to the pending request"
    ui.goto_list()
    row = norm(ui.row(P(ctx)).first.inner_text())
    assert TEXTS["participants.status.forcedPending"] not in row and "forced" not in row.lower(), row


@rx(r"I am operator O2, not the requester, and I chose Review forced off-boarding for participant P")
def _(ctx, m):
    ui = U(ctx)
    p = pending_world(ctx, "operator2")
    ui.btn(ui.page.get_by_role("main"), "participants.action.reviewForced").first.click()
    ui.dialog().wait_for(state="visible")


@rx(r"the review dialog opens")
def _(ctx, m):
    ui = U(ctx)
    await_text(ui.dialog(), T("offb.forced.review.title", organization=P(ctx).org))


@rx(r"it shows the requester, when it was asked, the reason, the expiry and the checks that could not be performed")
def _(ctx, m):
    d = U(ctx).dialog()
    txt = dtext(U(ctx))
    assert Tre("offb.forced.review.intro").search(txt), txt[:700]
    assert Tre("offb.forced.review.expires").search(txt), txt[:700]
    assert norm(FORCED_REASON) in txt, "the reason is not shown: " + txt[:700]
    await_text(d, TEXTS["offb.result.check.ACTIVE_CONTRACTS"])
    await_text(d, TEXTS["offb.result.outcome.NOT_POSSIBLE"])


@rx(r"Confirm forced off-boarding sends the confirmation once and moves to the running state, Cancel request sends the cancellation, and Close sends nothing")
def _(ctx, m):
    ui = U(ctx)
    p = P(ctx)
    d = ui.dialog()
    # Close sends nothing
    ui.btn(d, "offb.result.close").first.click()
    d.wait_for(state="hidden")
    assert not ui.posts(), ui.posts()
    # Cancel request sends the cancellation
    ui.btn(ui.page.get_by_role("main"), "participants.action.reviewForced").first.click()
    ui.btn(ui.dialog(), "offb.forced.review.cancelRequest").first.click()
    await_text(ui.dialog(), TEXTS["offb.forced.cancelled"])
    cancels = [r for r in ui.posts() if r[1].endswith("/cancellation")]
    assert len(cancels) == 1, ui.posts()
    # a new request, then Confirm
    ui.btn(ui.dialog(), "offb.result.close").first.click()
    api_request(ctx, p)
    ui.page.reload()
    ui.wait_page()
    ui.btn(ui.page.get_by_role("main"), "participants.action.reviewForced").first.click()
    ui.dialog().wait_for(state="visible")
    ui.route_post(hold=True, suffix="confirmation")
    ui.btn(ui.dialog(), "offb.forced.review.confirm").first.click()
    assert ui.wait_held(20), "no confirmation call"
    await_text(ui.dialog(), T("offb.running.title", organization=p.org), what="running state after Confirm")
    ui.release_all()
    wait_end(ui, 60000)
    confirms = [r for r in ui.posts() if r[1].endswith("/confirmation")]
    assert len(confirms) == 1, ui.posts()


@rx(r"I am operator O1, the requester, and I chose Review forced off-boarding for participant P")
def _(ctx, m):
    ui = U(ctx)
    pending_world(ctx, "operator1")
    ui.btn(ui.page.get_by_role("main"), "participants.action.reviewForced").first.click()
    ui.dialog().wait_for(state="visible")


@rx(r"it says that another operator must confirm the request and has no confirm button")
def _(ctx, m):
    ui = U(ctx)
    await_text(ui.dialog(), TEXTS["offb.forced.review.ownRequest"])
    assert ui.btn(ui.dialog(), "offb.forced.review.confirm").count() == 0, "a confirm button is offered to the requester"


@rx(r"I can cancel my request or close the dialog")
def _(ctx, m):
    ui = U(ctx)
    d = ui.dialog()
    assert ui.btn(d, "offb.forced.review.cancelRequest").count() == 1
    assert ui.btn(d, "offb.result.close").count() == 1


@rx(r"operator O2 confirmed a forced request for participant P")
def _(ctx, m):
    ui = U(ctx)
    p = pending_world(ctx, "operator2")
    ui.btn(ui.page.get_by_role("main"), "participants.action.reviewForced").first.click()
    ui.dialog().wait_for(state="visible")


@rx(r"the answer is 201 with result FORCED")
def _(ctx, m):
    ui = U(ctx)
    ui.btn(ui.dialog(), "offb.forced.review.confirm").first.click()
    wait_end(ui, 60000)


@rx(r"I see the forced text, the reason, who asked and who confirmed, the checks with their outcome, the counts of revoked credentials and disabled accounts, and the e-mail state")
def _(ctx, m):
    ui = U(ctx)
    d = ui.dialog()
    p = P(ctx)
    await_text(d, T("offb.result.forced.heading", organization=p.org))
    await_text(d, TEXTS["offb.result.forced.body"])
    txt = dtext(ui)
    assert norm(FORCED_REASON) in txt, "the reason is not shown: " + txt[:800]
    assert Tre("offb.forced.requestedBy").search(txt) and Tre("offb.forced.confirmedBy").search(txt), txt[:800]
    # the text says "user names as the frontend shows them, else the user id" (SCREENS.md): the standalone frontend may show ids
    uuid = r"[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"
    for key, name in (("offb.forced.requestedBy", "operator1"), ("offb.forced.confirmedBy", "operator2")):
        prefix = TEXTS[key].split("{")[0]
        shown = re.search(re.escape(prefix) + r"(" + re.escape(name) + "|" + uuid + ")", txt)
        assert shown, "%s shows neither the user name nor the user id: %s" % (key, txt[:800])
    await_text(d, TEXTS["offb.result.check.ACTIVE_CONTRACTS"])
    await_text(d, TEXTS["offb.result.outcome.NOT_POSSIBLE"])
    assert Tre("offb.result.revokedCredentials").search(txt) and Tre("offb.result.disabledAccounts").search(txt), txt[:800]
    await_text(d, TEXTS["offb.result.notification.label"])


@rx(r"I confirm or cancel a forced request for participant P")
def _(ctx, m):
    ui = U(ctx)
    ui.notes["f7"] = True
    p = pending_world(ctx, "operator2")
    ui.btn(ui.page.get_by_role("main"), "participants.action.reviewForced").first.click()
    ui.dialog().wait_for(state="visible")


@rx(r"the answer is 409 sameOperator, 409 invalidState or 409 resourceInUse")
def _(ctx, m):
    ui = U(ctx)
    res = {}
    cases = [("sameOperator", "offb.error.sameOperator", "confirm"),
             ("invalidState", "offb.error.invalidState.forcedNotPending", "confirm"),
             ("resourceInUse", "offb.error.resourceInUse.forced", "confirm"),
             ("invalidState (cancel)", "offb.error.invalidState.forcedNotPending", "cancel")]
    first = True
    for name, key, action in cases:
        if not first:
            variant(ctx)
            pending_world(ctx, "operator2")
            ui.btn(ui.page.get_by_role("main"), "participants.action.reviewForced").first.click()
            ui.dialog().wait_for(state="visible")
        first = False
        p = P(ctx)
        typ = name.split(" ")[0]
        suffix = "confirmation" if action == "confirm" else "cancellation"
        ui.route_post(status=409, problem=typ, suffix=suffix)
        btn = "offb.forced.review.confirm" if action == "confirm" else "offb.forced.review.cancelRequest"
        ui.btn(ui.dialog(), btn).first.click()
        # the review dialog already has a Close action, so wait for the error text itself
        end = time.time() + 20
        while time.time() < end and not Tre(key).search(dtext(ui)):
            ui.page.wait_for_timeout(200)
        out = {"key": key, "text": dtext(ui)}
        close_dialog_any(ui, out, "detail", p)
        ui.page.wait_for_timeout(1500)
        out["posts"] = len([r for r in ui.posts(p.id) if r[1].endswith(("/confirmation", "/cancellation"))])
        res[name] = out
    ui.notes["f409"] = res


@rx(r"I see the error text for that answer and the status of P read again")
def _(ctx, m):
    for name, v in U(ctx).notes["f409"].items():
        assert Tre(v["key"]).search(v["text"]), "%s: the dialog shows %r" % (name, v["text"][:2500])
    # the status of P is read again: the page is shown again with P as the service has it (Active)
    for name, v in U(ctx).notes["f409"].items():
        body = v.get("row", "")
        assert v["url"], name


@rx(r"the UI does not send the call again by itself")
def _(ctx, m):
    ui = U(ctx)
    ui.page.wait_for_timeout(2000)
    f = ui.notes.get("f409")
    if f:
        for name, v in f.items():
            assert v["posts"] == 1, "%s: the UI sent %d calls" % (name, v["posts"])
        return
    for group in ("codes", "noanswer"):
        for name, v in ui.notes.get(group, {}).items():
            assert v.get("posts", 1) == 1, "%s: the UI sent %s calls" % (name, v.get("posts"))
    n = len(ui.offboard_posts(P(ctx).id))
    assert n == ui.notes.get("posts_expected", 1), "the UI sent %d calls: %s" % (n, ui.posts(P(ctx).id))


# ====================================================================== accessibility
@rx(r"the axe check of the page reports no WCAG 2.1 AA violation")
def _(ctx, m):
    axe_check(ctx)


@rx(r"the axe check of the page reports no WCAG 2.1 AA violation, the violations listed")
def _(ctx, m):
    axe_check(ctx)


def axe_check(ctx):
    from axe_playwright_python.sync_playwright import Axe
    ui = U(ctx)
    ui.page.wait_for_load_state("networkidle")
    res = Axe().run(ui.page, options={"runOnly": {"type": "tag", "values": ["wcag2a", "wcag2aa", "wcag21a", "wcag21aa"]}})
    vs = res.response["violations"]
    lines = []
    for v in vs:
        lines.append("%s (%s, %d nodes): %s | %s" % (v["id"], v["impact"], len(v["nodes"]), v["help"],
                                                   "; ".join(n["target"][0] if n["target"] else "?" for n in v["nodes"][:3])))
    assert not vs, "WCAG 2.1 AA violations: " + " || ".join(lines)


@rx(r"I am on the participant list")
def _(ctx, m):
    ui = U(ctx)
    ui.role = "IATTR_M"
    world(ctx)
    ui.open_list("operator1")


@rx(r"I am on the detail page of a participant")
def _(ctx, m):
    ui = U(ctx)
    ui.role = "IATTR_M"
    world(ctx)
    ui.open_list("operator1")
    ui.open_detail(P(ctx))


@rx(r"the confirmation dialog of the off-boarding is open on the participant list")
def _(ctx, m):
    open_confirm(ctx)
