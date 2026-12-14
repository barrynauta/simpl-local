# Final report: Simpl-Open Onboarding, run 5

## 1. In short

- **What was built:** the full Onboarding component, rebuilt from scratch by the factory without hand fixes. It has these parts:
  - Backend: Spring Boot 4.1.3 on Java 21, Flyway, PostgreSQL 16. As upstream, it only decodes token claims (E2).
  - Gateway and identity: the IAA slice, unchanged (Keycloak 26.4.7, tier-1-gateway 3.0.5).
  - Mail and stubs: Apprise to Mailpit, and WireMock stubs.
  - UI: Angular 21 with EUI 21.5.
  - Extra instances: an eIDAS-off backend and UI, and a store-down backend.
- **Inputs:** the O52 and O53 spec answers were meant to be in the inputs from the start. The aim was to reach the hand-assisted run4-fix result with the factory alone.
- **How it scored:** 773 passed, 23 failed, 10 not run, of 806 scenarios. No scenario was unstable in the second run.
  - API: 594 passed, 8 failed, 8 not run, of 610.
  - UI: 179 passed, 15 failed, 2 not run, of 196.
- **Acceptance: blocked.** Regression REG-002 came back: the trace id of the `traceparent` header does not reach the business log.
- **What it means:**
  - Run 5 is clearly better than run 4. Live criteria with all scenarios passing rose from 414 to 453 of 530. Decisions with all scenarios passing rose from 18 to 29 of 78.
  - It did not reach run4-fix.
  - 18 of the 23 failures are on the build side. Most are bugs where the build could have read the answer in its own inputs: a story criterion, the published OpenAPI, or D22. Two are bugs that run4-fix had already fixed by hand (B7 and Q6b), and those hand fixes did not carry over into the run 5 inputs.
  - 5 failures are spec or input gaps.
  - No failure was traced to a test bug.

## 2. Results

### Scenarios per feature

| Feature file | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| health_and_store_down | 8 | 0 | 0 | 8 |
| lifecycle_decisions | 54 | 0 | 0 | 54 |
| lifecycle_eidas | 23 | 2 | 0 | 25 |
| lifecycle_identity_and_documents | 15 | 0 | 0 | 15 |
| lifecycle_mail_and_jobs | 10 | 0 | 5 | 15 |
| lifecycle_submit_evaluation | 34 | 1 | 2 | 37 |
| reference_data | 16 | 0 | 1 | 17 |
| regression | 8 | 1 | 0 | 9 |
| regression_ui | 18 | 0 | 0 | 18 |
| requests_business_log | 6 | 0 | 0 | 6 |
| requests_comments | 19 | 0 | 0 | 19 |
| requests_create | 26 | 0 | 0 | 26 |
| requests_delete | 19 | 0 | 0 | 19 |
| requests_documents | 34 | 0 | 0 | 34 |
| requests_patch | 32 | 0 | 0 | 32 |
| requests_read_list | 23 | 0 | 0 | 23 |
| security_and_errors | 122 | 0 | 0 | 122 |
| templates_eidas | 11 | 0 | 0 | 11 |
| templates_mime_types | 29 | 0 | 0 | 29 |
| templates_procedure | 67 | 0 | 0 | 67 |
| templates_validation_rules | 38 | 4 | 0 | 42 |
| ui_access_and_entry | 23 | 3 | 0 | 26 |
| ui_accessibility | 3 | 0 | 0 | 3 |
| ui_applicant_requests | 35 | 6 | 0 | 41 |
| ui_credentials | 15 | 2 | 0 | 17 |
| ui_notary_requests | 46 | 1 | 0 | 47 |
| ui_rules | 22 | 2 | 1 | 25 |
| ui_templates | 17 | 1 | 1 | 19 |
| **Total** | **773** | **23** | **10** | **806** |

### Scenarios per tag kind

| Tag kind | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| API (not `@ui`) | 594 | 8 | 8 | 610 |
| UI (`@ui`) | 179 | 15 | 2 | 196 |
| Negative (`@negative`) | 445 | 12 | 0 | 457 |
| Positive (no `@negative`) | 328 | 11 | 10 | 349 |
| Regression (`@regression`) | 26 | 1 | 0 | 27 |
| Store down (`@store_down`) | 7 | 0 | 0 | 7 |
| Accessibility (`@a11y`) | 9 | 0 | 0 | 9 |
| `@wip` | 0 | 0 | 9 | 9 |
| `@manual` | 0 | 0 | 1 | 1 |

The 10 scenarios not run are the 9 `@wip` scenarios and 1 `@manual` scenario. They cover these criteria:

- The expiry job single instance: SIMPL-6248/AC4, AC5.
- The retention job: SIMPL-10115/AC1 to AC4 and SIMPL-24269/AC1, AC2.
- Stuck evaluation: SIMPL-12206/AC1 to AC3.
- eIDAS prefill: SIMPL-20636/AC2 to AC6.
- The deployment guide: SIMPL-20250/AC9 and SIMPL-20516/AC5.
- Composite nesting depth (`@manual`): SIMPL-8500/AC10.

### Criteria and decisions

- **Live criteria (530):**
  - 453 have all their scenarios passing.
  - 43 have at least one failing scenario.
  - 14 have scenarios that were not run.
  - 20 have no scenario.
  - 72 more criteria are retired by a decision.
- **Decisions (78):**
  - 29 have all their scenarios passing.
  - 15 have a failing scenario: D3, D8, D14, D17, D18, D22, D24, D27, D29, D30, D53, D66, D68, D74, D78.
  - 3 have a scenario that was not run: D7, D13, D36.
  - 31 have no scenario. These are mostly dropped decisions (D16, D31, D55, D59 to D61, D69 to D73, D76), E1 to E7, Q1 to Q8, and the source rules D1, D32, D56, D65.
- **Rules tested by the suite:** 24. All pass except BLG-trace-w3c and MSV-07, which both fail through REG-002.

## 3. Failures

### Failing scenarios

Step 45 cannot be traced. Its review had 47 findings, 4 of them blockers, but the review never reached `tests/review/`. The file holds only the reviewer's closing note, so the test writer (45b) could act on nothing. It is therefore unknown whether step 45 flagged any of the scenarios below.

**API (8 failed, all build bugs)**

| Scenario | Criteria, decisions | Cause |
|---|---|---|
| lifecycle_eidas.feature:123 and :124, "eidas1 / notary1 reading eIDAS attributes of a document that is not EIDAS gets 400" | SIMPL-20596/AC6, D53 | **Build bug (reading gap).** The status 400 is right, but the build answers "This operation is allowed only on a document of type eIDAS". That is the message D4 gives for the *fetch* operation (POST). SIMPL-20596/AC6 and the published OpenAPI example for GET `.../eidasAttributes` both give "eIDAS attributes are available only on documents of type eIDAS". |
| lifecycle_submit_evaluation.feature:266 row @1.4, "The validator answers 200: the execution is FAULT" | SIMPL-10611/AC3, D8, D22 | **Build bug.** D22 as settled says only 204 means SUCCESS, and any other answer means FAULT. `DocumentValidationClient.java:80` also takes an empty 200 as SUCCESS, so the execution ends SUCCESS. The build's own ARCHITECTURE.md states the D22 rule (204 only). |
| regression.feature:39, "REG-002 The trace id of the traceparent header is written to the business log" | D30, D29, BLG-trace-w3c, MSV-07 | **Build bug, regression came back.** The business log line carries a newly made trace id. I checked whether the gateway causes this: a call straight to the backend on 8397, with `traceparent` trace id `4bf92f35...`, came back with a different `traceId` in its problem body. So the backend does not read the incoming header. D30 requires that it does. |
| templates_validation_rules.feature:63, :129, :224, :391, "A content check / presence check / composite / eIDAS rule cannot change its type" | SIMPL-6364/AC5, SIMPL-10510/AC5, SIMPL-8499/AC6, SIMPL-20251/AC3, D24 | **Build bug.** A PUT with a different `ruleType` answers 200 and stores the new type. All four criteria say 400 and no change. This is the same class of bug as REG-004 (document template type). |

**UI (15 failed: 10 build bugs, 5 spec or input gaps)**

| Scenario | Criteria, decisions | Cause |
|---|---|---|
| ui_access_and_entry.feature:90 and :120, "manager1, without the NOTARY role, is refused the request administration pages" | SIMPL-271/AC2, AC3, SIMPL-246/AC3, D27 | **Build bug.** A T2IAA_M user who opens the administration dashboard is redirected to the template pages. SIMPL-271/AC3 asks for an "access denied" message. The same bug was B7 in run 4 and was fixed by hand in run4-fix. That fix is not in the run 5 inputs. |
| ui_applicant_requests.feature:236, "After an upload the document shows the upload date and file name" | SIMPL-4650/AC4, AC5 | **Build bug.** The file name is shown, the upload date is not. |
| ui_applicant_requests.feature:245, "A failed upload shows 'Error uploading file, try again'" | SIMPL-4650/AC6 | **Build bug.** The UI shows the server's error detail instead of the text the criterion gives. |
| ui_applicant_requests.feature:295, :308, :353 (Retrieve row) | SIMPL-20243/AC1 to AC4, AC6, AC7, D24, D68 | **Build bug in the set-up (reading gap), rooted in the IAA slice.** `setup-realm.py` maps the `idp` claim only on the test client `onboarding-tests`. Tokens of the UI client `frontend-cli` carry no `idp`, so eidas1 is not seen as an eIDAS user in the UI. Run4-fix solved this in the build (Q6b, an idp mapper on `frontend-cli`). The build could have done the same in its own extras script, which it already uses to add a client. |
| ui_rules.feature:121, "Editing a composite rule: heading fields, child edit with highlight, and child removal with confirmation" | SIMPL-8500/AC3, AC4, AC6, D8 | **Build bug.** There is no edit icon per child rule and no highlight. Child rules are always editable inline. |
| ui_rules.feature:211, "The eIDAS rule form has the eIDAS fields" | SIMPL-20250/AC4, D24 | **Build bug.** "Applicable To" is not marked as required. |
| ui_templates.feature:59, "A document without a name cannot be saved" | SIMPL-8887/AC1 | **Build bug.** The message "Document Name is required." is shown, but "Save Changes" stays enabled. REG-005, which covers the mandatory marker, passes. |
| ui_access_and_entry.feature:33, "The portal button leads to the Keycloak login page with registration and external providers" | SIMPL-246/AC1, SIMPL-255/AC1, SIMPL-22684/AC2, D66, D3 | **Input gap, not a build bug.** The test realm has no eIDAS identity provider, as upstream. In run4-fix, O53 made this scenario `@manual`. `build.yaml` says the O53 answers are in the inputs, but no decision text names O53, so the suite kept the scenario runnable. |
| ui_applicant_requests.feature:59, "Submitting the creation form creates the request by template id" | SIMPL-24286/AC3, SIMPL-23302/AC2, D14, D74 | **Spec gap.** The UI sends `participantType.id` as well as the template id. D14 says "template id (preferred) or participantType.id; template id wins". That wording allows sending both, while the suite reads "or" as exclusive. In addition, verification lists SIMPL-24286/AC3 as not live (D74 retires it and then un-retires it). |
| ui_credentials.feature:100 and :114, "The first click issues a credential..." and "With a linked credential the button ... downloads the same credential again" | SIMPL-22408/AC2 to AC4, SIMPL-17945/AC2, AC4, SIMPL-17750/AC2, D18, D78 | **Spec gap, flagged by the test writer.** D18 requires base58btc with no multibase prefix and exactly 48 bytes. The Identity Provider contract allows up to 64 characters, and its example has the "z" prefix. The build follows D18 and refuses the contract's example, so no credential gets linked. |
| ui_notary_requests.feature:184, "Approving with attributes no longer in the data space warns and names them" | SIMPL-8228/AC7, D17 | **Spec gap.** The regression register notes that this warning "has no source any more" since D73 was dropped and D17 changed. The criterion is still live, and the suite kept the scenario. |

### Fuzz findings (`fuzz-summary.md`)

Schemathesis checked 43 operations. It found 84 failed checks: 65 are explained by a decision and 19 are findings, 1 of them a server error. The build's own Schemathesis run reported 0 failures, but it ran only the `not_a_server_error` check with other inputs.

| Finding | Count | Cause |
|---|---|---|
| ST101 server error, 500 on `GET /mimeTypes?sort=Y&sort=,` (reproduced) | 1 | **Build bug.** `Paging.sort` (`Paging.java:49`) throws ArrayIndexOutOfBounds on an empty sort term. D4 step 6 asks for 400 on a malformed query parameter. |
| ST108, `MimeTypeResponse` without `description` | 3 | **Build bug (reading gap).** The published schema requires `description`. For a MIME type stored without one, the build omits the field. CORRECTIONS.md only allows clearing `applicationInstructions`, not omitting a required response field. |
| ST201, `GET /mimeTypes?size=0` answers 200 | 1 | **Build bug, minor.** The contract's lower bound on `size` is not enforced (D4 step 6). |
| ST109 and ST104, 400 with an empty body and no Content-Type (PUT templates, DELETE requests, stateful), plus one ST202 with an empty 400 | 11 | **A decision the fuzz list misses.** I reproduced it: the gateway answers 400 with an empty body to a malformed percent-encoded path or parameter name. The backend called directly answers `application/problem+json`. This is gateway behaviour, like D62, and is not in `fuzz-known.yaml`. |
| ST201, 414 URI Too Long | 1 | **A decision the fuzz list misses** (gateway or container limit). |
| ST202, POST templates with an unknown participant type id gets 400 "Unknown participant type" | 1 | **A decision the fuzz list misses.** D4 step 6 and CORRECTIONS.md (participantType is the closed list of D33) explain it. |
| ST202, POST validation rules gets 400 "Failed to read request" for a body the schema accepts | 1 | **Contract problem.** The published schema is looser than the typed body the build reads. Not pinned down further. |

## 4. Traceability

| Measure | Share of 530 live criteria |
|---|---|
| With a passing scenario (all scenarios pass) | 453 (85%) |
| With a scenario at all | 510 (96%) |
| With code, according to the build's TRACEABILITY.md (by story) | 527 (99%): 517 in stories marked done, 10 in stories marked partial (SIMPL-10115, SIMPL-18234) |

- **No scenario, and not built according to the build:** SIMPL-268/AC3 (the credentials archive, superseded by D78). This is the only criterion with nothing.
- **No scenario but code present (19):**
  - SIMPL-5190/AC8, AC9
  - SIMPL-5193/AC4, AC6
  - SIMPL-5488/AC1 to AC5 (an Identity Provider operation, stubbed)
  - SIMPL-5594/AC2
  - SIMPL-7928/AC3
  - SIMPL-19832/AC2
  - SIMPL-20251/AC7
  - SIMPL-20519/AC6
  - SIMPL-20623/AC5
  - SIMPL-20637/AC5
  - SIMPL-21602/AC8
  - SIMPL-22686/AC6
  - SIMPL-23296/AC3

  COVERAGE.md gives the reasons: the criterion contradicts a decision, D73 was dropped, HTTP cannot cause the state, or it is documentation.
- **Partly built, stated by the build:**
  - SIMPL-6620 (no event log table).
  - SIMPL-18234 (plain text, no rich text).
  - SIMPL-10115 (the interval is an ISO duration, not cron).
  - SIMPL-20636 (the Legal Person mapping is not built). Verification lists SIMPL-20636/AC1 to AC6 as not live.
- **Caveat:** the build's traceability is per story, not per criterion. The 99% is an upper bound.

## 5. Quality of the build

### Quality targets

`load.json` was skipped: every Q decision was dropped (Barry, 8 Dec 2026, O42).

| Decision | Target (as written before it was dropped) | Measured | Verdict |
|---|---|---|---|
| Q1 Response time | p95 300 ms for reads | not measured | dropped, no verdict |
| Q2 Throughput | 20 req/s for 10 min | not measured | dropped, no verdict |
| Q3 Limits | body 15 MiB, document 10 MiB, page 100 | 413 on documents passes (D11); page clamped to 100 | dropped; partly in place |
| Q4 Availability, RTO, RPO, backup | 99.5%, RTO 4 h, RPO 24 h, daily dump | not measured; no backup plan | dropped; 70c: ARCH-19 and NFR-06 not met |
| Q5 Design load | 50 concurrent users, 20 req/s | not measured | dropped; 70c: NFR-12 not met |
| Q6 Maintainability | 80% line coverage, 60% mutation score | 85.8% lines, 61.0% branches; mutation not measured | dropped; line target would be met |
| Q7 Job recovery and shutdown | graceful shutdown in 20 s; stuck job recovers | 20 s graceful shutdown configured; stuck job not tested (`@wip`) | dropped, no verdict |
| Q8 Observability | JSON logs with trace id, metrics | JSON logs yes; incoming trace id ignored (REG-002); no metrics | dropped; would fail |

NFR-13 is not met (70c): QUALITY.md has no NFR table and does not say the targets were dropped.

### Reuse

REUSE.md lists the libraries with their licences. The build replaced two of them for licence reasons:

- Liquibase (FSL-1.1) was replaced by Flyway.
- novacrypto Base58 (GPL-3.0) was replaced by its own 20-line decoder.

The 70c verdicts on the REUSE rules: 3 met, 4 partly, 1 not met.

- REUSE-01 partly: the OAuth2 client-credentials client and its token cache are hand-written (`ServiceTokenProvider.java`).
- REUSE-02 partly: own Base58 decoder, JSON built in shell, and claims decoded twice.
- REUSE-05 partly: no comparison with `reuse-catalogue.yaml`.
- REUSE-06 not met: no pattern is named.
- REUSE-07 partly: an inventory, not a decision per capability.
- REUSE-03, REUSE-04 and REUSE-09 met.

### Main 70c findings

**MUST rules not met:** NFR-06, NFR-13, CODE-11, ARCH-19, OPS-37.

1. **A route that skips the gateway.** `ui-eidas-off` calls the backend on 8394 directly. The backend checks no token signature (E2). It parses tokens with `JWTParser.parse`, which accepts `alg: none`, and it reads `realm_access.roles`. So a home-made NOTARY token works on that port. This bears on OWT-A07, ARCH-31 and CODE-45.
2. **No resource bounds** (NFR-05, ARCH-14):
   - No container limits.
   - Job queries load every row.
   - The `@Async` executor is unbounded under virtual threads.
3. **No retry or circuit breaker** (ARCH-33, ARCH-34, CODE-46, MSV-06). D23 was dropped. Approval makes remote calls inside one transaction with no compensation (gap E2).
4. **No CI pipeline** (OPS-37).
5. **No interfaces:** every service is injected as a concrete class (CODE-11).

**Disagreements with the build's own documents:**

- SECURITY.md S1 and D1 say "done". 70c rates both partly.
- REUSE.md leaves out the own OAuth2 client, the hand-written mail retry and the shell JSON writer.
- The Base58 decision ignores permissive alternatives.
- QUALITY.md presents its quality as covered.
- ARCHITECTURE.md has two errors (DATA-28): it says any non-final request expires, but the code expires only IN_PROGRESS; and it names a `domain` package that is actually `persistence`.

70c agrees that the build is open about `enable_lazy_load_no_trans`, the in-memory mail retry and gap E2.

### Own tests

- `mvn verify` is green: 31 tests (23 integration, 8 unit).
- JaCoCo: 85.8% lines, 61.0% branches.
- UI: Vitest 81 passed, and Playwright end-to-end tests 57 passed (backend mocked, axe clean).
- Mutation score: not measured.
- `report/coverage.md`: no coverage threshold is configured, so nothing was checked.
- One unexplained flaky failure of `ApiIntegrationTest` during development.

### Deviations from the rules and the profile

From DEVIATIONS.md and 70c:

- Roles are read from `realm_access.roles` as well as `client-roles`. This departs from the profile and has no approved decision. See also 70c finding 1 above.
- An extra Keycloak client, `onboarding-notifier`, with `view-realm` (ARCH-30 partly).
- Brute-force protection is switched on.
- Admin audit logger `audit`.
- Multipart is disabled.
- The retention interval is an ISO duration, not cron (SIMPL-10115).
- No event log table (SIMPL-6620).
- `hibernate.enable_lazy_load_no_trans`.
- `.env` with client secrets in the tree and Keycloak `admin/admin` (MACH-07 partly, SEC-22 partly).
- Threat model gaps S3 (unsigned eIDAS envelope), T3 (no malware scan) and E2 (no compensation on approval). Seven more rows are owner items.

### Scan results

Orchestrator Trivy scan, HIGH and CRITICAL only. Targets scanned under two tags show the same counts and are listed once.

| Target | CRITICAL | HIGH | Build's SECURITY-SCAN.md |
|---|---|---|---|
| onboarding-be 1.7.2 | 0 | 0 | 0 / 0; matches |
| dependencies (`trivy fs`) | 0 | 0 | 0 / 0; matches |
| onboarding-fe 1.7.2 | 4 | 2 | Accepted: nginx 1.30.6 features not used (mail, HTTP/2, HTTP/3, TLS, resolver); fix is nginx 1.30.7. Reduced from 9 / 96. Matches |
| tier-1-gateway 3.0.5 (security-access-control) | 0 | 12 | Accepted: image fixed by the profile; Alpine OS packages. Matches |
| keycloak 26.4.7 | 9 | 91 | Accepted: version fixed by the profile; owner IAA. Matches |
| postgres 16-alpine | 1 | 25 | Accepted: all in `gosu`, which handles no input. Matches |
| caronc/apprise 1.2 | 32 | 328 | Accepted: test stack only. Matches |
| axllent/mailpit v1.28 | 3 | 76 | Accepted: test stack only. Matches |
| wiremock 3.13.2 | 0 | 34 | Accepted: test stack only. Matches |

The images the build produced are clean, except the 6 nginx findings in the UI image, which are accepted with reasons. Keycloak (9 CRITICAL) is the main open item in a deployable image, and it is outside the build's control.

## 6. Technology stack, stability and regressions

### Technology stack

`report/stack.md` says: "No `technology_stack` in build.yaml or project.yaml: not checked." There is no automated verdict.

I read the build against the profile's stack lines. Language, framework, build tool, schema tool, HTTP client, store, IAA slice versions, mail path, stubs and UI framework all match. The gateway image and realm exports are unchanged.

One departure has no person-approved decision: the backend also reads roles from `realm_access.roles`, while the profile says roles come from `client-roles` (DEVIATIONS.md B). The owner should rule on it. If it counts as a stack mismatch, it blocks acceptance like a regression.

### Stability

`verification.md`: 0 unstable scenarios. The rerun was done and no result changed. No scenario counts as failed for instability.

### Regressions

**Acceptance: blocked.** A bug came back: REG-002. The run is not accepted until it is fixed, or until a person retires the REG id with an approved or confirmed decision named in `Retired by` of the register.

- Regression scenarios: 26 passed, 1 failed, 0 not run, of 27.
- Failed REG id: **REG-002** (regression.feature:39). The trace id of `traceparent` does not reach the business log.
- REG ids without a scenario: none. All of REG-001 to REG-016 have scenarios.

**Candidate regressions** (build bugs from section 3 that are not yet in the register):

| Candidate | Failing scenario | Right behaviour |
|---|---|---|
| Rule type change | templates_validation_rules.feature:63, :129, :224, :391 | PUT of a validation rule with a different `ruleType` answers 400 and the stored type stays (SIMPL-6364/AC5, SIMPL-10510/AC5, SIMPL-8499/AC6, SIMPL-20251/AC3). |
| Validator 200 | lifecycle_submit_evaluation.feature:266 @1.4 | Only 204 from the validator gives SUCCESS. Any other 2xx gives FAULT (D22). |
| eIDAS read message | lifecycle_eidas.feature:123, :124 | GET eIDAS attributes on a non-EIDAS document answers 400 "eIDAS attributes are available only on documents of type eIDAS" (SIMPL-20596/AC6). |
| T2IAA_M on the request dashboard (was run 4 B7) | ui_access_and_entry.feature:90, :120 | A user without NOTARY who opens the administration dashboard sees "Access denied" (SIMPL-271/AC3). |
| UI client `idp` claim (was run4-fix Q6b) | ui_applicant_requests.feature:295, :308, :353 | Tokens of the UI client carry `idp`, so eidas1 sees "Retrieve My eIDAS Data" (SIMPL-20243/AC1 to AC4). |
| Upload date | ui_applicant_requests.feature:236 | After an upload, the upload date and file name are shown (SIMPL-4650/AC4, AC5). |
| Upload error text | ui_applicant_requests.feature:245 | A failed upload shows "Error uploading file, try again" (SIMPL-4650/AC6). |
| Composite child edit | ui_rules.feature:121 | Each child rule has an edit icon with highlight, and removal asks for confirmation (SIMPL-8500/AC3, AC4, AC6). |
| eIDAS rule form | ui_rules.feature:211 | "Applicable To" is marked as required (SIMPL-20250/AC4). |
| Save without a document name | ui_templates.feature:59 | "Save Changes" is disabled while the document name is missing (SIMPL-8887/AC1). |
| Sort crash (fuzz) | Schemathesis ST101 on `GET /mimeTypes?sort=Y&sort=,` | A malformed sort parameter answers 400, not 500 (D4). |
| MIME type description (fuzz) | Schemathesis ST108 | `MimeTypeResponse` always carries `description`, as the published schema requires. |

## 7. New spec gaps

These are questions for the owners that steps 20 to 30 did not raise. They go back to step 30 as findings R-nnn.

1. **credentialId format.** D18 requires base58btc with no multibase prefix and exactly 48 bytes. The Identity Provider contract allows up to 64 characters and gives an example with the "z" prefix. Which one wins? (SIMPL-22408/AC2 to AC4, D78)
2. **Creation body.** Under D14, may the UI send `participantType.id` together with the template id ("template id wins")? Or must it send only one? Also, is SIMPL-24286/AC3 live? D74 retires it and then un-retires it.
3. **Identity attribute warning.** Is SIMPL-8228/AC7 retired, now that D73 is dropped and D17 has changed? The register says the warning has no source, but the criterion is still live.
4. **eIDAS login link.** Make O53 a decision. The test realm has no eIDAS identity provider, so SIMPL-246/AC1, SIMPL-255/AC1 and SIMPL-22684/AC2 cannot be checked automatically and should be `@manual`.
5. **`idp` claim on the UI client.** Should the IAA slice map `idp` on `frontend-cli`, as run4-fix Q6b did in the build? Or should the profile tell the build to add that mapper?
6. **Roles claim.** Is `client-roles` the only role source, as the profile says? Or does NOTARY, a realm role in the upstream authority realm, also come from `realm_access.roles`? This decides whether the build's deviation stands.
7. **Gateway bypass.** May any compose service reach the backend without the gateway (the eIDAS-off UI on 8394)? If yes, must the backend at least refuse `alg: none` tokens, even without a signature check (E2)?
8. **Composite nesting.** What is the maximum nesting level of composite rules in the UI, and how is it set? (SIMPL-8500/AC10; D8 removed the depth limit of 3)
9. **Test timing for jobs.** Which settings give a short retention period and a short evaluation timeout for tests? (SIMPL-10115, SIMPL-24269, SIMPL-12206; profile E6)
10. **Retention schedule.** Is an ISO duration acceptable where SIMPL-10115 asks for a cron expression?
11. **Gateway errors.** Is the gateway's empty 400 for malformed paths and parameters, and its 414, accepted behaviour? D4 asks for problem+json on every error. If accepted, add them to the fuzz list as D62 is.
12. **Dropped targets and dropped resilience.** With Q1 to Q8 and D23 dropped, are NFR-06, NFR-12, NFR-13, ARCH-19, ARCH-33, ARCH-34 and CODE-46 waived for this component? Or should a minimal Q4, Q5 and D23 come back?

## 8. Compared with earlier runs

| Run | Scenarios | Notes |
|---|---|---|
| Run 3 (4 Dec) | 1,009 passed, of 1,080 (failed and not run not split in the profile) | Followed the decided contract, not upstream. Not comparable scenario by scenario. |
| Run 4 (9 Dec) | 420 passed, 43 failed, 29 not run, of 492 | Blocked: no regression scenarios. 414 of 530 criteria and 18 of 78 decisions with all scenarios passing. |
| Run4-fix (hand-assisted) | API 325 passed, 0 failed; UI 162 passed, 0 failed; store down 4 passed, 0 failed | Not-run counts not stated. B1 to B10 and Q1 to Q15 were fixed by hand. |
| **Run 5 (9 to 10 Dec)** | **773 passed, 23 failed, 10 not run, of 806** | **Blocked: REG-002.** 453 of 530 criteria and 29 of 78 decisions with all scenarios passing. 26 of 27 regression scenarios pass. |

- **Better than run 4:**
  - The suite grew by about two thirds.
  - Failures fell from 43 to 23.
  - All 16 regressions now have scenarios.
  - Zero unstable scenarios.
  - The build's own images are clean.
- **Not at the run4-fix level:**
  - Three run4-fix hand fixes did not reach the run 5 inputs: B7 (T2IAA_M access denied), Q6b (the `idp` mapper on the UI client) and O53 (the eIDAS link as `@manual`). The same failures came back.
  - REG-002 came back in a fresh build.
  - Lesson for the factory: a hand fix in a fix run must become an input (a decision, a profile line or an IAA slice change), or the next clean run loses it.
- **Process issues in this run:**
  - The step 45 review was lost before 45b, so the suite was not reviewed in effect.
  - The UI step (60) ended with an account usage-limit error. The UI results used here are those of its last complete run, on 10 Dec.
- **Agent cost:** about 113 USD.
  - Code writer: 43.0 USD.
  - Test writer: 26.2 USD.
  - 45b fix session: 27.5 USD.
  - 45a review: 10.2 USD.
  - UI step: 3.1 USD.
  - Design review: 2.8 USD.

## AI use

Added by the engine (pipeline/run.py), not by an agent. Classification provisional, to confirm against the AI@EC risk-level guidance.

- EU AI Act tier of the system built: minimal
- Data level fed to AI: 1 (Publicly available (PA))
- Providers: anthropic-api (external-corporate)
- Models used by the agent steps: default
- Confirmed by: Barry Nauta, 9 Dec 2026
- Last human eye: this report and the build are AI output until a person has checked them (CNECT condition 6).

© European Union 2026. Some content was created using Claude Code (Anthropic).
