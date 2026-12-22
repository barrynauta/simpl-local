# DOME-21: [UI] Federation Manager handles the DOME onboarding on screen
- Status: Draft
- Type: Story
- Created: 2026-12-22
- Source: step 3 of the dome-bridge process

## Description and acceptance criteria

**As a** Federation Manager,  
**I want** to request the onboarding, answer DOME and connect the data space on the Governance Authority screens,  
**so that** the data space can join DOME without calling the API.

Traces to: DOME-R12, DOME-R13, DOME-R14, BP-DOME.06, BP-DOME.07, BP-DOME.08, I5, getOnboarding, requestOnboarding, prepareOnboardingCorrection, withdrawOnboardingRequest, recordOnboardingDecision, putPublicationConnection

### How

Governance Authority UI, onboarding screen. The screen shows the prepared request, correction or withdrawal; the Federation Manager sends it to DOME through the channel DOME gives (Q14). In Connected the credentials can be replaced (U10). Owner: GA UI team. Texts by role, defined in step 4.

### Notes

- *Step 3, V6:* screen texts and layout are defined in 04-ux-ui; the criteria refer to texts by role.

Priority: P2

Independent test: with no onboarding, sending the form shows the onboarding as requested together with the prepared request.

Acceptance Criteria:

**AC1 (main)**  
Traces to: DOME-R12, requestOnboarding  
**Given** I am signed in with the Federation Manager role  
**And** the data space has no onboarding  
**When** I fill in the environment, display name and contact email and request the onboarding  
**Then** the screen shows the state requested  
**And** the prepared request to send to DOME

**AC2 (main)**  
Traces to: DOME-R13, recordOnboardingDecision  
**Given** I am signed in with the Federation Manager role  
**And** the onboarding has state REQUESTED  
**When** I record the decision clarification requested  
**Then** the screen shows that a clarification is pending

**AC3 (main)**  
Traces to: DOME-R13, prepareOnboardingCorrection  
**Given** I am signed in with the Federation Manager role  
**And** the onboarding has state CLARIFICATION_REQUESTED  
**When** I enter a message and prepare the correction  
**Then** the screen shows the prepared correction to send to DOME

**AC4 (main)**  
Traces to: DOME-R12, withdrawOnboardingRequest  
**Given** I am signed in with the Federation Manager role  
**And** the onboarding has state REQUESTED  
**When** I withdraw the request  
**Then** the screen shows the state withdrawn  
**And** the prepared withdrawal to send to DOME

**AC5 (main)**  
Traces to: DOME-R14, putPublicationConnection  
**Given** I am signed in with the Federation Manager role  
**And** the onboarding has state APPROVED  
**When** I enter the name of the credential secret and connect  
**Then** the screen shows the state connected

**AC6 (corner)**  
Traces to: DOME-R14, putPublicationConnection  
**Given** I am signed in with the Federation Manager role  
**And** the onboarding has state APPROVED  
**And** DOME refuses the credential  
**When** I connect  
**Then** I see the credentials refused notice  
**And** the screen still shows the state approved

**AC7 (corner)**  
Traces to: DOME-R12, getOnboarding  
**Given** I am signed in with the Federation Manager role  
**And** the onboarding has state APPROVED  
**When** I open the onboarding screen  
**Then** I cannot withdraw the request

**AC8 (main)**  
Traces to: DOME-R14, putPublicationConnection  
**Given** I am signed in with the Federation Manager role  
**And** the onboarding has state CONNECTED  
**When** I enter the name of the credential secret and replace the credentials  
**Then** the screen shows that the credentials are replaced  
**And** the screen still shows the state connected
