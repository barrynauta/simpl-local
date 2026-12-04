# Final report: Simpl-Open Onboarding, run 1 (2 Dec 2026)

## 1. In short

- **What was built:** the Onboarding component. The backend is Spring Boot 4.1.3 on Java 21. The stack adds PostgreSQL 16, Keycloak 26.8.2, Mailpit, WireMock stubs for the five dependencies, and a Vue 3 UI behind nginx. It was built from decisions D1 to D36, E1 to E7 and Q1 to Q8 (engine cab0c12, 405 rules). The build picked up a partial earlier attempt in `work/`, kept the domain and persistence code, and finished the rest.
- **Score:** 629 of 798 scenarios passed (79%). 163 failed and 6 were skipped.
  - **API and store-down:** 513 of 552 passed (93%). 24 of the 33 API failures are test bugs: three step definitions do not resolve the `{RID}` placeholder, and one harness function drops a JSON `null` body. 6 are build bugs. 3 come from a spec gap that step 45 had already flagged.
  - **UI:** 116 of 246 passed (47%). The build itself marks 41 of the 130 UI failures "Not built" in TRACEABILITY.md. The other 89 are screens that exist but differ from the criteria.
- **Criteria:** 298 of 567 live criteria (53%) have all their scenarios passing, and 463 (82%) have a scenario. 70 of the 104 criteria with no scenario are retired or out of scope under D2, D3 or D18, but the verifier's list still counts them as live.
- **Decisions:** 38 of 51 have a scenario. Only 10 have every scenario passing: D4, D18, D20, D22, D26, D28, D31, D33, D36 and E5.
- **Quality targets:** read and write latencies are far under the Q1 limits. Q1 and Q2 still fail on the error rate: 1.0% in the 10-minute mix against a 0.1% target. The errors are 409 answers on concurrent comments and uploads to the same request. Q8 fails because business log lines carry no trace id. Q6 is met (line coverage 88.4%, mutation score 91.2%).
- **Fuzzing:** 0 server errors, 46 findings. 3 are a small build bug (an Allow header that lists undeclared methods). The other 43 come from an OpenAPI that does not yet carry the D5, D12, D16 and D36 behaviour, plus a fuzz known-list that is empty.
- **Scans:** 0 CRITICAL anywhere. 5 HIGH remain, all in the reused Keycloak image, and SECURITY-SCAN.md accepts each one with a reason.
- **Design review (70c):** of 52 MUST rules, 24 are met, 19 partly met, 5 not met and 4 not applicable. The main findings are an approval saga that can leave an orphaned participant, e-mail held only in memory, a hand-built token cache, an open management port and an unsigned eIDAS document that drives automatic approval.
- **What it means:** the backend behaviour is close to the decisions. Once the test bugs are fixed, the API has 6 build defects and 3 open questions. The UI is the weak part: about half the UI criteria fail, mostly missing editors, confirmations and fixed texts. Before the next run, the suite needs its placeholder fixes, and the owners need to answer the open questions in section 6.
- **Effort:** about 3 h 45 min wall clock from the write step to this report (the UI step alone took 2 h 21 min), and 37.21 USD of recorded agent cost. The write step hit the monthly spend limit during `write_tests` and recorded it as an error. The run then continued.

## 2. Results

### Scenarios per feature: API and store-down

| Feature | Passed | Failed | Skipped |
|---|---|---|---|
| Conventions that hold for every operation | 169 | 0 | 0 |
| Onboarding procedure templates | 23 | **20** | 0 |
| Managed MIME types | 16 | 0 | 0 |
| Validation rules on onboarding procedure templates | 42 | **2** | 0 |
| Creating an onboarding request | 24 | **1** | 2 |
| Reading and listing onboarding requests | 25 | 0 | 0 |
| Documents and comments | 46 | **5** | 0 |
| Request lifecycle: submit, approve, reject and revision | 31 | 0 | 0 |
| Rule evaluation on submit | 30 | 0 | 0 |
| Identity attributes of an onboarding request | 11 | 0 | 0 |
| Updating an onboarding request (PATCH) | 26 | 0 | 0 |
| Deleting onboarding requests and applicant accounts | 13 | 0 | 1 |
| eIDAS documents and eIDAS rules | 14 | **3** | 0 |
| E-mail notifications | 11 | 0 | 0 |
| Business logs | 10 | **2** | 1 |
| Failing and slow dependencies | 9 | 0 | 0 |
| Limits per applicant and per request | 1 | 0 | 1 |
| Health and metrics on the management port | 5 | 0 | 0 |
| The store is down (store-down stack) | 7 | 0 | 1 |
| **Subtotal** | **513** | **33** | **6** |

The 6 skipped scenarios did not reach a verdict:
- `04_create_request.feature:25` (a user without roles gets APPLICANT)
- `04:180` (Users and Roles failing during creation)
- `11_deletion.feature:86` (DELETE /user)
- `14_business_logs.feature:48` (account deletion log)
- `16_limits.feature:9` (eleventh request)
- `store_down.feature:36` (readiness while the store is down)

### Scenarios per feature: UI (step 60), grouped by area

| Area | UI features | Passed | Failed |
|---|---|---|---|
| Template and rule administration (T2IAA_M): SIMPL-4746, 4747, 7923, 8227, 8500, 8887, 9746, 10511, 18234, 18911, 20250, 20516, 20517 | 13 | 13 | **56** |
| NOTARY dashboard and request handling: SIMPL-246, 255, 271 to 278, 4649, 4652, 4655, 4697, 6283, 8226, 8228, 13256, 21599, 24268, 31016, 31019 | 22 | 45 | **33** |
| Applicant flows: SIMPL-256, 259 to 266, 4637, 4650, 4653, 4690, 4699, 5698, 6284, 13257, 18329, 20243, 21608, 22676, 22684, 23302, 23304, 24286, 31018, 31308, 31476 | 26 | 50 | **38** |
| Accessibility of the main pages (WCAG 2.1 AA, NFR-10) | 1 | 8 | **3** |
| **Subtotal** | | **116** | **130** |

These UI features fully failed: SIMPL-4747 (0 of 7), SIMPL-8500 (0 of 12), SIMPL-20250 (0 of 7), SIMPL-20516 (0 of 3), SIMPL-8227 (0 of 5), SIMPL-275 (0 of 4), SIMPL-31308 (0 of 2), SIMPL-256, SIMPL-20517, SIMPL-21599 and SIMPL-24286.

These fully passed: SIMPL-259, 260, 261, 263, 264, 266, 272, 273, 274, 276, 277, 4649, 4652, 4653, 4699, 18329, 18911, 24268, 31016 and 31476.

### Scenarios per tag kind

A scenario counts once per kind it carries.

| Tag kind | Passed | Failed | Skipped |
|---|---|---|---|
| criterion (`@AC_`) | 412 | 150 | 2 |
| decision D | 628 | 163 | 6 |
| decision E | 18 | 0 | 3 |
| decision Q | 5 | 1 | 1 |
| rule | 307 | 18 | 3 |
| negative | 344 | 19 | 2 |
| ui (includes a11y) | 116 | 130 | 0 |
| a11y | 8 | 3 | 0 |
| store-down | 7 | 0 | 1 |

These rules have failing scenarios:
- BLG-req-valid (76 of 86 pass)
- NFR-04 (11 of 15)
- NFR-10 (8 of 11)
- MSV-07 (2 of 4)
- NFR-08 (1 of 3)
- OWA-API8 (25 of 28)
- BLG-trace-w3c (1 of 2)
- OWT-A09 (7 of 8)

The other 31 tested rules pass every scenario, including OWA-API3 (92), BLG-err-problem (80), OWASP-02 (84), OWT-A05 (82), OWT-A07 (49) and SEC-05 (49).

### Criteria

| Measure | Count | Share of 567 live |
|---|---|---|
| With a scenario | 463 | 82% |
| With all scenarios passing | 298 | 53% |
| With at least one failing scenario | 162 | 29% |
| With no scenario | 104 | 18% |

COVERAGE.md reports 483 criteria with a scenario. The 20-criterion difference is the @manual and @wip scenarios, which the verifier does not count because they produced no result.

### Decisions

| Measure | Count |
|---|---|
| With a scenario | 38 of 51 |
| All scenarios passing | 10 of 51: D4, D18, D20, D22, D26, D28, D31, D33, D36, E5 |
| No failure, but a skipped scenario | D15, D23, E1, E6, Q3 |
| No scenario | D2, D19, D32, E2, E3, E4, E7, Q1, Q2, Q4, Q5, Q6, Q7 (COVERAGE.md gives a reason for each; Q1, Q2 and Q5 are covered by the load test; Q7 has only @wip scenarios) |

These decisions carry the most failures:
- D8: 30 of 90 fail (mostly the missing rule editor in the UI)
- D21: 27 of 59 (19 are the `{RID}` test bug)
- D24: 21 of 45
- D14: 19 of 57
- D17: 16 of 35
- D10, D11, D13: 9 each
- D5: 9 of 227

## 3. Failures

### 3.1 API scenarios (33)

**Test bugs (24): the suite is wrong, the build is right or untested.**

| Scenarios | Cause |
|---|---|
| `01_templates.feature` lines 33, 51, 52, 55, 80, 103, 115, 147, 182, 199, 213, 239, 240, 374, 398, 399, 400, 401, 404 (19 scenarios, D21, D17, D12, D16; criteria SIMPL-5114/AC1, AC2, AC3, AC5, SIMPL-8410/AC2, AC3, SIMPL-9745/AC2, AC3, SIMPL-18235/AC3, AC5, SIMPL-20532/AC2 to AC7, SIMPL-24290/AC1, SIMPL-7928/AC2 to AC4, SIMPL-20532/AC4) | The setup step "the free participant type has a template with the document ..." (`setup_steps.py:105`) does not call `resolve()`. It sends the name with a literal `{RID}`, and the build correctly answers 400 because braces break the name pattern. None of these scenarios reached its own assertion, so their real outcome is unknown. |
| "The applicant uploads a PDF into a document slot" and "The applicant replaces an uploaded document" (`06:11`, `06:19`; SIMPL-5193/AC1, AC2, AC4, AC9, AC10) | The step "the document ... has the file name ..." (`domain_steps.py:286`) compares with the unresolved `statutes-{RID}.pdf`. The build stored `statutes-64274a56.pdf`, which is correct. |
| "After a revision request the applicant fills the requested slot" (`06:174`, D10, D11) | The upload step looks up the slot "Bank statement {RID}" without resolving it. The request has "Bank statement a36852d8". |
| "An invalid additional document request answers 400 and adds nothing: null body" (`06:195`, SIMPL-5190) | The harness turns the JSON body `null` into "no body", so it sends no body and no content type. The build answers 415 unsupportedMediaType, which D5 puts before the 400 check. The scenario never sent what it describes. |
| "An organisation name longer than 255 characters answers 400" (`04:133`, D14, D16) | The main check passed: the build answered 400. The follow-up "nothing stored" step lists requests filtered by the same over-long organisation, and the build correctly refuses that filter with 400. |

**Build bugs (6): the build differs from a decision or a criterion.**

| Scenario | Decision or criterion | Cause |
|---|---|---|
| "An invalid template body answers 400 and stores nothing: unknown identity attribute" (`01:339`) | D5 step 6, D21, D17 | POST of a template with the identity attribute code `NO_SUCH_CODE_...` answers 201 and stores the template. D5 answers an unknown value inside the body with 400. |
| "The T2IAA_M replaces the whole rule list with a bulk PUT" (`03:211`) | D8, SIMPL-24263/AC2 | The build keeps rules that the bulk PUT leaves out. BUILD-LOG G2 records this as the build's own choice, because no decision says what happens to rules left out. The criterion SIMPL-24263/AC2 implies replacement. Step 45 raised the question (SR-05, question 1), and the test writer kept this scenario as SIMPL-24263/AC2 has it. This is a build bug against the criterion, with the open question in R-001. |
| "A bulk PUT that leaves out a used rule deletes it, the request keeps its snapshot" (`03:251`) | SIMPL-24263/AC2, D8 | Same cause as above. |
| "An upload that sends an invalid mime type answers 400 and stores nothing" (`06:69`) | D11, D5 step 6 | The body sends `mimeType` as a string where the schema wants an object. The build answers 200 and ignores the field, which contradicts its own claim of strict JSON parsing (REUSE.md). |
| "Creating a request logs onboarding_request_created with the D29 fields" (`14:9`) | D29, D30, Q8, OWT-A09, MSV-07, NFR-08 | The business log line has no `traceId`. `JsonLineFormatter` writes `traceId` only when the logging context holds one, and at the point where business events are logged it does not. |
| "The trace id of the traceparent header is written to the business log" (`14:100`) | D30, BLG-trace-w3c | Same cause: the trace id from `traceparent` does not reach the business log line. |

**Spec gap (3): the decision is ambiguous.**

| Scenarios | What happened | Question for the owner |
|---|---|---|
| "Reading attributes before any fetch answers 400" for eidas1 and for notary1 (`12:55`, `12:56`), and "Reading eIDAS attributes of a document that is not of type EIDAS answers 400" (`12:59`); SIMPL-20596/AC3, AC4, AC6, D24, D5 | The build answers 400 invalidInput. The suite expects 400 preconditionNotMet. Step 45 flagged this (SR-29, question 9). The test writer chose preconditionNotMet from D5 step 9 and kept the scenarios. No decision names the type. | Which problem type applies: preconditionNotMet or invalidInput? (R-002) |

### 3.2 UI scenarios (130)

Step 45 did not review the UI scenarios, because they were skipped until step 60. It only checked them by search. The test writer classed every remaining UI failure as "build differs from spec or decision" after fixing 11 kinds of its own bugs in step 60, including 32 scenarios that used the wrong user. Nobody else has reviewed the UI checks independently. TRACEABILITY.md shows which failures the build declared:

| Group (UI-RESULTS) | Failures | Criteria | Cause |
|---|---|---|---|
| Rules page has no rule editor | 33 | SIMPL-7923/AC1, AC3 to AC8; SIMPL-10511/AC1, AC3 to AC8; SIMPL-8500/AC1 to AC12; SIMPL-20250/AC1 to AC7 (D8, D24) | Build: rule editing, composite rules and eIDAS rules exist in the API only (TRACEABILITY "Not built" for most, BUILD-LOG "no screens for composite rules"). |
| No confirmation prompt before approve, reject, revision, submit or delete | 20 | SIMPL-278/AC2 to AC4, SIMPL-4697/AC4, AC5, SIMPL-6283/AC2 to AC4, SIMPL-6284/AC2, SIMPL-4650/AC5, SIMPL-5698/AC4, SIMPL-8228/AC6, AC7, SIMPL-31018/AC3 to AC5, SIMPL-31019/AC3 to AC6 | Build: not built (declared for SIMPL-278, 6283, 6284, 8228). SIMPL-4697/AC5 is marked retired in TRACEABILITY.md but still has a failing scenario. |
| Templates are a table, not tabs per participant type | 11 | SIMPL-4746/AC1, AC2, AC5; SIMPL-4747/AC1 to AC7; SIMPL-9746/AC1 (D21) | Build differs from the criteria: one table, no 'Define Onboarding Procedure' button. |
| Identity attributes are a text field | 9 | SIMPL-8227/AC1 to AC5; SIMPL-8228/AC2 to AC5 (D17) | Build: no tab, no pop-up, codes are typed (partly declared). |
| No public start page or login button | 8 | SIMPL-246/AC1, SIMPL-255/AC1, SIMPL-22684/AC1 to AC3, SIMPL-23304/AC1, SIMPL-22676/AC1, AC2 (D3, D14) | Build sends visitors straight to Keycloak. The build retired the related info page SIMPL-256 under D2 but not these criteria. This is a spec gap (R-015). |
| Template page has no Documents editor | 7 | SIMPL-18234/AC5, SIMPL-20516/AC1 to AC3, SIMPL-20517/AC1, SIMPL-8887/AC1, AC2 (D21, D24) | Build differs. |
| eIDAS buttons have other labels | 7 | SIMPL-20243/AC2 to AC7, SIMPL-21599/AC1 (D24) | Build shows 'Fetch eIDAS attributes' instead of the quoted texts. |
| Landing route after login | 6 | SIMPL-21608/AC4, SIMPL-22684/AC6, AC7, SIMPL-23302/AC1, SIMPL-23304/AC3, AC4 (D14, D15) | The build always lands on the request list, and marks SIMPL-22684/AC5 "implemented as decided" under D3 and D15. The criteria want the creation form or the request detail. This is a spec gap (R-016). |
| Creation form | 6 | SIMPL-24286/AC2, SIMPL-256/AC1, SIMPL-5698/AC1, AC5, SIMPL-31308/AC1, AC2 (D14, D33) | Build offers all four participant types whatever the templates, shows no procedure summary or tooltip, and enables the button early. SIMPL-256/AC1 is retired in TRACEABILITY.md, yet its scenario still runs. |
| Request list | 5 | SIMPL-275/AC1 to AC4, SIMPL-22676/AC3 (D34) | Build: no sort controls (declared not built), no Actions column. |
| Hints for additional documents | 3 | SIMPL-13256/AC1, AC2, SIMPL-13257/AC1 (D10) | Declared not built. |
| Comments above the box, not below | 3 | SIMPL-4637/AC5, SIMPL-4655/AC3, SIMPL-4690/AC3 (D25) | Build differs. |
| Upload screen | 3 | SIMPL-4650/AC3, AC4, AC6 (D11) | No MIME limit on the picker, no upload date, server text instead of 'Error uploading file, try again'. |
| Buttons hidden instead of disabled | 3 | SIMPL-31018/AC2, SIMPL-31019/AC2, SIMPL-6283/AC5 | Build differs. |
| 'Retry Failed Rules' shown without a FAULT | 2 | SIMPL-8226/AC2, AC3 (D8) | Build bug. |
| No access denied page | 1 | SIMPL-271/AC3 (D27) | Build bug. |
| WCAG 2.1 AA | 3 | NFR-10, D27: pages "NOTARY request detail", "onboarding procedure template", "validation rules" | Critical `label` and `select-name` violations: inputs and selects without accessible names (for example `select[data-testid="timeframe-unit"]`). DEVIATIONS.md lists NFR-10 as not audited. |

### 3.3 Fuzz findings (46, 0 server errors)

`fuzz-known.yaml` explained none of them. Every finding falls in one of the groups below.

| Group | Findings | Operations | Cause |
|---|---|---|---|
| Undocumented 415 | 8 | POST and PUT on templates, validation rules (single and bulk), mime types, template identity attributes | **Decision the fuzz list misses.** D5 answers a wrong media type with 415. The OpenAPI does not list it. |
| Undocumented 404 | 10 | GET, PUT and DELETE on templates, rules, identity attributes and mime types with an unknown id; GET /user/onboardingData; the stateful run | **Decision the fuzz list misses.** D5 step 7 answers an unknown resource with 404. D36 makes the not-built GET /user/onboardingData answer 404. |
| Undocumented 400 | 16 | Invalid path or query parameters on 13 operations, `sort` validation on GET /mimeTypes and GET .../validationRules (D16), approve, reject, requestRevision and submit | **Decision the fuzz list misses** (D5, D16), and a **contract problem**: the OpenAPI does not list 400 on these operations. Several answers carry the generic detail "The request could not be processed", which does not say which check failed. |
| Undocumented 409 | 1 | DELETE /mimeTypes/{id} while in use | **Decision the fuzz list misses** (D5 resourceInUse). |
| Schema-valid request rejected | 8 | `expirationTimeframe` below 1 on POST and PUT of templates (D12); `page` and `size` bounds on GET /mimeTypes (D16); `validTo` after `validSince` on POST rules; `content` null on bulk PUT; mime type `value` pattern on POST /mimeTypes; PUT /mimeTypes/{id} body; blank `name` on PUT rule | **Contract problem in the OpenAPI.** The decisions or the build constrain fields the schema leaves open: no `minimum`, `maximum`, `pattern`, `minLength`, `nullable: false`, and no `readOnly` markers (D31, owner question 26). The cross-field `validTo` check cannot be written in the schema and belongs in the fuzz known-list. |
| Allow header lists undeclared methods | 3 | GET /mimeTypes/supported, GET /user/onboardingData, PATCH /onboardingStatus/{id} | **Build bug (minor).** The Allow header advertises DELETE, PATCH, POST and PUT on paths that declare one method. It comes from the explicit 405 mappings (BUILD-LOG G6, D36). |

The build's own fuzzing reported 0 failures on 93,551 cases. It ran only the `not_a_server_error` and `unsupported_method` checks. Both runs agree that no input causes a 5xx.

## 4. Traceability

| Measure | Of 567 live criteria | Of 493 criteria not retired or out of scope in the build's table |
|---|---|---|
| With a passing scenario (all scenarios pass) | 298 (53%) | 296 (60%) |
| With a scenario at all | 463 (82%) | 459 (93%) |
| With code, per TRACEABILITY.md (Implemented 190, Implemented as decided 131, UI only 125) | 446 (79%) | 446 (90%) |

TRACEABILITY.md marks the remaining criteria as follows: 47 Not built, 70 Retired (D2, D3 or a later story) and 4 Out of scope (D18, D35).

**Criteria with nothing (no scenario and no code): 74.**
- **Real gaps (4):** SIMPL-20250/AC8, AC9 and SIMPL-20516/AC4, AC5. The UI has no eIDAS feature switch (Not built), and the suite holds these as @manual because the stack runs only one configuration (E6, `ONBOARDING_EIDAS_ENABLED=true`).
- **Retired or out of scope by decision (70):** the build has no code and the suite has no scenario, but the verifier's id list still counts them as live:
  - SIMPL-256/AC2
  - SIMPL-1148/AC1 to AC3, SIMPL-1152/AC1 to AC3
  - SIMPL-2815/AC1 to AC5, SIMPL-3910/AC1 to AC6, SIMPL-15909/AC1 to AC3, SIMPL-18603/AC1 to AC5 (D3)
  - SIMPL-4637/AC2 (D18)
  - SIMPL-5123/AC1, AC3, SIMPL-5236/AC2, AC3
  - SIMPL-5691/AC1 to AC7, SIMPL-5693/AC1 to AC5, SIMPL-6275/AC1 to AC7
  - SIMPL-6620/AC1, SIMPL-18671/AC1 to AC4, SIMPL-20636/AC1 to AC6
  - SIMPL-21602/AC1 to AC5, SIMPL-21608/AC1, AC2, AC6, SIMPL-22686/AC3

  This is a gap in the ids, not in the build (R-023).

**Criteria with code but no scenario (30):** the build claims code but there is no automated scenario. Most are jobs and the eIDAS-disabled case, held as @wip or @manual:
- SIMPL-10115/AC1 to AC4, SIMPL-12206/AC1 to AC3, SIMPL-6248/AC4, AC5 (retention, stuck and lock jobs)
- SIMPL-20251/AC6, AC7, SIMPL-20519/AC4 to AC6, SIMPL-20637/AC4, AC5 (eIDAS off)
- SIMPL-24269/AC1, AC2, SIMPL-32181/AC1, AC2, SIMPL-19832/AC2, SIMPL-5190/AC9, SIMPL-23296/AC3
- SIMPL-4649/AC4, SIMPL-21608/AC3, AC5, SIMPL-22684/AC5, SIMPL-24262/AC1, SIMPL-24286/AC1, AC3

BUILD-LOG says several of these were only tested by hand (stuck job, job lock, eIDAS off, mail contents).

**Criteria the build marks "Not built" but with a passing scenario (3):** SIMPL-13256/AC3, SIMPL-22676/AC4, SIMPL-23304/AC2. These scenarios check an absence (no hint, no legacy redirect), so a missing feature passes them.

## 5. Quality of the build

### Quality targets (NFR-13)

| Target | What Q asks | Measured | Verdict |
|---|---|---|---|
| Q1 Response time | p95 per operation: reads 300 ms; writes 500 ms; create, approve and fetchEidasAttributes 1,500 ms; 10 MiB upload 3 s; error rate below 0.1%. Measured with 10,000 requests in the store and stubs at 100 ms. | Load test (step 70, stubs at 100 ms):<br>- p95: getOnboardingRequest 19 ms, search 22 ms, addComment 25 ms, uploadDocument 24 ms, submit 8 ms, delete 9 ms, create 140 ms, approve 230 ms, fetchEidasAttributes 130 ms, 10 MiB upload 190 ms.<br>- Errors: addComment 8.4%, uploadDocument 6.5%, fetchEidasAttributes 2.5%, 10 MiB upload 8.3% (all HTTP 409); reads 0%. | **Not met.** Every latency meets its target. The error rate fails on 4 of 10 operations. The 409s are very likely optimistic-lock conflicts: the load test sends concurrent writes to a few seeded requests, and the build maps `OptimisticLockingFailureException` to 409 invalidState ("changed at the same time"). The store held far fewer than 10,000 requests, because D15 limits each applicant to 10 (R-025). |
| Q2 Throughput | 20 requests per second for 10 minutes within Q1, on one replica; 40 per second on two replicas | 21.5 requests per second over 10 minutes (12,892 calls), error rate 1.0% | **Not met** within Q1 because of the error rate. Two replicas were not run. |
| Q3 Limits | Body 15 MiB, document 10 MiB, page size, D16 limits, 10 requests and 20 submits | 4 of 5 Q3 scenarios pass and 1 is skipped (`16_limits.feature:9`); fuzzing found 0 server errors | **Met** as far as tested. The eleventh-request limit is not proven in this run. |
| Q4 Availability, backup and restore | Daily dump kept 30 days, RPO 24 h, RTO 4 h, restore tested in step 70 | The build's own test: dump, drop and restore of 5 requests and 5 documents, counts matched. No restore test in step 70. Availability is not measurable in a build. | **Partly.** Restore is proven by the build only, on 5 rows. |
| Q5 Design load and scaling | 50 concurrent users, stateless, jobs under a lock | The load test ran 50 users. One replica only. | **Not measured** for scaling. The design is in place (70c NFR-12 met). |
| Q6 Maintainability | Line coverage 80%, mutation score 60% on the domain, no HIGH static findings, complexity 10, methods 50 lines | Line coverage 88.4% (2,956 of 3,345), branch coverage 65.3%, JaCoCo instructions 89%; PIT 91.2% on the domain (160 mutations); PMD 0 findings | **Met** (the build's own measurement; 70c confirms the claims match the code). |
| Q7 Recoverability and shutdown | Graceful shutdown in 20 s, stuck-job recovery, no half-done job run | Both scenarios are @wip. The build tested shutdown by restarts. | **Not measured** by the suite. 70c disagrees with "no half-done change" for approval (see below). |
| Q8 Observability | JSON logs with trace id, per-operation metrics, job metrics | Metrics scenario passes. Business log lines carry no trace id (2 failures). | **Not met.** QUALITY.md reports Q8 met, and 70c (MSV-09) reports "traceId appears in every line"; the suite shows otherwise for business events. |

### Reuse

REUSE.md has a row for every capability. It names the patterns it uses (REUSE-06). The build did not use `simpl-http-client` and `participant-fe-components` (E7), because neither was available to the build. 70c verdicts on REUSE:

| Rule | Verdict | Reason |
|---|---|---|
| REUSE-01 | partly | The client-credentials token fetch and cache in `KeycloakAdminClient.java:121-149` is hand-built. Spring Security OAuth2 Client does this. |
| REUSE-02 | partly | Date filters are parsed by string surgery, and a URI is rebuilt by concatenation. |
| REUSE-03 | met | Keycloak, PostgreSQL, Mailpit, Flyway, scheduler with advisory lock. |
| REUSE-04 | met | RFC 9457, OIDC, W3C traceparent. |
| REUSE-05 | partly | `participant-shared-code` is not addressed. |
| REUSE-06 | partly | "Transactional outbox light" is a wrong name for an in-memory queue. "Zero trust" does not match the open management port. |
| REUSE-07 | partly | REUSE.md misses the token cache, the hand-written mail retry loop and `participant-shared-code`. |
| REUSE-09 | met | Framework extension points only. |

### Main 70c findings and disagreements

- **Approval saga orphan (OWT-A10, ARCH-18):** the participant is created in the Identity Provider before the final transaction. A lost version race throws 409, and nothing undoes the participant (`ApprovalService.java:74-82`, `:109-117`). The non-idempotent `POST /participants` is retried as idempotent.
- **Mail in memory (MACH-06):** a queue of up to 1,000 mails is lost on restart. The retry loop resends to every recipient.
- **Exposure defaults (OWT-A02, OWT-A08, NFR-11):** the management port is unauthenticated and published on host port 8397. The firewall accepts any method. The eIDAS document is fetched over HTTP, parsed leniently and never signature-checked, yet it can drive automatic approval. The UI fixes the Keycloak URL and CSP at build time.
- **Undeclared deviations:** CODE-11, CODE-21, CODE-33, CODE-52, DATA-02, DATA-03, DATA-17 to DATA-25, ARCH-08, ARCH-27, ARCH-30, OWT-A02, NFR-11 and REUSE-05 are not met or only partly met, but DEVIATIONS.md does not list them.
- **70c finds met what the build declared not followed:** API-03.
- **Where 70c agrees with the build:** OWT-A04, OWT-A07 (rate limit), OPS-37, OPS-29, ARCH-22, DATA-26, DATA-27, and Q1 and Q2 not proven by the build.
- **Added by this report:** BUILD-LOG says "No load test was run". The factory ran one in step 70, and it did not meet Q1 or Q2 (see above).

### Deviations from the rules (DEVIATIONS.md)

- **Decisions overriding rules:**
  - BLG-evo-object, BLG-col-repres, BLG-hyp-links (D1, bare arrays and no links, as in the OpenAPI)
  - OWT-A07 (E2, rate limiting at the gateway)
  - OWT-A04 (E5, TLS outside; documents not encrypted at rest)
  - BLG-trc-header (D30)
  - API-01, DATA-26 to DATA-29 (D36 changes not written into the CDM and OpenAPI)
- **Decisions not implemented as written:**
  - E7 (HTTP client, UI library, OpenBao)
  - D4 (adds `methodNotAllowed`)
  - D36 (405 on other methods of not-built paths)
  - Q1, Q2 (no load test by the build)
- **Rules not followed:**
  - OWT-A03, OPS-05 to OPS-08, OPS-23 to OPS-26, OPS-33, OPS-35, OPS-37, OWASP-12 (no CI pipeline)
  - OPS-11, OPS-13, OPS-27 to OPS-30 (no Kubernetes or Helm)
  - OPS-12, ARCH-22, NFR-03
  - BLG-int-negot (English only)
  - NFR-10 (no WCAG audit; the suite now shows 3 pages failing)
  - CODE-39, API-03, API-42, OWT-A08
  - UX-01 (guidelines not available)

### Scan results

| Target | CRITICAL | HIGH | SECURITY-SCAN.md |
|---|---|---|---|
| Dependencies (Maven, npm) | 0 | 0 | 0 / 0 before and after |
| onboarding-be 1.7.2 | 0 | 0 | 0 / 0 |
| onboarding-ui 1.7.2 | 0 | 0 | 10 HIGH fixed by `apk upgrade` and a rebuild without cache |
| postgres 16-patched | 0 | 0 | 39 HIGH and 1 CRITICAL fixed in a thin image (`apk upgrade`, `gosu` removed) |
| wiremock 3.13.2-patched | 0 | 0 | 30 HIGH fixed (`apt-get upgrade`, `pebble` removed) |
| mailpit 1.34.1-patched | 0 | 0 | 60 HIGH fixed (v1.34.1 and `apk upgrade`) |
| keycloak 26.8.2 | 0 | **5** | Accepted with a reason: CVE-2026-91403 (OpenJDK, no fix published), CVE-2026-119373, -119379, -119586 (sqlite-libs, no package manager in ubi-micro), CVE-2026-102554 (guava inside the Keycloak distribution) |

The independent scan matches the build's own "after" state exactly.

## 6. New spec gaps

Steps 20 to 30 did not raise these questions. Some come from the build log (G1 to G10), some from step 45 (SR questions that are still open) and some from the failures in this run. I number them R-001 onward. The orchestrator may renumber them to follow the last R id of step 30.

1. **R-001 Bulk PUT of validation rules (`updateValidationRules`), D8, D5, D36, SIMPL-24263/AC2.** Does the bulk PUT replace the whole list, deleting rules that are left out, or does it update and create only, keeping the rest (build G2)? If it replaces, may it delete a rule that requests have already run against, when a single DELETE of that rule answers 409 resourceInUse (G10, SR-05)?
2. **R-002 eIDAS attribute reads, SIMPL-20596/AC3, AC6, D24, D5.** Reading attributes before any fetch, or of a document that is not EIDAS: preconditionNotMet or invalidInput?
3. **R-003 Unknown slot id in the upload body, D5 step 6 and D10.** 400 invalidInput (D5) or 404 (OpenAPI for uploadDocument)? The suite accepts both for now.
4. **R-004 Database down, D23 and D5.** 503 dependencyUnavailable or 500 internalError? The suite accepts both for now.
5. **R-005 Formats for Q8 and D29.** What format do the metrics use (Prometheus text or JSON)? Under which JSON key does the logger name 'business' sit?
6. **R-006 Empty application instructions on the template response, D21.** Absent, null or ""?
7. **R-007 Account deletion log, D13 and D29.** If the job logs `applicant_account_deleted` with actorType SYSTEM, which field identifies the deleted account without breaking the D29 privacy rules?
8. **R-008 Applicant members outside the schema, D14, D31, D6.** Are `applicant.username` and `applicant.password` in the create body ignored (D14), or refused with 400 (D31, D6)?
9. **R-009 Reaching the validation stub, E5, E6, D22.** A validationUri must be https on host 'localhost', but the stub listens on plain HTTP 8090 under the name `wiremock`. The build added a test-only host override (G5). Is that the decided test hook, or should E6 name a port and certificate?
10. **R-010 Concurrent writes to one request, Q1, D10.** Two comments or uploads on the same request at the same moment: may one answer 409 (optimistic lock), or must additive writes both succeed? Q1's 0.1% error rate at 20 requests per second suggests both must succeed.
11. **R-011 405 handling, D4, D36.** Add `methodNotAllowed` to the D4 type list (G1)? On the two not-built paths, does the declared method answer 404 and every other method 405 (G6)? What may the Allow header list?
12. **R-012 MIME type values, D11.** May two MIME types share the same value (G3)?
13. **R-013 Page number bound, D16.** Is a page far past the last one an empty 200 (G8) or 400?
14. **R-014 Contract update for fuzzing and clients, D36, D5, D12, D16, D31.** Should the OpenAPI carry the codes D5 gives every operation (400, 404, 409, 415)? Should it carry the field constraints the decisions fix: `expirationTimeframe` minimum 1, `page` and `size` bounds, the mime type `value` pattern, non-blank `name`, non-null `content`, and `readOnly` markers? Until then, the fuzz known-list must name these decisions.
15. **R-015 Public start page, D2, D3, SIMPL-246/AC1, SIMPL-255/AC1, SIMPL-22684/AC1 to AC3, SIMPL-23304/AC1, SIMPL-22676/AC1, AC2.** Is there a public onboarding page with a login or 'Access the onboarding portal' button? D2 retires the SIMPL-256 info page, and the build sends visitors straight to Keycloak.
16. **R-016 Landing route after login, D15, SIMPL-21608/AC4, SIMPL-22684/AC5 to AC7, SIMPL-23304/AC3, AC4.** Does the applicant always land on the request list (build, D15)? Or on the creation form when they have no request, and on the request's detail when they have one?
17. **R-017 eIDAS switched off, E6, SIMPL-20250/AC8, SIMPL-20516/AC4, SIMPL-20519/AC4, SIMPL-20251/AC6.** How is the disabled case tested: a second deployment, or a runtime switch? Should the UI read the switch and the Keycloak URL at container start rather than at build time (70c NFR-11)?
18. **R-018 eIDAS document trust, D18, D24.** Must the Tier 1 eIDAS document be signed and verified before rule evaluation, and so automatic approval, may use it? If so, with which library?
19. **R-019 Approval saga, D17, D23.** Must the saga compensate when the final transaction loses an optimistic-lock race? Must `POST /participants` carry an idempotency key, or not be retried?
20. **R-020 Mail durability, D20.** May queued e-mails be lost on a restart? If not, is a database outbox polled by a job required?
21. **R-021 Keycloak admin rights, E1.** Keycloak 26.8 needs the admin audience (G4). Which exact rights does `onboarding-be` get instead of realm-wide `manage-users` (70c ARCH-30)?
22. **R-022 Identity attribute codes on template creation, D5, D17, D21.** Is a template's identity attribute code checked against the Security Attributes Provider catalogue at POST, as the suite expects? Or only on PUT .../identityAttributes and at approval? (Classed as a build bug above, pending this answer.)
23. **R-023 Retired criteria in the ids, D2, D3, D18.** Mark the 70 criteria listed in section 4 as retired or out of scope in the step 12 and 30 ids, so verification stops counting them as live. Also retire SIMPL-21608/AC3, SIMPL-21608/AC5 and SIMPL-24286/AC3, which the test writer found in conflict with SIMPL-23302, D15 and D14.
24. **R-024 Indicator text, D10, SIMPL-4649/AC4.** Which text shows that additional documents were requested, given that the status does not change?
25. **R-025 Load test store size, Q1, D15.** Q1 asks for 10,000 requests in the store. With at most 10 requests per applicant and 9 test users, the load test cannot seed that. Which seeding path is allowed: a test-only limit, more test users, or a database seed?

## 7. Compared with earlier runs

This is the first Onboarding run. RUN.json names Vocabulary Manager run 13 (21 Nov 2026) for comparing the method.

| Measure | Vocabulary Manager run 13 | Onboarding run 1 |
|---|---|---|
| Scenarios passed | 551 of 552 (99.8%) | 629 of 798 (79%); API and store-down 513 of 552 (93%) |
| Live criteria with all scenarios passing | 84 of 85 | 298 of 567 (53%) |
| Decisions with a scenario, all passing | 136 of 180 | 10 of 51 |
| Failures by cause | 1 build bug | 24 test bugs, 6 API build bugs, 3 spec gap, 130 UI (41 declared not built) |
| Q1 | Missed on one read (346.8 ms against 300 ms) | Latency met everywhere; error rate missed (409 under concurrency) |
| Fuzz findings | 1 (a decision missing from the known-list) | 46 (OpenAPI not updated with D36, empty known-list), 0 server errors in both |
| Scans | 0 CRITICAL, 6 HIGH in Keycloak, accepted | 0 CRITICAL, 5 HIGH in Keycloak, accepted |
| 70c MUST rules: met, partly, not met, n/a | 30, 16, 2, 4 | 24, 19, 5, 4 |
| Effort | about 2 h 15 min, about 56 USD | about 3 h 45 min, 37.21 USD recorded |

What differs in method:
- **Scope:** Onboarding has almost seven times as many live criteria (567 against 85). About 250 of its scenarios are UI criteria with quoted texts and controls. Most of the gap in the scores is in the UI.
- **Review:** step 45 reviewed only the API suite (29 findings, 27 fixed). It could not see the three unresolved-placeholder steps, because a dry run does not run them. The UI suite had no independent review at all.
- **Interruption:** the write step hit a spend limit, and the build continued from a partial earlier attempt.
- **Contract:** the OpenAPI was an input that did not yet carry the D36 changes, so fuzzing produced many contract findings that run 13 did not have.
