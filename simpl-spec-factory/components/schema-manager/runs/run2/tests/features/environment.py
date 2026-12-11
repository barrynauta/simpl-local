import os
import sys

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

from support import api, config, receiver  # noqa: E402


def before_all(context):
    context.dry = bool(getattr(context.config, "dry_run", False))
    if context.dry:
        return
    try:
        receiver.start()
    except OSError as exc:  # port taken: delivery scenarios will fail with a clear message
        print(f"WARNING: webhook receiver could not bind port {config.WEBHOOK_RECEIVER_PORT}: {exc}")
    _purge_stale_subscriptions()


def _purge_stale_subscriptions():
    """Subscriptions of earlier runs that point at this receiver slow every write down
    (delivery is synchronous, D24). Remove them before the run."""
    try:
        resp = api.call("GET", "/webhooks", auth="ga-admin")
        if resp.status_code != 200:
            return
        for sub in resp.json() or []:
            if str(sub.get("targetUrl", "")).startswith(config.WEBHOOK_RECEIVER_URL_FROM_STACK + "/hook/"):
                api.call("DELETE", f"/webhooks/{sub['webhookId']}", auth="ga-admin")
    except Exception as exc:  # the suite still runs; scenarios report real failures
        print(f"WARNING: could not purge stale webhook subscriptions: {exc}")


def before_scenario(context, scenario):
    context.cleanups = []
    context.schemas = {}
    context.subs = {}
    context.receivers = {}
    context.auth = "ga-admin"
    context.base = None
    context.resp = None
    context.parallel = []
    context.page = None
    tags = set(scenario.effective_tags)
    if "ui" in tags and not getattr(context, "dry", False) and "manual" not in tags:
        from support import browser
        browser.open_scenario(context)
    if "internal-vocabulary" in tags and not config.INTERNAL_VOCABULARY_BASE_SET:
        scenario.skip("INTERNAL_VOCABULARY_BASE is not set: which namespace counts as internal is the "
                      "SDK's choice (D23); take it from the build's INTERFACES.md (D42)")
    if "provider-addresses" in tags and not (config.PROVIDER_EMAILS and config.NON_PROVIDER_EMAILS):
        scenario.skip("PROVIDER_EMAILS and NON_PROVIDER_EMAILS are not set: the Provider and non-Provider "
                      "addresses come from the participant stub data (D41)")


def after_scenario(context, scenario):
    if getattr(context, "ui_ctx", None) is not None:
        from support import browser
        browser.close_scenario(context, scenario)
    for fn in reversed(getattr(context, "cleanups", [])):
        try:
            fn()
        except Exception as exc:
            print(f"WARNING: cleanup failed: {exc}")


def after_all(context):
    if not getattr(context, "dry", False):
        receiver.stop()
        from support import browser
        browser.stop()
