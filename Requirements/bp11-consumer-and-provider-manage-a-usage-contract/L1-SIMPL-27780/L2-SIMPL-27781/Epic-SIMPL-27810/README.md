<!--
key: SIMPL-27810
type: Epic
summary: A Provider and Consumer consult an overview of their usage contracts
status: In Progress
priority: Low
epic_name: A Provider and Consumer consult an overview of their usage contracts
requirement_type: [Functional]
components: [Contract Management]
parents: [SIMPL-27781]
created: 2026-05-19
updated: 2026-12-01
-->

# SIMPL-27810 - A Provider and Consumer consult an overview of their usage contracts

> **Trace:** [BP11 · SIMPL-27777](../../../README.md) (L0) › [SIMPL-27780](../../README.md) (L1) › [SIMPL-27781](../README.md) (L2) › SIMPL-27810 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider and Consumer consult an overview of their usage contracts**

<!-- field: description -->
## Description

**As a** Provider or Consumer,

**I want to** consult an overview of my usage contracts via UI or API,

**so that** I can understand the status of all my usage contracts and take any necessary actions where needed.

**Acceptance Criteria**

**Given** I am authenticated as a Provider or Consumer,

**And** I have access rights to manage usage contracts,

**When** I request an overview of my usage contracts via UI or API,

**Then** Simpl-Open returns all my usage contracts (including those still being established) with following information:

- Resource;
- Consumer or Provider;
- Expiration date;
- Consent status;
- Status.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27781 - A Provider and Consumer consult an overview of their usage contracts](../README.md) (L2 Requirement)

