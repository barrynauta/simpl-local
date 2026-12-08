<!--
key: SIMPL-28469
type: Epic
summary: A Provider performs follow-up actions when the automated checks detect non-compliance of the credit status of a usage contract
status: Defined
priority: Low
epic_name: A Provider performs follow-up actions when the automated checks detect non-compliance of the credit status of a usage contract
requirement_type: [Functional]
parents: [SIMPL-28468]
created: 2026-06-03
updated: 2026-12-01
-->

# SIMPL-28469 - A Provider performs follow-up actions when the automated checks detect non-compliance of the credit status of a usage contract

> **Trace:** [BP11 · SIMPL-27777](../../../README.md) (L0) › [SIMPL-28467](../../README.md) (L1) › [SIMPL-28468](../README.md) (L2) › SIMPL-28469 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider performs follow-up actions when the automated checks detect non-compliance of the credit status of a usage contract**

<!-- field: description -->
## Description

**As a** Provider

**I want to** perform the predefined follow-up actions in the case of non-compliance with the credit status from my usage contract

**So that** I can intervene swiftly in the case of non-compliance (e.g. suspension of the usage contract)

**Acceptance criteria**

**Given** an established usage contract

**and** the resource is consumed by the Consumer

**and** Simpl-Open of the Provider regularly checks compliance of the credit status of the usage contract

**When** non-compliance of the credit status of the usage contract is detected

**Then** the Simpl-Open of the Provider sends a notification to the Consumer and Provider

**and** performs the predefined actions (e.g. suspension of the usage contract)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-28468 - A Provider performs follow-up actions in case of non-compliance of the credit status of a usage contract](../README.md) (L2 Requirement)

