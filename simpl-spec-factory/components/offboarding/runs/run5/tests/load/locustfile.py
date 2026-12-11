"""Load test for the quality targets Q101 and Q102.

Q102: 5 requests per second for 10 minutes, of which about 1 off-boarding per second.
Q101: p95 per operation: offboardParticipant and confirmForcedOffboardingRequest at most 3 s;
getOffboarding and listForcedOffboardingRequests at most 300 ms; createForcedOffboardingRequest and
cancelForcedOffboardingRequest at most 500 ms. Error rate below 0.1 percent.

The test sets up its own stub mappings for participants whose ids start with 10ad0000- (build profile
load data) and uses the agent host agent-default.example. Preparation calls (a stopped attempt before a
forced request) go through plain requests and are not measured.

Run: ./run.sh load   (writes reports/load.json; see README.md)
"""
import json
import os
import queue
import sys
import threading
import uuid

import requests
from locust import HttpUser, constant_throughput, events, task

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "lib"))

from offb import auth, config as C, model as M  # noqa: E402
from offb.wiremock import WireMock  # noqa: E402

LOAD_HOST = os.environ.get("LOAD_AGENT_HOST", "agent-default.example")
REASON = "Participant asked to leave, case GA-LOAD-001."
FORCED_REASON = "The participant closed its business, case GA-LOAD-002."
TARGETS_MS = {"offboardParticipant": 3000, "confirmForcedOffboardingRequest": 3000,
              "getOffboarding": 300, "listForcedOffboardingRequests": 300,
              "createForcedOffboardingRequest": 500, "cancelForcedOffboardingRequest": 500}
STUB_DELAY_MS = int(os.environ.get("LOAD_STUB_DELAY_MS", "100"))   # Q101: neighbours answer in 100 ms
SEED_ATTEMPTS = int(os.environ.get("LOAD_SEED_ATTEMPTS", "1000"))  # Q101: the store holds 1,000 attempts
REPORT = os.environ.get("LOAD_REPORT", os.path.join(HERE, "..", "reports", "load.json"))

_stubs = WireMock(C.STUBS_URL, "stubs")
_agents = WireMock(C.AGENTS_ADMIN_URL, "agents")
_mapping_ids = {"stubs": [], "agents": []}
_lock = threading.Lock()
_run = uuid.uuid4().hex[:8]

fresh = queue.Queue()        # participants that pass their checks: off-boarding
forceable = queue.Queue()    # participants whose resource check is NOT_POSSIBLE: forced requests
attempts = queue.Queue()     # (pid, attempt id) for getOffboarding
pending = queue.Queue()      # (pid, request id) for confirm or cancel


def _participant(kind):
    p = M.Participant(f"load-{kind}")
    p.pid = "10ad0000-" + str(uuid.uuid4())[9:]
    p.roles = ["PROVIDER", "CONSUMER"]
    a = M.Agent("a", LOAD_HOST, "VALID")
    a.behaviour = {"kind": "summary", "agreements": 0, "negotiations": 0}
    p.agents = [a]
    c = M.Cred("a", "VALID", cid="pending", agent=a)
    c.link = a
    p.creds = [c]
    p.catalogue = {"fresh": {"kind": "count", "active": 0}, "seed": {"kind": "count", "active": 1}}.get(
        kind, {"kind": "status", "status": 503})
    return p


def _delay(mappings):
    """Q101 condition: every neighbour answers after 100 ms (a mapping with its own delay or fault keeps it)."""
    for m in mappings:
        r = m.get("response", {})
        if "fault" not in r and "fixedDelayMilliseconds" not in r:
            r["fixedDelayMilliseconds"] = STUB_DELAY_MS
    return mappings


def _publish(kind, n):
    out = []
    for _ in range(n):
        p = _participant(kind)
        mp = M.build(p, _run)
        _delay(mp.stubs)
        _delay(mp.agents)
        with _lock:
            if mp.stubs:
                _mapping_ids["stubs"] += _stubs.add(mp.stubs)
            if mp.agents:
                _mapping_ids["agents"] += _agents.add(mp.agents)
        out.append(p)
    return out


def _headers(user):
    return {"Authorization": f"Bearer {auth.token(user)}", "Accept": "application/json"}


def _prepare_pending():
    """A forced request PENDING by operator1: a stopped attempt first (not measured)."""
    p = _publish("forceable", 1)[0]
    base = C.API_URL
    r = requests.post(f"{base}/v1/participants/{p.pid}/offboardings", json={"reason": REASON},
                      headers=_headers("operator1"), timeout=90)
    if r.status_code != 201 or r.json().get("result") != "STOPPED":
        return None
    r = requests.post(f"{base}/v1/participants/{p.pid}/forcedOffboardingRequests",
                      json={"reason": FORCED_REASON}, headers=_headers("operator1"), timeout=30)
    if r.status_code != 201:
        return None
    return p.pid, r.json()["id"]


def _feeder(stop):
    while not stop.is_set():
        if fresh.qsize() < 40:
            for p in _publish("fresh", 20):
                fresh.put(p.pid)
        if pending.qsize() < 15:
            got = _prepare_pending()
            if got:
                pending.put(got)
        stop.wait(0.5)


_stop = threading.Event()


_seeded = {"attempts": 0}


def _seed():
    """Q101 condition: 1,000 attempts in the store before measuring (STOPPED attempts: one FAILED check)."""
    from concurrent.futures import ThreadPoolExecutor

    def one(p):
        r = requests.post(f"{C.API_URL}/v1/participants/{p.pid}/offboardings", json={"reason": REASON},
                          headers=_headers("operator1"), timeout=90)
        return r.status_code == 201
    done = 0
    while done < SEED_ATTEMPTS:
        batch = _publish("seed", min(50, SEED_ATTEMPTS - done))
        with ThreadPoolExecutor(10) as ex:
            ok = sum(ex.map(one, batch))
        if ok == 0:
            break
        done += ok
    _seeded["attempts"] = done


@events.test_start.add_listener
def _start(environment, **_kw):
    _seed()
    for p in _publish("fresh", 40):
        fresh.put(p.pid)
    for _ in range(10):
        got = _prepare_pending()
        if got:
            pending.put(got)
    threading.Thread(target=_feeder, args=(_stop,), daemon=True).start()


@events.test_stop.add_listener
def _stop_test(environment, **_kw):
    _stop.set()
    report = {"targets_p95_ms": TARGETS_MS, "error_rate_target": 0.001, "operations": {},
              "conditions": {"stub_delay_ms": STUB_DELAY_MS, "seeded_attempts": _seeded["attempts"],
                             "seed_target": SEED_ATTEMPTS}}
    total_req = total_fail = 0
    for (name, method), e in environment.stats.entries.items():
        n, f = e.num_requests, e.num_failures
        total_req += n
        total_fail += f
        report["operations"][name] = {
            "requests": n, "failures": f,
            "p50_ms": e.get_response_time_percentile(0.50),
            "p95_ms": e.get_response_time_percentile(0.95),
            "p99_ms": e.get_response_time_percentile(0.99),
            "error_rate": (f / n) if n else None,
            "p95_target_ms": TARGETS_MS.get(name),
            "p95_within_target": (e.get_response_time_percentile(0.95) <= TARGETS_MS[name]) if n and name in TARGETS_MS else None,
        }
    report["total"] = {"requests": total_req, "failures": total_fail,
                       "error_rate": (total_fail / total_req) if total_req else None,
                       "duration_s": environment.stats.total.last_request_timestamp - environment.stats.total.start_time
                       if environment.stats.total.last_request_timestamp else None,
                       "rps": environment.stats.total.total_rps}
    os.makedirs(os.path.dirname(REPORT), exist_ok=True)
    with open(REPORT, "w", encoding="utf-8") as fh:
        json.dump(report, fh, indent=2)
    for target, ids in _mapping_ids.items():
        (_stubs if target == "stubs" else _agents).delete(ids)


class Operator(HttpUser):
    """5 users at 1 request per second each give the 5 requests per second of Q102."""
    wait_time = constant_throughput(1)
    host = C.API_URL

    def _check(self, resp, ok):
        if resp.status_code not in ok:
            resp.failure(f"status {resp.status_code}: {resp.text[:200]}")
        else:
            resp.success()

    @task(5)
    def offboard_participant(self):
        try:
            pid = fresh.get(timeout=5)
        except queue.Empty:
            return
        with self.client.post(f"/v1/participants/{pid}/offboardings", json={"reason": REASON},
                              headers=_headers("operator1"), name="offboardParticipant",
                              catch_response=True, timeout=90) as r:
            self._check(r, (201,))
            if r.status_code == 201:
                attempts.put((pid, r.json()["id"]))

    @task(6)
    def get_offboarding(self):
        try:
            pid, aid = attempts.get(timeout=5)
        except queue.Empty:
            return
        attempts.put((pid, aid))
        with self.client.get(f"/v1/participants/{pid}/offboardings/{aid}", headers=_headers("operator2"),
                             name="getOffboarding", catch_response=True) as r:
            self._check(r, (200,))

    @task(6)
    def list_forced(self):
        try:
            pid, rid = pending.get(timeout=5)
        except queue.Empty:
            return
        pending.put((pid, rid))
        with self.client.get(f"/v1/participants/{pid}/forcedOffboardingRequests?states=PENDING",
                             headers=_headers("operator2"), name="listForcedOffboardingRequests",
                             catch_response=True) as r:
            self._check(r, (200,))

    @task(3)
    def create_and_cancel(self):
        """createForcedOffboardingRequest on a participant whose request was just cancelled."""
        try:
            pid, rid = pending.get(timeout=5)
        except queue.Empty:
            return
        with self.client.post(f"/v1/participants/{pid}/forcedOffboardingRequests/{rid}/cancellation",
                              headers=_headers("operator2"), name="cancelForcedOffboardingRequest",
                              catch_response=True) as r:
            self._check(r, (200,))
        with self.client.post(f"/v1/participants/{pid}/forcedOffboardingRequests", json={"reason": FORCED_REASON},
                              headers=_headers("operator1"), name="createForcedOffboardingRequest",
                              catch_response=True) as r:
            self._check(r, (201,))
            if r.status_code == 201:
                pending.put((pid, r.json()["id"]))

    @task(4)
    def confirm(self):
        try:
            pid, rid = pending.get(timeout=5)
        except queue.Empty:
            return
        with self.client.post(f"/v1/participants/{pid}/forcedOffboardingRequests/{rid}/confirmation",
                              headers=_headers("operator2"), name="confirmForcedOffboardingRequest",
                              catch_response=True, timeout=90) as r:
            self._check(r, (201,))
