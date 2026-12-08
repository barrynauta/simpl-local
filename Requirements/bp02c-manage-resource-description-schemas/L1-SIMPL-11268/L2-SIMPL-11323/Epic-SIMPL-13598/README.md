<!--
key: SIMPL-13598
type: Epic
summary: "Governance Authority – validating a schema’s syntax and ensuring default properties"
status: Defined
priority: Low
epic_name: "Governance Authority – validating a schema’s syntax and ensuring default properties"
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
components: [Schema Management]
parents: [SIMPL-11323]
children: [SIMPL-14703]
created: 2025-05-26
updated: 2026-12-01
-->

# SIMPL-13598 - Governance Authority – validating a schema’s syntax and ensuring default properties

> **Trace:** [BP02C · SIMPL-18787](../../../README.md) (L0) › [SIMPL-11268](../../README.md) (L1) › [SIMPL-11323](../README.md) (L2) › SIMPL-13598 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **Governance Authority – validating a schema’s syntax and ensuring default properties**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to validate a schema by performing syntax checks, ensuring the presence of default properties, and enforcing validation rules, relationships, and dependencies for all properties

**so that I** can ensure the structural correctness of the schema, the semantic integrity of its properties against the vocabularies used, and Simpl’s default properties are correctly applied.

Acceptance criteria:

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** I submit a new schema or I submit a new version of an existing schema for syntax check,

**Then** Simpl-Open verifies the structural correctness of the schema

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** I submit a new schema or I submit a new version of an existing schema for default parameters' check,

**Then** Simpl-Open verifies the presence of the default properties.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11323 - Governance Authority – validating a schema’s syntax, semantics, and default properties](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-14703 - Governance Authority – validating a schema’s syntax and ensuring default properties](Story-SIMPL-14703/README.md) (Story)

