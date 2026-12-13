import os
import sys

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

from smtest import config  # noqa: E402
from smtest.client import Api  # noqa: E402
from smtest.receiver import Receiver  # noqa: E402
from smtest.world import World, ui_name  # noqa: E402
from smtest import ui  # noqa: E402


def before_all(context):
    context.config.setup_logging()
    context.receiver = None
    dry = getattr(context.config, "dry_run", False)
    if dry:
        return
    try:
        context.receiver = Receiver(config.WEBHOOK_RECEIVER_PORT).start()
    except OSError as exc:  # port taken: event scenarios will fail with a clear message
        print(f"webhook receiver could not start on {config.WEBHOOK_RECEIVER_PORT}: {exc}")
    # Hygiene: subscriptions an earlier, interrupted run left pointing at this receiver
    # would slow every write (synchronous delivery, D24). Remove them.
    try:
        api = Api(config.API_URL)
        r = api.call("GET", "/webhooks", auth="ga-admin")
        if r.status_code == 200:
            for w in r.json():
                if str(w.get("targetUrl", "")).startswith(config.WEBHOOK_RECEIVER_URL_FROM_STACK + "/hook/"):
                    api.call("DELETE", f"/webhooks/{w['webhookId']}", auth="ga-admin")
    except Exception as exc:  # the stack may be down; scenarios will report it
        print(f"webhook hygiene skipped: {exc}")
    if config.FIXTURE_PRECHECK:
        fixture_precheck(context)


def fixture_precheck(context):
    """D19 needs the namespaces upstream expects; the fixture guesses them (assumption A1).
    When the build rejects the base fixture, about 150 scenarios would fail on setup with
    the same cause. Stop the run instead, with one clear message (SR-05)."""
    from smtest.world import fresh_name, render_fixture
    api = Api(config.API_URL)
    name = fresh_name("Precheck")
    try:
        r = api.call("POST", "/schemas", auth="ga-admin", timeout=config.SLOW_HTTP_TIMEOUT,
                     headers={"Accept": "application/json"},
                     data={"name": name, "title": f"Title of {name}", "description": f"Description of {name}",
                           "schemaType": "RESOURCE", "resourceType": "Data"},
                     files={"schemaFile": (f"{name}.ttl", render_fixture("resource-valid.ttl", "Data").encode(), "text/turtle")})
    except Exception as exc:
        print(f"fixture precheck skipped, the stack did not answer: {exc}")
        return
    if r.status_code == 201:
        api.revoke(name, "RESOURCE")
        return
    if r.status_code == 400:
        print("=" * 78)
        print("RUN STOPPED: fixture namespaces do not match the build.")
        print("The build rejects fixtures/resource-valid.ttl (D19 default properties or D23).")
        print("Put corrected fixtures in a folder and set FIXTURES_DIR (COVERAGE.md, A1).")
        print(f"Answer: {r.status_code} {r.text[:1500]}")
        print("=" * 78)
        context._runner.aborted = True
    else:
        print(f"fixture precheck inconclusive ({r.status_code}); scenarios will report the cause")


def before_scenario(context, scenario):
    if "needs_internal_vocabulary" in scenario.effective_tags and not config.INTERNAL_VOCABULARY_BASE_SET \
            and not getattr(context.config, "dry_run", False):
        scenario.skip("environment not configured: set INTERNAL_VOCABULARY_BASE to the namespace base the "
                      "build's semantic validation treats as internal (D23, D42; COVERAGE.md Q3)")
        return
    is_ui = "ui" in scenario.effective_tags
    context.world = World(namer=ui_name if is_ui else None)
    context.auth = "ga-admin"
    base = config.STORE_DOWN_API_URL if "store_down" in scenario.effective_tags else config.API_URL
    context.api = Api(base)
    context.admin_api = Api(config.API_URL)
    context.ui = None
    if is_ui:
        # A new browser context per scenario: no stored cookies, storage or sessions.
        context.ui = ui.UiSession.start(context)


def after_scenario(context, scenario):
    if getattr(context, "ui", None) is not None:
        try:
            context.ui.close(scenario)
        except Exception as exc:
            print(f"closing the browser context failed: {exc}")
        context.ui = None
    world = getattr(context, "world", None)
    if world is None or getattr(context.config, "dry_run", False):
        return
    for wid in list(world.cleanup_webhooks):
        try:
            context.admin_api.call("DELETE", f"/webhooks/{wid}", auth="ga-admin")
        except Exception:
            pass
    for name, schema_type in world.cleanup_revoke:
        try:
            context.admin_api.revoke(name, schema_type)
        except Exception:
            pass
    if context.receiver:
        for path in world.endpoints.values():
            ep = context.receiver.endpoint(path)
            ep.status, ep.fail_first, ep.delay = 200, 0, 0.0


def after_all(context):
    ui.shutdown(context)
    if getattr(context, "receiver", None):
        context.receiver.stop()
