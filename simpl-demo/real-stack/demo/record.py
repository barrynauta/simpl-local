#!/usr/bin/env python3
"""Phase 4: record the captioned demo video of one participant's life in a data space, through the real UIs.
Reuses the helpers of run-story.py (APIs, stub programming, real counts). Needs the three stacks up (demo/clean-start.sh, record.sh does that first).
Usage: python record.py [--acts title,1,2,3,4,close]     (default: all; acts 2 to 4 need the state saved by act 1 in demo/clips/state.json)
Output: demo/clips/<act>.webm (one clip per act), then record.sh joins them into demo/demo.mp4. Run with the venv that has playwright."""
import argparse, base64, re, importlib.util, json, os, subprocess, sys, time, urllib.parse
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from reclib import Rec

spec = importlib.util.spec_from_file_location("run_story", os.path.join(HERE, "run-story.py"))
rs = importlib.util.module_from_spec(spec)
spec.loader.exec_module(rs)
http, edc, edc_list = rs.http, rs.edc, rs.edc_list
CLIPS = os.path.join(HERE, "clips")
STATE = os.path.join(CLIPS, "state.json")
OB_UI, OF_UI, CAT_UI = "http://localhost:24633", "http://localhost:24733", "http://localhost:38100"
SUF = os.environ.get("REC_SUFFIX", "")  # only for development re-runs on the same stack (organisation names are unique)
PROV_ORG, CONS_ORG = "Aurora Data Services" + SUF, "Meridian Analytics" + SUF
OFFER = "Aurora open data feed" + SUF
S = {}  # state shared between acts, saved in clips/state.json


def save():
    json.dump(S, open(STATE, "w"), indent=1)


def load():
    S.update(json.load(open(STATE)))
    rs.AGENT_CRED = S["agent_cred"]
    rs.T_LINK = S["t_link"]
    rs.LEDGER["ended"] = S.get("ledger", [])


def term(rec, title, lines, caption="", secs=None, say=None):
    rec.card("term", title, lines, caption, secs, say)


def short(x, n=8):
    return str(x)[:n] + "..." if x else str(x)


def login(rec, user, base_url, path="/"):
    pg = rec.page
    pg.goto(base_url + path)
    pg.wait_for_selector("#username", timeout=30000) if "realms" in pg.url or pg.locator("[data-testid=access-portal]").count() == 0 else None
    if pg.locator("[data-testid=access-portal]").count():
        rec.click(pg.locator("[data-testid=access-portal]"))
    pg.wait_for_selector("#username", timeout=30000)
    rec.type(pg.locator("#username"), user)
    rec.type(pg.locator("#password"), user + "-pw")
    rec.click(pg.locator("#kc-login"), 0.5)


def find_request(org, tok):
    c, d = rs.ob("GET", "/v1/onboardingRequests?size=100", tok)
    items = d if isinstance(d, list) else (d or {}).get("content", [])
    return next((r for r in items if r.get("organization") == org), None)


# ---------------------------------------------------------------- title and closing cards
def act_title(rec):
    pg = rec.start("00-title")
    pg.goto("data:text/html,<body style='margin:0'></body>")
    rec.card("text", "One participant's life in a data space", [
        ("sub", "Join, publish, share, leave. Through the real user interfaces."),
        ("", ""),
        ("", "The Onboarding and Off-boarding components were generated from specifications by an AI spec factory."),
        ("", "The rest is the published Simpl-Open R4.1 stack, with IAA, monitoring and logging switched off."),
    ], "", 9, say="One participant's life in a data space: it joins, publishes, shares data, and leaves. All of it through the real user "
       "interfaces. The Onboarding and Off-boarding components were generated from their specifications by an AI spec factory. "
       "The rest is the published Simpl-Open R4.1 stack, with identity and access, monitoring and logging switched off.")
    rec.card("term", "What you will see, and what you will not", [
        ("hd", "BUILT BY THE AI SPEC FACTORY"),
        ("ok", "The Off-boarding service and its UI: 18 stories, run 4 tests 282 of 308 passed"),
        ("ok", "The Onboarding service and its UI"),
        ("", ""),
        ("hd", "REAL: THE PUBLISHED SIMPL-OPEN R4.1 STACK"),
        ("ok", "Catalogue, SD tooling, EDC connectors, contract negotiation, data transfer"),
        ("", ""),
        ("hd", "STUBBED, NOT BUILT"),
        ("bad", "The changes off-boarding needs in other components: 13 stories in"),
        ("bad", "Identity Provider, Catalogue, Contract Manager, Onboarding, Users and Roles,"),
        ("bad", "and every agent and connector. Listed at the end."),
        ("", ""),
        ("hd", "NOT IN THIS DEMO"),
        ("bad", "Production readiness: SC-1 CI, Helm, integration environments, security review"),
    ], "This is not the full off-boarding change request.", 17,
       say="What you will see, and what you will not. The spec factory built the Off-boarding service with its user interface, and "
           "the Onboarding service. The catalogue, the connectors, contract negotiation and data transfer are the real, published "
           "Simpl-Open stack. The changes that off-boarding needs in other components are stubbed, not built. They are listed at the "
           "end. And this is not production ready. So this is not the full off-boarding change request.")
    rec.stop()


def act_close(rec):
    pg = rec.start("90-close")
    pg.goto("data:text/html,<body style='margin:0'></body>")
    rec.card("term", "What the factory built, and what is real", [
        ("hd", "BUILT BY THE AI SPEC FACTORY"),
        ("ok", "Off-boarding service and UI: 18 stories, run 4 tests 282 of 308 passed (92%)"),
        ("ok", "Onboarding service and UI"),
        ("", ""),
        ("hd", "REAL: SIMPL-OPEN R4.1 IMAGES"),
        ("ok", "Catalogue, SD tooling, EDC connectors, DSP, negotiation, transfer"),
        ("ok", "Every count the off-boarding checks read: from the real EDC and catalogue"),
        ("", ""),
        ("hd", "PATCHED FOR THIS DEMO ONLY"),
        ("dim", "Connector status check (OFFB-31): a patch in connector-be 1.1.3,"),
        ("dim", "written for the demo, not built by the factory, not released"),
    ], "", 13, say="To sum up. The factory built the Off-boarding service and its user interface, and the Onboarding service. The "
                   "catalogue, the connectors, negotiation and transfer are real Simpl-Open images, and every count the off-boarding "
                   "checks read came from them. One patch, the status check in the connector, was written for this demo only.")
    rec.card("term", "Not built: what off-boarding needs from other components", [
        ("hd", "STUBBED, NOT BUILT (13 stories)"),
        ("bad", "Identity Provider: status, refuse new credentials, record agents (OFFB-13 to 17)"),
        ("bad", "Catalogue: count active offerings, block publishing when not Active (OFFB-21, 22)"),
        ("bad", "Contract Manager: count active contracts, governance authority only (OFFB-23, 24)"),
        ("bad", "Onboarding, Users and Roles: record and disable the accounts (OFFB-28, 29)"),
        ("bad", "Every agent and connector: contract check, refuse non-active (OFFB-30, 31)"),
        ("hd", "SIMULATED"),
        ("bad", "Contract ledger that ends agreements (EDC 1.1.3 cannot end one)"),
        ("bad", "Identity attribute registry, signature and quality scoring stubs"),
        ("hd", "ASSUMED"),
        ("bad", "IAA answers O1, O2, O6, O7: not yet confirmed by the owners"),
        ("hd", "NOT IN SCOPE"),
        ("bad", "Production readiness: SC-1 CI, Helm, integration environments, security review"),
    ], "So this is not the full off-boarding change request.", 20,
       say="Not built: the changes that off-boarding needs in other components, thirteen stories. They are stubbed. The contract "
           "ledger and some registries are simulated, and some answers of the identity team are assumed. Production readiness is "
           "not in scope. So this is not the full off-boarding change request.")
    rec.card("text", "Where the code is", [
        ("sub", "simpl-demo, branch offboarding"),
        ("", "real-stack/README.md and PHASE3-LOG.md: what runs, what is simulated, findings"),
        ("", "real-stack/demo/clean-start.sh, run-story.py, record.sh: run it yourself"),
        ("", "builds/onboarding and builds/offboarding: the generated components"),
    ], "", 9, say="Where the code is: in the simpl-demo folder, on the offboarding branch. The scripts to run this demo yourself, and "
                  "the generated components, are all there.")
    rec.stop()


# ---------------------------------------------------------------- act 1: onboarding in the Onboarding UI
def act1_prepare():
    S["agent_cred"] = http("GET", rs.OF_AGENTS + "/test-fixtures/agent-credential-id", raw=True)[1].decode().strip()
    rs.AGENT_CRED = S["agent_cred"]
    mgr = rs.token(rs.OB_KC, "manager1", "onboarding-tests")
    rs.ensure_template(mgr, "APPLICATION_PROVIDER", ["APPLICATION_PROVIDER", "CONSUMER"])
    rs.ensure_template(mgr, "CONSUMER", ["CONSUMER"])
    save()


def act1(rec):
    act1_prepare()
    pdf = os.path.join(CLIPS, "statute.pdf")
    open(pdf, "wb").write(rs.PDF)
    pg = rec.start("10-onboarding", "Act 1  Onboarding")
    rec.caption("Act 1. A company wants to join the data space as a provider. It uses the Onboarding UI.", 4)
    login(rec, "applicant1", OB_UI)
    pg.wait_for_selector("[data-testid=nav-my-requests], #organization", timeout=30000)
    pg.wait_for_timeout(1500)
    if "create-onboarding-request" not in pg.url and pg.locator("[data-testid=create-request]").count() == 0:
        pg.goto(OB_UI + "/onboarding/application/create-onboarding-request")  # only in development re-runs: the applicant already has a request
    if pg.locator("#organization").count() == 0 and pg.locator("[data-testid=create-request]").count():
        rec.caption("The applicant starts a new onboarding request.", 2.5)
        rec.click(pg.locator("[data-testid=create-request]").first)
        pg.wait_for_selector("#organization")
    rec.caption("Organisation, contact e-mail, and the type of participant.", 2)
    rec.type(pg.locator("#organization"), PROV_ORG)
    rec.type(pg.locator("#contact-email"), "contact@aurora-data.example")
    rec.hl(pg.locator("#participant-type"))
    pg.select_option("#participant-type", "APPLICATION_PROVIDER")
    rec.hold(1)
    rec.click(pg.locator("[data-testid=create-submit]"))
    pg.wait_for_selector("[data-testid=request-detail]")
    rec.caption("The request exists. The template asks for one document: the company statute.", 4)
    pg.locator("[data-testid=document-upload]").first.set_input_files(pdf)
    pg.wait_for_selector("[data-testid=document-filename]", timeout=20000)
    rec.caption("The applicant uploads the statute as a PDF.", 3)
    rec.click(pg.locator("[data-testid=submit-request]"))
    pg.wait_for_selector("[data-testid=submit-dialog]")
    rec.caption("Then submits the request for review.", 2.5)
    rec.click(pg.locator("[data-testid=submit-dialog] [data-testid=dialog-confirm]"))
    rec.hold(2.5)
    rec.caption("Status after submit. The document is checked by the automatic rules first.", 4)
    rec.click(pg.locator("[data-testid=logout]"), 0.4)
    rec.no_caption()
    # the consumer organisation joins too, off screen, through the API (same build)
    toks = {u: rs.token(rs.OB_KC, u, "onboarding-tests") for u in ("applicant2", "notary1")}
    cons = rs.onboard(CONS_ORG, "CONSUMER", "applicant2", ["CONSUMER"], toks)
    S["cp"] = cons["participantId"]
    login(rec, "notary1", OB_UI)
    pg.wait_for_selector("[data-testid=request-table], [data-testid=filters]", timeout=30000)
    rec.caption("Now the notary of the data space opens the list of requests.", 3.5)
    link = pg.get_by_role("link", name=PROV_ORG)
    link.wait_for(timeout=30000)
    rec.click(link)
    pg.wait_for_selector("[data-testid=request-detail]")
    # wait until the rule engine is done and the request is IN_REVIEW
    for _ in range(40):
        pg.reload() if _ and "In review" not in pg.locator("[data-testid=detail-status]").inner_text() and _ % 5 == 0 else None
        if "review" in pg.locator("[data-testid=detail-status]").inner_text().lower():
            break
        pg.wait_for_timeout(1000)
    rec.caption("The notary reads the request and the uploaded statute.", 4)
    tok = rs.token(rs.OB_KC, "notary1", "onboarding-tests")
    req = find_request(PROV_ORG, tok)
    attrs_txt = pg.locator("[data-testid=recap-identity-attributes]").inner_text() if pg.locator("[data-testid=recap-identity-attributes]").count() else ""
    if "APPLICATION_PROVIDER" not in attrs_txt:  # not expected: the template carries them. Fallback: set them through the API
        rs.ob("PUT", "/v1/onboardingRequests/%s/identityAttributes" % req["id"], tok, [{"code": a} for a in ("APPLICATION_PROVIDER", "CONSUMER")])
        S.setdefault("fallbacks", []).append("identity attributes set through the API")
        pg.reload()
        pg.wait_for_selector("[data-testid=request-detail]")
    rec.hl(pg.locator("[data-testid=recap-identity-attributes]"), 1.2)
    rec.caption("The template already carries the identity attributes: this participant may provide and consume.", 5)
    rec.click(pg.locator("[data-testid=approve]"))
    pg.wait_for_selector("[data-testid=approve-dialog]")
    rec.caption("And approves.", 2)
    rec.click(pg.locator("[data-testid=approve-dialog] [data-testid=dialog-confirm]"))
    pg.wait_for_selector("[data-testid=detail-status]:has-text('Approved')", timeout=30000)
    rec.hold(1.5)
    req = find_request(PROV_ORG, tok)
    S["pp"] = req["participantId"]
    rec.caption("Approved. From now on this organisation has an identity: the participant id %s." % req["participantId"], 6,
                say="Approved. From now on this organisation has an identity: the participant id you see here.")
    rec.stop()
    save()
    print("provider id", S["pp"], "consumer id", S["cp"])


# ---------------------------------------------------------------- off-screen preparation: link and publish
def program_list(PP, CP):
    """The Off-boarding UI lists participants from the Identity Provider stub. The list follows the state of the provider's scenario."""
    js = {"Content-Type": "application/json"}
    def item(pid, org, email, status, auth=False):
        it = {"id": pid, "organization": org, "applicantEmail": email, "isAuthority": auth, "status": status,
              "creationTimestamp": "2026-12-05T10:00:00Z", "statusChangeTimestamp": "2026-12-05T10:00:00Z"}
        if status == "ACTIVE" and not auth:
            it["credential"] = {"credentialId": "cred-" + pid, "status": "VALID"}
        return it
    for state, name in (("Started", "ACTIVE"), ("OFFBOARDING", "OFFBOARDING"), ("OFFBOARDED", "OFFBOARDED")):
        items = [item("10ad0000-0000-4000-8000-000000000001", "Demo Governance Authority", "ga@example.eu", "ACTIVE", True),
                 item(PP, PROV_ORG, "contact@aurora-data.example", name), item(CP, CONS_ORG, "contact@meridian-analytics.example", "ACTIVE")]
        rs.wm_put(rs.OF_STUBS, rs.mid(PP, "list-" + name), {"priority": 4, "scenarioName": "idp-" + PP, "requiredScenarioState": state,
                  "request": {"method": "GET", "urlPath": "/idp/tier1/v2/participants"},
                  "response": {"status": 200, "headers": js, "jsonBody": {"page": 0, "pageSize": 100, "total": len(items), "items": items}}})


def link():
    PP, CP = S["pp"], S["cp"]
    rs.program_neighbours(PP, PROV_ORG, "contact@aurora-data.example", ["PROVIDER", "CONSUMER"], "agent-r.example")
    rs.program_neighbours(CP, CONS_ORG, "contact@meridian-analytics.example", ["CONSUMER"], "agent-q.example")
    program_list(PP, CP)
    rs.program_counts(PP, "agent-r.example", 0, 0, 0)
    rs.program_counts(CP, "agent-q.example", 0, 0, 0)
    rs.T_LINK = int(time.time() * 1000)
    S["t_link"] = rs.T_LINK
    env = {"PROVIDER_ID": PP, "CONSUMER_ID": CP, "PROVIDER_ATTRS": "", "CONSUMER_ATTRS": "",
           "PROVIDER_AUTH_URL": "http://registry:8080/provider", "CONSUMER_AUTH_URL": "http://registry:8080/consumer",
           # OFFB-31: switch the connectors' membership check on, against the Off-boarding build's Identity Provider (stands in for I9)
           "MEMBERSHIP_STATUS_URL": "http://host.docker.internal:28480/idp/tier1/v2/participants/{id}"}
    with open(os.path.join(rs.ROOT, ".env"), "w") as f:
        f.write("# written by demo/record.py, removed by demo/clean-start.sh\n" + "".join("%s=%s\n" % kv for kv in env.items()))
    print("   recreating registry, both EDCs and both adapters with the new identity (about 40 seconds)", flush=True)
    r = rs.compose("up", "-d", "registry", "edc-provider", "edc-consumer", "edc-adapter-provider", "edc-adapter-consumer")
    if r.returncode:
        sys.exit("compose up failed: " + r.stderr[-800:])
    rs.wait("provider EDC", lambda: edc("provider", "POST", "/v3/assets/request", rs.QUERY)[0] == 200, 60, 3)
    rs.wait("consumer EDC", lambda: edc("consumer", "POST", "/v3/assets/request", rs.QUERY)[0] == 200, 60, 3)
    rs.wait("adapters", lambda: all(http("GET", u, timeout=5)[0] == 200 for u in ("http://localhost:38086/actuator/health/liveness", "http://localhost:48086/actuator/health/liveness",
                                                                                 "http://localhost:38082/actuator/health/liveness", rs.REGISTRY + "/health")), 60, 3)
    c, d = http("GET", rs.REGISTRY + "/provider/participant/identityAttributes")
    assert [x["code"] for x in d] == ["APPLICATION_PROVIDER", "CONSUMER"], d
    save()


def publish():
    PP = S["pp"]
    jwt = "x." + base64.urlsafe_b64encode(json.dumps({"sub": "demo", "identity_attributes": ["DATA_PROVIDER_PUBLISHER"]}).encode()).rstrip(b"=").decode() + ".x"
    auth = {"Authorization": "Bearer " + jwt}
    payload = subprocess.run([sys.executable, "-I", os.path.join(rs.ROOT, "smoke", "make_payload.py")], env=dict(os.environ, PROVIDER_ID=PP), capture_output=True).stdout
    pj = json.loads(payload)  # a name of its own, so that the search does not also find the smoke test's offering
    pj["sdJson"]["simpl:generalServiceProperties"]["simpl:name"] = OFFER
    pj["sdJson"]["simpl:generalServiceProperties"]["simpl:description"] = "Open data feed of " + PROV_ORG
    payload = json.dumps(pj).encode()
    before = {d["@id"] for d in edc_list("provider", "contractdefinitions")}
    c1, signed = http("POST", rs.SD + "/v1/selfDescriptions/finalized?schemaId=ApplicationOffering", payload, auth, timeout=120)
    assert c1 == 200, (c1, signed)
    c2, pub = http("POST", rs.SD + "/v1/selfDescriptions/publications", signed, auth, timeout=120)
    assert c2 == 200, (c2, pub)
    sds = rs.active_sds(PP)
    new = [d for d in edc_list("provider", "contractdefinitions") if d["@id"] not in before]
    assert len(sds) == 1 and len(new) == 1, (sds, new)
    S.update(sd=sds[0], cdef=new[0]["@id"], asset=new[0]["assetsSelector"]["operandRight"], pub_codes=[c1, c2],
             providedBy=signed["credentialSubject"]["simpl:providerInformation"]["simpl:providedBy"])
    save()


def scroll(pg, y, ms=900):
    pg.evaluate("y => window.scrollTo({top: y, behavior: 'smooth'})", y)
    pg.wait_for_timeout(ms)


# ---------------------------------------------------------------- act 2: publish, find, negotiate, transfer
def act2(rec):
    PP, CP = S["pp"], S["cp"]
    link()
    publish()
    pg = rec.start("20-catalogue", "Act 2  Catalogue and contract")
    pg.goto("data:text/html,<body style='margin:0'></body>")
    term(rec, "The provider publishes its offering (SD tooling has no UI in R4.1, so this is a terminal card with the real answers)", [
        ("dim", "provider id (from the Onboarding approval)   " + PP),
        ("cmd", "$ POST sd-tooling  /v1/selfDescriptions/finalized?schemaId=ApplicationOffering"),
        ("ok", "  HTTP %s  signed self-description, EDC asset and policies created, contract definition registered" % S["pub_codes"][0]),
        ("dim", "  EDC asset             " + S["asset"]),
        ("dim", "  contract definition   " + S["cdef"]),
        ("dim", "  providedBy            " + S["providedBy"]),
        ("cmd", "$ POST sd-tooling  /v1/selfDescriptions/publications"),
        ("ok", "  HTTP %s  stored in the federated catalogue" % S["pub_codes"][1]),
        ("cmd", "$ GET  federated-catalogue  /self-descriptions?statuses=ACTIVE"),
        ("ok", "  1 active self-description of this provider: " + S["sd"]),
    ], "Act 2. The provider publishes an offering. The identity is the participant id from act 1.", 13,
       say="Act 2. The provider publishes an offering. The self-description tooling has no user interface in R4.1, so this card "
           "shows the real answers of the services. The offering carries the participant id from act 1, and lands in the "
           "federated catalogue.")
    pg.goto(CAT_UI + "/")
    pg.wait_for_selector("input[placeholder='Quick search']", timeout=30000)
    rec.caption("Now the consumer opens the catalogue UI of Simpl-Open and searches.", 3.5)
    rec.type(pg.locator("input[placeholder='Quick search']"), "Aurora")
    pg.keyboard.press("Enter")
    pg.wait_for_selector("xpath=//*[normalize-space(text())='%s']" % OFFER, timeout=30000)
    rec.hl(pg.locator("xpath=//*[normalize-space(text())='%s']" % OFFER).first, 1)
    rec.caption("The offering of the new provider is found.", 3)
    rec.click(pg.locator("xpath=(//*[normalize-space(text())='%s']/following::*[normalize-space(text())='More details'])[1]" % OFFER))
    pg.wait_for_selector("button:has-text('Get Data')", timeout=30000)
    rec.caption("Details: price, policies, and the EDC connector of the provider that holds the data.", 4)
    scroll(pg, 1400, 1500)
    rec.hold(1)
    scroll(pg, 0, 800)
    rec.caption("Get Data starts a real contract negotiation between the two connectors.", 3)
    rec.click(pg.locator("button:has-text('Get Data')"))
    nb = pg.locator("#transfer-wizard-next-button")
    pg.wait_for_selector("#transfer-wizard-next-button", timeout=30000)
    rec.caption("Step 1, contract negotiation. The consumer connector asks, the provider connector answers.", 3.5)
    for _ in range(40):
        if nb.is_enabled():
            break
        pg.wait_for_timeout(1000)
    pg.locator("#contract-negotiation-details_header").click()
    pg.wait_for_timeout(600)
    rec.caption("Negotiation finished: the agreement is signed by both connectors.", 4.5)
    rec.click(nb)
    pg.wait_for_selector("select#template-select")
    rec.caption("Step 2, transfer details. The consumer says where the data should go.", 3)
    pg.select_option("select#template-select", index=1)
    pg.wait_for_selector("#properties-consumerEmail")
    rec.type(pg.locator("#properties-consumerEmail"), "data@meridian-analytics.example", 30)
    rec.type(pg.locator("#properties-emailEncryptionKey"), "k" * 32, 15)
    rec.click(nb)
    pg.wait_for_selector("text=Transfer process", timeout=30000)
    for _ in range(40):
        if "Successful" in pg.inner_text("body"):
            break
        pg.wait_for_timeout(1000)
    rec.caption("Step 3, transfer. The data transfer is completed.", 4)
    rec.click(nb)
    rec.no_caption()
    # real states, read from the two EDCs
    cn = [n for n in edc_list("consumer", "contractnegotiations") if n.get("contractAgreementId")]
    cn = sorted(cn, key=lambda n: n.get("createdAt", 0))[-1]
    ags = rs.provider_agreements(PP)
    S["agr"] = cn["contractAgreementId"]
    S["neg"] = cn["@id"]
    trs = [t for t in edc_list("consumer", "transferprocesses") if t.get("contractId") == S["agr"] or t.get("correlationId") == S["agr"]] or edc_list("consumer", "transferprocesses")
    S["tid"] = trs[-1]["@id"]
    S["tstate"] = trs[-1]["state"]
    pa = [a for a in ags if a["@id"] == S["agr"]]
    term(rec, "What the two connectors hold now (read from the EDC management APIs)", [
        ("cmd", "$ POST consumer-edc /management/v3/contractnegotiations/request"),
        ("ok", "  negotiation  %s   state %s" % (cn["@id"], cn["state"])),
        ("dim", "  agreement    " + S["agr"]),
        ("cmd", "$ POST provider-edc /management/v3/contractagreements/request"),
        ("ok", "  agreement    %s" % S["agr"]),
        ("dim", "  providerId   " + (pa[0].get("providerId", "?") if pa else "?")),
        ("dim", "  consumerId   " + (pa[0].get("consumerId", "?") if pa else "?")),
        ("cmd", "$ POST consumer-edc /management/v3/transferprocesses/request"),
        ("ok", "  transfer     %s   state %s" % (S["tid"], S["tstate"])),
        ("", ""),
        ("hd", "Both ids are the participant ids from act 1."),
    ], "The UI shows the result. The connectors agree: one agreement, one completed transfer.", 12,
       say="What the two connectors hold now, read from their management APIs. They agree: one contract agreement, and one "
           "completed transfer. Both ids in the agreement are the participant ids from act 1.")
    rec.stop()
    save()


# ---------------------------------------------------------------- act 3: off-boarding in the Off-boarding UI
def program_counts_real(PP, label):
    ags, active, negs = rs.real_counts(PP, "provider")
    sds = rs.active_sds(PP)
    print("   REAL state read for %s: agreements %d (not ended %d), open negotiations %d, active SDs %d" % (label, len(ags), len(active), len(negs), len(sds)), flush=True)
    rs.program_counts(PP, "agent-r.example", len(active), len(negs), len(sds))
    return len(ags), len(active), len(negs), len(sds)


def offboard_in_ui(rec, org, expect, reason):
    pg = rec.page
    pg.wait_for_selector("tr[data-participant-id]", timeout=30000)
    btn = pg.get_by_role("button", name="Off-board " + org)
    rec.click(btn)
    dlg = pg.get_by_role("dialog")
    dlg.get_by_label("Reason or case reference (required)").wait_for()
    rec.caption("The operator gives a reason, as the form requires.", 2.5)
    rec.type(dlg.get_by_label("Reason or case reference (required)"), reason, 22)
    rec.click(dlg.get_by_role("button", name="Off-board", exact=True))
    dlg.get_by_text(expect).wait_for(timeout=85000)


def act3(rec):
    PP = S["pp"]
    n_ag, n_active, n_neg, n_sd = program_counts_real(PP, "attempt 1")
    S["counts1"] = [n_ag, n_active, n_neg, n_sd]
    pg = rec.start("30-offboarding", "Act 3  Off-boarding", scale=1.3)  # the UI is small at 1920 wide: zoom for the video
    rec.caption("Act 3. The provider asks to leave. The operator of the data space uses the Off-boarding UI.", 4.5)
    login(rec, "operator1", OF_UI, "/identity-provider/participants")
    pg.wait_for_selector("tr[data-participant-id]", timeout=40000)
    rec.hl(pg.locator("tr[data-participant-id='%s']" % PP), 1)
    rec.caption("The list shows every participant and its status. The provider is Active.", 4)
    reason = "Provider asked to leave the data space, case GA-2026-12-05."
    offboard_in_ui(rec, PROV_ORG, "Off-boarding stopped: nothing has changed", reason)
    rec.hold(1)
    rec.caption("Attempt 1 is STOPPED, on purpose: a participant with active contracts or published offerings cannot leave.", 6.5)
    rec.caption("Nothing has changed. The provider first has to wind down its business.", 4.5)
    rec.caption("The counts came from the real connector and the real catalogue, not from a fixture.", 5)
    rec.page.get_by_role("dialog").get_by_role("button", name="Close").click()
    pg.wait_for_timeout(500)
    rec.no_caption()
    term(rec, "Where the counts came from (read from the real stack right before the attempt)", [
        ("cmd", "$ POST provider-edc /management/v3/contractagreements/request"),
        ("bad", "  %d agreement(s) of this provider that nobody has ended  -> check ACTIVE_CONTRACTS fails" % n_active),
        ("cmd", "$ GET  federated-catalogue /self-descriptions?statuses=ACTIVE  (providedBy = provider id)"),
        ("bad", "  %d active self-description(s)  -> check ACTIVE_RESOURCE_DESCRIPTIONS fails" % n_sd),
        ("dim", "A small glue script hands these two numbers to the stub agents the Off-boarding service asks."),
    ], "The service answers from what its agents report. Here the agents report what the real stack holds.", 11,
       say="Where the counts came from. The provider's connector holds an agreement that nobody has ended, and the catalogue holds "
           "an active offering. So both checks fail. The service answers from what its agents report. Here, the agents report "
           "what the real stack holds.")
    # wind-down in the real stack
    sd_ids = rs.active_sds(PP)
    codes = []
    for sid in sd_ids:
        c, _ = http("POST", "%s/self-descriptions/%s/revoke" % (rs.FC, urllib.parse.quote(sid, safe="")), headers={"User-Agent": "x", "User-Attributes": '["DATA_PROVIDER_PUBLISHER"]'})
        codes.append(c)
    cq = http("GET", rs.ROUTER + "/api/search/v1/selfDescriptions?q=" + urllib.parse.quote(OFFER))[1]
    total = cq.get("totalCount") if isinstance(cq, dict) else cq
    S["revoke_codes"], S["search_after"] = codes, total
    term(rec, "The provider withdraws its offering (real call to the federated catalogue)", [
        ("cmd", "$ POST federated-catalogue /self-descriptions/%s/revoke" % (sd_ids[0] if sd_ids else "?")),
        ("ok", "  HTTP %s  self-description revoked" % (codes[0] if codes else "?")),
        ("cmd", "$ GET  catalogue UI search API  ?q=<offering name>  (the consumer's view)"),
        ("ok", "  totalCount %s  the offering is gone from the catalogue" % total),
    ], "The provider revokes its offering. The catalogue no longer shows it.", 8)
    ags = rs.provider_agreements(PP)
    c405, _ = edc("provider", "DELETE", "/v3/contractagreements/" + ags[0]["@id"])
    c409, d409 = edc("provider", "DELETE", "/v3/assets/" + S["asset"])
    rs.LEDGER["ended"] = [a["@id"] for a in ags]
    S["ledger"] = rs.LEDGER["ended"]
    S["end_codes"] = [c405, c409]
    term(rec, "Ending the agreement: honest version", [
        ("cmd", "$ DELETE provider-edc /management/v3/contractagreements/%s" % ags[0]["@id"]),
        ("bad", "  HTTP %s  EDC 1.1.3 cannot end or delete a contract agreement, and has no terminate operation" % c405),
        ("cmd", "$ DELETE provider-edc /management/v3/assets/%s" % S["asset"]),
        ("bad", "  HTTP %s  an asset with an agreement cannot be deleted" % c409),
        ("", ""),
        ("hd", "SIMULATED: the agreement is recorded as ended in a contract ledger kept by our glue."),
        ("dim", "The real Contract Manager agent is not in this stack. The EDC itself is not told."),
    ], "EDC 1.1.3 cannot end an agreement. So the end is recorded in a simulated contract ledger.", 12,
       say="Ending the agreement, the honest version. The connector cannot end or delete a contract agreement. So the end is "
           "recorded in a simulated contract ledger. The real Contract Manager agent is not in this stack.")
    program_counts_real(PP, "attempt 2")
    pg.bring_to_front()
    rec.caption("Back in the Off-boarding UI. The operator tries again.", 3)
    rec.click(pg.get_by_role("button", name="Off-board " + PROV_ORG))
    dlg = pg.get_by_role("dialog")
    dlg.get_by_label("Reason or case reference (required)").wait_for()
    rec.type(dlg.get_by_label("Reason or case reference (required)"), reason, 12)
    rec.click(dlg.get_by_role("button", name="Off-board", exact=True))
    dlg.get_by_text(PROV_ORG + " is offboarded").wait_for(timeout=85000)
    rec.hold(1)
    rec.caption("Attempt 2 is COMPLETED. Credentials revoked, accounts disabled, e-mail to the participant queued.", 7)
    dlg.get_by_role("button", name="Close").click()
    pg.wait_for_timeout(1500)
    rec.caption("The participant is now Offboarded.", 3.5)
    rec.stop()
    save()


# ---------------------------------------------------------------- act 4: what the off-boarding changed in the real stack
def act4(rec):
    PP, CP = S["pp"], S["cp"]
    asset, cdef, AGR = S["asset"], S["cdef"], S["agr"]
    time.sleep(12)  # the demo's status cache is 10 s; the consumer last saw the provider as ACTIVE in act 2
    c, cat = edc("consumer", "POST", "/v3/catalog/request", {"@context": {"@vocab": rs.V}, "@type": "CatalogRequest", "counterPartyAddress": "http://edc-provider:19194/protocol", "protocol": "dataspace-protocol-http"})
    ds = (cat.get("dcat:dataset") if isinstance(cat, dict) else None) or []
    ds = ds if isinstance(ds, list) else [ds]
    e1 = [x["@id"] for x in ds]
    print("   E1 catalogue request consumer -> provider: HTTP %s, %s" % (c, e1), flush=True)
    n2, st2, ag2 = rs.consumer_negotiate(PP, asset, cdef)
    print("   E2 negotiation %s %s" % (n2, st2), flush=True)
    t4, ts4 = rs.consumer_transfer(AGR)
    print("   E4 transfer %s %s" % (t4, ts4), flush=True)
    c1b, _ = edc("provider", "POST", "/v3/catalog/request", {"@context": {"@vocab": rs.V}, "@type": "CatalogRequest", "counterPartyAddress": "http://edc-consumer:19194/protocol", "protocol": "dataspace-protocol-http"})
    print("   E1b catalogue request provider -> consumer: HTTP %s" % c1b, flush=True)
    lg = subprocess.run(["docker", "logs", "simpl-real-edc-consumer-1"], capture_output=True, text=True)
    txt = (lg.stdout + lg.stderr).splitlines()
    refused = [l for l in txt if "OFFB-31:" in l]
    rin = sum("incoming message from" in l for l in refused)
    rout = sum("outgoing message to" in l for l in refused)
    nerr = sum("ParticipantAgent.<init>" in l for l in txt)
    def tail(l):
        l = re.sub(r"\x1b\[[0-9;]*m|\[0m", "", l)
        i = l.find("OFFB-31:")
        return l[i:i + 120].strip()
    sample = [tail(l) for l in refused[-2:]]
    S["evidence"] = {"e1": [c, e1], "e2": [n2, st2], "e4": [t4, ts4], "e1b": c1b, "refused_in": rin, "refused_out": rout, "npe": nerr}
    save()
    pg = rec.start("40-effect", "Act 4  After off-boarding")
    pg.goto("data:text/html,<body style='margin:0'></body>")
    rec.card("text", "Act 4. Does the off-boarded provider still take part?", [
        ("sub", "No. Every connector checks the participant status."),
        ("", "A counterparty that is not Active is refused, in both directions."),
        ("", ""),
        ("sub", "Where this comes from in the specification:"),
        ("", "requirement OB-R17, decision ADR-001, story OFFB-31 with 12 criteria."),
    ], "Act 4. After off-boarding, the connectors refuse to deal with the off-boarded provider.", 11,
       say="Act 4. Does the off-boarded provider still take part? No. Every connector checks the participant status, and refuses "
           "a counterparty that is not active, in both directions. This comes from the specification: one requirement, one "
           "decision, and one story with twelve criteria.")
    term(rec, "The consumer asks the off-boarded provider (real output, after COMPLETED)", [
        ("cmd", "$ POST consumer-edc /management/v3/catalog/request   counterPartyAddress = provider"),
        ("ok" if c != 200 and not e1 else "bad", "  HTTP %s   %d dataset(s)   refused before anything is sent" % (c, len(e1))),
        ("cmd", "$ POST contract-consumption /v1/contracts   (a new negotiation)"),
        ("ok" if st2 != "FINALIZED" else "bad", ("  refused: HTTP 502 from the connector adapter, no negotiation started" if not n2 else "  negotiation %s   state: %s   agreement: %s" % (short(n2, 13), st2, ag2 or "none"))),
        ("cmd", "$ POST contract-consumption /v1/transfers   (a transfer on the agreement made BEFORE the off-boarding)"),
        ("ok" if ts4 != "COMPLETED" else "bad", ("  refused at once: %s, no transfer created" % ts4[:8]) if not t4 else "  transfer %s   state: %s" % (short(t4, 13), ts4 or "none")),
    ], "The consumer's connector refuses to deal with the off-boarded provider, also on the old agreement.", 13,
       say="The consumer asks the off-boarded provider. The catalogue request is refused before anything is sent. A new "
           "negotiation is refused. And a transfer on the agreement made before the off-boarding is refused at once.")
    term(rec, "The off-boarded provider asks the consumer (real output)", [
        ("cmd", "$ POST provider-edc /management/v3/catalog/request   counterPartyAddress = consumer"),
        ("ok" if c1b != 200 else "bad", "  HTTP %s   the consumer's connector refuses the incoming request" % c1b),
        ("cmd", "$ docker logs simpl-real-edc-consumer-1 | grep OFFB-31"),
        ("ok", "  %d incoming and %d outgoing messages refused" % (rin, rout)),
    ] + [("dim", "  " + l) for l in sample] + [
        ("cmd", "$ docker logs simpl-real-edc-consumer-1 | grep -c ParticipantAgent"),
        ("ok" if nerr == 0 else "bad", "  %d   errors in the connector" % nerr),
    ], "The refusal works in both directions, without errors in the connector.", 14,
       say="And the other way round: the off-boarded provider asks the consumer, and the consumer's connector refuses. Its log "
           "shows the refused messages, and no errors.")
    rec.card("text", "What changed, and what is still open", [
        ("sub", "How it is built:"),
        ("", "a status check in connector-be 1.1.3, patched into the published image for this demo."),
        ("", ""),
        ("sub", "Still open with the owners:"),
        ("", "O10 (IAA): does connector traffic pass the certificate check? O11 (connector): the real status read."),
        ("", "Running transfers are not stopped. The demo cache is 10 seconds; the specification allows 5 minutes."),
    ], "Act 4 result. Off-boarding reaches the connector. Open points are listed for the owners.", 15,
       say="What changed, and what is still open. The status check is a patch in the connector, made for this demo. Two "
           "questions are open with the owners: whether connector traffic passes the certificate check, and how the connector "
           "reads the real status. Running transfers are not stopped.")
    rec.stop()


ACTS = {"title": act_title, "1": act1, "2": act2, "3": act3, "4": act4, "close": act_close}


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--acts", default="title,1,2,3,4,close")
    a = ap.parse_args()
    os.makedirs(CLIPS, exist_ok=True)
    wanted = a.acts.split(",")
    if wanted[0] not in ("title", "1"):
        load()
    rec = Rec(CLIPS)
    try:
        for w in wanted:
            print("=== act", w, flush=True)
            try:
                ACTS[w](rec)
            except Exception:
                if rec.page:
                    rec.page.screenshot(path=os.path.join(CLIPS, "error-%s.png" % w))
                    print("URL at error:", rec.page.url)
                raise
            if w in ("1", "2", "3", "4"):
                save()
    finally:
        rec.close()


if __name__ == "__main__":
    main()
