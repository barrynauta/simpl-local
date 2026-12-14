"""Load test for Q101 and Q102.

Q102: 5 requests per second for 10 minutes, 1 off-boarding per second on distinct participants,
the rest reads of attempts and forced requests. Five users, one request per second each.
Q101: p95 per operation and an error rate below 0.1 percent (decided 409 answers and STOPPED
results are not errors).

Per 50 requests: 7 off-boardings, 2 setup off-boardings that stop on NOT_POSSIBLE (they count,
A37), 2 forced requests, 1 confirmation, 1 cancellation, 20 attempt reads, 17 list reads. So 10
of 50 requests run the checks (7 + 2 + 1), which is 1 per second at 5 requests per second.

Participants start with 10ad0000- and are new in every run. The default stub mappings answer
them with every check passing. Participants of a forced cycle get their own mappings, with an
agent that answers 404, so the contract check is NOT_POSSIBLE.
"""
import json
import os
import random
import sys
import uuid
from collections import deque

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, ROOT)

from locust import HttpUser, constant_throughput, events, task  # noqa: E402

import requests  # noqa: E402
from gevent.pool import Pool  # noqa: E402

from lib import config, tokens  # noqa: E402
from lib.world import Participant, agents_server, stubs  # noqa: E402

stubs.delay_ms = agents_server.delay_ms = 100  # Q101: stubs answer in 100 ms
TARGET_RPS = 5  # Q102
measured = {"defaultStubMs": None}

RUN = uuid.uuid4().hex[:4]
SEED = int(os.environ.get("LOAD_SEED_ATTEMPTS", "1000"))  # Q101: 1,000 attempts in the store
FORCED_HOST = os.environ.get("LOAD_FORCED_AGENT_HOST", "agent-60.example")
REASON = "Load test: the participant asked to leave the data space."

TARGETS_P95_MS = {  # Q101
    "offboardParticipant": 3000,
    "confirmForcedOffboardingRequest": 3000,
    "getOffboarding": 300,
    "listForcedOffboardingRequests": 300,
    "createForcedOffboardingRequest": 500,
    "cancelForcedOffboardingRequest": 500,
}
MAX_ERROR_RATE = 0.001

attempts = []          # (participant id, attempt id) of finished attempts
forceable = deque()    # participants whose latest attempt stopped on NOT_POSSIBLE only
pending = deque()      # (participant, request id)


def new_id():
    tail = uuid.uuid4().hex
    return f"10ad0000-{RUN}-4{tail[:3]}-8{tail[3:6]}-{tail[6:18]}"


def headers(user="operator1"):
    return {"Authorization": "Bearer " + tokens.token(user), "Accept": "application/json",
            "X-Correlation-Id": str(uuid.uuid4())}


def seed_one(_):
    pid = new_id()
    r = requests.post(f"{config.API_URL}/participants/{pid}/offboardings", json={"reason": REASON},
                      headers=headers(), timeout=75)
    if r.status_code == 201:
        attempts.append((pid, r.json()["id"]))


@events.test_start.add_listener
def prepare(environment, **_):
    """Check the default mappings answer, then fill the store before anything is measured."""
    r = requests.get(f"{config.STUBS_URL}/idp/tier1/v2/participants/{new_id()}", timeout=20)
    measured["defaultStubMs"] = round(r.elapsed.total_seconds() * 1000)
    seed_one(0)
    if not attempts:
        environment.process_exit_code = 2
        raise RuntimeError("the first off-boarding of a 10ad0000- participant did not answer 201: "
                           "are the default stub mappings in place?")
    Pool(10).map(seed_one, range(max(0, SEED - 1)))
    print(f"load setup: {len(attempts)} attempts in the store")
    environment.stats.reset_all()


class Operator(HttpUser):
    host = config.API_URL
    wait_time = constant_throughput(1)

    def send(self, method, path, operation, ok, user="operator1", **kwargs):
        """One measured request. A decided 409 is not an error (Q101)."""
        with self.client.request(method, config.API_URL + path, name=operation, headers=headers(user),
                                 catch_response=True, timeout=75, **kwargs) as r:
            if r.status_code == ok or r.status_code == 409:
                r.success()
            else:
                r.failure(f"{r.status_code} {r.text[:200]}")
            return r if r.status_code == ok else None

    @task(7)
    def offboardParticipant(self):
        pid = new_id()
        r = self.send("POST", f"/participants/{pid}/offboardings", "offboardParticipant", 201,
                      json={"reason": REASON})
        if r is not None:
            attempts.append((pid, r.json()["id"]))

    def stopped_participant(self):
        """The setup off-boarding of a forced cycle. It is measured and counts (A37)."""
        p = Participant("L", "load-" + RUN, new_id())
        p.add_agent("a", host=FORCED_HOST)
        p.agent("a").answers = [("status", 404)]
        p.apply()
        r = self.send("POST", f"/participants/{p.id}/offboardings", "offboardParticipant", 201,
                      json={"reason": REASON})
        if r is None or r.json().get("result") != "STOPPED":
            p.cleanup()
            return
        attempts.append((p.id, r.json()["id"]))
        forceable.append(p)

    @task(2)
    def setupForcedCycle(self):
        self.stopped_participant()

    @task(2)
    def createForcedOffboardingRequest(self):
        if not forceable:
            return self.stopped_participant()
        p = forceable.popleft()
        r = self.send("POST", f"/participants/{p.id}/forcedOffboardingRequests",
                      "createForcedOffboardingRequest", 201, json={"reason": REASON})
        if r is None:
            p.cleanup()
        else:
            pending.append((p, r.json()["id"]))

    def decide(self, action, operation, ok, user):
        if not pending:
            return self.createForcedOffboardingRequest()
        p, rid = pending.popleft()
        self.send("POST", f"/participants/{p.id}/forcedOffboardingRequests/{rid}/{action}", operation, ok,
                  user=user)
        p.cleanup()

    @task(1)
    def confirmForcedOffboardingRequest(self):
        self.decide("confirmation", "confirmForcedOffboardingRequest", 201, "operator2")

    @task(1)
    def cancelForcedOffboardingRequest(self):
        self.decide("cancellation", "cancelForcedOffboardingRequest", 200, "operator1")

    @task(20)
    def getOffboarding(self):
        pid, aid = random.choice(attempts)
        self.send("GET", f"/participants/{pid}/offboardings/{aid}", "getOffboarding", 200)

    @task(17)
    def listForcedOffboardingRequests(self):
        pid, _ = random.choice(attempts)
        self.send("GET", f"/participants/{pid}/forcedOffboardingRequests", "listForcedOffboardingRequests", 200)


@events.test_stop.add_listener
def report(environment, **_):
    per_operation = {}
    for (name, _method), s in environment.stats.entries.items():
        if name not in TARGETS_P95_MS or not s.num_requests:
            continue
        rate = s.num_failures / s.num_requests
        p95 = s.get_response_time_percentile(0.95)
        per_operation[name] = {
            "requests": s.num_requests, "failures": s.num_failures, "errorRate": round(rate, 5),
            "p50": s.get_response_time_percentile(0.50), "p95": p95,
            "p99": s.get_response_time_percentile(0.99), "targetP95": TARGETS_P95_MS[name],
            "met": p95 <= TARGETS_P95_MS[name] and rate < MAX_ERROR_RATE,
        }
    total = environment.stats.total
    out = {"unit": "ms", "operations": per_operation,
           "missing": sorted(set(TARGETS_P95_MS) - set(per_operation)),
           "total": {"requests": total.num_requests, "failures": total.num_failures,
                     "requestsPerSecond": round(total.total_rps, 2)},
           "throughput": {"targetRequestsPerSecond": TARGET_RPS,
                          "requestsPerSecond": round(total.total_rps, 2),
                          "met": total.total_rps >= TARGET_RPS * 0.98},
           # the default mappings belong to the stack; under 90 ms the Q101 condition did not hold
           "stubDelay": {"ownMappingsMs": 100, "defaultMappingsMeasuredMs": measured["defaultStubMs"],
                         "met": (measured["defaultStubMs"] or 0) >= 90},
           "seededAttempts": SEED}
    os.makedirs(os.path.join(ROOT, "reports"), exist_ok=True)
    with open(os.path.join(ROOT, "reports", "load.json"), "w") as f:
        json.dump(out, f, indent=2)
    print("written: reports/load.json")
