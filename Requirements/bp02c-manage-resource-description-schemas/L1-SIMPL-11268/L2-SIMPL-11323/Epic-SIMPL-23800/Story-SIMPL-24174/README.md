<!--
key: SIMPL-24174
type: Story
summary: "[UI] Governance Authority – semantic validation message after submitting a schema"
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
components: [Schema Management]
parents: [SIMPL-23800]
created: 2026-02-18
updated: 2026-12-01
-->

# SIMPL-24174 - [UI] Governance Authority – semantic validation message after submitting a schema

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11268](../../../README.md) (L1) › [SIMPL-11323](../../README.md) (L2) › [SIMPL-23800](../README.md) (Epic) › SIMPL-24174 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to receive an error message when I submit via the UI a new schema or a new version of an existing schema with invalid rules (semantic validation),

**so that** I can act and correct the schema to comply its validation rules.

#### **Acceptance criteria:****Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** I submit a new schema with invalid rules via the UI

**Then** the schema validation fails

**And** Simpl provides an error message about the schema validation failure and the reason

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** I submit a new version of an existing schema with invalid rules via the UI

**Then** the schema validation fails

**And** Simpl provides an error message about the schema validation failure and the reason

Negative scenario

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** I submit a valid new schema via the UI

**Then** Simpl does not provide an error message about schema validation failure and reason.

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** I submit a valid new version of an existing schema via the UI

**Then** Simpl does not provide an error message about schema validation failure and reason.

#### Technical Info:

- Errors from Syntax Validation should come under \[REDACTED\]
- API definitions: \[https://code.europa.eu/simpl/simpl-open/development/gaia-x-edc/simpl-schema-manager/-/blob/main/openapi/schema_openapi.yaml?ref_type=heads\]

```java
{
...
   detail: "Semantic Validation Error: <errorMessage>"
...
}
```

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-23800 - Governance Authority – validating a schema’s semantics](../README.md) (Epic)

