<!--
key: SIMPL-29980
type: Epic
summary: A Provider verifies the resource consent status before creating a usage contract offer
status: Defined
priority: Low
epic_name: A Provider verifies the resource consent status before creating a usage contract offer
requirement_type: [Functional]
parents: [SIMPL-29979]
created: 2026-07-08
updated: 2026-12-01
-->

# SIMPL-29980 - A Provider verifies the resource consent status before creating a usage contract offer

> **Trace:** [BP07 · SIMPL-10770](../../../README.md) (L0) › [SIMPL-16694](../../README.md) (L1) › [SIMPL-29979](../README.md) (L2) › SIMPL-29980 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider verifies the resource consent status before creating a usage contract offer**

<!-- field: description -->
## Description

**As a** Provider

**I want** to automatically verify whether the status of the resource consent assertion linked to the resource description is active,

**so that** I can only engage in a contract negotiation if the resource consent assertion is active.

**Acceptance criteria:**

**Given** I am authenticated as a Provider,

**and** I receive a Consumer's usage contract request for a resource description,

**when** I validate successfully that the status of the resource consent assertion linked to the resource description is active,

**then** the contract negotiation proceeds.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-29979 - A Provider verifies the resource consent status](../README.md) (L2 Requirement)

