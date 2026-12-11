"""Load test for the Q decisions Q101 (latency per operation) and Q102 (5 requests per second, 1 off-boarding per second).

Run it with ./run.sh load. It installs its own stub mappings first (through the same builders as the scenarios), then
sends 5 requests per second in total: one off-boarding per second, the rest reads and forced-request calls.
Settings (environment): LOAD_USERS (default 5), LOAD_DURATION (default 10m), LOAD_POOL (off-boarding participants, default 700),
LOAD_FORCE_POOL (forced-request participants, default 10), LOAD_CONFIRMS (participants held for confirm calls, default 30).
"""
import itertools
import os
import sys
import threading
import random
import time

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.dirname(HERE))

from locust import HttpUser, constant_throughput, events, task  # noqa: E402

from support import auth, config, model  # noqa: E402

REASON = "Load test: the participant asked to leave the data space."
HOST = "agent-default.example"
OFFB_POOL = int(os.environ.get("LOAD_POOL", "700"))
FORCE_POOL = int(os.environ.get("LOAD_FORCE_POOL", "10"))
CONFIRMS = int(os.environ.get("LOAD_CONFIRMS", "30"))

_lock = threading.Lock()
_offb = []        # participants that can still be off-boarded to the end
_stopped = []     # participants whose check fails: an off-boarding ends STOPPED and can be repeated
_force = []       # (participant id) forceable participants, one request at a time each
_confirm = []     # (participant id, request id) pending requests for the confirm call
_known = []       # (participant id, attempt id) attempts to read
_tokens = {}
_all = []


_RUN = random.randint(0, 0xffff)  # ids differ per load run: a second run on the same store found the first run's
                                  # participants already forced, and the confirm calls were never set up (run 6 fix)


def _pid(n):
    return "10ad0000-%04x-4000-8000-%012d" % (_RUN, n)  # prefix kept: the seed stubs match 10ad0000-


def _token(user):
    t = _tokens.get(user)
    if not t or time.time() - t[1] > 240:
        # cache=False: the auth cache could hand back a token fetched minutes earlier, which then outlived its
        # 300 s lifetime here and gave 401s under load (run 6 fix)
        _tokens[user] = (auth.token(user, cache=False), time.time())
    return _tokens[user][0]


def _participant(n, cm):
    p = model.Participant("L%d" % n, pid=_pid(n))
    p.add_agent("a", cm=cm, host=HOST)
    p.default_creds()
    p.sync()
    _all.append(p)
    return p


def _call(method, path, user, body=None):
    import requests
    return requests.request(method, config.API_BASE + path, json=body, timeout=100,
                            headers={"Authorization": "Bearer " + _token(user)})


@events.test_start.add_listener
def setup(environment, **kw):
    n = 1
    for _ in range(OFFB_POOL):
        _offb.append(_participant(n, "ok").id)
        n += 1
    for _ in range(5):
        _stopped.append(_participant(n, {"agreements": 1, "negotiations": 0}).id)
        n += 1
    for _ in range(FORCE_POOL + CONFIRMS):
        p = _participant(n, {"status": 500})
        n += 1
        r = _call("POST", "/participants/%s/offboardings" % p.id, "operator1", {"reason": REASON})
        assert r.status_code == 201 and r.json()["result"] == "STOPPED", "setup of a forceable participant failed: %s" % r.text[:200]
        if len(_force) < FORCE_POOL:
            _force.append(p.id)
        else:
            c = _call("POST", "/participants/%s/forcedOffboardingRequests" % p.id, "operator1", {"reason": REASON})
            assert c.status_code == 201, "setup of a pending request failed: %s" % c.text[:200]
            _confirm.append((p.id, c.json()["id"]))
    for pid in _stopped:
        r = _call("POST", "/participants/%s/offboardings" % pid, "operator1", {"reason": REASON})
        if r.status_code == 201:
            _known.append((pid, r.json()["id"]))


@events.test_stop.add_listener
def teardown(environment, **kw):
    for p in _all:
        try:
            p.cleanup()
        except Exception:
            pass


class Operator(HttpUser):
    host = config.API_URL
    wait_time = constant_throughput(1)   # 5 users make 5 requests per second

    def on_start(self):
        self.n = 0

    def _headers(self, user="operator1"):
        return {"Authorization": "Bearer " + _token(user)}

    def _do(self, name, method, path, user="operator1", body=None, ok=(200, 201)):
        with self.client.request(method, "/v1" + path, name=name, json=body, headers=self._headers(user), catch_response=True) as r:
            if r.status_code in ok:
                r.success()
            else:
                r.failure("status %s" % r.status_code)
            return r

    @task(2)
    def offboard(self):
        with _lock:
            pid = _offb.pop() if _offb else (_stopped[self.n % len(_stopped)])
        self.n += 1
        r = self._do("offboardParticipant", "POST", "/participants/%s/offboardings" % pid, body={"reason": REASON}, ok=(201,))
        if r.status_code == 201:
            try:
                with _lock:
                    _known.append((pid, r.json()["id"]))
            except Exception:
                pass

    @task(4)
    def read_attempt(self):
        with _lock:
            if not _known:
                return
            pid, aid = _known[self.n % len(_known)]
        self.n += 1
        self._do("getOffboarding", "GET", "/participants/%s/offboardings/%s" % (pid, aid))

    @task(2)
    def list_forced(self):
        if not _force:
            return
        self._do("listForcedOffboardingRequests", "GET", "/participants/%s/forcedOffboardingRequests?states=PENDING" % _force[self.n % len(_force)])
        self.n += 1

    @task(1)
    def create_and_cancel(self):
        if not _force:
            return
        with _lock:
            pid = _force.pop()
        try:
            r = self._do("createForcedOffboardingRequest", "POST", "/participants/%s/forcedOffboardingRequests" % pid, body={"reason": REASON}, ok=(201,))
            if r.status_code == 201:
                self._do("cancelForcedOffboardingRequest", "POST", "/participants/%s/forcedOffboardingRequests/%s/cancellation" % (pid, r.json()["id"]))
        finally:
            with _lock:
                _force.append(pid)

    @task(1)
    def confirm(self):
        with _lock:
            if not _confirm:
                return
            pid, rid = _confirm.pop()
        self._do("confirmForcedOffboardingRequest", "POST", "/participants/%s/forcedOffboardingRequests/%s/confirmation" % (pid, rid), user="operator2", ok=(201,))
