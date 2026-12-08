<!--
key: SIMPL-32798
type: Story
summary: "[ENHANCE] - Governance Authority - retrieving details of a schema version via API"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "No"
components: [Schema Management]
parents: [SIMPL-30839]
created: 2026-09-08
updated: 2026-12-01
-->

# SIMPL-32798 - [ENHANCE] - Governance Authority - retrieving details of a schema version via API

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11209](../../../README.md) (L1) › [SIMPL-11315](../../README.md) (L2) › [SIMPL-30839](../README.md) (Epic) › SIMPL-32798 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority User

**I want to** retrieve the content for a specific version of a schema via a version-specific API

**so that** I can review that version of the schema and consider further actions.

**Acceptance Criteria**

**Positive Scenario:**

**Retrieve without optional filter. schemaType is default value "RESOURCE"**

- **Given** I am an authenticated Governance Authority user,
- **And** a given schemaname
- **And** not specifying the optional schema type and resource type
- **And** a specific version of a schema (e.g. *1.1.0*) has been created,
- **When** I request the content of this specific version of the schema,
  - with given schema name and version
- **Then** Simpl shall answer with 200 OK HTTP status
- **And** provide the schema meta datas corresponding to given schema name, schema type = RESOURCE and version (e.g. *1.1.0*.)

**Retrieve specific schema for schema-type RESOURCE and specified resource type**

- **Given** I am an authenticated Governance Authority user,
- **And** a given schemaname
- **And** a given schema type (either RESOURCE or SEARCH)
- **And** a specific version of a schema (e.g. *1.1.0*) has been created,
- **When** I request the content of this specific version of the schema,
  - with given schema name, schemaType and version
- **Then** Simpl shall answer with 200 OK HTTP status
- **And** provide the schema meta datas corresponding to given schema name, schema type and version (e.g. *1.1.0*.)

**Negative Scenario 1:**

- **Given** I am an authenticated Governance Authority user,
- **And** a specific version of a schema (e.g. *9.9.9*) has not been published,
- **When** I request the content of this specific version of the schema,
- **Then** Simpl shall answer with 404 Not Found HTTP status
- **And** does not provide schema content.

**Negative Scenario 2:**

- **Given** I am an authenticated Governance Authority user,
- **And** a schema with a specific name has not been published,
- **When** I request the content of a version of this specific schema,
- **Then** Simpl shall answer with 404 Not Found HTTP status
- **And** does not provide schema content.

##### Technical Design:

This US is covered with the implementation of \[REDACTED\] and only for linkage to the epic.

**Hints for testing**

- Open-API Task: Simpl-30422
- There is no difference in behaviour on schema type. This is simply a new attribute in the details view.
- For schema-type = RESOURCE and a given schema name there can be three different instances for each resource type (App, Infra, Data), for schema type SEARCH and a given schema name there can be only one instance, no seperation on resource type.
- enhance existing solution by adding new attribute schematype to distinguish RESOURCE for already implemented solution and "SEARCH" for Federated Search schemas. Ensure by explicitely setting filter for schemaType = RESOURCE for existing test cases they still work.
- \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-30839 - Governance Authority - retrieving details of a schema via UI and API \[Extension\]](../README.md) (Epic)

