<!--
key: SIMPL-27038
type: Epic
summary: "A Provider uploads a new deployment script for a VM [Improvement]"
status: In Progress
priority: Low
epic_name: "A Provider uploads a new deployment script for a VM [Improvement]"
requirement_type: [Functional]
parents: [SIMPL-20595]
children: [SIMPL-31367]
created: 2026-04-29
updated: 2026-12-03
-->

# SIMPL-27038 - A Provider uploads a new deployment script for a VM [Improvement]

> **Trace:** [SA04 · SIMPL-20583](../../../README.md) (L0) › [SIMPL-20594](../../README.md) (L1) › [SIMPL-20595](../README.md) (L2) › SIMPL-27038 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider uploads a new deployment script for a VM \[Improvement\]**

<!-- field: description -->
## Description

**As a** Provider,

**I want to** upload a new deployment script via UI or API for a VM

**so that** infrastructure resources can be deployed using consistent and reusable setups, ensuring operational speed and scalability.

**Acceptance Criteria**:

**Given** I am authenticated as a Provider user with a role authorising deployment script management

**When** I upload a new deployment script via UI or API

**And** select the output template for a VM deployment

**Then** Simpl-Open stores the deployment script

**And** Simpl-Open links the output template with the deployment script

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-20595 - A Provider uploads a new deployment script](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31367 - \[UI\]\[Integration\] Provider creates a Deployment Script with a Output Template](Story-SIMPL-31367/README.md) (Story)

