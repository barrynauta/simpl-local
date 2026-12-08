<!--
key: SIMPL-16584
type: Epic
summary: The Governance Authority consults the version history of a vocabulary via UI and API
status: Defined
priority: Low
epic_name: The Governance Authority consults the version history of a vocabulary via UI and API
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
parents: [SIMPL-16810]
children: [SIMPL-18167, SIMPL-18168]
created: 2025-08-04
updated: 2026-12-07
-->

# SIMPL-16584 - The Governance Authority consults the version history of a vocabulary via UI and API

> **Trace:** [BP02B · SIMPL-18786](../../../README.md) (L0) › [SIMPL-15931](../../README.md) (L1) › [SIMPL-16810](../README.md) (L2) › SIMPL-16584 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **The Governance Authority consults the version history of a vocabulary via UI and API**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to consult the version history of a selected vocabulary via the UI or API,

**so that** I can understand the evolution of the vocabulary over time.

---

**Acceptance Criteria**:

**Given** I am authenticated as a Governance Authority user with a role authorising vocabulary management,

**When** I request the version history of a vocabulary via the UI or the API,

**Then** Simpl returns its complete version history, including version numbers, statuses, creation dates, and descriptions.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16810 - The Governance Authority consults the version history of a vocabulary](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-18167 - View version history of a vocabulary in the UI](Story-SIMPL-18167/README.md) (Story)
- 🔗 [SIMPL-18168 - Retrieve version history of a vocabulary via API](Story-SIMPL-18168/README.md) (Story)

