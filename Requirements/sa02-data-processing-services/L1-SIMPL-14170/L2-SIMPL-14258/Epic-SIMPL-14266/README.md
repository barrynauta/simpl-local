<!--
key: SIMPL-14266
type: Epic
summary: Participant - restores original data within a dataset
status: Ready for Acceptance
priority: Low
epic_name: Participant - restores original data within a dataset
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
parents: [SIMPL-14258]
children: [SIMPL-18348, SIMPL-18352]
created: 2025-06-16
updated: 2026-12-01
-->

# SIMPL-14266 - Participant - restores original data within a dataset

> **Trace:** [SA02 · SIMPL-16072](../../../README.md) (L0) › [SIMPL-14170](../../README.md) (L1) › [SIMPL-14258](../README.md) (L2) › SIMPL-14266 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **Participant - restores original data within a dataset**

<!-- field: description -->
## Description

| | |
| --- | --- |
| As a | Participant (Data Provider or Data Consumer) |
| I want | to restore original data from a pseudonymised dataset   |
| So that | I can recover the original information for analysis, data sharing, or audit purposes |

**Acceptance criteria:**

**AC1. Data Restoration using Vault-Stored Decryption Key**

**Given** a pseudonymised dataset

**And** a valid decryption key stored in Vault

**And** the participant provided the fields that need to be restored

**And** the participant is authorized

**When** the participant requests data restoration

**And** provides the correct key name,

**Then** the system retrieves the key from Vault

**And** decrypts the dataset accurately

**And** all original values are restored

**And** a success message is presented to the user

**And** the result is presented to the user

**AC2. Restoration Denial when Decryption Key is missing**

**Given** a pseudonymised dataset with a missing decryption key in Vault

**And** participant provides the correct key name

**When** the participant attempts to restore the data

**Then** the system fails the restoration request

**And** logs the failed key retrieval for auditing

**And** an error message is presented to the user

**AC3. Restoration Denial when Decryption Key access is unauthorized**

**Given** a pseudonymised dataset

**And** a decryption key in Vault,

**And** the participant is not authorized to access

**When** the participant attempts to restore the data

**Then** the system denies the participant access to the key

**And** the system denies the initiation of the restoration process

**And** the system logs the unauthorized access attempt

**And** an appropriate error message is presented to the user

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14258 - Participant - re-identifies the original dataset](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-18348 - \[OP DAGSTER\] \[STRUCTURED DATASET\] Participant restores original values in a structured dataset](Story-SIMPL-18348/README.md) (Story)
- 🔗 [SIMPL-18352 - \[OP DAGSTER\] \[UNSTRUCTURED DATASET\] Participant restores original values in an unstructured dataset](Story-SIMPL-18352/README.md) (Story)

