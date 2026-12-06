"""Load test of the Offboarding API for decisions Q101 and Q102 (and NFR-03).

Q102: 5 requests per second, 1 of them an off-boarding of a distinct participant, the rest reads of attempts and
forced requests. Q101 adds create, cancel and confirm of forced requests, in small numbers. Every operation has its
own task and its own name in the report (the operationId). Decided 409 answers (and the 404 for a request id that
does not exist) count as answers, not as errors (Q101).
"""
from locust import HttpUser, task, constant_throughput  # first: locust patches the standard library
import collections, os, random, sys, threading, time, uuid
import requests

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
from lib import config  # noqa: E402

REASON = "Load test off-boarding of a generated participant, case LOAD-2026-001."
POOL = collections.deque(maxlen=2000)      # (participant id, attempt id) of attempts this run created
LOCK = threading.Lock()
_tok = {"v": None, "t": 0}

def token():
    with LOCK:
        if _tok["v"] is None or time.time() - _tok["t"] > 200:
            r = requests.post(config.TOKEN_URL, data={"grant_type": "password", "client_id": config.TOKEN_CLIENT,
                              "username": "operator1", "password": "operator1-pw"}, timeout=20)
            r.raise_for_status()
            _tok["v"] = r.json()["access_token"]; _tok["t"] = time.time()
        return _tok["v"]

def new_participant_id():
    return "10ad0000-" + str(uuid.uuid4())[9:]

class Operator(HttpUser):
    wait_time = constant_throughput(1)

    def hdr(self):
        return {"Authorization": "Bearer " + token(), "Accept": "application/json, application/problem+json"}

    def call(self, method, path, name, ok, **kw):
        with self.client.request(method, "/v1" + path, name=name, headers=self.hdr(), catch_response=True, **kw) as r:
            if r.status_code in ok:
                r.success()
            else:
                r.failure(f"{r.status_code} {r.text[:120]}")
            return r

    def offboard(self):
        pid = new_participant_id()
        r = self.call("POST", f"/participants/{pid}/offboardings", "offboardParticipant", {201}, json={"reason": REASON})
        if r.status_code == 201:
            POOL.append((pid, r.json()["id"]))

    @task(5)
    def offboardParticipant(self):
        self.offboard()

    @task(8)
    def getOffboarding(self):
        if not POOL:
            return self.offboard()
        pid, aid = random.choice(POOL)
        self.call("GET", f"/participants/{pid}/offboardings/{aid}", "getOffboarding", {200})

    @task(8)
    def listForcedOffboardingRequests(self):
        if not POOL:
            return self.offboard()
        pid, _ = random.choice(POOL)
        self.call("GET", f"/participants/{pid}/forcedOffboardingRequests", "listForcedOffboardingRequests", {200})

    @task(1)
    def createForcedOffboardingRequest(self):
        # the default load mappings pass every check, so the decided answer is 409 invalidState
        if not POOL:
            return self.offboard()
        pid, _ = random.choice(POOL)
        self.call("POST", f"/participants/{pid}/forcedOffboardingRequests", "createForcedOffboardingRequest", {201, 409},
                  json={"reason": REASON})

    @task(1)
    def cancelForcedOffboardingRequest(self):
        if not POOL:
            return self.offboard()
        pid, _ = random.choice(POOL)
        self.call("POST", f"/participants/{pid}/forcedOffboardingRequests/{uuid.uuid4()}/cancellation",
                  "cancelForcedOffboardingRequest", {200, 404, 409})

    @task(1)
    def confirmForcedOffboardingRequest(self):
        if not POOL:
            return self.offboard()
        pid, _ = random.choice(POOL)
        self.call("POST", f"/participants/{pid}/forcedOffboardingRequests/{uuid.uuid4()}/confirmation",
                  "confirmForcedOffboardingRequest", {201, 404, 409})
