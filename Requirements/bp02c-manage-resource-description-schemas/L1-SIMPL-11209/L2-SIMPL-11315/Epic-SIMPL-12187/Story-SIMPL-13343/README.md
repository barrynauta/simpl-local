<!--
key: SIMPL-13343
type: Story
summary: Governance Authority - retrieving a list of all schemas metadata via API
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Schema Management]
parents: [SIMPL-12187]
created: 2025-05-15
updated: 2026-12-01
-->

# SIMPL-13343 - Governance Authority - retrieving a list of all schemas metadata via API

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11209](../../../README.md) (L1) › [SIMPL-11315](../../README.md) (L2) › [SIMPL-12187](../README.md) (Epic) › SIMPL-13343 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** retrieve a list of all schemas metadata available in the system via API,

**so that I can** get a high-level overview of all registered schemas.

#### **Acceptance Criteria:****Positive Scenario 1:**

- **Given** I am an API client with a valid authentication token granting the `GA_SCHEMA_VIEWER` or `GA_SCHEMA_ADMIN` role.
- **When** I send a `GET` request to the `/schemas` endpoint.
- **Then** the service shall respond with a **200 OK** HTTP status.
- **And** the response body shall contain a paginated list of schemas (20 items / page by default, see pagination guidelines).
- **And** each resource in the list shall include all the relevant metadata.

**Positive Scenario 2:**

- **Given** I am an API client with a valid authentication token granting the `GA_SCHEMA_VIEWER` or `GA_SCHEMA_ADMIN` role.
- **When** I send a `GET` request to the `/schemas` endpoint with the supported query parameters
-
  - `status` (e.g., `GET /api/v1/schemas?status=PUBLISHED`)
-
  - `resourceType` (e.g., `GET /api/v1/schemas?resourceType=data-schema`)
- **Then** the service shall respond with a **200 OK** HTTP status.
- **And** the response body shall contain a paginated list of schemas that match the provided filter criteria.\*`*`

**Negative Scenario:**

- **Given** I am an API client without a valid authentication token,
- **When** I send a `GET` request to the `/schemas` endpoint,
- **Then** the service shall respond with a `401 Unauthorized` HTTP status.
- **Given** I am an API client with a valid authentication token but without the required `governance-viewer` or `governance-admin` role,
- **When** I send a `GET` request to the `/schemas` endpoint,
- **Then** the service shall respond with a `403 Forbidden` HTTP status.
- **Given** I am an API client with a valid authentication token,
- **When** I send a `GET` request to the `/schemas` endpoint with an invalid query parameter (e.g., `?status=INVALID_STATUS`),
- **Then** the service shall respond with a `400 Bad Request` HTTP status.
- **And** the response body should contain a problem details JSON object explaining the error.

Technical Documentation:

- \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-12187 - Governance Authority - retrieving schemas and their versions via UI and API](../README.md) (Epic)

