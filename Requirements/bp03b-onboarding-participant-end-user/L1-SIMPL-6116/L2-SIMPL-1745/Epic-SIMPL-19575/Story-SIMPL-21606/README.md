<!--
key: SIMPL-21606
type: Story
summary: "[UI] [IMPROVEMENT] Update Role Management table columns"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-19575]
created: 2025-12-01
updated: 2026-12-01
-->

# SIMPL-21606 - [UI] [IMPROVEMENT] Update Role Management table columns

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-6116](../../../README.md) (L1) › [SIMPL-1745](../../README.md) (L2) › [SIMPL-19575](../README.md) (Epic) › SIMPL-21606 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

This user story is an improvement on the development covered by SIMPL-20354

*The improvement covered by this user story consists of adding new columns for Enabled and Built-In*

---

**As a**

Participant user with the Tier 1 user and role manager role (T1UAR_M) in the Role Management page

**I want to**

see a table list of roles with these headings:

Name

Code

Description

Enabled

Built-In

Actions

**So that**

I can have a clear overview of all roles configured for my Participant’s agents, which allows me to manage them properly and ensure access control and compliance.

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I view the Role Management page\
    **THEN** the page displays a paginated table with the updated column headings: "Name", "Code", "Description", "Enabled", "Built-In", "Actions"
2. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I view the paginated table on Role Management page\
    **THEN** the table displays a paginated list of roles with their corresponding values for "Name", "Code", "Description", "Enabled", "Built-In", "Actions" \
    **AND** the "Actions" column contains icons for updating and deleting the role\
    **AND** icons in the "Actions" column are not displayed for built-in roles

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19575 - Dataspace Participant - Roles management](../README.md) (Epic)

