<!--
key: SIMPL-14354
type: Story
summary: "Governance Authority – retaining revoked schema for referencing where the schema was revoked via API"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
components: [Schema Management]
parents: [SIMPL-12890]
created: 2025-06-17
updated: 2026-12-01
-->

# SIMPL-14354 - Governance Authority – retaining revoked schema for referencing where the schema was revoked via API

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11267](../../../README.md) (L1) › [SIMPL-11321](../../README.md) (L2) › [SIMPL-12890](../README.md) (Epic) › SIMPL-14354 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to retain a revoked schema,

**so that** I can still refer to the schema using it's identifier

#### Acceptance criteria:

**Given** I am authenticated as a Governance Authority user, with a role authorising schema management

**and** a schema has been revoked

**When** I retrieve, via API, that schema using its identifier

**Then** the schema and its properties are returned

#### Note:

The API behavior is already determined and set with the API definition story and the API implementation story for publish/revocation. This scenario covers an internal logic requirement that when a schema is revoked it's still persisted - it does not change the API behavior and data model that would need additional testing from that point of view

#### Technical information

API definition: \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-12890 - Governance Authority – retaining revoked schema for referencing](../README.md) (Epic)

