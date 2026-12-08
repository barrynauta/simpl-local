<!--
key: SIMPL-889
type: Epic
summary: The Governance Authority checks the semantics of a new Resource description or a new version of a Resource Description
status: Defined
priority: Low
epic_name: The Governance Authority checks the semantics of a new Resource description or a new version of a Resource Description
requirement_type: [Functional]
release: [Minor Release Q3-2024]
parents: [SIMPL-14749]
children: [SIMPL-490, SIMPL-491]
created: 2024-06-17
updated: 2026-12-01
-->

# SIMPL-889 - The Governance Authority checks the semantics of a new Resource description or a new version of a Resource Description

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14687](../../README.md) (L1) › [SIMPL-14749](../README.md) (L2) › SIMPL-889 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **The Governance Authority checks the semantics of a new Resource description or a new version of a Resource Description**

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As | Governance Authority |
| I want | to check the semantics of a new resource description or a new version of a resource description |
| so that | the published resource descriptions are consistent, reliable and compliant with pre-defined standards. |

### Acceptance criteria

| Scenario | The Governance Authority checks the semantics of a new Resource description or a new version of a Resource Description with valid semantics (Semantic validation - positive case) |
| --- | --- |
| When | I, the Governance Authority, receive a new resource description or a new version of a resource description with valid semantics |
| and | the Provider is authorised with the identity attributes to manage resource descriptions  |
| Then | the semantics of the content or the resource description is automatically checked |
| and | the semantic validation for the resource description or new version of a resource description has the result "valid". |
|   |   |
| Scenario | The Governance Authority checks the semantics of a new Resource description or a new version of a Resource Description with invalid semantics (Semantic validation - negative case) |
| When | I, the Governance Authority, receive a new resource description or a new version of a resource description with invalid semantics |
| and | the Provider is authorised with the identity attributes to manage resource descriptions  |
| Then | the semantics of the content or the resource description is automatically checked |
| and | the semantic validation for the resource description or new version of a resource description has the result "invalid". |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14749 - The Governance Authority validates the semantics of a new Resource description or a new version of a Resource Description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-490 - Semantic Validation Engine](Story-SIMPL-490/README.md) (Story)
- 🔗 [SIMPL-491 - Semantic Validation of Self-Description](Story-SIMPL-491/README.md) (Story)

