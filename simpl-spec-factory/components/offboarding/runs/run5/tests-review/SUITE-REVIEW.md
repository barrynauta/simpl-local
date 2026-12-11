# Suite review

## In short

- **Scenarios reviewed:** 254 scenario definitions, which become 309 when the outlines are expanded. Of these, 47 are UI scenarios in Gherkin only (OFFB-18, 19, 20, 27) and 1 is `@wip` (D154).
- **Dry run:** `behave --dry-run` passes with 0 undefined steps.
- **Criteria covered:** every live criterion has a tag. The 15 criteria with no scenario are all explained in COVERAGE.md (retired by D102, D118, D154 or D155).
- **Findings:** 19 in total.

| Severity | Count |
|---|---|
| blocker | 4 |
| major | 5 |
| minor | 10 |

| Kind | Count |
|---|---|
| misreading | 1 |
| proof that cannot work | 2 |
| over-assertion | 3 |
| under-assertion | 8 |
| fragile | 2 |
| traceability | 1 |
| gaps | 2 |

## Findings

| Id | Severity | Kind | Scenario | Decision or criterion | What is wrong | What the scenario should check instead |
|---|---|---|---|---|---|---|
| SR-01 | blocker | misreading | offb03_refusals.feature:69, "the store is unavailable: an OFFBOARDING participant gets 503, and a repeat once the store is back completes" | OFFB-3/AC7, OFFB-9/AC12 | Q is created as OFFBOARDING with no recorded attempt, so OFFB-9/AC12 makes the repeat run the checks. Q's only agent has a SUSPENDED latest credential, so the contract check is NOT_POSSIBLE and a correct build answers STOPPED. The scenario expects COMPLETED. | First give Q a recorded attempt that passed its checks: Q is ACTIVE and passes its checks, an earlier attempt ends INTERRUPTED (revocation 503) on the main backend, then the revocation is allowed again. Only then call the store-down backend (503) and repeat on the main backend (COMPLETED). |
| SR-02 | blocker | proof that cannot work | offb11_attempt_record.feature:164, "the database role of the service cannot update or delete attempt entries" (then_steps.py:1260) | OFFB-11/AC15, D123, E104, D114 | The step needs a table whose name contains "attempt". The schema belongs to the code writer (E104, D114), so a correct build with another table name fails. | Find the table or tables that hold a known attempt id (the id from a 201), or take the table from the build's data model (D141). Then try an UPDATE and a DELETE as the application role inside a rolled-back transaction and expect a permission error. |
| SR-03 | blocker | proof that cannot work | offb04_concurrency.feature:50, "the instance that held the lock crashed and the lock has expired: a new call is not refused" | OFFB-4/AC4, E123 | The lock is taken on the lock-test backend (TTL PT20S), which is then killed. The repeat goes to the main backend (TTL PT120S) after 25 s. Whether the main backend honours the 20 s depends on whether the expiry is stored when the lock is taken or worked out with the reader's own TTL, and no decision fixes that. E123 puts lock scenarios on the second backend. | Restart the lock-test backend ("started again and answers") and send the repeat to it after 20 s plus margin. The other way is to wait more than 120 s on the main backend. |
| SR-04 | blocker | over-assertion | offb12_notification.feature:113, "line breaks in the organization do not reach the subject or the message" (then_steps.py:1064) | OFFB-12/AC12, AC9, C30, D138 | The step rejects any `\r` in the message. A correct build may separate paragraphs with CRLF: AC9 and C30 check words, not line breaks. | Check only the organization's text: no CR or LF between "ACME Corp" and "Bcc:" in the message or the subject, and no line that starts with "Bcc:". Keep the "no extra header" check. |
| SR-05 | major | over-assertion | x_observability_operations.feature:6 (line 15), "a valid correlation id is returned, sent to the Identity Provider, put on the notice and in the logs" | D127 | The relay job publishes the notice, and D127 also says "each job run generates its own id". A build that sets the Kafka header correlationId to the relay run's id follows D127 and fails. | Wait for the owner's answer (question 2). Until then, check only that the header is present and valid (1 to 64 characters, or a UUID). Keep the Identity Provider calls check, which is unambiguous. |
| SR-06 | major | under-assertion | offb07_check_failures.feature:113, "two agents and the Catalogue that never answer are called in parallel and the answer comes within 60 seconds" | OFFB-7/AC10, E107 (checks deadline PT30S) | Only "within 60 seconds" is checked. A build without the 30 s checks deadline takes 33 s and still passes. | Also assert that the STOPPED answer arrives within 32 s of the call (30 s deadline plus margin, below the 33 s of three full tries). |
| SR-07 | major | under-assertion | offb25_forced_request.feature:65 (Outline OFFBOARDING / OFFBOARDED) and :78 (governance authority) | OFFB-25/AC4 | P has no attempt at all, so the 409 invalidState of AC3 ("no attempt yet") already answers. A build that ignores the status rule passes. | Set up "P can be forced" first, then "the Identity Provider now shows P with status OFFBOARDING / OFFBOARDED", then request: expect 409 invalidState. For the governance authority, see question 7. |
| SR-08 | major | fragile | offb12_notification.feature:59, "Kafka is down: ... SENT within 30 seconds after Kafka is back" (when_steps.py:475) | OFFB-12/AC4, E108 | "Kafka is started again" sleeps 3 s and the scenario then waits 30 s. Broker start-up time is counted inside the 30 s, but AC4 counts from the moment Kafka is available again. | After `docker start`, wait until the broker answers a metadata request. Then start the 30 s, polling the attempt for SENT up to 30 s. |
| SR-09 | major | under-assertion | load/locustfile.py (whole file) | Q101, Q102 | Q101 fixes the conditions: stubs answer in 100 ms and the store holds 1,000 attempts. The load test sets no stub delay and seeds no attempts, so a build that would miss p95 under the stated conditions can pass. | Add `fixedDelayMilliseconds: 100` to every load mapping (Identity Provider, Catalogue, Onboarding, Users and Roles, agent). Create 1,000 attempts before measuring, and record both conditions in `reports/load.json`. |
| SR-10 | minor | fragile | offb07_check_failures.feature:123 (then_steps.py:546); also every "no attempt record of P is logged" (infra.logs_since) | OFFB-7/AC10, OFFB-11/AC4 | WireMock `loggedDate` and `docker logs --since` use the Docker host or VM clock, but they are compared with the test machine's `time.time()`. A few seconds of skew breaks the 2 s window or hides log lines. | Use the first READ_P of P in the stubs journal as time zero for the parallel check. Read logs with a wider margin, or use `docker logs --timestamps` with a probe line. |
| SR-11 | minor | under-assertion | x_observability_operations.feature:38, "a given traceparent is continued on the neighbour calls and on the notice" (then_steps.py:1083) | D139 | The notice step takes the trace id but checks only the traceparent format. The scenario name claims continuation. | Either check the trace id (if the owner confirms the relay continues the request's trace, question 2) or rename the step to "carries a valid traceparent header". |
| SR-12 | minor | under-assertion | offb04_concurrency.feature:7, "a second call while an attempt runs gets 409 resourceInUse ..." | OFFB-4/AC1 | "My call creates no attempt record" is not proven. | Assert that exactly one attempt record of P is logged (that of the background attempt). |
| SR-13 | minor | under-assertion | offb10_accounts.feature:114, "a recorded id that Users and Roles no longer knows counts as done" | OFFB-10/AC10 | failedAccounts is not checked. | Add "the counts are revokedCredentials 1, failedRevocations 0, disabledAccounts 1 and failedAccounts 0". |
| SR-14 | minor | under-assertion | offb08_stopped.feature:61, "after a stop and the end of the contracts, a new attempt runs every check again and completes" | OFFB-8/AC7 | The journal is not marked before the repeat, so it is not proven that the Catalogue and the agent were called again. | Add "I look only at the calls from now on" before the repeat, then "the Catalogue was called for P" and "the Contract Manager of agent a of P was called". |
| SR-15 | minor | over-assertion | offb01_offboard_completed.feature:94 (then_steps.py:740) | OFFB-1/AC7, D150 | The exchanged-token check also covers GET_CRED (the read of one credential before its revocation). AC7 names only list, suspend and revoke, and D150 fixes only the list reads. | Limit the step to LIST and PATCH, as the "token of user" variant at then_steps.py:748 already does. |
| SR-16 | minor | traceability | offb02_access.feature:39 (`@E120`); offb05_contract_check.feature:7 (`@E103`); offb25_forced_request.feature:65 (`@D148`) | E120, E103, D148 | E120 is tagged but the test clock is never set there. E103's host list is replaced by E112. D148 is about offboardParticipant, not the forced request. | Drop these tags. Add an E120 scenario: with the test clock set far in the past, an expired short token still gets 401 and a fresh token is accepted. |
| SR-17 | minor | gap | offb02_access.feature:62, "IATTR_M as a client role of another client is refused with 403" (`@wip`) | D154 (replaces OFFB-2/AC5) | No test user exists, so the replacing criterion has no runnable scenario. | Needs a realm user (question 5). Once it exists, drop `@wip`. |
| SR-18 | minor | gap | offb11_attempt_record.feature:50 | OFFB-11/AC4 | The log line and no-record rule is checked for 403, 400, 406 and 503 only. AC4 also names 401, 404, 405, 409, 413, 415 and 500. | Extend the Outline with 401 (no user id in the line), 404, 405, 409, 413 and 415. 500 is retired by D118. |
| SR-19 | minor | under-assertion | x_http_contract.feature:54, "a request without body and without content type gives 400 naming the missing reason" | D120 | The title says the detail names the missing reason, but the detail is not checked. | Assert that `detail` contains "reason". |

## Questions for the decisions

1. **Lock expiry across backends (AD-16, E107, E123).** Is the lock's expiry fixed when it is taken (stored deadline), or does each instance judge it with its own OFFBOARDING_LOCK_TTL? The two test backends have different TTLs, so OFFB-4/AC4 and any recovery across instances depend on the answer.
2. **Correlation id and traceparent on the notice (D127, D139).** The relay job publishes the notice. Should the Kafka headers correlationId and traceparent carry the original request's ids (stored with the outbox entry), or the relay run's own ids ("each job run generates its own id")?
3. **What makes an OFFBOARDING repeat skip the checks (OFFB-3/AC7 against OFFB-9/AC12).** AC7 expects a repeat for "Q in OFFBOARDING" to complete. AC12 runs the checks when the store holds no attempt of Q whose checks passed. Confirm that AC7's Q must have such an attempt.
4. **How the suite may prove the database half of OFFB-11/AC15.** Which table holds the attempt entries (a name in build.yaml or `docs/data-model.md`)? And may the suite run a write as the application role, given E115 lists only OFFB-11/AC18 and the restore?
5. **Test user for D154.** E114 provides only operator-clientrole. A user with IATTR_M as a client role of another client (for example operator-otherclientrole) needs to be added to the realm.
6. **Token for the single credential read before a revocation.** Is it the exchanged operator token (like the list reads) or the service token? D150 covers the list reads and the participant read only.
7. **Order of checks for a forced request on the governance authority or a non-ACTIVE participant.** Which comes first: the status and authority check, or the "latest attempt is forceable" check? Both answer 409 invalidState, so a scenario cannot show the status rule apart from the attempt rule without a forceable attempt.

## Answers of the test writer (45b)

SR-01: fixed
SR-02: fixed
SR-03: fixed
SR-04: fixed
SR-05: fixed
SR-06: fixed
SR-07: fixed for the OFFBOARDING and OFFBOARDED outline. Rejected for the governance authority half, because the authority can never have a stopped attempt (OFFB-3/AC3 refuses it with invalidState before any check). "No forceable attempt" is therefore the only state that can be set up, and no decision fixes which 409 rule comes first (question 10 in `COVERAGE.md`).
SR-08: fixed
SR-09: fixed
SR-10: fixed
SR-11: fixed
SR-12: fixed
SR-13: fixed
SR-14: fixed
SR-15: fixed
SR-16: fixed
SR-17: rejected, because D154 needs a user with IATTR_M as a client role of another client, and E114 provides only `operator-clientrole`. The scenario stays `@wip` until the realm has such a user (question 1 in `COVERAGE.md`).
SR-18: fixed
SR-19: fixed

Dry run: `behave --dry-run` passes, with 20 features, 316 scenarios once the outlines are expanded, 2370 steps and 0 undefined steps.
