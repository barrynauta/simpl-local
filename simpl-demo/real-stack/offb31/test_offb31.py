#!/usr/bin/env python3
"""Runs the 12 acceptance criteria of OFFB-31 against the real stack after a recorded story (demo/clips/state.json).

Roles: P = the provider of the story (6e14...), C = the consumer. The participant status is set through the Off-boarding
build's Identity Provider stub (WireMock scenario state), which is what the connectors read (stands in for I9). That is
test setup on a simulated component; the connectors under test are the real connector-be 1.1.3 with the OFFB-31 patch.

The script changes the stack (status, a second provider connector, recreated connectors) and puts it back at the end:
P OFFBOARDED, both connectors recreated with the configuration of .env. Usage: python3 offb31/test_offb31.py
Writes offb31/TEST-RESULT.md."""
import base64, importlib.util, json, os, subprocess, sys, time

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
sys.argv = [sys.argv[0]]
spec = importlib.util.spec_from_file_location("rs", os.path.join(ROOT, "demo", "run-story.py"))
rs = importlib.util.module_from_spec(spec)
spec.loader.exec_module(rs)
http, edc, edc_list, V = rs.http, rs.edc, rs.edc_list, rs.V
S = json.load(open(os.path.join(ROOT, "demo", "clips", "state.json")))
PP, CP, ASSET, AGR = S["pp"], S["cp"], S["asset"], S["agr"]
WM = "http://localhost:28480/__admin/scenarios/idp-%s/state"
PROV, CONS = "http://edc-provider:19194/protocol", "http://edc-consumer:19194/protocol"
CACHE = 10  # demo status cache time (docker-compose.yml, MEMBERSHIP_CACHE_SECONDS)
RESULTS = []


def say(m=""):
    print(m, flush=True)


def result(ac, kind, ok, evidence, note=""):
    RESULTS.append((ac, kind, "PASS" if ok is True else ("FAIL" if ok is False else ok), evidence, note))
    say("%-5s %-6s %-4s %s %s" % (ac, kind, RESULTS[-1][2], evidence, ("(" + note + ")") if note else ""))


def set_status(pid, state):
    c, _ = http("PUT", WM % pid, {"state": state})
    assert c in (200, 204), (c, pid, state)


def log_count(container, needle):
    r = subprocess.run(["docker", "logs", container], capture_output=True, text=True)
    return (r.stdout + r.stderr).count(needle)


def recreate(service, env=None):
    r = rs.compose("up", "-d", "--force-recreate", service, env=env)
    assert r.returncode == 0, r.stderr[-500:]
    role = service.split("-")[1]
    rs.wait(service, lambda: edc(role, "POST", "/v3/assets/request", rs.QUERY)[0] == 200, 60, 3)
    time.sleep(3)


def catalog(role, addr):
    t = time.time()
    c, d = edc(role, "POST", "/v3/catalog/request", {"@context": {"@vocab": V}, "@type": "CatalogRequest", "counterPartyAddress": addr, "protocol": "dataspace-protocol-http"})
    ds = (d.get("dcat:dataset") if isinstance(d, dict) else None) or []
    return c, (ds if isinstance(ds, list) else [ds]), time.time() - t


def negotiate_body(addr, offer_id, target, assigner):
    return {"@context": {"@vocab": V, "odrl": "http://www.w3.org/ns/odrl/2/"}, "@type": "ContractRequest", "counterPartyAddress": addr,
            "protocol": "dataspace-protocol-http",
            "policy": {"@id": offer_id, "@type": "odrl:Offer", "odrl:target": {"@id": target}, "odrl:assigner": {"@id": assigner},
                       "odrl:permission": [], "odrl:prohibition": [], "odrl:obligation": []}}


def main():
    say("OFFB-31 criteria, P=%s C=%s" % (PP, CP))
    # ---------------------------------------------------------------- phase A: P Active
    set_status(PP, "Started")
    time.sleep(CACHE + 1)
    c, ds, _ = catalog("consumer", PROV)
    n, ag = rs.edc_negotiate("consumer", PP, ASSET, wait=40)
    result("AC9", "main", c == 200 and len(ds) > 0 and n[0] == "FINALIZED",
           "P Active: C's catalogue request HTTP %s, %d dataset(s); C's negotiation %s" % (c, len(ds), n[0]),
           "roles swapped against the criterion: the Active participant answering is P")
    # agreement B: provider C, consumer P (for AC6), made while P is Active
    bid = "offb31-b-" + rs.RUN
    edc("consumer", "POST", "/v3/assets", {"@context": {"@vocab": V}, "@id": bid, "properties": {"name": "AC6 asset of C"},
                                            "dataAddress": {"type": "HttpData", "baseUrl": "https://example.invalid/data"}})
    edc("consumer", "POST", "/v3/policydefinitions", {"@context": {"@vocab": V, "odrl": "http://www.w3.org/ns/odrl/2/"}, "@id": bid + "-pol",
                                                      "policy": {"@context": "http://www.w3.org/ns/odrl.jsonld", "@type": "Set", "permission": []}})
    edc("consumer", "POST", "/v3/contractdefinitions", {"@context": {"@vocab": V}, "@id": bid + "-cd", "accessPolicyId": bid + "-pol",
                                                        "contractPolicyId": bid + "-pol", "assetsSelector": [{"operandLeft": V + "id", "operator": "=", "operandRight": bid}]})
    nb, agb = rs.edc_negotiate("provider", CP, bid, addr=CONS, wait=40)
    say("   setup AC6: agreement B (provider C, consumer P): %s %s" % (nb[0], agb))
    # AC10: P Active and without identity attributes
    recreate("edc-provider", {"PROVIDER_ATTRS": base64.b64encode(b"[]").decode()})
    npe0 = log_count("simpl-real-edc-consumer-1", "ParticipantAgent.<init>")
    c10, ds10, _ = catalog("provider", CONS)
    npe1 = log_count("simpl-real-edc-consumer-1", "ParticipantAgent.<init>")
    c10b, _, _ = catalog("consumer", PROV)
    result("AC10", "corner", c10 == 200 and npe1 == npe0 and c10b == 200,
           "P Active without identity attributes asks C: HTTP %s, no new NullPointerException (%d); C's next request to P: HTTP %s" % (c10, npe1 - npe0, c10b),
           "C has an offering with an open policy (the AC6 asset), so 200 means served")
    recreate("edc-provider")
    # ---------------------------------------------------------------- phase B: AC12 cache bound
    catalog("consumer", PROV)  # C caches P as Active
    set_status(PP, "OFFBOARDED")
    t1 = time.time()
    time.sleep(CACHE + 1)
    c12, ds12, _ = catalog("consumer", PROV)
    result("AC12", "corner", c12 != 200 and not ds12, "C's request to P %.0f s after P became Offboarded (cache %d s): HTTP %s, %d dataset(s)" % (time.time() - t1, CACHE, c12, len(ds12)))
    # ---------------------------------------------------------------- phase C: P Offboarded
    inc0 = log_count("simpl-real-edc-consumer-1", "OFFB-31: incoming message from " + PP)
    c1, _, _ = catalog("provider", CONS)
    inc1 = log_count("simpl-real-edc-consumer-1", "OFFB-31: incoming message from " + PP)
    result("AC1", "main", c1 != 200 and inc1 > inc0, "P asks C's catalogue: HTTP %s at P; C logged %d refusal(s) of P" % (c1, inc1 - inc0),
           "C's connector refuses on arrival; EDC answers with its own code, P's management API shows it as %s" % c1)
    negs0 = len(edc_list("consumer", "contractnegotiations"))
    c2, d2 = edc("provider", "POST", "/v3/contractnegotiations", negotiate_body(CONS, bid + "-cd:" + bid + ":x", bid, CP))
    time.sleep(6)
    negs1 = len(edc_list("consumer", "contractnegotiations"))
    inc2 = log_count("simpl-real-edc-consumer-1", "OFFB-31: incoming message from " + PP)
    result("AC2", "main", negs1 == negs0 and inc2 > inc1, "P sends a contract request to C: C has %d new negotiation(s), logged %d more refusal(s) of P" % (negs1 - negs0, inc2 - inc1),
           "P's own connector accepts the start (C is Active) and sends; C refuses it")
    out0 = log_count("simpl-real-edc-consumer-1", "OFFB-31: outgoing message to " + PROV)
    c3, ds3, _ = catalog("consumer", PROV)
    out1 = log_count("simpl-real-edc-consumer-1", "OFFB-31: outgoing message to " + PROV)
    result("AC3", "main", c3 != 200 and out1 > out0, "C asks P's catalogue: HTTP %s, %d dataset(s); C logged the refusal before sending" % (c3, len(ds3)))
    offer = next((x["odrl:hasPolicy"] for x in ds if x["@id"] == ASSET), None) if ds else None
    offer_id = (offer[0] if isinstance(offer, list) else offer or {}).get("@id", "unknown-offer")
    t = time.time()
    c4, d4 = edc("consumer", "POST", "/v3/contractnegotiations", negotiate_body(PROV, offer_id, ASSET, PP))
    result("AC4", "main", c4 == 400 and "not an active participant" in json.dumps(d4), "C starts a negotiation for P's offering it still holds: HTTP %s in %.1f s: %s" % (c4, time.time() - t, json.dumps(d4)[:110]))
    t = time.time()
    c5, d5 = edc("consumer", "POST", "/v3/transferprocesses", {"@context": {"@vocab": V}, "@type": "TransferRequest", "counterPartyAddress": PROV,
                                                                 "protocol": "dataspace-protocol-http", "contractId": AGR, "transferType": "HttpData-PULL"})
    result("AC5", "main", c5 == 400 and "not an active participant" in json.dumps(d5), "C starts a transfer on the old agreement A: HTTP %s in %.1f s, no transfer created" % (c5, time.time() - t))
    # AC6: P's connector in this demo cannot start a transfer as a consumer (stays INITIAL also when P is Active: it is set up as a
    # provider only), so the message P's connector would send is sent to C directly (dsp_transfer_request.py), with a control while Active.
    if agb:
        subprocess.run(["docker", "cp", os.path.join(HERE, "dsp_transfer_request.py"), "simpl-real-registry-1:/tmp/dsp_transfer_request.py"], capture_output=True)
        def send(tag):
            p = subprocess.run(["docker", "exec", "simpl-real-registry-1", "python", "/tmp/dsp_transfer_request.py", PP, agb, tag + rs.RUN], capture_output=True, text=True)
            return p.stdout.split(" ")[0]
        off = send("off")
        inc6 = log_count("simpl-real-edc-consumer-1", "OFFB-31: incoming message from " + PP)
        set_status(PP, "Started"); time.sleep(CACHE + 1)
        act = send("act")
        set_status(PP, "OFFBOARDED"); time.sleep(CACHE + 1)
        result("AC6", "main", off != "200" and act == "200" and inc6 > inc2,
               "P's transfer request on agreement B (provider C) sent to C: P Offboarded HTTP %s, refusal logged; control with P Active HTTP %s" % (off, act),
               "connector part only, message sent directly; P offboarded by status, not through the forced flow")
    else:
        inc6 = inc2
        result("AC6", "main", "NOT RUN", "agreement B could not be made: %s" % (nb,))
    # AC7: a second connector of P
    db = "edc_provider_b"
    subprocess.run(["docker", "exec", "simpl-real-postgres-1", "psql", "-U", "postgres", "-c", "CREATE DATABASE %s" % db], capture_output=True)
    r = rs.compose("run", "-d", "--no-deps", "--name", "simpl-real-edc-provider-b",
                   "-e", "edc.datasource.default.url=jdbc:postgresql://postgres:5432/" + db, "-e", "edc.datasource.policy.url=jdbc:postgresql://postgres:5432/" + db,
                   "-e", "edc.dsp.callback.address=http://simpl-real-edc-provider-b:19194/protocol", "edc-provider")
    ok7, ev7 = "NOT RUN", "second connector did not start: " + r.stderr[-200:]
    if r.returncode == 0:
        def b_cat():
            p = subprocess.run(["docker", "exec", "simpl-real-edc-provider-b", "wget", "-q", "-O-", "-S", "--header", "X-Api-Key: password", "--header", "Content-Type: application/json",
                                "--post-data", json.dumps({"@context": {"@vocab": V}, "@type": "CatalogRequest", "counterPartyAddress": CONS, "protocol": "dataspace-protocol-http"}),
                                "http://localhost:19193/management/v3/catalog/request"], capture_output=True, text=True)
            return p.returncode, (p.stdout + p.stderr)
        for _ in range(40):
            rc, out = b_cat()
            if "Connection refused" not in out:
                break
            time.sleep(3)
        inc7 = log_count("simpl-real-edc-consumer-1", "OFFB-31: incoming message from " + PP)
        refused = rc != 0 and "200 OK" not in out
        ok7 = refused and inc7 > inc6 if agb else refused
        ev7 = "second connector of P (own database, own address) asks C's catalogue: %s; C logged %d more refusal(s) of P" % ("refused" if refused else "answered", inc7 - (inc6 if agb else inc2))
    result("AC7", "main", ok7, ev7, "P runs two connectors: edc-provider and edc-provider-b")
    subprocess.run(["docker", "rm", "-f", "simpl-real-edc-provider-b"], capture_output=True)
    subprocess.run(["docker", "exec", "simpl-real-postgres-1", "psql", "-U", "postgres", "-c", "DROP DATABASE IF EXISTS %s" % db], capture_output=True)
    # AC8: P Offboarding
    set_status(PP, "OFFBOARDING")
    time.sleep(1)
    c8, _, _ = catalog("provider", CONS)
    r8 = log_count("simpl-real-edc-consumer-1", "refused: participant status OFFBOARDING")
    result("AC8", "main", c8 != 200 and r8 > 0, "P in status Offboarding asks C's catalogue: HTTP %s; C logged 'participant status OFFBOARDING' %d time(s)" % (c8, r8))
    set_status(PP, "OFFBOARDED")
    # AC11: status source unreachable from C
    recreate("edc-consumer", {"MEMBERSHIP_STATUS_URL": "http://10.255.255.1:9/participants/{id}"})
    t = time.time()
    c11, _, dt = catalog("provider", CONS)
    negs11 = [n for n in edc_list("consumer", "contractnegotiations") if n.get("state") == "REQUESTED"]
    r11 = log_count("simpl-real-edc-consumer-1", "participant status could not be read")
    result("AC11", "corner", c11 != 200 and r11 > 0 and dt < 3.5, "status source unreachable from C, P asks C: HTTP %s at P after %.1f s; C logged 'could not be read' %d time(s); C negotiations in REQUESTED: %d" % (c11, dt, r11, len(negs11)),
           "the 3 s bound is measured at P, including C's 2 s time limit")
    recreate("edc-consumer")
    # ---------------------------------------------------------------- report
    say("")
    passed = sum(1 for r in RESULTS if r[2] == "PASS")
    lines = ["# OFFB-31 test result", "",
             "Run %s against the real stack after the recorded story (connector-be 1.1.3 with the OFFB-31 patch). Script: `test_offb31.py`." % time.strftime("%d %b %Y %H:%M"),
             "Status set through the Identity Provider stub (test setup); demo status cache %d s, status time limit 2 s." % CACHE, "",
             "**%d of %d criteria pass.**" % (passed, len(RESULTS)), "",
             "| Criterion | Kind | Result | Evidence | Note |", "|---|---|---|---|---|"]
    for ac, kind, res, ev, note in sorted(RESULTS, key=lambda r: int(r[0][2:])):
        lines.append("| %s | %s | %s | %s | %s |" % (ac, kind, res, ev.replace("|", "/"), note.replace("|", "/")))
    open(os.path.join(HERE, "TEST-RESULT.md"), "w").write("\n".join(lines) + "\n")
    say("%d of %d pass; written to offb31/TEST-RESULT.md" % (passed, len(RESULTS)))


if __name__ == "__main__":
    main()
