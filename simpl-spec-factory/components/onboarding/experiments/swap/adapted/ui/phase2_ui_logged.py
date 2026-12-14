#!/usr/bin/env python3
"""SWAP COPY (experiments/swap/adapted/ui): the unchanged phase 2 browser steps, plus a log of every API call the UIs make
(method, path, status, and the body of every 4xx/5xx) to the file named by API_LOG. No step is changed.

Phase 2 UI smoke test with Playwright (Python). Called by smoke-phase2.sh, prints one line per step: "ok|FAIL <step>".

Browser setup, no sudo and no /etc/hosts needed (Barry has not done his two steps yet):
  --host-resolver-rules="MAP *.simpl.test 127.0.0.1"  maps every simpl.test name to the loopback proxy on :8443
  --ignore-certificate-errors-spki-list=<sha256 of the proxy certificate's public key>
     trusts exactly the one proxy key (certs/server.crt), nothing else. Chrome only compares the hashes of the certificates the server sends,
     and Caddy sends the leaf only, so the CA's own key hash cannot be used. This is NOT ignore_https_errors: any other certificate still fails.
"""
import base64, json, subprocess, sys, time, urllib.request, ssl, re
from playwright.sync_api import sync_playwright, TimeoutError as PWTimeout

FULL = sys.argv[1]
import os
SHOTS = os.environ.get("SHOTS", FULL + "/screens/phase2/")
API_LOG = open(os.environ.get("API_LOG", "/dev/null"), "w")
FE = "https://authority.fe.auth.simpl.test:8443"
MAIL = "https://mailpit.simpl.test:8443"
PDF = FULL + "/test-data/ValidDoc.pdf"
PW_NOTARY = "Simpl-demo-1"          # m.t and e.j, set by smoke-phase1.sh through the Keycloak admin API
PW_APPLICANT = "Simpl-demo-Applicant-1"
STAMP = str(int(time.time()))
EMAIL = f"phase2.{STAMP}@example.com"
ORG = f"Phase2 Co {STAMP}"

def spki():
    pub = subprocess.run(["openssl", "x509", "-in", FULL + "/certs/server.crt", "-pubkey", "-noout"], capture_output=True).stdout
    der = subprocess.run(["openssl", "pkey", "-pubin", "-outform", "der"], input=pub, capture_output=True).stdout
    return base64.b64encode(subprocess.run(["openssl", "dgst", "-sha256", "-binary"], input=der, capture_output=True).stdout).decode()

results = []
def step(name, fn, shot=None):
    t0 = time.time()
    try:
        fn()
        ok, err = True, ""
    except Exception as e:
        ok, err = False, str(e).splitlines()[0][:200] if str(e) else repr(e)
    results.append(ok)
    print(("ok   " if ok else "FAIL ") + f"{name} ({time.time()-t0:.1f}s)" + ("" if ok else f"  <- {err}"), flush=True)

def mail_api(path):
    # the mailpit API through the proxy, same trust as the browser: the CA file, host mapped to loopback by curl --resolve
    out = subprocess.run(["curl", "-sS", "-m", "20", "--resolve", "mailpit.simpl.test:8443:127.0.0.1", "--cacert", FULL + "/certs/ca.crt", MAIL + path], capture_output=True)
    return json.loads(out.stdout or b"{}")

def kc_login(pg, user, pw):
    pg.wait_for_selector("#username", timeout=60000)
    pg.fill("#username", user); pg.fill("#password", pw); pg.click("#kc-login")

with sync_playwright() as p:
    b = p.chromium.launch(args=["--host-resolver-rules=MAP *.simpl.test 127.0.0.1", "--ignore-certificate-errors-spki-list=" + spki()])
    def new_page(user_label):
        ctx = b.new_context(viewport={"width": 1400, "height": 1000})
        pg = ctx.new_page(); pg.set_default_timeout(int(os.environ.get("STEP_TIMEOUT", "60000")))
        def on_resp(r, who=user_label):
            u = r.url
            if "authority.be.auth.simpl.test" in u and "/auth/" not in u:
                line = f"{who} {r.request.method} {u.split('8443',1)[1]} {r.status}"
                if r.request.method in ("POST", "PUT", "PATCH") and r.request.post_data and len(r.request.post_data) < 2000:
                    line += " req=" + r.request.post_data.replace("\n", " ")
                if r.status >= 400:
                    try: line += " resp=" + r.text()[:600].replace("\n", " ")
                    except Exception: pass
                API_LOG.write(line + "\n"); API_LOG.flush()
        pg.on("response", on_resp)
        return ctx, pg
    shot = lambda pg, n: pg.screenshot(path=SHOTS + n + ".png", full_page=False)

    # ---- landing page
    ctx, pg = new_page("anon")
    def landing():
        pg.goto(FE + "/"); pg.wait_for_selector("text=Welcome to Simpl Open"); shot(pg, "01-landing")
    step("landing page at authority.fe.auth.simpl.test:8443/ shows the Simpl welcome page", landing)
    ctx.close()

    # ---- applicant: registration (real Keycloak registration, realm onboarding, custom registration flow)
    ctx, ap = new_page("applicant")
    def register():
        ap.goto(FE + "/onboarding/application/onboarding-requests")
        ap.wait_for_selector("#kc-registration a"); shot(ap, "02-applicant-login-page")
        ap.click("#kc-registration a"); ap.wait_for_selector("#email")
        ap.fill("#firstName", "Phase"); ap.fill("#lastName", "Two"); ap.fill("#email", EMAIL)
        ap.fill("#password", PW_APPLICANT); ap.fill("#password-confirm", PW_APPLICANT)
        ap.click("#termsAccepted"); shot(ap, "03-applicant-registration-form")
        ap.click("input[value='Register']")
        ap.wait_for_selector("text=Onboarding requests"); ap.wait_for_selector("[data-testid='onboardingrequest_page_button_createrequest']")
        shot(ap, "04-applicant-registered-onboarding-ui")
    step(f"applicant registers on the onboarding UI ({EMAIL}), realm does not require mail confirmation", register)

    def create_request():
        ap.click("[data-testid='onboardingrequest_page_button_createrequest']")
        ap.fill("[data-testid='requestcredentials_form_input_organization']", ORG)
        ap.select_option("[data-testid='requestcredentials_form_input_participantype']", label="Consumer")
        shot(ap, "05-applicant-request-form")
        ap.click("[data-testid='requestcredentials_form_button_submit']")
        ap.wait_for_selector("text=Onboarding request status"); ap.wait_for_selector("text=IN PROGRESS"); shot(ap, "06-applicant-request-in-progress")
    step(f"applicant fills the onboarding request ({ORG}, Consumer), status IN PROGRESS", create_request)

    def upload():
        with ap.expect_file_chooser() as fc:
            ap.click("button[data-testid^='onboardingrequest_card_button_upload']")
        fc.value.set_files(PDF)
        ap.wait_for_selector("text=ValidDoc.pdf"); shot(ap, "07-applicant-document-uploaded")
    step("applicant uploads ValidDoc.pdf", upload)

    def submit():
        ap.click("[data-testid='onboardingrequest_header_button_submit']")
        ap.locator(".eui-dialog").get_by_role("button", name="Submit").click()
        ap.wait_for_timeout(3000); shot(ap, "08-applicant-request-submitted")
    step("applicant submits the request", submit)

    # ---- mail: the notary is told a request is ready (Onboarding to Apprise to mailpit)
    mctx, mp = new_page("mail")
    def mail_ready():
        subj = f"{ORG} - Onboarding Request Ready for Review"
        for _ in range(30):
            if any(m["Subject"] == subj and any(t["Address"] == "m.t@email.com" for t in m["To"]) for m in mail_api("/api/v1/messages").get("messages", [])): break
            time.sleep(1)
        else: raise Exception("no mail '" + subj + "' to m.t@email.com in mailpit")
        mp.goto(MAIL + "/"); mp.wait_for_selector(f"text={ORG}"); shot(mp, "09-mailpit-ready-for-review")
    step("mailpit UI (mailpit.simpl.test:8443) shows the 'Ready for Review' mail to notary m.t", mail_ready)

    # ---- notary m.t on the identity provider UI
    nctx, nt = new_page("notary")
    def notary_login():
        nt.goto(FE + "/identity-provider/onboarding-requests"); kc_login(nt, "m.t", PW_NOTARY)
        nt.wait_for_selector("tbody tr"); shot(nt, "10-notary-request-list")
    step("notary m.t logs in on the identity provider UI and sees the request list", notary_login)

    def notary_open():
        nt.click("button[aria-label*='Expand']"); nt.fill("#email", EMAIL)
        nt.locator("//button//*[normalize-space(text())='Apply']").click()
        nt.wait_for_selector(f"//tr[contains(., '{ORG}')]"); shot(nt, "11-notary-filtered-request")
        nt.locator(f"//tr[contains(., '{ORG}')]//button[@data-testid='request_table_button_detail']").click()
        nt.wait_for_selector("#approveButton"); nt.wait_for_selector("text=IN REVIEW"); nt.wait_for_selector("text=ValidDoc.pdf"); shot(nt, "12-notary-request-detail")
    step("notary finds the request (IN REVIEW, ValidDoc.pdf attached)", notary_open)

    def notary_approve():
        nt.click("#approveButton"); nt.wait_for_selector("button.eui-dialog__footer-accept-button"); shot(nt, "13-notary-approve-dialog")
        nt.click("button.eui-dialog__footer-accept-button")
        nt.wait_for_selector("text=You successfully approved this request"); shot(nt, "14-notary-approved")
    step("notary approves, UI confirms 'A set of credentials was created for the applicant'", notary_approve)

    def notary_sees_approved():
        nt.goto(FE + "/identity-provider/onboarding-requests"); nt.wait_for_selector("tbody tr")
        nt.click("button[aria-label*='Expand']"); nt.fill("#email", EMAIL)
        nt.locator("//button//*[normalize-space(text())='Apply']").click()
        nt.wait_for_selector(f"//tr[contains(., '{ORG}') and contains(., 'APPROVED')]"); shot(nt, "15-notary-request-approved")
    step("notary's request list shows the request as APPROVED", notary_sees_approved)

    # The participant list (/identity-provider/participants) is restricted to role IATTR_M (user m.m), the notary (NOTARY) gets
    # "Role Restricted Access" there. The Simpl UI tests use m.m for that page too (IdentityParticipantsPage.java:183-189).
    mctx2, mm = new_page("mm")
    def participant_listed():
        mm.goto(FE + "/identity-provider/participants"); kc_login(mm, "m.m", PW_NOTARY)
        mm.wait_for_selector("tbody tr")
        for _ in range(60):   # phase 5: re-onboarded providers add participants, the new one can be past page 10 (D70)
            if mm.locator(f"//tr[contains(., '{ORG}')]").count(): break
            nxt = mm.locator("button[aria-label*='ext page']")
            if nxt.count() and nxt.first.is_enabled(): nxt.first.click(); mm.wait_for_timeout(1000)
            else: break
        mm.wait_for_selector(f"//tr[contains(., '{ORG}')]", timeout=15000); shot(mm, "16-participant-list")
    step("the new participant is in the participant list (user m.m, role IATTR_M)", participant_listed)

    def mail_applicant():
        for _ in range(40):
            ms = [m for m in mail_api("/api/v1/messages").get("messages", []) if any(t["Address"] == EMAIL for t in m["To"])]
            if ms: break
            time.sleep(1)
        else: raise Exception("no mail to " + EMAIL)
        mp.goto(MAIL + "/"); mp.wait_for_selector(f"text={EMAIL}"); shot(mp, "17-mailpit-applicant-mail")
        print("     applicant mails: " + "; ".join(m["Subject"] for m in ms))
    step("mailpit shows the mail to the applicant after approval", mail_applicant)

    # ---- e.j: template management and the other front ends
    ectx, ej = new_page("ej")
    def templates():
        ej.goto(FE + "/identity-provider/onboarding-templates"); kc_login(ej, "e.j", PW_NOTARY)
        ej.wait_for_selector("text=Consumer"); ej.wait_for_load_state("networkidle"); shot(ej, "18-ej-onboarding-templates")
    step("e.j logs in and opens the onboarding template management (Consumer template listed)", templates)

    def other(user, path, name, expect):
        def f():
            c, pg2 = new_page(user)
            pg2.goto(FE + path); kc_login(pg2, user, PW_NOTARY)
            pg2.wait_for_selector(f"text={expect}", timeout=30000); pg2.wait_for_load_state("networkidle"); shot(pg2, name); c.close()
        return f
    step("m.m (IATTR_M) opens the security attributes provider UI (/sap/identity-attributes)", other("m.m", "/sap/identity-attributes", "19-sap-identity-attributes", "Attributes list"))
    step("m.f (T1UAR_M) opens the users and roles UI (/users-roles/users)", other("m.f", "/users-roles/users", "20-users-roles-users", "Users list"))
    step("e.j opens the authentication provider UI (/participant-utility)", other("e.j", "/participant-utility", "21-participant-utility", "Participant utilities"))
    b.close()

print("PASSED %d FAILED %d" % (sum(results), len(results) - sum(results)))
sys.exit(0 if all(results) else 1)
