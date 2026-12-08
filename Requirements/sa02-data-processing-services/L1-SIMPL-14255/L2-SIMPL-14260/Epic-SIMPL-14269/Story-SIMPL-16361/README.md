<!--
key: SIMPL-16361
type: Story
summary: "[OP DAGSTER] [STRUCTURED DATASET] [ANJANA TOOL] [K-ANONYMITY TECHNIQUE] Setting k-anonymity configuration parameters"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-14269]
created: 2025-08-04
updated: 2026-12-01
-->

# SIMPL-16361 - [OP DAGSTER] [STRUCTURED DATASET] [ANJANA TOOL] [K-ANONYMITY TECHNIQUE] Setting k-anonymity configuration parameters

> **Trace:** [SA02 · SIMPL-16072](../../../../README.md) (L0) › [SIMPL-14255](../../../README.md) (L1) › [SIMPL-14260](../../README.md) (L2) › [SIMPL-14269](../README.md) (Epic) › SIMPL-16361 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**1) Why**: The participant needs to configure the required parameters for the k-anonymity anonymisation technique on a selected dataset. This can be done via the UI to prepare the anonymisation process.

**2) What**:

**As a** Participant (Data Provider or Data Consumer) having selected a dataset,

**I want to** set the configuration parameters required to apply the k-anonymity technique on that dataset via the UI,

**So that** I can correctly prepare the anonymisation process and define the necessary input values for that dataset.

**3) Acceptance Criteria**:

**AC1. Setting Configuration Parameter via UI:**

**Given** that the user has selected a dataset,

And the user has selected the k-anonymity technique

**When** the user sets the configuration parameters via the UI,

**Then** Simpl-Open must allow the user to set all required parameters with correct data tipes, including:

- **ident** (*list of strings*) – list with the name of the columns of the data frame that are identifiers
- **quasi_identifiers** (*list of strings*) – list with the name of the columns of the data frame that are quasi-identifiers (Ident and Quasi_identifier should not overlap)
- **k** (*int*) – desired level of k-anonymity (must be k>=2)
- **supp_level** (*float*) – maximum level of record suppression allowed (from 0 to 100)
- **generalisation hierarchies** (*dictionary containing one dictionary for QI with the hierarchies and the levels*) – hierarchies for generalising the QI
- **additional notes:** should it be necessary, incorporate further useful parameter.

**4) Technical Info**:

- The configuration should be written as a pydantic \[https://docs.pydantic.dev/latest/\] class called k_anonymity_configuration. It should use validators for all the constraints and implement custom ones if they are not able to validate everything.

**5) Additional Notes**:

- The configuration is for an anonymisation dagster operation to be used in a complete workflow.
- The configuration can either be set via the UI or in the definition of the workflow.
- Please note that the UI referred to in this ticket is the default Dagster UI and not a custom interface developed internally.\
  The goal of this ticket is to ensure that users can configure all required parameters for the anonymisation algorithm directly through the Dagster UI.
- Authentication/role access control are not included in the Acceptance Criteria, as this functionality has not yet been integrated with Tier1.
- An automatic skeleton/template config can be generated to guide the user in filling the fields.
- To support understanding of the anonymisation technique and its application, including algorithm logic, configuration parameters, and a worked example, please refer to the dedicated technical annex available at the following link: Technical Annex on Privacy-Preserving Algorithm: k-Anonymity, l-Diversity and t-Closeness

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14269 - Participant - configures dataframe-level anonymisation techniques for a dataset](../README.md) (Epic)

