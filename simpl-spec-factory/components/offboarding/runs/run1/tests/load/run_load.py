"""Starts the Locust load test headless and checks that reports/load.json was written."""
import os
import subprocess
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
REPORT = os.path.join(ROOT, "reports", "load.json")
for stale in (REPORT, REPORT + ".setup-error"):
    if os.path.exists(stale):
        os.remove(stale)
cmd = [os.path.join(os.path.dirname(sys.executable), "locust"), "-f", os.path.join(HERE, "locustfile.py"),
       "--headless", "--users", "8", "--spawn-rate", "8", "--run-time", os.environ.get("LOAD_DURATION", "10m"),
       "--only-summary", "--exit-code-on-error", "0"]
rc = subprocess.call(cmd, cwd=ROOT)
if not os.path.exists(REPORT):
    print("load report missing", file=sys.stderr)
    sys.exit(2)
if os.path.exists(REPORT + ".setup-error"):
    print("load setup failed: " + open(REPORT + ".setup-error").read(), file=sys.stderr)
    sys.exit(2)
sys.exit(0)
