"""Browser life cycle for the @ui scenarios: one Chromium process per run, one new
browser context (no stored cookies, storage or session) per scenario."""
import os
import re

from . import config

TIMEOUT_MS = int(float(os.environ.get("UI_TIMEOUT", "10")) * 1000)
HEADLESS = os.environ.get("UI_HEADED", "") == ""
REPORTS = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "reports")

_STATE = {"pw": None, "browser": None}


# ---------------------------------------------------------------- browser life cycle

def _browser():
    if _STATE["browser"] is None:
        from playwright.sync_api import sync_playwright
        _STATE["pw"] = sync_playwright().start()
        _STATE["browser"] = _STATE["pw"].chromium.launch(headless=HEADLESS)
    return _STATE["browser"]


def shutdown():
    """Called from after_all."""
    if _STATE["browser"] is not None:
        try:
            _STATE["browser"].close()
        finally:
            _STATE["pw"].stop()
            _STATE["browser"] = None


def new_page(context, base=None):
    """A new, empty browser context (no stored session) for this scenario."""
    close_page(context)
    ctx = _browser().new_context(accept_downloads=True, storage_state=None)
    ctx.set_default_timeout(TIMEOUT_MS)
    page = ctx.new_page()
    context.ui = {"ctx": ctx, "page": page, "base": (base or config.UI_URL).rstrip("/"),
                  "dialogs": [], "native_dialog": "accept", "requests": [], "user": None}

    def on_dialog(dialog):
        context.ui["dialogs"].append(dialog.message)
        if context.ui["native_dialog"] == "accept":
            dialog.accept()
        else:
            dialog.dismiss()

    page.on("dialog", on_dialog)
    page.on("request", lambda req: context.ui["requests"].append((req.method, req.url)))
    return page


def close_page(context):
    ui = getattr(context, "ui", None)
    if ui and ui.get("ctx"):
        try:
            ui["ctx"].close()
        except Exception:  # noqa: BLE001
            pass
    context.ui = None


def page_of(context):
    ui = getattr(context, "ui", None)
    if not ui:
        raise AssertionError("no browser page is open in this scenario")
    return ui["page"]


def screenshot(context, name):
    ui = getattr(context, "ui", None)
    if not ui:
        return None
    os.makedirs(os.path.join(REPORTS, "ui-shots"), exist_ok=True)
    path = os.path.join(REPORTS, "ui-shots", re.sub(r"[^A-Za-z0-9_.-]+", "_", name)[:120] + ".png")
    try:
        ui["page"].screenshot(path=path, full_page=True)
        return path
    except Exception:  # noqa: BLE001
        return None


