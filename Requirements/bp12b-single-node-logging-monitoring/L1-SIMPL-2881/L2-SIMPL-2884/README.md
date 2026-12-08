<!--
key: SIMPL-2884
type: L2 Requirement
summary: A Consumer and Provider log metrics when infrastructure resources are consumed
status: In Progress
priority: Low
published: "Yes"
requirement_type: [Functional]
components: [Observability]
parents: [SIMPL-2881]
children: [SIMPL-4115, SIMPL-20414]
created: 2024-07-17
updated: 2026-12-01
-->

# SIMPL-2884 - A Consumer and Provider log metrics when infrastructure resources are consumed

> **Trace:** [BP12B · SIMPL-10777](../../README.md) (L0) › [SIMPL-2881](../README.md) (L1) › SIMPL-2884 (L2)
>
> **L2 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional**

<!-- field: description -->
## Description

Simpl-Open shall support a Provider and Consumer to automatically collect at least following metrics about the consumption of infrastructure resources:

- CPU usage
- Memory usage
- Disk usage
- Compute time
- Throughput
- Response time
- Availability
- Energy usage

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2881 - A Consumer and Provider log the consumption of infrastructure resources](../README.md) (L1 Requirement)

**Children**

- 🔗 [SIMPL-4115 - A Consumer collects metrics when they consume infrastructure resources](Epic-SIMPL-4115/README.md) (Epic)
- 🔗 [SIMPL-20414 - A Provider collects metrics when their infrastructure resources are consumed by a Consumer](Epic-SIMPL-20414/README.md) (Epic)

