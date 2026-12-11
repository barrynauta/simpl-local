<!--
key: SIMPL-31857
type: Epic
summary: A Provider triggers the decommissioning of an infrastructure resource when the termination conditions from the usage contract are met
status: Defined
priority: Low
epic_name: A Provider triggers the decommissioning of an infrastructure resource when the termination conditions from the usage contract are met
requirement_type: [Functional]
parents: [SIMPL-27797]
created: 2026-08-18
updated: 2026-12-04
-->

# SIMPL-31857 - A Provider triggers the decommissioning of an infrastructure resource when the termination conditions from the usage contract are met

> **Trace:** [BP11 · SIMPL-27777](../../../README.md) (L0) › [SIMPL-27796](../../README.md) (L1) › [SIMPL-27797](../README.md) (L2) › SIMPL-31857 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider triggers the decommissioning of an infrastructure resource when the termination conditions from the usage contract are met**

<!-- field: description -->
## Description

**As a** Provider**,**

**I want to** decommission an infrastructure resource when the termination conditions from the usage contract are met

**so that** I ensure that the Consumer cannot continue using the resource after the termination of the usage contract

**Acceptance Criteria**

**Given** a usage contract of an infrastructure resource for which the termination conditions are met

**When** the usage contract is terminated

**Then** the access credentials of the infrastructure resource are deactivated

**And** the decommissioning process of the infrastructure resource is triggered

Note: The decommissioning of the infrastructure resource will be performed after the quarantine period set by the Infrastructure Provider (outside of the scope of Simpl-Open).

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27797 - A Provider terminates a usage contract when the termination conditions from the usage contract are met](../README.md) (L2 Requirement)

