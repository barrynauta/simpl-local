"""Load test for Q1 (p95 per operation) and Q2 (20 requests per second, 70 % reads, error rate below 1 %).

Every task sends exactly one request, so constant_throughput gives the request rate.
"""
import collections
import json
import os
import random
import sys
import time

from locust import HttpUser, constant_throughput, events, task

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, "lib"))

import flows  # noqa: E402
import sf  # noqa: E402

USERS = int(os.environ.get("LOAD_USERS", "50"))
RPS = float(os.environ.get("LOAD_RPS", "20"))

# p95 targets of Q1 in milliseconds
TARGETS = {
    "GET /usageContracts/{id}": 300, "GET /contractOffers/{id}": 300, "GET /agreements/{id}": 300,
    "GET /usageContracts (size 20)": 500, "GET /contractOffers (size 20)": 500,
    "POST /agreements/search (size 20)": 500,
    "POST /agreements/{id}/search": 500, "POST .../create": 500, "PUT /verifications/{id}": 500,
    "POST /contractOffers/{id}": 500, "PATCH /contractOffers/{id}/ACCEPTED": 2000,
}

# Shared between the users of this single process.
provider_records = collections.deque(maxlen=500)   # for GET details and agreements
consumer_records = collections.deque(maxlen=500)   # for GET offers
searched = collections.deque()                     # (contract, time): ready for create
created = collections.deque()                      # (contract, time): ready for verification
offered = collections.deque()                      # (contract, time): ready for accept


def fresh(queue, max_age):
    """A queued record young enough to be used before its timeout."""
    while queue:
        contract, stamp = queue.popleft()
        if time.time() - stamp < max_age:
            return contract
    return None


class Participant(HttpUser):
    wait_time = constant_throughput(RPS / USERS)

    def on_start(self):
        self.jwt, self.jwt_at = None, 0.0

    def bearer(self):
        if time.time() - self.jwt_at > 30:  # fetch a new token, a cached one can expire during the run
            self.jwt, self.jwt_at = sf.fetch_token("cm-writer"), time.time()
        return {"Authorization": "Bearer " + self.jwt}

    def send(self, method, url, name, expect=(200, 201), **kwargs):
        with self.client.request(method, url, name=name, catch_response=True, timeout=30, **kwargs) as r:
            if r.status_code in expect:
                r.success()
            else:
                r.failure(f"status {r.status_code}")
            return r.status_code in expect

    def key(self, name="connector"):
        return {"X-Api-Key": sf.KEYS[name]}

    # ---- writes (30 % in total)
    @task(6)
    def existence_check(self):
        k = flows.Contract("PROVIDER")
        if self.send("POST", f"{sf.API}/agreements/{k.cnid}/search", "POST /agreements/{id}/search",
                     headers=self.key(), json=k.search_body()):
            searched.append((k, time.time()))

    @task(6)
    def create(self):
        k = fresh(searched, 15) or flows.Contract("PROVIDER")
        if self.send("POST", sf.API + k.definition_path("create"), "POST .../create",
                     headers=self.key(), json=k.create_body()):
            created.append((k, time.time()))
            provider_records.append(k)

    @task(6)
    def verification(self):
        k = fresh(created, 15)
        if k is None:
            return self.create()
        self.send("PUT", f"{sf.API}/verifications/{k.cnid}", "PUT /verifications/{id}",
                  headers=self.key(), json=flows.consumer_vc_for(k))

    @task(6)
    def offer_receipt(self):
        k = flows.Contract("CONSUMER")
        if self.send("POST", f"{sf.API}/contractOffers/{k.cnid}", "POST /contractOffers/{id}",
                     headers=self.key(), json=k.offer_body()):
            offered.append((k, time.time()))
            consumer_records.append(k)

    @task(6)
    def accept(self):
        k = fresh(offered, 12)
        if k is None:
            return self.offer_receipt()
        self.send("PATCH", f"{sf.UI}/contractOffers/{k.cnid}/ACCEPTED", "PATCH /contractOffers/{id}/ACCEPTED",
                  headers=self.bearer())

    # ---- reads (70 % in total)
    @task(16)
    def details(self):
        if not provider_records:
            return self.existence_check()
        k = random.choice(provider_records)
        self.send("GET", f"{sf.API}/usageContracts/{k.cnid}", "GET /usageContracts/{id}", headers=self.bearer())

    @task(10)
    def agreement(self):
        if not provider_records:
            return self.create()
        k = random.choice(provider_records)
        self.send("GET", sf.API + k.agreement_path(), "GET /agreements/{id}", headers=self.key())

    @task(10)
    def offer(self):
        if not consumer_records:
            return self.offer_receipt()
        k = random.choice(consumer_records)
        self.send("GET", f"{sf.UI}/contractOffers/{k.cnid}", "GET /contractOffers/{id}", headers=self.bearer())

    @task(16)
    def overview(self):
        self.send("GET", f"{sf.API}/usageContracts?size=20&page={random.randint(0, 20)}",
                  "GET /usageContracts (size 20)", headers=self.bearer())

    @task(10)
    def offer_list(self):
        self.send("GET", f"{sf.UI}/contractOffers?size=20", "GET /contractOffers (size 20)", headers=self.bearer())

    @task(8)
    def billing(self):
        self.send("POST", f"{sf.API}/agreements/search?size=20", "POST /agreements/search (size 20)",
                  headers=self.key(), json={})


@events.quitting.add_listener
def write_report(environment, **_):
    operations = {}
    for entry in environment.stats.entries.values():
        p95 = entry.get_response_time_percentile(0.95)
        error_rate = entry.fail_ratio
        operations[entry.name] = {
            "requests": entry.num_requests,
            "p50": entry.get_response_time_percentile(0.50), "p95": p95,
            "p99": entry.get_response_time_percentile(0.99), "errorRate": error_rate,
            "targetP95": TARGETS.get(entry.name),
            "met": bool(entry.num_requests) and p95 < TARGETS.get(entry.name, 0) and error_rate < 0.01,
        }
    total = environment.stats.total
    report = {
        "users": USERS, "targetRps": RPS, "achievedRps": total.total_rps, "errorRate": total.fail_ratio,
        "seeded": int(os.environ.get("LOAD_SEEDED", "0")), "operations": operations,
        "seededOffers": int(os.environ.get("LOAD_SEEDED_OFFERS", "0")),
        # Q2: 20 requests per second sustained (5 % allowance for the ramp-up) with less than 1 % errors
        "throughput": {"targetRps": RPS, "achievedRps": total.total_rps,
                       "met": total.total_rps >= 0.95 * RPS and total.fail_ratio < 0.01},
        "missing": sorted(set(TARGETS) - set(operations)),
    }
    os.makedirs(os.path.join(ROOT, "reports"), exist_ok=True)
    with open(os.path.join(ROOT, "reports", "load.json"), "w") as f:
        json.dump(report, f, indent=2)
