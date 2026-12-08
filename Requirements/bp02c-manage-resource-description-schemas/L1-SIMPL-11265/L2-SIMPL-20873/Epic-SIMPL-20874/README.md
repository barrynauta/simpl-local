<!--
key: SIMPL-20874
type: Epic
summary: "Governance Authority – automatically assigning a version number to new version of a schema using an algorithm"
status: Defined
priority: Low
epic_name: "Governance Authority – automatically assigning a version number to new version of a schema using an algorithm"
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
components: [Schema Management]
parents: [SIMPL-20873]
children: [SIMPL-20534, SIMPL-20770]
created: 2025-11-17
updated: 2026-12-01
-->

# SIMPL-20874 - Governance Authority – automatically assigning a version number to new version of a schema using an algorithm

> **Trace:** [BP02C · SIMPL-18787](../../../README.md) (L0) › [SIMPL-11265](../../README.md) (L1) › [SIMPL-20873](../README.md) (L2) › SIMPL-20874 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **Governance Authority – automatically assigning a version number to new version of a schema using an algorithm**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to automatically assign the version number to a new version of an existing schema using an algorithm

**so that** I can ensure that versioning is consistent, reliable and compliant with pre-defined standards.

Acceptance criteria:

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**And** an schema versioning algorithm is defined

**When** I submit a new version of an existing schema

**Then** the version number of the new version of the schema is automatically calculated by algorithm

**And** the result is assigned to the schema version.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-20873 - The Governance Authority - versions a new version of a schema](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-20534 - Governance Authority automatically assigning the next version number, based on the applicable versioning algorithm](Story-SIMPL-20534/README.md) (Story)
- 🔗 [SIMPL-20770 - \[UI\] Remove version number field from Create Schema Version screen](Story-SIMPL-20770/README.md) (Story)

