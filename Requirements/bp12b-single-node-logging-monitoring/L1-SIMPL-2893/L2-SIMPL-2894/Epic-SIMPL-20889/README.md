<!--
key: SIMPL-20889
type: Epic
summary: A Provider collects metrics when data resources are transferred through their agent
status: In Progress
priority: Low
epic_name: A Provider collects metrics when data resources are transferred through their agent
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
components: [Observability]
parents: [SIMPL-2894]
created: 2025-11-17
updated: 2026-12-03
-->

# SIMPL-20889 - A Provider collects metrics when data resources are transferred through their agent

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2893](../../README.md) (L1) › [SIMPL-2894](../README.md) (L2) › SIMPL-20889 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **A Provider collects metrics when data resources are transferred through their agent**

<!-- field: description -->
## Description

**As** a Simpl-Open Provider,

**I want to** collect all the metrics and information generated when a data is transferred via my agent in context of data resources consumption,

**so that** I can monitor and analyse these saved metrics and information for the purpose of billing, auditing, contract enforcement, policy enforcement, or regulatory compliance.

**Acceptance Criteria:**

**Given** I am Provider whose data resource is consumed,

**When** the data is transferred through my agent in the context of the consumption of that data resources,

**Then** Simpl-Open collects at least the following metrics and information for such transfer:

- Transferred data volume
- Transfer speed
- Latency
- Number of missed internet packets
- Type of data transferred
- Reason for transferring data

The conditions for storing collected metrics are described in the epic SIMPL-4114.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2894 - A Consumer and Provider log metrics when data resources are transferred through their agent](../README.md) (L2 Requirement)

