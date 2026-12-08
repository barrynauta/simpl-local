<!--
key: SIMPL-21607
type: Story
summary: "[UI] [IMPROVEMENT] Participant enables or disables a role in the Participant's Agent"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-19575]
created: 2025-12-01
updated: 2026-12-01
-->

# SIMPL-21607 - [UI] [IMPROVEMENT] Participant enables or disables a role in the Participant's Agent

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-6116](../../../README.md) (L1) › [SIMPL-1745](../../README.md) (L2) › [SIMPL-19575](../README.md) (Epic) › SIMPL-21607 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story is an improvement on the development covered by SIMPL-20358*

*The improvement covered by this user story consists of adding Enabled attribute to change the status of the role*

---

**As a**

Participant user with the Tier 1 user and role manager role (T1UAR_M) in the Role Management page, updating a non-built-in role

**I want to**

via a UI, enable or disable a role

**So that**

the role definitions can be kept aligned with my evolving organisation and security rules

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with T1UAR_M role, updating an existing role in the Role Management page,\
    **AND** I check the Enabled checkbox to enable a role\
    **WHEN** I click the Save button\
    **THEN** the page calls PUT /tier1/v2/roles/{roleId} with the request body containing the information provided in the form, including enabled equals to true, and a request parameter roleId corresponding to the unique id of the role I selected\
    **AND** the role is enabled according to the input provided\
    **AND** a success message is displayed
2. **GIVEN** I am an authenticated user with T1UAR_M role, updating an existing role in the Role Management page,\
    **AND** I uncheck the Enabled checkbox to disable a role\
    **WHEN** I click the Save button\
    **THEN** the page calls PUT /tier1/v2/roles/{roleId} with the request body containing the information provided in the form, including enabled equals to false, and a request parameter roleId corresponding to the unique id of the role I selected\
    **AND** the role is disabled according to the input provided\
    **AND** a success message is displayed

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19575 - Dataspace Participant - Roles management](../README.md) (Epic)

