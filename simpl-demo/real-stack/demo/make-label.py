#!/usr/bin/env python3
"""Renders demo/clips/act3-label.png: the corner label record.sh lays over act 3 (Off-boarding) for its whole length,
so the viewer never forgets which part is the factory build and which parts are stubbed.
A transparent PNG, overlaid at join time, so act 3 does not have to be recorded again on a clean stack.
Usage: python make-label.py   (the venv with playwright, as for record.py)"""
import os
from playwright.sync_api import sync_playwright

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.environ.get("LABEL_OUT", os.path.join(HERE, "clips", "act3-label.png"))
TEXT = os.environ.get("LABEL_TEXT", "Off-boarding service: factory build. Other components: stubbed")
HTML = """<html><body style="margin:0;background:transparent">
<div id="l" style="display:inline-block;background:rgba(9,20,45,.94);color:#fff;border:3px solid #ff7b72;border-radius:8px;
 font:700 26px -apple-system,Helvetica,Arial,sans-serif;padding:7px 18px">%s</div></body></html>""" % TEXT

os.makedirs(os.path.dirname(OUT), exist_ok=True)
with sync_playwright() as pw:
    b = pw.chromium.launch(args=["--force-device-scale-factor=1"])
    pg = b.new_page(viewport={"width": 1920, "height": 200}, device_scale_factor=1)
    pg.set_content(HTML)
    pg.locator("#l").screenshot(path=OUT, omit_background=True)
    b.close()
print("written", OUT)
