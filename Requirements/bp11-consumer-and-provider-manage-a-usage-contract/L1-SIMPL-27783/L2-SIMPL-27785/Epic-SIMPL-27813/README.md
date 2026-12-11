<!--
key: SIMPL-27813
type: Epic
summary: A Provider and Consumer respond to a revocation request for a usage contract
status: Defined
priority: Low
epic_name: A Provider and Consumer respond to a revocation request for a usage contract
requirement_type: [Functional]
components: [Contract Management]
parents: [SIMPL-27785]
created: 2026-05-19
updated: 2026-12-03
-->

# SIMPL-27813 - A Provider and Consumer respond to a revocation request for a usage contract

> **Trace:** [BP11 · SIMPL-27777](../../../README.md) (L0) › [SIMPL-27783](../../README.md) (L1) › [SIMPL-27785](../README.md) (L2) › SIMPL-27813 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider and Consumer respond to a revocation request for a usage contract**

<!-- field: description -->
## Description

**As a** Provider or Consumer,

**I want to** respond to a revocation request for a usage contract via UI and API,

**so that** I have the flexibility to dispute any revocations that are requested for my usage contracts.

**Acceptance Criteria**

**Given** I am authenticated as a Provider or Consumer,

**And** I have access rights to manage usage contracts,

**When** I have received a request for revocation of one of my usage contracts,

**And** I respond via UI or API to the revocation request with accept/deny and a justification in case of denial,

**Then** the counter-party of the usage contract (Provider or Consumer) receives the response to my revocation request

**And** the usage contract is revoked in case the revocation request is accepted

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27785 - A Provider and Consumer respond to a revocation request for a usage contract](../README.md) (L2 Requirement)

