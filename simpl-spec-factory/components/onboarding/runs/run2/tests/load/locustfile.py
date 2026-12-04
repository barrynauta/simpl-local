"""Load test for the quality targets Q1, Q2, Q3 and Q5 (NFR-03, NFR-12, NFR-13).

One task per operation a target names:
  Q1 reads ............ get_request, list_requests (page of 50), get_document
  Q1 writes ........... add_comment, upload_document (100 KiB), patch_expiration
  Q1 dependency calls . create_request, approve, fetch_eidas_attributes
  Q1 upload ........... upload_10mib (user class BigUploadUser, run separately)

ThroughputUser runs the Q2 mix: 80 percent reads, 20 percent writes, no upload above
1 MiB, at a constant rate per user (50 users at 0.4 requests per second = 20 rps,
Q5 design load). The report reports/load.json holds p50, p95, p99 and the error rate
per operation, with the Q1 limit and a pass flag. Configuration only by environment
variables (same names as the behave suite)."""
import base64
import json
import os
import random
import threading
import time
import uuid

import sys

import requests
from locust import HttpUser, between, constant_throughput, events, tag, task  # noqa: F401

API_URL = os.environ.get("API_URL", "http://localhost:8396").rstrip("/")
TOKEN_URL = os.environ.get("TOKEN_URL", "http://localhost:8393/realms/simpl/protocol/openid-connect/token")
TOKEN_CLIENT = os.environ.get("TOKEN_CLIENT", "onboarding-tests")
TOKEN_CLIENT_SECRET = os.environ.get("TOKEN_CLIENT_SECRET")
PASSWORD_SUFFIX = os.environ.get("TEST_PASSWORD_SUFFIX", "-pw")
REPORT = os.environ.get("LOAD_REPORT", os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
                                                     "reports", "load.json"))
STUBS_URL = os.environ.get("STUBS_URL", "http://localhost:8390").rstrip("/")
PLAIN_TYPE = "CONSUMER"
EIDAS_TYPE = "INFRASTRUCTURE_PROVIDER"
STUB_DELAY_MS = 100          # Q1: stubs answer in 100 ms
POOL_SIZE = int(os.environ.get("LOAD_POOL_SIZE", "9"))   # D15: at most 10 requests per applicant
Q2_RPS = 20.0
Q2_SECONDS = 600
Q2_RPS_TOLERANCE = 0.98      # constant_throughput needs a few seconds to ramp up

# The shared suite library configures the templates the way the behave suite does.
sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
from lib import domain as suite_domain  # noqa: E402

# Q1 limits in milliseconds per operation (p95).
LIMITS = {
    "get_request": 300, "list_requests": 300, "get_document": 300,
    "add_comment": 500, "upload_document": 500, "patch_expiration": 500,
    "create_request": 1500, "approve": 1500, "fetch_eidas_attributes": 1500,
    "upload_10mib": 3000,
}
ERROR_RATE_LIMIT = 0.001

PDF_SMALL = b"%PDF-1.4\n%" + b"0" * (100 * 1024)


# ---------------------------------------------------------------- tokens

class _Tokens:
    def __init__(self):
        self.lock = threading.Lock()
        self.cache = {}

    def get(self, user):
        with self.lock:
            tok, exp = self.cache.get(user, (None, 0))
            if tok and exp > time.time() + 30:
                return tok
            data = {"grant_type": "password", "client_id": TOKEN_CLIENT, "username": user,
                    "password": user + PASSWORD_SUFFIX, "scope": "openid"}
            if TOKEN_CLIENT_SECRET:
                data["client_secret"] = TOKEN_CLIENT_SECRET
            resp = requests.post(TOKEN_URL, data=data, timeout=30)
            resp.raise_for_status()
            body = resp.json()
            self.cache[user] = (body["access_token"], time.time() + int(body.get("expires_in", 60)))
            return body["access_token"]

    def forget(self, user):
        with self.lock:
            self.cache.pop(user, None)


TOKENS = _Tokens()


def _h(user):
    return {"Authorization": "Bearer " + TOKENS.get(user), "Accept": "application/json"}


def _direct(method, path, user, body=None):
    resp = requests.request(method, API_URL + path, headers=_h(user), json=body, timeout=60)
    return resp


# ---------------------------------------------------------------- shared fixtures

class Shared:
    """Requests the load users work on, created once per run through the API and
    deleted again when the run stops. Each Locust user gets its own open request and
    its own IN_REVIEW request (round robin over a pool of POOL_SIZE per applicant), so
    non-additive writes rarely meet on one request (Q-15 is open)."""
    lock = threading.Lock()
    ready = False
    error = None
    open_pool = []           # [(request id, Document A id)] of applicant1, IN_PROGRESS
    review_pool = []         # request ids of applicant2, IN_REVIEW
    eidas_request = None     # eidas1, IN_PROGRESS, eIDAS template
    eidas_doc = None
    ids = []
    created = []             # (request id, owner) to delete at stop
    stub_settings = None
    counter = 0

    @classmethod
    def setup(cls):
        with cls.lock:
            if cls.ready or cls.error:
                if cls.error:
                    raise RuntimeError(cls.error)
                return
            try:
                cls._setup()
                cls.ready = True
            except Exception as exc:  # noqa: BLE001 - reported, and the run fails
                cls.error = "load setup failed: %s" % exc
                raise

    @classmethod
    def _setup(cls):
        run = uuid.uuid4().hex[:8]
        # Templates as the load test needs them, whatever the behave suite left (D21).
        for ptype, docs in ((PLAIN_TYPE, {"Document A": True}),
                            (EIDAS_TYPE, {"Document A": True, "eIDAS Document": False})):
            tpl = suite_domain.configure_template(ptype, docs)
            suite_domain.deactivate_rules(tpl["id"])
        # Q1: every stub answers after 100 ms (WireMock global fixed delay), restored at stop.
        cls.stub_settings = requests.get(STUBS_URL + "/__admin/settings", timeout=30).json()
        settings = dict(cls.stub_settings.get("settings") or {})
        settings["fixedDelay"] = STUB_DELAY_MS
        requests.post(STUBS_URL + "/__admin/settings", json=settings, timeout=30).raise_for_status()
        for i in range(POOL_SIZE):
            rid, doc = _make_request("applicant1", PLAIN_TYPE, "Load open %s %d" % (run, i), "Document A")
            cls.open_pool.append((rid, doc))
            rid, doc = _make_request("applicant2", PLAIN_TYPE, "Load review %s %d" % (run, i), "Document A")
            _upload("applicant2", rid, doc, PDF_SMALL)
            resp = _direct("POST", "/v1/onboardingRequests/%s/submit" % rid, "applicant2")
            if resp.status_code != 200:
                raise RuntimeError("submit answered %s" % resp.status_code)
            cls.review_pool.append(rid)
        cls.eidas_request, cls.eidas_doc = _make_request("eidas1", EIDAS_TYPE, "Load eidas " + run, "eIDAS Document")
        resp = _direct("GET", "/v1/onboardingRequests?size=100", "notary1")
        cls.ids = [r["id"] for r in (resp.json().get("content") or [])] or list(cls.review_pool)

    @classmethod
    def slot(cls):
        with cls.lock:
            i = cls.counter
            cls.counter += 1
        return cls.open_pool[i % len(cls.open_pool)], cls.review_pool[i % len(cls.review_pool)]

    @classmethod
    def teardown(cls):
        for rid, owner in list(cls.created):
            try:
                suite_domain.delete_request_any(rid, owner)
            except Exception:  # noqa: BLE001 - cleanup goes on
                pass
        cls.created = []
        if cls.stub_settings is not None:
            requests.post(STUBS_URL + "/__admin/settings", json=cls.stub_settings.get("settings") or {}, timeout=30)
            cls.stub_settings = None


def _make_request(user, ptype, org, doc_name):
    resp = _direct("POST", "/tier1/v2/onboardingRequests", user,
                   {"organization": org, "contactEmail": "load@example.org", "participantType": {"value": ptype}})
    if resp.status_code != 201:
        raise RuntimeError("load setup: create as %s answered %s %s" % (user, resp.status_code, resp.text[:200]))
    TOKENS.forget(user)
    body = resp.json()
    Shared.created.append((body["id"], user))
    doc = next((d["id"] for d in body.get("documents") or []
                if (d.get("documentTemplate") or {}).get("name") == doc_name), None)
    return body["id"], doc


def _upload(user, rid, doc, data):
    return _direct("PATCH", "/v1/onboardingRequests/%s/documents" % rid, user,
                   {"id": doc, "filename": "load.pdf", "content": base64.b64encode(data).decode()})


# ---------------------------------------------------------------- users

class ThroughputUser(HttpUser):
    """Q2 mix at the Q5 design load: run with -u 50; 0.4 tasks per second each."""
    host = API_URL
    wait_time = constant_throughput(0.4)

    def on_start(self):
        Shared.setup()
        (self.open_request, self.open_doc), self.review_request = Shared.slot()

    def _get(self, path, name, user):
        with self.client.get(path, headers=_h(user), name=name, catch_response=True) as resp:
            if resp.status_code != 200:
                resp.failure("status %s" % resp.status_code)

    # reads: 80 percent (weights 40 + 25 + 15)
    @task(40)
    def get_request(self):
        rid = random.choice(Shared.ids)
        self._get("/v1/onboardingRequests/" + rid, "get_request", "notary1")

    @task(25)
    def list_requests(self):
        self._get("/v1/onboardingRequests?size=50&page=%d" % random.randint(0, 20), "list_requests", "notary1")

    @task(15)
    def get_document(self):
        self._get("/v1/onboardingRequests/%s/documents/%s" % (self.open_request, self.open_doc),
                  "get_document", "applicant1")

    # writes: 20 percent (weights 8 + 6 + 3 + 1 + 1 + 1)
    @task(8)
    def add_comment(self):
        with self.client.post("/v1/onboardingRequests/%s/comments" % self.open_request,
                              headers=_h("applicant1"), json={"content": "Load comment %s" % uuid.uuid4().hex[:6]},
                              name="add_comment", catch_response=True) as resp:
            if resp.status_code != 200:
                resp.failure("status %s" % resp.status_code)

    @task(6)
    def upload_document(self):
        body = {"id": self.open_doc, "filename": "load.pdf", "content": base64.b64encode(PDF_SMALL).decode()}
        with self.client.patch("/v1/onboardingRequests/%s/documents" % self.open_request,
                               headers=_h("applicant1"), json=body, name="upload_document",
                               catch_response=True) as resp:
            if resp.status_code != 200:
                resp.failure("status %s" % resp.status_code)

    @task(3)
    def patch_expiration(self):
        with self.client.patch("/v1/onboardingRequests/" + self.review_request, headers=_h("notary1"),
                               json={"expirationTimeframe": random.randint(500, 1000), "expirationTimeframeTimeUnit": "DAY"},
                               name="patch_expiration", catch_response=True) as resp:
            if resp.status_code != 200:
                resp.failure("status %s" % resp.status_code)

    @task(1)
    def create_request(self):
        """Create (Users and Roles and Keycloak calls), then delete again to stay within
        the limit of 10 requests per applicant (D15); only the create is measured. The
        create and approve tasks use newuser2 and newuser1 so they never compete with
        the long-lived requests of applicant1, applicant2 and eidas1 for that limit."""
        org = "Load create %s" % uuid.uuid4().hex
        with self.client.post("/tier1/v2/onboardingRequests", headers=_h("newuser2"),
                              json={"organization": org, "contactEmail": "load@example.org",
                                    "participantType": {"value": PLAIN_TYPE}},
                              name="create_request", catch_response=True) as resp:
            if resp.status_code != 201:
                resp.failure("status %s" % resp.status_code)
                return
            rid = resp.json()["id"]
        TOKENS.forget("newuser2")
        _direct("DELETE", "/v1/onboardingRequests/" + rid, "newuser2")

    @task(1)
    def approve(self):
        """Prepare a request IN_REVIEW outside the measurement, then approve it
        (Identity Provider and Security Attributes Provider calls); the approved
        request is deleted by the NOTARY afterwards."""
        rid, doc = _make_request("newuser1", PLAIN_TYPE, "Load approve %s" % uuid.uuid4().hex, "Document A")
        _upload("newuser1", rid, doc, PDF_SMALL)
        _direct("POST", "/v1/onboardingRequests/%s/submit" % rid, "newuser1")
        with self.client.post("/v1/onboardingRequests/%s/approve" % rid, headers=_h("notary1"),
                              name="approve", catch_response=True) as resp:
            if resp.status_code != 200:
                resp.failure("status %s" % resp.status_code)
        _direct("DELETE", "/v1/onboardingRequests/" + rid, "notary1")

    @task(1)
    def fetch_eidas_attributes(self):
        with self.client.post("/v1/onboardingRequests/%s/documents/%s/eidasAttributes"
                              % (Shared.eidas_request, Shared.eidas_doc), headers=_h("eidas1"),
                              name="fetch_eidas_attributes", catch_response=True) as resp:
            if resp.status_code != 204:
                resp.failure("status %s" % resp.status_code)


class BigUploadUser(HttpUser):
    """Q1 upload target: a 10 MiB document within 3 s. Run alone with -u 1."""
    host = API_URL
    wait_time = between(1, 2)
    fixed_count = 1

    def on_start(self):
        Shared.setup()
        (self.open_request, self.open_doc), _ = Shared.slot()
        self.data = base64.b64encode(b"%PDF-1.4\n%" + b"0" * (10 * 1024 * 1024 - 10)).decode()

    @task
    def upload_10mib(self):
        body = {"id": self.open_doc, "filename": "big.pdf", "content": self.data}
        with self.client.patch("/v1/onboardingRequests/%s/documents" % self.open_request,
                               headers=_h("applicant1"), json=body, name="upload_10mib",
                               catch_response=True) as resp:
            if resp.status_code != 200:
                resp.failure("status %s" % resp.status_code)


# ---------------------------------------------------------------- report

THROUGHPUT_OPS = ["get_request", "list_requests", "get_document", "add_comment", "upload_document",
                  "patch_expiration", "create_request", "approve", "fetch_eidas_attributes"]
BIG_OPS = ["upload_10mib"]


@events.test_start.add_listener
def note_start(environment, **_kwargs):
    environment.load_started = time.time()


@events.test_stop.add_listener
def write_report(environment, **_kwargs):
    try:
        _write_report(environment)
    finally:
        Shared.teardown()


def _write_report(environment):
    report = {}
    if os.path.exists(REPORT):
        try:
            with open(REPORT) as fh:
                report = json.load(fh)
        except ValueError:
            report = {}
    classes = [c.__name__ for c in (environment.user_classes or [])]
    expected = (THROUGHPUT_OPS if "ThroughputUser" in classes else []) + (BIG_OPS if "BigUploadUser" in classes else [])
    ops = report.setdefault("operations", {})
    seen = set()
    for entry in environment.stats.entries.values():
        name = entry.name
        n = entry.num_requests
        if n == 0:
            continue
        seen.add(name)
        p95 = entry.get_response_time_percentile(0.95)
        err = entry.num_failures / float(n)
        limit = LIMITS.get(name)
        ops[name] = {
            "requests": n,
            "p50_ms": entry.get_response_time_percentile(0.5),
            "p95_ms": p95,
            "p99_ms": entry.get_response_time_percentile(0.99),
            "error_rate": round(err, 5),
            "p95_limit_ms": limit,
            "pass": (limit is None or p95 <= limit) and err < ERROR_RATE_LIMIT,
        }
    # An operation without samples is a failed measurement, not a pass.
    for name in expected:
        if name not in seen:
            ops[name] = {"requests": 0, "p95_limit_ms": LIMITS.get(name), "pass": False,
                         "reason": "no samples in this run"}
    total = environment.stats.total
    seconds = time.time() - getattr(environment, "load_started", time.time())
    run = {
        "user_classes": classes,
        "users": environment.runner.user_count if environment.runner else None,
        "requests": total.num_requests,
        "seconds": round(seconds, 1),
        "rps": round(total.total_rps, 2) if total.num_requests else 0,
        "error_rate": round(total.num_failures / float(total.num_requests), 5) if total.num_requests else None,
        "setup_error": Shared.error,
    }
    if "ThroughputUser" in classes:
        run["q2_pass"] = (Shared.error is None and seconds >= Q2_SECONDS * 0.99
                          and run["rps"] >= Q2_RPS * Q2_RPS_TOLERANCE
                          and run["error_rate"] is not None and run["error_rate"] < ERROR_RATE_LIMIT)
    report.setdefault("runs", []).append(run)
    report["targets"] = {"Q1": "p95 per operation within p95_limit_ms, error rate below 0.1 percent, "
                               "stubs delayed 100 ms, 10,000 requests seeded",
                         "Q2": "at least 20 rps (2 percent ramp-up tolerance) for 10 minutes, 80 percent reads, "
                               "error rate below 0.1 percent, on one replica",
                         "Q5": "50 concurrent users"}
    report["pass"] = (all(o.get("pass") for o in ops.values())
                      and all(r.get("setup_error") is None and r.get("q2_pass", True) for r in report["runs"]))
    os.makedirs(os.path.dirname(REPORT), exist_ok=True)
    with open(REPORT, "w") as fh:
        json.dump(report, fh, indent=2)
