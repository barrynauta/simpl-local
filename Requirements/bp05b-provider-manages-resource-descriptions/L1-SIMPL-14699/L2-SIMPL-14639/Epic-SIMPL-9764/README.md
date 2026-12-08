<!--
key: SIMPL-9764
type: Epic
summary: A Provider requests the revocation of a resource description via UI or API
status: Defined
priority: Low
epic_name: A Provider requests the revocation of a resource description via UI or API
requirement_type: [Functional]
parents: [SIMPL-14639]
children: [SIMPL-19784, SIMPL-19785]
created: 2025-01-16
updated: 2026-12-01
-->

# SIMPL-9764 - A Provider requests the revocation of a resource description via UI or API

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14699](../../README.md) (L1) › [SIMPL-14639](../README.md) (L2) › SIMPL-9764 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider requests the revocation of a resource description via UI or API**

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Provider |
| I want | to be able to revoke a Resource description via UI or API |
| so that | the Resource description cannot be used any more. |

### Acceptance criteria

| Scenario | A Provider requests the revocation of a Resource description via UI or API |
| --- | --- |
| Given | I am authenticated as a Provider |
| and | I have a role authorising the management of Resource descriptions |
| when | I want to revoke a Resource description |
| then | a revocation request is sent to the Governance authority. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14639 - A Provider requests the revocation of a resource description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-19784 - \[UI\] A Provider requests the revocation of a Resource description via UI](Story-SIMPL-19784/README.md) (Story)
- 🔗 [SIMPL-19785 - \[API\] Provider requests the revocation of a Resource description via API (SD tooling)](Story-SIMPL-19785/README.md) (Story)

