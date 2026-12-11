<!--
key: SIMPL-14269
type: Epic
summary: Participant - configures dataframe-level anonymisation techniques for a dataset
status: Ready for Acceptance
priority: Low
epic_name: Participant - configures dataframe-level anonymisation techniques for a dataset
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
parents: [SIMPL-14260]
children: [SIMPL-16357, SIMPL-16358, SIMPL-16361, SIMPL-16440, SIMPL-16574, SIMPL-16580]
created: 2025-06-16
updated: 2026-12-01
-->

# SIMPL-14269 - Participant - configures dataframe-level anonymisation techniques for a dataset

> **Trace:** [SA02 · SIMPL-16072](../../../README.md) (L0) › [SIMPL-14255](../../README.md) (L1) › [SIMPL-14260](../README.md) (L2) › SIMPL-14269 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **Participant - configures dataframe-level anonymisation techniques for a dataset**

<!-- field: description -->
## Description

| | |
| --- | --- |
| As a | Participant (Data Provider or Data Consumer) |
| I want | to configure dataframe-level anonymisation techniques to be applied to the data within my dataset |
| So that | I can minimise re-identification risk within my dataset |

**Acceptance criteria:**

**AC1. Submission of a Valid Configuration**

**Given** a specific dataframe-level anonymisation technique is selected

And configuration parameters are defined for the selected technique

And a specific dataset is selected

And the configuration is valid

**When** the user submits the configuration

And the system validates the configuration

**Then** the system presents a success message to the user

and the system stores the configuration for future application on the selected dataset

**AC2. Submission of an Invalid Configuration**

**Given** a specific dataframe-level anonymisation technique is selected

And configuration parameters are defined for the selected technique

And a specific dataset is selected

And the configuration is invalid

**When** the user submits the configuration

And the system validates the configuration

**Then** the system presents an error message that clearly explains the issue to the user

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14260 - Participant - configures and applies anonymisation techniques to a dataset](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-16357 - \[OP DAGSTER\] \[STRUCTURED DATASET\] \[ANJANA TOOL\] \[L-DIVERSITY TECHNIQUE\] Setting l-diversity configuration parameters](Story-SIMPL-16357/README.md) (Story)
- 🔗 [SIMPL-16358 - \[OP DAGSTER\] \[STRUCTURED DATASET\] \[ANJANA TOOL\] \[L-DIVERSITY TECHNIQUE\] Validating l-diversity configuration parameters](Story-SIMPL-16358/README.md) (Story)
- 🔗 [SIMPL-16361 - \[OP DAGSTER\] \[STRUCTURED DATASET\] \[ANJANA TOOL\] \[K-ANONYMITY TECHNIQUE\] Setting k-anonymity configuration parameters](Story-SIMPL-16361/README.md) (Story)
- 🔗 [SIMPL-16440 - \[OP DAGSTER\] \[STRUCTURED DATASET\] \[ANJANA TOOL\] \[K-ANONYMITY TECHNIQUE\] Validating k-anonymity configuration parameters](Story-SIMPL-16440/README.md) (Story)
- 🔗 [SIMPL-16574 - \[OP DAGSTER\] \[STRUCTURED DATASET\] \[ANJANA TOOL\] \[T-CLOSENESS TECHNIQUE\] Setting t-closeness configuration parameters](Story-SIMPL-16574/README.md) (Story)
- 🔗 [SIMPL-16580 - \[OP DAGSTER\] \[STRUCTURED DATASET\] \[ANJANA TOOL\] \[T-CLOSENESS TECHNIQUE\] Validating t-closeness configuration parameters](Story-SIMPL-16580/README.md) (Story)

