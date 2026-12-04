# SIMPL-8499: [API] Governance Authority manages composite validation rules on onboarding procedure template
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-12-11, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-8499 (collected 2026-12-02)

## Description and acceptance criteria

**As A**

dataspace governance authority user with the _Tier 2 authorization manager (T2IAA_M)_ role

**I want** to

via API, manage the list of COMPOSITE validation rules for each onboarding procedure template

**So that**

I can define a hierarchical tree structure combining content check and presence check rules to automate the validation of a document's content. This structure also supports users with the NOTARY role during the approval or rejection process of onboarding requests.

Acceptance Criteria\
# Given that I am a dataspace governance authority user with the T2IAA_M role when I GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules then I want to see all the composite rules specified for the template\
# Given that I am a dataspace governance authority user with the T2IAA_M role wanting to create a COMPOSITE rule when I POST /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules with ruleType COMPOSITE with all the required parameters (including at least two child rules) THEN I want to receive a 201 Created response and the rule is created\
# Given that I am a dataspace governance authority user with the T2IAA_M role wanting to update a COMPOSITE rule when I PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} with all the required parameters ()(including at least two child rules){}{}\
**Then** I want to receive a 200 OK response and the rule is updated{}{}\
# Given that I am a dataspace governance authority user with the T2IAA_M role, wanting to update a COMPOSITE rule when I PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} with invalid parameters THEN I want to receive a 400 BAD REQUEST and the update is rejected\
# Given that I am a dataspace governance authority user with the T2IAA_M role, wanting to update or create a COMPOSITE rule when I create (POST) or update (PUT) a COMPOSITE rule with less than two rules THEN I want to receive a 400 BAD REQUEST and the update is rejected\
# Given that I am a dataspace governance authority user with the T2IAA_M role, wanting to update a COMPOSITE rule when I PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} with a new rule type different from COMPOSITE THEN I want to receive a 400 bad request and the update is rejected{}\
# Given that I am a dataspace governance user WITHOUT the T2IAA_M role, WHEN I call any of the GET, POST, PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules APIs THEN I want to receive a 403 Forbidden and the operation is rejected

APIs for onboarding validation rules are defined in [https://jira.simplprogramme.eu/browse/SIMPL-10756](https://jira.simplprogramme.eu/browse/SIMPL-10756).
