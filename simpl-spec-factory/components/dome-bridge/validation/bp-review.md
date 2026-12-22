# Business process review (step 22b): dome-bridge

Judged from the functional process file, the inventory and the 22a output. There were no step 30 decisions (`decisions/decisions.json` does not exist) and no 20b, 21b or 23b findings files at the time of this review, so no finding refers to them. The architecture files are not an input of this step, so a question below may already have an answer there.

## Summary

| Severity | Findings |
|---|---|
| blocker | 1 |
| major | 7 |
| minor | 3 |
| total | 11 |

The 5 findings with the most impact:

1. B-001: who puts the two DOME schemas into the Schema Manager is open.
2. B-002: the failure exit "offering unknown in DOME" has no defined behaviour.
3. B-003: a deactivation has no exit when DOME will not accept the withdrawals.
4. B-004: a deactivation whose replica stops has no takeover and cannot be restarted.
5. B-006: no party is named to put the DOME credentials into the secret store.

## Blockers

- B-001: Does the Bridge register the DOME schemas in the Schema Manager or read ones loaded by someone else, and who supplies their content?

## Flow table

FM = Federation Manager. SM = Schema Manager. No decision covers any step.

| Step | Party | Input | Output | Hand-over | Failure outcome | State before and after | Findings |
|---|---|---|---|---|---|---|---|
| BP-DOME.01 | FM | environment | configuration, version 1 | API to Bridge; Bridge and SM for the search schema | 422, 502 (nothing stored), 403 | none to enabled | B-001 |
| BP-DOME.02 | FM | new environment or removal, If-Match | new version or removed | API | 412, 428, 404 | enabled to enabled or none | |
| BP-DOME.03 | Consumer, through the Query Mapper Adapter | scope choice | scope offered or not | adapter reads GET /searchScope | 409 discoveryNotEnabled | no change | |
| BP-DOME.04 | Query Mapper Adapter, Bridge | search text and filters | DOME offerings | POST /searches, then DOME | 503 or 502; retry once, circuit breaker | no change | B-010 |
| BP-DOME.05 | Query Mapper Adapter | Bridge answer | separate DOME list | adapter side, outside this component | DOME part degraded | no change | |
| BP-DOME.06 | FM | profile and environment | request recorded | by hand to DOME | 409 invalidState; withdrawal possible | none, Rejected, Withdrawn or Deactivated to Requested; pending to Withdrawn | B-007 |
| BP-DOME.07 | DOME, FM | DOME answer, correction | recorded result | by hand, then POST /onboarding/decision | Rejected; 409, 412 | Requested or Clarification requested to Approved, Rejected or Clarification requested | |
| BP-DOME.08 | FM | secret reference | publication connection | secret store, SM, DOME token endpoint | 422, 502, 503, state unchanged | Approved to Connected | B-001, B-006 |
| BP-DOME.09 | FM | profile change, DOME answer | change pending, confirmed or refused | by hand to DOME | Refused, profile unchanged | Connected stays | |
| BP-DOME.10 | FM, Bridge | deactivation request | Deactivated, or Connected with the remaining offerings | 202, then GET /onboarding | back to Connected; withdrawn offerings stay withdrawn | Connected to Deactivating to Deactivated | B-003, B-004, B-005, B-008 |
| BP-DOME.11 | GA AI services, Bridge | AI service description | offering record | POST /offerings, then GET | 409, 422, FAILED after at most 3 retries | none to Publishing to Published or Failed | B-009 |
| BP-DOME.12 | GA AI services, Bridge | new version or withdrawal | aligned or retired offering | PUT or DELETE, then GET | FAILED with reason; record keeps the DOME id | Published to Aligning or Withdrawing to Published, Withdrawn or Failed | B-002, B-008 |

B-011 concerns the process text as a whole.

## 22a triage

| Code | Hits | Real | Harmless |
|---|---|---|---|
| BP-01 | 0 | 0 | 0 |
| BP-02 | 0 | 0 | 0 |
| BP-03 | 0 | 0 | 0 |
| BP-04 | 0 | 0 | 0 |

The script counts 12 of 12 steps as covered. Two notes on that count. BP-DOME.03 and BP-DOME.05 are covered only from the Bridge side: merging and showing the results belongs to the Query Mapper Adapter, whose stories are out of scope for this component. B-002 and B-005 are gaps inside covered steps, which a count per step does not show.
