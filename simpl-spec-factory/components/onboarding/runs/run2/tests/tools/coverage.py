"""Writes COVERAGE.md from the feature files, input/ids.json and the decisions.

Run from the work directory:  .venv/bin/python tools/coverage.py
Inputs are read-only; the only output is COVERAGE.md."""
import glob
import json
import sys
import os
import re

HERE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
INPUT = os.path.join(os.path.dirname(HERE), "input")

UNCOVERED = {
    "SIMPL-5190/AC8": "The document template reference in the request for an additional document is a readOnly "
                      "property and is ignored (D31, D11); the 404 it describes cannot occur.",
    "SIMPL-5190/AC9": "A 500 cannot be induced from outside without a test control; D4 and D23 are checked "
                      "through 503 and 504 instead.",
    "SIMPL-5193/AC4": "D11 and D65: the upload body carries no mimeType (readOnly, ignored by D31); the slot's "
                      "template fixes the type, so a missing mimeType cannot answer 400. The suite checks that a "
                      "mimeType in the body is ignored and the template's type kept (documents.feature).",
    "SIMPL-5193/AC6": "Same as SIMPL-5193/AC4: the mimeType of the upload body is readOnly and ignored (D11, D31, D65); "
                      "invalid MIME values are tested on the MIME type administration (mime_types.feature).",
    "SIMPL-6248/AC4": "Job clustering needs two replicas; the test stack runs one. Q5 says jobs take a "
                      "database lock; step 70 can check it.",
    "SIMPL-6248/AC5": "An ERROR log on a failed batch run needs an induced job failure and stdout access.",
    "SIMPL-10115/AC3": "Job clustering needs two replicas (as SIMPL-6248/AC4).",
    "SIMPL-10115/AC4": "An ERROR log on a failed job run needs an induced failure and stdout access.",
    "SIMPL-12206/AC1": "The job interval is configuration; its effect is only visible through AC2, which needs a "
                       "short evaluation timeout (the test stack keeps PT15M). See the @wip scenario.",
    "SIMPL-12206/AC2": "A stuck evaluation needs the component to stop mid-evaluation (a restart hook) and a "
                       "short evaluation timeout; a slow stub only produces the normal FAULT path (D22, D23). "
                       "The @wip scenario in evaluation.feature does not prove it.",
    "SIMPL-12206/AC3": "Rollback after a technical failure of the job cannot be induced from outside.",
    "SIMPL-19832/AC2": "Contradicts D20: on automatic approval only the applicant gets an e-mail (D20 "
                       "recipients). Not tested; reported as a contradiction.",
    "SIMPL-20251/AC7": "Deployment documentation, not API behaviour.",
    "SIMPL-20519/AC6": "Deployment documentation, not API behaviour.",
    "SIMPL-20637/AC5": "Deployment documentation, not API behaviour.",
    "SIMPL-23296/AC3": "A 500 on GET /user cannot be induced from outside; dependency failures answer 503 "
                       "or 504 by D23.",
    "SIMPL-23307/AC2": "Contradicts D14: the template reference in the create body is ignored, so an invalid "
                       "template id cannot answer 400. The suite tests that it is ignored.",
}

NO_SCENARIO = {
    "D1": "Source hierarchy for the writers; applied in every scenario (decisions over criteria).",
    "D2": "Retired stories; nothing to build or test. The retired criteria are listed in D74.",
    "D3": "Registration happens in Keycloak; covered only through the UI stories (@ui) and the token tests.",
    "D19": "Monetisation is out of scope; nothing to test.",
    "D32": "Terminology only; the scenarios use the glossary terms.",
    "D65": "The decided OpenAPI is used by the fuzzer in step 70, not by this suite.",
    "D74": "Retired criteria; COVERAGE counts only live criteria.",
    "D76": "Seeding for the load test; implemented in load/seed.py, not as a scenario.",
    "E4": "No broker in this build; there is nothing to observe on the wire. D20 mail is tested instead.",
    "E7": "Reuse choices (libraries, job locking); not observable through HTTP beyond the job scenarios.",
    "Q1": "Load test (see the Q table below).",
    "Q2": "Load test (see the Q table below).",
    "Q4": "Backup and restore are checked in step 70 (dump, drop, restore); not an HTTP test.",
    "Q5": "Load test (50 users); the job lock needs two replicas (step 70).",
    "Q6": "Maintainability (coverage, mutation score, static analysis) is measured on the code, not here.",
    "Q7": "Stuck evaluation recovery needs a restart hook and a short evaluation timeout (SIMPL-12206/AC2 not "
          "covered); graceful shutdown is not observable from outside.",
}

Q_CHECKS = {
    "Q1": "load/locustfile.py ThroughputUser tasks get_request, list_requests, get_document (reads, 300 ms), "
          "add_comment, upload_document, patch_expiration (writes, 500 ms), create_request, approve, "
          "fetch_eidas_attributes (dependency calls, 1,500 ms); BigUploadUser task upload_10mib (3 s). "
          "p50, p95, p99 and error rate per task in reports/load.json; 10,000 requests seeded by load/seed.py (D76).",
    "Q2": "load/locustfile.py ThroughputUser: 50 users at 0.4 tasks per second = 20 rps for 10 minutes, "
          "80 percent reads and 20 percent writes, no upload above 1 MiB (run.sh load). The 40 rps on two "
          "replicas part needs a second replica: not measured here.",
    "Q3": "Scenarios: body above 15 MiB answers 413 (cross_cutting), document 10 MiB accepted and 10 MiB + 1 "
          "answers 413 (documents), page size 1 to 100 (cross_cutting), comment and instruction lengths "
          "(comments, templates), composite children (rules), 10 requests per applicant and 20 submits "
          "(create_request, submit_review). Pool and container limits: step 70.",
    "Q4": "Not measured here: backup and restore belong to step 70.",
    "Q5": "Load test with 50 concurrent users (run.sh load, LOAD_USERS=50). Horizontal scaling and the job "
          "lock across replicas: not measured (one replica in the test stack).",
    "Q6": "Not measured here: code metrics belong to the build pipeline.",
    "Q7": "Not measured: stuck evaluation recovery needs a restart hook and a short evaluation timeout "
          "(SIMPL-12206/AC2 not covered). Graceful shutdown: not measured from outside.",
    "Q8": "Scenarios: metrics in Prometheus format (cross_cutting, D56); trace id in logs and business log "
          "records (logs.feature, @wip, needs LOG_COMMAND).",
}


def scenarios():
    """Yields (file, line, name, tags) for every scenario."""
    for path in sorted(glob.glob(os.path.join(HERE, "features", "*.feature"))):
        ftags, pending = [], []
        for no, line in enumerate(open(path, encoding="utf-8"), 1):
            s = line.strip()
            if s.startswith("@"):
                pending += s.split()
            elif s.startswith("Feature:"):
                ftags, pending = pending, []
            elif s.startswith(("Scenario:", "Scenario Outline:")):
                name = s.split(":", 1)[1].strip()
                yield os.path.basename(path), no, name, ftags + pending
                pending = []


UI_RESULT = [
    "`./run.sh ui` against the build of input/build.yaml (UI :4633, eIDAS-off UI :4634), every",
    "scenario in a new browser context without a stored session. 246 scenarios ran: 238",
    "criterion scenarios and 8 accessibility scenarios. 233 passed, 12 failed, 1 skipped.",
    "",
    "SIMPL-22684/AC5 skipped: it registers a new Keycloak user and needs KEYCLOAK_ADMIN_USER",
    "and KEYCLOAK_ADMIN_PASSWORD to remove that user afterwards; the run had neither.",
    "",
    "Every failure is a difference between the build and the criteria or decisions; the",
    "scenarios are kept as they are. Test-writer bugs found during the runs were fixed.",
    "",
    "| Scenario | Class | What the build does |",
    "|---|---|---|",
    "| SIMPL-8227/AC3, AC4 | build vs criterion | the Add Attribute pop-up is a free-text field 'Identity attribute codes (comma separated)', not a choice among the predefined identity attributes |",
    "| SIMPL-8228/AC2, AC3, AC4 | build vs criterion | the same free-text field on the request: the NOTARY cannot pick a default attribute |",
    "| SIMPL-8228/AC7 | build vs criterion | approving with an attribute that is no longer valid shows no 'no longer valid for this data space' warning |",
    "| SIMPL-8887/AC1 | build vs criterion | an empty Document Name is not marked mandatory (no marker, no required attribute, no message); only Save Changes is disabled |",
    "| SIMPL-4655/AC4, SIMPL-4690/AC4 | build vs criterion | a comment shows the author's full name ('Nora Notary'), not the username ('notary1') the criteria ask for |",
    "| a11y: applicant request detail | build vs NFR-10 | axe `label` (critical): the 4 document file inputs have no label |",
    "| a11y: NOTARY request list | build vs NFR-10 | axe `select-name` (critical): the page-size select has no accessible name |",
    "| a11y: template pages | build vs NFR-10 | axe `aria-required-children` (critical): the Documents / Rules / Identity Attributes `tablist` holds buttons without role `tab` |",
    "",
    "Accessibility (axe, tags wcag2a, wcag2aa, wcag21a, wcag21aa): 5 of 8 main pages have no",
    "violation (start page, creation form, applicant list, NOTARY detail, Access denied).",
    "Details per page are in reports/a11y/. axe does not flag the header button left of the",
    "user name, but in screenshots it shows as a white box without visible text; worth a",
    "manual contrast check.",
]


def ui_section():
    """Section 6: the UI scenarios of step 60 (tools/ui_scenarios.py, reports/ui.json)."""
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import ui_scenarios
    out = ["## 6. UI scenarios (step 60)", "",
           "Browser steps: Playwright for Python, `./run.sh ui`, behave JSON in reports/ui.json. Every "
           "scenario starts in a new browser context (no stored cookies, storage or session) and logs in "
           "through '/' (D66) and the Keycloak form. Elements are found only by the texts, labels and "
           "column names of the criteria and decisions; routes are used only where a criterion or D66 "
           "names them. Test data is made through the public API. Accessibility: one axe check (WCAG 2.1 "
           "A and AA rule tags) per main page in features/ui_accessibility.feature (@a11y, NFR-10).", "",
           "### Scenarios checked by hand (@manual)", "",
           "| Criterion | Why it is not automated, and the open question |", "|---|---|"]
    for key, why in sorted(ui_scenarios.MANUAL.items()):
        out.append("| %s | %s |" % (key.replace("_", "/"), why))
    out += ["", "### Result of the last run against the build", ""]
    out += UI_RESULT
    return out


def main():
    ids = json.load(open(os.path.join(INPUT, "ids.json")))
    decisions = json.load(open(os.path.join(INPUT, "decisions", "decisions.json")))
    retired = next(d for d in decisions if d["id"] == "D74")["retires"]
    live = [(s["key"], a["id"], s["title"]) for s in ids["stories"] for a in s["acs"]
            if not a["struck"] and a["id"] not in retired]
    by_ac, by_dec = {}, {}
    for f, no, name, tags in scenarios():
        ref = "%s:%d" % (f, no)
        kinds = []
        if "@ui" in tags:
            kinds.append("ui")
        if "@manual" in tags:
            kinds.append("manual")
        if "@a11y" in tags:
            kinds.append("a11y")
        if "@wip" in tags:
            kinds.append("wip")
        label = ref + (" (%s)" % ", ".join(kinds) if kinds else "")
        for t in tags:
            m = re.match(r"@AC_(SIMPL-\d+)_(AC\d+)$", t)
            if m:
                by_ac.setdefault("%s/%s" % m.groups(), []).append(label)
            if re.match(r"@[DEQ]\d+$", t):
                by_dec.setdefault(t[1:], []).append(label)

    out = ["# Coverage", "",
           "Generated by tools/coverage.py from the feature files, input/ids.json and the decisions. "
           "References are feature file and line. (ui) marks UI scenarios with browser steps (step 60, "
           "`./run.sh ui`); (manual) marks UI scenarios checked by hand (section 6); (a11y) marks the axe "
           "checks; (wip) marks scenarios that cannot run against the API in a normal run.", ""]
    covered = [a for _, a, _ in live if a in by_ac]
    api_live = [a for k, a, t in live if not t.startswith("[UI]")]
    out += ["## 1. Acceptance criteria", "",
            "Live criteria: %d (%d API or other, %d UI). Covered by at least one scenario: %d. Not covered: %d."
            % (len(live), len(api_live), len(live) - len(api_live), len(covered), len(live) - len(covered)), ""]
    out += ["| Criterion | Scenarios |", "|---|---|"]
    for key, aid, title in live:
        refs = by_ac.get(aid)
        out.append("| %s | %s |" % (aid, ", ".join(refs) if refs else "**not covered**: " + UNCOVERED.get(aid, "no reason recorded")))
    out += ["", "### Criteria not covered, with the reason", ""]
    for key, aid, title in live:
        if aid not in by_ac:
            out.append("- %s: %s" % (aid, UNCOVERED.get(aid, "no reason recorded")))
    out += ["", "## 2. Decisions", "", "| Decision | Topic | Scenarios or reason |", "|---|---|---|"]
    for d in decisions:
        did = d["id"]
        refs = by_dec.get(did)
        if refs:
            shown = ", ".join(refs[:12]) + (" and %d more" % (len(refs) - 12) if len(refs) > 12 else "")
        else:
            shown = "none: " + NO_SCENARIO.get(did, "no reason recorded")
        out.append("| %s | %s | %s |" % (did, d["topic"].replace("|", "/"), shown))
    out += ["", "## 3. Quality decisions (NFR-13)", "", "| Decision | Check |", "|---|---|"]
    for d in decisions:
        if d["id"].startswith("Q"):
            extra = ""
            if d["id"] in by_dec:
                extra = " Tagged scenarios: " + ", ".join(by_dec[d["id"]][:8])
            out.append("| %s | %s%s |" % (d["id"], Q_CHECKS.get(d["id"], "not measured"), extra))
    out += ["", "## 4. Contradictions and unclear points", "",
            "- SIMPL-24263/AC1 and AC2 allow deleting a used rule; D5 and D52 answer 409 resourceInUse. "
            "The suite tests 409.",
            "- SIMPL-23307/AC2 (invalid template id answers 400) against D14 (the template field is ignored). "
            "Not covered.",
            "- SIMPL-19832/AC2 (NOTARY e-mail on automatic approval) against the D20 recipients. Not covered.",
            "- SIMPL-5193/AC4 and AC6 (mimeType in the upload body) against D11, D31 and D65 (readOnly, ignored). "
            "Not covered.",
            "- SIMPL-20519/AC5 says eIDAS is enabled but expects 'eIDAS Login feature disabled'; D68 lists it "
            "with the eIDAS-off scenarios, so it is tested on the eIDAS-off backend.",
            "- SIMPL-20249/AC3: with applicant1 the D5 order gives 409 (eIDAS login) before 400; the scenario "
            "uses eidas1.",
            "- The order between featureDisabled and duplicateResource at D5 step 8 is not fixed; no scenario "
            "depends on it.",
            "- ids.json numbers some criteria differently from the story text (SIMPL-6284, SIMPL-278, "
            "SIMPL-259, SIMPL-256); they are mapped by order. Items of those stories without a criterion id "
            "have no scenario; whether they are live is an owner question (Q-17).", "",
            "## 5. Decided behaviour not tested here, with the reason", "",
            "- D11 filename and description length limits and the JPEG content mismatch: not yet in "
            "documents.feature (the PDF and PNG mismatches are).",
            "- D18 malformed Tier 1 eIDAS document (503, nothing stored): needs a malformed document served by "
            "the Tier 1 stub on the fetch path the component uses; the suite does not know that path.",
            "- D23 upper bound of the 504 (connect 2 s, read 5 s, two retries): the suite checks the 504, not "
            "its timing.",
            "- D55 readiness while the store is down: health endpoints are checked on the normal backend only; "
            "store-down mode checks the 503 of the API.",
            "- D13 DELETE /user for EVALUATING and IN_REVIEW requests and the slot a deleted request frees "
            "(D15): only IN_PROGRESS is driven before the account deletion.",
            "- D14 rollback of the role assignment when the create fails after Users and Roles answered: "
            "the role is assigned in Keycloak, which a black-box test cannot make fail between the two steps.",
            "- D70 compensation when the Identity Provider loses the race: needs two approvals racing on "
            "one request; not induced from outside.",
            "- D23 circuit breaker: opening needs 20 calls with 50 percent failures; the failure scenarios run "
            "one by one and are not spaced, so the breaker is neither proven nor guarded against.", ""]
    out += ui_section()
    with open(os.path.join(HERE, "COVERAGE.md"), "w", encoding="utf-8") as fh:
        fh.write("\n".join(out))
    print("COVERAGE.md: %d live, %d covered, %d decisions with scenarios"
          % (len(live), len(covered), len(by_dec)))


if __name__ == "__main__":
    main()
