<!--
key: SIMPL-32505
type: Story
summary: A Consumer accepts a usage contract offer via UI
status: DevTeam PBI blocked
priority: Medium
components: [Contract Management]
parents: [SIMPL-32398]
created: 2026-09-03
updated: 2026-12-04
-->

# SIMPL-32505 - A Consumer accepts a usage contract offer via UI

> **Trace:** [BP07 · SIMPL-10770](../../../../README.md) (L0) › [SIMPL-16702](../../../README.md) (L1) › [SIMPL-32396](../../README.md) (L2) › [SIMPL-32398](../README.md) (Epic) › SIMPL-32505 (Story)
>
> **Story** · 🟡 **In development**

<!-- field: description -->
## Description

**As a** Consumer

**I want to** to accept a usage contract offer I have reviewed in my contract manager via UI

**so that** I can proceed with the signing and finalisation of the usage contract

**Acceptance Criteria**

**AC1 - A Consumer accepts a usage contract offer via UI**

**Given** I am authenticated as a Consumer end user

**and** I have a role authorising contract management

**and** I have requested a usage contract offer for a resource

**When** I retrieve the usage contract offer in my contract manager UI - Overview page (status 'Pending' and process status empty)

**Then** I can click on a button to accept the usage contract offer in the details page

**AC2 - A Consumer successfully finishes accepting a usage contract offer via UI**

**Given** I am authenticated as a Consumer end user

**and** I have a role authorising contract management

**and** I have requested a usage contract offer for a resource

**And** I have retrieved the usage contract offer in my contract manager UI - Overview page (status 'Pending' and process status empty)

**When** I click on the button to accept the usage contract offer

**Then** updated process status 'Accepted' is displayed in the contract manager UI and the status remains on 'Pending' (Overview & Details page)

**AC3 - A Consumer cannot accept a usage contract offer with a status active, revoked, suspended or terminated, or with process status accepted via UI**

**Given** I am authenticated as a Consumer end user

**and** I have a role authorising contract management

**and** I have requested a usage contract offer for a resource

**When** I retrieve a usage contract offer in my contract manager with a status active, revoked, suspended or terminated, or with process status accepted

**Then** the button to accept the usage contract offer in the details page is not displayed

**AC4 - A Consumer accepts a usage contract offer via UI (Technical error)**

**Given** I am authenticated as a Consumer end user

**and** I have a role authorising contract management

**and** I have requested a usage contract offer for a resource

**And** I have retrieved the usage contract offer in my contract manager UI - Overview page (status 'Pending' and process status empty)

**When** I click on the button to accept the usage contract offer in the details page

**And** the acceptance fails due to a technical error

**Then** I receive an error message

**And** the status of the usage contract remains unchanged (Status 'Pending', Process status 'Empty')

**And** I can try again to accept the usage contract offer

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-32398 - A Consumer makes a decision about a usage contract offer and informs the Provider](../README.md) (Epic)

