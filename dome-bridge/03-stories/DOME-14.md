# DOME-14: [API] Federation Manager deactivates the onboarding of the data space
- Status: Draft
- Type: Story
- Created: 2026-12-19
- Source: step 3 of the dome-bridge process

## Description and acceptance criteria

**As a** Federation Manager,  
**I want** to take my data space out of the DOME Marketplace,  
**so that** no DOME offering remains for a data space that has left DOME.

Traces to: DOME-R14, DOME-R17, DOME-R20, DOME-R23, BP-DOME.10, I5, deactivateOnboarding

### How

POST /domeBridge/v1/onboarding/deactivation with If-Match. The Bridge first withdraws every published offering; if one withdrawal fails, the onboarding stays CONNECTED (Q3). After deactivation the reference to the DOME credentials is removed (DOME-R14).

### Notes

- *Step 1, Q3:* withdraw all, then deactivate.

Priority: P2

Independent test: with an onboarding in state CONNECTED and no published offerings, POST /domeBridge/v1/onboarding/deactivation answers 200 with state DEACTIVATED.

Acceptance Criteria:

**AC1 (main)**  
Traces to: DOME-R17, deactivateOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED  
**And** no offering is published  
**When** I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match  
**Then** I receive 200 OK with state DEACTIVATED

**AC2 (main)**  
Traces to: DOME-R17, DOME-R20, Q3, deactivateOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED  
**And** the AI services svc-1 and svc-2 are published  
**And** DOME accepts every withdrawal  
**When** I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match  
**Then** I receive 200 OK with state DEACTIVATED  
**And** svc-1 and svc-2 have state WITHDRAWN

**AC3 (main)**  
Traces to: DOME-R17, Q3, deactivateOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED  
**And** the AI services svc-1 and svc-2 are published  
**And** DOME refuses the withdrawal of svc-2  
**When** I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match  
**Then** I receive 502 Bad Gateway with problem type urn:problem-type:simpl:domeBridge:offeringsStillPublished whose detail names svc-2  
**And** the onboarding still has state CONNECTED

**AC4 (corner)**  
Traces to: deactivateOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state DEACTIVATED  
**When** I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

**AC5 (corner)**  
Traces to: DOME-R23, deactivateOnboarding  
**Given** I am authenticated without the Federation Manager role  
**And** the onboarding has state CONNECTED  
**When** I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match  
**Then** I receive 403 Forbidden  
**And** the onboarding still has state CONNECTED

**AC6 (corner)**  
Traces to: DOME-R14, deactivateOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED  
**And** no offering is published  
**When** I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match  
**Then** I receive 200 OK with state DEACTIVATED  
**And** GET /domeBridge/v1/onboarding answers connected false  
**And** a publication request from the GA AI services answers 409 with problem type urn:problem-type:simpl:domeBridge:notOnboarded
