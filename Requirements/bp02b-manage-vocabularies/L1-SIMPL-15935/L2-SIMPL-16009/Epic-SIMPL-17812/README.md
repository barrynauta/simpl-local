<!--
key: SIMPL-17812
type: Epic
summary: The Governance Authority discourages use of deprecated vocabularies
status: Defined
priority: Low
epic_name: The Governance Authority discourages use of deprecated vocabularies
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
parents: [SIMPL-16009]
children: [SIMPL-18178, SIMPL-18559]
created: 2025-09-05
updated: 2026-12-01
-->

# SIMPL-17812 - The Governance Authority discourages use of deprecated vocabularies

> **Trace:** [BP02B · SIMPL-18786](../../../README.md) (L0) › [SIMPL-15935](../../README.md) (L1) › [SIMPL-16009](../README.md) (L2) › SIMPL-17812 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **The Governance Authority discourages use of deprecated vocabularies**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** discourage referencing deprecated vocabularies when creating, for example, other vocabularies or schemas,

**so that** I can promote the use of current and validated vocabularies, ensuring consistency and alignment with the latest standards within the data space.

---

**Acceptance Criteria**:

**Given** a vocabulary is marked as deprecated,

**When** a user attempts to refer to that vocabulary while creating, for example, another vocabulary or schema,

**Then** Simpl must warn the user with a clear message indicating that the vocabulary is deprecated.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16009 - The Governance Authority deprecates a vocabulary](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-18178 - Warning on deprecated vocabularies in Vocabulary Management UI](Story-SIMPL-18178/README.md) (Story)
- 🔗 [SIMPL-18559 - Warning on deprecated vocabulary versions in Vocabulary History UI](Story-SIMPL-18559/README.md) (Story)

