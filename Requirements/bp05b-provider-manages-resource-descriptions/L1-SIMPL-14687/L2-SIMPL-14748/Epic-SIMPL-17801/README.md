<!--
key: SIMPL-17801
type: Epic
summary: The Governance Authority notifies a Provider about syntax validation errors
status: Defined
priority: Low
epic_name: The Governance Authority notifies a Provider about syntax validation errors
requirement_type: [Functional]
parents: [SIMPL-14748]
children: [SIMPL-21591]
created: 2025-09-05
updated: 2026-12-01
-->

# SIMPL-17801 - The Governance Authority notifies a Provider about syntax validation errors

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14687](../../README.md) (L1) › [SIMPL-14748](../README.md) (L2) › SIMPL-17801 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **The Governance Authority notifies a Provider about syntax validation errors**

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As | Governance Authority |
| I want | to notify a Provider about invalid syntax of a new resource description or a new version of a resource description |
| so that | the Provider can correct the errors. |

### Acceptance criteria

| Scenario | The Governance Authority notifies a Provider about syntax validation errors (Syntax validation - negative case) |
| --- | --- |
| Given | I have received a new resource description or a new version of a resource description with invalid syntax |
| When | the syntax of the content of the resource description is automatically checked |
| Then | a notification about invalid syntax is sent to the Provider. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14748 - The Governance Authority provides feedback to a Provider about syntax validation errors](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-21591 - \[API\] The Governance Authority notifies a Provider about syntax validation errors](Story-SIMPL-21591/README.md) (Story)

