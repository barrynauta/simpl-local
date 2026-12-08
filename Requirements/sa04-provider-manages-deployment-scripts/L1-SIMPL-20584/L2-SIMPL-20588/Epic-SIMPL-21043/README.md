<!--
key: SIMPL-21043
type: Epic
summary: A Provider retrieves all VM templates
status: Ready for validation and verification
priority: Low
epic_name: A Provider retrieves all VM templates
requirement_type: [Functional]
parents: [SIMPL-20588]
children: [SIMPL-16169, SIMPL-17025]
created: 2025-11-19
updated: 2026-12-01
-->

# SIMPL-21043 - A Provider retrieves all VM templates

> **Trace:** [SA04 · SIMPL-20583](../../../README.md) (L0) › [SIMPL-20584](../../README.md) (L1) › [SIMPL-20588](../README.md) (L2) › SIMPL-21043 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider retrieves all VM templates**

<!-- field: description -->
## Description

**As a** Provider,

**I want to** retrieve all VM templates via UI or API,

**so that** I can review the VM templates.

---

**Acceptance Criteria**:

**Given** I am authenticated as a Provider user with a role authorising deployment script management

**When** I request to retrieve all VM templates via UI or API

**Then** Simpl-Open returns a list of all my VM templates.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-20588 - A Provider consults an overview of their own VM templates](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-16169 - \[API\] Fetch List of VM Templates – Backend](Story-SIMPL-16169/README.md) (Story)
- 🔗 [SIMPL-17025 - \[UI\] Fetch and Display List of VM Templates – Integrate with Backend API](Story-SIMPL-17025/README.md) (Story)

