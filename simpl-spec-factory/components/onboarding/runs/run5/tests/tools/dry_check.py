"""Read a behave --dry-run JSON report and fail on undefined steps.

behave 1.3.3 marks a feature that mixes Scenario Outlines and Scenarios as "failed" in a dry run even
when every step matches, so the feature status is not used here. Ambiguous steps make behave stop
before it writes the report; the caller checks behave's exit code for that.
"""
import json
import sys
from collections import Counter

report = json.load(open(sys.argv[1]))
INCLUDE_UI = "--ui" in sys.argv[2:]
undefined = []
scenarios = 0
steps = 0
for feature in report:
    for element in feature.get("elements", []):
        if element.get("type") == "background":
            continue
        # scenarios left out by --tags show up as "skipped"
        if element.get("status") == "skipped" or ("ui" in element.get("tags", []) and not INCLUDE_UI):
            continue
        scenarios += 1
        for step in element.get("steps", []):
            steps += 1
            if step.get("result", {}).get("status") == "undefined" or "match" not in step:
                undefined.append(f"{element.get('location')}: {step.get('keyword', '')}{step['name']}")

print(f"dry run: {len(report)} features, {scenarios} scenarios, {steps} steps, {len(undefined)} undefined")
for line in sorted(Counter(undefined)):
    print("  undefined:", line)
sys.exit(1 if undefined else 0)
