<!--
key: SIMPL-24854
type: Epic
summary: A Participant creates aggregation rules for sharing aggregated logs and metrics to the Governance Authority
status: In Progress
priority: Low
epic_name: A Participant creates aggregation rules for sharing aggregated logs and metrics to the Governance Authority
requirement_type: [Functional]
parents: [SIMPL-24475]
children: [SIMPL-27012]
created: 2026-03-05
updated: 2026-12-03
-->

# SIMPL-24854 - A Participant creates aggregation rules for sharing aggregated logs and metrics to the Governance Authority

> **Trace:** [BP12D · SIMPL-10779](../../../README.md) (L0) › [SIMPL-24474](../../README.md) (L1) › [SIMPL-24475](../README.md) (L2) › SIMPL-24854 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant creates aggregation rules for sharing aggregated logs and metrics to the Governance Authority**

<!-- field: description -->
## Description

**As a** Participant,

**I want to** create aggregation rules for providing audit logs and metrics to the Governance Authority;

**so that** I can automate the sharing of audit logs with the Governance Authority based on the aggregation rules.

**Acceptance Criteria**

**Given** I am authenticated and authorised as Participant user,

**When** I create aggregation rules by specifying:

- a link to an audit rule with a trigger condition, when a specific event appear to start the rule,
- a group of selected logs or metrics,
- the aggregation conditions, that group the selected logs or metrics and summarise them (by \*\* calculating statistics like averages, percentiles or trends), based on shared attributes (e.i. by user, IP address, service name, or event type), time windows, or behavioral patterns;

**Then** the aggregation rules are stored and configured to automatically provide audit data for a specific audit rule to the Governance Authority.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24475 - A Participant manages aggregation rules for sharing aggregated logs and metrics to the Governance Authority](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-27012 - A Participant creates aggregation rules for sharing aggregated logs and metrics to the Governance Authority](Story-SIMPL-27012/README.md) (Story)

