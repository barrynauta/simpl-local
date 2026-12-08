<!--
key: SIMPL-18343
type: Story
summary: "[UI] Provider adds metadata property groups to a new Resource description"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-15863]
created: 2025-09-13
updated: 2026-12-01
-->

# SIMPL-18343 - [UI] Provider adds metadata property groups to a new Resource description

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14731](../../README.md) (L2) › [SIMPL-15863](../README.md) (Epic) › SIMPL-18343 (Story)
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
| I want | to add metadata to a new resource description via UI |
| so that | the contents of the resource description is complete for each property group |

### Acceptance criteria

| Scenario | A Provider end user adds common metadata to a new resource description via UI |
| --- | --- |
| Given | I am authenticated as a Provider end user  |
| and  | I have a role authorising the management of Resource Descriptions |
| and | I initiate the creation of a Resource Description in the UI |
| when | I select a resource type |
| then | a screen is displayed allowing me to fill in the Resource Description properties |
| and | the screen is compliant with the schema linked to the selected resource type, displaying a tab for each property group of the schema |
| and | each tab displays a field for each of the properties in the property group, compliant with the resource type  |
| and | each tab contains buttons allowing me to move to the next or previous tab (if applicable) |
| and | the last tab contains a button to sign and submit the Resource Description |

### Mockups:

This is an Example for one group for common properties. UI depends on the properties that are available on the groups.

Example:

| Wizard: step "Common metadata" | |
| --- | --- |
| !image-2025-09-13-20-50-55-010.png | thumbnail! |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-15863 - A Provider adds common metadata to a new Resource description via UI](../README.md) (Epic)

