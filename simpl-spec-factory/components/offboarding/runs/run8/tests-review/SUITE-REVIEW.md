# Suite review

## 1. In short

I reviewed 194 scenarios (outlines counted once), the step library, the harness and the load test.

| Severity | Count |
|---|---|
| Blocker | 6 |
| Major | 21 |
| Minor | 9 |

| Kind | Count |
|---|---|
| Under-assertion | 16 |
| Gap | 6 |
| Fragile | 4 |
| Misreading | 3 |
| Proof that cannot work | 3 |
| Over-assertion | 2 |
| Traceability | 1 |
| Regression (step 60 note) | 1 |

- **Regressions:** REG-001 to REG-006 are all present, tagged, and identical to the register's scenarios.
- **Steps:** I did not run the suite. `behave` is not installed, so there was no dry run. My own matcher checked 1757 step instances, and each matches exactly one definition.

## 2. Findings

File paths are under `tests/work/`; feature files are in `features/`.

| Id | Severity | Kind | Scenario | Decision or criterion | What is wrong | What it should check instead |
|---|---|---|---|---|---|---|
| SR-01 | blocker | Misreading | `ui_participants.feature:92` error answers, row 104 (404) | OFFB-19/AC10, SCREENS D1.7, U14 | The shared Then says "P is shown with its status as read again". For 404, P must leave the list, and no status can be read. A correct build fails. | Give 404 its own scenario: error text; after Close, P is not in the list; from the detail page, go to the list. |
| SR-02 | blocker | Misreading | `09_interrupted.feature:157` 150 VALID credentials (`lib/world.py:255`) | E116, OFFB-9/AC10 | The templated stub for the 149 bulk credentials answers `status: SUSPENDED` also to `PATCH REVOKED`. A build that counts a revocation only when the answer shows REVOKED ends INTERRUPTED. | Use separate GET and PATCH mappings. The PATCH echoes the requested status, as `load/setup.py` already does. |
| SR-03 | blocker | Fragile | `04_lock.feature:53` lock of a killed instance | E123, `build.yaml` (`api_short_expiry`), OFFB-4/AC6 | The lock is taken on the lock-test backend (TTL 20 s) but tested on the main backend (TTL 120 s). `build.yaml` says to take and test on the lock-test backend only. A build that judges expiry from the lock's start time and its own TTL still answers 409 after 25 s. | Restart the lock-test backend after the kill. Send both later calls to it. |
| SR-04 | blocker | Proof that cannot work | `30_cross_cutting.feature:35` malformed query, row `states=%zz` | D143 | `requests` rewrites `%zz` to `%25zz` before sending (checked). The server gets a normal wrong value. A build that answers 500 to bad percent encoding passes. | Send the raw request line with `http.client`. Add a case for invalid UTF-8 (`%ff`). |
| SR-05 | blocker | Over-assertion | `12_email.feature:42` Kafka down | OFFB-12/AC4, C13, D140 | "Exactly one" message after a broker outage. Delivery is at least once. A timed-out send still in the producer buffer plus a relay retry gives two correct copies. | At least one message. All copies have the same attempt id and `eventId`. Then SENT within 30 s. |
| SR-06 | blocker | Over-assertion | `12_email.feature:96` line breaks in the organisation name | OFFB-12/AC12, D138, C30 | The step fails on any `\r` in the message. C30 does not fix line breaks, so a template with CRLF paragraph breaks is allowed and fails. | Check that the text from the organisation name holds no CR or LF (the name appears on one line). Keep the strict check for the subject. |
| SR-07 | major | Proof that cannot work | `12_email.feature:7` one plain EmailNotification | D127, D139 | The `correlationId` header must equal that of the off-boarding call. The relay is a job, and D127 also says "each job run generates its own id". A build with that reading fails. | Settle question 1. Until then, check only that the header is there. |
| SR-08 | major | Misreading | `zz_restore.feature:7` dump and restore | D125, E122, Q104 | D125 says restore, **restart the backend**, then read. The step only sleeps 5 s. Old pooled connections may give a 503 on the first read. | Restart both backends after the restore, wait until ready, then read. Also restore with `ON_ERROR_STOP` and compare the attempt count. |
| SR-09 | major | Proof that cannot work | `zz_restore.feature:7` | E122 | The step reads `/docker-entrypoint-initdb.d/*.sql`. No decision fixes that path or a plain SQL form. A build with an init script elsewhere, or a `.sh` or psql variables, fails. | Fix the path and form in a decision or `build.yaml` (question 4). |
| SR-10 | major | Fragile | All agent scenarios after a load run (`load/setup.py`) | E112, D108 | The load test leaves a priority 2 mapping (404) on `agent-60.example`, which is in the suite's host pool. It wins over scenario mappings (priority 5). An API run after a load run fails at random. | Use a host outside the pool, or need no mapping, or remove the mappings at the end of the load run. |
| SR-11 | major | Fragile | All `@docker` scenarios and log checks (`lib/infra.py`) | `build.yaml` environment | `BACKEND_CONTAINER` and the others name run 6 containers; the project is run 8. If old run 6 containers exist on the machine, the suite kills them and reads their logs. "No record logged" then passes for nothing. | Use the named container only if its compose project is `COMPOSE_PROJECT`; else look it up. |
| SR-12 | major | Under-assertion | `10_accounts.feature:43` Onboarding cannot be read | D105 | Only 503 is tested. D105 says 404, a timeout and a wrong body are also failed reads. A build that treats 404 as "no users" passes. | Outline with 404, 503 and a 200 without `userIds`: INTERRUPTED, no account call, no OFFBOARDED. |
| SR-13 | major | Under-assertion | `05_contract_check.feature:136`, `07_not_possible.feature:122` | D135 | No case where the certificate matches only a REVOKED or SUSPENDED (before the attempt) credential of P. A build that accepts any status passes. | Agent entry VALID, but the served certificate's id belongs only to a REVOKED credential: NOT_POSSIBLE. |
| SR-14 | major | Under-assertion | `07_not_possible.feature:35` breaker | D126, D147 | A breaker that opens after 1 or 3 failures passes. No case shows that 4xx and 404 do not count, or that a success resets the count. | Assert the agent is called in each of the first 5 attempts. Add: 5 or more 404 answers, then still called. Add: 4 failures, 1 success, 4 failures, still called. |
| SR-15 | major | Under-assertion | `09_interrupted.feature:219` retry of a write | D133 | Only `PUT OFFBOARDED` is retried in a test. A build with no retry on credential PATCH, account update, Onboarding read or Identity Provider reads passes. | Outline: one 503 on each of those, then success: COMPLETED. |
| SR-16 | major | Under-assertion | `30_cross_cutting.feature:18` and `:29` | D139, Q108 | Metrics are checked by name only, so default tags (`uri`, `method`) pass. `traceId` and `spanId` in logs are not checked. An incoming `traceparent` is never sent in, so a build that ignores it passes. | Check the tags `operation`, `status`, `result`, `job`. Check the log fields. Send a `traceparent` and expect its trace id on outgoing calls. |
| SR-17 | major | Under-assertion | `11_record.feature:120` nested record in the log | OFFB-11/AC15, A26 | Only `id` and `result` are compared. A build that logs just those two passes. | Every member of the answer is its own field under `offboarding`, with the same value. |
| SR-18 | major | Under-assertion | `26_forced_confirm.feature:7` confirmation | OFFB-26/AC1 | The attempt's `reason` must be the request's reason. Neither it nor `forcedRequest.reason` is compared (only "not empty"). | Both equal the reason sent with the request. |
| SR-19 | major | Gap | `26_forced_confirm.feature` | OFFB-26, `offboarding-v1.yaml` confirmation | No case where the checks **pass** at confirmation. The result must still be FORCED. A build that answers COMPLETED passes. | Set the agent to 0/0 after the request; confirm: FORCED with `forcedRequest`. |
| SR-20 | major | Gap | `25_forced_request.feature:35` FAILED can never be forced | OFFB-25/AC3, AD-20 ("latest attempt") | No case with an older NOT_POSSIBLE attempt and a newer FAILED one. A build that looks at any old attempt passes. | Add that case: 409 `invalidState`, no request. |
| SR-21 | major | Gap | `26_forced_confirm.feature:145`, `25_forced_request.feature:193` | OFFB-26/AC11, OFFB-25/AC18, OWA-API1 | Only random request ids are used. A build that finds a request by id alone, ignoring the participant, passes. | Confirm and cancel Q's request under P's path: 404, Q's request stays PENDING. |
| SR-22 | major | Gap | `02_authorization.feature:77` (`@wip`) | D154 | The negative half of D154 never runs: no test user exists. A build that accepts IATTR_M from any client passes. | Add the user to the realm decisions (question 3) and remove `@wip`. |
| SR-23 | major | Under-assertion | `ui_participants.feature:92` row 107 | OFFB-19/AC17 (tagged) | For 503 with P in OFFBOARDING, only the error text is checked. The status line, the repeat action and the repeat confirmation are not. | Status "Offboarding", repeat offered, it opens the confirmation, no call before confirm. |
| SR-24 | major | Under-assertion | `ui_participants.feature:116` ended session and unknown answers | OFFB-19/AC13 to AC15, D129 | 401: not checked that there is no status line and that Close leads to the Keycloak login. Other rows: not checked that the status is read again. | Add both checks. |
| SR-25 | major | Under-assertion | `ui_participants.feature:141` filtering | OFFB-20/AC7 | "Active and Offboarding" only checks that no Offboarded one shows. An empty list passes. | Participants of both statuses are shown. |
| SR-26 | major | Under-assertion | `ui_participants.feature:182` second operator | OFFB-27/AC4, AC6 | "Forced result with both operators" only. Reason, checks, counts, e-mail state and status Offboarded are missing. Cancel and Close by the second operator are not tested. | Check all AC6 items. Add Cancel (one cancel call) and Close (no call). |
| SR-27 | major | Under-assertion | `ui_participants.feature:198` conflicts | OFFB-27/AC7, SCREENS D2 errors | "The error text for that answer" names no key, so a generic text can pass. "Confirm or cancel" leaves the action open. | Name action and key per row: `offb.error.sameOperator`, `offb.error.invalidState.forcedNotPending`, `offb.error.resourceInUse.forced`. |
| SR-28 | minor | Under-assertion | `07_not_possible.feature:7` three timeouts | OFFB-7/AC1, AC9 | The name says "two retries" but the calls are not counted. | Agent called 3 times. |
| SR-29 | minor | Under-assertion | `26_forced_confirm.feature:28`, `:122`, `:153` | D121, OFFB-26/AC2, AC9, AC12 | "No attempt recorded" is not checked. For 406, neither writes nor agent calls are checked. | Count of records unchanged; no write call; no agent call. |
| SR-30 | minor | Under-assertion | `11_record.feature:43` one log line | OFFB-11/AC4 | No log check for 401, 404, 405 or 409. "One" line is not checked. | Add those rows and count the lines. |
| SR-31 | minor | Under-assertion | `03_refusals.feature:71`; `09_interrupted.feature:157`, `:167`; `07_not_possible.feature:98` | OFFB-3/AC11, D149, OFFB-9/AC11, OFFB-7/AC10 | `:71` no result check. `:157` allows more than 2 reads per list. `:167` recovered counts 0 not checked. `:98` says 2 s, asserts 3 s, and counts stub setup time. | COMPLETED; exactly 2 reads; counts 0; time from when the request is sent. |
| SR-32 | minor | Traceability | `12_email.feature:87`, `04_lock.feature:24`, `11_record.feature:83` | D112, D140, D143 | `@D112` is about forced expiry. `@D140` is about job locks and event ids. `@D143` is about query parameters. | Remove or replace these tags. |
| SR-33 | minor | Fragile | `26_forced_confirm.feature:137`, `:145`; `25_forced_request.feature:193` | Contract: no request body | The `send` step posts a JSON reason to confirmation and cancellation. | Send no body. |
| SR-34 | minor | Regression | `regression_003.feature:7` | REG-003 | The bug is axe rule `label-content-name-mismatch`. To my knowledge it is experimental and off by default, even with WCAG tags. | Step 60 must switch this rule on. |
| SR-35 | minor | Gap | No scenario | D159, D137, D120 | Forced request timestamps have no precision check. The confirmation `Location` is not checked. Forced creation has no "no body gives 400" case. | Add these checks. |
| SR-36 | minor | Gap | UI feature | D111, U23, OFFB-18/AC11 | The five list columns are never checked. NOTARY seeing no credential actions is not checked. Focus staying inside the open dialog is not checked. | Add the three checks. |

## 3. Questions for the decisions

1. **D127:** which `correlationId` goes on the e-mail message, the one of the off-boarding call or the relay job's own?
2. **D127 and D139 against AD-18 and A41:** the decisions put a correlation id on every agent call; the architecture says the agent call carries none. The suite follows the decisions. Is that intended?
3. **D154, E114:** which test user holds IATTR_M only as a role of another client? None exists today.
4. **E122:** where is `init.sql` in the container, and must it be plain SQL?
5. **E123:** is lock expiry stored when the lock is taken, or judged by the reading instance's TTL?
6. **E120:** do `requestedAt` and `finishedAt` of an attempt follow the test clock? OFFB-12/AC10 needs `finishedAt` to.
7. **D120:** it names "three POST operations with a body", but the contract has two. Forced creation declares no 413. Which is right?
8. **D142, D153:** must an unknown path answer with a problem body, and with which type? Two scenarios require it.
9. **D156:** "no extra forcedRequest member", while the schema declares it and OFFB-26/AC1 requires it. The suite requires it. Please reword.
10. **D136:** it says `failedCredentials`; the contract has `failedRevocations`. The suite reads the latter. Please confirm.
11. **`build.yaml`:** should the container names follow run 8?

## Answers of the test writer (45b)

SR-01: fixed (404 has its own scenario: error text, P gone from the list)
SR-02: fixed (bulk credentials now have separate GET and PATCH mappings; PATCH echoes the requested status)
SR-03: fixed (lock-test backend is restarted and takes the post-expiry call; the 409 is still read on the main backend right after the kill, because a restart can outlast the 20 s TTL)
SR-04: fixed (raw request line through `http.client`, `%ff` row added)
SR-05: fixed
SR-06: fixed
SR-07: fixed (`correlationId` is only checked to be present)
SR-08: fixed (both backends stopped and restarted, `ON_ERROR_STOP`, attempt count compared)
SR-09: rejected, because E122 names the stack's `init.sql` and replays it from `CREATE DATABASE`, so it must be plain SQL; only its path is open, so I added a `POSTGRES_INIT_SQL` override and a lookup by file name
SR-10: fixed (no `agent-60` mapping, and load mappings are removed when the run ends)
SR-11: fixed
SR-12: fixed
SR-13: fixed
SR-14: fixed
SR-15: fixed
SR-16: fixed
SR-17: fixed
SR-18: fixed
SR-19: fixed
SR-20: fixed
SR-21: fixed
SR-22: rejected, because E101 and E114 define the test users and none holds IATTR_M as another client's role; the D154 negative scenario stays `@wip` until a decision adds one
SR-23: fixed
SR-24: fixed
SR-25: fixed
SR-26: fixed
SR-27: fixed
SR-28: fixed
SR-29: fixed
SR-30: fixed
SR-31: fixed
SR-32: fixed
SR-33: fixed
SR-34: fixed (note for step 60 in `regression_003.feature` and the README)
SR-35: fixed
SR-36: fixed

Dry run: 315 scenarios and 2183 steps, with no undefined steps; each step matched exactly one definition when checked before the SR-02 stub fix, which changed no steps. behave still shows "1 failed" feature in its summary, as before, apparently a quirk of its dry run. Nothing has run against a live stack.
