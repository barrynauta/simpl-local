<!--
key: SIMPL-12187
type: Epic
summary: Governance Authority - retrieving schemas and their versions via UI and API
status: In Progress
priority: Low
epic_name: Governance Authority - retrieving schemas and their versions via UI and API
requirement_type: [Functional]
components: [Schema Management]
parents: [SIMPL-11315]
children: [SIMPL-13343, SIMPL-13345, SIMPL-13346, SIMPL-13347, SIMPL-15837, SIMPL-20067]
created: 2025-04-08
updated: 2026-12-01
-->

# SIMPL-12187 - Governance Authority - retrieving schemas and their versions via UI and API

> **Trace:** [BP02C · SIMPL-18787](../../../README.md) (L0) › [SIMPL-11209](../../README.md) (L1) › [SIMPL-11315](../README.md) (L2) › SIMPL-12187 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Governance Authority - retrieving schemas and their versions via UI and API**

<!-- field: description -->
## Description

**What**:

**As a** Governance Authority,

**I want** to retrieve all schemas and all versions of them via a UI or an API,

**so that** I can review the schemas and their versions.

**Acceptance criteria**

**Given** I am authenticated as a Governance Authority user, with a role authorising schema management

**When** I request to retrieve all schemas and all versions of them via the UI or the API

**Then** Simpl returns a list containing all existing versions of all schemas.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11315 - Governance Authority – retrieving schemas and schema versions](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-13343 - Governance Authority - retrieving a list of all schemas metadata via API](Story-SIMPL-13343/README.md) (Story)
- 🔗 [SIMPL-13345 - Governance Authority - retrieving metadata for all versions of a schema via API](Story-SIMPL-13345/README.md) (Story)
- 🔗 [SIMPL-13346 - Governance Authority - retrieving metadata for all versions of a schema via UI](Story-SIMPL-13346/README.md) (Story)
- 🔗 [SIMPL-13347 - Governance Authority - retrieving the contents of the latest version of a schema via API](Story-SIMPL-13347/README.md) (Story)
- 🔗 [SIMPL-15837 - Governance Authority - retrieving a list of all schemas metadata and displaying them in UI](Story-SIMPL-15837/README.md) (Story)
- 🔗 [SIMPL-20067 - \[UI\] Governance Authority retrieving the contents of latest version of a schema via UI](Story-SIMPL-20067/README.md) (Story)

