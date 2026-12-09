"""Set-up, the 10 MiB upload sample and clean-up of the load test, through the public API.

  python load/setup_load.py setup     -> reports/load-setup.json (ids the locustfile uses)
  python load/setup_load.py upload10  -> reports/load-upload10.json (Q1: 10 MiB upload sample)
  python load/setup_load.py cleanup   -> removes what setup created
"""
import json
import os
import statistics
import sys
import time
import uuid

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.dirname(HERE))

from obtest import domain  # noqa: E402
from obtest.http import call, expect  # noqa: E402

REPORTS = os.path.join(os.path.dirname(HERE), "reports")
SETUP = os.path.join(REPORTS, "load-setup.json")
PT = os.environ.get("LOAD_PARTICIPANT_TYPE", "INFRASTRUCTURE_PROVIDER")


class Ctx:
    def __init__(self, rid):
        self.rid = rid
        self.vars = {"RID": rid}
        self.users, self.owner = {}, {}
        self.cleanup_requests, self.cleanup_templates = [], []
        self.cleanup_mime_types, self.cleanup_mappings, self.cleanup_users = [], [], []
        self.api_base = None
        self.current_template = None
        self.response = self.json = None


def setup():
    ctx = Ctx("load" + uuid.uuid4().hex[:6])
    spec = {
        "documents": [
            {"name": "Statutes", "mandatory": True, "mime": "application/pdf", "type": "UPLOAD"},
            {"name": "Annex", "mandatory": False, "mime": "application/pdf", "type": "UPLOAD"},
            {"name": "Identity", "mandatory": False, "mime": "application/json", "type": "EIDAS"},
        ],
        "identityAttributes": 1,
        "timeframe": [10, "YEAR"],
    }
    tmpl = domain.create_template(ctx, "T", PT, spec)
    # the seed source: a request in a final state, created by the suite itself (lesson of run 2)
    domain.bring_to(ctx, "applicant2", "SEED", "REJECTED")
    # the work requests the write tasks use (one per applicant, IN_PROGRESS)
    domain.create_request(ctx, "applicant1", "W1")
    domain.create_request(ctx, "applicant2", "W2")
    domain.create_request(ctx, "eidas1", "E1")
    e1 = domain.get_request(ctx, "E1", "eidas1")
    eidas_doc = domain.find_document(e1, "Identity")["id"]
    w1 = domain.get_request(ctx, "W1")
    totals = {u: _total(ctx, u) for u in ("applicant1", "applicant2", "eidas1")}
    out = {
        "totalsBeforeSeed": totals,
        "tag": ctx.rid,
        "participantType": PT,
        "templateId": tmpl["id"],
        "seedSource": ctx.vars["SEED"]["id"],
        "work": {"applicant1": {"id": w1["id"], "doc": domain.find_document(w1, "Annex")["id"]},
                 "applicant2": {"id": ctx.vars["W2"]["id"],
                                "doc": domain.find_document(domain.get_request(ctx, "W2"), "Annex")["id"]}},
        "eidas": {"id": e1["id"], "doc": eidas_doc},
        "requests": ctx.cleanup_requests,
        "templates": ctx.cleanup_templates,
    }
    os.makedirs(REPORTS, exist_ok=True)
    with open(SETUP, "w") as fh:
        json.dump(out, fh, indent=2)
    print(out["seedSource"])


def _total(ctx, user):
    resp = expect(call(ctx, "GET", "/v1/onboardingRequests", user, params={"size": 1}, record=False), 200)
    return int(resp.json()["page"]["totalElements"])


def check():
    """After the seed: no test user owns a clone (D15 limit untouched, review SR-29)."""
    with open(SETUP) as fh:
        s = json.load(fh)
    ctx = Ctx(s["tag"])
    for user, before in s["totalsBeforeSeed"].items():
        after = _total(ctx, user)
        if after != before:
            print(f"seed check failed: {user} holds {after} requests, {before} before the seed", file=sys.stderr)
            sys.exit(1)
    total = int(expect(call(ctx, "GET", "/v1/onboardingRequests", "notary1", params={"size": 1},
                            record=False), 200).json()["page"]["totalElements"])
    print(f"seed check passed: {total} requests visible to the NOTARY")


def upload10(samples=int(os.environ.get("LOAD_UPLOAD10_SAMPLES", "10"))):
    """Q1: upload of a 10 MiB document at most 3 s (p95). Sequential sample, not part of the
    Q2 mix (Q2 excludes uploads above 1 MiB)."""
    with open(SETUP) as fh:
        s = json.load(fh)
    ctx = Ctx(s["tag"])
    data = b"%PDF-1.4\n" + b"0" * (10 * 1024 * 1024 - 9)
    content = domain.b64(data)
    times, errors = [], 0
    for i in range(samples):
        body = {"id": s["work"]["applicant1"]["doc"], "filename": f"big-{i}.pdf", "content": content}
        t0 = time.perf_counter()
        resp = call(ctx, "PATCH", f"/v1/onboardingRequests/{s['work']['applicant1']['id']}/documents",
                    "applicant1", body=body, record=False)
        times.append((time.perf_counter() - t0) * 1000)
        errors += resp.status_code != 200
    times.sort()

    def pct(p):
        return round(times[min(len(times) - 1, int(round(p / 100 * len(times) + 0.5)) - 1)], 1)

    out = {"upload_10MiB": {"count": samples, "failures": errors, "p50": pct(50), "p95": pct(95),
                            "p99": pct(99), "mean": round(statistics.mean(times), 1)}}
    with open(os.path.join(REPORTS, "load-upload10.json"), "w") as fh:
        json.dump(out, fh, indent=2)


def cleanup():
    if not os.path.exists(SETUP):
        return
    with open(SETUP) as fh:
        s = json.load(fh)
    ctx = Ctx(s["tag"])
    ctx.cleanup_requests = s["requests"]
    ctx.cleanup_templates = s["templates"]
    # requests the create and approve tasks may have left behind
    for r in domain.all_requests(ctx):
        if (r.get("organization") or "").startswith(f"Load {s['tag']}"):
            ctx.cleanup_requests.append(r["id"])
    domain.cleanup(ctx)


if __name__ == "__main__":
    {"setup": setup, "check": check, "upload10": upload10, "cleanup": cleanup}[sys.argv[1]]()
