# Operator patch, 20 Dec 2026 (after the run)

Barry asked to fix the test bug of REPORT.md section 3, reseal the suite and rerun. Only the suite changed; the
build is untouched and no agent ran. The 4 fixed scenarios (6 with the outline rows) passed against the live
stack before the reseal.

| Where | What | Source | Kind | Taken over by |
|---|---|---|---|---|
| tests/work/features/steps/establishment.py `step_validation` | when the scenario names no reason, a REJECTED or FAILED result must carry a rejectionReason; only SUCCESS must have none (was: no reason for every result, so the 4 scenarios stopped before their real checks) | D16, D21 | test bug | none |

## Result after the patch (20 Dec 2026, 10:57)

Suite resealed, then suite, rerun, store-down and verify again; no agent ran. GOOD ENOUGH, factory plus operator:
575 of 576 scenarios pass, 128 of 129 criteria with a scenario (99.2 %), 0 fuzz server errors.

1 failure, unstable: "A failing connector notification is retried three times and undoes nothing" (SIMPL-19829,
D41, D64) passed in the first suite run and failed in the rerun. **Build bug against D64**, the same as run 7 F1.
In the rerun the scenario before it failed its NEGOTIATION_TERMINATED notifications (09:41:31) and opened the
background breaker towards the connector; at 09:41:45 the build gave up OFFER_CREATED with "(breaker open)
failed after all retries" before 4 real tries. D64 says a try refused by an open breaker is not a retry. Whether
it shows depends on scenario order. Needs a build fix, not a suite fix.
