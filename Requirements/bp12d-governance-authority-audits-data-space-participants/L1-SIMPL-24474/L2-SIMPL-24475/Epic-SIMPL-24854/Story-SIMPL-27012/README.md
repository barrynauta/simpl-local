<!--
key: SIMPL-27012
type: Story
summary: A Participant creates aggregation rules for sharing aggregated logs and metrics to the Governance Authority
status: DevTeam PBI blocked
priority: Low
parents: [SIMPL-24854]
created: 2026-04-28
updated: 2026-12-02
-->

# SIMPL-27012 - A Participant creates aggregation rules for sharing aggregated logs and metrics to the Governance Authority

> **Trace:** [BP12D · SIMPL-10779](../../../../README.md) (L0) › [SIMPL-24474](../../../README.md) (L1) › [SIMPL-24475](../../README.md) (L2) › [SIMPL-24854](../README.md) (Epic) › SIMPL-27012 (Story)
>
> **Story** · 🟡 **In development**

<!-- field: description -->
## Description

**As a** Participant,

**I want to** automatically generate audit data and aggregations according to a supplied audit rule package,

**So that** the Simpl-Open environment produces the evidence required by the Governance Authority.

##### Acceptance Criteria

**AC1 — Generate aggregations**

**Given** a valid audit rule package is available to the Participant and contains supported aggregation instructions

**And** a specific evaluation period has been determined according to the package’s evaluation-period definition

**And** the Participant’s local source data has known expected aggregation results for that period

**When** the package is applied to that source data for the specified period

**Then** the required aggregations are generated automatically

**And** their values match the expected results for that period.

**AC2 — Produce traceable results**

**Given** an aggregation has completed

**When** the audit result is generated

**Then** it identifies the Participant, rule ID, rule version, and evaluation period

**And** contains the aggregation values and processing status

**And** conforms to the audit-result JSON Schema.

**AC3 — Reject malformed packages**

**Given** a malformed package

**When** the package is validated

**Then** it is rejected before execution

**And** the rejection reason is recorded.

**AC4 — Identify failed processing**

**Given** a required source cannot be read or aggregation processing fails

**When** processing is attempted

**Then** the failure is recorded

**And** no affected result is marked as successfully completed.

##### Technical Notes and Dependencies

- Implement package interpretation and aggregation processing using the Logstash-based approach described in the audit technical description and ADR.
- Malformed package could be: missing a mandatory field (like a rule identifier)
- Define the supported package format and instructions, and the audit-result JSON Schema.
- Use locally supplied packages and representative source data.
- Supported aggregation instructions must be interpreted and executed without requiring manually written processing code for each audit rule.
- Supported rule package format is defined here: \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24854 - A Participant creates aggregation rules for sharing aggregated logs and metrics to the Governance Authority](../README.md) (Epic)

