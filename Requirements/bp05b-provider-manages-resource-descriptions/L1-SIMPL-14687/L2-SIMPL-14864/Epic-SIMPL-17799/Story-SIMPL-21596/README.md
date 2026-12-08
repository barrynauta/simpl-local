<!--
key: SIMPL-21596
type: Story
summary: "[API] The Governance Authority checks the version number of a new version of a Resource description"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-17799]
created: 2025-12-01
updated: 2026-12-01
-->

# SIMPL-21596 - [API] The Governance Authority checks the version number of a new version of a Resource description

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14687](../../../README.md) (L1) › [SIMPL-14864](../../README.md) (L2) › [SIMPL-17799](../README.md) (Epic) › SIMPL-21596 (Story)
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
| I want | to automatically check the version number of a new version of a resource description |
| so that | the published resource descriptions are consistent, reliable and compliant with pre-defined standards. |

scenarios to check for both - new resource description and new version of a resource description

- 201 -  correct version
- 422 - incorrect version
- 400 - Syntax / Parsing Error
- 403 - Unauthorized
- 500 - Internal Server Error

| Scenario | The Governance Authority checks the version number of a new version of a resource description, valid version number (Version number validation - positive case) |
| --- | --- |
| Given  | a version numbering algorithm to calculate and verify version numbers of resource description is defined by me, the Governance Authority |
| When | I, the Governance Authority, receive a new version of a resource description with a correct version number |
| and | the Provider is authorised with identity attributes to manage resource descriptions  |
| and | the version numbering algorithm checks the version number of the new version of the Resource description |
| Then | Simpl-Open should return with the positive publishing result with the code "201" |
| and | the new resource description or the new version of the resource description is created |
|   |   |
| Scenario | The Governance Authority checks the version number of a new version of a resource description, invalid version number (Version number validation - negative case) |
| Given  | a version numbering algorithm to calculate and verify version numbers of resource description is defined by me, the Governance Authority |
| When | I, the Governance Authority, receive a new version of a resource description with an incorrect version number |
| and | the Provider is authorised with identity attributes to manage resource descriptions  |
| and | the version numbering algorithm checks the version number of the new version of the Resource description |
| Then | Simpl-Open should return the verification results and the details together with error code "422" |
| and | no new resource description or new version of the resource description is created |
|   |   |
|   |   |
| Scenario | The Governance Authority checks the version number of a new version of a resource description, Provider is not authorized (Version number validation - negative case) |
| Given  | a version numbering algorithm to calculate and verify version numbers of resource description is defined by me, the Governance Authority |
| When | I, the Governance Authority, receive a new version of a resource description with an incorrect version number |
| and | the Provider is not authorised with identity attributes to manage resource descriptions  |
| Then | Simpl-Open should return with error code 403 to indicate the operation is not authorized |
| and | no new resource description or new version of the resource description is created |
|   |   |
| Scenario | **The Governance Authority checks the schema for a new resource description or a new version of a resource description with an invalid JSON syntax (Schema status validation - negative case)**  |
| Given  | a version numbering algorithm to calculate and verify version numbers of resource description is defined by me, the Governance Authority |
| When | I, the Governance Authority, receive a new version of a resource description with a correct version number |
| and | the Provider is not authorised with identity attributes to manage resource descriptions  |
| and | the payload has invalid JSON syntax |
| `Then` | `Simpl-Open should return with HTTP status 400 Bad Request to indicate the syntax or parsing error` |
| and | no new resource description or new version of the resource description is created |
|   |   |
| Scenario | **The Governance Authority checks the schema for a new resource description or a new version of a resource description and an unexpected failure happens during creation (Schema status validation - negative case)**  |
| Given  | a version numbering algorithm to calculate and verify version numbers of resource description is defined by me, the Governance Authority |
| When | I, the Governance Authority, receive a new version of a resource description with a correct version number |
| and | the Provider is authorised with identity attributes to manage resource descriptions  |
| and | An unexpected internal server error occurs during processing |
| Then | Simpl-Open should return with  HTTP status `500 Internal Server Error` |
| and | no resource description or a new version of the resource description is created |
|   |   |

### Technical details

The version validation mechanism shall be implemented in a configurable and extensible manner so that the versioning strategy can be changed or replaced.

Approach is described here:

\[REDACTED\]

A http response with a suitable error code and a meaningful error description is sufficient.

API: \[https://code.europa.eu/simpl/simpl-open/development/gaia-x-edc/simpl-fc-service/-/blob/main/openapi/fc_openapi-itb.yaml?ref_type=heads\]

Endpoint: POST /selfDescriptions/resource

Validations:

- incremental versioning - if latest version is 5 and I get 7 - REJECT
- numeric versioning - reject strings or other formats
- reject negative numbers

HTTP Status Code for successful validation: 201

HTTP Status Code for negative scenarios: 422

Update the OpenAPI File to reflect the Error Codes for status code 422 for this API: \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-17799 - The Governance Authority checks the version number of a new version of a Resource description](../README.md) (Epic)

