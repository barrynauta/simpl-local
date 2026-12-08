<!--
key: SIMPL-24349
type: Story
summary: Participant applies data filtering operation to datasets
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-23849]
created: 2026-02-24
updated: 2026-12-01
-->

# SIMPL-24349 - Participant applies data filtering operation to datasets

> **Trace:** [SA02 · SIMPL-16072](../../../../README.md) (L0) › [SIMPL-23802](../../../README.md) (L1) › [SIMPL-23815](../../README.md) (L2) › [SIMPL-23849](../README.md) (Epic) › SIMPL-24349 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Participant (Data Provider or Data Consumer),

**I want to** apply dataset filtering service (filter_dataset) provided by Simpl-Open to my datasets within workflows

**So that** I can select only relevant records based on defined conditions and improve the quality and relevance of downstream processing.

**Acceptance criteria:**

**AC1. Apply filtering conditions on dataset**

**Given** a dataset containing multiple records

**And** the configuration specifying one or more filter conditions

**When** the filtering dataset operation is executed

**Then** only rows matching all configured conditions are retained in the output dataset

**And** rows not matching the conditions are removed

**AC2. Support filtering on different data types**

**Given** a dataset containing string and numeric columns

**And** filter conditions specifying column name, type, value, and operator

**When** the filtering dataset operation is executed

**Then** string columns are filtered using equality comparison

**And** numeric columns are filtered using supported operators (`==`, `<`, `>`)

-**And** unsupported column types or operators are skipped with a warning-

**AC3. Handling missing or invalid columns**

**Given** the configuration referencing columns that may not exist in the dataset

**When** the filtering dataset operation is executed

**Then** missing columns are skipped with a warning log

**And** the process continues for remaining conditions

**AC4. Output dataset integrity**

**Given** an input dataset

**When** the filtering operation is completed

**Then** the output dataset preserves the original schema

**And** contains only the filtered subset of rows

**4) Technical Info**:

The following libraries will be used to implement the Dagster operations:

- **Pandas** – for data manipulation and filtering

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-23849 - A Participant performs data transformation](../README.md) (Epic)

