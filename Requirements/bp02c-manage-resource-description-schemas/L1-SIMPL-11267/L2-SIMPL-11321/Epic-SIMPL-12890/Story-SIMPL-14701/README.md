<!--
key: SIMPL-14701
type: Story
summary: "Governance Authority – retaining revoked schema for referencing where the schema was revoked via UI"
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
components: [Schema Management]
parents: [SIMPL-12890]
created: 2025-06-26
updated: 2026-12-01
-->

# SIMPL-14701 - Governance Authority – retaining revoked schema for referencing where the schema was revoked via UI

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11267](../../../README.md) (L1) › [SIMPL-11321](../../README.md) (L2) › [SIMPL-12890](../README.md) (Epic) › SIMPL-14701 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to retain a revoked schema,

**so that** I can still refer to the schema using it's identifier

#### Acceptance criteria:

**Given** I am authenticated as a Governance Authority user, with a role authorising schema management **and** a resource description in my catalogue refers to a certain schema

**When** I revoke that schema via the UI

**Then** the reference in the published resource description is still valid and retrievable.

#### Technical information

API definition: \[REDACTED\]

Notes:

The functionality for this exists and doesn't need implementation, but as a requirement we need to make sure we have test cases covering this.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-12890 - Governance Authority – retaining revoked schema for referencing](../README.md) (Epic)

