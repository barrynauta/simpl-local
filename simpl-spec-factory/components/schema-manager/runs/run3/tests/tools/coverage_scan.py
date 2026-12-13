#!/usr/bin/env python3
"""Scan feature files and report which AC and decision tags each scenario carries.

Usage: python3 tools/coverage_scan.py [features_dir]
Prints JSON: {"acs": {id: [scenario refs]}, "decisions": {...}, "rules": {...},
"scenarios": n, "per_feature": {...}, "tag_kinds": {...}}
"""
import json
import re
import sys
from collections import defaultdict
from pathlib import Path

HERE = Path(__file__).resolve().parent.parent
FEATURES = HERE / "features"

TAG_RE = re.compile(r"@[\w\-./:]+")
HARNESS_TAGS = ("negative", "ui", "wip", "serial", "slow", "store_down", "needs_internal_vocabulary")


def scan(features=FEATURES):
    acs, decs, rules = defaultdict(list), defaultdict(list), defaultdict(list)
    per_feature, kinds = {}, defaultdict(int)
    total = 0
    for f in sorted(Path(features).glob("*.feature")):
        feat_tags, pending, cur, cur_tags = [], [], None, []
        blocks = []          # one [tags, rows] per Examples section (tags may sit on it)
        count = 0
        in_examples = header = False
        lines = f.read_text().splitlines()

        def flush():
            nonlocal count, total
            if cur is None:
                return
            ref = f"{f.stem}:{cur}"
            for btags, n in (blocks or [[[], 1]]):
                count += n
                total += n
                tags = set(feat_tags) | set(cur_tags) | set(btags)
                for t in tags:
                    name = t[1:]
                    if name.startswith("AC_"):
                        m = re.match(r"AC_(SIMPL-\d+)_(AC\d+)", name)
                        if m:
                            acs[f"{m.group(1)}/{m.group(2)}"].append(ref)
                    elif re.fullmatch(r"D\d+", name):
                        decs[name].append(ref)
                    elif name in HARNESS_TAGS:
                        kinds[name] += n
                    else:
                        rules[name].append(ref)
                if any(t.startswith("@AC_") for t in tags):
                    kinds["AC"] += n
                if any(re.fullmatch(r"@D\d+", t) for t in tags):
                    kinds["decision"] += n

        for ln in lines:
            s = ln.strip()
            if s.startswith("#"):
                continue
            if s.startswith("@"):
                pending.extend(TAG_RE.findall(s))
            elif s.startswith("Feature:"):
                feat_tags, pending = pending, []
            elif s.startswith(("Scenario:", "Scenario Outline:")):
                flush()
                cur = s.split(":", 1)[1].strip()
                cur_tags, pending = pending, []
                blocks, in_examples = [], False
            elif s.startswith("Examples"):
                in_examples, header = True, True
                blocks.append([pending, 0])
                pending = []
            elif in_examples and s.startswith("|"):
                if header:
                    header = False
                else:
                    blocks[-1][1] += 1
        flush()
        per_feature[f.stem] = count
    return dict(acs=acs, decisions=decs, rules=rules, per_feature=per_feature,
                kinds=dict(kinds), scenarios=total)


if __name__ == "__main__":
    print(json.dumps(scan(sys.argv[1] if len(sys.argv) > 1 else FEATURES), indent=1))
