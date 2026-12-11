<!--
key: SIMPL-23857
type: Epic
summary: A Participant works on a copy of the dataset
status: Defined
priority: Low
epic_name: A Participant works on a copy of the dataset
requirement_type: [Functional]
parents: [SIMPL-23820]
created: 2026-02-10
updated: 2026-12-01
-->

# SIMPL-23857 - A Participant works on a copy of the dataset

> **Trace:** [SA02 · SIMPL-16072](../../../README.md) (L0) › [SIMPL-23804](../../README.md) (L1) › [SIMPL-23820](../README.md) (L2) › SIMPL-23857 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant works on a copy of the dataset**

<!-- field: description -->
## Description

| | |
| --- | --- |
| As a | Participant (Data Provider or Data Consumer) |
| I want | to work on a copy of the dataset  |
| So that | my own data processes do not modify the original dataset, and the original dataset is preserved. |

**Acceptance criteria:**

**AC1. Participant works on a copy of the dataset**

**Given** a Participant configures a workflow that reads the dataset from a specific location and write the output in a different location

**When** the workflow is executed (manually or automatically based on its trigger)

**Then** all operations in the workflow are explicitly performed on a copy of the dataset

**And** the original dataset remains unchanged

**And** the end result is written in the different location as defined in the configuration

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-23820 - A Participant works on a copy of a dataset](../README.md) (L2 Requirement)

