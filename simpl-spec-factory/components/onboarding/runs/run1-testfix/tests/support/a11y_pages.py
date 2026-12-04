"""How the accessibility scenarios reach each main page: by the visible texts of the
criteria and decisions, like the other UI checks (support/ui.py)."""
from . import domain
from .ui_checks import open_documents, req, std, to_create_form  # noqa: F401


def open_page(context, ui, page):
    if page == "Keycloak login":
        ui.open("/")
        return
    if page in ("applicant request list", "NOTARY request list"):
        std(context)
        req(context)
        ui.to_request_list()
        return
    if page == "request creation form":
        std(context)
        to_create_form(ui)
        return
    if page == "applicant request detail":
        std(context)
        ui.open_request(req(context))
        return
    if page == "NOTARY request detail":
        std(context)
        ui.open_request(req(context, status="IN_REVIEW"))
        return
    if page == "onboarding procedure templates":
        std(context)
        ui.to_templates()
        return
    if page == "onboarding procedure template":
        std(context)
        ui.open_template("Consumer")
        return
    if page == "validation rules":
        std(context)
        ui.open_rules("Consumer")
        return
    if page == "MIME types":
        ui.home()
        ui.need(ui.link("mime types"), "the MIME types link (D27)").click()
        ui.settle()
        return
    if page == "access denied":
        ui.ensure()
        ui.open("/onboarding/administration")
        return
    raise AssertionError(f"unknown page {page!r}")


__all__ = ["open_page", "domain"]
