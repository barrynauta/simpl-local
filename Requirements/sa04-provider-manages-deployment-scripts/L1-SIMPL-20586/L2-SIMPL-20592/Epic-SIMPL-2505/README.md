<!--
key: SIMPL-2505
type: Epic
summary: A Provider creates a new VM template by providing its building blocks
status: Ready for Acceptance
priority: Low
epic_name: A Provider creates a new VM template by providing its building blocks
requirement_type: [Functional]
parents: [SIMPL-20592]
children: [SIMPL-14825, SIMPL-16167, SIMPL-16171, SIMPL-16220, SIMPL-16420, SIMPL-17091, SIMPL-17092, SIMPL-17093, SIMPL-17404, SIMPL-17405, SIMPL-18320, SIMPL-18321, SIMPL-18325, SIMPL-18326, SIMPL-19444, SIMPL-19979, SIMPL-19980, SIMPL-19982, SIMPL-20457, SIMPL-24059]
created: 2024-07-04
updated: 2026-12-01
-->

# SIMPL-2505 - A Provider creates a new VM template by providing its building blocks

> **Trace:** [SA04 · SIMPL-20583](../../../README.md) (L0) › [SIMPL-20586](../../README.md) (L1) › [SIMPL-20592](../README.md) (L2) › SIMPL-2505 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider creates a new VM template by providing its building blocks**

<!-- field: description -->
## Description

**As a** Provider,

**I want to** create a new VM template via UI or API by providing the information from its building blocks:

- General properties.
- Providing cloud environment configurations.
- VM configurations (cloud-init).
- Operating system.
- Hardware configuration (CPU cores, RAM, storage).
- Post provisioning configurations.
- VM policies.

**so that** VMs can be deployed using consistent and reusable setups, ensuring operational speed and scalability.

---

**Acceptance Criteria**:

**Given** I am authenticated as a Provider user with a role authorising deployment script management

**When** I create a new VM template via UI or API

**Then** Simpl-Open allows me to provide the definition and the information from the building blocks of the VM template,

**And** Simpl-Open validates the input and stores the VM template with the validated information.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-20592 - A Provider creates a new VM template](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-14825 - \[DB\] Functionality to Add and Manage Infrastructure Provisioning Templates](Story-SIMPL-14825/README.md) (Story)
- 🔗 [SIMPL-16167 - \[API\] Add new VM Template - Backend](Story-SIMPL-16167/README.md) (Story)
- 🔗 [SIMPL-16171 - \[API\] Implement Template Copy: POST /templates/{templateId}/copy](Story-SIMPL-16171/README.md) (Story)
- 🔗 [SIMPL-16220 - \[UI\] Add new VM Template UI - Integrate with API](Story-SIMPL-16220/README.md) (Story)
- 🔗 [SIMPL-16420 - \[API\] Add Cloud-init Configuration to a VM Template - Backend](Story-SIMPL-16420/README.md) (Story)
- 🔗 [SIMPL-17091 - \[UI\] Implement VM Template Configuration Interface – Integrate with Backend API](Story-SIMPL-17091/README.md) (Story)
- 🔗 [SIMPL-17092 - \[UI\] Implement Template Post-Provisioning Operations Interface – Integrate with Backend API](Story-SIMPL-17092/README.md) (Story)
- 🔗 [SIMPL-17093 - \[UI\] Implement Template Policies Interface – Integrate with Backend API](Story-SIMPL-17093/README.md) (Story)
- 🔗 [SIMPL-17404 - \[API Implementation\] Support OVH-Specific VM Template Creation](Story-SIMPL-17404/README.md) (Story)
- 🔗 [SIMPL-17405 - \[UI Integration\] Adapt VM Template Form for OVH Specific Cloud Provider](Story-SIMPL-17405/README.md) (Story)
- 🔗 [SIMPL-18320 - \[UI Integration\] Edit VM Template](Story-SIMPL-18320/README.md) (Story)
- 🔗 [SIMPL-18321 - \[API Implementation\] Edit VM Template](Story-SIMPL-18321/README.md) (Story)
- 🔗 [SIMPL-18325 - \[UI Integration\] VM Template Delete with Backend Side](Story-SIMPL-18325/README.md) (Story)
- 🔗 [SIMPL-18326 - \[API Implementation\] Delete a specific Template](Story-SIMPL-18326/README.md) (Story)
- 🔗 [SIMPL-19444 - \[API Implementation\]\[Improvement\] HTTP code 409 for business constraint violations](Story-SIMPL-19444/README.md) (Story)
- 🔗 [SIMPL-19979 - \[UI Integration\] List Cloud Provisioner Templates](Story-SIMPL-19979/README.md) (Story)
- 🔗 [SIMPL-19980 - \[API Implementation\] Support Cloud Provisioning Template Creation](Story-SIMPL-19980/README.md) (Story)
- 🔗 [SIMPL-19982 - \[UI Integration\] Add a Cloud Provisioning Template](Story-SIMPL-19982/README.md) (Story)
- 🔗 [SIMPL-20457 - \[UI Improvement\] Validate Cloud Environment name field](Story-SIMPL-20457/README.md) (Story)
- 🔗 [SIMPL-24059 - \[UI\]\[Improvement\] filtering based on active/inactive CloudEnvironments](Story-SIMPL-24059/README.md) (Story)

