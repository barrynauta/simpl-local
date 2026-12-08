<!--
key: SIMPL-27206
type: Epic
summary: Data Provider withdraws and reactivates consent assertions
status: Defined
priority: Low
epic_name: Data Provider withdraws and reactivates consent assertions
requirement_type: [Functional]
parents: [SIMPL-27195]
children: [SIMPL-28591, SIMPL-28592, SIMPL-28599, SIMPL-29116]
created: 2026-05-06
updated: 2026-12-01
-->

# SIMPL-27206 - Data Provider withdraws and reactivates consent assertions

> **Trace:** [SA09 · SIMPL-26074](../../../README.md) (L0) › [SIMPL-26083](../../README.md) (L1) › [SIMPL-27195](../README.md) (L2) › SIMPL-27206 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Data Provider withdraws and reactivates consent assertions**

<!-- field: description -->
## Description

**As a**

Data Provider

**I want to**

withdraw or reactivate a consent assertion

**So that**

the consent status of assertions accurately reflects the current consent basis for the linked data resources and governs access control decisions for bound Consumers accordingly.

**Acceptance Criteria:**

1. **GIVEN** I am a Data Provider user with the appropriate roles\
    **WHEN** I withdraw a consent assertion\
    **THEN** the assertion status is set to WITHDRAWN
2. **GIVEN** I am a Data Provider user with the appropriate roles\
    **WHEN** I reactivate a previously withdrawn consent\
    **THEN** the assertion status is set to ACTIVE

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27195 - Data Provider withdraws and reactivates consent assertions](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-28591 - \[API\] Data Provider updates consent assertion status](Story-SIMPL-28591/README.md) (Story)
- 🔗 [SIMPL-28592 - \[API\] Data Provider returns consent assertion status](Story-SIMPL-28592/README.md) (Story)
- 🔗 [SIMPL-28599 - \[UI\] Data Provider updates consent assertion status from consent assertion details page](Story-SIMPL-28599/README.md) (Story)
- 🔗 [SIMPL-29116 - \[UI\] Data Provider updates consent assertion status from consent assertion list](Story-SIMPL-29116/README.md) (Story)

