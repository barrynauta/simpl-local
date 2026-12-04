"""UI steps (step 60). Each @ui scenario carries its criterion as text; the browser check
for that criterion is looked up by its @AC_ tag in support/ui_checks.py and run in three
phases: situation (arrange), action (act), outcome (assert). See support/ui.py for the
locator rules. Scenarios tagged @manual are not run (./run.sh ui excludes them)."""
import json
import os
import re
import sys

from behave import given, then, when

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))

from support import steptypes  # noqa: E402,F401

# Playwright is imported only when a UI step runs, so the API modes (without Playwright
# in their virtualenv) can load this module.


def Ui(user):  # noqa: N802
    from support.ui import Ui as _Ui
    return _Ui(user)

REPORTS = os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))), "reports")


def _ac(context):
    tags = [t[3:] for t in context.scenario.effective_tags if t.startswith("AC_")]
    return tags[0] if tags else None


def _start(context, user):
    context.ui = Ui(user)
    from support.ui_checks import CHECKS
    ac = _ac(context)
    fn = CHECKS.get(ac)
    assert fn, f"no browser check for {ac}: bind it in support/ui_checks.py or tag the scenario @manual"
    context.ui_phases = fn(context.ui, context)


def _advance(context, last=False):
    gen = getattr(context, "ui_phases", None)
    if gen is None:
        return
    try:
        if last:
            for _ in gen:
                pass
            context.ui_phases = None
        else:
            next(gen)
    except StopIteration:
        context.ui_phases = None


@given('"{user:Q}" is signed in to the UI')
def step_ui_signed_in(context, user):
    _start(context, user)


@given('a visitor who is not signed in opens the UI')
def step_ui_visitor(context):
    _start(context, None)


@given('the UI situation is')
def step_ui_situation(context):
    _advance(context)


@when('the UI user does')
def step_ui_action(context):
    _advance(context)


@then('the UI shows')
def step_ui_outcome(context):
    _advance(context, last=True)


# ------------------------------------------------------------------ accessibility (NFR-10, WCAG 2.1 AA)

A11Y_TAGS = ["wcag2a", "wcag2aa", "wcag21a", "wcag21aa"]


def _axe(page):
    from axe_playwright_python.sync_playwright import Axe
    result = Axe().run(page, options={"runOnly": {"type": "tag", "values": A11Y_TAGS}})
    return result.response


@given('"{user:Q}" opens the page "{page:Q}" of the UI')
def step_a11y_open(context, user, page):
    from support import a11y_pages
    context.ui = Ui(user)
    context.a11y_page = page
    a11y_pages.open_page(context, context.ui, page)


@then('an axe check for WCAG 2.1 AA reports no violations')
def step_a11y_check(context):
    resp = _axe(context.ui.page)
    violations = resp.get("violations", [])
    summary = [{"id": v["id"], "impact": v.get("impact"), "help": v.get("help"), "nodes": len(v.get("nodes", [])),
                "targets": [n.get("target") for n in v.get("nodes", [])][:5]} for v in violations]
    os.makedirs(REPORTS, exist_ok=True)
    path = os.path.join(REPORTS, "ui-a11y.json")
    data = {}
    if os.path.exists(path):
        try:
            data = json.load(open(path))
        except Exception:
            data = {}
    data[context.a11y_page] = {"url": re.sub(r"[0-9a-f]{8}-[0-9a-f-]{27}", "{id}", context.ui.page.url),
                               "violations": summary, "incomplete": len(resp.get("incomplete", [])),
                               "passes": len(resp.get("passes", []))}
    json.dump(data, open(path, "w"), indent=2)
    for v in summary:
        print(f"  a11y {context.a11y_page}: {v['id']} ({v['impact']}) on {v['nodes']} node(s): {v['help']}")
    assert not violations, (f"{len(violations)} WCAG 2.1 AA violation(s) on {context.a11y_page}: "
                            + "; ".join(f"{v['id']} ({v['impact']}, {v['nodes']} nodes)" for v in summary))
