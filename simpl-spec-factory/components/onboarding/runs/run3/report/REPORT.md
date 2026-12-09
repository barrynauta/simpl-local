# Final report: Simpl-Open onboarding, build run 3 (4 Dec 2026)

## 1. In short

- **What was built.** The full onboarding component, built from the decided specs (D1 to D77, E1 to E7, Q1 to Q8, 132 stories, the decided OpenAPI of D65):
  - Spring Boot 4.1.3 backend on Java 21, with PostgreSQL 16, Keycloak 26.8.2, Mailpit and WireMock stubs.
  - eIDAS verification with EU DSS.
  - A Vue 3 UI.
  - The stack ran with a second backend and UI (eIDAS switched off) and a store-down backend.
- **How it scored.**
  - 1009 of 1080 scenarios passed (93%). 49 failed and 22 were skipped.
  - API: 778 passed and 32 failed (96%).
  - UI: 222 passed and 17 failed (93%).
  - Store-down: 9 of 9 passed.
  - 491 of 495 live criteria have a scenario. 447 have at least one passing scenario, and 434 pass fully.
  - Every load target passed: 20.1 rps, 0 errors, all p95 values far under target.
  - Trivy found 0 HIGH and 0 CRITICAL in every image we ship. The only findings are 5 HIGH in the test Keycloak image, all listed with a reason.
  - Fuzzing found 1 server error and 8 other findings.
- **What it means.** Most of the 32 API failures do not come from the build.
  - 19 come from one cause in the test harness. The suite reads the logs of the wrong container: port 8396 is published by the network sidecar `ob-factory-run3-backend-net-1`, not by the backend. I checked the backend's own stdout. It holds the D29 business events with the decided field names, so these scenarios would most likely pass with the right log source.
  - Without that cause, the API passes 797 of 810 (98.4%), close to run 2's 99%.
  - The remaining API failures split into a few build bugs (a whitespace-only rejection cause is accepted, an empty PATCH is accepted, a NUL byte gives a 500), test bugs, and real spec gaps. The biggest spec gap is where a request's rule snapshot is visible before the first submit.
  - Most UI failures are real build bugs.
  - The design review (70c) found more serious problems than the scenarios did:
    - Much is built in-house and `REUSE.md` does not list it.
    - There is no threat model.
    - eIDAS revocation checks are switched off in code.
    - The trace id breaks at the evaluation pool.
    - 7 methods are longer than the 50 lines Q6 allows.

## 2. Results

### Scenarios per feature

| Feature | Passed | Failed | Skipped |
|---|---|---|---|
| Authentication and roles on every operation | 157 | 0 | 1 |
| Onboarding procedure templates (API) | 74 | 1 | 0 |
| Onboarding request state machine | 63 | 1 | 0 |
| Error format, order of checks, content negotiation, limits | 58 | 0 | 0 |
| Validation rules of a template (API) | 55 | 2 | 0 |
| Governance UI: the NOTARY reviews one request | 53 | 1 | 0 |
| Updating an onboarding request (PATCH) | 44 | 2 | 0 |
| Rule snapshot and evaluation (API) | 42 | 4 | 2 |
| The applicant uploads and deletes document content | 42 | 0 | 0 |
| Creating an onboarding request (tier1) | 41 | 0 | 0 |
| Governance UI: validation rules | 34 | 6 | 1 |
| eIDAS documents: fetch, attributes and rule evaluation | 34 | 2 | 1 |
| Reading and searching onboarding requests | 30 | 0 | 1 |
| Comments on an onboarding request | 29 | 0 | 0 |
| Managed MIME types (API) | 29 | 1 | 0 |
| Governance UI: the T2IAA_M template manager | 28 | 5 | 1 |
| Deleting requests, expiry and account deletion | 26 | 2 | 5 |
| The NOTARY requests an additional document | 22 | 0 | 0 |
| Health, metrics, tracing, store outage, dependency failures | 21 | 1 | 1 |
| The applicant uploads documents, comments and submits (UI) | 17 | 2 | 0 |
| The applicant views its requests (UI) | 16 | 0 | 0 |
| Governance UI: the NOTARY's request list | 16 | 0 | 0 |
| The applicant creates a request (UI) | 15 | 1 | 0 |
| The applicant fetches its eIDAS document and deletes requests (UI) | 14 | 1 | 0 |
| E-mail notifications on status changes | 11 | 0 | 0 |
| Governance UI: access per role | 11 | 0 | 2 |
| Public start page, login, registration, landing (UI) | 11 | 0 | 6 |
| Accessibility of the main pages (axe-core) | 7 | 1 | 0 |
| eIDAS feature switched off (API) | 7 | 0 | 0 |
| Business and security log | 2 | 16 | 1 |
| **Total** | **1009** | **49** | **22** |

### Scenarios per tag kind

| Tag kind | Passed | Failed | Skipped |
|---|---|---|---|
| Criterion (`AC_`) | 541 | 31 | 20 |
| Decision (`D`, `E`, `Q`) | 959 | 46 | 19 |
| Rule | 380 | 5 | 2 |
| Negative | 620 | 14 | 3 |
| Store-down | 9 | 0 | 0 |
| `@wip` | 0 | 0 | 14 |
| `@manual` | 0 | 0 | 2 |

By mode:

- **API:** 778 passed, 32 failed.
- **UI:** 222 passed, 17 failed, 10 skipped:
  - 2 `@manual`;
  - 3 `@wip`;
  - 5 that need the Keycloak admin API, which refused the default credentials.
- **Store-down:** 9 passed.

### Criteria and decisions

- **Live criteria:** 495, plus 72 retired by D74.
  - With a scenario: 491 (99%).
  - With at least one passing scenario: 447 (90%).
  - With all scenarios passing: 434 (88%).
- **Decisions:** 77.
  - With a scenario: 63 (82%).
  - With all scenarios passing: 29 (38%).
  - The low share comes from wide decisions that a single failure marks down: D29 (2 passed, 17 failed, almost all from the log reader), D8 (13 failed), D7 (7 failed) and D13 (5 failed).
- **Decisions without a scenario (14):** D19, D32, D72, D76, E2, E3, E4, E5, E7, Q1, Q2, Q4, Q5, Q6. The load test measured Q1, Q2, Q5 and D76. Section 5 covers Q4 and Q6.
- **Rules:** 36 were tested by scenarios. The ones that failed are:
  - CODE-26 (2) and OWASP-10 (2), both from the log reader;
  - NFR-04 (1, the rejection cause);
  - NFR-10 (1, the axe check).

## 3. Failures

### API scenarios (32)

**A. Log reader picks the wrong container (19 scenarios). Cause: test harness and build profile.**

- `obtest/logs.py` takes the container that publishes the API port.
- In this stack that container is the D60 network sidecar `ob-factory-run3-backend-net-1`, which has no logs. The message "no JSON log lines" in "Every JSON log line carries the logger name" shows this directly.
- The backend container holds the events with the decided names (`businessOperation`, `actorType`, `traceId`, `logger_name: business`). I saw onboarding_request_created, onboarding_request_status_changed, onboarding_request_deleted, access_denied, template_changed and applicant_account_deleted.
- The failing scenarios are:
  - "Creating a request writes onboarding_request_created"
  - "A status change by a user writes onboarding_request_status_changed with both statuses"
  - "A status change by the expiry job is logged with actor SYSTEM and no user name"
  - "A status change by rule evaluation is logged with actor SYSTEM"
  - "The NOTARY deleting a request writes onboarding_request_deleted"
  - "The applicant deleting a request writes onboarding_request_deleted"
  - "A 403 writes an access_denied event"
  - "A 401 writes an access_denied event"
  - "Every JSON log line carries the logger name"
  - "Creating a template writes template_changed"
  - "Creating a validation rule writes validation_rule_changed"
  - "Creating a MIME type writes mime_type_changed"
  - "Replacing a request's identity attributes writes identity_attributes_changed"
  - "A rejection writes the status change IN_REVIEW to REJECTED"
  - "A revision request writes the status change IN_REVIEW to IN_PROGRESS"
  - "Retrying failed rules writes the status change IN_REVIEW to EVALUATING"
  - "The trace id of the caller's traceparent is written in the business log line"
  - "The expiry is logged as a status change by the system"
  - "An applicant deletes its account: open requests go, decided ones stay, the account goes"
- I did not check whether every field (for example actorType SYSTEM, deletedUserId) is right for each event. A rerun with `LOGS_CMD` set will settle that.
- The finding behind this cause: D29 says "tests read the container's stdout", but the build profile does not name the container.

**B. Rule snapshot is not visible before the first submit (6 scenarios). Cause: spec gap.**

- Four scenarios fail with "rule executions of R: []":
  - "A disabled rule is not copied into a new request"
  - "A rule that is not yet valid is not copied into a new request"
  - "A rule added after a request was created does not change that request"
  - "Changing a rule after a request was created does not change that request's snapshot"
- Two more fail with "R lost its snapshot":
  - "A rule snapshotted into a request but not yet run is deleted, and the request keeps its snapshot"
  - "A bulk PUT deletes a rule snapshotted into a request but not yet run, ..."
- The build does not show NOT_EXECUTED executions in `documents[].ruleExecutions` before submit. The suite assumes it does.
- D8 lists a NOT_EXECUTED state and says the snapshot is taken at creation. It does not say where the snapshot can be read before submit. COVERAGE records this as an open point.
- Step 45 flagged the second pair (SR-01). The test writer then made those two scenarios accept either 204 or 409, but they still need the snapshot to be readable.
- The owner question: does a new request expose its snapshot as NOT_EXECUTED executions, and does such a snapshot count as "a rule execution exists" under D52?
- The build log (gap 9) assumed deletion is always safe.

**C. Build bugs (3 scenarios).**

- "A missing or invalid rejection cause answers 400 and the request stays in review", row `"   "`:
  - The build answers 200.
  - The decided contract says rejectionCause is checked after trimming (CHANGES.md, made binding by D65, with D7's 1 to 255 characters).
  - Step 45 flagged the row (SR-02). The test writer kept it and cited that line. The build differs from a decision: a **build bug**.
- "The NOTARY sends none of the supported fields: 400 and nothing changes" and "The owner sends no supported field: 400":
  - The build answers 200 to `{}`.
  - SIMPL-22405/AC4 and AC8 are live and ask for 400.
  - No decision overrides them, though D31 is silent. This is a build bug against a live criterion. Gap 4 in section 6 asks the owner to confirm the rule.

**D. Test bugs (3 scenarios).**

- "A template created with empty application instructions omits the field (whitespace only)":
  - The examples cell `\\t \\n` reaches the API as a literal backslash-t, not as whitespace. The build echoes `'\\t \\n'`.
  - D57 is not tested by this row. The bug came in with the fix for SR-49.
- "With the eIDAS feature disabled the attribute list answers 403":
  - The setup creates a template on the eIDAS-off backend (8394), and the build answers 403 featureDisabled.
  - D24 says exactly that for templates of type EIDAS, so the build is right and the setup is wrong.
- "A tampered eIDAS document is stored, its rules give FAULT and it never leads to automatic approval":
  - The step tampers with the valid document by looking for a JSON `value` key. The build's document is a JAdES signed document, so the step finds "no string attribute value to tamper with".
  - Step 45 flagged this (SR-19). The test writer kept it because no decision says how a test reaches the stub's tampered document.
  - The root cause is a **spec gap**: the eIDAS document format is not decided (build log gap 2).

**E. Decision ambiguous (1 scenario).**

- "A MIME value that is not on the supported list is refused with 400":
  - The build accepts `application/x-unsupported-...` with 201.
  - No decision I found says a managed value must be on `GET /mimeTypes/supported`. D11 calls the values "managed", and D36 only bounds the supported list.
  - Step 45 raised the related case question (Q3).
  - Owner question: must a managed MIME value be on the supported list, and is that check case-insensitive?

### UI scenarios (17)

**Build bugs:**

- "The template manager's onboarding procedure template page meets WCAG 2.1 AA" (NFR-10). axe reports a critical `aria-valid-attr-value` violation on the Documents tab.
- "A failure loading the templates halts the creation" (D14, D21). The error is shown, but the Submit button stays.
- "While the request is in review the applicant is told the upload comes after the review" (SIMPL-13257/AC1, D10). Only the D75 badge is shown, not the text.
- "Retry Failed Rules sends a request with FAULT executions back to evaluation" (SIMPL-8226/AC1). The page shows "Loading..." for more than 20 s.
- "A document template used by a rule cannot be deleted" (SIMPL-18911/AC1).
  - The trash icon removes the form, Save answers 200 and the document stays.
  - No message is shown.
- "The eIDAS document form is prefilled" (D24). The UI shows "eIDAS", but D24 makes "eIDAS document" the UI label.
- "Selected attributes are added and saved on the template" (SIMPL-8227/AC4). The PUT works, but the read-only view says no attributes are linked.

**Decision ambiguous (spec gap):**

- "The content check rule form has its fields, including the validation endpoint", and the three rows of "...refuses an endpoint that is not https or not allowed" (SIMPL-7923/AC6, D22).
  - The build labels the field "Validation service URL", so the D22 endpoint checks never ran in the UI.
  - Question: is the label binding, or should tests find the field by role?
- "An in progress request offers a plain text comment box and a submit button" (SIMPL-4690/AC1, AC2).
  - "Add comment" is disabled while the box is empty.
  - Question Q-UI-2: may it stay disabled until text is typed?
- "A session not logged in with eIDAS sees the note and cannot fetch" (SIMPL-20243/AC5).
  - The note shows and fetching is blocked. The UI decides from the token instead of calling getUserSessionData.
  - Question: does the criterion fix the mechanism or only the outcome?
- "Editing a child rule highlights it in the rule menu" (SIMPL-8500/AC4).
  - No `aria-current` or `aria-selected` is exposed.
  - Question: must the highlight be exposed to assistive technology? NFR-10 suggests yes.
- "The documents and rules tabs warn to keep the instructions accurate" (2 rows, SIMPL-18234/AC5).
  - The warning only appears in the per-tab edit modes, because the Edit page has no such tabs.
  - Question: on which page must the warning appear?
- "A validation error at any level is highlighted and disables saving" (row 1.4, SIMPL-8500/AC7 to AC9). It depends on the same endpoint field label as SIMPL-7923/AC6.

Step 45 did not flag any of these 17 scenarios.

### Fuzz findings (9 of 11 failed checks; 2 are explained by D5)

| Operation | Finding | Cause |
|---|---|---|
| POST /mimeTypes | 500, description with a NUL byte (`\u0000`) | **Build bug.** The NUL reaches PostgreSQL, which refuses it in text. It should be 400. The build's own Schemathesis run (68,045 cases) did not hit it. There is also a spec gap: are control characters allowed in text fields? |
| POST /onboardingProcedureTemplates | 400, unknown participantType.id | **Decision the fuzz list misses:** D5 step 6 (an unknown id in a body gives 400). |
| PUT /onboardingProcedureTemplates/{id} | 400, unknown participantType.id | Same, D5. |
| POST .../validationRules | 400, validTo must be after validSince | **Decision the fuzz list misses:** D24. |
| PUT .../validationRules | 400, eidasAttribute.id required | **Decision the fuzz list misses:** the rule-type fields in CHANGES.md (D65). Also a **contract problem**: the OpenAPI could express this with a `oneOf` per rule type. The same operation's example array is not valid for Schemathesis (build log gap 7). |
| PUT .../validationRules/{id} | 400, eidasAttribute.id required | Same as above. |
| PUT .../identityAttributes (template) | 400, unknown identity attribute codes | **Decision the fuzz list misses:** D73. |
| PATCH /onboardingStatus/{id} | 400 not documented | **Contract problem.** A non-UUID path id gives 400 under D5 step 6, but neither the OpenAPI nor D36's list of new 400 answers names this operation. |
| PUT /mimeTypes/{id} | 400, body id differs from the path id | **Spec gap.** No decision covers it. The build chose 400 (build log gap 6). |

## 4. Traceability

| Measure | Share |
|---|---|
| Live criteria with a passing scenario | 447 of 495 (90%) |
| Live criteria with all scenarios passing | 434 of 495 (88%) |
| Live criteria with a scenario | 491 of 495 (99%) |
| Live criteria with code, per `TRACEABILITY.md` | 495 of 495 (100%) |

The code share is counted at story level: all 132 stories are mapped to code and own tests. SIMPL-20636 is not built (D26), and none of its criteria are live.

**Criteria with nothing (no scenario):**

- SIMPL-5190/AC9. A 500 cannot be provoked from outside.
- SIMPL-19832/AC2. A NOTARY mail on automatic approval. D20 contradicts it, but D74 does not retire it, and the build sends the mail anyway (gap 8).
- SIMPL-20251/AC7 and SIMPL-20519/AC6. Deployment documentation.

**Criteria whose scenarios were all skipped (23):**

- SIMPL-260/AC2, AC3
- SIMPL-6248/AC4, AC5
- SIMPL-10115/AC1 to AC4
- SIMPL-12206/AC1 to AC3 (stuck job, `@wip`)
- SIMPL-20250/AC9
- SIMPL-20516/AC5
- SIMPL-20637/AC5
- SIMPL-22676/AC1
- SIMPL-22684/AC4
- SIMPL-23296/AC3
- SIMPL-23304/AC3, AC4
- SIMPL-24269/AC1, AC2
- SIMPL-31516/AC3, AC4

**Criteria with only failing scenarios (21):**

- SIMPL-4637/AC4
- SIMPL-4690/AC2
- SIMPL-7923/AC6
- SIMPL-8226/AC1
- SIMPL-8227/AC4
- SIMPL-8500/AC4
- SIMPL-13257/AC1
- SIMPL-18234/AC5
- SIMPL-18911/AC1
- SIMPL-20243/AC5
- SIMPL-20516/AC2
- SIMPL-20623/AC5
- SIMPL-20637/AC4
- SIMPL-22405/AC8
- SIMPL-24263/AC1, AC2
- SIMPL-31516/AC1, AC2
- SIMPL-32181/AC1 to AC3

Of these, SIMPL-31516/AC1, AC2 and SIMPL-32181/AC1 to AC3 depend on the log reader.

## 5. Quality of the build

### Quality targets

| Target | Target value | Measured | Verdict |
|---|---|---|---|
| Q1 response time | p95: reads 300 ms, writes 500 ms, with dependency 1500 ms, 10 MiB upload 3000 ms | Reads 43 to 49 ms. Writes 11 to 55 ms. With dependency 150 to 340 ms (stubs at 100 ms). 10 MiB upload 141 ms. 0 errors out of 12,029 calls. | **Met.** The 10 MiB sample ran after the load, not under it (SR-54 was not fixed). |
| Q2 throughput | 20 rps at 80/20 on one replica; 40 rps on two | 20.1 rps, mix 79.6/20.4 | **Met for one replica.** Not measured on two replicas (the stack runs one). |
| Q3 limits | D16 and Q3 limits | 10 limit scenarios pass | **Met for the decided limits.** 70c (NFR-05): comments per request have no cap, and Keycloak role paging has no cap. |
| Q4 availability and backup | 99.5% in working hours, RTO 4 h, RPO 24 h | The build reports that `backup-restore.sh test` passed | **Not measured by step 70.** Availability cannot be observed in one run (NFR-13). The restore test is the build's own claim; 70c accepted it under NFR-06. |
| Q5 design load | 50 users, 10,000 requests | The load ran over 10,000 seeded requests | **Met on one replica.** Scaling is not measured. |
| Q6 maintainability | line coverage at least 80%, mutation at least 60%, no HIGH static findings, complexity at most 10, methods at most 50 lines | Line coverage 81.9%. Mutation 86.6% on the domain package. No Java linter ran. 7 methods are over 50 lines (`RuleService.parse` 91, `TemplateService.update` 85). | **Not met.** Method length fails. Complexity and static analysis were not measured. `QUALITY.md` says "not measured" and leaves out the length breach. |
| Q7 shutdown and recovery | graceful shutdown, stuck job recovers | Both Q7 scenarios are `@wip` and skipped. The build's own `EidasAndJobsIT` covers the stuck job. | **Not measured by the suite.** |
| Q8 observability | JSON logs with trace id, metrics per operation, job metrics | 2 of 4 scenarios passed. The 2 failures are the log reader. The backend's stdout does carry `logger_name` and `traceId`. | **Partly met.** 70c (MSV-09): the trace id is lost in the evaluation pool. Job metric names are not fixed, so they were not tested. |

### Reuse

- **What `REUSE.md` claims.** It covers every catalogue entry: Keycloak, PostgreSQL, ShedLock, resilience4j, DSS and Tika are reused. simpl-http-client, participant-common and participant-fe-components are not reused, because they cannot be reached outside the programme.
- **70c verdicts on the REUSE rules:**
  - Met: REUSE-03, 04, 05 and 06.
  - Partly met: REUSE-01, 02, 07 and 09.
- **What the build makes itself and `REUSE.md` does not list:**
  - a route table next to Spring MVC;
  - a guard filter and query parser;
  - JSON schema checks;
  - map-based responses;
  - W3C trace context code;
  - a client-credentials token client;
  - Base58;
  - a magic-byte check, although Tika is already a dependency.
- 70c also notes that E7 names the framework client, but the build uses the JDK `HttpClient`, and this is not recorded.

### Main 70c findings and disagreements

- **Scope.** 153 rules were reviewed:
  - MUST: 21 met, 23 partly met, 4 not met.
  - SHOULD: 55 met, 24 partly met, 15 not met.
- **MUST rules not met:**
  - CODE-11 (no interfaces);
  - SEC-01 and OWASP-05 (no threat model);
  - OPS-37 (no pipeline).
- **Security and failure paths (partly met):**
  - eIDAS revocation is off in code (OWT-A08).
  - A failed saga compensation leaves the participant at the IdP with only a log line (OWT-A10).
  - Tokens are kept in `sessionStorage` (OWT-A07, ARCH-17).
  - nginx proxies the SAP catalogue without the Authorization header.
  - Nothing limits repeated authentication failures.
- **Image defaults.** The image carries stub host names and a localhost issuer as defaults (MACH-07).
- **Things `DEVIATIONS.md` does not record:** SEC-01, OWASP-05, OWT-A08 revocation, OWT-A10, CODE-21, CODE-33, ARCH-08, ARCH-22, DATA-02 and DATA-03, and E7.
- **A mislabel.** The catalogue entry is filed under REUSE-02 where REUSE-05 is meant.
- **Where 70c is kinder than the build.** It finds NFR-06 met and UX-01 not applicable, where the build listed both as deviations.

### Own tests

- `mvn verify` is green: 47 tests, Spotless passes.
- JaCoCo: line 81.9%, branch 58.3%, instruction 82.6%.
- PIT mutation score on the domain package: 86.6% (97 killed, 9 survived, 5 not covered).
- `smoke.sh` passed 8 of 8 on a clean start, with a real PDF.

### Deviations declared by the build

- **Decisions:**
  - D72 and E1: the service account has wider realm-management roles, plus view-realm and the `kc-admin-api` scope, instead of FGAP.
- **Rules:**
  - OPS-06, OPS-33, OPS-35, OPS-37 (no CI);
  - CODE-39;
  - CODE-11;
  - API-39;
  - OWT-A04 and OWASP-03 (no TLS or encryption at rest, per E5);
  - OWT-A07;
  - OWASP-10 and OWT-A09 (no alerting);
  - ARCH-07 (one replica);
  - NFR-06;
  - UX-01.
- **Not applicable:**
  - CODE-03 and CODE-04 (Vue, not Angular);
  - API-65 to API-74 and BLG-async (E4);
  - REUSE-02 and REUSE-05 (catalogue libraries unreachable).
- **Profile:**
  - Derived infrastructure images with package upgrades on top of pinned bases.
  - The Keycloak image is used as published.

### Scans

| Target | CRITICAL | HIGH | Build's `SECURITY-SCAN.md` |
|---|---|---|---|
| deps | 0 | 0 | 0 before and after |
| backend | 0 | 0 | 0 |
| ui | 0 | 0 | 0 |
| postgres | 0 | 0 | 39 HIGH and 1 CRITICAL fixed by a derived image |
| mailpit | 0 | 0 | 7 HIGH fixed |
| socat | 0 | 0 | 7 HIGH fixed |
| wiremock | 0 | 0 | 64 HIGH and 4 CRITICAL fixed |
| keycloak 26.8.2 | 0 | 5 | 5 HIGH accepted with a reason (UBI micro has no package manager) |

The 5 accepted Keycloak findings are:

- CVE-2026-91403 (OpenJDK, no fix published);
- CVE-2026-119373, CVE-2026-119379 and CVE-2026-119586 (sqlite-libs);
- CVE-2026-102554 (guava).

The independent scan agrees with the build's claims. The build-stage images (maven 21 HIGH and 4 CRITICAL, node 26 HIGH) do not ship and were not part of step 70.

## 6. New spec gaps

These are questions for the owners that steps 20 to 30 did not raise. Each becomes a finding `R-nnn` in step 30.

1. **Log source for tests (D29, D60, build profile).** D29 says tests read the container's stdout. With the D60 network sidecar, the container that publishes the API port is not the backend. The build profile should name the log container or a `LOGS_CMD`.
2. **Where the rule snapshot is visible (D8, D52, SIMPL-7924/AC4, SIMPL-24263).**
   - Does a new request expose its snapshot as NOT_EXECUTED executions in `ruleExecutions` before the first submit?
   - Does such a snapshot count as "a rule execution exists" under D52 and D5?
3. **Trimming of text fields (D7, D14, D16).** CHANGES.md trims only rejectionCause and organisation. Are whitespace-only comments, descriptions and filenames valid?
4. **Empty PATCH body (SIMPL-22405/AC4, AC8, D31).** Does `{}` or a body with no supported field answer 400? Write it into a decision.
5. **Supported list for managed MIME types (D11, D36, D63).**
   - Must a managed value be on `GET /mimeTypes/supported`?
   - Is that check case-insensitive, and does PUT apply it too?
6. **Control characters in text (D16).** Are NUL and other control characters refused with 400, or stripped?
7. **Body id that differs from the path id (D31).** Should PUT with a different id answer 400? Write it into the contract.
8. **eIDAS document format (D69, E6).**
   - Fix the format: JAdES or another, and the attribute layout.
   - Say how tests reach the stub's tampered document.
9. **eIDAS verification result for the NOTARY (D69).** The build added a read-only `signatureVerified` on documents, which the decided `Document` schema lacks. Adopt it in the contract, or decide another place.
10. **eIDAS revocation policy (OWT-A08).** Should OCSP and CRL be on in production and switchable off only in test?
11. **Security Attributes Provider catalogue format (D17, D73).** The build accepts several shapes, but none is decided.
12. **Keycloak 26.8 rights (D72, D71).** Admin tokens need the `kc-admin-api` scope, and listing NOTARY members needs `view-realm`. Should D72 move to FGAP v2 with a per-group model?
13. **Template preview for a new user (D14, D26).** A user with no role may create a request, but cannot read `GET /onboardingProcedureTemplates`. Should the role list widen, or is the preview dropped?
14. **NOTARY mail on automatic approval (D20, SIMPL-19832/AC2).** The build sends it. Retire the criterion, or change D20.
15. **When fetchEidasAttributes may run (D10, D24).** Only in IN_PROGRESS, or also after submit?
16. **eIDAS-off reads (D24, D68, SIMPL-20637/AC4).** D24 gives featureDisabled only for writes. Does `GET /eidasAttributes` answer 403 when the feature is off?
17. **Failed compensation (D17, D70).** How is a failed IdP compensation retried: through an outbox row, or with an alert?
18. **Trace id across async evaluation (D30, Q8, MSV-09).** Must evaluation logs and outgoing validation calls carry the submit's trace id?
19. **Token storage and the SAP proxy in the UI (D26, ARCH-17).**
    - Should the UI keep tokens in memory only?
    - May the SAP catalogue be proxied without authentication?
20. **Cap on comments per request (D16, NFR-05).** Add one, and say whether request views return comments in full.
21. **UI labels and placement:**
    - Is "Validation endpoint" binding, or is "Validation service URL" fine (SIMPL-7923/AC6)?
    - May "Add comment" stay disabled while the box is empty (SIMPL-4690/AC2)?
    - On which page does the SIMPL-18234/AC5 warning appear?
    - Must the selected child rule be exposed as `aria-current` (SIMPL-8500/AC4)?
    - Does SIMPL-20243/AC5 fix the getUserSessionData call or only the outcome?
    - Which routes do the administration pages have (Q-UI-1)?
22. **Contract fixes (D36, D65):**
    - Declare 400 on `PATCH /onboardingStatus/{id}`.
    - Fix the example array of `PUT .../validationRules`.
    - Express the rule-type fields with `oneOf`.
    - Add an enum to `sort`.
23. **Fuzz-known list.** Add the D5 (unknown reference id), D24 (validTo) and D73 (unknown codes) rejections, so that step 70 reports them as explained.

## 7. Compared with earlier runs

| Measure | Run 2 | Run 3 |
|---|---|---|
| Scenarios passed | 760 of 802 (94.8%) | 1009 of 1080 (93.4%) |
| API pass rate | 99% | 96% (98.4% without the log reader) |
| UI pass rate | 95% | 93% |
| Live criteria with a scenario | not given | 491 of 495 |

- **Suite size.** The suite grew by 278 scenarios. Step 45 found 57 problems, and the test writer fixed most of them.
- **Run 2 finish-line problem resolved.** The smoke test failed on its third document in run 2. In run 3 it passed with documents whose content matches their MIME type (D63, D69).
- **Lessons from run 2 applied in the load test:**
  - a 100 ms stub delay;
  - an 80/20 mix per request;
  - the seed cloned from the load test's own request;
  - all targets met with 0 errors.
- **New in run 3:**
  - fuzzing found a 500 that the build's own fuzzing missed;
  - the harness log reader failed.
- **Cost.** About 104 USD across the agents:
  - code 38.2 USD;
  - suite review and fix 41.6 USD;
  - tests 21.0 USD;
  - design review 3.4 USD.
- **UI step note.** The UI step (step 60) ended with a spend-limit error. Its results file `ui.json` and the step 60 section of COVERAGE are complete, so this report uses them.
