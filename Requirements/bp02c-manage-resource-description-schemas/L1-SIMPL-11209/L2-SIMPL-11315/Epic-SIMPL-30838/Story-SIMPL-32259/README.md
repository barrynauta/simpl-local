<!--
key: SIMPL-32259
type: Story
summary: "[UI] Governance Authority - retrieving list of schemas via UI [Extension]"
status: PBI Defined
priority: High
components: [API Manager]
parents: [SIMPL-30838]
created: 2026-08-31
updated: 2026-12-02
-->

# SIMPL-32259 - [UI] Governance Authority - retrieving list of schemas via UI [Extension]

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11209](../../../README.md) (L1) › [SIMPL-11315](../../README.md) (L2) › [SIMPL-30838](../README.md) (Epic) › SIMPL-32259 (Story)
>
> **Story** · ⚪ **Planned**

<!-- field: description -->
## Description

When retrieving the available schemas, the schema type should be returned which can be: 'Resource description schema' or 'Federated search schema'.

**As a** Governance Authority,

**I want** to retrieve all schemas and all versions of them via a UI,

**so that** I can review the schemas and their versions.

##### Acceptance Criteria

**AC1**

**Given** I am authenticated as a Governance Authority user, with a role authorising schema management

**When** I request to retrieve all schemas and their versions via the UI

**Then** Simpl-Open displays in the UI the list of all existing versions of all schemas

**And** for each schema version, the UI displays its schema type as either:

- Resource description schema, or
- Federated search schema.

**AC2**

**Given** I am authenticated as a Governance Authority user, with a role authorising schema management

**When** I request to retrieve the federated search schemas and their versions via the UI

**Then** Simpl-Open displays in the UI the list of all existing versions of the federated search schema

**And** the displayed schemas are identified as Federated search schema

**And** no more than one federated search schema version is displayed with the PUBLISHED status at the same time.

Technical Design:

- use implementation of API-Definition SIMPL-30422
- update UI to retrieve federated search schema\
  Ensure, there is only a valid federated search schema!

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-30838 - Governance Authority - retrieving schemas and their versions via UI and API \[Extension\]](../README.md) (Epic)

