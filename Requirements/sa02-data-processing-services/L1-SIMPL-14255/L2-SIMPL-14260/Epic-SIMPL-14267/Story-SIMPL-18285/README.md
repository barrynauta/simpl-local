<!--
key: SIMPL-18285
type: Story
summary: "[STRUCTURED DATASET] Participant configures field-level anonymisation for structured dataset"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-14267]
created: 2025-09-12
updated: 2026-12-01
-->

# SIMPL-18285 - [STRUCTURED DATASET] Participant configures field-level anonymisation for structured dataset

> **Trace:** [SA02 · SIMPL-16072](../../../../README.md) (L0) › [SIMPL-14255](../../../README.md) (L1) › [SIMPL-14260](../../README.md) (L2) › [SIMPL-14267](../README.md) (Epic) › SIMPL-18285 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**1) Why**: The participant needs to be able to define which fields of a structured dataset should be anonymised, selecting a technique (*redact, hash, replace*) and providing the required parameters. The configuration needs to be validated and stored for future application to the selected dataset.

**2) What**:

- **As a** Participant (Data Provider or Data Consumer)
- **I want** to configure an anonymisation technique (*redact, hash, replace*) for specific fields of my structured dataset, providing the required parameters
- **So that** the configuration is validated and stored for future application

**3) Acceptance Criteria**:

**AC1. Verification of a Valid Anonymisation Configuration**

**Scenario**: The user submits a valid configuration that is stored by the system

- **Given** the user has selected an anonymisation technique (*redact, hash, replace*) for one or more fields of a structured dataset
- **And** the user has set all required configuration parameters for the technique
- **And** the configuration is valid
- **When** the user submits the configuration
- **And** the system validates the configuration
- **Then** the system confirms the configuration is valid by presenting a success message to the user
- **And** the system stores the validated configuration for future application

**AC2. Verification of an Invalid Anonymisation Configuration**

**Scenario**: The user submits an invalid configuration that is rejected and not stored by the system

- **Given** the user has selected an anonymisation technique (*redact, hash, replace*) for one or more fields of a structured dataset
- **And** the user has set one or more invalid configuration parameters (e.g., unsupported parameter)
- **When** the user submits the configuration
- **And** the system validates the configuration
- **Then** the system rejects the configuration
- **And** the system informs the user by presenting a clear and specific error message that explains the issue.

**4) Technical Info**:

- For more technical details on the techniques offered by Simpl-Open and the required parameters, please refer to the page:
  - \[REDACTED\]

**5) Additional Notes**:

- Supported anonymisation techniques: **redact, hash, replace**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14267 - Participant - configures field-level anonymisation techniques for a dataset](../README.md) (Epic)

