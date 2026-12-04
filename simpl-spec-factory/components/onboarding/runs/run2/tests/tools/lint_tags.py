"""Checks the tagging rules of the brief: every scenario has an AC tag or a decision
tag; @ui scenarios exist only in ui_*.feature files. Exit 1 on a violation."""
import glob
import os
import re
import sys

HERE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
bad = []
for path in sorted(glob.glob(os.path.join(HERE, "features", "*.feature"))):
    feature_tags = []
    pending = []
    for no, line in enumerate(open(path, encoding="utf-8"), 1):
        s = line.strip()
        if s.startswith("@"):
            pending += s.split()
            continue
        if s.startswith("Feature:"):
            feature_tags, pending = pending, []
            continue
        if s.startswith(("Scenario:", "Scenario Outline:")):
            tags = feature_tags + pending
            pending = []
            has_ac = any(t.startswith("@AC_") for t in tags)
            has_dec = any(re.match(r"@[DEQ]\d+$", t) for t in tags)
            if not (has_ac or has_dec):
                bad.append("%s:%d scenario without AC or decision tag" % (os.path.basename(path), no))
            if "@ui" in tags and not os.path.basename(path).startswith("ui_"):
                bad.append("%s:%d @ui outside a ui_ file" % (os.path.basename(path), no))
        elif s and not s.startswith("#"):
            pending = [] if not s.startswith("Examples") else pending
print("\n".join(bad) or "tags ok")
sys.exit(1 if bad else 0)
