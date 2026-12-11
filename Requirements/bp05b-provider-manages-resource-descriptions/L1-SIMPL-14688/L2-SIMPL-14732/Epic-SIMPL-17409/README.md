<!--
key: SIMPL-17409
type: Epic
summary: A Provider adds resource type specific metadata to a new Resource description via UI
status: Defined
priority: Medium
epic_name: A Provider adds resource type specific metadata to a new Resource description via UI
requirement_type: [Functional]
business_process: [5_A_provider_adds_a_new_Resource_to_Dataspace]
parents: [SIMPL-14732]
children: [SIMPL-18344, SIMPL-20969, SIMPL-21590]
created: 2025-08-26
updated: 2026-12-01
-->

# SIMPL-17409 - A Provider adds resource type specific metadata to a new Resource description via UI

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14688](../../README.md) (L1) › [SIMPL-14732](../README.md) (L2) › SIMPL-17409 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **5_A_provider_adds_a_new_Resource_to_Dataspace**
>
> Epic Name: **A Provider adds resource type specific metadata to a new Resource description via UI**

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Provider end user |
| I want | to add resource type specific metadata to a new resource description via UI |
| so that | I can ensure that the new resource description includes all relevant information to be compliant with the data space schema of the selected resource type. |

### Acceptance criteria

| Scenario | A Provider adds resource type specific metadata to a new Resource description via UI |
| --- | --- |
| Given | I am authenticated as a Provider end user  |
| and  | I have a role authorising the management of Resource Descriptions |
| and | I am creating a new resource description |
| when | I reach the step "Resource type specific metadata" in the wizard |
| then | I can add resource type specific metadata as defined in the schema of the selected resource type to the new resource description. |
| — | — |
| Scenario | A Provider finishes adding resource type specific metadata to a new Resource description via UI |
| Given | I am authenticated as a Provider end user  |
| and  | I have a role authorising the management of Resource Descriptions |
| and | I am creating a new resource description |
| when | I reach the step "Resource type specific metadata" in the wizard |
| and | I have added resource type specific metadata to the new resource description |
| then | I can navigate to the next step in the wizard. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14732 - A Provider adds resource type specific metadata to a new Resource description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-18344 - \[UI\] Add data resource type specific metadata](Story-SIMPL-18344/README.md) (Story)
- 🔗 [SIMPL-20969 - \[UI\] Add application resource type specific metadata](Story-SIMPL-20969/README.md) (Story)
- 🔗 [SIMPL-21590 - \[UI\] Add infrastructure resource type specific metadata](Story-SIMPL-21590/README.md) (Story)

