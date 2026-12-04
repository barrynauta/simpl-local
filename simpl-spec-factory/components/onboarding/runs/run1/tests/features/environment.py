import os
import re
import sys
import traceback
import uuid

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

from support import config, domain, stubs  # noqa: E402
from support.http import Api  # noqa: E402


def before_all(context):
    context.config.setup_logging()
    if os.environ.get("SKIP_PURGE") != "1" and not context.config.dry_run:
        domain.purge_leftovers()


def _track(context):
    def on_response(method, path, user, resp):
        # Every request the suite creates is removed after the scenario.
        if method == "POST" and path.rstrip("/").endswith("/tier1/v2/onboardingRequests") and resp.status_code == 201:
            try:
                context.created_requests.append((resp.json()["id"], user))
            except Exception:
                pass
    return on_response


def before_scenario(context, scenario):
    context.rid = uuid.uuid4().hex[:8]
    context.aliases = {}           # alias -> onboarding request id
    context.orgs = {}              # alias -> organisation name
    context.owners = {}            # alias -> user who created it
    context.created_requests = []  # (id, user)
    context.cleanup_first = []     # stub mappings, run before request cleanup
    context.cleanup_last = []      # templates, mime types, users
    context.vars = {}
    context.response = None
    context.api = Api(on_response=_track(context))
    if "store-down" in scenario.effective_tags:
        context.api = Api(base_url=config.STORE_DOWN_API_URL)


def _run(fns):
    while fns:
        fn = fns.pop()
        try:
            fn()
        except Exception:
            traceback.print_exc()


def _close_ui(context, scenario):
    ui = getattr(context, "ui", None)
    if ui is None:
        return
    try:
        if scenario.status == "failed":
            shots = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "reports", "ui-shots")
            os.makedirs(shots, exist_ok=True)
            name = re.sub(r"[^A-Za-z0-9_.-]+", "_", scenario.name)[:80]
            ui.page.screenshot(path=os.path.join(shots, name + ".png"), full_page=True)
    except Exception:
        pass
    ui.close()
    context.ui = None


def after_scenario(context, scenario):
    if context.config.dry_run:
        return
    _close_ui(context, scenario)
    _run(context.cleanup_first)
    for request_id, owner in reversed(context.created_requests):
        try:
            domain.remove_request(request_id, owner)
        except Exception:
            traceback.print_exc()
    _run(context.cleanup_last)


def after_all(context):
    if "support.ui" in sys.modules:
        sys.modules["support.ui"].Browser.stop()
