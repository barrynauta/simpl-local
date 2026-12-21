"""Load test for Q1, Q2 and Q5. 50 users, 20 requests per second in total, 70 % reads and 30 % writes.
Writes p50, p95, p99 and the error rate per operation to reports/load.json."""
import json
import os
import random
import sys
from concurrent.futures import ThreadPoolExecutor

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "fixtures"))

import requests  # noqa: E402
from locust import HttpUser, constant_throughput, events, task  # noqa: E402

import world  # noqa: E402
from world import Cfg, Contract  # noqa: E402

USERS = int(os.environ.get("LOAD_USERS", "50"))
RPS = float(os.environ.get("LOAD_RPS", "20"))
SEED = int(os.environ.get("LOAD_SEED", "10000"))
CONNECTOR = {"X-Api-Key": Cfg.keys["connector"]}
provider_pool, consumer_pool, seeded_offers = [], [], []

# Q1 limits in ms, per operation name
LIMITS = {"GET /usageContracts/{id}": 300, "GET /contractOffers/{id}": 300, "GET /agreements/{id}": 300,
          "GET /usageContracts (size 20)": 500, "GET /contractOffers (size 20)": 500,
          "POST search": 500, "POST create": 500, "PUT verifications": 500, "POST offer receipt": 500,
          "PATCH accept": 2000}


def make_provider(c):
    base = Cfg.api + f"/credentials/agreements/{c.ca}/definitions/{c.cd}/create"
    return requests.post(base, json=c.create_body(), headers=CONNECTOR, timeout=30)


@events.test_start.add_listener
def seed(environment, **_):
    """Stored usage contracts for the list targets (Q5), and a few fresh ones to read."""
    def one(i):
        c = Contract("PROVIDER")
        try:
            if make_provider(c).status_code == 201:
                # end it, so that no establishment timeout fires while measuring (D41)
                requests.patch(f"{Cfg.api}/agreements/{c.ca}/definitions/{c.cd}/status",
                               json={"status": "TERMINATED"}, headers=CONNECTOR, timeout=30)
                if i < 500:
                    provider_pool.append(c)
        except requests.RequestException:
            pass

    with ThreadPoolExecutor(max_workers=10) as pool:
        list(pool.map(one, range(SEED)))
    for _ in range(50):
        c = Contract("CONSUMER")
        try:
            r = requests.post(f"{Cfg.api}/contractOffers/{c.cn}", json=c.offer_body(), headers=CONNECTOR, timeout=30)
            if r.status_code == 200:
                consumer_pool.append(c)
                seeded_offers.append(c.cn)
        except requests.RequestException:
            pass


class Participant(HttpUser):
    host = Cfg.api
    # 88 task picks make 100 requests (weights below), so scale the task rate to hit RPS in requests
    wait_time = constant_throughput(RPS / USERS * 0.88)

    def bearer(self):
        return {"Authorization": "Bearer " + world.token("writer")}  # fetched again after 25 s

    def call(self, method, url, name, ok, **kw):
        with self.client.request(method, url, name=name, catch_response=True, timeout=30, **kw) as r:
            if r.status_code == ok:
                r.success()
            else:
                r.failure(f"status {r.status_code}")
            return r.status_code == ok

    def consumer_offer(self):
        c = Contract("CONSUMER")
        if self.call("POST", f"{Cfg.api}/contractOffers/{c.cn}", "POST offer receipt", 200,
                     json=c.offer_body(), headers=CONNECTOR):
            consumer_pool.append(c)
            del consumer_pool[:-200]
            return c
        return None

    # ---- reads: weights sum to 70
    @task(20)
    def details(self):
        if provider_pool:
            c = random.choice(provider_pool)
            self.call("GET", f"{Cfg.api}/usageContracts/{c.cn}", "GET /usageContracts/{id}", 200, headers=self.bearer())

    @task(10)
    def ui_offer(self):
        if consumer_pool:
            c = consumer_pool[-random.randint(1, min(20, len(consumer_pool)))]
            self.call("GET", f"{Cfg.ui}/contractOffers/{c.cn}", "GET /contractOffers/{id}", 200, headers=self.bearer())

    @task(20)
    def agreement(self):
        if provider_pool:
            c = random.choice(provider_pool)
            self.call("GET", f"{Cfg.api}/agreements/{c.ca}", "GET /agreements/{id}", 200, headers=CONNECTOR)

    @task(12)
    def overview(self):
        self.call("GET", f"{Cfg.api}/usageContracts?page={random.randint(0, 5)}&size=20",
                  "GET /usageContracts (size 20)", 200, headers=self.bearer())

    @task(8)
    def offers(self):
        self.call("GET", f"{Cfg.ui}/contractOffers?page=0&size=20", "GET /contractOffers (size 20)", 200,
                  headers=self.bearer())

    # ---- writes: each journey's weight times its requests sums to about 30
    @task(6)
    def search(self):
        c = Contract("PROVIDER")
        self.call("POST", f"{Cfg.api}/agreements/{c.cn}/search", "POST search", 200, json=c.search_body(),
                  headers=CONNECTOR)

    @task(4)
    def create_and_verify(self):
        c = Contract("PROVIDER")
        url = f"{Cfg.api}/credentials/agreements/{c.ca}/definitions/{c.cd}/create"
        if self.call("POST", url, "POST create", 201, json=c.create_body(), headers=CONNECTOR):
            self.call("PUT", f"{Cfg.api}/verifications/{c.cn}", "PUT verifications", 200, json=c.credential(),
                      headers=CONNECTOR)

    @task(8)
    def offer_and_accept(self):
        c = self.consumer_offer()
        if c:
            self.call("PATCH", f"{Cfg.api}/contractOffers/{c.cn}/accept", "PATCH accept", 200,
                      headers={"X-Api-Key": Cfg.keys["ui-backend"]})


@events.quitting.add_listener
def report(environment, **_):
    operations = {}
    for (name, method), s in environment.stats.entries.items():
        p95 = s.get_response_time_percentile(0.95)
        operations[name] = {
            "method": method, "requests": s.num_requests, "failures": s.num_failures,
            "error_rate": s.num_failures / s.num_requests if s.num_requests else 0.0,
            "p50": s.get_response_time_percentile(0.5), "p95": p95, "p99": s.get_response_time_percentile(0.99),
            "p95_limit_ms": LIMITS.get(name), "p95_ok": None if name not in LIMITS else p95 < LIMITS[name]}
    total = environment.stats.total
    out = {"users": USERS, "target_rps": RPS, "seeded": SEED, "seeded_offers": len(seeded_offers), "achieved_rps": total.total_rps,
           "error_rate": total.fail_ratio, "error_rate_limit": 0.01, "operations": operations,
           "not_exercised": [n for n in LIMITS if n not in operations]}
    path = os.path.join(HERE, "..", "reports", "load.json")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        json.dump(out, f, indent=2)
