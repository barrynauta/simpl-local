<!--
key: SIMPL-24348
type: Story
summary: Participant applies data aggregation operations to datasets
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-23835]
created: 2026-02-24
updated: 2026-12-01
-->

# SIMPL-24348 - Participant applies data aggregation operations to datasets

> **Trace:** [SA02 · SIMPL-16072](../../../../README.md) (L0) › [SIMPL-23801](../../../README.md) (L1) › [SIMPL-23812](../../README.md) (L2) › [SIMPL-23835](../README.md) (Epic) › SIMPL-24348 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Participant (Data Provider or Data Consumer),

**I want to** apply aggregations service (global_aggregations) provided by Simpl-Open to my datasets within workflows

**So that** I can improve data quality and prepare datasets for further processing.

**Acceptance criteria:**

**AC1. Add global aggregations to numeric columns**

-**Given** a dataset containing numeric columns-

-**And** the configuration specifying which columns must be aggregated-

-**And** the configuration specifying aggregation operations-

-**When** the global aggregations operation is executed-

-**Then** the selected aggregation values are calculated over the entire dataset for each configured column-

-**And** new columns are added to the dataset containing the computed values-

-**And** missing columns are skipped with a warning-

-**And** the process logs which aggregations were applied and the resulting values-

**Given** a dataset containing numeric columns

**And** the configuration specifying which columns are the keys for the aggregation

**And** the configuration specifying an aggregation operation

**When** the global aggregations operation is executed

**Then** the dataset is grouped by the aggregation keys

**And** the for the numeric columns the aggregations function is applied for each group

**And** the process logs which aggregations were applied

**AC2. Validation of aggregation configuration**

**Given** a configuration containing aggregation operation

**When** the configuration is validated

**Then** only supported operation (`sum`, `mean`, `min`, `max`, `count`) are accepted

**And** invalid operations cause a validation error before execution

**AC3. Handling Null Values in Numeric Columns During Aggregation**

-**Given** a dataset contains numeric columns configured for aggregation-

**Given** a dataset contains columns configured as the aggregation keys

**When** the numeric columns include null values

**Then** the aggregation operation is executed without errors

**And** null values are skipped

**AC4. Validation of Non-Numeric Characters**

**Given** a dataset contains columns configured as the aggregation keys

**And** the column to be aggregated contain rows with non-numeric or invalid values

**When** the aggregation operation is executed

-**Then** the aggregation skips those non-numeric or invalid values-

**Then** the aggregation skips those column to be aggregated

**AC5. Output dataset integrity**

**Given** an input dataset

**When** the global aggregations operation is executed

**Then** the resulting dataset contains the key columns

-**And** only additional aggregation columns are appended-

-**And** the resulting dataset can be used in downstream workflow steps-

**And** the numeric columns with the aggregated values

**And** the other columns are removed

-**AC6. Output dataset integrity**-

-Given a dataset contains numeric columns configured for aggregation-

-When the numeric columns include null values-

-Then the aggregation functions are executed without errors-

-And null values are handled according to defined rules (e.g. ignored or reported)-

-And a warning is logged if all values in a column are null-

**4) Technical Info**:

The following libraries will be used to implement the Dagster operations:

- **Pandas** – for data manipulation and aggregation

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-23835 - A Participant performs data aggregation](../README.md) (Epic)

