<!--
key: SIMPL-16841
type: Epic
summary: The Governance Authority validates the status of vocabularies used in creation of new vocabulary version
status: Defined
priority: Low
epic_name: The Governance Authority validates the status of vocabularies used in creation of new vocabulary version
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
parents: [SIMPL-17528]
children: [SIMPL-18184]
created: 2025-08-08
updated: 2026-12-01
-->

# SIMPL-16841 - The Governance Authority validates the status of vocabularies used in creation of new vocabulary version

> **Trace:** [BP02B · SIMPL-18786](../../../README.md) (L0) › [SIMPL-15936](../../README.md) (L1) › [SIMPL-17528](../README.md) (L2) › SIMPL-16841 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **The Governance Authority validates the status of vocabularies used in creation of new vocabulary version**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** automatically validate the status of vocabularies referred in a new (version of a) vocabulary,

**so that** the use of deprecated vocabularies is discouraged, ensuring the integrity and currency of vocabulary references.

---

**Acceptance Criteria**:

**Positive Scenario – All Referred Vocabularies Are Active**

**Given** I am authenticated as a Governance Authority user with a role authorising vocabulary management

**And** I am in the process of creating a new vocabulary version

**And** I have selected vocabularies for reuse that are all active

**When** Simpl checks the status of each referred vocabulary

**Then** Simpl allows the creation process to continue without warnings

**Negative Scenario – One or More Referred Vocabularies Are Deprecated**

**Given** I am authenticated as a Governance Authority user with a role authorising vocabulary management

**And** I am in the process of creating a new vocabulary version

**And** one or more of the vocabularies I refer to are marked as deprecated

**When** Simpl detects that the status of one or more referred vocabularies is deprecated

**Then** Simpl displays a clear warning discouraging the use of deprecated vocabularies

**And** Simpl allows the creation process to continue without blocking the user

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-17528 - The Governance Authority verifies the status of the vocabularies used to create a new vocabulary or a new version of a vocabulary](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-18184 - Automatic check for deprecated vocabularies during new version creation in UI](Story-SIMPL-18184/README.md) (Story)

