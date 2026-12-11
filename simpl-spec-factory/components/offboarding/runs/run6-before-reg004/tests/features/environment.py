import os
import sys
import threading
import time

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

from behave import register_type  # noqa: E402
import parse  # noqa: E402

from support import config, model  # noqa: E402
from support.util import RUN_ID  # noqa: E402


@parse.with_pattern(r"[PQGR]")
def _pn(text):
    return text


@parse.with_pattern(r"s?")
def _plural(text):
    return text


@parse.with_pattern(r'[^"]*')
def _unquoted(text):
    return text


register_type(Pn=_pn, S=_plural, Q=_unquoted)


def before_all(context):
    context.config.setup_logging()


def before_scenario(context, scenario):
    context.vars = {"RID": RUN_ID + "-" + str(int(time.time() * 1000) % 100000000)}
    context.pcs = {}
    context.auth = ("user", "operator1")
    context.base = config.API_BASE
    context.answer = None
    context.notes = {}
    context.cleanups = []
    context.marks = {}
    # Journal marks at the start of the scenario: without them a check on calls also counted calls of earlier
    # scenarios that used the same agent host (the pool of 60 is handed out again), run 6 fix.
    from support.model import STUBS, AGENTS
    context.marks0 = {"s": STUBS.server_now(), "a": AGENTS.server_now()}
    context.bg = {}
    context.t0 = time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime(time.time() - 2))
    context.log_container = None
    context.req_headers = {}
    context.last_op = None
    if "wip" in scenario.effective_tags:
        scenario.skip("wip")


def after_all(context):
    try:
        from support import ui as _ui
        _ui.shutdown()
    except Exception:
        pass


def after_scenario(context, scenario):
    if getattr(context, "ui", None):
        try:
            context.ui.close()
        except Exception as e:
            print("ui cleanup failed: %s" % e)
    for fn in reversed(context.cleanups):
        try:
            fn()
        except Exception as e:  # cleanup must never hide the result
            print("cleanup failed: %s" % e)
    for t in list(context.bg.values()):
        if isinstance(t, threading.Thread):
            t.join(timeout=1)
    for p in context.pcs.values():
        try:
            p.cleanup()
        except Exception as e:
            print("stub cleanup failed: %s" % e)
