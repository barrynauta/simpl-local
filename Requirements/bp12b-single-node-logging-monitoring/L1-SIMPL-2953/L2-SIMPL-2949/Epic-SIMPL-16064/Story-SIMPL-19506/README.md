<!--
key: SIMPL-19506
type: Story
summary: "[UI][IMPROVEMENT] Participant provides a reason when installing a credential from the keypair detail view"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-16064]
created: 2025-10-14
updated: 2026-12-01
-->

# SIMPL-19506 - [UI][IMPROVEMENT] Participant provides a reason when installing a credential from the keypair detail view

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2953](../../../README.md) (L1) › [SIMPL-2949](../../README.md) (L2) › [SIMPL-16064](../README.md) (Epic) › SIMPL-19506 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story extends SIMPL-15665, which originally defined the UI for installing a credential into a participant agent from the keypair detail view. The present improvement introduces the ability to include a “reason” field in the same UI*

**As a**

dataspace participant user with Tier 2 setup administration role (ONBOARDER_M), on the keypair detail view in the participant agent settings page

**I want to**

provide a mandatory free-text reason when I confirm the installation of a credential from the credentials list

**So that**

the install action can include a human explanation that is passed to the backend API and logged for traceability

**Acceptance Criteria:**

1. **GIVEN** I am a user with the ONBOARDER_M role\
    **WHEN** I view the credentials list in the keypair detail view\
    **THEN** each row in the table includes an install action icon that represents the option to initiate the installation of that credential.
2. **GIVEN** I am a user with the ONBOARDER_M role\
    **WHEN** I attempt to trigger the install action for a credential with a status other than VALID or the currently Active one, which are disabled by default,\
    **THEN** the Install action is shown as disabled or inactive  \
    **AND** the install action cannot be performed.
3. **GIVEN** I am a user with the ONBOARDER_M role\
    **WHEN** I hover over an active install action icon (i.e., for a credential in VALID status that is not already installed)\
    **THEN** a tooltip is displayed with the message: "Install credential."
4. **GIVEN** I am a user with the ONBOARDER_M role\
    **WHEN** I activate the install action for a credential in VALID status\
    **THEN** a confirmation modal is displayed asking the user to confirm the credential installation\
    **AND** the modal includes:
    1. a summary of the selected credential (credential ID and issuance date).
    2. a free-text input field labelled "Reason" for the user to justify the installation.
    3. "Install Credential" and "Cancel" buttons.
5. **GIVEN** I am a user with the ONBOARDER_M role\
    **AND** I am in the confirmation modal\
    **WHEN** I enter text into the reason field\
    **AND** I click "Install Credential" button\
    **THEN** the request body sent to the backend includes the reason property with the entered text.
6. **GIVEN** I am a user with the ONBOARDER_M role\
    **AND** I have confirmed the credential installation\
    **WHEN** the installation process completes successfully\
    **THEN** a confirmation message is displayed indicating that the credential was installed successfully.
7. **GIVEN** I am a user with the ONBOARDER_M role\
    **AND** the confirmation modal is displayed\
    **WHEN** the reason text field is empty\
    **THEN** the "Install Credential" button remains disabled\
    **AND** it becomes enabled only once at least one character is entered in the field.
8. **GIVEN** I am a user with the ONBOARDER_M role\
    **AND** I have confirmed the credential installation\
    **WHEN** the installation process fails\
    **THEN** an error message is shown to the user\
    **AND** the user is allowed to retry the installation action once the issue is resolved.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16064 - Participant logs credential actions](../README.md) (Epic)

