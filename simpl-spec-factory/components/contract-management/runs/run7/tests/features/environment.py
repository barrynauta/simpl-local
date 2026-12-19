import os
import sys
import time

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "lib"))

import factory as f  # noqa: E402


def before_scenario(context, scenario):
    context.r = f.Record()
    context.records = {}
    context.response = None
    context.changed_modes = set()
    context.marks = {}
    context.memo = {}


def after_scenario(context, scenario):
    if context.changed_modes:
        for name in context.changed_modes:
            f.set_mode(name, "OK")
        # let an opened circuit breaker close again (decision D62)
        time.sleep(f.BREAKER_OPEN + 1)
