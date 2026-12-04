# SIMPL-6364: [API] Governance Authority manages content check validation rules on onboarding procedure template
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-10-18, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-6364 (collected 2026-12-02)

## Description and acceptance criteria

**As A**

dataspace governance authority user with the Tier 2 authorization manager (T2IAA_M) role

**I want** to

via API, manage the list of CONTENT CHECK validation rules for each onboarding procedure template

**So that**

I can define the parameters supporting the automatic validation of the content of a document and support the users with NOTARY role during the approval or rejection process of onboarding requests.

Acceptance Criteria\
# Given that I am a dataspace governance authority user with the T2IAA_M role when I GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules (see [API Definition](https://code.europa.eu/simpl/simpl-open/development/iaa/common/-/blob/feature/api_SIMPL-10173_validation_rules/simpl-api-iaa/src/main/resources/static/openapi/onboarding-v1.yaml?ref_type=heads#L27]) then I want to see all the content rules specified for the template\
# Given that I am a dataspace governance authority user with the T2IAA_M role wanting to create a CONTENT CHECK rule when I POST /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules with ruleType DOCUMENT_CONTENT_CHECK with all the required parameters (see [API Definition](https://code.europa.eu/simpl/simpl-open/development/iaa/common/-/blob/feature/api_SIMPL-10173_validation_rules/simpl-api-iaa/src/main/resources/static/openapi/onboarding-v1.yaml?ref_type=heads#L62]) THEN I want to receive a 201 Created response and the rule is created\
# Given that I am a dataspace governance authority user with the T2IAA_M role wanting to update a CONTENT CHECK rule when I PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} with all the required parameters (see [API Definition](https://code.europa.eu/simpl/simpl-open/development/iaa/common/-/blob/feature/api_SIMPL-10173_validation_rules/simpl-api-iaa/src/main/resources/static/openapi/onboarding-v1.yaml?ref_type=heads#L170]) THEN I want to receive a 200 OK response and the rule is updated\
# Given that I am a dataspace governance authority user with the T2IAA_M role, wanting to update a CONTENT CHECK rule when I PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} with invalid parameters (see [API Definition](https://code.europa.eu/simpl/simpl-open/development/iaa/common/-/blob/feature/api_SIMPL-10173_validation_rules/simpl-api-iaa/src/main/resources/static/openapi/onboarding-v1.yaml?ref_type=heads#L170]) THEN I want to receive a 400 bad request and the update is rejected\
# Given that I am a dataspace governance authority user with the T2IAA_M role, wanting to update a CONTENT CHECK rule when I PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} with a new rule type different from DOCUMENT_CONTENT_CHECK (see [API Definition](https://code.europa.eu/simpl/simpl-open/development/iaa/common/-/blob/feature/api_SIMPL-10173_validation_rules/simpl-api-iaa/src/main/resources/static/openapi/onboarding-v1.yaml?ref_type=heads#L170]) THEN I want to receive a 400 bad request and the update is rejected\
# Given that I am a dataspace governance user WITHOUT the T2IAA_M role, WHEN I to call any of the GET, POST, PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules APIs and receive a 403 Forbidden
