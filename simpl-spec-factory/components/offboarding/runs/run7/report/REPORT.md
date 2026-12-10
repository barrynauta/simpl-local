# Off-boarding run 7: final report (Simpl-Open offboarding, engine 85a8047)

## 1. In short

- **What was built.** The Off-boarding service `offboarding-be`, its Angular micro-frontend `offboarding-fe` and a test stack, generated from scratch. It covers stories OFFB-1 to OFFB-12, OFFB-18 to OFFB-20 and OFFB-25 to OFFB-27.
- **Final score.** Scenarios: 353 passed, 0 failed, 1 not run, of 354. Live criteria: 208 passed, 0 failed, 2 not run, of 210. No unstable scenario. Stack check: matches. Own line coverage: 99.5 % against a target of 80 %. Not blocked by regressions.
- **This is not the as-generated score.** The first scoring was 344 passed, 8 failed, 1 not run, of 353, and REG-004 blocked acceptance. The build, stack and suite were then fixed by hand.
- **The earlier open point on OFFB-20/AC10 is closed in code.** A check had been changed to match the build. The check is now restored, the UI was fixed to read the list again after Cancel, and the scenario passes in both runs.
- **Not repeated after the last code change.** Fuzzing, load and the store-down scenarios ran before the last change to the backend and UI. The functional suite, its second run, the security scan and the design review ran after it.
- **What it means.** The behaviour the suite checks works. The open work is outside what the suite checks: four MUST rules not met in the design review (mostly a missing data model and missing availability and recovery targets), unbounded resources, token calls without a time limit, and refusal log fields that exist only as text.

## 2. Results

| Suite | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| API | 280 | 0 | 1 | 281 |
| UI (browser) | 70 | 0 | 0 | 70 |
| Store down | 3 | 0 | 0 | 3 |
| **All** | **353** | **0** | **1** | **354** |

The scenario not run is "IATTR_M held only as a client role of another client is refused" (D154, `@wip`). No decision defines a test user for it. Step 45 raised this (SR-11). The test writer rejected the finding and kept the scenario as `@wip`.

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

- **Live criteria:** 208 passed, 0 failed, 2 not run, of 210. Another 148 are retired by decisions.
- **Decisions:** 70 passed, 0 failed, 24 not run, of 94. "Not run" means 23 decisions with no scenario, plus D154, where one of its two scenarios is `@wip`.
- **Rules with scenarios:** 14 passed, 0 failed, 0 not run, of 14.

### Limits of the UI results

The stack has no participant list stub, so the suite answers that call in the browser. The real list proxy is not tested. Error answers, late answers and lost connections are also made in the browser (`COVERAGE.md`).

## 3. Failures

### Failing scenarios in the final results

None.

### Fuzz findings

None. Schemathesis ran 7 operations with 30 examples each, seed 1: 0 failed checks, 0 findings, 0 server errors. This ran before the last backend change (the narrowing of the D161 rule).

### The fix round

The fixes were made by hand, in several passes. No `FIX-ROUND.md` and no `before-fix` reports exist. This section comes from the exports `runs/run7-first` and `runs/run7-before-ac10`, the run journal and the file differences.

All 8 first failures now pass. None was left. No scenario that passed in the first scoring fails now. One scenario was added (REG-006).

| # | First failure | Cause | What changed |
|---|---|---|---|
| F1 | "a list read with Content-Type multipart/form-data and no boundary answers 400 in the problem form" (REG-004, D161) | Build bug, reading gap. The build answered 200. Step 45 had asked for a stricter check (SR-03), and the test writer made it. | Build: `RequestGuard` and `RequestGuardFilter` refuse the request |
| F2 | "the store is lost after the changes: 503, and the recovery job writes the record later" (OFFB-11/AC18, OFFB-9/AC11, Q104, E115) | Build bug, reading gap. It answered 500 instead of 503. | Build: `ApiExceptionHandler` also maps `TransactionException`. Now REG-006. |
| F3 | "the date is written in the time zone of the governance authority" (OFFB-12/AC10, E121) | Build bug in the stack configuration, reading gap. The build used the E107 values, which E121 replaces. | Stack: `docker-compose.yml` has the E121 values |
| F4 | "filter and page are kept in the page address" (OFFB-20/AC10, D129) | Build bug, reading gap: AC10 and pattern P6 ask for the list to be read again. `SCREENS.md` is unclear about Cancel (gap 1). Step 45 had asked for this case (SR-20). | UI: Cancel now reads the list again, and the detail page reads the participant again. The check was first weakened, then restored. |
| F5 | "a refused call leaves a log line and no record: wrong role" (OFFB-11/AC4) | Test bug. It looked for the wrong user's id. | Test: `assert_steps.py` reads the id from the token that was sent |
| F6 | "one plain EmailNotification is published and the attempt shows SENT" (OFFB-12/AC1, AC2, AC9) | Test bug, set off by F2: the call came before the backend had reconnected to the database. This is an inference. | Nothing directly. It passes now that F2 no longer fails. The weak wait in the cleanup can cause it again. |
| F7 | "a credential found REVOKED just before its revocation is skipped and not counted" (OFFB-9/AC6, E116) | Spec gap in the stub decision. The stub overwrote the test's REVOKED answer (gap 3). | Stub: `IdpStateExtension` lets REVOKED win |
| F8 | "focus is defined in every state of the dialog" (OFFB-18/AC11, NFR-10), unstable | Probably the test, low confidence | Nothing aimed at it. It passed in both final runs. |

### Further fixes

| Fault | Fix | Note |
|---|---|---|
| A job lock left by a stopped instance, or not released while the store was down, blocked recovery and the e-mail relay for up to 10 minutes (Q107) | `Jobs.java`: the expiry, recovery and relay locks now last at most the attempt lock TTL | A job round longer than that could run on two instances at once. No test of this was found. |
| Job counters did not exist until the job had run on that instance (D139, Q108) | `JobMetrics.java` creates the run and item counters at start | The failure counter is not created at start |
| The first REG-004 fix refused such a Content-Type on every request without a body, although D161 says an operation that reads no parameter is not affected | `RequestGuardFilter` now applies the rule to the list read only | No scenario checks that other operations are unaffected |

## 4. Traceability

Over the 210 live criteria:

| Measure | Criteria | Share |
|---|---|---|
| With a passing scenario | 208 | 99.0 % |
| With a scenario at all | 208 | 99.0 % |
| In a story with code named in the build's traceability | 210 | 100 % |

- **No scenario:** OFFB-2/AC5 and OFFB-12/AC8. AC8 is checked by a build gate on the AsyncAPI file (D155). The suite counts AC5 as retired by D154 (SR-21), so `COVERAGE.md` has 209 live criteria. `verification.md` still counts it as live.
- **Criteria with nothing at all:** none.
- **Limit.** `TRACEABILITY.md` maps stories to code and tests, not single criteria. The 100 % does not show that each criterion has code.

## 5. Quality of the build

### Quality targets

| Q | Target | Measured | Verdict |
|---|---|---|---|
| Q101 | p95: off-board and confirm 3 s; get and list 300 ms; create and cancel 500 ms; 100 ms stubs; 1,000 stored attempts | p95: off-board 220 ms, confirm 990 ms, get 7 ms, list 24 ms, create 130 ms, cancel 130 ms. 0 failures in 2,960 requests. 1,000 attempts seeded. | **Times met.** One condition only partly met: the load test's own stubs answer after 100 ms, the default stubs after 43 ms. |
| Q102 | 5 requests per second for 10 minutes, with 1 off-boarding per second | 5.01 requests per second; 580 off-board and confirm calls in 10 minutes | **Met** (the off-boarding rate is worked out here from the counts) |
| Q103 | Limits on body, reason, agents, resources | Its scenarios pass | Met as far as tested. 70c finds resources not bounded (NFR-05 not met). |
| Q104 | Availability, RTO, RPO, backup and restore | Restore and store loss scenarios pass | **Partly measured.** Availability, RTO and RPO are operational figures a run cannot measure. 70c finds them missing from the documents (NFR-06). |
| Q105 | Design load, stateless | Two-instance lock scenario passes; load met on the stack | Partly measured. Scaling out under load not measured. |
| Q106 | Line coverage 80 %, mutation score 60 %, static analysis and complexity limits | Coverage 99.5 % of 2,048 lines. Mutation 96.6 % on `domain` and `service` (build's figure, before the fixes). No method over 50 lines (build's script). | **Coverage and mutation met.** Static analysis and cyclomatic complexity not measured: no tool was run for them. |
| Q107 | Shutdown within 20 s, recovery after a crash | Recovery and shutdown scenarios pass, with REG-005 and REG-006 | Met after the job lock fix. 70c notes that a call may run 60 s, longer than the 20 s shutdown. |
| Q108 | Logs and metrics | Its scenarios pass | Met as far as tested. See the log finding below. |

**NFR-13** (MUST): 70c rates it partly. The build's own table says Q102 "Not measured" with no reason, and some NFR rules are missing from it. Step 70 did measure Q102.

Load was measured before the last backend change.

### Own tests

- Backend: 81 JUnit tests, 0 failures in the latest reports (77 at generation), on a real PostgreSQL 16 (E125). Line coverage 99.5 %, every package at 99 % or more.
- UI: 148 Jest tests, 98.44 % line coverage. This is the build's figure from before the UI fix.
- Mutation: 407 mutants, 391 killed, 2 timed out, 14 survived. Not repeated after the fixes.
- High coverage did not catch F1, F2 or F4.

### Reuse

`REUSE.md` covers 15 catalogue entries: 4 used (identity provider, relational store, messaging, architectural patterns) and 11 not used. Of the Simpl libraries, `simpl-parent` is used, the starter partly, `simpl-api-iaa` not, and `simpl-test-lib` is declared for tests.

| 70c verdict | Rules |
|---|---|
| Met | REUSE-01, REUSE-03, REUSE-04, REUSE-09 |
| Partly | REUSE-02 (own query parser, percent decoder, `traceparent`, CIDR parser), REUSE-05, REUSE-06, REUSE-07 (retry, routing, store access, logging and others not listed) |

### Design review (70c), on the final code

A reading review of 153 rules.

| Level | Met | Partly | Not met | Not applicable | Total |
|---|---|---|---|---|---|
| MUST | 27 | 19 | 4 | 2 | 52 |
| SHOULD | 41 | 20 | 20 | 20 | 101 |

**MUST rules not met:** DDD-03, NFR-06, API-01, DATA-29. Three of them share one cause: no conceptual data model (CDM) is delivered, and the glossary is not linked to one. Most of the DATA rules not met have the same cause.

**Main findings:**

1. **Security log fields.** 70c says `userId`, `operation`, `problemType` and `method` are lost from refusal log lines (CODE-20, OWASP-10, OWT-A09). This report **partly disagrees**. A call without a token against the running backend gave a line where `operation`, `problemType` and `method` are present inside the `message` text. By the code, `userId` is written the same way on a 403, which is why the OFFB-11/AC4 scenario passes. 70c is right that they are not separate JSON fields, so a log query on them will not work.
2. **Required documents are missing or wrong:** availability, RTO, RPO (D157), design load, CDM diagram (D158). The glossary names an outcome `NOT_PERFORMED` that the code calls `NOT_POSSIBLE`.
3. **Token calls and caches are not bounded.** Token exchange runs outside the time limit, so a hanging Keycloak can outlast the 60 s deadline and the 120 s lock. The token cache and the call executor grow without limit (MSV-06, NFR-05, D124).
4. **The UI image only works in the compose stack.** Host names, a DNS resolver and a stub path are built in (NFR-11).
5. **The stack is followed more on paper than in code.** Hand-written router, own tracing, `simpl-api-iaa`, JPA and MapStruct declared but unused, no eUI component.

Also: forced request rows are never purged, so reasons and operator ids stay for good (ARCH-20). One Identity Provider list read stops silently at a page limit (OWT-A10).

**Disagreements of 70c with the build's documents:**

- `QUALITY.md` says the Q103 limits are met; the cache and executor are unbounded.
- `QUALITY.md` and `operations.md` say refused calls log the problem type; it is not a log field (see finding 1).
- `QUALITY.md` points to a procedure for Q104; the targets D157 asks for are not there.
- `QUALITY.md` says "Rules D124 and D158 do not apply". These are decisions that do apply.
- `operations.md` says calls in flight finish within shutdown; shutdown is 20 s and a call may take 60 s.
- `operations.md` names the job label `outbox`; the code uses `relay`, so an alert on it would never fire.
- `DEVIATIONS.md` leaves out the hand-written router, the unused libraries, Resilience4j, the missing CDM and RTO text, the unbounded executor and the UI proxy.

### Deviations from the rules

`DEVIATIONS.md` lists 12 and mostly names no rule ids. The right column is this report's mapping.

| No. | Subject | Rules or decisions touched |
|---|---|---|
| 1 | Other participant subnet | E118 |
| 2 | No eUI components, federation remote not built | D160, UX-01 |
| 3, 4, 5 | Hand-made tracing, `simpl-api-iaa` unused, starter partly excluded | D160, NFR-08, REUSE-05 |
| 6 | Management on a second connector | D160 |
| 7 | Environment secrets and openssl test CA instead of OpenBao and EJBCA | Reuse catalogue; 70c says E110 allows the secrets part |
| 8 | Keycloak `basic` scope added | E101 |
| 9 | Notice values | E121. **Out of date:** the fix changed the values, the document did not. |
| 10 | Onboarding path reading | D105, E102 |
| 11 | A 503 releases the lock | OFFB-4/AC4, AC15 |
| 12 | Known HIGH findings kept in third-party images | Security scan |

### Security scans (Trivy, HIGH and CRITICAL)

Independent scan of 16:21, after the last build.

| Target | CRITICAL | HIGH | Build's `SECURITY-SCAN.md` (CRITICAL / HIGH) |
|---|---|---|---|
| backend image | 0 | 0 | 0 / 0, fixed |
| UI image | 0 | 0 | 0 / 0, fixed |
| stubs image | 0 | 4 | 0 / 4, accepted (glibc, test only) |
| deps (`yarn.lock`) | 3 | 49 | 3 / 49, accepted: `@angular/router` is pinned by the required eUI version; the rest are build tools |
| wiremock | 0 | 34 | 0 / 34, accepted |
| keycloak | 0 | 2 | 0 / 2, accepted |
| apache-kafka | 1 | 47 | 6 / 100, accepted. **Different image scanned.** |
| postgres | 2 | 102 | 1 / 25, accepted. **Different image scanned.** |
| nginx | 1 | 67 | 0 / 3, accepted. **Different image scanned.** |
| `88b17542be8b` | 0 | 0 | Left over: the result file is from 09:47, for the first backend image |

- The build's own runtime images, backend and UI, have no HIGH or CRITICAL finding.
- For Kafka, PostgreSQL and nginx, the independent scan read another digest than the one `docker-compose.yml` pins. Its counts neither confirm nor refute the build's. This is a fault in the scan step.
- The certs image is not in the independent scan. The build reports it fixed.

## 6. Technology stack, stability and regressions

### Technology stack

`report/stack.md`: **Stack: matches.** 46 checks, none failed. No mismatch blocks acceptance.

The check shows that libraries and files are present, not that they are used. 70c finds a hand-written router, which it says the stack file excludes, and several deviations with no decision. The automated check does not cover this. An owner should decide (gap 9).

### Stability

`verification.md` reports **0 unstable scenarios**.

- In the first scoring, "focus is defined in every state of the dialog" (OFFB-18/AC11) passed and then failed. The likely cause is the test: it presses Tab without first waiting for the button to be enabled. A timing fault in the dialog is not ruled out.
- The store-down scenarios have no second run.

### Regressions

**Acceptance: not blocked by regressions.** Every live regression has a scenario and passed.

- Regression scenarios: 9 passed, 0 failed, 0 not run, of 9. The register holds 6 ids, REG-001 to REG-006.
- **REG ids that failed:** none. REG-004 failed in the first scoring and was fixed.
- **REG ids without a scenario:** none.
- REG-006 was added during the fix round, after its fix. The same behaviour was seen failing as F2.
- REG-004 rests on D161, which is provisional.

This line covers regressions only. It does not close the design review findings.

### Candidate regressions

Build bugs of section 3 that are not in the register.

| Failing scenario | What the build did | Right behaviour |
|---|---|---|
| "the date is written in the time zone of the governance authority" | Stack configured with the E107 notice values | The E121 values are used (OFFB-12/AC10) |
| "filter and page are kept in the page address" | Cancel closed the dialog without reading again | The list is read again with the same filter and page (OFFB-20/AC10, P6) |
| Name not recorded (job lock) | Recovery and e-mail relay blocked for up to 10 minutes | A left-over job lock ends with the attempt lock TTL (Q107) |
| Name not recorded (job counters) | Counters missing until the job had run | Job run and item counters exist at 0 from the start (D139, Q108) |
| No scenario yet (found by reading the code) | Refused the bad Content-Type on operations that read no parameter | Those operations are not affected (D161) |

The 70c findings on token time limits and unbounded resources need a failing test before they can enter the register.

## 7. New spec gaps

For step 30 as findings `R-nnn`. "(run 6)" marks a question the run 6 report already raised.

1. **OFFB-20/AC10, OFFB-18/AC5, P6 and `SCREENS.md`.** AC10 and P6 say the list is read again when the dialog closes. The `SCREENS.md` actions for Cancel say "no call". Does that mean no call to the Offboarding service only? The build now assumes so. Please align `SCREENS.md`.
2. **D161.** Which operations "read a parameter"? The build says the list read only. For other requests without a body, is a broken Content-Type ignored? D161 is still provisional (run 6).
3. **E116 and E124.** How does a test make a credential read show a change made by someone else? The stub now lets REVOKED win, but no decision says so.
4. **Q107 and scheduled jobs.** How long may a job lock last? What must happen when a job round takes longer?
5. **D139.** What counts as a job failure? Must the failure counter exist before the first failure?
6. **E101.** The realm description does not name the `basic` scope. Without it Keycloak 26 issues tokens without `sub`. Should E101 require it?
7. **OFFB-4/AC4 and AC15.** After a failure that answers 503, is the lock released or does it run until it expires? The build releases it.
8. **D105 and E102.** How do the base `/onboarding/v1` and the path `/v1/participants/{id}/tier1Users` join? (run 6)
9. **D160 against D153, D143 and D161.** The strict request order led to a hand-written filter and router, while the stack file excludes a hand-written router. Which wins? Which other deviations are approved: own tracing, no `simpl-api-iaa`, JDBC instead of JPA, own log template, Resilience4j, no eUI components, no federation remote? (run 6, in part)
10. **D124 and D158.** They exempt rules partly because there is no chart or pipeline. D160 now requires `charts/` and `pipeline.variables.sh`. Do those rules apply again? (run 6, in part)
11. **Token endpoint.** What time limit do token calls have, do they count in the deadlines, and when are cached exchanged tokens dropped?
12. **Retention of forced requests.** Do these rows, with reasons and operator ids, fall under audit retention (D123)?
13. **Log format.** Must `userId`, `operation` and `problemType` be separate fields of a refusal log line (OFFB-11/AC4, Q108)? The suite accepts them as text.
14. **Attempts that can never be recovered.** When the participant read answers 404, the recovery job retries every round with no end. On the test stack one backend log held over 160,000 such warnings after the run. May the job back off or give up?
15. **Q101.** Must every stub answer after 100 ms, the default ones too?
16. **D154.** Which test user holds IATTR_M only as a client role of another client? (run 6)
17. **D120.** It speaks of three POSTs with a body. The contract declares a body on two. (run 6)
18. **D156.** It says "no extra forcedRequest member", while the schema and OFFB-26/AC1 require it. (run 6)
19. **D136.** It names `failedCredentials`; the contract has `failedRevocations`. (run 6)
20. **D127 and AD-18.** Does the agent call carry `X-Correlation-Id`? The build sends it.
21. **D127 on Kafka.** Is the `correlationId` header the id of the original request or of the relay run?
22. **E123.** A 20 s lock cannot outlast a restart of up to 60 s. The suite moved that case to the other backend. Is that accepted?
23. **D150.** Is one exchanged token required for the four reads only, or for every credential list read?
24. **D135.** It says the agent's "client certificate", while D119 and AD-25 mean the server certificate. It also speaks of credentials suspended by this attempt, although the checks run before any suspension.
25. **UI texts and controls.** There is no text key for Renew. No decision says whether the leave warning is a browser box or an in-app dialog, or what kind of control the status filter is. (run 6, in part)

Not a spec question, but to fix: `tests.environment` in the build profile still names `offb-factory-run6-*` containers.

## 8. Compared with earlier runs

| Measure | Run 5 | Run 6 (final) | Run 7 first scoring | Run 7 final |
|---|---|---|---|---|
| Scenarios passed / failed / not run / total | 304 / 15 / 2 / 321 | 309 / 0 / 0 / 309 | 344 / 8 / 1 / 353 | 353 / 0 / 1 / 354 |
| Live criteria passed / failed / not run, of 210 | 197 / 11 / 2 | 208 / 0 / 2 | 198 / 10 / 2 | 208 / 0 / 2 |
| Own backend line coverage | not compared | 33.3 % | 99.5 % | 99.5 % |
| MUST rules met / partly / not met / n/a | not compared | 21 / 22 / 5 / 4 | 31 / 12 / 5 / 4 | 27 / 19 / 4 / 2 |
| Acceptance | not compared | blocked by coverage | blocked by REG-004 | not blocked by regressions |

- **Coverage improved** from 33.3 % to 99.5 %, and mutation testing now runs.
- **MUST rules improved.** None of run 6's five unmet rules is still unmet: MACH-07 and CODE-06 are met; CODE-11, CODE-20 and NFR-13 are partly met. Four others are now not met: DDD-03, NFR-06, API-01, DATA-29. The two reviews of run 7 differ noticeably on nearly the same code, so these counts are only roughly comparable.
- **As-found results improved strongly.** Run 6's first API pass had 114 passed and 139 failed or in error, of 253. Run 7's first API pass had 273 passed, 6 failed, 1 not run, of 280.
- **Fixes needed this time.** Suite: one test bug fixed and one regression scenario added (a change to the AC10 check was reverted). Stack: the notice values and one stub. Service: REG-004, REG-006, the job lock and the job counters. UI: the read after Cancel. Run 6 needed many suite and stack repairs and two service fixes.
- **Suite review.** Step 45 raised 24 findings before scoring: 22 fixed, 1 fixed in part (SR-18), 1 rejected (SR-11).
- **Per criterion.** Runs 6 and 7 both end with 208 criteria passing and 2 not run. All 11 criteria that failed in run 5 now pass. REG-001 to REG-003 did not come back.
- **The stack (D160)** matches. Its cost remains: libraries carried but unused, and dependency findings tied to the required eUI version.
- **Cost.** About 43 USD of agent work is recorded in `RUN.json`, not counting this report.

## AI use

Added by the engine (pipeline/run.py), not by an agent. Classification provisional, to confirm against the AI@EC risk-level guidance.

- EU AI Act tier of the system built: minimal
- Data level fed to AI: 1 (Publicly available (PA))
- Providers: anthropic-api (external-corporate)
- Models used by the agent steps: default, sonnet
- Confirmed by: nobody yet
- Last human eye: this report and the build are AI output until a person has checked them (CNECT condition 6).

© European Union 2026. Some content was created using Claude Code (Anthropic, models sonnet).
