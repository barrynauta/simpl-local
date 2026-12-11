<!--
key: SIMPL-19323
type: Epic
summary: A Participant defines a new data orchestration workflow
status: Defined
priority: Low
epic_name: A Participant defines a new data orchestration workflow
requirement_type: [Functional]
parents: [SIMPL-19311]
created: 2025-10-08
updated: 2026-12-01
-->

# SIMPL-19323 - A Participant defines a new data orchestration workflow

> **Trace:** [SA01 · SIMPL-16074](../../../README.md) (L0) › [SIMPL-19287](../../README.md) (L1) › [SIMPL-19311](../README.md) (L2) › SIMPL-19323 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant defines a new data orchestration workflow**

<!-- field: description -->
## Description

| | |
| --- | --- |
| **As a** | Participant |
| **I want** | to create new data orchestration workflow including: \* • Defining the services, using open-source libraries suggested by Simpl-Open or other open-source libraries, and control flow; • Defining the configurable parameters for the workflow • For scheduled triggers and triggers on data change, defining the execution configuration of the workflow, including execution parameters (for example, actual input datasets, output destinations), and the scheduling configuration (e.g., time, date, recurrence rules). |
| **so that** | I can perform the operation required by my business logic |

**Acceptance Criteria**

**AC1. Workflow definition via code**

| | |
| --- | --- |
| **Given** | I am an authenticated user |
| **When** | defining a data orchestration workflow |
| **Then** | I am able to define workflow steps and their logic using code through integrated workflow tooling. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19311 - Participant creates a new data orchestration workflow](../README.md) (L2 Requirement)

