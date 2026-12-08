<!--
key: SIMPL-18352
type: Story
summary: "[OP DAGSTER] [UNSTRUCTURED DATASET] Participant restores original values in an unstructured dataset"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-14266]
created: 2025-09-15
updated: 2026-12-01
-->

# SIMPL-18352 - [OP DAGSTER] [UNSTRUCTURED DATASET] Participant restores original values in an unstructured dataset

> **Trace:** [SA02 · SIMPL-16072](../../../../README.md) (L0) › [SIMPL-14170](../../../README.md) (L1) › [SIMPL-14258](../../README.md) (L2) › [SIMPL-14266](../README.md) (Epic) › SIMPL-18352 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**1) Why**: The participant needs to be able to restore the original values of previously pseudonymised PII entities in an unstructured dataset.

The participant specifies the information required to access the recovery resources and indicates which types of PII must be recovered. Re-identification can occur only under controlled conditions.

**2) What**:

**As** a Participant (Data Provider or Data Consumer)

**I want** to restore the original values of previously pseudonymised PII entities in my unstructured dataset by providing the required recovery resources (decryption key) and specifying which PII types must be recovered.

**So that** the data can be re-identified under controlled and authorised conditions.

**3) Acceptance Criteria**:

**AC1. Data Restoration using the Decryption Key stored in the Secret Management Tool**

**Scenario:** restore encrypted PII entities with a valid key

- **Given** a pseudonymised dataset
- **And** a valid decryption key stored in the secret management tool
- **And** the participant provided the PII types that need to be restored
- **And** the participant is authorized
- **When** the participant requests data restoration
- **And** provides the correct key name
- **Then** the system retrieves the key from the secret management tool
- **And** decrypts the dataset accurately
- **And** all original values are restored
- **And** a success message is presented to the user

##### **AC2. Restoration Denial when Decryption Key is missing****Scenario:** attempt to restore encrypted PII entities when key is missing

- **Given** a pseudonymised dataset
- **And** the decryption key is missing or corrupted
- **And** the participant provides the correct key name
- **When** the participant attempts to restore the data
- **Then** the system fails the restoration request
- **And** logs the failed key retrieval for auditing
- **And** an error message is presented to the user

##### **AC3. Restoration Denial when Decryption Key access is unauthorized****Scenario:** attempt to restore encrypted PII entities without authorization

- **Given** a pseudonymised dataset
- **And** a decryption key in the secret management tool
- **And** the participant is not authorized to access it
- **When** the participant attempts to restore the data
- **Then** the system denies the participant access to the key
- **And** the system denies the initiation of the restoration process
- **And** the system logs the unauthorized access attempt
- **And** an appropriate error message is presented to the user

##### **AC4. Restoration Denial when Decryption Key is invalid****Scenario:** attempt to restore encrypted fields with an invalid key

- **Given** a pseudonymised dataset
- **And** a decryption key is stored in the secret management tool
- **And** the participant provides a valid key name to retrive the key from the secret management tool
- **And** the retrieved key does not correspond to the encrypted fields to be restored
- **When** the participant attempts to restore the data
- **Then** the system fails the restoration request
- **And** logs the failed key retrieval for auditing
- **And** an error message is presented to the user

**4) Technical Info**:

- **Encryption Management**\
  The system will use a symmetric encryption algorithm, where the same key is used for both encryption and decryption. The key will be generated and stored in a Secret Management Tool during the application phase (SIMPL-18059 ), and retrieved during this restoration phase to enable data decryption.

**5) Additional Notes**:

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14266 - Participant - restores original data within a dataset](../README.md) (Epic)

