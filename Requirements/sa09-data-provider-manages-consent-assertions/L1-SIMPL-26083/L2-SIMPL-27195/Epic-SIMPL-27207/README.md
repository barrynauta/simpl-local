<!--
key: SIMPL-27207
type: Epic
summary: Data Provider notifies Consumers upon consent assertion status change
status: In Progress
priority: Low
epic_name: Data Provider notifies Consumers upon consent assertion status change
requirement_type: [Functional]
parents: [SIMPL-27195]
created: 2026-05-06
updated: 2026-12-01
-->

# SIMPL-27207 - Data Provider notifies Consumers upon consent assertion status change

> **Trace:** [SA09 · SIMPL-26074](../../../README.md) (L0) › [SIMPL-26083](../../README.md) (L1) › [SIMPL-27195](../README.md) (L2) › SIMPL-27207 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Data Provider notifies Consumers upon consent assertion status change**

<!-- field: description -->
## Description

**As a**

Data Provider

**I want to**

ensure that all Consumers bound to a consent assertion are notified whenever its status changes

**So that**

Consumers can promptly act on the updated consent status of the data resource.

**Acceptance Criteria:**

1. **GIVEN** a consent assertion has been withdrawn\
    **WHEN** the status change is processed by the platform\
    **THEN** all bound Consumers are notified that the data resource is no longer available for consumption
2. **GIVEN** a consent assertion has been reactivated\
    **WHEN** the status change is processed by the platform\
    **THEN** all bound Consumers are notified that the data resource is available for ingestion

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27195 - Data Provider withdraws and reactivates consent assertions](../README.md) (L2 Requirement)

