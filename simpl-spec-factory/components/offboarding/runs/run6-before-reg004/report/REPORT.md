# Build report: Offboarding (offboarding-be and offboarding-fe), simpl-open-offboarding-run6

## 1. In short

The factory built the Offboarding service (`offboarding-be`, Spring Boot on PostgreSQL, Kafka and Keycloak) and its Angular micro-frontend (`offboarding-fe`). All 306 scenarios passed: 306 passed, 0 failed, 0 not run, of 306. A second run showed no unstable scenarios.

**The run is blocked, not accepted.** REG-004 is in the regression register and has no scenario. The fuzzing finding that created it is also open: GET `/participants/{participantId}/forcedOffboardingRequests` answers 500 on an undeclared Content-Type.

Four other things need a person's attention.
- Backend unit coverage is 33.6% against an 80% target, and no mutation test ran.
- Q101 is missed for `listForcedOffboardingRequests`: p95 is 310 ms against 300 ms.
- Four operations show an error rate of about 30% in `load.json`, and the reports do not say why.
- The stack matches the technology stack in all 46 checks.

The pass rate is high, but it only covers what the suite asks. 44 of 92 decisions have no scenario, mostly stack and profile decisions.

## 2. Results

**Scenarios: 306 passed, 0 failed, 0 not run, of 306.**

| Source | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| API run (`api.json`) | 253 | 0 | 0 | 253 |
| Store-down run (`store-down.json`) | 2 | 0 | 0 | 2 |
| Browser run (`ui.json`) | 51 | 0 | 0 | 51 |
| **All** | **306** | **0** | **0** | **306** |

**Per feature** (all passed, none failed, none not run):

| Feature | Scenarios |
|---|---|
| OFFB-1 | 7 |
| OFFB-2 | 14 |
| OFFB-3 | 27 |
| OFFB-4 | 10 |
| OFFB-5 and OFFB-6 | 24 |
| OFFB-7 and OFFB-8 | 28 |
| OFFB-9 | 17 |
| OFFB-10 | 11 |
| OFFB-11 | 25 |
| OFFB-12 | 12 |
| OFFB-25 | 35 |
| OFFB-26 | 15 |
| Regressions (API part) | 5 |
| Cross-cutting | 22 |
| Restore | 1 |
| Store-down | 2 |
| UI stories OFFB-18, 19, 20 and 27 | 47 |
| Accessibility | 3 |
| REG-003 (browser) | 1 |

**Per tag kind.** A scenario can carry several tags, so these rows overlap. Every row has 0 failed and 0 not run.

| Tag kind | Passed, of total |
|---|---|
| Criterion tags (`@AC_...`) | 279 of 279 |
| Decision tags (D and E) | 151 of 151 |
| Quality (Q101, Q103, Q104, Q107) | 10 of 10 |
| Regression (`@REG`) | 6 of 6 |
| Rule tags | 51 of 51 |
| `@ui` | 51 of 51 |
| `@a11y` | 4 of 4 |
| `@negative` | 174 of 174 |
| `@slow` | 29 of 29 |
| `@docker` | 8 of 8 |
| `@store-down` | 2 of 2 |

The rule tags are ARCH-34 (1), BLG-err-problem (12), BLG-err-sanit (1), NFR-04 (6), NFR-08 (1), NFR-10 (4), OWA-API10 (3), OWA-API3 (17), OWA-API8 (1), OWASP-04 (1) and OWASP-10 (1).

**Criteria:** 148 are retired by a decision. Of the 210 live criteria, 208 have a passing scenario, 0 have a failing one and 2 have no scenario (not run).
- The two without a scenario are OFFB-2/AC5 and OFFB-12/AC8.
- OFFB-2/AC5 is replaced by D154. Only the own-client-role half has a scenario, because the test profile has no user holding IATTR_M as a client role of another client.
- OFFB-12/AC8 is a build-gate check of the AsyncAPI artefact (D155), not behaviour of the running service.

**Decisions:** 48 passing, 0 failing, 44 with no scenario (not run), of 92.
- Most of the 44 are stack or profile decisions (D101, D102, E102, E104 and similar).
- D126 and D147 (only the open breaker is tested, not the count of 5 failures) and D139 and D140 (trace context and event id) are left out on purpose, with reasons in `COVERAGE.md`.

**Caveats on these numbers.**
- `RUN.json` records an error on the UI step: "agent ui_60 ended with an error: You've hit your 5-hour limit". The browser results in `ui.json` are complete: 51 passed.
- `COVERAGE.md` section 6 says the last browser run had 1 failure, OFFB-18/AC10 (`x_ui.feature:63`): the Back button gives only the browser's own prompt, not the text of `offb.running.leaveWarning`. That scenario passes in the verified run. The reports do not say what changed, so the owner should confirm that the scenario really checks the Back case.
- `behave --dry-run` still lists `x_cross_cutting.feature` as failed without naming a scenario. The test writer did not find the cause. The real run passed all 22 of its scenarios.

## 3. Failures

**Failing scenarios:** none. 0 of 306 failed.

**Step 45 findings the test writer kept.**
- SR-04 (D156 against OFFB-26/AC1 and AC6): the scenarios stay, and they pass. The build returns `forcedRequest` on the confirmation, as the schema and the criteria require. This is a spec gap, listed as gap 1 in section 7.
- SR-07: REG-003 is only a `@ui` scenario. It passed in `ui.json`, so it was checked, but `./run.sh api` alone does not run it.

**Fuzz findings (`fuzz-summary.md`):** 7 operations, 1 failed check, 0 explained by a decision, 1 finding.

| Operation | Check | Answer | Cause |
|---|---|---|---|
| GET `/participants/{participantId}/forcedOffboardingRequests` | ST102, server error on undeclared request Content-Type | 500 "An unexpected error occurred" | **Build bug.** The REG-004 entry gives the trigger: a Content-Type of `multipart/form-data` without a boundary plus a query string makes the servlet container fail while it reads the parameters. |

Not a contract problem: the OpenAPI declares no body for this GET. Not a decision the fuzz list misses: no decision explains it.

The build differs from D120 and AD-15, which say bad requests are refused in problem form. REG-004 says the right answer is 400 `invalidInput` before any parameter is read, never a 500.

This is a reading gap. Build log fix 12 repaired the same class of failure for `GET /v1/openapi.yaml` with `Content-Type: */*` by hiding the header on operations without a body. That fix did not cover a header that cannot be parsed together with a query string. The build's own fuzzing ran 4500 requests over 3 seeds with no 5xx, but this run used seed 1 with 30 examples per operation and found it.

One point is open for the owner: D120's build note puts 415 before 400. REG-004 says 400 for an unparseable Content-Type. Gap 2 asks which applies.

## 4. Traceability

- **Live criteria with a passing scenario:** 208 of 210 (99%).
- **Live criteria with a scenario at all:** 208 of 210 (99%).
- **Live criteria with code, according to the build's `TRACEABILITY.md`:** 210 of 210. Every live criterion names implementing files.
- **Criteria with nothing:** none lack code. OFFB-2/AC5 and OFFB-12/AC8 have code but no scenario (reasons in section 2).
- **The build's own tests:** `TRACEABILITY.md` rates the 210 live criteria as 16 yes, 94 partial, 99 no and 1 not covered. "No" means no automated test of the build's own. The factory suite covers many of these. For example, OFFB-26/AC9 is "no" in the build and has a passing suite scenario. The 99 are therefore a measure of the build's own tests, not of the product.

## 5. Quality of the build

**Quality targets**

| Target | Decision | Measured | Verdict |
|---|---|---|---|
| p95 at most 3 s: `offboardParticipant`, `confirmForcedOffboardingRequest` | Q101 | 730 ms, 1300 ms | Met |
| p95 at most 300 ms: `getOffboarding`, `listForcedOffboardingRequests` | Q101 | 4 ms, **310 ms** | Read met. **List missed by 10 ms.** |
| p95 at most 500 ms: `createForcedOffboardingRequest`, `cancelForcedOffboardingRequest` | Q101 | 330 ms, 410 ms | Met |
| 5 requests per second, 1 off-boarding per second | Q102 | 2790 requests in the 703 s load step; the report gives no rate | Not confirmed. `load.json` has no requests-per-second figure. |
| Error rate in the load run | Q101, Q102 | 29.7% create, 31.4% get, 30.6% list, 34.9% offboard; 0% confirm and cancel | **Unexplained.** The load reports do not say which answers were counted as failures. The latencies may include failed calls. Needs a look before the Q101 figures are trusted. |
| 16 KiB body, reason 20 to 2000 characters, 20 agents | Q103 | 5 scenarios pass (the 20-agent limit is tagged @D145 and passes) | Met |
| Restore from a dump | Q104 | `z_restore.feature` passes | Met |
| Design load and scaling (NFR-12) | Q105 | Not observable through HTTP | Not measured (NFR-13) |
| Maintainability (NFR-09) | Q106 | Not observable through HTTP | Not measured (NFR-13) |
| Graceful shutdown within 20 s, recovery after a crash | Q107 | SIGTERM scenario, recovery scenarios and the REG-002 regression pass | Met |
| Observability (NFR-08) | Q108 | Correlation id and refused-call counter tested; trace context not | Partly measured |

**Reuse (`REUSE.md`).** 4 of 15 catalogue entries are used: identity-provider (Keycloak), relational-store (PostgreSQL), messaging (Kafka) and architectural-patterns. The other 11 are not used.
- Six have no use in this component: RDF store, graph index, object storage, EDC connector, ticketing and the Vue UI components. The UI components are not used because the stack fixes Angular and eUI.
- API gateway, secrets and keys, and certificate authority are not available in a stack-only build (D124, D158).
- `http-client` and `participant-shared-code` are the contested ones. The build says "not available in the build environment" and wrote its own `client/HttpCaller`, `AgentChecker` and `Neighbours`.

Of the Simpl libraries, `simpl-parent` is used. The starter is used partly, with its `AuthServiceAutoConfiguration` excluded. `simpl-api-iaa` is declared but not used in code. `simpl-test-lib` is declared in test scope.

70c rates REUSE-05 as partly met and says the "not available" reason is weak, because `simpl-parent`, `simpl-api-iaa` and the starter resolve from the same repository. It also rates REUSE-07 as partly met: `REUSE.md` is silent on `springdoc` (disabled in config), `mapstruct`, `spring-boot-starter-data-jpa` and `lombok`, and on the own query decoder, PEM parser and CIDR matcher.

**Main 70c findings.** 70c read the code and the build documents but ran nothing. Its DATA, API and UX verdicts are spot checks.
- MUST rules: about 33 met, 13 partly, 2 not met, 2 not applicable. SHOULD rules: about 62 met, 27 partly, 8 not met, 6 not applicable.
- Own infrastructure code where libraries exist: circuit breaker, retry loop, percent decoder `QueryCheck.decode`, CIDR matcher, PEM parser and route table (REUSE-01, 02, 03, 09).
- Default passwords in `application.yaml`: `offboarding-pw`, `offboarding_owner-pw` and `offboarding_retention-pw` (MACH-07, OWT-A04).
- The UI nginx sets no security headers and sends `Access-Control-Allow-Origin: *` on `remoteEntry.js` (OWT-A02, OWA-API8).
- The notification relay (`Jobs.relay`) holds a database transaction across a blocking Kafka send of up to 50 rows. The ShedLock lock (`lockAtMostFor` PT2M) can expire during it and cause duplicate sends (MSV-04).
- `replicaCount: 1` and no PodDisruptionBudget (ARCH-07).
- NFR-13 is partly met: backend coverage is below target and no mutation tests ran.
- `OffboardingService.changes` is 93 lines (CODE-06).
- The build's own documents do not record the relay transaction, the CloudEvents deviation from API-65 or the `Access-Control-Allow-Origin: *` header.

**Disagreements with the build.** 70c finds no rule the build reports as met that is outright not met. Its nearest case is ARCH-07. It rates CODE-11 and CODE-34 to 36 as partly met where the build may say met.

**Own test coverage and mutation.**
- Backend: 32 JUnit tests, 33.6% of lines (domain 83%, client 72%, web 58%, service, store, jobs and config 0%). The target is 80%.
- UI: 75 Jest tests, 89.4%.
- Mutation testing was not run (DEVIATIONS 1).

**Deviations** (`DEVIATIONS.md`, with the rule ids 70c ties to them):
- Own circuit breaker: REUSE-03, CODE-46.
- Low backend coverage and no mutation test: NFR-13.
- Starter auto-configuration excluded, plus `allowTrace` and a firewall that allows any method: REUSE-09, OWT-A02.
- JPA on the classpath but `JdbcClient` in use: REUSE-07.
- Host-built jar, `start-dev` Keycloak, hand-written `remoteEntry.js` and the `Content-Type` hiding gate: no rule id cited.

**Scan results.** Trivy HIGH and CRITICAL, run by the orchestrator, against the build's own `SECURITY-SCAN.md` "After" table.

| Target | CRITICAL | HIGH | Build's own scan |
|---|---|---|---|
| offb-factory-run6-backend, certs, stubs, ui | 0 each | 0 each | Match (0 and 0) |
| deps (`build/work`) | 2 | 3 | **Differs:** the build reports 0 and 0 for `fs work/`. |
| postgres-16-alpine | 1 | 25 | Match, accepted as a third-party test image |
| apache-kafka-4.0.0 | 8 | 97 | Match, accepted |
| quay.io-keycloak-keycloak-26.4 | 9 | 91 | Match, accepted |
| alpine-3.22 | 0 | 7 | Match, base image |
| maven-3.9-eclipse-temurin-21 | 0 | 9 | Match, build stage only |
| nginx-1.31-alpine | 0 | 13 | Match, base image |
| wiremock-wiremock-3.13.2 | 0 | 34 | Match, base of stubs |

The build fixed the findings in its own four images and the UI lockfile. It accepted the third-party test-stack images (Kafka, Keycloak, PostgreSQL), the base images and two Dockerfile misconfigurations (DS-0002, DS-0026) as test-stack only.

The "deps" difference needs a note. All five findings are in `offboarding-fe/node_modules/@eui/cli/lib/skeletons/*/pom.xml`: `spring-webmvc` 6.0.10 (CVE-2026-47884 CRITICAL, CVE-2023-34053, CVE-2024-38816, CVE-2024-38819 HIGH) and `spring-security-web` 6.4.4 (CVE-2026-22732 CRITICAL). These are project templates inside a dev tool. They are not in the delivered images, and the build scan skipped `node_modules`. The scan step also ended with an error (Maven Central answered 429), so this target may be incomplete.

## 6. Technology stack, stability, regressions

**Technology stack:** matches. 46 checks, 0 failed: simpl-parent 3.3.0, Java 21, the required Simpl libraries, Spring starters, ShedLock 7.10.1, `@eui/deps-base` 21.4.4, Jest 30.4.2, no Flyway, no Vue, and every repository file present. No mismatch, so nothing blocks on this.

**Stability:** no unstable scenarios. The second run (`rerun`) gave the same result for every scenario. 0 are counted as failed for instability.

**Regressions.**

**Acceptance: blocked. Regressions without a scenario: REG-004. The run is not accepted until each is fixed, or a person retires the REG id with an approved or confirmed decision named in `Retired by` of the register.**

- Regression scenarios: 6 passed, 0 failed, 0 not run, of 6. The register holds 4 regressions.
- No REG id failed, so no earlier bug came back. REG-001 (microsecond timestamps), REG-002 (recovered attempt logged as an attempt record) and REG-003 (accessible name contains the visible text) have passing scenarios. REG-003 passes only in the browser run.
- REG-004 has no scenario. The register says the right behaviour is 400 `invalidInput` in problem form, before any parameter is read.
- Candidate regressions: the only build bug in section 3 is the REG-004 trigger, which is already in the register. There are no new candidates.

## 7. New spec gaps

These go back into step 30 as findings `R-nnn`. Gaps 1 to 5 come from the build log, 6 to 8 from the suite review and gap 9 from the failures. I could not check which of them steps 20 to 30 already raised.

1. **D156 against OFFB-26/AC1 and AC6.** Does the confirmation answer carry `forcedRequest`? D156 says "no extra forcedRequest member". The schema declares the member, and the criteria need it. Does D156 mean "no member beyond the schema" or "no `forcedRequest` at all"? The build and the suite both read it the first way.
2. **D120 against REG-004.** A GET whose Content-Type cannot be parsed: 415 `unsupportedMediaType` (the D120 order) or 400 `invalidInput` (the REG-004 text)? This is the gap behind the open fuzz finding.
3. **D120, "three POSTs with a body".** Only two operations take a body (start an attempt, create a forced request). Confirmation and cancellation take none. Which three did D120 mean? The build treats only the two as body operations.
4. **D132, "status other than ACTIVE".** Does OFFBOARDING, left by an interrupted attempt, count? The build lets a repeat attempt run on OFFBOARDING and refuses OFFBOARDED with 409 `invalidState`.
5. **Onboarding path.** The specs give a base `/onboarding/v1` and the path `/participants/{id}/tier1Users` without saying how they join. The build uses `/onboarding/v1/participants/{id}/tier1Users`.
6. **D136 names `failedCredentials`, but the schema has only `failedRevocations`.** Which member rises when a credential read fails every time? The new scenario assumes `failedRevocations`.
7. **D149 and D153, short last page.** Does "until a page comes back short" mean a full last page needs one more read? With exactly 100 SUSPENDED credentials the read count differs.
8. **Negative e-mail checks and E107.** The relay interval is PT5S. How long must a test wait to prove no notice was sent? The suite now waits 15 s.
9. **Credential read before revocation.** `GET /credentials/{credentialId}` is called to skip credentials already REVOKED (E116), but the published contract does not say the Identity Provider must support it. Is it required? The stub first lacked it and attempts ended INTERRUPTED.
10. **TRACE and unknown methods (D153).** The 405 with `Allow` on every undeclared method needs container settings (`allowTrace`, a permissive firewall). Should the decision say so, and does it accept the widened surface that 70c flags under OWT-A02?
11. **OFFB-2/AC5, D154 and E114.** The test profile has no user with IATTR_M only as a client role of another client. Should the profile get one, so the replacement case gets a scenario?
12. **OFFB-18/AC10, Back button.** The criterion asks for the leave-warning text on Back too, but a browser cannot show custom text there. Should the criterion be limited to link clicks, or should the build intercept Back? Confirm with the owner how the passing scenario now reads.
13. **Load error rate.** What counts as a failure in `locustfile.py`, and why do four operations show about 30%? Is the Q101 verdict valid with those calls included?
14. **UI-Q1, accessible names.** The padlock in the list and Renew on the detail page (OFFB-20/AC8 and AC9) have accessible names in no decision, so they are not checked in the browser.

## 8. Compared with earlier runs

`RUN.json` names no earlier run to compare against, and no numbers from earlier runs are in the files I read. The register shows REG-002 and REG-003 came from run 5 and REG-001 from earlier. All three now pass. REG-004 is new in run 6, from fuzzing.

## AI use

Added by the engine (pipeline/run.py), not by an agent. Classification provisional, to confirm against the AI@EC risk-level guidance.

- EU AI Act tier of the system built: minimal
- Data level fed to AI: 1 (Publicly available (PA))
- Providers: anthropic-api (external-corporate)
- Models used by the agent steps: default, sonnet
- Confirmed by: nobody yet
- Last human eye: this report and the build are AI output until a person has checked them (CNECT condition 6).

© European Union 2026. Some content was created using Claude Code (Anthropic, models sonnet).
