<!--
key: SIMPL-16440
type: Story
summary: "[OP DAGSTER] [STRUCTURED DATASET] [ANJANA TOOL] [K-ANONYMITY TECHNIQUE] Validating k-anonymity configuration parameters"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-14269]
created: 2025-08-04
updated: 2026-12-01
-->

# SIMPL-16440 - [OP DAGSTER] [STRUCTURED DATASET] [ANJANA TOOL] [K-ANONYMITY TECHNIQUE] Validating k-anonymity configuration parameters

> **Trace:** [SA02 · SIMPL-16072](../../../../README.md) (L0) › [SIMPL-14255](../../../README.md) (L1) › [SIMPL-14260](../../README.md) (L2) › [SIMPL-14269](../README.md) (Epic) › SIMPL-16440 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**1) Why**: The participant needs to validate ad store the configured parameters for the k-anonymity anonymisation technique to ensure the process can be executed correctly.

**2) What**:

**As a** Participant (Data Provider or Data Consumer),

**I want to** validate and store the configuration parameters required to apply the k-anonymity technique on a dataset,

**So that** I can correctly prepare the anonymisation process, avoid misconfiguration errors and make it available for future application.

**3) Acceptance Criteria**:

###### **AC1. Verification of a Valid k-anonymity Configuration****Given** the user has selected the *k-anonymity* technique for a dataset

And the user has set all required configuration parameters (e.g., `k` is an integer ≥ 2, at least one quasi-identifier is defined, and generalisation levels are appropriate for the attribute types)

And the configuration is valid

**When** the user submits the configuration

and Simpl-Open validates the configuration

**Then** Simpl-Open confirms the configuration is valid by presenting a success message to the user

**And** Simpl-Open stores the validated configuration for future application on the selected dataset

###### **AC2. Verification of an Invalid k-anonymity Configuration****Given** the user has selected the *k-anonymity* technique for a dataset

And the user has set one or more invalid configuration parameters (e.g., missing `k`, `k` \< 2, undefined quasi-identifiers, or invalid generalisation levels)

**When** the user submits the configuration

And Simpl-Open validates the configuration

**Then** Simpl-Open rejects the configuration

And Simpl-Open informs the user by presenting a clear and specific error message that explain the issue

**4) Technical Info**:

- The configuration should be written as a pydantic \[https://docs.pydantic.dev/latest/\] class called k_anonymity_configuration. It should use validators for all the constraints and implement custom ones if they are not able to validate everything.
- To validate that the ident and quasi_identifier are not overlapping could be achieved by a validator like this:

```java
from pydantic import BaseModel, root_validator
from typing import Listclass AnonymisationConfig(BaseModel):
    ident: List[str]
    quasi_identifiers: List[str]
    k: int    @root_validator
    def check_no_overlap(cls, values):
        ident = set(values.get("ident", []))
        quasi = set(values.get("quasi_identifiers", []))
        overlap = ident & quasi
        if overlap:
            raise ValueError(f"Fields cannot be both identifiers and quasi-identifiers: {overlap}")
        return values
```

- **Definition of a Valid Configuration:**\
  A valid k-anonymity configuration must meet the following criteria:
  - k is an integer greater than or equal to 2.
  - At least one quasi-identifier is defined, and quasi-identifiers do not overlap with identifiers.
  - Suppression level (supp_level) is a float between 0 and 100 (inclusive).
  - Generalisation hierarchies are provided where applicable and are consistent with the data types of the quasi-identifiers.
  - All required fields must be present and conform to the expected data types.
- **How to test the configuration:**\
  unittest (with pytest) should be written to test valid and invalid configurations.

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

