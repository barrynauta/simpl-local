<!--
key: SIMPL-24336
type: Story
summary: "[API] API for retrieving a specific schema version (xfsc-adv-search)"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
parents: [SIMPL-25083]
created: 2026-02-23
updated: 2026-12-01
-->

# SIMPL-24336 - [API] API for retrieving a specific schema version (xfsc-adv-search)

> **Trace:** [BP06 · SIMPL-10769](../../../../README.md) (L0) › [SIMPL-4492](../../../README.md) (L1) › [SIMPL-23885](../../README.md) (L2) › [SIMPL-25083](../README.md) (Epic) › SIMPL-24336 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Participant (through catalogue-client-ui) |
| I want | to retrieve (via xfsc-adv-search-be) a specific version of a schema |
| so that | I can correctly display the resource description based on the specific schema with which it was created. |

### Technical details

This ticket aims to implement an API in xfsc-adv-search-be, exposed to the catalogue-client UI, to support the rendering of a resource description. When the UI requests to visualize a resource description, xfsc-adv-search-be resolves the required schema version as follows: it first checks whether the schema is already available in the NFS storage and returns it if present; otherwise, it invokes the corresponding API of the sync-schema-adapter, which retrieves the schema from the schema-management-service. The retrieved schema is then returned to the UI to correctly render the resource description fields.

Following list of response code:

| HTTP Code | Description (context-specific) |
| --- | --- |
| **200 OK** | Schema version successfully retrieved |
| **400 Bad Request** | Invalid schema identifier or version |
| **404 Not Found** | Requested schema version missing |
| **406 Not Acceptable** | Unsupported response media type |
| **415 Unsupported Media Type** | Unsupported request media type |
| **502 Bad Gateway** | Upstream schema service failure |
| **500 Internal Server Error** | Unexpected adapter internal error |

### Acceptance criteria

**Retrieval of a specific schema version**

**Given** the catalogue-client UI invokes the `xfsc-adv-search-be` API providing a schema identifier and version

**When** the request is received

**Then** `xfsc-adv-search-be` shall retrieve the requested schema version from the NFS storage if available

**Or**, if the schema version is not available locally, it shall retrieve it through the sync-schema-adapter from the schema-management-service

**And** return the schema to the catalogue-client UI

**Schema version not available**

**Given** the catalogue-client UI invokes the `xfsc-adv-search-be` API requesting a schema identifier and version

**When** the schema version is not available in the NFS storage

**And** it cannot be retrieved through the sync-schema-adapter from the schema-management-service

**Then** `xfsc-adv-search-be` shall return an error response indicating that the requested schema version is not available

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25083 - A Consumer consults the full contents of a resource description returned by a search request via UI and API](../README.md) (Epic)

