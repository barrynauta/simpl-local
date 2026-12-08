<!--
key: SIMPL-1789
type: L2 Requirement
summary: Integration with Cloud APIs through Crossplane
status: Defined
priority: Low
published: "Yes"
requirement_type: [Functional]
requirement_priority: Must
components: [Infrastructure Management]
parents: [SIMPL-1385]
created: 2024-07-03
updated: 2026-12-01
-->

# SIMPL-1789 - Integration with Cloud APIs through Crossplane

> **Trace:** [BP08 · SIMPL-10771](../../README.md) (L0) › [SIMPL-1385](../README.md) (L1) › SIMPL-1789 (L2)
>
> **L2 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional** · Requirement priority: **Must**

<!-- field: description -->
## Description

Simpl shall implement an integration mechanism with crossplane providers where:

- Infrastructure Providers and Consumers, and application providers can use crossplane providers to automate VM provisioning on supported clouds;
- Infrastructure Providers and Consumers, and application providers can schedule and scale VMs;
- Infrastructure Providers and Consumers, and application providers can handle VM lifecycles, from creation to decommissioning, with crossplane.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1385 - Mechanisms to configure and provision infrastructure resources](../README.md) (L1 Requirement)

