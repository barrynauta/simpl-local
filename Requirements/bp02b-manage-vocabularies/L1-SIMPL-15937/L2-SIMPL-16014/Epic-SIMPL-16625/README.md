<!--
key: SIMPL-16625
type: Epic
summary: The Governance Authority publishes a validated vocabulary
status: Defined
priority: Low
epic_name: The Governance Authority publishes a validated vocabulary
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
parents: [SIMPL-16014]
children: [SIMPL-18186, SIMPL-18187]
created: 2025-08-04
updated: 2026-12-01
-->

# SIMPL-16625 - The Governance Authority publishes a validated vocabulary

> **Trace:** [BP02B · SIMPL-18786](../../../README.md) (L0) › [SIMPL-15937](../../README.md) (L1) › [SIMPL-16014](../README.md) (L2) › SIMPL-16625 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **The Governance Authority publishes a validated vocabulary**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** a validated vocabulary version to be automatically published,

**so that** it becomes available for use in schemas, other structured data assets, or as a reference in other vocabularies.

---

**Acceptance Criteria**:

**Given** I am authenticated as a Governance Authority user with a role authorising vocabulary management

**And** I have submitted a valid vocabulary (version)

**When** Simpl-Open validates the vocabulary (version)

**Then** Simpl-Open publishes the vocabulary (version) automatically

**And** the vocabulary (version) is available for reference in other vocabularies, schemas, or structured data assets

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16014 - The Governance Authority publishes a new vocabulary or a new version of a vocabulary](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-18186 - Automatic publication of vocabularies UI](Story-SIMPL-18186/README.md) (Story)
- 🔗 [SIMPL-18187 - Publish vocabulary via API](Story-SIMPL-18187/README.md) (Story)

