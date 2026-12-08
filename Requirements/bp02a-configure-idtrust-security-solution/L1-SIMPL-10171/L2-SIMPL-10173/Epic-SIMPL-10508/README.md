<!--
key: SIMPL-10508
type: Epic
summary: Governance Authority creates composite rules with custom logical conditions for document validation
status: Defined
priority: Low
epic_name: Governance Authority creates composite rules with custom logical conditions for document validation
requirement_type: [Functional]
components: [IAA]
parents: [SIMPL-10173]
children: [SIMPL-8499, SIMPL-8500]
created: 2025-02-18
updated: 2026-12-01
-->

# SIMPL-10508 - Governance Authority creates composite rules with custom logical conditions for document validation

> **Trace:** [BP02A · SIMPL-18783](../../../README.md) (L0) › [SIMPL-10171](../../README.md) (L1) › [SIMPL-10173](../README.md) (L2) › SIMPL-10508 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Governance Authority creates composite rules with custom logical conditions for document validation**

<!-- field: description -->
## Description

**As a**

Dataspace governance authority,

**I want to**

define a composite rule combining content check and presence check rules or other composite rules. In such combination. I want to be able to indicate that all must be valid or that at least one must be valid.

**So that**

I can define custom custom logical conditions and combine multiple validation checks

**Acceptance Criteria**

1. **GIVEN** that I am defining an onboarding procedure template **WHEN** I add a rule of type COMPOSITE **THEN** I should be able to insert a name, a description, a validity interval for the rule, a flag to state if the rule is enabled or not
2. **GIVEN** that I am defining an onboarding procedure template **WHEN** I add a rule of type COMPOSITE CHECK **THEN** I should able to define an "auto-approved" flag that states that if the rule evaluator evaluates the rule positively **THEN** the onboarding request can be automatically approved
3. **GIVEN** that I am defining an onboarding procedure template **WHEN** I add a rule of type COMPOSITE **THEN** I should able to flag a "required" field that states that the rule evaluator evaluates the rule negatively, then the onboarding request must be automatically temporarily rejected and resubmitted to the applicant
4. **GIVEN** that I am defining an onboarding procedure template **WHEN** I add a rule of type COMPOSITE **THEN** I should be able to create an unlimited number of children rules of type CONTENT CHECK, PRESENCE CHECK or COMPOSITE
5. **GIVEN** that I am defining an onboarding procedure template **WHEN** I add a rule of type COMPOSITE and its children rule **THEN** I should NOT be able to create flag the children rules with the "auto-approved" and "required" flags
6. **GIVEN** that I am defining an onboarding procedure template **WHEN** clicking the button to create a rule of type COMPOSITE **THEN** I should be able to choose a logical strategy ("At least one must be valid" or "All must be valid") to specify whether the composite rule is considered successful when either one or all of its child rules are evaluated successfully.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10173 - Configure a ruleset for the automatic validation of onboarding request documents](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-8499 - \[API\] Governance Authority manages composite validation rules on onboarding procedure template](Story-SIMPL-8499/README.md) (Story)
- 🔗 [SIMPL-8500 - \[UI\] Governance Authority manages composite validation rules on onboarding procedure template](Story-SIMPL-8500/README.md) (Story)

