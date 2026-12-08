<!--
key: SIMPL-19334
type: Epic
summary: A Participant manually starts the execution of a data orchestration workflow
status: Defined
priority: Low
epic_name: A Participant manually starts the execution of a data orchestration workflow
requirement_type: [Functional]
parents: [SIMPL-19318]
created: 2025-10-08
updated: 2026-12-01
-->

# SIMPL-19334 - A Participant manually starts the execution of a data orchestration workflow

> **Trace:** [SA01 · SIMPL-16074](../../../README.md) (L0) › [SIMPL-19291](../../README.md) (L1) › [SIMPL-19318](../README.md) (L2) › SIMPL-19334 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant manually starts the execution of a data orchestration workflow**

<!-- field: description -->
## Description

| | |
| --- | --- |
| **As a** | Participant |
| **I want** | to manually trigger the execution of a workflow |
| **so that** | I can run the defined logic and view the results of it |

**Acceptance Criteria**

**AC1. Manual Trigger via UI and API**

| | |
| --- | --- |
| **Given** |  I am an authenticated user of a participant with a role authorising to access the data orchestration workflows |
| **and** | an existing workflow with a valid configuration, |
| **When** | I manually trigger its execution via UI or API, |
| **Then** | Simpl-Open executes a new run of that workflow |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19318 - Participant manually executes a data orchestration workflow](../README.md) (L2 Requirement)

