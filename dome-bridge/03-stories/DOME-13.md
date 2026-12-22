# DOME-13: [API] Federation Manager updates the onboarding profile
- Status: Draft
- Type: Story
- Created: 2026-12-19
- Source: step 3 of the dome-bridge process

## Description and acceptance criteria

**As a** Federation Manager,  
**I want** to update how my data space is presented in DOME,  
**so that** the DOME profile of the data space stays correct.

Traces to: DOME-R16, DOME-R23, BP-DOME.09, I5, patchOnboardingProfile

### How

PATCH /domeBridge/v1/onboarding/profile (JSON merge patch) with If-Match. Allowed in state CONNECTED only. The Bridge sends the change to DOME and applies it only after DOME confirms (DOME-R16); a refusal leaves the profile unchanged.

Priority: P2

Independent test: with an onboarding in state CONNECTED at version 4, PATCH with a new displayName and If-Match "4" answers 200 with version 5.

Acceptance Criteria:

**AC1 (main)**  
Traces to: DOME-R16, patchOnboardingProfile  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED and version 4  
**And** DOME confirms the change  
**When** I send PATCH /domeBridge/v1/onboarding/profile with displayName Energy Data Space EU and If-Match "4"  
**Then** I receive 200 OK with displayName Energy Data Space EU and version 5

**AC2 (main)**  
Traces to: DOME-R16, patchOnboardingProfile  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state DEACTIVATED  
**When** I send PATCH /domeBridge/v1/onboarding/profile with displayName Energy Data Space EU and its current If-Match  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

**AC3 (corner)**  
Traces to: patchOnboardingProfile  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED and version 4  
**When** I send PATCH /domeBridge/v1/onboarding/profile with displayName Energy Data Space EU and If-Match "3"  
**Then** I receive 412 Precondition Failed with problem type urn:problem-type:simpl:domeBridge:versionMismatch

**AC4 (corner)**  
Traces to: patchOnboardingProfile  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED  
**When** I send PATCH /domeBridge/v1/onboarding/profile with displayName Energy Data Space EU without If-Match  
**Then** I receive 428 Precondition Required with problem type urn:problem-type:simpl:domeBridge:versionRequired

**AC5 (corner)**  
Traces to: DOME-R16, patchOnboardingProfile  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state APPROVED  
**When** I send PATCH /domeBridge/v1/onboarding/profile with displayName Energy Data Space EU and its current If-Match  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

**AC6 (corner)**  
Traces to: DOME-R16, patchOnboardingProfile  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED and version 4  
**And** DOME refuses the change  
**When** I send PATCH /domeBridge/v1/onboarding/profile with displayName Energy Data Space EU and If-Match "4"  
**Then** I receive 422 Unprocessable Entity with problem type urn:problem-type:simpl:domeBridge:profileRefused  
**And** GET /domeBridge/v1/onboarding answers the earlier displayName with version 4
