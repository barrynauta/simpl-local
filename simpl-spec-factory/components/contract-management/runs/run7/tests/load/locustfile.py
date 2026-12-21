"""Load test for Q1, Q2 and Q5: 50 users, 20 requests per second, 70 % reads and 30 % writes."""
import json
import os
import random
import sys
import time
from concurrent.futures import ThreadPoolExecutor

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "lib"))

from locust import HttpUser, constant_throughput, events, task  # noqa: E402  (first: it patches ssl)
import factory as f  # noqa: E402

SEED = int(os.environ.get("LOAD_SEED") or 10000)
USERS = int(os.environ.get("LOAD_USERS") or 50)
RATE = float(os.environ.get("LOAD_RATE") or 20)
TARGETS_MS = {"GET /usageContracts/{id}": 300, "GET /contractOffers/{id}": 300, "GET /agreements/{id}": 300,
              "GET /usageContracts": 500, "GET /contractOffers": 500, "POST search": 500, "POST create": 500,
              "PUT verifications": 500, "POST offer receipt": 500, "PATCH accept": 2000}
readable = {"agreements": [], "consumer": []}
acceptable = []
seeded = {"ok": 0}
NOTES = ["The offer list of the Contract UI backend is measured over the few offers of this run, not 10,000: "
         "offers posted straight to it would never leave CREATED and the scheduler would retry them for ever.",
         "Seeded records are INITIATED and the establishment timeout (30 s in tests, D41) terminates them during "
         "the run. They stay stored, but the scheduler's work adds load in the first minutes."]


@events.test_start.add_listener
def seed(environment, **_):
    """Store the usage contracts of the design load, and a few that can be read in detail."""
    def one(_i):
        try:
            return f.search(f.Record()).status_code == 200
        except OSError:
            return False

    with ThreadPoolExecutor(max_workers=16) as pool:
        seeded["ok"] = sum(pool.map(one, range(SEED)))
    for _ in range(20):
        r = f.Record()
        if f.create(r).status_code == 201:
            readable["agreements"].append(r)
        c = f.Record("CONSUMER")
        if f.receive_offer(c).status_code == 200:
            readable["consumer"].append(c)
    assert readable["agreements"] and readable["consumer"], "seeding failed"
    environment.runner.stats.reset_all()


class Participant(HttpUser):
    host = f.API_URL
    wait_time = constant_throughput(RATE / USERS)

    def call(self, name, method, url, actor, expected, **kw):
        headers = f.auth_headers(actor)  # tokens are fetched again before they expire
        with self.client.request(method, url, name=name, headers=headers, catch_response=True,
                                 timeout=30, **kw) as response:
            if response.status_code != expected:
                response.failure(f"status {response.status_code}")
            else:
                response.success()
            return response

    # ------------------------------------------------ reads (weight 70)
    @task(14)
    def details(self):
        r = random.choice(readable["consumer"])
        self.call("GET /usageContracts/{id}", "GET", f"{f.API_URL}/usageContracts/{r.cn}", "writer", 200)

    @task(12)
    def offer(self):
        r = random.choice(readable["consumer"])
        self.call("GET /contractOffers/{id}", "GET", f"{f.UI_URL}/contractOffers/{r.cn}", "writer", 200)

    @task(14)
    def agreement(self):
        r = random.choice(readable["agreements"])
        self.call("GET /agreements/{id}", "GET", f"{f.API_URL}/agreements/{r.agr}", "key:connector", 200)

    @task(20)
    def overview(self):
        self.call("GET /usageContracts", "GET", f"{f.API_URL}/usageContracts?size=20", "reader", 200)

    @task(10)
    def offers(self):
        self.call("GET /contractOffers", "GET", f"{f.UI_URL}/contractOffers?size=20", "reader", 200)

    # ------------------------------------------------ writes (weight 30)
    @task(6)
    def search(self):
        r = f.Record()
        self.call("POST search", "POST", f"{f.API_URL}/agreements/{r.cn}/search", "key:connector", 200,
                  json=f.search_body(r))

    @task(6)
    def create_and_verify(self):
        r = f.Record()
        made = self.call("POST create", "POST",
                         f"{f.API_URL}/credentials/agreements/{r.agr}/definitions/{r.definition}/create",
                         "key:connector", 201, json=f.create_body(r))
        if made.status_code == 201:
            self.call("PUT verifications", "PUT", f"{f.API_URL}/verifications/{r.cn}", "key:connector", 200,
                      json=f.credential(r, "consumer"))

    @task(5)
    def receive(self):
        r = f.Record("CONSUMER")
        got = self.call("POST offer receipt", "POST", f"{f.API_URL}/contractOffers/{r.cn}", "key:connector",
                        200, json=f.offer_body(r))
        if got.status_code == 200:
            acceptable.append((r, time.time()))

    @task(5)
    def accept(self):
        while acceptable:
            r, at = acceptable.pop()
            if time.time() - at < f.OFFER_TIMEOUT / 2:
                self.call("PATCH accept", "PATCH", f"{f.UI_URL}/contractOffers/{r.cn}/ACCEPTED", "writer", 200)
                return
        self.receive()


@events.quitting.add_listener
def report(environment, **_):
    operations = {}
    for entry in environment.stats.entries.values():
        operations[entry.name] = {
            "requests": entry.num_requests,
            "p50": entry.get_response_time_percentile(0.50),
            "p95": entry.get_response_time_percentile(0.95),
            "p99": entry.get_response_time_percentile(0.99),
            "error_rate": entry.fail_ratio,
            "target_p95_ms": TARGETS_MS.get(entry.name)}
    total = environment.stats.total
    seconds = max(total.last_request_timestamp - total.start_time, 1) if total.num_requests else 1
    missed = [n for n, o in operations.items() if o["target_p95_ms"] and o["p95"] >= o["target_p95_ms"]]
    result = {"users": USERS, "seeded": seeded["ok"], "seed_target": SEED, "notes": NOTES, "requests": total.num_requests,
              "requests_per_second": total.num_requests / seconds, "error_rate": total.fail_ratio,
              "operations": operations, "missed_p95": missed,
              "not_run": [n for n in TARGETS_MS if n not in operations]}
    path = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "reports", "load.json")
    with open(path, "w") as out:
        json.dump(result, out, indent=2)
