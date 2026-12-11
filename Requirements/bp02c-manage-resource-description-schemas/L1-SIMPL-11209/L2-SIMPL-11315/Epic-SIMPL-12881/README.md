<!--
key: SIMPL-12881
type: Epic
summary: Governance Authority - retrieving details of a schema via UI and API
status: In Progress
priority: Low
epic_name: Governance Authority - retrieving details of a schema via UI and API
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
components: [Schema Management]
parents: [SIMPL-11315]
children: [SIMPL-13364, SIMPL-13365]
created: 2025-05-05
updated: 2026-12-01
-->

# SIMPL-12881 - Governance Authority - retrieving details of a schema via UI and API

> **Trace:** [BP02C · SIMPL-18787](../../../README.md) (L0) › [SIMPL-11209](../../README.md) (L1) › [SIMPL-11315](../README.md) (L2) › SIMPL-12881 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **Governance Authority - retrieving details of a schema via UI and API**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to retrieve the details of an existing version of a schema via a UI or an API,

**so that** I can modify and use it to create a new version.

Acceptance criteria:

**Given** I am authenticated as a Governance Authority user with a role authorising schema management

**And** the schema version I request exists and I have permission to access it

**When** I request the details of a specific schema version via the UI or the API

**Then** Simpl returns the complete details of the requested schema version ( in a structured format), allowing me to review and reuse its content to initiate the creation of a new schema version

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11315 - Governance Authority – retrieving schemas and schema versions](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-13364 - Governance Authority - retrieving details of a schema version via API](Story-SIMPL-13364/README.md) (Story)
- 🔗 [SIMPL-13365 - Governance Authority - retrieving details of a schema version via a UI](Story-SIMPL-13365/README.md) (Story)

