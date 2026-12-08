<!--
key: SIMPL-18052
type: Story
summary: "[OP DAGSTER] [STRUCTURED DATASET] Participant applies pseudonymization techniques to structured dataset"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-14543]
created: 2025-09-09
updated: 2026-12-01
-->

# SIMPL-18052 - [OP DAGSTER] [STRUCTURED DATASET] Participant applies pseudonymization techniques to structured dataset

> **Trace:** [SA02 · SIMPL-16072](../../../../README.md) (L0) › [SIMPL-14170](../../../README.md) (L1) › [SIMPL-14257](../../README.md) (L2) › [SIMPL-14543](../README.md) (Epic) › SIMPL-18052 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**1) Why**: The participant needs to be able to apply the previously configured pseudonymisation technique (encrypt) to each selected field in the structured dataset as defined in the configuration. This ensures that the data in those fields is no longer directly identifiable, while remaining re-identifiable under controlled conditions when necessary.

**2) What**:

- **As a** Participant (Data Provider or Data Consumer)
- **I want** to apply previously configured field-level pseudonymisation technique (encrypt) to the selected fields of my structured dataset
- **So that** the data is no longer directly identifiable but can still be re-identified under controlled conditions when necessary

**3) Acceptance Criteria**:

**AC1. Supported Technique is Applied Correctly**

**Scenario:** The system applies a supported pseudonimisation thecnique to a dataset

- **Given** a structured dataset
- **And** a supported pseudonymisation technique (*encrypt*) is configured with valid parameters for a specific field
- **When** the participant triggers the execution of the process
- **Then** the system must transform the field according to the logic of the selected technique

**AC2. Invalid Execution Handling**

**Scenario:** The system aborts gracefully on expected and unexpected errors

- **Given** a structured dataset with a valid pseudonymisation configuration (*encrypt*)
- **When** the participant triggers the execution of the process
- **And** the execution fails due to an expected or unexpected error
- **Then** the system must gracefully abort the execution
- **And** provide the participant with an error message indicating that the process could not be completed

**AC3. DataFrame Input and Output Compliance**

**Scenario:** Ensure that the pseudonymisation, executed through the system, accepts as input a structured dataset in pandas DataFrame format and returns as output a DataFrame that is consistent, with a coherent schema and data types

- **Given** a structured dataset is provided to the system as a pandas DataFrame
- **And** the user selects some fields that need to be psudoanonymised
- **When** the participant triggers the execution of the process
- **Then** the system must return the output as a pandas DataFrame containing the pseudonymised data
- **And** the data type of each column, on which an pseudonymisation technique is applied, is valid and consistent with the applied technique
- **And** the columns to which no pseudonymisation is applied remain unchanged

**AC4. Execution Audit & Logging - Positive Scenario**

**Scenario:** The system must record and trace each pseudonymisation execution for compliance purposes when the execution completes successfully.

- **Given** a structured dataset
- **And** a valid pseudonymisation configuration (*encrypt*) defined for that dataset
- **When** the participant triggers the execution of the process
- **And** the execution completes successfully
- **Then** the system must log the following key information:
  - the timestamp of the execution
  - the workflow run identifier
  - the configuration parameters used (e.g., selected technique per field)
  - the success status of the operation
- **And** all logs must comply with relevant data protection regulations (e.g., no raw PII values are stored)

**AC5. Execution Audit & Logging - Negative Scenario**

**Scenario:** The system must record and trace each pseudonymisation execution for compliance purposes when the execution fails.

- **Given** a structured dataset
- **And** a valid pseudonymisation configuration (*encrypt*) defined for that dataset
- **When** the participant triggers the execution of the process
- **And** the execution fails
- **Then** the system must log the following key information:
  - the timestamp of the execution
  - the workflow run identifier
  - the configuration parameters used (e.g., selected technique per field)
  - the failure status of the operation
- **And** the system must log the reason for failure and any relevant stack trace or error message
- **And** all logs must comply with relevant data protection regulations (e.g., no raw PII values are stored)

**4) Technical Info**:

- **Encryption Management**\
  The system will use a symmetric encryption algorithm, where the same key is used for both encryption and decryption. The key will be generated and stored in a Secret Management Tool during this application phase, and later retrieved during the restoration phase (SIMPL-18348 ) to enable data decryption.

**5) Additional Notes**:

- Supported pseudonymisation techniques: **encrypt**
- Note that depending on the pseudonymisation technique, data types may or may not change (e.g., encrypting an integer column will result in a non-integer output).

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14543 - Participant - applies pseudonymisation techniques to a dataset](../README.md) (Epic)

