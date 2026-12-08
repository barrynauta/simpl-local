<!--
key: SIMPL-32800
type: Story
summary: "[ENHANCE][UI] - Governance Authority – providing details of a new schema via a UI"
status: DevTeam PBI is ready for Implementation check
priority: Critical
to_integrate: "Yes"
components: [Schema Management]
parents: [SIMPL-29148]
created: 2026-09-08
updated: 2026-12-01
-->

# SIMPL-32800 - [ENHANCE][UI] - Governance Authority – providing details of a new schema via a UI

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11264](../../../README.md) (L1) › [SIMPL-11316](../../README.md) (L2) › [SIMPL-29148](../README.md) (Epic) › SIMPL-32800 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority administrator,

**I want to** use a web interface to define a new schema by providing **its type (RESOURCE or SEARCH),** its core properties and uploading its definition file,

**so that I can** ensure schemas for resource description publication and search and for federated search are available to the data space participants

**Acceptance Criteria:**

**PATH creating a new Resource Definition Schema with Default Option**

- **Given** I am logged into the schema management UI with a user account that has the `GA_SCHEMA_ADMIN` role,
- **And** I have navigated to the "Create New Schema" section of the portal.
- **Then**  the schema type should be set by default to "RESOURCE" with enabled selection field for resource type
- **When** I complete the "Create Schema" form by:
  - Entering a new Schema Name (`name`, e.g., `DataAsset`).
  - Providing a human-readable Title and Description for the schema.
  - Selecting a `resourceType` from the available options (`data`, `infrastructure`, `application`).
- **AND** Uploading a valid `.ttl` file containing the SHACL definition.
- **And** I submit the form,
- **Then** the UI shall call the backend `POST /schemas` endpoint on my behalf, passing the form data schemaName, schemaType, title, description and file
- **And** the UI shall provide immediate feedback, displaying a success message upon receiving a `201 Created` response from the API.
- **And** upon success, I shall be redirected to the details page for the newly created schema concept.

**PATH creating initial Federated Search Schema**

- **Given** I am logged into the schema management UI with a user account that has the `GA_SCHEMA_ADMIN` role,
- **And** there is no published federated search schema
- **And** I have navigated to the "Create New Schema" section of the portal.
- **Then**  the schema type should be set by default to "RESOURCE" with enabled selection field for resource type
- **When** I complete the "Create Schema" form by:
  - Entering a new Schema Name (`name`, e.g., `DataAsset`).
  - Providing a human-readable Title and Description for the schema.
  - Selecting the schemaType from the available options (RESOURCE, SEARCH)
- **AND** I selected schemaType "SEARCH" then the field resourceType should be disabled **and** I cannot select a resourceType, i.e. resoureceType=NULL,
- **AND** Uploading a valid `.ttl` file containing the SHACL definition.
- **And** I submit the form,
- **Then** the UI shall call the backend `POST /schemas` endpoint on my behalf, passing the form data schemaName, schemaType, title, description and file
- **And** the UI shall provide immediate feedback, displaying a success message upon receiving a `201 Created` response from the API.
- **And** upon success, I shall be redirected to the details page for the newly created schema concept.

Negative scenario:

**PATH creating a new Resource Definition Schema for already existing schema file**

- **Given** I am logged into the schema management UI with a user account that has the `GA_SCHEMA_ADMIN` role,
- **And** there is already a schema file with given schema name for schema type = RESOURCE
- **And** I have navigated to the "Create New Schema" section of the portal.
- **Then**  the schema type should be set by default to "RESOURCE" with enabled selection field for resource type
- **When** I complete the "Create Schema" form by:
  - Entering the given Schema Name (`name`, e.g., `DataAsset`).
  - Providing a human-readable Title and Description for the schema.
  - Selecting the schemaType = RESOURCE
  - Selecting a `resourceType` from the available options (`data`, `infrastructure`, `application`).
  - Uploading a valid `.ttl` file containing the SHACL definition.
- **And** I submit the form,
- **Then** the UI shall call the backend `POST /schemas` endpoint on my behalf, passing the form data schemaName, schemaType, title, description and file
- **Then** the API shall return an error `409 CONFIG`, the UI shall remain on the form and display a user-friendly message explaining the reason for the failure ("A schema with that name already exists.").

**PATH creating a new Federated Search Schema for already existing schema file with given name**

- **Given** I am logged into the schema management UI with a user account that has the `GA_SCHEMA_ADMIN` role,
- **And** there is already a schema file with given schema name for schema type = SEARCH
- **And** I have navigated to the "Create New Schema" section of the portal.
- **Then**  the schema type should be set by default to "RESOURCE" with enabled selection field for resource type
- **When** I complete the "Create Schema" form by:
  - Entering the given Schema Name (`name`, e.g., `DataAsset`).
  - Providing a human-readable Title and Description for the schema.
- **AND** I selected schemaType "SEARCH" then the field resourceType should be disabled **and** I cannot select a resourceType, i.e. resoureceType=NULL,
- **AND**
-
  - Uploading a valid `.ttl` file containing the SHACL definition.
- **And** I submit the form,
- **Then** the UI shall call the backend `POST /schemas` endpoint on my behalf, passing the form data schemaName, schemaType, title, description and file
- **Then** the API shall return an error `409 Config`, the UI shall remain on the form and display a user-friendly message explaining the reason for the failure ("A schema with that name already exists.").

**PATH creating a new Federated Search Schema for already published federated schema file (no matter the schema name is)**

- **Given** I am logged into the schema management UI with a user account that has the `GA_SCHEMA_ADMIN` role,
- **And** there is already a published federated search schema (no matter with same name or different schema name)
- **And** I have navigated to the "Create New Schema" section of the portal.
- **Then**  the schema type should be set by default to "RESOURCE" with enabled selection field for resource type
- **When** I complete the "Create Schema" form by:
  - Entering the given Schema Name (`name`, e.g., `DataAsset`).
  - Providing a human-readable Title and Description for the schema.
- **AND** I selected schemaType "SEARCH" then the field resourceType should be disabled **and** I cannot select a resourceType, i.e. resoureceType=NULL,
- **AND**
-
  - Uploading a valid `.ttl` file containing the SHACL definition.
- **And** I submit the form,
- **Then** the UI shall call the backend `POST /schemas` endpoint on my behalf, passing the form data schemaName, schemaType, title, description and file
- **Then** the API shall return an error `409 Config`, the UI shall remain on the form and display a user-friendly message explaining the reason for the failure ("A published federated search schema already exists.").

**Technical Info**:

- enhance existing solution by adding new attribute schematype to distinguish RESOURCE for already implemented solution and "SEARCH" for Federated Search schemas. Ensure by explicitely setting filter for schemaType = RESOURCE for existing test cases they still work.
- \[REDACTED\]
- \[REDACTED\]
- \[REDACTED\]
- \[REDACTED\]
- \[REDACTED\]
- Style guide on forms: \[https://www.figma.com/design/UKm3Nzm9scM0Lvi72BjeXg/Simpl-Open?node-id=1-34&p=f\]
- Design on Schema Management: \[https://www.figma.com/design/Y2fWImqAY9iBpouebp41Dh/schema-managment?node-id=0-1&p=f\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-29148 - A Governance Authority provides a federated search schema](../README.md) (Epic)

