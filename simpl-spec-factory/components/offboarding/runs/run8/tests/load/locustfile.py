"""Load test for Q101, Q102 and Q105: about 5 requests per second and 1 off-boarding per second for 10 minutes.

One task per operation the targets name. Writes p50, p95, p99 and the error rate per operation to
reports/load.json. Run load/setup.py first (run.sh load does both).
"""
import json
import os
import random
import sys
import time

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

from locust import HttpUser, constant_throughput, events, task  # noqa: E402

import setup as load_setup  # noqa: E402
from lib import api, config  # noqa: E402

with open(load_setup.STATE) as f:
    SEEDED = json.load(f)["seeded"]

REASON = "Load test: participant asked to leave the data space."
TARGET_P95_MS = {"offboardParticipant": 3000, "confirmForcedOffboardingRequest": 3000,
                 "getOffboarding": 300, "listForcedOffboardingRequests": 300,
                 "createForcedOffboardingRequest": 500, "cancelForcedOffboardingRequest": 500}
_tokens = {}


def headers(user):
    value, at = _tokens.get(user, (None, 0))
    if time.time() - at > 45:
        value = api.fetch_token(user)
        _tokens[user] = (value, time.time())
    return {"Authorization": "Bearer " + value}


class Base(HttpUser):
    abstract = True
    host = config.API

    def send(self, method, path, operation, expect, user="operator1", **kw):
        with self.client.request(method, self.host + path, name=operation, headers=headers(user),
                                 catch_response=True, timeout=70, **kw) as r:
            if r.status_code != expect:
                r.failure("%s: %s %s" % (operation, r.status_code, r.text[:200]))
                return None
            r.success()
            return r.json()


class Offboard(Base):
    fixed_count = 2
    wait_time = constant_throughput(0.35)

    @task
    def offboard(self):
        pid = load_setup.participant_id()
        body = self.send("POST", "/participants/%s/offboardings" % pid, "offboardParticipant", 201,
                         json={"reason": REASON})
        if body:
            SEEDED.append((pid, body["id"]))


class Forced(Base):
    fixed_count = 1
    wait_time = constant_throughput(0.15)

    @task
    def forced(self):
        pid = load_setup.participant_id(silent=True)
        path = "/participants/%s/forcedOffboardingRequests" % pid
        # the setup attempt is an attempt like any other (A37)
        if not self.send("POST", "/participants/%s/offboardings" % pid, "offboardParticipant", 201,
                         json={"reason": REASON}):
            return
        request = self.send("POST", path, "createForcedOffboardingRequest", 201, json={"reason": REASON})
        if not request:
            return
        if random.random() < 0.5:
            self.send("POST", "%s/%s/confirmation" % (path, request["id"]), "confirmForcedOffboardingRequest",
                      201, user="operator2")
        else:
            self.send("POST", "%s/%s/cancellation" % (path, request["id"]), "cancelForcedOffboardingRequest", 200)


class Read(Base):
    fixed_count = 4
    wait_time = constant_throughput(1.0)

    @task(3)
    def get_attempt(self):
        pid, attempt = random.choice(SEEDED)
        self.send("GET", "/participants/%s/offboardings/%s" % (pid, attempt), "getOffboarding", 200)

    @task(1)
    def list_forced(self):
        pid, _ = random.choice(SEEDED)
        self.send("GET", "/participants/%s/forcedOffboardingRequests" % pid, "listForcedOffboardingRequests", 200)


@events.quitting.add_listener
def report(environment, **_):
    out = {"seededAttempts": len(SEEDED), "operations": {}}
    for (name, _method), s in environment.stats.entries.items():
        out["operations"][name] = {
            "requests": s.num_requests, "failures": s.num_failures,
            "p50_ms": s.get_response_time_percentile(0.50), "p95_ms": s.get_response_time_percentile(0.95),
            "p99_ms": s.get_response_time_percentile(0.99),
            "error_rate": (s.num_failures / s.num_requests) if s.num_requests else None,
            "target_p95_ms": TARGET_P95_MS.get(name), "target_error_rate": 0.001}
    total = environment.stats.total
    out["requests_per_second"] = total.total_rps
    out["error_rate"] = total.fail_ratio
    path = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "reports", "load.json")
    with open(path, "w") as f:
        json.dump(out, f, indent=2)
