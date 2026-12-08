<!--
key: SIMPL-16580
type: Story
summary: "[OP DAGSTER] [STRUCTURED DATASET] [ANJANA TOOL] [T-CLOSENESS TECHNIQUE] Validating t-closeness configuration parameters"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-14269]
created: 2025-08-04
updated: 2026-12-01
-->

# SIMPL-16580 - [OP DAGSTER] [STRUCTURED DATASET] [ANJANA TOOL] [T-CLOSENESS TECHNIQUE] Validating t-closeness configuration parameters

> **Trace:** [SA02 · SIMPL-16072](../../../../README.md) (L0) › [SIMPL-14255](../../../README.md) (L1) › [SIMPL-14260](../../README.md) (L2) › [SIMPL-14269](../README.md) (Epic) › SIMPL-16580 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**1) Why**: The participant needs to validate ad store the configured parameters for the k-anonymity anonymisation technique to ensure the process can be executed correctly.

**2) What**:

**As a** Participant (Data Provider or Data Consumer),

**I want to** validate and store the configuration parameters required to apply the t-closeness technique on a dataset,

**So that** I can correctly prepare the anonymisation process, avoid misconfiguration errors and make it available for future application.

**3) Acceptance Criteria**:

###### **AC1. Validation of a Valid t-closeness Configuration****Given** the user has selected the *t-closeness* technique for a dataset

And the user has provided all required parameters (e.g., t > 0 as a float, at least one sensitive attribute, at least one quasi-identifier, and valid generalization levels))

And the configuration satisfies t-closeness parameter constraints for the dataset schema

**When** the user submits the configuration

and Simpl-Open validates the submitted configuration

**Then** Simpl-Open confirms the configuration is valid by displaying a success message

**And** Simpl-Open stores the validated configuration for future application on the selected dataset

###### **AC2. Rejection of an Invalid t-closeness Configuration****Given** the user has selected the *t-closeness* technique

And the user provides parameters that are missing or invalid (e.g., t ≤ 0, no sensitive attribute, no quasi-identifiers, or incompatible generalization levels)

**When** the user submits the configuration

And Simpl-Open validates it

**Then** Simpl-Open rejects the configuration and displays actionable error messages indicating each failing field.

**And** Simpl-Open does not store the configuration

**4) Technical Info**:

- The configuration should be written as a pydantic \[https://docs.pydantic.dev/latest/\] class called t_closeness_configuration. It should use validators for all the constraints and implement custom ones if they are not able to validate everything.
- unittest (with pytest) should be written to test valid and invalid configurations.

**5) Additional Notes**:

- The configuration is for an anonymisation dagster operation to be used in a complete workflow.
- The configuration can either be set via the UI or in the definition of the workflow.
- Authentication/role access control are not included in the Acceptance Criteria, as this functionality has not yet been integrated with Tier1.
- To support understanding of the anonymisation technique and its application, including algorithm logic, configuration parameters, and a worked example, please refer to the dedicated technical annex available at the following link: Technical Annex on Privacy-Preserving Algorithm: k-Anonymity, l-Diversity and t-Closeness

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14269 - Participant - configures dataframe-level anonymisation techniques for a dataset](../README.md) (Epic)

