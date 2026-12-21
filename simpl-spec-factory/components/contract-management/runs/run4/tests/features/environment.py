import os
import time

from lib import config as C
from lib import stubs


def before_all(context):
    context.config.setup_logging()


def before_scenario(context, scenario):
    context.recs = {}
    context.vcs = {}
    context.mods = {"headers": {}, "add": {}, "drop": [], "set": {}, "query": None, "pad": None,
                    "content_type": None, "accept": None}
    context.resp = None
    context.cleanups = []
    context.mark = {}
    context.breaker_wait = False
    if os.environ.get("SKIP_SLOW") == "1" and "slow" in scenario.effective_tags:
        scenario.skip("SKIP_SLOW=1")
        return
    if "store-down" not in scenario.effective_tags:
        stubs.reset_all()


def after_scenario(context, scenario):
    # restore every stub mode this scenario changed, in reverse order
    restored = False
    for fn in reversed(context.cleanups):
        try:
            fn()
            restored = True
        except Exception as exc:  # a failed restore is reported, the run goes on
            print("cleanup failed: %s" % exc)
    if restored and ("breaker" in scenario.effective_tags):
        # the circuit breaker of decision D32 stays open for 30 s: later scenarios must not meet it open
        time.sleep(C.BREAKER_WAIT_SECONDS)
