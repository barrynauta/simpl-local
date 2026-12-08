<!--
key: SIMPL-27816
type: Epic
summary: A Provider suspends a usage contract by providing a reason
status: Defined
priority: Low
epic_name: A Provider suspends a usage contract by providing a reason
requirement_type: [Functional]
components: [Contract Management]
parents: [SIMPL-27790]
created: 2026-05-19
updated: 2026-12-03
-->

# SIMPL-27816 - A Provider suspends a usage contract by providing a reason

> **Trace:** [BP11 · SIMPL-27777](../../../README.md) (L0) › [SIMPL-27787](../../README.md) (L1) › [SIMPL-27790](../README.md) (L2) › SIMPL-27816 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider suspends a usage contract by providing a reason**

<!-- field: description -->
## Description

**As a** Provider,

**I want to** suspend a selected usage contract via UI or API,

**so that** I have the flexibility to temporarily remove access to a resource for the specific reasons I have provided (e.g. breach of a usage policy).

**Acceptance Criteria**

**Given** I am authenticated as a Provider,

**And** I have access rights to manage usage contracts,

**When** I suspend a selected usage contract and provide a reason via UI or API,

**Then** the Consumer receives a notification that the usage contract is suspend,

**And** the Consumer cannot submit a consumption request for the related resource anymore.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27790 - A Provider suspends a usage contract by providing a reason](../README.md) (L2 Requirement)

