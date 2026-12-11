<!--
key: SIMPL-18026
type: Epic
summary: A Provider notifies Consumers about the revocation of a resource description
status: In Progress
priority: Low
epic_name: A Provider notifies Consumers about the revocation of a resource description
requirement_type: [Functional]
parents: [SIMPL-14642]
children: [SIMPL-19790, SIMPL-22586]
created: 2025-09-09
updated: 2026-12-03
-->

# SIMPL-18026 - A Provider notifies Consumers about the revocation of a resource description

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-21117](../../README.md) (L1) › [SIMPL-14642](../README.md) (L2) › SIMPL-18026 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider notifies Consumers about the revocation of a resource description**

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Provider |
| I want | to notify Consumers about a revoked resource description |
| So that | they can react on this. |

### Acceptance criteria

| Scenario | A Provider notifies Consumers about the revocation of a resource description |
| --- | --- |
| Given | I, the Provider, have requested the revocation of a resource description |
| When | the resource description is revoked |
| Then | a notification about the revocation is sent to the Consumers of the resource descriptions with an active contract. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14642 - A Provider notifies Consumers about the revocation of a resource description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-19790 - \[API\] A Provider notifies Consumers about revocation of Resource Description](Story-SIMPL-19790/README.md) (Story)
- 🔗 [SIMPL-22586 - \[UI\] Inform end user (provider) about successful revocation](Story-SIMPL-22586/README.md) (Story)

