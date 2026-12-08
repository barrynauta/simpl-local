<!--
key: SIMPL-32788
type: Story
summary: "[ENHANCE] - Governance Authority - retrieving the contents of the latest version of a schema via API"
status: DevTeam PBI is ready for Implementation check
priority: Critical
to_integrate: "No"
components: [Schema Management]
parents: [SIMPL-30838]
created: 2026-09-08
updated: 2026-12-01
-->

# SIMPL-32788 - [ENHANCE] - Governance Authority - retrieving the contents of the latest version of a schema via API

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11209](../../../README.md) (L1) › [SIMPL-11315](../../README.md) (L2) › [SIMPL-30838](../README.md) (Epic) › SIMPL-32788 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a:** User

**I want to:** Retrieve the raw SHACL content of the latest published version of a schema by making a request to a stable, unversioned URI **so that** I can review that version of the schema and consider further actions.

##### Acceptance Criteria:

Path: no optional schema type specified

- **Given** I am an authenticated GA user,
- **And** a schema concept (e.g., ApplicationAsset) exists in the system.
- **AND** the schemaType = RESOURCE
- **And** the ApplicationAsset schema has a version (e.g., "1.0.0", "1.1.0", "1.2.0"), with "1.2.0" being the latest.
- **When** I send a GET request to the endpoint for the schema concept, for example, [/schemas/ApplicationAsset](https://api.simpl.space/schemas/ApplicationAsset).
- **AND** I do not set filter schemaType
- **Then** the service shall identify "1.2.0" as the latest version.
- **And** the service shall respond directly with a 200 OK HTTP status.
- **And** the response shall include a Content-Location header that specifies the versioned URI of the content being served (e.g., Content-Location: [/schemas/ApplicationAsset/1.2.0](https://api.simpl.space/schemas/ApplicationAsset/1.2.0)), which is also the named graph of the schema.
- **And** the response shall have a Content-Type header of text/turtle.
- **And** the body of the response shall contain the complete, raw SHACL content of version "1.2.0".

Path: specified schema type = RESOURCE

- **Given** I am an authenticated GA user,
- **And** a schema concept (e.g., ApplicationAsset) exists in the system.
- **AND** the schemaType = RESOURCE
- **And** the ApplicationAsset schema has a version (e.g., "1.0.0", "1.1.0", "1.2.0"), with "1.2.0" being the latest.
- **When** I send a GET request to the endpoint for the schema concept, for example, [/schemas/ApplicationAsset](https://api.simpl.space/schemas/ApplicationAsset).
- **AND** I set filter schemaType="RESOURCE"
- **Then** the service shall identify "1.2.0" as the latest version.
- **And** the service shall respond directly with a 200 OK HTTP status.
- **And** the response shall include a Content-Location header that specifies the versioned URI of the content being served (e.g., Content-Location: [/schemas/ApplicationAsset/1.2.0](https://api.simpl.space/schemas/ApplicationAsset/1.2.0)), which is also the named graph of the schema.
- **And** the response shall have a Content-Type header of text/turtle.
- **And** the body of the response shall contain the complete, raw SHACL content of version "1.2.0".

Path: specified schema type = SEARCH

- **Given** I am an authenticated GA user,
- **And** a schema concept (e.g., FederatedSearchAsset) exists in the system.
- **AND** the schemaType = SEARCH
- **And** the FederatedSearchAsset schema has a version (e.g., "1.0.0", "1.1.0", "1.2.0"), with "1.2.0" being the latest.
- **When** I send a GET request to the endpoint for the schema concept, for example, [/schemas/ApplicationAsset](https://api.simpl.space/schemas/ApplicationAsset).
- **AND** I set filter schemaType="SEARCH"
- **Then** the service shall identify "1.2.0" as the latest version.
- **And** the service shall respond directly with a 200 OK HTTP status.
- **And** the response shall include a Content-Location header that specifies the versioned URI of the content being served (e.g., Content-Location: [/schemas/FederatedSearchAsset/1.2.0](https://api.simpl.space/schemas/ApplicationAsset/1.2.0)), which is also the named graph of the schema.
- **And** the response shall have a Content-Type header of text/turtle.
- **And** the body of the response shall contain the complete, raw SHACL content of version "1.2.0".

##### Negative Scenarios:

- **Given** I am an authenticated GA client,
- **When** I send a GET request to the Resolver Interface endpoint for a schema name that does not exist, such as [/schemas/NonExistentSchema](https://api.simpl.space/schemas/NonExistentSchema).
- **Then** the service shall respond with a 404 Not Found HTTP status.

##### Technical Design:

This US is covered with the implementation of \[REDACTED\] and only for linkage to the epic.

Technical Documentation:

- Note additional attribute schemaType is optional. When schemaType is not explicitely stated the default value is "RESOURCE".
- enhance existing solution by adding new attribute schematype to distinguish RESOURCE for already implemented solution and "SEARCH" for Federated Search schemas. Ensure by explicitely setting filter for schemaType = RESOURCE for existing test cases they still work. In API for schemaType the default value is "RESOURCE"
- \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-30838 - Governance Authority - retrieving schemas and their versions via UI and API \[Extension\]](../README.md) (Epic)

