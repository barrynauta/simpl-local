"""Every scenario gets its own run id, participants, journal marks and cleanups."""
import datetime
import os
import sys
import time
import uuid

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

from lib import config, infra, wire  # noqa: E402


def before_scenario(context, scenario):
    context.rid = uuid.uuid4().hex[:10]
    context.parts, context.notes, context.forced, context.stopped = {}, {}, {}, {}
    context.forced_reason = {}
    context.attempts, context.stopped_services = {}, {}
    context.calls, context.cleanups = [], []
    context.me, context.resp, context.background = None, None, None
    context.base = config.API
    context.ui_stub = None
    if "ui" in scenario.effective_tags:
        from lib import ui
        context.ui_stub = ui.ListStub()
        # one Chromium for the run, kept at run level (behave drops scenario attributes)
        if "browser" not in context.run_wide:
            context.run_wide["browser"] = ui.Browser()
        context.browser = context.run_wide["browser"]
    context.mark_stubs = wire.stubs.mark()
    context.mark_agents = wire.agents.mark()
    context.log_since = (datetime.datetime.now(datetime.timezone.utc)
                         - datetime.timedelta(seconds=1)).strftime("%Y-%m-%dT%H:%M:%SZ")
    context.kafka = infra.Kafka()
    context.kafka.mark()
    context.started_call = time.time()


def before_step(context, step):
    # the moment of the last When step, for checks that measure from my call
    if step.step_type == "when":
        context.started_call = time.time()


def before_all(context):
    context.run_wide = {}


def after_all(context):
    if "browser" in context.run_wide:
        context.run_wide["browser"].stop()


def after_scenario(context, scenario):
    problems = []
    if context.ui_stub:
        if context.browser.page and scenario.status.name in ("failed", "error"):
            os.makedirs("reports/ui-failures", exist_ok=True)
            name = "".join(c if c.isalnum() else "_" for c in scenario.name)[:100]
            try:
                context.browser.page.screenshot(path="reports/ui-failures/%s.png" % name)
            except Exception as e:
                problems.append(repr(e))
        context.browser.close_context()
        try:
            context.ui_stub.remove()
        except Exception as e:
            problems.append(repr(e))
    for cleanup in reversed(context.cleanups):
        try:
            cleanup()
        except Exception as e:
            problems.append(repr(e))
    if context.cleanups:
        # a stopped instance must answer again before the next scenario
        for base in (config.API, config.LOCK):
            try:
                infra.ready(base, 90)
            except Exception as e:
                problems.append(repr(e))
    if context.background:
        context.background[0].join(130)
    for p in context.parts.values():
        try:
            p.remove()
        except Exception as e:
            problems.append(repr(e))
    if problems:
        print("cleanup problems of %s: %s" % (scenario.name, problems))
