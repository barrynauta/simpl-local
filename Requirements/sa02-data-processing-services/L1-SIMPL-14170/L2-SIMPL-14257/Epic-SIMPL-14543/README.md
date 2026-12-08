<!--
key: SIMPL-14543
type: Epic
summary: Participant - applies pseudonymisation techniques to a dataset
status: Ready for Acceptance
priority: Low
epic_name: Participant - applies pseudonymisation techniques to a dataset
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
parents: [SIMPL-14257]
children: [SIMPL-18052, SIMPL-18059]
created: 2025-06-23
updated: 2026-12-01
-->

# SIMPL-14543 - Participant - applies pseudonymisation techniques to a dataset

> **Trace:** [SA02 · SIMPL-16072](../../../README.md) (L0) › [SIMPL-14170](../../README.md) (L1) › [SIMPL-14257](../README.md) (L2) › SIMPL-14543 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **Participant - applies pseudonymisation techniques to a dataset**

<!-- field: description -->
## Description

| | |
| --- | --- |
| As a | Participant (Data Provider or Data Consumer) |
| I want | to apply the configured pseudonymisation techniques to the data within my dataset |
| So that | it is ensured that data within my dataset is processed in a way that reduces the risks of unauthorised re-identification (while maintaining the possibility of re-identify it for legitimate purposes) |

**Acceptance criteria:**

**AC1. Supported Techniques are Applied Correctly**

**Given** a supported pseudonymisation technique (e.g., encrypt) is configured with valid parameters,

**When** the pseudonymisation technique is applied to a dataset,

**Then** the system must apply the defined technique to the specified fields,

**And** each field must be transformed according to the logic of the selected technique.

**AC2. Integrity of Dataset after Pseudonymisation**

**Given** a dataset with a defined structure is selected,

**When** the pseudonymisation process is applied,

**Then** the resulting dataset must preserve the original structure and organisation of the content (e.g., column names and order, or textual coherence and format),

**And** the resulting dataset must maintain valid and appropriate data types or formatting for the content (e.g., integers remain integers, text remains readable and coherent),

**And** the resulting dataset must remain in a consistent and valid format compatible with downstream systems,

**And** the resulting dataset must avoid introducing inconsistencies, malformed content, or formatting errors.

**AC3. Logging of used Techniques**

**Given** an pseudonymisation technique is configured per field within a dataset,

**When** the pseudonymisation technique is applied to the dataset,

**Then** the orchestration platform must log the used techniques, with the parameters and timestamp

**And** the orchestration platform does not log the data set field.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14257 - Participant - configures and applies pseudonymisation techniques to a dataset](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-18052 - \[OP DAGSTER\] \[STRUCTURED DATASET\] Participant applies pseudonymization techniques to structured dataset](Story-SIMPL-18052/README.md) (Story)
- 🔗 [SIMPL-18059 - \[OP DAGSTER\] \[UNSTRUCTURED DATASET\] Participant applies pseudonymisation techniques to unstructured dataset](Story-SIMPL-18059/README.md) (Story)

