<!--
key: SIMPL-14574
type: Story
summary: "[UI] Dataspace Governance Authority manages CSR for a participant"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-10592]
created: 2025-06-23
updated: 2026-12-01
-->

# SIMPL-14574 - [UI] Dataspace Governance Authority manages CSR for a participant

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-10592](../README.md) (Epic) › SIMPL-14574 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Dataspace Governance Authority user with the Tier 2 identity attributes manager (IATTR_M) role, on the Participant Detail Page in the Dataspace Governance Authority agent

**I want to**

upload or download the Certificate Signing Request (CSR) associated with the selected participant

**So that**

I can inspect the public key material submitted by the participant or update it

**Acceptance Criteria:**

1. **GIVEN** that I am a user with the IATTR_M role\
    **WHEN** I access a participant's detail page\
    **THEN** I see two buttons in the CSR section: "Download CSR" and "Upload CSR"
2. **GIVEN** that I am a user with the IATTR_M role\
    **AND** the participant has a CSR stored\
    **WHEN** I click the "Download CSR" button\
    **THEN** the system downloads the CSR file in PEM format for that participant
3. **GIVEN** that I am a user with the IATTR_M role\
    **WHEN** I click the "Upload CSR" button\
    **THEN** a file upload dialog opens allowing me to select a PEM-formatted CSR file
4. **GIVEN** that I am a user with the IATTR_M role\
    **AND** I upload a valid PEM-formatted CSR file\
    **WHEN** I confirm the upload\
    **THEN** the CSR is sent to the Dataspace Governance Authority agent\
    **AND** I receive a confirmation notification saying "CSR Uploaded successfully"\
    **AND** the CSR is replaced for that participant
5. **GIVEN** that I am a user with the IATTR_M role\
    **AND** I upload an invalid file (non-PEM or malformed CSR)\
    **WHEN** I confirm the upload\
    **THEN** the system shows the error message "Invalid or malformed CSR"\
    **AND** the CSR is not replaced

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10592 - Dataspace Governance Authority - Actions on participant's credentials](../README.md) (Epic)

