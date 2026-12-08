<!--
key: SIMPL-982
type: Epic
summary: The Governance Authority checks the syntax of a new Resource description or a new version of a Resource Description
status: Defined
priority: Low
epic_name: The Governance Authority checks the syntax of a new Resource description or a new version of a Resource Description
requirement_type: [Functional]
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-14747]
children: [SIMPL-488]
created: 2024-06-18
updated: 2026-12-01
-->

# SIMPL-982 - The Governance Authority checks the syntax of a new Resource description or a new version of a Resource Description

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14687](../../README.md) (L1) › [SIMPL-14747](../README.md) (L2) › SIMPL-982 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **The Governance Authority checks the syntax of a new Resource description or a new version of a Resource Description**

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As | Governance Authority |
| I want | to automatically check the syntax of a new resource description or a new version of a resource description  |
| So that | the published resource descriptions are consistent, reliable and compliant with pre-defined standards. |

### Acceptance criteria

| Scenario | The Governance Authority checks the syntax of a new Resource description or a new version of a Resource Description with valid syntax (Syntax validation - positive case) |
| --- | --- |
| When | I, the Governance Authority, receive a new resource description or a new version of a resource description with valid syntax |
| and | the Provider is authorised with the identity attributes to manage resource descriptions  |
| then | the syntax of the content of the resource description is automatically checked |
| and | the syntax validation for the resource description or new version of the resource description has the result "valid". |
|   |   |
| Scenario | The Governance Authority checks the syntax of a new Resource description or a new version of a Resource Description with invalid syntax (Syntax validation - negative case) |
| When | I, the Governance Authority, receive a new resource description or a new version of a resource description with invalid syntax |
| and | the Provider is authorised with the identity attributes to manage resource descriptions  |
| then | the syntax of the content of the resource description is automatically checked |
| and | the syntax validation for the resource description or new version of the resource description has the result "invalid". |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14747 - The Governance Authority validates the syntax of a new Resource description or a new version of a Resource Description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-488 - Syntax Validation Engine](Story-SIMPL-488/README.md) (Story)

