<!--
key: SIMPL-16581
type: Epic
summary: The Governance Authority retrieves details of a vocabulary via UI and API
status: Defined
priority: Low
epic_name: The Governance Authority retrieves details of a vocabulary via UI and API
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
parents: [SIMPL-16809]
children: [SIMPL-18165, SIMPL-18166, SIMPL-18452]
created: 2025-08-04
updated: 2026-12-01
-->

# SIMPL-16581 - The Governance Authority retrieves details of a vocabulary via UI and API

> **Trace:** [BP02B · SIMPL-18786](../../../README.md) (L0) › [SIMPL-15931](../../README.md) (L1) › [SIMPL-16809](../README.md) (L2) › SIMPL-16581 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **The Governance Authority retrieves details of a vocabulary via UI and API**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** retrieve the details of an existing vocabulary version via the UI or API,

**so that** I can review its structure and content and initiate the creation of a new version based on it.

---

**Acceptance Criteria**:

**Given** I am authenticated as a Governance Authority user with a role authorising vocabulary management

**And** the vocabulary version I request exists

**When** I request the details of a vocabulary via the UI or the API

**Then** Simpl returns the details of the vocabulary version.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16809 - The Governance Authority consults a vocabulary](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-18165 - Download and view full details of the newest vocabulary version in the UI](Story-SIMPL-18165/README.md) (Story)
- 🔗 [SIMPL-18166 - Retrieve full details of a vocabulary version via API](Story-SIMPL-18166/README.md) (Story)
- 🔗 [SIMPL-18452 - Download and view full details of all vocabulary versions in the UI](Story-SIMPL-18452/README.md) (Story)

