<!--
key: SIMPL-23855
type: Epic
summary: A Participant writes structured dataset
status: Defined
priority: Low
epic_name: A Participant writes structured dataset
requirement_type: [Functional]
parents: [SIMPL-23819]
children: [SIMPL-24632]
created: 2026-02-10
updated: 2026-12-01
-->

# SIMPL-23855 - A Participant writes structured dataset

> **Trace:** [SA02 · SIMPL-16072](../../../README.md) (L0) › [SIMPL-23804](../../README.md) (L1) › [SIMPL-23819](../README.md) (L2) › SIMPL-23855 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant writes structured dataset**

<!-- field: description -->
## Description

| | |
| --- | --- |
| As a | Participant (Data Provider or Data Consumer) |
| I want | to write structured data in the following formats such as CSV, Excel, TSV, Parquet |
| So that | I can work with multiple data formats in Simpl-Open workflows. |

**Acceptance criteria:**

**AC1. Participant write structured data**

**Given** a Participant has a workflow that includes a write operation to write the dataset in CSV, Excel, TSV, or Parquet format

**When** the Participant runs the workflow

**Then** the dataset is successfully written to the configured storage location in the selected format.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-23819 - A Participant processes structured dataset types](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-24632 - Participant writes different types of structured datasets to different storage systems](Story-SIMPL-24632/README.md) (Story)

