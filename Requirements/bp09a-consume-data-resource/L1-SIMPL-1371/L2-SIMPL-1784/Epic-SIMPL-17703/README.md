<!--
key: SIMPL-17703
type: Epic
summary: Provider transfers a large data resource to a Consumer using bulk transfer
status: Defined
priority: Low
epic_name: Provider transfers a large data resource to a Consumer using bulk transfer
requirement_type: [Functional]
parents: [SIMPL-1784]
children: [SIMPL-18816]
created: 2025-09-03
updated: 2026-12-01
-->

# SIMPL-17703 - Provider transfers a large data resource to a Consumer using bulk transfer

> **Trace:** [BP09A · SIMPL-10772](../../../README.md) (L0) › [SIMPL-1371](../../README.md) (L1) › [SIMPL-1784](../README.md) (L2) › SIMPL-17703 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Provider transfers a large data resource to a Consumer using bulk transfer**

<!-- field: description -->
## Description

As a **Data Provider**,

**I want to** transfer a large data resource (TB-scale) to a Consumer using asynchronous bulk transfer,

**so that** the Consumer can consume the dataset without blocking other interactions.

**Acceptance Criteria:**

**Scenario**: A Data Provider transfers a bulk data resource to a Consumer asynchronously.

- **Given** the Provider has published in the catalogue a resource description for a large dataset identifying a bulk transfer resource sharing method\
  **and** a valid usage contract exists between the Provider and the Consumer,\
  **and** the Consumer presents valid authentication credentials,
- **When** the Consumer requests access to the data resource related to that resource description
- **Then** the Data Provider must ensure that data is transferred asynchronously using the defined bulk transfer resource sharing method,\
  **and** inform the Consumer when the transfer is completed.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1784 - A Provider transfers a data resource to a Consumer](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-18816 - A Provider transfers a data resource to a Consumer via S3 Bulk data transfer](Story-SIMPL-18816/README.md) (Story)

