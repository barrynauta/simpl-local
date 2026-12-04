"""Writes the browser steps of tools/ui_scenarios.py into features/ui_SIMPL-*.feature.

For every scenario the tag line, the title and the criterion comments stay as they
are; only the step lines are replaced. Scenarios listed in MANUAL get the @manual tag
and the single step 'Given the criterion is checked by hand'. Re-running is safe."""
import glob
import os
import re
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import ui_scenarios  # noqa: E402

FEATURES = os.path.join(os.path.dirname(HERE), "features")
OLD_DESC = re.compile(r"Gherkin only in this suite: the browser steps are added in\s*\n\s*step 60 of the pipeline; every step here skips the scenario\.", re.M)
NEW_DESC = "Browser steps (Playwright, step 60) find elements by the texts of the\n  criteria and decisions only; @manual scenarios are explained in COVERAGE.md."
STEP = re.compile(r"^\s*(Given|When|Then|And|But|\*|\|)")


def indent(block):
    out = []
    for line in block.strip("\n").splitlines():
        line = line.rstrip()
        out.append(("      " if line.lstrip().startswith("|") else "    ") + line.strip())
    return out


def rewrite(path):
    lines = open(path).read().splitlines()
    out, i, seen = [], 0, []
    text = "\n".join(lines)
    text = OLD_DESC.sub(NEW_DESC, text)
    lines = text.splitlines()
    while i < len(lines):
        line = lines[i]
        m = re.search(r"@AC_(SIMPL-\d+_AC\d+)", line)
        if m and i + 1 < len(lines) and lines[i + 1].strip().startswith("Scenario"):
            key = m.group(1)
            seen.append(key)
            tags = line
            if key in ui_scenarios.MANUAL and "@manual" not in tags:
                tags = tags.rstrip() + " @manual"
            if key not in ui_scenarios.MANUAL:
                tags = tags.replace(" @manual", "")
            out.append(tags)
            out.append(lines[i + 1])
            j = i + 2
            while j < len(lines) and lines[j].strip().startswith("#"):
                out.append(lines[j])
                j += 1
            while j < len(lines) and lines[j].strip() and STEP.match(lines[j]):
                j += 1
            if key in ui_scenarios.MANUAL:
                out.append("    Given the criterion is checked by hand")
            elif key in ui_scenarios.S:
                out.extend(indent(ui_scenarios.S[key]))
            else:
                raise SystemExit("no steps for %s in %s" % (key, path))
            i = j
            continue
        out.append(line)
        i += 1
    open(path, "w").write("\n".join(out) + "\n")
    return seen


def main():
    keys = []
    for path in sorted(glob.glob(os.path.join(FEATURES, "ui_SIMPL-*.feature"))):
        keys += rewrite(path)
    unused = sorted(set(ui_scenarios.S) | set(ui_scenarios.MANUAL) - set(keys))
    unused = [k for k in unused if k not in keys]
    print("scenarios: %d, automated: %d, manual: %d" % (
        len(keys), len([k for k in keys if k not in ui_scenarios.MANUAL]),
        len([k for k in keys if k in ui_scenarios.MANUAL])))
    if unused:
        print("steps without a scenario: %s" % unused)


if __name__ == "__main__":
    main()
