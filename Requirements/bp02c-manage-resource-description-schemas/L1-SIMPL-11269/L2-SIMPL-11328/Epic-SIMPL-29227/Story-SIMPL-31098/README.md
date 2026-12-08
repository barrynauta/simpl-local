<!--
key: SIMPL-31098
type: Story
summary: Governance Authority - publishing a validated federated search schema
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Schema Management]
parents: [SIMPL-29227]
created: 2026-08-03
updated: 2026-12-01
-->

# SIMPL-31098 - Governance Authority - publishing a validated federated search schema

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11269](../../../README.md) (L1) › [SIMPL-11328](../../README.md) (L2) › [SIMPL-29227](../README.md) (Epic) › SIMPL-31098 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to publish a validated federated search schema

**so that** the schema can be discovered and used by federated search services

**Acceptance criteria:**

- **Given** I am an authenticated Governance Authority user that has the `GA_SCHEMA_ADMIN` role,
- **When** no federated search schema exist
- **And** I create a new schema using the endpoint `POST /schemas`  with `schemaType="SEARCH", a schema name, a title, and a shacl definition `
- `*And* no resourceType specified`
- **Then** Simpl shall respond with a `201 Created` response from the API and automatically publish this new created schema.

- **Given** I am an authenticated Governance Authority user that has the `GA_SCHEMA_ADMIN` role,
- **When** there exists one federated search schema with schema name "FedSearch"
- **And** I publish this federated search schema with the endpoint `PATCH /schemas/FedSearch` with body "PUBLISHED"{}}
- **Then** Simpl shall respond with a `201 Created` response from the API.

**negative case:**

- **Given** I am an authenticated Governance Authority user with a user account that has the `GA_SCHEMA_ADMIN` role,
- **When** there is already a federated search schema defined
- **And** I want to create another one using the endpoint `POST /schemas`  with `schemaType="SEARCH", another schema name, a title, and a shacl definition `
- `*And* no resourceType specified`
- **Then** Simpl shall respond with an error (`409 Conflict`) stating there is already one federated search schema defined.

**Validation hints:**

checking whether a schema is published or revoked can be validated using the GET /schemas/{schemaName} endpoint with optional using a filter schemaType. In the resultset of this query the status field contains either "PUBLISHED" or "REVOKED"

**Technical Details:**

Ensure all tasks implemented for \[REDACTED\] are still fully functional. Especially ensure all test cases consider the new introduces attribute schemaType for Schema Management API by setting this attribute explicitely to value for Federated Search Schema:

- use updated Schema-Management API with new attribute schemaType (see API-Definition impl-30422l)
- check all test cases
- According to ADR-008 there is only one federated search schema, i.e. one schema with schemaType="SEARCH"

#####

**Technical Design:**

This US is covered with the implementation of \[REDACTED\] and only for linkage to the epic.

**Functional Description:** \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-29227 - Governance Authority - publishing a validated federated search schema](../README.md) (Epic)

