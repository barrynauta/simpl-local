# Final report: Simpl-Open contract-management, run 8

**Sat 19 Dec 2026, 23:12:13 CET.**

Component `contract-management`, run `run8`, engine `22c300e`. AI output, not yet checked by a person.

## 1. In short

**What was built.** Two Java 21 and Spring Boot 4 services, the Contract Manager (port 8085) and the Contract UI backend (port 8086). They run on PostgreSQL, Keycloak, MinIO and Kafka, with one stub service for the neighbours. There is no front end (D1), so UI criteria are tested at the API.

**How it scored.**

| Measure | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| Scenarios | 572 | 4 | 0 | 576 |
| Live criteria | 126 | 3 | 12 | 141 |
| Decisions | 69 | 2 | 12 | 83 |

- All 4 failures have one cause, and it is in the test suite, not in the build.
- One further `@wip` scenario is in the suite and outside the 576.
- Fuzzing found 13 findings and no server error.
- The load test met every response time target and the throughput target.
- Acceptance: **GOOD ENOUGH**.

**What it means.** The build can serve as the baseline of the cycle. The suite does not show everything. The design review (70c, from reading the code only) reports a path where Provider signing is lost, background tasks that can run twice, and a recovery setup that cannot do point-in-time recovery. Treat these as open before any use beyond experiment. The same model family wrote the code, the tests and the reviews (`RUN.json`, independence in warn mode).

## 2. Results

### Per feature

| Feature | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| consent | 5 | 0 | 0 | 5 |
| consumer_decision | 36 | 0 | 0 | 36 |
| documents | 17 | 0 | 0 | 17 |
| existence_check | 47 | 0 | 0 | 47 |
| lifecycle_revocation | 38 | 0 | 0 | 38 |
| lifecycle_suspension | 36 | 0 | 0 | 36 |
| lifecycle_termination | 45 | 0 | 0 | 45 |
| notification | 5 | 3 | 0 | 8 |
| offer_creation | 41 | 0 | 0 | 41 |
| offer_receipt | 19 | 0 | 0 | 19 |
| offer_timeout | 4 | 0 | 0 | 4 |
| overview | 29 | 0 | 0 | 29 |
| provider_signing | 50 | 0 | 0 | 50 |
| security_and_errors | 134 | 0 | 0 | 134 |
| statistics | 9 | 0 | 0 | 9 |
| validation_consumer | 17 | 0 | 0 | 17 |
| validation_provider | 40 | 1 | 0 | 41 |
| **All** | **572** | **4** | **0** | **576** |

The counts include the 10 store-down scenarios, which ran separately and passed. There are no `@ui` scenarios (D1).

### Per tag kind

| Tag kind | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| Criterion (`AC_`) | 306 | 4 | 0 | 310 |
| Decision (`D`, `E`, `Q`) | 572 | 4 | 0 | 576 |
| Rule | 205 | 0 | 0 | 205 |
| `@negative` | 416 | 4 | 0 | 420 |
| `@serial` | 42 | 0 | 0 | 42 |
| `@slow` | 17 | 0 | 0 | 17 |
| `@Q3` (limits) | 45 | 0 | 0 | 45 |
| `@store-down` | 10 | 0 | 0 | 10 |

### Criteria and decisions

- **Criteria:** 126 passed, 3 failed, 12 not run, out of 141. The failed ones are SIMPL-19933/AC7, SIMPL-21966/AC1 and SIMPL-21966/AC3.
- **Decisions:** 69 passed, 2 failed, 12 not run, out of 83. The failed ones are D16 (42 scenarios passed, 2 failed) and D20 (5 passed, 3 failed).
- **Rules:** 25 rules have scenarios. All 25 passed.

### The fix round

The first suite run had 549 passed, 17 failed, 0 not run, out of 566 (without the store-down scenarios). The fix round fixed 13 failures and broke no scenario that had passed.

| Fixed | Cause |
|---|---|
| 1 | A reason with markup was refused. D30 says plain text is stored as given. |
| 3 | The status confirmation lacked `contractDefinitionId`, which the input contract requires. |
| 6 | The wrong kind of credential gave 403 instead of 401 (D26). |
| 1 | Background calls started a new trace (E7, Q7). |
| 2 | Health showed component details (D52). |

It left 4 failures. The code writer found that the build already answers as the decisions say. That is correct (section 3).

## 3. Failures

### Failing scenarios

All four stop at the step "the validation ends with result X". When the step names no reason, it asserts that there is **no** `rejectionReason` (`tests/work/features/steps/establishment.py:669-672`). A REJECTED or FAILED result carries a reason (D16, D21). The scenario "A failing participant directory means nothing is published" names the reason and passes.

**Verdict for all four: test bug.** Step 45 did not flag it. Its review reports "No misreading".

| Scenario | Answer the step refused | Checks that never ran |
|---|---|---|
| An unknown recipient means nothing is published (SIMPL-21966/AC3, D20) | REJECTED, INVALID_CONSUMER_SIGNATURE | No email is published |
| Success and technical errors send no email, row @1.2 (SIMPL-21966/AC1, D20) | FAILED, TECHNICAL_VALIDATION_ERROR | No email is published |
| A duplicate submission sends no second email (SIMPL-21966/AC1, D20, D16) | REJECTED, INVALID_CONSUMER_SIGNATURE | 409 on resubmission, exactly one email |
| A repeated submission after a final result gives 409 and changes nothing, row @1.2 (SIMPL-19933/AC7, D16) | REJECTED, INVALID_CONSUMER_SIGNATURE | 409, status stays TERMINATED |

The later checks are unproven, not passed. Fix the step in the suite. No new build is needed.

### Fuzz findings

Schemathesis ran against the input contract `contract-manager-be/openapi3-v1.yaml`, not the build's 2.0.0 contract.

| Findings | Operations | Cause | Class |
|---|---|---|---|
| 11 (ST108, on 401 answers) | `POST /agreements/search`; `GET /agreements/{id}`; `GET /agreements/{id}/file`; `POST /agreements/{negotiationId}/search`; `PATCH .../definitions/{id}/status`; `POST /contractOffers/{id}`; `PUT /contractOffers/{id}/update`; `PATCH /contractOffers/{id}/{operation}`; `PUT /verifications/{id}`; `POST .../create`; `POST .../issue` | `instance` is a relative path such as `/contract/v1/agreements/search`. The published contract says "An absolute URI" with `format: uri`. The build's own contract drops the format. | **Build bug, low.** A reading gap: the published contract was an input. The owner may instead relax the contract (gap 1). |
| 1 (ST201) | `GET /health` | The old contract expects invalid input to be refused. Health is public (D52). | **Decision the fuzz list misses** (D52). |
| 1 (ST203) | `GET /health` | The old contract requires `X-Api-Key`. D52 says no credentials. | **Decision the fuzz list misses** (D52). |

The build reports clean Schemathesis runs on its own 2.0.0 contract (`BUILD-LOG.md`). That contract no longer asks for the absolute URI, so those runs could not catch this.

## 4. Traceability

| Share of 141 live criteria | Count |
|---|---|
| With a passing scenario (all scenarios pass) | 126 passed, 3 failed, 12 not run (89% passed) |
| With at least one scenario | 129 (91%), and 12 without (9%) |
| With code, per the build's traceability | Not measurable per criterion |

`TRACEABILITY.md` maps code per story, and all 25 stories have code anchors. It gives no mapping per criterion. Its "ACs" column is wrong: it shows 0 for 12 stories that have criteria, for example SIMPL-21948 and SIMPL-35994.

**Criteria with no running scenario:**

| Criterion | Reason given in `COVERAGE.md` |
|---|---|
| SIMPL-19933/AC9 | The stored data of a created offer is complete by construction (D12) |
| SIMPL-21924/AC1, AC3, AC4 | Catalogue UI and connector, outside this component (D1) |
| SIMPL-21948/AC9, SIMPL-35994/AC11 | Only a `@wip` scenario (D17 check 1, gap 6) |
| SIMPL-21966/AC5 | The test stack cannot make Kafka fail |
| SIMPL-21966/AC6 | Design constraint, checked by review |
| SIMPL-28846/AC4 | Metadata generation cannot be made to fail from outside |
| SIMPL-35994/AC1, AC2, AC13 | Catalogue UI, connector or Tier 2 gateway (D1) |

**Decisions with no scenario:** D28 (replaced by D60), D34, D35, D49, D58, E6, E8, Q1, Q2, Q4, Q5, Q6. Q1 and Q2 are measured by the load test.

## 5. Quality of the build

### Quality targets (NFR-13)

| Id | Target | Measured | Verdict |
|---|---|---|---|
| Q1 | p95 below 300 ms (single reads), 500 ms (lists, connector writes), 2 s (accept), at 50 users | `load.json`: single reads 13 to 18 ms, lists 15 to 17 ms, writes 20 to 25 ms, accept 41 ms; 10,000 usage contracts and 5,000 offers seeded | **Met** |
| Q2 | 20 requests per second for 10 minutes, errors below 1% | 19.98 requests per second, error rate 0, 11,970 requests (about 10 minutes) | **Met** |
| Q3 | Limits answered with 400 or 413; bounded containers and pools | 45 limit scenarios passed; container and pool bounds from the build's own review | **Met.** See the task queue finding below |
| Q4 | 99.5% availability, RTO 4 h, RPO 1 h, tested restore | The build ran its backup and restore scripts and claims "met". No factory restore test is in the reports. | **Not measured.** 70c disputes the claim: there is no base backup |
| Q5 | 50 users, horizontal scaling, one scheduler | Design load run on one replica. No two-replica run. | **Not measured** for scaling |
| Q6 | Coverage 80%, mutation score 60%, no HIGH static findings, complexity 10, methods 50 lines | Coverage 87.5% and 93.8% and PIT 100% (build's figures). Sonar gate OK. Complexity and method length not measured. | **Partly measured** |
| Q7 | Correlation id everywhere, metrics per operation, traceparent | 3 scenarios passed; trace checked on a connector notification only. 70c: the timeout jobs have no correlation id. | **Partly met** |

### Reuse

`REUSE.md` lists Spring Boot, Nimbus, Flyway, MinIO, Spring Kafka, Resilience4j, jsoup, Tika and others. `simpl-http-client` (E8) is not used because the build could not read upstream code.

| 70c verdict | Rules |
|---|---|
| Met | REUSE-04, REUSE-06, REUSE-09 |
| Partly | REUSE-01, REUSE-02, REUSE-03, REUSE-05, REUSE-07 |

The main points: the security gate is own code instead of Spring Security's filter chain. The task queue, scheduler lock, health endpoint and log formatter are own code where libraries exist. `REUSE.md` claims a "saga with compensation", and 70c found no compensating action.

### Design review (70c)

It reviewed 155 rules.

| Level | Met | Partly | Not met | Not applicable | Total |
|---|---|---|---|---|---|
| MUST | 14 | 28 | 11 | 1 | 54 |
| SHOULD | 36 | 28 | 26 | 11 | 101 |

Main findings, not reproduced by any test:

1. Provider signing can be lost between two commits. The record then stays FINALIZING until the timeout (OWT-A10).
2. Claimed tasks can wait longer than their 90 s lease, so they can run twice.
3. The published contract does not match the answers: `resourceDescriptionId` in code, `assetId` in the contract (MACH-03, DATA-27).
4. No point-in-time recovery is possible, the archive sits on the data volume, and a failed MinIO copy goes unnoticed (NFR-06).
5. The services use the PostgreSQL superuser and the MinIO root account. Some secrets default to empty (SEC-X01). The counter-party calls in with the connector's key.

Main disagreements with the build's documents:

- `QUALITY.md` says Kafka failures are retried. 70c says the publish error is caught and the email is lost.
- `QUALITY.md` says the directory lookup is retried. 70c says it never is.
- `DEVIATIONS.md` says some views return `null` (BLG-jsn-null). 70c found none.
- `DEVIATIONS.md` omits the missing CDM, LDM, PDM, threat model and pipeline.

### Own tests

The build reports 69 tests green (60 Contract Manager, 9 Contract UI backend), line coverage of 87.5% and 93.8%, and PIT 100% on the domain packages (119 of 119 and 5 of 5 mutants killed). The engine did not check coverage (no `quality.line_coverage_min`).

### Deviations declared by the build

| Rule or decision | Deviation |
|---|---|
| MACH-05, MSV-11 | Version 2.0.0 on the `/v1` paths (D49) |
| E8 | No `simpl-http-client` |
| D27 | Store failure answers 500, not 503 |
| D17, D66 | Both kept, with different results for a mismatch |
| D60 | `GET /agreements/search` answers 400, not 405 |
| Q2, Q6 | Not fully measured by the build |
| NFR-10 | Not applicable (no UI) |
| OWT-A04, API-25 | Plain HTTP in the test network (E1) |
| BLG-jsn-null | Null fields (disputed by 70c) |
| Scan findings | Busybox CVEs left open |

### Scans

| Target | CRITICAL | HIGH | Build's `SECURITY-SCAN.md` |
|---|---|---|---|
| contract-manager image | 0 | 6 | Accepted: busybox, no fixed package (was 7) |
| contract-ui image | 0 | 6 | Accepted, same (was 7) |
| stubs image (test only) | 0 | 7 | Accepted (was 22) |
| dependencies | 0 | 0 | Fixed: 2 CRITICAL, 7 HIGH before |
| apache/kafka 4.2.0 | 6 | 83 | Accepted: third-party image |
| postgres 16-alpine | 1 | 33 | Accepted: third-party image |
| Keycloak 26.8.2 | 0 | 7 | Accepted: third-party image |
| MinIO | 0 | 0 | Clean |

The engine's counts match the build's. Run 7 used newer Kafka (4.3.1: 1 CRITICAL, 57 HIGH) and Keycloak (26.8.3: 3 HIGH) images. The build could move to them.

- **Semgrep and gitleaks:** 0 findings and 0 secrets. Opengrep has 1 observed finding. The fix round added none.
- **Sonar:** gate OK, 2 bugs (test code), 3 vulnerabilities (2 upload size limits, 1 HTTP in the stub), 0 hotspots, 2 code smells, 3.4% duplicated lines.

## 6. Technology stack, stability, acceptance, regressions

### Technology stack

`stack.md`: **not checked**. There is no `technology_stack` in `build.yaml` or `project.yaml`. This is an observed check and does not block.

### Stability

No unstable scenarios. The second run of the API suite gave the same 562 passed, 4 failed, 0 not run, out of 566. The store-down scenarios were not rerun.

### Acceptance

**Verdict: GOOD ENOUGH.** Made by the factory alone, with no hand fix recorded.

| Check | Blocking | Result | Detail |
|---|---|---|---|
| regressions | yes | met | 0 of 0 regression scenarios passed |
| server_errors | yes | met | 0 server errors, 13 other fuzz findings |
| criteria | yes | met | 126 of 129 live criteria with a scenario pass all their scenarios (97.7 %, minimum 90 %); 12 live criteria have no scenario |
| stack | observed | not measured | no technology_stack: not checked |
| coverage | observed | not measured | no quality.line_coverage_min: not checked |
| interfaces | observed | met | 0 errors in the stub lint and the outbound addresses |
| unstable | observed | met | 0 unstable scenarios |
| security | observed | met | Semgrep 0; secrets 0; Opengrep 1 (observed); 0 new |

For the criteria line in full: 126 passed, 3 failed, 0 not run, out of the 129 that have a scenario.

The interface check reports 0 errors. Its outbound report also lists warnings for calls that match no operation in the input specs, for example consent, participant directory and status list calls (gap 4).

### Known issues

| Issue | Class | Severity | Source |
|---|---|---|---|
| 4 failing scenarios (step refuses a rejection reason) | Test bug | n/a | Suite |
| Provider signing can be lost | Build bug | High | 70c, reading only |
| Tasks can run twice under backlog | Build bug | Medium | 70c |
| Email lost silently when publishing fails | Build bug; D20 also silent (gap 3) | Medium | 70c |
| Response fields differ from the published 2.0.0 contract | Build bug | Medium | 70c |
| Backup cannot do point-in-time recovery | Build bug | Medium | 70c |
| Superuser and root accounts, empty secret defaults | Build bug; accounts also a spec gap (gap 13) | Medium | 70c |
| Relative `instance` in problems | Build bug | Low | Fuzz |
| Health findings ST201, ST203 | Fuzz list misses D52 | n/a | Fuzz |
| SIMPL-21966/AC5 and similar cannot be provoked | Environment | n/a | `COVERAGE.md` |
| MISSING_CONTRACT_DATA scenario is `@wip` | Spec gap | n/a | Suite |

### Regressions

Regression scenarios: 0 passed, 0 failed, 0 not run, out of 0. The register is empty, so no REG id failed and none lacks a scenario.

### Candidate regressions

No build bug in section 3 has a failing scenario. The one bug there comes from the fuzzer:

| Candidate | Found by | Right behaviour |
|---|---|---|
| Relative `instance` | Fuzz ST108 (no scenario) | `instance` follows the published contract, or the contract is changed by decision |

The fix round also removed real build bugs that could come back. These are worth registering:

| Scenario that failed before the fix | Right behaviour |
|---|---|
| A reason is plain text and stored as given (@1.3) | Markup is stored as given (D30) |
| The connector can terminate a Consumer-side offer that is CREATED, and two related status scenarios | The confirmation carries `contractDefinitionId` |
| The wrong kind of credential gives 401 (@1.5 to @1.9); A missing or invalid key gives 401 (@1.3) | 401, not 403 (D26) |
| Correlation id and trace context reach the connector | Background calls continue the request's trace (E7, Q7) |
| Health needs no credentials and shows no details (@1.1, @1.2) | Status and groups only (D52) |

## 7. New spec gaps

1. **Problem `instance`** (D27): must it be an absolute URI, as the published contract says, or may it be a relative path?
2. **Provider-side payload mismatch** (D17, D38, D66, SIMPL-19933/AC3): is the result REJECTED with PAYLOAD_INTEGRITY_MISMATCH or FAILED with TECHNICAL_VALIDATION_ERROR? Under D66 no email goes out (D20).
3. **Failed email hand-over** (D20, SIMPL-21966/AC5): when Kafka or the participant directory is down, is the email retried, or may it be lost?
4. **Neighbour contracts:** where are the contracts of the VC Issuer, Signer, wallet, consent service and participant directory? The build and the stub assumed their shapes.
5. **One instance on both sides:** may one `contractAgreementId` exist for Provider and Consumer on one instance, and which does a lookup return?
6. **Missing contract data** (D17 check 1, D12, D14): can a stored record lack data, and does accept work for an offer received without the optional ids?
7. **Expired offer** (D15): what does the UI backend do when the Contract Manager answers 404 or 409?
8. **UI backend failure on offer receipt** (D12): how do "500 if the UI backend call fails" and "409 on a second POST" combine?
9. **Breaker for asynchronous validation** (D64): does it count as a request call or a background call?
10. **Test profile timeout** (D41, D64): is PT30S long enough for the retries with breaker delays?
11. **Order of `GET /contractOffers`** (D36): which sort order is fixed?
12. **`/actuator/prometheus`** (D50, Q7): does it need credentials?
13. **Accounts** (ARCH-30): which PostgreSQL and MinIO account does each service use?
14. **Inbound counter-party key** (D65, SIMPL-S01): does the counter-party get its own inbound key instead of the connector's?
15. **Audit fields** (OWT-A09): which caller identity must every state change record?
16. **Build outputs:** are CDM, LDM, PDM and a threat model expected from the build? If not, should step 70 stop reviewing those rules?
17. **Document reference** (SIMPL-28846): must the returned `documentReference` be retrievable?
18. **Stale text:** E5 and D59 say the breaker stays open 30 s in tests, D62 says 5 s.

Two points are for the factory, not the spec owners. The scenarios added after the suite review were not run before the suite was sealed. `fuzz-known.yaml` should explain the health findings by D52.

## 8. Compared with earlier runs

| Run | Scenarios: passed / failed / not run / total | Live criteria passing, out of 141 | Fuzz findings / server errors | Verdict |
|---|---|---|---|---|
| run4 | 807 / 4 / 0 / 811 | 128 | 14 / 0 | GOOD ENOUGH |
| run5 | 810 / 1 / 0 / 811 | 127 | 14 / 0 | GOOD ENOUGH |
| run6 | 809 / 5 / 0 / 814 | 127 | 14 / 0 | GOOD ENOUGH |
| run7 | 509 / 5 / 5 / 519 | 125 | 16 / 0 | GOOD ENOUGH |
| run8 | 572 / 4 / 0 / 576 | 126 | 13 / 0 | GOOD ENOUGH |

- Suites, decision sets and engines differ between runs, so scenario counts do not compare directly.
- Run 8 covers 129 live criteria with a scenario. Runs 4 to 6 also covered 129, and run 7 covered 134.
- Run 8 has no unstable scenario (run 7 had one), and its fix round broke nothing (run 7's broke 3).
- Several run 7 questions now have decisions (D64 to D67).

`build.yaml` also names run 1.1 (383 passed of its own 383) and run 3 (399 passed of its own 399; visible PSO tests 8 passed of 8; hidden PSO tests 2 passed of 6). The source gives only these figures. Those runs used an earlier pipeline, and run 8 ran no PSO tests, so no fair comparison is possible.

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
- Machine, this run: 3.2 h of step time, agent cost 58.56 USD
- Baseline without the factory: none in build.yaml (effort_baseline), so no ratio
- Note: nobody logged hours for this component; the people lines read 0 for that reason, not because nobody worked
