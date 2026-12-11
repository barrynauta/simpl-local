<!--
key: SIMPL-19340
type: Epic
summary: A Participant views historical data orchestration workflow logs
status: Defined
priority: Low
epic_name: A Participant views historical data orchestration workflow logs
requirement_type: [Functional]
parents: [SIMPL-19322]
created: 2025-10-08
updated: 2026-12-01
-->

# SIMPL-19340 - A Participant views historical data orchestration workflow logs

> **Trace:** [SA01 · SIMPL-16074](../../../README.md) (L0) › [SIMPL-19292](../../README.md) (L1) › [SIMPL-19322](../README.md) (L2) › SIMPL-19340 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant views historical data orchestration workflow logs**

<!-- field: description -->
## Description

| | |
| --- | --- |
| **As a** | Participant |
| **I want** | to retrieve historical logs of past workflow executions, |
| **so that** | I can audit previous runs, identify trends, and troubleshoot recurring issues. |

**Acceptance Criteria**

**AC1. Historical Log Availability**

| | |
| --- | --- |
| **Given** |  I am an authenticated user of a participant with a role authorising to access the data orchestration workflows |
| **and** | a workflow has completed in the past, |
| **When** | I request access to its historical logs, |
| **Then** | Simpl-Open provides the full set of stored logs for that specific execution. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19322 - Participant monitors a data orchestration workflow](../README.md) (L2 Requirement)

