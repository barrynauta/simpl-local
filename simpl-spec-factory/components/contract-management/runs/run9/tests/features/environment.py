import os
import sys
import time

sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "fixtures"))

import world  # noqa: E402


def before_scenario(context, scenario):
    context.cm = world.Cfg.api
    context.c = None
    context.others = {}
    context.resp = None
    context.faulted = set()
    context.memo = {}
    if "store-down" not in scenario.effective_tags:
        for n in world.NEIGHBOURS:
            try:
                world.Stubs.mode(n, "OK")
            except Exception:  # the scenario itself will report a missing stub
                pass


def after_scenario(context, scenario):
    if context.faulted:
        for n in context.faulted:
            world.Stubs.mode(n, "OK")
        # let an open circuit breaker reach half-open (D62)
        time.sleep(world.Cfg.breaker_open + 1)
