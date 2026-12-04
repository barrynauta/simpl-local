#!/usr/bin/env python3
"""Business process views of BP-OB (off-boarding), in ArchiMate.

One layout spec makes two things:
- bp-ob-offboarding.xml: the model in the ArchiMate Model Exchange File Format (3.1), with both
  views and their layout, to open in Archi or any ArchiMate tool (File > Import > Open Exchange XML);
- media/bp-ob-figure-1.svg/.png (overview, happy path) and media/bp-ob-figure-2.svg/.png (detailed,
  with failure exits), drawn in the same notation and style as the BP03A figures.

Run: python3 views.py  (PNG needs Playwright; give its python with PLAYWRIGHT_PY=...)
"""
import html
import os
import subprocess
import sys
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
    "s01": ("BusinessProcess", "BP-OB.01 Select participant & confirm off-boarding", "OB-R01"),
    "s02": ("BusinessProcess", "BP-OB.02 Verify no active contracts", "OB-R02, OB-R08, OB-R09"),
    "s03": ("BusinessProcess", "BP-OB.03 Verify no active resource descriptions (providers)", "Providers only; a consumer passes this step (OB-R03, OB-R14)."),
    "s04": ("BusinessProcess", "BP-OB.04 Report failed checks", "Nothing changes; the operator sees which check failed (OB-R04)."),
    "s05": ("BusinessProcess", "BP-OB.05 Revoke credentials & close the participant", "Marks the participant, suspends its valid credentials at once, then revokes every credential and closes it (OB-R05, OB-R06, OB-R07, OB-R10)."),
    "s08": ("BusinessProcess", "BP-OB.08 Request forced off-boarding (with a reason)", "Only when a check could not be performed, never when it found something active; the reason is mandatory (OB-R16)."),
    "s09": ("BusinessProcess", "BP-OB.09 Confirm forced off-boarding (second representative)", "Four eyes: another representative of the Governance Authority confirms; the checks are run again (OB-R16)."),
    "s06": ("BusinessProcess", "BP-OB.06 Notify participant of off-boarding", "OB-R12"),
    "s07": ("BusinessProcess", "BP-OB.07 Receive off-boarding notice", "OB-R12"),
    "j1": ("Junction", "", ""), "j2": ("Junction", "", ""),
    "o-done": ("Outcome", "BP-OB Participant offboarded", "OB-R05, OB-R06, OB-R15"),
    "o-stop": ("Outcome", "BP-OB Off-boarding stopped, nothing changed", "OB-R04, OB-R08"),
    "g-pre": ("Grouping", "BP-OB Prerequisites", ""),
    "o-onb": ("Outcome", "BP03A Participant onboarded", ""),
    "o-prep": ("Outcome", "Participant has ended its contracts and withdrawn its resource descriptions", "Done by the participant beforehand; not part of this process (out of scope)."),
}

# Views: list of nodes (id, x, y, w, h) with optional children, notes, and connections (rel type, src, tgt, label)
V1_NODES = [
    ("r-ga", 10, 10, 420, 770, [
        ("ev", 95, 45, 250, 80, []),
        ("p-ga", 45, 150, 350, 600, [
            ("s01", 50, 70, 250, 80, []), ("s02", 50, 180, 250, 80, []), ("s03", 50, 290, 250, 80, []),
            ("s05", 50, 400, 250, 80, []), ("s06", 50, 510, 250, 80, [])])]),
    ("r-pa", 440, 10, 420, 770, [
        ("p-pa", 35, 150, 350, 600, [("s07", 50, 510, 250, 80, [])])]),
    ("o-done", 555, 820, 250, 85, []),
]
V1_CONN = [("Flow", "ev", "s01", ""), ("Flow", "s01", "s02", ""), ("Flow", "s02", "s03", ""), ("Flow", "s03", "s05", ""),
           ("Flow", "s05", "s06", ""), ("Flow", "s06", "s07", ""), ("Realization", "p-pa", "o-done", "")]
V1_NOTES = []

V2_NODES = [
    ("g-pre", 60, 10, 1200, 175, [
        ("o-onb", 140, 50, 300, 85, []), ("o-prep", 620, 45, 380, 95, [])]),
    ("r-ga", 60, 210, 790, 1200, [
        ("ev", 80, 35, 250, 75, []),
        ("p-ga", 35, 140, 720, 1030, [
            ("s01", 45, 70, 250, 80, []), ("s02", 45, 200, 250, 80, []),
            ("j1", 162, 320, 16, 16, []),
            ("s03", 45, 380, 250, 80, []), ("j2", 162, 500, 16, 16, []),
            ("s04", 420, 290, 250, 80, []),
            ("s08", 420, 455, 250, 80, []), ("s09", 420, 620, 250, 80, []),
            ("s05", 45, 620, 250, 80, []), ("s06", 45, 760, 250, 80, [])])]),
    ("r-pa", 870, 210, 390, 1200, [
        ("p-pa", 30, 140, 330, 1030, [("s07", 40, 760, 250, 80, [])])]),
    ("o-done", 940, 1450, 260, 85, []),
    ("o-stop", 525, 1450, 260, 85, []),
]
V2_CONN = [("Flow", "ev", "s01", ""), ("Flow", "s01", "s02", ""), ("Flow", "s02", "j1", ""),
           ("Flow", "j1", "s03", "Passed"), ("Flow", "j1", "s04", "Failed or not possible"),
           ("Flow", "s03", "j2", ""), ("Flow", "j2", "s04", "Failed or not possible", [(400, 858), (400, 680)]), ("Flow", "j2", "s05", "Passed"),
           ("Flow", "s04", "s08", "Not possible only"), ("Flow", "s08", "s09", ""), ("Flow", "s09", "s05", "Confirmed"),
           ("Flow", "s05", "s06", ""), ("Flow", "s06", "s07", ""),
           ("Realization", "p-pa", "o-done", ""), ("Realization", "s04", "o-stop", "", [(800, 680), (800, 1420), (655, 1420)])]
V2_NOTES = [("n1", 410, 1180, 210, 95, "Can be repeated safely until the participant is Offboarded; from the start no new credentials are issued."),
            ("n4", 630, 1180, 160, 150, "Four eyes: a second representative confirms, with the reason. Never when a check found something active."),
            ("n2", 410, 1290, 210, 80, "Every attempt is recorded: who, when, result, failed checks."),
            ("n3", 1070, 60, 180, 85, "Done by the participant, outside this process.")]


def flatten(nodes, ox=0, oy=0, parent=None, out=None):
    out = {} if out is None else out
    for nid, x, y, w, h, kids in nodes:
        out[nid] = (ox + x, oy + y, w, h, parent)
        flatten(kids, ox + x, oy + y, nid, out)
    return out


# ---------- SVG ----------
FILL = {"BusinessRole": ("#f5f5f5", "#b4b4b4"), "BusinessProcess": ("#ffffb5", "#c9c97f"), "BusinessEvent": ("#b5ffb5", "#7fc97f"),
        "Outcome": ("#ffb5b5", "#c98a8a"), "Grouping": ("#fbfbfb", "#c0c0c0"), "Junction": ("#ffffff", "#333333")}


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
    if kind == "Junction":
        return f'<circle cx="{x+w/2}" cy="{y+h/2}" r="{w/2}" fill="#fff" stroke="#333" stroke-width="1.3"/>'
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
    order = sorted(flat, key=lambda n: (0 if n in containers else 1))

    def depth(n):
        d = 0
        while flat[n][4]:
            n = flat[n][4]; d += 1
        return d
    for n in sorted(flat, key=depth):
        x, y, w, h, _ = flat[n]
        out.append(shape(E[n][0], x, y, w, h, E[n][1], n in containers and E[n][0] == "BusinessProcess"))
    for c in conns:
        rel, a, b, label = c[:4]
        if rel == "Association":
            continue
        A, B = flat[a][:4], flat[b][:4]
        if len(c) > 4:  # waypoints
            pts = c[4]
            x1, y1 = anchor(A, (pts[0][0], pts[0][1], 0, 0)); x2, y2 = anchor(B, (pts[-1][0], pts[-1][1], 0, 0))
            dash, mk = ("6 5", "fa") if rel == "Flow" else ("2 4", "ha")
            d = f"M{x1} {y1} " + " ".join(f"L{px} {py}" for px, py in pts) + f" L{x2} {y2}"
            out.append(f'<path d="{d}" fill="none" stroke="#000" stroke-width="1.3" stroke-dasharray="{dash}" marker-end="url(#{mk})"/>')
            if label:
                out.append(f'<text x="{pts[0][0] + 8}" y="{(pts[0][1] + pts[-1][1]) / 2}" font-family="Segoe UI, Inter, Arial, sans-serif" font-size="15" fill="#000" paint-order="stroke" stroke="#fff" stroke-width="4">{html.escape(label)}</text>')
            continue
        x1, y1 = anchor(A, B); x2, y2 = anchor(B, A)
        if E[a][0] == "Junction" or E[b][0] == "Junction":
            pass
        dash, mk = ("6 5", "fa") if rel == "Flow" else ("2 4", "ha")
        if abs(x1 - x2) > 2 and abs(y1 - y2) > 2:  # elbow
            path = f"M{x1} {y1} L{x2} {y1} L{x2} {y2}" if E[a][0] == "Junction" else f"M{x1} {y1} L{x1} {y2} L{x2} {y2}"
        else:
            path = f"M{x1} {y1} L{x2} {y2}"
        out.append(f'<path d="{path}" fill="none" stroke="#000" stroke-width="1.3" stroke-dasharray="{dash}" marker-end="url(#{mk})"/>')
        if label:
            lx, ly = ((x1 + x2) / 2, y1 - 6) if abs(y1 - y2) < 3 or E[a][0] == "Junction" and abs(x1 - x2) > 2 else (x1 + 8, (y1 + y2) / 2)
            anchor_txt = "middle" if abs(y1 - y2) < 3 or abs(x1 - x2) > 2 else "start"
            out.append(f'<text x="{lx}" y="{ly}" text-anchor="{anchor_txt}" font-family="Segoe UI, Inter, Arial, sans-serif" font-size="15" fill="#000" paint-order="stroke" stroke="#fff" stroke-width="4">{html.escape(label)}</text>')
    for nid, x, y, w, h, text in notes:
        out.append(f'<path d="M{x} {y} h{w} v{h-10} l-10 10 h-{w-10} z" fill="#ffffff" stroke="#999" stroke-width="1"/>' + text_block(x, y, w, h, text, 14))
    out.append("</svg>")
    return "".join(out)


# ---------- Exchange format ----------
def xml_model():
    q = lambda s: html.escape(s, quote=True)
    rels, rid = [], 0
    allconns = [("v1", c) for c in V1_CONN] + [("v2", c) for c in V2_CONN]
    relid = {}
    for v, (t, a, b, label, *_) in allconns:
        key = (t, a, b)
        if key not in relid:
            rid += 1; relid[key] = f"rel-{rid}"; rels.append((relid[key], t, a, b, label))
    # role assignment and composition
    for t, a, b in [("Assignment", "r-ga", "p-ga"), ("Assignment", "r-pa", "p-pa")] + \
            [("Composition", "p-ga", s) for s in ("s01", "s02", "s03", "s04", "s05", "s06", "s08", "s09", "j1", "j2")] + [("Composition", "p-pa", "s07"), ("Composition", "g-pre", "o-onb"), ("Composition", "g-pre", "o-prep")]:
        rid += 1; relid[(t, a, b)] = f"rel-{rid}"; rels.append((relid[(t, a, b)], t, a, b, ""))
    x = ['<?xml version="1.0" encoding="UTF-8"?>',
         '<model xmlns="http://www.opengroup.org/xsd/archimate/3.0/" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" '
         'xsi:schemaLocation="http://www.opengroup.org/xsd/archimate/3.0/ http://www.opengroup.org/xsd/archimate/3.1/archimate3_Diagram.xsd" identifier="bp-ob-model">',
         '<name xml:lang="en">BP-OB Off-boarding of a data space participant</name>',
         '<documentation xml:lang="en">Business process views of step 1 (requirements), simpl-offboarding. Generated by views.py.</documentation>', "<elements>"]
    for eid, (t, n, d) in E.items():
        extra = ' junctionType="or"' if t == "Junction" else ""
        x.append(f'<element identifier="{eid}" xsi:type="{t}"{extra}>' + (f'<name xml:lang="en">{q(n)}</name>' if n else "<name xml:lang=\"en\"/>")
                 + (f'<documentation xml:lang="en">{q(d)}</documentation>' if d else "") + "</element>")
    x.append("</elements><relationships>")
    for i, t, a, b, label in rels:
        x.append(f'<relationship identifier="{i}" source="{a}" target="{b}" xsi:type="{t}">' + (f'<name xml:lang="en">{q(label)}</name>' if label else "") + "</relationship>")
    x.append("</relationships><views><diagrams>")
    for vid, vname, nodes, conns, notes in [("v1", "BP-OB figure 1: overview", V1_NODES, V1_CONN, V1_NOTES), ("v2", "BP-OB figure 2: detailed", V2_NODES, V2_CONN, V2_NOTES)]:
        flat = flatten(nodes)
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
            x.append(f'<connection identifier="{vid}-c-{relid[(t, a, b)]}" relationshipRef="{relid[(t, a, b)]}" xsi:type="Relationship" source="{vid}-{a}" target="{vid}-{b}"/>')
        x.append("</view>")
    x.append("</diagrams></views></model>")
    return "\n".join(x) + "\n"


def main():
    (HERE / "bp-ob-offboarding.xml").write_text(xml_model(), encoding="utf-8")
    views = [("bp-ob-figure-1", V1_NODES, V1_CONN, V1_NOTES, 870, 920), ("bp-ob-figure-2", V2_NODES, V2_CONN, V2_NOTES, 1280, 1550)]
    for name, n, c, no, W, H in views:
        (HERE / "media" / f"{name}.svg").write_text(svg_view(n, c, no, W, H), encoding="utf-8")
    py = os.environ.get("PLAYWRIGHT_PY")
    if py:
        script = ("import sys\nfrom playwright.sync_api import sync_playwright\nwith sync_playwright() as p:\n b=p.chromium.launch()\n"
                  " for svg,png,w,h in [a.split('|') for a in sys.argv[1:]]:\n  pg=b.new_page(viewport={'width':int(w),'height':int(h)})\n"
                  "  pg.set_content('<html><body style=\"margin:0\">'+open(svg).read()+'</body></html>'); pg.screenshot(path=png, animations='disabled', caret='initial', timeout=60000)\n b.close()\n")
        args = [f"{HERE/'media'/(v[0]+'.svg')}|{HERE/'media'/(v[0]+'.png')}|{v[4]}|{v[5]}" for v in views]
        subprocess.run([py, "-c", script, *args], check=True)
    print("written")


if __name__ == "__main__":
    main()
