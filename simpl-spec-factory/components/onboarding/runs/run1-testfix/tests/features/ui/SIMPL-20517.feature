@ui
Feature: SIMPL-20517 UIIMPROVEMENT Governance Authority Manages document template types on onboarding procedure templates
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-20517_AC1 @D21
  Scenario: SIMPL-20517 AC1 GIVEN that I am authenticated with the T2IAAM role When I click on the "Edit Documents" an
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am authenticated with the T2IAAM role
      """
    When the UI user does
      """
      I click on the "Edit Documents" and
      """
    Then the UI shows
      """
      then the "Add Documents" button Then I see a dropdown list that contains at least the default item "User Upload"
      """
