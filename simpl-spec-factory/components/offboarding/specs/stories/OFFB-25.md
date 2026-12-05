# OFFB-25: [API] Governance Authority requests a forced off-boarding when a check could not be performed
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: simpl-offboarding/04-acceptance-criteria/OFFB-25.md at commit e9fc2ce7 (step 3 story with its step 4 criteria); criteria markup converted for the spec factory on 5 Dec 2026, words unchanged

## Description and acceptance criteria

**As a**

Governance Authority Representative with role IATTR_M

**I want** to

via API (POST /v1/participants/{participantId}/forcedOffboardingRequests), with a mandatory reason, ask for a forced off-boarding of an Active participant whose latest attempt stopped only because a check could not be performed (NOT_POSSIBLE, no FAILED check); the request is recorded as PENDING for a second operator, expires after 3 working days, can be listed (GET, filter states) and can be cancelled by any operator with IATTR_M; nothing is checked or changed yet

**So that**

a participant that blocks its own off-boarding by not answering (a dormant participant, credentials from before the agent migration, an agent left behind) can still be removed, in a recorded way, without one person deciding alone.

Note: four eyes and a mandatory reason are decision 3; who may confirm (F1), which stops may be forced (F2), the 3 working days (F3) are in step 2 QUESTIONS.md, accepted 4 Dec 2026. A request is refused with 409 invalidState when the participant is not Active, is the governance authority, or its latest attempt did not stop on NOT_POSSIBLE only; with 409 resourceInUse when a request is already pending or an attempt is running.

Traces to: OB-R08, OB-R13, OB-R16, BP-OB.08, AD-20, I15, createForcedOffboardingRequest, listForcedOffboardingRequests, cancelForcedOffboardingRequest

Acceptance Criteria:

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
