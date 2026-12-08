<!--
key: SIMPL-12883
type: Epic
summary: "Governance Authority – providing details of a new resource description schema via UI and API"
status: Defined
priority: Low
epic_name: "Governance Authority – providing details of a new resource description schema via UI and API"
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
components: [Schema Management]
parents: [SIMPL-11316]
children: [SIMPL-224, SIMPL-13353, SIMPL-13355, SIMPL-20686]
created: 2025-05-05
updated: 2026-12-01
-->

# SIMPL-12883 - Governance Authority – providing details of a new resource description schema via UI and API

> **Trace:** [BP02C · SIMPL-18787](../../../README.md) (L0) › [SIMPL-11264](../../README.md) (L1) › [SIMPL-11316](../README.md) (L2) › SIMPL-12883 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **Governance Authority – providing details of a new resource description schema via UI and API**

<!-- field: description -->
## Description

**As a** Governance Authority

**I want** to create via a UI or an API, a new resource description schema for a specific resource type,  by providing a comprehensive and structured definition, detailing its properties, data types, constraints, validation rules, and any relationships or dependencies.

**so that** I can ensure alignment of resource descriptions published in my catalogue with the standards and rules that I want to impose.

**Acceptance criteria:**

**Given** I am authenticated as a Governance Authority user, with a role authorising schema management

**When** I create a resource description schema for a new resource type via UI or API

**Then** Simpl shall allow me to provide the schema properties, their data types, constraints, validation rules and any relationships or dependencies for further validation and storage.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11316 - Governance Authority – creating a new schema for a new resource type](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-224 - Integrate the Schema Creation with the Frontend](Story-SIMPL-224/README.md) (Story)
- 🔗 [SIMPL-13353 - Governance Authority – providing details of a new schema via an API](Story-SIMPL-13353/README.md) (Story)
- 🔗 [SIMPL-13355 - Governance Authority – providing details of a new schema via a UI](Story-SIMPL-13355/README.md) (Story)
- 🔗 [SIMPL-20686 - Automatic status assignment when creating schemas by resourceType](Story-SIMPL-20686/README.md) (Story)

