<!--
key: SIMPL-30838
type: Epic
summary: "Governance Authority - retrieving schemas and their versions via UI and API [Extension]"
status: In Progress
priority: Low
epic_name: "Governance Authority - retrieving schemas and their versions via UI and API [Extension]"
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
parents: [SIMPL-11315]
children: [SIMPL-32258, SIMPL-32259, SIMPL-32786, SIMPL-32787, SIMPL-32788, SIMPL-32790]
created: 2026-07-28
updated: 2026-12-03
-->

# SIMPL-30838 - Governance Authority - retrieving schemas and their versions via UI and API [Extension]

> **Trace:** [BP02C · SIMPL-18787](../../../README.md) (L0) › [SIMPL-11209](../../README.md) (L1) › [SIMPL-11315](../README.md) (L2) › SIMPL-30838 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **Governance Authority - retrieving schemas and their versions via UI and API \[Extension\]**

<!-- field: description -->
## Description

When retrieving the available schemas, the schema type should be returned which can be: 'Resource description schema' or 'Federated search schema'.

**As a** Governance Authority,

**I want** to retrieve all schemas and all versions of them via a UI or an API,

**so that** I can review the schemas and their versions.

**Acceptance criteria**

**Given** I am authenticated as a Governance Authority user, with a role authorising schema management

**When** I request to retrieve all schemas and all versions of them via the UI or the API

**Then** Simpl-Open returns a list containing all existing versions of all schemas for each schema type.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11315 - Governance Authority – retrieving schemas and schema versions](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-32258 - Governance Authority - retrieving list of schemas via API \[Extension\]](Story-SIMPL-32258/README.md) (Story)
- 🔗 [SIMPL-32259 - \[UI\] Governance Authority - retrieving list of schemas via UI \[Extension\]](Story-SIMPL-32259/README.md) (Story)
- 🔗 [SIMPL-32786 - ENHANCE - Governance Authority - retrieving metadata for all versions of a schema via API](Story-SIMPL-32786/README.md) (Story)
- 🔗 [SIMPL-32787 - \[ENHANCE\]\[UI\] - Governance Authority - retrieving metadata for all versions of a schema via UI](Story-SIMPL-32787/README.md) (Story)
- 🔗 [SIMPL-32788 - \[ENHANCE\] - Governance Authority - retrieving the contents of the latest version of a schema via API](Story-SIMPL-32788/README.md) (Story)
- 🔗 [SIMPL-32790 - \[ENHANCE\]\[UI\] - Governance Authority - retrieving a list of all schemas metadata and displaying them in UI](Story-SIMPL-32790/README.md) (Story)

