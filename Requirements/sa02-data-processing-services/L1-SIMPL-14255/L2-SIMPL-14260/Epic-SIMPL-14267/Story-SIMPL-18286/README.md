<!--
key: SIMPL-18286
type: Story
summary: "[UNSTRUCTURED DATASET] Participant configures field-level anonymisation for unstructured dataset"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-14267]
created: 2025-09-12
updated: 2026-12-01
-->

# SIMPL-18286 - [UNSTRUCTURED DATASET] Participant configures field-level anonymisation for unstructured dataset

> **Trace:** [SA02 · SIMPL-16072](../../../../README.md) (L0) › [SIMPL-14255](../../../README.md) (L1) › [SIMPL-14260](../../README.md) (L2) › [SIMPL-14267](../README.md) (Epic) › SIMPL-18286 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**1) Why**: The participant needs to be able to define the language of the unstructured dataset, select which types of PII (e.g., name, email), among those allowed by the system, must be anonymised, and specify the anonymisation technique to apply (*redact, hash, replace*), providing the necessary parameters.

The participant needs also to be able to specify which types of PII, among those allowed by the system, should not be anonymised or replaced with placeholders, and hence remain unchanged.

The configuration needs to be validated and stored for future application.

**2) What**:

- **As a** Participant (Data Provider or Data Consumer)
- **I want** to define the language of the unstructured dataset, select which types of PII to anonymise, choose the technique to apply, and identify the PII that should remain unchanged,
- **So that** the configuration is validated and stored for future application

**3) Acceptance Criteria**:

**AC1. Verification of a Valid Anonymisation Configuration**

**Scenario**: The user submits a valid configuration that is stored by the system

- **Given** the user has selected an anonymisation technique (*redact, hash, replace*) for one or more types of PII among those allowed by the system
- **And** the user has set all required configuration parameters for the technique
- **And** the user has optionally specified which types of PII, among those allowed, must be retained unchanged in the unstructured dataset
- **And** the user has set the language of the unstructured dataset
- **And** the configuration is valid
- **When** the user submits the configuration
- **And** the system validates the configuration
- **Then** the system confirms the configuration is valid by presenting a success message to the user
- **And** the system stores the validated configuration for future application

**AC2. Verification of an Invalid Anonymisation Configuration**

**Scenario**: The user submits an invalid configuration that is rejected and not stored by the system

- **Given** the user has selected an anonymisation technique (*redact, hash, replace*) for one or more types of PII among those allowed by the system
- **And** the user has set one or more invalid configuration parameters (e.g., language not supported or unsupported parameter)
- **When** the user submits the configuration
- **And** the system validates the configuration
- **Then** the system rejects the configuration
- **And** the system informs the user by presenting a clear and specific error message that explains the issue.

**4) Technical Info**:

- The system supports the following languages for unstructured dataset content:
  - Croatian, Danish, Dutch, English, Finnish, French, German, Greek, Italian, Lithuanian, Polish, Portuguese, Romanian, Slovenian, Spanish, Swedish
- The system supports the detection of PII types allowed by default in Scrubadub and Scrubadub-spaCy.
- **Processing Logic:** The system will automatically detect all PII types identifiable by default using Scrubadub and Scrubadub-spaCy. According to the configuration:
  - the specified PII types will be anonymised using the selected algorithm (*redact, hash, replace*),
  - the PII types explicitly marked as visible will be kept unchanged,
  - all remaining PII types will be replaced with placeholders indicating the entity type (e.g., {{{{NAME}}}}, {{{{EMAIL}}}}).
- For more technical details on the techniques offered by Simpl-Open and the required parameters, please refer to the page:
  - \[REDACTED\]

**5) Additional Notes**:

- Supported anonymisation techniques: **redact, hash, replace**
- Uses **Scrubadub** and **spaCy** for the automatic detection of PII

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14267 - Participant - configures field-level anonymisation techniques for a dataset](../README.md) (Epic)

