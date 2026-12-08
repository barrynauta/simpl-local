<!--
key: SIMPL-12905
type: Epic
summary: A Provider consults the full contents of one of its own Resource descriptions via UI and API
status: Defined
priority: Low
epic_name: A Provider consults the full contents of one of its own Resource descriptions via UI and API
requirement_type: [Functional]
parents: [SIMPL-12903]
children: [SIMPL-9838, SIMPL-11293, SIMPL-15622]
created: 2025-05-05
updated: 2026-12-01
-->

# SIMPL-12905 - A Provider consults the full contents of one of its own Resource descriptions via UI and API

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-12897](../../README.md) (L1) › [SIMPL-12903](../README.md) (L2) › SIMPL-12905 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider consults the full contents of one of its own Resource descriptions via UI and API**

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Provider |
| I want | to retrieve the full contents of one of my own Resource descriptions via UI or API |
| so that | I can check it and decide if any action should be taken. |

### Acceptance criteria

| | |
| --- | --- |
| Given | I am authenticated as Provider |
| and | I have a role authorising the management of Resource Descriptions |
| when | I request to retrieve one particular of my own Resource descriptions via UI or API |
| then | the full contents of this Resource description is returned. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-12903 - A Provider consults the details of one of its own resource descriptions](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-9838 - Display self-description details](Story-SIMPL-9838/README.md) (Story)
- 🔗 [SIMPL-11293 - API to provide the full content of a publisher's resource description](Story-SIMPL-11293/README.md) (Story)
- 🔗 [SIMPL-15622 - \[API\] API to provide the full contents of a provider's own resource description to the UI](Story-SIMPL-15622/README.md) (Story)

