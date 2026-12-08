<!--
key: SIMPL-27203
type: Epic
summary: Data Provider creates a resource consent assertion
status: Defined
priority: Low
epic_name: Data Provider creates a resource consent assertion
requirement_type: [Functional]
parents: [SIMPL-27154]
children: [SIMPL-28589, SIMPL-28598, SIMPL-28808]
created: 2026-05-06
updated: 2026-12-01
-->

# SIMPL-27203 - Data Provider creates a resource consent assertion

> **Trace:** [SA09 · SIMPL-26074](../../../README.md) (L0) › [SIMPL-27082](../../README.md) (L1) › [SIMPL-27154](../README.md) (L2) › SIMPL-27203 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Data Provider creates a resource consent assertion**

<!-- field: description -->
## Description

**As a**

Data Provider

**I want to**

create a resource consent assertion providing its name, description, and metadata

**So that**

the assertion can be linked to a data resource description and its status can be used to enforce access control decisions for all Consumers

**Acceptance Criteria:**

1. **GIVEN** I am a Data Provider user with the appropriate roles\
    **WHEN** I create a consent assertion of type RESOURCE\
    **THEN** the assertion is saved with the provided attributes and metadata\
    **AND** its status is set to ACTIVE

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27154 - Data Provider creates resource consent assertions for shared data resources](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-28589 - \[API\] Data Provider creates a resource consent assertion](Story-SIMPL-28589/README.md) (Story)
- 🔗 [SIMPL-28598 - \[UI\] Data Provider creates a resource consent assertion](Story-SIMPL-28598/README.md) (Story)
- 🔗 [SIMPL-28808 - \[API\]\[IMPROVEMENT\] Simpl-Open user to retrieve participant details](Story-SIMPL-28808/README.md) (Story)

