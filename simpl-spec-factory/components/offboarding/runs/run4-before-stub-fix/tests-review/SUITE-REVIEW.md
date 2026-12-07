# Suite review

## 1. In short

I reviewed 235 scenarios or outlines: 188 API scenarios in features 01 to 12, and 47 UI scenarios in feature 13 that are Gherkin only. I read every feature file. I read the step code behind the risky checks: forced requests, retries, ordering, the e-mail text, the test clock and the host pool. I did not run the suite. I read `COVERAGE.md` and checked it against every acceptance criterion of the built stories.

Findings: 1 blocker, 3 major, 8 minor (12 in total). By kind:

| Kind | Count |
|---|---|
| Misreading | 1 |
| Fragile | 3 |
| Under-assertion | 5 |
| Proof that cannot work | 1 |
| Traceability | 2 |
| Gap | 1 |

I checked the e-mail scenarios against E121. The stack values are the "Example Health Data Space" ones, so the suite is correct there and I raised no finding.

Coverage is complete. Every live criterion of the built stories has a tag, except OFFB-11/AC16 and OFFB-12/AC8. `COVERAGE.md` gives a sound reason for both.

## 2. Findings

| Id | Sev | Kind | Scenario | Decision or criterion | What is wrong | What it should check instead |
|---|---|---|---|---|---|---|
| SR-01 | blocker | Misreading | `11_forced_requests.feature:69`, "The governance authority cannot be forced" | OFFB-3/AC3, OFFB-25/AC4, D132 | The scenario marks P as the governance authority first. Then the setup step "the first attempt of P was stopped…" off-boards P. A correct build answers that call 409 invalidState (OFFB-3/AC3, also tested in `02:30`). The setup step asserts 201 with result STOPPED (`forced.py:62-69`), so every correct build fails before the real check. | Run the first attempt while P is an ordinary participant. Then mark P as authority (republish the stub). Then request the forced off-boarding and expect 409 invalidState. |
| SR-02 | major | Fragile | `08_locking.feature:95`, "A lock left by a crashed backend still holds within 120 seconds"; also the 125 s variant at `08:70` | OFFB-4/AC6, AC4 | The scenario passes only if the kill, the restart and the next call finish within 120 s of the lock being taken. A correct build with a slow start fails. `COVERAGE.md` admits this. | Measure the time from the call that held the lock. Skip or retry the scenario when more than about 100 s have passed. Alternatively read the restart time first and assert only when it fits the window. |
| SR-03 | major | Fragile | `04_unavailable_checks.feature:38`, "A host whose circuit breaker is open…"; `participants.py:342` | D126, E107, E112 | The scenario counts five failures, then expects the next call within the 60 s open period. It also reuses a host. If the 4 extra participants and the final call take more than 60 s in total, the breaker has closed and a correct build calls the host. The steps do not check elapsed time. | Assert that the final call came within about 50 s of the fifth failure. Otherwise fail with "setup too slow", not a product failure. |
| SR-04 | major | Under-assertion | `12_operations.feature:75`, "SIGTERM ends the container… end entry"; `faults.py:532` | Q107, D125 | If the call was cut off, the proof is "offboarding_job_items_total{job=recovery} > 0 after restart". Recovery of any other orphan attempt satisfies it. A build that leaves this attempt open can pass. | Check that this attempt has an end entry. Use a participant-specific read, or require the recovery counter to rise by exactly 1 over a baseline taken just after the restart. Better: use a call that is certain to finish and read its attempt. |
| SR-05 | minor | Under-assertion | `01:73` and `12:39`, "A refused call raises the refused-call counter"; `faults.py:384` | D113, D139 | The step sums two metric names and only checks that the sum rose. D113 says the counter rises "for its operation and status". A rise from an unrelated refusal passes. | Read the sample with the labels (operation, status 403 or 401, or reason) before and after. Assert that this label set rose by 1. |
| SR-06 | minor | Under-assertion | `12:47`, "The correlation id and the trace id reach every neighbour call" | D127, D139 | D127 also requires X-Correlation-Id on agent calls and the Kafka header `correlationId`. D139 requires `traceparent` as a Kafka header. The scenario checks the correlation id only on Identity Provider calls. It checks the trace id on Identity Provider and contract manager calls. Catalogue, Onboarding and Users and Roles calls, and the Kafka headers, are not checked. | Also check the correlation id on the agent call, and both headers on the published notice. |
| SR-07 | minor | Under-assertion | `12:15` and `12:26`, metrics scenarios | D139, Q108 | Checks only that the metric names appear as strings, and that "COMPLETED" appears somewhere in the output. Tags and labels (operation, status, job) are not verified. The `retention` job in D139 has no check. | Assert at least one sample with the label `result="COMPLETED"` on `offboarding_attempts_total`. Add `retention` to the job outline, or record the reason in `COVERAGE.md`. |
| SR-08 | minor | Fragile | `10_email.feature:49`, "Kafka is down…" | Q107, C13 (at least once) | "Exactly one e-mail notice" after a Kafka outage. The decisions allow at least once (C13, Q107). A relay that retried before Kafka answered may legitimately publish twice. `10:80` correctly uses "at least one". | Use "at least one notice, all with the same attempt id and eventId". |
| SR-09 | minor | Traceability | `10_email.feature:100`, date in Brussels | D122, E117, U16 | Tagged `@D122` (token clock skew), which this scenario does not test. | Tag with `@E117`, `@E120` and the U16 decision. Remove `@D122`. |
| SR-10 | minor | Traceability | `13_ui.feature` lines 39, 51, 57, 78 and 10 more | the tags `@negative` and `@slow` | `@@negative` and `@@slow` (double @, 14 times) are not read as tags. The tests are skipped anyway, but step 60 will lose the filters. | Fix the typo. |
| SR-11 | minor | Gap | UI scenarios 13 (47 scenarios) | D129 | D129 says the UI counts in the verdict, and its details are fixed: reason visible on hover and on keyboard focus, `statuses=` URL parameter, 401 Close leads to Keycloak. None of the 47 scenarios can run (no step definitions). The steps are vague, such as "I see the completed text". There is no decision tag on the UI scenarios. `COVERAGE.md` explains step 60, which is a reason, but the verdict cannot use them until step 60 delivers. | Tag the UI scenarios with the D129 and U-decisions. Make the Then lines name the `texts.json` keys. Record in `COVERAGE.md` that the UI verdict is empty until step 60. |
| SR-12 | minor | Under-assertion | `04:95`, `04:112` and `04:38` | D126, E107 | No scenario proves that a 4xx or 404 answer does not count as a breaker failure, which D126 fixes. A build that opens the breaker on 404 passes. The retry step wording says "at most 3" but demands exactly 3, which is the correct reading of OFFB-7/AC9. | Add one scenario with 5 hosts answering 404 and a sixth call that is still made. Fix the step wording. |

Observations:
- `06:124` (OFFB-9/AC9) puts P in OFFBOARDING with no recorded attempt. D132 and OFFB-9/AC12 then make the service run the checks. The scenario still passes, because P passes every check, but its setup does not match the story's Given. This is minor and I did not give it an id.
- `06:193` says "closed as INTERRUPTED" but only checks the absence of a notice and the stub status.

## 3. Questions for the decisions

1. **Refused-call metric name.** D113 names `offboarding_refused_requests_total` with labels operation and status. D139 names `offboarding_refused_calls_total` with tag reason. D139 does not say it replaces D113. The suite accepts both. Which names and labels must a build expose?
2. **Agent order for the 20-agent limit.** OFFB-5/AC13 fixes "the order of the agent list", but the list is the Identity Provider stub's. Is the order of `agents[]` in the getParticipant answer the one the service must use?
3. **List state before the expiry job runs.** D112 says a confirmation after `expiresAt` answers 409 before the job has run. It does not say whether the list shows the request as PENDING or EXPIRED in that gap. The scenario waits for the job (26 s) so it is safe, but a stricter test is impossible.
4. **Breaker failure window.** E107 gives 5 failures and 60 s open. It does not say whether the 5 must be consecutive or inside a time window. SR-03 depends on it.
5. **Restart time against the lock.** Is there a promised maximum restart time for the backend in the stack? OFFB-4/AC6 cannot be tested reliably without one.

## Answers of the test writer (45b)

All 12 findings are handled: 11 fixed and SR-04 only partly fixed. The dry run reports 0 undefined steps and 0 ambiguous steps. I did not run the scenarios against the stack, so none of the fixes has been run.

- SR-01: fixed. The first attempt now runs while P is an ordinary participant, then a new step `P becomes the governance authority` republishes the stub. The forced request then expects 409 invalidState (OFFB-3/AC3, OFFB-25/AC4).
- SR-02: fixed. A guard step skips the scenario when more than 100 s have passed since call A held the lock. This is for the AC6 scenario only. The 125 s AC4 variant needs no guard, because a later call is safe once the lock has expired.
- SR-03: fixed. The breaker scenario skips with "setup too slow" when more than 50 s have passed since the fifth failure.
- SR-04: partly fixed. When the call finished with 201, the scenario reads that attempt, which is a participant-specific proof. When the call was cut off, I only check that the recovery counter rose above a baseline taken at the start of that check. That counter can still count recovery of an earlier orphan attempt. Nothing in the black-box API lets a client identify a cut-off attempt (the same reason as OFFB-11/AC16), so I accept that residual weakness under Q107/D125.
- SR-05: fixed. The counter is read by `operation` and `status` labels (D113). Samples with no such label still count, because D139 names a second metric with only a `reason` label.
- SR-06: fixed. The correlation-id scenario now also checks:
  - the correlation id on agent, Catalogue and Onboarding calls;
  - the Kafka headers `correlationId` and `traceparent` on the published notice.

  Users and Roles calls are not checked for the correlation id (they are covered only through the stub journals elsewhere).
- SR-07: fixed. The metrics checks now look for labelled samples (`result="COMPLETED"`, `operation="offboardParticipant"`), and the retention job is added to the job examples.
- SR-08: fixed. The Kafka-outage scenario now expects at least one notice, all with the same attempt id (C13, Q107). It does not check that `eventId` is identical across copies.
- SR-09: fixed. The date scenario is tagged `@E117 @E120 @E121` instead of `@D122`. I did not add a U16 tag, because the suite only uses D, E and Q decision tags.
- SR-10: fixed. The `@@` typos in `13_ui.feature` are corrected.
- SR-11: fixed in part.
  - Every UI scenario now carries `@D129`.
  - The feature description records that the UI verdict is empty until step 60, and `COVERAGE.md` says the same.
  - I did not rewrite the Then lines to name `texts.json` keys, because each line would then need its own binding, which belongs to step 60.
- SR-12: fixed. A new scenario has five breaker failures answered with 404 and a sixth call that must still be made (D126). The retry step wording now says "exactly 3", matching OFFB-7/AC9.

The two observations from the review are not changed. OFFB-9/AC9 still puts P in OFFBOARDING with no recorded attempt, and OFFB-9/AC11 still only checks the absence of a notice and the stub status.

**Dry run:** 13 features, 304 scenarios (outline rows expanded), 1898 steps, 0 undefined, 0 failed, exit code 0.
