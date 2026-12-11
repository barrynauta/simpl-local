<!--
key: SIMPL-11767
type: Story
summary: "[API] Governance Authority deletes a validation rule"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-12326]
created: 2025-03-28
updated: 2026-12-01
-->

# SIMPL-11767 - [API] Governance Authority deletes a validation rule

> **Trace:** [BP02A · SIMPL-18783](../../../../README.md) (L0) › [SIMPL-10171](../../../README.md) (L1) › [SIMPL-10173](../../README.md) (L2) › [SIMPL-12326](../README.md) (Epic) › SIMPL-11767 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story covers only the deletion of a rule. The action of disabling a rule is covered in SIMPL-7923 (AC6), SIMPL-10511 (AC6), SIMPL-8500 (AC12).*

---

**As A**

dataspace governance authority user with the *Tier 2 authorization manager (T2IAA_M)* role

**I want**

via API, to delete a document validation rule

**So that**

I can delete unused rules from an onboarding procedure template.

**Acceptance Criteria**

1. **GIVEN** that I am a dataspace governance authority user with the T2IAA_M role and a validation rule is not used in any existing onboarding request when I DELETE /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} **THEN** the rule is physically deleted
2. **GIVEN** that I am a dataspace governance authority user with the T2IAA_M role and a validation rule is used in at least one onboarding request when I DELETE /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} **THEN** the request is rejected with a 400 bad request
3. **GIVEN** that I am a dataspace governance authority user with the T2IAA_M role and a validation rule in the current list of rules is not used in any existing onboarding request **WHEN** I update the list of rules via PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules **AND** not include such rule in the updated list **THEN** the rule is physically deleted
4. **GIVEN** that I am a dataspace governance authority user with the T2IAA_M role and a validation rule in the current list of rules is used in at least one onboarding request **WHEN** I update the list of rules via PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules **AND** not include such rule in the updated list **THEN** the request is rejected with a 400 bad request

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-12326 - Governance authority deletes a validation rule](../README.md) (Epic)

