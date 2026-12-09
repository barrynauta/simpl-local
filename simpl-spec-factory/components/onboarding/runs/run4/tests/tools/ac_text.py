"""Prints the acceptance criteria section of the live stories (reading aid for the writer)."""
import os, re, sys
sys.path.insert(0, os.path.dirname(__file__))
from live_acs import load, INPUT

stories, retired, _ = load()
sel = sys.argv[1] if len(sys.argv) > 1 else ""
width = int(sys.argv[2]) if len(sys.argv) > 2 else 240
for s in stories:
    if not s["live"] or (sel == "api" and "[UI]" in s["title"]) or (sel == "ui" and "[UI]" not in s["title"]):
        continue
    path = os.path.join(INPUT, "specs", "stories", s["key"] + ".md")
    if not os.path.exists(path):
        print("##", s["key"], "NO FILE"); continue
    text = open(path).read()
    i = text.lower().find("acceptance criteria")
    body = text[i:] if i >= 0 else text.split("## Description", 1)[-1]
    body = body.split("\n## ", 1)[0]
    lines = [re.sub(r"\\$", "", l).strip() for l in body.splitlines()[1:]]
    lines = [l for l in lines if l and l not in ("\\",)]
    print(f'## {s["key"]} {s["title"][:70]} live={",".join(a.split("/")[1] for a in s["live"])} ret={",".join(a.split("/")[1] for a in s["retired"]+s["struck"])}')
    for l in lines[:40]:
        print("  " + l[:width])
