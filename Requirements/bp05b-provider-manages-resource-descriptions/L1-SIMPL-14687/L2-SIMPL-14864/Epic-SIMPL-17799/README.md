<!--
key: SIMPL-17799
type: Epic
summary: The Governance Authority checks the version number of a new version of a Resource description
status: Defined
priority: Low
epic_name: The Governance Authority checks the version number of a new version of a Resource description
requirement_type: [Functional]
parents: [SIMPL-14864]
children: [SIMPL-21596]
created: 2025-09-05
updated: 2026-12-01
-->

# SIMPL-17799 - The Governance Authority checks the version number of a new version of a Resource description

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14687](../../README.md) (L1) › [SIMPL-14864](../README.md) (L2) › SIMPL-17799 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **The Governance Authority checks the version number of a new version of a Resource description**

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As | Governance Authority |
| I want | to automatically check the version number of a new version of a resource description |
| so that | the published resource descriptions are consistent, reliable and compliant with pre-defined standards. |

### Acceptance criteria

| Scenario | The Governance Authority checks the version number of a new version of a resource description(Version number validation - positive case) |
| --- | --- |
| Given  | an algorithm to calculate and verify version numbers of resource description is defined by me, the Governance Authority |
| When | I, the Governance Authority, receive a new version of a resource description with a correct version number |
| and | the Provider is authorised with identity attributes to manage resource descriptions  |
| then | it is checked that the version number of the new version of a Resource description is correct based on the version numbering algorithm |
| and | version number validation for the new version of a Resource description has the result "valid". |
|   |   |
| Scenario | The Governance Authority checks the version number of a new version of a resource description(Version number validation - negative case) |
| Given  | an algorithm to calculate and verify version numbers of resource description is defined by me, the Governance Authority |
| When | I, the Governance Authority, receive a new version of a resource description with an incorrect version number |
| and | the Provider is authorised with identity attributes to manage resource descriptions  |
| then | it is checked that the version number of the new version of a Resource description is correct based on the version numbering algorithm |
| and | version number validation for the new version of a Resource description has the result "invalid". |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14864 - The Governance Authority validates the versioning of a new version of a Resource description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-21596 - \[API\] The Governance Authority checks the version number of a new version of a Resource description](Story-SIMPL-21596/README.md) (Story)

