import os
import sys
import time
import uuid

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), "..")))

from lib import config  # noqa: E402
from lib.wiremock import WireMock  # noqa: E402


def before_all(context):
    context.config.setup_logging()
    context.stubs_wm = WireMock(config.STUBS_URL, "stubs")
    context.agents_wm = WireMock(config.AGENTS_ADMIN_URL, "agents")


def before_scenario(context, scenario):
    if config.EXCLUDE_SLOW and "slow" in scenario.effective_tags:
        scenario.skip("EXCLUDE_SLOW=1")
        return
    context.rid = uuid.uuid4().hex[:10]
    context.started = time.time()
    context.scenario_started = context.started
    context.user = "operator1"
    context.participants = {}
    context.users = {}           # alias (U1) -> uuid
    context.agent_answers = {}   # host -> list of answers
    context.agent_mapping_ids = {}
    context.dirty = set()
    context.resp = None
    context.resp_elapsed = None
    context.sent_at = None
    context.attempts = {}
    context.requests = {}
    context.background = {}
    context.marks = {}
    context.base_url = config.API_URL
    if "ui" in scenario.effective_tags:
        from lib import ui
        if getattr(context, "_ui_browser", None) is None:
            context._ui_browser = ui.Browser()
        context.ui = ui.Session(context._ui_browser, context.rid)


def after_scenario(context, scenario):
    if getattr(context, "ui", None) is not None:
        context.ui.close_context()
        context.ui = None
    for t in getattr(context, "background", {}).values():
        t.join(timeout=90)
    for wm in (getattr(context, "stubs_wm", None), getattr(context, "agents_wm", None)):
        if wm is not None:
            wm.remove_all_created()
    if "fault" in scenario.effective_tags:
        _restore_containers()


def after_all(context):
    if getattr(context, "_ui_browser", None) is not None:
        context._ui_browser.close()


def _restore_containers():
    """A @fault scenario stops or kills a container. Whatever happened in it, start both again and wait until they
    are ready, so a failed step never leaves the stack down for later scenarios (SR-12)."""
    from lib import infra
    for name in (config.KAFKA_CONTAINER, config.BACKEND_CONTAINER):
        try:
            infra.docker("start", name, check=False)
        except Exception as exc:  # noqa: BLE001
            print(f"after_scenario: could not start {name}: {exc}")
    try:
        infra.wait_kafka()
    except Exception as exc:  # noqa: BLE001
        print(f"after_scenario: Kafka not ready: {exc}")
    try:
        infra.wait_ready()
    except Exception as exc:  # noqa: BLE001
        print(f"after_scenario: backend not ready: {exc}")
