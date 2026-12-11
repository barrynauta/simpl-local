<!--
key: SIMPL-29977
type: Epic
summary: A Provider adds contract clauses related to contract consent to a new resource description via UI
status: Defined
priority: Low
epic_name: A Provider adds contract clauses related to contract consent to a new resource description via UI
requirement_type: [Functional]
parents: [SIMPL-14736]
children: [SIMPL-34170, SIMPL-34487]
created: 2026-07-08
updated: 2026-12-03
-->

# SIMPL-29977 - A Provider adds contract clauses related to contract consent to a new resource description via UI

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14688](../../README.md) (L1) › [SIMPL-14736](../README.md) (L2) › SIMPL-29977 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider adds contract clauses related to contract consent to a new resource description via UI**

<!-- field: description -->
## Description

**As a** Provider

**I want** to add a contract clause related to contract consent of the data resource to a new resource description via UI

**So that** the Consumer agrees that contract consent (and thus access to the resource) can be withdrawn

**Acceptance criteria**

**Given** I am authenticated as a Provider

**and** I have a role authorising the management of resource descriptions

**and** I am creating a new resource description

**When** I reach the step "Access policies - resource consent" in the wizard

**and** I create an access policy related to resource consent

**and** I indicate that contract consent is required for each new usage contract

**and** I upload a document related to the contract consent status changes

**Then** Simpl-Open adds a contract clause of the type consent to the resource description linked to the uploaded document

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14736 - A Provider adds a set of contract clauses to a new resource description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-34170 - \[UI\] Add Contract Consent Contract Clause to Resource Description](Story-SIMPL-34170/README.md) (Story)
- 🔗 [SIMPL-34487 - \[UI\] Enable Contract Consent Management Contract Clauses Document Download in SDTooling UI](Story-SIMPL-34487/README.md) (Story)

