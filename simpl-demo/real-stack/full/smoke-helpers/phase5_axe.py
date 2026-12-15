#!/usr/bin/env python3
"""Runs axe-core (WCAG 2.0 and 2.1, A and AA, the tags of the run 5 suite) on the Off-boarding participant list,
logged in as the operator m.m. phase5_axe.py <fulldir>: prints one line per violation and exits 1 if there is any.
axe.min.js is axe-core 4.14.1 (MPL-2.0), copied from the run 5 test environment (axe-playwright-python)."""
import base64, subprocess, sys
from playwright.sync_api import sync_playwright

FULL = sys.argv[1]
BASE = "https://offboarding-ui.simpl.test:8443"
TAGS = ["wcag2a", "wcag2aa", "wcag21a", "wcag21aa"]

def spki():
    pub = subprocess.run(["openssl", "x509", "-in", FULL + "/certs/server.crt", "-pubkey", "-noout"], capture_output=True).stdout
    der = subprocess.run(["openssl", "pkey", "-pubin", "-outform", "der"], input=pub, capture_output=True).stdout
    return base64.b64encode(subprocess.run(["openssl", "dgst", "-sha256", "-binary"], input=der, capture_output=True).stdout).decode()

with sync_playwright() as p:
    b = p.chromium.launch(args=["--host-resolver-rules=MAP *.simpl.test 127.0.0.1", "--ignore-certificate-errors-spki-list=" + spki()])
    pg = b.new_context(viewport={"width": 1400, "height": 1000}, bypass_csp=True).new_page(); pg.set_default_timeout(60000)   # run 7 serves script-src 'self' (good); only the test browser may inject axe
    pg.goto(BASE + "/"); pg.wait_for_selector("#username")
    pg.fill("#username", "m.m"); pg.fill("#password", "Simpl-demo-1"); pg.click("#kc-login")
    pg.wait_for_selector("#list-heading, [data-list-heading]"); pg.wait_for_selector("#status-filter-toggle"); pg.wait_for_load_state("networkidle")
    pg.add_script_tag(path=FULL + "/smoke-helpers/axe.min.js")
    res = pg.evaluate("tags => axe.run(document, {runOnly: {type: 'tag', values: tags}})", TAGS)
    b.close()

bad = res["violations"]
for v in bad:
    for n in v["nodes"]:
        print(f"     axe {v['id']} ({v['impact']}) on {n['target']}: {v['help']}")
print(f"     axe {res['testEngine']['version']}: {len(bad)} violation(s), {len(res['passes'])} rules passed on the participant list")
sys.exit(1 if bad else 0)
