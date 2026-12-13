"""WCAG 2.1 AA check with axe-core on the schema list and details pages. Run: e2e/.venv/bin/python e2e/axe_check.py"""
import sys, json
sys.path.insert(0, 'e2e')
from playwright.sync_api import sync_playwright
import ui_check as u
axe = open('node_modules/axe-core/axe.min.js').read()
failed = False
with sync_playwright() as p:
    b = p.chromium.launch(); page = b.new_context(bypass_csp=True).new_page()
    u.login(page, 'ga-admin')
    page.wait_for_selector('[data-testid=schema-table]')
    page.wait_for_timeout(1500)
    for label in ['list', 'detail']:
        if label == 'detail':
            first = page.locator('[data-testid^=view-]').first
            first.click(); page.wait_for_timeout(2000)
        page.add_script_tag(content=axe)
        res = page.evaluate("async () => (await axe.run(document, {runOnly: {type: 'tag', values: ['wcag2a','wcag2aa','wcag21a','wcag21aa']}})).violations.map(v => ({id: v.id, nodes: v.nodes.map(n => n.html.slice(0,200))}))")
        print(label, json.dumps(res, indent=1))
        failed = failed or bool(res)
    b.close()
sys.exit(1 if failed else 0)
