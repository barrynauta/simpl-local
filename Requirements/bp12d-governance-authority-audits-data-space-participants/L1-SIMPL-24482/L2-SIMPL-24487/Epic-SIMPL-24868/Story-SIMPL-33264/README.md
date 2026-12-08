<!--
key: SIMPL-33264
type: Story
summary: The Governance Authority generates and sends audit alerts
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "No"
components: [Observability]
parents: [SIMPL-24868]
created: 2026-09-14
updated: 2026-12-01
-->

# SIMPL-33264 - The Governance Authority generates and sends audit alerts

> **Trace:** [BP12D · SIMPL-10779](../../../../README.md) (L0) › [SIMPL-24482](../../../README.md) (L1) › [SIMPL-24487](../../README.md) (L2) › [SIMPL-24868](../README.md) (Epic) › SIMPL-33264 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** automatically notify configured recipients when an existing audit alert rule is triggered,

**So that** the responsible recipients are informed of audit findings requiring attention.

##### Acceptance Criteria

AC1

**Given** an enabled audit alert rule with a configured recipient

**And** stored audit data satisfies its condition

**When** the scheduled alert evaluation is performed

**Then** an alert for this rule is triggered

**And** a notification is sent to the configured recipients

**And** the notification identifies the alert rule and triggering audit context.

AC2

**Given** an enabled audit alert rule with a configured recipient

**And** stored audit data does not satisfy its condition

**When** the scheduled alert evaluation is performed

**Then** no alert for this rule is triggered

**And** no notification is sent to the configured recipients

##### Technical Notes and Dependencies

- Reuse existing alert evaluation and notification functionality.
- Requires configured audit alert rules, stored audit data, a notification connector, and a test recipient.
- Rule creation and configuration are covered under SIMPL-24873 and SIMPL-24870.
- Alert persistence is covered separately under SIMPL-24869.
- How to create alerts: [https://code.europa.eu/simpl/simpl-open/administration/observability/logging/eck-monitoring/eck-monitoring-chart/-/blob/main/documents/Simpl-Open-Monitoring-ELK-Administrators.md?ref_type=heads#logstash-processing](https://code.europa.eu/simpl/simpl-open/administration/observability/logging/eck-monitoring/eck-monitoring-chart/-/blob/main/documents/Simpl-Open-Monitoring-ELK-Administrators.md?ref_type=heads#sending-to-Apprise)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24868 - The Governance Authority generates and sends audit alerts ](../README.md) (Epic)

