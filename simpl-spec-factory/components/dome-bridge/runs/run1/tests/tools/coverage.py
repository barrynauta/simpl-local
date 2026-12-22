"""Writes COVERAGE.md from the tags of the feature files, input/ids.json and the decisions."""
import json
import re
from pathlib import Path

from behave.parser import parse_file

root = Path(__file__).resolve().parent.parent
inp = root.parent / "input"
ids = json.loads((inp / "ids.json").read_text())
decisions = json.loads((inp / "decisions" / "decisions.json").read_text())
decisions = decisions if isinstance(decisions, list) else decisions["decisions"]

scenarios = []
for path in sorted((root / "features").rglob("*.feature")):
    feature = parse_file(str(path))
    for s in feature.walk_scenarios():
        name = s.name.split(" -- @")[0]
        label = name if name.startswith("DOME-") else f"{path.stem.replace('decisions_', 'own ')}: {name}"
        label = re.sub(r" \((main|corner)\)$", "", label)
        scenarios.append((label, set(s.effective_tags)))


def with_tag(tag):
    return list(dict.fromkeys((n, "wip" in t) for n, t in scenarios if tag in t))


OUT = {7, 8, 9, 20, 21, 22, 23}
lines = ["# Coverage", "", "## Acceptance criteria", "", "| Criterion | Scenarios | Not covered, and why |", "|---|---|---|"]
covered = total = 0
for story in ids["stories"]:
    number = int(story["key"].split("-")[1])
    for ac in story["acs"]:
        if ac.get("struck"):
            continue
        total += 1
        found = with_tag("AC_" + ac["id"].replace("/", "_"))
        run = [n for n, wip in found if not wip]
        why = ""
        if ac["id"] in ("DOME-3/AC5", "DOME-6/AC21"):
            lines.append(f"| {ac['id']} | {run[0]} | not verified unless the stack restarts the Bridge for "
                         "`stack.sh quick-search`: E8 names no command |")
            continue
        if not run:
            if number in (7, 8, 9):
                why = "@wip: neighbour component (Schema Manager, Query Mapper Adapter), not in this build (build.yaml scope, S3)"
            elif number >= 20:
                why = "@wip, @ui, @manual: Governance Authority UI, not in this build (build.yaml scope, V6)"
            elif ac["id"] == "DOME-1/AC4":
                why = "@wip: needs a deployment with no DOME environment; no stack command is decided for that"
            else:
                why = "no scenario"
        else:
            covered += 1
        extra = f" (+{len(run) - 1} own)" if len(run) > 1 else ""
        lines.append(f"| {ac['id']} | {run[0] if run else (found[0][0] if found else '-')}{extra} | {why} |")
lines += ["", f"Covered by a runnable scenario: {covered} of {total}.", "",
          "DOME-3/AC5 and DOME-6/AC21 are not counted: they are skipped (not verified) without a quick-search command.",
          "DOME-4/AC1 is also skipped (not verified) if sandbox and the second environment declare one base URL.",
          "Replica criteria (DOME-15/AC15, DOME-16/AC8, DOME-17/AC9) are checked by killing and restarting the one",
          "Bridge container while DOME still holds the call; a second replica is not in the stack.", ""]

WHY = {
    "D1": "input scan hits, no behaviour", "D7": "", "D36": "data model, not visible from outside",
    "D37": "data ownership, not visible from outside", "D34": "term only", "D35": "term only",
    "E1": "test environment, used by every scenario", "E2": "test environment (protected- secret: DOME-14/AC10)",
    "E3": "test environment (the suite brings its own fakes behind WireMock)", "E4": "test environment values",
    "E5": "test order, implemented in run.sh", "E6": "reuse choice, not visible from outside",
    "E9": "test environment: the suite uses the four names only",
    "Q3": "availability, recovery and restore: step 70 measurement, not an API scenario",
    "Q4": "design load: search rate in the load test; 1000 records and 2 replicas are not exercised",
    "Q5": "maintainability: build tools (coverage, mutation, static analysis), not black box",
    "D19": "", "D32": "", "Q1": "",
}
lines += ["## Decisions", "", "| Decision | Scenarios (up to 4 shown) | None, and why |", "|---|---|---|"]
for d in decisions:
    did = d["id"]
    found = [n for n, wip in with_tag(did) if not wip]
    if did in ("Q3", "Q4", "Q5"):
        found = []  # @Q3, @Q4 on specified scenarios are question ids of step 1 and 2, not these decisions
    shown = "; ".join(found[:4]) + (f" (+{len(found) - 4} more)" if len(found) > 4 else "")
    note = "" if found else WHY.get(did, "no scenario of its own")
    if did == "D40":
        note = "list of contract changes; see the @D40 and @D27 scenarios" if not found else ""
    lines.append(f"| {did} | {shown or '-'} | {note} |")

lines += ["", "## Quality targets", "", "| Target | Checked by |", "|---|---|",
          "| Q1 10.5 s when DOME does not answer | DOME-6/AC4 |",
          "| Q1 searchDome p95 < 500 ms, 20 searches/s, errors < 1 % | load task `searchDome` |",
          "| Q1 other operations p95 < 300 ms | load tasks named after each operationId (an operation with under 20 samples is listed as not judged; discovery delete and create are timed before the search load) |",
          "| Q2 limits with defined errors | decisions_limits.feature, DOME-2/AC11, the DOME 5 MB scenario |",
          "| Q2 bounded queries, 512 MB, 1 CPU | not black box: build review and step 70 container limits |",
          "| Q3 ready within 60 s, 99.5 %, RTO, RPO, restore | not measured here: step 70 (restore test); readiness is checked for UP only |",
          "| Q4 20 searches/s | load task `searchDome`; 10 orders/min is roughly the manager user; 1000 records and 2 replicas not measured |",
          "| Q5 coverage, mutation, static analysis, complexity | not black box: build tools |", ""]
lines += ["The `@Q3`, `@Q4`, `@Q8`, `@Q11` tags on specified scenarios are question ids of the earlier steps, not decisions.", ""]
lines.append((root / "tools" / "coverage_notes.md").read_text())
(root / "COVERAGE.md").write_text("\n".join(lines))
