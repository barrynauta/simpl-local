Feature: REG-008 Retry Failed Rules is offered only when a rule execution is in FAULT

  Regression scenarios: kept in every suite from now on. Source: Onboarding run 1 suite (verbatim), see ../REGRESSIONS.md.

  # from run 1 ui/SIMPL-8226.feature
  # the same check in the run 2 suite: ui_SIMPL-8226.feature AC2
  @regression @REG-008 @ui @AC_SIMPL-8226_AC2 @D8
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

  # from run 1 ui/SIMPL-8226.feature
  # the same check in the run 2 suite: ui_SIMPL-8226.feature AC3
  @regression @REG-008 @ui @AC_SIMPL-8226_AC3 @D8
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
