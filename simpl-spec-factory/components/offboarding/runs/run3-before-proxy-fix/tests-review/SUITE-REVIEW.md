# Suite review

## 1. In short

I reviewed 228 scenarios: 181 runnable API scenarios and 47 `@ui` scenarios that are Gherkin only. A behave dry run finds no undefined steps. I did not run the suite.

| Severity | Count | Kinds |
|---|---|---|
| Blocker | 4 | misreading 2, fragile or harness 1, proof that cannot work 1 |
| Major | 5 | over-assertion 1, under-assertion 1, proof that cannot work 1, fragile 1, gap 1 |
| Minor | 11 | gaps 4, under-assertion 3, traceability 1, fragile 1, over-assertion 1, other 1 |

## 2. Findings

| Id | Sev | Kind | Scenario | Decision or criterion | What is wrong | What it should check instead |
|---|---|---|---|---|---|---|
| SR-01 | blocker | misreading | `13_forced_request.feature:167` "A CONFIRMED request cannot be cancelled" | OFFB-26/AC1, OFFB-25/AC7 | After `I confirm the forced request` it asserts `the answer status is 200`. A confirmation answers 201 with an Offboarding body. A correct build fails here. | Assert 201 (or `the attempt has result "FORCED"`). Then assert the cancellation gives 409 invalidState. |
| SR-02 | blocker | fragile / harness | `13_forced_request.feature:7` (OFFB-25/AC1) | OFFB-25/AC1 ("no Contract Manager is called") | `agent "A1" was called 0 times` counts calls since the last stub publish. The setup `Given an off-boarding attempt ... STOPPED` calls A1 once and nothing republishes afterwards. The step sees 1 call, so a correct build fails. `When` steps use `ctx.P`, which does not set `dirty`. | Take an agent mark after the setup attempt, or count calls from the mark of the last `do_call`. |
| SR-03 | blocker | proof that cannot work | `14_forced_confirmation.feature:132` outline, both rows (OFFB-26/AC9) | OFFB-26/AC9, D121 | `no attempt of "P" is recorded` posts a forced-request probe and expects 409 invalidState. Here P already has a STOPPED attempt and a PENDING request. A correct build answers 409 resourceInUse, or 201 if the request had lapsed. The step fails either way. | Use a probe that works with a pending request. Otherwise drop the clause, or build P without prior history and use the stub plus the notices. |
| SR-04 | blocker | misreading | `13_forced_request.feature:104` and `14_forced_confirmation.feature:116` | OFFB-25/AC5, OFFB-26/AC8, OFFB-25/AC4, OFFB-26/AC7, OFFB-4/AC10, D5 order | The running attempt is stuck in slow revocations, so the stateful stub already shows P as OFFBOARDING. The decided order reads the participant first and gives invalidState, then checks the lock. The scenarios expect resourceInUse. A correct build gives invalidState. | Make the running attempt slow during the checks (slow agent), while P is still ACTIVE. See question 1. |
| SR-05 | major | over-assertion | `09_interrupted_and_repeat.feature:4` (credential 2 `revoked 1 times`), `:43` (`account 2 ... updated 1 times`) | OFFB-9/AC1, OFFB-10/AC3 | The retry rule in ARCHITECTURE covers checks only. No decision forbids retrying a 503 on a revocation or an account update. Exact call counts on a failing call reject a build that retries. | Assert at least 1 call, or that a refused call was made. Keep exact counts for successful calls only. See question 2. |
| SR-06 | major | under-assertion | `13_forced_request.feature:74` (OFFBOARDING, OFFBOARDED), `:86` (governance authority) | OFFB-25/AC4 | These participants have no recorded attempt. OFFB-25/AC3 already gives 409 invalidState for "no attempt yet". A build that ignores the status rule or `isAuthority` still passes. | Give P a real STOPPED/NOT_POSSIBLE attempt first. Then change the stub to OFFBOARDING, OFFBOARDED or `isAuthority`, and expect 409. |
| SR-07 | major | proof that cannot work | `19_resilience_and_limits.feature:25` | OFFB-3/AC14 | P is "ready to be off-boarded". If a wrong build ran the attempt, P becomes OFFBOARDED. The probe then also gives 409 invalidState, so `no attempt recorded` proves nothing. | Use `its contract check is not possible`, as feature 03 does. |
| SR-08 | major | fragile | Every scenario that uses `the neighbours received no call at all` (02:10, 02:27, 02:36 to 02:60, 03:5 and 03:70 onward, 03:104 onward) | OFFB-2/AC2, OFFB-3/AC4, AC12 to AC16, D103 | The step compares global call counters of the whole IdP, Catalogue, Onboarding, Users and Roles and agents stubs. Any call from a job (recovery reading an open start entry), the second backend or a late background call fails an unrelated scenario. The suite's own lessons say to filter by participant. | Count only calls that carry this scenario's participant id or agent hosts, from the mark. |
| SR-09 | major | gap | `COVERAGE.md` Q103 and D124 | Q103, D124 (compose limits `cpus 1`, `memory 1g`, `restart unless-stopped`, `stop_grace_period 25s`) | COVERAGE says container limits are "not visible through the docker CLI". `docker inspect` shows them without privilege, and the suite already uses the docker CLI. The decision fixes the values. | Add a scenario that reads `HostConfig` (NanoCpus, Memory, RestartPolicy, StopTimeout) of the backend. |
| SR-10 | minor | gap | `11_records.feature:134` (`@wip`) | OFFB-11/AC15, E104, E115, D123 | The permission half is parked for lack of names. E104 names the application user `offboarding`, and E115 allows `docker exec` on the Postgres container. D123 names the role `offboarding_retention` and the function `purge_attempts`. | Query `role_table_grants` for grantee `offboarding`: no UPDATE or DELETE on any table. Check that `offboarding_retention` has no DELETE and may execute `purge_attempts`. |
| SR-11 | minor | gap | OFFB-4/AC2 (`04:20`), Q105 | OFFB-4/AC2 ("also on two different instances"), Q105 | Both calls go to one backend, yet a second backend on the same store exists (`SHORT_EXPIRY_API_URL`). COVERAGE asks whether two instances can be called, and build.yaml answers yes. | Send the two simultaneous calls to the two backends. Read an attempt from the other instance. |
| SR-12 | minor | gap | OFFB-12/AC8 | OFFB-12/AC8 | COVERAGE says the AsyncAPI file is not in the test inputs. It is at `input/specs/asyncapi/offboarding-v1.yaml`. | Validate the received `EmailNotification` against its payload schema. Optionally check `docs/asyncapi.yaml` (D124). |
| SR-13 | minor | under-assertion | `03:59` (AC6), `03:87` (AC9), `14:36` (OFFB-26/AC2), `04:20`, `05_contract_check.feature:4` and `:15` (OFFB-5/AC9) | OFFB-3/AC6, AC9, OFFB-26/AC2, OFFB-4/AC2, OFFB-5/AC9 | The scenarios do not check "no attempt recorded" (03:59, 14:36) or "getOffboarding gives 404 for the void start entry" (03:87). 04:20 does not check "exactly one attempt record". OFFB-5/AC9 ("no agreement ids or counterparties in the record") has no assertion. | Add the missing checks. For the record content, assert the attempt body holds only `outcome` and `activeCount` per check. |
| SR-14 | minor | traceability | `06:25` and `06:34` carry `OFFB-6/AC5`. `03:231` carries `OFFB-3/AC4`. `09:166` heading and `07:63` outline | OFFB-6/AC5, OFFB-3/AC4, OFFB-9/AC13 | OFFB-6/AC5 is about identity attributes mapping to roles, and neither scenario tests it. COVERAGE counts it as covered. The correlation-id scenario carries AC4 (UUID 400) but checks D127 only. The 4xx breaker outline has no criterion tag. The OFFB-9/AC13 outline title says "a refusal before the mark gives 503", but its examples test revocation. | Retag. Mark OFFB-6/AC5 as the stub's job and say so in COVERAGE. |
| SR-15 | minor | over-assertion | `01:69` (and `01:40`) | OFFB-5/AC6 (A40) | `the credential lists ... pageSize 100` demands pageSize 100 on every list. The A40 read of all four statuses has no stated page size. | Require 100 only for the VALID and SUSPENDED lists of OFFB-1/AC3 and AC10. |
| SR-16 | minor | fragile | `12:13` (SENT after publish), `04:57` (restart time) | OFFB-12/AC2, OFFB-4/AC6 | The notice can be observed on Kafka before the service marks the entry SENT. The 04:57 first expectation of 409 needs the backend restart to finish within about 115 seconds of the lock. | Poll the attempt until SENT, with a short timeout. For 04:57, check the restart time or take the lock age from the start. |
| SR-17 | minor | under-assertion | `19:34`, `then_steps.py:690` | Q108, E106 | The scenario title says rate and duration. It only checks that the text contains the name `offboardParticipant`. The metrics step reads `200 and "# HELP" in text or "# TYPE" in text`, so `# TYPE` alone passes whatever the status. | Assert 200 and the type lines. State in a decision which metrics are required. |
| SR-18 | minor | under-assertion | `01:40`, `10:4` | OFFB-1/AC3, OFFB-10/AC2 | The order check lists only PUT and PATCH to the IdP. It never shows that the accounts are disabled before `PUT OFFBOARDED`. | Compare the account PUT time with the OFFBOARDED PUT time. |
| SR-19 | minor | gap | `11:44` | OFFB-11/AC4 | The outline has one row (403). The criterion lists 400, 401, 404, 405, 406, 409, 413, 415, 500 and 503. | Add rows for 401, 404, 409 and 415 at least. |
| SR-20 | minor | gap | Features 15 to 18 | D129, OFFB-18/19/20/27 | None of the 47 UI scenarios can run. They describe texts ("the completed text") instead of `texts.json` keys. Scenarios 20 AC10 and AC11 do not name the `statuses=` parameter that D129 requires. D129 says the UI counts in the verdict. | State explicitly that the UI verdict rests on step 60. Quote text keys and the parameter name in the Gherkin. |

## 3. Questions for the decisions

1. When an attempt is running and P is already OFFBOARDING, which answer wins on `createForcedOffboardingRequest` and `confirmForcedOffboardingRequest`: invalidState or resourceInUse? OFFB-4/AC10 says the participant is read first. OFFB-25/AC5 and OFFB-26/AC8 say resourceInUse. The scenarios cannot be right either way until this is settled.
2. May the service retry a 503 or timeout on revocations, suspensions, account updates and the Onboarding read? Only checks are covered by the retry rule.
3. How is "no attempt recorded" proven for a participant that already has a recorded attempt or a pending request? There is no list of attempts (S7).
4. Does the test clock (E117) also drive token validation? If so, a token issued in real time may look wrong with the clock set to 23 Oct 2026.
5. Which metric names and labels are required for Q108 beyond D113, and which log field names hold the trace id?
6. OFFB-12/AC10 names "Example ..." values and E107 names "Simpl Test ...". Which values must the notice show? The suite uses E107.

## Answers of the test writer (45b)

Dry run is clean (0 undefined steps in the default tag set).

SR-01: fixed. The confirm now expects 201 with result FORCED. The cancel after it still expects 409 invalidState.
SR-02: fixed. A per-request agent and Catalogue call count (taken before and after the request) replaces the cumulative counter in OFFB-25/AC1 and OFFB-26/AC2.
SR-03: fixed. OFFB-26/AC9 no longer uses the attempt probe, which cannot work once an attempt and a pending request exist. It now checks that P is still ACTIVE, no write call reached a neighbour, and the request is still PENDING.
SR-04: fixed. The running attempt is a slow agent answer of 6000 ms, within the call time limit, so P is still ACTIVE and the lock decides. Applies to OFFB-25/AC5 and OFFB-26/AC8. OFFB-4/AC10 and OFFB-25/AC5 put the participant read first, which this setup respects. Question 1 (invalidState or resourceInUse when P is already OFFBOARDING) remains open, since the two criteria contradict each other.
SR-05: fixed. The failing revocation and account update are now checked as "tried at least once"; exact counts stay for successful calls.
SR-06: fixed. OFFB-25/AC4 scenarios first record a STOPPED attempt, then switch the stub to OFFBOARDING, OFFBOARDED or `isAuthority`.
SR-07: fixed. The 16 KiB scenario in feature 19 now uses "contract check is not possible".
SR-08: fixed. "No call at all" now counts calls per scenario participant, its Users and Roles ids and its agent hosts, instead of global counters.
SR-09: fixed. A new D124/Q103 scenario reads the backend's limits with `docker inspect`: CPU, memory, restart policy and stop grace period.
SR-10: fixed. The `@wip` scenario is now a real one. It queries `role_table_grants` for roles `offboarding` and `offboarding_retention` (E104, D123, E115). I could not run it, so the SQL is unverified.
SR-11: fixed. A new OFFB-4/AC2 scenario sends both calls to the two backends and reads the attempt from the other one.
SR-12: fixed. The AsyncAPI file is copied to the fixtures, and every published notice is validated against its EmailNotification schema.
SR-13: fixed in part.
- Added the "no attempt recorded" check at 03:59 and the "only outcome and activeCount" check for OFFB-5/AC9.
- 14:36 (OFFB-26/AC2) rests on the "still ACTIVE" and PENDING checks, because no attempt probe works there (SR-03).
- Not done: the 404 on the void start entry (03:87) and "exactly one record" at 04:20. No attempt id is exposed in those cases, and there is no attempt list (S7).
SR-14: fixed. Removed `OFFB-6/AC5` from the two 06 scenarios and listed it in COVERAGE as the stub's job. Removed `AC_OFFB-3_AC4` from the correlation-id scenario, which keeps `@D127`. Retitled the OFFB-9/AC13 outline. The 4xx breaker outline keeps `@D126`, which is a valid decision tag.
SR-15: fixed. Only the OFFB-1/AC6 four-status scenario drops the pageSize 100 requirement; the VALID and SUSPENDED lists of AC3 and AC10 keep it.
SR-16: fixed. The SENT check polls for up to 20 seconds. The 04:57 restart scenario now fails with a clear message if the restart took 100 seconds or more, and waits relative to the killed call's start.
SR-17: fixed. The metrics step now requires status 200 plus both HELP and TYPE lines, and the scenario title says what it checks. I could not check "rate and duration" per operation: no decision names those metrics (Q108 open question).
SR-18: fixed. A new step checks the account updates come before the OFFBOARDED status, in the OFFB-10/AC1 scenario.
SR-19: fixed. Added 401, 415, 404 and 409 scenarios for OFFB-11/AC4, each checking the correlation-id log line.
SR-20: fixed in part. UI files now say the verdict rests on the step 60 browser run (D129), and name the `statuses=` parameter in OFFB-20/AC10 and AC11. The scenarios still do not quote the `texts.json` keys.

Dry-run result: 0 undefined steps for the default tags. 233 scenarios untested, 49 skipped, and only `@ui` and `@wip` excluded. With `@ui` included, 182 steps are undefined, as expected for Gherkin-only scenarios. Nothing was run against the stack after these edits.
