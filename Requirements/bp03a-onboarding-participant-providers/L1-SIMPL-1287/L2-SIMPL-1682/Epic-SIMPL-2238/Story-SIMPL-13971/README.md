<!--
key: SIMPL-13971
type: Story
summary: "[UI] Participant setting up the agent for the first time - export certificate signing request"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-2238]
created: 2025-06-05
updated: 2026-12-01
-->

# SIMPL-13971 - [UI] Participant setting up the agent for the first time - export certificate signing request

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1682](../../README.md) (L2) › [SIMPL-2238](../README.md) (Epic) › SIMPL-13971 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story focuses on the second step of the agent setup wizard: CSR (Certificate Signing Request) generation. It assumes the participant agent has at least one keypair already created or imported, but no credential has yet been installed.*

*The goal of this step is to enable the ONBOARDER_M user to generate and export a CSR using one of the existing keypairs by filling in a form with Distinguished Name (DN) fields (CN, O, OU, C). The CSR will then be used in a subsequent step to request credentials from the Governance Authority.*

**As A**

user of an onboarded participant with the Tier 2 setup administration (ONBOARDER_M) role, navigating on the participant agent configuration page, after storing a public/private key

**I want to**

generate and export, via a UI, a Certificate Signing Request (\[REDACTED\]) by selecting a keypair and by specifying the Distinguished Name (DN) fields: CN (Common Name), O (Organization), OU (Organizational Unit), C (Country)

**So that**

I can use it for requesting the credentials to participate in the dataspace

**Acceptance Criteria**:

1. GIVEN that I am an authenticated user with the ONBOARDER_M role\
    AND at least one public/private keypair is present in the agent\
    AND no Certificate Signing Request (CSR) has been generated yet\
    WHEN I access the agent setup wizard\
    THEN the second step ("CSR") is automatically selected and active\
    AND I see a list of available keypairs, ordered by creation date descending\
    AND each keypair entry shows its name and an "Export CSR" button
2. GIVEN that I am on the CSR step\
    AND the list of available keypairs is visible\
    WHEN I click the "Export CSR" button for a specific keypair\
    THEN a modal opens\
    AND I see a button labeled "Download now"\
    AND I see a form with the following Distinguished Name (DN) fields:
    1. Common Name (CN)
    2. Organization (O)
    3. Organizational Unit (OU)
    4. Country (C)
3. GIVEN I have selected a specific keypair\
    AND that I have filled in all DN fields with valid input in the modal\
    WHEN I click the "Download now" button\
    THEN a Certificate Signing Request is generated using the selected keypair and DN fields\
    AND a file download is triggered for the CSR\
    AND I am automatically redirected to the third step ("Credential")
4. GIVEN that I am an authenticated user with the ONBOARDER_M role\
    AND at least one CSR has already been generated and stored in the agent\
    WHEN I access or refresh the agent setup wizard\
    THEN the CSR step is visually marked as completed\
    AND the third step ("Credential") is automatically selected and active\
    AND I am allowed to navigate back to the CSR step
5. GIVEN that I am on the CSR step\
    AND the list of keypairs is visible\
    WHEN I view the keypairs\
    THEN I can initiate a CSR generation for any listed keypair\
    AND each keypair displays the "Export CSR" button
6. GIVEN that I am an authenticated user without the ONBOARDER_M role\
    WHEN I attempt to access the agent setup wizard\
    THEN I am shown a 403 Forbidden landing page

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2238 - Approved applicant participant - create credentials creation request - UI](../README.md) (Epic)

