"""behave hooks: a unique run id per scenario, cleanup of the data a scenario made,
and removal of the stub mappings it added."""
import os
import sys
import uuid

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

from lib import browser, config, domain, stubs  # noqa: E402
from lib.client import SkipScenario  # noqa: E402


def _dry_run(context):
    return getattr(context.config, "dry_run", False)


def before_all(context):
    context.dry = _dry_run(context)
    if context.dry or os.environ.get("SKIP_PRECLEAN"):
        return
    # Leftovers of earlier runs of this suite, deleted through the public API
    # (owner or NOTARY delete, D13), so the limit of 10 requests per applicant
    # (D15) does not carry over between runs. The store itself is never reset.
    for user in config.APPLICANT_LIKE:
        try:
            for req in domain.own_requests(user):
                domain.delete_request_any(req["id"], user)
        except Exception as exc:  # noqa: BLE001
            print("preclean: %s skipped (%s)" % (user, exc))
    try:
        domain.delete_template_if_present(config.TYPE_LIFECYCLE)
    except Exception as exc:  # noqa: BLE001
        print("preclean: lifecycle template skipped (%s)" % exc)


def before_scenario(context, scenario):
    context.rid = "r" + uuid.uuid4().hex[:10]
    context.resp = None
    context.reqs = {}          # alias -> {"id", "owner", "org"}
    context.req_alias = None   # alias of the current request
    context.created = []       # (request id, owner) to delete afterwards
    context.mappings = []      # WireMock mapping ids to remove afterwards
    context.cleanups = []      # other callables
    context.base = None        # API base override (eIDAS-off backend, store-down backend)
    context.vars = {}
    context.templates = {}
    context.ui = None          # browser page of a @ui scenario (new context, no stored session)
    if "store_down" in scenario.effective_tags:
        context.base = config.STORE_DOWN_API_URL


def after_scenario(context, scenario):
    if getattr(context, "ui", None):
        browser.close_page(context)
    if getattr(context, "dry", False):
        return
    for mapping_id in reversed(context.mappings):
        try:
            stubs.remove_mapping(mapping_id)
        except Exception:  # noqa: BLE001
            pass
    if "store_down" not in scenario.effective_tags:
        for request_id, owner in reversed(context.created):
            try:
                domain.delete_request_any(request_id, owner)
            except Exception:  # noqa: BLE001
                pass
    for fn in reversed(context.cleanups):
        try:
            fn()
        except Exception:  # noqa: BLE001
            pass


def before_step(context, step):
    context.current_step = step


def after_step(context, step):
    if step.status == "failed" and getattr(context, "resp", None) is not None:
        print("last response: %r" % context.resp)
    if step.status == "failed" and getattr(context, "ui", None):
        shot = browser.screenshot(context, context.scenario.name)
        if shot:
            print("screenshot: %s (address %s)" % (shot, context.ui["page"].url))


def after_all(context):
    try:
        browser.shutdown()
    except Exception:  # noqa: BLE001
        pass


__all__ = ["SkipScenario"]
