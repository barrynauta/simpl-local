# Suite review

## 1. In short

I reviewed 281 scenarios in 17 feature files, including every outline row. I read all features, the key steps and the decisions, and I checked the stories behind the doubtful scenarios. I did not run anything. I did not read the 15_ui steps beyond the feature text.

| Severity | Count |
|---|---|
| blocker | 0 |
| major | 5 |
| minor | 7 |

Findings by kind:
- Over-assertion: 3
- Under-assertion: 3
- Gaps: 2
- Fragile: 1
- Traceability: 2
- Misreading: 1

Most scenarios match their decisions. The suite is careful about order, tokens, retries and the journal. I found no scenario where a build that follows the decisions must fail.

## 2. Findings

| Id | Severity | Kind | Scenario | Decision or criterion | What is wrong | What it should check instead |
|---|---|---|---|---|---|---|
| SR-01 | major | Gap | `15_ui.feature` (all 47 `@ui` scenarios) | D102, OFFB-18 to OFFB-20, OFFB-27 | The UI is built and its criteria are live. The scenarios are the acceptance text copied into step lines, with `[ui]` steps that are skipped. A broken UI build passes. Several steps join three cases in one line, for example "empty, shorter than 20 or only spaces". | Real browser steps, or a stated cut with an owner question. Split the combined cases. |
| SR-02 | major | Over-assertion | `14_forced_confirm.feature:27`, requester cannot confirm | OFFB-26/AC2, A30 | The scenario demands "no neighbour stub received any call". The criterion says only "no check is called, P stays ACTIVE, no attempt". AC7 shows the confirm path reads P. A correct build that reads P before the same-operator check fails here. | Allow the read of P. Forbid checks, status changes, credential calls and a new attempt. |
| SR-03 | major | Over-assertion | `14_forced_confirm.feature:165`, 406 on confirmation (also `03_refusals.feature:42`, 406 on offboard) | OFFB-26/AC12 ("nothing runs"), OFFB-3/AC5 ("nothing is checked or changed") | Both end with "no neighbour stub received any call". The criteria do not say whether reading P is allowed. The order of the Accept check against the participant read is not fixed. | "No check and no change". Allow the read of P. |
| SR-04 | major | Misreading | `04_lock.feature:96` and `:103` (`@wip`, OFFB-4/AC8 and AC9), and COVERAGE.md lines 48, 49, 240, 241, 309 | D118 | D118 retires OFFB-4/AC8 and AC9 as not verifiable black box. COVERAGE.md lists them as live criteria with a `@wip` reason and a question to the owners. The scenario bodies are dummies ("answer status is 409"). | Remove them from the live list and cite D118. Delete the dummy scenarios or tag them as retired. Drop owner question 2. |
| SR-05 | major | Under-assertion | `05_contract_check.feature:133`, only the first 20 agents are asked | OFFB-5/AC13 | The criterion gives every agent a 0/0 answer. The Given sets no answers, so each agent falls back to the default 404. NOT_POSSIBLE then holds even if the build asks all 21 agents. Only the "others were not called" step separates the cases. | Give all 21 agents 0/0 answers, so NOT_POSSIBLE can come only from the limit. |
| SR-06 | minor | Gap | `07_unperformable_checks.feature:56` | OFFB-7/AC6, AC9 | The title says "502, 503 or 504". The examples hold only 503 and 504. | Add 502. |
| SR-07 | minor | Traceability | `13_forced_request.feature:104`, "listed, filtered by state, newest first" | OFFB-25/AC6; yaml line 422 ("newest first") | The title claims newest first, but no step checks it. A step for it exists and is not used here. A second request cannot exist while one is PENDING, so the order needs a CANCELLED or EXPIRED request plus a new one. | Create two requests in sequence, list without a filter, and check the order. Or drop the claim from the title. |
| SR-08 | minor | Under-assertion | `03_refusals.feature:42`, `:88` (AC4 `03` scenario for non-UUID) | OFFB-3/AC4, AC12 | AC4 says "the Identity Provider is not called". The non-UUID scenario does not check that. AC12 "no attempt is recorded" is unchecked. | Add "no neighbour stub received any call" to AC4. Accept that "no attempt" has no black-box proof, as COVERAGE.md says for AC9. |
| SR-09 | minor | Gap | `02_access.feature:66`, OFFB-2/AC5 `@wip` | OFFB-2/AC5, E101 | No test user holds IATTR_M only as a client role. The scenario would call the usual operator1 and expect 403, which is wrong as written. It is `@wip`, so it is skipped. | Add a user or a client to E101 in the decisions. Until then, do not run it. |
| SR-10 | minor | Fragile | `13_forced_request.feature:5` and `steps.py:1113` (`expected_expiry`) | D112, A36, OFFB-25/AC1 | The test recomputes the expiry from the actual request date. That matches AC22 (Thursday 00:00) and DST. The branch taken depends on the weekday the suite runs. Weekend and summer-time rules are never run on fixed dates (AC22, AC23 are `@wip`). | Accept and document. Also unit-check `expected_expiry` offline against the AC22 and AC23 values. |
| SR-11 | minor | Traceability | `11_records.feature` (AC4 outline, tag `@D101`) and `16_cross_cutting.feature:47` ("Unexpected answers never carry a stack trace") | OFFB-11/AC4; API-46 | The AC4 outline carries a decision tag that does not match what it proves. The stack-trace scenario sends a 400 with `reason: 5`, so no unexpected error occurs. | Fix the tag and the title. |
| SR-12 | minor | Over-assertion | `steps.py`, "the answer is a problem of type…" | D4 form | The step fails if the problem `detail` contains the word "Exception". A correct build can use that word in a message such as "Unexpected exception while reading the participant". | Check for a stack trace shape (`\tat `, `Traceback`) only. |

## 3. Questions for the decisions

1. **A36 and AC22.** "Counts from the next Monday at 00:00" and "third working day" give Thursday 00:00 in AC22. A reader could also take Wednesday 00:00. AC22 states Thursday. A decision line would remove the doubt, and the suite follows AC22.
2. **Reading P before other checks.** The decisions do not say whether the confirm and the Accept check read P before the same-operator check or the 406. SR-02 and SR-03 depend on the answer.
3. **Client-role IATTR_M (OFFB-2/AC5).** E101 needs a test user or client whose token holds IATTR_M only as a client role.
4. **UI scope (D102).** UI criteria are live, but D109 to D111 say nothing about how the build is judged for the UI. Should the UI be judged by browser tests, or left out of this verdict?
5. **Stateful credential stub.** E113 says only the participant status is kept. The suite also keeps credential state (VALID to SUSPENDED to REVOKED) in the stub. This is needed for AC3 and AC5 (reads of VALID then SUSPENDED). Add it to E113.
6. **PostgreSQL container name.** No container name for the store is in `build.yaml`. OFFB-11/AC18 stays `@wip` until the name is given.

## Answers of the test writer (45b)

SR-01: rejected, because step 40 sets the UI scope: `@ui` scenarios are Gherkin, and the browser steps follow in step 60. COVERAGE.md says this. The review's own question 4 (D109 to D111 say nothing on how the UI is judged) shows the build verdict has no UI browser rule. The `[ui]` steps stay skipped.
SR-02: fixed. The "requester cannot confirm" scenario now ends with "no neighbour stub received any call except the read of P".
SR-03: fixed. The 406 scenarios on confirmation and on offboard now allow the read of P. Checks and changes stay forbidden.
SR-04: fixed. I removed the two dummy OFFB-4 AC8 and AC9 scenarios. COVERAGE.md now lists both as retired by D118 and no longer asks owners a question about them.
SR-05: fixed. A new step gives all 21 agents a 0/0 answer, so NOT_POSSIBLE can come only from the 20-agent limit.
SR-06: fixed. I added 502 to the examples.
SR-07: fixed. I added a scenario that creates a cancelled request and then a new one, lists without a filter, and checks newest first.
SR-08: fixed. The non-UUID scenario now checks that no neighbour stub was called. "No attempt recorded" for AC12 still has no black-box proof, as COVERAGE.md says.
SR-09: no change. The scenario stays `@wip` until E101 has a client-role user. COVERAGE.md already lists the question.
SR-10: fixed. COVERAGE.md now says `expected_expiry` was unit-checked offline against the A36 examples (Saturday, summer time, Friday). Those dates are not run as scenarios.
SR-11: fixed. I removed the wrong `@D101` tag from the AC4 outline. I retitled the stack-trace scenario "A refused call never carries a stack trace or internal host name".
SR-12: fixed. The problem step now checks only for the `Traceback` and `\tat ` shapes. It no longer fails on the word "Exception".

**Dry run:** `behave --dry-run` parses 281 scenario instances and 1723 steps. It found no undefined steps and no em-dashes or en-dashes. Features 02 and 16 are still counted as "failed" (cosmetic).

**Not run:** I did not run the new and changed scenarios against a live system.
