<!--
key: SIMPL-20362
type: Story
summary: "[UI] [IMPROVEMENT] User Management page"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-19579]
created: 2025-11-05
updated: 2026-12-01
-->

# SIMPL-20362 - [UI] [IMPROVEMENT] User Management page

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1290](../../../README.md) (L1) › [SIMPL-1689](../../README.md) (L2) › [SIMPL-19579](../README.md) (Epic) › SIMPL-20362 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story is an improvement on the development covered by SIMPL-4512 and SIMPL-9113.*

*The improvement covered by this user story consists of adding a new column, Status (identifying the status of the user, if enabled or disabled) and renaming the current heading User Roles to Actions.*

---

**As a**

Participant user with the Tier 1 user and role manager role (T1UAR_M) in the User Management page

**I want to**

see a table list of users with these headings:

Email

First Name

Last Name

Username

Status

Actions

**So that**

I view the paginated list of users defined in my Participant's Agent

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I view the User Management page\
    **THEN** the page displays a paginated table with the updated column headings: "Email", "First Name", "Last Name", "Username", "Status", "Actions"
2. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I view the paginated table on the User Management page\
    **THEN** the table displays a paginated list of roles with their corresponding values for "Email", "First Name", "Last Name", "Username", "Status", and "Actions" contains icons for updating and deleting the user

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19579 - End users management](../README.md) (Epic)

