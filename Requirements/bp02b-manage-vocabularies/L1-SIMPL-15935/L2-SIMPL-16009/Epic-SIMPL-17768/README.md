<!--
key: SIMPL-17768
type: Epic
summary: The Governance Authority retains deprecated vocabularies for referencing
status: Defined
priority: Low
epic_name: The Governance Authority retains deprecated vocabularies for referencing
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
parents: [SIMPL-16009]
children: [SIMPL-18176, SIMPL-18177]
created: 2025-09-04
updated: 2026-12-07
-->

# SIMPL-17768 - The Governance Authority retains deprecated vocabularies for referencing

> **Trace:** [BP02B · SIMPL-18786](../../../README.md) (L0) › [SIMPL-15935](../../README.md) (L1) › [SIMPL-16009](../README.md) (L2) › SIMPL-17768 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **The Governance Authority retains deprecated vocabularies for referencing**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** retain access to deprecated vocabularies,

**so that** any existing schemas or resources that reference them remain valid and functional within the data space.

*Retaining deprecated vocabularies should ensure backward compatibility and data integrity, allowing ongoing use of established resources without requiring immediate changes to their dependencies.*

---

**Acceptance Criteria**:

**Given** I am authenticated as a Governance Authority user with a role authorising vocabulary management

**And** a vocabulary is deprecated

**When** the vocabulary is referenced by existing schemas or resources

**Then** the reference remains valid and accessible.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16009 - The Governance Authority deprecates a vocabulary](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-18176 - Access deprecated vocabulary versions in UI](Story-SIMPL-18176/README.md) (Story)
- 🔗 [SIMPL-18177 - Access deprecated vocabulariy versions via API](Story-SIMPL-18177/README.md) (Story)

