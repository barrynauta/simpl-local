<!--
key: SIMPL-20969
type: Story
summary: "[UI] Add application resource type specific metadata"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-17409]
created: 2025-11-18
updated: 2026-12-01
-->

# SIMPL-20969 - [UI] Add application resource type specific metadata

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14732](../../README.md) (L2) › [SIMPL-17409](../README.md) (Epic) › SIMPL-20969 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Provider end user |
| I want | to add application resource type specific metadata to a new resource description via UI |
| so that | I can ensure that the new resource description includes all relevant information to be compliant with the data space schema of the selected resource type. |

### Acceptance criteria

| Scenario | A Provider adds application resource type specific metadata to a new Resource description via UI |
| --- | --- |
| Given | I am authenticated as a Provider end user  |
| and  | I have a role authorising the management of Resource Descriptions |
| and | I am creating a new resource description |
| when | I reach the step "Application metadata" in the wizard |
| then | I can add data resource type specific metadata as defined in the schema of the selected resource type to the new resource description. |
|   |   |
| Scenario | A Provider finishes adding application resource type specific metadata to a new Resource description via UI |
| Given | I am authenticated as a Provider end user  |
| and  | I have a role authorising the management of Resource Descriptions |
| and | I am creating a new resource description |
| when | I reach the step "Application metadata" in the wizard |
| and | I have added application resource type specific metadata to the new resource description |
| then | I can navigate to the next step in the wizard. |

**Provider tries to submit a Resource Description without mandatory application metadata**

**Given** I am authenticated as a Provider end user

**And** I have a role authorising the management of Resource Descriptions

**And** I am creating a new resource description

**When** I attempt to submit the Self Description

**And** the mandatory application resource type specific metadata required by the selected schema is missing or invalid

**Then** the Self Description cannot be submitted

**And** I am informed that the application metadata must be completed according to the selected resource type schema

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-17409 - A Provider adds resource type specific metadata to a new Resource description via UI](../README.md) (Epic)

