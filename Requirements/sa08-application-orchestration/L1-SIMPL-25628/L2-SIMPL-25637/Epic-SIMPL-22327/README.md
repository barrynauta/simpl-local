<!--
key: SIMPL-22327
type: Epic
summary: A Provider consults details of an existing application workflow
status: Defined
priority: Low
epic_name: A Provider consults details of an existing application workflow
requirement_type: [Functional]
parents: [SIMPL-25637]
created: 2025-12-11
updated: 2026-12-01
-->

# SIMPL-22327 - A Provider consults details of an existing application workflow

> **Trace:** [SA08 · SIMPL-25627](../../../README.md) (L0) › [SIMPL-25628](../../README.md) (L1) › [SIMPL-25637](../README.md) (L2) › SIMPL-22327 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider consults details of an existing application workflow**

<!-- field: description -->
## Description

As a **Provider**,

I want to retrieve the details of an existing application workflow previously created,

so that I can understand the defined automation steps and ensure that my actions align with them.

**AC1. Provider retrieves workflow details**

**Given** I am authenticated as a Provider

**and** I am autorised to manage application workflows

**When** I request the details of an application workflow

**Then** Simpl-Open returns the detailed automation steps of that application workflow

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25637 - A Provider consults the details of an application workflow](../README.md) (L2 Requirement)

