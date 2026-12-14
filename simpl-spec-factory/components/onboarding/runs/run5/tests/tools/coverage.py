"""Build the tables of COVERAGE.md from the feature tags, ids.json and decisions.json.

Usage: python tools/coverage.py ../input > coverage/generated.md
The hand-written parts of COVERAGE.md (reasons, assumptions, questions) live in COVERAGE.md itself;
this script prints the tables that are pasted between its markers.
"""
import glob
import json
import os
import re
import sys
from collections import defaultdict

INPUT = sys.argv[1] if len(sys.argv) > 1 else "../input"
HERE = os.path.dirname(os.path.abspath(__file__))
FEATURES = os.path.join(HERE, "..", "features")
REASONS = json.load(open(os.path.join(HERE, "reasons.json")))

ids = json.load(open(os.path.join(INPUT, "ids.json")))
decisions = json.load(open(os.path.join(INPUT, "decisions", "decisions.json")))
retired = set()
for d in decisions:
    retired.update(d.get("retires") or [])
retired.discard("SIMPL-24286/AC3")  # D74 as settled: "un-retire SIMPL-24286/AC3"
md = open(os.path.join(INPUT, "decisions", "decisions.md")).read()
all_decision_ids = re.findall(r"^\| ([DEQ]\d+) \|", md, re.M)
live_decision_ids = [d["id"] for d in decisions]

# scenario name and tags per feature file
scenarios = []  # (file, name, tags)
for path in sorted(glob.glob(os.path.join(FEATURES, "*.feature"))):
    pending = []
    for line in open(path, encoding="utf-8"):
        s = line.strip()
        if s.startswith("@"):
            pending += s.split()
        elif re.match(r"(Scenario Outline|Scenario|Example):", s):
            name = s.split(":", 1)[1].strip()
            scenarios.append((os.path.basename(path), name, set(pending)))
            pending = []
        elif s.startswith("Feature:"):
            pending = []
        elif s.startswith("Examples"):
            pending = []

by_tag = defaultdict(list)
for f, name, tags in scenarios:
    for t in tags:
        by_tag[t].append((f, name, tags))


def ref(entries):
    out = []
    for f, name, tags in entries:
        mark = []
        if "@wip" in tags:
            mark.append("wip")
        if "@ui" in tags:
            mark.append("ui")
        out.append(f"{f}: {name}" + (f" ({', '.join(mark)})" if mark else ""))
    return "<br>".join(out)


live_acs = []
for story in ids["stories"]:
    for ac in story["acs"]:
        if ac.get("struck") or ac["id"] in retired:
            continue
        live_acs.append((story["key"], story["title"], ac["id"]))

print("## Acceptance criteria\n")
covered = runnable = 0
rows, uncovered = [], []
for key, title, acid in live_acs:
    tag = "@AC_" + acid.replace("/", "_")
    entries = by_tag.get(tag, [])
    if entries:
        covered += 1
        if any("@wip" not in t and "@ui" not in t for _, _, t in entries):
            runnable += 1
        rows.append(f"| {acid} | {ref(entries)} |")
    else:
        uncovered.append(acid)
        rows.append(f"| {acid} | not covered: {REASONS['acs'].get(acid, 'see the reasons below')} |")
print(f"Live criteria: {len(live_acs)} (ids.json minus struck and D74 retired). "
      f"With a scenario: {covered}. With a runnable API scenario: {runnable}. Not covered: {len(uncovered)}.\n")
print("| Criterion | Scenarios |\n|---|---|")
print("\n".join(rows))

print("\n## Decisions\n")
print("| Decision | Status | Scenarios, or why none |\n|---|---|---|")
for did in all_decision_ids:
    if did.startswith("Q"):
        continue
    status = next((d["status"] for d in decisions if d["id"] == did), "dropped")
    entries = by_tag.get("@" + did, [])
    if entries:
        cell = f"scenarios: {len(entries)}, for example: " + ref(entries[:3])
    else:
        cell = REASONS["decisions"].get(did, "no scenario")
    print(f"| {did} | {status} | {cell} |")

print("\n## Quality targets (NFR-13)\n")
print("| Target | Status | Load test |\n|---|---|---|")
for qid in [q for q in all_decision_ids if q.startswith("Q")]:
    print(f"| {qid} | dropped | none: {REASONS['decisions'].get(qid, 'dropped, so no target is live')} |")

counts = defaultdict(int)
for f, name, tags in scenarios:
    counts[f] += 1
print("\n## Scenario counts\n")
print("| Feature file | Scenarios (outlines count once) |\n|---|---|")
for f in sorted(counts):
    print(f"| {f} | {counts[f]} |")
print(f"| total | {sum(counts.values())} |")
json.dump({"uncovered": uncovered}, open(os.path.join(HERE, "..", "coverage", "uncovered.json"), "w"), indent=1)
