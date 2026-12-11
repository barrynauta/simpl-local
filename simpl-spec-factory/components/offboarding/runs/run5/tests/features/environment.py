import os
import re
import sys
import time
import uuid

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "lib"))

from offb import config as C  # noqa: E402
from offb import infra  # noqa: E402
from offb.wiremock import WireMock  # noqa: E402


def before_all(context):
    context.cfg = C
    context.stubs = WireMock(C.STUBS_URL, "stubs")
    context.agents = WireMock(C.AGENTS_ADMIN_URL, "agents")
    context.notices = infra.Notices()
    context.ui_browser = {"b": None}   # one Chromium for the run, made on first UI use (lives across scenarios)


def before_scenario(context, scenario):
    context.rid = uuid.uuid4().hex[:10]
    context.started = time.time()
    context.participants = {}
    context.mapping_ids = {"stubs": [], "agents": []}
    context.labels = {}
    context.published = set()
    context.user = "operator1"
    context.anonymous = False
    context.token_override = None
    context.backend = C.API_URL
    context.resp = None
    context.body = None
    context.attempts = {}
    context.requests = {}
    context.threads = []
    context.clock_set = False
    context.stopped = []
    context.paused = []
    context.extra_headers = {}
    context.notes = {}
    context.marks = None
    context.kafka_mark = None
    context.ui = None
    context.ui_extra = []
    context.ui_sent = {}
    context.ui_obs = []
    if "ui" in scenario.effective_tags or "wip" in scenario.effective_tags:
        return
    try:
        context.marks = {"stubs": context.stubs.mark(), "agents": context.agents.mark()}
    except AssertionError as exc:
        context.setup_error = str(exc)
        raise


def after_scenario(context, scenario):
    for view in [getattr(context, "ui", None)] + list(getattr(context, "ui_extra", []) or []):
        if view is not None:
            if scenario.status == "failed" and os.environ.get("UI_SCREENSHOTS", "1") == "1":
                try:
                    os.makedirs(os.path.join(HERE, "..", "reports", "ui-screenshots"), exist_ok=True)
                    name = re.sub(r"[^A-Za-z0-9_-]+", "_", scenario.name)[:80]
                    view.page.screenshot(path=os.path.join(HERE, "..", "reports", "ui-screenshots", f"{name}.png"))
                except Exception:  # noqa: BLE001
                    pass
            view.close()
    context.ui = None
    context.ui_extra = []
    for t in getattr(context, "threads", []):
        t.join(timeout=120)
    if getattr(context, "clock_set", False):
        infra.reset_clock()
    for name in getattr(context, "paused", []):
        infra.docker("unpause", name, check=False)
    for name in getattr(context, "stopped", []):
        if not infra.container_running(name):
            infra.docker("start", name, check=False)
    if getattr(context, "stopped", []):
        # wait until the backends answer again so the next scenario does not start against a dead stack
        try:
            infra.wait_http_ok(f"{C.MANAGEMENT_URL}/health/readiness", timeout=120,
                               ok=lambda r: r.status_code == 200)
        except AssertionError:
            pass
    ids = getattr(context, "mapping_ids", {})
    if ids:
        context.stubs.delete(ids.get("stubs", []))
        context.agents.delete(ids.get("agents", []))


def after_all(context):
    browser = context.ui_browser.get("b")
    if browser is not None:
        browser.close()
