# Off-boarding run 7: final report (Simpl-Open offboarding, engine 85a8047)

## 1. In short

- **What was built.** The Off-boarding service `offboarding-be`, its Angular micro-frontend `offboarding-fe` and a test stack. Stories OFFB-1 to OFFB-12, OFFB-18 to OFFB-20 and OFFB-25 to OFFB-27 are in scope. It was generated from scratch on the same input set as run 6, mainly to bring the build's own tests up to target.
- **How it scored.** Scenarios: 344 passed, 8 failed, 1 not run, of 353. Live criteria: 198 passed, 10 failed, 2 not run, of 210. Fuzzing: no findings. Own line coverage: 99.5 % against 80 %. The stack check matches.
- **Acceptance is blocked.** REG-004 failed. A list read with a broken `Content-Type` answers 200. The register asks for 400. The old 500 did not come back.
- **What the 8 failures are.** Four are build bugs (one of them in the stack configuration). Two are test bugs. One is a gap in a stub decision. One is an unstable UI scenario whose cause is not proven.
- **What it means.** Most behaviour works on the first generation, without the repair passes run 6 needed. Own tests are no longer the problem. The open work is REG-004, three other build bugs, and documents and resource limits that the design review finds missing (five MUST rules not met).

## 2. Results

Sources: `verification.md`, and `api.json`, `ui.json`, `store-down.json` and the `rerun` files. An unstable scenario counts as failed.

| Suite | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| API | 273 | 6 | 1 | 280 |
| UI (browser) | 68 | 2 | 0 | 70 |
| Store down | 3 | 0 | 0 | 3 |
| **All** | **344** | **8** | **1** | **353** |

The scenario not run is the `@wip` half of D154 (a role held on another client). No test user exists for it (SR-11).

### Per feature

| Feature | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| Behaviour that holds for every operation | 26 | 0 | 0 | 26 |
| OFFB-1 off-board when all checks pass | 7 | 0 | 0 | 7 |
| OFFB-2 only IATTR_M | 16 | 0 | 1 | 17 |
| OFFB-3 refusals | 38 | 0 | 0 | 38 |
| OFFB-4 one attempt at a time | 11 | 0 | 0 | 11 |
| OFFB-5 contract check per agent | 17 | 0 | 0 | 17 |
| OFFB-6 resource description check | 6 | 0 | 0 | 6 |
| OFFB-7 check that cannot be performed | 24 | 0 | 0 | 24 |
| OFFB-8 stopped off-boarding | 7 | 0 | 0 | 7 |
| OFFB-9 interrupted off-boarding | 18 | 1 | 0 | 19 |
| OFFB-10 Tier 1 accounts | 9 | 0 | 0 | 9 |
| OFFB-11 attempt records | 23 | 2 | 0 | 25 |
| OFFB-12 e-mail | 8 | 2 | 0 | 10 |
| OFFB-18 UI start | 16 | 1 | 0 | 17 |
| OFFB-19 UI result | 27 | 0 | 0 | 27 |
| OFFB-20 UI participant list | 9 | 1 | 0 | 10 |
| OFFB-25 forced request | 41 | 0 | 0 | 41 |
| OFFB-26 second operator confirms | 19 | 0 | 0 | 19 |
| OFFB-27 UI forced request | 12 | 0 | 0 | 12 |
| Accessibility | 3 | 0 | 0 | 3 |
| Regressions | 7 | 1 | 0 | 8 |

### Per tag kind

A scenario can carry several tags.

| Tag kind | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| Criterion | 308 | 7 | 0 | 315 |
| Decision | 223 | 7 | 1 | 231 |
| Rule | 72 | 1 | 0 | 73 |
| `@regression` | 7 | 1 | 0 | 8 |
| `@negative` | 182 | 2 | 1 | 185 |
| `@ui` | 68 | 2 | 0 | 70 |
| `@slow` | 33 | 1 | 0 | 34 |
| `@docker` | 15 | 1 | 0 | 16 |
| `@a11y` | 4 | 1 | 0 | 5 |

### Criteria, decisions, rules

- **Live criteria:** 198 passed, 10 failed, 2 not run (no scenario), of 210. Another 148 criteria are retired by decisions.
- **Failing criteria:** OFFB-9/AC6, OFFB-9/AC11, OFFB-11/AC4, OFFB-11/AC18, OFFB-12/AC1, AC2, AC9, AC10, OFFB-18/AC11, OFFB-20/AC10.
- **Decisions:** 59 passed, 11 failed, 24 not run, of 94. "Not run" is 23 decisions with no scenario, plus D154 with its `@wip` half. The failed ones are D102, D120, D129, D140, D161, E105, E115, E116, E117, E121 and Q104. A failed decision means at least one scenario tagged with it failed, not that the decision itself is broken.
- **Rules:** 14 have scenarios. 13 pass in full. NFR-10 has one failure (the unstable focus scenario).

## 3. Failures

### Failing scenarios

| # | Scenario | Seen | Class | Cause |
|---|---|---|---|---|
| F1 | "a list read with Content-Type multipart/form-data and no boundary answers 400 in the problem form" (REG-004, D161) | got 200 with an empty list | **Build bug**, reading gap | The build parses the query string itself and never asks the servlet container for parameters (`RequestGuardFilter`: "Never reads servlet parameters (D161)"). So nothing fails and the request is served. D161 lists "ignore the Content-Type on a GET" as an option it did not choose. The build's own test accepts 200 or 400 (`ApiIntegrationTest`, `multipartContentTypeOnGetIsNeverAServerError`), so it could not catch this. D161 is worded around what the container cannot read, which leaves some room (gap 2). Step 45 asked for a stricter check (SR-03). It was made. |
| F2 | "the store is lost after the changes: 503, and the recovery job writes the record later" (OFFB-11/AC18, OFFB-9/AC11, Q104, E115) | got 500 `internalError` | **Build bug**, reading gap | Writing the end entry throws `CannotCreateTransactionException`. `AttemptRecorder.finish` and `ApiExceptionHandler` map only `DataAccessException` and `StoreUnavailableException` to 503. The criterion states 503, and the build notes name this bug from runs 3 and 4. The later steps (recovery, one e-mail) were not reached. |
| F3 | "the date is written in the time zone of the governance authority" (OFFB-12/AC10, E121, E117) | subject names "Simpl Test Data Space", expected "Example Health Data Space" | **Build bug** (stack configuration), reading gap | E121 overrides the notice values of E107 for the stack. The build had E121 as input. It replaced the compose values with the E107 ones and recorded that as deviation 9. The date check itself was not reached. |
| F4 | "filter and page are kept in the page address" (OFFB-20/AC10, D129) | list not read again after the dialog is cancelled | **Build bug**, reading gap | `onDialogClosed` takes a separate path for Cancel that only restores focus. AC10 says closing the dialog reads the list again, and so does `SCREENS.md` line 61. The D1 actions table names the re-read only for Close, which is worth tidying (gap 3). Step 45 asked for this case (SR-20). It was added and found the bug. |
| F5 | "a refused call leaves a log line and no record: wrong role" (OFFB-11/AC4) | "the caller's id is not logged" | **Test bug** | The log line holds the user id of `notary1`, who made the call (checked against a token from the test Keycloak). The step passes an explicit token, so the helper still records `operator1` as the caller and looks for that id. |
| F6 | "one plain EmailNotification is published and the attempt shows SENT" (OFFB-12/AC1, AC2, AC9, E105, D140) | 503 "The store is unavailable" | **Test bug**, triggered by F2 | This runs right after F2, which stops the database. F2 failed before its restart step, so the cleanup restarted it. The cleanup waits only until the API answers 401, which needs no database. The next call came about 3 seconds after F2 ended, before the backend had reconnected. The 503 is correct behaviour. These three criteria are not shown broken. |
| F7 | "a credential found REVOKED just before its revocation is skipped and not counted" (OFFB-9/AC6, E116) | `revokedCredentials` 2, expected 1 | **Spec gap** (stub decision); the fault is in the stack, not the service | The service does skip a credential it reads as REVOKED (`ChangeRunner.revokeOne`). The build's stub extension overwrites the suite's REVOKED answer with the SUSPENDED state the service had just set. E116 says the stub remembers a PATCH, but not how a test forces a change made by someone else. Run 6 hit the same thing and patched its stub by hand. That fix did not reach the inputs of this run. Cause read from the code, not re-run. See gap 1. |
| F8 | "focus is defined in every state of the dialog" (OFFB-18/AC11, NFR-10), unstable | Tab only reached the reason field and Cancel | **Unstable**, see section 6 | The Off-board button stayed out of the tab order, so it was still disabled after the reason was typed. |

Step 45 flagged none of these scenarios in a way the test writer then rejected.

### Fuzz findings

None. Schemathesis ran 7 operations with 30 examples each, seed 1: 0 failed checks, 0 findings, 0 server errors. It did not report the F1 case, which no longer produces a server error.

## 4. Traceability

Over the 210 live criteria:

| Measure | Criteria | Share |
|---|---|---|
| All scenarios passing | 198 | 94.3 % |
| At least one passing scenario | 200 | 95.2 % |
| With a scenario at all | 208 | 99.0 % |
| In a story with code named in the build's traceability | 210 | 100 % |

- **No scenario:** OFFB-2/AC5 and OFFB-12/AC8. AC8 is a build gate check on the AsyncAPI file (D155). `COVERAGE.md` counts AC5 as retired by D154 (so 209 live), while `verification.md` still counts it as live.
- **Nothing at all:** none.
- **Weaker than it looks.** `TRACEABILITY.md` maps stories to code and tests, not single criteria. The 100 % does not show that each criterion has code.
- **Outside the live count.** D118 retires 12 criteria that cannot be tested from outside. The build's traceability does not show which own test covers them.

## 5. Quality of the build

### Quality targets

| Q | Target | Measured | Verdict |
|---|---|---|---|
| Q101 | p95: off-board and confirm 3 s; get and list 300 ms; create and cancel 500 ms; errors below 0.1 %; 100 ms stubs; 1,000 stored attempts | p95: off-board 220 ms, confirm 977 ms, get 7 ms, list 15 ms, create 120 ms, cancel 119 ms. 0 errors in 2,955 requests. 1,000 attempts seeded. | **Times met.** One condition only partly met: the load test's own stubs answer after 100 ms, the default stubs after about 16 ms. |
| Q102 | 5 requests per second for 10 minutes, 1 off-boarding per second | 5.01 requests per second. 585 off-board and confirm calls, about 1 per second. | **Met** (the off-boarding rate is computed here from the counts; `load.json` gives a verdict for requests only). |
| Q103 | Body, reason, agent and resource limits | Its scenarios pass | Met as far as tested. 70c finds resources not bounded (NFR-05). |
| Q104 | Availability, RTO, RPO, backup and restore | Restore scenario passed. Store loss answers 500 (F2). | **Partly, one failure.** Availability, RTO and RPO not measured, and not stated in the shipped documents (NFR-06). Restore not rehearsed by the build. |
| Q105 | Design load, stateless | Two-instance lock scenario passes; load at 5 requests per second met | Partly measured. Scaling out under load not measured. |
| Q106 | Line coverage 80 %, mutation 60 %, no HIGH static analysis finding, complexity and method length limits | Coverage 99.5 % (engine). PIT 96.6 % on `domain` and `service` (build's figure). No method over 50 lines (build's script). | **Coverage and mutation met.** Static analysis and complexity not measured. |
| Q107 | Shutdown within 20 s, recovery after a crash | Recovery and shutdown scenarios pass, REG-005 passes. The store loss case (F2) fails before recovery is checked. | **Met except the F2 path**, which is not shown. |
| Q108 | Logs and metrics | Its scenarios pass | Met as far as tested. 70c: no metrics for outgoing calls (NFR-08 partly). |

**NFR-13** (MUST): 70c rates it partly. The table exists, but Q102 says "Not measured" with no reason. Step 70 did measure it (above).

### Own tests

- Backend: 77 JUnit tests against a real PostgreSQL 16 (E125). Line coverage 99.5 % of 2,030 lines, every package at 99 % or more.
- UI: 148 Jest tests, 98.44 % line coverage (build's figure).
- Mutation: 407 mutants, 391 killed, 2 timed out, 14 survived (96.6 %).
- High coverage did not catch F1, F2 or F4.

### Reuse

`REUSE.md` has 15 catalogue lines: 4 used (identity provider, relational store, messaging, architectural patterns) and 11 not used. Of the Simpl libraries, `simpl-parent` is used, the starter partly, `simpl-api-iaa` not, and `simpl-test-lib` is declared.

70c verdicts: REUSE-01, 03, 04 and 09 met. REUSE-02, 05, 06 and 07 partly. Own code stands for the router, query parser, retry, time box, CIDR parser and base58, and `REUSE.md` does not list it (REUSE-07).

### Design review (70c)

A reading review of 153 rules.

| Level | Met | Partly | Not met | n/a | Total |
|---|---|---|---|---|---|
| MUST | 31 | 12 | 5 | 4 | 52 |
| SHOULD | 50 | 21 | 18 | 12 | 101 |

**MUST rules not met:** NFR-06, API-01, DATA-26, DATA-29, DDD-03. Four of them share one cause: there is no conceptual data model (CDM) or CDM-linked glossary. 13 of the 18 SHOULD failures are DATA rules with that same cause.

**Main findings:**

1. Required documents are missing or wrong (CDM, glossary column, availability, RTO, RPO, design load). Three documents use an outcome `NOT_PERFORMED` that 70c says the code and contract call `NOT_POSSIBLE`.
2. Resources are not bounded: unbounded call executor, token cache never evicted, two containers without limits (NFR-05, D124).
3. Token calls have no configured timeout and run outside the time limit, so a hanging token endpoint can outlast the 30 s and 60 s deadlines (MSV-06).
4. The declared stack is followed on paper more than in code: hand-written router, no Simpl library imported by a main class, no eUI component, federation remote not built.
5. The UI image has test stack host names built in, including a stub path (NFR-11, MACH-07).

**Disagreements with the build's documents:**

- `QUALITY.md` says "Rules D124 and D158 do not apply". They are decisions that do apply, and they ask for the list of rules that do not.
- `QUALITY.md` calls the Q103 limits met. 70c rates NFR-05 not met.
- `QUALITY.md` points to a procedure for Q104. The targets are missing.
- `REUSE.md` overstates what is kept from the starter and the use of `simpl-test-lib`.
- `DEVIATIONS.md` does not list the hand-written router.
- `docs/operations.md` names a metric label `job="outbox"`. The code uses `relay`, so an alert on it would never fire.

### Deviations

`DEVIATIONS.md` lists 12 and mostly names no rule ids. The right column is this report's mapping.

| Deviations | Subject | Rules or decisions touched |
|---|---|---|
| 1, 9 | Other participant subnet; notice values | E118; **9 contradicts E121** (F3) |
| 2 | No eUI components, federation remote not built | D160, UX-01 |
| 3, 4, 5 | Hand-made tracing, `simpl-api-iaa` unused, starter partly excluded | D160, NFR-08, REUSE-05, CODE-33, CODE-52 |
| 6 | Management on a second connector | D160 |
| 7 | Environment secrets and openssl test CA instead of OpenBao and EJBCA | REUSE catalogue; 70c says E110 already allows this |
| 8 | Keycloak `basic` scope added | E101 |
| 10 | Onboarding path reading | D105, E102 |
| 11 | A 503 releases the lock | OFFB-4/AC4, AC15 |
| 12 | Known HIGH findings kept in third-party images | security scan |

### Security scans (Trivy, HIGH and CRITICAL)

| Target in `scan-summary.md` | CRITICAL | HIGH | Build's `SECURITY-SCAN.md` (CRITICAL / HIGH) |
|---|---|---|---|
| backend image (`88b17542be8b`) | 0 | 0 | 0 / 0, fixed |
| UI image | 0 | 0 | 0 / 0, fixed |
| stubs image | 0 | 4 | 0 / 4, accepted (glibc, test only) |
| deps (`yarn.lock`) | 3 | 49 | 3 / 49, accepted. `@angular/router` is pinned by the mandated eUI version; the rest are build tools. |
| wiremock | 0 | 34 | 0 / 34, accepted |
| keycloak | 0 | 5 | 0 / 2, accepted. **Different image scanned.** |
| apache-kafka | 1 | 47 | 6 / 100, accepted. **Different image scanned.** |
| postgres | 2 | 102 | 1 / 25, accepted. **Different image scanned.** |
| nginx | 1 | 67 | 0 / 3, accepted. **Different image scanned.** |

- The delivered backend and UI images are clean.
- For keycloak, Kafka, PostgreSQL and nginx, the independent scan read another digest than the one `docker-compose.yml` pins (for Kafka, PostgreSQL and nginx the `latest` tag). Its numbers for these four do not describe the stack that ran, and do not confirm or refute the build's numbers. This is an engine fault to fix.
- The certs image is not in the independent scan. The build reports it fixed.

## 6. Technology stack, stability and regressions

### Technology stack

`report/stack.md`: **Stack: matches.** All backend, frontend and repository layout checks pass. No mismatch blocks acceptance.

The check shows that libraries are declared, not that they are used. 70c finds own code where the stack file expects the stack, and says no decision approves it (gap 8).

### Stability

One unstable scenario: **"OFFB-18 The off-boarding is started from the participant list: focus is defined in every state of the dialog"** (passed, then failed). Step 60 had also seen it pass in its two runs.

**Likely cause: the test, with low confidence.** The step types the reason and then presses Tab at most 10 times, without waiting for the Off-board button to become enabled. In the dialog code the button depends only on a valid reason and a busy flag that is not set at this point, so a late screen update would explain it. A timing fault in the dialog's focus or input handling is not ruled out. Suggested change: wait for the button to be enabled, then tab. If it still fails, it is the build.

The store-down scenarios have no second run.

### Regressions

**Acceptance: blocked.** a bug came back: REG-004. The run is not accepted until each is fixed, or a person retires the REG id with an approved or confirmed decision named in `Retired by` of the register.

- Regression scenarios: 7 passed, 1 failed, 0 not run, of 8.
- **REG ids that failed:** REG-004. The build answers 200 where the register asks for 400 `invalidInput`.
- **REG ids without a scenario:** none.
- REG-001, REG-002, REG-003 and REG-005 pass.
- REG-004 rests on D161, which is provisional.

### Candidate regressions

Build bugs of section 3 that are not in the register. REG-004 is already there.

| Failing scenario | What the build does | Right behaviour |
|---|---|---|
| "the store is lost after the changes: 503, and the recovery job writes the record later" | 500 `internalError` when no database connection can be opened | 503 `dependencyUnavailable`; once the store is back, the recovery job writes the record and one e-mail goes out (OFFB-11/AC18) |
| "filter and page are kept in the page address" | Cancel closes the dialog without reading the list again | The list is read again with the same filter and page (OFFB-20/AC10) |
| "the date is written in the time zone of the governance authority" | The stack is configured with the E107 notice values | The stack uses the E121 values: "Example Health Data Space", "Example Governance Authority", support@ga.example, Europe/Brussels |

OFFB-9/AC6 is not proposed, because the service behaves correctly. Its stub rule belongs in a decision (gap 1). The 70c findings on token timeouts and unbounded resources need a failing test before they can enter the register.

## 7. New spec gaps

For step 30 as findings `R-nnn`. Items marked (run 6) were raised in the run 6 report and are still open.

1. **E116 and E124.** How does a test make a credential read show a change made by someone else? Should a test's fixed answer win over the stub's remembered state?
2. **D161.** Must a GET with `multipart/form-data` and no boundary answer 400 even when the service can read the query string itself? State the rule by what the client sends, not by what the servlet container does. D161 is also still provisional (run 6).
3. **OFFB-20/AC10, P6 and the D1 actions table.** Confirm that Cancel reads the list again, and add it to the table.
4. **E101.** The realm description does not name the `basic` scope. Without it Keycloak 26 issues tokens without `sub`. Should E101 require it?
5. **OFFB-4/AC4 and AC15.** After a failure that answers 503, is the lock released or does it run until it expires? The build releases it.
6. **D105 and E102.** How do the base `/onboarding/v1` and `/participants/{id}/tier1Users` join? (run 6)
7. **D120.** It speaks of three POSTs with a body. Only two operations take one. (run 6)
8. **D160.** Must a declared library be used? Which of these deviations are approved: own request guard (D153 order seems to push towards it), excluded starter parts, no `simpl-api-iaa`, own tracing, no eUI components, no federation remote? (run 6, in part)
9. **D124 and D158.** They exempt rules because there is no chart or pipeline. D160 now requires `charts/` and `pipeline.variables.sh`. Do those rules apply again? (run 6, in part)
10. **Token endpoint and key set.** No decision gives their calls a timeout or says whether they count in the 30 s and 60 s deadlines. What is the rule?
11. **Q101.** Must every stub answer after 100 ms, the default ones too?
12. **D154.** Which test user holds IATTR_M only as a client role of another client? (run 6)
13. **D156.** "No extra forcedRequest member" against the schema and OFFB-26/AC1, which require it. (run 6)
14. **D136.** It names `failedCredentials`; the contract has `failedRevocations`. (run 6)
15. **D127 and AD-18.** Does the agent call carry `X-Correlation-Id`?
16. **D127 on Kafka.** Is the `correlationId` header the id of the original request or of the relay run?
17. **E123.** A 20 s lock cannot outlast a restart of up to 60 s. Which value changes, or may the "still locked" check use the other backend?
18. **D150.** Is one exchanged token required for the four reads only, or for every credential list read?
19. **D135.** It says the agent's "client certificate", while D119 and AD-25 mean the server certificate. It also speaks of credentials suspended by this attempt, although the checks run before any suspension.
20. **D139.** What counts as a job failure, and must `offboarding_job_failures_total` exist before the first one?
21. **UI texts and controls.** There is no text key for Renew. No decision says whether the leave warning is a browser box or an in-app dialog, or what kind of control the status filter is. (run 6, in part)
22. **Build profile.** `tests.environment` still names `offb-factory-run6-*` containers in run 7.

## 8. Compared with earlier runs

| Measure | Run 5 | Run 6 (final, after repairs) | Run 7 |
|---|---|---|---|
| Scenarios passed / failed / not run / total | 304 / 15 / 2 / 321 | 309 / 0 / 0 / 309 | 344 / 8 / 1 / 353 |
| Live criteria passed / failed / not run, of 210 | 197 / 11 / 2 | 208 / 0 / 2 | 198 / 10 / 2 |
| Decisions with a scenario | 67 (of 90) | 48 (of 93) | 71 (of 94) |
| Rules tested | 19 | 11 | 14 |
| Own backend line coverage | not compared | 33.3 % | 99.5 % |
| Mutation score | not compared | not run | 96.6 % |
| MUST rules met / partly / not met / n/a | 29 / 20 / 1 / 2 | 21 / 22 / 5 / 4 | 31 / 12 / 5 / 4 |
| Load p95: off-board, list | confirm over target | 620 ms, 300 ms | 220 ms, 15 ms |
| Acceptance | not compared | blocked by coverage | blocked by REG-004 |

**Did coverage improve?** Yes, from 33.3 % to 99.5 %, and mutation testing now runs.

**Did the MUST rules improve?** Partly. None of run 6's five is still "not met": CODE-06 and CODE-20 are met; MACH-07, CODE-11 and NFR-13 are partly. Five others are now not met (NFR-06, API-01, DATA-26, DATA-29, DDD-03). More MUST rules are met (31 against 21). Two agent reviews are only roughly comparable.

**Did the as-found failures improve?** Strongly.

| First full pass | Passed | Failed or error | Not run | Total |
|---|---|---|---|---|
| Run 6 | 142 | 164 | 0 | 306 |
| Run 7 | 345 | 7 | 1 | 353 |

Run 7's eighth failure is the unstable scenario in the second pass.

**How many fixes did the suite need?** No hand repair of the suite or stack is recorded between steps in this run, and no service fix after generation. Run 6 needed many suite and stack repairs and two build fixes. The planned review step (45b) did change the suite: of 24 findings, 22 were fixed, one in part (SR-18) and one rejected (SR-11). Two test bugs (F5, F6), and probably the unstable scenario, remain to be fixed.

**Per criterion against run 6.** Ten criteria passed in run 6 and fail now: OFFB-9/AC6 (F7), OFFB-9/AC11 and OFFB-11/AC18 (F2), OFFB-11/AC4 (F5), OFFB-12/AC1, AC2, AC9 (F6), OFFB-12/AC10 (F3), OFFB-18/AC11 (F8), OFFB-20/AC10 (F4). The same two criteria have no scenario in both runs.

**Run 5 failures.** Of the 11 criteria that did not pass in run 5, these now pass: OFFB-3/AC15, OFFB-9/AC2, AC7, OFFB-11/AC3, AC12, OFFB-12/AC4, AC6, AC12 and OFFB-26/AC6. OFFB-9/AC6 fails again (F7, a stub fault). OFFB-9/AC11 fails again, through the store loss scenario (F2). The run 5 build bugs in the register (REG-001 to REG-003) did not come back.

**The new stack.** D160 came in with run 6, and run 7 keeps it. The check matches again and the delivered images are clean. The cost also stays: libraries carried but unused, and `yarn.lock` findings tied to the mandated eUI version (3 CRITICAL and 49 HIGH here, against 2 and 3 reported in run 6).

**Cost and time.** The agent steps before this report cost about 42 USD as recorded in `RUN.json`, of which 24.6 USD was code writing. The run took about 3 hours 40 minutes.

## AI use

Added by the engine (pipeline/run.py), not by an agent. Classification provisional, to confirm against the AI@EC risk-level guidance.

- EU AI Act tier of the system built: minimal
- Data level fed to AI: 1 (Publicly available (PA))
- Providers: anthropic-api (external-corporate)
- Models used by the agent steps: default, sonnet
- Confirmed by: nobody yet
- Last human eye: this report and the build are AI output until a person has checked them (CNECT condition 6).

© European Union 2026. Some content was created using Claude Code (Anthropic, models sonnet).
