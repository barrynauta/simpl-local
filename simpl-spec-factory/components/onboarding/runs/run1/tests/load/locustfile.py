"""Load test for the Q targets (Q1 response times, Q2 throughput, NFR-03).

Two tagged phases, run by ../run.sh load:
  mix  Q2 mix: 50 users at a constant 20 requests per second in total, 80 percent
       reads (GET one request, list pages of 50) and 20 percent writes (comment,
       small upload, create, submit, approve, delete, fetchEidasAttributes).
  big  Q1 upload target: uploads of a 10 MiB document.

Every timed call is reported under the name of its operation, so load/summarise.py
can write p50, p95, p99 and the error rate per operation to reports/load.json.
Configuration only through environment variables (see README.md).
"""
import os
import random
import sys
import threading
import time
import uuid

from locust import HttpUser, constant_throughput, events, tag, task

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

from support import auth, config, domain  # noqa: E402

V1, TIER1 = "/v1", "/tier1/v2"
NOTARY = "notary1"
PREFIX = config.ORG_PREFIX + "load-"
APPLICANTS = [u.strip() for u in os.environ.get("LOAD_APPLICANTS", "applicant1,applicant2").split(",") if u.strip()]
EIDAS_USER = os.environ.get("LOAD_EIDAS_USER", "eidas1")
USERS = int(os.environ.get("LOAD_USERS", "50"))
TOTAL_RPS = float(os.environ.get("LOAD_RPS", "20"))
PDF = domain.fixture_bytes("minimal.pdf")
BIG_PDF = PDF + b"0" * (10 * 1024 * 1024 - len(PDF))

_seed = {"requests": [], "eidas": None, "lock": threading.Lock()}


def _headers(user):
    return {"Authorization": f"Bearer {auth.token(user)}", "Accept": "application/json, application/problem+json",
            "Content-Type": "application/json"}


STUB_DELAY_MS = int(os.environ.get("LOAD_STUB_DELAY_MS", "100"))


def _stub_delay(ms):
    """Q1 measures with stubs answering in 100 ms: a global WireMock delay during the run."""
    import requests
    try:
        requests.post(f"{config.STUBS_URL}/__admin/settings", json={"fixedDelay": ms}, timeout=10)
    except requests.RequestException as exc:
        print(f"could not set the WireMock delay to {ms} ms: {exc}")


@events.test_start.add_listener
def seed(environment, **_kwargs):
    """Standard template, one open request per applicant for reads and small writes,
    one eIDAS request. Each applicant may hold at most 10 requests (D15), so the
    store cannot be filled with 10,000 requests from here (see COVERAGE.md)."""
    domain.purge_leftovers()
    _stub_delay(STUB_DELAY_MS)
    docs = [domain.doc_template("Main document", True), domain.doc_template("Extra document", False),
            domain.doc_template("eID document", False, "application/json", "EIDAS")]
    body = domain.template_body("CONSUMER", docs, [domain.identity_codes()[0]], instructions="Load test")
    domain.ensure_template("CONSUMER", body)
    for user in APPLICANTS:
        for i in range(3):
            org = f"{PREFIX}{uuid.uuid4().hex[:8]}-seed{i}"
            resp = domain.ok(domain.create_request(user, org), 201)
            rid = resp.json()["id"]
            req = domain.request_body(rid)
            extra = domain.document_id(req, "Extra document")
            _seed["requests"].append({"id": rid, "owner": user, "extra": extra})
    org = f"{PREFIX}{uuid.uuid4().hex[:8]}-eidas"
    resp = domain.ok(domain.create_request(EIDAS_USER, org), 201)
    rid = resp.json()["id"]
    _seed["eidas"] = {"id": rid, "doc": domain.document_id(domain.request_body(rid), "eID document")}


@events.test_stop.add_listener
def clean(environment, **_kwargs):
    _stub_delay(0)
    domain.purge_leftovers()


class OnboardingUser(HttpUser):
    host = config.API_URL
    wait_time = constant_throughput(TOTAL_RPS / max(USERS, 1))

    def on_start(self):
        self.applicant = random.choice(APPLICANTS)

    # ------------------------------------------------------------------ reads (80 percent)

    @tag("mix")
    @task(40)
    def get_one(self):
        req = random.choice(_seed["requests"])
        self.client.get(f"{V1}/onboardingRequests/{req['id']}", headers=_headers(NOTARY), name="getOnboardingRequest")

    @tag("mix")
    @task(40)
    def search(self):
        self.client.get(f"{V1}/onboardingRequests", params={"size": 50, "page": 0}, headers=_headers(NOTARY),
                        name="search")

    # ------------------------------------------------------------------ writes (20 percent)

    @tag("mix")
    @task(6)
    def comment(self):
        req = random.choice(_seed["requests"])
        self.client.post(f"{V1}/onboardingRequests/{req['id']}/comments", json={"content": "load test comment"},
                         headers=_headers(req["owner"]), name="addComment")

    @tag("mix")
    @task(6)
    def upload_small(self):
        req = random.choice(_seed["requests"])
        body = {"id": req["extra"], "filename": "load.pdf", "content": domain.b64(PDF)}
        self.client.patch(f"{V1}/onboardingRequests/{req['id']}/documents", json=body,
                          headers=_headers(req["owner"]), name="uploadDocument")

    @tag("mix")
    @task(1)
    def fetch_eidas(self):
        eid = _seed["eidas"]
        self.client.post(f"{V1}/onboardingRequests/{eid['id']}/documents/{eid['doc']}/eidasAttributes",
                         headers=_headers(EIDAS_USER), name="fetchEidasAttributes")

    @tag("mix")
    @task(2)
    def lifecycle(self):
        """create, upload, submit, approve and delete one request (five timed writes)."""
        user = self.applicant
        org = f"{PREFIX}{uuid.uuid4().hex[:12]}"
        body = {"organization": org, "contactEmail": f"load-{uuid.uuid4().hex[:6]}@example.org",
                "participantType": {"value": "CONSUMER"}}
        with self.client.post(f"{TIER1}/onboardingRequests", json=body, headers=_headers(user),
                              name="createOnboardingRequest", catch_response=True) as resp:
            if resp.status_code != 201:
                resp.failure(f"create answered {resp.status_code}")
                return
            rid = resp.json()["id"]
        main = domain.document_id(domain.request_body(rid), "Main document")
        self.client.patch(f"{V1}/onboardingRequests/{rid}/documents",
                          json={"id": main, "filename": "main.pdf", "content": domain.b64(PDF)},
                          headers=_headers(user), name="uploadDocument")
        self.client.post(f"{V1}/onboardingRequests/{rid}/submit", headers=_headers(user), name="submit")
        deadline = time.time() + 30
        while time.time() < deadline and domain.status_of(rid) != "IN_REVIEW":
            time.sleep(0.5)
        self.client.post(f"{V1}/onboardingRequests/{rid}/approve", headers=_headers(NOTARY), name="approve")
        self.client.delete(f"{V1}/onboardingRequests/{rid}", headers=_headers(NOTARY), name="deleteOnboardingRequest")

    # ------------------------------------------------------------------ 10 MiB uploads (Q1)

    @tag("big")
    @task
    def upload_big(self):
        req = random.choice(_seed["requests"])
        body = {"id": req["extra"], "filename": "big.pdf", "content": domain.b64(BIG_PDF)}
        self.client.patch(f"{V1}/onboardingRequests/{req['id']}/documents", json=body,
                          headers=_headers(req["owner"]), name="uploadDocument10MiB")
