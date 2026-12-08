<!--
key: SIMPL-24424
type: Epic
summary: A Provider updates the deployment script based on an update of the VM template
status: Defined
priority: Low
epic_name: A Provider updates the deployment script based on an update of the VM template
requirement_type: [Functional]
parents: [SIMPL-24777]
children: [SIMPL-27272]
created: 2026-02-25
updated: 2026-12-01
-->

# SIMPL-24424 - A Provider updates the deployment script based on an update of the VM template

> **Trace:** [SA04 · SIMPL-20583](../../../README.md) (L0) › [SIMPL-24707](../../README.md) (L1) › [SIMPL-24777](../README.md) (L2) › SIMPL-24424 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider updates the deployment script based on an update of the VM template**

<!-- field: description -->
## Description

**As a** Provider,

**I want to** automatically update a deployment script based on an updated VM template

**so that** VMs can be deployed using consistent and reusable setups, ensuring operational speed and scalability.

**Acceptance Criterion 1**:

**Given** I am authenticated as a Provider user with a role authorising deployment script management

**When** I update a new VM template via UI or API

**And** the deployment script related to the VM template is not linked to a resource description,

**Then** Simpl-Open automatically generates a new deployment script based on the updated VM template,

**And** overwrites the existing deployment script.

**Acceptance Criterion 2**:

**Given** I am authenticated as a Provider user with a role authorising deployment script management

**When** I update a new VM template via UI or API

**And** the deployment script related to the VM template is linked to a resource description,

**Then** Simpl-Open does not change the related deployment script

**And** automatically generates a new deployment script based on the updated VM template,

**And** stores the deployment script as a new deployment script.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24777 - A Provider updates the deployment script based on an update of the VM template](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-27272 - \[UI\]Provider Updates a VM Template](Story-SIMPL-27272/README.md) (Story)

