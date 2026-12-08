<!--
key: SIMPL-31815
type: Story
summary: GA defines federated Search Schema via API
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Federated Catalogue]
parents: [SIMPL-29148]
created: 2026-08-17
updated: 2026-12-01
-->

# SIMPL-31815 - GA defines federated Search Schema via API

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11264](../../../README.md) (L1) › [SIMPL-11316](../../README.md) (L2) › [SIMPL-29148](../README.md) (Epic) › SIMPL-31815 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority

**I want** to create via a API, a federated search schema by providing a comprehensive and structured definition, detailing its properties, data types, constraints, validation rules, and any relationships or dependencies.

**so that** I can ensure Consumers of my data space can perform advanced search in catalogues of federated data spaces

**Acceptance criteria:**

- **Given** I am an authenticated Governance Authority user that has the `GA_SCHEMA_ADMIN` role,
- **When** I create a new schema using the endpoint `POST /schemas`  with `schemaType="SEARCH", a schema name, a title, and a shacl definition `
- `*And* no resourceType specified`
- **AND** the schema is valid
- **Then** Simpl shall respond with a `201 Created` response from the API.

**negative case:**

- **Given** I am an authenticated Governance Authority user that has the `GA_SCHEMA_ADMIN` role,
- **When** I create a new schema using the endpoint `POST /schemas`  with `schemaType="SEARCH", a schema name, a title, and a shacl definition `
- `*And* a resourceType is specified`
- **Then** Simpl shall respond with an error (`400 Bad request`) stating no resourceType allowed for federated search schema.I.

- **Given** I am an authenticated Governance Authority user that has the `GA_SCHEMA_ADMIN` role,
- **And** there exists already another published federated search schema
- **When** I create a new schema using the endpoint `POST /schemas`  with `schemaType="SEARCH", a schema name, a title, and a shacl definition `
- `*And* no resourceType specified`
- **Then** Simpl shall respond with an error (`409 Conflict`) stating There exists already another published search schema.

##### Technical Design:

This US is covered with the implementation of \[REDACTED\] and only for linkage to the epic.

**Hints for testing**

- For schemaType="RESOURCE" the resourceType is mandatory. For schemaType="SEARCH" there is only one schema instance allowed and resourceType is not specified (null), as this schema is valid for all resource types (App, Infra, Data).\
  \*the uniqueness key is one published SEARCH schema globally, regardless of name; state that revoked schemas remain addressable as history, and define whether a new schema may reuse a revoked schema's name.
-  \[REDACTED\]
- The other negative scenrios are in this ticket \[REDACTED\]

**Functional Description:** \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-29148 - A Governance Authority provides a federated search schema](../README.md) (Epic)

