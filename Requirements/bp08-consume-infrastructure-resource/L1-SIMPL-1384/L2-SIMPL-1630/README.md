<!--
key: SIMPL-1630
type: L2 Requirement
summary: Cross-Platform Service Management
status: In Progress
priority: Low
published: "Yes"
requirement_type: [Functional]
requirement_priority: Must
components: [Infrastructure Management]
parents: [SIMPL-1384]
children: [SIMPL-2111, SIMPL-2112, SIMPL-31860]
created: 2024-07-03
updated: 2026-12-01
-->

# SIMPL-1630 - Cross-Platform Service Management

> **Trace:** [BP08 · SIMPL-10771](../../README.md) (L0) › [SIMPL-1384](../README.md) (L1) › SIMPL-1630 (L2)
>
> **L2 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional** · Requirement priority: **Must**

<!-- field: description -->
## Description

Simpl shall include a service lifecycle management layer through a User Interface that has the following capabilities:

- Infrastructure Consumers can deploy services seamlessly across cloud and edge platforms.
- Infrastructure Consumers manually scale services up or down based on demand.
- Infrastructure Consumers update services to integrate new features or patches.
- Infrastructure Consumers to decommission services when they are no longer needed.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1384 - Orchestration across multiple cloud and edge service providers](../README.md) (L1 Requirement)

**Children**

- 🔗 [SIMPL-2111 - Infrastructure Provider provides instructions to the Consumer for updating provisioned infrastructure resources](Epic-SIMPL-2111/README.md) (Epic)
- 🔗 [SIMPL-2112 - Allow Service Decommissioning](Epic-SIMPL-2112/README.md) (Epic)
- 🔗 [SIMPL-31860 - A Provider performs the decommissioning actions for infrastructure resources that are decommissioned manually](Epic-SIMPL-31860/README.md) (Epic)

