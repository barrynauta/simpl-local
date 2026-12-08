<!--
key: SIMPL-25744
type: Story
summary: Profiling Workflow E2E Validation
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-2074]
created: 2026-04-02
updated: 2026-12-01
-->

# SIMPL-25744 - Profiling Workflow E2E Validation

> **Trace:** [SA02 · SIMPL-16072](../../../../README.md) (L0) › [SIMPL-24141](../../../README.md) (L1) › [SIMPL-1622](../../README.md) (L2) › [SIMPL-2074](../README.md) (Epic) › SIMPL-25744 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Workflow Developer,

**I want to** run a workflow that reads a dataset, invokes profiling, and writes returned outputs,

**so that** I can validate end-to-end profiling behaviour.

##### Technical Details:

- data_profiling_job reads data via read_csv_to_df.
- The job invokes data_profiling_op and receives html_doc/json_doc.
- Outputs are written by write_string_to_txt aliases (write_html_profile and write_json_profile).
- Local output destination paths are controlled by write_string_to_txt runtime config.
- The profiling op contract remains stable: two string outputs are always returned.

#### Acceptance Criteria

##### **AC1****Given** a valid input dataset is configured for read_csv_to_df

**When** I run data_profiling_job

**Then** the dataset is read

**And** profiling execution completes without runtime errors

##### AC2

**Given** the workflow run is successful

**When** profiling output is produced

**Then** the op returns html_doc and json_doc

**And** enabled formats are non-empty

**And** disabled formats are empty strings

##### AC3

-**Given** output paths are configured for write_html_profile and write_json_profile-

**When** workflow artifacts are written

**Then** html and json report contents are persisted to local text files

##### AC4

**Given** dataset input is missing, unreadable, or invalid

**When** the workflow executes

**Then** execution fails with clear non-sensitive error feedback

**And** no success status is reported for report generation

#### Context:

Techical Description: \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2074 - Participant profiles a dataset using data profiling service](../README.md) (Epic)

