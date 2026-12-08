<!--
key: SIMPL-24801
type: Epic
summary: A Provider updates the link to the deployment script in a new version of an infrastructure Resource description via UI
status: Defined
priority: Low
epic_name: A Provider updates the link to the deployment script in a new version of an infrastructure Resource description via UI
requirement_type: [Functional]
parents: [SIMPL-14739]
children: [SIMPL-28325]
created: 2026-03-04
updated: 2026-12-01
-->

# SIMPL-24801 - A Provider updates the link to the deployment script in a new version of an infrastructure Resource description via UI

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14728](../../README.md) (L1) › [SIMPL-14739](../README.md) (L2) › SIMPL-24801 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider updates the link to the deployment script in a new version of an infrastructure Resource description via UI**

<!-- field: description -->
## Description

**As a** Provider end user,

**I want to** update the link to the deployment script in a new version of an infrastructure resource description via UI,

**so that** I can ensure that the new resource description includes all relevant information to be compliant with the data space schema of the selected resource type.

**Acceptance criteria:**

| | |
| --- | --- |
| Given | I am authenticated as a Provider end user |
| and | I have a role authorising the management of Resource Descriptions |
| and | I am creating a new version of an infrastructure resource description |
| when | I reach the step "Resource type specific metadata" in the wizard |
| then | the deployment script is prefilled with the values from the previous version |
| and | I can retrieve the list of active deployment scripts to link to the new version of the resource description. |
| and | I can select one of the available deployments scripts to link it to the new version of the resource description. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14739 - A Provider updates the resource type specific metadata of a new version of a Resource description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-28325 - \[UI\] Update infrastructure deployment script link](Story-SIMPL-28325/README.md) (Story)

