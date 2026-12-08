<!--
key: SIMPL-20355
type: Story
summary: "[UI] Participant creates new role in the Participant's Agent"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-19575]
created: 2025-11-05
updated: 2026-12-02
-->

# SIMPL-20355 - [UI] Participant creates new role in the Participant's Agent

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-6116](../../../README.md) (L1) › [SIMPL-1745](../../README.md) (L2) › [SIMPL-19575](../README.md) (Epic) › SIMPL-20355 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Participant user with the Tier 1 user and role manager role (T1UAR_M) in the Role Management page

**I want to**

create a new role in my participant's Agent

**So that**

the new role can be used and assigned to end users

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I view the Role Management page\
    **THEN** the page displays a "Create new role" button alongside the other information
2. **GIVEN** I am an authenticated user with T1UAR_M role, navigating to the Role Management page\
    **WHEN** I click the "Create new role" button\
    **THEN** I should see a page with a form containing the following input fields:\
     code\
     *name \**\
     description\
    and a table to manage the assignment of identity attributes to the selected role\
    along with the Save and Cancel buttons
3. **GIVEN** I am an authenticated user with T1UAR_M role, creating a new role in the Role Management page,\
    **AND** I fill the form with the required information\
    **WHEN** I click the Save button\
    **THEN** the page calls POST /tier1/v2/roles with a request body including the information provided in the form\
    **AND** the new role is listed in the Role Management table
4. **GIVEN** I am an authenticated user with T1UAR_M role, creating a new role in the Role Management page,\
    **WHEN** I don't fill in the form with the required information\
    **THEN** the Save button is disabled
5. **GIVEN** I am an authenticated user with T1UAR_M role, creating a new role in the Role Management page,\
    **WHEN** I click the Cancel button\
    **THEN** the page closes the form and returns to the Role Management page without performing any calls to the backend.
6. **GIVEN** I am an authenticated user with T1UAR_M role, creating a new role in the Role Management page,\
    **AND** I fill the form with the required information\
    **AND** I click the Save button\
    **WHEN** the backend operation fails\
    **THEN** an error message is displayed\
    **AND** the role is not created until the action is retried successfully.

*\* The backend implementation will override the Name values with the Code values.*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19575 - Dataspace Participant - Roles management](../README.md) (Epic)

