<!--
key: SIMPL-19338
type: Epic
summary: A Participant views data orchestration workflow logs
status: Defined
priority: Low
epic_name: A Participant views data orchestration workflow logs
requirement_type: [Functional]
parents: [SIMPL-19322]
created: 2025-10-08
updated: 2026-12-01
-->

# SIMPL-19338 - A Participant views data orchestration workflow logs

> **Trace:** [SA01 · SIMPL-16074](../../../README.md) (L0) › [SIMPL-19292](../../README.md) (L1) › [SIMPL-19322](../README.md) (L2) › SIMPL-19338 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant views data orchestration workflow logs**

<!-- field: description -->
## Description

| | |
| --- | --- |
| **As a** | Participant |
| **I want** | to access detailed real-time logs of the automation workflow executions, |
| **so that** | I can diagnose issues in detail and ensure correct execution step by step |

**Acceptance Criteria**

**AC1. Real-Time Log Visibility**

| | |
| --- | --- |
| **Given** |  I am an authenticated user of a participant with a role authorising to access the data orchestration workflows |
| **and** | a workflow is being executed, |
| **When** | I open the execution view in the UI, |
| **Then** | Simpl-Open displays log entries as soon as they are emitted by the workflow engine, |
| **and** | new log entries appear in the UI without requiring the user to refresh the page, |
| **and** | the sequence of log entries reflects the actual order of execution steps. |

\*\*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19322 - Participant monitors a data orchestration workflow](../README.md) (L2 Requirement)

