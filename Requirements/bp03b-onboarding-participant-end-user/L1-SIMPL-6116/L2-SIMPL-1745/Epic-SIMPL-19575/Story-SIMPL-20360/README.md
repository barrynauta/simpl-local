<!--
key: SIMPL-20360
type: Story
summary: "[UI] Participant deletes a role of the Participant's Agent"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-19575]
created: 2025-11-05
updated: 2026-12-01
-->

# SIMPL-20360 - [UI] Participant deletes a role of the Participant's Agent

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-6116](../../../README.md) (L1) › [SIMPL-1745](../../README.md) (L2) › [SIMPL-19575](../README.md) (Epic) › SIMPL-20360 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Participant user with the Tier 1 user and role manager role (T1UAR_M) in the Role Management page, viewing the Role table list

**I want to**

via the UI, delete a role from the list using a DELETE button

**So that**

the role is permanently deleted and can't be used to perform further logins into the Participant's Agent

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with T1UAR_M role \
    **WHEN** I navigate to the Role Management page,\
    **THEN** for each row in the Roles list table, the Actions column displays a delete icon
2. **GIVEN** I am an authenticated user with T1UAR_M role, navigating to the Role Management page\
    **WHEN** I click the delete icon on a Role displayed in the table\
    **THEN** a confirmation dialog is displayed, asking to confirm the removal of the Role.
3. **GIVEN** I am an authenticated user with T1UAR_M role, deleting an existing role in the Role Management page,\
    **WHEN** I confirm the delete action by clicking the 'Ok' button\
    **THEN** the page calls DELETE /tier1/v2/roles/{roleId} with a request param roleId corresponding to the unique id of the role I selected\
    **AND** the deleted role is no longer visible in the Role Management table
4. **GIVEN** I am an authenticated user with T1UAR_M role, deleting an existing role in the Role Management page,\
    **WHEN** I cancel the delete action\
    **THEN** the page closes the dialog and returns to the Role Management page without performing any calls to the backend.
5. **GIVEN** I am an authenticated user with T1UAR_M role, deleting an existing role in the Role Management page,\
    **AND** I confirm the delete action\
    **WHEN** the backend operation fails\
    **THEN** an error message is displayed\
    **AND** the role is not deleted until the action is retried successfully.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19575 - Dataspace Participant - Roles management](../README.md) (Epic)

