<!--
key: SIMPL-24858
type: Epic
summary: The Governance Authority persists the audit data
status: In Progress
priority: Low
epic_name: The Governance Authority persists the audit data
requirement_type: [Functional]
parents: [SIMPL-24483]
children: [SIMPL-29436]
created: 2026-03-05
updated: 2026-12-03
-->

# SIMPL-24858 - The Governance Authority persists the audit data

> **Trace:** [BP12D · SIMPL-10779](../../../README.md) (L0) › [SIMPL-24477](../../README.md) (L1) › [SIMPL-24483](../README.md) (L2) › SIMPL-24858 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **The Governance Authority persists the audit data**

<!-- field: description -->
## Description

**As the** Governance Authority,

**I want to** automatically persist the audit data provided by the Participants in the audit repository, which has following characteristics:

- The audit data are stored in a common standard file format (e.g. JSON) with a storage solution adapted to the specific type of audit data;
- The audit repository is append-only;
- Information about the origin and exchange of the audit data is captured e.g. Participant information, audit rule, timing.

**so that** I can use the persisted audit data in dashboards, reports, alerts or specific audit controls.

**Acceptance Criteria:**

**Given** a Participant has collected the audit data,

**and** an existing aggregation rule specifies:

- a link to an audit rule with a trigger condition, when a specific event appear to start the rule,
- a group of selected audit data,
- the aggregation conditions, that group the selected audit data and summarise them (by calculating statistics like averages, percentiles or trends), based on shared attributes (e.i. by user, IP address, service name, or event type), time windows, or behavioral patterns;

**When** the audit data is generated based on the defined aggregation rule;

**Then** the audit data are persisted in the append-only audit repository,

**and** these are stored in a common standard file format (e.g. JSON) with a storage solution adapted to the specific type of audit data,

**and** the information about the origin and exchange of the audit data is captured e.g. Participant information, audit rule, timing,

**and** it is made available to the Governance Authority.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24483 - The Governance Authority persists audit data](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-29436 - The Governance Authority persists aggregated audit data received from Participant](Story-SIMPL-29436/README.md) (Story)

