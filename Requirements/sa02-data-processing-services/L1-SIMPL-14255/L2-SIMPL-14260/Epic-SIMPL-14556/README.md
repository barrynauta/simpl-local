<!--
key: SIMPL-14556
type: Epic
summary: Participant - applies field-level anonymisation techniques to a dataset
status: Ready for Acceptance
priority: Low
epic_name: Participant - applies field-level anonymisation techniques to a dataset
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
parents: [SIMPL-14260]
children: [SIMPL-18044, SIMPL-18058]
created: 2025-06-23
updated: 2026-12-01
-->

# SIMPL-14556 - Participant - applies field-level anonymisation techniques to a dataset

> **Trace:** [SA02 · SIMPL-16072](../../../README.md) (L0) › [SIMPL-14255](../../README.md) (L1) › [SIMPL-14260](../README.md) (L2) › SIMPL-14556 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **Participant - applies field-level anonymisation techniques to a dataset**

<!-- field: description -->
## Description

| | |
| --- | --- |
| As a | Participant (Data Provider or Data Consumer) |
| I want | to apply the configured field-level anonymisation techniques to the data within my dataset |
| So that | the data within my dataset is no longer directly identifiable and can be processed securely |

**Acceptance criteria:**

**AC1. Supported Techniques are Applied Correctly**

**Given** a supported anonymisation technique (e.g., redact, hash, replace) is configured with valid parameters,

**When** the anonymisation technique is applied,

**Then** the system must apply the defined technique to the specified fields,

**And** each field must be transformed according to the logic of the selected technique

**AC2. Mixed Technique Supported per Field**

**Given** different techniques are assigned to different fields,

**When** the anonymisation process is applied,

**Then** the system must apply each technique correctly and independently to its respective field,

**And** the overall anonymisation process must complete successfully if all techniques are applied without errors,

**And** the overall anonymisation must fail if the application of at least one technique fails.

**AC3. Integrity of Dataset after Anonymisation**

**Given** a dataset with a defined structure is selected,

**When** the anonymisation process is applied,

**Then** the resulting dataset must preserve the original structure and organisation of the content (e.g., column names and order, or textual coherence and format),

**And** the resulting dataset must maintain valid and appropriate data types or formatting for the content (e.g., integers remain integers, text remains readable and coherent),

**And** the resulting dataset must remain in a consistent and valid format compatible with downstream systems,

**And** the resulting dataset must avoid introducing inconsistencies, malformed content, or formatting errors.

**AC4. Logging of used Techniques**

**Given** an anonymisation technique is configured per field within a dataset,

**When** the anonymisation technique is applied to the dataset,

**Then** the orchestration platform must log the used techniques, with the parameters and timestamp

**And** the system must not log the original dataset

**And** the orchestration platform does not log the data set field

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14260 - Participant - configures and applies anonymisation techniques to a dataset](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-18044 - \[OP DAGSTER\] \[STRUCTURED DATASET\] Participant applies field-level anonymisation techniques to structured dataset](Story-SIMPL-18044/README.md) (Story)
- 🔗 [SIMPL-18058 - \[OP DAGSTER\] \[UNSTRUCTURED DATASET\] Participant applies field-level anonymisation techniques to unstructured dataset](Story-SIMPL-18058/README.md) (Story)

