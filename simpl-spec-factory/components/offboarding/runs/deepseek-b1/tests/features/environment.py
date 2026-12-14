import os
import sys
import time
import uuid

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

from lib import config, helpers  # noqa: E402


def before_all(context):
    context.suite_id = uuid.uuid4().hex[:8]


def before_scenario(context, scenario):
    context.rid = uuid.uuid4().hex[:10]
    context.owner = f"suite-{context.suite_id}-{context.rid}"
    context.participants = {}
    context.requests_of = {}
    context.stopped_attempt = {}
    context.noted = {}
    context.responses = []
    context.cleanups = []
    context.user = "operator1"
    context.resp = None
    context.attempt = None
    context.background = None
    context.tags_now = set(scenario.effective_tags)
    context.api_url = config.STORE_DOWN_API_URL if "store-down" in context.tags_now else config.API_URL
    context.started = time.time()
    context.ui = None
    if context.config.dry_run:
        return
    helpers.reset_marks(context)
    if "ui" in context.tags_now:
        from lib.ui import UI
        context.ui = UI(context)  # a new browser context per scenario: no stored sessions
        return
    # names are remembered while the containers run: a stopped one publishes no port, and its
    # logs must still be readable afterwards
    from lib import docker_ctl
    try:
        docker_ctl.remember_all()
    except Exception as exc:  # no docker: the steps that need it fail with their own message
        print(f"docker not available: {exc}")
    from lib.kafka_reader import notifications
    try:
        notifications.start()
    except Exception as exc:  # only the e-mail steps need Kafka; they fail with their own message
        print(f"Kafka not reachable: {exc}")


def after_all(context):
    if "lib.ui" in sys.modules:
        sys.modules["lib.ui"].shutdown()


def after_scenario(context, scenario):
    problems = []
    ui = getattr(context, "ui", None)
    if ui is not None:
        if scenario.status.name in ("failed", "error") and ui.page is not None:
            try:
                os.makedirs("reports/screenshots", exist_ok=True)
                name = "".join(c if c.isalnum() else "_" for c in scenario.name)[:100]
                ui.page.screenshot(path=f"reports/screenshots/{name}.png", full_page=True, timeout=5000)
            except Exception as exc:
                problems.append(f"screenshot: {exc}")
        ui.close()
    for undo in reversed(getattr(context, "cleanups", [])):
        try:
            undo()
        except Exception as exc:
            problems.append(str(exc))
    background = getattr(context, "background", None)
    if background is not None:
        background.thread.join(75)
    for p in getattr(context, "participants", {}).values():
        if p.installed_at is None or getattr(p, "keep_stubs", False):
            continue
        try:
            p.cleanup()
        except Exception as exc:
            problems.append(str(exc))
    if problems:
        print("cleanup problems: " + "; ".join(problems))
