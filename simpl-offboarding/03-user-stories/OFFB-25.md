# OFFB-25: [API] Governance Authority requests a forced off-boarding when a check could not be performed
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories), added after the validation (decision 3, 4 Dec 2026)

## Description and acceptance criteria

**As a**

Governance Authority Representative with role IATTR_M

**I want** to

via API (POST /v1/participants/{participantId}/forcedOffboardingRequests), with a mandatory reason, ask for a forced off-boarding of an Active participant whose latest attempt stopped only because a check could not be performed (NOT_POSSIBLE, no FAILED check); the request is recorded as PENDING for a second operator, expires after 3 working days, can be listed (GET, filter states) and can be cancelled by any operator with IATTR_M; nothing is checked or changed yet

**So that**

a participant that blocks its own off-boarding by not answering (a dormant participant, credentials from before the agent migration, an agent left behind) can still be removed, in a recorded way, without one person deciding alone.

Note: four eyes and a mandatory reason are decision 3; who may confirm (F1), which stops may be forced (F2), the 3 working days (F3) are in step 2 QUESTIONS.md, accepted 4 Dec 2026. A request is refused with 409 invalidState when the participant is not Active, is the governance authority, or its latest attempt did not stop on NOT_POSSIBLE only; with 409 resourceInUse when a request is already pending or an attempt is running.

Note (factory run 1, A29, A36, C31, 5 Dec 2026): an unknown participant answers 404 resourceNotFound on the list too, never an empty list (A29). The expiry is the request's local time of day on the third working day after the request, in the time zone of the governance authority agent; a request on a Saturday or Sunday counts from the next Monday at 00:00; a change of summer time keeps the local time of day; public holidays are not counted until the governance authority gives a list (A36, AC22, AC23). AC10 to AC21 check the 404, 406, 500 and 503 answers of the three operations (C31); the 500 criteria are covered by the service's own tests only (A35).

Traces to: OB-R08, OB-R13, OB-R16, BP-OB.08, AD-20, I15, createForcedOffboardingRequest, listForcedOffboardingRequests, cancelForcedOffboardingRequest

Acceptance criteria: to be written in step 4.
