<!--
key: SIMPL-27811
type: Epic
summary: A Provider and Consumer consult the details of a usage contract
status: Defined
priority: Low
epic_name: A Provider and Consumer consult the details of a usage contract
requirement_type: [Functional]
components: [Contract Management]
parents: [SIMPL-27782]
created: 2026-05-19
updated: 2026-12-01
-->

# SIMPL-27811 - A Provider and Consumer consult the details of a usage contract

> **Trace:** [BP11 · SIMPL-27777](../../../README.md) (L0) › [SIMPL-27780](../../README.md) (L1) › [SIMPL-27782](../README.md) (L2) › SIMPL-27811 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider and Consumer consult the details of a usage contract**

<!-- field: description -->
## Description

**As a** Provider or Consumer,

**I want to** consult details of a specific usage contract via a UI or API,

**so that** I can understand the details and status of that specific usage contract and take any necessary actions where needed.

**Acceptance Criteria**

**Given** I am authenticated as a Provider or Consumer,

**And** I have access rights to manage usage contracts,

**When** I request the details of a specific usage contract via UI or API,

**Then** Simpl-Open returns the following information of that usage contract:

- Resource description properties (incl. access and usage policies);
- Contract clauses;
- Consumer or Provider;
- Expiration date;
- Consent status;
- Status.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27782 -  A Provider and Consumer consult the details of a usage contract](../README.md) (L2 Requirement)

