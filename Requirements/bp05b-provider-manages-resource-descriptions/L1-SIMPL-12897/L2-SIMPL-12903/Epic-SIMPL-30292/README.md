<!--
key: SIMPL-30292
type: Epic
summary: A Provider triggers the update of the resource consent assertion related to a selected resource description via UI
status: In Progress
priority: Low
epic_name: A Provider triggers the update of the resource consent assertion related to a selected resource description via UI
requirement_type: [Functional]
parents: [SIMPL-12903]
children: [SIMPL-36072]
created: 2026-07-17
updated: 2026-12-01
-->

# SIMPL-30292 - A Provider triggers the update of the resource consent assertion related to a selected resource description via UI

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-12897](../../README.md) (L1) › [SIMPL-12903](../README.md) (L2) › SIMPL-30292 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider triggers the update of the resource consent assertion related to a selected resource description via UI**

<!-- field: description -->
## Description

**As a** Provider

**I want to** trigger the update of the resource consent assertion related to a selected resource description via UI

**So that** I can ensure that the access to the resource is aligned the resource consent status.

**Acceptance criterion 1**

**Given** I am authenticated as a Provider

**and** I have a role authorising the management of resource descriptions and consent

**and** I am retrieving the details of a resource description in the catalogue

**When** I check the resource consent status

**And** I choose to update the resource consent status

**Then** I am redirected to the consent manager to perform the change

**Acceptance criterion 2**

**Given** I am authenticated as a Provider

**and** I have a role authorising the management of resource descriptions and consent

**When** I have updated the status of a resource consent assertion

**Then** I am redirected to the catalogue

**And** the resource descriptions affected by the resource consent assertion are shown.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-12903 - A Provider consults the details of one of its own resource descriptions](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-36072 - A Provider selects a resource description and triggers the update of the resource consent status](Story-SIMPL-36072/README.md) (Story)

