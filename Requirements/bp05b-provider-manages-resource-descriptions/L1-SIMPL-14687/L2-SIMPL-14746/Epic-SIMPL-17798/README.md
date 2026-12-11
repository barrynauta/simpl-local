<!--
key: SIMPL-17798
type: Epic
summary: The Governance Authority notifies a Provider about an invalid schema
status: Defined
priority: Low
epic_name: The Governance Authority notifies a Provider about an invalid schema
requirement_type: [Functional]
parents: [SIMPL-14746]
children: [SIMPL-21597]
created: 2025-09-05
updated: 2026-12-01
-->

# SIMPL-17798 - The Governance Authority notifies a Provider about an invalid schema

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14687](../../README.md) (L1) › [SIMPL-14746](../README.md) (L2) › SIMPL-17798 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **The Governance Authority notifies a Provider about an invalid schema**

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As | Governance Authority |
| I want | to notify a Provider about an invalid schema of a new resource description or a new version of a resource description |
| so that | the Provider can correct the errors. |

### Acceptance criteria

| Scenario | The Governance Authority notifies a Provider about an inactive schema of a new resource description or a new version of a resource description (Schema status validation - notification in negative case) |
| --- | --- |
| Given | I have received a new resource description or a new version of a resource description with an inactive schema |
| When | it is checked if the schema of that resource description is active |
| and | schema status validation for the resource description or new version of a resource description has the result "invalid" |
| Then | a notification about an inactive schema error is sent to the Provider. |
|   |   |
| Scenario | The Governance Authority notifies a Provider about a different resource type of a new version of a resource description (Schema type validation - notification in negative case) |
| Given | I have received a new version of a resource description with resource type different to the resource type of the previous version |
| When | it is checked if the schema of that resource description has the same resource type as the previous version |
| and  | schema type validation for the new version of the resource description has the result "invalid" |
| Then | a notification about a wrong resource type is sent to the Provider. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14746 - The Governance Authority notifies a Provider about an inactive schema](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-21597 - \[API\] The Governance Authority notifies a Provider about an invalid schema](Story-SIMPL-21597/README.md) (Story)

