# Suite review

## 1. In short

I reviewed 249 scenarios (outlines counted once; 44 are UI scenarios in Gherkin only, including REG-003), plus the step code, stub model and load script. All five REG ids have a tagged scenario. I did not run the suite or a dry run. My only write was a scratch copy of the decisions in `/tmp`.

| Severity | Count |
|---|---|
| Blocker | 3 |
| Major | 10 |
| Minor | 11 |

| Kind | Count | Findings |
|---|---|---|
| Over-assertion | 1 | SR-02 |
| Under-assertion | 7 | SR-06, 08, 09, 10, 14, 15, 16 |
| Misreading | 0 | |
| Proof that cannot work | 1 | SR-24 |
| Fragile | 3 | SR-01, 04, 05 |
| Traceability | 3 | SR-21, 22, 23 |
| Gap | 7 | SR-07, 11, 12, 17, 18, 19, 20 |
| Regression | 2 | SR-03, 13 |

## 2. Findings

| Id | Severity | Kind | Scenario | Decision or criterion | What is wrong | What it should check instead |
|---|---|---|---|---|---|---|
| SR-01 | blocker | Fragile | `offb04_lock.feature:60` "a crashed instance keeps the lock until it expires" | OFFB-4/AC6, E123 | The lock lives 20 s. The scenario kills the backend, restarts it, waits until it answers, and only then expects 409 `resourceInUse`. E123 and `build.yaml` allow 60 s to become healthy. A correct build that needs more than about 19 s to start answers 201 and fails. | Send the "still locked" call without waiting for a restart, for example to the main backend, which shares the store. This needs an owner yes, because `build.yaml` says to test the lock on the second backend only (Q5). Otherwise lengthen the lock TTL well past 60 s. |
| SR-02 | blocker | Over-assertion | `offb05_contract_check.feature:76` "no agent and no credential in any status: NOT_APPLICABLE" (step `all_lists`) | D150, D149, OFFB-5/AC6 | The step collects every credential list read of the whole call and demands one token. That includes the VALID and SUSPENDED reads after the mark (D149). D150's text fixes one token for the four A40 reads only. A build that exchanges a new token for the change phase fails. | Check one token over the list reads sent before PUT OFFBOARDING. Check separately that later reads carry an exchanged operator token. |
| SR-03 | blocker | Regression | `regression.feature:112` REG-004 | REG-004, D161 | It checks only "400 in the problem form". The register and D161 say 400 `invalidInput`. A build that answers 400 with any other problem type passes. The register's own feature file has the same weak step. | `the answer is 400 with problem type "invalidInput"`. |
| SR-04 | major | Fragile | `offb07_not_possible.feature:52` "one successful call resets the failure count" | D147, D126, E112 | Agent hosts are reused, the pool starts at a random host, and the breaker is keyed by host. A host that still has one failure from an earlier scenario opens after the 4th failure here, so a correct build fails. The scenario also ends with a 5th failure in a row, which opens the breaker, and does not burn the host as E112 requires. | First make one successful call (STOPPED on 1 agreement) to reset the count. Call `burn_host` on this host. |
| SR-05 | major | Fragile | `regression.feature:120` REG-005 (step in `fault_steps.py:68`) | REG-005, D133 | Only the first PUT OFFBOARDED of each setup attempt is slow. After the 10 s call timeout the retry succeeds at once and the attempt closes. If starting 25 attempts and killing the backend takes longer, fewer than 20 stay open, and the old bug passes. Nothing checks how many are open. | Delay every PUT OFFBOARDED of the 25, retries included. Fail the setup unless more than 20 have no end entry after the kill. |
| SR-06 | major | Under-assertion | `offb04_lock.feature:102` "OFFBOARDED participant with a held lock gives invalidState" | OFFB-4/AC10, D132 | Same restart timing as SR-01. If the lock has expired, a build that checks the lock before the status also answers `invalidState` and passes. | Prove the lock is still held at the moment of the call, or avoid the restart as in SR-01. |
| SR-07 | major | Gap | `offb03_refusals.feature:45` and `:94`, `offb09_interrupted.feature:77`, `offb10_accounts.feature:51` (all tagged D133) | D133 | Retries are counted only for PATCH REVOKED. D133 also fixes them for PUT status, the Tier 1 account update, the Onboarding read and every Identity Provider read. A build without those retries passes everything. | Count 3 tries on 503 for each of these four calls. |
| SR-08 | major | Under-assertion | `offb26_forced_confirm.feature:8` "the confirmation runs the off-boarding with result FORCED" | D156 | The 201 of a confirmation is never validated against the schema (the `answer` step does that only for URLs ending in `/offboardings`). An extra member in both the answer and the read passes this scenario and REG-001. | Validate the confirmation body against `Offboarding`, and compare it with getOffboarding. |
| SR-09 | major | Under-assertion | `offb26_forced_confirm.feature:208` "confirming with an Accept header without JSON gives 406" | OFFB-26/AC12, D121 | "Nothing runs" is only partly proven. A build that runs the checks, records an attempt and then answers 406 can pass. | Add "no Contract Manager was called" and "no attempt record besides the ones of the setup". |
| SR-10 | major | Under-assertion | `offb03_refusals.feature:32` "a participant id that is not a UUID gives 400 and the Identity Provider is not called" | OFFB-3/AC4 | The title says the Identity Provider is not called, but no step checks it. | Search the stub journal for `abc-123` and expect no call. |
| SR-11 | major | Gap | `offb02_authorisation.feature:65` (`@wip`) | D154 | The only negative half of an approved security decision never runs. A build that accepts IATTR_M as a client role of any client passes. COVERAGE gives the reason: no test user. | Add such a user to the realm (owner question Q7) and remove `@wip`. |
| SR-12 | major | Gap | `offb11_attempt_record.feature:132` "neither the log nor the record holds the e-mail address or a token" | OFFB-11/AC14 | The second clause is not tested: once SENT, the outbox entry holds no recipient and no body. COVERAGE gives no reason. | After SENT, dump the database as the restore scenario does and check that the participant's address is not in it. |
| SR-13 | major | Regression | `regression.feature:104` REG-003 (skipped until step 60) | REG-003, NFR-10 | The Gherkin asks only for "no WCAG 2.1 AA violation". As far as I know, axe tags `label-content-name-mismatch` as experimental, so a default WCAG tag run does not execute it. Then the old bug passes. | Step 60 must enable that rule by id, or the scenario should also check that `#status-filter-toggle`'s accessible name contains its visible text. |
| SR-14 | minor | Under-assertion | `offb12_email.feature:53` "Kafka is down" | OFFB-12/AC4 | Waits 60 s for SENT. The criterion says 30 s. | 30 s, counted from when the broker is ready. |
| SR-15 | minor | Under-assertion | `offb26_forced_confirm.feature:167`, `:184`, `:191`; `offb25_forced_request.feature:204` | OFFB-26/AC9 to AC11, OFFB-25/AC8 | The log line for the refusal is not checked (OFFB-26/AC9, the 401 cases of OFFB-25/AC8). "No attempt is recorded" is not checked (AC10, AC11). | Add those two assertions. |
| SR-16 | minor | Under-assertion | `offb10_accounts.feature:98` "an id Users and Roles no longer knows counts as done" | OFFB-10/AC10 | `disabledAccounts` is not checked. A build that counts U5 passes. | `disabledAccounts is 1`. |
| SR-17 | minor | Gap | `offb11_attempt_record.feature:7`, `:140` | D159 | Precision is checked on one attempt answer and read only. Forced request times are not checked. The log comparison cuts fractions to 6 digits, so nanoseconds in logs pass. | Check `requestedAt` and `expiresAt` of a forced request, and the digit count in the logged record. |
| SR-18 | minor | Gap | `cross_cutting.feature:102` | D139, Q108 | `offboarding_job_items_total` and `offboarding_job_failures_total` are never checked. | Add rows for them where a value is certain to exist. |
| SR-19 | minor | Gap | `load/locustfile.py` | Q101, Q102 | The report gives no met or not met for 5 requests per second. The suite does not set or confirm the 100 ms stub delay, including on its own forced-cycle mappings. | Report a throughput verdict. Add the 100 ms delay or confirm the stack does. |
| SR-20 | minor | Gap | `ui_offboard.feature:63`, `ui_status.feature:72` | OFFB-18/AC8, OFFB-20/AC10 | Nothing proves the UI still waits for a late answer (about 65 s). "Close the off-boarding dialog" keeping filter and page is not covered. | Add both cases. |
| SR-21 | minor | Traceability | `offb02_authorisation.feature:58` | D154 | Tagged `@AC_OFFB-2_AC5`, which D154 retires and which says the opposite (403). | Tag D154 and E114 only. Count AC5 as retired in COVERAGE. |
| SR-22 | minor | Traceability | `offb25_forced_request.feature:187` | OFFB-25/AC8, OFFB-11/AC4 | The step says "no caller user id" for a 403 but never checks it. It also conflicts with OFFB-11/AC4, which logs the id when the token is valid (`offb11_attempt_record.feature:35`). | Remove the phrase, or require the caller's id. |
| SR-23 | minor | Traceability | `offb25_forced_request.feature:228` "a request body above 16 KiB gives 413" | Q103, D120 | Tagged OFFB-25/AC2, which is about the reason and a 400. | Drop the AC tag. |
| SR-24 | minor | Proof that cannot work | All "no attempt record of P is logged" steps (`docker_ctl.log_records`) | OFFB-2/AC2, OFFB-3 | If a backend container cannot be found, its logs are silently skipped. The negative check then passes with no evidence. | Fail the step when either backend's logs cannot be read (except the one the scenario stopped on purpose). |

## 3. Questions for the decisions

1. **D156 and `forcedRequest`:** D156 says "no extra forcedRequest member". The schema declares it and OFFB-26/AC1 requires it. The suite follows the schema. Please correct the wording.
2. **D136 field name:** it says `failedCredentials`. The contract has `failedRevocations`.
3. **D127 and AD-18, A41:** does the agent call carry `X-Correlation-Id`? The suite follows D127.
4. **D127 on Kafka:** is the `correlationId` header the id of the original request, or of the relay job run ("each job run generates its own id")? The suite only checks that it exists.
5. **E123 timing:** a 20 s lock TTL and up to 60 s to restart cannot both hold in a "still locked after restart" test. Which one changes, or may the second call go to the other backend?
6. **D150 scope:** one exchanged token for the four A40 reads only (the text), or for all credential list reads (the title)?
7. **D154:** which test user holds IATTR_M only as a client role of another client? None is defined.
8. **D135 wording:** it says the agent's "client certificate", but D119 and AD-25 are about the server certificate. It also says "SUSPENDED-by-this-attempt", although the checks run before any suspension.

## Answers of the test writer (45b)

SR-01: fixed. The "still locked after restart" case now runs on the main backend (120 s lock) and checks that under 110 s have passed; the expiry case is a separate scenario on the lock-test backend (E123). This departs from the `build.yaml` note to test the lock only on the second backend, because 20 s cannot outlast a 60 s restart.
SR-02: fixed. One token is required only for the list reads before PUT OFFBOARDING; every list read must still carry an exchanged operator token.
SR-03: fixed. REG-004 now requires 400 `invalidInput`.
SR-04: fixed. A successful call comes first, and the host is not reused in the run.
SR-05: fixed. Every PUT OFFBOARDED is delayed, retries included, and the setup fails unless more than 20 attempts have no end entry after the kill.
SR-06: fixed. No restart: the lock is held by a running attempt, and the scenario checks it is still running when the 409 arrives.
SR-07: fixed. Three tries on 503 are now counted for PUT status (both targets), the account update, the Onboarding read and the participant read; 500 and 404 expect one try.
SR-08: fixed. The confirmation body is validated against `Offboarding` and compared with getOffboarding, ignoring `notification`.
SR-09: fixed.
SR-10: fixed.
SR-11: rejected, because D154 fixes the behaviour but no decision defines a user who could show it: E101 and E111 list the realm's users and clients, and E114 adds only `operator-clientrole` for `offboarding-be`. The test writer cannot add one to the realm, and a made-up user would fail a correct build at the token request. The scenario stays `@wip` with the question in COVERAGE.md; once a decision names the user, only the tag and user name need changing.
SR-12: fixed. After SENT, a database dump must hold the participant id but not the e-mail address.
SR-13: fixed. REG-003 now also enables `label-content-name-mismatch` by id and checks the filter button's accessible name; step 60 has to implement both.
SR-14: fixed. The 30 s count starts once the broker answers.
SR-15: fixed.
SR-16: fixed.
SR-17: fixed.
SR-18: fixed in part. `offboarding_job_items_total{job="relay"}` is checked, with the lock-test backend stopped so the main one must relay. I added no check for `offboarding_job_failures_total`, because D139 does not say what counts as a failure or that the series exists before one.
SR-19: fixed. The load report gives a throughput verdict, the load test's own mappings answer after 100 ms, and the default stubs' delay is measured and reported.
SR-20: fixed (Gherkin only until step 60).
SR-21: fixed. OFFB-2/AC5 is counted as retired, so coverage is now 208 of 209 live criteria.
SR-22: fixed. The 403 case checks the log line without any claim about the user id.
SR-23: fixed.
SR-24: fixed. The step now fails if either backend's logs cannot be read.

**Dry run:** exit code 0, 350 scenarios and 2637 steps, none undefined or ambiguous, no parameter mismatches. The default API selection has 279 scenarios. Behave still labels two UI features "failed" with nothing run, the scenario outline quirk seen before.

All 59 stub bodies still fit their contracts. A run against throwaway WireMock servers (without `@docker` scenarios) showed only assertion failures, plus 4 errors because there was no Kafka. The new container, database and Kafka steps have not run against a real stack.
