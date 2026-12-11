<!--
key: SIMPL-24162
type: Epic
summary: A Participant reads structured dataset
status: Defined
priority: Low
epic_name: A Participant reads structured dataset
requirement_type: [Functional]
parents: [SIMPL-23819]
children: [SIMPL-24631]
created: 2026-02-18
updated: 2026-12-01
-->

# SIMPL-24162 - A Participant reads structured dataset

> **Trace:** [SA02 · SIMPL-16072](../../../README.md) (L0) › [SIMPL-23804](../../README.md) (L1) › [SIMPL-23819](../README.md) (L2) › SIMPL-24162 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant reads structured dataset**

<!-- field: description -->
## Description

| | |
| --- | --- |
| As a | Participant (Data Provider or Data Consumer) |
| I want | to read structured data in the following formats such as CSV, Excel, TSV, Parquet |
| So that | I can work with multiple data formats in Simpl-Open workflows. |

**Acceptance criteria:**

**AC1. Participant reads structured data**

**Given** a Participant has a workflow that includes a read operation step to read the dataset in CSV, Excel, TSV, or Parquet format

**When** the Participant runs the workflow

**Then** the dataset is successfully parsed into an internal representation usable as input to downstream workflow steps

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-23819 - A Participant processes structured dataset types](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-24631 - Participant reads different types of structured datasets from different storage systems](Story-SIMPL-24631/README.md) (Story)

