<!--
key: SIMPL-12886
type: Epic
summary: "Governance Authority – revoking a schema via UI and API"
status: In Progress
priority: Low
epic_name: "Governance Authority – revoking a schema via UI and API"
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
components: [Schema Management]
parents: [SIMPL-11320]
children: [SIMPL-13360, SIMPL-13361]
created: 2025-05-05
updated: 2026-12-01
-->

# SIMPL-12886 - Governance Authority – revoking a schema via UI and API

> **Trace:** [BP02C · SIMPL-18787](../../../README.md) (L0) › [SIMPL-11267](../../README.md) (L1) › [SIMPL-11320](../README.md) (L2) › SIMPL-12886 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **Governance Authority – revoking a schema via UI and API**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to revoke a schema via a UI or an API,

**so that** I can prevent the creation of a new resource description based on that schema.

Acceptance criteria:

**Given** I am authenticated as a Governance Authority user, with a role authorising schema management

**When** I provide a schema to be revoked

**Then** Simpl sets the schema as revoked.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11320 - Governance Authority – revoking a schema](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-13360 - Governance Authority – revoking a schema via API](Story-SIMPL-13360/README.md) (Story)
- 🔗 [SIMPL-13361 - \[UI\] Governance Authority revoking a schema via UI](Story-SIMPL-13361/README.md) (Story)

