<!--
key: SIMPL-17332
type: Epic
summary: The Governance Authority checks the schema of a new resource description or a new version of a resource description
status: Defined
priority: Low
epic_name: The Governance Authority checks the schema of a new resource description or a new version of a resource description
requirement_type: [Functional]
business_process: [5_A_provider_adds_a_new_Resource_to_Dataspace]
parents: [SIMPL-14689]
children: [SIMPL-21592]
created: 2025-08-21
updated: 2026-12-01
-->

# SIMPL-17332 - The Governance Authority checks the schema of a new resource description or a new version of a resource description

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14687](../../README.md) (L1) › [SIMPL-14689](../README.md) (L2) › SIMPL-17332 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **5_A_provider_adds_a_new_Resource_to_Dataspace**
>
> Epic Name: **The Governance Authority checks the schema of a new resource description or a new version of a resource description**

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As | Governance Authority |
| I want | to automatically check the schema of a new resource description or new version of a resource description |
| So that | the published resource descriptions are consistent, reliable and compliant with pre-defined standards. |

### Acceptance criteria

| Scenario | The Governance Authority checks that the schema is active for a new resource description or a new version of a resource description with an active schema (Schema status validation - positive case) |
| --- | --- |
| When | I receive a new resource description or a new version of a resource description with an active schema |
| and | the Provider is authorised with identity attributes to manage resource descriptions  |
| then | it is checked that the schema of that resource description is active |
| and | schema status validation for the resource description or new version of a resource description has the result "valid". |
|   |   |
| Scenario | The Governance Authority checks that the schema is active for a new resource description or a new version of a resource description with an inactive schema (Schema status validation - negative case) |
| When | I receive a new resource description or a new version of a resource description with an inactive schema |
| and | the Provider is authorised with identity attributes to manage resource descriptions  |
| then | it is checked that the schema of that resource description is active |
| and | schema status validation for the resource description or new version of a resource description has the result "invalid". |
|   |   |
| Scenario | The Governance Authority checks that the schema of a new version of a resource description is of the same resource type as for the previous version for a new version of a resource description with the same schema as the previous version (Schema type validation - positive case) |
| When | I receive a new version of a resource description with the same resource type as the previous version |
| and | the Provider is authorised with identity attributes to manage resource descriptions  |
| then | it is checked that the schema of that resource description has the same resource type as the previous version |
| and | schema type validation for the new version of the resource description has the result "valid". |
|   |   |
| Scenario | The Governance Authority checks that the schema of a new version of a resource description is of the same resource type as for the previous version for a new version of a resource description with a different schema as the previous version (Schema type validation - negative case) |
| When | I receive a new version of a resource description with a different resource type as the previous version |
| and | the Provider is authorised with identity attributes to manage resource descriptions  |
| then | it is checked that the schema of that resource description has the same resource type as the previous version |
| and | schema type validation for the new version of the resource description has the result "invalid". |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14689 - The Governance Authority validates the schema of a new Resource description or a new version of a Resource Description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-21592 - \[API\] The Governance Authority checks the schema of a new resource description or a new version of a resource description](Story-SIMPL-21592/README.md) (Story)

