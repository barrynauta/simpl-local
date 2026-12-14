Feature: REG-010 Access denied page for a user without an administration role

  Regression scenarios: kept in every suite from now on. Source: Onboarding run 1 suite (verbatim), see ../REGRESSIONS.md.

  # from run 1 ui/SIMPL-271.feature
  # the same check in the run 2 suite: ui_SIMPL-271.feature AC3
  @regression @REG-010 @ui @AC_SIMPL-271_AC3 @D27
  Scenario: SIMPL-271 AC3 Given that I am authenticated successfully by my agent, when I attempt to access the admin
    Given "other1" is signed in to the UI
    And the UI situation is
      """
      Given that I am authenticated successfully by my agent
      """
    When the UI user does
      """
      I attempt to access the administration dashboard of the Public Dataspace Onboarding Site again
      """
    Then the UI shows
      """
      I should be denied access and presented with an "access denied" message, indicating that I do not have the necessary permissions to access the dashboard.
      """
