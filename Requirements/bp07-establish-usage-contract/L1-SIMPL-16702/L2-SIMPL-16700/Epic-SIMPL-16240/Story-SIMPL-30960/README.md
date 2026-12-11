<!--
key: SIMPL-30960
type: Story
summary: A Consumer consults the details of a usage contract via UI
status: PBI Defined
priority: Medium
components: [Contract Management]
parents: [SIMPL-16240]
created: 2026-07-30
updated: 2026-12-02
-->

# SIMPL-30960 - A Consumer consults the details of a usage contract via UI

> **Trace:** [BP07 · SIMPL-10770](../../../../README.md) (L0) › [SIMPL-16702](../../../README.md) (L1) › [SIMPL-16700](../../README.md) (L2) › [SIMPL-16240](../README.md) (Epic) › SIMPL-30960 (Story)
>
> **Story** · ⚪ **Planned**

<!-- field: description -->
## Description

**As a** Consumer,

**I want to** consult the details of a usage contract or usage contract offer via UI

**so that** I can inspect the details of a usage contract or usage contract offer

**And** I can decide whether to accept or reject a usage contract offer

**Acceptance Criteria**

**AC1 - A Consumer consults the details of a usage contract or usage contract offer via UI**

**Given** I am authenticated as a Consumer,

**And** I have a role authorising the management of usage contracts,

**And** I have opened the contract manager UI - Overview page

**When** I select a usage contract (offer) and click on a button to retrieve the usage contract (offer) details

**Then** Simpl-Open returns the details of the selected usage contract offer overview with following information:

- Contract negotiation ID;
- Resource description ID;
- Resource name;
- Consumer name;
- Provider name;
- Status (Pending, Active, Suspended, Terminated, Revoked);
- Process status (Pending: Empty, Accepted; Active: Empty, Revocation requested, pending revocation; Suspended: Empty, Reactivation requested, pending reactivation)
- Human readable version of the usage contract (offer) (resource description properties, policies, contract clauses).

**And** I can click on a button to return to the overview screen

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16240 - Consumer reviews the usage contract offer](../README.md) (Epic)

