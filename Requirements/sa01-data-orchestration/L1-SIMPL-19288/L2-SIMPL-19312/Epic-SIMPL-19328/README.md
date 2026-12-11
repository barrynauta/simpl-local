<!--
key: SIMPL-19328
type: Epic
summary: A Participant gets the list of existing data orchestration workflows
status: Defined
priority: Low
epic_name: A Participant gets the list of existing data orchestration workflows
requirement_type: [Functional]
parents: [SIMPL-19312]
created: 2025-10-08
updated: 2026-12-01
-->

# SIMPL-19328 - A Participant gets the list of existing data orchestration workflows

> **Trace:** [SA01 · SIMPL-16074](../../../README.md) (L0) › [SIMPL-19288](../../README.md) (L1) › [SIMPL-19312](../README.md) (L2) › SIMPL-19328 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant gets the list of existing data orchestration workflows**

<!-- field: description -->
## Description

| | |
| --- | --- |
| **As a** | Participant |
| **I want** | to retrieve the list of existing workflows that belong to me |
| **so that** | I can review my workflows and see some details about it (name, last 5 runs date and status). |

###### **AC1. Workflow Inventory Retrieval**

| | |
| --- | --- |
| **Given** |  I am an authenticated user of a participant with a role authorising to access the data orchestration workflows |
| **When** | I request the list of my workflows via UI or API, |
| **Then** | Simpl-Open returns all workflows that belong to that Participant. |

######

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19312 - Participant consults an overview of their own data orchestration workflows](../README.md) (L2 Requirement)

