# Final report: dome-bridge, simpl-open-dome-bridge-run1

This report replaces an earlier one for the same run, which said NOT GOOD ENOUGH. That one was written before the test suite was corrected and run again.

## 1. In short

**What was built.** The DOME Marketplace Bridge, backend only, with its test stack. Scope was DOME-1 to DOME-6 and DOME-10 to DOME-19. It has 4154 own lines and 95.8 % own line coverage.

**How it scored.** The verdict is **GOOD ENOUGH**.

- Scenarios: 347 passed, 11 failed, 69 not run, of 427.
- Criteria: 209 passed, 11 failed, 2 not run, of 222.
- In the first of the two final runs, 358 scenarios passed, 0 failed, 69 were not run, of 427.

**What it means.**

- All 11 failures come from the second run. It used a stack that already held an onboarding. I found no failure that shows a fault in the Bridge.
- The design review found real weaknesses that no scenario tests. Examples: the chart admits only the gateway, and the secret store token is never renewed.
- The real DOME was never called. The stubs show how the build and the suite think DOME works (O5, O6).

**Trust notes.**

- The test suite was corrected and resealed three times after the build. All three were test bugs: a step setup error (248 errors), lost counters, and a wrong comparison. "No hand fix recorded" in `acceptance.md` refers to the build, not to the suite.
- The engine seal broke twice in earlier invocations (steps `write` and `design`), because engine files changed. `RUN.json` explains the first. I found no note for the second, which changed `acceptance.py` and `verify.py`.
- Test writer and code writer used models of one family. The run warns that they are not independent.

## 2. Results

A scenario counts as failed if it failed in either of the two final runs.

### Totals

| Measure | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| Scenarios | 347 | 11 (all unstable) | 69 | 427 |
| Criteria | 209 | 11 | 2 | 222 |
| Decisions | 40 | 3 | 4, and 9 with no scenario | 56 |
| Regression scenarios | 0 | 0 | 0 | 0 |

- Not run: 65 `@wip` (out of scope, including 29 UI scenarios), 3 `@store_down` and DOME-4 AC1.
- The 3 `@store_down` scenarios **passed** in their own run (`store-down.json`). Step 70a still counts them as not run.
- The 2 criteria not run are DOME-1/AC4 and DOME-4/AC1.

### Per feature

| Feature | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| DOME-1 | 3 | 0 | 1 | 4 |
| DOME-2 | 12 | 1 | 0 | 13 |
| DOME-3 | 5 | 0 | 0 | 5 |
| DOME-4 | 3 | 0 | 1 | 4 |
| DOME-5 | 7 | 0 | 0 | 7 |
| DOME-6 | 27 | 0 | 0 | 27 |
| DOME-7, 8, 9 | 0 | 0 | 35 | 35 |
| DOME-10 | 12 | 3 | 0 | 15 |
| DOME-11 | 12 | 1 | 0 | 13 |
| DOME-12 | 16 | 1 | 0 | 17 |
| DOME-13 | 17 | 2 | 0 | 19 |
| DOME-14 | 18 | 1 | 0 | 19 |
| DOME-15 | 33 | 0 | 0 | 33 |
| DOME-16 | 15 | 0 | 0 | 15 |
| DOME-17 | 16 | 0 | 0 | 16 |
| DOME-18 | 7 | 1 | 0 | 8 |
| DOME-19 | 6 | 1 | 0 | 7 |
| DOME-20 to 23 | 0 | 0 | 25 | 25 |
| Limits (decisions) | 29 | 0 | 0 | 29 |
| Search (decisions) | 23 | 0 | 0 | 23 |
| Offering records (decisions) | 19 | 0 | 0 | 19 |
| Authentication, authorisation and input forms (decisions) | 25 | 0 | 0 | 25 |
| Order of checks, versions, profile and health (decisions) | 42 | 0 | 0 | 42 |
| The store is not reachable (decisions) | 0 | 0 | 3 | 3 |
| Accessibility of the DOME screens | 0 | 0 | 4 | 4 |

### Per tag kind (tags overlap)

| Tag | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| Specified (with an AC tag) | 219 | 11 | 62 | 292 |
| Own (no AC tag) | 128 | 0 | 7 | 135 |
| `main` | 54 | 2 | 33 | 89 |
| `corner` | 155 | 9 | 29 | 193 |
| `negative` | 203 | 9 | 3 | 215 |
| `decisions` | 138 | 0 | 0 | 138 |
| `P1` | 57 | 1 | 37 | 95 |
| `P2` | 88 | 10 | 25 | 123 |
| `P3` | 64 | 0 | 0 | 64 |
| `stack` | 13 | 0 | 0 | 13 |
| `replica` | 3 | 0 | 0 | 3 |
| `no_onboarding` | 0 | 10 | 0 | 10 |
| `store_down` | 0 | 0 | 3 | 3 |
| `ui` | 0 | 0 | 29 | 29 |

### Decisions

- **With a failed scenario (3):** D20, D24, D33.
- **Partly or fully not run (4):** D23, D26, D30, E4. D23 and D26 wait only on `@store_down` scenarios, which passed in their own run.
- **No scenario (9):** D1, D35, D36, D37, E1, E5, E6, E9, Q5.
- **Rules tested:** 11. All passed, except that BLG-err-sanit has 2 passed, 0 failed, 1 not run, of 3.

### Fix rounds

The counts of the two rounds cannot be compared, because the suite changed between them.

**Round 1** ran on a suite with a harness bug.

- 257 scenarios (19 failed, 238 errors) went to the code writer. Afterwards 7 failed and 248 errored.
- The build log names three real faults repaired (section 3).
- Passed went from 102 to 104. The scenario reports from before this fix are no longer there, so I cannot check whether a passing scenario broke.

**Round 2** received 70 failures.

- It fixed **0** of them and left all 70. The code writer found no build bug and may not change the suite.
- Their causes were offering ids reused across scenarios, a search circuit left open (D9), and the wrong comparison in DOME-10 AC10.
- After the suite was corrected, all 70 passed. No scenario that passed before the round failed after it.
- It did fix the Spotless version (stack check), a CRITICAL Tomcat finding and a gap in the build's own tests.

In the last invocation no scenario failed in the first run, so there was no further round. There is no `before-fix` test report folder to compare.

## 3. Failures

### Failing scenarios (11)

All passed in the first run and failed in the second. The stack was not reset in between, and an onboarding cannot be removed through the API (E5).

| Scenario | Criterion | What happened in run 2 | Cause |
|---|---|---|---|
| DOME-2 AC2 (main) | DOME-2/AC2 | Precondition "no onboarding" not met | Test run |
| DOME-10 AC1 (main) | DOME-10/AC1 | Same | Test run |
| DOME-10 AC10 (corner) | DOME-10/AC10 | 409 `invalidState` instead of 422 `unknownEnvironment` | Test run. The onboarding was CONNECTED, and D23 puts 409 before 422. The Bridge is right. |
| DOME-10 AC15 (corner) | DOME-10/AC15 | Precondition not met | Test run |
| DOME-11 AC10 (corner) | DOME-11/AC10 | Same | Test run |
| DOME-12 AC13 (corner) | DOME-12/AC13 | Same | Test run |
| DOME-13 AC12 (corner) | DOME-13/AC12 | Same | Test run |
| DOME-13 AC13 (corner) | DOME-13/AC13 | Same | Test run |
| DOME-14 AC11 (corner) | DOME-14/AC11 | Same | Test run |
| DOME-18 AC8 (corner) | DOME-18/AC8 | Same | Test run |
| DOME-19 AC5 (corner) | DOME-19/AC5 | Same | Test run |

- This is a suite and harness weakness. `build.yaml` says the tests may not reset the store and must set up their own state. These scenarios need a fresh store.
- Step 45 did not flag it. The test writer had noted the order problem for DOME-10/AC10 (`COVERAGE.md`, finding 4).

### Real faults found earlier and repaired

The build had these decisions as input, so they are reading gaps, not spec gaps.

- D10: the DOME reason was cut together with the Bridge's own text. Control characters became spaces.
- D22: with an open circuit, the last look-up of a lost create ran far past the time bound.
- Stubs (not the Bridge): one catch-all mapping answered any path.
- The builder's own fuzzing also found a search without a body answered with 200. It was repaired.

### Fuzz findings (10, 0 server errors)

| Operation | Status | Cause |
|---|---|---|
| POST `/onboarding/deactivation` | 412 | The fuzz list misses a decision (D23). `If-Match` was empty. |
| POST `/onboarding/withdrawal` | 412 | Same. |
| DELETE `/discoveryConfiguration` | 412 | Same. |
| POST `/onboarding/decision` | 412 | The fuzz list misses a decision (D23). `If-Match: *` was sent, and the build chose to refuse it (spec gap 10). |
| POST `/onboarding/profileDecision` | 412 | Same. |
| PUT `/onboarding/publicationConnection` | 412 | Same. |
| PATCH `/onboarding/profile` | 412 | Same. |
| PUT `/discoveryConfiguration` | 428 | The fuzz list misses a decision (D23). `If-Match` was missing. |
| POST `/onboarding` | 400 | Contract problem. The Bridge refuses null characters and lone surrogates. The OpenAPI does not say so. |
| POST `/onboarding/correction` | 400 | Same. |

The engine fuzzed with `fm1` only, so it did not get past authorisation on operations of other roles. The build's own fuzzing used three tokens and reports no 5xx.

### Runtime errors

None. 46098 log lines were read for api, ui and fuzz. There were 0 errors and no warning seen 100 times or more. No log was partly read or unread.

## 4. Traceability

| Live criteria (222) | Count | Share |
|---|---|---|
| With a passing scenario in both runs | 209 | 94.1 % |
| With a passing scenario in the first run | 220 | 99.1 % |
| With a scenario | 222 | 100 % |
| With code, per the build's `TRACEABILITY.md` | 222 | 100 % |
| With nothing | 0 | 0 % |

- `TRACEABILITY.md` also names an own test for every criterion. The builder wrote those tests.
- DOME-3/AC5 and DOME-6/AC21 depend on a restart command that E8 does not name. They passed in this run.
- Step 70a lists tags for DOME-7 to DOME-9 and DOME-20 to DOME-23 as not live. These stories are out of scope.

## 5. Quality of the build

### Quality targets

| Target | Measured | Verdict |
|---|---|---|
| Q1: searchDome p95 below 500 ms at 20/s | 19 ms, 23.0/s, 0 errors | Met |
| Q1: other operations p95 below 300 ms | Highest 19 ms. 15 operations had under 20 samples and are not judged. | Met where judged |
| Q1: errors below 1 % | 204 of 3189 requests (6.4 %) | **Not met as measured.** The load script causes it (below). |
| Q1: 503 within 10.5 s when DOME is silent | DOME-6 AC4 passed. Build tool: 10.03 s. | Met |
| Q2: limits with defined errors | All 29 limit scenarios passed, 0 failed, 0 not run | Met |
| Q2: bounded queries, 512 MB, 1 CPU | About 255 MB after smoke test (build). 70c: the deactivation query has no limit. | Partly |
| Q3: ready within 60 s | About 5 s (build) | Met |
| Q3: restore of the database | `restore-test.sh`: same rows (build) | Met, build's own |
| Q3: 99.5 %, RTO 30 min, RPO 24 h | Not measured: depends on operating the agent (NFR-13) | Not measured |
| Q4: 20 searches/s | 23.0/s | Met |
| Q4: 1000 records, 2 replicas, 10 orders/min | Not measured: not loaded at that size (NFR-13) | Not measured |
| Q5: line coverage at least 80 % | 95.8 % (engine) | Met |
| Q5: mutation score at least 60 % | 100 %, 92 of 92 in the domain (build) | Met |
| Q5: no HIGH static finding, complexity at most 15 | SpotBugs 0 high, 30 medium. Highest complexity 9 (build). | Met |

**The load error rate.** The load script writes the DOME secret and then deactivates the old onboarding. Deactivation deletes the secret. The next connection fails with 422 `unknownSecretReference`. The 409 and 404 errors follow from that. 180 of the 204 errors are `getOffering` polls for offerings that were never published.

### Reuse

The build reuses Keycloak, Spring Security, OpenBao, PostgreSQL, Liquibase, Camel, Resilience4j, `simpl-http-client`, Micrometer and WireMock.

| 70c verdict | Rules |
|---|---|
| Met | REUSE-04, REUSE-09 |
| Partly | REUSE-01 (own OpenBao and OAuth clients), REUSE-02, REUSE-03 (own work queue), REUSE-05, REUSE-06 (pattern names overstated), REUSE-07 (`REUSE.md` incomplete) |

`DEVIATIONS.md` also raises REUSE-08: Liquibase 5 has the FSL 1.1 licence.

### Design review (70c)

160 rules: 76 met, 52 partly, 17 not met, 15 not applicable. The review read code and ran nothing.

**Main findings**

1. The Bridge starts with empty outgoing credentials (SEC-X01, MUST).
2. The OpenBao token lasts 768 hours and is never renewed. Secret access would fail after about 32 days.
3. Refused reads and searches are not logged, the token audience is not checked, and failures are not limited (OWT-A07, OWT-A09).
4. DOME URLs may be `http`, the database URL sets no `sslmode`, the HTTP firewall is opened widely and TRACE is allowed (OWT-A02, OWT-A04).
5. The CDM is not delivered with the API (API-01, DATA-29).

**Not met:** OWT-A07, API-01, API-51, CODE-21, CODE-33, CODE-52, ARCH-22, ARCH-27, DATA-02, DATA-10, DATA-17, DATA-19, DATA-20, DATA-29, SEC-12, OPS-37, SEC-X01.

**Disagreements with the build's documents**

- `DEVIATIONS.md` and `REUSE.md` say `ProblemDetail` is not used. `ProblemWriter` uses it.
- The claimed bulkhead does not limit concurrency. The claimed transactional outbox is a job queue.
- `documents/architecture.md` credits the wrong class with metrics.
- `docs/api.md` says each problem has a `correlationId`. The Tomcat valve writes none.
- `QUALITY.md` calls all queries bounded. The deactivation list is bounded only by an assumed load.
- `DEVIATIONS.md` says DATA-02 is covered by a table diagram and CODE-45 is not followed. The review finds DATA-02 not met and CODE-45 partly met: the chart admits only the gateway.

### Deviations from the rules (build's own list)

- TLS: OWT-A04, API-25, SEC-08.
- Audience and rate limit: OWT-A07. Gateway: SEC-12, CODE-45.
- STD-06 (Camel on the REST side), API-X05 and MSV-07 (circuit and slow DOME).
- CODE-21, CODE-33, CODE-39, CODE-52.
- No pipeline: OPS-05 to OPS-08, OPS-23 to OPS-27, OPS-33 to OPS-37.
- REUSE-08, DATA-02, API-52, and the `simpl-http-client` module.
- Decisions built differently: E6, and D22 (an order can take up to 30 s past the bound when the circuit is open).
- Not proven: the Helm chart was never installed. The DOME attribute names and token endpoint are assumptions (O5, O6).

### Scans

| Target | CRITICAL | HIGH (engine) | HIGH (build's `SECURITY-SCAN.md`) |
|---|---|---|---|
| Dependencies | 0 | 1 | 1, accepted (handlebars, stubs only) |
| Bridge image | 0 | 0 | 0 |
| Stubs image | 0 | 1 | 1, accepted |
| OpenBao | 0 | 1 | 1, accepted (no fix) |
| PostgreSQL | 0 | 0 | 0 (32 HIGH and 1 CRITICAL fixed) |
| Keycloak | 0 | **7** | **3**, accepted |

- **Keycloak differs.** The engine reports CVE-2026-149235 on six NSS and NSPR packages. The build neither fixed nor accepted it. The build lists two SQLite findings that the engine does not report. Both list the OpenJDK finding.
- The build also fixed a CRITICAL Tomcat finding (CVE-2026-118028).
- **Semgrep:** 241 warnings, 0 new. Opengrep 0.
- **Secrets:** 4, all in `stack/.env` (made-up stack secrets, kept out of version control).
- **Sonar:** quality gate OK. 195 of the 196 bugs are in generated report files under `reports/`. The one in code is `TextRules.java:15`, a pattern that may overflow the stack on large input. The 5 vulnerabilities are 1 in the chart, 3 in one test class and 1 in `tools/traceability.py`.

## 6. Technology stack, stability and acceptance

### Stack

37 of 38 checks match. The mismatch is **required `simpl-http-client`: missing**. The build uses `simpl-http-client-okhttp` 2.14.0, a module of the same library. No decision allows it. `DEVIATIONS.md` says a person must approve it.

`acceptance.md` treats the check as observed, so it does not block. The text of `stack.md` says the run is not accepted until it matches or is approved. The two should be made to agree.

### Stability

11 unstable scenarios, all counted as failed. For each, the likely cause is the **test**, not the build: it needs a store with no onboarding, and the second run had one.

- DOME-2 AC2
- DOME-10 AC1, AC10, AC15
- DOME-11 AC10
- DOME-12 AC13
- DOME-13 AC12, AC13
- DOME-14 AC11
- DOME-18 AC8
- DOME-19 AC5

### Acceptance

**Verdict: GOOD ENOUGH.**

| Check | Blocking | Result | Detail |
|---|---|---|---|
| regressions | yes | met | 0 of 0 regression scenarios passed |
| server_errors | yes | met | 0 server errors, 10 other fuzz findings |
| criteria | yes | met | 209 of 222 live criteria with a scenario pass all their scenarios (94.1 %, minimum 90 %); 0 have no scenario |
| stack | observed | NOT MET | 37 of 38 checks match |
| coverage | observed | met | 95.8 % (target 80 %) |
| interfaces | observed | met | 0 errors in stub lint and outbound addresses |
| size | observed | not measured | 4154 own lines, 18.7 per criterion, no target |
| runtime_errors | observed | met | 0 errors, 0 repeated warnings |
| unstable | observed | NOT MET | 11 unstable scenarios |
| security | observed | met | 0 new since the start of the cycle |

The Definition of Done table in `acceptance.md` is a separate matter. It shows "every acceptance criterion is met" and "technology stack" as NOT MET, and several items still to confirm by a person.

### Known issues: build bugs

No failing scenario shows these. They come from 70c, the build's deviations and the scans. I did not reproduce them.

| Issue | Severity |
|---|---|
| Chart network policy admits only the gateway, while the Bridge is called without it | major |
| OpenBao token never renewed | major |
| Starts without outgoing credentials (SEC-X01) | major |
| Refused reads and searches not logged (OWT-A09) | minor |
| Loose HTTP firewall, TRACE allowed, `http` accepted for DOME (OWT-A02, OWT-A04) | minor |
| An unexpected error in deactivation or look-up retries without end (OWT-A10) | minor |
| Search text and raw DOME error bodies in warnings (CODE-32) | minor |
| No time limit on the key fetch (MSV-06) | minor |
| Unbounded deactivation query (NFR-05) | minor |
| An order can exceed the D22 bound by up to 30 s | minor |
| Possible stack overflow in `TextRules.java:15` | minor, unconfirmed |
| Untrue claims in `REUSE.md`, `docs/api.md` and the architecture document | minor |

### Known issues: other

- **Test bugs:** the 11 scenarios that need a fresh store. The order of secret write and deactivation in the load script.
- **Spec gaps:** section 7.
- **Environment and engine:**
  - The second run started on a used stack.
  - The fuzz list lacks the `If-Match` answers.
  - `@store_down` passes are not merged into the totals.
  - Sonar scans generated reports.
  - The export step is recorded as failed because the export folder already exists.

### Regressions

- There is no register: 0 passed, 0 failed, 0 not run, of 0. The "met" result is therefore empty.
- No REG id failed. No REG id lacks a scenario.

**Candidate regressions.** The final run shows no build bug. These repaired faults are worth registering. The reports do not record which scenarios failed for them.

| Candidate | Failing scenario | Right behaviour |
|---|---|---|
| D10 reason | not recorded | Only DOME's reason is cut, at exactly 500 characters. Control characters are removed. |
| D22 look-up | not recorded | With an open circuit, the work ends as `FAILED` within the time bound. |
| Search without a body | none (found by the builder's fuzzing, now in `SearchTest`) | A search with no body is refused, not answered with 200. |

## 7. New spec gaps

These go back into step 30 as `R-nnn` findings. Some may overlap earlier questions, which I did not check.

1. While DEACTIVATING, does PUT on a PUBLISHED record answer `notOnboarded` or `invalidState` (D21, D23, DOME-16/AC7)?
2. May strings hold null characters or lone surrogates? Should the OpenAPI say so?
3. Should the contract declare the 400 for a bad identifier on `getOffering` and `withdrawOffering` (D28)? Are `.` and `..` valid ids?
4. Which problem type does 405 use?
5. Which token does the Bridge show to the Schema Manager?
6. What is the answer when a secret is readable but lacks the needed keys?
7. Which token endpoint statuses count as a refusal?
8. What does `attempts` count, and from when does a retry delay count?
9. Should the D22 bound include call time-outs and an open circuit?
10. How are `If-Match: *` and weak tags answered?
11. Where does the unchanged profile patch sit in the order of checks (D29, D23)?
12. What is the exact audit `target`? Do withdrawals inside a deactivation get their own entries (D25)?
13. What must `failureReason` say for credential failures (D10, D26)?
14. What is the stack command for other quick-search values (E8)?
15. Must the two test environments have different base URLs, and should `production` be declared (E4, DOME-4/AC1)?
16. How is a deployment with no DOME environment set up (DOME-1/AC4)?
17. Are the literal onboarding versions in the stories relative (DOME-10, 11, 13, 18 against D24)?
18. What happens when an onboarding's environment is no longer declared?
19. May `website` use any scheme? Is `lifecycleStatus` sent on create? Is a prepared correction stored?
20. Do services inside the agent call the Bridge directly or through the gateway (CODE-45, E6)?
21. Must the start fail when an outgoing credential is missing (SEC-X01 against PRIN-06)?
22. How does the Bridge log in to the secret store and renew that login?
23. Is the Liquibase 5 licence acceptable (REUSE-08)?
24. Is `simpl-http-client-okhttp` approved as the stack's `simpl-http-client`?

## 8. Compared with earlier runs

There is no earlier factory run. `RUN.json` names a comparison (S4): run the same sealed suite against the SC-3 sprint 6 build for DOME-1 to DOME-5. I found no result of it in the reports.

For DOME-1 to DOME-5, this build has 30 passed, 1 failed, 2 not run, of 33. The one failure is DOME-2 AC2, caused by the used stack. Run the comparison on a fresh stack.

## AI use

Added by the engine (pipeline/run.py), not by an agent. Classification provisional, to confirm against the AI@EC risk-level guidance.

- EU AI Act tier of the system built: minimal
- Data level fed to AI: 1 (Publicly available (PA))
- Providers: anthropic-api (external-corporate)
- Models used by the agent steps: opus, sonnet
- Confirmed by: Barry Nauta, 9 Dec 2026
- Last human eye: this report and the build are AI output until a person has checked them (CNECT condition 6).

© European Union 2026. Some content was created using Claude Code (Anthropic, models opus, sonnet).

## Effort

Added by the engine (pipeline/effort.py), not by an agent. People log their own hours (`./factory effort`); the machine's time and cost come from RUN.json.

- People, specifications (shared by every run of the component): 0 h in 0 entries
- People, this run: 0 h in 0 entries
- Machine, this run: 1.3 h of step time, agent cost 57.81 USD
- Baseline without the factory: none in build.yaml (effort_baseline), so no ratio
- Note: nobody logged hours for this component; the people lines read 0 for that reason, not because nobody worked
