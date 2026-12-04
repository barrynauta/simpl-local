#!/usr/bin/env python3
"""Dynamic views of BP-OB (off-boarding) in ArchiMate: business process steps linked to the
application components that carry them out, in the style of the BP03A dynamic views.

Makes one combined model with the step 1 business process views and the four dynamic views:
- bp-ob-architecture.xml: ArchiMate Model Exchange File Format (3.1); in Archi: File > Import > Open Exchange XML Model;
- media/bp-ob-dv-<n>.svg and .png: the dynamic views as figures.

The business elements (steps, roles) come from 01-requirements/business-process/views.py, so both
steps use the same ids: the step 1 elements, relationships (rel-n) and notes are taken over unchanged,
and the relationships of the dynamic views have their own prefix (dv-rel-n). Every nesting in a view is
backed by a permitted relationship (views.py NEST); junctions are not nested.
Run: PLAYWRIGHT_PY=... python3 dynamic_views.py
Schema check: ARCHIMATE_XSD_DIR=<folder with archimate3_Diagram.xsd and xml.xsd> (xmllint, offline).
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
    "g-pa": ("Grouping", "Participant Simpl-Open Agent (each agent of the participant)", "AD-19: reached at the Tier 2 FQDN that the Identity Provider recorded when it issued the agent's credential."),
    "c-fe": ("ApplicationComponent", "Identity Provider Frontend", "Participant list; changed: Off-board action."),
    "c-ob": ("ApplicationComponent", "Offboarding", "New component (AD-01)."),
    "sv-ob": ("ApplicationService", "Offboarding Service", ""),
    "c-idp": ("ApplicationComponent", "Identity Provider", "Changed: participant status; refuses new credentials when not Active."),
    "c-cat": ("ApplicationComponent", "Catalogue", "Changed: active resource description check; refuses publication (addSelfDescription, addResource) for an issuer not Active; approval only if BP05B 5B.5.13 is built."),
    "c-cm": ("ApplicationComponent", "Contract Manager", "Changed: active contract check over Tier 2."),
    "c-edc": ("ApplicationComponent", "EDC Connector", "Reused, unchanged; reached only through the EDC Connector Adapter."),
    "c-adp": ("ApplicationComponent", "EDC Connector Adapter", "Reused; the query for negotiations still to be confirmed (O4)."),
    "f-adp": ("ApplicationFunction", "Query Negotiations", "Negotiations not FINALIZED or TERMINATED (O4)."),
    "c-ejbca": ("ApplicationComponent", "EJBCA", "Reused, unchanged."),
    "sv-ns": ("ApplicationService", "Notification Service", "Reused; newly deployed on the governance authority agent (A14). Consumes the topic notifications."),
    "p-fe": ("ApplicationProcess", "Off-board Participant", ""),
    "f-sel": ("ApplicationFunction", "Select Participant", ""), "f-conf": ("ApplicationFunction", "Confirm Off-boarding", ""),
    "f-res": ("ApplicationFunction", "Show Attempt Result", "Shows the answer of the Offboarding Service: the attempt (COMPLETED, STOPPED, INTERRUPTED, FORCED) or an error."),
    "p-start": ("ApplicationProcess", "Start Off-boarding", ""),
    "f-role": ("ApplicationFunction", "Check Caller Role", ""), "f-lock": ("ApplicationFunction", "Lock Participant", ""),
    "f-readp": ("ApplicationFunction", "Read Participant", "Status, roles and agents. Active: run the checks. Offboarding: a repeat, the checks are not run again (AD-04)."),
    "f-getp": ("ApplicationFunction", "Get Participant", ""),
    "p-check": ("ApplicationProcess", "Run Checks", "Every applicable check runs, in parallel, also after a failure (AD-03, C6)."),
    "f-cc": ("ApplicationFunction", "Check Active Contracts", "One call per agent whose latest credential is Valid or Suspended (C4)."),
    "f-crd": ("ApplicationFunction", "Check Active Resource Descriptions", "Providers only (OB-R14)."),
    "p-report": ("ApplicationProcess", "Report Failed Checks", ""),
    "f-rec": ("ApplicationFunction", "Record Attempt", "Writes the attempt record: STOPPED with the failed checks, or INTERRUPTED. Any error after the Offboarding mark ends here as INTERRUPTED (C9)."),
    "f-ans": ("ApplicationFunction", "Answer Stopped Result", ""),
    "f-cac": ("ApplicationFunction", "Count Active Contracts", ""), "f-neg": ("ApplicationFunction", "List Open Negotiations", ""),
    "f-ard": ("ApplicationFunction", "Count Active Resource Descriptions", ""),
    "p-close": ("ApplicationProcess", "Close Participant", "Dynamic view 3."),
    "f-mark": ("ApplicationFunction", "Mark Offboarding", ""),
    "f-susp": ("ApplicationFunction", "Suspend Valid Credentials", "Right after the mark, in one step, before the first revocation (AD-23, decision 4)."),
    "f-revall": ("ApplicationFunction", "Revoke Every Credential", "Every credential is tried, also after a failure; any failure skips the accounts and Offboarded and ends Interrupted with exact counts (decision 8)."),
    "f-acc": ("ApplicationFunction", "Disable Tier 1 Accounts", "Reads the Tier 1 user ids recorded by Onboarding and disables exactly those, each one tried (AD-21, decisions 1 and 2)."),
    "f-start": ("ApplicationFunction", "Write Start Entry and Hold Outbox Entry (AD-24)", "Before the Offboarding mark: start entry (operator, reason, check outcomes) in the attempt record and a held outbox entry; if not possible, 503 and nothing changes (AD-24, M5)."),
    "f-recov": ("ApplicationFunction", "Recovery Job", "Closes attempts without an end entry once their lock has expired, from the participant status read back (AD-24)."),
    "f-done": ("ApplicationFunction", "Mark Offboarded", ""),
    "f-recq": ("ApplicationFunction", "Write End Entry and Release Outbox Entry (one transaction)", "End entry COMPLETED (or FORCED) and release of the held outbox entry in one transaction. No registered contact address: no e-mail, notification NO_ADDRESS (C12)."),
    "f-status": ("ApplicationFunction", "Change Participant Status", ""), "f-revoke": ("ApplicationFunction", "Suspend or Revoke Credential", ""),
    "f-block": ("ApplicationFunction", "Refuse New Credentials", "Refuses a CSR, renewal or new credential when the participant is not Active."),
    "f-cert": ("ApplicationFunction", "Revoke Certificate", ""),
    "f-refuse": ("ApplicationFunction", "Refuse Publication by Inactive Issuer", "Refuses addSelfDescription and addResource for an issuer not Active; approval only if BP05B 5B.5.13 is built. Reads the issuer status via getParticipantStatus (I9, m23)."),
    "c-ur": ("ApplicationComponent", "Users and Roles", "Changed: new service scope user:disable on updateUserById and the lookup (AD-21, decision 2)."),
    "f-dis": ("ApplicationFunction", "Disable User (user:disable)", "One recorded user id per call (AD-21)."),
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
    "d-outbox": ("DataObject", "Outbox Entry", "The EmailNotification to send, with its state (A13)."),
    "d-rd": ("DataObject", "Resource Description", ""), "d-ctr": ("DataObject", "Contract", ""), "d-neg": ("DataObject", "Contract Negotiation", ""),
    "dj0": ("OrJunction", "", "Participant status: Active, or Offboarding (repeat)."),
    "dj1": ("AndJunction", "", "Every applicable check starts."),
    "dj2": ("AndJunction", "", "Every check has an outcome."),
    "dj3": ("OrJunction", "", "All passed, or one or more failed or not possible."),
    "dj4": ("OrJunction", "", "Every revocation succeeded, or one or more failed."),
    "dj5": ("OrJunction", "", "Every account disabled, or one or more failed."),
})

# Access types (ArchiMate: Read draws the arrow toward the behaviour, Write toward the data object).
ACCESS = {("f-getp", "d-part"): "Read", ("f-getp", "d-agent"): "Read",
          ("f-cac", "d-ctr"): "Read", ("f-neg", "d-neg"): "Read", ("f-ard", "d-rd"): "Read", ("f-rec", "d-att"): "Write",
          ("f-status", "d-part"): "Write", ("f-revoke", "d-cred"): "Write", ("f-block", "d-part"): "Read",
          ("f-recq", "d-att"): "Write", ("f-recq", "d-outbox"): "Write", ("f-refuse", "d-rd"): "Read", ("f-refuse", "d-part"): "Read",
          ("f-creq", "d-freq"): "Write", ("f-4e", "d-freq"): "ReadWrite", ("f-forced", "d-att"): "Write",
          ("f-relay", "d-outbox"): "ReadWrite", ("f-recov", "d-att"): "ReadWrite"}


def A(i, x, y, w, h, kids=()):
    """Node with absolute coordinates; rel() turns a tree of them into the nested, relative form."""
    return (i, x, y, w, h, list(kids))


def rel(nodes, ox=0, oy=0):
    return [(i, x - ox, y - oy, w, h, rel(k, x, y)) for i, x, y, w, h, k in nodes]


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
  [("Triggering", "r-gar", "p-fe", "", [(180, 367), (315, 367)], "raw"), ("Flow", "f-sel", "f-conf", ""), ("Triggering", "f-conf", "p-start", "POST offboardings"),
   ("Flow", "f-role", "f-lock", ""), ("Flow", "p-start", "f-readp", ""), ("Triggering", "f-readp", "f-getp", ""),
   ("Access", "f-getp", "d-part", "", [(1320, 455), (1400, 455), (1400, 382), (1450, 382)], "raw"),
   ("Access", "f-getp", "d-agent", "", [(1320, 485), (1420, 485), (1420, 515), (1450, 515)], "raw"),
   ("Serving", "p-fe", "s01", "", [(315, 135), (230, 135), (230, 105), (180, 105)], "raw"), ("Flow", "p-start", "s02", ""),
   ("Flow", "sv-ob", "f-res", "answer: attempt or error")]),
 ("dv2", "BP-OB dynamic view 2: verify & report (BP-OB.02 to BP-OB.04)", 1900, 1110,
  rel([A("s02", 10, 485, 170, 90), A("s03", 10, 595, 170, 90), A("s04", 10, 850, 170, 80),
   A("g-ga", 230, 10, 1010, 1080, [
     A("c-ob", 270, 70, 480, 980, [A("sv-ob", 285, 105, 450, 925, [
        A("f-readp", 380, 145, 200, 60),
        A("p-check", 300, 425, 340, 230, [A("f-cc", 315, 495, 150, 70), A("f-crd", 475, 495, 150, 70)]),
        A("p-close", 600, 680, 125, 40),
        A("p-report", 300, 790, 340, 200, [A("f-rec", 330, 830, 200, 55), A("f-ans", 330, 920, 200, 55)])])]),
     A("c-cat", 800, 450, 230, 130, [A("f-ard", 815, 500, 200, 60)]),
     A("d-rd", 1070, 497, 130, 65), A("d-att", 800, 825, 170, 65)]),
   A("g-pa", 1280, 10, 600, 680, [
     A("c-cm", 1310, 90, 280, 170, [A("f-cac", 1350, 145, 200, 70)]),
     A("c-adp", 1310, 300, 280, 150, [A("f-adp", 1350, 345, 200, 70)]),
     A("c-edc", 1310, 490, 280, 150, [A("f-neg", 1350, 535, 200, 70)]),
     A("d-ctr", 1690, 147, 150, 65), A("d-neg", 1690, 537, 170, 65)]),
   A("dj0", 472, 230, 16, 16), A("dj1", 472, 280, 16, 16), A("dj2", 472, 602, 16, 16), A("dj3", 472, 692, 16, 16)]),
  [("Flow", "f-readp", "dj0", ""), ("Flow", "dj0", "dj1", "Active"), ("Flow", "dj0", "p-close", "Offboarding (repeat, AD-04)"),
   ("Flow", "dj1", "f-cc", ""), ("Flow", "dj1", "f-crd", "provider"), ("Flow", "f-cc", "dj2", ""), ("Flow", "f-crd", "dj2", ""),
   ("Flow", "dj2", "dj3", ""), ("Flow", "dj3", "p-report", "any failed or not possible", [(480, 708), (480, 790)], "raw", (488, 752)),
   ("Flow", "dj3", "p-close", "all passed"),
   ("Triggering", "f-cc", "f-cac", "Tier 2 mTLS, each agent by FQDN", [(440, 495), (440, 480), (770, 480), (770, 180), (1350, 180)], "raw", (1060, 174)),
   ("Access", "f-cac", "d-ctr", ""), ("Triggering", "f-cac", "f-adp", "", [(1365, 215), (1365, 345)], "raw"),
   ("Triggering", "f-adp", "f-neg", "", [(1365, 415), (1365, 535)], "raw"), ("Access", "f-neg", "d-neg", ""),
   ("Triggering", "f-crd", "f-ard", ""), ("Access", "f-ard", "d-rd", ""),
   ("Flow", "f-rec", "f-ans", ""), ("Access", "f-rec", "d-att", ""),
   ("Serving", "f-cc", "s02", ""), ("Serving", "f-crd", "s03", "", [(600, 565), (600, 640), (180, 640)], "raw"), ("Serving", "p-report", "s04", "")]),
 ("dv3", "BP-OB dynamic view 3: revoke credentials & close (BP-OB.05)", 1900, 1250,
  rel([A("s05", 10, 60, 170, 100), A("s06", 10, 770, 170, 65),
   A("g-ga", 230, 10, 1640, 1220, [
     A("c-ob", 270, 70, 480, 830, [A("sv-ob", 285, 105, 450, 780, [
        A("p-close", 345, 135, 240, 735, [
          A("f-start", 365, 160, 200, 55), A("f-mark", 365, 255, 200, 55), A("f-susp", 365, 350, 200, 55), A("f-revall", 365, 445, 200, 55),
          A("f-acc", 365, 565, 200, 55), A("f-done", 365, 680, 200, 55), A("f-recq", 365, 775, 200, 55)]),
        A("f-rec", 605, 560, 120, 60), A("f-recov", 605, 715, 120, 50)])]),
     A("c-idp", 820, 70, 460, 560, [A("f-status", 850, 255, 200, 55), A("f-revoke", 850, 445, 200, 55), A("f-block", 1060, 350, 190, 55)]),
     A("d-part", 1330, 250, 150, 65), A("d-cred", 1330, 440, 150, 65),
     A("c-ejbca", 820, 670, 300, 140, [A("f-cert", 850, 715, 200, 60)]),
     A("c-cat", 1160, 670, 300, 150, [A("f-refuse", 1210, 715, 200, 70)]),
     A("d-rd", 1245, 880, 130, 65),
     A("d-att", 620, 940, 130, 60), A("d-outbox", 620, 1040, 130, 60),
     A("c-ur", 270, 930, 320, 120, [A("f-dis", 310, 975, 220, 55)]),
     A("c-onb", 270, 1080, 320, 120, [A("f-uids", 290, 1125, 220, 55)])]),
   A("dj4", 457, 522, 16, 16), A("dj5", 457, 637, 16, 16)]),
  [("Flow", "f-start", "f-mark", ""), ("Triggering", "f-mark", "f-status", "OFFBOARDING"), ("Flow", "f-mark", "f-susp", ""),
   ("Triggering", "f-susp", "f-revoke", "each Valid: SUSPENDED", [(565, 377), (950, 377), (950, 445)], "raw", (700, 371)),
   ("Flow", "f-susp", "f-revall", ""), ("Triggering", "f-revall", "f-revoke", "each credential: REVOKED"),
   ("Triggering", "f-revoke", "f-cert", "", [(900, 500), (900, 715)], "raw"), ("Access", "f-revoke", "d-cred", ""), ("Access", "f-status", "d-part", ""),
   ("Access", "f-block", "d-part", "status", [(1250, 377), (1405, 377), (1405, 315)], "raw", (1300, 371)),
   ("Flow", "f-revall", "dj4", ""), ("Flow", "dj4", "f-acc", "all revoked"),
   ("Flow", "dj4", "f-rec", "any failed", [(473, 530), (665, 530), (665, 560)], "raw", (560, 524)),
   ("Triggering", "f-acc", "f-uids", "Tier 1 user ids", [(365, 580), (300, 580), (300, 1125)], "raw", (306, 1070)),
   ("Triggering", "f-acc", "f-dis", "user:disable", [(365, 605), (325, 605), (325, 975)], "raw", (331, 920)),
   ("Flow", "f-acc", "dj5", ""), ("Flow", "dj5", "f-done", "all disabled"),
   ("Flow", "dj5", "f-rec", "any failed", [(473, 645), (665, 645), (665, 620)], "raw", (560, 639)),
   ("Triggering", "f-done", "f-status", "OFFBOARDED", [(565, 690), (790, 690), (790, 300), (850, 300)], "raw", (796, 600)),
   ("Flow", "f-done", "f-recq", ""),
   ("Access", "f-recq", "d-att", "", [(565, 790), (700, 790), (700, 940)], "raw"),
   ("Access", "f-recq", "d-outbox", "", [(565, 820), (605, 820), (605, 1070), (620, 1070)], "raw"),
   ("Access", "f-rec", "d-att", "", [(725, 590), (740, 590), (740, 940)], "raw"),
   ("Access", "f-recov", "d-att", "", [(665, 765), (665, 940)], "raw"),
   ("Access", "f-refuse", "d-rd", ""),
   ("Access", "f-refuse", "d-part", "getParticipantStatus (I9)", [(1410, 750), (1520, 750), (1520, 282), (1480, 282)], "raw", (1526, 520)),
   ("Serving", "p-close", "s05", "", [(345, 150), (262, 150), (262, 110), (180, 110)], "raw"),
   ("Flow", "f-recq", "s06", "outbox")]),
 ("dv4", "BP-OB dynamic view 4: notify participant (BP-OB.06, BP-OB.07)", 1500, 560,
  [N("s06", 10, 60, 170, 90),
   N("g-ga", 230, 10, 800, 500, [
     N("c-ob", 40, 60, 320, 400, [N("sv-ob", 15, 35, 290, 340, [N("p-notify", 15, 40, 260, 270, [N("f-relay", 30, 60, 200, 60), N("f-pub", 30, 170, 200, 60)])])]),
     N("d-outbox", 500, 90, 150, 65), N("sv-ns", 500, 230, 230, 75)]),
   N("s07", 1200, 230, 170, 75)],
  [("Access", "f-relay", "d-outbox", ""), ("Flow", "f-relay", "f-pub", ""), ("Triggering", "f-pub", "sv-ns", "topic notifications"), ("Serving", "p-notify", "s06", ""),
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

def shift_y(view, dy, at):
    """Move everything at or below y = at down by dy (nodes in absolute form, waypoints, label positions)."""
    vid, name, W, H, nodes, conns = view

    def sn(ns, oy=0):
        out = []
        for i, x, y, w, h, k in ns:
            ay = oy + y
            ny = y + dy if ay >= at and oy < at else y
            out.append((i, x, ny, w, h, sn(k, ay)))
        return out
    sy = lambda pts: [(x, y + dy if y >= at else y) for x, y in pts]
    cs = []
    for c in conns:
        c = list(c)
        if len(c) > 4:
            c[4] = sy(c[4])
        if len(c) > 6:
            c[6] = sy([c[6]])[0]
        cs.append(tuple(c))
    return (vid, name, W, H, sn(nodes), cs)


DV[2] = shift_y(DV[2], 20, 150)  # room for the process titles in dynamic view 3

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


MARK = {"Flow": ("6 5", "fa"), "Triggering": ("", "fa"), "Serving": ("", "oa"), "Access": ("2 3", "sa"), "Realization": ("2 4", "ha"), "Assignment": ("", "fa"), "Association": ("", "")}


def svg(nodes, conns, W, H):
    flat = s1.flatten(nodes)
    parents = {p for (_, _, _, _, p) in flat.values() if p}
    isj = lambda n: E[n][0].endswith("Junction")
    o = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}"><rect width="{W}" height="{H}" fill="#fff"/><defs>'
         '<marker id="fa" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="8" markerHeight="8" orient="auto"><path d="M0 0 L10 5 L0 10 z" fill="#000"/></marker>'
         '<marker id="oa" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="9" markerHeight="9" orient="auto"><path d="M0 0 L10 5 L0 10" fill="none" stroke="#000" stroke-width="1.3"/></marker>'
         '<marker id="sa" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto-start-reverse"><path d="M0 1 L9 5 L0 9" fill="none" stroke="#000" stroke-width="1.2"/></marker>'
         '<marker id="ha" viewBox="0 0 12 12" refX="11" refY="6" markerWidth="14" markerHeight="14" orient="auto"><path d="M0 0 L11 6 L0 12 z" fill="#fff" stroke="#000"/></marker>'
         '<marker id="dot" viewBox="0 0 10 10" refX="5" refY="5" markerWidth="7" markerHeight="7"><circle cx="5" cy="5" r="4" fill="#000"/></marker></defs>']

    def depth(n):
        d = 0
        while flat[n][4]:
            n = flat[n][4]; d += 1
        return d
    for n in sorted(flat, key=depth):
        if not isj(n):
            x, y, w, h, _ = flat[n]
            o.append(shape(E[n][0], x, y, w, h, E[n][1], n in parents))

    def label_at(lx, ly, label, anchor="start"):
        o.append(f'<text x="{lx}" y="{ly}" text-anchor="{anchor}" font-family="{FONT}" font-size="13" fill="#000" paint-order="stroke" stroke="#fff" stroke-width="4">{html.escape(label)}</text>')
    for c in conns:
        r, a, b, label = c[:4]
        A_, B_ = flat[a][:4], flat[b][:4]
        dash, mk = MARK[r]
        if r == "Access":  # Read: arrow toward the behaviour; Write: toward the data object; ReadWrite: both
            acc = ACCESS.get((a, b), "Access")
            ends = {"Read": ' marker-start="url(#sa)"', "Write": ' marker-end="url(#sa)"',
                    "ReadWrite": ' marker-start="url(#sa)" marker-end="url(#sa)"'}.get(acc, "")
        else:
            ends = f' marker-end="url(#{mk})"' + (' marker-start="url(#dot)"' if r == "Assignment" else "")
        style = 'fill="none" stroke="#000" stroke-width="1.3"' + (f' stroke-dasharray="{dash}"' if dash else "") + ends
        if len(c) > 4:  # waypoints; "raw": the waypoints are the whole path; then an optional label position
            pts = c[4]
            if len(c) > 5 and c[5] == "raw":
                d = "M" + " L".join(f"{px} {py}" for px, py in pts)
            else:
                x1, y1 = s1.anchor(A_, (pts[0][0], pts[0][1], 0, 0)); x2, y2 = s1.anchor(B_, (pts[-1][0], pts[-1][1], 0, 0))
                d = f"M{x1} {y1} " + " ".join(f"L{px} {py}" for px, py in pts) + f" L{x2} {y2}"
            o.append(f'<path d="{d}" {style}/>')
            if label:
                if len(c) > 6:
                    label_at(*c[6], label)
                else:
                    label_at(pts[0][0] + 6, (pts[0][1] + pts[-1][1]) / 2, label)
            continue
        x1, y1 = s1.anchor(A_, B_); x2, y2 = s1.anchor(B_, A_)
        if abs(x1 - x2) < 2 or abs(y1 - y2) < 2:
            path = f"M{x1} {y1} L{x2} {y2}"
        elif isj(a):  # leave a junction sideways, then turn
            path = f"M{x1} {y1} L{x2} {y1} L{x2} {y2}"
        elif isj(b) or x1 == A_[0] + A_[2] / 2:  # leaves top or bottom
            path = f"M{x1} {y1} L{x1} {y2} L{x2} {y2}" if isj(b) else f"M{x1} {y1} L{x1} {(y1+y2)/2} L{x2} {(y1+y2)/2} L{x2} {y2}"
        else:
            path = f"M{x1} {y1} L{(x1+x2)/2} {y1} L{(x1+x2)/2} {y2} L{x2} {y2}"
        o.append(f'<path d="{path}" {style}/>')
        if label:
            if abs(y1 - y2) < 3:
                label_at((x1 + x2) / 2, min(y1, y2) - 6, label, "middle")
            elif isj(a) and abs(x1 - x2) >= 2:
                label_at((x1 + x2) / 2, y1 - 6, label, "middle")
            else:
                label_at(max(x1, x2) + 6 if abs(x1 - x2) < 2 else (x1 + x2) / 2 + 6, (y1 + y2) / 2, label)
    for n in flat:
        if isj(n):
            x, y, w, h, _ = flat[n]
            o.append(s1.shape(E[n][0], x, y, w, h, "", False))
    o.append("</svg>")
    return "".join(o)


def model_xml(views):
    """One model: step 1 elements, relationships (same ids) and views with notes, then the dynamic views."""
    q = lambda t: html.escape(t, quote=True)
    rels, ids = s1.relationships(s1.E, s1.VIEWS)
    n1 = len(ids)
    dv_views = [(vid, name, nodes, conns, []) for vid, name, _, _, nodes, conns in views]
    _, ids = s1.relationships(E, dv_views, prefix="dv-rel-", conn_ids=ids)
    # relationships(...) numbers new ones after the step 1 ones; renumber the dynamic view ones from 1
    k = 0
    for key in list(ids)[n1:]:
        k += 1; ids[key] = f"dv-rel-{k}"
    labels = {}
    for _, _, _, conns, _ in s1.VIEWS + dv_views:
        for t, a, b, label, *_ in conns:
            labels.setdefault((t, a, b), label)
    x = ['<?xml version="1.0" encoding="UTF-8"?>',
         '<model xmlns="http://www.opengroup.org/xsd/archimate/3.0/" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" '
         'xsi:schemaLocation="http://www.opengroup.org/xsd/archimate/3.0/ http://www.opengroup.org/xsd/archimate/3.1/archimate3_Diagram.xsd" identifier="bp-ob-architecture">',
         '<name xml:lang="en">BP-OB Off-boarding: business process and dynamic views</name>',
         '<documentation xml:lang="en">Step 1 business process views and step 2 dynamic views of simpl-offboarding. Generated by dynamic_views.py.</documentation>', "<elements>"]
    for eid, (t, n, d) in E.items():
        s1.emit_element(x, eid, t, n, d, q)
    x.append("</elements><relationships>")
    for (t, a, b), i in ids.items():
        s1.emit_relationship(x, i, t, a, b, labels.get((t, a, b), ""), q, ACCESS.get((a, b)))
    x.append("</relationships><views><diagrams>")
    s1.emit_views(x, s1.VIEWS + dv_views, ids, q)
    x.append("</diagrams></views></model>")
    return "\n".join(x) + "\n"


def main():
    out = HERE / "bp-ob-architecture.xml"
    out.write_text(model_xml(DV), encoding="utf-8")
    s1.xsd_check(out)
    jobs = []
    for i, (vid, name, W, H, nodes, conns) in enumerate(DV, 1):
        (HERE / "media" / f"bp-ob-dv-{i}.svg").write_text(svg(nodes, conns, W, H), encoding="utf-8")
        jobs.append((f"bp-ob-dv-{i}", W, H))
    s1.render_png(jobs, HERE / "media")
    print("written")


if __name__ == "__main__":
    main()
