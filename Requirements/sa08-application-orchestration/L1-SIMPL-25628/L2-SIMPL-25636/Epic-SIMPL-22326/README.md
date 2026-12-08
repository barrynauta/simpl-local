<!--
key: SIMPL-22326
type: Epic
summary: A Provider consults an overview of their application workflows
status: Defined
priority: Medium
epic_name: A Provider consults an overview of their application workflows
requirement_type: [Functional]
business_process: [5_A_provider_adds_a_new_Resource_to_Dataspace]
parents: [SIMPL-25636]
created: 2025-12-11
updated: 2026-12-01
-->

# SIMPL-22326 - A Provider consults an overview of their application workflows

> **Trace:** [SA08 · SIMPL-25627](../../../README.md) (L0) › [SIMPL-25628](../../README.md) (L1) › [SIMPL-25636](../README.md) (L2) › SIMPL-22326 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **5_A_provider_adds_a_new_Resource_to_Dataspace**
>
> Epic Name: **A Provider consults an overview of their application workflows**

<!-- field: description -->
## Description

As a **Provider**,

I want to retrieve the list of existing application workflows previously created,

so that I can review them and decide whether any action is required.

**AC1. Provider retrieves the list of their application workflows**

**Given** I am authenticated as a Provider

**and** I am autorised to manage application workflows

**When** I request the list of my application workflows

**Then** Simpl-Open provides me all my application workflows and their metadata

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25636 - A Provider consults an overview of their own application workflows](../README.md) (L2 Requirement)

