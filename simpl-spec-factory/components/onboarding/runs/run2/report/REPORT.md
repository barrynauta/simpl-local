# Final report: Simpl-Open Onboarding, run 2 (3 to 4 Dec 2026)

## 1. In short

- **What was built:** the Onboarding component, rebuilt from scratch from decisions D1 to D36, D52 to D76, E1 to E7 and Q1 to Q8 (engine cab0c12, 405 rules).
  - The backend is Spring Boot 4.2 on Java 21, with PostgreSQL 16 and Flyway.
  - The stack adds Keycloak 26.8.2, Mailpit, and WireMock stubs over http and https. It also runs a store-down backend, an eIDAS-off backend and UI, and a Vue 3 UI behind nginx.
  - D52 to D76 are new in this run. They close the 25 questions that run 1 raised (R-001 to R-025).
- **Score:** 760 of 802 scenarios passed (95%). 18 failed and 24 were skipped.
  - **API and store-down:** 527 of 549 passed (96%). That is 527 of the 533 that reached a verdict (98.9%).
    - Of the 6 failures, 2 have one build cause (the comment author).
    - 1 is a build bug (changing a document template's type).
    - 2 are test bugs with one shared cause: the harness reads the WireMock journal as newest first, but it comes back oldest first.
    - 1 is a spec gap (composite depth) that step 45 had already flagged.
  - **UI (step 60):** 233 of 253 passed (92%). There are 12 failures:
    - 4 come from one missing piece of contract: there is no identity attribute catalogue for the UI.
    - 2 share the comment-author cause.
    - 6 are build bugs in screens and accessibility.
- **Criteria:** 446 of 495 live criteria (90%) have all their scenarios passing, and 478 (97%) have a scenario.
- **Decisions:** 62 of 76 have a scenario. 40 have every scenario passing, and 11 have a failing scenario.
- **Quality targets:**
  - Q1, Q2, Q5 and Q7 were not measured. The load step ran for 0 seconds and wrote no `load.json`.
  - Q6 is only partly met. Line coverage is 83.6% against a target of 80%. Mutation score was not measured, and five methods are over 50 lines.
- **Fuzzing:** 0 server errors and 9 findings, all "schema-valid request rejected" (400). None is a crash. Most are decisions or constraints that the decided OpenAPI does not carry.
- **Scans:** 0 CRITICAL. 5 HIGH remain, all in the reused Keycloak image, and `SECURITY-SCAN.md` accepts each one with a reason.
- **Design review (70c):** of 52 MUST rules, 18 are met, 26 partly met, 4 not met and 4 not applicable. The main findings:
  - The database user is a superuser.
  - Keycloak rights are realm-wide.
  - A response field exists only in the code.
  - Job queries are unbounded.
  - Compensation is log-and-forget.
- **What it means:** the API behaviour now matches the decisions almost everywhere. The UI went from about half passing to 92%. The run 1 questions, once decided, became working behaviour. What remains is small and specific: 3 build bugs on the API side, 6 in the UI, 2 test bugs and about a dozen owner questions. The weak spot has moved to non-functional evidence. No load test ran this time, and the build does not measure mutation score or method size.
- **Effort:**
  - Wall clock was about 6 h from the write step to this report. That includes a 2 h 52 min pause between the write and review steps, and the UI step took 1 h 10 min.
  - Recorded agent cost is 90.20 USD: write_tests 16.79, write_code 38.68, review_45a 5.66, fix_45b 26.25 and design_70c 2.82.

**Run-record notes:**
- `RUN.json` records a monthly spend-limit error on `fix_45b`, but that agent is marked `is_error: false` and its answers are in `SUITE-REVIEW.md`.
- `RUN.json` also records "schemathesis not found" on the fuzz step. Yet `report/fuzz/console.txt` shows a full 300 s Schemathesis 4.33.4 run, and `fuzz.json` holds its results. I treat the fuzz results as valid, and the error line as left over from another invocation.

## 2. Results

### Scenarios per feature: API and store-down

| Feature (file) | Passed | Failed | Skipped |
|---|---|---|---|
| Comments on an onboarding request (`comments`) | 27 | **2** | 0 |
| Creating an onboarding request (`create_request`) | 31 | 0 | 2 |
| Cross-cutting rules of the onboarding API (`cross_cutting`) | 71 | 0 | 0 |
| Deleting onboarding requests and applicant accounts (`deletion`) | 20 | 0 | 3 |
| Behaviour when a dependency is slow or down (`dependencies`) | 7 | **1** | 0 |
| Documents of an onboarding request (`documents`) | 48 | 0 | 0 |
| eIDAS documents, attributes and rules (`eidas`) | 33 | 0 | 1 |
| Evaluation of validation rules (`evaluation`) | 20 | 0 | 1 |
| Identity attributes of templates and requests (`identity_attributes`) | 22 | 0 | 0 |
| Expiry of inactive onboarding requests (`jobs_expiry`) | 7 | 0 | 0 |
| Business and security logs (`logs`) | 0 | 0 | 9 |
| MIME types (`mime_types`) | 28 | 0 | 0 |
| E-mail notifications on status changes (`notifications`) | 9 | 0 | 0 |
| Reading and searching onboarding requests (`request_read_search`) | 21 | 0 | 0 |
| Updating an onboarding request (`request_update`) | 34 | 0 | 0 |
| Validation rules of an onboarding procedure template (`rules`) | 56 | **1** | 0 |
| Submitting, reviewing and deciding an onboarding request (`submit_review`) | 49 | **1** | 0 |
| Onboarding procedure templates (`templates`) | 38 | **1** | 0 |
| Behaviour when the database is unreachable (`store_down`) | 6 | 0 | 0 |
| **Subtotal** | **527** | **6** | **16** |

### Scenarios per feature: UI (step 60)

| Area | Passed | Failed | Skipped |
|---|---|---|---|
| 61 criterion features `ui_SIMPL-*` | 228 | **9** (SIMPL-4655, 4690, 8227, 8228, 8887) | 8 |
| Accessibility of the main pages (WCAG 2.1 AA, NFR-10) | 5 | **3** | 0 |
| **Subtotal** | **233** | **12** | **8** |

All other UI features passed in full.

### Why 24 scenarios were skipped

- **9 in `logs.feature`:** `LOG_COMMAND` was not set, so the suite could not read the component's logs.
- **4 that need Keycloak admin credentials:** `create_request.feature:38` and `deletion.feature:130` (both @throwaway), and `ui_SIMPL-22684.feature:65`. `create_request.feature:48` was skipped by the new precondition check of SR-09, because `newuser1` already holds APPLICANT from earlier runs.
- **4 @wip:**
  - `deletion.feature:149` and `:159`
  - `eidas.feature:293`: the tampered D69 document cannot be selected in the stub.
  - `evaluation.feature:190`: stuck evaluation.
- **7 UI scenarios checked by hand (@manual):** SIMPL-20250/AC9, 20516/AC5, 22684/AC4, 24286/AC1, 5698/AC5, 8500/AC4, 8500/AC10.

### Per tag kind (a scenario counts once in every kind it carries)

| Tag kind | Scenarios | Passed | Failed | Skipped |
|---|---|---|---|---|
| Criterion (`AC_`) | 565 | 535 | 11 | 19 |
| Decision (`D`, `E`) | 793 | 751 | 18 | 24 |
| Quality (`Q`) | 6 | 6 | 0 | 0 |
| Rule (`BLG-`, `NFR-`, `OWA-`, `OWASP-`) | 196 | 184 | 6 | 6 |
| @negative | 356 | 353 | 2 | 1 |
| @ui | 253 | 233 | 12 | 8 |
| @a11y | 8 | 5 | 3 | 0 |
| @wip / @manual / @throwaway | 4 / 7 / 4 | 0 | 0 | all |

### Criteria

- 495 are live and 72 are retired by a decision.
- 478 have a scenario (97%).
- 446 have all their scenarios passing (90%).
- 11 have a failing scenario: SIMPL-4655/AC4, 4690/AC4, 5152/AC6, 8227/AC3, 8227/AC4, 8228/AC2, AC3, AC4, AC7, 8887/AC1 and 20532/AC5.
- 21 have scenarios that were only skipped: SIMPL-31516/AC1 to AC4, 32181/AC1 to AC3, 10115/AC1, AC2, 24269/AC1, AC2, 20623/AC5, 22686/AC1 (partly), and the 8 UI skips.

### Decisions

- 62 of 76 have a scenario, and 40 of 76 have all scenarios passing.
- **With a failing scenario:** D8 (1), D10 (4), D17 (7), D21 (3), D25 (2), D27 (2), D30 (1), D31 (1), D34 (1), D67 (1), D70 (1).
- **With skipped scenarios only:** D7, D9, D13, D14, D24, D29 (0 of 7 ran), D58, D66, D68, D69, D72.
- **With no scenario, by design:** D1, D2, D19, D32, D74, D76, E4, E7, and Q1, Q2, Q4, Q5, Q6, Q7. The Q items are measured outside the suite.
- **Rules tested:** 28. The failing ones are BLG-trace-w3c and NFR-08 (the D30 test bug), OWA-API10 (the D70 test bug), OWA-API3 (comment author) and NFR-10 (3 accessibility failures). OWASP-03 and OWASP-10 did not run, because they sit in `logs.feature`.

## 3. Failures

### 3.1 API scenarios (6)

| Scenario | Tags | Cause | Class |
|---|---|---|---|
| `comments.feature:31` "A comment carries the author, a timestamp and the content, newest first" | AC_SIMPL-5152_AC6, D10 | `author` is "Ann Applicant", expected "applicant1". SIMPL-5152/AC6 says "the author of the comment is set to the username". The build chose the full name (DEVIATIONS B8: "stories ask for the username but show names"). No decision covers the author. | **Build bug** against the criterion, with an owner question (R-026). |
| `comments.feature:183` "A client cannot set the author of a comment (D31)" | D31, OWA-API3 | Same check, same cause. The D31 part (a client-sent author is ignored) works. | **Build bug** (same root cause). |
| `dependencies.feature:83` "The traceparent of the caller is passed to the outgoing calls (D30)" | D30, NFR-08, BLG-trace-w3c | The step reads the first 5 entries of `POST /__admin/requests/find` and assumes they are the newest. A read-only query of the running stub shows `find` returns the oldest first: 1,389 Users and Roles calls, from 20:28 on 3 Dec to 00:52 on 4 Dec. Every call there carries a `traceparent`. | **Test bug** (harness journal order). The build propagates the header. |
| `submit_review.feature:300` "When the Security Attributes Provider fails, the participant is deleted again (D17, D70 compensation)" | D17, D70, OWA-API10 | `_new_calls` slices the journal by count, assuming newest first. The three "new" SAP participant ids it reports are the three oldest entries in the journal (ab13d35c 20:28, 306fb7fd and 2b126905 23:39). The component did send one new DELETE (81c6a0ef). By reading, `ApprovalService.externalSteps` deletes the same id it sent to SAP. Step 45 flagged this scenario (SR-10, under-assertion). The fix brought in the count-based slice. | **Test bug.** The compensation path is still not proven by any passing test (`QUALITY.md` admits this too). |
| `rules.feature:258` "Composite rules nest up to depth 3 (D8)" | D8 | The helper builds three composite levels with presence-check leaves on a fourth. The build answers 400 "Composite rules may be nested at most 3 levels deep", so it counts the leaves. D8 says "nesting depth at most 3" and does not say whether leaves count. Step 45 flagged this (SR-15, question Q4). The test writer marked it "fixed" but left both the helper and the expected 201 unchanged. | **Spec gap** (R-027). Step 45 flagged it, and the scenario was kept. |
| `templates.feature:353` "Changing the type of an existing document template answers 400 (D21)" | AC_SIMPL-20532_AC5, D21 | PUT that changes an existing document template from UPLOAD to EIDAS answers 200. SIMPL-20532/AC5 says "I receive a 400 Bad Request with a message stating that document template type cannot be updated". D21 covers only `type: null` on an existing template and does not override AC5. | **Build bug.** A short confirmation in D21 would help (R-030). |

### 3.2 UI scenarios (12)

| Scenario | Cause | Class |
|---|---|---|
| SIMPL-8227/AC3, AC4; SIMPL-8228/AC2, AC3, AC4 | The Add Attribute pop-up is a free-text field "Identity attribute codes (comma separated)". The criteria ask for a choice among the predefined identity attributes. The build explains this in DEVIATIONS U2: the decided contract gives the UI no catalogue operation, and the codes live in the Security Attributes Provider (D73). | **Spec gap** in the contract (R-028). The build cannot offer a pick list without a source. |
| SIMPL-8228/AC7 | Approving with an attribute that is no longer valid shows no "no longer valid for this data space" warning. The build only shows the API's 400 (DEVIATIONS C18). | **Build bug** against the criterion. It also depends on R-028 for the list of valid codes. |
| SIMPL-8887/AC1 | An empty Document Name is not marked mandatory: no marker, no `required`, no message. Only Save Changes is disabled. | **Build bug.** |
| SIMPL-4655/AC4, SIMPL-4690/AC4 | The comment shows "Nora Notary", not "notary1". | **Build bug** (same cause as the API comment failures, B8). |
| a11y: applicant request detail (NFR-10, D67, D10) | axe `label` (critical): the 4 document file inputs have no label. | **Build bug.** |
| a11y: NOTARY request list (NFR-10, D27, D34) | axe `select-name` (critical): the page-size select has no accessible name. | **Build bug.** |
| a11y: template pages (NFR-10, D27, D21) | axe `aria-required-children` (critical): the Documents / Rules / Identity Attributes `tablist` holds buttons without role `tab`. | **Build bug.** |

### 3.3 Fuzz findings (9, 0 server errors)

All are ST202 "schema-valid request rejected" with status 400. One more failure (sort names an unknown property) is explained by D5 in the known list.

| Operation | Server answer | Class |
|---|---|---|
| POST `/onboardingProcedureTemplates` | Unknown participant type id | **Decision the fuzz list misses:** D5 (an unknown id inside a body answers 400) and D33. The OpenAPI cannot say which uuids exist. |
| PUT `/onboardingProcedureTemplates/{id}` | Unknown participant type id | Same as above. |
| PUT `/onboardingProcedureTemplates/{id}/identityAttributes` | Unknown identity attribute code | **Decision the fuzz list misses:** D17 and D73 (codes checked against the SAP catalogue, else 400). |
| POST `.../validationRules` | 'validTo' must be after validSince | **Spec gap.** D8 and D24 define the interval but not the order check. The build's 400 is reasonable but not decided (R-032). |
| PUT `.../validationRules` (bulk) | 'content[0].eidasAttribute.id' is required | **Contract problem.** `EidasValidationRuleChild` requires `eidasAttribute`, but the referenced schema does not require its `id`. The build needs the id to resolve the attribute (D24). |
| PUT `.../validationRules/{validationRuleId}` | 'eidasAttribute.id' is required | Same contract problem. |
| PUT `/mimeTypes/{mimeTypeId}` | 'id' must equal the mimeTypeId of the path | **Spec gap** and contract problem. `MimeType.id` is not readOnly in the decided OpenAPI, and D31 does not say what a PUT does when the body id differs from the path (R-031). |
| GET `/mimeTypes` | Query parameter 'page' must be an integer | **Contract problem plus a small build bug.** `page` is `type: integer` with no format or maximum, so very large integers are schema-valid. The build cannot parse them and gives a misleading message, where D64 asks for an empty page (R-034). |
| Stateful tests | 'description' must not contain NUL characters | **Spec gap.** The build refuses NUL in every string (B14, because PostgreSQL text cannot hold NUL). No decision or contract pattern covers it (R-033). |

**Disagreement:** `QUALITY.md` reports the build's own Schemathesis 4.34.4 run as "all phases pass". The independent run in step 70 finds the 10 ST202 failures above. Both agree on 0 server errors.

## 4. Traceability

- **Live criteria with a passing scenario:**
  - 447 of 495 (90%) have at least one passing scenario.
  - 446 (90%) have all scenarios passing.
- **Live criteria with a scenario at all:** 478 of 495 (97%).
- **Live criteria with code according to the build:** the build's `TRACEABILITY.md` traces decisions, not criteria, so a criterion-level share cannot be read from it.
  - At decision level, 71 of 76 decisions name the code that builds them.
  - The other five are D2, D19, D74, D76 (not built) and E4 (nothing to build).
  - D20, D29, D55, D58 and D72 are checked only by hand or by "log lines seen".
  - D70 compensation is checked "by code review".
- **The 17 live criteria with nothing** (no scenario), with the reason from `COVERAGE.md`:
  - **A decision overrides the criterion.** These are candidates to retire in the ids, as R-023 did in run 1:
    - SIMPL-5190/AC8 (D31, D11)
    - SIMPL-5193/AC4 and AC6 (D11, D31, D65: upload mimeType is readOnly)
    - SIMPL-19832/AC2 (D20 recipients)
    - SIMPL-23307/AC2 (D14 ignores the template id)
  - **A 500 cannot be induced from outside:** SIMPL-5190/AC9, SIMPL-23296/AC3.
  - **Needs two replicas, an induced job failure or a restart hook:** SIMPL-6248/AC4, AC5, SIMPL-10115/AC3, AC4, SIMPL-12206/AC1, AC2, AC3.
  - **Deployment documentation, not behaviour:** SIMPL-20251/AC7, SIMPL-20519/AC6, SIMPL-20637/AC5.

## 5. Quality of the build

### Quality targets (NFR-13)

| Id | Target | Measured | Verdict |
|---|---|---|---|
| Q1 | p95: reads 300 ms, writes 500 ms, dependency calls 1,500 ms, 10 MiB upload 3 s; errors below 0.1%; 10,000 requests in the store | No `load.json`. The load step ran 0 s, and `RUN.json` gives no reason. The suite has `load/locustfile.py` and `load/seed.py`. The build did not build its own seed (B15), but D76 puts the seed in the suite. | **Not measured** |
| Q2 | 20 rps for 10 min on one replica, 40 rps on two | As Q1. | **Not measured** |
| Q3 | Body 15 MiB, document 10 MiB, page 100, limits of D16, 10 requests per applicant, 20 submits; pools; container limits 1 vCPU and 1 GiB | All 5 Q3 scenarios pass (413s, page size, D15 limits). 70c: only the three backend containers have limits, and four job queries are unbounded (NFR-05). | **Partly met** |
| Q4 | 99.5% availability, RTO 4 h, RPO 24 h, daily dump kept 30 days off host, restore tested | The build tested backup and restore: 5 requests back, document checksum equal. There is no schedule, no retention and no off-host copy (70c NFR-06). Step 70 has no restore evidence of its own. | **Partly met** |
| Q5 | 50 concurrent users, 20 rps peak, stateless, job lock across replicas | ShedLock and a stateless design are in place. No two-replica run and no load run. | **Not measured** |
| Q6 | Line coverage at least 80%; mutation score at least 60% on domain logic; no HIGH static findings; complexity at most 10; methods at most 50 lines | Lines 83.6%, instructions 84.2%, branches 59.6% (`jacoco.csv`, 68 tests). Mutation score and static analysis not measured. 70c counts 5 methods over 50 lines (`RuleService.parse` is 72), which `QUALITY.md` does not mention. | **Partly met:** coverage met, the method limit not met, the rest not measured |
| Q7 | Graceful shutdown within 20 s; stuck evaluation recovered; no half-done job change | 70c MACH-09 finds a graceful 20 s shutdown configured. Stuck recovery is not tested (SIMPL-12206 uncovered). 70c finds `Jobs.retainOne` not atomic (OWT-A10). | **Not measured.** The design is partly against the target. |
| Q8 | JSON logs with trace id; metrics per operation; job metrics | The metrics scenario (`cross_cutting.feature:245`) passes. 70c MSV-09 and MSV-10 are met. The log trace-id scenarios were skipped (no `LOG_COMMAND`). The D30 failure is a test bug. | **Partly measured, no counter-evidence** |

### Reuse

- `REUSE.md` uses Keycloak, PostgreSQL, Spring Security with Nimbus, EU DSS, ShedLock, Resilience4j and Spring mail.
- It gives reasons for not using simpl-http-client, participant-common and participant-fe-components: they are reachable only in programme repositories. U1 deviates from E7 for the same reason.
- **70c verdicts on the `REUSE-` rules:**
  - Met: REUSE-01, 03, 04, 05, 06, 09.
  - **REUSE-02 partly met:** PEM is split by hand, and document ids are stored as a comma-joined column matched with `LIKE`.
  - **REUSE-07 partly met:** `REUSE.md` leaves out the own builds. These are `ApiRoutes`/`RouteAuthorization`, `Body` (instead of Bean Validation or an OpenAPI validator), `KeycloakAdminClient` (instead of keycloak-admin-client), `Paging`, the PEM parser and the id-list column.
  - 70c also rejects "defence in depth (UI guard)": a client-side route guard is not a security layer.

### Main 70c findings and disagreements

1. **Least privilege (ARCH-30 not met, OWT-A04 and OWT-A02 partly met).**
   - The backend connects as the PostgreSQL superuser.
   - The Keycloak service account has realm-wide `manage-users` (B1, against D72).
   - The management port is unauthenticated and published on host port 8397.
   - `QUALITY.md` names only the Keycloak point.
2. **Contract and model drift (DATA-26, DATA-27 not met; MACH-03 partly met).** `eidasSignatureVerified` (B3) is in the responses but in neither the decided OpenAPI nor the CDM. The build calls it harmless because it is additive.
3. **Unbounded work (NFR-05).** `findExpired`, `findStuck`, `findRetentionCandidates` and `accountDeletions.findAll()` have no limit. Five of the eight containers have no resource limits.
4. **Half-done changes (OWT-A10).**
   - A failed compensation leaves only an ERROR log line. That matches D17 as decided, but it is not durable.
   - The retention job deletes the Keycloak user and then the request row as separate steps.
   - Neither path is tested.
5. **No guideline enforcement (OPS-37, CODE-55 not met; CODE-54 partly met).** There is no formatter, linter or pipeline for Java or Vue.

Where 70c agrees with the build:
- JSON handling and the eIDAS check with DSS are sound.
- Resilience matches D23.
- Error handling is uniform (CODE-34, 35, 36).

### Own tests

- 68 tests: 51 unit and 17 integration, on Testcontainers PostgreSQL and WireMock over https.
- Lines 83.6%, branches 59.6%.
- Mutation score not measured.
- No UI unit tests.

### Deviations from the rules

**From `DEVIATIONS.md`:**
- **B1:** Keycloak rights wider than D72 (ARCH-30, OWT-A04).
- **B3:** a response field outside the contract (DATA-26, DATA-27, MACH-03).
- **U1:** participant-fe-components not used (E7, REUSE-05).
- **B15:** the load seed not built by the build (D76).
- B2 and B4 to B17 are assumptions where the sources are open.

**Further not met in 70c:**
- CODE-11: services depend on concrete classes.
- CODE-21: Logback rather than the Log4J wrapper, as D56 decided.
- CODE-33.
- CODE-45 and SEC-12: no gateway, by E2.
- CODE-55 and OPS-37.
- ARCH-22.
- ARCH-27: no events, by D20.
- OPS-29: no chart.
- DATA-02, 03 and 17 to 25: no logical or physical data model.

**Upstream contract defects (70c):** API-02, API-22, API-49 and API-54 are not met in the decided OpenAPI.

### Scan results

| Target (step 70 Trivy) | CRITICAL | HIGH | Build's `SECURITY-SCAN.md` |
|---|---|---|---|
| deps (filesystem) | 0 | 0 | 2 before (test private keys), removed |
| onboarding-be 1.7.2 | 0 | 0 | 0 before |
| onboarding-ui 1.0.0 | 0 | 0 | 6 fixed (nginx 1.30.8, apk upgrade) |
| postgres-16 | 0 | 0 | 40 fixed (thin layer) |
| mailpit-1.34.1 | 0 | 0 | 7 fixed |
| wiremock-3.13.2 | 0 | 0 | 30 fixed |
| keycloak 26.8.2 (also listed under its digest `sha256-61a6...`) | 0 | **5** | 5 accepted: CVE-2026-91403 (JDK, no fix), three sqlite CVEs and one guava CVE bundled in the image. The image is ubi-micro, so there is no layer fix. |

The independent scan matches the build's claim: 90 findings went down to 5, all 5 are accepted with reasons, and there are 0 CRITICAL.

## 6. New spec gaps

Steps 20 to 30 did not raise these questions. Run 1 used R-001 to R-025, so these start at R-026.

1. **R-026 Comment author (SIMPL-5152/AC6, SIMPL-4655/AC4, SIMPL-4690/AC4, D25).** Is `author` the Keycloak username, as the criterion says, or the display name, as the story examples show? The contract has one `author` string.
2. **R-027 Composite depth (D8, SIMPL-8500/AC10).** Do leaf rules count as a level in "nesting depth at most 3"? Is the top composite level 1? Step 45 raised this as Q4, and no answer is recorded.
3. **R-028 Identity attribute catalogue for the UI (SIMPL-8227/AC3, AC4, SIMPL-8228/AC2 to AC4, D17, D73).** Where does the UI get the predefined identity attributes? Options: a new onboarding operation that proxies the Security Attributes Provider, or a direct call to it through the gateway. The decided contract has neither.
4. **R-029 "No longer valid" attribute at approval (SIMPL-8228/AC7, D73).** Must the UI warn before approval, or is the API's 400 enough?
5. **R-030 Changing a document template's type on PUT (D21, SIMPL-20532/AC5).** Confirm that a non-null type different from the stored type answers 400 "cannot be updated". D21 covers only `null`.
6. **R-031 Body id against path id on PUT (`/mimeTypes/{id}` and similar, D31).** Ignore the body id, or answer 400 when they differ? Should `id` be marked readOnly in the decided OpenAPI, as the D31 owner question proposes?
7. **R-032 Validity interval order (D8, D24).** Does `validTo` before or equal to `validSince` answer 400?
8. **R-033 NUL and control characters in text fields (D31, D25).** Refuse them with 400 (the build's B14), and add a pattern to the contract?
9. **R-034 Page number upper bound (D16, D64).** What is the maximum `page`? A value beyond the integer range should get the D64 empty page or a clear 400, not "must be an integer". Add `format` or `maximum` to the contract.
10. **R-035 Contract constraints the decisions imply.** Should the decided OpenAPI require `eidasAttribute.id` on eIDAS rules (D24)? Should it state that ids in bodies must exist (D5, D33, D73)? Until then, the fuzz known list must name D5, D17, D24 and D73.
11. **R-036 `eidasSignatureVerified` (B3, D69).** Add it to the decided OpenAPI and the CDM, or remove it?
12. **R-037 Least privilege in the stack (D72, E1, E3).** D72's scoped Keycloak rights could not be imported on Keycloak 26.8 (B1). Accept realm-wide `manage-users` in the test stack, or require fine-grained permissions in the realm import? Also decide on a non-superuser database role, and whether the management port may be published.
13. **R-038 Retention job order and atomicity (D13).** Mark the request, delete the account, then delete the row, with a resumable marker? Or another order?
14. **R-039 Backup scope in a factory build (Q4).** Must the build deliver the daily schedule, the 30-day retention and off-host storage, or is a tested restore enough?
15. **R-040 Personal data in logs (D29).** `actorUsername` can be an e-mail address in Keycloak, and DSS exception messages can carry certificate subjects. May they be logged?
16. **R-041 Tampered eIDAS document in the stub (D69, E6).** How does a test select the tampered document that the Tier 1 stub serves? `eidas.feature:293` (SIMPL-20623/AC5) stays @wip until this is answered.
17. **R-042 Test controls in the build profile (E6).** Must the stack give the suite a log reader (`LOG_COMMAND`) and Keycloak admin credentials? Without them, 13 scenarios (D13, D29, D58, D72) never run.
18. **R-043 Open step 45 questions, unanswered:**
    - Must the submit response show EVALUATING (D7, D9)?
    - Where does the description of a requested document live (D10, D11)?
    - Does HTML escaping cover the mail subject (D20)?
    - Is Users and Roles asked for callers who already hold APPLICANT (D14)?
    - May the SAP catalogue be cached (D73, D23)?
    - What precision do the timestamps have?
19. **R-044 UI items from step 60:**
    - Is SIMPL-5698/AC5 retired, given SIMPL-24286/AC2 and D14?
    - Which accessible state marks the selected rule in SIMPL-8500/AC4?
    - Should the test realm enable terms and conditions (SIMPL-22684/AC4)?
    - Where is the UI deployment documentation that SIMPL-20250/AC9 and SIMPL-20516/AC5 read?
20. **R-045 Criteria a decision overrides.** Mark SIMPL-5190/AC8, SIMPL-5193/AC4, AC6, SIMPL-19832/AC2 and SIMPL-23307/AC2 as retired in the ids, so verification stops counting them as live.

## 7. Compared with earlier runs

Run 1 (2 Dec 2026) and its test-fix addendum (`runs/run1-testfix`):

| Measure | Run 1 | Run 1 after test fixes | Run 2 |
|---|---|---|---|
| All scenarios passed | 629 of 798 (79%) | 653 of 798 (82%) | **760 of 802 (95%)** |
| API and store-down | 513 of 552 (93%) | 537 of 552 (97%) | **527 of 549 (96%)**, 98.9% of those run |
| UI | 116 of 246 (47%) | not rerun | **233 of 253 (92%)** |
| Live criteria all passing | 298 of 567 (53%) | n/a | **446 of 495 (90%)** |
| Live criteria with a scenario | 463 of 567 (82%) | n/a | **478 of 495 (97%)** |
| Decisions all passing | 10 of 51 | n/a | **40 of 76** |
| Fuzz findings (server errors) | 46 (0) | n/a | **9 (0)** |
| HIGH / CRITICAL after fixes | 5 / 0 (Keycloak) | n/a | 5 / 0 (Keycloak) |
| 70c MUST met / partly / not met | 24 / 19 / 5 | n/a | 18 / 26 / 4 |
| Q1 and Q2 | measured, failed on error rate (1.0%) | n/a | **not measured** |
| Q6 | met (lines 88.4%, mutation 91.2%) | n/a | partly (lines 83.6%, mutation not measured) |
| Recorded agent cost | 37.21 USD | n/a | 90.20 USD |

**What changed:**
- **The run 1 questions worked.** R-001 to R-025 became D52 to D76, and the scenarios on them pass: bulk PUT (D52), 405 (D62), unique MIME values (D63), pages past the end (D64), the landing route (D67), the runtime eIDAS switch (D68) and the mail outbox (D71). The UI gain comes mostly from D66 and D67 deciding the start page and landing.
- **The run 1 lessons held.** Every `{RID}` placeholder resolves, and JSON null bodies are sent as null. The two test bugs this run are new: they come from assuming the WireMock journal order.
- **Some things got worse.**
  - No load test ran, where run 1 measured and failed Q1 and Q2.
  - Mutation score was not measured.
  - 70c found fewer MUST rules fully met. Some of that is stricter review: 70c now also checks the contract and the CDM.
  - The agent cost more than doubled. Most of the increase is the larger build (55% of run 2's cost is write_code plus fix_45b).
- **Unchanged:** the 5 Keycloak HIGH findings, and the open questions on Keycloak rights (run 1 R-021, now R-037) and saga compensation durability (run 1 R-019, now D70 built, not yet proven by a passing test).
