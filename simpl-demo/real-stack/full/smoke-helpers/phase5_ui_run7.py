#!/usr/bin/env python3
"""Phase 5 UI smoke test with Playwright (Python), for the run 7 build (Angular/EUI UI, selectors from offboarding-fe of spec factory run 7; 15 Dec 2026).
The run 5 (Vue) version is phase5_ui.py; smoke-phase5.sh picks this one when docker-compose.offboarding-run7.yml is in COMPOSE_FILE.
 Called by smoke-phase5.sh: phase5_ui.py <fulldir> <participantId>. One line per step "ok|FAIL <step>".
Drives the Off-boarding UI (run 5 build, keycloak-js PKCE login of the authority operator m.m) against the real stack: list of participants (the shim table over the REAL IdP),
detail of the provider participant, the off-board dialog (reason of 20 to 2000 characters), the result. Screenshots in screens/phase5/. Also records the accessible name of
#status-filter-toggle (the axe check itself is smoke-helpers/phase5_axe.py). Same browser setup as phase4_ui.py."""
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
    body = lambda: pg.inner_text("body")

    def login():
        pg.goto(BASE + "/"); pg.wait_for_selector("#username", timeout=90000)
        pg.fill("#username", "m.m"); pg.fill("#password", "Simpl-demo-1"); pg.click("#kc-login")
        pg.wait_for_selector("#list-heading"); pg.wait_for_load_state("networkidle"); shot("01-list-after-login")
        assert pg.inner_text("#list-heading").strip(), "empty list heading"
    step("login of operator m.m through the real authority Keycloak (PKCE), participant list shown", login)

    def listed():
        pg.wait_for_selector(f"[id='org-{PID}']"); shot("02-list-with-provider")
    step("the provider participant is listed (shim table over the real Identity Provider)", listed)

    def a11y():
        n = pg.evaluate("""() => { const e = document.querySelector('#status-filter-toggle'); if (!e) return null;
            const ids = (e.getAttribute('aria-labelledby')||'').split(/\\s+/).filter(Boolean);
            return ids.length ? ids.map(i => (document.getElementById(i)||{}).textContent||'').join(' | ') : (e.getAttribute('aria-label') || e.textContent || '').trim() }""")
        print(f"     a11y: #status-filter-toggle named '{n}'", flush=True)
        assert n
    step("a11y probe of #status-filter-toggle recorded", a11y)

    def detail():
        pg.click(f"[id='org-{PID}']"); pg.wait_for_selector("#credentials-heading"); pg.wait_for_load_state("networkidle"); shot("03-detail-active")
        st = pg.inner_text("section[aria-labelledby='status-heading']")
        assert "active" in st.lower(), st[:120]
    step("detail page opens: status ACTIVE, credential list from the real IdP", detail)

    def dialog():
        pg.locator("button", has_text="Off-board").first.click(); pg.wait_for_selector("#dlg-submit"); shot("04-dialog-confirm")
        btn = pg.locator("#dlg-submit"); reason = pg.locator("#reason")
        assert btn.is_disabled(), "submit must be disabled without a reason"
        reason.fill("short"); assert btn.is_disabled(), "5 characters must not enable submit"
        reason.fill(REASON); shot("05-dialog-reason"); assert not btn.is_disabled()
    step("off-board dialog: submit stays disabled until the reason has 20 characters", dialog)

    def run():
        t0 = time.time(); pg.locator("#dlg-submit").click()
        pg.wait_for_function("() => /is offboarded|Status now: Offboarded/i.test(document.body.innerText)", timeout=120000)
        dt = time.time() - t0; shot("06-result")
        print(f"     result after {dt:.1f}s", flush=True)
    step("result: the participant is offboarded (real revocation, account at the authority disabled)", run)

    def closed():
        c = pg.locator("#dlg-close, button:has-text('Close')")
        if c.count(): c.last.click()
        pg.wait_for_timeout(1500); pg.wait_for_load_state("networkidle"); shot("07-detail-offboarded")
        assert "offboarded" in pg.inner_text("section[aria-labelledby='status-heading']").lower()
    step("after closing, the detail page shows OFFBOARDED", closed)
    b.close()
sys.exit(0 if all(ok_all) else 1)
