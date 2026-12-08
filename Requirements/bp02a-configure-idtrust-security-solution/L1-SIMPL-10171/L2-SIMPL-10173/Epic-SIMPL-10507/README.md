<!--
key: SIMPL-10507
type: Epic
summary: Governance authority creates presence check rules to check if a document is uploaded
status: Defined
priority: Medium
epic_name: Governance authority creates presence check rules to check if a document is uploaded
requirement_type: [Functional]
components: [IAA]
parents: [SIMPL-10173]
children: [SIMPL-10510, SIMPL-10511]
created: 2025-02-18
updated: 2026-12-01
-->

# SIMPL-10507 - Governance authority creates presence check rules to check if a document is uploaded

> **Trace:** [BP02A · SIMPL-18783](../../../README.md) (L0) › [SIMPL-10171](../../README.md) (L1) › [SIMPL-10173](../README.md) (L2) › SIMPL-10507 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Governance authority creates presence check rules to check if a document is uploaded**

<!-- field: description -->
## Description

**As a**

Dataspace governance authority,

**I want to**

define a presence check rule for an onboarding procedure template

**So that**

I can validate onboarding procedure templates based on the presence or absence of a document

**Acceptance Criteria**

1. **GIVEN** that I am defining an onboarding procedure template **WHEN** I add a rule of type PRESENCE CHECK **THEN** I should be able to insert a name, a description, a validity interval for the rule, a flag to state if the rule is enabled or not, and select one of the documents defined for the onboarding procedure template
2. **GIVEN** that I am defining an onboarding procedure template **WHEN** I add a rule of type PRESENCE CHECK **THEN** I should able to flag an "auto-approved" field that states that if the rule evaluator evaluates the rule positively **THEN** the onboarding request can be automatically approved
3. **GIVEN** that I am defining an onboarding procedure template **WHEN** I add a rule of type PRESENCE CHECK **THEN** I should able to flag a "required" field that states that the rule evaluator evaluates the rule negatively, then the onboarding request must be automatically temporarily rejected and resubmitted to the applicant

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10173 - Configure a ruleset for the automatic validation of onboarding request documents](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-10510 - \[API\] Governance Authority manages presence check validation rules on onboarding procedure template](Story-SIMPL-10510/README.md) (Story)
- 🔗 [SIMPL-10511 - \[UI\] Governance Authority manages presence check validation rules on onboarding procedure template](Story-SIMPL-10511/README.md) (Story)

