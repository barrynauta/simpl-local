<!--
key: SIMPL-29423
type: Story
summary: A Participant provides audit data to the Governance Authority
status: PBI Defined
priority: Low
components: [Observability]
parents: [SIMPL-24856]
created: 2026-06-30
updated: 2026-12-02
-->

# SIMPL-29423 - A Participant provides audit data to the Governance Authority

> **Trace:** [BP12D · SIMPL-10779](../../../../README.md) (L0) › [SIMPL-24474](../../../README.md) (L1) › [SIMPL-24476](../../README.md) (L2) › [SIMPL-24856](../README.md) (Epic) › SIMPL-29423 (Story)
>
> **Story** · ⚪ **Planned**

<!-- field: description -->
## Description

**As a** Participant user,

**I want to** have the configured aggregation rules executed automatically through my Simpl-Open monitoring dashboard when an audit trigger occurs,

**so that** the audit data is aggregated and stored in my local audit repository

**and** the audit data can be shared with the Governance Authority.

**Acceptance Criteria:**

**AC1 Aggregated audit data is stored in the local audit repository of a Participant**

**Given** an implemented audit rule package

**When** the trigger condition for the audit rule occurs

**Then** Simpl-Open aggregates the audit data

**and** stores it in the local audit repository of the Participant

**AC2 Aggregated audit data is provided to Governance Authority**

**Given** an implemented audit rule package

**When** Simpl-Open aggregates the audit data and stores it in the local audit repository of the Participant

**Then** the audit data from the local audit repository is retrievable by the Governance Authority

**AC3 Failure of the the retrieval of the aggregated audit data**

**Given** an implemented audit rule package

**When** the trigger condition for the audit rule occurs

**and** the aggregation of the audit data fails

**Then** a configurable retry mechanism is used to aggregate the audit data

**And** the failure is logged in the logging & monitoring component

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24856 - A Participant provides audit data to the Governance Authority through their Simpl-Open agent](../README.md) (Epic)

