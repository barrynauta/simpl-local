<!--
key: SIMPL-21044
type: Epic
summary: A Provider retrieves the details of an existing VM template
status: Ready for validation and verification
priority: Low
epic_name: A Provider retrieves the details of an existing VM template
requirement_type: [Functional]
parents: [SIMPL-20589]
children: [SIMPL-16166, SIMPL-16422, SIMPL-16765]
created: 2025-11-19
updated: 2026-12-01
-->

# SIMPL-21044 - A Provider retrieves the details of an existing VM template

> **Trace:** [SA04 · SIMPL-20583](../../../README.md) (L0) › [SIMPL-20584](../../README.md) (L1) › [SIMPL-20589](../README.md) (L2) › SIMPL-21044 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider retrieves the details of an existing VM template**

<!-- field: description -->
## Description

**As a** Provider,

**I want to** retrieve the details of an existing VM template via UI or API,

**so that** I can review the details of its building blocks and content and decide whether to update it.

---

**Acceptance Criteria**:

**Given** I am authenticated as a Provider user with a role authorising deployment script management

**And** the VM template I request exists

**When** I request the details of a VM template via UI or API

**Then** Simpl-Open returns the details of the VM template.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-20589 - A Provider consults the details of a VM template](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-16166 - \[API\] Fetch Component Limits for a Cloud Provisioner Template – Backend](Story-SIMPL-16166/README.md) (Story)
- 🔗 [SIMPL-16422 - \[API\] Fetch Cloud-init Configurations for a VM Template - Backend](Story-SIMPL-16422/README.md) (Story)
- 🔗 [SIMPL-16765 - \[API\] Fetch a list of Cloud Provisioner Templates – Backend](Story-SIMPL-16765/README.md) (Story)

