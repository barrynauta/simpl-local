<!--
key: SIMPL-21589
type: Story
summary: "[UI] [IMPROVEMENT] Participant changes the user status"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-19579]
created: 2025-12-01
updated: 2026-12-01
-->

# SIMPL-21589 - [UI] [IMPROVEMENT] Participant changes the user status

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1290](../../../README.md) (L1) › [SIMPL-1689](../../README.md) (L2) › [SIMPL-19579](../README.md) (Epic) › SIMPL-21589 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story describes the feature for enabling and disabling an end user. This represents an improvement of the functionality introduced in user story SIMPL-20363.*

---

**As a**

Participant user with the Tier 1 user and role manager role (T1UAR_M) in the User Management page, updating a user listed in the User table list

**I want to**

via an UI, disable or enable a user, by updating its status

**So that**

I can control if they can or not perform operations in the Participant's Agent

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with T1UAR_M role, navigating to the User Management page\
    **WHEN** I click the update icon on a User displayed in the table\
    **THEN** I should see a page with a form containing the following input fields:\
     Email address\
     First Name\
     Last Name\
     Username\
     Status \
     Roles\
    **AND** Status field is editable\
    **AND** the Save button is initially disabled
2. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** the page showing the details of a user is displayed\
    **WHEN** I modify at least one field in the form\
    **THEN** the Save button becomes enabled
3. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** the page showing the details of a user is displayed\
    **WHEN** no changes are made to the form\
    **THEN** the Save button remains disabled
4. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** the page showing the details of a user is displayed\
    **WHEN** I change the status of the user\
    **AND** I click the Save button\
    **THEN** the page calls PUT /tier1/v2/users/{userId} with a request body including the information provided in the form and a request parameter userId corresponding to the unique id of the user I selected\
    **AND** a success message is displayed\
    **AND** the status of the user is updated according to the API request

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19579 - End users management](../README.md) (Epic)

