"""Prints the failed steps of a behave JSON report (default reports/ui.json) with their error messages."""
import json
import sys

path = sys.argv[1] if len(sys.argv) > 1 else "reports/ui.json"
for feat in json.load(open(path)):
    for el in feat.get("elements", []):
        if el.get("status") in ("failed", "error"):
            for st in el.get("steps", []):
                r = st.get("result", {})
                if r.get("status") in ("failed", "error"):
                    msg = r.get("error_message")
                    msg = (msg if isinstance(msg, str) else "\n".join(msg or [])) or "(no message)"
                    print(f"* {el['location']} {el['name']}\n  step: {st['keyword']} {st['name']}\n  "
                          + msg.strip().splitlines()[-1][:600] + "\n")
