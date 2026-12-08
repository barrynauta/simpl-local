<!--
key: SIMPL-30293
type: Epic
summary: A Provider triggers the update of the contract consent assertion status related to a selected usage contract via UI
status: Defined
priority: Low
epic_name: A Provider triggers the update of the contract consent assertion status related to a selected usage contract via UI
requirement_type: [Functional]
parents: [SIMPL-27782]
children: [SIMPL-31047]
created: 2026-07-17
updated: 2026-12-03
-->

# SIMPL-30293 - A Provider triggers the update of the contract consent assertion status related to a selected usage contract via UI

> **Trace:** [BP11 · SIMPL-27777](../../../README.md) (L0) › [SIMPL-27780](../../README.md) (L1) › [SIMPL-27782](../README.md) (L2) › SIMPL-30293 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider triggers the update of the contract consent assertion status related to a selected usage contract via UI**

<!-- field: description -->
## Description

**As a** Provider

**I want to** trigger the update of the contract consent assertion status related to a selected usage contract via UI

**So that** I can ensure that the access to the resource is aligned the contract consent status.

**Acceptance criteria**

**Given** I am authenticated as a Provider

**and** I have a role authorising the management of usage contracts and consent

**and** I am retrieving the details of a usage contract in the contract manager

**When** I check the contract consent status

**Then** I can choose to update the contract consent status

**And** I am redirected to the consent manager to perform the change

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27782 -  A Provider and Consumer consult the details of a usage contract](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31047 - A Provider chooses the action to update the contract consent assertion status of a selected usage contract in their contract manager UI](Story-SIMPL-31047/README.md) (Story)

