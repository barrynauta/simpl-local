<!--
key: SIMPL-27048
type: Epic
summary: A Provider deletes a selected output template
status: Defined
priority: Low
epic_name: A Provider deletes a selected output template
requirement_type: [Functional]
parents: [SIMPL-27047]
created: 2026-04-29
updated: 2026-12-01
-->

# SIMPL-27048 - A Provider deletes a selected output template

> **Trace:** [SA04 · SIMPL-20583](../../../README.md) (L0) › [SIMPL-27046](../../README.md) (L1) › [SIMPL-27047](../README.md) (L2) › SIMPL-27048 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider deletes a selected output template**

<!-- field: description -->
## Description

**As a** Provider

**I want to** delete an output template using UI or API

**so that** the output template cannot be linked anymore to a deployment script.

**Acceptance Criteria**:

**Given** I am authenticated as a Provider user with a role authorising deployment script management

**When** I delete an output template via UI or API,

**Then** the output template cannot be used anymore to link to a deployment script.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27047 - A Provider deletes a selected output template](../README.md) (L2 Requirement)

