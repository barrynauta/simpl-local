@ui @SIMPL-8226
Feature: SIMPL-8226 [UI] Governance Authority executes validation rules manually in case of Error

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-8226_AC1
  Scenario: SIMPL-8226 AC1 GIVEN I am logged in as Tier2 Authorization Operator (NOTARY) AND the onboarding request i
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier2 Authorization Operator (NOTARY) AND the onboarding request is in IN REVIEW status AND some validation rule executions have terminated with an ERROR
      """
    When the UI user does
      """
      WHEN I navigate to the Documents tab of an onboarding request
      """
    Then the UI shows
      """
      THEN I should see a "Retry Failed Rules" and by clicking it I should see that the onboarding request goes back to the EVALUATING status AND the failed rules are "IN PROGRESS"
      """

  @AC_SIMPL-8226_AC2
  Scenario: SIMPL-8226 AC2 GIVEN I am logged in as Tier2 Authorization Operator (NOTARY) AND the onboarding request i
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier2 Authorization Operator (NOTARY) AND the onboarding request is in IN REVIEW status AND all the rules have terminated with SUCCESS or FAULT
      """
    When the UI user does
      """
      WHEN I navigate to the Documents tab of an onboarding request
      """
    Then the UI shows
      """
      THEN I should NOT see the "Retry Failed Rules" button
      """

  @AC_SIMPL-8226_AC3
  Scenario: SIMPL-8226 AC3 GIVEN I am logged in as Tier2 Authorization Operator (NOTARY) AND the onboarding request i
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am logged in as Tier2 Authorization Operator (NOTARY) AND the onboarding request is in IN REVIEW status AND there are no rules defined for the onboarding request documents
      """
    When the UI user does
      """
      WHEN I navigate to the Documents tab of an onboarding request
      """
    Then the UI shows
      """
      THEN I should NOT see the "Retry Failed Rules" button
      """
