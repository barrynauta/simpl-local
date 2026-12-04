@ui
Feature: SIMPL-8226 UI Governance Authority executes validation rules manually in case of Error
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-8226_AC1 @D8
  Scenario: SIMPL-8226 AC1 GIVEN I am logged in as Tier2 Authorization Operator (NOTARY) AND the onboarding request i
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier2 Authorization Operator (NOTARY) AND the onboarding request is in IN REVIEW status AND some validation rule executions have terminated with an ERROR
      """
    When the UI user does
      """
      I navigate to the Documents tab of an onboarding request
      """
    Then the UI shows
      """
      THEN I should see a "Retry Failed Rules" and by clicking it I should see that the onboarding request goes back to the EVALUATING status AND the failed rules are "IN PROGRESS"
      """

  @ui @AC_SIMPL-8226_AC2 @D8
  Scenario: SIMPL-8226 AC2 GIVEN I am logged in as Tier2 Authorization Operator (NOTARY) AND the onboarding request i
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier2 Authorization Operator (NOTARY) AND the onboarding request is in IN REVIEW status AND all the rules have terminated with SUCCESS or FAULT
      """
    When the UI user does
      """
      I navigate to the Documents tab of an onboarding request
      """
    Then the UI shows
      """
      THEN I should NOT see the "Retry Failed Rules" button
      """

  @ui @AC_SIMPL-8226_AC3 @D8
  Scenario: SIMPL-8226 AC3 GIVEN I am logged in as Tier2 Authorization Operator (NOTARY) AND the onboarding request i
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier2 Authorization Operator (NOTARY) AND the onboarding request is in IN REVIEW status AND there are no rules defined for the onboarding request documents
      """
    When the UI user does
      """
      I navigate to the Documents tab of an onboarding request
      """
    Then the UI shows
      """
      THEN I should NOT see the "Retry Failed Rules" button
      """
