<!--
key: SIMPL-30959
type: Story
summary: A Consumer consults an overview of their usage contracts via UI
status: DevTeam PBI In Progress
priority: Medium
components: [Contract Management]
parents: [SIMPL-16240]
created: 2026-07-30
updated: 2026-12-02
-->

# SIMPL-30959 - A Consumer consults an overview of their usage contracts via UI

> **Trace:** [BP07 · SIMPL-10770](../../../../README.md) (L0) › [SIMPL-16702](../../../README.md) (L1) › [SIMPL-16700](../../README.md) (L2) › [SIMPL-16240](../README.md) (Epic) › SIMPL-30959 (Story)
>
> **Story** · 🟡 **In development**

<!-- field: description -->
## Description

**As a** Consumer,

**I want to** consult an overview of my usage contracts and usage contract offers via UI,

**so that** I can review my usage contract offers

**Acceptance Criteria**

**AC1 - A Consumer consults an overview of their usage contracts via UI**

**Given** I am authenticated as a Consumer,

**And** I have a role authorising the management of usage contracts,

**When** I open the contract manager UI - Overview page,

**Then** Simpl-Open returns an overview of all my usage contracts (including those still being established) with following information:

- Contract negotiation ID;
- Resource description ID;
- Resource name;
- Consumer name;
- Provider name;
- Status (Pending, Active, Suspended, Terminated, Revoked);
- Process status (Pending: Empty, Accepted; Active: Empty, Revocation requested, pending revocation; Suspended: Empty, Reactivation requested, pending reactivation)
- Expiration date.

**And** I can click on a button to retrieve the usage contract details

**And** I can filter based on Contract negotiation ID, resource name, Provider name, status and process status

Note: The filters are combined with AND logic.

**AC2 - A Consumer consults an overview of their usage contracts via UI (No usage contract)**

**Given** I am authenticated as a Consumer,

**And** I have a role authorising the management of usage contracts,

**And** I did not request any usage contracts yet

**When** I open the contract manager UI,

**Then** Simpl-Open returns the structure of the overview of my usage contracts in an empty table:

- Contract negotiation ID;
- Resource description ID;
- Resource name;
- Consumer name;
- Provider name;
- Status;
- Process status;
- Expiration date.

**AC3 - A Consumer consults an overview of their usage contracts via UI (Negative case - not authorised)**

**Given** I am not authenticated as Consumer with a role authorising the management of usage contracts

**When** I try to open the contract manager UI

**Then** I cannot open the contract manager UI

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16240 - Consumer reviews the usage contract offer](../README.md) (Epic)

