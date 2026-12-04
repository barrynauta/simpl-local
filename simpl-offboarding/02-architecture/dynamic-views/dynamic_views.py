#!/usr/bin/env python3
"""Dynamic views of BP-OB (off-boarding) in ArchiMate: business process steps linked to the
application components that carry them out, in the style of the BP03A dynamic views.

Makes one combined model with the step 1 business process views and the four dynamic views:
- bp-ob-architecture.xml: ArchiMate Model Exchange File Format (3.1); in Archi: File > Import > Open Exchange XML Model;
- media/bp-ob-dv-<n>.svg and .png: the dynamic views as figures.

The business elements (steps, roles) come from 01-requirements/business-process/views.py, so both
steps use the same ids. Run: PLAYWRIGHT_PY=... python3 dynamic_views.py
"""
import html
import importlib.util
import os
import subprocess
from pathlib import Path

HERE = Path(__file__).resolve().parent
STEP1 = HERE.parents[1] / "01-requirements/business-process/views.py"
spec = importlib.util.spec_from_file_location("step1", STEP1)
s1 = importlib.util.module_from_spec(spec)
spec.loader.exec_module(s1)

E = dict(s1.E)
E.update({
    "r-gar": ("BusinessRole", "Governance Authority Representative", "Operator with role IATTR_M (A7)."),
    "g-ga": ("Grouping", "Governance Authority Simpl-Open Agent", ""),
    "g-pa": ("Grouping", "Participant Simpl-Open Agent (each agent of the participant)", "A2: how the GA reaches these agents is being validated."),
    "c-fe": ("ApplicationComponent", "Identity Provider Frontend", "Participant list; changed: Off-board action."),
    "c-ob": ("ApplicationComponent", "Offboarding", "New component (AD-01)."),
    "sv-ob": ("ApplicationService", "Offboarding Service", ""),
    "c-idp": ("ApplicationComponent", "Identity Provider", "Changed: participant status; refuses new credentials when not Active."),
    "c-cat": ("ApplicationComponent", "Catalogue", "Changed: active resource description check; refuses publication for inactive issuers."),
    "c-cm": ("ApplicationComponent", "Contract Manager", "Changed: active contract check over Tier 2."),
    "c-edc": ("ApplicationComponent", "EDC Connector", "Reused, unchanged."),
    "c-ejbca": ("ApplicationComponent", "EJBCA", "Reused, unchanged."),
    "sv-ns": ("ApplicationService", "Notification Service", "Reused, unchanged (Kafka topic notifications)."),
    "p-fe": ("ApplicationProcess", "Off-board Participant", ""),
    "f-sel": ("ApplicationFunction", "Select Participant", ""), "f-conf": ("ApplicationFunction", "Confirm Off-boarding", ""),
    "f-res": ("ApplicationFunction", "Show Attempt Result", ""),
    "p-start": ("ApplicationProcess", "Start Off-boarding", ""),
    "f-role": ("ApplicationFunction", "Check Caller Role", ""), "f-lock": ("ApplicationFunction", "Lock Participant", ""),
    "f-readp": ("ApplicationFunction", "Read Participant", ""),
    "f-getp": ("ApplicationFunction", "Get Participant", ""),
    "p-check": ("ApplicationProcess", "Run Checks", ""),
    "f-cc": ("ApplicationFunction", "Check Active Contracts", ""), "f-crd": ("ApplicationFunction", "Check Active Resource Descriptions", ""),
    "p-report": ("ApplicationProcess", "Report Failed Checks", ""),
    "f-rec": ("ApplicationFunction", "Record Attempt", ""), "f-ans": ("ApplicationFunction", "Answer Stopped Result", ""),
    "f-cac": ("ApplicationFunction", "Count Active Contracts", ""), "f-neg": ("ApplicationFunction", "List Open Negotiations", ""),
    "f-ard": ("ApplicationFunction", "Count Active Resource Descriptions", ""),
    "p-close": ("ApplicationProcess", "Close Participant", ""),
    "f-mark": ("ApplicationFunction", "Mark Offboarding", ""), "f-revall": ("ApplicationFunction", "Revoke Every Credential", "Every credential is tried, also after a failure; any failure skips the accounts and Offboarded and ends Interrupted with exact counts (decision 8)."),
    "f-susp": ("ApplicationFunction", "Suspend Valid Credentials", "Right after the mark, in one step, before the first revocation (AD-23, decision 4)."),
    "f-done": ("ApplicationFunction", "Mark Offboarded", ""), "f-rec2": ("ApplicationFunction", "Record Attempt", ""),
    "f-outbox": ("ApplicationFunction", "Queue Notification", ""),
    "f-status": ("ApplicationFunction", "Change Participant Status", ""), "f-revoke": ("ApplicationFunction", "Suspend or Revoke Credential", ""),
    "f-block": ("ApplicationFunction", "Refuse New Credentials", ""), "f-cert": ("ApplicationFunction", "Revoke Certificate", ""),
    "f-refuse": ("ApplicationFunction", "Refuse Publication by Inactive Issuer", ""),
    "c-ur": ("ApplicationComponent", "Users and Roles", "Changed: new service scope user:disable on updateUserById and the lookup (AD-21, decision 2)."),
    "f-dis": ("ApplicationFunction", "Disable Recorded Tier 1 Accounts (user:disable)", "Exactly the recorded user ids; each one tried (AD-21)."),
    "c-onb": ("ApplicationComponent", "Onboarding", "Changed: records the Tier 1 user ids it creates, linked to the participant; one-time backfill by e-mail (AD-21, decision 1)."),
    "f-uids": ("ApplicationFunction", "Serve Tier 1 User Ids", ""),
    "p-ffe": ("ApplicationProcess", "Force Off-boarding", ""),
    "f-req": ("ApplicationFunction", "Request Forced Off-boarding", "With a mandatory reason, after a stop on NOT_POSSIBLE only (F2)."),
    "f-rev": ("ApplicationFunction", "Review Forced Request", ""),
    "f-cfm": ("ApplicationFunction", "Confirm Forced Off-boarding (another IATTR_M user)", "By another user with IATTR_M, never the requester (F1)."),
    "p-force": ("ApplicationProcess", "Forced Off-boarding", "AD-20, decision 3."),
    "f-creq": ("ApplicationFunction", "Record Forced Request", "PENDING, expires after 3 working days (F3)."),
    "f-4e": ("ApplicationFunction", "Check Second Operator", "409 sameOperator when the requester confirms."),
    "f-rerun": ("ApplicationFunction", "Run Checks Again", "A FAILED check stops it; NOT_POSSIBLE does not (F2)."),
    "f-forced": ("ApplicationFunction", "Close Participant (result FORCED)", "As dynamic view 3: mark, suspend, revoke, accounts, Offboarded, e-mail (F4)."),
    "d-freq": ("DataObject", "Forced Off-boarding Request", "Requester, reason, state, expiry; confirmer once confirmed."),
    "p-notify": ("ApplicationProcess", "Notify Participant", ""),
    "f-relay": ("ApplicationFunction", "Relay Outbox Message", ""), "f-pub": ("ApplicationFunction", "Publish Email Notification", ""),
    "d-part": ("DataObject", "Participant", ""), "d-agent": ("DataObject", "Participant Agent (Tier 2 FQDN)", "Recorded from the CSR when a credential is issued (AD-19)."), "d-cred": ("DataObject", "Credential", ""), "d-att": ("DataObject", "Offboarding Attempt", ""),
    "d-rd": ("DataObject", "Resource Description", ""), "d-ctr": ("DataObject", "Contract", ""), "d-neg": ("DataObject", "Contract Negotiation", ""),
})

N = lambda i, x, y, w, h, kids=(): (i, x, y, w, h, list(kids))
DV = [
 ("dv1", "BP-OB dynamic view 1: select participant & confirm (BP-OB.01)", 1900, 760,
  [N("s01", 10, 60, 170, 90), N("r-gar", 10, 330, 170, 75),
   N("g-ga", 250, 10, 1400, 700, [
     N("c-fe", 50, 70, 260, 560, [N("p-fe", 15, 40, 230, 300, [N("f-sel", 15, 50, 200, 60), N("f-conf", 15, 160, 200, 60)]),
                                  N("f-res", 30, 430, 200, 60)]),
     N("c-ob", 420, 70, 300, 560, [N("sv-ob", 15, 35, 270, 500, [N("p-start", 15, 40, 240, 230, [N("f-role", 20, 50, 200, 60), N("f-lock", 20, 140, 200, 60)]),
                                                                N("f-readp", 35, 330, 200, 60)])]),
     N("c-idp", 840, 380, 260, 150, [N("f-getp", 30, 50, 200, 60)]),
     N("d-part", 1200, 340, 150, 65), N("d-agent", 1200, 470, 170, 70)]),
   N("s02", 1710, 120, 170, 90)],
  [("Assignment", "r-gar", "f-sel", ""), ("Flow", "f-sel", "f-conf", ""), ("Triggering", "f-conf", "p-start", "POST offboardings"),
   ("Flow", "f-role", "f-lock", ""), ("Flow", "p-start", "f-readp", ""), ("Triggering", "f-readp", "f-getp", ""),
   ("Access", "f-getp", "d-part", ""), ("Access", "f-getp", "d-agent", ""), ("Serving", "p-fe", "s01", ""), ("Flow", "p-start", "s02", ""), ("Flow", "p-start", "f-res", "result")]),
 ("dv2", "BP-OB dynamic view 2: verify & report (BP-OB.02 to BP-OB.04)", 1900, 1060,
  [N("s02", 10, 110, 170, 90), N("s03", 10, 320, 170, 105), N("s04", 10, 830, 170, 80),
   N("g-ga", 230, 10, 960, 1000, [
     N("c-ob", 40, 60, 320, 900, [N("sv-ob", 15, 35, 290, 840, [
        N("p-check", 15, 40, 260, 400, [N("f-cc", 30, 70, 200, 60), N("f-crd", 30, 280, 200, 60)]),
        N("p-report", 15, 520, 260, 260, [N("f-rec", 30, 60, 200, 60), N("f-ans", 30, 160, 200, 60)])])]),
     N("c-cat", 480, 300, 270, 160, [N("f-ard", 35, 55, 200, 70)]),
     N("d-rd", 800, 340, 130, 65), N("d-att", 480, 640, 170, 65)]),
   N("g-pa", 1240, 10, 640, 660, [
     N("c-cm", 40, 80, 280, 170, [N("f-cac", 40, 55, 200, 70)]),
     N("c-edc", 40, 380, 280, 170, [N("f-neg", 40, 55, 200, 70)]),
     N("d-ctr", 420, 130, 150, 65), N("d-neg", 420, 430, 170, 65)])],
  [("Triggering", "f-cc", "f-cac", "Tier 2 mTLS, each agent by FQDN"), ("Access", "f-cac", "d-ctr", ""), ("Triggering", "f-cac", "f-neg", ""),
   ("Access", "f-neg", "d-neg", ""), ("Flow", "f-cc", "f-crd", "provider"), ("Triggering", "f-crd", "f-ard", ""), ("Access", "f-ard", "d-rd", ""),
   ("Flow", "p-check", "p-report", "failed or not possible"), ("Flow", "f-rec", "f-ans", ""), ("Access", "f-rec", "d-att", ""),
   ("Serving", "f-cc", "s02", ""), ("Serving", "f-crd", "s03", ""), ("Serving", "p-report", "s04", "")]),
 ("dv3", "BP-OB dynamic view 3: revoke credentials & close (BP-OB.05)", 1900, 1140,
  [N("s05", 10, 60, 170, 100),
   N("g-ga", 230, 10, 1450, 1090, [
     N("c-ob", 40, 60, 300, 820, [N("sv-ob", 15, 35, 270, 760, [N("p-close", 15, 40, 240, 690, [
        N("f-mark", 20, 40, 200, 60), N("f-susp", 20, 145, 200, 60), N("f-revall", 20, 250, 200, 60), N("f-done", 20, 355, 200, 60),
        N("f-rec2", 20, 460, 200, 60), N("f-outbox", 20, 565, 200, 60)])])]),
     N("d-att", 400, 570, 150, 65),
     N("c-idp", 600, 60, 300, 560, [N("f-status", 50, 60, 200, 60), N("f-block", 50, 200, 200, 60), N("f-revoke", 50, 400, 200, 60)]),
     N("c-ejbca", 600, 700, 300, 160, [N("f-cert", 50, 55, 200, 65)]),
     N("d-part", 1000, 110, 150, 65), N("d-cred", 1000, 440, 150, 65),
     N("c-cat", 1000, 640, 400, 170, [N("f-refuse", 100, 55, 200, 75)]),
     N("d-rd", 1230, 470, 150, 65),
     N("c-ur", 360, 730, 220, 150, [N("f-dis", 10, 55, 200, 65)]),
     N("c-onb", 360, 920, 220, 150, [N("f-uids", 10, 55, 200, 65)])]),
   N("s06", 10, 880, 170, 90)],
  [("Triggering", "f-mark", "f-status", "OFFBOARDING"), ("Flow", "f-mark", "f-susp", ""), ("Triggering", "f-susp", "f-revoke", "each Valid: SUSPENDED", [(740, 320), (740, 485)]),
   ("Flow", "f-susp", "f-revall", ""), ("Triggering", "f-revall", "f-revoke", "each credential: REVOKED"),
   ("Triggering", "f-revoke", "f-cert", ""), ("Access", "f-revoke", "d-cred", ""), ("Access", "f-status", "d-part", ""),
   ("Triggering", "f-revall", "f-dis", "", [(580, 425), (580, 827)]),
   ("Triggering", "f-revall", "f-uids", "Tier 1 user ids", [(560, 425), (560, 1017)]), ("Flow", "f-revall", "f-done", "all revoked"), ("Flow", "f-done", "f-rec2", ""), ("Flow", "f-rec2", "f-outbox", ""),
   ("Access", "f-rec2", "d-att", ""), ("Triggering", "f-done", "f-status", "OFFBOARDED", [(800, 530), (800, 160)]), ("Access", "f-refuse", "d-rd", ""),
   ("Serving", "p-close", "s05", ""), ("Flow", "f-outbox", "s06", "")]),
 ("dv4", "BP-OB dynamic view 4: notify participant (BP-OB.06, BP-OB.07)", 1500, 560,
  [N("s06", 10, 60, 170, 90),
   N("g-ga", 230, 10, 800, 500, [
     N("c-ob", 40, 60, 320, 400, [N("sv-ob", 15, 35, 290, 340, [N("p-notify", 15, 40, 260, 270, [N("f-relay", 30, 60, 200, 60), N("f-pub", 30, 170, 200, 60)])])]),
     N("sv-ns", 500, 230, 230, 75)]),
   N("s07", 1200, 230, 170, 75)],
  [("Flow", "f-relay", "f-pub", ""), ("Triggering", "f-pub", "sv-ns", "topic notifications"), ("Serving", "p-notify", "s06", ""),
   ("Flow", "sv-ns", "s07", "e-mail")]),
 ("dv5", "BP-OB dynamic view 5: forced off-boarding with four eyes (BP-OB.08, BP-OB.09)", 1900, 980,
  [N("s08", 10, 175, 170, 100), N("s09", 10, 530, 170, 100),
   N("g-ga", 230, 10, 1440, 940, [
     N("c-fe", 50, 70, 300, 720, [N("p-ffe", 15, 40, 270, 640, [
        N("f-req", 35, 75, 200, 60), N("f-rev", 35, 280, 200, 60), N("f-cfm", 35, 430, 200, 60)])]),
     N("c-ob", 470, 70, 360, 790, [N("sv-ob", 15, 35, 330, 730, [N("p-force", 15, 40, 300, 660, [
        N("f-creq", 50, 40, 200, 60), N("f-4e", 50, 395, 200, 60), N("f-rerun", 50, 480, 200, 60), N("f-forced", 50, 580, 200, 60)])])]),
     N("d-freq", 950, 180, 200, 70), N("d-att", 950, 820, 170, 65)]),
   N("s05", 1710, 715, 170, 100)],
  [("Triggering", "f-req", "f-creq", "POST forcedOffboardingRequests"), ("Access", "f-creq", "d-freq", ""),
   ("Flow", "f-creq", "f-rev", "pending"), ("Flow", "f-rev", "f-cfm", ""), ("Triggering", "f-cfm", "f-4e", "POST confirmation"),
   ("Access", "f-4e", "d-freq", ""), ("Flow", "f-4e", "f-rerun", ""), ("Flow", "f-rerun", "f-forced", "nothing FAILED"),
   ("Access", "f-forced", "d-att", "", [(880, 862)]), ("Serving", "f-req", "s08", ""), ("Serving", "f-cfm", "s09", ""),
   ("Flow", "f-forced", "s05", "as dynamic view 3")]),
]

FILL = dict(s1.FILL)
FILL.update({"ApplicationComponent": ("#b5ffff", "#5fb3b3"), "ApplicationProcess": ("#b5ffff", "#5fb3b3"), "ApplicationFunction": ("#b5ffff", "#5fb3b3"),
             "ApplicationService": ("#b5ffff", "#5fb3b3"), "DataObject": ("#b5ffff", "#5fb3b3")})
APP = {"ApplicationComponent", "ApplicationProcess", "ApplicationFunction", "ApplicationService", "DataObject"}
FONT = "Segoe UI, Inter, Arial, sans-serif"


def icon(kind, x, y, w):
    ix, iy = x + w - 28, y + 7
    if kind == "ApplicationComponent":
        return f'<rect x="{ix+4}" y="{iy}" width="14" height="16" fill="none" stroke="#333"/><rect x="{ix}" y="{iy+3}" width="8" height="3.5" fill="#fff" stroke="#333"/><rect x="{ix}" y="{iy+9.5}" width="8" height="3.5" fill="#fff" stroke="#333"/>'
    if kind == "ApplicationFunction":
        return f'<path d="M{ix+2} {iy+16} v-10 l7 -6 l7 6 v10 l-7 -5 z" fill="none" stroke="#333" stroke-width="1.2"/>'
    if kind == "ApplicationService":
        return f'<rect x="{ix}" y="{iy+2}" width="20" height="11" rx="5.5" fill="none" stroke="#333" stroke-width="1.2"/>'
    if kind == "DataObject":
        return f'<rect x="{ix}" y="{iy}" width="18" height="14" fill="none" stroke="#333"/><line x1="{ix}" y1="{iy+4}" x2="{ix+18}" y2="{iy+4}" stroke="#333"/>'
    if kind == "ApplicationProcess":
        return s1.icon("BusinessProcess", x, y, w)
    if kind == "Grouping":
        return f'<path d="M{ix} {iy+3} h7 l2 2 h9 v11 h-18 z" fill="none" stroke="#333" stroke-width="1.1"/>'
    return s1.icon(kind, x, y, w)


def shape(kind, x, y, w, h, name, container):
    f, s = FILL[kind]
    size = 14
    if kind == "Grouping":
        return (f'<rect x="{x}" y="{y}" width="{w}" height="{h}" fill="none" stroke="#999" stroke-dasharray="6 4" stroke-width="1.2"/>'
                f'<text x="{x+8}" y="{y+18}" font-family="{FONT}" font-size="15" fill="#000">{html.escape(name)}</text>' + icon(kind, x, y, w))
    if kind == "DataObject":
        body = f'<rect x="{x}" y="{y}" width="{w}" height="{h}" fill="{f}" stroke="{s}" stroke-width="1.2"/>'
    elif kind == "ApplicationComponent":
        body = f'<rect x="{x}" y="{y}" width="{w}" height="{h}" fill="{f}" stroke="{s}" stroke-width="1.2"/>'
    elif kind == "ApplicationService":
        body = f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{min(28, h/2)}" fill="{f}" stroke="{s}" stroke-width="1.2"/>'
    elif kind in ("ApplicationProcess", "ApplicationFunction"):
        body = f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="10" fill="{f}" stroke="{s}" stroke-width="1.2"/>'
    elif kind == "BusinessRole" and not container:
        return (f'<rect x="{x}" y="{y}" width="{w}" height="{h}" fill="#ffffb5" stroke="#c9c97f" stroke-width="1.2"/>'
                + s1.icon("BusinessRole", x, y, w) + s1.text_block(x, y, w, h, name, size))
    else:
        return s1.shape(kind, x, y, w, h, name, container).replace('font-size="16"', 'font-size="14"')
    return body + icon(kind, x, y, w) + s1.text_block(x, y, w, h, name, size, top=container or kind == "ApplicationComponent")


MARK = {"Flow": ("6 5", "fa"), "Triggering": ("", "fa"), "Serving": ("", "oa"), "Access": ("2 3", "sa"), "Realization": ("2 4", "ha"), "Assignment": ("", "fa")}


def svg(nodes, conns, W, H):
    flat = s1.flatten(nodes)
    parents = {p for (_, _, _, _, p) in flat.values() if p}
    o = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}"><rect width="{W}" height="{H}" fill="#fff"/><defs>'
         '<marker id="fa" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="8" markerHeight="8" orient="auto"><path d="M0 0 L10 5 L0 10 z" fill="#000"/></marker>'
         '<marker id="oa" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="9" markerHeight="9" orient="auto"><path d="M0 0 L10 5 L0 10" fill="none" stroke="#000" stroke-width="1.3"/></marker>'
         '<marker id="sa" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto"><path d="M0 1 L9 5 L0 9" fill="none" stroke="#000" stroke-width="1.2"/></marker>'
         '<marker id="ha" viewBox="0 0 12 12" refX="11" refY="6" markerWidth="14" markerHeight="14" orient="auto"><path d="M0 0 L11 6 L0 12 z" fill="#fff" stroke="#000"/></marker>'
         '<marker id="dot" viewBox="0 0 10 10" refX="5" refY="5" markerWidth="7" markerHeight="7"><circle cx="5" cy="5" r="4" fill="#000"/></marker></defs>']

    def depth(n):
        d = 0
        while flat[n][4]:
            n = flat[n][4]; d += 1
        return d
    for n in sorted(flat, key=depth):
        x, y, w, h, _ = flat[n]
        o.append(shape(E[n][0], x, y, w, h, E[n][1], n in parents))
    for c in conns:
        rel, a, b, label = c[:4]
        A, B = flat[a][:4], flat[b][:4]
        if len(c) > 4:  # waypoints
            pts = c[4]
            x1, y1 = s1.anchor(A, (pts[0][0], pts[0][1], 0, 0)); x2, y2 = s1.anchor(B, (pts[-1][0], pts[-1][1], 0, 0))
            dash, mk = MARK[rel]
            d = f"M{x1} {y1} " + " ".join(f"L{px} {py}" for px, py in pts) + f" L{x2} {y2}"
            o.append(f'<path d="{d}" fill="none" stroke="#000" stroke-width="1.3"' + (f' stroke-dasharray="{dash}"' if dash else "") + f' marker-end="url(#{mk})"/>')
            if label:
                o.append(f'<text x="{pts[0][0]+6}" y="{(pts[0][1]+pts[-1][1])/2}" font-family="{FONT}" font-size="13" fill="#000" paint-order="stroke" stroke="#fff" stroke-width="4">{html.escape(label)}</text>')
            continue
        x1, y1 = s1.anchor(A, B); x2, y2 = s1.anchor(B, A)
        dash, mk = MARK[rel]
        path = f"M{x1} {y1} L{x2} {y2}" if abs(x1 - x2) < 2 or abs(y1 - y2) < 2 else f"M{x1} {y1} L{(x1+x2)/2} {y1} L{(x1+x2)/2} {y2} L{x2} {y2}" if abs(y1 - y2) < abs(x1 - x2) or True else ""
        if abs(x1 - x2) >= 2 and abs(y1 - y2) >= 2 and x1 == A[0] + A[2] / 2:  # leaves top or bottom
            path = f"M{x1} {y1} L{x1} {(y1+y2)/2} L{x2} {(y1+y2)/2} L{x2} {y2}"
        start = ' marker-start="url(#dot)"' if rel == "Assignment" else ""
        o.append(f'<path d="{path}" fill="none" stroke="#000" stroke-width="1.3"' + (f' stroke-dasharray="{dash}"' if dash else "") + f' marker-end="url(#{mk})"{start}/>')
        if label:
            lx, ly = ((x1 + x2) / 2, min(y1, y2) - 6) if abs(y1 - y2) < 3 else ((x1 + x2) / 2 + 6, (y1 + y2) / 2)
            o.append(f'<text x="{lx}" y="{ly}" text-anchor="{"middle" if abs(y1 - y2) < 3 else "start"}" font-family="{FONT}" font-size="13" fill="#000" paint-order="stroke" stroke="#fff" stroke-width="4">{html.escape(label)}</text>')
    o.append("</svg>")
    return "".join(o)


def model_xml(views):
    q = lambda t: html.escape(t, quote=True)
    rel, ids = [], {}
    for _, _, _, _, nodes, conns in views:
        for c in conns:
            t, a, b, label = c[:4]
            if (t, a, b) not in ids:
                ids[(t, a, b)] = f"rel-{len(ids)+1}"; rel.append((ids[(t, a, b)], t, a, b, label))
    x = ['<?xml version="1.0" encoding="UTF-8"?>',
         '<model xmlns="http://www.opengroup.org/xsd/archimate/3.0/" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" '
         'xsi:schemaLocation="http://www.opengroup.org/xsd/archimate/3.0/ http://www.opengroup.org/xsd/archimate/3.1/archimate3_Diagram.xsd" identifier="bp-ob-architecture">',
         '<name xml:lang="en">BP-OB Off-boarding: business process and dynamic views</name>',
         '<documentation xml:lang="en">Step 1 business process views and step 2 dynamic views of simpl-offboarding. Generated by dynamic_views.py.</documentation>', "<elements>"]
    for eid, (t, n, d) in E.items():
        extra = ' junctionType="or"' if t == "Junction" else ""
        x.append(f'<element identifier="{eid}" xsi:type="{t}"{extra}><name xml:lang="en">{q(n)}</name>' + (f'<documentation xml:lang="en">{q(d)}</documentation>' if d else "") + "</element>")
    x.append("</elements><relationships>")
    for i, t, a, b, label in rel:
        x.append(f'<relationship identifier="{i}" source="{a}" target="{b}" xsi:type="{t}">' + (f'<name xml:lang="en">{q(label)}</name>' if label else "") + "</relationship>")
    x.append("</relationships><views><diagrams>")
    for vid, vname, _, _, nodes, conns in views:
        x.append(f'<view identifier="{vid}" xsi:type="Diagram"><name xml:lang="en">{q(vname)}</name>')

        def emit(ns, ox=0, oy=0):
            for nid, nx, ny, w, h, kids in ns:
                x.append(f'<node identifier="{vid}-{nid}" elementRef="{nid}" xsi:type="Element" x="{ox+nx}" y="{oy+ny}" w="{w}" h="{h}">')
                emit(kids, ox + nx, oy + ny)
                x.append("</node>")
        emit(nodes)
        for c in conns:
            t, a, b, label = c[:4]
            x.append(f'<connection identifier="{vid}-{ids[(t, a, b)]}" relationshipRef="{ids[(t, a, b)]}" xsi:type="Relationship" source="{vid}-{a}" target="{vid}-{b}"/>')
        x.append("</view>")
    x.append("</diagrams></views></model>")
    return "\n".join(x) + "\n"


def main():
    views = [("v1", "BP-OB figure 1: overview", 870, 920, s1.V1_NODES, s1.V1_CONN), ("v2", "BP-OB figure 2: detailed", 1280, 1550, s1.V2_NODES, s1.V2_CONN)] + \
            [(vid, name, W, H, nodes, conns) for vid, name, W, H, nodes, conns in DV]
    (HERE / "bp-ob-architecture.xml").write_text(model_xml(views), encoding="utf-8")
    jobs = []
    for i, (vid, name, W, H, nodes, conns) in enumerate(DV, 1):
        p = HERE / "media" / f"bp-ob-dv-{i}.svg"
        p.write_text(svg(nodes, conns, W, H), encoding="utf-8")
        jobs.append(f"{p}|{p.with_suffix('.png')}|{W}|{H}")
    py = os.environ.get("PLAYWRIGHT_PY")
    if py:
        script = ("import sys\nfrom playwright.sync_api import sync_playwright\nwith sync_playwright() as p:\n b=p.chromium.launch()\n"
                  " for svg,png,w,h in [a.split('|') for a in sys.argv[1:]]:\n  pg=b.new_page(viewport={'width':int(w),'height':int(h)})\n"
                  "  pg.set_content('<html><body style=\"margin:0\">'+open(svg).read()+'</body></html>'); pg.screenshot(path=png, animations='disabled', timeout=60000)\n b.close()\n")
        subprocess.run([py, "-c", script, *jobs], check=True)
    print("written")


if __name__ == "__main__":
    main()
