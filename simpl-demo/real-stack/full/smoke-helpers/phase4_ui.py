#!/usr/bin/env python3
"""Phase 4 UI smoke test with Playwright (Python). Called by smoke-phase4.sh, prints one line per step: "ok|FAIL <step>". Screenshots in screens/phase4/.
Same browser setup as phase3_ui.py (host resolver rule + trust of the one proxy key, no sudo, no /etc/hosts), real Keycloak logins of the agents.
  catalogue UI (consumer agent, m.b): quick search finds the published offering, the advanced search tab opens
  SD UI (provider agent, j.r): the resource description list shows the published offering; the creation wizard opens with its nine steps and accepts the first step
The wizard is NOT driven to the end: its last step needs the signer, which no agent chart in the plan deploys (D12); the publication itself is made by the API in smoke-phase4.sh."""
import base64, subprocess, sys, time
from playwright.sync_api import sync_playwright

FULL = sys.argv[1]
SHOTS = FULL + "/screens/phase4/"
OFFERING = sys.argv[2] if len(sys.argv) > 2 else "Demo application offering"

def spki():
    pub = subprocess.run(["openssl", "x509", "-in", FULL + "/certs/server.crt", "-pubkey", "-noout"], capture_output=True).stdout
    der = subprocess.run(["openssl", "pkey", "-pubin", "-outform", "der"], input=pub, capture_output=True).stdout
    return base64.b64encode(subprocess.run(["openssl", "dgst", "-sha256", "-binary"], input=der, capture_output=True).stdout).decode()

results = []
def step(name, fn):
    t0 = time.time()
    try: fn(); ok, err = True, ""
    except Exception as e: ok, err = False, (str(e).splitlines()[0][:220] if str(e) else repr(e))
    results.append(ok)
    print(("ok   " if ok else "FAIL ") + f"{name} ({time.time()-t0:.1f}s)" + ("" if ok else f"  <- {err}"), flush=True)

def kc_login(pg, user, pw="password"):
    pg.wait_for_selector("#username", timeout=60000)
    pg.fill("#username", user); pg.fill("#password", pw); pg.click("#kc-login")

with sync_playwright() as p:
    b = p.chromium.launch(args=["--host-resolver-rules=MAP *.simpl.test 127.0.0.1", "--ignore-certificate-errors-spki-list=" + spki()])
    def new_page():
        ctx = b.new_context(viewport={"width": 1400, "height": 1000}); pg = ctx.new_page(); pg.set_default_timeout(60000); return ctx, pg
    shot = lambda pg, n: pg.screenshot(path=SHOTS + n + ".png")

    ctx, cu = new_page()
    def cat_login():
        cu.goto("https://catalogue-ui.cons.simpl.test:8443/"); kc_login(cu, "m.b")
        cu.wait_for_selector("#quick-search-inpage"); cu.wait_for_load_state("networkidle"); shot(cu, "01-catalogue-ui-consumer-logged-in")
    step("catalogue UI (consumer): Keycloak login of m.b at the participant realm, search page shown", cat_login)
    def cat_search():
        cu.fill("#quick-search-inpage", OFFERING); cu.click("#quick-search-submit-button")
        cu.wait_for_selector(f"text={OFFERING} >> nth=-1"); cu.wait_for_timeout(1000)
        body = cu.inner_text("body"); shot(cu, "02-catalogue-ui-quick-search")
        assert "result" in body and OFFERING in body, "no result for the offering: " + body[:200].replace("\n", " ")
    step("catalogue UI (consumer): quick search shows the published offering (search through the authority adapter and federated catalogue over mTLS)", cat_search)
    def cat_adv():
        cu.get_by_text("Advanced Search").first.click(); cu.wait_for_load_state("networkidle"); cu.wait_for_timeout(1500); shot(cu, "03-catalogue-ui-advanced-search")
        assert "Advanced" in cu.inner_text("body")
    step("catalogue UI (consumer): advanced search tab opens", cat_adv)
    ctx.close()

    ctx, pv = new_page()
    def sd_login():
        pv.goto("https://sd-ui.prov.simpl.test:8443/"); kc_login(pv, "j.r")
        pv.wait_for_selector("text=Create new"); pv.wait_for_load_state("networkidle"); shot(pv, "04-sd-ui-provider-list")
        assert OFFERING in pv.inner_text("body"), "offering not in the list"
    step("SD UI (provider): Keycloak login of j.r, list of resource descriptions shows the published offering", sd_login)
    def sd_wizard():
        pv.click("text=Create new"); pv.get_by_text("Application", exact=True).last.click()
        pv.wait_for_selector("text=General service properties"); pv.wait_for_load_state("networkidle")
        body = pv.inner_text("body")
        for s in ("GENERAL SERVICE PROPERTIES", "PROVIDER INFORMATION", "SERVICE POLICY", "CONTRACT CLAUSES", "SUMMARY"):
            assert s in body, "wizard step missing: " + s
        shot(pv, "05-sd-ui-wizard-step1")
        pv.fill("#properties-simpl-name", "UI smoke offering"); pv.fill("#properties-simpl-description", "created by the phase 4 UI smoke test (not submitted)")
        pv.fill("#properties-simpl-serviceAccessPoint", "https://ui-smoke.example.eu")
        pv.get_by_role("button", name="Next step").click(); pv.wait_for_timeout(1500); shot(pv, "06-sd-ui-wizard-step2")
        assert "Application properties" in pv.inner_text("body") or "APPLICATION PROPERTIES" in pv.inner_text("body")
    step("SD UI (provider): creation wizard (schema from the schema-sync adapter) opens with nine steps and accepts step 1", sd_wizard)
    ctx.close(); b.close()
sys.exit(0 if all(results) else 1)
