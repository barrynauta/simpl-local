# DOME-10: [API] Federation Manager requests the onboarding of the data space into DOME
- Status: Draft
- Type: Story
- Created: 2026-12-19
- Source: step 3 of the dome-bridge process

## Description and acceptance criteria

**As a** Federation Manager,  
**I want** to request the onboarding of my data space into the DOME Marketplace,  
**so that** the data space can later publish its AI services in DOME.

Traces to: DOME-R12, DOME-R23, BP-DOME.06, AD-09, I5, requestOnboarding, getOnboarding

### How

POST /domeBridge/v1/onboarding with the DOME environment and the onboarding profile (displayName and contactEmail required until DOME gives its list, O4), which carries the information DOME requires for onboarding (DOME-R12; the Bridge prepares the request and the Federation Manager sends it to DOME through the channel DOME gives, Q14). Allowed when there is no onboarding, or after a rejection, a withdrawal or a deactivation. The environment stays with the onboarding; it cannot change while Connected.

### Notes

- *Step 2, A3:* the state names are confirmed by the step 2 approval (step 2, V31).

Priority: P2

Independent test: with no onboarding stored, POST /domeBridge/v1/onboarding with an environment, a display name and a contact email answers 201 with state REQUESTED.

Acceptance Criteria:

**AC1 (main)**  
Traces to: DOME-R12, requestOnboarding, getOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the data space has no onboarding  
**When** I send POST /domeBridge/v1/onboarding with environment sandbox, displayName Energy Data Space and contactEmail support@energy-space.example  
**Then** I receive 201 Created with state REQUESTED and version 1  
**And** GET /domeBridge/v1/onboarding answers 200 OK with state REQUESTED and displayName Energy Data Space

**AC2 (main)**  
Traces to: DOME-R12, requestOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED  
**When** I send POST /domeBridge/v1/onboarding with environment sandbox, displayName Energy Data Space and contactEmail support@energy-space.example  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState  
**And** the onboarding still has state CONNECTED

**AC3 (main)**  
Traces to: DOME-R12, requestOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state REJECTED  
**When** I send POST /domeBridge/v1/onboarding with environment sandbox, displayName Energy Data Space and contactEmail support@energy-space.example  
**Then** I receive 201 Created with state REQUESTED

**AC4 (corner)**  
Traces to: DOME-R23, requestOnboarding  
**Given** I am authenticated without the Federation Manager role  
**When** I send POST /domeBridge/v1/onboarding with environment sandbox, displayName Energy Data Space and contactEmail support@energy-space.example  
**Then** I receive 403 Forbidden

**AC5 (corner)**  
Traces to: requestOnboarding  
**Given** I am authenticated with the Federation Manager role  
**When** I send POST /domeBridge/v1/onboarding with environment sandbox, displayName Energy Data Space and contactEmail not-an-address  
**Then** I receive 400 Bad Request with a problem body whose invalidParams names contactEmail

**AC6 (corner)**  
Traces to: DOME-R12, requestOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state REQUESTED  
**When** I send POST /domeBridge/v1/onboarding with environment sandbox, displayName Energy Data Space and contactEmail support@energy-space.example  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

**AC7 (corner)**  
Traces to: DOME-R12, requestOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CLARIFICATION_REQUESTED  
**When** I send POST /domeBridge/v1/onboarding with environment sandbox, displayName Energy Data Space and contactEmail support@energy-space.example  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

**AC8 (corner)**  
Traces to: DOME-R12, requestOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state WITHDRAWN  
**When** I send POST /domeBridge/v1/onboarding with environment sandbox, displayName Energy Data Space and contactEmail support@energy-space.example  
**Then** I receive 201 Created with state REQUESTED

**AC9 (corner)**  
Traces to: DOME-R12, requestOnboarding  
**Given** I am authenticated with the Federation Manager role  
**When** I send POST /domeBridge/v1/onboarding with environment sandbox and displayName Energy Data Space and no contactEmail  
**Then** I receive 400 Bad Request with a problem body whose invalidParams names contactEmail

**AC10 (corner)**  
Traces to: AD-09, requestOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** no DOME environment named unknown-env is declared  
**When** I send POST /domeBridge/v1/onboarding with environment unknown-env, a display name and a contact email  
**Then** I receive 422 Unprocessable Entity with problem type urn:problem-type:simpl:domeBridge:unknownEnvironment  
**And** no onboarding is stored

**AC11 (corner)**  
Traces to: DOME-R12, requestOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state DEACTIVATED  
**When** I send POST /domeBridge/v1/onboarding with environment sandbox, displayName Energy Data Space and contactEmail support@energy-space.example  
**Then** I receive 201 Created with state REQUESTED

**AC12 (corner)**  
Traces to: DOME-R12, requestOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state APPROVED  
**When** I send POST /domeBridge/v1/onboarding with environment sandbox, displayName Energy Data Space and contactEmail support@energy-space.example  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

**AC13 (corner)**  
Traces to: DOME-R12, requestOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state DEACTIVATING  
**When** I send POST /domeBridge/v1/onboarding with environment sandbox, displayName Energy Data Space and contactEmail support@energy-space.example  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

**AC14 (corner)**  
Traces to: requestOnboarding  
**Given** I am authenticated with the Federation Manager role  
**When** I send POST /domeBridge/v1/onboarding with environment sandbox, a displayName of 201 characters and contactEmail support@energy-space.example  
**Then** I receive 400 Bad Request with a problem body whose invalidParams names displayName

**AC15 (corner)**  
Traces to: DOME-R12, getOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the data space has no onboarding  
**When** I send GET /domeBridge/v1/onboarding  
**Then** I receive 404 Not Found
