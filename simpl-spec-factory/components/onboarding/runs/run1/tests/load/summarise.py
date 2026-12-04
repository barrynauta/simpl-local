"""Merges the Locust CSV statistics of both load phases into reports/load.json:
p50, p95, p99 and error rate per operation, compared with the Q1 targets.

Usage: python load/summarise.py <reports dir> <phase csv prefix>...
"""
import csv
import datetime as dt
import json
import os
import sys

# Q1: 95th percentile per operation (ms); error rate below 0.1 percent for all.
TARGET_P95_MS = {
    "getOnboardingRequest": 300,
    "search": 300,
    "addComment": 500,
    "uploadDocument": 500,
    "submit": 500,
    "deleteOnboardingRequest": 500,
    "createOnboardingRequest": 1500,
    "approve": 1500,
    "fetchEidasAttributes": 1500,
    "uploadDocument10MiB": 3000,
}
MAX_ERROR_RATE = 0.001


def _num(value):
    try:
        return float(value)
    except (TypeError, ValueError):
        return None


def read_phase(prefix):
    path = f"{prefix}_stats.csv"
    if not os.path.exists(path):
        return {}, None
    ops, total = {}, None
    with open(path, newline="") as handle:
        for row in csv.DictReader(handle):
            name = row.get("Name")
            count = int(_num(row.get("Request Count")) or 0)
            failures = int(_num(row.get("Failure Count")) or 0)
            entry = {
                "count": count,
                "failures": failures,
                "error_rate": (failures / count) if count else None,
                "p50_ms": _num(row.get("50%")),
                "p95_ms": _num(row.get("95%")),
                "p99_ms": _num(row.get("99%")),
                "requests_per_second": _num(row.get("Requests/s")),
            }
            if name == "Aggregated":
                total = entry
            else:
                ops[name] = entry
    return ops, total


def main(reports_dir, prefixes):
    operations, phases = {}, {}
    for prefix in prefixes:
        ops, total = read_phase(prefix)
        phases[os.path.basename(prefix)] = total
        for name, entry in ops.items():
            target = TARGET_P95_MS.get(name)
            entry["target_p95_ms"] = target
            entry["meets_q1"] = (
                target is not None and entry["p95_ms"] is not None and entry["p95_ms"] <= target
                and entry["error_rate"] is not None and entry["error_rate"] < MAX_ERROR_RATE)
            operations[name] = entry
    missing = sorted(set(TARGET_P95_MS) - set(operations))
    mix = phases.get("load-mix") or {}
    report = {
        "generated": dt.datetime.now(dt.timezone.utc).isoformat(),
        "targets": {"Q1_p95_ms": TARGET_P95_MS, "Q1_max_error_rate": MAX_ERROR_RATE,
                    "Q2_requests_per_second": 20, "Q2_duration": "10 minutes"},
        "phases": phases,
        "q2_throughput_met": bool(mix) and (mix.get("requests_per_second") or 0) >= 19.0
        and (mix.get("error_rate") or 0) < MAX_ERROR_RATE,
        "operations": operations,
        "operations_without_samples": missing,
    }
    os.makedirs(reports_dir, exist_ok=True)
    with open(os.path.join(reports_dir, "load.json"), "w") as handle:
        json.dump(report, handle, indent=2)
    print(f"wrote {os.path.join(reports_dir, 'load.json')} with {len(operations)} operations")


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2:])
