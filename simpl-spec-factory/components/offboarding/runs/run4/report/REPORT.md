# Offboarding build, run 4: final report

## 1. In short

The factory built the Offboarding service (`offboarding-be`, Java 21, Spring Boot) and its UI. It also built the stack: Keycloak, PostgreSQL, Kafka, WireMock stubs and agent proxies. The scope was stories OFFB-1 to OFFB-12, OFFB-18 to OFFB-20 and OFFB-25 to OFFB-27.

Result: 282 scenarios passed, 26 failed, 0 not run, of 308. Of the 210 live criteria, 208 have a scenario and 186 have all their scenarios passing. The load test meets every p95 target and every error-rate target. The independent scan finds no HIGH or CRITICAL in the component's own code, dependencies or images.

What it means:
- Most failures trace to a few causes. Four are the build ignoring notes it had (reading gaps). Some are suite faults. Some need an owner's answer.
- Eight failures repeat items the run 3 brief already named (E116/A25, 503 on store error, 405 for undeclared methods). Those are the main thing to fix before run 5.
- The fuzz run found six issues. All six are the same two families: 400 where 405 is decided, and a 500 on an unsupported Content-Type.
- I could not diagnose several failures from the reports. I mark each with its confidence in section 3.

## 2. Results

Scenarios: **282 passed, 26 failed, 0 not run, of 308.** There were 254 API scenarios, 3 store-down scenarios and 51 UI scenarios. Earlier states of the same run were 161 passed, 97 failed and 50 not run (before the stub fix), then 202 passed, 16 failed and 90 not run (before the harness fix). Only the final state counts here.

**Per feature**

| Feature | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| OFFB-2 authentication and roles | 26 | 0 | 0 | 26 |
| OFFB-3 and OFFB-4/AC10 refusals (API plus store-down) | 50 | 4 | 0 | 54 |
| OFFB-4 one attempt at a time | 10 | 1 | 0 | 11 |
| OFFB-5, 6, 8 checks and STOPPED | 24 | 2 | 0 | 26 |
| OFFB-7 checks not possible | 25 | 0 | 0 | 25 |
| OFFB-1, OFFB-10/AC2 checks pass | 6 | 1 | 0 | 7 |
| OFFB-9 interrupted attempts | 14 | 2 | 0 | 16 |
| OFFB-10 Tier 1 accounts | 8 | 0 | 0 | 8 |
| OFFB-11 attempt records (API plus store-down) | 17 | 2 | 0 | 19 |
| OFFB-12 e-mail notice | 8 | 3 | 0 | 11 |
| OFFB-25, OFFB-26 forced requests | 36 | 6 | 0 | 42 |
| Health, metrics, tracing, restore | 10 | 2 | 0 | 12 |
| UI screens (OFFB-18, 19, 20, 27) | 47 | 0 | 0 | 47 |
| UI accessibility (WCAG 2.1 AA) | 1 | 3 | 0 | 4 |
| **Total** | **282** | **26** | **0** | **308** |

The two forced-request features are counted together because the suite files them together.

**Per tag kind.** A scenario can carry several tags, so these rows overlap.

| Tag kind | Passed | Failed | Not run |
|---|---|---|---|
| Acceptance criterion tags (`AC_`) | 262 | 21 | 0 |
| Decision tags D | 124 | 14 | 0 |
| Decision tags E | 12 | 0 | 0 |
| Quality tags Q | 12 | 2 | 0 |
| `@negative` | 120 | 8 | 0 |
| `@slow` | 33 | 4 | 0 |
| `@fault` | 2 | 1 | 0 |
| `@ui` | 48 | 3 | 0 |

**Criteria.** There are 210 live criteria. Another 148 are retired by a decision and have no scenario by design.
- Covered by at least one scenario: 208 of 210.
- All scenarios passing: 186. Not passing: 22 have a failing scenario and 2 have no scenario.
- No scenario: OFFB-11/AC16 and OFFB-12/AC8. COVERAGE.md gives a reason for each. AC16 is not testable black box. AC8 is an artefact check of the AsyncAPI file.

**Decisions.** There are 72 decisions. 37 have a scenario and 26 have all their scenarios passing. 11 have a failing scenario: Q103, Q104, D121, D125, D127, D129, D131, D132, D138, D139 and D142. 35 have no scenario. COVERAGE.md says most of these are environment or method decisions.

**Rules with scenarios (20 rules).** Failing: API-44 (2 of 23), BLG-err-problem (2 of 20), MSV-09 (1 of 1), NFR-04 (1 of 3), NFR-08 (1 of 8), OWASP-04 (1 of 2). All others pass.

## 3. Failures

Classes used: **build bug** (the build differs from a decision), **test bug** (the suite misreads a decision or its setup fails), **spec gap** (ambiguous decision; question in section 6), **reading gap** (the build had the input and did not follow it). Where I could not tell, I say so. I read no code, so these classes rest on the failure messages and the earlier run notes.

### 3.1 Failing scenarios

| # | Scenario (criterion, decision) | Observed | Cause |
|---|---|---|---|
| 1 | A participant that is already OFFBOARDED answers 409 invalidState and nothing is called (OFFB-3/AC2, D132) | 201, participant OFFBOARDED | Probable build bug. Possible spec gap, see item 6 in section 6. |
| 2 | A reason of exactly 2000 characters is accepted (OFFB-3/AC12, NFR-04) | Call answered 201. The step then said "no attempt body yet". | Probable test bug. The step reads a body it never stored (the run 2 lesson on context). Not confirmed. |
| 3, 4 | A method the path does not declare answers 405 with an Allow header, outline rows @1.9 and @1.10 (OFFB-3/AC16, D142, API-44) | 400 invalidInput "The request path or query is not valid" | Build bug and reading gap. D142 says 405 for any undeclared method. The run 3 brief said so. Same family as the fuzz ST204 findings. |
| 5, 6 | A participant that never held a credential has nothing to check, @1.1 and @1.2 (OFFB-5/AC6, OFFB-6/AC7, A40) | The four credential lists were read with 2 different tokens. | Unclear. The build used a second token, possibly the scope change in BUILD-LOG. Spec gap, item 8. |
| 7 | 150 VALID credentials are read in pages of 100, suspended and revoked (OFFB-9/AC10, M3) | VALID list read 3 times, expected 2 | Spec gap, item 7. The text may allow one read per phase. |
| 8 | A credential that someone else revoked meanwhile is skipped and not counted (OFFB-9/AC6, A25) | revokedCredentials 2, expected 1 | **Reading gap.** E116 and A25 were in the run 3 build notes, and this failed in runs 2 and 3. |
| 9 | An OFFBOARDING participant with no recorded passed attempt gets the checks run (OFFB-9/AC12, AD-04) | The Identity Provider stub still held ACTIVE for P. Only `get_participant` was called. | Probable test bug. The setup did not reach OFFBOARDING. This is the "setup must reach its state" lesson from run 3. |
| 10 | A second call while an attempt runs gets 409 resourceInUse (OFFB-4/AC1) | Agent "a" called 0 times, expected 1 | Not determined. Possibly timing between the two calls. Needs a rerun with the journal. |
| 11 | A STOPPED attempt shows every check and activeCount for each FAILED check (OFFB-11/AC2) | ACTIVE_RESOURCE_DESCRIPTIONS is NOT_APPLICABLE, expected PASSED | Spec gap, item 10. |
| 12 | The store is lost before the end entry, the answer is 503 and the recovery job finishes the attempt (OFFB-11/AC18, OFFB-3/AC15, Q104) | 500 internalError | **Reading gap.** The run 3 brief said a store error answers 503 dependencyUnavailable, never 500. The store-down scenarios on the other port pass. The fault here is a live container stop. |
| 13 | An INTERRUPTED attempt and a repeat that completes give exactly one notice, from the second attempt (OFFB-12/AC5) | 0 notices | Not determined. Build bug possible. 8 other notice scenarios pass. |
| 14 | A repeated call on an OFFBOARDED participant writes no new notice (OFFB-12/AC7) | 0 notices, expected exactly 1 | Not determined. It may share a cause with failure 1. |
| 15 | An organization longer than 255 characters is cut to 255 (OFFB-12/AC12, D138, OWASP-04, Q103) | The suite's own stub answer failed the contract check against `CredentialDetailResponse` before the call. | Test bug and spec gap, item 9. The Identity Provider contract caps the field at 255, so the case cannot arise. |
| 16 | The Identity Provider is down when a request is made, nothing is recorded (OFFB-25/AC13, D131) | 201 PENDING | Probable build bug (decision D131). Confirm the stub was really down. |
| 17 | Cancelling while the Identity Provider is down answers 503 (OFFB-25/AC21) | 200 CANCELLED | Same as 16. |
| 18 | An error after the mark ends INTERRUPTED and an ordinary repeat finishes it (OFFB-26/AC6, AD-04) | Result FORCED, checks NOT_POSSIBLE | Not determined. The suite's fault injection may not have fired. |
| 19, 20, 21 | A request id that is not a UUID answers 400 / An unknown request id answers 404 / An Accept header that allows no JSON type answers 406, each "and nothing runs" (OFFB-26/AC10, 11, 12, D121) | "no contract manager of P was called", but the journal held an `activeContractSummary` call to the P agent host | Probable test bug. The journal filter picks up the setup attempt's call. The run 1 lesson was to mark the journal after the probe. The status codes themselves are not named as wrong. |
| 22 | The correlation id and the trace id reach every neighbour call (NFR-08, D127, D139, MSV-09) | Header held `corr-468f...`, expected the literal `corr-{RID}` | Test bug. A placeholder was not resolved (the run 1 lesson). SR-06 of the suite review rewrote this scenario, and the test writer said it was not run against the stack. |
| 23 | An attempt survives a dump, drop, restore and restart of the database (D125, Q104) | `pg_dump` as the application role: permission denied for `flyway_schema_history` | Test bug and spec gap, item 11. E104 and D123 give the application role no right on the migration table. |
| 24, 25, 26 | The participant list, the Off-board confirmation dialog and the stopped result dialog have no WCAG 2.1 AA violations (D129) | `label-content-name-mismatch` (serious), 1 element: the filter toggle button, whose `aria-label` does not contain its visible text | Build bug. One element causes all three failures. The detail page passes. |

### 3.2 Step 45 findings and the failures

- SR-06 (correlation id) was flagged by step 45 and rewritten by the test writer without a run. It now fails for a suite reason (failure 22).
- SR-04 (SIGTERM proof) was flagged. The test writer kept a partial fix. The scenario passes, but with the residual weakness that the writer named.
- SR-01 (governance authority, the blocker) was fixed. The scenario passes now.
- SR-02 and SR-03 guards did not skip or fail anything.
- None of the 26 failures is one that step 45 predicted, except failure 22.

### 3.3 Fuzz findings

Schemathesis, 7 operations, 30 examples, seed 1. 6 failed checks, 0 explained by a decision, 6 findings, 1 server error.

| Operation | Check | Answer | Cause |
|---|---|---|---|
| POST /participants/{participantId}/offboardings | ST204 | 400 | Build bug and reading gap. D142 decides 405 for an undeclared method. Same cause as failures 3 and 4. |
| POST .../forcedOffboardingRequests | ST204 | 400 | Same. |
| POST .../forcedOffboardingRequests/{requestId}/confirmation | ST204 | 400 | Same. |
| POST .../forcedOffboardingRequests/{requestId}/cancellation | ST204 | 400 | Same. |
| GET .../offboardings/{offboardingId} | ST204 | 400 | Same. |
| GET .../forcedOffboardingRequests | ST102 (500 on an undeclared Content-Type) | 500 "An unexpected error occurred" | Build bug. D120 puts 415 before 400, and a 5xx is never allowed. QUALITY.md claimed "0 of 39 malformed requests gave 5xx" from manual probes. The fuzz run shows that claim was too narrow. |

I could not tell whether the OpenAPI declares 405 or 415 for these operations. If it does not, part of this is also a contract problem. I did not read the contract file. Section 6, item 12, asks for the answer.

## 4. Traceability

| Measure | Value |
|---|---|
| Live criteria with all scenarios passing | 186 of 210 (89%) |
| Live criteria with at least one scenario | 208 of 210 (99%) |
| Live criteria with code, per the build's TRACEABILITY.md | The build gives code per story, not per criterion: 18 built stories, all mapped to classes. A per-criterion share cannot be stated. |

- **Criteria with nothing:** OFFB-11/AC16 and OFFB-12/AC8 have no scenario. Their stories do have code.
- **Criteria with a scenario but no pass:** 22 (those in failures 1 to 21 and 24 to 26; some failures share a criterion).
- **Not built, by scope:** OFFB-13 to OFFB-17, OFFB-21 to OFFB-24 and OFFB-28 to OFFB-31 (neighbour stories, stubbed).

## 5. Quality of the build

### 5.1 Quality targets

Measured by `report/load.json` (Locust, 2543 requests, 0 failures, 4.24 requests per second) and the scenario tags.

| Decision | Target | Measured | Verdict |
|---|---|---|---|
| Q101 offboardParticipant | p95 3000 ms | p95 69 ms | Met |
| Q101 confirmForcedOffboardingRequest | p95 3000 ms | p95 49 ms (only 6 requests) | Met, thin sample |
| Q101 getOffboarding | p95 300 ms | p95 14 ms | Met |
| Q101 listForcedOffboardingRequests | p95 300 ms | p95 18 ms | Met |
| Q101 createForcedOffboardingRequest | p95 500 ms | p95 26 ms | Met |
| Q101 cancelForcedOffboardingRequest | p95 500 ms | p95 24 ms | Met |
| Q101 error rate | below 0.1% | 0% on all operations | Met |
| Q102 throughput | 5 requests per second, 1 off-boarding per second, 10 minutes | 4.24 requests per second overall. 686 off-boardings, about 1.1 per second if the run was 10 minutes. I inferred the length from request count over rate. | Partly met. `meets_targets` in the file checks only p95 and error rate. |
| Q103 limits | body, reason, agents, one pending request | 4 scenarios: 3 passed, 1 failed (255 characters, failure 15) | Partly met |
| Q104 availability, RTO, RPO, backup | store-down answers, restore | 2 scenarios: 1 passed, 1 failed (restore, failure 23). 99.5% and 4 hour RTO not testable in a run. 70c rates NFR-06 not met, because no target is set. | Not met in part |
| Q105 design load (NFR-12) | stateless, two backends | Two-backend scenarios pass. Load ran on one instance. | Met by scenario, not measured at design load |
| Q106 maintainability (NFR-09) | review | Not measured by a scenario. 70c: CODE-06 and CODE-09 partly met. | Not measured |
| Q107 graceful shutdown, recovery | 20 s, attempt closed | 7 scenarios pass. SR-04 weakness remains for the cut-off call. | Met, with the SR-04 caveat |
| Q108 observability | metrics, correlation id, trace | 5 scenarios pass, and failure 22 (NFR-08/D127/D139) fails on a suite fault | Partly met |
| NFR-13 | A check or a reason for each Q | 70c: not applicable. COVERAGE.md section 4 gives a check or a reason for each Q. | Not measured here |

### 5.2 Reuse

REUSE.md has one line per catalogue entry. Reused: Keycloak, PostgreSQL with Flyway and JdbcClient, Kafka, the Spring resource server, and Resilience4j for the circuit breaker. Not reused: `simpl-http-client` and `participant-common` (not reachable from public repositories) and `participant-fe-components` (not on the public npm registry). Used instead: the JDK and Apache HttpClient, local enums, and PrimeVue with Tailwind.

70c verdicts on the REUSE rules:

| Rule | Verdict |
|---|---|
| REUSE-01 | Met |
| REUSE-02 | Partly (home-built query parser and CIDR matcher) |
| REUSE-03 | Partly (table-based lock beside advisory locks) |
| REUSE-04 | Met |
| REUSE-05 | Partly |
| REUSE-06 | Partly |
| REUSE-07 | Partly |
| REUSE-09 | Met |

On REUSE-06 and REUSE-07: the retry loop is hand-built although Resilience4j Retry was available, and REUSE.md does not list the hand-built pieces.

### 5.3 70c design review: main findings

Counts from 70c: **MUST** 56 rules (28 met, 16 partly, 3 not met, 9 not applicable). **SHOULD** 97 rules (52 met, 20 partly, 12 not met, 13 not applicable). The 3 MUST rules not met are NFR-06, CODE-11 and OPS-37.

1. Hand-built infrastructure where a library exists: retry loop (`NeighbourHttp.send`), trace context (`CallContext`), query parser (`QueryStrings`), route table and gate filter (`Routes`, `RequestGateFilter`), CIDR matcher (`HostPolicy`).
2. Unbounded growth: `AgentClient.pinned`, the breaker registry, and a new DataSource per `Jobs.purge()` run. Only the backend container has a CPU limit.
3. QUALITY.md claims SpotBugs 4.9.3.0 at threshold High, but `backend/pom.xml` has no SpotBugs plugin. 70c treats the claim as not reproducible. I could not check this independently.
4. The management port is `permitAll` and published as 8487. `PUT /test/clock` sits on it when `OFFBOARDING_TEST_CLOCK=true` (OWT-A02).
5. `application.yml` carries default secrets and test URLs (MACH-07, NFR-11).

Disagreements between 70c and the build documents:
- 70c rates ARCH-07 as partly met. DEVIATIONS.md says not met.
- 70c says REUSE.md is silent on the hand-built items. REUSE-07 is therefore partly met.
- 70c calls its own CODE-11 verdict strict. It follows the rule's letter.
- 70c reviewed 153 rules. DEVIATIONS.md reviews MUST rules "by group" (135 MUST). The 70c review did not cover all rules DEVIATIONS.md lists. A reader should not add the two lists.

### 5.4 Own tests, mutation and deviations

- Backend: 108 tests, 0 failures. Line coverage 82.3% (1435 of 1743 lines), above the 80% gate.
- Mutation (pitest, domain package): 99% (142 of 144 killed), against a target of 60%.
- UI: 101 vitest tests, 91.5% line coverage.
- Not covered by own tests: the agent mTLS call end to end. Only `smoke.sh` covers it.
- Deviations from decisions: the participants subnet is 198.18.4.0/24 (E118 allows it). TRACE returns Tomcat's own Allow header (against D142).
- Deviations from rules (DEVIATIONS.md):
  - API-65 to API-74 (CloudEvents; the decided AsyncAPI wins, and the eventId is UUID v4).
  - CODE-01, CODE-13 (Spotless) and CODE-05 (Prettier).
  - CODE-11 and CODE-39.
  - OPS-06, OPS-33, OPS-35, OPS-37 (no pipeline).
  - OWT-A04 and OWASP-03 (plain HTTP, no encryption at rest).
  - BLG-int-conlang.
  - NFR-06 and REUSE-02.
  - ARCH-07.

### 5.5 Scan results

Independent Trivy scan (`scan-summary.md`) set against the build's SECURITY-SCAN.md:

| Target | CRITICAL | HIGH | Build's SECURITY-SCAN.md |
|---|---|---|---|
| Backend, UI, certgen, nginx and stubs images; dependencies; image 37dc097eebd8 | 0 | 0 | Fixed (lz4-java and snappy-java pinned, `apk` or `apt` upgrade, unused pebble removed). Agrees. |
| postgres (`offb-factory-run4-postgres-local`) | 1 | 25 | Open, accepted: Go stdlib in the upstream `gosu` binary. Agrees. |
| kafka (`offb-factory-run4-kafka-local`) | 0 | 16 | Open, accepted: jars of the vendor distribution. Agrees. |
| keycloak 26.8.2 | 0 | 5 | Open, accepted: no vendor fix. Agrees. |

Totals: 46 HIGH and 1 CRITICAL, all in third-party images. The two sources agree. Each open item has a reason in SECURITY-SCAN.md. The reasons are test-stack-only exposure and no available upstream fix. I did not judge them.

## 6. New spec gaps

These go to step 30 as findings `R-nnn`. They are questions for the owners that steps 20 to 30 did not raise. Items 1 to 5 come from the suite review and are still open.

1. **Refused-call metric names.** D113 names `offboarding_refused_requests_total` (labels operation, status). D139 names `offboarding_refused_calls_total` (tag reason). Does D139 replace D113? Which names and labels must a build expose?
2. **Agent order for the 20-agent limit (OFFB-5/AC13).** Is the order of `agents[]` in the Identity Provider's participant answer the one the service must use?
3. **List state between `expiresAt` and the expiry job (D112).** Does the list show PENDING or EXPIRED in that gap?
4. **Circuit breaker window (E107, D126).** Must the 5 failures be consecutive, or inside a time window?
5. **Restart time and the lock (OFFB-4/AC4, AC6).** Is there a promised maximum restart time for the backend? Without one, the lock-expiry scenarios cannot be reliable.
6. **Repeat on an OFFBOARDED participant (OFFB-3/AC2, OFFB-9/AC12, D132).** What does a call answer when the Identity Provider shows OFFBOARDED but this component holds no passed attempt, for example when the participant was off-boarded elsewhere? 409 or a new attempt? Failures 1 and 14 may depend on this.
7. **Credential list reads (OFFB-9/AC10).** Is the VALID list read once and walked for both suspend and revoke, or read again per phase? The suite expects 2 reads for 150 credentials and the build reads 3.
8. **Token for credential reads (OFFB-5/AC6, OFFB-6/AC7).** Must the four credential lists be read with one token? BUILD-LOG notes `participant:read` against `participantStatus:read`. The latter is not in the E101 scope list. Which scope does the status read-back use?
9. **Organization longer than 255 characters (OFFB-12/AC12, D138).** The Identity Provider contract caps `organization` at 255, so the service cannot receive more. Remove the criterion, or state which contract wins?
10. **STOPPED attempt content (OFFB-11/AC2, OFFB-8).** When a contract check fails, are the remaining checks run and shown with their outcomes, or marked NOT_APPLICABLE?
11. **Role for backup and restore (D125, E104, D123).** Which database role runs `pg_dump` and restore? The application role cannot read the migration history table.
12. **Undeclared method, path and Content-Type order (D142, D143, D120).** If a path parameter is also invalid, is the answer 405, 400 or 415? Must the OpenAPI declare 405 and 415 on each operation? Is TRACE an exception (Tomcat answers it with its own Allow list)?
13. **E114 against OFFB-2/AC5.** E114 accepts IATTR_M as a client role of `offboarding-be`. OFFB-2/AC5 reads as if only the realm role counts. The build and suite follow E114. Amend the criterion?
14. **Criteria not testable black box.** OFFB-11/AC16 and OFFB-12/AC8 cannot get a scenario. Retire them, or reword them to something testable?
15. **STOPPED answer on confirm of a forced request.** The build still carries `forcedRequest` in the answer (BUILD-LOG). Is this wanted?
16. **NFR-06 default.** No availability target, RTO or RPO is set (70c). Supply them, or have the build propose provisional values.
17. **Rules for a stack-only build.** 70c suggests marking API-79, API-80, ARCH-14, CODE-45, OPS-17, OPS-29 and OPS-37 as not applicable (no Helm, pipeline or gateway), and asks that CDM style be fixed (UML for logical and physical models, no ids and audit fields in the CDM).

## 7. Compared with earlier runs

`RUN.json` names run 3: 272 passed, 12 failed of 284 scenarios, with 194 of 210 live criteria passing. Run 4 adds D130 to D143 and E119 to E121.

| Measure | Run 3 | Run 4 |
|---|---|---|
| Scenarios | 284 | 308 |
| Passed | 272 | 282 |
| Failed | 12 | 26 |
| Live criteria with all scenarios passing | 194 of 210 | 186 of 210 |

Run 4 has 10 more passing scenarios but 14 more failures. 24 new scenarios arrived with the new decisions and the UI accessibility checks, and 3 of the 4 accessibility scenarios fail. The pass rate is 91.6%, against 95.8% in run 3. Criteria passing fell by 8.

I could not open the run 3 result files (access was denied), so I cannot say which run 3 failures are gone. From the build notes in `RUN.json`, E116/A25 (failure 8) failed in runs 2 and 3 and fails again. The 503 rule and the 405 rule were notes for run 4 and both still fail (failures 12, 3 and 4). The fixes for the run 1 and run 2 lessons mostly held, with exceptions: unresolved placeholders (failure 22) and journal marking (failures 19 to 21).
