<!--
key: SIMPL-16634
type: Epic
summary: The Governance Authority validates the syntax and structural integrity of vocabularies
status: Defined
priority: Low
epic_name: The Governance Authority validates the syntax and structural integrity of vocabularies
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
parents: [SIMPL-16011]
children: [SIMPL-18180, SIMPL-18181]
created: 2025-08-04
updated: 2026-12-01
-->

# SIMPL-16634 - The Governance Authority validates the syntax and structural integrity of vocabularies

> **Trace:** [BP02B · SIMPL-18786](../../../README.md) (L0) › [SIMPL-15936](../../README.md) (L1) › [SIMPL-16011](../README.md) (L2) › SIMPL-16634 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **The Governance Authority validates the syntax and structural integrity of vocabularies**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** validate the syntactic and structural correctness of submitted vocabularies,

**so that** I can ensure vocabularies are technically well-formed, conform to required formats (e.g., RDF, JSON, OWL), and avoid integration or reasoning issues downstream.

---

**Acceptance Criteria:**

**Given** I am authenticated as a Governance Authority user with a role authorising vocabulary management

**And** I have submitted a syntactically valid vocabulary in a supported format (RDF, JSON, or OWL)

**When** Simpl performs syntactic validation on this vocabulary

**Then** the syntactic validation is successful

**Given** I am authenticated as a Governance Authority user with a role authorising vocabulary management

**And** I have submitted a vocabulary containing syntactic or structural errors

**When** Simpl performs syntactic validation on this vocabulary

**Then** the syntactic validation fails

**And** Simpl returns a structured list of validation errors that clearly indicate the nature and location of the issues detected

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16011 - The Governance Authority validates the syntax of a new vocabulary or a new version of a vocabulary](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-18180 - Validate vocabulary syntax and structure via UI](Story-SIMPL-18180/README.md) (Story)
- 🔗 [SIMPL-18181 - Validate vocabulary syntax via API](Story-SIMPL-18181/README.md) (Story)

