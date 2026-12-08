<!--
key: SIMPL-28889
type: Epic
summary: A Participant manage aggregation rules for sharing aggregated usage contract data to the Governance Authority
status: In Progress
priority: Low
epic_name: A Participant manage aggregation rules for sharing aggregated usage contract data to the Governance Authority
requirement_type: [Functional]
parents: [SIMPL-28888]
children: [SIMPL-34634]
created: 2026-06-17
updated: 2026-12-03
-->

# SIMPL-28889 - A Participant manage aggregation rules for sharing aggregated usage contract data to the Governance Authority

> **Trace:** [BP12D · SIMPL-10779](../../../README.md) (L0) › [SIMPL-24474](../../README.md) (L1) › [SIMPL-28888](../README.md) (L2) › SIMPL-28889 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant manage aggregation rules for sharing aggregated usage contract data to the Governance Authority**

<!-- field: description -->
## Description

**As a** Participant,

**I want to** create and update aggregation rules for providing usage contract data to the Governance Authority

**so that** I can automate the sharing of audit data with the Governance Authority based on the aggregation rules.

**Acceptance Criteria**

**Given** I am authenticated and authorised as Participant user with a role authorising auditing,

**When** I create aggregation rules by specifying:

- a link to an audit rule with a trigger condition,
- a group of selected usage contract data,
- the aggregation conditions, that group the selected usage contract data and summarise them (by calculating statistics like averages, percentiles or trends), based on shared attributes (e.i. by resource type), time windows.

**Then** the aggregation rules are stored and configured to automatically provide audit data for a specific audit rule to the Governance Authority.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-28888 - A Participant manages aggregation rules for sharing aggregated usage contract data to the Governance Authority](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-34634 - A Participant collects the aggregated usage contract data from the audit rules](Story-SIMPL-34634/README.md) (Story)

