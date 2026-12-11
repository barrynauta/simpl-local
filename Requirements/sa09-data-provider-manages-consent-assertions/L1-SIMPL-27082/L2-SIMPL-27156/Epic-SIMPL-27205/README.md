<!--
key: SIMPL-27205
type: Epic
summary: Data Provider consults and updates consent assertions
status: Defined
priority: Low
epic_name: Data Provider consults and updates consent assertions
requirement_type: [Functional]
parents: [SIMPL-27156]
children: [SIMPL-28593, SIMPL-28594, SIMPL-28595, SIMPL-28600, SIMPL-28601, SIMPL-28602, SIMPL-29955, SIMPL-30219]
created: 2026-05-06
updated: 2026-12-01
-->

# SIMPL-27205 - Data Provider consults and updates consent assertions

> **Trace:** [SA09 · SIMPL-26074](../../../README.md) (L0) › [SIMPL-27082](../../README.md) (L1) › [SIMPL-27156](../README.md) (L2) › SIMPL-27205 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Data Provider consults and updates consent assertions**

<!-- field: description -->
## Description

**As a**

Data Provider

**I want to**

search, list, and view the details of existing consent assertions, and update their attributes and metadata

**So that**

I can maintain an accurate and up-to-date representation of my consent assertions within the platform.

**Acceptance Criteria:**

1. **GIVEN** I am a Data Provider user with the appropriate roles\
    **WHEN** I request the list of consent assertions, optionally filtering by type, status, or metadata\
    **THEN** the platform returns a paginated list of consent assertions matching the specified criteria
2. **GIVEN** I am a Data Provider user with the appropriate roles\
    **WHEN** I request the details of a specific consent assertion\
    **THEN** the platform returns the full details of the assertion, including its attributes and metadata
3. **GIVEN** I am a Data Provider user with the appropriate roles\
    **WHEN** I update the attributes or metadata of an existing consent assertion\
    **THEN** the assertion is updated with the provided values\
    **AND** the updated representation is immediately available within the platform

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27156 - Data Provider consults and updates existing consent assertions](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-28593 - \[API\] Data provider updates consent assertion](Story-SIMPL-28593/README.md) (Story)
- 🔗 [SIMPL-28594 - \[API\] Data Provider lists and filters consent assertions](Story-SIMPL-28594/README.md) (Story)
- 🔗 [SIMPL-28595 - \[API\] Data provider retrieve the details of a consent assertion](Story-SIMPL-28595/README.md) (Story)
- 🔗 [SIMPL-28600 - \[UI\] Data Provider updates consent assertion](Story-SIMPL-28600/README.md) (Story)
- 🔗 [SIMPL-28601 - \[UI\] Data Provider lists and filters consent assertions](Story-SIMPL-28601/README.md) (Story)
- 🔗 [SIMPL-28602 - \[UI\] Data provider shows the details of a consent assertion](Story-SIMPL-28602/README.md) (Story)
- 🔗 [SIMPL-29955 - \[API\]\[IMPROVEMENT\] Data provider configures the maximum amount of metadata key-value pairs for a consent assertion](Story-SIMPL-29955/README.md) (Story)
- 🔗 [SIMPL-30219 - \[UI\]\[IMPROVEMENT\] Add creation date and update date to consent assertion list](Story-SIMPL-30219/README.md) (Story)

