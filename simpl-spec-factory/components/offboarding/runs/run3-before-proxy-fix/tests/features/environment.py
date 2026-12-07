import sys
import os
import uuid

sys.path.insert(0, os.path.dirname(__file__))

from support import config, kafka, sim, wm  # noqa: E402
from support import ui  # noqa: E402


def before_all(context):
    context.config.setup_logging()
    try:
        kafka.start()
    except Exception:
        pass


def before_scenario(context, scenario):
    context.rid = uuid.uuid4().hex[:8]
    context.parts = {}
    context.agents = {}
    context.saved = {}
    context.attempts = []
    context.caller = {"user": "operator1"}
    context.req = {}
    context.base = config.API_URL
    context.cleanups = []
    context.resp = None
    context.counts_before = None
    context.counts_after = None
    tags = set(scenario.effective_tags)
    context.ui = ui.new_state(context.rid) if "ui" in tags else None
    if config.SKIP_SLOW and "slow" in tags:
        scenario.skip("SKIP_SLOW=1")
    if config.SKIP_FAULT and "fault" in tags:
        scenario.skip("SKIP_FAULT=1")


def after_scenario(context, scenario):
    if getattr(context, "ui", None) is not None:
        if scenario.status == "failed":
            try:
                os.makedirs("reports/ui-screenshots", exist_ok=True)
                context.ui.page.screenshot(path="reports/ui-screenshots/%s.png" % scenario.name[:60].replace("/", "_").replace(" ", "_"))
            except Exception:
                pass
        ui.close_context(context.ui)
    for fn in reversed(getattr(context, "cleanups", [])):
        try:
            fn()
        except Exception as e:  # pragma: no cover
            print("cleanup failed: %s" % e)
    try:
        wm.stubs().remove_by_metadata(context.rid)
        wm.agents().remove_by_metadata(context.rid)
    except Exception:
        pass


def after_all(context):
    ui.shutdown()
