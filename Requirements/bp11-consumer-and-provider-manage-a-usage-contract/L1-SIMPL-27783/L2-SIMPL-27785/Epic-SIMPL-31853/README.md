<!--
key: SIMPL-31853
type: Epic
summary: A Provider triggers the decommissioning of an infrastructure resource when revocation request is accepted
status: Defined
priority: Low
epic_name: A Provider triggers the decommissioning of an infrastructure resource when revocation request is accepted
requirement_type: [Functional]
parents: [SIMPL-27785]
created: 2026-08-18
updated: 2026-12-04
-->

# SIMPL-31853 - A Provider triggers the decommissioning of an infrastructure resource when revocation request is accepted

> **Trace:** [BP11 · SIMPL-27777](../../../README.md) (L0) › [SIMPL-27783](../../README.md) (L1) › [SIMPL-27785](../README.md) (L2) › SIMPL-31853 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider triggers the decommissioning of an infrastructure resource when revocation request is accepted**

<!-- field: description -->
## Description

**As a** Provider**,**

**I want to** decommission an infrastructure resource when the revocation request of the usage contract is accepted

**so that** I ensure that the Consumer cannot continue using the resource after the revocation of the usage contract

**Acceptance Criteria**

**Given** a usage contract of an infrastructure resource for which the revocation request is accepted\*\*

**When** I the usage contract is revoked

**Then** the access credentials of the infrastructure resource are deactivated

**And** the decommissioning process of the infrastructure resource is triggered

Note: The decommissioning of the infrastructure resource will be performed after the quarantine period set by the Infrastructure Provider (outside of the scope of Simpl-Open).

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27785 - A Provider and Consumer respond to a revocation request for a usage contract](../README.md) (L2 Requirement)

