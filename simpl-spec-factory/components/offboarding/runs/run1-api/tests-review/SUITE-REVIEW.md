# Suite review

## In short

- **Reviewed:** 220 scenarios (282 once outline rows are counted): 173 API scenarios in 14 features, 47 UI scenarios in 3 features (Gherkin only until step 60), and the Locust load test. The step code behind every API scenario was read. Only the dry-run report was used; nothing was run.
- **Findings:** 67 in total: 2 blockers, 16 majors, 49 minors.
- **Findings by kind:**
  - under-assertion: 25
  - fragile: 11
  - traceability: 10
  - gaps: 9
  - over-assertion: 6
  - proof that cannot work: 4
  - misreading: 2
- **What holds up:** these criteria were checked and found sound:
  - OFFB-1/AC1, AC2, AC5, AC6, AC8, and the token checks of AC7.
  - OFFB-2/AC2, AC3, AC6, AC7, AC8 (the D113 counter).
  - OFFB-3/AC1 to AC5, AC7, AC8, AC12 to AC14.
  - OFFB-4/AC2 to AC5, AC7, AC10.
  - Most of OFFB-5, OFFB-6 and OFFB-8, and most of OFFB-25 and OFFB-26.
- **Weak spots:**
  - The load profile.
  - The security checks of OFFB-7, which cannot tell a build that has them from one that does not.
  - E-mail body checks.
  - Fault scenarios that leave containers down when they fail.
  - Breaker state shared across feature files.

## Findings

| Id | Sev | Kind | Scenario | Decision / criterion | What is wrong | What to check instead |
|---|---|---|---|---|---|---|
| SR-01 | blocker | misreading | load/locustfile.py:118-176 | Q102, Q101 | `constant_throughput(1)` paces task runs, not requests. `offboard_and_read` sends 2 requests and `forced_cycle` sends 4. With weights 4:1 and 5 users that is about 12 rps with about 4 to 5 off-boardings per second, not 5 rps with 1 per second. A build that meets Q101 at the Q102 profile can fail p95 here. COVERAGE.md says "about 1 off-boarding per second", which is wrong. | Pace per request, or set weights and pacing so the total is 5 rps with about 1 off-boarding per second. Write the achieved rps and off-boardings per second into load.json and check them against Q102. |
| SR-02 | blocker (once step 60 binds it) | over-assertion | ui/offb-20-27-status-forced.feature:77, :84 (credential actions for OFFBOARDING / OFFBOARDED) | OFFB-20/AC8, AC9; D111 | Expects Renew (disabled) in the list. D111 puts Revoke and Suspend on each row; Renew is on the detail page only. A correct list fails. The detail page and "reason readable on hover and keyboard focus" are not checked. | List: Revoke available (AC8) or disabled (AC9), padlock (Suspend / Re-activate) disabled with the reason. Detail page: Renew disabled too. Reason readable on hover and on focus. |
| SR-03 | major | under-assertion | load/locustfile.py (pre-checks) | Q101 | The Q101 conditions (stubs answer in 100 ms, 1,000 attempts in the store, one agent, up to 5 credentials) are neither set nor checked. Faster stubs or an empty store flatter p95. | Before the load starts, install or check a 100 ms delay on the 10ad0000- mappings and seed or confirm 1,000 attempts. Record both in load.json. |
| SR-04 | major | under-assertion | offb-02-role.feature:35 (bad signature, issuer, expiry or audience gives 401) | OFFB-2/AC4, E101 | `tokens.forged_token` signs every example with an unknown key, so each case fails on the signature. A build that never checks `exp`, `aud` or `iss` passes all five. | Wrong audience: a realm-signed token from another client. Expiry: a real token after its lifespan (`@slow`). Mark "valid signature, wrong issuer" as partly covered. See owner question 3. |
| SR-05 | major | under-assertion | offb-03-refusals.feature:107 (PUT OFFBOARDING times out but the change was made) | OFFB-3/AC11 | Checks only 201, OFFBOARDED and 1 revocation. A build that takes the timeout as success without reading back, or that blindly re-sends the PUT, passes. | Journal: a GET of P comes after the first PUT OFFBOARDING and before the first credential PATCH. |
| SR-06 | major | under-assertion | offb-07-not-possible.feature:146 (checks end after 30 s, answer within 60 s) | OFFB-7/AC10, E107 | Asserts only "answer within 60 s". A build with no 30 s checks deadline ends at about 33 s (10+1+10+2+10) and passes. | Assert the elapsed time is at least 29 s and at most about 32 s. |
| SR-07 | major | proof that cannot work | offb-07-not-possible.feature:195 (tier2Fqdn outside the allowed suffix) | OFFB-7/AC14, E103 | `agent-{RID}.example.org` resolves nowhere. "No Contract Manager called" is always true and DNS failure gives NOT_POSSIBLE anyway, so a build without the suffix check passes. | Use a host outside `.example` that reaches the agents container and would answer 0/0 bound to P. E103 has no such alias (owner question 5). Until then mark it partly covered. |
| SR-08 | major | proof that cannot work | offb-07-not-possible.feature:175 (host resolves to a private address) | OFFB-7/AC12 | Calls to agent-private.example are not journaled, and nothing there answers a valid summary bound to P. A build without the address check gets NOT_POSSIBLE too. "No call, no retry" is never checked. | Put a journaled stub at that address that would answer 0/0 bound to P, then assert 0 calls. Otherwise mark it partly covered. |
| SR-09 | major | proof that cannot work | offb-09-interrupted-repeat.feature:89 (credential revoked by someone else) | OFFB-9/AC6; ARCHITECTURE section 6 | The stub answers the PATCH REVOKED with 409 (lib/stubs.py:204). Section 6 says revoking an already revoked credential "is accepted and changes nothing", and the changes file uses 409 only for reactivation. A build that follows the contract may count the 409 as a failed revocation. The 200 case is not tested. | Settle owner question 1, then make the stub give the decided signal and check the counts. |
| SR-10 | major | fragile | offb-05-contract-check.feature:35, :56; offb-07-not-possible.feature:146 (two agents) | OFFB-5/AC4, OFFB-7/AC10, D104, E103 | Every agent host shares one server certificate, so two agents of P carry the same credentialId. A build that keys agents or the per-agent breaker on credentialId (a defensible reading) calls only one host. It then fails "agent-b was called" or the activeCount 2. | Give each host its own certificate and fixture, or decide that agents and breakers are keyed by tier2Fqdn (owner question 4). |
| SR-11 | major | fragile | every default-profile scenario in offb-01 to offb-04 (agent-a.example) | E103, AD-09 breaker | All participants share agent-a and its breaker. These files pass only because they run before offb-07 (alphabetical order). A `--tags` subset, a rerun or a reordered run within 60 s of the breaker-opening scenarios gives STOPPED. | Add `the circuit breaker for "agent-a.example" is closed` to these Backgrounds, or use a separate host per feature. |
| SR-12 | major | fragile | offb-12-email.feature:57, :86; offb-09-interrupted-repeat.feature:156, :168 | E108 | `after_scenario` (environment.py:41) never restarts Kafka or the backend. If a step fails between the stop or kill and the start, the container stays down and every later scenario fails. | In after_scenario, for `@fault`, always start KAFKA_CONTAINER and BACKEND_CONTAINER and wait until they are ready. |
| SR-13 | major | under-assertion | offb-09-interrupted-repeat.feature:50 (repeat when every credential is REVOKED or EXPIRED) | OFFB-9/AC3, D103 | No "I note the time" before the repeat, so the failed PUT OFFBOARDED of setup attempt A1 already satisfies "received OFFBOARDED". "No revocation is sent" is never checked, only the count. A build that skips the PUT, or re-PATCHes without counting, passes. | Note the time before the repeat. Then check: a PUT OFFBOARDED after it, "no credential of P was changed", and status OFFBOARDED. |
| SR-14 | major | under-assertion | offb-12-email.feature:123, :132 (organisation with CR LF; longer than 255) | OFFB-12/AC12 | `email_sanitised` checks CR/LF only in the subject. For the body it checks the first line of `splitlines()`, which has already removed CR and LF, so that check can never fail. Raw CR LF in the body passes. | The body holds the cleaned organisation on one line, no line of the body starts with "Bcc:", and the body has no CR. |
| SR-15 | major | over-assertion | offb-12-email.feature:106 (rendered subject and body) | OFFB-12/AC9, AC10 | `email_rendered` requires the last non-empty line to equal the whole reference paragraph (about 118 characters). No decision fixes line wrapping, so a correct build that wraps at 78 characters fails. | Split the body on blank lines, normalise whitespace, and compare the last paragraph with the reference. |
| SR-16 | major | misreading | ui/offb-20-27-status-forced.feature:45 (OFFBOARDING not final; NOTARY) | OFFB-20/AC5 | For notary1 it checks that Off-board is absent, which is always true for OFFBOARDING. A build that shows the repeat action to NOTARY passes. "Not shown as final" is not checked. | For notary1: no repeat action on P's row. For both users: the status is not shown as final. |
| SR-17 | major (once step 60 binds it) | over-assertion | ui/offb-19-result.feature:15 (COMPLETED text) | OFFB-19/AC1, D101 | Text key `offb.result.completed` does not exist in texts.json. Only `.heading` and `.body` exist, so the lookup fails on any build. | Use `offb.result.completed.heading` and `.body`. |
| SR-18 | major | under-assertion | offb-26-forced-confirm.feature:89 (forced run in the order of COMPLETED) | OFFB-26/AC5 | Does not check that account updates come after the revocations, or that U1 was disabled at all. A forced run without the account step passes. | Users and Roles got the update for U1. Every account PUT comes after the last revocation PATCH and before OFFBOARDED. |
| SR-19 | minor | over-assertion | offb-12-email.feature:57 (Kafka down, then back) | OFFB-12/AC4, C13 | Requires exactly 1 message. The relay is decided as at-least-once, so a retry around the broker restart may publish twice. | At least one, every copy carrying the attempt id (as AC6 does). |
| SR-20 | minor | over-assertion | offb-03-refusals.feature:50 (IdP unreachable: 503) | OFFB-3/AC6, A19 | The log step also requires the participantId and the text "503" in the line. No decision fixes the fields of a refusal log line. | Find the line by correlation id or by time window and operation. Require only a correlation field. |
| SR-21 | minor | over-assertion | offb-25-forced-request.feature:10, step at journal_steps.py:340 | OFFB-25/AC1 | "Nothing was checked or changed" also fails on any Onboarding read. AC1 forbids only changes and contract or catalogue checks. | Use a variant without `onboarding_not_called`. |
| SR-22 | minor | under-assertion | load/locustfile.py:123-127 | Q101 | A 409 on a fresh-id off-boarding counts as success, which hides lock bugs. | Count a 409 as an error for fresh ids. |
| SR-23 | minor | under-assertion | offb-01-offboard-passing.feature:48, journal_steps.py:114 | OFFB-1/AC3, AD-05 | The list-before-change assertion ends in `or True`, so it never fails. | Drop `or True`. |
| SR-24 | minor | under-assertion | offb-05-contract-check.feature:143 | OFFB-5/AC12 | The order check passes when no SUSPENDED PATCH was sent at all. | First assert that a SUSPENDED PATCH exists, then compare the times. |
| SR-25 | minor | under-assertion | offb-08-stopped.feature:78 | OFFB-8/AC7 | Only the second Contract Manager call is checked, not the second Catalogue call. | Two Catalogue calls for P. |
| SR-26 | minor | under-assertion | offb-07-not-possible.feature:129 (not retried) | OFFB-7/AC9, D108 | Only the call count is checked. The 404 row (the D108 default) never asserts NOT_POSSIBLE, so D108 has no real scenario. | Add outcome NOT_POSSIBLE and tag the scenario `@D108`. |
| SR-27 | minor | under-assertion | offb-08-stopped.feature:103 | OFFB-8/AC9 | No NOT_APPLICABLE row, so "activeCount absent when NOT_APPLICABLE" is not checked. | Add a consumer row. |
| SR-28 | minor | under-assertion | offb-09-interrupted-repeat.feature:31 | OFFB-9/AC2 | "Only the two still VALID or SUSPENDED are revoked" is inferred from the count. | Use the existing step `only the VALID and SUSPENDED credentials of P were revoked`. |
| SR-29 | minor | under-assertion | offb-09-interrupted-repeat.feature:181 | OFFB-9/AC12 | "No account is touched" is not checked. | Users and Roles got no update. Onboarding was not called. |
| SR-30 | minor | under-assertion | offb-11-record.feature:50 | OFFB-11/AC4 | The log step matches "403" or "409" anywhere in the line (a UUID or a timestamp will do). "No attempt created" cannot be seen (S7). | Match the status as a JSON member. Mark the criterion partly covered. |
| SR-31 | minor | under-assertion | offb-11-record.feature:176 | OFFB-11/AC15, Q108 | Only member names are searched, not their values. disabledUserIds and participant are not checked. | Compare every member value with the log line. |
| SR-32 | minor | under-assertion | offb-11-record.feature:10 | OFFB-11/AC1 | participant.id and participant.status are not checked, only that the member exists. | participant.id is P, status OFFBOARDED. |
| SR-33 | minor | under-assertion | offb-10-tier1-accounts.feature:104 | OFFB-10/AC8 | The read of U1 (getUserById) is not checked. | A GET of U1 was sent. |
| SR-34 | minor | under-assertion | offb-26-forced-confirm.feature:72 (confirm a CONFIRMED request again) | OFFB-26/AC4 | "Nothing runs" is not checked. | Note the time, then "nothing was checked or changed for P". |
| SR-35 | minor | under-assertion | offb-25-forced-request.feature:101 (expired request) | OFFB-25/AC6, D112 | After the 409 only "nothing changed" is checked, not "nothing checked". The D112 case "409 also before the job has run" is not isolated. | Use "nothing was checked or changed". Note the job case in COVERAGE.md. |
| SR-36 | minor | under-assertion | ui/offb-19-result.feature:155 | OFFB-19/AC18 | Does not check that the other advice text is absent ("only"). | Assert that the other text is absent. |
| SR-37 | minor | under-assertion | ui/offb-19-result.feature:146 | OFFB-19/AC17 | "No call before I confirm" is not checked. | Add that step. |
| SR-38 | minor | under-assertion | ui/offb-18-start-offboarding.feature:99 | OFFB-18/AC10 | The leave-confirmation text is not checked. | Check its text key. |
| SR-39 | minor | under-assertion | ui/offb-19-result.feature:76 (403, 404, 500, 503) | OFFB-19/AC10 | The 404 behaviour (P gone from the list; from the detail page, closing goes to the list) is hidden behind a generic step. | Give 404 its own Then lines. |
| SR-40 | minor | proof that cannot work | offb-07-not-possible.feature:44 (TLS handshake fails) | OFFB-7/AC4, AC9 | The untrusted certificate is also unbound to P, so a build without TLS trust fails the D104 check anyway. "TLS failure not retried" is unobservable (nginx is not journaled). | Mark it partly covered, or bind that certificate's credentialId to P. |
| SR-41 | minor | fragile | all journal checks via `requests_since`; offb-07-not-possible.feature:158 | D103, OFFB-7/AC10 | WireMock `loggedDate` (container clock) is compared with host `time.time()`. Clock drift can drop calls or break the 2 s parallelism check. | Use a reference from the same journal, or allow a margin for drift. |
| SR-42 | minor | fragile | offb-07-not-possible.feature:53 and the AC7 outlines (`breaker_closed`) | OFFB-7/AC5 | The warm-up loop never asserts that the breaker closed. The scenarios can sleep 61 s but are not tagged `@slow`. | Assert after the loop. Tag them `@slow`. |
| SR-43 | minor | fragile | offb-04-lock.feature:10, :22, :69 | OFFB-4/AC1, AC2, AC5 | The second call goes 1 s after the first, assuming the lock is already held. On a cold instance it may not be. | Wait until the agent journal shows the first call arrived. |
| SR-44 | minor | fragile | offb-04-lock.feature:80 (under 120 s after a crash) | OFFB-4/AC6 | `wait_ready` allows 180 s. A slow restart makes a correct build answer 201. | Assert under about 110 s before the call, with a clear setup error otherwise. |
| SR-45 | minor | fragile | offb-09-interrupted-repeat.feature:168; offb-11-record.feature:183 | AD-24, OFFB-11/AC16 | The attempt-id lookup from the PATCH reason does not poll. A slower but correct build fails. | Poll the journal for about 20 s. |
| SR-46 | minor | fragile | "no EmailNotification" steps: offb-12-email.feature:28, :43; offb-10-tier1-accounts.feature:36; offb-09-interrupted-repeat.feature:168 | E105 | `read_notifications` stops after 4 s of silence and returns [] when there is no topic metadata. It can miss messages. | Read up to the end offsets. Fail when the topic cannot be read. |
| SR-47 | minor | fragile | offb-12-email.feature:20 | OFFB-12/AC2 | The 201 must say QUEUED, but the relay runs every 2 s, so a correct build may answer SENT. | Accept QUEUED or SENT, then poll for SENT (owner question 7). |
| SR-48 | minor | fragile | load/locustfile.py:68-75 | Q101 | 10ad0001- mappings are removed only at quit, so hundreds pile up and slow the stub. | Remove them at the end of each cycle. |
| SR-49 | minor | traceability | COVERAGE.md, OFFB-3/AC9 | OFFB-3/AC9 | "Start entry closed as void" is not observable, yet the criterion is listed as fully covered. | Mark it partly covered. |
| SR-50 | minor | traceability | offb-01-offboard-passing.feature:96 `@OWA-API8` | OFFB-1/AC7 | API8 is security misconfiguration, not token forwarding. | Use the token rule, or drop the tag. |
| SR-51 | minor | traceability | offb-02-role.feature:50; offb-04-lock.feature:105, :113; offb-12-email.feature:100, :117 (`@wip`) | OFFB-2/AC5, OFFB-4/AC8, AC9, OFFB-12/AC8, AC11 | The placeholder bodies contradict their criteria or would pass trivially if `@wip` were removed. | Use a pending step that fails. |
| SR-52 | minor | traceability | offb-05-contract-check.feature:10 `@D108`; :18, :27 `@D109` | D108, D109 | These scenarios do not exercise D108 or D109. | Move `@D108` to the 404 row (SR-26). Drop `@D109`. |
| SR-53 | minor | traceability | offb-06-resource-descriptions.feature:42 | OFFB-6/AC5 | Sets participantRoles directly, the same as AC4. The attribute mapping is stub-side. | Mark it partly covered (D102). |
| SR-54 | minor | traceability | COVERAGE.md, OFFB-11/AC15 and AC11 notes | OFFB-11 | The AC15 note describes a check the scenario does not make. The AC11 `@wip` reason belongs to another criterion. | Correct both notes. |
| SR-55 | minor | traceability | COVERAGE.md, OFFB-11/AC14 | OFFB-11/AC14 | Clearing the outbox after SENT is unobservable, yet the criterion is listed as fully covered. | Mark it partly covered. |
| SR-56 | minor | traceability | offb-26-forced-confirm.feature:8 and :27 | OFFB-26/AC1 | :8 uses another Given (agent SUSPENDED) and expects revokedCredentials 2, where AC1 says 1. :27 has the AC1 Given but checks little. | Move the full checks into :27, or note the fixture change. |
| SR-57 | minor | traceability | offb-09-interrupted-repeat.feature:8 `@D105`; offb-11-record.feature:182 `@E103` | D105, E103 | The tags do not match what is checked. | Drop them. |
| SR-58 | minor | traceability | ui/offb-19-result.feature:6-9 vs :46 and :147 | OFFB-19/AC6, AC17 | The Background opens the dialog for an ACTIVE P, then AC6 and AC17 treat P as OFFBOARDING. | Move AC6 and AC17 out of this Background. |
| SR-59 | minor | gap | offb-26-forced-confirm.feature:126 | OFFB-26/AC7 | Only OFFBOARDED is tested, not OFFBOARDING. | Outline with both. |
| SR-60 | minor | gap | offb-25-forced-request.feature:149, :162; offb-26-forced-confirm.feature:146 | OFFB-25/AC8, OFFB-26/AC9 | No log-line check, and no invalid-token case. | Add one of each. |
| SR-61 | minor | gap | offb-25-forced-request.feature:23 | OFFB-25/AC2, V1 | Reasons of 20 and 2000 characters are not shown to be accepted. | Outline with accepted bounds. |
| SR-62 | minor | gap | ui/offb-20-27-status-forced.feature:118, :138, :169 | OFFB-27/AC2, AC4, AC7 | Not covered: Cancel without a call; Cancel request and Close in review; 409 on a cancellation. | Add them. |
| SR-63 | minor | gap | ui/offb-20-27-status-forced.feature:104, :129 | OFFB-27/AC1, AC3 | "Next to Close" and "no marker in the list" (U18) are not checked. | Add both. |
| SR-64 | minor | gap | ui/offb-20-27-status-forced.feature:87 | OFFB-20/AC10 | The dialog close and reload cases are missing. | Outline over the detail page, dialog close and reload. |
| SR-65 | minor | gap | ui/offb-19-result.feature:112, :126 | OFFB-19/AC14, AC15 | Not covered: another problem type with a known status; a failed connection. | Add rows. |
| SR-66 | minor | gap | offb-11-record.feature:115, :199 | OFFB-11/AC9, AC17 | 406 is checked only on status and type. AC17 tests only 403, twice. | Add AC17 rows for 400, 401, 404 and 406. |
| SR-67 | minor | gap | offb-10-tier1-accounts.feature:8 | OFFB-10/AC1, I13 | "Pass my user id for the record" is not checked and COVERAGE.md gives no reason. | Note it as not observable until decided (owner question 6). |

## Questions for the decisions

1. **OFFB-9/AC6 and section 6:** How does the Identity Provider answer a PATCH REVOKED on a credential that is already revoked: 200 (accepted, no change) or 409? If it is 200, how does the service know not to count it?
2. **OFFB-4/AC8, AC9 (E108):** May tests use `docker pause` on BACKEND_CONTAINER? Without it, an attempt cannot be made to outlive its lock.
3. **OFFB-2/AC4 and AC5 (E101):** Can the realm add a client that issues correctly signed tokens with another audience, and a user who holds IATTR_M only as a client role?
4. **E103 and D104:** Does each agent host get its own certificate and credentialId? Are agents and the per-agent breaker keyed by tier2Fqdn or by credentialId?
5. **E103:** Should the stack add a reachable host outside `.example` and a journaled endpoint behind agent-private.example? Or are OFFB-7/AC12, AC14 and the TLS part of AC4 and AC9 recorded as not verifiable black box?
6. **OFFB-10/AC1 (I13):** In what field or header is the operator's user id passed to Users and Roles?
7. **OFFB-12:** Must the 201 answer always show QUEUED, or may it show SENT? Is the body format fixed (paragraph separator, wrapping)?
8. **D112:** Is the expiry wall-clock time in the GA time zone across a DST change? When does a request made on a Saturday or Sunday expire?
9. **Q101 and Q102:** Does the 5 rps include the setup off-boarding of the forced cycle?

## Answers of the test writer (45b)

SR-01: fixed. The load test now paces per request: 8 users in three fixed groups give 5 rps with 1 off-boarding per second. I assumed the forced-cycle setup counts as an off-boarding (owner question 9). The achieved rates go into load.json and are checked against Q102.
SR-02: fixed. The list rows check Revoke plus a disabled Suspend/Re-activate control with the reason, readable on hover and keyboard focus. Renew is checked on the detail page only (D111).
SR-03: fixed. Before the load starts, the 10ad0000- mappings and their agent mappings get a 100 ms delay (restored afterwards), 1,000 attempts are seeded, and the agent and credential counts are recorded in load.json.
SR-04: fixed in part. I added a @slow scenario with a realm-signed token used after it expires. A realm-signed token with a wrong audience or issuer cannot be made under E101, so COVERAGE.md marks this criterion partly covered.
SR-05: fixed. Added a journal check that P is read after the PUT OFFBOARDING and before the first credential PATCH.
SR-06: fixed. The answer must now come between 29 and 32 seconds.
SR-07: rejected, because E103 gives no reachable alias outside .example; COVERAGE.md marks OFFB-7/AC14 partly covered.
SR-08: rejected, because E103 points agent-private.example at an internal container that is not journaled; COVERAGE.md marks OFFB-7/AC12 partly covered.
SR-09: fixed. Following ARCHITECTURE section 6 ("is accepted and changes nothing"), the stub now answers 200 with the credential already REVOKED since an earlier date.
SR-10: rejected, because E103 decides that one server certificate covers all agent hosts, and the check calls https://{tier2Fqdn} for each agent. A build that merges agents by credentialId would skip a host the decision says to call.
SR-11: fixed. The breaker step is now in the Backgrounds of offb-01 to offb-04. It probes first and waits only when the breaker is open.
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
SR-22: fixed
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
SR-34: fixed
SR-35: fixed
SR-36: fixed
SR-37: fixed
SR-38: fixed
SR-39: fixed
SR-40: fixed (marked partly covered)
SR-41: fixed. Journal times are now converted to the host clock with a measured offset.
SR-42: fixed
SR-43: fixed for AC1 and AC5. For AC2, rejected, because both calls are meant to arrive at the same moment, so there is nothing to wait for.
SR-44: fixed
SR-45: fixed
SR-46: fixed
SR-47: fixed
SR-48: fixed
SR-49: fixed
SR-50: fixed
SR-51: fixed
SR-52: fixed
SR-53: fixed
SR-54: fixed
SR-55: fixed
SR-56: fixed
SR-57: fixed
SR-58: fixed
SR-59: fixed
SR-60: fixed
SR-61: fixed
SR-62: fixed
SR-63: fixed
SR-64: fixed
SR-65: fixed
SR-66: fixed
SR-67: fixed

Dry run (`./run.sh dry-run`): 17 features, 301 scenarios with outline rows expanded (234 written), 2417 steps, 0 undefined, 0 failed. Every scenario still has a criterion or decision tag. There are no em-dashes or en-dashes in `work/`. Nothing has been run against a live stack yet.
