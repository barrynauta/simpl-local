<!--
key: SIMPL-24172
type: Story
summary: "[UI] Governance Authority – displaying an error message when submitting a syntactically invalid schema"
status: Ready for DG Acceptance
priority: High
to_integrate: "Yes"
components: [Schema Management]
parents: [SIMPL-13604]
created: 2026-02-18
updated: 2026-12-01
-->

# SIMPL-24172 - [UI] Governance Authority – displaying an error message when submitting a syntactically invalid schema

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11275](../../../README.md) (L1) › [SIMPL-11334](../../README.md) (L2) › [SIMPL-13604](../README.md) (Epic) › SIMPL-24172 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to get an error message via the UI when I submit a syntactically invalid schema or a syntactically invalid new version of an existing schema

**so that** I can act and correct the syntax of the schema.

#### **Acceptance criteria:****Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** I submit a syntactically invalid new schema via the UI

**Then** the schema validation fails

**And** Simpl provides an error message about the schema validation failure and the reason

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** I submit a syntactically invalid new version of an existing schema via the UI

**Then** the schema validation fails

**And** Simpl provides an error message about the schema validation failure and the reason

Negative scenario:

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** I submit syntactically valid new schema via the UI

**Then** Simpl does not provide an error message about schema validation failure and reason.

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When**  I submit a syntactically valid new version of an existing schema via the UI

**Then** Simpl does not provide an error message about schema validation failure and reason.

#### Technical Info:

- Errors from Syntax Validation should come under
- API Spec here: \[https://code.europa.eu/simpl/simpl-open/development/gaia-x-edc/simpl-schema-manager/-/blob/main/openapi/schema_openapi.yaml?ref_type=heads\]

```java
{
...
   detail: "Syntax Error: <errorMessage>"
...
}
```

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-13604 - Governance Authority – receiving feedback about submitting an invalid schema](../README.md) (Epic)

