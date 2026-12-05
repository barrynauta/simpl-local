# Business process review: offboarding (step 22b)

Proportionate review in the main session (RUN-JOURNAL.md). BP-OB was validated by the requirements and ArchiMate reviewers (simpl-offboarding/validation/RL.md, AM.md): order, hand-overs and failure exits, with the parallel checks drawn after M19.

## Summary

3 findings: 1 major, 2 minor (`bp-findings.json`). No blocker.

| Id | Severity | Rule | In short |
|---|---|---|---|
| B-001 | major | FLOW | 3 working days: time zone and holidays not said |
| B-002 | minor | BP-03 | OFFB-13 and OFFB-20 link to the outcome, not a step |
| B-003 | minor | FLOW | Step order 05, 08, 09, 06, 07 is the flow, not a gap |

## Flow table

| Step | Party | Input | Output | Hand-over | Failure outcome | State before, after | Findings |
|---|---|---|---|---|---|---|---|
| BP-OB.01 | GA operator | participant, reason | attempt started | to the Offboarding service (I1) | 400, 401, 403, 404, 409: no attempt | ACTIVE or OFFBOARDING | none |
| BP-OB.02 | Offboarding service | agents of the participant | ACTIVE_CONTRACTS outcome | to each Contract Manager (I10) | FAILED or NOT_POSSIBLE: BP-OB.04 | ACTIVE | F-007 |
| BP-OB.03 | Offboarding service | participant roles | ACTIVE_RESOURCE_DESCRIPTIONS outcome | to the Catalogue (I8) | FAILED or NOT_POSSIBLE: BP-OB.04 | ACTIVE | none |
| BP-OB.04 | GA operator | stopped attempt | failed checks shown | none | end: nothing changed | ACTIVE | none |
| BP-OB.05 | Offboarding service | passed checks | credentials revoked, accounts disabled | to the Identity Provider (I4 to I6), Onboarding (I14), Users and Roles (I13) | INTERRUPTED: repeat | ACTIVE to OFFBOARDING to OFFBOARDED | F-002 |
| BP-OB.08 | GA operator | stopped attempt with only NOT_POSSIBLE | forced request PENDING | none | 409 when not allowed | ACTIVE | B-001 |
| BP-OB.09 | second GA operator | pending request | checks again, then BP-OB.05 with FORCED | to the Offboarding service (I15) | FAILED: stop; lapse after 3 working days | ACTIVE to OFFBOARDED | B-001 |
| BP-OB.06 | Offboarding service | Offboarded participant | EmailNotification on Kafka | to the Notification Service (I12) | NO_ADDRESS: operator told | OFFBOARDED | F-004 |
| BP-OB.07 | Participant | e-mail | notice received | none | not visible to the service (m35) | OFFBOARDED | none |

## 22a triage in numbers

9 of 9 steps covered by criteria that reach an operation. 2 findings (BA-001, BA-002): both real and intended (B-002).
