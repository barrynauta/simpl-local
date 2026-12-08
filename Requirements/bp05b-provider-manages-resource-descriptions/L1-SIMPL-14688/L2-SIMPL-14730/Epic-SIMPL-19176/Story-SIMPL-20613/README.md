<!--
key: SIMPL-20613
type: Story
summary: "[UI] A provider selects the Resource type in the UI"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-19176]
created: 2025-11-12
updated: 2026-12-01
-->

# SIMPL-20613 - [UI] A provider selects the Resource type in the UI

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14730](../../README.md) (L2) › [SIMPL-19176](../README.md) (Epic) › SIMPL-20613 (Story)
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
| I want | to be able to select a resource type in the UI |
| so that | I can start the creation of a new resource description. |

### Acceptance criteria

| | |
| --- | --- |
| Given | I am authenticated as Provider |
| and | I have a role authorising the management of Resource Descriptions |
| and  | I have opened the resource description management page |
| when | I select a resource type from the list of published resource types |
| then | the resource description creation wizard is opened |
| and | the steps of the wizard are based on the entities in the schema of the selected resource type. |

*The contents of the individual steps of the wizard is covered in other user stories and out of the scope of this story.*

### Mockups:

| Steps of the wizard | |
| --- | --- |
| !image-2025-11-12-11-51-43-402.png | thumbnail! |

### Additional information

- The dropdown containing the resource types that can be selected is implemented in \[REDACTED\]
- If the dropdown does not contain any resource type, meaning that the dataspace does not have any schema, then, obviously, nothing can be selected and no wizard can be opened.
- API to retrieve the schema defined in \[REDACTED\] and implemented in \[REDACTED\]
- "Entities" in the schema are defined on \[REDACTED\] and, with respect to the UI, further described on \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19176 - A Provider retrieves from the Governance Authority the schema of a published resource type](../README.md) (Epic)

