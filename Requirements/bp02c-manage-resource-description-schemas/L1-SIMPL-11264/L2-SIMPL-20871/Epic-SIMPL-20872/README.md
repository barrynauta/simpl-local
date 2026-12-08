<!--
key: SIMPL-20872
type: Epic
summary: "Governance Authority – automatically assigning initial version number to a new schema using an algorithm"
status: Defined
priority: Low
epic_name: "Governance Authority – automatically assigning initial version number to a new schema using an algorithm"
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
components: [Schema Management]
parents: [SIMPL-20871]
children: [SIMPL-20528]
created: 2025-11-17
updated: 2026-12-01
-->

# SIMPL-20872 - Governance Authority – automatically assigning initial version number to a new schema using an algorithm

> **Trace:** [BP02C · SIMPL-18787](../../../README.md) (L0) › [SIMPL-11264](../../README.md) (L1) › [SIMPL-20871](../README.md) (L2) › SIMPL-20872 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **Governance Authority – automatically assigning initial version number to a new schema using an algorithm**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to automatically assign an initial version number of a new schema using an algorithm

**so that** I can ensure that versioning is consistent, reliable and compliant with pre-defined standards.

Acceptance criteria:

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**And** an algorithm is defined for calculating the version number of a schema

**When** I submit a new schema

**Then** the initial version number of the new schema is automatically calculated by algorithm

**And** the result is assigned to the new schema.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-20871 - The Governance Authority - versions a new schema](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-20528 - Governance Authority automatically assigning an initial version number to new schema based on the applicable versioning algorithm](Story-SIMPL-20528/README.md) (Story)

