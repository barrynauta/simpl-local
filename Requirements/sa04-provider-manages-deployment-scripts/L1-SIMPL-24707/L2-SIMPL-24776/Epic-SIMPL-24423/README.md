<!--
key: SIMPL-24423
type: Epic
summary: A Provider updates a VM template
status: Defined
priority: Low
epic_name: A Provider updates a VM template
requirement_type: [Functional]
parents: [SIMPL-24776]
children: [SIMPL-25151]
created: 2026-02-25
updated: 2026-12-01
-->

# SIMPL-24423 - A Provider updates a VM template

> **Trace:** [SA04 · SIMPL-20583](../../../README.md) (L0) › [SIMPL-24707](../../README.md) (L1) › [SIMPL-24776](../README.md) (L2) › SIMPL-24423 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider updates a VM template**

<!-- field: description -->
## Description

**As a** Provider,

**I want to** update a VM template via UI or API by providing its definition and the information from its building blocks:

- General properties.
- Providing cloud environment configurations.
- VM configurations (cloud-init).
- Operating system.
- Hardware configuration (CPU cores, RAM, storage).
- Post provisioning configurations.
- VM policies.

**so that** VMs can be deployed using consistent and reusable setups, ensuring operational speed and scalability.

**Acceptance Criterion 1**:

**Given** I am authenticated as a Provider user with a role authorising deployment script management

**When** I update a VM template via UI or API,

**And** the deployment script related to the VM template is not linked to a resource description,

**Then** Simpl-Open allows me to provide the updated definition and the information from the building blocks of the VM template,

**And** Simpl-Open validates the input and stores the updated VM template accordingly.

**Acceptance Criterion 2**:

**Given** I am authenticated as a Provider user with a role authorising deployment script management

**When** I update a VM template via UI or API

**And** the deployment script related to the VM template is linked to a resource description

**Then** Simpl-Open allows me to provide the updated definition and the information from the building blocks of the VM template,

**And** Simpl-Open validates the input and stores a new VM template accordingly.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24776 - A Provider updates a VM template](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-25151 - \[UI\]\[Integration\] Integrate UI with Backend to copy a VM Template](Story-SIMPL-25151/README.md) (Story)

