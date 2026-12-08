<!--
key: SIMPL-11293
type: Story
summary: "API to provide the full content of a publisher's resource description"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-12905]
created: 2025-03-18
updated: 2026-12-01
-->

# SIMPL-11293 - API to provide the full content of a publisher's resource description

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-12897](../../../README.md) (L1) › [SIMPL-12903](../../README.md) (L2) › [SIMPL-12905](../README.md) (Epic) › SIMPL-11293 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | provider |
| I want | to receive the details of one of my self-descriptions via an API |
| so that | I can inform myself about the details. |

### Acceptance criteria

| | |
| --- | --- |
| Given | there is a resource description published by a provider |
| when | the provider requests the details of an own resource description via API |
| then | all details of the resource description are returned. |

| | |
| --- | --- |
| Given | the provider is authorised |
| when | a provider requests a resource description with a syntactically valid ID |
| and | the ID refers to a not existing Resource description |
| then | an message is returned that the resource is not found. |

| | |
| --- | --- |
| Given | a user is a provider |
| when | the user requests a resource description not created by themself |
| then | an message is returned that the user is not authorised. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-12905 - A Provider consults the full contents of one of its own Resource descriptions via UI and API](../README.md) (Epic)

