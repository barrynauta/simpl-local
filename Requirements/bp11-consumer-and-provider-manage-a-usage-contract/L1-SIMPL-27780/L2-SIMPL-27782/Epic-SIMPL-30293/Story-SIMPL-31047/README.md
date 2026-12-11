<!--
key: SIMPL-31047
type: Story
summary: A Provider chooses the action to update the contract consent assertion status of a selected usage contract in their contract manager UI
status: PBI Defined
priority: Medium
components: [Contract Management]
parents: [SIMPL-30293]
created: 2026-07-31
updated: 2026-12-02
-->

# SIMPL-31047 - A Provider chooses the action to update the contract consent assertion status of a selected usage contract in their contract manager UI

> **Trace:** [BP11 · SIMPL-27777](../../../../README.md) (L0) › [SIMPL-27780](../../../README.md) (L1) › [SIMPL-27782](../../README.md) (L2) › [SIMPL-30293](../README.md) (Epic) › SIMPL-31047 (Story)
>
> **Story** · ⚪ **Planned**

<!-- field: description -->
## Description

**As a** Provider

**I want to** trigger the update of the contract consent assertion status related to a selected usage contract via UI

**So that** I can ensure that the access to the resource is aligned the contract consent status.

**Acceptance Criteria**

**AC1 - A Provider decides to update the contract consent assertion status of one of their usage contracts via UI**

**Given** I am authenticated as a Provider

**and** I have a role authorising the management of usage contracts and consent

**and** I am retrieving my usage contracts in the contract manager UI

**When** my usage contracts are displayed in the contract manager UI

**Then** the contract consent assertion status is displayed for contract linked to a contract consent assertion in the usage contract details

**And** I can choose an action to update the contract consent status for the usage contract

**AC2 - A Provider performs the action to update the contract consent assertion status of one of their usage contracts via UI**

**Given** I am authenticated as a Provider

**and** I have a role authorising the management of usage contracts and consent

**and** I am retrieving my usage contracts in the contract manager UI

**When** my usage contracts are displayed in the contract manager UI

**And** the contract consent assertion status is displayed for contract linked to a contract consent assertion in the usage contract details

**And** I choose an action to update the contract consent status for the usage contract

**Then** I am redirected to the consent manager to perform the change

**AC3 - A Provider observes the change of the contract consent status in their contract manager UI**

**Given** I am authenticated as a Provider

**and** I have a role authorising the management of usage contracts and consent

**and** I have selected a usage contract in the contract manager UI (Usage contract details)

**and** I have chosen the action to update the contract consent status for this usage contract

**When** I have performed the update of the contract consent assertion status in the consent manager UI

**Then** the change of the contract consent status for the usage contract is displayed in the contract manager UI

**AC4 - A Provider cannot perform the action to update the contract consent status if contract consent is not defined on the selected usage contract UI**

**Given** I am authenticated as a Provider

**and** I have a role authorising the management of usage contracts and consent

**and** I am retrieving my usage contracts in the contract manager UI

**When** the actions related to a usage contract for which contract consent is not defined are displayed in the contract manager UI (Details)

**Then** the action to update the contract consent status is not displayed

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-30293 - A Provider triggers the update of the contract consent assertion status related to a selected usage contract via UI](../README.md) (Epic)

