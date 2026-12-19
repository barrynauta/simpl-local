# Final report: Simpl-Open contract-management, run 7

**Sat 19 Dec 2026, 19:08:45 CET.**

Component `contract-management`, run `run7`. Engine `59d0cc1` at the start of the run; the resumed steps and the verification used `f106e2d` (`RUN.json`, `verification.md`).

## 1. In short

**What was built.** Two Java 21 and Spring Boot services, the Contract Manager and the Contract UI backend, with a shared module, two PostgreSQL databases, MinIO, Kafka, Keycloak and one stub for all neighbours. There is no front end (D1).

**How it scored.**

- Scenarios: **509 passed, 5 failed, 5 not run, of 519**. One of the 5 failures is unstable.
- Live criteria: **125 passed, 6 failed, 10 not run, of 141**.
- Fuzzing: no server error. There are 16 findings, and decisions explain all of them.
- Load test: every p95 target in the load test was met, with an error rate of 0.
- Acceptance: **GOOD ENOUGH**.

**What it means.** The build is usable as the baseline of the cycle. The fix round fixed 12 failures but also broke 3 scenarios that had passed. The design review found two security weaknesses that no scenario tests: our connector API key is sent to the other participant, and the Provider signs claims it never checked. Fix both before any use beyond experiment.

## 2. Results

### Totals

| Measure | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| Scenarios | 509 | 5 | 5 | 519 |
| Live criteria | 125 | 6 | 10 | 141 |
| Decisions | 47 | 10 | 22 | 79 |

- The 5 scenarios not run are `@wip`.
- The 10 criteria not run are 7 without any scenario and 3 with only a `@wip` scenario.
- The 22 decisions not run are 17 without any scenario and 5 with a skipped scenario (D12, D20, D25, D44, E9).
- The decisions with a failure are D7, D13, D18, D19, D21, D32, D33, D41, D53 and D60.
- The 5 store-down scenarios ran separately and passed.

### Per feature

| Feature | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| accept_reject | 34 | 0 | 0 | 34 |
| billing_reads | 20 | 0 | 0 | 20 |
| consent | 5 | 0 | 0 | 5 |
| consumer_offer | 26 | 0 | 2 | 28 |
| consumer_validation | 24 | 0 | 0 | 24 |
| existence_check | 32 | 1 | 0 | 33 |
| lifecycle_messages | 11 | 0 | 0 | 11 |
| lifecycle_revocation | 36 | 1 | 0 | 37 |
| lifecycle_suspension | 58 | 0 | 0 | 58 |
| notification | 7 | 0 | 1 | 8 |
| offer_creation | 30 | 0 | 0 | 30 |
| offer_timeout | 4 | 0 | 0 | 4 |
| overview | 32 | 0 | 0 | 32 |
| provider_signing | 20 | 2 | 0 | 22 |
| provider_validation | 37 | 0 | 1 | 38 |
| security | 102 | 1 | 0 | 103 |
| statistics | 8 | 0 | 0 | 8 |
| store_down | 5 | 0 | 0 | 5 |
| upload | 18 | 0 | 1 | 19 |

### Per tag kind

A scenario can carry several kinds, so the rows do not add up.

| Tag kind | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| Acceptance criterion (`AC_`) | 261 | 4 | 3 | 268 |
| Decision `D` | 506 | 5 | 4 | 515 |
| Environment decision `E` | 22 | 0 | 1 | 23 |
| Quality decision `Q` | 10 | 0 | 0 | 10 |
| Rule tags | 61 | 1 | 0 | 62 |
| `negative` | 366 | 2 | 0 | 368 |
| `serial` | 28 | 3 | 0 | 31 |
| `slow` | 11 | 2 | 0 | 13 |
| `store-down` | 5 | 0 | 0 | 5 |
| `wip` | 0 | 0 | 5 | 5 |

### Fix round (step 55)

| Run | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| Before the fix (main API run) | 495 | 14 | 10 | 519 |
| After the fix (main API run) | 504 | 5 | 10 | 519 |
| Second run after the fix | 505 | 4 | 10 | 519 |

In these three rows the 5 store-down scenarios count as not run.

- **Fixed: 12 of the 14 earlier failures.** 11 were a credential of the wrong kind answering 403 instead of 401 (D26). One was the lost trace context (E7, Q7).
- **Left: 2.** "Revocation is not offered ... @1.7" was left on purpose as not a build bug. That is correct (see section 3). The connector retry scenario was reported as fixed. It failed again in the first run and passed in the second.
- **Broken by the fix: 3 scenarios that passed before.** They are the two `provider_signing` failures and security @1.2.

## 3. Failures

### Failing scenarios

Step 45 flagged none of these five. All 27 of its findings were answered "fixed".

**F1. A failing connector does not undo the check and the notification is retried** (SIMPL-19824/AC1, D13, D32; unstable)

- The connector got one notification inside the 12 s window. The scenario expects two.
- The service log shows one real try. The circuit breaker then deferred the task four times in 15 s. Success is not logged, but delivery about 20 s after the first try fits the log.
- The fix round made a blocked try free and deferred it by the breaker open time. A deferred task can lose the single half-open probe to other queued notifications again and again.
- **Sorted as: build bug, minor.** Gap 1 in section 7 decides what "right" is.

**F2. Revocation is not offered for a usage contract that is not active @1.7** (SIMPL-31053/AC2, D7, D21)

- The row is a Consumer contract already in `revocation-requested`. Reaching that state sends a `REQUEST_REVOCATION` to the counter-party.
- The step then asserts that the counter-party has received none. It finds the message from the setup.
- The code writer traced the two correlation ids: the refused request answered 409 and sent nothing, as D7 says.
- **Sorted as: test bug.** The step should count only messages sent after the refused request.

**F3. A system error during signing gives 500 and signing can be repeated @1.2 (signer)** (SIMPL-19934/AC2, D18, D32, D41)

- Expected 500, got 409 "not ready for Provider signing".
- The automatic signing had failed while the wallet was down. Its tries blocked by the breaker did not count, so a retry was still pending.
- The log shows a deferral at 17:22:44.8, due 5 s later. The step "works again" waits 6 s. The retry signed in that window, so the manual request correctly found a signed record.
- This conclusion rests on the timing: a successful signing is not logged.
- The decisions do not say whether a blocked try is one of the 3 retries. The fix round chose "no".
- **Sorted as: spec gap** (gap 1). The scenario passed before the fix round.

**F4. A wallet failure at the Provider gives the storage message @1.3 (CORRUPTED)** (SIMPL-19938/AC2.2, AC3.2, AC4.2, D19)

- Expected "Secure storage location is corrupted", got "Secure storage location unavailable".
- The log shows `CIRCUIT_OPEN` for the wallet. The request never reached the wallet. The build maps every non-server failure to "unavailable".
- The likely reason the breaker was open: retries from the earlier rows, now stretched because blocked tries do not count, kept calling the same wallet breaker.
- **Sorted as: spec gap** (gaps 1 and 2). The suite also does not isolate breaker state between rows. It passed before the fix round.

**F5. The first problem in the order of checks is answered @1.2** (D60, API-X01)

- The plain key calls search with a `text/plain` body. Expected 403, got 415.
- D60 puts 403 before 406, 415 and 413. The fix round moved 403 after them, citing D28. D60 replaced D28.
- `GateFilter.java:71` still carries the D28 comment.
- **Sorted as: build bug, minor.** It is a **reading gap**, not a spec gap: D60 was in the input. It passed before the fix round.

### Fuzz findings

There are 16 findings, 0 server errors and 0 "explained by a decision". In fact each one is covered by a decision that `fuzz-known.yaml` does not list.

| # | Operations | Check | Cause | Sort |
|---|---|---|---|---|
| 1 to 10 | 401 answers of: POST /agreements/search; GET /agreements/{id}; PATCH .../definitions/{id}/status; GET /agreements/{id}/file; POST /agreements/{id}/search; POST /contractOffers/{id}; POST .../create; POST .../issue; PUT /verifications/{id}; PATCH /contractOffers/{id}/{operation} | ST108 | The published contract says `Problem.instance` is an absolute URI. The service sends a relative one, as D57 decides. | Decision the fuzz list misses (D57) |
| 11 | PUT /contractOffers/{id}/update, 405 body | ST108 | Same `instance` format | Decision missed (D57) |
| 12 | PUT /contractOffers/{id}/update | ST202 | The operation is retired and answers 405 | Decision missed (D37, D57) |
| 13 | GET /health | ST201 | The published contract requires `X-Api-Key`. Health is public. | Decision missed (D52, D57) |
| 14 | GET /health | ST203 | Same | Decision missed (D52, D57) |
| 15 | Stateful tests | ST202 | An unknown body field and a path id outside the pattern are refused with 400 | Decision missed (D36) |
| 16 | Stateful tests | ST103 | That 400 is not declared in the published contract | Decision missed (D36) |

The published OpenAPI files still need the D36 and D57 changes. The fuzz list should name D36, D37, D52 and D57, so that new findings stand out.

## 4. Traceability

| Share of the 141 live criteria | Count | Share |
|---|---|---|
| With a passing result on all their scenarios | 125 | 89% |
| With at least one scenario | 134 | 95% |
| With code, according to the build's `TRACEABILITY.md` | 141 listed | 100% claimed |

The code column is the build's own claim. It is made per story, and some rows cover only the backend part (for example SIMPL-21924).

**Criteria with no scenario (7):**

- SIMPL-21924/AC1, AC3, AC4: catalogue UI and connector (D1).
- SIMPL-21966/AC6: a design constraint, checked by review.
- SIMPL-35994/AC1, AC2: catalogue UI and connector (D1).
- SIMPL-35994/AC13: gateway and trust removal (D1).

**Criteria with only a `@wip` scenario (3):** SIMPL-19933/AC9, SIMPL-21966/AC5, SIMPL-28846/AC5. The suite has no way to set up the condition.

**Criteria with a failure (6):** SIMPL-19824/AC1, SIMPL-19934/AC2, SIMPL-19938/AC2.2, AC3.2, AC4.2, SIMPL-31053/AC2.

## 5. Quality of the build

### Quality targets (NFR-13)

| Q | Target | Measured | Verdict |
|---|---|---|---|
| Q1 | p95: reads by id below 300 ms; lists and connector writes below 500 ms; accept below 2 s; 50 users | p95 reads by id 11 to 13 ms; lists 14 ms; writes 7 to 25 ms; accept 70 ms | Met. The UI offer list was measured over a few offers only, not 10,000. |
| Q2 | 20 requests/s for 10 minutes, errors below 1%, one replica with 1 CPU and 1 GiB | 21.4 requests/s, 12,683 requests, error rate 0.0, no missed p95 | Met. I did not check the container CPU limit. |
| Q3 | Limits of D31 enforced; bounded pools | `Q` scenarios passed; build reports limits on every container | Met for the limits tested. The design review notes that list reads are not bounded in bytes. |
| Q4 | 99.5% availability, RTO 4 h, RPO 1 h, restore tested, shutdown within 30 s | Build ran one restore. Availability, RTO and shutdown: not measured by the run. | **RPO not met** (design review): there is no physical base backup, so the WAL cannot be replayed. |
| Q5 | 10,000 contracts, 50 users, horizontal scaling | 10,000 seeded, 50 users | Load met. Scaling and the scheduler lock across two replicas: not measured (one replica). |
| Q6 | Line coverage 80%, mutation 60%, no HIGH static findings, complexity 10, 50 lines, Spotless | Coverage 93.1 / 93.8 / 94.5%; mutation 99%; Checkstyle 0; SpotBugs 0 high | Met by the build's own figures, not checked independently. Sonar lists 6 blocker code smells (naming). Spotless is not bound to the build. |
| Q7 | Correlation id, metrics, traceparent | Correlation and trace scenarios passed | Partly. Metrics have no scenario. The timeout job has no correlation id of its own. |

### Reuse

- `REUSE.md` uses Keycloak, PostgreSQL, Kafka, MinIO and the connector. It gives reasons for what it does not use.
- `simpl-http-client` and the participant shared libraries were not available. This stays an open reuse item.
- Design review: REUSE-05 and REUSE-09 met. REUSE-01, 02, 03, 04, 06 and 07 partly.
- The build has its own task queue, router, health endpoint and security filter beside what Spring offers (REUSE-03).
- The EJBCA reason is wrong: the counter-party call does not go through the connector. It uses plain HTTP and an API key.

### Design review (70c): 153 rules

| Level | Met | Partly | Not met | n/a | Total |
|---|---|---|---|---|---|
| MUST | 16 | 26 | 8 | 2 | 52 |
| SHOULD | 33 | 27 | 10 | 31 | 101 |

MUST rules not met: DDD-03, OWT-A04, NFR-06, API-01, CODE-11, CODE-20, DATA-26, OPS-37.

Main findings:

1. **Our connector API key is sent to the other participant.** `application.yaml:16` falls back to `CM_API_KEY_CONNECTOR`, and compose does not override it (OWT-A02, OWT-A04).
2. **The Provider signs claims it never checked.** `SigningService` copies the Consumer's whole `credentialSubject` (OWT-A08).
3. The order of checks follows the replaced D28 (failure F5).
4. The 1 hour recovery point cannot be reached (NFR-06, ARCH-19).
5. Error causes and stack traces are dropped from the logs, and state changes are not logged (CODE-20, CODE-24).

Disagreements with the build's own documents:

- `DEVIATIONS.md` V7 says no secret is in `application.yaml`. The review found secret defaults there.
- `api-notes.md` cites D28 and describes a `serviceUnavailable` type that does not exist.
- `QUALITY.md` Q4 reads as recovery being covered. It is not.
- The shared key and the re-signed claims appear in no build document.

### Own tests and deviations

- Own tests after the fix round: 39 + 79 + 6, all green. Line coverage 93.1%, 93.8%, 94.5%. Mutation score 99% on the domain package (139 of 140 mutations killed). The engine did not check coverage (no `quality.line_coverage_min`).
- Deliberate deviations: V1 to V10 in `DEVIATIONS.md`. Examples: MACH-05 (no parallel old version, D49), no gateway (SEC-12), secrets from environment variables, no OpenBao.

### Scans

| Target (independent Trivy scan) | CRITICAL | HIGH | What the build's `SECURITY-SCAN.md` says |
|---|---|---|---|
| contract-manager image | 0 | 6 | Same count. Open: busybox fixes not yet published. |
| contract-ui image | 0 | 6 | Same |
| stubs image (test only) | 0 | 4 | Same. Open: busybox, sqlite. |
| dependencies | 0 | 0 | Same: fixed from 18 findings to 0 |
| apache/kafka 4.3.1 | 1 | 57 | Same (58). Third-party image, newest digest, accepted by the build. |
| postgres:16-alpine | 1 | 33 | Same (34). Mostly `gosu`, accepted by the build. |
| Keycloak 26.8.3 | 0 | 3 | Same. No fix published. |
| Chainguard MinIO | 0 | 0 | Same |

"Accepted" here is the build's own note. No owner has accepted these findings.

- Semgrep 0, secrets 0, Opengrep 1 (observed). The fix round added none.
- Sonar gate OK: 2 bugs (both in test code), 3 vulnerabilities (two upload size limits, one HTTP use in the stub), 6 code smells, 0.0% duplication.

## 6. Technology stack, stability, acceptance, regressions

### Technology stack

`stack.md`: **not checked.** Neither `build.yaml` nor `project.yaml` has a `technology_stack`. This is neither a match nor a mismatch. The check is observed, not blocking.

### Stability

One unstable scenario, counted as failed:

- **A failing connector does not undo the check and the notification is retried** (failed, then passed). The likely cause is the **build**: a deferred notification can be starved by the breaker (F1). The test adds to it, because its 12 s window depends on breaker state left by earlier scenarios.

### Acceptance

**Verdict: GOOD ENOUGH.** Made by: factory alone (no hand fix recorded). Bar frozen on 2026-12-18.

| Check | Blocking | Result | Detail |
|---|---|---|---|
| regressions | yes | met | 0 of 0 regression scenarios passed |
| server_errors | yes | met | 0 server errors, 16 other fuzz findings |
| criteria | yes | met | 125 of 134 live criteria with a scenario pass all their scenarios (93.3 %, minimum 90 %); 7 live criteria have no scenario |
| stack | observed | not measured | technology stack: not checked (no technology_stack in project.yaml: not checked) |
| coverage | observed | not measured | own line coverage: not checked (no quality.line_coverage_min: not checked) |
| interfaces | observed | met | interfaces: 0 errors in the stub lint and the outbound addresses (report/checks/final) (stub mappings 0, journals read 8 of 8, neighbour operations 9) |
| unstable | observed | NOT MET | 1 unstable scenarios |
| security | observed | met | Semgrep 0; secrets 0; Opengrep 1 (observed); 0 new since the start of the cycle |

The criteria check, as three numbers over the criteria with a scenario: 125 passed, 6 failed, 3 not run, of 134.

### Known issues

| Issue | Sort | Severity |
|---|---|---|
| F1 connector notification retry (unstable) | build bug | minor |
| F2 revocation @1.7 | test bug | |
| F3 signing repeated @1.2 | spec gap | |
| F4 wallet message @1.3 | spec gap | |
| F5 order of checks @1.2 | build bug (reading gap) | minor |

None of the failures is an environment problem.

The design review findings on the shared key and the signed claims are not in this list, because no scenario covers them. I would rate both **major**.

### Regressions

- Regression scenarios: **0 passed, 0 failed, 0 not run, of 0.**
- The register is empty (`input/regressions/REGRESSIONS.md` does not exist).
- No REG id failed, and no REG id lacks a scenario.

**Candidate regressions from section 3:**

1. Security, "The first problem in the order of checks is answered @1.2": a caller whose key may not use the operation gets 403 before 406, 415 or 413 (D60).
2. Existence check, "A failing connector does not undo the check and the notification is retried": a notification blocked by an open breaker is still retried within a bounded time (D32).

**Also worth registering, each needing a new scenario first:**

- The counter-party never receives a key that opens our own operations.
- The Provider's signed subject holds only values the Provider holds or has verified.

## 7. New spec gaps

These go back into step 30 as findings `R-nnn`.

1. Does a try stopped by an open circuit breaker count as one of the 3 retries? By what time must the retries be finished? (D32, D41, D59; F1, F3)
2. When the breaker is open on a request, which message does the caller get? Should background retries and user requests share one breaker? (D19, D32; F4)
3. How many calls open the breaker, and how does half-open behave? The suite review asked this too. (D32, D59, D62)
4. Which credential does our service present on the counter-party channel, and may it ever be one of our inbound keys? (D22, D44, D50)
5. Which claims may the Provider put in the credential it signs: only its own and verified values? (D18)
6. Participant ids are DIDs with dots. The D36 id pattern has no dot. Which ids may contain dots? (D36, D44, E9; build G1)
7. What timeout applies to a call that itself fans out, such as the UI backend waiting for accept? (D32, D42; build V5)
8. What are the answer formats of Consent Management's consent query and of the Signer Service validation? (D17, D23; build G2, G3)
9. Is the payload of `USAGE_CONTRACT_SIGNED` the credential itself or `{credential: ...}`? (D13, D39)
10. Is `occurredAt` required, and is `lastRequest.requestedDate` the sender's time or the receipt time? (D21, D22, D55; build G5)
11. Who may call `/actuator/prometheus`, and on which port? (Q7; build G4)
12. Must the health body show each group's status, or only the group names? (D52)
13. May the same `contractAgreementId` exist for both sides on one instance, and which one does a lookup return? (build G6)
14. Should the `documentReference` of an uploaded document be retrievable? (SIMPL-28846; build G7)
15. How can the conditions of SIMPL-19933/AC9, SIMPL-21966/AC5 and SIMPL-28846/AC5 be produced from outside?

## 8. Compared with earlier runs

### The last runs of this component

| Run | Scenarios: passed / failed / not run / total | Live criteria with all passing (of 141 live) | Fuzz findings / server errors | Verdict |
|---|---|---|---|---|
| run4 | 807 / 4 / 0 / 811 | 128 passing | 14 / 0 | GOOD ENOUGH |
| run5 | 810 / 1 / 0 / 811 | 127 passing | 14 / 0 | GOOD ENOUGH |
| run6 | 809 / 5 / 0 / 814 | 127 passing | 14 / 0 | GOOD ENOUGH |
| run7 | 509 / 5 / 5 / 519 | 125 passing | 16 / 0 | GOOD ENOUGH |

- Run 7 has a much smaller suite, so scenario counts do not compare directly.
- Run 7 gives a scenario to more criteria: 134, against 129 in runs 4 to 6.
- Decisions grew from 73 (run 4) and 77 (runs 5 and 6) to 79.
- Run 7 is the only one of the four with an unstable scenario.

### The runs named in `RUN.json`

`RUN.json` names run 1.1 (own suite: 383 passed of 383) and run 3 (own suite: 399 passed of 399; visible PSO tests: 8 passed of 8; hidden PSO tests: 2 passed of 6). The source gives only these figures. They used an earlier pipeline and, for run 1.1, another input set. Run 7 ran no PSO tests, so no fair comparison is possible.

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
- Machine, this run: 2.8 h of step time, agent cost 58.70 USD
- Baseline without the factory: none in build.yaml (effort_baseline), so no ratio
- Note: nobody logged hours for this component; the people lines read 0 for that reason, not because nobody worked
