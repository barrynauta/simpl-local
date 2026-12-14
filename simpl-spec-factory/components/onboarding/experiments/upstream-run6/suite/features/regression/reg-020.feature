Feature: REG-020 A 200 from the document validator is a FAULT, not a SUCCESS

  Regression scenarios: kept in every suite from now on. Source: Onboarding run 5 suite (verbatim, Background steps written into the scenario), see ../REGRESSIONS.md.

  # from run 5 lifecycle_submit_evaluation.feature (row 200 of the outline)
  @regression @REG-020 @AC_SIMPL-10611_AC3 @D8 @D22 @negative
  Scenario: The validator answers 200: the execution is FAULT and the request goes to IN_REVIEW
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And the validation service answers status 200 for "v"
    And the template has a rule "C"
      """
      {"type": "content", "document": "Statutes", "uri": "v", "required": true}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "IN_REVIEW"
    And the rule "C" of "R1" has the execution status "FAULT"
