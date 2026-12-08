<!--
key: SIMPL-31854
type: Epic
summary: A Provider triggers the deactivation of the access credentials of an infrastructure resource when the usage contract is suspended
status: Defined
priority: Low
epic_name: A Provider triggers the deactivation of the access credentials of an infrastructure resource when the usage contract is suspended
requirement_type: [Functional]
parents: [SIMPL-27790]
created: 2026-08-18
updated: 2026-12-04
-->

# SIMPL-31854 - A Provider triggers the deactivation of the access credentials of an infrastructure resource when the usage contract is suspended

> **Trace:** [BP11 · SIMPL-27777](../../../README.md) (L0) › [SIMPL-27787](../../README.md) (L1) › [SIMPL-27790](../README.md) (L2) › SIMPL-31854 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider triggers the deactivation of the access credentials of an infrastructure resource when the usage contract is suspended**

<!-- field: description -->
## Description

**As a** Provider**,**

**I want to** deactivate the access credentials of an infrastructure resource when the usage contract is suspended

**so that** I ensure that the Consumer cannot continue using the resource during the suspension of the usage contract

**Acceptance Criteria**

**Given** a usage contract of an infrastructure resource

**When** the usage contract is suspended

**Then** the access credentials of the infrastructure resource are deactivated

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27790 - A Provider suspends a usage contract by providing a reason](../README.md) (L2 Requirement)

