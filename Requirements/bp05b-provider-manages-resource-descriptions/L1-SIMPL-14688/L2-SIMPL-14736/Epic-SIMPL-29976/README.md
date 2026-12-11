<!--
key: SIMPL-29976
type: Epic
summary: A Provider adds a contract clauses related to the intended purpose of the data resource to a new resource description via UI
status: Defined
priority: Low
epic_name: A Provider adds a contract clauses related to the intended purpose of the data resource to a new resource description via UI
requirement_type: [Functional]
parents: [SIMPL-14736]
children: [SIMPL-34169, SIMPL-34486]
created: 2026-07-08
updated: 2026-12-03
-->

# SIMPL-29976 - A Provider adds a contract clauses related to the intended purpose of the data resource to a new resource description via UI

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14688](../../README.md) (L1) › [SIMPL-14736](../README.md) (L2) › SIMPL-29976 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider adds a contract clauses related to the intended purpose of the data resource to a new resource description via UI**

<!-- field: description -->
## Description

**As a** Provider

**I want** to add a contract clause related to the intended purpose of the data resource to a new resource description via UI

**So that** I can ensure that the Consumer agrees that they will only use the data resource for the intended purpose

**Acceptance criteria**

**Given** I am authenticated as a Provider

**and** I have a role authorising the management of resource descriptions

**and** I am creating a new resource description

**When** I reach the step "Access policies - resource consent" in the wizard

**and** I create an access policy related to resource consent

**and** I upload a document related to the intended purpose of the data resource

**Then** Simpl-Open adds a contract clause of the type consent to the resource description linked to the uploaded document

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14736 - A Provider adds a set of contract clauses to a new resource description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-34169 - \[UI\] Add Intended Purpose Contract Clause to Resource Description](Story-SIMPL-34169/README.md) (Story)
- 🔗 [SIMPL-34486 - \[UI\] Enable Consent Management Intended purpose Contract Clauses Document Download in SDTooling UI](Story-SIMPL-34486/README.md) (Story)

