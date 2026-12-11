<!--
key: SIMPL-12891
type: Epic
summary: Governance Authority - publishing a validated schema
status: Defined
priority: Low
epic_name: Governance Authority - publishing a validated schema
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
components: [Schema Management]
parents: [SIMPL-11328]
children: [SIMPL-19992, SIMPL-20529, SIMPL-20530, SIMPL-21835]
created: 2025-05-05
updated: 2026-12-01
-->

# SIMPL-12891 - Governance Authority - publishing a validated schema

> **Trace:** [BP02C · SIMPL-18787](../../../README.md) (L0) › [SIMPL-11269](../../README.md) (L1) › [SIMPL-11328](../README.md) (L2) › SIMPL-12891 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **Governance Authority - publishing a validated schema**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to publish a validated schema

**so that** the schema is available for the creation and validation of resource descriptions.

Acceptance criteria:

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** the schema is successfully validated

**Then** Simpl publishes the schema in the catalogue making it available for referencing by resource descriptions.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11328 - Governance Authority - publishing a validated schema](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-19992 - API for Subscription Management of Publishing Events](Story-SIMPL-19992/README.md) (Story)
- 🔗 [SIMPL-20529 - \[API\] Governance Authority - change the status of a schema via API](Story-SIMPL-20529/README.md) (Story)
- 🔗 [SIMPL-20530 - \[UI\] Governance Authority changes the status of a schema via UI](Story-SIMPL-20530/README.md) (Story)
- 🔗 [SIMPL-21835 - API for Schema Managament Service Notification and Trigger Schema Update (Catalog)](Story-SIMPL-21835/README.md) (Story)

