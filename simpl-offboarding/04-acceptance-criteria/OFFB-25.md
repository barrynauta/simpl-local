# OFFB-25: [API] Governance Authority requests a forced off-boarding when a check could not be performed
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories), added after the validation (decision 3, 4 Dec 2026)

## Description and acceptance criteria

**As a** Governance Authority Representative (role IATTR_M),  
**I want** to request a forced off-boarding, with a reason, when a check could not be done,  
**so that** a participant that blocks its own off-boarding by not answering can still be removed, on record and never by one person alone.

Traces to: OB-R08, OB-R13, OB-R16, BP-OB.08, AD-20, I15, createForcedOffboardingRequest, listForcedOffboardingRequests, cancelForcedOffboardingRequest

### How

Via API (POST /v1/participants/{participantId}/forcedOffboardingRequests), with a mandatory reason, ask for a forced off-boarding of an Active participant whose latest attempt stopped only because a check could not be performed (NOT_POSSIBLE, no FAILED check); the request is recorded as PENDING for a second operator, expires after 3 working days, can be listed (GET, filter states) and can be cancelled by any operator with IATTR_M; nothing is checked or changed yet.

### Notes

- four eyes and a mandatory reason are decision 3; who may confirm (F1), which stops may be forced (F2), the 3 working days (F3) are in step 2 QUESTIONS.md, accepted 4 Dec 2026. A request is refused with 409 invalidState when the participant is not Active, is the governance authority, or its latest attempt did not stop on NOT_POSSIBLE only; with 409 resourceInUse when a request is already pending or an attempt is running.
- *Factory run 1, A29, A36, C31, 5 Dec 2026:* an unknown participant answers 404 resourceNotFound on the list too, never an empty list (A29). The expiry is the request's local time of day on the third working day after the request, in the time zone of the governance authority agent; a request on a Saturday or Sunday counts from the next Monday at 00:00; a change of summer time keeps the local time of day; public holidays are not counted until the governance authority gives a list (A36, AC22, AC23). AC10 to AC21 check the 404, 406, 500 and 503 answers of the three operations (C31); the 500 criteria are covered by the service's own tests only (A35).

## Acceptance criteria

**AC1 (main)**  
Traces to: OB-R16, BP-OB.08, AD-20, createForcedOffboardingRequest, F2, F3, decision 3  
**Given** I am operator O1, an authenticated user with role IATTR_M  
**And** participant P is ACTIVE and its latest attempt A ended STOPPED with ACTIVE_CONTRACTS NOT_POSSIBLE and ACTIVE_RESOURCE_DESCRIPTIONS NOT_APPLICABLE  
**When** I invoke POST /v1/participants/{participantId}/forcedOffboardingRequests for P with a reason of at least 20 characters  
**Then** I receive a 201 Created response with a Location header and a ForcedOffboardingRequest with state PENDING, requestedBy O1, basedOnOffboardingId A, my reason, and expiresAt 3 working days (Monday to Friday) after requestedAt  
**And** P stays ACTIVE, no credential and no account changes, and no Contract Manager or Catalogue is called

**AC2 (main)**  
Traces to: OB-R16, AD-20, createForcedOffboardingRequest, decision 3  
**Given** participant P can be forced as in AC1  
**When** I invoke POST /v1/participants/{participantId}/forcedOffboardingRequests for P without reason, with a reason shorter than 20 characters, with a reason of spaces only, or with a reason longer than 2000 characters  
**Then** I receive a 400 Bad Request response with problem type urn:problem-type:simpl:offboarding:invalidInput  
**And** no request is recorded

**AC3 (main)**  
Traces to: OB-R02, OB-R16, AD-20, createForcedOffboardingRequest, F2  
**Given** participant P is ACTIVE and its latest attempt ended STOPPED with at least one FAILED check, or P has no attempt yet  
**When** I invoke POST /v1/participants/{participantId}/forcedOffboardingRequests for P with a valid reason  
**Then** I receive a 409 Conflict response with problem type urn:problem-type:simpl:offboarding:invalidState  
**And** no request is recorded, because a check that found something active is never overridden

**AC4 (main)**  
Traces to: OB-R15, OB-R16, AD-17, AD-20, createForcedOffboardingRequest  
**Given** participant P has status OFFBOARDING or OFFBOARDED, or is the governance authority (isAuthority true)  
**When** I invoke POST /v1/participants/{participantId}/forcedOffboardingRequests for P with a valid reason  
**Then** I receive a 409 Conflict response with problem type urn:problem-type:simpl:offboarding:invalidState and no request is recorded

**AC5 (corner)**  
Traces to: AD-16, AD-20, createForcedOffboardingRequest  
**Given** a forced request for participant P is already PENDING, or an off-boarding attempt for P is running  
**When** I invoke POST /v1/participants/{participantId}/forcedOffboardingRequests for P with a valid reason  
**Then** I receive a 409 Conflict response with problem type urn:problem-type:simpl:offboarding:resourceInUse and no second request is recorded

**AC6 (main)**  
Traces to: OB-R16, AD-20, listForcedOffboardingRequests, F3  
**Given** operator O1 recorded forced request R for participant P  
**When** I invoke GET /v1/participants/{participantId}/forcedOffboardingRequests?states=PENDING for P within 3 working days  
**Then** I receive a 200 OK response whose items hold R with state PENDING  
**And** once 3 working days have passed without a confirmation, R is listed with state EXPIRED, it is no longer returned for states=PENDING, and confirming it gives 409 invalidState

**AC7 (main)**  
Traces to: OB-R16, AD-20, cancelForcedOffboardingRequest, F1  
**Given** forced request R for participant P is PENDING  
**When** its requester O1, or another user with role IATTR_M, invokes POST /v1/participants/{participantId}/forcedOffboardingRequests/{requestId}/cancellation for R  
**Then** the answer is 200 OK with state CANCELLED and cancelledBy the caller  
**And** a second cancellation, or a cancellation of a request that is CONFIRMED or EXPIRED, gives 409 Conflict with problem type urn:problem-type:simpl:offboarding:invalidState

**AC8 (corner)**  
Traces to: OB-R11, OB-R13, A19, createForcedOffboardingRequest, listForcedOffboardingRequests, cancelForcedOffboardingRequest  
**Given** a caller without role IATTR_M, or without a valid token  
**When** it invokes the creation, the list or the cancellation of a forced request  
**Then** it receives 403 Forbidden with problem type urn:problem-type:simpl:offboarding:accessDenied, or 401 Unauthorized with urn:problem-type:simpl:offboarding:authenticationRequired without a valid token  
**And** nothing is recorded or changed; the refusal is written to the log only, with a correlation id

**AC9 (corner)**  
Traces to: createForcedOffboardingRequest  
**Given** I am an authenticated user with role IATTR_M  
**When** I invoke POST /v1/participants/{participantId}/forcedOffboardingRequests with a body that is not sent as application/json  
**Then** I receive a 415 Unsupported Media Type response with problem type urn:problem-type:simpl:offboarding:unsupportedMediaType

**AC10 (corner)**  
Traces to: OB-R16, AD-20, createForcedOffboardingRequest, D5, C31  
**Given** I am an authenticated user with role IATTR_M, and no participant with the given participantId exists in the Identity Provider  
**When** I invoke POST /v1/participants/{participantId}/forcedOffboardingRequests with a valid reason  
**Then** I receive a 404 Not Found response with problem type urn:problem-type:simpl:offboarding:resourceNotFound in the D4 form (application/problem+json with exactly type, title, status, detail and instance), given after the participant read  
**And** nothing changes: no request is recorded

**AC11 (corner)**  
Traces to: OB-R16, AD-20, createForcedOffboardingRequest, D5, C31  
**Given** I am an authenticated user with role IATTR_M, and participant P is ACTIVE and can be forced as in AC1  
**When** I invoke POST /v1/participants/{participantId}/forcedOffboardingRequests for P with a valid reason with an Accept header that allows neither application/json nor application/problem+json  
**Then** I receive a 406 Not Acceptable response with problem type urn:problem-type:simpl:offboarding:notAcceptable in the D4 form (application/problem+json with exactly type, title, status, detail and instance)  
**And** nothing changes: no request is recorded

**AC12 (corner)**  
Traces to: OB-R16, AD-20, createForcedOffboardingRequest, D5, C31, A35  
**Given** I am an authenticated user with role IATTR_M, and an unexpected error occurs in the Offboarding service while it handles the call (covered by the service's own tests only, A35)  
**When** I invoke POST /v1/participants/{participantId}/forcedOffboardingRequests for P with a valid reason  
**Then** I receive a 500 Internal Server Error response with problem type urn:problem-type:simpl:offboarding:internalError in the D4 form (application/problem+json with exactly type, title, status, detail and instance), with no stack trace  
**And** nothing changes: no request is recorded

**AC13 (corner)**  
Traces to: OB-R16, AD-20, createForcedOffboardingRequest, D5, C31, OFFB-3  
**Given** I am an authenticated user with role IATTR_M, and the Identity Provider cannot be reached when the Offboarding service reads participant P  
**When** I invoke POST /v1/participants/{participantId}/forcedOffboardingRequests for P with a valid reason  
**Then** I receive a 503 Service Unavailable response with problem type urn:problem-type:simpl:offboarding:dependencyUnavailable in the D4 form (application/problem+json with exactly type, title, status, detail and instance)  
**And** nothing changes: no request is recorded

**AC14 (corner)**  
Traces to: OB-R16, AD-20, listForcedOffboardingRequests, D5, C31, A29  
**Given** I am an authenticated user with role IATTR_M, and no participant with the given participantId exists in the Identity Provider  
**When** I invoke GET /v1/participants/{participantId}/forcedOffboardingRequests  
**Then** I receive a 404 Not Found response with problem type urn:problem-type:simpl:offboarding:resourceNotFound in the D4 form (application/problem+json with exactly type, title, status, detail and instance), given after the participant read, never an empty list  
**And** nothing changes

**AC15 (corner)**  
Traces to: OB-R16, AD-20, listForcedOffboardingRequests, D5, C31  
**Given** I am an authenticated user with role IATTR_M, and participant P is ACTIVE  
**When** I invoke GET /v1/participants/{participantId}/forcedOffboardingRequests for P with an Accept header that allows neither application/json nor application/problem+json  
**Then** I receive a 406 Not Acceptable response with problem type urn:problem-type:simpl:offboarding:notAcceptable in the D4 form (application/problem+json with exactly type, title, status, detail and instance)  
**And** nothing changes

**AC16 (corner)**  
Traces to: OB-R16, AD-20, listForcedOffboardingRequests, D5, C31, A35  
**Given** I am an authenticated user with role IATTR_M, and an unexpected error occurs in the Offboarding service while it handles the call (covered by the service's own tests only, A35)  
**When** I invoke GET /v1/participants/{participantId}/forcedOffboardingRequests for P  
**Then** I receive a 500 Internal Server Error response with problem type urn:problem-type:simpl:offboarding:internalError in the D4 form (application/problem+json with exactly type, title, status, detail and instance), with no stack trace  
**And** nothing changes

**AC17 (corner)**  
Traces to: OB-R16, AD-20, listForcedOffboardingRequests, D5, C31, OFFB-3  
**Given** I am an authenticated user with role IATTR_M, and the Identity Provider cannot be reached when the Offboarding service reads participant P  
**When** I invoke GET /v1/participants/{participantId}/forcedOffboardingRequests for P  
**Then** I receive a 503 Service Unavailable response with problem type urn:problem-type:simpl:offboarding:dependencyUnavailable in the D4 form (application/problem+json with exactly type, title, status, detail and instance)  
**And** nothing changes

**AC18 (corner)**  
Traces to: OB-R16, AD-20, cancelForcedOffboardingRequest, D5, C31  
**Given** I am an authenticated user with role IATTR_M, and no participant with the given participantId exists, or participant P exists and has no forced request with the given requestId  
**When** I invoke POST /v1/participants/{participantId}/forcedOffboardingRequests/{requestId}/cancellation  
**Then** I receive a 404 Not Found response with problem type urn:problem-type:simpl:offboarding:resourceNotFound in the D4 form (application/problem+json with exactly type, title, status, detail and instance)  
**And** nothing changes

**AC19 (corner)**  
Traces to: OB-R16, AD-20, cancelForcedOffboardingRequest, D5, C31  
**Given** I am an authenticated user with role IATTR_M, and participant P is ACTIVE  
**When** I invoke POST /v1/participants/{participantId}/forcedOffboardingRequests/{requestId}/cancellation for a PENDING request R of P with an Accept header that allows neither application/json nor application/problem+json  
**Then** I receive a 406 Not Acceptable response with problem type urn:problem-type:simpl:offboarding:notAcceptable in the D4 form (application/problem+json with exactly type, title, status, detail and instance)  
**And** nothing changes: R stays PENDING

**AC20 (corner)**  
Traces to: OB-R16, AD-20, cancelForcedOffboardingRequest, D5, C31, A35  
**Given** I am an authenticated user with role IATTR_M, and an unexpected error occurs in the Offboarding service while it handles the call (covered by the service's own tests only, A35)  
**When** I invoke POST /v1/participants/{participantId}/forcedOffboardingRequests/{requestId}/cancellation for a PENDING request R of P  
**Then** I receive a 500 Internal Server Error response with problem type urn:problem-type:simpl:offboarding:internalError in the D4 form (application/problem+json with exactly type, title, status, detail and instance), with no stack trace  
**And** nothing changes: R stays PENDING

**AC21 (corner)**  
Traces to: OB-R16, AD-20, cancelForcedOffboardingRequest, D5, C31, OFFB-3  
**Given** I am an authenticated user with role IATTR_M, and the Identity Provider cannot be reached when the Offboarding service reads participant P  
**When** I invoke POST /v1/participants/{participantId}/forcedOffboardingRequests/{requestId}/cancellation for a PENDING request R of P  
**Then** I receive a 503 Service Unavailable response with problem type urn:problem-type:simpl:offboarding:dependencyUnavailable in the D4 form (application/problem+json with exactly type, title, status, detail and instance)  
**And** nothing changes: R stays PENDING

**AC22 (corner)**  
Traces to: OB-R16, AD-20, createForcedOffboardingRequest, F3, A36  
**Given** the governance authority agent runs in the time zone Europe/Brussels, and participant P can be forced as in AC1  
**When** operator O1 invokes POST /v1/participants/{participantId}/forcedOffboardingRequests for P with a valid reason on Saturday 5 December 2026 at 10:00 local time  
**Then** the request has expiresAt 2026-12-09T23:00:00Z, that is Thursday 10 December 2026 at 00:00 local time: the request counts from Monday 7 December at 00:00 and expires after three working days

**AC23 (corner)**  
Traces to: OB-R16, AD-20, createForcedOffboardingRequest, F3, A36  
**Given** the governance authority agent runs in the time zone Europe/Brussels, and participant P can be forced as in AC1  
**When** operator O1 invokes POST /v1/participants/{participantId}/forcedOffboardingRequests for P with a valid reason on Friday 23 October 2026 at 14:00 local time (2026-10-23T12:00:00Z, summer time)  
**Then** the request has expiresAt 2026-10-28T13:00:00Z, that is Wednesday 28 October 2026 at 14:00 local time (winter time): the local time of day is kept across the end of summer time on 25 October
