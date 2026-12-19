"""Load test for Contract Management (Q1 and Q2 of the decisions).

Profiles (LOAD_PROFILE):
  q2  (default) 20 requests per second in total, 70 percent reads and 30 percent writes. Default 10 minutes.
  q1  50 concurrent users, no think time, every operation of Q1 in equal share.

Environment variables (all optional):
  LOAD_DURATION        run time. Used by run.sh (default 10m).
  LOAD_USERS           number of users (default 50).
  LOAD_RPS             total request rate of the q2 profile (default 20).
  LOAD_SEED_CONTRACTS  usage contracts to store before the run, for the list target (default 0, Q1 asks 10000).
  LOAD_POOL            records each user prepares before the run (default 3).
  API_URL, UI_BACKEND_URL, TOKEN_URL, USER_PASSWORD, CM_API_KEY_*: as for the API suite.

The test only sends requests. It never changes a limit or a rate setting of the system.
Tokens are fetched again as soon as the cached one is older than 35 s (lifetime is 60 s).
Result: reports/load.json with p50, p95, p99, the error rate and the target check per operation.
"""
import json
import os
import random
import sys
import threading
import time

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."))

from locust import HttpUser, task, events, constant, constant_throughput  # noqa: E402  (first: it patches gevent)
import requests  # noqa: E402

from lib import config as C  # noqa: E402
from lib import client as cl  # noqa: E402
from lib import flows, stubs, vc as vcmod  # noqa: E402

PROFILE = os.environ.get("LOAD_PROFILE", "q2").lower()
USERS = int(os.environ.get("LOAD_USERS", "50"))
RPS = float(os.environ.get("LOAD_RPS", "20"))
SEED = int(os.environ.get("LOAD_SEED_CONTRACTS", "0"))
POOL = int(os.environ.get("LOAD_POOL", "3"))
REPORT = os.environ.get("LOAD_REPORT", os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "reports", "load.json"))

# Q1 targets in milliseconds, 95th percentile
TARGETS = {
    "GET usageContract": 300, "GET uiOffer": 300, "GET agreement": 300,
    "LIST usageContracts size 20": 500, "LIST uiOffers size 20": 500,
    "POST search": 500, "POST create": 500, "PUT verifications": 500, "POST offerReceipt": 500,
    "PATCH accept": 2000,
}
ERROR_RATE_LIMIT = 0.01


def hdr(caller):
    return cl.auth_headers(caller)  # fetches a fresh token when the cached one is older than 35 s


class Pool:
    """Records a user prepared outside the measured calls."""

    def __init__(self):
        self.provider = []
        self.consumer = []
        self.lock = threading.Lock()


def prepare_provider():
    r = flows.new_rec("PROVIDER")
    flows.p_initiated(r)
    flows.p_created(r)
    return r


def prepare_consumer():
    r = flows.new_rec("CONSUMER")
    flows.c_received(r)
    return r


@events.test_start.add_listener
def on_test_start(environment, **kw):
    for s in C.STUB_PREFIXES:
        try:
            stubs.set_mode(s, "OK")
        except Exception:
            pass
    if SEED > 0:
        print("seeding %d usage contracts" % SEED, flush=True)
        todo = list(range(SEED))
        lock = threading.Lock()
        failed = []

        def worker():
            while True:
                with lock:
                    if not todo:
                        return
                    todo.pop()
                try:
                    r = flows.new_rec("PROVIDER")
                    flows.p_initiated(r)
                    flows.p_created(r)
                except Exception as e:  # keep going, report at the end
                    failed.append(str(e)[:100])

        ts = [threading.Thread(target=worker) for _ in range(8)]
        [t.start() for t in ts]
        [t.join() for t in ts]
        print("seeding done, %d failures" % len(failed), flush=True)


class ContractUser(HttpUser):
    host = C.API_URL
    wait_time = constant(0) if PROFILE == "q1" else constant_throughput(RPS / max(USERS, 1))

    def on_start(self):
        self.pool = Pool()
        self.ui = C.UI_BACKEND_URL
        for _ in range(POOL):
            self.pool.provider.append(prepare_provider())
            self.pool.consumer.append(prepare_consumer())
        self.agr_rec = self.pool.provider[0]

    def pick_provider(self):
        return random.choice(self.pool.provider)

    # ---- reads (70 percent in q2)
    @task(20)
    def get_usage_contract(self):
        r = self.pick_provider()
        self.client.get("/usageContracts/" + r["neg"], headers=hdr("reader"), name="GET usageContract")

    @task(15)
    def get_ui_offer(self):
        r = self.pick_provider()
        self.client.get(self.ui + "/contractOffers/" + r["neg"], headers=hdr("reader"), name="GET uiOffer")

    @task(10)
    def get_agreement(self):
        r = self.agr_rec
        self.client.get("/agreements/" + r["agr"], headers=hdr("connector"), name="GET agreement")

    @task(15)
    def list_usage_contracts(self):
        self.client.get("/usageContracts", params={"size": 20}, headers=hdr("reader"),
                        name="LIST usageContracts size 20")

    @task(10)
    def list_ui_offers(self):
        self.client.get(self.ui + "/contractOffers", params={"size": 20}, headers=hdr("reader"),
                        name="LIST uiOffers size 20")

    # ---- writes (30 percent in q2)
    @task(6)
    def search(self):
        r = flows.new_rec("PROVIDER")
        self.client.post("/agreements/%s/search" % r["neg"], json={"consumerId": r["cons"], "assetId": r["asset"]},
                         headers=hdr("connector"), name="POST search")

    @task(8)
    def create(self):
        r = flows.new_rec("PROVIDER")
        s = requests.post(C.API_URL + "/agreements/%s/search" % r["neg"],
                          json={"consumerId": r["cons"], "assetId": r["asset"]}, headers=hdr("connector"), timeout=30)
        if s.status_code != 200:
            return
        path = "/credentials/agreements/%s/definitions/%s/create" % (r["agr"], r["defn"])
        self.client.post(path, json=flows.create_body(r), headers=hdr("connector"), name="POST create")

    @task(4)
    def verifications(self):
        r = flows.new_rec("PROVIDER")
        try:
            flows.p_initiated(r)
            flows.p_created(r)
            body = vcmod.consumer_vc(r)
        except Exception:
            return
        self.client.put("/verifications/" + r["neg"], json=body, headers=hdr("connector"), name="PUT verifications")

    @task(6)
    def offer_receipt(self):
        r = flows.new_rec("CONSUMER")
        self.client.post("/contractOffers/" + r["neg"], json=flows.offer_body(r), headers=hdr("connector"),
                         name="POST offerReceipt")

    @task(6)
    def accept(self):
        with self.pool.lock:
            r = self.pool.consumer.pop() if self.pool.consumer else None
        if r is None:
            try:
                r = prepare_consumer()
            except Exception:
                return
        self.client.patch(self.ui + "/contractOffers/%s/ACCEPTED" % r["neg"], headers=hdr("writer"),
                          name="PATCH accept")


def pct(stats, p):
    try:
        return stats.get_response_time_percentile(p)
    except Exception:
        return None


@events.quitting.add_listener
def write_report(environment, **kw):
    ops = {}
    total_req = total_fail = 0
    for name, st in environment.stats.entries.items():
        op = name[0]
        if op == "Aggregated":
            continue
        n = st.num_requests
        rate = (st.num_failures / n) if n else None
        p95 = pct(st, 0.95)
        target = TARGETS.get(op)
        ops[op] = {
            "requests": n, "failures": st.num_failures, "errorRate": rate,
            "p50Ms": pct(st, 0.50), "p95Ms": p95, "p99Ms": pct(st, 0.99),
            "p95TargetMs": target,
            "p95TargetMet": (p95 is not None and target is not None and p95 < target),
        }
        total_req += n
        total_fail += st.num_failures
    agg = environment.stats.total
    out = {
        "profile": PROFILE, "users": USERS, "targetRps": RPS if PROFILE == "q2" else None,
        "seededContracts": SEED,
        "durationSeconds": (agg.last_request_timestamp or 0) - (agg.start_time or 0) if agg.start_time else None,
        "requestsPerSecond": agg.total_rps if hasattr(agg, "total_rps") else None,
        "overall": {"requests": total_req, "failures": total_fail,
                    "errorRate": (total_fail / total_req) if total_req else None,
                    "errorRateBelowOnePercent": bool(total_req) and (total_fail / total_req) < ERROR_RATE_LIMIT},
        "operations": ops,
    }
    os.makedirs(os.path.dirname(REPORT), exist_ok=True)
    with open(REPORT, "w") as f:
        json.dump(out, f, indent=2)
    for s in C.STUB_PREFIXES:
        try:
            stubs.set_mode(s, "OK")
        except Exception:
            pass
