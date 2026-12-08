<!--
key: SIMPL-12899
type: Epic
summary: A Provider consults an overview of its Resource descriptions via UI and API
status: Defined
priority: Low
epic_name: A Provider consults an overview of its Resource descriptions via UI and API
requirement_type: [Functional]
release: [Major Release Q2-2026]
parents: [SIMPL-12898]
children: [SIMPL-2295, SIMPL-11277, SIMPL-15584, SIMPL-18524]
created: 2025-05-05
updated: 2026-12-01
-->

# SIMPL-12899 - A Provider consults an overview of its Resource descriptions via UI and API

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-12897](../../README.md) (L1) › [SIMPL-12898](../README.md) (L2) › SIMPL-12899 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider consults an overview of its Resource descriptions via UI and API**

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Provider |
| I want | to retrieve an overview of my own Resource descriptions via UI or API |
| so that | I can review my Resource descriptions and decide if any action is to be taken. |

### Acceptance criteria

| | |
| --- | --- |
| Given | I am authenticated as Provider |
| and | I have a role authorising the management of Resource Descriptions |
| when | I request to retrieve all my own Resource descriptions via UI or API |
| then | a list containing an overview of my own Resource descriptions is returned. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-12898 - A Provider consults an overview of its Resource descriptions](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-2295 - Displaying a list of a provider's own self-descriptions](Story-SIMPL-2295/README.md) (Story)
- 🔗 [SIMPL-11277 - API to provide a list of a provider's own resource descriptions](Story-SIMPL-11277/README.md) (Story)
- 🔗 [SIMPL-15584 - \[API\] API to provide a list of a provider's own resource descriptions (SD tooling)](Story-SIMPL-15584/README.md) (Story)
- 🔗 [SIMPL-18524 - Using identity attributes in the API to provide a list of a provider's own resource descriptions](Story-SIMPL-18524/README.md) (Story)

