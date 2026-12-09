"""Turn the Locust CSV (reports/load_stats.csv) into reports/load.json: p50, p95, p99 and the error rate per operation."""
import csv
import json
import sys

# Q101 targets in milliseconds (p95)
TARGETS = {
    "offboardParticipant": 3000,
    "confirmForcedOffboardingRequest": 3000,
    "getOffboarding": 300,
    "listForcedOffboardingRequests": 300,
    "createForcedOffboardingRequest": 500,
    "cancelForcedOffboardingRequest": 500,
}


def main(stats_csv, out):
    ops = {}
    with open(stats_csv, newline="") as f:
        for row in csv.DictReader(f):
            name = row["Name"]
            if name == "Aggregated":
                continue
            n, bad = int(row["Request Count"]), int(row["Failure Count"])
            ops[name] = {
                "requests": n,
                "p50_ms": float(row["50%"]),
                "p95_ms": float(row["95%"]),
                "p99_ms": float(row["99%"]),
                "error_rate": round(bad / n, 4) if n else None,
                "q101_p95_target_ms": TARGETS.get(name),
                "q101_met": (float(row["95%"]) <= TARGETS[name]) if name in TARGETS and n else None,
            }
    total = sum(o["requests"] for o in ops.values())
    json.dump({"decision": "Q101, Q102", "operations": ops, "total_requests": total}, open(out, "w"), indent=2)


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
