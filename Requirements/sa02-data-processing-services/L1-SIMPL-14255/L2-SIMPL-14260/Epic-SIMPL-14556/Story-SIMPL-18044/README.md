<!--
key: SIMPL-18044
type: Story
summary: "[OP DAGSTER] [STRUCTURED DATASET] Participant applies field-level anonymisation techniques to structured dataset"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-14556]
created: 2025-09-09
updated: 2026-12-01
-->

# SIMPL-18044 - [OP DAGSTER] [STRUCTURED DATASET] Participant applies field-level anonymisation techniques to structured dataset

> **Trace:** [SA02 · SIMPL-16072](../../../../README.md) (L0) › [SIMPL-14255](../../../README.md) (L1) › [SIMPL-14260](../../README.md) (L2) › [SIMPL-14556](../README.md) (Epic) › SIMPL-18044 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**1) Why**:The participant needs to be able to apply the previously configured field-level anonymisation techniques (*redact, hash, replace*), to each selected field in the structured dataset as defined in the configuration. Applying one of the techniques  makes the transformation irreversible, preventing any possibility of restoring the original data.

**2)What**:

- **As a** Participant (Data Provider or Data Consumer)
- **I want** to apply previously configured field-level anonymisation techniques (*redact, hash, replace*) to the selected fields of my structured dataset
- **So that** the data is no longer directly identifiable and cannot be restored to its original form

**3) Acceptance Criteria**:

**AC1. Supported Techniques are Applied Correctly**

**Scenario:** The system applies supported anonymisation thecniques to a dataset

- **Given** a structured dataset
- **And** a supported anonymisation technique (*redact, hash, replace*) is configured with valid parameters for a specific field
- **When** the participant triggers the execution of the process
- **Then** the system must transform the field according to the logic of the selected technique

**AC2. Mixed Techniques Supported per Field - Positive Scenario**

**Scenario:** All anonymisation techniques are applied successfully.

- **Given** a structured dataset
- **And** different configured anonymisation techniques are assigned to different fields in the structured dataset
- **When** the participant triggers the process
- **And** each technique is applied correctly and independently to its respective field
- **Then** the overall process must succeed

**AC3. Mixed Techniques Supported per Field - Negative Scenario**

**Scenario:** At least one anonymisation technique fails.

- **Given** a structured dataset
- **And** different configured anonymisation techniques are assigned to different fields in the structured dataset
- **When** the participant triggers the process
- **And** at least one technique fails
- **Then** the overall process must fail

**AC4. Invalid Execution Handling**

**Scenario:** The system aborts gracefully on expected and unexpected errors

- **Given** a structured dataset with a valid anonymisation configuration (*redact, hash, replace*)
- **When** the participant triggers the execution of the process
- **And** the execution fails due to an expected or unexpected error
- **Then** Simpl-Open must gracefully abort the execution
- **And** provide the participant with an error message indicating that the process could not be completed

**AC5. DataFrame Input and Output Compliance**

**Scenario:** Ensure that the anonymisation, executed through the system, accepts as input a structured dataset in pandas DataFrame format and returns as output a DataFrame that is consistent, with a coherent schema and data types

- **Given** a structured dataset is provided to the system as a pandas DataFrame
- **And** the user selects some fields that need to be anonymised
- **When** the participant triggers the execution of the process
- **Then** the system must return the output as a pandas DataFrame containing the anonymised data
- **And** the data type of each column, on which an anonymisation technique is applied, is valid and consistent with the applied technique
- **And** the columns to which no anonymisation is applied remain unchanged

**AC6. Execution Audit & Logging - Positive Scenario**

**Scenario:** The system must record and trace each anonymisation execution for compliance purposes when the execution completes successfully.

- **Given** a structured dataset
- **And** a valid anonymisation configuration (*redact, hash, replace*) defined for that dataset
- **When** the participant triggers the execution of the process
- **And** the execution completes successfully
- **Then** the system must log the following key information:
  - the timestamp of the execution
  - the workflow run identifier
  - the configuration parameters used (e.g., selected technique per field)
  - the success status of the operation
- **And** all logs must comply with relevant data protection regulations (e.g., no raw PII values are stored)

**AC7. Execution Audit & Logging - Negative Scenario**

**Scenario:** The system must record and trace each anonymisation execution for compliance purposes when the execution fails.

- **Given** a structured dataset
- **And** a valid anonymisation configuration (*redact, hash, replace*) defined for that dataset
- **When** the participant triggers the execution of the process
- **And** the execution fails
- **Then** the system must log the following key information:
  - the timestamp of the execution
  - the workflow run identifier
  - the configuration parameters used (e.g., selected technique per field)
  - the failure status of the operation
- **And** the system must log the reason for failure and any relevant stack trace or error message
- **And** all logs must comply with relevant data protection regulations (e.g., no raw PII values are stored)

**4) Technical Info**:

- For more technical details on the techniques offered by Simpl-Open and the required parameters, please refer to the page:
  - \[REDACTED\]

**5) Additional Notes**:

- Supported anonymisation techniques: **redact, hash, replace**
- Note that depending on the anonymisation technique, data types may or may not change. For example, hashing an integer column will produce string outputs, while redact or replace operations can preserve the original data type if the replacement values are chosen consistently.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14556 - Participant - applies field-level anonymisation techniques to a dataset](../README.md) (Epic)

