"""Maps the scenario tags to the live acceptance criteria and the decisions, checks that every scenario carries a
criterion or decision tag, and writes COVERAGE.md. Run: .venv/bin/python tools/check_coverage.py [--write]
Exit code 1 when a scenario has neither tag or a live criterion has no scenario and no reason."""
import collections
import glob
import os
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from live_acs import load  # noqa: E402
from coverage_notes import AC_REASONS, D_REASONS, HEADER, QUESTIONS, UI_NOTES  # noqa: E402
from behave.parser import parse_file  # noqa: E402

WORK = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."))
AC_RE = re.compile(r"^AC_(SIMPL-\d+)_(AC\d+)$")
D_RE = re.compile(r"^([DEQ]\d+)$")


def scenarios():
    out = []
    for path in sorted(glob.glob(os.path.join(WORK, "features", "*.feature"))):
        feat = parse_file(path)
        for sc in feat.scenarios:
            tags = [str(t) for t in feat.tags] + [str(t) for t in sc.tags]
            out.append({"file": os.path.basename(path), "name": sc.name, "tags": tags,
                        "line": sc.line, "wip": "wip" in tags or "manual" in tags, "ui": "ui" in tags})
    return out


def label(s):
    flags = "".join(f" @{f}" for f in ("ui", "a11y", "wip", "manual", "store_down") if f in s["tags"])
    return f'{s["file"]}:{s["line"]} {s["name"]}{flags}'


def main(write):
    stories, retired, decisions = load()
    scs = scenarios()
    by_ac, by_d, untagged = collections.defaultdict(list), collections.defaultdict(list), []
    for s in scs:
        acs = [f"{m.group(1)}/{m.group(2)}" for t in s["tags"] if (m := AC_RE.match(t))]
        ds = [t for t in s["tags"] if D_RE.match(t)]
        if not acs and not ds:
            untagged.append(s)
        for a in acs:
            by_ac[a].append(s)
        for d in ds:
            by_d[d].append(s)
    live = [a for st in stories for a in st["live"]]
    unknown = sorted(a for a in by_ac if a not in live)
    problems = []
    lines = [HEADER.strip(), ""]

    # counts
    per_file = collections.Counter(s["file"] for s in scs)
    kinds = collections.Counter()
    for s in scs:
        for k in ("ui", "a11y", "wip", "manual", "negative", "store_down"):
            if k in s["tags"]:
                kinds[k] += 1
    lines += ["## Counts", "", f"Scenarios (outlines count once): {len(scs)}.", "",
              "| Feature file | Scenarios |", "|---|---|"]
    lines += [f"| {f} | {n} |" for f, n in sorted(per_file.items())]
    lines += ["", "| Tag kind | Scenarios |", "|---|---|"]
    lines += [f"| @{k} | {kinds[k]} |" for k in ("ui", "a11y", "wip", "manual", "negative", "store_down")]
    lines += [f"| criterion tags (@AC_...) | {sum(1 for s in scs if any(AC_RE.match(t) for t in s['tags']))} |",
              f"| decision tags (@D/@E/@Q) | {sum(1 for s in scs if any(D_RE.match(t) for t in s['tags']))} |"]

    # criteria
    covered_run = covered_wip = uncovered = 0
    ac_lines = []
    for st in stories:
        if not st["live"]:
            continue
        ac_lines += ["", f'### {st["key"]} {st["title"]}', ""]
        for a in st["live"]:
            hits = by_ac.get(a, [])
            runnable = [h for h in hits if not h["wip"]]
            if runnable:
                covered_run += 1
                ac_lines.append(f"- {a}: " + "; ".join(label(h) for h in hits))
                if a in AC_REASONS:
                    ac_lines.append(f"  - Note: {AC_REASONS[a]}")
            elif hits:
                covered_wip += 1
                reason = AC_REASONS.get(a)
                if not reason:
                    problems.append(f"{a}: only @wip or @manual scenarios and no reason")
                ac_lines.append(f"- {a}: @wip or @manual only: " + "; ".join(label(h) for h in hits) + f". Why: {reason}")
            else:
                uncovered += 1
                reason = AC_REASONS.get(a)
                if not reason:
                    problems.append(f"{a}: no scenario and no reason")
                ac_lines.append(f"- {a}: NOT COVERED. Why: {reason}")
    lines += ["", "## Acceptance criteria", "",
              f"Live criteria: {len(live)} (retired by D74: {len(retired)}, SIMPL-24286/AC3 un-retired). "
              f"Covered by a runnable scenario: {covered_run}. Covered only by @wip or @manual scenarios: {covered_wip}. "
              f"Not covered: {uncovered}.", "",
              "A criterion counts as covered when a scenario carries its tag. @ui scenarios run with `./run.sh ui` "
              "(browser steps of step 60); @manual scenarios are checked by hand (reasons below)."]
    lines += ac_lines

    # decisions
    lines += ["", "## Decisions", "", "| Decision | Status | Topic | Scenarios | Note |", "|---|---|---|---|---|"]
    for d in decisions:
        did = d["id"]
        hits = by_d.get(did, [])
        n_ui = sum(1 for h in hits if h["ui"])
        n_wip = sum(1 for h in hits if h["wip"])
        cnt = f"{len(hits)} ({n_ui} @ui, {n_wip} @wip or @manual)" if hits else "none"
        note = D_REASONS.get(did, "")
        if not hits and not note:
            problems.append(f"{did}: no scenario and no reason")
        topic = d.get("topic", "").replace("|", "/")
        lines.append(f'| {did} | {d.get("status", "")} | {topic} | {cnt} | {note} |')
    lines += ["", "Scenario lists per decision: run `.venv/bin/behave --dry-run -f plain --tags=@D12` (any tag)."]

    lines += ["", UI_NOTES.strip(), "", QUESTIONS.strip(), ""]

    if untagged:
        problems += [f"untagged scenario {label(s)}" for s in untagged]
    problems += [f"note for a criterion that is not live: {a}" for a in AC_REASONS if a not in live]
    if unknown:
        problems += [f"tag of a criterion that is not live: {a}" for a in unknown]
    text = ("\n".join(lines) + "\n").replace("\u2014", "-").replace("\u2013", "-")
    if write:
        open(os.path.join(WORK, "COVERAGE.md"), "w").write(text)
    print(f"scenarios {len(scs)}, live ACs {len(live)}, runnable {covered_run}, wip-only {covered_wip}, "
          f"uncovered {uncovered}, untagged {len(untagged)}")
    for p in problems:
        print("PROBLEM", p)
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main("--write" in sys.argv))
