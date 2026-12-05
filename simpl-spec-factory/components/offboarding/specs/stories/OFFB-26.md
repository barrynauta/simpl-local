# OFFB-26: [API] A second operator confirms a forced off-boarding, which then runs with result FORCED
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: simpl-offboarding/04-acceptance-criteria/OFFB-26.md at commit e9fc2ce7 (step 3 story with its step 4 criteria); criteria markup converted for the spec factory on 5 Dec 2026, words unchanged

## Description and acceptance criteria

**As a**

Governance Authority Representative with role IATTR_M who did not make the request

**I want** to

via API (POST /v1/participants/{participantId}/forcedOffboardingRequests/{requestId}/confirmation), confirm a pending forced request; the Offboarding service refuses the requester (409 sameOperator), runs the checks again, stops when a check finds something active, and otherwise marks the participant Offboarding, suspends and revokes its credentials, disables its recorded Tier 1 accounts, sets it Offboarded and answers 201 with result FORCED, recording the request, the reason, the requester and me

**So that**

the forced off-boarding is always the decision of two people, never overrides a contract or publication that was actually found, and leaves the participant as closed as a normal off-boarding.

Note: the same effects as a COMPLETED off-boarding, e-mail included (F4, proposed). An error after the Offboarding mark gives INTERRUPTED; the ordinary repeat (OFFB-9) finishes it with COMPLETED, and the forced attempt keeps the record of the override.

Note (validation round 2, M5, m28): the forced attempt records the reason of the request as its reason (V1 proposed), and like every attempt it writes a start entry before the Offboarding mark (AD-24, V2 proposed); a repeat after an interrupted forced attempt skips the checks because the confirmed request is recorded.

Traces to: OB-R05, OB-R13, OB-R16, BP-OB.09, BP-OB.05, AD-03, AD-20, AD-21, AD-23, I15, confirmForcedOffboardingRequest

Acceptance Criteria:

**AC1 (main)**
Traces to: OB-R05, OB-R13, OB-R16, BP-OB.09, AD-20, confirmForcedOffboardingRequest, F1, F4, decision 3, m28, V1
**Given** operator O1 recorded forced request R for participant P, which is PENDING
**And** the contract check of P is still NOT_POSSIBLE (its only agent does not answer), P is a consumer only, and P holds one VALID credential and one recorded Tier 1 user id U1
**When** I, operator O2, another user with role IATTR_M, invoke POST /v1/participants/{participantId}/forcedOffboardingRequests/{requestId}/confirmation for R
**Then** I receive a 201 Created response with an Offboarding body with result FORCED and participant.status OFFBOARDED
**And** requestedBy is O2, checks shows ACTIVE_CONTRACTS NOT_POSSIBLE and ACTIVE_RESOURCE_DESCRIPTIONS NOT_APPLICABLE
**And** forcedRequest holds id R, requestedBy O1, confirmedBy O2 and the reason of R, and reason of the attempt equals the reason of R
**And** revokedCredentials is 1, disabledUserIds is [U1] and notification is QUEUED
**And** R has state CONFIRMED with confirmedBy O2 and offboardingId the id of this attempt

**AC2 (main)**
Traces to: OB-R16, AD-20, confirmForcedOffboardingRequest, F1, decision 3
**Given** operator O1 recorded forced request R for participant P, which is PENDING
**When** O1 invokes POST /v1/participants/{participantId}/forcedOffboardingRequests/{requestId}/confirmation for R
**Then** O1 receives a 409 Conflict response with problem type urn:problem-type:simpl:offboarding:sameOperator
**And** nothing runs: no check is called, P stays ACTIVE, no attempt is recorded, and R stays PENDING

**AC3 (main)**
Traces to: OB-R02, OB-R04, AD-20, confirmForcedOffboardingRequest, F2
**Given** forced request R for participant P is PENDING, and since the request the Contract Manager of P reports 1 agreement
**When** operator O2 confirms R
**Then** O2 receives a 201 Created response with result STOPPED and ACTIVE_CONTRACTS FAILED with activeCount 1
**And** P stays ACTIVE and no credential or account changes
**And** R has state CONFIRMED and cannot be confirmed again

**AC4 (main)**
Traces to: OB-R16, AD-20, confirmForcedOffboardingRequest, F3
**Given** forced request R for participant P has state CANCELLED, EXPIRED or CONFIRMED
**When** operator O2 invokes POST /v1/participants/{participantId}/forcedOffboardingRequests/{requestId}/confirmation for R
**Then** O2 receives a 409 Conflict response with problem type urn:problem-type:simpl:offboarding:invalidState and nothing runs

**AC5 (main)**
Traces to: OB-R05, OB-R12, AD-03, AD-13, AD-23, confirmForcedOffboardingRequest, F4
**Given** operator O2 confirms a pending forced request for participant P and no check FAILED
**When** the forced off-boarding runs
**Then** the Offboarding service sets P to OFFBOARDING, suspends every VALID credential, revokes every VALID or SUSPENDED credential, disables the recorded Tier 1 accounts and sets P to OFFBOARDED, in that order, as for a COMPLETED attempt
**And** exactly one EmailNotification for P is published, as for a COMPLETED attempt

**AC6 (corner)**
Traces to: OB-R07, AD-04, AD-20, confirmForcedOffboardingRequest, offboardParticipant, decision 8
**Given** operator O2 confirms a pending forced request for participant P, and the Identity Provider answers 503 to one revocation
**When** the forced off-boarding ends
**Then** O2 receives a 201 Created response with result INTERRUPTED, participant.status OFFBOARDING, exact counts and forcedRequest set
**And** a later ordinary repeat (POST /v1/participants/{participantId}/offboardings) does not run the checks and ends COMPLETED
**And** reading the forced attempt still shows its forcedRequest

**AC7 (corner)**
Traces to: OB-R15, AD-20, confirmForcedOffboardingRequest
**Given** forced request R for participant P is PENDING, but P was set to OFFBOARDING or OFFBOARDED by another attempt in the meantime
**When** operator O2 confirms R
**Then** O2 receives a 409 Conflict response with problem type urn:problem-type:simpl:offboarding:invalidState and nothing runs

**AC8 (corner)**
Traces to: AD-16, AD-20, confirmForcedOffboardingRequest
**Given** forced request R for participant P is PENDING and an off-boarding attempt for P is running
**When** operator O2 confirms R
**Then** O2 receives a 409 Conflict response with problem type urn:problem-type:simpl:offboarding:resourceInUse and R stays PENDING

**AC9 (corner)**
Traces to: OB-R11, A19, confirmForcedOffboardingRequest
**Given** a caller without role IATTR_M, or without a valid token
**When** it invokes POST /v1/participants/{participantId}/forcedOffboardingRequests/{requestId}/confirmation
**Then** it receives 403 accessDenied or 401 authenticationRequired, nothing runs, no attempt is recorded, and the refusal is written to the log only
