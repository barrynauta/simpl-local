<!--
key: SIMPL-13347
type: Story
summary: Governance Authority - retrieving the contents of the latest version of a schema via API
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
components: [Schema Management]
parents: [SIMPL-12187]
created: 2025-05-15
updated: 2026-12-01
-->

# SIMPL-13347 - Governance Authority - retrieving the contents of the latest version of a schema via API

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11209](../../../README.md) (L1) › [SIMPL-11315](../../README.md) (L2) › [SIMPL-12187](../README.md) (Epic) › SIMPL-13347 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a:** User

**I want to:** Retrieve the raw SHACL content of the latest published version of a schema by making a request to a stable, public, unversioned URI

##### Acceptance Criteria:

- **Given** I am an authenticated GA user,
- **And** a schema concept (e.g., ApplicationAsset) exists in the system.
- **And** the ApplicationAsset schema has a version (e.g., "1.0.0", "1.1.0", "1.2.0"), with "1.2.0" being the latest.
- **When** I send a GET request to the endpoint for the schema concept, for example, \[https://api.simpl.space/schemas/ApplicationAsset\].
- **Then** the service shall identify "1.2.0" as the latest version.
- **And** the service shall respond directly with a 200 OK HTTP status.
- **And** the response shall include a Content-Location header that specifies the versioned URI of the content being served (e.g., Content-Location: \[https://api.simpl.space/schemas/ApplicationAsset/1.2.0\]), which is also the named graph of the schema.
- **And** the response shall have a Content-Type header of text/turtle.
- **And** the body of the response shall contain the complete, raw SHACL content of version "1.2.0".

##### Negative Scenarios:

- **Given** I am an authenticated GA client,
- **When** I send a GET request to the Resolver Interface endpoint for a schema name that does not exist, such as \[https://api.simpl.space/schemas/NonExistentSchema\].
- **Then** the service shall respond with a 404 Not Found HTTP status.

Technical Documentation:

- \[REDACTED\]
- \[REDACTED\]

Notes:

As this is not a REST API we don't need an API Definition task for it:

- we don't need versioning (it's the schemas that are versioned)
- we don't need any custom headers or request params that would involve having a REST API

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-12187 - Governance Authority - retrieving schemas and their versions via UI and API](../README.md) (Epic)

