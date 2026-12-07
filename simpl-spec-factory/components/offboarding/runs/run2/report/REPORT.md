# Offboarding run 2: final report (Simpl-Open, `offb-factory-run2`)

## 1. In short

The build is the Offboarding backend (`offboarding-be`: Spring Boot 4.2.0, Java 21, PostgreSQL 16, Kafka outbox). It also has the Vue 3 UI for OFFB-18, OFFB-19, OFFB-20 and OFFB-27, and a test stack (Keycloak, WireMock stubs, 61 participant agents with mTLS).

It scored well but not clean:

- **Scenarios:** 264 passed, 13 failed, 3 not run, of 280 (94% passed).
- **Live criteria:** 187 of 210 (89%) have all their scenarios passing. 204 of 210 have at least one scenario.
- **Fuzzing:** clean. 0 findings on 7 operations.
- **Load:** all six operations are within their p95 targets, with 0 errors.
- **Scans:** 0 HIGH or CRITICAL in the dependencies and all own images. The open findings are in two upstream test images (Kafka, Keycloak).

What the 13 failures mean:

- **UI:** 5 failures, all real gaps between the build and the criteria.
- **415 versus 400:** 4 failures share one cause. The build answers 400 where the contract says 415.
- **Expired token:** the build accepts a token after it expired.
- **Credentials:** 2 failures on credential handling in OFFB-9, cause not yet shown.
- **No-body scenario:** the decisions do not settle the expected answer for it (spec gap).
- **Not run:** the 3 not-run scenarios stopped on a step error without a message. By my reading of the step code, they are probably suite faults in scenarios step 45 changed and did not run.

What the build does not show:

- The design review found rule gaps the black-box suite cannot see: no container limits (NFR-05), no correlation-id propagation (MSV-09), no CDM, glossary, threat model or AsyncAPI copy, and own HTTP code where the catalogue offers `simpl-http-client` (REUSE-05).
- The availability target Q104 was not measured.

## 2. Results

### Scenarios

**280 scenarios: 264 passed, 13 failed, 3 not run.** The suite ran 17 feature files plus the store-down and accessibility runs. Scenarios tagged `@wip` are not counted in the 280 (OFFB-2/AC5, OFFB-11/AC18, OFFB-25/AC22 and AC23).

| Feature | Passed | Failed | Not run |
|---|---|---|---|
| OFFB-1 off-board when all checks pass | 7 | 0 | 0 |
| OFFB-2 role IATTR_M | 14 | 1 | 0 |
| OFFB-3 refusals | 34 | 3 | 1 |
| OFFB-4 lock | 9 | 0 | 0 |
| OFFB-5 contract check | 17 | 0 | 0 |
| OFFB-6 resource description check | 5 | 0 | 0 |
| OFFB-7 unperformable checks | 16 | 0 | 0 |
| OFFB-8 stopped | 7 | 0 | 0 |
| OFFB-9 interrupted and repeat | 12 | 2 | 1 |
| OFFB-10 Tier 1 accounts | 8 | 0 | 0 |
| OFFB-11 records | 16 | 1 | 1 |
| OFFB-12 e-mail | 10 | 0 | 0 |
| OFFB-25 forced request | 36 | 1 | 0 |
| OFFB-26 forced confirm | 17 | 0 | 0 |
| Health, metrics, limits, response form | 8 | 0 | 0 |
| UI (OFFB-18, 19, 20, 27) | 42 | 5 | 0 |
| Accessibility (NFR-10) | 3 | 0 | 0 |
| Store down (OFFB-3/AC7, E108) | 3 | 0 | 0 |
| **Total** | **264** | **13** | **3** |

### Per tag kind

Tags overlap, so the rows do not add up to 280.

| Tag kind | Scenarios | Passed | Failed | Not run |
|---|---|---|---|---|
| Criterion (`AC_`) | 270 | 254 | 13 | 3 |
| `negative` | 119 | 112 | 6 | 1 |
| Decision D | 94 | 88 | 5 | 1 |
| Decision E | 75 | 72 | 3 | 0 |
| Quality Q | 4 | 4 | 0 | 0 |
| Rule tags (API-, OWASP-, NFR- and others) | 85 | 81 | 4 | 0 |
| `ui` (47 in the UI feature, 3 accessibility) | 50 | 45 | 5 | 0 |
| `slow` | 23 | 22 | 1 | 0 |

The not-run counts are my assignment of the 3 step-error scenarios to tags. `verification.md` gives the total only.

### Live criteria (210)

- 187 have all scenarios passing.
- 13 have a failing scenario: OFFB-2/AC4, 3/AC12, 3/AC13, 9/AC2, 9/AC6, 9/AC8, 11/AC4, 19/AC13, 20/AC8, 20/AC9, 20/AC11, 25/AC9, 27/AC4.
- 4 have scenarios but none passed or failed, because the scenario did not run: OFFB-3/AC4, 9/AC9, 11/AC3, 11/AC12.
- 6 have no scenario (section 4).
- 148 criteria are retired by a decision (D102, D117, D118) and are not counted.

### Decisions (40)

- 21 have all scenarios passing.
- 4 have a failing scenario: D103 (2 failed), D116 (3), E109 (2), E111 (1).
- 15 have no scenario of their own. These are mostly scope or "behind the stub" decisions: D102, D104, D107, D110, D117, E102, E103, E104, E110.
- Q101, Q102 and Q105 are measured by the load test, Q104 and Q106 are not covered by the suite. See section 5.

## 3. Failures

### Scenario failures

| # | Scenario | Criterion, decision | Cause | Class |
|---|---|---|---|---|
| F1 | An expired token is refused with 401 | OFFB-2/AC4, E111, OWASP-08 | The call with a 5-second token that had expired got 201, not 401. I found no clock-skew setting in the backend source. Spring's default JWT skew is 60 seconds, so that is the likely cause. | Build bug (cause inferred) |
| F2 | A body that is not application/json gives 415, rows text/plain and application/xml | OFFB-3/AC13, API-38 | The build answers 400 `invalidInput` "not valid JSON". The criterion, the order note (token, role, body 415/413/400) and `offboarding-v1.yaml` all say 415. | Build bug and reading gap |
| F3 | Same check in the record scenario, row @1.3 | OFFB-11/AC4 | Same cause as F2. | Build bug and reading gap |
| F4 | A request body that is not JSON gives 415 | OFFB-25/AC9, API-38 | Same cause as F2, on the forced-request operation. | Build bug and reading gap |
| F5 | No body at all gives 400 | OFFB-3/AC12 | The build answers 415 `unsupportedMediaType`. AC12 only lists "a body without reason". The decisions do not say what a call with no body and no Content-Type gets. The build's 415 is defensible, and this scenario is the test writer's own reading. Step 45 did not flag it. | Spec gap (R-001) |
| F6 | A credential found REVOKED just before its revocation is skipped and not counted | OFFB-9/AC6, D103, A25 | The attempt reports `revokedCredentials` 2, expected 1. The A25 note says a credential found REVOKED is not counted. `DEVIATIONS.md` says the build implements that. The reports do not show the stub state at the read. | Build bug, unless the stub flip failed. Rerun with the stub journal. |
| F7 | Every revocation fails, the credentials stay suspended, and the repeat finishes without checks | OFFB-9/AC8, AC2, D103 | The step "stub shows credential 1 as SUSPENDED and credential 2 as SUSPENDED" failed with no message. The reports do not give the cause. The suite keeps credential state in the stub, which E113 does not cover (suite review question 5). | Undetermined, spec gap candidate (R-005) |
| F8 | UI OFFB-19 AC13: session ended, closing leads to the login | OFFB-19/AC13, E109 | After the 401 text, Close sends no request to Keycloak and the page stays. | Build bug |
| F9 | UI OFFB-20 AC8 and AC9: disabled actions show a reason | OFFB-20/AC8, AC9, D116 | The reason is a `title` and screen-reader text. It is not visible on keyboard focus. The criteria and P2 say hover and keyboard focus. | Build bug and reading gap |
| F10 | UI OFFB-20 AC11: unknown status dropped, a note says so | OFFB-20/AC11, D116 | The build reads the URL parameter `status=`. The specs (U9) say `statuses=`. With `statuses=SUSPENDED` there is no note and the value is not dropped. | Build bug and reading gap |
| F11 | UI OFFB-27 AC4: review dialog content | OFFB-27/AC4, E109 | The dialog shows requester, time, reason and expiry. It does not show the checks that could not be performed. | Build bug |

AC8 and AC9 are separate scenarios, so F9 stands for 2 failures. The 13 failures are F1, F2 (2 rows), F3, F4, F5, F6, F7 (with F6 these are the 2 OFFB-9 failures), F8, F9 (2), F10 and F11.

### Scenarios not run (3)

Each stopped on a step error with no message. The reports hold no cause, so these are readings of the step code. Step 45 says it changed or added scenarios and "did not run" them.

- **"A participant id that is not a UUID gives 400 invalidInput" (OFFB-3/AC4):** the step "no neighbour stub received any call" errored. Step 45 (SR-08) added this step to the scenario. The scenario creates no participant, so the step probably has no participant context. Probable test bug.
- **"A credential still VALID after a failed suspension is suspended, read, then revoked" (OFFB-9/AC9, D103):** the step "credential 1 was suspended, then read, then revoked" errored. The step looks for a READ after the SUSPENDED entry in the stub journal and raises if there is none. A missing read could be a build fact. Cause open.
- **"An INTERRUPTED attempt reads as it was answered, also after later attempts" (OFFB-11/AC3, AC12):** the step "the attempt differs from the first attempt" errored. It uses `context.first`, which another step sets, and the scenario never runs that step. Probable test bug.

Step 45 flagged none of the 13 failures. It gave 5 major findings and 7 minor ones. SR-01 (UI scenarios are text only) was rejected by the test writer and later covered by step 60. SR-09 (no client-role user) stayed `@wip`. The other 10 were fixed.

### Fuzz findings

The fuzz run (Schemathesis, 7 operations, 30 examples, seed 1) gave 0 failed checks, 0 findings and 0 server errors. Nothing was explained by a decision.

The build's own fuzzing in step 5 had found 5 server errors (500 for a multipart Content-Type without boundary and for an empty query parameter name). They were fixed by mapping unreadable requests to 400. That mapping may be what produces F2: the 400 for any unreadable body (see R-001).

## 4. Traceability

- **With a passing scenario:** 187 of 210 live criteria (89%).
- **With a scenario at all:** 204 of 210 (97%).
- **With code according to the build's `TRACEABILITY.md`:** 223 rows, every one naming an implementing class. That covers all 210 live criteria and the 13 retired ones. This is a naming claim. The build says it did not read the suite, and several rows share one "Implemented in" text for a whole story.

Criteria with no scenario:

| Criterion | Reason |
|---|---|
| OFFB-2/AC5 | `@wip`. E101 has no user whose token holds IATTR_M only as a client role. |
| OFFB-11/AC15 | Not testable from outside: a log line and a database-role refusal. |
| OFFB-11/AC18 | `@wip`. The PostgreSQL container name is not in the build profile. |
| OFFB-12/AC8 | A build-gate check of the AsyncAPI file, not behaviour. |
| OFFB-25/AC22 | `@wip`. The request date cannot be set from outside. |
| OFFB-25/AC23 | `@wip`. Same reason as AC22. |

## 5. Quality of the build

### Quality targets

| Q | Target | Measured | Verdict |
|---|---|---|---|
| Q101 response time | p95: offboard and confirm at most 3 s; get and list at most 300 ms; create and cancel at most 500 ms; error rate below 0.1% | `load.json`: offboardParticipant 52 ms (656 calls), getOffboarding 12 ms, listForcedOffboardingRequests 12 ms, createForcedOffboardingRequest 12 ms, cancelForcedOffboardingRequest 12 ms, confirmForcedOffboardingRequest 12 ms. 0 failures in 3,000 requests. | Met. Confirm, cancel and create were measured on their decided 404 and 409 paths only, because the default mappings give no forceable participant. The backend ran without the 1 vCPU and 1 GiB limit, so the measurement does not show the target configuration. |
| Q102 throughput | 5 requests per second for 10 minutes, 1 off-boarding per second | 4.97 requests per second over 10 minutes, 656 off-boardings (about 1.1 per second) | Met within 1%. The rate comes from the load generator, not from a service limit. |
| Q103 limits | 16 KiB body, reason 20 to 2000, 20 agents, one pending request, pool 10, container 1 vCPU and 1 GiB | 3 scenarios pass (body, reason, agent limit). Pool and container limits not observable from outside. Design review: no container limits in `docker-compose.yml`. | Partly met. The container limits are not met (NFR-05) and the build had Q103 as input (reading gap). |
| Q104 availability, RTO, RPO, backup | 99.5%, 4 h, 24 h, daily dump, restore checked in step 70 | Not measured. No dump, drop and restore check in this run. No backup statement in the docs (NFR-06 not met). | Not measured |
| Q105 design load | 1,000 participants, 5 concurrent operators, stateless, 2 instances | Load test above; OFFB-4/AC2 runs two instances (scenario passes). | Met as far as measured |
| Q106 maintainability | Line coverage at least 80%; mutation at least 60% on domain; static analysis without HIGH; complexity at most 10 per method, at most 50 lines | JaCoCo 80.7% lines (1,279 of 1,584), 65.4% branches. PIT on the domain package 83% (91 of 109 killed; test strength 88%). SpotBugs 0 at High. Complexity and method length not measured. | Met for coverage, mutation and static analysis. Complexity and method length not measured. The design review calls `OffboardingService` (406 lines) and `Neighbours` (358) the likeliest to mix duties and did not read the service. |
| Q107 jobs and shutdown | Graceful shutdown within 20 s; recovery job after a crash; outbox relays after restart | Recovery scenarios (OFFB-9/AC11, 4 scenarios) and outbox restart (OFFB-12/AC6) pass. Config has `server.shutdown: graceful`, 20 s. Shutdown timing not tested. | Partly measured: jobs met, shutdown not tested |
| Q108 observability | JSON logs with trace id, full attempt record in log, metrics per operation, refused-call counter, job metrics | Metrics and refused-counter scenario passes. JSON logs exist. The correlation id stops at the edge: not sent to neighbours, agents or Kafka, and job logs carry none (MSV-09, NFR-08 partly met). | Partly met |
| NFR-13 (load measured) | A load test, or listed as not measured | `QUALITY.md` listed "no load test run by the build". The step 70 load test ran and is in `load.json`. | Measured in step 70. The design review judged it partly met from the build's own listing. |

### Reuse

`REUSE.md` lists Spring Boot, Flyway, Resilience4j, Apache HttpClient 5, Micrometer, PrimeVue (unstyled) and Tailwind. It states: "no Simpl library code was available or read".

The design review (70c) judged:

- **Met:** REUSE-01, 02, 04, 06, 09.
- **Partly:** REUSE-03, REUSE-07.
- **Not met:** REUSE-05. `simpl-http-client` is in the catalogue and the build wrote its own `HttpJson` and its own mTLS client. `participant-fe-components` was replaced by raw PrimeVue. The reason given ("not available here") was not a checked catalogue entry.
- **REUSE-07:** `REUSE.md` has no per-capability decision (gateway, OpenBao, http-client, EJBCA, MinIO), and it names Keycloak 26.5 while compose and `DEVIATIONS.md` say 26.7.

### Main design review findings

70c reviewed 143 rules. It did not read `OffboardingService` or the UI code, so UX-01 and CODE-06/09/16/17 are only partly judged.

1. **No container limits** in compose: no memory or CPU cap, no `restart`, no `stop_grace_period`; Tomcat and the executor are unbounded (NFR-05, ARCH-14, MACH-09).
2. **The reuse catalogue was not honoured** (REUSE-05, SEC-12/13, SEC-15). SEC-12/13 (gateway) and the participant libraries cannot be met in a stack-only build, so those rows are not failures of the build alone.
3. **The correlation id is not propagated** (MSV-09, NFR-08, CODE-20, CODE-30).
4. **Required documents are missing:** glossary, CDM, LDM, PDM (DDD-03, DATA-01..03, 17, 19..25), AsyncAPI file (API-62), threat model (OWASP-05, SEC-01/02), availability, RTO, RPO and load statement (NFR-06, NFR-12).
5. **Documents and code disagree:** the Keycloak version in `REUSE.md`. `QUALITY.md` does not mention the missing limits.
6. **Management port:** port 8081, mapped to 8487, uses a `permitAll` chain. The review says it must stay unpublished in production (OWT-A02 met, with a risk).

Group totals: about 27 of about 55 MUST rules met, about 13 partly, about 11 not met. Of about 88 SHOULD rules, about 38 met, about 22 partly, about 15 not met. DATA is 0 met and 26 not met, because no CDM exists.

The reviewer disagreed with the build documents in two places: the REUSE-05 reasoning (above), and the silence of `QUALITY.md` and `DEVIATIONS.md` on limits, correlation and availability. It also did not read `TRACEABILITY.md` or `BUILD-LOG.md`.

### Own tests

- **Backend:** 25 tests: `DomainTest` (10), `ClientRulesTest` (2), `FiltersTest` (2), `OffboardingApiTest` (11, Testcontainers Postgres and WireMock neighbours). `mvn verify` is green. The gate fails below 80% line coverage.
- **Weakest covered parts:** the `AgentClient` TLS path, the `OutboxRelay` publish path and some 503 branches. These are covered by the stack smoke test only.
- **UI:** 23 Vitest tests, one per problem type, and a Playwright end-to-end run of 6 of 6.
- **Smoke:** `smoke.sh` passes (201 COMPLETED, 403 for `other1`, 401 without token).

### Deviations from rules

The build records 4 deviations from the profile in `DEVIATIONS.md`, none by rule id:

1. Participants subnet is 198.18.2.0/24 because the machine already holds 198.18.0.0/24 (E112 names the range).
2. WireMock is the Ubuntu image, because the alpine tag has no arm64 build.
3. Keycloak 26.7 and Kafka 4.2.0, chosen for fewer Trivy findings.
4. Audit retention (m24, `OFFBOARDING_AUDIT_RETENTION`) is configuration only. Deleting expired entries needs a DELETE grant that the insert-only store rule forbids. This touches ARCH-17..20, which the design review rates partly met.

The design review adds deviations the build did not list. Not met (NFR-05, NFR-06, NFR-12, REUSE-05, DDD-03, OWASP-05, API-01, API-62, CODE-21/52, CODE-45) and partly (MSV-09, NFR-08, MACH-07, OWT-A04, A07, A09, REUSE-07).

### Scan results

Independent Trivy (`scan-summary.md`), HIGH and CRITICAL:

| Target | CRITICAL | HIGH |
|---|---|---|
| Dependencies | 0 | 0 |
| backend, ui, certgen, stubs, agents, agents-tls, postgres | 0 | 0 |
| kafka | 0 | 19 |
| keycloak 26.7 | 2 | 17 |

The `sha256-` entries in the summary are the same images by digest. They repeat the same counts.

`SECURITY-SCAN.md` says it fixed the dependency findings and every own image to 0 HIGH and CRITICAL. It accepts Kafka 4.2.0 (19 HIGH, libraries inside the upstream distribution) and Keycloak 26.7 (17 HIGH, 2 CRITICAL, UBI base and distribution packages, no package manager). Reasons given: test-only, reachable on the stack network and localhost. The independent scan matches those numbers exactly. Nothing was hidden and nothing new appeared.

## 6. New spec gaps

These go back into step 30 as findings.

- **R-001:** What does `POST /v1/participants/{id}/offboardings` and the forced-request POST answer for no body and no Content-Type: 400 `invalidInput` (OFFB-3/AC12 reading) or 415 `unsupportedMediaType` (order note, API-38)? And what for a body with Content-Type text/plain whose content is not valid JSON: 415 first or 400? (F2, F5.)
- **R-002:** Does the confirm, the Accept check and the same-operator check read participant P first? Step 45 SR-02 and SR-03 relaxed the scenarios, but the decisions still do not say. The OFFB-3/AC5 and OFFB-26/AC2 and AC12 wording ("nothing is checked or changed") should name the read.
- **R-003:** Add to E101 a user or client whose token holds IATTR_M only as a client role, for OFFB-2/AC5.
- **R-004:** Add the PostgreSQL container name (for example `POSTGRES_CONTAINER`) to the build profile, for OFFB-11/AC18.
- **R-005:** Extend E113 to say whether the Identity Provider stub keeps credential state (VALID to SUSPENDED to REVOKED). The suite relies on it for OFFB-9/AC2, AC6, AC8 and AC9 (suite review question 5). The failures F6 and F7 cannot be classified until this is settled.
- **R-006:** Give a way to set the request date for the forced-request expiry (OFFB-25/AC22 and AC23): a clock header, a test endpoint, or a fixed test date in the stack. State A36 once: "third working day" gives Thursday 00:00 in AC22, and a reader could take Wednesday.
- **R-007:** State the clock-skew tolerance for token expiry (OFFB-2/AC4, E111). Zero seconds, or a stated value? F1 depends on it.
- **R-008:** Audit retention (m24) against the insert-only role (E104): which component deletes expired attempt entries, and with which grant? `DEVIATIONS.md` item 4 shows the two decisions cannot both be met by the service alone.
- **R-009:** The participants network range (E112) is fixed at 198.18.0.0/24 and collided with another project. Allow a configurable range in the build profile, or say which collisions the build may avoid.
- **R-010:** Which rules apply to a stack-only build? SEC-12/13 (gateway), CODE-45, ARCH-22/23 and OPS-17/29 cannot be met without a platform (design review finding). Also say which documents the build must ship: CDM, glossary, threat model, AsyncAPI copy, availability and RTO/RPO statement (DATA-01..03, DDD-03, OWASP-05, API-62, NFR-06, NFR-12).
- **R-011:** Name how Q104 and Q107 are measured in step 70: the dump, drop and restore check was not run, and graceful shutdown within 20 s has no timing or signal in the profile.
- **R-012:** What counts as a circuit-breaker failure for the per-agent breaker (a 500, a connection reset, a retried 503)? The scenario uses a reset and loops up to ten attempts (COVERAGE question 8).
- **R-013:** Is the correlation id to be accepted from the caller, passed to every neighbour call and Kafka message, and set in job logs (MSV-09, NFR-08, Q108)? The decisions say "trace id" only.
- **R-014:** May accepted third-party image findings (Kafka 19 HIGH, Keycloak 2 CRITICAL and 17 HIGH, both test-only) stand with a reason, or must the stack use patched images?
- **R-015:** How is the UI judged (D102, suite review question 4)? D109 to D111 give no browser-test rule, so it is unclear whether the 5 UI failures count against the build verdict.

## 7. Compared with earlier runs

`RUN.json` names run 1: 275 of 306 scenarios and 179 of 199 live criteria, after the harness addendum. I could not read the run 1 files, so I do not know whether "275" is a passed count. I quote it as given. Run 2 has a new input set (358 criteria, 210 live) and new decisions D116 to D119 and E111 to E113.

| | Run 1 (as quoted) | Run 2 |
|---|---|---|
| Scenarios | 275 of 306 | 264 passed, 13 failed, 3 not run, of 280 (94% passed) |
| Live criteria | 179 of 199 | 187 of 210 with all scenarios passing (89%) |

The percentages are close. The runs are not like for like: the inputs changed, and run 2 runs the UI in a real browser (47 UI scenarios, 5 failed). No per-criterion comparison was possible. The run 1 lessons in `RUN.json` (resolve placeholders, null bodies, journal filters, Kafka client options, stub contract validation) appear to hold: no scenario failed from a step-setup, stub or Kafka-client cause. The 3 not-run scenarios are a new kind of fault: step errors in scenarios changed after the review.
