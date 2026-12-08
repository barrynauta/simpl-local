<!--
key: SIMPL-16591
type: Epic
summary: The Governance Authority consults an overview of vocabularies via the UI and API
status: Defined
priority: Low
epic_name: The Governance Authority consults an overview of vocabularies via the UI and API
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
parents: [SIMPL-16001]
children: [SIMPL-18161, SIMPL-18162, SIMPL-18163, SIMPL-18164]
created: 2025-08-04
updated: 2026-12-01
-->

# SIMPL-16591 - The Governance Authority consults an overview of vocabularies via the UI and API

> **Trace:** [BP02B · SIMPL-18786](../../../README.md) (L0) › [SIMPL-15931](../../README.md) (L1) › [SIMPL-16001](../README.md) (L2) › SIMPL-16591 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **The Governance Authority consults an overview of vocabularies via the UI and API**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** retrieve all vocabularies and their current versions via a UI or an API,

**so that** I can review the vocabularies and their current versions.

---

**Acceptance Criteria**:

**Given** I am authenticated as a Governance Authority user with a role authorising vocabulary management

**When** I request to retrieve all vocabularies with their current versions via the UI or the API

**Then** Simpl returns a list of all existing vocabularies and their current versions, with options to sort and filter the results.

**Given** I am authenticated as a Governance Authority user with a role authorising vocabulary management

**And** I have access to the vocabulary list via the UI or API

**When** I apply sorting or filtering options

**Then** Simpl returns the filtered data according to the sorting and filtering logic defined in the UI guidelines.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16001 - The Governance Authority consults an overview of the existing vocabularies](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-18161 - View All vocabularies and their definitions via UI](Story-SIMPL-18161/README.md) (Story)
- 🔗 [SIMPL-18162 - Retrieve metadata of all vocabularies via API](Story-SIMPL-18162/README.md) (Story)
- 🔗 [SIMPL-18163 - Sort and filter vocabulary list via UI](Story-SIMPL-18163/README.md) (Story)
- 🔗 [SIMPL-18164 - Apply filters and sorting via vocabulary list API](Story-SIMPL-18164/README.md) (Story)

