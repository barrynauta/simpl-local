#!/usr/bin/env python3
"""Phase 5 UI smoke test with Playwright (Python). Called by smoke-phase5.sh: phase5_ui.py <fulldir> <participantId>. One line per step "ok|FAIL <step>".
Drives the Off-boarding UI (run 5 build, keycloak-js PKCE login of the authority operator m.m) against the real stack: list of participants (the shim table over the REAL IdP),
detail of the provider participant, the off-board dialog (reason of 20 to 2000 characters), the result. Screenshots in screens/phase5/. Also records the accessible name of
#status-filter-toggle (the a11y defect of run 5 is NOT fixed, this only shows whether it appears). Same browser setup as phase4_ui.py."""
import base64, subprocess, sys, time
from playwright.sync_api import sync_playwright

FULL, PID = sys.argv[1], sys.argv[2]
SHOTS = FULL + "/screens/phase5/"
BASE = "https://offboarding-ui.simpl.test:8443"
REASON = "Phase 5 UI smoke: the participant leaves the data space at its own request, agreed with the operator."

def spki():
    pub = subprocess.run(["openssl", "x509", "-in", FULL + "/certs/server.crt", "-pubkey", "-noout"], capture_output=True).stdout
    der = subprocess.run(["openssl", "pkey", "-pubin", "-outform", "der"], input=pub, capture_output=True).stdout
    return base64.b64encode(subprocess.run(["openssl", "dgst", "-sha256", "-binary"], input=der, capture_output=True).stdout).decode()

ok_all = []
def step(name, fn):
    t0 = time.time()
    try: fn(); ok, err = True, ""
    except Exception as e: ok, err = False, (str(e).splitlines()[0][:220] if str(e) else repr(e))
    ok_all.append(ok)
    print(("ok   " if ok else "FAIL ") + f"{name} ({time.time()-t0:.1f}s)" + ("" if ok else f"  <- {err}"), flush=True)

with sync_playwright() as p:
    b = p.chromium.launch(args=["--host-resolver-rules=MAP *.simpl.test 127.0.0.1", "--ignore-certificate-errors-spki-list=" + spki()])
    ctx = b.new_context(viewport={"width": 1400, "height": 1000}); pg = ctx.new_page(); pg.set_default_timeout(60000)
    shot = lambda n: pg.screenshot(path=SHOTS + n + ".png", full_page=True)

    def login():
        pg.goto(BASE + "/"); pg.wait_for_selector("#username", timeout=60000)
        pg.fill("#username", "m.m"); pg.fill("#password", "Simpl-demo-1"); pg.click("#kc-login")
        pg.wait_for_selector("[data-list-heading]"); pg.wait_for_load_state("networkidle"); shot("01-list-after-login")
        assert "Participants" in pg.inner_text("[data-list-heading]")
    step("login of operator m.m through the real authority Keycloak (PKCE), participant list shown", login)

    def listed():
        pg.wait_for_selector(f"#org-{PID}"); shot("02-list-with-provider")
        assert pg.locator("[data-list-count]").inner_text().strip() != ""
    step("the provider participant is listed (shim table over the real Identity Provider)", listed)

    def a11y():
        name = pg.evaluate("""() => { const e = document.querySelector('#status-filter-toggle'); if (!e) return null;
            const ids = (e.getAttribute('aria-labelledby')||'').split(/\\s+/); return ids.map(i => (document.getElementById(i)||{}).textContent||'').join(' | ') }""")
        print(f"     a11y (run 5 defect, not fixed): #status-filter-toggle labelled by '{name}'", flush=True)
        assert name is not None
    step("a11y probe of #status-filter-toggle recorded", a11y)

    def detail():
        pg.click(f"#org-{PID}"); pg.wait_for_selector("[data-status-field]"); pg.wait_for_load_state("networkidle"); shot("03-detail-active")
        assert "ACTIVE" in pg.inner_text("[data-status-field]").upper() or "Active" in pg.inner_text("[data-status-field]")
    step("detail page opens: status ACTIVE, credential list from the real IdP", detail)

    def dialog():
        pg.get_by_role("button", name="Off-board", exact=False).first.click(); pg.wait_for_selector("[data-dialog-backdrop]"); shot("04-dialog-confirm")
        btn = pg.locator("[data-dialog-backdrop] button.danger, [data-dialog-backdrop] button:has-text('Off-board')").last
        assert btn.is_disabled(), "submit must be disabled without a reason"
        pg.locator("[data-dialog-backdrop] textarea").fill("short"); assert btn.is_disabled(), "5 characters must not enable submit"
        pg.locator("[data-dialog-backdrop] textarea").fill(REASON); shot("05-dialog-reason"); assert not btn.is_disabled()
    step("off-board dialog: submit stays disabled until the reason has 20 characters", dialog)

    def run():
        t0 = time.time(); pg.locator("[data-dialog-backdrop] button:has-text('Off-board')").last.click()
        pg.wait_for_selector("[data-result-heading]", timeout=120000); dt = time.time() - t0; shot("06-result")
        head = pg.inner_text("[data-result-heading]"); body = pg.inner_text("[data-dialog-backdrop]")
        print(f"     result heading '{head}', took {dt:.1f}s", flush=True)
        assert "offboarded" in head.lower(), head
        assert "OFFBOARDED" in body.upper() or "offboarded" in body.lower()
    step("result: the participant is offboarded (real revocation, user disabling)", run)

    def closed():
        pg.locator("[data-dialog-backdrop] button:has-text('Close')").last.click(); pg.wait_for_timeout(1500); pg.wait_for_load_state("networkidle"); shot("07-detail-offboarded")
        assert "ffboarded" in pg.inner_text("[data-status-field]")
    step("after closing, the detail page shows OFFBOARDED", closed)
    b.close()
sys.exit(0 if all(ok_all) else 1)
