<!--
key: SIMPL-2285
type: Epic
summary: A Provider retrieves from the Governance Authority a list of published resource types
status: Defined
priority: Medium
epic_name: A Provider retrieves from the Governance Authority a list of published resource types
requirement_type: [Functional]
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-14730]
children: [SIMPL-330, SIMPL-15867, SIMPL-16118]
created: 2024-07-04
updated: 2026-12-01
-->

# SIMPL-2285 - A Provider retrieves from the Governance Authority a list of published resource types

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14688](../../README.md) (L1) › [SIMPL-14730](../README.md) (L2) › SIMPL-2285 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider retrieves from the Governance Authority a list of published resource types**

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Provider |
| I want | to retrieve a list of published resource types from the Governance Authority |
| so that | I can start the creation of a new resource description. |

### Acceptance criteria

| Scenario | A Provider retrieves a list of published resource types |
| --- | --- |
| Given | I am authenticated as a Provider |
| and | I have a role authorising the management of Resource Descriptions |
| When | I request a list of published resource types from the Governance Authority |
| then | I receive a list containing the published resource types. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14730 - A provider retrieves a Resource type](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-330 - \[API\] API for the Self-Description Tool](Story-SIMPL-330/README.md) (Story)
- 🔗 [SIMPL-15867 - \[UI\] A provider consults a list of published resource types in the resource description manager UI](Story-SIMPL-15867/README.md) (Story)
- 🔗 [SIMPL-16118 - \[API\] A provider resource description manager retrieves a list of active schemas via API for the UI](Story-SIMPL-16118/README.md) (Story)

