<!--
key: SIMPL-14796
type: Story
summary: "[API] Governance Authority – receiving an error message about submitting an invalid schema - missing mandatory or default property"
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
components: [Schema Management]
parents: [SIMPL-13604]
created: 2025-06-27
updated: 2026-12-01
-->

# SIMPL-14796 - [API] Governance Authority – receiving an error message about submitting an invalid schema - missing mandatory or default property

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11275](../../../README.md) (L1) › [SIMPL-11334](../../README.md) (L2) › [SIMPL-13604](../README.md) (Epic) › SIMPL-14796 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to receive an error message when I submit a schema not including default or mandatory properties

**so that** I can act and add the missing mandatory and default properties.

#### **Acceptance criteria:****Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** I submit an invalid schema (not including default or mandatory properties)

**Then** the schema validation fails

**And** Simpl provides an error message about the schema validation failure and the reason

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** I submit an valid schema

**Then** Simpl does not provide an error message about schema validation failure and reason.

#### Technical Info:

- API Spec here: \[https://code.europa.eu/simpl/simpl-open/development/gaia-x-edc/simpl-schema-manager/-/blob/main/openapi/schema_openapi.yaml?ref_type=heads\]
- Errors from Syntax Validation should come under

```java
{
...
   detail: "Mandatory properties error: <errorMessage>"
...
}
```

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-13604 - Governance Authority – receiving feedback about submitting an invalid schema](../README.md) (Epic)

