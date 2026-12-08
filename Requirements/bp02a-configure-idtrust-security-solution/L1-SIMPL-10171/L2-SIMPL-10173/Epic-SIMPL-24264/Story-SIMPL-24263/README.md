<!--
key: SIMPL-24263
type: Story
summary: "[API][IMPROVEMENT] Allow the deletion of a validation rule even if used in an existing onboarding request"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-24264]
created: 2026-02-19
updated: 2026-12-01
-->

# SIMPL-24263 - [API][IMPROVEMENT] Allow the deletion of a validation rule even if used in an existing onboarding request

> **Trace:** [BP02A · SIMPL-18783](../../../../README.md) (L0) › [SIMPL-10171](../../../README.md) (L1) › [SIMPL-10173](../../README.md) (L2) › [SIMPL-24264](../README.md) (Epic) › SIMPL-24263 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

This story improves SIMPL-11767 by allowing the deletion of validation rules

---

**As A**

dataspace governance authority user with the *Tier 2 authorization manager (T2IAA_M)* role

**I want**

via API, to delete a document validation rule

**So that**

I can delete all the rules from an onboarding procedure template.

**Acceptance Criteria**

1. \[DEPRECATES AC2 OF SIMPL-11767\]\
    **GIVEN** that I am a Dataspace Governance Authority user with the T2IAA_M role \*\*\
    **AND** a validation rule is used in at least one onboarding request \*\*\
    **WHEN** I DELETE /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} (See [OpenAPI Spec](https://code.europa.eu/simpl/simpl-open/development/iaa/common/-/blob/v2.11.0/simpl-api-iaa/src/main/resources/static/openapi/onboarding-v1.yaml?ref_type=tags#L742))\
    **THEN** the rule is physically deleted\
    **AND** existing onboarding requests continue to use a snapshot of the rule at the time it was applied
2. \[DEPRECATES AC4 OF SIMPL-11767\]\*`*`\
    **GIVEN** that I am a Dataspace Governance Authority user with the T2IAA_M role \*\*\
    **AND** a validation rule in the current list of rules is used in at least one onboarding request \*\*\
    **WHEN** I update the list of rules via PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules (See [OpenAPI Spec](https://code.europa.eu/simpl/simpl-open/development/iaa/common/-/blob/v2.11.0/simpl-api-iaa/src/main/resources/static/openapi/onboarding-v1.yaml?ref_type=tags#L133))\
    **AND** not include such rule in the updated list \
    **THEN** the rule is physically deleted\
    **AND** existing onboarding requests continue to use a snapshot of the rule at the time it was applied
3.  \[DOCUMENTATION\] The OpenAPI endpoint documentation and error codes of the above endpoints is updated according to the new behaviour (e.g. remove "If a rule already associated with the template is not provided, an error is returned)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24264 - Governance authority deletes validation rules used in existing onboarding requests](../README.md) (Epic)

