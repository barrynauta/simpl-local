<!--
key: SIMPL-13353
type: Story
summary: "Governance Authority – providing details of a new schema via an API"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
components: [Schema Management]
parents: [SIMPL-12883]
created: 2025-05-15
updated: 2026-12-01
-->

# SIMPL-13353 - Governance Authority – providing details of a new schema via an API

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11264](../../../README.md) (L1) › [SIMPL-11316](../../README.md) (L2) › [SIMPL-12883](../README.md) (Epic) › SIMPL-13353 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority administrator,

**I want to** submit the definition for a new schema by providing its core metadata and its initial SHACL content via a single API call,

**so that I can** have the system create the schema concept and automatically establish its first version as `1.0.0`.

**Acceptance Criteria:**

- **Given** I am an API client authenticated with the `GA_SCHEMA_ADMIN` role,
- **And** I have the required metadata for the new schema concept (e.g., {"name": "DataAsset", "title": "Data Asset", "description": "Describes a discoverable dataset.", "resourceType": "data"}).
- **And** I have a valid SHACL schema definition saved in a `.ttl` file.
- **When** I send a `POST` request to the `/api/v1/schemas` endpoint with the `.ttl` file and the JSON metadata as `multipart/form-data`.
- **Then** the Schema Management Service (SMS) shall validate the syntax and integrity of the submitted SHACL file.
- **And** if validation is successful, the service shall create a new schema concept using the provided metadata.
- **And** the service shall automatically create an initial schema version with `versionInfo` set to "1.0.0" (with a default changelog like "Initial version.") and store the submitted SHACL file as its content.
- **And** the service shall respond with a `201 Created` HTTP status and include a `Location` header pointing to the URI of the newly created schema concept resource.

**Negative Scenarios:**

- **Given** I am an API client authenticated with the `GA_SCHEMA_ADMIN` role,
- **And** I have metadata for a new schema.
- **And** a schema with the same `name` as in the metadata already exists in the system.
- **When** I send a `POST` request to `/api/v1/schemas` with the schema metadata and a valid SHACL file.
- **Then** the service shall respond with a `409 Conflict` HTTP status.
- **And** the service shall not create a new schema concept or version.

- **Given** I am an API client authenticated with the `GA_SCHEMA_ADMIN` role,
- **And** I have metadata for a new schema.
- **And** I have a SHACL schema definition file that contains syntax errors.
- **When** I send a `POST` request to `/api/v1/schemas` with the invalid `.ttl` file and the JSON metadata.
- **Then** the service shall respond with a `400 Bad Request` HTTP status.
- **And** the response body shall contain a structured error message detailing the validation failure.
- **And** the service shall not create a new schema concept or version.

**Technical Info**:

- \[REDACTED\]
- \[REDACTED\]

**Notes:**

- we don't specifically handle semantic validation in this story, if we can store the info in the persistence layer (Fuseki2) that's the syntax and integrity check

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-12883 - Governance Authority – providing details of a new resource description schema via UI and API](../README.md) (Epic)

