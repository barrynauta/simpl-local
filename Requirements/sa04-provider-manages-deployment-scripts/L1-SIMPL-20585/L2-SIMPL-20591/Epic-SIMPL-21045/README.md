<!--
key: SIMPL-21045
type: Epic
summary: A Provider retrieves the details of an existing deployment script
status: Ready for validation and verification
priority: Low
epic_name: A Provider retrieves the details of an existing deployment script
requirement_type: [Functional]
parents: [SIMPL-20591]
created: 2025-11-19
updated: 2026-12-01
-->

# SIMPL-21045 - A Provider retrieves the details of an existing deployment script

> **Trace:** [SA04 · SIMPL-20583](../../../README.md) (L0) › [SIMPL-20585](../../README.md) (L1) › [SIMPL-20591](../README.md) (L2) › SIMPL-21045 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider retrieves the details of an existing deployment script**

<!-- field: description -->
## Description

**As a** Provider,

**I want to** retrieve the details of an existing deployment script via UI or API,

**so that** I can review the details of its building blocks and content and decide whether to update it.

---

**Acceptance Criteria**:

**Given** I am authenticated as a Provider user with a role authorising deployment script management

**And** the deployment script I request exists

**When** I request the details of a deployment script via UI or API

**Then** Simpl-Open returns the details of the deployment script.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-20591 - A Provider consult the details of a deployment script](../README.md) (L2 Requirement)

