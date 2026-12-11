<!--
key: SIMPL-19575
type: Epic
summary: Dataspace Participant - Roles management
status: Defined
priority: Low
epic_name: Dataspace Participant - Roles management
impact_on: Requirements
requirement_type: [Functional]
business_process: ["3_Onboarding_of_a_new_Dataspace_Participant_(TI,TII)"]
parents: [SIMPL-1745]
children: [SIMPL-3991, SIMPL-4504, SIMPL-4510, SIMPL-4511, SIMPL-19892, SIMPL-19893, SIMPL-19894, SIMPL-19895, SIMPL-19897, SIMPL-20354, SIMPL-20355, SIMPL-20358, SIMPL-20360, SIMPL-21598, SIMPL-21601, SIMPL-21605, SIMPL-21606, SIMPL-21607, SIMPL-23057, SIMPL-23900]
created: 2025-10-15
updated: 2026-12-01
-->

# SIMPL-19575 - Dataspace Participant - Roles management

> **Trace:** [BP03B · SIMPL-10766](../../../README.md) (L0) › [SIMPL-6116](../../README.md) (L1) › [SIMPL-1745](../README.md) (L2) › SIMPL-19575 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Impact on: **Requirements** · Business Process: **3_Onboarding_of_a_new_Dataspace_Participant\_(TI,TII)**
>
> Epic Name: **Dataspace Participant - Roles management**

<!-- field: description -->
## Description

**As a**

dataspace participant

**I want to**

manage roles of my Simpl-Open Agent

**so that**

I can ensure that the roles of my Participant Agent are configured correctly to maintain security

**Acceptance Criteria**

1. **GIVEN** that I am a Dataspace Participant user with the appropriate role\
    **WHEN** I create a role\
    **THEN** I can assign the new role to the end users in my Participant Agent
2. **GIVEN** that I am a Dataspace Participant user with the appropriate role\
    **WHEN** I update a role by changing its related information \
    **THEN** end users with that role assigned will inherit the updated role information
3. **GIVEN** that I am a Dataspace Participant user with the appropriate role\
    **WHEN** I delete a role\
    **THEN** the role is permanently deleted from the Participant Agent
4. **GIVEN** that I am a Dataspace Participant user with the appropriate role\
    **WHEN** I disable a role\
    **THEN** the role is not assignable to end users
5. **GIVEN** that I am a Dataspace Participant user with the appropriate role\
    **WHEN** I enable a role\
    **THEN** the role is assignable to end users

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1745 - Roles management operations](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-3991 - Management API for Tier1 roles](Story-SIMPL-3991/README.md) (Story)
- 🔗 [SIMPL-4504 - \[UI\] Agent roles information page](Story-SIMPL-4504/README.md) (Story)
- 🔗 [SIMPL-4510 - \[UI\] Agent roles information page - filtering](Story-SIMPL-4510/README.md) (Story)
- 🔗 [SIMPL-4511 - \[UI\] Agent roles information page - ordering](Story-SIMPL-4511/README.md) (Story)
- 🔗 [SIMPL-19892 - \[API\] \[IMPROVEMENT\] Participant retrieves the list of Participant's Agent roles](Story-SIMPL-19892/README.md) (Story)
- 🔗 [SIMPL-19893 - \[API\] \[IMPROVEMENT\] Participant creates new role in the Participant's Agent](Story-SIMPL-19893/README.md) (Story)
- 🔗 [SIMPL-19894 - \[API\] \[IMPROVEMENT\] Participant retrieves a role of the Participant's Agent](Story-SIMPL-19894/README.md) (Story)
- 🔗 [SIMPL-19895 - \[API\] \[IMPROVEMENT\] Participant deletes a role of the Participant's Agent](Story-SIMPL-19895/README.md) (Story)
- 🔗 [SIMPL-19897 - \[API\] \[IMPROVEMENT\] Participant updates a role of the Participant's Agent](Story-SIMPL-19897/README.md) (Story)
- 🔗 [SIMPL-20354 - \[UI\] \[IMPROVEMENT\] Update Role Management table columns](Story-SIMPL-20354/README.md) (Story)
- 🔗 [SIMPL-20355 - \[UI\] Participant creates new role in the Participant's Agent](Story-SIMPL-20355/README.md) (Story)
- 🔗 [SIMPL-20358 - \[UI\] Participant updates a role of the Participant's Agent](Story-SIMPL-20358/README.md) (Story)
- 🔗 [SIMPL-20360 - \[UI\] Participant deletes a role of the Participant's Agent](Story-SIMPL-20360/README.md) (Story)
- 🔗 [SIMPL-21598 - \[API\] \[IMPROVEMENT\] Participant enables or disables a role](Story-SIMPL-21598/README.md) (Story)
- 🔗 [SIMPL-21601 - \[API\] \[IMPROVEMENT\] Participant specifies the role name](Story-SIMPL-21601/README.md) (Story)
- 🔗 [SIMPL-21605 - \[API\] \[IMPROVEMENT\] Participant manages built-in roles](Story-SIMPL-21605/README.md) (Story)
- 🔗 [SIMPL-21606 - \[UI\] \[IMPROVEMENT\] Update Role Management table columns](Story-SIMPL-21606/README.md) (Story)
- 🔗 [SIMPL-21607 - \[UI\] \[IMPROVEMENT\] Participant enables or disables a role in the Participant's Agent](Story-SIMPL-21607/README.md) (Story)
- 🔗 [SIMPL-23057 - \[API\] \[IMPROVEMENT\] Participant retrieves the list of Participant's Agent roles](Story-SIMPL-23057/README.md) (Story)
- 🔗 [SIMPL-23900 - \[IMPROVEMENT\] \[UI\] Participant updates a role of the Participant's Agent](Story-SIMPL-23900/README.md) (Story)

