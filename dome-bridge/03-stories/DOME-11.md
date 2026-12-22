# DOME-11: [API] Federation Manager records the onboarding decision of DOME
- Status: Draft
- Type: Story
- Created: 2026-12-19
- Source: step 3 of the dome-bridge process

## Description and acceptance criteria

**As a** Federation Manager,  
**I want** to record the decision DOME took on our onboarding request,  
**so that** Simpl-Open knows whether the data space may publish in DOME.

Traces to: DOME-R13, BP-DOME.07, I5, recordOnboardingDecision

### How

POST /domeBridge/v1/onboarding/decision with If-Match. DOME takes the decision in its own portal; the Federation Manager records it (A5). A clarification is answered from Simpl-Open with a correction or extra documents (DOME-R13, DOME-19).

### Notes

- *Step 2, A5:* recorded by hand until DOME offers an API for the decision.
- *Step 1, Q14:* the Bridge prepares the correction; the Federation Manager sends it to DOME.

Priority: P2

Independent test: with an onboarding in state REQUESTED, POST /domeBridge/v1/onboarding/decision with APPROVED answers 200 with state APPROVED.

Acceptance Criteria:

**AC1 (main)**  
Traces to: DOME-R13, recordOnboardingDecision  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state REQUESTED and version 1  
**When** I send POST /domeBridge/v1/onboarding/decision with decision APPROVED and If-Match "1"  
**Then** I receive 200 OK with state APPROVED and version 2

**AC2 (main)**  
Traces to: DOME-R13, recordOnboardingDecision  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state REQUESTED and version 1  
**When** I send POST /domeBridge/v1/onboarding/decision with decision REJECTED and If-Match "1"  
**Then** I receive 200 OK with state REJECTED

**AC3 (main)**  
Traces to: DOME-R13, recordOnboardingDecision  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED  
**When** I send POST /domeBridge/v1/onboarding/decision with decision APPROVED and its current If-Match  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

**AC4 (corner)**  
Traces to: recordOnboardingDecision  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state REQUESTED and version 2  
**When** I send POST /domeBridge/v1/onboarding/decision with decision APPROVED and If-Match "1"  
**Then** I receive 412 Precondition Failed with problem type urn:problem-type:simpl:domeBridge:versionMismatch

**AC5 (corner)**  
Traces to: recordOnboardingDecision  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state REQUESTED  
**When** I send POST /domeBridge/v1/onboarding/decision with decision MAYBE and its current If-Match  
**Then** I receive 400 Bad Request with a problem body whose invalidParams names decision

**AC6 (main)**  
Traces to: DOME-R13, recordOnboardingDecision  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state REQUESTED and version 1  
**When** I send POST /domeBridge/v1/onboarding/decision with decision CLARIFICATION_REQUESTED and If-Match "1"  
**Then** I receive 200 OK with state CLARIFICATION_REQUESTED and version 2

**AC7 (main)**  
Traces to: DOME-R13, recordOnboardingDecision  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CLARIFICATION_REQUESTED and version 2  
**When** I send POST /domeBridge/v1/onboarding/decision with decision APPROVED and If-Match "2"  
**Then** I receive 200 OK with state APPROVED and version 3

**AC8 (corner)**  
Traces to: DOME-R13, recordOnboardingDecision  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CLARIFICATION_REQUESTED and version 2  
**When** I send POST /domeBridge/v1/onboarding/decision with decision CLARIFICATION_REQUESTED and If-Match "2"  
**Then** I receive 200 OK with state CLARIFICATION_REQUESTED and version 3

**AC9 (main)**  
Traces to: DOME-R13, recordOnboardingDecision  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state REQUESTED and version 1  
**When** I send POST /domeBridge/v1/onboarding/decision with decision REJECTED, note Missing legal entity and If-Match "1"  
**Then** I receive 200 OK with decisionNote Missing legal entity

**AC10 (corner)**  
Traces to: recordOnboardingDecision  
**Given** I am authenticated with the Federation Manager role  
**And** the data space has no onboarding  
**When** I send POST /domeBridge/v1/onboarding/decision with decision APPROVED and If-Match "1"  
**Then** I receive 404 Not Found

**AC11 (corner)**  
Traces to: DOME-R23, recordOnboardingDecision  
**Given** I am authenticated without the Federation Manager role  
**And** the onboarding has state REQUESTED  
**When** I send POST /domeBridge/v1/onboarding/decision with decision APPROVED and the current If-Match  
**Then** I receive 403 Forbidden  
**And** the onboarding still has state REQUESTED

**AC12 (corner)**  
Traces to: recordOnboardingDecision  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state REQUESTED  
**When** I send POST /domeBridge/v1/onboarding/decision with decision APPROVED without If-Match  
**Then** I receive 428 Precondition Required with problem type urn:problem-type:simpl:domeBridge:versionRequired

**AC13 (corner)**  
Traces to: DOME-R23, getOnboarding  
**Given** I am authenticated without the Federation Manager role  
**And** the onboarding has state REQUESTED  
**When** I send GET /domeBridge/v1/onboarding  
**Then** I receive 403 Forbidden  
**And** the onboarding still has state REQUESTED
