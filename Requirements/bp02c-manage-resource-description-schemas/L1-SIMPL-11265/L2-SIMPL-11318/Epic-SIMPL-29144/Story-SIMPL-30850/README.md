<!--
key: SIMPL-30850
type: Story
summary: "[UI] Trusted GA create new version of federated search schema via UI"
status: PBI INTERNAL QA
priority: High
components: [Federated Catalogue]
parents: [SIMPL-29144]
created: 2026-07-28
updated: 2026-12-03
-->

# SIMPL-30850 - [UI] Trusted GA create new version of federated search schema via UI

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11265](../../../README.md) (L1) › [SIMPL-11318](../../README.md) (L2) › [SIMPL-29144](../README.md) (Epic) › SIMPL-30850 (Story)
>
> **Story** · 🟡 **In development**

<!-- field: description -->
## Description

**As a** Governance Authority user,

**I want** to provide a new version of a schema, either a Resource Schema or the Federated Search Schema, by providing a comprehensive and structured definition, detailing its properties, data types, constraints, validation rules, and any relationships or dependencies,

**so that** I can ensure Consumers of my data space can perform advanced search in catalogues of federated data spaces

##### Acceptance Criteria

###### AC1 - Positive Scenario 1: Creating a new version of a legacy schema without SchemaType

**Given** I am authenticated as a Governance Authority user with a role authorising schema management

**And** I am viewing the details page of an existing schema for which no `schemaType` is defined

**When** I initiate the "Create New Version" action

**Then** the form to create a new version is displayed

**And** the form includes a read-only `schemaType` field automatically set to `RESOURCE`

**And** the form includes a field to provide a changelog message

**And** the form allows me to upload a schema definition file

###### AC2 - Positive Scenario 2: Creating a new version of a schema with an existing SchemaType

**Given** I am authenticated as a Governance Authority user with a role authorising schema management

**And** I am viewing the details page of an existing schema with `schemaType` set to either `RESOURCE` or `SEARCH`

**When** I initiate the "Create New Version" action

**Then** the form to create a new version is displayed

**And** the form includes a read-only `schemaType` field displaying the same value as the existing schema

**And** the form includes a field to provide a changelog message

**And** the form allows me to upload a schema definition file

**AC3 - Positive Scenario 3: Successfully creating the new schema version**

**Given** I am authenticated as a Governance Authority user with a role authorising schema management

**And** I am viewing the form to create a new version of an existing schema

**And** the `schemaType` field is automatically populated according to the existing schema

**When** I provide a changelog message

**And** I upload a valid schema definition file (e.g., a `.ttl` file)

**And** I submit the form

**Then** the UI shall send a POST request to `/schemas/{schemaName}/versions` with the form data as `multipart/form-data`

**And** the `schemaType` sent in the request shall correspond to the read-only value displayed in the form

**And** the service shall respond with a `201 Created` HTTP status

**And** I shall be redirected to the schema details page

**And** the newly created version shall be visible in the version list

###### Negative Scenario: Front-end validation failure

- **Given** I am on the "Create New Version" form.
- **When** I leave the changelog blank, or do not upload a file.
- **Then** the UI shall display clear, inline validation error messages next to the corresponding fields.
- **And** the form submission button shall be disabled until all validation errors are corrected.

###### Negative Scenario: API returns an error

- **Given** I have submitted the "Create New Version" form with valid inputs.
- **When** the API responds with an error, such as `400 Bad Request` (e.g., for an invalid SHACL file) or `409 Conflict` (if another federated search schema is already published).
- **Then** I should remain on the form.
- **And** the UI shall display a clear, user-friendly error message at the top of the form explaining the specific reason for the failure (e.g., "The uploaded schema file is invalid").

Technical details:

- modify version capability of Schema management API (see API-Definition impl-30422l). Distinguish the new introduced attribute schemaType: RESOURCE for exiting one, SEARCH for the new federated Search Schema.
- modify UI dialog to version and publish a  schema. Distinguish the new introduced attribute schemaType: Ressource for exiting one, SEARCH for the new federated Search Schema.
- Take care: There can only be one federated search schema! Not more than one!

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-29144 - A Governance Authority provides a new version of a federated search schema](../README.md) (Epic)

