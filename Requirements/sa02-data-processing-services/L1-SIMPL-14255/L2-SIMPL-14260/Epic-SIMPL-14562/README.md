<!--
key: SIMPL-14562
type: Epic
summary: Participant - applies dataframe-level anonymisation techniques to a dataset
status: Ready for Acceptance
priority: Low
epic_name: Participant - applies dataframe-level anonymisation techniques to a dataset
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
parents: [SIMPL-14260]
children: [SIMPL-14564, SIMPL-15779, SIMPL-15812]
created: 2025-06-23
updated: 2026-12-01
-->

# SIMPL-14562 - Participant - applies dataframe-level anonymisation techniques to a dataset

> **Trace:** [SA02 · SIMPL-16072](../../../README.md) (L0) › [SIMPL-14255](../../README.md) (L1) › [SIMPL-14260](../README.md) (L2) › SIMPL-14562 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **Participant - applies dataframe-level anonymisation techniques to a dataset**

<!-- field: description -->
## Description

| | |
| --- | --- |
| As a | Participant (Data Provider or Data Consumer) |
| I want | to apply the configured dataframe-level anonymisation techniques to the data within my dataset |
| So that | I can minimise re-identification risk within my dataset |

**Acceptance criteria:**

**AC1. Anonymisation Configuration Recognition**

**Given** a valid configuration is available for an anonymisation technique,

**When** the anonymisation technique is applied,

**Then** the system need to achieve groups (i.e., equivalence classes) of rows that are identical in their quasi-identifier with the minimum size of k (set in the configuration)

**And** the system must apply the defined generalization levels to the quasi-identifier to achieve the equivalence classes

**And** if it is not possible to generalize a row to achieve this, the row needs to be suppressed

**And** the total suppression should not exceed the configured threshold

**And** if this is not possible without exceeding the suppression threshold the operation need to fail with an error message

**And** the resulting output matches the configuration values provided.

**AC2. Supported Techniques are Applied Correctly**

**Given** a supported anonymisation technique (e.g., k-anonymity, l-diversity, t-closeness) is configured with valid parameters,

**When** the anonymisation technique is applied to a dataset,

**Then** the system must execute the technique according to its logic

**And** the resulting dataset must adhere to the privacy guarantees of the selected technique (for example, k-anonymity with k=5)

**And** any constraints of the technique (such as minimal group size or noise bounds) must be enforced

**And** all configuration parameters (such as max suppression) must be respected in the output

**AC3. Integrity of Dataset Structure**

**Given** a dataset with a defined structure (e.g., column names, data types, and schema format),

**When** the anonymisation process is applied,

**Then** the resulting dataset must preserve the original column names and order (unless the technique explicitly modifies them),

**And** the resulting dataset must maintain valid data types for all columns (e.g., integers stay integers),

**And** the resulting dataset must remain in a consistent format (e.g., CSV, JSON) compatible with downstream systems.

**And** the resulting dataset should keep the highest possible data utility for the privacy level (meaning not overused generalization or suppression)

**AC4. Anonymisation Outcome Quality Validation**

**Given** an anonymisation technique is configured with quality-related parameters (e.g., k-anonymity level, suppression thresholds),

**When** the anonymisation technique is applied to the dataset,

**Then** the resulting dataset must satisfy the defined quality criteria as specified in the configuration.

**AC5. Logging of used Technique**

**Given** an anonymisation technique is configured with quality-related parameters (e.g., k-anonymity level, suppression thresholds),

**When** the anonymisation technique is applied to the dataset,

**Then** the orchestration platform should log the used technique, with the parameter, input data and timestamp

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14260 - Participant - configures and applies anonymisation techniques to a dataset](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-14564 - \[OP DAGSTER\] \[STRUCTURED DATASET\] \[ANJANA TOOL\] \[L-DIVERSITY TECHNIQUE\] Apply l-diversity technique to structured dataset](Story-SIMPL-14564/README.md) (Story)
- 🔗 [SIMPL-15779 - \[OP DAGSTER\] \[STRUCTURED DATASET\] \[ANJANA TOOL\] \[K-ANONYMITY TECHNIQUE\] Apply k-anonymity technique to structured dataset](Story-SIMPL-15779/README.md) (Story)
- 🔗 [SIMPL-15812 - \[OP DAGSTER\] \[STRUCTURED DATASET\] \[ANJANA TOOL\] \[T-CLOSENESS TECHNIQUE\] Apply t-closeness technique to structured dataset](Story-SIMPL-15812/README.md) (Story)

