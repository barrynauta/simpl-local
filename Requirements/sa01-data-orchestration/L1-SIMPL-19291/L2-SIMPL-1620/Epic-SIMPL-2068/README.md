<!--
key: SIMPL-2068
type: Epic
summary: Participant captures dataset lineage for processed datasets
status: Defined
priority: Low
epic_name: Participant captures dataset lineage for processed datasets
requirement_type: [Functional]
parents: [SIMPL-1620]
children: [SIMPL-25746, SIMPL-25747, SIMPL-27497]
created: 2024-07-04
updated: 2026-12-01
-->

# SIMPL-2068 - Participant captures dataset lineage for processed datasets

> **Trace:** [SA01 · SIMPL-16074](../../../README.md) (L0) › [SIMPL-19291](../../README.md) (L1) › [SIMPL-1620](../README.md) (L2) › SIMPL-2068 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Participant captures dataset lineage for processed datasets**

<!-- field: description -->
## Description

As a **Participant (Data Provider or Data Consumer)**,

**I want** dataset lineage to be automatically captured when I process datasets using Simpl-Open workflows,

**so that** I can understand dataset origins, applied transformations, and derivation relationships, ensuring transparency and traceability of data processing activities.

**Acceptance Criteria:**

**Scenario:** Dataset lineage is captured during workflow execution

- **Given** a data orchestration or processing workflow exists in Simpl-Open,\
  **and** the workflow processes one or more datasets,
- **When** the workflow execution completes,
- **Then** Simpl-Open must automatically capture lineage metadata describing source datasets, processing steps, and resulting datasets\
  **and** the lineage metadata must be linked with the corresponding resource description of dataset.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1620 - Participant tracks data lineage for processed datasets](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-25746 - Provider configures lineage metadata at job and service level](Story-SIMPL-25746/README.md) (Story)
- 🔗 [SIMPL-25747 - Participant captures lineage within workflows](Story-SIMPL-25747/README.md) (Story)
- 🔗 [SIMPL-27497 - Provider generates PROV-O lineage report for processed datasets](Story-SIMPL-27497/README.md) (Story)

