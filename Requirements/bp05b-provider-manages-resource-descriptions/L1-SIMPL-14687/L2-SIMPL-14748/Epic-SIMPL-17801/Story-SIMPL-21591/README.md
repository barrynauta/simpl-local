<!--
key: SIMPL-21591
type: Story
summary: "[API] The Governance Authority notifies a Provider about syntax validation errors"
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
parents: [SIMPL-17801]
created: 2025-12-01
updated: 2026-12-01
-->

# SIMPL-21591 - [API] The Governance Authority notifies a Provider about syntax validation errors

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14687](../../../README.md) (L1) › [SIMPL-14748](../../README.md) (L2) › [SIMPL-17801](../README.md) (Epic) › SIMPL-21591 (Story)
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
| I want | to notify a Provider about invalid syntax of a new resource description or a new version of a resource description |
| So that | the Provider can correct the errors. |

### Acceptance criteria

*Note that syntax validation errors of policies are not part of this story*

| Scenario | The Governance Authority notifies a Provider about syntax validation errors (Syntax validation - negative case) |
| --- | --- |
| Given | I have received a new resource description or a new version of a resource description with invalid syntax |
| When | the syntax of the content of the resource description is automatically checked |
| Then | a notification about invalid syntax is sent to the Provider. |

### Technical details

A http response with a suitable error code and a meaningful error description is sufficient.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-17801 - The Governance Authority notifies a Provider about syntax validation errors](../README.md) (Epic)

