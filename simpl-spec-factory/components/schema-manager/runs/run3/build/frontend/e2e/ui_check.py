"""Browser checks of the Schema Manager UI on error paths (Playwright for Python, headless Chromium).

Runs against the running stack (bash stack.sh up). Real API answers are used for the form errors (400, 409);
list, revoke and download answers are stubbed with page.route where a fixed answer is needed (D26 allows a
stubbed 403 for the UI). Usage: frontend/e2e/.venv/bin/python frontend/e2e/ui_check.py
"""

import json
import os
import pathlib
import re
import sys
import tempfile
import time

from playwright.sync_api import Page, expect, sync_playwright

UI = os.environ.get("UI_URL", "http://localhost:4533")
HERE = pathlib.Path(__file__).resolve().parent
TEMPLATE = HERE.parent.parent / "fixtures" / "resource-schema.ttl.template"
RESULTS: list[tuple[str, bool, str]] = []


def check(name, fn):
    try:
        fn()
        RESULTS.append((name, True, ""))
        print(f"PASS {name}", flush=True)
    except Exception as error:  # noqa: BLE001 - every failure is reported
        RESULTS.append((name, False, str(error).splitlines()[0][:300]))
        print(f"FAIL {name}: {str(error).splitlines()[0][:300]}", flush=True)


def login(page: Page, user: str):
    page.goto(UI + "/")
    page.wait_for_url(re.compile(r"localhost:8293/realms/simpl/"), timeout=20000)
    page.fill("#username", user)
    page.fill("#password", "Password1!")
    page.click("#kc-login")
    page.wait_for_url(re.compile(r"localhost:4533/"), timeout=20000)
    expect(page.get_by_role("heading", name="Schemas")).to_be_visible(timeout=20000)


def page_of(items):
    return json.dumps({"page": 1, "totalPages": 1, "total": len(items), "pageSize": 20, "next": None, "metadata": items})


def item(name, status="PUBLISHED"):
    return {"name": name, "title": f"{name} title", "description": "d", "resourceType": "Data",
            "schemaType": "RESOURCE", "version": "1", "changelog": "c", "status": status}


def problem(kind, status, title, detail):
    return json.dumps({"type": f"urn:problem-type:simpl:{kind}", "title": title, "status": status, "detail": detail,
                       "instance": "urn:uuid:00000000-0000-0000-0000-000000000000"})


def fill_create(page: Page, name: str, file_path: str, resource_type="Data"):
    page.goto(UI + "/schemas/new")
    page.get_by_test_id("field-name").fill(name)
    page.get_by_test_id("field-title").fill("UI check title")
    page.get_by_test_id("field-description").fill("UI check description")
    page.get_by_test_id("field-resource-type").select_option(resource_type)
    page.get_by_test_id("field-file").set_input_files(file_path)
    page.get_by_test_id("submit").click()


def main() -> int:
    tmp = pathlib.Path(tempfile.mkdtemp())
    broken = tmp / "broken.ttl"
    broken.write_text("@prefix ex: <http://example.org/> .\nex:a ex:b")
    valid = tmp / "valid.ttl"
    valid.write_text(TEMPLATE.read_text().replace("@TYPE@", "Data").replace("@NOTE@", "ui"))
    name = f"UiBrowser{int(time.time())}"

    with sync_playwright() as p:
        browser = p.chromium.launch()
        admin = browser.new_context(accept_downloads=True)
        page = admin.new_page()

        check("ga-admin logs in through Keycloak and sees the list", lambda: login(page, "ga-admin"))

        def syntax_error():
            fill_create(page, name, str(broken))
            expect(page.get_by_test_id("problem-title")).to_have_text("Bad Request")
            expect(page.get_by_test_id("problem-line").first).to_contain_text("Syntax Error: ")
            expect(page).to_have_url(re.compile(r"/schemas/new$"))

        check("invalid Turtle: the form stays and shows the syntax error at the top (D22, D32)", syntax_error)

        def created_then_duplicate():
            fill_create(page, name, str(valid))
            expect(page.get_by_text(f'Schema "{name}" created')).to_be_visible(timeout=20000)
            print("   after create:", page.url, flush=True)
            fill_create(page, name, str(valid))
            expect(page.get_by_test_id("problem-title")).to_have_text("A schema with that name already exists.")

        check("duplicate name shows 'A schema with that name already exists.' (D32)", created_then_duplicate)

        def search_disables_resource_type():
            page.goto(UI + "/schemas/new")
            page.get_by_test_id("field-resource-type").select_option("Data")
            page.get_by_test_id("field-schema-type").select_option("SEARCH")
            expect(page.get_by_test_id("field-resource-type")).to_be_disabled()
            expect(page.get_by_test_id("field-resource-type")).to_have_value("")

        check("SEARCH clears and disables the resource type (D34)", search_disables_resource_type)

        def search_conflict():
            page.route("**/v1/schemas", lambda route: route.fulfill(
                status=409, content_type="application/problem+json",
                body=problem("conflict", 409, "Conflict", "There exists already another published search schema."))
                if route.request.method == "POST" else route.continue_())
            page.goto(UI + "/schemas/new")
            page.get_by_test_id("field-name").fill("UiSearchConflict")
            page.get_by_test_id("field-title").fill("t")
            page.get_by_test_id("field-description").fill("d")
            page.get_by_test_id("field-schema-type").select_option("SEARCH")
            page.get_by_test_id("field-file").set_input_files(str(valid))
            page.get_by_test_id("submit").click()
            expect(page.get_by_test_id("problem-title")).to_have_text(
                "There exists already a published federated search schema definition")
            page.unroute("**/v1/schemas")

        check("SEARCH conflict shows the decided text (D32)", search_conflict)

        def list_load_error():
            page.route("**/v1/schemas?*", lambda route: route.fulfill(
                status=503, content_type="application/problem+json",
                body=problem("serviceUnavailable", 503, "Service Unavailable", "store down")))
            page.goto(UI + "/")
            expect(page.get_by_test_id("list-error")).to_have_text("Could not load schemas. Please try again later.")
            expect(page.get_by_test_id("schema-table")).to_have_count(0)
            page.unroute("**/v1/schemas?*")

        check("failed list load shows the decided text and no table (D32)", list_load_error)

        def revoke_flow():
            page.route("**/v1/schemas?*", lambda route: route.fulfill(
                status=200, content_type="application/json", body=page_of([item("UiStubbed")])))
            page.route("**/v1/schemas/UiStubbed?schemaType=RESOURCE", lambda route: route.fulfill(
                status=200, content_type="application/json", body=json.dumps({"status": "REVOKED"}))
                if route.request.method == "PATCH" else route.continue_())
            page.goto(UI + "/")
            expect(page.get_by_text("Publish", exact=True)).to_have_count(0)
            page.get_by_test_id("revoke-UiStubbed").click()
            expect(page.get_by_test_id("revoke-question")).to_have_text('Do you want to revoke "UiStubbed"?')
            page.get_by_test_id("revoke-cancel").click()
            expect(page.get_by_test_id("revoke-question")).to_have_count(0)
            page.get_by_test_id("revoke-UiStubbed").click()
            page.get_by_test_id("revoke-confirm").click()
            expect(page.get_by_text("Schema status changed")).to_be_visible()

        check("revoke popup, Cancel, Confirm and 'Schema status changed' (D33)", revoke_flow)

        def revoke_forbidden():
            page.unroute("**/v1/schemas/UiStubbed?schemaType=RESOURCE")
            page.route("**/v1/schemas/UiStubbed?schemaType=RESOURCE", lambda route: route.fulfill(
                status=403, content_type="application/problem+json",
                body=problem("forbidden", 403, "Forbidden", "Access to the requested resource is forbidden.")))
            page.goto(UI + "/")
            page.get_by_test_id("revoke-UiStubbed").click()
            page.get_by_test_id("revoke-confirm").click()
            expect(page.get_by_text("You do not have permission to perform this action.")).to_be_visible()

        check("a stubbed 403 on revoke shows a message (D26)", revoke_forbidden)

        def download_names():
            page.route("**/v1/schemas/UiStubbed?schemaType=RESOURCE", lambda route: route.fulfill(
                status=200, content_type="text/turtle", body="@prefix ex: <http://example.org/> ."))
            page.goto(UI + "/")
            with page.expect_download() as info:
                page.get_by_test_id("download-UiStubbed").click()
            assert info.value.suggested_filename == "UiStubbed.ttl", info.value.suggested_filename
            expect(page.get_by_text('Schema "UiStubbed" has been downloaded successfully')).to_be_visible()

        check("download of the latest content is UiStubbed.ttl (D35)", download_names)

        def download_error():
            page.unroute("**/v1/schemas/UiStubbed?schemaType=RESOURCE")
            page.route("**/v1/schemas/UiStubbed?schemaType=RESOURCE", lambda route: route.fulfill(
                status=404, content_type="application/problem+json",
                body=json.dumps({"type": "urn:problem-type:iana:notFound", "title": "Not Found", "status": 404,
                                 "detail": "Schema with name 'UiStubbed' was not found"})))
            page.goto(UI + "/")
            page.get_by_test_id("download-UiStubbed").click()
            expect(page.get_by_text("Download Error")).to_be_visible()
            expect(page.get_by_text("Schema with name 'UiStubbed' was not found")).to_be_visible()
            page.unroute("**/v1/schemas?*")
            page.unroute("**/v1/schemas/UiStubbed?schemaType=RESOURCE")

        check("download error shows 'Download Error' with the detail (D35)", download_error)

        def version_download():
            page.goto(UI + f"/schemas/{name}?schemaType=RESOURCE")
            with page.expect_download() as info:
                page.get_by_test_id("download-version-1").click()
            assert info.value.suggested_filename == f"{name}-1.ttl", info.value.suggested_filename
            expect(page.get_by_text(f'Schema "{name}" version "1" downloaded successfully')).to_be_visible()

        check("version download is {name}-{version}.ttl with the decided text (D35)", version_download)

        def expired_session():
            state = {"done": False}

            def once(route):
                if state["done"]:
                    route.continue_()
                else:
                    state["done"] = True
                    route.fulfill(status=401, content_type="application/problem+json",
                                  body=problem("unauthorized", 401, "Invalid or expired token", "Invalid or expired token"))

            page.route("**/v1/schemas?*", once)
            with page.expect_request(re.compile(r"localhost:8293/realms/simpl/protocol/openid-connect/auth")):
                page.goto(UI + "/")
            page.unroute("**/v1/schemas?*")

        check("a 401 sends the user to login (D26, D32)", expired_session)

        viewer = browser.new_context()
        vpage = viewer.new_page()

        def viewer_read_only():
            login(vpage, "ga-viewer")
            expect(vpage.get_by_test_id("create-schema")).to_be_disabled()
            expect(vpage.get_by_test_id("no-write-role")).to_be_visible()

        check("ga-viewer sees the list with write actions disabled (D26)", viewer_read_only)
        browser.close()

    failed = [r for r in RESULTS if not r[1]]
    print(f"UI browser checks: {len(RESULTS) - len(failed)} passed, {len(failed)} failed")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
