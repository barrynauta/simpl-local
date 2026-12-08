<!--
key: SIMPL-18694
type: Story
summary: "[UI][IMPROVEMENT] Participant provides a reason when uploading and installing credentials"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-16064]
created: 2025-09-25
updated: 2026-12-01
-->

# SIMPL-18694 - [UI][IMPROVEMENT] Participant provides a reason when uploading and installing credentials

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2953](../../../README.md) (L1) › [SIMPL-2949](../../README.md) (L2) › [SIMPL-16064](../README.md) (Epic) › SIMPL-18694 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story extends SIMPL-17959, which originally defined the UI for installing a credential into a participant agent. The present improvement introduces the ability to include a “reason” field in the same UI*

**As a**

dataspace participant user with Tier 2 setup administration role (ONBOARDER_M) in the Participant agent settings page

**I want to**

provide a mandatory free-text reason when I upload and install new credentials

**So that**

the install action includes a human explanation that is passed to the backend API and written to the process output

**Acceptance Criteria:**

1. **GIVEN** I am logged in with the ONBOARDER_M role\
    **AND** I am on the participant agent settings page\
    **WHEN** I click the "Install Credentials" button\
    **THEN** a modal opens containing:
    1. an upload field to select a PEM-encoded credential file
    2. a free-text input field for the reason related to the action
    3. an "Upload Credentials" button
2. **GIVEN** I am logged in with the ONBOARDER_M role\
    **AND** the modal is displayed\
    **WHEN** the reason text field is empty\
    **AND** the upload field to select a PEM-encoded credential file is not yet used to upload a credential\
    **THEN** the Confirm button remains disabled\
    **AND** it becomes enabled only once a PEM-encoded credential file and at least one character is entered in the field.
3. **GIVEN** I am logged in with the ONBOARDER_M role\
    **AND** I am on the participant agent settings page\
    **AND** the modal to upload the credentials is open\
    **WHEN** I type text into the reason\
    **AND** I select a valid PEM credential file\
    **THEN** clicking "Upload Credentials" invokes POST /credentials with body containing also the populated reason field

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16064 - Participant logs credential actions](../README.md) (Epic)

