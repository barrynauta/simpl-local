<!--
key: SIMPL-15812
type: Story
summary: "[OP DAGSTER] [STRUCTURED DATASET] [ANJANA TOOL] [T-CLOSENESS TECHNIQUE] Apply t-closeness technique to structured dataset"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-14562]
created: 2025-07-18
updated: 2026-12-01
-->

# SIMPL-15812 - [OP DAGSTER] [STRUCTURED DATASET] [ANJANA TOOL] [T-CLOSENESS TECHNIQUE] Apply t-closeness technique to structured dataset

> **Trace:** [SA02 · SIMPL-16072](../../../../README.md) (L0) › [SIMPL-14255](../../../README.md) (L1) › [SIMPL-14260](../../README.md) (L2) › [SIMPL-14562](../README.md) (Epic) › SIMPL-15812 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**1) Why**: The participant needs to apply a previously configured t-closeness anonymisation technique to a structured dataset for which the configuration was originally defined. This step executes the anonymisation based on the defined parameters (such as *t*, sensitive attribute, quasi-identifiers, generalisation rules, and suppression thresholds) to ensure the dataset meets the required privacy guarantees, by limiting the distributional distance of sensitive attribute values within each equivalence class.

**2) What**:

- **As a** Participant (Data Provider or Data Consumer)
- **I want to** apply the configured t-closeness technique  to the corresponding structured dataset
- **So that** I can minimise re-identification risk within the dataset

**3) Acceptance Criteria**:

**AC1. Operation Executability & Configuration Application:**

**Given** a structured dataset and a valid anonymisation configuration defined for that dataset (including parameters such as *t*, sensitive attribute, quasi-identifiers (QI's), suppression level, generalisation hierarchies),

**When** the orchestration engine triggers the anonymisation operation (trigger is defined by the participant),

**Then** the Simpl-Open must apply the t-closeness algorithm using all the configuration parameters as specified,

**And** the resulting output must reflect the correct application of each parameter according to its intended function.

**AC2. Quasi-Identifier Generalisation Based on Hierarchies:**

**Given** a valid anonymisation configuration that specifies quasi-identifiers (QIs) and their corresponding generalisation hierarchies,

**When** the participant applies the t-closeness technique to that same structured dataset,

**Then** Simpl-Open must generalise the values of the quasi-identifiers according to the levels defined in the specified hierarchies,

**And** the applied generalisation must follow the structure and constraints of the provided hierarchies

**AC3. Enforcement of k-Anonymity and t-Closeness Constraints:**

**Given** a valid anonymisation configuration that specifies a value for k and t, along with sensitive attribute and quasi-identifiers (equivalnce class are formed based on generalised QIs),

**When** the participant applies the t-closeness technique to its corresponding dataset,

**Then** the resulting dataset must contain equivalence classes, where each equivalence class includes at least k records that are indistinguishable based on the generalised QIs (k-anonymity) and meets the t-closeness constraint, i.e., the distance between the distribution of the sensitive attribute in the class and in the overall dataset does not exceed t

**And** the algorithm must ensure that both constraints are satisfied before finalising the anonymised output

**AC4. Suppression Control and Limit Enforcement:**

**Given** a valid anonymisation configuration that specifies a value for supp_level, which defines the maximum percentage of records that can be suppressed in order to achieve k-anonymity and t-closeness,

**When** the participant applies the t-closeness technique to a structured dataset,

**Then** Simpl-Open must apply suppression only if strictly necessary to meet the defined k and t constraints, ensure that the total number of suppressed records does not exceed the value specified by supp_level

**And**  if the required suppression exceeds the allowed threshold, abort the anonymisation process gracefully and return an informative error message explaining the cause of the failure.

**AC5. Handling of Edge Cases During Execution:**

**Given** one of the possible edge conditions is present (e.g., daset size \< k, quasi-identifiers (QIs) too distinct to form valid equivalence classes, distribution of sensitive attribute makes t-closeness unsatisfiable within the given t value, suppression needs exceed supp_level, missing or ill-defined generalization hierarchies, uasi-identifiers (QIs) contain incompatible data types)

**When** the anonymisation technique is applied to a structured dataset

**Then** the system gracefully aborted the execution

**And** provide the participant with an error message that explains the reason for the failure

**AC6. Invalid Execution Handling:**

**Given** a t-closeness anonymisation operation is triggered by a participant on a structured dataset with a valid configuration originally defined for that dataset,

**When** the execution fails due to an unexpected error,

**Then** Simpl-Open gracefully aborted the execution

**And** provide the participant with an error message indicating that the anonymisation process could not be completed

**AC7. DataFrame Input and Output Compliance:**

**Given** a structured dataset is provided to Simpl-Open as a pandas DataFrame,

**When** the participant triggers the execution of the t-closeness technique,

**Then** the system must return the output as a pandas DataFrame containing the anonymised data,

**And** the structure must be consistent with the expected post-anonymisation result (including maintaining valid data types for all columns, such as integers remaining integers; and preserving the highest possible data utility given the configured privacy constraints, i.e., avoiding unnecessary generalisation or suppression).

**AC8. Auditability & Logging:**

**Given** a structured dataset and a valid l-diversity anonymisation configuration originally defined for that dataset,

**When** the anonymisation process is executed (successfully or fails),

**Then** the system must log the following key events and parameters:

- The **timestamp** of the execution
- The **workflow run**
- The **configuration parameters** used (k, t, QIs, sensitive attribute, suppression level, etc.)
- The **success/failure status** of the anonymisation operation

**And** In case of failure: the **reason for failure** and any relevant **stack trace or error message**

**And** logs must comply with relevant **data protection regulations** (e.g., not logging raw PII values)

**4) Technical Info**:

It should be implemented as a dagster operation

- Input pandas data frame: original_data_df
- Output pandas data frame: anonymised_data_df
- Config should be a pydentic configuration (defined in the other US)
- Use Anjana as library to implement the operation, in particular this operation \[https://anjana.readthedocs.io/en/latest/anjana.anonymity.html#anjana.anonymity.t_closeness\]
- For logging, the timestamp and workflow run might be added automatically by dagster logging system (to be analyzed)

**5) Additional Notes**:

- Logs will not store large anonymised outputs for performance reasons, results will be saved in external data storage (currently as a CSV file).
- To support understanding of the anonymisation technique and its application, including algorithm logic, configuration parameters, and a worked example, please refer to the dedicated technical annex available at the following link: Technical Annex on Privacy-Preserving Algorithm: k-Anonymity, l-Diversity and t-Closeness

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14562 - Participant - applies dataframe-level anonymisation techniques to a dataset](../README.md) (Epic)

