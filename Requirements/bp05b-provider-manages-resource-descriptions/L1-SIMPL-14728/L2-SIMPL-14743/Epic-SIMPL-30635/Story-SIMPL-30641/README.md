<!--
key: SIMPL-30641
type: Story
summary: "A Provider removes contract clauses from a resource description via UI, resulting in a new version of the resource description"
status: PBI Defined
priority: High
parents: [SIMPL-30635]
created: 2026-07-23
updated: 2026-12-02
-->

# SIMPL-30641 - A Provider removes contract clauses from a resource description via UI, resulting in a new version of the resource description

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14728](../../../README.md) (L1) › [SIMPL-14743](../../README.md) (L2) › [SIMPL-30635](../README.md) (Epic) › SIMPL-30641 (Story)
>
> **Story** · ⚪ **Planned**

<!-- field: description -->
## Description

**As a** Provider end user

**I want** to remove contract clauses from a resource description via UI

**so that** I can ensure that the new version of the resource description includes the updated set of contract clauses

**Acceptance Criteria**

**AC1 - A Provider removes contract clauses from a resource description via UI**

**Given** I am authenticated as a Provider end user

**and** I have a role authorising the management of resource descriptions

**and** I am creating a new version of a resource description

**When** I reach the step 'Contract Clauses' in the wizard

**Then** the UI shows the properties of the contract clauses prefilled with the values from the previous version

**and** I can remove one or more of the previously defined contract clauses

**AC2 - A Provider finishes removing contract clauses via UI, resulting in a new version of a resource description**

**Given** I am authenticated as a Provider end user

**and** I have a role authorising the management of resource descriptions

**and** I am creating a new version of a resource description

**And** I reach the step 'Contract Clauses' in the wizard

**When** I choose to remove one or more of the previously defined contract clauses in the UI wizard,

**Then** those contract clauses are not associated anymore in the new version of the resource description

**And** I can navigate to the next step in the wizard

**References / Supporting Material / Documentation / Validation rules:** Contract Clauses management - SIMPL - Confluence

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-30635 - A Provider removes contract clauses from a resource description via UI, resulting in a new version of the resource description](../README.md) (Epic)

