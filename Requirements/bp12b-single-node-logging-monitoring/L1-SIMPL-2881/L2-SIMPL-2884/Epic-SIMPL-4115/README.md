<!--
key: SIMPL-4115
type: Epic
summary: "A Consumer collects metrics when they consume infrastructure resources"
status: In Progress
priority: Medium
epic_name: "A Consumer collects metrics when they consume infrastructure resources"
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
components: [Observability]
parents: [SIMPL-2884]
children: [SIMPL-11284]
created: 2024-08-30
updated: 2026-12-03
-->

# SIMPL-4115 - A Consumer collects metrics when they consume infrastructure resources

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2881](../../README.md) (L1) › [SIMPL-2884](../README.md) (L2) › SIMPL-4115 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **A Consumer collects metrics when they consume infrastructure resources**

<!-- field: description -->
## Description

**As** a Simpl-Open Consumer,

**I want to** collect the metrics about my consumption of infrastructure resources,

**so that** I can access the saved metrics and analyse the infrastructure consumption.

**Acceptance Criteria:**

**Given** I am authenticated and authorised as Simpl-Open Consumer,

**When** I consume infrastructure resources,

**Then** Simpl-Open collects at least the following metrics from the consumed infrastructure resources:

- CPU usage
- Memory usage
- Disk usage
- Compute time
- Throughput
- Response time
- Availability

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2884 - A Consumer and Provider log metrics when infrastructure resources are consumed](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-11284 - Consumer monitors infrastructure consumption of its data/infra provider](Story-SIMPL-11284/README.md) (Story)

