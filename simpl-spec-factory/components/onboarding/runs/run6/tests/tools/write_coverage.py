"""Writes COVERAGE.md from the feature tags, the live criteria and the decisions.
Usage: python3 tools/write_coverage.py <tests/input dir>"""
import json
import os
import subprocess
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
WORK = os.path.abspath(os.path.join(HERE, ".."))
INPUT = sys.argv[1]

AC_REASONS = {
    "SIMPL-5190/AC8": "Superseded by D11 and D5: the additional document references a MIME type by id; an unknown id inside the body answers 400 (tested in 08_documents, 'an unknown MIME type id'). There is no document template reference in this body, so no 404 case exists.",
    "SIMPL-5190/AC9": "An unexpected server error (500) cannot be provoked through the API without breaking the stack; the store-down mode checks the 5xx path in general (20_store_down).",
    "SIMPL-5193/AC4": "Superseded by D11: the upload body is {id, filename, content}; the MIME type comes from the document slot, so there is no mimeType field to leave out.",
    "SIMPL-5193/AC6": "Superseded by D11: the upload body carries no MIME type value; content against the slot's type is tested under SIMPL-5193/AC7.",
    "SIMPL-268/AC1": "Not built (D78): the credentials archive is superseded.",
    "SIMPL-268/AC2": "Not built (D78): the credentials archive is superseded.",
    "SIMPL-268/AC3": "Not built (D78): the credentials archive is superseded.",
    "SIMPL-5594/AC2": "Not built (D78): the renewed credential download is superseded.",
    "SIMPL-20596/AC3": "Overridden by D53 ('Build becomes': empty 200 before any fetch); tested as an empty 200 in 15_eidas under @D53.",
    "SIMPL-20596/AC4": "Overridden by D53 ('Build becomes': empty 200 before any fetch); tested as an empty 200 in 15_eidas under @D53.",
    "SIMPL-5488/AC1": "D18 and D78: CSR upload is an Identity Provider operation (PUT tier1/v2/participants/{id}/csr); the onboarding component has no such operation. It is stubbed for the UI (step 60).",
    "SIMPL-5488/AC2": "Same as SIMPL-5488/AC1 (D18, D78).",
    "SIMPL-5488/AC3": "Same as SIMPL-5488/AC1 (D18, D78).",
    "SIMPL-5488/AC4": "Same as SIMPL-5488/AC1 (D18, D78).",
    "SIMPL-5488/AC5": "Same as SIMPL-5488/AC1 (D18, D78).",
    "SIMPL-6248/AC4": "Prevention of concurrent job runs in a cluster needs two backends sharing one scheduler lock and a way to observe a double run; the stack runs one main backend. Not observable through the API.",
    "SIMPL-6248/AC5": "A failing batch job cannot be provoked through the API; the ERROR line would also need a known logger format for job errors, which no decision fixes.",
    "SIMPL-7928/AC3": "D73 (identity attribute codes checked at template creation) is dropped: the build does not check template codes against the catalogue, so no 400 can be expected.",
    "SIMPL-10115/AC3": "Same as SIMPL-6248/AC4 (cluster concurrency is not observable).",
    "SIMPL-10115/AC4": "Same as SIMPL-6248/AC5 (a failing job cannot be provoked).",
    "SIMPL-12206/AC3": "A technical failure of the stuck-evaluation job and its rollback cannot be provoked through the API.",
    "SIMPL-19832/AC2": "D20 lists the notary mail only on every move to IN_REVIEW; no notary mail on automatic approval is decided, so the suite does not expect one.",
    "SIMPL-20251/AC7": "Documentation criterion (the IT administrator reads the deployment documentation); not testable through the API.",
    "SIMPL-20519/AC6": "Documentation criterion; not testable through the API.",
    "SIMPL-20637/AC5": "Documentation criterion; not testable through the API.",
    "SIMPL-21602/AC8": "A pending role request lives in the Users and Roles service; the stack has no stub for it and D14 says the component assigns no role. No way to create the precondition.",
    "SIMPL-22686/AC6": "Same as SIMPL-21602/AC8 (no Users and Roles stub, D14).",
    "SIMPL-23296/AC3": "A 500 on GET /user needs a failing backend dependency that GET /user uses; it reads the token only, so no failure can be provoked.",
}

DECISION_REASONS = {
    "D1": "Source hierarchy for the writers; applied throughout (decisions win, then the newest criteria, then the OpenAPI). No behaviour of its own.",
    "D2": "Lists retired and superseded stories; the suite takes no scenario from them.",
    "D19": "Monetisation is not built: nothing to call. A test of absence would only check that no unknown operation exists.",
    "D32": "Glossary of names; the feature texts use these terms.",
    "D35": "Says no 'decided by' field exists. An absence check on an open set of field names proves little; not tested.",
    "E1": "Environment choice (Keycloak). The build profile replaces the details (realms 'authority' and 'onboarding'); the suite uses them through TOKEN_URL and APPLICANT_TOKEN_URL.",
    "E2": "Environment choice; the build profile puts the Tier 1 gateway in front and the suite calls through it (D26 amended).",
    "E3": "Store choice (PostgreSQL); tests never read the database (build profile).",
    "E4": "No broker; nothing to call.",
    "E5": "Ports and paths; the build profile's ports are the suite's defaults (config.py).",
    "E6": "Stubs and test controls; the suite installs its own WireMock mappings at the real tier 1 v2 paths (lib/onbtest/stubs.py) and uses the test-only job interval through EXPIRY_WAIT.",
    "E7": "Reuse choices inside the build; not visible through the API.",
    "D56": "Tagged on 19_business_logs 'Creating a request writes onboarding_request_created': the log reader accepts the logger key 'logger' or 'logger_name' with the value 'business'. Prometheus metrics are not part of the API checks.",
    "D65": "About the factory's decided OpenAPI copy; the suite checks the decided status codes directly.",
    "D66": "Public start page of the UI: covered by the generic @ui scenarios of SIMPL-256 and SIMPL-22684; the external provider part of SIMPL-246/AC1, SIMPL-255/AC1 and SIMPL-22684/AC2 is a separate @manual scenario (D66 amended).",
    "D74": "Retired criteria: not counted as live and not tested (71 criteria; SIMPL-24286/AC3 un-retired and covered by a @ui scenario).",
    "D77": "Tagged on the comment scenarios that check author 'applicant1' and 'notary1'.",
    "D78": "UI block for CSR upload and credential download calls the Identity Provider; UI only (step 60). The API keeps only credentialId (13_request_update). SIMPL-268 (archive) and SIMPL-5594/AC2 (renewed credential) are not built and have no scenario.",
}

DROPPED = {
    "D16": "Limits on pages and arrays", "D23": "Behaviour when a dependency is slow or down",
    "D31": "Unknown and server-owned properties in request bodies", "D55": "Database down",
    "D59": "Applicant username and password in the create body", "D60": "Reaching the validation stub over https",
    "D61": "Concurrent additive writes", "D69": "eIDAS document signature check",
    "D70": "Approval saga: compensation and idempotency", "D71": "Mail outbox",
    "D72": "Keycloak rights of onboarding-be", "D73": "Identity attribute codes checked at template creation",
    "D76": "Seeding the store for the load test",
}
QS = {"Q1": "Response time", "Q2": "Throughput", "Q3": "Limits and bounded resources (NFR-04, NFR-05)",
      "Q4": "Availability, recovery and backup (NFR-06)", "Q5": "Design load and scaling (NFR-12)",
      "Q6": "Maintainability (NFR-09)", "Q7": "Recoverability of jobs and shutdown (NFR-07)",
      "Q8": "Observability (NFR-08)"}


def main():
    index = json.loads(subprocess.check_output([sys.executable, os.path.join(HERE, "coverage_map.py")]))
    ids = json.load(open(os.path.join(INPUT, "ids.json")))
    decisions = json.load(open(os.path.join(INPUT, "decisions", "decisions.json")))
    decisions = decisions if isinstance(decisions, list) else decisions["decisions"]
    retired = set()
    for d in decisions:
        if d["id"] == "D74":
            retired = set(d.get("retires", []))
    retired.discard("SIMPL-24286/AC3")

    out = []
    w = out.append
    rows, covered, ui_only = [], 0, 0
    for s in ids["stories"]:
        for a in s["acs"]:
            if a["struck"] or a["id"] in retired:
                continue
            key, ac = a["id"].split("/")
            refs = sorted(set(index.get(f"AC_{key}_{ac}", [])))
            if refs:
                covered += 1
                if all("ui/" in r or "@ui" in r for r in refs) and s["title"].startswith("[UI]"):
                    ui_only += 1
                shown = "; ".join(refs[:3]) + (f"; and {len(refs) - 3} more" if len(refs) > 3 else "")
                rows.append(f"| {a['id']} | {len(refs)} | {shown} |")
            else:
                rows.append(f"| {a['id']} | 0 | NOT TESTED: {AC_REASONS.get(a['id'], 'reason missing')} |")
    total = len(rows)

    w("# Coverage of the Onboarding API suite\n")
    w("Generated by `tools/write_coverage.py` from the feature tags. Scenario references are `file: scenario name`;")
    w("an outline counts once per Examples block. UI criteria are covered by generic `@ui` scenarios (Gherkin")
    w("only, the criterion text carried as data); step 60 implements their steps.\n")
    w("## Summary\n")
    w(f"- Live acceptance criteria: {total} (ids.json minus struck criteria and the D74 retired list, with SIMPL-24286/AC3 live again).")
    w(f"- With at least one scenario: {covered}. Of these, {ui_only} are UI criteria covered only by `@ui` scenarios.")
    w(f"- Without a scenario: {total - covered}, each with its reason below.")
    w("- Load test: none. Every Q decision is dropped, so no load or latency target exists (see 'Q decisions').\n")

    w("## Questions for the owners (time-bound and unreachable checks)\n")
    w("- **Q-T1, evaluation timeout.** SIMPL-12206/AC1 and AC2 need the stuck-evaluation timeout set to seconds in the test stack. The build profile names a test-only interval for the jobs, but no timeout override. The scenario is `@wip` (17_expiry_and_jobs). Which variable sets it?")
    w("- **Q-T2, retention period.** SIMPL-10115/AC1, AC2 and SIMPL-24269/AC1, AC2 need the retention period of rejected requests (D13, default 30 days) set to seconds. No override is named. The scenario is `@wip` (14_deletion). Which variable sets it?")
    w("- **Q-T3, eIDAS user info.** The stack's eIDAS user-info stub belongs to the build (EIDAS_DEMO envelope). The suite does not know which attributes it returns for eidas1, so the eIDAS rule scenarios learn them from a probe request (15_eidas). If the stub returns no attribute with a value, those scenarios fail with a clear message.")
    w("- **SIMPL-20623/AC5.** An unexpected error inside the eIDAS evaluation cannot be forced through the API. The scenario is `@wip`.")
    w("- The expiry scenarios use a timeframe of 0 (D12 amended: expires at the next job run) and wait up to EXPIRY_WAIT seconds (default 150), relying on the test-only job interval of the build profile.\n")

    w("## Contradictions met and how the suite reads them\n")
    for line in [
        "D28 'Build becomes' sets the labels 'IN PROGRESS', 'IN REVIEW' and so on; the glossary and the OpenAPI example say 'In progress'. The suite compares labels ignoring case.",
        "SIMPL-22405/AC10 and AC11 (400 for an applicant on another's or an unknown request) and the 403 of SIMPL-31515/AC4, 5236/AC8, 5152/AC7, 5193/AC10, 20596/AC5: D6 replaces them with 404, same detail. The scenarios expect 404 and carry both tags.",
        "SIMPL-5504/AC5 and SIMPL-5505/AC6 ('200, no further change'): D7 refuses every move on a final request; the 9 Dec amendment makes illegal status moves 400 'Operation not permitted'. The scenarios expect 400 and an unchanged status.",
        "D7 amended (illegal moves 400) and D10 (wrong status for comment, upload, document request, eIDAS fetch: 409 'Operation not permitted') both stand: status moves answer 400, the D10 actions 409.",
        "SIMPL-7924/AC2 and SIMPL-10820/AC1 to AC3 say 204 for submit; D9 says 200 with the full request. The suite expects 200.",
        "SIMPL-6270/AC3 says 401 for a user without NOTARY; D5 reads it as 403. The suite expects 403.",
        "SIMPL-20596/AC3 and AC4 say 400 before any eIDAS fetch; D53 'Build becomes' says an empty 200. The suite expects 200 with an empty list.",
        "D4 gives the problem type 'as upstream' with an open list. The suite checks the status, problem+json, the body status and the prefix `urn:problem-type:simpl:` only; the kind named in a step is documentation.",
        "D25 amended (O43): no 400 for control characters. The scenarios send a control character and expect 200 with the text stored as sent.",
        "D8: when nothing needs to run (an unchanged REJECTED or all SUCCESS executions), the suite expects the request to go to IN_REVIEW ('if none needs to run').",
        "D5 says GET of an unknown template answers 404; its 9 Dec amendment says 204. The suite expects 204.",
        "D22 'Build becomes' says no token is sent to the validator; the later owner answer in the same decision (and the build profile) says a client-credentials bearer token of onboarding-sa. The suite expects the token.",
        "SIMPL-21602 and SIMPL-22686 say the applicant 'is assigned the APPLICANT role'; D14 says the component assigns no role (the realm default role does). The suite checks the creation only.",
        "D29 lists camelCase field names (businessOperation, actorType); its 'Build becomes' keeps only the field set of SIMPL-32181 and SIMPL-31516 without fixing names. The suite checks values (operation, request id, actor), not field names, except applicant_account_id (D58).",
        "D34 text says the e-mail filter is a substring match; its 'Build becomes' says exact, ignoring case. The suite expects exact.",
    ]:
        w(f"- {line}")
    w("")

    w("## Regression scenarios\n")
    w("All 21 regression features of `input/regressions/features/` are in `features/regression/`, tags kept. Adaptations:")
    w("- REG-002: the creation body names the participant type by id (D14 settled); the trace id steps are implemented in `observe_steps.py`.")
    w("- REG-004: the PUT body carries the required template description.")
    w("- REG-007: `@D27` added, because a scenario without an AC tag needs a decision tag.")
    w("No regression scenario contradicts a decision, so none is `@wip`.\n")

    w("## Q decisions (NFR-13)\n")
    w("| Q | Topic | Check |\n|---|---|---|")
    for q, topic in QS.items():
        w(f"| {q} | {topic} | None: the decision is dropped, so no target exists to check. No Locust test is written (`load/README.md`). |")
    w("")

    w("## Decisions\n")
    w("| Decision | Status | Scenarios | Example or reason |\n|---|---|---|---|")
    for d in decisions:
        did = d["id"]
        refs = sorted(set(index.get(did, [])))
        if did in DECISION_REASONS and (not refs or did in ("D56", "D77")):
            w(f"| {did} | {d.get('status')} | {len(refs)} | {DECISION_REASONS[did]} |")
        elif refs:
            w(f"| {did} | {d.get('status')} | {len(refs)} | {refs[0]} |")
        else:
            w(f"| {did} | {d.get('status')} | 0 | reason missing |")
    for did, topic in DROPPED.items():
        w(f"| {did} | dropped | 0 | {topic}: dropped, so nothing is expected. |")
    w("")

    ui_part = os.path.join(WORK, "tools", "ui_coverage.md")
    if os.path.exists(ui_part):   # step 60: the UI steps, their readings and the @manual scenarios
        w(open(ui_part, encoding="utf-8").read().rstrip() + "\n")

    w("## Acceptance criteria\n")
    w("| Criterion | Scenarios | Where, or why not |\n|---|---|---|")
    out.extend(rows)
    w("")
    open(os.path.join(WORK, "COVERAGE.md"), "w", encoding="utf-8").write("\n".join(out) + "\n")
    print(f"live {total}, covered {covered}, not covered {total - covered}")


if __name__ == "__main__":
    main()
