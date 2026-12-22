# DOME-13: [API] Federation Manager updates the onboarding profile
- Status: Draft
- Type: Story
- Created: 2026-12-19
- Source: step 3 of the dome-bridge process

## Description and acceptance criteria

**As a** Federation Manager,  
**I want** to update how my data space is presented in DOME,  
**so that** the DOME profile of the data space stays correct.

Traces to: DOME-R16, DOME-R23, BP-DOME.09, I5, A19, patchOnboardingProfile, recordProfileDecision

### How

PATCH /domeBridge/v1/onboarding/profile (JSON merge patch) with If-Match. Allowed in state CONNECTED only. The Bridge prepares the change and shows it as pending (profileChange); it does not call DOME. The Federation Manager sends it to DOME and records the answer with POST /domeBridge/v1/onboarding/profileDecision (CONFIRMED or REFUSED) and If-Match. The change is applied only when confirmed (DOME-R16); a refusal leaves the profile unchanged and is shown. A second change while one is pending answers 409 invalidState until the answer to the first is recorded (A15). Outside CONNECTED, recording the answer of DOME answers 409 invalidState; a pending change stays pending and read only, and is removed when a new onboarding is requested (A19).

Priority: P2

Independent test: with an onboarding in state CONNECTED at version 4, PATCH with a new displayName and If-Match "4" answers 200 with version 5 and a pending profileChange.

Acceptance Criteria:

**AC1 (main)**  
Traces to: DOME-R16, patchOnboardingProfile  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED and version 4  
**When** I send PATCH /domeBridge/v1/onboarding/profile with displayName Energy Data Space EU and If-Match "4"  
**Then** I receive 200 OK with version 5 and a profileChange in state PENDING  
**And** the displayName of the profile is still the earlier one  
**And** no call reaches DOME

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

**AC6 (main)**  
Traces to: DOME-R16, recordProfileDecision  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED and version 5  
**And** a change of displayName to Energy Data Space EU is pending  
**When** I send POST /domeBridge/v1/onboarding/profileDecision with decision REFUSED and If-Match "5"  
**Then** I receive 200 OK with the earlier displayName, version 6 and a profileChange in state REFUSED

**AC7 (main)**  
Traces to: DOME-R16, recordProfileDecision  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED and version 5  
**And** a change of displayName to Energy Data Space EU is pending  
**When** I send POST /domeBridge/v1/onboarding/profileDecision with decision CONFIRMED and If-Match "5"  
**Then** I receive 200 OK with displayName Energy Data Space EU, version 6 and a profileChange in state CONFIRMED

**AC8 (corner)**  
Traces to: recordProfileDecision  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED  
**And** no profile change is pending  
**When** I send POST /domeBridge/v1/onboarding/profileDecision with decision CONFIRMED and the current If-Match  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

**AC9 (corner)**  
Traces to: recordProfileDecision  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED and version 5  
**And** a change of displayName to Energy Data Space EU is pending  
**When** I send POST /domeBridge/v1/onboarding/profileDecision with decision CONFIRMED and If-Match "4"  
**Then** I receive 412 Precondition Failed with problem type urn:problem-type:simpl:domeBridge:versionMismatch

**AC10 (corner)**  
Traces to: recordProfileDecision  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED and version 5  
**And** a change of displayName to Energy Data Space EU is pending  
**When** I send POST /domeBridge/v1/onboarding/profileDecision with decision CONFIRMED without If-Match  
**Then** I receive 428 Precondition Required with problem type urn:problem-type:simpl:domeBridge:versionRequired

**AC11 (corner)**  
Traces to: recordProfileDecision  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED and version 5  
**And** a change of displayName to Energy Data Space EU is pending  
**When** I send POST /domeBridge/v1/onboarding/profileDecision with decision MAYBE and the current If-Match  
**Then** I receive 400 Bad Request with a problem body whose invalidParams names decision

**AC12 (corner)**  
Traces to: recordProfileDecision  
**Given** I am authenticated with the Federation Manager role  
**And** the data space has no onboarding  
**When** I send POST /domeBridge/v1/onboarding/profileDecision with decision CONFIRMED and If-Match "1"  
**Then** I receive 404 Not Found

**AC13 (corner)**  
Traces to: patchOnboardingProfile  
**Given** I am authenticated with the Federation Manager role  
**And** the data space has no onboarding  
**When** I send PATCH /domeBridge/v1/onboarding/profile with displayName Energy Data Space EU and If-Match "1"  
**Then** I receive 404 Not Found

**AC14 (corner)**  
Traces to: DOME-R16, A15, patchOnboardingProfile  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED and version 5  
**And** a change of displayName to Energy Data Space EU is pending  
**When** I send PATCH /domeBridge/v1/onboarding/profile with displayName Energy Data Space Europe and If-Match "5"  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState  
**And** the pending change still holds displayName Energy Data Space EU

**AC15 (corner)**  
Traces to: DOME-R23, patchOnboardingProfile  
**Given** I am authenticated without the Federation Manager role  
**And** the onboarding has state CONNECTED  
**When** I send PATCH /domeBridge/v1/onboarding/profile with displayName Energy Data Space EU and its current If-Match  
**Then** I receive 403 Forbidden  
**And** the profile is unchanged and no change is pending

**AC16 (corner)**  
Traces to: DOME-R23, recordProfileDecision  
**Given** I am authenticated without the Federation Manager role  
**And** the onboarding has state CONNECTED  
**And** a change of displayName to Energy Data Space EU is pending  
**When** I send POST /domeBridge/v1/onboarding/profileDecision with decision CONFIRMED and the current If-Match  
**Then** I receive 403 Forbidden  
**And** the profile is unchanged and the change is still pending

**AC17 (corner)**  
Traces to: patchOnboardingProfile  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state CONNECTED  
**When** I send PATCH /domeBridge/v1/onboarding/profile with contactEmail not-an-address and its current If-Match  
**Then** I receive 400 Bad Request with a problem body whose invalidParams names contactEmail

**AC18 (corner)**  
Traces to: DOME-R16, A19, recordProfileDecision  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state DEACTIVATED  
**And** a change of displayName to Energy Data Space EU is pending  
**When** I send POST /domeBridge/v1/onboarding/profileDecision with decision CONFIRMED and the current If-Match  
**Then** I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState  
**And** the profile is unchanged and the change is still pending

**AC19 (corner)**  
Traces to: A19, requestOnboarding  
**Given** I am authenticated with the Federation Manager role  
**And** the onboarding has state DEACTIVATED  
**And** a change of displayName to Energy Data Space EU is pending  
**When** I send POST /domeBridge/v1/onboarding with environment sandbox, displayName Energy Data Space and contactEmail support@energy-space.example  
**Then** I receive 201 Created with state REQUESTED and no profileChange
