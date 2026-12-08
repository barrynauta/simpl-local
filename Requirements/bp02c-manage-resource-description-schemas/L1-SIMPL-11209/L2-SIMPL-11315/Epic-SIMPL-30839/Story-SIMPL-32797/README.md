<!--
key: SIMPL-32797
type: Story
summary: "[ENHANCE][UI] - Governance Authority - retrieving details of a schema version via a UI"
status: PBI Defined
priority: Critical
to_integrate: "Yes"
components: [Schema Management]
parents: [SIMPL-30839]
created: 2026-09-08
updated: 2026-12-02
-->

# SIMPL-32797 - [ENHANCE][UI] - Governance Authority - retrieving details of a schema version via a UI

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11209](../../../README.md) (L1) › [SIMPL-11315](../../README.md) (L2) › [SIMPL-30839](../README.md) (Epic) › SIMPL-32797 (Story)
>
> **Story** · ⚪ **Planned** · To Integrate: **Yes**

<!-- field: description -->
## Description

**As a** Governance Authority User,

**I want to** download the file for any schema version from schema versions list page in the UI,

**so that** I can inspect its contents offline or use it in my local tools.

**Acceptance Criteria:**

- **Given** I am an authenticated Governance Authority user with a GA_SCHEMA_VIEWER or GA_SCHEMA_ADMIN role
- **And** I view the schema versions list page of a specific schema
- **And** this schema has either schemaType RESOURCE or SEARCH
- **When** I select any version in the list
- **And** I request to download the content of this specific version of the schema,
- **Then** my browser downloads the file of the selected schema version
- **And** Simpl provides a success message on the schema versions list page.

Negative scenario:

- **Given** I am an authenticated Governance Authority user with a `GA_SCHEMA_VIEWER` or `GA_SCHEMA_ADMIN` role
- **And** I view the schema versions list page,
- **When** I select a specific version of a schema (e.g. 1),
- **And** a specific schemaType either RESOURCE or SEARCH
- **And** download action is available for this version and schema type of the schema,
- **When** I request to download the content of this specific version and schema type of the schema,
- **And** an error occurs during the download of the schema file,
- **Then** Simpl provides an error message on the schema versions list page.

The relevant API implementation with authorization and authentication scenario can be found here:

- BE endpoint is /schemas/{schemaName}/versions with optional filter schemaType, e.g.\
  GET /schemas/{schemaName}/versions?schemaType="RESOURCE"
- add a new entry field (selection box) for schemaType with two possible options (RESOURCE or SEARCH). RESOURCE should be the default value.
- enhance existing solution by adding new attribute schematype to distinguish RESOURCE for already implemented solution and "SEARCH" for Federated Search schemas. Ensure by explicitely setting filter for schemaType = RESOURCE for existing test cases they still work.
- \[REDACTED\]
- \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-30839 - Governance Authority - retrieving details of a schema via UI and API \[Extension\]](../README.md) (Epic)

