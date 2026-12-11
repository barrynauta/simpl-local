<!--
key: SIMPL-19329
type: Epic
summary: A Participant gets details of the existing data orchestration workflow
status: Defined
priority: Low
epic_name: A Participant gets details of the existing data orchestration workflow
requirement_type: [Functional]
parents: [SIMPL-19313]
created: 2025-10-08
updated: 2026-12-01
-->

# SIMPL-19329 - A Participant gets details of the existing data orchestration workflow

> **Trace:** [SA01 · SIMPL-16074](../../../README.md) (L0) › [SIMPL-19288](../../README.md) (L1) › [SIMPL-19313](../README.md) (L2) › SIMPL-19329 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant gets details of the existing data orchestration workflow**

<!-- field: description -->
## Description

| | |
| --- | --- |
| **As a** | Participant |
| **I want** | to retrieve the details of the existing workflow I have previously created |
| **so that** | I can understand the existing automation steps. |

###### **AC1. Workflow Details Retrieval**

| | |
| --- | --- |
| **Given** |  I am an authenticated user of a participant with a role authorising to access the data orchestration workflows |
| **and** | that the user has retrieved the list of their workflows, |
| **When** | I select a workflow from the list via the UI, or request its details via the API, |
| **Then** | Simpl-Open returns the full details of that workflow: • Workflow identification (name, description, status) • Workflow structure (steps and their sequence or dependencies) • Configuration defined during workflow creation, including inputs, parameters, triggers and any user-defined options • Operational information, such as past executions and their outcomes, when available |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19313 - Participant consults the details of a data orchestration workflow](../README.md) (L2 Requirement)

