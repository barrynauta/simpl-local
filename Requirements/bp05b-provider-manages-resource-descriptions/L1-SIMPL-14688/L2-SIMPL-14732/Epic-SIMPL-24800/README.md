<!--
key: SIMPL-24800
type: Epic
summary: A Provider links a deployment script to a new infrastructure Resource description via UI
status: Defined
priority: Low
epic_name: A Provider links a deployment script to a new infrastructure Resource description via UI
requirement_type: [Functional]
parents: [SIMPL-14732]
children: [SIMPL-28293]
created: 2026-03-04
updated: 2026-12-01
-->

# SIMPL-24800 - A Provider links a deployment script to a new infrastructure Resource description via UI

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14688](../../README.md) (L1) › [SIMPL-14732](../README.md) (L2) › SIMPL-24800 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider links a deployment script to a new infrastructure Resource description via UI**

<!-- field: description -->
## Description

**As a** Provider end user,

**I want to** link a deployment script to a new infrastructure resource description via UI,

**so that** I can ensure that the new resource description includes all relevant information to be compliant with the data space schema of the selected resource type.

**Acceptance criteria:**

| | |
| --- | --- |
| Given | I am authenticated as a Provider end user |
| and | I have a role authorising the management of Resource Descriptions |
| and | I am creating a new infrastructure resource description |
| when | I reach the step "Resource type specific metadata" in the wizard |
| then | I can retrieve the list of active deployment scripts to link to the new resource description. |
| and | I can select one of the available deployments scripts to link it to the new resource description. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14732 - A Provider adds resource type specific metadata to a new Resource description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-28293 - \[UI\] Add infrastructure deployment script link](Story-SIMPL-28293/README.md) (Story)

