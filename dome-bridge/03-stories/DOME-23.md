# DOME-23: [UI] Federation Manager deactivates the DOME onboarding on screen
- Status: Draft
- Type: Story
- Created: 2026-12-22
- Source: step 3 of the dome-bridge process

## Description and acceptance criteria

**As a** Federation Manager,  
**I want** to deactivate the onboarding on the Governance Authority screens and see the result,  
**so that** I know whether every offering is withdrawn and what is left to do.

Traces to: DOME-R14, DOME-R17, BP-DOME.10, I5, getOnboarding, deactivateOnboarding

### How

Governance Authority UI, onboarding screen. The result is read with getOnboarding: deactivated, or connected with the offerings that are still published. An approved, not yet connected, onboarding can be deactivated too (U11). Owner: GA UI team. Texts by role, defined in step 4.

### Notes

- *Step 3, V6:* screen texts and layout are defined in 04-ux-ui; the criteria refer to texts by role.

Priority: P2

Independent test: with a connected onboarding without offerings, deactivating ends with the screen showing the state deactivated.

Acceptance Criteria:

**AC1 (main)**  
Traces to: DOME-R17, deactivateOnboarding  
**Given** I am signed in with the Federation Manager role  
**And** the onboarding has state CONNECTED  
**When** I deactivate the onboarding and confirm  
**Then** the screen shows the state deactivating

**AC2 (main)**  
Traces to: DOME-R17, getOnboarding  
**Given** I am signed in with the Federation Manager role  
**And** a deactivation has ended with every offering withdrawn  
**When** I open the onboarding screen  
**Then** the screen shows the state deactivated

**AC3 (main)**  
Traces to: DOME-R17, getOnboarding  
**Given** I am signed in with the Federation Manager role  
**And** a deactivation failed because the offering of svc-2 is still published  
**When** I open the onboarding screen  
**Then** the screen shows the state connected  
**And** a notice that names svc-2 as still published

**AC4 (corner)**  
Traces to: DOME-R14, getOnboarding  
**Given** I am signed in with the Federation Manager role  
**And** the onboarding has state DEACTIVATED with secretRemovalRequired true  
**When** I open the onboarding screen  
**Then** I see the notice that the credential secret must be removed by hand

**AC5 (corner)**  
Traces to: DOME-R17, deactivateOnboarding  
**Given** I am signed in with the Federation Manager role  
**And** the onboarding has state CONNECTED  
**When** I start a deactivation and cancel at the confirmation  
**Then** the screen still shows the state connected

**AC6 (main)**  
Traces to: DOME-R17, deactivateOnboarding  
**Given** I am signed in with the Federation Manager role  
**And** the onboarding has state APPROVED  
**When** I deactivate the onboarding and confirm  
**Then** the screen shows the state deactivating
