"""Scan the features: scenarios and tags (including tags on Examples blocks). Used by gen_coverage.py."""
import glob
import json
import os
import re
from behave.parser import parse_file

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.join(HERE, "..")
INPUT = os.path.join(ROOT, "..", "input")


def scan():
    items = []  # dict: feature, name, tags(set), rows
    for f in sorted(glob.glob(os.path.join(ROOT, "features", "*.feature"))):
        feat = parse_file(f)
        fname = os.path.basename(f)
        for sc in feat.scenarios:
            base = {"@" + str(t) for t in list(sc.tags) + list(feat.tags)}
            if sc.type == "scenario_outline":
                allrows = 0
                for ex in sc.examples:
                    t = base | {"@" + str(t) for t in ex.tags}
                    rows = max(len(ex.table.rows), 0) if ex.table else 0
                    allrows += rows
                    items.append({"feature": fname, "name": sc.name, "tags": t, "rows": rows, "outline": True})
            else:
                items.append({"feature": fname, "name": sc.name, "tags": base, "rows": 1, "outline": False})
    return items


def load_ids():
    return json.load(open(os.path.join(INPUT, "ids.json")))


def load_decisions():
    return json.load(open(os.path.join(INPUT, "decisions", "decisions.json")))


def load_rules():
    return json.load(open(os.path.join(INPUT, "rules.json")))


if __name__ == "__main__":
    its = scan()
    ids = load_ids()
    tagged = set()
    for i in its:
        tagged |= i["tags"]
    acs = [(s["key"], a) for s in ids["stories"] for a in s["acs"]]
    live = [a["id"] for _, a in acs if not a["struck"]]
    missing = [a for a in live if "@AC_" + a.replace("/", "_") not in tagged]
    print(len(live), "live ACs;", len(missing), "without a scenario")
    print(missing)
    dec = load_decisions()
    dids = [d["id"] for d in dec]
    print("decisions without tag:", [d for d in dids if "@" + d not in tagged])
    rules = load_rules()
    print("rules:", len(rules), "tagged rule ids:", sorted(t for t in tagged if re.match(r"@[A-Z]+-", t))[:80])
