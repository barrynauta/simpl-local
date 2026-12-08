<!--
key: SIMPL-21593
type: Story
summary: "[API] The Governance Authority notifies a Provider about semantic validation errors"
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
parents: [SIMPL-18040]
created: 2025-12-01
updated: 2026-12-01
-->

# SIMPL-21593 - [API] The Governance Authority notifies a Provider about semantic validation errors

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14687](../../../README.md) (L1) › [SIMPL-14750](../../README.md) (L2) › [SIMPL-18040](../README.md) (Epic) › SIMPL-21593 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As | Governance Authority |
| I want | to notify a Provider about  invalid semantics of a new resource description or a new version of a resource description |
| so that | the Provider can correct the errors. |

### Acceptance criteria

*Note that notifications about invalid policies are not part of this story*

| Scenario | The Governance Authority notifies a Provider about semantic validation errors (Semantic validation - negative case) |
| --- | --- |
| Given | I receive a new resource description or a new version of a resource description with invalid semantics |
| When | the semantics of the content or the resource description is automatically checked |
| Then | a notification about invalid semantics is sent to the Provider. |

### Technical details

A http response with a suitable error code and a meaningful error description is sufficient.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-18040 - The Governance Authority provides feedback to a Provider about semantic validation errors](../README.md) (Epic)

