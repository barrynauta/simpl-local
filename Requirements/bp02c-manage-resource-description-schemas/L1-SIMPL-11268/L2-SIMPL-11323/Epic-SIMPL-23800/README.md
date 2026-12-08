<!--
key: SIMPL-23800
type: Epic
summary: "Governance Authority – validating a schema’s semantics"
status: Defined
priority: Low
epic_name: "Governance Authority – validating a schema’s semantics"
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
components: [Schema Management]
parents: [SIMPL-11323]
children: [SIMPL-22407, SIMPL-24174]
created: 2026-02-09
updated: 2026-12-01
-->

# SIMPL-23800 - Governance Authority – validating a schema’s semantics

> **Trace:** [BP02C · SIMPL-18787](../../../README.md) (L0) › [SIMPL-11268](../../README.md) (L1) › [SIMPL-11323](../README.md) (L2) › SIMPL-23800 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **Governance Authority – validating a schema’s semantics**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to validate a schema by performing semantic checks, ensuring the correctness of relationships and dependencies for all properties

**so that I** can ensure the the semantic integrity of its properties against the vocabularies used.

Acceptance criteria:

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** I submit a new schema or I submit a new version of an existing schema for semantic check,

**Then** Simpl checks the schema against internal and external vocabularies.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11323 - Governance Authority – validating a schema’s syntax, semantics, and default properties](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-22407 - \[API\] Governance Authority – validating a schema’s semantics](Story-SIMPL-22407/README.md) (Story)
- 🔗 [SIMPL-24174 - \[UI\] Governance Authority – semantic validation message after submitting a schema](Story-SIMPL-24174/README.md) (Story)

