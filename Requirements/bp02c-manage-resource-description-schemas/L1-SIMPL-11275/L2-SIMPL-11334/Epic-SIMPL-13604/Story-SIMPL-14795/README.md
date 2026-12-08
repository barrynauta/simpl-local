<!--
key: SIMPL-14795
type: Story
summary: "[API] Governance Authority – receiving an error message when submitting a syntactically invalid schema"
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
components: [Schema Management]
parents: [SIMPL-13604]
created: 2025-06-27
updated: 2026-12-01
-->

# SIMPL-14795 - [API] Governance Authority – receiving an error message when submitting a syntactically invalid schema

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11275](../../../README.md) (L1) › [SIMPL-11334](../../README.md) (L2) › [SIMPL-13604](../README.md) (Epic) › SIMPL-14795 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority administrator,

**I want** to receive an error message when I submit a syntactically invalid schema

**so that** I can act and correct the syntax of the schema.

#### **Acceptance criteria:****Given** I am authenticated as a Governance Authority administrator

**And** I have a role authorising schema management

**When** I submit a syntactically incorrect schema

**Then** Simpl returns with an error message about the syntax error.

**Given** I am authenticated as a Governance Authority administrator

**And** I have a role authorising schema management

**When** I submit a syntactically correct schema

**Then** Simpl does not return with an error message about syntax error.

#### Technical Info:

- Errors from Syntax Validation should come under

```java
{
...
   detail: "Syntax Error: <errorMessage>"
...
}
```

- API definition: \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-13604 - Governance Authority – receiving feedback about submitting an invalid schema](../README.md) (Epic)

