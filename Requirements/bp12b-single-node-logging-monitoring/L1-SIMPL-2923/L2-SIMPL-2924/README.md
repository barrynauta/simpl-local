<!--
key: SIMPL-2924
type: L2 Requirement
summary: A Participant performs a health check on the application components of their Simpl-Open agent
status: Defined
priority: Low
published: "Yes"
requirement_type: [Functional]
components: [Observability]
parents: [SIMPL-2923]
children: [SIMPL-20372]
created: 2024-07-17
updated: 2026-12-01
-->

# SIMPL-2924 - A Participant performs a health check on the application components of their Simpl-Open agent

> **Trace:** [BP12B · SIMPL-10777](../../README.md) (L0) › [SIMPL-2923](../README.md) (L1) › SIMPL-2924 (L2)
>
> **L2 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional**

<!-- field: description -->
## Description

Simpl-Open shall allow a Participant to perform a health check on the application components of their Simpl-Open agent which returns an "OK" or "NOK" answer via API.

This health check can be used to show a visual healthy/unhealthy indicator for a specific application component:

- In monitoring dashboards.
- To generate alerts.
- Retrieve the health check result and use it in an external reporting system.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2923 - A Participant checks the health of the application components of their Simpl-Open agent](../README.md) (L1 Requirement)

**Children**

- 🔗 [SIMPL-20372 - A Participant checks the health of the application components of their Simpl-Open agent](Epic-SIMPL-20372/README.md) (Epic)

