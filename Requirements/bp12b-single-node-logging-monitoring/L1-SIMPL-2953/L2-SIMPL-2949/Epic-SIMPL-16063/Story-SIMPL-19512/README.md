<!--
key: SIMPL-19512
type: Story
summary: "[UI][IMPROVEMENT] Dataspace Governance Authority provides a reason when suspending or reactivating a participant"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-16063]
created: 2025-10-14
updated: 2026-12-01
-->

# SIMPL-19512 - [UI][IMPROVEMENT] Dataspace Governance Authority provides a reason when suspending or reactivating a participant

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2953](../../../README.md) (L1) › [SIMPL-2949](../../README.md) (L2) › [SIMPL-16063](../README.md) (Epic) › SIMPL-19512 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story extends SIMPL-10533, which originally defined the UI for displaying onboarded participants and managing their active credential actions (revoke or suspend/reactivate).*

*The present improvement focuses specifically on the suspension and reactivation functionalities, introducing the ability for the user to provide a free-text “reason” when performing these actions.*

**As a**

Dataspace Governance Authority user with the Tier 2 identity attributes manager (IATTR_M) role, on the Participants Management page, viewing the onboarded participants table list

**I want to**

provide a mandatory free-text reason when I suspend or reactivate a participant's access

**So that**

the action includes a human-readable justification that is passed to the backend API and logged for traceability

**Acceptance Criteria:**

1. **GIVEN** that I am a user with the IATTR_M role\
    **WHEN** I access the onboarded participants table on the Participants Management page\
    **THEN** each participant row includes an "Actions" menu or button group\
    **AND** this includes the following actions based on the participant’s active credential status:
    1. Suspend active credential (if the participant’s active credential is in status VALID)
    2. Reactivate the active credential (if the participant’s active credential is in status SUSPENDED).
2. **GIVEN** that I am a user with the IATTR_M role\
    **AND** I select an action affecting the participant’s active credential (Suspend or Reactivate)\
    **WHEN** the confirmation modal for the selected action is displayed\
    **THEN** it includes:
    1. A message explaining what the user is going to apply (action-specific).
    2. A mandatory free-text input field labeled "Reason", with a maximum length of 1024 characters, for entering an explanation of the action.
    3. A primary action button with a label depending on the selected action:
        1. “Suspend” for the suspend action
        2. “Reactivate” for the reactivate action
    4. A Cancel button.
3. **GIVEN** that I am a user with the IATTR_M role\
    **AND** the confirmation modal for suspending or reactivating a participant’s active credential is displayed\
    **WHEN** I enter a reason in the free-text field\
    **AND** I click the primary action button (“Suspend” or “Reactivate”)\
    **THEN** the page calls PATCH /credentials/{credentialId} with a request body including the populated reason property\
    **AND** the participant row in the table updates to reflect the new credential status\
    **AND** a success notification confirms that the operation was applied\
    **AND** the called API writes a structured log line to the process output containing the reason, so that log ingestion mechanisms can capture it for audit and traceability\
    **AND** the credential status is updated according to the selected action:
    1. SUSPENDED for “Suspend active credential”;
    2. VALID for “Reactivate active credential”.
4. **GIVEN** that I am a user with the IATTR_M role\
    **AND** the confirmation modal is displayed\
    **WHEN** the Reason text field is empty\
    **THEN** the Confirm button remains disabled\
    **AND** it becomes enabled only once at least one character is entered in the field.
5. **GIVEN** that I am a user with the IATTR_M role\
    **AND** I confirm any action on the participant’s active credential (Suspend or Reactivate)\
    **WHEN** the backend operation fails\
    **THEN** an error message is displayed to the user\
    **AND** the user remains on the Participants Management page\
    **AND** the participant’s credential status is not changed until the action is retried successfully.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16063 - Governance Authority logs credential actions](../README.md) (Epic)

