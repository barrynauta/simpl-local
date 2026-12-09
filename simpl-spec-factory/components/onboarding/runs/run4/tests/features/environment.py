"""behave hooks: a unique run id per scenario, scenario variables, cleanup of what the scenario changed outside
its own data (WireMock mappings, status labels)."""
import os
import sys
import uuid

sys.path.insert(0, os.path.join(os.path.dirname(__file__)))

from behave import use_step_matcher  # noqa: E402

from lib import stubs  # noqa: E402
from lib.api import call  # noqa: E402

use_step_matcher("re")


def before_all(context):
    context.config.setup_logging()


def before_scenario(context, scenario):
    context.rid = "r" + uuid.uuid4().hex[:10]
    context.vars = {}
    context.owners = {}
    context.cleanup = []
    context.validator_mappings = {}
    context.flow_ready = False
    context.response = None
    context.target = "gateway"
    context.last_upload = None
    context.mail = None
    context.log = None
    context.ui = None
    if "store_down" in scenario.effective_tags:
        _require_store_down_backend(scenario)


def _require_store_down_backend(scenario):
    """The build profile (api_store_down, stack.sh store-down-up) provides a second backend with an unreachable
    store. When it is not running the scenario fails here with a clear message instead of a misleading check."""
    import requests
    from lib import config as C
    try:
        requests.get(C.STORE_DOWN_API_URL + "/v1/info/version", timeout=10)
    except requests.RequestException as e:
        raise AssertionError(f"the store-down backend at {C.STORE_DOWN_API_URL} is not running "
                             f"(start it with the build's store-down stack): {e}")


def _close_browser_session(context, scenario):
    """Closes the scenario's browser context (no session survives a scenario). On a failure the page's URL,
    accessibility tree and a screenshot go to reports/ui-artifacts/ for the failure analysis."""
    s = getattr(context, "ui", None)
    if s is None:
        return
    try:
        if scenario.status.name in ("failed", "error"):
            import re
            out = os.path.join(os.path.dirname(__file__), "..", "reports", "ui-artifacts")
            os.makedirs(out, exist_ok=True)
            slug = re.sub(r"\W+", "-", f"{scenario.filename}-{scenario.line}-{scenario.name}")[:120]
            with open(os.path.join(out, slug + ".txt"), "w") as f:
                f.write(s.page.url + "\n\n" + s.page.locator("body").aria_snapshot())
            s.page.screenshot(path=os.path.join(out, slug + ".png"), full_page=True)
    except Exception as e:
        print(f"ui artifacts failed: {e}")
    s.close()
    context.ui = None


def after_all(context):
    from lib import ui
    ui.shutdown()


def after_scenario(context, scenario):
    _close_browser_session(context, scenario)
    for kind, value in reversed(context.cleanup):
        try:
            if kind == "mapping":
                stubs.remove(value)
            elif kind == "label":
                status_id, label = value
                call("manager1", "PATCH", f"/v1/onboardingStatus/{status_id}", params={"label": label})
            elif kind == "mime":
                call("manager1", "DELETE", f"/v1/mimeTypes/{value}")
        except Exception as e:  # cleanup must not hide the scenario result
            print(f"cleanup {kind} {value} failed: {e}")
