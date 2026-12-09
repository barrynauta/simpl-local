"""behave hooks: one run id per scenario, saved values, clean-up of everything created."""
import os
import sys
import uuid

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

from obtest import config, domain  # noqa: E402


def before_all(context):
    context.config.setup_logging()
    _remove_leftovers()


def after_all(context):
    from obtest import ui
    ui.shutdown()


class _Ctx:
    """A minimal scenario context for work outside a scenario."""
    def __init__(self):
        self.rid = "leftover"
        self.vars = {"RID": self.rid}
        self.users, self.owner = {}, {}
        self.api_base = config.API_URL
        self.cleanup_requests, self.cleanup_templates, self.cleanup_mime_types = [], [], []
        self.cleanup_mappings, self.cleanup_users = [], []
        self.response = self.json = None


def _remove_leftovers():
    """Requests left by an earlier, interrupted run would bring a shared test user towards the
    10-request limit of D15 (review SR-44). They are removed before the run; a stack that does
    not answer is reported by the scenarios themselves."""
    if config.env("SKIP_LEFTOVER_CLEANUP"):
        return
    from obtest.http import call
    ctx = _Ctx()
    for user in ("applicant1", "applicant2", "eidas1"):
        try:
            resp = call(ctx, "GET", "/v1/onboardingRequests", user, params={"size": 100}, record=False)
            if resp.status_code != 200:
                continue
            for r in resp.json().get("content", []):
                if (r.get("organization") or "").startswith(("Org ", "Load ")):
                    domain.delete_request(ctx, r["id"])
        except Exception as exc:  # noqa: BLE001
            print(f"leftover clean-up for {user} skipped: {exc}")


def before_scenario(context, scenario):
    tags = set(scenario.effective_tags)
    if "wip" in tags:
        scenario.skip("@wip: cannot run against the API")
        return
    if "manual" in tags:
        scenario.skip("@manual: cannot be automated (reason in COVERAGE.md)")
        return
    if "ui" in tags and not context.config.userdata.get("ui"):
        scenario.skip("@ui: runs with ./run.sh ui")
        return
    context.rid = uuid.uuid4().hex[:8]
    context.vars = {"RID": context.rid}
    context.users = {}
    context.owner = {}
    context.response = None
    context.json = None
    context.current_template = None
    context.cleanup_requests = []
    context.cleanup_templates = []
    context.cleanup_mime_types = []
    context.cleanup_mappings = []
    context.cleanup_users = []
    context.stub_since = None
    context.dependency_failed = False
    context.mail = None
    if "store-down" in tags:
        context.api_base = config.STORE_DOWN_API_URL
    elif "eidas-off" in tags:
        context.api_base = config.EIDAS_OFF_API_URL
    else:
        context.api_base = config.API_URL
    # D68: the eIDAS-off UI pairs with the eIDAS-off backend
    context.ui_base = config.EIDAS_OFF_UI_URL if "eidas-off" in tags else config.UI_URL
    context.ui = None


def after_scenario(context, scenario):
    if getattr(context, "ui", None):
        from obtest import ui
        for rid in context.ui.created_ids:
            if rid not in context.cleanup_requests:
                context.cleanup_requests.append(rid)
        context.ui.close()
        context.ui = None
    if not hasattr(context, "cleanup_requests"):
        return
    base = context.api_base
    context.api_base = config.API_URL
    if "store-down" not in set(scenario.effective_tags):
        domain.cleanup(context)
        if getattr(context, "dependency_failed", False):
            # D23: the breaker opens after 50 percent failures over 20 calls and goes half-open
            # after 30 s; wait so later scenarios never meet an open breaker (review SR-23)
            import time
            time.sleep(float(config.env("BREAKER_RECOVERY_SECONDS", "31")))
    else:
        from obtest import stubs
        for mid in context.cleanup_mappings:
            stubs.remove_mapping(mid)
    context.api_base = base
