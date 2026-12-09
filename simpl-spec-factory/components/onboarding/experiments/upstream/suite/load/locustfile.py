"""Load test for the quality targets Q1 (response time per operation) and Q2 (throughput),
at the design load of Q5: 50 concurrent users, 20 requests per second, 80 percent reads and
20 percent writes, no upload above 1 MiB in the mix. One task per operation the targets name.
The store holds 10,000 seeded requests (D76) before it starts. See load/run_load.sh."""
import base64
import json
import os
import random
import sys
import threading
import uuid

from locust import HttpUser, constant_throughput, events, task

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.dirname(HERE))

from obtest import auth  # noqa: E402

SETUP = json.load(open(os.path.join(os.path.dirname(HERE), "reports", "load-setup.json")))
USERS = int(os.environ.get("LOAD_USERS", "50"))
RPS = float(os.environ.get("LOAD_RPS", "20"))
SMALL_PDF = base64.b64encode(b"%PDF-1.4\n" + b"0" * (100 * 1024)).decode()
APPLICANTS = ["applicant1", "applicant2"]
# D15: at most 10 requests per applicant at one time. Each applicant already holds its work
# request; the create and approve cycles stay well below the limit.
_slots = {a: threading.BoundedSemaphore(6) for a in APPLICANTS}
_sample_ids = []


def headers(user):
    return {"Authorization": "Bearer " + auth.token(user), "Accept": "application/json",
            "Content-Type": "application/json"}


@events.test_start.add_listener
def sample_ids(environment, **_):
    import requests
    from obtest import config
    for page in range(0, 20):
        r = requests.get(f"{config.API_URL}/v1/onboardingRequests", params={"page": page, "size": 50},
                         headers=headers("notary1"), timeout=30)
        if r.status_code == 200:
            _sample_ids.extend(x["id"] for x in r.json().get("content", []))


# Q2 counts HTTP requests, not tasks (review SR-28). Task weights below give 128 read requests
# and 32 write requests per 148 task runs (create = 2 requests, approve cycle = 5): 80/20.
# Tasks are paced so that the requests, not the tasks, reach RPS.
REQUESTS_PER_TASK = 160 / 148


class OnboardingUser(HttpUser):
    wait_time = constant_throughput(RPS / USERS / REQUESTS_PER_TASK)

    def on_start(self):
        self.applicant = random.choice(APPLICANTS)

    # ---- reads: 80 percent (Q1: p95 <= 300 ms) ----------------------------------------
    @task(64)
    def get_request(self):
        rid = random.choice(_sample_ids) if _sample_ids else SETUP["seedSource"]
        self.client.get(f"/v1/onboardingRequests/{rid}", headers=headers("notary1"),
                        name="read: GET /v1/onboardingRequests/{id}")

    @task(40)
    def list_page_notary(self):
        self.client.get("/v1/onboardingRequests", params={"page": random.randint(0, 199), "size": 50},
                        headers=headers("notary1"), name="read: GET /v1/onboardingRequests (page of 50)")

    @task(24)
    def list_page_applicant(self):
        self.client.get("/v1/onboardingRequests", params={"size": 50}, headers=headers(self.applicant),
                        name="read: GET /v1/onboardingRequests (applicant)")

    # ---- writes without dependency calls: Q1 p95 <= 500 ms --------------------------
    @task(5)
    def add_comment(self):
        w = SETUP["work"][self.applicant]
        self.client.post(f"/v1/onboardingRequests/{w['id']}/comments", headers=headers(self.applicant),
                         data=json.dumps({"content": f"load comment {uuid.uuid4().hex}"}),
                         name="write: POST /v1/onboardingRequests/{id}/comments")

    @task(4)
    def upload_small(self):
        w = SETUP["work"][self.applicant]
        self.client.patch(f"/v1/onboardingRequests/{w['id']}/documents", headers=headers(self.applicant),
                          data=json.dumps({"id": w["doc"], "filename": "annex.pdf", "content": SMALL_PDF}),
                          name="write: PATCH /v1/onboardingRequests/{id}/documents (100 KiB)")

    @task(3)
    def patch_timeframe(self):
        w = SETUP["work"][self.applicant]
        self.client.patch(f"/v1/onboardingRequests/{w['id']}", headers=headers("notary1"),
                          data=json.dumps({"expirationTimeframe": random.randint(5, 10),
                                           "expirationTimeframeTimeUnit": "YEAR"}),
                          name="write: PATCH /v1/onboardingRequests/{id}")

    # ---- writes with dependency calls: Q1 p95 <= 1,500 ms ----------------------------
    def _create(self, applicant):
        body = {"organization": f"Load {SETUP['tag']} {uuid.uuid4().hex[:10]}",
                "contactEmail": "load@example.org",
                "participantType": {"value": SETUP["participantType"]}}
        with self.client.post("/tier1/v2/onboardingRequests", headers=headers(applicant),
                              data=json.dumps(body), name="dependency: POST /tier1/v2/onboardingRequests",
                              catch_response=True) as r:
            if r.status_code != 201:
                r.failure(f"{r.status_code}")
                return None
            return r.json()

    def _delete(self, rid, user):
        self.client.delete(f"/v1/onboardingRequests/{rid}", headers=headers(user),
                           name="write: DELETE /v1/onboardingRequests/{id}")

    @task(4)
    def create_request(self):
        a = self.applicant
        if not _slots[a].acquire(blocking=False):
            return
        try:
            req = self._create(a)
            if req:
                self._delete(req["id"], a)
        finally:
            _slots[a].release()

    @task(2)
    def approve(self):
        a = self.applicant
        if not _slots[a].acquire(blocking=False):
            return
        try:
            req = self._create(a)
            if not req:
                return
            doc = [d for d in req["documents"] if (d.get("documentTemplate") or {}).get("name") == "Statutes"][0]
            self.client.patch(f"/v1/onboardingRequests/{req['id']}/documents", headers=headers(a),
                              data=json.dumps({"id": doc["id"], "filename": "s.pdf", "content": SMALL_PDF}),
                              name="write: PATCH /v1/onboardingRequests/{id}/documents (100 KiB)")
            self.client.post(f"/v1/onboardingRequests/{req['id']}/submit", headers=headers(a),
                             name="write: POST /v1/onboardingRequests/{id}/submit")
            self.client.post(f"/v1/onboardingRequests/{req['id']}/approve", headers=headers("notary1"),
                             name="dependency: POST /v1/onboardingRequests/{id}/approve")
            self._delete(req["id"], "notary1")
        finally:
            _slots[a].release()

    @task(2)
    def fetch_eidas(self):
        e = SETUP["eidas"]
        self.client.post(f"/v1/onboardingRequests/{e['id']}/documents/{e['doc']}/eidasAttributes",
                         headers=headers("eidas1"),
                         name="dependency: POST /v1/onboardingRequests/{id}/documents/{documentId}/eidasAttributes")
