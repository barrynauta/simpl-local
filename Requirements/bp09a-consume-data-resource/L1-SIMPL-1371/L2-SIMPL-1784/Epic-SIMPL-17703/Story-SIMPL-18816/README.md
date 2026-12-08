<!--
key: SIMPL-18816
type: Story
summary: A Provider transfers a data resource to a Consumer via S3 Bulk data transfer
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-17703]
created: 2025-10-01
updated: 2026-12-01
-->

# SIMPL-18816 - A Provider transfers a data resource to a Consumer via S3 Bulk data transfer

> **Trace:** [BP09A · SIMPL-10772](../../../../README.md) (L0) › [SIMPL-1371](../../../README.md) (L1) › [SIMPL-1784](../../README.md) (L2) › [SIMPL-17703](../README.md) (Epic) › SIMPL-18816 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

As a **Data Provider**

**I want** to transfer a dataset to a Consumer through the S3 bulk data transfer capability

**So that** the Consumer can receive and store the datasets within their own S3 Object Storage.

##### **Acceptance Criterion****Scenario:** A Provider transfers a data resource stored in its S3 Object Storage to Consumer’s S3 Storage via S3 bulk data transfer capability.

**Given** a Consumer has requested a dataset from a Provider using S3 bulk data transfer as the selected resource sharing method

**And** a valid usage contract has been established

**When** the Provider receives the data transfer request

**Then** the dataset is transferred from the Provider through the S3 bulk data transfer capability making it available for the Consumer.

**Given** a Consumer has requested a dataset from a Provider using S3 bulk data transfer as the selected resource sharing method

**And** a valid usage contract has been established

**When** Provider attempts to transfer the dataset and the transfer cannot be completed due to an operational failure

**Then** the transfer is marked as failed

And the transfer process is aborted (no automatic retry)

And the Consumer can retrieve the transfer status via the Status API

Technical Info and Process:

- \[REDACTED\]
- \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-17703 - Provider transfers a large data resource to a Consumer using bulk transfer](../README.md) (Epic)

