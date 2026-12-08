<!--
key: SIMPL-18029
type: Epic
summary: A Provider updates the resource type specific metadata of a new version of a  Resource description via UI
status: Defined
priority: Medium
epic_name: A Provider updates the resource type specific metadata of a new version of a  Resource description via UI
requirement_type: [Functional]
parents: [SIMPL-14739]
children: [SIMPL-18685, SIMPL-20970, SIMPL-21641]
created: 2025-09-09
updated: 2026-12-01
-->

# SIMPL-18029 - A Provider updates the resource type specific metadata of a new version of a  Resource description via UI

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14728](../../README.md) (L1) › [SIMPL-14739](../README.md) (L2) › SIMPL-18029 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider updates the resource type specific metadata of a new version of a  Resource description via UI**

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Provider end user |
| I want | to update the resource type specific metadata of a new version of  resource description via UI |
| so that | I can align the resource description with the latest information related to my resource. |

### Acceptance criteria

| Scenario | A Provider updates resource type specific metadata of a new version of a resource description via UI |
| --- | --- |
| Given | I am authenticated as a Provider end user |
| and | I have a role authorising the management of resource descriptions |
| and | I am creating a new version of a resource description |
| when | I reach the step "Resource type specific metadata" in the wizard |
| then | the resource type specific metadata are prefilled with the values from the previous version |
| and | I can update the resource type specific metadata. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14739 - A Provider updates the resource type specific metadata of a new version of a Resource description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-18685 - \[UI\] Update data resource type specific metadata to new RD version](Story-SIMPL-18685/README.md) (Story)
- 🔗 [SIMPL-20970 - \[UI\] Update application resource type specific metadata to new RD version](Story-SIMPL-20970/README.md) (Story)
- 🔗 [SIMPL-21641 - \[UI\] Update infrastructure resource type specific metadata to new RD version](Story-SIMPL-21641/README.md) (Story)

