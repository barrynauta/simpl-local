<!--
key: SIMPL-27820
type: Epic
summary: A Provider terminates a usage contract when the termination conditions from the usage contract are met
status: Defined
priority: Low
epic_name: A Provider terminates a usage contract when the termination conditions from the usage contract are met
requirement_type: [Functional]
components: [Contract Management]
parents: [SIMPL-27797]
created: 2026-05-19
updated: 2026-12-03
-->

# SIMPL-27820 - A Provider terminates a usage contract when the termination conditions from the usage contract are met

> **Trace:** [BP11 · SIMPL-27777](../../../README.md) (L0) › [SIMPL-27796](../../README.md) (L1) › [SIMPL-27797](../README.md) (L2) › SIMPL-27820 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider terminates a usage contract when the termination conditions from the usage contract are met**

<!-- field: description -->
## Description

**As a** Provider,

**I want to** terminate a usage contract via UI and API,

**so that** I can make remove access to a resource when the termination conditions from the usage contract are met.

**Acceptance Criteria**

**Given** I am authenticated as a Provider,

**And** I have access rights to manage usage contracts,

**When** I terminate a usage contract via UI or API,

**And** I provide a justification,

**Then** the Consumer receives a notification that the usage contract is terminated,

**And** the Consumer cannot submit a consumption request for the related resource anymore.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27797 - A Provider terminates a usage contract when the termination conditions from the usage contract are met](../README.md) (L2 Requirement)

