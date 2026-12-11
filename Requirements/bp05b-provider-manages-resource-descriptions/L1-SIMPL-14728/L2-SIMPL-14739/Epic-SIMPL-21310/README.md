<!--
key: SIMPL-21310
type: Epic
summary: A Provider updates the deployment script of a new version of an infrastructure Resource description via UI
status: Defined
priority: Medium
epic_name: A Provider updates the deployment script of a new version of an infrastructure Resource description via UI
requirement_type: [Functional]
parents: [SIMPL-14739]
created: 2025-11-24
updated: 2026-12-01
-->

# SIMPL-21310 - A Provider updates the deployment script of a new version of an infrastructure Resource description via UI

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14728](../../README.md) (L1) › [SIMPL-14739](../README.md) (L2) › SIMPL-21310 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider updates the deployment script of a new version of an infrastructure Resource description via UI**

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Provider end user |
| I want | to update the deployment script of a new version of an infrastructure resource description via UI |
| so that | I can ensure that the new resource description includes all relevant information to be compliant with the data space schema of the selected resource type. |

### Acceptance criteria

| Scenario | A Provider updates the deployment script of a new version of an infrastructure Resource description via UI |
| --- | --- |
| Given | I am authenticated as a Provider end user |
| and | I have a role authorising the management of Resource Descriptions |
| and | I am creating a new version of an infrastructure resource description |
| when | I reach the step "Resource type specific metadata" in the wizard |
| then | the deployment script is prefilled with the values from the previous version |
| then | I can update the deployment script. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14739 - A Provider updates the resource type specific metadata of a new version of a Resource description](../README.md) (L2 Requirement)

