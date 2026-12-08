<!--
key: SIMPL-14703
type: Story
summary: "Governance Authority – validating a schema’s syntax and ensuring default properties"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "No"
components: [Schema Management]
parents: [SIMPL-13598]
created: 2025-06-26
updated: 2026-12-01
-->

# SIMPL-14703 - Governance Authority – validating a schema’s syntax and ensuring default properties

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11268](../../../README.md) (L1) › [SIMPL-11323](../../README.md) (L2) › [SIMPL-13598](../README.md) (Epic) › SIMPL-14703 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to validate a schema by performing syntax checks and ensuring the presence of default properties

**so that I** can ensure the structural correctness of the schema and Simpl’s default properties are correctly applied.

Acceptance criteria:

Positive scenario

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**And** I submit a new schema,

**When** Simpl validates the structural correctness of the schema

**And** Simpl verifies the presence of the default properties

**Then** Simpl creates the new schema.

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**And** I submit a new version of an existing schema,

**When** Simpl validates the structural correctness of the schema

**And** Simpl verifies the presence of the default properties

**Then** Simpl creates the new version of the existing schema.

Negative scenario

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**And** I submit a new schema,

**When** Simpl does not validate the structural correctness of the schema

**Or** Simpl does not verify the presence of the default properties

**Then** Simpl does not create the new schema.

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**And** I submit a new version of an existing schema,

**When** Simpl does not validate the structural correctness of the schema

**Or** Simpl does not verify the presence of the default properties

**Then** Simpl does not create the new version of the schema.

- **Technical Info**: Important links to start to develop or helpful data.

**Additional Notes**: If is necessary mention somebody or relate important things inside the U.S.

Default Properties are in this ticket: \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-13598 - Governance Authority – validating a schema’s syntax and ensuring default properties](../README.md) (Epic)

