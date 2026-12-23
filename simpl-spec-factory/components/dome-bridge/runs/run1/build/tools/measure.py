"""Measures Q1: response times and throughput with 10 concurrent callers. Standard library only.

Usage: python3 -I tools/measure.py [seconds, default 120]   (the stack runs; discovery and onboarding are set up here)
"""
import http.client
import json
import sys
import threading
import time
import urllib.parse
import urllib.request

SECONDS = int(sys.argv[1]) if len(sys.argv) > 1 else 120
CALLERS, BASE = 10, "/domeBridge/v1"
results, lock = [], threading.Lock()


def post(url, data, headers=None, method="POST"):
    request = urllib.request.Request(url, data, headers or {}, method=method)
    with urllib.request.urlopen(request, timeout=20) as answer:
        return answer.read()


def token(user):
    form = urllib.parse.urlencode(
        {"grant_type": "password", "client_id": "dome-tests", "username": user, "password": user + "-pw"})
    url = "http://localhost:8693/realms/simpl/protocol/openid-connect/token"
    return json.loads(post(url, form.encode()))["access_token"]


def call(connection, bearer, operation, method, path, body=None, headers=None):
    sent = {"Authorization": "Bearer " + bearer, **(headers or {})}
    if body is not None:
        sent["Content-Type"] = "application/merge-patch+json" if method == "PATCH" else "application/json"
    start = time.perf_counter()
    connection.request(method, BASE + path, json.dumps(body) if body is not None else None, sent)
    answer = connection.getresponse()
    text = answer.read()
    with lock:
        results.append((operation, time.perf_counter() - start, answer.status))
    return answer, json.loads(text) if text else None


PROFILE = {"environment": "sandbox", "displayName": "Energy data space", "contactEmail": "fm@example.test"}
CONNECTION = {"credentialsSecretRef": "measure-credentials"}


def write_secret():
    post("http://localhost:8692/v1/secret/data/dome-bridge/measure-credentials",
         b'{"data":{"clientId":"energy-ds","clientSecret":"measure"}}', {"X-Vault-Token": "root"})


def set_up(fm):
    connection = http.client.HTTPConnection("localhost", 8696, timeout=20)
    answer, _ = call(connection, fm, "setup", "GET", "/discoveryConfiguration")
    match = {"If-Match": answer.getheader("ETag")} if answer.status == 200 else {}
    call(connection, fm, "setup", "PUT", "/discoveryConfiguration", {"environment": "sandbox"}, match)
    answer, body = call(connection, fm, "setup", "GET", "/onboarding")
    if answer.status == 200 and body["state"] == "CONNECTED":
        return
    write_secret()
    answer, _ = call(connection, fm, "setup", "POST", "/onboarding", PROFILE)
    answer, _ = call(connection, fm, "setup", "POST", "/onboarding/decision", {"decision": "APPROVED"},
                     {"If-Match": answer.getheader("ETag")})
    answer, body = call(connection, fm, "setup", "PUT", "/onboarding/publicationConnection",
                        CONNECTION, {"If-Match": answer.getheader("ETag")})
    if answer.status != 200:
        sys.exit(f"No connection: {body}")


def walk(tokens, service):
    """Goes once through every operation, except the search and the removal of the discovery configuration."""
    connection = http.client.HTTPConnection("localhost", 8696, timeout=20)
    fm, publisher = tokens["fm1"], tokens["publisher1"]

    def step(bearer, operation, method, path, body=None, version=None):
        answer, content = call(connection, bearer, operation, method, path, body,
                               {"If-Match": version} if version else None)
        return answer.getheader("ETag"), content

    def wait(bearer, operation, path, state):
        for _ in range(100):
            version, content = step(bearer, operation, "GET", path)
            if content.get("state") == state:
                return version
            time.sleep(0.2)
        sys.exit(f"{path} did not become {state}")

    offering, note = "/offerings/" + service, {"decision": "APPROVED"}
    description = {"name": service, "description": "Made up", "category": "AI"}
    step(fm, "listDomeEnvironments", "GET", "/domeEnvironments")
    version, _ = step(fm, "getDiscoveryConfiguration", "GET", "/discoveryConfiguration")
    step(fm, "putDiscoveryConfiguration", "PUT", "/discoveryConfiguration", {"environment": "sandbox"}, version)
    step(tokens["qma1"], "getSearchScopeStatus", "GET", "/searchScope")
    step(publisher, "publishOffering", "POST", "/offerings",
         {"aiServiceId": service, "aiServiceVersion": "1.0", "description": description})
    wait(publisher, "getOffering", offering, "PUBLISHED")
    step(publisher, "alignOffering", "PUT", offering, {"aiServiceVersion": "1.1", "description": description})
    wait(publisher, "getOffering", offering, "PUBLISHED")
    step(publisher, "withdrawOffering", "DELETE", offering)
    wait(publisher, "getOffering", offering, "WITHDRAWN")
    version, _ = step(fm, "getOnboarding", "GET", "/onboarding")
    version, _ = step(fm, "patchOnboardingProfile", "PATCH", "/onboarding/profile", {"displayName": service}, version)
    step(fm, "recordProfileDecision", "POST", "/onboarding/profileDecision", {"decision": "CONFIRMED"}, version)
    step(fm, "deactivateOnboarding", "POST", "/onboarding/deactivation", None, wait(fm, "getOnboarding", "/onboarding", "CONNECTED"))
    wait(fm, "getOnboarding", "/onboarding", "DEACTIVATED")
    version, _ = step(fm, "requestOnboarding", "POST", "/onboarding", PROFILE)
    step(fm, "withdrawOnboardingRequest", "POST", "/onboarding/withdrawal", None, version)
    version, _ = step(fm, "requestOnboarding", "POST", "/onboarding", PROFILE)
    version, _ = step(fm, "recordOnboardingDecision", "POST", "/onboarding/decision",
                      {"decision": "CLARIFICATION_REQUESTED"}, version)
    step(fm, "prepareOnboardingCorrection", "POST", "/onboarding/correction", {"message": "Here it is"})
    version, _ = step(fm, "recordOnboardingDecision", "POST", "/onboarding/decision", note, version)
    write_secret()
    step(fm, "putPublicationConnection", "PUT", "/onboarding/publicationConnection", CONNECTION, version)


def caller(number, tokens, end):
    """Nine callers search; one goes through the other operations."""
    connection = http.client.HTTPConnection("localhost", 8696, timeout=20)
    turn = 0
    while time.time() < end:
        turn += 1
        if number > 0:
            call(connection, tokens["qma1"], "searchDome", "POST", "/searches", {"text": "translation"})
        else:
            walk(tokens, f"measure-{int(end)}-{turn}")


tokens = {user: token(user) for user in ("fm1", "qma1", "publisher1")}
set_up(tokens["fm1"])
post("http://localhost:8690/__admin/stub/faults",
     json.dumps({"operation": "search", "count": -1, "delayMs": 90}).encode(), {"Content-Type": "application/json"})
try:
    end = time.time() + SECONDS
    threads = [threading.Thread(target=caller, args=(n, tokens, end)) for n in range(CALLERS)]
    [t.start() for t in threads]
    [t.join() for t in threads]
finally:
    post("http://localhost:8690/__admin/stub/faults", None, method="DELETE")

# Without a configuration the searches would fail, so its removal is measured afterwards.
connection = http.client.HTTPConnection("localhost", 8696, timeout=20)
for _ in range(20):
    version = call(connection, tokens["fm1"], "setup", "GET", "/discoveryConfiguration")[0].getheader("ETag")
    call(connection, tokens["fm1"], "deleteDiscoveryConfiguration", "DELETE", "/discoveryConfiguration", None,
         {"If-Match": version})
    call(connection, tokens["fm1"], "setup", "PUT", "/discoveryConfiguration", {"environment": "sandbox"})

measured = [r for r in results if r[0] != "setup"]
print(f"{SECONDS} s, {CALLERS} callers, the DOME stub answers a search after 90 ms")
print("| Operation | Calls | per second | p50 ms | p95 ms | max ms | errors |\n|---|---|---|---|---|---|---|")
for operation in sorted({r[0] for r in measured}):
    times = sorted(r[1] * 1000 for r in measured if r[0] == operation)
    errors = sum(1 for r in measured if r[0] == operation and r[2] >= 400)
    print(f"| {operation} | {len(times)} | {len(times) / SECONDS:.1f} | {times[len(times) // 2]:.0f} | "
          f"{times[int(len(times) * .95)]:.0f} | {times[-1]:.0f} | {errors} |")
