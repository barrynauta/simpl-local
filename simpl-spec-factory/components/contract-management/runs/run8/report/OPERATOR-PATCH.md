# Operator patch, 20 Dec 2026 (after the run)

Barry asked to fix the test bug of REPORT.md section 3, reseal the suite and rerun. Only the suite changed; the
build is untouched and no agent ran. The 4 fixed scenarios (6 with the outline rows) passed against the live
stack before the reseal.

| Where | What | Source | Kind | Taken over by |
|---|---|---|---|---|
| tests/work/features/steps/establishment.py `step_validation` | when the scenario names no reason, a REJECTED or FAILED result must carry a rejectionReason; only SUCCESS must have none (was: no reason for every result, so the 4 scenarios stopped before their real checks) | D16, D21 | test bug | none |
| tests/work/features/steps/common.py `step_connector_quiet`, features/offer_creation.feature | the connector retry scenario first waits until no earlier connector notification is still retried (connector OK, journal quiet for BREAKER_OPEN + 2 s) and the background breaker is closed; a leftover failing task of an earlier scenario took the half-open probes, so 4 tries did not fit in ESTABLISHMENT_TIMEOUT | D64, D62, E9 | test bug (isolation) | none |

## Result after the patch (20 Dec 2026, 10:57)

Suite resealed, then suite, rerun, store-down and verify again; no agent ran. GOOD ENOUGH, factory plus operator:
575 of 576 scenarios pass, 128 of 129 criteria with a scenario (99.2 %), 0 fuzz server errors.

1 failure, unstable: "A failing connector notification is retried three times and undoes nothing" (SIMPL-19829,
D41, D64) passed in the first suite run and failed in the rerun. First read as a build bug against D64; that was
wrong (see the second patch below).

## Second patch (20 Dec 2026, 12:30)

The build follows D64: a try refused by the open breaker is not counted (TaskWorker `waitForBreaker` waits 1 s) and
the task gives up only at ESTABLISHMENT_TIMEOUT. The stub journal of the failing negotiation shows 3 OFFER_CREATED
tries and then NEGOTIATION_TERMINATED from the 30 s establishment timeout. The scenario before it in the rerun left
a failing connector notification that kept the shared background breaker open: one half-open probe per 5 s for
all tasks together, so 4 tries with the 1, 2 and 4 s back-off did not fit in 30 s. Test isolation, plus spec gap 10
of REPORT.md (is PT30S long enough with breaker delays). Fixed in the suite (second row above); suite resealed.

The first rerun after the second patch is void: the stubs container (128 MB limit, call journal in memory) was
killed for memory at 12:39 after 16 hours and three suite runs without a restart, and every later scenario failed
(336 of 576). Stubs restarted, same steps run again.

## Result after the second patch (20 Dec 2026, 13:41)

GOOD ENOUGH, factory plus operator: 576 of 576 scenarios pass, 129 of 129 criteria with a scenario (100 %),
0 unstable, 0 fuzz server errors. Build untouched, no agent ran.
