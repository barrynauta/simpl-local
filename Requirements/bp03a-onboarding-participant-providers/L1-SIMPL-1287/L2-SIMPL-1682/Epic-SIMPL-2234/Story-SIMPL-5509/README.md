<!--
key: SIMPL-5509
type: Story
summary: "[UI] Participant agent settings page - public/private keypair generation"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2234]
created: 2024-10-01
updated: 2026-12-01
-->

# SIMPL-5509 - [UI] Participant agent settings page - public/private keypair generation

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1682](../../README.md) (L2) › [SIMPL-2234](../README.md) (Epic) › SIMPL-5509 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user of an onboarded participant with the *Tier 2 setup administration role (ONBOARDER_M)* role, navigating in the settings page

**I want to**

via a UI, access the functionality of creating a public/private keypair

**So that**

I can create the public/private keypair and store it in the agent

**Acceptance Criteria:**

1. **Given that the user is logged in with the ONBOARDER_M role, when the user navigates to the participant agent settings page, they should see a form with a button labeled "Generate Public/Private Keypair" to trigger the keypair generation process.**
2. **Given that the user is on the settings page and the API for keypair generation is available, when the user clicks the "Generate Public/Private Keypair" button, the system sends a POST request to the /keypair/generate endpoint.**
3. **Given that the API request for keypair generation is successful, when the response is received, the UI should display a confirmation message, "Keypair successfully created".**
4. **Given that the user does not have the ONBOARDER_M role and attempts to access the keypair generation form, the UI should navigate to the 401 Unauthorized landing page.**
5. **Given that the keypair generation API call fails (e.g., network error or internal server issue), when the user clicks the "Generate Public/Private Keypair" button, the UI should display an error message, "Keypair generation failed. Please try again later."**
6. **Given that the user clicks the "Generate Public/Private Keypair" button, while the API request is processing, the UI should display a loading spinner or message to indicate that the keypair generation is in progress.**
7. **Given that the user is viewing the keypair generation form, the button should be clearly visible and easily clickable. The form should not require any additional input, as it solely triggers the generation of the keypair.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2234 - Approved applicant participant - create private/public keypair - UI](../README.md) (Epic)

