<!--
key: SIMPL-27812
type: Epic
summary: A Provider and Consumer request the revocation of a usage contract
status: Defined
priority: Low
epic_name: A Provider and Consumer request the revocation of a usage contract
requirement_type: [Functional]
components: [Contract Management]
parents: [SIMPL-27784]
created: 2026-05-19
updated: 2026-12-03
-->

# SIMPL-27812 - A Provider and Consumer request the revocation of a usage contract

> **Trace:** [BP11 · SIMPL-27777](../../../README.md) (L0) › [SIMPL-27783](../../README.md) (L1) › [SIMPL-27784](../README.md) (L2) › SIMPL-27812 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider and Consumer request the revocation of a usage contract**

<!-- field: description -->
## Description

**As a** Provider or Consumer,

**I want to** request the revocation of a selected usage contract via UI or API,

**so that** I have the flexibility to discontinue my contractual obligations for the specific reasons I have provided.

**Acceptance Criteria**

**Given** I am authenticated as a Provider or Consumer,

**And** I have access rights to manage usage contracts,

**When** I request the revocation of a selected usage contract and provide a reason via UI or API,

**Then** the counter-party of the usage contract (Provider or Consumer) receives my revocation request.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27784 - A Provider and Consumer request the revocation of a usage contract](../README.md) (L2 Requirement)

