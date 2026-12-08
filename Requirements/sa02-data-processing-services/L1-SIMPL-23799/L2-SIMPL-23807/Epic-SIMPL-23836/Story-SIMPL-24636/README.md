<!--
key: SIMPL-24636
type: Story
summary: Participant applies data quality checks operations to datasets
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-23836]
created: 2026-03-02
updated: 2026-12-01
-->

# SIMPL-24636 - Participant applies data quality checks operations to datasets

> **Trace:** [SA02 · SIMPL-16072](../../../../README.md) (L0) › [SIMPL-23799](../../../README.md) (L1) › [SIMPL-23807](../../README.md) (L2) › [SIMPL-23836](../README.md) (Epic) › SIMPL-24636 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Participant (Data Provider or Data Consumer),

**I want to** utilise data quality validation services (`data_quality_check` and `data_quality_gate`) provided by Simpl-Open to my datasets within workflows

**So that** I can ensure only high-quality, validated, and reliable data are made available for further processing, analysis, or publication.

**Acceptance criteria:**

**AC1. Successful Execution and Reporting of Quality Checks**

**Given** a workflow including a data quality check step

**And** the quality rules in that step have been correctly configured

**When** the workflow is executed on a dataset

**Then** Simpl-Open validates all the configured rules

**And** it generates a standardised quality_report JSON detailing which rules succeeded and which failed

**AC2. Error Handling for Misconfigured Quality Rules**

**Given** a workflow including a data quality check step

**And** a quality rule in that step has syntax errors or invalid parameters

**AND** the data quality check step is executed

**When** the workflow execution is triggered

**And** the data quality check step is execute

**Then** Simpl-Open throws an informative error identifying the specific misconfiguration to prevent silent failures.

**AC3. Configuration of Data Quality Gate Thresholds**

**Given** a workflow including a data quality gate step

**When** the configuration is defined

**Then** it is possible to define a "Pass Threshold" percentage (0–100%) representing the minimum success rate required for the data to proceed.

**AC4. Automated Gate Enforcement**

**Given** a data orchestration workflow including a data quality gate step

**And** the data quality gate step includes a configured "Pass Threshold" percentage

**When** the workflow is executed

**And** the data quality gate step is executed on a dataset

**Then** Simpl-Open calculates the percentage of passed rules for that dataset

**AC5. Percentage above Threshold**

**Given** a data orchestration workflow including a data quality gate step

**And** the data quality gate step includes a configured "Pass Threshold" percentage

**And** the workflow is executed

**And** the data quality gate step is executed on a dataset

**And** the percentage of passed rules has been calculated

**When** the percentage is above the configured "Pass Threshold"

**Then** the workflow continues to the next step

**AC6. Percentage below Threshold**

**Given** a data orchestration workflow including a data quality gate step

**And** the data quality gate step includes a configured "Pass Threshold" percentage

**And** the workflow is executed

**And** the data quality gate step is executed on a dataset

**And** the percentage of passed rules has been calculated

**When** the percentage is below the configured "Pass Threshold"

**Then** the workflow terminates with an error

**Technical Info**:

- **Implementation Strategy:** Develop two reusable Dagster Ops: data_quality_check and data_quality_gate.
- **Data Handling:**
  - data_quality_check: Input: pandas.DataFrame. Output: quality_report (JSON).
  - data_quality_gate: Input: pandas.DataFrame + quality_report (JSON). Output: pandas.DataFrame (passed through upon success).
- **Engine:** The Check service must use **Great Expectations** to parse the rule suite defined in the Dagster config

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-23836 - A Participant performs data quality checks](../README.md) (Epic)

