<!--
key: SIMPL-28906
type: Epic
summary: A Provider performs follow-up actions when the automated checks detect a usage contract breach
status: Defined
priority: Low
epic_name: A Provider performs follow-up actions when the automated checks detect a usage contract breach
requirement_type: [Functional]
parents: [SIMPL-28905]
created: 2026-06-17
updated: 2026-12-01
-->

# SIMPL-28906 - A Provider performs follow-up actions when the automated checks detect a usage contract breach

> **Trace:** [BP11 · SIMPL-27777](../../../README.md) (L0) › [SIMPL-28467](../../README.md) (L1) › [SIMPL-28905](../README.md) (L2) › SIMPL-28906 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider performs follow-up actions when the automated checks detect a usage contract breach**

<!-- field: description -->
## Description

**As a** Provider

**I want to** perform the predefined follow-up actions in the case of non-compliance with the usage policy constraints

**So that** I can intervene swiftly when the usage policies of my resource are not followed correctly (e.g. suspension of the usage contract)

**Acceptance criteria**

**Given** an established usage contract

**and** the resource is provided to the Consumer

**and** the Simpl-Open agent of the Provider regularly checks whether the Consumer's usage of the resource is compliant with the usage policy constraints

**When** non-compliance to the usage policies is detected

**Then** the Simpl-Open agent of the Provider sends a notification to the Consumer and Provider

**and** performs the predefined policy actions

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-28905 - A Provider performs follow-up actions after a usage contract breach](../README.md) (L2 Requirement)

