<!--
key: SIMPL-32258
type: Story
summary: "Governance Authority - retrieving list of schemas via API [Extension]"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "No"
components: [Schema Management]
parents: [SIMPL-30838]
created: 2026-08-31
updated: 2026-12-01
-->

# SIMPL-32258 - Governance Authority - retrieving list of schemas via API [Extension]

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11209](../../../README.md) (L1) › [SIMPL-11315](../../README.md) (L2) › [SIMPL-30838](../README.md) (Epic) › SIMPL-32258 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

When retrieving the available schemas, the schema type should be returned which can be: 'Resource description schema' or 'Federated search schema'.

**As a** Governance Authority,

**I want to** retrieve a list of all schemas available in the system via API,

**so that I can** get a high-level overview of all registered schemas.

#### **Acceptance Criteria:****Positive Scenario 1: without optional filter schema type (default value: schema type = RESOURCE)**

- **Given** I am an API client with a valid authentication token granting the `GA_SCHEMA_VIEWER` or `GA_SCHEMA_ADMIN` role.
- **When** I send a `GET` request to the `/schemas` endpoint.
- **Then** the service shall respond with a **200 OK** HTTP status.
- **And** the response body shall contain a paginated list of resource schema definitions (20 items / page by default, see pagination guidelines).
- **And** each resource in the list shall include all metadata.

**Positive Scenario 2: with filter schema type = SEARCH**

- **Given** I am an API client with a valid authentication token granting the `GA_SCHEMA_VIEWER` or `GA_SCHEMA_ADMIN` role.
- **When** I send a `GET` request to the `/schemas` endpoint with filter schemaType = SEARCH.
- **Then** the service shall respond with a **200 OK** HTTP status.
- **And** the response body shall contain a paginated list of Federated Search schema definitions (20 items / page by default, see pagination guidelines).
- **And** each resource in the list shall include all metadata.

**Positive Scenario 3: with filter on status and resource type**

- **Given** I am an API client with a valid authentication token granting the `GA_SCHEMA_VIEWER` or `GA_SCHEMA_ADMIN` role.
- **When** I send a `GET` request to the `/schemas` endpoint with the supported query parameters
-
  - `status` (e.g., `GET /api/v1/schemas?status=PUBLISHED`)
-
  - `resourceType` (e.g., `GET /api/v1/schemas?resourceType=data-schema`)
- **Then** the service shall respond with a **200 OK** HTTP status.
- **And** the response body shall contain a paginated list of resource schema definitions  that match the provided filter criteria and the default value schema type = RESOURCE.\*`*`

**Negative Scenario:**

- **Given** I am an API client without a valid authentication token,
- **When** I send a `GET` request to the `/schemas` endpoint,
- **Then** the service shall respond with a `401 Unauthorized` HTTP status.

- **Given** I am an API client with a valid authentication token but without the required `GA_SCHEMA_VIEWER` or `GA_SCHEMA_ADMIN` role,
- **When** I send a `GET` request to the `/schemas` endpoint,
- **Then** the service shall respond with a `403 Forbidden` HTTP status.

- **Given** I am an API client with a valid authentication token,
- **When** I send a `GET` request to the `/schemas` endpoint with an invalid query parameter (e.g., `?status=INVALID_STATUS`),
- **Then** the service shall respond with a `400 Bad Request` HTTP status.
- **And** the response body should contain a problem details JSON object explaining the error.

##### Technical Design:

This US is covered with the implementation of \[REDACTED\] and only for linkage to the epic.

**Hints for testing**

- the uniqueness key is one published SEARCH schema globally, regardless of name; state that revoked schemas remain addressable as history, and define whether a new schema may reuse a revoked schema's name.
- use endpoint GET /schemas to retrieve all schemas and all versions of them

Design:\* \[REDACTED\]

**Functional Description:** \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-30838 - Governance Authority - retrieving schemas and their versions via UI and API \[Extension\]](../README.md) (Epic)

