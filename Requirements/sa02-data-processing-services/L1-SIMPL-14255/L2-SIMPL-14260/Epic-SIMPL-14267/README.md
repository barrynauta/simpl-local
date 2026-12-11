<!--
key: SIMPL-14267
type: Epic
summary: Participant - configures field-level anonymisation techniques for a dataset
status: Ready for Acceptance
priority: Low
epic_name: Participant - configures field-level anonymisation techniques for a dataset
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
parents: [SIMPL-14260]
children: [SIMPL-18285, SIMPL-18286]
created: 2025-06-16
updated: 2026-12-01
-->

# SIMPL-14267 - Participant - configures field-level anonymisation techniques for a dataset

> **Trace:** [SA02 · SIMPL-16072](../../../README.md) (L0) › [SIMPL-14255](../../README.md) (L1) › [SIMPL-14260](../README.md) (L2) › SIMPL-14267 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **Participant - configures field-level anonymisation techniques for a dataset**

<!-- field: description -->
## Description

| | |
| --- | --- |
| As a | Participant (Data Provider or Data Consumer) |
| I want | to configure field-level anonymisation techniques to be applied to the data within my dataset |
| So that | the data within my dataset is no longer directly identifiable and can be processed securely |

**Acceptance criteria:**

**AC1. Submission of Valid Configuration**

**Given** a specific dataset is selected

And one or more fields have been identified for field-level anonymisation

And a field-level anonymisation technique is selected for each identified field or group of fields

And valid parameters are defined for each selected technique

**When** the user submits the configuration

And the system validates the configuration

**Then** the system presents a success message to the user

And the system stores the configuration for future application to the selected dataset

**AC2. Submission of an Invalid Configuration**

**Given** a specific dataset is selected

And one or more fields have been identified for field-level anonymisation

And a field-level anonymisation technique is selected for each identified field or group of fields

And invalid parameters are defined for at least one selected technique

**When** the user submits the configuration

And the system validates the configuration

**Then** the system presents an error message that clearly explains the issue to the user

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14260 - Participant - configures and applies anonymisation techniques to a dataset](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-18285 - \[STRUCTURED DATASET\] Participant configures field-level anonymisation for structured dataset](Story-SIMPL-18285/README.md) (Story)
- 🔗 [SIMPL-18286 - \[UNSTRUCTURED DATASET\] Participant configures field-level anonymisation for unstructured dataset](Story-SIMPL-18286/README.md) (Story)

