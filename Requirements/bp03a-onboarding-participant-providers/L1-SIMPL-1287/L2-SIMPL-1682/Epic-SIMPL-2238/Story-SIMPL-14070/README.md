<!--
key: SIMPL-14070
type: Story
summary: "[UI][IMPROVEMENT] Participant exports a Certificate Signing Request from a selected keypair"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2238]
created: 2025-06-10
updated: 2026-12-03
-->

# SIMPL-14070 - [UI][IMPROVEMENT] Participant exports a Certificate Signing Request from a selected keypair

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1682](../../README.md) (L2) › [SIMPL-2238](../README.md) (Epic) › SIMPL-14070 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story improves the SIMPL-5518 UI by adapting the functionality to let a participant generating Certitificate Signing Request (CRS) for specific keypairs*

**As a**

participant user with the *Tier 2 setup administration (ONBOARDER_M)* role, on the participant agent settings page with an active credential (onboarding completed)

**I want to**

create a Certificate Signing Request (CSR) for any of the available keypair

**So that**

I can use the Certificate Signing Request (CSR) to submit it to the Dataspace Governance Authority for credentials renewal

**Acceptance Criteria:**

1. **GIVEN** that I am a user with the ONBOARDER_M role\
    **AND**  I'm on the participant agent settings page\
    **WHEN** I click on the "Export CSR" button in any keypair row\
    **THEN** a modal appears allowing me to provide all the required fields for the subject information (CN, O, OU, C)
2. **GIVEN** that I am a user with the ONBOARDER_M role\
    **AND** I clicked on the "Export CSR" button for a specific keypair\
    **AND** the modal appears to fill the subject information \
    **WHEN** I fill the modal with the subject information (all required fields with no specific constraints on the content)\
    **THEN** the API POST /keypairs/{keyPairId}/csr is called using the selected keypair\
    **AND** the CSR is generated and stored in the agent
3. **GIVEN** that I am a user with the ONBOARDER_M role\
    **AND** filled the modal with subject information\
    **WHEN** the CSR is generated\
    **THEN** the generated CSR is downloadable as a `.pem` file
4. **GIVEN** that I am a user with the ONBOARDER_M role\
    **AND** I clicked on the "Export CSR" button for a specific keypair\
    **WHEN** I miss filling in any of the subject information\
    **THEN** the missing fields are shown as mandatory\
    **AND** the operation of generating the CSR is not enabled
5. **GIVEN** that I am an unauthenticated user \
    **WHEN** I access the participant agent settings page\
    **THEN** I am shown a 401 Unauthorized landing page
6. **GIVEN** that I am a user without the ONBOARDER_M role\
    **WHEN** I access the participant agent settings page\
    **THEN** I am shown a 403 Forbidden landing page

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2238 - Approved applicant participant - create credentials creation request - UI](../README.md) (Epic)

