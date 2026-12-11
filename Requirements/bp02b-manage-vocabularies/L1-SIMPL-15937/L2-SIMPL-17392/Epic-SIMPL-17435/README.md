<!--
key: SIMPL-17435
type: Epic
summary: The Governance Authority deprecates previous versions of vocabularies
status: Defined
priority: Low
epic_name: The Governance Authority deprecates previous versions of vocabularies
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
parents: [SIMPL-17392]
children: [SIMPL-18191]
created: 2025-08-26
updated: 2026-12-01
-->

# SIMPL-17435 - The Governance Authority deprecates previous versions of vocabularies

> **Trace:** [BP02B · SIMPL-18786](../../../README.md) (L0) › [SIMPL-15937](../../README.md) (L1) › [SIMPL-17392](../README.md) (L2) › SIMPL-17435 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **The Governance Authority deprecates previous versions of vocabularies**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** automatically deprecate the previously published version of a vocabulary when a new version is published,

**so that** I can discourage the use of outdated vocabularies while they still remain referenceable in existing or newly created vocabularies, schemas or other data assets

---

**Acceptance Criteria:**

**Given** a new version of a vocabulary has been successfully published,

**when** the system detects a previously published version,

**then** it automatically marks the older version as deprecated.

**Given** a vocabulary version is deprecated,

**when** it is referenced by existing schemas or vocabularies,

**then** the system ensures the deprecated version remains accessible and referenceable.

**Given** a user accesses the vocabulary registry via the UI or API,

**when** a vocabulary version is deprecated,

**then** it is clearly labeled as deprecated with appropriate metadata and a link to the latest version.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-17392 - The Governance Authority deprecates the previously published version of a vocabulary](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-18191 - Automatic deprecation of previous vocabulary version UI](Story-SIMPL-18191/README.md) (Story)

