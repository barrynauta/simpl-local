<!--
key: SIMPL-20363
type: Story
summary: "[UI] Participant updates a user of the Participant's Agent"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-19579]
created: 2025-11-05
updated: 2026-12-01
-->

# SIMPL-20363 - [UI] Participant updates a user of the Participant's Agent

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1290](../../../README.md) (L1) › [SIMPL-1689](../../README.md) (L2) › [SIMPL-19579](../README.md) (Epic) › SIMPL-20363 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Participant user with the Tier 1 user and role manager role (T1UAR_M) in the User Management page, viewing the User table list

**I want to**

be able to update the details of any User listed in the table, by having and using an UPDATE button

**So that**

end user can log into Participant's Agent and use Simpl-Open functionalities with updated configuration

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I navigate to the User Management page,\
    **THEN** for each row in the Users list table, the Actions column displays an update icon
2. **GIVEN** I am an authenticated user with T1UAR_M role, navigating to the User Management page\
    **WHEN** I click the update icon on a User displayed in the table\
    **THEN** I should see a page with a form containing the following input fields:\
     Email address\
     First Name\
     Last Name\
     Username (read-only field)\
     Status (read-only field) \*\
     Roles\
    displaying the corresponding values of the selected role, along with the Save and Cancel buttons
3. **GIVEN** I am an authenticated user with T1UAR_M role, updating an existing user in the User Management page,\
    **WHEN** I click the Save button\
    **THEN** the page calls PUT /tier1/v2/users/{userId} with a request body including the information provided in the form and a request parameter userId corresponding to the unique id of the user I selected\
    **AND** a success message is displayed
4. **GIVEN** I am an authenticated user with T1UAR_M role, updating an existing user in the User Management page,\
    **WHEN** I click the Cancel button\
    **THEN** the page closes the form and returns to the User Management page without performing any calls to the backend.
5. **GIVEN** I am an authenticated user with T1UAR_M role, updating an existing user in the User Management page,\
    **AND** I click the Save button\
    **WHEN** the backend operation fails\
    **THEN** an error message is displayed\
    **AND** the user is not updated until the action is retried successfully.

*\* The implementation of the enable/disable functionality has been postponed and will be managed in a dedicated user story.*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19579 - End users management](../README.md) (Epic)

