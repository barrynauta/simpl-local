<!--
key: SIMPL-24869
type: Epic
summary: The Governance Authority stores audit alerts
status: In Progress
priority: Low
epic_name: The Governance Authority stores audit alerts
requirement_type: [Functional]
parents: [SIMPL-24486]
children: [SIMPL-29542]
created: 2026-03-05
updated: 2026-12-03
-->

# SIMPL-24869 - The Governance Authority stores audit alerts

> **Trace:** [BP12D · SIMPL-10779](../../../README.md) (L0) › [SIMPL-24482](../../README.md) (L1) › [SIMPL-24486](../README.md) (L2) › SIMPL-24869 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **The Governance Authority stores audit alerts**

<!-- field: description -->
## Description

**As** the Governance Authority,

**I want to** store generated audit alerts in the alert repository of the Simpl-Open agent when they occur,

**so that** I can monitor and address anomalies within the audit data, identify any risk of non-compliance within the Simpl-Open and initiate the necessary evaluation and corrective actions to maintain the organisational and legal measures

**and** control the access to specific stored alerts based on role-based access control.

**Acceptance Criteria:**

**Given** an audit alert is configured to occur based on the audit rules and conditions related to the Participant's audit data,

**When** the audit alert is triggered due to the detected anomaly in audit data,

**Then** Simpl-Open automatically stores this audit alert in the alert repository of the Simpl-Open agent when they occur.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24486 -  The Governance Authority stores audit alerts](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-29542 - The Governance Authority stores a generated audit alert](Story-SIMPL-29542/README.md) (Story)

