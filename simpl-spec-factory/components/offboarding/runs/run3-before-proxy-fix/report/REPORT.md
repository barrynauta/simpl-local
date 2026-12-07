# Off-boarding run 3: final report (Simpl-Open, component offboarding)

## 1. In short

The build is the Offboarding backend (Java 21, Spring Boot 4.1.3, PostgreSQL, Kafka outbox) and a Vue UI. It also has a stateful stub stack, Keycloak realms, a test CA and two backend instances. The build's own checks passed: `smoke.sh`, `e2e/probe.py` and the store-down probe. Backend line coverage is 85.7 percent and the PIT mutation score is 91.5 percent.

The independent suite scored **196 passed, 88 failed, 0 not run, of 284 scenarios**. Run 2 scored 264 passed, 13 failed, 3 not run, of 280.

One fault explains almost all of it. In the suite, the `ACTIVE_CONTRACTS` check ends `NOT_POSSIBLE` for ordinary participants, because the backend never reaches the participant agent. The attempt then ends STOPPED where the scenario expects COMPLETED, INTERRUPTED or a later step. About 75 of the 88 failures show this signature.

The load test could not measure anything: its setup probe failed, so Q101 and Q102 are unmeasured. The two load requests that did run (`all_requests_including_setup`, 5 requests, 0 failures) are not a measurement. This is the second consecutive run without a load result.

What it means: the 196 passing scenarios (OFFB-2, the OFFB-3 refusals, D120, D122, the forced-request flow, all UI scenarios) look sound. The core story, OFFB-1 "off-boarding completes", is not shown to work in the suite. The fault must be traced in the backend logs before any spec change is made. I could not establish the cause from the reports (see section 3).

## 2. Results

Scenarios: **196 passed, 88 failed, 0 not run, of 284** (API 231, UI 51, store-down 2). The 47 `@ui` scenarios that the step 45 review called Gherkin only are replaced by 51 browser scenarios from step 60, all passing. No scenario was skipped.

Per feature (passed / failed / not run):

| Feature | Passed | Failed | Not run |
|---|---|---|---|
| OFFB-1 completes | 2 | 5 | 0 |
| OFFB-2 role IATTR_M | 15 | 0 | 0 |
| OFFB-3 refusals (incl. 1 store-down) | 36 | 4 | 0 |
| OFFB-4 one attempt at a time | 2 | 7 | 0 |
| OFFB-5 contract check | 4 | 8 | 0 |
| OFFB-6 resource descriptions | 3 | 2 | 0 |
| OFFB-7 checks not possible | 10 | 12 | 0 |
| OFFB-8 stopped attempts | 3 | 5 | 0 |
| OFFB-9 interrupted and repeat | 2 | 13 | 0 |
| OFFB-10 Tier 1 accounts | 0 | 7 | 0 |
| OFFB-11 records (incl. 1 store-down) | 12 | 9 | 0 |
| OFFB-12 e-mail | 1 | 10 | 0 |
| OFFB-25 forced request | 35 | 4 | 0 |
| OFFB-26 confirmation | 16 | 1 | 0 |
| NFR-04, 07, 08 | 4 | 1 | 0 |
| UI OFFB-18, 19, 20, 27, WCAG (D129) | 51 | 0 | 0 |

Per tag kind. Scenarios carry several tags, so rows overlap and do not add up to 284.

| Tag kind | Passed | Failed | Not run |
|---|---|---|---|
| criterion (`AC_`) | 186 | 84 | 0 |
| decision D | 42 | 37 | 0 |
| decision E | 7 | 10 | 0 |
| quality Q | 10 | 7 | 0 |
| rule ids | 26 | 12 | 0 |
| assumption A | 4 | 7 | 0 |
| negative | 120 | 25 | 0 |
| slow | 8 | 13 | 0 |
| fault | 5 | 9 | 0 |
| ui | 51 | 0 | 0 |

Criteria (210 live; 148 retired by decision):
- 128 criteria have at least one passing scenario.
- 121 criteria have all their scenarios passing (58 percent). 7 more have a mix of passing and failing scenarios.
- 80 criteria have scenarios and none pass.
- 208 criteria have a scenario. The two with none are listed in section 4.

Decisions (55 listed): 34 have a scenario, 12 have all scenarios passing, 22 have at least one passing. 21 have no scenario (section 4 names them).

Rules tested: BLG-err-problem 42/42, API-37 6/6, API-38 4/4, OWA-API3 6/6, OWA-API10 4/4, OWASP-01 5/5, OWASP-11 1/1, MACH-08, NFR-04 and NFR-07 pass. MSV-07 0 of 4, NFR-08 0 of 1, OWASP-04 0 of 2, OWASP-10 0 of 1 and OWASP-02 4 of 5 fail.

## 3. Failures

### 3.1 Main cause: the agent is never reached (about 75 scenarios)

Evidence:
- The attempt ends STOPPED with `ACTIVE_CONTRACTS: NOT_POSSIBLE`.
- The agent stub journal holds 0 requests ("agent A1 was called 0 times, expected 1, 3, 5 or 6").
- `finishedAt` minus `requestedAt` is about 3.0 seconds. That equals the two retry waits of 1 and 2 seconds in OFFB-7/AC9. So the backend tried the agent three times, and each try failed before an HTTP request reached WireMock. A failure like that happens at DNS, the address policy, the TLS handshake or the credentialId binding (D119).

Affected:
- OFFB-1: AC1, AC2, AC3, AC5, AC7.
- OFFB-4: AC1 to AC7.
- OFFB-5: AC1 to AC5, AC9, AC12, AC13.
- OFFB-6: AC3, AC4.
- OFFB-7: AC5, AC6, AC8, AC9, AC10 and D126 (the three "4xx is not a breaker failure" rows).
- OFFB-8: AC1, AC3, AC4, AC7, AC8.
- OFFB-9: AC1 to AC13.
- OFFB-10: all of AC1 to AC11.
- OFFB-11: AC1 to AC3, AC12, AC13, AC14, AC16.
- OFFB-12: AC1 to AC7, AC9, AC10, AC12.
- OFFB-25/AC3.
- OFFB-26/AC4.
- Q103 (the 21-agent case).
- NFR-08 metrics, which failed in its setup step ("the attempt has result COMPLETED"), so the metrics are neither shown nor refuted.
- The store-down scenario OFFB-3/AC7, which failed at the repeat step with the same STOPPED signature, so the 503 behaviour itself was not shown to fail.

Classification: **build bug or build-versus-stack mismatch, cause not confirmed.** What I can say:
- Build smoke passed with `agent-default.example`. The suite uses the pool `agent-01` to `agent-60`. The load setup, which uses `agent-default.example`, also failed. So it is not simply a problem of pool hosts.
- Candidates, none verified:
  - **(a) The credentialId binding (D119).** The build log (spec gap 1) says "any active agent credentialId of P" is accepted. The stub fixture `/test-fixtures/agent-credential-id/{host}` may differ from what the build computes.
  - **(b) The address policy or the subnet.** The build moved the subnet to 198.18.3.0/24 (DEVIATIONS 1). E118 allows this, but the policy may still refuse it.
  - **(c) The stack state at step 70.** The stack was rebuilt at 13:20 after the build's smoke run.
- This is likely a reading gap, not a spec gap. D119, E112 and E118 are published inputs. Next step: read the backend log lines for one failing attempt and the `agents` TLS log.

### 3.2 Failures with a separate cause

| Scenario | Cause | Class |
|---|---|---|
| After a completed attempt the application role `offboarding` holds UPDATE and DELETE on 7 tables: `attempt_end`, `attempt_start`, `email_outbox`, `forced_request`, `job_lock`, `participant_lock`, `flyway_schema_history` (OFFB-11/AC15, E104, E115, D123) | E104 says the application role may insert attempt entries but not update or delete them. `attempt_start` and `attempt_end` hold the attempt entries, so the grants on them are a **build bug**. The step asserts "no UPDATE or DELETE on any table". The service must update `job_lock`, `participant_lock`, `email_outbox` and `forced_request`. That makes the step an **over-assertion (test bug)**. It was written in step 45b and not run against the stack. | Build bug plus test bug |
| OFFB-3/AC9 "mark cannot be set" and OFFB-11/AC18 "store lost after changes" expect 503 and got 201 | The fault never fires, because the attempt stops at the contract check before the mark or the store write. | Cascade of 3.1, unconfirmed |
| OFFB-4/AC6 "lock left by a crashed instance" expects 409 and got 201 | The first attempt ended STOPPED and released the lock. | Cascade of 3.1 |
| OFFB-25/AC1 "A request is recorded as PENDING" ends in `KeyError: 'participant'` | The step "the Location header points to the forced request" reads an Offboarding body from a forced-request answer. SR-02 touched this scenario in 45b, and the new step has no matching body shape. | **Test bug** |
| OFFB-25/AC13 "unreachable Identity Provider gives 503 and records nothing" | The check step lists forced requests while the IdP is down. That list answers 503 ("The Identity Provider is unavailable"), so the proof of "records nothing" cannot work. | **Test bug** (step 45 had warned of proofs that cannot work, SR-03) |
| OFFB-25/AC23 "local time of day kept across the end of summer time": expiresAt is `13:00:03.104Z`, expected `13:00:00Z` | The expiry keeps the time of day of the creation. The suite sets the test clock to 13:00:00, and the service adds real seconds elapsed since the clock was set. | Ambiguous: see spec gap 4 |
| OFFB-12/AC2 "SENT once the notice is handed to the topic" | The attempt was STOPPED, so the notification shows NOT_APPLICABLE. | Cascade of 3.1 |
| OFFB-11/AC16 "running attempt is not returned" | The step found no credential reasons for the running attempt, because the attempt never reached revocation. | Cascade of 3.1 |
| OFFB-26 "a check that now finds something active" got FORCED, expected STOPPED | Same: the agent answer never arrives, so the check is not "active". | Cascade of 3.1 |

Step 45 findings the test writer did not fully close:
- SR-13: the 404 on the void start entry (`03:87`) and "exactly one record" (`04:20`) were not done. No attempt id is exposed and there is no attempt list (S7).
- SR-20: the UI Gherkin does not quote `texts.json` keys.
- Question 1 of step 45 (invalidState or resourceInUse when P is already OFFBOARDING, OFFB-4/AC10 against OFFB-25/AC5 and OFFB-26/AC8) was **kept open, not settled**. The test writer set up a running attempt on an ACTIVE participant, so the scenarios avoid the conflict (spec gap 1).

### 3.3 Fuzz findings (Schemathesis, 7 operations, 6 findings, 1 server error)

| Operation | Finding | Cause |
|---|---|---|
| POST `/offboardings`, POST `/forcedOffboardingRequests`, POST `.../confirmation`, POST `.../cancellation`, GET `/offboardings/{offboardingId}` | ST204: an undeclared method (`QUERY`) gets 400 `invalidInput`, expected 405 | **Build bug.** The service maps an unknown HTTP method to 400. The run profile already says "never map unreadable requests to 400 wholesale" (D120). This looks like a reading gap, but the D120 text was not read. The standard methods give 405 and pass (OFFB-3/AC12). |
| GET `/forcedOffboardingRequests` | ST101: 500 `internalError` for the query string `?=%F3%86%AD%BE...&f...` (malformed UTF-8 and an empty parameter name) | **Build bug.** A request the client can get wrong must not end in 500. The fuzz list (`fuzz-known.yaml`) holds no decision for it. |

No finding is a contract problem in the OpenAPI. Stateful fuzzing ran 4056 scenarios with no failure. Step 45 flagged none of these.

## 4. Traceability

- **Live criteria with a passing scenario: 128 of 210 (61 percent).**
- **With all scenarios passing: 121 of 210 (58 percent).**
- **With a scenario at all: 208 of 210 (99 percent).**
- **With code, per `build/work/TRACEABILITY.md`: 210 of 210 at story level.** The build names code for each of the built stories (OFFB-1 to OFFB-12, 18 to 20, 25 to 27). It does not map criterion by criterion. Own tests are named per story. Some are marked "none": OFFB-4 across two instances, D123 (grants and purge), D125 (restore and shutdown), OB-R06 refusal of new credentials, OB-R10 (Catalogue, a neighbour).
- **Criteria with nothing:**
  - `OFFB-6/AC5` (identity attributes mapped to roles) has no scenario. SR-14 moved it to "the stub's job".
  - `OFFB-12/AC8` (the AsyncAPI payload) has no scenario in the verification. The test writer says it added schema validation of every notice, but no scenario carries the tag.
- **Decisions with no scenario (21 of 55):** D101, D102, D104, D107, D109, D110, D111, D114, D115, D117, D118, D128, E102, E103, E106, E109, E110, E118, Q101, Q102, Q106. Several are scope or stub decisions. Q101, Q102 and Q106 are quality targets that the suite does not cover.

## 5. Quality of the build

| Id | Target | Measured | Verdict |
|---|---|---|---|
| Q101 | p95 3 s for `offboardParticipant` and confirm; 300 ms for reads; 500 ms for create and cancel | `load.json`: no operation measured. The setup probe failed | **Not measured** |
| Q102 | 5 requests per second for 10 minutes | Not measured. The load ran 600 s but measured nothing | **Not measured** |
| Q103 | Body 16 KiB, reason 20 to 2000, one pending forced request, pool 10, at most 20 agents, 1 CPU and 1 GiB | The 413 and 400 checks pass. The 21-agent scenario fails (cascade). Compose limits are in `docker-compose.yml`, but the design review finds limits only on `backend` and `backend-short` | **Partly** |
| Q104 | 99.5 percent availability, RTO 4 h, RPO 24 h, daily dump | Documented in `docs/operations.md`. No backup script and no restore run (design review, NFR-06) | **Not met** |
| Q105 | Stateless, two instances | Two backends run on one store. The two-instance race scenario fails (cascade). The design review finds `expire`, `relay` and `retention` jobs without a lock, so two instances can publish the same mail twice | **Partly** |
| Q106 | Line coverage 80 percent, mutation 60 percent on domain logic, static analysis without HIGH, complexity at most 10, methods at most 50 lines | Backend 85.7 percent (38 tests); UI 91.9 percent (106 vitest tests); PIT on `domain` 130 of 142 killed, 91.5 percent. Static analysis and complexity were not measured (DEVIATIONS 8) | **Met for coverage and mutation; not measured for the rest** |
| Q107 | Graceful shutdown 20 s, recovery job, outbox at least once | `server.shutdown: graceful`, `stop_grace_period` 25 s. D125 scenarios: 2 of 6 pass; the failures follow section 3.1 | **Not shown** |
| Q108 | JSON logs with trace id, record under `offboarding`, metrics per operation, refused counter | The metrics scenario failed in setup (cascade). The design review finds `traceId` is a random UUID per request, never propagated | **Not shown; partly met** |
| NFR-13 | Measured values, or reasons why not | `QUALITY.md` lists Q101 and Q102 as "not measured, no load test run". The design review calls the reasons thin. The pipeline's load run was available, and it failed | **Not met** |

**Reuse.** `REUSE.md` has one line per catalogue capability (15 lines). It uses Keycloak, PostgreSQL and Kafka. Five capabilities are marked "not available": `simpl-http-client`, `participant-common`, `participant-fe-components`, OpenBao and EJBCA. Apache HttpClient 5 stands in for the first. The 70c verdicts on REUSE are REUSE-01, 04 and 09 met. REUSE-02, 03, 05, 06 and 07 are partly met. Reasons:
- Own code exists where a framework feature exists: an `Accept` parser, route regexes for 405, a problem writer with Spring `ProblemDetail` switched off, `base58`, and home-made lock tables.
- `spring-boot-starter-kafka` is declared but unused; `MailPublisher` builds a raw `KafkaProducer`.
- `REUSE.md` overstates "retries, circuit breakers (Resilience4j)", which cover only the agent and Catalogue reads.
- 70c cannot verify the "not available" claims for the three catalogue libraries.

**Main 70c findings (153 rules: 62 met, 49 partly, 14 not met, 28 not applicable; MUST 52: 26 met, 19 partly, 5 not met, 2 not applicable):**
1. No CDM, LDM or PDM. DATA-01, 02, 03, 29 and API-01 are not met. DATA-04 to 16 could not be judged.
2. `docs/operations.md` says one instance runs each job. Only `recovery` takes a lock (`Jobs.java:65`). `queuedMail` has no `FOR UPDATE SKIP LOCKED`. Under two instances this can send a mail twice. It weakens MSV-04, ARCH-07 and NFR-12.
3. No linter, formatter, ArchUnit or pipeline (CODE-55, OPS-37 not met). Collaborators have no interfaces (CODE-11 not met).
4. Breaker and retry cover the agent and Catalogue calls only. The calls to the IdP, Onboarding and Users and Roles have a timeout but no retry (MSV-06, CODE-46, ARCH-33 and 34).
5. Default passwords in `application.yaml` (MACH-07, OWT-A04). The app container holds the schema-owner password for Flyway (ARCH-30). Only two containers have limits.

70c disagreed with the build on:
- the job-lock claim in `operations.md`;
- ARCH-23, listed "not applicable" but met;
- NFR-04 and NFR-05 "covered by Q103" (only two containers have limits);
- "only ids and counts are logged" (`RecordLog` logs the reason and the subject);
- the REUSE pattern line.

70c agrees that SEC-12, SEC-13, CODE-45, ARCH-22, OPS-17 and OPS-29 are not applicable. It did not read the tests or the reports.

**Own tests and mutation.** 38 backend tests plus 106 UI tests; coverage and mutation as above. Not done: UI Playwright against the stack, static analysis, complexity.

**Deviations (`DEVIATIONS.md`, 11 items).** Most name no rule id. The ones that do or can be tied to a rule:
- Subnet 198.18.3.0/24 instead of 198.18.0.0/24 (E118 allows it).
- E114 over OFFB-2/AC5 (decision wins).
- `simpl-http-client` not available (REUSE-05, REUSE-07).
- Correlation header also sent to agents (D127 against AD-18).
- Tomcat's own 400 `text/html` for `%ZZ` URLs (BLG-err-problem, OWT-A02).
- Static analysis and complexity not measured (NFR-13, Q106).
- Kafka 4.0.2 instead of 4.0.0 (D128).

70c lists deviations the build did not disclose: missing CDM, LDM and PDM (DATA-xx), `cancelledBy` spelling (API-15), Flyway owner credentials in the runtime container (ARCH-30), the test clock on by default in compose (OWT-A02), no linter or pipeline (CODE-55, OPS-37), and token calls without `Accept` (API-35).

**Scans (HIGH and CRITICAL, orchestrator Trivy against `SECURITY-SCAN.md`).**

| Target | Orchestrator CRITICAL / HIGH | Build's `SECURITY-SCAN.md` after fixes |
|---|---|---|
| deps (`trivy fs`) | 0 / 0 | 0 (fixed: lz4-java, snappy-java overrides) |
| backend, ui, stubs, certgen images | 0 / 0 each | 0 each (fixed: `apk upgrade`, `apt-get upgrade`, gosu removed) |
| Kafka 4.0.2 | 6 / 71 | 77 total, accepted, third party |
| Keycloak 26.2 | 9 / 98 | 107 total, accepted, needs 26.4 or later |
| nginx 1.28-alpine | 8 / 91 | 99 total, accepted, test infrastructure |
| postgres 16-alpine | 1 / 39 | 40 total, accepted, newest digest |

The two scans agree. All open findings sit in four third-party images, each with a stated reason (D128). The component's own artefacts are clean.

## 6. New spec gaps

Questions for step 30 as findings `R-nnn`.

1. **R-001.** When an attempt holds the lock and P is already OFFBOARDING, which answer wins on `createForcedOffboardingRequest` and `confirmForcedOffboardingRequest`: `invalidState` or `resourceInUse`? OFFB-4/AC10 says the participant is read first. OFFB-25/AC5 and OFFB-26/AC8 say `resourceInUse`. Step 45 raised it and the test writer left it open.
2. **R-002.** Which credentialId must the client certificate match when P has more than one agent credential (D119)? The build accepts any active one (build log gap 1). Which credential statuses count as "active"?
3. **R-003.** Which API calls may be retried? Retry rules cover checks only (OFFB-7). May the service retry a 503 or timeout on credential revocation and suspension, the Tier 1 account update, and the Onboarding read? Exact call counts in OFFB-9/AC1 and OFFB-10/AC3 depend on the answer (step 45, question 2).
4. **R-004.** Does the forced-request expiry (OFFB-25/AC23, E117) keep the hour, minute and second of the request time, or the minute only? The test sets the clock to 13:00:00 and the service answers 13:00:03.104. Does the test clock freeze or run on from the set value?
5. **R-005.** What does a failed credential read before revocation do (build log gap 2)? The build treats the credential as not revoked. Is the attempt INTERRUPTED, or does it continue?
6. **R-006.** What is the exact form of the `Location` header (build log gap 3)? The build returns the path only, `/v1/participants/{pid}/offboardings/{id}`. A forced request returns a forced-request body, not an Offboarding (OFFB-25/AC1).
7. **R-007.** Which answer does an undeclared HTTP method get when the path or body is also invalid: 405 or 400? Which answer does a malformed query string get? The fuzz run shows 400 for `QUERY` and 500 for bad UTF-8 in a query. D120 orders body checks only.
8. **R-008.** How is "no attempt recorded" proven for a participant that already has an attempt or a pending request? There is no list of attempts (S7). Steps 45 SR-03 and SR-13 hit this twice.
9. **R-009.** Which metric names, labels and log field names does Q108 and E106 require beyond D113? Which fields hold the trace id? NFR-08 cannot be verified without them (step 45, question 5).
10. **R-010.** Which database privileges must the application role `offboarding` hold on the lock, outbox and forced-request tables? E104 forbids UPDATE and DELETE on attempt entries only. The suite must not assert "no UPDATE on any table" (section 3.2).
11. **R-011.** Do the expiry, relay and retention jobs need a lock when two instances run (Q105, D125)? Does the notice payload need an event id (70c finding 2, MSV-04)?
12. **R-012.** Do the IdP, Onboarding and Users and Roles calls get a breaker and retry policy, or "none, because ..." (70c, MSV-06, CODE-46)?
13. **R-013.** Does the test clock (E117) also drive token validation (step 45, question 4)? Which notice values must the e-mail show: those of OFFB-12/AC10 or E107?
14. **R-014.** Who owns the load setup? The load test needs the `10ad0000-` mappings and `agent-default.example` to work in the stack at step 70 time. Two runs have ended without a load measurement.

## 7. Compared with earlier runs

Run 2: 264 passed, 13 failed, 3 not run, of 280; 187 of 210 live criteria with all scenarios passing; 204 of 210 with a scenario; 21 of 40 decisions with all scenarios passing. Run 3: 196 passed, 88 failed, 0 not run, of 284; 121 of 210; 208 of 210; 12 of 55 decisions.

Run 3 is lower on every pass measure. The extra decisions D120 to D129 and E114 to E118 are in the run 3 total of 55, so the decision shares are not directly comparable.

Run 2 failures that are gone (I read the first seven failures of run 2 only):
- An expired token gives 401 (D122): OFFB-2 now 15 of 15 passing.
- No body gives 400 and a wrong media type gives 415 (OFFB-3/AC12 and AC13, D120): 16 of 16 D120 scenarios pass.
- A refused call leaves no attempt (OFFB-11/AC4): 6 of 6 passing.

Still failing from run 2: OFFB-9/AC2, AC6 and AC8. They now fail through section 3.1, so the run 2 cause is not tested again.

Run 2 had the same kind of missing load result as run 3, and the run 2 lesson ("run `run.sh load` once before handing over") did not prevent it. Run 3 did not run the suite against the stack after 45b (the test writer says so). The build's own smoke run does not reach agents from the pool.
