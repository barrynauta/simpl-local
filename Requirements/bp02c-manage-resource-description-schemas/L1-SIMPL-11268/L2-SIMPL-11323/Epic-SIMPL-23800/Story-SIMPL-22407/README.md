<!--
key: SIMPL-22407
type: Story
summary: "[API] Governance Authority – validating a schema’s semantics"
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
components: [Schema Management]
parents: [SIMPL-23800]
created: 2025-12-15
updated: 2026-12-01
-->

# SIMPL-22407 - [API] Governance Authority – validating a schema’s semantics

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11268](../../../README.md) (L1) › [SIMPL-11323](../../README.md) (L2) › [SIMPL-23800](../README.md) (Epic) › SIMPL-22407 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to validate schema semantics, including property validation rules, relationships, and dependencies

**so that** schemas and schema versions are only created when their properties are semantically consistent with the referenced vocabularies.

Acceptance criteria:

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**And** I submit a new schema

**When** Simpl validates the schema semantics

**Then** Simpl verifies the validation rules, relationships, and dependencies for all properties in the schema

**And** Simpl verifies that the schema properties are semantically consistent with the referenced vocabularies

**And** Simpl creates the new schema

**And** the API returns a success response with the created schema details

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**And** an existing schema exists

**And** I submit a new version of the existing schema

**When** Simpl validates the schema semantics

**Then** Simpl verifies the validation rules, relationships, and dependencies for all properties in the schema

**And** Simpl verifies that the schema properties are semantically consistent with the referenced vocabularies

**And** Simpl creates the new version of the existing schema

**And** the API returns a success response with the created schema version details

Negative scenario

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**And** I submit a new schema

**When** Simpl validates the schema semantics

**And** one or more semantic validation checks fail

**Then** Simpl does not create the new schema

**And** the API returns a structured error response

**And** the error response includes validation error details

**And** each error includes, where applicable:

- the affected schema property
- the validation rule, relationship, or dependency that failed
- the referenced vocabulary or vocabulary term involved
- a human-readable error description

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**And** an existing schema exists

**And** I submit a new version of the existing schema

**When** Simpl validates the schema semantics

**And** one or more semantic validation checks fail

**Then** Simpl does not create the new schema version

**And** the existing schema version remains unchanged

**And** the API returns a structured error response

**And** the error response includes validation error details

**And** each error includes, where applicable:

- the affected schema property
- the validation rule, relationship, or dependency that failed
- the referenced vocabulary or vocabulary term involved
- a human-readable error description

- **Technical Info**: Important links to start to develop or helpful data.

**Additional Notes**:

Semantic validation is the overall validation process that ensures the schema is meaningful and consistent with the vocabularies it references. Validation rules, relationships, and dependencies are the specific checks performed as part of semantic validation:

- checking that referenced vocabularies and vocabulary terms exist
- checking that schema properties use allowed vocabulary terms
- checking that property relationships are valid
- checking that dependencies between properties are satisfied
- checking that constraints defined by the referenced vocabularies are respected
- we can only validate against self managed vocabularies as it wouldn't be safe to fetch external vocabularies
- we issue warnings for external vocabularies that cannot be resolved
- when doing semantic validation don't fail on first issue - perform a full semantic validation and return all semantic errors

Enforcement of validation rules, relationships, and dependencies is part of semantic validation.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-23800 - Governance Authority – validating a schema’s semantics](../README.md) (Epic)

