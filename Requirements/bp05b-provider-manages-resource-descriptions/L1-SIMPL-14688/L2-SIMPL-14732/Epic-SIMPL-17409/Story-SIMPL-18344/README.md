<!--
key: SIMPL-18344
type: Story
summary: "[UI] Add data resource type specific metadata"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-17409]
created: 2025-09-13
updated: 2026-12-01
-->

# SIMPL-18344 - [UI] Add data resource type specific metadata

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14732](../../README.md) (L2) › [SIMPL-17409](../README.md) (Epic) › SIMPL-18344 (Story)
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
| I want | to add data resource type specific metadata to a new resource description via UI |
| so that | I can ensure that the new resource description includes all relevant information to be compliant with the data space schema of the selected resource type. |

### Acceptance criteria

| Scenario | A Provider adds data resource type specific metadata to a new Resource description via UI |
| --- | --- |
| Given | I am authenticated as a Provider end user  |
| and  | I have a role authorising the management of Resource Descriptions |
| and | I am creating a new resource description |
| when | I reach the step "Data metadata" in the wizard |
| then | I can add data resource type specific metadata as defined in the schema of the selected resource type to the new resource description. |
|   |   |
| Scenario | A Provider finishes adding data resource type specific metadata to a new Resource description via UI |
| Given | I am authenticated as a Provider end user  |
| and  | I have a role authorising the management of Resource Descriptions |
| and | I am creating a new resource description |
| when | I reach the step "Data metadata" in the wizard |
| and | I have added data resource type specific metadata to the new resource description |
| then | I can navigate to the next step in the wizard. |

 **Invalid data metadata prevents submission of the Resource Description**

**Given** I am authenticated as a Provider end user

**And** I have a role authorising the management of Resource Descriptions

**And** I am creating a new resource description

**When** I enter a value in a data metadata field that does not comply with the field validation rules

**Then** the invalid field is visually highlighted

**And** an error message is displayed next to the field indicating that the value is not valid

**And** the Sign & Submit action is disabled

**And** I cannot proceed with the publication of the resource description until all invalid values are corrected

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-17409 - A Provider adds resource type specific metadata to a new Resource description via UI](../README.md) (Epic)

