<!--
key: SIMPL-29148
type: Epic
summary: "A Governance Authority provides a federated search schema"
status: In Progress
priority: Low
epic_name: "A Governance Authority provides a federated search schema"
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
parents: [SIMPL-11316]
children: [SIMPL-31815, SIMPL-31816, SIMPL-32800, SIMPL-32801, SIMPL-32802, SIMPL-33537, SIMPL-33694]
created: 2026-06-25
updated: 2026-12-03
-->

# SIMPL-29148 - A Governance Authority provides a federated search schema

> **Trace:** [BP02C · SIMPL-18787](../../../README.md) (L0) › [SIMPL-11264](../../README.md) (L1) › [SIMPL-11316](../README.md) (L2) › SIMPL-29148 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **A Governance Authority provides a federated search schema**

<!-- field: description -->
## Description

**As a** Governance Authority

**I want** to create via a UI or an API, a federated search schema by providing a comprehensive and structured definition, detailing its properties, data types, constraints, validation rules, and any relationships or dependencies.

**so that** I can ensure Consumers of my data space can perform advanced search in catalogues of federated data spaces

**Acceptance criteria**

**Given** I am authenticated as a Governance Authority user, with a role authorising schema management

**When** I create a federated search schema via UI or API

**Then** Simpl shall allow me to provide the schema properties, their data types, constraints, validation rules and any relationships or dependencies for further validation and storage.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11316 - Governance Authority – creating a new schema for a new resource type](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31815 - GA defines federated Search Schema via API](Story-SIMPL-31815/README.md) (Story)
- 🔗 [SIMPL-31816 - \[UI\] Trusted GA defines federated Search Schema via UI](Story-SIMPL-31816/README.md) (Story)
- 🔗 [SIMPL-32800 - \[ENHANCE\]\[UI\] - Governance Authority – providing details of a new schema via a UI](Story-SIMPL-32800/README.md) (Story)
- 🔗 [SIMPL-32801 - \[ENHANCE\] - Automatic status assignment when creating schemas by resourceType](Story-SIMPL-32801/README.md) (Story)
- 🔗 [SIMPL-32802 - \[ENHANCE\] - Governance Authority – providing details of a new schema via an API](Story-SIMPL-32802/README.md) (Story)
- 🔗 [SIMPL-33537 - \[API Implementation\] - API to manage federated Search Schema](Story-SIMPL-33537/README.md) (Story)
- 🔗 [SIMPL-33694 - Governance Authority notifies Providers about schema changes only for RESOURCE schemas](Story-SIMPL-33694/README.md) (Story)

