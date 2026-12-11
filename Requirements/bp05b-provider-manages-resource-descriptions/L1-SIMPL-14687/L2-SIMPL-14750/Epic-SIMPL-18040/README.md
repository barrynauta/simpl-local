<!--
key: SIMPL-18040
type: Epic
summary: The Governance Authority provides feedback to a Provider about semantic validation errors
status: Defined
priority: Low
epic_name: The Governance Authority provides feedback to a Provider about semantic validation errors
requirement_type: [Functional]
parents: [SIMPL-14750]
children: [SIMPL-21593]
created: 2025-09-09
updated: 2026-12-01
-->

# SIMPL-18040 - The Governance Authority provides feedback to a Provider about semantic validation errors

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14687](../../README.md) (L1) › [SIMPL-14750](../README.md) (L2) › SIMPL-18040 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **The Governance Authority provides feedback to a Provider about semantic validation errors**

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As | Governance Authority |
| I want | to provide feedback to a Provider about  invalid semantics of a new resource description or a new version of a resource description |
| so that | the Provider can correct the errors. |

### Acceptance criteria

| Scenario | The Governance Authority provides feedback to a Provider about semantic validation errors (Semantic validation - negative case) |
| --- | --- |
| Given | I receive a new resource description or a new version of a resource description with invalid semantics |
| When | the semantics of the content or the resource description is automatically checked |
| Then | a feedback about invalid semantics is sent to the Provider. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14750 - The Governance Authority provides feedback to a Provider about semantic validation errors](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-21593 - \[API\] The Governance Authority notifies a Provider about semantic validation errors](Story-SIMPL-21593/README.md) (Story)

