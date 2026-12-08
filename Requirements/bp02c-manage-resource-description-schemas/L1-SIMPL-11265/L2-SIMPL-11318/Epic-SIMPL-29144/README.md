<!--
key: SIMPL-29144
type: Epic
summary: A Governance Authority provides a new version of a federated search schema
status: In Progress
priority: Low
epic_name: A Governance Authority provides a new version of a federated search schema
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
parents: [SIMPL-11318]
children: [SIMPL-30850, SIMPL-31817, SIMPL-32807, SIMPL-32808]
created: 2026-06-25
updated: 2026-12-03
-->

# SIMPL-29144 - A Governance Authority provides a new version of a federated search schema

> **Trace:** [BP02C · SIMPL-18787](../../../README.md) (L0) › [SIMPL-11265](../../README.md) (L1) › [SIMPL-11318](../README.md) (L2) › SIMPL-29144 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **A Governance Authority provides a new version of a federated search schema**

<!-- field: description -->
## Description

**As a** Governance Authority

**I want** to create via a UI or an API, a new version of a federated search schema by providing a comprehensive and structured definition, detailing its properties, data types, constraints, validation rules, and any relationships or dependencies.

**so that** I can ensure Consumers of my data space can perform advanced search in catalogues of federated data spaces

Acceptance criteria:

**Given** I am authenticated as a Governance Authority user, with a role authorising schema management

**When** I create a new version of a federated search schema via UI or API

**Then** Simpl shall allow me to provide the schema properties, their data types, constraints, validation rules and any relationships or dependencies for further validation and storage.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11318 - Governance Authority – creating a new version of an existing schema for a resource type](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-30850 - \[UI\] Trusted GA create new version of federated search schema via UI](Story-SIMPL-30850/README.md) (Story)
- 🔗 [SIMPL-31817 - GA create new version of federated search schema via API](Story-SIMPL-31817/README.md) (Story)
- 🔗 [SIMPL-32807 - \[ENHANCE\] - Governance Authority – providing details of a new version of an existing schema via API](Story-SIMPL-32807/README.md) (Story)
- 🔗 [SIMPL-32808 - \[ENHANCE\]\[UI\] - Governance Authority – providing details of a new version of an existing schema via UI](Story-SIMPL-32808/README.md) (Story)

