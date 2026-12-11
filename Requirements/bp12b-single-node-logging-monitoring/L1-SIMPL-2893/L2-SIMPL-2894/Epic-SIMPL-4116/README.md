<!--
key: SIMPL-4116
type: Epic
summary: A Consumer collects metrics when data resources are transferred through their agent
status: Defined
priority: Medium
epic_name: A Consumer collects metrics when data resources are transferred through their agent
requirement_type: [Functional]
release: [Major Release Q2-2025]
parents: [SIMPL-2894]
children: [SIMPL-35986]
created: 2024-08-30
updated: 2026-12-03
-->

# SIMPL-4116 - A Consumer collects metrics when data resources are transferred through their agent

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2893](../../README.md) (L1) › [SIMPL-2894](../README.md) (L2) › SIMPL-4116 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Consumer collects metrics when data resources are transferred through their agent**

<!-- field: description -->
## Description

**As** a Simpl-Open Consumer,

**I want to** collect all the metrics and information generated when a data is transferred via my agent in context of data resources consumption,

**so that** I can monitor and analyse these saved metrics and information for the purpose of billing, audit, contract enforcement, policy enforcement, or regulations compliance.

**Acceptance Criteria:**

**Given** I am a Consumer consuming a data resource from a Provider,

**When** the data is transferred through my agent in the context of the consumption of that data resource,

**Then** Simpl-Open collects at least the following metrics and information for such transfer:

- Transferred data volume
- Transfer speed
- Latency
- Number of missed internet packets
- Type of data transferred
- Reason for transferring data\

The conditions for storing collected metrics are described in the epic SIMPL-4114.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2894 - A Consumer and Provider log metrics when data resources are transferred through their agent](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-35986 - Generation of metrics during a data transfer](Story-SIMPL-35986/README.md) (Story)

