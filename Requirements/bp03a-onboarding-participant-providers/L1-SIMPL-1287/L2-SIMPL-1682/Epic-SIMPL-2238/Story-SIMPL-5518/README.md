<!--
key: SIMPL-5518
type: Story
summary: "[UI] Participant agent settings page - CSR generation"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2238]
created: 2024-10-02
updated: 2026-12-01
-->

# SIMPL-5518 - [UI] Participant agent settings page - CSR generation

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1682](../../README.md) (L2) › [SIMPL-2238](../README.md) (Epic) › SIMPL-5518 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user of an onboarded participant with the *Tier 2 setup administration role (ONBOARDER_M)* role, with a public/private keypair stored into the agent, navigating in the settings page

**I want**

via a UI, to launch the generation of a Certificate Signing Request (\[REDACTED\] specifying the Distinguished Name (DN) fields: CN (Common Name), O (Organization), OU (Organizational Unit), C (Country)

**So that**

I can download it and then use it for requesting the credentials to join the datapsace

**Acceptance Criteria:**

1. **Given that the user is logged in with the ONBOARDER_M role and has navigated to the participant agent settings page, when the public/private keypair is stored in the agent, a button labeled "Generate CSR" should be visible and enabled.**
2. **Given that there is no public/private keypair stored in the participant agent, the "Generate CSR" button should be disabled, and a message should be displayed, "Public/Private keypair is required to generate a CSR."**
3. **Given that the user is logged in with the ONBOARDER_M role and the public/private keypair is stored in the participant agent, when the user clicks the "Generate CSR" button, the system should open a form where the user can input the necessary Distinguished Name (DN) mandatory fields: CN (Common Name), O (Organization), OU (Organizational Unit), C (Country).**
4. **Given that the user fills out the DN fields, when they click the "Submit" button, the UI should send a POST request to the /csr/generate API endpoint with the DN fields.**
5. **Given that the CSR generation API request is successful, when the response is received, the UI should automatically trigger the download of the CSR file in PEM format.**
6. **Given that the CSR has been generated successfully, the UI should display a confirmation message, "CSR successfully generated and downloaded."**
7. **Given that the user submits invalid Distinguished Name (DN) parameters (e.g., missing required fields), when the API request is processed, the UI should display an error message based on the API response, "Invalid DN parameters. Please ensure all fields are correctly filled."**
8. **Given that the user does not have the ONBOARDER_M role and tries to access the CSR generation form, the UI should display an error message, and the "Generate CSR" button should not be visible.**
9. **Given that the user clicks the "Generate CSR" button and the API request is processing, the UI should display a loading spinner or message, "Generating CSR..." to indicate the process is ongoing.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2238 - Approved applicant participant - create credentials creation request - UI](../README.md) (Epic)

