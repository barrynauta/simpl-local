<!--
key: SIMPL-15665
type: Story
summary: "[UI] Participant installs a credential from the keypair detail view"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2156]
created: 2025-07-15
updated: 2026-12-01
-->

# SIMPL-15665 - [UI] Participant installs a credential from the keypair detail view

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-2156](../README.md) (Epic) › SIMPL-15665 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user with the Tier 2 setup administration (ONBOARDER_M) role, on the keypair detail view in the participant agent settings page

**I want to**

initiate the installation of a selected credential from the credentials list

**So that**

I continue communicating in the dataspace

**Acceptance Criteria:**

1. **GIVEN** that I am a user with the ONBOARDER_M role\
    **WHEN** I view the credentials list in the keypair detail view\
    **THEN** each row in the table includes an install action icon that represents the option to initiate the installation of that credential
2. **GIVEN** that I am a user with the ONBOARDER_M role\
    **WHEN** I attempt to trigger the install action for a credential with a status other than VALID or the currently active one\
    **THEN** the install action is visually disabled or inactive\
    **AND** installation is prevented for that credential
3. **GIVEN** that the install action is disabled for a non-installable credential\
    **WHEN** I hover over the disabled install icon\
    **THEN** a tooltip is displayed with the message: "This credential cannot be installed"
4. **GIVEN** that I am a user with the ONBOARDER_M role\
    **WHEN** I hover over an active install action icon (i.e., for a credential in VALID status that is not already installed)\
    **THEN** a tooltip is displayed with the message: "Install credential"
5. **GIVEN** that I am a user with the ONBOARDER_M role\
    **WHEN** I activate the install action for a credential with a VALID status\
    **THEN** a confirmation modal is displayed asking the user to confirm the credential installation\
    **AND** the installation process begins only once the confirmation is explicitly accepted
6. **GIVEN** that I am a user with the ONBOARDER_M role\
    **AND** I have confirmed the credential installation\
    **WHEN** the installation process concludes\
    **THEN** a confirmation message is shown
7. **GIVEN** that I am a user with the ONBOARDER_M role\
    **AND** I have confirmed the credential installation\
    **WHEN** the installation process fails (e.g., due to network, validation, or backend errors)\
    **THEN** an error message is shown to the user\
    **AND** the user is allowed to retry the installation action once the issue is resolved

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2156 - Participant requests and installs new credentials](../README.md) (Epic)

