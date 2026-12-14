"""behave hooks of the Onboarding API suite."""
import os
import sys

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "lib"))

from onbtest import stubs  # noqa: E402
from onbtest.world import World  # noqa: E402

NOT_RUN_HERE = {"ui", "wip", "manual"}


def before_all(context):
    context.stubs_ready = False
    if stubs.admin_available():
        stubs.remove_suite_mappings()
        stubs.install_defaults()
        context.stubs_ready = True


def before_scenario(context, scenario):
    tags = set(scenario.effective_tags)
    if tags & NOT_RUN_HERE and os.environ.get("RUN_UI_STEPS") != "1":
        scenario.skip("UI, manual or wip scenario: not run by the API suite")
        return
    context.w = World()


def after_step(context, step):
    """A failed UI step leaves a screenshot in reports/ui-screens/ (step 60)."""
    if step.status != "failed":
        return
    k = getattr(context, "kit", None)
    s = getattr(k, "s", None) if k is not None else None
    if s is None:
        return
    try:
        folder = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "reports", "ui-screens")
        os.makedirs(folder, exist_ok=True)
        name = "".join(c if c.isalnum() or c in "-_" else "_" for c in context.scenario.name)[:90]
        s.page.screenshot(path=os.path.join(folder, name + ".png"), full_page=True)
    except Exception:
        pass


def after_scenario(context, scenario):
    context.kit = None
    w = getattr(context, "w", None)
    if w is not None:
        errors = w.cleanup()
        if errors:
            print("cleanup problems: " + "; ".join(errors))
        context.w = None


def after_all(context):
    if getattr(context, "stubs_ready", False):
        stubs.remove_suite_mappings()
    if os.environ.get("RUN_UI_STEPS") == "1":
        from onbtest import ui
        ui.shutdown()
