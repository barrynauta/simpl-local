# DOME-18: [API] Federation Manager withdraws a pending onboarding request
- Status: Draft
- Type: Story
- Created: 2026-12-21
- Source: step 3 of the dome-bridge process

## Description and acceptance criteria

**As a** Federation Manager,  
**I want** to withdraw an onboarding request that DOME has not yet decided,  
**so that** a wrong or outdated request does not stay open in DOME.

Traces to: DOME-R12, DOME-R23, BP-DOME.06, I5, withdrawOnboardingRequest

### How

POST /domeBridge/v1/onboarding/withdrawal with If-Match. Allowed in states REQUESTED and CLARIFICATION_REQUESTED. After the withdrawal a new request is allowed (DOME-10).

### Notes

- *Step 1, V9:* the business owner decided on 21 Dec 2026 that the Federation Manager can withdraw a pending request.
- *Step 1, Q14:* the Federation Manager tells DOME of the withdrawal through the channel DOME gives.

Priority: P2

Independent test: with an onboarding in state REQUESTED at version 1, POST /domeBridge/v1/onboarding/withdrawal with If-Match "1" answers 200 with state WITHDRAWN.

Acceptance Criteria:

**AC1 (main)**  
Traces to: DOME-R12, withdrawOnboardingRequest  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state REQUESTED and version 1  
**When** I send POST /domeBridge/v1/onboarding/withdrawal with If-Match "1"  
**Then** I receive 200 OK with state WITHDRAWN and version 2

**AC2 (main)**  
Traces to: DOME-R12, withdrawOnboardingRequest  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CLARIFICATION_REQUESTED and version 2  
**When** I send POST /domeBridge/v1/onboarding/withdrawal with If-Match "2"  
**Then** I receive 200 OK with state WITHDRAWN and version 3

**AC3 (main)**  
Traces to: DOME-R12, withdrawOnboardingRequest  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state APPROVED  
**When** I send POST /domeBridge/v1/onboarding/withdrawal with the current If-Match  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState  
**And** the onboarding still has state APPROVED

**AC4 (corner)**  
Traces to: DOME-R23, withdrawOnboardingRequest  
**Given** I am authenticated without the Federation Manager role  
**And** the onboarding has state REQUESTED  
**When** I send POST /domeBridge/v1/onboarding/withdrawal with the current If-Match  
**Then** I receive 403 Forbidden  
**And** the onboarding still has state REQUESTED

**AC5 (corner)**  
Traces to: withdrawOnboardingRequest  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state REQUESTED and version 2  
**When** I send POST /domeBridge/v1/onboarding/withdrawal with If-Match "1"  
**Then** I receive 412 Precondition Failed with problem type urn:problem-type:simpl:domeBridge:versionMismatch

**AC6 (corner)**  
Traces to: withdrawOnboardingRequest  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state REQUESTED  
**When** I send POST /domeBridge/v1/onboarding/withdrawal without If-Match  
**Then** I receive 428 Precondition Required with problem type urn:problem-type:simpl:domeBridge:versionRequired

**AC7 (corner)**  
Traces to: DOME-R12, withdrawOnboardingRequest  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state REQUESTED and version 1  
**And** I withdrew the request  
**When** I send POST /domeBridge/v1/onboarding with displayName Energy Data Space  
**Then** I receive 201 Created with state REQUESTED
