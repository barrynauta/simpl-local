"""Lists the failed and skipped scenarios of reports/ui.json with the failing step and
its error, one block per scenario. Usage: python tools/ui_failures.py [report]"""
import json
import os
import sys

path = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
                                                          "reports", "ui.json")
data = json.load(open(path))
counts = {}
for feature in data:
    for el in feature.get("elements", []):
        if el.get("type") != "scenario":
            continue
        status = el.get("status")
        counts[status] = counts.get(status, 0) + 1
        if status == "passed" or "ui" not in el.get("tags", []):
            continue
        tags = " ".join("@" + t for t in el.get("tags", []) if t.startswith("AC_") or t in ("a11y",))
        print("%s  %s  %s" % (status.upper(), tags, el.get("location")))
        for step in el.get("steps", []):
            res = step.get("result") or {}
            if res.get("status") in ("failed", "undefined"):
                msg = res.get("error_message")
                if isinstance(msg, list):
                    msg = "\n".join(msg)
                print("   step: %s %s" % (step.get("keyword"), step.get("name")))
                print("   error: %s" % (msg or "")[-700:].replace("\n", "\n          "))
print(counts)
