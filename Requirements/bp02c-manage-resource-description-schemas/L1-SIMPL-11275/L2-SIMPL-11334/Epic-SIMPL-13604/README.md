<!--
key: SIMPL-13604
type: Epic
summary: "Governance Authority – receiving feedback about submitting an invalid schema"
status: Defined
priority: Low
epic_name: "Governance Authority – receiving feedback about submitting an invalid schema"
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
components: [Schema Management]
parents: [SIMPL-11334]
children: [SIMPL-14795, SIMPL-14796, SIMPL-14797, SIMPL-24172, SIMPL-24173]
created: 2025-05-26
updated: 2026-12-03
-->

# SIMPL-13604 - Governance Authority – receiving feedback about submitting an invalid schema

> **Trace:** [BP02C · SIMPL-18787](../../../README.md) (L0) › [SIMPL-11275](../../README.md) (L1) › [SIMPL-11334](../README.md) (L2) › SIMPL-13604 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **Governance Authority – receiving feedback about submitting an invalid schema**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to receive feedback about submitting an invalid schema

**so that** I am aware that there are schema validation issues.

**Acceptance criterion 1 - Invalid schema**

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** the validation process is completed

**And** a schema validation fails due to issues such as syntax errors, missing mandatory or default properties, or invalid rules

**Then** Simpl-Open sends feedback to the Governance Authority about the schema validation failure.

**Acceptance criterion 2 - Valid schema**

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** the schema validated

**Then** Simpl-Open does not send feedback to the Governance Authority about the schema validation failure.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11334 - Governance Authority – receiving feedback and report about schema validation issues](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-14795 - \[API\] Governance Authority – receiving an error message when submitting a syntactically invalid schema](Story-SIMPL-14795/README.md) (Story)
- 🔗 [SIMPL-14796 - \[API\] Governance Authority – receiving an error message about submitting an invalid schema - missing mandatory or default property](Story-SIMPL-14796/README.md) (Story)
- 🔗 [SIMPL-14797 - \[API\] Governance Authority – receiving an error message about submitting a schema not complying with its validation rules](Story-SIMPL-14797/README.md) (Story)
- 🔗 [SIMPL-24172 - \[UI\] Governance Authority – displaying an error message when submitting a syntactically invalid schema](Story-SIMPL-24172/README.md) (Story)
- 🔗 [SIMPL-24173 - \[UI\] Governance Authority – receiving a notification about submitting an invalid schema - missing mandatory or default property](Story-SIMPL-24173/README.md) (Story)

