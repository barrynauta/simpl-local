# Offboarding run 1 (Simpl-Open): final report

## 1. In short

- **What was built:** the Offboarding backend `offboarding-be` (Java 21, Spring Boot 4.1.3, PostgreSQL 16, Kafka, Keycloak 26.8.2, WireMock stubs for the neighbours and the agents). The UI (OFFB-18, 19, 20 and 27; decisions E109 and D111) was not built because the budget ran out (`DEVIATIONS.md`, `BUILD-LOG.md`).
- **How it scored:** 136 of 301 scenarios passed (45%). 66 failed and 99 did not run: 76 UI scenarios, 7 `@wip`, 3 `@store-down`, and 13 that ended in a harness error. 90 of the 199 live criteria have every scenario passing (45%). 4 of 33 decisions have every scenario passing.
- **What it means:** the score understates the build.
  - 60 of the 66 failures come from two defects in the test suite's journal checks. In every one of them, the status, problem type and result steps passed before the failing journal step.
  - Of the remaining 6, one is a build bug (OFFB-11/AC15), one is a spec gap (OFFB-9/AC6), and four are harness or setup problems.
  - The 13 errors are all the harness failing to read the Kafka topic. So the e-mail path (OFFB-12) is unverified, not failed.
  - No load test, fuzz run or design review (70c) output exists for this run. Q101 and Q102 are unmeasured, and own line coverage is 75.6% against a target of 80% (Q106).
  - The component's own images and dependencies scan clean. All open HIGH and CRITICAL findings are in third-party images, and the build accepted each of them with a reason.

## 2. Results

### Per feature

| Feature | Passed | Failed | Error | Skipped |
|---|---|---|---|---|
| OFFB-1 off-board, all checks pass | 6 | 1 | 0 | 0 |
| OFFB-2 role IATTR_M | 4 | 11 | 0 | 1 (wip) |
| OFFB-3 refusals | 6 | 14 | 0 | 3 (2 store-down, 1 wip) |
| OFFB-4 lock | 9 | 1 | 0 | 2 (wip) |
| OFFB-5 contract check | 12 | 4 | 0 | 0 |
| OFFB-6 resource descriptions | 8 | 0 | 0 | 0 |
| OFFB-7 check not possible | 12 | 14 | 0 | 0 |
| OFFB-8 stopped | 10 | 1 | 1 | 0 |
| OFFB-9 interrupted, repeat | 7 | 6 | 2 | 0 |
| OFFB-10 Tier 1 accounts | 8 | 2 | 1 | 0 |
| OFFB-11 record | 22 | 3 | 0 | 2 (wip) |
| OFFB-12 e-mail | 1 | 2 | 8 | 2 (wip) |
| OFFB-25 forced request | 25 | 1 | 0 | 0 |
| OFFB-26 forced confirm | 6 | 6 | 1 | 0 |
| OFFB-18, 19, 20/27 (UI) | 0 | 0 | 0 | 76 (not built) |

`verify.py` counts the 13 errors as skipped, which is why it reports 99 skipped.

### Per tag kind

A scenario counts once in each kind it carries.

| Tag kind | Passed | Failed | Error | Skipped |
|---|---|---|---|---|
| criterion (`AC_`) | 136 | 66 | 13 | 86 |
| D decisions | 47 | 28 | 6 | 6 |
| E decisions | 66 | 37 | 12 | 80 |
| Q decisions | 11 | 13 | 2 | 0 |
| rules | 54 | 45 | 4 | 3 |
| `@negative` | 58 | 47 | 0 | 33 |
| `@slow` | 14 | 16 | 2 | 0 |
| `@fault` | 3 | 2 | 2 | 0 |
| `@ui` | 0 | 0 | 0 | 76 |
| `@wip` | 0 | 0 | 0 | 7 |

### Criteria and decisions

- **Criteria:**
  - 199 are live and 123 are retired by D102.
  - Every live criterion has at least one scenario.
  - 90 have every scenario passing.
- **Decisions:**
  - 20 of 33 have a scenario.
  - Every scenario passes for only 4: D104, D106, D113 and E110.
  - D111's 6 scenarios are all UI and did not run.
  - These 13 decisions have no scenario: D101, D102, D107, D109, D110, D114, D115, E104, E106, Q101, Q102, Q104 and Q106.
- **Rules:** 28 rules are tested. API-46, API-47, BLG-err-sanit, OWA-API3, OWA-API8 and SEC-10 pass in full. ARCH-33 (0 of 5), ARCH-34, ARCH-35, MACH-06, MSV-07 and OWASP-10 pass in none. All those failures fall under T1, T2 or T3 below.

## 3. Failures

### Causes

| Code | Kind | Cause |
|---|---|---|
| **T1** | test bug, journal window | `requests_since` (`tests/work/lib/wiremock.py:85`) keeps calls logged up to 0.5 s before the start mark. The Background step `the circuit breaker for "<host>" is closed` (`setup_steps.py:309`) runs a throwaway off-boarding just before setting that mark. It was added as the fix for SR-11. Its participant read and its Contract Manager call land in every scenario's window, and so does the tail of the previous scenario (scenarios run about 0.15 s apart). The SR-41 fix brought in the 0.5 s slack. |
| **T2** | test bug, attribution | Three checks cannot tell one participant from another:<ul><li>`agent_calls` and `usersroles_calls` (`lib/harness.py:214, 260`) are not filtered by participant. Contract Manager requests carry no participant id.</li><li>Credential PATCHes are matched by credential id, but every default agent credential has the same id `z9hA3Q7ogg...`. E103 gives all agent hosts one server certificate, and D104 derives the id from it.</li><li>Any participant's suspension or revocation therefore counts as a change "for P".</li></ul>Step 45 flagged the shared certificate as SR-10 (owner question 4). The test writer kept it, citing E103. |
| **T3** | harness error | Every step that reads the `notifications` topic ended in error after about 8 s, also in features that run before any Kafka fault step (OFFB-8). The fault steps then report "Kafka did not come back within 120 s". The results hold no error text. Per the build log, the build checked by hand that the message reached the topic. The e-mail path is unverified. |
| **T4** | harness or realm config | The expired-token scenario would have to wait 905 s, so it stopped early ("token lifespan too long"). |
| **T5** | test setup | OFFB-9/AC9: the setup's 503 mapping for PATCH REVOKED is still active on the repeat. The build then reads the credential back as REVOKED and counts it neither as revoked nor as failed (BUILD-LOG gap 3), which gives `revokedCredentials` 0. |
| **S1** | spec gap | OFFB-9/AC6: see below. |
| **B1** | build bug | OFFB-11/AC15: see below. |

### Failing scenarios

| Feature | Scenario | Failing step | Cause |
|---|---|---|---|
| OFFB-1 | The order of the changes: Offboarding mark, suspension, revocation, then Offboarded | status change OFFBOARDING came before the first credential change | T2: an earlier PATCH of the shared credential id is taken as P's |
| OFFB-2 | A user without IATTR_M gets 403 accessDenied and nothing is called (4 rows) | made no call to the Identity Provider... | T1: the probe's participant read and the previous scenario's calls. The 403 itself passed. |
| OFFB-2 | A call without a token gets 401 authenticationRequired | same | T1. The 401 passed. |
| OFFB-2 | A token that fails signature, issuer, expiry or audience checks gets 401 (5 rows) | nothing was checked or changed for P | T1/T2: probe Contract Manager calls. The 401 passed. |
| OFFB-2 | A token signed by the realm but used after its expiry gets 401 | invoke with a realm-signed token after its expiry | T4 |
| OFFB-3 | An unknown participant gives 404 | no check was run for P | T1/T2 (the 404 passed) |
| OFFB-3 | An offboarded participant gives 409 invalidState | nothing was checked or changed | T1/T2 |
| OFFB-3 | The governance authority gives 409 invalidState | no check was run for G | T1/T2 |
| OFFB-3 | A participantId that is not a UUID gives 400 | made no call to the Identity Provider | T1: probe participant reads |
| OFFB-3 | An Accept header without JSON gives 406 | nothing was checked or changed | T1/T2 |
| OFFB-3 | The Identity Provider cannot be reached: 503 | nothing was checked or changed | T1/T2 |
| OFFB-3 | A missing or invalid reason gives 400 (5 rows) | the Identity Provider was not called for P | T2: PATCHes of the shared credential id |
| OFFB-3 | A body not sent as application/json gives 415 (2 rows) | same | T2 |
| OFFB-3 | A body over 16 KiB gives 413 | same | T2 |
| OFFB-4 | Two calls at the same moment on two instances: exactly one runs | agent-a called 1 time (2 seen) | T1: the probe's call. The lock is not disproved. |
| OFFB-5 | A participant without agents and without credentials: NOT_APPLICABLE | no Contract Manager was called | T1/T2 |
| OFFB-5 | The only agent's latest credential is SUSPENDED | no Contract Manager was called | T1/T2 |
| OFFB-5 | Every agent REVOKED or EXPIRED (2 rows) | no Contract Manager was called | T1/T2 |
| OFFB-7 | An agent that never answers within 10 seconds | nothing was changed for P | T2: PATCHes of the shared id by other attempts |
| OFFB-7 | With the circuit breaker of an agent open, that agent is not called | agent-r not called (6 seen) | T1, probable: the 5 calls that open the breaker plus the probe fall in the window. The breaker behaviour is not shown either way. |
| OFFB-7 | 500 (not retried) or 504 on every try (2 rows) | call counts | T1. The journal shows the build right: 1 call for 500, and 3 calls for 504 with waits of 1 and 2 s. |
| OFFB-7 | A timeout on the first call and 0 and 0 on the first retry: PASSED | called 2 times (3 seen) | T1. The journal shows a probe, then a call that timed out, then a retry 11 s later, which is correct. |
| OFFB-7 | Retries: at most three calls, after waits of 1 and 2 seconds (4 rows) | called 3 times (4 to 5 seen) | T1. The extra calls are the probe and the previous row. Spacing is 10+1 s and 10+2 s, which is correct. |
| OFFB-7 | 500, 401, 403 or another 4xx is not retried (3 rows) | agent-r called 1 time | T1 |
| OFFB-7 | An agent with no answer set gives 404 (D108): not retried | agent-r called 1 time (6 seen) | T1 |
| OFFB-7 | An agent whose tier2Fqdn is not under an allowed suffix is not called | no Contract Manager was called | T1. SR-07 already said this scenario cannot prove the suffix check. |
| OFFB-8 | After the contracts ended..., every check runs again | agent-a called 2 times (5 seen) | T1 |
| OFFB-9 | A repeat on a participant in OFFBOARDING revokes the two credentials still SUSPENDED | only VALID and SUSPENDED revoked | T2: the shared agent credential id is added to P's set |
| OFFB-9 | A repeat when every credential is already REVOKED or EXPIRED | no credential of P was changed | T1/T2: the setup attempts' PATCHes fall in the 0.5 s slack after "I note the time" |
| OFFB-9 | A credential revoked by someone else meanwhile does not interrupt and is not counted | revokedCredentials 1 (2 seen) | S1 |
| OFFB-9 | A repeat first suspends a credential still VALID, then revokes it | revokedCredentials 1 (0 seen) | T5 |
| OFFB-9 | 150 VALID credentials are read in pages of 100 | a credential was changed before the last list call | T2, probable. The build lists VALID and SUSPENDED in full before any PATCH (`OffboardingService.changeSteps`). |
| OFFB-9 | The same refusal on the read of P, before the Offboarding mark: 503 | nothing was changed for P | T2 |
| OFFB-10 | Onboarding answers 503: INTERRUPTED, no update | Users and Roles received no update | T2: the previous scenario's account PUTs |
| OFFB-10 | No recorded account: Users and Roles is not called | Users and Roles was not called | T2 |
| OFFB-11 | A refused call creates no attempt and writes one log line (2 rows) | nothing was changed for P | T2 |
| OFFB-11 | The structured log line of an attempt holds every member of the record | revokedCredentials not in the log line | B1 |
| OFFB-12 | Kafka is unavailable: COMPLETED with QUEUED, then SENT within 30 s | Kafka is started again | T3 |
| OFFB-12 | A restart of the service before the relay ran | Kafka is started again | T3 |
| OFFB-25 | A valid request is recorded as PENDING; nothing is checked or changed | no check was run | T1: probe Contract Manager calls |
| OFFB-26 | The requester cannot confirm: 409 sameOperator | nothing was checked or changed | T2: account PUTs of another participant |
| OFFB-26 | A check that finds something active since the request stops the forced attempt | nothing was changed for P | T2 |
| OFFB-26 | A CANCELLED request cannot be confirmed | nothing was checked or changed | T1 |
| OFFB-26 | A CONFIRMED request cannot be confirmed again | nothing was checked or changed | T1: the first confirm's two status PUTs for P fall in the slack after the time mark |
| OFFB-26 | An EXPIRED request cannot be confirmed | nothing was checked or changed | T1 |
| OFFB-26 | The participant was set to OFFBOARDING or OFFBOARDED meanwhile: 409 (row 1) | nothing was checked or changed | T2 |

The 13 scenarios that ended in error are all T3. They are:

- OFFB-8: "A STOPPED attempt changes nothing and writes no e-mail".
- OFFB-9: the two crash and recovery scenarios.
- OFFB-10: "One account update fails".
- OFFB-12: 8 scenarios.
- OFFB-26: "The forced off-boarding runs the steps in the order of a COMPLETED attempt".

### The bug and the gap

- **B1, a build bug (OFFB-11/AC15, Q108):** `OffboardingService.logRecord` writes the whole attempt record as one escaped JSON string in a log member called `offboarding`. The record's members, such as `revokedCredentials`, are therefore not structured members of the log line. This differs from Q108 and OFFB-11/AC15, which ask for the record in the structured line.
- **S1, a spec gap (OFFB-9/AC6):**
  - Step 45 flagged this as SR-09 and owner question 1. The test writer kept the scenario and made the stub answer 200, with the credential already REVOKED, following ARCHITECTURE section 6 ("is accepted and changes nothing").
  - The build counts every 2xx PATCH as a revocation. It reads back only after a non-2xx answer (BUILD-LOG gap 3).
  - Neither side is clearly wrong. The question for the owner: how does the Identity Provider signal that a credential was already revoked, and how is that answer told apart from a fresh revocation for the count?

### Fuzz findings

There are none. No `fuzz-summary.md` was produced for this run, so the OpenAPI contract was not fuzzed. DEVIATIONS notes one contract point the fuzzer would hit: 405 answers use the problem type `methodNotAllowed`, which is not in the contract's Problem enum (R-011).

## 4. Traceability

| Measure | Share |
|---|---|
| Live criteria with every scenario passing | 90 of 199 (45%) |
| Live criteria with at least one scenario | 199 of 199 (100%) |
| Live criteria with code, per the build's `TRACEABILITY.md` | 152 of 199 (76%) |

**Criteria with nothing.** Every live criterion has a scenario. The 47 UI criteria have neither code nor a run scenario: OFFB-18/AC1 to AC11, OFFB-19/AC1 to AC18, OFFB-20/AC1 to AC11 and OFFB-27/AC1 to AC7. OFFB-12/AC8 (the AsyncAPI artefact) has no code beyond the unchanged input file.

**Criteria with code but no scenario that ran:**

- `@wip`: OFFB-2/AC5, OFFB-3/AC10, OFFB-4/AC8, OFFB-4/AC9, OFFB-11/AC10, OFFB-11/AC11, OFFB-12/AC8 and OFFB-12/AC11.
- `@store-down`, skipped: OFFB-3/AC7.
- Ended in a T3 error: OFFB-8/AC2, OFFB-9/AC11, OFFB-10/AC3, OFFB-12/AC1, AC3, AC5, AC9, AC10 and AC12, and OFFB-26/AC5.

The build's traceability also says there is no own test for the cross-instance lock (OFFB-4), the recovery job, or the circuit breaker against real TLS.

## 5. Quality of the build

### Quality targets

| Decision | Target | Measured | Verdict |
|---|---|---|---|
| Q101 | response time | No `load.json`. The build ran no load test. One smoke call took 0.52 s from request to finish. | Not measured (NFR-13). |
| Q102 | throughput | Not measured. | Not measured (NFR-13). |
| Q103 | limits: body 16 KiB, reason 20 to 2000, timeouts, breaker, at most 20 agents | 15 scenarios: 8 passed, 7 failed. Every failure is T1 or T2, and the 400, 413 and 415 answers themselves passed. | No limit found broken. Not fully verified. |
| Q104 | availability, backup and restore | Backup command documented. Restore not exercised. No scenario. | Not measured (NFR-13). |
| Q105 | scaling, two instances | Both backends run. The one scenario (OFFB-4/AC2) failed on T1. | Not verified. |
| Q106 | maintainability, 80% line coverage | 75.6% line coverage (JaCoCo). No mutation score. No static analysis. | Below target. |
| Q107 | shutdown and recovery | 3 scenarios: 0 passed, 1 failed (T3), 2 errors (T3). No own test of the recovery job. | Not verified. |
| Q108 | observability | 7 scenarios: 3 passed, 4 failed (3 on T1/T2, 1 on B1). The D113 counter passes. | Partly met. One build bug (B1). |

### Reuse

`REUSE.md` lists mostly reused building blocks:

- Keycloak with token exchange, and the Spring Security resource server.
- PostgreSQL with JdbcClient and Flyway.
- spring-kafka with a transactional outbox.
- Resilience4j, Apache HttpClient 5, and Actuator with Micrometer.

Code written in-house, each with a reason:

- a 5-line audience validator;
- the Problems class (the contract fixes the exact members);
- a 30-line CIDR check (no library in the stack offers one);
- a 20-line retry loop with the decided waits;
- a 15-line base58btc encoder (no multibase library);
- 10 lines of advisory-lock job wrapper.

No 70c design review (`design-review.md`) exists for this run. There are therefore no 70c verdicts on the `REUSE-` rules and no 70c findings or disagreements to report.

### Own tests

- `UnitTests`, `FlowIntegrationTest` and `smoke.sh` are green, with 75.6% line coverage.
- No mutation testing was done.

### Deviations the build declares

| Rule or decision | Deviation |
|---|---|
| D102, E109, D111 | UI not built |
| API-65 | EmailNotification is plain JSON, not CloudEvents. Overridden by AD-13. |
| D26 style tokens | Service tokens and mTLS calls instead (AD-15) |
| Q106 | Coverage below target; no mutation or static analysis |
| Q101, Q102 | No load test |
| OWT-A03, OWT-A08 | The two locally built images are tagged by version, not by digest. Their bases are pinned. |
| Contract Problem enum | 405 answers use `methodNotAllowed` |
| E110 | Test secrets in `work/.env` |

The build says it did not check the 405 rules one by one.

### Scans

The orchestrator's independent Trivy run and the build's `SECURITY-SCAN.md` agree exactly.

| Target | CRITICAL | HIGH | Build's handling |
|---|---|---|---|
| deps (Maven) | 0 | 0 | Fixed: 3 HIGH removed by pinning lz4-java and snappy-java |
| offboarding-be 1.0.0 | 0 | 0 | Fixed: same pins, plus `apk upgrade` |
| certs 1.0.0 | 0 | 0 | Fixed: pip and setuptools removed (5 HIGH) |
| apache-kafka 4.1.1 | 6 | 99 | Accepted: test broker only. kafka-clients is fixed in 4.1.2 but the image was not upgraded (budget). |
| postgres 16-alpine | 1 | 39 | Accepted: newest digest on 5 Dec 2026. The CRITICAL is in gosu's Go stdlib, used only at start. |
| wiremock 3.13.2 | 0 | 30 | Accepted: test stub; the bundled pebble is never started |
| keycloak 26.8.2 | 0 | 5 | Accepted: vendor image; a newer 26.x digest was not evaluated |

The CycloneDX Maven plugin wrote no file, so the SBOM was produced by Trivy instead.

## 6. New spec gaps

These are questions for the owners that steps 20 to 30 did not raise. They come from the build log and the failures. Items 1, 2 and 6 were also asked at step 45 but remain open.

1. **R-001** (OFFB-9/AC6, section 6): how does the Identity Provider answer a PATCH REVOKED on a credential that is already revoked, and how does the service tell that apart from a fresh revocation for `revokedCredentials`? This is S1.
2. **R-002** (OFFB-10/AC1, I13): in which header or field is the operator's user id passed to Users and Roles? The build chose `X-Simpl-Operator-Id`.
3. **R-003** (E103, D104): does each agent host get its own certificate and credentialId? Are agents and the per-agent breaker keyed by tier2Fqdn or by credentialId? With one shared certificate, a test cannot attribute credential changes to a participant (T2).
4. **R-004** (D103): how can a black-box test see that no Contract Manager was called for a given participant, when Contract Manager requests carry no participant id and agent hosts are shared? One option is a host per participant or per feature. Another is a correlation header the stub can journal.
5. **R-005** (E101, OFFB-2/AC4): what access-token lifespan does the test realm use? 905 s makes the expiry criterion impractical. Should a short-lived test client be decided?
6. **R-006** (OFFB-11/AC15, Q108): must the attempt record appear as structured members of the log line, or may it be embedded as a serialised string? This is B1.
7. **R-007** (OFFB-3, markOffboarding): when the read-back after a failed OFFBOARDING mark also fails, the state is unknown. Is 503 with the start entry left open for the recovery job the decided answer?
8. **R-008** (OFFB-11): when the end entry cannot be written after changes were made, should the answer still be 201 with the result, with the record written later as recovered?
9. **R-009** (OFFB-4): when an attempt outlives its lock and both attempts reach COMPLETED, what is recorded for the second one? The build records INTERRUPTED with status OFFBOARDED and sends no e-mail.
10. **R-010** (listForcedOffboardingRequests): for an unknown participant, is the answer 404 (which needs an Identity Provider read) or an empty list?
11. **R-011** (D101 contract): 405 is not declared in the contract and has no problem type. Add `methodNotAllowed` to the enum, or decide another answer.
12. **R-012** (confirm, section 4.9): when a request is both by the same operator and in a final state, which refusal comes first: sameOperator or the state refusal?
13. **R-013** (OFFB-5, Q103): what happens when a participant has more than 20 VALID agents? The build asks the first 20 and returns NOT_POSSIBLE.
14. **R-014** (OFFB-5, A18): to tell NOT_APPLICABLE from NOT_POSSIBLE, the build reads credentials in any status using the exchanged operator token. Is that the decided token and read?
15. **R-015** (D108 vs the finish line): the smoke and load mappings need an agent that answers, but D108 makes an agent with no answer set return 404. Decide which host carries a default answer (the build used agent-r at low priority).

## 7. Compared with earlier runs

`RUN.json` names no earlier run: this is the first run of this component. It points to Onboarding runs 1 to 3 for the method and the harness, but those results are not part of this run's inputs, so no figures are compared. The harness lessons carried over from them (journal read by filter, load data set up by the load test) were applied. The journal filter still misses two cases: calls that carry no participant id, and credential ids shared across participants.
