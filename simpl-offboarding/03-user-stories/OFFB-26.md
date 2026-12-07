# OFFB-26: [API] A second operator confirms a forced off-boarding, which then runs with result FORCED
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories), added after the validation (decision 3, 4 Dec 2026)

## Description and acceptance criteria

**As a**

Governance Authority Representative with role IATTR_M who did not make the request

**I want** to

via API (POST /v1/participants/{participantId}/forcedOffboardingRequests/{requestId}/confirmation), confirm a pending forced request; the Offboarding service refuses the requester (409 sameOperator), runs the checks again, stops when a check finds something active, and otherwise marks the participant Offboarding, suspends and revokes its credentials, disables its recorded Tier 1 accounts, sets it Offboarded and answers 201 with result FORCED, recording the request, the reason, the requester and me

**So that**

the forced off-boarding is always the decision of two people, never overrides a contract or publication that was actually found, and leaves the participant as closed as a normal off-boarding.

Note: the same effects as a COMPLETED off-boarding, e-mail included (F4, proposed). An error after the Offboarding mark gives INTERRUPTED; the ordinary repeat (OFFB-9) finishes it with COMPLETED, and the forced attempt keeps the record of the override.

Note (validation round 2, M5, m28): the forced attempt records the reason of the request as its reason (V1 proposed), and like every attempt it writes a start entry before the Offboarding mark (AD-24, V2 proposed); a repeat after an interrupted forced attempt skips the checks because the confirmed request is recorded.

Note (factory run 1, A30, C31, 5 Dec 2026): a request that is not PENDING answers 409 invalidState, also to its own requester, before the check of who confirms (A30, AC14). AC10 to AC13 check the 400, 404, 406 and 500 answers (C31); AC13 is covered by the service's own tests only (A35).

Traces to: OB-R05, OB-R13, OB-R16, BP-OB.09, BP-OB.05, AD-03, AD-20, AD-21, AD-23, I15, confirmForcedOffboardingRequest

Acceptance criteria: to be written in step 4.
