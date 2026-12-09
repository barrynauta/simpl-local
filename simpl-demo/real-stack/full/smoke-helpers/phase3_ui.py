#!/usr/bin/env python3
"""Phase 3 UI smoke test with Playwright (Python). Called by smoke-phase3.sh, prints one line per step: "ok|FAIL <step>".
Same browser setup as phase2_ui.py (host resolver rule + trust of the one proxy key, no sudo, no /etc/hosts).
The credential flow of the CONSUMER agent through the UIs, for a freshly onboarded participant (UI_CREDENTIAL=1 ./agents-init.sh cons, state/agents/cons-ui.json):
  agent UI (a.w): generate a keypair, download its CSR (DN of the agent)
  onboarding UI (the applicant of the new participant): open the approved request, upload the credential request, download the credentials
  agent UI (a.w): install the credential; the consumer agent is then this participant.
(Why a fresh participant: in v3.0.5 a revoked credential cannot be renewed through the UI, IdP answers 403 "Active credential already present" and onboarding-fe
disables the upload once the request has a credentialId. Found while building this test.)
Screenshots in screens/phase3/."""
import base64, json, os, subprocess, sys, time
from playwright.sync_api import sync_playwright

FULL = sys.argv[1]
SHOTS = FULL + "/screens/phase3/"
DL = "/private/tmp/phase3-dl/"; os.makedirs(DL, exist_ok=True)
AG = json.load(open(FULL + "/state/agents/cons-ui.json"))
FE_AGENT = "https://participant.fe.cons.simpl.test:8443"
FE_AUTH = "https://authority.fe.auth.simpl.test:8443"
STAMP = str(int(time.time()))
KP = "ui-renewal-" + STAMP
APPLICANT = AG["applicant"]; PW_APPLICANT = "Simpl-demo-Applicant-1"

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

def kc_login(pg, user, pw):
    pg.wait_for_selector("#username", timeout=60000)
    pg.fill("#username", user); pg.fill("#password", pw); pg.click("#kc-login")

def active_cred():
    out = subprocess.run(["curl", "-fsS", "localhost:52305/tier1/v2/credentials/active"], capture_output=True).stdout
    return json.loads(out)

with sync_playwright() as p:
    b = p.chromium.launch(args=["--host-resolver-rules=MAP *.simpl.test 127.0.0.1", "--ignore-certificate-errors-spki-list=" + spki()])
    def new_page():
        ctx = b.new_context(viewport={"width": 1400, "height": 1000}, accept_downloads=True)
        pg = ctx.new_page(); pg.set_default_timeout(60000); return ctx, pg
    shot = lambda pg, n: pg.screenshot(path=SHOTS + n + ".png")

    ctx, ag = new_page()
    def landing():
        ag.goto("https://simpl.cons.simpl.test:8443/"); ag.wait_for_load_state("networkidle"); shot(ag, "01-consumer-landing")
    step("consumer agent landing page https://simpl.cons.simpl.test:8443/", landing)

    def agent_login():
        ag.goto(FE_AGENT + "/participant-utility/agent-configuration"); kc_login(ag, "a.w", "password")
        ag.wait_for_selector("text=Agent Settings"); ag.wait_for_selector("tbody tr"); ag.wait_for_load_state("networkidle")
        shot(ag, "02-consumer-agent-settings")
    step("a.w (ONBOARDER_M) logs in on the consumer agent UI, agent settings lists the keypair of the agent", agent_login)

    def generate():
        ag.click("[data-testid=agentconfiguration_keypairdropdown_button_newkeypair]"); ag.click("text=Generate new")
        ag.fill("[data-testid=agentconfiguration_dialog_input_name]", KP); shot(ag, "03-generate-keypair-dialog")
        ag.get_by_role("button", name="Generate keypair").click()
        ag.wait_for_selector("text=Keypair successfully generated"); shot(ag, "04-keypair-generated")
    step(f"generate a new keypair {KP} in the agent", generate)

    csr_path = DL + "agent.csr"
    def download_csr():
        ag.wait_for_selector(f"//tr[contains(.,'{KP}')]")
        ag.locator(f"//tr[contains(.,'{KP}')]//button[@data-testid='agentconfiguration_table_button_exportcsr']").click()
        ag.wait_for_selector("#common_name")
        ag.fill("#common_name", "tls.participant.cons.simpl.test"); ag.fill("#organisation", AG["organization"])
        ag.fill("#organisation_unit", "Phase 3"); ag.fill("#country", "BE"); shot(ag, "05-csr-dialog")
        with ag.expect_download() as d: ag.get_by_role("button", name="Download now").click()
        d.value.save_as(csr_path); shot(ag, "06-csr-downloaded")
        txt = open(csr_path).read(); assert "CERTIFICATE REQUEST" in txt, txt[:80]
    step("download the CSR for the new keypair (CN tls.participant.cons.simpl.test)", download_csr)

    actx, ap = new_page()
    def upload_csr():
        ap.goto(FE_AUTH + "/onboarding/application/onboarding-requests"); kc_login(ap, APPLICANT, PW_APPLICANT)
        ap.wait_for_selector("text=Onboarding requests"); ap.wait_for_load_state("networkidle"); shot(ap, "07-applicant-requests")
        ap.locator(f"//tr[contains(., '{AG['organization']}')]").locator("button, a").last.click(); ap.wait_for_selector("button:has-text('Upload credential request'):not([disabled])"); ap.wait_for_selector("text=Upload credential request"); shot(ap, "07b-applicant-request-detail")
        with ap.expect_file_chooser() as fc: ap.get_by_text("Upload credential request").first.click()
        fc.value.set_files(csr_path); ap.wait_for_timeout(2500); shot(ap, "08-applicant-csr-uploaded")
    step("applicant uploads the credential request (CSR) on the onboarding UI", upload_csr)

    cert_path = DL + "credentials.pem"
    def download_cred():
        for _ in range(10):
            try:
                ap.reload(); ap.wait_for_selector("text=Download credentials", timeout=8000); break
            except Exception: pass
        with ap.expect_download() as d: ap.get_by_text("Download credentials").first.click()
        d.value.save_as(cert_path); shot(ap, "09-applicant-credentials-downloaded")
        txt = open(cert_path).read(); assert "BEGIN CERTIFICATE" in txt, txt[:80]
        sub = subprocess.run(["openssl", "x509", "-noout", "-subject", "-issuer"], input=txt.encode(), capture_output=True).stdout.decode()
        assert "tls.participant.cons.simpl.test" in sub and "OnBoardingCA" in sub, sub
    step("applicant downloads the credentials, issued by OnBoardingCA for the agent CN", download_cred)

    def install():
        ag.goto(FE_AGENT + "/participant-utility/agent-configuration"); ag.wait_for_selector("tbody tr")
        ag.locator("[data-testid=agentconfiguration_header_button_updateandinstallcredential]").click(); ag.wait_for_timeout(800)
        shot(ag, "10-install-dialog")
        ag.locator("input[type=file]").last.set_input_files(cert_path)
        ag.locator("textarea").last.fill("Phase 3 renewal through the UI")
        shot(ag, "11-install-dialog-filled")
        ag.get_by_role("button", name="Upload credentials").click()
        ag.wait_for_timeout(3000); shot(ag, "12-credential-installed")
    step("install the credential through the agent UI (file + reason)", install)

    def new_active():
        now = None
        for _ in range(60):
            now = active_cred(); c = now.get("content", "")
            if c and subprocess.run(["openssl", "x509", "-noout", "-serial"], input=c.encode(), capture_output=True).stdout.decode() == \
               subprocess.run(["openssl", "x509", "-noout", "-serial"], input=open(cert_path).read().encode(), capture_output=True).stdout.decode(): return
            time.sleep(2)
        raise Exception("the installed certificate is not the active credential")
    step("the AP reports the installed certificate as the active credential", new_active)
    b.close()

print("PASSED %d FAILED %d" % (sum(results), len(results) - sum(results)))
sys.exit(0 if all(results) else 1)
