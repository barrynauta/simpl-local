# DOME-22: [UI] Federation Manager changes the DOME profile of the data space on screen
- Status: Draft
- Type: Story
- Created: 2026-12-22
- Source: step 3 of the dome-bridge process

## Description and acceptance criteria

**As a** Federation Manager,  
**I want** to change the DOME profile and record the answer of DOME on the Governance Authority screens,  
**so that** the profile in DOME stays correct and I see what is pending.

Traces to: DOME-R16, BP-DOME.09, I5, getOnboarding, patchOnboardingProfile, recordProfileDecision

### How

Governance Authority UI, onboarding profile screen. The screen shows the prepared change; the Federation Manager sends it to DOME and records the answer. Owner: GA UI team. Texts by role, defined in step 4.

### Notes

- *Step 3, V6:* screen texts and layout are defined in 04-ux-ui; the criteria refer to texts by role.

Priority: P2

Independent test: with a connected onboarding, saving a new display name shows the change as pending and the old name as current.

Acceptance Criteria:

**AC1 (main)**  
Traces to: DOME-R16, patchOnboardingProfile  
**Given** I am signed in with the Federation Manager role  
**And** the onboarding has state CONNECTED  
**When** I change the display name and save  
**Then** the screen shows the change as pending  
**And** the earlier display name as current

**AC2 (main)**  
Traces to: DOME-R16, recordProfileDecision  
**Given** I am signed in with the Federation Manager role  
**And** a profile change is pending  
**When** I record that DOME confirmed the change  
**Then** the screen shows the new display name as current

**AC3 (main)**  
Traces to: DOME-R16, recordProfileDecision  
**Given** I am signed in with the Federation Manager role  
**And** a profile change is pending  
**When** I record that DOME refused the change  
**Then** the screen shows the earlier display name as current  
**And** the refusal

**AC4 (corner)**  
Traces to: DOME-R16, getOnboarding  
**Given** I am signed in with the Federation Manager role  
**And** a profile change is pending  
**When** I open the profile screen  
**Then** I cannot make a second change

**AC5 (corner)**  
Traces to: DOME-R16, getOnboarding  
**Given** I am signed in with the Federation Manager role  
**And** the onboarding has state APPROVED  
**When** I open the profile screen  
**Then** I cannot change the profile
