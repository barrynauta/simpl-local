Feature: REG-009 Retry Failed Rules sends the request back to evaluation

  Regression scenarios: kept in every suite from now on. Source: Onboarding run 3 suite (verbatim), see ../REGRESSIONS.md.

  # from run 3 ui_governance_request_detail.feature
  @regression @REG-009 @AC_SIMPL-8226_AC1 @D7 @D8 @ui @ui-governance
  Scenario: Retry Failed Rules sends a request with FAULT executions back to evaluation
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And the template "T" has a rule "C1"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "fault", "required": true}
      """
    And the validation service answers status 500 for "fault"
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded all mandatory documents of "R1"
    And applicant1 has submitted "R1"
    And the request "R1" reaches status "IN_REVIEW"
    And the validation service answers "SUCCESS" for "fault" after 8000 ms
    And notary1 is logged in to the dashboard
    And notary1 opens the notary detail page of "R1"
    And on the dashboard the user opens the tab "Documents"
    When on the dashboard the user clicks "Retry Failed Rules"
    Then the dashboard shows the field "Status" with value "Evaluating"
    And the dashboard shows the rule "{C1.name}" as running
