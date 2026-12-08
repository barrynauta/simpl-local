<!--
key: SIMPL-2295
type: Story
summary: "Displaying a list of a provider's own self-descriptions"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-12899]
created: 2024-07-04
updated: 2026-12-01
-->

# SIMPL-2295 - Displaying a list of a provider's own self-descriptions

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-12897](../../../README.md) (L1) › [SIMPL-12898](../../README.md) (L2) › [SIMPL-12899](../README.md) (Epic) › SIMPL-2295 (Story)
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
| I want | to use a UI to see the self-descriptions I have published |
| so that | I can locate a specific self-description that I want to update. |

### Acceptance criteria

| | |
| --- | --- |
| Given | I am authenticated as Provider |
| and | I have a role authorising the management of Resource Descriptions |
| and | there are resource descriptions published by a provider |
| when | the provider end user opens the dialog of a list of self-descriptions |
| then | the list of resource descriptions previously published by the provider is displayed. |
|   |   |
| Given | I am authenticated as Provider |
| and | I have a role authorising the management of Resource Descriptions |
| and | there are no self-descriptions of a provider |
| when | the provider end user opens the dialog of a list of self-descriptions |
| then | a message saying that there are no self-descriptions is displayed. |

### Technical details

UI Mockup:

*\[image: image-2025-05-20-09-16-18-364.png\]*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-12899 - A Provider consults an overview of its Resource descriptions via UI and API](../README.md) (Epic)

