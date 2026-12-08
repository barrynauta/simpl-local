<!--
key: SIMPL-35926
type: Story
summary: Retrieve usage contract and associated contract consent assertion link
status: PBI Defined
priority: Low
parents: [SIMPL-30005]
created: 2026-10-27
updated: 2026-12-02
-->

# SIMPL-35926 - Retrieve usage contract and associated contract consent assertion link

> **Trace:** [BP09A · SIMPL-10772](../../../../README.md) (L0) › [SIMPL-30001](../../../README.md) (L1) › [SIMPL-30004](../../README.md) (L2) › [SIMPL-30005](../README.md) (Epic) › SIMPL-35926 (Story)
>
> **Story** · ⚪ **Planned**

<!-- field: description -->
## Description

**As a** Provider,

**I want** to retrieve the usage contract for a data consumption request

**so that** I can use the associated contract consent assertion link to determine the contract consent assertion status

**and** allow or forbid the data consumption

**Acceptance criteria**

**AC1 - There is a contract consent assertion associated with the usage contract**

**Given** I am a Provider

**and** I published a resource description with a linked contract consent assertion

**When** I receive a data consumption request related to that resource description from a Consumer

**And** I retrieve the usage contract for that data consumption request in the contract manager UI (Details page)

**Then** a checkbox is displayed that shows that contract consent is defined for this usage contract

**AC2 - No contract consent assertion associated with the usage contract**

**Given** I am a Provider

**and** I published a resource description with a linked contract consent assertion

**When** I receive a data consumption request related to that resource description from a Consumer

**And** I retrieve the usage contract for that data consumption request in the contract manager UI (Details page)

**Then** there is no checkbox is displayed that shows that contract consent is defined for this usage contract

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-30005 - A Provider verifies the contract consent status of the usage contract from the data consumption request](../README.md) (Epic)

