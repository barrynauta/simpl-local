"""Draw the low-fidelity wireframes of step 5 as SVG, with every visible text taken from ../texts.json.

Run:  python wireframes.py            (SVG only)
      python wireframes.py --png      (SVG and PNG; needs Playwright)
"""
import html
import json
import re
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
TEXTS = json.loads((HERE.parent / "texts.json").read_text())

FONT = "Arial, Helvetica, sans-serif"
INK, MID, LIGHT, LINE, BG, WHITE = "#222", "#666", "#e6e6e6", "#999", "#f4f4f4", "#fff"

# Example data (fictional), as in the OpenAPI examples of step 2
EX = {
    "userName": "A. Operator",
    "organization": "ACME Corp",
    "participantId": "26fa5d4f-ff89-490d-ba3e-fac0a33cb26f",
    "offboardingId": "0193a6f2-6c1e-7a51-9b0e-3f2d4c8a1b77",
    "instance": "urn:uuid:6f7a8b9c-0d1e-4f2a-8b3c-4d5e6f7a8b9c",
    "count": "5",
    # forced off-boarding (validation decision 3)
    "requestId": "0193a700-1111-7a22-8b33-4c4d5e6f7a8b",
    "requestedBy": "A. Operator",
    "confirmedBy": "B. Reviewer",
    "requestedAt": "4 Dec 2026 11:45 CET",
    "expiresAt": "5 Dec 2026 11:45 CET",
    "reason": "The participant closed its business in 2025 and its agent is gone. Its contracts ended; confirmed by letter of 2 December 2026.",
}


def T(key, **kw):
    """Text from the catalogue with its placeholders filled from example data."""
    s = TEXTS[key]
    vals = {**EX, **kw}
    return re.sub(r"\{(\w+)\}", lambda m: str(vals.get(m.group(1), m.group(0))), s)


def width_of(s, size, bold=False):
    return len(s) * size * (0.56 if bold else 0.5)


class Svg:
    def __init__(self, w, h):
        self.w, self.h, self.el = w, h, []

    def rect(self, x, y, w, h, fill=WHITE, stroke=LINE, sw=1, rx=3, dash=None):
        d = f' stroke-dasharray="{dash}"' if dash else ""
        self.el.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{rx}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}"{d}/>')

    def line(self, x1, y1, x2, y2, stroke=LINE, sw=1):
        self.el.append(f'<line x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}" stroke="{stroke}" stroke-width="{sw}"/>')

    def text(self, x, y, s, size=13, bold=False, fill=INK, anchor="start", italic=False):
        w = ' font-weight="bold"' if bold else ""
        it = ' font-style="italic"' if italic else ""
        self.el.append(f'<text x="{x}" y="{y}" font-family="{FONT}" font-size="{size}"{w}{it} fill="{fill}" text-anchor="{anchor}">{html.escape(s)}</text>')

    def para(self, x, y, w, s, size=13, bold=False, fill=INK, lh=1.4):
        """Wrapped text; returns the y below the last line."""
        words, line, lines = s.split(), "", []
        for word in words:
            t = (line + " " + word).strip()
            if width_of(t, size, bold) > w and line:
                lines.append(line)
                line = word
            else:
                line = t
        if line:
            lines.append(line)
        for i, ln in enumerate(lines):
            self.text(x, y + size + i * size * lh, ln, size, bold, fill)
        return y + size * lh * len(lines) + 4

    def button(self, x, y, label, kind="secondary", disabled=False, h=30, size=13):
        w = int(width_of(label, size, True) + 28)
        fill = {"primary": "#555", "danger": "#333"}.get(kind, WHITE)
        stroke = INK if kind in ("primary", "danger", "outline-danger") else LINE
        sw = 2 if kind == "outline-danger" else 1
        if disabled:
            fill, stroke = LIGHT, "#bbb"
        self.rect(x, y, w, h, fill, stroke, sw)
        col = WHITE if kind in ("primary", "danger") and not disabled else ("#999" if disabled else INK)
        self.text(x + w / 2, y + h / 2 + size * 0.35, label, size, True, col, "middle")
        return w

    def badge(self, x, y, label, final=False, h=22):
        w = int(width_of(label, 12, True) + 20)
        self.rect(x, y, w, h, LIGHT if not final else "#ccc", "#888", 1, 11)
        self.text(x + w / 2, y + 15, label, 12, True, INK, "middle")
        return w

    def note(self, x, y, w, s):
        """A designer's annotation (not part of the screen)."""
        h = 26
        self.rect(x, y, w, h, "#fffbe6", "#c9a400", 1, 2, "4 3")
        self.text(x + 8, y + 17, s, 11, False, "#6b5800", italic=True)

    def save(self, name):
        body = "\n".join(self.el)
        svg = (f'<svg xmlns="http://www.w3.org/2000/svg" width="{self.w}" height="{self.h}" '
               f'viewBox="0 0 {self.w} {self.h}">\n<rect width="100%" height="100%" fill="{WHITE}"/>\n{body}\n</svg>\n')
        (HERE / f"{name}.svg").write_text(svg)
        OUT.append(name)


OUT = []
W, H = 1280, 760


def header(s):
    s.rect(0, 0, W, 52, "#ddd", "#ddd", 0, 0)
    s.text(24, 32, T("app.title"), 18, True)
    s.text(W - 24, 32, T("app.user"), 13, False, MID, "end")


# ---------------------------------------------------------------- participant list

ROWS = [
    ("Example Governance Authority", "9f3c1a20-7b4d-4e5f-8a6b-1c2d3e4f5a6b", "2025-01-10", "ACTIVE", "authority"),
    ("ACME Corp", "26fa5d4f-ff89-490d-ba3e-fac0a33cb26f", "2025-01-20", "ACTIVE", ""),
    ("Globex Data BV", "5c0e7d8a-2b3f-4a91-b6c4-71d2e3f4a5b6", "2025-03-02", "OFFBOARDING", ""),
    ("Initech Analytics", "7d1e8f9a-3c4b-4d5e-9f6a-81b2c3d4e5f6", "2025-04-15", "OFFBOARDED", ""),
    ("Umbrella Health", "1b2c3d4e-5f6a-4b7c-8d9e-0f1a2b3c4d5e", "2025-06-30", "ACTIVE", ""),
]
COLS = [("participants.list.column.organisation", 40, 250), ("participants.list.column.id", 290, 320),
        ("participants.list.column.created", 610, 120), ("participants.list.column.status", 730, 150),
        ("participants.list.column.actions", 880, 360)]


def status_cell(s, x, y, st):
    s.badge(x, y, T(f"participants.status.{st}"), final=(st == "OFFBOARDED"))
    if st == "OFFBOARDING":
        s.text(x, y + 38, T("participants.status.OFFBOARDING.note"), 12, False, MID)


def row_actions(s, x, y, st, flag, can_offboard=True, show_disabled_tip=False):
    if st == "OFFBOARDED":
        x += s.button(x, y, T("participants.action.revoke"), disabled=True) + 8
        s.button(x, y, T("participants.action.suspend"), disabled=True)
        return
    x += s.button(x, y, T("participants.action.revoke")) + 8
    x += s.button(x, y, T("participants.action.suspend"), disabled=(st == "OFFBOARDING")) + 8
    if not can_offboard or flag == "authority":
        return
    if st == "ACTIVE":
        s.button(x, y, T("participants.action.offboard"), "outline-danger")
    elif st == "OFFBOARDING":
        s.button(x, y, T("participants.action.repeatOffboard"), "outline-danger")


def list_frame(s, rows, filt=None, can_offboard=True, notes=(), body=None):
    header(s)
    s.text(40, 98, T("participants.list.title"), 24, True)
    # filter
    s.text(40, 140, T("participants.filter.status.label"), 13, True)
    s.rect(100, 122, 330, 30)
    if filt:
        cx = 108
        for st in filt:
            lbl = T(f"participants.status.{st}") + "  x"
            cw = int(width_of(lbl, 12, True) + 16)
            s.rect(cx, 127, cw, 20, LIGHT, "#888", 1, 10)
            s.text(cx + cw / 2, 141, lbl, 12, True, INK, "middle")
            cx += cw + 6
        s.text(456, 142, T("participants.filter.clear"), 13, False, INK)
    else:
        s.text(110, 142, T("participants.filter.status.all"), 13, False, MID)
    s.text(418, 142, "v", 12, False, MID, "end")
    n = str(len(rows)) if body is None else "0"
    cnt = T("participants.list.countOne") if n == "1" else T("participants.list.count", count=n)
    s.text(W - 40, 142, cnt, 13, False, MID, "end")
    # table
    top = 170
    s.rect(40, top, 1200, 36, LIGHT, LINE, 1, 0)
    for key, x, _ in COLS:
        s.text(x + 12, top + 23, T(key), 13, True)
    y = top + 36
    if body is not None:
        s.rect(40, y, 1200, 120, WHITE, LINE, 1, 0)
        body(s, y)
        y += 120
    for name, pid, created, st, flag in rows:
        rh = 60
        s.rect(40, y, 1200, rh, WHITE, LINE, 1, 0)
        s.text(52, y + 26, name, 13, True)
        s.text(302, y + 26, pid, 12, False, MID)
        s.text(622, y + 26, created, 13)
        status_cell(s, 742, y + 10, st)
        row_actions(s, 892, y + 13, st, flag, can_offboard)
        y += rh
    ny = y + 20
    for n_ in notes:
        s.note(40, ny, 1200, n_)
        ny += 34


s = Svg(W, H)
list_frame(s, ROWS, notes=[
    "S1 Participant list, role IATTR_M (changed). New: Status column and filter, Off-board and Repeat off-boarding actions. Existing: columns, Revoke, Suspend.",
    "Off-board is not offered for the governance authority (first row) nor for an Offboarded participant (C20). Offboarding is shown with 'Not finished' (OFFB-20 AC5).",
    "Disabled buttons show their reason on hover and focus: participants.action.disabled.offboarded / .offboarding (U8, OFFB-20 AC8, AC9). Revoke and Suspend columns assumed (U1).",
])
s.save("S1-list-operator")

s = Svg(W, H)
list_frame(s, [r for r in ROWS if r[3] == "OFFBOARDED"], filt=["OFFBOARDED"], notes=[
    "S1 Participant list filtered on Offboarded (OFFB-20 AC4). The filter is a multi-select of the three statuses; chips can be removed one by one.",
    "Clear filter shows every status again (OFFB-20 AC6). Active and Offboarding together lists both and no Offboarded one (AC7).",
])
s.save("S1-list-filtered")

s = Svg(W, H)
list_frame(s, ROWS, can_offboard=False, notes=[
    "S1 Participant list, read-only role (for example NOTARY): status column and filter shown (OFFB-20 AC1, U13), no Off-board or Repeat off-boarding action (OFFB-18 AC6, C20).",
    "Revoke and Suspend follow the existing rights of the list (unchanged, not drawn as decided here).",
])
s.save("S1-list-readonly")


def empty_body(s, y):
    s.text(640, y + 55, T("participants.list.emptyFiltered"), 14, False, MID, "middle")
    s.text(640, y + 85, T("participants.filter.clear"), 13, False, INK, "middle")


s = Svg(W, 520)
list_frame(s, [], filt=["OFFBOARDING"], body=empty_body, notes=[
    "S1 empty state for a filter without matches. Loading: participants.list.loading. Error: participants.list.error with the button participants.list.retry.",
])
s.save("S1-list-empty")

# ---------------------------------------------------------------- participant detail


def detail(name, st, since, note_lines, actions, status_note=None):
    s = Svg(W, H)
    header(s)
    s.text(40, 84, "< " + T("participants.detail.back"), 13, False, INK)
    s.text(40, 124, name, 24, True)
    x = 1240
    for label, kind, dis in reversed(actions):
        w = int(width_of(label, 13, True) + 28)
        x -= w
        s.button(x, 100, label, kind, dis)
        x -= 8
    y = 160
    s.rect(40, y, 1200, 250, WHITE, LINE, 1, 3)
    fields = [("participants.detail.field.organisation", name),
              ("participants.detail.field.id", "26fa5d4f-ff89-490d-ba3e-fac0a33cb26f"),
              ("participants.detail.field.status", None),
              ("participants.detail.field.statusSince", since),
              ("participants.detail.field.contactEmail", "legal@acme.example"),
              ("participants.detail.field.created", "2025-01-20")]
    fy = y + 32
    for key, val in fields:
        s.text(64, fy, T(key), 13, True, MID)
        if val is None:
            bw = s.badge(260, fy - 16, T(f"participants.status.{st}"), final=(st == "OFFBOARDED"))
            if st == "OFFBOARDING":
                s.text(260 + bw + 12, fy, T("participants.status.OFFBOARDING.detail"), 12, False, MID)
            if st == "OFFBOARDED":
                s.text(260 + bw + 12, fy, T("participants.status.OFFBOARDED.detail"), 12, False, MID)
            if status_note:
                s.text(260 + bw + 12, fy, T(status_note), 12, True, INK)
        else:
            s.text(260, fy, val, 13)
        fy += 38
    s.text(40, 450, T("participants.detail.credentials"), 18, True)
    s.rect(40, 466, 1200, 120, BG, LINE, 1, 3, "5 4")
    s.text(640, 532, "(existing credentials section, unchanged)", 13, False, MID, "middle", True)
    ny = 610
    for n_ in note_lines:
        s.note(40, ny, 1200, n_)
        ny += 34
    return s


s = detail("ACME Corp", "ACTIVE", "2026-01-15 09:00 CET",
           ["S2 Participant detail, ACTIVE, role IATTR_M (changed). New: Status, Status since, the Off-board action next to Revoke and Suspend (OFFB-18 AC2, OFFB-20 AC2)."],
           [(T("participants.action.revoke"), "secondary", False), (T("participants.action.suspend"), "secondary", False),
            (T("participants.action.offboard"), "outline-danger", False)])
s.save("S2-detail-active")

s = detail("ACME Corp", "OFFBOARDING", "2026-12-04 13:00 CET",
           ["S2 Participant detail, OFFBOARDING: Repeat off-boarding instead of Off-board (OFFB-18 AC7); the status is explained as not final (OFFB-20 AC5).",
            "Revoke stays; Suspend (and Re-activate, Renew in the credentials section) disabled with reason participants.action.disabled.offboarding (U8, OFFB-20 AC8)."],
           [(T("participants.action.revoke"), "secondary", False), (T("participants.action.suspend"), "secondary", True),
            (T("participants.action.repeatOffboard"), "outline-danger", False)])
s.save("S2-detail-offboarding")

s = detail("ACME Corp", "OFFBOARDED", "2026-12-04 11:15 CET",
           ["S2 Participant detail, OFFBOARDED: no off-boarding action (OFFB-18 AC6). Revoke, Suspend (and Re-activate, Renew) disabled with reason participants.action.disabled.offboarded (U8, OFFB-20 AC9)."],
           [(T("participants.action.revoke"), "secondary", True), (T("participants.action.suspend"), "secondary", True)])
s.save("S2-detail-offboarded")

s = detail("ACME Corp", "ACTIVE", "2025-01-20 17:32 CET",
           ["S2 Participant detail, ACTIVE with a pending forced off-boarding request (OFFB-27 AC3, P9): the status field says it waits for a second operator;",
            "Review forced off-boarding replaces Off-board and opens D2.3 (another operator) or D2.4 (the requester). Detail page only, not in the list (U18)."],
           [(T("participants.action.revoke"), "secondary", False), (T("participants.action.suspend"), "secondary", False),
            (T("participants.action.reviewForced"), "outline-danger", False)], status_note="participants.status.forcedPending")
s.save("S2-detail-forced-pending")

# ---------------------------------------------------------------- dialog D1


def dialog(title, content, buttons, note_lines=(), dh=None, dw=640):
    """content(s, x, y, w) draws the body and returns the y below it."""
    s = Svg(W, H)
    header(s)
    s.text(40, 98, T("participants.list.title"), 24, True)
    s.rect(40, 170, 1200, 300, BG, LINE, 1, 0)
    s.el.append(f'<rect x="0" y="0" width="{W}" height="{H}" fill="#000" opacity="0.35"/>')
    x0 = (W - dw) // 2
    # measure by drawing to a scratch Svg
    tmp = Svg(W, H)
    yb = content(tmp, x0 + 28, 90, dw - 56)
    h = dh or (yb + 18 - 40 + 70)
    s.rect(x0, 40, dw, h, WHITE, INK, 1.5, 6)
    s.text(x0 + 28, 76, title, 18, True)
    s.line(x0, 92, x0 + dw, 92, LINE)
    content(s, x0 + 28, 108, dw - 56)
    bx = x0 + dw - 28
    for label, kind in reversed(buttons):
        w = int(width_of(label, 13, True) + 28)
        bx -= w
        s.button(bx, 40 + h - 50, label, kind)
        bx -= 10
    ny = max(40 + h + 16, 486)
    for n_ in note_lines:
        s.note(40, ny, 1200, n_)
        ny += 34
    return s


def confirm_body(s, x, y, w):
    y = s.para(x, y, w, T("offb.confirm.intro"), 14, True)
    y = s.para(x, y + 6, w, T("offb.confirm.checks"))
    y = s.para(x, y + 6, w, T("offb.confirm.effects"))
    y = s.para(x, y + 6, w, T("offb.confirm.final"), 13, True)
    y = s.para(x, y + 6, w, T("offb.confirm.participantId"), 12, False, MID)
    return y + 10


s = dialog(T("offb.confirm.title"), confirm_body,
           [(T("offb.confirm.cancel"), "secondary"), (T("offb.confirm.submit"), "danger")],
           ["D1 Confirmation, first off-boarding (OFFB-18 AC3). Focus starts on Cancel; Escape and Cancel close it without any call (AC5).",
            "Off-board sends one POST and is disabled from the first click (AC4)."])
s.save("D1-confirm")


def confirm_repeat_body(s, x, y, w):
    y = s.para(x, y, w, T("offb.confirmRepeat.intro"), 14, True)
    y = s.para(x, y + 6, w, T("offb.confirmRepeat.effects"))
    y = s.para(x, y + 6, w, T("offb.confirm.final"), 13, True)
    y = s.para(x, y + 6, w, T("offb.confirm.participantId"), 12, False, MID)
    return y + 10


s = dialog(T("offb.confirmRepeat.title"), confirm_repeat_body,
           [(T("offb.confirm.cancel"), "secondary"), (T("offb.confirmRepeat.submit"), "danger")],
           ["D1 Confirmation, repeat (OFFB-19 AC6, C20): asked again before every repeat; no call before Repeat off-boarding is chosen."])
s.save("D1-confirm-repeat")


def running_body(s, x, y, w):
    s.rect(x, y + 6, w, 10, LIGHT, LINE, 1, 5)
    s.rect(x, y + 6, w * 0.35, 10, "#888", "#888", 1, 5)
    y = s.para(x, y + 30, w, T("offb.running.body"))
    y = s.para(x, y + 6, w, T("offb.running.keepOpen"), 13, True)
    return y + 10


s = dialog(T("offb.running.title"), running_body, [],
           ["D1 Running (OFFB-18 AC8): indeterminate progress, no close button, Escape does nothing; a role=status region announces offb.running.aria.",
            "Leaving the page asks first (offb.running.leaveWarning, browser dialog). Ends in the result or an error state."], dh=230)
s.save("D1-running")

# ---------------------------------------------------------------- result states


def checks_table(s, x, y, w, rows):
    s.text(x, y + 14, T("offb.result.checks.heading"), 14, True)
    y += 24
    for check, outcome, count in rows:
        s.line(x, y, x + w, y, LINE)
        s.text(x, y + 22, T(f"offb.result.check.{check}"), 13, True)
        if outcome == "FAILED":
            label = T("offb.result.outcome.FAILED", activeCount=count)
        else:
            label = T(f"offb.result.outcome.{outcome}")
        mark = {"PASSED": "[ok]", "FAILED": "[x]", "NOT_POSSIBLE": "[?]", "NOT_APPLICABLE": "[-]"}[outcome]
        s.text(x + 270, y + 22, mark + " " + label, 13, outcome in ("FAILED", "NOT_POSSIBLE"))
        y += 32
        help_key = f"offb.result.outcome.{outcome}.help.{check}"
        if help_key in TEXTS:
            y = s.para(x + 270, y - 6, w - 270, T(help_key), 12, False, MID) + 4
    s.line(x, y, x + w, y, LINE)
    return y + 8


def completed_body(s, x, y, w, repeat=False, notification="QUEUED"):
    y = s.para(x, y, w, T("offb.result.completed.heading"), 16, True)
    y = s.para(x, y + 2, w, T("offb.result.completed.body"))
    y = s.para(x, y + 2, w, T("offb.result.statusNow", status=T("participants.status.OFFBOARDED")), 13, True)
    if repeat:
        s.text(x, y + 14, T("offb.result.checks.heading"), 14, True)
        y = s.para(x, y + 22, w, T("offb.result.checks.notRun"), 13, False, MID)
    else:
        y = checks_table(s, x, y + 6, w, [("ACTIVE_CONTRACTS", "PASSED", 0), ("ACTIVE_RESOURCE_DESCRIPTIONS", "PASSED", 0)])
    y = s.para(x, y + 4, w, T("offb.result.revokedCredentials", revokedCredentials=1 if repeat else 3))
    y = s.para(x, y, w, T("offb.result.disabledAccounts", disabledAccounts=0 if repeat else 1))
    y = s.para(x, y, w, T("offb.result.notification.label") + ": " + T(f"offb.result.notification.{notification}"),
               13, notification == "NO_ADDRESS")
    y = s.para(x, y + 4, w, T("offb.result.reference"), 12, False, MID)
    return y + 8


s = dialog(T("offb.result.title"), completed_body, [(T("offb.result.close"), "primary")],
           ["D1 Result COMPLETED (OFFB-19 AC1). Close returns to the list or detail, re-read from the Identity Provider: status Offboarded (AC11)."])
s.save("D1-result-completed")

s = dialog(T("offb.result.title"), lambda s_, x, y, w: completed_body(s_, x, y, w, True, "NO_ADDRESS"),
           [(T("offb.result.close"), "primary")],
           ["D1 Result COMPLETED after a repeat: checks not run again (AD-04), and no contact address (C12, notification NO_ADDRESS, OFFB-19 AC12, U7)."])
s.save("D1-result-completed-repeat")


def stopped_body(s, x, y, w, rows, forced_hint=False):
    y = s.para(x, y, w, T("offb.result.stopped.heading"), 16, True)
    y = s.para(x, y + 2, w, T("offb.result.stopped.body"))
    y = s.para(x, y + 2, w, T("offb.result.statusNow", status=T("participants.status.ACTIVE")), 13, True)
    y = checks_table(s, x, y + 6, w, rows)
    y = s.para(x, y + 4, w, T("offb.result.stopped.next"))
    if forced_hint:
        y = s.para(x, y + 4, w, T("offb.result.stopped.forcedHint"), 13, True)
    y = s.para(x, y + 4, w, T("offb.result.reference"), 12, False, MID)
    return y + 8


s = dialog(T("offb.result.title"),
           lambda s_, x, y, w: stopped_body(s_, x, y, w, [("ACTIVE_CONTRACTS", "FAILED", 2), ("ACTIVE_RESOURCE_DESCRIPTIONS", "FAILED", 3)]),
           [(T("offb.result.close"), "primary")],
           ["D1 Result STOPPED, both checks FAILED with their counts at the same time (OFFB-19 AC2, AC4). Status stays Active."])
s.save("D1-result-stopped-failed")

s = dialog(T("offb.result.title"),
           lambda s_, x, y, w: stopped_body(s_, x, y, w, [("ACTIVE_CONTRACTS", "NOT_POSSIBLE", 0), ("ACTIVE_RESOURCE_DESCRIPTIONS", "NOT_APPLICABLE", 0)], True),
           [(T("offb.result.close"), "secondary"), (T("offb.result.requestForced"), "outline-danger")],
           ["D1 Result STOPPED, a consumer whose agents could not be asked: NOT_POSSIBLE is shown apart from FAILED (OFFB-19 AC3); NOT_APPLICABLE is",
            "neither (AC7). Only NOT_POSSIBLE, no FAILED: the forced hint and Request forced off-boarding are offered (OFFB-27 AC1, P9); with a FAILED check they are not."], dw=720)
s.save("D1-result-stopped-not-possible")


def interrupted_body(s, x, y, w):
    y = s.para(x, y, w, T("offb.result.interrupted.heading"), 16, True)
    y = s.para(x, y + 2, w, T("offb.result.interrupted.body"))
    y = s.para(x, y + 2, w, T("offb.result.statusNow", status=T("participants.status.OFFBOARDING")), 13, True)
    y = checks_table(s, x, y + 6, w, [("ACTIVE_CONTRACTS", "PASSED", 0), ("ACTIVE_RESOURCE_DESCRIPTIONS", "PASSED", 0)])
    y = s.para(x, y + 4, w, T("offb.result.revokedCredentials", revokedCredentials=2))
    y = s.para(x, y, w, T("offb.result.failedRevocations", failedRevocations=1), 13, True)
    y = s.para(x, y, w, T("offb.result.disabledAccounts", disabledAccounts=0))
    y = s.para(x, y + 4, w, T("offb.result.reference"), 12, False, MID)
    return y + 8


s = dialog(T("offb.result.title"), interrupted_body,
           [(T("offb.result.close"), "secondary"), (T("offb.result.repeat"), "danger")],
           ["D1 Result INTERRUPTED (OFFB-19 AC5): status Offboarding, Repeat off-boarding opens the repeat confirmation (AC6).",
            "Exact counts (decision 8): every credential was tried; one could not be revoked, so the accounts were not handled. Failed counts show only when above 0."])
s.save("D1-result-interrupted")


def error_body(key, status_key, **kw):
    def body(s, x, y, w):
        y = s.para(x, y, w, T("offb.error.heading"), 16, True)
        y = s.para(x, y + 2, w, T(key, **kw))
        if status_key:
            y = s.para(x, y + 2, w, T("offb.result.statusNow", status=T(status_key)), 13, True)
        y = s.para(x, y + 4, w, T("offb.error.reference"), 12, False, MID)
        return y + 8
    return body


s = dialog(T("offb.result.title"), error_body("offb.error.resourceInUse", "participants.status.ACTIVE"),
           [(T("offb.result.close"), "primary")],
           ["D1 Error 409 resourceInUse (OFFB-19 AC9): no automatic retry. Other answers use the same layout with their own text (offb.error.*,",
            "AC10, AC13 to AC15); the status line is re-read (none after 401; after 404 the row is removed, U14). Reference = the problem's instance."])
s.save("D1-error-in-use")

s = dialog(T("offb.result.title"), error_body("offb.error.invalidState.offboarded", "participants.status.OFFBOARDED"),
           [(T("offb.result.close"), "primary")],
           ["D1 Error 409 invalidState (OFFB-19 AC8): the text is chosen from the re-read participant (Offboarded, authority, otherwise generic, U5)."])
s.save("D1-error-invalid-state")



FORG = {"organization": "Globex Data BV", "participantId": "5c0e7d8a-2b3f-4a91-b6c4-71d2e3f4a5b6"}


def forced_body(s, x, y, w):
    y = s.para(x, y, w, T("offb.result.forced.heading", **FORG), 16, True)
    y = s.para(x, y + 2, w, T("offb.result.forced.body"))
    y = s.para(x, y + 2, w, T("offb.forced.requestedBy") + "   " + T("offb.forced.confirmedBy"), 13, True)
    y = s.para(x, y, w, T("offb.forced.reason"), 13)
    y = s.para(x, y + 2, w, T("offb.result.statusNow", status=T("participants.status.OFFBOARDED")), 13, True)
    y = checks_table(s, x, y + 6, w, [("ACTIVE_CONTRACTS", "NOT_POSSIBLE", 0), ("ACTIVE_RESOURCE_DESCRIPTIONS", "NOT_APPLICABLE", 0)])
    y = s.para(x, y + 4, w, T("offb.result.revokedCredentials", revokedCredentials=1) + "   " + T("offb.result.disabledAccounts", disabledAccounts=1))
    y = s.para(x, y, w, T("offb.result.notification.label") + ": " + T("offb.result.notification.QUEUED"))
    y = s.para(x, y + 4, w, T("offb.result.reference", offboardingId="0193a702-2222-7b33-8c44-5d6e7f8a9b0c"), 12, False, MID)
    return y + 8


s = dialog(T("offb.result.title", organization="Globex Data BV"),
           lambda s_, x, y, w: forced_body(s_, x, y, w), [(T("offb.result.close"), "primary")],
           ["D1.8 Result FORCED (OFFB-27 AC6, P9): says it was forced, by whom and why; the checks show what could not be performed."], dw=720)
s.save("D1-result-forced")

# ---------------------------------------------------------------- forced off-boarding dialog D2 (validation decision 3)



def textarea(s, x, y, w, text, h=74):
    s.rect(x, y, w, h, WHITE, INK, 1, 2)
    s.para(x + 8, y + 2, w - 16, text, 13)
    return y + h + 6


def request_body(s, x, y, w):
    y = s.para(x, y, w, T("offb.forced.request.intro"), 14, True)
    s.text(x, y + 16, T("offb.result.check.ACTIVE_CONTRACTS"), 13, True)
    s.text(x + 270, y + 16, "[?] " + T("offb.result.outcome.NOT_POSSIBLE"), 13, True)
    y += 28
    y = s.para(x, y + 4, w, T("offb.forced.request.fourEyes"))
    y = s.para(x, y + 2, w, T("offb.forced.request.notFailed"), 13, True)
    y = s.para(x, y + 6, w, T("offb.forced.request.reason.label"), 13, True)
    y = textarea(s, x, y + 2, w, EX["reason"])
    y = s.para(x, y, w, T("offb.forced.request.reason.help"), 12, False, MID)
    y = s.para(x, y + 4, w, T("offb.confirm.participantId", **FORG), 12, False, MID)
    return y + 10


s = dialog(T("offb.forced.request.title", **FORG), request_body,
           [(T("offb.confirm.cancel"), "secondary"), (T("offb.forced.request.submit"), "danger")],
           ["D2.1 Request (OFFB-27 AC2, P1, P9): the reason is required (20 to 2000 characters); Send request stays disabled until it is valid.",
            "Focus starts on Cancel. Nothing changes until a second operator confirms. Error under the field: offb.forced.request.reason.error."], dw=720)
s.save("D2-request")


def sent_body(s, x, y, w):
    y = s.para(x, y, w, T("offb.forced.pending.heading"), 16, True)
    y = s.para(x, y + 2, w, T("offb.forced.pending.body"))
    y = s.para(x, y + 4, w, T("offb.forced.reason"), 13)
    y = s.para(x, y + 4, w, T("offb.forced.reference"), 12, False, MID)
    return y + 8


s = dialog(T("offb.forced.review.title", **FORG), sent_body, [(T("offb.result.close"), "primary")],
           ["D2.2 Request sent (OFFB-27 AC2, P9): the request waits for another operator until it expires. Cancelled (D2.5) uses this layout with offb.forced.cancelled."])
s.save("D2-request-sent")


def review_body(own):
    def body(s, x, y, w):
        y = s.para(x, y, w, T("offb.forced.review.intro"), 14, True)
        y = s.para(x, y + 4, w, T("offb.forced.reason"), 13)
        s.text(x, y + 16, T("offb.result.check.ACTIVE_CONTRACTS"), 13, True)
        s.text(x + 270, y + 16, "[?] " + T("offb.result.outcome.NOT_POSSIBLE"), 13, True)
        y += 28
        y = s.para(x, y + 4, w, T("offb.forced.review.expires"))
        if own:
            y = s.para(x, y + 4, w, T("offb.forced.review.ownRequest"), 13, True)
        else:
            y = s.para(x, y + 4, w, T("offb.forced.review.effects"))
            y = s.para(x, y + 4, w, T("offb.confirm.final"), 13, True)
        y = s.para(x, y + 4, w, T("offb.forced.reference"), 12, False, MID)
        return y + 10
    return body


s = dialog(T("offb.forced.review.title", **FORG), review_body(False),
           [(T("offb.result.close"), "secondary"), (T("offb.forced.review.cancelRequest"), "secondary"), (T("offb.forced.review.confirm"), "danger")],
           ["D2.3 Review by another operator (OFFB-27 AC4, P1, P9): requester, time, reason as typed, expiry. Focus starts on Close.",
            "Confirm sends one call and moves to D1.3 running, then D1.8 FORCED (or D1.5 when a check now finds something active)."], dw=720)
s.save("D2-review")

s = dialog(T("offb.forced.review.title", **FORG), review_body(True),
           [(T("offb.result.close"), "secondary"), (T("offb.forced.review.cancelRequest"), "secondary")],
           ["D2.4 Review by the requester (OFFB-27 AC5, F1): no confirm button; another operator must confirm. The server refuses the requester too (409 sameOperator)."], dw=720)
s.save("D2-review-own")

# ---------------------------------------------------------------- e-mail

EMAIL = {"organization": "ACME Corp", "dataSpaceName": "Example Health Data Space",
         "offboardedAt": "4 December 2026", "governanceAuthorityName": "Example Governance Authority",
         "governanceAuthorityContact": "support@ga.example", "participantId": "26fa5d4f-ff89-490d-ba3e-fac0a33cb26f",
         "offboardingId": "0193a6f2-6c1e-7a51-9b0e-3f2d4c8a1b77"}
s = Svg(900, 640)
s.rect(20, 20, 860, 560, WHITE, INK, 1.5, 4)
s.text(44, 54, "To: legal@acme.example", 13, False, MID)
s.para(44, 64, 812, "Subject: " + T("offb.email.subject", **EMAIL), 14, True)
s.line(20, 110, 880, 110, LINE)
y = 124
for k in ["greeting", "what", "effects", "final", "contact", "reference"]:
    y = s.para(44, y, 812, T(f"offb.email.body.{k}", **EMAIL)) + 8
s.note(20, 594, 860, "E1 E-mail to the participant (OFFB-12, OB-R12): plain text, placeholders filled; sent through the Notification Service.")
s.save("E1-email")

# ---------------------------------------------------------------- PNG

if "--png" in sys.argv:
    from playwright.sync_api import sync_playwright
    with sync_playwright() as p:
        b = p.chromium.launch()
        pg = b.new_page()
        for name in OUT:
            svg = (HERE / f"{name}.svg").read_text()
            m = re.search(r'width="(\d+)" height="(\d+)"', svg)
            pg.set_viewport_size({"width": int(m.group(1)), "height": int(m.group(2))})
            pg.set_content(f'<html><body style="margin:0">{svg}</body></html>')
            pg.locator("svg").screenshot(path=str(HERE / f"{name}.png"))
        b.close()
print("\n".join(OUT))
