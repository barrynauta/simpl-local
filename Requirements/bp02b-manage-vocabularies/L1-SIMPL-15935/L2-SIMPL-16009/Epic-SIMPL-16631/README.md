<!--
key: SIMPL-16631
type: Epic
summary: The Governance Authority deprecates a vocabulary via UI and API
status: Defined
priority: Low
epic_name: The Governance Authority deprecates a vocabulary via UI and API
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
parents: [SIMPL-16009]
children: [SIMPL-18174, SIMPL-18175]
created: 2025-08-04
updated: 2026-12-01
-->

# SIMPL-16631 - The Governance Authority deprecates a vocabulary via UI and API

> **Trace:** [BP02B · SIMPL-18786](../../../README.md) (L0) › [SIMPL-15935](../../README.md) (L1) › [SIMPL-16009](../README.md) (L2) › SIMPL-16631 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **The Governance Authority deprecates a vocabulary via UI and API**

<!-- field: description -->
## Description

**As a** Governance Authority

**I want to** deprecate a vocabulary using the UI or API

**so that** I can discourage its future reference in, for example, other vocabularies and schemas, without completely blocking it.

*Deprecating a vocabulary ensures it is not actively used going forward, while still keeping it in the system to preserve historical context and maintain traceability.*

---

**Acceptance Criteria**:

**Given** I am authenticated as a Governance Authority user with a role authorising vocabulary management

**When** I deprecate a vocabulary via the UI or API

**Then** Simpl sets the vocabulary status as "deprecated"

**And** discourages its use in new references (e.g., other vocabularies and schemas) without completely blocking it

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16009 - The Governance Authority deprecates a vocabulary](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-18174 - Update vocabulary status via UI](Story-SIMPL-18174/README.md) (Story)
- 🔗 [SIMPL-18175 - Update vocabulary status via API](Story-SIMPL-18175/README.md) (Story)

