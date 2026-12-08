<!--
key: SIMPL-12884
type: Epic
summary: "Governance Authority – providing details of a new version of an existing resource description schema via UI and API"
status: Defined
priority: Low
epic_name: "Governance Authority – providing details of a new version of an existing resource description schema via UI and API"
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
components: [Schema Management]
parents: [SIMPL-11318]
children: [SIMPL-13357, SIMPL-13358]
created: 2025-05-05
updated: 2026-12-01
-->

# SIMPL-12884 - Governance Authority – providing details of a new version of an existing resource description schema via UI and API

> **Trace:** [BP02C · SIMPL-18787](../../../README.md) (L0) › [SIMPL-11265](../../README.md) (L1) › [SIMPL-11318](../README.md) (L2) › SIMPL-12884 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **Governance Authority – providing details of a new version of an existing resource description schema via UI and API**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to create via a UI or an API, a new version of a resource description schema,  by providing a comprehensive and structured definition, detailing its properties, data types, constraints, validation rules, and any relationships or dependencies.

**so that** I can ensure alignment of resource descriptions published in my catalogue with the standards and rules that I want to impose.

**Acceptance criteria:**

**Given** I am authenticated as a Governance Authority user, with a role authorising schema management

**When** I create a new version of an existing resource description schema via UI or API

**Then** Simpl shall allow me to provide the resource description schema properties, their data types, constraints, validation rules and any relationships or dependencies for further validation and storage.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11318 - Governance Authority – creating a new version of an existing schema for a resource type](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-13357 - Governance Authority – providing details of a new version of an existing schema via API](Story-SIMPL-13357/README.md) (Story)
- 🔗 [SIMPL-13358 - Governance Authority – providing details of a new version of an existing schema via UI](Story-SIMPL-13358/README.md) (Story)

