<!--
key: SIMPL-25743
type: Story
summary: Workflow Data Profiling Execution
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-2074]
created: 2026-04-02
updated: 2026-12-01
-->

# SIMPL-25743 - Workflow Data Profiling Execution

> **Trace:** [SA02 · SIMPL-16072](../../../../README.md) (L0) › [SIMPL-24141](../../../README.md) (L1) › [SIMPL-1622](../../README.md) (L2) › [SIMPL-2074](../README.md) (Epic) › SIMPL-25743 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Participant (Data Provider or Data Consumer),

**I want to** run data profiling services within workflows,

**so that** I can evaluate structure, completeness, and quality indicators at the time I need the data.

##### Technical Details:

- Profiling is implemented by Dagster op data_profiling_op using ydata-profiling.
- Op inputs are context (OpExecutionContext), config (ProfilingOpConfig), and pandas DataFrame.
- Config supports dataset_id (required), y_data_config (dict), output_formats.html, output_formats.json, style, and artifact_name_prefix.
- The op always returns two string outputs: html_doc and json_doc.
- Format flags only control generation; disabled formats return empty strings.
- Output metadata is emitted per output and includes dataset_id, run_id, generated_timestamp, generated (bool), and format.
- Deterministic error codes are used for validation and generation failures (ERR_VAL_001..005, ERR_RPT_001..002, ERR_GEN_001).

#### Acceptance Criteria

##### **AC1****Given** A workflow that includes data_profiling_op

**When** that workflow is triggered

**Then** the workflow is executed

**And** the profiling ops execution is started

##### AC2

**Given** A workflow that includes data_profiling_op

**When** that workflow execution completes

**Then** the profiling op returns both html_doc and json_doc outputs

**And** each enabled output is non-empty

**And** each disabled output is an empty string

##### AC3

**Given** A workflow that includes data_profiling_op

**When** that workflow is triggered

**And** the profiling ops config is incompatible with ydata-profiling or output generation fails

**Then** the workflow run fails

**And** the failure includes a non-sensitive error code and actionable description

##### AC4

**Given** A workflow that includes data_profiling_op

**When** that workflow is triggered

**And** invalid runtime/data conditions (for example, non-DataFrame input, empty DataFrame, missing dataset_id, unknown style)

**Then** the workflow run fails

**And** the failure includes a non-sensitive error code and actionable description

###### Example failure response:

{ "error_code": "ERR_VAL_002", "description": "missing dataset_id. Please provide a dataset_id to proceed with profiling." }

#### Context:

Techical Description: \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2074 - Participant profiles a dataset using data profiling service](../README.md) (Epic)

