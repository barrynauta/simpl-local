<!--
key: SIMPL-17723
type: Epic
summary: The Governance Authority creates a new version of a vocabulary via UI and API
status: Defined
priority: Low
epic_name: The Governance Authority creates a new version of a vocabulary via UI and API
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
parents: [SIMPL-16006]
children: [SIMPL-18172, SIMPL-18173]
created: 2025-09-03
updated: 2026-12-01
-->

# SIMPL-17723 - The Governance Authority creates a new version of a vocabulary via UI and API

> **Trace:** [BP02B · SIMPL-18786](../../../README.md) (L0) › [SIMPL-15934](../../README.md) (L1) › [SIMPL-16006](../README.md) (L2) › SIMPL-17723 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **The Governance Authority creates a new version of a vocabulary via UI and API**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** create a new version of an existing vocabulary via the UI or API by modifying its definition, vocabulary contents, and metadata,

**so that** I can maintain, adapt, and evolve vocabulary content in line with evolving data space requirements.

---

**Acceptance Criteria**:

**Given** I am authenticated as a Governance Authority user with a role authorising vocabulary management

**When** I create a new version of an existing vocabulary via UI or API

**Then** Simpl-Open provides a way to submit the updated vocabulary contents and associated metadata for the new version

**And** Simpl-Open stores the new version (including both vocabulary contents and metadata) in a state pending further validation.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16006 - The Governance Authority creates a new version of a vocabulary](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-18172 - Create a new version of a vocabulary via UI](Story-SIMPL-18172/README.md) (Story)
- 🔗 [SIMPL-18173 - Create a new version of a vocabulary via API](Story-SIMPL-18173/README.md) (Story)

