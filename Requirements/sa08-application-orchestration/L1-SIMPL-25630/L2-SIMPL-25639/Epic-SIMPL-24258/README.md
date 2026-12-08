<!--
key: SIMPL-24258
type: Epic
summary: A Provider deletes a workflow
status: Defined
priority: Low
epic_name: A Provider deletes a workflow
requirement_type: [Functional]
parents: [SIMPL-25639]
children: [SIMPL-26054]
created: 2026-02-19
updated: 2026-12-01
-->

# SIMPL-24258 - A Provider deletes a workflow

> **Trace:** [SA08 · SIMPL-25627](../../../README.md) (L0) › [SIMPL-25630](../../README.md) (L1) › [SIMPL-25639](../README.md) (L2) › SIMPL-24258 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider deletes a workflow**

<!-- field: description -->
## Description

As a **Provider**,

I want to delete an existing application workflow via a workflow management process,

so that I can remove obsolete or unnecessary workflow implementations while ensuring that historical execution information remains available for traceability.

**AC1. Provider retrieves deletion status**

**Given** I am authenticated as a Provider

**When** I request the deletion eligibility status of an application workflow

**Then** Simpl-Open returns the list of application resource descriptions that reference the workflow

**And** if the list is empty, the workflow is eligible for deletion

**AC2. Provider deletes an application workflow**

**Given** I am authenticated as a Provider

**and** the application workflow I want to delete has no active dependencies

**When** I delete the workflow using the workflow management process

**Then** the workflow is deleted

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25639 - A Provider deletes an application workflow](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-26054 - Check Whether an Application Workflow Has Associated Resource Description](Story-SIMPL-26054/README.md) (Story)

