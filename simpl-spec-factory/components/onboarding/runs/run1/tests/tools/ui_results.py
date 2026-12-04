"""Writes UI-RESULTS.md from reports/ui.json (./run.sh ui).

Every failing UI scenario gets a class. After the fixes of step 60 no failure is a
test-writer bug: each one is a difference between the build and the specs or decisions,
grouped by the gap it shows. A failure that matches no group is listed as UNCLASSED so a
new run cannot hide a new kind of failure.

Usage: python3 tools/ui_results.py   (from work/)
"""
import json
import os
import re

HERE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

# (group, source that the build differs from, pattern on 'AC id | message')
GROUPS = [
    ("No public start page and no login or 'Access the onboarding portal' button; visitors go straight to Keycloak",
     "SIMPL-246/AC1, SIMPL-255/AC1, SIMPL-22684/AC1-AC3, SIMPL-23304/AC1, SIMPL-22676/AC1-AC2",
     r"no login button|Access (?:the )?onboarding portal"),
    ("After login or registration the applicant lands on the request list, never on the creation form or a "
     "request's detail page; legacy paths redirect to the list",
     "SIMPL-21608/AC4, SIMPL-22684/AC6-AC7, SIMPL-23302/AC1, SIMPL-23304/AC3-AC4",
     r"SIMPL-(21608_AC4|22684_AC6|22684_AC7|23302_AC1|23304_AC3|23304_AC4) "),
    ("No 'access denied' page for a user without NOTARY and T2IAA_M", "SIMPL-271/AC3, D27", r"access denied"),
    ("No confirmation prompt before approve, reject, request revision, submit or delete",
     "SIMPL-278/AC2-AC4, SIMPL-4697/AC4-AC5, SIMPL-6283/AC2-AC4, SIMPL-6284/AC2, SIMPL-4650/AC5, SIMPL-5698/AC4, "
     "SIMPL-8228/AC6-AC7, SIMPL-31018/AC3-AC5, SIMPL-31019/AC3-AC6", r"no confirmation prompt"),
    ("Buttons hidden instead of shown disabled ('Delete', 'Request Revision')",
     "SIMPL-31018/AC2, SIMPL-31019/AC2, SIMPL-6283/AC5", r"'Delete' button is not|Request Revision' button \(visible"),
    ("Rules page has no rule editor: no 'Edit Rules', 'Add Rules', composite preview, quoted empty-state texts",
     "SIMPL-7923, SIMPL-10511, SIMPL-8500, SIMPL-20250, D8, D24",
     r"Edit Rules|No rules have been created|rules cannot be created without documents|composite rule preview"),
    ("Template page has no Documents editor: no 'Edit Documents', 'Add Documents', labelled document name field, "
     "instructions warning",
     "SIMPL-20516, SIMPL-20517, SIMPL-8887, SIMPL-18234/AC5, D21, D24",
     r"Edit Documents|name field|application instructions info accurately"),
    ("Templates are a table, not tabs per participant type; no 'Define Onboarding Procedure'",
     "SIMPL-4746, SIMPL-4747, SIMPL-9746/AC1, D21", r"tab for the participant type|Define Onboarding Procedure"),
    ("Identity attributes are a comma-separated text field: no Identity Attributes tab, 'Edit Attributes', "
     "'Add Attribute' pop-up or trash icon", "SIMPL-8227, SIMPL-8228/AC2-AC5, D17",
     r"Identity Attributes tab|'Add Attribute'|trash icon for the attribute"),
    ("eIDAS document row has a 'Fetch eIDAS attributes' button instead of 'Retrieve My eIDAS Data' / "
     "'View My eIDAS Data' / 'View eIDAS Data', and no note for non-eIDAS users",
     "SIMPL-20243, SIMPL-21599, D24", r"eIDAS Data|note is missing next to the eIDAS"),
    ("Request list: no sort controls, no Actions column", "SIMPL-275, SIMPL-22676/AC3, D34",
     r"sort|Actions column"),
    ("Request list paging does not reach every request (filter result not paged as D16 page size 10)",
     "SIMPL-274/AC3, D16", r"requests can be reached through the pages"),
    ("Creation form: all four participant types offered whatever the templates; no procedure summary on "
     "selection; no 'No onboarding procedure is defined' message; no tooltip; button enabled before the form "
     "is filled", "SIMPL-24286/AC2, SIMPL-256/AC1, SIMPL-5698/AC1, SIMPL-5698/AC5, SIMPL-31308/AC1-AC2, D14, D33",
     r"participant types listed|shows nothing of its onboarding procedure|No onboarding procedure is defined|"
     r"tooltip|button before the form is filled"),
    ("Additional documents: no hint that a revision is needed before upload, no waiting message for the applicant",
     "SIMPL-13256/AC1-AC2, SIMPL-13257/AC1, D10", r"revision request is needed|only after the review"),
    ("Comments are listed above the comment box, not below it", "SIMPL-4637/AC5, SIMPL-4655/AC3, SIMPL-4690/AC3",
     r"below the comment box"),
    ("Upload: no MIME limit on the file picker, no upload date, server error text instead of "
     "'Error uploading file, try again'", "SIMPL-4650/AC3, AC4, AC6, D11",
     r"file picker|upload date|Error uploading file"),
    ("'Retry Failed Rules' shown although no rule execution is FAULT", "SIMPL-8226/AC2-AC3, D8",
     r"Retry Failed Rules' button is shown"),
    ("WCAG 2.1 AA violations (form fields and selects without accessible names)", "NFR-10",
     r"WCAG 2\.1 AA violation"),
]


def results():
    data = json.load(open(os.path.join(HERE, "reports", "ui.json")))
    out = []
    for feature in data:
        for el in feature.get("elements", []):
            if el.get("type") != "scenario":
                continue
            ac = next((t[3:].replace("_AC", "/AC") for t in el["tags"] if t.startswith("AC_")), None)
            name = ac or el["name"]
            status, msg = "passed", ""
            for step in el.get("steps", []):
                res = step.get("result", {})
                if res.get("status") == "failed":
                    m = res.get("error_message", "")
                    m = m if isinstance(m, str) else "\n".join(m)
                    lines = [ln.strip() for ln in m.splitlines() if ln.strip()]
                    hit = [ln for ln in lines if ln.startswith("Assertion Failed")] or lines[-1:]
                    status, msg = "failed", hit[0].replace("Assertion Failed: ", "")[:200]
                    break
                if res.get("status") in (None, "skipped", "untested"):
                    status = "skipped"
            out.append((name, status, msg, "a11y" in el["tags"]))
    return out


def main():
    res = results()
    failed = [r for r in res if r[1] == "failed"]
    passed = [r for r in res if r[1] == "passed"]
    grouped, unclassed = {g[0]: [] for g in GROUPS}, []
    for name, _, msg, _ in failed:
        key = f"{name.replace('/', '_')} | {msg}"
        for title, _, pattern in GROUPS:
            if re.search(pattern, key, re.I):
                grouped[title].append((name, msg))
                break
        else:
            unclassed.append((name, msg))
    crit = [r for r in res if not r[3]]
    a11y = [r for r in res if r[3]]
    lines = ["# UI results (step 60)", "",
             "Generated by `tools/ui_results.py` from `reports/ui.json` of the last `./run.sh ui`.", "",
             f"Criterion scenarios run: {len(crit)}; passed {sum(1 for r in crit if r[1] == 'passed')}, "
             f"failed {sum(1 for r in crit if r[1] == 'failed')}. "
             f"Accessibility checks: {len(a11y)}; passed {sum(1 for r in a11y if r[1] == 'passed')}, "
             f"failed {sum(1 for r in a11y if r[1] == 'failed')}. @manual scenarios are not run (see COVERAGE.md).", "",
             "Every failure below is class **build differs from spec or decision**; the scenario stays as it is. "
             "Test-writer bugs found during step 60 were fixed in the suite (list at the end).", ""]
    for title, source, _ in GROUPS:
        items = grouped[title]
        if not items:
            continue
        lines += [f"## {title} ({len(items)})", "", f"Source: {source}.", ""]
        lines += [f"- {n}: {m}" for n, m in items] + [""]
    if unclassed:
        lines += [f"## UNCLASSED ({len(unclassed)})", ""] + [f"- {n}: {m}" for n, m in unclassed] + [""]
    lines += ["## Passed", "", ", ".join(sorted(n for n, *_ in passed)), "",
              "## Test-writer bugs fixed in step 60", "",
              "- Literal texts were matched as regexes and regex words were escaped (helper `rx`).",
              "- The comment helper clicked the request's 'Submit' button; it now uses the button of the comment box.",
              "- The additional-document form is shown inline; the check clicked its disabled send button.",
              "- The paging check clicked a disabled 'Next'; it now reports how many requests the pages reach.",
              "- The Keycloak password field is found by accessible name as well as by label (registration page).",
              "- Options are chosen by regex through a helper (Playwright takes exact labels only).",
              "- evaluateFaultRules answers 204 without a body (OpenAPI); EVALUATING is proven by the business log.",
              "- SIMPL-255/AC3 asked for 'Access denied' from a NOTARY; D27 only keeps the NOTARY off the template "
              "pages, which is now what is checked.",
              "- SIMPL-22676/AC5 now accepts a 'does not exist' page, since D6 answers 404 for both another "
              "applicant's request and an unknown one.",
              "- SIMPL-18911/AC1 accepted only some wordings of the linked-rule message.",
              "- 32 scenarios had the wrong user (for example NOTARY for applicant criteria); fixed in the generator "
              "(UI_USERS), criterion text unchanged.", ""]
    with open(os.path.join(HERE, "UI-RESULTS.md"), "w") as fh:
        fh.write("\n".join(lines))
    print(f"passed={len(passed)} failed={len(failed)} unclassed={len(unclassed)}")


if __name__ == "__main__":
    main()
