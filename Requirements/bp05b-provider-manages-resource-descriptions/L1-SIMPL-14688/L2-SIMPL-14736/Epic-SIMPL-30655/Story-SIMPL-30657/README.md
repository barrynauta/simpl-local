<!--
key: SIMPL-30657
type: Story
summary: "A Provider removes contract clauses from a resource description via UI, when creating a new resource description"
status: PBI Defined
priority: High
parents: [SIMPL-30655]
created: 2026-07-23
updated: 2026-12-04
-->

# SIMPL-30657 - A Provider removes contract clauses from a resource description via UI, when creating a new resource description

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14736](../../README.md) (L2) › [SIMPL-30655](../README.md) (Epic) › SIMPL-30657 (Story)
>
> **Story** · ⚪ **Planned**

<!-- field: description -->
## Description

**As a** Provider end user

**I want** to remove previously added contract clauses via UI before the submission of the resource description

**so that** I can ensure that the resource description includes the updated set of contract clauses

**Acceptance Criteria**

**AC1 - A Provider removes contract clauses from a resource description via UI**

**Given** I am authenticated as a Provider end user

**and** I have a role authorising the management of resource descriptions

**and** I am creating a new resource description

**and** I have reached the step 'Contract Clauses' in the wizard

**When** I have created one or more contract clauses

**Then** I can remove one or more of the previously defined contract clauses

**AC2 - A Provider finishes removing contract clauses via UI**

**Given** I am authenticated as a Provider end user

**and** I have a role authorising the management of resource descriptions

**and** I am creating a new resource description

**And** I have reached the step 'Contract Clauses' in the wizard

**And** I have created one or more contract clauses

**When** I choose to remove one or more of the previously defined contract clauses in the UI wizard,

**Then** those contract clauses are not part of the set of contract clauses that will be associated with the resource description anymore

**And** I can navigate to the next step in the wizard

**References / Supporting Material / Documentation / Validation rules:** Contract Clauses management - SIMPL - Confluence

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-30655 - A Provider adds contract clauses to a new Resource description via UI \[Extension\]](../README.md) (Epic)

