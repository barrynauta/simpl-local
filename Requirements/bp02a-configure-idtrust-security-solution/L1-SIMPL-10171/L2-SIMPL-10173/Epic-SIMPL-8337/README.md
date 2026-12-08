<!--
key: SIMPL-8337
type: Epic
summary: Governance authority creates content check rules for automated document validation
status: Defined
priority: Low
epic_name: Governance authority creates content check rules for automated document validation
requirement_type: [Functional]
components: [IAA]
parents: [SIMPL-10173]
children: [SIMPL-6364, SIMPL-7923]
created: 2024-12-06
updated: 2026-12-01
-->

# SIMPL-8337 - Governance authority creates content check rules for automated document validation

> **Trace:** [BP02A · SIMPL-18783](../../../README.md) (L0) › [SIMPL-10171](../../README.md) (L1) › [SIMPL-10173](../README.md) (L2) › SIMPL-8337 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Governance authority creates content check rules for automated document validation**

<!-- field: description -->
## Description

**As a**

Dataspace governance authority,

**I want to**

define a content check rule for an onboarding procedure template by adding a URL to an external validation service

**So that**

I can validate document content by integrating custom logic through external services.

**Acceptance Criteria**

1. **GIVEN** that I am defining an onboarding procedure template **WHEN** I add a rule of type CONTENT CHECK **THEN** I should be able to insert a name, a description, a validity interval for the rule, a flag to state if the rule is enabled or not, and select one of the documents defined for the onboarding procedure template
2. **GIVEN that I am defining an onboarding procedure template**\*`*` \*\* **WHEN I add a rule of type CONTENT CHECK THEN I should able to flag an "auto-approved" field that states that if the rule evaluator evaluates the rule positively THEN the onboarding request can be automatically approved**
3. **GIVEN** that I am defining an onboarding procedure template **WHEN** I add a rule of type CONTENT CHECK **THEN** I should able to flag a "required" field that states that the rule evaluator evaluates the rule negatively, then the onboarding request must be automatically temporarily rejected and resubmitted to the applicant
4. **GIVEN** that I am defining an onboarding procedure template **WHEN**  I add a rule of type CONTENT CHECK **THEN** I should be able to insert a URL parameter pointing to an external validation engine used to validate the document content that implements a well-defined API contract

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10173 - Configure a ruleset for the automatic validation of onboarding request documents](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-6364 - \[API\] Governance Authority manages content check validation rules on onboarding procedure template](Story-SIMPL-6364/README.md) (Story)
- 🔗 [SIMPL-7923 - \[UI\] Governance Authority manages content check validation rules on onboarding procedure template](Story-SIMPL-7923/README.md) (Story)

