"""Turns Locust's CSV statistics (and the 10 MiB upload sample) into reports/load.json:
p50, p95, p99 and error rate per operation, with the Q1 target and Q2 throughput check."""
import csv
import json
import os
import sys

REPORTS = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "reports")
TARGETS = {"read": 300, "write": 500, "dependency": 1500, "upload_10MiB": 3000}  # Q1, p95 in ms
MAX_ERROR_RATE = 0.001  # Q1: below 0.1 percent


def main(duration_s, target_rps):
    ops = {}
    total = {}
    with open(os.path.join(REPORTS, "load_stats.csv")) as fh:
        for row in csv.DictReader(fh):
            count = int(row["Request Count"])
            fails = int(row["Failure Count"])
            entry = {
                "count": count, "failures": fails,
                "error_rate": round(fails / count, 5) if count else None,
                "p50": float(row["50%"] or 0), "p95": float(row["95%"] or 0), "p99": float(row["99%"] or 0),
                "rps": float(row["Requests/s"] or 0),
            }
            if row["Name"] == "Aggregated":
                total = entry
                continue
            kind = row["Name"].split(":")[0]
            entry["target_p95_ms"] = TARGETS.get(kind)
            entry["pass"] = (entry["target_p95_ms"] is None or entry["p95"] <= entry["target_p95_ms"]) and \
                (entry["error_rate"] or 0) < MAX_ERROR_RATE
            ops[row["Name"]] = entry
    up = os.path.join(REPORTS, "load-upload10.json")
    if os.path.exists(up):
        u = json.load(open(up))["upload_10MiB"]
        u["error_rate"] = round(u["failures"] / u["count"], 5) if u["count"] else None
        u["target_p95_ms"] = TARGETS["upload_10MiB"]
        u["pass"] = u["p95"] <= u["target_p95_ms"] and u["failures"] == 0
        ops["upload: PATCH /v1/onboardingRequests/{id}/documents (10 MiB, sequential)"] = u
    reads = sum(o["count"] for n, o in ops.items() if n.startswith("read:"))
    allreq = sum(o["count"] for n, o in ops.items() if not n.startswith("upload:"))
    mix = {"read_share": round(reads / allreq, 3) if allreq else None,
           "write_share": round(1 - reads / allreq, 3) if allreq else None, "target": "0.8 / 0.2"}
    out = {
        "mix": mix,
        "stub_delay_ms": int(os.environ.get("LOAD_STUB_DELAY_MS", "100")),
        "decisions": ["Q1", "Q2", "Q5", "D76", "NFR-03"],
        "duration_s": duration_s,
        "users": int(os.environ.get("LOAD_USERS", "50")),
        "seeded_requests": int(os.environ.get("LOAD_SEED_COUNT", "10000")),
        "operations": ops,
        "aggregate": total,
        "throughput": {"target_rps": target_rps, "achieved_rps": total.get("rps"),
                       "pass": bool(total.get("rps")) and total["rps"] >= 0.95 * target_rps
                       and (total.get("error_rate") or 0) < MAX_ERROR_RATE},
        "q1_pass": all(o.get("pass") for o in ops.values()),
    }
    with open(os.path.join(REPORTS, "load.json"), "w") as fh:
        json.dump(out, fh, indent=2)
    print(json.dumps({"q1_pass": out["q1_pass"], "throughput": out["throughput"]}))


if __name__ == "__main__":
    main(int(sys.argv[1]), float(sys.argv[2]))
