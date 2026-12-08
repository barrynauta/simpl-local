<!--
key: SIMPL-16592
type: Epic
summary: The Governance Authority creates a new vocabulary via UI or API
status: Defined
priority: Low
epic_name: The Governance Authority creates a new vocabulary via UI or API
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
parents: [SIMPL-16004]
children: [SIMPL-393, SIMPL-18169, SIMPL-18170]
created: 2025-08-04
updated: 2026-12-01
-->

# SIMPL-16592 - The Governance Authority creates a new vocabulary via UI or API

> **Trace:** [BP02B · SIMPL-18786](../../../README.md) (L0) › [SIMPL-15933](../../README.md) (L1) › [SIMPL-16004](../README.md) (L2) › SIMPL-16592 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **The Governance Authority creates a new vocabulary via UI or API**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** create a new vocabulary via a UI or an API by providing its definition, core vocabulary terms, and associated metadata (such as name, version, description, and status),

**so that** I can establish standard terminology within the data space with clear context and governance.

---

**Acceptance Criteria**:

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising vocabulary management

**When** I create a new vocabulary via UI or API

**Then** I can provide:

- Vocabulary name
- Version
- Description
- Status
- Definition / scope
- Core vocabulary terms (including term name, definition, and optional attributes such as code or identifier)

**And** the system validates the provided input (e.g., mandatory fields, version format, uniqueness constraints)

**And** the system stores the vocabulary, its terms, and associated metadata successfully.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16004 - The Governance Authority creates a new vocabulary](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-393 - Provide CPS (Core Public Services) vocabulary](Story-SIMPL-393/README.md) (Story)
- 🔗 [SIMPL-18169 - Create a new vocabulary via UI](Story-SIMPL-18169/README.md) (Story)
- 🔗 [SIMPL-18170 - Create a new vocabulary via API](Story-SIMPL-18170/README.md) (Story)

