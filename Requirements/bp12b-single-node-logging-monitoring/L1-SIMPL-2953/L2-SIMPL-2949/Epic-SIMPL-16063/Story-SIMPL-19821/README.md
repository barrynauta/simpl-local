<!--
key: SIMPL-19821
type: Story
summary: "[UI][IMPROVEMENT] Dataspace Governance Authority provides a reason when revoking a participant's credentials from the participant list"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-16063]
created: 2025-10-22
updated: 2026-12-01
-->

# SIMPL-19821 - [UI][IMPROVEMENT] Dataspace Governance Authority provides a reason when revoking a participant's credentials from the participant list

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2953](../../../README.md) (L1) › [SIMPL-2949](../../README.md) (L2) › [SIMPL-16063](../README.md) (Epic) › SIMPL-19821 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story extends SIMPL-5593, which originally defined the UI for revoking the participant's active credential. The present improvement introduces the ability to include a “reason” field in the same UI.*

**As a**

Dataspace Governance Authority user with the Tier 2 identity attributes manager (IATTR_M) role, on the Participants Management page, viewing the onboarded participants table list

**I want to**

provide a madatory free-text reason when I revoke a participant's credentials

**So that**

the action includes a human-readable justification that is passed to the backend API and logged for traceability

**Acceptance Criteria:**

1. **GIVEN** that I am a user with the IATTR_M role\
    **AND** the Participants Management page with the onboarded participants table is displayed\
    **AND** there is a participant in the table that currently has the active credential valid or suspended\
    **WHEN** I select "Revoke credentials" from the actions menu for that participant\
    **THEN** a confirmation modal is displayed containing:
    1. A message explaining what the user is going to apply;
    2. A mandatory free-text input field labelled "Reason", with a maximum length of 1024 characters, for entering an explanation of the revocation;
    3. Confirm and Cancel buttons.
2. **GIVEN** that I am a user with the IATTR_M role\
    **AND** I confirm the revocation\
    **WHEN** I have entered a reason in the input field\
    **THEN** the page calls PATCH /credentials/{credentialId}\
    **AND** the request body includes the populated reason property\
    **AND** the participant’s credential status updates to REVOKED\
    **AND** the participant row in the table reflects the revoked state\
    **AND** the participant is permanently prevented from interacting with other dataspace participants\
    **AND** a success notification confirms that the revocation was applied.
3. **GIVEN** that I am a user with the IATTR_M role\
    **AND** the confirmation modal is displayed\
    **WHEN** the Reason text field is empty\
    **THEN** the Confirm button remains disabled\
    **AND** it becomes enabled only once at least one character is entered in the field.
4. **GIVEN** that I am a user with the IATTR_M role\
    **AND** I confirm the revocation action\
    **WHEN** the backend operation fails\
    **THEN** an error message is displayed to the user\
    **AND** the user remains on the Participants Management page\
    **AND** the participant’s credential status is not changed until the action is retried successfully.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16063 - Governance Authority logs credential actions](../README.md) (Epic)

