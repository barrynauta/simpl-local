"""Merges the behave JSON of several passes: each scenario keeps the pass that ran it."""
import json
import sys
from collections import Counter

target, sources = sys.argv[1], sys.argv[2:]
features = {}
ran = ("passed", "failed", "error", "hook_error", "undefined")
for source in sources:
    for feature in json.load(open(source)):
        kept = features.setdefault(feature["location"], dict(feature, elements={}))
        for element in feature.get("elements", []):
            if element["type"] == "background":
                continue
            old = kept["elements"].get(element["location"])
            if old is None or element.get("status") in ran:
                kept["elements"][element["location"]] = element
out = []
count = Counter()
for feature in features.values():
    elements = list(feature["elements"].values())
    states = [e.get("status") for e in elements]
    feature["status"] = "failed" if any(s in ran[1:] for s in states) else \
        ("passed" if "passed" in states else "skipped")
    count.update(states)
    out.append(dict(feature, elements=elements))
json.dump(out, open(target, "w"), indent=1)
print(f"{target}: {dict(count)}")
