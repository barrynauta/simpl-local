<!--
key: SIMPL-20364
type: Story
summary: "[UI] Participant deletes a user of the Participant's Agent"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-19579]
created: 2025-11-05
updated: 2026-12-01
-->

# SIMPL-20364 - [UI] Participant deletes a user of the Participant's Agent

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1290](../../../README.md) (L1) › [SIMPL-1689](../../README.md) (L2) › [SIMPL-19579](../README.md) (Epic) › SIMPL-20364 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Participant user with the Tier 1 user and role manager role (T1UAR_M) in the User Management page, viewing the User table list

**I want to**

via the UI, delete a user from the list using a DELETE button

**So that**

the user is permanently deleted and can't be used to perform further logins into the Participant's Agent

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I navigate to the User Management page,\
    **THEN** for each row in the Users list table, the Actions column displays a delete icon
2. **GIVEN** I am an authenticated user with T1UAR_M role, navigating to the User Management page\
    **WHEN** I click the delete icon on a user displayed in the table\
    **THEN** a confirmation dialog is displayed, asking to confirm the removal of the user.
3. **GIVEN** I am an authenticated user with T1UAR_M role, deleting a user in the User Management page,\
    **WHEN** I confirm the delete action by clicking the 'Ok' button\
    **THEN** the page calls DELETE /tier1/v2/users/{userId} with a request param userId corresponding to the unique id of the user I selected\
    **AND** a success message is displayed
4. **GIVEN** I am an authenticated user with T1UAR_M role, deleting a user in the User Management page,\
    **WHEN** I cancel the delete action\
    **THEN** the page closes the dialog and returns to the User Management page without performing any calls to the backend.
5. **GIVEN** I am an authenticated user with T1UAR_M role, deleting a user in the User Management page,\
    **AND** I confirm the delete action\
    **WHEN** the backend operation fails\
    **THEN** an error message is displayed\
    **AND** the user is not deleted until the action is retried successfully.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19579 - End users management](../README.md) (Epic)

