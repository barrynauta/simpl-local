<!--
key: SIMPL-17532
type: Epic
summary: The Governance Authority validates the semantic correctness of vocabularies
status: Defined
priority: Low
epic_name: The Governance Authority validates the semantic correctness of vocabularies
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
parents: [SIMPL-17527]
children: [SIMPL-18182, SIMPL-18183]
created: 2025-08-28
updated: 2026-12-01
-->

# SIMPL-17532 - The Governance Authority validates the semantic correctness of vocabularies

> **Trace:** [BP02B · SIMPL-18786](../../../README.md) (L0) › [SIMPL-15936](../../README.md) (L1) › [SIMPL-17527](../README.md) (L2) › SIMPL-17532 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **The Governance Authority validates the semantic correctness of vocabularies**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** validate the semantic correctness of vocabularies,

**so that** I can ensure vocabularies are not only syntactically correct but also semantically coherent and logically consistent within and across data spaces.

---

**Acceptance Criteria:**

**Positive Scenario – Vocabulary is Semantically Valid**

Given I am authenticated as a Governance Authority user with a role authorising vocabulary management

And a vocabulary has passed syntactic validation

And the vocabulary is semantically correct

When Simpl performs semantic validation on this vocabulary

Then the system confirms that the vocabulary is semantically valid

**Negative Scenario – Vocabulary is Semantically Invalid**

Given I am authenticated as a Governance Authority user with a role authorising vocabulary management

And a vocabulary has passed syntactic validation

But the vocabulary contains semantic issues

When Simpl performs semantic validation on this vocabulary

Then the system produces a structured report of semantic errors

And the report includes specific error types (e.g., duplicate terms, inconsistent data types), precise locations of the errors, and actionable guidance on how to resolve each issue

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-17527 - The Governance Authority validates the semantics of a new vocabulary or a new version of a vocabulary](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-18182 - Validate vocabulary semantics via UI](Story-SIMPL-18182/README.md) (Story)
- 🔗 [SIMPL-18183 - Validate vocabulary semantics via API](Story-SIMPL-18183/README.md) (Story)

