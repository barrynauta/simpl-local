<!--
key: SIMPL-19339
type: Epic
summary: A Participant views the status indicator of a data orchestration workflow
status: Defined
priority: Low
epic_name: A Participant views the status indicator of a data orchestration workflow
requirement_type: [Functional]
parents: [SIMPL-19322]
created: 2025-10-08
updated: 2026-12-01
-->

# SIMPL-19339 - A Participant views the status indicator of a data orchestration workflow

> **Trace:** [SA01 · SIMPL-16074](../../../README.md) (L0) › [SIMPL-19292](../../README.md) (L1) › [SIMPL-19322](../README.md) (L2) › SIMPL-19339 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant views the status indicator of a data orchestration workflow**

<!-- field: description -->
## Description

| | |
| --- | --- |
| **As a** | Participant |
| **I want** | to view the current status of a workflow (e.g., running, completed, failed), |
| **so that** | I can get an immediate overview of execution progress and final outcome without checking detailed logs |

**Acceptance Criteria**

**AC1. Workflow Status Indicators**

| | |
| --- | --- |
| **Given** | I am an authenticated user of a participant with a role authorising to access the data orchestration workflow execution logs |
| **and** | one or more workflows are currently executing or completed, |
| **When** | I view the data orchestration workflow list or detail page, |
| **Then** | Simpl-Open displays the correct execution status (e.g., *Running*, *Completed*, *Failed*), |
| **and** | the displayed status is updated dynamically as the workflow progresses. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19322 - Participant monitors a data orchestration workflow](../README.md) (L2 Requirement)

