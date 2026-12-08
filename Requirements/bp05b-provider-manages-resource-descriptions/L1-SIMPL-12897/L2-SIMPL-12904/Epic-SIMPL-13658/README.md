<!--
key: SIMPL-13658
type: Epic
summary: A Provider consults the version history of one of its own resource descriptions
status: Defined
priority: Medium
epic_name: A Provider consults the version history of one of its own resource descriptions
requirement_type: [Functional]
parents: [SIMPL-12904]
children: [SIMPL-21646, SIMPL-21647, SIMPL-21648]
created: 2025-05-28
updated: 2026-12-01
-->

# SIMPL-13658 - A Provider consults the version history of one of its own resource descriptions

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-12897](../../README.md) (L1) › [SIMPL-12904](../README.md) (L2) › SIMPL-13658 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider consults the version history of one of its own resource descriptions**

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Provider |
| I want | to retrieve the version history of one of my own resource descriptions via UI or API |
| so that | I can review it and decide if any action should be taken. |

### Acceptance criteria

| Scenario | A Provider consults the version history of one of its own resource descriptions |
| --- | --- |
| Given | I am authenticated as Provider |
| and | I have a role authorising the management of resource descriptions |
| when | I request to retrieve the version history of one of my own resource descriptions via UI or API |
| then |  the version history of this resource description is returned. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-12904 - A Provider consults the version history of one of its own resource descriptions](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-21646 - \[UI\] A provider consults the version history of a resource description](Story-SIMPL-21646/README.md) (Story)
- 🔗 [SIMPL-21647 - \[API\] A provider consults the version history of a resource description via API (SD tooling)](Story-SIMPL-21647/README.md) (Story)
- 🔗 [SIMPL-21648 - \[API\] The Governance authority provides the version history of a resource description via API (Query mapper)](Story-SIMPL-21648/README.md) (Story)

