<!--
key: SIMPL-19332
type: Epic
summary: A Participant deletes a data orchestration workflow that is not referenced by any published dataset
status: Defined
priority: Low
epic_name: A Participant deletes a data orchestration workflow that is not referenced by any published dataset
requirement_type: [Functional]
parents: [SIMPL-19317]
created: 2025-10-08
updated: 2026-12-01
-->

# SIMPL-19332 - A Participant deletes a data orchestration workflow that is not referenced by any published dataset

> **Trace:** [SA01 · SIMPL-16074](../../../README.md) (L0) › [SIMPL-19290](../../README.md) (L1) › [SIMPL-19317](../README.md) (L2) › SIMPL-19332 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant deletes a data orchestration workflow that is not referenced by any published dataset**

<!-- field: description -->
## Description

| | |
| --- | --- |
| **As a** | Participant |
| **I want** | to delete an existing data orchestration workflow, |
| **so that** | I can remove obsolete or unnecessary workflow implementations while ensuring that historical execution information remains available for traceability. |

**AC1. Provider retrieves deletion status**

| | |
| --- | --- |
| **Given** | I am an authenticated user of a participant with a role authorising to access the data orchestration workflows |
| **When** | I request the deletion eligibility status of a data orchestration workflow |
| **and** | the system returns the list of data resource descriptions that reference the workflow |
| **Then** | if the list is empty, the workflow is eligible for deletion |

**AC2. Provider deletes a data orchestration workflow**

| | |
| --- | --- |
| **Given** | I am an authenticated user of a participant with a role authorising to access the data orchestration workflows |
| **and** | the data orchestration workflow I want to delete has no active dependencies |
| **When** | I delete the workflow using the workflow management process |
| **Then** | the workflow is deleted  |

**AC3. Audit Logs Retention after Deletion**

| | |
| --- | --- |
| **Given** | a deleted data orchestration workflow, |
| **When** | the deletion is completed, |
| **Then** | all past execution logs related to that workflow are preserved |

**AC4. Definition Retention after Deletion**

| | |
| --- | --- |
| **Given** | a deleted data orchestration workflow, |
| **When** | the deletion is completed, |
| **Then** | previous versions remain in the version history |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19317 - Participant deletes a data orchestration workflow](../README.md) (L2 Requirement)

