# Final report: Simpl-Open Onboarding, build run 4 (9 Dec 2026)

## 1. In short

- **What was built.** The full Onboarding component, built to follow upstream (E2: the Tier 1 gateway checks tokens and roles, and the backend only decodes claims).
  - Backend: Spring Boot 4.1.3 on Java 21, Flyway, PostgreSQL 16.
  - Identity and gateway: the IAA slice (Keycloak 26.4.7 and tier-1-gateway 3.0.5, unchanged).
  - Mail: Apprise delivering to Mailpit.
  - Stubs: WireMock.
  - UI: Angular 21 with EUI and clients generated from the published OpenAPI.
  - Extra instances: an eIDAS-off backend and UI, and a store-down backend.
- **How it scored.**
  - All scenarios: 420 passed, 43 failed, 29 not run (23 @wip, 6 @manual), of 492.
  - API: 292 passed, 28 failed, 13 not run, of 333.
  - UI: 128 passed, 15 failed, 16 not run, of 159.
  - The second run changed no result: 0 unstable scenarios.
- **Acceptance is blocked.** None of the 16 regressions in the register (REG-001 to REG-016) has a scenario in this suite.
- **Causes of the 43 failures.**
  - 14 are build bugs.
  - 10 are test bugs. 7 of these come from one cause: template POSTs leave out `identityAttributes`, which the published schema requires.
  - 19 come from 6 spec gaps. The largest is the conflict between the D26 role rules and the upstream gateway route table that E2 imposes (6 scenarios).
- **Other checks.**
  - Fuzzing found 0 server errors and 82 findings. Nearly all are contract or gateway mismatches, not crashes.
  - The build's own images have 0 HIGH and 0 CRITICAL findings. The open findings sit in images the build profile fixes (Keycloak, gateway) or that have no fix (Apprise).
  - Load and the quality targets were not measured: Q1 to Q8 are dropped (O42).
- **What it means.**
  - The backend is close on the decided behaviour.
  - Most real defects are in the UI and in a few decision details the build did not read closely enough (D15, D20, SIMPL-22405, SIMPL-7928).
  - The 70c design review adds a security concern the scenarios do not show: the full API is reachable on host ports 8397 and 8394 without the gateway, and it accepts unsigned tokens.

## 2. Results

### Per feature

| Feature | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| Authentication and roles through the Tier 1 gateway | 13 | 3 | 0 | 16 |
| Business logs of onboarding requests | 6 | 0 | 1 | 7 |
| Comments on an onboarding request | 17 | 0 | 0 | 17 |
| Deleting onboarding requests and applicant accounts | 12 | 0 | 3 | 15 |
| Documents of an onboarding request | 33 | 0 | 1 | 34 |
| eIDAS document and eIDAS rules | 16 | 0 | 1 | 17 |
| Error format, status codes and cross-cutting HTTP behaviour | 16 | 0 | 0 | 16 |
| Expiry of stale onboarding requests | 0 | 4 | 1 | 5 |
| Health and readiness, and behaviour when the store is down | 4 | 1 | 1 | 6 |
| Onboarding request lifecycle | 34 | 1 | 0 | 35 |
| MIME types managed by the governance authority | 7 | 1 | 0 | 8 |
| E-mail notifications on status changes | 6 | 3 | 0 | 9 |
| Reference data | 5 | 3 | 1 | 9 |
| Creating an onboarding request | 19 | 1 | 1 | 21 |
| Reading, listing, filtering and updating onboarding requests | 27 | 3 | 0 | 30 |
| Rule evaluation on submit | 26 | 0 | 1 | 27 |
| Onboarding procedure templates | 24 | 8 | 1 | 33 |
| The applicant's own user data | 3 | 0 | 0 | 3 |
| Validation rules on onboarding procedure templates | 24 | 0 | 1 | 25 |
| UI: accessibility of the main pages | 9 | 1 | 0 | 10 |
| UI: public page, login, registration and landing routes | 19 | 2 | 1 | 22 |
| UI: pages of the applicant | 31 | 2 | 3 | 36 |
| UI: credential block and eIDAS document | 13 | 2 | 2 | 17 |
| UI: pages of the NOTARY | 26 | 5 | 3 | 34 |
| UI: pages of the T2IAA_M user for templates | 30 | 3 | 7 | 40 |
| **Total** | **420** | **43** | **29** | **492** |

### Per tag kind

A scenario counts under every kind it carries.

| Tag kind | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| API (not @ui) | 292 | 28 | 13 | 333 |
| @ui | 128 | 15 | 16 | 159 |
| criterion tag (@AC_...) | 302 | 33 | 28 | 363 |
| decision tag (@D, @E, @Q) | 386 | 40 | 13 | 439 |
| rule tag (OWASP-02, NFR-10, ...) | 37 | 4 | 0 | 41 |
| @negative | 179 | 13 | 4 | 196 |
| @a11y | 9 | 1 | 0 | 10 |
| @store_down | 3 | 1 | 0 | 4 |
| @eidas_off | 4 | 1 | 0 | 5 |

### Criteria

The verification counts 530 live criteria and 72 retired by a decision.

- **With a runnable scenario:** 480 (91%).
- **All scenarios passing:** 414 (78%).
- **At least one passing scenario, but not all:** 4 (SIMPL-246/AC1, SIMPL-246/AC3, SIMPL-255/AC1, SIMPL-8887/AC1).
- **Only failing scenarios:** 62.
- **No runnable scenario:** 50 (listed in section 4).

The tag SIMPL-24286/AC3 names a criterion that is not live. COVERAGE.md un-retires it, but the verification does not.

### Decisions

- **With a scenario:** 47 of the 78 decisions.
- **All scenarios passing:** 18.
- **No scenario:** 31, including all of Q1 to Q8, E1, E3 to E5, E7, D1, D2, D16, D23, D31, D55, D58 to D61, D65, D69 to D74 and D76. Most of these are dropped, environmental, or exclusions.
- **Decisions with failing scenarios:** D3, D4, D10, D11, D12, D13, D14, D15, D17, D20, D21, D22, D24, D25, D26, D27, D28, D29, D30, D32, D35, D36, D53, D57, D66, D67, D68, D75 and E6.

### Rules

16 rules are tested. 5 have a failing scenario:

- BLG-err-sanit: 2 passed, 1 failed.
- MACH-08: 1 passed, 1 failed.
- NFR-07: 1 passed, 1 failed.
- NFR-10: 9 passed, 1 failed.
- OWASP-02: 7 passed, 1 failed.

## 3. Failures

### 3.1 Failing scenarios

**Build bugs (14 scenarios).** In each case the build differs from a decision or a story it had as input, so each is also a reading gap.

| # | Scenario | Cause | Right behaviour |
|---|---|---|---|
| B1 | The NOTARY sends no supported field and nothing changes (AC_SIMPL-22405_AC4) | PATCH with only `organization` answers 200 | 400, nothing changed (SIMPL-22405 AC4). The same bug was found in run 3 |
| B1 | The applicant sends no supported field and nothing changes (AC_SIMPL-22405_AC8) | Same: 200 | 400 (SIMPL-22405 AC8) |
| B2 | An identity attribute code that cannot be valid is refused on a template (AC_SIMPL-7928_AC3) | An over-long code is accepted with 204. The build's pattern check lets it through | 400 badRequest, attributes unchanged |
| B3 | A rejected request still blocks its organisation name for the same applicant (D15) | The duplicate check skips REJECTED requests (DEVIATIONS.md section 3, a deliberate choice) | 409 duplicateResource. Confirmed D15 says "in any status" and already covers reapplication: the name frees up once the retention job deletes the rejected request (D13) |
| B4 | Every NOTARY user is told when a request is ready for review (AC_SIMPL-19832_AC1) | The body has no status label | The body carries the D28 label "IN REVIEW" (D20, binding part) |
| B4 | The applicant is told when the NOTARY rejects the request, with the cause (AC_SIMPL-19833_AC3) | The body has no rejection cause | The body carries the cause (D20, binding for REJECTED) |
| B5 | A backend without its store reports not ready (D30, NFR-07, MACH-08) | Readiness answers 200 UP on the store-down backend. Build fix 9 set `ddl-auto=none`, and readiness does not include the database | Readiness DOWN when PostgreSQL is unreachable (D30). Step 45 flagged this scenario (SR-17), the test writer kept it, and the failure is the build's |
| B6 | The onboarding procedure update page meets WCAG 2.1 AA (NFR-10) | axe reports `label` (critical) on 9 nodes | Every form control has an accessible label |
| B7 | A T2IAA_M user logs in and reaches the template administration pages (AC_SIMPL-246_AC2, AC3) | After logging in, manager1 ends on /access-denied, although the UI unit test says T2IAA_M lands on the template pages | Land on the template pages (D27) |
| B8 | The applicant data of a created request comes from the account (AC_SIMPL-23302_AC2) | The detail page shows no applicant name or e-mail | Show the applicant snapshot from the token (D14) |
| B9 | The NOTARY requests an additional document with MIME type and description (SIMPL-4649 AC1, AC2, AC4; SIMPL-13256 AC1, AC2) | The new slot shows no message that a revision request is needed before the upload | Show the message |
| B9 | A requested document after the revision request shows that it is not uploaded yet (SIMPL-13256 AC3) | No "not uploaded" message | Show it |
| B10 | The manager creates a procedure with documents, MIME types and a timeframe (SIMPL-4747 AC2 to AC7, SIMPL-8887 AC1, SIMPL-9746 AC1, AC2) | After saving, the tab still says "No onboarding procedure is defined". The UI does send `identityAttributes`. The cause is not established from the artefacts; it is probably a UI or backend validation error on save | The procedure is saved and listed |
| B10 | The manager saves multiline application instructions on a new procedure (SIMPL-18234 AC1, AC2) | Same symptom | Same |

**Test bugs (10 scenarios).**

| # | Scenario | Cause |
|---|---|---|
| T1 | The 7 template POST scenarios: creates a template with named and typed document templates; a second template for the same participant type is refused; empty application instructions keep them empty; a null type becomes UPLOAD; one EIDAS document template; two EIDAS document templates are refused; with eIDAS off, an EIDAS document template is refused | The bodies leave out `identityAttributes`. The published `OnboardingTemplate` schema lists it as required, so the build answers 400. The suite's own helper (`template_body`) does send it. Step 45 did not flag this |
| T2 | An applicant without requests sees the empty list message and the creation button (AC_SIMPL-22676_AC1) | The scenario quotes "...fill in the form." SIMPL-22676 says "...fill in the required info.", which is what the build shows |
| T3 | A row opens the detail page with the request details (SIMPL-277, SIMPL-24268/AC2, SIMPL-31016/AC1) | The scenario expects the URL /onboarding/administration/{id}. The build routes to .../onboarding-requests/{id}. No decision fixes the path |
| T4 | Rules that ended in error can be retried from the documents tab (AC_SIMPL-8226_AC1) | The retry worked (204), but the scenario looks for the short-lived EVALUATING state after the stub evaluation had already finished (the API status was IN_REVIEW). This is a race in the test. The same scenario failed in run 3 |

**Spec gaps (19 scenarios).** The questions are numbered as in section 7.

| Gap | Scenarios | What happened |
|---|---|---|
| G1: roles under E2 (D26 vs the upstream route table) | A user with neither NOTARY nor APPLICANT reaches no onboarding request operation; Only the NOTARY deletes a decided request, and only with a token; Deleting an open request needs the APPLICANT or NOTARY role and a token; The five statuses carry their fixed labels; The T2IAA_M user changes a status label...; Only the T2IAA_M user changes a status label | The gateway passes DELETE /onboardingRequests/{id} from other1 (no Onboarding role) to the backend, which answers 404 instead of 403. The gateway also refuses manager1 (T2IAA_M) on GET /onboardingStatus with 403, although D26 grants it. Under E2 the backend may not check roles itself. The route table lives inside the gateway image and is not an input. Step 45 raised part of this (SR-13, question 8) |
| G2: meaning of expiration timeframe 0 (D12) | The 4 expiry scenarios | D12's "build becomes" accepts 0 but gives it no meaning. The suite sets 0 and expects expiry at the next job run. The build reads 0 as "never expires" and recorded that choice (DEVIATIONS.md section 5) |
| G3: no Security Attributes Provider contract | Identity attribute codes unknown to the data space are refused on a request (AC_SIMPL-7929_AC5, D17); The NOTARY adds an identity attribute that is not yet assigned (SIMPL-8228 AC2 to AC4); The manager adds identity attributes from the data space list (SIMPL-8227 AC3, AC4) | D17 requires checking codes against the SAP catalogue, and the UI stories require a list. `specs/consumed-api/` holds only the identity provider and the document validator. The build checks a pattern and offers a free-text field |
| G4: PUT on absent fields | Updating a MIME type without the required fields is refused (D4); Without application instructions on the template the field is omitted (AC_SIMPL-19809_AC2, D57) | PUT /mimeTypes/{id} without `value` answers 200 and keeps the old value. PUT of a template without `applicationInstructions` keeps the old text, so the request still shows it. No input says whether PUT replaces the whole resource or merges. Step 45 flagged the MIME case for status codes (SR-18) |
| G5: e-mail format (D20) | Values inserted in the e-mail are HTML-escaped (D20, BLG-err-sanit) | The mail has no HTML part. D20 requires escaping but not an HTML part. The step 45 reviewer suggested requiring one (SR-28) and the test writer adopted that |
| G6: eIDAS in the test environment | The portal button leads to the Keycloak login page with registration and the eIDAS link (SIMPL-22684 AC2, SIMPL-246 AC1, SIMPL-255 AC1); An eIDAS applicant sees the eIDAS document with an enabled retrieve button; Retrieving the eIDAS data shows the view button and the attributes (SIMPL-20243 AC1 to AC4) | The IAA slice realm has no eIDAS identity provider, so the login page has no eIDAS link. `setup-realm.py` puts the `idp` claim mapper only on the test client `onboarding-tests`, so a UI login as eidas1 most likely carries no `idp=eidas`, and the page shows "Only users authenticated via eIDAS can upload this document". The build could have added the mapper to its UI client in `iaa/setup-extra.py`. That part is likely a reading gap, but it is not confirmed |

### 3.2 Fuzz findings

Schemathesis ran through the gateway as manager1 and checked 43 operations. It found 82 findings and 0 server errors. One more failed check was explained by D5. The build's own fuzz run used only two checks (`not_a_server_error`, `unsupported_method`), so it reported far fewer.

| Group | Count (approx.) | Cause |
|---|---|---|
| ST105 Undocumented Content-Type on 403 | 19 | The gateway's own 403 body (`instance: null, properties: null`) for manager1 on NOTARY operations. This is a contract problem: the OpenAPI does not describe the gateway's 403. Not a build bug |
| ST204 TRACE answers 400 instead of 405 | 13 | Gateway behaviour, documented in DEVIATIONS.md section 6. Not a build bug |
| ST103 Undocumented 400, 404 or 409 on templates, rules and MIME types | 20 | Contract problem. The decisions require these codes (D5, D21, D4: unknown id 404, in use 409, invalid id 400), but the published OpenAPI does not list them. The fuzz list (`fuzz-known.yaml`) misses these decisions |
| ST108 Response violates schema on 400 and 404 | 9 | The problem body (with `traceId`, allowed by D4) does not match the error schema in the OpenAPI. Contract problem, and the fuzz list misses D4 |
| ST202 on POST /onboardingProcedureTemplates "Invalid value for participantType" | 2 | The OpenAPI types participantType loosely; D33 and D14 close the list. The fuzz list misses the decision |
| GET /mimeTypes 400 "Invalid value for sort" | 1 | D5. The known list covers it only for the stateful case |
| PATCH /onboardingStatus/{id} 400 "The field label is required" | 2 | The contract lets through a label the build refuses (for example an empty one). Contract problem, and it is tied to G1, because the setLabel roles are unclear |
| Stateful 422 "MIME type DATA_PROVIDER is not supported"; 400 "value is required" | 3 | CORRECTIONS (422 for an unsupported value) and the MimeType schema with no required fields. Contract problem (G4, SR-18) |
| Stateful ST109 and ST104: 400 without a JSON body or Content-Type | 8 | Not established. The 400 is produced outside the problem handler, either by Tomcat rejecting a malformed request or by the gateway. If it is the backend, it is a build bug against D4 ("every 4xx is problem+json") |
| Stateful ST201 and ST103: 414 URI too long | 2 | Gateway or Tomcat limit. Not a real acceptance of invalid data |

## 4. Traceability

- **Live criteria with a passing scenario.** 418 of 530 have at least one (79%); 414 pass fully (78%).
- **Live criteria with a scenario at all.** 480 of 530 (91%).
- **Code according to the build.**
  - TRACEABILITY.md traces stories, not single criteria: of 141 stories, 126 implemented, 1 partial (SIMPL-22677), 14 dropped by decision.
  - Of the 78 decisions: 55 implemented, 2 partial (D7, D15), 21 dropped by decision.
  - So every live criterion maps to code, except the parts of D7 and D15/SIMPL-22677 the build marks partial.
- **Criteria with no runnable scenario (50).**
  - Most are @wip or @manual, with reasons in COVERAGE.md. For example, SIMPL-268 is superseded by D78, and SIMPL-12206 is @wip because Q7 is dropped.
  - Of these, the build marks code for all but the dropped items.
  - The 50 criteria: SIMPL-268/AC1 to AC3, SIMPL-273/AC1, AC2, SIMPL-274/AC3, SIMPL-4650/AC6, SIMPL-5190/AC9, SIMPL-5488/AC1 to AC5, SIMPL-5594/AC2, SIMPL-5698/AC5, SIMPL-6248/AC4, AC5, SIMPL-8228/AC7, SIMPL-8500/AC4 to AC10, SIMPL-10115/AC1 to AC4, SIMPL-12206/AC1 to AC3, SIMPL-19832/AC2, SIMPL-20243/AC6, AC7, SIMPL-20250/AC9, SIMPL-20251/AC7, SIMPL-20516/AC5, SIMPL-20519/AC6, SIMPL-20623/AC5, SIMPL-20637/AC5, SIMPL-21602/AC8, SIMPL-22684/AC4, SIMPL-22686/AC6, SIMPL-23296/AC3, SIMPL-24269/AC1, AC2, SIMPL-24286/AC1, SIMPL-31516/AC3, AC4.

## 5. Quality of the build

### Quality targets

| Target | Target value | Measured | Verdict |
|---|---|---|---|
| Q1 response time | none (dropped, O42) | not measured | n/a |
| Q2 throughput | none (dropped) | not measured | n/a |
| Q3 limits and bounded resources | none (dropped) | 70c: partly bounded (pool 10, page size capped at 100, body 16 MiB). Unbounded: a new `HttpClient` per call, full scans in `Jobs`, no CPU limits | n/a, see NFR-05 |
| Q4 availability, recovery, backup | none (dropped) | none stated | n/a (70c: NFR-06 and ARCH-19 not met) |
| Q5 design load | none (dropped) | none stated | n/a (NFR-12 not met) |
| Q6 maintainability | none (dropped) | `RequestService` has 828 lines and 20 collaborators | n/a (CODE-06, CODE-16 partly met) |
| Q7 recoverability of jobs | none (dropped) | the stuck-evaluation job is covered by JobsIT only | n/a |
| Q8 observability | none (dropped) | JSON logs with trace id; no metrics, no trace export | n/a |

`load.json`: no load test was run, because no decision sets a target. NFR-13 is partly met: QUALITY.md measures coverage and fuzzing, but there is no NFR table with target, measured value and verdict.

### Reuse

`REUSE.md` has one row per catalogue capability. The 70c verdicts:

- **Met:** REUSE-03, REUSE-04, REUSE-05, REUSE-06 and REUSE-09.
- **REUSE-01, partly met:** `ServiceToken.java` hand-writes the client-credentials flow and token cache.
- **REUSE-02, partly met:** there is a hand-written `Base58`, a regex `traceparent` parser, and the eIDAS envelope is unwrapped by guessing key names.
- **REUSE-07, partly met:** `REUSE.md` says the claims are read "with Jackson", but the code uses Nimbus. It lists a CycloneDX plugin that is not in `pom.xml`. It leaves out the own `ServiceToken`, `Base58`, `TraceContext` and `JsonLineFormatter`.
- **Departures justified by E7:** `simpl-http-client`, participant-fe-components, OpenBao and MinIO.

### Main 70c findings

The review covered 153 rules: 57 met, 35 partly, 31 not met, 30 not applicable. Of the 52 MUST rules, 10 are not met.

1. The full API is published on 127.0.0.1:8397 and 8394 and accepts unsigned tokens (OWT-A07 not met). Threat S1 "done" overstates this.
2. Approval calls the Identity Provider and the Security Attributes Provider inside the transaction, with no compensation. Dependency failures (`ApiException`) are never logged (CODE-20, OWT-A10, threat E2).
3. Resource use is not fully bounded (NFR-05, ARCH-14).
4. `REUSE.md` is inaccurate (REUSE-07).
5. There is no formatter, linter or CI (CODE-01, CODE-03, CODE-04, CODE-54, CODE-55, OPS-37), and client secrets are committed in `compose.yml` (MACH-07).
6. No access-denial logging (OWT-A09, OWASP-10). The eIDAS envelope is unsigned (OWT-A08, D69 dropped).

### Disagreements between 70c and the build's own documents

- 70c scores lower than the build on REUSE-01, REUSE-07, MACH-07, DDD-03, CODE-06, CODE-16, CODE-17, CODE-20, CODE-45, ARCH-14, ARCH-18, ARCH-20, ARCH-30, API-01 and DATA-29.
- `rules-audit.md` wrongly says there is no page-size cap.
- The coverage figure differs between documents: 80.2% in QUALITY.md, 79.7% in DEVIATIONS.md.
- For about 25 rules the build writes "decision overrides rule". 70c agrees the decisions explain them, but scores them on the facts.

### Own tests

- Backend: 12 unit tests and 23 integration tests, all passing.
- JaCoCo: 80.2% lines, 62.9% branches, with a 70% gate.
- UI: 79 vitest tests and 38 Playwright tests, all passing; no UI coverage measure (CODE-10).
- `smoke.sh`: 25 of 25 checks passed on a clean store.
- Mutation score: not measured (no PIT).

### Deviations from the rules

- **Not followed:** 31 MUST, 77 SHOULD, 1 MAY.
  - Main MUST ids: OWT-A03, API-08, API-34, API-59, API-61 (no linter), CODE-01, CODE-03, CODE-04, CODE-10, CODE-11, CODE-12, CODE-13, CODE-18, CODE-19, CODE-22, CODE-37, CODE-39, CODE-40, CODE-41.
- **Overridden by a decision:** 63 rules.
- **Threat-model rows with status gap, owner or partial:** 12 of 20 (S3, T3, T4, I2 and E2 are gaps).

### Scans

Trivy found 0 HIGH and 0 CRITICAL in the dependencies (`deps`) and in every image the build builds: backend, ui, and the derived postgres, stubs and mailpit images. Per target in `scan-summary.md`:

| Target | CRITICAL | HIGH | Build's SECURITY-SCAN.md |
|---|---|---|---|
| ob-factory-run4-backend, ui, postgres, stubs, mailpit (local) | 0 | 0 | fixed |
| ob-factory-run4-apprise-local | 0 | 52 | accepted: no Debian fix; setuptools not importable |
| quay.io keycloak 26.4.7 (scanned under two tags) | 9 | 91 | accepted: version fixed by the IAA slice |
| tier-1-gateway 3.0.5 | 0 | 12 | accepted: the profile forbids changing it |
| caronc-apprise-latest (base) | 0 | 54 | replaced by the derived image |
| postgres-16-alpine (base) | 1 | 25 | replaced by the derived image |
| wiremock-3x (base) | 0 | 34 | replaced by the derived image |
| mailpit v1.34.1 (base) | 0 | 7 | replaced by the derived image |
| nginx-unprivileged 1.29-alpine (UI base) | 1 | 70 | patched in the UI runtime stage |
| node-24-alpine, maven-3.9-temurin-21 (build stages) | 0 and 4 | 22 and 24 | not listed: build-stage images only |
| eclipse-temurin-21-jre-alpine (backend base) | 0 | 12 | patched in the backend image |

The build's "after" total (155 HIGH, 9 CRITICAL) matches the accepted images. One scan target failed in the orchestrator: an image named `(local` could not be parsed (RUN.json, step scans), so one image may not be covered.

## 6. Technology stack, stability, regressions

### Technology stack

`report/stack.md` says: "No `technology_stack` in build.yaml or project.yaml: not checked." The stack was not checked automatically. Read against the build profile, BUILD-LOG.md shows a match:

- Java 21 and Spring Boot 4.1.3 (allowed: "4.1.2 or a newer 4.x patch").
- Maven, Flyway, RestClient and PostgreSQL 16.
- The IAA slice, unchanged.
- Apprise with Mailpit, and WireMock.
- EUI on Angular with generated clients.

This is a manual reading, not a check.

### Stability

The second run changed no result: 0 unstable scenarios.

### Regressions

**Acceptance: blocked.** None of the 16 regressions in the register has a scenario in this suite. The run is not accepted until each is fixed, or a person retires the REG id with an approved or confirmed decision named in `Retired by` of the register.

- Regression scenarios: 0 passed, 0 failed, 0 not run, of 0.
- No REG id failed.
- REG ids without a scenario: REG-001, REG-002, REG-003, REG-004, REG-005, REG-006, REG-007, REG-008, REG-009, REG-010, REG-011, REG-012, REG-013, REG-014, REG-015, REG-016.

Build bugs of section 3 not yet in the register, proposed as candidate regressions:

1. PATCH /onboardingRequests/{id} with no supported field answers 400 and changes nothing. Scenarios: "The NOTARY sends no supported field and nothing changes" and "The applicant sends no supported field and nothing changes" (SIMPL-22405 AC4, AC8). It recurs from run 3.
2. PUT template identity attributes with a structurally invalid code answers 400. Scenario: "An identity attribute code that cannot be valid is refused on a template" (SIMPL-7928 AC3).
3. A new request whose name matches a REJECTED request of the same applicant answers 409 duplicateResource. Scenario: "A rejected request still blocks its organisation name for the same applicant" (D15).
4. The NOTARY "ready for review" mail carries the status label, and the applicant REJECTED mail carries the cause. Scenarios: "Every NOTARY user is told when a request is ready for review" and "The applicant is told when the NOTARY rejects the request, with the cause" (D20).
5. Readiness is DOWN when the store is unreachable. Scenario: "A backend without its store reports not ready" (D30).
6. The procedure update page has no WCAG 2.1 AA `label` violations. Scenario: "The onboarding procedure update page meets WCAG 2.1 AA" (NFR-10).
7. A T2IAA_M user lands on the template pages after login. Scenario: "A T2IAA_M user logs in and reaches the template administration pages" (D27).
8. The applicant detail page shows the applicant's name and e-mail. Scenario: "The applicant data of a created request comes from the account" (SIMPL-23302 AC2).
9. A NOTARY-requested document shows the "revision needed" and "not uploaded" messages. Scenarios: "The NOTARY requests an additional document..." and "A requested document after the revision request..." (SIMPL-4649, SIMPL-13256).
10. A new procedure saved from the UI is listed. Scenarios: "The manager creates a procedure..." and "The manager saves multiline application instructions..." (SIMPL-4747, SIMPL-18234). The cause is still to be confirmed.

## 7. New spec gaps

These go back to step 30 as findings R-nnn.

1. **Expiration timeframe 0 (D12).** D12 now accepts 0 but does not say what it means. Does 0 mean "expire at the next job run", "never expire", or should it be refused, as the first D12 text said?
2. **Roles under E2.** The upstream route table inside tier-1-gateway 3.0.5 decides roles, but it is not an input.
   - Which roles may call DELETE /onboardingRequests/{id}? Today a user with no Onboarding role passes through.
   - Which roles may call GET /onboardingStatus and PATCH /onboardingStatus/{id}? Today T2IAA_M gets 403, against D26.
   - Where D26 and the route table differ, which wins? May the backend add a role check?
   - Please publish the route table under `specs/environment/`.
3. **Security Attributes Provider contract.** D17 checks codes against the SAP catalogue, and SIMPL-8227 and SIMPL-8228 show a list from it. There is no consumed contract (catalogue path, assign path, body). Please add it to `specs/consumed-api/`.
4. **PUT semantics.** Does PUT on /mimeTypes/{id} and /onboardingProcedureTemplates/{id} replace the whole resource, so that an absent `value` is refused and absent `applicationInstructions` are cleared (D57)? Or does it merge, keeping absent fields?
5. **E-mail format (D20).** Must the e-mails have an HTML part? Or is plain text, with no escaping needed, acceptable?
6. **eIDAS in the test environment.**
   - Should the IAA slice offer an eIDAS link on the onboarding login page (SIMPL-22684 AC2, SIMPL-246 AC1)?
   - Should it map `idp` to the UI client as well as to `onboarding-tests`? Without that, SIMPL-20243 AC1 to AC4 cannot pass in the UI.
7. **Readiness (D30).** The amendment ("follow upstream's actuator") and the original text ("readiness fails when the database is unreachable") can be read differently. Please confirm that the database belongs in the readiness group.
8. **identityAttributes on template create.** The published schema requires the field. D17 removed the non-empty rule. Confirm that the field is required on POST and that an empty list is valid.
9. **Error codes missing from the contract.** The fuzz run shows the OpenAPI lacks the 400, 404 and 409 answers that D5, D21 and D4 require, the gateway's 403 body, and a problem schema that allows `traceId`. Should CORRECTIONS.md add them, so the contract and `fuzz-known.yaml` agree with the decisions?
10. **Credential id before approval (step 45, question 1).** May credentialId be set before APPROVED? D18 says 409, but SIMPL-22405 AC1 sets no status condition.
11. **evaluateFaultRules outside IN_REVIEW (step 45, question 2).** Should it answer 400 or 409? The build chose 400 (DEVIATIONS.md section 5); D7 says 409.
12. **Unknown template and template in use (step 45, question 3).** Does GET of an unknown template answer 204 or 404? Does removing a document template that a rule uses answer 409 or 422?
13. **The term for the automatic EVALUATING to IN_PROGRESS move (D7).** D7 says "temporarily rejected", the glossary says "returned for correction", and the SIMPL-19833 mail template uses the status label. Which term appears in the UI and the e-mails?
14. **Host exposure of the API (E5, 70c finding 1).** May the backend API be published on a host port at all? Or should only the management port be published, with the eIDAS-off and store-down instances reached through the gateway?
15. **Logging of failed dependency calls (70c finding 2).** Should a failed IdP or SAP call during approval be logged with the request id? And should template and rule changes go to the business log (threat T4, SIMPL-32181)?

## 8. Compared with earlier runs

| Measure | Run 3 (4 Dec 2026) | Run 4 (9 Dec 2026) |
|---|---|---|
| Scenarios | 1,009 passed, 49 failed, 22 not run, of 1,080 | 420 passed, 43 failed, 29 not run, of 492 |
| Live criteria with a scenario | 491 of 495 (99%) | 480 of 530 (91%) |
| Live criteria all passing | 434 of 495 (88%) | 414 of 530 (78%) |
| Decisions all passing | 29 of 77 | 18 of 78 |
| Load targets | all passed (20.1 rps) | not run: Q1 to Q8 dropped |
| Fuzz | 1 server error, 9 findings (direct) | 0 server errors, 82 findings (through the gateway, all checks) |
| HIGH and CRITICAL in shipped images | 0 (5 HIGH in test Keycloak) | 0 in own images; 155 HIGH and 9 CRITICAL in mandated third-party images |

- **Why the suites differ.** Run 3 followed the decided contract and its own token checks. Run 4 follows upstream (E2, settled decisions O44), so its suite is about half the size and checks different behaviour. The pass rates are not directly comparable.
- **Lessons applied from run 3.** The log reader now uses `LOGS_CMD`. The business-log scenarios, which lost 19 API scenarios in run 3, now give 6 passed, 0 failed, 1 not run.
- **Repeat failures.** Two failures recur from run 3:
  - The empty PATCH is accepted (SIMPL-22405, build bug B1).
  - "Rules that ended in error can be retried" fails again (SIMPL-8226/AC1, test race T4).
- **Upstream comparison.** The upstream experiment (experiments/upstream/REPORT.md) ran run 3's suite on onboarding-be 3.0.4. It found that the upstream backend checks no token and no role, which led to E2. Run 4's suite has not yet been run on upstream. That is the next step the experiment names, and it would show which of G1 to G6 upstream shares.
- **Run conditions.**
  - The UI step (60) hit an account usage limit but completed its results.
  - The scan step failed on one image name.
  - The AI risk record is level 1 (public inputs), minimal tier, provisional, confirmed by Barry Nauta on 9 Dec 2026.

## AI use

Added by the engine (pipeline/run.py), not by an agent. Classification provisional, to confirm against the AI@EC risk-level guidance.

- EU AI Act tier of the system built: minimal
- Data level fed to AI: 1 (Publicly available (PA))
- Providers: anthropic-api (external-corporate)
- Models used by the agent steps: default
- Confirmed by: Barry Nauta, 9 Dec 2026
- Last human eye: this report and the build are AI output until a person has checked them (CNECT condition 6).

© European Union 2026. Some content was created using Claude Code (Anthropic).
