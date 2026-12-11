<!--
key: SIMPL-24429
type: Epic
summary: A Provider deactivates a selected deployment script
status: Defined
priority: Low
epic_name: A Provider deactivates a selected deployment script
requirement_type: [Functional]
parents: [SIMPL-24790]
created: 2026-02-25
updated: 2026-12-01
-->

# SIMPL-24429 - A Provider deactivates a selected deployment script

> **Trace:** [SA04 · SIMPL-20583](../../../README.md) (L0) › [SIMPL-24784](../../README.md) (L1) › [SIMPL-24790](../README.md) (L2) › SIMPL-24429 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider deactivates a selected deployment script**

<!-- field: description -->
## Description

**As a** Provider,

**I want to** deactivate a deployment script using UI or API,

**so that** the deployment script cannot be referenced anymore in a resource description.

**Acceptance Criteria**:

**Given** I am authenticated as a Provider user with a role authorising deployment script management,

**When** I deactivate a deployment script via UI or API,

**And** there is no active resource description linked to the deployment script

**Then** Simpl-Open sets the deployment script status as "deactivated".

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24790 - A Provider deactivates a selected deployment script](../README.md) (L2 Requirement)

