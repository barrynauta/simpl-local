<!--
key: SIMPL-29882
type: Story
summary: The Governance Authority creates and configures audit alerts for standard audits
status: DevTeam PBI In Progress
priority: Low
parents: [SIMPL-24873]
created: 2026-07-06
updated: 2026-12-02
-->

# SIMPL-29882 - The Governance Authority creates and configures audit alerts for standard audits

> **Trace:** [BP12D · SIMPL-10779](../../../../README.md) (L0) › [SIMPL-24482](../../../README.md) (L1) › [SIMPL-24484](../../README.md) (L2) › [SIMPL-24873](../README.md) (Epic) › SIMPL-29882 (Story)
>
> **Story** · 🟡 **In development**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** create and configure alert rules against stored audit data,

**So that** conditions requiring attention are defined for standard audits.

##### Acceptance Criteria

**AC1 — Create an audit alert rule**

**Given** an authorised GA user and available audit data

**When** the user creates an alert rule with an audit-data filter, condition, evaluation interval, and recipient

**Then** the rule is saved with those configured values.

**AC2 — Update an audit alert rule**

**Given** a saved audit alert rule

**When** an authorised GA user updates its configuration

**Then** the updated values are saved

**And** are displayed when the rule is reopened.

##### Technical Notes and Dependencies

- Reuse existing Kibana alert-rule configuration functionality.
- Requires the GA audit data view, existing authorisation configuration, and notification connector.
- Alert evaluation and notification delivery are covered separately under SIMPL-24868.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24873 - The Governance Authority creates and configures audit alerts for standard audits](../README.md) (Epic)

