"""UI steps: accessibility (axe, WCAG 2.1 AA), the free-text regression scenarios and small set-up variants."""
import json
import os
import re

from behave import step

from ui_common import R, button, domain, expect, goto, login, main, open_request, open_tab, open_tab_if_any, pg, ui
from onb import stubs

WCAG_TAGS = ["wcag2a", "wcag2aa", "wcag21a", "wcag21aa"]
REPORT_DIR = os.path.join(os.path.dirname(__file__), "..", "..", "reports", "a11y")


def axe_violations(context, label):
    from axe_playwright_python.sync_playwright import Axe
    page = pg(context)
    ui.settle(page, 500)
    result = Axe().run(page, options={"runOnly": {"type": "tag", "values": WCAG_TAGS}})
    violations = result.response.get("violations") or []
    os.makedirs(REPORT_DIR, exist_ok=True)
    safe = re.sub(r"[^A-Za-z0-9]+", "-", label).strip("-")[:80] or "page"
    with open(os.path.join(REPORT_DIR, f"{safe}.json"), "w") as fh:
        json.dump({"url": page.url, "violations": violations}, fh, indent=2)
    return violations


def summary(violations):
    lines = []
    for v in violations:
        nodes = v.get("nodes") or []
        lines.append(f"- {v.get('id')} ({v.get('impact')}): {v.get('help')} [{len(nodes)} element(s)], "
                     f"e.g. {(nodes[0].get('target') if nodes else '')}")
    return "\n".join(lines)


@step('the page has no WCAG 2.1 AA violations')
@step('an axe check for WCAG 2.1 AA reports no violations')
def no_violations(context):
    label = getattr(context, "scenario", None)
    label = label.name if label is not None else "page"
    violations = axe_violations(context, label)
    if violations:
        msg = f"{len(violations)} WCAG 2.1 AA rule(s) violated on {pg(context).url}:\n{summary(violations)}"
        print(msg)
        raise AssertionError(msg)


A11Y_PAGES = {
    "NOTARY request detail": "admin_detail",
    "onboarding procedure template": "templates",
    "validation rules": "rules",
}


@step('{user:U} opens the page "{page_name:Q}" of the UI')
def open_named_ui_page(context, user, page_name):
    user, page_name = R(context, user), R(context, page_name)
    kind = A11Y_PAGES[page_name]
    if kind == "admin_detail":
        domain.fresh_template(context, "CONSUMER")
        domain.drive_to(context, "applicant1", "R", "IN_REVIEW")
    else:
        domain.ensure_template(context, "CONSUMER")
    ui.new_session(context)
    login(context, user)
    if kind == "admin_detail":
        open_request(context, "R", admin=True)
    else:
        goto(context, ui.url(context, "templates"))
        open_tab(context, "Consumer")
        if kind == "rules":
            open_tab(context, "Rules")


@step('the visitor opens the onboarding request creation page as "{user:Q}"')
def visitor_create_page(context, user):
    login(context, user)
    from ui_common import click_create
    goto(context, ui.url(context, "applicant_list"))
    click_create(context)


# ---------------------------------------------------------------- free-text regression scenarios (REG-008, REG-010)
# The incoming regression files keep the criterion text in docstrings. Each known text maps to the actions
# below; an unknown text fails, so a changed regression file cannot pass by accident.


@step('the UI situation is')
def ui_situation(context):
    text = norm_text(context.text)
    user = context.ui_user
    if "IN REVIEW" in text and "SUCCESS or FAULT" in text:
        # D8: ERROR means FAULT, and a FAULT is what the retry button is for: read as SUCCESS (coverage/ui.md)
        domain.fresh_template(context, "CONSUMER")
        stubs.set_validator(context, "ok", outcome="SUCCESS")
        domain.create_rule(context, "CC", {"type": "content", "document": "Statutes", "uri": "ok", "required": False})
        _in_review(context)
    elif "IN REVIEW" in text and "no rules defined" in text:
        domain.fresh_template(context, "CONSUMER")
        _in_review(context)
    elif "authenticated successfully" in text:
        assert user, "nobody is signed in"
    else:
        raise NotImplementedError(f"unknown UI situation: {text}")


def _in_review(context):
    domain.create_request(context, "applicant1", "R1")
    domain.upload_all_mandatory(context, "applicant1", "R1")
    domain.ok(domain.submit(context, "applicant1", "R1"), 200)
    st = domain.wait_status(context, "R1", None, leave="EVALUATING")
    assert st == "IN_REVIEW", f"R1 reached {st}"


@step('the UI user does')
def ui_user_does(context):
    text = norm_text(context.text)
    if "Documents tab of an onboarding request" in text:
        open_request(context, "R1", admin=True)
        open_tab_if_any(context, "Documents")
    elif "administration dashboard" in text:
        goto(context, ui.url(context, "admin_list"))
    else:
        raise NotImplementedError(f"unknown UI action: {text}")


@step('the UI shows')
def ui_shows(context):
    text = norm_text(context.text)
    m = re.search(r'NOT see the "([^"]+)" button', text)
    if m:
        page = pg(context)
        ui.settle(page, 800)
        expect(button(page, m.group(1))).to_have_count(0)
        return
    if "access denied" in text.lower():
        expect(main(context)).to_contain_text(re.compile(r"access denied", re.I))
        expect(pg(context).get_by_role("table")).to_have_count(0)
        return
    raise NotImplementedError(f"unknown UI expectation: {text}")


def norm_text(text):
    return re.sub(r"\s+", " ", text or "").strip()


# ---------------------------------------------------------------- set-up variants


@step('the validation service answers "{outcome:Q}" after {ms:d} ms for "{key:Q}"')
def validator_after(context, outcome, ms, key):
    stubs.set_validator(context, R(context, key), outcome=R(context, outcome), delay_ms=ms)
