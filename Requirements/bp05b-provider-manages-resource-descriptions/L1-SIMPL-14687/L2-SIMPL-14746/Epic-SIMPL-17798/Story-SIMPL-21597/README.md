<!--
key: SIMPL-21597
type: Story
summary: "[API] The Governance Authority notifies a Provider about an invalid schema"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-17798]
created: 2025-12-01
updated: 2026-12-01
-->

# SIMPL-21597 - [API] The Governance Authority notifies a Provider about an invalid schema

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14687](../../../README.md) (L1) › [SIMPL-14746](../../README.md) (L2) › [SIMPL-17798](../README.md) (Epic) › SIMPL-21597 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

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
| Given | I have received a new resource description or a new version of a resource description with an inactive schema from a Provider |
| When | it is checked if the schema of that resource description is active |
| and | schema status validation for the resource description or new version of a resource description has the result "invalid" |
| Then | a notification about an inactive schema error is sent to the Provider. |
|   |   |
| Scenario | The Governance Authority notifies a Provider about a different resource type of a new version of a resource description (Schema type validation - notification in negative case) |
| Given | I have received a new resource description or a new version of a resource description with an inactive schema from a Provider |
| When | it is checked if the schema of that resource description has the same resource type as the previous version |
| and  | schema type validation for the new version of the resource description has the result "invalid" |
| Then | a notification about a wrong resource type is sent to the Provider. |

### Technical details

A http response with a suitable error code and a meaningful error description is sufficient.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-17798 - The Governance Authority notifies a Provider about an invalid schema](../README.md) (Epic)

