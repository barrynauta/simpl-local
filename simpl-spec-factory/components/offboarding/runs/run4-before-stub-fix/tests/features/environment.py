import os
import sys
import threading

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

from harness import config, docker_tools  # noqa: E402
from harness.world import World  # noqa: E402


def before_all(context):
    context.config.setup_logging()


def before_scenario(context, scenario):
    tags = set(scenario.effective_tags)
    if "wip" in tags:
        scenario.skip("@wip: cannot run against an API in this environment")
        return
    if "slow" in tags and config.SKIP_SLOW:
        scenario.skip("@slow skipped (SKIP_SLOW=1)")
        return
    context.world = World()
    context.user = "operator1"
    context.token_mode = ("user", "operator1")
    context.token_client = None
    context.extra_headers = {}
    context.base = "short" if "short-expiry" in tags else ("storedown" if "store-down" in tags else "main")
    context.vars = {}
    context.parts = {}
    context.resp = None
    context.attempt = None
    context.attempts = []
    context.background = []
    context.kafka = None
    context.finalizers = []
    context.metrics_before = None
    context.t0 = None
    context.ui = None
    if "ui" in tags:
        from harness.ui import UI
        context.ui = UI(context.world)
        context.ui.start()


def after_scenario(context, scenario):
    ui = getattr(context, "ui", None)
    if ui is not None:
        if scenario.status == "failed" and ui.page is not None:
            try:
                os.makedirs("reports/ui-failures", exist_ok=True)
                name = "".join(c if c.isalnum() else "_" for c in scenario.name)[:80]
                ui.page.screenshot(path="reports/ui-failures/%s.png" % name)
            except Exception:
                pass
        ui.stop()
    for fn in reversed(getattr(context, "finalizers", [])):
        try:
            fn()
        except Exception as e:  # cleanup must not hide the result
            print("cleanup error: %s" % e)
    for t in getattr(context, "background", []):
        t.join(timeout=5)
    k = getattr(context, "kafka", None)
    if k:
        k.close()
    w = getattr(context, "world", None)
    if w:
        w.cleanup()


def after_all(context):
    try:
        from harness import ui
        ui.stop_browser()
    except Exception:
        pass
