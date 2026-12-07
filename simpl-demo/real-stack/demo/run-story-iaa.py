#!/usr/bin/env python3
"""Phase 3, variant C: the same participant story, with the participants onboarded by the REAL Simpl-Open R4.1 Onboarding.

  Act 1  Real IAA (compose project simpl-iaa, phases A and B): provider and consumer organisations are onboarded by script (no UI)
         through the Tier 1 gateway: applicant request, document, notary approval. The approved request's participantId, created by the real
         Identity Provider, becomes the identity the real stack uses. The identity attributes are assigned by the real Security Attributes Provider.
  Act 2  Real stack (compose project simpl-real): provider publishes, consumer finds, negotiates, transfers (phase 2a and 2b path).
         The EDCs get the identity attributes from the participant registry (glue/registry.py, REGISTRY_SOURCE=iaa), which reads the real
         Identity Provider and Security Attributes Provider of simpl-iaa. Participant STATUS still comes from the Off-boarding build's stub
         (the real R4.1 Identity Provider has no participant status).
  Act 3  Off-boarding build (demo-offboarding), unchanged: first attempt STOPPED, wind-down, second attempt COMPLETED, effect in the real stack.

This file is a copy of run-story.py with act 1 and the identity checks changed. run-story.py itself is untouched.
Usage: bash demo/run-story-iaa.sh          (needs simpl-real, demo-offboarding and simpl-iaa up; demo-onboarding is not used)
Stdlib only. Run with python3 -I. Every request is plain HTTP on localhost."""
import base64, json, os, subprocess, sys, time, urllib.error, urllib.parse, urllib.request, uuid

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
RUN = uuid.uuid4().hex[:6]
V = "https://w3id.org/edc/v0.0.1/ns/"
IAA_GW = "http://localhost:51100"
IAA_IDP, IAA_SAP = "http://localhost:51102", "http://localhost:51103"
IAA_PASSWORD, IAA_APPLICANT, IAA_APPLICANT_PW = "Simpl-demo-1", "aliza.clay@example.com", "Simpl-demo-Applicant-1"
OF_API, OF_KC, OF_STUBS, OF_AGENTS = "http://localhost:28486", "http://localhost:28483", "http://localhost:28480", "http://localhost:28481"
EDC = {"provider": "http://localhost:39193/management", "consumer": "http://localhost:49193/management"}
ROUTER = "http://localhost:38100"
FC = "http://localhost:38081"
SD = "http://localhost:38082"
REGISTRY = "http://localhost:38091"
RESULTS = []
FINDINGS = []
FINAL_NEG = ("FINALIZED", "TERMINATED")
AGENT_CRED = ""  # read at start from the Off-boarding agents fixture (the test CA, so the id, changes on every clean start)


# ---------------------------------------------------------------- helpers
def say(msg=""):
    print(msg, flush=True)


def step(title):
    say("")
    say("=" * 100)
    say(title)
    say("=" * 100)


def check(label, ok, detail=""):
    RESULTS.append((label, bool(ok)))
    say(("PASS " if ok else "FAIL ") + label + ((" (" + str(detail) + ")") if detail and not ok else ""))
    return ok


def finding(text):
    FINDINGS.append(text)
    say("FINDING " + text)


def http(method, url, body=None, headers=None, form=None, timeout=60, raw=False):
    data = None
    h = dict(headers or {})
    if form is not None:
        data = urllib.parse.urlencode(form).encode()
        h["Content-Type"] = "application/x-www-form-urlencoded"
    elif body is not None:
        data = body if isinstance(body, bytes) else json.dumps(body).encode()
        h.setdefault("Content-Type", "application/json")
    req = urllib.request.Request(url, data=data, method=method, headers=h)
    try:
        with urllib.request.urlopen(req, timeout=timeout) as r:
            txt = r.read()
            code = r.status
    except urllib.error.HTTPError as e:
        txt, code = e.read(), e.code
    except Exception as e:  # connection problems
        return 0, str(e)
    if raw:
        return code, txt
    try:
        return code, (json.loads(txt) if txt else None)
    except ValueError:
        return code, txt.decode(errors="replace")


def token(kc, user, client):
    c, d = http("POST", kc + "/realms/simpl/protocol/openid-connect/token",
                form={"grant_type": "password", "client_id": client, "username": user, "password": user + "-pw"})
    if c != 200:
        sys.exit("cannot get a token for %s from %s: %s %s" % (user, kc, c, d))
    return d["access_token"]


def edc(role, method, path, body=None):
    return http(method, EDC[role] + path, body, {"X-Api-Key": "password"})


QUERY = {"@context": {"@vocab": V}, "@type": "QuerySpec"}


def edc_list(role, kind):
    c, d = edc(role, "POST", "/v3/%s/request" % kind, QUERY)
    return d if c == 200 and isinstance(d, list) else []


def memory_mib():
    """Sum of docker memory use per compose project of this demo, in MiB."""
    r = subprocess.run(["docker", "stats", "--no-stream", "--format", "{{.Name}} {{.MemUsage}}"], capture_output=True, text=True)
    tot = {"simpl-real": 0.0, "simpl-iaa": 0.0, "demo-offboarding": 0.0}
    for line in r.stdout.splitlines():
        parts = line.split()
        if len(parts) < 2:
            continue
        name, used = parts[0], parts[1]
        mult = {"GiB": 1024.0, "MiB": 1.0, "KiB": 1 / 1024.0, "B": 1 / 1048576.0}
        for u, m in mult.items():
            if used.endswith(u):
                val = float(used[:-len(u)]) * m
                break
        else:
            continue
        for proj in tot:
            if name.startswith(proj + "-"):
                tot[proj] += val
    return tot


def wait(label, fn, tries=60, delay=2):
    for _ in range(tries):
        v = fn()
        if v:
            return v
        time.sleep(delay)
    sys.exit("timeout waiting for " + label)


def compose(*args, env=None):
    e = dict(os.environ)
    e.update(env or {})
    return subprocess.run(["docker", "compose", "-p", "simpl-real"] + list(args), cwd=ROOT, env=e, capture_output=True, text=True)


# ---------------------------------------------------------------- act 1: onboarding
PDF = b"%PDF-1.4\n1 0 obj<</Type/Catalog>>endobj\ntrailer<</Root 1 0 R>>\n%%EOF\n"


def iaa_token(realm, user, password):
    c, d = http("POST", "%s/auth/realms/%s/protocol/openid-connect/token" % (IAA_GW, realm),
                form={"grant_type": "password", "client_id": "frontend-cli", "username": user, "password": password})
    if c != 200:
        sys.exit("cannot get a token for %s in realm %s: %s %s (is simpl-iaa up and seeded? run iaa/seed.sh)" % (user, realm, c, d))
    return d["access_token"]


def gw(method, path, tok, body=None):
    return http(method, IAA_GW + path, body, {"Authorization": "Bearer " + tok})  # no Accept header: a PUT answering 204 gets 406 with it


def ensure_template(mgr, ptype, attrs, label):
    """The real Onboarding allows ONE procedure template per participant type (unique constraint). An existing template is used as it is
    (the CONSUMER one comes from iaa/seed.sh), otherwise e.j (T2IAA_M) creates it through the gateway. Returns (template, its identity attribute codes)."""
    c, templates = gw("GET", "/onboardingManagementApi/v1/onboardingProcedureTemplates", mgr)
    t = next((x for x in (templates if c == 200 else []) if x["participantType"]["value"] == ptype), None)
    if not t:
        c, types = http("GET", IAA_GW + "/onboardingManagementApi/v1/participantTypes")
        tid = next(x["id"] for x in types if x["value"] == ptype)
        c, mimes = gw("GET", "/onboardingManagementApi/v1/mimeTypes?size=100", mgr)
        mid = next(m["id"] for m in mimes["content"] if m["value"].lower() == "application/pdf")
        c, t = gw("POST", "/onboardingManagementApi/v1/onboardingProcedureTemplates", mgr, {
            "participantType": {"id": tid}, "description": "Story template " + label,
            "documentTemplates": [{"name": "Statute", "description": "Company statute", "mandatory": True, "mimeType": {"id": mid}, "type": "UPLOAD"}],
            "expirationTimeframe": 30, "expirationTimeframeTimeUnit": "DAY"})
        if not check("e.j creates the %s onboarding template through the gateway" % label, c == 201, "%s %s" % (c, t)):
            sys.exit(1)
    have = sorted(a["code"] for a in t.get("identityAttributes", []))
    if not have:  # the create call ignores identityAttributes, they have their own endpoint
        c, _ = gw("PUT", "/onboardingManagementApi/v1/onboardingProcedureTemplates/%s/identityAttributes" % t["id"], mgr, [{"code": a} for a in attrs])
        check("e.j sets the %s template's identity attributes %s" % (label, attrs), c == 204, c)
        have = sorted(attrs)
    say("   %s template %s carries identity attributes %s" % (label, t["id"], have))
    return t, have


def onboard(org, template, applicant_tok, notary_tok, attrs):
    """applicant request, upload, submit, notary approval, all through the Tier 1 gateway. Returns the approved request."""
    c, req = gw("POST", "/onboardingApplicantApi/tier1/v2/onboardingRequests", applicant_tok,
                {"applicant": {"firstName": "Aliza", "lastName": "Clay", "email": IAA_APPLICANT}, "onboardingProcedureTemplate": {"id": template["id"]}, "organization": org})
    if not check("%s: applicant creates the onboarding request" % org, c == 201, "%s %s" % (c, req)):
        sys.exit(1)
    rid = req["id"]
    for d in req.get("documents", []):
        c, _ = gw("PATCH", "/onboardingApplicantApi/v1/onboardingRequests/%s/documents" % rid, applicant_tok,
                  {"id": d["id"], "filename": "ValidDoc.pdf", "content": base64.b64encode(PDF).decode()})
        check("%s: statute uploaded" % org, c == 200, c)
    c, _ = gw("POST", "/onboardingApplicantApi/v1/onboardingRequests/%s/submit" % rid, applicant_tok)
    check("%s: request submitted" % org, c == 200, c)
    c, r = gw("GET", "/onboardingManagementApi/v1/onboardingRequests/" + rid, notary_tok)
    check("%s: request is IN_REVIEW" % org, c == 200 and r["status"]["value"] == "IN_REVIEW", r)
    c, r = gw("POST", "/onboardingManagementApi/v1/onboardingRequests/%s/approve" % rid, notary_tok)
    check("%s: notary m.t approves" % org, c == 200 and r["status"]["value"] == "APPROVED", "%s %s" % (c, r))
    pid = r["participantId"]
    c, p = gw("GET", "/identityManagementApi/tier1/v2/participants/" + pid, notary_tok)
    check("%s: the real Identity Provider holds participant %s (organisation %s)" % (org, pid, p.get("organization") if isinstance(p, dict) else p), c == 200 and p.get("organization") == org, p)
    c, ia = gw("GET", "/sapApi/tier1/v2/participants/%s/identityAttributes" % pid, notary_tok)
    codes = sorted(a["code"] for a in ia) if c == 200 and isinstance(ia, list) else ia
    check("%s: the real Security Attributes Provider assigned %s" % (org, codes), codes == sorted(attrs), codes)
    return r


# ---------------------------------------------------------------- off-boarding neighbour stubs, programmed by the glue
def wm_put(base, mid, mapping):
    mapping = dict(mapping, id=mid, uuid=mid)
    c, d = http("PUT", "%s/__admin/mappings/%s" % (base, mid), mapping)
    if c == 404:
        c, d = http("POST", base + "/__admin/mappings", mapping)
    if c not in (200, 201):
        sys.exit("WireMock mapping %s failed: %s %s" % (mid, c, d))


def mid(pid, name):
    return str(uuid.uuid5(uuid.UUID(pid), name))


def participant_body(pid, org, email, roles, host, status_tpl):
    return json.dumps({"id": pid, "organization": org, "tierOnePublicKey": "test", "applicantEmail": email, "isAuthority": False,
                       "creationTimestamp": "2026-01-01T00:00:00Z", "updateTimestamp": "2026-01-01T00:00:00Z", "status": "__STATUS__",
                       "statusChangeTimestamp": "2026-01-01T00:00:00Z", "participantRoles": roles,
                       "agents": [{"credentialId": AGENT_CRED, "credentialStatus": "VALID", "tier2Fqdn": host,
                                   "registrationTimestamp": "2026-01-01T00:00:00Z"}]}).replace("__STATUS__", status_tpl)


def program_neighbours(pid, org, email, roles, host):
    """Identity Provider (stateful through a WireMock scenario), Users and Roles, Onboarding users. Priority 5 beats the generic stubs."""
    sc = "idp-" + pid
    base = "/idp/tier1/v2/participants/" + pid
    js = {"Content-Type": "application/json"}
    for state, name in (("Started", "ACTIVE"), ("OFFBOARDING", "OFFBOARDING"), ("OFFBOARDED", "OFFBOARDED")):
        wm_put(OF_STUBS, mid(pid, "get-" + name), {"priority": 5, "scenarioName": sc, "requiredScenarioState": state,
               "request": {"method": "GET", "urlPath": base},
               "response": {"status": 200, "headers": js, "body": participant_body(pid, org, email, roles, host, name)}})
    for new in ("OFFBOARDING", "OFFBOARDED"):
        wm_put(OF_STUBS, mid(pid, "put-" + new), {"priority": 5, "scenarioName": sc, "newScenarioState": new,
               "request": {"method": "PUT", "urlPath": base + "/status", "bodyPatterns": [{"matchesJsonPath": "$[?(@.status == '%s')]" % new}]},
               "response": {"status": 200, "headers": js, "body": participant_body(pid, org, email, roles, host, new)}})
    wm_put(OF_STUBS, mid(pid, "put-other"), {"priority": 6, "scenarioName": sc,
           "request": {"method": "PUT", "urlPath": base + "/status"},
           "response": {"status": 200, "headers": js, "body": participant_body(pid, org, email, roles, host, "ACTIVE")}})
    cred = {"items": [{"credentialId": "cred-" + pid, "status": "VALID", "issuanceDate": "2026-01-01T00:00:00Z", "expiryDate": "2027-01-01T00:00:00Z",
                       "lastStatusChangeDate": "2026-01-01T00:00:00Z", "participant": {}}], "page": 0, "pageSize": 100, "total": 1, "renew": {}}
    wm_put(OF_STUBS, mid(pid, "creds"), {"priority": 5, "request": {"method": "GET", "urlPath": base + "/credentials"},
           "response": {"status": 200, "headers": js, "jsonBody": cred}})
    wm_put(OF_STUBS, mid(pid, "cred-patch"), {"priority": 5, "request": {"method": "PATCH", "urlPath": "/idp/tier1/v2/credentials/cred-" + pid},
           "response": {"status": 200, "headers": js, "transformers": ["response-template"],
                        "body": '{"credentialId":"cred-%s","status":"{{jsonPath request.body \'$.status\'}}","issuanceDate":"2026-01-01T00:00:00Z",'
                                '"expiryDate":"2027-01-01T00:00:00Z","lastStatusChangeDate":"{{now}}","participant":{}}' % pid}})
    uid = str(uuid.uuid5(uuid.UUID(pid), "applicant-user"))
    wm_put(OF_STUBS, mid(pid, "t1users"), {"priority": 5, "request": {"method": "GET", "urlPath": "/onboarding/v1/participants/%s/tier1Users" % pid},
           "response": {"status": 200, "headers": js, "jsonBody": {"participantId": pid, "userIds": [uid], "recordedBy": "ONBOARDING"}}})
    user = {"id": uid, "username": email, "firstName": org, "lastName": "Applicant", "email": email, "roles": ["APPLICANT"], "enabled": True}
    wm_put(OF_STUBS, mid(pid, "user-get"), {"priority": 5, "request": {"method": "GET", "urlPath": "/usersroles/users/" + uid},
           "response": {"status": 200, "headers": js, "jsonBody": user}})
    wm_put(OF_STUBS, mid(pid, "user-put"), {"priority": 5, "request": {"method": "PUT", "urlPath": "/usersroles/users/" + uid},
           "response": {"status": 204}})
    return uid


def program_counts(pid, host, agreements, negotiations, active_sds):
    """The two counting stubs, filled from the real stack right before each attempt."""
    summary = '{"agreements":%d,"negotiations":%d,"countedAt":"{{now}}"}' % (agreements, negotiations)
    wm_put(OF_AGENTS, mid(pid, "agent-summary"), {"priority": 5, "request": {"method": "GET", "urlPath": "/contract/v1/activeContractSummary",
           "headers": {"Host": {"matches": host.replace(".", "\\.") + "(:443)?"}}},
           "response": {"status": 200, "headers": {"Content-Type": "application/json"}, "transformers": ["response-template"], "body": summary}})
    wm_put(OF_STUBS, mid(pid, "catalogue-count"), {"priority": 5, "request": {"method": "GET", "urlPath": "/catalogue/v1/participants/%s/activeResourceDescriptionSummary" % pid},
           "response": {"status": 200, "headers": {"Content-Type": "application/json"}, "transformers": ["response-template"],
                        "body": '{"participantId":"%s","active":%d,"countedAt":"{{now}}"}' % (pid, active_sds)}})


# ---------------------------------------------------------------- real state
T_LINK = 0  # epoch ms, set when the identity of the real stack is switched
LEDGER = {"ended": []}  # simulated Contract Manager ledger: EDC 1.1.3 cannot end an agreement


def provider_agreements(pid, role="provider"):
    key = "providerId" if role == "provider" else "consumerId"
    return [a for a in edc_list(role, "contractagreements") if a.get(key) == pid]


def open_negotiations(role, pid):
    out = []
    for n in edc_list(role, "contractnegotiations"):
        if n.get("state") not in FINAL_NEG and n.get("createdAt", 0) >= T_LINK:  # only this run: earlier runs may have left stuck negotiations
            out.append(n)
    return out


def active_sds(pid):
    c, d = http("GET", FC + "/self-descriptions?withContent=true&statuses=ACTIVE&limit=100", headers={"User-Attributes": '["DATA_PROVIDER_PUBLISHER"]'})
    sds = []
    for it in (d or {}).get("items", []) if c == 200 else []:
        content = it.get("content") or ""
        try:
            cs = json.loads(content)["credentialSubject"]
            by = cs["simpl:providerInformation"]["simpl:providedBy"]
        except Exception:
            continue
        if by == pid:
            sds.append(it["meta"]["id"])
    return sds


def real_counts(pid, role):
    ags = provider_agreements(pid, role)
    active = [a for a in ags if a["@id"] not in LEDGER["ended"]]
    negs = open_negotiations(role, pid)
    return ags, active, negs


# ---------------------------------------------------------------- consumer side calls (router, as in smoke.sh)
def consumer_negotiate(pid, asset, cdef):
    nb = {"assetId": asset, "contractDefinitionId": cdef, "providerEndpoint": "http://edc-provider:19194"}
    c, d = http("POST", ROUTER + "/api/consumption/v1/contracts", nb)
    if c not in (200, 201, 202) or not isinstance(d, dict):
        return None, "HTTP %s %s" % (c, str(d)[:200]), None
    nid = d.get("contractNegotiationId")
    st, agr = "", None
    for _ in range(30):
        c, r = http("GET", ROUTER + "/api/consumption/v1/contracts/" + nid)
        if c == 200:
            st, agr = r.get("state", ""), r.get("contractAgreementId")
            if st in FINAL_NEG:
                break
        time.sleep(2)
    return nid, st, agr


def consumer_transfer(agr):
    key = "k" * 32
    c, d = http("POST", ROUTER + "/api/consumption/v1/transfers", {
        "providerEndpoint": "http://edc-provider:19194", "contractId": agr, "templateId": "13",
        "dataDestination": {"type": "AppLogic", "consumerEmail": "demo@example.invalid", "emailEncryptionKey": key}})
    if c not in (200, 201, 202) or not isinstance(d, dict):
        return None, "HTTP %s %s" % (c, str(d)[:240])
    tid = d.get("transferProcessId")
    ts = ""
    for _ in range(20):
        c, r = http("GET", ROUTER + "/api/consumption/v1/transfers/" + tid)
        ts = r.get("state", "") if c == 200 else ts
        if ts in ("COMPLETED", "TERMINATED"):
            break
        time.sleep(2)
    return tid, ts


def edc_negotiate(role, assigner, asset, addr="http://edc-provider:19194/protocol", wait=40):
    """A connector negotiates straight through its own management API (no adapter): catalogue request, then ContractRequest.
    role=provider with the provider's own address means the provider acts as a consumer against itself.
    Returns ((state, errorDetail), agreementId); a negotiation that does not finish stays in its last state."""
    c, cat = edc(role, "POST", "/v3/catalog/request", {"@context": {"@vocab": V}, "@type": "CatalogRequest", "counterPartyAddress": addr, "protocol": "dataspace-protocol-http"})
    if c != 200 or not isinstance(cat, dict):
        return ("catalog HTTP %s" % c, None), None
    ds = cat.get("dcat:dataset") or []
    ds = ds if isinstance(ds, list) else [ds]
    d = next((x for x in ds if x["@id"] == asset), None)
    if not d:
        return ("asset not in the catalogue", None), None
    pol = dict(d["odrl:hasPolicy"])
    pol["odrl:target"] = {"@id": asset}
    pol["odrl:assigner"] = {"@id": assigner}
    c, r = edc(role, "POST", "/v3/contractnegotiations", {"@context": {"@vocab": V, "edc": V, "odrl": "http://www.w3.org/ns/odrl/2/"}, "@type": "ContractRequest",
                                                         "counterPartyAddress": addr, "protocol": "dataspace-protocol-http", "policy": pol})
    if c != 200:
        return ("initiate HTTP %s %s" % (c, str(r)[:160]), None), None
    n = {}
    for _ in range(wait):
        c, n = edc(role, "GET", "/v3/contractnegotiations/" + r["@id"])
        if c == 200 and n.get("state") in FINAL_NEG:
            break
        time.sleep(1)
    return (n.get("state"), n.get("errorDetail")), n.get("contractAgreementId")


def provider_side_states(counterparty):
    """Non-final negotiations and transfers as the provider EDC itself sees them."""
    negs = [n["state"] for n in edc_list("provider", "contractnegotiations") if n.get("state") not in FINAL_NEG and n.get("counterPartyId") == counterparty]
    trs = [t["state"] for t in edc_list("provider", "transferprocesses") if t.get("state") not in ("COMPLETED", "TERMINATED", "DEPROVISIONED") and t.get("type") == "PROVIDER"]
    return negs, trs


def docker_log_count(container, needle):
    r = subprocess.run(["docker", "logs", container], capture_output=True, text=True)
    return (r.stdout + r.stderr).count(needle)


# ---------------------------------------------------------------- the story
def main():
    t0 = time.time()
    say("Simpl-Open R4.1 participant story, run %s" % RUN)
    # --------------------------------------------------------------- preflight
    step("Step 0. Preflight: simpl-real, simpl-iaa and demo-offboarding are up")
    for label, url in (("real IAA gateway", IAA_GW + "/actuator/health"), ("Off-boarding stubs", OF_STUBS + "/__admin/mappings"), ("real stack router", ROUTER + "/"),
                       ("provider EDC", EDC["provider"] + "/v3/assets/request"), ("federated catalogue", FC + "/health")):
        c, _ = http("POST" if "assets/request" in url else "GET", url, QUERY if "assets/request" in url else None,
                    {"X-Api-Key": "password", "Authorization": "Bearer x"}, timeout=10)
        check("%s answers" % label, c in (200, 401), c)
    global AGENT_CRED
    AGENT_CRED = http("GET", OF_AGENTS + "/test-fixtures/agent-credential-id", raw=True)[1].decode().strip()
    check("agent credential id read from the Off-boarding agents fixture", len(AGENT_CRED) > 20, AGENT_CRED)
    mgr = iaa_token("authority", "e.j", IAA_PASSWORD)
    notary = iaa_token("authority", "m.t", IAA_PASSWORD)
    applicant = iaa_token("onboarding", IAA_APPLICANT, IAA_APPLICANT_PW)

    # --------------------------------------------------------------- act 1
    step("ACT 1. Onboarding (REAL Simpl-Open R4.1, simpl-iaa, by script through the Tier 1 gateway): provider and consumer join the data space")
    tp, pattrs = ensure_template(mgr, "APPLICATION_PROVIDER", ["APP_PROVIDER", "CONSUMER"], "provider")
    tc, cattrs = ensure_template(mgr, "CONSUMER", ["CONSUMER"], "consumer")
    global PATTRS, CATTRS
    PATTRS, CATTRS = pattrs, cattrs
    prov = onboard("Provider Org %s" % RUN, tp, applicant, notary, pattrs)
    cons = onboard("Consumer Org %s" % RUN, tc, applicant, notary, cattrs)
    PP, CP = prov["participantId"], cons["participantId"]
    say("   provider participant id %s" % PP)
    say("   consumer participant id %s" % CP)

    # --------------------------------------------------------------- link
    step("LINK. The ids become the identity of the real stack; the registry serves the attributes from the real IAA, the status from the Off-boarding stub")
    pemail = "contact@provider-org-%s.example" % RUN
    program_neighbours(PP, "Provider Org %s" % RUN, pemail, ["PROVIDER", "CONSUMER"], "agent-r.example")
    program_neighbours(CP, "Consumer Org %s" % RUN, "contact@consumer-org-%s.example" % RUN, ["CONSUMER"], "agent-q.example")
    program_counts(PP, "agent-r.example", 0, 0, 0)
    program_counts(CP, "agent-q.example", 0, 0, 0)
    c, d = http("GET", OF_STUBS + "/idp/tier1/v2/participants/" + PP)
    check("Identity Provider STATUS stub (Off-boarding build, programmed by the glue for the real id) knows the provider as ACTIVE", c == 200 and d.get("status") == "ACTIVE", "%s %s" % (c, d))
    global T_LINK
    T_LINK = int(time.time() * 1000)
    env = {"PROVIDER_ID": PP, "CONSUMER_ID": CP, "PROVIDER_ATTRS": "", "CONSUMER_ATTRS": "",
           "PROVIDER_AUTH_URL": "http://registry:8080/provider", "CONSUMER_AUTH_URL": "http://registry:8080/consumer",
           # OFFB-31: switch the connectors' membership check on, against the Off-boarding build's Identity Provider (stands in for I9)
           "REGISTRY_SOURCE": "iaa",
           "MEMBERSHIP_STATUS_URL": "http://host.docker.internal:28480/idp/tier1/v2/participants/{id}"}
    with open(os.path.join(ROOT, ".env"), "w") as f:
        f.write("# written by demo/run-story.py, removed by demo/clean-start.sh\n" + "".join("%s=%s\n" % kv for kv in env.items()))
    say("   recreating registry, both EDCs and both adapters with the new identity (about 40 seconds)")
    r = compose("up", "-d", "registry", "edc-provider", "edc-consumer", "edc-adapter-provider", "edc-adapter-consumer")
    if r.returncode:
        sys.exit("compose up failed: " + r.stderr[-800:])
    wait("provider EDC", lambda: edc("provider", "POST", "/v3/assets/request", QUERY)[0] == 200, 60, 3)
    wait("consumer EDC", lambda: edc("consumer", "POST", "/v3/assets/request", QUERY)[0] == 200, 60, 3)
    wait("adapters", lambda: all(http("GET", u, timeout=5)[0] == 200 for u in ("http://localhost:38086/actuator/health/liveness", "http://localhost:48086/actuator/health/liveness",
                                                                              "http://localhost:38082/actuator/health/liveness", REGISTRY + "/health")), 60, 3)
    c, d = http("GET", "http://localhost:38086/v1/configs/participant", headers={"Authorization": "Bearer x"})
    check("provider EDC adapter reports the real Identity Provider participant id", PP in json.dumps(d), d)
    for role, pid, want in (("provider", PP, PATTRS), ("consumer", CP, CATTRS)):
        c, d = http("GET", "%s/%s/participant/identityAttributes" % (REGISTRY, role))
        codes = sorted(a["code"] for a in d) if c == 200 and isinstance(d, list) else d
        check("registry answers the %s attributes read from the real Identity Provider and SAP: %s" % (role, codes), codes == sorted(want), codes)

    # --------------------------------------------------------------- act 2
    step("ACT 2a. Real stack, provider side: SD tooling creates the offering, EDC registers it, the catalogue stores it")
    jwt = "x." + base64.urlsafe_b64encode(json.dumps({"sub": "demo", "identity_attributes": ["DATA_PROVIDER_PUBLISHER"]}).encode()).rstrip(b"=").decode() + ".x"
    auth = {"Authorization": "Bearer " + jwt}
    payload = subprocess.run([sys.executable, "-I", os.path.join(ROOT, "smoke", "make_payload.py")], env=dict(os.environ, PROVIDER_ID=PP), capture_output=True).stdout
    before_defs = {d["@id"] for d in edc_list("provider", "contractdefinitions")}
    c, signed = http("POST", SD + "/v1/selfDescriptions/finalized?schemaId=ApplicationOffering", payload, auth, timeout=120)
    if not check("sd-tooling finalized (EDC asset, policies, contract definition, hash, shape validation)", c == 200, "%s %s" % (c, str(signed)[:300])):
        sys.exit(1)
    c, pub = http("POST", SD + "/v1/selfDescriptions/publications", signed, auth, timeout=120)
    check("sd-tooling publications (stored in the federated catalogue)", c == 200, "%s %s" % (c, str(pub)[:300]))
    by = signed["credentialSubject"]["simpl:providerInformation"]["simpl:providedBy"]
    check("the SD says providedBy = the provider's Onboarding participant id", by == PP, by)
    sds = active_sds(PP)
    check("federated catalogue holds %d active SD of the provider" % len(sds), len(sds) == 1, sds)
    new_defs = [d for d in edc_list("provider", "contractdefinitions") if d["@id"] not in before_defs]
    check("sd-tooling registered one contract definition in the provider EDC", len(new_defs) == 1, len(new_defs))
    asset = new_defs[0]["assetsSelector"]["operandRight"]
    cdef = new_defs[0]["@id"]
    say("   EDC asset %s, contract definition %s" % (asset, cdef))
    ACCESS = new_defs[0]["accessPolicyId"]
    # a second, gated offering straight in the EDC: its contract policy needs the consumer's identity attribute CONSUMER
    G = "gated-" + RUN
    edc("provider", "POST", "/v3/assets", {"@context": {"@vocab": V}, "@id": G, "properties": {"name": "Gated demo asset (glue)"}, "dataAddress": {"type": "HttpData", "baseUrl": "http://stubs:8080/health"}})
    edc("provider", "POST", "/v3/policydefinitions", {"@context": {"@vocab": V, "odrl": "http://www.w3.org/ns/odrl/2/"}, "@id": "gated-pol-" + RUN,
        "policy": {"@context": "http://www.w3.org/ns/odrl.jsonld", "@type": "Set", "assigner": PP, "permission": [{"action": "use", "constraint": {"leftOperand": V + "consumption", "operator": "eq", "rightOperand": "CONSUMER"}}]}})
    c, _ = edc("provider", "POST", "/v3/contractdefinitions", {"@context": {"@vocab": V}, "@id": "gated-def-" + RUN, "accessPolicyId": ACCESS, "contractPolicyId": "gated-pol-" + RUN,
        "assetsSelector": [{"@type": "Criterion", "operandLeft": V + "id", "operator": "=", "operandRight": G}]})
    check("glue registers a gated offering in the provider EDC (contract policy: consumption eq CONSUMER, evaluated against the counterparty's identity attributes)", c == 200, c)

    step("ACT 2b. Real stack, consumer side: the consumer finds the offering and negotiates")
    c, q = http("GET", ROUTER + "/api/search/v1/selfDescriptions?q=Demo")
    check("consumer catalogue search through the router finds the offering", c == 200 and "Demo application offering" in json.dumps(q), c)
    nid, st, AGR = consumer_negotiate(PP, asset, cdef)
    check("consumer negotiates the offering: %s, agreement %s" % (st, AGR), st == "FINALIZED" and AGR, st)
    pn = [n for n in edc_list("provider", "contractnegotiations") if n.get("contractAgreementId") == AGR]
    check("provider EDC holds the same agreement (provider id %s)" % PP, bool(pn) and any(a.get("providerId") == PP and a.get("consumerId") == CP for a in provider_agreements(PP)),
          "agreement ids carry provider=%s consumer=%s" % (PP, CP))
    tid, ts = consumer_transfer(AGR)
    check("consumer starts a transfer on the agreement: %s (process %s)" % (ts, tid), ts == "COMPLETED", ts)
    gnb = {"assetId": G, "contractDefinitionId": "gated-def-" + RUN, "providerEndpoint": "http://edc-provider:19194"}
    gc, gd = http("POST", ROUTER + "/api/consumption/v1/contracts", gnb)
    finding("The consumption path (contract-consumption -> edc-connector-adapter 1.19.2) cannot negotiate an offering whose policy uses the edc: prefix (leftOperand edc:consumption): HTTP %s. "
            "The adapter rebuilds the ContractRequest with only the @vocab and odrl prefixes and the EDC answers 400. Gated offerings are therefore negotiated here straight at the EDC management API." % gc)
    gres, GAGR = edc_negotiate("consumer", PP, G)
    check("consumer (attribute CONSUMER from the registry) negotiates the GATED offering at its EDC: %s" % (gres,), gres[0] == "FINALIZED", gres)
    pst, pagr = edc_negotiate("provider", PP, G)
    check("provider acting as consumer (its own attributes from the registry) negotiates the GATED offering: %s" % (pst,), pst[0] == "FINALIZED", pst)
    c, stats = http("GET", REGISTRY + "/admin/stats")
    say("   registry served identity attribute lookups to the EDCs so far: %s" % stats["served"])
    check("the EDCs really call the registry (provider and consumer counters above zero)", stats["served"]["provider"] > 0 and stats["served"]["consumer"] > 0, stats)

    # --------------------------------------------------------------- act 3
    step("ACT 3. Off-boarding (factory build): the GA operator off-boards the provider")
    op = token(OF_KC, "operator1", "offboarding-tests")
    reason = {"reason": "Provider asked to leave the data space, demo case GA-%s, letter of 5 December 2026." % RUN}

    def offboard(pid):
        c, d = http("POST", "%s/v1/participants/%s/offboardings" % (OF_API, pid), reason, {"Authorization": "Bearer " + op}, timeout=90)
        return c, d

    def show(c, d):
        if isinstance(d, dict):
            say("   HTTP %s result %s, participant status %s" % (c, d.get("result"), (d.get("participant") or {}).get("status")))
            for k in d.get("checks", []):
                say("     check %-30s %s%s" % (k["check"], k["outcome"], (" (found %s)" % k["count"]) if k.get("count") is not None else ""))
            say("     revokedCredentials %s disabledAccounts %s notification %s" % (d.get("revokedCredentials"), d.get("disabledAccounts"), d.get("notification")))
        else:
            say("   HTTP %s %s" % (c, str(d)[:300]))

    def program_from_real_state(label):
        ags, active, negs = real_counts(PP, "provider")
        sds = active_sds(PP)
        say("   REAL state read by the glue: provider EDC agreements %d (%d not recorded as ended), non-final negotiations %d, active SDs in the federated catalogue %d"
            % (len(ags), len(active), len(negs), len(sds)))
        program_counts(PP, "agent-r.example", len(active), len(negs), len(sds))
        return len(active), len(negs), len(sds)

    step("ACT 3, attempt 1: the real agreement is still active")
    n_ag, n_neg, n_sd = program_from_real_state("attempt 1")
    c, d = offboard(PP)
    show(c, d)
    check("attempt 1 is STOPPED because of the active agreement(s) and the published offering", c == 201 and d.get("result") == "STOPPED" and (d.get("participant") or {}).get("status") == "ACTIVE", "%s %s" % (c, d))
    outs = {k["check"]: k["outcome"] for k in d.get("checks", [])} if isinstance(d, dict) else {}
    check("both checks failed (ACTIVE_CONTRACTS, ACTIVE_RESOURCE_DESCRIPTIONS)", outs.get("ACTIVE_CONTRACTS") == "FAILED" and outs.get("ACTIVE_RESOURCE_DESCRIPTIONS") == "FAILED", outs)
    c, a = http("GET", REGISTRY + "/provider/participant/identityAttributes")
    check("provider keeps its identity attributes while STOPPED (status still ACTIVE)", sorted(x["code"] for x in a) == PATTRS, a)

    step("ACT 3, wind-down in the real stack: the provider withdraws its offering and the agreements are ended")
    for sid in active_sds(PP):
        c, _ = http("POST", "%s/self-descriptions/%s/revoke" % (FC, urllib.parse.quote(sid, safe="")), headers={"User-Agent": "x", "User-Attributes": '["DATA_PROVIDER_PUBLISHER"]'})
        check("provider revokes its self-description %s in the federated catalogue" % sid, c == 200, c)
    cq = http("GET", ROUTER + "/api/search/v1/selfDescriptions?q=Demo")[1]
    check("no active SD of the provider is left in the federated catalogue", len(active_sds(PP)) == 0)
    say("   consumer search after the withdrawal: totalCount %s" % (cq.get("totalCount") if isinstance(cq, dict) else cq))
    check("the consumer's catalogue search no longer finds the offering of THIS provider", not isinstance(cq, dict) or PP not in json.dumps(cq))
    ags = provider_agreements(PP)
    for a in ags:
        c, _ = edc("provider", "DELETE", "/v3/contractagreements/" + a["@id"])
        break
    say("   EDC 1.1.3 has no way to end an agreement: DELETE contractagreements answered HTTP %s, no terminate operation exists." % c)
    c2, d2 = edc("provider", "DELETE", "/v3/assets/" + asset)
    say("   Deleting the agreed asset is refused too: HTTP %s %s" % (c2, str(d2)[:140]))
    check("EDC refuses to delete an agreed asset (409)", c2 == 409, c2)
    finding("EDC connector-be 1.1.3 cannot end or delete a contract agreement (DELETE gives %s, no terminate), and an asset with an agreement cannot be deleted (409)." % c)
    LEDGER["ended"] = [a["@id"] for a in ags]
    say("   FALLBACK (simulated): agreements %s are recorded as ended in the glue's Contract Manager ledger. The count the Off-boarding build asks for is" % LEDGER["ended"])
    say("   'provider EDC agreements not ended in the ledger' plus 'non-final provider negotiations'.")

    step("ACT 3, attempt 2: nothing active is left")
    program_from_real_state("attempt 2")
    c, d = offboard(PP)
    show(c, d)
    check("attempt 2 is COMPLETED, provider OFFBOARDED", c == 201 and d.get("result") == "COMPLETED" and d["participant"]["status"] == "OFFBOARDED", "%s %s" % (c, d))
    OFFB_ID = d.get("id") if isinstance(d, dict) else None
    c, g = http("GET", "%s/v1/participants/%s/offboardings/%s" % (OF_API, PP, OFFB_ID), headers={"Authorization": "Bearer " + op})
    check("the recorded attempt can be read back (getOffboarding)", c == 200 and g.get("result") == "COMPLETED", c)
    c, p = http("GET", OF_STUBS + "/idp/tier1/v2/participants/" + PP)
    check("Identity Provider stub now holds the provider as OFFBOARDED (moved by the Off-boarding service)", p.get("status") == "OFFBOARDED", p)
    c, d = offboard(PP)
    check("a repeated off-boarding is refused with 409 invalidState", c == 409, "%s %s" % (c, str(d)[:120]))

    # --------------------------------------------------------------- effects
    step("ACT 3, effect in the real stack: what does the off-boarding change?")
    c, a = http("GET", REGISTRY + "/provider/participant/identityAttributes")
    check("participant registry answers NO identity attributes for the off-boarded provider", c == 200 and a == [], "%s %s" % (c, a))
    c, a = http("GET", REGISTRY + "/consumer/participant/identityAttributes")
    check("participant registry still answers the consumer's attributes", sorted(x["code"] for x in a) == CATTRS, a)
    say("   (the EDCs read the registry on every outgoing DSP message, so the change is live without a restart)")
    say("")
    say("   OFFB-31 (AD-26 b) is on: both connectors read the participant status and refuse a counterparty that is not Active.")
    time.sleep(12)  # the demo's status cache is 10 s; the consumer last saw the provider as ACTIVE in act 2
    # E1 catalogue, consumer -> provider (OFFB-31 AC3: refused at the consumer before sending)
    c, cat = edc("consumer", "POST", "/v3/catalog/request", {"@context": {"@vocab": V}, "@type": "CatalogRequest", "counterPartyAddress": "http://edc-provider:19194/protocol", "protocol": "dataspace-protocol-http"})
    ds = (cat.get("dcat:dataset") if isinstance(cat, dict) else None) or []
    ds = ds if isinstance(ds, list) else [ds]
    e1 = [x["@id"] for x in ds]
    say("   E1 catalogue request consumer -> off-boarded provider: HTTP %s, %d dataset(s)" % (c, len(e1)))
    check("OFFB-31 AC3: the consumer's connector refuses a catalogue request to the off-boarded provider", c != 200 and not e1, c)
    # E2 new negotiation (AC4)
    n2, st2, ag2 = consumer_negotiate(PP, asset, cdef)
    say("   E2 new negotiation consumer -> off-boarded provider: %s agreement %s" % (st2, ag2))
    check("OFFB-31 AC4: a new negotiation with the off-boarded provider does not finish", st2 != "FINALIZED" and not ag2, st2)
    # E4 old agreement transfer (AC5)
    t4, ts4 = consumer_transfer(AGR)
    say("   E4 new transfer on the agreement made BEFORE the off-boarding: %s (process %s)" % (ts4, t4))
    check("OFFB-31 AC5: a transfer on the old agreement is refused", ts4 != "COMPLETED", ts4)
    # E1b provider -> consumer catalogue (AC1: refused at the consumer, incoming)
    c1b, _ = edc("provider", "POST", "/v3/catalog/request", {"@context": {"@vocab": V}, "@type": "CatalogRequest", "counterPartyAddress": "http://edc-consumer:19194/protocol", "protocol": "dataspace-protocol-http"})
    say("   E1b catalogue request off-boarded provider -> consumer: HTTP %s" % c1b)
    check("OFFB-31 AC1: the consumer's connector refuses an incoming request from the off-boarded provider", c1b != 200, c1b)
    nerr = docker_log_count("simpl-real-edc-consumer-1", "ParticipantAgent.<init>")
    rin = docker_log_count("simpl-real-edc-consumer-1", "OFFB-31: incoming message from")
    rout = docker_log_count("simpl-real-edc-consumer-1", "OFFB-31: outgoing message to")
    say("   Consumer connector log: %d refusals of incoming messages, %d of outgoing messages, %d NullPointerException traces" % (rin, rout, nerr))
    check("OFFB-31: refusals are logged in the consumer's connector", rin > 0 and rout > 0, (rin, rout))
    check("OFFB-31 AC10: no NullPointerException in the consumer's connector", nerr == 0, nerr)
    finding("With OFFB-31 the off-boarding reaches the connector: the consumer's connector refuses the off-boarded provider in both directions, "
            "also on the agreement made before (%d incoming, %d outgoing refusals). Running transfers are not covered (step 2 known limit)." % (rin, rout))
    c, stats = http("GET", REGISTRY + "/admin/stats")
    say("   registry served identity attribute lookups to the EDCs so far: %s" % stats["served"])
    check("the EDCs really call the registry (provider and consumer counters above zero)", stats["served"]["provider"] > 0 and stats["served"]["consumer"] > 0, stats)

    # --------------------------------------------------------------- summary
    step("SUMMARY")
    say("run %s, %d seconds" % (RUN, time.time() - t0))
    say("provider participant id %s" % PP)
    say("consumer participant id %s" % CP)
    say("first offering agreement %s, transfer process %s (%s)" % (AGR, tid, ts))
    say("off-boarding attempt 2 id %s" % OFFB_ID)
    for f in FINDINGS:
        say("FINDING " + f)
    mem = memory_mib()
    say("memory (docker stats, MiB): %s, total %.1f GiB" % ({k: round(v) for k, v in mem.items()}, sum(mem.values()) / 1024))
    bad = [l for l, ok in RESULTS if not ok]
    say("%d checks, %d failed" % (len(RESULTS), len(bad)))
    for b in bad:
        say("  FAILED: " + b)
    say("STORY PASSED" if not bad else "STORY FAILED")
    json.dump({"run": RUN, "provider": PP, "consumer": CP, "agreement": AGR, "transfer": tid, "offboarding": OFFB_ID, "findings": FINDINGS,
               "checks": [{"label": l, "ok": ok} for l, ok in RESULTS]}, open(os.path.join(HERE, "last-story-iaa.json"), "w"), indent=1)
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
