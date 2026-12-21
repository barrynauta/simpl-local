"""Run the locust test headless; duration from LOAD_DURATION (default 10m, decision Q2)."""
import os
import subprocess
import sys

here = os.path.dirname(os.path.abspath(__file__))
users = os.environ.get("LOAD_USERS") or "50"
command = [sys.executable, "-m", "locust", "-f", os.path.join(here, "locustfile.py"), "--headless",
           "-u", users, "-r", "10", "-t", os.environ.get("LOAD_DURATION") or "10m", "--only-summary"]
subprocess.run(command, check=False)
sys.exit(0 if os.path.exists(os.path.join(here, "..", "reports", "load.json")) else 1)
