"""Checks that every 'in the UI, ...' step of a runnable @ui scenario (not @wip, not @manual) matches a browser
step pattern. Exit code 1 when one does not."""
import glob
import os
import re
import sys

from behave.parser import parse_file

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "features"))
sys.path.insert(0, os.path.join(HERE, "..", "features", "steps"))
import ui_steps  # noqa: E402

missing = set()
for path in glob.glob(os.path.join(HERE, "..", "features", "ui_*.feature")):
    feat = parse_file(path)
    for sc in feat.walk_scenarios():
        tags = set(str(t) for t in feat.tags) | set(str(t) for t in sc.effective_tags)
        if tags & {"wip", "manual"}:
            continue
        for st in sc.steps:
            m = re.match(r"in the UI, (.*)", st.name)
            if m and not any(rx.match(m.group(1)) for rx, _, _ in ui_steps.STEPS):
                missing.add(f"{os.path.basename(path)}: {m.group(1)}")
for x in sorted(missing):
    print("no browser step:", x)
print(f"{len(missing)} UI step texts of runnable scenarios without a browser step")
sys.exit(1 if missing else 0)
