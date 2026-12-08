<!--
key: SIMPL-18202
type: Story
summary: "[STRUCTURED DATASET] Participant configures pseudonymisation for structured dataset"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-14265]
created: 2025-09-11
updated: 2026-12-01
-->

# SIMPL-18202 - [STRUCTURED DATASET] Participant configures pseudonymisation for structured dataset

> **Trace:** [SA02 · SIMPL-16072](../../../../README.md) (L0) › [SIMPL-14170](../../../README.md) (L1) › [SIMPL-14257](../../README.md) (L2) › [SIMPL-14265](../README.md) (Epic) › SIMPL-18202 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**1) Why**: The participant needs to be able to define which fields of a structured dataset should be pseudonymised, selecting a technique (encrypt) and providing the required parameters. The configuration needs to be validated and stored for future application to the selected dataset.

**2) What**:

- **As a** Participant (Data Provider or Data Consumer)
- **I want** to configure a pseudonymisation technique (encrypt) for specific fields of my structured dataset, providing the required parameters
- **So that** the configuration is validated and stored for future application

**3) Acceptance Criteria**:

**AC1. Verification of a Valid Pseudonymisation Configuration**

**Scenario**: The user submits a valid configuration that is stored by the system

- **Given** the user has selected the pseudonymisation technique (encrypt) for one or more fields of a structured dataset
- **And** the user has set all required configuration parameters for the technique
- **And** the configuration is valid
- **When** the user submits the configuration
- **And** the system validates the configuration
- **Then** the system confirms the configuration is valid by presenting a success message to the user
- **And** the system stores the validated configuration for future application

**AC2. Verification of an Invalid Pseudonymisation Configuration**

**Scenario**: The user submits an invalid configuration that is rejected and not stored by the system

- **Given** the user has selected a pseudonymisation technique (encrypt) for one or more fields of a structured dataset
- **And** the user has set one or more invalid configuration parameters (e.g., missing key name or unsupported parameter)
- **When** the user submits the configuration
- **And** the system validates the configuration
- **Then** the system rejects the configuration
- **And** the system informs the user by presenting a clear and specific error message that explains the issue.

**4) Technical Info**:

- For more technical details on the techniques offered by Simpl-Open and the required parameters, please refer to the page:
  - \[REDACTED\]

**5) Additional Notes**:

- Supported pseudonymisation techniques: **encrypt**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14265 - Participant - configures pseudonymisation techniques for a dataset](../README.md) (Epic)

