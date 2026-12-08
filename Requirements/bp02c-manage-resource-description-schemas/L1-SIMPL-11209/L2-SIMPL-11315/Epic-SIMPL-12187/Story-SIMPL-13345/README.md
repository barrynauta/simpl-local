<!--
key: SIMPL-13345
type: Story
summary: Governance Authority - retrieving metadata for all versions of a schema via API
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
components: [Schema Management]
parents: [SIMPL-12187]
created: 2025-05-15
updated: 2026-12-01
-->

# SIMPL-13345 - Governance Authority - retrieving metadata for all versions of a schema via API

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11209](../../../README.md) (L1) › [SIMPL-11315](../../README.md) (L2) › [SIMPL-12187](../README.md) (Epic) › SIMPL-13345 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** retrieve a list of all available versions for a specific schema via API,

**so that I can** review its entire version history, change logs, and metadata.

**Acceptance Criteria:**

- **Given** I am an API client with a valid authentication token granting the `GA_SCHEMA_VIEWER or GA_SCHEMA_ADMIN` role.
- **And** I have the unique name of an existing schema (e.g., `InfrastructureSchema`).
- **When** I send a `GET` request to the `/schemas/{schemaName}/versions` endpoint.
- **Then** the service shall respond with a `200 OK` HTTP status.
- **And** the response body must be a paginated list of schema versions (20 items/page by default - see pagination guidelines \[https://www.belgif.be/specification/rest/api-guide/#pagination\])
- **And** each schema version in the list must include all its metadata

Negative Scenarios:

- **Given** I am an API client with a valid and authorized token.
- **When** I send a `GET` request to `/schemas/{schemaName}/versions` where {schemaName} contains illegal characters (e.g., `Infrastructure$chema!`). (Schema name must be `PascalCase`. Alphanumeric only. Min 3, Max 64 chars. No spaces or special characters.)
- **Then** the service shall respond with a **`400 Bad Request`** HTTP status.
- **And** the response body should contain a descriptive error message about the invalid format.

—

- **Given** I am an API client with a valid authentication token granting the `GA_SCHEMA_VIEWER` role.
- **And** I have a schema name that is correctly formatted but does not exist in the system (e.g., "UnknownSchema").
- **When** I send a `GET` request to the `/schemas/UnknownSchema/versions` endpoint.
- **Then** the service shall respond with a **`404 Not Found`** HTTP status.

Technical Documentation:

- \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-12187 - Governance Authority - retrieving schemas and their versions via UI and API](../README.md) (Epic)

