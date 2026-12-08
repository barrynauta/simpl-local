<!--
key: SIMPL-2894
type: L2 Requirement
summary: A Consumer and Provider log metrics when data resources are transferred through their agent
status: In Progress
priority: Low
published: "Yes"
requirement_type: [Functional]
components: [Observability]
parents: [SIMPL-2893]
children: [SIMPL-4116, SIMPL-20889]
created: 2024-07-17
updated: 2026-12-01
-->

# SIMPL-2894 - A Consumer and Provider log metrics when data resources are transferred through their agent

> **Trace:** [BP12B · SIMPL-10777](../../README.md) (L0) › [SIMPL-2893](../README.md) (L1) › SIMPL-2894 (L2)
>
> **L2 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional**

<!-- field: description -->
## Description

Simpl-Open shall support a Consumer and a Provider to automatically collect at least following metrics and information for all incoming and outgoing data transfers through their agent:

- Transferred data volume
- Transfer speeds
- Latency
- Number of missed internet packets
- Type of data transferred
- Reason for transferring data

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2893 -  A Consumer and Provider log the consumption of data and application resources](../README.md) (L1 Requirement)

**Children**

- 🔗 [SIMPL-4116 - A Consumer collects metrics when data resources are transferred through their agent](Epic-SIMPL-4116/README.md) (Epic)
- 🔗 [SIMPL-20889 - A Provider collects metrics when data resources are transferred through their agent](Epic-SIMPL-20889/README.md) (Epic)

