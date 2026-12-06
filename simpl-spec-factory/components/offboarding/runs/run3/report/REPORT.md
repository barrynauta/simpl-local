# Run report: Simpl-Open Off-boarding, run 3 (engine bba3ff1)

## 1. In short

The factory built the Offboarding service (offboarding-be, Java 21 and Spring Boot 4.1.3, PostgreSQL, Kafka outbox) and its Vue UI. The scope was stories OFFB-1 to OFFB-12, OFFB-18 to OFFB-20 and OFFB-25 to OFFB-27.

**272 scenarios passed, 12 failed, 0 not run, of 284.**

- 194 of 210 live criteria have all their scenarios passing (92%). 208 of 210 have a scenario at all.
- 25 of 55 decisions have all their scenarios passing. 34 of 55 have a scenario.
- All 51 UI scenarios passed. Both store-down scenarios passed.
- Load targets were met on all six operations.
- Trivy found no HIGH or CRITICAL finding in the build's own images or its dependencies. Third-party stack images still carry findings.

The 12 failures sort as follows:

| Cause | Count |
|---|---|
| Build bugs (see section 3) | 6 |
| Test bugs | 4 |
| Needs an owner answer or a check of the build | 2 |

The fuzz run found 6 more problems, all build bugs. Two of the build bugs are reading gaps. The build had the decision and did not apply it (E116, E104).

The run is better than run 2 (264 passed, 13 failed, 3 not run, of 280). Only one failure of run 2 is still there (OFFB-9/AC6). The design review (70c) is the larger concern. It finds no data models (DATA-xx), job locks only on the recovery job, no lint or CI, and narrow resilience.

An earlier suite pass ran against a stack where the `agents-tls` proxy had gone stale (about 75 of 88 failures). That was an operator and build-infrastructure problem, not a service defect. This report covers the re-run after the fix (`ADDENDUM-STACK.md`).

## 2. Results

**Scenarios, total:** 272 passed, 12 failed, 0 not run, of 284.

**Per suite:**

| Suite | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| API | 219 | 12 | 0 | 231 |
| UI (browser, step 60) | 51 | 0 | 0 | 51 |
| Store down | 2 | 0 | 0 | 2 |

**Per feature (API suite):**

| Feature | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| OFFB-1 completes | 6 | 1 | 0 | 7 |
| OFFB-2 authentication | 15 | 0 | 0 | 15 |
| OFFB-3 refusals | 38 | 1 | 0 | 39 |
| OFFB-4 one attempt at a time | 9 | 0 | 0 | 9 |
| OFFB-5 contract check | 12 | 0 | 0 | 12 |
| OFFB-6 resource descriptions | 5 | 0 | 0 | 5 |
| OFFB-7 check not possible | 20 | 2 | 0 | 22 |
| OFFB-8 stopped attempts | 8 | 0 | 0 | 8 |
| OFFB-9 interrupted and repeated | 14 | 1 | 0 | 15 |
| OFFB-10 Tier 1 accounts | 7 | 0 | 0 | 7 |
| OFFB-11 records | 18 | 2 | 0 | 20 |
| OFFB-12 e-mail notice | 9 | 2 | 0 | 11 |
| OFFB-25 forced request | 36 | 3 | 0 | 39 |
| OFFB-26 confirmation | 17 | 0 | 0 | 17 |
| Restore, shutdown, limits, observability | 5 | 0 | 0 | 5 |

The store-down suite adds one passing scenario each to OFFB-3 and OFFB-11. The UI suite covers OFFB-18 (11), OFFB-19 (18), OFFB-20 (11), OFFB-27 (7) and WCAG (4), all passing.

**Per tag kind.** A scenario can carry several tags, so the rows overlap.

| Tag kind | Passed | Failed | Not run |
|---|---|---|---|
| Criterion tags (AC_OFFB-...) | 262 | 12 | 0 |
| Decision tags D | 74 | 5 | 0 |
| Decision tags E | 14 | 3 | 0 |
| Quality tags Q | 16 | 1 | 0 |
| Rule tags (API, OWASP, NFR, MSV, MACH, BLG) | 66 | 1 | 0 |
| @negative | 138 | 7 | 0 |
| @fault | 10 | 4 | 0 |
| @slow | 18 | 3 | 0 |
| @ui | 51 | 0 | 0 |

**Criteria:** 210 are live. 148 are retired by decisions D102, D117 and D118.
- 194 have all scenarios passing, 14 have a failing scenario, 2 have no scenario.
- Criteria with a failing scenario: OFFB-1/AC3, OFFB-3/AC15, OFFB-7/AC6, AC9, AC10, OFFB-9/AC6, OFFB-11/AC15, AC18, OFFB-12/AC1, AC9, AC12, OFFB-25/AC1, AC8, AC13.
- No scenario: OFFB-6/AC5, OFFB-12/AC8.

**Decisions:** 55 in the verification. 25 are covered with all scenarios passing. 9 have a failing scenario: D103, D112, E104, E105, E115, E116, D123, D125, Q103. 21 have no scenario:
- D101, D102, D104, D107, D109, D110, D111, D114, D115, D117, D118
- E102, E103, E106, E109, E110, E118
- Q101, Q102, Q106, D128

Q101 and Q102 are covered by the load run, and Q106 by the build's own tests.

**Rules tested** (15, 193 scenario hits): 14 rules fully passing, including API-37, API-38, BLG-err-problem (42 scenarios), OWASP-01, OWASP-02 and NFR-07. OWASP-04 has 1 failing scenario of 2.

## 3. Failures

### 3.1 Failing scenarios

| # | Scenario | Criterion and decision | Cause | Class |
|---|---|---|---|---|
| 1 | Mark, suspension, revocation and OFFBOARDED come in the decided order | OFFB-1/AC3, D103 | The stub journal shows suspend and revoke interleaved per credential. The test expects both suspensions before the revocations. | Build bug if AC3 orders all suspensions first. **Owner question N1** if AC3 allows interleaving. |
| 2 | A mark that fails with a failed read-back gives 503 and no attempt is recorded after the recovery job | OFFB-3/AC15 | The answer was 201 with result STOPPED: a contract check stopped the attempt before the mark was reached. The scenario never got into the state it tests. | Test bug (setup), most likely. The reports do not show the stub state, so I could not confirm it. |
| 3 | An answer 504 on every try is retried twice with waits of 1 and 2 seconds | OFFB-7/AC6, AC9 | Measured gaps are -2.02 s and -1.01 s. Negative gaps mean the test read the journal in the wrong order. The journal lists the newest request first, which a lesson of run 2 already warned about. | Test bug. |
| 4 | Agents and Catalogue that never answer: checks end at 30 seconds, the answer comes within 60, calls are parallel | OFFB-7/AC10, Q103 | Agent A1 was first called 23.0 s after the request. The criterion wants every agent and the Catalogue called together, within 2 s. | Build bug (checks not started in parallel). Likely the Catalogue read goes first. |
| 5 | A credential found REVOKED just before its revocation is skipped and not counted | OFFB-9/AC6, A25, E116 | Counts are (2, 0, 0, 0), expected 1 revoked. The build counts the credential it skipped. | Build bug and **reading gap**. E116, A25 and the run-3 build notes say REVOKED credentials are skipped and not counted. It also failed in run 2. |
| 6 | The application database role cannot update or delete attempt entries and the retention role cannot delete | OFFB-11/AC15, E104, E115, D123 | Role `offboarding` holds UPDATE and DELETE on every table, including `attempt_start` and `attempt_end`. E104 says the application role may only insert attempt entries. | Build bug and **reading gap** (E104 names the role). The design review agrees: the app container runs with owner credentials (ARCH-30). The step checks "any table", which is too broad for `job_lock`, `participant_lock` and `email_outbox`. The attempt tables are the real failure. Step 45 flagged this as SR-10 (parked, "SQL unverified"). The test writer kept it. |
| 7 | A store lost after changes gives 503 and the recovery job writes the record as recovered | OFFB-11/AC18, D125 | The answer was 500 `internalError`, expected 503 `dependencyUnavailable`. A store error on this path is not mapped. | Build bug. |
| 8 | A completed off-boarding publishes exactly one plain notice with the attempt id | OFFB-12/AC1, AC9, D103, E105 | Two notices were published. It matches the 70c finding: the relay job runs on every instance with no lock, and `queuedMail` has no `FOR UPDATE SKIP LOCKED`. | Build bug. |
| 9 | Line breaks in the organization do not reach the subject or the body | OFFB-12/AC12, OWASP-04 | The step fails on `"Bcc:" not in subject`. The criterion asks for no CR or LF. The text "Bcc:" can stay in the subject as plain text once the line break is gone. | Test bug (over-assertion), medium confidence. I did not read the notice, so a real header injection is not ruled out. |
| 10 | A request is recorded as PENDING and nothing is changed or checked | OFFB-25/AC1, D103, D112 | `KeyError: 'participant'`. The step reads `participant.id` from the forced-request body, which has no such field in the contract. | Test bug. The contract under `specs/` had the schema. Step 45 flagged this scenario (SR-02, fixed). This is a different step. |
| 11 | A call without a token gets 401 and nothing is recorded -- @1.1 | OFFB-25/AC8 | The setup attempt ended COMPLETED, not STOPPED. The stub default let all checks pass for that row. | Test bug (setup). |
| 12 | An unreachable Identity Provider gives 503 on the creation and records nothing | OFFB-25/AC13 | The "nothing recorded" check lists forced requests while the IdP stub is still down and gets 503. | Test bug, or **owner question N2**. |

### 3.2 Fuzz findings

Schemathesis, 30 examples, seed 1. 50,900 cases, 6 unique failures, 0 explained by a decision. The summary header says 7 operations, but the console reports 6 of 6 selected.

| # | Operation | Check | Cause | Class |
|---|---|---|---|---|
| F1 to F5 | POST offboardings, POST forcedOffboardingRequests, POST .../confirmation, POST .../cancellation, GET offboardings/{id} | ST204 | HTTP method QUERY (undeclared) gets 400 `invalidInput`. The contract and the rule want 405. | Build bug. The 405 handling (OFFB-3, D120) covers the tested methods. Unknown methods fall into a generic 400. D120 says unreadable requests must not be mapped to 400 wholesale. Reading gap. |
| F6 | GET /participants/{id}/forcedOffboardingRequests | ST101 | The query string has an empty parameter name, non-ASCII names, `TRUE=null` and a huge integer. The service answers 500 `internalError`. | Build bug. Odd query strings are not rejected cleanly. No decision lists this case. |

No fuzz finding is a contract problem in the OpenAPI.

## 4. Traceability

- **Live criteria with a passing scenario:** 194 of 210 (92%).
- **With a scenario at all:** 208 of 210 (99%).
- **With code, per the build's TRACEABILITY:** 18 of 18 built stories have code. The build lists code per story and per requirement (OB-R01 to OB-R17), not per criterion, so a share per criterion cannot be computed. The per-criterion figure is therefore not available.
- **Own tests:** the build names own tests for most stories. TRACEABILITY says "none" for:
  - D123 (grants and purge not tested)
  - D125 and E108 (store-down and restore)
  - OB-R06 (refusal of new credentials)
  - OB-R10 (Catalogue, a neighbour)
  - OB-4 (concurrency across two instances)
- **Criteria with nothing:**
  - OFFB-6/AC5 has no scenario. COVERAGE says the stub does the identity-attribute mapping. TRACEABILITY lists no code for it.
  - OFFB-12/AC8 has no scenario of its own. It is an artefact check. Every published notice is validated against the AsyncAPI schema in the OFFB-12/AC1 and AC9 scenarios. `docs/asyncapi.yaml` exists.
- COVERAGE.md counts 223 live criteria of the built stories, where verification counts 210. COVERAGE counts criteria retired by D118 as "none". Verification subtracts them. I use the verification figure.

## 5. Quality of the build

### 5.1 Quality targets

| Id | Target | Measured | Verdict |
|---|---|---|---|
| Q101 | p95 3 s offboardParticipant and confirm, 300 ms reads, 500 ms create and cancel | `load.json`: offboardParticipant 62 ms, confirm 27 ms, getOffboarding 16 ms, list 19 ms, create 22 ms, cancel 20 ms. 0 failures on every operation. | Met. |
| Q102 | 5 req/s for 10 minutes, error rate at most 0.1% | 5.29 req/s over 601 s, all requests including setup. Per-operation error rate 0. The 28 failures of 3171 requests (0.88%) are setup requests and not explained in the reports. | Met on the operations. Setup failures unexplained. |
| Q103 | Body 16 KiB, reason 20 to 2000, one pending request, pool 10, at most 20 agents, 1 CPU and 1 GiB | 9 of 10 scenarios pass, including the D124 limits scenario. OFFB-7/AC10 fails (parallel start, 30 s). | Partly met. |
| Q104 | 99.5%, RTO 4 h, RPO 24 h, daily dump | Restore and shutdown scenarios: 5 of 6 pass. No backup job or script exists and no restore was run on a backup (70c, NFR-06). | Partly met. Availability is not measured. |
| Q105 | Stateless, two instances | The two-backend scenario passes. Expiry, relay and retention jobs run unlocked on both (duplicate notice). | Partly met. |
| Q106 | Line coverage 80%, mutation 60% (domain), static analysis without HIGH, complexity at most 10, methods at most 50 lines | Backend 85.7% (JaCoCo, 38 tests). UI 91.9% (106 vitest tests). PIT on `domain`: 130 of 142 killed, 91.5%. Static analysis and complexity not measured. | Partly met. Coverage and mutation targets are met. The rest is not measured. |
| Q107 | Graceful shutdown 20 s, recovery job, outbox at least once | Shutdown and recovery scenarios pass. At-least-once holds, with duplicates seen (see section 3.1 row 8). | Met, with the duplicate-notice defect. |
| Q108 | JSON logs with trace id, record under `offboarding`, metrics, refused counter | 3 scenarios pass. `traceId` is a random UUID per request and is never propagated (70c, NFR-08). | Met by the suite. Partly met per 70c. |
| NFR-13 | Q101 and Q102 "not measured" in QUALITY.md | The build did not run a load test. Step 70 measured both (see Q101 and Q102 above). 70c rated the reasons thin. | Resolved by the load run. Static analysis stays unmeasured. |

### 5.2 Reuse

REUSE.md has one line per catalogue capability (15).
- Used: Keycloak, PostgreSQL, Kafka, and the named patterns.
- Not available: simpl-http-client, participant-common, participant-fe-components, EJBCA and OpenBao. Stand-ins are Apache HttpClient 5 behind `SimplHttpClientAdapter`, a test CA, and environment secrets.
- Not needed: Fuseki, Neo4j, MinIO, UVdesk. The gateway is a platform rule (D124).

70c verdicts:

| Rule | Verdict | Reason |
|---|---|---|
| REUSE-01 | Met | Spring Security with Nimbus, `oidc-client-ts`, JDK crypto. |
| REUSE-02 | Partly | Own `Accept` parser, route regexes, CIDR parser, `base58`. |
| REUSE-03 | Partly | Home-made lock tables. |
| REUSE-04 | Met | |
| REUSE-05 | Partly | "Not available" cannot be verified. |
| REUSE-06 | Partly | |
| REUSE-07 | Partly | REUSE.md omits own implementations and the unused `spring-boot-starter-kafka`. It overstates the breaker. |
| REUSE-09 | Met | |

### 5.3 Main 70c findings

70c reviewed 153 rules. By level:

| Level | Met | Partly | Not met | Not applicable |
|---|---|---|---|---|
| MUST (52) | 26 | 19 | 5 | 2 |
| SHOULD (101) | 36 | 30 | 9 | 26 |

Total: 62 met, 49 partly, 14 not met, 28 not applicable.

1. **No data models.** There is no CDM, LDM or PDM (DATA-01, 02, 03, 29, API-01). DATA-04 to 16 could not be judged.
2. **Unlocked jobs.** `operations.md` says "one instance runs each job". The code locks only recovery. Expiry, relay and retention run on every instance. This is the cause of the duplicate notice (MSV-04, ARCH-07, NFR-12).
3. **No quality gates.** There is no lint, format, ArchUnit or pipeline (CODE-55, OPS-37, CODE-54). Collaborators have no interfaces (CODE-11).
4. **Narrow resilience.** The breaker and retry cover only agent calls and the Catalogue summary. IdP, Onboarding and Users and Roles have a timeout only (MSV-06, CODE-46, ARCH-33, ARCH-34).
5. **Hand-built code and secrets.** Default DB passwords sit in `application.yaml` (MACH-07). The app holds the schema-owner password for Flyway (ARCH-30). A raw `KafkaProducer` is built next to an unused Kafka starter.
6. **Smaller items:** `cancelledBy` spelling (API-15), container limits only on the backends (NFR-05), no backup job (NFR-06, ARCH-19).

**Disagreements with the build's documents:**
- The `operations.md` lock claim, which is wrong for three jobs.
- ARCH-23, listed as not applicable in QUALITY.md. 70c rates it met.
- "Limits covered by Q103", true only for the two backends.
- `threat-model.md`: "Only ids and counts are logged". `RecordLog` logs the `reason` and the operator subject.
- DEVIATIONS.md omits the missing data models, the owner credentials at runtime, the test clock on by default in compose, and the missing linter and pipeline.

70c agrees with the build on SEC-12, SEC-13, CODE-45, ARCH-22, OPS-17 and OPS-29 (not applicable) and on deviation 8.

### 5.4 Own tests and deviations

- **Own tests:** 38 backend tests (unit and Testcontainers), 106 UI tests. Smoke and probe scripts passed. PIT mutation score is 91.5% on the domain package only.
- **Deviations:** 11 listed. None cites a rule id. My mapping to rule ids:
  - 8 (static analysis not measured): NFR-13, Q106.
  - 3 and 9 (stand-ins and an altered agents image): REUSE-05, REUSE-07.
  - 6 (Tomcat answers a bad URL with HTML): OWT-A02, BLG-err-problem.
  - 11 (credential action labels as literals in the UI): UX texts, D129.
  - 7 (no UI browser tests by the build): the step 60 run covers it, 51 of 51 passing.

### 5.5 Scans

HIGH and CRITICAL counts from the orchestrator's Trivy run (`scan-summary.md`), set against `SECURITY-SCAN.md`:

| Target | CRITICAL | HIGH | Build report |
|---|---|---|---|
| backend, ui, stubs, certgen (own images) | 0 | 0 | After: 0 each. Matches. Before: 12, 27, 68 and 3. |
| deps (fs scan) | 0 | 0 | After: 0. Matches. |
| keycloak 26.2 | 9 | 98 | 107 open. Matches. Accepted: stand-in IdP, fix needs 26.4 or later. |
| apache-kafka 4.0.2 | 6 | 71 | 77 open. Matches. Accepted: stand-in broker, newest digest. |
| nginx 1.28-alpine | 8 | 91 | 99 open. Matches. Accepted: test infrastructure. |
| postgres 16-alpine | 1 | 39 | 40 open. Matches. Accepted: store of the local stack. |

The build's fixes were:
- `lz4-java` and `snappy-java` pins.
- `apk` and `apt` upgrades.
- Removing gosu.
- The agents service moved onto the patched stubs image.
- Kafka 4.0.0 to 4.0.2.

D128 allows third-party test images with a reason, and every open item has one. The two reports agree and no discrepancy needs an owner.

## 6. New spec gaps

These go back into step 30 as findings R-nnn.

1. **R-001 (OFFB-1/AC3).** Does the order "mark, suspension, revocation, OFFBOARDED" mean all suspensions, then all revocations? Or does suspend-then-revoke per credential satisfy it? The build interleaves. Owner: OFFB-1 criteria and D103.
2. **R-002 (OFFB-25/AC13).** Does "an unreachable Identity Provider gives 503 and records nothing" also require that the list of forced requests answers while the IdP is down? Today the list needs the IdP and answers 503. SOA-05 says reads need only the store.
3. **R-003 (OFFB-4/AC10 against OFFB-25/AC5 and OFFB-26/AC8).** When an attempt runs and the participant is already OFFBOARDING, does `invalidState` or `resourceInUse` win? Step 45 raised it as question 1 and the test writer marked it open. It is still open and no step 20 to 30 finding answers it.
4. **R-004 (retry scope).** May the service retry a 503 or timeout on revocation, suspension, account update and the Onboarding read? Only checks have a retry rule (step 45 question 2). It also bears on 70c finding 4 (IdP, Onboarding and Users and Roles have no breaker or retry).
5. **R-005 (OFFB-3/AC15).** What exact state starts a "failed read-back after the mark"? The scenario needs a stub setup that passes the checks and fails only the read-back. The criterion does not name it, and the test setup went wrong.
6. **R-006 (D119, build log gap 1).** The client certificate "matches an agent credential of P". Which one, when P has several? The build accepts any active credential id.
7. **R-007 (build log gap 2).** A failed credential read before revocation is not covered. The build treats the credential as not revoked. State the intended outcome (stop, or count as failed).
8. **R-008 (build log gap 3).** The `Location` header form is not fixed. The build returns the path only: `/v1/participants/{pid}/offboardings/{id}`.
9. **R-009 (OFFB-12/AC12).** Does "no line break reaches the subject or body" also forbid the text "Bcc:" after the break is removed? Or only CR and LF? The test over-asserts without an answer.
10. **R-010 (Q108).** Which metric names and labels are required beyond D113, and which log field holds the trace id? Step 45 question 5 is still open. 70c adds that `traceId` is not propagated, so name the standard (W3C trace context or not).
11. **R-011 (job locks).** Add a rule that every scheduled job needs a lock or `SKIP LOCKED`, and that notices carry an event id (MSV-04). 70c findings 2 and 7 show the gap.
12. **R-012 (models).** State whether the build must deliver a CDM, LDM and PDM next to the API (DATA-xx, API-01) and how a "not applicable" claim is checked.
13. **R-013 (undeclared methods).** Which status for an HTTP method the API does not declare, or the server does not know? The fuzz run expects 405 for QUERY. D120 and OFFB-3 give 405 only for named cases.
14. **R-014 (query strings).** State what the service does with unknown or malformed query parameters: ignore, or 400 `invalidInput`? Fuzz finding F6 got 500.
15. **R-015 (infrastructure, from ADDENDUM-STACK).** The build must make `agents-tls` re-resolve its upstream (resolver 127.0.0.11 and a variable in `proxy_pass`), or depend on and restart with `agents`. Otherwise a recreated agents container breaks the whole suite.
16. **R-016 (test input, step 45 question 4).** Does the test clock (E117) also drive token validation? A real token may look wrong with the clock set to a past date.
17. **R-017 (notice texts, step 45 question 6).** OFFB-12/AC10 names "Example ..." values and E107 names "Simpl Test ...". Which must the notice show?

## 7. Compared with earlier runs

Run 2 (same input set): 264 passed, 13 failed, 3 not run, of 280. 187 of 210 live criteria passing.

Run 3: 272 passed, 12 failed, 0 not run, of 284. 194 of 210 live criteria passing. Run 3 adds decisions D120 to D129 and E114 to E118.

**Gone from run 2 (12 of 13):**
- OFFB-2/AC4 expired token (D122, zero skew).
- OFFB-3/AC12 no body, and both AC13 415 rows (D120 order).
- OFFB-9/AC2 and AC8 (every revocation fails).
- OFFB-11/AC4 @1.3.
- OFFB-25/AC9 (415).
- All five UI failures: OFFB-19/AC13, OFFB-20/AC8, AC9, AC11 and OFFB-27/AC4. D129 is met, and all 51 UI scenarios pass.

**Still failing:** OFFB-9/AC6, "A credential found REVOKED ... skipped and not counted". It is the only repeat, and the run-3 build notes named it.

**New in run 3 (11):**
- Build: OFFB-7/AC10, OFFB-11/AC15 (E104, D123, E115), OFFB-11/AC18 (D125), OFFB-12/AC1 and AC9 (duplicate notice).
- Test or order: OFFB-1/AC3, OFFB-3/AC15, OFFB-7/AC6 and AC9, OFFB-12/AC12, OFFB-25/AC1, AC8 and AC13.

Several new failures sit on decisions that run 2 did not have (D123, D125, E115, E116), so part of the shift is new input, not a regression. The run-2 stack-proxy loss is not in the count (see section 1).
