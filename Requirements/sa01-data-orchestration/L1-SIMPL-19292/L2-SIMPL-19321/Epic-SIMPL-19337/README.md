<!--
key: SIMPL-19337
type: Epic
summary: A Participant captures data orchestration workflow execution logs
status: Defined
priority: Low
epic_name: A Participant captures data orchestration workflow execution logs
requirement_type: [Functional]
parents: [SIMPL-19321]
created: 2025-10-08
updated: 2026-12-01
-->

# SIMPL-19337 - A Participant captures data orchestration workflow execution logs

> **Trace:** [SA01 · SIMPL-16074](../../../README.md) (L0) › [SIMPL-19292](../../README.md) (L1) › [SIMPL-19321](../README.md) (L2) › SIMPL-19337 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant captures data orchestration workflow execution logs**

<!-- field: description -->
## Description

| | |
| --- | --- |
| **As a** | Participant |
| **I want** | Simpl-Open to capture and store detailed execution logs of workflows |
| **so that** | I can have them available both during execution and retrospectively to monitor my executions. |

**Acceptance Criteria**

**AC1. Real-Time Log Capture**

| | |
| --- | --- |
| **Given** |  I am an authenticated user of a participant with a role authorising to access the data orchestration workflows |
| **and** | a workflow is being executed |
| **When** | the execution starts and progresses through its defined steps |
| **Then** | Simpl-Open captures detailed execution logs in real time  |
| **and** | persist them in the designated logging storage |

**AC2. Log Completeness**

| | |
| --- | --- |
| **Given** |  I am an authenticated user of a participant with a role authorising to access the data orchestration workflows |
| **and** | a workflow is being executed |
| **When** | logs are generated |
| **Then** | Simpl-Open captures all relevant information, including at minimum: • Timestamp of when each event occurred. • Type of event recorded during the workflow execution. • Identifier of the workflow step or operation involved. • Status or outcome of the step at the time of the event. • Error details when a failure occurs. • Duration of the step when available. • Any user-provided information configured for the step during the workflow definition phase. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19321 - Participant captures data orchestration workflow execution logs](../README.md) (L2 Requirement)

