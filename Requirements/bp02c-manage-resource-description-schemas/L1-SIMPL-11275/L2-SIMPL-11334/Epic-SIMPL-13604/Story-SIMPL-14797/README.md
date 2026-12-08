<!--
key: SIMPL-14797
type: Story
summary: "[API] Governance Authority – receiving an error message about submitting a schema not complying with its validation rules"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "No"
components: [Schema Management]
parents: [SIMPL-13604]
created: 2025-06-27
updated: 2026-12-01
-->

# SIMPL-14797 - [API] Governance Authority – receiving an error message about submitting a schema not complying with its validation rules

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11275](../../../README.md) (L1) › [SIMPL-11334](../../README.md) (L2) › [SIMPL-13604](../README.md) (Epic) › SIMPL-14797 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to receive an error message when I submit a new schema or a new version of an existing schema with invalid rules (semantic validation),

**so that** I can act and correct the schema to comply its validation rules.

#### **Acceptance criteria:****Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** I submit a new schema with invalid rules

**Then** the schema validation fails

**And** Simpl provides an error message about the schema validation failure and the reason

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** I submit a new version of an existing schema with invalid rules

**Then** the schema validation fails

**And** Simpl provides an error message about the schema validation failure and the reason

Negative scenario

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** I submit a valid new schema

**Then** Simpl does not provide an error message about schema validation failure and reason.

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** I submit a valid new version of an existing schema

**Then** Simpl does not provide an error message about schema validation failure and reason.

#### Technical Info:

- Errors from Syntax Validation should come under

```java
{
...
   detail: "Semantic Validation Error: <errorMessage>"
...
}
```

- More info on implementation: \[REDACTED\]
- API definition: \[REDACTED\]
- API contract/API definition: \[https://code.europa.eu/simpl/simpl-open/development/gaia-x-edc/simpl-schema-manager/-/blob/main/openapi/schema_openapi.yaml?ref_type=heads\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-13604 - Governance Authority – receiving feedback about submitting an invalid schema](../README.md) (Epic)

