"""Summarise a behave JSON report: counts, and per failing scenario the failing step and its first error line.

Usage: python tools/ui_summary.py reports/ui.json
"""
import json
import sys

report = json.load(open(sys.argv[1]))
counts = {}
failures = []
for feature in report:
    for el in feature.get("elements", []):
        if el.get("type") == "background":
            continue
        st = el.get("status", "skipped")
        counts[st] = counts.get(st, 0) + 1
        if st in ("failed", "error"):
            step = next((s for s in el.get("steps", []) if s.get("result", {}).get("status") in ("failed", "error")), {})
            err = step.get("result", {}).get("error_message") or ""
            if isinstance(err, list):
                err = " ".join(err)
            first = next((ln.strip() for ln in err.splitlines() if ln.strip()), "")
            failures.append((el.get("location"), el.get("name"), step.get("name", ""), first[:200]))
print("scenarios:", ", ".join(f"{k} {v}" for k, v in sorted(counts.items())))
for loc, name, step, err in failures:
    print(f"- {loc} {name}\n    step: {step}\n    error: {err}")
