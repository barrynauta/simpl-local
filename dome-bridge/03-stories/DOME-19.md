# DOME-19: [API] Federation Manager prepares the answer to a clarification request of DOME
- Status: Draft
- Type: Story
- Created: 2026-12-21
- Source: step 3 of the dome-bridge process

## Description and acceptance criteria

**As a** Federation Manager,  
**I want** to prepare a correction or additional information for an onboarding request that DOME asked to clarify,  
**so that** I can send DOME a complete answer from Simpl-Open.

Traces to: DOME-R13, DOME-R23, BP-DOME.07, I5, prepareOnboardingCorrection

### How

POST /domeBridge/v1/onboarding/correction with a message and references to documents. Allowed in state CLARIFICATION_REQUESTED. The Bridge returns the prepared correction; it does not call DOME. The Federation Manager sends it through the channel DOME gives (Q14).

Priority: P2

Independent test: with an onboarding in state CLARIFICATION_REQUESTED, POST /domeBridge/v1/onboarding/correction with a message answers 200 with the prepared correction.

Acceptance Criteria:

**AC1 (main)**  
Traces to: DOME-R13, prepareOnboardingCorrection  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CLARIFICATION_REQUESTED and version 2  
**When** I send POST /domeBridge/v1/onboarding/correction with message Our contact point is support@energy-space.example  
**Then** I receive 200 OK with the message and onboardingVersion 2  
**And** no call reaches DOME

**AC2 (main)**  
Traces to: DOME-R13, prepareOnboardingCorrection  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state APPROVED  
**When** I send POST /domeBridge/v1/onboarding/correction with message Our contact point is support@energy-space.example  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

**AC3 (corner)**  
Traces to: DOME-R23, prepareOnboardingCorrection  
**Given** I am authenticated without the Federation Manager role  
**And** the onboarding has state CLARIFICATION_REQUESTED  
**When** I send POST /domeBridge/v1/onboarding/correction with message Our contact point is support@energy-space.example  
**Then** I receive 403 Forbidden

**AC4 (corner)**  
Traces to: prepareOnboardingCorrection  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CLARIFICATION_REQUESTED  
**When** I send POST /domeBridge/v1/onboarding/correction with an empty body  
**Then** I receive 400 Bad Request with a problem body whose invalidParams names message

**AC5 (corner)**  
Traces to: prepareOnboardingCorrection  
**Given** I am authenticated with the Federation Manager role  
**And** the data space has no onboarding  
**When** I send POST /domeBridge/v1/onboarding/correction with message Our contact point is support@energy-space.example  
**Then** I receive 404 Not Found

**AC6 (corner)**  
Traces to: DOME-R13, prepareOnboardingCorrection  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CLARIFICATION_REQUESTED  
**When** I send POST /domeBridge/v1/onboarding/correction with a message and the document reference doc-1  
**Then** I receive 200 OK  
**And** the prepared correction holds the document reference doc-1

**AC7 (corner)**  
Traces to: prepareOnboardingCorrection  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CLARIFICATION_REQUESTED  
**When** I send POST /domeBridge/v1/onboarding/correction with a message of 4001 characters  
**Then** I receive 400 Bad Request with a problem body whose invalidParams names message
