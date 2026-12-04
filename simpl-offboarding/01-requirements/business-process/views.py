#!/usr/bin/env python3
"""Business process views of BP-OB (off-boarding), in ArchiMate.

One layout spec makes two things:
- bp-ob-offboarding.xml: the model in the ArchiMate Model Exchange File Format (3.1), with both
  views and their layout, to open in Archi or any ArchiMate tool (File > Import > Open Exchange XML);
- media/bp-ob-figure-1.svg/.png (overview, happy path) and media/bp-ob-figure-2.svg/.png (detailed,
  with failure exits), drawn in the same notation and style as the BP03A figures.

Run: python3 views.py  (PNG needs Playwright; give its python with PLAYWRIGHT_PY=...)
Schema check: set ARCHIMATE_XSD_DIR to a folder with the Open Group 3.1 XSDs (archimate3_Diagram.xsd and
xml.xsd); the model is then checked with xmllint --nonet, using a local XML catalog for xml.xsd.
Every relationship, also the ones behind a nesting, is one ArchiMate 3.1 allows (checked against Archi 5.8).
"""
import html
import os
import subprocess
import sys
import tempfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
BP = "BP-OB Off-boarding of a data space participant"

# Elements: id -> (ArchiMate type, name, documentation)
E = {
    "r-ga": ("BusinessRole", "Governance Authority", "The governance authority of the data space, acting through an operator with the role that may revoke credentials (OB-R11)."),
    "r-pa": ("BusinessRole", "Participant", "The data space participant that leaves: a provider, a consumer, or both."),
    "ev": ("BusinessEvent", "Decision to off-board a participant", "The governance authority decides to off-board a participant. Who asked for it and why is outside this process."),
    "p-ga": ("BusinessProcess", BP, "Governance authority part of the off-boarding process."),
    "p-pa": ("BusinessProcess", BP, "Participant part of the off-boarding process."),
    "s01": ("BusinessProcess", "BP-OB.01 Select participant & confirm off-boarding", "OB-R01, OB-R11"),
    "s02": ("BusinessProcess", "BP-OB.02 Verify no active contracts", "Runs together with BP-OB.03; both verifications are always performed (OB-R02, OB-R08, OB-R09, OB-R14)."),
    "s03": ("BusinessProcess", "BP-OB.03 Verify no active resource descriptions (providers)", "Runs together with BP-OB.02. Providers only; a consumer passes this step (OB-R03, OB-R09, OB-R14)."),
    "s04": ("BusinessProcess", "BP-OB.04 Report failed checks", "Nothing changes; the operator sees every check that failed (OB-R04, OB-R08)."),
    "s05": ("BusinessProcess", "BP-OB.05 Revoke credentials & close the participant", "Marks the participant, suspends its valid credentials at once, then revokes every credential and closes it (OB-R05, OB-R06, OB-R07, OB-R10)."),
    "s08": ("BusinessProcess", "BP-OB.08 Request forced off-boarding (with a reason)", "Only when a check could not be performed, never when it found something active; the reason is mandatory (OB-R16)."),
    "s09": ("BusinessProcess", "BP-OB.09 Confirm forced off-boarding (second representative)", "Four eyes: another representative of the Governance Authority confirms within 3 working days; the checks are run again (OB-R16)."),
    "s06": ("BusinessProcess", "BP-OB.06 Notify participant of off-boarding", "Only when the Participant has a registered contact address (OB-R12)."),
    "s07": ("BusinessProcess", "BP-OB.07 Receive off-boarding notice", "OB-R12"),
    "j1": ("AndJunction", "", "Both verifications start (BP-OB.02 and BP-OB.03)."),
    "j2": ("AndJunction", "", "Both verifications are done."),
    "j3": ("OrJunction", "", "All passed, or one or more failed or could not be performed."),
    "o-done": ("Outcome", "BP-OB Participant offboarded", "Realised by BP-OB.05 (OB-R05, OB-R06, OB-R15)."),
    "o-stop": ("Outcome", "BP-OB Off-boarding stopped, nothing changed", "OB-R04, OB-R08"),
    "g-pre": ("Grouping", "BP-OB Prerequisites", "Hold before the off-boarding starts."),
    "o-onb": ("Outcome", "BP03A Participant onboarded", ""),
    "o-prep": ("Outcome", "Participant has ended its contracts and withdrawn its resource descriptions", "Done by the participant beforehand; not part of this process (out of scope)."),
}

# Views: list of nodes (id, x, y, w, h, children), notes, and connections (rel type, src, tgt, label[, waypoints[, "raw"]]).
# Junctions are drawn over the process box but are not nested in it (a junction is not a part of a process):
# they are top-level nodes with absolute coordinates. Every other nesting is backed by a relationship (nesting_rel).
X1 = 220  # figure 1: left margin for the trigger event
V1_NODES = [
    ("ev", 10, 197, 180, 75, []),
    ("r-ga", X1, 10, 620, 800, [
        ("p-ga", 30, 140, 560, 640, [
            ("s01", 155, 55, 250, 80, []), ("s02", 20, 215, 250, 80, []), ("s03", 290, 215, 250, 80, []),
            ("s05", 155, 420, 250, 80, []), ("s06", 155, 540, 250, 80, [])])]),
    ("r-pa", X1 + 630, 10, 400, 800, [
        ("p-pa", 25, 140, 350, 640, [("s07", 50, 540, 250, 80, [])])]),
    ("j1", X1 + 30 + 272, 10 + 140 + 165, 16, 16, []), ("j2", X1 + 30 + 272, 10 + 140 + 330, 16, 16, []),
    ("j3", X1 + 30 + 272, 10 + 140 + 375, 16, 16, []),
    ("o-done", X1 + 185, 850, 250, 85, []),
]
V1_CONN = [("Flow", "ev", "s01", ""), ("Flow", "s01", "j1", ""), ("Flow", "j1", "s02", ""), ("Flow", "j1", "s03", ""),
           ("Flow", "s02", "j2", ""), ("Flow", "s03", "j2", ""), ("Flow", "j2", "j3", ""), ("Flow", "j3", "s05", "All passed"),
           ("Flow", "s05", "s06", ""), ("Flow", "s06", "s07", ""),
           ("Realization", "s05", "o-done", "", [(X1 + 162, 610), (X1 + 162, 830), (X1 + 310, 830)])]
V1_NOTES = []

X2 = 200  # figure 2: left margin for the trigger event
_PG2 = (X2 + 60 + 35, 210 + 140)  # absolute origin of p-ga in figure 2
V2_NODES = [
    ("ev", 10, _PG2[1] + 62, 180, 75, []),
    ("g-pre", X2 + 60, 10, 1200, 175, [
        ("o-onb", 140, 50, 300, 85, []), ("o-prep", 620, 45, 380, 95, [])]),
    ("r-ga", X2 + 60, 210, 790, 1200, [
        ("p-ga", 35, 140, 720, 1030, [
            ("s01", 45, 60, 250, 80, []),
            ("s02", 45, 215, 250, 80, []), ("s03", 330, 215, 250, 80, []),
            ("s04", 420, 363, 250, 80, []),
            ("s08", 420, 490, 250, 80, []), ("s09", 420, 620, 250, 80, []),
            ("s05", 45, 620, 250, 80, []), ("s06", 45, 760, 250, 80, [])])]),
    ("r-pa", X2 + 870, 210, 390, 1200, [
        ("p-pa", 30, 140, 330, 1030, [("s07", 40, 760, 250, 80, [])])]),
    ("j1", _PG2[0] + 162, _PG2[1] + 150, 16, 16, []), ("j2", _PG2[0] + 162, _PG2[1] + 350, 16, 16, []),
    ("j3", _PG2[0] + 162, _PG2[1] + 395, 16, 16, []),
    ("o-done", X2 + 95, 1450, 260, 85, []),
    ("o-stop", X2 + 525, 1450, 260, 85, []),
]
V2_CONN = [("Flow", "ev", "s01", ""), ("Flow", "s01", "j1", ""), ("Flow", "j1", "s02", ""), ("Flow", "j1", "s03", ""),
           ("Flow", "s02", "j2", ""), ("Flow", "s03", "j2", ""), ("Flow", "j2", "j3", ""),
           ("Flow", "j3", "s05", "All passed"), ("Flow", "j3", "s04", "Any failed or not possible"),
           ("Flow", "s04", "s08", "Not possible only"), ("Flow", "s08", "s09", ""), ("Flow", "s09", "s05", "Confirmed"),
           ("Flow", "s05", "s06", "Contact address"), ("Flow", "s06", "s07", ""),
           ("Realization", "s05", "o-done", "", [(_PG2[0] + 23, _PG2[1] + 660), (_PG2[0] + 23, 1430), (X2 + 225, 1430)]),
           ("Realization", "s04", "o-stop", "", [(_PG2[0] + 705, _PG2[1] + 403), (_PG2[0] + 705, 1430), (X2 + 655, 1430)]),
           ("Association", "g-pre", "p-ga", "", [(_PG2[0] + 700, 185), (_PG2[0] + 700, _PG2[1])], "raw")]
V2_NOTES = [("n1", X2 + 410, 1180, 210, 95, "Can be repeated safely until the participant is Offboarded; from the start no new credentials are issued."),
            ("n4", X2 + 630, 1180, 160, 150, "Four eyes: a second representative confirms, with the reason. Never when a check found something active."),
            ("n2", X2 + 410, 1290, 210, 80, "Every attempt is recorded: who, when, result, failed checks."),
            ("n3", X2 + 1070, 60, 180, 85, "Done by the participant, outside this process."),
            ("n5", X2 + 130, 1215, 270, 80, "No registered contact address: the Participant is still off-boarded, without a notice, and the operator is told.")]

# Relationship that backs a nesting (parent type, child type) -> (relationship type, reversed?).
# All are permitted by the ArchiMate 3.1 relationship table (Archi 5.8 relationships.xml).
NEST = {
    ("Grouping", "*"): ("Aggregation", False),
    ("BusinessRole", "BusinessProcess"): ("Assignment", False),
    ("BusinessProcess", "BusinessProcess"): ("Composition", False),
    ("ApplicationComponent", "ApplicationProcess"): ("Assignment", False),
    ("ApplicationComponent", "ApplicationFunction"): ("Assignment", False),
    ("ApplicationComponent", "ApplicationService"): ("Realization", False),
    ("ApplicationService", "ApplicationProcess"): ("Realization", True),
    ("ApplicationService", "ApplicationFunction"): ("Realization", True),
    ("ApplicationProcess", "ApplicationFunction"): ("Composition", False),
}


def nesting_rel(E, parent, child):
    pt, ct = E[parent][0], E[child][0]
    rt = NEST.get((pt, ct)) or NEST.get((pt, "*"))
    if rt is None:
        raise SystemExit(f"no relationship defined for nesting {pt} {parent} > {ct} {child}")
    t, rev = rt
    return (t, child, parent) if rev else (t, parent, child)


def nestings(nodes, parent=None, out=None):
    out = [] if out is None else out
    for nid, *_rest, kids in nodes:
        if parent:
            out.append((parent, nid))
        nestings(kids, nid, out)
    return out


ACCESS = {}  # (source, target) -> accessType, for Access relationships (none in step 1)


def relationships(E, views, prefix="rel-", conn_ids=None, nest_ids=None):
    """Relationship list [(id, type, source, target, label)] for the given views: first every view
    connection, then every nesting. Ids follow the order, so a model that holds the same views gets the same ids."""
    rels, ids = [], {} if conn_ids is None else conn_ids
    for _vid, _vname, nodes, conns, _notes in views:
        for t, a, b, label, *_ in conns:
            if (t, a, b) not in ids:
                ids[(t, a, b)] = f"{prefix}{len(ids) + 1}"; rels.append((ids[(t, a, b)], t, a, b, label))
    for _vid, _vname, nodes, _conns, _notes in views:
        for p, c in nestings(nodes):
            t, a, b = nesting_rel(E, p, c)
            if (t, a, b) not in ids:
                ids[(t, a, b)] = f"{prefix}{len(ids) + 1}"; rels.append((ids[(t, a, b)], t, a, b, ""))
    return rels, ids


VIEWS = [("v1", "BP-OB figure 1: overview", V1_NODES, V1_CONN, V1_NOTES), ("v2", "BP-OB figure 2: detailed", V2_NODES, V2_CONN, V2_NOTES)]


def flatten(nodes, ox=0, oy=0, parent=None, out=None):
    out = {} if out is None else out
    for nid, x, y, w, h, kids in nodes:
        out[nid] = (ox + x, oy + y, w, h, parent)
        flatten(kids, ox + x, oy + y, nid, out)
    return out


# ---------- SVG ----------
FILL = {"BusinessRole": ("#f5f5f5", "#b4b4b4"), "BusinessProcess": ("#ffffb5", "#c9c97f"), "BusinessEvent": ("#b5ffb5", "#7fc97f"),
        "Outcome": ("#ffb5b5", "#c98a8a"), "Grouping": ("#fbfbfb", "#c0c0c0"), "AndJunction": ("#000000", "#000000"), "OrJunction": ("#ffffff", "#000000")}


def wrap(text, width_px, size):
    words, lines, cur = text.split(), [], ""
    maxc = max(8, int(width_px / (size * 0.53)))
    for w in words:
        if len(cur) + len(w) + 1 > maxc and cur:
            lines.append(cur); cur = w
        else:
            cur = (cur + " " + w).strip()
    return lines + ([cur] if cur else [])


def text_block(x, y, w, h, text, size=16, top=False):
    lines = wrap(text, w - 20, size)
    lh = size * 1.3
    y0 = y + 14 + size if top else y + h / 2 - (len(lines) - 1) * lh / 2 + size * 0.35
    return "".join(f'<text x="{x + w / 2:.1f}" y="{y0 + i * lh:.1f}" text-anchor="middle" font-family="Segoe UI, Inter, Arial, sans-serif" font-size="{size}" fill="#000">{html.escape(l)}</text>' for i, l in enumerate(lines))


def icon(kind, x, y, w):
    ix, iy = x + w - 30, y + 8
    if kind == "BusinessProcess":
        return f'<path d="M{ix} {iy+5} h12 v-5 l10 8 l-10 8 v-5 h-12 z" fill="none" stroke="#333" stroke-width="1.2"/>'
    if kind == "BusinessRole":
        return f'<path d="M{ix+4} {iy+2} h12 a4 6 0 0 1 0 12 h-12 a4 6 0 0 1 0 -12 z M{ix+16} {iy+2} a4 6 0 0 0 0 12" fill="none" stroke="#333" stroke-width="1.2"/>'
    if kind == "BusinessEvent":
        return f'<path d="M{ix} {iy+1} h16 a5 7 0 0 1 0 14 h-16 a5 7 0 0 0 0 -14 z" fill="none" stroke="#333" stroke-width="1.2"/>'
    if kind == "Outcome":
        return f'<circle cx="{ix+11}" cy="{iy+9}" r="8" fill="none" stroke="#333" stroke-width="1.5"/><circle cx="{ix+11}" cy="{iy+9}" r="4.5" fill="none" stroke="#333" stroke-width="1.5"/><circle cx="{ix+11}" cy="{iy+9}" r="1.6" fill="#333"/>'
    if kind == "Grouping":
        return f'<path d="M{ix} {iy+12} l4 -10 h16 l-4 10 z" fill="none" stroke="#333" stroke-width="1.2"/>'
    return ""


def shape(kind, x, y, w, h, name, container):
    f, s = FILL[kind]
    if kind.endswith("Junction"):  # ArchiMate: And junction filled, Or junction hollow
        fill = "#000" if kind == "AndJunction" else "#fff"
        return f'<circle cx="{x+w/2}" cy="{y+h/2}" r="{w/2}" fill="{fill}" stroke="#000" stroke-width="1.3"/>'
    if kind == "Outcome":
        c = 12
        pts = f"{x+c},{y} {x+w-c},{y} {x+w},{y+c} {x+w},{y+h-c} {x+w-c},{y+h} {x+c},{y+h} {x},{y+h-c} {x},{y+c}"
        body = f'<polygon points="{pts}" fill="{f}" stroke="{s}" stroke-width="1.3"/>'
    elif kind in ("BusinessRole", "Grouping"):
        body = f'<rect x="{x}" y="{y}" width="{w}" height="{h}" fill="{f}" stroke="{s}" stroke-width="1.3"/>'
    else:
        body = f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="12" fill="{"#ffffff" if container else f}" stroke="{s}" stroke-width="1.3"/>'
    return body + icon(kind, x, y, w) + text_block(x, y, w, h, name, 16, top=container or kind in ("BusinessRole", "Grouping"))


def anchor(a, b):
    """Point on the border of box a towards the centre of box b."""
    ax, ay, aw, ah = a; bx, by, bw, bh = b
    acx, acy, bcx, bcy = ax + aw / 2, ay + ah / 2, bx + bw / 2, by + bh / 2
    if abs(bcx - acx) * ah > abs(bcy - acy) * aw:  # left or right side
        return (ax + aw if bcx > acx else ax, acy)
    return (acx, ay + ah if bcy > acy else ay)


def svg_view(nodes, conns, notes, W, H):
    flat = flatten(nodes)
    containers = {p for (_, _, _, _, p) in flat.values() if p}
    out = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}"><rect width="{W}" height="{H}" fill="#fff"/>',
           '<defs><marker id="fa" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="8" markerHeight="8" orient="auto"><path d="M0 0 L10 5 L0 10 z" fill="#000"/></marker>'
           '<marker id="ha" viewBox="0 0 12 12" refX="11" refY="6" markerWidth="14" markerHeight="14" orient="auto"><path d="M0 0 L11 6 L0 12 z" fill="#fff" stroke="#000"/></marker></defs>']
    def depth(n):
        d = 0
        while flat[n][4]:
            n = flat[n][4]; d += 1
        return d
    isj = lambda n: E[n][0].endswith("Junction")
    for n in sorted(flat, key=depth):
        if not isj(n):
            x, y, w, h, _ = flat[n]
            out.append(shape(E[n][0], x, y, w, h, E[n][1], n in containers and E[n][0] == "BusinessProcess"))
    for c in conns:
        rel, a, b, label = c[:4]
        A, B = flat[a][:4], flat[b][:4]
        dash, mk = {"Flow": ("6 5", "fa"), "Realization": ("2 4", "ha"), "Association": ("", "")}[rel]
        style = f'fill="none" stroke="#000" stroke-width="1.3"' + (f' stroke-dasharray="{dash}"' if dash else "") + (f' marker-end="url(#{mk})"' if mk else "")
        if len(c) > 4:  # waypoints; "raw": the waypoints are the whole path
            pts = c[4]
            if len(c) > 5 and c[5] == "raw":
                d = "M" + " L".join(f"{px} {py}" for px, py in pts)
            else:
                x1, y1 = anchor(A, (pts[0][0], pts[0][1], 0, 0)); x2, y2 = anchor(B, (pts[-1][0], pts[-1][1], 0, 0))
                d = f"M{x1} {y1} " + " ".join(f"L{px} {py}" for px, py in pts) + f" L{x2} {y2}"
            out.append(f'<path d="{d}" {style}/>')
            if label:
                out.append(f'<text x="{pts[0][0] + 8}" y="{(pts[0][1] + pts[-1][1]) / 2}" font-family="Segoe UI, Inter, Arial, sans-serif" font-size="15" fill="#000" paint-order="stroke" stroke="#fff" stroke-width="4">{html.escape(label)}</text>')
            continue
        x1, y1 = anchor(A, B); x2, y2 = anchor(B, A)
        if abs(x1 - x2) > 2 and abs(y1 - y2) > 2:  # elbow: leave a junction sideways, enter a junction sideways
            path = f"M{x1} {y1} L{x2} {y1} L{x2} {y2}" if isj(a) else f"M{x1} {y1} L{x1} {y2} L{x2} {y2}"
        else:
            path = f"M{x1} {y1} L{x2} {y2}"
        out.append(f'<path d="{path}" {style}/>')
        if label:
            if abs(y1 - y2) < 3:
                lx, ly, anc = (x1 + x2) / 2, y1 - 6, "middle"
            else:
                lx, ly, anc = x1 + 8, (y1 + y2) / 2, "start"
            out.append(f'<text x="{lx}" y="{ly}" text-anchor="{anc}" font-family="Segoe UI, Inter, Arial, sans-serif" font-size="15" fill="#000" paint-order="stroke" stroke="#fff" stroke-width="4">{html.escape(label)}</text>')
    for n in flat:  # junctions on top of the lines that meet in them
        if isj(n):
            x, y, w, h, _ = flat[n]
            out.append(shape(E[n][0], x, y, w, h, "", False))
    for nid, x, y, w, h, text in notes:
        out.append(f'<path d="M{x} {y} h{w} v{h-10} l-10 10 h-{w-10} z" fill="#ffffff" stroke="#999" stroke-width="1"/>' + text_block(x, y, w, h, text, 14))
    out.append("</svg>")
    return "".join(out)


# ---------- Exchange format ----------
def emit_views(x, views, rel_ids, q):
    """Diagram views: nodes (nested as drawn, junctions at top level), notes and connections."""
    for vid, vname, nodes, conns, notes in views:
        x.append(f'<view identifier="{vid}" xsi:type="Diagram"><name xml:lang="en">{q(vname)}</name>')

        def emit(ns, ox=0, oy=0):
            for nid, nx, ny, w, h, kids in ns:
                x.append(f'<node identifier="{vid}-{nid}" elementRef="{nid}" xsi:type="Element" x="{ox+nx}" y="{oy+ny}" w="{w}" h="{h}">')
                emit(kids, ox + nx, oy + ny)
                x.append("</node>")
        emit(nodes)
        for nid, nx, ny, w, h, text in notes:
            x.append(f'<node identifier="{vid}-{nid}" xsi:type="Label" x="{nx}" y="{ny}" w="{w}" h="{h}"><label xml:lang="en">{q(text)}</label></node>')
        for t, a, b, label, *_ in conns:
            r = rel_ids[(t, a, b)]
            x.append(f'<connection identifier="{vid}-c-{r}" relationshipRef="{r}" xsi:type="Relationship" source="{vid}-{a}" target="{vid}-{b}"/>')
        x.append("</view>")


def emit_element(x, eid, t, n, d, q):
    x.append(f'<element identifier="{eid}" xsi:type="{t}">' + (f'<name xml:lang="en">{q(n)}</name>' if n else "")
             + (f'<documentation xml:lang="en">{q(d)}</documentation>' if d else "") + "</element>")


def emit_relationship(x, i, t, a, b, label, q, access=None):
    acc = f' accessType="{access}"' if t == "Access" and access else ""
    x.append(f'<relationship identifier="{i}" source="{a}" target="{b}" xsi:type="{t}"{acc}>' + (f'<name xml:lang="en">{q(label)}</name>' if label else "") + "</relationship>")


def xml_model():
    q = lambda s: html.escape(s, quote=True)
    rels, relid = relationships(E, VIEWS)
    x = ['<?xml version="1.0" encoding="UTF-8"?>',
         '<model xmlns="http://www.opengroup.org/xsd/archimate/3.0/" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" '
         'xsi:schemaLocation="http://www.opengroup.org/xsd/archimate/3.0/ http://www.opengroup.org/xsd/archimate/3.1/archimate3_Diagram.xsd" identifier="bp-ob-model">',
         '<name xml:lang="en">BP-OB Off-boarding of a data space participant</name>',
         '<documentation xml:lang="en">Business process views of step 1 (requirements), simpl-offboarding. Generated by views.py.</documentation>', "<elements>"]
    for eid, (t, n, d) in E.items():
        emit_element(x, eid, t, n, d, q)
    x.append("</elements><relationships>")
    for i, t, a, b, label in rels:
        emit_relationship(x, i, t, a, b, label, q)
    x.append("</relationships><views><diagrams>")
    emit_views(x, VIEWS, relid, q)
    x.append("</diagrams></views></model>")
    return "\n".join(x) + "\n"


def xsd_check(path):
    """Validate an exchange file against the Open Group 3.1 XSD with xmllint, offline, when ARCHIMATE_XSD_DIR is set."""
    xsd = os.environ.get("ARCHIMATE_XSD_DIR")
    if not xsd:
        print(f"{path.name}: schema check skipped (set ARCHIMATE_XSD_DIR)")
        return
    xsd = Path(xsd)
    with tempfile.TemporaryDirectory() as tmp:
        cat = Path(tmp) / "catalog.xml"
        cat.write_text('<?xml version="1.0"?><catalog xmlns="urn:oasis:names:tc:entity:xmlns:xml:catalog">'
                       f'<system systemId="http://www.w3.org/2001/xml.xsd" uri="{(xsd / "xml.xsd").as_uri()}"/>'
                       f'<uri name="http://www.w3.org/2001/xml.xsd" uri="{(xsd / "xml.xsd").as_uri()}"/></catalog>', encoding="utf-8")
        r = subprocess.run(["xmllint", "--nonet", "--noout", "--schema", str(xsd / "archimate3_Diagram.xsd"), str(path)],
                           env={**os.environ, "XML_CATALOG_FILES": str(cat)}, capture_output=True, text=True)
    print((r.stderr or r.stdout).strip())
    if r.returncode:
        raise SystemExit(f"{path.name} fails the ArchiMate 3.1 schema")


def render_png(views, media):
    py = os.environ.get("PLAYWRIGHT_PY")
    if not py:
        return
    script = ("import sys\nfrom playwright.sync_api import sync_playwright\nwith sync_playwright() as p:\n b=p.chromium.launch()\n"
              " for svg,png,w,h in [a.split('|') for a in sys.argv[1:]]:\n  pg=b.new_page(viewport={'width':int(w),'height':int(h)})\n"
              "  pg.set_content('<html><body style=\"margin:0\">'+open(svg).read()+'</body></html>'); pg.screenshot(path=png, animations='disabled', caret='initial', timeout=60000)\n b.close()\n")
    args = [f"{media/(v[0]+'.svg')}|{media/(v[0]+'.png')}|{v[1]}|{v[2]}" for v in views]
    subprocess.run([py, "-c", script, *args], check=True)


FIG = [("bp-ob-figure-1", 1260, 950), ("bp-ob-figure-2", 1480, 1550)]


def main():
    out = HERE / "bp-ob-offboarding.xml"
    out.write_text(xml_model(), encoding="utf-8")
    xsd_check(out)
    for (name, W, H), (_vid, _vn, n, c, no) in zip(FIG, VIEWS):
        (HERE / "media" / f"{name}.svg").write_text(svg_view(n, c, no, W, H), encoding="utf-8")
    render_png(FIG, HERE / "media")
    print("written")


if __name__ == "__main__":
    main()
