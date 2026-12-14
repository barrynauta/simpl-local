"""Checks the tag rules of the suite: every scenario has an AC tag or a decision tag; every REG id has a scenario.
Prints scenario counts per feature file and per tag kind. Usage: python3 tools/check_tags.py"""
import collections
import os
import re
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
FEATURES = os.path.join(HERE, "..", "features")
DECISION = re.compile(r"^@(D\d+|E\d+|Q\d+)$")
AC = re.compile(r"^@AC_SIMPL-\d+_AC\d+$")


def scenarios(path):
    """(feature tags, scenario name, tags, examples tag sets) for each scenario of a file."""
    feature_tags, pending, out, current = [], [], [], None
    for raw in open(path, encoding="utf-8"):
        line = raw.strip()
        if line.startswith("@"):
            pending += line.split()
            continue
        if line.startswith("Feature:"):
            feature_tags, pending = pending, []
        elif line.startswith("Scenario"):
            current = {"file": os.path.relpath(path, FEATURES), "name": line, "tags": feature_tags + pending,
                       "examples": []}
            out.append(current)
            pending = []
        elif line.startswith("Examples") and current is not None:
            current["examples"].append(pending)
            pending = []
        elif line and not line.startswith("#"):
            pending = [] if not line.startswith("@") else pending
    return out


def main():
    problems, per_file, per_kind, regs = [], collections.Counter(), collections.Counter(), set()
    for root, _dirs, files in os.walk(FEATURES):
        for f in sorted(files):
            if not f.endswith(".feature"):
                continue
            for sc in scenarios(os.path.join(root, f)):
                groups = sc["examples"] or [[]]
                for ex in groups:
                    tags = sc["tags"] + ex
                    per_file[sc["file"]] += 1
                    kinds = set()
                    for t in tags:
                        if AC.match(t):
                            kinds.add("AC")
                        elif DECISION.match(t):
                            kinds.add("decision")
                        elif t.startswith("@REG-"):
                            kinds.add("regression")
                            regs.add(t[1:])
                        elif re.match(r"^@(OWA|MSV|NFR|BLG)-", t):
                            kinds.add("rule")
                    for t in ("@ui", "@wip", "@negative", "@manual", "@store_down"):
                        if t in tags:
                            kinds.add(t[1:])
                    for k in kinds:
                        per_kind[k] += 1
                    if "AC" not in kinds and "decision" not in kinds:
                        problems.append(f"{sc['file']}: {sc['name']} has neither an AC nor a decision tag")
    want = {f"REG-{i:03d}" for i in range(1, 22)}
    for missing in sorted(want - regs):
        problems.append(f"no scenario for {missing}")
    print("scenario groups per file (an outline counts once per Examples block):")
    for f, n in sorted(per_file.items()):
        print(f"  {f}: {n}")
    print("per tag kind:", dict(sorted(per_kind.items())))
    for p in problems:
        print("PROBLEM:", p)
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
