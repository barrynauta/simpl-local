import os, sys, uuid, time
sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
from lib import config
from lib.world import World
from lib.wire import stubs, agents

def before_all(context):
    context.config.setup_logging()
    context.slow_enabled = os.environ.get("SLOW", "1") != "0"

def after_all(context):
    try:
        from lib import ui
        ui.shutdown()
    except Exception:
        pass

def before_scenario(context, scenario):
    context.rid = uuid.uuid4().hex[:8]
    context.w = None
    context.w2 = None
    context.resp = None
    context.attempt = None
    context.req = None
    context.worlds = []
    context.seen = {}
    context.bg = {}
    context.cleanups = []
    context.host_alias = {}
    context.ui = None
    if "ui" in scenario.effective_tags:
        from lib import ui
        context.ui = ui.UI(context)
        context.cleanups.append(context.ui.close)
    if "slow" in scenario.effective_tags and not context.slow_enabled:
        scenario.skip("slow scenarios are switched off (SLOW=0)")
    if "wip" in scenario.effective_tags:
        scenario.skip("@wip: cannot run against the API as described in COVERAGE.md")

def after_scenario(context, scenario):
    for fn in reversed(context.cleanups):
        try:
            fn()
        except Exception as e:  # cleanup must never hide the result
            print("cleanup failed:", e)
    for w in context.worlds:
        try:
            w.remove()
        except Exception as e:
            print("remove failed:", e)
