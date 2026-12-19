# Contract Management run 4: final report

## 1. In short

**What was built.** The factory built two Spring Boot 4 services for Simpl-Open contract management:
- the Contract Manager (port 8085);
- the Contract UI backend (port 8086).

Both run on PostgreSQL, Keycloak, MinIO and Kafka, with one stub service for the neighbours. There is no front end (decision D1), so every UI criterion is tested at the API a UI would call.

**How it scored.**
- The suite has 811 scenarios: **800 passed, 11 failed, 0 not run, of 811.**
- The 11 failures include 2 unstable scenarios, which count as failed.
- Of 141 live criteria, 129 have a scenario and 122 of those pass all their scenarios. 12 have no scenario.
- Fuzzing caused no server errors.
- The verdict in `acceptance.md` is **GOOD ENOUGH**. No hand fix was recorded.

**What it means.**
- Core establishment, validation, lifecycle, query, error-format and security behaviour is in place and tested.
- Two kinds of problem remain. The first is a fix round that traded one failing scenario for two new ones. The second is five failing scenarios whose expectation the decisions do not settle or that the suite misreads.
- The performance load run (section 5) shows a 16% error rate on two operations. It does not feed the verdict, but the build's own quality report says 0 errors. The two need reconciling.

## 2. Results

### Scenarios

| Result | Count |
|---|---|
| Passed | 800 |
| Failed (9 plus 2 unstable) | 11 |
| Not run | 0 |
| Total | 811 |

The first run of the API suite has 797 scenarios: 788 passed and 9 failed. The 14 store-down scenarios all passed. The second run (`rerun`) failed 11. Two scenarios changed result between the runs (section 6), and they count as failed.

### Per feature (API suite, 797 scenarios, unstable scenarios counted as failed)

| Feature | Passed | Failed |
|---|---|---|
| Authentication, roles, API-key scopes, error format and order of checks | 186 | 1 |
| Billing read of active usage contracts | 21 | 0 |
| Contract Clause document upload | 23 | 0 |
| Consent assertion on Provider-side details | 9 | 0 |
| Email notification after a failed Provider-side validation | 9 | 1 |
| Existence check of a usage contract | 32 | 1 |
| Health, metrics, correlation and CORS | 12 | 0 |
| Lifecycle actions after the agreement | 151 | 0 |
| Limits are enforced with a defined error | 11 | 1 (unstable) |
| Offer timeout and establishment timeout | 7 | 0 |
| Overview and details of usage contracts | 46 | 0 |
| The Consumer accepts or rejects the offer | 34 | 0 |
| The Consumer side receives the offer | 24 | 0 |
| The Consumer validates the signed usage contract | 40 | 1 (unstable) |
| The Provider creates the offer | 53 | 0 |
| The Provider signs, stores and the Consumer confirms | 45 | 3 |
| The Provider validates the offer signed by the Consumer | 50 | 1 |
| The circuit breaker protects the counter-party | 1 | 1 |
| A failing dependency gives 500 and leaves the record unchanged | 21 | 1 |
| Usage contract statistics | 11 | 0 |
| Store down (separate run) | 14 | 0 |

### Per tag kind

Tags overlap, so the rows do not add up to the total. Store-down scenarios are not in these counts.

| Tag kind | Passed | Failed |
|---|---|---|
| Acceptance criteria (`AC_`) | 394 | 3 |
| Decisions D | 780 | 11 |
| Environment E | 15 | 0 |
| Quality Q | 14 | 1 |
| Rules (API, NFR, OWASP, ARCH and others) | 274 | 3 |
| `@negative` | 508 | 7 |
| `@serial` | 35 | 2 |
| `@slow` | 12 | 2 |
| `@breaker` | 31 | 2 |

### Criteria and decisions

| Measure | Result |
|---|---|
| Live criteria | 141 |
| With a scenario | 129 |
| With all scenarios passing | 122 |
| With at least one failing scenario | 7 |
| With no scenario | 12 |
| Decisions in total | 73 |
| With a scenario | 58 |
| With all scenarios passing | 40 |
| With at least one failing scenario | 18 |
| With no scenario | 15 |

- **Criteria with a failing scenario:** SIMPL-19824/AC3, SIMPL-19927/AC1, SIMPL-21948/AC1, SIMPL-21948/AC10, SIMPL-21966/AC1, SIMPL-21966/AC2 and SIMPL-21966/AC4.
- **Decisions with a failing scenario:** D6, D11, D14, D16, D17, D18, D19, D20, D28, D29, D31, D32, D33, D40, D41, D42, D55 and Q3.
- **Decisions with no scenario:** D34, D35, D48, D49, D51, E3, E4, E6, E8, E9, Q1, Q2, Q4, Q5 and Q6.
- **Rules tested:** 29 rules had scenarios. API-12, NFR-04 and API-65 to API-73 each have a failing scenario. API-65 to API-73 all sit on one failing email scenario.

### Fix round

The first run had 13 failures. The fix round fixed 6 of them. Of the other 7, 4 were fixed or not fixed in ways described below, and 3 were not build bugs by the code writer's account. The final run has 9 failures, plus 2 that are unstable.

- **Fixed (6):** trace context to the connector (Q7), expired token (D26, E2), UI backend failure on offer receipt (D12, D33), only the connector key delivers an offer (D12, D26, D50), statistics without a valid key (AC_SIMPL-34633_AC2) and wallet failure on accept (D19, D27, D14).
- **Claimed fixed but still failing (3):** the three INITIATED-record scenarios (D6, D18, D40, D41). The code writer reported them fixed after live checks, but the suite still gets 404 (section 3).
- **Left, with the code writer's reason (3):**
  - the two non-JSON scenarios, which the writer called not a build bug because D29 gives 415;
  - the rejected-validation email scenario;
  - the second-accept scenario (D42), which the writer could not verify.
- **A fix broke a scenario that passed before: yes, two.**
  - `A wrong method answers 405 -- @1.28` now answers 401.
  - `Ten failing calls open the breaker and the eleventh does not reach the counter-party` now sends one more call to the counter-party.

## 3. Failures

Classes used below:
- **Build bug:** the build differs from a decision.
- **Test bug:** the suite misreads a decision.
- **Spec gap:** the decision is ambiguous.
- **Reading gap:** the build could have avoided the failure by reading an input it had.

None of the 11 failed scenarios was flagged by step 45 (`SUITE-REVIEW.md`). Its blockers SR-01 to SR-08 were fixed by the test writer, and these scenarios were left alone. Where the cause was not settled from the reports, I say so.

| # | Scenario | Cause | Class |
|---|---|---|---|
| 1 | `A wrong method answers 405 -- @1.28` (D28, D29, API-12) | Expected 405, got 401 on `/contract-ui/v1/contractOffers/{id}`. It passed before the fix round. The fix round changed the 401 rule for operations that take an API key (D24, D26, D50). D28 puts 401 before 405, so the new answer is right only if the caller's credential was invalid. The row's caller would need checking. | Build bug (regression from the fix round), likely. Minor. |
| 2 | `A body that is not JSON is refused and no record is created` (AC_SIMPL-19824_AC3, D11) | Expected 400, got 415. The writer says D29 gives 415 for a non-JSON content type, and D28 puts 415 before 400. AC3 of the story says a body that is not JSON gets 400. The two inputs differ. | Test bug against D28 and D29, and spec gap against AC3. See question N-1. |
| 3 | `Text that is not JSON is refused with 400` (D16, D28) | Same cause as 2, on `PUT /verifications/{id}`. | Same as 2 |
| 4 | `A confirmation that does not fit the state is refused -- @1.2` (D40, D6) | Expected 409, got 404 on `PATCH .../status` for a Provider record in INITIATED. The fix saves the optional `contractAgreementId` and `contractDefinitionId` from the existence-check body. The suite's helper (`p_initiated`) still gets 404, so the id the test uses is not stored. Which side is wrong is not settled. | Test bug or spec gap. Not settled. See N-2. |
| 5 | `The connector ends an establishment that has not been finalised -- @1.1` (D6, D40, D41) | Same cause as 4 (expected 200, got 404). | Same as 4 |
| 6 | `POST issue answers 409 when the usage contract is not validated -- @1.2` (D18, D40) | Same cause as 4 (expected 409, got 404). | Same as 4 |
| 7 | `A rejected validation publishes an email notification to the Consumer` (AC_SIMPL-21966_AC1, AC2, AC4, D20, API-65 to API-73) | The step "participants stub received calls that mention A" fails. D20 says the lookup is `GET /participants/{consumerId}`, which does not carry the negotiation id. The email did go to Kafka. | Test bug (over-assertion). The nine API rules fail only because they are tagged on this one scenario. |
| 8 | `A second accept while the first is still running is refused with 409` (D42, D14) | Expected 409, got 500. The code writer's log reading says the first accept was refused with 400 at once, so no accept was running and the second ran alone into the signer timeout. The writer could not verify the "already running" refusal. The build's own integration test for D42 passes. | Test bug, likely. Not settled. |
| 9 | `Ten failing calls open the breaker and the eleventh does not reach the counter-party` (D32, D33) | The scenario sets the counter-party stub to `FAIL_500`. The fix round narrowed the breaker to count only timeouts, connection failures and 502, 503 and 504. A 500 answer no longer opens it, so the eleventh call goes through. It passed before the fix. | Spec gap (D32 does not say whether a 500 answer counts as a failed call), with a regression from the fix round. See N-3. |
| 10 | Unstable: `A valid signed usage contract is validated, stored in the wallet and finalised` (AC_SIMPL-21948_AC1, AC10, AC_SIMPL-19927_AC1, D16, D17, D19, D40, D55) | In the second run the wallet stub counted 2 `/credentials` calls where the scenario expects 1. | Test, likely (shared stub journal). A double store in the build is possible. Not settled. |
| 11 | Unstable: `A negotiation id of exactly 128 characters is accepted` (D31, Q3, NFR-04) | In the second run the record was already TERMINATED where the scenario expects INITIATED. The establishment timeout (30 s, scheduler every 5 s, E5, E9) ended it first. | Test (timing). |

### Fuzz findings

`fuzz-summary.md`: 13 operations, 14 failed checks, 0 explained by a decision, 0 server errors.

| Finding | Cause |
|---|---|
| ST108 "response violates schema" on 401, on 11 operations (`POST /agreements/search`, `GET /agreements/{id}`, `PATCH .../status`, `GET .../file`, `POST /agreements/{id}/search`, `POST /contractOffers/{id}`, credentials `create` and `issue`, `PUT /contractOffers/{id}/update`, `PUT /verifications/{id}`, `PATCH /contractOffers/{id}/{operation}`) | The build answers a bad credential with an RFC 9457 problem body. The published OpenAPI does not describe that 401 body for these operations. **Contract problem** in the OpenAPI, not a decision miss. The suite checks the 401 shape (BLG-err-problem passes 27 of 27). |
| `GET /health`: ST201 (invalid data accepted), ST203 (missing `X-Api-Key` accepted) | The contract marks `X-Api-Key` as required on `/health`. D52 makes `/health` public. The build follows D52. **Contract problem** with a decision conflict. |
| `GET /health`: ST103 (undocumented 401) | A garbage key on a public endpoint gets 401. The contract does not document it. D52 does not say what a bad key on `/health` gets. **Spec gap.** See N-4. |

No fuzz finding is a server error, so the acceptance check `server_errors` is met.

## 4. Traceability

- **Live criteria with a passing scenario:** 122 of 141 (87%).
- **Live criteria with a scenario at all:** 129 of 141 (91%).
- **Criteria with code, per the build:** `TRACEABILITY.md` maps stories and decisions to code, not criteria. All 25 live stories have code. A share per criterion cannot be computed from it. The build's table says SIMPL-21924 is built only for AC2, and SIMPL-35994 only for the trusted issuer list.
- **Criteria with no scenario (12):**

| Criterion | Reason |
|---|---|
| SIMPL-19933/AC9 | MISSING_CONTRACT_DATA is unreachable (D12). Scenario kept as `@wip`. |
| SIMPL-21948/AC9 | Same reason, `@wip`. |
| SIMPL-21924/AC1, AC3, AC4 | Belong to the Catalogue UI and the connector (D1). |
| SIMPL-21966/AC5, AC6 | No scenario and no note in `COVERAGE.md`. |
| SIMPL-28846/AC4 | No scenario and no note. |
| SIMPL-35994/AC1, AC2, AC11, AC13 | No scenario and no note. |

The 15 decisions without a scenario are listed in section 2. Most are environment or quality decisions. D34 and D35 are naming or order decisions with no scenario.

## 5. Quality of the build

### Quality targets

| Target | Measured | Verdict |
|---|---|---|
| Q1 p95 latency per operation (300 or 500 ms; 2 s for accept) | `load.json`: every operation meets its p95 target (for example `GET usageContract` 19 ms, `PATCH accept` 100 ms). | Met |
| Q2 design load 20 req/s for 10 min, errors under 1% | `load.json`: 599 s at 19.98 req/s, 11,970 requests, 1,952 failures (**16.3%**). `GET uiOffer` failed 1,830 of 1,830. `PATCH accept` failed 122 of 699. The build's `QUALITY.md` reports 0 errors for a 120 s run with a seeded set of 10,000 contracts. | **Not met** in the independent run. Cause not settled: the load script, the build, or the seed (`seededContracts` is 0 in `load.json`). See N-5. |
| Q3 limits | 8 of 9 Q3 scenarios pass. One is unstable (item 11). The design review says the 2 MiB body limit reads only `Content-Length`, so a chunked body is not limited. | Partly met |
| Q4 reliability, backup and restore | The 14 store-down scenarios pass. A `pg_dump` restore is tested (`restore check: OK`). WAL archiving and the MinIO mirror are only described. | Partly met |
| Q5 scaling | Stateless apart from in-memory notification retries (DEVIATIONS 3). ShedLock is in place. No two-replica test. | Not measured |
| Q6 maintainability | Line coverage 93.3% and 91.1% (target 80%). PIT 90% and 100% (target 60%). SpotBugs 0, PMD 0 above limits, Spotless passes. | Met (build's own figures) |
| Q7 observability | `The trace context is passed on to the connector` passes after the fix. Trace export is off, so no trace is stored (design review). | Met for propagation; traces not collected |
| NFR-13 | Q1 to Q7 are measured and the design review marks it partly met. Q2 was run for 2 minutes by the build and 10 minutes by the orchestrator. | Partly met |

### Reuse

`REUSE.md` lists products reused: Keycloak, PostgreSQL, Kafka, MinIO, ShedLock, Resilience4j, jsoup and Tika. The 70c review (`design-review.md`) disagrees with its key claim:
- **REUSE-07 (MUST): partly met.** `REUSE.md` says the build writes only business logic. The shared `common` module holds its own API-key authentication, problem writer, paging, JSON validation, neighbour client and two retry loops, none recorded as "built instead, because X".
- **REUSE-01 (MUST): partly.** The API-key path is own code.
- **REUSE-06: partly.** "Saga" is a wrong name (no compensation). An outbox is missing where the dual-write problem recurs.
- **REUSE-03: met.**
- **REUSE-09: partly.** The retry loop and `pause()` exist twice, while Resilience4j Retry is a dependency.
- **Not reused:** simpl-http-client (DEVIATIONS 2, not reachable by the build).

### Main 70c findings

The 70c review covered 149 rules (78 MUST, 71 SHOULD). MUST: 28 met, 22 partly, 12 not met, 16 n/a. SHOULD: 22 met, 17 partly, 13 not met, 19 n/a.
1. **`REUSE.md` is not true** (see above).
2. **A JSON body can exceed the 2 MiB limit** with chunked transfer. Deep paging up to 1,000,000 uses `OFFSET`. NFR-05: not met.
3. **Token validation fails open when misconfigured.** A blank issuer or an empty audience list drops the check. Default DB and MinIO passwords sit in `application.yaml` (OWT-A10 and MACH-07).
4. **No limit on repeated authentication failures** (OWT-A07) and no alert rule (OWT-A09).
5. **The dual write** (database plus connector or Kafka) relies on in-memory retries that lose messages on a crash. `Thread.sleep` runs on a shared pool of 4 to 8 threads.
6. **No glossary or CDM delivered** (DDD-03, DATA-01, API-01, API-02: not met).

70c also disagrees with `QUALITY.md` on Q3 (limit "enforced and tested"), the backup claim and Q7 traces. It says `DEVIATIONS.md` is incomplete.

### Own tests, mutation and deviations

- **Own tests:** Contract Manager 114 tests, UI backend 17 tests, all green after the fix round. Coverage is 93.5% and 90.9% of lines, 84.2% and 77.4% of branches. This is the build's figure. The acceptance check `coverage` is not measured because no `quality.line_coverage_min` is set.
- **Mutation score (PIT):** 90% (264 of 294) and 100% (11 of 11), measured before the fix round.
- **Deviations from the decisions or the brief (`DEVIATIONS.md`):**
  1. Participant ids may contain a dot (D11, D12).
  2. simpl-http-client not used (E8; REUSE-04 and REUSE-05 partly).
  3. Notification retries kept in memory (D32, D33).
  4. Q2 measured for 2 minutes.
  5. Prometheus endpoint is open.
  6. No TLS or gateway in the test environment (OWT-A04 not met, disclosed).
  7. Busybox findings remain.
  8. `documentReference` has no download operation.
- **Deviations the build did not list:** rate limiting, default passwords, no CDM or glossary, CODE-33 not followed (from 70c).

### Scans

| Target | CRITICAL | HIGH | What `SECURITY-SCAN.md` says |
|---|---|---|---|
| deps | 0 | 0 | lz4-java pinned. Fixed. |
| contract-manager image | 0 | 6 | Busybox, accepted until Alpine ships the fix. |
| contract-ui image | 0 | 6 | Same. |
| stubs image | 0 | 7 | 6 busybox findings and 1 sqlite finding, accepted (test only). |
| postgres | 0 | 3 | Busybox, accepted. |
| kafka | 0 | 26 | Build says 26 after hardening, 20 of them in the distribution's own Java libraries, accepted. |
| keycloak 26.8.3 | 0 | 1 | OpenJDK, no fix published, accepted. |
| minio | 0 | 0 | Fixed by a newer digest. |

The independent scan matches the build's own counts. The build scanned 49 HIGH findings; the independent scan counts 49 as well (6+6+7+26+3+1).

Also from the engine scans:
- Semgrep 1 (ERROR), gitleaks 0, none new since the start of the cycle.
- Sonar gate OK: 1 bug, 11 vulnerabilities, 0 hotspots.
- Interface checks: 0 errors.

## 6. Technology stack, stability, acceptance, regressions

### Technology stack

`report/stack.md`: no `technology_stack` in `build.yaml` or `project.yaml`, so **not checked**. The check is observed, not blocking.

### Stability

Two scenarios changed result in the second run. Both count as failed.
- **`The Consumer validates the usage contract signed by the Provider: A valid signed usage contract is validated, stored in the wallet and finalised`** (passed, then failed). The wallet stub showed 2 credential calls instead of 1. The test is the likely cause: it counts calls on a stub journal that other scenarios share. A second wallet store in the build is possible and not ruled out.
- **`Limits are enforced with a defined error: A negotiation id of exactly 128 characters is accepted`** (passed, then failed). The 30 s establishment timeout ended the record before the read. The test is the likely cause: it relies on timing in a suite where schedulers run every 5 s.

### Acceptance

**Verdict: GOOD ENOUGH** (made by the factory alone, no hand fix recorded).

| Check | Blocking | Result | Detail |
|---|---|---|---|
| regressions | yes | met | 0 of 0 regression scenarios passed |
| server_errors | yes | met | 0 server errors, 14 other fuzz findings |
| criteria | yes | met | 122 of 129 live criteria with a scenario pass all (94.6%, minimum 90%); 12 have no scenario |
| stack | observed | not measured | no technology stack declared |
| coverage | observed | not measured | no line coverage minimum set |
| interfaces | observed | met | 0 errors |
| unstable | observed | NOT MET | 2 unstable scenarios |
| security | observed | met | Semgrep 1 (ERROR 1), secrets 0, 0 new |

### Known issues

| Issue | Class | Severity |
|---|---|---|
| UI backend wrong method returns 401, not 405 (item 1) | Build bug (regression from the fix round), likely | Minor |
| Breaker no longer opens on 500 answers (item 9) | Spec gap with a fix-round regression | See N-3 |
| 415 versus 400 for a non-JSON body (items 2, 3) | Test bug, and spec gap against AC3 | n/a |
| INITIATED record unreachable by agreement id (items 4 to 6) | Test bug or spec gap | n/a |
| Email scenario asserts a stub call D20 does not make (item 7) | Test bug | n/a |
| Second accept (item 8) | Test bug, likely, not settled | n/a |
| Two unstable scenarios (items 10, 11) | Test (environment: shared stub, timers) | n/a |
| Fuzz: 401 body not in the OpenAPI, `/health` header (section 3) | Contract problem | n/a |
| Load run: 16.3% errors on `GET uiOffer` and `PATCH accept` | Not settled (test or build) | If build: major |
| Body limit without `Content-Length`, fail-open token validator, default passwords (70c findings 2 and 3) | Build bugs | Major |
| No rate limit, in-memory notification retries, no CDM or glossary | Build gaps, partly disclosed | Minor to major |

### Regressions

- **Regression scenarios passed, failed, not run:** 0 passed, 0 failed, 0 not run, of 0. The register is empty and `input/regressions/REGRESSIONS.md` does not exist (SR-18).
- **REG ids failed:** none. **REG ids without a scenario:** none.
- **Candidate regressions** (build bugs of section 3, not in the register):
  1. A wrong method on a UI backend operation with a valid credential answers 405, not 401 (`A wrong method answers 405 -- @1.28`, D28, API-12).
  2. An expired token is refused on both services from the second it expires (`An expired access token is refused with 401 by both services`, D26, E2). Failed in the first run, fixed.
  3. A request with a user token or no key on an API-key operation answers 401, and a valid key of another caller answers 403 (`Only the connector key may deliver an offer`, `The statistics are refused without a valid API key -- @1.3`, D24, D26, D50). Failed in the first run, fixed.
  4. A failed UI backend call on offer receipt stores nothing and answers 500 (`When the UI backend call fails nothing is stored and the answer is 500`, D12, D33). Failed in the first run, fixed.
  5. The trace id of the caller reaches the connector (`The trace context is passed on to the connector`, Q7). Failed in the first run, fixed.
  6. A wallet failure on accept does not open the breaker and the retry succeeds (`A wallet failure during accept gives 500 ... -- @1.4`, D19, D27, D14). Failed in the first run, fixed.

## 7. New spec gaps

Questions for the owners that steps 20 to 30 did not raise. They go back into step 30 as findings `R-nnn`.

- **N-1 (R-nnn).** A request body that is not JSON arrives with a non-JSON `Content-Type`. D29 gives 415 and D28 orders 415 before 400. Story AC SIMPL-19824/AC3 and the scenarios of D16 expect 400. Which answer is right for a text body sent with `Content-Type: text/plain`, and for the same text sent as `application/json`?
- **N-2.** How does the connector address a Provider usage contract in INITIATED by `contractAgreementId` and `contractDefinitionId` before create (D6, D11, D18, D40, D41)? Does the existence check store these ids, and if the body does not carry them, what answers `PATCH .../status` and `POST .../issue`: 404 or 409?
- **N-3.** D32 says "slow or down". Does a 500 answer from a neighbour count as a failed call for the circuit breaker? Does a 507 or 4xx answer count? How many calls make the window, and what does an open breaker answer?
- **N-4.** What does a bad or missing `X-Api-Key` on `/health` answer (D52 makes it public, the OpenAPI marks the header as required)? Which is right?
- **N-5.** What is the intended error budget of Q2 for operations a load test may reject (409 on an already-decided offer)? Does the load profile seed contracts and offers itself, and does `GET /contractOffers/{id}` need a user with a specific role?
- **N-6.** For `PATCH /contractOffers/{id}/{operation}` (SR-06, still open): which values are valid, and does another value answer 400, 404 or 405?
- **N-7.** Does the 401 problem body of every operation belong in the published OpenAPI (fuzz ST108 on 11 operations)?
- **N-8.** SIMPL-21966/AC5 and AC6, SIMPL-28846/AC4 and SIMPL-35994/AC1, AC2, AC11 and AC13 have no scenario and no note. Are they testable at the API, or out of scope like SIMPL-21924?

## 8. Compared with earlier runs

`RUN.json` names two earlier runs:
- Run 1.1 (29 Oct 2026, earlier pipeline, decisions D1 to D83, other input set): own suite 383 of 383.
- Run 3 (16 Nov 2026, PSO tests as specification): 399 of 399 own, 8 of 8 visible PSO, 2 of 6 hidden PSO.

The suites differ in size and inputs, so the numbers do not compare directly. This run has 811 scenarios and 800 passed (98.6%), with 11 failed and 0 not run. The earlier runs reported their own suites as fully passing. This run's own suite is larger and checks more of the order of checks and failure behaviour, and its failures concentrate there. Whether the earlier suites tested the same behaviour is not shown in the inputs of this report.

## AI use

Added by the engine (pipeline/run.py), not by an agent. Classification provisional, to confirm against the AI@EC risk-level guidance.

- EU AI Act tier of the system built: minimal
- Data level fed to AI: 1 (Publicly available (PA))
- Providers: anthropic-api (external-corporate)
- Models used by the agent steps: default, sonnet
- Confirmed by: Barry Nauta, 9 Dec 2026
- Last human eye: this report and the build are AI output until a person has checked them (CNECT condition 6).

© European Union 2026. Some content was created using Claude Code (Anthropic, models sonnet).

## Effort

Added by the engine (pipeline/effort.py), not by an agent. People log their own hours (`./factory effort`); the machine's time and cost come from RUN.json.

- People, specifications (shared by every run of the component): 0 h in 0 entries
- People, this run: 0 h in 0 entries
- Machine, this run: 3.5 h of step time, agent cost 69.97 USD
- Baseline without the factory: none in build.yaml (effort_baseline), so no ratio
- Note: nobody logged hours for this component; the people lines read 0 for that reason, not because nobody worked
