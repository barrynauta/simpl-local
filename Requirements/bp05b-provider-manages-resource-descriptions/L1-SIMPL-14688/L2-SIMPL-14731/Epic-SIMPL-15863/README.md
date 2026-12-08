<!--
key: SIMPL-15863
type: Epic
summary: A Provider adds common metadata to a new Resource description via UI
status: Defined
priority: Medium
epic_name: A Provider adds common metadata to a new Resource description via UI
requirement_type: [Functional]
parents: [SIMPL-14731]
children: [SIMPL-232, SIMPL-18343]
created: 2025-07-21
updated: 2026-12-01
-->

# SIMPL-15863 - A Provider adds common metadata to a new Resource description via UI

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14688](../../README.md) (L1) › [SIMPL-14731](../README.md) (L2) › SIMPL-15863 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider adds common metadata to a new Resource description via UI**

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Provider end user |
| I want | to add common metadata to a new resource description via UI |
| so that | I can ensure that the new resource description includes all relevant information to be compliant with the data space schema. |

### Acceptance criteria

| Scenario | A Provider end user adds common metadata to a new resource description via UI |
| --- | --- |
| Given | I am authenticated as a Provider end user  |
| and  | I have a role authorising the management of Resource Descriptions |
| and | I am creating a new resource description |
| when | I reach the step "Common metadata" in the wizard |
| then | I can add common metadata as defined in the schema of the selected resource type to the new resource description. |
|   |   |
| Scenario | A Provider end user finishes adding common metadata to a new resource description via UI |
| Given | I am authenticated as a Provider end user  |
| and  | I have a role authorising the management of Resource Descriptions |
| and | I am creating a new resource description |
| when | I reach the step "Common metadata" in the wizard |
| and | I have added common metadata to the new resource description |
| then | I can navigate to the next step in the wizard. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14731 - A Provider adds common metadata to a new Resource description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-232 - \[UI\] Displaying Self-description Fields in the UI - SD Tool](Story-SIMPL-232/README.md) (Story)
- 🔗 [SIMPL-18343 - \[UI\] Provider adds metadata property groups to a new Resource description](Story-SIMPL-18343/README.md) (Story)

