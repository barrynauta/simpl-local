# Off-boarding run 7: final report (Simpl-Open offboarding, engine 85a8047)

## 1. In short

- **What was built.** The Off-boarding service `offboarding-be`, its Angular micro-frontend `offboarding-fe` and a test stack, generated from scratch. Stories OFFB-1 to OFFB-12, OFFB-18 to OFFB-20 and OFFB-25 to OFFB-27.
- **Final score.** Scenarios: 353 passed, 0 failed, 1 not run, of 354. Live criteria: 208 passed, 0 failed, 2 not run, of 210. Fuzzing: no findings. Own line coverage: 99.5 % against 80 %. Stack check: matches. Not blocked by regressions.
- **This is not the as-generated score.** The first scoring was 344 passed, 8 failed, 1 not run, of 353, and acceptance was blocked by REG-004. Build, stack and suite were then changed by hand. No `FIX-ROUND.md` records this. Section 3 reconstructs it by comparing the first export (`runs/run7-first`) with the current files.
- **One pass needs an owner's look.** The UI scenario for OFFB-20/AC10 passes because its check was changed to match the build. The criterion still says the list is read again when the dialog is closed. After Cancel, the build does not do that.
- **What it means.** The behaviour the suite checks now works, and the build's own tests are no longer the problem. Open work: the AC10 question, a possible mismatch with D161, five MUST rules not met in the design review, and resource limits. The security scan and design review were made before the fixes and were not repeated.

## 2. Results

Sources: `verification.md`, `api.json`, `ui.json`, `store-down.json` and the rerun files.

| Suite | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| API | 280 | 0 | 1 | 281 |
| UI (browser) | 70 | 0 | 0 | 70 |
| Store down | 3 | 0 | 0 | 3 |
| **All** | **353** | **0** | **1** | **354** |

The scenario not run is "IATTR_M held only as a client role of another client is refused" (D154, `@wip`). No decision defines a test user for it. Step 45 raised this (SR-11) and the test writer kept it as `@wip`.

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
| OFFB-9 interrupted off-boarding | 19 | 0 | 0 | 19 |
| OFFB-10 Tier 1 accounts | 9 | 0 | 0 | 9 |
| OFFB-11 attempt records | 25 | 0 | 0 | 25 |
| OFFB-12 e-mail | 10 | 0 | 0 | 10 |
| OFFB-18 UI start | 17 | 0 | 0 | 17 |
| OFFB-19 UI result | 27 | 0 | 0 | 27 |
| OFFB-20 UI participant list | 10 | 0 | 0 | 10 |
| OFFB-25 forced request | 41 | 0 | 0 | 41 |
| OFFB-26 second operator confirms | 19 | 0 | 0 | 19 |
| OFFB-27 UI forced request | 12 | 0 | 0 | 12 |
| Accessibility | 3 | 0 | 0 | 3 |
| Regressions | 9 | 0 | 0 | 9 |

### Per tag kind

A scenario can carry several tags.

| Tag kind | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| Criterion | 316 | 0 | 0 | 316 |
| Decision | 231 | 0 | 1 | 232 |
| Rule | 73 | 0 | 0 | 73 |
| `@regression` | 9 | 0 | 0 | 9 |
| `@negative` | 185 | 0 | 1 | 186 |
| `@ui` | 70 | 0 | 0 | 70 |
| `@slow` | 35 | 0 | 0 | 35 |
| `@docker` | 17 | 0 | 0 | 17 |
| `@a11y` | 5 | 0 | 0 | 5 |
| `@store-down` | 3 | 0 | 0 | 3 |

### Criteria, decisions, rules

- **Live criteria:** 208 passed, 0 failed, 2 not run, of 210. Another 148 are retired by decisions. One of the 208, OFFB-20/AC10, is only partly checked (section 3).
- **Decisions:** 70 passed, 0 failed, 24 not run, of 94. "Not run" is 23 decisions with no scenario, plus D154 with its `@wip` half.
- **Rules:** 14 rules have scenarios. 14 passed, 0 failed, 0 not run.

## 3. Failures

### Failing scenarios in the final results

None.

### Fuzz findings

None. Schemathesis ran 7 operations with 30 examples each, seed 1: 0 failed checks, 0 findings, 0 server errors.

### The fix round

It was done by hand after the first scoring. All 8 first failures now pass. Of the scenarios that passed in the first scoring, none fails in the final results. One scenario was added (REG-006).

| # | First failure | Class | What changed | Fair pass? |
|---|---|---|---|---|
| F1 | "a list read with Content-Type multipart/form-data and no boundary answers 400 in the problem form" (REG-004, D161) | Build bug, reading gap. The build answered 200. Step 45 had asked for a stricter check (SR-03). | Build: `RequestGuard`, `RequestGuardFilter` now refuse the request | Yes. See the D161 note below. |
| F2 | "the store is lost after the changes: 503, and the recovery job writes the record later" (OFFB-11/AC18, OFFB-9/AC11, Q104, E115) | Build bug, reading gap. 500 instead of 503. | Build: `ApiExceptionHandler` also maps `TransactionException`. Added to the register as REG-006. | Yes |
| F3 | "the date is written in the time zone of the governance authority" (OFFB-12/AC10, E121) | Build bug in the stack configuration, reading gap. The build used the E107 values, which E121 overrides. | Stack: `docker-compose.yml` now has the E121 values | Yes |
| F4 | "filter and page are kept in the page address" (OFFB-20/AC10, D129). The list was not read again after Cancel. Step 45 had asked for this case (SR-20). | Disputed: build bug or ambiguous spec | **Test changed.** It now checks only that the pager still shows page 2. The build was not changed. | **Not settled** |
| F5 | "a refused call leaves a log line and no record: wrong role" (OFFB-11/AC4) | Test bug. It looked for the wrong user's id. | Test: `assert_steps.py` reads the id from the token that was sent | Yes |
| F6 | "one plain EmailNotification is published and the attempt shows SENT" (OFFB-12/AC1, AC2, AC9) | Test bug, triggered by F2. The call came before the backend had reconnected to the database. | Nothing directly. It passes now that F2 no longer fails first. The weak cleanup wait is still there. | Yes, but it can recur |
| F7 | "a credential found REVOKED just before its revocation is skipped and not counted" (OFFB-9/AC6, E116) | Spec gap in the stub decision. The stub overwrote the test's REVOKED answer. | Stub: `IdpStateExtension` lets REVOKED win | Yes |
| F8 | "focus is defined in every state of the dialog" (OFFB-18/AC11, NFR-10), unstable | Probably the test | Nothing. It passed in the later runs. | Cause not removed |

**On F4.** OFFB-20/AC10 says that when the operator closes the off-boarding dialog, the list is "read again" with the same filter and page. Pattern P6 and `SCREENS.md` line 61 say the same. The test was changed on the ground that Cancel makes no call (OFFB-18/AC5, `SCREENS.md` line 136). AC5 says no call **to the Offboarding service**. The list is read from the Identity Provider. On that reading the two do not conflict, and the build differs from AC10. The `SCREENS.md` line says only "no call", so an owner should decide (gap 1). Until then, do not count the read-again part of AC10 as shown.

**On D161.** D161 ends: "An operation that reads no parameter is not affected." By reading the new code, the build now answers 400 for such a Content-Type on any request without a body, including operations that read no query parameter. No scenario checks this and it was not run. If D161 stands as written, this is a build bug (gap 2). D161 is still provisional.

### Two further build fixes

These came up in passes after the first fixes. Their failing results were overwritten, so the scenario names are not recorded here. The causes are taken from the code changes and the notes added to `build.yaml`.

| Fault | Fix | Note |
|---|---|---|
| A scheduled job lock left by a stopped instance, or not released while the store was down, blocked recovery and the e-mail relay for up to 10 minutes (Q107) | `Jobs.java`: `lockAtMostFor` now equals the attempt lock TTL (120 s by default) | A job round longer than the TTL could now run on two instances at once. This was not reviewed or tested. |
| Job counters did not exist on an instance until the job had run there (D139, Q108) | `JobMetrics.java` creates the run and item counters at start | The failures counter is not created at start |

## 4. Traceability

Over the 210 live criteria:

| Measure | Criteria | Share |
|---|---|---|
| All scenarios passing | 208 | 99.0 % |
| With a scenario at all | 208 | 99.0 % |
| In a story with code named in the build's traceability | 210 | 100 % |

- **No scenario:** OFFB-2/AC5 and OFFB-12/AC8. AC8 is a build gate check on the AsyncAPI file (D155). `COVERAGE.md` counts AC5 as retired by D154 (so 209 live). `verification.md` still counts it as live.
- **Nothing at all:** none.
- **Limits.** `TRACEABILITY.md` maps stories to code and tests, not single criteria. The 100 % does not show that each criterion has code. D118 retires 12 criteria that cannot be tested from outside, and the traceability does not show which own test covers them.

## 5. Quality of the build

### Quality targets

| Q | Target | Measured (final build) | Verdict |
|---|---|---|---|
| Q101 | p95: off-board and confirm 3 s; get and list 300 ms; create and cancel 500 ms; errors below 0.1 %; 100 ms stubs; 1,000 stored attempts | p95: off-board 220 ms, confirm 990 ms, get 7 ms, list 24 ms, create 130 ms, cancel 130 ms. 0 errors in 2,960 requests. 1,000 attempts seeded. | **Times met.** One condition only partly met: the load test's own stubs answer after 100 ms, the default stubs after about 43 ms. |
| Q102 | 5 requests per second for 10 minutes, 1 off-boarding per second | 5.01 requests per second. 580 off-board and confirm calls, about 1 per second. | **Met** (the off-boarding rate is worked out here from the counts) |
| Q103 | Limits on body, reason, agents, resources | Its scenarios pass | Met as far as tested. 70c finds resources not bounded (NFR-05). |
| Q104 | Availability, RTO, RPO, backup and restore | Restore and store loss scenarios pass | **Partly measured.** Availability, RTO and RPO not measured, and 70c finds them missing from the shipped documents (NFR-06). |
| Q105 | Design load, stateless | Two-instance lock scenario passes; load met | Partly measured. Scaling out under load not measured. |
| Q106 | Line coverage 80 %, mutation 60 %, no HIGH static analysis finding, complexity and method length limits | Coverage 99.5 % (engine). Mutation 96.6 % on `domain` and `service` (build's figure, before the fixes). No method over 50 lines (build's script). | **Coverage and mutation met.** Static analysis and complexity not measured. |
| Q107 | Shutdown within 20 s, recovery after a crash | Recovery and shutdown scenarios pass, with REG-005 and REG-006 | Met after the job lock fix |
| Q108 | Logs and metrics | Its scenarios pass | Met as far as tested. 70c: no metrics for outgoing calls (NFR-08 partly). |

**NFR-13** (MUST): 70c rates it partly. The build's table says Q102 "Not measured" with no reason. Step 70 did measure it.

### Own tests

- Backend: 81 JUnit tests, 0 failures in the last test reports (77 at generation). Real PostgreSQL 16 (E125). Line coverage 99.5 % of 2,047 lines, every package at 99 % or more.
- UI: 148 Jest tests, 98.44 % line coverage (build's figure).
- Mutation: 407 mutants, 391 killed, 2 timed out, 14 survived. Not repeated after the fixes.
- High coverage did not catch F1 or F2.

### Reuse

`REUSE.md` covers 15 catalogue entries: 4 used (identity provider, relational store, messaging, architectural patterns) and 11 not used. Of the Simpl libraries, `simpl-parent` is used, the starter partly, `simpl-api-iaa` not, and `simpl-test-lib` is only declared.

70c verdicts: REUSE-01, REUSE-03, REUSE-04 and REUSE-09 met. REUSE-02, REUSE-05, REUSE-06 and REUSE-07 partly. The build has its own router, query parser, retry, time box, CIDR parser and base58, and `REUSE.md` does not list them (REUSE-07).

### Design review (70c)

A reading review of 153 rules, made before the fixes.

| Level | Met | Partly | Not met | n/a | Total |
|---|---|---|---|---|---|
| MUST | 31 | 12 | 5 | 4 | 52 |
| SHOULD | 50 | 21 | 18 | 12 | 101 |

**MUST rules not met:** NFR-06, API-01, DATA-26, DATA-29, DDD-03. The last four share one cause: there is no conceptual data model (CDM) and no glossary linked to it. Most SHOULD failures are DATA rules with the same cause.

**Main findings:**

1. Required documents are missing or wrong: CDM, glossary column, availability, RTO, RPO, design load. Documents use an outcome `NOT_PERFORMED` that 70c says the code and contract call `NOT_POSSIBLE`.
2. Resources are not bounded: unbounded call executor, token cache never evicted, two containers without limits (NFR-05, D124).
3. Token calls have no configured timeout and run outside the time limit. A hanging token endpoint can outlast the 30 s and 60 s deadlines (MSV-06).
4. The declared stack is followed on paper more than in code: hand-written router, no Simpl library imported by a main class, no eUI component, federation remote not built.
5. The UI image has test stack host names built in, including a stub path (NFR-11, MACH-07).

**Disagreements with the build's documents:**

- `QUALITY.md` says "Rules D124 and D158 do not apply". They are decisions that do apply, and they ask for a list of the rules that do not.
- `QUALITY.md` calls the Q103 limits met. 70c rates NFR-05 not met.
- `QUALITY.md` points to a procedure for Q104. The targets are missing.
- `REUSE.md` overstates what is kept from the starter and the use of `simpl-test-lib`.
- `DEVIATIONS.md` does not list the hand-written router.
- `docs/operations.md` names a metric label `job="outbox"`. The code uses `relay`, so an alert on it would never fire.

### Deviations

`DEVIATIONS.md` lists 12 and mostly names no rule ids. The right column is this report's mapping.

| Deviations | Subject | Rules or decisions touched |
|---|---|---|
| 1 | Other participant subnet | E118 |
| 2 | No eUI components, federation remote not built | D160, UX-01 |
| 3, 4, 5 | Hand-made tracing, `simpl-api-iaa` unused, starter partly excluded | D160, NFR-08, REUSE-05, CODE-33, CODE-52 |
| 6 | Management on a second connector | D160 |
| 7 | Environment secrets and openssl test CA instead of OpenBao and EJBCA | Reuse catalogue; 70c says E110 already allows this |
| 8 | Keycloak `basic` scope added | E101 |
| 9 | Notice values | E121. **Out of date:** the fix round changed the values, the document was not updated. |
| 10 | Onboarding path reading | D105, E102 |
| 11 | A 503 releases the lock | OFFB-4/AC4, OFFB-4/AC15 |
| 12 | Known HIGH findings kept in third-party images | Security scan |

### Security scans (Trivy, HIGH and CRITICAL)

The independent scan ran at 09:47, before the fixes. The images rebuilt afterwards were not scanned again by step 70.

| Target in `scan-summary.md` | CRITICAL | HIGH | Build's `SECURITY-SCAN.md` (CRITICAL / HIGH) |
|---|---|---|---|
| backend image (`88b17542be8b`) | 0 | 0 | 0 / 0, fixed |
| UI image | 0 | 0 | 0 / 0, fixed |
| stubs image | 0 | 4 | 0 / 4, accepted (glibc, test only) |
| deps (`yarn.lock`) | 3 | 49 | 3 / 49, accepted. `@angular/router` is pinned by the required eUI version; the rest are build tools. |
| wiremock | 0 | 34 | 0 / 34, accepted |
| keycloak | 0 | 5 | 0 / 2, accepted. **Different image scanned.** |
| apache-kafka | 1 | 47 | 6 / 100, accepted. **Different image scanned.** |
| postgres | 2 | 102 | 1 / 25, accepted. **Different image scanned.** |
| nginx | 1 | 67 | 0 / 3, accepted. **Different image scanned.** |

- The backend and UI images, as scanned, had no HIGH or CRITICAL finding.
- For keycloak, Kafka, PostgreSQL and nginx, the independent scan read another digest than the one `docker-compose.yml` pins. Its numbers for these four neither confirm nor refute the build's numbers. This is an engine fault to fix.
- The certs image is not in the independent scan. The build reports it fixed.

## 6. Technology stack, stability and regressions

### Technology stack

`report/stack.md`: **Stack: matches.** All backend, frontend and repository layout checks pass. No mismatch blocks acceptance.

The check shows that libraries are declared, not that they are used. 70c finds own code where the stack file expects the stack, and says no decision approves it (gap 9).

### Stability

`verification.md` reports **0 unstable scenarios**.

- In the first scoring, "focus is defined in every state of the dialog" (OFFB-18/AC11) passed and then failed. Neither the dialog nor this test was changed. **Likely cause: the test, with low confidence.** It presses Tab without first waiting for the Off-board button to be enabled. A timing fault in the dialog is not ruled out.
- The final API pass (12:19 to 12:45) ran after the second pass (11:21 to 11:53), not before it. The UI was not run again at 12:19.
- The store-down scenarios have no second run.

### Regressions

**Acceptance: not blocked by regressions.** Every live regression has a scenario and passed.

- Regression scenarios: 9 passed, 0 failed, 0 not run, of 9. The register holds 6 ids, REG-001 to REG-006.
- **REG ids that failed:** none. REG-004 failed in the first scoring and was fixed.
- **REG ids without a scenario:** none.
- REG-006 was added to the register and the suite during the fix round, after its fix. It has not been seen to fail as a scenario of its own; the same steps failed as F2.
- REG-004 rests on D161, which is provisional.

This line covers regressions only. It does not say that the design review findings or the AC10 question are closed.

### Candidate regressions

Build bugs of section 3 that are not in the register. REG-004 and REG-006 are already there.

| Failing scenario | What the build did | Right behaviour |
|---|---|---|
| "the date is written in the time zone of the governance authority" | Stack configured with the E107 notice values (fixed) | The E121 values: "Example Health Data Space", "Example Governance Authority", support@ga.example, Europe/Brussels |
| Not recorded (job lock) | Recovery and e-mail relay blocked for up to 10 minutes (fixed) | A left-over job lock ends with the attempt lock TTL, and recovery resumes within that time plus one interval (Q107) |
| Not recorded (job counters) | Counters missing until the job had run (fixed) | Job counters exist at 0 from the start (D139, Q108) |
| "filter and page are kept in the page address", first version | Cancel closes the dialog without reading the list again (**not fixed**) | If the owner confirms OFFB-20/AC10: the list is read again with the same filter and page |

The 70c findings on token timeouts and unbounded resources need a failing test before they can enter the register.

## 7. New spec gaps

For step 30 as findings `R-nnn`. Items marked (run 6) were raised in the run 6 report and are still open.

1. **OFFB-20/AC10, OFFB-18/AC5, P6 and `SCREENS.md`.** After Cancel in the confirmation dialog, is the list read again? Does "no call" mean no call at all, or no call to the Offboarding service?
2. **D161.** Does an operation that reads no parameter accept a multipart Content-Type without a boundary, as the text says, or must every request without a body answer 400, as the build and the new build note do? State the rule by what the client sends, not by what the servlet container does. For a GET: 400, 415 or ignore? (D161 is still provisional, run 6.)
3. **E116 and E124.** How does a test make a credential read show a change made by someone else? The stub now lets REVOKED win, but no decision says so.
4. **Q107 and scheduled jobs.** How long may a job lock last? What must happen when a job round takes longer than that?
5. **D139.** What counts as a job failure? Must the run, item and failure counters all exist before the first event?
6. **E101.** The realm description does not name the `basic` scope. Without it Keycloak 26 issues tokens without `sub`. Should E101 require it?
7. **OFFB-4/AC4 and AC15.** After a failure that answers 503, is the lock released or does it run until it expires? The build releases it.
8. **D105 and E102.** How do the base `/onboarding/v1` and `/participants/{id}/tier1Users` join? (run 6)
9. **D160.** Must a declared library be used? Which deviations are approved: own request guard, excluded starter parts, no `simpl-api-iaa`, own tracing, no eUI components, no federation remote? (run 6, in part)
10. **D124 and D158.** They exempt rules because there is no chart or pipeline. D160 now requires `charts/` and `pipeline.variables.sh`. Do those rules apply again? (run 6, in part)
11. **Token endpoint and key set.** No decision gives these calls a timeout or says whether they count in the 30 s and 60 s deadlines.
12. **Q101.** Must every stub answer after 100 ms, the default ones too?
13. **D154.** Which test user holds IATTR_M only as a client role of another client? (run 6)
14. **D120.** It speaks of three POSTs with a body. Only two operations take one. (run 6)
15. **D156.** "No extra forcedRequest member" against the schema and OFFB-26/AC1, which require it. (run 6)
16. **D136.** It names `failedCredentials`; the contract has `failedRevocations`. (run 6)
17. **D127 and AD-18.** Does the agent call carry `X-Correlation-Id`?
18. **D127 on Kafka.** Is the `correlationId` header the id of the original request or of the relay run?
19. **E123.** A 20 s lock cannot outlast a restart of up to 60 s. Which value changes, or may the "still locked" check use the other backend?
20. **D150.** Is one exchanged token required for the four reads only, or for every credential list read?
21. **D135.** It says the agent's "client certificate", while D119 and AD-25 mean the server certificate. It also speaks of credentials suspended by this attempt, although the checks run before any suspension.
22. **UI texts and controls.** There is no text key for Renew. No decision says whether the leave warning is a browser box or an in-app dialog, or what kind of control the status filter is. (run 6, in part)

Not a spec question, but to fix: `tests.environment` in the build profile still names `offb-factory-run6-*` containers.

## 8. Compared with earlier runs

| Measure | Run 5 | Run 6 (final, after repairs) | Run 7 first scoring | Run 7 final |
|---|---|---|---|---|
| Scenarios passed / failed / not run / total | 304 / 15 / 2 / 321 | 309 / 0 / 0 / 309 | 344 / 8 / 1 / 353 | 353 / 0 / 1 / 354 |
| Live criteria passed / failed / not run, of 210 | 197 / 11 / 2 | 208 / 0 / 2 | 198 / 10 / 2 | 208 / 0 / 2 |
| Own backend line coverage | not compared | 33.3 % | 99.5 % | 99.5 % |
| MUST rules met / partly / not met / n/a | not compared | 21 / 22 / 5 / 4 | 31 / 12 / 5 / 4 | not reviewed again |
| Acceptance | not compared | blocked by coverage | blocked by REG-004 | not blocked by regressions |

- **Coverage improved:** from 33.3 % to 99.5 %, and mutation testing now runs.
- **MUST rules improved in part.** More are met (31 against 21) and five are still not met. They are different ones: CODE-06 and CODE-20 are now met, MACH-07, CODE-11 and NFR-13 are partly met, and NFR-06, API-01, DATA-26, DATA-29 and DDD-03 are now not met. Two agent reviews are only roughly comparable.
- **As-found results improved strongly.** Run 6's first API pass had 114 passed and 139 failed or in error, of 253. Run 7's first API pass had 273 passed, 6 failed, 1 not run, of 280.
- **Fixes needed.** The suite needed two hand changes (one a real test bug, one the disputed F4) and one added regression scenario. The stack needed two (notice values, stub). The service needed four (REG-004, REG-006, job lock, job counters). Run 6 needed many suite and stack repairs and two service fixes. Before generation was scored, the suite review (step 45) raised 24 findings: 22 were fixed, one in part (SR-18) and one rejected (SR-11).
- **Per criterion against run 6:** both end with 208 criteria passing and 2 not run. In run 7, OFFB-20/AC10 is checked less strictly than its text.
- **Run 5 failures:** all 11 criteria that failed then now pass, including OFFB-9/AC6 and OFFB-9/AC11. REG-001 to REG-003 did not come back.
- **The stack (D160)** matches again. Its cost stays: libraries carried but unused, and `yarn.lock` findings tied to the required eUI version.
- **Cost:** about 44 USD of agent work before this report, as recorded in the run log.

## AI use

Added by the engine (pipeline/run.py), not by an agent. Classification provisional, to confirm against the AI@EC risk-level guidance.

- EU AI Act tier of the system built: minimal
- Data level fed to AI: 1 (Publicly available (PA))
- Providers: anthropic-api (external-corporate)
- Models used by the agent steps: default, sonnet
- Confirmed by: nobody yet
- Last human eye: this report and the build are AI output until a person has checked them (CNECT condition 6).

© European Union 2026. Some content was created using Claude Code (Anthropic, models sonnet).
