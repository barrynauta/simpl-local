"""Maps every live acceptance criterion and every decision to the scenarios that carry its tag.
Usage: python3 tools/coverage_map.py <ids.json> <live-ac-list.json> -> JSON on stdout."""
import json
import os
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from check_tags import FEATURES, scenarios  # noqa: E402


def main():
    index = {}
    for root, _d, files in os.walk(FEATURES):
        for f in sorted(files):
            if f.endswith(".feature"):
                for sc in scenarios(os.path.join(root, f)):
                    tags = set(sc["tags"])
                    for ex in sc["examples"]:
                        tags |= set(ex)
                    name = sc["name"].split(":", 1)[1].strip()
                    for t in tags:
                        index.setdefault(t.lstrip("@"), []).append(f"{sc['file']}: {name}")
    json.dump(index, sys.stdout, indent=1)


if __name__ == "__main__":
    main()
