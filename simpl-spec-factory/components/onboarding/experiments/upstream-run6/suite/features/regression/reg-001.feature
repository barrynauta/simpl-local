Feature: REG-001 Validation rules: a bulk PUT replaces the whole rule list

  Regression scenarios: kept in every suite from now on. Source: Onboarding run 1 suite (verbatim), see ../REGRESSIONS.md.
  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content

  # from run 1 03_validation_rules.feature
  @regression @REG-001 @D8
  Scenario: The T2IAA_M replaces the whole rule list with a bulk PUT
    Given the template has a presence check rule "P1" on "Main document" that is required and not for approval
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules" with the body
      """
      {"content": [
        {"ruleType": "DOCUMENT_PRESENCE_CHECK", "name": "Bulk {RID}", "description": "d", "validSince": "{NOW:-1d}",
         "active": true, "required": false, "forApproval": false, "documentTemplate": {"id": "{DOCTPL:Extra document}"}}]}
      """
    Then the response status is 200
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules"
    Then the response list "content" has an item with "name" "Bulk {RID}"
    And the response list "content" has no item with "id" "{RULE:P1}"

  # from run 1 03_validation_rules.feature
  @regression @REG-001 @AC_SIMPL-24263_AC2 @D8
  Scenario: A bulk PUT that leaves out a used rule deletes it, the request keeps its snapshot
    Given the template has a presence check rule "P1" on "Extra document" that is required and not for approval
    And "applicant1" has created the onboarding request "R1"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules" with the body
      """
      {"content": []}
      """
    Then the response status is 200
    And the template has no rule named "Rule P1 {RID}"
    And the rule "P1" of "R1" has the execution status "NOT_EXECUTED"
