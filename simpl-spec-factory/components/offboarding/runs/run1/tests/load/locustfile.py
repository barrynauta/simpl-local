"""Load test for the Q101 and Q102 targets (Locust). Not part of the default run; start it with ./run.sh load.

Q102 profile: 5 requests per second for LOAD_DURATION (default 10m) on one instance, 1 off-boarding per second on
distinct participants, the rest reads of attempts and forced requests. Pacing is per request (SR-01): each user
class has a fixed number of users and a fixed number of requests per task run, so the request rate is planned:

  OrdinaryOffboarder  4 users x 0.2 runs/s x 2 requests (offboard + getOffboarding)              = 1.6 rps, 0.8 off-boardings/s
  ForcedCycler        2 users x 0.1 runs/s x 4 requests (offboard setup + create + list + confirm or cancel)
                                                                                                 = 0.8 rps, 0.2 off-boardings/s
  Reader              2 users x 1.3 runs/s x 1 request (getOffboarding or listForcedOffboardingRequests) = 2.6 rps
  Total                                                                                          = 5.0 rps, 1.0 off-boarding/s

Assumption (owner question 9): the setup off-boarding of the forced cycle counts as one of the off-boardings of Q102.
The achieved rates are written to load.json and checked against Q102 (within 10 percent).

Q101 conditions (SR-03): stubs answer in 100 ms; 1,000 attempts in the store; one agent and up to 5 credentials.
Before the load starts the test (1) checks the default 10ad0000- mappings exist, (2) gives every 10ad0000- stub
mapping and the agent mappings of those participants a fixed delay of 100 ms (restored at the end), (3) seeds
LOAD_SEED_ATTEMPTS (default 1000) attempts, and (4) reads one 10ad0000- participant to record its number of
agents and credentials. All of this is recorded in load.json.

Q101 targets (p95): offboardParticipant and confirmForcedOffboardingRequest 3 s; getOffboarding and
listForcedOffboardingRequests 300 ms; createForcedOffboardingRequest and cancelForcedOffboardingRequest 500 ms.
Error rate below 0.1 percent; STOPPED results are not errors. Every participant here is fresh, so no 409 is a
decided answer: a 409 counts as an error (SR-22).
"""
import copy
import json
import os
import random
import sys
import threading
import time
import uuid
from concurrent.futures import ThreadPoolExecutor

from locust import FastHttpUser, constant_throughput, events, task  # first: locust patches ssl before requests loads

import requests  # noqa: E402

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
from lib import config, stubs, tokens  # noqa: E402
from lib.wiremock import WireMock  # noqa: E402

REPORT = os.path.join(os.path.dirname(__file__), "..", "reports", "load.json")
TARGETS_MS = {
    "offboardParticipant": 3000,
    "confirmForcedOffboardingRequest": 3000,
    "getOffboarding": 300,
    "listForcedOffboardingRequests": 300,
    "createForcedOffboardingRequest": 500,
    "cancelForcedOffboardingRequest": 500,
}
OFFBOARD_NAMES = ("offboardParticipant", "offboardParticipant (forced setup)")
ERROR_RATE_TARGET = 0.001
Q102_RPS = 5.0
Q102_OFFB_PER_S = 1.0
STUB_DELAY_MS = 100
SEED = int(os.environ.get("LOAD_SEED_ATTEMPTS", "1000"))
REASON = "Load test off-boarding, case GA-LOAD-0001."

_stubs = WireMock(config.STUBS_URL, "stubs")
_agents = WireMock(config.AGENTS_ADMIN_URL, "agents")
_lock = threading.Lock()
_attempts = []            # (participantId, offboardingId)
_forced_pids = []         # participants with a forced request
_restore = []             # (wiremock, original mapping) to put back at the end
_setup = {}


def _path(rest):
    return config.API_BASE_PATH + rest


def _headers(user="operator1", body=True):
    h = {"Authorization": "Bearer " + tokens.get_token(user), "Accept": "application/json, application/problem+json"}
    if body:
        h["Content-Type"] = "application/json"
    return h


def _fresh(prefix="10ad0000-"):
    return prefix + str(uuid.uuid4())[9:]


# ---- setup -----------------------------------------------------------------------------------------------------------
def _delay_mappings(wm, wanted):
    """Gives the matching mappings a fixed delay of 100 ms; remembers the originals."""
    n = 0
    for m in wm.mappings():
        text = json.dumps(m)
        if not wanted(text):
            continue
        resp = m.get("response", {})
        if resp.get("fixedDelayMilliseconds") or resp.get("delayDistribution"):
            continue
        new = copy.deepcopy(m)
        new["response"]["fixedDelayMilliseconds"] = STUB_DELAY_MS
        r = requests.put(wm.base + "/__admin/mappings/" + m["id"], json=new, timeout=15)
        if r.status_code in (200, 201):
            _restore.append((wm, m))
            n += 1
    return n


def _sample_participant():
    pid = _fresh()
    r = requests.get(config.STUBS_URL + config.IDP_PATH + "/participants/" + pid, timeout=15)
    if r.status_code != 200:
        return pid, None, None
    body = r.json()
    agents = [a.get("tier2Fqdn") for a in body.get("agents", [])]
    creds = requests.get(config.STUBS_URL + config.IDP_PATH + f"/participants/{pid}/credentials",
                         params={"page": 0, "pageSize": 100}, timeout=15)
    total = creds.json().get("total") if creds.status_code == 200 else None
    return pid, agents, total


def _seed(n):
    ok = 0

    def one(_):
        pid = _fresh()
        r = requests.post(config.API_URL + _path(f"/participants/{pid}/offboardings"), json={"reason": REASON},
                          headers=_headers(), timeout=90)
        if r.status_code == 201:
            with _lock:
                _attempts.append((pid, r.json().get("id")))
            return 1
        return 0

    with ThreadPoolExecutor(max_workers=10) as pool:
        ok = sum(pool.map(one, range(n)))
    return ok


@events.test_start.add_listener
def _prepare(environment, **_kw):
    try:
        present = "10ad0000" in json.dumps(_stubs.mappings())
    except Exception as exc:  # noqa: BLE001
        present, _setup["setup_error"] = False, f"cannot read stub mappings: {exc}"
    if not present:
        _setup.setdefault("setup_error", "no stub mapping mentions participant ids 10ad0000-")
        environment.runner.quit()
        return
    stubs.DEFAULT_DELAY_MS = STUB_DELAY_MS
    pid, agents, creds = _sample_participant()
    _setup["sample_participant"] = {"id": pid, "agents": agents, "credentials": creds,
                                    "q101_shape_met": agents is not None and len(agents) == 1
                                    and creds is not None and creds <= 5}
    _setup["delayed_stub_mappings"] = _delay_mappings(_stubs, lambda t: "10ad0000" in t)
    hosts = [a for a in (agents or []) if a]
    _setup["delayed_agent_mappings"] = _delay_mappings(_agents, lambda t: any(h in t for h in hosts)) if hosts else 0
    _setup["stub_delay_ms"] = STUB_DELAY_MS
    t0 = time.time()
    _setup["seeded_attempts"] = _seed(SEED)
    _setup["seed_requested"] = SEED
    _setup["seed_seconds"] = round(time.time() - t0, 1)
    _setup["load_started_at"] = time.time()


@events.quitting.add_listener
def _done(environment, **_kw):
    for wm, original in _restore:
        try:
            requests.put(wm.base + "/__admin/mappings/" + original["id"], json=original, timeout=15)
        except requests.RequestException:
            pass
    _write(environment)


def _write(environment):
    stats = environment.stats
    ops = {}
    for name, target in TARGETS_MS.items():
        entry = stats.entries.get((name, "POST")) or stats.entries.get((name, "GET"))
        if entry is None or entry.num_requests == 0:
            ops[name] = {"count": 0, "p95_target_ms": target}
            continue
        rate = entry.num_failures / entry.num_requests
        p95 = entry.get_response_time_percentile(0.95)
        ops[name] = {
            "count": entry.num_requests, "failures": entry.num_failures,
            "p50_ms": entry.get_response_time_percentile(0.50), "p95_ms": p95,
            "p99_ms": entry.get_response_time_percentile(0.99), "error_rate": rate,
            "p95_target_ms": target, "p95_met": p95 <= target, "error_rate_met": rate < ERROR_RATE_TARGET,
        }
    total = stats.total
    started = _setup.get("load_started_at") or total.start_time
    seconds = max(1.0, (total.last_request_timestamp or time.time()) - started)
    offb = sum(e.num_requests for (n, _m), e in stats.entries.items() if n in OFFBOARD_NAMES)
    rps = total.num_requests / seconds
    report = {
        "duration": os.environ.get("LOAD_DURATION", "10m"), "measured_seconds": round(seconds, 1),
        "users": {"OrdinaryOffboarder": 4, "ForcedCycler": 2, "Reader": 2},
        "q102": {"target_rps": Q102_RPS, "achieved_rps": round(rps, 3),
                 "target_offboardings_per_s": Q102_OFFB_PER_S,
                 "achieved_offboardings_per_s": round(offb / seconds, 3),
                 "profile_met": abs(rps - Q102_RPS) <= 0.1 * Q102_RPS
                 and abs(offb / seconds - Q102_OFFB_PER_S) <= 0.1 * Q102_OFFB_PER_S},
        "q101_conditions": {k: v for k, v in _setup.items() if k not in ("load_started_at", "setup_error")},
        "total": {"count": total.num_requests, "failures": total.num_failures,
                  "error_rate": (total.num_failures / total.num_requests) if total.num_requests else 0.0},
        "operations": ops, "error_rate_target": ERROR_RATE_TARGET,
    }
    if _setup.get("setup_error"):
        report["setup_error"] = _setup["setup_error"]
        with open(REPORT + ".setup-error", "w") as fh:
            fh.write(_setup["setup_error"])
    os.makedirs(os.path.dirname(REPORT), exist_ok=True)
    with open(REPORT, "w") as fh:
        json.dump(report, fh, indent=2)


# ---- users ------------------------------------------------------------------------------------------------------------
def _expect(resp, *ok_codes):
    if resp.status_code in ok_codes:
        resp.success()
        return True
    resp.failure(f"status {resp.status_code}")
    return False


class OrdinaryOffboarder(FastHttpUser):
    fixed_count = 4
    wait_time = constant_throughput(0.2)
    host = config.API_URL

    @task
    def offboard_and_read(self):
        pid = _fresh()
        with self.client.post(_path(f"/participants/{pid}/offboardings"), json={"reason": REASON},
                              headers=_headers(), name="offboardParticipant", catch_response=True) as r:
            if not _expect(r, 201):   # fresh id: a 409 is an error here (SR-22)
                return
            oid = r.json().get("id")
        with _lock:
            _attempts.append((pid, oid))
        with self.client.get(_path(f"/participants/{pid}/offboardings/{oid}"), headers=_headers(body=False),
                             name="getOffboarding", catch_response=True) as g:
            _expect(g, 200)


class ForcedCycler(FastHttpUser):
    fixed_count = 2
    wait_time = constant_throughput(0.1)
    host = config.API_URL

    @task
    def forced_cycle(self):
        spec = stubs.ParticipantSpec("load")
        spec.id = _fresh("10ad0001-")
        spec.roles = ["CONSUMER"]
        spec.agents = [stubs.AgentSpec("agent-c.example", "SUSPENDED", stubs.random_credential_id())]
        spec.credentials["SUSPENDED"].append(spec.agents[0].credential_id)
        spec.credentials["VALID"].append(stubs.random_credential_id())
        spec.install(_stubs)
        try:
            self._cycle(spec)
        finally:   # remove the mappings at the end of each cycle (SR-48)
            for mid in spec.mapping_ids:
                _stubs.remove(mid)

    def _cycle(self, spec):
        base = f"/participants/{spec.id}"
        with self.client.post(_path(base + "/offboardings"), json={"reason": REASON}, headers=_headers(),
                              name="offboardParticipant (forced setup)", catch_response=True) as r:
            if not _expect(r, 201):   # the expected answer is 201 with result STOPPED
                return
        with self.client.post(_path(base + "/forcedOffboardingRequests"), json={"reason": REASON},
                              headers=_headers(), name="createForcedOffboardingRequest", catch_response=True) as c:
            if not _expect(c, 201):
                return
            rid = c.json().get("id")
        with _lock:
            _forced_pids.append(spec.id)
        with self.client.get(_path(base + "/forcedOffboardingRequests"), headers=_headers(body=False),
                             name="listForcedOffboardingRequests", catch_response=True) as lst:
            _expect(lst, 200)
        if random.random() < 0.5:
            with self.client.post(_path(base + f"/forcedOffboardingRequests/{rid}/confirmation"),
                                  headers=_headers("operator2", body=False), name="confirmForcedOffboardingRequest",
                                  catch_response=True) as cf:
                _expect(cf, 201)
        else:
            with self.client.post(_path(base + f"/forcedOffboardingRequests/{rid}/cancellation"),
                                  headers=_headers(body=False), name="cancelForcedOffboardingRequest",
                                  catch_response=True) as cn:
                _expect(cn, 200, 201)


class Reader(FastHttpUser):
    fixed_count = 2
    wait_time = constant_throughput(1.3)
    host = config.API_URL

    @task
    def read(self):
        with _lock:
            attempt = random.choice(_attempts) if _attempts else None
            forced = random.choice(_forced_pids) if _forced_pids else None
        if forced and random.random() < 0.35:
            with self.client.get(_path(f"/participants/{forced}/forcedOffboardingRequests"),
                                 headers=_headers(body=False), name="listForcedOffboardingRequests",
                                 catch_response=True) as lst:
                _expect(lst, 200)
        elif attempt:
            pid, oid = attempt
            with self.client.get(_path(f"/participants/{pid}/offboardings/{oid}"), headers=_headers(body=False),
                                 name="getOffboarding", catch_response=True) as g:
                _expect(g, 200)
