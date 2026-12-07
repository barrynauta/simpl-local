"""Load test of the Offboarding API (decisions Q101 and Q102, NFR-03).

Q102: 5 requests per second for 10 minutes on one instance, 1 off-boarding per second on distinct participants,
the rest reads of attempts and forced requests. Q101: 95th percentile per operation (offboardParticipant and
confirmForcedOffboardingRequest 3 s, getOffboarding and listForcedOffboardingRequests 300 ms,
createForcedOffboardingRequest and cancelForcedOffboardingRequest 500 ms), error rate below 0.1 percent, counting neither
decided 409 answers nor STOPPED results.

Every attempt counts, the setup ones too (A37). The load test never lifts a limit of the component.
Participant ids start with 10ad0000- and use agent-default.example, so the default stub mappings answer with every check
passing (E102, E112). Forced requests need a participant whose contract check cannot be performed; those participants
come from the suite's own fixtures (a pool agent that does not answer), a few of them, built once at the start.

Environment: API_URL, TOKEN_URL, TOKEN_CLIENT (see README), LOAD_FORCEABLE (default 12), LOAD_CONFIRMS (default 6),
LOAD_SEED_ATTEMPTS (default 20), LOAD_REPORT (default reports/load.json).
"""
import json
import os
import random
import sys
import threading
import time
import uuid

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
sys.path.insert(0, ROOT)

from locust import HttpUser, task, constant_throughput, events  # noqa: E402

from harness import config, tokens  # noqa: E402

OPS = ["offboardParticipant", "getOffboarding", "listForcedOffboardingRequests",
       "createForcedOffboardingRequest", "cancelForcedOffboardingRequest", "confirmForcedOffboardingRequest"]
TARGET_P95_MS = {"offboardParticipant": 3000, "confirmForcedOffboardingRequest": 3000, "getOffboarding": 300,
                 "listForcedOffboardingRequests": 300, "createForcedOffboardingRequest": 500, "cancelForcedOffboardingRequest": 500}
MAX_ERROR_RATE = 0.001
REASON = "Load test off-boarding of a participant that left the data space, case LT-%s"

LOCK = threading.Lock()
STATE = {"attempts": [], "idle": [], "pending": [], "confirmable": [], "setup": {}}


def new_pid():
    return "10ad0000-%04x-4%03x-8%03x-%012x" % (random.getrandbits(16), random.getrandbits(12), random.getrandbits(12), random.getrandbits(48))


def auth(user):
    return {"Authorization": "Bearer " + tokens.fetch(user)}


def reason():
    return REASON % uuid.uuid4().hex[:8]


def setup_forceable(host, count_total, count_confirm):
    """Build participants whose latest attempt is STOPPED with a NOT_POSSIBLE check (agent does not answer)."""
    import requests
    from harness import world as W
    w = W.World()
    made = []
    for i in range(count_total):
        p = w.part("L%d" % i, ["CONSUMER"])
        w.agent(p, "a", "VALID", ("none",))
        w.publish(p)
        r = requests.post(host + "/v1/participants/%s/offboardings" % p.pid, headers=auth("operator1"), json={"reason": reason()}, timeout=90)
        ok = r.status_code == 201 and r.json().get("result") == "STOPPED"
        STATE["setup"]["forceable_%d" % i] = r.status_code
        if ok:
            made.append(p.pid)
    STATE["confirmable"] = made[:count_confirm]
    STATE["idle"] = made[count_confirm:]
    STATE["world"] = w


@events.test_start.add_listener
def on_start(environment, **kw):
    host = environment.host or config.API_URL
    import requests
    n_seed = int(os.environ.get("LOAD_SEED_ATTEMPTS", "20"))
    for _ in range(n_seed):
        pid = new_pid()
        r = requests.post(host + "/v1/participants/%s/offboardings" % pid, headers=auth("operator1"), json={"reason": reason()}, timeout=90)
        if r.status_code == 201:
            STATE["attempts"].append((pid, r.json()["id"]))
    total = int(os.environ.get("LOAD_FORCEABLE", "12"))
    confirms = int(os.environ.get("LOAD_CONFIRMS", "6"))
    try:
        setup_forceable(host, total, confirms)
    except Exception as e:  # the forced operations are then skipped and the report says so
        STATE["setup"]["forceable_error"] = str(e)
    STATE["started"] = time.time()


class Operator(HttpUser):
    wait_time = constant_throughput(1)

    def _call(self, op, method, path, user, expect, body=None, extra_ok=()):
        with self.client.request(method, path, name=op, headers=auth(user), json=body, catch_response=True) as r:
            if r.status_code in expect or r.status_code in extra_ok:
                r.success()
                return r
            r.failure("status %s: %s" % (r.status_code, r.text[:120]))
            return r

    @task(5)
    def offboardParticipant(self):
        pid = new_pid()
        r = self._call("offboardParticipant", "POST", "/v1/participants/%s/offboardings" % pid, "operator1", (201,), {"reason": reason()}, extra_ok=(409,))
        if r.status_code == 201:
            with LOCK:
                STATE["attempts"].append((pid, r.json()["id"]))

    @task(8)
    def getOffboarding(self):
        with LOCK:
            item = random.choice(STATE["attempts"]) if STATE["attempts"] else None
        if item:
            self._call("getOffboarding", "GET", "/v1/participants/%s/offboardings/%s" % item, "operator1", (200,))

    @task(4)
    def listForcedOffboardingRequests(self):
        with LOCK:
            pid = random.choice(STATE["idle"] + STATE["pending"] + STATE["confirmable"]) if (STATE["idle"] or STATE["pending"] or STATE["confirmable"]) else None
        if pid is None and STATE["attempts"]:
            pid = STATE["attempts"][0][0]
        if pid:
            self._call("listForcedOffboardingRequests", "GET", "/v1/participants/%s/forcedOffboardingRequests" % pid, "operator1", (200,))

    @task(2)
    def createForcedOffboardingRequest(self):
        with LOCK:
            pid = STATE["idle"].pop() if STATE["idle"] else None
        if pid:
            r = self._call("createForcedOffboardingRequest", "POST", "/v1/participants/%s/forcedOffboardingRequests" % pid, "operator1", (201,), {"reason": reason()}, extra_ok=(409,))
            with LOCK:
                if r.status_code == 201:
                    STATE["pending"].append((pid, r.json()["id"]))
                else:
                    STATE["idle"].append(pid)

    @task(2)
    def cancelForcedOffboardingRequest(self):
        with LOCK:
            item = STATE["pending"].pop() if STATE["pending"] else None
        if item:
            r = self._call("cancelForcedOffboardingRequest", "POST", "/v1/participants/%s/forcedOffboardingRequests/%s/cancellation" % item, "operator2", (200,), extra_ok=(409,))
            with LOCK:
                STATE["idle"].append(item[0])

    @task(1)
    def confirmForcedOffboardingRequest(self):
        with LOCK:
            pid = STATE["confirmable"].pop() if STATE["confirmable"] else None
        if pid is None:
            return
        r = self.client.request("POST", "/v1/participants/%s/forcedOffboardingRequests" % pid, name="createForcedOffboardingRequest",
                                headers=auth("operator1"), json={"reason": reason()}, catch_response=True)
        with r as resp:
            if resp.status_code == 201:
                resp.success()
                rid = resp.json()["id"]
            else:
                resp.failure("status %s" % resp.status_code)
                return
        self._call("confirmForcedOffboardingRequest", "POST", "/v1/participants/%s/forcedOffboardingRequests/%s/confirmation" % (pid, rid), "operator2", (201,), extra_ok=(409,))


@events.quitting.add_listener
def write_report(environment, **kw):
    out = {"ran_at": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()), "host": environment.host,
           "design": "5 requests per second, 1 off-boarding per second (Q102); targets of Q101", "setup": STATE["setup"],
           "operations": {}}
    ok_all = True
    for op in OPS:
        e = environment.stats.entries.get((op, "POST")) or environment.stats.entries.get((op, "GET"))
        if e is None or e.num_requests == 0:
            out["operations"][op] = {"requests": 0, "note": "no request was sent (setup of the operation failed or the pool was empty)"}
            ok_all = False
            continue
        rate = e.num_failures / float(e.num_requests)
        p95 = e.get_response_time_percentile(0.95)
        item = {"requests": e.num_requests, "failures": e.num_failures, "error_rate": rate,
                "p50_ms": e.get_response_time_percentile(0.50), "p95_ms": p95, "p99_ms": e.get_response_time_percentile(0.99),
                "target_p95_ms": TARGET_P95_MS[op], "meets_p95": p95 <= TARGET_P95_MS[op], "meets_error_rate": rate < MAX_ERROR_RATE}
        ok_all = ok_all and item["meets_p95"] and item["meets_error_rate"]
        out["operations"][op] = item
    total = environment.stats.total
    out["total"] = {"requests": total.num_requests, "failures": total.num_failures, "rps": total.total_rps}
    out["meets_targets"] = ok_all
    target = os.environ.get("LOAD_REPORT") or os.path.join(ROOT, "reports", "load.json")
    os.makedirs(os.path.dirname(target), exist_ok=True)
    with open(target, "w") as f:
        json.dump(out, f, indent=2)
