<!--
key: SIMPL-21309
type: Epic
summary: A Provider uploads a deployment script to a new infrastructure Resource description via UI
status: Defined
priority: Medium
epic_name: A Provider uploads a deployment script to a new infrastructure Resource description via UI
requirement_type: [Functional]
parents: [SIMPL-14732]
children: [SIMPL-10289, SIMPL-13605]
created: 2025-11-24
updated: 2026-12-01
-->

# SIMPL-21309 - A Provider uploads a deployment script to a new infrastructure Resource description via UI

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14688](../../README.md) (L1) › [SIMPL-14732](../README.md) (L2) › SIMPL-21309 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider uploads a deployment script to a new infrastructure Resource description via UI**

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Provider end user |
| I want | to add a deployment script to a new infrastructure resource description via UI |
| so that | I can ensure that the new resource description includes all relevant information to be compliant with the data space schema of the selected resource type. |

### Acceptance criteria

| Scenario | A Provider adds a deployment script to a new infrastructure resource description via UI |
| --- | --- |
| Given | I am authenticated as a Provider end user |
| and | I have a role authorising the management of Resource Descriptions |
| and | I am creating a new infrastructure resource description |
| when | I reach the step "Resource type specific metadata" in the wizard |
| then | I can add a deployment script to the new resource description. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14732 - A Provider adds resource type specific metadata to a new Resource description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-10289 - \[UI\] Select Resource Type "Infrastructure" and Open Deployment Script Upload](Story-SIMPL-10289/README.md) (Story)
- 🔗 [SIMPL-13605 - \[UI\] Upload Deployment Script in Popup Window](Story-SIMPL-13605/README.md) (Story)

