<!--
key: SIMPL-12865
type: Story
summary: "[UI] Participant requests new credential issuance from keypair detail page"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2156]
created: 2025-05-02
updated: 2026-12-01
-->

# SIMPL-12865 - [UI] Participant requests new credential issuance from keypair detail page

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-2156](../README.md) (Epic) › SIMPL-12865 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user with the Tier 2 setup administration (ONBOARDER_M) role, on the keypair detail view in the participant agent settings page

**I want to**

initiate a new credential issuance request for the selected keypair

**So that**

I can request updated credentials to maintain communication with other participants

**Acceptance Criteria:**

1. **GIVEN** that I am a dataspace participant user with the ONBOARDER_M role\
    **AND** the participant is already onboarded\
    **WHEN** I access the keypair detail page\
    **THEN** I see a button labelled "Request new credential" on the page
2. **GIVEN** that I am a dataspace participant user with the ONBOARDER_M role\
    **AND** I am on the keypair detail page \
    **WHEN** I click the "Request new credential" button\
    **THEN** a modal dialogue appears asking me to provide subject information (e.g., CN, O, OU, C) and confirm the credential issuance request
3. **GIVEN** that I am a dataspace participant user with the ONBOARDER_M role\
    **AND** I have clicked on the "Request new credential" button on the keypair detail page\
    **AND** the confirmation modal is displayed\
    **WHEN** I fill in the subject information\
    **AND** I confirm the action in the modal\
    **THEN** the system generates a CSR using the selected keypair\
    **AND** sends the credential issuance request to the Dataspace Governance Authority\
    **AND** a success message is displayed, confirming that the credential issuance request was submitted
4. **GIVEN** that I am a dataspace participant user with the ONBOARDER_M role\
    **AND** I have filled in the subject information in the modal\
    AND I have confirmed the credential issuance request in the modal\
    **WHEN** the API request to the Dataspace Governance Authority returns an error\
    **THEN** an error message is displayed \
    **AND** I am able to retry the action

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2156 - Participant requests and installs new credentials](../README.md) (Epic)

