<!--
key: SIMPL-17800
type: Epic
summary: The Governance Authority notifies a Provider about a wrong version number of a new version of a Resource description
status: Defined
priority: Low
epic_name: The Governance Authority notifies a Provider about a wrong version number of a new version of a Resource description
requirement_type: [Functional]
parents: [SIMPL-14865]
children: [SIMPL-21594]
created: 2025-09-05
updated: 2026-12-01
-->

# SIMPL-17800 - The Governance Authority notifies a Provider about a wrong version number of a new version of a Resource description

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14687](../../README.md) (L1) › [SIMPL-14865](../README.md) (L2) › SIMPL-17800 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **The Governance Authority notifies a Provider about a wrong version number of a new version of a Resource description**

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As | Governance Authority |
| I want | to notify Providers about a wrong version number of a new version of a resource description |
| so that | the Provider can correct the error. |

### Acceptance criteria

| | |
| --- | --- |
| Given | an algorithm to calculate and verify version numbers of resource description is defined by me, the Governance Authority |
| and | I have received a new resource description or a new version of a resource description with an incorrect version number |
| When | it is checked that the version number of the new version of a Resource description is correct based on the version numbering algorithm |
| and | version number validation for the new version of a Resource description has the result "invalid". |
| Then | a notification about an version numbering error is sent to the Provider. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14865 - The Governance Authority notifies a Provider about wrong versioning of new versions of a Resource description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-21594 - \[API\] The Governance Authority notifies a Provider about a wrong version number of a new version of a Resource description](Story-SIMPL-21594/README.md) (Story)

