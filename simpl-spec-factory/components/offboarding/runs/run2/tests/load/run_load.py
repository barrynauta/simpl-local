"""./run.sh load: checks (and if needed installs) the 10ad0000- stub mappings, runs Locust headless and writes
reports/load.json with p50, p95, p99 and the error rate per operation.
Environment: LOAD_DURATION (default 10m, for example 30s), LOAD_USERS (default 5, one request per second each)."""
import csv, json, os, subprocess, sys, time
import requests
HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
sys.path.insert(0, ROOT)
from lib import config  # noqa: E402

DURATION = os.environ.get("LOAD_DURATION", "10m")
USERS = os.environ.get("LOAD_USERS", "5")
TARGET_P95_MS = {"offboardParticipant": 3000, "confirmForcedOffboardingRequest": 3000, "getOffboarding": 300,
                 "listForcedOffboardingRequests": 300, "createForcedOffboardingRequest": 500,
                 "cancelForcedOffboardingRequest": 500}   # Q101

def seconds(d):
    n = float("".join(c for c in d if c.isdigit() or c == "."))
    return n * {"s": 1, "m": 60, "h": 3600}[d.strip()[-1]]

def probe():
    pid = "10ad0000-0000-4000-8000-000000000001"
    try:
        r = requests.get(f"{config.STUBS_URL}{config.IDP_PREFIX}/participants/{pid}", timeout=10)
        return r.status_code == 200 and r.json().get("status") == "ACTIVE"
    except Exception:
        return False

def install_fallback():
    """The stack ships these mappings (decision E102). If they are missing, post equal ones: any participant id
    starting with 10ad0000- is ACTIVE with one agent agent-default.example and no credential; the agent answers 0/0."""
    from lib.wire import stubs, agents, agent_credential_id
    cid = agent_credential_id("agent-default.example")
    base = config.IDP_PREFIX + "/participants/"
    part = ('{"id":"{{request.pathSegments.[4]}}","organization":"Load","tierOnePublicKey":"k","isAuthority":false,'
            '"creationTimestamp":"2026-01-01T10:00:00Z","updateTimestamp":"2026-01-01T10:00:00Z","status":"ACTIVE",'
            '"statusChangeTimestamp":"2026-01-01T10:00:00Z","participantRoles":["CONSUMER"],"applicantEmail":"load@acme.example",'
            '"agents":[{"credentialId":"%s","credentialStatus":"VALID","tier2Fqdn":"agent-default.example","registrationTimestamp":"2026-01-02T10:00:00Z"}]}' % cid)
    ms = [
     {"priority": 8, "request": {"method": "GET", "urlPathPattern": base + "10ad0000-[0-9a-f-]+"},
      "response": {"status": 200, "body": part, "headers": {"Content-Type": "application/json"}, "transformers": ["response-template"]}},
     {"priority": 8, "request": {"method": "PUT", "urlPathPattern": base + "10ad0000-[0-9a-f-]+/status"},
      "response": {"status": 200, "body": part.replace('"status":"ACTIVE"', '"status":"{{jsonPath request.body \'$.status\'}}"'),
                   "headers": {"Content-Type": "application/json"}, "transformers": ["response-template"]}},
     {"priority": 8, "request": {"method": "GET", "urlPathPattern": base + "10ad0000-[0-9a-f-]+/credentials"},
      "response": {"status": 200, "body": '{"page":0,"pageSize":100,"total":0,"renew":{"requested":false},"items":[]}',
                   "headers": {"Content-Type": "application/json"}}},
    ]
    for m in ms:
        m["metadata"] = {"owner": "load-fallback"}
        stubs.add(m)
    agents.add({"priority": 8, "metadata": {"owner": "load-fallback"},
                "request": {"method": "GET", "urlPath": "/contract/v1/activeContractSummary", "headers": {"Host": {"matches": "^agent-default.example(:\\d+)?$"}}},
                "response": {"status": 200, "headers": {"Content-Type": "application/json"},
                             "body": '{"agreements":0,"negotiations":0,"countedAt":"2026-12-01T10:00:00Z"}'}})

def main():
    os.makedirs(os.path.join(ROOT, "reports"), exist_ok=True)
    out = os.path.join(ROOT, "reports", "load.json")
    if not probe():
        print("default 10ad0000- mappings not found, installing equal ones")
        install_fallback()
        if not probe():
            json.dump({"error": "the 10ad0000- stub mappings are missing and could not be installed"}, open(out, "w"), indent=1)
            print("load setup failed"); return
    csvp = os.path.join(ROOT, "reports", "load")
    cmd = [sys.executable, "-m", "locust", "-f", os.path.join(HERE, "locustfile.py"), "--headless", "-u", USERS, "-r", USERS,
           "-t", DURATION, "--host", config.API_URL, "--csv", csvp, "--only-summary"]
    t0 = time.time()
    subprocess.run(cmd, cwd=ROOT)
    elapsed = time.time() - t0
    ops, total = {}, 0
    try:
        for row in csv.DictReader(open(csvp + "_stats.csv")):
            n = row["Name"]
            if n == "Aggregated":
                total = int(row["Request Count"]); continue
            cnt, fail = int(row["Request Count"]), int(row["Failure Count"])
            p95 = float(row["95%"] or 0)
            ops[n] = {"count": cnt, "failures": fail, "error_rate": (fail / cnt) if cnt else None,
                      "p50_ms": float(row["50%"] or 0), "p95_ms": p95, "p99_ms": float(row["99%"] or 0),
                      "target_p95_ms": TARGET_P95_MS.get(n), "p95_within_target": (p95 <= TARGET_P95_MS[n]) if n in TARGET_P95_MS else None}
    except FileNotFoundError:
        json.dump({"error": "locust wrote no statistics"}, open(out, "w"), indent=1); return
    rps = total / elapsed if elapsed else None
    json.dump({"duration": DURATION, "users": int(USERS), "requests": total, "requests_per_second": rps,
               "error_rate_target": 0.001, "operations": ops}, open(out, "w"), indent=1)
    print("wrote", out)

main()
