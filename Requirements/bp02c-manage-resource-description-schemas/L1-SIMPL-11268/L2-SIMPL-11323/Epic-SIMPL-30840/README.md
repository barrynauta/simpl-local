<!--
key: SIMPL-30840
type: Epic
summary: "Governance Authority – validating a schema’s syntax and ensuring default properties [Extension]"
status: Defined
priority: Low
epic_name: "Governance Authority – validating a schema’s syntax and ensuring default properties [Extension]"
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
parents: [SIMPL-11323]
created: 2026-07-28
updated: 2026-12-03
-->

# SIMPL-30840 - Governance Authority – validating a schema’s syntax and ensuring default properties [Extension]

> **Trace:** [BP02C · SIMPL-18787](../../../README.md) (L0) › [SIMPL-11268](../../README.md) (L1) › [SIMPL-11323](../README.md) (L2) › SIMPL-30840 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **Governance Authority – validating a schema’s syntax and ensuring default properties \[Extension\]**

<!-- field: description -->
## Description

**Extension:** Implement validation for the schema type 'Federated search schema'.

**I want** to validate a schema by performing syntax checks, ensuring the presence of default properties for each schema type, and enforcing validation rules, relationships, and dependencies for all properties

**so that I** can ensure the structural correctness of the schema, the semantic integrity of its properties against the vocabularies used, and Simpl’s default properties are correctly applied.

**Acceptance criteria**

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** I submit a new schema or I submit a new version of an existing schema for syntax check,

**Then** Simpl-Open verifies the structural correctness of the schema

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** I submit a new schema or I submit a new version of an existing schema for default parameters' check,

**Then** Simpl-Open verifies the presence of the default properties for each schema type.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11323 - Governance Authority – validating a schema’s syntax, semantics, and default properties](../README.md) (L2 Requirement)

