<!--
key: SIMPL-12890
type: Epic
summary: "Governance Authority – retaining revoked schema for referencing"
status: Defined
priority: Low
epic_name: "Governance Authority – retaining revoked schema for referencing"
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
components: [Schema Management]
parents: [SIMPL-11321]
children: [SIMPL-14354, SIMPL-14701]
created: 2025-05-05
updated: 2026-12-03
-->

# SIMPL-12890 - Governance Authority – retaining revoked schema for referencing

> **Trace:** [BP02C · SIMPL-18787](../../../README.md) (L0) › [SIMPL-11267](../../README.md) (L1) › [SIMPL-11321](../README.md) (L2) › SIMPL-12890 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **Governance Authority – retaining revoked schema for referencing**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to retain a revoked schema,

**so that** I can ensure that the existing resource descriptions still can reference it.

Acceptance criteria:

**Given** I am authenticated as a Governance Authority user, with a role authorising schema management **and** a resource description in my catalogue refers to a certain schema

**When** I revoke that schema via the UI or the API

**Then** the reference in the published resource description is still valid and retrievable.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11321 - Governance Authority – retaining a revoked schema for existing resource descriptions](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-14354 - Governance Authority – retaining revoked schema for referencing where the schema was revoked via API](Story-SIMPL-14354/README.md) (Story)
- 🔗 [SIMPL-14701 - Governance Authority – retaining revoked schema for referencing where the schema was revoked via UI](Story-SIMPL-14701/README.md) (Story)

