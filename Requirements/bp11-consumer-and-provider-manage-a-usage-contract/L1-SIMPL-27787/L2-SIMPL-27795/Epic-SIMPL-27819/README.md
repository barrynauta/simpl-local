<!--
key: SIMPL-27819
type: Epic
summary: A Provider reactivates a suspended usage contract
status: Defined
priority: Low
epic_name: A Provider reactivates a suspended usage contract
requirement_type: [Functional]
components: [Contract Management]
parents: [SIMPL-27795]
created: 2026-05-19
updated: 2026-12-03
-->

# SIMPL-27819 - A Provider reactivates a suspended usage contract

> **Trace:** [BP11 · SIMPL-27777](../../../README.md) (L0) › [SIMPL-27787](../../README.md) (L1) › [SIMPL-27795](../README.md) (L2) › SIMPL-27819 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider reactivates a suspended usage contract**

<!-- field: description -->
## Description

**As a** Provider,

**I want to** reactivate a suspended usage contract via UI and API,

**so that** I can make the resource available again to the Consumer after a suspension of the usage contract.

**Acceptance Criteria**

**Given** I am authenticated as a Provider,

**And** I have access rights to manage usage contracts,

**When** I reactivate the suspended usage contract via UI or API,

**Then** the Consumer receives a notification that the usage contract is reactivated,

**And** the Consumer can again submit consumption requests for the related resource.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27795 -  A Provider reactivates a suspended usage contract](../README.md) (L2 Requirement)

