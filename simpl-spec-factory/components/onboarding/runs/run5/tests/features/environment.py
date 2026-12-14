"""behave hooks: run id per scenario, the suite's own neighbour stubs, clean-ups."""
import os
import sys
import uuid

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "lib")))

from onb import stubs  # noqa: E402


def before_all(context):
    problems = stubs.validate_canned()
    if problems:
        raise RuntimeError("canned stub answers break their contracts:\n" + "\n".join(problems))
    context.stubs_ready = False
    if stubs.available():
        stubs.install_base()
        context.stubs_ready = True


def before_scenario(context, scenario):
    context.rid = "r" + uuid.uuid4().hex[:10]
    context.saved = {}
    context.templates = {}
    context.owners = {}
    context.validator_mappings = {}
    context.current_template = None
    context.current_ptype = None
    context.last_request_id = None
    context.last_request_name = None
    context.response = None
    context.log_line = None
    context.journal_mark = None
    if _is_ui(scenario):
        _ui_before(context, scenario)


# ---------------------------------------------------------------- UI scenarios (step 60)

def _is_ui(scenario):
    return "ui" in scenario.effective_tags


def _ui_before(context, scenario):
    from onb import ui
    context.ui_base = ui.UI_URL
    context.page = None
    context.bctx = None
    context.ui_user = None
    context.ui_calls = []
    context.ui_downloads = []
    if context.stubs_ready:
        # the CSR state of the Identity Provider stub starts from 'no CSR' in every scenario (D78)
        try:
            stubs._admin("POST", "/scenarios/reset")
        except Exception:
            pass


def after_step(context, step):
    if step.status != "failed" or getattr(context, "page", None) is None:
        return
    import re as _re
    out = os.path.join(os.path.dirname(__file__), "..", "reports", "ui-failures")
    os.makedirs(out, exist_ok=True)
    name = _re.sub(r"[^A-Za-z0-9]+", "-", f"{context.scenario.filename}-{context.scenario.line}").strip("-")
    try:
        context.page.screenshot(path=os.path.join(out, name + ".png"), full_page=True)
        with open(os.path.join(out, name + ".txt"), "w") as fh:
            fh.write(f"url: {context.page.url}\nstep: {step.keyword} {step.name}\n\n")
            fh.write(context.page.locator("body").aria_snapshot())
    except Exception as exc:  # the page may be gone
        print(f"no failure snapshot: {exc}")


def after_scenario(context, scenario):
    if _is_ui(scenario):
        from onb import ui
        ui.close_session(context)


def after_all(context):
    from onb import ui
    ui.shutdown()
