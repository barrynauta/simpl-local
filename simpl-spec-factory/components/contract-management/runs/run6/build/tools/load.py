"""Load measurement for Q1, Q2 and Q5 (shortened run, see QUALITY.md).

Seeds 10,000 usage contracts (ids 'load-*'), runs 50 concurrent clients with 70% reads and 30% writes,
prints the 95th percentile per operation, the request rate and the error rate, then removes the seed data.
Usage: python3 tools/load.py [seconds] [requests per second, 0 = unthrottled]   (stack running, from the work directory)
"""
import json
import random
import subprocess
import sys
import threading
import time
import urllib.error
import urllib.parse
import urllib.request
import uuid

ENV = dict(line.strip().split("=", 1) for line in open(".env") if "=" in line and not line.startswith("#"))
DURATION = int(sys.argv[1]) if len(sys.argv) > 1 else 60
RATE = float(sys.argv[2]) if len(sys.argv) > 2 else 20.0
CLIENTS = 50
CM = "http://localhost:8590/contract/v1"
UI = "http://localhost:8591/contract-ui/v1"


def psql(db, sql):
    subprocess.run(["docker", "compose", "exec", "-T", "postgres", "psql", "-q", "-U", db, "-d", db, "-c", sql],
                   check=True, capture_output=True)


def seed():
    psql("contract_manager", """
        INSERT INTO usage_contract (contract_negotiation_id, side, contract_agreement_id, contract_definition_id,
          asset_id, provider_id, consumer_id, resource_name, provider_name, human_readable, hash,
          establishment_status, lifecycle_status, process_status, version, created_date, last_updated_date)
        SELECT 'load-' || g, 'PROVIDER', gen_random_uuid()::text, 'def-load', 'asset-load-' || (g % 500),
          'did:web:participant.self.test', 'did:web:consumer-' || (g % 300) || '.test', 'Resource ' || g,
          'Provider One', '<p>x</p>', repeat('a', 64), 'FINALIZED', 'ACTIVE', 'NONE', 0, now(), now()
        FROM generate_series(1, 10000) g ON CONFLICT DO NOTHING""")
    psql("contract_ui", """
        INSERT INTO contract_offer (contract_negotiation_id, human_readable, hash, status, created_date,
          last_updated_date)
        SELECT 'load-' || g, '<p>x</p>', repeat('a', 64), 'ACCEPTED', now(), now()
        FROM generate_series(1, 2000) g ON CONFLICT DO NOTHING""")


def cleanup():
    psql("contract_manager", "DELETE FROM usage_contract WHERE contract_negotiation_id LIKE 'load-%'")
    psql("contract_ui", "DELETE FROM contract_offer WHERE contract_negotiation_id LIKE 'load-%'")


def token():
    data = urllib.parse.urlencode({"grant_type": "password", "client_id": "contract-manager-ui",
                                   "username": "cm-writer", "password": ENV["CM_USER_PASSWORD"]}).encode()
    with urllib.request.urlopen("http://localhost:8593/realms/simpl/protocol/openid-connect/token", data) as r:
        return json.load(r)["access_token"]


def request(method, url, headers, body=None):
    data = json.dumps(body).encode() if body is not None else None
    if data is not None:
        headers = dict(headers, **{"Content-Type": "application/json"})
    req = urllib.request.Request(url, data=data, method=method, headers=headers)
    start = time.perf_counter()
    try:
        with urllib.request.urlopen(req, timeout=10) as r:
            r.read()
            status = r.status
    except urllib.error.HTTPError as e:
        status = e.code
    except Exception:  # noqa: BLE001
        status = 0
    return status, (time.perf_counter() - start) * 1000


def main():
    seed()
    jwt = {"Authorization": "Bearer " + token()}
    conn = {"X-Api-Key": ENV["CM_API_KEY_CONNECTOR"]}
    ops = [
        ("GET /usageContracts/{id}", 25, lambda: request("GET", f"{CM}/usageContracts/load-{random.randint(1, 10000)}", jwt)),
        ("GET /usageContracts size 20", 20, lambda: request("GET", f"{CM}/usageContracts?size=20&page={random.randint(0, 400)}", jwt)),
        ("GET /contractOffers/{id}", 15, lambda: request("GET", f"{UI}/contractOffers/load-{random.randint(1, 2000)}", jwt)),
        ("GET /contractOffers size 20", 10, lambda: request("GET", f"{UI}/contractOffers?size=20", jwt)),
        ("POST /agreements/{id}/search", 30, lambda: request("POST", f"{CM}/agreements/loadw-{uuid.uuid4()}/search", conn,
                                                             {"consumerId": f"did:web:consumer-{random.randint(0, 299)}.test",
                                                              "assetId": f"asset-load-{random.randint(0, 499)}"})),
    ]
    weights = [o[1] for o in ops]
    results = {o[0]: [] for o in ops}
    errors = [0]
    failed = {o[0]: {} for o in ops}
    stop = time.time() + DURATION
    lock = threading.Lock()

    def worker():
        while time.time() < stop:
            began = time.time()
            name, _, call = random.choices(ops, weights)[0]
            status, ms = call()
            if RATE > 0:
                time.sleep(max(0.0, CLIENTS / RATE - (time.time() - began)))
            with lock:
                results[name].append(ms)
                if status == 0 or status >= 500:
                    errors[0] += 1
                    failed[name][status] = failed[name].get(status, 0) + 1

    threads = [threading.Thread(target=worker) for _ in range(CLIENTS)]
    for t in threads:
        t.start()
    for t in threads:
        t.join()
    total = sum(len(v) for v in results.values())
    print(f"duration {DURATION} s, clients {CLIENTS}, requests {total}, rate {total / DURATION:.1f}/s, "
          f"errors {errors[0]} ({100.0 * errors[0] / max(total, 1):.2f}%)")
    for name, values in results.items():
        values.sort()
        p95 = values[int(len(values) * 0.95) - 1] if values else 0
        print(f"  {name:32s} n={len(values):6d} p50={values[len(values) // 2]:7.1f} ms p95={p95:7.1f} ms errors={failed[name]}")
    psql("contract_manager", "DELETE FROM usage_contract WHERE contract_negotiation_id LIKE 'loadw-%'")
    cleanup()


if __name__ == "__main__":
    try:
        main()
    finally:
        cleanup()
