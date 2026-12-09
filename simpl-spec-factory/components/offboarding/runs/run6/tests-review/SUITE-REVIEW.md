# Suite review

## 1. In short

I reviewed about 175 scenarios (outline rows counted once) in 16 feature files, the step library and `COVERAGE.md`. I could not run `behave --dry-run` because behave is not installed here. The 51 `@ui` scenarios are abstract and have no executable steps, so I judged them only by their tags.

| Severity | Count | Kinds |
|---|---|---|
| blocker | 3 | misreading 1, proof that cannot work 1, fragile 1 |
| major | 4 | misreading or ambiguity 1, under-assertion 1, gap 1, regression not run 1 |
| minor | 4 | traceability 1, gaps 2, regression wording 1 |

All three regression ids are present, tagged `@regression` and their `@REG-nnn`, and the steps still check what the register says. REG-001 is checked strongly: the step compares every member and limits fractions to 6 digits. REG-003 is only in a `@ui` scenario, so it does not run in `./run.sh api`.

The ACs are covered, with every uncovered one explained in COVERAGE.md and no AC tag mismatching its scenario.

## 2. Findings

| Id | Severity | Kind | Scenario | Decision or criterion | What is wrong | What it should check instead |
|---|---|---|---|---|---|---|
| SR-01 | blocker | misreading | `offb09_interrupted.feature:~127`, "150 credentials are read in pages of 100 ..." | D149, OFFB-9/AC10 | The step says "the VALID list read 2 times and the SUSPENDED list 1 times". D149 says 2 VALID reads and 2 SUSPENDED reads, because the SUSPENDED list holds 150 and is read until a short page. A correct build fails. | Assert SUSPENDED read 2 times. |
| SR-02 | blocker | proof that cannot work | `offb09_interrupted.feature:~170`, "after a crash with P already OFFBOARDED the recovery job writes COMPLETED, recovered true" (AC11); setup in `setup_steps.py:313` and `model.py:287` | OFFB-9/AC11, D125 | "Holds the status change to OFFBOARDED without answering" is a stub mapping with no state transition. The stub keeps P at OFFBOARDING. The recovery job reads P back as OFFBOARDING and correctly writes INTERRUPTED. A correct build fails. | Use the stub that applies the change at once and answers late (the "applied" variant), so P shows OFFBOARDED. |
| SR-03 | blocker | fragile | `offb12_email.feature` AC1, AC2, AC4, AC5, AC6, AC7, AC9, AC10, AC12 and `offb11_record.feature` AC14 ("P has the applicantEmail "legal@acme.example""); `journal_steps.py:477-511`, `ops.py:79` | OFFB-12/AC1, AC5, AC6, AC7, AC9 | The step sets the same literal address in every scenario. `_mails` reads the whole Kafka topic from the beginning and filters only by `to`. "Exactly one EmailNotification for P" and "every copy carries the attempt id" count mails from earlier scenarios and earlier runs, so they fail from the second use on. | Match on the id of the attempt or participant (reference line), or use a unique address per P, or start the read at the offset taken at the start of the scenario. |
| SR-04 | major | misreading or ambiguity | `offb26_forced_confirm.feature:5`, "a second operator confirms ... FORCED"; also AC6 ("the attempt has a forcedRequest") | D156, OFFB-26/AC1 | D156 says the confirmation answer has "no extra forcedRequest member". The scenario asserts `forcedRequest` holds the id, requester and confirmer. The schema declares `forcedRequest`, and AC1 requires it. A build that follows D156 literally fails. | Decide what D156 means (see Q1). Until then check only that the confirmation body equals the read body. |
| SR-05 | major | under-assertion | `offb03_refusals.feature` AC2 ("no EmailNotification ... within 3 seconds"); `offb08` AC2, `offb10` AC3, `offb12` AC3, `offb12` AC7 (5 seconds) | OFFB-3/AC2, OFFB-8/AC2, OFFB-12/AC3, AC7 | E107 sets the outbox relay interval at PT5S. A wrong build that writes a notice can publish it after the 3 or 5 second window, so it passes. | Wait at least relay interval plus a margin (15 s), or check the outbox state. |
| SR-06 | major | gap | none (`COVERAGE.md` says "stub has no switch") | D136 | D136 is not covered. The stub already has per-credential reads (`READ_CRED`), and OFFB-9/AC6 uses them. | Add a scenario where the read before a revocation fails every time: no PATCH REVOKED for it, INTERRUPTED, repeat completes. |
| SR-07 | major | regression not run | `regression.feature:98` (REG-003) | REG-003, NFR-10, D129 | It is the only REG-003 scenario and is tagged `@ui`. `./run.sh api` skips it, and the UI steps raise NotImplementedError. A repeat of the bug cannot show up in this suite's run. | Keep it, but state in the report that REG-003 is only checked in the browser run. |
| SR-08 | minor | traceability | `offb09_interrupted.feature` AC7 ("another operator repeats") tagged `@D129` | D129 | D129 is "The UI counts in the build verdict". The scenario has nothing to do with it. | Drop the tag, or tag @D148 or the proper decision. |
| SR-09 | minor | gap | none | D126, D147, D139, D140 | Only the open breaker is tested. The 5-failure count, the `traceparent` sent to neighbours and the event id are not tested. The journal could show `traceparent` and the 5-failure count. | Add scenarios, or give a reason in `COVERAGE.md`. |
| SR-10 | minor | tags | `offb01_complete.feature` AC1, `offb12_email.feature` AC2 tagged `@D156` | D156 | The tag is weakly related (the confirmation body). | Tag only the scenarios that compare the answer and the read. |
| SR-11 | minor | regression wording | `regression.feature` REG-002, second scenario | REG-002 | Setup is split into "the calls go to the lock-test backend" plus a plain background start. The register has "... in the background on the lock-test backend". Behaviour is the same. | Fine, but note it in COVERAGE.md. |

## 3. Questions for the decisions

1. **D156 versus OFFB-26/AC1 and AC6.** Does the confirmation answer carry `forcedRequest`? The schema declares the member and the AC needs it, but D156 says "no extra forcedRequest member". The decision should say whether it means "no member beyond the schema" or "no `forcedRequest` at all".
2. **D136.** It says the credential counts as "failedCredentials". The schema has only `failedRevocations`. State which member rises.
3. **D149 and D153.** Does "until a page comes back short" mean a read of a full last page needs a further read? With 100 SUSPENDED the read count differs. Fix the count rule.
4. **Negative checks on e-mail.** State how long a test must wait to prove "no notice" given the PT5S relay interval (E107).

## Answers of the test writer (45b)

SR-01: fixed. The 150-credential scenario now asserts 2 VALID reads and 2 SUSPENDED reads, as D149 says.
SR-02: fixed. The OFFB-9/AC11 crash scenario now uses the stub that applies the OFFBOARDED change at once and answers 60 s later. P reads back as OFFBOARDED, so the recovery job writes COMPLETED.
SR-03: fixed. The `applicantEmail` step now gives each participant its own address (the given one with the participant id added), so mails from earlier scenarios and runs on the topic are not counted. The OFFB-11/AC14 body check now looks for "legal-" instead of the fixed address.
SR-04: rejected, because D156 forbids only members the Offboarding schema does not declare. `offboarding-v1.yaml` declares `forcedRequest`, and OFFB-26/AC1 and AC6 require it. The scenarios stay, and the OFFB-26 scenarios that compare the confirmation answer with the read still hold.
SR-05: fixed. Every "no EmailNotification ... within 3 or 5 seconds" check, and the OFFB-12/AC7 "exactly one" check, now waits 15 s (three relay intervals, E107). The "exactly one" step also waits 12 s after the first mail so a second notice would show.
SR-06: fixed. There is a new D136 scenario in `offb09_interrupted.feature`. The read of one credential fails every time: it is not revoked, the attempt ends INTERRUPTED, and a repeat completes. I added a stub switch and two steps for it. The scenario assumes a failed read counts in `failedRevocations`, because the schema has no `failedCredentials`. That assumption is noted in `COVERAGE.md`.
SR-07: rejected as a suite change, because the report asked only for a statement. REG-003 stays a `@ui` scenario, so `./run.sh api` skips it. It is checked only in the browser run, and `COVERAGE.md` now says so.
SR-08: fixed. I dropped the `@D129` tag from OFFB-9/AC7.
SR-09: fixed by reason, not by scenarios. `COVERAGE.md` now explains why only the open breaker is tested for D126 and D147, and why D139 (trace context) and D140 (event id) are not checked.
SR-10: fixed. I removed `@D156` from OFFB-1/AC1 and OFFB-12/AC2.
SR-11: fixed. `COVERAGE.md` now notes the split setup of the second REG-002 scenario.

Questions 1 to 4 of the review are for the decision owners. I made no change for them beyond the assumptions above.

Dry-run: all 2109 steps in 303 scenarios (outlines expanded) resolve, with none undefined or ambiguous. Behave still lists `x_cross_cutting.feature` as failed without naming a scenario, as before. `tools/check_stubs.py` reports "contract validation: ok". A grep of every file for em-dashes and en-dashes found none.
