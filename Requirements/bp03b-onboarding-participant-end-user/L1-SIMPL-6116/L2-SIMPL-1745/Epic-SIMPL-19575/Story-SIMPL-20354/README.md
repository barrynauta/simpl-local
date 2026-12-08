<!--
key: SIMPL-20354
type: Story
summary: "[UI] [IMPROVEMENT] Update Role Management table columns"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-19575]
created: 2025-11-05
updated: 2026-12-02
-->

# SIMPL-20354 - [UI] [IMPROVEMENT] Update Role Management table columns

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-6116](../../../README.md) (L1) › [SIMPL-1745](../../README.md) (L2) › [SIMPL-19575](../README.md) (Epic) › SIMPL-20354 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story is an improvement on the development covered by SIMPL-4504 and SIMPL-9113.*

*The improvement covered by this user story consists of adding a new column, Code (identifying the unique code of the role), to the table and renaming the current heading Details to Actions.*

---

**As a**

Participant user with the Tier 1 user and role manager role (T1UAR_M) in the Role Management page

**I want to**

see a table list of roles with these headings:

Name

Code

Description

Actions

**So that**

I can have a clear overview of all roles configured for my Participant’s agents, which allows me to manage them properly and ensure access control and compliance.

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I view the Role Management page\
    **THEN** the page displays a paginated table with the updated column headings: "Name", "Code", "Description", "Actions"
2. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I view the paginated table on Role Management page\
    **THEN** the table displays a paginated list of roles with their corresponding values for "Name \* ", "Code", "Description",\
    **AND** the "Actions" column contains icons for updating and deleting the role
3. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I view the paginated table on Role Management page\
    **AND** I specify search filters (code, name)\
    **THEN** the system filters the role table to display only the items that match the selected filter criteria.

*\* Backend implementation will set the 'Name' element with the same value as the 'Code' element.*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19575 - Dataspace Participant - Roles management](../README.md) (Epic)

