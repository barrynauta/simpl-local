<!--
key: SIMPL-18059
type: Story
summary: "[OP DAGSTER] [UNSTRUCTURED DATASET] Participant applies pseudonymisation techniques to unstructured dataset"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-14543]
created: 2025-09-09
updated: 2026-12-01
-->

# SIMPL-18059 - [OP DAGSTER] [UNSTRUCTURED DATASET] Participant applies pseudonymisation techniques to unstructured dataset

> **Trace:** [SA02 · SIMPL-16072](../../../../README.md) (L0) › [SIMPL-14170](../../../README.md) (L1) › [SIMPL-14257](../../README.md) (L2) › [SIMPL-14543](../README.md) (Epic) › SIMPL-18059 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

1) **Why**: The participant needs to be able to apply the previously configured pseudonymisation technique (encrypt) to all types of PII detected in the unstructured dataset, according to the configuration.

The system will keep unchanged all PII types that are automatically detected and explicitly marked by the participant to be retained through the configuration.

This ensures that sensitive data is no longer directly identifiable, while pseudonymised data remains re-identifiable under controlled conditions when necessary.

**2) What**:

- **As a** Participant (Data Provider or Data Consumer)
- **I want**  to apply the previously configured pseudonymisation technique (*encrypt*) to all types of PII detected in the unstructured dataset, according to the configuration, while retaining unchanged the PII types I have explicitly chosen to retain via the configuration
- **So that** sensitive data is no longer directly identifiable, retained PII remains available as needed, and pseudonymised data can still be re-identified under controlled conditions.

**3) Acceptance Criteria**:

**AC1. Pseudonymisation and Retention Are Applied Correctly**

**Scenario:** The system processes a dataset by applying the configured pseudonymisation technique and retaining unchanged the PII types explicitly marked for retention.

**Given** an unstructured dataset

**And** a supported pseudonymisation technique (encrypt) is configured with valid parameters for detected PII types

**And** one or more PII types are explicitly marked in the configuration to remain unchanged

**When** the participant triggers the execution of the process

**Then** the system must transform the detected PII fields according to the logic of the selected pseudonymisation technique for the corresponding PII types

**And** keep unchanged all PII types explicitly marked as retained

**And** replace all remaining automatically detected PII types with placeholders indicating the corresponding entity type.

**AC2. Invalid Execution Handling**

**Scenario:** The system aborts gracefully on expected and unexpected errors

- **Given** an unstructured dataset with a valid pseudonymisation configuration
- **When** the participant triggers the execution of the process
- **And** the execution fails due to an expected or unexpected error
- **Then** the system must gracefully abort the execution
- **And** provide the participant with an error message indicating that the process could not be completed

**AC3. Execution Audit & Logging - Positive Scenario**

**Scenario:** The system must record and trace each pseudonymisation execution for compliance purposes when the execution completes successfully.

- **Given** an unstructured dataset
- **And** a valid pseudonymisation configuration defined for that dataset
- **When** the participant triggers the execution of the process
- **And** the execution completes successfully
- **Then** the system must log the following key information:
  - the timestamp of the execution
  - the workflow run identifier
  - the configuration parameters used (e.g., selected technique per PII type)
  - the success status of the operation
- **And** all logs must comply with relevant data protection regulations (e.g., no raw PII values are stored)

**AC4. Execution Audit & Logging - Negative Scenario**

**Scenario:** The system must record and trace each pseudonymisation execution for compliance purposes when the execution fails.

- **Given** an unstructured dataset
- **And** a valid pseudonymisation configuration defined for that dataset
- **When** the participant triggers the execution of the process
- **And** the execution fails
- **Then** the system must log the following key information:
  - the timestamp of the execution
  - the workflow run identifier
  - the configuration parameters used (e.g., selected technique per PII type)
  - the failure status of the operation
- **And** the system must log the reason for failure and any relevant stack trace or error message
- **And** all logs must comply with relevant data protection regulations (e.g., no raw PII values are stored)

**4) Technical Info**:

- The system automatically detects all types of PII identified by default by Scrubadub and Scrubadub-spaCy.
- The PII not pseudonymised by the participant and automatically detected by the system will be replaced with placeholders indicating the entity type (e.g., {{{{NAME}}}}, {{{{EMAIL}}}}).
- **Encryption Management**\
  The system will use a symmetric encryption algorithm, where the same key is used for both encryption and decryption. The key will be generated and stored in a Secret Management Tool during this application phase, and later retrieved during the restoration phase (SIMPL-18352 ) to enable data decryption.
- For more technical details on the techniques offered by Simpl-Open and the required parameters, please refer to the page:
  - \[REDACTED\]

**5) Additional Notes**:

- Supported pseudonymisation techniques: **encrypt**
- Uses **Scrubadub** and **Scrubadub-spaCy** for the automatic detection of PII

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14543 - Participant - applies pseudonymisation techniques to a dataset](../README.md) (Epic)

