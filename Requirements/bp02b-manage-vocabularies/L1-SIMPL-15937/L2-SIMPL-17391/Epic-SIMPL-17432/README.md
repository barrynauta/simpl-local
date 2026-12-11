<!--
key: SIMPL-17432
type: Epic
summary: The Governance Authority assigns a version to a vocabulary during publication
status: Defined
priority: Low
epic_name: The Governance Authority assigns a version to a vocabulary during publication
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
parents: [SIMPL-17391]
children: [SIMPL-18189, SIMPL-18190]
created: 2025-08-26
updated: 2026-12-01
-->

# SIMPL-17432 - The Governance Authority assigns a version to a vocabulary during publication

> **Trace:** [BP02B · SIMPL-18786](../../../README.md) (L0) › [SIMPL-15937](../../README.md) (L1) › [SIMPL-17391](../README.md) (L2) › SIMPL-17432 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **The Governance Authority assigns a version to a vocabulary during publication**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** a version to be automatically assigned to a vocabulary at the moment of its publication,

**So that** I can ensure each published vocabulary version is uniquely identified, traceable, and supports backward compatibility.

---

**Acceptance Criteria:**

**Initial Publication**

**Given** a vocabulary is being published for the first time

**When** the publication is automatically triggered after successful validation

**Then** the system assigns an initial version identifier as part of the publication process

**Subsequent Updates**

**Given** a new version of a previously published vocabulary is being published

**When** the publication is automatically triggered after successful validation

**Then** the system automatically generates a new version identifier

**And** assigns it to the updated vocabulary as part of the publication process

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-17391 - The Governance Authority versions a new vocabulary or a new version of a vocabulary](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-18189 - Automatic versioning of vocabularies via UI](Story-SIMPL-18189/README.md) (Story)
- 🔗 [SIMPL-18190 - Automatic versioning of vocabularies via API](Story-SIMPL-18190/README.md) (Story)

