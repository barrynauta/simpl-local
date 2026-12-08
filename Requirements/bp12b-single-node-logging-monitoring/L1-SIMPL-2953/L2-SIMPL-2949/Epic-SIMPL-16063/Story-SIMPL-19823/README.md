<!--
key: SIMPL-19823
type: Story
summary: "[UI][IMPROVEMENT] Dataspace Governance Authority provides a reason when revoking, suspending, or reactivating a participant's active credentials"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-16063]
created: 2025-10-22
updated: 2026-12-01
-->

# SIMPL-19823 - [UI][IMPROVEMENT] Dataspace Governance Authority provides a reason when revoking, suspending, or reactivating a participant's active credentials

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2953](../../../README.md) (L1) › [SIMPL-2949](../../README.md) (L2) › [SIMPL-16063](../README.md) (Epic) › SIMPL-19823 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story extends SIMPL-10533, which originally defined the UI functionality for revoking, suspending and reactivating participant active credentials from the Participants Management page.*

*The present improvement enhances that functionality by introducing the ability to include a free-text “reason” when performing any of these credential actions.*

**As a**

Dataspace Governance Authority user with the Tier 2 identity attributes manager (IATTR_M) role, in the Participants Management page, viewing the participant detail information page

**I want to**

provide a mandatory free-text reason when revoking, suspending, or reactivating a participant's active credentials

**So that**

each action includes a human-readable justification that is passed to the backend API and logged for traceability

**Acceptance Criteria:**

1. **GIVEN** that I am a user with the IATTR_M role\
    **AND** I am viewing the Participant Detail Page in the Dataspace Governance Authority\
    **WHEN** I access the Credentials section for the participant\
    **THEN** I see the following contextual actions available next to the "Renew credentials" button for the active \[REDACTED\] Revoke credentials
    1. Suspend credentials (only if the active credential is in status VALID)
    2. Reactivate credentials (only if the active credential is in status SUSPENDED).
2. **GIVEN** that I am a user with the IATTR_M role\
    **AND** I select any credential management action (Revoke, Suspend, or Reactivate)\
    **WHEN** the confirmation modal for the selected action is displayed\
    **THEN** it includes:
    1. A message explaining what the user is going to apply (action-specific).
    2. A mandatory free-text input field labelled "Reason", with a maximum length of 1024 characters, to describe the justification for the action.
    3. A primary action button with a label depending on the selected action:
        1. “Suspend” for the suspend action
        2. “Reactivate” for the reactivate action
    4. A Cancel buttons.
3. **GIVEN** that I am a user with the IATTR_M role\
    **AND** the confirmation modal for one of the credential management actions (Revoke, Suspend, or Reactivate) is displayed\
    **WHEN** I enter a reason in the free-text field\
    **AND** I click Confirm\
    **THEN** the page calls PATCH /credentials/{credentialId} with a request body including the populated reason property\
    **AND** the credential row updates to reflect the new status\
    **AND** a success notification confirms that the operation was applied\
    **AND** the credential status is updated according to the selected action:
    1. REVOKED for “Revoke credential”;
    2. SUSPENDED for “Suspend credential”;
    3. VALID for “Reactivate credential.”
4. **GIVEN** that I am a user with the IATTR_M role\
    **AND** the confirmation modal is displayed\
    **WHEN** the Reason text field is empty\
    **THEN** the Confirm button remains disabled\
    **AND** it becomes enabled only once at least one character is entered in the field.
5. **GIVEN** that I am a user with the IATTR_M role\
    **AND** I confirm any of the credential management actions (Revoke, Suspend, or Reactivate)\
    **WHEN** the backend operation fails\
    **THEN** an error message is displayed to the user\
    **AND** the user remains on the Participant Detail Page\
    **AND** the credential status is not changed until the action is retried successfully.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16063 - Governance Authority logs credential actions](../README.md) (Epic)

