<!--
key: SIMPL-10510
type: Story
summary: "[API] Governance Authority manages presence check validation rules on onboarding procedure template"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-10507]
created: 2025-02-18
updated: 2026-12-01
-->

# SIMPL-10510 - [API] Governance Authority manages presence check validation rules on onboarding procedure template

> **Trace:** [BP02A · SIMPL-18783](../../../../README.md) (L0) › [SIMPL-10171](../../../README.md) (L1) › [SIMPL-10173](../../README.md) (L2) › [SIMPL-10507](../README.md) (Epic) › SIMPL-10510 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace governance authority user with the *Tier 2 authorization manager (T2IAA_M)* role

**I want to**

via API, manage the list of PRESENCE CHECK validation rules for each onboarding procedure template

**So that**

I can define the parameters to support the automatic check the presence or the absence of a document and support the approval or rejection process of the users with NOTARY role.

**Acceptance Criteria**

1. **Given that I am a dataspace governance authority user with the T2IAA_M role when I GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules (see [API Definition](https://code.europa.eu/simpl/simpl-open/development/iaa/common/-/blob/feature/api_SIMPL-10173_validation_rules/simpl-api-iaa/src/main/resources/static/openapi/onboarding-v1.yaml?ref_type=heads#L27)) then I want to see all the content rules specified for the template**
2. **Given that I am a dataspace governance authority user with the T2IAA_M role wanting to create a presence check rule when I POST /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules with ruleType DOCUMENT_PRESENCE_CHECK with all the required parameters (see [API Definition](https://code.europa.eu/simpl/simpl-open/development/iaa/common/-/blob/feature/api_SIMPL-10173_validation_rules/simpl-api-iaa/src/main/resources/static/openapi/onboarding-v1.yaml?ref_type=heads#L62)) THEN I want to receive a 201 Created response and the rule is created**
3. **Given that I am a dataspace governance authority user with the T2IAA_M role wanting to update a PRESENCE CHECK rule when I PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} with all the required parameters (see [API Definition](https://code.europa.eu/simpl/simpl-open/development/iaa/common/-/blob/feature/api_SIMPL-10173_validation_rules/simpl-api-iaa/src/main/resources/static/openapi/onboarding-v1.yaml?ref_type=heads#L170))  THEN I want to receive a 200 OK response and the rule is updated**
4. **Given that I am a dataspace governance authority user with the T2IAA_M role, wanting to update a PRESENCE CHECK rule when I PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} with invalid parameters (see [API Definition](https://code.europa.eu/simpl/simpl-open/development/iaa/common/-/blob/feature/api_SIMPL-10173_validation_rules/simpl-api-iaa/src/main/resources/static/openapi/onboarding-v1.yaml?ref_type=heads#L170)) THEN I want to receive a 400 bad request and the update is rejected**
5. **Given that I am a dataspace governance authority user with the T2IAA_M role, wanting to update a PRESENCE CHECK rule when I PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} with a new ruleType different from PRESENCE CHECK (see [API Definition](https://code.europa.eu/simpl/simpl-open/development/iaa/common/-/blob/feature/api_SIMPL-10173_validation_rules/simpl-api-iaa/src/main/resources/static/openapi/onboarding-v1.yaml?ref_type=heads#L170)) THEN I want to receive a 400 bad request and the update is rejected**
6. **Given that I am a dataspace governance user WITHOUT the T2IAA_M role, WHEN I to call any of the GET, POST, PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules APIs and receive a 403 Forbidden**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10507 - Governance authority creates presence check rules to check if a document is uploaded](../README.md) (Epic)

