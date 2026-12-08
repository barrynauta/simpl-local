<!--
key: SIMPL-16628
type: Epic
summary: The Governance Authority receives a vocabulary validation report
status: Defined
priority: Low
epic_name: The Governance Authority receives a vocabulary validation report
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
parents: [SIMPL-16016]
children: [SIMPL-18193, SIMPL-18194]
created: 2025-08-04
updated: 2026-12-01
-->

# SIMPL-16628 - The Governance Authority receives a vocabulary validation report

> **Trace:** [BP02B · SIMPL-18786](../../../README.md) (L0) › [SIMPL-15936](../../README.md) (L1) › [SIMPL-16016](../README.md) (L2) › SIMPL-16628 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **The Governance Authority receives a vocabulary validation report**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** receive a detailed validation report highlighting any syntax, semantic, or reference-related issues in the submitted vocabulary,

**so that** I can review and correct them before proceeding with publication.

---

**Acceptance Criteria**:

**Negative Scenario – Vocabulary Contains Validation Errors**

Given I am authenticated as a Governance Authority user with a role authorising vocabulary management

And I submit a vocabulary that contains validation errors (e.g., syntax or semantic issues)

When Simpl performs automated validation

Then Simpl returns a structured report identifying all detected errors, including their type, location, and guidance for resolution

And I am prevented from proceeding until the issues are corrected

**Warning Scenario – Vocabulary Passes Validation but Contains Warnings**

Given I am authenticated as a Governance Authority user with a role authorising vocabulary management

And I submit a vocabulary that is syntactically and semantically valid

But includes references to deprecated vocabulary versions or other non-blocking issues

When Simpl performs validation

Then Simpl returns a structured report including warnings

And I am allowed to proceed despite the warnings

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16016 - The Governance Authority receives a notification about vocabulary validation errors](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-18193 - Receive vocabulary validation report via UI](Story-SIMPL-18193/README.md) (Story)
- 🔗 [SIMPL-18194 - Receive vocabulary validation report via API](Story-SIMPL-18194/README.md) (Story)

