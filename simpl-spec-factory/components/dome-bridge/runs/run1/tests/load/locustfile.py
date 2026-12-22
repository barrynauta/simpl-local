"""Load test for Q1: searchDome p95 < 500 ms, every other operation p95 < 300 ms, 10 concurrent callers,
2 minutes, at least 20 searches per second, errors below 1 percent. DOME is the stack's own stub
(it must answer in at most 100 ms). Nine users search; one user runs the management operations.
Each request is named after its operationId. Results: reports/load.json.
"""
import json
import sys
import time
import uuid
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent.parent / "lib"))

import requests
from locust import HttpUser, constant_throughput, events, task

import config
import api

RUN = uuid.uuid4().hex[:8]
SEARCHES_PER_SECOND = 20
MIN_SAMPLES = 20      # below this a p95 is no verdict
APART = {"deleteDiscoveryConfiguration": [], "createDiscoveryConfiguration": []}
APART_ERRORS = []


class Base(HttpUser):
    abstract = True
    host = config.API_URL

    def op(self, name, method, path, user="fm", body=None, etag=None, expect=(200,), ctype=None):
        headers = {"Authorization": f"Bearer {token(user)}"}
        if etag:
            headers["If-Match"] = etag
        data = None
        if body is not None:
            data = json.dumps(body)
            headers["Content-Type"] = ctype or ("application/merge-patch+json" if method == "PATCH"
                                                else "application/json")
        with self.client.request(method, config.API_URL + path, name=name, headers=headers, data=data,
                                 catch_response=True) as r:
            if r.status_code in expect:
                r.success()
            else:
                r.failure(f"{r.status_code} {r.text[:200]}")
            return r


_cache = {}


def token(user):
    """A fresh token after 100 seconds, so none outlives its lifetime in the run."""
    value, at = _cache.get(user, (None, 0))
    if time.time() - at > 100:
        value = api.token(config.USERS[user], fresh=True)
        _cache[user] = (value, time.time())
    return value


class Searcher(Base):
    weight = 9
    wait_time = constant_throughput((SEARCHES_PER_SECOND * 1.15) / 9)

    @task
    def search(self):
        self.op("searchDome", "POST", "/searches", "qma", body={"text": "translation"})


class Manager(Base):
    fixed_count = 1
    wait_time = constant_throughput(0.5)

    def on_start(self):
        self.n = 0

    def onboarding(self):
        return self.op("getOnboarding", "GET", "/onboarding")

    def etag(self):
        return self.onboarding().headers.get("ETag")

    def wait_state(self, path, user, name, states):
        for _ in range(60):
            r = self.op(name, "GET", path, user)
            if r.status_code == 200 and r.json()["state"] in states:
                return r
            time.sleep(0.5)
        return None

    def connect(self):
        """One pass over the onboarding operations."""
        profile = {"displayName": "Load Data Space", "contactEmail": "load@energy-space.example",
                   "environment": "sandbox"}
        r = self.client.get(config.API_URL + "/onboarding", name="setup",
                            headers={"Authorization": f"Bearer {token('fm')}"})
        state = r.json()["state"] if r.status_code == 200 else None
        if state in ("CONNECTED", "APPROVED"):
            self.op("deactivateOnboarding", "POST", "/onboarding/deactivation", etag=r.headers["ETag"],
                    expect=(202,))
            self.wait_state("/onboarding", "fm", "getOnboarding", ("DEACTIVATED",))
        elif state in ("REQUESTED", "CLARIFICATION_REQUESTED"):
            self.op("withdrawOnboardingRequest", "POST", "/onboarding/withdrawal", etag=r.headers["ETag"])
        self.op("requestOnboarding", "POST", "/onboarding", body=profile, expect=(201,))
        self.op("recordOnboardingDecision", "POST", "/onboarding/decision",
                body={"decision": "CLARIFICATION_REQUESTED"}, etag=self.etag())
        self.op("prepareOnboardingCorrection", "POST", "/onboarding/correction", body={"message": "answer"})
        self.op("withdrawOnboardingRequest", "POST", "/onboarding/withdrawal", etag=self.etag())
        self.op("requestOnboarding", "POST", "/onboarding", body=profile, expect=(201,))
        self.op("recordOnboardingDecision", "POST", "/onboarding/decision",
                body={"decision": "APPROVED"}, etag=self.etag())
        self.op("putPublicationConnection", "PUT", "/onboarding/publicationConnection",
                body={"credentialsSecretRef": "dome-credentials"}, etag=self.etag())

    @task
    def manage(self):
        self.n += 1
        if self.n % 3 == 1:
            api.write_secret("dome-credentials", {"clientId": f"load-{RUN}", "clientSecret": "load-secret",
                                                  "accessToken": "load-token"})
            self.connect()
        self.op("listDomeEnvironments", "GET", "/domeEnvironments")
        c = self.op("getDiscoveryConfiguration", "GET", "/discoveryConfiguration")
        self.op("putDiscoveryConfiguration", "PUT", "/discoveryConfiguration", body={"environment": "sandbox"},
                etag=c.headers.get("ETag"))
        self.op("getSearchScopeStatus", "GET", "/searchScope", "qma")
        self.onboarding()
        self.op("patchOnboardingProfile", "PATCH", "/onboarding/profile",
                body={"displayName": f"Load Data Space {self.n}"}, etag=self.etag())
        self.op("recordProfileDecision", "POST", "/onboarding/profileDecision", body={"decision": "REFUSED"},
                etag=self.etag())
        if self.n % 3 == 0:  # about 10 offering orders a minute (Q4)
            sid = f"load-{RUN}-{self.n}"
            desc = {"name": f"AI Service {sid}", "description": "Load test service"}
            self.op("publishOffering", "POST", "/offerings", "publisher", expect=(202,),
                    body={"aiServiceId": sid, "aiServiceVersion": "1.0", "description": desc})
            path = f"/offerings/{sid}"
            if self.wait_state(path, "publisher", "getOffering", ("PUBLISHED",)):
                self.op("alignOffering", "PUT", path, "publisher", expect=(202,),
                        body={"aiServiceVersion": "1.1", "description": desc})
                if self.wait_state(path, "publisher", "getOffering", ("PUBLISHED",)):
                    self.op("withdrawOffering", "DELETE", path, "publisher", expect=(202,))


@events.test_start.add_listener
def prepare(environment, **_):
    headers = {"Authorization": f"Bearer {token('fm')}"}
    url = config.API_URL + "/discoveryConfiguration"
    if requests.get(url, headers=headers, timeout=20).status_code == 404:
        requests.put(url, headers=headers, json={"environment": "sandbox"}, timeout=20).raise_for_status()
    measure_apart(url, headers)


def measure_apart(url, headers):
    """Remove and create are timed before the search load: without a configuration searches answer 409."""
    def timed(name, expected, send):
        started = time.time()
        r = send()
        APART[name].append((time.time() - started) * 1000)
        if r.status_code != expected:
            APART_ERRORS.append(f"{name}: {r.status_code} {r.text[:200]}")

    for _ in range(MIN_SAMPLES):
        tag = requests.get(url, headers=headers, timeout=20).headers.get("ETag")
        timed("deleteDiscoveryConfiguration", 204,
              lambda: requests.delete(url, headers=dict(headers, **{"If-Match": tag or ""}), timeout=20))
        timed("createDiscoveryConfiguration", 201,
              lambda: requests.put(url, headers=headers, json={"environment": "sandbox"}, timeout=20))


@events.quitting.add_listener
def report(environment, **_):
    out = {"operations": {}, "targets": {"searchDome_p95_ms": 500, "other_p95_ms": 300,
                                         "searches_per_second": SEARCHES_PER_SECOND, "error_rate": 0.01}}
    for (name, _method), s in environment.stats.entries.items():
        if name == "setup":
            continue
        out["operations"][name] = {
            "requests": s.num_requests, "p50": s.get_response_time_percentile(0.5),
            "p95": s.get_response_time_percentile(0.95), "p99": s.get_response_time_percentile(0.99),
            "error_rate": s.fail_ratio, "requests_per_second": s.total_rps}
    for name, times in APART.items():
        times = sorted(times)
        if times:
            out["operations"][name] = {"requests": len(times), "p95": times[max(0, int(len(times) * 0.95) - 1)],
                                       "measured": "one caller, before the search load"}
    search = out["operations"].get("searchDome", {})
    others = {n: o for n, o in out["operations"].items() if n != "searchDome"}
    out["p95_not_judged"] = sorted(n for n, o in others.items() if o["requests"] < MIN_SAMPLES)
    out["targets_met"] = bool(search) and search["p95"] < 500 and search["requests_per_second"] >= 20 \
        and all(o["p95"] < 300 for o in others.values() if o["requests"] >= MIN_SAMPLES) \
        and environment.stats.total.fail_ratio < 0.01 and not APART_ERRORS
    out["errors"] = ([str(e.error) for e in environment.stats.errors.values()] + APART_ERRORS)[:30]
    reports = Path(__file__).parent.parent / "reports"
    reports.mkdir(exist_ok=True)
    (reports / "load.json").write_text(json.dumps(out, indent=1))
