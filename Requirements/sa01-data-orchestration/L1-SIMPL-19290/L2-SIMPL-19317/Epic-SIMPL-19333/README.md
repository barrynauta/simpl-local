<!--
key: SIMPL-19333
type: Epic
summary: A Participant is prevented from deleting a data orchestration workflow with dependent datasets
status: Defined
priority: Low
epic_name: A Participant is prevented from deleting a data orchestration workflow with dependent datasets
requirement_type: [Functional]
parents: [SIMPL-19317]
children: [SIMPL-23647]
created: 2025-10-08
updated: 2026-12-01
-->

# SIMPL-19333 - A Participant is prevented from deleting a data orchestration workflow with dependent datasets

> **Trace:** [SA01 · SIMPL-16074](../../../README.md) (L0) › [SIMPL-19290](../../README.md) (L1) › [SIMPL-19317](../README.md) (L2) › SIMPL-19333 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant is prevented from deleting a data orchestration workflow with dependent datasets**

<!-- field: description -->
## Description

| | |
| --- | --- |
| **As a** | Participant |
| **I want** | the system to prevent deletion of workflows that are referenced by active published datasets |
| **so that** | I avoid breaking dataset dependencies and ensure the integrity of ongoing data processing during consumption. |

**Acceptance Criteria**

**AC1. Deletion Blocked for Dependent Workflows**

| | |
| --- | --- |
| **Given** | I am an authenticated user of a participant with a role authorising to access the data orchestration workflows |
| **and** | a data orchestration workflow is referenced by at least one published dataset in an active state, |
| **When** | I try to delete the workflow definition, |
| **Then** | Simpl-Open blocks the deletion of the workflow, |
| **and** | informs me that active published datasets reference the workflow. |

**AC2. Deletion Allowed for Non-Active Dependencies**

| | |
| --- | --- |
| **Given** | I am an authenticated user of a participant with a role authorising to access the data orchestration workflows |
| **and** | a data orchestration workflow is referenced only by revoked datasets, |
| **When** | I delete the workflow definition, |
| **Then** | Simpl-Open allows the deletion of the workflow, |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19317 - Participant deletes a data orchestration workflow](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-23647 - Check Whether a Workflow Has Associated Resource Descriptions](Story-SIMPL-23647/README.md) (Story)

