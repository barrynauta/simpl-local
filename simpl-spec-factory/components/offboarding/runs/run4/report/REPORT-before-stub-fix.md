# Final report: Simpl-Open Offboarding, build run 4

## 1. In short

**What was built.** The Offboarding service (`offboarding-be`: Java 21, Spring Boot 4, PostgreSQL 16, Kafka outbox) and its Vue 3 UI. The stories in scope were OFFB-1 to OFFB-12, OFFB-18 to OFFB-20 and OFFB-25 to OFFB-27. The build also produced its docker stack: Keycloak realms, WireMock stubs, 61 agent certificates and a test CA.

**How it scored.** 161 scenarios passed, 97 failed and 50 were not run, of 308. 93 of 210 live criteria (44%) have all their scenarios passing. 8 of 72 decisions (11%) do.

**What it means.** Authentication, the problem-detail form, the forced-request create and list paths, the UI (47 of 51 scenarios) and the load targets work. The core flow does not run in the test stack. In almost every scenario that expects a COMPLETED or INTERRUPTED attempt, the attempt ended STOPPED. The check `ACTIVE_CONTRACTS` was `NOT_POSSIBLE`, and the stub for the participant agent's Contract Manager logged no call. That one cause probably explains most of the 97 failures. It sits in the build or its stack, not in the specs.

Because that flow never completes, the result says little about the later steps: credential revocation, account disabling, the e-mail notice, repeats and the forced confirmation. Those steps are mostly untested in effect, not shown to be wrong.

The suite itself was sound. Step 45 found 1 blocker and the test writer fixed it. That scenario, "The governance authority cannot be forced", passes.

Quality gates the build set for itself are met (82.3% line coverage, 99% mutation score, 108 backend tests, 101 UI tests). Load targets are met. Three problems remain:
- Independent scans match the build's own list of accepted third-party findings.
- One quality claim, SpotBugs, cannot be reproduced.
- The fuzz run found 6 failures.

## 2. Results

Totals (`verification.md`, the three suite runs combined): **161 passed, 97 failed, 50 not run, of 308 scenarios.**

**Per feature.** I computed these from the three result files (`api.json`, `ui.json`, `store-down.json`). Feature names are shortened. The store-down scenarios are included in their features.

| Feature | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| Authentication and role checks (OFFB-2) | 24 | 2 | 0 | 26 |
| Refusals and failures of off-board (OFFB-3, OFFB-4/AC10) | 21 | 8 | 25 | 54 |
| Contract check, resource description check, STOPPED (OFFB-5, 6, 8) | 7 | 11 | 8 | 26 |
| Checks that cannot be performed (OFFB-7) | 11 | 8 | 6 | 25 |
| Off-boarding when checks pass (OFFB-1) | 0 | 6 | 1 | 7 |
| Interrupted attempts and repeats (OFFB-9) | 0 | 13 | 3 | 16 |
| Tier 1 accounts disabled (OFFB-10) | 0 | 8 | 0 | 8 |
| One attempt at a time (OFFB-4) | 0 | 9 | 2 | 11 |
| Attempt records and read back (OFFB-11) | 10 | 7 | 2 | 19 |
| E-mail notice (OFFB-12) | 1 | 10 | 0 | 11 |
| Forced requests (OFFB-25, OFFB-26) | 31 | 8 | 3 | 42 |
| Health, metrics, tracing, restore, shutdown | 8 | 4 | 0 | 12 |
| UI screens (OFFB-18 to OFFB-20, OFFB-27) | 47 | 0 | 0 | 47 |
| UI accessibility (WCAG 2.1 AA) | 1 | 3 | 0 | 4 |
| **Total** | **161** | **97** | **50** | **308** |

The reports do not give a reason for each not-run scenario. They are skipped scenarios, and two store-down scenarios have an error with no message. The SR-02 and SR-03 guards (steps that skip when setup is too slow) also skip scenarios.

**Per tag kind.** Counts are scenarios that carry at least one tag of the kind. A scenario with several tags counts in each kind, and the columns do not sum to 308.

| Tag kind | Scenarios | Passed | Failed | Not run |
|---|---|---|---|---|
| Criterion (`AC_`) | 341 | 167 | 115 | 59 |
| Decision (`D`, `E`, `Q`) | 181 | 119 | 42 | 20 |
| Rule (API, BLG, NFR, OWASP, MSV and others) | 146 | 102 | 16 | 28 |

**Criteria** (`verification.md`): 210 live criteria and 148 retired by a decision.
- 208 have a scenario. OFFB-11/AC16 and OFFB-12/AC8 have none, by design (see section 4).
- **93 have all scenarios passing.**
- **91 have at least one failing scenario.**
- **22 have scenarios but none ran.** For example OFFB-3/AC3, OFFB-5/AC1, OFFB-6/AC1 and OFFB-8/AC2.
- 2 have a pass and a not-run scenario: OFFB-3/AC13 and OFFB-11/AC4.

**Decisions:** 72 in scope. 37 have a scenario and **8 have all scenarios passing.** The 35 without a scenario are mostly stack or process decisions (D101 to D104, E101 to E110, E113 to E116, E118, E119 and others), recorded as "no scenario by design" in `COVERAGE.md`. Decisions with the most failures are D130 (3 of 3), D132 (4 of 5), D138 (2 of 2), D125 (2 of 2), D105 (2 of 2) and D129 (3 of 51, all accessibility).

**Rules tested:** 20. Rule-tagged scenarios: 102 passed, 16 failed, 28 not run. Rules with a failing scenario: API-44, BLG-err-problem, MSV-09, NFR-04, NFR-07, NFR-08, OWASP-02, OWASP-04, OWASP-08 and OWASP-10.

## 3. Failures

### 3.1 Shared cause: the contract check ends NOT_POSSIBLE

Typical assertion messages:
- `ACTIVE_CONTRACTS outcome is NOT_POSSIBLE, expected PASSED`
- `the contract manager of P received no call within 20 seconds`
- `agent called 0 times, expected 3`
- `result is STOPPED, expected COMPLETED`
- `result is STOPPED, expected INTERRUPTED`

The agent stub's journal shows no call at all. So the failure comes before the request leaves the backend, or in the route to the agent. It is not a wrong answer from the agent. A wrong answer would show a call. The cause is not established in the reports. Candidates, in the order I would look:
- The host or address policy (`HostPolicy`) or DNS resolution for the pool hosts `agent-01.example` to `agent-60.example`.
- The mTLS path.
- The non-default agent subnet 198.18.4.0/24 (`DEVIATIONS.md` item 1; E118 allows it).

The build's own smoke test passed (BUILD-LOG, fix 6 and the final smoke), and the build's tests do not cover the agent mTLS call. That matches `BUILD-LOG.md`, "Not implemented". **Classification: build bug (or stack bug), unconfirmed.** It is not a spec gap. A related lesson was already in the brief ("lessons_from_offboarding_run1": every contract check ended NOT_POSSIBLE). The build had the input and ran the check only with a smoke test, so I call it a **reading gap** for the stack, not a decision question. The orchestrator should read the backend log for one failing scenario to confirm.

This cause very likely accounts for the failing scenarios in these groups. Each one sets up an off-boarding that has to pass the checks first.
- **Off-boarding with passed checks (OFFB-1):** all 6 failing scenarios. Examples: "Provider and consumer with three credentials and one Tier 1 account are off-boarded", "Order of the calls to the Identity Provider", "Only VALID and SUSPENDED credentials are revoked", "150 VALID credentials are read in pages of 100", "An operator without role T1UAR_M can off-board" and "Every neighbour call carries the token its decision names".
- **Interrupted attempts and repeats (OFFB-9):** all 13, expecting INTERRUPTED or COMPLETED and getting STOPPED.
- **Tier 1 accounts (OFFB-10):** all 8.
- **One attempt at a time (OFFB-4):** all 9. "Two calls at the same moment on two backends, exactly one runs" answered `[201, 201]`: both calls ended STOPPED and neither held the lock. The crash-lock scenario `A lock left by a crashed backend still holds within 120 seconds` also fails. Step 45 flagged this one as fragile (SR-02). The writer added a skip guard and kept it. It still fails, and I cannot tell from the reports whether the cause is the guard or the shared fault.
- **Attempt records (OFFB-11):** 7. Examples: "A completed attempt is read back with every member of the record", "An INTERRUPTED attempt is read back with the counts as answered", and the two log scenarios (AC14, AC15).
- **E-mail notice (OFFB-12):** 10 of 11. Step 45 flagged the Kafka-down scenario as fragile (SR-08, "exactly one" against at-least-once). The writer fixed it. It is still failing, because no attempt completes.
- **Forced requests (OFFB-26 and OFFB-25/AC3, AC5):** 8. These include "A second operator confirms and the participant is off-boarded with result FORCED" and "An error after the mark ends INTERRUPTED and an ordinary repeat finishes it".
- **Contract and resource checks (OFFB-5 to OFFB-8):** 11 plus 8. They fail on counts, on "STOPPED" results that never carry the counts, or on `agent not called`. Examples: "Agreements and negotiations are added up", "At most 20 agents are asked and the rest makes the check NOT_POSSIBLE", "The operator's Tier 1 token is not sent to the participant agent" and the three "transient error is tried three times" outlines. For the OFFB-7 scenarios that expect NOT_POSSIBLE, the outcome matches by accident but the agent-call counts do not.
- **Refusals (OFFB-3, OFFB-4/AC10):** 6 scenarios. They expect 409 or 503 and get 201 STOPPED because the set-up off-boarding stopped before the step under test:
  - "A participant that is already OFFBOARDED answers 409 invalidState and nothing is called".
  - "Setting OFFBOARDING fails and the status read back shows ACTIVE".
  - "After a 503 the lock does not refuse a repeat and the repeat completes".
  - "A timed-out status change that the Identity Provider applied is read back and the attempt goes on".
  - "A reason of exactly 2000 characters is accepted".
  - "Setting OFFBOARDING fails with 500 and the read-back fails too".
- **Authentication (OFFB-2):** "A user with role IATTR_M passes the token and role checks" (AC1) and "IATTR_M held only as a client role of offboarding-be is accepted" (AC5, E114). Both end with an off-board call and stop at STOPPED. I read them as the same cause, not as an E114 mistake.
- **Operations:** "Metrics show requests per operation and attempts per result" (needs a COMPLETED attempt), "The correlation id and the trace id reach every neighbour call" (needs agent calls), "An attempt survives a dump, drop, restore and restart of the database" (D125, Q104) and "SIGTERM ends the container within 20 seconds and the cut-off attempt gets an end entry" (D125, Q107). Step 45 flagged the SIGTERM scenario as an under-assertion (SR-04, partly fixed). It fails, probably for the shared cause.
- **Store-down (D123, D125):** 2 scenarios did not run: the start-entry refusal, and "A participant in OFFBOARDING stays untouched while the store is down and a repeat finishes it later". One of the 3 store-down scenarios passed.

For each of these, the failing step is the first one that depends on a finished attempt. Until the shared cause is fixed, no scenario here proves a decision wrong.

### 3.2 Independent failures

1. **"A method the path does not declare answers 405 with an Allow header", outlines @1.9 and @1.10** (AC_OFFB-3_AC16, D142, API-44, BLG-err-problem). Expected 405, got 400 `invalidInput` ("The request path or query is not valid"). This is the same behaviour the fuzzer reports (3.3, ST204). **Build bug against D142.** The build checks the path or query before the method. Related: `DEVIATIONS.md` item 2 (TRACE is answered by Tomcat with its own Allow list). I could not confirm whether the two outlines are TRACE or another method.
2. **Accessibility, 3 scenarios** (D129, WCAG 2.1 AA): "The participant list has no WCAG 2.1 AA violations", "The Off-board confirmation dialog has no WCAG 2.1 AA violations", "The stopped result dialog has no WCAG 2.1 AA violations". The axe rule is `label-content-name-mismatch` (serious, WCAG 2.5.3): an element's accessible name does not contain its visible text. **UI build bug.** The participant detail page passes. The 47 UI scenarios for the screens pass.

### 3.3 Fuzz findings (`fuzz-summary.md`)

Schemathesis ran against the OpenAPI contract with 30 examples per operation: 7 operations, 6 failed checks, 0 explained by a decision, **6 findings**, 1 server error.

| Finding | Cause |
|---|---|
| ST204 on POST `/participants/{participantId}/offboardings`, POST `/forcedOffboardingRequests`, POST `.../confirmation`, POST `.../cancellation`, GET `/offboardings/{offboardingId}` | An undeclared method on these paths gets 400 instead of 405. **Build bug against D142** (405 with a declared `Allow`). The suite sees the same in the two 405 scenarios above. Not in the fuzz known list, and no decision explains it. |
| ST102 on GET `/participants/{participantId}/forcedOffboardingRequests` | An undeclared request Content-Type gives **500** `An unexpected error occurred`. **Build bug.** D120 fixes the order: wrong media type is 415, then no body 400. Violates API-44 and BLG-err-problem (problem details for every error). The build's own fuzz check (QUALITY.md: "0 of 39 malformed requests gave 5xx") did not cover a content type on a GET. |

Neither finding is a contract problem in the OpenAPI, and neither is a gap in the decisions: D120 and D142 are clear. Step 45 did not flag them, and no scenario was kept against a flag.

## 4. Traceability

From `verification.md` and the build's `TRACEABILITY.md`, with 210 live criteria:

| Measure | Result |
|---|---|
| Live criteria with a passing scenario (all scenarios passing) | 93 of 210 (44%) |
| Live criteria with a passing scenario of any kind (at least one passes) | 93 plus the 2 with a pass and a not-run scenario: 95 of 210 (45%). The 91 with a failing scenario are not counted, because the table lists passes only when none fail, except as shown. |
| Live criteria with a scenario at all | 208 of 210 (99%) |
| Live criteria with code in the build's traceability | 210 of 210 by story: all 18 built stories map to classes. The map is per story, not per criterion, so it does not show which criteria a class covers. |

The two criteria with no scenario:
- **OFFB-11/AC16** (a running attempt answers 404): a client cannot know the id of a running attempt, so it cannot be tested from outside.
- **OFFB-12/AC8**: an artefact check of the AsyncAPI file, not behaviour of the service. OFFB-12/AC9 checks the published message shape instead.

Criteria with a scenario but no run (22) are listed in section 2. Criteria with code but nothing else: none.

## 5. Quality of the build

### Quality targets (Q decisions)

| Decision | Target | Measured | Verdict |
|---|---|---|---|
| Q101 `offboardParticipant` p95 | 3000 ms | 74 ms (651 requests, 0 failures) | Met |
| Q101 `getOffboarding` p95 | 300 ms | 9 ms (1129 requests) | Met |
| Q101 `listForcedOffboardingRequests` p95 | 300 ms | 15 ms (267) | Met |
| Q101 `createForcedOffboardingRequest` p95 | 500 ms | 21 ms (219) | Met |
| Q101 `cancelForcedOffboardingRequest` p95 | 500 ms | 23 ms (209) | Met |
| Q101 `confirmForcedOffboardingRequest` p95 | 3000 ms | 39 ms (6) | Met, thin sample (6 requests) |
| Q101 error rate | 0 | 0 of 2481 requests | Met |
| Q102 design load | 5 requests per second, 1 off-boarding per second | 4.15 requests per second overall; 651 off-boardings | Not reached at 5 per second; the off-boarding rate matches. |
| Q103 (20 agents asked, the rest `NOT_POSSIBLE`) | 20 agents | 4 scenarios, 2 failed | Not verified (shared cause) |
| Q104 restore of an attempt | survives dump, drop, restore | 2 scenarios, 1 failed | Not shown |
| Q105 design load | described in the decisions | not a measured target | Not measured |
| Q106 maintainability (NFR-09) | by review | `COVERAGE.md`: no scenario | Not measured here |
| Q107 shutdown, at-least-once | SIGTERM within 20 s, end entry | 7 scenarios: 6 passed, 1 failed | Partly |
| Q108 metrics | per operation and per result | 5 scenarios: 4 passed, 1 failed | Partly |
| NFR-13 | n/a | 70c marked it not applicable ("judged in step 70 report"). The load targets are met on stubbed neighbours and one replica. Q102's rate is not fully reached. | Left for the spec owners |

**Caveat on the load result:** the load test used participant ids that the stubs answer with all checks passed, and it ran with the same stack in which the real flow fails in the suite. The load numbers are therefore for the path the load data takes, and I would not read them as proof that the flow under real checks meets the targets.

### Reuse

`REUSE.md` lists one decision per catalogue entry:
- Reused: Keycloak, PostgreSQL, Kafka, the Spring Security resource server, the architectural patterns (outbox, circuit breaker, graceful degradation) and PrimeVue plus Tailwind from npm.
- Not run by design: the Tier 1 gateway, OpenBao and EJBCA.
- Not reused (REUSE-02): `simpl-http-client` and `participant-common` (not reachable from public repositories), and `participant-fe-components` (not on the public npm registry).

The 70c review rates **REUSE-07 as partly met**. `REUSE.md` omits the hand-built:
- retry loop (`NeighbourHttp.send`, `AgentClient.callWithRetries`; Resilience4j has a Retry module, and `REUSE.md` lists "retries with backoff" as reused),
- trace-context generator (`CallContext`),
- query-string parser (`QueryStrings`),
- route table and gate filter (`Routes`, `RequestGateFilter`),
- CIDR matcher (`HostPolicy`).

It rates REUSE-02 and REUSE-03 and REUSE-05 and REUSE-06 as partly met, REUSE-01, REUSE-04 and REUSE-09 as met.

### Main 70c findings

Counts: MUST 56 reviewed (28 met, 16 partly, 3 not met, 9 not applicable). SHOULD 97 reviewed (52 met, 20 partly, 12 not met, 13 not applicable). The five main findings:
1. Hand-built infrastructure where a library exists (list above).
2. Unbounded growth: `AgentClient.pinned`, the circuit-breaker registry per host, and `Jobs.purge()` building a new DataSource on every run. Only the backend has a CPU limit (NFR-05).
3. **`QUALITY.md` says SpotBugs 4.9.3.0 ran at threshold High with 0 findings, but `backend/pom.xml` has no SpotBugs plugin.** I treat the claim as not reproducible.
4. The management port is `permitAll` and published (8487). `OFFBOARDING_TEST_CLOCK=true` enables a state-changing `PUT /test/clock` there (OWT-A02, partly met).
5. `application.yml` carries default secrets and stub URLs, and `Jobs.jdbcUrl()` reads the environment directly (MACH-07, NFR-11).

Rules the 70c review finds not met: NFR-06 (no availability target, RTO or RPO), API-79 and API-80 (topic name `notifications` has no prefix), CODE-11, ARCH-14, OPS-37.

**Disagreements with the build's own documents:**
- 70c rates ARCH-07 as partly met (the build says not met).
- It rates CODE-11 "not met" by the letter of the rule but says that is stricter than needed.
- It rejects the SpotBugs claim and the REUSE.md retry line.

### Own tests, deviations and scans

- **Own tests:** 108 backend tests, 0 failures. Line coverage 82.3% (1435 of 1743; gate 80%). Mutation score 99% (142 of 144 killed, `domain` package only; gate 60%). 101 UI tests with 91.5% line coverage. The agent mTLS call is not covered by own tests (smoke only). The suite's failures show this gap matters.
- **Deviations from the decisions:** (1) participants subnet 198.18.4.0/24 (E118 allows it); (2) TRACE answered by Tomcat with the wrong `Allow` (D142).
- **Deviations from the rules:** API-65 to API-74 (plain EmailNotification, decision wins; random UUID v4 eventId), CODE-01, CODE-13, CODE-05 (no formatters), CODE-11, CODE-39, OPS-06, OPS-33, OPS-35, OPS-37 (no pipeline), OWT-A04, OWASP-03 (plain HTTP per E106, unencrypted test volume), BLG-int-conlang (no Content-Language), NFR-06, REUSE-02, ARCH-07.
- **Scans (independent Trivy, HIGH and CRITICAL):**

| Target | CRITICAL | HIGH |
|---|---|---|
| backend, ui, stubs, nginx, certgen, `deps`, `37dc097eebd8` | 0 | 0 |
| kafka | 0 | 16 |
| postgres | 1 | 25 |
| keycloak 26.8.2 | 0 | 5 |

  `SECURITY-SCAN.md` accepts exactly these: postgres 25 HIGH and 1 CRITICAL (Go stdlib in `gosu`), kafka 16 HIGH (vendor jars), keycloak 5 HIGH, and reports 0 in its own code, dependencies and images. The independent numbers match. The build fixed lz4-java and snappy-java, ran `apk upgrade` or `apt-get upgrade` in every image, and removed the unused `pebble` binary. The open findings are in third-party images used unchanged and are test-stack only.

## 6. New spec gaps

The first five come from the step 45 review (its "Questions for the decisions"), and the writer kept their scenarios tolerant. The rest come from the build log and the failures. Each can go back to step 30 as `R-nnn`.

1. **Refused-call metric name.** D113 names `offboarding_refused_requests_total` with labels `operation` and `status`. D139 names `offboarding_refused_calls_total` with tag `reason`. Does D139 replace D113? Which names and labels must a build expose?
2. **Agent order for the 20-agent limit** (OFFB-5/AC13). Is the order of `agents[]` in the Identity Provider's getParticipant answer the order the service must use?
3. **State of a forced request between `expiresAt` and the expiry job** (D112). Does the list show PENDING or EXPIRED in that gap? The decision answers 409 on confirmation but is silent on the list.
4. **Circuit breaker failure window** (E107, D126). Must the 5 failures be consecutive, or inside a time window?
5. **Backend restart time** (OFFB-4/AC6, Q107). Is there a promised maximum restart time? Without one the "lock still holds within 120 seconds" scenario cannot be made reliable.
6. **Scope for the status read-back.** The Identity Provider changes file names `participantStatus:read`. E101's scope list has `participant:read`. Which one does the service request? The build used `participant:read` and both exist in the realm (BUILD-LOG).
7. **Answer of a confirm that ends STOPPED.** Does it carry `forcedRequest` (the build's choice, BUILD-LOG), or only the attempt?
8. **TRACE and the `Allow` header** (D142 against `DEVIATIONS.md` item 2). Is Tomcat's `Allow` list for TRACE acceptable, or must TRACE also be answered by the application?
9. **Order of checks for an undeclared method with an invalid path** (D142, D120, D143). When the path parameter is invalid and the method is undeclared, is the answer 405 or 400? The fuzz findings depend on this. My reading is 405, but no decision states the order between method, path and query checks.
10. **NFR-06 default.** No availability target, RTO or RPO exists (70c: NFR-06 not met; `operations.md` says "not set"). Who proposes the value, and is a build allowed to state a provisional one?
11. **Q102 design load.** Is 5 requests per second the total or per operation? The load test reached 4.15 total, with the off-boarding rate at the decided 1 per second.
12. **Platform pieces that a stack-only build cannot have** (Helm, pipeline, gateway, ELK): API-80, ARCH-14, CODE-45, OPS-17, OPS-29, OPS-37. The input should mark these not applicable, or decide the build owes a stand-in.

## 7. Compared with earlier runs

The inputs I read name earlier runs only through the lessons in `RUN.json`. They give no scores, except the example in the brief: Off-boarding run 1 had 212 of 225 API scenarios passing. So I make no score comparison.

What carries over:
- **Run 1's agent lesson came back.** In run 1 every contract check ended `NOT_POSSIBLE` because a stub answer lacked `countedAt` (listed in `lessons_from_offboarding_run1`). In run 4 the same symptom (`NOT_POSSIBLE` on every contract check) appears again with a different, still unconfirmed cause. The stub template fix (BUILD-LOG, fix 6) is in the build. Run 4 shows that a smoke test of one host does not cover the 60-host pool and the per-scenario host assignment.
- **The build notes from run 2 were applied.** Body-check order (D120), zero clock skew (D122) and REVOKED skipping (E116) are in the code. The authentication, problem-form and forced-request create and list scenarios pass (OFFB-2 24 of 26, 31 of 42 in forced requests).
- **Run 2's lesson on running steps once for real** was partly applied. The 45b fixes were dry-run only ("none of the fixes has been run", SUITE-REVIEW).
