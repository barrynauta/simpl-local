@ui
Feature: Governance Authority executes validation rules manually in case of Error
  UI criteria of SIMPL-8226. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-8226_AC1 @D7
  Scenario: SIMPL-8226 AC1 GIVEN I am logged in as Tier2 Authorization Operator (NOTARY) AND the onboarding request is in
    # GIVEN I am logged in as Tier2 Authorization Operator (NOTARY) AND the onboarding
    # request is in IN REVIEW status AND some validation rule executions have terminated
    # with an ERROR WHEN I navigate to the Documents tab of an onboarding request THEN I
    # should see a "Retry Failed Rules" and by clicking it I should see that the
    # onboarding request goes back to the EVALUATING status AND the failed rules are "IN
    # PROGRESS"
    Given the onboarding procedure template for "DATA_PROVIDER" has the standard configuration
    And the template for "DATA_PROVIDER" has an active content check rule "broken" on "Document A" with required true and auto approval false, and the validation service answers "an error"
    And "applicant1" has created an onboarding request "R" for "DATA_PROVIDER"
    And "applicant1" has uploaded all mandatory documents
    And "applicant1" has submitted the onboarding request
    And the onboarding request status becomes "IN_REVIEW"
    And the validation service now answers "slowly" for the rule "broken"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Documents"
    And the user clicks "Retry Failed Rules"
    And the user confirms the dialog when one is shown
    Then the onboarding request status becomes "EVALUATING" within 5 seconds
    And the rule execution of "broken" on the document "Document A" is "IN_PROGRESS"

  @ui @AC_SIMPL-8226_AC2 @D7
  Scenario: SIMPL-8226 AC2 GIVEN I am logged in as Tier2 Authorization Operator (NOTARY) AND the onboarding request is in
    # Decision override (D8): the retry button is shown only when at least one rule execution is FAULT.
    # GIVEN I am logged in as Tier2 Authorization Operator (NOTARY) AND the onboarding
    # request is in IN REVIEW status AND all the rules have terminated with SUCCESS or
    # FAULT WHEN I navigate to the Documents tab of an onboarding request THEN I should
    # NOT see the "Retry Failed Rules" button
    Given the onboarding procedure template for "DATA_PROVIDER" has the standard configuration
    And the template for "DATA_PROVIDER" has an active content check rule "fine" on "Document A" with required true and auto approval false, and the validation service answers "SUCCESS"
    And "applicant1" has created an onboarding request "R" for "DATA_PROVIDER"
    And "applicant1" has uploaded all mandatory documents
    And "applicant1" has submitted the onboarding request
    And the onboarding request status becomes "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Documents"
    Then the page shows "Document A"
    And the page does not show the control "Retry Failed Rules"

  @ui @AC_SIMPL-8226_AC3 @D7
  Scenario: SIMPL-8226 AC3 GIVEN I am logged in as Tier2 Authorization Operator (NOTARY) AND the onboarding request is in
    # GIVEN I am logged in as Tier2 Authorization Operator (NOTARY) AND the onboarding
    # request is in IN REVIEW status AND there are no rules defined for the onboarding
    # request documents WHEN I navigate to the Documents tab of an onboarding request THEN
    # I should NOT see the "Retry Failed Rules" button
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Documents"
    Then the page shows "Document A"
    And the page does not show the control "Retry Failed Rules"
