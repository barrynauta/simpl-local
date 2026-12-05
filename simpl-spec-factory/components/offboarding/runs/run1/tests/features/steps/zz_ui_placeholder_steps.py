"""Placeholder definitions for the @ui scenarios (Gherkin only in step 40).

Step 60 replaces this module with browser steps (Playwright for Python). Until then every UI step is registered
from the UI feature files themselves and skips its scenario, so a dry run finds no undefined step and the API run
never executes UI scenarios (run.sh excludes @ui anyway).
"""
import glob
import os
import re

from behave import step
from behave.step_registry import AmbiguousStep

_HERE = os.path.dirname(__file__)


def _pending(context, **_kw):
    context.scenario.skip("UI scenario: browser steps are added in step 60")


def _patterns():
    seen = set()
    for path in sorted(glob.glob(os.path.join(_HERE, "..", "ui", "*.feature"))):
        in_examples = False
        for raw in open(path, encoding="utf-8"):
            line = raw.strip()
            if line.startswith(("Examples:", "Scenarios:")):
                in_examples = True
                continue
            if line.startswith(("Scenario", "Feature", "Background", "@")):
                in_examples = False
                continue
            if in_examples or line.startswith("|"):
                continue
            m = re.match(r"^(Given|When|Then|And|But)\s+(.*)$", line)
            if not m:
                continue
            text = m.group(2)
            n = [0]

            def repl(_):
                n[0] += 1
                return "{p%d}" % n[0]

            pattern = re.sub(r'"[^"]*"|<[^>]+>', lambda mm: ('"' + repl(mm) + '"') if mm.group(0).startswith('"')
                             else repl(mm), text)
            pattern = pattern.replace("{participantId}", "{{participantId}}")
            if pattern not in seen:
                seen.add(pattern)
                yield pattern


for _p in _patterns():
    try:
        step(_p)(_pending)
    except AmbiguousStep:
        pass
