"""Load test of the Off-boarding API (decisions Q101, Q102, Q105).

Five users, one request per second each (5 requests per second), mixed as Q102 asks: one off-boarding per second
on distinct participants, the rest reads of attempts and forced requests, plus a few forced request writes.
Writes p50, p95, p99 and the error rate per operation to reports/load.json when the run ends.

The test sets up what it needs itself: participants with ids starting with 10ad0000- are answered by the default
stub mappings (every check passes, agent-default.example). The forced request participants get their own stub
mappings from the suite library, because they must stop on NOT_POSSIBLE. A 409 and a STOPPED result are decided
answers and count as success. Everything that is set up through the API is a real attempt and counts (A37).

Settings by environment variable: API_URL, TOKEN_URL, TOKEN_CLIENT, STUBS_URL, AGENTS_ADMIN_URL, LOAD_REPORT.
"""
import json
import os
import sys
import time
import uuid

from locust import HttpUser, constant_throughput, events, task

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "features"))

from support import auth, config, sim  # noqa: E402

REPORT = os.environ.get("LOAD_REPORT", os.path.join(HERE, "..", "reports", "load.json"))
REASON = "Load test off-boarding, run %s, not a real case." % uuid.uuid4().hex[:8]
RUN = uuid.uuid4().hex[:8]
OK_409 = {"offboardParticipant", "createForcedOffboardingRequest", "cancelForcedOffboardingRequest",
          "confirmForcedOffboardingRequest"}


def _load_id():
    return "10ad0000-" + str(uuid.uuid4())[9:]


def _headers(user):
    return {"Authorization": "Bearer " + auth.fetch(user), "Content-Type": "application/json",
            "Accept": "application/json", "X-Correlation-Id": "load-" + uuid.uuid4().hex}


class OffboardingUser(HttpUser):
    host = config.API_URL
    wait_time = constant_throughput(1)

    def on_start(self):
        self.attempts = []          # (participant id, attempt id) of finished off-boardings
        self.forceable = None       # participant that can be forced
        self.pending = None         # id of a pending forced request on it
        # the default stub mappings must answer the load ids; check it before the load starts
        pid = _load_id()
        r = self.client.post("/v1/participants/%s/offboardings" % pid, json={"reason": REASON},
                             headers=_headers("operator1"), name="setup-probe")
        if r.status_code != 201 or r.json().get("result") != "COMPLETED":
            raise RuntimeError("the default stubs do not answer %s: %s %s" % (pid, r.status_code, r.text[:300]))
        self.attempts.append((pid, r.json()["id"]))

    # -- setup, not timed as an operation
    def _new_forceable(self):
        """A participant that stops on NOT_POSSIBLE, so a forced request is allowed for it."""
        p = sim.Participant("L%s" % uuid.uuid4().hex[:6], RUN)
        p.roles = ["CONSUMER"]
        a = sim.Agent("A1", sim.pool_host(), "VALID")
        p.agents.append(a)
        sim.publish(p)
        r = self.client.post("/v1/participants/%s/offboardings" % p.id, json={"reason": REASON},
                             headers=_headers("operator1"), name="setup-attempt")
        if r.status_code != 201:
            raise RuntimeError("setup attempt answered %s %s" % (r.status_code, r.text[:200]))
        return p.id

    def _request(self, pid, name):
        return self.client.post("/v1/participants/%s/forcedOffboardingRequests" % pid, json={"reason": REASON},
                                headers=_headers("operator1"), name=name, catch_response=True)

    def _judge(self, resp, op, ok_codes):
        if resp.status_code in ok_codes or (resp.status_code == 409 and op in OK_409):
            resp.success()
        else:
            resp.failure("%s answered %s: %s" % (op, resp.status_code, resp.text[:200]))

    # -- the measured operations
    @task(20)
    def offboardParticipant(self):
        pid = _load_id()
        with self.client.post("/v1/participants/%s/offboardings" % pid, json={"reason": REASON},
                              headers=_headers("operator1"), name="offboardParticipant", catch_response=True) as r:
            self._judge(r, "offboardParticipant", (201,))
            if r.status_code == 201:
                self.attempts.append((pid, r.json()["id"]))
                del self.attempts[:-50]

    @task(55)
    def getOffboarding(self):
        pid, aid = self.attempts[-1 - (int(time.time()) % len(self.attempts))]
        with self.client.get("/v1/participants/%s/offboardings/%s" % (pid, aid), headers=_headers("operator1"),
                             name="getOffboarding", catch_response=True) as r:
            self._judge(r, "getOffboarding", (200,))

    @task(15)
    def listForcedOffboardingRequests(self):
        if not self.forceable:
            self.forceable = self._new_forceable()
        with self.client.get("/v1/participants/%s/forcedOffboardingRequests" % self.forceable,
                             headers=_headers("operator1"), name="listForcedOffboardingRequests",
                             catch_response=True) as r:
            self._judge(r, "listForcedOffboardingRequests", (200,))

    @task(4)
    def createForcedOffboardingRequest(self):
        if not self.forceable:
            self.forceable = self._new_forceable()
        with self._request(self.forceable, "createForcedOffboardingRequest") as r:
            self._judge(r, "createForcedOffboardingRequest", (201,))
            if r.status_code == 201:
                self.pending = r.json()["id"]

    @task(4)
    def cancelForcedOffboardingRequest(self):
        if not self.forceable:
            self.forceable = self._new_forceable()
        if not self.pending:
            r = self.client.post("/v1/participants/%s/forcedOffboardingRequests" % self.forceable,
                                 json={"reason": REASON}, headers=_headers("operator1"), name="setup-request")
            if r.status_code != 201:
                return
            self.pending = r.json()["id"]
        rid, self.pending = self.pending, None
        with self.client.post("/v1/participants/%s/forcedOffboardingRequests/%s/cancellation" % (self.forceable, rid),
                              headers=_headers("operator2"), name="cancelForcedOffboardingRequest",
                              catch_response=True) as r:
            self._judge(r, "cancelForcedOffboardingRequest", (200,))

    @task(2)
    def confirmForcedOffboardingRequest(self):
        pid = self._new_forceable()
        r = self.client.post("/v1/participants/%s/forcedOffboardingRequests" % pid, json={"reason": REASON},
                             headers=_headers("operator1"), name="setup-request")
        if r.status_code != 201:
            return
        rid = r.json()["id"]
        with self.client.post("/v1/participants/%s/forcedOffboardingRequests/%s/confirmation" % (pid, rid),
                              headers=_headers("operator2"), name="confirmForcedOffboardingRequest",
                              catch_response=True) as r2:
            self._judge(r2, "confirmForcedOffboardingRequest", (201,))


@events.test_stop.add_listener
def write_report(environment, **kw):
    ops = {}
    for (name, method), s in environment.stats.entries.items():
        if name.startswith("setup-"):
            continue
        ops[name] = {
            "method": method,
            "requests": s.num_requests,
            "failures": s.num_failures,
            "error_rate": (s.num_failures / s.num_requests) if s.num_requests else 0.0,
            "p50_ms": s.get_response_time_percentile(0.50),
            "p95_ms": s.get_response_time_percentile(0.95),
            "p99_ms": s.get_response_time_percentile(0.99),
        }
    total = environment.stats.total
    out = {
        "run": RUN,
        "users": environment.runner.user_count if environment.runner else None,
        "operations": ops,
        "all_requests_including_setup": {
            "requests": total.num_requests, "failures": total.num_failures,
            "requests_per_second": total.total_rps,
        },
        "targets_ms_p95": {"offboardParticipant": 3000, "confirmForcedOffboardingRequest": 3000,
                           "getOffboarding": 300, "listForcedOffboardingRequests": 300,
                           "createForcedOffboardingRequest": 500, "cancelForcedOffboardingRequest": 500},
        "target_error_rate": 0.001,
    }
    if not ops:
        out["note"] = "no operation was measured: the setup probe failed (see the console output)"
    os.makedirs(os.path.dirname(os.path.abspath(REPORT)), exist_ok=True)
    with open(REPORT, "w") as f:
        json.dump(out, f, indent=2)
