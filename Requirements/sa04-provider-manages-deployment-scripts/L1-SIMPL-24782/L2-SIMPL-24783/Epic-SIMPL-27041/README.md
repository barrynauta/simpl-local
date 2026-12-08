<!--
key: SIMPL-27041
type: Epic
summary: "A Provider updates a selected deployment script for a VM [Improvement]"
status: In Progress
priority: Low
epic_name: "A Provider updates a selected deployment script for a VM [Improvement]"
requirement_type: [Functional]
parents: [SIMPL-24783]
children: [SIMPL-31368]
created: 2026-04-29
updated: 2026-12-03
-->

# SIMPL-27041 - A Provider updates a selected deployment script for a VM [Improvement]

> **Trace:** [SA04 · SIMPL-20583](../../../README.md) (L0) › [SIMPL-24782](../../README.md) (L1) › [SIMPL-24783](../README.md) (L2) › SIMPL-27041 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider updates a selected deployment script for a VM \[Improvement\]**

<!-- field: description -->
## Description

**As a** Provider,

**I want to** update a following information of a selected deployment script for a VM via UI or API:

- VM configurations (cloud-init);
- Post provisioning configurations;
- VM policies.

**so that** VMs can be deployed using consistent and reusable setups, ensuring operational speed and scalability.

**Acceptance Criterion 1**:

**Given** I am authenticated as a Provider user with a role authorising deployment script management

**When** I update a selected deployment script for a VM via UI or API

**And** select the output template for a VM deployment

**And** the deployment script is not linked to a resource description,

**Then** Simpl-Open validates the input and stores the updated deployment script accordingly

**And** Simpl-Open links the output template with the deployment script

**Acceptance Criterion 2**:

**Given** I am authenticated as a Provider user with a role authorising deployment script management

**When** I update a selected deployment script for a VM via UI or API

**And** select the new output template for a VM deployment

**And** the deployment script is linked to a resource description**,**

**Then** Simpl-Open validates the input,

**And** stores a new deployment script with a new deployment script ID

**And** Simpl-Open links the output template with the deployment script

**And** the previous deployment script remains retrievable.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24783 - A Provider updates a selected deployment script](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31368 - \[UI\]\[Integration\] Provider updates a Output Template of a Deployment Script](Story-SIMPL-31368/README.md) (Story)

