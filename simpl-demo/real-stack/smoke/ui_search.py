"""Loads the catalogue UI through the router, runs a quick search and takes a screenshot. Usage: ui_search.py <png path>"""
import sys
from playwright.sync_api import sync_playwright
out = sys.argv[1]
with sync_playwright() as p:
    b = p.chromium.launch()
    pg = b.new_page(viewport={"width": 1400, "height": 900})
    pg.goto("http://localhost:38100/", wait_until="networkidle", timeout=60000)
    pg.fill("#quick-search-inpage", "Demo application offering")
    pg.click("#quick-search-submit-button")
    pg.wait_for_selector("text=Demo application offering >> nth=-1", timeout=30000)
    pg.wait_for_timeout(1000)
    pg.screenshot(path=out)
    body = pg.inner_text("body")
    b.close()
ok = "1 result" in body and "Demo application offering" in body
print("UI_OK" if ok else "UI_FAIL")
sys.exit(0 if ok else 1)
