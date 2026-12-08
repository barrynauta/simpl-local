<!--
key: SIMPL-24425
type: Epic
summary: A Provider deactivates a VM template
status: Defined
priority: Low
epic_name: A Provider deactivates a VM template
requirement_type: [Functional]
parents: [SIMPL-24779]
created: 2026-02-25
updated: 2026-12-01
-->

# SIMPL-24425 - A Provider deactivates a VM template

> **Trace:** [SA04 · SIMPL-20583](../../../README.md) (L0) › [SIMPL-24778](../../README.md) (L1) › [SIMPL-24779](../README.md) (L2) › SIMPL-24425 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider deactivates a VM template**

<!-- field: description -->
## Description

**As a** Provider,

**I want to** deactivate a VM template using UI or API,

**so that** an obsolete VM template cannot be used anymore to create a new deployment script,

**and** the related deployment script cannot be referenced anymore in a resource description.

**Acceptance Criteria**:

**Given** I am authenticated as a Provider user with a role authorising deployment script management,

**When** I deactivate a VM template via UI or API,

**And** there is no active resource description linked to the associated deployment script,

**Then** Simpl-Open sets the VM template status as "deactivated".

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24779 - A Provider deactivates a VM template](../README.md) (L2 Requirement)

