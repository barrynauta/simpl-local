<!--
key: SIMPL-21592
type: Story
summary: "[API] The Governance Authority checks the schema of a new resource description or a new version of a resource description"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-17332]
created: 2025-12-01
updated: 2026-12-01
-->

# SIMPL-21592 - [API] The Governance Authority checks the schema of a new resource description or a new version of a resource description

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14687](../../../README.md) (L1) › [SIMPL-14689](../../README.md) (L2) › [SIMPL-17332](../README.md) (Epic) › SIMPL-21592 (Story)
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
| I want | to automatically check the schema of a new resource description or new version of a resource description |
| So that | the published resource descriptions are consistent, reliable and compliant with pre-defined standards. |

### Acceptance criteria

scenarios to check for both - new resource description and new version of a resource description

- 201 - valid/invalid
- 422 - Schema errors
  - Schema validation:
    - "Schema error: payload must include 'dct:schemaName' in credentialSubject.dct:conformsTo"
    - "Schema error: no published schema found for name: ..."
    - "Schema error: ..." plus SHACL validation report
    - "Schema error: unknown"
  - Ontology validation:
    - "Inference model validation error..."
    - "Domain validation error: ... Expected domain: ..."
- 400 - Syntax / Parsing Error
- 403 - Unauthorized
- 500 - Internal Server Error

| Scenario | The Governance Authority checks that the schema for a new resource description or a new version of a resource description with an active schema (Schema status validation - positive case) |
| --- | --- |
| Given | the Provider is authorised with identity attributes to manage resource descriptions |
| When | I receive a new resource description or a new version of a resource description with an active schema |
| and | schema validation is done |
| Then | Simpl-Open should return with the positive publishing result with the code "201" |
| and | the new resource description or the new version of the resource description is created |
|   |   |
| Scenario | The Governance Authority checks that the schema for a new resource description or a new version of a resource description with an inactive schema (Schema status validation - negative case) |
| Given | the Provider is authorised with identity attributes to manage resource descriptions  |
| When | I receive a new resource description or a new version of a resource description with an inactive schema |
| and | schema validation is done |
| Then | Simpl-Open should return the verification results and the details together with error code "422" |
| and | no new resource description or new version of the resource description is created |
|   |   |
| Scenario |  The Governance Authority checks that the schema for a new resource description or a new version of a resource description but the Provider is unauthorised (Schema status validation - negative case)  |
| Given | the Provider is not authorised with identity attributes to manage resource descriptions  |
| When | I receive a new resource description or a new version of a resource description |
| Then | Simpl-Open should return with error code 403 to indicate the operation is not authorized |
| and | no new resource description or new version of the resource description is created |
|   |   |
| Scenario | **The Governance Authority checks the schema for a new resource description or a new version of a resource description with an invalid JSON syntax (Schema status validation - negative case)**  |
| Given | the Provider is authorised with identity attributes to manage resource descriptions  |
| When | I receive a new resource description or a new version of a resource description |
| and | the payload has invalid JSON syntax |
| `Then` | `Simpl-Open should return with HTTP statu 400 Bad Request to indicate the syntax or parsing error` |
| and | no new resource description or new version of the resource description is created |
|   |   |
| Scenario | **The Governance Authority checks the schema for a new resource description or a new version of a resource description and an unexpected failure happens during creation (Schema status validation - negative case)**  |
| Given | the Provider is authorised with identity attributes to manage resource descriptions  |
| When | I receive a new resource description or a new version of a resource description with an active schema |
| and | An unexpected internal server error occurs during processing |
| Then | Simpl-Open should return with  HTTP status `500 Internal Server Error` |
| and | no resource description or a new version of the resource description is created |
|   |   |

\[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-17332 - The Governance Authority checks the schema of a new resource description or a new version of a resource description](../README.md) (Epic)

