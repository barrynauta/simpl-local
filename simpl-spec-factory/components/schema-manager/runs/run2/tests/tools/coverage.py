"""Writes COVERAGE.md from the feature files, input/ids.json and input/decisions/decisions.json.
Usage (from work/): .venv/bin/python tools/coverage.py
The hand-written parts (reasons, questions, contradictions) live in this file."""
import collections
import json
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from tag_index import scenarios  # noqa: E402

INPUT = os.path.join(os.path.dirname(__file__), "..", "..", "input")

UI_ONLY = ("UI scenario (@ui), Playwright steps of step 60; runs in `./run.sh ui`.")
REASONS = {
    "SIMPL-13357/AC3": "Withdrawn by D3: the client no longer sends a version number; the server generates it.",
    "SIMPL-13357/AC5": "Withdrawn by D3: the client no longer sends a version number; the server generates it.",
    "SIMPL-13365/AC1": "Out of scope by D1: not built upstream.",
    "SIMPL-13365/AC2": "Out of scope by D1: not built upstream.",
    "SIMPL-14701/AC1": "Not tested by D18: the outcome belongs to the catalogue and federated search components.",
    "SIMPL-32436/AC1": "Not tested by D18: the outcome belongs to the catalogue and federated search components.",
    "SIMPL-32436/AC2": "Not tested by D18: the outcome belongs to the catalogue and federated search components.",
    "SIMPL-20529/AC1": "Withdrawn by D9: PATCH cannot publish; the OpenAPI of 2026-11-16 is newer.",
    "SIMPL-20529/AC8": "Withdrawn by D9: PATCH cannot publish; the OpenAPI of 2026-11-16 is newer.",
    "SIMPL-20530/AC2": "Withdrawn by D9: publish scenario of the UI story; the UI has no Publish button.",
    "SIMPL-20530/AC3": "Withdrawn by D9: publish scenario of the UI story; the UI has no Publish button.",
    "SIMPL-31098/AC2": "Withdrawn by D9: PATCH cannot publish a SEARCH schema.",
}
for i in range(1, 7):
    REASONS[f"SIMPL-28815/AC{i}"] = "Out of scope by D2: billing clause in the resource description wizard, another component."

DECISION_REASONS = {
    "D1": "Source hierarchy. Applied when choosing which criteria to test (see the criteria table); no behaviour of its own.",
    "D2": "Scope. Out-of-scope operations (/vocabularies, quality profiles) get no scenarios on purpose.",
    "D36": "Terms only. Used in scenario wording; no behaviour to test.",
    "D38": "Environment. Base URL and ports are the defaults of support/config.py and run.sh.",
    "D39": "Environment. Identity provider and the four test users are used by support/tokens.py in every scenario.",
    "D40": "Environment. No store reset: every scenario uses unique names; scenarios that arrange a whole scope are @serial.",
    "D41": "Environment. The Mailpit API is read by support/mail.py in the @mail scenarios (D25).",
    "D45": "Covered through D26, D27 and D28: the decisions win over the security scheme of the OpenAPI.",
    "D46": "Dropped in the decision set (not present in decisions.json).",
    "D50": "Dropped in the decision set (not present in decisions.json).",
}


def mode(tags):
    if "@ui" in tags:
        return "ui"
    if "@wip" in tags:
        return "wip"
    if "@store-down" in tags:
        return "store-down"
    return "api"


def ref(s):
    return f"{os.path.basename(s['file'])}:{s['line']}"


UI_INTERPRETATIONS = [
    "Elements are found by the texts, labels and column names of the decisions and criteria, by ARIA roles "
    "and by plain HTML (form, input type=file). No route, test id or CSS class of the build is used. The only "
    "URL opened is UI_URL (build.yaml port 4533; D38 names 4200 for upstream).",
    "Login goes through the identity provider's login page (D39, Keycloak): the user name field, the password "
    "input and the sign-in button. Every scenario starts in a new browser context without stored state.",
    "Column names are compared without case and spaces: 'SchemaType' matches 'Schema Type'. In the versions "
    "table 'Latest Change' also matches 'Changelog', because SIMPL-13346/AC1 and SIMPL-32787/AC1 define it as "
    "'Latest Change (changelog)'.",
    "D26 'the UI disables the write actions': an action that is not offered at all also counts as disabled. "
    "Revoke is checked on the PUBLISHED schemas of the list (D33 shows it only there); new version on the "
    "details page when the list does not offer it.",
    "'My session has expired' clears the cookies (identity provider session) and web storage, and the API "
    "answers 401 to the token the page still holds (the gateway answer of D26).",
    "'A resource type with no schemas' cannot be arranged in a store that is never reset (D40). The answer "
    "to the filtered GET /schemas is replaced by an empty page in the D30 wrapper.",
    "'Missing required fields are shown inline' (create form): when no message shows after the name is "
    "left empty, the test tries to submit, which is when many forms show required-field messages; the "
    "check also fails if the form was sent to the API.",
    "API errors are stubbed in the browser (Playwright route) for the scenarios that say 'the API answers "
    "... with <code>'; the problem detail is a unique text, so the check proves it came from that answer.",
    "Sorting: clicking a column header twice must give both orders of the same rows, and send no sort "
    "parameter to the API (D31). Paging: Next and Previous must call GET /schemas with page 2 and page 1.",
    "Chromium does not hand multipart bodies to Playwright. An init script records the form fields that the "
    "page gives to fetch or XMLHttpRequest; this is how 'the UI has sent POST ... with the fields ...' is checked.",
    "Every text check waits for the text with a timeout (UI_TIMEOUT_MS, 15 s); no dialog or message is read "
    "only once at the moment it appears.",
]

UI_BUILD_DIFFERENCES = [
    ("ui_schema_list.feature:74", "SIMPL-13346/AC1, SIMPL-32787/AC1, D30",
     "The versions table has the columns Version, Schema Type, Creation Date, Changelog and Actions. "
     "The Resource Type column is missing."),
    ("ui_schema_forms.feature:100", "SIMPL-32808/AC4, SIMPL-13358/AC2, D32",
     "With the changelog left empty and no file chosen, the new version form shows no inline message "
     "next to either field, and the submit button stays enabled."),
    ("ui_accessibility.feature:7, :14, :21, :27", "NFR-10",
     "axe rule color-contrast (serious) on every main page: the primary buttons (New schema, New version, "
     "Create schema, Create version) have white text on #10b981, contrast 2.53:1; WCAG 2.1 AA needs 4.5:1. "
     "No other WCAG 2.1 A or AA rule fails."),
]


def ui_section(w, sc):
    ui = [s for s in sc if "@ui" in s["tags"]]
    manual = [s for s in ui if "@manual" in s["tags"]]
    a11y = [s for s in ui if "@a11y" in s["tags"]]
    w("## UI scenarios (step 60)\n")
    w(f"`./run.sh ui` runs `@ui and not @wip and not @manual` with Playwright for Python (Chromium) and writes "
      f"`reports/ui.json`. Scenario definitions with @ui: {len(ui)} (outlines counted once); accessibility "
      f"(@a11y): {len(a11y)}; @manual: {len(manual)}. Screenshots of failed scenarios go to "
      f"`reports/ui-screens/`, axe results to `reports/a11y/`.\n")
    w("Not automated (@manual): none. Every @ui scenario could be automated from the texts the decisions and "
      "criteria give. The two semantic-validation rows (@internal-vocabulary) are skipped with a reason "
      "until INTERNAL_VOCABULARY_BASE is set, like their API counterparts.\n")
    w("### How the steps read the specs\n")
    for line in UI_INTERPRETATIONS:
        w(f"- {line}")
    w("")
    w("### Differences between the build and the specs (run of 10 Dec 2026)\n")
    w("These scenarios fail against the build and are kept as they are.\n")
    w("| Scenario | Criterion, decision or rule | What the build does |")
    w("|---|---|---|")
    for where, ref_, what in UI_BUILD_DIFFERENCES:
        w(f"| {where} | {ref_} | {what} |")
    w("")


def main():
    sc = scenarios()
    idx = collections.defaultdict(list)
    for s in sc:
        for t in s["tags"]:
            idx[t].append(s)
    ids = json.load(open(os.path.join(INPUT, "ids.json")))
    decisions = json.load(open(os.path.join(INPUT, "decisions", "decisions.json")))
    out = []
    w = out.append

    live = [(st, a) for st in ids["stories"] for a in st["acs"] if not a["struck"]]
    api_cov = ui_cov = none = comp = 0
    rows = []
    for st, a in live:
        tag = "@AC_" + a["id"].replace("/", "_")
        hits = idx.get(tag, [])
        modes = sorted({mode(s["tags"]) for s in hits})
        if modes == ["store-down"]:
            comp += 1
        elif any(m in ("api", "store-down") for m in modes):
            api_cov += 1
        elif hits:
            ui_cov += 1
        else:
            none += 1
        if not hits:
            note = REASONS.get(a["id"], "NO SCENARIO AND NO REASON")
        elif modes == ["ui"]:
            note = UI_ONLY
        elif modes == ["wip"] or set(modes) <= {"ui", "wip"}:
            note = "Only @wip scenarios; see the questions below."
        elif modes == ["store-down"]:
            note = ("Component test (D37): not covered by this suite. The store-down scenario is an extra "
                    "check only; it cannot prove that nothing was stored.")
        else:
            note = ""
            runnable = [s for s in hits if mode(s["tags"]) in ("api", "store-down")]
            for tag, var in (("@internal-vocabulary", "INTERNAL_VOCABULARY_BASE"),
                             ("@provider-addresses", "PROVIDER_EMAILS and NON_PROVIDER_EMAILS")):
                if runnable and all(tag in s["tags"] for s in runnable):
                    note = f"Runs only when {var} is set; skipped with a reason otherwise."
        refs = ", ".join(ref(s) for s in hits[:6]) + (f" (+{len(hits) - 6})" if len(hits) > 6 else "")
        rows.append(f"| {a['id']} | {', '.join(modes) or '-'} | {refs or '-'} | {note} |")

    w("# Coverage: Schema Manager black-box suite (run 2, step 40)\n")
    w("Generated by `tools/coverage.py` from the feature files, `input/ids.json` and "
      "`input/decisions/decisions.json`. Do not edit by hand; edit the reasons in the script.\n")
    w("## Summary\n")
    w(f"- Live acceptance criteria: {len(live)}. With an API scenario: {api_cov}. "
      f"Component tests by D37 (store-down extra checks only): {comp}. "
      f"UI only (@ui, `./run.sh ui`) or @wip: {ui_cov}. No scenario, with a reason: {none}.")
    w(f"- Scenarios (definitions, outlines counted once): {len(sc)}.")
    w("- Load test: none. No decision of kind Q gives a quality target (see Quality targets).")
    w("- Regressions: the register holds no REG id yet, so no regression scenarios.\n")

    w("## Acceptance criteria\n")
    w("Mode: `api` runs in `./run.sh api`, `store-down` in `./run.sh store-down`, `ui` in `./run.sh ui` (browser, step 60), "
      "`wip` is excluded until a question is answered.\n")
    w("| Criterion | Mode | Scenarios (file:line) | Note |")
    w("|---|---|---|---|")
    out.extend(rows)
    w("")

    w("## Decisions\n")
    w("| Decision | Status | Topic | Scenarios | Note |")
    w("|---|---|---|---|---|")
    seen = set()
    for d in decisions:
        seen.add(d["id"])
        hits = idx.get("@" + d["id"], [])
        refs = f"{len(hits)} ({', '.join(ref(s) for s in hits[:4])}{', ...' if len(hits) > 4 else ''})" if hits else "-"
        note = "" if hits else DECISION_REASONS.get(d["id"], "NO SCENARIO AND NO REASON")
        w(f"| {d['id']} | {d['status']} | {d['topic']} | {refs} | {note} |")
    for k in ("D46", "D50"):
        if k not in seen:
            w(f"| {k} | dropped | - | - | {DECISION_REASONS[k]} |")
    w("")

    rule_tags = sorted({t for s in sc for t in s["tags"]
                        if t[1:4] in ("API", "OWA", "SEC", "ARC", "NFR", "MAC", "DDD", "MSV")})
    w("## Rules\n")
    w("Rule tags in the suite: " + ", ".join(f"`{t}` ({len(idx[t])})" for t in rule_tags) + ".\n")
    w("Rules that rules.json assigns to step 40:\n")
    w("- DDD-04, DDD-12: value sets and the state machine are checked through D6, D7, D9 to D13, D48 and D53 "
      "(status values, resource types, transitions, illegal transitions).")
    w("- MSV-11: not tested. No consumer contract is given; the suite checks the frozen OpenAPI shapes only where a decision states them.")
    w("- NFR-02, NFR-03, NFR-13: no decision of kind Q states a target, so no load test (see below).")
    w("- NFR-04: not tested. No limit (file size, page size maximum, call rate) is stated in the inputs.")
    w("- NFR-07: not tested. No health or readiness path is given in the build profile.")
    w("- NFR-10: one axe check (WCAG 2.1 AA) per main page in features/ui/ui_accessibility.feature (@a11y); see UI scenarios.")
    w("- Also not tested: API-25 (HTTPS; the build profile is plain HTTP), API-65 to API-75 "
      "(CloudEvents; D24 fixes its own webhook payload).\n")

    ui_section(w, sc)

    w("## Quality targets (NFR-13)\n")
    w("No decision of kind Q exists in decisions.json, so the suite has no Locust load test. "
      "`./run.sh load` writes `reports/load.json` with `skipped: true` and this reason. "
      "Time bounds in the functional scenarios (mail wait, receiver wait, webhook read timeout) "
      "are functional limits from D24, D25 and D43, not quality targets.\n")

    w("## Regressions\n")
    w("`input/regressions/REGRESSIONS.md` lists no REG id and `input/regressions/features/` is empty. "
      "The run 1.2 spec gap it names (a RESOURCE schema without a resource type) is covered by "
      "`03_create_schema.feature` (scenario 'A resource description schema without a resource type is rejected', "
      "tagged `@D4`). The register's `@D64 @pso-source` tags belong to run 1 and do not exist in this suite; "
      "step 70a should not look for them.\n")

    w("## Questions (decided here, please confirm)\n")
    w("1. Short token lifespan: the build profile has no client with a short token lifetime. The expired-token "
      "scenario is @wip; set SHORT_TOKEN_CLIENT and SHORT_TOKEN_LIFESPAN_SECONDS to run it.")
    w("2. Vocabulary registry stub (D42): the interface to register a vocabulary is not given. The two scenarios "
      "that need it are @wip; set VOCAB_STUB_REGISTER_URL to run them.")
    w("3. Internal vocabulary base URL (D23): assumed `https://authority.example/vocabulary-manager/content/`; "
      "override with INTERNAL_VOCABULARY_BASE.")
    w("4. SHACL namespaces and a known-good offering shape (D19): no sample file is given. The fixtures use "
      "`simpl: http://w3id.org/gaia-x/simpl#`, `gax-validation: http://w3id.org/gaia-x/validation#`, "
      "`schema: http://schema.org/`, `dcterms: http://purl.org/dc/terms/`. Override with SCHEMA_FIXTURES_DIR.")
    w("5. Provider recipient addresses (D25): not given. Recipients are only checked when PROVIDER_EMAILS "
      "and NON_PROVIDER_EMAILS are set.")
    w("6. Health path and limits: none given (NFR-04, NFR-07).")
    w("7. Scenarios tagged @internal-vocabulary are skipped until INTERNAL_VOCABULARY_BASE is set from the "
      "build's INTERFACES.md (D23, D42). Scenarios tagged @provider-addresses are skipped until PROVIDER_EMAILS "
      "and NON_PROVIDER_EMAILS are set from the participant stub data (D41).")
    w("8. features/00_fixture_smoke.feature runs first. If it fails, the fixtures do not match the build's "
      "shape files (D19): supply samples through SCHEMA_FIXTURES_DIR before reading other failures.\n")

    w("## Unclear or contradictory inputs (how the suite reads them)\n")
    w("- D40 and build.yaml ask for an own resource type per scenario; D6 allows only Data, Application and "
      "Infrastructure. The suite clears the scope it needs (revokes what is PUBLISHED) and tags such scenarios @serial.")
    w("- The glossary lifecycle table differs from D7 (a stored-REVOKED schema still sends SchemaRevoked and both "
      "e-mails) and from D10 (revoking a revoked schema is 409, not 200). The suite follows the decisions.")
    w("- The glossary still names an https and allow-list rule for target URLs from the dropped D46. Not tested.")
    w("- D24 says a new version of a REVOKED schema sends SchemaRevoked; D12 says it is published again when its "
      "scope is empty. The suite expects SchemaPublished on republish and SchemaRevoked when it stays REVOKED.")
    w("- D41 says the service sends through Apprise to a recording stub; build.yaml (the build profile of steps 40 "
      "to 70) makes Mailpit the D41 stub. The suite reads Mailpit, as build.yaml says.")
    w("- D29 says the target URL is normalised but not how. The suite does not test a 409 on an equivalent URL.")
    w("- D24 '10 failed deliveries': counted per event delivery (3 attempts each), not per attempt. "
      "Reset on success is not tested.")
    w("- D47 uses `urn:problem-type:iana:notFound` for content reads, while API-46 asks for simpl URNs. The suite follows D47.")
    w("- D30 'resourceType absent for SEARCH' is asserted as absent or null.")
    w("- D37 asks for internal failures that a black-box suite cannot cause; the build profile's store-down "
      "backend (STORE_DOWN_API_URL) is used as the approximation, in its own mode.")
    open(os.path.join(os.path.dirname(__file__), "..", "COVERAGE.md"), "w").write("\n".join(out) + "\n")
    missing = [r for r in rows if "NO SCENARIO AND NO REASON" in r]
    print(f"COVERAGE.md written; {len(missing)} criteria without scenario or reason")
    for r in missing:
        print(r)


if __name__ == "__main__":
    main()
