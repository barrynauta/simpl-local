<!--
key: SIMPL-34634
type: Story
summary: A Participant collects the aggregated usage contract data from the audit rules
status: PBI Defined
priority: Low
parents: [SIMPL-28889]
created: 2026-10-12
updated: 2026-12-02
-->

# SIMPL-34634 - A Participant collects the aggregated usage contract data from the audit rules

> **Trace:** [BP12D · SIMPL-10779](../../../../README.md) (L0) › [SIMPL-24474](../../../README.md) (L1) › [SIMPL-28888](../../README.md) (L2) › [SIMPL-28889](../README.md) (Epic) › SIMPL-34634 (Story)
>
> **Story** · ⚪ **Planned**

<!-- field: description -->
## Description

**As a** Participant,

**I want to** retrieve the aggregated usage contract data with the required time intervals as specified in the audit rule as published by the Governance Authority and store the audit data in my local audit repository

**So that** the audit data can be shared with the Governance Authority.

##### Acceptance Criteria

**AC1 — Retrieve the aggregated usage contract data and make it available to the Governance Authority**

**Given** a Participant that onboarded to the data space

**And** the Participant has at least one usage contract

**And** the Participant has configured the interval for retrieving the usage contract audit data as specified in the audit rule

**When** the trigger condition associated with the audit rule occurs

**Then** the usage contract audit data is retrieved

**And** the audit data is stored in the local audit repository of the Participant

Note: The contract manager endpoint is defined in SIMPL-34633.

**AC2 — Failure of the the retrieval of the aggregated usage contract data**

**Given** a Participant that onboarded to the data space

**And** the Participant has at least one usage contract

**And** the Participant has configured the interval for retrieving the usage contract audit data as specified in the audit rule

**When** the trigger condition associated with the audit rule occurs

**And** the retrieval of the usage contract audit data fails

**Then** a configurable retry mechanism is used to retrieve the data

**And** the failure is logged in the logging & monitoring component

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-28889 - A Participant manage aggregation rules for sharing aggregated usage contract data to the Governance Authority](../README.md) (Epic)

