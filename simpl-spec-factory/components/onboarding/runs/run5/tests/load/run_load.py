"""Load test entry (./run.sh load). No live quality target gives a response time or throughput: Q1 to Q8
are dropped (decisions.md, 'Dropped decisions'). So there is no load task; this writes a report that says so."""
import json
import os

os.makedirs("reports", exist_ok=True)
with open(os.path.join("reports", "load.json"), "w") as fh:
    json.dump({"skipped": True, "operations": {},
               "reason": "No Q decision is live (Q1 to Q8 dropped by Barry, 8 Dec 2026, O42); NFR-03 has no target to load."},
              fh, indent=2)
print("load: no live quality target; reports/load.json written")
