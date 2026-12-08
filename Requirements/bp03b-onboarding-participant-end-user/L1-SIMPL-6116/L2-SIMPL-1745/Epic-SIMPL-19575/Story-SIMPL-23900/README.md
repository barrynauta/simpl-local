<!--
key: SIMPL-23900
type: Story
summary: "[IMPROVEMENT] [UI] Participant updates a role of the Participant's Agent"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-19575]
created: 2026-02-11
updated: 2026-12-01
-->

# SIMPL-23900 - [IMPROVEMENT] [UI] Participant updates a role of the Participant's Agent

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-6116](../../../README.md) (L1) › [SIMPL-1745](../../README.md) (L2) › [SIMPL-19575](../README.md) (Epic) › SIMPL-23900 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story is an improvement of SIMPL-20358 to enable the 'name' field.*

---

**As a**

Participant user with the Tier 1 user and role manager role (T1UAR_M) in the Role Management page, viewing the Role table list

**I want to**

be able to update any Role displayed on the Role Management page, by having and using an UPDATE button for each Role created

**So that**

end users with that role assigned will inherit the updated role information

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I navigate to the Role Management page,\
    **THEN** the "Actions" column contains icon for updating the role\
    **AND** icon in the "Action" column is not displayed for built-in roles
2. \[DEPRECATES AC2 of SIMPL-20358\]\
    **GIVEN** I am an authenticated user with T1UAR_M role, navigating to the Role Management page\
    **WHEN** I click the update icon on a role displayed in the table\
    **THEN** I should see a page with a form containing the following input fields:\
     code (read-only field)\
     name \
     description\
    and a table to manage the assignment of identity attributes to the selected role\
    displaying the corresponding values of the selected role,\
    along with the Save and Cancel buttons
3. **GIVEN** I am an authenticated user with T1UAR_M role, updating an existing role in the Role Management page,\
    **WHEN** I click the Save button\
    **THEN** the page calls PUT /tier1/v2/roles/{roleId} with a request body including the information provided in the form and a request parameter roleId corresponding to the unique id of the role I selected\
    **AND** a success message is displayed
4. **GIVEN** I am an authenticated user with T1UAR_M role, updating an existing role in the Role Management page,\
    **WHEN** I click the Cancel button\
    **THEN** the page closes the form and returns to the Role Management page without performing any calls to the backend.
5. **GIVEN** I am an authenticated user with T1UAR_M role, updating an existing role in the Role Management page,\
    **AND** I click the Save button\
    **WHEN** the backend operation fails\
    **THEN** an error message is displayed\
    **AND** the role is not updated until the action is retried successfully.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19575 - Dataspace Participant - Roles management](../README.md) (Epic)

