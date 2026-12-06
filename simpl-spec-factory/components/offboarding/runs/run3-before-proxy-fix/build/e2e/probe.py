"""Own end-to-end probe of the running stack: error paths and the forced flow (not the step 50 suite)."""
import json, sys, time, uuid, requests

API = "http://localhost:8486"; STUBS = "http://localhost:8480"; AGENTS = "http://localhost:8481"
TOK = "http://localhost:8483/realms/%s/protocol/openid-connect/token"
fails = []

def token(user, client="offboarding-tests", realm="simpl"):
    r = requests.post(TOK % realm, data={"grant_type": "password", "client_id": client, "username": user, "password": user + "-pw"})
    return r.json()["access_token"]

def check(name, cond, info=""):
    print(("PASS " if cond else "FAIL ") + name + ("" if cond else " " + str(info)[:300]))
    if not cond: fails.append(name)

def stub(method, url, status, body=None, priority=5, extra=None):
    m = {"request": {"method": method, "url" if "?" in url else "urlPath": url}, "response": {"status": status}, "priority": priority}
    if body is not None:
        m["response"]["jsonBody"] = body; m["response"]["headers"] = {"Content-Type": "application/json"}
    if extra: m["request"].update(extra)
    requests.post(STUBS + "/__admin/mappings", json=m).raise_for_status()

def participant(pid, agents, roles=("CONSUMER",), status="ACTIVE", email="legal@acme.example"):
    stub("GET", "/idp/tier1/v2/participants/" + pid, 200, {"id": pid, "organization": "ACME Corp", "tierOnePublicKey": "k",
        "applicantEmail": email, "isAuthority": False, "status": status, "statusChangeTimestamp": "2026-12-01T00:00:00Z",
        "participantRoles": list(roles), "agents": agents, "creationTimestamp": "2026-01-01T00:00:00Z", "updateTimestamp": "2026-01-01T00:00:00Z"})

def creds(pid, items_by_status):
    for st in ("VALID", "SUSPENDED", "REVOKED", "EXPIRED"):
        items = [{"credentialId": c, "status": st, "lastStatusChangeDate": "2026-01-01T00:00:00Z", "issuanceDate": "2026-01-01T00:00:00Z",
                  "expiryDate": "2027-01-01T00:00:00Z", "participant": {"id": pid}} for c in items_by_status.get(st, [])]
        stub("GET", "/idp/tier1/v2/participants/%s/credentials" % pid, 200, {"page": 0, "pageSize": 100, "total": len(items), "items": items, "renew": {}},
             extra={"queryParameters": {"status": {"equalTo": st}}})

def post(path, tok, body=None, headers=None, raw=None):
    h = {"Authorization": "Bearer " + tok} if tok else {}
    h.update(headers or {})
    if raw is not None: return requests.post(API + path, data=raw, headers=h)
    return requests.post(API + path, json=body, headers=h)

R = {"reason": "Participant asked to leave, case GA-2026-114."}
op1, op2, notary = token("operator1"), token("operator2"), token("notary1")
pid = str(uuid.uuid4())
r = post("/v1/participants/%s/offboardings" % pid, op1, R); check("unknown participant 404", r.status_code == 404, r.text)
check("problem form", set(r.json()) == {"type", "title", "status", "detail", "instance"} and r.headers["Content-Type"].startswith("application/problem+json"), r.text)
check("403 notary", post("/v1/participants/x/offboardings", notary, R).status_code == 403)
check("401 bad token", post("/v1/participants/%s/offboardings" % pid, "abc", R).status_code == 401)
check("401 other issuer", post("/v1/participants/%s/offboardings" % pid, token("operator1", realm="other"), R).status_code == 401)
check("401 other audience", post("/v1/participants/%s/offboardings" % pid, token("operator1", "offboarding-tests-other-aud"), R).status_code == 401)
short = token("operator1", "offboarding-tests-short"); time.sleep(7)
check("401 expired", post("/v1/participants/%s/offboardings" % pid, short, R).status_code == 401)
check("client role accepted (E114)", post("/v1/participants/%s/offboardings" % pid, token("operator-clientrole"), R).status_code == 404)
check("400 not uuid", post("/v1/participants/xyz/offboardings", op1, R).status_code == 400)
check("415 text/plain", post("/v1/participants/%s/offboardings" % pid, op1, raw="hello", headers={"Content-Type": "text/plain"}).status_code == 415)
check("415 multipart no boundary", post("/v1/participants/%s/offboardings" % pid, op1, raw="x", headers={"Content-Type": "multipart/form-data"}).status_code == 415)
check("413", post("/v1/participants/%s/offboardings" % pid, op1, raw=json.dumps({"reason": "x" * 20000}), headers={"Content-Type": "application/json"}).status_code == 413)
check("400 no body", post("/v1/participants/%s/offboardings" % pid, op1, raw="").status_code == 400)
check("400 short reason", post("/v1/participants/%s/offboardings" % pid, op1, {"reason": "short"}).status_code == 400)
check("400 spaces", post("/v1/participants/%s/offboardings" % pid, op1, {"reason": " " * 30}).status_code == 400)
check("406", post("/v1/participants/%s/offboardings" % pid, op1, R, headers={"Accept": "text/html"}).status_code == 406)
r = requests.delete(API + "/v1/participants/%s/offboardings" % pid, headers={"Authorization": "Bearer " + op1})
check("405 DELETE", r.status_code == 405 and r.json()["type"].endswith(":methodNotAllowed"), r.text)
check("404 get unknown attempt", requests.get(API + "/v1/participants/%s/offboardings/%s" % (pid, uuid.uuid4()), headers={"Authorization": "Bearer " + op1}).status_code == 404)
check("404 list unknown participant", requests.get(API + "/v1/participants/%s/forcedOffboardingRequests" % pid, headers={"Authorization": "Bearer " + op1}).status_code == 404)

# Stopped on NOT_POSSIBLE (agent without mapping answers 404), then forced with four eyes.
host = "agent-%02d.example" % (int(time.time()) % 60 + 1)
cid = requests.get(AGENTS + "/test-fixtures/agent-credential-id/" + host).text.strip()
pid = str(uuid.uuid4())
participant(pid, [{"credentialId": cid, "credentialStatus": "VALID", "tier2Fqdn": host, "registrationTimestamp": "2026-01-01T00:00:00Z"}])
creds(pid, {"VALID": ["zCred" + pid[:8]]})
stub("GET", "/onboarding/v1/participants/%s/tier1Users" % pid, 200, {"participantId": pid, "userIds": [], "recordedBy": "ONBOARDING"})
r = post("/v1/participants/%s/offboardings" % pid, op1, R); a = r.json()
check("stopped NOT_POSSIBLE", r.status_code == 201 and a["result"] == "STOPPED" and a["checks"][0]["outcome"] == "NOT_POSSIBLE", r.text)
g = requests.get(API + r.headers["Location"], headers={"Authorization": "Bearer " + op1})
check("Location GET", g.status_code == 200 and g.json()["id"] == a["id"], r.headers.get("Location"))
r = post("/v1/participants/%s/forcedOffboardingRequests" % pid, op1, {"reason": "The agent is gone; contracts ended by letter."})
check("forced create 201", r.status_code == 201, r.text); req = r.json()
check("second request resourceInUse", post("/v1/participants/%s/forcedOffboardingRequests" % pid, op1, {"reason": "The agent is gone; contracts ended by letter."}).status_code == 409)
r = post("/v1/participants/%s/forcedOffboardingRequests/%s/confirmation" % (pid, req["id"]), op1)
check("same operator", r.status_code == 409 and r.json()["type"].endswith(":sameOperator"), r.text)
r = post("/v1/participants/%s/forcedOffboardingRequests/%s/confirmation" % (pid, req["id"]), op2); a = r.json()
check("forced 201 FORCED", r.status_code == 201 and a["result"] == "FORCED" and a["revokedCredentials"] == 1 and a["forcedRequest"]["confirmedBy"], r.text)
r = requests.get(API + "/v1/participants/%s/forcedOffboardingRequests?states=CONFIRMED" % pid, headers={"Authorization": "Bearer " + op1})
check("list CONFIRMED", r.status_code == 200 and r.json()["items"][0]["offboardingId"] == a["id"], r.text)
check("repeat on OFFBOARDED 409", post("/v1/participants/%s/offboardings" % pid, op1, R).status_code == 409)
time.sleep(5)
g = requests.get(API + "/v1/participants/%s/offboardings/%s" % (pid, a["id"]), headers={"Authorization": "Bearer " + op1}).json()
check("notification SENT", g["notification"] == "SENT", g)
print("FAILED:", fails) if fails else print("ALL PASSED")
sys.exit(1 if fails else 0)
