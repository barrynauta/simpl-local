#!/usr/bin/env python3
"""Counts HIGH and CRITICAL findings of one or more Trivy JSON reports: total and distinct (package, id)."""
import json
import sys

for path in sys.argv[1:]:
    data = json.load(open(path))
    total, distinct = 0, set()
    for result in data.get("Results", []):
        for v in result.get("Vulnerabilities") or []:
            total += 1
            distinct.add((v["PkgName"], v["InstalledVersion"], v["VulnerabilityID"], v["Severity"], v.get("FixedVersion") or ""))
        for m in result.get("Misconfigurations") or []:
            total += 1
            distinct.add((result["Target"], "", m["ID"], m["Severity"], "misconfiguration"))
        for s in result.get("Secrets") or []:
            total += 1
            distinct.add((result["Target"], "", s["RuleID"], s["Severity"], "secret"))
    print(f"{path}: {total} findings, {len(distinct)} distinct")
    for d in sorted(distinct):
        print("   ", " | ".join(d))
