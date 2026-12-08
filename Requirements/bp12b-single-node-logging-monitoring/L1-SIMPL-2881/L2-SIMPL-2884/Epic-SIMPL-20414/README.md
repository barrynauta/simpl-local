<!--
key: SIMPL-20414
type: Epic
summary: A Provider collects metrics when their infrastructure resources are consumed by a Consumer
status: In Progress
priority: Low
epic_name: A Provider collects metrics when their infrastructure resources are consumed by a Consumer
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
components: [Observability]
parents: [SIMPL-2884]
children: [SIMPL-28707]
created: 2025-11-06
updated: 2026-12-03
-->

# SIMPL-20414 - A Provider collects metrics when their infrastructure resources are consumed by a Consumer

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2881](../../README.md) (L1) › [SIMPL-2884](../README.md) (L2) › SIMPL-20414 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **A Provider collects metrics when their infrastructure resources are consumed by a Consumer**

<!-- field: description -->
## Description

**As** a Simpl-Open Provider,

**I want to** collect the metrics about the consumption of my infrastructure resources by a Consumer,

**so that** I can access the saved metrics and analyse the consumption of my infrastructure resources.

**Acceptance Criteria:**

**Given** I am a Provider, whose infrastructure resource is consumed by a Consumer,

**When** the infrastructure resources are provisioned to a Consumer,

**and** this resource is used by the Consumer,

**Then** Simpl-Open collects at least the following metrics from my consumed infrastructure resources:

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

- 🔗 [SIMPL-28707 - Provider’s agent ingests the metrics related to the Consumer consumption of the infrastructure resources](Story-SIMPL-28707/README.md) (Story)

