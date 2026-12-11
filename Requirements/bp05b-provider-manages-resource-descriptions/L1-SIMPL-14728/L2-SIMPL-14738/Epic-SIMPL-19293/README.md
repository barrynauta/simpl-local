<!--
key: SIMPL-19293
type: Epic
summary: A Provider starts the creation of a new version of a Resource description via UI
status: Defined
priority: Medium
epic_name: A Provider starts the creation of a new version of a Resource description via UI
requirement_type: [Functional]
parents: [SIMPL-14738]
children: [SIMPL-21651]
created: 2025-10-08
updated: 2026-12-01
-->

# SIMPL-19293 - A Provider starts the creation of a new version of a Resource description via UI

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14728](../../README.md) (L1) › [SIMPL-14738](../README.md) (L2) › SIMPL-19293 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider starts the creation of a new version of a Resource description via UI**

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Provider end user |
| I want | to start the creation of a new version of a Resource description via UI |
| so that | I can align the resource description with the latest information related to my resource. |

### Acceptance criteria

| Scenario | A Provider starts the creation of a new version of a Resource description via UI |
| --- | --- |
| Given | I am authenticated as a Provider end user  |
| and  | I have a role authorising the management of Resource descriptions |
| and | I am consulting the full contents of a Resource description |
| When | I demand to create a new version of this Resource description |
| Then | I am guided to the first step of the wizard based on the latest version of the underlying schema for this resource type. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14738 - A Provider updates the common metadata of a new version of a Resource description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-21651 - \[UI\] A Provider starts the creation of a new version of a Resource description via UI](Story-SIMPL-21651/README.md) (Story)

