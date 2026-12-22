# DOME-10: [API] Federation Manager requests the onboarding of the data space into DOME
- Status: Draft
- Type: Story
- Created: 2026-12-19
- Source: step 3 of the dome-bridge process

## Description and acceptance criteria

**As a** Federation Manager,  
**I want** to request the onboarding of my data space into the DOME Marketplace,  
**so that** the data space can later publish its AI services in DOME.

Traces to: DOME-R12, DOME-R23, BP-DOME.06, I5, requestOnboarding, getOnboarding

### How

POST /domeBridge/v1/onboarding with the onboarding profile, which carries the information DOME requires for onboarding (DOME-R12; the Bridge prepares the request and the Federation Manager sends it to DOME through the channel DOME gives, Q14). Allowed when there is no onboarding, or after a rejection, a withdrawal or a deactivation.

### Notes

- *Step 2, A3:* state names are proposals.

Priority: P2

Independent test: with no onboarding stored, POST /domeBridge/v1/onboarding with a display name answers 201 with state REQUESTED.

Acceptance Criteria:

**AC1 (main)**  
Traces to: DOME-R12, requestOnboarding, getOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the data space has no onboarding  
**When** I send POST /domeBridge/v1/onboarding with displayName Energy Data Space  
**Then** I receive 201 Created with state REQUESTED and version 1  
**And** GET /domeBridge/v1/onboarding answers 200 OK with state REQUESTED and displayName Energy Data Space

**AC2 (main)**  
Traces to: DOME-R12, requestOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED  
**When** I send POST /domeBridge/v1/onboarding with displayName Energy Data Space  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState  
**And** the onboarding still has state CONNECTED

**AC3 (main)**  
Traces to: DOME-R12, requestOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state REJECTED  
**When** I send POST /domeBridge/v1/onboarding with displayName Energy Data Space  
**Then** I receive 201 Created with state REQUESTED

**AC4 (corner)**  
Traces to: DOME-R23, requestOnboarding  
**Given** I am authenticated without the Federation Manager role  
**When** I send POST /domeBridge/v1/onboarding with displayName Energy Data Space  
**Then** I receive 403 Forbidden

**AC5 (corner)**  
Traces to: requestOnboarding  
**Given** I am authenticated with the Federation Manager role  
**When** I send POST /domeBridge/v1/onboarding with contactEmail not-an-address  
**Then** I receive 400 Bad Request with a problem body whose invalidParams names contactEmail

**AC6 (corner)**  
Traces to: DOME-R12, requestOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state REQUESTED  
**When** I send POST /domeBridge/v1/onboarding with displayName Energy Data Space  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

**AC7 (corner)**  
Traces to: DOME-R12, requestOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CLARIFICATION_REQUESTED  
**When** I send POST /domeBridge/v1/onboarding with displayName Energy Data Space  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

**AC8 (corner)**  
Traces to: DOME-R12, requestOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state WITHDRAWN  
**When** I send POST /domeBridge/v1/onboarding with displayName Energy Data Space  
**Then** I receive 201 Created with state REQUESTED
