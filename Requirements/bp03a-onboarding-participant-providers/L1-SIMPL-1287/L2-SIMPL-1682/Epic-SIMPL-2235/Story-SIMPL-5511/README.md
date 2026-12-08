<!--
key: SIMPL-5511
type: Story
summary: "[UI] Participant agent settings page - public/private keypair import"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2235]
created: 2024-10-01
updated: 2026-12-01
-->

# SIMPL-5511 - [UI] Participant agent settings page - public/private keypair import

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1682](../../README.md) (L2) › [SIMPL-2235](../README.md) (Epic) › SIMPL-5511 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user of an onboarded participant with the *Tier 2 setup administration role (ONBOARDER_M)* role, navigating in the settings page, with a public/private keypair already generated externally from the agent

**I want to**

via a UI, access the functionality of importing a public/private keypair

**So that**

I can import the public/private keypair and store it in the agent

**Acceptance Criteria:**

1. **Given that the user is logged in with the ONBOARDER_M role, when the user navigates to the participant agent settings page, they should see an option to import a public/private keypair with either:**
    1. **Two text areas to paste the PEM formatted public and private keys, or**
    2. **Two upload buttons to select files containing the PEM-encoded public and private keys.**
2. **Given that the user has entered the keys (either by pasting them in the text areas or uploading the PEM files), when they click the "Import Keypair" button, the system sends a POST request to the appropriate API endpoint with the keys as part of the request body.**
3. **Given that the API request for keypair import is successful when the response is received, the UI should display a confirmation message indicating that both the public and private keys have been stored in the participant agent.**\*\*
4. **Given that the user does not have the ONBOARDER_M role and attempts to access the keypair import form, the UI should navigate to the 401 Unauthorized landing page.**
5. **Given that the keypair import API call fails (e.g., network error or internal server issue), when the user clicks the "Import Keypair" button, the UI should display an error message, "Keypair import failed. Please try again later."**
6. **Given that the user clicks the "Import Keypair" button, while the API request is processing, the UI should display a loading spinner or message to indicate that the keypair import is in progress.**
7. **Given that the user is viewing the keypair import form, the text areas or upload buttons should be easily accessible and clearly labeled to indicate whether they are for the public key or the private key.**
8. **Given that the public/private keypair is successfully imported, when the confirmation message appears, a note should inform the user that the private key is securely stored in the participant agent and will not be exposed or visible in the UI.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2235 - Approved applicant participant - store already created private/public keypair - UI](../README.md) (Epic)

