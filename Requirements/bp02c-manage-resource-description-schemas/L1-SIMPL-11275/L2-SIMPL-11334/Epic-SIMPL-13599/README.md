<!--
key: SIMPL-13599
type: Epic
summary: "Governance Authority – receiving a schema validation report"
status: Defined
priority: Low
epic_name: "Governance Authority – receiving a schema validation report"
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
components: [Schema Management]
parents: [SIMPL-11334]
created: 2025-05-26
updated: 2026-12-01
-->

# SIMPL-13599 - Governance Authority – receiving a schema validation report

> **Trace:** [BP02C · SIMPL-18787](../../../README.md) (L0) › [SIMPL-11275](../../README.md) (L1) › [SIMPL-11334](../README.md) (L2) › SIMPL-13599 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **Governance Authority – receiving a schema validation report**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to receive a structured report detailing validation issues such as syntax errors, or invalid rules,

**so that** I can correct the schema to ensure compliance with defined standards.

Acceptance criteria:

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** I submit an invalid schema for validation

**Then** I receive a comprehensive validation report including details such as syntax errors, or invalid rules.

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** I submit a valid schema for validation

**Then** I do not receive a comprehensive validation report including the details of the validation result.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11334 - Governance Authority – receiving feedback and report about schema validation issues](../README.md) (L2 Requirement)

