"""Seeds the store, runs Locust headless and writes reports/load.json (targets of Q1 and Q2)."""
import concurrent.futures
import json
import os
import subprocess
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
sys.path.insert(0, os.path.join(ROOT, "lib"))

import flows  # noqa: E402

SEED = int(os.environ.get("LOAD_SEED", "10000"))
SEED_OFFERS = min(SEED, int(os.environ.get("LOAD_SEED_OFFERS", str(SEED // 2))))
USERS = int(os.environ.get("LOAD_USERS", "50"))
DURATION = os.environ.get("LOAD_DURATION", "10m")


def seed_one(_):
    try:
        return flows.search(flows.Contract("PROVIDER")).status_code == 200
    except Exception:  # noqa: BLE001
        return False


def seed_offer(_):
    """A Consumer-side offer, rejected at once so that the timeout scheduler has nothing to do with it."""
    try:
        k = flows.Contract("CONSUMER")
        return flows.receive_offer(k).status_code == 200 and flows.decide(k, "REJECTED").status_code == 200
    except Exception:  # noqa: BLE001
        return False


def main():
    # Q1 measures list operations over 10,000 stored usage contracts; an existence check stores one.
    with concurrent.futures.ThreadPoolExecutor(max_workers=16) as pool:
        offers = sum(pool.map(seed_offer, range(SEED_OFFERS)))
        stored = offers + sum(pool.map(seed_one, range(SEED - SEED_OFFERS)))
    print(f"seeded {stored} of {SEED} usage contracts, {offers} of them with an offer on the UI backend")
    env = dict(os.environ, LOAD_SEEDED=str(stored), LOAD_SEEDED_OFFERS=str(offers), PYTHONDONTWRITEBYTECODE="1")
    subprocess.run([sys.executable, "-m", "locust", "-f", os.path.join(HERE, "locustfile.py"), "--headless",
                    "-u", str(USERS), "-r", "10", "-t", DURATION, "--only-summary",
                    "--host", os.environ.get("API_URL", "http://localhost:8590/contract/v1")],
                   env=env, cwd=ROOT, check=False)
    with open(os.path.join(ROOT, "reports", "load.json")) as f:
        json.load(f)


if __name__ == "__main__":
    main()
